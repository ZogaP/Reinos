package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.regras.Mundo;
import br.reinos.regras.Regras;
import io.papermc.paper.scoreboard.numbers.NumberFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.ToDoubleFunction;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

public final class Painel implements Listener {
   private static final int LINHAS = 9;
   private final ReinosPlugin p;
   private final NamespacedKey kDesligado;
   private final Map<UUID, Scoreboard> quadros = new HashMap<>();

   public Painel(ReinosPlugin p) {
      this.p = p;
      this.kDesligado = new NamespacedKey(p, "painel_desligado");
      Bukkit.getScheduler().runTaskTimer(p, this::atualizarTodos, 40L, 40L);
   }

   private boolean ligado(Player pl) {
      Byte b = pl.getPersistentDataContainer().get(this.kDesligado, PersistentDataType.BYTE);
      return b != null ? b == 0 : this.p.getConfig().getBoolean("painel.ligado-por-padrao", true);
   }

   public void alternar(Player pl) {
      boolean agora = !this.ligado(pl);
      pl.getPersistentDataContainer().set(this.kDesligado, PersistentDataType.BYTE, (byte)(agora ? 0 : 1));
      if (agora) {
         this.atualizar(pl);
         pl.sendMessage(Component.text("Painel do reino ligado. /reino painel desliga.", NamedTextColor.GRAY));
      } else {
         this.tirar(pl);
         pl.sendMessage(Component.text("Painel do reino desligado. /reino painel liga de novo.", NamedTextColor.GRAY));
      }
   }

   private void tirar(Player pl) {
      Scoreboard q = this.quadros.remove(pl.getUniqueId());
      if (q != null && pl.getScoreboard() == q) {
         pl.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
      }
   }

   @EventHandler
   public void saiu(PlayerQuitEvent e) {
      this.quadros.remove(e.getPlayer().getUniqueId());
   }

   private void atualizarTodos() {
      for (Player pl : Bukkit.getOnlinePlayers()) {
         if (this.ligado(pl)) {
            this.atualizar(pl);
         } else if (this.quadros.containsKey(pl.getUniqueId())) {
            this.tirar(pl);
         }
      }
   }

   private void atualizar(Player pl) {
      Scoreboard q = this.quadros.get(pl.getUniqueId());
      if (q == null || pl.getScoreboard() != q) {
         if (q != null && pl.getScoreboard() != Bukkit.getScoreboardManager().getMainScoreboard()) {
            return;
         }

         q = Bukkit.getScoreboardManager().getNewScoreboard();
         Objective o = q.registerNewObjective("reinos", Criteria.DUMMY, Component.text("⚜ REINOS", NamedTextColor.GOLD, TextDecoration.BOLD));
         o.setDisplaySlot(DisplaySlot.SIDEBAR);
         o.numberFormat(NumberFormat.blank());

         for (int i = 0; i < 9; i++) {
            o.getScore("l" + i).setScore(9 - i);
         }

         this.quadros.put(pl.getUniqueId(), q);
         pl.setScoreboard(q);
      }

      Objective o = q.getObjective("reinos");
      if (o != null) {
         List<Component> l = this.linhas(pl);

         for (int i = 0; i < 9; i++) {
            o.getScore("l" + i).customName((Component)(i < l.size() ? l.get(i) : Component.empty()));
         }
      }
   }

   private List<Component> linhas(Player pl) {
      List<Component> l = new ArrayList<>();
      Dados.Jogador j = this.p.armazem.jogadores.get(pl.getUniqueId());
      Dados.Reino r = this.p.armazem.reinoDe(pl.getUniqueId());
      if (r == null) {
         l.add(Component.text("Sem reino", NamedTextColor.GRAY));
         l.add(Component.text("/reino fundar <nome>", NamedTextColor.DARK_GRAY));
      } else {
         String estrela = this.p.contratos != null && this.p.contratos.ehCampeaoSemanal(r) ? "★ " : "";
         l.add(Component.text(estrela + r.nome, NamedTextColor.GOLD));
         l.add(par("Nível ", r.nivel + " · " + Regras.nomeNivel(r.nivel)));
         l.add(par("Tesouro ", formatar(r.tesouro) + " coroas"));
         l.add(par("Cidadãos ", r.cidadaos() + " · lealdade " + r.lealdade + "%"));
      }

      if (j != null) {
         l.add(par("Suas coroas ", formatar(j.coroas)));
      }

      if (r != null && this.p.necessidades != null) {
         Component nec = this.p.necessidades.linhaPainel(r);
         if (nec != null) {
            l.add(nec);
         }
      }

      if (this.p.estacoes != null) {
         Estacoes.Estacao es = this.p.estacoes.atual();
         l.add(Component.text(es.icone + " " + es.nome + " (Dia " + this.p.estacoes.diaNaEstacao() + "/" + this.p.estacoes.diasPorEstacao() + ")", es.cor));
      } else {
         l.add(Component.text(" "));
      }

      l.add(Component.text("Você está em", NamedTextColor.GRAY));
      l.add(this.aqui(pl.getLocation(), r));
      return l;
   }

   private Component aqui(Location loc, Dados.Reino meu) {
      Dados.Reino d = this.p.reinos.reinoEm(loc.getWorld().getName(), loc.getBlockX(), loc.getBlockZ());
      if (d == null) {
         return Component.text("terras livres", NamedTextColor.GREEN);
      } else if (d == meu) {
         return Component.text(d.nome + " (seu)", NamedTextColor.GOLD);
      } else {
         Mundo.Relacao rel = meu == null ? Mundo.Relacao.NEUTRO : this.p.armazem.relacao(meu.id, d.id);

         return switch (rel) {
            case GUERRA -> Component.text(d.nome + " · guerra", NamedTextColor.RED);
            case ALIANCA -> Component.text(d.nome + " · aliado", NamedTextColor.AQUA);
            case TREGUA -> Component.text(d.nome + " · trégua", NamedTextColor.YELLOW);
            default -> Component.text(d.nome, NamedTextColor.WHITE);
         };
      }
   }

   private static Component par(String rotulo, String valor) {
      return Component.textOfChildren(Component.text(rotulo, NamedTextColor.GRAY), Component.text(valor, NamedTextColor.WHITE));
   }

   static String formatar(double v) {
      long n = Math.round(v);
      return Math.abs(n) >= 10000L ? String.format(Locale.ROOT, "%.1fk", n / 1000.0).replace('.', ',') : String.valueOf(n);
   }

   public static List<Dados.Reino> ordenar(Collection<Dados.Reino> reinos, Painel.Criterio c) {
      List<Dados.Reino> l = new ArrayList<>(reinos);
      l.sort(Comparator.comparingDouble(c.valor).reversed().thenComparing(r -> r.nome == null ? "" : r.nome));
      return l;
   }

   public void ranking(Player pl, String[] a) {
      Painel.Criterio c = Painel.Criterio.de(a.length > 1 ? a[1] : null);
      List<Dados.Reino> l = ordenar(this.p.armazem.reinos.values(), c);
      Dados.Reino meu = this.p.armazem.reinoDe(pl.getUniqueId());
      pl.sendMessage(Component.text("— Ranking de reinos por " + c.nome + " —", NamedTextColor.GOLD));

      for (int i = 0; i < l.size(); i++) {
         Dados.Reino r = l.get(i);
         if (i < 10 || r == meu) {
            if (i >= 10) {
               pl.sendMessage(Component.text("…", NamedTextColor.DARK_GRAY));
            }
            String valor = switch (c) {
               case NIVEL -> "nível " + r.nivel + " (" + Regras.nomeNivel(r.nivel) + ")";
               case POPULACAO -> r.membros.size() + r.cidadaos() + " habitantes";
               case RIQUEZA -> formatar(r.tesouro) + " coroas";
            };
            NamedTextColor cor = r == meu ? NamedTextColor.GOLD : (i < 3 ? NamedTextColor.YELLOW : NamedTextColor.WHITE);
            pl.sendMessage(
               Component.textOfChildren(
                  Component.text(i + 1 + ". ", NamedTextColor.GRAY),
                  Component.text(r.nome + (r.npc ? " (aldeia)" : ""), cor),
                  Component.text(" — " + valor, NamedTextColor.GRAY)
               )
            );
         }
      }

      pl.sendMessage(Component.text("Outros: /reino ranking nivel | populacao | riqueza", NamedTextColor.DARK_GRAY));
   }

   public static enum Criterio {
      NIVEL("nível", r -> r.nivel * 1.0E12 - r.nivelDesde / 1000.0),
      POPULACAO("população", r -> r.membros.size() + r.cidadaos()),
      RIQUEZA("tesouro", r -> r.tesouro);

      final String nome;
      final ToDoubleFunction<Dados.Reino> valor;

      private Criterio(String nome, ToDoubleFunction<Dados.Reino> valor) {
         this.nome = nome;
         this.valor = valor;
      }

      static Painel.Criterio de(String s) {
         if (s == null) {
            return NIVEL;
         } else {
            String var1 = s.toLowerCase(Locale.ROOT);

            return switch (var1) {
               case "populacao", "população", "pop" -> POPULACAO;
               case "riqueza", "tesouro", "coroas" -> RIQUEZA;
               default -> NIVEL;
            };
         }
      }
   }
}
