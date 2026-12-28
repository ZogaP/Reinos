import br.reinos.ReinosPlugin;
import br.reinos.colonia.Area;
import br.reinos.colonia.ArquivoHuts;
import br.reinos.colonia.Hut;
import br.reinos.colonia.RegistroHuts;
import br.reinos.modelo.Dados;
import br.reinos.regras.Regras;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Container;
import org.bukkit.block.data.type.Chest;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/** Sonda do Paper descartável. O jogador é simulado e usa inventários e PDC do servidor. */
public final class EstoqueManualHomologacao extends JavaPlugin {
    private static final String REINO = "estoque-manual-sonda";
    private static final UUID DONO = UUID.fromString("e51f4a1c-47f5-4dfa-9154-c6f76014e981");
    private static final UUID MEMBRO = UUID.fromString("cf25b11c-1628-4056-a649-5249ed5c57d0");
    private static final UUID VISITANTE = UUID.fromString("9a5b462e-d353-4ea0-b1f4-31d6799cf9c7");
    private static final int X = 944, Y = 145, Z = 944;
    private final Path fase = Path.of("estoque-manual-sonda.fase");
    private final Path arquivoJogador = Path.of("estoque-manual-jogador.yml");
    private ReinosPlugin plugin;
    private Dados.Reino reino;
    private World mundo;
    private RegistroHuts registro;
    private Inventory pessoal;
    private ArmorStand pdc;
    private Player membro;
    private Hut armazem;
    private boolean interromper;

    @Override
    public void onEnable() {
        Bukkit.getScheduler().runTask(this, this::testar);
    }

    private void testar() {
        try {
            plugin = JavaPlugin.getPlugin(ReinosPlugin.class);
            mundo = Bukkit.getWorlds().getFirst();
            bloco(0, 0).getChunk().addPluginChunkTicket(this);
            pessoal = Bukkit.createInventory(null, 36);
            pdc = mundo.spawn(new Location(mundo, X + 7.5, Y, Z + 0.5), ArmorStand.class);
            pdc.setPersistent(false);
            membro = jogador(MEMBRO);
            var campo = plugin.huts.getClass().getDeclaredField("registro");
            campo.setAccessible(true);
            registro = (RegistroHuts) campo.get(plugin.huts);
            if (!Files.exists(fase)) {
                preparar();
                fisico();
                virtual();
                recusaSemAlteracao();
                iniciarCorte();
                return;
            }
            carregarJogador();
            reino = plugin.armazem.reinos.get(REINO);
            exigir(reino != null && registro.obter("manual-armazem").orElseThrow().nivel() == 2, "Hut e reino após reinício");
            String etapa = Files.readString(fase);
            if (etapa.equals("corte")) {
                exigir(pessoal.isEmpty() && conta(barril(), Material.OAK_LOG) == 62 && saldo("madeira") == 7,
                    "o checkpoint deve ter somente o débito de origem");
                plugin.estoqueBau.retomarEstoqueManual(new PlayerJoinEvent(membro, Component.empty()));
                plugin.estoqueBau.retomarEstoqueManual(new PlayerJoinEvent(membro, Component.empty()));
                conferirSaldoFinal();
                Files.writeString(fase, "entregue");
                getLogger().info("ESTOQUE_MANUAL PASS recuperação com recibo e repetição sem novo crédito");
            } else if (etapa.equals("entregue")) {
                conferirSaldoFinal();
                getLogger().info("ESTOQUE_MANUAL PASS depósito físico e virtual preservados após novo reinício");
                Files.writeString(fase, "saque-salvo");
                interromper = true;
                comando(membro, "retirar", "madeira", "67");
                throw new IllegalStateException("A interrupção da retirada não foi acionada");
            } else {
                plugin.estoqueBau.retomarEstoqueManual(new PlayerJoinEvent(membro, Component.empty()));
                plugin.estoqueBau.retomarEstoqueManual(new PlayerJoinEvent(membro, Component.empty()));
                exigir(conta(pessoal, Material.OAK_LOG) == 67 && conta(barril(), Material.OAK_LOG) == 0
                    && saldo("madeira") == 7, "saque repetido depois de persistir o destinatário");
                exigir(YamlConfiguration.loadConfiguration(plugin.getDataFolder().toPath().resolve("estoque-manual.yml")
                    .toFile()).getKeys(false).isEmpty(), "ordem de saque ainda pendente");
                getLogger().info("ESTOQUE_MANUAL PASS retirada preservada após interrupção e repetição");
            }
        } catch (Throwable erro) {
            getLogger().log(java.util.logging.Level.SEVERE, "ESTOQUE_MANUAL FAIL", erro);
        }
        Bukkit.shutdown();
    }

    private void preparar() throws Exception {
        reino = new Dados.Reino(REINO, "Estoque da sonda");
        reino.dono = DONO;
        reino.membros.addAll(List.of(DONO, MEMBRO));
        reino.mundo = mundo.getName();
        reino.nivel = 2;
        reino.x = X + 2;
        reino.y = Y;
        reino.z = Z + 1;
        reino.fundadoEm = 12345L;
        reino.ultimaProducao = reino.ultimoImposto = plugin.armazem.agora();
        plugin.armazem.reinos.put(REINO, reino);
        plugin.armazem.jogador(DONO, "Dono").reino = REINO;
        plugin.armazem.jogador(MEMBRO, "Membro").reino = REINO;

        bloco(1, 0).setType(Material.BARREL, false);
        var metade = (Chest) Material.CHEST.createBlockData();
        metade.setFacing(BlockFace.NORTH);
        metade.setType(Chest.Type.LEFT);
        bloco(2, 2).setBlockData(metade, false);
        metade.setType(Chest.Type.RIGHT);
        bloco(3, 2).setBlockData(metade, false);
        List<Block> duplo = List.of(bloco(2, 2), bloco(3, 2));
        List<String> anexos = duplo.stream().map(plugin.estoqueBau::coordenadasHut).toList();
        armazem = new Hut("manual-armazem", REINO, mundo.getName(), Hut.Tipo.ARMAZEM, X, Y, Z, 2,
            Area.entre(X, Y, Z, X + 3, Y + 1, Z + 1), List.of(),
            List.of(plugin.estoqueBau.coordenadasHut(bloco(1, 0)), anexos.get(0), anexos.get(1)), List.of(anexos));
        registro.registrar(armazem);
        plugin.estoqueBau.marcarVinculo(armazem, List.of(bloco(1, 0)), "");
        plugin.estoqueBau.marcarVinculo(armazem, duplo, "");
        ArquivoHuts.salvar(plugin.getDataFolder().toPath().resolve("huts.yml"), registro);
        plugin.armazem.salvar();
    }

    private void fisico() {
        preencher(barril(), Material.DIRT);
        List<ItemStack> recursos = List.of(
            especial(Material.BIRCH_PLANKS, 13), especial(Material.STONE_BRICKS, 7), especial(Material.GOLDEN_APPLE, 5),
            especial(Material.IRON_INGOT, 4), especial(Material.GOLD_INGOT, 3), especial(Material.DIAMOND, 2),
            especial(Material.EMERALD, 6), especial(Material.LEATHER, 9), especial(Material.OAK_LOG, 8));
        ItemStack direto = especial(Material.SPRUCE_LOG, 11);
        anexo().setItem(10, direto.clone());
        pessoal.setItem(30, new ItemStack(Material.DIRT, 2));
        for (int i = 0; i < recursos.size(); i++) pessoal.setItem(i, recursos.get(i).clone());
        comando(membro, "depositar");
        exigir(conta(pessoal, Material.DIRT) == 2 && reino.estoque.isEmpty(), "itens de fora e saldo virtual intactos");
        for (ItemStack item : recursos) exigir(exatos(anexo(), item) == item.getAmount(), "metadados no anexo físico");
        exigir(exatos(anexo(), direto) == 11, "item colocado diretamente preservado");
        comando(membro, "depositar");
        for (String categoria : Regras.ITEM_DA_CATEGORIA.keySet()) comando(membro, "retirar", categoria, "2147483647");
        for (ItemStack item : recursos) exigir(exatos(pessoal, item) == item.getAmount(), "ItemStack exato após retirada");
        exigir(exatos(pessoal, direto) == 11 && anexo().isEmpty(), "ritmo e conservação da retirada manual");
    }

    private void virtual() {
        registro.apagar(armazem.id());
        pessoal.clear();
        ItemStack variante = especial(Material.OAK_LOG, 3);
        ItemStack outra = new ItemStack(Material.COOKED_BEEF, 4);
        pessoal.setItem(20, variante.clone());
        pessoal.setItem(21, outra.clone());
        int slot = 0;
        for (String nome : Regras.ITEM_DA_CATEGORIA.values()) pessoal.setItem(slot++, new ItemStack(Material.valueOf(nome), 2));

        comando(membro, "depositar");
        exigir(reino.estoque.size() == 8 && reino.estoque.values().stream().allMatch(q -> q == 2), "somente oito unidades canônicas");
        exigir(exatos(pessoal, variante) == 3 && exatos(pessoal, outra) == 4, "variantes não entraram no virtual");
        for (String categoria : Regras.ITEM_DA_CATEGORIA.keySet()) comando(membro, "retirar", categoria, "9");
        exigir(reino.estoque.isEmpty(), "o saque virtual deve debitar somente o que existia");
        for (String nome : Regras.ITEM_DA_CATEGORIA.values()) {
            exigir(exatos(pessoal, new ItemStack(Material.valueOf(nome))) == 2, "saque canônico: " + nome);
        }
        registro.registrar(armazem);
    }

    private void recusaSemAlteracao() throws Exception {
        pessoal.clear();
        preencher(barril(), Material.DIRT);
        preencher(anexo(), Material.DIRT);
        ItemStack variante = especial(Material.BIRCH_LOG, 8);
        pessoal.setItem(0, variante.clone());
        comando(membro, "depositar");
        exigir(exatos(pessoal, variante) == 8 && reino.estoque.isEmpty(), "baú cheio reteve o item no jogador");

        ItemStack lote = especial(Material.BIRCH_LOG, 64);
        anexo().setItem(0, lote);
        preencher(pessoal, Material.DIRT);
        comando(membro, "retirar", "madeira", "4");
        exigir(exatos(anexo(), lote) == 64 && reino.estoque.isEmpty(), "inventário cheio não pode debitar");
        pessoal.setItem(0, especial(Material.BIRCH_LOG, 63));
        reino.estoque.put("madeira", 2);
        comando(membro, "retirar", "madeira", "9");
        exigir(exatos(anexo(), lote) == 63 && exatos(pessoal, lote) == 64 && saldo("madeira") == 2, "retirada parcial exata");

        for (String invalida : List.of("0", "-2", "texto", "2147483648")) comando(membro, "retirar", "madeira", invalida);
        comando(membro, "retirar", "inválido", "1");
        comando(membro, "depositar", "invalido");
        Player visitante = jogador(VISITANTE);
        comando(visitante, "retirar", "madeira", "1");
        exigir(!plugin.estoqueBau.retirarParaJogador(visitante, reino, "madeira", 1).ok()
            && !plugin.estoqueBau.depositarDoJogador(visitante, reino).ok(), "autorização no serviço");
        exigir(exatos(anexo(), lote) == 63 && saldo("madeira") == 2, "entradas inválidas não mudaram saldos");

        pessoal.clear();
        pessoal.setItem(0, new ItemStack(Material.BREAD, 9));
        Path dados = plugin.getDataFolder().toPath().resolve("dados.yml");
        Path anterior = dados.resolveSibling("dados-sonda-original.yml");
        Files.move(dados, anterior);
        Files.createDirectory(dados);
        try {
            comando(membro, "depositar");
            exigir(conta(pessoal, Material.BREAD) == 9 && saldo("comida") == 0, "falha de gravação sem consumo");
        } finally {
            Files.delete(dados);
            Files.move(anterior, dados);
        }
    }

    private void iniciarCorte() throws Exception {
        reino.estoque.clear();
        reino.estoque.put("madeira", 7);
        preencher(barril(), Material.DIRT);
        preencher(anexo(), Material.DIRT);
        barril().setItem(0, new ItemStack(Material.OAK_LOG, 62));
        pessoal.clear();
        pessoal.setItem(0, new ItemStack(Material.OAK_LOG, 5));
        plugin.armazem.salvar();
        mundo.save(true);
        Files.writeString(fase, "corte");
        interromper = true;
        comando(membro, "depositar");
        throw new IllegalStateException("O corte após salvar a origem não foi acionado");
    }

    private void conferirSaldoFinal() {
        exigir(pessoal.isEmpty() && conta(barril(), Material.OAK_LOG) == 64 && saldo("madeira") == 10,
            "saldo após recuperação: jogador=" + conta(pessoal, Material.OAK_LOG)
                + ", físico=" + conta(barril(), Material.OAK_LOG) + ", virtual=" + saldo("madeira"));
    }

    private Player jogador(UUID id) {
        PlayerInventory inventario = (PlayerInventory) Proxy.newProxyInstance(getClassLoader(), new Class<?>[]{PlayerInventory.class},
            (objeto, metodo, args) -> {
                try {
                    return Inventory.class.getMethod(metodo.getName(), metodo.getParameterTypes()).invoke(pessoal, args);
                } catch (InvocationTargetException erro) {
                    throw erro.getCause();
                }
            });
        return (Player) Proxy.newProxyInstance(getClassLoader(), new Class<?>[]{Player.class}, (objeto, metodo, args) -> switch (metodo.getName()) {
            case "getUniqueId" -> id;
            case "getName" -> "Sonda";
            case "getWorld" -> mundo;
            case "getLocation" -> new Location(mundo, X + 1.5, Y, Z + 0.5);
            case "getGameMode" -> GameMode.SURVIVAL;
            case "getInventory" -> inventario;
            case "getPersistentDataContainer" -> pdc.getPersistentDataContainer();
            case "sendMessage" -> null;
            case "hasPermission", "isOp" -> false;
            case "saveData" -> {
                salvarJogador();
                if (interromper) {
                    System.out.println("ESTOQUE_MANUAL QUEDA após persistir o inventário do jogador");
                    System.out.flush();
                    Runtime.getRuntime().halt(71);
                }
                yield null;
            }
            default -> throw new UnsupportedOperationException(metodo.toString());
        });
    }

    private void salvarJogador() throws Exception {
        var dados = new YamlConfiguration();
        dados.set("itens", java.util.Arrays.asList(pessoal.getStorageContents()));
        var chave = new org.bukkit.NamespacedKey(plugin, "estoque_movimento_manual");
        dados.set("recibo", pdc.getPersistentDataContainer().get(chave, PersistentDataType.STRING));
        br.reinos.dados.ArquivoDuravel.salvar(dados, arquivoJogador.toFile());
    }

    private void carregarJogador() throws Exception {
        var dados = new YamlConfiguration();
        dados.load(arquivoJogador.toFile());
        var itens = dados.getList("itens").stream().map(pilha -> (ItemStack) pilha).toArray(ItemStack[]::new);
        pessoal.setStorageContents(itens);
        var chave = new org.bukkit.NamespacedKey(plugin, "estoque_movimento_manual");
        pdc.getPersistentDataContainer().set(chave, PersistentDataType.STRING, dados.getString("recibo"));
    }

    private void comando(Player jogador, String... args) {
        var cmd = plugin.getCommand("reino");
        cmd.getExecutor().onCommand(jogador, cmd, "reino", args);
    }

    private Block bloco(int x, int z) { return mundo.getBlockAt(X + x, Y, Z + z); }
    private Inventory barril() { return ((Container) bloco(1, 0).getState()).getInventory(); }
    private Inventory anexo() { return ((Container) bloco(2, 2).getState()).getInventory(); }
    private int saldo(String categoria) { return reino.estoque.getOrDefault(categoria, 0); }
    private static int conta(Inventory inventario, Material material) {
        return inventario.all(material).values().stream().mapToInt(ItemStack::getAmount).sum();
    }
    private static int exatos(Inventory inventario, ItemStack exemplar) {
        return java.util.Arrays.stream(inventario.getStorageContents()).filter(item -> item != null && item.isSimilar(exemplar))
            .mapToInt(ItemStack::getAmount).sum();
    }
    private static ItemStack especial(Material material, int quantidade) {
        ItemStack item = new ItemStack(material, quantidade);
        item.editMeta(meta -> meta.displayName(Component.text("Lote " + material.name())));
        return item;
    }
    private static void preencher(Inventory inventario, Material material) {
        for (int i = 0; i < inventario.getStorageContents().length; i++) inventario.setItem(i, new ItemStack(material, 64));
    }
    private static void exigir(boolean ok, String mensagem) {
        if (!ok) throw new IllegalStateException(mensagem);
    }
}
