package br.reinos.servico;

import br.reinos.ReinosPlugin;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class Duelos implements CommandExecutor, Listener {
   private final ReinosPlugin p;
   private final Map<UUID, UUID> convites = new HashMap<>();
   private final Map<UUID, Long> convitesEm = new HashMap<>();
   private final Map<UUID, Duelos.Duelo> ativos = new HashMap<>();
   private final Map<UUID, Long> ultimoPvp = new HashMap<>();

   public Duelos(ReinosPlugin p) {
      this.p = p;
      Bukkit.getScheduler().runTaskTimer(p, this::vigiar, 20L, 20L);
   }

   public boolean duelando(Player x, Player y) {
      Duelos.Duelo d = this.ativos.get(x.getUniqueId());
      return d != null && d.tem(y.getUniqueId());
   }

   @Override
   public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
      if (s instanceof Player pl) {
         if (!this.p.getConfig().getBoolean("duelo.ativo", true)) {
            pl.sendMessage(Component.text("Duelos estão desligados.", NamedTextColor.GRAY));
            return true;
         } else if (a.length == 0) {
            pl.sendMessage(Component.text("Use /duelo <jogador>, /duelo aceitar, /duelo recusar ou /duelo desistir.", NamedTextColor.GRAY));
            return true;
         } else {
            String var6 = a[0].toLowerCase();
            switch (var6) {
               case "aceitar":
                  this.aceitar(pl);
                  break;
               case "recusar":
                  UUID de = this.convites.remove(pl.getUniqueId());
                  Player q = de == null ? null : Bukkit.getPlayer(de);
                  if (q != null) {
                     q.sendMessage(Component.text(pl.getName() + " recusou o duelo.", NamedTextColor.GRAY));
                  }

                  pl.sendMessage(Component.text(de == null ? "Nenhum convite." : "Convite recusado.", NamedTextColor.GRAY));
                  break;
               case "desistir":
                  Duelos.Duelo d = this.ativos.get(pl.getUniqueId());
                  if (d == null) {
                     pl.sendMessage(Component.text("Você não está em duelo.", NamedTextColor.GRAY));
                  } else {
                     this.terminar(d, d.outro(pl.getUniqueId()), pl.getName() + " desistiu");
                  }
                  break;
               default:
                  this.convidar(pl, a[0]);
            }

            return true;
         }
      } else {
         s.sendMessage("Só jogadores.");
         return true;
      }
   }

   private void convidar(Player pl, String nome) {
      Player alvo = Bukkit.getPlayerExact(nome);
      if (alvo != null && !alvo.equals(pl)) {
         if (!this.ativos.containsKey(pl.getUniqueId()) && !this.ativos.containsKey(alvo.getUniqueId())) {
            if (!pl.getWorld().equals(alvo.getWorld())
               || pl.getLocation().distance(alvo.getLocation()) > this.p.getConfig().getDouble("duelo.distancia-convite", 30.0)) {
               pl.sendMessage(Component.text("Chegue mais perto para convidar.", NamedTextColor.RED));
            } else if (!this.p.aventura.emCombate(pl) && !this.p.aventura.emCombate(alvo)) {
               this.convites.put(alvo.getUniqueId(), pl.getUniqueId());
               this.convitesEm.put(alvo.getUniqueId(), System.currentTimeMillis());
               pl.sendMessage(Component.text("Convite de duelo enviado para " + alvo.getName() + ".", NamedTextColor.GOLD));
               alvo.sendMessage(
                  Component.text(
                     "⚔ " + pl.getName() + " chamou você para um duelo. /duelo aceitar ou /duelo recusar (30 s). Ninguém morre nem perde itens.",
                     NamedTextColor.GOLD
                  )
               );
            } else {
               pl.sendMessage(Component.text("Não dá para duelar em combate.", NamedTextColor.RED));
            }
         } else {
            pl.sendMessage(Component.text("Alguém já está em duelo.", NamedTextColor.RED));
         }
      } else {
         pl.sendMessage(Component.text("Jogador não está online.", NamedTextColor.RED));
      }
   }

   private void aceitar(Player pl) {
      UUID de = this.convites.remove(pl.getUniqueId());
      Long em = this.convitesEm.remove(pl.getUniqueId());
      Player q = de == null ? null : Bukkit.getPlayer(de);
      if (q == null || em == null || System.currentTimeMillis() - em > 30000L) {
         pl.sendMessage(Component.text("Nenhum convite válido.", NamedTextColor.RED));
      } else if (!this.ativos.containsKey(q.getUniqueId()) && !this.ativos.containsKey(pl.getUniqueId())) {
         Duelos.Duelo d = new Duelos.Duelo(q.getUniqueId(), pl.getUniqueId(), System.currentTimeMillis());
         this.ativos.put(d.a(), d);
         this.ativos.put(d.b(), d);
         Bukkit.broadcast(Component.text("⚔ Duelo: " + q.getName() + " contra " + pl.getName() + "!", NamedTextColor.GOLD));
      } else {
         pl.sendMessage(Component.text("Alguém já está em duelo.", NamedTextColor.RED));
      }
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void golpe(EntityDamageEvent e) {
      if (e.getEntity() instanceof Player v) {
         Duelos.Duelo d = this.ativos.get(v.getUniqueId());
         if (d != null) {
            if (e instanceof EntityDamageByEntityEvent ed) {
               Player atk = autor(ed);
               if (atk != null && !d.tem(atk.getUniqueId())) {
                  e.setCancelled(true);
                  BarraAcao.enviar(atk, Component.text("Não atrapalhe o duelo.", NamedTextColor.RED));
                  return;
               }
            }

            if (e.getFinalDamage() >= v.getHealth()) {
               e.setCancelled(true);
               v.setHealth(1.0);
               Player venc = Bukkit.getPlayer(d.outro(v.getUniqueId()));
               this.terminar(d, d.outro(v.getUniqueId()), (venc == null ? "?" : venc.getName()) + " venceu " + v.getName());
            }
         }
      }
   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void marcar(EntityDamageByEntityEvent e) {
      if (e.getEntity() instanceof Player v) {
         Player atk = autor(e);
         if (atk != null && !atk.equals(v) && !this.duelando(atk, v)) {
            long agora = System.currentTimeMillis();
            this.ultimoPvp.put(v.getUniqueId(), agora);
            this.ultimoPvp.put(atk.getUniqueId(), agora);
         }
      }
   }

   private static Player autor(EntityDamageByEntityEvent e) {
      if (e.getDamager() instanceof Player pl) {
         return pl;
      } else {
         return e.getDamager() instanceof Projectile pr && pr.getShooter() instanceof Player pl ? pl : null;
      }
   }

   private void vigiar() {
      long agora = System.currentTimeMillis();
      this.convitesEm.entrySet().removeIf(c -> {
         boolean velho = agora - c.getValue() > 30000L;
         if (velho) {
            this.convites.remove(c.getKey());
         }

         return velho;
      });
      double max = this.p.getConfig().getDouble("duelo.distancia-max", 40.0);
      long dur = this.p.getConfig().getLong("duelo.duracao-max-segundos", 300L) * 1000L;

      for (Duelos.Duelo d : Map.copyOf(this.ativos).values()) {
         if (this.ativos.containsKey(d.a())) {
            Player a = Bukkit.getPlayer(d.a());
            Player b = Bukkit.getPlayer(d.b());
            if (a != null && b != null) {
               if (!a.getWorld().equals(b.getWorld()) || a.getLocation().distance(b.getLocation()) > max) {
                  this.terminar(d, null, "os duelistas se afastaram");
               } else if (agora - d.inicio() > dur) {
                  this.terminar(d, null, "acabou o tempo");
               }
            }
         }
      }
   }

   private void terminar(Duelos.Duelo d, UUID vencedor, String motivo) {
      this.ativos.remove(d.a());
      this.ativos.remove(d.b());

      for (UUID u : new UUID[]{d.a(), d.b()}) {
         Player pl = Bukkit.getPlayer(u);
         if (pl != null && !pl.isDead()) {
            AttributeInstance max = pl.getAttribute(Attribute.MAX_HEALTH);
            pl.setHealth(max == null ? 20.0 : max.getValue());
            pl.setFireTicks(0);
         }
      }

      Bukkit.broadcast(Component.text("⚔ Fim do duelo: " + motivo + (vencedor == null ? " (empate)." : "."), NamedTextColor.GOLD));
      if (vencedor != null && this.p.perfil != null) {
         this.p.perfil.somar(vencedor, Perfil.Stat.DUELOS, 1L);
      }

      if (vencedor != null && this.p.contratos != null) {
         Player pv = Bukkit.getPlayer(vencedor);
         if (pv != null) {
            this.p.contratos.registrarProgresso(pv, ContratosTorneio.TipoContrato.DUELOS, 1);
         }
      }
   }

   @EventHandler(
      priority = EventPriority.LOWEST
   )
   public void saiu(PlayerQuitEvent e) {
      Player pl = e.getPlayer();
      this.convites.remove(pl.getUniqueId());
      Duelos.Duelo d = this.ativos.get(pl.getUniqueId());
      if (d != null) {
         this.terminar(d, d.outro(pl.getUniqueId()), pl.getName() + " saiu do servidor");
      } else {
         Long t = this.ultimoPvp.remove(pl.getUniqueId());
         if (t != null && !pl.isDead() && this.p.getConfig().getBoolean("pvp.punir-fuga", true)) {
            if (this.p.utilidades == null || !this.p.getConfig().getBoolean("utilidades.anti-combat-log", true)) {
               if (System.currentTimeMillis() - t <= this.p.getConfig().getLong("pvp.segundos-em-combate", 15L) * 1000L) {
                  pl.setHealth(0.0);
                  Bukkit.broadcast(Component.text("☠ " + pl.getName() + " fugiu no meio da luta e morreu.", NamedTextColor.RED));
               }
            }
         }
      }
   }

   private record Duelo(UUID a, UUID b, long inicio) {
      boolean tem(UUID u) {
         return this.a.equals(u) || this.b.equals(u);
      }

      UUID outro(UUID u) {
         return this.a.equals(u) ? this.b : this.a;
      }
   }
}
