package br.reinos;

import br.reinos.dados.Armazem;
import br.reinos.modelo.Dados;
import br.reinos.servico.Evolucao;
import br.reinos.servico.PortasRaciais;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

final class PortasCasasTest {

    @Test
    void portaFeericaContaComoCasaValida() {
        Dados.Reino r = new Dados.Reino("fadas", "Bosque Feérico");
        List<int[]> camas = List.of(new int[]{10, 64, 10});
        // Porta Feérica: 1x1 bloco no mesmo nível da cama
        List<Evolucao.PortaCustomizada> portas = List.of(new Evolucao.PortaCustomizada(13, 64, 10, 1, 1, 1, 0));
        List<int[]> portasDeCasa = new ArrayList<>();

        int casas = Evolucao.contarCasas(r, camas, portas, portasDeCasa);

        assertEquals(1, casas);
        assertEquals(1, portasDeCasa.size());
        assertArrayEquals(new int[]{13, 64, 10}, portasDeCasa.get(0));
    }

    @Test
    void portaCompactaContaComoCasaValida() {
        Dados.Reino r = new Dados.Reino("anoes", "Salão de Pedra");
        List<int[]> camas = List.of(new int[]{20, 64, 20});
        // Porta Compacta: 1x1,5 bloco (alturaBlocos = 2)
        List<Evolucao.PortaCustomizada> portas = List.of(new Evolucao.PortaCustomizada(25, 64, 22, 1, 2, 0, 1));
        List<int[]> portasDeCasa = new ArrayList<>();

        int casas = Evolucao.contarCasas(r, camas, portas, portasDeCasa);

        assertEquals(1, casas);
        assertEquals(1, portasDeCasa.size());
        assertArrayEquals(new int[]{25, 64, 22}, portasDeCasa.get(0));
    }

    @Test
    void portaoGiganteContaUmaUnicaVezECobreSegundaFolhaEAltura() {
        Dados.Reino r = new Dados.Reino("gigantes", "Fortaleza Alta");
        // Cama a 7 blocos da segunda folha (x=11 -> cx=18, distância 8 da âncora x=10 mas 7 da segunda folha) e 4 blocos acima do chão (y=64..66 + 3)
        List<int[]> camas = List.of(new int[]{18, 68, 10});
        // Portão Gigante: 2x3 blocos, face NORTH (lateral EAST = +1 em X)
        List<Evolucao.PortaCustomizada> portas = List.of(new Evolucao.PortaCustomizada(10, 64, 10, 2, 3, 1, 0));
        List<int[]> portasDeCasa = new ArrayList<>();

        int casas = Evolucao.contarCasas(r, camas, portas, portasDeCasa);

        assertEquals(1, casas, "Portão Gigante deve validar a casa sem duplicar contagem");
        assertEquals(1, portasDeCasa.size());
        assertArrayEquals(new int[]{10, 64, 10}, portasDeCasa.get(0));
    }

    @Test
    void camaLongeDaPortaFeericaNaoConta() {
        Dados.Reino r = new Dados.Reino("fadas", "Bosque Feérico");
        List<int[]> camas = List.of(
            new int[]{10, 64, 10}, // longe em X (dist 8)
            new int[]{20, 68, 20}  // longe em Y (dist 4 para porta 1x1 em y=64)
        );
        List<Evolucao.PortaCustomizada> portas = List.of(
            new Evolucao.PortaCustomizada(18, 64, 10, 1, 1, 1, 0),
            new Evolucao.PortaCustomizada(20, 64, 20, 1, 1, 1, 0)
        );
        List<int[]> portasDeCasa = new ArrayList<>();

        int casas = Evolucao.contarCasas(r, camas, portas, portasDeCasa);

        assertEquals(0, casas);
        assertTrue(portasDeCasa.isEmpty());
    }

    @Test
    void portaoGiganteNaMuralhaReconhecidoComoPortao() {
        Evolucao.PortaCustomizada portao = new Evolucao.PortaCustomizada(24, 64, 0, 2, 3, 0, 1);
        assertTrue(portao.naFaixaMuralha(0, 0, 24));
        assertFalse(portao.naFaixaMuralha(0, 0, 64));
    }

    @Test
    void casaPrivadaComPortaFeericaContaParaEvolucaoMasNaoParaCidadaos() {
        Dados.Reino r = new Dados.Reino("fadas", "Bosque Feérico");
        r.casasPrivadas.add("10,64,10,6");
        List<int[]> camas = List.of(new int[]{10, 64, 10});
        List<Evolucao.PortaCustomizada> portas = List.of(new Evolucao.PortaCustomizada(12, 64, 10, 1, 1, 1, 0));
        List<int[]> portasDeCasa = new ArrayList<>();

        int casas = Evolucao.contarCasas(r, camas, portas, portasDeCasa);

        assertEquals(1, casas);
        assertTrue(portasDeCasa.isEmpty());
    }

    @Test
    void casasComPortasRaciaisContamParaMoradiaELimiteDeCidadaos() {
        Dados.Reino r = new Dados.Reino("vila", "Vila Mista");
        List<int[]> camas = List.of(
            new int[]{10, 64, 10}, // Casa com Porta Feérica (1x1)
            new int[]{30, 64, 10}, // Casa com Porta Compacta (1x1.5)
            new int[]{50, 64, 10}  // Casa com Portão Gigante (2x3)
        );
        List<Evolucao.PortaCustomizada> portasRaciais = List.of(
            new Evolucao.PortaCustomizada(12, 64, 10, 1, 1, 1, 0),
            new Evolucao.PortaCustomizada(32, 64, 10, 1, 2, 0, 1),
            new Evolucao.PortaCustomizada(53, 64, 10, 2, 3, 1, 0)
        );

        int casasCidadaos = Evolucao.contarCasasParaCidadaos(r, camas, portasRaciais);
        assertEquals(3, casasCidadaos, "Todas as 3 casas com portas raciais devem contar para cidadãos");

        // Com cidadaos.exigir-casa=true e 5 cidadãos base, deve liberar exatamente 3 cidadãos físicos
        assertEquals(3, Evolucao.limiteCidadaosPorCasas(5, false, true, casasCidadaos));
        // Sem nenhuma casa e exigir-casa=true, fica em 0
        assertEquals(0, Evolucao.limiteCidadaosPorCasas(5, false, true, 0));
        // Com exigir-casa=false ou reino NPC, mantém os 5 cidadãos base
        assertEquals(5, Evolucao.limiteCidadaosPorCasas(5, false, false, 0));
        assertEquals(5, Evolucao.limiteCidadaosPorCasas(5, true, true, 0));
    }

    @Test
    void deteccaoDeBlocosDePassagemAutomaticaParaCidadaos() {
        // Portões de cerca de qualquer madeira abrem sempre
        assertTrue(PortasRaciais.ehBlocoPassagemAutomatica(Material.OAK_FENCE_GATE, true));
        assertTrue(PortasRaciais.ehBlocoPassagemAutomatica(Material.SPRUCE_FENCE_GATE, false));
        assertTrue(PortasRaciais.ehBlocoPassagemAutomatica(Material.BAMBOO_FENCE_GATE, true));

        // Alçapão usado como passagem (com piso sólido abaixo) abre; alçapão de chão sobre água/buraco NÃO abre
        assertTrue(PortasRaciais.ehBlocoPassagemAutomatica(Material.CHERRY_TRAPDOOR, true));
        assertTrue(PortasRaciais.ehBlocoPassagemAutomatica(Material.OAK_TRAPDOOR, true));
        assertFalse(PortasRaciais.ehBlocoPassagemAutomatica(Material.OAK_TRAPDOOR, false));

        // Alçapão de ferro (redstone) e blocos comuns não são abertos
        assertFalse(PortasRaciais.ehBlocoPassagemAutomatica(Material.IRON_TRAPDOOR, true));
        assertFalse(PortasRaciais.ehBlocoPassagemAutomatica(Material.STONE, true));
    }

    @Test
    void portaRacialNoAlcanceCobreFeericaCompactaESegundaFolhaGigante() {
        PortasRaciais.PortaInstancia feerica = new PortasRaciais.PortaInstancia(
            "w_10_64_10", PortasRaciais.TipoPorta.FEERICA, "world", 10, 64, 10, BlockFace.NORTH, false
        );
        assertTrue(PortasRaciais.portaRacialNoAlcance(10.5, 64.0, 12.2, feerica, PortasRaciais.ALCANCE_ABERTURA_AUTO));
        assertFalse(PortasRaciais.portaRacialNoAlcance(10.5, 64.0, 13.0, feerica, PortasRaciais.ALCANCE_ABERTURA_AUTO));
        assertFalse(PortasRaciais.portaRacialNoAlcance(10.5, 68.0, 10.5, feerica, PortasRaciais.ALCANCE_ABERTURA_AUTO));

        PortasRaciais.PortaInstancia compacta = new PortasRaciais.PortaInstancia(
            "w_20_64_20", PortasRaciais.TipoPorta.COMPACTA, "world", 20, 64, 20, BlockFace.EAST, false
        );
        assertTrue(PortasRaciais.portaRacialNoAlcance(22.0, 64.0, 20.5, compacta, PortasRaciais.ALCANCE_ABERTURA_AUTO));

        // Portão Gigante face NORTH -> segunda folha fica em x+1 (x=31, centro 31.5)
        PortasRaciais.PortaInstancia gigante = new PortasRaciais.PortaInstancia(
            "w_30_64_10", PortasRaciais.TipoPorta.GIGANTE, "world", 30, 64, 10, BlockFace.NORTH, false
        );
        // Distância de x=33.2 até âncora 30.5 é 2.7 (> 2.0), mas até a segunda folha 31.5 é 1.7 (<= 2.0)
        assertTrue(PortasRaciais.portaRacialNoAlcance(33.2, 64.0, 10.5, gigante, PortasRaciais.ALCANCE_ABERTURA_AUTO));
        assertFalse(PortasRaciais.portaRacialNoAlcance(34.0, 64.0, 10.5, gigante, PortasRaciais.ALCANCE_ABERTURA_AUTO));
    }

    @Test
    void aberturaEFechamentoAutomaticoRespeitamCasaPrivadaOcupacaoEDuplicata() {
        Dados.Reino r = new Dados.Reino("vila", "Vila");
        r.casasPrivadas.add("50,64,50,6");

        // Porta fechada em área comum -> abre; se já aberta, em casa privada ou já tocada no tick -> não abre
        assertTrue(PortasRaciais.deveAbrirAutomaticamente(false, Evolucao.dentroDeCasaPrivada(r, 10, 10), false));
        assertFalse(PortasRaciais.deveAbrirAutomaticamente(false, Evolucao.dentroDeCasaPrivada(r, 52, 50), false));
        assertFalse(PortasRaciais.deveAbrirAutomaticamente(true, false, false));
        assertFalse(PortasRaciais.deveAbrirAutomaticamente(false, false, true));

        // Fechamento automático após ~2,8s: aguarda antes, adia se alguém está no vão, fecha quando livre
        long abertaEm = 1_000_000L;
        long fecharApos = abertaEm + PortasRaciais.FECHAMENTO_AUTO_MS;
        assertEquals(PortasRaciais.AcaoFechamento.AGUARDAR, PortasRaciais.decidirFechamentoAutomatico(abertaEm + 1500L, fecharApos, false));
        assertEquals(PortasRaciais.AcaoFechamento.ADIAR, PortasRaciais.decidirFechamentoAutomatico(fecharApos + 50L, fecharApos, true));
        assertEquals(PortasRaciais.AcaoFechamento.FECHAR, PortasRaciais.decidirFechamentoAutomatico(fecharApos + 50L, fecharApos, false));
    }

    @Test
    void multiplosBairrosNomeadosValidamCasasEmQualquerBairroERespeitamPrivadas() {
        Dados.Reino r = new Dados.Reino("metropole", "Metrópole");
        r.bairrosCidadaos.put("norte", "10,64,10,8");
        r.bairrosCidadaos.put("sul", "60,64,60,8");
        r.casasPrivadas.add("14,64,10,2");

        List<int[]> camas = List.of(
            new int[]{10, 64, 10}, // dentro do bairro norte -> válida
            new int[]{62, 64, 58}, // dentro do bairro sul -> válida
            new int[]{35, 64, 35}, // fora de todos os bairros -> ignorada para cidadãos
            new int[]{14, 64, 10}  // dentro do norte, mas casa privada -> ignorada para cidadãos
        );
        List<Evolucao.PortaCustomizada> portas = List.of(
            new Evolucao.PortaCustomizada(11, 64, 10, 1, 2, 0, 0),
            new Evolucao.PortaCustomizada(61, 64, 58, 1, 2, 0, 0),
            new Evolucao.PortaCustomizada(36, 64, 35, 1, 2, 0, 0),
            new Evolucao.PortaCustomizada(15, 64, 10, 1, 2, 0, 0)
        );
        List<int[]> portasCidadaos = new ArrayList<>();

        int totalCasasEvolucao = Evolucao.contarCasas(r, camas, portas, portasCidadaos);
        assertEquals(4, totalCasasEvolucao);
        assertEquals(2, portasCidadaos.size(), "Deve contar casas em qualquer bairro definido (norte e sul), excluindo fora e privadas");
        assertTrue(Evolucao.casaPermitidaParaCidadao(r, 10, 10));
        assertTrue(Evolucao.casaPermitidaParaCidadao(r, 62, 58));
        assertFalse(Evolucao.casaPermitidaParaCidadao(r, 35, 35));
        assertFalse(Evolucao.casaPermitidaParaCidadao(r, 14, 10));

        // Removendo todos os bairros, volta a permitir casas fora dos bairros antigos (ainda respeitando privadas)
        r.bairrosCidadaos.clear();
        assertTrue(Evolucao.casaPermitidaParaCidadao(r, 35, 35));
        assertFalse(Evolucao.casaPermitidaParaCidadao(r, 14, 10));
    }

    @Test
    void migracaoLegadaDeBairroCidadaosEPersistenciaDeVariosBairros(@TempDir Path dir) throws Exception {
        String yamlLegado = """
            reinos:
              antigo:
                nome: Antigo
                nivel: 2
                bairroCidadaos: "10,64,10,15"
            """;
        Files.writeString(dir.resolve("dados.yml"), yamlLegado);

        Armazem a = new Armazem(dir.toFile(), Logger.getLogger("test"));
        a.carregar();
        Dados.Reino carregado = a.reinos.get("antigo");
        assertNotNull(carregado);
        assertNull(carregado.bairroCidadaos, "Campo legado deve ser migrado para bairrosCidadaos");
        assertEquals("10,64,10,15", carregado.bairrosCidadaos.get("principal"));
        assertTrue(Evolucao.casaPermitidaParaCidadao(carregado, 12, 12));
        assertFalse(Evolucao.casaPermitidaParaCidadao(carregado, 80, 80));

        // Adiciona segundo bairro, salva e recarrega
        carregado.bairrosCidadaos.put("porto", "80,64,80,12");
        a.salvar();

        Armazem a2 = new Armazem(dir.toFile(), Logger.getLogger("test"));
        a2.carregar();
        Dados.Reino recarregado = a2.reinos.get("antigo");
        assertNotNull(recarregado);
        assertEquals(2, recarregado.bairrosCidadaos.size());
        assertEquals("10,64,10,15", recarregado.bairrosCidadaos.get("principal"));
        assertEquals("80,64,80,12", recarregado.bairrosCidadaos.get("porto"));
        assertTrue(Evolucao.casaPermitidaParaCidadao(recarregado, 80, 80));
    }
}
