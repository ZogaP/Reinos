package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Mob;
import org.bukkit.util.BoundingBox;

/** Regras físicas e territoriais do percurso misto dos tritões. */
final class NavegacaoTritao {
   private final ReinosPlugin plugin;
   private final Dados.Reino reino;
   private final double meiaLargura;
   private final double altura;
   private final int margem;

   NavegacaoTritao(ReinosPlugin plugin, Dados.Reino reino, Mob morador, int margem) {
      this.plugin = plugin;
      this.reino = reino;
      this.meiaLargura = morador.getWidth() / 2.0;
      this.altura = morador.getHeight();
      this.margem = margem;
   }

   boolean dentro(Location local) {
      World mundo = local.getWorld();
      int x = local.getBlockX();
      int z = local.getBlockZ();
      if (mundo == null || !mundo.getName().equals(this.reino.mundo)
         || local.getBlockY() <= mundo.getMinHeight() || local.getY() + this.altura >= mundo.getMaxHeight()
         || !mundo.isChunkLoaded(x >> 4, z >> 4)
         || Math.hypot(x - this.reino.x, z - this.reino.z) > this.reino.raio() + this.margem
         || Evolucao.dentroDeCasaPrivada(this.reino, x, z) || this.plugin.noSpawnProtegido(local)) {
         return false;
      }
      Dados.Reino dono = this.plugin.reinos.reinoEm(mundo.getName(), x, z);
      return dono == this.reino || dono == null && this.margem > 0;
   }

   boolean agua(Location local) {
      return HabitatCidadao.agua(local.getBlock());
   }

   boolean piso(Location local) {
      Block abaixo = local.getWorld().getBlockAt(local.getBlockX(), local.getBlockY() - 1, local.getBlockZ());
      return abaixo.getCollisionShape().getBoundingBoxes().stream().anyMatch(
         caixa -> caixa.getMinX() < 0.5 && caixa.getMaxX() > 0.5 && caixa.getMinZ() < 0.5
            && caixa.getMaxZ() > 0.5 && caixa.getMaxY() >= 0.9
      );
   }

   boolean pontoValido(Location local) {
      return this.dentro(local) && this.temApoio(local) && this.semColisao(local, this::portaOperavel);
   }

   boolean postoSeguro(Location local) {
      return this.dentro(local)
         && (HabitatCidadao.submerso(local) || local.getBlock().getType().isAir() && this.piso(local))
         && this.semColisao(local, bloco -> false);
   }

   boolean trechoValido(Location inicio, Location fim) {
      return this.trechoLivre(inicio, fim, this::portaOperavel);
   }

   boolean avancar(Location inicio, Location fim) {
      return this.trechoLivre(inicio, fim, bloco -> this.portaOperavel(bloco)
         && this.plugin.portasRaciais.abrirNoPercursoTritao(bloco));
   }

   private boolean portaOperavel(Block bloco) {
      return this.plugin.reinos.reinoEm(bloco.getWorld().getName(), bloco.getX(), bloco.getZ()) == this.reino
         && this.plugin.portasRaciais.podeAbrirNoPercursoTritao(bloco);
   }

   private boolean temApoio(Location local) {
      return this.agua(local) || this.piso(local);
   }

   private boolean trechoLivre(Location inicio, Location fim, Predicate<Block> liberar) {
      if (!this.dentro(fim) || !this.temApoio(fim)) {
         return false;
      }

      // Portas e paredes precisam ser verificadas no vão entre os centros dos blocos.
      for (double frac : new double[]{0.25, 0.5, 0.75, 1.0}) {
         Location amostra = inicio.clone().add(fim.toVector().subtract(inicio.toVector()).multiply(frac));
         if (!this.semColisao(amostra, liberar)) {
            return false;
         }
      }
      return true;
   }

   private boolean semColisao(Location local, Predicate<Block> liberar) {
      World mundo = local.getWorld();
      BoundingBox corpo = new BoundingBox(
         local.getX() - this.meiaLargura, local.getY(), local.getZ() - this.meiaLargura,
         local.getX() + this.meiaLargura, local.getY() + this.altura, local.getZ() + this.meiaLargura
      );
      for (int x = (int)Math.floor(corpo.getMinX()); x <= Math.floor(corpo.getMaxX()); x++) {
         for (int z = (int)Math.floor(corpo.getMinZ()); z <= Math.floor(corpo.getMaxZ()); z++) {
            if (!mundo.isChunkLoaded(x >> 4, z >> 4)) {
               return false;
            }
            for (int y = (int)Math.floor(corpo.getMinY()); y <= Math.floor(corpo.getMaxY()); y++) {
               Block bloco = mundo.getBlockAt(x, y, z);
               BoundingBox relativo = corpo.clone().shift(-x, -y, -z);
               if (bloco.getCollisionShape().overlaps(relativo)
                  && (!this.dentro(bloco.getLocation()) || !liberar.test(bloco))) {
                  return false;
               }
            }
         }
      }
      return true;
   }
}
