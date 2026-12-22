package br.reinos.regras;

import java.util.Set;

public final class SangueRegras {
   private static final Set<String> SEM_SANGUE = Set.of(
      "ZOMBIE",
      "HUSK",
      "DROWNED",
      "ZOMBIFIED_PIGLIN",
      "ZOMBIE_VILLAGER",
      "SKELETON",
      "STRAY",
      "BOGGED",
      "WITHER_SKELETON",
      "WITHER",
      "PHANTOM",
      "SKELETON_HORSE",
      "ZOMBIE_HORSE",
      "IRON_GOLEM",
      "SNOW_GOLEM",
      "BLAZE",
      "BREEZE",
      "MAGMA_CUBE",
      "SLIME",
      "VEX",
      "ARMOR_STAND",
      "MANNEQUIN"
   );

   private SangueRegras() {
   }

   public static boolean fonteValida(String tipo, boolean invocado) {
      return !invocado && !SEM_SANGUE.contains(tipo);
   }

   public static double limitar(double valor) {
      return Double.isFinite(valor) ? Math.max(0.0, Math.min(100.0, valor)) : 0.0;
   }

   public static double consumo(double segundos, double duracaoMinutos, boolean voando, boolean dia) {
      return !(segundos <= 0.0) && Double.isFinite(segundos)
         ? segundos * (100.0 / (Math.max(1.0, duracaoMinutos) * 60.0) + (voando ? (dia ? 0.35 : 0.2) : 0.0))
         : 0.0;
   }

   public static int extrair(double dano, double vida, double reserva, int capacidade) {
      return Double.isFinite(dano) && Double.isFinite(vida) && Double.isFinite(reserva)
         ? Math.max(
            0,
            (int)Math.floor(
               Math.min(Math.min(Math.max(0.0, dano), Math.max(0.0, vida)) * 5.0, Math.min(Math.max(0.0, reserva), (double)Math.max(0, capacidade)))
            )
         )
         : 0;
   }
}
