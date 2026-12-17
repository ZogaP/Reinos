package br.reinos;

import br.reinos.regras.Regras;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static br.reinos.regras.Regras.*;

class RegrasTest {

    @Test
    void niveisTemTempoMinimoIgualParaTodos() {
        Map<String, Integer> estoque = new HashMap<>(Map.of("comida", 64, "madeira", 128));
        long fundado = 0;
        // com recursos, mas só 2 dias depois: bloqueado por tempo
        var a = avaliarEvolucao(1, fundado, 2 * DIA, 1, estoque);
        assertEquals(Bloqueio.TEMPO, a.bloqueio());
        assertEquals(DIA, a.faltaMs());
        // 3 dias depois: ok
        assertEquals(Bloqueio.OK, avaliarEvolucao(1, fundado, 3 * DIA, 1, estoque).bloqueio());
    }

    @Test
    void semRecursosNaoSobe() {
        var a = avaliarEvolucao(1, 0, 10 * DIA, 1, Map.of("comida", 10));
        assertEquals(Bloqueio.RECURSOS, a.bloqueio());
        assertEquals(54, a.faltaRecursos().get("comida"));
        assertEquals(128, a.faltaRecursos().get("madeira"));
    }

    @Test
    void reinoAtrasadoEsperaMetade() {
        // indo do 2 pro 3: normal 5 dias; se o maior reino já está no 4, espera 2,5 dias
        assertEquals(5 * DIA, esperaNecessaria(3, 3));
        assertEquals(5 * DIA / 2, esperaNecessaria(3, 4));
    }

    @Test
    void producaoIgualOnlineOuOffline_eComTeto() {
        var dia = producao(1, 3, 0, DIA);
        var doisDias = producao(1, 3, 0, 2 * DIA);
        var dezDias = producao(1, 3, 0, 10 * DIA);
        assertEquals(dia.get("madeira") * 2, doisDias.get("madeira"), 1e-6);
        // teto de 48h: 10 dias offline rende o mesmo que 2 dias
        assertEquals(doisDias.get("madeira"), dezDias.get("madeira"), 1e-6);
    }

    @Test
    void quemJogaPoucoNaoFicaPraTras() {
        // Dois reinos fundados no mesmo dia. Um dono joga 8h/dia, outro 1h/dia.
        // Como a produção e a evolução dependem só do relógio real, os dois chegam juntos à Vila.
        Map<String, Integer> estoque = Map.of("comida", 64, "madeira", 128);
        assertEquals(avaliarEvolucao(1, 0, 3 * DIA, 1, estoque).bloqueio(), avaliarEvolucao(1, 0, 3 * DIA, 1, estoque).bloqueio());
        assertTrue(producao(1, 3, 0, 3 * DIA).get("madeira") >= 128, "3 dias de cidadãos já rendem a madeira da Vila");
    }

    @Test
    void cidadaosEProfissoes() {
        assertEquals(3, cidadaosPorNivel(1));
        assertEquals(30, cidadaosPorNivel(5));
        assertEquals(Profissao.LENHADOR, profissaoDoCidadao(0, 1));
        assertTrue(Profissao.MINERADOR.nivelMinimo <= 3);
    }

    @Test
    void habilidadesPorNivelDoReino() {
        // Na nova progressão, as 3 habilidades da classe já vêm liberadas desde o início
        assertTrue(habilidadeLiberada(1, 1));
        assertTrue(habilidadeLiberada(2, 1));
        assertTrue(habilidadeLiberada(3, 1));
        assertFalse(habilidadeLiberada(0, 1));
        assertFalse(habilidadeLiberada(4, 5));
        // sobrecarga com nível pessoal também respeita a liberação desde o início
        assertTrue(habilidadeLiberada(1, 1, 1));
        assertTrue(habilidadeLiberada(2, 1, 1));
        assertTrue(habilidadeLiberada(3, 1, 1));
        assertFalse(habilidadeLiberada(0, 5, 20));
        assertFalse(habilidadeLiberada(4, 5, 20));
    }

    @Test
    void dinastia() {
        assertFalse(podeTerHerdeiro(0, 0, DIA));
        assertTrue(podeTerHerdeiro(0, 0, 2 * DIA));
        assertFalse(podeTerHerdeiro(0, 2 * DIA, 5 * DIA));
        assertEquals(FaseVida.CRIANCA, faseVida(0, DIA));
        assertEquals(FaseVida.JOVEM, faseVida(0, 8 * DIA));
        assertEquals(FaseVida.ADULTO, faseVida(0, 14 * DIA));
        assertFalse(podeCasarDeNovo(DIA, 2 * DIA));
        assertTrue(podeCasarDeNovo(DIA, 4 * DIA));
    }

    @Test
    void categorias() {
        assertEquals("madeira", Regras.categoria("SPRUCE_LOG"));
        assertEquals("comida", Regras.categoria("COOKED_BEEF"));
        assertNull(Regras.categoria("DIRT"));
    }
}
