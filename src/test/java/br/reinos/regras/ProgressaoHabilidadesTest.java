package br.reinos.regras;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ProgressaoHabilidadesTest {
    @Test void todasAsTresHabilidadesFuncionamSemReinoOuNivelPessoal() {
        for (int nivel : new int[]{0, 1, 2, 3, 4, 5, 15}) {
            for (int habilidade = 1; habilidade <= 3; habilidade++)
                assertTrue(Regras.habilidadeLiberada(habilidade, nivel));
            assertFalse(Regras.habilidadeLiberada(0, nivel));
            assertFalse(Regras.habilidadeLiberada(4, nivel));
        }
    }

    @Test void inicioMantemPotenciaOriginalESemReinoNaoRecebePenalidade() {
        assertEquals(8, ProgressaoHabilidades.valor(8, 1), 1e-9);
        assertEquals(15000, ProgressaoHabilidades.recargaMillis(15000, 0));
        assertEquals(30, ProgressaoHabilidades.ticks(30, 1));
        assertEquals(ProgressaoHabilidades.potencia(1), ProgressaoHabilidades.potencia(-10));
    }

    @Test void vilaMelhoraPotenciaControlesERecargasAteOLimiteDoReino() {
        assertEquals(11.2, ProgressaoHabilidades.valor(8, 5), 1e-9);
        assertEquals(36, ProgressaoHabilidades.ticks(30, 5));
        assertEquals(12000, ProgressaoHabilidades.recargaMillis(15000, 5));
        for (int n = 2; n <= 5; n++) {
            assertTrue(ProgressaoHabilidades.valor(8, n) > ProgressaoHabilidades.valor(8, n-1));
            assertTrue(ProgressaoHabilidades.ticks(100, n) > ProgressaoHabilidades.ticks(100, n-1));
            assertTrue(ProgressaoHabilidades.recargaMillis(60000, n) < ProgressaoHabilidades.recargaMillis(60000, n-1));
        }
        assertEquals(ProgressaoHabilidades.valor(8, 5), ProgressaoHabilidades.valor(8, 100));
        assertEquals(0, ProgressaoHabilidades.ticks(0, 5));
        assertEquals(1, ProgressaoHabilidades.ticks(1, 5));
        assertEquals(0, ProgressaoHabilidades.recargaMillis(0, 5));
    }
}
