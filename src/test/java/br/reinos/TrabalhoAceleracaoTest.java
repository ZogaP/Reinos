package br.reinos;

import br.reinos.dados.Armazem;
import br.reinos.modelo.Dados;
import br.reinos.servico.Construtor;
import br.reinos.servico.Evolucao;
import br.reinos.servico.FazendaCidadao;
import br.reinos.servico.Rotina;
import br.reinos.servico.Trabalho;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.*;

final class TrabalhoAceleracaoTest {

    @Test
    void normalizacaoDeAtividadesCobreAliasesEInvalido() {
        assertEquals("lenhador", Trabalho.normalizarAtividade("lenhador"));
        assertEquals("lenhador", Trabalho.normalizarAtividade("árvores"));
        assertEquals("colheita", Trabalho.normalizarAtividade("fazendeiro"));
        assertEquals("frutos", Trabalho.normalizarAtividade("coletor"));
        assertEquals("minerador", Trabalho.normalizarAtividade("pedreira"));
        assertEquals("cacador", Trabalho.normalizarAtividade("caçador"));
        assertEquals("forja", Trabalho.normalizarAtividade("ferreiro"));
        assertNull(Trabalho.normalizarAtividade("inexistente"));
    }

    @Test
    void regraEspacialRespeitaModoLivreEModoForaSemFaixaMorta() {
        int raio = 35;
        int margem = 28;
        // Livre: dentro do território até a borda exata (<= raio), fora não
        assertTrue(Trabalho.alvoPermitidoNaZona(10.0, raio, false, margem));
        assertTrue(Trabalho.alvoPermitidoNaZona(33.0, raio, false, margem));
        assertTrue(Trabalho.alvoPermitidoNaZona(35.0, raio, false, margem));
        assertFalse(Trabalho.alvoPermitidoNaZona(35.01, raio, false, margem));

        // Apenas fora: imediatamente além da borda (> raio) até raio + margem, sem faixa morta
        assertFalse(Trabalho.alvoPermitidoNaZona(10.0, raio, true, margem));
        assertFalse(Trabalho.alvoPermitidoNaZona(35.0, raio, true, margem));
        assertTrue(Trabalho.alvoPermitidoNaZona(35.01, raio, true, margem));
        assertTrue(Trabalho.alvoPermitidoNaZona(36.0, raio, true, margem));
        assertTrue(Trabalho.alvoPermitidoNaZona(63.0, raio, true, margem));
        assertFalse(Trabalho.alvoPermitidoNaZona(64.0, raio, true, margem));

        // Garante ausência total de faixa morta em toda a transição da fronteira
        for (double d = 0.0; d <= raio + margem; d += 0.5) {
            boolean livre = Trabalho.alvoPermitidoNaZona(d, raio, false, margem);
            boolean fora = Trabalho.alvoPermitidoNaZona(d, raio, true, margem);
            assertTrue(livre ^ fora, "Faixa morta ou sobreposição na distância " + d);
        }
    }

    @Test
    void persistenciaDeTrabalhoForaNoArmazemERetrocompativel(@TempDir Path dir) {
        Armazem a = new Armazem(dir.toFile(), Logger.getLogger("test"));
        Dados.Reino r = new Dados.Reino("bosque", "Bosque");
        r.trabalhoFora.add("lenhador");
        r.trabalhoFora.add("cacador");
        a.reinos.put(r.id, r);
        a.salvar();

        Armazem recarregado = new Armazem(dir.toFile(), Logger.getLogger("test"));
        recarregado.carregar();
        Dados.Reino carregado = recarregado.reinos.get("bosque");
        assertNotNull(carregado);
        assertTrue(Trabalho.apenasFora(carregado, "lenhador"));
        assertTrue(Trabalho.apenasFora(carregado, "cacador"));
        assertFalse(Trabalho.apenasFora(carregado, "colheita"));
        assertFalse(Trabalho.apenasFora(carregado, "minerador"));
    }

    @Test
    void calculoDeAceleracaoRespeitaMultiplicadorETetoDeTps() {
        // Normal: 12 * 1 = 12
        assertEquals(12, Construtor.calcularBlocosPorEtapa(12, 1, 60));
        // Acelerado 5x: 12 * 5 = 60 (exato dentro do teto 60)
        assertEquals(60, Construtor.calcularBlocosPorEtapa(12, 5, 60));
        // Multiplicador alto nunca ultrapassa teto seguro de TPS
        assertEquals(60, Construtor.calcularBlocosPorEtapa(12, 20, 60));
        // Teto configurado muito alto é limitado a 250 blocos/tick
        assertEquals(250, Construtor.calcularBlocosPorEtapa(100, 10, 9999));
    }

    @Test
    void consumoDeObraUsaBauDeEstoqueEVirtualComFallback() {
        Map<String, Integer> virtual = new HashMap<>();
        virtual.put("madeira", 3);
        AtomicInteger bauMadeira = new AtomicInteger(5);

        // Retira primeiro do baú físico quando virtual não precisa ser tocado
        int c1 = Evolucao.consumirEstoqueCombinado(virtual, (cat, qtd) -> {
            if (!"madeira".equals(cat)) return 0;
            int tirar = Math.min(qtd, bauMadeira.get());
            bauMadeira.addAndGet(-tirar);
            return tirar;
        }, "madeira", 4);
        assertEquals(4, c1);
        assertEquals(1, bauMadeira.get());
        assertEquals(3, virtual.get("madeira"));

        // Quando o baú tem menos que o pedido, completa usando o estoque virtual
        int c2 = Evolucao.consumirEstoqueCombinado(virtual, (cat, qtd) -> {
            if (!"madeira".equals(cat)) return 0;
            int tirar = Math.min(qtd, bauMadeira.get());
            bauMadeira.addAndGet(-tirar);
            return tirar;
        }, "madeira", 4);
        assertEquals(4, c2);
        assertEquals(0, bauMadeira.get());
        assertFalse(virtual.containsKey("madeira"));

        // Sem estoque em nenhum dos dois retorna 0
        int c3 = Evolucao.consumirEstoqueCombinado(virtual, (cat, qtd) -> 0, "madeira", 1);
        assertEquals(0, c3);
    }

    @Test
    void obraSemMaterialLiberaEquipeEEncerraAposLimites() {
        long t0 = 1_000_000L;
        assertFalse(Evolucao.deveLiberarEquipePorFalta(0L, t0 + 120_000L));
        assertFalse(Evolucao.deveLiberarEquipePorFalta(t0, t0 + 59_999L));
        assertTrue(Evolucao.deveLiberarEquipePorFalta(t0, t0 + 60_000L));
        assertFalse(Evolucao.deveCancelarObraPorFalta(t0, t0 + 299_999L));
        assertTrue(Evolucao.deveCancelarObraPorFalta(t0, t0 + 300_000L));
    }

    @Test
    void limpezaDeTarefasOrfasRemoveCidadaosInativos() {
        UUID vivo1 = UUID.randomUUID();
        UUID vivo2 = UUID.randomUUID();
        UUID morto = UUID.randomUUID();
        UUID descarregado = UUID.randomUUID();

        Map<UUID, String> tarefas = new HashMap<>();
        tarefas.put(vivo1, "COLHEITA");
        tarefas.put(vivo2, "ARVORE");
        tarefas.put(morto, "COLHEITA");
        tarefas.put(descarregado, "ALGA");

        int removidas = Trabalho.limparTarefasOrfas(tarefas, Set.of(vivo1, vivo2));
        assertEquals(2, removidas);
        assertEquals(Set.of(vivo1, vivo2), tarefas.keySet());

        // Quando nenhum cidadão está ativo (chunks descarregados), limpa todas as tarefas pendentes
        int removidasRestantes = Trabalho.limparTarefasOrfas(tarefas, Set.of());
        assertEquals(2, removidasRestantes);
        assertTrue(tarefas.isEmpty());
    }

    @Test
    void cooldownNegativoForjaEvitaVarreduraRepetitivas() {
        long t0 = 500_000L;
        assertTrue(Trabalho.devePularBuscaForja(false, t0, t0 + 10_000L));
        assertTrue(Trabalho.devePularBuscaForja(false, t0, t0 + Trabalho.COOLDOWN_FORJA_VAZIA_MS - 1L));
        assertFalse(Trabalho.devePularBuscaForja(false, t0, t0 + Trabalho.COOLDOWN_FORJA_VAZIA_MS));
        assertFalse(Trabalho.devePularBuscaForja(false, 0L, t0));
        assertFalse(Trabalho.devePularBuscaForja(true, t0, t0 + 1_000L));
    }

    @Test
    void timeoutsEToleranciaADesviosSuportamViagensExternas() {
        assertEquals(45_000L, Trabalho.timeoutTarefaMs(0.0, false));
        assertEquals(60_000L, Trabalho.timeoutTarefaMs(10.0, true));
        assertTrue(Trabalho.timeoutTarefaMs(90.0, true) >= 110_000L);
        assertEquals(180_000L, Trabalho.timeoutTarefaMs(500.0, true));

        long agora = 200_000L;
        // Contornando muralha há 12s (ainda andando): NÃO deve abortar
        assertFalse(Trabalho.tarefaTravada(agora, agora - 12_000L, agora - 1_000L, false));
        assertFalse(Trabalho.tarefaTravada(agora, agora - 18_000L, agora - 1_000L, true));
        // Parado fisicamente por >10s: DEVE abortar
        assertTrue(Trabalho.tarefaTravada(agora, agora - 5_000L, agora - 10_001L, true));
        // Andando em círculos sem aproximar por >15s (livre) ou >20s (externa): DEVE abortar
        assertTrue(Trabalho.tarefaTravada(agora, agora - 15_001L, agora - 1_000L, false));
        assertTrue(Trabalho.tarefaTravada(agora, agora - 20_001L, agora - 1_000L, true));
    }

    @Test
    void distingueParadaFisicaDeDesvioSemProgresso() {
        long agora = 50_000L;
        assertEquals(null, Trabalho.bloqueioRota(agora, agora - 15_000, agora - 10_000, false));
        assertEquals(Trabalho.BloqueioRota.SEM_MOVIMENTO,
            Trabalho.bloqueioRota(agora, agora - 21_000, agora - 10_001, false));
        assertEquals(Trabalho.BloqueioRota.SEM_APROXIMACAO,
            Trabalho.bloqueioRota(agora, agora - 20_001, agora - 1_000, true));
    }

    @Test
    void raioDeBuscaDeEntidadesERegraDeHortaRespeitamModoFora() {
        assertEquals(80.0, Trabalho.raioBuscaEntidades(32, 28));
        assertEquals(144.0, Trabalho.raioBuscaEntidades(64, 64));

        Dados.Reino r = new Dados.Reino("vale", "Vale");
        r.nivel = 2; // raio de jogador = 45
        assertTrue(FazendaCidadao.hortaPermitida(r, 30.0));
        r.trabalhoFora.add("colheita");
        assertFalse(FazendaCidadao.hortaPermitida(r, 30.0));
        assertTrue(FazendaCidadao.hortaPermitida(r, r.raio() + 5.0));
    }

    @Test
    void rotinaFallbackSemCicloDiaEPreservaTarefaNaPausaDe8Min() {
        // Com doDaylightCycle=false e relógio travado no almoço (12.5h) ou noite (22h), cai para ciclo contínuo real
        long agoraTrabalho = 100_000L; // ciclo = 100 % 480 < 360 -> TRABALHO
        assertEquals(Rotina.Fase.TRABALHO, Rotina.resolverFase(false, false, 12.5, false, agoraTrabalho, 0, false));
        assertEquals(Rotina.Fase.TRABALHO, Rotina.resolverFase(false, false, 22.0, false, agoraTrabalho, 0, false));

        // Em modo horario normal no minuto de pausa (% 8 == 0):
        long minutoPausa = 8L * 60_000L; // (8 + 0) % 8 == 0
        // Sem tarefa ativa -> entra em LAZER normalmente
        assertEquals(Rotina.Fase.LAZER, Rotina.resolverFase(false, true, 9.0, false, minutoPausa, 0, false));
        // Com tarefa em andamento -> NÃO cancela a tarefa; permanece em TRABALHO até concluir
        assertEquals(Rotina.Fase.TRABALHO, Rotina.resolverFase(false, true, 9.0, false, minutoPausa, 0, true));
    }

    @Test
    void profissaoLidaViaPdcComFallbackLegadoParaCustomName() {
        // PDC tem prioridade absoluta sobre o nome exibido
        assertEquals("MINERADOR", Trabalho.resolverProfissao("MINERADOR", "Aldeão · Lenhador"));
        assertEquals("CACADOR", Trabalho.resolverProfissao("cacador", null));

        // Cidadãos legados sem PDC usam fallback do customName
        assertEquals("LENHADOR", Trabalho.resolverProfissao(null, "Bram · Lenhador"));
        assertEquals("CACADOR", Trabalho.resolverProfissao("", "Hilde · Caçador"));
        assertEquals("FAZENDEIRO", Trabalho.resolverProfissao(null, "Tomas · Fazendeiro"));
        assertEquals("COLETOR", Trabalho.resolverProfissao(null, "Maren · Coletor"));
        assertEquals("FERREIRO", Trabalho.resolverProfissao(null, "Gunnar · Ferreiro"));
        assertNull(Trabalho.resolverProfissao(null, "Sem profissão"));
    }

    @Test
    void pedreiraAvancaCamadaQuandoAtualEstaBloqueadaEAvisaNoFundo() {
        // Camadas 64 e 63 bloqueadas/inalcançáveis -> avança para camada 62 em vez de retornar null
        Integer camada = Trabalho.proximaCamadaDisponivel(64, 58, y -> y == 62 || y == 60);
        assertEquals(62, camada);
        assertNull(Trabalho.proximaCamadaDisponivel(64, 58, y -> false));

        long t0 = 1_000_000L;
        assertTrue(Trabalho.deveAvisarPedreiraEsgotada(false, false, false, 0L, t0));
        assertFalse(Trabalho.deveAvisarPedreiraEsgotada(false, false, false, t0, t0 + 60_000L));
        assertTrue(Trabalho.deveAvisarPedreiraEsgotada(false, false, false, t0, t0 + Trabalho.COOLDOWN_AVISO_PEDREIRA_MS));
        assertFalse(Trabalho.deveAvisarPedreiraEsgotada(true, false, false, 0L, t0));
        assertFalse(Trabalho.deveAvisarPedreiraEsgotada(false, true, false, 0L, t0));
        assertFalse(Trabalho.deveAvisarPedreiraEsgotada(false, false, true, 0L, t0));
    }

    @Test
    void solosDeArvoreAlcanceDeExameEProtecaoSpawnSaoConsistentes() {
        assertTrue(Trabalho.ehSoloArvoreValido(Material.MUD));
        assertTrue(Trabalho.ehSoloArvoreValido(Material.MOSS_BLOCK));
        assertTrue(Trabalho.ehSoloArvoreValido(Material.ROOTED_DIRT));
        assertTrue(Trabalho.ehSoloArvoreValido(Material.SNOW_BLOCK));
        assertFalse(Trabalho.ehSoloArvoreValido(Material.STONE));

        // Exame acompanha reinos expandidos além de 128 e faixa vertical ampliada (-64..+96)
        assertEquals(204, Evolucao.raioExame(200, 250));
        assertEquals(254, Evolucao.raioExame(250, 250));
        int[] faixaY = Evolucao.faixaVerticalExame(70, -64, 320);
        assertEquals(6, faixaY[0]);
        assertEquals(166, faixaY[1]);

        assertTrue(Trabalho.emRaioSpawn(40.0, 40.0, 0.5, 0.5, 80));
        assertFalse(Trabalho.emRaioSpawn(120.0, 0.0, 0.5, 0.5, 80));
    }
}
