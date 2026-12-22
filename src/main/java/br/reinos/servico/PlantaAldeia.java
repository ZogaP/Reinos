package br.reinos.servico;

import br.reinos.modelo.Raca;
import br.reinos.regras.Regras;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class PlantaAldeia {
   private final Map<String, PlantaAldeia.Bloco> blocos = new LinkedHashMap<>();
   private final PaletaAldeia p;
   private final int nivel;
   private final VariacaoBase variacao;
   private String grupo = "praca";
   private static final int[][] CASAS = new int[][]{{-11, -7}, {11, -7}, {0, -17}, {-15, 9}, {15, 9}, {0, 19}, {-16, -19}, {16, -19}};

   private PlantaAldeia(Raca r, int nivel, VariacaoBase variacao) {
      this.p = PaletaAldeia.porRaca(r);
      this.nivel = Math.max(1, nivel);
      this.variacao = variacao;
   }

   public static int casasPara(int nivel) {
      return Math.min(8, 2 + Math.max(1, nivel));
   }

   public static int[] casa(int i) {
      return (int[])CASAS[Math.floorMod(i, CASAS.length)].clone();
   }

   public static List<PlantaAldeia.Bloco> desenhar(Raca r, int nivel) {
      return desenhar(r, nivel, VariacaoBase.TRADICIONAL);
   }

   public static List<PlantaAldeia.Bloco> desenhar(Raca r, int nivel, VariacaoBase variacao) {
      PlantaAldeia a = new PlantaAldeia(r, nivel, variacao == null ? VariacaoBase.TRADICIONAL : variacao);
      a.planejar();
      a.blocos.values().removeIf(b -> Math.hypot(b.x(), b.z()) > Regras.raioTerritorio(nivel));
      return new ArrayList<>(a.blocos.values());
   }

   public static List<PlantaAldeia.Bloco> desenhar(Raca r, int nivel, VariacaoBase variacao, Long semente) {
      return semente == null ? desenhar(r, nivel, variacao) : PlantaRacial.desenhar(r, nivel, variacao, semente);
   }

   public static List<PlantaAldeia.Bloco> desenhar(Raca r, int nivel, VariacaoBase variacao, Long semente, AmbienteBase ambiente) {
      return semente == null ? desenhar(r, nivel, variacao) : PlantaRacial.desenhar(r, nivel, variacao, semente, ambiente);
   }

   public static List<PlantaAldeia.Bloco> desenhar(Raca r, int nivel, VariacaoBase variacao, Long semente, AmbienteBase ambiente, int versao) {
      if (versao > 4) {
         throw new IllegalArgumentException("Versão de projeto mais nova que este gerador: " + versao);
      } else if (semente != null && versao == 4) {
         if (r != Raca.HUMANO) {
            throw new IllegalArgumentException("Projeto humano incompatível com a raça");
         } else {
            return PlantaHumana.desenhar(nivel, semente, variacao);
         }
      } else if (semente != null && versao == 3) {
         return PlantaComposta.desenhar(r, nivel, variacao, semente, ambiente);
      } else {
         return semente != null && versao == 2
            ? PlantaReferencias.desenhar(r, nivel, variacao, semente, ambiente)
            : desenhar(r, nivel, variacao, semente, ambiente);
      }
   }

   public static int versaoNova(Raca r) {
      return r == Raca.HUMANO ? 4 : 3;
   }

   private void b(int x, int y, int z, String s) {
      PlantaAldeia.Bloco v = new PlantaAldeia.Bloco(x, y, z, s, this.grupo);
      this.blocos.put(v.pos(), v);
   }

   private void area(int x0, int z0, int lx, int lz, int altura) {
      for (int x = x0; x < x0 + lx; x++) {
         for (int z = z0; z < z0 + lz; z++) {
            this.b(x, 0, z, this.p.base());

            for (int y = 1; y <= altura; y++) {
               this.b(x, y, z, "air");
            }
         }
      }
   }

   private void luz(int x, int y, int z, boolean pendente) {
      String s = this.p.luz();
      this.b(x, y, z, s.endsWith("lantern") && !s.equals("sea_lantern") ? s + "[hanging=" + pendente + "]" : s);
   }

   private void teto(int x0, int z0, int lx, int lz, int y0) {
      if (this.variacao == VariacaoBase.TERRACOS) {
         for (int x = x0 - 1; x <= x0 + lx; x++) {
            for (int z = z0 - 1; z <= z0 + lz; z++) {
               this.b(x, y0, z, this.p.laje() + "[type=bottom]");
               if (x == x0 - 1 || x == x0 + lx || z == z0 - 1 || z == z0 + lz) {
                  this.b(x, y0 + 1, z, this.p.base());
               }
            }
         }
      } else if (this.variacao == VariacaoBase.PAVILHOES) {
         for (int dz = -1; dz <= lz; dz++) {
            int y = y0 + Math.min(dz + 1, lz - dz);

            for (int x = x0 - 1; x <= x0 + lx; x++) {
               this.b(x, y, z0 + dz, dz == lz / 2 ? this.p.laje() + "[type=bottom]" : this.p.telhado() + "[facing=" + (dz < lz / 2 ? "south" : "north") + "]");
            }

            if (dz >= 0 && dz < lz) {
               for (int yy = y0; yy < y; yy++) {
                  this.b(x0, yy, z0 + dz, this.p.parede());
                  this.b(x0 + lx - 1, yy, z0 + dz, this.p.parede());
               }
            }
         }
      } else {
         for (int dx = -1; dx <= lx; dx++) {
            int sobe = Math.min(dx + 1, lx - dx);
            int y = y0 + sobe;

            for (int zx = z0 - 1; zx <= z0 + lz; zx++) {
               if (dx == lx / 2) {
                  this.b(x0 + dx, y, zx, this.p.laje() + "[type=bottom]");
               } else {
                  this.b(x0 + dx, y, zx, this.p.telhado() + "[facing=" + (dx < lx / 2 ? "east" : "west") + "]");
               }
            }

            if (dx >= 0 && dx < lx) {
               for (int yy = y0; yy < y; yy++) {
                  this.b(x0 + dx, yy, z0, this.p.parede());
                  this.b(x0 + dx, yy, z0 + lz - 1, this.p.parede());
               }
            }
         }
      }
   }

   private void porta(int x, int z, String face) {
      this.b(x, 1, z, this.p.porta() + "[facing=" + face + ",half=lower]");
      this.b(x, 2, z, this.p.porta() + "[facing=" + face + ",half=upper]");
   }

   private void quarto(int cx, int cz, int i) {
      String[] cores = new String[]{"blue", "green", "red", "cyan", "purple", "orange", "yellow", "brown"};
      this.b(cx + 1, 1, cz - 1, "white_bed[facing=north,part=head]");
      this.b(cx + 1, 1, cz, "white_bed[facing=north,part=foot]");
      this.b(cx - 2, 1, cz - 2, "chest[facing=south]");
      this.b(cx - 1, 1, cz - 2, "bookshelf");
      this.b(cx - 1, 2, cz - 2, "potted_fern");
      this.b(cx + 2, 1, cz - 2, "barrel[facing=up]");
      this.b(cx - 2, 1, cz, "spruce_fence");
      this.b(cx - 2, 2, cz, "white_carpet");
      this.b(cx - 2, 1, cz + 1, "spruce_stairs[facing=north]");
      this.b(cx - 2, 1, cz - 1, "spruce_stairs[facing=south]");
      String[] postos = new String[]{
         "crafting_table",
         "smoker[facing=west]",
         "fletching_table",
         "loom[facing=west]",
         "stonecutter[facing=west]",
         "cartography_table",
         "lectern[facing=west]",
         "barrel"
      };
      this.b(cx + 2, 1, cz + 1, postos[i % postos.length]);
      this.b(cx, 1, cz + 1, cores[i % cores.length] + "_carpet");
      this.b(cx, 1, cz + 2, cores[i % cores.length] + "_carpet");
   }

   private void casa(int cx, int cz, int i, boolean prefeitura) {
      this.grupo = prefeitura ? "salao" : "casa_" + i;
      int lx = prefeitura ? (this.nivel >= 5 ? 13 : (this.nivel >= 3 ? 11 : 9)) : 7;
      int lz = prefeitura ? (this.nivel >= 5 ? 13 : 9) : 7;
      int x0 = cx - lx / 2;
      int z0 = cz - lz / 2;
      int altura = prefeitura ? 5 : (this.nivel >= 4 && i % 2 == 0 ? 8 : 4);
      this.area(x0 - 1, z0 - 1, lx + 2, lz + 2, altura + lx / 2 + 3);

      for (int x = x0; x < x0 + lx; x++) {
         for (int z = z0; z < z0 + lz; z++) {
            this.b(x, 0, z, this.p.piso());
         }
      }

      for (int y = 1; y <= altura; y++) {
         for (int x = x0; x < x0 + lx; x++) {
            for (int z = z0; z < z0 + lz; z++) {
               if (x == x0 || x == x0 + lx - 1 || z == z0 || z == z0 + lz - 1) {
                  boolean canto = (x == x0 || x == x0 + lx - 1) && (z == z0 || z == z0 + lz - 1);
                  boolean viga = canto || y == altura;
                  boolean janela = (y == 2 || y == 6) && !canto && ((x - x0) % 3 == 1 || (z - z0) % 3 == 1);
                  this.b(x, y, z, viga ? this.p.tronco() : (janela ? this.p.vidro() : (y == 1 && this.nivel >= 3 ? this.p.base() : this.p.parede())));
               }
            }
         }
      }

      this.teto(x0, z0, lx, lz, altura + 1);
      this.porta(cx, z0 + lz - 1, "south");
      this.b(cx, altura, cz, this.p.tronco());
      this.luz(cx, altura - 1, cz, true);
      this.b(cx - 2, 1, z0 + lz, "oak_leaves[persistent=true]");
      this.b(cx + 2, 1, z0 + lz, "oak_leaves[persistent=true]");
      if (!prefeitura) {
         this.quarto(cx, cz, i);
         if (altura >= 8) {
            for (int x = cx - 2; x <= cx + 2; x++) {
               for (int zx = cz - 2; zx <= cz + 2; zx++) {
                  if (x != cx - 1 || zx != cz - 2) {
                     this.b(x, 4, zx, this.p.piso());
                  }
               }
            }

            for (int k = 0; k < 4; k++) {
               this.b(cx - 1, k + 1, cz + 1 - k, "spruce_stairs[facing=north]");
            }

            this.b(cx + 2, 5, cz - 2, "bookshelf");
            this.b(cx + 2, 5, cz - 1, "barrel[facing=up]");
            this.luz(cx, 3, cz, true);
         }

         if (this.nivel >= 3) {
            this.b(x0, 1, z0, "smoker[facing=east]");

            for (int y = 2; y <= altura + 3; y++) {
               this.b(x0, y, z0, "stone_bricks");
            }

            this.b(x0, altura + 4, z0, "stone_brick_wall");
         }
      } else {
         this.b(0, 1, -3, this.nivel >= 4 ? "gold_block" : "spruce_planks");
         this.b(0, 2, -3, "spruce_stairs[facing=south]");

         for (int zxx = -2; zxx <= lz / 2 - 1; zxx++) {
            this.b(0, 1, zxx, "blue_carpet");
         }

         this.b(-3, 1, -2, "bookshelf");
         this.b(-3, 2, -2, "bookshelf");
         this.b(-3, 1, -1, "lectern[facing=east]");
         this.b(3, 1, -2, "chest[facing=west]");
         this.b(3, 1, -1, "barrel[facing=up]");

         for (int zxx = 0; zxx <= 2; zxx++) {
            this.b(3, 1, zxx, "spruce_fence");
            this.b(3, 2, zxx, "blue_carpet");
            this.b(2, 1, zxx, "spruce_stairs[facing=east]");
         }

         this.b(-3, 1, 2, "bookshelf");
         this.b(-3, 2, 2, "potted_red_tulip");
         if (this.nivel >= 5) {
            for (int sx : new int[]{-1, 1}) {
               this.torre(sx * 8, -3, 8);
            }
         }
      }
   }

   private void tenda(int cx, int cz, int i, boolean salao) {
      this.grupo = salao ? "salao" : "casa_" + i;
      this.area(cx - 3, cz - 3, 7, 7, 7);

      for (int x = -2; x <= 2; x++) {
         for (int z = -2; z <= 2; z++) {
            this.b(cx + x, 0, cz + z, "spruce_planks");
         }
      }

      for (int x = -3; x <= 3; x++) {
         for (int z = -3; z <= 3; z++) {
            int y = this.variacao == VariacaoBase.TERRACOS ? 3 : (this.variacao == VariacaoBase.PAVILHOES ? 5 - Math.abs(z) : 5 - Math.abs(x));
            this.b(
               cx + x,
               y,
               cz + z,
               this.variacao == VariacaoBase.TRADICIONAL ? "white_wool" : (this.variacao == VariacaoBase.PAVILHOES ? "cyan_wool" : "green_wool")
            );
         }
      }

      for (int z : new int[]{-3, 3}) {
         for (int y = 1; y <= 3; y++) {
            this.b(cx, y, cz + z, "oak_fence");
         }
      }

      this.b(cx + 1, 1, cz - 1, "white_bed[facing=north,part=head]");
      this.b(cx + 1, 1, cz, "white_bed[facing=north,part=foot]");
      this.b(cx - 1, 1, cz - 1, "barrel[facing=up]");
      this.b(cx - 2, 1, cz + 2, "spruce_fence");
      this.luz(cx - 2, 2, cz + 2, false);
      if (salao) {
         this.b(cx + 1, 1, cz - 1, "air");
         this.b(cx + 1, 1, cz, "air");
         this.b(0, 1, -3, "spruce_stairs[facing=south]");
      }
   }

   private void caminho(int x, int z) {
      String antes = this.grupo;
      this.grupo = "ruas";
      int n = Math.max(Math.abs(x), Math.abs(z));

      for (int i = 0; i <= n; i++) {
         int xx = x * i / Math.max(1, n);
         int zz = z * i / Math.max(1, n);

         for (int dx = 0; dx < 2; dx++) {
            PlantaAldeia.Bloco atual = this.blocos.get(xx + dx + ",0," + zz);
            if (atual == null) {
               this.b(xx + dx, 0, zz, this.nivel >= 3 ? "cobblestone" : "dirt_path");
            }
         }
      }

      this.grupo = antes;
   }

   private void torre(int cx, int cz, int altura) {
      for (int x = cx - 2; x <= cx + 2; x++) {
         for (int z = cz - 2; z <= cz + 2; z++) {
            for (int y = 0; y <= altura; y++) {
               this.b(x, y, z, x != cx - 2 && x != cx + 2 && z != cz - 2 && z != cz + 2 ? "air" : this.p.base());
            }

            if ((x + z) % 2 == 0) {
               this.b(x, altura + 1, z, this.p.base());
            }
         }
      }
   }

   private void muralha() {
      this.grupo = "muralha";
      int r = this.nivel >= 4 ? 40 : 29;
      int h = this.nivel >= 4 ? 5 : 3;
      Set<String> borda = new HashSet<>();

      for (int x = -r; x <= r; x++) {
         int z = (int)Math.round(Math.sqrt(r * r - x * x));

         for (int sinal : new int[]{-1, 1}) {
            borda.add(x + "," + sinal * z);
         }
      }

      for (int z = -r; z <= r; z++) {
         int x = (int)Math.round(Math.sqrt(r * r - z * z));

         for (int sinal : new int[]{-1, 1}) {
            borda.add(sinal * x + "," + z);
         }
      }

      for (String ponto : borda) {
         String[] v = ponto.split(",");
         int x = Integer.parseInt(v[0]);
         int z = Integer.parseInt(v[1]);
         if (z <= r - 2 || Math.abs(x) > 2) {
            for (int y = 0; y <= h; y++) {
               this.b(x, y, z, this.p.base());
            }

            if ((x + z) % 2 == 0) {
               this.b(x, h + 1, z, this.p.base());
            }
         }
      }

      for (int[] c : new int[][]{{-r, 0}, {r, 0}, {0, -r}}) {
         this.torre(c[0], c[1], h + 2);
      }

      for (int x : new int[]{-5, 5}) {
         this.torre(x, r - 1, h + 3);
      }

      for (int x = -2; x <= 2; x++) {
         this.b(x, h + 2, r - 1, this.p.base());
      }
   }

   private void planejar() {
      if (this.nivel == 1) {
         this.tenda(0, 0, 0, true);
         int[][] c = new int[][]{{-9, -7}, {9, -7}, {0, 10}};

         for (int i = 0; i < c.length; i++) {
            this.tenda(c[i][0], c[i][1], i, false);
            this.caminho(c[i][0], c[i][1] + 4);
         }
      } else {
         this.casa(0, 0, 0, true);

         for (int i = 0; i < casasPara(this.nivel); i++) {
            int[] c = casa(i);
            this.casa(c[0], c[1], i, false);
            this.caminho(c[0], c[1] + 4);
         }

         this.grupo = "poco";
         this.area(-2, 8, 5, 5, 6);

         for (int x = -1; x <= 1; x++) {
            for (int z = 9; z <= 11; z++) {
               this.b(x, 1, z, x == 0 && z == 10 ? "water" : this.p.base());
            }
         }

         for (int x : new int[]{-2, 2}) {
            this.b(x, 1, 10, "oak_fence");
            this.b(x, 2, 10, "oak_fence");
         }

         for (int x = -2; x <= 2; x++) {
            for (int z = 8; z <= 12; z++) {
               this.b(x, 3, z, this.p.laje());
            }
         }

         this.grupo = "oficina";
         this.area(7, 4, 7, 5, 7);

         for (int x : new int[]{7, 13}) {
            for (int z : new int[]{4, 8}) {
               for (int y = 1; y <= 3; y++) {
                  this.b(x, y, z, this.p.tronco());
               }
            }
         }

         this.teto(7, 4, 7, 5, 4);
         this.b(9, 1, 5, "anvil");
         this.b(11, 1, 5, "blast_furnace[facing=south]");
         this.b(12, 1, 5, "smithing_table");

         for (int y = 2; y <= 7; y++) {
            this.b(11, y, 5, "stone_bricks");
         }

         this.b(11, 8, 5, "stone_brick_wall");
         this.b(8, 1, 5, "barrel[facing=up]");
         this.b(8, 4, 7, this.p.tronco());
         this.luz(8, 3, 7, true);
         if (this.nivel >= 3) {
            this.muralha();
         }
      }

      this.grupo = "fazenda";
      int fx = this.nivel == 1 ? 7 : 8;
      int fz = this.nivel == 1 ? 8 : 18;
      int raio = this.nivel == 1 ? 2 : 3;
      this.area(fx - raio - 1, fz - raio - 1, raio * 2 + 3, raio * 2 + 3, 3);

      for (int x = fx - raio; x <= fx + raio; x++) {
         for (int z = fz - raio; z <= fz + raio; z++) {
            this.b(x, 0, z, x == fx && z == fz ? "water" : "farmland[moisture=7]");
            if (x != fx || z != fz) {
               this.b(x, 1, z, "wheat[age=7]");
            }
         }
      }

      if (this.nivel >= 3) {
         this.grupo = "pedreira";

         for (int x = -22; x <= -18; x++) {
            for (int zx = 15; zx <= 19; zx++) {
               for (int y = -5; y <= 0; y++) {
                  this.b(x, y, zx, y == -5 ? "bedrock" : ((x + zx + y) % 9 == 0 ? "iron_ore" : "stone"));
               }
            }
         }

         for (int x = -23; x <= -17; x++) {
            for (int zx = 14; zx <= 20; zx++) {
               if (x == -23 || x == -17 || zx == 14 || zx == 20) {
                  this.b(x, 1, zx, x == -20 && zx == 14 ? "oak_fence_gate[facing=north]" : "oak_fence");
               }
            }
         }
      }
   }

   public record Bloco(int x, int y, int z, String estado, String grupo) {
      public String pos() {
         return this.x + "," + this.y + "," + this.z;
      }
   }
}
