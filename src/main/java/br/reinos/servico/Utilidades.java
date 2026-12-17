package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import java.util.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.command.*;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.*;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.scheduler.BukkitTask;

/**
 * Utilidades de jogabilidade:
 * - TPA (/tpa, /tpaccept, /tpdeny)
 * - TreeCapitator seguro (não corta construções de jogadores nem troncos sem folhas)
 * - Ender Chest portátil (/echest, /ec)
 * - Anti-Combat Log em PvP (15s de combate; desconectar mata o jogador e dropa itens)
 */
public final class Utilidades implements Listener, CommandExecutor, TabCompleter {
    private final ReinosPlugin p;
    private final Map<UUID, PedidoTpa> pedidos = new HashMap<>(); // alvo -> pedido
    private final Map<UUID, BukkitTask> teleportando = new HashMap<>();
    private final Map<UUID, Long> combatePvp = new HashMap<>(); // jogador -> expira em ms
    private final Set<UUID> cortando = new HashSet<>();
    private final Set<UUID> minerandoVeio = new HashSet<>();

    private record PedidoTpa(UUID origem, long expiraEm) {}

    public Utilidades(ReinosPlugin p) {
        this.p = p;
        Bukkit.getScheduler().runTaskTimer(p, this::tiqueCombate, 20L, 20L);
    }

    // ------------------------------------------------------------------ Anti-Combat Log PvP

    private long duracaoCombateMs() {
        return Math.max(5, p.getConfig().getInt("utilidades.combate-segundos", 15)) * 1000L;
    }

    public boolean emCombatePvp(Player pl) {
        return combatePvp.getOrDefault(pl.getUniqueId(), 0L) > System.currentTimeMillis();
    }

    private void marcarPvp(Player pl) {
        if (pl.getGameMode() == GameMode.CREATIVE || pl.getGameMode() == GameMode.SPECTATOR) return;
        boolean jaEstava = emCombatePvp(pl);
        combatePvp.put(pl.getUniqueId(), System.currentTimeMillis() + duracaoCombateMs());
        cancelarTeleporte(pl, "Teleporte cancelado: você entrou em combate!");
        if (!jaEstava) {
            pl.sendMessage(Component.text("⚔ Você entrou em combate PvP! Não desconecte por " + (duracaoCombateMs() / 1000L) + "s ou perderá seus itens.", NamedTextColor.RED));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void danoPvp(EntityDamageByEntityEvent e) {
        if (!p.getConfig().getBoolean("utilidades.anti-combat-log", true)) return;
        if (!(e.getEntity() instanceof Player vitima) || e.getFinalDamage() <= 0) return;
        Player atacante = null;
        if (e.getDamager() instanceof Player pl) atacante = pl;
        else if (e.getDamager() instanceof Projectile pr && pr.getShooter() instanceof Player pl) atacante = pl;
        if (atacante == null || atacante.equals(vitima)) return;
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
        if (!p.getConfig().getBoolean("utilidades.anti-combat-log", true)) return;
        if (!emCombatePvp(pl) || pl.isDead()) return;
        combatePvp.remove(pl.getUniqueId());
        pl.setHealth(0.0);
        Bukkit.broadcast(Component.text("☠ " + pl.getName() + " desconectou em combate e foi eliminado!", NamedTextColor.DARK_RED));
    }

    private void tiqueCombate() {
        long agora = System.currentTimeMillis();
        var it = combatePvp.entrySet().iterator();
        while (it.hasNext()) {
            var en = it.next();
            Player pl = Bukkit.getPlayer(en.getKey());
            if (pl == null || !pl.isOnline()) { it.remove(); continue; }
            long falta = en.getValue() - agora;
            if (falta <= 0) {
                it.remove();
                pl.sendActionBar(Component.text("✔ Você saiu de combate.", NamedTextColor.GREEN));
            } else {
                pl.sendActionBar(Component.text("⚔ Em combate: " + ((falta + 999) / 1000) + "s — não desconecte!", NamedTextColor.RED));
            }
        }
    }

    // ------------------------------------------------------------------ TreeCapitator seguro

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void quebrarArvore(BlockBreakEvent e) {
        if (!p.getConfig().getBoolean("utilidades.treecapitator", true)) return;
        Player pl = e.getPlayer();
        if (pl.isSneaking() || pl.getGameMode() == GameMode.CREATIVE || cortando.contains(pl.getUniqueId())) return;
        Block origem = e.getBlock();
        Material tipo = origem.getType();
        if (!Tag.LOGS.isTagged(tipo)) return;
        ItemStack mao = pl.getInventory().getItemInMainHand();
        if (mao == null || !mao.getType().name().endsWith("_AXE")) return;
        // Nunca derruba construções de jogadores
        if (p.trabalho != null && p.trabalho.colocadoPorJogador(origem)) return;

        int limite = Math.max(8, Math.min(128, p.getConfig().getInt("utilidades.treecapitator-limite", 64)));
        List<Block> troncos = new ArrayList<>();
        Set<Block> vistos = new HashSet<>();
        ArrayDeque<Block> fila = new ArrayDeque<>();
        fila.add(origem);
        vistos.add(origem);
        boolean temFolhasNaturais = false;

        while (!fila.isEmpty() && troncos.size() < limite) {
            Block b = fila.poll();
            if (!b.equals(origem)) troncos.add(b);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = 0; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        Block viz = b.getRelative(dx, dy, dz);
                        if (Math.abs(viz.getX() - origem.getX()) > 5 || Math.abs(viz.getZ() - origem.getZ()) > 5 || viz.getY() - origem.getY() > 28) continue;
                        if (Tag.LEAVES.isTagged(viz.getType())) {
                            if (viz.getBlockData() instanceof org.bukkit.block.data.type.Leaves lf && !lf.isPersistent()) {
                                temFolhasNaturais = true;
                            }
                            continue;
                        }
                        if (viz.getType() != tipo || !vistos.add(viz)) continue;
                        if (p.trabalho != null && p.trabalho.colocadoPorJogador(viz)) continue;
                        Dados.Reino dono = p.reinos.reinoEm(viz.getWorld().getName(), viz.getX(), viz.getZ());
                        if (dono != null && !p.reinos.temAcesso(pl.getUniqueId(), dono) && !pl.hasPermission("reinos.admin.territorio")) continue;
                        fila.add(viz);
                    }
                }
            }
        }
        // Só ativa se houver folhas naturais (evita derrubar pilares ou paredes de casas feitas de tronco)
        if (!temFolhasNaturais || troncos.isEmpty()) return;

        cortando.add(pl.getUniqueId());
        try {
            int quebrados = 0;
            for (Block b : troncos) {
                if (b.getType() != tipo) continue;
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

    // ------------------------------------------------------------------ Vein Miner seguro

    private static boolean ehMinerio(Material m) {
        String n = m.name();
        return n.endsWith("_ORE") || n.equals("ANCIENT_DEBRIS");
    }

    private static boolean mesmoMinerio(Material a, Material b) {
        if (a == b) return true;
        return a.name().replace("DEEPSLATE_", "").equals(b.name().replace("DEEPSLATE_", ""));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void minerarVeio(BlockBreakEvent e) {
        if (!p.getConfig().getBoolean("utilidades.veinminer", true)) return;
        Player pl = e.getPlayer();
        if (pl.isSneaking() || pl.getGameMode() == GameMode.CREATIVE || minerandoVeio.contains(pl.getUniqueId())) return;
        Block origem = e.getBlock();
        Material tipo = origem.getType();
        if (!ehMinerio(tipo)) return;
        ItemStack mao = pl.getInventory().getItemInMainHand();
        if (mao == null || !mao.getType().name().endsWith("_PICKAXE")) return;
        if (p.trabalho != null && p.trabalho.colocadoPorJogador(origem)) return;
        if (origem.getDrops(mao).isEmpty()) return; // picareta não consegue minerar esse minério

        int limite = Math.max(4, Math.min(64, p.getConfig().getInt("utilidades.veinminer-limite", 32)));
        List<Block> veio = new ArrayList<>();
        Set<Block> vistos = new HashSet<>();
        ArrayDeque<Block> fila = new ArrayDeque<>();
        fila.add(origem);
        vistos.add(origem);

        while (!fila.isEmpty() && veio.size() < limite) {
            Block b = fila.poll();
            if (!b.equals(origem)) veio.add(b);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        Block viz = b.getRelative(dx, dy, dz);
                        if (!ehMinerio(viz.getType()) || !mesmoMinerio(tipo, viz.getType()) || !vistos.add(viz)) continue;
                        if (p.trabalho != null && p.trabalho.colocadoPorJogador(viz)) continue;
                        Dados.Reino dono = p.reinos.reinoEm(viz.getWorld().getName(), viz.getX(), viz.getZ());
                        if (dono != null && !p.reinos.temAcesso(pl.getUniqueId(), dono) && !pl.hasPermission("reinos.admin.territorio")) continue;
                        fila.add(viz);
                    }
                }
            }
        }
        if (veio.isEmpty()) return;

        minerandoVeio.add(pl.getUniqueId());
        try {
            int xpUnit = e.getExpToDrop();
            int quebrados = 0;
            ItemMeta meta = mao.getItemMeta();
            boolean inquebravel = meta != null && meta.isUnbreakable();
            int maxDur = mao.getType().getMaxDurability();
            int danoAtual = (meta instanceof Damageable dmg) ? dmg.getDamage() : 0;

            for (Block b : veio) {
                if (!ehMinerio(b.getType())) continue;
                if (!inquebravel && maxDur > 0 && danoAtual + quebrados + 1 >= maxDur) break;
                b.breakNaturally(mao);
                quebrados++;
            }
            if (quebrados > 0) {
                if (xpUnit > 0) {
                    int xpExtra = xpUnit * quebrados;
                    origem.getWorld().spawn(origem.getLocation().add(0.5, 0.5, 0.5), org.bukkit.entity.ExperienceOrb.class, orb -> orb.setExperience(xpExtra));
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

    // ------------------------------------------------------------------ Comandos: /tpa, /tpaccept, /tpdeny, /echest

    private void cancelarTeleporte(Player pl, String aviso) {
        BukkitTask t = teleportando.remove(pl.getUniqueId());
        if (t != null) {
            t.cancel();
            if (aviso != null) pl.sendMessage(Component.text(aviso, NamedTextColor.RED));
        }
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
            case "echest" -> {
                if (!p.getConfig().getBoolean("utilidades.echest", true)) {
                    pl.sendMessage(Component.text("/echest está desativado neste servidor.", NamedTextColor.GRAY));
                    return true;
                }
                if (emCombatePvp(pl) || (p.aventura != null && p.aventura.emCombate(pl))) {
                    pl.sendMessage(Component.text("Você não pode abrir o Baú do Fim em combate!", NamedTextColor.RED));
                    return true;
                }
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
                if (alvo == null || !alvo.isOnline()) alvo = Bukkit.getPlayer(a[0]);
                if (alvo == null || !alvo.isOnline()) {
                    pl.sendMessage(Component.text("Jogador não encontrado online.", NamedTextColor.RED));
                    return true;
                }
                if (alvo.equals(pl)) {
                    pl.sendMessage(Component.text("Você não pode mandar TPA para si mesmo.", NamedTextColor.RED));
                    return true;
                }
                if (p.salao != null && p.salao.dentro(alvo)) {
                    pl.sendMessage(Component.text(alvo.getName() + " ainda está no Salão das Origens.", NamedTextColor.RED));
                    return true;
                }
                pedidos.put(alvo.getUniqueId(), new PedidoTpa(pl.getUniqueId(), System.currentTimeMillis() + 60_000L));
                pl.sendMessage(Component.text("Pedido de teleporte enviado para " + alvo.getName() + " (expira em 60s).", NamedTextColor.GREEN));
                alvo.sendMessage(Component.text("✦ " + pl.getName() + " quer se teleportar até você! Use /tpaccept para aceitar ou /tpdeny para recusar.", NamedTextColor.GOLD));
                return true;
            }
            case "tpaccept" -> {
                PedidoTpa ped = pedidos.remove(pl.getUniqueId());
                if (ped == null || ped.expiraEm() < System.currentTimeMillis()) {
                    pl.sendMessage(Component.text("Você não tem nenhum pedido de teleporte pendente.", NamedTextColor.GRAY));
                    return true;
                }
                Player origem = Bukkit.getPlayer(ped.origem());
                if (origem == null || !origem.isOnline()) {
                    pl.sendMessage(Component.text("Quem pediu o teleporte saiu do servidor.", NamedTextColor.RED));
                    return true;
                }
                if (emCombatePvp(origem) || (p.aventura != null && p.aventura.emCombate(origem))) {
                    pl.sendMessage(Component.text(origem.getName() + " entrou em combate; teleporte cancelado.", NamedTextColor.RED));
                    origem.sendMessage(Component.text("Teleporte cancelado porque você está em combate.", NamedTextColor.RED));
                    return true;
                }
                int espera = Math.max(1, p.getConfig().getInt("utilidades.tpa-espera-segundos", 3));
                pl.sendMessage(Component.text("Teleporte aceito! " + origem.getName() + " chegará em " + espera + "s.", NamedTextColor.GREEN));
                origem.sendMessage(Component.text(pl.getName() + " aceitou! Fique parado por " + espera + "s...", NamedTextColor.YELLOW));
                cancelarTeleporte(origem, null);
                Location inicio = origem.getLocation().clone();
                int[] resto = {espera};
                BukkitTask task = Bukkit.getScheduler().runTaskTimer(p, () -> {
                    if (!origem.isOnline() || !pl.isOnline() || origem.isDead()) {
                        cancelarTeleporte(origem, null);
                        return;
                    }
                    if (emCombatePvp(origem) || (p.aventura != null && p.aventura.emCombate(origem))) {
                        cancelarTeleporte(origem, "Teleporte cancelado: você entrou em combate!");
                        return;
                    }
                    if (!origem.getWorld().equals(inicio.getWorld()) || origem.getLocation().distanceSquared(inicio) > 0.6) {
                        cancelarTeleporte(origem, "Teleporte cancelado porque você se mexeu!");
                        return;
                    }
                    if (--resto[0] <= 0) {
                        cancelarTeleporte(origem, null);
                        origem.teleport(pl.getLocation());
                        origem.playSound(origem.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1f, 1f);
                        origem.sendMessage(Component.text("✔ Teleportado até " + pl.getName() + "!", NamedTextColor.GREEN));
                    } else {
                        origem.sendActionBar(Component.text("Teleportando em " + resto[0] + "s...", NamedTextColor.YELLOW));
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
                    origem.sendMessage(Component.text(pl.getName() + " recusou seu pedido de teleporte.", NamedTextColor.RED));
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
