package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Raca;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Equippable;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/**
 * Aparência Renaissance escolhida pelo jogador para um equipamento comum que ele já tem.
 * Só troca modelo e textura: atributos, encantamentos, desgaste e nome ficam como estão.
 */
public final class Visuais implements Listener, TabExecutor {
   public record Visual(String id, String nome, Raca raca, String grupo, String equipamento) {}

   private final ReinosPlugin p;
   private final NamespacedKey chave;
   private final Map<String, Visual> catalogo = new LinkedHashMap<>();

   public Visuais(ReinosPlugin p) {
      this.p = p;
      this.chave = new NamespacedKey(p, "visual");
      try (InputStreamReader in = new InputStreamReader(Objects.requireNonNull(p.getResource("visuais.json")), StandardCharsets.UTF_8)) {
         this.catalogo.putAll(ler(JsonParser.parseReader(in).getAsJsonObject()));
      } catch (Exception e) {
         throw new IllegalStateException("Catálogo de visuais inválido", e);
      }
   }

   public static Map<String, Visual> ler(JsonObject json) {
      Map<String, Visual> lidos = new LinkedHashMap<>();
      for (var e : json.entrySet()) {
         JsonObject d = e.getValue().getAsJsonObject();
         lidos.put(e.getKey(), new Visual(e.getKey(), d.get("nome").getAsString(), Raca.valueOf(d.get("raca").getAsString()),
            d.get("grupo").getAsString(), d.has("equipamento") ? d.get("equipamento").getAsString() : null));
      }
      return lidos;
   }

   public static boolean serve(String grupo, Material m) {
      return switch (grupo) {
         case "espada" -> Tag.ITEMS_SWORDS.isTagged(m);
         case "machado" -> Tag.ITEMS_AXES.isTagged(m);
         case "picareta" -> Tag.ITEMS_PICKAXES.isTagged(m);
         case "lanca" -> Tag.ITEMS_SPEARS.isTagged(m);
         case "martelo" -> m == Material.MACE;
         case "escudo" -> m == Material.SHIELD;
         case "arco" -> m == Material.BOW;
         case "tridente" -> m == Material.TRIDENT;
         case "elmo" -> Tag.ITEMS_HEAD_ARMOR.isTagged(m);
         case "peitoral" -> Tag.ITEMS_CHEST_ARMOR.isTagged(m);
         case "calcas" -> Tag.ITEMS_LEG_ARMOR.isTagged(m);
         case "botas" -> Tag.ITEMS_FOOT_ARMOR.isTagged(m);
         default -> false;
      };
   }

   public String atual(ItemStack it) {
      return it == null || it.isEmpty() || !it.hasItemMeta() ? null : it.getItemMeta().getPersistentDataContainer().get(this.chave, PersistentDataType.STRING);
   }

   /** Armas raciais, itens do Mundo e de outros plugins têm modelo próprio e ficam de fora. */
   public boolean comum(ItemStack it) {
      return it != null && !it.isEmpty() && (this.atual(it) != null
         || !it.isDataOverridden(DataComponentTypes.ITEM_MODEL) && !it.isDataOverridden(DataComponentTypes.EQUIPPABLE));
   }

   public boolean aplicar(ItemStack it, String id) {
      Visual v = this.catalogo.get(id);
      if (v == null || !this.comum(it) || !serve(v.grupo(), it.getType())) {
         return false;
      }
      this.remover(it);
      it.setData(DataComponentTypes.ITEM_MODEL, Key.key("reinos", "visual/" + id));
      Equippable eq = it.getData(DataComponentTypes.EQUIPPABLE);
      if (eq != null && (v.equipamento() != null || "elmo".equals(v.grupo()))) {
         // Sem camada de armadura, o cliente desenha o modelo 3D do elmo na cabeça.
         it.setData(DataComponentTypes.EQUIPPABLE, eq.toBuilder().assetId(v.equipamento() == null ? null : Key.key("reinos", v.equipamento())).build());
      }
      it.editMeta(m -> m.getPersistentDataContainer().set(this.chave, PersistentDataType.STRING, id));
      return true;
   }

   public boolean remover(ItemStack it) {
      if (this.atual(it) == null) {
         return false;
      }
      it.editMeta(m -> m.getPersistentDataContainer().remove(this.chave));
      it.resetData(DataComponentTypes.ITEM_MODEL);
      it.resetData(DataComponentTypes.EQUIPPABLE);
      return true;
   }

   private boolean ligado() {
      return this.p.getConfig().getBoolean("renaissance.visuais", true) && this.p.servidorPack.renaissance();
   }

   /** Com a função desligada, o item volta ao modelo normal para não apontar para um pack que não o tem. */
   private void limpar(Inventory inv) {
      for (int i = 0; i < inv.getSize(); i++) {
         ItemStack it = inv.getItem(i);
         if (this.atual(it) != null) {
            this.remover(it);
            inv.setItem(i, it);
         }
      }
   }

   @EventHandler(priority = EventPriority.MONITOR)
   public void entrou(PlayerJoinEvent e) {
      if (!this.ligado()) {
         this.limpar(e.getPlayer().getInventory());
         this.limpar(e.getPlayer().getEnderChest());
      }
   }

   @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
   public void abriu(InventoryOpenEvent e) {
      if (!this.ligado() && e.getInventory().getHolder(false) != null) {
         this.limpar(e.getInventory());
      }
   }

   private Raca raca(Player pl) {
      return this.p.armazem.jogador(pl.getUniqueId(), pl.getName()).raca;
   }

   private boolean permitido(Player pl, Visual v) {
      return v.raca() == this.raca(pl) || this.p.getConfig().getBoolean("renaissance.visuais-de-qualquer-raca", false);
   }

   private List<Visual> opcoes(Player pl) {
      ItemStack it = pl.getInventory().getItemInMainHand();
      return !this.comum(it) ? List.of() : this.catalogo.values().stream().filter(v -> this.permitido(pl, v) && serve(v.grupo(), it.getType())).toList();
   }

   @Override
   public boolean onCommand(CommandSender s, Command c, String l, String[] a) {
      if (!(s instanceof Player pl)) {
         s.sendMessage("Use dentro do jogo.");
         return true;
      }
      if (!this.ligado()) {
         pl.sendMessage(Component.text("Os visuais Renaissance estão desligados neste servidor.", NamedTextColor.RED));
         return true;
      }
      ItemStack it = pl.getInventory().getItemInMainHand();
      if (a.length > 0 && a[0].equalsIgnoreCase("remover")) {
         boolean tirou = this.remover(it);
         if (tirou) {
            pl.getInventory().setItemInMainHand(it);
         }
         pl.sendMessage(Component.text(tirou ? "O item voltou ao visual original." : "Segure um item com visual Renaissance.", tirou ? NamedTextColor.GREEN : NamedTextColor.RED));
         return true;
      }
      List<Visual> opcoes = this.opcoes(pl);
      if (a.length == 0) {
         if (opcoes.isEmpty()) {
            pl.sendMessage(Component.text("Segure uma arma, ferramenta, escudo ou armadura comum que combine com a sua raça.", NamedTextColor.YELLOW));
         } else {
            pl.sendMessage(Component.text("Escolha o visual do item na sua mão. Só a aparência muda.", NamedTextColor.GOLD));
            for (Visual v : opcoes) {
               pl.sendMessage(Component.text("• " + v.nome(), NamedTextColor.AQUA).clickEvent(ClickEvent.runCommand("/visual " + v.id())));
            }
            pl.sendMessage(Component.text("• Voltar ao original", NamedTextColor.GRAY).clickEvent(ClickEvent.runCommand("/visual remover")));
         }
         return true;
      }
      String id = a[0].toLowerCase(Locale.ROOT);
      Visual v = opcoes.stream().filter(o -> o.id().equals(id)).findFirst().orElse(null);
      if (v == null || !this.aplicar(it, id)) {
         pl.sendMessage(Component.text("Esse visual não serve para o item na sua mão ou não é da sua raça.", NamedTextColor.RED));
         return true;
      }
      pl.getInventory().setItemInMainHand(it);
      pl.sendMessage(Component.text("Visual aplicado: " + v.nome() + ". Para desfazer, use /visual remover.", NamedTextColor.GREEN));
      return true;
   }

   @Override
   public List<String> onTabComplete(CommandSender s, Command c, String l, String[] a) {
      if (a.length != 1 || !(s instanceof Player pl)) {
         return List.of();
      }
      List<String> r = new ArrayList<>(this.opcoes(pl).stream().map(Visual::id).toList());
      r.add("remover");
      return r.stream().filter(x -> x.startsWith(a[0].toLowerCase(Locale.ROOT))).toList();
   }
}
