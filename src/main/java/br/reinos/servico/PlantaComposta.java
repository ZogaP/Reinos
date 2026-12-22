package br.reinos.servico;

import br.reinos.modelo.Raca;
import br.reinos.regras.Regras;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public final class PlantaComposta {
   private final Raca raca;
   private final int nivel;
   private final long seed;
   private final PlantaComposta.Estilo e;
   private final Map<String, PlantaAldeia.Bloco> blocos = new LinkedHashMap<>();
   private final Set<String> lotes = new HashSet<>();
   private final List<PlantaComposta.Entrada> entradas = new ArrayList<>();
   private String grupo = "praca";
   private int giro;
   private int centroX;
   private int centroZ;
   private List<int[]> direcoes;

   private int[] girar(int x, int z) {
      int dx = x - this.centroX;
      int dz = z - this.centroZ;

      return switch (this.giro) {
         case 1 -> new int[]{this.centroX - dz, this.centroZ + dx};
         case 2 -> new int[]{this.centroX - dx, this.centroZ - dz};
         case 3 -> new int[]{this.centroX + dz, this.centroZ - dx};
         default -> new int[]{x, z};
      };
   }

   private String orientar(String s) {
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

   private void entrada(int x, int y, int z) {
      int[] a = this.girar(x, z);
      this.entradas.add(new PlantaComposta.Entrada(a[0], y, a[1]));
   }

   private void orientarCasa(int x, int z) {
      this.centroX = x;
      this.centroZ = z;
      this.giro = Math.abs(x) > Math.abs(z) ? (x > 0 ? 1 : 3) : (z > 0 ? 2 : 0);
   }

   private PlantaComposta(Raca r, int n, VariacaoBase opcao, long s, AmbienteBase ambiente) {
      this.raca = r == null ? Raca.HUMANO : r;
      this.nivel = Math.max(1, n);
      this.seed = misturar(s ^ (opcao.ordinal() + 1) * 7146057691288625177L);
      this.e = estilo(this.raca, ambiente);
   }

   private static PlantaComposta.Estilo estilo(Raca r, AmbienteBase a) {
      PlantaRacial.Cultura c = PlantaRacial.cultura(r, a);
      PaletaAldeia p = PaletaAldeia.porRaca(r);
      String parede = c.parede();
      String viga = c.suporte();
      String base = p.base();
      String escada = p.telhado();
      String laje = p.laje();
      String telha = c.cobertura();
      String cor = "blue";
      switch (r) {
         case HUMANO:
            parede = "white_terracotta";
            viga = "oak_log";
            base = "stone_bricks";
            escada = "deepslate_tile_stairs";
            laje = "deepslate_tile_slab";
            telha = "blue_wool";
            break;
         case ANAO:
            parede = "stone_bricks";
            viga = "polished_andesite";
            base = "polished_deepslate";
            escada = "stone_brick_stairs";
            laje = "stone_brick_slab";
            telha = "stone_bricks";
            cor = "orange";
            if (a != AmbienteBase.PADRAO) {
               parede = c.parede();
               viga = c.suporte();
               base = c.piso();
               telha = c.cobertura();
            }
            break;
         case GNOMO:
            parede = "white_terracotta";
            viga = "oak_log";
            base = "mossy_cobblestone";
            escada = "brick_stairs";
            laje = "brick_slab";
            telha = "cut_copper";
            cor = "yellow";
            break;
         case ELFO:
            parede = a == AmbienteBase.TAIGA ? "spruce_planks" : (a == AmbienteBase.CEREJEIRA ? "cherry_planks" : "birch_planks");
            viga = c.suporte();
            escada = a == AmbienteBase.CEREJEIRA ? "cherry_stairs" : "birch_stairs";
            laje = a == AmbienteBase.CEREJEIRA ? "cherry_slab" : "birch_slab";
            telha = a == AmbienteBase.CEREJEIRA ? "cherry_leaves[persistent=true]" : "moss_block";
            cor = "green";
            break;
         case ELFO_SOMBRIO:
            parede = "white_terracotta";
            viga = "deepslate_bricks";
            escada = "deepslate_tile_stairs";
            laje = "deepslate_tile_slab";
            telha = "deepslate_tiles";
            cor = "purple";
            break;
         case GOBLIN:
            parede = "mud_bricks";
            viga = "mangrove_log";
            escada = "mangrove_stairs";
            laje = "mangrove_slab";
            telha = "orange_terracotta";
            cor = "orange";
            break;
         case ORC:
            parede = "dark_oak_planks";
            viga = "stripped_dark_oak_log";
            escada = "acacia_stairs";
            laje = "acacia_slab";
            telha = "red_terracotta";
            cor = "red";
            break;
         case MEIO_GIGANTE:
            parede = "stone_bricks";
            viga = "stripped_spruce_log";
            base = "polished_andesite";
            escada = "stone_brick_stairs";
            laje = "stone_brick_slab";
            telha = "stone_bricks";
            cor = "gray";
            break;
         case DRACONIANO:
            parede = "polished_blackstone_bricks";
            viga = "basalt";
            base = "polished_blackstone";
            escada = "polished_blackstone_brick_stairs";
            laje = "cut_copper_slab";
            telha = "cut_copper";
            cor = "orange";
            break;
         case MORTO_VIVO:
            parede = "stone_bricks";
            viga = "polished_blackstone";
            base = "mossy_cobblestone";
            escada = "deepslate_tile_stairs";
            laje = "deepslate_tile_slab";
            telha = "mossy_stone_bricks";
            cor = "purple";
            break;
         case TRITAO:
            parede = "prismarine_bricks";
            viga = "quartz_pillar";
            base = "prismarine";
            escada = "dark_prismarine_stairs";
            laje = "quartz_slab";
            telha = "dark_prismarine";
            cor = "cyan";
            break;
         case LICANTROPO:
            parede = "spruce_planks";
            viga = "spruce_log";
            base = "mossy_cobblestone";
            escada = "dark_oak_stairs";
            laje = "dark_oak_slab";
            telha = "dark_oak_planks";
            cor = "purple";
            break;
         case FADA:
            parede = "cherry_planks";
            viga = "stripped_cherry_log";
            base = "mossy_cobblestone";
            escada = "cherry_stairs";
            laje = "cherry_slab";
            telha = "pink_wool";
            cor = "pink";
      }

      return new PlantaComposta.Estilo(
         parede,
         viga,
         base,
         escada,
         laje,
         telha,
         r == Raca.ELFO_SOMBRIO ? "purple_stained_glass_pane" : "glass_pane",
         p.porta(),
         r != Raca.FADA && a != AmbienteBase.CEREJEIRA ? "oak_leaves[persistent=true]" : "cherry_leaves[persistent=true]",
         cor + "_wall_banner[facing=south]"
      );
   }

   public static List<PlantaAldeia.Bloco> desenhar(Raca r, int n, VariacaoBase v, long seed, AmbienteBase ambiente) {
      PlantaComposta a = new PlantaComposta(r, n, v, seed, ambiente);
      a.planejar();
      return new ArrayList<>(a.blocos.values());
   }

   private static long misturar(long n) {
      n = (n ^ n >>> 30) * -4658895280553007687L;
      n = (n ^ n >>> 27) * -7723592293110705685L;
      return n ^ n >>> 31;
   }

   private Random rng(int canal) {
      return new Random(misturar(this.seed + -7046029254386353131L * canal));
   }

   private void b(int x, int y, int z, String estado) {
      int[] a = this.girar(x, z);
      x = a[0];
      z = a[1];
      estado = this.orientar(estado);
      if (!(Math.hypot(x, z) > Regras.raioTerritorio(this.nivel))) {
         PlantaAldeia.Bloco b = new PlantaAldeia.Bloco(x, y, z, estado, this.grupo);
         this.blocos.put(b.pos(), b);
      }
   }

   private void leve(int x, int y, int z, String estado) {
      int[] a = this.girar(x, z);
      if (!this.blocos.containsKey(a[0] + "," + y + "," + a[1])) {
         this.b(x, y, z, estado);
      }
   }

   private String vazio() {
      return this.raca == Raca.TRITAO ? "water" : "air";
   }

   private void reservar(int cx, int cz, int rx, int rz) {
      for (int x = cx - rx; x <= cx + rx; x++) {
         for (int z = cz - rz; z <= cz + rz; z++) {
            int[] a = this.girar(x, z);
            this.lotes.add(a[0] + "," + a[1]);
         }
      }
   }

   private int[] sitio(int i) {
      ArrayList<int[]> sitios = new ArrayList<>(List.of(new int[]{0, -10}, new int[]{-10, 0}, new int[]{10, 0}, new int[]{0, 10}));
      Collections.shuffle(sitios, this.rng(0));
      if (i < 4) {
         int[] s = (int[])sitios.get(i).clone();
         int desloca = this.rng(i + 1).nextInt(3) - 1;
         int recuo = 1;
         if (s[0] == 0) {
            s[0] += desloca;
            s[1] += Integer.signum(s[1]) * recuo;
         } else {
            s[1] += desloca;
            s[0] += Integer.signum(s[0]) * recuo;
         }

         return s;
      } else {
         return (int[])new int[][]{{-12, 12}, {13, 13}, {-23, -10}, {23, -10}, {0, 26}}[i - 4].clone();
      }
   }

   private int alturaChao(int i) {
      return switch (this.raca) {
         case ANAO, ELFO_SOMBRIO -> 3 * Math.floorMod(i, 3);
         default -> 0;
         case ELFO, FADA -> 2 + 2 * Math.floorMod(i, 3);
         case GOBLIN -> 2 + Math.floorMod(i, 2);
      };
   }

   private void piso(int cx, int sy, int cz, int rx, int rz) {
      for (int x = cx - rx; x <= cx + rx; x++) {
         for (int z = cz - rz; z <= cz + rz; z++) {
            if (sy > 0) {
               for (int y = 0; y < sy; y++) {
                  boolean pilar = Math.abs(x - cx) == rx && Math.abs(z - cz) == rz;
                  boolean aterro = this.grupo.equals("palacio") && this.raca != Raca.GOBLIN && this.raca != Raca.ELFO && this.raca != Raca.FADA
                     || this.raca == Raca.ANAO
                     || this.raca == Raca.ELFO_SOMBRIO;
                  this.b(x, y, z, pilar ? this.e.viga() : (aterro ? this.e.base() : this.vazio()));
               }
            }

            this.b(
               x,
               sy,
               z,
               Math.abs(x - cx) != rx && Math.abs(z - cz) != rz
                  ? (
                     this.raca == Raca.TRITAO
                        ? "prismarine_bricks"
                        : (this.raca != Raca.ANAO && this.raca != Raca.MEIO_GIGANTE ? "spruce_planks" : this.e.base())
                  )
                  : this.e.base()
            );
         }
      }
   }

   private void lampada(int x, int y, int z, boolean suspensa) {
      String s = this.raca == Raca.TRITAO ? "sea_lantern" : (this.raca != Raca.MORTO_VIVO && this.raca != Raca.ELFO_SOMBRIO ? "lantern" : "soul_lantern");
      this.b(x, y, z, s.endsWith("lantern") && !s.equals("sea_lantern") ? s + "[hanging=" + suspensa + "]" : s);
   }

   private void porta(int x, int sy, int z) {
      if (this.raca != Raca.MEIO_GIGANTE) {
         this.b(x, sy + 1, z, this.e.porta() + "[half=lower,facing=south]");
         this.b(x, sy + 2, z, this.e.porta() + "[half=upper,facing=south]");
      } else {
         for (int dx = -1; dx <= 1; dx++) {
            for (int y = 1; y <= 4; y++) {
               this.b(x + dx, sy + y, z, this.vazio());
            }
         }
      }
   }

   private void mobilia(int cx, int sy, int cz, int i, boolean salao) {
      if (salao) {
         this.b(cx, sy + 1, cz - 2, this.e.viga());
         this.b(cx, sy + 2, cz - 2, "spruce_stairs[facing=south]");
         this.b(cx - 2, sy + 1, cz - 1, "lectern[facing=east]");
      } else {
         String cor = new String[]{"blue", "green", "cyan", "red", "purple", "yellow", "brown", "pink"}[this.rng(i + 200).nextInt(8)];
         this.b(cx + 1, sy + 1, cz - 1, cor + "_bed[facing=north,part=head]");
         this.b(cx + 1, sy + 1, cz, cor + "_bed[facing=north,part=foot]");
         this.b(cx - 1, sy + 1, cz - 1, "barrel[facing=up]");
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
         this.b(cx - 1, sy + 1, cz + 1, postos[i % 8]);
         this.b(cx + 2, sy + 1, cz - 1, "bookshelf");
         this.b(cx + 2, sy + 2, cz - 1, "bookshelf");
      }
   }

   private void tenda(int cx, int sy, int cz, int i, boolean salao) {
      this.grupo = salao ? "salao" : "casa_" + i;
      this.reservar(cx, cz, 4, 4);
      this.piso(cx, sy, cz, 3, 3);
      String lona = this.raca == Raca.ANAO
         ? "spruce_planks"
         : (this.raca == Raca.ORC ? "red_wool" : (this.raca == Raca.LICANTROPO ? "brown_wool" : (this.raca == Raca.GOBLIN ? "orange_wool" : "white_wool")));

      for (int x = -3; x <= 3; x++) {
         for (int z = -3; z <= 3; z++) {
            for (int y = 1; y <= 5; y++) {
               this.b(cx + x, sy + y, cz + z, this.vazio());
            }

            int h = 5 - Math.abs(x);
            this.b(cx + x, sy + h, cz + z, lona);
         }
      }

      for (int z : new int[]{-3, 3}) {
         for (int y = 1; y <= 4; y++) {
            this.b(cx, sy + y, cz + z, this.e.viga());
         }
      }

      for (int y = 1; y <= 3; y++) {
         this.b(cx, sy + y, cz + 3, this.vazio());
      }

      this.lampada(cx, sy + 3, cz + 2, true);
      this.b(cx, sy + 4, cz + 2, this.e.viga());
      this.mobilia(cx, sy, cz, i, salao);
      this.entrada(cx, sy, cz + 4);
   }

   private void telhado(int cx, int sy, int cz, int rx, int rz, int altura, boolean cruzado) {
      boolean pedra = this.raca == Raca.ANAO || this.raca == Raca.MEIO_GIGANTE;
      boolean templo = this.raca == Raca.TRITAO;
      if (!pedra && !templo) {
         for (int x = -rx - 1; x <= rx + 1; x++) {
            int sobe = rx + 1 - Math.abs(x);
            if (this.raca == Raca.GOBLIN) {
               sobe = (x + rx + 1) / 2;
            } else if (this.raca == Raca.ORC) {
               sobe /= 2;
            } else if (this.raca == Raca.GNOMO || this.raca == Raca.FADA) {
               sobe = (int)Math.round(Math.sqrt(Math.max(0, (rx + 1) * (rx + 1) - x * x)) * 0.7);
            } else if (this.raca == Raca.LICANTROPO) {
               sobe += Math.max(0, rx - Math.abs(x)) / 2;
            } else if (this.raca == Raca.ELFO && x == 0) {
               sobe++;
            }

            for (int z = -rz - 1; z <= rz + 1; z++) {
               int y = sy + altura + 1 + sobe;
               this.b(
                  cx + x,
                  y,
                  cz + z,
                  x == 0 && this.raca != Raca.GOBLIN
                     ? this.e.laje() + "[type=bottom]"
                     : this.e.escada() + "[facing=" + (this.raca != Raca.GOBLIN && x >= 0 ? "west" : "east") + "]"
               );
               if (Math.abs(z) == rz && Math.abs(x) <= rx) {
                  for (int yy = sy + altura + 1; yy < y; yy++) {
                     this.b(cx + x, yy, cz + z, Math.abs(x) == 1 ? this.e.viga() : this.e.parede());
                  }
               }

               if (z > -rz && z < rz && Math.abs(x) <= rx) {
                  this.b(cx + x, y - 1, cz + z, this.e.telha());
                  if (this.raca == Raca.HUMANO) {
                     this.b(cx + x, y, cz + z, "blue_wool");
                  }
               }
            }
         }

         if (this.raca == Raca.ORC || this.raca == Raca.DRACONIANO) {
            for (int z : new int[]{-rz - 1, rz + 1}) {
               int topo = sy + altura + 1 + (this.raca == Raca.ORC ? (rx + 1) / 2 : rx + 1);
               this.b(cx, topo, cz + z, this.raca == Raca.ORC ? "bone_block" : "cut_copper");
               this.b(
                  cx,
                  topo + 1,
                  cz + z + (z < 0 ? -1 : 1),
                  this.raca == Raca.ORC
                     ? "quartz_stairs[facing=" + (z < 0 ? "north" : "south") + "]"
                     : "polished_blackstone_brick_stairs[facing=" + (z < 0 ? "north" : "south") + "]"
               );
            }
         }

         if (cruzado) {
            for (int x = -2; x <= 2; x++) {
               for (int z = rz; z <= rz + 2; z++) {
                  this.b(
                     cx + x,
                     sy + altura + 2 + 2 - Math.abs(x),
                     cz + z,
                     x == 0 ? this.e.laje() + "[type=bottom]" : this.e.escada() + "[facing=" + (x < 0 ? "east" : "west") + "]"
                  );
               }
            }
         }
      } else {
         for (int x = -rx - 1; x <= rx + 1; x++) {
            for (int z = -rz - 1; z <= rz + 1; z++) {
               int d = Math.max(Math.abs(x), Math.abs(z));
               int yx = sy + altura + 1 + (templo ? Math.max(0, Math.min(rx, rz) - d) : (d <= Math.min(rx, rz) - 1 ? 1 : 0));

               for (int yy = sy + altura + 1; yy < yx; yy++) {
                  this.b(cx + x, yy, cz + z, this.e.telha());
               }

               this.b(cx + x, yx, cz + z, d >= Math.max(rx, rz) ? this.e.laje() + "[type=bottom]" : this.e.telha());
            }
         }
      }
   }

   private void casa(int cx, int sy, int cz, int i, boolean salao) {
      this.grupo = salao ? "salao" : "casa_" + i;
      int rx = salao && this.nivel > 1 ? 4 : (this.nivel > 1 ? 3 + this.rng(i + 310).nextInt(2) : 3);
      int rz = 3;
      int altura = this.raca == Raca.MEIO_GIGANTE ? 7 : (this.nivel == 1 ? 3 : (salao ? 5 : 4 + this.rng(i + 30).nextInt(2)));
      this.reservar(cx, cz, rx + 1, rz + 1);
      this.piso(cx, sy, cz, rx, rz);

      for (int x = -1; x <= 1; x++) {
         this.b(cx + x, sy, cz + rz + 1, this.e.base());
      }

      for (int x = -rx; x <= rx; x++) {
         for (int z = -rz; z <= rz; z++) {
            for (int y = 1; y <= altura + rx + 3; y++) {
               this.b(cx + x, sy + y, cz + z, this.vazio());
            }
         }
      }

      for (int x = -rx; x <= rx; x++) {
         for (int z = -rz; z <= rz; z++) {
            if (Math.abs(x) == rx || Math.abs(z) == rz) {
               for (int y = 1; y <= altura; y++) {
                  boolean viga = Math.abs(x) == rx && Math.abs(z) == rz || y == altura || this.raca == Raca.HUMANO && (x % 3 == 0 || y == 3);
                  boolean janela = y == 2 && Math.abs(x + z) % 3 == 1;
                  this.b(cx + x, sy + y, cz + z, viga ? this.e.viga() : (janela ? this.e.janela() : (y == 1 ? this.e.base() : this.e.parede())));
               }
            }
         }
      }

      for (int x : new int[]{-rx, rx}) {
         for (int y = 1; y <= altura; y++) {
            this.b(cx + x, sy + y, cz + rz + 1, this.e.viga());
         }
      }

      for (int x : new int[]{-1, 1}) {
         for (int y = 1; y <= 3; y++) {
            this.b(cx + x, sy + y, cz + rz, this.e.viga());
         }
      }

      this.b(cx, sy + 3, cz + rz, this.e.escada() + "[facing=north,half=top]");
      this.porta(cx, sy, cz + rz);
      this.telhado(cx, sy, cz, rx, rz, altura, this.nivel > 1 && (salao || this.rng(i + 40).nextBoolean()));

      for (int x : new int[]{-2, 2}) {
         this.b(cx + x, sy + 1, cz + rz + 1, this.e.viga());
         if (this.raca != Raca.TRITAO) {
            this.b(cx + x, sy + 2, cz + rz + 1, "potted_red_tulip");
         }
      }

      this.b(cx - 2, sy + 3, cz + rz + 1, this.e.bandeira());

      for (int y = 1; y <= 3; y++) {
         this.b(cx + rx + 1, sy + y, cz + 1, this.e.viga());
      }

      this.lampada(cx + rx + 1, sy + 4, cz + 1, false);
      this.detalhesCasa(cx, sy, cz, rx, rz, altura, i);
      if (this.raca == Raca.GNOMO) {
         this.colina(cx, sy, cz, rx, rz, altura);
      }

      if (this.raca == Raca.ANAO || this.raca == Raca.ELFO_SOMBRIO) {
         this.arco(cx, sy, cz + rz + 1, rx + 1, altura + 2);
      }

      if (this.raca == Raca.LICANTROPO || this.raca == Raca.HUMANO || this.raca == Raca.GNOMO) {
         for (int y = 2; y <= altura + 3; y++) {
            this.b(cx - rx, sy + y, cz - rz, "bricks");
         }

         this.b(cx - rx, sy + altura + 4, cz - rz, "campfire[lit=true]");
      }

      this.mobilia(cx, sy, cz, i, salao);
      this.entrada(cx, sy, cz + rz + (this.nivel == 1 ? 1 : 2));
   }

   private void colina(int cx, int sy, int cz, int rx, int rz, int h) {
      for (int x = -rx - 1; x <= rx + 1; x++) {
         for (int z = -rz - 2; z <= -rz; z++) {
            int topo = Math.max(1, h - Math.abs(x) / 2 - (Math.abs(z) - rz));

            for (int y = 0; y <= topo; y++) {
               this.leve(cx + x, sy + y, cz + z, y == topo ? "grass_block" : "dirt");
            }
         }
      }

      for (int x : new int[]{-rx - 1, rx + 1}) {
         for (int z = -rz; z <= 0; z++) {
            for (int y = 0; y <= 2; y++) {
               this.leve(cx + x, sy + y, cz + z, y == 2 ? "grass_block" : "dirt");
            }

            this.leve(cx + x, sy + 3, cz + z, "poppy");
         }
      }
   }

   private void arco(int cx, int sy, int cz, int raio, int h) {
      for (int dx = -raio; dx <= raio; dx++) {
         int topo = h - Math.abs(dx) / 2;
         if (Math.abs(dx) == raio) {
            for (int y = 0; y <= topo; y++) {
               this.b(cx + dx, sy + y, cz, this.e.base());
            }
         }

         this.b(cx + dx, sy + topo, cz, this.e.escada() + "[facing=" + (dx < 0 ? "east" : "west") + ",half=top]");
      }
   }

   private void detalhesCasa(int cx, int sy, int cz, int rx, int rz, int h, int i) {
      if (this.raca == Raca.GNOMO) {
         for (int x = -rx - 1; x <= rx + 1; x++) {
            for (int z = -rz; z <= rz; z++) {
               int y = sy + h + 2 + (int)Math.round(Math.sqrt(Math.max(0, (rx + 1) * (rx + 1) - x * x)) * 0.6);
               this.b(cx + x, y, cz + z, "grass_block");
               if ((x + z) % 4 == 0) {
                  this.b(cx + x, y + 1, cz + z, "dandelion");
               }
            }
         }
      }

      if (this.raca == Raca.TRITAO) {
         for (int x : new int[]{-rx, rx}) {
            for (int zx : new int[]{-rz, rz}) {
               for (int y = 1; y <= h; y++) {
                  this.b(cx + x, sy + y, cz + zx, "quartz_pillar[axis=y]");
               }

               this.b(cx + x, sy + h + 1, cz + zx, "chiseled_quartz_block");
            }
         }

         for (int x = -rx + 1; x < rx; x++) {
            for (int y = 1; y <= 3; y++) {
               this.b(cx + x, sy + y, cz + rz, "water");
            }
         }

         for (int x = -rx; x <= rx; x++) {
            this.b(cx + x, sy + h + 1, cz + rz + 1, "quartz_slab[type=bottom]");
         }
      }

      if (this.raca == Raca.ANAO || this.raca == Raca.ELFO_SOMBRIO) {
         for (int zx = -rz + 1; zx <= rz - 1; zx += 2) {
            this.arco(cx, sy, cz + zx, rx, h + 1);
         }

         for (int x : new int[]{-rx - 1, rx + 1}) {
            for (int zx = -rz; zx <= rz; zx += 2) {
               for (int y = 0; y <= h; y++) {
                  this.b(cx + x, sy + y, cz + zx, this.e.base());
               }
            }
         }
      }

      if (this.raca == Raca.ELFO || this.raca == Raca.FADA || this.raca == Raca.GOBLIN) {
         String madeira = this.raca == Raca.FADA ? "cherry" : (this.raca == Raca.GOBLIN ? "mangrove" : "birch");

         for (int x = -rx - 1; x <= rx + 1; x++) {
            this.b(cx + x, sy, cz + rz + 1, madeira + "_planks");
            if (Math.abs(x) > 1) {
               this.b(cx + x, sy + 1, cz + rz + 1, madeira + "_fence");
            }
         }

         for (int xx : new int[]{-rx - 1, rx + 1}) {
            for (int y = 0; y < sy; y++) {
               this.b(cx + xx, y, cz + rz + 1, this.e.viga());
            }
         }
      }

      if (this.raca == Raca.HUMANO || this.raca == Raca.LICANTROPO) {
         int lado = this.rng(i + 340).nextBoolean() ? -1 : 1;

         for (int zx = -1; zx <= 1; zx++) {
            this.b(cx + lado * (rx + 1), sy + 3, cz + zx, this.e.laje() + "[type=top]");
            this.b(cx + lado * (rx + 1), sy + 1, cz + zx, zx == 0 ? "barrel[facing=up]" : "oak_fence");
         }

         this.b(cx, sy + h + 2, cz + rz, "glass_pane");
      }
   }

   private void mercado() {
      this.grupo = "mercado";

      for (int cx : new int[]{-7, 7}) {
         int cz = 22;
         this.entrada(cx, 0, cz + 3);
         this.reservar(cx, cz, 2, 2);

         for (int x = -2; x <= 2; x++) {
            for (int z = -1; z <= 1; z++) {
               this.b(cx + x, 0, cz + z, this.e.base());
               this.b(
                  cx + x,
                  4,
                  cz + z,
                  this.raca == Raca.TRITAO
                     ? "prismarine_brick_slab[type=bottom]"
                     : (x % 2 == 0 ? "white_wool" : (this.raca == Raca.HUMANO ? "blue_wool" : "orange_wool"))
               );
            }
         }

         for (int x : new int[]{-2, 2}) {
            for (int y = 1; y <= 3; y++) {
               this.b(cx + x, y, cz, "oak_fence");
            }
         }

         for (int x = -1; x <= 1; x++) {
            this.b(cx + x, 1, cz, "barrel[facing=up]");
         }
      }
   }

   private void poco() {
      this.grupo = "poco";
      int cx = 4;
      int cz = 5;

      for (int x = -1; x <= 1; x++) {
         for (int z = -1; z <= 1; z++) {
            this.b(cx + x, 0, cz + z, this.e.base());
         }
      }

      this.b(cx, 0, cz, "water");

      for (int x : new int[]{-1, 1}) {
         for (int y = 1; y <= 3; y++) {
            this.b(cx + x, y, cz, this.e.viga());
         }
      }

      for (int x = -2; x <= 2; x++) {
         for (int z = -1; z <= 1; z++) {
            this.b(cx + x, 4, cz + z, this.e.laje() + "[type=bottom]");
         }
      }

      this.lampada(cx, 3, cz, true);
   }

   private void oficina() {
      this.grupo = "oficina";
      int cx = 12;
      int cz = -13;
      this.reservar(cx, cz, 4, 4);
      this.piso(cx, 0, cz, 3, 3);

      for (int x : new int[]{-3, 3}) {
         for (int z : new int[]{-3, 3}) {
            for (int y = 1; y <= 4; y++) {
               this.b(cx + x, y, cz + z, this.e.viga());
            }
         }
      }

      this.telhado(cx, 0, cz, 3, 3, 4, false);

      for (int x = -2; x <= 2; x++) {
         for (int y = 1; y <= 3; y++) {
            this.b(cx + x, y, cz - 2, "stone_bricks");
         }
      }

      this.b(cx, 1, cz - 1, "blast_furnace[facing=south]");
      this.b(cx - 2, 1, cz, "anvil");
      this.b(cx + 2, 1, cz, "smithing_table");

      for (int y = 4; y <= 9; y++) {
         this.b(cx, y, cz - 2, "bricks");
      }

      this.b(cx, 10, cz - 2, "campfire[lit=true]");
      if (this.raca == Raca.TRITAO) {
         this.b(cx, 10, cz - 2, "sea_lantern");
      }

      this.entrada(cx, 0, cz + 5);
   }

   private void taverna() {
      this.grupo = "taverna";
      int cx = -16;
      int cz = -20;
      this.reservar(cx, cz, 5, 4);
      this.piso(cx, 0, cz, 4, 3);

      for (int x = -4; x <= 4; x++) {
         for (int z = -3; z <= 3; z++) {
            for (int y = 1; y <= 5; y++) {
               this.b(
                  cx + x,
                  y,
                  cz + z,
                  Math.abs(x) != 4 && Math.abs(z) != 3
                     ? this.vazio()
                     : (
                        y == 1
                           ? this.e.base()
                           : (y != 5 && (Math.abs(x) != 4 || Math.abs(z) != 3) ? (y == 2 ? this.e.janela() : this.e.parede()) : this.e.viga())
                     )
               );
            }
         }
      }

      this.telhado(cx, 0, cz, 4, 3, 5, true);
      this.porta(cx, 0, cz + 3);

      for (int x = -2; x <= 2; x++) {
         this.b(cx + x, 1, cz - 2, "barrel[facing=up]");
      }

      for (int x : new int[]{-2, 2}) {
         this.b(cx + x, 1, cz, "oak_fence");
         this.b(cx + x, 2, cz, "white_carpet");
         this.b(cx + x, 1, cz + 1, "spruce_stairs[facing=north]");
      }

      this.b(cx + 4, 3, cz + 4, this.e.bandeira());
      this.entrada(cx, 0, cz + 5);
   }

   private void torre(int cx, int cz, int h) {
      this.grupo = "defesas";
      this.reservar(cx, cz, 3, 3);
      this.piso(cx, 0, cz, 2, 2);

      for (int x = -2; x <= 2; x++) {
         for (int z = -2; z <= 2; z++) {
            for (int y = 1; y <= h; y++) {
               this.b(
                  cx + x,
                  y,
                  cz + z,
                  Math.abs(x) != 2 && Math.abs(z) != 2 ? this.vazio() : (y % 4 == 2 && Math.abs(x + z) == 1 ? this.e.janela() : this.e.base())
               );
            }
         }
      }

      for (int x = -3; x <= 3; x++) {
         for (int z = -3; z <= 3; z++) {
            this.b(cx + x, h, cz + z, this.e.base());
            if ((Math.abs(x) == 3 || Math.abs(z) == 3) && (x + z) % 2 == 0) {
               this.b(cx + x, h + 1, cz + z, this.e.base());
            }
         }
      }

      this.porta(cx, 0, cz + 2);

      for (int y = 1; y <= h; y++) {
         this.b(cx - 1, y, cz - 1, "ladder[facing=south]");
      }

      this.b(cx, h + 1, cz + 3, this.e.bandeira());
      this.lampada(cx, h + 1, cz, false);
      this.entrada(cx, 0, cz + 4);
   }

   private void muralha() {
      this.grupo = "defesas";
      int r = 32;
      boolean viva = this.raca == Raca.ELFO || this.raca == Raca.FADA;
      boolean pali = this.raca == Raca.ORC || this.raca == Raca.GOBLIN || this.raca == Raca.LICANTROPO;
      String material = viva ? this.e.folha() : (pali ? this.e.viga() : this.e.base());
      int h = viva ? 2 : 4;

      for (int x = -r; x <= r; x++) {
         for (int z : new int[]{-r, r}) {
            if (z != r || Math.abs(x) > 3) {
               for (int y = 0; y <= h; y++) {
                  this.b(x, y, z, y == 0 ? this.e.base() : material);
               }

               if (x % 2 == 0) {
                  this.b(x, h + 1, z, pali ? "dark_oak_fence" : material);
               }
            }
         }
      }

      for (int zx = -r; zx <= r; zx++) {
         for (int x : new int[]{-r, r}) {
            for (int y = 0; y <= h; y++) {
               this.b(x, y, zx, y == 0 ? this.e.base() : material);
            }

            if (zx % 2 == 0) {
               this.b(x, h + 1, zx, pali ? "dark_oak_fence" : material);
            }
         }
      }

      for (int x : new int[]{-7, 7}) {
         this.torre(x, r - 1, 9);
      }

      this.grupo = "defesas";
      this.arco(0, 0, r, 4, 7);
   }

   private void palacio() {
      this.grupo = "palacio";
      int cx = 0;
      int cz = -25;
      int sy = 2;
      int rx = this.nivel >= 5 ? 7 : 5;
      int rz = 5;
      this.reservar(cx, cz, rx + 2, rz + 2);
      this.piso(cx, sy, cz, rx, rz);

      for (int x = -rx; x <= rx; x++) {
         for (int z = -rz; z <= rz; z++) {
            for (int y = 1; y <= 9; y++) {
               this.b(
                  cx + x,
                  sy + y,
                  cz + z,
                  Math.abs(x) != rx && Math.abs(z) != rz
                     ? this.vazio()
                     : (
                        y >= 3 && y <= 6 && Math.abs(x) % 3 == 1
                           ? this.e.janela()
                           : (y != 1 && y != 9 ? (Math.abs(x) == rx ? this.e.viga() : this.e.parede()) : this.e.base())
                     )
               );
            }
         }
      }

      this.telhado(cx, sy, cz, rx, rz, 9, true);
      this.porta(cx, sy, cz + rz);

      for (int dx = -2; dx <= 2; dx++) {
         for (int y = 0; y < sy; y++) {
            this.b(cx + dx, y + 1, cz + rz + sy - y, this.e.escada() + "[facing=north]");
         }
      }

      this.b(cx, sy + 1, cz - 2, this.e.base());
      this.b(cx, sy + 2, cz - 2, "spruce_stairs[facing=south]");

      for (int z = -1; z <= rz - 1; z++) {
         this.b(cx, sy + 1, cz + z, "red_carpet");
      }

      for (int x : new int[]{-rx, rx}) {
         for (int y = 1; y <= 10; y++) {
            this.b(cx + x, sy + y, cz + rz + 1, this.e.viga());
         }
      }

      this.b(cx - 3, sy + 5, cz + rz + 1, this.e.bandeira());
      this.b(cx + 3, sy + 5, cz + rz + 1, this.e.bandeira());
      if (this.raca == Raca.ANAO || this.raca == Raca.ELFO_SOMBRIO) {
         this.arco(cx, sy, cz + rz + 1, rx + 1, 12);
      }

      if (this.raca == Raca.GNOMO) {
         this.colina(cx, sy, cz, rx, rz, 9);
      }

      if (this.raca == Raca.TRITAO) {
         for (int x : new int[]{-rx, -rx + 3, rx - 3, rx}) {
            for (int y = 1; y <= 10; y++) {
               this.b(cx + x, sy + y, cz + rz + 1, "quartz_pillar");
            }
         }

         for (int x = -rx; x <= rx; x++) {
            this.b(cx + x, sy + 11, cz + rz + 1, "quartz_slab[type=bottom]");
         }
      }

      if (this.raca == Raca.MEIO_GIGANTE) {
         for (int x = -2; x <= 2; x++) {
            for (int y = 1; y <= 7; y++) {
               this.b(cx + x, sy + y, cz + rz, this.vazio());
            }
         }
      }

      this.grupo = "santuario";
      this.b(cx + rx - 2, sy + 1, cz - 2, this.e.base());
      this.b(cx + rx - 2, sy + 2, cz - 2, "lectern[facing=south]");
      this.lampada(cx + rx - 2, sy + 3, cz - 3, false);
      this.entrada(cx, 0, cz + rz + sy + 1);
   }

   private void arvore() {
      if (this.raca == Raca.ELFO || this.raca == Raca.FADA) {
         this.grupo = "jardins";
         int cx = -5;
         int cz = -5;
         int h = 14;
         String tronco = this.raca == Raca.FADA ? "cherry_log" : "dark_oak_log";

         for (int x = 0; x < 2; x++) {
            for (int z = 0; z < 2; z++) {
               for (int y = 0; y < h; y++) {
                  this.leve(cx + x, y, cz + z, tronco);
               }
            }
         }

         for (int lado : new int[]{-1, 1}) {
            for (int y = 0; y <= 2; y++) {
               this.leve(cx + lado, y, cz, tronco);
               this.leve(cx, y, cz + lado, tronco);
            }
         }

         int copa = this.nivel >= 3 ? 5 : 3;

         for (int x = -copa; x <= copa; x++) {
            for (int z = -copa; z <= copa; z++) {
               for (int y = h - 3; y <= h + 1; y++) {
                  if (x * x + z * z + (y - h + 1) * (y - h + 1) <= copa * copa + 3) {
                     this.leve(cx + x, y, cz + z, this.e.folha());
                  }
               }
            }
         }

         for (int x : new int[]{-2, 2}) {
            this.leve(cx + x, h - 4, cz, this.e.viga());
            this.leve(cx + x, h - 5, cz, "lantern[hanging=true]");
         }
      }
   }

   private void cultivo() {
      this.grupo = "fazenda";
      int[] f = this.sitio(3);
      this.reservar(f[0], f[1], 3, 3);

      for (int x = -2; x <= 2; x++) {
         for (int z = -2; z <= 2; z++) {
            this.b(f[0] + x, 0, f[1] + z, this.raca == Raca.TRITAO ? "sand" : (x == 0 && z == 0 ? "water" : "farmland[moisture=7]"));
            if (this.raca == Raca.TRITAO) {
               this.b(f[0] + x, 1, f[1] + z, "water");
            } else if (x != 0 || z != 0) {
               this.b(f[0] + x, 1, f[1] + z, "wheat[age=7]");
            }
         }
      }

      if (this.raca == Raca.TRITAO) {
         this.b(f[0], 1, f[1], "kelp[age=0]");
      }

      for (int x = -3; x <= 3; x++) {
         for (int zx = -3; zx <= 3; zx++) {
            if (Math.abs(x) == 3 || Math.abs(zx) == 3) {
               this.b(f[0] + x, 1, f[1] + zx, x == 0 && zx == 3 ? "oak_fence_gate[facing=north]" : "oak_fence");
            }
         }
      }

      this.entrada(f[0], 0, f[1] + 4);
   }

   private void pedreira() {
      this.grupo = "pedreira";

      for (int x = -24; x <= -20; x++) {
         for (int z = 14; z <= 18; z++) {
            for (int y = -5; y <= 0; y++) {
               this.b(x, y, z, y == -5 ? "bedrock" : ((x + y + z) % 9 == 0 ? "iron_ore" : "stone"));
            }
         }
      }

      for (int x = -25; x <= -19; x++) {
         for (int z = 13; z <= 19; z++) {
            if (x == -25 || x == -19 || z == 13 || z == 19) {
               this.b(x, 1, z, "oak_fence");
            }
         }
      }
   }

   private List<int[]> direcoesCaminho() {
      if (this.direcoes != null) {
         return this.direcoes;
      } else {
         ArrayList<int[]> d = new ArrayList<>(List.of(new int[]{1, 0}, new int[]{-1, 0}, new int[]{0, 1}, new int[]{0, -1}));
         Collections.shuffle(d, this.rng(501));
         this.direcoes = List.copyOf(d);
         return this.direcoes;
      }
   }

   private void caminhos() {
      this.grupo = "ruas";
      int raio = Regras.raioTerritorio(this.nivel);

      for (PlantaComposta.Entrada alvo : this.entradas) {
         PlantaComposta.Entrada origem = new PlantaComposta.Entrada(0, 0, 6);
         String inicio = origem.x() + "," + origem.z();
         String fim = alvo.x() + "," + alvo.z();
         ArrayDeque<String> fila = new ArrayDeque<>();
         HashMap<String, String> antes = new HashMap<>();
         fila.add(inicio);
         antes.put(inicio, null);

         while (!fila.isEmpty() && !antes.containsKey(fim)) {
            String atual = fila.removeFirst();
            String[] v = atual.split(",");
            int x = Integer.parseInt(v[0]);
            int z = Integer.parseInt(v[1]);

            for (int[] d : this.direcoesCaminho()) {
               int xx = x + d[0];
               int zz = z + d[1];
               String proximo = xx + "," + zz;
               if (!(Math.hypot(xx, zz) > raio) && !antes.containsKey(proximo) && (!this.lotes.contains(proximo) || proximo.equals(fim))) {
                  antes.put(proximo, atual);
                  fila.addLast(proximo);
               }
            }
         }

         if (antes.containsKey(fim)) {
            List<int[]> caminho = new ArrayList<>();

            for (String s = fim; s != null; s = antes.get(s)) {
               String[] v = s.split(",");
               caminho.add(new int[]{Integer.parseInt(v[0]), Integer.parseInt(v[1])});
            }

            Collections.reverse(caminho);

            for (int i = 0; i < caminho.size(); i++) {
               int[] c = caminho.get(i);
               int y = Math.max(0, alvo.y() - (caminho.size() - 1 - i));
               String mat = this.raca == Raca.TRITAO
                  ? "prismarine_bricks"
                  : (this.raca != Raca.ELFO && this.raca != Raca.FADA && this.raca != Raca.GOBLIN ? "dirt_path" : "oak_planks");
               if (y > 0) {
                  for (int yy = 0; yy < y; yy++) {
                     this.leve(c[0], yy, c[1], this.e.base());
                  }

                  int[] proximo = caminho.get(Math.min(i + 1, caminho.size() - 1));
                  String face = proximo[0] > c[0] ? "east" : (proximo[0] < c[0] ? "west" : (proximo[1] > c[1] ? "south" : "north"));
                  mat = this.e.escada() + "[facing=" + face + "]";
               }

               this.leve(c[0], y, c[1], mat);
               if (y == 0) {
                  for (int[] dx : this.direcoesCaminho()) {
                     if (!this.lotes.contains(c[0] + dx[0] + "," + (c[1] + dx[1]))) {
                        this.leve(c[0] + dx[0], 0, c[1] + dx[1], mat);
                     }
                  }
               }
            }
         }
      }
   }

   private void planejar() {
      boolean abrigo = this.nivel == 1 && this.raca != Raca.TRITAO && this.raca != Raca.MEIO_GIGANTE;
      if (abrigo) {
         this.tenda(0, 0, 0, 0, true);
      } else {
         this.casa(0, 0, 0, 0, true);
      }

      for (int i = 0; i < PlantaAldeia.casasPara(this.nivel); i++) {
         int[] s = this.sitio(i < 3 ? i : i + 1);
         int y = this.alturaChao(i);
         this.orientarCasa(s[0], s[1]);
         if (abrigo) {
            this.tenda(s[0], y, s[1], i, false);
         } else {
            this.casa(s[0], y, s[1], i, false);
         }

         this.giro = 0;
      }

      this.cultivo();
      this.poco();
      if (this.nivel == 1 && this.raca != Raca.TRITAO) {
         this.grupo = "praca";

         for (int x = -5; x <= -3; x++) {
            for (int z = 5; z <= 7; z++) {
               this.b(x, 0, z, "stone_bricks");
            }
         }

         this.b(-4, 1, 6, "campfire[lit=true]");
      }

      if (this.nivel >= 2) {
         this.oficina();
      }

      if (this.nivel >= 3) {
         this.taverna();
         this.pedreira();
      }

      if (this.nivel >= 4) {
         this.palacio();
         this.torre(27, 6, 11);
      }

      if (this.nivel >= 4) {
         this.muralha();
      }

      this.arvore();
      if (this.nivel >= 3) {
         this.mercado();
      }

      this.caminhos();
   }

   private record Entrada(int x, int y, int z) {
   }

   private record Estilo(
      String parede, String viga, String base, String escada, String laje, String telha, String janela, String porta, String folha, String bandeira
   ) {
   }
}
