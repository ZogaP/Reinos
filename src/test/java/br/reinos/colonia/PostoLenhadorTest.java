package br.reinos.colonia;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import org.junit.jupiter.api.Test;

class PostoLenhadorTest {
    private final Area area = Area.entre(0, 60, 0, 15, 70, 15);
    private final PostoLenhador livre = new PostoLenhador("reino", "world", area, null);

    @Test void contratacaoPreservaDadosEDemissaoLiberaVaga() {
        var ocupado = livre.contratar(128);
        assertNull(livre.indiceCidadao());
        assertEquals(128, ocupado.indiceCidadao());
        assertThrows(IllegalStateException.class, () -> ocupado.contratar(4));
        assertNull(ocupado.demitir().indiceCidadao());
        assertThrows(IllegalArgumentException.class, () -> livre.contratar(-1));
    }

    @Test void apenasOCidadaoContratadoDoReinoNoMundoPodeTrabalhar() {
        var posto = livre.contratar(128);
        assertTrue(posto.permiteColeta("reino", "world", 128, 0, 60, 0, List.of()));
        assertFalse(posto.permiteColeta("outro", "world", 128, 0, 60, 0, List.of()));
        assertFalse(posto.permiteColeta("reino", "nether", 128, 0, 60, 0, List.of()));
        assertFalse(posto.permiteColeta("reino", "world", 129, 0, 60, 0, List.of()));
        assertFalse(livre.permiteColeta("reino", "world", 128, 0, 60, 0, List.of()));
    }

    @Test void recusaArvoreForaDaAreaOuEmZonaProibida() {
        var posto = livre.contratar(1);
        Area jardim = Area.entre(2, 60, 2, 4, 70, 4);
        assertTrue(posto.permiteColeta("reino", "world", 1, 1, 60, 1, List.of(jardim)));
        assertFalse(posto.permiteColeta("reino", "world", 1, 2, 60, 2, List.of(jardim)));
        assertFalse(posto.permiteColeta("reino", "world", 1, 16, 60, 1, List.of(jardim)));
    }

    @Test void recusaReinoEMundoVazios() {
        assertThrows(IllegalArgumentException.class, () -> new PostoLenhador("", "world", area, null));
        assertThrows(IllegalArgumentException.class, () -> new PostoLenhador("reino", "", area, null));
    }
}
