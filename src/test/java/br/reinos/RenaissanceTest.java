package br.reinos;

import static org.junit.jupiter.api.Assertions.*;

import br.reinos.modelo.Raca;
import br.reinos.servico.Corpos;
import br.reinos.servico.Visuais;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** O que o código da coleção Renaissance pede aos packs precisa existir neles. */
class RenaissanceTest {
    private static final Path PACK = Path.of("src/main/resources/REINOS-pack.zip");
    private static final Path MUNDO = Path.of("mundo/src/main/resources/mundo-pack.zip");
    private static final List<String> OFICIOS = List.of("LENHADOR", "FAZENDEIRO", "MINERADOR", "CACADOR", "FERREIRO");

    private static String ler(ZipFile z, String nome) throws Exception {
        assertNotNull(z.getEntry(nome), "ausente no pack: " + nome);
        return new String(z.getInputStream(z.getEntry(nome)).readAllBytes(), StandardCharsets.UTF_8);
    }

    private static JsonObject json(Path p) throws Exception { return JsonParser.parseString(Files.readString(p)).getAsJsonObject(); }

    @Test
    void armasElficasTemModeloEPuxadaNosTresEstagios() throws Exception {
        try (ZipFile z = new ZipFile(PACK.toFile())) {
            for (int t = 1; t <= 3; t++) {
                String item = ler(z, "assets/reinos/items/armas/elfo_" + t + ".json");
                for (int i = 0; i < 3; i++) assertTrue(item.contains("elfo_" + t + "_puxando_" + i), "puxada " + i + " do estágio " + t);
            }
        }
    }

    @Test
    void todoVisualTemItemModeloEEquipamento() throws Exception {
        var visuais = Visuais.ler(json(Path.of("src/main/resources/visuais.json")));
        assertEquals(31, visuais.size());
        Set<String> grupos = Set.of("espada", "machado", "picareta", "lanca", "martelo", "escudo", "arco", "tridente", "elmo", "peitoral", "calcas", "botas");
        try (ZipFile z = new ZipFile(PACK.toFile())) {
            for (var v : visuais.values()) {
                assertTrue(grupos.contains(v.grupo()), v.id());
                assertTrue(ler(z, "assets/reinos/items/visual/" + v.id() + ".json").contains("reinos:item/visual/" + v.id()));
                boolean corpo = Set.of("peitoral", "calcas", "botas").contains(v.grupo());
                assertEquals(corpo, v.equipamento() != null, v.id());
                if (corpo) {
                    ler(z, "assets/reinos/equipment/" + v.equipamento() + ".json");
                    ler(z, "assets/reinos/textures/entity/equipment/humanoid/" + v.equipamento() + ".png");
                    ler(z, "assets/reinos/textures/entity/equipment/humanoid_leggings/" + v.equipamento() + ".png");
                }
            }
        }
    }

    @Test
    void todoCidadaoTemRoupaSemMudarORosto() throws Exception {
        try (ZipFile z = new ZipFile(PACK.toFile())) {
            for (Raca r : Raca.values()) for (int v = 0; v < 4; v++) for (boolean f : new boolean[]{true, false}) {
                String skin = Corpos.skinCidadao(r, f, v);
                BufferedImage base = ImageIO.read(z.getInputStream(z.getEntry("assets/reinos/textures/entity/raca/" + skin + ".png")));
                for (String o : OFICIOS) {
                    String t = Corpos.comRoupa(skin, o);
                    var e = z.getEntry("assets/reinos/textures/entity/" + t + ".png");
                    assertNotNull(e, t);
                    BufferedImage im = ImageIO.read(z.getInputStream(e));
                    assertEquals(base.getWidth(), im.getWidth(), t);
                    assertEquals(base.getHeight(), im.getHeight(), t);
                    int k = base.getWidth() / 64;
                    for (int x = 8 * k; x < 16 * k; x++) for (int y = 8 * k; y < 16 * k; y++) assertEquals(base.getRGB(x, y), im.getRGB(x, y), t + ": rosto alterado");
                }
            }
            for (String o : OFICIOS) ler(z, "assets/reinos/items/oficio/" + o.toLowerCase() + ".json");
        }
    }

    @Test
    void quemNaoTemRoupaMantemASkinDaRaca() {
        assertEquals("raca/reinos_orc_m_v01", Corpos.comRoupa("reinos_orc_m_v01", "COLETOR"));
        assertEquals("raca/reinos_orc_m_v01", Corpos.comRoupa("reinos_orc_m_v01", null));
        assertEquals("raca/reinos_rei_orc", Corpos.comRoupa("reinos_rei_orc", "LENHADOR"));
        assertEquals("oficio/reinos_elfo_sombrio_f_v04_ferreiro", Corpos.comRoupa("reinos_elfo_sombrio_f_v04", "FERREIRO"));
    }

    @Test
    void criaturasRenaissanceUsamPapeisQueOEsqueletoAnima() throws Exception {
        JsonObject criaturas = json(Path.of("mundo/src/main/resources/catalogo.json")).getAsJsonObject("criaturas");
        String esqueleto = Files.readString(Path.of("mundo/src/main/java/br/reinos/mundo/Esqueleto.java"));
        try (ZipFile z = new ZipFile(MUNDO.toFile())) {
            for (String k : List.of("javali", "caracol_musgo", "ent_guardiao", "rastejador_cristal")) {
                JsonObject d = criaturas.getAsJsonObject(k);
                assertEquals(k, d.get("rig").getAsString());
                ler(z, "assets/reinos_mundo/textures/rig/" + k + ".png");
                for (var o : d.getAsJsonArray("ossos")) {
                    String papel = o.getAsJsonObject().get("papel").getAsString();
                    assertTrue(esqueleto.contains("\"" + papel + "\""), k + ": papel " + papel);
                    ler(z, "assets/reinos_mundo/items/rig_" + k + "_" + o.getAsJsonObject().get("nome").getAsString() + ".json");
                }
            }
        }
    }
}
