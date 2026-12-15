package br.reinos;

import br.reinos.regras.Mundo;
import br.reinos.regras.Regras;
import org.junit.jupiter.api.Test;

import static br.reinos.regras.Intriga.*;
import static org.junit.jupiter.api.Assertions.*;

class IntrigaTest {
    @Test
    void lealdadeReageAComidaImpostosEFestas() {
        int normal = alvoLealdade(5, 1.0, false, false, false, false);
        assertEquals(70, normal);
        assertTrue(alvoLealdade(0, 1.0, false, false, false, false) < 40, "fome derruba");
        assertTrue(alvoLealdade(5, 2.0, false, false, false, false) < 40, "imposto alto derruba");
        assertTrue(alvoLealdade(5, 0.5, true, false, false, false) == 100, "imposto baixo + festa = devoção");
        assertEquals(60, moverLealdade(70, 0, 1));
        assertEquals(0, moverLealdade(70, 0, 100));
        assertEquals("inquieto", humor(45));
    }

    @Test
    void limitesDosEspioes() {
        assertFalse(podeEspionar(4, 2), "reino grande não espiona reino pequeno");
        assertTrue(podeEspionar(4, 3));
        assertTrue(podeEspionar(2, 1));
        assertEquals(64, quantoRouba(10000, 1), "nunca leva mais que 64 por nível");
        assertEquals(10, quantoRouba(100, 3), "e no máximo 10%");
        assertEquals(Acao.ROUBAR, sortearAcao(0.1));
        assertEquals(Acao.INCITAR, sortearAcao(0.99));
    }

    @Test
    void quemMandaEspioes() {
        assertEquals(0, espioesPorDia(Mundo.Personalidade.BARBARO, -100, true));
        assertTrue(espioesPorDia(Mundo.Personalidade.EXPANSIONISTA, 0, true) > espioesPorDia(Mundo.Personalidade.MISTICO, 0, true));
        assertEquals(0, espioesPorDia(Mundo.Personalidade.MERCADOR, 10, false), "amigos não espionam");
        assertEquals(50, custoEspiao(true));
    }

    @Test
    void investigacao() {
        assertEquals(0.25, chanceInvestigacao(false, false, 0, false), 1e-9);
        assertEquals(0.9, chanceInvestigacao(true, true, 4, true), 1e-9);
        assertEquals(0, capitaoPorDia(2));
        assertEquals(0, traicaoPorDia(50));
        assertEquals(0.2, traicaoPorDia(10), 1e-9);
    }

    @Test
    void casos() {
        assertTrue(descobertaCasoPorDia(3) > descobertaCasoPorDia(0));
        assertEquals(0, bastardoPorDia(Regras.DIA));
        assertTrue(bastardoPorDia(4 * Regras.DIA) > 0);
        assertEquals(1 - Math.exp(-1), chanceNoPeriodo(1, 1), 1e-9);
    }
}
