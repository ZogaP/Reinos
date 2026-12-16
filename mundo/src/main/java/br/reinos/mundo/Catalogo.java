package br.reinos.mundo;

import com.google.gson.*;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Dados gerados por ferramentas/gerar.py (catalogo.json dentro do .jar). */
public final class Catalogo {
    public final Map<String, JsonObject> criaturas = new LinkedHashMap<>();
    public final Map<String, JsonObject> biomas = new LinkedHashMap<>();
    public final Map<String, JsonObject> itens = new LinkedHashMap<>();
    public final Map<String, JsonObject> plantas = new LinkedHashMap<>();
    public final Map<String, JsonObject> receitas = new LinkedHashMap<>();
    public final List<JsonObject> creditos = new ArrayList<>();

    public Catalogo(MundoPlugin p) {
        try (var in = new InputStreamReader(Objects.requireNonNull(p.getResource("catalogo.json")), StandardCharsets.UTF_8)) {
            JsonObject raiz = JsonParser.parseReader(in).getAsJsonObject();
            ler(raiz, "criaturas", criaturas); ler(raiz, "biomas", biomas); ler(raiz, "itens", itens);
            ler(raiz, "plantas", plantas); ler(raiz, "receitas", receitas);
            if (raiz.has("creditos")) for (JsonElement e : raiz.getAsJsonArray("creditos")) creditos.add(e.getAsJsonObject());
        } catch (Exception e) {
            throw new IllegalStateException("catalogo.json inválido", e);
        }
    }

    private static void ler(JsonObject raiz, String chave, Map<String, JsonObject> m) {
        for (var e : raiz.getAsJsonObject(chave).entrySet()) m.put(e.getKey(), e.getValue().getAsJsonObject());
    }

    public static String txt(JsonObject o, String k, String padrao) { return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : padrao; }
    public static double num(JsonObject o, String k, double padrao) { return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsDouble() : padrao; }
    public static List<String> lista(JsonObject o, String k) {
        List<String> r = new ArrayList<>();
        if (o.has(k) && o.get(k).isJsonArray()) for (JsonElement e : o.getAsJsonArray(k)) r.add(e.getAsString());
        return r;
    }
}
