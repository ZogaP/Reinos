import br.reinos.ReinosPlugin;
import br.reinos.colonia.*;
import br.reinos.modelo.Dados;
import java.lang.reflect.Proxy;
import java.util.*;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Chest;
import org.bukkit.block.data.type.Chest.Type;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/** Mundo descartável. Só a entrada do jogador é sintética. O Paper executa inventários, eventos e NPC. */
public final class MenuHutsHomologacao extends JavaPlugin {
    private static final String ID = "teste-menu-huts";
    private static final UUID DONO = UUID.fromString("64cbb873-8be3-4841-8d37-b0fd467ecee8");
    private ReinosPlugin plugin;
    private MenuHuts menu;
    private Dados.Reino reino;
    private Player jogador;
    private Inventory tela;
    private InventoryView vista;
    private World mundo;
    private Villager npc;
    private final Queue<Runnable> passos = new ArrayDeque<>();
    private int tempo, carga, espera, particulas;
    private boolean machado, replantou, voltou;
    private String aviso = "", apagada;

    @Override public void onEnable() {
        Bukkit.getScheduler().runTaskLater(this, () -> executar(this::iniciar), 20);
    }

    private void executar(Runnable acao) {
        try { acao.run(); }
        catch (Throwable e) {
            getLogger().log(java.util.logging.Level.SEVERE, "MENU_HUTS FAIL", e);
            Bukkit.shutdown();
        }
    }

    private Block bloco(int x, int y, int z) { return mundo.getBlockAt(512 + x, 140 + y, 512 + z); }
    private Inventory bau() { return ((Chest)bloco(3, 0, 9).getState()).getInventory(); }
    private Hut armazem() { return plugin.huts.armazens(reino).getFirst(); }

    private void iniciar() {
        plugin = JavaPlugin.getPlugin(ReinosPlugin.class);
        mundo = Bukkit.getWorlds().getFirst();
        mundo.getChunkAt(32, 32).addPluginChunkTicket(this);
        mundo.setTime(2000);
        plugin.getConfig().set("cidadaos.rotina", "desligada");
        plugin.getConfig().set("cidadaos.exigir-casa", false);
        reino = plugin.armazem.reinos.get(ID);
        if (reino != null) {
            exigir(armazem().nivel() == 2 && plugin.estoqueBau.resumo(reino, armazem()).slots() == 54, "vínculo após reinício");
            exigir(bau().contains(Material.OAK_LOG, 3), "madeira após reinício");
            exigir(ArquivoHuts.carregar(plugin.getDataFolder().toPath().resolve("huts.yml")).doReino(ID).stream()
                .anyMatch(h -> h.tipo() == Hut.Tipo.LENHADOR && h.trabalhadores().contains(0)), "equipe após reinício");
            getLogger().info("MENU_HUTS PASS reinicio");
            Bukkit.shutdown();
            return;
        }
        reino = new Dados.Reino(ID, "Teste");
        reino.dono = DONO;
        reino.nivel = 2;
        reino.mundo = mundo.getName();
        reino.x = 520; reino.y = 140; reino.z = 520;
        reino.cotaVila = 100;
        // Definir o primeiro baú também recolhe a produção anterior da vila.
        reino.ultimaProducao = plugin.armazem.agora();
        plugin.armazem.reinos.put(ID, reino);
        var dono = new Dados.Jogador(DONO, "Sonda");
        dono.reino = ID;
        plugin.armazem.jogadores.put(DONO, dono);
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++)
            bloco(x, -1, z).setType(Material.GRASS_BLOCK);
        bloco(4, 0, 6).setType(Material.LECTERN);
        bloco(12, 0, 6).setType(Material.LECTERN);
        for (int x = 3; x <= 4; x++) {
            var data = (org.bukkit.block.data.type.Chest)Material.CHEST.createBlockData();
            data.setFacing(BlockFace.NORTH);
            data.setType(x == 3 ? Type.LEFT : Type.RIGHT);
            bloco(x, 0, 9).setBlockData(data, false);
        }
        bau().clear();
        bau().addItem(new ItemStack(Material.OAK_LOG, 16));
        plugin.vida.sincronizar();
        npc = plugin.vida.entidades(reino, "cidadao").stream().filter(e -> e.getPersistentDataContainer()
            .getOrDefault(plugin.vida.kIndice, PersistentDataType.INTEGER, -1) == 0).map(Villager.class::cast).findFirst().orElseThrow();
        npc.getPersistentDataContainer().set(plugin.vida.kProfissao, PersistentDataType.STRING, "FAZENDEIRO");
        npc.teleport(bloco(3, 0, 8).getLocation().add(0.5, 0, 0.5));
        menu = plugin.menuHuts;
        criarJogador();
        plugin.estoqueBau.comando(jogador, reino, new String[]{"estoque"});
        clicar(20);
        passos.add(() -> {
            interagir(bloco(3, 0, 9));
            exigir(plugin.estoqueBau.blocoBau(reino).equals(bloco(3, 0, 9)), "baú principal");
            plugin.estoqueBau.comando(jogador, reino, new String[]{"estoque", "area"});
            interagir(bloco(4, 0, 6));
            exigir(tela.getItem(11).getType() == Material.LIME_CONCRETE, "atalho de área");
            interagir(bloco(4, 0, 6));
        });
        clicar(14, 24, 13);
        passos.add(() -> {
            exigir(tela == null && particulas > 0 && plugin.huts.armazens(reino).isEmpty(), "prévia sem registro");
            interagir(bloco(4, 0, 6));
        });
        clicar(11, 21, 9);
        passos.add(() -> {
            interagir(bloco(4, 0, 9));
            exigir(plugin.estoqueBau.resumo(reino, armazem()).slots() == 54, "baú duplo");
            exigir(plugin.estoqueBau.totalDisponivel(reino, "madeira") == 16, "baú principal contado duas vezes");
        });
        apagarERefazer();
        passos.add(() -> {
            exigir(dica(16).contains("Agora: Só baús dentro da área") && dica(16).contains("Nível 2: Até 1 baú em anexo"), "ganho no painel: " + dica(16));
            clique(16);
        });
        passos.add(() -> {
            exigir(dica(11).contains("Agora: Só baús dentro da área") && dica(11).contains("Nível 2: Até 1 baú em anexo"), "ganho na confirmação: " + dica(11));
        });
        passos.add(() -> {
            reino.dono = UUID.randomUUID();
            clique(11);
        });
        passos.add(() -> {
            exigir(armazem().nivel() == 1 && bau().contains(Material.OAK_LOG, 16), "permissão");
            reino.dono = DONO;
            clique(11);
            clique(11);
        });
        passos.add(() -> {
            exigir(armazem().nivel() == 2 && !bau().contains(Material.OAK_LOG), "pagamento");
            bau().addItem(new ItemStack(Material.OAK_LOG, 16));
            bloco(4, 0, 20).setType(Material.LECTERN);
            interagir(bloco(4, 0, 20));
        });
        semGanho();
        passos.add(() -> interagir(bloco(12, 0, 6)));
        clicar(13, 15);
        passos.add(() -> {
            interagir(bloco(10, -1, 5));
            interagir(bloco(15, -1, 11));
        });
        clicar(11, 12, 0, 0);
        passos.add(() -> exigir(plugin.huts.areaLenhador(reino, npc) == null, "remoção"));
        clicar(0);
        passos.add(() -> {
            exigir(plugin.huts.areaLenhador(reino, npc).contem(525, 143, 520), "vínculo e altura");
            getLogger().info("MENU_HUTS PASS cadastro, equipe, permissao, bau duplo, pagamento");
            for (int i = 0; i < 54; i++) bau().setItem(i, new ItemStack(Material.STONE, 64));
            Block viga = bloco(14, 1, 8);
            var anterior = viga.getState();
            viga.setType(Material.OAK_LOG);
            plugin.trabalho.colocou(new org.bukkit.event.block.BlockPlaceEvent(viga, anterior, viga,
                new ItemStack(Material.OAK_LOG), jogador, true, EquipmentSlot.HAND));
            for (int i = 0; i < 3; i++) bloco(13, i, 8).setType(Material.OAK_LOG);
            for (int x = 12; x <= 14; x++) for (int z = 7; z <= 9; z++) bloco(x, 3, z).setType(Material.OAK_LEAVES);
        });
        Bukkit.getScheduler().runTaskTimer(this, () -> executar(() -> {
            if (!passos.isEmpty()) passos.remove().run();
            else observar();
        }), 2, 3);
    }

    /** O baú duplo do armazém também é o principal. Cada metade guarda 8 madeiras para provar que as duas continuam valendo. */
    private void apagarERefazer() {
        passos.add(() -> {
            bau().clear();
            for (int slot : new int[]{4, 40}) bau().setItem(slot, new ItemStack(Material.OAK_LOG, 8));
            apagada = armazem().id();
        });
        clicar(25);
        passos.add(() -> {
            reino.dono = UUID.randomUUID();
            clique(11);
        });
        passos.add(() -> {
            exigir(armazem().id().equals(apagada), "apagou sem permissão");
            reino.dono = DONO;
            clique(11);
            clique(11);
        });
        passos.add(() -> {
            exigir(plugin.huts.armazens(reino).isEmpty() && ArquivoHuts.carregar(plugin.getDataFolder().toPath().resolve("huts.yml"))
                .doReino(ID).isEmpty(), "construção não foi apagada");
            exigir(bloco(4, 0, 6).getType() == Material.LECTERN && bau().contains(Material.OAK_LOG, 16), "apagar mexeu nos blocos ou itens");
            exigir(plugin.estoqueBau.totalDisponivel(reino, "madeira") == 16, "baú principal perdeu a segunda metade");
            interagir(bloco(4, 0, 6));
        });
        refazer();
        passos.add(() -> {
            // Outra pessoa apaga pelo comando enquanto este painel está aberto.
            plugin.huts.comando(jogador, new String[]{"hut", "apagar", armazem().id()});
            exigir(plugin.huts.armazens(reino).isEmpty(), "comando apagar");
            clique(23);
        });
        passos.add(() -> {
            exigir(aviso.contains("não existe mais"), "painel de construção apagada: " + aviso);
            interagir(bloco(4, 0, 6));
        });
        refazer();
        passos.add(() -> getLogger().info("MENU_HUTS PASS apagar, permissao, bau duplo liberado e novo registro"));
    }

    private void refazer() {
        clicar(14, 24, 11, 21, 9);
        passos.add(() -> {
            interagir(bloco(4, 0, 9));
            exigir(!armazem().id().equals(apagada) && plugin.estoqueBau.resumo(reino, armazem()).slots() == 54, "novo armazém no mesmo lugar");
            exigir(plugin.estoqueBau.totalDisponivel(reino, "madeira") == 16, "madeira depois de refazer");
        });
    }

    /** Sede não ganha nada ao subir: o botão explica e não leva ao pagamento. */
    private void semGanho() {
        clicar(11, 11);
        passos.add(() -> {
            exigir(dica(16).contains("Melhoria ainda sem efeito nesta construção"), "sem ganho: " + dica(16));
            clique(16);
        });
        passos.add(() -> {
            exigir(dica(16).contains("Melhoria ainda sem efeito nesta construção") && bau().contains(Material.OAK_LOG, 16),
                "melhoria sem ganho abriu ou cobrou");
            clique(25);
        });
        clicar(11);
        passos.add(() -> {
            exigir(aviso.contains("Construção apagada"), "apagar a sede: " + aviso);
            bau().clear();
            getLogger().info("MENU_HUTS PASS ganho visivel e melhoria sem efeito bloqueada");
        });
    }

    private String dica(int slot) {
        exigir(tela != null && tela.getItem(slot) != null, "botão " + slot);
        var linhas = tela.getItem(slot).lore();
        return linhas == null ? "" : String.join(" | ", linhas.stream()
            .map(net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer.plainText()::serialize).toList());
    }

    private void observar() {
        tempo++;
        int atual = npc.getPersistentDataContainer().getOrDefault(new NamespacedKey(plugin, "carga_madeira"), PersistentDataType.INTEGER, 0);
        machado |= npc.getEquipment().getItemInMainHand().getType() == Material.IRON_AXE;
        replantou |= bloco(13, 0, 8).getType() == Material.OAK_SAPLING;
        if (npc.getX() > 520) carga = Math.max(carga, atual);
        boolean perto = npc.getLocation().distance(bloco(3, 0, 9).getLocation().add(0.5, 0, 0.5)) <= 2.1;
        if (carga > 0 && espera < 10) {
            exigir(atual == 3 && bloco(14, 1, 8).getType() == Material.OAK_LOG, "carga perdida ou viga cortada");
            if (perto && ++espera == 10) bau().setItem(0, null);
        }
        voltou |= espera == 10 && atual == 0 && perto;
        if (tempo % 40 == 0) getLogger().info("MENU_HUTS " + npc.getLocation() + " AI=" + npc.hasAI()
            + " path=" + npc.getPathfinder().hasPath() + " tick=" + npc.isTicking() + " tarefa=" + plugin.trabalho.estado(npc.getUniqueId())
            + " carga=" + carga + " voltou=" + voltou + " muda=" + replantou + " machado=" + machado);
        if (machado && replantou && carga == 3 && voltou && bau().contains(Material.OAK_LOG, 3)) {
            getLogger().info("MENU_HUTS PASS lenhador fisico, viga protegida, carga retida e entrega");
            plugin.armazem.salvar();
            Bukkit.shutdown();
        }
        exigir(tempo < 400, "tempo esgotado");
    }

    private void criarJogador() {
        vista = (InventoryView)Proxy.newProxyInstance(getClassLoader(), new Class[]{InventoryView.class}, (obj, m, a) -> switch (m.getName()) {
            case "getTopInventory", "getInventory" -> tela;
            case "getPlayer" -> jogador;
            case "convertSlot" -> a[0];
            case "getType" -> InventoryType.CHEST;
            default -> throw new UnsupportedOperationException(m.getName());
        });
        jogador = (Player)Proxy.newProxyInstance(getClassLoader(), new Class[]{Player.class}, (obj, m, a) -> switch (m.getName()) {
            case "getUniqueId" -> DONO;
            case "getGameMode" -> GameMode.SURVIVAL;
            case "getWorld" -> mundo;
            case "getTargetBlockExact" -> null;
            case "isOnline" -> true;
            case "isSneaking" -> false;
            case "getOpenInventory" -> vista;
            case "openInventory" -> { tela = (Inventory)a[0]; yield vista; }
            case "closeInventory" -> { tela = null; yield null; }
            case "spawnParticle" -> { particulas++; yield null; }
            case "sendActionBar", "sendMessage" -> { aviso = String.valueOf(a[0]); yield null; }
            default -> throw new UnsupportedOperationException(m.getName());
        });
    }

    private void interagir(Block b) {
        PlayerInteractEvent evento = new PlayerInteractEvent(jogador, Action.RIGHT_CLICK_BLOCK, null, b, BlockFace.UP, EquipmentSlot.HAND);
        menu.interagir(evento);
        exigir(evento.isCancelled(), "clique no bloco");
    }

    private void clicar(int... slots) { for (int i : slots) passos.add(() -> clique(i)); }

    private void clique(int i) {
        exigir(tela != null && tela.getItem(i) != null, "botão " + i);
        InventoryClickEvent evento = new InventoryClickEvent(vista, InventoryType.SlotType.CONTAINER, i, ClickType.LEFT, InventoryAction.PICKUP_ALL);
        menu.clicar(evento);
        exigir(evento.isCancelled(), "item de menu removível");
    }

    private static void exigir(boolean ok, String erro) {
        if (!ok) throw new IllegalStateException(erro);
    }
}
