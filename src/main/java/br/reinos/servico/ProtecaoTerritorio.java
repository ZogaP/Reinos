package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import java.util.List;
import java.util.Objects;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.hanging.HangingBreakEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.projectiles.ProjectileSource;

/**
 * Fecha os caminhos de mexer no território alheio que não passam por quebrar/colocar bloco
 * (ReinosPlugin.quebrar/colocar/abrir): explosões, baldes, fogo, pistões, molduras, suportes de armadura
 * e animais de criação. A regra é a mesma de {@code podeMexer}: quem é do reino, aliado ou casado com
 * um membro pode; os outros não, nem em guerra. Fora de território tudo segue o vanilla.
 */
public final class ProtecaoTerritorio implements Listener {
    private static final NamespacedKey CRIATURA_MUNDO = Objects.requireNonNull(NamespacedKey.fromString("reinosmundo:tipo"));
    private final ReinosPlugin p;

    public ProtecaoTerritorio(ReinosPlugin p) { this.p = p; }

    private Dados.Reino dono(Location l) {
        return p.reinos.reinoEm(l.getWorld().getName(), l.getBlockX(), l.getBlockZ());
    }

    private boolean pode(Player pl, Location l) {
        if (pl.hasPermission("reinos.admin.territorio")) return true;
        if (p.noSpawnProtegido(l)) return false;
        return p.reinos.temAcesso(pl.getUniqueId(), dono(l));
    }

    private boolean areaProtegida(Location l) {
        return p.noSpawnProtegido(l) || dono(l) != null;
    }

    private boolean ligado(String chave) {
        return p.getConfig().getBoolean("protecao." + chave, true);
    }

    private static void avisar(Player pl, String msg) {
        pl.sendActionBar(Component.text(msg, NamedTextColor.RED));
    }

    /** Jogador por trás de uma entidade: o próprio, o atirador do projétil ou quem acendeu a TNT. */
    static Player responsavel(Entity e) {
        if (e instanceof Player pl) return pl;
        if (e instanceof Projectile pr) {
            ProjectileSource s = pr.getShooter();
            return s instanceof Player pl ? pl : null;
        }
        if (e instanceof TNTPrimed t) {
            Entity s = t.getSource();
            return s == null || s == e ? null : responsavel(s);
        }
        return null;
    }

    // ================================================================ explosões

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void explosao(EntityExplodeEvent e) {
        if (!ligado("explosoes")) return;
        filtrar(e.blockList(), responsavel(e.getEntity()));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void explosaoBloco(BlockExplodeEvent e) {
        if (!ligado("explosoes")) return;
        filtrar(e.blockList(), null);   // cama no Nether, âncora de renascimento
    }

    /** Tira da lista os blocos de território onde o responsável não pode mexer. Sem responsável (creeper, TNT por redstone), protege todo território. */
    private void filtrar(List<Block> blocos, Player quem) {
        blocos.removeIf(b -> {
            Location l = b.getLocation();
            if (!areaProtegida(l)) return false;
            return quem == null || !pode(quem, l);
        });
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void mobMexe(EntityChangeBlockEvent e) {
        if (!ligado("explosoes")) return;
        // enderman pegando bloco, zumbi quebrando porta, wither, ravager, traça
        if (!(e.getEntity() instanceof Monster) && !(e.getEntity() instanceof Wither) && !(e.getEntity() instanceof EnderDragon)) return;
        if (areaProtegida(e.getBlock().getLocation())) e.setCancelled(true);
    }

    // ================================================================ baldes

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void despejar(PlayerBucketEmptyEvent e) {
        if (!ligado("baldes") || pode(e.getPlayer(), e.getBlock().getLocation())) return;
        e.setCancelled(true);
        avisar(e.getPlayer(), "Território de outro reino: o balde não pode ser usado aqui.");
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void encher(PlayerBucketFillEvent e) {
        if (!ligado("baldes") || pode(e.getPlayer(), e.getBlock().getLocation())) return;
        e.setCancelled(true);
        avisar(e.getPlayer(), "Território de outro reino: o balde não pode ser usado aqui.");
    }

    // ================================================================ fogo

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void acender(BlockIgniteEvent e) {
        if (!ligado("fogo")) return;
        Location l = e.getBlock().getLocation();
        Player quem = e.getPlayer() != null ? e.getPlayer() : e.getIgnitingEntity() == null ? null : responsavel(e.getIgnitingEntity());
        if (quem != null) {
            if (!pode(quem, l)) {
                e.setCancelled(true);
                avisar(quem, "Território de outro reino: não dá para pôr fogo aqui.");
            }
            return;
        }
        switch (e.getCause()) {
            case SPREAD, LAVA, LIGHTNING, FIREBALL -> { if (areaProtegida(l)) e.setCancelled(true); }
            default -> { }
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void queimar(BlockBurnEvent e) {
        if (ligado("fogo") && areaProtegida(e.getBlock().getLocation())) e.setCancelled(true);
    }

    // ================================================================ pistões

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void empurrar(BlockPistonExtendEvent e) {
        if (ligado("pistoes") && cruzaFronteira(e.getBlock(), e.getBlocks(), e.getDirection())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void puxar(BlockPistonRetractEvent e) {
        if (ligado("pistoes") && cruzaFronteira(e.getBlock(), e.getBlocks(), e.getDirection())) e.setCancelled(true);
    }

    /** Pistão só move blocos dentro do mesmo território dele (ou entre terras sem dono). */
    private boolean cruzaFronteira(Block pistao, List<Block> movidos, BlockFace dir) {
        Dados.Reino aqui = dono(pistao.getLocation());
        boolean spawnAqui = p.noSpawnProtegido(pistao.getLocation());
        Block cabeca = pistao.getRelative(dir);
        if (dono(cabeca.getLocation()) != aqui || p.noSpawnProtegido(cabeca.getLocation()) != spawnAqui) return true;
        for (Block b : movidos) {
            if (dono(b.getLocation()) != aqui || dono(b.getRelative(dir).getLocation()) != aqui
                    || p.noSpawnProtegido(b.getLocation()) != spawnAqui || p.noSpawnProtegido(b.getRelative(dir).getLocation()) != spawnAqui) return true;
        }
        return false;
    }

    // ================================================================ molduras, suportes e animais

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void arrancar(HangingBreakByEntityEvent e) {
        if (!ligado("entidades")) return;
        Player quem = e.getRemover() == null ? null : responsavel(e.getRemover());
        if (quem != null && !pode(quem, e.getEntity().getLocation())) {
            e.setCancelled(true);
            avisar(quem, "Território de outro reino.");
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void arrancarExplosao(HangingBreakEvent e) {
        if (ligado("explosoes") && e.getCause() == HangingBreakEvent.RemoveCause.EXPLOSION && areaProtegida(e.getEntity().getLocation())) {
            e.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void mexerEntidade(PlayerInteractEntityEvent e) {
        if (!ligado("entidades")) return;
        Entity alvo = e.getRightClicked();
        if (!(alvo instanceof ItemFrame) && !(alvo instanceof ArmorStand)) return;
        if (!pode(e.getPlayer(), alvo.getLocation())) {
            e.setCancelled(true);
            avisar(e.getPlayer(), "Território de outro reino.");
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void suporte(PlayerArmorStandManipulateEvent e) {
        if (ligado("entidades") && !pode(e.getPlayer(), e.getRightClicked().getLocation())) {
            e.setCancelled(true);
            avisar(e.getPlayer(), "Território de outro reino.");
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void ferir(EntityDamageByEntityEvent e) {
        if (!ligado("entidades") || !protegida(e.getEntity())) return;
        Player quem = responsavel(e.getDamager());
        if (quem != null && !pode(quem, e.getEntity().getLocation())) {
            e.setCancelled(true);
            avisar(quem, "Território de outro reino.");
        }
    }

    /** Moldura, suporte, animal de criação ou animal domesticado. Criaturas do REINOS Mundo ficam de fora. */
    static boolean protegida(Entity e) {
        if (e instanceof ItemFrame || e instanceof ArmorStand) return true;
        if (e.getPersistentDataContainer().has(CRIATURA_MUNDO, PersistentDataType.STRING)) return false;
        if (e instanceof Tameable t && t.isTamed()) return true;
        return e instanceof Cow || e instanceof Sheep || e instanceof Pig || e instanceof Chicken
            || e instanceof Goat || e instanceof Rabbit || e instanceof Bee || e instanceof Llama;
    }
}
