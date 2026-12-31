package br.reinos.mundo;

import com.google.gson.JsonObject;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

/** Lua de Sangue, Chuva de Estrelas, aviso ao entrar num bioma de raça e o ritual do Rei Lich. */
public final class EventosMundo implements Listener {
    public enum Evento { NENHUM, LUA_DE_SANGUE, CHUVA_DE_ESTRELAS }
    private final MundoPlugin p;
    private final Map<UUID, Evento> ativo = new HashMap<>();
    private final Map<UUID, Long> sorteadoNoDia = new HashMap<>();
    private final Map<UUID, String> ultimoBioma = new HashMap<>();
    private final Map<UUID, WorldBorder> bordas = new HashMap<>();
    private final Map<UUID, Integer> estrelasPorJogador = new HashMap<>();

    public EventosMundo(MundoPlugin p) { this.p = p; }

    public boolean luaDeSangue(World w) { return ativo.get(w.getUID()) == Evento.LUA_DE_SANGUE; }
    public Evento evento(World w) { return ativo.getOrDefault(w.getUID(), Evento.NENHUM); }

    static boolean noite(World w) { long t = w.getTime(); return t >= 13000 && t < 23000; }

    /** A cada 5 s. */
    public void verificar() {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        for (World w : Bukkit.getWorlds()) {
            if (w.getEnvironment() != World.Environment.NORMAL) continue;
            Evento ev = evento(w);
            if (ev != Evento.NENHUM && !noite(w)) { terminar(w); continue; }
            long dia = w.getFullTime() / 24000;
            if (ev == Evento.NENHUM && noite(w) && w.getTime() < 14000 && !Objects.equals(sorteadoNoDia.get(w.getUID()), dia)) {
                sorteadoNoDia.put(w.getUID(), dia);
                if (w.getPlayers().isEmpty()) continue;
                double x = r.nextDouble();
                double lua = p.getConfig().getDouble("eventos.chance-lua-de-sangue", 0.08);
                double est = p.getConfig().getDouble("eventos.chance-chuva-de-estrelas", 0.04);
                if (x < lua) iniciar(w, Evento.LUA_DE_SANGUE);
                else if (x < lua + est && !w.hasStorm()) iniciar(w, Evento.CHUVA_DE_ESTRELAS);
            }
            if (evento(w) == Evento.CHUVA_DE_ESTRELAS && !w.hasStorm()) {
                double chanceEstrela = p.getConfig().getDouble("eventos.chance-estrela-por-ciclo", 0.06);
                int maxEstrelas = p.getConfig().getInt("eventos.max-estrelas-por-jogador", 3);
                for (Player pl : w.getPlayers()) {
                    int ja = estrelasPorJogador.getOrDefault(pl.getUniqueId(), 0);
                    if (ja < maxEstrelas && r.nextDouble() < chanceEstrela) {
                        estrelasPorJogador.put(pl.getUniqueId(), ja + 1);
                        estrela(pl);
                    }
                }
            }
        }
        if (p.getConfig().getBoolean("biomas.aviso-ao-entrar", true)) for (Player pl : Bukkit.getOnlinePlayers()) avisoBioma(pl);
    }

    public void iniciar(World w, Evento ev) {
        terminar(w);
        ativo.put(w.getUID(), ev);
        if (ev == Evento.CHUVA_DE_ESTRELAS) {
            for (Player pl : w.getPlayers()) estrelasPorJogador.remove(pl.getUniqueId());
        }
        if (ev == Evento.LUA_DE_SANGUE) {
            for (Player pl : w.getPlayers()) {
                pl.showTitle(Title.title(Component.text("Lua de Sangue", NamedTextColor.DARK_RED), Component.text("Os monstros estão mais fortes esta noite…", NamedTextColor.RED),
                        Title.Times.times(Duration.ofMillis(500), Duration.ofSeconds(4), Duration.ofSeconds(1))));
                pl.playSound(pl.getLocation(), Sound.AMBIENT_CAVE, 1, 0.5f);
                tingir(pl);
            }
        } else {
            for (Player pl : w.getPlayers()) {
                pl.showTitle(Title.title(Component.text("Chuva de Estrelas", NamedTextColor.AQUA), Component.text("Fragmentos celestes estão caindo. Procure o brilho!", NamedTextColor.WHITE),
                        Title.Times.times(Duration.ofMillis(500), Duration.ofSeconds(4), Duration.ofSeconds(1))));
                pl.playSound(pl.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1, 0.8f);
            }
        }
    }

    public void terminar(World w) {
        Evento ev = ativo.remove(w.getUID());
        if (ev == Evento.LUA_DE_SANGUE) for (Player pl : w.getPlayers()) limpar(pl);
        if (ev == Evento.CHUVA_DE_ESTRELAS) for (Player pl : w.getPlayers()) estrelasPorJogador.remove(pl.getUniqueId());
    }

    /** Borda virtual só para o jogador: a tela fica com a vinheta vermelha de aviso. */
    private void tingir(Player pl) {
        WorldBorder b = Bukkit.createWorldBorder();
        b.setCenter(pl.getLocation());
        b.setSize(59_000_000);
        b.setWarningDistance(40_000_000);
        pl.setWorldBorder(b);
        bordas.put(pl.getUniqueId(), b);
    }

    private void limpar(Player pl) { if (bordas.remove(pl.getUniqueId()) != null) pl.setWorldBorder(null); }

    @EventHandler public void entrou(PlayerJoinEvent e) { if (luaDeSangue(e.getPlayer().getWorld())) tingir(e.getPlayer()); }
    @EventHandler public void saiu(PlayerQuitEvent e) { bordas.remove(e.getPlayer().getUniqueId()); ultimoBioma.remove(e.getPlayer().getUniqueId()); }
    @EventHandler public void trocouMundo(PlayerChangedWorldEvent e) { limpar(e.getPlayer()); if (luaDeSangue(e.getPlayer().getWorld())) tingir(e.getPlayer()); }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void monstroForte(CreatureSpawnEvent e) {
        if (!(e.getEntity() instanceof Monster m) || !luaDeSangue(m.getWorld())) return;
        var vida = m.getAttribute(Attribute.MAX_HEALTH);
        if (vida != null) { vida.setBaseValue(vida.getBaseValue() * 1.5); m.setHealth(vida.getValue()); }
        m.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, PotionEffect.INFINITE_DURATION, 0, false, false));
    }

    @EventHandler
    public void xpDobrado(EntityDeathEvent e) {
        if (e.getEntity() instanceof Monster && luaDeSangue(e.getEntity().getWorld())) e.setDroppedExp(e.getDroppedExp() * 2);
    }

    /** Uma estrela cai perto do jogador e vira um Fragmento Celeste brilhante no chão. */
    void estrela(Player pl) {
        ThreadLocalRandom r = ThreadLocalRandom.current();
        double ang = r.nextDouble(Math.PI * 2), dist = r.nextDouble(10, 36);
        Location chao = pl.getLocation().add(Math.cos(ang) * dist, 0, Math.sin(ang) * dist);
        if (!chao.isChunkLoaded()) return;
        chao.setY(chao.getWorld().getHighestBlockYAt(chao) + 1);
        if (chao.getBlock().getRelative(0, -1, 0).isLiquid()) return;
        Location topo = chao.clone().add(r.nextDouble(-12, 12), 70, r.nextDouble(-12, 12));
        ItemDisplay d = pl.getWorld().spawn(topo, ItemDisplay.class, x -> {
            x.setItemStack(p.itens.criar("fragmento_celeste", 1));
            x.setBrightness(new Display.Brightness(15, 15));
            x.setPersistent(false);
            x.setTeleportDuration(2);
            x.setGlowing(true);
            x.setTransformation(new Transformation(new Vector3f(), new AxisAngle4f(), new Vector3f(1.6f, 1.6f, 1.6f), new AxisAngle4f()));
        });
        final int passos = 30;
        org.bukkit.util.Vector passo = chao.toVector().subtract(topo.toVector()).multiply(1.0 / passos);
        new org.bukkit.scheduler.BukkitRunnable() {
            int i = 0;
            @Override public void run() {
                if (!d.isValid()) { cancel(); return; }
                Location l = d.getLocation().add(passo);
                d.teleport(l);
                l.getWorld().spawnParticle(Particle.END_ROD, l, 4, 0.1, 0.1, 0.1, 0.01);
                l.getWorld().spawnParticle(Particle.FIREWORK, l, 2, 0.1, 0.1, 0.1, 0.02);
                if (++i >= passos) {
                    d.remove();
                    l.getWorld().spawnParticle(Particle.FLASH, chao, 1, 0, 0, 0, 0, Color.WHITE);
                    l.getWorld().spawnParticle(Particle.END_ROD, chao, 40, 0.4, 0.4, 0.4, 0.15);
                    l.getWorld().playSound(chao, Sound.ENTITY_FIREWORK_ROCKET_BLAST_FAR, 2f, 1.4f);
                    Item it = l.getWorld().dropItem(chao, p.itens.criar("fragmento_celeste", 1));
                    it.setGlowing(true);
                    it.setVelocity(new org.bukkit.util.Vector());
                    cancel();
                }
            }
        }.runTaskTimer(p, 1, 2);
    }

    private void avisoBioma(Player pl) {
        String k = pl.getWorld().getBiome(pl.getLocation()).getKey().asString();
        String antes = ultimoBioma.put(pl.getUniqueId(), k);
        if (k.equals(antes) || !k.startsWith(MundoPlugin.NS + ":")) return;
        JsonObject b = p.catalogo.biomas.get(k.substring(MundoPlugin.NS.length() + 1));
        if (b == null) return;
        pl.showTitle(Title.title(Component.empty(), Component.text(Catalogo.txt(b, "nome", k) + " · terras dos " + plural(Catalogo.txt(b, "raca", "")), NamedTextColor.GOLD),
                Title.Times.times(Duration.ofMillis(400), Duration.ofSeconds(2), Duration.ofMillis(800))));
    }

    static String plural(String raca) {
        return switch (raca) {
            case "Elfo" -> "Elfos"; case "Goblin" -> "Goblins"; case "Anão" -> "Anões"; case "Tritão" -> "Tritões";
            case "Draconiano" -> "Draconianos"; case "Fada" -> "Fadas"; case "Morto-vivo" -> "Mortos-vivos"; default -> raca;
        };
    }

    /** Ritual: à noite, nas Terras das Criptas, clique com 4 Fragmentos de Filactério em areia/terra das almas. */
    @EventHandler(ignoreCancelled = false, priority = EventPriority.HIGH)
    public void ritual(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND || e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getClickedBlock() == null) return;
        if (!"fragmento_filacterio".equals(p.itens.id(e.getItem()))) return;
        Block b = e.getClickedBlock();
        Player pl = e.getPlayer();
        if (b.getType() != Material.SOUL_SOIL && b.getType() != Material.SOUL_SAND) {
            Avisos.enviar(pl, Component.text("Os fragmentos reagem à alma da terra… (areia ou terra das almas)", NamedTextColor.DARK_GREEN));
            return;
        }
        e.setCancelled(true);
        boolean cripta = b.getWorld().getBiome(b.getLocation()).getKey().asString().equals(MundoPlugin.NS + ":terras_das_criptas");
        if (!cripta || !noite(b.getWorld())) { Avisos.enviar(pl, Component.text("O ritual só funciona à noite, nas Terras das Criptas.", NamedTextColor.GRAY)); return; }
        ItemStack it = e.getItem();
        if (it.getAmount() < 4 && pl.getGameMode() != GameMode.CREATIVE) { Avisos.enviar(pl, Component.text("São precisos 4 Fragmentos de Filactério.", NamedTextColor.GRAY)); return; }
        if (pl.getGameMode() != GameMode.CREATIVE) it.subtract(4);
        Location l = b.getLocation().add(0.5, 1, 0.5);
        b.getWorld().strikeLightningEffect(l);
        b.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, l, 120, 1.5, 1.5, 1.5, 0.05);
        Bukkit.getScheduler().runTaskLater(p, () -> {
            p.criaturas.invocar("rei_lich", l);
            Bukkit.broadcast(Component.text("☠ O Rei Lich despertou nas Terras das Criptas!", NamedTextColor.DARK_GREEN));
        }, 40);
    }

    public void desligar() { for (World w : Bukkit.getWorlds()) terminar(w); }
}
