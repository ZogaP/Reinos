package br.reinos.regras;

import br.reinos.servico.Pets;
import br.reinos.servico.Senado;
import br.reinos.servico.TorneioPesca;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SistemasExtrasTest {

    @Test
    void petsNiveisETiposFuncionam() {
        assertEquals(br.reinos.modelo.Raca.values().length, Pets.TipoPet.values().length);
        assertEquals(20, Pets.TipoPet.values().length);
        assertEquals(1, Pets.nivelDeXp(0));
        assertTrue(Pets.nivelDeXp(2000) >= 5);
        assertEquals(10, Pets.nivelDeXp(99999));
        for (br.reinos.modelo.Raca r : br.reinos.modelo.Raca.values()) {
            Pets.TipoPet t = Pets.TipoPet.daRaca(r);
            assertNotNull(t, "Falta mascote racial para " + r);
            assertEquals(t, Pets.TipoPet.porChave(t.chave));
            assertEquals(0, t.preco);
        }
    }

    @Test
    void torneioPescaRolaPesosERaridadesCorretamente() {
        TorneioPesca.Peixe comum = TorneioPesca.rolarPeixe(0.10, 0);
        assertEquals("Comum", comum.raridade());
        assertTrue(comum.pesoKg() >= 1.0 && comum.pesoKg() < 5.0);

        TorneioPesca.Peixe lend = TorneioPesca.rolarPeixe(0.99, 1);
        assertEquals("Lendário", lend.raridade());
        assertTrue(lend.pesoKg() >= 20.0);
    }

    @Test
    void senadoTemTodasAs4LeisGlobais() {
        assertEquals(4, Senado.LeiGlobal.values().length);
    }

    @Test
    void lockpickCursorEAlvoFuncionamCorretamente() {
        br.reinos.servico.Lockpick.Sessao s = new br.reinos.servico.Lockpick.Sessao(
                java.util.UUID.randomUUID(), "r1", "Valoria", null, 5, 3, 2);
        s.cursor = 2;
        assertFalse(s.noAlvo());
        s.avancarCursor();
        assertEquals(3, s.cursor);
        assertTrue(s.noAlvo());
        s.avancarCursor();
        assertEquals(4, s.cursor);
        assertTrue(s.noAlvo());
        s.avancarCursor();
        assertEquals(5, s.cursor);
        assertFalse(s.noAlvo());
    }

    @Test
    void madeiraSubmersaReconheceSoloMarinhoEOceano() {
        assertTrue(br.reinos.servico.MadeiraSubmersa.ehSoloMarinho(org.bukkit.Material.SAND));
        assertTrue(br.reinos.servico.MadeiraSubmersa.ehSoloMarinho(org.bukkit.Material.PRISMARINE));
        assertFalse(br.reinos.servico.MadeiraSubmersa.ehSoloMarinho(org.bukkit.Material.OAK_PLANKS));
        assertEquals("madeira", Regras.categoria("WARPED_STEM"));
    }

    @Test
    void portasRaciaisTemTresTamanhosParaCadaEscala() {
        assertEquals(3, br.reinos.servico.PortasRaciais.TipoPorta.values().length);
        assertEquals(1, br.reinos.servico.PortasRaciais.TipoPorta.FEERICA.alturaBlocos);
        assertEquals(0.75f, br.reinos.servico.PortasRaciais.TipoPorta.COMPACTA.escalaY, 1e-4f);
        assertEquals(2, br.reinos.servico.PortasRaciais.TipoPorta.GIGANTE.largura);
        assertEquals(3, br.reinos.servico.PortasRaciais.TipoPorta.GIGANTE.alturaBlocos);
    }
}
