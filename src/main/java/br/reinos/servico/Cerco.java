package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.regras.Mundo;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.bossbar.BossBar.Color;
import net.kyori.adventure.bossbar.BossBar.Overlay;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Display.Billboard;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

public final class Cerco implements Listener, CommandExecutor, TabCompleter {
   private static final long DURACAO_CERCO_MS = 900000L;
   private static final long RECARGA_ALVO_MS = 7200000L;
   private static final int META_PONTOS = 100;
   private final ReinosPlugin p;
   private Cerco.CercoAtivo ativo = null;
   private final Map<String, Long> recargaDefensor = new HashMap<>();

   public Cerco(ReinosPlugin p) {
      this.p = p;
   }

   public void iniciar() {
      Bukkit.getPluginManager().registerEvents(this, this.p);
      Bukkit.getScheduler().runTaskTimer(this.p, this::tique, 20L, 20L);
   }

   private void tique() {
      Cerco.CercoAtivo c = this.ativo;
      if (c != null) {
         Dados.Reino atk = this.p.armazem.reinos.get(c.atacanteId);
         Dados.Reino def = this.p.armazem.reinos.get(c.defensorId);
         if (atk != null && def != null && this.p.diplomacia.relacao(atk, def) == Mundo.Relacao.GUERRA) {
            long agora = System.currentTimeMillis();
            long faltaSeg = Math.max(0L, (c.terminaEm - agora) / 1000L);
            int nAtk = 0;
            int nDef = 0;

            for (Player pl : c.bandeira.getWorld().getPlayers()) {
               if (pl.getGameMode() == GameMode.SURVIVAL && !pl.isDead() && pl.getLocation().distanceSquared(c.bandeira) <= 144.0) {
                  Dados.Reino r = this.p.armazem.reinoDe(pl.getUniqueId());
                  if (r != null) {
                     if (r.id.equals(atk.id) || this.p.diplomacia.relacao(r, atk) == Mundo.Relacao.ALIANCA) {
                        nAtk++;
                     } else if (r.id.equals(def.id) || this.p.diplomacia.relacao(r, def) == Mundo.Relacao.ALIANCA) {
                        nDef++;
                     }
                  }
               }
            }

            if (nAtk > nDef) {
               c.ptsAtacante += 2;
            } else if (nDef > nAtk) {
               c.ptsDefensor += 2;
            }

            c.barra
               .name(
                  (Component)Component.text(
                     "⚔ CERCO: "
                        + atk.nome
                        + " ["
                        + c.ptsAtacante
                        + "] vs "
                        + def.nome
                        + " ["
                        + c.ptsDefensor
                        + "] · "
                        + faltaSeg / 60L
                        + ":"
                        + String.format("%02d", faltaSeg % 60L),
                     NamedTextColor.GOLD
                  )
               );
            c.barra.progress((float)Math.max(0.0, Math.min(1.0, Math.max(c.ptsAtacante, c.ptsDefensor) / 100.0)));

            for (Player plx : Bukkit.getOnlinePlayers()) {
               plx.showBossBar(c.barra);
            }

            if (c.ptsAtacante >= 100) {
               this.encerrar(atk, "dominou o Estandarte de Cerco");
            } else if (c.ptsDefensor >= 100) {
               this.encerrar(def, "repeliu o cerco na fronteira");
            } else if (agora >= c.terminaEm) {
               this.encerrar(c.ptsAtacante > c.ptsDefensor ? atk : def, "tempo esgotado");
            }
         } else {
            this.encerrar(null, "a guerra terminou");
         }
      }
   }

   private void encerrar(Dados.Reino vencedor, String motivo) {
      Cerco.CercoAtivo c = this.ativo;
      if (c != null) {
         this.ativo = null;

         for (Player pl : Bukkit.getOnlinePlayers()) {
            pl.hideBossBar(c.barra);
         }

         if (c.hologramaId != null && Bukkit.getEntity(c.hologramaId) != null) {
            Bukkit.getEntity(c.hologramaId).remove();
         }

         if (c.bandeira.getBlock().getType().name().endsWith("_BANNER")) {
            c.bandeira.getBlock().setType(Material.AIR, false);
         }

         Dados.Reino atk = this.p.armazem.reinos.get(c.atacanteId);
         Dados.Reino def = this.p.armazem.reinos.get(c.defensorId);
         if (vencedor != null && atk != null && def != null) {
            if (vencedor.id.equals(atk.id)) {
               double saque = Math.min(800.0, (double)Math.round(def.tesouro * 0.2));
               def.tesouro = Math.max(0.0, def.tesouro - saque);
               double premio = Math.max(150.0, saque);
               atk.tesouro += premio;
               Bukkit.broadcast(
                  Component.text(
                     "⚔ CERCO VENCIDO POR " + atk.nome + " (" + motivo + ")! Indenização: +" + Diplomacia.fmt(premio) + " coroas!", NamedTextColor.GOLD
                  )
               );
            } else {
               def.tesouro += 250.0;
               def.lealdade = Math.min(100, def.lealdade + 15);
               Bukkit.broadcast(
                  Component.text(
                     "\ud83d\udee1 " + def.nome + " DEFENDEU O CERCO (" + motivo + ")! +250 coroas no tesouro e +15% felicidade!", NamedTextColor.GREEN
                  )
               );
            }

            this.p.armazem.salvar();
         }
      }
   }

   @EventHandler(
      priority = EventPriority.MONITOR
   )
   public void abateNoCerco(PlayerDeathEvent e) {
      Cerco.CercoAtivo c = this.ativo;
      if (c != null && e.getEntity().getKiller() != null) {
         if (e.getEntity().getWorld().equals(c.bandeira.getWorld()) && !(e.getEntity().getLocation().distanceSquared(c.bandeira) > 1600.0)) {
            Dados.Reino rk = this.p.armazem.reinoDe(e.getEntity().getKiller().getUniqueId());
            if (rk != null) {
               if (rk.id.equals(c.atacanteId)) {
                  c.ptsAtacante += 15;
               } else if (rk.id.equals(c.defensorId)) {
                  c.ptsDefensor += 15;
               }
            }
         }
      }
   }

   private Dados.Reino acharReino(String nome) {
      for (Dados.Reino r : this.p.armazem.reinos.values()) {
         if (r.nome.equalsIgnoreCase(nome)) {
            return r;
         }
      }

      return null;
   }

   @Override
   public boolean onCommand(CommandSender s, Command cmd, String label, String[] args) {
      if (s instanceof Player pl) {
         if (args.length >= 2 && args[0].equalsIgnoreCase("iniciar")) {
            if (this.ativo != null) {
               pl.sendMessage(Component.text("Já existe um Cerco oficial em andamento!", NamedTextColor.RED));
               return true;
            } else {
               Dados.Reino meu = this.p.armazem.reinoDe(pl.getUniqueId());
               Dados.Reino alvo = this.acharReino(args[1]);
               if (meu == null || alvo == null || alvo.npc || meu.id.equals(alvo.id)) {
                  pl.sendMessage(Component.text("Use /cerco iniciar <reino_inimigo>.", NamedTextColor.RED));
                  return true;
               } else if (this.p.diplomacia.relacao(meu, alvo) != Mundo.Relacao.GUERRA) {
                  pl.sendMessage(Component.text("Vocês precisam estar em GUERRA oficial (/diplomacia) para iniciar um Cerco!", NamedTextColor.RED));
                  return true;
               } else {
                  boolean defOn = alvo.membros.stream().anyMatch(u -> Bukkit.getPlayer(u) != null);
                  if (!defOn && !pl.hasPermission("reinos.admin")) {
                     pl.sendMessage(
                        Component.text("Pelo menos 1 membro de " + alvo.nome + " precisa estar online para iniciar um Cerco justo!", NamedTextColor.RED)
                     );
                     return true;
                  } else {
                     long falta = this.recargaDefensor.getOrDefault(alvo.id, 0L) - System.currentTimeMillis();
                     if (falta > 0L && !pl.hasPermission("reinos.admin")) {
                        pl.sendMessage(Component.text(alvo.nome + " tem proteção pós-cerco por mais " + (falta / 60000L + 1L) + " min.", NamedTextColor.YELLOW));
                        return true;
                     } else {
                        Location centroDef = this.p.vida.centro(alvo);
                        if (centroDef == null) {
                           return true;
                        } else {
                           World w = centroDef.getWorld();
                           int bx = centroDef.getBlockX() + alvo.raio();
                           int bz = centroDef.getBlockZ();
                           int by = Math.max(63, w.getHighestBlockYAt(bx, bz) + 1);
                           Location banner = new Location(w, bx + 0.5, by, bz + 0.5);
                           banner.getBlock().setType(Material.RED_BANNER, false);
                           BossBar bar = BossBar.bossBar(
                              (Component)Component.text("⚔ CERCO: " + meu.nome + " vs " + alvo.nome, NamedTextColor.GOLD), 0.0F, Color.RED, Overlay.NOTCHED_10
                           );
                           Cerco.CercoAtivo ca = new Cerco.CercoAtivo(meu.id, alvo.id, banner, bar, System.currentTimeMillis() + 900000L);
                           TextDisplay td = w.spawn(
                              banner.clone().add(0.0, 2.3, 0.0),
                              TextDisplay.class,
                              dx -> {
                                 dx.text(
                                    Component.text("⚔ ESTANDARTE DE CERCO\n", NamedTextColor.RED)
                                       .append(Component.text(meu.nome + " vs " + alvo.nome, NamedTextColor.GOLD))
                                 );
                                 dx.setBillboard(Billboard.CENTER);
                                 dx.setShadowed(true);
                              }
                           );
                           ca.hologramaId = td.getUniqueId();
                           this.ativo = ca;
                           this.recargaDefensor.put(alvo.id, System.currentTimeMillis() + 7200000L);
                           Bukkit.broadcast(Component.text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.DARK_RED));
                           Bukkit.broadcast(Component.text(" ⚔ CERCO OFICIAL INICIADO: " + meu.nome + " sitiou " + alvo.nome + "!", NamedTextColor.RED));
                           Bukkit.broadcast(
                              Component.text(
                                 " Estandarte na fronteira: [" + bx + ", " + by + ", " + bz + "] · Duração: 15 min (Meta: 100 pts)!", NamedTextColor.GOLD
                              )
                           );
                           Bukkit.broadcast(Component.text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.DARK_RED));
                           return true;
                        }
                     }
                  }
               }
            }
         } else {
            if (this.ativo == null) {
               pl.sendMessage(Component.text("⚔ Nenhum Cerco em andamento. Em guerra, use /cerco iniciar <reino>!", NamedTextColor.GRAY));
            } else {
               Dados.Reino a = this.p.armazem.reinos.get(this.ativo.atacanteId);
               Dados.Reino d = this.p.armazem.reinos.get(this.ativo.defensorId);
               pl.sendMessage(
                  Component.text(
                     "⚔ Cerco ativo: "
                        + (a == null ? "?" : a.nome)
                        + " ["
                        + this.ativo.ptsAtacante
                        + "] vs "
                        + (d == null ? "?" : d.nome)
                        + " ["
                        + this.ativo.ptsDefensor
                        + "] em ["
                        + this.ativo.bandeira.getBlockX()
                        + ", "
                        + this.ativo.bandeira.getBlockY()
                        + ", "
                        + this.ativo.bandeira.getBlockZ()
                        + "]!",
                     NamedTextColor.GOLD
                  )
               );
            }

            return true;
         }
      } else {
         s.sendMessage("Use dentro do jogo.");
         return true;
      }
   }

   @Override
   public List<String> onTabComplete(CommandSender s, Command cmd, String alias, String[] args) {
      if (args.length == 1) {
         return List.of("iniciar", "status");
      } else {
         return args.length == 2 && args[0].equalsIgnoreCase("iniciar")
            ? this.p.armazem.reinos.values().stream().filter(r -> !r.npc).map(r -> r.nome).toList()
            : List.of();
      }
   }

   private static final class CercoAtivo {
      final String atacanteId;
      final String defensorId;
      final Location bandeira;
      final BossBar barra;
      UUID hologramaId;
      int ptsAtacante;
      int ptsDefensor;
      final long terminaEm;

      CercoAtivo(String atacanteId, String defensorId, Location bandeira, BossBar barra, long terminaEm) {
         this.atacanteId = atacanteId;
         this.defensorId = defensorId;
         this.bandeira = bandeira;
         this.barra = barra;
         this.terminaEm = terminaEm;
      }
   }
}
