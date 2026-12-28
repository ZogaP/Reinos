package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.dados.ArquivoAtomico;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import br.reinos.regras.Brasao;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.CustomModelData;
import io.papermc.paper.datacomponent.item.TooltipDisplay;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.block.banner.Pattern;
import org.bukkit.block.banner.PatternType;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.server.PluginDisableEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BannerMeta;

/**
 * Piloto da A08: cada reino escolhe símbolo e duas cores. Desligado em interface.brasao-reino.
 * Fica em brasoes.yml, fora dos dados do reino: desligar ou apagar o arquivo não perde mais nada.
 */
public final class Brasoes implements Listener {
    public static final String CHAVE = "interface.brasao-reino";
    public static final int SIMBOLO = 19, PANO = 21, DETALHE = 23, GUARDAR = 25, ESTANDARTE = 40, FECHAR = 53;
    private static final TextColor OURO = TextColor.color(0xE0B04A);
    private final ReinosPlugin p;
    private final Path arquivo;
    private final Map<String, Brasao> escolhidos = new HashMap<>();

    public Brasoes(ReinosPlugin p) {
        this.p = p;
        arquivo = p.getDataFolder().toPath().resolve("brasoes.yml");
        YamlConfiguration y = YamlConfiguration.loadConfiguration(arquivo.toFile());
        for (String id : y.getKeys(false)) Brasao.ler(y.getString(id, "")).ifPresentOrElse(b -> escolhidos.put(id, b),
            () -> p.getLogger().warning("Brasão ilegível de " + id + "; o reino usa as cores da raça."));
    }

    public Brasao de(Dados.Reino r) {
        Raca raca = p.vida.racaDo(r);
        return escolhidos.getOrDefault(r.id, Brasao.daRaca(raca == null ? 0 : raca.ordinal()));
    }

    /** Dois reinos não ficam iguais. Reino que nunca escolheu não reserva nada. */
    private String impedimento(Dados.Reino r, Brasao b) {
        if (b.problema() != null) return b.problema();
        for (var e : escolhidos.entrySet()) {
            Dados.Reino outro = p.armazem.reinos.get(e.getKey());
            if (outro != null && outro != r && e.getValue().equals(b)) return "Esse brasão já é de " + outro.nome + ".";
        }
        return null;
    }

    private String guardar(Dados.Reino r, Brasao b) {
        String motivo = impedimento(r, b);
        if (motivo != null) return motivo;
        Brasao antes = escolhidos.put(r.id, b);
        YamlConfiguration y = new YamlConfiguration();
        escolhidos.forEach((id, x) -> y.set(id, x.texto()));
        try {
            ArquivoAtomico.salvar(y, arquivo.toFile());
            return null;
        } catch (IOException e) {
            if (antes == null) escolhidos.remove(r.id); else escolhidos.put(r.id, antes);
            p.getLogger().warning("Não gravei brasoes.yml: " + e.getMessage());
            return "Não consegui guardar agora. Nada mudou.";
        }
    }

    private boolean arte() { return p.servidorPack != null && p.servidorPack.renaissance(); }

    static Material estandarte(DyeColor c) { return Material.valueOf(c + "_BANNER"); }

    /** Desenho com os padrões do próprio jogo. Aparece igual para quem não tem o pack. */
    static List<Pattern> padroes(Brasao b) {
        List<PatternType> t = switch (b.simbolo()) {
            case "coroa" -> List.of(PatternType.TRIANGLES_TOP, PatternType.STRIPE_MIDDLE);
            case "martelo" -> List.of(PatternType.STRIPE_CENTER, PatternType.STRIPE_TOP);
            case "engrenagem" -> List.of(PatternType.CIRCLE, PatternType.CROSS);
            case "folha" -> List.of(PatternType.RHOMBUS, PatternType.STRIPE_CENTER);
            case "lua" -> List.of(PatternType.CIRCLE, PatternType.HALF_VERTICAL);
            case "bomba" -> List.of(PatternType.CIRCLE, PatternType.SQUARE_TOP_RIGHT);
            case "espadas" -> List.of(PatternType.CROSS);
            case "montanha" -> List.of(PatternType.TRIANGLE_BOTTOM);
            case "dragao" -> List.of(PatternType.TRIANGLE_BOTTOM, PatternType.TRIANGLE_TOP);
            case "caveira" -> List.of(PatternType.SKULL);
            case "gota" -> List.of(PatternType.TRIANGLE_TOP, PatternType.CIRCLE);
            case "pata" -> List.of(PatternType.CIRCLE, PatternType.TRIANGLES_TOP);
            case "estrela" -> List.of(PatternType.STRAIGHT_CROSS, PatternType.CROSS);
            case "escaravelho" -> List.of(PatternType.SMALL_STRIPES, PatternType.CIRCLE);
            case "morcego" -> List.of(PatternType.TRIANGLES_BOTTOM, PatternType.STRIPE_MIDDLE);
            case "redemoinho" -> List.of(PatternType.DIAGONAL_LEFT, PatternType.CIRCLE);
            case "aranha" -> List.of(PatternType.STRAIGHT_CROSS, PatternType.CIRCLE);
            case "chama" -> List.of(PatternType.TRIANGLE_BOTTOM, PatternType.GRADIENT_UP);
            case "elmo" -> List.of(PatternType.HALF_HORIZONTAL, PatternType.TRIANGLES_TOP);
            default -> List.of(PatternType.FLOWER);
        };
        List<Pattern> l = new ArrayList<>();
        for (PatternType x : t) l.add(new Pattern(b.detalhe(), x));
        l.add(new Pattern(b.detalhe(), PatternType.BORDER));
        return l;
    }

    /** Estandarte do jogo com o brasão. Com o pack deste JAR, o ícone de menu mostra o símbolo desenhado. */
    public ItemStack item(Brasao b, boolean menu) {
        ItemStack i = new ItemStack(estandarte(b.pano()));
        i.editMeta(BannerMeta.class, m -> m.setPatterns(padroes(b)));
        i.setData(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplay.tooltipDisplay().addHiddenComponents(DataComponentTypes.BANNER_PATTERNS).build());
        if (menu && arte()) {
            i.setData(DataComponentTypes.ITEM_MODEL, Key.key("reinos", "brasoes/" + b.simbolo()));
            i.setData(DataComponentTypes.CUSTOM_MODEL_DATA, CustomModelData.customModelData().addColor(b.pano().getColor()).addColor(b.detalhe().getColor()).build());
        }
        return i;
    }

    // ------------------------------------------------------------ tela
    private static final class Tela implements InventoryHolder {
        final Player jogador;
        final Dados.Reino reino;
        final Brasao rascunho;
        final Inventory inventario;
        final Map<Integer, Runnable> acoes = new HashMap<>();
        /** Papel de quem abriu. Se mudar com a tela aberta, ela fecha. */
        final boolean soberano;
        boolean usada;

        Tela(Player jogador, Dados.Reino reino, Brasao rascunho, String titulo) {
            this.jogador = jogador;
            this.reino = reino;
            this.rascunho = rascunho;
            this.soberano = jogador.getUniqueId().equals(reino.dono);
            inventario = Bukkit.createInventory(this, 54, Component.text(titulo));
        }

        @Override public Inventory getInventory() { return inventario; }

        void por(int slot, ItemStack i, String nome, TextColor cor, Runnable acao, String... linhas) {
            i.editMeta(m -> {
                m.displayName(Component.text(nome, cor).decoration(TextDecoration.ITALIC, false));
                m.lore(Arrays.stream(linhas).map(l -> (Component)Component.text(l, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false)).toList());
            });
            inventario.setItem(slot, i);
            if (acao != null) acoes.put(slot, acao);
        }
    }

    private ItemStack icone(String desenho, Material material) {
        ItemStack i = new ItemStack(material);
        if (arte()) i.setData(DataComponentTypes.ITEM_MODEL, Key.key("reinos", "interface/" + desenho));
        return i;
    }

    public void abrir(Player pl) {
        if (!p.getConfig().getBoolean(CHAVE, false)) {
            pl.sendMessage("A escolha de brasão está desligada neste servidor.");
            return;
        }
        Dados.Reino r = p.armazem.reinoDe(pl.getUniqueId());
        if (r == null) {
            pl.sendMessage("Entre em um reino primeiro.");
            return;
        }
        principal(pl, r, de(r));
    }

    private void principal(Player pl, Dados.Reino r, Brasao b) {
        boolean soberano = pl.getUniqueId().equals(r.dono), mudou = !b.equals(de(r));
        String motivo = impedimento(r, b);
        Tela t = new Tela(pl, r, b, "Brasão · " + r.nome);
        t.por(4, item(b, true), mudou ? "Como vai ficar" : "Brasão de " + r.nome, OURO, null,
            "Símbolo: " + nome(b.simbolo()), "Pano: " + nome(b.pano()), "Detalhe: " + nome(b.detalhe()),
            b.poucoContraste() ? "Cores parecidas: o símbolo aparece pouco." : "Bom contraste.");
        if (soberano) {
            t.por(SIMBOLO, item(b, true), "Trocar símbolo", OURO, () -> simbolos(pl, r, b), "Agora: " + nome(b.simbolo()));
            t.por(PANO, new ItemStack(Material.valueOf(b.pano() + "_WOOL")), "Trocar cor do pano", OURO, () -> cores(pl, r, b, "Cor do pano", b.pano(), c -> principal(pl, r, b.comPano(c))), "Agora: " + nome(b.pano()));
            t.por(DETALHE, new ItemStack(Material.valueOf(b.detalhe() + "_DYE")), "Trocar cor do detalhe", OURO, () -> cores(pl, r, b, "Cor do detalhe", b.detalhe(), c -> principal(pl, r, b.comDetalhe(c))), "Agora: " + nome(b.detalhe()));
            if (mudou) t.por(GUARDAR, icone(motivo == null ? "ok" : "cadeado", motivo == null ? Material.LIME_CONCRETE : Material.ORANGE_CONCRETE), motivo == null ? "Guardar brasão" : "Ainda não dá para guardar",
                motivo == null ? NamedTextColor.GREEN : NamedTextColor.GOLD, motivo != null ? null : () -> {
                    String erro = guardar(r, b);
                    pl.sendMessage(Component.text(erro == null ? "Brasão de " + r.nome + " guardado." : erro, erro == null ? NamedTextColor.GREEN : NamedTextColor.RED));
                    principal(pl, r, erro == null ? de(r) : b);
                }, motivo == null ? "Pode mudar de novo quando quiser." : motivo);
        } else {
            t.por(SIMBOLO + 3, icone("perg", Material.PAPER), "Só o soberano escolhe", NamedTextColor.WHITE, null, "Você pode copiar o brasão para um estandarte.");
        }
        if (!mudou) t.por(ESTANDARTE, item(b, false), "Copiar para um estandarte", OURO, () -> { copiar(pl, r); principal(pl, r, de(r)); },
            "Segure um estandarte liso, cor " + nome(b.pano()) + ".", "Gasta 1 corante, cor " + nome(b.detalhe()) + ".", "Vale para parede, chão e escudo.");
        t.por(FECHAR, icone("fechar", Material.BARRIER), "Fechar", NamedTextColor.RED, pl::closeInventory);
        pl.openInventory(t.inventario);
    }

    private void simbolos(Player pl, Dados.Reino r, Brasao b) {
        Tela t = new Tela(pl, r, b, "Escolha o símbolo");
        int slot = 9;
        for (String s : Brasao.SIMBOLOS) t.por(slot++, item(b.comSimbolo(s), true), nome(s), s.equals(b.simbolo()) ? NamedTextColor.WHITE : OURO, () -> principal(pl, r, b.comSimbolo(s)), s.equals(b.simbolo()) ? "Atual." : "Clique para usar.");
        t.por(45, icone("voltar", Material.ARROW), "Voltar", NamedTextColor.WHITE, () -> principal(pl, r, b));
        pl.openInventory(t.inventario);
    }

    private void cores(Player pl, Dados.Reino r, Brasao b, String titulo, DyeColor atual, Consumer<DyeColor> escolher) {
        Tela t = new Tela(pl, r, b, titulo);
        int slot = 9;
        for (DyeColor c : DyeColor.values()) t.por(slot++, new ItemStack(Material.valueOf(c + "_WOOL")), nome(c), c == atual ? NamedTextColor.WHITE : OURO, () -> escolher.accept(c), c == atual ? "Atual." : "Clique para usar.");
        t.por(45, icone("voltar", Material.ARROW), "Voltar", NamedTextColor.WHITE, () -> principal(pl, r, b));
        pl.openInventory(t.inventario);
    }

    /** Troca 1 estandarte liso e 1 corante por 1 estandarte com o brasão guardado. */
    private void copiar(Player pl, Dados.Reino r) {
        Brasao b = de(r);
        ItemStack mao = pl.getInventory().getItemInMainHand();
        ItemStack corante = new ItemStack(Material.valueOf(b.detalhe() + "_DYE"));
        if (!mao.isSimilar(new ItemStack(estandarte(b.pano())))) {
            pl.sendMessage(Component.text("Segure um estandarte liso, cor " + nome(b.pano()) + ".", NamedTextColor.RED));
        } else if (!pl.getInventory().containsAtLeast(corante, 1)) {
            pl.sendMessage(Component.text("Falta 1 corante, cor " + nome(b.detalhe()) + ".", NamedTextColor.RED));
        } else {
            ItemStack pronto = item(b, false);
            pronto.editMeta(m -> m.itemName(Component.text("Estandarte de " + r.nome)));
            pl.getInventory().removeItem(corante);
            if (mao.getAmount() == 1) pl.getInventory().setItemInMainHand(pronto);
            else {
                mao.setAmount(mao.getAmount() - 1);
                pl.getInventory().setItemInMainHand(mao);
                pl.getInventory().addItem(pronto).values().forEach(sobra -> pl.getWorld().dropItem(pl.getLocation(), sobra));
            }
            pl.sendMessage(Component.text("Estandarte de " + r.nome + " pronto.", NamedTextColor.GREEN));
        }
    }

    public static String nome(String simbolo) {
        return switch (simbolo) {
            case "folha" -> "Folha"; case "dragao" -> "Dragão"; case "arvore" -> "Árvore"; case "espadas" -> "Espadas";
            default -> Character.toUpperCase(simbolo.charAt(0)) + simbolo.substring(1);
        };
    }

    public static String nome(DyeColor c) {
        return switch (c) {
            case WHITE -> "branca"; case ORANGE -> "laranja"; case MAGENTA -> "magenta"; case LIGHT_BLUE -> "azul-clara"; case YELLOW -> "amarela"; case LIME -> "verde-limão"; case PINK -> "rosa"; case GRAY -> "cinza";
            case LIGHT_GRAY -> "cinza-clara"; case CYAN -> "ciano"; case PURPLE -> "roxa"; case BLUE -> "azul"; case BROWN -> "marrom"; case GREEN -> "verde"; case RED -> "vermelha"; case BLACK -> "preta";
        };
    }

    @EventHandler public void arrastar(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Tela) e.setCancelled(true);
    }

    @EventHandler public void clicar(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Tela t)) return;
        e.setCancelled(true);
        Runnable acao = t.acoes.get(e.getRawSlot());
        if (e.getWhoClicked() != t.jogador || e.getClick() != ClickType.LEFT && e.getClick() != ClickType.RIGHT || acao == null || t.usada) return;
        t.usada = true;
        Bukkit.getScheduler().runTask(p, () -> {
            if (!t.jogador.isOnline() || t.jogador.getOpenInventory().getTopInventory().getHolder() != t) return;
            // Saiu do reino, perdeu o trono ou o piloto foi desligado com a tela aberta.
            if (!p.getConfig().getBoolean(CHAVE, false) || p.armazem.reinoDe(t.jogador.getUniqueId()) != t.reino || t.soberano != t.jogador.getUniqueId().equals(t.reino.dono)) {
                t.jogador.closeInventory();
                return;
            }
            acao.run();
        });
    }

    @EventHandler public void desligar(PluginDisableEvent e) {
        if (e.getPlugin() != p) return;
        for (Player pl : Bukkit.getOnlinePlayers()) if (pl.getOpenInventory().getTopInventory().getHolder() instanceof Tela) pl.closeInventory();
    }
}
