package br.reinos;

import com.google.gson.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Todo móvel do Mundo tem um item do jogo por baixo. Quem não tem o pack vê esse item. */
class ReservaTest {
    private static JsonObject json(ZipFile z, String nome) throws Exception { return JsonParser.parseString(PackTest.ler(z, nome)).getAsJsonObject(); }

    @Test
    void todoMovelTemReservaEOPackSabeTrocar() throws Exception {
        JsonObject itens = JsonParser.parseString(Files.readString(Path.of("mundo/src/main/resources/catalogo.json"), StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("itens");
        JsonObject vanilla = JsonParser.parseString(Files.readString(Path.of("mundo/ferramentas/itens-vanilla-26.3.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        try (ZipFile z = new ZipFile("mundo/src/main/resources/mundo-pack.zip"); ZipFile reinos = new ZipFile(PackTest.PACK.toFile())) {
            Map<String, Map<String, JsonElement>> casos = new HashMap<>();
            for (String item : vanilla.keySet()) {
                String arquivo = "assets/minecraft/items/" + item + ".json";
                JsonObject modelo = json(z, arquivo).getAsJsonObject("model");
                assertNull(reinos.getEntry(arquivo), "os dois packs disputam " + item);
                assertEquals("minecraft:custom_model_data", modelo.get("property").getAsString());
                assertEquals(vanilla.getAsJsonObject(item).get("model"), modelo.get("fallback"), item + " comum mudou de aparência");
                Map<String, JsonElement> m = new HashMap<>();
                for (JsonElement c : modelo.getAsJsonArray("cases")) assertNull(m.put(c.getAsJsonObject().get("when").getAsString(), c.getAsJsonObject().get("model")), "caso repetido em " + item);
                casos.put(item, m);
            }
            int moveis = 0;
            for (var e : itens.entrySet()) {
                JsonObject d = e.getValue().getAsJsonObject();
                if (!"movel".equals(d.get("tipo").getAsString())) continue;
                moveis++;
                String modelo = d.has("modelo") ? "movel/" + d.get("modelo").getAsString() : e.getKey();
                String noMundo = "reinos_mundo:movel/" + (d.has("modelo") ? d.get("modelo").getAsString() : e.getKey());
                assertEquals(json(z, "assets/reinos_mundo/items/" + modelo + ".json").get("model"), casos.get(d.get("reserva").getAsString().toLowerCase(Locale.ROOT)).get(noMundo), e.getKey() + " no mundo");
                assertEquals(json(z, "assets/reinos_mundo/items/" + e.getKey() + ".json").get("model"), casos.get("paper").get("reinos_mundo:" + e.getKey()), e.getKey() + " na mão");
            }
            assertEquals(86, moveis);
        }
    }
}
