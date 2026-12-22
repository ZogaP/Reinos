package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.persistence.PersistentDataType;

public final class Salao implements Listener {
   public static final String MUNDO = "reinos_origens";
   private final ReinosPlugin p;
   private final NamespacedKey retorno;
   private final NamespacedKey figura;
   private final List<UUID> estatuas = new ArrayList<>();
   private World mundo;

   public Salao(ReinosPlugin p) {
      this.p = p;
      this.retorno = new NamespacedKey(p, "retorno_salao");
      this.figura = new NamespacedKey(p, "figura_origem");
   }

   public void iniciar() {
      if (this.p.getConfig().getBoolean("origem.salao-fisico", true)) {
         this.mundo = Bukkit.getWorld("reinos_origens");
         if (this.mundo == null) {
            this.mundo = new WorldCreator("reinos_origens").generateStructures(false).generator(new ChunkGenerator() {
               @Override
               public boolean shouldGenerateNoise() {
                  return false;
               }

               @Override
               public boolean shouldGenerateSurface() {
                  return false;
               }

               @Override
               public boolean shouldGenerateCaves() {
                  return false;
               }

               @Override
               public boolean shouldGenerateDecorations() {
                  return false;
               }

               @Override
               public boolean shouldGenerateMobs() {
                  return false;
               }

               @Override
               public boolean shouldGenerateStructures() {
                  return false;
               }
            }).createWorld();
         }

         if (this.mundo == null) {
            this.p.getLogger().warning("Salão das Origens indisponível; usando menus no mundo atual.");
         } else {
            this.mundo.setSpawnFlags(false, false);
            this.mundo.setTime(6000L);
            this.mundo.setStorm(false);
            NamespacedKey pronto = new NamespacedKey(this.p, "salao_versao");
            if (!this.mundo.getPersistentDataContainer().has(pronto, PersistentDataType.INTEGER)) {
               for (int x = -17; x <= 17; x++) {
                  for (int z = -17; z <= 17; z++) {
                     this.bloco(x, 79, z, "stone_bricks");
                     this.bloco(x, 80, z, Math.abs(x) != 17 && Math.abs(z) != 17 ? "polished_andesite" : "polished_blackstone_bricks");

                     for (int y = 81; y <= 89; y++) {
                        if (Math.abs(x) == 17 || Math.abs(z) == 17) {
                           this.bloco(x, y, z, y >= 87 ? "glass" : "stone_bricks");
                        }
                     }

                     this.bloco(x, 90, z, "dark_oak_planks");
                  }
               }

               for (int x : new int[]{-16, 16}) {
                  for (int z : new int[]{-16, 0, 16}) {
                     for (int yx = 81; yx <= 90; yx++) {
                        this.bloco(x, yx, z, "stripped_dark_oak_log");
                     }
                  }
               }

               for (int z = -15; z <= 13; z++) {
                  for (int x = -1; x <= 1; x++) {
                     this.bloco(x, 81, z, "blue_carpet");
                  }
               }

               for (int x : new int[]{-8, 0, 8}) {
                  for (int z : new int[]{-8, 0, 8}) {
                     this.bloco(x, 89, z, "dark_oak_planks");
                     this.bloco(x, 88, z, "lantern[hanging=true]");
                  }
               }

               for (int i = 0; i < Raca.values().length; i++) {
                  int[] c = this.pedestal(i);
                  this.bloco(c[0], 81, c[1], "chiseled_stone_bricks");
               }

               this.mundo.getPersistentDataContainer().set(pronto, PersistentDataType.INTEGER, 1);
            }

            this.mundo.setSpawnLocation(0, 81, 12, 180.0F);

            for (Entity e : this.mundo.getEntities()) {
               if (e.getPersistentDataContainer().has(this.figura, PersistentDataType.STRING)) {
                  e.remove();
               }
            }

            for (int i = 0; i < Raca.values().length; i++) {
               Raca r = Raca.values()[i];
               int[] c = this.pedestal(i);
               this.bloco(c[0], 81, c[1], "chiseled_stone_bricks");
               Mannequin m = this.mundo
                  .spawn(new Location(this.mundo, c[0] + 0.5, 82.0, c[1] + 0.5, c[0] < 0 ? -90.0F : (c[0] > 0 ? 90.0F : 0.0F), 0.0F), Mannequin.class, mm -> {
                     mm.setPersistent(false);
                     mm.setInvulnerable(true);
                     mm.setImmovable(true);
                     mm.setGravity(false);
                     mm.setCollidable(false);
                     mm.setProfile(Corpos.perfil(Corpos.skinCidadao(r, false, 0), false));
                     this.p.vida.escalar(mm, r.escala);
                     mm.customName(Component.text(r.masculino, NamedTextColor.GOLD));
                     mm.setCustomNameVisible(true);
                     mm.setDescription(Component.text("Escolher origem", NamedTextColor.GRAY));
                     mm.getPersistentDataContainer().set(this.figura, PersistentDataType.STRING, r.name());
                     if (r.acessorio != null) {
                        mm.getEquipment().setHelmet(this.p.racas.itemAcessorio(r.acessorio));
                     }
                  });
               this.estatuas.add(m.getUniqueId());
            }

            this.p.getLogger().info("Salão das Origens pronto: " + Raca.values().length + " pedestais, mundo separado.");
         }
      }
   }

   private int[] pedestal(int i) {
      return i < 6 ? new int[]{-12, -12 + i * 4} : (i < 12 ? new int[]{12, -12 + (i - 6) * 4} : new int[]{(i - 13) * 5, -12});
   }

   private void bloco(int x, int y, int z, String bd) {
      this.mundo.getBlockAt(x, y, z).setBlockData(Bukkit.createBlockData(bd), false);
   }

   public boolean dentro(Player pl) {
      return pl.getWorld().getName().equals("reinos_origens");
   }

   public void entrar(Player pl) {
      if (this.mundo != null) {
         if (!this.dentro(pl)) {
            Location l = pl.getLocation();
            pl.getPersistentDataContainer()
               .set(
                  this.retorno,
                  PersistentDataType.STRING,
                  l.getWorld().getUID() + ";" + l.getX() + ";" + l.getY() + ";" + l.getZ() + ";" + l.getYaw() + ";" + l.getPitch()
               );
         }

         pl.teleport(this.mundo.getSpawnLocation());
         pl.sendMessage(Component.text("Salão das Origens · clique numa raça ou use /origem. Para voltar: /origem sair", NamedTextColor.GOLD));
      }
   }

   public void sair(Player pl) {
      if (this.dentro(pl)) {
         Location destino = null;
         String valor = pl.getPersistentDataContainer().get(this.retorno, PersistentDataType.STRING);
         if (valor != null) {
            try {
               String[] s = valor.split(";");
               World w = Bukkit.getWorld(UUID.fromString(s[0]));
               if (w != null) {
                  destino = new Location(
                     w, Double.parseDouble(s[1]), Double.parseDouble(s[2]), Double.parseDouble(s[3]), Float.parseFloat(s[4]), Float.parseFloat(s[5])
                  );
               }
            } catch (RuntimeException var6) {
            }
         }

         if (destino == null) {
            destino = Bukkit.getWorlds().stream().filter(wx -> !wx.getName().equals("reinos_origens")).findFirst().map(World::getSpawnLocation).orElse(null);
         }

         if (destino != null && pl.teleport(destino)) {
            pl.getPersistentDataContainer().remove(this.retorno);
         }
      }
   }

   public void fechar() {
      for (UUID id : this.estatuas) {
         Entity e = Bukkit.getEntity(id);
         if (e != null) {
            e.remove();
         }
      }

      this.estatuas.clear();
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void quebrar(BlockBreakEvent e) {
      if (this.dentro(e.getPlayer())) {
         e.setCancelled(true);
      }
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void colocar(BlockPlaceEvent e) {
      if (this.dentro(e.getPlayer())) {
         e.setCancelled(true);
      }
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void dano(EntityDamageEvent e) {
      if (e.getEntity().getWorld().getName().equals("reinos_origens")) {
         e.setCancelled(true);
      }
   }

   @EventHandler
   public void andar(PlayerMoveEvent e) {
      if (this.dentro(e.getPlayer()) && e.getTo() != null && e.getTo().getY() < 77.0) {
         e.getPlayer().teleport(this.mundo.getSpawnLocation());
      }
   }

   @EventHandler
   public void clicar(PlayerInteractEntityEvent e) {
      String id = e.getRightClicked().getPersistentDataContainer().get(this.figura, PersistentDataType.STRING);
      if (id != null) {
         e.setCancelled(true);
         Player pl = e.getPlayer();
         Dados.Jogador j = this.p.armazem.jogador(pl.getUniqueId(), pl.getName());
         if (j.escolheuOrigem() && !pl.hasPermission("reinos.admin")) {
            pl.sendMessage("Sua raça já foi escolhida. Use /origem classe ou /origem sair.");
         } else {
            Raca r = Raca.valueOf(id);
            if (!this.p.getConfig().getIntegerList("origem.fases-liberadas").contains(r.fase)) {
               pl.sendMessage("Essa raça ainda não está liberada.");
            } else {
               this.p.menus.abrirResumoRaca(pl, r);
            }
         }
      }
   }
}
