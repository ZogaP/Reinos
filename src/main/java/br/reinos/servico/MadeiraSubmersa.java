package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.persistence.PersistentDataType;

/**
 * Madeira Específica dos Tritões que Nasce Embaixo d'Água (Árvores Abissais):
 *  - Nasce naturalmente no fundo de oceanos e mares (tanto em chunks novos quanto ao explorar oceanos existentes!).
 *  - Tronco Abissal (WARPED_STEM): funciona em todas as receitas de madeira, conta como "madeira" no estoque do reino
 *    e funciona com TreeCapitator! Tritões têm 40% de chance de bônus (+1 tronco) ao colher embaixo d'água.
 *  - Broto Abissal: dropa ao cortar Árvores Abissais (30%) ou pode ser craftado (Alga + Prismarinho + Muda de Carvalho).
 *    Plante clicando direito no fundo do mar embaixo d'água (cresce em ~45s ou na hora com Farinha de Osso)!
 */
public final class MadeiraSubmersa implements Listener {

    private static final Set<Material> SOLO_MARINHO = Set.of(
            Material.SAND, Material.GRAVEL, Material.DIRT, Material.CLAY,
            Material.MUD, Material.STONE, Material.PRISMARINE, Material.DARK_PRISMARINE,
            Material.SANDSTONE, Material.MOSS_BLOCK
    );

    private final ReinosPlugin p;
    public final NamespacedKey kBroto;
    public final NamespacedKey kChunkGerado;
    private final Map<Location, Long> brotosPlantados = new HashMap<>();

    public MadeiraSubmersa(ReinosPlugin p) {
        this.p = p;
        this.kBroto = new NamespacedKey(p, "broto_abissal");
        this.kChunkGerado = new NamespacedKey(p, "arvores_abissais_v1");
    }

    public void iniciar() {
        registrarReceita();
        Bukkit.getPluginManager().registerEvents(this, p);
        Bukkit.getScheduler().runTaskTimer(p, this::tiqueBrotos, 40L, 40L);
        Bukkit.getScheduler().runTaskTimer(p, this::semearOceanosPertoDeJogadores, 120L, 120L);
    }

    public ItemStack criarBroto(int qtd) {
        ItemStack it = new ItemStack(Material.WARPED_FUNGUS, Math.max(1, qtd));
        it.setData(DataComponentTypes.ITEM_NAME, Component.text("🌱 Broto Abissal", NamedTextColor.AQUA));
        it.setData(DataComponentTypes.LORE, ItemLore.lore(List.of(
                Component.text("Muda submersa exclusiva dos oceanos (Tritões).", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                Component.text("• Clique direito no fundo do mar embaixo d'água para plantar!", NamedTextColor.GREEN).decoration(TextDecoration.ITALIC, false),
                Component.text("• Use Farinha de Osso para crescer instantaneamente!", NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false)
        )));
        it.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
        it.editMeta(m -> m.getPersistentDataContainer().set(kBroto, PersistentDataType.BYTE, (byte) 1));
        return it;
    }

    public boolean ehBroto(ItemStack it) {
        return it != null && it.hasItemMeta() && it.getItemMeta().getPersistentDataContainer().has(kBroto, PersistentDataType.BYTE);
    }

    private void registrarReceita() {
        NamespacedKey rk = new NamespacedKey(p, "receita_broto_abissal");
        Bukkit.removeRecipe(rk);
        ShapelessRecipe rec = new ShapelessRecipe(rk, criarBroto(2));
        rec.addIngredient(Material.KELP);
        rec.addIngredient(Material.PRISMARINE_SHARD);
        rec.addIngredient(Material.OAK_SAPLING);
        Bukkit.addRecipe(rec);
    }

    public static boolean ehSoloMarinho(Material m) {
        return m != null && SOLO_MARINHO.contains(m);
    }

    public static boolean ehBiomaOceano(Biome b) {
        if (b == null) return false;
        String k = b.getKey().getKey().toLowerCase(Locale.ROOT);
        return k.contains("ocean");
    }

    // ------------------------------------------------------------------ Geração natural embaixo d'água

    @EventHandler
    public void chunkCarregou(ChunkLoadEvent e) {
        if (e.getWorld().getEnvironment() != World.Environment.NORMAL) return;
        tentarSemearChunk(e.getChunk());
    }

    private void semearOceanosPertoDeJogadores() {
        for (Player pl : Bukkit.getOnlinePlayers()) {
            if (pl.getWorld().getEnvironment() != World.Environment.NORMAL) continue;
            if (!pl.isInWater()) continue;
            Chunk c = pl.getLocation().getChunk();
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    if (pl.getWorld().isChunkLoaded(c.getX() + dx, c.getZ() + dz)) {
                        tentarSemearChunk(pl.getWorld().getChunkAt(c.getX() + dx, c.getZ() + dz));
                    }
                }
            }
        }
    }

    private void tentarSemearChunk(Chunk ch) {
        if (ch.getPersistentDataContainer().has(kChunkGerado, PersistentDataType.BYTE)) return;
        ch.getPersistentDataContainer().set(kChunkGerado, PersistentDataType.BYTE, (byte) 1);

        World w = ch.getWorld();
        int bx = (ch.getX() << 4) + 8;
        int bz = (ch.getZ() << 4) + 8;
        if (!ehBiomaOceano(w.getBiome(bx, 55, bz))) return;
        // ~28% dos chunks de oceano geram 1 ou 2 Árvores Abissais naturais
        if (ThreadLocalRandom.current().nextDouble() > 0.28) return;

        int qtd = ThreadLocalRandom.current().nextInt(1, 3);
        for (int i = 0; i < qtd; i++) {
            int x = (ch.getX() << 4) + ThreadLocalRandom.current().nextInt(3, 13);
            int z = (ch.getZ() << 4) + ThreadLocalRandom.current().nextInt(3, 13);
            if (p.bloqueadoNoSpawn(null, new Location(w, x, 50, z))) continue;
            Block fundo = acharFundoMarinho(w, x, z);
            if (fundo != null) {
                crescerArvore(fundo.getRelative(0, 1, 0));
            }
        }
    }

    private Block acharFundoMarinho(World w, int x, int z) {
        int nivelMar = w.getSeaLevel();
        for (int y = nivelMar - 5; y >= Math.max(w.getMinHeight() + 5, 25); y--) {
            Block b = w.getBlockAt(x, y, z);
            if (ehSoloMarinho(b.getType()) && b.getRelative(0, 1, 0).getType() == Material.WATER
                    && b.getRelative(0, 5, 0).getType() == Material.WATER) {
                return b;
            }
        }
        return null;
    }

    /** Constrói uma Árvore Abissal submersa substituindo APENAS blocos de água. */
    public boolean crescerArvore(Block baseAgua) {
        if (baseAgua == null) return false;
        Material bt = baseAgua.getType();
        if (bt != Material.WATER && bt != Material.SEA_PICKLE) return false;
        World w = baseAgua.getWorld();
        int altura = ThreadLocalRandom.current().nextInt(4, 7);
        int x = baseAgua.getX(), y = baseAgua.getY(), z = baseAgua.getZ();

        // Garante coluna submersa
        for (int dy = 1; dy <= altura + 1; dy++) {
            if (w.getBlockAt(x, y + dy, z).getType() != Material.WATER) return false;
        }
        // Tronco submerso (WARPED_STEM)
        for (int dy = 0; dy < altura; dy++) {
            Block tr = w.getBlockAt(x, y + dy, z);
            if (tr.getType() == Material.WATER || tr.getType() == Material.SEA_PICKLE) {
                tr.setType(Material.WARPED_STEM, false);
            }
        }
        // Copa luminosa de coral/folhagem abissal (WARPED_WART_BLOCK + 1 SEA_LANTERN no topo)
        int topoY = y + altura;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                Block f = w.getBlockAt(x + dx, topoY - 1, z + dz);
                if (f.getType() == Material.WATER) f.setType(Material.WARPED_WART_BLOCK, false);
            }
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                Block f = w.getBlockAt(x + dx, topoY, z + dz);
                if (f.getType() == Material.WATER) {
                    f.setType((dx == 0 && dz == 0) ? Material.SEA_LANTERN : Material.WARPED_WART_BLOCK, false);
                }
            }
        }
        Block ponta = w.getBlockAt(x, topoY + 1, z);
        if (ponta.getType() == Material.WATER) ponta.setType(Material.WARPED_WART_BLOCK, false);
        return true;
    }

    // ------------------------------------------------------------------ Plantio, Bone Meal e Colheita

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void plantarOuAdubar(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND || e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Block b = e.getClickedBlock();
        if (b == null) return;
        Player pl = e.getPlayer();
        ItemStack mao = pl.getInventory().getItemInMainHand();

        // 1. Adubar Broto Abissal com Farinha de Osso -> cresce na hora!
        if (mao.getType() == Material.BONE_MEAL && b.getType() == Material.SEA_PICKLE && brotosPlantados.containsKey(b.getLocation())) {
            e.setCancelled(true);
            if (crescerArvore(b)) {
                brotosPlantados.remove(b.getLocation());
                if (pl.getGameMode() != GameMode.CREATIVE) mao.setAmount(mao.getAmount() - 1);
                b.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, b.getLocation().add(0.5, 1.0, 0.5), 18, 0.6, 0.8, 0.6);
                pl.playSound(b.getLocation(), Sound.ITEM_BONE_MEAL_USE, 0.9f, 1.1f);
            }
            return;
        }

        // 2. Plantar Broto Abissal no fundo do mar
        if (!ehBroto(mao)) return;
        e.setCancelled(true);
        if (!ehSoloMarinho(b.getType())) {
            pl.sendActionBar(Component.text("Plante o Broto Abissal sobre areia, cascalho, terra, argila ou prismarinho embaixo d'água!", NamedTextColor.RED));
            return;
        }
        Block acima = b.getRelative(0, 1, 0);
        if (acima.getType() != Material.WATER || b.getRelative(0, 5, 0).getType() != Material.WATER) {
            pl.sendActionBar(Component.text("Precisa estar embaixo d'água (pelo menos 5 blocos de profundidade)!", NamedTextColor.RED));
            return;
        }
        if (p.bloqueadoNoSpawn(pl, acima.getLocation())) return;
        Dados.Reino dono = p.reinos.reinoEm(acima.getWorld().getName(), acima.getX(), acima.getZ());
        if (dono != null && !p.reinos.temAcesso(pl.getUniqueId(), dono) && !pl.hasPermission("reinos.admin.territorio")) return;

        acima.setType(Material.SEA_PICKLE, true);
        brotosPlantados.put(acima.getLocation(), System.currentTimeMillis() + 45_000L);
        if (pl.getGameMode() != GameMode.CREATIVE) mao.setAmount(mao.getAmount() - 1);
        pl.playSound(acima.getLocation(), Sound.BLOCK_WET_GRASS_PLACE, 0.8f, 1.2f);
        pl.sendActionBar(Component.text("🌱 Broto Abissal plantado! Cresce em ~45s (ou use Farinha de Osso).", NamedTextColor.AQUA));
    }

    private void tiqueBrotos() {
        long agora = System.currentTimeMillis();
        Iterator<Map.Entry<Location, Long>> it = brotosPlantados.entrySet().iterator();
        while (it.hasNext()) {
            var e = it.next();
            Location l = e.getKey();
            if (l.getWorld() == null || !l.getWorld().isChunkLoaded(l.getBlockX() >> 4, l.getBlockZ() >> 4)) continue;
            if (l.getBlock().getType() != Material.SEA_PICKLE) { it.remove(); continue; }
            if (agora >= e.getValue()) {
                crescerArvore(l.getBlock());
                it.remove();
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void colherMadeiraAbissal(BlockBreakEvent e) {
        Player pl = e.getPlayer();
        if (pl.getGameMode() != GameMode.SURVIVAL) return;
        Block b = e.getBlock();
        if (b.getType() != Material.WARPED_STEM) return;

        // Verifica se é submerso (cercado por água)
        boolean submerso = b.getRelative(1, 0, 0).getType() == Material.WATER
                || b.getRelative(-1, 0, 0).getType() == Material.WATER
                || b.getRelative(0, 0, 1).getType() == Material.WATER
                || b.getRelative(0, 0, -1).getType() == Material.WATER
                || b.getRelative(0, 1, 0).getType() == Material.WATER;
        if (!submerso) return;

        // 30% chance de dropar Broto Abissal para replantar fazendas submersas!
        if (ThreadLocalRandom.current().nextDouble() < 0.30) {
            b.getWorld().dropItemNaturally(b.getLocation().add(0.5, 0.5, 0.5), criarBroto(1));
        }

        // Bônus racial do Tritão: 40% de chance de +1 tronco extra!
        Dados.Jogador j = p.armazem.jogadores.get(pl.getUniqueId());
        if (j != null && j.raca == Raca.TRITAO && ThreadLocalRandom.current().nextDouble() < 0.40) {
            b.getWorld().dropItemNaturally(b.getLocation().add(0.5, 0.5, 0.5), new ItemStack(Material.WARPED_STEM, 1));
        }
    }
}
