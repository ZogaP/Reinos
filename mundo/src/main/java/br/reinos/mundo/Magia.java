package br.reinos.mundo;

import com.google.gson.JsonObject;
import java.util.*;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

/** Mana (barra no topo da tela), os feitiços dos itens de magia e os efeitos especiais das armas novas. */
public final class Magia implements Listener {
    private final MundoPlugin p;
    private final Map<UUID, Double> mana = new HashMap<>();
    private final Map<UUID, BossBar> barras = new HashMap<>();
    private final Map<UUID, Long> ultimaMudanca = new HashMap<>();
    private final Map<String, Long> recargas = new HashMap<>();
    private final Map<UUID, Long> semQueda = new HashMap<>();
    private final Set<UUID> golpeFoice = new HashSet<>();

    public Magia(MundoPlugin p) { this.p = p; }

    double max() { return p.getConfig().getDouble("magia.mana-maxima", 100); }
    public double mana(Player pl) { return mana.getOrDefault(pl.getUniqueId(), max()); }

    void definir(Player pl, double v) {
        mana.put(pl.getUniqueId(), Math.max(0, Math.min(max(), v)));
        ultimaMudanca.put(pl.getUniqueId(), System.currentTimeMillis());
        mostrar(pl);
    }

    private void mostrar(Player pl) {
        BossBar b = barras.computeIfAbsent(pl.getUniqueId(), u -> BossBar.bossBar(Component.empty(), 1, BossBar.Color.BLUE, BossBar.Overlay.NOTCHED_20));
        double m = mana(pl);
        b.name(Component.text("✦ Mana " + (int) m + "/" + (int) max(), NamedTextColor.AQUA));
        b.progress((float) (m / max()));
        pl.showBossBar(b);
    }

    /** A cada 10 tiques: recupera mana e esconde a barra 3 s depois de encher. */
    public void regenerar() {
        double ganho = p.getConfig().getDouble("magia.mana-por-segundo", 2.5) / 2;
        long agora = System.currentTimeMillis();
        for (Player pl : Bukkit.getOnlinePlayers()) {
            UUID u = pl.getUniqueId();
            double m = mana(pl);
            if (m < max()) { mana.put(u, Math.min(max(), m + ganho)); mostrar(pl); ultimaMudanca.put(u, agora); }
            else if (barras.containsKey(u) && agora - ultimaMudanca.getOrDefault(u, 0L) > 3000) pl.hideBossBar(barras.remove(u));
        }
    }

    @EventHandler
    public void saiu(PlayerQuitEvent e) {
        UUID u = e.getPlayer().getUniqueId();
        barras.remove(u); ultimaMudanca.remove(u); semQueda.remove(u); golpeFoice.remove(u);
        recargas.keySet().removeIf(k -> k.startsWith(u.toString()));
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void usar(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) return;
        if (e.getAction() != Action.RIGHT_CLICK_AIR && e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        ItemStack it = e.getItem();
        String id = p.itens.id(it);
        if (id == null) return;
        JsonObject d = p.catalogo.itens.get(id);
        if (d == null || !"magia".equals(Catalogo.txt(d, "tipo", ""))) return;
        e.setCancelled(true);
        Player pl = e.getPlayer();
        String rk = pl.getUniqueId() + ":" + id;
        long agora = System.currentTimeMillis();
        if (recargas.getOrDefault(rk, 0L) > agora) {
            Avisos.enviar(pl, Component.text("Recarregando… " + String.format(Locale.ROOT, "%.1f", (recargas.get(rk) - agora) / 1000.0) + "s", NamedTextColor.GRAY));
            return;
        }
        double custo = Catalogo.num(d, "mana", 10);
        if (pl.getGameMode() != GameMode.CREATIVE && mana(pl) < custo) {
            Avisos.enviar(pl, Component.text("Mana insuficiente (" + (int) mana(pl) + "/" + (int) custo + ")", NamedTextColor.BLUE));
            pl.playSound(pl.getLocation(), Sound.BLOCK_FIRE_EXTINGUISH, 0.5f, 1.8f);
            return;
        }
        boolean lancou = switch (id) {
            case "varinha_faiscas" -> faiscas(pl);
            case "varinha_brisa" -> brisa(pl);
            case "cajado_glacial" -> glacial(pl);
            case "cajado_cura" -> cura(pl);
            case "grimorio_teleporte" -> teleporte(pl);
            case "cajado_estelar" -> chuvaEstelar(pl);
            case "amuleto_celeste" -> bencaoCeleste(pl);
            case "orbe_retorno" -> retornoEstelar(pl);
            default -> false;
        };
        if (!lancou) return;
        if (pl.getGameMode() != GameMode.CREATIVE) definir(pl, mana(pl) - custo);
        recargas.put(rk, agora + (long) (Catalogo.num(d, "recarga", 1) * 1000));
    }

    private RayTraceResult mirar(Player pl, double dist) {
        return pl.getWorld().rayTrace(pl.getEyeLocation(), pl.getEyeLocation().getDirection(), dist, FluidCollisionMode.NEVER, true, 0.4,
                en -> en != pl && en instanceof LivingEntity && !(en instanceof ArmorStand) && en.getVehicle() != pl && !pl.getPassengers().contains(en));
    }

    private void trilha(Player pl, Location fim, Particle part, Object dado) {
        Location a = pl.getEyeLocation().subtract(0, 0.2, 0);
        Vector passo = fim.toVector().subtract(a.toVector());
        int n = (int) Math.max(1, passo.length() * 3);
        passo.multiply(1.0 / n);
        for (int i = 0; i < n; i++) {
            a.add(passo);
            if (dado == null) pl.getWorld().spawnParticle(part, a, 1, 0.02, 0.02, 0.02, 0);
            else pl.getWorld().spawnParticle(part, a, 1, 0.02, 0.02, 0.02, 0, dado);
        }
    }

    private Location fim(Player pl, RayTraceResult r, double dist) {
        return r == null ? pl.getEyeLocation().add(pl.getEyeLocation().getDirection().multiply(dist)) : r.getHitPosition().toLocation(pl.getWorld());
    }

    private boolean faiscas(Player pl) {
        RayTraceResult r = mirar(pl, 22);
        Location f = fim(pl, r, 22);
        trilha(pl, f, Particle.FLAME, null);
        pl.getWorld().playSound(pl.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 0.7f, 1.6f);
        if (r != null && r.getHitEntity() instanceof LivingEntity alvo && p.pode(pl, alvo)) {
            alvo.damage(4, pl);
            alvo.setFireTicks(Math.max(alvo.getFireTicks(), 50));
            pl.getWorld().spawnParticle(Particle.LAVA, f, 4, 0.2, 0.2, 0.2);
        }
        return true;
    }

    private boolean brisa(Player pl) {
        Vector dir = pl.getLocation().getDirection();
        pl.setVelocity(dir.clone().multiply(1.1).setY(Math.max(0.55, dir.getY() + 0.4)));
        semQueda.put(pl.getUniqueId(), System.currentTimeMillis() + 5000);
        pl.getWorld().spawnParticle(Particle.GUST, pl.getLocation(), 3, 0.4, 0.1, 0.4);
        pl.getWorld().playSound(pl.getLocation(), Sound.ENTITY_BREEZE_SHOOT, 1, 1.2f);
        for (Entity en : pl.getNearbyEntities(5, 3, 5)) {
            if (!(en instanceof LivingEntity le) || en == pl.getVehicle()) continue;
            Vector para = en.getLocation().toVector().subtract(pl.getLocation().toVector());
            if (para.lengthSquared() < 0.01 || para.clone().normalize().dot(dir.clone().setY(0).normalize()) < -0.2) continue;
            if (!p.pode(pl, le)) continue;
            le.setVelocity(para.normalize().multiply(1.3).setY(0.45));
        }
        return true;
    }

    private boolean glacial(Player pl) {
        RayTraceResult r = mirar(pl, 24);
        Location f = fim(pl, r, 24);
        trilha(pl, f, Particle.SNOWFLAKE, null);
        pl.getWorld().spawnParticle(Particle.BLOCK, f, 40, 1.2, 0.5, 1.2, Material.PACKED_ICE.createBlockData());
        pl.getWorld().playSound(f, Sound.BLOCK_GLASS_BREAK, 1, 0.6f);
        pl.getWorld().playSound(pl.getLocation(), Sound.ENTITY_PLAYER_HURT_FREEZE, 1, 1);
        for (LivingEntity le : f.getNearbyLivingEntities(3)) {
            if (le == pl || le instanceof ArmorStand || !p.pode(pl, le)) continue;
            le.damage(3, pl);
            le.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 80, 2));
            le.setFreezeTicks(Math.max(le.getFreezeTicks(), 160));
        }
        return true;
    }

    private boolean cura(Player pl) {
        curar(pl, 6);
        for (Player o : pl.getLocation().getNearbyPlayers(6)) if (o != pl) curar(o, 4);
        pl.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, pl.getLocation().add(0, 1, 0), 30, 2.5, 0.8, 2.5);
        pl.getWorld().playSound(pl.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 1, 1.5f);
        return true;
    }

    private static void curar(Player pl, double v) {
        double max = pl.getAttribute(Attribute.MAX_HEALTH).getValue();
        pl.setHealth(Math.min(max, pl.getHealth() + v));
        pl.getWorld().spawnParticle(Particle.HEART, pl.getLocation().add(0, 2, 0), 3, 0.3, 0.2, 0.3);
    }

    private boolean teleporte(Player pl) {
        RayTraceResult r = pl.rayTraceBlocks(24, FluidCollisionMode.NEVER);
        if (r == null || r.getHitBlock() == null) { Avisos.enviar(pl, Component.text("Mire num bloco a até 24 blocos.", NamedTextColor.GRAY)); return false; }
        BlockFace face = r.getHitBlockFace() == null ? BlockFace.UP : r.getHitBlockFace();
        Block alvo = r.getHitBlock().getRelative(face);
        if (face == BlockFace.DOWN) alvo = alvo.getRelative(BlockFace.DOWN);
        for (int i = 0; i < 3 && !(alvo.isPassable() && alvo.getRelative(BlockFace.UP).isPassable()); i++) alvo = alvo.getRelative(BlockFace.UP);
        if (!alvo.isPassable() || !alvo.getRelative(BlockFace.UP).isPassable()) { Avisos.enviar(pl, Component.text("Sem espaço lá.", NamedTextColor.GRAY)); return false; }
        Location de = pl.getLocation();
        Location para = alvo.getLocation().add(0.5, 0, 0.5);
        para.setYaw(de.getYaw()); para.setPitch(de.getPitch());
        pl.getWorld().spawnParticle(Particle.PORTAL, de.clone().add(0, 1, 0), 50, 0.3, 0.8, 0.3, 0.3);
        if (pl.getVehicle() != null) pl.leaveVehicle();
        pl.teleport(para);
        pl.setFallDistance(0);
        pl.getWorld().spawnParticle(Particle.REVERSE_PORTAL, para.clone().add(0, 1, 0), 50, 0.3, 0.8, 0.3, 0.05);
        pl.getWorld().playSound(para, Sound.ENTITY_ENDERMAN_TELEPORT, 1, 1.2f);
        return true;
    }

    private boolean chuvaEstelar(Player pl) {
        RayTraceResult r = mirar(pl, 28);
        Location alvo = fim(pl, r, 28);
        pl.getWorld().playSound(pl.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1, 1.4f);
        for (int i = 0; i < 3; i++) {
            int idx = i;
            Bukkit.getScheduler().runTaskLater(p, () -> {
                if (!pl.isOnline() || alvo.getWorld() == null) return;
                double ox = idx == 0 ? 0 : (idx == 1 ? 1.8 : -1.8);
                double oz = idx == 0 ? 0 : (idx == 1 ? -1.4 : 1.4);
                Location impacto = alvo.clone().add(ox, 0, oz);
                Location topo = impacto.clone().add(0, 14, 0);
                for (double y = 0; y <= 14; y += 0.7) {
                    impacto.getWorld().spawnParticle(Particle.END_ROD, topo.clone().subtract(0, y, 0), 2, 0.08, 0.08, 0.08, 0.01);
                }
                impacto.getWorld().spawnParticle(Particle.FLASH, impacto.clone().add(0, 0.5, 0), 1, 0, 0, 0, 0, Color.AQUA);
                impacto.getWorld().spawnParticle(Particle.FIREWORK, impacto.clone().add(0, 0.5, 0), 22, 0.8, 0.4, 0.8, 0.08);
                impacto.getWorld().playSound(impacto, Sound.ENTITY_FIREWORK_ROCKET_BLAST, 1.1f, 1.3f);
                for (LivingEntity le : impacto.getNearbyLivingEntities(3.5)) {
                    if (le == pl || le instanceof ArmorStand || !p.pode(pl, le)) continue;
                    le.damage(6, pl);
                    le.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 80, 0));
                }
            }, i * 7L);
        }
        return true;
    }

    private boolean bencaoCeleste(Player pl) {
        pl.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 240, 1));
        pl.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 240, 0));
        pl.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 240, 0));
        pl.removePotionEffect(PotionEffectType.POISON);
        pl.removePotionEffect(PotionEffectType.WITHER);
        pl.removePotionEffect(PotionEffectType.WEAKNESS);
        pl.removePotionEffect(PotionEffectType.SLOWNESS);
        pl.getWorld().spawnParticle(Particle.END_ROD, pl.getLocation().add(0, 1.1, 0), 35, 0.7, 0.8, 0.7, 0.08);
        pl.getWorld().playSound(pl.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 0.9f, 1.6f);
        Avisos.enviar(pl, Component.text("✦ Bênção das Estrelas ativada!", NamedTextColor.AQUA));
        return true;
    }

    private boolean retornoEstelar(Player pl) {
        Location destino = pl.getRespawnLocation();
        if (destino == null || destino.getWorld() == null) destino = Bukkit.getWorlds().get(0).getSpawnLocation();
        Location origem = pl.getLocation();
        origem.getWorld().spawnParticle(Particle.END_ROD, origem.clone().add(0, 1, 0), 40, 0.5, 0.9, 0.5, 0.08);
        origem.getWorld().playSound(origem, Sound.BLOCK_PORTAL_TRAVEL, 0.5f, 1.6f);
        if (pl.getVehicle() != null) pl.leaveVehicle();
        pl.teleport(destino);
        pl.setFallDistance(0);
        destino.getWorld().spawnParticle(Particle.END_ROD, destino.clone().add(0, 1, 0), 40, 0.5, 0.9, 0.5, 0.08);
        destino.getWorld().playSound(destino, Sound.ENTITY_ENDERMAN_TELEPORT, 1, 1.4f);
        Avisos.enviar(pl, Component.text("✦ Retorno Estelar concluído!", NamedTextColor.AQUA));
        return true;
    }

    @EventHandler(ignoreCancelled = true)
    public void queda(EntityDamageEvent e) {
        if (e.getCause() != EntityDamageEvent.DamageCause.FALL) return;
        Long ate = semQueda.get(e.getEntity().getUniqueId());
        if (ate != null && ate > System.currentTimeMillis()) { e.setCancelled(true); semQueda.remove(e.getEntity().getUniqueId()); }
    }

    // ------------------------------------------------------------ armas novas
    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    public void golpe(EntityDamageByEntityEvent e) {
        if (!(e.getDamager() instanceof Player pl) || !(e.getEntity() instanceof LivingEntity alvo)) return;
        if (e.getCause() != EntityDamageEvent.DamageCause.ENTITY_ATTACK) return;
        String id = p.itens.id(pl.getInventory().getItemInMainHand());
        if (id == null) return;
        switch (id) {
            case "adaga" -> {
                Vector olhar = alvo.getLocation().getDirection().setY(0), deMim = alvo.getLocation().toVector().subtract(pl.getLocation().toVector()).setY(0);
                if (olhar.lengthSquared() > 0 && deMim.lengthSquared() > 0 && olhar.normalize().dot(deMim.normalize()) > 0.5) {
                    e.setDamage(e.getDamage() * 2);
                    pl.getWorld().spawnParticle(Particle.CRIT, alvo.getLocation().add(0, 1, 0), 12, 0.3, 0.4, 0.3, 0.1);
                    Avisos.enviar(pl, Component.text("Golpe pelas costas!", NamedTextColor.GOLD));
                }
            }
            case "martelo_guerra" -> {
                if (pl.getAttackCooldown() < 0.9f) return;
                alvo.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 40, 3));
                alvo.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, 60, 0));
                if (alvo instanceof Player outro && outro.isBlocking()) outro.setCooldown(Material.SHIELD, 100);
                pl.getWorld().spawnParticle(Particle.BLOCK, alvo.getLocation(), 25, 0.4, 0.1, 0.4, alvo.getLocation().subtract(0, 0.2, 0).getBlock().getBlockData());
                pl.getWorld().playSound(alvo.getLocation(), Sound.ENTITY_IRON_GOLEM_ATTACK, 1, 0.7f);
            }
            case "foice" -> {
                if (pl.getAttackCooldown() < 0.9f || !golpeFoice.add(pl.getUniqueId())) return;
                try {
                    double d = e.getDamage() * 0.6;
                    for (LivingEntity o : alvo.getLocation().getNearbyLivingEntities(2.5)) {
                        if (o == pl || o == alvo || o instanceof ArmorStand || o.getVehicle() == pl || !p.pode(pl, o)) continue;
                        o.damage(d, pl);
                    }
                    pl.getWorld().spawnParticle(Particle.SWEEP_ATTACK, alvo.getLocation().add(0, 1, 0), 3, 0.8, 0.1, 0.8);
                } finally { golpeFoice.remove(pl.getUniqueId()); }
            }
            case "espada_celeste" -> {
                alvo.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, 80, 0));
                if (pl.getAttackCooldown() >= 0.85f) {
                    boolean noite = EventosMundo.noite(pl.getWorld());
                    double bonus = (noite || alvo instanceof Monster) ? 4.0 : 2.0;
                    e.setDamage(e.getDamage() + bonus);
                    pl.getWorld().spawnParticle(Particle.END_ROD, alvo.getLocation().add(0, 1.1, 0), 14, 0.4, 0.5, 0.4, 0.08);
                    pl.getWorld().playSound(alvo.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.8f, 1.7f);
                }
            }
            default -> {}
        }
    }
}
