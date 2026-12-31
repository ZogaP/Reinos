package br.reinos.mundo;

import com.destroystokyo.paper.entity.ai.GoalKey;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

/**
 * Criatura = mob vanilla invisível (corpo, colisão, IA, som) + ItemDisplay com o modelo 3D do pack que o segue.
 * O mob é salvo no mundo com a marca "tipo"; o modelo não é salvo e é recriado quando o mob carrega.
 */
public final class Criaturas implements Listener {
    private static final GoalKey<Parrot> META_OMBRO = GoalKey.of(Parrot.class, NamespacedKey.minecraft("land_on_owners_shoulder"));
    private final MundoPlugin p;
    final NamespacedKey kTipo, kDono, kRoubo, kAcordado, kTosquia, kVirar;
    private final Map<UUID, Vivo> vivos = new HashMap<>();
    private final Map<UUID, Long> semQueda = new HashMap<>();
    private final Map<UUID, BossBar> barras = new HashMap<>();
    private long tique;

    static final class Vivo {
        LivingEntity base; final String tipo; final JsonObject d; ItemDisplay modelo; String modeloAtual; float escala; Esqueleto esq;
        Vivo(LivingEntity base, String tipo, JsonObject d) { this.base = base; this.tipo = tipo; this.d = d; }
        boolean tem(String especial) { return Catalogo.lista(d, "especial").stream().anyMatch(s -> s.equals(especial) || s.startsWith(especial + ":")); }
        String param(String especial) {
            for (String s : Catalogo.lista(d, "especial")) if (s.startsWith(especial + ":")) return s.substring(especial.length() + 1);
            return null;
        }
    }

    public Criaturas(MundoPlugin p) {
        this.p = p;
        kTipo = new NamespacedKey(p, "tipo"); kDono = new NamespacedKey(p, "dono"); kRoubo = new NamespacedKey(p, "roubo");
        kAcordado = new NamespacedKey(p, "acordado"); kTosquia = new NamespacedKey(p, "tosquia"); kVirar = new NamespacedKey(p, "virar");
    }

    public String tipo(Entity e) { return e == null ? null : e.getPersistentDataContainer().get(kTipo, PersistentDataType.STRING); }
    public int vivos() { return vivos.size(); }
    public Collection<Vivo> todos() { return vivos.values(); }

    // ------------------------------------------------------------ criar
    public LivingEntity invocar(String tipo, Location loc) {
        JsonObject d = p.catalogo.criaturas.get(tipo);
        if (d == null) throw new IllegalArgumentException("criatura desconhecida: " + tipo);
        EntityType et = EntityType.valueOf(Catalogo.txt(d, "base", "ZOMBIE"));
        @SuppressWarnings("unchecked") Class<? extends LivingEntity> cls = (Class<? extends LivingEntity>) et.getEntityClass();
        LivingEntity e = loc.getWorld().spawn(loc, cls, CreatureSpawnEvent.SpawnReason.CUSTOM, x -> preparar(x, tipo, d));
        anexar(e);
        return e;
    }

    private void preparar(LivingEntity e, String tipo, JsonObject d) {
        e.getPersistentDataContainer().set(kTipo, PersistentDataType.STRING, tipo);
        e.setInvisible(true);
        e.setCanPickupItems(false);
        if (e.getEquipment() != null) e.getEquipment().clear();
        atributo(e, Attribute.MAX_HEALTH, Catalogo.num(d, "vida", 20));
        e.setHealth(Catalogo.num(d, "vida", 20));
        atributo(e, Attribute.SCALE, Catalogo.num(d, "escala_base", 1));
        if (d.has("dano")) atributo(e, Attribute.ATTACK_DAMAGE, Catalogo.num(d, "dano", 3));
        if (d.has("velocidade")) atributo(e, Attribute.MOVEMENT_SPEED, Catalogo.num(d, "velocidade", 0.25));
        String comp = Catalogo.txt(d, "comportamento", "passivo");
        e.setRemoveWhenFarAway(comp.equals("hostil"));
        if (e instanceof Zombie z) {
            z.setShouldBurnInDay(false);
            z.setAdult();
            Attribute ref = Registry.ATTRIBUTE.get(NamespacedKey.minecraft("spawn_reinforcements"));
            if (ref != null) atributo(z, ref, 0);
        }
        if (e instanceof Ageable a) { a.setAdult(); a.setAgeLock(true); }
        if (e instanceof AbstractHorse h) { h.setTamed(false); h.getInventory().setSaddle(null); }
        if (e instanceof Parrot pt) { pt.setTamed(false); pt.setSitting(false); impedirPousarOmbro(pt); }
        if (e instanceof Hoglin hg) hg.setImmuneToZombification(true);
        if (e instanceof Evoker ev) ev.setPatrolLeader(false);
        if (tipo.equals("grifo")) atributo(e, Attribute.FALL_DAMAGE_MULTIPLIER, 0);
        List<String> esp = Catalogo.lista(d, "especial");
        if (esp.contains("imune_fogo")) { e.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, PotionEffect.INFINITE_DURATION, 0, false, false)); e.setVisualFire(false); }
        if (esp.contains("salto_alto")) atributo(e, Attribute.STEP_HEIGHT, 1.6);
        if (e instanceof Vex vx) { vx.setLimitedLifetime(false); vx.setCharging(false); }
        if (e instanceof Fox fx) fx.setFoxType(Fox.Type.SNOW);
        if (esp.contains("mini_chefe") || Catalogo.txt(d, "comportamento", "").equals("chefe")) e.setRemoveWhenFarAway(false);
        if (tipo.equals("mimic")) { e.setSilent(true); if (e instanceof Mob m) m.setAware(false); }
        if (Catalogo.lista(d, "especial").contains("barra_chefe")) e.setRemoveWhenFarAway(false);
    }

    private static void atributo(LivingEntity e, Attribute a, double v) {
        AttributeInstance i = e.getAttribute(a);
        if (i != null) i.setBaseValue(v);
    }

    /** Cria o modelo que segue o mob (chamado ao invocar e sempre que o mob carrega de novo). */
    void anexar(LivingEntity e) {
        String tipo = tipo(e);
        JsonObject d = tipo == null ? null : p.catalogo.criaturas.get(tipo);
        if (d == null) return;
        Vivo velho = vivos.get(e.getUniqueId());
        if (velho != null) {
            // o mesmo mob recarregado (chunk saiu e voltou): o Paper cria outro objeto com o mesmo UUID
            if (velho.base != e) {
                velho.base = e;
                if (velho.esq != null) { if (!velho.esq.valido()) velho.esq.criar(e); }
                else if (velho.modelo == null || !velho.modelo.isValid()) trocarModelo(velho, velho.modeloAtual == null ? tipo : velho.modeloAtual);
            }
            return;
        }
        Vivo v = new Vivo(e, tipo, d);
        v.escala = (float) Catalogo.num(d, "escala", 1);
        impedirPousarOmbro(e);
        vivos.put(e.getUniqueId(), v);
        if (d.has("ossos")) {
            boolean voa = v.tem("voa") || e instanceof Bat || e instanceof Parrot || e instanceof Vex || e instanceof Phantom;
            v.esq = new Esqueleto(p, Catalogo.txt(d, "rig", tipo), d.getAsJsonArray("ossos"), v.escala, v.tem("luz"), voa);
            v.esq.criar(e);
            return;
        }
        boolean acordado = e.getPersistentDataContainer().has(kAcordado);
        trocarModelo(v, acordado && d.has("acordado") && d.get("acordado").getAsBoolean() ? tipo + "_acordado" : tipo);
    }

    void trocarModelo(Vivo v, String modelo) {
        if (v.modelo == null || !v.modelo.isValid()) {
            v.modelo = v.base.getWorld().spawn(v.base.getLocation(), ItemDisplay.class, disp -> {
                disp.setPersistent(false);
                disp.setTeleportDuration(2);
                disp.setInterpolationDuration(2);
                disp.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
                disp.setViewRange(1.2f);
                disp.setShadowRadius(0.4f * v.escala);
                disp.setShadowStrength(0.7f);
                if (v.tem("luz")) disp.setBrightness(new Display.Brightness(15, 15));
            });
        }
        ItemStack it = ItemStack.of(Material.PAPER);
        it.setData(DataComponentTypes.ITEM_MODEL, Key.key(MundoPlugin.NS, "criatura_" + modelo));
        v.modelo.setItemStack(it);
        v.modeloAtual = modelo;
        pose(v, 0);
    }

    private void pose(Vivo v, float sobe) {
        float s = v.escala;
        float giro = (float) Math.toRadians(p.getConfig().getDouble("criaturas.girar-modelo", 180));
        v.modelo.setTransformation(new Transformation(new Vector3f(0, 0.5f * s + sobe, 0), new AxisAngle4f(giro, 0, 1, 0),
                new Vector3f(s, s, s), new AxisAngle4f()));
    }

    // ------------------------------------------------------------ laço por tique
    public void tique() {
        tique++;
        Iterator<Vivo> it = vivos.values().iterator();
        while (it.hasNext()) {
            Vivo v = it.next();
            if (!v.base.isValid() && !v.base.isDead() && Bukkit.getEntity(v.base.getUniqueId()) instanceof LivingEntity novo && novo.isValid()) v.base = novo;
            if (!v.base.isValid()) {
                if (v.modelo != null) v.modelo.remove();
                if (v.esq != null) v.esq.remover();
                BossBar b = barras.remove(v.base.getUniqueId());
                if (b != null) for (Player pl : Bukkit.getOnlinePlayers()) pl.hideBossBar(b);
                it.remove();
                continue;
            }
            if (v.esq != null) {
                if (!v.esq.valido()) { v.esq.criar(v.base); continue; }
                boolean perto = false;
                for (Player pl : v.base.getWorld().getPlayers()) if (pl.getLocation().distanceSquared(v.base.getLocation()) < 56 * 56) { perto = true; break; }
                boolean parado = (v.tem("estatua_de_dia") && v.base.isInvulnerable()) || (v.base instanceof Sittable s && s.isSitting());
                v.esq.tique(v.base, tique, perto, parado);
                if (tique % 40 == 0) comportamento(v);
                continue;
            }
            if (v.modelo == null || !v.modelo.isValid()) { trocarModelo(v, v.modeloAtual == null ? v.tipo : v.modeloAtual); continue; }
            Location l = v.base.getLocation();
            l.setYaw(v.base.getBodyYaw());
            l.setPitch(0);
            v.modelo.teleport(l);
            if (tique % 4 == 0) {
                double vel = v.base.getVelocity().clone().setY(0).length();
                boolean voa = v.base instanceof Bat || (v.tem("voa") && !v.base.isOnGround());
                float sobe = voa ? (float) (Math.sin(tique / 5.0) * 0.08) : vel > 0.03 ? (float) Math.abs(Math.sin(tique / 2.0) * 0.06 * v.escala) : 0;
                v.modelo.setInterpolationDelay(0);
                pose(v, sobe);
            }
            if (tique % 40 == 0) comportamento(v);
        }
        montarias();
    }

    private void comportamento(Vivo v) {
        World w = v.base.getWorld();
        boolean noite = w.getTime() > 13000 && w.getTime() < 23000;
        if (v.tem("estatua_de_dia") && v.base instanceof Mob m) {
            boolean estatua = !noite && w.getEnvironment() == World.Environment.NORMAL && v.base.getLocation().getBlock().getLightFromSky() > 10;
            m.setAware(!estatua);
            v.base.setInvulnerable(estatua);
        }
        if (v.tem("uiva") && noite && ThreadLocalRandom.current().nextInt(30) == 0)
            w.playSound(v.base.getLocation(), Sound.ENTITY_WOLF_ANGRY_AMBIENT, SoundCategory.NEUTRAL, 2.5f, 0.5f);
        if (v.tem("brilho_noturno") && noite) w.spawnParticle(Particle.END_ROD, v.base.getLocation().add(0, 1.9 * v.escala, 0), 2, 0.3, 0.2, 0.3, 0);
        if (v.tem("foge") && !v.base.getPersistentDataContainer().has(kDono) && v.base instanceof Mob mf) {
            String domarMat = v.param("domavel");
            Material matDoma = domarMat != null ? Material.matchMaterial(domarMat) : null;
            Player assustador = null;
            double menor = Double.MAX_VALUE;
            for (Player pl : v.base.getLocation().getNearbyPlayers(7)) {
                if (pl.getGameMode() != GameMode.SURVIVAL && pl.getGameMode() != GameMode.ADVENTURE) continue;
                if (matDoma != null && (pl.getInventory().getItemInMainHand().getType() == matDoma || pl.getInventory().getItemInOffHand().getType() == matDoma)) continue;
                double dist = pl.getLocation().distanceSquared(v.base.getLocation());
                if (dist < menor) { menor = dist; assustador = pl; }
            }
            if (assustador != null) {
                Vector fuga = v.base.getLocation().toVector().subtract(assustador.getLocation().toVector()).setY(0);
                if (fuga.lengthSquared() > 0.01) mf.getPathfinder().moveTo(v.base.getLocation().add(fuga.normalize().multiply(9)), 1.35);
            }
        }
        if (v.tem("luz")) w.spawnParticle(Particle.GLOW, v.base.getLocation().add(0, 0.3, 0), 1, 0.1, 0.1, 0.1, 0);
        if (v.tem("barra_chefe")) chefe(v);
        if (v.tem("cacador") && v.base instanceof Mob mc && mc.getTarget() == null)
            for (Player pl : v.base.getLocation().getNearbyPlayers(24)) if (pl.getGameMode() == GameMode.SURVIVAL || pl.getGameMode() == GameMode.ADVENTURE) { mc.setTarget(pl); break; }
        if (v.tem("rouba_item") && v.base.getPersistentDataContainer().has(kRoubo) && v.base instanceof Mob m) {
            m.setTarget(null);
            Player perto = null;
            for (Player pl : v.base.getLocation().getNearbyPlayers(12)) perto = pl;
            if (perto != null) {
                Vector fuga = v.base.getLocation().toVector().subtract(perto.getLocation().toVector()).setY(0);
                if (fuga.lengthSquared() > 0.01) m.getPathfinder().moveTo(v.base.getLocation().add(fuga.normalize().multiply(10)), 1.6);
            }
        }
    }

    // ------------------------------------------------------------ chefe
    private void chefe(Vivo v) {
        LivingEntity b = v.base;
        BossBar bar = barras.computeIfAbsent(b.getUniqueId(), u -> BossBar.bossBar(Component.text(Catalogo.txt(v.d, "nome", v.tipo), NamedTextColor.DARK_GREEN),
                1f, BossBar.Color.GREEN, BossBar.Overlay.NOTCHED_10));
        double max = b.getAttribute(Attribute.MAX_HEALTH).getValue();
        bar.progress((float) Math.max(0, Math.min(1, b.getHealth() / max)));
        Set<Player> perto = new HashSet<>(b.getLocation().getNearbyPlayers(48));
        for (Player pl : Bukkit.getOnlinePlayers()) { if (perto.contains(pl)) pl.showBossBar(bar); else pl.hideBossBar(bar); }
        if (perto.isEmpty() || !(b instanceof Mob m)) return;
        ThreadLocalRandom r = ThreadLocalRandom.current();
        if (v.tem("invoca_mortos") && tique % 240 == 0) {
            long mortos = b.getLocation().getNearbyEntitiesByType(Skeleton.class, 20).size();
            for (int i = 0; i < 2 && mortos < 6; i++, mortos++) {
                Location l = b.getLocation().add(r.nextDouble(-4, 4), 0, r.nextDouble(-4, 4));
                l.setY(l.getWorld().getHighestBlockYAt(l) + 1);
                b.getWorld().spawnParticle(Particle.SOUL, l, 20, 0.3, 0.5, 0.3, 0.02);
                b.getWorld().spawn(l, Skeleton.class, s -> { s.setTarget(perto.iterator().next()); s.setRemoveWhenFarAway(true); });
            }
            b.getWorld().playSound(b.getLocation(), Sound.ENTITY_WITHER_AMBIENT, 2f, 1.4f);
        }
        if (v.tem("teleporta") && tique % 320 == 0) {
            Location l = b.getLocation().add(r.nextDouble(-8, 8), 0, r.nextDouble(-8, 8));
            l.setY(l.getWorld().getHighestBlockYAt(l) + 1);
            b.getWorld().spawnParticle(Particle.REVERSE_PORTAL, b.getLocation().add(0, 1.5, 0), 60, 0.5, 1, 0.5, 0.05);
            b.teleport(l);
            b.getWorld().playSound(l, Sound.ENTITY_ENDERMAN_TELEPORT, 2f, 0.5f);
        }
        if (m.getTarget() == null) m.setTarget(perto.iterator().next());
        if (v.tem("pisao") && tique % 160 == 0) {
            List<Player> alvos = new ArrayList<>(b.getLocation().getNearbyPlayers(6));
            if (!alvos.isEmpty()) {
                b.getWorld().spawnParticle(Particle.BLOCK, b.getLocation(), 120, 3, 0.2, 3, b.getLocation().subtract(0, 0.5, 0).getBlock().getBlockData());
                b.getWorld().playSound(b.getLocation(), Sound.ENTITY_IRON_GOLEM_DAMAGE, 2f, 0.5f);
                b.getWorld().playSound(b.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 1f, 0.6f);
                for (Player pl : alvos) {
                    if (pl.getGameMode() == GameMode.CREATIVE || pl.getGameMode() == GameMode.SPECTATOR) continue;
                    pl.damage(6, b);
                    pl.setVelocity(pl.getLocation().toVector().subtract(b.getLocation().toVector()).setY(0).normalize().multiply(1.1).setY(0.7));
                }
            }
        }
    }

    // ------------------------------------------------------------ montarias
    private void montarias() {
        for (Player pl : Bukkit.getOnlinePlayers()) {
            Entity veic = pl.getVehicle();
            if (!(veic instanceof LivingEntity base)) continue;
            Vivo v = vivos.get(base.getUniqueId());
            if (v == null || !"montaria".equals(Catalogo.txt(v.d, "comportamento", ""))) continue;
            Input in = pl.getCurrentInput();
            double vel = Catalogo.num(v.d, "velocidade", 0.25) * (in.isSprint() ? 1.4 : 1.0) * 1.25;
            float yaw = pl.getLocation().getYaw();
            Vector frente = new Vector(-Math.sin(Math.toRadians(yaw)), 0, Math.cos(Math.toRadians(yaw)));
            Vector lado = new Vector(frente.getZ(), 0, -frente.getX());
            Vector mov = new Vector();
            if (in.isForward()) mov.add(frente);
            if (in.isBackward()) mov.subtract(frente.clone().multiply(0.5));
            if (in.isLeft()) mov.add(lado.clone().multiply(0.7));
            if (in.isRight()) mov.subtract(lado.clone().multiply(0.7));
            if (mov.lengthSquared() > 0) mov.normalize().multiply(vel);
            Vector atual = base.getVelocity();
            double vy = atual.getY();
            if (v.tem("voa")) {
                boolean noChao = base.isOnGround();
                base.setGravity(noChao && !in.isJump());
                if (in.isJump()) vy = 0.32;
                else if (!noChao) vy = in.isForward() ? Math.max(-0.4, -Math.sin(Math.toRadians(pl.getLocation().getPitch())) * vel) : -0.05;
                if (!noChao) mov.multiply(1.5);
                if (!noChao && tique % 3 == 0) base.getWorld().spawnParticle(Particle.CLOUD, base.getLocation(), 1, 0.4, 0, 0.4, 0);
            } else if (in.isJump() && base.isOnGround()) vy = Catalogo.num(v.d, "pulo", 0.5);
            base.setVelocity(new Vector(mov.getX(), vy, mov.getZ()));
            base.setRotation(yaw, 0);
            base.setBodyYaw(yaw);
            if (base instanceof Mob m) m.getPathfinder().stopPathfinding();
        }
    }

    /** O sol não queima as criaturas do catálogo: no Paper 26.3 o setShouldBurnInDay(false) do zumbi-base não basta. Fogo e lava continuam valendo. */
    @EventHandler(ignoreCancelled = true)
    public void aoSol(EntityCombustEvent e) {
        if (!(e instanceof EntityCombustByBlockEvent) && !(e instanceof EntityCombustByEntityEvent) && tipo(e.getEntity()) != null) e.setCancelled(true);
    }

    @EventHandler
    public void desmontou(org.bukkit.event.entity.EntityDismountEvent e) {
        if (e.getDismounted() instanceof LivingEntity base && vivos.containsKey(base.getUniqueId())) {
            base.setGravity(true);
            if (e.getEntity() instanceof Player pl && vivos.get(base.getUniqueId()).tem("sem_queda"))
                semQueda.put(pl.getUniqueId(), System.currentTimeMillis() + 8000);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void queda(EntityDamageEvent e) {
        if (e.getCause() != EntityDamageEvent.DamageCause.FALL) return;
        Long ate = semQueda.get(e.getEntity().getUniqueId());
        if (ate != null && ate > System.currentTimeMillis()) e.setCancelled(true);
        if (e.getEntity().getVehicle() != null && vivos.containsKey(e.getEntity().getVehicle().getUniqueId())) e.setCancelled(true);
    }

    @EventHandler
    public void saiu(PlayerQuitEvent e) { semQueda.remove(e.getPlayer().getUniqueId()); }

    @EventHandler(ignoreCancelled = true)
    public void inventarioCavalo(InventoryOpenEvent e) {
        if (e.getInventory().getHolder() instanceof Entity en && tipo(en) != null) e.setCancelled(true);
    }

    // ------------------------------------------------------------ interação: domar, montar, capturar, tosquiar, acordar mimic
    @EventHandler(priority = EventPriority.HIGH)
    public void clique(PlayerInteractEntityEvent e) {
        if (e.getHand() != EquipmentSlot.HAND) { if (tipo(e.getRightClicked()) != null) e.setCancelled(true); return; }
        if (!(e.getRightClicked() instanceof LivingEntity base)) return;
        Vivo v = vivos.get(base.getUniqueId());
        if (v == null) return;
        e.setCancelled(true);
        Player pl = e.getPlayer();
        ItemStack mao = pl.getInventory().getItemInMainHand();
        PersistentDataContainer pdc = base.getPersistentDataContainer();
        if (v.tipo.equals("mimic") && !pdc.has(kAcordado)) { acordarMimic(v, pl); return; }
        String captura = v.param("capturavel");
        if (captura != null && mao.getType() == Material.matchMaterial(captura)) {
            mao.subtract();
            pl.getInventory().addItem(p.itens.criar("pote_vagalume", 1)).values().forEach(x -> pl.getWorld().dropItem(pl.getLocation(), x));
            base.getWorld().playSound(base.getLocation(), Sound.ITEM_BOTTLE_FILL, 1, 1.4f);
            base.remove();
            return;
        }
        if (v.tem("tosquiavel_cogumelo") && mao.getType() == Material.SHEARS) {
            long ate = pdc.getOrDefault(kTosquia, PersistentDataType.LONG, 0L);
            if (ate > System.currentTimeMillis()) { Avisos.enviar(pl, Component.text("O musgo ainda está crescendo.", NamedTextColor.GRAY)); return; }
            pdc.set(kTosquia, PersistentDataType.LONG, System.currentTimeMillis() + 5 * 60_000);
            base.getWorld().dropItemNaturally(base.getLocation(), ItemStack.of(Material.RED_MUSHROOM, 2));
            base.getWorld().dropItemNaturally(base.getLocation(), ItemStack.of(Material.MOSS_BLOCK, 1));
            base.getWorld().playSound(base.getLocation(), Sound.ENTITY_MOOSHROOM_SHEAR, 1, 1);
            mao.damage(1, pl);
            return;
        }
        String domar = v.param("domavel");
        if (domar == null) return;
        boolean montaria = "montaria".equals(Catalogo.txt(v.d, "comportamento", ""));
        String nome = Catalogo.txt(v.d, "nome", v.tipo);
        String dono = pdc.get(kDono, PersistentDataType.STRING);
        if (dono == null) {
            if (mao.getType() != Material.matchMaterial(domar)) {
                Avisos.enviar(pl, Component.text(nome + " selvagem. Ofereça " + nomeMaterial(domar) + " para domar.", NamedTextColor.YELLOW));
                return;
            }
            if (pl.getGameMode() != GameMode.CREATIVE) mao.subtract();
            if (ThreadLocalRandom.current().nextDouble() < 0.34) {
                aplicarDono(base, pl.getUniqueId(), pl, false);
                base.getWorld().spawnParticle(Particle.HEART, base.getLocation().add(0, 1.5 * v.escala, 0), 7, 0.5, 0.4, 0.5);
                if (v.tem("renasce")) {
                    base.getWorld().spawnParticle(Particle.FLAME, base.getLocation().add(0, 0.8 * v.escala, 0), 12, 0.35, 0.3, 0.35, 0.02);
                }
                base.getWorld().playSound(base.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.9f, 1.2f);
                Avisos.enviar(pl, Component.text(
                        "Você domou " + nome + "! " + (montaria ? "Clique de novo para montar." : "Clique direito para sentar ou seguir."),
                        NamedTextColor.GREEN));
            } else {
                base.getWorld().spawnParticle(Particle.SMOKE, base.getLocation().add(0, 1.2 * v.escala, 0), 7, 0.4, 0.3, 0.4, 0.01);
            }
            return;
        }
        if (!dono.equals(pl.getUniqueId().toString())) {
            Avisos.enviar(pl, Component.text(montaria ? "Essa montaria tem dono." : "Esse companheiro tem dono.", NamedTextColor.RED));
            return;
        }
        if (montaria) {
            if (base.getPassengers().isEmpty()) {
                base.addPassenger(pl);
                Avisos.enviar(pl, Component.text(v.tem("voa") ? "W para andar · Espaço para subir · olhe para baixo para descer · Shift desmonta"
                        : "W/A/S/D para andar · Ctrl corre · Espaço pula · Shift desmonta", NamedTextColor.GOLD));
            }
        } else if (base instanceof Sittable sit) {
            boolean sentado = !sit.isSitting();
            sit.setSitting(sentado);
            impedirPousarOmbro(base);
            base.getWorld().spawnParticle(v.tem("renasce") ? Particle.FLAME : Particle.HEART, base.getLocation().add(0, 0.8 * v.escala, 0), 5, 0.25, 0.2, 0.25, 0.01);
            Avisos.enviar(pl, Component.text(
                    sentado ? nome + " sentou. Clique direito para voltar a seguir." : nome + " voltou a seguir você.",
                    NamedTextColor.GOLD));
        }
    }

    private static void impedirPousarOmbro(LivingEntity e) {
        if (e instanceof Parrot pt) Bukkit.getMobGoals().removeGoal(pt, META_OMBRO);
    }

    private void aplicarDono(LivingEntity base, UUID donoId, AnimalTamer dono, boolean sentado) {
        base.getPersistentDataContainer().set(kDono, PersistentDataType.STRING, donoId.toString());
        if (base instanceof Tameable t) {
            t.setTamed(true);
            t.setOwner(dono);
        }
        if (base instanceof Sittable s) s.setSitting(sentado);
        impedirPousarOmbro(base);
        base.setRemoveWhenFarAway(false);
        base.setPersistent(true);
    }

    public boolean ehCompanheiroDe(Entity e, UUID jogador) {
        if (e == null || jogador == null) return false;
        Vivo v = vivos.get(e.getUniqueId());
        if (v == null || "montaria".equals(Catalogo.txt(v.d, "comportamento", ""))) return false;
        String dono = v.base.getPersistentDataContainer().get(kDono, PersistentDataType.STRING);
        return jogador.toString().equals(dono);
    }

    private static String nomeMaterial(String m) {
        return switch (m) {
            case "CARROT" -> "cenoura";
            case "COD" -> "bacalhau cru";
            case "BONE" -> "osso";
            case "BEEF" -> "carne crua";
            case "WHEAT" -> "trigo";
            case "MAGMA_CREAM" -> "creme de magma";
            case "GLOW_BERRIES" -> "baga brilhante";
            case "BLAZE_POWDER" -> "pó de blaze";
            default -> m.toLowerCase(Locale.ROOT);
        };
    }

    private void acordarMimic(Vivo v, Player pl) {
        v.base.getPersistentDataContainer().set(kAcordado, PersistentDataType.BYTE, (byte) 1);
        v.base.setSilent(false);
        if (v.base instanceof Mob m) { m.setAware(true); m.setTarget(pl); }
        v.base.setRemoveWhenFarAway(true);
        trocarModelo(v, v.tipo + "_acordado");
        v.base.getWorld().playSound(v.base.getLocation(), Sound.BLOCK_CHEST_OPEN, 1.2f, 0.5f);
        v.base.getWorld().playSound(v.base.getLocation(), Sound.ENTITY_RAVAGER_ROAR, 0.8f, 1.6f);
        Avisos.enviar(pl, Component.text("É um Mimic!", NamedTextColor.RED));
    }

    @EventHandler(ignoreCancelled = true)
    public void ataqueNoMimic(PrePlayerAttackEntityEvent e) {
        Vivo v = vivos.get(e.getAttacked().getUniqueId());
        if (v != null && v.tipo.equals("mimic") && !v.base.getPersistentDataContainer().has(kAcordado)) acordarMimic(v, e.getPlayer());
    }

    // ------------------------------------------------------------ combate
    @EventHandler(ignoreCancelled = true)
    public void dano(EntityDamageByEntityEvent e) {
        Vivo alvo = vivos.get(e.getEntity().getUniqueId());
        if (alvo != null) {
            Entity agressor = e.getDamager() instanceof Projectile pr && pr.getShooter() instanceof Entity atirador ? atirador : e.getDamager();
            if (agressor instanceof Player pl && ehCompanheiroDe(alvo.base, pl.getUniqueId())) {
                e.setCancelled(true);
                return;
            }
            if (alvo.tem("reflete_flechas") && e.getDamager() instanceof AbstractArrow flecha) {
                e.setCancelled(true);
                Vector volta = flecha.getVelocity().multiply(-0.8);
                flecha.remove();
                Arrow nova = alvo.base.getWorld().spawnArrow(alvo.base.getLocation().add(0, 0.6, 0).add(volta.clone().normalize()), volta, (float) volta.length(), 2);
                nova.setShooter(alvo.base);
                alvo.base.getWorld().playSound(alvo.base.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_HIT, 1.5f, 1.2f);
                return;
            }
            if (alvo.tem("manada")) for (Vivo o : vivos.values())
                if (o.tipo.equals(alvo.tipo) && o.base.getWorld() == alvo.base.getWorld() && o.base.getLocation().distanceSquared(alvo.base.getLocation()) < 144)
                    o.base.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 80, 1, false, false));
        }
        Vivo atk = vivos.get(e.getDamager().getUniqueId());
        if (atk != null && atk.tem("rouba_item") && e.getEntity() instanceof Player pl && !atk.base.getPersistentDataContainer().has(kRoubo)) roubar(atk, pl);
    }

    private void roubar(Vivo v, Player pl) {
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < 36; i++) {
            ItemStack it = pl.getInventory().getItem(i);
            if (it == null || it.getType().isAir() || i == pl.getInventory().getHeldItemSlot()) continue;
            if (it.hasItemMeta() && !it.getItemMeta().getPersistentDataContainer().getKeys().isEmpty() && p.itens.id(it) == null) continue; // itens marcados do REINOS
            slots.add(i);
        }
        if (slots.isEmpty()) return;
        int s = slots.get(ThreadLocalRandom.current().nextInt(slots.size()));
        ItemStack it = pl.getInventory().getItem(s);
        pl.getInventory().setItem(s, null);
        v.base.getPersistentDataContainer().set(kRoubo, PersistentDataType.BYTE_ARRAY, it.serializeAsBytes());
        v.base.setRemoveWhenFarAway(false);
        v.base.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 20 * 30, 1));
        Avisos.enviar(pl, Component.text("Um duende roubou " + it.getAmount() + "x " + it.getType().name().toLowerCase(Locale.ROOT).replace('_', ' ') + "! Pegue-o!", NamedTextColor.RED));
        pl.getWorld().playSound(pl.getLocation(), Sound.ENTITY_PIGLIN_CELEBRATE, 1, 1.6f);
    }

    @EventHandler
    public void morte(EntityDeathEvent e) {
        Vivo v = vivos.get(e.getEntity().getUniqueId());
        if (v == null) return;
        e.getDrops().clear();
        ThreadLocalRandom r = ThreadLocalRandom.current();
        if (v.d.has("drops")) for (var el : v.d.getAsJsonArray("drops")) {
            JsonArray dr = el.getAsJsonArray();
            if (r.nextDouble() >= dr.get(3).getAsDouble()) continue;
            int q = r.nextInt(dr.get(1).getAsInt(), dr.get(2).getAsInt() + 1);
            if (q <= 0) continue;
            String id = dr.get(0).getAsString();
            if (id.equals(id.toLowerCase(Locale.ROOT))) e.getDrops().add(p.itens.criar(id, q));
            else { Material m = Material.matchMaterial(id); if (m != null) e.getDrops().add(ItemStack.of(m, q)); }
        }
        byte[] roubo = e.getEntity().getPersistentDataContainer().get(kRoubo, PersistentDataType.BYTE_ARRAY);
        if (roubo != null) e.getDrops().add(ItemStack.deserializeBytes(roubo));
        String comp = Catalogo.txt(v.d, "comportamento", "passivo");
        e.setDroppedExp(switch (comp) { case "chefe" -> 400; case "hostil" -> 10; case "neutro" -> 15; default -> 3; });
        if (v.tem("explode_estilhacos")) {
            Location l = e.getEntity().getLocation();
            l.getWorld().spawnParticle(Particle.BLOCK, l.clone().add(0, 0.5, 0), 60, 0.6, 0.4, 0.6, Material.AMETHYST_BLOCK.createBlockData());
            l.getWorld().playSound(l, Sound.BLOCK_AMETHYST_CLUSTER_BREAK, 1.5f, 0.7f);
            for (Player pl : l.getNearbyPlayers(2.8)) pl.damage(3, e.getEntity());
        }
        if (comp.equals("chefe")) Bukkit.broadcast(Component.text("☠ " + Catalogo.txt(v.d, "nome", v.tipo) + " foi derrotado!", NamedTextColor.GOLD));
        String donoId = e.getEntity().getPersistentDataContainer().get(kDono, PersistentDataType.STRING);
        boolean sentado = e.getEntity() instanceof Sittable s && s.isSitting();
        if (v.modelo != null) v.modelo.remove();
        if (v.esq != null) v.esq.remover();
        if (v.tem("renasce") && r.nextDouble() < 0.3) renascer(e.getEntity().getLocation(), v.tipo, donoId, sentado);
    }

    private void renascer(Location l, String tipo, String donoId, boolean sentado) {
        l.getWorld().spawnParticle(Particle.FLAME, l.clone().add(0, 0.5, 0), 60, 0.4, 0.5, 0.4, 0.05);
        l.getWorld().playSound(l, Sound.ITEM_FIRECHARGE_USE, 1, 0.8f);
        Bukkit.getScheduler().runTaskLater(p, () -> {
            if (!l.isChunkLoaded()) return;
            LivingEntity nova = invocar(tipo, l);
            if (donoId != null) {
                try {
                    UUID uid = UUID.fromString(donoId);
                    OfflinePlayer dono = Bukkit.getOfflinePlayer(uid);
                    aplicarDono(nova, uid, dono, sentado);
                    l.getWorld().spawnParticle(Particle.HEART, l.clone().add(0, 0.8, 0), 7, 0.35, 0.3, 0.35);
                    Player online = Bukkit.getPlayer(uid);
                    if (online != null && online.isOnline()) {
                        String nome = Catalogo.txt(p.catalogo.criaturas.get(tipo), "nome", tipo);
                        Avisos.enviar(online, Component.text("Sua " + nome + " renasceu das cinzas!", NamedTextColor.GOLD));
                    }
                } catch (IllegalArgumentException ignored) {}
            }
            l.getWorld().spawnParticle(Particle.LAVA, l, 20, 0.3, 0.3, 0.3);
        }, 50);
    }

    /** Mensagem de morte com o nome da criatura (sem dar nome à entidade, que faria o servidor registrar cada morte). */
    @EventHandler(ignoreCancelled = true)
    public void morteJogador(org.bukkit.event.entity.PlayerDeathEvent e) {
        if (!(e.getEntity().getLastDamageCause() instanceof EntityDamageByEntityEvent ev)) return;
        Entity d = ev.getDamager();
        if (d instanceof Projectile pr && pr.getShooter() instanceof Entity atirador) d = atirador;
        String tipo = tipo(d);
        if (tipo == null) return;
        String nome = Catalogo.txt(p.catalogo.criaturas.get(tipo), "nome", tipo);
        e.deathMessage(Component.text(e.getEntity().getName() + " foi derrotado por " + nome));
    }

    /** O Ent defende a floresta: quem derruba árvores perto dele vira alvo. */
    @EventHandler(ignoreCancelled = true)
    public void corteArvore(BlockBreakEvent e) {
        if (!Tag.LOGS.isTagged(e.getBlock().getType())) return;
        for (Vivo v : vivos.values())
            if (v.tem("protege_floresta") && v.base.getWorld() == e.getBlock().getWorld()
                    && v.base.getLocation().distanceSquared(e.getBlock().getLocation()) < 400 && v.base instanceof Mob m) {
                m.setTarget(e.getPlayer());
                Avisos.enviar(e.getPlayer(), Component.text("O Ent Guardião se enfurece!", NamedTextColor.DARK_GREEN));
            }
    }

    // ------------------------------------------------------------ aparecer naturalmente
    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGH)
    public void nascer(CreatureSpawnEvent e) {
        if (!p.getConfig().getBoolean("criaturas.ativo", true)) return;
        CreatureSpawnEvent.SpawnReason motivo = e.getSpawnReason();
        if (motivo != CreatureSpawnEvent.SpawnReason.NATURAL && motivo != CreatureSpawnEvent.SpawnReason.CHUNK_GEN) return;
        LivingEntity en = e.getEntity();
        if (en.getWorld().getEnvironment() != World.Environment.NORMAL) return;
        String grupo; double chance;
        if (en instanceof Bat) { grupo = "ar"; chance = p.getConfig().getDouble("criaturas.chance-morcego", 0.5); }
        else if (en instanceof Animals) { grupo = "animal"; chance = p.getConfig().getDouble("criaturas.chance-animal", 0.35); }
        else if (en instanceof Monster) { grupo = "monstro"; chance = p.getConfig().getDouble("criaturas.chance-monstro", 0.18) * (p.eventos.luaDeSangue(en.getWorld()) ? 2 : 1); }
        else return;
        ThreadLocalRandom r = ThreadLocalRandom.current();
        if (r.nextDouble() >= chance) return;
        Location l = e.getLocation();
        Block b = l.getBlock();
        boolean caverna = b.getLightFromSky() == 0 && l.getY() < l.getWorld().getSeaLevel() - 4;
        long hora = l.getWorld().getTime();
        boolean noite = hora > 13000 && hora < 23000;
        String bioma = l.getWorld().getBiome(l).getKey().asString();
        List<Map.Entry<String, Double>> cand = new ArrayList<>();
        double soma = 0;
        for (var c : p.catalogo.criaturas.entrySet()) {
            JsonObject d = c.getValue();
            JsonObject sp = d.getAsJsonObject("spawn");
            double peso = Catalogo.num(sp, "peso", 0);
            if (peso <= 0) continue;
            String lugar = Catalogo.txt(sp, "lugar", "superficie"), h = Catalogo.txt(sp, "hora", "qualquer");
            String comp = Catalogo.txt(d, "comportamento", "passivo");
            boolean ok = switch (grupo) {
                case "ar" -> lugar.equals("ar");
                case "animal" -> lugar.equals("superficie") && !comp.equals("hostil") && !comp.equals("chefe");
                default -> (comp.equals("hostil") || comp.equals("chefe")) && (caverna ? lugar.equals("caverna") : lugar.equals("superficie"));
            };
            if (!ok) continue;
            if (h.equals("noite") && !noite && !caverna || h.equals("dia") && noite) continue;
            List<String> bs = Catalogo.lista(sp, "biomas");
            if (!bs.contains("*") && !bs.contains(bioma)) continue;
            cand.add(Map.entry(c.getKey(), peso));
            soma += peso;
        }
        if (cand.isEmpty()) return;
        // compete com o mob vanilla: uma criatura rara sozinha (peso 1) quase nunca substitui
        if (r.nextDouble() >= Math.min(1, soma / 10.0)) return;
        double x = r.nextDouble(soma);
        String escolhido = cand.get(cand.size() - 1).getKey();
        for (var c : cand) { x -= c.getValue(); if (x < 0) { escolhido = c.getKey(); break; } }
        int limite = p.getConfig().getInt("criaturas.limite-por-area", 4);
        String fin = escolhido;
        JsonObject dEsc = p.catalogo.criaturas.get(fin);
        boolean chefao = Catalogo.lista(dEsc, "especial").contains("mini_chefe") || Catalogo.txt(dEsc, "comportamento", "").equals("chefe");
        if (chefao) limite = 1;
        double raio = chefao ? 160 : 64;
        long perto = vivos.values().stream().filter(v -> v.tipo.equals(fin) && v.base.getWorld() == l.getWorld() && v.base.getLocation().distanceSquared(l) < raio * raio).count();
        if (perto >= limite) return;
        if (motivo == CreatureSpawnEvent.SpawnReason.CHUNK_GEN) {
            // chunk ainda gerando: marca o animal e troca quando o chunk terminar de carregar
            en.getPersistentDataContainer().set(kVirar, PersistentDataType.STRING, fin);
            return;
        }
        e.setCancelled(true);
        JsonObject sp = p.catalogo.criaturas.get(fin).getAsJsonObject("spawn");
        JsonArray g = sp.getAsJsonArray("grupo");
        int n = Math.min(limite - (int) perto, r.nextInt(g.get(0).getAsInt(), g.get(1).getAsInt() + 1));
        Location base = l.clone();
        Bukkit.getScheduler().runTask(p, () -> {
            if (!base.isChunkLoaded()) return;
            for (int i = 0; i < n; i++) {
                Location a = base.clone().add(r.nextDouble(-2, 2), 0, r.nextDouble(-2, 2));
                if (!a.getBlock().isPassable()) a = base;
                invocar(fin, a);
            }
        });
    }

    // ------------------------------------------------------------ carregamento
    @EventHandler
    public void carregou(EntitiesLoadEvent e) {
        List<LivingEntity> virar = new ArrayList<>();
        for (Entity en : e.getEntities()) {
            if (!(en instanceof LivingEntity le)) continue;
            if (tipo(le) != null) anexar(le);
            else if (le.getPersistentDataContainer().has(kVirar)) virar.add(le);
        }
        if (!virar.isEmpty()) Bukkit.getScheduler().runTask(p, () -> {
            for (LivingEntity le : virar) {
                if (!le.isValid()) continue;
                String t = le.getPersistentDataContainer().get(kVirar, PersistentDataType.STRING);
                Location l = le.getLocation();
                le.remove();
                if (t != null && p.catalogo.criaturas.containsKey(t)) invocar(t, l);
            }
        });
    }

    public void varrerMundos() {
        for (World w : Bukkit.getWorlds()) for (LivingEntity le : w.getLivingEntities()) {
            if (tipo(le) != null) anexar(le);
            else if (le.getPersistentDataContainer().has(kVirar)) { String t = le.getPersistentDataContainer().get(kVirar, PersistentDataType.STRING); Location l = le.getLocation(); le.remove(); if (p.catalogo.criaturas.containsKey(t)) invocar(t, l); }
        }
    }

    public void desligar() {
        for (Vivo v : vivos.values()) { if (v.modelo != null) v.modelo.remove(); if (v.esq != null) v.esq.remover(); }
        for (BossBar b : barras.values()) for (Player pl : Bukkit.getOnlinePlayers()) pl.hideBossBar(b);
        vivos.clear();
    }
}
