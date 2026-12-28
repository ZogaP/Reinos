import br.reinos.ReinosPlugin;
import br.reinos.colonia.*;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Atualização e volta com os dois plugins, em mundo descartável. Compilada contra o JAR antigo e usada nas quatro partidas:
 * antigo grava, novo lê e melhora, reinicio confere, volta abre com o JAR antigo de novo.
 */
public final class AtualizacaoHomologacao extends JavaPlugin {
    private static final String ID = "teste-atualizacao";
    private static final UUID DONO = UUID.fromString("7b3f0b52-2f6e-4a52-9c86-0d1a5d0a4c11");
    private final String fase = System.getProperty("sonda.fase");
    private ReinosPlugin plugin;
    private World mundo;
    private Dados.Reino reino;
    private RegistroHuts registro;
    private String aviso = "";

    private interface Passo { void rodar() throws Exception; }

    @Override public void onEnable() {
        Bukkit.getWorlds().getFirst().getChunkAt(32, 32).addPluginChunkTicket(this);
        // O mundo de teste não tem casas nem expediente.
        var config = JavaPlugin.getPlugin(ReinosPlugin.class).getConfig();
        config.set("cidadaos.exigir-casa", false);
        config.set("cidadaos.rotina", "desligada");
        Bukkit.getScheduler().runTaskLater(this, () -> passo(this::preparar), 40);
        Bukkit.getScheduler().runTaskLater(this, () -> passo(this::conferir), 260);
    }

    private void passo(Passo p) {
        try { p.rodar(); }
        catch (Throwable t) {
            getLogger().log(java.util.logging.Level.SEVERE, "ATUALIZACAO FAIL " + fase, t);
            Bukkit.shutdown();
        }
    }

    private static void exigir(boolean certo, String erro) { if (!certo) throw new IllegalStateException(erro); }
    private Block bloco(int x, int y, int z) { return mundo.getBlockAt(512 + x, 140 + y, 512 + z); }
    private Inventory bau() { return ((Container)bloco(3, 0, 3).getState()).getInventory(); }

    private int conta(Material m) { return bau().all(m).values().stream().mapToInt(ItemStack::getAmount).sum(); }

    private String armas() {
        List<String> l = new ArrayList<>();
        for (Raca r : Raca.values()) for (int n = 1; n <= 4; n++) {
            ItemStack it = plugin.armas.criar(r, n);
            var at = it.getData(io.papermc.paper.datacomponent.DataComponentTypes.ATTRIBUTE_MODIFIERS);
            String atributos = at == null ? "" : at.modifiers().stream().map(m -> m.attribute().key() + " " + m.modifier() + " " + m.getGroup()).sorted().toList().toString();
            it.resetData(io.papermc.paper.datacomponent.DataComponentTypes.ATTRIBUTE_MODIFIERS);
            l.add(r + " " + n + " " + it.getType() + it.getItemMeta().getAsComponentString() + atributos);
        }
        return String.join("\n", l);
    }

    private String cidadaos() {
        return plugin.vida.entidades(reino, "cidadao").stream().map(Entity::getUniqueId).map(UUID::toString).sorted().toList().toString();
    }

    private void preparar() throws Exception {
        plugin = JavaPlugin.getPlugin(ReinosPlugin.class);
        mundo = Bukkit.getWorlds().getFirst();
        exigir(Bukkit.getPluginManager().isPluginEnabled("Reinos") && Bukkit.getPluginManager().isPluginEnabled("ReinosMundo"), "os dois plugins precisam estar ligados");
        var campo = plugin.huts.getClass().getDeclaredField("registro");
        campo.setAccessible(true);
        registro = (RegistroHuts)campo.get(plugin.huts);
        reino = plugin.armazem.reinos.get(ID);
        exigir((reino == null) == fase.equals("antigo"), "reino salvo na fase " + fase);
        if (reino != null) return;
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) bloco(x, -1, z).setType(Material.GRASS_BLOCK);
        bloco(3, 0, 3).setType(Material.BARREL);
        bloco(1, 0, 1).setType(Material.LECTERN);
        reino = new Dados.Reino(ID, "Vila da Atualização");
        reino.dono = DONO;
        reino.membros.add(DONO);
        reino.nivel = 2;
        reino.mundo = mundo.getName();
        reino.x = 520; reino.y = 140; reino.z = 520;
        reino.fundadoEm = 123;
        reino.ultimaProducao = plugin.armazem.agora();
        reino.tesouro = 777.25;
        reino.bauEstoque = "515,140,515";
        plugin.armazem.reinos.put(ID, reino);
        var dono = new Dados.Jogador(DONO, "Sonda");
        dono.reino = ID;
        dono.raca = Raca.ORC;
        dono.classe = br.reinos.modelo.Classe.values()[0];
        dono.coroasIniciaisRecebidas = true;
        dono.coroas = 55.5;
        dono.aventura.xp = 321;
        plugin.armazem.jogadores.put(DONO, dono);
        ItemStack marcado = new ItemStack(Material.DIAMOND_SWORD);
        marcado.editMeta(m -> m.displayName(net.kyori.adventure.text.Component.text("Herança")));
        bau().addItem(new ItemStack(Material.OAK_LOG, 40), new ItemStack(Material.SPRUCE_PLANKS, 7), marcado);
        registro.registrar(new Hut("hut-antiga", ID, mundo.getName(), Hut.Tipo.ARMAZEM, 513, 140, 513, 1,
            Area.entre(512, 139, 512, 516, 145, 516), List.of(), List.of()));
        registro.registrar(new Hut("hut-lenhador", ID, mundo.getName(), Hut.Tipo.LENHADOR, 530, 140, 530, 3,
            Area.entre(528, 139, 528, 534, 145, 534), List.of(1), List.of()));
        ArquivoHuts.salvar(plugin.getDataFolder().toPath().resolve("huts.yml"), registro);
        plugin.vida.sincronizar();
    }

    private void conferir() throws Exception {
        Path retrato = Path.of("retrato-armas.txt"), gente = Path.of("retrato-cidadaos.txt");
        var dono = plugin.armazem.jogadores.get(DONO);
        if (fase.equals("antigo")) {
            exigir(!cidadaos().equals("[]"), "o JAR antigo não criou cidadãos");
            Files.writeString(retrato, armas());
            Files.writeString(gente, cidadaos());
        } else {
            exigir(armas().equals(Files.readString(retrato)), "uma das 80 armas mudou");
            exigir(cidadaos().equals(Files.readString(gente)), "cidadãos trocados: " + cidadaos());
            exigir(dono != null && dono.raca == Raca.ORC && dono.coroas == 55.5 && dono.aventura.xp == 321 && reino.tesouro >= 777.25,
                "jogador ou tesouro: " + (dono == null ? null : dono.raca + " " + dono.coroas + " xp " + dono.aventura.xp) + " tesouro " + reino.tesouro);
            exigir(conta(Material.SPRUCE_PLANKS) == 7 && bau().contains(Material.DIAMOND_SWORD), "itens variados do baú");
            var lenhador = registro.obter("hut-lenhador").orElseThrow();
            exigir(lenhador.nivel() == 3 && lenhador.trabalhadores().equals(List.of(1)), "lenhador salvo pelo JAR antigo");
            exigir(plugin.servidorPack != null && plugin.getCommand("poder") != null && plugin.getCommand("habilidades") != null && plugin.getCommand("pet") != null, "comandos anteriores");
        }
        if (fase.equals("novo")) {
            exigir(registro.obter("hut-antiga").orElseThrow().nivel() == 1 && conta(Material.OAK_LOG) == 40, "armazém antes da melhoria");
            Player jogador = (Player)Proxy.newProxyInstance(getClassLoader(), new Class[]{Player.class}, (o, m, a) -> switch (m.getName()) {
                case "getUniqueId" -> DONO;
                case "sendMessage" -> { aviso = String.valueOf(a[0]); yield null; }
                default -> throw new UnsupportedOperationException(m.getName());
            });
            plugin.huts.comando(jogador, new String[]{"hut", "melhorar", "hut-antiga"});
            exigir(registro.obter("hut-antiga").orElseThrow().nivel() == 2 && conta(Material.OAK_LOG) == 24, "melhoria: " + aviso);
        } else if (!fase.equals("antigo")) {
            exigir(registro.obter("hut-antiga").orElseThrow().nivel() == 2 && conta(Material.OAK_LOG) == 24, "melhoria perdida em " + fase);
        }
        plugin.armazem.salvar();
        getLogger().info("ATUALIZACAO PASS " + fase + " armas=80 cidadaos=" + plugin.vida.entidades(reino, "cidadao").size());
        Bukkit.shutdown();
    }
}
