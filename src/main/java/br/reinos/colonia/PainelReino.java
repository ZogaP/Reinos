package br.reinos.colonia;

import static br.reinos.colonia.PainelHuts.LARANJA;
import static br.reinos.colonia.PainelHuts.OURO;
import static br.reinos.colonia.PainelHuts.VERDE;

import br.reinos.ReinosPlugin;
import br.reinos.colonia.PainelHuts.Tela;
import br.reinos.modelo.Dados;
import br.reinos.regras.Regras;
import br.reinos.regras.ResumoReino;
import br.reinos.servico.Diplomacia;
import br.reinos.servico.EstoqueBau;
import br.reinos.servico.Trabalho;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * Estoque, produção, histórico e permissões do reino, na mesma chave e com as mesmas travas do painel de construções.
 * Só consulta. Quem muda alguma coisa continua sendo o comando ou o atril de sempre.
 */
final class PainelReino {
    private final ReinosPlugin plugin;
    private final HutsJogo jogo;
    private final PainelHuts painel;

    PainelReino(ReinosPlugin plugin, HutsJogo jogo, PainelHuts painel) {
        this.plugin = plugin;
        this.jogo = jogo;
        this.painel = painel;
    }

    private Tela tela(Player p, Dados.Reino r, String titulo) { return new Tela(p, r, Component.text(titulo), painel.arte()); }

    /** Linha 5 igual em todas: voltar, as quatro telas, atualizar e fechar. A tela atual aparece em branco e sem ação. */
    private void rodape(Tela t, Player p, Dados.Reino r, int atual, Runnable atualizar) {
        t.item(45, "voltar", Material.ARROW, 1, "Voltar", NamedTextColor.WHITE, () -> painel.inicio(p, r), "Painel de construções.");
        aba(t, 46, "barril", Material.BARREL, "Estoque", atual == 46, () -> estoque(p, r));
        aba(t, 47, "estrela", Material.EXPERIENCE_BOTTLE, "Produção", atual == 47, () -> producao(p, r));
        aba(t, 48, "livro", Material.BOOK, "Histórico", atual == 48, () -> historico(p, r, 0));
        aba(t, 49, "chave", Material.TRIPWIRE_HOOK, "Permissões", atual == 49, () -> permissoes(p, r));
        t.item(51, "relogio", Material.CLOCK, 1, "Atualizar", OURO, atualizar);
        t.item(53, "fechar", Material.BARRIER, 1, "Fechar", NamedTextColor.RED, p::closeInventory);
    }

    private static void aba(Tela t, int slot, String desenho, Material material, String nome, boolean aqui, Runnable abrir) {
        t.item(slot, desenho, material, 1, nome, aqui ? NamedTextColor.WHITE : OURO, aqui ? null : abrir, aqui ? "Você está aqui." : "Clique para abrir.");
    }

    private static String desenho(String categoria) {
        return switch (categoria) {
            case "madeira" -> "madeira";
            case "pedra" -> "pedra";
            case "ferro" -> "ferro";
            case "ouro" -> "ouro";
            case "diamante" -> "diamante";
            case "esmeralda" -> "esmeralda";
            case "couro" -> "couro";
            default -> "pao";
        };
    }

    private static String maiuscula(String s) { return Character.toUpperCase(s.charAt(0)) + s.substring(1); }

    private static String numero(double v) { return String.format(Locale.ROOT, "%.1f", v).replace('.', ','); }

    void estoque(Player p, Dados.Reino r) {
        Tela t = tela(p, r, "Estoque · " + r.nome);
        Map<String, Integer> fisico = plugin.estoqueBau.conteudoBau(r);
        List<Hut> armazens = jogo.armazens(r);
        int livres = 0, slots = 0;
        for (Hut h : armazens) {
            EstoqueBau.ResumoArmazem a = plugin.estoqueBau.resumo(r, h);
            livres += a.livres();
            slots += a.slots();
        }
        boolean deposito = plugin.estoqueBau.temBau(r);
        t.item(3, "bau", Material.CHEST, 1, "Armazéns: " + armazens.size(), slots > 0 && livres == 0 ? LARANJA : OURO, null,
            slots == 0 ? "Nenhum baú de armazém ao alcance." : "Espaços livres: " + livres + " de " + slots, "O baú principal não entra nesta conta.");
        t.item(5, deposito ? "ok" : "alerta", deposito ? Material.LIME_DYE : Material.ORANGE_DYE, 1, deposito ? "O reino tem depósito" : "Falta escolher um depósito",
            deposito ? VERDE : LARANJA, null, deposito ? "As entregas vão para os baús." : "O soberano escolhe em Administrar.");
        int slot = 9, total = 0;
        for (String cat : new TreeSet<>(Regras.ITEM_DA_CATEGORIA.keySet())) {
            int itens = fisico.getOrDefault(cat, 0), saldo = r.estoque.getOrDefault(cat, 0);
            total += itens + saldo;
            t.item(slot++, desenho(cat), EstoqueBau.materialDaCategoria(cat), itens + saldo, maiuscula(cat) + ": " + (itens + saldo), itens + saldo > 0 ? OURO : NamedTextColor.GRAY, null,
                "Nos baús ao alcance: " + itens, "Esperando espaço no baú: " + saldo);
        }
        if (total == 0) t.item(31, "perg", Material.PAPER, 1, "Estoque vazio", NamedTextColor.WHITE, null, "Use /reino depositar com o material", "no inventário.");
        t.item(39, "entrada", Material.HOPPER, 1, "Depositar", OURO, null, "/reino depositar", "Guarda os materiais do seu inventário.");
        t.item(41, "saida", Material.DISPENSER, 1, "Retirar", OURO, null, "/reino retirar <material> <quantidade>");
        t.item(40, "atril", Material.LECTERN, 1, "Administrar", OURO, () -> plugin.menuHuts.estoque(p, r, null), "Abre a tela que escolhe baús e armazéns.");
        rodape(t, p, r, 46, () -> estoque(p, r));
        p.openInventory(t.inventario);
    }

    void producao(Player p, Dados.Reino r) {
        Tela t = tela(p, r, "Produção · " + r.nome);
        int cota = br.reinos.regras.EconomiaVila.limitarCota(r.cotaVila);
        t.item(2, "povo", Material.PLAYER_HEAD, r.cidadaos(), "Vagas de cidadão: " + r.cidadaos(), OURO, null, "A conta usa as vagas do nível " + r.nivel + ".");
        double lealdade = br.reinos.regras.EconomiaVila.multiplicadorProdutividade(r.lealdade);
        t.item(4, "escudo", Material.SHIELD, 1, "Lealdade: " + r.lealdade, lealdade < 1 ? LARANJA : VERDE, null, "Produção a " + Math.round(lealdade * 100) + "% do normal.");
        t.item(6, "filtro", Material.HOPPER, 1, "Cota da vila: " + cota + "%", OURO, null, "O resto fica com os cidadãos.", "O soberano muda com /reino cota.");
        int slot = 9;
        for (ResumoReino.Producao x : ResumoReino.producao(r, plugin.armazem.agora())) {
            t.item(slot++, desenho(x.categoria()), EstoqueBau.materialDaCategoria(x.categoria()), x.aRecolher(), maiuscula(x.categoria()) + ": " + numero(x.porHora()) + " por hora", x.cheia() ? LARANJA : OURO, null,
                "Para a vila: " + numero(x.paraVila()) + " · cidadãos: " + numero(x.paraCidadaos()),
                "A recolher: " + x.aRecolher() + " de " + x.teto(), x.cheia() ? "Cheio. Parou de juntar." : "Junta por até 2 dias.");
        }
        t.item(22, "presente", Material.CHEST_MINECART, 1, "Recolher", OURO, null, "/reino recolher", "Leva o que juntou para o estoque.");
        slot = 28;
        for (String a : Trabalho.ATIVIDADES) {
            boolean fora = Trabalho.apenasFora(r, a);
            t.item(slot++, switch (a) {
                case "lenhador" -> "machado";
                case "minerador" -> "pedra";
                case "cacador" -> "couro";
                case "forja" -> "ferro";
                case "frutos" -> "esmeralda";
                default -> "pao";
            }, switch (a) {
                case "lenhador" -> Material.IRON_AXE;
                case "minerador" -> Material.IRON_PICKAXE;
                case "cacador" -> Material.BOW;
                case "forja" -> Material.ANVIL;
                case "frutos" -> Material.SWEET_BERRIES;
                default -> Material.IRON_HOE;
            }, 1, Trabalho.rotuloAtividade(a), fora ? LARANJA : VERDE, null, fora ? "Só fora do território." : "Dentro do território.", "O soberano muda com /reino trabalho.");
        }
        rodape(t, p, r, 47, () -> producao(p, r));
        p.openInventory(t.inventario);
    }

    void historico(Player p, Dados.Reino r, int pedida) {
        List<ResumoReino.Fato> fatos = ResumoReino.historico(plugin.eventos.cronica(r));
        int pagina = ResumoHuts.ajustarPagina(pedida, fatos.size()), inicio = pagina * ResumoHuts.POR_PAGINA;
        Tela t = tela(p, r, "Histórico · " + r.nome);
        t.item(4, "livro", Material.BOOK, 1, "Fatos: " + fatos.size(), OURO, null, "Do mais novo para o mais antigo.", "Guarda os últimos 120.");
        int slot = 9;
        for (ResumoReino.Fato f : fatos.subList(inicio, Math.min(fatos.size(), inicio + ResumoHuts.POR_PAGINA)))
            t.item(slot++, switch (f.assunto()) {
                case GUERRA -> "espadas";
                case PAZ -> "pomba";
                case CRESCIMENTO -> "estrela";
                case FAMILIA -> "casa";
                case PESSOAS -> "povo";
                case OUTRO -> "perg";
            }, switch (f.assunto()) {
                case GUERRA -> Material.IRON_SWORD;
                case PAZ -> Material.WHITE_BANNER;
                case CRESCIMENTO -> Material.EXPERIENCE_BOTTLE;
                case FAMILIA -> Material.POPPY;
                case PESSOAS -> Material.PLAYER_HEAD;
                case OUTRO -> Material.PAPER;
            }, 1, f.data().isEmpty() ? "Sem data" : f.data(), f.assunto() == ResumoReino.Assunto.GUERRA ? LARANJA : OURO, null, ResumoReino.quebrar(f.texto(), 38).toArray(String[]::new));
        if (pagina > 0) t.item(38, "voltar", Material.ARROW, 1, "Mais novos", NamedTextColor.WHITE, () -> historico(p, r, pagina - 1));
        t.item(40, "perg", Material.PAPER, 1, "Página " + (pagina + 1) + " de " + ResumoHuts.paginas(fatos.size()), OURO, null, "/reino cronica entrega o livro completo.");
        if (pagina + 1 < ResumoHuts.paginas(fatos.size())) t.item(42, "prox", Material.ARROW, 1, "Mais antigos", NamedTextColor.WHITE, () -> historico(p, r, pagina + 1));
        rodape(t, p, r, 48, () -> historico(p, r, pagina));
        p.openInventory(t.inventario);
    }

    void permissoes(Player p, Dados.Reino r) {
        Tela t = tela(p, r, "Permissões · " + r.nome);
        boolean soberano = p.getUniqueId().equals(r.dono);
        t.item(4, soberano ? "coroa" : "povo", soberano ? Material.GOLD_BLOCK : Material.PLAYER_HEAD, 1, soberano ? "Você é o soberano" : "Você é membro", OURO, null, "Esta tela só mostra as regras de hoje.");
        int slot = 9;
        for (ResumoReino.Permissao x : ResumoReino.PERMISSOES) {
            boolean pode = soberano ? x.soberano() : x.membro();
            t.item(slot++, x.icone(), material(x.icone()), 1, x.acao(), pode ? VERDE : NamedTextColor.GRAY, null, pode ? "Você pode." : "Você não pode.",
                "Soberano: " + sim(x.soberano()) + " · Membro: " + sim(x.membro()) + " · Aliado: " + sim(x.aliado()), x.detalhe());
        }
        List<UUID> gente = new ArrayList<>(r.membros);
        if (r.dono != null && gente.remove(r.dono)) gente.addFirst(r.dono);
        slot = 27;
        for (UUID u : gente.subList(0, Math.min(gente.size(), 17))) {
            Dados.Jogador j = plugin.armazem.jogadores.get(u);
            t.item(slot++, u.equals(r.dono) ? "coroa" : "povo", u.equals(r.dono) ? Material.GOLDEN_HELMET : Material.PLAYER_HEAD, 1, j == null ? "Membro" : j.nome, u.equals(r.dono) ? OURO : NamedTextColor.WHITE, null, u.equals(r.dono) ? "Soberano" : "Membro");
        }
        if (gente.size() > 17) t.item(44, "mais", Material.PAPER, gente.size() - 17, "E mais " + (gente.size() - 17), NamedTextColor.WHITE, null, "Membros: " + gente.size());
        rodape(t, p, r, 49, () -> permissoes(p, r));
        p.openInventory(t.inventario);
    }

    private static String sim(boolean b) { return b ? "sim" : "não"; }

    private static Material material(String icone) {
        return switch (icone) {
            case "martelo" -> Material.IRON_AXE;
            case "bau" -> Material.CHEST;
            case "entrada" -> Material.HOPPER;
            case "saida" -> Material.DISPENSER;
            case "esmeralda" -> Material.EMERALD;
            case "moeda" -> Material.GOLD_NUGGET;
            case "atril" -> Material.LECTERN;
            case "espadas" -> Material.IRON_SWORD;
            case "sino" -> Material.BELL;
            default -> Material.PLAYER_HEAD;
        };
    }
}
