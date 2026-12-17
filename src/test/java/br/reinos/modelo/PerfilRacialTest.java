package br.reinos.modelo;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PerfilRacialTest {
    @Test void todasAsRacasJogaveisPossuemPerfilSemAlterarOEnumPersistido() {
        for (Raca r : Raca.values()) {
            PerfilRacial perfil = PerfilRacial.de(r.name());
            assertNotNull(perfil.papel);
            assertFalse(perfil.estilo.isBlank());
            assertFalse(perfil.destaque.isBlank());
        }
        assertEquals(20, PerfilRacial.values().length);
        assertEquals("Gigante", PerfilRacial.de("MEIO_GIGANTE").nome);
        assertSame(PerfilRacial.de("MEIO_GIGANTE"), PerfilRacial.de("GIGANTE"));
    }

    @Test void catalogoNaoConfundePerfilComClasseNemAceitaRacaDesconhecida() {
        assertEquals(PerfilRacial.Papel.TANQUE, PerfilRacial.ARBOREO.papel);
        assertEquals(PerfilRacial.Papel.ASSASSINO, PerfilRacial.GOBLIN.papel);
        assertEquals(PerfilRacial.Papel.SUPORTE, PerfilRacial.FADA.papel);
        assertEquals(20, Arrays.stream(PerfilRacial.values()).map(p -> p.nome).distinct().count());
        assertThrows(IllegalArgumentException.class, () -> PerfilRacial.de("INEXISTENTE"));
    }

    @Test void textoLongoDoMenuPreservaTodasAsPalavrasESeusAcentos() {
        String texto = "Cura interrompida por dano; depende de vegetação natural e não impede um golpe fatal.";
        var linhas = PerfilRacial.quebrar(texto, 36);
        assertTrue(linhas.size() > 1);
        assertTrue(linhas.stream().allMatch(l -> l.length() <= 36));
        assertEquals(texto, String.join(" ", linhas));
        assertThrows(IllegalArgumentException.class, () -> PerfilRacial.quebrar(texto, 0));
    }
}
