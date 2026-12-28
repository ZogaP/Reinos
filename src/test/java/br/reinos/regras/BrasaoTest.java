package br.reinos.regras;

import br.reinos.modelo.Raca;
import java.nio.file.Path;
import java.util.*;
import java.util.zip.ZipFile;
import org.bukkit.DyeColor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BrasaoTest {
    @Test
    void cadaRacaTemUmBrasaoProprioELegivel() {
        assertEquals(Raca.values().length, Brasao.SIMBOLOS.size());
        Set<Brasao> todos = new HashSet<>();
        for (Raca r : Raca.values()) {
            Brasao b = Brasao.daRaca(r.ordinal());
            assertNull(b.problema(), r.name());
            assertFalse(b.poucoContraste(), r + " com símbolo apagado");
            assertTrue(todos.add(b), r.name());
            assertEquals(Optional.of(b), Brasao.ler(b.texto()));
        }
    }

    @Test
    void textoRuimNaoViraBrasao() {
        for (String t : new String[]{"", "coroa", "coroa;BLUE", "coroa;BLUE;BLUE", "coroa;BLUE;AZUL", "dente;BLUE;RED", "coroa;BLUE;RED;x"}) assertTrue(Brasao.ler(t).isEmpty(), t);
        assertTrue(Brasao.ler(null).isEmpty());
        assertNotNull(new Brasao("coroa", DyeColor.RED, DyeColor.RED).problema());
        assertThrows(IllegalArgumentException.class, () -> new Brasao("dente", DyeColor.RED, DyeColor.BLUE));
    }

    @Test
    void packTemTodosOsSimbolos() throws Exception {
        try (ZipFile z = new ZipFile(Path.of("src/main/resources/REINOS-pack.zip").toFile())) {
            for (String s : Brasao.SIMBOLOS)
                for (String n : List.of("items/brasoes/" + s + ".json", "models/item/brasoes/" + s + ".json", "textures/item/brasoes/" + s + ".png")) assertNotNull(z.getEntry("assets/reinos/" + n), n);
        }
    }
}
