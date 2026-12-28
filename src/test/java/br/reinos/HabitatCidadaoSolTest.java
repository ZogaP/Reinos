package br.reinos;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.reinos.modelo.Raca;
import br.reinos.servico.HabitatCidadao;
import org.junit.jupiter.api.Test;

class HabitatCidadaoSolTest {
    /** A rotina renova 60 tiques de fogo (3 de dano) enquanto o cidadão está exposto. */
    @Test
    void solNaoMataCidadaoSemAbrigo() {
        for (Raca raca : Raca.values()) {
            if (!HabitatCidadao.temeSol(raca)) continue;
            double maximo = 20.0 + raca.vidaExtra;
            double vida = maximo;
            int fogo = 0;
            for (int segundo = 0; segundo < 600; segundo++) {
                if (HabitatCidadao.solAindaQueima(vida, maximo)) fogo = Math.max(fogo, 3);
                if (fogo > 0) { fogo--; vida -= 1.0; }
            }
            assertTrue(vida < maximo, raca + " ainda deve sofrer com o sol");
            assertTrue(vida > maximo / 4.0, raca + " não pode morrer pelo sol: " + vida);
        }
    }

    @Test
    void apenasRacasSensiveisTememOSol() {
        assertTrue(HabitatCidadao.temeSol(Raca.VAMPIRO));
        assertFalse(HabitatCidadao.temeSol(Raca.HUMANO));
        assertFalse(HabitatCidadao.temeSol(null));
    }
}
