package br.reinos.servico;

import br.reinos.regras.Regras;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public final class PlantaHumana {
   private final Map<String, PlantaAldeia.Bloco> blocos = new LinkedHashMap<>();
   private final Set<String> lotes = new HashSet<>();
   private final List<PlantaHumana.Entrada> entradas = new ArrayList<>();
   private final int nivel;
   private final long seed;
   private String grupo = "praca";
   private int cx;
   private int cz;
   private int giro;

   private PlantaHumana(int n, long s, VariacaoBase v) {
      this.nivel = Math.max(1, n);
      this.seed = s ^ (v.ordinal() + 1) * 7146057691288625177L;
   }

   public static List<PlantaAldeia.Bloco> desenhar(int n, long s, VariacaoBase v) {
      PlantaHumana p = new PlantaHumana(n, s, v == null ? VariacaoBase.TRADICIONAL : v);
      p.planejar();
      p.conectarCercas();
      return List.copyOf(p.blocos.values());
   }

   private Random rng(int canal) {
      return new Random(Long.rotateLeft(this.seed * -7046029254386353131L, canal % 63) ^ canal * -4658895280553007687L);
   }

   private int[] ponto(int x, int z) {
      return switch (this.giro) {
         case 1 -> new int[]{this.cx - z, this.cz + x};
         case 2 -> new int[]{this.cx - x, this.cz - z};
         case 3 -> new int[]{this.cx + z, this.cz - x};
         default -> new int[]{this.cx + x, this.cz + z};
      };
   }

   private String estado(String s) {
      String[] faces = new String[]{"north", "east", "south", "west"};

      for (int i = 0; i < 4; i++) {
         if (s.contains("facing=" + faces[i])) {
            return s.replace("facing=" + faces[i], "facing=" + faces[(i + this.giro) % 4]);
         }
      }

      if (this.giro % 2 == 1 && s.contains("axis=")) {
         return s.contains("axis=x") ? s.replace("axis=x", "axis=z") : s.replace("axis=z", "axis=x");
      } else {
         return s;
      }
   }

   private void b(int x, int y, int z, String s) {
      int[] a = this.ponto(x, z);
      if (!(Math.hypot(a[0], a[1]) > Regras.raioTerritorio(this.nivel))) {
         PlantaAldeia.Bloco v = new PlantaAldeia.Bloco(a[0], y, a[1], this.estado(s), this.grupo);
         this.blocos.put(v.pos(), v);
      }
   }

   private void leve(int x, int y, int z, String s) {
      int[] a = this.ponto(x, z);
      if (!this.blocos.containsKey(a[0] + "," + y + "," + a[1])) {
         this.b(x, y, z, s);
      }
   }

   private void local(String g, int x, int z, int rot) {
      this.grupo = g;
      this.cx = x;
      this.cz = z;
      this.giro = rot;
   }

   private void reservar(int x0, int z0, int x1, int z1) {
      for (int x = x0; x <= x1; x++) {
         for (int z = z0; z <= z1; z++) {
            int[] a = this.ponto(x, z);
            this.lotes.add(a[0] + "," + a[1]);
         }
      }
   }

   private void entrada(int x, int z) {
      int[] a = this.ponto(x, z);
      this.entradas.add(new PlantaHumana.Entrada(a[0], a[1]));
   }

   private PlantaHumana.Lote lote(int i) {
      int[][][] desenhos = new int[][][]{
         {{-9, -6, 0}, {9, -5, 0}, {-2, 10, 2}, {-15, 9, 3}, {17, 9, 1}, {-23, -7, 3}, {24, -2, 1}, {-16, 22, 2}},
         {{-10, -4, 3}, {8, -7, 0}, {1, 10, 2}, {-15, 10, 3}, {17, 7, 1}, {-23, -8, 3}, {24, -2, 1}, {-16, 22, 2}},
         {{-8, -8, 0}, {10, -3, 1}, {-2, 10, 2}, {-16, 7, 3}, {16, 12, 1}, {-23, -9, 3}, {24, -2, 1}, {-16, 22, 2}}
      };
      int[] a = desenhos[this.rng(90).nextInt(3)][i];
      return new PlantaHumana.Lote(a[0], a[1], a[2], i < 3 ? 3 : 3 + this.rng(i + 31).nextInt(2), i % 3 == 1 || i >= 3 && this.rng(i + 82).nextBoolean());
   }

   private void piso(int x0, int z0, int x1, int z1, int y, String s) {
      for (int x = x0; x <= x1; x++) {
         for (int z = z0; z <= z1; z++) {
            this.b(x, y, z, s);
         }
      }
   }

   private void porta(int x, int z, int y) {
      this.b(x, y + 1, z, "oak_door[facing=south,half=lower]");
      this.b(x, y + 2, z, "oak_door[facing=south,half=upper]");
   }

   private void janela(int x, int y, int z) {
      this.b(x, y, z, "glass_pane");
      this.b(x, y + 1, z, "glass_pane");
      this.b(x, y - 1, z, "dark_oak_stairs[facing=north,half=top]");
   }

   private void telhado(int mx, int mz, int rx, int rz, int h) {
      for (int x = -rx - 1; x <= rx + 1; x++) {
         for (int z = -rz - 1; z <= rz + 1; z++) {
            int y = h + rx + 1 - Math.abs(x);
            this.b(
               mx + x,
               y,
               mz + z,
               x == 0
                  ? "deepslate_tile_slab[type=bottom]"
                  : (Math.abs(z) != rz + 1 && Math.abs(x) != rx + 1 ? "blue_wool" : "deepslate_tile_stairs[facing=" + (x < 0 ? "east" : "west") + "]")
            );
            if (Math.abs(z) == rz && Math.abs(x) <= rx) {
               for (int yy = h; yy < y; yy++) {
                  this.b(mx + x, yy, mz + z, Math.abs(x) % 3 == 0 ? "dark_oak_log[axis=y]" : "white_terracotta");
               }
            }
         }
      }
   }

   private void volume(int mx, int mz, int rx, int rz, int h, boolean alto) {
      this.piso(mx - rx, mz - rz, mx + rx, mz + rz, 0, "stone_bricks");

      for (int x = -rx; x <= rx; x++) {
         for (int z = -rz; z <= rz; z++) {
            for (int y = 1; y <= h; y++) {
               boolean borda = Math.abs(x) == rx || Math.abs(z) == rz;
               String s = !borda
                  ? "air"
                  : (
                     y == 1
                        ? "cobblestone"
                        : (
                           y != 4 && y != h && (Math.abs(x) % 3 != 0 || Math.abs(z) != rz) && (Math.abs(x) != rx || Math.abs(z) != rz)
                              ? "white_terracotta"
                              : "dark_oak_log[axis=y]"
                        )
                  );
               this.b(mx + x, y, mz + z, s);
            }
         }
      }

      if (alto) {
         this.piso(mx - rx, mz - rz, mx + rx, mz + rz, 4, "oak_planks");

         for (int x = -rx; x <= rx; x++) {
            this.b(mx + x, 4, mz + rz + 1, "dark_oak_stairs[facing=north,half=top]");

            for (int y = 5; y <= h; y++) {
               this.b(mx + x, y, mz + rz + 1, x % 3 != 0 && y != h ? "white_terracotta" : "dark_oak_log[axis=y]");
            }
         }

         this.piso(mx - rx + 1, mz - rz, mx - rx + 1, mz, 4, "air");

         for (int y = 1; y <= 4; y++) {
            int z = mz - rz + y - 1;
            this.b(mx - rx + 1, y, z, "oak_stairs[facing=south]");
            this.b(mx - rx + 1, y + 1, z, "air");
            this.b(mx - rx + 1, y + 2, z, "air");
         }
      }

      for (int x : new int[]{-2, 2}) {
         if (Math.abs(x) < rx) {
            this.janela(mx + x, 2, mz + rz);
            if (alto) {
               this.janela(mx + x, 5, mz + rz + 1);
            }
         }
      }

      this.telhado(mx, mz, rx, rz, h + 1);
   }

   private void cama(int i) {
      String cor = new String[]{"red", "blue", "green", "cyan", "brown", "purple", "yellow"}[i % 7];
      this.b(1, 1, -1, cor + "_bed[facing=north,part=head]");
      this.b(1, 1, 0, cor + "_bed[facing=north,part=foot]");
      this.b(-1, 1, -1, "barrel[facing=up]");
      this.b(-1, 2, -1, "lantern[hanging=false]");
      this.b(-1, 1, 1, i % 2 == 0 ? "crafting_table" : "loom[facing=south]");
   }

   private void casa(int i) {
      PlantaHumana.Lote l = this.lote(i);
      this.local("casa_" + i, l.x, l.z, l.giro);
      int rx = l.largura;
      int rz = 3;
      this.reservar(-rx - 1, -rz - 1, rx + 1, rz + 1);
      if (this.nivel == 1) {
         this.piso(-2, -3, 2, 3, 0, "spruce_planks");

         for (int x = -2; x <= 2; x++) {
            for (int z = -3; z <= 3; z++) {
               for (int y = 1; y <= 5; y++) {
                  this.b(x, y, z, "air");
               }

               this.b(x, 5 - Math.abs(x), z, "white_wool");
            }
         }

         for (int z : new int[]{-3, 3}) {
            for (int y = 1; y <= 4; y++) {
               this.b(0, y, z, "spruce_fence");
            }
         }

         for (int y = 1; y <= 3; y++) {
            this.b(0, y, 3, "air");
         }

         this.b(-2, 1, 3, "barrel[facing=up]");
      } else {
         int h = l.sobrado ? 7 : 4;
         this.volume(0, 0, rx, rz, h, l.sobrado);
         this.porta(0, 3, 0);
         this.piso(-1, 4, 1, 5, 0, "stone_bricks");
         if (l.sobrado) {
            this.porta(0, 4, 4);

            for (int x = -2; x <= 2; x++) {
               this.b(x, 4, 5, "oak_planks");
               this.b(x, 4, 6, "oak_planks");
               this.b(x, 5, 6, "oak_fence");
            }

            for (int x : new int[]{-2, 2}) {
               this.b(x, 5, 5, "oak_fence");
               this.b(x, 0, 5, "stone_bricks");

               for (int y = 1; y <= 3; y++) {
                  this.b(x, y, 5, "oak_fence");
               }
            }
         } else {
            for (int x = -1; x <= 1; x++) {
               for (int z = 3; z <= 4; z++) {
                  this.b(x, 4, z, "deepslate_tile_slab[type=bottom]");
               }
            }
         }

         for (int y = 2; y <= h + 4; y++) {
            this.b(-rx, y, -2, "bricks");
         }

         this.b(-rx, h + 5, -2, "campfire[lit=true]");
         this.b(2, 0, 4, "cobblestone");
         this.b(2, 1, 4, "oak_fence");
         this.b(2, 2, 4, "oak_fence");
         this.b(2, 3, 4, "lantern[hanging=false]");
         this.b(-2, 0, 4, "cobblestone");
         this.b(-2, 1, 4, "barrel[facing=up]");
         this.b(-2, 2, 4, "potted_red_tulip");
         if (i >= 3) {
            this.reservar(-rx - 4, -4, -rx, 3);
            this.volume(-rx - 2, -1, 1, 2, 3, false);
            this.porta(-rx - 2, 1, 0);
            this.piso(-rx - 3, 2, -rx - 1, 3, 0, "cobblestone");
            this.entrada(-rx - 2, 4);
         }
      }

      this.cama(i);
      this.entrada(0, 5);
   }

   private void praca() {
      this.local("praca", 0, 0, 0);

      for (int x = -4; x <= 4; x++) {
         for (int z = -4; z <= 4; z++) {
            if (x * x + z * z <= 18) {
               this.b(x, 0, z, (x * 7 + z * 3) % 5 == 0 ? "cobblestone" : "dirt_path");
            }
         }
      }

      if (this.nivel == 1) {
         this.b(0, 1, 0, "campfire[lit=true]");

         for (int x : new int[]{-2, 2}) {
            this.b(x, 1, 1, "spruce_stairs[facing=" + (x < 0 ? "east" : "west") + "]");
         }
      } else {
         this.local("poco", -2, 2, 0);
         this.reservar(-1, -1, 1, 1);
         this.piso(-1, -1, 1, 1, 0, "cobblestone");
         this.b(0, 0, 0, "water");

         for (int x : new int[]{-1, 1}) {
            for (int y = 1; y <= 3; y++) {
               this.b(x, y, 0, "oak_fence");
            }
         }

         this.telhado(0, 0, 1, 1, 4);
         this.b(0, 4, 0, "oak_fence");
         this.b(0, 5, 0, "oak_fence");
         this.b(0, 3, 0, "lantern[hanging=true]");
      }
   }

   private void cultivo() {
      this.local("fazenda", 7, 8, 0);
      this.reservar(-2, -3, 2, 3);

      for (int x = -2; x <= 2; x++) {
         for (int z = -3; z <= 3; z++) {
            this.b(x, 0, z, x == 0 ? "water" : "farmland[moisture=7]");
            if (x != 0) {
               this.b(x, 1, z, "wheat[age=7]");
            }
         }
      }

      for (int x = -3; x <= 3; x++) {
         for (int zx : new int[]{-4, 4}) {
            this.b(x, 1, zx, x == 0 ? "oak_fence_gate[facing=north]" : "oak_fence");
         }
      }

      this.entrada(0, -5);
   }

   private void oficina() {
      this.local("oficina", 0, -17, 0);
      this.reservar(-5, -3, 5, 4);
      this.piso(-4, -3, 4, 3, 0, "stone_bricks");

      for (int x : new int[]{-4, 4}) {
         for (int z : new int[]{-3, 3}) {
            for (int y = 1; y <= 4; y++) {
               this.b(x, y, z, "stripped_oak_log[axis=y]");
            }
         }
      }

      for (int x = -4; x <= 4; x++) {
         for (int y = 1; y <= 4; y++) {
            this.b(x, y, -3, y == 4 ? "dark_oak_log[axis=x]" : "stone_bricks");
         }
      }

      this.telhado(0, 0, 4, 3, 5);
      this.b(-2, 1, -2, "blast_furnace[facing=south]");
      this.b(0, 1, 0, "anvil");
      this.b(3, 1, -2, "smithing_table");

      for (int y = 1; y <= 10; y++) {
         this.b(-3, y, -2, "bricks");
      }

      this.b(-3, 11, -2, "campfire[lit=true]");
      this.b(3, 4, 3, "oak_fence");
      this.b(3, 3, 3, "lantern[hanging=true]");
      this.piso(-2, 4, 2, 5, 0, "cobblestone");
      this.entrada(0, 5);
   }

   private void taverna() {
      this.local("taverna", 18, -16, 0);
      this.reservar(-6, -4, 5, 5);
      this.volume(0, 0, 4, 3, 7, true);
      this.volume(-5, -1, 1, 2, 4, false);
      this.porta(0, 3, 0);

      for (int x = -2; x <= 2; x++) {
         this.b(x, 1, -2, "barrel[facing=up]");
      }

      this.b(-2, 2, -2, "lantern[hanging=false]");

      for (int x : new int[]{-2, 2}) {
         this.b(x, 1, 0, "oak_fence");
         this.b(x, 2, 0, "white_carpet");
         this.b(x, 1, 1, "oak_stairs[facing=north]");
      }

      for (int x = -3; x <= 3; x++) {
         for (int z = 4; z <= 5; z++) {
            this.b(x, 4, z, x % 2 == 0 ? "white_wool" : "blue_wool");
         }
      }

      for (int x : new int[]{-3, 3}) {
         for (int y = 1; y < 4; y++) {
            this.b(x, y, 5, "oak_fence");
         }
      }

      this.b(4, 4, 4, "blue_wall_banner[facing=south]");
      this.piso(-3, 4, 3, 6, 0, "cobblestone");
      this.entrada(0, 6);
   }

   private void moinho() {
      this.local("moinho", -20, -14, 0);
      this.reservar(-4, -3, 4, 4);
      this.volume(0, 0, 3, 3, 7, true);
      this.porta(0, 3, 0);
      this.b(0, 9, 4, "stripped_oak_log[axis=z]");

      for (int k = -5; k <= 5; k++) {
         this.b(k, 9 + k, 5, "oak_fence");
         this.b(k, 9 - k, 5, "oak_fence");
         if (Math.abs(k) >= 2) {
            this.b(k, 9 + k, 6, "white_wool");
            this.b(k, 9 - k, 6, "white_wool");
         }
      }

      this.piso(-1, 4, 1, 5, 0, "cobblestone");
      this.entrada(0, 5);
   }

   private void mercado() {
      for (int k = 0; k < 2; k++) {
         this.local("mercado_" + k, k == 0 ? -8 : 6, k == 0 ? 3 : 1, 0);
         this.reservar(-2, -1, 2, 1);
         this.piso(-2, -1, 2, 1, 0, "cobblestone");

         for (int x = -2; x <= 2; x++) {
            this.b(x, 1, 0, "barrel[facing=up]");

            for (int z = -1; z <= 1; z++) {
               this.b(x, 4, z, x % 2 == 0 ? "white_wool" : "blue_wool");
            }
         }

         for (int x : new int[]{-2, 2}) {
            for (int y = 1; y <= 3; y++) {
               this.b(x, y, 0, "oak_fence");
            }
         }

         this.entrada(0, 3);
      }
   }

   private void torre(int x, int z, int h, boolean telhada) {
      this.local("castelo", x, z, 0);
      this.reservar(-3, -3, 3, 3);

      for (int dx = -3; dx <= 3; dx++) {
         for (int dz = -3; dz <= 3; dz++) {
            if (dx * dx + dz * dz <= 11) {
               for (int y = 0; y <= h; y++) {
                  this.b(dx, y, dz, dx * dx + dz * dz < 5 && y != 0 && y != h ? "air" : (y % 5 == 0 ? "chiseled_stone_bricks" : "stone_bricks"));
               }

               if (dx * dx + dz * dz >= 7 && (dx + dz) % 2 == 0) {
                  this.b(dx, h + 1, dz, "stone_bricks");
               }
            }
         }
      }

      for (int y = 1; y < h; y++) {
         this.b(0, y, -2, "ladder[facing=south]");
      }

      this.b(0, h, -2, "air");

      for (int y : new int[]{4, 9}) {
         if (y < h) {
            for (int dx : new int[]{-3, 3}) {
               this.b(dx, y, 0, "glass_pane");
            }
         }
      }

      this.porta(0, 3, 0);
      if (telhada) {
         for (int yx = 0; yx <= 6; yx++) {
            int r = Math.max(0, 4 - (yx + 1) / 2);

            for (int dx = -r; dx <= r; dx++) {
               for (int dzx = -r; dzx <= r; dzx++) {
                  if (dx * dx + dzx * dzx <= r * r + 1) {
                     this.b(dx, h + 2 + yx, dzx, "blue_wool");
                  }
               }
            }
         }

         for (int yx = h + 8; yx <= h + 11; yx++) {
            this.b(0, yx, 0, "oak_fence");
         }

         this.b(1, h + 10, 0, "blue_wool");
         this.b(2, h + 10, 0, "yellow_wool");
      }
   }

   private void castelo() {
      this.local("castelo", 0, -33, 0);
      this.reservar(-14, -11, 14, 12);
      this.piso(-8, -7, 8, 7, 0, "stone_bricks");

      for (int y = 1; y <= 3; y++) {
         this.piso(-8, -7, 8, 7, y, "stone_bricks");
      }

      for (int x = -7; x <= 7; x++) {
         for (int z = -6; z <= 6; z++) {
            for (int y = 4; y <= 15; y++) {
               this.b(
                  x,
                  y,
                  z,
                  Math.abs(x) != 7 && Math.abs(z) != 6 ? "air" : (y % 5 == 0 ? "stone_bricks" : (Math.abs(x) % 4 == 0 ? "stone_bricks" : "smooth_stone"))
               );
            }
         }
      }

      this.piso(-7, -6, 7, 6, 9, "oak_planks");

      for (int x : new int[]{-4, 4}) {
         for (int y = 6; y <= 8; y++) {
            this.b(x, y, 6, "blue_stained_glass_pane");
         }
      }

      for (int y = 4; y <= 8; y++) {
         for (int x = -1; x <= 1; x++) {
            this.b(x, y, 6, "air");
         }
      }

      for (int andar = 0; andar <= 6; andar++) {
         int rx = 8 - andar;
         int rz = 7 - andar;

         for (int x = -rx; x <= rx; x++) {
            for (int z = -rz; z <= rz; z++) {
               if (Math.abs(x) == rx || Math.abs(z) == rz || andar == 6) {
                  this.b(x, 16 + andar, z, andar == 0 ? "deepslate_tile_slab[type=bottom]" : "blue_wool");
               }
            }
         }
      }

      for (int x : new int[]{-2, 2}) {
         this.b(x, 7, 7, "stone_brick_stairs[facing=" + (x < 0 ? "east" : "west") + ",half=top]");
      }

      for (int zx = -3; zx <= 5; zx++) {
         this.b(0, 4, zx, "red_carpet");
      }

      this.b(0, 4, -4, "stone_bricks");
      this.b(0, 5, -4, "oak_stairs[facing=south]");
      this.b(2, 4, -4, "lectern[facing=south]");

      for (int i = 0; i < 6; i++) {
         this.b(-5, 4 + i, -5 + i, "stone_brick_stairs[facing=south]");
         this.b(-5, 5 + i, -5 + i, "air");
         this.b(-5, 6 + i, -5 + i, "air");
      }

      for (int i = 0; i < 4; i++) {
         for (int x = -3; x <= 3; x++) {
            for (int y = 0; y <= 3 - i; y++) {
               this.b(x, y, 7 + i, "stone_bricks");
            }

            this.b(x, 4 - i, 7 + i, "stone_brick_stairs[facing=north]");
         }
      }

      for (int x : new int[]{-5, 5}) {
         this.b(x, 5, 7, "blue_wall_banner[facing=south]");
         this.b(x, 4, 8, "lantern[hanging=false]");
      }

      this.piso(-2, 11, 2, 13, 0, "stone_bricks");
      this.entrada(0, 13);
      this.torre(-10, -38, 14, this.nivel >= 5);
      this.torre(10, -38, 14, this.nivel >= 5);
      this.torre(-10, -27, 11, this.nivel >= 5);
      this.torre(10, -27, 11, this.nivel >= 5);
      if (this.nivel >= 5) {
         this.local("santuario", 19, -34, 0);
         this.reservar(-4, -6, 4, 6);
         this.volume(0, 0, 3, 5, 10, false);
         this.porta(0, 5, 0);

         for (int y = 3; y <= 8; y++) {
            for (int x = -1; x <= 1; x++) {
               this.b(x, y, 5, "blue_stained_glass_pane");
            }
         }

         this.porta(0, 5, 0);
         this.b(0, 1, -3, "lectern[facing=south]");
         this.b(0, 2, -4, "sea_lantern");
         this.piso(-1, 6, 1, 7, 0, "stone_bricks");
         this.entrada(0, 7);
      }
   }

   private void defesas() {
      this.local("defesas", 0, 0, 0);
      int[][] v = new int[][]{{-27, -29}, {-17, -44}, {17, -44}, {28, -29}, {28, 19}, {16, 28}, {-17, 28}, {-28, 15}};

      for (int j = 0; j < v.length; j++) {
         int[] a = v[j];
         int[] c = v[(j + 1) % v.length];
         int passos = Math.max(Math.abs(c[0] - a[0]), Math.abs(c[1] - a[1]));

         for (int i = 0; i <= passos; i++) {
            int x = (int)Math.round(a[0] + (double)(c[0] - a[0]) * i / passos);
            int z = (int)Math.round(a[1] + (double)(c[1] - a[1]) * i / passos);
            if (z < 27 || Math.abs(x) > 3) {
               for (int y = 0; y <= 4; y++) {
                  this.b(x, y, z, y == 0 ? "mossy_stone_bricks" : "stone_bricks");
               }

               if (i % 2 == 0) {
                  this.b(x, 5, z, "stone_brick_wall");
               }
            }
         }
      }

      for (int x : new int[]{-5, 5}) {
         this.torre(x, 27, 8, false);
         this.local("defesas", 0, 0, 0);
      }

      for (int x = -3; x <= 3; x++) {
         this.b(x, 6, 28, "stone_bricks");
      }

      this.entrada(0, 29);
   }

   private void caminhos() {
      this.local("ruas", 0, 0, 0);

      for (PlantaHumana.Entrada alvo : this.entradas) {
         String inicio = "0,4";
         String fim = alvo.x + "," + alvo.z;
         ArrayDeque<String> fila = new ArrayDeque<>();
         HashMap<String, String> antes = new HashMap<>();
         fila.add(inicio);
         antes.put(inicio, null);
         int[][] direcoes = this.rng(450).nextBoolean() ? new int[][]{{0, 1}, {1, 0}, {0, -1}, {-1, 0}} : new int[][]{{1, 0}, {0, 1}, {-1, 0}, {0, -1}};

         while (!fila.isEmpty() && !antes.containsKey(fim)) {
            String a = fila.removeFirst();
            String[] v = a.split(",");
            int x = Integer.parseInt(v[0]);
            int z = Integer.parseInt(v[1]);

            for (int[] d : direcoes) {
               int xx = x + d[0];
               int zz = z + d[1];
               String k = xx + "," + zz;
               if (!(Math.hypot(xx, zz) > Regras.raioTerritorio(this.nivel)) && !antes.containsKey(k) && (!this.lotes.contains(k) || k.equals(fim))) {
                  antes.put(k, a);
                  fila.add(k);
               }
            }
         }

         if (antes.containsKey(fim)) {
            for (String a = fim; a != null; a = antes.get(a)) {
               String[] v = a.split(",");
               int x = Integer.parseInt(v[0]);
               int z = Integer.parseInt(v[1]);

               for (int[] dx : new int[][]{{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                  if (!this.lotes.contains(x + dx[0] + "," + (z + dx[1]))) {
                     this.leve(x + dx[0], 0, z + dx[1], (x + z) % 7 == 0 ? "cobblestone" : "dirt_path");
                  }
               }
            }
         }
      }
   }

   private void conectarCercas() {
      for (PlantaAldeia.Bloco b : new ArrayList<>(this.blocos.values())) {
         if (b.estado().endsWith("_fence")) {
            StringBuilder s = new StringBuilder(b.estado()).append('[');
            String[] faces = new String[]{"east", "west", "south", "north"};
            int[][] d = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

            for (int i = 0; i < 4; i++) {
               PlantaAldeia.Bloco vizinho = this.blocos.get(b.x() + d[i][0] + "," + b.y() + "," + (b.z() + d[i][1]));
               String n = vizinho == null ? "air" : vizinho.estado();
               boolean liga = n.contains("_fence") || n.contains("_log") || n.contains("_planks") || n.contains("terracotta") || n.equals("stone_bricks");
               if (i > 0) {
                  s.append(',');
               }

               s.append(faces[i]).append('=').append(liga);
            }

            this.blocos.put(b.pos(), new PlantaAldeia.Bloco(b.x(), b.y(), b.z(), s.append(']').toString(), b.grupo()));
         }
      }
   }

   private void planejar() {
      for (int i = 0; i < PlantaAldeia.casasPara(this.nivel); i++) {
         this.casa(i);
      }

      this.praca();
      this.cultivo();
      if (this.nivel >= 2) {
         this.oficina();
      }

      if (this.nivel >= 3) {
         this.taverna();
         this.moinho();
         this.mercado();
      }

      if (this.nivel >= 4) {
         this.castelo();
         this.defesas();
      }

      this.caminhos();
   }

   private record Entrada(int x, int z) {
   }

   private record Lote(int x, int z, int giro, int largura, boolean sobrado) {
   }
}
