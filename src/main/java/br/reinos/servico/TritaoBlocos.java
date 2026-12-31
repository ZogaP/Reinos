package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class TritaoBlocos implements Listener {
   private final ReinosPlugin p;
   private final NamespacedKey chave;
   private final Map<UUID, Long> ultimoBloco = new HashMap<>();
   private final Map<UUID, Long> avisado = new HashMap<>();

   public TritaoBlocos(ReinosPlugin p) {
      this.p = p;
      this.chave = new NamespacedKey(p, "tritao_blocos");
      Bukkit.getScheduler().runTaskTimer(p, this::tique, 20L, 5L);
   }

   private boolean tritao(Player pl) {
      Dados.Jogador j = this.p.armazem.jogadores.get(pl.getUniqueId());
      return j != null && j.raca == Raca.TRITAO && this.p.getConfig().getBoolean("racas.tritao.blocos-invertidos", true);
   }

   private void mod(Player pl, Attribute at, double v, Operation op) {
      AttributeInstance in = pl.getAttribute(at);
      if (in != null) {
         AttributeModifier atual = in.getModifier(this.chave);
         if (atual == null || atual.getAmount() != v || atual.getOperation() != op) {
            if (atual != null) {
               in.removeModifier(this.chave);
            }

            if (v != 0.0) {
               in.addModifier(new AttributeModifier(this.chave, v, op));
            }
         }
      }
   }

   public void limpar(Player pl) {
      this.mod(pl, Attribute.SUBMERGED_MINING_SPEED, 0.0, Operation.ADD_NUMBER);
      this.mod(pl, Attribute.BLOCK_BREAK_SPEED, 0.0, Operation.MULTIPLY_SCALAR_1);
   }

   private void tique() {
      double terra = Math.max(0.05, Math.min(1.0, this.p.getConfig().getDouble("racas.tritao.mineracao-fora-dagua", 0.2)));

      for (Player pl : Bukkit.getOnlinePlayers()) {
         if (!this.tritao(pl)) {
            this.limpar(pl);
         } else {
            boolean naAgua = pl.isInWater();
            this.mod(pl, Attribute.SUBMERGED_MINING_SPEED, 0.8, Operation.ADD_NUMBER);
            if (naAgua) {
               this.mod(pl, Attribute.BLOCK_BREAK_SPEED, pl.isOnGround() ? 0.0 : 4.0, Operation.MULTIPLY_SCALAR_1);
            } else {
               this.mod(pl, Attribute.BLOCK_BREAK_SPEED, terra - 1.0, Operation.MULTIPLY_SCALAR_1);
            }
         }
      }
   }

   @EventHandler(
      priority = EventPriority.LOW,
      ignoreCancelled = true
   )
   public void colocar(BlockPlaceEvent e) {
      Player pl = e.getPlayer();
      if (pl.getGameMode() != GameMode.CREATIVE && this.tritao(pl) && !pl.isInWater()) {
         long agora = System.currentTimeMillis();
         long intervalo = this.p.getConfig().getLong("racas.tritao.intervalo-colocar-fora-dagua-ms", 500L);
         Long antes = this.ultimoBloco.get(pl.getUniqueId());
         if (antes != null && agora - antes < intervalo) {
            e.setCancelled(true);
            if (agora - this.avisado.getOrDefault(pl.getUniqueId(), 0L) > 4000L) {
               BarraAcao.enviar(pl, Component.text("Fora d'água suas mãos são desajeitadas: mais devagar.", NamedTextColor.AQUA));
               this.avisado.put(pl.getUniqueId(), agora);
            }
         } else {
            this.ultimoBloco.put(pl.getUniqueId(), agora);
         }
      }
   }

   @EventHandler
   public void saiu(PlayerQuitEvent e) {
      this.ultimoBloco.remove(e.getPlayer().getUniqueId());
      this.avisado.remove(e.getPlayer().getUniqueId());
   }
}
