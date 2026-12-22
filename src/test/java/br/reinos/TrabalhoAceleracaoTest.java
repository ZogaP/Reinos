package br.reinos;

import br.reinos.dados.Armazem;
import br.reinos.modelo.Dados;
import br.reinos.servico.Construtor;
import br.reinos.servico.Trabalho;
import java.nio.file.Path;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

final class TrabalhoAceleracaoTest {

    @Test
    void normalizacaoDeAtividadesCobreAliasesEInvalido() {
        assertEquals("lenhador", Trabalho.normalizarAtividade("lenhador"));
        assertEquals("lenhador", Trabalho.normalizarAtividade("árvores"));
        assertEquals("colheita", Trabalho.normalizarAtividade("fazendeiro"));
        assertEquals("frutos", Trabalho.normalizarAtividade("coletor"));
        assertEquals("minerador", Trabalho.normalizarAtividade("pedreira"));
        assertEquals("cacador", Trabalho.normalizarAtividade("caçador"));
        assertEquals("forja", Trabalho.normalizarAtividade("ferreiro"));
        assertNull(Trabalho.normalizarAtividade("inexistente"));
    }

    @Test
    void regraEspacialRespeitaModoLivreEModoFora() {
        int raio = 35;
        int margem = 28;
        // Livre: dentro do território (<= raio - 2), fora não
        assertTrue(Trabalho.alvoPermitidoNaZona(10.0, raio, false, margem));
        assertTrue(Trabalho.alvoPermitidoNaZona(33.0, raio, false, margem));
        assertFalse(Trabalho.alvoPermitidoNaZona(36.0, raio, false, margem));

        // Apenas fora: ignora dentro do território e na própria borda; aceita na faixa externa até raio + margem
        assertFalse(Trabalho.alvoPermitidoNaZona(10.0, raio, true, margem));
        assertFalse(Trabalho.alvoPermitidoNaZona(35.0, raio, true, margem));
        assertFalse(Trabalho.alvoPermitidoNaZona(36.0, raio, true, margem));
        assertTrue(Trabalho.alvoPermitidoNaZona(37.0, raio, true, margem));
        assertTrue(Trabalho.alvoPermitidoNaZona(63.0, raio, true, margem));
        assertFalse(Trabalho.alvoPermitidoNaZona(64.0, raio, true, margem));
    }

    @Test
    void persistenciaDeTrabalhoForaNoArmazemERetrocompativel(@TempDir Path dir) {
        Armazem a = new Armazem(dir.toFile(), Logger.getLogger("test"));
        Dados.Reino r = new Dados.Reino("bosque", "Bosque");
        r.trabalhoFora.add("lenhador");
        r.trabalhoFora.add("cacador");
        a.reinos.put(r.id, r);
        a.salvar();

        Armazem recarregado = new Armazem(dir.toFile(), Logger.getLogger("test"));
        recarregado.carregar();
        Dados.Reino carregado = recarregado.reinos.get("bosque");
        assertNotNull(carregado);
        assertTrue(Trabalho.apenasFora(carregado, "lenhador"));
        assertTrue(Trabalho.apenasFora(carregado, "cacador"));
        assertFalse(Trabalho.apenasFora(carregado, "colheita"));
        assertFalse(Trabalho.apenasFora(carregado, "minerador"));
    }

    @Test
    void calculoDeAceleracaoRespeitaMultiplicadorETetoDeTps() {
        // Normal: 12 * 1 = 12
        assertEquals(12, Construtor.calcularBlocosPorEtapa(12, 1, 60));
        // Acelerado 5x: 12 * 5 = 60 (exato dentro do teto 60)
        assertEquals(60, Construtor.calcularBlocosPorEtapa(12, 5, 60));
        // Multiplicador alto nunca ultrapassa teto seguro de TPS
        assertEquals(60, Construtor.calcularBlocosPorEtapa(12, 20, 60));
        // Teto configurado muito alto é limitado a 250 blocos/tick
        assertEquals(250, Construtor.calcularBlocosPorEtapa(100, 10, 9999));
    }
}
