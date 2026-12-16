package br.reinos.mundo;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.block.*;
import org.bukkit.block.banner.Pattern;
import org.bukkit.block.banner.PatternType;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.block.data.type.*;
import org.bukkit.block.sign.Side;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.hanging.HangingBreakEvent;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.player.*;
import org.bukkit.event.world.StructureGrowEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.projectiles.ProjectileSource;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

/**
 * Spawn do servidor: uma praça construída automaticamente no mundo principal, protegida (ninguém quebra nem coloca nada,
 * sem PvP e sem monstros) e cercada por uma faixa onde não se pode fundar reino.
 */
public final class Spawn implements Listener {
    static final int PRACA = 22;      // raio do muro da praça
    static final int TERRENO = 36;    // até onde o relevo é suavizado

    private final MundoPlugin p;
    private final NamespacedKey kX, kY, kZ, kHolo;
    private final Map<UUID, Integer> zona = new HashMap<>();
    private final Map<UUID, BukkitTask> viagens = new HashMap<>();
    private final Map<UUID, Vector> inicioViagem = new HashMap<>();

    public Spawn(MundoPlugin p) {
        this.p = p;
        kX = new NamespacedKey(p, "spawn_x");
        kY = new NamespacedKey(p, "spawn_y");
        kZ = new NamespacedKey(p, "spawn_z");
        kHolo = new NamespacedKey(p, "spawn_placa");
    }

    // ------------------------------------------------------------ configuração e consulta
    boolean ativo() { return p.getConfig().getBoolean("spawn.ativo", true); }
    int raioProtecao() { return Math.max(PRACA + 4, p.getConfig().getInt("spawn.raio-protecao", 80)); }
    /** Reinos não podem ficar longe demais do spawn (0 = sem limite): assim dá para achar e invadir. */
    int raioMaxReino() { int m = p.getConfig().getInt("spawn.raio-max-reino", 1500); return m <= 0 ? 0 : Math.max(m, raioSemReino() + 100); }
    int raioSemReino() { return Math.max(raioProtecao(), p.getConfig().getInt("spawn.raio-sem-reino", 400)); }

    World mundo() { return Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().get(0); }

    /** Centro da praça (bloco do chafariz). */
    Location centro() {
        World w = mundo();
        if (w == null) return null;
        PersistentDataContainer d = w.getPersistentDataContainer();
        if (d.has(kX, PersistentDataType.INTEGER))
            return new Location(w, d.get(kX, PersistentDataType.INTEGER), d.get(kY, PersistentDataType.INTEGER), d.get(kZ, PersistentDataType.INTEGER));
        Location s = w.getSpawnLocation();
        return new Location(w, s.getBlockX(), s.getBlockY(), s.getBlockZ());
    }

    boolean construido() { World w = mundo(); return w != null && w.getPersistentDataContainer().has(kX, PersistentDataType.INTEGER); }

    /** Distância horizontal até o centro do spawn, ou infinito em outro mundo. */
    double distancia(Location l) {
        Location c = centro();
        if (c == null || l == null || l.getWorld() == null || !l.getWorld().equals(c.getWorld())) return Double.POSITIVE_INFINITY;
        return Math.hypot(l.getX() - (c.getX() + 0.5), l.getZ() - (c.getZ() + 0.5));
    }

    public boolean protegido(Location l) { return ativo() && distancia(l) <= raioProtecao(); }
    public boolean protegido(Block b) { return protegido(b.getLocation().add(0.5, 0, 0.5)); }

    private boolean livre(Player pl) {
        return pl != null && pl.getGameMode() == GameMode.CREATIVE && (pl.isOp() || pl.hasPermission("reinos.mundo.spawn"));
    }

    /** Onde o jogador aparece: de frente para o chafariz, no lado sul. */
    Location pontoDeChegada() {
        Location c = centro();
        if (c == null) return null;
        Location l = c.clone().add(0.5, 0, 10.5);
        if (!construido()) l.setY(c.getWorld().getHighestBlockYAt(l.getBlockX(), l.getBlockZ()) + 1);
        l.setYaw(180);
        return l;
    }

    // ------------------------------------------------------------ início
    void iniciar() {
        if (!ativo()) return;
        World w = mundo();
        if (w == null || w.getEnvironment() != World.Environment.NORMAL) return;
        if (!construido() && p.getConfig().getBoolean("spawn.construir", true)) {
            Location s = w.getSpawnLocation();
            Location c = acharTerra(w, s.getBlockX(), s.getBlockZ());
            carregarEConstruir(c.getBlockX(), c.getBlockZ(), null);
        } else { placa(); p.bau.placa(mundo()); }
    }

    /** Se o spawn caiu no mar, procura terra firme em espiral (até ~600 blocos). */
    private Location acharTerra(World w, int x0, int z0) {
        if (terra(w, x0, z0)) return new Location(w, x0, 0, z0);
        for (int r = 48; r <= 600; r += 48)
            for (int k = 0; k < 16; k++) {
                double a = Math.PI * 2 * k / 16;
                int x = x0 + (int) Math.round(Math.cos(a) * r), z = z0 + (int) Math.round(Math.sin(a) * r);
                if (terra(w, x, z) && terra(w, x + 12, z) && terra(w, x - 12, z) && terra(w, x, z + 12) && terra(w, x, z - 12))
                    return new Location(w, x, 0, z);
            }
        return new Location(w, x0, 0, z0);
    }

    private static boolean terra(World w, int x, int z) {
        Block b = w.getHighestBlockAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES);
        return !b.isLiquid() && b.getType() != Material.ICE && b.getType() != Material.BLUE_ICE && b.getType() != Material.PACKED_ICE;
    }

    // ------------------------------------------------------------ construção
    private World w;
    private int cx, cy, cz;
    private final List<Block> muros = new ArrayList<>();

    /** Gera os chunks em segundo plano e só então constrói (evita travar o servidor). */
    void carregarEConstruir(int x, int z, CommandSender aviso) {
        World mw = mundo();
        List<java.util.concurrent.CompletableFuture<Chunk>> fut = new ArrayList<>();
        for (int ax = (x - TERRENO - 16) >> 4; ax <= (x + TERRENO + 16) >> 4; ax++)
            for (int az = (z - TERRENO - 16) >> 4; az <= (z + TERRENO + 16) >> 4; az++) fut.add(mw.getChunkAtAsync(ax, az, true));
        java.util.concurrent.CompletableFuture.allOf(fut.toArray(new java.util.concurrent.CompletableFuture[0])).whenComplete((v, err) ->
                Bukkit.getScheduler().runTask(p, () -> {
                    int y = construir(x, z);
                    if (aviso != null) aviso.sendMessage(Component.text("Spawn construído em " + x + " " + y + " " + z + ".", NamedTextColor.GREEN));
                }));
    }

    /** Constrói (ou reconstrói) a praça centrada em x/z. Devolve a altura do piso. */
    int construir(int x, int z) {
        w = mundo();
        cx = x; cz = z;
        muros.clear();
        for (int ax = (x - TERRENO - 8) >> 4; ax <= (x + TERRENO + 8) >> 4; ax++)
            for (int az = (z - TERRENO - 8) >> 4; az <= (z + TERRENO + 8) >> 4; az++) w.getChunkAt(ax, az).load(true);

        // altura do piso: mediana do chão dentro da praça, nunca abaixo do mar
        List<Integer> alturas = new ArrayList<>();
        for (int dx = -PRACA; dx <= PRACA; dx += 3)
            for (int dz = -PRACA; dz <= PRACA; dz += 3)
                if (dx * dx + dz * dz <= PRACA * PRACA) alturas.add(chao(cx + dx, cz + dz));
        Collections.sort(alturas);
        int mediana = alturas.get(alturas.size() / 2);
        cy = Math.max(w.getSeaLevel() + 1, Math.min(mediana + 1, 150));

        terraplanar();
        piso();
        chafariz();
        muroEPortoes();
        estandartes();
        bancos();
        canteiros();
        barracas();
        estradas();
        ligarMuros();
        p.bau.colocar(w, cx, cy, cz);

        PersistentDataContainer d = w.getPersistentDataContainer();
        d.set(kX, PersistentDataType.INTEGER, cx);
        d.set(kY, PersistentDataType.INTEGER, cy);
        d.set(kZ, PersistentDataType.INTEGER, cz);
        Location chegada = new Location(w, cx + 0.5, cy, cz + 10.5, 180, 0);
        w.setSpawnLocation(chegada);
        placa();
        p.getLogger().info("Spawn construído em " + cx + " " + cy + " " + cz + " (protegido num raio de " + raioProtecao() + ").");
        return cy;
    }

    private int chao(int x, int z) {
        Block b = w.getHighestBlockAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES);
        while (b.getY() > w.getMinHeight() + 1 && (b.isLiquid() || Tag.LOGS.isTagged(b.getType()) || !b.getType().isSolid())) b = b.getRelative(BlockFace.DOWN);
        return b.getY();
    }

    private void set(int x, int y, int z, Material m) { w.getBlockAt(x, y, z).setType(m, false); }
    private void set(int x, int y, int z, BlockData d) { w.getBlockAt(x, y, z).setBlockData(d, false); }

    private static int hash(int x, int z) {
        int h = x * 73856093 ^ z * 19349663;
        h ^= h >>> 13; h *= 0x5bd1e995; h ^= h >>> 15;
        return h & 0x7fffffff;
    }

    private void terraplanar() {
        int topo = cy + 28;
        for (int dx = -TERRENO; dx <= TERRENO; dx++)
            for (int dz = -TERRENO; dz <= TERRENO; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > TERRENO) continue;
                int x = cx + dx, z = cz + dz;
                int chao = chao(x, z);
                Block topoOriginal = w.getBlockAt(x, chao, z);
                Material sup = superficie(topoOriginal.getType());
                int alvo;
                if (d <= PRACA + 2) alvo = cy - 1;
                else {
                    double t = (d - (PRACA + 2)) / (TERRENO - PRACA - 2.0);
                    t = t * t * (3 - 2 * t);
                    alvo = (int) Math.round((cy - 1) * (1 - t) + chao * t);
                }
                // fundação: preenche até o alvo (no máximo 40 blocos de pedra para baixo)
                for (int y = alvo - 1, n = 0; y >= w.getMinHeight() && n < 40; y--, n++) {
                    Block b = w.getBlockAt(x, y, z);
                    if (b.getType().isSolid() && !Tag.LEAVES.isTagged(b.getType()) && !Tag.LOGS.isTagged(b.getType()) && y < chao) break;
                    b.setType(d <= PRACA + 2 ? Material.STONE : (alvo - y <= 3 ? Material.DIRT : Material.STONE), false);
                }
                if (d <= PRACA + 2) set(x, alvo, z, Material.STONE_BRICKS);
                else {
                    set(x, alvo, z, sup);
                    if (sup == Material.GRASS_BLOCK && alvo >= w.getSeaLevel() && hash(x, z) % 23 == 0) {
                        Material[] flores = {Material.POPPY, Material.DANDELION, Material.CORNFLOWER, Material.OXEYE_DAISY, Material.AZURE_BLUET};
                        set(x, alvo + 1, z, flores[hash(z, x) % flores.length]);
                        for (int y = alvo + 2; y <= topo; y++) set(x, y, z, Material.AIR);
                        continue;
                    }
                }
                for (int y = alvo + 1; y <= topo; y++) {
                    Block b = w.getBlockAt(x, y, z);
                    if (!b.isEmpty()) b.setType(y <= w.getSeaLevel() - 1 && d > PRACA + 2 && alvo < w.getSeaLevel() - 1 ? Material.WATER : Material.AIR, false);
                }
            }
    }

    private static Material superficie(Material m) {
        return switch (m) {
            case SAND, RED_SAND, SNOW_BLOCK, PODZOL, MYCELIUM, MUD, COARSE_DIRT, TERRACOTTA, GRAVEL, MOSS_BLOCK, ROOTED_DIRT -> m;
            case SANDSTONE -> Material.SAND;
            case RED_SANDSTONE -> Material.RED_SAND;
            case SNOW, POWDER_SNOW -> Material.SNOW_BLOCK;
            default -> Material.GRASS_BLOCK;
        };
    }

    private boolean estrada(int dx, int dz) { return Math.abs(dx) <= 1 || Math.abs(dz) <= 1; }

    private void piso() {
        for (int dx = -PRACA - 1; dx <= PRACA + 1; dx++)
            for (int dz = -PRACA - 1; dz <= PRACA + 1; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > PRACA + 1.2) continue;
                int x = cx + dx, z = cz + dz, h = hash(x, z) % 100;
                Material m;
                if (d <= 8.3 && d > 7.3) m = Material.CHISELED_STONE_BRICKS;
                else if (d <= 7.3) m = h < 12 ? Material.ANDESITE : Material.POLISHED_ANDESITE;
                else if (estrada(dx, dz)) m = Material.SMOOTH_STONE;
                else if (Math.abs(dx) == 2 || Math.abs(dz) == 2) m = Material.POLISHED_ANDESITE;
                else m = h < 14 ? Material.MOSSY_STONE_BRICKS : h < 24 ? Material.CRACKED_STONE_BRICKS : h < 30 ? Material.COBBLESTONE : Material.STONE_BRICKS;
                set(x, cy - 1, z, m);
            }
    }

    private void chafariz() {
        for (int dx = -5; dx <= 5; dx++)
            for (int dz = -5; dz <= 5; dz++) {
                double d = Math.hypot(dx, dz);
                int x = cx + dx, z = cz + dz;
                if (d <= 3.3) {
                    set(x, cy - 1, z, d <= 1.0 ? Material.SEA_LANTERN : Material.PRISMARINE_BRICKS);
                    set(x, cy - 2, z, Material.STONE_BRICKS);
                    if (d > 0.5) set(x, cy, z, Material.WATER);
                } else if (d <= 4.4) {
                    set(x, cy, z, Material.POLISHED_ANDESITE);
                    set(x, cy + 1, z, (Math.abs(dx) + Math.abs(dz)) % 2 == 0 ? Material.STONE_BRICK_SLAB : Material.AIR);
                }
            }
        for (int y = cy; y <= cy + 2; y++) set(cx, y, cz, y == cy + 2 ? Material.CHISELED_STONE_BRICKS : Material.STONE_BRICKS);
        for (BlockFace f : List.of(BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST)) {
            Stairs s = (Stairs) Material.STONE_BRICK_STAIRS.createBlockData();
            s.setFacing(f.getOppositeFace()); s.setHalf(org.bukkit.block.data.Bisected.Half.TOP);
            set(cx + f.getModX(), cy + 2, cz + f.getModZ(), s);
        }
        set(cx, cy + 3, cz, Material.CHISELED_STONE_BRICKS);
        w.getBlockAt(cx, cy + 4, cz).setType(Material.WATER, true);
    }

    private void muroEPortoes() {
        for (int dx = -PRACA - 1; dx <= PRACA + 1; dx++)
            for (int dz = -PRACA - 1; dz <= PRACA + 1; dz++) {
                double d = Math.hypot(dx, dz);
                if (d <= PRACA - 0.4 || d > PRACA + 0.7 || Math.abs(dx) <= 2 || Math.abs(dz) <= 2) continue;
                int x = cx + dx, z = cz + dz, h = hash(x, z) % 100;
                // muralha: dois blocos de pedra e ameias por cima
                set(x, cy, z, h < 18 ? Material.MOSSY_STONE_BRICKS : h < 26 ? Material.CRACKED_STONE_BRICKS : Material.STONE_BRICKS);
                set(x, cy + 1, z, h > 88 ? Material.MOSSY_STONE_BRICKS : Material.STONE_BRICKS);
                if ((x + z) % 2 == 0) { Block b = w.getBlockAt(x, cy + 2, z); b.setType(Material.STONE_BRICK_WALL, false); muros.add(b); }
            }
        for (int k = 0; k < 16; k++) {
            double a = Math.toRadians(k * 22.5 + 11.25);
            int x = cx + (int) Math.round(Math.cos(a) * PRACA), z = cz + (int) Math.round(Math.sin(a) * PRACA);
            if (w.getBlockAt(x, cy, z).getType().isAir()) continue;
            // torreta: pilar mais alto com lampião
            for (int y = cy; y <= cy + 3; y++) set(x, y, z, y == cy + 3 ? Material.CHISELED_STONE_BRICKS : Material.STONE_BRICKS);
            muros.remove(w.getBlockAt(x, cy + 2, z));
            set(x, cy + 4, z, Material.LANTERN);
        }
        String[] nomes = {"Norte", "Leste", "Sul", "Oeste"};
        BlockFace[] faces = {BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST};
        for (int i = 0; i < 4; i++) {
            BlockFace f = faces[i];
            int ox = f.getModX(), oz = f.getModZ(), px = -oz, pz = ox; // perpendicular
            int bx = cx + ox * PRACA, bz = cz + oz * PRACA;
            for (int s = -3; s <= 3; s += 6) {
                for (int y = cy; y <= cy + 5; y++) set(bx + px * s, y, bz + pz * s, y == cy + 5 ? Material.CHISELED_STONE_BRICKS : Material.STONE_BRICKS);
                set(bx + px * s, cy + 6, bz + pz * s, Material.LANTERN);
                // tocha-lampião na frente do pilar
                set(bx + px * s + ox, cy + 3, bz + pz * s + oz, Material.LANTERN);
                set(bx + px * s + ox, cy + 2, bz + pz * s + oz, Material.STONE_BRICK_WALL);
                muros.add(w.getBlockAt(bx + px * s + ox, cy + 2, bz + pz * s + oz));
                set(bx + px * s + ox, cy + 1, bz + pz * s + oz, Material.STONE_BRICK_WALL);
                muros.add(w.getBlockAt(bx + px * s + ox, cy + 1, bz + pz * s + oz));
                set(bx + px * s + ox, cy, bz + pz * s + oz, Material.STONE_BRICK_WALL);
                muros.add(w.getBlockAt(bx + px * s + ox, cy, bz + pz * s + oz));
            }
            for (int s = -2; s <= 2; s++) {
                Stairs st = (Stairs) Material.STONE_BRICK_STAIRS.createBlockData();
                st.setHalf(org.bukkit.block.data.Bisected.Half.TOP);
                st.setFacing(s < 0 ? faceDe(-px, -pz) : faceDe(px, pz));
                if (s == 0) set(bx + px * s, cy + 5, bz + pz * s, Material.STONE_BRICKS);
                else set(bx + px * s, cy + 5, bz + pz * s, Math.abs(s) == 2 ? st : Material.STONE_BRICKS.createBlockData());
                set(bx + px * s, cy + 6, bz + pz * s, Math.abs(s) % 2 == 0 ? Material.STONE_BRICK_SLAB : Material.AIR);
            }
            Lantern lp = (Lantern) Material.LANTERN.createBlockData(); lp.setHanging(true);
            set(bx, cy + 4, bz, lp);
            // estandarte dourado no arco, virado para fora
            Block bn = w.getBlockAt(bx + ox, cy + 5, bz + oz);
            estandarte(bn, f, DyeColor.YELLOW, DyeColor.BLACK, PatternType.CROSS);
            placa(w.getBlockAt(bx + px * 3 + ox, cy + 4, bz + pz * 3 + oz), f, "Portão " + nomes[i], "REINOS", "Spawn protegido", "");
        }
    }

    private static BlockFace faceDe(int x, int z) {
        if (x > 0) return BlockFace.EAST;
        if (x < 0) return BlockFace.WEST;
        return z > 0 ? BlockFace.SOUTH : BlockFace.NORTH;
    }

    private static final Object[][] RACAS = {
            {"Humanos", DyeColor.BLUE, PatternType.HALF_HORIZONTAL}, {"Anões", DyeColor.RED, PatternType.MOJANG},
            {"Gnomos", DyeColor.GREEN, PatternType.FLOWER}, {"Elfos", DyeColor.LIME, PatternType.STRIPE_CENTER},
            {"Elfos Sombrios", DyeColor.PURPLE, PatternType.RHOMBUS}, {"Goblins", DyeColor.ORANGE, PatternType.TRIANGLES_TOP},
            {"Orcs", DyeColor.BROWN, PatternType.SKULL}, {"Meio-gigantes", DyeColor.LIGHT_GRAY, PatternType.BRICKS},
            {"Draconianos", DyeColor.YELLOW, PatternType.CREEPER}, {"Mortos-vivos", DyeColor.BLACK, PatternType.SKULL},
            {"Tritões", DyeColor.CYAN, PatternType.STRIPE_DOWNRIGHT}, {"Licantropos", DyeColor.GRAY, PatternType.SMALL_STRIPES},
            {"Fadas", DyeColor.PINK, PatternType.FLOWER}, {"Múmias", DyeColor.WHITE, PatternType.TRIANGLE_BOTTOM},
            {"Vampiros", DyeColor.MAGENTA, PatternType.CROSS}};

    private void estandartes() {
        int i = 0;
        for (int q = 0; q < 4; q++)
            for (int k = 0; k < 4; k++) {
                double a = Math.toRadians(q * 90 + 18 + k * 18);
                int dx = (int) Math.round(Math.cos(a) * 15), dz = (int) Math.round(Math.sin(a) * 15);
                int x = cx + dx, z = cz + dz;
                for (int y = cy; y <= cy + 3; y++) set(x, y, z, y == cy + 3 ? Material.CHISELED_STONE_BRICKS : Material.STONE_BRICKS);
                set(x, cy + 4, z, Material.LANTERN);
                BlockFace f = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? BlockFace.WEST : BlockFace.EAST) : (dz > 0 ? BlockFace.NORTH : BlockFace.SOUTH);
                Block frente = w.getBlockAt(x + f.getModX(), cy + 3, z + f.getModZ());
                Block baixo = w.getBlockAt(x + f.getModX(), cy + 1, z + f.getModZ());
                if (i < RACAS.length) {
                    Object[] r = RACAS[i];
                    DyeColor cor = (DyeColor) r[1];
                    estandarte(frente, f, cor, cor == DyeColor.YELLOW || cor == DyeColor.WHITE ? DyeColor.BLACK : DyeColor.YELLOW, (PatternType) r[2]);
                    placa(baixo, f, "", (String) r[0], "", "");
                } else {
                    placa(frente, f, "Bem-vindo(a)", "ao REINOS!", "Nada se quebra", "aqui no spawn.");
                    placa(w.getBlockAt(x + f.getModX(), cy + 2, z + f.getModZ()), f, "Funde seu reino", "a " + raioSemReino() + "–" + (raioMaxReino() > 0 ? raioMaxReino() : "∞"), "blocos daqui:", "/reino fundar");
                    placa(baixo, f, "Guia do mundo:", "/mundo guia", "Voltar aqui:", "/spawn");
                }
                i++;
            }
    }

    private void estandarte(Block b, BlockFace f, DyeColor cor, DyeColor detalhe, PatternType simbolo) {
        Material m = Material.valueOf(cor.name() + "_WALL_BANNER");
        Directional d = (Directional) m.createBlockData();
        d.setFacing(f);
        b.setBlockData(d, false);
        if (b.getState() instanceof Banner bn) {
            bn.addPattern(new Pattern(detalhe, simbolo));
            bn.addPattern(new Pattern(detalhe, PatternType.BORDER));
            bn.update(true, false);
        }
    }

    private void placa(Block b, BlockFace f, String... linhas) {
        WallSign d = (WallSign) Material.SPRUCE_WALL_SIGN.createBlockData();
        d.setFacing(f);
        b.setBlockData(d, false);
        if (b.getState() instanceof org.bukkit.block.Sign s) {
            for (int i = 0; i < Math.min(4, linhas.length); i++)
                s.getSide(Side.FRONT).line(i, Component.text(linhas[i], i == 1 ? NamedTextColor.DARK_BLUE : NamedTextColor.BLACK));
            s.setWaxed(true);
            s.update(true, false);
        }
    }

    private void bancos() {
        BlockFace[] faces = {BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST};
        for (BlockFace f : faces) {
            int ox = f.getModX(), oz = f.getModZ(), px = -oz, pz = ox;
            for (int s = -1; s <= 1; s++) {
                Stairs st = (Stairs) Material.SPRUCE_STAIRS.createBlockData();
                st.setFacing(f);
                set(cx + ox * 6 + px * s, cy, cz + oz * 6 + pz * s, st);
            }
            for (int s = -2; s <= 2; s += 4) {
                Directional fim = (Directional) Material.SPRUCE_TRAPDOOR.createBlockData();
                fim.setFacing(faceDe(px * Integer.signum(s), pz * Integer.signum(s)));
                ((TrapDoor) fim).setOpen(true);
                set(cx + ox * 6 + px * s, cy, cz + oz * 6 + pz * s, fim);
            }
        }
    }

    private void canteiros() {
        for (int q = 0; q < 4; q++) {
            double a = Math.toRadians(45 + q * 90);
            int x0 = cx + (int) Math.round(Math.cos(a) * 10), z0 = cz + (int) Math.round(Math.sin(a) * 10);
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++) {
                    int x = x0 + dx, z = z0 + dz;
                    if (Math.abs(dx) == 2 || Math.abs(dz) == 2) set(x, cy, z, Material.STONE_BRICK_SLAB);
                    else {
                        set(x, cy - 1, z, Material.GRASS_BLOCK);
                        if (dx != 0 || dz != 0) {
                            Material[] fl = {Material.POPPY, Material.ALLIUM, Material.CORNFLOWER, Material.LILY_OF_THE_VALLEY, Material.OXEYE_DAISY};
                            set(x, cy, z, fl[(hash(x, z) + q) % fl.length]);
                        }
                    }
                }
            Material tronco = q % 2 == 0 ? Material.OAK_LOG : Material.SPRUCE_LOG;
            Material folha = q % 2 == 0 ? Material.OAK_LEAVES : Material.SPRUCE_LEAVES;
            for (int y = cy; y <= cy + 3; y++) set(x0, y, z0, tronco);
            Leaves lv = (Leaves) folha.createBlockData(); lv.setPersistent(true);
            for (int dx = -2; dx <= 2; dx++)
                for (int dy = 2; dy <= 5; dy++)
                    for (int dz = -2; dz <= 2; dz++) {
                        double dd = Math.sqrt(dx * dx + (dy - 3.5) * (dy - 3.5) * 1.6 + dz * dz);
                        if (dd > 2.3 || (dx == 0 && dz == 0 && dy <= 3)) continue;
                        Block b = w.getBlockAt(x0 + dx, cy + dy, z0 + dz);
                        if (b.isEmpty()) b.setBlockData(lv, false);
                    }
        }
    }

    private void barracas() {
        DyeColor[][] cores = {{DyeColor.RED, DyeColor.WHITE}, {DyeColor.BLUE, DyeColor.WHITE}, {DyeColor.GREEN, DyeColor.YELLOW}, {DyeColor.PURPLE, DyeColor.WHITE}};
        for (int q = 0; q < 4; q++) {
            double a = Math.toRadians(45 + q * 90);
            int x0 = cx + (int) Math.round(Math.cos(a) * 18.5), z0 = cz + (int) Math.round(Math.sin(a) * 18.5);
            int sx = Integer.signum(x0 - cx), sz = Integer.signum(z0 - cz);
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) {
                    int x = x0 + dx, z = z0 + dz;
                    if (Math.abs(dx) == 1 && Math.abs(dz) == 1)
                        for (int y = cy; y <= cy + 2; y++) set(x, y, z, Material.SPRUCE_FENCE);
                    Material la = Material.valueOf(cores[q][(dx + dz + 2) % 2].name() + "_WOOL");
                    set(x, cy + 3, z, la);
                }
            // balcão virado para o centro e barril atrás
            Slab balcao = (Slab) Material.SPRUCE_SLAB.createBlockData(); balcao.setType(Slab.Type.TOP);
            set(x0 - sx, cy, z0, balcao);
            set(x0, cy, z0 - sz, balcao);
            Directional barril = (Directional) Material.BARREL.createBlockData(); barril.setFacing(BlockFace.UP);
            set(x0, cy, z0, barril);
            Lantern lp = (Lantern) Material.LANTERN.createBlockData(); lp.setHanging(true);
            set(x0, cy + 2, z0, lp);
        }
    }

    private void estradas() {
        BlockFace[] faces = {BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST};
        for (BlockFace f : faces) {
            int ox = f.getModX(), oz = f.getModZ(), px = -oz, pz = ox;
            for (int d = PRACA + 1; d <= TERRENO + 14; d++)
                for (int s = -1; s <= 1; s++) {
                    int x = cx + ox * d + px * s, z = cz + oz * d + pz * s;
                    Block topo = w.getHighestBlockAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES);
                    if (topo.isLiquid()) {
                        Slab pt = (Slab) Material.SPRUCE_SLAB.createBlockData(); pt.setType(Slab.Type.TOP);
                        topo.setType(Material.SPRUCE_PLANKS, false);
                        continue;
                    }
                    if (d <= PRACA + 2) { topo.setType(Material.SMOOTH_STONE, false); continue; }
                    Block acima = topo.getRelative(BlockFace.UP);
                    if (!acima.isEmpty() && !acima.getType().isSolid()) acima.setType(Material.AIR, false);
                    if (topo.getType() == Material.GRASS_BLOCK || topo.getType() == Material.DIRT || topo.getType() == Material.PODZOL
                            || topo.getType() == Material.COARSE_DIRT || topo.getType() == Material.MYCELIUM)
                        topo.setType(hash(x, z) % 7 == 0 ? Material.COARSE_DIRT : Material.DIRT_PATH, false);
                    else if (topo.getType() == Material.SAND || topo.getType() == Material.RED_SAND || topo.getType() == Material.SNOW_BLOCK)
                        topo.setType(Material.SMOOTH_SANDSTONE, false);
                }
            for (int d : new int[]{PRACA + 8, PRACA + 18, PRACA + 28})
                for (int s = -2; s <= 2; s += 4) {
                    int x = cx + ox * d + px * s, z = cz + oz * d + pz * s;
                    Block topo = w.getHighestBlockAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES);
                    if (topo.isLiquid()) continue;
                    topo.getRelative(BlockFace.UP).setType(Material.SPRUCE_FENCE, false);
                    topo.getRelative(BlockFace.UP, 2).setType(Material.SPRUCE_FENCE, false);
                    topo.getRelative(BlockFace.UP, 3).setType(Material.LANTERN, false);
                }
        }
    }

    /** Muros colocados sem física aparecem como postes soltos; liga cada um aos vizinhos. */
    private void ligarMuros() {
        for (Block b : muros) {
            if (!(b.getBlockData() instanceof Wall wall)) continue;
            for (BlockFace f : List.of(BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST)) {
                Block v = b.getRelative(f);
                boolean liga = v.getBlockData() instanceof Wall || v.getType() == Material.STONE_BRICKS || v.getType() == Material.CHISELED_STONE_BRICKS;
                wall.setHeight(f, liga ? Wall.Height.LOW : Wall.Height.NONE);
            }
            Block cima = b.getRelative(BlockFace.UP);
            wall.setUp(!cima.isEmpty() || !(wall.getHeight(BlockFace.NORTH) != Wall.Height.NONE && wall.getHeight(BlockFace.SOUTH) != Wall.Height.NONE
                    && wall.getHeight(BlockFace.EAST) == Wall.Height.NONE && wall.getHeight(BlockFace.WEST) == Wall.Height.NONE)
                    && !(wall.getHeight(BlockFace.EAST) != Wall.Height.NONE && wall.getHeight(BlockFace.WEST) != Wall.Height.NONE
                    && wall.getHeight(BlockFace.NORTH) == Wall.Height.NONE && wall.getHeight(BlockFace.SOUTH) == Wall.Height.NONE));
            b.setBlockData(wall, false);
        }
    }

    /** Letreiro flutuante sobre o chafariz (um só). */
    private void placa() {
        if (!construido()) return;
        Location c = centro().add(0.5, 6.2, 0.5);
        for (Entity e : c.getWorld().getNearbyEntities(c, 4, 4, 4))
            if (e.getPersistentDataContainer().has(kHolo, PersistentDataType.BYTE)) return;
        c.getWorld().spawn(c, TextDisplay.class, t -> {
            t.text(Component.text("⚜ REINOS ⚜", NamedTextColor.GOLD, TextDecoration.BOLD)
                    .append(Component.newline())
                    .append(Component.text("Spawn protegido · /mundo guia", NamedTextColor.YELLOW).decoration(TextDecoration.BOLD, false)));
            t.setBillboard(Display.Billboard.CENTER);
            t.setShadowed(true);
            t.setPersistent(true);
            t.setBackgroundColor(Color.fromARGB(110, 0, 0, 0));
            t.getPersistentDataContainer().set(kHolo, PersistentDataType.BYTE, (byte) 1);
        });
    }

    // ------------------------------------------------------------ proteção
    private void negar(Player pl) { if (pl != null) pl.sendActionBar(Component.text("O spawn é protegido: nada pode ser quebrado ou construído aqui.", NamedTextColor.RED)); }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void quebrar(BlockBreakEvent e) { if (protegido(e.getBlock()) && !livre(e.getPlayer())) { e.setCancelled(true); negar(e.getPlayer()); } }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void colocar(BlockPlaceEvent e) { if (protegido(e.getBlock()) && !livre(e.getPlayer())) { e.setCancelled(true); negar(e.getPlayer()); } }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void balde(PlayerBucketEmptyEvent e) { if (protegido(e.getBlockClicked().getRelative(e.getBlockFace())) && !livre(e.getPlayer())) { e.setCancelled(true); negar(e.getPlayer()); } }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void baldeEncher(PlayerBucketFillEvent e) { if (protegido(e.getBlockClicked()) && !livre(e.getPlayer())) { e.setCancelled(true); negar(e.getPlayer()); } }

    @EventHandler(priority = EventPriority.LOW)
    public void usar(PlayerInteractEvent e) {
        Block b = e.getClickedBlock();
        if (b == null || !protegido(b) || livre(e.getPlayer())) return;
        if (e.getAction() == org.bukkit.event.block.Action.PHYSICAL) { e.setCancelled(true); return; }
        if (e.getAction() != org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK) return;
        Material m = b.getType();
        // portas, portões, botões e alavancas podem ser usados; o resto (baús, barris, placas, vasos, fogueiras…) não
        boolean livreUso = Tag.DOORS.isTagged(m) || Tag.FENCE_GATES.isTagged(m) || Tag.BUTTONS.isTagged(m) || m == Material.LEVER || Tag.STAIRS.isTagged(m) || Tag.SLABS.isTagged(m);
        if (!livreUso) e.setUseInteractedBlock(org.bukkit.event.Event.Result.DENY);
        if (e.getItem() != null && (e.getItem().getType().name().endsWith("_SPAWN_EGG") || e.getItem().getType() == Material.BONE_MEAL
                || e.getItem().getType() == Material.FLINT_AND_STEEL || e.getItem().getType() == Material.FIRE_CHARGE || e.getItem().getType().name().endsWith("BOAT")
                || e.getItem().getType().name().endsWith("MINECART") || e.getItem().getType() == Material.ARMOR_STAND || e.getItem().getType() == Material.END_CRYSTAL))
            e.setUseItemInHand(org.bukkit.event.Event.Result.DENY);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void abrirPlaca(PlayerSignOpenEvent e) { if (protegido(e.getSign().getBlock()) && !livre(e.getPlayer())) e.setCancelled(true); }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void entidade(PlayerInteractEntityEvent e) {
        Entity en = e.getRightClicked();
        if ((en instanceof Hanging || en instanceof ArmorStand) && protegido(en.getLocation()) && !livre(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void suporte(PlayerArmorStandManipulateEvent e) { if (protegido(e.getRightClicked().getLocation()) && !livre(e.getPlayer())) e.setCancelled(true); }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void quadroQuebra(HangingBreakEvent e) {
        if (!protegido(e.getEntity().getLocation())) return;
        if (e instanceof org.bukkit.event.hanging.HangingBreakByEntityEvent be && be.getRemover() instanceof Player pl && livre(pl)) return;
        e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void quadroPoe(HangingPlaceEvent e) { if (protegido(e.getEntity().getLocation()) && !livre(e.getPlayer())) e.setCancelled(true); }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void explosao(EntityExplodeEvent e) { e.blockList().removeIf(this::protegido); }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void explosaoBloco(BlockExplodeEvent e) { e.blockList().removeIf(this::protegido); }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void queimar(BlockBurnEvent e) { if (protegido(e.getBlock())) e.setCancelled(true); }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void acender(BlockIgniteEvent e) { if (protegido(e.getBlock()) && !livre(e.getPlayer())) e.setCancelled(true); }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void espalhar(BlockSpreadEvent e) { if (protegido(e.getBlock()) && e.getSource().getType() == Material.FIRE) e.setCancelled(true); }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void folhas(LeavesDecayEvent e) { if (protegido(e.getBlock())) e.setCancelled(true); }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void adubo(BlockFertilizeEvent e) { if (protegido(e.getBlock()) && !livre(e.getPlayer())) e.setCancelled(true); }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void liquido(BlockFromToEvent e) { if (protegido(e.getToBlock()) && !protegido(e.getBlock())) e.setCancelled(true); }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void pistao(BlockPistonExtendEvent e) {
        if (protegido(e.getBlock().getRelative(e.getDirection())) || e.getBlocks().stream().anyMatch(b -> protegido(b) || protegido(b.getRelative(e.getDirection())))) e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void pistaoVolta(BlockPistonRetractEvent e) { if (e.getBlocks().stream().anyMatch(this::protegido)) e.setCancelled(true); }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void mudarBloco(EntityChangeBlockEvent e) {
        if (!protegido(e.getBlock())) return;
        if (e.getEntity() instanceof Player pl && livre(pl)) return;
        e.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void crescer(StructureGrowEvent e) { e.getBlocks().removeIf(s -> protegido(s.getLocation())); }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void pvp(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Player) && !(e.getEntity() instanceof Tameable t && t.isTamed()) && !(e.getEntity() instanceof Villager) && !(e.getEntity() instanceof Hanging) && !(e.getEntity() instanceof ArmorStand)) return;
        if (!protegido(e.getEntity().getLocation())) return;
        Entity d = e.getDamager();
        Player atacante = d instanceof Player pl ? pl : d instanceof Projectile pr && pr.getShooter() instanceof Player pl2 ? pl2 : null;
        if (atacante == null && d instanceof AreaEffectCloud n && n.getSource() instanceof Player pl3) atacante = pl3;
        if (atacante == null || livre(atacante)) return;
        e.setCancelled(true);
        atacante.sendActionBar(Component.text("Sem combate no spawn.", NamedTextColor.RED));
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void pocao(PotionSplashEvent e) {
        ProjectileSource s = e.getPotion().getShooter();
        if (!(s instanceof Player)) return;
        for (LivingEntity l : e.getAffectedEntities())
            if (l instanceof Player && l != s && protegido(l.getLocation())) e.setIntensity(l, 0);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void monstros(CreatureSpawnEvent e) {
        if (!(e.getEntity() instanceof Enemy)) return;
        CreatureSpawnEvent.SpawnReason r = e.getSpawnReason();
        if (r == CreatureSpawnEvent.SpawnReason.CUSTOM || r == CreatureSpawnEvent.SpawnReason.COMMAND) return;
        if (ativo() && distancia(e.getLocation()) <= raioProtecao() + 16) e.setCancelled(true);
    }

    // ------------------------------------------------------------ reinos longe do spawn
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void fundar(PlayerCommandPreprocessEvent e) {
        if (!ativo()) return;
        String m = e.getMessage().toLowerCase(Locale.ROOT).trim().replaceAll("\\s+", " ");
        if (!(m.startsWith("/reino fundar") || m.startsWith("/reinos:reino fundar"))) return;
        double d = distancia(e.getPlayer().getLocation());
        int max = raioMaxReino();
        if (max > 0 && d > max) {
            e.setCancelled(true);
            e.getPlayer().sendMessage(Component.text("Longe demais do spawn para fundar um reino. Volte "
                    + (int) Math.ceil(d - max) + " blocos (reinos ficam entre " + raioSemReino() + " e " + max + " blocos do spawn).", NamedTextColor.RED));
            return;
        }
        if (d >= raioSemReino()) return;
        e.setCancelled(true);
        e.getPlayer().sendMessage(Component.text("Muito perto do spawn para fundar um reino. Afaste-se mais "
                + (int) Math.ceil(raioSemReino() - d) + " blocos (o mínimo é " + raioSemReino() + " blocos do spawn).", NamedTextColor.RED));
    }

    /** Para o REINOS ou outros plugins consultarem. */
    public boolean podeFundar(Location l) { if (!ativo()) return true; double d = distancia(l); return d >= raioSemReino() && (raioMaxReino() <= 0 || d <= raioMaxReino()); }

    // ------------------------------------------------------------ avisos de fronteira, chegada e /spawn
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void andar(PlayerMoveEvent e) {
        if (!ativo() || (e.getFrom().getBlockX() == e.getTo().getBlockX() && e.getFrom().getBlockZ() == e.getTo().getBlockZ())) return;
        Player pl = e.getPlayer();
        double d = distancia(e.getTo());
        int z = d <= raioProtecao() ? 0 : d < raioSemReino() ? 1 : (raioMaxReino() > 0 && d > raioMaxReino()) ? 3 : 2;
        Integer antes = zona.put(pl.getUniqueId(), z);
        if (antes == null || antes == z) return;
        if (z == 0) pl.sendActionBar(Component.text("Você entrou no spawn protegido", NamedTextColor.GREEN));
        else if (antes == 0) pl.sendActionBar(Component.text("Você saiu do spawn protegido. Reinos só a " + raioSemReino() + " blocos daqui.", NamedTextColor.YELLOW));
        else if (z == 3) pl.sendActionBar(Component.text("Longe demais do spawn para fundar reino (máximo " + raioMaxReino() + " blocos)", NamedTextColor.YELLOW));
        else if (z == 2) pl.sendActionBar(Component.text("Daqui em diante você pode fundar seu reino (/reino fundar)", NamedTextColor.GOLD));
        else pl.sendActionBar(Component.text("Perto demais do spawn para fundar reino", NamedTextColor.YELLOW));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void andarViagem(PlayerMoveEvent e) {
        BukkitTask t = viagens.get(e.getPlayer().getUniqueId());
        if (t != null && inicioViagem.containsKey(e.getPlayer().getUniqueId())
                && e.getTo().toVector().distanceSquared(inicioViagem.get(e.getPlayer().getUniqueId())) > 1.0) cancelarViagem(e.getPlayer(), "Você se moveu.");
    }

    @EventHandler
    public void entrar(PlayerJoinEvent e) {
        Player pl = e.getPlayer();
        zona.put(pl.getUniqueId(), (int) Math.signum(Math.max(0, distancia(pl.getLocation()) - raioProtecao())));
        if (!pl.hasPlayedBefore() && ativo() && construido()) {
            Location l = pontoDeChegada();
            Bukkit.getScheduler().runTask(p, () -> pl.teleport(l));
        }
    }

    @EventHandler
    public void sair(PlayerQuitEvent e) { zona.remove(e.getPlayer().getUniqueId()); cancelarViagem(e.getPlayer(), null); }

    @EventHandler(priority = EventPriority.HIGH)
    public void renascer(PlayerRespawnEvent e) {
        if (!ativo() || !construido() || e.isBedSpawn() || e.isAnchorSpawn()) return;
        if (!e.getRespawnLocation().getWorld().equals(mundo())) return;
        e.setRespawnLocation(pontoDeChegada());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void teleporte(PlayerTeleportEvent e) {
        Player pl = e.getPlayer();
        if (viagens.containsKey(pl.getUniqueId()) && e.getFrom().distanceSquared(e.getTo()) > 4) cancelarViagem(pl, "Você se moveu.");
    }

    @EventHandler(ignoreCancelled = true)
    public void ferido(EntityDamageEvent e) { if (e.getEntity() instanceof Player pl && viagens.containsKey(pl.getUniqueId())) cancelarViagem(pl, "Você levou dano."); }

    private void cancelarViagem(Player pl, String motivo) {
        BukkitTask t = viagens.remove(pl.getUniqueId());
        inicioViagem.remove(pl.getUniqueId());
        if (t == null) return;
        t.cancel();
        if (motivo != null) pl.sendActionBar(Component.text("Viagem ao spawn cancelada: " + motivo, NamedTextColor.RED));
    }

    void irAoSpawn(Player pl) {
        if (!ativo()) { pl.sendMessage(Component.text("O spawn está desligado.", NamedTextColor.RED)); return; }
        cancelarViagem(pl, null);
        int espera = Math.max(0, p.getConfig().getInt("spawn.espera-segundos", 5));
        if (espera == 0 || livre(pl)) { pl.teleport(pontoDeChegada()); return; }
        pl.sendMessage(Component.text("Indo ao spawn em " + espera + " segundos. Não se mova.", NamedTextColor.YELLOW));
        Vector inicio = pl.getLocation().toVector();
        inicioViagem.put(pl.getUniqueId(), inicio);
        final int[] n = {espera};
        viagens.put(pl.getUniqueId(), Bukkit.getScheduler().runTaskTimer(p, () -> {
            if (!pl.isOnline()) { cancelarViagem(pl, null); return; }
            if (pl.getLocation().toVector().distanceSquared(inicio) > 1.0) { cancelarViagem(pl, "Você se moveu."); return; }
            if (--n[0] <= 0) {
                viagens.remove(pl.getUniqueId()).cancel();
                inicioViagem.remove(pl.getUniqueId());
                pl.teleport(pontoDeChegada());
                pl.playSound(pl.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 0.6f, 1.2f);
            } else pl.sendActionBar(Component.text("Spawn em " + n[0] + "…", NamedTextColor.YELLOW));
        }, 20, 20));
    }

    final class ComandoSpawn implements BasicCommand {
        @Override
        public void execute(CommandSourceStack src, String[] a) {
            if (src.getSender() instanceof Player pl) irAoSpawn(pl);
            else src.getSender().sendMessage("Só jogadores.");
        }
        @Override
        public boolean canUse(CommandSender s) { return true; }
    }

    /** /mundo spawn [info|reconstruir|aqui] */
    void comandoAdmin(CommandSender s, String[] a, boolean adm) {
        String sub = a.length > 1 ? a[1].toLowerCase(Locale.ROOT) : "info";
        Location c = centro();
        switch (sub) {
            case "reconstruir", "aqui" -> {
                if (!adm) { s.sendMessage(Component.text("Só administradores.", NamedTextColor.RED)); return; }
                int x = c.getBlockX(), z = c.getBlockZ();
                if (sub.equals("aqui")) {
                    if (!(s instanceof Player pl) || !pl.getWorld().equals(mundo())) { s.sendMessage(Component.text("Use no mundo principal.", NamedTextColor.RED)); return; }
                    x = pl.getLocation().getBlockX(); z = pl.getLocation().getBlockZ();
                }
                for (Entity e : c.getWorld().getNearbyEntities(c.clone().add(0.5, 6, 0.5), 4, 6, 4))
                    if (e.getPersistentDataContainer().has(kHolo, PersistentDataType.BYTE)) e.remove();
                s.sendMessage(Component.text("Construindo o spawn…", NamedTextColor.YELLOW));
                carregarEConstruir(x, z, s);
            }
            default -> {
                s.sendMessage(Component.text("Spawn: " + (ativo() ? "ligado" : "desligado") + " · centro " + c.getBlockX() + " " + c.getBlockY() + " " + c.getBlockZ()
                        + (construido() ? " (praça construída)" : " (sem praça)"), NamedTextColor.GOLD));
                s.sendMessage(Component.text("Protegido até " + raioProtecao() + " blocos · reinos só a partir de " + raioSemReino() + " blocos", NamedTextColor.YELLOW));
                if (s instanceof Player pl) s.sendMessage(Component.text("Você está a " + (int) distancia(pl.getLocation()) + " blocos do centro.", NamedTextColor.GRAY));
                if (adm) s.sendMessage(Component.text("/mundo spawn reconstruir · /mundo spawn aqui (move a praça para onde você está)", NamedTextColor.GRAY));
            }
        }
    }
}
