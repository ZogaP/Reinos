package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

public final class Casa implements Listener {
   private final ReinosPlugin p;
   private final Map<UUID, BukkitTask> esperando = new HashMap<>();
   private final Map<UUID, Location> origem = new HashMap<>();
   private final Map<UUID, Long> recarga = new HashMap<>();

   public Casa(ReinosPlugin p) {
      this.p = p;
   }

   public void voltar(Player pl) {
      if (!this.p.getConfig().getBoolean("casa.ativo", true)) {
         pl.sendMessage(Component.text("/reino casa está desligado neste servidor.", NamedTextColor.GRAY));
      } else {
         Dados.Reino r = this.p.armazem.reinoDe(pl.getUniqueId());
         if (r != null && r.mundo != null) {
            World w = Bukkit.getWorld(r.mundo);
            if (w == null) {
               pl.sendMessage(Component.text("O mundo do seu reino não está carregado.", NamedTextColor.RED));
            } else if (this.p.aventura.emCombate(pl)) {
               pl.sendMessage(Component.text("Espere sair de combate.", NamedTextColor.RED));
            } else {
               long agora = System.currentTimeMillis();
               long livre = this.recarga.getOrDefault(pl.getUniqueId(), 0L);
               if (livre > agora) {
                  pl.sendMessage(Component.text("Você poderá voltar para casa em " + ((livre - agora) / 60000L + 1L) + " min.", NamedTextColor.RED));
               } else {
                  this.cancelar(pl.getUniqueId(), null);
                  int espera = Math.max(0, this.p.getConfig().getInt("casa.espera-segundos", 5));
                  this.origem.put(pl.getUniqueId(), pl.getLocation());
                  pl.sendMessage(Component.text("Voltando para " + r.nome + " em " + espera + " s. Não se mexa.", NamedTextColor.GOLD));
                  this.esperando.put(pl.getUniqueId(), Bukkit.getScheduler().runTaskLater(this.p, () -> this.chegar(pl, r, w), espera * 20L));
               }
            }
         } else {
            pl.sendMessage(Component.text("Você não tem reino para onde voltar.", NamedTextColor.RED));
         }
      }
   }

   private void chegar(Player pl, Dados.Reino r, World w) {
      this.esperando.remove(pl.getUniqueId());
      this.origem.remove(pl.getUniqueId());
      if (pl.isOnline()) {
         Location destino = w.getHighestBlockAt(r.x, r.z).getLocation().add(0.5, 1.0, 0.5);
         pl.teleportAsync(destino).thenAccept(ok -> {
            if (ok) {
               this.recarga.put(pl.getUniqueId(), System.currentTimeMillis() + this.p.getConfig().getLong("casa.recarga-minutos", 5L) * 60000L);
               w.playSound(destino, Sound.ENTITY_ENDERMAN_TELEPORT, 0.6F, 1.2F);
               w.spawnParticle(Particle.PORTAL, destino, 40, 0.4, 0.8, 0.4, 0.2);
               BarraAcao.enviar(pl, Component.text("Bem-vindo de volta a " + r.nome + ".", NamedTextColor.GOLD));
            }
         });
      }
   }

   private void cancelar(UUID u, String motivo) {
      BukkitTask t = this.esperando.remove(u);
      this.origem.remove(u);
      if (t != null) {
         t.cancel();
         Player pl = Bukkit.getPlayer(u);
         if (pl != null && motivo != null) {
            pl.sendMessage(Component.text("Volta para casa cancelada: " + motivo + ".", NamedTextColor.RED));
         }
      }
   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void mexeu(PlayerMoveEvent e) {
      Location o = this.origem.get(e.getPlayer().getUniqueId());
      if (o != null && e.hasChangedBlock()) {
         if (o.getWorld() != e.getTo().getWorld() || o.distanceSquared(e.getTo()) > 1.5) {
            this.cancelar(e.getPlayer().getUniqueId(), "você se mexeu");
         }
      }
   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void dano(EntityDamageEvent e) {
      if (e.getEntity() instanceof Player pl && this.esperando.containsKey(pl.getUniqueId())) {
         this.cancelar(pl.getUniqueId(), "você levou dano");
      }
   }

   @EventHandler
   public void saiu(PlayerQuitEvent e) {
      this.cancelar(e.getPlayer().getUniqueId(), null);
   }
}
