package br.reinos.colonia;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import org.junit.jupiter.api.Test;

class PlanejadorArmazemTest {
    @Test void distribuiNaOrdemSemPerderRestante() {
        var plano = PlanejadorArmazem.planejar(100, List.of(
            new PlanejadorArmazem.Capacidade("baú-a", 30),
            new PlanejadorArmazem.Capacidade("baú-b", 40)));
        assertEquals(List.of(new PlanejadorArmazem.Destino("baú-a", 30),
            new PlanejadorArmazem.Destino("baú-b", 40)), plano.destinos());
        assertEquals(30, plano.restante());
    }

    @Test void naoEntregaMaisDoQueAQuantidadeOuACapacidade() {
        var plano = PlanejadorArmazem.planejar(10, List.of(
            new PlanejadorArmazem.Capacidade("a", 0),
            new PlanejadorArmazem.Capacidade("b", 64),
            new PlanejadorArmazem.Capacidade("c", 64)));
        assertEquals(List.of(new PlanejadorArmazem.Destino("b", 10)), plano.destinos());
        assertEquals(0, plano.restante());
        assertEquals(10, PlanejadorArmazem.planejar(10, List.of()).restante());
        assertTrue(PlanejadorArmazem.planejar(0, List.of()).destinos().isEmpty());
    }

    @Test void recusaInventarioDuplicadoMesmoDepoisDeAtenderPedido() {
        var candidatos = List.of(new PlanejadorArmazem.Capacidade("duplo", 64),
            new PlanejadorArmazem.Capacidade("duplo", 64));
        assertThrows(IllegalArgumentException.class, () -> PlanejadorArmazem.planejar(1, candidatos));
    }

    @Test void recusaValoresInvalidosEProtegeResultado() {
        assertThrows(IllegalArgumentException.class, () -> PlanejadorArmazem.planejar(-1, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new PlanejadorArmazem.Capacidade("a", -1));
        assertThrows(IllegalArgumentException.class, () -> new PlanejadorArmazem.Capacidade("", 1));
        var plano = PlanejadorArmazem.planejar(1, List.of(new PlanejadorArmazem.Capacidade("a", 1)));
        assertThrows(UnsupportedOperationException.class, () -> plano.destinos().clear());
    }
}
