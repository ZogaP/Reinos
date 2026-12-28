package br.reinos.colonia;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.regras.Regras;
import br.reinos.servico.EstoqueBau;
import java.util.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.data.type.Lectern;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;

/** Painéis vanilla por jogador. Só as seleções de blocos sobrevivem ao fechamento do menu. */
public final class MenuHuts implements Listener {
    private final ReinosPlugin plugin;
    private final HutsJogo jogo;
    private final Map<UUID, Selecao> selecoes = new HashMap<>();

    private record Selecao(Dados.Reino reino, Block atril, Hut.Tipo tipo, Block canto, Hut hut, String categoria) {}

    public MenuHuts(ReinosPlugin plugin, HutsJogo jogo) {
        this.plugin = plugin;
        this.jogo = jogo;
    }

    private static final class Tela implements InventoryHolder {
        final Player jogador;
        final Dados.Reino reino;
        final Inventory inventario;
        final Map<Integer, Runnable> acoes = new HashMap<>();

        Tela(Player jogador, Dados.Reino reino, String titulo, int linhas) {
            this.jogador = jogador;
            this.reino = reino;
            inventario = Bukkit.createInventory(this, linhas * 9, Component.text(titulo, NamedTextColor.DARK_GREEN));
        }

        @Override public Inventory getInventory() { return inventario; }

        void botao(int slot, Material material, String nome, Runnable acao, String... detalhes) {
            ItemStack item = new ItemStack(material);
            item.editMeta(meta -> {
                meta.displayName(Component.text(nome, NamedTextColor.GOLD).decoration(TextDecoration.ITALIC, false));
                meta.lore(Arrays.stream(detalhes).map(linha -> Component.text(linha, NamedTextColor.GRAY)
                    .decoration(TextDecoration.ITALIC, false)).toList());
            });
            inventario.setItem(slot, item);
            if (acao != null) acoes.put(slot, acao);
        }

        void abrir() { jogador.openInventory(inventario); }
    }

    @EventHandler public void arrastar(InventoryDragEvent e) {
        if (e.getView().getTopInventory().getHolder() instanceof Tela) e.setCancelled(true);
    }

    @EventHandler public void clicar(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Tela tela)) return;
        e.setCancelled(true);
        if (e.getWhoClicked() != tela.jogador || e.getClick() != ClickType.LEFT && e.getClick() != ClickType.RIGHT) return;
        Runnable acao = tela.acoes.get(e.getRawSlot());
        if (acao == null) return;
        Player p = tela.jogador;
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!p.isOnline() || p.getOpenInventory().getTopInventory().getHolder() != tela) return;
            if (jogo.reino(p) != tela.reino) { p.closeInventory(); return; }
            try { acao.run(); }
            catch (IllegalArgumentException | IllegalStateException erro) { avisar(p, erro.getMessage()); }
        });
    }

    private void avisar(Player p, String texto) {
        p.sendMessage(Component.text(texto, NamedTextColor.YELLOW));
        p.sendActionBar(Component.text(texto, NamedTextColor.YELLOW));
    }

    @EventHandler public void sair(PlayerQuitEvent e) {
        selecoes.remove(e.getPlayer().getUniqueId());
        jogo.sair(e.getPlayer());
    }

    @EventHandler public void trocarMundo(PlayerChangedWorldEvent e) {
        selecoes.remove(e.getPlayer().getUniqueId());
        jogo.sair(e.getPlayer());
    }

    private void selecionar(Player p, Selecao s, String instrucao) {
        jogo.exigirDono(p, s.reino);
        p.closeInventory();
        selecoes.put(p.getUniqueId(), s);
        avisar(p, instrucao);
        p.sendMessage("Use a mão vazia. Agache para cancelar.");
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (selecoes.get(p.getUniqueId()) == s) {
                selecoes.remove(p.getUniqueId());
                avisar(p, "Seleção expirada. Volte ao atril.");
            }
        }, 2400L);
    }

    @EventHandler(ignoreCancelled = true)
    public void cancelar(PlayerToggleSneakEvent e) {
        if (e.isSneaking() && selecoes.remove(e.getPlayer().getUniqueId()) != null)
            avisar(e.getPlayer(), "Seleção cancelada.");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void interagir(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getHand() != EquipmentSlot.HAND) return;
        Block b = e.getClickedBlock();
        Player p = e.getPlayer();
        if (b == null || p.getGameMode() == GameMode.SPECTATOR) return;
        Selecao s = selecoes.get(p.getUniqueId());
        if (s != null && !e.hasItem()) {
            e.setCancelled(true);
            selecoes.remove(p.getUniqueId());
            if (p.isSneaking()) { avisar(p, "Seleção cancelada."); return; }
            try {
                jogo.exigirDono(p, s.reino);
                if (s.hut != null) {
                    Hut nova = jogo.vincular(p, s.reino, s.hut, b, s.categoria);
                    avisar(p, "Depósito vinculado.");
                    painel(p, s.reino, nova);
                } else if (s.canto == null) {
                    selecionar(p, new Selecao(s.reino, s.atril, s.tipo, b, null, null), "Agora clique no canto oposto do chão.");
                } else {
                    Area area = Area.entre(s.canto.getX(), Math.min(b.getY(), s.canto.getY()), s.canto.getZ(),
                        b.getX(), Math.max(b.getY(), s.canto.getY()) + 15, b.getZ());
                    confirmar(p, s.reino, s.atril, s.tipo, area);
                }
            } catch (IllegalArgumentException | IllegalStateException erro) { avisar(p, erro.getMessage()); }
            return;
        }
        if (!(b.getBlockData() instanceof Lectern atril) || atril.hasBook()) return;
        Dados.Reino r = jogo.reino(p);
        if (r == null) return;
        Hut h = jogo.achar(b);
        if (h != null && h.reinoId().equals(r.id)) {
            e.setCancelled(true);
            painel(p, r, h);
        } else if (h == null && !e.hasItem() && p.getUniqueId().equals(r.dono)
            && plugin.reinos.reinoEm(b.getWorld().getName(), b.getX(), b.getZ()) == r) {
            e.setCancelled(true);
            tipos(p, r, b);
        }
    }

    private static String nome(Hut.Tipo tipo) {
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

    private void tipos(Player p, Dados.Reino r, Block b) {
        Tela t = new Tela(p, r, "Registrar construção", 3);
        int slot = 11;
        for (Hut.Tipo tipo : Hut.Tipo.values()) {
            int raio = tipo == Hut.Tipo.LENHADOR ? 10 : 4;
            Area area = Area.entre(b.getX() - raio, b.getY() - 1, b.getZ() - raio,
                b.getX() + raio, b.getY() + 14, b.getZ() + raio);
            String dica = switch (tipo) {
                case LENHADOR -> "Inclua árvores naturais no terreno.";
                case ARMAZEM -> "Autorize baús e barris para o reino.";
                case SEDE -> "Registre o centro do reino.";
                case RESIDENCIA -> "Registre uma moradia existente.";
                case CONSTRUTOR -> "Registre a oficina de construção.";
            };
            t.botao(slot++, icone(tipo), nome(tipo), () -> confirmar(p, r, b, tipo, area), dica, "Clique para conferir a área.");
        }
        t.botao(18, Material.WRITTEN_BOOK, "Crônicas do Reino", () -> jogo.cronicas(p));
        t.botao(22, Material.MAP, "Construções do reino", () -> lista(p, r, 0));
        t.botao(26, Material.BARRIER, "Cancelar", p::closeInventory);
        t.abrir();
    }

    private String dimensoes(Area a) {
        return (a.maxX() - a.minX() + 1) + " × " + (a.maxZ() - a.minZ() + 1) + " blocos de terreno";
    }

    private void confirmar(Player p, Dados.Reino r, Block b, Hut.Tipo tipo, Area a) {
        Tela t = new Tela(p, r, nome(tipo) + " • Área", 3);
        t.botao(11, Material.LIME_CONCRETE, "Confirmar construção", () -> {
            Hut h = jogo.registrar(p, r, b, tipo, a);
            avisar(p, "Construção registrada no atril.");
            painel(p, r, h);
        }, dimensoes(a), "De " + a.minX() + ", " + a.minY() + ", " + a.minZ(),
            "Até " + a.maxX() + ", " + a.maxY() + ", " + a.maxZ(), "Preserva os blocos existentes.");
        t.botao(15, Material.GOLDEN_SHOVEL, "Marcar dois cantos", () ->
            selecionar(p, new Selecao(r, b, tipo, null, null, null), "Clique no primeiro canto do chão."),
            "Clique no chão com a mão vazia.", "Inclua o atril. Limite de 64 × 64.");
        t.botao(22, Material.ARROW, "Voltar", () -> tipos(p, r, b));
        t.abrir();
    }

    private void painel(Player p, Dados.Reino r, Hut h) {
        boolean dono = p.getUniqueId().equals(r.dono);
        Tela t = new Tela(p, r, nome(h.tipo()) + " • Nível " + h.nivel() + "/5", 4);
        int madeira = plugin.estoqueBau.totalDisponivel(r, "madeira");
        int producao = plugin.trabalho.feito.getOrDefault(r.id, Map.of()).getOrDefault("madeira", 0);
        t.botao(10, icone(h.tipo()), nome(h.tipo()), null, dimensoes(h.area()),
            "Atril em " + h.x() + ", " + h.y() + ", " + h.z(), h.id());
        t.botao(12, Material.PLAYER_HEAD, "Equipe • " + h.trabalhadores().size(), () -> equipe(p, r, h, 0),
            dono ? "Escolha quem trabalha aqui." : "Consultar cidadãos vinculados.");
        t.botao(14, Material.OAK_LOG, "Madeira do reino", null, "Disponível no estoque: " + madeira,
            "Entregue no ciclo: " + producao);
        if (h.nivel() < 5) {
            t.botao(16, Material.ANVIL, "Melhorar para nível " + (h.nivel() + 1), dono ? () -> melhoria(p, r, h) : null,
                "Reino de nível " + (h.nivel() + 1) + " ou maior", "Custo: " + (16 * h.nivel()) + " madeiras",
                dono ? "Clique para revisar." : "Apenas o soberano pode melhorar.");
        } else t.botao(16, Material.NETHER_STAR, "Nível máximo", null);
        String aviso = "Sem pendências de cadastro";
        if (h.tipo() == Hut.Tipo.ARMAZEM) {
            var resumo = plugin.estoqueBau.resumo(r, h);
            if (resumo.depositos() == 0) aviso = "Nenhum depósito acessível";
            else if (resumo.livres() == 0) aviso = "Sem espaços vazios";
            t.botao(21, Material.CHEST, "Depósitos acessíveis • " + resumo.depositos(),
                dono ? () -> categorias(p, r, h) : null, "Espaços vazios: " + resumo.livres() + " de " + resumo.slots(),
                dono ? "Clique para vincular ou mudar a categoria." : "Só o soberano altera os vínculos.");
        } else if (h.tipo() == Hut.Tipo.LENHADOR) {
            if (plugin.vida.racaDo(r) == br.reinos.modelo.Raca.TRITAO) aviso = "Tritões mantêm os ofícios aquáticos";
            else if (h.trabalhadores().isEmpty()) aviso = "Escolha um cidadão na equipe";
            else if (!plugin.estoqueBau.temBau(r)) aviso = "Falta um depósito no reino";
        }
        t.botao(23, Material.PAPER, aviso, () -> painel(p, r, jogo.listar(r).stream().filter(atual -> atual.id().equals(h.id())).findFirst().orElseThrow()),
            "Clique para atualizar.");
        t.botao(27, Material.WRITTEN_BOOK, "Crônicas do Reino", () -> jogo.cronicas(p));
        t.botao(31, Material.MAP, "Construções do reino", () -> lista(p, r, 0));
        t.botao(35, Material.BARRIER, "Fechar", p::closeInventory);
        t.abrir();
    }

    private void melhoria(Player p, Dados.Reino r, Hut h) {
        Tela t = new Tela(p, r, "Confirmar melhoria", 3);
        t.botao(11, Material.LIME_CONCRETE, "Pagar " + (16 * h.nivel()) + " madeiras",
            () -> painel(p, r, jogo.melhorar(p, r, h)), nome(h.tipo()) + " • Nível " + (h.nivel() + 1));
        t.botao(15, Material.RED_CONCRETE, "Cancelar", () -> painel(p, r, h));
        t.abrir();
    }

    private void categorias(Player p, Dados.Reino r, Hut h) {
        Tela t = new Tela(p, r, "Vincular depósito", 3);
        int slot = 9;
        List<String> categorias = new ArrayList<>(Regras.ITEM_DA_CATEGORIA.keySet());
        Collections.sort(categorias);
        categorias.addFirst("");
        for (String cat : categorias) {
            String nome = cat.isEmpty() ? "Qualquer material" : cat.substring(0, 1).toUpperCase(Locale.ROOT) + cat.substring(1);
            t.botao(slot++, cat.isEmpty() ? Material.CHEST : EstoqueBau.materialDaCategoria(cat), nome,
                () -> selecionar(p, new Selecao(r, null, h.tipo(), null, h, cat), "Clique em um baú ou barril do armazém."),
                "Escolha a categoria do depósito.", "Depois clique no baú ou barril.");
        }
        t.botao(22, Material.ARROW, "Voltar", () -> painel(p, r, h));
        t.abrir();
    }

    private void equipe(Player p, Dados.Reino r, Hut h, int pagina) {
        Tela t = new Tela(p, r, "Equipe • " + nome(h.tipo()), 6);
        Map<Integer, Hut> postos = new HashMap<>();
        for (Hut outra : jogo.listar(r)) for (int i : outra.trabalhadores()) postos.put(i, outra);
        Map<Integer, String> profissoes = new HashMap<>();
        for (var e : plugin.vida.entidades(r, "cidadao")) {
            int i = e.getPersistentDataContainer().getOrDefault(plugin.vida.kIndice, PersistentDataType.INTEGER, -1);
            if (plugin.vida.profissao(e) != null) profissoes.put(i, plugin.vida.profissao(e).toLowerCase(Locale.ROOT));
        }
        List<Integer> indices = new ArrayList<>(h.trabalhadores());
        for (int i = 0; i < r.cidadaos(); i++) if (!indices.contains(i) && profissoes.containsKey(i)) indices.add(i);
        if (indices.isEmpty()) t.botao(22, Material.PAPER, "Nenhum cidadão por perto", null,
            "Confira as moradias e aguarde os cidadãos.");
        for (int pos = pagina * 45; pos < Math.min(indices.size(), pagina * 45 + 45); pos++) {
            int i = indices.get(pos);
            boolean aqui = h.trabalhadores().contains(i);
            Hut posto = postos.get(i);
            boolean livre = posto == null;
            boolean editar = p.getUniqueId().equals(r.dono) && (aqui || livre);
            String estado = aqui ? "Nesta equipe" : livre ? "Disponível" : "Ocupado em " + nome(posto.tipo());
            t.botao(pos % 45, aqui ? Material.LIME_DYE : livre ? Material.PLAYER_HEAD : Material.GRAY_DYE,
                "Cidadão " + i + " • " + estado,
                editar ? () -> equipe(p, r, jogo.trabalhador(p, r, h, i, !aqui), pagina) : null,
                "Ofício original: " + profissoes.getOrDefault(i, "ausente"),
                editar ? aqui ? "Clique para remover." : "Clique para atribuir." : estado);
        }
        if (pagina > 0) t.botao(45, Material.ARROW, "Anterior", () -> equipe(p, r, h, pagina - 1));
        if (indices.size() > (pagina + 1) * 45) t.botao(53, Material.ARROW, "Próxima", () -> equipe(p, r, h, pagina + 1));
        t.botao(49, Material.LECTERN, "Voltar", () -> painel(p, r, h));
        t.abrir();
    }

    private void lista(Player p, Dados.Reino r, int pagina) {
        Tela t = new Tela(p, r, "Construções do reino", 6);
        List<Hut> huts = jogo.listar(r);
        for (int i = pagina * 45; i < Math.min(huts.size(), pagina * 45 + 45); i++) {
            Hut h = huts.get(i);
            t.botao(i % 45, icone(h.tipo()), nome(h.tipo()) + " • Nível " + h.nivel(), () -> painel(p, r, h),
                "Atril em " + h.x() + ", " + h.y() + ", " + h.z(), "Equipe: " + h.trabalhadores().size());
        }
        if (huts.isEmpty()) t.botao(22, Material.PAPER, "Nenhuma construção registrada", null);
        if (pagina > 0) t.botao(45, Material.ARROW, "Anterior", () -> lista(p, r, pagina - 1));
        if (huts.size() > (pagina + 1) * 45) t.botao(53, Material.ARROW, "Próxima", () -> lista(p, r, pagina + 1));
        t.botao(49, Material.BARRIER, "Fechar", p::closeInventory);
        t.abrir();
    }
}
