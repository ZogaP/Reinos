package br.reinos.servico;

import br.reinos.modelo.Raca;
import br.reinos.regras.Regras;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public final class PlantaRacial {
   private final Raca raca;
   private final PlantaRacial.Cultura c;
   private final long seed;
   private final int nivel;
   private final Map<String, PlantaAldeia.Bloco> blocos = new LinkedHashMap<>();
   private String grupo;

   public static PlantaRacial.Cultura cultura(Raca r) {
      return switch (r) {
         case HUMANO -> new PlantaRacial.Cultura(
            "Vilas de enxaimel", PlantaRacial.Forma.ENXAIMEL, "white_terracotta", "oak_log", "oak_planks", "dark_oak_planks", "blue_wool", "lantern"
         );
         case ANAO -> new PlantaRacial.Cultura(
            "Bastiões das forjas",
            PlantaRacial.Forma.BASTIAO,
            "stone_bricks",
            "polished_andesite",
            "polished_deepslate",
            "deepslate_tiles",
            "copper_block",
            "lantern"
         );
         case GNOMO -> new PlantaRacial.Cultura(
            "Casas de colina e cobre",
            PlantaRacial.Forma.COGUMELO,
            "bricks",
            "oak_log",
            "birch_planks",
            "oxidized_cut_copper",
            "flowering_azalea_leaves[persistent=true]",
            "lantern"
         );
         case ELFO -> new PlantaRacial.Cultura(
            "Pavilhões do bosque",
            PlantaRacial.Forma.BOSQUE,
            "birch_planks",
            "stripped_birch_log",
            "moss_block",
            "moss_block",
            "oak_leaves[persistent=true]",
            "lantern"
         );
         case ELFO_SOMBRIO -> new PlantaRacial.Cultura(
            "Agulhas de obsidiana",
            PlantaRacial.Forma.AGULHA,
            "deepslate_bricks",
            "polished_blackstone",
            "polished_deepslate",
            "obsidian",
            "amethyst_block",
            "soul_lantern"
         );
         case GOBLIN -> new PlantaRacial.Cultura(
            "Vilas de oficinas", PlantaRacial.Forma.SUCATA, "mud_bricks", "mangrove_log", "mangrove_planks", "cut_copper", "red_wool", "lantern"
         );
         case ORC -> new PlantaRacial.Cultura(
            "Fortins de clã", PlantaRacial.Forma.FORTIM, "dark_oak_planks", "stripped_dark_oak_log", "coarse_dirt", "blackstone", "red_terracotta", "lantern"
         );
         case MEIO_GIGANTE -> new PlantaRacial.Cultura(
            "Grandes salões de pedra",
            PlantaRacial.Forma.SALAO,
            "tuff_bricks",
            "stripped_spruce_log",
            "stone_bricks",
            "spruce_planks",
            "polished_tuff",
            "lantern"
         );
         case DRACONIANO -> new PlantaRacial.Cultura(
            "Templos em patamares",
            PlantaRacial.Forma.PIRAMIDE,
            "red_sandstone",
            "cut_red_sandstone",
            "smooth_red_sandstone",
            "nether_bricks",
            "gold_block",
            "lantern"
         );
         case MORTO_VIVO -> new PlantaRacial.Cultura(
            "Necrópoles abobadadas",
            PlantaRacial.Forma.CRIPTA,
            "polished_blackstone_bricks",
            "basalt",
            "deepslate_tiles",
            "polished_blackstone",
            "chiseled_deepslate",
            "soul_lantern"
         );
         case TRITAO -> new PlantaRacial.Cultura(
            "Cúpulas atlantes submersas",
            PlantaRacial.Forma.ATLANTE,
            "prismarine_bricks",
            "dark_prismarine",
            "prismarine",
            "prismarine_bricks",
            "sea_lantern",
            "sea_lantern"
         );
         case LICANTROPO -> new PlantaRacial.Cultura(
            "Cabanas dos caçadores",
            PlantaRacial.Forma.CABANA,
            "spruce_planks",
            "spruce_log",
            "dark_oak_planks",
            "dark_oak_planks",
            "mossy_cobblestone",
            "lantern"
         );
         case FADA -> new PlantaRacial.Cultura(
            "Moradas de pétalas",
            PlantaRacial.Forma.FLOR,
            "mushroom_stem",
            "birch_log",
            "moss_block",
            "pink_wool",
            "flowering_azalea_leaves[persistent=true]",
            "shroomlight"
         );
         case MUMIA -> new PlantaRacial.Cultura(
            "Templos das dunas",
            PlantaRacial.Forma.PIRAMIDE,
            "sandstone",
            "chiseled_sandstone",
            "smooth_sandstone",
            "cut_sandstone",
            "blue_terracotta",
            "lantern"
         );
         case VAMPIRO -> new PlantaRacial.Cultura(
            "Cidadelas sombrias",
            PlantaRacial.Forma.CRIPTA,
            "deepslate_bricks",
            "dark_oak_log",
            "dark_oak_planks",
            "deepslate_tiles",
            "red_wool",
            "soul_lantern"
         );
         case SACI -> new PlantaRacial.Cultura(
            "Claras da mata", PlantaRacial.Forma.CABANA, "jungle_planks", "jungle_log", "mud_bricks", "red_terracotta", "red_wool", "lantern"
         );
         case ANANSI -> new PlantaRacial.Cultura(
            "Tocas tecidas", PlantaRacial.Forma.AGULHA, "deepslate_bricks", "dark_oak_log", "cobblestone", "black_wool", "cobweb", "soul_lantern"
         );
         case KITSUNE -> new PlantaRacial.Cultura(
            "Santuários das raposas",
            PlantaRacial.Forma.BOSQUE,
            "cherry_planks",
            "stripped_crimson_stem",
            "birch_planks",
            "red_terracotta",
            "white_wool",
            "lantern"
         );
         case VALHALLA -> new PlantaRacial.Cultura(
            "Salões de hidromel", PlantaRacial.Forma.SALAO, "spruce_planks", "stripped_spruce_log", "stone_bricks", "deepslate_tiles", "gold_block", "lantern"
         );
         case ARBOREO -> new PlantaRacial.Cultura(
            "Bosques ancestrais",
            PlantaRacial.Forma.FLOR,
            "oak_log",
            "moss_block",
            "moss_block",
            "oak_leaves[persistent=true]",
            "flowering_azalea_leaves[persistent=true]",
            "shroomlight"
         );
      };
   }

   public static PlantaRacial.Cultura cultura(Raca r, AmbienteBase ambiente) {
      PlantaRacial.Cultura c = cultura(r);
      if ((r == Raca.ELFO || r == Raca.FADA) && ambiente == AmbienteBase.CEREJEIRA) {
         return new PlantaRacial.Cultura(
            c.nome() + " das cerejeiras",
            c.forma(),
            "cherry_planks",
            "stripped_cherry_log",
            "cherry_planks",
            "cherry_leaves[persistent=true]",
            "pink_wool",
            c.luz()
         );
      } else if (r == Raca.ELFO && ambiente == AmbienteBase.TAIGA) {
         return new PlantaRacial.Cultura(
            c.nome() + " da taiga", c.forma(), "spruce_planks", "spruce_log", "spruce_planks", "spruce_leaves[persistent=true]", "mossy_cobblestone", c.luz()
         );
      } else if (r == Raca.ANAO && ambiente == AmbienteBase.CAVERNA_EXUBERANTE) {
         return new PlantaRacial.Cultura(
            c.nome() + " das cavernas verdes", c.forma(), "tuff_bricks", "polished_tuff", "polished_andesite", "moss_block", "glowstone", c.luz()
         );
      } else {
         return r == Raca.ANAO && ambiente == AmbienteBase.PROFUNDEZAS
            ? new PlantaRacial.Cultura(
               c.nome() + " das profundezas", c.forma(), "deepslate_bricks", "basalt", "deepslate_tiles", "polished_blackstone", "cut_copper", c.luz()
            )
            : c;
      }
   }

   private PlantaRacial(Raca raca, int nivel, VariacaoBase opcao, long seed, AmbienteBase ambiente) {
      this.raca = raca == null ? Raca.HUMANO : raca;
      this.c = cultura(this.raca, ambiente);
      this.nivel = Math.max(1, nivel);
      this.seed = misturar(seed ^ 7146057691288625177L * (opcao.ordinal() + 1));
   }

   private static long misturar(long n) {
      n = (n ^ n >>> 30) * -4658895280553007687L;
      n = (n ^ n >>> 27) * -7723592293110705685L;
      return n ^ n >>> 31;
   }

   private Random acaso(int canal) {
      return new Random(misturar(this.seed + -7046029254386353131L * canal));
   }

   private int[][] sitios() {
      List<int[]> sitios = new ArrayList<>(List.of(new int[]{0, -11}, new int[]{-11, 0}, new int[]{11, 0}, new int[]{0, 11}));
      Collections.shuffle(sitios, this.acaso(0));
      return sitios.toArray(int[][]::new);
   }

   private int[] casa(int i) {
      if (i < 3) {
         int[] s = (int[])this.sitios()[i].clone();
         int desvio = this.acaso(i + 1).nextInt(3) - 1;
         if (s[0] == 0) {
            s[0] += desvio;
         } else {
            s[1] += desvio;
         }

         return s;
      } else {
         return (int[])new int[][]{{-12, 12}, {14, 15}, {-22, -13}, {22, -13}, {0, 25}}[i - 3].clone();
      }
   }

   public static List<PlantaAldeia.Bloco> desenhar(Raca r, int n, VariacaoBase v, long seed) {
      return desenhar(r, n, v, seed, AmbienteBase.PADRAO);
   }

   public static List<PlantaAldeia.Bloco> desenhar(Raca r, int n, VariacaoBase v, long seed, AmbienteBase ambiente) {
      PlantaRacial a = new PlantaRacial(r, n, v, seed, ambiente);
      a.planejar();
      int raio = Regras.raioTerritorio(n);
      return a.blocos.values().stream().filter(b -> Math.hypot(b.x(), b.z()) <= raio).toList();
   }

   private void b(int x, int y, int z, String estado) {
      PlantaAldeia.Bloco b = new PlantaAldeia.Bloco(x, y, z, estado, this.grupo);
      this.blocos.put(b.pos(), b);
   }

   private void limpar(int cx, int cz, int raio, int altura) {
      for (int x = cx - raio; x <= cx + raio; x++) {
         for (int z = cz - raio; z <= cz + raio; z++) {
            this.b(x, 0, z, this.c.piso());

            for (int y = 1; y <= altura; y++) {
               this.b(x, y, z, this.raca == Raca.TRITAO ? "water" : "air");
            }
         }
      }
   }

   private boolean circular() {
      return switch (this.c.forma()) {
         case COGUMELO, BOSQUE, ATLANTE, FLOR -> true;
         default -> false;
      };
   }

   private boolean dentro(int x, int z, int rx, int rz) {
      return !this.circular() || (double)(x * x) / (rx * rx) + (double)(z * z) / (rz * rz) <= 1.05;
   }

   private void casa(int cx, int cz, int i, boolean salao) {
      this.grupo = salao ? "salao" : "casa_" + i;
      Random rng = this.acaso(100 + i + (salao ? 30 : 0));
      int rx = !salao && !this.circular() ? 2 + rng.nextInt(2) : 3;
      int rz = salao ? 3 + rng.nextInt(2) : (this.circular() ? 3 : 2 + rng.nextInt(2));
      if (!salao && (this.c.forma() == PlantaRacial.Forma.SALAO || this.c.forma() == PlantaRacial.Forma.CRIPTA)) {
         rx = 2;
      }
      int altura = switch (this.c.forma()) {
         case BASTIAO, COGUMELO, CRIPTA, FLOR -> 3;
         default -> 4;
         case AGULHA -> 6;
         case SALAO -> 7;
      } + rng.nextInt(2) + (salao ? 1 : 0);
      this.limpar(cx, cz, Math.max(rx, rz) + 1, altura + 7);

      for (int x = -rx; x <= rx; x++) {
         for (int z = -rz; z <= rz; z++) {
            if (!this.dentro(x, z, rx, rz)) {
               this.b(cx + x, 0, cz + z, this.c.piso());
            } else {
               boolean borda = !this.dentro(x - 1, z, rx, rz)
                  || !this.dentro(x + 1, z, rx, rz)
                  || !this.dentro(x, z - 1, rx, rz)
                  || !this.dentro(x, z + 1, rx, rz)
                  || Math.abs(x) == rx
                  || Math.abs(z) == rz;
               if (!borda) {
                  for (int y = 1; y <= altura; y++) {
                     this.b(cx + x, y, cz + z, "air");
                  }
               }

               for (int y = 1; y <= altura; y++) {
                  if (borda) {
                     boolean janela = y == 2 && Math.abs(x + z) % 3 == 1;
                     String estado = janela
                        ? (this.raca == Raca.ELFO_SOMBRIO ? "purple_stained_glass" : "glass")
                        : (y != altura && (Math.abs(x) != rx || Math.abs(z) != rz) ? this.c.parede() : this.c.suporte());
                     this.b(cx + x, y, cz + z, estado);
                  }
               }
            }
         }
      }

      this.cobertura(cx, cz, rx, rz, altura, rng);
      int entrada = this.raca == Raca.MEIO_GIGANTE ? 1 : 0;

      for (int x = -entrada; x <= entrada; x++) {
         for (int yx = 1; yx <= (entrada > 0 ? 4 : 2); yx++) {
            this.b(cx + x, yx, cz + rz, "air");
         }
      }

      if (entrada == 0) {
         String porta = PaletaAldeia.porRaca(this.raca).porta();
         this.b(cx, 1, cz + rz, porta + "[facing=south,half=lower]");
         this.b(cx, 2, cz + rz, porta + "[facing=south,half=upper]");
      }

      this.b(cx, altura, cz, this.c.suporte());
      String luz = this.c.luz();
      this.b(cx, altura - 1, cz, luz.endsWith("lantern") && !luz.equals("sea_lantern") ? luz + "[hanging=true]" : luz);
      if (!salao) {
         String cor = new String[]{"blue", "cyan", "green", "brown", "purple", "red", "orange", "yellow"}[rng.nextInt(8)];
         this.b(cx + 1, 1, cz - 1, cor + "_bed[facing=north,part=head]");
         this.b(cx + 1, 1, cz, cor + "_bed[facing=north,part=foot]");
         this.b(cx - 1, 1, cz - 1, "barrel[facing=up]");
         this.b(
            cx - 1,
            1,
            cz + 1,
            new String[]{
               "crafting_table",
               "smoker[facing=west]",
               "fletching_table",
               "loom[facing=west]",
               "stonecutter[facing=west]",
               "cartography_table",
               "lectern[facing=west]",
               "barrel"
            }[i % 8]
         );
      } else {
         this.b(cx, 1, cz - 2, this.c.detalhe());
         this.b(cx, 2, cz - 2, this.c.suporte());
         this.b(cx - 2, 1, cz - 1, "lectern[facing=east]");
      }

      for (int lado : new int[]{-1, 1}) {
         int h = 2 + rng.nextInt(2);

         for (int yx = 1; yx < h; yx++) {
            this.b(cx + lado * (rx + 1), yx, cz, this.c.suporte());
         }

         this.b(cx + lado * (rx + 1), h, cz, this.c.detalhe());
      }
   }

   private void cobertura(int cx, int cz, int rx, int rz, int h, Random rng) {
      int direcao = rng.nextInt(2);

      for (int x = -rx - 1; x <= rx + 1; x++) {
         for (int z = -rz - 1; z <= rz + 1; z++) {
            double distancia = Math.sqrt(x * x + z * z);
            int d = Math.max(Math.abs(x), Math.abs(z));
            int y = h + 1;
            String estado = this.c.cobertura();
            switch (this.c.forma()) {
               case ENXAIMEL:
               case SALAO:
               case CABANA:
                  y += Math.max(0, (direcao == 0 ? rx : rz) + 1 - (direcao == 0 ? Math.abs(x) : Math.abs(z)));
                  break;
               case BASTIAO:
                  y += d < 2 ? 1 : 0;
                  estado = d == Math.max(rx, rz) + 1 ? this.c.suporte() : estado;
                  break;
               case COGUMELO:
               case BOSQUE:
               case ATLANTE:
               case FLOR:
                  int raio = Math.max(rx, rz) + 1;
                  if (distancia > raio) {
                     continue;
                  }

                  y += (int)Math.round(
                     Math.sqrt(Math.max(0.0, raio * raio - distancia * distancia)) * (this.c.forma() == PlantaRacial.Forma.BOSQUE ? 1.4 : 0.7)
                  );
                  if (this.c.forma() == PlantaRacial.Forma.ATLANTE && d < rx) {
                     estado = "light_blue_stained_glass";
                  }

                  if (this.c.forma() == PlantaRacial.Forma.FLOR && (x + z) % 2 == 0) {
                     estado = "white_wool";
                  }
                  break;
               case AGULHA:
                  y += 2 * Math.max(0, Math.min(rx, rz) + 1 - d);
                  break;
               case SUCATA:
                  y += (x + rx + 1) / 2;
                  estado = (x + z) % 3 == 0 ? this.c.detalhe() : estado;
                  break;
               case FORTIM:
                  y += d % 2 == 0 && d >= rx ? 1 : 0;
                  break;
               case PIRAMIDE:
                  y += Math.max(0, Math.min(rx, rz) + 1 - d);
                  break;
               case CRIPTA:
                  y += Math.max(0, rx + 1 - Math.abs(x)) / 2;
            }

            for (int yy = h + 1; yy < y; yy++) {
               this.b(cx + x, yy, cz + z, this.c.parede());
            }

            this.b(cx + x, y, cz + z, estado);
         }
      }
   }

   private void caminho(int x, int z) {
      this.grupo = "ruas";
      int n = Math.max(Math.abs(x), Math.abs(z));

      for (int i = 0; i <= n; i++) {
         int xx = x * i / Math.max(1, n);
         int zz = z * i / Math.max(1, n);
         String pos = xx + ",0," + zz;
         if (!this.blocos.containsKey(pos)) {
            this.b(xx, 0, zz, this.raca == Raca.TRITAO ? "prismarine" : this.c.piso());
         }
      }
   }

   private void taverna() {
      this.grupo = "taverna";
      int cx = 0;
      int cz = -23;
      this.limpar(cx, cz, 4, 8);

      for (int x = -3; x <= 3; x++) {
         for (int z = -2; z <= 2; z++) {
            for (int y = 1; y <= 4; y++) {
               if (Math.abs(x) == 3 || Math.abs(z) == 2) {
                  this.b(cx + x, y, cz + z, y == 2 && Math.abs(x) == 3 ? "glass" : this.c.parede());
               }
            }
         }
      }

      this.cobertura(cx, cz, 3, 2, 4, this.acaso(600));
      this.b(cx, 1, cz + 2, "air");
      this.b(cx, 2, cz + 2, "air");
      this.b(cx - 2, 1, cz - 1, "barrel[facing=up]");
      this.b(cx - 1, 1, cz - 1, "smoker[facing=south]");
      this.b(cx + 2, 1, cz - 1, "barrel[facing=up]");

      for (int x : new int[]{-1, 1}) {
         this.b(cx + x, 1, cz, "oak_fence");
         this.b(cx + x, 2, cz, "white_carpet");
         this.b(cx + x, 1, cz + 1, "spruce_stairs[facing=north]");
      }

      this.b(cx + 3, 1, cz + 3, "lectern[facing=south]");
      this.b(cx - 3, 1, cz + 3, this.c.suporte());
      this.b(cx - 3, 2, cz + 3, this.c.luz());
      this.caminho(cx, cz + 3);
   }

   private void vigia() {
      this.grupo = "vigia";
      int cx = 27;
      int cz = 8;
      int h = 9 + this.acaso(700).nextInt(3);
      this.limpar(cx, cz, 3, h + 3);

      for (int x = -2; x <= 2; x++) {
         for (int z = -2; z <= 2; z++) {
            for (int y = 1; y <= h; y++) {
               if (Math.abs(x) == 2 || Math.abs(z) == 2) {
                  this.b(cx + x, y, cz + z, y % 3 == 0 && Math.abs(x + z) == 1 ? "glass" : this.c.suporte());
               }
            }

            this.b(cx + x, h, cz + z, this.c.piso());
         }
      }

      for (int x = -3; x <= 3; x++) {
         for (int z = -3; z <= 3; z++) {
            if ((Math.abs(x) == 3 || Math.abs(z) == 3) && (x + z) % 2 == 0) {
               this.b(cx + x, h + 1, cz + z, this.c.parede());
            }
         }
      }

      this.b(cx, 1, cz + 2, "air");
      this.b(cx, 2, cz + 2, "air");

      for (int yx = 1; yx <= h; yx++) {
         this.b(cx - 1, yx, cz - 1, "ladder[facing=south]");
      }

      this.b(cx - 1, h, cz - 1, "ladder[facing=south]");
      this.b(cx, h + 1, cz, this.c.luz());
      this.caminho(cx, cz + 3);
   }

   private void santuario() {
      this.grupo = "santuario";
      int cx = -30;
      int cz = -27;
      this.limpar(cx, cz, 5, 12);

      for (int x = -4; x <= 4; x++) {
         for (int z = -4; z <= 4; z++) {
            if (Math.abs(x) + Math.abs(z) <= 5) {
               this.b(cx + x, 1, cz + z, this.c.piso());
            }

            if (Math.abs(x) == 3 && Math.abs(z) == 3) {
               for (int y = 2; y <= 6; y++) {
                  this.b(cx + x, y, cz + z, this.c.suporte());
               }
            }
         }
      }

      for (int x = -4; x <= 4; x++) {
         for (int z = -4; z <= 4; z++) {
            if (Math.abs(x) == 4 || Math.abs(z) == 4) {
               this.b(cx + x, 7, cz + z, this.c.cobertura());
            }
         }
      }

      this.b(cx, 2, cz, this.c.suporte());
      this.b(cx, 3, cz, this.c.detalhe());
      this.b(cx, 4, cz, this.c.luz());
      this.b(cx, 2, cz + 2, "lectern[facing=south]");
      this.caminho(cx, cz + 5);
   }

   private void planejar() {
      this.casa(0, 0, 0, true);

      for (int i = 0; i < PlantaAldeia.casasPara(this.nivel); i++) {
         int[] s = this.casa(i);
         this.casa(s[0], s[1], i, false);
         this.caminho(s[0], s[1] + 4);
      }

      this.grupo = "fazenda";
      int[] f = this.sitios()[3];
      this.limpar(f[0], f[1], 3, 4);

      for (int x = -2; x <= 2; x++) {
         for (int z = -2; z <= 2; z++) {
            if (this.raca == Raca.TRITAO) {
               this.b(f[0] + x, 0, f[1] + z, "sand");
               this.b(f[0] + x, 1, f[1] + z, "water");
               this.b(f[0] + x, 2, f[1] + z, "water");
               this.b(f[0] + x, 3, f[1] + z, "water");
            } else {
               this.b(f[0] + x, 0, f[1] + z, x == 0 && z == 0 ? "water" : "farmland[moisture=7]");
               if (x != 0 || z != 0) {
                  this.b(f[0] + x, 1, f[1] + z, "wheat[age=7]");
               }
            }
         }
      }

      if (this.raca == Raca.TRITAO) {
         this.b(f[0], 1, f[1], "kelp[age=0]");
      }

      if (this.nivel >= 2) {
         this.grupo = "oficina";
         this.limpar(12, -12, 3, 6);

         for (int x : new int[]{9, 15}) {
            for (int zx : new int[]{-15, -9}) {
               for (int y = 1; y <= 4; y++) {
                  this.b(x, y, zx, this.c.suporte());
               }
            }
         }

         this.cobertura(12, -12, 2, 2, 4, this.acaso(400));
         this.b(11, 1, -12, "anvil");
         this.b(13, 1, -12, "blast_furnace[facing=south]");
         this.b(12, 1, -13, "smithing_table");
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

      if (this.nivel >= 3) {
         this.taverna();
      }

      if (this.nivel >= 4) {
         this.vigia();
      }

      if (this.nivel >= 5) {
         this.santuario();
      }

      if (this.nivel >= 4) {
         this.grupo = "marco";
         int h = 5 + this.acaso(500).nextInt(5);

         for (int y = 0; y <= h; y++) {
            this.b(-12, y, -24, y == h ? this.c.detalhe() : this.c.suporte());
         }

         for (int lado : new int[]{-1, 1}) {
            this.b(-12 + lado, h - 1, -24, this.c.detalhe());
         }
      }
   }

   public record Cultura(String nome, PlantaRacial.Forma forma, String parede, String suporte, String piso, String cobertura, String detalhe, String luz) {
   }

   public static enum Forma {
      ENXAIMEL,
      BASTIAO,
      COGUMELO,
      BOSQUE,
      AGULHA,
      SUCATA,
      FORTIM,
      SALAO,
      PIRAMIDE,
      CRIPTA,
      ATLANTE,
      CABANA,
      FLOR;
   }
}
