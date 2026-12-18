package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Classe;
import br.reinos.modelo.Dados;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.*;

/**
 * Sistema de Roubo com Minigame de Lockpick:
 *  - Permite tentar roubar baús/containers de outro reino SOMENTE enquanto pelo menos 1 membro (ou dono) estiver ONLINE!
 *  - Abre um minigame interativo de 27 slots: um cursor desliza na linha do meio; clique quando passar na zona verde!
 *  - 5 pinos (4 para Ladino/Assassino):
 *      • 0 erros (perfeito): abre o baú SILENCIOSAMENTE, sem nenhum aviso ao dono nem ao servidor!
 *      • 1 ou 2 erros ao abrir: abre o baú, MAS avisa o dono/membros do reino e TODOS do servidor que o reino foi roubado (SEM revelar o nome do ladrão!).
 *      • 3 erros: a gazua quebra (recarga 30s) e dispara o alerta anônimo de invasão!
 */
public final class Lockpick implements Listener {

    public static final int MAX_ERROS = 3;
    private static final long JANELA_ARROMBADO_MS = 20_000L;
    private static final long RECARGA_FALHA_MS = 20_000L;

    public static final class Sessao {
        public final UUID ladrao;
        public final String reinoId;
        public final String reinoNome;
        public final Block bloco;
        public final int totalPinos;
        public int pinoAtual = 0;
        public int erros = 0;
        public int cursor = 0;
        public int direcao = 1;
        public int zonaInicio;
        public int zonaLargura;
        public Inventory inv;

        public Sessao(UUID ladrao, String reinoId, String reinoNome, Block bloco, int totalPinos, int zonaInicio, int zonaLargura) {
            this.ladrao = ladrao;
            this.reinoId = reinoId;
            this.reinoNome = reinoNome;
            this.bloco = bloco;
            this.totalPinos = totalPinos;
            this.zonaInicio = zonaInicio;
            this.zonaLargura = zonaLargura;
        }

        public boolean noAlvo() {
            return cursor >= zonaInicio && cursor < zonaInicio + zonaLargura;
        }

        public void avancarCursor() {
            cursor += direcao;
            if (cursor >= 8) { cursor = 8; direcao = -1; }
            else if (cursor <= 0) { cursor = 0; direcao = 1; }
        }
    }

    private static final class HolderLockpick implements InventoryHolder {
        final UUID ladrao;
        Inventory inv;
        HolderLockpick(UUID ladrao) { this.ladrao = ladrao; }
        @Override public Inventory getInventory() { return inv; }
    }

    private final ReinosPlugin p;
    private final Map<UUID, Sessao> sessoes = new HashMap<>();
    /** Baús recentemente destravados por um ladrão: chave "uuid|mundo_x_y_z" -> expiraEmMs */
    private final Map<String, Long> destravados = new HashMap<>();
    private final Map<UUID, Long> recargaFalha = new HashMap<>();

    public Lockpick(ReinosPlugin p) {
        this.p = p;
    }

    public void iniciar() {
        Bukkit.getPluginManager().registerEvents(this, p);
        Bukkit.getScheduler().runTaskTimer(p, this::tique, 4L, 4L);
    }

    private static String chaveBau(UUID u, Block b) {
        return u + "|" + b.getWorld().getName() + "_" + b.getX() + "_" + b.getY() + "_" + b.getZ();
    }

    /** Verifica se pelo menos um membro (ou o dono) do reino está online no servidor agora. */
    public static boolean alguemOnline(Dados.Reino r) {
        if (r == null) return false;
        if (r.dono != null && Bukkit.getPlayer(r.dono) != null) return true;
        for (UUID m : r.membros) {
            if (Bukkit.getPlayer(m) != null) return true;
        }
        return false;
    }

    /** Chamado por ReinosPlugin.abrir quando o jogador não tem permissão normal no container. */
    public void tentarAbrir(PlayerInteractEvent e) {
        Player pl = e.getPlayer();
        Block b = e.getClickedBlock();
        if (b == null || !(b.getState() instanceof Container)) return;

        // Se já destravou este baú nos últimos 60s, deixa abrir normalmente!
        String ck = chaveBau(pl.getUniqueId(), b);
        if (destravados.getOrDefault(ck, 0L) > System.currentTimeMillis()) {
            return;
        }

        // Nunca permite arrombar dentro do Spawn protegido
        e.setCancelled(true);
        Dados.Reino r = p.reinos.reinoEm(b.getWorld().getName(), b.getX(), b.getZ());
        if (r == null) {
            pl.sendActionBar(Component.text("Área protegida do Spawn — não é possível roubar aqui.", NamedTextColor.RED));
            return;
        }
        if (r.npc) {
            pl.sendActionBar(Component.text("Baú de reino NPC protegido.", NamedTextColor.RED));
            return;
        }
        if (!alguemOnline(r)) {
            pl.sendActionBar(Component.text("🔒 Ninguém de " + r.nome + " está online! Só dá para roubar enquanto estiverem no servidor.", NamedTextColor.RED));
            return;
        }
        long faltaCd = recargaFalha.getOrDefault(pl.getUniqueId(), 0L) - System.currentTimeMillis();
        if (faltaCd > 0) {
            pl.sendActionBar(Component.text("🔧 Gazua quebrada! Tente novamente em " + ((faltaCd / 1000L) + 1) + "s.", NamedTextColor.YELLOW));
            return;
        }
        if (pl.getGameMode() != GameMode.SURVIVAL) return;

        abrirMinigame(pl, r, b);
    }

    private void abrirMinigame(Player pl, Dados.Reino r, Block b) {
        Dados.Jogador j = p.armazem.jogadores.get(pl.getUniqueId());
        boolean perito = j != null && (j.classe == Classe.LADINO || j.classe == Classe.ASSASSINO);
        int pinos = perito ? 4 : 5;
        int largura = perito ? 2 : 2; // 2 slots verdes para ser desafiador mas justo!
        int zona = ThreadLocalRandom.current().nextInt(0, 9 - largura + 1);

        Sessao s = new Sessao(pl.getUniqueId(), r.id, r.nome, b, pinos, zona, largura);
        HolderLockpick h = new HolderLockpick(pl.getUniqueId());
        Inventory inv = Bukkit.createInventory(h, 27, Component.text("🔐 Lockpick · " + r.nome));
        h.inv = inv;
        s.inv = inv;
        sessoes.put(pl.getUniqueId(), s);
        desenhar(s);
        pl.openInventory(inv);
        pl.playSound(pl.getLocation(), Sound.BLOCK_IRON_DOOR_CLOSE, 0.5f, 1.5f);
    }

    private static ItemStack item(Material m, String nome, TextColor cor, List<String> lore, boolean brilho) {
        ItemStack it = new ItemStack(m);
        it.setData(DataComponentTypes.ITEM_NAME, Component.text(nome, cor));
        it.setData(DataComponentTypes.LORE, ItemLore.lore(lore.stream()
                .map(s -> Component.text(s, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false)).toList()));
        if (brilho) it.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
        it.unsetData(DataComponentTypes.ATTRIBUTE_MODIFIERS);
        return it;
    }

    private void desenhar(Sessao s) {
        if (s.inv == null) return;
        s.inv.clear();
        // Linha superior: pinos e status de furtividade
        int inicioPinos = (9 - s.totalPinos) / 2;
        for (int i = 0; i < s.totalPinos; i++) {
            Material m = i < s.pinoAtual ? Material.LIME_DYE : (i == s.pinoAtual ? Material.YELLOW_DYE : Material.GRAY_DYE);
            String st = i < s.pinoAtual ? "✔ Pino " + (i + 1) + " destravado" : (i == s.pinoAtual ? "▶ Pino " + (i + 1) + " atual" : "🔒 Pino " + (i + 1) + " travado");
            s.inv.setItem(inicioPinos + i, item(m, st, i < s.pinoAtual ? NamedTextColor.GREEN : NamedTextColor.GOLD,
                    List.of("Erros: " + s.erros + "/" + MAX_ERROS,
                            s.erros == 0 ? "✦ 0 erros = ROUBO SILENCIOSO (sem aviso)!" : "⚠ Com erro = alarme global ao abrir!"),
                    i == s.pinoAtual));
        }

        // Linha do meio (slots 9..17): trilho da fechadura com zona verde + cursor móvel
        for (int i = 0; i < 9; i++) {
            boolean alvo = i >= s.zonaInicio && i < s.zonaInicio + s.zonaLargura;
            boolean aqui = i == s.cursor;
            if (aqui) {
                s.inv.setItem(9 + i, item(Material.TRIPWIRE_HOOK,
                        alvo ? "🔓 CLIQUE AGORA! (NO ALVO!)" : "🔑 Gazua em movimento...",
                        alvo ? NamedTextColor.GREEN : NamedTextColor.YELLOW,
                        List.of("Clique quando a chave passar sobre o vidro VERDE!"), true));
            } else if (alvo) {
                s.inv.setItem(9 + i, item(Material.LIME_STAINED_GLASS_PANE, "✦ ZONA DE DESTRAVE", NamedTextColor.GREEN,
                        List.of("Clique quando a gazua estiver aqui!"), false));
            } else {
                s.inv.setItem(9 + i, item(Material.BLACK_STAINED_GLASS_PANE, "▪ Fechadura", NamedTextColor.DARK_GRAY,
                        List.of("Evite clicar fora da zona verde!"), false));
            }
        }

        // Linha inferior: botão central de clique rápido
        s.inv.setItem(22, item(Material.IRON_NUGGET, "🔓 FORÇAR PINO (" + (s.pinoAtual + 1) + "/" + s.totalPinos + ")", NamedTextColor.AQUA,
                List.of("Clique AQUI (ou em qualquer slot) no tempo certo!",
                        s.erros == 0 ? "Status: 🤫 Silencioso (sem erros!)" : "Status: 🚨 Barulhento (" + s.erros + " erro(s))"), false));
    }

    private void tique() {
        Iterator<Map.Entry<UUID, Sessao>> it = sessoes.entrySet().iterator();
        while (it.hasNext()) {
            Sessao s = it.next().getValue();
            Player pl = Bukkit.getPlayer(s.ladrao);
            if (pl == null || !pl.isOnline() || !(pl.getOpenInventory().getTopInventory().getHolder() instanceof HolderLockpick)) {
                it.remove();
                continue;
            }
            if (!pl.getWorld().equals(s.bloco.getWorld()) || pl.getLocation().distanceSquared(s.bloco.getLocation()) > 36.0) {
                pl.closeInventory();
                it.remove();
                continue;
            }
            s.avancarCursor();
            desenhar(s);
        }
    }

    @EventHandler
    public void clicar(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof HolderLockpick h)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player pl) || !h.ladrao.equals(pl.getUniqueId())) return;
        Sessao s = sessoes.get(pl.getUniqueId());
        if (s == null) return;

        if (s.noAlvo()) {
            s.pinoAtual++;
            pl.playSound(pl.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 1.4f + s.pinoAtual * 0.1f);
            if (s.pinoAtual >= s.totalPinos) {
                concluirSucesso(pl, s);
            } else {
                s.zonaInicio = ThreadLocalRandom.current().nextInt(0, 9 - s.zonaLargura + 1);
                desenhar(s);
            }
        } else {
            s.erros++;
            pl.playSound(pl.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.9f, 0.75f);
            if (s.erros >= MAX_ERROS) {
                sessoes.remove(pl.getUniqueId());
                recargaFalha.put(pl.getUniqueId(), System.currentTimeMillis() + RECARGA_FALHA_MS);
                pl.closeInventory();
                pl.sendMessage(Component.text("✖ A gazua quebrou (3 erros)! O alarme disparou!", NamedTextColor.RED));
                dispararAlarme(s.reinoId, s.reinoNome, false);
            } else {
                pl.sendActionBar(Component.text("⚠ Pino escapou! (" + s.erros + "/" + MAX_ERROS + " erros — o roubo já não será silencioso!)", NamedTextColor.RED));
                desenhar(s);
            }
        }
    }

    private void concluirSucesso(Player pl, Sessao s) {
        sessoes.remove(pl.getUniqueId());
        destravados.put(chaveBau(pl.getUniqueId(), s.bloco), System.currentTimeMillis() + JANELA_ARROMBADO_MS);
        pl.closeInventory();

        boolean silencioso = s.erros == 0;
        if (silencioso) {
            pl.sendMessage(Component.text("🔓 Fechadura aberta SEM ERROS! Roubo silencioso — nenhum alarme foi disparado!", NamedTextColor.GREEN));
            pl.playSound(pl.getLocation(), Sound.BLOCK_CHEST_OPEN, 0.6f, 1.2f);
        } else {
            pl.sendMessage(Component.text("🔓 Fechadura aberta com barulho (" + s.erros + " erro(s))! O alarme disparou para o servidor!", NamedTextColor.GOLD));
            dispararAlarme(s.reinoId, s.reinoNome, true);
        }

        // Abre o inventário real do baú/container no tick seguinte!
        Bukkit.getScheduler().runTask(p, () -> {
            if (!pl.isOnline()) return;
            if (s.bloco.getState() instanceof Container c) {
                pl.openInventory(c.getInventory());
            }
        });
    }

    /** Alerta anônimo (NUNCA revela o nome do ladrão!) para o dono/membros do reino e para todo o servidor. */
    private void dispararAlarme(String reinoId, String reinoNome, boolean roubou) {
        Dados.Reino r = p.armazem.reinos.get(reinoId);
        Component avisoDono = Component.text(roubou
                ? "🚨 ALARME! Alguém arrombou um baú e está roubando o seu reino (" + reinoNome + ")!"
                : "🚨 ALARME! Alguém tentou arrombar um baú em " + reinoNome + "!", NamedTextColor.RED);
        if (r != null) {
            Set<UUID> notificar = new HashSet<>(r.membros);
            if (r.dono != null) notificar.add(r.dono);
            for (UUID u : notificar) {
                Player m = Bukkit.getPlayer(u);
                if (m != null) {
                    m.sendMessage(avisoDono);
                    m.playSound(m.getLocation(), Sound.BLOCK_BELL_USE, 1.0f, 0.7f);
                }
            }
        }
        Component global = Component.text(roubou
                ? "🚨 ROUBO! Alguém acabou de roubar um baú do reino " + reinoNome + "!"
                : "🚨 INVASÃO! Alguém disparou o alarme tentando arrombar um baú em " + reinoNome + "!", NamedTextColor.GOLD);
        Bukkit.broadcast(global);
    }

    @EventHandler public void arrastar(InventoryDragEvent e) { if (e.getView().getTopInventory().getHolder() instanceof HolderLockpick) e.setCancelled(true); }
    @EventHandler public void fechar(InventoryCloseEvent e) { sessoes.remove(e.getPlayer().getUniqueId()); }
    @EventHandler public void saiu(PlayerQuitEvent e) { sessoes.remove(e.getPlayer().getUniqueId()); }
}
