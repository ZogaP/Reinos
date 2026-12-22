package br.reinos.regras;

public final class EconomiaVila {
   public static final int COTA_PADRAO = 50;

   private EconomiaVila() {
   }

   public static int limitarCota(int cota) {
      return Math.max(0, Math.min(100, cota));
   }

   public static EconomiaVila.Divisao dividir(double produzido, int cotaVila) {
      if (produzido <= 0.0) {
         return new EconomiaVila.Divisao(0.0, 0.0);
      } else {
         double frac = limitarCota(cotaVila) / 100.0;
         double vila = produzido * frac;
         return new EconomiaVila.Divisao(vila, produzido - vila);
      }
   }

   public static int ajusteFelicidadePorCota(int cotaVila) {
      int c = limitarCota(cotaVila);
      return c <= 50 ? (int)Math.round((50 - c) * 0.5) : -((int)Math.round((c - 50) * 0.9));
   }

   public static int alvoFelicidade(
      double comidaPorCidadao, double taxa, int cotaVila, boolean festa, boolean derrotaRecente, boolean vitoriaRecente, boolean emGuerra
   ) {
      double a = 70.0;
      if (comidaPorCidadao < 1.0) {
         a -= 35.0;
      } else if (comidaPorCidadao < 3.0) {
         a -= 10.0;
      }

      a -= (taxa - 1.0) * 40.0;
      a += ajusteFelicidadePorCota(cotaVila);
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

      return Intriga.clamp((int)Math.round(a));
   }

   public static double multiplicadorProdutividade(int lealdade) {
      if (lealdade >= 80) {
         return 1.15;
      } else if (lealdade >= 55) {
         return 1.0;
      } else {
         return lealdade >= 30 ? 0.75 : 0.45;
      }
   }

   public static double impostoEfetivoPorHora(int cidadaos, int nivel, double taxa, int lealdade) {
      double base = Mundo.impostoPorHora(cidadaos, nivel);
      double t = Math.max(0.0, taxa);
      double humor = lealdade >= 40 ? 1.0 : (lealdade >= 20 ? 0.7 : 0.35);
      return base * t * humor;
   }

   public static String rotuloCota(int cotaVila) {
      int c = limitarCota(cotaVila);
      if (c <= 20) {
         return "muito generosa (+felicidade)";
      } else if (c <= 40) {
         return "generosa (+felicidade)";
      } else if (c <= 55) {
         return "justa (equilibrada)";
      } else {
         return c <= 75 ? "pesada (-felicidade)" : "abusiva (felicidade despenca)";
      }
   }

   public record Divisao(double paraVila, double paraCidadao) {
   }
}
