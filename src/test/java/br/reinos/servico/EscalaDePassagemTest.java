package br.reinos.servico;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.reinos.modelo.Raca;
import org.junit.jupiter.api.Test;

class EscalaDePassagemTest {
   @Test
   void racasDePorteComumCabemNaPortaDeMadeiraAberta() {
      for (Raca raca : Raca.values()) {
         if (raca.escala <= 1.25) assertTrue(0.6 * Vida.escalaDePassagem(raca.escala) < 0.625, raca.name());
      }
   }

   @Test
   void corposPequenosEMeioGiganteConservamAEscala() {
      assertEquals(0.55, Vida.escalaDePassagem(0.55));
      assertEquals(1.0, Vida.escalaDePassagem(1.0));
      assertEquals(1.5, Vida.escalaDePassagem(1.5));
   }
}
