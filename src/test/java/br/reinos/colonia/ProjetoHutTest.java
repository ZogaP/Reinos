package br.reinos.colonia;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

class ProjetoHutTest {
    private ProjetoHut planta(Hut.Tipo tipo) {
        return new ProjetoHut("vila", 100L, UUID.randomUUID(), UUID.randomUUID(), -8, 70, -22, tipo, 0);
    }

    @Test void quatroGirosPreservamAtrilPassagemEOrcamento() {
        for (Hut.Tipo tipo : Hut.Tipo.values()) {
            if (!ProjetoHut.temPlanta(tipo)) continue;
            var inicial = planta(tipo);
            var p = inicial;
            for (int g = 0; g < 4; g++, p = p.girar()) {
                assertEquals(inicial.ponto(0, 0, 0), p.ponto(0, 0, 0));
                var vistos = new HashSet<ProjetoHut.Ponto>();
                for (var parte : p.pecas()) {
                    var q = parte.local();
                    assertTrue(p.area().contem(q.x(), q.y(), q.z()));
                    assertTrue(vistos.add(q));
                }
                for (int h = 0; h < 3; h++) for (int z = 0; z <= 2; z++)
                    assertFalse(vistos.contains(p.ponto(0, h, z)));
                assertEquals(tipo == Hut.Tipo.LENHADOR ? 7 : 13,
                    p.pecas().stream().filter(b -> b.recurso().equals("pedra")).count());
                assertEquals(tipo == Hut.Tipo.RESIDENCIA || tipo == Hut.Tipo.ARMAZEM ? 39 : 33,
                    p.pecas().stream().filter(b -> b.recurso().equals("madeira")).count());
            }
            assertEquals(inicial, p);
        }
    }

    @Test void soOPostoAgricolaFicaSemPlanta() {
        for (Hut.Tipo tipo : Hut.Tipo.values()) assertEquals(tipo != Hut.Tipo.AGRICULTOR, ProjetoHut.temPlanta(tipo));
        assertThrows(IllegalArgumentException.class, () -> planta(Hut.Tipo.AGRICULTOR));
    }

    @Test void bosqueFicaAtrasDoPosto() {
        var p = planta(Hut.Tipo.LENHADOR).girar();
        assertEquals(Area.entre(-22, 70, -29, -8, 85, -15), p.area());
        assertTrue(p.pecas().stream().allMatch(b -> b.local().x() >= -12));
    }

    @Test void ordemPersisteSemMudarProximaPeca(@TempDir Path pasta) throws Exception {
        var arquivo = pasta.resolve("obras-huts.yml").toFile();
        assertTrue(OrdemHut.carregar(arquivo).isEmpty());
        var p = planta(Hut.Tipo.CONSTRUTOR).girar();
        var ordem = new OrdemHut("obra-1", p, 3, 17).avancar();
        OrdemHut.salvar(arquivo, Map.of("vila", ordem));
        assertEquals(ordem, OrdemHut.carregar(arquivo).get("vila"));
        OrdemHut.salvar(arquivo, Map.of());
        assertTrue(OrdemHut.carregar(arquivo).isEmpty());
    }

    @Test void rejeitaVersaoDesconhecidaEProgressoImpossivel(@TempDir Path pasta) throws Exception {
        var arquivo = pasta.resolve("obras-huts.yml");
        Files.writeString(arquivo, "obra-1:\n  planta: 2\n");
        assertThrows(IOException.class, () -> OrdemHut.carregar(arquivo.toFile()));
        var p = planta(Hut.Tipo.SEDE);
        assertThrows(IllegalArgumentException.class, () -> new OrdemHut("obra-1", p, 0, -1));
        assertThrows(IllegalArgumentException.class, () -> new OrdemHut("obra-1", p, 0, p.pecas().size()).avancar());
    }
}
