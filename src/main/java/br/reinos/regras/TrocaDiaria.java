package br.reinos.regras;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;

public final class TrocaDiaria {
   private TrocaDiaria() {
   }

   public static long dia(long fullTime) {
      return Math.floorDiv(Math.max(0L, fullTime), 24000L);
   }

   public static boolean disponivel(long ultimoDia, long hoje) {
      return hoje > ultimoDia;
   }

   public static boolean ofertaAtual(long diaAoAbrir, long hoje) {
      return diaAoAbrir == hoje;
   }

   public static String registro(UUID jogador, String cidadao) {
      return "trocas-cidadaos." + jogador + "." + cidadao;
   }

   public static String cidadao(UUID mundo, String reino, int indice) {
      return Base64.getUrlEncoder().withoutPadding().encodeToString((mundo + "|" + reino + "|" + indice).getBytes(StandardCharsets.UTF_8));
   }
}
