package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import java.io.File;
import java.io.IOException;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

public final class Bestiario implements Listener, CommandExecutor {
   public static final List<Bestiario.Entrada> ENTRADAS = List.of(
      new Bestiario.Entrada("zombie", "Zumbi", EntityType.ZOMBIE, Material.ROTTEN_FLESH, 10, false),
      new Bestiario.Entrada("skeleton", "Esqueleto", EntityType.SKELETON, Material.BONE, 10, false),
      new Bestiario.Entrada("creeper", "Creeper", EntityType.CREEPER, Material.GUNPOWDER, 10, false),
      new Bestiario.Entrada("spider", "Aranha", EntityType.SPIDER, Material.SPIDER_EYE, 10, false),
      new Bestiario.Entrada("enderman", "Enderman", EntityType.ENDERMAN, Material.ENDER_PEARL, 10, false),
      new Bestiario.Entrada("witch", "Bruxa", EntityType.WITCH, Material.GLASS_BOTTLE, 5, false),
      new Bestiario.Entrada("phantom", "Fantasma", EntityType.PHANTOM, Material.PHANTOM_MEMBRANE, 8, false),
      new Bestiario.Entrada("drowned", "Afogado", EntityType.DROWNED, Material.TRIDENT, 10, false),
      new Bestiario.Entrada("pillager", "Saqueador", EntityType.PILLAGER, Material.CROSSBOW, 10, false),
      new Bestiario.Entrada("blaze", "Blaze", EntityType.BLAZE, Material.BLAZE_ROD, 10, false),
      new Bestiario.Entrada("wither_skeleton", "Esqueleto Wither", EntityType.WITHER_SKELETON, Material.WITHER_SKELETON_SKULL, 10, false),
      new Bestiario.Entrada("ghast", "Ghast", EntityType.GHAST, Material.GHAST_TEAR, 5, false),
      new Bestiario.Entrada("guardian", "Guardião", EntityType.GUARDIAN, Material.PRISMARINE_SHARD, 8, false),
      new Bestiario.Entrada("ravager", "Devastador", EntityType.RAVAGER, Material.SADDLE, 3, false),
      new Bestiario.Entrada("warden", "Warden", EntityType.WARDEN, Material.SCULK_CATALYST, 1, true),
      new Bestiario.Entrada("lorde_vampiro", "Lorde Vampiro Ancestral", null, Material.REDSTONE_BLOCK, 1, true),
      new Bestiario.Entrada("leviata_atlante", "Leviatã Atlante", null, Material.HEART_OF_THE_SEA, 1, true),
      new Bestiario.Entrada("colosso_forja", "Colosso da Forja", null, Material.NETHERITE_INGOT, 1, true)
   );
   private static final Map<EntityType, Bestiario.Entrada> POR_TIPO = new EnumMap<>(EntityType.class);
   private static final Map<String, Bestiario.Entrada> POR_ID = new LinkedHashMap<>();
   private final ReinosPlugin p;
   private final File arquivo;
   private final Map<UUID, Map<String, Integer>> abates = new HashMap<>();

   public Bestiario(ReinosPlugin p) {
      this.p = p;
      this.arquivo = new File(p.getDataFolder(), "bestiario.yml");
   }

   public void iniciar() {
      this.carregar();
      Bukkit.getPluginManager().registerEvents(this, this.p);
   }

   public int contagem(UUID u, String id) {
      return this.abates.computeIfAbsent(u, k -> new HashMap<>()).getOrDefault(id, 0);
   }

   public int maestriasCompletas(UUID u) {
      int c = 0;

      for (Bestiario.Entrada e : ENTRADAS) {
         if (this.contagem(u, e.id()) >= e.meta()) {
            c++;
         }
      }

      return c;
   }

   public static int pontosBonusPorMaestrias(int maestrias) {
      return maestrias / 5;
   }

   public void registrar(Player pl, String entradaId) {
      if (pl != null && POR_ID.containsKey(entradaId)) {
         Bestiario.Entrada e = POR_ID.get(entradaId);
         Map<String, Integer> m = this.abates.computeIfAbsent(pl.getUniqueId(), k -> new HashMap<>());
         int antes = m.getOrDefault(entradaId, 0);
         int depois = antes + 1;
         m.put(entradaId, depois);
         if (antes < e.meta() && depois >= e.meta()) {
            Dados.Jogador j = this.p.armazem.jogador(pl.getUniqueId(), pl.getName());
            j.coroas = j.coroas + (e.chefe() ? 100.0 : 40.0);
            int tot = this.maestriasCompletas(pl.getUniqueId());
            int bonusEsperado = pontosBonusPorMaestrias(tot);
            if (bonusEsperado > j.aventura.pontosBonusArvore) {
               j.aventura.pontosBonusArvore = bonusEsperado;
               pl.sendMessage(
                  Component.text(
                     "\ud83d\udcd6 MARCO DO BESTIÁRIO (" + tot + " maestrias)! Você ganhou +1 PONTO BÔNUS permanente em /talentos!",
                     NamedTextColor.LIGHT_PURPLE
                  )
               );
            }

            this.p.armazem.salvar();
            pl.sendMessage(
               Component.text(
                  "\ud83d\udcd6 Bestiário: Maestria em " + e.nome() + " concluída! (+5% dano contra ele e +" + (e.chefe() ? 100 : 40) + " coroas)",
                  NamedTextColor.GOLD
               )
            );
            pl.playSound(pl.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.7F, 1.25F);
         }

         this.salvar();
      }
   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void abate(EntityDeathEvent e) {
      Player killer = e.getEntity().getKiller();
      if (killer != null) {
         if (this.p.chefes != null) {
            String ch = e.getEntity().getPersistentDataContainer().get(this.p.chefes.kChefe, PersistentDataType.STRING);
            if (ch != null && POR_ID.containsKey(ch)) {
               this.registrar(killer, ch);
               return;
            }
         }

         Bestiario.Entrada en = POR_TIPO.get(e.getEntityType());
         if (en != null) {
            this.registrar(killer, en.id());
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void bonusDanoBestiario(EntityDamageByEntityEvent e) {
      Player atk = e.getDamager() instanceof Player plx ? plx : (e.getDamager() instanceof Projectile pr && pr.getShooter() instanceof Player pl ? pl : null);
      if (atk != null) {
         Bestiario.Entrada en = POR_TIPO.get(e.getEntityType());
         if (en != null && this.contagem(atk.getUniqueId(), en.id()) >= en.meta()) {
            e.setDamage(e.getDamage() * 1.05);
         }
      }
   }

   private void carregar() {
      this.abates.clear();
      if (this.arquivo.exists()) {
         YamlConfiguration y = YamlConfiguration.loadConfiguration(this.arquivo);

         for (String uStr : y.getKeys(false)) {
            try {
               UUID u = UUID.fromString(uStr);
               ConfigurationSection s = y.getConfigurationSection(uStr);
               if (s != null) {
                  Map<String, Integer> m = new HashMap<>();

                  for (String k : s.getKeys(false)) {
                     m.put(k, s.getInt(k));
                  }

                  this.abates.put(u, m);
               }
            } catch (Exception var9) {
            }
         }
      }
   }

   private void salvar() {
      YamlConfiguration y = new YamlConfiguration();

      for (Entry<UUID, Map<String, Integer>> e : this.abates.entrySet()) {
         for (Entry<String, Integer> c : e.getValue().entrySet()) {
            if (c.getValue() > 0) {
               y.set(e.getKey().toString() + "." + c.getKey(), c.getValue());
            }
         }
      }

      try {
         y.save(this.arquivo);
      } catch (IOException var6) {
      }
   }

   public void abrir(Player pl) {
      Bestiario.HolderBest h = new Bestiario.HolderBest();
      Inventory inv = Bukkit.createInventory(h, 45, Component.text("Bestiário do Aventureiro"));
      h.inv = inv;
      int tot = this.maestriasCompletas(pl.getUniqueId());
      int bonusPts = pontosBonusPorMaestrias(tot);
      ItemStack resumo = new ItemStack(Material.WRITTEN_BOOK);
      resumo.setData(DataComponentTypes.ITEM_NAME, Component.text("\ud83d\udcd6 Progresso: " + tot + "/" + ENTRADAS.size() + " Maestrias", NamedTextColor.GOLD));
      resumo.setData(
         DataComponentTypes.LORE,
         ItemLore.lore(
            List.of(
               Component.text("Cada maestria dá +5% de dano contra a criatura + coroas!", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
               Component.text("A cada 5 maestrias: +1 Ponto Bônus permanente em /talentos!", NamedTextColor.LIGHT_PURPLE)
                  .decoration(TextDecoration.ITALIC, false),
               Component.text("Pontos bônus conquistados: +" + bonusPts, NamedTextColor.GREEN).decoration(TextDecoration.ITALIC, false)
            )
         )
      );
      inv.setItem(4, resumo);
      int[] slots = new int[]{10, 11, 12, 13, 14, 15, 16, 19, 20, 21, 22, 23, 24, 25, 29, 30, 32, 33};

      for (int i = 0; i < ENTRADAS.size() && i < slots.length; i++) {
         Bestiario.Entrada en = ENTRADAS.get(i);
         int qtd = this.contagem(pl.getUniqueId(), en.id());
         boolean ok = qtd >= en.meta();
         ItemStack it = new ItemStack(en.icone());
         it.setData(DataComponentTypes.ITEM_NAME, Component.text((ok ? "✔ " : "• ") + en.nome(), ok ? NamedTextColor.GREEN : NamedTextColor.YELLOW));
         it.setData(
            DataComponentTypes.LORE,
            ItemLore.lore(
               List.of(
                  Component.text("Abates: " + qtd + " / " + en.meta(), NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                  Component.text(
                        ok ? "✦ Maestria ativa: +5% dano contra " + en.nome() : "Complete para ganhar coroas e +5% dano!",
                        ok ? NamedTextColor.AQUA : NamedTextColor.DARK_GRAY
                     )
                     .decoration(TextDecoration.ITALIC, false)
               )
            )
         );
         if (ok) {
            it.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
         }

         it.unsetData(DataComponentTypes.ATTRIBUTE_MODIFIERS);
         inv.setItem(slots[i], it);
      }

      pl.openInventory(inv);
   }

   @EventHandler
   public void clicar(InventoryClickEvent e) {
      if (e.getView().getTopInventory().getHolder() instanceof Bestiario.HolderBest) {
         e.setCancelled(true);
      }
   }

   @EventHandler
   public void arrastar(InventoryDragEvent e) {
      if (e.getView().getTopInventory().getHolder() instanceof Bestiario.HolderBest) {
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

   static {
      for (Bestiario.Entrada e : ENTRADAS) {
         POR_ID.put(e.id(), e);
         if (e.tipo() != null) {
            POR_TIPO.put(e.tipo(), e);
         }
      }
   }

   public record Entrada(String id, String nome, EntityType tipo, Material icone, int meta, boolean chefe) {
   }

   private static final class HolderBest implements InventoryHolder {
      Inventory inv;

      @Override
      public Inventory getInventory() {
         return this.inv;
      }
   }
}
