package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import br.reinos.regras.EconomiaVila;
import br.reinos.regras.Intriga;
import br.reinos.regras.Mundo;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

public final class NecessidadesVila implements Listener, CommandExecutor {
   private final ReinosPlugin p;
   private final Map<String, Long> ultimoAlertaReino = new HashMap<>();

   public NecessidadesVila(ReinosPlugin p) {
      this.p = p;
   }

   public void iniciar() {
      Bukkit.getPluginManager().registerEvents(this, this.p);
      Bukkit.getScheduler().runTaskTimer(this.p, this::tiqueAlertas, 600L, 1200L);
   }

   public NecessidadesVila.Resumo diagnosticar(Dados.Reino r) {
      int cid = Math.max(1, r.cidadaos());
      int comidaAtual = (int)Math.floor(this.p.intrigas.comidaDisponivel(r));
      int comidaIdeal = cid * 3;
      int consumoInverno = Math.max(2, cid * 2);
      boolean exigirCasas = !r.npc && this.p.getConfig().getBoolean("cidadaos.exigir-casa", true);
      int casasAtuais = this.p.evolucao != null
         ? this.p.evolucao.casasParaCidadaos(r)
         : (r.casasConstruidas >= 0 ? r.casasConstruidas : cid);
      int felAtual = r.lealdade;
      int felAlvo = this.p.intrigas.alvoLealdade(r);
      boolean temBau = this.p.estoqueBau != null && this.p.estoqueBau.temBau(r);
      int guardasVivos = this.p.vida != null ? this.p.vida.entidades(r, "guarda").size() : 0;
      NecessidadesVila.Severidade sevComida = comidaAtual < cid
         ? NecessidadesVila.Severidade.CRITICO
         : (comidaAtual < comidaIdeal ? NecessidadesVila.Severidade.ATENCAO : NecessidadesVila.Severidade.OK);
      NecessidadesVila.Severidade sevCasas = (exigirCasas || r.casasConstruidas >= 0) && casasAtuais < cid
         ? (casasAtuais == 0 ? NecessidadesVila.Severidade.CRITICO : NecessidadesVila.Severidade.ATENCAO)
         : NecessidadesVila.Severidade.OK;
      NecessidadesVila.Severidade sevFel = felAtual >= 40 && felAlvo >= 40
         ? (felAtual >= 58 && felAlvo >= 55 ? NecessidadesVila.Severidade.OK : NecessidadesVila.Severidade.ATENCAO)
         : NecessidadesVila.Severidade.CRITICO;
      List<String> alertas = new ArrayList<>();
      String painel = null;
      if (sevComida == NecessidadesVila.Severidade.CRITICO) {
         int falta = Math.max(1, comidaIdeal - comidaAtual);
         alertas.add(
            "\ud83c\udf5e FOME CRÍTICA! Estoque de comida: "
               + comidaAtual
               + "/"
               + comidaIdeal
               + " (deposite +"
               + falta
               + " pães/alimentos no Baú de Estoque ou /reino depositar!)."
         );
         painel = "⚠ Falta comida (" + comidaAtual + "/" + comidaIdeal + ")";
      } else if (sevComida == NecessidadesVila.Severidade.ATENCAO) {
         int falta = Math.max(1, comidaIdeal - comidaAtual);
         alertas.add(
            "\ud83c\udf5e Comida ficando baixa (" + comidaAtual + "/" + comidaIdeal + "). Deposite +" + falta + " alimentos para evitar queda de felicidade!"
         );
         if (painel == null) {
            painel = "⚠ Comida baixa (" + comidaAtual + "/" + comidaIdeal + ")";
         }
      }

      if (this.p.estacoes != null && this.p.estacoes.atual() == Estacoes.Estacao.OUTONO && comidaAtual < consumoInverno * 2) {
         alertas.add("❄ Inverno chegando! Estoque pelo menos " + consumoInverno * 2 + " alimentos antes do frio (consumo extra: " + consumoInverno + "/dia).");
      }

      if (sevCasas != NecessidadesVila.Severidade.OK) {
         int faltaCasas = Math.max(1, cid - casasAtuais);
         alertas.add("\ud83c\udfe0 Faltam " + faltaCasas + " casa(s) (cama + teto + porta) para todos os " + cid + " cidadãos morarem na vila!");
         if (painel == null) {
            painel = "⚠ Faltam " + faltaCasas + " casa(s)";
         }
      }

      if (sevFel == NecessidadesVila.Severidade.CRITICO) {
         alertas.add(
            "\ud83d\ude20 Felicidade crítica ("
               + felAtual
               + "% → tende a "
               + felAlvo
               + "%): risco de fuga! Reduza impostos/cota (/reino cota), abasteça comida ou faça /festival!"
         );
         if (painel == null) {
            painel = "⚠ Povo revoltado (" + felAtual + "%)";
         }
      } else if (sevFel == NecessidadesVila.Severidade.ATENCAO && felAlvo < felAtual) {
         alertas.add("\ud83d\ude10 Felicidade caindo (" + felAtual + "% → tende a " + felAlvo + "%). Veja os motivos em /reino necessidades!");
         if (painel == null) {
            painel = "⚠ Lealdade caindo → " + felAlvo + "%";
         }
      }

      if (!temBau && r.bauEstoque == null) {
         alertas.add("\ud83d\udce6 Nenhum Baú de Estoque vinculado! Mire num baú da vila e use /reino estoque.");
         if (painel == null) {
            painel = "⚠ Defina /reino estoque";
         }
      }

      return new NecessidadesVila.Resumo(
         comidaAtual, comidaIdeal, consumoInverno, casasAtuais, cid, felAtual, felAlvo, temBau, guardasVivos, sevComida, sevCasas, sevFel, painel, alertas
      );
   }

   public Component linhaPainel(Dados.Reino r) {
      if (r != null && !r.npc) {
         NecessidadesVila.Resumo res = this.diagnosticar(r);
         if (res.alertaCurtoPainel() == null) {
            return Component.text("✔ Povo satisfeito", NamedTextColor.GREEN);
         } else {
            boolean crit = res.sevComida() == NecessidadesVila.Severidade.CRITICO || res.sevFelicidade() == NecessidadesVila.Severidade.CRITICO;
            return Component.text(res.alertaCurtoPainel(), crit ? NamedTextColor.RED : NamedTextColor.YELLOW);
         }
      } else {
         return null;
      }
   }

   private void tiqueAlertas() {
      long agora = System.currentTimeMillis();

      for (Dados.Reino r : this.p.armazem.reinos.values()) {
         if (!r.npc && agora - this.ultimoAlertaReino.getOrDefault(r.id, 0L) >= 600000L) {
            List<Player> online = new ArrayList<>();

            for (UUID u : r.membros) {
               Player pl = Bukkit.getPlayer(u);
               if (pl != null) {
                  online.add(pl);
               }
            }

            if (!online.isEmpty()) {
               NecessidadesVila.Resumo res = this.diagnosticar(r);
               if (!res.alertasChat().isEmpty()) {
                  this.ultimoAlertaReino.put(r.id, agora);

                  for (Player pl : online) {
                     pl.sendMessage(Component.text("━━━ \ud83d\udce2 Necessidades de " + r.nome + " ━━━", NamedTextColor.GOLD));

                     for (String a : res.alertasChat()) {
                        pl.sendMessage(Component.text(" " + a, NamedTextColor.YELLOW));
                     }

                     pl.sendMessage(Component.text(" Use /reino necessidades para ver o painel completo.", NamedTextColor.GRAY));
                  }
               }
            }
         }
      }
   }

   private static TextColor cor(NecessidadesVila.Severidade s) {
      return switch (s) {
         case OK -> NamedTextColor.GREEN;
         case ATENCAO -> NamedTextColor.YELLOW;
         case CRITICO -> NamedTextColor.RED;
      };
   }

   private static String selo(NecessidadesVila.Severidade s) {
      return switch (s) {
         case OK -> "\ud83d\udfe2 TUDO CERTO";
         case ATENCAO -> "\ud83d\udfe1 ATENÇÃO";
         case CRITICO -> "\ud83d\udd34 URGENTE";
      };
   }

   private static ItemStack icone(Material m, String nome, TextColor cor, List<String> lore, boolean brilho) {
      ItemStack it = new ItemStack(m);
      it.setData(DataComponentTypes.ITEM_NAME, Component.text(nome, cor));
      it.setData(
         DataComponentTypes.LORE,
         ItemLore.lore(lore.stream().map(s -> Component.text(s, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false)).toList())
      );
      if (brilho) {
         it.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
      }

      it.unsetData(DataComponentTypes.ATTRIBUTE_MODIFIERS);
      return it;
   }

   public void abrir(Player pl) {
      Dados.Reino r = this.p.armazem.reinoDe(pl.getUniqueId());
      if (r == null) {
         pl.sendMessage(Component.text("Você precisa fazer parte de um reino para ver as necessidades da vila.", NamedTextColor.RED));
      } else {
         this.p.reinos.produzir(r);
         this.p.intrigas.povo(r);
         NecessidadesVila.Resumo res = this.diagnosticar(r);
         NecessidadesVila.HolderNec h = new NecessidadesVila.HolderNec(r.id);
         Inventory inv = Bukkit.createInventory(h, 27, Component.text("Necessidades · " + r.nome));
         h.inv = inv;
         int faltaComida = Math.max(0, res.comidaIdeal() - res.comidaAtual());
         inv.setItem(
            10,
            icone(
               Material.BREAD,
               "\ud83c\udf5e Comida do Povo · " + selo(res.sevComida()),
               cor(res.sevComida()),
               List.of(
                  "Disponível agora: " + res.comidaAtual() + " / " + res.comidaIdeal() + " recomendados",
                  "Consumo diário no Inverno: " + res.consumoInverno + " alimentos/dia",
                  faltaComida > 0 ? "Faltam +" + faltaComida + " alimentos para felicidade máxima!" : "✔ Povo bem alimentado!",
                  "Dica: coloque pães/comida no Baú de Estoque ou /reino depositar."
               ),
               res.sevComida() == NecessidadesVila.Severidade.CRITICO
            )
         );
         int faltaCasas = Math.max(0, res.cidadaosAlvo() - res.casasAtuais());
         inv.setItem(
            11,
            icone(
               Material.RED_BED,
               "\ud83c\udfe0 Moradias · " + selo(res.sevCasas()),
               cor(res.sevCasas()),
               List.of(
                  "Casas detectadas: " + res.casasAtuais() + " / " + res.cidadaosAlvo() + " cidadãos",
                  faltaCasas > 0 ? "Construa +" + faltaCasas + " casa(s) (cama + teto + porta)!" : "✔ Todos os cidadãos têm teto!",
                  "Dica: use /reino bairro e /reino casaprivada para organizar onde moram."
               ),
               res.sevCasas() == NecessidadesVila.Severidade.CRITICO
            )
         );
         double cpc = (double)res.comidaAtual() / Math.max(1, res.cidadaosAlvo());
         int modComida = cpc < 1.0 ? -35 : (cpc < 3.0 ? -10 : 0);
         int modTaxa = (int)Math.round(-(r.taxa - 1.0) * 40.0);
         int modCota = EconomiaVila.ajusteFelicidadePorCota(r.cotaVila);
         long t = this.p.armazem.agora();
         List<String> loreFel = new ArrayList<>();
         loreFel.add("Atual: " + res.felicidadeAtual() + "% (" + Intriga.humor(res.felicidadeAtual()) + ") → tende a " + res.felicidadeAlvo() + "%");
         loreFel.add("");
         loreFel.add("Extrato detalhado:");
         loreFel.add(" • Base da vila: +70%");
         loreFel.add(" • Comida: " + (modComida == 0 ? "0% (OK)" : modComida + "%"));
         loreFel.add(" • Impostos (" + r.taxa + "x): " + (modTaxa >= 0 ? "+" + modTaxa : modTaxa) + "%");
         loreFel.add(" • Cota (" + r.cotaVila + "%): " + (modCota >= 0 ? "+" + modCota : modCota) + "%");
         if (t < r.festaAte) {
            loreFel.add(" • Festival ativo: +15%");
         }

         boolean guerra = this.p
            .armazem
            .reinos
            .values()
            .stream()
            .anyMatch(o -> !o.id.equals(r.id) && this.p.armazem.relacao(r.id, o.id) == Mundo.Relacao.GUERRA);
         if (guerra) {
            loreFel.add(" • Em guerra: -10%");
         }

         inv.setItem(
            12,
            icone(
               Material.GOLDEN_APPLE,
               "\ud83d\ude0a Felicidade · " + selo(res.sevFelicidade()),
               cor(res.sevFelicidade()),
               loreFel,
               res.sevFelicidade() == NecessidadesVila.Severidade.CRITICO
            )
         );
         inv.setItem(
            14,
            icone(
               Material.COMPARATOR,
               "⚖ Cota & Impostos",
               NamedTextColor.GOLD,
               List.of(
                  "Cota da vila: " + r.cotaVila + "% (padrão justo: 50%)", "Imposto: " + r.taxa + "x (padrão justo: 1,0x)", "", "▶ Clique para ajustar agora!"
               ),
               false
            )
         );
         NecessidadesVila.Severidade sevBau = res.temBauEstoque() ? NecessidadesVila.Severidade.OK : NecessidadesVila.Severidade.ATENCAO;
         inv.setItem(
            15,
            icone(
               Material.CHEST,
               "\ud83d\udce6 Baú de Estoque · " + selo(sevBau),
               cor(sevBau),
               List.of(
                  res.temBauEstoque() ? "✔ Baú físico vinculado e ativo!" : "⚠ Nenhum baú físico vinculado!",
                  "Local: " + (r.bauEstoque == null ? "não definido" : r.bauEstoque),
                  "Dica: mire num Baú ou Barril e use /reino estoque."
               ),
               false
            )
         );
         Raca raca = this.p.vida != null ? this.p.vida.racaDo(r) : Raca.HUMANO;
         String estTxt = this.p.estacoes != null ? this.p.estacoes.atual().icone + " " + this.p.estacoes.atual().nome : "Normal";
         List<String> loreSeg = new ArrayList<>();
         loreSeg.add("Guardas da Vila ativos: " + res.guardasVivos());
         loreSeg.add("Estação atual: " + estTxt);
         if (raca != null && (raca.queimaNoSol() || raca == Raca.ELFO_SOMBRIO)) {
            loreSeg.add("☀ Raça sensível ao sol: use Obelisco do Eclipse ou teto!");
         }

         if (this.p.monumentos != null) {
            loreSeg.add("Quartel: " + (this.p.monumentos.tem(r, Monumentos.TipoMonumento.QUARTEL) ? "✔ Ativo (+2 guardas)" : "Não construído (/monumentos)"));
         }

         inv.setItem(16, icone(Material.SHIELD, "\ud83d\udee1 Segurança & Clima", NamedTextColor.AQUA, loreSeg, false));
         inv.setItem(
            22,
            icone(
               Material.FIREWORK_ROCKET,
               "\ud83c\udf86 Dar um Festival (+25% Felicidade)",
               NamedTextColor.LIGHT_PURPLE,
               List.of(
                  "Custa 150 coroas do tesouro do reino.",
                  "Sobe +25% felicidade na hora e dá buffs na vila por 15 min!",
                  "▶ Clique para iniciar (só soberano)."
               ),
               false
            )
         );
         pl.openInventory(inv);
      }
   }

   @EventHandler
   public void clicar(InventoryClickEvent e) {
      if (e.getView().getTopInventory().getHolder() instanceof NecessidadesVila.HolderNec h) {
         e.setCancelled(true);
         if (e.getWhoClicked() instanceof Player pl) {
            Dados.Reino r = this.p.armazem.reinos.get(h.reinoId);
            if (r != null) {
               if (e.getRawSlot() == 14 && this.p.mercadorVila != null) {
                  this.p.mercadorVila.abrirGestao(pl, r);
               } else if (e.getRawSlot() == 22 && this.p.eventosMundo != null) {
                  pl.closeInventory();
                  this.p.eventosMundo.iniciarFestival(pl);
               }
            }
         }
      }
   }

   @EventHandler
   public void arrastar(InventoryDragEvent e) {
      if (e.getView().getTopInventory().getHolder() instanceof NecessidadesVila.HolderNec) {
         e.setCancelled(true);
      }
   }

   @Override
   public boolean onCommand(CommandSender s, Command cmd, String label, String[] args) {
      if (s instanceof Player pl) {
         this.abrir(pl);
      }

      return true;
   }

   private static final class HolderNec implements InventoryHolder {
      final String reinoId;
      Inventory inv;

      HolderNec(String reinoId) {
         this.reinoId = reinoId;
      }

      @Override
      public Inventory getInventory() {
         return this.inv;
      }
   }

   public record Resumo(
      int comidaAtual,
      int comidaIdeal,
      int consumoInverno,
      int casasAtuais,
      int cidadaosAlvo,
      int felicidadeAtual,
      int felicidadeAlvo,
      boolean temBauEstoque,
      int guardasVivos,
      NecessidadesVila.Severidade sevComida,
      NecessidadesVila.Severidade sevCasas,
      NecessidadesVila.Severidade sevFelicidade,
      String alertaCurtoPainel,
      List<String> alertasChat
   ) {
   }

   public static enum Severidade {
      OK,
      ATENCAO,
      CRITICO;
   }
}
