package br.reinos.regras;

import br.reinos.modelo.Dados;
import java.util.*;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ResumoReinoTest {
    private static Dados.Reino reino(int nivel, int lealdade, int cota) {
        var r = new Dados.Reino("r", "R");
        r.nivel = nivel; r.lealdade = lealdade; r.cotaVila = cota; r.ultimaProducao = 1_000_000_000L;
        return r;
    }

    @Test
    void projecaoBateComOQueORecolherTraria() {
        for (int nivel : new int[]{1, 3, 5}) for (int lealdade : new int[]{20, 60, 90}) for (int cota : new int[]{0, 50, 100}) for (double horas : new double[]{0, 1, 7.5, 47, 80}) {
            var r = reino(nivel, lealdade, cota);
            r.producao.put("madeira", 3.7);
            long agora = r.ultimaProducao + (long)(horas * 3_600_000);
            String antes = r.producao + "|" + r.reservaCidadaos + "|" + r.ultimaProducao + "|" + r.estoque + "|" + r.tesouro;
            var tela = ResumoReino.producao(r, agora);
            assertEquals(antes, r.producao + "|" + r.reservaCidadaos + "|" + r.ultimaProducao + "|" + r.estoque + "|" + r.tesouro, "abrir a tela mudou o reino");
            // Mesma conta de Reinos.produzir, feita aqui à mão.
            double mult = EconomiaVila.multiplicadorProdutividade(lealdade);
            Map<String, Double> guardado = new HashMap<>(r.producao);
            Regras.producao(nivel, r.cidadaos(), r.ultimaProducao, agora).forEach((k, v) -> guardado.merge(k, EconomiaVila.dividir(v * mult, EconomiaVila.limitarCota(cota)).paraVila(), Double::sum));
            var teto = Regras.producao(nivel, r.cidadaos(), 0L, 172800000L);
            for (var x : tela) assertEquals((int)Math.floor(Math.min(guardado.getOrDefault(x.categoria(), 0.0), teto.get(x.categoria()))), x.aRecolher(), x.categoria() + " nível " + nivel + " " + horas + " h");
            assertFalse(tela.isEmpty());
        }
    }

    @Test
    void historicoVemDoMaisNovoEClassifica() {
        var l = ResumoReino.historico(List.of("01/12 — Fundação de Aurora.", "03/12 — Aurora declarou guerra a Valdoria!", "05/12 — Paz com Valdoria. Trégua de 3 dias.", "linha sem data"));
        assertEquals(List.of("", "05/12", "03/12", "01/12"), l.stream().map(ResumoReino.Fato::data).toList());
        assertEquals(List.of(ResumoReino.Assunto.OUTRO, ResumoReino.Assunto.PAZ, ResumoReino.Assunto.GUERRA, ResumoReino.Assunto.CRESCIMENTO), l.stream().map(ResumoReino.Fato::assunto).toList());
        assertTrue(ResumoReino.historico(List.of()).isEmpty());
    }

    @Test
    void quebraSemCortarPalavraNemPerderTexto() {
        String t = "Uma raid de Valdoria está chegando em Aurora e supercalifragilisticoespialidoso-comprido-demais-para-a-linha!";
        var l = ResumoReino.quebrar(t, 38);
        assertEquals(t, String.join(" ", l));
        assertTrue(l.stream().filter(s -> s.contains(" ")).allMatch(s -> s.length() <= 38), l.toString());
    }

    @Test
    void soberanoPodeTudoQueMembroPode() {
        for (var x : ResumoReino.PERMISSOES) {
            assertTrue(x.soberano() && (x.membro() || !x.aliado()), x.acao());
            assertTrue(x.detalhe().length() <= 45, x.detalhe());
        }
    }
}
