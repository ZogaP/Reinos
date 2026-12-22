package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.World.Environment;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.persistence.PersistentDataType;

public final class MadeiraSubmersa implements Listener {
   private static final Set<Material> SOLO_MARINHO = Set.of(
      Material.SAND,
      Material.GRAVEL,
      Material.DIRT,
      Material.CLAY,
      Material.MUD,
      Material.STONE,
      Material.PRISMARINE,
      Material.DARK_PRISMARINE,
      Material.SANDSTONE,
      Material.MOSS_BLOCK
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
      this.registrarReceita();
      Bukkit.getPluginManager().registerEvents(this, this.p);
      Bukkit.getScheduler().runTaskTimer(this.p, this::tiqueBrotos, 40L, 40L);
      Bukkit.getScheduler().runTaskTimer(this.p, this::semearOceanosPertoDeJogadores, 120L, 120L);
   }

   public ItemStack criarBroto(int qtd) {
      ItemStack it = new ItemStack(Material.WARPED_FUNGUS, Math.max(1, qtd));
      it.setData(DataComponentTypes.ITEM_NAME, Component.text("\ud83c\udf31 Broto Abissal", NamedTextColor.AQUA));
      it.setData(
         DataComponentTypes.LORE,
         ItemLore.lore(
            List.of(
               Component.text("Muda submersa exclusiva dos oceanos (Tritões).", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
               Component.text("• Clique direito no fundo do mar embaixo d'água para plantar!", NamedTextColor.GREEN).decoration(TextDecoration.ITALIC, false),
               Component.text("• Use Farinha de Osso para crescer instantaneamente!", NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false)
            )
         )
      );
      it.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
      it.editMeta(m -> m.getPersistentDataContainer().set(this.kBroto, PersistentDataType.BYTE, (byte)1));
      return it;
   }

   public boolean ehBroto(ItemStack it) {
      return it != null && it.hasItemMeta() && it.getItemMeta().getPersistentDataContainer().has(this.kBroto, PersistentDataType.BYTE);
   }

   private void registrarReceita() {
      NamespacedKey rk = new NamespacedKey(this.p, "receita_broto_abissal");
      Bukkit.removeRecipe(rk);
      ShapelessRecipe rec = new ShapelessRecipe(rk, this.criarBroto(2));
      rec.addIngredient(Material.KELP);
      rec.addIngredient(Material.PRISMARINE_SHARD);
      rec.addIngredient(Material.OAK_SAPLING);
      Bukkit.addRecipe(rec);
   }

   public static boolean ehSoloMarinho(Material m) {
      return m != null && SOLO_MARINHO.contains(m);
   }

   public static boolean ehBiomaOceano(Biome b) {
      if (b == null) {
         return false;
      } else {
         String k = b.getKey().getKey().toLowerCase(Locale.ROOT);
         return k.contains("ocean");
      }
   }

   @EventHandler
   public void chunkCarregou(ChunkLoadEvent e) {
      if (e.getWorld().getEnvironment() == Environment.NORMAL) {
         this.tentarSemearChunk(e.getChunk());
      }
   }

   private void semearOceanosPertoDeJogadores() {
      for (Player pl : Bukkit.getOnlinePlayers()) {
         if (pl.getWorld().getEnvironment() == Environment.NORMAL && pl.isInWater()) {
            Chunk c = pl.getLocation().getChunk();

            for (int dx = -2; dx <= 2; dx++) {
               for (int dz = -2; dz <= 2; dz++) {
                  if (pl.getWorld().isChunkLoaded(c.getX() + dx, c.getZ() + dz)) {
                     this.tentarSemearChunk(pl.getWorld().getChunkAt(c.getX() + dx, c.getZ() + dz));
                  }
               }
            }
         }
      }
   }

   private void tentarSemearChunk(Chunk ch) {
      if (!ch.getPersistentDataContainer().has(this.kChunkGerado, PersistentDataType.BYTE)) {
         ch.getPersistentDataContainer().set(this.kChunkGerado, PersistentDataType.BYTE, (byte)1);
         World w = ch.getWorld();
         int bx = (ch.getX() << 4) + 8;
         int bz = (ch.getZ() << 4) + 8;
         if (ehBiomaOceano(w.getBiome(bx, 55, bz))) {
            if (!(ThreadLocalRandom.current().nextDouble() > 0.28)) {
               int qtd = ThreadLocalRandom.current().nextInt(1, 3);

               for (int i = 0; i < qtd; i++) {
                  int x = (ch.getX() << 4) + ThreadLocalRandom.current().nextInt(3, 13);
                  int z = (ch.getZ() << 4) + ThreadLocalRandom.current().nextInt(3, 13);
                  if (!this.p.bloqueadoNoSpawn(null, new Location(w, x, 50.0, z))) {
                     Block fundo = this.acharFundoMarinho(w, x, z);
                     if (fundo != null) {
                        this.crescerArvore(fundo.getRelative(0, 1, 0));
                     }
                  }
               }
            }
         }
      }
   }

   private Block acharFundoMarinho(World w, int x, int z) {
      int nivelMar = w.getSeaLevel();

      for (int y = nivelMar - 5; y >= Math.max(w.getMinHeight() + 5, 25); y--) {
         Block b = w.getBlockAt(x, y, z);
         if (ehSoloMarinho(b.getType()) && b.getRelative(0, 1, 0).getType() == Material.WATER && b.getRelative(0, 5, 0).getType() == Material.WATER) {
            return b;
         }
      }

      return null;
   }

   public boolean crescerArvore(Block baseAgua) {
      if (baseAgua == null) {
         return false;
      } else {
         Material bt = baseAgua.getType();
         if (bt != Material.WATER && bt != Material.SEA_PICKLE) {
            return false;
         } else {
            World w = baseAgua.getWorld();
            int altura = ThreadLocalRandom.current().nextInt(4, 7);
            int x = baseAgua.getX();
            int y = baseAgua.getY();
            int z = baseAgua.getZ();

            for (int dy = 1; dy <= altura + 1; dy++) {
               if (w.getBlockAt(x, y + dy, z).getType() != Material.WATER) {
                  return false;
               }
            }

            for (int dyx = 0; dyx < altura; dyx++) {
               Block tr = w.getBlockAt(x, y + dyx, z);
               if (tr.getType() == Material.WATER || tr.getType() == Material.SEA_PICKLE) {
                  tr.setType(Material.WARPED_STEM, false);
               }
            }

            int topoY = y + altura;

            for (int dx = -2; dx <= 2; dx++) {
               for (int dz = -2; dz <= 2; dz++) {
                  if (Math.abs(dx) != 2 || Math.abs(dz) != 2) {
                     Block f = w.getBlockAt(x + dx, topoY - 1, z + dz);
                     if (f.getType() == Material.WATER) {
                        f.setType(Material.WARPED_WART_BLOCK, false);
                     }
                  }
               }
            }

            for (int dx = -1; dx <= 1; dx++) {
               for (int dzx = -1; dzx <= 1; dzx++) {
                  Block f = w.getBlockAt(x + dx, topoY, z + dzx);
                  if (f.getType() == Material.WATER) {
                     f.setType(dx == 0 && dzx == 0 ? Material.SEA_LANTERN : Material.WARPED_WART_BLOCK, false);
                  }
               }
            }

            Block ponta = w.getBlockAt(x, topoY + 1, z);
            if (ponta.getType() == Material.WATER) {
               ponta.setType(Material.WARPED_WART_BLOCK, false);
            }

            return true;
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void plantarOuAdubar(PlayerInteractEvent e) {
      if (e.getHand() == EquipmentSlot.HAND && e.getAction() == Action.RIGHT_CLICK_BLOCK) {
         Block b = e.getClickedBlock();
         if (b != null) {
            Player pl = e.getPlayer();
            ItemStack mao = pl.getInventory().getItemInMainHand();
            if (mao.getType() == Material.BONE_MEAL && b.getType() == Material.SEA_PICKLE && this.brotosPlantados.containsKey(b.getLocation())) {
               e.setCancelled(true);
               if (this.crescerArvore(b)) {
                  this.brotosPlantados.remove(b.getLocation());
                  if (pl.getGameMode() != GameMode.CREATIVE) {
                     mao.setAmount(mao.getAmount() - 1);
                  }

                  b.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, b.getLocation().add(0.5, 1.0, 0.5), 18, 0.6, 0.8, 0.6);
                  pl.playSound(b.getLocation(), Sound.ITEM_BONE_MEAL_USE, 0.9F, 1.1F);
               }
            } else if (this.ehBroto(mao)) {
               e.setCancelled(true);
               if (!ehSoloMarinho(b.getType())) {
                  pl.sendActionBar(
                     Component.text("Plante o Broto Abissal sobre areia, cascalho, terra, argila ou prismarinho embaixo d'água!", NamedTextColor.RED)
                  );
               } else {
                  Block acima = b.getRelative(0, 1, 0);
                  if (acima.getType() != Material.WATER || b.getRelative(0, 5, 0).getType() != Material.WATER) {
                     pl.sendActionBar(Component.text("Precisa estar embaixo d'água (pelo menos 5 blocos de profundidade)!", NamedTextColor.RED));
                  } else if (!this.p.bloqueadoNoSpawn(pl, acima.getLocation())) {
                     Dados.Reino dono = this.p.reinos.reinoEm(acima.getWorld().getName(), acima.getX(), acima.getZ());
                     if (dono == null || this.p.reinos.temAcesso(pl.getUniqueId(), dono) || pl.hasPermission("reinos.admin.territorio")) {
                        acima.setType(Material.SEA_PICKLE, true);
                        this.brotosPlantados.put(acima.getLocation(), System.currentTimeMillis() + 45000L);
                        if (pl.getGameMode() != GameMode.CREATIVE) {
                           mao.setAmount(mao.getAmount() - 1);
                        }

                        pl.playSound(acima.getLocation(), Sound.BLOCK_WET_GRASS_PLACE, 0.8F, 1.2F);
                        pl.sendActionBar(Component.text("\ud83c\udf31 Broto Abissal plantado! Cresce em ~45s (ou use Farinha de Osso).", NamedTextColor.AQUA));
                     }
                  }
               }
            }
         }
      }
   }

   private void tiqueBrotos() {
      long agora = System.currentTimeMillis();
      Iterator<Entry<Location, Long>> it = this.brotosPlantados.entrySet().iterator();

      while (it.hasNext()) {
         Entry<Location, Long> e = it.next();
         Location l = e.getKey();
         if (l.getWorld() != null && l.getWorld().isChunkLoaded(l.getBlockX() >> 4, l.getBlockZ() >> 4)) {
            if (l.getBlock().getType() != Material.SEA_PICKLE) {
               it.remove();
            } else if (agora >= e.getValue()) {
               this.crescerArvore(l.getBlock());
               it.remove();
            }
         }
      }
   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void colherMadeiraAbissal(BlockBreakEvent e) {
      Player pl = e.getPlayer();
      if (pl.getGameMode() == GameMode.SURVIVAL) {
         Block b = e.getBlock();
         if (b.getType() == Material.WARPED_STEM) {
            boolean submerso = b.getRelative(1, 0, 0).getType() == Material.WATER
               || b.getRelative(-1, 0, 0).getType() == Material.WATER
               || b.getRelative(0, 0, 1).getType() == Material.WATER
               || b.getRelative(0, 0, -1).getType() == Material.WATER
               || b.getRelative(0, 1, 0).getType() == Material.WATER;
            if (submerso) {
               if (ThreadLocalRandom.current().nextDouble() < 0.3) {
                  b.getWorld().dropItemNaturally(b.getLocation().add(0.5, 0.5, 0.5), this.criarBroto(1));
               }

               Dados.Jogador j = this.p.armazem.jogadores.get(pl.getUniqueId());
               if (j != null && j.raca == Raca.TRITAO && ThreadLocalRandom.current().nextDouble() < 0.4) {
                  b.getWorld().dropItemNaturally(b.getLocation().add(0.5, 0.5, 0.5), new ItemStack(Material.WARPED_STEM, 1));
               }
            }
         }
      }
   }
}
