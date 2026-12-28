import br.reinos.ReinosPlugin;
import br.reinos.colonia.*;
import br.reinos.modelo.Dados;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.plugin.java.JavaPlugin;

/** Mundo descartável. Só o jogador é sintético: telas, eventos, baú, comandos e arquivos são do Paper e do Reinos. */
public final class PainelHutsHomologacao extends JavaPlugin {
    private static final String ID = "teste-painel-huts", OUTRO = "teste-painel-vizinho";
    private ReinosPlugin plugin;
    private World mundo;
    private Dados.Reino reino;
    private RegistroHuts registro;
    private Path huts;
    private Sujeito dono, membro, fora;
    private final Queue<Caso> passos = new ArrayDeque<>();

    private interface Caso { void rodar() throws Exception; }

    private final class Sujeito {
        final UUID id;
        final String nome;
        final Inventory mochila = Bukkit.createInventory(null, 36);
        Inventory tela;
        int abertas;
        String aviso = "";
        final InventoryView vista;
        final Player jogador;

        Sujeito(String nome, String reinoId) {
            this.nome = nome;
            id = UUID.nameUUIDFromBytes(nome.getBytes());
            var dados = new Dados.Jogador(id, nome);
            dados.reino = reinoId;
            plugin.armazem.jogadores.put(id, dados);
            PlayerInventory inv = (PlayerInventory)Proxy.newProxyInstance(getClassLoader(), new Class[]{PlayerInventory.class}, (o, m, a) -> {
                try { return Inventory.class.getMethod(m.getName(), m.getParameterTypes()).invoke(mochila, a); }
                catch (java.lang.reflect.InvocationTargetException e) { throw e.getCause(); }
            });
            vista = (InventoryView)Proxy.newProxyInstance(getClassLoader(), new Class[]{InventoryView.class}, (o, m, a) -> switch (m.getName()) {
                case "getTopInventory" -> tela == null ? mochila : tela; // sem tela aberta, o cliente mostra a mochila
                case "getInventory" -> (int)a[0] < 54 ? tela : mochila;
                case "getBottomInventory" -> inv;
                case "getPlayer" -> jogador();
                case "convertSlot" -> (int)a[0] < 54 ? a[0] : (int)a[0] - 54;
                case "getType" -> InventoryType.CHEST;
                default -> throw new UnsupportedOperationException(m.getName());
            });
            jogador = (Player)Proxy.newProxyInstance(getClassLoader(), new Class[]{Player.class}, (o, m, a) -> switch (m.getName()) {
                case "getUniqueId" -> id;
                case "getName" -> nome;
                case "getGameMode" -> GameMode.SURVIVAL;
                case "getWorld" -> mundo;
                case "getLocation" -> bloco(0, 0, 0).getLocation();
                case "getInventory" -> inv;
                case "hasPermission", "isSneaking" -> false;
                case "isOnline" -> true;
                case "getOpenInventory" -> vista;
                case "openInventory" -> { tela = (Inventory)a[0]; abertas++; yield vista; }
                case "closeInventory" -> { tela = null; yield null; }
                case "sendActionBar", "sendMessage" -> { aviso = a[0] instanceof Component c ? texto(c) : String.valueOf(a[0]); yield null; }
                case "equals" -> o == a[0];
                case "hashCode" -> id.hashCode();
                case "toString" -> nome;
                default -> throw new UnsupportedOperationException(m.getName());
            });
        }

        Player jogador() { return jogador; }

        void reino(String... args) { plugin.getCommand("reino").getExecutor().onCommand(jogador, plugin.getCommand("reino"), "reino", args); }

        /** Dispara pelo gerenciador de eventos, como um clique de cliente. */
        boolean clique(int slot, ClickType tipo) {
            var e = new InventoryClickEvent(vista, InventoryType.SlotType.CONTAINER, slot, tipo, InventoryAction.PICKUP_ALL, tipo == ClickType.NUMBER_KEY ? 3 : -1);
            Bukkit.getPluginManager().callEvent(e);
            return e.isCancelled();
        }

        void clicar(int slot) {
            exigir(tela != null && tela.getItem(slot) != null, nome + " sem botão " + slot);
            exigir(clique(slot, ClickType.LEFT), "clique não cancelado em " + slot);
        }

        String item(int slot) {
            ItemStack i = tela == null ? null : tela.getItem(slot);
            return i == null || i.isEmpty() ? "" : texto(i.getItemMeta().displayName());
        }
    }

    @Override public void onEnable() { Bukkit.getScheduler().runTaskLater(this, () -> executar(this::iniciar), 20); }

    private void executar(Caso caso) {
        try { caso.rodar(); }
        catch (Throwable e) {
            getLogger().log(java.util.logging.Level.SEVERE, "PAINEL_HUTS FAIL", e);
            passos.clear();
            Bukkit.shutdown();
        }
    }

    private static String texto(Component c) { return c == null ? "" : PlainTextComponentSerializer.plainText().serialize(c); }
    private Block bloco(int x, int y, int z) { return mundo.getBlockAt(512 + x, 140 + y, 512 + z); }
    private Inventory bau() { return ((Container)bloco(3, 0, 3).getState()).getInventory(); }
    private void ok(String nome) { getLogger().info("PAINEL_HUTS PASS " + nome); }
    private static void exigir(boolean ok, String erro) { if (!ok) throw new IllegalStateException(erro); }

    /** Tudo que o painel não pode mudar: arquivo, saldo virtual, baú, tesouro e níveis. */
    private String retrato() throws Exception {
        return Files.readString(huts) + reino.estoque + Arrays.toString(bau().getContents()) + reino.tesouro + reino.nivel + registro.doReino(ID);
    }

    private void iniciar() throws Exception {
        plugin = JavaPlugin.getPlugin(ReinosPlugin.class);
        mundo = Bukkit.getWorlds().getFirst();
        mundo.getChunkAt(32, 32).addPluginChunkTicket(this);
        plugin.getConfig().set("cidadaos.rotina", "desligada");
        huts = plugin.getDataFolder().toPath().resolve("huts.yml");
        var campo = plugin.huts.getClass().getDeclaredField("registro");
        campo.setAccessible(true);
        registro = (RegistroHuts)campo.get(plugin.huts);
        reino = plugin.armazem.reinos.get(ID);
        boolean segunda = reino != null;
        if (!segunda) {
            reino = novoReino(ID, "Vila da Sonda");
            novoReino(OUTRO, "Vizinho");
        }
        dono = new Sujeito("SondaDono", ID);
        membro = new Sujeito("SondaMembro", ID);
        fora = new Sujeito("SondaFora", null);
        reino.dono = dono.id;
        if (segunda) {
            reinicio();
        } else {
            bloco(3, 0, 3).setType(Material.BARREL);
            bloco(1, 0, 1).setType(Material.LECTERN);
            reino.membros.add(dono.id);
            reino.membros.add(membro.id);
            reino.tesouro = 1250.5;
            reino.bauEstoque = "515,140,515";
            bau().addItem(new ItemStack(Material.OAK_LOG, 40));
            hut("hut-sede", Hut.Tipo.SEDE, 0, 3, List.of(), List.of());
            hut("hut-lenhador", Hut.Tipo.LENHADOR, 1, 2, List.of(0), List.of());
            hut("hut-armazem", Hut.Tipo.ARMAZEM, 2, 1, List.of(), List.of());
            for (int i = 3; i < 33; i++) hut("hut-casa-" + i, Hut.Tipo.RESIDENCIA, i, 1 + i % 5, List.of(), List.of());
            ArquivoHuts.salvar(huts, registro);
            primeira();
        }
        Bukkit.getScheduler().runTaskTimer(this, () -> { if (!passos.isEmpty()) executar(passos.remove()); }, 2, 3);
    }

    private Dados.Reino novoReino(String id, String nome) {
        var r = new Dados.Reino(id, nome);
        r.nivel = 2;
        r.mundo = mundo.getName();
        r.x = id.equals(ID) ? 520 : 5000; r.y = 140; r.z = 520;
        r.ultimaProducao = plugin.armazem.agora();
        plugin.armazem.reinos.put(id, r);
        return r;
    }

    private void hut(String id, Hut.Tipo tipo, int i, int nivel, List<Integer> equipe, List<String> baus) {
        int x = 700 + i * 4;
        registro.registrar(new Hut(id, ID, mundo.getName(), tipo, x, 64, 520, nivel, Area.entre(x, 64, 520, x + 2, 70, 522), equipe, baus));
    }

    private void primeira() {
        passos.add(() -> {
            dono.reino("hut", "painel");
            exigir(dono.tela == null && dono.aviso.contains("desligado"), "piloto deveria nascer desligado: " + dono.aviso);
            plugin.getConfig().set(PainelHuts.CHAVE, true);
            fora.reino("hut", "painel");
            exigir(fora.tela == null && fora.aviso.contains("reino"), "visitante abriu o painel");
            ok("desligado por padrao e fechado para visitante");
            dono.reino("hut", "painel");
            membro.reino("hut", "painel");
            exigir(dono.item(1).contains("Nível 2 · Vila") && dono.item(3).equals("População: 6")
                && dono.item(5).contains("1250,50") && dono.item(7).equals("Construções: 33"),
                "indicadores: " + dono.item(1) + "|" + dono.item(3) + "|" + dono.item(5) + "|" + dono.item(7));
            exigir(membro.item(7).equals(dono.item(7)), "membro vê outra contagem");
            exigir(dono.item(18).startsWith("Sede") && !dono.item(44).isEmpty() && dono.item(48).isEmpty() && !dono.item(50).isEmpty(), "página 1");
            despejar("lista", dono.tela);
            ok("indicadores para soberano e membro");
        });
        passos.add(() -> {
            String antes = retrato();
            ItemStack icone = dono.tela.getItem(18).clone();
            for (ClickType tipo : ClickType.values())
                for (int slot : new int[]{0, 5, 18, 53, 60}) {
                    if (tipo == ClickType.LEFT || tipo == ClickType.RIGHT) { if (slot != 0 && slot != 5 && slot != 60) continue; }
                    exigir(dono.clique(slot, tipo), "não cancelou " + tipo + " no slot " + slot);
                }
            for (Set<Integer> slots : List.of(Set.of(0, 1, 18), Set.of(60, 61))) {
                Map<Integer, ItemStack> novos = new HashMap<>();
                for (int s : slots) novos.put(s, new ItemStack(Material.DIAMOND));
                var arrasto = new InventoryDragEvent(dono.vista, null, new ItemStack(Material.DIAMOND, 3), false, novos);
                Bukkit.getPluginManager().callEvent(arrasto);
                exigir(arrasto.isCancelled(), "arraste passou");
            }
            exigir(icone.equals(dono.tela.getItem(18)) && dono.mochila.isEmpty() && antes.equals(retrato()), "clique mudou algo");
            ok("todo tipo de clique e arraste cancelado, sem item no jogador");
        });
        // Cinco cliques no mesmo tique abrem uma tela só.
        passos.add(() -> { dono.abertas = 0; for (int i = 0; i < 5; i++) dono.clicar(50); });
        passos.add(() -> {
            exigir(dono.abertas == 1 && dono.item(49).equals("Página 2 de 2") && dono.item(50).isEmpty(), "clique repetido: " + dono.abertas + " " + dono.item(49));
            dono.clicar(14);
        });
        passos.add(() -> { exigir(dono.item(18).startsWith("Lenhador") && dono.item(19).isEmpty(), "filtro"); dono.clicar(18); });
        passos.add(() -> {
            exigir(dono.item(13).equals("Lenhador · Nível 2 de 5") && dono.item(29).equals("Equipe: 1") && dono.item(31).equals("Em ordem") && dono.item(1).isEmpty(), "detalhe: " + dono.item(31));
            despejar("detalhe", dono.tela);
            ok("clique repetido, paginas, filtro e detalhe");
            // Outra tela muda a construção enquanto esta está aberta.
            plugin.huts.comando(dono.jogador, new String[]{"hut", "melhorar", "hut-lenhador"});
            exigir(dono.aviso.contains("recusada"), "nível do reino deveria impedir: " + dono.aviso);
            plugin.huts.comando(dono.jogador, new String[]{"hut", "remover", "hut-lenhador", "0"});
            dono.clicar(31);
        });
        passos.add(() -> {
            exigir(dono.item(29).equals("Equipe: 0") && dono.item(31).contains("Falta escolher"), "detalhe não releu: " + dono.item(29));
            plugin.huts.comando(dono.jogador, new String[]{"hut", "apagar", "hut-lenhador"});
            dono.clicar(31);
        });
        passos.add(() -> {
            exigir(dono.aviso.contains("não existe mais") && dono.item(7).equals("Construções: 32"), "construção apagada: " + dono.aviso + " " + dono.item(7));
            ok("mudanca e remocao concorrentes");
            // Membro perde o vínculo com a tela aberta.
            plugin.armazem.jogadores.get(membro.id).reino = OUTRO;
            membro.clicar(18);
        });
        passos.add(() -> {
            exigir(membro.tela == null, "ex-membro continuou navegando");
            plugin.armazem.jogadores.get(membro.id).reino = ID;
            membro.reino("hut", "painel");
            plugin.painelHuts.fechar(List.of(dono.jogador, membro.jogador, fora.jogador));
            exigir(dono.tela == null && membro.tela == null, "tela aberta ao desligar o plugin");
            ok("saida do reino e desligamento fecham a tela");
        });
        passos.add(() -> { membro.reino("hut", "painel"); membro.clicar(46); });
        passos.add(() -> {
            exigir(membro.item(9).contains("•") && membro.item(20).isEmpty() && membro.item(24).isEmpty(), "estoque do membro: " + membro.item(9) + membro.item(20));
            membro.tela = null;
            ok("atalho do estoque abre sem botoes de soberano para o membro");
        });
        passos.add(this::retiradas);
        passos.add(() -> {
            plugin.armazem.salvar();
            Files.writeString(getDataFolder().toPath().getParent().resolve("retrato-painel.txt"), registro.doReino(ID).toString());
            Bukkit.shutdown();
        });
    }

    private int soma(Inventory i, Material m) { return i.all(m).values().stream().mapToInt(ItemStack::getAmount).sum(); }

    /** Não é código da A06. Registra o comportamento atual de /reino retirar e depositar para a proposta de permissões. */
    private void retiradas() {
        reino.estoque.clear();
        fora.reino("retirar", "madeira", "5");
        exigir(fora.mochila.isEmpty() && soma(bau(), Material.OAK_LOG) == 40, "visitante retirou");
        dono.reino("retirar", "madeira", "-5");
        exigir(dono.mochila.isEmpty() && soma(bau(), Material.OAK_LOG) == 40, "quantidade negativa");
        for (int i = 0; i < 6; i++) { dono.reino("retirar", "madeira", "10"); membro.reino("retirar", "madeira", "10"); }
        int total = soma(dono.mochila, Material.OAK_LOG) + soma(membro.mochila, Material.OAK_LOG);
        exigir(total == 40 && soma(bau(), Material.OAK_LOG) == 0, "retirada repetida criou ou perdeu itens: " + total);
        ok("retirada repetida por duas pessoas conserva 40 de 40");
        getLogger().info("PAINEL_HUTS ATUAL membro comum retirou " + soma(membro.mochila, Material.OAK_LOG) + " toras sem autorizacao do soberano");
        dono.mochila.clear();
        bau().clear();
        dono.mochila.addItem(new ItemStack(Material.OAK_PLANKS, 4));
        dono.reino("depositar");
        dono.reino("retirar", "madeira", "4");
        getLogger().info("PAINEL_HUTS ATUAL 4 tabuas (1 tora) depositadas voltaram como " + soma(dono.mochila, Material.OAK_LOG) + " toras");
        dono.mochila.clear();
        dono.mochila.addItem(new ItemStack(Material.WHEAT, 3));
        dono.reino("depositar");
        dono.reino("retirar", "comida", "3");
        getLogger().info("PAINEL_HUTS ATUAL 3 trigos (1 pao) depositados voltaram como " + soma(dono.mochila, Material.BREAD) + " paes");
        try {
            dono.reino("retirar", "madeira", "abc");
            getLogger().info("PAINEL_HUTS ATUAL quantidade em texto: " + dono.aviso);
        } catch (NumberFormatException e) {
            getLogger().info("PAINEL_HUTS ATUAL quantidade em texto lanca NumberFormatException no comando");
        }
    }

    private void reinicio() {
        passos.add(() -> {
            String antes = Files.readString(getDataFolder().toPath().getParent().resolve("retrato-painel.txt"));
            exigir(registro.doReino(ID).toString().equals(antes), "huts mudaram no reinício");
            plugin.getConfig().set(PainelHuts.CHAVE, true);
            membro.reino("hut", "painel");
            exigir(membro.item(7).equals("Construções: 32") && membro.item(5).contains("1250,50"), "indicadores após reinício: " + membro.item(7) + membro.item(5));
            ok("reinicio preserva construcoes e indicadores");
            Bukkit.shutdown();
        });
    }

    /** Conteúdo real da tela, usado para desenhar a prévia sem cliente. */
    private void despejar(String nome, Inventory tela) {
        for (int i = 0; i < tela.getSize(); i++) {
            ItemStack item = tela.getItem(i);
            if (item == null || item.isEmpty()) continue;
            List<String> lore = item.lore() == null ? List.of() : item.lore().stream().map(PainelHutsHomologacao::texto).toList();
            getLogger().info("TELA|" + nome + "|" + i + "|" + item.getType() + "|" + item.getAmount() + "|" + texto(item.getItemMeta().displayName()) + "|" + String.join("~", lore));
        }
    }
}
