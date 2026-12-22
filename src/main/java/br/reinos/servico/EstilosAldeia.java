package br.reinos.servico;

import br.reinos.modelo.Raca;
import br.reinos.regras.Regras;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class EstilosAldeia {
   private final Raca r;
   private final int n;
   private final PaletaAldeia p;
   private final Map<String, PlantaAldeia.Bloco> mapa = new LinkedHashMap<>();
   private String grupo;

   private EstilosAldeia(Raca r, int n) {
      this.r = r;
      this.n = Math.max(1, n);
      this.p = paleta(r);
   }

   public static List<PlantaAldeia.Bloco> desenhar(Raca r, int n) {
      EstilosAldeia e = new EstilosAldeia(r, n);
      e.planta();
      e.mapa.values().removeIf(b -> Math.hypot(b.x(), b.z()) > Regras.raioTerritorio(n));
      return new ArrayList<>(e.mapa.values());
   }

   private void b(int x, int y, int z, String bloco) {
      PlantaAldeia.Bloco a = new PlantaAldeia.Bloco(x, y, z, bloco, this.grupo);
      this.mapa.put(a.pos(), a);
   }

   private boolean agua() {
      return this.r == Raca.TRITAO;
   }

   private boolean aereo() {
      return this.r == Raca.ELFO || this.r == Raca.FADA || this.r == Raca.GOBLIN;
   }

   private boolean plano() {
      return Set.of(Raca.ANAO, Raca.GNOMO, Raca.MEIO_GIGANTE, Raca.MUMIA, Raca.TRITAO, Raca.MORTO_VIVO).contains(this.r);
   }

   private void luz(int x, int y, int z) {
      this.b(x, y, z, this.p.luz());
   }

   private void limpar(int x0, int z0, int largura, int fundo, int alto) {
      for (int x = x0; x < x0 + largura; x++) {
         for (int z = z0; z < z0 + fundo; z++) {
            this.b(x, 0, z, this.p.piso());

            for (int y = 1; y <= alto; y++) {
               this.b(x, y, z, this.agua() ? "water" : "air");
            }
         }
      }
   }

   private void casa(int cx, int cz, int i, boolean real) {
      this.grupo = real ? "salao" : "casa_" + i;
      int largura = real ? (this.n >= 5 ? 15 : (this.n >= 3 ? 11 : 9)) : (this.r == Raca.MEIO_GIGANTE ? 9 : (this.r == Raca.FADA ? 5 : 7));
      int fundo = real ? (this.n >= 5 ? 13 : 9) : (this.r == Raca.ORC ? 5 : 7);
      int h = real
         ? (this.n >= 5 ? 8 : 5)
         : (this.r == Raca.MEIO_GIGANTE ? 6 : (this.r == Raca.FADA ? 3 : (this.r != Raca.ANAO && this.r != Raca.GNOMO ? 4 : 3)));
      int x0 = cx - largura / 2;
      int z0 = cz - fundo / 2;
      this.limpar(x0 - 1, z0 - 1, largura + 2, fundo + 2, h + largura / 2 + 3);

      for (int y = 1; y <= h; y++) {
         for (int x = x0; x < x0 + largura; x++) {
            for (int z = z0; z < z0 + fundo; z++) {
               if (x == x0 || x == x0 + largura - 1 || z == z0 || z == z0 + fundo - 1) {
                  boolean canto = (x == x0 || x == x0 + largura - 1) && (z == z0 || z == z0 + fundo - 1);
                  boolean janela = y == 2 && !canto && (x % 3 == 0 || z % 3 == 0);
                  this.b(x, y, z, canto ? this.p.tronco() : (janela ? this.p.vidro() : this.p.parede()));
               }
            }
         }
      }

      if (this.plano()) {
         for (int x = x0 - 1; x <= x0 + largura; x++) {
            for (int zx = z0 - 1; zx <= z0 + fundo; zx++) {
               this.b(x, h + 1, zx, this.r == Raca.GNOMO ? "grass_block" : this.p.base());
            }
         }

         if (this.r == Raca.TRITAO || this.r == Raca.MUMIA) {
            for (int k = 0; k < (real ? this.n + 1 : 2); k++) {
               for (int x = x0 + k; x < x0 + largura - k; x++) {
                  for (int zx = z0 + k; zx < z0 + fundo - k; zx++) {
                     this.b(x, h + 2 + k, zx, k % 2 == 0 ? this.p.base() : this.p.parede());
                  }
               }
            }
         }

         if (this.r == Raca.ANAO) {
            for (int x : new int[]{x0, x0 + largura - 1}) {
               for (int y = 1; y <= h + 1; y++) {
                  this.b(x, y, z0 + fundo - 1, "polished_andesite");
               }
            }
         }
      } else {
         for (int dx = -1; dx <= largura; dx++) {
            for (int zx = z0 - 1; zx <= z0 + fundo; zx++) {
               int sobe = Math.min(dx + 1, largura - dx);
               boolean centro = dx == largura / 2;
               this.b(x0 + dx, h + 1 + sobe, zx, centro ? this.p.laje() : this.p.telhado() + "[facing=" + (dx < largura / 2 ? "east" : "west") + "]");
               if (dx >= 0 && dx < largura) {
                  for (int y = h + 1; y < h + 1 + sobe; y++) {
                     this.b(x0 + dx, y, z0, this.p.parede());
                     this.b(x0 + dx, y, z0 + fundo - 1, this.p.parede());
                  }
               }
            }
         }
      }

      int portas = this.r == Raca.MEIO_GIGANTE ? 1 : 0;

      for (int dx = -portas; dx <= portas; dx++) {
         for (int y = 1; y <= (this.r == Raca.MEIO_GIGANTE ? 4 : 2); y++) {
            this.b(cx + dx, y, z0 + fundo - 1, this.agua() ? "water" : "air");
         }
      }

      if (this.r == Raca.GOBLIN) {
         for (int x : new int[]{x0, x0 + largura - 1}) {
            for (int zxx : new int[]{z0, z0 + fundo - 1}) {
               for (int y = -5; y < 0; y++) {
                  this.b(x, y, zxx, this.p.tronco());
               }
            }
         }

         for (int x = x0 - 1; x <= x0 + largura; x++) {
            this.b(x, 3, z0 + fundo, "orange_wool");
         }
      }

      if (this.r == Raca.ELFO || this.r == Raca.FADA) {
         for (int x : new int[]{x0, x0 + largura - 1}) {
            for (int zxx : new int[]{z0, z0 + fundo - 1}) {
               for (int y = -4; y < 0; y++) {
                  this.b(x, y, zxx, this.p.tronco());
               }

               this.b(x, h + 2, zxx, "flowering_azalea_leaves[persistent=true]");
            }
         }
      }

      if (this.r == Raca.DRACONIANO && this.n >= 2) {
         for (int k = 0; k < 3; k++) {
            this.b(x0 + k, h + largura / 2 + 2 + k, z0 + fundo / 2, "cut_copper");
         }
      }

      if (!real) {
         this.b(cx + 1, 1, cz - 1, "white_bed[facing=north,part=head]");
         this.b(cx + 1, 1, cz, "white_bed[facing=north,part=foot]");
         this.b(cx - 1, 1, cz - 2, "chest[facing=south]");
         this.b(cx + 1, 1, cz - 2, "bookshelf");
         this.b(cx - 1, 1, cz, "crafting_table");
         this.b(cx - 1, 1, cz + 1, this.p.laje() + "[type=top]");
         this.b(cx - 1, 2, cz + 1, "flower_pot");
         if (!this.agua()) {
            this.b(cx, 1, cz, "red_carpet");
         }
      } else {
         this.b(cx, 1, cz - 2, this.n >= 4 ? "gold_block" : this.p.tronco());
         this.b(cx, 2, cz - 2, this.p.telhado() + "[facing=south]");
         this.b(cx - 2, 1, cz - 2, "lectern[facing=east]");
         this.b(cx + 2, 1, cz - 2, "chest[facing=west]");
         if (this.n >= 5 && (this.r == Raca.MUMIA || this.r == Raca.TRITAO)) {
            for (int dx : new int[]{-4, -2, 2, 4}) {
               for (int y = 1; y <= h + 1; y++) {
                  this.b(cx + dx, y, z0 + fundo - 1, this.p.tronco());
               }
            }
         }

         if (this.n >= 4 && (this.r == Raca.VAMPIRO || this.r == Raca.DRACONIANO || this.r == Raca.ELFO_SOMBRIO)) {
            for (int dx : new int[]{-largura / 2, largura / 2}) {
               this.torre(cx + dx, cz - fundo / 2, h + 4, true);
            }
         }
      }

      this.luz(cx, h - 1, cz);
   }

   private void caminho(int x, int z) {
      this.grupo = "ruas";
      int passos = Math.max(Math.abs(x), Math.abs(z));

      for (int i = 0; i <= passos; i++) {
         int xx = x * i / Math.max(1, passos);
         int zz = z * i / Math.max(1, passos);

         for (int dx = -1; dx <= 1; dx++) {
            this.b(xx + dx, 0, zz, this.p.piso());

            for (int y = 1; y <= 4; y++) {
               String key = xx + dx + "," + y + "," + zz;
               if (!this.mapa.containsKey(key)) {
                  this.b(xx + dx, y, zz, this.agua() ? "water" : "air");
               }
            }

            if (this.r == Raca.VAMPIRO || this.r == Raca.MORTO_VIVO) {
               this.b(xx + dx, 5, zz, this.p.piso());
            }
         }
      }
   }

   private void torre(int cx, int cz, int h, boolean fina) {
      int d = fina ? 1 : 2;

      for (int x = cx - d; x <= cx + d; x++) {
         for (int z = cz - d; z <= cz + d; z++) {
            for (int y = 0; y <= h; y++) {
               this.b(x, y, z, x != cx - d && x != cx + d && z != cz - d && z != cz + d ? (this.agua() ? "water" : "air") : this.p.base());
            }
         }
      }

      if (this.r != Raca.VAMPIRO && this.r != Raca.ELFO_SOMBRIO && this.r != Raca.ELFO) {
         for (int x = cx - d; x <= cx + d; x++) {
            if (x % 2 == 0) {
               this.b(x, h + 1, cz + d, this.p.base());
            }
         }
      } else {
         for (int k = 0; k <= d; k++) {
            for (int xx = cx - d + k; xx <= cx + d - k; xx++) {
               for (int z = cz - d + k; z <= cz + d - k; z++) {
                  this.b(xx, h + 1 + k, z, this.p.base());
               }
            }
         }
      }

      this.luz(cx, h, cz);
   }

   private void defesa() {
      this.grupo = "muralha";
      int raio = this.n >= 4 ? 40 : 29;
      int h = this.n >= 4 ? 5 : 3;

      for (int k = 0; k < 360; k++) {
         double a = k * Math.PI / 180.0;
         int x = (int)Math.round(Math.cos(a) * raio);
         int z = (int)Math.round(Math.sin(a) * raio);
         if (z < raio - 1 || Math.abs(x) >= 3) {
            for (int y = 0; y <= h; y++) {
               this.b(
                  x,
                  y,
                  z,
                  this.r != Raca.ORC && this.r != Raca.GOBLIN && this.r != Raca.LICANTROPO
                     ? (this.r != Raca.FADA && this.r != Raca.ELFO ? this.p.base() : "azalea_leaves[persistent=true]")
                     : this.p.tronco()
               );
            }
         }
      }

      for (int x : new int[]{-5, 5}) {
         this.torre(x, raio - 1, h + 3, this.r == Raca.FADA || this.r == Raca.ELFO_SOMBRIO);
      }
   }

   private void planta() {
      this.grupo = "praca";

      for (int x = -3; x <= 3; x++) {
         for (int z = -3; z <= 3; z++) {
            this.b(x, 0, z, this.p.piso());
         }
      }

      this.luz(0, 1, 0);
      if (this.n == 1) {
         this.b(0, 1, -3, this.p.telhado() + "[facing=south]");
         int[][] pos = new int[][]{{-9, -7}, {9, -7}, {0, 10}};

         for (int i = 0; i < 3; i++) {
            this.casa(pos[i][0], pos[i][1], i, false);
            this.caminho(pos[i][0], pos[i][1] + 3);
         }
      } else {
         this.casa(0, 0, 0, true);

         for (int i = 0; i < Construtor.casasPara(this.n); i++) {
            int[] c = PlantaAldeia.casa(i);
            this.casa(c[0], c[1], i, false);
            this.caminho(c[0], c[1] + 3);
         }

         if (this.n >= 3) {
            this.defesa();
         }
      }

      this.grupo = "fazenda";
      int fx = this.n == 1 ? 7 : 8;
      int fz = this.n == 1 ? 8 : 18;
      int raio = this.n == 1 ? 2 : 3;

      for (int x = fx - raio; x <= fx + raio; x++) {
         for (int z = fz - raio; z <= fz + raio; z++) {
            this.b(x, 0, z, this.agua() ? "sand" : (x == fx && z == fz ? "water" : "farmland[moisture=7]"));
            if (this.agua()) {
               this.b(x, 1, z, (x + z) % 2 == 0 ? "seagrass" : "brain_coral");
            } else if (x != fx || z != fz) {
               this.b(x, 1, z, "wheat[age=7]");
            }
         }
      }

      if (this.n >= 2) {
         this.grupo = "oficina";

         for (int x = 7; x <= 13; x++) {
            for (int zx = 4; zx <= 8; zx++) {
               this.b(x, 0, zx, this.p.piso());
            }
         }

         this.b(9, 1, 5, "anvil");
         this.b(11, 1, 5, this.agua() ? "barrel" : "blast_furnace[facing=south]");
         this.b(12, 1, 5, "smithing_table");
         this.luz(8, 2, 7);
      }

      if (this.n >= 3 && !this.agua()) {
         this.grupo = "pedreira";

         for (int x = -22; x <= -18; x++) {
            for (int zx = 15; zx <= 19; zx++) {
               for (int y = -5; y <= 0; y++) {
                  this.b(x, y, zx, y == -5 ? "bedrock" : ((x + zx + y) % 9 == 0 ? "iron_ore" : "stone"));
               }
            }
         }
      }
   }

   public static PaletaAldeia paleta(Raca r) {
      return switch (r) {
         case ANAO -> new PaletaAldeia(
            "deepslate_bricks",
            "polished_andesite",
            "polished_tuff",
            "deepslate_brick_stairs",
            "deepslate_brick_slab",
            "polished_andesite",
            "iron_bars",
            "spruce_door",
            "lantern"
         );
         case GNOMO -> new PaletaAldeia(
            "birch_planks", "stripped_birch_log", "bricks", "brick_stairs", "brick_slab", "moss_block", "glass_pane", "birch_door", "lantern"
         );
         case ELFO -> new PaletaAldeia(
            "birch_planks",
            "dark_oak_log",
            "mossy_cobblestone",
            "birch_stairs",
            "birch_slab",
            "dark_oak_planks",
            "white_stained_glass_pane",
            "birch_door",
            "lantern"
         );
         case FADA -> new PaletaAldeia(
            "cherry_planks", "cherry_log", "moss_block", "cherry_stairs", "cherry_slab", "cherry_planks", "pink_stained_glass_pane", "cherry_door", "lantern"
         );
         case ORC -> new PaletaAldeia(
            "red_terracotta", "acacia_log", "basalt", "red_sandstone_stairs", "red_sandstone_slab", "coarse_dirt", "iron_bars", "acacia_door", "lantern"
         );
         case MEIO_GIGANTE -> new PaletaAldeia(
            "granite", "spruce_log", "polished_granite", "granite_stairs", "granite_slab", "stone", "iron_bars", "spruce_door", "lantern"
         );
         case DRACONIANO -> new PaletaAldeia(
            "polished_blackstone_bricks",
            "basalt",
            "blackstone",
            "blackstone_stairs",
            "blackstone_slab",
            "polished_tuff",
            "orange_stained_glass_pane",
            "crimson_door",
            "lantern"
         );
         case MUMIA -> new PaletaAldeia(
            "sandstone",
            "chiseled_sandstone",
            "cut_sandstone",
            "sandstone_stairs",
            "sandstone_slab",
            "smooth_sandstone",
            "blue_stained_glass_pane",
            "birch_door",
            "lantern"
         );
         case VAMPIRO -> new PaletaAldeia(
            "deepslate_bricks",
            "dark_oak_log",
            "deepslate_tiles",
            "deepslate_tile_stairs",
            "deepslate_tile_slab",
            "dark_oak_planks",
            "red_stained_glass_pane",
            "dark_oak_door",
            "lantern"
         );
         default -> Construtor.paleta(r);
      };
   }
}
