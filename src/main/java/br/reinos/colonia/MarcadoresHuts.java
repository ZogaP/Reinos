package br.reinos.colonia;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.Lectern;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/** Marcadores de oficina reconhecidos pelo servidor e colocáveis como atris vanilla. */
public final class MarcadoresHuts implements Listener {
    private static final NamespacedKey TIPO = new NamespacedKey("reinos", "marcador_hut");

    public static String id(Hut.Tipo tipo) {
        return tipo.name().toLowerCase(Locale.ROOT);
    }

    public static NamespacedKey receita(Hut.Tipo tipo) {
        return new NamespacedKey("reinos", "marcador_" + id(tipo));
    }

    public static ItemStack item(Hut.Tipo tipo) {
        var pilha = new ItemStack(Material.LECTERN);
        pilha.editMeta(meta -> {
            meta.displayName(Component.text("Marcador de " + nome(tipo)));
            meta.getPersistentDataContainer().set(TIPO, PersistentDataType.STRING, id(tipo));
            var modelo = meta.getCustomModelDataComponent();
            modelo.setStrings(List.of(receita(tipo).toString()));
            meta.setCustomModelDataComponent(modelo);
        });
        return pilha;
    }

    private static String nome(Hut.Tipo tipo) {
        return switch (tipo) {
            case SEDE -> "Sede";
            case RESIDENCIA -> "Residência";
            case LENHADOR -> "Lenhador";
            case ARMAZEM -> "Armazém";
            case CONSTRUTOR -> "Construtor";
        };
    }

    static Material ingrediente(Hut.Tipo tipo) {
        return switch (tipo) {
            case SEDE -> Material.TORCH;
            case RESIDENCIA -> Material.WHITE_WOOL;
            case LENHADOR -> Material.WOODEN_AXE;
            case ARMAZEM -> Material.CHEST;
            case CONSTRUTOR -> Material.COBBLESTONE;
        };
    }

    public void iniciar(JavaPlugin plugin) {
        for (Hut.Tipo tipo : Hut.Tipo.values()) {
            var rec = new ShapelessRecipe(receita(tipo), item(tipo));
            rec.addIngredient(new RecipeChoice.ExactChoice(new ItemStack(Material.LECTERN)));
            rec.addIngredient(new RecipeChoice.ExactChoice(new ItemStack(ingrediente(tipo))));
            Bukkit.addRecipe(rec);
        }
        Bukkit.getPluginManager().registerEvents(this, plugin);
    }

    public static void removerReceitas() {
        for (Hut.Tipo tipo : Hut.Tipo.values()) Bukkit.removeRecipe(receita(tipo));
    }

    private static Hut.Tipo tipo(String id) {
        if (id == null) return null;
        for (Hut.Tipo tipo : Hut.Tipo.values()) if (id(tipo).equals(id)) return tipo;
        return null;
    }

    public static Hut.Tipo tipo(Block bloco) {
        return bloco != null && bloco.getType() == Material.LECTERN && bloco.getState() instanceof Lectern atril
            ? tipo(atril.getPersistentDataContainer().get(TIPO, PersistentDataType.STRING)) : null;
    }

    @EventHandler
    public void descobrir(PlayerJoinEvent evento) {
        evento.getPlayer().discoverRecipes(Arrays.stream(Hut.Tipo.values()).map(MarcadoresHuts::receita).toList());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void colocar(BlockPlaceEvent evento) {
        if (!evento.canBuild() || evento.getItemInHand().getType() != Material.LECTERN || !evento.getItemInHand().hasItemMeta()
            || !(evento.getBlockPlaced().getState() instanceof Lectern atril)) return;
        var tipo = tipo(evento.getItemInHand().getItemMeta().getPersistentDataContainer().get(TIPO, PersistentDataType.STRING));
        if (tipo == null) return;
        atril.getPersistentDataContainer().set(TIPO, PersistentDataType.STRING, id(tipo));
        atril.update(false, false);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void soltar(BlockDropItemEvent evento) {
        if (!(evento.getBlockState() instanceof Lectern atril)) return;
        var tipo = tipo(atril.getPersistentDataContainer().get(TIPO, PersistentDataType.STRING));
        if (tipo == null) return;
        for (var drop : evento.getItems()) {
            if (drop.getItemStack().getType() == Material.LECTERN) drop.setItemStack(item(tipo));
        }
    }
}
