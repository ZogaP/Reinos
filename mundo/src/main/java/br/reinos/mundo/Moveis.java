package br.reinos.mundo;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.event.player.PrePlayerAttackEntityEvent;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Levelled;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.event.world.EntitiesUnloadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

/**
 * Móveis e plantações. Cada um = ItemDisplay com o modelo + Interaction (a "caixa" que recebe cliques).
 * Clique direito: sentar / colher. Clique esquerdo: desmontar (devolve o item).
 */
public final class Moveis implements Listener {
    private final MundoPlugin p;
    final NamespacedKey kMovel, kPlanta, kDisplay, kPlantado, kAssento;
    private final Set<String> runas = new HashSet<>();
    private final Set<UUID> plantas = new HashSet<>();

    public Moveis(MundoPlugin p) {
        this.p = p;
        kMovel = new NamespacedKey(p, "movel"); kPlanta = new NamespacedKey(p, "planta"); kDisplay = new NamespacedKey(p, "display");
        kPlantado = new NamespacedKey(p, "plantado"); kAssento = new NamespacedKey(p, "assento");
    }

    static String chave(Block b) { return b.getWorld().getName() + ":" + b.getX() + ":" + b.getY() + ":" + b.getZ(); }
    public int plantacoes() { return plantas.size(); }

    private ItemStack modelo(String caminho) {
        ItemStack it = ItemStack.of(Material.PAPER);
        it.setData(DataComponentTypes.ITEM_MODEL, Key.key(MundoPlugin.NS, caminho));
        return it;
    }

    /** Peça no mundo: um item do jogo parecido com ela, que o pack troca pelo modelo. */
    private ItemStack visual(String id, JsonObject d) {
        String mod = Catalogo.txt(d, "modelo", null);
        Material reserva = Material.matchMaterial(Catalogo.txt(d, "reserva", ""));
        if (reserva == null || !p.pack.doJar()) return mod != null ? modelo("movel/" + mod) : p.itens.criar(id, 1);
        ItemStack it = ItemStack.of(reserva);
        it.setData(DataComponentTypes.CUSTOM_MODEL_DATA, Itens.texto("movel/" + (mod != null ? mod : id)));
        return it;
    }

    private float giro() { return (float) Math.toRadians(p.getConfig().getDouble("criaturas.girar-modelo", 180)); }

    private ItemDisplay exibir(Location centro, ItemStack it, float yaw) {
        return centro.getWorld().spawn(centro, ItemDisplay.class, d -> {
            d.setItemStack(it);
            d.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            d.setRotation(yaw, 0);
            d.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(giro(), 0, 1, 0), new Vector3f(1, 1, 1), new AxisAngle4f()));
            d.setPersistent(true);
        });
    }

    private Interaction caixa(Location pe, float larg, float alt, String chaveTipo, NamespacedKey k, ItemDisplay disp) {
        return pe.getWorld().spawn(pe, Interaction.class, i -> {
            i.setInteractionWidth(larg);
            i.setInteractionHeight(alt);
            i.setResponsive(true);
            i.setPersistent(true);
            i.getPersistentDataContainer().set(k, PersistentDataType.STRING, chaveTipo);
            i.getPersistentDataContainer().set(kDisplay, PersistentDataType.STRING, disp.getUniqueId().toString());
        });
    }

    private boolean ocupado(Block b) {
        for (Entity en : b.getWorld().getNearbyEntities(b.getLocation().add(0.5, 0.5, 0.5), 0.45, 0.45, 0.45))
            if (en instanceof Interaction i && (i.getPersistentDataContainer().has(kMovel) || i.getPersistentDataContainer().has(kPlanta))) return true;
        return false;
    }

    // ------------------------------------------------------------ colocar móvel / plantar semente
    @EventHandler(priority = EventPriority.HIGH)
    public void usar(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND || e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getClickedBlock() == null) return;
        String id = p.itens.id(e.getItem());
        if (id == null) return;
        JsonObject d = p.catalogo.itens.get(id);
        String tipo = Catalogo.txt(d, "tipo", "");
        if (!tipo.equals("movel") && !tipo.equals("semente")) return;
        e.setCancelled(true);
        Player pl = e.getPlayer();
        Block clicado = e.getClickedBlock();
        BlockFace face = e.getBlockFace();
        if (tipo.equals("semente")) {
            if (clicado.getType() != Material.FARMLAND || face != BlockFace.UP) { Avisos.enviar(pl, Component.text("Plante em terra arada (use a enxada).", NamedTextColor.GRAY)); return; }
            Block alvo = clicado.getRelative(BlockFace.UP);
            if (!alvo.getType().isAir() || ocupado(alvo)) return;
            plantar(alvo, Catalogo.txt(d, "planta", ""));
        } else {
            boolean teto = d.has("teto");
            if (teto && face != BlockFace.DOWN) { Avisos.enviar(pl, Component.text("Clique na parte de baixo de um bloco para pendurar.", NamedTextColor.GRAY)); return; }
            if (!teto && face != BlockFace.UP) { Avisos.enviar(pl, Component.text("Clique em cima de um bloco para colocar.", NamedTextColor.GRAY)); return; }
            Block alvo = clicado.getRelative(face);
            if (!(alvo.getType().isAir() || alvo.getType() == Material.LIGHT) || ocupado(alvo)) return;
            float yaw = Math.round((pl.getLocation().getYaw() + 180) / 90f) * 90f;
            colocar(alvo, id, d, yaw);
            pl.getWorld().playSound(alvo.getLocation(), Sound.BLOCK_WOOD_PLACE, 1, 1);
        }
        if (pl.getGameMode() != GameMode.CREATIVE) e.getItem().subtract();
    }

    void colocar(Block alvo, String id, JsonObject d, float yaw) {
        String mod = Catalogo.txt(d, "modelo", null);
        ItemStack vis = visual(id, d);
        Location centro = alvo.getLocation().add(0.5, 0.5, 0.5);
        ItemDisplay disp = exibir(centro, vis, yaw);
        if (mod == null) disp.setTransformation(new Transformation(new Vector3f(0, -0.15f, 0), new AxisAngle4f(), new Vector3f(0.7f, 0.7f, 0.7f), new AxisAngle4f()));
        int luz = (int) Catalogo.num(d, "luz", 0);
        if (luz > 0) disp.setBrightness(new Display.Brightness(Math.max(luz, 12), 15));
        float alt = d.has("sentar") ? 0.6f : d.has("runa") ? 0.2f : 1f;
        caixa(alvo.getLocation().add(0.5, d.has("teto") ? 0.4 : 0, 0.5), 0.9f, d.has("teto") ? 0.6f : alt, id, kMovel, disp);
        if (luz > 0) {
            alvo.setType(Material.LIGHT, false);
            if (alvo.getBlockData() instanceof Levelled lv) { lv.setLevel(Math.min(15, luz)); alvo.setBlockData(lv, false); }
        }
        if (d.has("runa")) runas.add(chave(alvo));
    }

    void plantar(Block alvo, String planta) {
        ItemDisplay disp = exibir(alvo.getLocation().add(0.5, 0.5, 0.5), modelo("planta/" + planta + "_0"), ThreadLocalRandom.current().nextInt(4) * 90f);
        Interaction i = caixa(alvo.getLocation().add(0.5, 0, 0.5), 0.8f, 0.8f, planta, kPlanta, disp);
        i.getPersistentDataContainer().set(kPlantado, PersistentDataType.LONG, System.currentTimeMillis());
        plantas.add(i.getUniqueId());
        alvo.getWorld().playSound(alvo.getLocation(), Sound.ITEM_CROP_PLANT, 1, 1);
    }

    // ------------------------------------------------------------ clique direito: sentar / colher / farinha de osso
    @EventHandler(priority = EventPriority.HIGH)
    public void clique(PlayerInteractEntityEvent e) {
        if (!(e.getRightClicked() instanceof Interaction i)) return;
        PersistentDataContainer pdc = i.getPersistentDataContainer();
        if (!pdc.has(kMovel) && !pdc.has(kPlanta)) return;
        e.setCancelled(true);
        if (e.getHand() != EquipmentSlot.HAND) return;
        Player pl = e.getPlayer();
        if (pdc.has(kPlanta)) { cliquePlanta(pl, i); return; }
        JsonObject d = p.catalogo.itens.get(pdc.get(kMovel, PersistentDataType.STRING));
        if (d == null || !d.has("sentar") || pl.isInsideVehicle() || pl.isSneaking()) return;
        for (Entity en : i.getNearbyEntities(0.3, 1, 0.3)) if (en instanceof ArmorStand a && a.getPersistentDataContainer().has(kAssento) && !a.getPassengers().isEmpty()) return;
        double y = Catalogo.num(d, "sentar", 0.4) + p.getConfig().getDouble("moveis.ajuste-assento", 0.0);
        Location l = i.getLocation().add(0, y, 0);
        l.setYaw(pl.getLocation().getYaw());
        ArmorStand assento = i.getWorld().spawn(l, ArmorStand.class, a -> {
            a.setMarker(true); a.setInvisible(true); a.setGravity(false); a.setSmall(true); a.setInvulnerable(true); a.setPersistent(false);
            a.getPersistentDataContainer().set(kAssento, PersistentDataType.BYTE, (byte) 1);
        });
        assento.addPassenger(pl);
    }

    @EventHandler
    public void levantou(EntityDismountEvent e) {
        if (e.getDismounted() instanceof ArmorStand a && a.getPersistentDataContainer().has(kAssento)) {
            Bukkit.getScheduler().runTask(p, a::remove);
            if (e.getEntity() instanceof Player pl) {
                Location l = pl.getLocation().add(0, 0.6, 0);
                Bukkit.getScheduler().runTask(p, () -> { if (pl.isOnline()) pl.teleport(l); });
            }
        }
    }

    private int estagio(Interaction i, JsonObject pd) {
        long plantado = i.getPersistentDataContainer().getOrDefault(kPlantado, PersistentDataType.LONG, System.currentTimeMillis());
        double total = Catalogo.num(pd, "minutos", 20) * 60_000;
        int n = (int) Catalogo.num(pd, "estagios", 3);
        return (int) Math.min(n - 1, Math.floor((System.currentTimeMillis() - plantado) / total * (n - 1)));
    }

    private void cliquePlanta(Player pl, Interaction i) {
        String planta = i.getPersistentDataContainer().get(kPlanta, PersistentDataType.STRING);
        JsonObject pd = p.catalogo.plantas.get(planta);
        if (pd == null) return;
        int n = (int) Catalogo.num(pd, "estagios", 3), est = estagio(i, pd);
        ItemStack mao = pl.getInventory().getItemInMainHand();
        if (est < n - 1 && mao.getType() == Material.BONE_MEAL) {
            long total = (long) (Catalogo.num(pd, "minutos", 20) * 60_000);
            long plantado = i.getPersistentDataContainer().getOrDefault(kPlantado, PersistentDataType.LONG, System.currentTimeMillis());
            i.getPersistentDataContainer().set(kPlantado, PersistentDataType.LONG, plantado - total / 3);
            if (pl.getGameMode() != GameMode.CREATIVE) mao.subtract();
            i.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, i.getLocation().add(0, 0.5, 0), 10, 0.3, 0.3, 0.3);
            atualizar(i);
            return;
        }
        if (est < n - 1) {
            long falta = (long) (Catalogo.num(pd, "minutos", 20) * 60_000) - (System.currentTimeMillis() - i.getPersistentDataContainer().getOrDefault(kPlantado, PersistentDataType.LONG, 0L));
            Avisos.enviar(pl, Component.text("Ainda crescendo · pronto em ~" + Math.max(1, falta / 60_000) + " min", NamedTextColor.GREEN));
            return;
        }
        colher(i, pd, false);
        i.getPersistentDataContainer().set(kPlantado, PersistentDataType.LONG, System.currentTimeMillis());
        atualizar(i);
    }

    private void colher(Interaction i, JsonObject pd, boolean arrancou) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        JsonArray rende = pd.getAsJsonArray("rende");
        Location l = i.getLocation().add(0, 0.4, 0);
        int q = r.nextInt(rende.get(0).getAsInt(), rende.get(1).getAsInt() + 1);
        i.getWorld().dropItemNaturally(l, p.itens.criar(Catalogo.txt(pd, "fruto", ""), q));
        if (arrancou || r.nextDouble() < 0.3) i.getWorld().dropItemNaturally(l, p.itens.criar(Catalogo.txt(pd, "semente", ""), 1));
        i.getWorld().playSound(l, Sound.BLOCK_CROP_BREAK, 1, 1);
    }

    /** Troca o modelo da planta conforme o estágio; remove se a terra arada sumiu. */
    public void crescer() {
        Iterator<UUID> it = plantas.iterator();
        while (it.hasNext()) {
            Entity en = Bukkit.getEntity(it.next());
            if (!(en instanceof Interaction i) || !i.isValid()) { it.remove(); continue; }
            Block chao = i.getLocation().getBlock().getRelative(BlockFace.DOWN);
            if (chao.getType() != Material.FARMLAND && chao.getType() != Material.DIRT) {
                arrancar(i, false);
                it.remove();
                continue;
            }
            atualizar(i);
        }
    }

    private void atualizar(Interaction i) {
        String planta = i.getPersistentDataContainer().get(kPlanta, PersistentDataType.STRING);
        JsonObject pd = p.catalogo.plantas.get(planta);
        Entity d = display(i);
        if (pd == null || !(d instanceof ItemDisplay disp)) return;
        String alvo = "planta/" + planta + "_" + estagio(i, pd);
        Key atual = disp.getItemStack().getData(DataComponentTypes.ITEM_MODEL);
        if (atual == null || !atual.value().equals(alvo)) disp.setItemStack(modelo(alvo));
    }

    private Entity display(Interaction i) {
        String u = i.getPersistentDataContainer().get(kDisplay, PersistentDataType.STRING);
        if (u == null) return null;
        Entity d = Bukkit.getEntity(UUID.fromString(u));
        if (d == null) for (Entity en : i.getNearbyEntities(0.2, 1.2, 0.2)) if (en.getUniqueId().toString().equals(u)) d = en;
        return d;
    }

    // ------------------------------------------------------------ clique esquerdo: desmontar / arrancar
    @EventHandler(ignoreCancelled = true)
    public void bater(PrePlayerAttackEntityEvent e) {
        if (!(e.getAttacked() instanceof Interaction i)) return;
        PersistentDataContainer pdc = i.getPersistentDataContainer();
        if (pdc.has(kPlanta)) { e.setCancelled(true); arrancar(i, e.getPlayer().getGameMode() != GameMode.CREATIVE); plantas.remove(i.getUniqueId()); return; }
        if (!pdc.has(kMovel)) return;
        e.setCancelled(true);
        String id = pdc.get(kMovel, PersistentDataType.STRING);
        Block b = i.getLocation().add(0, pdc.has(kMovel) && p.catalogo.itens.getOrDefault(id, new JsonObject()).has("teto") ? 0.1 : 0.1, 0).getBlock();
        Entity d = display(i);
        if (d != null) d.remove();
        for (Entity en : i.getNearbyEntities(0.3, 1, 0.3)) if (en instanceof ArmorStand a && a.getPersistentDataContainer().has(kAssento)) { a.eject(); a.remove(); }
        i.remove();
        if (b.getType() == Material.LIGHT) b.setType(Material.AIR);
        runas.remove(chave(b));
        if (e.getPlayer().getGameMode() != GameMode.CREATIVE && p.catalogo.itens.containsKey(id))
            b.getWorld().dropItemNaturally(b.getLocation().add(0.5, 0.3, 0.5), p.itens.criar(id, 1));
        b.getWorld().playSound(b.getLocation(), Sound.BLOCK_WOOD_BREAK, 1, 1);
    }

    private void arrancar(Interaction i, boolean soltar) {
        String planta = i.getPersistentDataContainer().get(kPlanta, PersistentDataType.STRING);
        JsonObject pd = p.catalogo.plantas.get(planta);
        if (soltar && pd != null) {
            int n = (int) Catalogo.num(pd, "estagios", 3);
            if (estagio(i, pd) >= n - 1) colher(i, pd, true);
            else i.getWorld().dropItemNaturally(i.getLocation().add(0, 0.4, 0), p.itens.criar(Catalogo.txt(pd, "semente", ""), 1));
        }
        Entity d = display(i);
        if (d != null) d.remove();
        i.remove();
    }

    /** Bloco colocado em cima de móvel ou planta: não deixa sobrepor. */
    @EventHandler(ignoreCancelled = true)
    public void sobrepor(BlockPlaceEvent e) {
        if (e.getBlockPlaced().getType() != Material.LIGHT && ocupado(e.getBlockPlaced())) e.setCancelled(true);
    }

    // ------------------------------------------------------------ runas
    public void runas() {
        if (runas.isEmpty()) return;
        for (Player pl : Bukkit.getOnlinePlayers()) {
            Block b = pl.getLocation().getBlock();
            if (!runas.contains(chave(b))) continue;
            for (Entity en : b.getWorld().getNearbyEntities(b.getLocation().add(0.5, 0.1, 0.5), 0.5, 0.3, 0.5)) {
                if (!(en instanceof Interaction i)) continue;
                JsonObject d = p.catalogo.itens.get(i.getPersistentDataContainer().get(kMovel, PersistentDataType.STRING));
                if (d == null || !d.has("runa")) continue;
                if (Catalogo.txt(d, "runa", "").equals("salto")) {
                    pl.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, 40, 3, false, false, true));
                    b.getWorld().spawnParticle(Particle.WAX_OFF, b.getLocation().add(0.5, 0.2, 0.5), 3, 0.3, 0, 0.3);
                } else {
                    pl.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 80, 2, false, false, true));
                    b.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, b.getLocation().add(0.5, 0.2, 0.5), 3, 0.3, 0, 0.3);
                }
            }
        }
    }

    // ------------------------------------------------------------ carregar / descarregar
    @EventHandler
    public void carregou(EntitiesLoadEvent e) { for (Entity en : e.getEntities()) registrar(en); }

    @EventHandler
    public void descarregou(EntitiesUnloadEvent e) {
        for (Entity en : e.getEntities()) if (en instanceof Interaction i) { plantas.remove(i.getUniqueId()); }
    }

    void registrar(Entity en) {
        if (!(en instanceof Interaction i)) return;
        PersistentDataContainer pdc = i.getPersistentDataContainer();
        if (pdc.has(kPlanta)) plantas.add(i.getUniqueId());
        else if (pdc.has(kMovel)) {
            JsonObject d = p.catalogo.itens.get(pdc.get(kMovel, PersistentDataType.STRING));
            if (d != null && d.has("runa")) runas.add(chave(i.getLocation().getBlock()));
            if (d != null && display(i) instanceof ItemDisplay disp) {
                ItemStack certo = visual(pdc.get(kMovel, PersistentDataType.STRING), d);
                if (!certo.equals(disp.getItemStack())) disp.setItemStack(certo);
            }
        }
    }

    public void varrerMundos() { for (World w : Bukkit.getWorlds()) for (Interaction i : w.getEntitiesByClass(Interaction.class)) registrar(i); }
}
