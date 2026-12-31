import br.reinos.ReinosPlugin;
import br.reinos.colonia.*;
import br.reinos.modelo.Dados;
import java.lang.reflect.Proxy;
import java.util.*;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Barrel;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/** Mundo descartável. Só a entrada do jogador é sintética. O Paper executa inventários, eventos e NPC. */
public final class ObrasHutHomologacao extends JavaPlugin {
    private static final String ID = "teste-obra";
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
    private final Map<Location, Material> previas = new HashMap<>();
    private ProjetoHut projeto;
    private int tempo, pausa;
    private boolean retomada, progressoVisivel;

    @Override public void onEnable() {
        Bukkit.getScheduler().runTaskLater(this, () -> executar(this::iniciar), 20);
    }

    private void executar(Runnable acao) {
        try { acao.run(); }
        catch (Throwable e) {
            getLogger().log(java.util.logging.Level.SEVERE, "OBRAS_HUT FAIL", e);
            Bukkit.shutdown();
        }
    }

    private Block bloco(int x, int y, int z) { return mundo.getBlockAt(512 + x, 140 + y, 512 + z); }
    private Inventory bau() { return ((Barrel)bloco(1, 0, 2).getState()).getInventory(); }
    private Block atril() { return bloco(9, 0, 11); }
    private Block local(ProjetoHut.Peca p) {
        var q = p.local();
        return mundo.getBlockAt(q.x(), q.y(), q.z());
    }

    private void iniciar() {
        plugin = JavaPlugin.getPlugin(ReinosPlugin.class);
        menu = plugin.menuHuts;
        mundo = Bukkit.getWorlds().getFirst();
        for (int x = 32; x <= 33; x++) for (int z = 32; z <= 33; z++) mundo.getChunkAt(x, z).addPluginChunkTicket(this);
        mundo.setTime(2000);
        plugin.getConfig().set("cidadaos.rotina", "desligada");
        plugin.getConfig().set("cidadaos.exigir-casa", false);
        plugin.getConfig().set("cidadaos.fisicos-maximo", 1);
        criarJogador();
        reino = plugin.armazem.reinos.get(ID);
        retomada = reino != null;
        if (!retomada) {
            reino = new Dados.Reino(ID, "Teste");
            reino.dono = DONO;
            reino.nivel = 2;
            reino.fundadoEm = 123;
            reino.mundo = mundo.getName();
            reino.x = 520; reino.y = 140; reino.z = 520;
            reino.ultimaProducao = plugin.armazem.agora();
            plugin.armazem.reinos.put(ID, reino);
            var dono = new Dados.Jogador(DONO, "Sonda");
            dono.reino = ID;
            plugin.armazem.jogadores.put(DONO, dono);
            for (int x = 0; x < 32; x++) for (int z = 0; z < 20; z++)
                bloco(x, -1, z).setType(Material.GRASS_BLOCK);
            atril().setType(Material.LECTERN);
            bloco(1, 0, 2).setType(Material.BARREL);
            reino.bauEstoque = "513,140,514";
        }
        var inicial = new ProjetoHut(ID, 123, DONO, mundo.getUID(), 521, 140, 523, Hut.Tipo.CONSTRUTOR, 0);
        projeto = inicial.girar();
        plugin.vida.sincronizar();
        npc = plugin.vida.entidades(reino, "cidadao").stream().filter(e -> e.getPersistentDataContainer()
            .getOrDefault(plugin.vida.kIndice, PersistentDataType.INTEGER, -1) == 0).map(Villager.class::cast).findFirst().orElseThrow();
        if (!retomada) {
            npc.teleport(bloco(2, 0, 3).getLocation().add(0.5, 0, 0.5));
            var marcador = (org.bukkit.block.Lectern)atril().getState();
            var chave = new NamespacedKey(plugin, "marcador_hut");
            marcador.getPersistentDataContainer().set(chave, PersistentDataType.STRING, "construtor");
            exigir(marcador.update(), "marcador");
            interagir(atril());
            exigir(tela.getItem(11) == null && tela.getItem(15) != null, "marcador de profissão");
            marcador.getPersistentDataContainer().remove(chave);
            exigir(marcador.update(), "atril simples");
            interagir(atril());
            exigir(tela.getItem(15) != null && tela.getItem(16) == null, "posto agrícola oferecido sem planta");
            clicar(15);
            passos.add(() -> {
                conferirPrevia(inicial);
                interagir(atril());
                exigir(previas.isEmpty(), "limpeza");
            });
            clicar(13);
            passos.add(() -> {
                conferirPrevia(projeto);
                local(projeto.pecas().getFirst()).setType(Material.DIAMOND_BLOCK);
                interagir(atril());
                exigir(tela.getItem(22).getType() == Material.RED_CONCRETE, "obstáculo");
                exigir(local(projeto.pecas().getFirst()).getType() == Material.DIAMOND_BLOCK, "bloco alheio");
                local(projeto.pecas().getFirst()).setType(Material.AIR);
            });
            clicar(20);
            passos.add(() -> interagir(atril()));
            var carga = new NamespacedKey(plugin, "carga_minerio");
            passos.add(() -> npc.getPersistentDataContainer().set(carga, PersistentDataType.INTEGER, 1));
            clicar(22);
            passos.add(() -> {
                exigir(tela.getItem(0) == null, "cidadão em entrega oferecido para a obra");
                npc.getPersistentDataContainer().remove(carga);
            });
            clicar(49, 22, 0);
            passos.add(() -> exigir(tela.getItem(13).getType() == Material.BRICKS, "ordem"));
            clicar(20, 11);
            passos.add(() -> {
                exigir(tela == null && feitas() == 0, "cancelamento");
                interagir(atril());
            });
            clicar(15);
            passos.add(() -> interagir(atril()));
            clicar(13);
            passos.add(() -> interagir(atril()));
            clicar(22, 0);
        } else if (oficina() != null) {
            conferirFinal();
            interagir(atril());
            exigir(tela.getItem(25).getType() == Material.RED_DYE && tela.getItem(29) == null,
                "painel da oficina pronta com remoção do registro e sem obra pendente");
            for (var p : projeto.pecas()) for (var parte : p.partes()) {
                var q = parte.local();
                exigir(mundo.getBlockAt(q.x(), q.y(), q.z()).getBlockData().matches(projeto.dados(p, parte)), "estado de " + p);
            }
            residencia(new ProjetoHut(ID, 123, DONO, mundo.getUID(), 536, 140, 520, Hut.Tipo.RESIDENCIA, 0));
            return;
        } else {
            exigir(feitas() >= 3 && feitas() < 10, "obra parcial");
            conferirCusto();
            interagir(atril());
            exigir(tela.getItem(13).getType() == Material.BRICKS, "painel após reinício");
        }
        Bukkit.getScheduler().runTaskTimer(this, () -> executar(() -> {
            if (!passos.isEmpty()) passos.remove().run();
            else observar();
        }), 2, 3);
    }

    private void conferirPrevia(ProjetoHut planta) {
        exigir(tela == null && previas.size() == planta.pecas().stream().mapToInt(p -> p.partes().size()).sum(), "tamanho da prévia");
        for (var p : planta.pecas()) for (var parte : p.partes()) {
            var q = parte.local();
            Block b = mundo.getBlockAt(q.x(), q.y(), q.z());
            exigir(previas.get(b.getLocation()) == p.material(), "giro da prévia");
            exigir(b.getType().isAir(), "prévia alterou o mundo");
        }
    }

    /** A planta precisa valer na vistoria do próprio jogo, em qualquer direção, só com a cama do jogador. */
    private void residencia(ProjetoHut casa) {
        // Um pedido feito durante outra vistoria é descartado sem resposta.
        if (plugin.evolucao.examinando(reino)) {
            Bukkit.getScheduler().runTaskLater(this, () -> executar(() -> residencia(casa)), 5);
            return;
        }
        Map<Block, BlockData> blocos = new LinkedHashMap<>();
        for (var p : casa.pecas()) for (var parte : p.partes()) {
            var q = parte.local();
            blocos.put(mundo.getBlockAt(q.x(), q.y(), q.z()), casa.dados(p, parte));
        }
        String frente = List.of("north", "east", "south", "west").get(casa.giro());
        for (String metade : List.of("head", "foot")) {
            var q = casa.ponto(-1, 0, metade.equals("head") ? 4 : 3);
            blocos.put(mundo.getBlockAt(q.x(), q.y(), q.z()), Material.WHITE_BED.createBlockData(
                "[part=" + metade + ",facing=" + List.of("south", "west", "north", "east").get(casa.giro()) + "]"));
        }
        blocos.forEach((b, dados) -> b.setBlockData(dados, false));
        plugin.evolucao.examinar(reino, exame -> executar(() -> {
            var resumo = plugin.evolucao.resumoMoradias(reino);
            exigir(resumo.residencias() == 1 && resumo.camas() == 1, "residência recusada, frente " + frente + ": " + resumo);
            blocos.keySet().forEach(b -> b.setType(Material.AIR, false));
            if (casa.giro() < 3) Bukkit.getScheduler().runTaskLater(this, () -> executar(() -> residencia(casa.girar())), 5);
            else passar("oficina, cidadão e saldo persistiram. Residência aceita nas quatro direções");
        }), true);
    }

    private Hut oficina() { return plugin.huts.posto(reino, npc, Hut.Tipo.CONSTRUTOR); }

    private int feitas() {
        int n = 0;
        for (var parte : projeto.pecas()) {
            if (local(parte).getType() == parte.material()) n++;
            else exigir(local(parte).getType().isAir(), "material inesperado");
        }
        return n;
    }

    private void conferirCusto() {
        int n = feitas();
        for (String recurso : List.of("madeira", "pedra")) {
            long gasto = projeto.pecas().stream().limit(n).filter(p -> p.recurso().equals(recurso)).count();
            Material tipo = recurso.equals("madeira") ? Material.OAK_LOG : Material.COBBLESTONE;
            int saldo = bau().all(tipo).values().stream().mapToInt(ItemStack::getAmount).sum();
            exigir(saldo == 128 - gasto, "saldo " + recurso + " " + saldo + " após " + n);
        }
    }

    private void conferirFinal() {
        exigir(feitas() == projeto.pecas().size(), "blocos");
        exigir(oficina().nivel() == 1 && oficina().area().equals(projeto.area()), "registro da oficina");
        exigir(!plugin.construtor.ocupadoEmObra(npc.getUniqueId()), "liberação");
        conferirCusto();
    }

    private void observar() {
        tempo++;
        if (!retomada && tempo <= 10) {
            exigir(feitas() == 0, "trabalho sem estoque");
            if (tempo == 10) for (int i = 0; i < 2; i++)
                bau().addItem(new ItemStack(Material.OAK_LOG, 64), new ItemStack(Material.COBBLESTONE, 64));
            return;
        }
        if (tempo % 40 == 0) getLogger().info("OBRAS_HUT blocos=" + feitas() + " NPC=" + npc.getLocation());
        if (retomada && pausa < 10) {
            Block futuro = local(projeto.pecas().getLast());
            if (pausa == 0) futuro.setType(Material.DIAMOND_BLOCK);
            exigir(futuro.getType() == Material.DIAMOND_BLOCK, "obstáculo sobrescrito");
            exigir(bau().contains(Material.COBBLESTONE, 125), "cobrança durante bloqueio");
            if (++pausa == 10) futuro.setType(Material.AIR);
            return;
        }
        if (retomada && tela != null && tela.getItem(0).getType() == Material.LIME_STAINED_GLASS_PANE)
            progressoVisivel = true;
        if (!retomada && feitas() >= 3) {
            exigir(npc.getLocation().distance(bloco(6, 0, 11).getLocation().add(0.5, 0, 0.5)) <= 1.05, "caminhada");
            exigir(plugin.construtor.ocupadoEmObra(npc.getUniqueId()), "reserva do NPC");
            conferirCusto();
            passar("prévia, giro, bloqueio, cancelamento, pausa sem estoque, caminhada e obra parcial");
        } else if (retomada && oficina() != null) {
            exigir(progressoVisivel, "progresso no painel");
            conferirFinal();
            passar("bloqueio em obra, retomada, " + feitas() + " blocos, custo exato e vínculo");
        }
        exigir(tempo < 600, "tempo esgotado");
    }

    private void passar(String detalhe) {
        plugin.armazem.salvar();
        getLogger().info("OBRAS_HUT PASS " + detalhe);
        Bukkit.shutdown();
    }

    private void criarJogador() {
        vista = (InventoryView)Proxy.newProxyInstance(getClassLoader(), new Class[]{InventoryView.class}, (obj, m, a) -> switch (m.getName()) {
            case "getTopInventory", "getInventory" -> tela == null ? bau() : tela;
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
            case "sendBlockChange" -> {
                Material tipo = ((BlockData)a[1]).getMaterial();
                if (tipo.isAir()) previas.remove(a[0]);
                else previas.put((Location)a[0], tipo);
                yield null;
            }
            case "spawnParticle", "sendActionBar", "sendMessage" -> null;
            default -> throw new UnsupportedOperationException(m.getName());
        });
    }

    private void interagir(Block b) {
        PlayerInteractEvent evento = new PlayerInteractEvent(jogador, Action.RIGHT_CLICK_BLOCK, new ItemStack(Material.STICK), b, BlockFace.UP, EquipmentSlot.HAND);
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
