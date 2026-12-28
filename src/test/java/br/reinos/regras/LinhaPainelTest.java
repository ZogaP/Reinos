package br.reinos.regras;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class LinhaPainelTest {
    private static final Map<Integer, Integer> AVANCO = new HashMap<>();
    private static final List<LinhaPainel.Poder> QUATRO = List.of(
        new LinhaPainel.Poder('\ue103', 0, 0, 0), new LinhaPainel.Poder('\ue100', 1, 0, 0),
        new LinhaPainel.Poder('\ue101', 2, 12, 3), new LinhaPainel.Poder('\ue102', 3, 138, 7));

    /** Mede a fonte do pack como o cliente faz: última coluna pintada + 1. */
    @BeforeAll
    static void lerFonteDoPack() throws Exception {
        try (ZipFile z = new ZipFile(Path.of("src/main/resources/REINOS-pack.zip").toFile())) {
            String fonte = new String(z.getInputStream(z.getEntry("assets/reinos/font/poderes.json")).readAllBytes(), StandardCharsets.UTF_8);
            for (var e : JsonParser.parseString(fonte).getAsJsonObject().getAsJsonArray("providers")) {
                JsonObject o = e.getAsJsonObject();
                if (o.get("type").getAsString().equals("space")) {
                    o.getAsJsonObject("advances").entrySet().forEach(a -> AVANCO.put(a.getKey().codePointAt(0), a.getValue().getAsInt()));
                    continue;
                }
                BufferedImage im = ImageIO.read(z.getInputStream(z.getEntry("assets/reinos/textures/" + o.get("file").getAsString().substring(7))));
                String chars = o.getAsJsonArray("chars").get(0).getAsString();
                int w = im.getWidth() / chars.length();
                assertEquals(im.getHeight(), o.get("height").getAsInt());
                for (int i = 0; i < chars.length(); i++) {
                    int usado = 0;
                    for (int x = 0; x < w; x++) for (int y = 0; y < im.getHeight(); y++) if (im.getRGB(i * w + x, y) >>> 24 != 0) usado = x + 1;
                    AVANCO.put((int) chars.charAt(i), usado + 1);
                }
            }
        }
    }

    private record Glifo(int c, int x) {}

    /** Anda pela linha como o cliente e devolve onde cada glifo do painel cai em relação ao centro da tela. */
    private static List<Glifo> posicoes(Component linha, int[] total) {
        List<Glifo> l = new java.util.ArrayList<>();
        int[] x = {0};
        andar(linha, false, x, l);
        total[0] = x[0];
        return l.stream().map(g -> new Glifo(g.c(), g.x() - x[0] / 2)).toList();
    }

    private static void andar(Component c, boolean painel, int[] x, List<Glifo> l) {
        boolean p = c.font() == null ? painel : c.font().equals(LinhaPainel.FONTE);
        if (c instanceof TextComponent t && !t.content().isEmpty()) {
            if (!p) x[0] += LinhaPainel.largura(Component.text(t.content()));
            else t.content().codePoints().forEach(ch -> {
                assertTrue(AVANCO.containsKey(ch), "fora da fonte: " + Integer.toHexString(ch));
                if (ch < 0xF800) l.add(new Glifo(ch, x[0]));
                x[0] += AVANCO.get(ch);
            });
        }
        for (Component f : c.children()) andar(f, p, x, l);
    }

    @Test
    void medeTextoComoOJogo() {
        assertEquals(0, LinhaPainel.largura(Component.empty()));
        assertEquals(6 + 2 + 4, LinhaPainel.largura(Component.text("Ai ")));
        assertEquals(6 + 6, LinhaPainel.largura(Component.text("ãç")));
        assertEquals(7 + 6, LinhaPainel.largura(Component.text("A", NamedTextColor.RED, TextDecoration.BOLD).append(Component.text("A").decoration(TextDecoration.BOLD, false))));
    }

    @Test
    void espacoSomaExatamenteOsPixels() {
        for (int px : new int[]{0, 1, -1, 95, -169, 640, -1000}) {
            assertEquals(px, LinhaPainel.espaco(px).chars().map(AVANCO::get).sum(), "espaço de " + px);
        }
    }

    @Test
    void painelNaoMudaALarguraDaLinhaNemSaiDoLugarComAviso() {
        int[] total = new int[1];
        List<Glifo> sozinho = posicoes(LinhaPainel.montar(Component.empty(), QUATRO, false), total);
        assertEquals(0, total[0]);
        assertEquals(new Glifo(0xE000, LinhaPainel.LADO), sozinho.get(0));
        for (String s : List.of("i", "Em combate", "⚔ Em combate: 12s — não desconecte!", "x".repeat(90))) {
            Component aviso = Component.text(s, NamedTextColor.RED);
            assertEquals(sozinho, posicoes(LinhaPainel.montar(aviso, QUATRO, false), total), s);
            assertEquals(LinhaPainel.largura(aviso), total[0], s);
        }
    }

    @Test
    void quadradosSeguemEmFilaEOsNumerosFicamDentro() {
        List<Glifo> l = posicoes(LinhaPainel.montar(Component.empty(), QUATRO, false), new int[1]);
        List<Integer> quadros = l.stream().filter(g -> g.c() == 0xE000 || g.c() == 0xE001).map(Glifo::x).toList();
        assertEquals(List.of(95, 113, 131, 149), quadros);
        for (Glifo g : l) if (g.c() >= 0xE020 && g.c() < 0xE02A) assertTrue(quadros.stream().anyMatch(q -> g.x() >= q + 1 && g.x() + 5 <= q + 19), "número fora do quadrado: " + g);
        assertEquals(4, l.stream().filter(g -> g.c() >= 0xE030 && g.c() <= 0xE033).count());
    }

    @Test
    void canhotoVeOPainelDoOutroLadoDaBarra() {
        List<Glifo> l = posicoes(LinhaPainel.montar(Component.text("aviso"), QUATRO, true), new int[1]);
        int fim = l.stream().filter(g -> g.c() == 0xE001).mapToInt(Glifo::x).max().orElseThrow() + 20;
        assertEquals(-LinhaPainel.LADO, fim);
    }

    @Test
    void passivoNaoMostraTecla() {
        List<Glifo> l = posicoes(LinhaPainel.montar(Component.empty(), List.of(new LinhaPainel.Poder('\ue103', -1, 0, 0)), false), new int[1]);
        assertEquals(List.of(0xE000, 0xE103), l.stream().map(Glifo::c).toList());
    }

    @Test
    void semPoderesOAvisoPassaIntacto() {
        Component aviso = Component.text("Território protegido", NamedTextColor.RED);
        assertSame(aviso, LinhaPainel.montar(aviso, List.of(), false));
    }
}
