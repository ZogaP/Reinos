import br.reinos.ReinosPlugin;
import br.reinos.colonia.Area;
import br.reinos.colonia.ArquivoHuts;
import br.reinos.colonia.Hut;
import br.reinos.colonia.RegistroHuts;
import br.reinos.dados.PagamentoHut;
import br.reinos.modelo.Dados;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Container;
import org.bukkit.block.data.type.Chest;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/** Homologa um corte no pagamento, vínculos físicos e o tempo de corte em aldeões reais. */
public final class HutBeneficiosHomologacao extends JavaPlugin {
    private static final String REINO = "r05-sonda";
    private static final String HUT = "r05-armazem";
    private static final UUID DONO = UUID.fromString("0b132b37-a9e4-41d9-9adc-e36d36159b2a");
    private static final int X = 720, Y = 140, Z = 720;
    private static final int[] NIVEIS = {1, 2, 5};
    private final Path fase = Path.of("hut-beneficios.fase");
    private ReinosPlugin reinos;
    private RegistroHuts registro;
    private Dados.Reino reino;
    private World mundo;
    private final Villager[] lenhadores = new Villager[NIVEIS.length];
    private final long[] inicioCorte = new long[NIVEIS.length];
    private final long[] observado = new long[NIVEIS.length];
    private String resposta;
    private int tiquesMedidos;

    @Override public void onEnable() {
        Bukkit.getScheduler().runTask(this, this::iniciar);
    }

    private void iniciar() {
        try {
            reinos = JavaPlugin.getPlugin(ReinosPlugin.class);
            mundo = Bukkit.getWorlds().getFirst();
            for (int x = X - 16; x <= X + 32; x += 16) {
                for (int z = Z - 16; z <= Z + 16; z += 16) mundo.getChunkAt(x >> 4, z >> 4).addPluginChunkTicket(this);
            }
            mundo.setGameRule(GameRule.RANDOM_TICK_SPEED, 0);
            mundo.setTime(2200L);
            reinos.getConfig().set("cidadaos.rotina", "desligada");
            reinos.getConfig().set("cidadaos.exigir-casa", false);
            reinos.getConfig().set("cidadaos.guardas-minimo", 0);
            reinos.getConfig().set("cidadaos.fisicos-maximo", 3);
            registro = (RegistroHuts) campo(reinos.huts, "registro");
            if (!Files.exists(fase)) {
                prepararPagamento();
                return;
            }
            reino = reinos.armazem.reinos.get(REINO);
            reino.ultimaProducao = reinos.armazem.agora();
            if (Files.readString(fase).equals("pago")) {
                Bukkit.getScheduler().runTaskLater(this, () -> executar(this::verificarRecuperacao), 24L);
            } else {
                verificarPersistencia();
                Bukkit.shutdown();
            }
        } catch (Exception erro) {
            falhar(erro);
        }
    }

    private void prepararPagamento() throws Exception {
        reino = new Dados.Reino(REINO, "Sonda R0.5");
        reino.dono = DONO;
        reino.membros.add(DONO);
        reino.nivel = 5;
        reino.aldeiaReal = true;
        reino.mundo = mundo.getName();
        reino.x = X + 6;
        reino.y = Y;
        reino.z = Z + 4;
        reino.fundadoEm = 12345L;
        reino.ultimaProducao = reino.ultimoImposto = reinos.armazem.agora();
        reino.cotaVila = 100;
        reino.estoque.put("madeira", 12);
        reinos.armazem.reinos.put(REINO, reino);
        reinos.armazem.jogador(DONO, "Sonda").reino = REINO;

        for (int x = 0; x <= 25; x++) {
            for (int z = 0; z <= 10; z++) bloco(x, -1, z).setType(Material.STONE, false);
        }
        Block antigo = bloco(1, 0, 1);
        antigo.setType(Material.BARREL, false);
        inventario(antigo).setItem(0, new ItemStack(Material.OAK_LOG, 8));
        registro.registrar(new Hut(HUT, REINO, mundo.getName(), Hut.Tipo.ARMAZEM, X, Y, Z, 1,
            Area.entre(X, Y, Z, X + 3, Y + 2, Z + 2), List.of(), List.of(reinos.estoqueBau.coordenadasHut(antigo))));
        reinos.estoqueBau.marcarVinculo(hut(), List.of(antigo), "");
        salvarHuts();
        exigir(reinos.huts.progresso(reino, hut()).vagasFisicas() == 27, "capacidade legada");
        bloco(0, 0, 3).setType(Material.BARREL, false);
        exigir(!vincular(bloco(0, 0, 3)), "anexo liberado no nível 1");

        PagamentoHut ordem = reinos.estoqueBau.planejarMelhoria(reino, hut(), 16);
        Object diario = campo(reinos.huts, "melhorias");
        var gravar = diario.getClass().getDeclaredMethod("gravar", PagamentoHut.class);
        gravar.setAccessible(true);
        gravar.invoke(diario, ordem);
        reinos.estoqueBau.confirmarMelhoria(ordem, reino);
        exigir(hut().nivel() == 1 && madeiraFisica() == 0 && madeiraVirtual() == 4,
            "ponto de corte deve ter debitado sem subir o nível");
        Files.writeString(fase, "pago");
        System.out.println("HUT_BENEFICIOS QUEDA após os recibos físico e virtual, antes de subir o nível");
        System.out.flush();
        Runtime.getRuntime().halt(71);
    }

    private void verificarRecuperacao() throws Exception {
        exigir(hut().nivel() == 2 && madeiraFisica() == 0 && madeiraVirtual() == 4,
            "o reinício deve concluir exatamente uma melhoria já paga");
        montarBauDuplo();
        exigir(vincular(bloco(0, 0, 3)), "primeiro anexo duplo recusado: " + resposta);
        exigir(vincular(bloco(1, 0, 3)), "a outra metade deve manter o mesmo vínculo: " + resposta);
        bloco(3, 0, 3).setType(Material.BARREL, false);
        exigir(!vincular(bloco(3, 0, 3)), "segundo anexo liberado no nível 2");
        bloco(7, 0, 3).setType(Material.BARREL, false);
        exigir(!vincular(bloco(7, 0, 3)), "anexo distante liberado");
        inventario(bloco(0, 0, 3)).setItem(0, new ItemStack(Material.IRON_INGOT, 5));
        conferirAnexo();
        montarLenhadores();
        Bukkit.getScheduler().runTaskTimer(this, () -> executar(this::medirCortes), 1L, 1L);
    }

    private void montarBauDuplo() {
        Chest metade = (Chest) Material.CHEST.createBlockData();
        metade.setFacing(BlockFace.NORTH);
        metade.setType(Chest.Type.LEFT);
        bloco(0, 0, 3).setBlockData(metade, false);
        metade.setType(Chest.Type.RIGHT);
        bloco(1, 0, 3).setBlockData(metade, false);
    }

    private void montarLenhadores() throws Exception {
        for (int i = 0; i < NIVEIS.length; i++) {
            int x = 10 + i * 5;
            int indice = i;
            registro.registrar(new Hut("lenhador-" + i, REINO, mundo.getName(), Hut.Tipo.LENHADOR,
                X + x, Y, Z + 7, NIVEIS[i], Area.entre(X + x - 1, Y, Z + 5, X + x + 1, Y + 4, Z + 8),
                List.of(i), List.of()));
            bloco(x, -1, 7).setType(Material.GRASS_BLOCK, false);
            for (int y = 0; y < 3; y++) bloco(x, y, 7).setType(Material.OAK_LOG);
            var folhas = (org.bukkit.block.data.type.Leaves) Material.OAK_LEAVES.createBlockData();
            folhas.setDistance(1);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) bloco(x + dx, 3, 7 + dz).setBlockData(folhas, false);
            }
            lenhadores[i] = mundo.spawn(new Location(mundo, X + x + 0.5, Y, Z + 5.5), Villager.class, v -> {
                v.setPersistent(true);
                v.setAI(false);
                v.getPersistentDataContainer().set(reinos.vida.kReino, PersistentDataType.STRING, REINO);
                v.getPersistentDataContainer().set(reinos.vida.kPapel, PersistentDataType.STRING, "cidadao");
                v.getPersistentDataContainer().set(reinos.vida.kIndice, PersistentDataType.INTEGER, indice);
                v.getPersistentDataContainer().set(reinos.vida.kProfissao, PersistentDataType.STRING, "LENHADOR");
            });
        }
        salvarHuts();
    }

    private void medirCortes() throws Exception {
        if (++tiquesMedidos >= 600) {
            var estados = java.util.Arrays.stream(lenhadores).map(v -> reinos.trabalho.estado(v.getUniqueId())
                + " em " + v.getLocation() + " válido=" + v.isValid() + " expediente=" + reinos.rotina.podeTrabalhar(v)).toList();
            throw new IllegalStateException("Tempo esgotado: " + estados + " cortes="
                + java.util.Arrays.toString(observado) + " diagnósticos=" + reinos.trabalho.diagnostico());
        }
        reino.ultimaProducao = reinos.armazem.agora();
        Map<?, ?> tarefas = (Map<?, ?>) campo(reinos.trabalho, "tarefas");
        int concluidos = 0;
        for (int i = 0; i < lenhadores.length; i++) {
            Object tarefa = tarefas.get(lenhadores[i].getUniqueId());
            if (observado[i] == 0 && tarefa != null) {
                long inicio = (long) campo(tarefa, "inicio");
                if (inicio >= 0) {
                    inicioCorte[i] = inicio;
                    long duracao = (long) campo(tarefa, "duracaoCorte");
                    exigir(duracao == (100 - (NIVEIS[i] - 1) * 5) * 50L, "tempo nominal inesperado");
                }
            }
            if (inicioCorte[i] != 0 && observado[i] == 0
                && bloco(10 + i * 5, 0, 7).getType() == Material.OAK_SAPLING) {
                observado[i] = System.currentTimeMillis() - inicioCorte[i];
                int carga = lenhadores[i].getPersistentDataContainer().getOrDefault(
                    new org.bukkit.NamespacedKey(reinos, "carga_madeira"), PersistentDataType.INTEGER, 0);
                exigir(carga == 3, "o lenhador deve carregar exatamente os três troncos cortados");
            }
            if (observado[i] > 0) concluidos++;
        }
        if (concluidos == NIVEIS.length) {
            exigir(observado[1] < observado[0] && observado[2] < observado[1],
                "a ordem real dos tempos está incorreta: " + java.util.Arrays.toString(observado));
            getLogger().info("HUT_BENEFICIOS PASS recuperação sem débito duplo, anexo 81 slots, corte em ms "
                + java.util.Arrays.toString(observado));
            Files.writeString(fase, "validado");
            reinos.armazem.salvar();
            Bukkit.shutdown();
        }
    }

    private void verificarPersistencia() {
        exigir(hut().nivel() == 2, "nível perdido após novo reinício");
        conferirAnexo();
        exigir(inventario(bloco(0, 0, 3)).contains(Material.IRON_INGOT, 5), "itens do anexo perdidos");
        getLogger().info("HUT_BENEFICIOS PASS nível, vínculo e cinco ferros persistiram");
    }

    private void conferirAnexo() {
        var progresso = reinos.huts.progresso(reino, hut());
        exigir(progresso.anexosVinculados() == 1 && progresso.recipientesAcessiveis() == 2
            && progresso.vagasFisicas() == 81, "baú duplo deve contar uma vez e acrescentar 54 slots");
        var proxima = progresso.proxima().orElseThrow();
        exigir(proxima.custo() == 32 && proxima.nivelReinoMinimo() == 3 && proxima.beneficios().limiteAnexos() == 2,
            "requisito, custo ou benefício seguinte divergente");
    }

    private boolean vincular(Block bloco) {
        resposta = null;
        Player p = (Player) Proxy.newProxyInstance(getClassLoader(), new Class<?>[]{Player.class}, (proxy, metodo, args) -> {
            return switch (metodo.getName()) {
                case "getUniqueId" -> DONO;
                case "getTargetBlockExact" -> bloco;
                case "sendMessage" -> { resposta = (String) args[0]; yield null; }
                default -> throw new UnsupportedOperationException(metodo.toString());
            };
        });
        reinos.huts.comando(p, new String[]{"hut", "bau", HUT});
        return resposta != null && !resposta.startsWith("Operação recusada");
    }

    private void salvarHuts() throws Exception {
        ArquivoHuts.salvar(reinos.getDataFolder().toPath().resolve("huts.yml"), registro);
    }
    private Hut hut() { return registro.obter(HUT).orElseThrow(); }
    private int madeiraFisica() {
        return inventario(bloco(1, 0, 1)).all(Material.OAK_LOG).values().stream().mapToInt(ItemStack::getAmount).sum();
    }
    private int madeiraVirtual() { return reino.estoque.getOrDefault("madeira", 0); }
    private Block bloco(int x, int y, int z) { return mundo.getBlockAt(X + x, Y + y, Z + z); }
    private static Inventory inventario(Block bloco) { return ((Container) bloco.getState()).getInventory(); }

    private static Object campo(Object alvo, String nome) throws ReflectiveOperationException {
        var campo = alvo.getClass().getDeclaredField(nome);
        campo.setAccessible(true);
        return campo.get(alvo);
    }

    private static void exigir(boolean ok, String mensagem) {
        if (!ok) throw new IllegalStateException(mensagem);
    }

    private interface Acao { void executar() throws Exception; }
    private void executar(Acao acao) {
        try {
            acao.executar();
        } catch (Exception erro) {
            falhar(erro);
        }
    }

    private void falhar(Exception erro) {
        getLogger().log(java.util.logging.Level.SEVERE, "HUT_BENEFICIOS FAIL", erro);
        Bukkit.shutdown();
    }
}
