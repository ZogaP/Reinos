package br.reinos.regras;

public final class Intriga {
   public static final long DISFARCE = 172800000L;
   public static final long VIAGEM = 86400000L;
   public static final long ENTRE_ACOES = 172800000L;
   public static final long PROTECAO = 259200000L;
   public static final int MAX_ACOES = 3;
   public static final double PISTAS_POR_DIA = 0.6;
   public static final int CUSTO_LEGITIMAR = 300;
   public static final int REP_CASO_DIA = 3;

   private Intriga() {
   }

   public static int alvoLealdade(double comidaPorCidadao, double taxa, boolean festa, boolean derrotaRecente, boolean vitoriaRecente, boolean emGuerra) {
      double a = 70.0;
      if (comidaPorCidadao < 1.0) {
         a -= 35.0;
      } else if (comidaPorCidadao < 3.0) {
         a -= 10.0;
      }

      a -= (taxa - 1.0) * 40.0;
      if (festa) {
         a += 15.0;
      }

      if (derrotaRecente) {
         a -= 15.0;
      }

      if (vitoriaRecente) {
         a += 10.0;
      }

      if (emGuerra) {
         a -= 5.0;
      }

      return clamp((int)Math.round(a));
   }

   public static int moverLealdade(int atual, int alvo, double dias) {
      double passo = 10.0 * dias;
      return atual < alvo ? (int)Math.round(Math.min((double)alvo, atual + passo)) : (int)Math.round(Math.max((double)alvo, atual - passo));
   }

   public static double consumoComidaPorDia(int cidadaos) {
      return cidadaos * 1.0;
   }

   public static String humor(int lealdade) {
      if (lealdade >= 80) {
         return "devoto";
      } else if (lealdade >= 60) {
         return "satisfeito";
      } else if (lealdade >= 40) {
         return "inquieto";
      } else {
         return lealdade >= 20 ? "revoltado" : "à beira da rebelião";
      }
   }

   public static boolean podeEspionar(int nivelOrigem, int nivelAlvo) {
      return nivelAlvo > 2 || nivelOrigem - nivelAlvo < 2;
   }

   public static Intriga.Acao sortearAcao(double r) {
      if (r < 0.35) {
         return Intriga.Acao.ROUBAR;
      } else if (r < 0.6) {
         return Intriga.Acao.SABOTAR;
      } else {
         return r < 0.85 ? Intriga.Acao.VAZAR : Intriga.Acao.INCITAR;
      }
   }

   public static int quantoRouba(int estoque, int nivelAlvo) {
      return Math.min(estoque / 10, 64 * Math.max(1, nivelAlvo));
   }

   public static double espioesPorDia(Mundo.Personalidade p, int rep, boolean guerra) {
      if (p == Mundo.Personalidade.BARBARO) {
         return 0.0;
      } else if (guerra) {
         return p == Mundo.Personalidade.EXPANSIONISTA ? 0.6 : 0.3;
      } else {
         return rep <= -20 ? 0.25 : 0.0;
      }
   }

   public static int custoEspiao(boolean ladinoOuAssassino) {
      return ladinoOuAssassino ? 50 : 100;
   }

   public static double chanceInvestigacao(boolean ladinoOuAssassino, boolean clerigoOuPaladino, int pistasRecentes, boolean capitao) {
      double c = 0.25;
      if (ladinoOuAssassino) {
         c += 0.25;
      }

      if (clerigoOuPaladino) {
         c += 0.15;
      }

      c += 0.1 * Math.min(4, pistasRecentes);
      if (capitao) {
         c += 0.2;
      }

      return Math.min(0.9, c);
   }

   public static int custoInvestigacao(int nivel) {
      return 20 * Math.max(1, nivel);
   }

   public static double capitaoPorDia(int nivel) {
      return nivel >= 3 ? 0.15 : 0.0;
   }

   public static double traicaoPorDia(int lealdade) {
      return lealdade >= 30 ? 0.0 : (30 - lealdade) / 100.0;
   }

   public static double descobertaCasoPorDia(int espioesInimigos) {
      return Math.min(0.6, 0.08 + 0.07 * espioesInimigos);
   }

   public static double bastardoPorDia(long duracao) {
      return duracao >= 259200000L ? 0.05 : 0.0;
   }

   public static int clamp(int v) {
      return Math.max(0, Math.min(100, v));
   }

   public static double chanceNoPeriodo(double porDia, double dias) {
      return !(porDia <= 0.0) && !(dias <= 0.0) ? 1.0 - Math.exp(-porDia * dias) : 0.0;
   }

   public static enum Acao {
      ROUBAR,
      SABOTAR,
      VAZAR,
      INCITAR;
   }
}
