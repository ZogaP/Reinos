package br.reinos.regras;

import java.util.Arrays;
import java.util.Map;

public final class Mundo {
   public static final Map<String, Double> PRECO_BASE = Map.of(
      "madeira", 1.0, "pedra", 0.5, "comida", 1.0, "couro", 3.0, "ferro", 8.0, "ouro", 20.0, "diamante", 120.0, "esmeralda", 60.0
   );
   public static final int REP_ALIANCA = 60;
   public static final int REP_GUERRA = -20;
   public static final long TREGUA = 259200000L;

   private Mundo() {
   }

   public static double decairSaturacao(double sat, long ms) {
      return sat * Math.exp(-ms / 8.64E7);
   }

   public static double multReputacao(int rep) {
      int r = Math.max(-100, Math.min(100, rep));
      return r >= 0 ? 1.0 + 0.25 * r / 100.0 : 1.0 + 0.3 * r / 100.0;
   }

   public static double precoVenda(String cat, int rep, Mundo.Personalidade p, double saturacao) {
      Double base = PRECO_BASE.get(cat);
      if (base != null && p != Mundo.Personalidade.BARBARO) {
         double pers = p == Mundo.Personalidade.MERCADOR ? 1.15 : 1.0;
         return base * pers * multReputacao(rep) / (1.0 + saturacao / 300.0);
      } else {
         return 0.0;
      }
   }

   public static double precoCompra(String cat, int rep, Mundo.Personalidade p) {
      Double base = PRECO_BASE.get(cat);
      return base != null && p != Mundo.Personalidade.BARBARO ? base * 1.6 / multReputacao(rep) : 0.0;
   }

   public static double valorVenda(String cat, int qtd, int rep, Mundo.Personalidade p, double saturacao) {
      double total = 0.0;
      double s = saturacao;

      for (int i = 0; i < qtd; i++) {
         total += precoVenda(cat, rep, p, s);
         s++;
      }

      return total;
   }

   public static int repPorComercio(double coroas, Mundo.Personalidade p) {
      int r = (int)(coroas / 40.0) * (p == Mundo.Personalidade.MERCADOR ? 2 : 1);
      return Math.min(6, r);
   }

   public static double impostoPorHora(int cidadaos, int nivel) {
      return cidadaos * 0.25 * (1.0 + 0.1 * (nivel - 1));
   }

   public static int repInicial(String racaNpc, String racaRei, Mundo.Personalidade p) {
      int r = p.tendencia;
      if (racaNpc != null && racaNpc.equals(racaRei)) {
         r += 20;
      }

      if (inimigos(racaNpc, racaRei)) {
         r -= 20;
      }

      return clamp(r);
   }

   static boolean inimigos(String a, String b) {
      return a != null && b != null
         ? par(a, b, "ELFO", "ORC")
            || par(a, b, "ELFO", "GOBLIN")
            || par(a, b, "ANAO", "GOBLIN")
            || par(a, b, "TRITAO", "DRACONIANO")
            || par(a, b, "MORTO_VIVO", "FADA")
         : false;
   }

   private static boolean par(String a, String b, String x, String y) {
      return a.equals(x) && b.equals(y) || a.equals(y) && b.equals(x);
   }

   public static int clamp(int r) {
      return Math.max(-100, Math.min(100, r));
   }

   public static int deriva(int rep, Mundo.Personalidade p, double dias, boolean ehOMaisForteDisparado) {
      double r = rep;
      double passo = 2.0 * dias;
      if (r < p.tendencia) {
         r = Math.min((double)p.tendencia, r + passo);
      } else if (r > p.tendencia) {
         r = Math.max((double)p.tendencia, r - passo);
      }

      if (ehOMaisForteDisparado) {
         r -= 3.0 * dias;
      }

      return clamp((int)Math.round(r));
   }

   public static boolean disparou(int nivel, int[] niveisJogadores) {
      if (niveisJogadores.length < 2) {
         return false;
      } else {
         int[] s = (int[])niveisJogadores.clone();
         Arrays.sort(s);
         double mediana = s.length % 2 == 1 ? s[s.length / 2] : (s[s.length / 2 - 1] + s[s.length / 2]) / 2.0;
         int max = s[s.length - 1];
         return nivel == max && nivel - mediana >= 2.0;
      }
   }

   public static boolean declaraGuerra(Mundo.Personalidade p, int rep, int nivelNpc, int nivelJogador, Mundo.Relacao atual, long tregaAte, long agora) {
      if (atual == Mundo.Relacao.GUERRA || atual == Mundo.Relacao.ALIANCA) {
         return false;
      } else if (agora < tregaAte) {
         return false;
      } else {
         return switch (p) {
            case MERCADOR, MISTICO -> rep <= -70;
            case EXPANSIONISTA -> rep <= -20 && nivelNpc >= nivelJogador;
            case BARBARO -> true;
         };
      }
   }

   public static boolean aceitaAlianca(Mundo.Personalidade p, int rep, Mundo.Relacao atual) {
      return p != Mundo.Personalidade.BARBARO && atual != Mundo.Relacao.GUERRA && rep >= 60;
   }

   public static int custoPaz(int nivelNpc, Mundo.Personalidade p) {
      return (p == Mundo.Personalidade.BARBARO ? 80 : 50) * Math.max(1, nivelNpc);
   }

   public static boolean aceitaPazGratis(Mundo.Personalidade p, int rep) {
      return p != Mundo.Personalidade.BARBARO && rep > -20;
   }

   public static int repPorPresente(int coroas) {
      return Math.min(20, coroas / 20);
   }

   public static int nivelNpc(long criadoEm, long agora, Mundo.Personalidade p) {
      double dias = (agora - criadoEm) / 8.64E7;

      double porNivel = switch (p) {
         case EXPANSIONISTA -> 3.0;
         case BARBARO -> 6.0;
         default -> 4.5;
      };
      return Math.min(6, 1 + (int)(dias / porNivel));
   }

   public static double raidsPorDia(Mundo.Personalidade p) {
      return switch (p) {
         case EXPANSIONISTA -> 0.5;
         case BARBARO -> 1.0;
         default -> 0.15;
      };
   }

   public static int tamanhoRaid(int nivelNpc) {
      return 2 + nivelNpc;
   }

   public static enum Personalidade {
      MERCADOR("Mercador", 10),
      EXPANSIONISTA("Expansionista", -10),
      BARBARO("Bárbaro", -60),
      MISTICO("Místico", 0);

      public final String nome;
      public final int tendencia;

      private Personalidade(String n2, int t) {
         this.nome = n2;
         this.tendencia = t;
      }
   }

   public static enum Relacao {
      GUERRA,
      NEUTRO,
      TREGUA,
      ALIANCA;
   }
}
