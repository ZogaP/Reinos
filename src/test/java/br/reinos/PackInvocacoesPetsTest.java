package br.reinos;

import br.reinos.servico.Pets;
import br.reinos.servico.ServidorPack;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Valida 100% da cadeia items -> models/item -> textures/item para invocações e pets raciais. */
class PackInvocacoesPetsTest {
    private static final Path PACK = Path.of("src/main/resources/REINOS-pack.zip");
    private static final Path INVOCACOES = Path.of("src/main/resources/invocacoes.json");

    private static String lerTexto(ZipFile zip, String entrada) throws Exception {
        ZipEntry e = zip.getEntry(entrada);
        assertNotNull(e, "Entrada ausente no REINOS-pack.zip: " + entrada);
        return new String(zip.getInputStream(e).readAllBytes(), StandardCharsets.UTF_8);
    }

    private static void validarCadeiaItemModel(ZipFile zip, String chaveItem, String contexto) throws Exception {
        String itemPath = "assets/reinos/items/" + chaveItem + ".json";
        JsonObject itemJson = JsonParser.parseString(lerTexto(zip, itemPath)).getAsJsonObject();
        JsonObject modelDef = itemJson.getAsJsonObject("model");
        assertNotNull(modelDef, contexto + ": campo 'model' ausente em " + itemPath);
        assertEquals("minecraft:model", modelDef.get("type").getAsString(), contexto + ": tipo inválido em " + itemPath);

        String modelRef = modelDef.get("model").getAsString();
        assertTrue(modelRef.startsWith("reinos:item/"), contexto + ": modelo deve ficar em reinos:item/... (atual: " + modelRef + ")");

        String modelRel = modelRef.substring("reinos:".length());
        String modelPath = "assets/reinos/models/" + modelRel + ".json";
        JsonObject modelJson = JsonParser.parseString(lerTexto(zip, modelPath)).getAsJsonObject();

        JsonObject textures = modelJson.getAsJsonObject("textures");
        assertNotNull(textures, contexto + ": 'textures' ausente em " + modelPath);
        assertFalse(textures.isEmpty(), contexto + ": 'textures' vazio em " + modelPath);

        for (Map.Entry<String, JsonElement> te : textures.entrySet()) {
            String texRef = te.getValue().getAsString();
            assertTrue(texRef.startsWith("reinos:item/"), contexto + ": textura fora do atlas items em " + modelPath + " -> " + texRef);
            String texPath = "assets/reinos/textures/" + texRef.substring("reinos:".length()) + ".png";
            ZipEntry texEntry = zip.getEntry(texPath);
            assertNotNull(texEntry, contexto + ": textura ausente no pack -> " + texPath);
            byte[] png = zip.getInputStream(texEntry).readAllBytes();
            assertNotNull(ImageIO.read(new ByteArrayInputStream(png)), contexto + ": PNG inválido -> " + texPath);
        }

        JsonArray elements = modelJson.getAsJsonArray("elements");
        assertNotNull(elements, contexto + ": 'elements' ausente em " + modelPath);
        assertFalse(elements.isEmpty(), contexto + ": 'elements' vazio em " + modelPath);

        for (JsonElement el : elements) {
            JsonObject cubo = el.getAsJsonObject();
            for (String bound : List.of("from", "to")) {
                JsonArray coords = cubo.getAsJsonArray(bound);
                assertEquals(3, coords.size(), contexto + ": " + bound + " inválido em " + modelPath);
                for (JsonElement c : coords) {
                    double v = c.getAsDouble();
                    assertTrue(v >= -16.0 && v <= 32.0, contexto + ": coordenada fora de [-16,32] em " + modelPath + ": " + v);
                }
            }
            JsonObject faces = cubo.getAsJsonObject("faces");
            assertNotNull(faces, contexto + ": 'faces' ausente em " + modelPath);
            for (Map.Entry<String, JsonElement> fe : faces.entrySet()) {
                String ref = fe.getValue().getAsJsonObject().get("texture").getAsString();
                assertTrue(ref.startsWith("#"), contexto + ": textura de face deve usar #chave em " + modelPath);
                String chaveTex = ref.substring(1);
                assertTrue(textures.has(chaveTex), contexto + ": textura #" + chaveTex + " não declarada em " + modelPath);
            }
        }
    }

    @Test
    void todasInvocacoesTemItemModeloETexturaValidosNoPack() throws Exception {
        JsonObject root = JsonParser.parseString(Files.readString(INVOCACOES, StandardCharsets.UTF_8)).getAsJsonObject();
        List<String> mobsEsperados = List.of("HORSE", "WOLF", "SKELETON", "ZOMBIE", "BEE", "SNOW_GOLEM");

        int totalOssos = 0;
        try (ZipFile zip = new ZipFile(PACK.toFile())) {
            for (String mob : mobsEsperados) {
                JsonArray partes = root.getAsJsonArray(mob);
                assertNotNull(partes, "Mob ausente em invocacoes.json: " + mob);
                assertFalse(partes.isEmpty(), "Mob sem ossos em invocacoes.json: " + mob);

                for (JsonElement el : partes) {
                    String modelo = el.getAsJsonObject().get("modelo").getAsString();
                    validarCadeiaItemModel(zip, modelo, "Invocação " + mob + " (" + modelo + ")");
                    totalOssos++;
                }
            }
        }
        assertEquals(35, totalOssos, "Total de ossos das 6 invocações");
    }

    @Test
    void todosPetsRaciaisTemItemModeloETexturaValidosNoPack() throws Exception {
        Pets.TipoPet[] pets = Pets.TipoPet.values();
        assertEquals(20, pets.length, "Total de mascotes raciais");

        try (ZipFile zip = new ZipFile(PACK.toFile())) {
            for (Pets.TipoPet pet : pets) {
                String chave = "pets/" + pet.name().toLowerCase(Locale.ROOT);
                validarCadeiaItemModel(zip, chave, "Pet " + pet.name());
            }
        }
    }

    @Test
    void servidorPackCalculaSha1ValidoParaPackAtualizado() throws Exception {
        byte[] bytes = Files.readAllBytes(PACK);
        String sha1 = ServidorPack.sha1(bytes);
        assertTrue(sha1.matches("[0-9a-f]{40}"), "SHA-1 deve ter 40 dígitos hexadecimais minúsculos: " + sha1);
    }

    @Test
    void texturasDeInvocacoesSaoAtlas64x64ComUvsPorFace() throws Exception {
        try (ZipFile zip = new ZipFile(PACK.toFile())) {
            for (String mob : List.of("wolf", "bee", "horse", "skeleton", "zombie", "snow_golem")) {
                ZipEntry pngEntry = zip.getEntry("assets/reinos/textures/item/invocados/" + mob + ".png");
                assertNotNull(pngEntry, "Falta textura de invocação: " + mob);
                var img = ImageIO.read(new ByteArrayInputStream(zip.getInputStream(pngEntry).readAllBytes()));
                assertNotNull(img, "PNG inválido: " + mob);
                assertEquals(64, img.getWidth(), mob + ": largura deve ser 64px (atlas de tiles)");
                assertEquals(64, img.getHeight(), mob + ": altura deve ser 64px (atlas de tiles)");
            }

            // Verifica que cabeça do lobo e corpo da abelha usam UVs diferenciadas (frente != lado/topo)
            JsonObject wolfHead = JsonParser.parseString(lerTexto(zip, "assets/reinos/models/item/invocados/wolf_cabeca.json")).getAsJsonObject();
            JsonObject wolfFaces = wolfHead.getAsJsonArray("elements").get(0).getAsJsonObject().getAsJsonObject("faces");
            assertNotEquals(
                wolfFaces.getAsJsonObject("south").get("uv").toString(),
                wolfFaces.getAsJsonObject("east").get("uv").toString(),
                "Rosto do lobo (south) deve ter UV própria diferente da lateral (east)"
            );

            JsonObject beeBody = JsonParser.parseString(lerTexto(zip, "assets/reinos/models/item/invocados/bee_corpo.json")).getAsJsonObject();
            JsonObject beeFaces = beeBody.getAsJsonArray("elements").get(0).getAsJsonObject().getAsJsonObject("faces");
            assertNotEquals(
                beeFaces.getAsJsonObject("south").get("uv").toString(),
                beeFaces.getAsJsonObject("east").get("uv").toString(),
                "Rosto da abelha (south) deve ter UV própria diferente das listras laterais (east)"
            );
        }
    }
}
