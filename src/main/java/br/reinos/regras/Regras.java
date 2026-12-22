package br.reinos.regras;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Regras {
   public static final long HORA = 3600000L;
   public static final long DIA = 86400000L;
   public static final String[] NOMES = new String[]{"", "Acampamento", "Vila", "Cidade", "Fortaleza", "Reino", "Império"};
   public static final long TETO_PRODUCAO = 172800000L;
   public static final long VALIDADE_PEDIDO = 120000L;
   public static final long ESPERA_APOS_DIVORCIO = 259200000L;
   public static final long CASADOS_PARA_HERDEIRO = 172800000L;
   public static final long INTERVALO_HERDEIROS = 604800000L;
   public static final long IDADE_ADULTA = 1209600000L;
   public static final long INATIVO_PARA_REGENCIA = 864000000L;
   public static final Map<String, String> ITEM_DA_CATEGORIA = Map.of(
      "madeira",
      "OAK_LOG",
      "pedra",
      "COBBLESTONE",
      "ferro",
      "IRON_INGOT",
      "ouro",
      "GOLD_INGOT",
      "diamante",
      "DIAMOND",
      "esmeralda",
      "EMERALD",
      "couro",
      "LEATHER",
      "comida",
      "BREAD"
   );
   private static final EnumMap<Regras.Bloqueio, String> UNUSED = new EnumMap<>(Regras.Bloqueio.class);
   public static final int[] NIVEL_PESSOAL_HABILIDADE = new int[]{4, 9, 15};

   private Regras() {
   }

   public static String nomeNivel(int nivel) {
      if (nivel <= 0) {
         return "?";
      } else {
         return nivel < NOMES.length ? NOMES[nivel] : "Império " + toRoman(nivel - 5);
      }
   }

   public static int diasParaNivel(int alvo) {
      return 0;
   }

   public static Map<String, Integer> recursosParaNivel(int alvo) {
      LinkedHashMap<String, Integer> m = new LinkedHashMap<>();
      switch (alvo) {
         case 2:
            m.put("comida", 64);
            m.put("madeira", 128);
            break;
         case 3:
            m.put("pedra", 256);
            m.put("ferro", 32);
            break;
         case 4:
            m.put("pedra", 512);
            m.put("ferro", 64);
            break;
         case 5:
            m.put("ouro", 32);
            m.put("diamante", 4);
            break;
         default:
            if (alvo > 5) {
               m.put("ouro", 64);
               m.put("diamante", 8);
               m.put("esmeralda", 16);
            }
      }

      return m;
   }

   public static long esperaNecessaria(int alvo, int maiorNivelServidor) {
      return 0L;
   }

   public static Regras.Avaliacao avaliarEvolucao(int nivelAtual, long nivelDesde, long agora, int maiorNivelServidor, Map<String, Integer> estoque) {
      int alvo = nivelAtual + 1;
      LinkedHashMap<String, Integer> falta = new LinkedHashMap<>();
      recursosParaNivel(alvo).forEach((k, v) -> {
         int tem = estoque.getOrDefault(k, 0);
         if (tem < v) {
            falta.put(k, v - tem);
         }
      });
      return !falta.isEmpty() ? new Regras.Avaliacao(Regras.Bloqueio.RECURSOS, 0L, falta) : new Regras.Avaliacao(Regras.Bloqueio.OK, 0L, falta);
   }

   public static int cidadaosPorNivel(int nivel) {
      int[] t = new int[]{0, 3, 6, 12, 20, 30};
      return nivel < t.length ? t[Math.max(0, nivel)] : 30 + (nivel - 5) * 5;
   }

   public static int raioTerritorio(int nivel) {
      int[] t = new int[]{0, 16, 24, 32, 48, 64};
      return nivel < t.length ? t[Math.max(0, nivel)] : 64 + (nivel - 5) * 16;
   }

   public static Regras.Profissao profissaoDoCidadao(int indice, int nivel) {
      List<Regras.Profissao> liberadas = Arrays.stream(Regras.Profissao.values()).filter(p -> p.nivelMinimo <= nivel).toList();
      return liberadas.get(indice % liberadas.size());
   }

   public static Map<String, Double> producao(int nivel, int cidadaos, long desde, long agora) {
      long dt = Math.max(0L, Math.min(agora - desde, 172800000L));
      double horas = dt / 3600000.0;
      LinkedHashMap<String, Double> r = new LinkedHashMap<>();

      for (int i = 0; i < cidadaos; i++) {
         Regras.Profissao p = profissaoDoCidadao(i, nivel);
         double bonus = 1.0 + 0.1 * (nivel - 1);
         p.porHora.forEach((k, v) -> r.merge(k, v * horas * bonus, Double::sum));
      }

      return r;
   }

   public static boolean habilidadeLiberada(int habilidade, int nivelReino, int nivelPessoal) {
      return habilidadeLiberada(habilidade, nivelReino) ? true : habilidade >= 1 && habilidade <= 3 && nivelPessoal >= NIVEL_PESSOAL_HABILIDADE[habilidade - 1];
   }

   public static String requisitoHabilidade(int habilidade) {
      int reino = habilidade == 1 ? 2 : (habilidade == 2 ? 3 : 5);
      return "reino " + nomeNivel(reino) + " ou nível pessoal " + NIVEL_PESSOAL_HABILIDADE[Math.max(0, Math.min(2, habilidade - 1))];
   }

   public static boolean habilidadeLiberada(int habilidade, int nivelReino) {
      return ProgressaoHabilidades.liberada(habilidade);
   }

   public static Regras.FaseVida faseVida(long nascido, long agora) {
      long idade = agora - nascido;
      if (idade >= 1209600000L) {
         return Regras.FaseVida.ADULTO;
      } else {
         return idade >= 604800000L ? Regras.FaseVida.JOVEM : Regras.FaseVida.CRIANCA;
      }
   }

   public static boolean podeTerHerdeiro(long casadosDesde, long ultimoHerdeiro, long agora) {
      return agora - casadosDesde >= 172800000L && (ultimoHerdeiro <= 0L || agora - ultimoHerdeiro >= 604800000L);
   }

   public static boolean podeCasarDeNovo(long divorciadoEm, long agora) {
      return divorciadoEm <= 0L || agora - divorciadoEm >= 259200000L;
   }

   public static String duracao(long ms) {
      long d = ms / 86400000L;
      long h = ms % 86400000L / 3600000L;
      long m = ms % 3600000L / 60000L;
      if (d > 0L) {
         return d + "d " + h + "h";
      } else {
         return h > 0L ? h + "h " + m + "min" : Math.max(1L, m) + "min";
      }
   }

   private static String toRoman(int n) {
      String[] r = new String[]{"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
      return n >= 0 && n < r.length ? r[n] : String.valueOf(n);
   }

   public static String categoria(String material) {
      String m = material.toUpperCase();
      if (m.endsWith("_LOG") || m.endsWith("_PLANKS") || m.endsWith("_WOOD") || m.endsWith("_STEM")) {
         return "madeira";
      } else if (m.equals("COBBLESTONE") || m.equals("STONE") || m.equals("DEEPSLATE") || m.equals("COBBLED_DEEPSLATE") || m.equals("STONE_BRICKS")) {
         return "pedra";
      } else if (m.equals("IRON_INGOT")) {
         return "ferro";
      } else if (m.equals("GOLD_INGOT")) {
         return "ouro";
      } else if (m.equals("DIAMOND")) {
         return "diamante";
      } else if (m.equals("EMERALD")) {
         return "esmeralda";
      } else if (m.equals("LEATHER")) {
         return "couro";
      } else {
         return !m.equals("BREAD")
               && !m.equals("WHEAT")
               && !m.equals("APPLE")
               && !m.equals("GOLDEN_APPLE")
               && !m.equals("CARROT")
               && !m.equals("GOLDEN_CARROT")
               && !m.equals("POTATO")
               && !m.equals("BAKED_POTATO")
               && !m.startsWith("COOKED_")
               && !m.equals("BEEF")
               && !m.equals("PORKCHOP")
               && !m.equals("CHICKEN")
               && !m.equals("MUTTON")
               && !m.equals("RABBIT")
               && !m.equals("SWEET_BERRIES")
               && !m.equals("GLOW_BERRIES")
               && !m.equals("BEETROOT")
               && !m.equals("MELON_SLICE")
               && !m.equals("COD")
               && !m.equals("SALMON")
               && !m.equals("TROPICAL_FISH")
               && !m.equals("PUMPKIN_PIE")
               && !m.equals("COOKIE")
               && !m.equals("CAKE")
               && !m.equals("DRIED_KELP")
               && !m.equals("HONEY_BOTTLE")
               && !m.endsWith("_STEW")
               && !m.endsWith("_SOUP")
            ? null
            : "comida";
      }
   }

   public record Avaliacao(Regras.Bloqueio bloqueio, long faltaMs, Map<String, Integer> faltaRecursos) {
   }

   public static enum Bloqueio {
      OK,
      TEMPO,
      RECURSOS;
   }

   public static enum FaseVida {
      CRIANCA,
      JOVEM,
      ADULTO;
   }

   public static enum Profissao {
      LENHADOR(1, Map.of("madeira", 6.0)),
      COLETOR(1, Map.of("comida", 4.0)),
      FAZENDEIRO(2, Map.of("comida", 8.0)),
      CACADOR(2, Map.of("comida", 4.0, "couro", 2.0)),
      MINERADOR(3, Map.of("pedra", 16.0, "ferro", 1.0)),
      FERREIRO(3, Map.of("ferro", 1.5)),
      GUARDA(2, Map.of());

      public final int nivelMinimo;
      public final Map<String, Double> porHora;

      private Profissao(int nivelMinimo, Map<String, Double> porHora) {
         this.nivelMinimo = nivelMinimo;
         this.porHora = porHora;
      }

      public String nome() {
         return switch (this) {
            case LENHADOR -> "Lenhador";
            case COLETOR -> "Coletor";
            case FAZENDEIRO -> "Fazendeiro";
            case CACADOR -> "Caçador";
            case MINERADOR -> "Minerador";
            case FERREIRO -> "Ferreiro";
            case GUARDA -> "Guarda";
         };
      }
   }
}
