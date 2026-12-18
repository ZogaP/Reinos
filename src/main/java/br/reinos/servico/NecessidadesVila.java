package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import br.reinos.regras.EconomiaVila;
import br.reinos.regras.Intriga;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import java.util.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;

/**
 * Painel de Necessidades dos Cidadãos (/reino necessidades ou /necessidades):
 *  - Mostra de forma 100% transparente TUDO que os moradores da vila precisam para você nunca ser pego de surpresa:
 *      1) Comida (estoque atual vs ideal 3x cidadãos + aviso de Inverno)
 *      2) Moradias (casas reais vs cidadãos)
 *      3) Felicidade & Tendência (extrato completo do que está subindo ou derrubando a lealdade)
 *      4) Impostos & Cota da Vila (atalho direto para o painel visual de Cota & Impostos)
 *      5) Baú de Estoque Físico (/reino estoque)
 *      6) Segurança, Guardas & Clima/Sol
 *  - Envia alertas proativos ANTES da felicidade despencar ou faltar comida!
 *  - Exibe alerta urgente em tempo real no Painel Lateral (Scoreboard).
 */
public final class NecessidadesVila implements Listener, CommandExecutor {

    public enum Severidade { OK, ATENCAO, CRITICO }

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
            Severidade sevComida,
            Severidade sevCasas,
            Severidade sevFelicidade,
            String alertaCurtoPainel,
            List<String> alertasChat
    ) {}

    private static final class HolderNec implements InventoryHolder {
        final String reinoId;
        Inventory inv;
        HolderNec(String reinoId) { this.reinoId = reinoId; }
        @Override public Inventory getInventory() { return inv; }
    }

    private final ReinosPlugin p;
    private final Map<String, Long> ultimoAlertaReino = new HashMap<>();

    public NecessidadesVila(ReinosPlugin p) {
        this.p = p;
    }

    public void iniciar() {
        Bukkit.getPluginManager().registerEvents(this, p);
        Bukkit.getScheduler().runTaskTimer(p, this::tiqueAlertas, 600L, 1200L); // checa a cada 60s
    }

    /** Calcula o diagnóstico completo de necessidades do reino (sem efeitos colaterais). */
    public Resumo diagnosticar(Dados.Reino r) {
        int cid = Math.max(1, r.cidadaos());
        int comidaAtual = (int) Math.floor(p.intrigas.comidaDisponivel(r));
        int comidaIdeal = cid * 3;
        int consumoInverno = Math.max(2, cid * 2);

        int casasAtuais = r.casasConstruidas >= 0 ? r.casasConstruidas : cid;
        int felAtual = r.lealdade;
        int felAlvo = p.intrigas.alvoLealdade(r);
        boolean temBau = p.estoqueBau != null && p.estoqueBau.temBau(r);
        int guardasVivos = p.vida != null ? p.vida.entidades(r, "guarda").size() : 0;

        Severidade sevComida = comidaAtual < cid ? Severidade.CRITICO
                : (comidaAtual < comidaIdeal ? Severidade.ATENCAO : Severidade.OK);
        Severidade sevCasas = (r.casasConstruidas >= 0 && casasAtuais < cid)
                ? (casasAtuais == 0 ? Severidade.CRITICO : Severidade.ATENCAO) : Severidade.OK;
        Severidade sevFel = (felAtual < 40 || felAlvo < 40) ? Severidade.CRITICO
                : ((felAtual < 58 || felAlvo < 55) ? Severidade.ATENCAO : Severidade.OK);

        List<String> alertas = new ArrayList<>();
        String painel = null;

        if (sevComida == Severidade.CRITICO) {
            int falta = Math.max(1, comidaIdeal - comidaAtual);
            alertas.add("🍞 FOME CRÍTICA! Estoque de comida: " + comidaAtual + "/" + comidaIdeal
                    + " (deposite +" + falta + " pães/alimentos no Baú de Estoque ou /reino depositar!).");
            painel = "⚠ Falta comida (" + comidaAtual + "/" + comidaIdeal + ")";
        } else if (sevComida == Severidade.ATENCAO) {
            int falta = Math.max(1, comidaIdeal - comidaAtual);
            alertas.add("🍞 Comida ficando baixa (" + comidaAtual + "/" + comidaIdeal
                    + "). Deposite +" + falta + " alimentos para evitar queda de felicidade!");
            if (painel == null) painel = "⚠ Comida baixa (" + comidaAtual + "/" + comidaIdeal + ")";
        }

        if (p.estacoes != null && p.estacoes.atual() == Estacoes.Estacao.OUTONO && comidaAtual < consumoInverno * 2) {
            alertas.add("❄ Inverno chegando! Estoque pelo menos " + (consumoInverno * 2)
                    + " alimentos antes do frio (consumo extra: " + consumoInverno + "/dia).");
        }

        if (sevCasas != Severidade.OK) {
            int faltaCasas = Math.max(1, cid - casasAtuais);
            alertas.add("🏠 Faltam " + faltaCasas + " casa(s) (cama + teto + porta) para todos os " + cid + " cidadãos morarem na vila!");
            if (painel == null) painel = "⚠ Faltam " + faltaCasas + " casa(s)";
        }

        if (sevFel == Severidade.CRITICO) {
            alertas.add("😠 Felicidade crítica (" + felAtual + "% → tende a " + felAlvo
                    + "%): risco de fuga! Reduza impostos/cota (/reino cota), abasteça comida ou faça /festival!");
            if (painel == null) painel = "⚠ Povo revoltado (" + felAtual + "%)";
        } else if (sevFel == Severidade.ATENCAO && felAlvo < felAtual) {
            alertas.add("😐 Felicidade caindo (" + felAtual + "% → tende a " + felAlvo
                    + "%). Veja os motivos em /reino necessidades!");
            if (painel == null) painel = "⚠ Lealdade caindo → " + felAlvo + "%";
        }

        if (!temBau && r.bauEstoque == null) {
            alertas.add("📦 Nenhum Baú de Estoque vinculado! Mire num baú da vila e use /reino estoque.");
            if (painel == null) painel = "⚠ Defina /reino estoque";
        }

        return new Resumo(comidaAtual, comidaIdeal, consumoInverno, casasAtuais, cid,
                felAtual, felAlvo, temBau, guardasVivos, sevComida, sevCasas, sevFel, painel, alertas);
    }

    /** Texto curto para o Painel Lateral (Scoreboard) — retorna null se tudo estiver 100% em dia. */
    public Component linhaPainel(Dados.Reino r) {
        if (r == null || r.npc) return null;
        Resumo res = diagnosticar(r);
        if (res.alertaCurtoPainel() == null) {
            return Component.text("✔ Povo satisfeito", NamedTextColor.GREEN);
        }
        boolean crit = res.sevComida() == Severidade.CRITICO || res.sevFelicidade() == Severidade.CRITICO;
        return Component.text(res.alertaCurtoPainel(), crit ? NamedTextColor.RED : NamedTextColor.YELLOW);
    }

    private void tiqueAlertas() {
        long agora = System.currentTimeMillis();
        for (Dados.Reino r : p.armazem.reinos.values()) {
            if (r.npc) continue;
            if (agora - ultimoAlertaReino.getOrDefault(r.id, 0L) < 10L * 60_000L) continue;
            List<Player> online = new ArrayList<>();
            for (UUID u : r.membros) {
                Player pl = Bukkit.getPlayer(u);
                if (pl != null) online.add(pl);
            }
            if (online.isEmpty()) continue;

            Resumo res = diagnosticar(r);
            if (res.alertasChat().isEmpty()) continue;

            ultimoAlertaReino.put(r.id, agora);
            for (Player pl : online) {
                pl.sendMessage(Component.text("━━━ 📢 Necessidades de " + r.nome + " ━━━", NamedTextColor.GOLD));
                for (String a : res.alertasChat()) {
                    pl.sendMessage(Component.text(" " + a, NamedTextColor.YELLOW));
                }
                pl.sendMessage(Component.text(" Use /reino necessidades para ver o painel completo.", NamedTextColor.GRAY));
            }
        }
    }

    // ------------------------------------------------------------------ GUI 27 slots /reino necessidades

    private static TextColor cor(Severidade s) {
        return switch (s) {
            case OK -> NamedTextColor.GREEN;
            case ATENCAO -> NamedTextColor.YELLOW;
            case CRITICO -> NamedTextColor.RED;
        };
    }

    private static String selo(Severidade s) {
        return switch (s) {
            case OK -> "🟢 TUDO CERTO";
            case ATENCAO -> "🟡 ATENÇÃO";
            case CRITICO -> "🔴 URGENTE";
        };
    }

    private static ItemStack icone(Material m, String nome, TextColor cor, List<String> lore, boolean brilho) {
        ItemStack it = new ItemStack(m);
        it.setData(DataComponentTypes.ITEM_NAME, Component.text(nome, cor));
        it.setData(DataComponentTypes.LORE, ItemLore.lore(lore.stream()
                .map(s -> Component.text(s, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false)).toList()));
        if (brilho) it.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
        it.unsetData(DataComponentTypes.ATTRIBUTE_MODIFIERS);
        return it;
    }

    public void abrir(Player pl) {
        Dados.Reino r = p.armazem.reinoDe(pl.getUniqueId());
        if (r == null) {
            pl.sendMessage(Component.text("Você precisa fazer parte de um reino para ver as necessidades da vila.", NamedTextColor.RED));
            return;
        }
        p.reinos.produzir(r);
        p.intrigas.povo(r);
        Resumo res = diagnosticar(r);

        HolderNec h = new HolderNec(r.id);
        Inventory inv = Bukkit.createInventory(h, 27, Component.text("Necessidades · " + r.nome));
        h.inv = inv;

        // 1. Comida (slot 10)
        int faltaComida = Math.max(0, res.comidaIdeal() - res.comidaAtual());
        inv.setItem(10, icone(Material.BREAD, "🍞 Comida do Povo · " + selo(res.sevComida()), cor(res.sevComida()), List.of(
                "Disponível agora: " + res.comidaAtual() + " / " + res.comidaIdeal() + " recomendados",
                "Consumo diário no Inverno: " + res.consumoInverno + " alimentos/dia",
                faltaComida > 0 ? "Faltam +" + faltaComida + " alimentos para felicidade máxima!" : "✔ Povo bem alimentado!",
                "Dica: coloque pães/comida no Baú de Estoque ou /reino depositar."
        ), res.sevComida() == Severidade.CRITICO));

        // 2. Casas (slot 11)
        int faltaCasas = Math.max(0, res.cidadaosAlvo() - res.casasAtuais());
        inv.setItem(11, icone(Material.RED_BED, "🏠 Moradias · " + selo(res.sevCasas()), cor(res.sevCasas()), List.of(
                "Casas detectadas: " + res.casasAtuais() + " / " + res.cidadaosAlvo() + " cidadãos",
                faltaCasas > 0 ? "Construa +" + faltaCasas + " casa(s) (cama + teto + porta)!" : "✔ Todos os cidadãos têm teto!",
                "Dica: use /reino bairro e /reino casaprivada para organizar onde moram."
        ), res.sevCasas() == Severidade.CRITICO));

        // 3. Felicidade & Extrato (slot 12)
        double cpc = (double) res.comidaAtual() / Math.max(1, res.cidadaosAlvo());
        int modComida = cpc < 1.0 ? -35 : (cpc < 3.0 ? -10 : 0);
        int modTaxa = (int) Math.round(-(r.taxa - 1.0) * 40.0);
        int modCota = EconomiaVila.ajusteFelicidadePorCota(r.cotaVila);
        long t = p.armazem.agora();
        List<String> loreFel = new ArrayList<>();
        loreFel.add("Atual: " + res.felicidadeAtual() + "% (" + Intriga.humor(res.felicidadeAtual()) + ") → tende a " + res.felicidadeAlvo() + "%");
        loreFel.add("");
        loreFel.add("Extrato detalhado:");
        loreFel.add(" • Base da vila: +70%");
        loreFel.add(" • Comida: " + (modComida == 0 ? "0% (OK)" : modComida + "%"));
        loreFel.add(" • Impostos (" + r.taxa + "x): " + (modTaxa >= 0 ? "+" + modTaxa : modTaxa) + "%");
        loreFel.add(" • Cota (" + r.cotaVila + "%): " + (modCota >= 0 ? "+" + modCota : modCota) + "%");
        if (t < r.festaAte) loreFel.add(" • Festival ativo: +15%");
        boolean guerra = p.armazem.reinos.values().stream().anyMatch(o -> !o.id.equals(r.id) && p.armazem.relacao(r.id, o.id) == br.reinos.regras.Mundo.Relacao.GUERRA);
        if (guerra) loreFel.add(" • Em guerra: -10%");
        inv.setItem(12, icone(Material.GOLDEN_APPLE, "😊 Felicidade · " + selo(res.sevFelicidade()), cor(res.sevFelicidade()),
                loreFel, res.sevFelicidade() == Severidade.CRITICO));

        // 4. Impostos & Cota (slot 14 — clicável!)
        inv.setItem(14, icone(Material.COMPARATOR, "⚖ Cota & Impostos", NamedTextColor.GOLD, List.of(
                "Cota da vila: " + r.cotaVila + "% (padrão justo: 50%)",
                "Imposto: " + r.taxa + "x (padrão justo: 1,0x)",
                "",
                "▶ Clique para ajustar agora!"
        ), false));

        // 5. Baú de Estoque (slot 15)
        Severidade sevBau = res.temBauEstoque() ? Severidade.OK : Severidade.ATENCAO;
        inv.setItem(15, icone(Material.CHEST, "📦 Baú de Estoque · " + selo(sevBau), cor(sevBau), List.of(
                res.temBauEstoque() ? "✔ Baú físico vinculado e ativo!" : "⚠ Nenhum baú físico vinculado!",
                "Local: " + (r.bauEstoque == null ? "não definido" : r.bauEstoque),
                "Dica: mire num Baú ou Barril e use /reino estoque."
        ), false));

        // 6. Segurança & Clima (slot 16)
        Raca raca = p.vida != null ? p.vida.racaDo(r) : Raca.HUMANO;
        String estTxt = p.estacoes != null ? (p.estacoes.atual().icone + " " + p.estacoes.atual().nome) : "Normal";
        List<String> loreSeg = new ArrayList<>();
        loreSeg.add("Guardas da Vila ativos: " + res.guardasVivos());
        loreSeg.add("Estação atual: " + estTxt);
        if (raca != null && (raca.queimaNoSol() || raca == Raca.ELFO_SOMBRIO)) {
            loreSeg.add("☀ Raça sensível ao sol: use Obelisco do Eclipse ou teto!");
        }
        if (p.monumentos != null) {
            loreSeg.add("Quartel: " + (p.monumentos.tem(r, Monumentos.TipoMonumento.QUARTEL) ? "✔ Ativo (+2 guardas)" : "Não construído (/monumentos)"));
        }
        inv.setItem(16, icone(Material.SHIELD, "🛡 Segurança & Clima", NamedTextColor.AQUA, loreSeg, false));

        // Botão de Festival rápido (slot 22)
        inv.setItem(22, icone(Material.FIREWORK_ROCKET, "🎆 Dar um Festival (+25% Felicidade)", NamedTextColor.LIGHT_PURPLE, List.of(
                "Custa 150 coroas do tesouro do reino.",
                "Sobe +25% felicidade na hora e dá buffs na vila por 15 min!",
                "▶ Clique para iniciar (só soberano)."
        ), false));

        pl.openInventory(inv);
    }

    @EventHandler
    public void clicar(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof HolderNec h)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player pl)) return;
        Dados.Reino r = p.armazem.reinos.get(h.reinoId);
        if (r == null) return;
        if (e.getRawSlot() == 14 && p.mercadorVila != null) {
            p.mercadorVila.abrirGestao(pl, r);
        } else if (e.getRawSlot() == 22 && p.eventosMundo != null) {
            pl.closeInventory();
            p.eventosMundo.iniciarFestival(pl);
        }
    }

    @EventHandler public void arrastar(InventoryDragEvent e) { if (e.getView().getTopInventory().getHolder() instanceof HolderNec) e.setCancelled(true); }

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] args) {
        if (s instanceof Player pl) abrir(pl);
        return true;
    }
}
