package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Raca;
import java.util.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

/** Passiva da Fada: voo baixo (até 3 blocos do chão) com pulo duplo, sem poder atacar enquanto voa. */
public final class VooFada implements Listener {
    private static final double ALTURA_MAXIMA = 3.0;
    private static final double ALTURA_DECOLAGEM = 3.5;
    private static final double ALTURA_CORTAR = 4.6;
    private static final float VELOCIDADE_VOO = 0.055f;

    private final ReinosPlugin p;
    private final Map<UUID, Float> voando = new HashMap<>();
    private final Set<UUID> comPermissao = new HashSet<>();
    private final Map<UUID, Long> ultimoAviso = new HashMap<>();

    public VooFada(ReinosPlugin p) {
        this.p = p;
    }

    public boolean voando(Player pl) {
        if (pl == null || criativo(pl)) return false;
        return voando.containsKey(pl.getUniqueId()) && pl.isFlying();
    }

    public void avisarSemAtaque(Player pl) {
        long agora = System.currentTimeMillis();
        long ant = ultimoAviso.getOrDefault(pl.getUniqueId(), 0L);
        if (agora - ant < 900L) return;
        ultimoAviso.put(pl.getUniqueId(), agora);
        pl.sendActionBar(Component.text("✦ Fada não pode atacar enquanto voa! Pouse para lutar.", NamedTextColor.LIGHT_PURPLE));
    }

    private boolean criativo(Player pl) {
        return pl.getGameMode() == GameMode.CREATIVE || pl.getGameMode() == GameMode.SPECTATOR;
    }

    private boolean ehFada(Player pl) {
        var j = p.armazem.jogadores.get(pl.getUniqueId());
        return j != null && j.raca == Raca.FADA;
    }

    private boolean naAgua(Player pl) {
        if (pl.isInWater() || pl.isSwimming()) return true;
        Material pes = pl.getLocation().getBlock().getType();
        Material olhos = pl.getEyeLocation().getBlock().getType();
        return pes == Material.WATER || olhos == Material.WATER;
    }

    private boolean permitido(Player pl) {
        return ehFada(pl) && p.aventura.jogando(pl) && !pl.isDead() && !pl.isInsideVehicle() && !naAgua(pl);
    }

    /** Distância vertical até o bloco sólido ou superfície líquida abaixo da Fada (até 6 blocos). */
    public static double alturaDoChao(Location l) {
        World w = l.getWorld();
        if (w == null) return 99.0;
        int bx = l.getBlockX();
        int bz = l.getBlockZ();
        int yInicio = l.getBlockY();
        int yMin = Math.max(w.getMinHeight(), yInicio - 6);
        for (int y = yInicio; y >= yMin; y--) {
            Block b = w.getBlockAt(bx, y, bz);
            if (!b.isPassable() || b.getType().isSolid() || b.isLiquid()) {
                double topo = y + 1.0;
                return Math.max(0.0, l.getY() - topo);
            }
        }
        return 99.0;
    }

    private void iniciarVoo(Player pl, boolean forcarFlying) {
        UUID id = pl.getUniqueId();
        voando.putIfAbsent(id, pl.getFlySpeed());
        comPermissao.add(id);
        if (!pl.getAllowFlight()) pl.setAllowFlight(true);
        pl.setFlySpeed(VELOCIDADE_VOO);
        if (forcarFlying && !pl.isFlying()) pl.setFlying(true);
        pl.getWorld().playSound(pl.getLocation(), Sound.ENTITY_ALLAY_AMBIENT_WITHOUT_ITEM, 0.5f, 1.8f);
        pl.sendActionBar(Component.text("✦ Asas da Fada (máx. 3 blocos · sem ataques no ar)", NamedTextColor.LIGHT_PURPLE));
    }

    private void encerrarVoo(Player pl, boolean revogarPermissao) {
        UUID id = pl.getUniqueId();
        Float velOrig = voando.remove(id);
        if (velOrig != null) {
            pl.setFlySpeed(Math.max(-1f, Math.min(1f, velOrig)));
        }
        if (!criativo(pl)) {
            if (pl.isFlying()) pl.setFlying(false);
            if (revogarPermissao) {
                comPermissao.remove(id);
                // Só revoga allowFlight se não for Vampiro com permissão controlada pelo FormaMorcego
                var j = p.armazem.jogadores.get(id);
                if (j == null || j.raca != Raca.VAMPIRO) {
                    pl.setAllowFlight(false);
                }
            }
            if (!pl.isOnGround() && ehFada(pl)) {
                pl.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 80, 0, true, false, true));
            }
        }
    }

    public void tique() {
        for (Player pl : Bukkit.getOnlinePlayers()) {
            UUID id = pl.getUniqueId();
            if (criativo(pl)) {
                voando.remove(id);
                comPermissao.remove(id);
                continue;
            }
            if (!ehFada(pl)) {
                if (voando.containsKey(id) || comPermissao.contains(id)) {
                    encerrarVoo(pl, true);
                }
                continue;
            }
            boolean ok = permitido(pl);
            if (!ok) {
                if (voando.containsKey(id) || comPermissao.contains(id) || pl.getAllowFlight()) {
                    encerrarVoo(pl, true);
                }
                continue;
            }
            if (!pl.getAllowFlight()) {
                pl.setAllowFlight(true);
            }
            comPermissao.add(id);

            if (voando.containsKey(id)) {
                if (!pl.isFlying()) {
                    encerrarVoo(pl, false);
                    continue;
                }
                double alt = alturaDoChao(pl.getLocation());
                if (alt > ALTURA_CORTAR) {
                    encerrarVoo(pl, false);
                    pl.sendActionBar(Component.text("✦ Muito alto! Planando suavemente...", NamedTextColor.LIGHT_PURPLE));
                } else if (alt > ALTURA_MAXIMA + 0.1) {
                    Vector v = pl.getVelocity();
                    double queda = alt > ALTURA_MAXIMA + 0.45 ? -0.35 : -0.22;
                    if (v.getY() > queda) {
                        pl.setVelocity(new Vector(v.getX(), queda, v.getZ()));
                    }
                }
            } else if (pl.isFlying()) {
                // Caso tenha entrado em voo diretamente
                iniciarVoo(pl, false);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void pularDuplo(PlayerToggleFlightEvent e) {
        Player pl = e.getPlayer();
        if (criativo(pl) || !ehFada(pl)) return;
        if (e.isFlying()) {
            if (!permitido(pl)) {
                e.setCancelled(true);
                encerrarVoo(pl, true);
                return;
            }
            double alt = alturaDoChao(pl.getLocation());
            if (alt > ALTURA_DECOLAGEM) {
                e.setCancelled(true);
                pl.sendActionBar(Component.text("✦ Aproxime-se do chão para voar (máx. 3 blocos).", NamedTextColor.LIGHT_PURPLE));
                return;
            }
            // NÃO cancelar o evento: o Paper precisa confirmar abilities.flying = true no cliente!
            iniciarVoo(pl, false);
        } else {
            if (voando.containsKey(pl.getUniqueId())) {
                // NÃO cancelar o evento: deixa o cliente/Paper encerrar o voo suavemente
                encerrarVoo(pl, false);
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void bloquearDano(EntityDamageByEntityEvent e) {
        Player atacante = null;
        if (e.getDamager() instanceof Player pl) {
            atacante = pl;
        } else if (e.getDamager() instanceof Projectile proj && proj.getShooter() instanceof Player pl) {
            atacante = pl;
        }
        if (atacante != null && voando(atacante)) {
            e.setCancelled(true);
            avisarSemAtaque(atacante);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void bloquearArco(EntityShootBowEvent e) {
        if (e.getEntity() instanceof Player pl && voando(pl)) {
            e.setCancelled(true);
            avisarSemAtaque(pl);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void bloquearProjetil(ProjectileLaunchEvent e) {
        Projectile proj = e.getEntity();
        if (proj instanceof EnderPearl) return;
        if (proj.getShooter() instanceof Player pl && voando(pl)) {
            e.setCancelled(true);
            avisarSemAtaque(pl);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void entrou(PlayerJoinEvent e) {
        Player pl = e.getPlayer();
        if (!criativo(pl) && pl.getFlySpeed() == VELOCIDADE_VOO) {
            pl.setFlySpeed(0.1f);
        }
    }

    @EventHandler
    public void saiu(PlayerQuitEvent e) {
        encerrarVoo(e.getPlayer(), true);
        ultimoAviso.remove(e.getPlayer().getUniqueId());
    }

    @EventHandler
    public void morreu(PlayerDeathEvent e) {
        encerrarVoo(e.getEntity(), true);
    }

    @EventHandler
    public void mudouModo(PlayerGameModeChangeEvent e) {
        if (e.getNewGameMode() == GameMode.CREATIVE || e.getNewGameMode() == GameMode.SPECTATOR) {
            UUID id = e.getPlayer().getUniqueId();
            Float velOrig = voando.remove(id);
            if (velOrig != null) e.getPlayer().setFlySpeed(Math.max(-1f, Math.min(1f, velOrig)));
            comPermissao.remove(id);
        }
    }

    public void limpar() {
        for (Player pl : Bukkit.getOnlinePlayers()) {
            if (voando.containsKey(pl.getUniqueId()) || comPermissao.contains(pl.getUniqueId())) {
                encerrarVoo(pl, true);
            }
        }
        voando.clear();
        comPermissao.clear();
        ultimoAviso.clear();
    }
}
