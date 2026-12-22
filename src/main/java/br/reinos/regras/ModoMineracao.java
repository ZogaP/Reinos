package br.reinos.regras;

import java.util.Locale;

public final class ModoMineracao {
   private ModoMineracao() {
   }

   public static ModoMineracao.Acao acao(String var0) {
      String var1 = var0.toLowerCase(Locale.ROOT);

      return switch (var1) {
         case "on", "ativar", "ligar" -> ModoMineracao.Acao.LIGAR;
         case "off", "desativar", "desligar" -> ModoMineracao.Acao.DESLIGAR;
         case "toggle", "alternar" -> ModoMineracao.Acao.ALTERNAR;
         case "status" -> ModoMineracao.Acao.STATUS;
         default -> ModoMineracao.Acao.INVALIDA;
      };
   }

   public static boolean preferencia(Byte var0, boolean var1) {
      return var0 == null ? var1 : var0 == 1;
   }

   public static boolean efetivo(boolean var0, boolean var1) {
      return var0 && var1;
   }

   public static boolean proximo(ModoMineracao.Acao var0, boolean var1) {
      return switch (var0) {
         case LIGAR -> true;
         case DESLIGAR -> false;
         case ALTERNAR -> !var1;
         case STATUS, INVALIDA -> var1;
      };
   }

   public static enum Acao {
      LIGAR,
      DESLIGAR,
      ALTERNAR,
      STATUS,
      INVALIDA;
   }
}
