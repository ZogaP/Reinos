package br.reinos.servico;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import org.bukkit.Material;
import org.bukkit.World;

public final class TerrenoBase {
   private TerrenoBase() {
   }

   public static boolean submerso(World w, int cx, int cy, int cz, List<PlantaAldeia.Bloco> planta) {
      Map<String, Integer> topos = new HashMap<>();

      for (PlantaAldeia.Bloco b : planta) {
         topos.merge(b.x() + "," + b.z(), b.y(), Math::max);
      }

      for (Entry<String, Integer> e : topos.entrySet()) {
         String[] pos = e.getKey().split(",");
         int x = cx + Integer.parseInt(pos[0]);
         int z = cz + Integer.parseInt(pos[1]);
         int y = cy + e.getValue() + 1;
         if (y >= w.getMaxHeight() || y < w.getMinHeight() || !w.isChunkLoaded(x >> 4, z >> 4)) {
            return false;
         }

         Material m = w.getBlockAt(x, y, z).getType();
         if (m != Material.WATER && m != Material.KELP && m != Material.KELP_PLANT && m != Material.SEAGRASS && m != Material.TALL_SEAGRASS) {
            return false;
         }
      }

      return true;
   }
}
