package br.reinos.servico;

import java.util.Locale;

public enum AmbienteBase {
   PADRAO("ambiente original"),
   CEREJEIRA("bosque de cerejeiras"),
   TAIGA("taiga"),
   CAVERNA_EXUBERANTE("caverna exuberante"),
   PROFUNDEZAS("profundezas");

   public final String nome;

   private AmbienteBase(String nome) {
      this.nome = nome;
   }

   public static AmbienteBase detectar(String bioma) {
      if (bioma == null) {
         return PADRAO;
      } else {
         String b = bioma.toLowerCase(Locale.ROOT);
         if (b.contains("cherry") || b.contains("sakura")) {
            return CEREJEIRA;
         } else if (b.contains("taiga")) {
            return TAIGA;
         } else if (b.contains("lush")) {
            return CAVERNA_EXUBERANTE;
         } else {
            return b.contains("deep_dark") ? PROFUNDEZAS : PADRAO;
         }
      }
   }

   public static AmbienteBase carregar(String id) {
      if (id != null) {
         try {
            return valueOf(id);
         } catch (IllegalArgumentException var2) {
         }
      }

      return PADRAO;
   }
}
