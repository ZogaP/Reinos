package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import java.time.Duration;
import java.util.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitTask;

/**
 * Utilidades de jogabilidade:
 * - TPA (/tpa, /tpaccept, /tpdeny)
 * - TreeCapitator seguro (não corta construções de jogadores nem troncos sem
 * folhas)
 * - Ender Chest portátil (/echest, /ec)
 * - Anti-Combat Log em PvP (15s de combate; desconectar mata o jogador e dropa
 * itens)
 */
public final class Utilidades implements Listener, CommandExecutor, TabCompleter {
    private final ReinosPlugin p;
    private final Map<UUID, PedidoTpa> pedidos = new HashMap<>(); // alvo -> pedido
    private final Map<UUID, BukkitTask> teleportando = new HashMap<>();
    private final Map<UUID, Long> combatePvp = new HashMap<>(); // jogador -> expira em ms
    private final Set<UUID> cortando = new HashSet<>();
    private final Set<UUID> minerandoVeio = new HashSet<>();
    private final Map<UUID, Location> selPos1 = new HashMap<>();
    private final Map<UUID, Location> selPos2 = new HashMap<>();
    private final Map<UUID, Long> selTempo = new HashMap<>();
    private final Map<UUID, BukkitTask> escavando = new HashMap<>();

    private record PedidoTpa(UUID origem, long expiraEm) {
    }

    private static final class MenuEscavar implements InventoryHolder {
        Inventory inv;

        @Override
        public Inventory getInventory() {
            return inv;
        }
    }

    public Utilidades(ReinosPlugin p) {
        this.p = p;
        Bukkit.getScheduler().runTaskTimer(p, this::tiqueCombate, 20L, 20L);
        Bukkit.getScheduler().runTaskTimer(p, this::lembrarEchestTodos, 1200L, 1200L);
    }

    // ------------------------------------------------------------------
    // /echest exclusivo para OP (com modo só-retirada para quem ainda tem itens)

    public static boolean echestTemItens(Player pl) {
        if (pl == null) return false;
        for (ItemStack it : pl.getEnderChest().getContents()) {
            if (it != null && !it.getType().isAir()) return true;
        }
        return false;
    }

    public static boolean ehOpEchest(Player pl) {
        return pl != null && (pl.isOp() || pl.hasPermission("reinos.admin"));
    }

    private void avisarRetirarEchest(Player pl) {
        pl.showTitle(Title.title(
                Component.text("⚠ RETIRE SEUS ITENS DO /ECHEST", NamedTextColor.RED),
                Component.text("Use /echest para esvaziar! Depois ele será só para OP.", NamedTextColor.YELLOW),
                Title.Times.times(Duration.ofMillis(400), Duration.ofSeconds(5), Duration.ofMillis(700))));
        pl.sendMessage(Component.text("⚠ Você ainda tem itens guardados no /echest! Use /echest para retirar tudo — assim que esvaziar, o acesso será encerrado (exclusivo OP).", NamedTextColor.GOLD));
        pl.playSound(pl.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.8f, 0.9f);
    }

    private void lembrarEchestTodos() {
        for (Player pl : Bukkit.getOnlinePlayers()) {
            if (!ehOpEchest(pl) && echestTemItens(pl)) {
                avisarRetirarEchest(pl);
            }
        }
    }

    @EventHandler
    public void entrouVerificarEchest(PlayerJoinEvent e) {
        Player pl = e.getPlayer();
        Bukkit.getScheduler().runTaskLater(p, () -> {
            if (pl.isOnline() && !ehOpEchest(pl) && echestTemItens(pl)) {
                avisarRetirarEchest(pl);
            }
        }, 40L);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void abrirEnderChestFisico(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getClickedBlock() == null) return;
        if (e.getClickedBlock().getType() != Material.ENDER_CHEST) return;
        Player pl = e.getPlayer();
        if (ehOpEchest(pl)) return;
        if (!echestTemItens(pl)) {
            e.setCancelled(true);
            pl.sendMessage(Component.text("🔒 O Baú do Fim (/echest) agora é exclusivo para administradores (OP).", NamedTextColor.RED));
        } else {
            pl.sendMessage(Component.text("⚠ Modo de retirada: tire todos os seus itens do Baú do Fim! Depois o acesso será encerrado.", NamedTextColor.GOLD));
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void cliqueEnderChestSoRetirada(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player pl)) return;
        if (e.getView().getTopInventory().getType() != InventoryType.ENDER_CHEST) return;
        if (ehOpEchest(pl)) return;

        int topSize = e.getView().getTopInventory().getSize();
        int raw = e.getRawSlot();
        boolean clicouTopo = raw >= 0 && raw < topSize;

        // Bloqueia colocar itens dentro do Ender Chest (shift-click de baixo para cima, colocar com cursor, trocar com hotbar/offhand)
        if (!clicouTopo && e.isShiftClick()) {
            e.setCancelled(true);
            pl.sendActionBar(Component.text("🔒 Apenas retirada permitida! Retire seus itens do /echest.", NamedTextColor.RED));
            return;
        }
        if (clicouTopo) {
            ItemStack cursor = e.getCursor();
            boolean cursorTem = cursor != null && !cursor.getType().isAir();
            if (cursorTem) {
                e.setCancelled(true);
                pl.sendActionBar(Component.text("🔒 Apenas retirada permitida! Não dá para guardar itens no /echest.", NamedTextColor.RED));
                return;
            }
            if (e.getClick() == ClickType.NUMBER_KEY) {
                ItemStack hb = pl.getInventory().getItem(e.getHotbarButton());
                if (hb != null && !hb.getType().isAir()) {
                    e.setCancelled(true);
                    pl.sendActionBar(Component.text("🔒 Apenas retirada permitida!", NamedTextColor.RED));
                    return;
                }
            }
            if (e.getClick() == ClickType.SWAP_OFFHAND) {
                ItemStack off = pl.getInventory().getItemInOffHand();
                if (off != null && !off.getType().isAir()) {
                    e.setCancelled(true);
                    pl.sendActionBar(Component.text("🔒 Apenas retirada permitida!", NamedTextColor.RED));
                    return;
                }
            }
            // Se tirou o último item, avisa e fecha no próximo tick!
            Bukkit.getScheduler().runTask(p, () -> {
                if (pl.isOnline() && pl.getOpenInventory().getTopInventory().getType() == InventoryType.ENDER_CHEST && !echestTemItens(pl)) {
                    pl.closeInventory();
                }
            });
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void arrastarEnderChestSoRetirada(InventoryDragEvent e) {
        if (!(e.getWhoClicked() instanceof Player pl)) return;
        if (e.getView().getTopInventory().getType() != InventoryType.ENDER_CHEST) return;
        if (ehOpEchest(pl)) return;
        int topSize = e.getView().getTopInventory().getSize();
        for (int slot : e.getRawSlots()) {
            if (slot < topSize) {
                e.setCancelled(true);
                pl.sendActionBar(Component.text("🔒 Apenas retirada permitida no /echest!", NamedTextColor.RED));
                return;
            }
        }
    }

    @EventHandler
    public void fechouEnderChest(InventoryCloseEvent e) {
        if (!(e.getPlayer() instanceof Player pl)) return;
        if (e.getInventory().getType() != InventoryType.ENDER_CHEST) return;
        if (ehOpEchest(pl)) return;
        if (!echestTemItens(pl)) {
            pl.showTitle(Title.title(
                    Component.text("✔ /echest esvaziado!", NamedTextColor.GREEN),
                    Component.text("Todos os itens foram retirados. Acesso encerrado.", NamedTextColor.GRAY),
                    Title.Times.times(Duration.ofMillis(250), Duration.ofSeconds(3), Duration.ofMillis(500))));
            pl.sendMessage(Component.text("✔ Você retirou todos os seus itens do /echest! A partir de agora o /echest é exclusivo para OP.", NamedTextColor.GREEN));
        } else {
            pl.sendMessage(Component.text("⚠ Ainda restam itens no seu /echest! Retire tudo com /echest.", NamedTextColor.YELLOW));
        }
    }

    // ------------------------------------------------------------------
    // Anti-Combat Log PvP

    private long duracaoCombateMs() {
        return Math.max(5, p.getConfig().getInt("utilidades.combate-segundos", 15)) * 1000L;
    }

    public boolean emCombatePvp(Player pl) {
        return combatePvp.getOrDefault(pl.getUniqueId(), 0L) > System.currentTimeMillis();
    }

    private void marcarPvp(Player pl) {
        if (pl.getGameMode() == GameMode.CREATIVE || pl.getGameMode() == GameMode.SPECTATOR)
            return;
        boolean jaEstava = emCombatePvp(pl);
        combatePvp.put(pl.getUniqueId(), System.currentTimeMillis() + duracaoCombateMs());
        cancelarTeleporte(pl, "Teleporte cancelado: você entrou em combate!");
        if (!jaEstava) {
            pl.sendMessage(Component.text("⚔ Você entrou em combate PvP! Não desconecte por "
                    + (duracaoCombateMs() / 1000L) + "s ou perderá seus itens.", NamedTextColor.RED));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void danoPvp(EntityDamageByEntityEvent e) {
        if (!p.getConfig().getBoolean("utilidades.anti-combat-log", true))
            return;
        if (!(e.getEntity() instanceof Player vitima) || e.getFinalDamage() <= 0)
            return;
        Player atacante = null;
        if (e.getDamager() instanceof Player pl)
            atacante = pl;
        else if (e.getDamager() instanceof Projectile pr && pr.getShooter() instanceof Player pl)
            atacante = pl;
        if (atacante == null || atacante.equals(vitima))
            return;
        if (p.duelos != null && p.duelos.duelando(atacante, vitima))
            return;
        marcarPvp(vitima);
        marcarPvp(atacante);
    }

    @EventHandler
    public void mortePvp(PlayerDeathEvent e) {
        combatePvp.remove(e.getEntity().getUniqueId());
        cancelarTeleporte(e.getEntity(), null);
    }

    @EventHandler
    public void sairEmCombate(PlayerQuitEvent e) {
        Player pl = e.getPlayer();
        cancelarTeleporte(pl, null);
        cancelarEscavacao(pl, null);
        if (!p.getConfig().getBoolean("utilidades.anti-combat-log", true))
            return;
        if (!emCombatePvp(pl) || pl.isDead())
            return;
        combatePvp.remove(pl.getUniqueId());
        pl.setHealth(0.0);
        Bukkit.broadcast(Component.text("☠ " + pl.getName() + " desconectou em combate e foi eliminado!",
                NamedTextColor.DARK_RED));
    }

    private void tiqueCombate() {
        long agora = System.currentTimeMillis();
        var it = combatePvp.entrySet().iterator();
        while (it.hasNext()) {
            var en = it.next();
            Player pl = Bukkit.getPlayer(en.getKey());
            if (pl == null || !pl.isOnline()) {
                it.remove();
                continue;
            }
            long falta = en.getValue() - agora;
            if (falta <= 0) {
                it.remove();
                pl.sendActionBar(Component.text("✔ Você saiu de combate.", NamedTextColor.GREEN));
            } else {
                pl.sendActionBar(Component.text("⚔ Em combate: " + ((falta + 999) / 1000) + "s — não desconecte!",
                        NamedTextColor.RED));
            }
        }
    }

    // ------------------------------------------------------------------
    // TreeCapitator seguro

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void quebrarArvore(BlockBreakEvent e) {
        if (!p.getConfig().getBoolean("utilidades.treecapitator", true))
            return;
        Player pl = e.getPlayer();
        if (pl.isSneaking() || pl.getGameMode() == GameMode.CREATIVE || cortando.contains(pl.getUniqueId()))
            return;
        Block origem = e.getBlock();
        Material tipo = origem.getType();
        if (!Tag.LOGS.isTagged(tipo))
            return;
        ItemStack mao = pl.getInventory().getItemInMainHand();
        if (mao == null || !mao.getType().name().endsWith("_AXE"))
            return;
        // Nunca derruba construções de jogadores
        if (p.trabalho != null && p.trabalho.colocadoPorJogador(origem))
            return;

        int limite = Math.max(8, Math.min(128, p.getConfig().getInt("utilidades.treecapitator-limite", 64)));
        List<Block> troncos = new ArrayList<>();
        Set<Block> vistos = new HashSet<>();
        ArrayDeque<Block> fila = new ArrayDeque<>();
        fila.add(origem);
        vistos.add(origem);
        boolean temFolhasNaturais = false;

        while (!fila.isEmpty() && troncos.size() < limite) {
            Block b = fila.poll();
            if (!b.equals(origem))
                troncos.add(b);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = 0; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0)
                            continue;
                        Block viz = b.getRelative(dx, dy, dz);
                        if (Math.abs(viz.getX() - origem.getX()) > 5 || Math.abs(viz.getZ() - origem.getZ()) > 5
                                || viz.getY() - origem.getY() > 28)
                            continue;
                        if (Tag.LEAVES.isTagged(viz.getType())) {
                            if (viz.getBlockData() instanceof org.bukkit.block.data.type.Leaves lf
                                    && !lf.isPersistent()) {
                                temFolhasNaturais = true;
                            }
                            continue;
                        }
                        if (tipo == Material.WARPED_STEM && viz.getType() == Material.WARPED_WART_BLOCK) {
                            temFolhasNaturais = true;
                            continue;
                        }
                        if (viz.getType() != tipo || !vistos.add(viz))
                            continue;
                        if (p.trabalho != null && p.trabalho.colocadoPorJogador(viz))
                            continue;
                        if (p.bloqueadoNoSpawn(pl, viz.getLocation()))
                            continue;
                        Dados.Reino dono = p.reinos.reinoEm(viz.getWorld().getName(), viz.getX(), viz.getZ());
                        if (dono != null && !p.reinos.temAcesso(pl.getUniqueId(), dono)
                                && !pl.hasPermission("reinos.admin.territorio"))
                            continue;
                        fila.add(viz);
                    }
                }
            }
        }
        // Só ativa se houver folhas naturais (evita derrubar pilares ou paredes de
        // casas feitas de tronco)
        if (!temFolhasNaturais || troncos.isEmpty())
            return;

        cortando.add(pl.getUniqueId());
        try {
            int quebrados = 0;
            for (Block b : troncos) {
                if (b.getType() != tipo)
                    continue;
                b.breakNaturally(mao);
                quebrados++;
            }
            if (quebrados > 0) {
                ItemMeta meta = mao.getItemMeta();
                if (meta != null && !meta.isUnbreakable() && meta instanceof Damageable dmg) {
                    int maxDur = mao.getType().getMaxDurability();
                    int novoDano = dmg.getDamage() + quebrados;
                    if (novoDano >= maxDur) {
                        pl.getInventory().setItemInMainHand(null);
                        pl.playSound(pl.getLocation(), Sound.ENTITY_ITEM_BREAK, 1f, 1f);
                    } else {
                        dmg.setDamage(novoDano);
                        mao.setItemMeta(meta);
                    }
                }
            }
        } finally {
            cortando.remove(pl.getUniqueId());
        }
    }

    // ------------------------------------------------------------------ Vein Miner
    // seguro

    private static boolean ehMinerio(Material m) {
        String n = m.name();
        return n.endsWith("_ORE") || n.equals("ANCIENT_DEBRIS");
    }

    private static boolean mesmoMinerio(Material a, Material b) {
        if (a == b)
            return true;
        return a.name().replace("DEEPSLATE_", "").equals(b.name().replace("DEEPSLATE_", ""));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void minerarVeio(BlockBreakEvent e) {
        if (!p.getConfig().getBoolean("utilidades.veinminer", true))
            return;
        Player pl = e.getPlayer();
        if (pl.isSneaking() || pl.getGameMode() == GameMode.CREATIVE || minerandoVeio.contains(pl.getUniqueId()))
            return;
        Block origem = e.getBlock();
        Material tipo = origem.getType();
        if (!ehMinerio(tipo))
            return;
        ItemStack mao = pl.getInventory().getItemInMainHand();
        if (mao == null || !mao.getType().name().endsWith("_PICKAXE"))
            return;
        if (p.trabalho != null && p.trabalho.colocadoPorJogador(origem))
            return;
        if (origem.getDrops(mao).isEmpty())
            return; // picareta não consegue minerar esse minério

        int limite = Math.max(4, Math.min(64, p.getConfig().getInt("utilidades.veinminer-limite", 32)));
        List<Block> veio = new ArrayList<>();
        Set<Block> vistos = new HashSet<>();
        ArrayDeque<Block> fila = new ArrayDeque<>();
        fila.add(origem);
        vistos.add(origem);

        while (!fila.isEmpty() && veio.size() < limite) {
            Block b = fila.poll();
            if (!b.equals(origem))
                veio.add(b);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0)
                            continue;
                        Block viz = b.getRelative(dx, dy, dz);
                        if (!ehMinerio(viz.getType()) || !mesmoMinerio(tipo, viz.getType()) || !vistos.add(viz))
                            continue;
                        if (p.trabalho != null && p.trabalho.colocadoPorJogador(viz))
                            continue;
                        if (p.bloqueadoNoSpawn(pl, viz.getLocation()))
                            continue;
                        Dados.Reino dono = p.reinos.reinoEm(viz.getWorld().getName(), viz.getX(), viz.getZ());
                        if (dono != null && !p.reinos.temAcesso(pl.getUniqueId(), dono)
                                && !pl.hasPermission("reinos.admin.territorio"))
                            continue;
                        fila.add(viz);
                    }
                }
            }
        }
        if (veio.isEmpty())
            return;

        minerandoVeio.add(pl.getUniqueId());
        try {
            int xpUnit = e.getExpToDrop();
            int quebrados = 0;
            ItemMeta meta = mao.getItemMeta();
            boolean inquebravel = meta != null && meta.isUnbreakable();
            int maxDur = mao.getType().getMaxDurability();
            int danoAtual = (meta instanceof Damageable dmg) ? dmg.getDamage() : 0;

            for (Block b : veio) {
                if (!ehMinerio(b.getType()))
                    continue;
                if (!inquebravel && maxDur > 0 && danoAtual + quebrados + 1 >= maxDur)
                    break;
                b.breakNaturally(mao);
                quebrados++;
            }
            if (quebrados > 0) {
                if (xpUnit > 0) {
                    int xpExtra = xpUnit * quebrados;
                    origem.getWorld().spawn(origem.getLocation().add(0.5, 0.5, 0.5),
                            org.bukkit.entity.ExperienceOrb.class, orb -> orb.setExperience(xpExtra));
                }
                if (!inquebravel && meta instanceof Damageable dmg) {
                    int novoDano = danoAtual + quebrados;
                    if (novoDano >= maxDur) {
                        pl.getInventory().setItemInMainHand(null);
                        pl.playSound(pl.getLocation(), Sound.ENTITY_ITEM_BREAK, 1f, 1f);
                    } else {
                        dmg.setDamage(novoDano);
                        mao.setItemMeta(meta);
                    }
                }
            }
        } finally {
            minerandoVeio.remove(pl.getUniqueId());
        }
    }

    // ------------------------------------------------------------------ Comandos:
    // /tpa, /tpaccept, /tpdeny, /echest

    private void cancelarTeleporte(Player pl, String aviso) {
        BukkitTask t = teleportando.remove(pl.getUniqueId());
        if (t != null) {
            t.cancel();
            if (aviso != null)
                pl.sendMessage(Component.text(aviso, NamedTextColor.RED));
        }
    }

    private void cancelarEscavacao(Player pl, String aviso) {
        BukkitTask t = escavando.remove(pl.getUniqueId());
        if (t != null) {
            t.cancel();
            if (aviso != null)
                pl.sendMessage(Component.text(aviso, NamedTextColor.YELLOW));
        }
    }

    private static boolean ferramentaCompativel(Material ferr, Material bloco) {
        if (bloco.isAir() || bloco == Material.WATER || bloco == Material.LAVA || bloco == Material.BEDROCK
                || bloco == Material.END_PORTAL_FRAME || bloco == Material.BARRIER || bloco == Material.COMMAND_BLOCK)
            return false;
        String fn = ferr.name();
        if (fn.endsWith("_SHOVEL"))
            return Tag.MINEABLE_SHOVEL.isTagged(bloco);
        if (fn.endsWith("_PICKAXE"))
            return Tag.MINEABLE_PICKAXE.isTagged(bloco);
        if (fn.endsWith("_AXE"))
            return Tag.MINEABLE_AXE.isTagged(bloco);
        if (fn.endsWith("_HOE"))
            return Tag.MINEABLE_HOE.isTagged(bloco);
        return false;
    }

    private void comandoEscavar(Player pl, String[] a) {
        if (!p.getConfig().getBoolean("utilidades.escavar", true)) {
            pl.sendMessage(Component.text("/escavar está desativado neste servidor.", NamedTextColor.GRAY));
            return;
        }
        if (emCombatePvp(pl) || (p.aventura != null && p.aventura.emCombate(pl))) {
            pl.sendMessage(Component.text("Você não pode escavar em área durante combate!", NamedTextColor.RED));
            return;
        }
        if (a.length == 0) {
            pl.sendMessage(Component.text("— Escavação e Terraplanagem (Survival) —", NamedTextColor.GOLD));
            pl.sendMessage(Component.text("/escavar pos1 | /escavar pos2 — marca os 2 cantos onde você está",
                    NamedTextColor.YELLOW));
            pl.sendMessage(Component.text("/escavar raio <1..10> — seleciona uma área ao seu redor (altura até +6)",
                    NamedTextColor.YELLOW));
            pl.sendMessage(
                    Component.text("/escavar minerar — escava a área usando a ferramenta na mão (gasta durabilidade)",
                            NamedTextColor.GREEN));
            pl.sendMessage(Component.text("/escavar planar — remove tudo acima dos seus pés na área selecionada",
                    NamedTextColor.GREEN));
            pl.sendMessage(
                    Component.text("/escavar cancelar — limpa seleção ou para a escavação", NamedTextColor.GRAY));
            return;
        }
        String sub = a[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "pos1" -> {
                Location l = pl.getLocation().getBlock().getLocation();
                selPos1.put(pl.getUniqueId(), l);
                pl.sendMessage(Component.text(
                        "✔ Canto 1 marcado em " + l.getBlockX() + ", " + l.getBlockY() + ", " + l.getBlockZ() + ".",
                        NamedTextColor.GREEN));
                mostrarResumoSelecao(pl);
            }
            case "pos2" -> {
                Location l = pl.getLocation().getBlock().getLocation();
                selPos2.put(pl.getUniqueId(), l);
                pl.sendMessage(Component.text(
                        "✔ Canto 2 marcado em " + l.getBlockX() + ", " + l.getBlockY() + ", " + l.getBlockZ() + ".",
                        NamedTextColor.GREEN));
                mostrarResumoSelecao(pl);
            }
            case "raio" -> {
                int r = 4;
                if (a.length >= 2) {
                    try {
                        r = Integer.parseInt(a[1]);
                    } catch (NumberFormatException ignored) {
                    }
                }
                r = Math.max(1, Math.min(10, r));
                Location base = pl.getLocation().getBlock().getLocation();
                Location p1 = base.clone().add(-r, 0, -r);
                Location p2 = base.clone().add(r, 6, r);
                selPos1.put(pl.getUniqueId(), p1);
                selPos2.put(pl.getUniqueId(), p2);
                pl.sendMessage(Component.text("✔ Área de raio " + r
                        + " marcada ao seu redor (do seu Y até +6 de altura). Use /escavar planar ou /escavar minerar com pá/picareta na mão!",
                        NamedTextColor.GREEN));
            }
            case "cancelar" -> {
                cancelarEscavacao(pl, "Escavação interrompida.");
                selPos1.remove(pl.getUniqueId());
                selPos2.remove(pl.getUniqueId());
                pl.sendMessage(Component.text("Seleção limpa.", NamedTextColor.GRAY));
            }
            case "minerar", "limpar", "planar" -> iniciarEscavacao(pl, sub.equals("planar"));
            default ->
                pl.sendMessage(Component.text("Use /escavar pos1 | pos2 | raio <1..10> | minerar | planar | cancelar",
                        NamedTextColor.YELLOW));
        }
    }

    // ------------------------------------------------------------------ Seleção
    // visual direta com Pá, Picareta ou Graveto (zero comandos!)

    private static boolean blocoInterativo(Block b) {
        if (b.getState() instanceof org.bukkit.block.Container)
            return true;
        Material m = b.getType();
        String n = m.name();
        return n.endsWith("_DOOR") || n.endsWith("_TRAPDOOR") || n.endsWith("_FENCE_GATE") || n.endsWith("_BUTTON")
                || n.endsWith("_BED") || n.endsWith("_SIGN") || n.endsWith("_ANVIL")
                || m == Material.LEVER || m == Material.CRAFTING_TABLE || m == Material.ENCHANTING_TABLE
                || m == Material.ENDER_CHEST || m == Material.SMITHING_TABLE || m == Material.GRINDSTONE
                || m == Material.STONECUTTER || m == Material.LOOM || m == Material.CARTOGRAPHY_TABLE
                || m == Material.LECTERN || m == Material.BELL || m == Material.NOTE_BLOCK || m == Material.JUKEBOX;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void marcarComGraveto(PlayerInteractEvent e) {
        if (!p.getConfig().getBoolean("utilidades.escavar", true))
            return;
        if (e.getHand() != EquipmentSlot.HAND)
            return;
        Player pl = e.getPlayer();
        if (pl.isSneaking() || (p.salao != null && p.salao.dentro(pl)))
            return;
        ItemStack mao = pl.getInventory().getItemInMainHand();
        if (mao == null || mao.getType().isAir())
            return;
        String tn = mao.getType().name();
        boolean ehPaOuPic = tn.endsWith("_SHOVEL") || tn.endsWith("_PICKAXE");
        boolean ehGraveto = mao.getType() == Material.STICK && (p.armas == null || !p.armas.ehArma(mao));
        if (!ehPaOuPic && !ehGraveto)
            return;

        Action ac = e.getAction();
        // Seleção direta com Pá ou Picareta: 1º clique direito = Canto 1, 2º clique
        // direito = Canto 2 + abre menu!
        if (ehPaOuPic) {
            if (ac == Action.RIGHT_CLICK_BLOCK && e.getClickedBlock() != null) {
                if (blocoInterativo(e.getClickedBlock()))
                    return;
                e.setCancelled(true);
                Location l = e.getClickedBlock().getLocation();
                long agora = System.currentTimeMillis();
                Location p1 = selPos1.get(pl.getUniqueId());
                long ult = selTempo.getOrDefault(pl.getUniqueId(), 0L);
                if (p1 == null || !p1.getWorld().equals(l.getWorld()) || (agora - ult) > 60_000L
                        || selPos2.containsKey(pl.getUniqueId())) {
                    selPos1.put(pl.getUniqueId(), l);
                    selPos2.remove(pl.getUniqueId());
                    selTempo.put(pl.getUniqueId(), agora);
                    l.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, l.clone().add(0.5, 1.1, 0.5), 10, 0.3, 0.3, 0.3,
                            0);
                    pl.playSound(l, Sound.UI_BUTTON_CLICK, 0.7f, 1.3f);
                    pl.sendActionBar(
                            Component.text("✔ Canto 1 marcado! Dê Clique Direito no Canto 2 para escavar/planar",
                                    NamedTextColor.GREEN));
                } else {
                    selPos2.put(pl.getUniqueId(), l);
                    selTempo.put(pl.getUniqueId(), agora);
                    l.getWorld().spawnParticle(Particle.END_ROD, l.clone().add(0.5, 1.1, 0.5), 10, 0.3, 0.3, 0.3, 0);
                    pl.playSound(l, Sound.UI_BUTTON_CLICK, 0.7f, 1.5f);
                    abrirMenuEscavar(pl);
                }
            }
            return;
        }

        // Graveto continua funcionando também (Esquerdo = Canto 1, Direito = Canto 2,
        // Direito no ar = Menu)
        if (ac == Action.LEFT_CLICK_BLOCK && e.getClickedBlock() != null) {
            e.setCancelled(true);
            Location l = e.getClickedBlock().getLocation();
            selPos1.put(pl.getUniqueId(), l);
            selTempo.put(pl.getUniqueId(), System.currentTimeMillis());
            l.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, l.clone().add(0.5, 1.1, 0.5), 10, 0.3, 0.3, 0.3, 0);
            pl.playSound(l, Sound.UI_BUTTON_CLICK, 0.7f, 1.3f);
            pl.sendActionBar(Component.text("✔ Canto 1 marcado (" + l.getBlockX() + ", " + l.getBlockY() + ", "
                    + l.getBlockZ() + ") — Clique Direito no Canto 2", NamedTextColor.GREEN));
            mostrarResumoSelecao(pl);
        } else if (ac == Action.RIGHT_CLICK_BLOCK && e.getClickedBlock() != null) {
            e.setCancelled(true);
            Location l = e.getClickedBlock().getLocation();
            selPos2.put(pl.getUniqueId(), l);
            selTempo.put(pl.getUniqueId(), System.currentTimeMillis());
            l.getWorld().spawnParticle(Particle.END_ROD, l.clone().add(0.5, 1.1, 0.5), 10, 0.3, 0.3, 0.3, 0);
            pl.playSound(l, Sound.UI_BUTTON_CLICK, 0.7f, 1.5f);
            pl.sendActionBar(Component.text("✔ Canto 2 marcado! Clique Direito no AR com o graveto para abrir o menu",
                    NamedTextColor.AQUA));
            mostrarResumoSelecao(pl);
        } else if (ac == Action.RIGHT_CLICK_AIR) {
            if (selPos1.containsKey(pl.getUniqueId()) && selPos2.containsKey(pl.getUniqueId())) {
                e.setCancelled(true);
                abrirMenuEscavar(pl);
            }
        }
    }

    private int acharSlotFerramenta(Player pl, boolean preferirPa) {
        ItemStack mao = pl.getInventory().getItemInMainHand();
        if (mao != null && ehFerramentaEscavar(mao.getType()))
            return pl.getInventory().getHeldItemSlot();
        int fallback = -1;
        for (int i = 0; i < 9; i++) {
            ItemStack it = pl.getInventory().getItem(i);
            if (it == null || !ehFerramentaEscavar(it.getType()))
                continue;
            if (preferirPa && it.getType().name().endsWith("_SHOVEL"))
                return i;
            if (fallback < 0)
                fallback = i;
        }
        return fallback;
    }

    private static boolean ehFerramentaEscavar(Material m) {
        String n = m.name();
        return n.endsWith("_SHOVEL") || n.endsWith("_PICKAXE") || n.endsWith("_AXE") || n.endsWith("_HOE");
    }

    private void abrirMenuEscavar(Player pl) {
        MenuEscavar h = new MenuEscavar();
        h.inv = Bukkit.createInventory(h, 27, Component.text("Escavar / Planar Área"));
        ItemStack vidro = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta vm = vidro.getItemMeta();
        vm.displayName(Component.text(" "));
        vidro.setItemMeta(vm);
        for (int i = 0; i < 27; i++)
            h.inv.setItem(i, vidro);

        int slotPa = acharSlotFerramenta(pl, true);
        int slotPic = -1;
        for (int i = 0; i < 9; i++) {
            ItemStack it = pl.getInventory().getItem(i);
            if (it != null && it.getType().name().endsWith("_PICKAXE")) {
                slotPic = i;
                break;
            }
        }
        String nomeFerr = slotPa >= 0 ? pl.getInventory().getItem(slotPa).getType().name().toLowerCase(Locale.ROOT)
                : "nenhuma na hotbar";
        String nomePic = slotPic >= 0 ? pl.getInventory().getItem(slotPic).getType().name().toLowerCase(Locale.ROOT)
                : "nenhuma picareta na hotbar";

        ItemStack btTerra = new ItemStack(Material.IRON_SHOVEL);
        ItemMeta m1 = btTerra.getItemMeta();
        m1.displayName(Component.text("✔ Escavar tudo (usa ferramenta da hotbar)", NamedTextColor.GREEN));
        m1.lore(List.of(
                Component.text("Ferramenta encontrada: " + nomeFerr, NamedTextColor.GRAY),
                Component.text("Gasta durabilidade real por bloco quebrado!", NamedTextColor.YELLOW)));
        btTerra.setItemMeta(m1);
        h.inv.setItem(10, btTerra);

        ItemStack btPlanar = new ItemStack(Material.GRASS_BLOCK);
        ItemMeta m2 = btPlanar.getItemMeta();
        m2.displayName(Component.text("✔ Planar terreno (acima dos seus pés)", NamedTextColor.GOLD));
        m2.lore(List.of(
                Component.text("Remove só o que está acima do seu Y", NamedTextColor.GRAY),
                Component.text("Usa sua pá/ferramenta (" + nomeFerr + ") e gasta durabilidade!",
                        NamedTextColor.YELLOW)));
        btPlanar.setItemMeta(m2);
        h.inv.setItem(12, btPlanar);

        ItemStack btPedra = new ItemStack(Material.IRON_PICKAXE);
        ItemMeta m3 = btPedra.getItemMeta();
        m3.displayName(Component.text("⛏ Minerar pedras/minérios na área", NamedTextColor.AQUA));
        m3.lore(List.of(
                Component.text("Picareta encontrada: " + nomePic, NamedTextColor.GRAY),
                Component.text("Quebra pedra/ardósia/minérios gastando a picareta!", NamedTextColor.YELLOW)));
        btPedra.setItemMeta(m3);
        h.inv.setItem(14, btPedra);

        ItemStack btCancelar = new ItemStack(Material.RED_CONCRETE);
        ItemMeta m4 = btCancelar.getItemMeta();
        m4.displayName(Component.text("✖ Limpar seleção / Parar", NamedTextColor.RED));
        m4.lore(List.of(Component.text("Cancela a área marcada", NamedTextColor.GRAY)));
        btCancelar.setItemMeta(m4);
        h.inv.setItem(16, btCancelar);

        pl.openInventory(h.inv);
    }

    @EventHandler
    public void cliqueMenuEscavar(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder() instanceof MenuEscavar))
            return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player pl) || e.getClickedInventory() != e.getInventory())
            return;
        int slot = e.getRawSlot();
        if (slot == 16) {
            cancelarEscavacao(pl, "Escavação interrompida.");
            selPos1.remove(pl.getUniqueId());
            selPos2.remove(pl.getUniqueId());
            pl.sendMessage(Component.text("Seleção limpa.", NamedTextColor.GRAY));
            pl.closeInventory();
            return;
        }
        if (slot == 10 || slot == 12 || slot == 14) {
            pl.closeInventory();
            int ferrSlot = -1;
            if (slot == 14) {
                for (int i = 0; i < 9; i++) {
                    ItemStack it = pl.getInventory().getItem(i);
                    if (it != null && it.getType().name().endsWith("_PICKAXE")) {
                        ferrSlot = i;
                        break;
                    }
                }
            } else {
                ferrSlot = acharSlotFerramenta(pl, true);
            }
            if (ferrSlot < 0) {
                pl.sendMessage(Component.text("Coloque uma pá, picareta ou machado na sua barra rápida (hotbar)!",
                        NamedTextColor.RED));
                return;
            }
            pl.getInventory().setHeldItemSlot(ferrSlot);
            iniciarEscavacao(pl, slot == 12);
        }
    }

    private void mostrarResumoSelecao(Player pl) {
        Location p1 = selPos1.get(pl.getUniqueId()), p2 = selPos2.get(pl.getUniqueId());
        if (p1 == null || p2 == null || !p1.getWorld().equals(p2.getWorld()))
            return;
        int dx = Math.abs(p1.getBlockX() - p2.getBlockX()) + 1;
        int dy = Math.abs(p1.getBlockY() - p2.getBlockY()) + 1;
        int dz = Math.abs(p1.getBlockZ() - p2.getBlockZ()) + 1;
        pl.sendMessage(Component.text("Área selecionada: " + dx + "×" + dy + "×" + dz + " (" + (dx * dy * dz)
                + " blocos). Dê Clique Direito no AR com o graveto para abrir o menu!", NamedTextColor.AQUA));
    }

    private void iniciarEscavacao(Player pl, boolean planar) {
        if (escavando.containsKey(pl.getUniqueId())) {
            pl.sendMessage(Component.text("Você já tem uma escavação em andamento (/escavar cancelar para parar).",
                    NamedTextColor.RED));
            return;
        }
        Location p1 = selPos1.get(pl.getUniqueId()), p2 = selPos2.get(pl.getUniqueId());
        if (p1 == null || p2 == null || !p1.getWorld().equals(p2.getWorld())) {
            pl.sendMessage(
                    Component.text("Marque a área primeiro com /escavar pos1 e /escavar pos2 (ou /escavar raio 5).",
                            NamedTextColor.RED));
            return;
        }
        ItemStack mao = pl.getInventory().getItemInMainHand();
        String fn = mao == null ? "" : mao.getType().name();
        if (!fn.endsWith("_SHOVEL") && !fn.endsWith("_PICKAXE") && !fn.endsWith("_AXE") && !fn.endsWith("_HOE")) {
            pl.sendMessage(
                    Component.text("Segure uma pá, picareta, machado ou enxada na mão principal!", NamedTextColor.RED));
            return;
        }
        World w = p1.getWorld();
        int minX = Math.min(p1.getBlockX(), p2.getBlockX()), maxX = Math.max(p1.getBlockX(), p2.getBlockX());
        int minY = planar ? pl.getLocation().getBlockY() : Math.min(p1.getBlockY(), p2.getBlockY());
        int maxY = Math.max(p1.getBlockY(), p2.getBlockY());
        int minZ = Math.min(p1.getBlockZ(), p2.getBlockZ()), maxZ = Math.max(p1.getBlockZ(), p2.getBlockZ());
        int limite = Math.max(64, Math.min(4000, p.getConfig().getInt("utilidades.escavar-limite", 1500)));

        ArrayDeque<Block> fila = new ArrayDeque<>();
        // De cima para baixo para evitar areia/cascalho caindo durante a limpeza
        for (int y = maxY; y >= minY && fila.size() < limite; y--) {
            for (int x = minX; x <= maxX && fila.size() < limite; x++) {
                for (int z = minZ; z <= maxZ && fila.size() < limite; z++) {
                    Block b = w.getBlockAt(x, y, z);
                    if (!ferramentaCompativel(mao.getType(), b.getType()))
                        continue;
                    if (b.getState() instanceof org.bukkit.block.Container)
                        continue;
                    if (p.bloqueadoNoSpawn(pl, b.getLocation()))
                        continue;
                    Dados.Reino dono = p.reinos.reinoEm(w.getName(), x, z);
                    if (dono != null && !p.reinos.temAcesso(pl.getUniqueId(), dono)
                            && !pl.hasPermission("reinos.admin.territorio"))
                        continue;
                    fila.add(b);
                }
            }
        }
        if (fila.isEmpty()) {
            pl.sendMessage(Component.text("Nenhum bloco compatível com " + mao.getType().name().toLowerCase(Locale.ROOT)
                    + " encontrado nessa área.", NamedTextColor.YELLOW));
            return;
        }
        Material tipoFerr = mao.getType();
        int totalInicial = fila.size();
        int[] quebrados = { 0 };
        Random rnd = new Random();
        pl.sendMessage(Component.text("⛏ Iniciando " + (planar ? "terraplanagem" : "escavação") + " de até "
                + totalInicial + " blocos (gastando sua ferramenta)...", NamedTextColor.GREEN));

        BukkitTask task = Bukkit.getScheduler().runTaskTimer(p, () -> {
            if (!pl.isOnline() || pl.isDead()) {
                cancelarEscavacao(pl, null);
                return;
            }
            if (emCombatePvp(pl) || (p.aventura != null && p.aventura.emCombate(pl))) {
                cancelarEscavacao(pl, "Escavação pausada: você entrou em combate!");
                return;
            }
            ItemStack atual = pl.getInventory().getItemInMainHand();
            if (atual == null || atual.getType() != tipoFerr) {
                cancelarEscavacao(pl,
                        "Escavação interrompida: você trocou de ferramenta (" + quebrados[0] + " blocos escavados).");
                return;
            }
            ItemMeta meta = atual.getItemMeta();
            boolean inquebravel = meta != null && meta.isUnbreakable();
            int unbreaking = atual.getEnchantmentLevel(org.bukkit.enchantments.Enchantment.UNBREAKING);
            int maxDur = atual.getType().getMaxDurability();
            int danoAtual = (meta instanceof Damageable dmg) ? dmg.getDamage() : 0;

            int nesteTique = 0;
            while (!fila.isEmpty() && nesteTique < 20) {
                Block b = fila.poll();
                if (!ferramentaCompativel(tipoFerr, b.getType()) || b.getState() instanceof org.bukkit.block.Container)
                    continue;
                if (p.bloqueadoNoSpawn(pl, b.getLocation()))
                    continue;
                Dados.Reino dono = p.reinos.reinoEm(b.getWorld().getName(), b.getX(), b.getZ());
                if (dono != null && !p.reinos.temAcesso(pl.getUniqueId(), dono)
                        && !pl.hasPermission("reinos.admin.territorio"))
                    continue;
                if (!inquebravel && maxDur > 0 && danoAtual >= maxDur) {
                    pl.getInventory().setItemInMainHand(null);
                    pl.playSound(pl.getLocation(), Sound.ENTITY_ITEM_BREAK, 1f, 1f);
                    cancelarEscavacao(pl, "Sua ferramenta quebrou após escavar " + quebrados[0] + " blocos!");
                    return;
                }
                b.breakNaturally(atual);
                quebrados[0]++;
                nesteTique++;
                if (!inquebravel && maxDur > 0) {
                    // Respeita o encantamento Inquebrável (Unbreaking) padrão do Minecraft:
                    // 1/(nivel+1)
                    if (unbreaking <= 0 || rnd.nextInt(unbreaking + 1) == 0) {
                        danoAtual++;
                    }
                }
            }
            if (nesteTique > 0 && !inquebravel && meta instanceof Damageable dmg) {
                if (danoAtual >= maxDur) {
                    pl.getInventory().setItemInMainHand(null);
                    pl.playSound(pl.getLocation(), Sound.ENTITY_ITEM_BREAK, 1f, 1f);
                    cancelarEscavacao(pl, "Sua ferramenta quebrou após escavar " + quebrados[0] + " blocos!");
                    return;
                }
                dmg.setDamage(danoAtual);
                atual.setItemMeta(meta);
                pl.playSound(pl.getLocation(), Sound.BLOCK_GRAVEL_BREAK, 0.35f, 1.0f);
            }
            pl.sendActionBar(Component.text("⛏ Escavando: " + quebrados[0] + "/" + totalInicial + " blocos",
                    NamedTextColor.GOLD));
            if (fila.isEmpty()) {
                cancelarEscavacao(pl, null);
                pl.sendMessage(Component.text("✔ Escavação concluída! " + quebrados[0] + " blocos removidos.",
                        NamedTextColor.GREEN));
            }
        }, 2L, 2L);
        escavando.put(pl.getUniqueId(), task);
    }

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
        if (!(s instanceof Player pl)) {
            s.sendMessage("Use dentro do jogo.");
            return true;
        }
        if (p.salao != null && p.salao.dentro(pl)) {
            pl.sendMessage(Component.text("Conclua sua origem antes de usar este comando.", NamedTextColor.RED));
            return true;
        }
        String c = cmd.getName().toLowerCase(Locale.ROOT);
        switch (c) {
            case "escavar" -> {
                comandoEscavar(pl, a);
                return true;
            }
            case "echest" -> {
                if (!p.getConfig().getBoolean("utilidades.echest", true)) {
                    pl.sendMessage(Component.text("/echest está desativado neste servidor.", NamedTextColor.GRAY));
                    return true;
                }
                if (ehOpEchest(pl)) {
                    if (a.length >= 1) {
                        Player alvo = Bukkit.getPlayerExact(a[0]);
                        if (alvo == null) {
                            pl.sendMessage(Component.text("Jogador não está online: " + a[0], NamedTextColor.RED));
                            return true;
                        }
                        pl.openInventory(alvo.getEnderChest());
                        pl.sendMessage(Component.text("Abrindo /echest de " + alvo.getName() + ".", NamedTextColor.GOLD));
                        return true;
                    }
                    pl.openInventory(pl.getEnderChest());
                    pl.playSound(pl.getLocation(), Sound.BLOCK_ENDER_CHEST_OPEN, 0.8f, 1.0f);
                    return true;
                }
                // Jogador comum (não OP): só abre se ainda tiver itens para retirar!
                if (!echestTemItens(pl)) {
                    pl.sendMessage(Component.text("🔒 O /echest agora é exclusivo para administradores (OP).", NamedTextColor.RED));
                    return true;
                }
                if (emCombatePvp(pl) || (p.aventura != null && p.aventura.emCombate(pl))) {
                    pl.sendMessage(Component.text("Você não pode abrir o Baú do Fim em combate!", NamedTextColor.RED));
                    return true;
                }
                pl.sendMessage(Component.text("⚠ Retire seus itens do /echest! Não é possível colocar novos itens — ao esvaziar, você perde o acesso.", NamedTextColor.GOLD));
                pl.openInventory(pl.getEnderChest());
                pl.playSound(pl.getLocation(), Sound.BLOCK_ENDER_CHEST_OPEN, 0.8f, 1.0f);
                return true;
            }
            case "tpa" -> {
                if (!p.getConfig().getBoolean("utilidades.tpa", true)) {
                    pl.sendMessage(Component.text("/tpa está desativado neste servidor.", NamedTextColor.GRAY));
                    return true;
                }
                if (emCombatePvp(pl) || (p.aventura != null && p.aventura.emCombate(pl))) {
                    pl.sendMessage(Component.text("Você não pode pedir teleporte em combate!", NamedTextColor.RED));
                    return true;
                }
                if (a.length < 1) {
                    pl.sendMessage(Component.text("Use /tpa <jogador>", NamedTextColor.YELLOW));
                    return true;
                }
                Player alvo = Bukkit.getPlayerExact(a[0]);
                if (alvo == null || !alvo.isOnline())
                    alvo = Bukkit.getPlayer(a[0]);
                if (alvo == null || !alvo.isOnline()) {
                    pl.sendMessage(Component.text("Jogador não encontrado online.", NamedTextColor.RED));
                    return true;
                }
                if (alvo.equals(pl)) {
                    pl.sendMessage(Component.text("Você não pode mandar TPA para si mesmo.", NamedTextColor.RED));
                    return true;
                }
                if (p.salao != null && p.salao.dentro(alvo)) {
                    pl.sendMessage(
                            Component.text(alvo.getName() + " ainda está no Salão das Origens.", NamedTextColor.RED));
                    return true;
                }
                pedidos.put(alvo.getUniqueId(), new PedidoTpa(pl.getUniqueId(), System.currentTimeMillis() + 60_000L));
                pl.sendMessage(
                        Component.text("Pedido de teleporte enviado para " + alvo.getName() + " (expira em 60s).",
                                NamedTextColor.GREEN));
                alvo.sendMessage(Component.text(
                        "✦ " + pl.getName()
                                + " quer se teleportar até você! Use /tpaccept para aceitar ou /tpdeny para recusar.",
                        NamedTextColor.GOLD));
                return true;
            }
            case "tpaccept" -> {
                PedidoTpa ped = pedidos.remove(pl.getUniqueId());
                if (ped == null || ped.expiraEm() < System.currentTimeMillis()) {
                    pl.sendMessage(
                            Component.text("Você não tem nenhum pedido de teleporte pendente.", NamedTextColor.GRAY));
                    return true;
                }
                Player origem = Bukkit.getPlayer(ped.origem());
                if (origem == null || !origem.isOnline()) {
                    pl.sendMessage(Component.text("Quem pediu o teleporte saiu do servidor.", NamedTextColor.RED));
                    return true;
                }
                if (emCombatePvp(origem) || (p.aventura != null && p.aventura.emCombate(origem))) {
                    pl.sendMessage(Component.text(origem.getName() + " entrou em combate; teleporte cancelado.",
                            NamedTextColor.RED));
                    origem.sendMessage(
                            Component.text("Teleporte cancelado porque você está em combate.", NamedTextColor.RED));
                    return true;
                }
                int espera = Math.max(1, p.getConfig().getInt("utilidades.tpa-espera-segundos", 3));
                pl.sendMessage(Component.text("Teleporte aceito! " + origem.getName() + " chegará em " + espera + "s.",
                        NamedTextColor.GREEN));
                origem.sendMessage(Component.text(pl.getName() + " aceitou! Fique parado por " + espera + "s...",
                        NamedTextColor.YELLOW));
                cancelarTeleporte(origem, null);
                Location inicio = origem.getLocation().clone();
                int[] resto = { espera };
                BukkitTask task = Bukkit.getScheduler().runTaskTimer(p, () -> {
                    if (!origem.isOnline() || !pl.isOnline() || origem.isDead()) {
                        cancelarTeleporte(origem, null);
                        return;
                    }
                    if (emCombatePvp(origem) || (p.aventura != null && p.aventura.emCombate(origem))) {
                        cancelarTeleporte(origem, "Teleporte cancelado: você entrou em combate!");
                        return;
                    }
                    if (!origem.getWorld().equals(inicio.getWorld())
                            || origem.getLocation().distanceSquared(inicio) > 0.6) {
                        cancelarTeleporte(origem, "Teleporte cancelado porque você se mexeu!");
                        return;
                    }
                    if (--resto[0] <= 0) {
                        cancelarTeleporte(origem, null);
                        origem.teleport(pl.getLocation());
                        origem.playSound(origem.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1f);
                        origem.sendMessage(
                                Component.text("✔ Teleportado até " + pl.getName() + "!", NamedTextColor.GREEN));
                    } else {
                        origem.sendActionBar(
                                Component.text("Teleportando em " + resto[0] + "s...", NamedTextColor.YELLOW));
                    }
                }, 20L, 20L);
                teleportando.put(origem.getUniqueId(), task);
                return true;
            }
            case "tpdeny" -> {
                PedidoTpa ped = pedidos.remove(pl.getUniqueId());
                if (ped == null || ped.expiraEm() < System.currentTimeMillis()) {
                    pl.sendMessage(Component.text("Nenhum pedido de teleporte pendente.", NamedTextColor.GRAY));
                    return true;
                }
                Player origem = Bukkit.getPlayer(ped.origem());
                if (origem != null && origem.isOnline()) {
                    origem.sendMessage(
                            Component.text(pl.getName() + " recusou seu pedido de teleporte.", NamedTextColor.RED));
                }
                pl.sendMessage(Component.text("Pedido de teleporte recusado.", NamedTextColor.YELLOW));
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender s, Command cmd, String alias, String[] a) {
        if (cmd.getName().equalsIgnoreCase("escavar") && a.length == 1) {
            String pref = a[0].toLowerCase(Locale.ROOT);
            return List.of("pos1", "pos2", "raio", "minerar", "planar", "cancelar").stream()
                    .filter(x -> x.startsWith(pref)).toList();
        }
        if (cmd.getName().equalsIgnoreCase("tpa") && a.length == 1) {
            String pref = a[0].toLowerCase(Locale.ROOT);
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(n -> !n.equalsIgnoreCase(s.getName()) && n.toLowerCase(Locale.ROOT).startsWith(pref))
                    .toList();
        }
        return List.of();
    }
}
