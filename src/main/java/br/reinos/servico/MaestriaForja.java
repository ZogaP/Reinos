package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.bukkit.block.data.Ageable;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerFishEvent.State;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

public final class MaestriaForja implements Listener, CommandExecutor {
   private final ReinosPlugin p;
   private final File arquivo;
   public final NamespacedKey kQualidade;
   private final Map<UUID, EnumMap<MaestriaForja.Profissao, Integer>> xpMapa = new HashMap<>();

   public MaestriaForja(ReinosPlugin p) {
      this.p = p;
      this.arquivo = new File(p.getDataFolder(), "profissoes.yml");
      this.kQualidade = new NamespacedKey(p, "qualidade_forja");
   }

   public void iniciar() {
      this.carregar();
      Bukkit.getPluginManager().registerEvents(this, this.p);
   }

   public static int nivelDeXp(int xp) {
      int n = 1;

      while (n < 20 && xp >= limiar(n + 1)) {
         n++;
      }

      return n;
   }

   public static int limiar(int nivel) {
      int n = Math.max(1, nivel) - 1;
      return 40 * n + 15 * n * n;
   }

   public int xp(UUID u, MaestriaForja.Profissao pr) {
      return this.xpMapa.computeIfAbsent(u, k -> new EnumMap<>(MaestriaForja.Profissao.class)).getOrDefault(pr, 0);
   }

   public int nivel(UUID u, MaestriaForja.Profissao pr) {
      return nivelDeXp(this.xp(u, pr));
   }

   private void ganharXp(Player pl, MaestriaForja.Profissao pr, int ganho) {
      if (ganho > 0) {
         EnumMap<MaestriaForja.Profissao, Integer> m = this.xpMapa.computeIfAbsent(pl.getUniqueId(), k -> new EnumMap<>(MaestriaForja.Profissao.class));
         int antes = nivelDeXp(m.getOrDefault(pr, 0));
         int novo = m.getOrDefault(pr, 0) + ganho;
         m.put(pr, novo);
         int depois = nivelDeXp(novo);
         if (depois > antes) {
            pl.sendMessage(Component.text("⚒ Profissão " + pr.nome + " subiu para o Nível " + depois + "!", NamedTextColor.GOLD));
            pl.playSound(pl.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 0.7F, 1.3F);
         }

         this.salvar();
      }
   }

   public static MaestriaForja.Qualidade rolarQualidade(int nivelFerreiro, double sorte01) {
      double pLend = Math.min(0.18, 0.01 + nivelFerreiro * 0.008);
      double pObra = Math.min(0.3, 0.04 + nivelFerreiro * 0.012);
      double pRef = Math.min(0.42, 0.12 + nivelFerreiro * 0.015);
      if (sorte01 < pLend) {
         return MaestriaForja.Qualidade.LENDARIO;
      } else if (sorte01 < pLend + pObra) {
         return MaestriaForja.Qualidade.OBRA_PRIMA;
      } else {
         return sorte01 < pLend + pObra + pRef ? MaestriaForja.Qualidade.REFINADO : MaestriaForja.Qualidade.COMUM;
      }
   }

   public static boolean ehEquipamentoForjavel(Material m) {
      if (m == null) {
         return false;
      } else {
         String n = m.name();
         return n.endsWith("_SWORD")
            || n.endsWith("_AXE")
            || n.endsWith("_PICKAXE")
            || n.endsWith("_SHOVEL")
            || n.endsWith("_HELMET")
            || n.endsWith("_CHESTPLATE")
            || n.endsWith("_LEGGINGS")
            || n.endsWith("_BOOTS")
            || m == Material.BOW
            || m == Material.CROSSBOW
            || m == Material.SHIELD;
      }
   }

   private void aplicarQualidade(ItemStack it, MaestriaForja.Qualidade q, String ferreiro) {
      if (q != MaestriaForja.Qualidade.COMUM) {
         String n = it.getType().name();
         boolean ehArmadura = n.endsWith("_HELMET") || n.endsWith("_CHESTPLATE") || n.endsWith("_LEGGINGS") || n.endsWith("_BOOTS");
         EquipmentSlotGroup slot = n.endsWith("_HELMET")
            ? EquipmentSlotGroup.HEAD
            : (
               n.endsWith("_CHESTPLATE")
                  ? EquipmentSlotGroup.CHEST
                  : (n.endsWith("_LEGGINGS") ? EquipmentSlotGroup.LEGS : (n.endsWith("_BOOTS") ? EquipmentSlotGroup.FEET : EquipmentSlotGroup.MAINHAND))
            );
         it.editMeta(
            meta -> {
               meta.getPersistentDataContainer().set(this.kQualidade, PersistentDataType.STRING, q.name());
               List<Component> lore = meta.lore() == null ? new ArrayList<>() : new ArrayList<>(meta.lore());
               lore.add(
                  Component.text("★ Qualidade: " + q.nome + " (+" + (int)Math.round(q.bonus * 100.0) + "%)", q.cor).decoration(TextDecoration.ITALIC, false)
               );
               lore.add(Component.text("Forjado por: " + ferreiro, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
               meta.lore(lore);
               NamespacedKey modKey = new NamespacedKey(this.p, "forja_" + q.name().toLowerCase(Locale.ROOT));
               if (ehArmadura) {
                  meta.addAttributeModifier(Attribute.ARMOR, new AttributeModifier(modKey, q.bonus * 10.0, Operation.ADD_NUMBER, slot));
               } else if (n.endsWith("_SWORD") || n.endsWith("_AXE")) {
                  meta.addAttributeModifier(Attribute.ATTACK_DAMAGE, new AttributeModifier(modKey, q.bonus, Operation.ADD_SCALAR, slot));
               } else if (n.endsWith("_PICKAXE") || n.endsWith("_SHOVEL")) {
                  meta.addAttributeModifier(Attribute.BLOCK_BREAK_SPEED, new AttributeModifier(modKey, q.bonus * 1.5, Operation.ADD_SCALAR, slot));
               }
            }
         );
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void craftar(CraftItemEvent e) {
      if (e.getWhoClicked() instanceof Player pl) {
         ItemStack res = e.getCurrentItem();
         if (res != null && !res.getType().isAir()) {
            if (ehEquipamentoForjavel(res.getType()) && !e.isShiftClick()) {
               int nv = this.nivel(pl.getUniqueId(), MaestriaForja.Profissao.FERREIRO);
               MaestriaForja.Qualidade q = rolarQualidade(nv, ThreadLocalRandom.current().nextDouble());
               if (q != MaestriaForja.Qualidade.COMUM) {
                  this.aplicarQualidade(res, q, pl.getName());
                  if (q == MaestriaForja.Qualidade.LENDARIO || q == MaestriaForja.Qualidade.OBRA_PRIMA) {
                     pl.sendMessage(Component.text("⚒ Forja " + q.nome + "! Você criou um equipamento superior!", q.cor));
                     pl.playSound(pl.getLocation(), Sound.BLOCK_ANVIL_USE, 0.8F, 1.3F);
                  }
               }

               this.ganharXp(pl, MaestriaForja.Profissao.FERREIRO, 12);
            } else if (res.getType() == Material.GOLDEN_APPLE
               || res.getType() == Material.GOLDEN_CARROT
               || res.getType() == Material.CAKE
               || res.getType() == Material.PUMPKIN_PIE
               || res.getType() == Material.BREAD) {
               int nv = this.nivel(pl.getUniqueId(), MaestriaForja.Profissao.ALQUIMISTA);
               double chance = Math.min(0.4, 0.06 + nv * 0.017);
               if (ThreadLocalRandom.current().nextDouble() < chance) {
                  pl.getInventory().addItem(new ItemStack[]{new ItemStack(res.getType(), 1)});
                  BarraAcao.enviar(pl, Component.text("⚗ Maestria Alquimista: +1 item bônus!", NamedTextColor.AQUA));
               }

               this.ganharXp(pl, MaestriaForja.Profissao.ALQUIMISTA, 6);
            }
         }
      }
   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void pescar(PlayerFishEvent e) {
      if (e.getState() == State.CAUGHT_FISH) {
         Player pl = e.getPlayer();
         int nv = this.nivel(pl.getUniqueId(), MaestriaForja.Profissao.PESCADOR);
         this.ganharXp(pl, MaestriaForja.Profissao.PESCADOR, 10);
         double chanceTesouro = Math.min(0.3, 0.05 + nv * 0.012);
         if (ThreadLocalRandom.current().nextDouble() < chanceTesouro) {
            double r = ThreadLocalRandom.current().nextDouble();
            if (r < 0.12 && this.p.runas != null) {
               pl.getInventory().addItem(new ItemStack[]{this.p.runas.criarPedraAleatoria()});
               pl.sendMessage(Component.text("\ud83c\udfa3 Baú Submerso! Você pescou uma Pedra Rúnica rara!", NamedTextColor.LIGHT_PURPLE));
            } else if (r < 0.27 && this.p.cacaTesouro != null) {
               pl.getInventory().addItem(new ItemStack[]{this.p.cacaTesouro.criarMapa()});
               pl.sendMessage(Component.text("\ud83c\udfa3 Baú Submerso! Você pescou um Mapa do Tesouro Lacrado!", NamedTextColor.GOLD));
            } else if (r < 0.45) {
               pl.getInventory().addItem(new ItemStack[]{new ItemStack(Material.DIAMOND, 1)});
               pl.sendMessage(Component.text("\ud83c\udfa3 Baú Submerso! Você pescou +1 Diamante!", NamedTextColor.AQUA));
            } else {
               int cor = 15 + nv * 2;
               Dados.Jogador j = this.p.armazem.jogador(pl.getUniqueId(), pl.getName());
               j.coroas += cor;
               this.p.armazem.salvar();
               pl.sendMessage(Component.text("\ud83c\udfa3 Baú Submerso! Você encontrou +" + cor + " coroas!", NamedTextColor.GOLD));
            }

            pl.playSound(pl.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.8F, 1.3F);
         }
      }
   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void colher(BlockBreakEvent e) {
      Player pl = e.getPlayer();
      if (pl.getGameMode() == GameMode.SURVIVAL) {
         if (e.getBlock().getBlockData() instanceof Ageable ag && ag.getAge() >= ag.getMaximumAge()) {
            int nv = this.nivel(pl.getUniqueId(), MaestriaForja.Profissao.FAZENDEIRO);
            this.ganharXp(pl, MaestriaForja.Profissao.FAZENDEIRO, 4);
            double chance = Math.min(0.45, 0.08 + nv * 0.018);
            if (ThreadLocalRandom.current().nextDouble() < chance) {
               for (ItemStack d : e.getBlock().getDrops(pl.getInventory().getItemInMainHand(), pl)) {
                  if (d != null && !d.getType().isAir()) {
                     e.getBlock().getWorld().dropItemNaturally(e.getBlock().getLocation().add(0.5, 0.3, 0.5), new ItemStack(d.getType(), 1));
                     break;
                  }
               }
            }
         }
      }
   }

   private void carregar() {
      this.xpMapa.clear();
      if (this.arquivo.exists()) {
         YamlConfiguration y = YamlConfiguration.loadConfiguration(this.arquivo);

         for (String uStr : y.getKeys(false)) {
            try {
               UUID u = UUID.fromString(uStr);
               ConfigurationSection s = y.getConfigurationSection(uStr);
               if (s != null) {
                  EnumMap<MaestriaForja.Profissao, Integer> m = new EnumMap<>(MaestriaForja.Profissao.class);

                  for (MaestriaForja.Profissao pr : MaestriaForja.Profissao.values()) {
                     m.put(pr, s.getInt(pr.chave, 0));
                  }

                  this.xpMapa.put(u, m);
               }
            } catch (Exception var11) {
            }
         }
      }
   }

   private void salvar() {
      YamlConfiguration y = new YamlConfiguration();

      for (Entry<UUID, EnumMap<MaestriaForja.Profissao, Integer>> e : this.xpMapa.entrySet()) {
         for (Entry<MaestriaForja.Profissao, Integer> p2 : e.getValue().entrySet()) {
            if (p2.getValue() > 0) {
               y.set(e.getKey().toString() + "." + p2.getKey().chave, p2.getValue());
            }
         }
      }

      try {
         y.save(this.arquivo);
      } catch (IOException var6) {
      }
   }

   public void abrir(Player pl) {
      MaestriaForja.HolderMenu h = new MaestriaForja.HolderMenu();
      Inventory inv = Bukkit.createInventory(h, 27, Component.text("Profissões & Forja"));
      h.inv = inv;
      int[] slots = new int[]{10, 12, 14, 16};
      MaestriaForja.Profissao[] vals = MaestriaForja.Profissao.values();

      for (int i = 0; i < vals.length; i++) {
         MaestriaForja.Profissao pr = vals[i];
         int x = this.xp(pl.getUniqueId(), pr);
         int nv = nivelDeXp(x);
         int prox = nv >= 20 ? x : limiar(nv + 1);
         List<String> lore = new ArrayList<>();
         lore.add("Nível " + nv + "/20 · XP: " + x + (nv < 20 ? "/" + prox : " (MÁX)"));
         lore.add("");
         lore.add(pr.desc);
         if (pr == MaestriaForja.Profissao.FERREIRO) {
            lore.add(
               "Chance Lendário: "
                  + (int)Math.round(Math.min(18.0, 1.0 + nv * 0.8))
                  + "% · Obra-Prima: "
                  + (int)Math.round(Math.min(30.0, 4.0 + nv * 1.2))
                  + "%"
            );
         }

         ItemStack it = new ItemStack(pr.icone);
         it.setData(DataComponentTypes.ITEM_NAME, Component.text(pr.iconeTxt + " " + pr.nome + " (Nv. " + nv + ")", NamedTextColor.GOLD));
         it.setData(
            DataComponentTypes.LORE,
            ItemLore.lore(lore.stream().map(s -> Component.text(s, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false)).toList())
         );
         it.unsetData(DataComponentTypes.ATTRIBUTE_MODIFIERS);
         inv.setItem(slots[i], it);
      }

      pl.openInventory(inv);
   }

   @EventHandler
   public void clicar(InventoryClickEvent e) {
      if (e.getView().getTopInventory().getHolder() instanceof MaestriaForja.HolderMenu) {
         e.setCancelled(true);
      }
   }

   @EventHandler
   public void arrastar(InventoryDragEvent e) {
      if (e.getView().getTopInventory().getHolder() instanceof MaestriaForja.HolderMenu) {
         e.setCancelled(true);
      }
   }

   @Override
   public boolean onCommand(CommandSender s, Command cmd, String label, String[] args) {
      if (s instanceof Player pl) {
         this.abrir(pl);
      }

      return true;
   }

   private static final class HolderMenu implements InventoryHolder {
      Inventory inv;

      @Override
      public Inventory getInventory() {
         return this.inv;
      }
   }

   public static enum Profissao {
      FERREIRO(
         "ferreiro", "Ferreiro", "⚒", Material.ANVIL, "Crafte armas e armaduras para forjar itens Refinados, Obra-Prima ou Lendários (+5% a +15% bônus real)!"
      ),
      PESCADOR(
         "pescador",
         "Pescador",
         "\ud83c\udfa3",
         Material.FISHING_ROD,
         "Pesque para aumentar a chance de fisgar Baús do Tesouro (coroas, diamantes e Pedras Rúnicas)!"
      ),
      ALQUIMISTA(
         "alquimista", "Alquimista & Cozinheiro", "⚗", Material.BREWING_STAND, "Prepare poções e comidas nobres com chance crescente de duplicar o resultado!"
      ),
      FAZENDEIRO(
         "fazendeiro", "Mestre Fazendeiro", "\ud83c\udf3e", Material.GOLDEN_HOE, "Colha plantações maduras para aumentar chance de colheita bônus extra!"
      );

      public final String chave;
      public final String nome;
      public final String iconeTxt;
      public final Material icone;
      public final String desc;

      private Profissao(String chave, String nome, String iconeTxt, Material icone, String desc) {
         this.chave = chave;
         this.nome = nome;
         this.iconeTxt = iconeTxt;
         this.icone = icone;
         this.desc = desc;
      }
   }

   public static enum Qualidade {
      COMUM("Comum", NamedTextColor.WHITE, 0.0),
      REFINADO("Refinado", NamedTextColor.GREEN, 0.05),
      OBRA_PRIMA("Obra-Prima", NamedTextColor.AQUA, 0.1),
      LENDARIO("Lendário", NamedTextColor.GOLD, 0.15);

      public final String nome;
      public final TextColor cor;
      public final double bonus;

      private Qualidade(String nome, TextColor cor, double bonus) {
         this.nome = nome;
         this.cor = cor;
         this.bonus = bonus;
      }
   }
}
