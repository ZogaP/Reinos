package br.reinos.mundo;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import java.util.*;
import net.kyori.adventure.key.Key;
import org.bukkit.HeightMap;
import org.bukkit.Material;
import org.bukkit.Registry;
import org.bukkit.block.Biome;
import org.bukkit.generator.*;
import org.bukkit.util.noise.SimplexNoiseGenerator;

/**
 * Gerador do mundo: relevo, cavernas, minérios, estruturas e mobs são todos do vanilla.
 * Só troca parte de alguns biomas vanilla pelos biomas das raças (regiões grandes, por ruído)
 * e ajusta a superfície deles.
 */
public final class Gerador extends ChunkGenerator {
    private final MundoPlugin p;

    public Gerador(MundoPlugin p) { this.p = p; }

    @Override public boolean shouldGenerateNoise() { return true; }
    @Override public boolean shouldGenerateSurface() { return true; }
    @Override public boolean shouldGenerateCaves() { return true; }
    @Override public boolean shouldGenerateDecorations() { return true; }
    @Override public boolean shouldGenerateMobs() { return true; }
    @Override public boolean shouldGenerateStructures() { return true; }

    @Override
    public BiomeProvider getDefaultBiomeProvider(WorldInfo info) { return new Biomas(p, info.getSeed()); }

    @Override
    public List<BlockPopulator> getDefaultPopulators(org.bukkit.World w) { return List.of(new Superficie(p)); }

    /** Região de raça: o bioma custom e de quais vanilla ele pode tomar o lugar. */
    record Regiao(String id, Biome bioma, Set<Biome> substitui, SimplexNoiseGenerator ruido) {}

    static Biome bioma(String chave) {
        Registry<Biome> reg = RegistryAccess.registryAccess().getRegistry(RegistryKey.BIOME);
        return reg.get(Key.key(chave.contains(":") ? chave : "minecraft:" + chave));
    }

    public static final class Biomas extends BiomeProvider {
        private final List<Regiao> regioes = new ArrayList<>();
        private final Map<Biome, List<Regiao>> porVanilla = new HashMap<>();
        private final double limiar, escala;

        Biomas(MundoPlugin p, long semente) {
            limiar = p.getConfig().getDouble("biomas.limiar", 0.0);
            escala = Math.max(64, p.getConfig().getDouble("biomas.escala", 520));
            int k = 0;
            for (var e : p.catalogo.biomas.entrySet()) {
                Biome b = bioma(MundoPlugin.NS + ":" + e.getKey());
                if (b == null) { p.getLogger().warning("Bioma " + e.getKey() + " não está registrado (datapack não carregou?)"); continue; }
                Set<Biome> sub = new HashSet<>();
                for (String v : Catalogo.lista(e.getValue(), "substitui")) { Biome vb = bioma(v); if (vb != null) sub.add(vb); }
                Regiao r = new Regiao(e.getKey(), b, sub, new SimplexNoiseGenerator(semente * 31 + 7919L * ++k));
                regioes.add(r);
                for (Biome vb : sub) porVanilla.computeIfAbsent(vb, x -> new ArrayList<>()).add(r);
            }
        }

        @Override
        public Biome getBiome(WorldInfo info, int x, int y, int z) {
            Biome v = info.vanillaBiomeProvider().getBiome(info, x, y, z);
            List<Regiao> rs = porVanilla.get(v);
            if (rs == null) return v;
            for (Regiao r : rs) if (r.ruido().noise(x / escala, z / escala) > limiar) return r.bioma();
            return v;
        }

        @Override
        public Biome getBiome(WorldInfo info, int x, int y, int z, BiomeParameterPoint pp) { return getBiome(info, x, y, z); }

        @Override
        public List<Biome> getBiomes(WorldInfo info) {
            // não usar info.vanillaBiomeProvider() aqui: ele ainda não existe enquanto o mundo é criado
            Registry<Biome> reg = RegistryAccess.registryAccess().getRegistry(RegistryKey.BIOME);
            LinkedHashSet<Biome> todos = new LinkedHashSet<>(reg.getTagValues(io.papermc.paper.registry.tag.TagKey.create(RegistryKey.BIOME, Key.key("minecraft:is_overworld"))));
            for (Regiao r : regioes) todos.add(r.bioma());
            return new ArrayList<>(todos);
        }
    }

    /** Troca a cobertura do chão dos biomas de raça (o vanilla poria grama comum neles). */
    static final class Superficie extends BlockPopulator {
        private static final Set<Material> SOLO = EnumSet.of(Material.GRASS_BLOCK, Material.DIRT, Material.GRAVEL, Material.SAND,
                Material.CLAY, Material.PODZOL, Material.COARSE_DIRT, Material.MUD, Material.STONE);
        private final Map<Biome, List<Map.Entry<Material, Double>>> regras = new HashMap<>();

        Superficie(MundoPlugin p) {
            for (var e : p.catalogo.biomas.entrySet()) {
                JsonObject b = e.getValue();
                if (!b.has("superficie") || !b.get("superficie").isJsonArray()) continue;
                Biome bio = bioma(MundoPlugin.NS + ":" + e.getKey());
                if (bio == null) continue;
                List<Map.Entry<Material, Double>> l = new ArrayList<>();
                for (var el : b.getAsJsonArray("superficie")) {
                    JsonArray par = el.getAsJsonArray();
                    Material m = Material.matchMaterial(par.get(0).getAsString());
                    if (m != null) l.add(Map.entry(m, par.get(1).getAsDouble()));
                }
                regras.put(bio, l);
            }
        }

        @Override
        public void populate(WorldInfo info, Random rnd, int cx, int cz, LimitedRegion reg) {
            if (regras.isEmpty()) return;
            for (int dx = 0; dx < 16; dx++) for (int dz = 0; dz < 16; dz++) {
                int x = (cx << 4) + dx, z = (cz << 4) + dz;
                int y = reg.getHighestBlockYAt(x, z, HeightMap.OCEAN_FLOOR);
                for (int k = 0; k < 3 && y > info.getMinHeight(); k++, y--) {
                    Material atual = reg.getType(x, y, z);
                    if (atual.isAir() || atual == Material.WATER) continue;
                    if (!SOLO.contains(atual)) break;
                    List<Map.Entry<Material, Double>> l = regras.get(reg.getBiome(x, y, z));
                    if (l == null) break;
                    double r = rnd.nextDouble(), acc = 0;
                    for (var e : l) {
                        acc += e.getValue();
                        if (r < acc) {
                            // pedra só troca a superfície exposta de grama/terra, não paredões
                            if (atual == Material.STONE && e.getKey() != Material.GRAVEL) break;
                            reg.setType(x, y, z, e.getKey());
                            Material acima = reg.getType(x, y + 1, z);
                            if (acima == Material.SHORT_GRASS || acima == Material.TALL_GRASS || acima == Material.FERN) {
                                if (!e.getKey().name().contains("DIRT") && e.getKey() != Material.MUD && e.getKey() != Material.MOSS_BLOCK && e.getKey() != Material.PODZOL)
                                    reg.setType(x, y + 1, z, Material.AIR);
                            }
                            break;
                        }
                    }
                    break;
                }
            }
        }
    }
}
