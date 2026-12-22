package br.reinos.servico;

import br.reinos.ReinosPlugin;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.papermc.paper.datacomponent.DataComponentTypes;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Map.Entry;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.persistence.PersistentDataType;

public final class ItensSistemas implements Listener {
   private final ReinosPlugin p;
   public final NamespacedKey chave;
   public final NamespacedKey volume;
   private final JsonObject itens;
   private final List<NamespacedKey> receitas = new ArrayList<>();

   public ItensSistemas(ReinosPlugin p) {
      this.p = p;
      this.chave = new NamespacedKey(p, "item_sistema");
      this.volume = new NamespacedKey(p, "sangue_volume");

      try (InputStreamReader in = new InputStreamReader(Objects.requireNonNull(p.getResource("sistemas.json")), StandardCharsets.UTF_8)) {
         this.itens = JsonParser.parseReader(in).getAsJsonObject().getAsJsonObject("itens");
      } catch (Exception var10) {
         throw new IllegalStateException("Catálogo de sistemas inválido", var10);
      }

      for (Entry<String, JsonElement> entrada : this.itens.entrySet()) {
         JsonObject d = entrada.getValue().getAsJsonObject();
         if (d.has("receita")) {
            JsonObject r = d.getAsJsonObject("receita");
            NamespacedKey k = new NamespacedKey(p, entrada.getKey());
            ShapedRecipe receita = new ShapedRecipe(k, this.criar(entrada.getKey()));
            receita.shape(r.getAsJsonArray("forma").asList().stream().map(JsonElement::getAsString).toArray(String[]::new));
            r.getAsJsonObject("legenda")
               .entrySet()
               .forEach(ex -> receita.setIngredient(((String)ex.getKey()).charAt(0), Material.valueOf(((JsonElement)ex.getValue()).getAsString())));
            Bukkit.removeRecipe(k);
            if (Bukkit.addRecipe(receita)) {
               this.receitas.add(k);
            }
         }
      }
   }

   public String id(ItemStack item) {
      return item != null && item.hasItemMeta() ? item.getItemMeta().getPersistentDataContainer().get(this.chave, PersistentDataType.STRING) : null;
   }

   public int sangue(ItemStack item) {
      return item != null && item.hasItemMeta()
         ? Math.max(
            0, Math.min(capacidade(this.id(item)), item.getItemMeta().getPersistentDataContainer().getOrDefault(this.volume, PersistentDataType.INTEGER, 0))
         )
         : 0;
   }

   public static int capacidade(String id) {
      return "frasco_sangue".equals(id) ? 25 : ("balde_sangue".equals(id) ? 100 : 0);
   }

   public ItemStack criar(String id) {
      return this.criar(id, capacidade(id));
   }

   public ItemStack criar(String id, int sangue) {
      JsonObject d = this.itens.getAsJsonObject(id);
      if (d == null) {
         throw new IllegalArgumentException(id);
      } else {
         ItemStack item = new ItemStack(Material.valueOf(d.get("base").getAsString()));
         item.editMeta(meta -> {
            meta.displayName(Component.text(d.get("nome").getAsString(), NamedTextColor.DARK_RED));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.text(d.get("descricao").getAsString(), NamedTextColor.GRAY));
            meta.getPersistentDataContainer().set(this.chave, PersistentDataType.STRING, id);
            if (capacidade(id) > 0) {
               int valor = Math.max(0, Math.min(capacidade(id), sangue));
               meta.getPersistentDataContainer().set(this.volume, PersistentDataType.INTEGER, valor);
               lore.add(Component.text("Sangue: " + valor + "/" + capacidade(id), NamedTextColor.RED));
            }

            meta.lore(lore);
            if (meta instanceof PotionMeta pocao) {
               pocao.setColor(Color.fromRGB(125, 8, 24));
            }
         });
         item.setData(DataComponentTypes.MAX_STACK_SIZE, 1);
         item.setData(DataComponentTypes.ITEM_MODEL, Key.key("reinos", "sistemas/" + id));
         return item;
      }
   }

   public static void entregar(Player pl, ItemStack item) {
      pl.getInventory().addItem(new ItemStack[]{item}).values().forEach(s -> pl.getWorld().dropItemNaturally(pl.getLocation(), s));
   }

   @EventHandler
   public void entrou(PlayerJoinEvent e) {
      e.getPlayer().discoverRecipes(this.receitas);
   }

   @EventHandler(
      priority = EventPriority.HIGH
   )
   public void receita(PrepareItemCraftEvent e) {
      if (e.getRecipe() instanceof Keyed k && this.receitas.contains(k.getKey())) {
         for (ItemStack i : e.getInventory().getMatrix()) {
            if (this.id(i) != null) {
               e.getInventory().setResult(null);
               return;
            }
         }
      } else {
         for (ItemStack ix : e.getInventory().getMatrix()) {
            if (this.id(ix) != null) {
               e.getInventory().setResult(null);
               return;
            }
         }
      }
   }

   @EventHandler(
      priority = EventPriority.LOW,
      ignoreCancelled = true
   )
   public void colocar(BlockPlaceEvent e) {
      if (this.id(e.getItemInHand()) != null && (!"balde_sangue".equals(this.id(e.getItemInHand())) || e.getBlockPlaced().getType() != Material.WATER)) {
         e.setCancelled(true);
      }
   }
}
