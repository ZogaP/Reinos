import java.lang.reflect.Method;
import java.util.*;
import java.util.stream.Collectors;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import io.papermc.paper.datacomponent.DataComponentTypes;

/** Coloca cada peça da decoração A07 num Paper de verdade e confere depois do reinício. A aparência só se vê num cliente. */
public final class DecoracaoHomologacao extends JavaPlugin {
    @Override public void onEnable() { Bukkit.getScheduler().runTaskLater(this, this::rodar, 60); }

    private static void exigir(boolean ok, String erro) { if (!ok) throw new IllegalStateException(erro); }

    @SuppressWarnings("unchecked")
    private void rodar() {
        try {
            Object mundoPlugin = Bukkit.getPluginManager().getPlugin("ReinosMundo");
            Class<?> c = mundoPlugin.getClass();
            Object catalogo = c.getField("catalogo").get(mundoPlugin), itens = c.getField("itens").get(mundoPlugin), moveis = c.getField("moveis").get(mundoPlugin);
            var todos = (Map<String, Object>)catalogo.getClass().getField("itens").get(catalogo);
            List<String> ids = todos.entrySet().stream().filter(e -> e.getValue().toString().contains("\"colecao\":\"A07\"")).map(Map.Entry::getKey).sorted().toList();
            exigir(ids.size() == 52, "peças no catálogo: " + ids.size());
            World w = Bukkit.getWorlds().getFirst();
            for (int x = 0; x <= 14; x++) w.getChunkAt(x, 0).addPluginChunkTicket(this);
            boolean segunda = "reinicio".equals(System.getProperty("sonda.fase"));
            Method criar = itens.getClass().getMethod("criar", String.class, int.class);
            Method colocar = Arrays.stream(moveis.getClass().getDeclaredMethods()).filter(m -> m.getName().equals("colocar")).findFirst().orElseThrow();
            colocar.setAccessible(true);
            float[] giros = {0, 90, 180, 270};
            for (int i = 0; i < ids.size(); i++) {
                ItemStack it = (ItemStack)criar.invoke(itens, ids.get(i), 1);
                exigir(it.getType() == Material.PAPER && texto(it).equals("reinos_mundo:" + ids.get(i)) && !it.isDataOverridden(DataComponentTypes.ITEM_MODEL), "item " + ids.get(i));
                receita(w, itens, catalogo, ids.get(i));
                if (!segunda) colocar.invoke(moveis, w.getBlockAt(2 + i * 4, 120, 8), ids.get(i), todos.get(ids.get(i)), giros[i % 4]);
            }
            Bukkit.getScheduler().runTaskLater(this, () -> conferir(w, ids, giros, segunda), 40);
        } catch (Throwable e) { falhar(e); }
    }

    /** Monta a peça na bancada do jogo com materiais comuns: nenhuma outra receita pode responder no lugar. */
    @SuppressWarnings("unchecked")
    private static void receita(World w, Object itens, Object catalogo, String id) throws Exception {
        var r = (com.google.gson.JsonObject)((Map<String, Object>)catalogo.getClass().getField("receitas").get(catalogo)).get(id);
        exigir(r != null, "sem receita: " + id);
        ItemStack[] mesa = new ItemStack[9];
        for (int l = 0; l < 3; l++)
            for (int c = 0; c < 3; c++) {
                char s = r.getAsJsonArray("forma").get(l).getAsString().charAt(c);
                if (s != ' ') mesa[l * 3 + c] = new ItemStack(material(r.getAsJsonObject("legenda").get(String.valueOf(s)).getAsString()));
            }
        var achada = Bukkit.getCraftingRecipe(mesa, w);
        exigir(achada instanceof Keyed k && k.getKey().toString().equals("reinosmundo:" + id), id + " na bancada deu " + (achada instanceof Keyed k ? k.getKey() : achada));
        exigir(id.equals(itens.getClass().getMethod("id", ItemStack.class).invoke(itens, achada.getResult())), "resultado de " + id);
        var pista = (List<NamespacedKey>)itens.getClass().getMethod("reveladasPor", Material.class).invoke(itens, material(r.get("descoberta").getAsString()));
        exigir(pista.stream().anyMatch(k -> k.getKey().equals(id)), id + " não aparece no livro com " + r.get("descoberta"));
    }

    private static String texto(ItemStack it) {
        var d = it.getData(DataComponentTypes.CUSTOM_MODEL_DATA);
        return d == null || d.strings().isEmpty() ? "" : d.strings().getFirst();
    }

    /** Peça e item feitos antes desta versão ganham a reserva; com o pack de outra versão, tudo volta ao formato que ele entende. */
    private void antigos(World w, String id) throws Exception {
        var plugin = (JavaPlugin)Bukkit.getPluginManager().getPlugin("ReinosMundo");
        Object itens = plugin.getClass().getField("itens").get(plugin), moveis = plugin.getClass().getField("moveis").get(plugin);
        Method criar = itens.getClass().getMethod("criar", String.class, int.class);
        Method atualizar = itens.getClass().getDeclaredMethod("atualizar", ItemStack.class);
        atualizar.setAccessible(true);
        ItemStack novo = (ItemStack)criar.invoke(itens, id, 3);
        plugin.getConfig().set("pack.url", "http://localhost/outro.zip");
        plugin.getConfig().set("pack.sha1", "0000");
        ItemStack antigo = (ItemStack)criar.invoke(itens, id, 3);
        exigir(texto(antigo).isEmpty() && antigo.getData(DataComponentTypes.ITEM_MODEL).asString().equals("reinos_mundo:" + id), "pack de outra versão: " + antigo);
        plugin.getConfig().set("pack.url", "");
        plugin.getConfig().set("pack.sha1", "");
        exigir((boolean)atualizar.invoke(itens, antigo) && antigo.equals(novo) && !(boolean)atualizar.invoke(itens, antigo), "item antigo não virou o novo");
        ItemStack comum = new ItemStack(Material.PAPER);
        exigir(!(boolean)atualizar.invoke(itens, comum) && comum.equals(new ItemStack(Material.PAPER)), "papel comum mudou");
        Block b = w.getBlockAt(2, 120, 8);
        var d = w.getNearbyEntities(b.getLocation().add(.5, .5, .5), .9, .9, .9).stream().filter(ItemDisplay.class::isInstance).map(ItemDisplay.class::cast).findFirst().orElseThrow();
        ItemStack certo = d.getItemStack(), velho = new ItemStack(Material.PAPER);
        velho.setData(DataComponentTypes.ITEM_MODEL, net.kyori.adventure.key.Key.key("reinos_mundo", "movel/" + id));
        d.setItemStack(velho);
        moveis.getClass().getMethod("varrerMundos").invoke(moveis);
        exigir(d.getItemStack().equals(certo), "peça antiga no mundo não ganhou reserva");
        getLogger().info("DECORACAO RESERVA itens e peças antigas atualizados");
    }

    private static Material material(String nome) {
        if (!nome.startsWith("#")) return Material.valueOf(nome);
        return Bukkit.getTag(Tag.REGISTRY_ITEMS, NamespacedKey.minecraft(nome.substring(1).toLowerCase()), Material.class).getValues().stream().sorted().skip(1).findFirst().orElseThrow();
    }

    private void conferir(World w, List<String> ids, float[] giros, boolean segunda) {
        try {
            for (int i = 0; i < ids.size(); i++) {
                Block b = w.getBlockAt(2 + i * 4, 120, 8);
                var perto = w.getNearbyEntities(b.getLocation().add(.5, .5, .5), .9, .9, .9);
                var d = perto.stream().filter(ItemDisplay.class::isInstance).map(ItemDisplay.class::cast).toList();
                exigir(d.size() == 1 && perto.stream().filter(Interaction.class::isInstance).count() == 1, ids.get(i) + " com " + perto.size() + " entidades");
                ItemStack visto = d.getFirst().getItemStack();
                exigir(texto(visto).equals("reinos_mundo:movel/" + ids.get(i)) && visto.getType() != Material.PAPER && !visto.isDataOverridden(DataComponentTypes.ITEM_MODEL), "modelo de " + ids.get(i) + ": " + visto);
                float dif = Math.abs(d.getFirst().getYaw() - giros[i % 4]) % 360;
                exigir(Math.min(dif, 360 - dif) < 1, "giro de " + ids.get(i) + ": " + d.getFirst().getYaw());
            }
            if (!segunda) antigos(w, ids.getFirst());
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "mundo verificar");
            getLogger().info("DECORACAO PASS " + (segunda ? "reinicio" : "novo") + " " + ids.stream().map(s -> s.split("_")[0]).collect(Collectors.groupingBy(s -> s, TreeMap::new, Collectors.counting())));
            w.save();
            Bukkit.shutdown();
        } catch (Throwable e) { falhar(e); }
    }

    private void falhar(Throwable e) {
        getLogger().log(java.util.logging.Level.SEVERE, "DECORACAO FAIL", e);
        Bukkit.shutdown();
    }
}
