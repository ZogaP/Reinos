package br.reinos;

import br.reinos.modelo.Dados;
import br.reinos.servico.Discord;
import br.reinos.servico.Painel;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PainelTest {
    private static Dados.Reino reino(String nome, int nivel, long desde, double tesouro, int membros) {
        Dados.Reino r = new Dados.Reino(nome.toLowerCase(), nome);
        r.nivel = nivel;
        r.nivelDesde = desde;
        r.tesouro = tesouro;
        for (int i = 0; i < membros; i++) r.membros.add(UUID.randomUUID());
        return r;
    }

    @Test
    void rankingPorNivelDesempataPorQuemChegouAntes() {
        Dados.Reino a = reino("Antigo", 3, 1_000_000L, 0, 1);
        Dados.Reino b = reino("Novo", 3, 9_000_000L, 0, 1);
        Dados.Reino c = reino("Grande", 4, 9_500_000L, 0, 1);
        List<Dados.Reino> l = Painel.ordenar(List.of(b, a, c), Painel.Criterio.NIVEL);
        assertEquals(List.of(c, a, b), l);
    }

    @Test
    void rankingPorTesouroEPopulacao() {
        Dados.Reino rico = reino("Rico", 1, 0, 5000, 1);
        Dados.Reino povoado = reino("Povoado", 1, 0, 10, 6);
        assertEquals(rico, Painel.ordenar(List.of(povoado, rico), Painel.Criterio.RIQUEZA).get(0));
        assertEquals(povoado, Painel.ordenar(List.of(rico, povoado), Painel.Criterio.POPULACAO).get(0));
    }

    @Test
    void discordRecebeJsonValidoSemQuebrarAspas() {
        assertEquals("\"Guerra: \\\"Pedraforte\\\" x Elúria\\nfim\"", Discord.json("Guerra: \"Pedraforte\" x Elúria\nfim"));
        assertEquals("\"a\\\\b\\u0001\"", Discord.json("a\\b\u0001"));
    }
}
