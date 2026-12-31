package br.reinos.colonia;

import br.reinos.modelo.Raca;
import br.reinos.regras.Moradias;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import org.bukkit.Material;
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
                for (var peca : p.pecas()) for (var parte : peca.partes()) {
                    var q = parte.local();
                    assertTrue(p.area().contem(q.x(), q.y(), q.z()), tipo + " fora da área: " + q);
                    assertTrue(vistos.add(q), tipo + " repete " + q);
                }
                for (int h = 0; h < 2; h++) {
                    assertFalse(vistos.contains(p.ponto(0, h, 0)), "atril coberto em " + tipo);
                    assertFalse(vistos.contains(p.ponto(1, h, 0)), "frente fechada em " + tipo);
                    assertFalse(vistos.contains(ponto(p, p.posto(), h)), "posto ocupado em " + tipo);
                }
                assertEquals(inicial.custo("madeira"), p.custo("madeira"));
                assertEquals(inicial.custo("pedra"), p.custo("pedra"));
                assertEquals(p.pecas().size(), p.custo("madeira") + p.custo("pedra"));
            }
            assertEquals(inicial, p);
        }
    }

    private static ProjetoHut.Ponto ponto(ProjetoHut p, ProjetoHut.Ponto q, int h) {
        return new ProjetoHut.Ponto(q.x(), q.y() + h, q.z());
    }

    /** O morador Draconiano mede 2,24 e não passa sob uma verga de dois blocos, nem com a porta aberta. */
    @Test void entradaEPisoCabemARacaMaisAlta() {
        double maior = Arrays.stream(Raca.values()).mapToDouble(r -> r.escala).max().orElseThrow() * 1.95;
        assertTrue(maior <= 3.0, "a raça mais alta mede " + maior);
        for (Hut.Tipo tipo : Hut.Tipo.values()) {
            if (!ProjetoHut.temPlanta(tipo)) continue;
            var p = planta(tipo);
            var cheios = new HashSet<ProjetoHut.Ponto>();
            for (var peca : p.pecas()) if (!peca.material().name().endsWith("_DOOR"))
                for (var parte : peca.partes()) cheios.add(parte.local());
            for (var q : List.of(p.ponto(1, 0, 0), p.ponto(1, 0, 1), p.ponto(1, 0, 2), p.posto()))
                for (int h = 0; h < 3; h++) assertFalse(cheios.contains(ponto(p, q, h)), tipo + " baixo em " + q);
        }
    }

    @Test void construtorAlcancaTudoSemSairDoPosto() {
        for (Hut.Tipo tipo : Hut.Tipo.values()) {
            if (!ProjetoHut.temPlanta(tipo)) continue;
            var p = planta(tipo);
            var posto = p.posto();
            for (var peca : p.pecas()) {
                double dx = peca.local().x() - posto.x(), dz = peca.local().z() - posto.z();
                double dy = peca.local().y() + 0.5 - posto.y() - 1.62;
                assertTrue(dx * dx + dy * dy + dz * dz <= ProjetoHut.ALCANCE * ProjetoHut.ALCANCE, tipo + " longe: " + peca);
            }
        }
    }

    /** A passagem só fecha no fim: quem retoma a obra depois de um reinício ainda consegue entrar. */
    @Test void portaEhAUltimaPeca() {
        var pecas = planta(Hut.Tipo.RESIDENCIA).pecas();
        assertEquals(Material.BIRCH_DOOR, pecas.getLast().material());
        assertEquals(2, pecas.getLast().partes().size());
        assertEquals(1, pecas.stream().filter(p -> p.material() == Material.BIRCH_DOOR).count());
    }

    @Test void residenciaComUmaCamaPassaNaVistoriaDeMoradia() {
        var p = planta(Hut.Tipo.RESIDENCIA);
        for (int g = 0; g < 4; g++, p = p.girar()) {
            var exame = vistoria(p, true);
            assertEquals(Map.of(), exame.recusadas(), "giro " + g);
            assertEquals(1, exame.residencias());
            assertEquals(Set.of(Moradias.Motivo.SEM_TETO), Set.copyOf(vistoria(p, false).recusadas().values()));
        }
    }

    private static Moradias.Exame vistoria(ProjetoHut p, boolean comPorta) {
        var blocos = new HashMap<Moradias.Ponto, Material>();
        var portas = new HashMap<Moradias.Ponto, Moradias.Ponto>();
        for (var peca : p.pecas()) {
            boolean porta = peca.material().name().endsWith("_DOOR");
            if (porta && !comPorta) continue;
            var base = new Moradias.Ponto(peca.local().x(), peca.local().y(), peca.local().z());
            for (var parte : peca.partes()) {
                var q = new Moradias.Ponto(parte.local().x(), parte.local().y(), parte.local().z());
                blocos.put(q, peca.material());
                if (porta) portas.put(q, base);
            }
        }
        var cabeca = p.ponto(-1, 0, 4);
        var pe = p.ponto(-1, 0, 3);
        var cama = new Moradias.Cama(new Moradias.Ponto(cabeca.x(), cabeca.y(), cabeca.z()), new Moradias.Ponto(pe.x(), pe.y(), pe.z()));
        return Moradias.vistoriar(List.of(cama), q -> {
            if (q.equals(cama.cabeceira()) || q.equals(cama.peseira())) return new Moradias.Celula(false, false, false, false);
            if (q.y() < p.y()) return new Moradias.Celula(false, false, true, true);
            Material m = blocos.get(q);
            if (m == null) return new Moradias.Celula(true, false, false, false);
            boolean vazado = m.name().endsWith("_FENCE") || m.name().endsWith("_DOOR");
            return new Moradias.Celula(false, false, !vazado, !vazado);
        }, portas, 2, false);
    }

    @Test void soOPostoAgricolaFicaSemPlanta() {
        for (Hut.Tipo tipo : Hut.Tipo.values()) assertEquals(tipo != Hut.Tipo.AGRICULTOR, ProjetoHut.temPlanta(tipo));
        assertThrows(IllegalArgumentException.class, () -> planta(Hut.Tipo.AGRICULTOR));
    }

    @Test void bosqueFicaAtrasDoPosto() {
        var p = planta(Hut.Tipo.LENHADOR).girar();
        assertEquals(Area.entre(-22, 70, -29, -8, 85, -15), p.area());
        assertTrue(p.pecas().stream().allMatch(b -> b.local().x() >= -14));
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
        Files.writeString(arquivo, "obra-1:\n  planta: 1\n");
        assertThrows(IOException.class, () -> OrdemHut.carregar(arquivo.toFile()));
        var p = planta(Hut.Tipo.SEDE);
        assertThrows(IllegalArgumentException.class, () -> new OrdemHut("obra-1", p, 0, -1));
        assertThrows(IllegalArgumentException.class, () -> new OrdemHut("obra-1", p, 0, p.pecas().size()).avancar());
    }
}
