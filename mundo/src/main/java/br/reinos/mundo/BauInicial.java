package br.reinos.mundo;

import java.util.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.type.Chest;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/**
 * Baú de boas-vindas no spawn: cada jogador abre o SEU baú, com um kit inicial modesto que recebe uma única vez.
 * O conteúdo é guardado no próprio jogador; ninguém mais vê nem mexe. Só dá para tirar itens, não guardar.
 */
public final class BauInicial implements Listener {
    private final MundoPlugin p;
    private final NamespacedKey kLocal, kConteudo, kRecebeu, kPlaca;

    public BauInicial(MundoPlugin p) {
        this.p = p;
        kLocal = new NamespacedKey(p, "bau_inicial");
        kConteudo = new NamespacedKey(p, "bau_inicial_itens");
        kRecebeu = new NamespacedKey(p, "bau_inicial_recebido");
        kPlaca = new NamespacedKey(p, "bau_inicial_placa");
    }

    static final class Dono implements InventoryHolder {
        final UUID id; Inventory inv;
        Dono(UUID id) { this.id = id; }
        @Override public Inventory getInventory() { return inv; }
    }

    boolean ativo() { return p.getConfig().getBoolean("spawn.bau-inicial.ativo", true); }

    // ------------------------------------------------------------ o baú na praça
    /** Coloca o baú ao lado de onde os jogadores aparecem (chamado pela construção do spawn). */
    void colocar(World w, int cx, int cy, int cz) {
        int x = cx - 2, z = cz + 11;
        Block b = w.getBlockAt(x, cy, z);
        Chest d = (Chest) Material.CHEST.createBlockData();
        d.setFacing(BlockFace.EAST);
        b.setBlockData(d, false);
        w.getBlockAt(x, cy - 1, z).setType(Material.POLISHED_ANDESITE, false);
        w.getPersistentDataContainer().set(kLocal, PersistentDataType.STRING, x + "," + cy + "," + z);
        placa(w);
    }

    Location local(World w) {
        if (w == null) return null;
        String s = w.getPersistentDataContainer().get(kLocal, PersistentDataType.STRING);
        if (s == null) return null;
        String[] a = s.split(",");
        return new Location(w, Integer.parseInt(a[0]), Integer.parseInt(a[1]), Integer.parseInt(a[2]));
    }

    boolean eBau(Block b) {
        Location l = local(b.getWorld());
        return l != null && l.getBlockX() == b.getX() && l.getBlockY() == b.getY() && l.getBlockZ() == b.getZ();
    }

    void placa(World w) {
        Location l = local(w);
        if (l == null) return;
        Location c = l.clone().add(0.5, 1.35, 0.5);
        for (Entity e : w.getNearbyEntities(c, 1.5, 1.5, 1.5))
            if (e.getPersistentDataContainer().has(kPlaca, PersistentDataType.BYTE)) e.remove();
        w.spawn(c, TextDisplay.class, t -> {
            t.text(Component.text("Baú de boas-vindas", NamedTextColor.GOLD, TextDecoration.BOLD).append(Component.newline())
                    .append(Component.text("cada um abre o seu", NamedTextColor.YELLOW).decoration(TextDecoration.BOLD, false)));
            t.setBillboard(Display.Billboard.CENTER);
            t.setShadowed(true);
            t.setPersistent(true);
            t.setBackgroundColor(Color.fromARGB(110, 0, 0, 0));
            t.getPersistentDataContainer().set(kPlaca, PersistentDataType.BYTE, (byte) 1);
        });
    }

    // ------------------------------------------------------------ kit
    List<ItemStack> kit() {
        List<ItemStack> l = new ArrayList<>();
        if (p.getConfig().getBoolean("spawn.bau-inicial.livro", true) && p.livro != null) l.add(p.livro.criar());
        for (String linha : p.getConfig().getStringList("spawn.bau-inicial.itens")) {
            String[] a = linha.trim().split("\\s+");
            Material m = Material.matchMaterial(a[0]);
            if (m == null || !m.isItem()) { p.getLogger().warning("Baú inicial: item desconhecido '" + a[0] + "'"); continue; }
            int q = a.length > 1 ? Math.max(1, Integer.parseInt(a[1])) : 1;
            while (q > 0) { int n = Math.min(q, m.getMaxStackSize()); l.add(new ItemStack(m, n)); q -= n; }
        }
        return l;
    }

    boolean recebeu(Player pl) { return pl.getPersistentDataContainer().has(kRecebeu, PersistentDataType.BYTE); }

    /** Itens que ainda estão no baú desse jogador (o kit, na primeira vez). */
    private ItemStack[] conteudo(Player pl) {
        if (!recebeu(pl)) return kit().toArray(new ItemStack[0]);
        byte[] b = pl.getPersistentDataContainer().get(kConteudo, PersistentDataType.BYTE_ARRAY);
        if (b == null || b.length == 0) return new ItemStack[0];
        try { return ItemStack.deserializeItemsFromBytes(b); } catch (RuntimeException e) { return new ItemStack[0]; }
    }

    private void guardar(Player pl, Inventory inv) {
        List<ItemStack> l = new ArrayList<>();
        for (ItemStack it : inv.getContents()) if (it != null && !it.getType().isAir()) l.add(it);
        pl.getPersistentDataContainer().set(kRecebeu, PersistentDataType.BYTE, (byte) 1);
        if (l.isEmpty()) pl.getPersistentDataContainer().remove(kConteudo);
        else pl.getPersistentDataContainer().set(kConteudo, PersistentDataType.BYTE_ARRAY, ItemStack.serializeItemsAsBytes(l));
    }

    void abrir(Player pl) {
        Dono d = new Dono(pl.getUniqueId());
        Inventory inv = Bukkit.createInventory(d, 27, Component.text("Seu baú de boas-vindas"));
        d.inv = inv;
        for (ItemStack it : conteudo(pl)) if (it != null) inv.addItem(it);
        guardar(pl, inv); // marca como recebido já ao abrir: não dá para pegar o kit duas vezes
        pl.openInventory(inv);
        pl.playSound(pl.getLocation(), Sound.BLOCK_CHEST_OPEN, 0.6f, 1f);
        if (inv.isEmpty()) pl.sendActionBar(Component.text("Seu baú já está vazio. Boa jornada!", NamedTextColor.GRAY));
    }

    // ------------------------------------------------------------ eventos
    @EventHandler(priority = EventPriority.LOWEST)
    public void clicar(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getClickedBlock() == null || !eBau(e.getClickedBlock())) return;
        e.setCancelled(true);
        if (e.getHand() != org.bukkit.inventory.EquipmentSlot.HAND) return;
        if (!ativo()) { e.getPlayer().sendActionBar(Component.text("O baú de boas-vindas está desligado.", NamedTextColor.GRAY)); return; }
        abrir(e.getPlayer());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void clique(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Dono)) return;
        Inventory topo = e.getView().getTopInventory();
        boolean noTopo = e.getClickedInventory() == topo;
        InventoryAction a = e.getAction();
        boolean poe = switch (a) {
            case PLACE_ALL, PLACE_ONE, PLACE_SOME, SWAP_WITH_CURSOR, PLACE_ALL_INTO_BUNDLE, PLACE_SOME_INTO_BUNDLE -> noTopo;
            case HOTBAR_SWAP -> noTopo && e.getHotbarButton() >= 0 && e.getWhoClicked().getInventory().getItem(e.getHotbarButton()) != null;
            case MOVE_TO_OTHER_INVENTORY -> !noTopo;
            case COLLECT_TO_CURSOR -> false;
            default -> false;
        };
        if (poe) {
            e.setCancelled(true);
            if (e.getWhoClicked() instanceof Player pl) pl.sendActionBar(Component.text("Esse baú só entrega itens; não guarda.", NamedTextColor.YELLOW));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void arrastar(InventoryDragEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof Dono)) return;
        int tam = e.getView().getTopInventory().getSize();
        if (e.getRawSlots().stream().anyMatch(s -> s < tam)) e.setCancelled(true);
    }

    @EventHandler
    public void fechar(InventoryCloseEvent e) {
        if (e.getInventory().getHolder() instanceof Dono d && e.getPlayer() instanceof Player pl && pl.getUniqueId().equals(d.id)) {
            guardar(pl, e.getInventory());
            pl.playSound(pl.getLocation(), Sound.BLOCK_CHEST_CLOSE, 0.6f, 1f);
        }
    }

    @EventHandler
    public void entrar(PlayerJoinEvent e) { avisar(e.getPlayer(), 60); }

    @EventHandler
    public void mudouMundo(PlayerChangedWorldEvent e) { avisar(e.getPlayer(), 40); }

    private void avisar(Player pl, int atraso) {
        if (!ativo() || recebeu(pl) || !p.spawn.construido()) return;
        Bukkit.getScheduler().runTaskLater(p, () -> {
            if (!pl.isOnline() || recebeu(pl) || !pl.getWorld().equals(p.spawn.mundo())) return;
            pl.sendMessage(Component.text("Tem um baú de boas-vindas esperando por você no spawn, perto do chafariz. Só você pode abrir o seu.", NamedTextColor.GOLD));
        }, atraso);
    }
}
