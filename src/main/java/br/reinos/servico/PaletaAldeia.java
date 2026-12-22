package br.reinos.servico;

import br.reinos.modelo.Raca;

public record PaletaAldeia(String parede, String tronco, String base, String telhado, String laje, String piso, String vidro, String porta, String luz) {
   public static PaletaAldeia porRaca(Raca r) {
      return switch (r == null ? Raca.HUMANO : r) {
         case ANAO -> new PaletaAldeia(
            "stone_bricks",
            "spruce_log",
            "polished_andesite",
            "deepslate_tile_stairs",
            "deepslate_tile_slab",
            "spruce_planks",
            "glass_pane",
            "spruce_door",
            "lantern"
         );
         case ELFO, FADA -> new PaletaAldeia(
            "birch_planks", "stripped_birch_log", "mossy_cobblestone", "birch_stairs", "birch_slab", "moss_block", "glass_pane", "birch_door", "lantern"
         );
         case ORC, MEIO_GIGANTE -> new PaletaAldeia(
            "dark_oak_planks",
            "stripped_dark_oak_log",
            "blackstone",
            "dark_oak_stairs",
            "dark_oak_slab",
            "coarse_dirt",
            "iron_bars",
            "dark_oak_door",
            "lantern"
         );
         case DRACONIANO -> new PaletaAldeia(
            "red_sandstone",
            "cut_red_sandstone",
            "smooth_red_sandstone",
            "nether_brick_stairs",
            "nether_brick_slab",
            "smooth_red_sandstone",
            "red_stained_glass_pane",
            "crimson_door",
            "lantern"
         );
         case GOBLIN -> new PaletaAldeia(
            "mangrove_planks", "mangrove_log", "packed_mud", "mangrove_stairs", "mangrove_slab", "mud_bricks", "glass_pane", "mangrove_door", "lantern"
         );
         case ELFO_SOMBRIO -> new PaletaAldeia(
            "deepslate_bricks",
            "polished_blackstone",
            "cobbled_deepslate",
            "polished_blackstone_brick_stairs",
            "polished_blackstone_brick_slab",
            "polished_deepslate",
            "purple_stained_glass_pane",
            "warped_door",
            "soul_lantern"
         );
         case MORTO_VIVO -> new PaletaAldeia(
            "polished_blackstone_bricks",
            "basalt",
            "blackstone",
            "blackstone_stairs",
            "blackstone_slab",
            "gray_wool",
            "glass_pane",
            "dark_oak_door",
            "soul_lantern"
         );
         case TRITAO -> new PaletaAldeia(
            "prismarine_bricks",
            "dark_prismarine",
            "prismarine",
            "dark_prismarine_stairs",
            "dark_prismarine_slab",
            "prismarine_bricks",
            "light_blue_stained_glass_pane",
            "warped_door",
            "sea_lantern"
         );
         default -> new PaletaAldeia(
            "oak_planks", "oak_log", "cobblestone", "dark_oak_stairs", "dark_oak_slab", "spruce_planks", "glass_pane", "oak_door", "lantern"
         );
      };
   }
}
