import br.reinos.ReinosPlugin;
import br.reinos.modelo.*;
import br.reinos.regras.Brasao;
import br.reinos.servico.Brasoes;
import java.lang.reflect.Proxy;
import java.nio.file.*;
import java.util.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.BannerMeta;
import org.bukkit.plugin.java.JavaPlugin;

/** Escolha de brasão de ponta a ponta. Só o jogador é sintético. */
public final class BrasoesHomologacao extends JavaPlugin {
    private static final String ID = "teste-brasao";
    private ReinosPlugin plugin;
    private World mundo;
    private Dados.Reino reino, vizinho;
    private Sujeito dono, membro, outro;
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
                try {
                    if (m.getName().equals("getItemInMainHand")) return mochila.getItem(0) == null ? new ItemStack(Material.AIR) : mochila.getItem(0);
                    if (m.getName().equals("setItemInMainHand")) { mochila.setItem(0, (ItemStack)a[0]); return null; }
                    return Inventory.class.getMethod(m.getName(), m.getParameterTypes()).invoke(mochila, a); }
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
                case "getLocation" -> new Location(mundo, 512, 140, 512);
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

        String lore(int slot) {
            ItemStack i = tela.getItem(slot);
            return i == null || i.lore() == null ? "" : String.join("~", i.lore().stream().map(BrasoesHomologacao::texto).toList());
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
            getLogger().log(java.util.logging.Level.SEVERE, "BRASOES FAIL", e);
            passos.clear();
            Bukkit.shutdown();
        }
    }

    private static String texto(Component c) { return c == null ? "" : PlainTextComponentSerializer.plainText().serialize(c); }
    private void ok(String nome) { getLogger().info("BRASOES PASS " + nome); }
    private static void exigir(boolean ok, String erro) { if (!ok) throw new IllegalStateException(erro); }
    private static final int VERMELHA = 9 + DyeColor.RED.ordinal(), AZUL = 9 + DyeColor.BLUE.ordinal();

    private Dados.Reino novoReino(String id, String nome, int x) {
        var r = new Dados.Reino(id, nome);
        r.nivel = 2; r.mundo = mundo.getName(); r.x = x; r.y = 140; r.z = 520;
        r.ultimaProducao = plugin.armazem.agora();
        plugin.armazem.reinos.put(id, r);
        return r;
    }

    private void iniciar() throws Exception {
        plugin = JavaPlugin.getPlugin(ReinosPlugin.class);
        mundo = Bukkit.getWorlds().getFirst();
        Path arquivo = plugin.getDataFolder().toPath().resolve("brasoes.yml");
        boolean segunda = plugin.armazem.reinos.containsKey(ID);
        reino = segunda ? plugin.armazem.reinos.get(ID) : novoReino(ID, "Vila da Sonda", 520);
        vizinho = segunda ? plugin.armazem.reinos.get("teste-vizinho") : novoReino("teste-vizinho", "Vizinho", 5000);
        dono = new Sujeito("SondaDono", ID); membro = new Sujeito("SondaMembro", ID); outro = new Sujeito("SondaOutro", vizinho.id);
        reino.dono = dono.id; reino.membros.add(dono.id); reino.membros.add(membro.id);
        vizinho.dono = outro.id; vizinho.membros.add(outro.id);
        if (segunda) {
            plugin.getConfig().set(Brasoes.CHAVE, true);
            exigir(plugin.brasoes.de(reino).equals(new Brasao("dragao", DyeColor.RED, DyeColor.BLUE)), "não voltou: " + plugin.brasoes.de(reino));
            ok("brasao volta depois do reinicio");
            Bukkit.shutdown();
            return;
        }
        exigir(Brasao.SIMBOLOS.stream().map(s -> plugin.brasoes.item(new Brasao(s, DyeColor.RED, DyeColor.BLUE), false).getItemMeta() instanceof BannerMeta m ? m.getPatterns() : List.of()).distinct().count() == 20, "dois símbolos com o mesmo desenho no estandarte");
        passos.add(() -> {
            dono.reino("brasao");
            exigir(dono.tela == null && dono.aviso.contains("desligada"), "deveria nascer desligado: " + dono.aviso);
            plugin.getConfig().set(Brasoes.CHAVE, true);
            membro.reino("brasao");
            exigir(membro.item(Brasoes.PANO).isEmpty() && membro.item(Brasoes.GUARDAR).isEmpty() && !membro.item(Brasoes.ESTANDARTE).isEmpty(), "membro com botões de soberano");
            ok("desligado por padrao e membro so consulta");
            dono.reino("brasao");
            exigir(plugin.brasoes.de(reino).equals(Brasao.daRaca(plugin.vida.racaDo(reino) == null ? 0 : plugin.vida.racaDo(reino).ordinal())), "sem escolha deveria ser o da raça");
            dono.clicar(Brasoes.PANO);
        });
        passos.add(() -> dono.clicar(AZUL));
        passos.add(() -> dono.clicar(Brasoes.DETALHE));
        passos.add(() -> dono.clicar(AZUL));
        passos.add(() -> {
            exigir(dono.item(Brasoes.GUARDAR).startsWith("Ainda não") && dono.lore(Brasoes.GUARDAR).contains("cores diferentes") && !Files.exists(arquivo), "cores iguais: " + dono.item(Brasoes.GUARDAR));
            dono.clicar(Brasoes.PANO);
        });
        passos.add(() -> dono.clicar(VERMELHA));
        passos.add(() -> dono.clicar(Brasoes.SIMBOLO));
        passos.add(() -> dono.clicar(9 + Brasao.SIMBOLOS.indexOf("dragao")));
        passos.add(() -> { exigir(!Files.exists(arquivo), "gravou antes de guardar"); for (int i = 0; i < 3; i++) dono.clicar(Brasoes.GUARDAR); });
        passos.add(() -> {
            exigir(plugin.brasoes.de(reino).equals(new Brasao("dragao", DyeColor.RED, DyeColor.BLUE)) && Files.readString(arquivo).contains("dragao;RED;BLUE"), "não guardou: " + plugin.brasoes.de(reino));
            ok("cores iguais recusadas; simbolo e cores guardados so no botao");
            outro.reino("brasao");
            outro.clicar(Brasoes.PANO);
        });
        passos.add(() -> outro.clicar(VERMELHA));
        passos.add(() -> outro.clicar(Brasoes.DETALHE));
        passos.add(() -> outro.clicar(AZUL));
        passos.add(() -> outro.clicar(Brasoes.SIMBOLO));
        passos.add(() -> outro.clicar(9 + Brasao.SIMBOLOS.indexOf("dragao")));
        passos.add(() -> {
            exigir(outro.lore(Brasoes.GUARDAR).contains("já é de Vila da Sonda"), "copiou o vizinho: " + outro.lore(Brasoes.GUARDAR));
            ok("dois reinos nao ficam iguais");
            // Sem material, com material errado e com o certo.
            dono.clicar(Brasoes.ESTANDARTE);
        });
        passos.add(() -> {
            exigir(dono.aviso.contains("estandarte liso"), "sem estandarte: " + dono.aviso);
            dono.mochila.setItem(0, new ItemStack(Material.RED_BANNER, 2));
            dono.clicar(Brasoes.ESTANDARTE);
        });
        passos.add(() -> {
            exigir(dono.aviso.contains("Falta 1 corante") && dono.mochila.getItem(0).getAmount() == 2, "sem corante: " + dono.aviso);
            dono.mochila.setItem(5, new ItemStack(Material.BLUE_DYE, 3));
            for (int i = 0; i < 4; i++) dono.clicar(Brasoes.ESTANDARTE);
        });
        passos.add(() -> {
            long prontos = Arrays.stream(dono.mochila.getContents()).filter(i -> i != null && i.getItemMeta() instanceof BannerMeta m && m.numberOfPatterns() > 1).count();
            exigir(prontos == 1 && dono.mochila.getItem(0).getAmount() == 1 && dono.mochila.getItem(5).getAmount() == 2, "cópia: " + Arrays.toString(dono.mochila.getContents()));
            ok("copia gasta um estandarte e um corante, uma vez por clique");
            reino.dono = membro.id;
            dono.clicar(Brasoes.PANO);
        });
        passos.add(() -> {
            exigir(dono.tela == null, "ex-soberano continuou na tela");
            reino.dono = dono.id;
            for (ClickType t : ClickType.values()) { membro.reino("brasao"); exigir(membro.clique(4, t) && membro.clique(60, t), "não cancelou " + t); }
            exigir(membro.mochila.isEmpty(), "ícone virou item");
            ok("perda do trono fecha a tela e nenhum icone vira item");
            plugin.armazem.salvar();
            Bukkit.shutdown();
        });
        Bukkit.getScheduler().runTaskTimer(this, () -> { if (!passos.isEmpty()) executar(passos.remove()); }, 2, 3);
    }
}
