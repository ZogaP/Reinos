package br.reinos;

import br.reinos.modelo.Raca;
import br.reinos.servico.AcessoriosRaciais;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AcessoriosRaciaisTest {
    private static final Path PACK = Path.of("src/main/resources/REINOS-pack.zip");

    @Test
    void todaRacaComAcessorioTemDefinicaoCustoTematicoEModeloNoPack() throws Exception {
        int comAcessorio = 0;
        int semAcessorio = 0;

        try (ZipFile zip = new ZipFile(PACK.toFile())) {
            for (Raca r : Raca.values()) {
                AcessoriosRaciais.Definicao def = AcessoriosRaciais.definicao(r);
                if (r.acessorio != null) {
                    comAcessorio++;
                    assertTrue(AcessoriosRaciais.possuiAcessorioHerdado(r), r + " deveria possuir acessório herdado");
                    assertNotNull(def, "Falta definição de custo para " + r);
                    assertEquals(r.acessorio, def.chaveAcessorio(), "Chave divergente para " + r);
                    assertFalse(def.nomeExibicao().isBlank(), "Nome de exibição vazio para " + r);
                    assertFalse(def.custo().isEmpty(), "Custo vazio para " + r);
                    for (AcessoriosRaciais.Ingrediente ing : def.custo()) {
                        assertNotNull(ing.material(), "Material nulo em " + r);
                        assertNotEquals(org.bukkit.Material.AIR, ing.material(), "Material não pode ser AIR em " + r);
                        assertTrue(ing.quantidade() > 0, "Quantidade deve ser > 0 em " + r);
                        assertFalse(ing.nome().isBlank(), "Nome do ingrediente vazio em " + r);
                    }
                    assertNotNull(
                        zip.getEntry("assets/reinos/items/acessorios/" + r.acessorio + ".json"),
                        "Modelo de acessório ausente no pack para " + r + ": " + r.acessorio
                    );
                } else {
                    semAcessorio++;
                    assertFalse(AcessoriosRaciais.possuiAcessorioHerdado(r), r + " não deveria possuir acessório herdado");
                    assertNull(def, r + " não deveria ter definição de custo");
                }
            }
        }

        assertEquals(14, comAcessorio, "14 raças possuem acessório herdado");
        assertEquals(6, semAcessorio, "6 raças não possuem acessório herdado");
        assertEquals(20, comAcessorio + semAcessorio, "Total de 20 raças");
    }

    @Test
    void tabCompleteSugereInfoERecuperar() {
        AcessoriosRaciais cmd = new AcessoriosRaciais(null);
        assertEquals(List.of("info", "recuperar"), cmd.onTabComplete(null, null, "acessorio", new String[]{""}));
        assertEquals(List.of("recuperar"), cmd.onTabComplete(null, null, "acessorio", new String[]{"rec"}));
        assertEquals(List.of("info"), cmd.onTabComplete(null, null, "acessorio", new String[]{"in"}));
        assertEquals(List.of(), cmd.onTabComplete(null, null, "acessorio", new String[]{"info", ""}));
    }
}
