package br.reinos;

import br.reinos.modelo.Dados;
import br.reinos.servico.Evolucao;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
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
}
