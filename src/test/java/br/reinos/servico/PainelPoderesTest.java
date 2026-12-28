package br.reinos.servico;

import static org.junit.jupiter.api.Assertions.*;

import br.reinos.modelo.Classe;
import br.reinos.modelo.Raca;
import br.reinos.regras.LinhaPainel;
import br.reinos.servico.PainelPoderes.Recarga;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;

class PainelPoderesTest {
    private static final List<LinhaPainel.Poder> PRONTO = List.of(new LinhaPainel.Poder('\ue103', 0, 0, 0));

    @Test
    void recargaContaOsSegundosParaCimaEEsvazia() {
        Recarga r = Recarga.acompanhar(null, 51_000L, 1_000L);
        assertEquals(50, r.segundos(1_000L));
        assertEquals(50, r.segundos(1_001L));
        assertEquals(1, r.segundos(50_999L));
        assertEquals(0, r.segundos(51_000L));
        assertEquals(7, r.sombra(1_000L));
        assertEquals(4, r.sombra(26_000L));
        assertEquals(0, r.sombra(50_999L));
        assertNull(Recarga.acompanhar(r, 51_000L, 51_000L));
    }

    @Test
    void recargaAdiantadaMantemADuracaoENovaRecomeca() {
        Recarga r = Recarga.acompanhar(null, 40_000L, 0L);
        Recarga adiantada = Recarga.acompanhar(r, 20_000L, 10_000L);
        assertEquals(10, adiantada.segundos(10_000L));
        assertEquals(2, adiantada.sombra(10_000L));
        assertEquals(7, Recarga.acompanhar(adiantada, 90_000L, 30_000L).sombra(30_000L));
        assertNull(Recarga.acompanhar(adiantada, 0L, 10_000L));
    }

    @Test
    void apareceComArmaCombateOuRecarga() {
        assertFalse(PainelPoderes.mostrar(false, false, false));
        assertTrue(PainelPoderes.mostrar(true, false, false));
        assertTrue(PainelPoderes.mostrar(false, true, false));
        assertTrue(PainelPoderes.mostrar(false, false, true));
    }

    @Test
    void todaCombinacaoTemIconesENaoSobraNenhum() {
        for (Raca r : Raca.values()) for (Classe c : Classe.values()) assertTrue(PainelPoderes.completo(r, c), r + " + " + c + " sem ícone");
        Set<String> validas = new HashSet<>();
        for (Raca r : Raca.values()) validas.add(PainelPoderes.chave(r));
        for (Classe c : Classe.values()) for (int n = 1; n <= 3; n++) validas.add(PainelPoderes.chave(c, n));
        assertDoesNotThrow(() -> {
            for (String k : JsonParser.parseString(Files.readString(Path.of("src/main/resources/painel_poderes.json"))).getAsJsonObject().keySet())
                assertTrue(validas.contains(k), "ícone sem poder correspondente: " + k);
        });
    }

    @Test
    void iconesSaoTodosDiferentes() throws Exception {
        Set<String> vistos = new HashSet<>();
        try (var arquivos = Files.list(Path.of("arte/painel-poderes/icones"))) {
            for (Path f : arquivos.toList()) {
                var im = javax.imageio.ImageIO.read(f.toFile());
                assertTrue(vistos.add(java.util.Arrays.toString(im.getRGB(0, 0, 16, 16, null, 0, 16))), f + " repete outro ícone");
            }
        }
    }

    @Test
    void segundoUsoApareceProntoDuranteARecarga() {
        assertEquals(new LinhaPainel.Poder('\ue103', 0, 0, 0), new LinhaPainel.Poder('\ue103', 0, 58, 7).pronto());
    }

    @Test
    void avisoRepetidoNaoApagaOPainelEExpiraSozinho() {
        Component aviso = Component.text("Em combate: 12s");
        BarraAcao.Linha l = BarraAcao.Linha.VAZIA.comPoderes(PRONTO, false).comAviso(aviso, 1_000L);
        Component junto = l.texto(1_000L);
        assertEquals(LinhaPainel.montar(aviso, PRONTO, false), junto);
        assertTrue(l.precisaEnviar(junto, 1_000L));
        l = l.enviada(junto, 1_000L).comPoderes(PRONTO, false);
        assertFalse(l.precisaEnviar(l.texto(1_250L), 1_250L));
        assertTrue(l.precisaEnviar(l.texto(2_500L), 2_500L), "a linha esmaece aos 2 s: precisa renovar antes");
        assertEquals(LinhaPainel.montar(Component.empty(), PRONTO, false), l.texto(1_000L + BarraAcao.AVISO_MS));
    }

    @Test
    void semPainelOAvisoSaiUmaVezEOPainelQueSomeLimpaALinha() {
        Component aviso = Component.text("Baú trancado");
        BarraAcao.Linha l = BarraAcao.Linha.VAZIA.comAviso(aviso, 0L);
        assertSame(aviso, l.texto(0L));
        l = l.enviada(aviso, 0L).comPoderes(List.of(), false);
        assertFalse(l.precisaEnviar(l.texto(10_000L), 10_000L));
        l = l.comPoderes(PRONTO, false).enviada(Component.text("painel"), 10_000L).comPoderes(List.of(), false);
        assertTrue(l.precisaEnviar(l.texto(10_250L), 10_250L));
        assertEquals(Component.empty(), l.texto(10_250L));
    }

    /** Um envio direto apagaria o painel de poderes até o próximo reenvio. */
    @Test
    void ninguemEscreveNaBarraDeAcaoPorFora() throws Exception {
        Set<String> donos = Set.of("BarraAcao.java", "Avisos.java");
        for (Path raiz : List.of(Path.of("src/main/java"), Path.of("mundo/src/main/java"))) {
            try (var arquivos = Files.walk(raiz)) {
                for (Path f : arquivos.filter(a -> a.toString().endsWith(".java")).toList())
                    assertTrue(donos.contains(f.getFileName().toString()) || !Files.readString(f).contains(".sendActionBar("), f + " deve usar BarraAcao.enviar ou Avisos.enviar");
            }
        }
    }
}
