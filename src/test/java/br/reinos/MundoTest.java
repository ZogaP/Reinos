package br.reinos;

import br.reinos.regras.Regras;
import org.junit.jupiter.api.Test;

import static br.reinos.regras.Mundo.*;
import static br.reinos.regras.Mundo.Personalidade.*;
import static org.junit.jupiter.api.Assertions.*;

class MundoTest {
    @Test
    void precoCaiComOfertaEVoltaComOTempo() {
        double fresco = precoVenda("ferro", 0, EXPANSIONISTA, 0);
        double saturado = precoVenda("ferro", 0, EXPANSIONISTA, 300);
        assertEquals(8.0, fresco, 1e-9);
        assertEquals(4.0, saturado, 1e-9, "300 unidades recentes = metade do preço");
        double depois = decairSaturacao(300, 2 * Regras.DIA);
        assertTrue(depois < 50, "dois dias depois o mercado quase se recuperou: " + depois);
    }

    @Test
    void vendaGrandeRendeMenosQueProporcional() {
        double cem = valorVenda("madeira", 100, 0, MISTICO, 0);
        double mil = valorVenda("madeira", 1000, 0, MISTICO, 0);
        assertTrue(mil < cem * 10 * 0.7, "despejar estoque derruba o preço");
    }

    @Test
    void reputacaoMexeNoPreco() {
        assertTrue(precoVenda("ouro", 100, MISTICO, 0) > precoVenda("ouro", 0, MISTICO, 0));
        assertTrue(precoVenda("ouro", -100, MISTICO, 0) < precoVenda("ouro", 0, MISTICO, 0));
        assertTrue(precoCompra("ouro", 100, MISTICO) < precoCompra("ouro", -100, MISTICO));
        assertEquals(0, precoVenda("ouro", 100, BARBARO, 0), "bárbaro não comercia");
        assertTrue(precoVenda("ouro", 0, MERCADOR, 0) > precoVenda("ouro", 0, MISTICO, 0), "mercador paga melhor");
    }

    @Test
    void comercioRendeReputacaoComTeto() {
        assertEquals(2, repPorComercio(80, MISTICO));
        assertEquals(4, repPorComercio(80, MERCADOR));
        assertEquals(6, repPorComercio(100000, MERCADOR));
    }

    @Test
    void reputacaoInicialPorRaca() {
        assertEquals(30, repInicial("ANAO", "ANAO", MERCADOR));
        assertEquals(-30, repInicial("ORC", "ELFO", EXPANSIONISTA));
        assertEquals(-60, repInicial("HUMANO", "ELFO", BARBARO));
    }

    @Test
    void derivaECoalizao() {
        assertEquals(30, deriva(40, MERCADOR, 5, false), "volta 2/dia para a tendência +10");
        assertEquals(10, deriva(40, MERCADOR, 100, false));
        assertEquals(15, deriva(40, MERCADOR, 5, true), "o mais forte perde 3/dia a mais");
        assertTrue(disparou(5, new int[]{5, 2, 2, 3}));
        assertFalse(disparou(3, new int[]{3, 2, 2}));
        assertFalse(disparou(5, new int[]{5}), "sozinho não conta");
    }

    @Test
    void guerraPazEAlianca() {
        assertTrue(declaraGuerra(BARBARO, 50, 1, 5, Relacao.NEUTRO, 0, 10));
        assertFalse(declaraGuerra(BARBARO, 50, 1, 5, Relacao.NEUTRO, 100, 10), "trégua segura a guerra");
        assertTrue(declaraGuerra(EXPANSIONISTA, -25, 3, 3, Relacao.NEUTRO, 0, 10));
        assertFalse(declaraGuerra(EXPANSIONISTA, -25, 2, 3, Relacao.NEUTRO, 0, 10), "só ataca quem não é mais forte que ele");
        assertFalse(declaraGuerra(EXPANSIONISTA, 0, 5, 1, Relacao.NEUTRO, 0, 10));
        assertFalse(declaraGuerra(MERCADOR, -50, 5, 1, Relacao.NEUTRO, 0, 10));
        assertTrue(aceitaAlianca(MERCADOR, 60, Relacao.NEUTRO));
        assertFalse(aceitaAlianca(MERCADOR, 59, Relacao.NEUTRO));
        assertFalse(aceitaAlianca(BARBARO, 100, Relacao.NEUTRO));
        assertFalse(aceitaPazGratis(BARBARO, 100));
        assertTrue(aceitaPazGratis(MISTICO, 0));
        assertEquals(240, custoPaz(3, BARBARO));
    }

    @Test
    void npcEvoluiSozinho() {
        assertEquals(1, nivelNpc(0, 0, MISTICO));
        assertEquals(2, nivelNpc(0, 4 * Regras.DIA, EXPANSIONISTA));
        assertEquals(6, nivelNpc(0, 1000 * Regras.DIA, MERCADOR));
    }

    @Test
    void impostos() {
        assertEquals(0.75, impostoPorHora(3, 1), 1e-9);
    }
}
