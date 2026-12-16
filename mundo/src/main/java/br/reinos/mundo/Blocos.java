package br.reinos.mundo;

import com.google.gson.JsonObject;
import java.util.*;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.NoteBlock;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/**
 * Blocos novos: estados de note_block com instrument=custom_head e notas 0..7 (o pack troca o visual desses estados).
 * Esses estados só aparecem no jogo normal com uma cabeça de jogador em cima de um bloco de nota afinado; aqui eles
 * ficam presos: não tocam, não se afinam, não mudam com vizinhos e não são empurrados.
 */
public final class Blocos implements Listener {
    private final MundoPlugin p;
    private final Map<Integer, String> porNota = new HashMap<>();
    private final Map<String, Integer> notaDe = new HashMap<>();
    /** blocos novos por chunk (mundo:cx:cz -> posição -> id); fica salvo no próprio chunk */
    private final Map<String, Map<Long, String>> registro = new HashMap<>();
    private final NamespacedKey kReg;

    public Blocos(MundoPlugin p) {
        this.p = p;
        this.kReg = new NamespacedKey(p, "blocos");
        for (var e : p.catalogo.itens.entrySet())
            if ("bloco".equals(Catalogo.txt(e.getValue(), "tipo", ""))) {
                int n = (int) Catalogo.num(e.getValue(), "nota", -1);
                porNota.put(n, e.getKey()); notaDe.put(e.getKey(), n);
            }
    }

    public int total() { return porNota.size(); }
    public int registrados() { return registro.values().stream().mapToInt(Map::size).sum(); }

    // ------------------------------------------------------------ registro por chunk
    private static String ck(Chunk c) { return c.getWorld().getName() + ":" + c.getX() + ":" + c.getZ(); }
    private static long pos(Block b) { return ((long) (b.getX() & 15) << 40) | ((long) (b.getZ() & 15) << 32) | (b.getY() & 0xffffffffL); }
    private static Block bloco(Chunk c, long k) { return c.getBlock((int) (k >>> 40) & 15, (int) k, (int) (k >>> 32) & 15); }

    private void registrar(Block b, String id) {
        Map<Long, String> m = registro.computeIfAbsent(ck(b.getChunk()), x -> new HashMap<>());
        if (id == null) m.remove(pos(b)); else m.put(pos(b), id);
        salvar(b.getChunk(), m);
    }

    private void salvar(Chunk c, Map<Long, String> m) {
        StringBuilder sb = new StringBuilder();
        m.forEach((k, id) -> sb.append(k).append('=').append(id).append(';'));
        if (m.isEmpty()) c.getPersistentDataContainer().remove(kReg);
        else c.getPersistentDataContainer().set(kReg, PersistentDataType.STRING, sb.toString());
    }

    private void carregar(Chunk c) {
        String s = c.getPersistentDataContainer().get(kReg, PersistentDataType.STRING);
        if (s == null || s.isEmpty()) return;
        Map<Long, String> m = new HashMap<>();
        for (String par : s.split(";")) {
            int i = par.indexOf('=');
            if (i > 0) try { m.put(Long.parseLong(par.substring(0, i)), par.substring(i + 1)); } catch (NumberFormatException ignored) {}
        }
        registro.put(ck(c), m);
        corrigir(c, m);
    }

    /** Volta o estado dos blocos registrados que o jogo mudou (instrumento recalculado pelo vizinho). */
    private void corrigir(Chunk c, Map<Long, String> m) {
        boolean mudou = false;
        Iterator<Map.Entry<Long, String>> it = m.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next(); Block b = bloco(c, e.getKey());
            if (b.getType() != Material.NOTE_BLOCK) { it.remove(); mudou = true; continue; }   // foi trocado por outra coisa
            if (!e.getValue().equals(id(b)) && notaDe.containsKey(e.getValue())) b.setBlockData(dados(e.getValue()), false);
        }
        if (mudou) salvar(c, m);
    }

    /** A cada 5 s: confere os blocos novos dos chunks carregados. */
    public void varrer() {
        for (World w : Bukkit.getWorlds())
            for (Chunk c : w.getLoadedChunks()) { Map<Long, String> m = registro.get(ck(c)); if (m != null && !m.isEmpty()) corrigir(c, m); }
    }

    public void varrerMundos() { for (World w : Bukkit.getWorlds()) for (Chunk c : w.getLoadedChunks()) carregar(c); }

    @EventHandler
    public void chunkCarregou(ChunkLoadEvent e) { carregar(e.getChunk()); }

    @EventHandler
    public void chunkDescarregou(ChunkUnloadEvent e) { registro.remove(ck(e.getChunk())); }

    private String registrado(Block b) { Map<Long, String> m = registro.get(ck(b.getChunk())); return m == null ? null : m.get(pos(b)); }

    public BlockData dados(String id) {
        NoteBlock nb = (NoteBlock) Material.NOTE_BLOCK.createBlockData();
        nb.setInstrument(Instrument.CUSTOM_HEAD);
        nb.setNote(new Note(notaDe.get(id)));
        nb.setPowered(false);
        return nb;
    }

    /** id do bloco novo nesse lugar, ou null. */
    public String id(Block b) {
        if (b.getType() != Material.NOTE_BLOCK) return null;
        NoteBlock nb = (NoteBlock) b.getBlockData();
        if (nb.getInstrument() != Instrument.CUSTOM_HEAD) return null;
        return porNota.get((int) nb.getNote().getId());
    }

    // ------------------------------------------------------------ colocar
    @EventHandler(priority = EventPriority.HIGH)
    public void colocar(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND || e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getClickedBlock() == null) return;
        String id = p.itens.id(e.getItem());
        if (id == null || !notaDe.containsKey(id)) {
            // clicar num bloco novo com a mão vazia ou item comum: não afina
            if (id(e.getClickedBlock()) != null && !e.getPlayer().isSneaking()) e.setUseInteractedBlock(Event.Result.DENY);
            return;
        }
        e.setCancelled(true);
        Player pl = e.getPlayer();
        Block alvo = e.getClickedBlock().getType().isAir() || e.getClickedBlock().isReplaceable() ? e.getClickedBlock() : e.getClickedBlock().getRelative(e.getBlockFace());
        if (!alvo.isReplaceable()) return;
        if (!alvo.getWorld().getNearbyEntities(alvo.getBoundingBox().expand(-0.01), en -> en instanceof org.bukkit.entity.LivingEntity).isEmpty()) return;
        BlockData antes = alvo.getBlockData();
        alvo.setBlockData(dados(id), false);
        BlockPlaceEvent ev = new BlockPlaceEvent(alvo, alvo.getState(), e.getClickedBlock(), e.getItem(), pl, true, EquipmentSlot.HAND);
        Bukkit.getPluginManager().callEvent(ev);   // respeita proteções de terreno
        if (ev.isCancelled() || !ev.canBuild()) { alvo.setBlockData(antes, false); return; }
        registrar(alvo, id);
        alvo.getWorld().playSound(alvo.getLocation().add(0.5, 0.5, 0.5), Sound.BLOCK_STONE_PLACE, 1, 0.9f);
        pl.swingMainHand();
        if (pl.getGameMode() != GameMode.CREATIVE) e.getItem().subtract();
    }

    // ------------------------------------------------------------ quebrar: solta o item certo
    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    public void quebrar(BlockBreakEvent e) {
        String id = id(e.getBlock());
        if (id == null) id = registrado(e.getBlock());
        if (id == null) return;
        registrar(e.getBlock(), null);
        e.setDropItems(false);
        if (e.getPlayer().getGameMode() != GameMode.CREATIVE)
            e.getBlock().getWorld().dropItemNaturally(e.getBlock().getLocation().add(0.5, 0.5, 0.5), p.itens.criar(id, 1));
    }

    @EventHandler(ignoreCancelled = true)
    public void explosao(EntityExplodeEvent e) { soltar(e.blockList()); }

    @EventHandler(ignoreCancelled = true)
    public void explosaoBloco(BlockExplodeEvent e) { soltar(e.blockList()); }

    private void soltar(List<Block> blocos) {
        Iterator<Block> it = blocos.iterator();
        while (it.hasNext()) {
            Block b = it.next(); String id = id(b);
            if (id == null) id = registrado(b);
            if (id == null) continue;
            it.remove();
            registrar(b, null);
            b.setType(Material.AIR, false);
            b.getWorld().dropItemNaturally(b.getLocation().add(0.5, 0.5, 0.5), p.itens.criar(id, 1));
        }
    }

    // ------------------------------------------------------------ manter o estado
    @EventHandler(ignoreCancelled = true)
    public void tocar(NotePlayEvent e) { if (id(e.getBlock()) != null) e.setCancelled(true); }

    @EventHandler(ignoreCancelled = true)
    public void fisica(BlockPhysicsEvent e) {
        Block b = e.getBlock();
        if (b.getType() != Material.NOTE_BLOCK) return;
        String reg = registrado(b);
        if (reg == null) return;
        e.setCancelled(true);
        Bukkit.getScheduler().runTask(p, () -> { if (b.getType() == Material.NOTE_BLOCK && !reg.equals(id(b))) b.setBlockData(dados(reg), false); });
    }

    @EventHandler(ignoreCancelled = true)
    public void redstone(BlockRedstoneEvent e) { if (id(e.getBlock()) != null) e.setNewCurrent(e.getOldCurrent()); }

    @EventHandler(ignoreCancelled = true)
    public void pistao(BlockPistonExtendEvent e) { for (Block b : e.getBlocks()) if (id(b) != null) { e.setCancelled(true); return; } }

    @EventHandler(ignoreCancelled = true)
    public void pistaoVolta(BlockPistonRetractEvent e) { for (Block b : e.getBlocks()) if (id(b) != null) { e.setCancelled(true); return; } }

    /** Colocar/quebrar um vizinho pode recalcular o instrumento: confere e corrige no tique seguinte. */
    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void vizinhoColocado(BlockPlaceEvent e) { vigiar(e.getBlockPlaced()); }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void vizinhoQuebrado(BlockBreakEvent e) { vigiar(e.getBlock()); }

    private void vigiar(Block centro) {
        Map<Block, String> nossos = new HashMap<>();
        for (BlockFace f : new BlockFace[]{BlockFace.UP, BlockFace.DOWN, BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST}) {
            Block v = centro.getRelative(f); String id = registrado(v);
            if (id != null) nossos.put(v, id);
        }
        if (nossos.isEmpty()) return;
        Bukkit.getScheduler().runTask(p, () -> nossos.forEach((b, id) -> {
            if (b.getType() == Material.NOTE_BLOCK && !id.equals(id(b))) b.setBlockData(dados(id), false);
        }));
    }
}
