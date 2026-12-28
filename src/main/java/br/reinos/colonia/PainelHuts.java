package br.reinos.colonia;

import br.reinos.ReinosPlugin;
import br.reinos.menu.Menus;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import br.reinos.regras.Regras;
import br.reinos.servico.Diplomacia;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;

/**
 * Piloto da Renaissance A06: consulta e navegação das construções.
 * Não registra, paga, evolui, vincula nem retira. Quem administra continua sendo o atril (MenuHuts).
 */
public final class PainelHuts implements Listener {
    public static final String CHAVE = "interface.painel-huts";
    private static final int FUNDO = 4;
    private static final TextColor OURO = TextColor.color(0xE0B04A);
    private static final TextColor VERDE = TextColor.color(0x6EDC6E);
    private static final TextColor LARANJA = TextColor.color(0xF0A03C);
    private static final int[] FILTROS = {12, 13, 14, 15, 16};

    private final ReinosPlugin plugin;
    private final HutsJogo jogo;

    public PainelHuts(ReinosPlugin plugin, HutsJogo jogo) {
        this.plugin = plugin;
        this.jogo = jogo;
    }

    private static final class Tela implements InventoryHolder {
        final Player jogador;
        final Dados.Reino reino;
        final Inventory inventario;
        final Map<Integer, Runnable> acoes = new HashMap<>();
        boolean usada;

        Tela(Player jogador, Dados.Reino reino, String titulo) {
            this.jogador = jogador;
            this.reino = reino;
            inventario = Bukkit.createInventory(this, 54, Menus.titulo(FUNDO, titulo));
        }

        @Override public Inventory getInventory() { return inventario; }

        void item(int slot, Material material, int quantidade, String nome, TextColor cor, Runnable acao, String... detalhes) {
            ItemStack item = new ItemStack(material, Math.max(1, Math.min(material.getMaxStackSize(), quantidade)));
            item.editMeta(meta -> {
                meta.displayName(Component.text(nome, cor).decoration(TextDecoration.ITALIC, false));
                meta.lore(Arrays.stream(detalhes).map(linha -> Component.text(linha, NamedTextColor.GRAY)
                    .decoration(TextDecoration.ITALIC, false)).toList());
                meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            });
            inventario.setItem(slot, item);
            if (acao != null) acoes.put(slot, acao);
        }
    }

    public void abrir(Player p) {
        if (!plugin.getConfig().getBoolean(CHAVE, false)) {
            p.sendMessage("O painel de construções está desligado neste servidor. Use o atril.");
            return;
        }
        Dados.Reino r = jogo.reino(p);
        if (r == null) {
            p.sendMessage("Entre em um reino primeiro.");
            return;
        }
        lista(p, r, null, 0);
    }

    @EventHandler public void arrastar(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Tela) e.setCancelled(true);
    }

    @EventHandler public void clicar(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Tela tela)) return;
        // Cancela tudo, inclusive shift, tecla numérica, descarte e o inventário de baixo.
        e.setCancelled(true);
        if (e.getWhoClicked() != tela.jogador || e.getClick() != ClickType.LEFT && e.getClick() != ClickType.RIGHT) return;
        Runnable acao = tela.acoes.get(e.getRawSlot());
        // Cada tela aceita um clique: o segundo, no mesmo tique, não repete a ação.
        if (acao == null || tela.usada) return;
        tela.usada = true;
        Player p = tela.jogador;
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!p.isOnline() || p.getOpenInventory().getTopInventory().getHolder() != tela) return;
            if (jogo.reino(p) != tela.reino || !plugin.getConfig().getBoolean(CHAVE, false)) {
                p.closeInventory();
                return;
            }
            acao.run();
        });
    }

    /** Sem o plugin os cliques deixam de ser cancelados. Fecha antes para nenhum ícone virar item. */
    @EventHandler public void desligar(PluginDisableEvent e) {
        if (e.getPlugin() == plugin) fechar(Bukkit.getOnlinePlayers());
    }

    public void fechar(Iterable<? extends Player> jogadores) {
        for (Player p : jogadores)
            if (p.getOpenInventory().getTopInventory().getHolder() instanceof Tela) p.closeInventory();
    }

    static String nome(Hut.Tipo tipo) {
        return switch (tipo) {
            case SEDE -> "Sede";
            case RESIDENCIA -> "Residência";
            case LENHADOR -> "Lenhador";
            case ARMAZEM -> "Armazém";
            case CONSTRUTOR -> "Construtor";
        };
    }

    private static Material icone(Hut.Tipo tipo) {
        return switch (tipo) {
            case SEDE -> Material.BELL;
            case RESIDENCIA -> Material.RED_BED;
            case LENHADOR -> Material.IRON_AXE;
            case ARMAZEM -> Material.CHEST;
            case CONSTRUTOR -> Material.BRICKS;
        };
    }

    /** Linha 0, igual em todas as telas: nível, população, tesouro e construções. */
    private void indicadores(Tela t, List<Hut> huts) {
        Dados.Reino r = t.reino;
        t.item(1, Material.GOLD_BLOCK, r.nivel, "Nível " + r.nivel + " · " + Regras.nomeNivel(r.nivel), OURO, null,
            "Reino: " + r.nome, "Membros: " + r.membros.size());
        int presentes = plugin.vida.entidades(r, "cidadao").size();
        t.item(3, Material.PLAYER_HEAD, r.cidadaos(), "População: " + r.cidadaos(), OURO, null,
            "Vagas de cidadão neste nível.", "Na vila agora: " + presentes);
        t.item(5, Material.GOLD_NUGGET, 1, "Tesouro: " + Diplomacia.fmt(r.tesouro) + " coroas", OURO, null,
            "Coroas guardadas pelo reino.");
        Map<Hut.Tipo, Integer> total = ResumoHuts.contar(huts);
        List<String> linhas = new ArrayList<>();
        for (Hut.Tipo tipo : Hut.Tipo.values()) linhas.add(nome(tipo) + ": " + total.get(tipo));
        t.item(7, Material.MAP, huts.size(), "Construções: " + huts.size(), OURO, null, linhas.toArray(String[]::new));
    }

    private ResumoHuts.Situacao situacao(Dados.Reino r, Hut h) {
        int depositos = 0, livres = 0;
        if (h.tipo() == Hut.Tipo.ARMAZEM) {
            var resumo = plugin.estoqueBau.resumo(r, h);
            depositos = resumo.depositos();
            livres = resumo.livres();
        }
        return ResumoHuts.situacao(h, new ResumoHuts.Leitura(depositos, livres,
            plugin.estoqueBau.temBau(r), plugin.vida.racaDo(r) == Raca.TRITAO));
    }

    private static TextColor cor(ResumoHuts.Estado estado) {
        return switch (estado) {
            case EM_ORDEM -> VERDE;
            case PENDENTE -> LARANJA;
            case FORA_DE_ALCANCE -> NamedTextColor.GRAY;
        };
    }

    private void lista(Player p, Dados.Reino r, Hut.Tipo filtro, int pedida) {
        List<Hut> todas = jogo.listar(r), huts = ResumoHuts.filtrar(todas, filtro);
        int pagina = ResumoHuts.ajustarPagina(pedida, huts.size());
        Tela t = new Tela(p, r, "Construções · " + (filtro == null ? "Todas" : nome(filtro)));
        indicadores(t, todas);
        t.item(10, Material.HOPPER, 1, "Todas", filtro == null ? NamedTextColor.WHITE : OURO,
            filtro == null ? null : () -> lista(p, r, null, 0), filtro == null ? "Filtro atual." : "Clique para mostrar todas.");
        Map<Hut.Tipo, Integer> total = ResumoHuts.contar(todas);
        for (Hut.Tipo tipo : Hut.Tipo.values()) {
            boolean atual = tipo == filtro;
            t.item(FILTROS[tipo.ordinal()], icone(tipo), 1, nome(tipo) + ": " + total.get(tipo),
                atual ? NamedTextColor.WHITE : OURO, atual ? null : () -> lista(p, r, tipo, 0),
                atual ? "Filtro atual." : "Clique para filtrar.");
        }
        int slot = 18;
        for (Hut h : ResumoHuts.pagina(huts, pagina)) {
            ResumoHuts.Situacao s = situacao(r, h);
            t.item(slot++, icone(h.tipo()), h.nivel(), nome(h.tipo()) + " · Nível " + h.nivel(), cor(s.estado()),
                () -> detalhe(p, r, h.id(), filtro, pagina), s.texto(), "Equipe: " + h.trabalhadores().size(),
                "Atril em " + h.x() + ", " + h.y() + ", " + h.z(), "Clique para ver.");
        }
        if (huts.isEmpty()) t.item(31, Material.PAPER, 1, "Nenhuma construção aqui", NamedTextColor.WHITE, null,
            "O soberano registra uma clicando", "num atril vazio com a mão vazia.");
        t.item(46, Material.BARREL, 1, "Estoque do reino", OURO, () -> plugin.menuHuts.estoque(p, r, null),
            "Abre a tela de estoque atual.");
        if (pagina > 0) t.item(48, Material.ARROW, 1, "Página anterior", NamedTextColor.WHITE, () -> lista(p, r, filtro, pagina - 1));
        t.item(49, Material.CLOCK, 1, "Página " + (pagina + 1) + " de " + ResumoHuts.paginas(huts.size()), OURO,
            () -> lista(p, r, filtro, pagina), "Clique para atualizar.");
        if (pagina + 1 < ResumoHuts.paginas(huts.size()))
            t.item(50, Material.ARROW, 1, "Próxima página", NamedTextColor.WHITE, () -> lista(p, r, filtro, pagina + 1));
        t.item(53, Material.BARRIER, 1, "Fechar", NamedTextColor.RED, p::closeInventory);
        p.openInventory(t.inventario);
    }

    private void detalhe(Player p, Dados.Reino r, String id, Hut.Tipo filtro, int pagina) {
        // Busca de novo: outra pessoa pode ter mudado ou apagado a construção.
        List<Hut> todas = jogo.listar(r);
        Hut h = todas.stream().filter(x -> x.id().equals(id)).findFirst().orElse(null);
        if (h == null) {
            p.sendMessage("Essa construção não existe mais.");
            lista(p, r, filtro, pagina);
            return;
        }
        ResumoHuts.Situacao s = situacao(r, h);
        Tela t = new Tela(p, r, nome(h.tipo()) + " · Nível " + h.nivel() + "/5");
        indicadores(t, todas);
        t.item(13, icone(h.tipo()), 1, nome(h.tipo()), OURO, null,
            (h.area().maxX() - h.area().minX() + 1) + " × " + (h.area().maxZ() - h.area().minZ() + 1) + " blocos de terreno", h.id());
        t.item(20, Material.PLAYER_HEAD, Math.max(1, h.trabalhadores().size()), "Equipe: " + h.trabalhadores().size(), OURO, null,
            h.trabalhadores().isEmpty() ? "Ninguém vinculado." : "Cidadãos: " + String.join(", ",
                h.trabalhadores().stream().map(i -> "#" + i).toList()));
        t.item(22, Material.LECTERN, 1, "Atril em " + h.x() + ", " + h.y() + ", " + h.z(), OURO, null, "Mundo: " + h.mundo(),
            "Equipe, baús e melhorias são", "administrados neste atril.");
        if (h.tipo() == Hut.Tipo.ARMAZEM) {
            var resumo = plugin.estoqueBau.resumo(r, h);
            t.item(24, Material.CHEST, 1, "Depósitos ao alcance: " + resumo.depositos(), OURO, null,
                "Espaços vazios: " + resumo.livres() + " de " + resumo.slots());
        }
        for (int nivel = 1; nivel <= 5; nivel++) {
            boolean feito = nivel <= h.nivel();
            t.item(28 + nivel, feito ? Material.LIME_DYE : Material.GRAY_DYE, nivel, "Nível " + nivel,
                feito ? VERDE : NamedTextColor.GRAY, null, feito ? "Concluído." : "As exigências aparecem no atril.");
        }
        t.item(40, switch (s.estado()) {
            case EM_ORDEM -> Material.LIME_CONCRETE;
            case PENDENTE -> Material.ORANGE_CONCRETE;
            case FORA_DE_ALCANCE -> Material.LIGHT_GRAY_CONCRETE;
        }, 1, s.texto(), cor(s.estado()), () -> detalhe(p, r, id, filtro, pagina), "Clique para atualizar.");
        t.item(45, Material.ARROW, 1, "Voltar", NamedTextColor.WHITE, () -> lista(p, r, filtro, pagina));
        t.item(53, Material.BARRIER, 1, "Fechar", NamedTextColor.RED, p::closeInventory);
        p.openInventory(t.inventario);
    }
}
