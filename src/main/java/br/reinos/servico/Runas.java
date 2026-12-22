package br.reinos.servico;

import br.reinos.ReinosPlugin;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.inventory.AnvilInventory;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;

public final class Runas implements Listener, CommandExecutor, TabCompleter {
   private final ReinosPlugin p;
   public final NamespacedKey kPedra;
   public final NamespacedKey kRunas;
   private final Map<UUID, Long> cdVamp = new HashMap<>();
   private final Map<UUID, Long> cdTrovao = new HashMap<>();
   private final Set<UUID> colhendoArea = new HashSet<>();

   public Runas(ReinosPlugin p) {
      this.p = p;
      this.kPedra = new NamespacedKey(p, "pedra_runica");
      this.kRunas = new NamespacedKey(p, "runas_aplicadas");
   }

   public void iniciar() {
      Bukkit.getPluginManager().registerEvents(this, this.p);
      Bukkit.getScheduler().runTaskTimer(this.p, this::tiquePassivas, 20L, 12L);
   }

   public ItemStack criarPedra(Runas.TipoRuna tipo) {
      ItemStack it = new ItemStack(tipo.materialPedra);
      it.setData(DataComponentTypes.ITEM_NAME, Component.text("✦ Pedra Rúnica: " + tipo.nome, NamedTextColor.LIGHT_PURPLE));
      List<Component> lore = List.of(
         Component.text(tipo.iconeTxt + " " + tipo.efeitoTexto, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
         Component.text("Aplicável em: " + tipo.alvoTexto, NamedTextColor.AQUA).decoration(TextDecoration.ITALIC, false),
         Component.text("Combine na Bigorna (8 níveis XP)!", NamedTextColor.GOLD).decoration(TextDecoration.ITALIC, false)
      );
      it.setData(DataComponentTypes.LORE, ItemLore.lore(lore));
      it.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
      it.editMeta(m -> m.getPersistentDataContainer().set(this.kPedra, PersistentDataType.STRING, tipo.chave));
      return it;
   }

   public ItemStack criarPedraAleatoria() {
      Runas.TipoRuna[] vals = Runas.TipoRuna.values();
      return this.criarPedra(vals[ThreadLocalRandom.current().nextInt(vals.length)]);
   }

   public Runas.TipoRuna pedraDe(ItemStack it) {
      return it != null && it.hasItemMeta()
         ? Runas.TipoRuna.porChave(it.getItemMeta().getPersistentDataContainer().get(this.kPedra, PersistentDataType.STRING))
         : null;
   }

   public Set<Runas.TipoRuna> runasDoItem(ItemStack it) {
      EnumSet<Runas.TipoRuna> set = EnumSet.noneOf(Runas.TipoRuna.class);
      if (it != null && it.hasItemMeta()) {
         String raw = it.getItemMeta().getPersistentDataContainer().get(this.kRunas, PersistentDataType.STRING);
         if (raw != null && !raw.isBlank()) {
            for (String s : raw.split(",")) {
               Runas.TipoRuna t = Runas.TipoRuna.porChave(s.trim());
               if (t != null) {
                  set.add(t);
               }
            }

            return set;
         } else {
            return set;
         }
      } else {
         return set;
      }
   }

   public boolean temRunaArmadura(Player pl, Runas.TipoRuna tipo) {
      for (ItemStack armor : pl.getInventory().getArmorContents()) {
         if (this.runasDoItem(armor).contains(tipo)) {
            return true;
         }
      }

      return false;
   }

   public static boolean compativel(Material mat, Runas.TipoRuna tipo) {
      if (mat != null && tipo != null) {
         String n = mat.name();

         return switch (tipo) {
            case VAMPIRISMO -> n.endsWith("_SWORD") || n.endsWith("_AXE") || mat == Material.TRIDENT || mat == Material.MACE;
            case COLHEITA_AREA -> n.endsWith("_HOE");
            case PASSOS_SILENCIOSOS -> n.endsWith("_BOOTS");
            case ESCUDO_SOLAR -> n.endsWith("_HELMET") || mat == Material.TURTLE_HELMET;
            case IMA_ITENS -> n.endsWith("_CHESTPLATE") || n.endsWith("_PICKAXE");
            case TROVAO -> n.endsWith("_SWORD") || n.endsWith("_AXE") || mat == Material.BOW || mat == Material.CROSSBOW || mat == Material.TRIDENT;
         };
      } else {
         return false;
      }
   }

   public ItemStack aplicarRuna(ItemStack base, Runas.TipoRuna tipo) {
      if (base != null && !base.getType().isAir() && compativel(base.getType(), tipo)) {
         Set<Runas.TipoRuna> atuais = this.runasDoItem(base);
         if (!atuais.contains(tipo) && atuais.size() < 2) {
            ItemStack res = base.clone();
            res.setAmount(1);
            atuais.add(tipo);
            String serial = String.join(",", atuais.stream().map(t -> t.chave).toList());
            res.editMeta(m -> {
               m.getPersistentDataContainer().set(this.kRunas, PersistentDataType.STRING, serial);
               List<Component> lore = m.lore() == null ? new ArrayList<>() : new ArrayList<>(m.lore());
               lore.add(Component.text("✦ " + tipo.iconeTxt + " " + tipo.nome, NamedTextColor.LIGHT_PURPLE).decoration(TextDecoration.ITALIC, false));
               m.lore(lore);
            });
            return res;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH
   )
   public void prepararBigorna(PrepareAnvilEvent e) {
      AnvilInventory inv = e.getInventory();
      ItemStack base = inv.getFirstItem();
      ItemStack sac = inv.getSecondItem();
      if (base != null && sac != null) {
         Runas.TipoRuna tipo = this.pedraDe(sac);
         if (tipo != null) {
            ItemStack resultado = this.aplicarRuna(base, tipo);
            if (resultado != null) {
               e.setResult(resultado);
               e.getView().setRepairCost(8);
            }
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void quebrarBloco(BlockBreakEvent e) {
      Player pl = e.getPlayer();
      if (pl.getGameMode() == GameMode.SURVIVAL) {
         Block b = e.getBlock();
         String bn = b.getType().name();
         if (b.getY() < 0 && bn.startsWith("DEEPSLATE_") && bn.endsWith("_ORE") && ThreadLocalRandom.current().nextDouble() < 0.012) {
            b.getWorld().dropItemNaturally(b.getLocation().add(0.5, 0.5, 0.5), this.criarPedraAleatoria());
            pl.sendMessage(Component.text("✦ Você desenterrou uma Pedra Rúnica rara das profundezas!", NamedTextColor.LIGHT_PURPLE));
            pl.playSound(pl.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.9F, 1.3F);
         }

         ItemStack mao = pl.getInventory().getItemInMainHand();
         if (!this.colhendoArea.contains(pl.getUniqueId())
            && this.runasDoItem(mao).contains(Runas.TipoRuna.COLHEITA_AREA)
            && b.getBlockData() instanceof Ageable ag
            && ag.getAge() >= ag.getMaximumAge()) {
            this.colhendoArea.add(pl.getUniqueId());

            try {
               for (int dx = -1; dx <= 1; dx++) {
                  for (int dz = -1; dz <= 1; dz++) {
                     if (dx != 0 || dz != 0) {
                        Block viz = b.getRelative(dx, 0, dz);
                        if (viz.getBlockData() instanceof Ageable vag && vag.getAge() >= vag.getMaximumAge()) {
                           Material tipoCrop = viz.getType();

                           for (ItemStack drop : viz.getDrops(mao, pl)) {
                              if (drop != null && !drop.getType().isAir()) {
                                 viz.getWorld().dropItemNaturally(viz.getLocation().add(0.5, 0.3, 0.5), drop);
                              }
                           }

                           Ageable novo = (Ageable)Bukkit.createBlockData(tipoCrop);
                           novo.setAge(0);
                           viz.setBlockData(novo);
                        }
                     }
                  }
               }
            } finally {
               this.colhendoArea.remove(pl.getUniqueId());
            }
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void danoCombate(EntityDamageByEntityEvent e) {
      if (e.getEntity() instanceof LivingEntity vitima) {
         Player atk = e.getDamager() instanceof Player plx
            ? plx
            : (e.getDamager() instanceof Projectile pr && pr.getShooter() instanceof Player pl ? pl : null);
         if (atk != null && !atk.equals(vitima)) {
            ItemStack arma = atk.getInventory().getItemInMainHand();
            Set<Runas.TipoRuna> rs = this.runasDoItem(arma);
            if (!rs.isEmpty()) {
               long agora = System.currentTimeMillis();
               if (rs.contains(Runas.TipoRuna.VAMPIRISMO) && agora - this.cdVamp.getOrDefault(atk.getUniqueId(), 0L) >= 3000L) {
                  this.cdVamp.put(atk.getUniqueId(), agora);
                  AttributeInstance maxHp = atk.getAttribute(Attribute.MAX_HEALTH);
                  if (maxHp != null) {
                     atk.setHealth(Math.min(maxHp.getValue(), atk.getHealth() + 1.5));
                     atk.getWorld().spawnParticle(Particle.HEART, atk.getLocation().add(0.0, 1.5, 0.0), 2, 0.2, 0.2, 0.2);
                  }
               }

               if (rs.contains(Runas.TipoRuna.TROVAO)
                  && agora - this.cdTrovao.getOrDefault(atk.getUniqueId(), 0L) >= 6000L
                  && ThreadLocalRandom.current().nextDouble() < 0.18) {
                  this.cdTrovao.put(atk.getUniqueId(), agora);
                  vitima.getWorld().strikeLightningEffect(vitima.getLocation());
                  e.setDamage(e.getDamage() + 3.0);
               }
            }
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void queda(EntityDamageEvent e) {
      if (e.getCause() == DamageCause.FALL && e.getEntity() instanceof Player pl && this.temRunaArmadura(pl, Runas.TipoRuna.PASSOS_SILENCIOSOS)) {
         e.setDamage(e.getDamage() * 0.65);
      }
   }

   private void tiquePassivas() {
      for (Player pl : Bukkit.getOnlinePlayers()) {
         if (pl.getGameMode() == GameMode.SURVIVAL && !pl.isDead()) {
            boolean ima = this.temRunaArmadura(pl, Runas.TipoRuna.IMA_ITENS)
               || this.runasDoItem(pl.getInventory().getItemInMainHand()).contains(Runas.TipoRuna.IMA_ITENS);
            if (ima) {
               Location dst = pl.getLocation().add(0.0, 0.6, 0.0);

               for (Entity en : pl.getNearbyEntities(6.0, 4.0, 6.0)) {
                  if (en instanceof Item item && item.getPickupDelay() <= 0) {
                     Vector v = dst.toVector().subtract(item.getLocation().toVector());
                     if (v.lengthSquared() > 0.25) {
                        item.setVelocity(v.normalize().multiply(0.55));
                     }
                  }
               }
            }

            if (this.temRunaArmadura(pl, Runas.TipoRuna.ESCUDO_SOLAR) && pl.getFireTicks() > 0 && pl.getLocation().getBlock().getLightFromSky() >= 14) {
               pl.setFireTicks(0);
            }
         }
      }
   }

   public void abrirGuia(Player pl) {
      Runas.HolderGuia h = new Runas.HolderGuia();
      Inventory inv = Bukkit.createInventory(h, 27, Component.text("Runas do REINOS"));
      h.inv = inv;
      int[] slots = new int[]{10, 11, 12, 14, 15, 16};
      Runas.TipoRuna[] vals = Runas.TipoRuna.values();

      for (int i = 0; i < vals.length; i++) {
         inv.setItem(slots[i], this.criarPedra(vals[i]));
      }

      ItemStack info = new ItemStack(Material.ANVIL);
      info.setData(DataComponentTypes.ITEM_NAME, Component.text("Como Forjar Runas", NamedTextColor.GOLD));
      info.setData(
         DataComponentTypes.LORE,
         ItemLore.lore(
            List.of(
               Component.text("1. Obtenha Pedras Rúnicas em Chefes Mundiais,", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
               Component.text("   Postos Avançados ou minerando Deepslate (Y < 0).", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
               Component.text("2. Coloque seu equipamento + Pedra na Bigorna.", NamedTextColor.AQUA).decoration(TextDecoration.ITALIC, false),
               Component.text("3. Custo: 8 níveis XP (máx. 2 runas por item).", NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false)
            )
         )
      );
      inv.setItem(22, info);
      pl.openInventory(inv);
   }

   @EventHandler
   public void clicar(InventoryClickEvent e) {
      if (e.getView().getTopInventory().getHolder() instanceof Runas.HolderGuia) {
         e.setCancelled(true);
      }
   }

   @EventHandler
   public void arrastar(InventoryDragEvent e) {
      if (e.getView().getTopInventory().getHolder() instanceof Runas.HolderGuia) {
         e.setCancelled(true);
      }
   }

   @Override
   public boolean onCommand(CommandSender s, Command cmd, String label, String[] args) {
      if (args.length >= 3 && args[0].equalsIgnoreCase("dar")) {
         if (!s.hasPermission("reinos.admin")) {
            s.sendMessage(Component.text("Apenas administradores.", NamedTextColor.RED));
            return true;
         } else {
            Player alvo = Bukkit.getPlayerExact(args[1]);
            Runas.TipoRuna tipo = Runas.TipoRuna.porChave(args[2]);
            if (alvo != null && tipo != null) {
               alvo.getInventory().addItem(new ItemStack[]{this.criarPedra(tipo)});
               s.sendMessage(Component.text("✦ Entregue " + tipo.nome + " para " + alvo.getName() + ".", NamedTextColor.GREEN));
               return true;
            } else {
               s.sendMessage(
                  Component.text("Use: /runas dar <jogador> <vampirismo|colheita_area|passos_silenciosos|escudo_solar|ima_itens|trovao>", NamedTextColor.RED)
               );
               return true;
            }
         }
      } else {
         if (s instanceof Player pl) {
            this.abrirGuia(pl);
         } else {
            s.sendMessage("Use /runas dar <jogador> <tipo> no console.");
         }

         return true;
      }
   }

   @Override
   public List<String> onTabComplete(CommandSender s, Command cmd, String alias, String[] args) {
      if (!s.hasPermission("reinos.admin")) {
         return List.of();
      } else if (args.length == 1) {
         return List.of("dar");
      } else if (args.length == 2 && args[0].equalsIgnoreCase("dar")) {
         return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
      } else {
         return args.length == 3 && args[0].equalsIgnoreCase("dar") ? Arrays.stream(Runas.TipoRuna.values()).map(t -> t.chave).toList() : List.of();
      }
   }

   private static final class HolderGuia implements InventoryHolder {
      Inventory inv;

      @Override
      public Inventory getInventory() {
         return this.inv;
      }
   }

   public static enum TipoRuna {
      VAMPIRISMO(
         "vampirismo", "Runa de Vampirismo", "\ud83e\ude78", Material.REDSTONE, "Espadas, Machados ou Tridentes", "Cura 1,5 HP a cada golpe (recarga 3s)."
      ),
      COLHEITA_AREA(
         "colheita_area", "Runa da Colheita", "\ud83c\udf3e", Material.WHEAT, "Enxadas", "Colhe e replanta automaticamente uma área 3x3 de plantações maduras."
      ),
      PASSOS_SILENCIOSOS(
         "passos_silenciosos",
         "Runa dos Passos Silenciosos",
         "\ud83d\udc3e",
         Material.PHANTOM_MEMBRANE,
         "Botas",
         "-35% de dano de queda e passos furtivos mais ágeis."
      ),
      ESCUDO_SOLAR(
         "escudo_solar", "Runa do Escudo Solar", "☀", Material.GOLD_INGOT, "Elmos", "Protege raças noturnas contra o sol forte do Verão e reduz fogo solar."
      ),
      IMA_ITENS(
         "ima_itens",
         "Runa do Ímã",
         "\ud83e\uddf2",
         Material.AMETHYST_SHARD,
         "Peitorais ou Picaretas",
         "Puxa automaticamente itens dropados num raio de 6 blocos."
      ),
      TROVAO(
         "trovao",
         "Runa do Trovão",
         "⚡",
         Material.LIGHTNING_ROD,
         "Espadas, Machados, Arcos, Bestas ou Tridentes",
         "18% de chance de invocar um raio (+3 dano, recarga 6s)."
      );

      public final String chave;
      public final String nome;
      public final String iconeTxt;
      public final Material materialPedra;
      public final String alvoTexto;
      public final String efeitoTexto;

      private TipoRuna(String chave, String nome, String iconeTxt, Material materialPedra, String alvoTexto, String efeitoTexto) {
         this.chave = chave;
         this.nome = nome;
         this.iconeTxt = iconeTxt;
         this.materialPedra = materialPedra;
         this.alvoTexto = alvoTexto;
         this.efeitoTexto = efeitoTexto;
      }

      public static Runas.TipoRuna porChave(String s) {
         if (s == null) {
            return null;
         } else {
            for (Runas.TipoRuna t : values()) {
               if (t.chave.equalsIgnoreCase(s) || t.name().equalsIgnoreCase(s)) {
                  return t;
               }
            }

            return null;
         }
      }
   }
}
