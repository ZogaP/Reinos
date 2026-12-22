package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.Map.Entry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public final class Reliquias implements Listener, CommandExecutor, TabCompleter {
   private static final long EXPIRA_INATIVO_MS = 432000000L;
   private final ReinosPlugin p;
   public final NamespacedKey kReliquia;
   private final File arquivo;
   public final EnumMap<Reliquias.TipoReliquia, Reliquias.Registro> registros = new EnumMap<>(Reliquias.TipoReliquia.class);
   private final Map<UUID, Long> cdCalice = new HashMap<>();

   public Reliquias(ReinosPlugin p) {
      this.p = p;
      this.kReliquia = new NamespacedKey(p, "reliquia_unica");
      this.arquivo = new File(p.getDataFolder(), "reliquias.yml");
   }

   public void iniciar() {
      this.carregar();
      Bukkit.getPluginManager().registerEvents(this, this.p);
      Bukkit.getScheduler().runTaskTimer(this.p, this::tique, 40L, 40L);
   }

   public ItemStack criarItem(Reliquias.TipoReliquia t) {
      ItemStack it = new ItemStack(t.material);
      it.setData(DataComponentTypes.ITEM_NAME, Component.text("\ud83d\udc51 " + t.iconeTxt + " " + t.nome, NamedTextColor.GOLD, TextDecoration.BOLD));
      it.setData(
         DataComponentTypes.LORE,
         ItemLore.lore(
            List.of(
               Component.text("RELÍQUIA ÚNICA 1-DE-1 DO SERVIDOR", NamedTextColor.LIGHT_PURPLE).decoration(TextDecoration.ITALIC, false),
               Component.text(t.efeito, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
               Component.text("Mantenha no inventário para ativar seu poder!", NamedTextColor.AQUA).decoration(TextDecoration.ITALIC, false),
               Component.text("Atenção: pode ser tomada em PvP e aparece em /reliquias.", NamedTextColor.RED).decoration(TextDecoration.ITALIC, false)
            )
         )
      );
      it.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
      it.editMeta(m -> m.getPersistentDataContainer().set(this.kReliquia, PersistentDataType.STRING, t.chave));
      return it;
   }

   public Reliquias.TipoReliquia deItem(ItemStack it) {
      return it != null && it.hasItemMeta()
         ? Reliquias.TipoReliquia.porChave(it.getItemMeta().getPersistentDataContainer().get(this.kReliquia, PersistentDataType.STRING))
         : null;
   }

   public boolean jogadorPossui(Player pl, Reliquias.TipoReliquia t) {
      Reliquias.Registro r = this.registros.get(t);
      if (r != null && pl.getUniqueId().equals(r.portador)) {
         for (ItemStack it : pl.getInventory().getContents()) {
            if (this.deItem(it) == t) {
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }

   public void atribuir(Player pl, Reliquias.TipoReliquia t) {
      Reliquias.Registro r = this.registros.computeIfAbsent(t, k -> new Reliquias.Registro());
      r.portador = pl.getUniqueId();
      r.nomePortador = pl.getName();
      r.vistoEm = System.currentTimeMillis();

      for (Player outro : Bukkit.getOnlinePlayers()) {
         if (!outro.equals(pl)) {
            this.removerDoInventario(outro, t);
         }
      }

      if (!this.jogadorPossui(pl, t)) {
         pl.getInventory().addItem(new ItemStack[]{this.criarItem(t)}).values().forEach(s -> pl.getWorld().dropItem(pl.getLocation(), s));
      }

      this.salvar();
      Bukkit.broadcast(
         Component.text("\ud83d\udc51 " + pl.getName() + " agora detém a Relíquia Única: " + t.iconeTxt + " " + t.nome + "! (/reliquias)", NamedTextColor.GOLD)
      );
   }

   private void removerDoInventario(Player pl, Reliquias.TipoReliquia t) {
      ItemStack[] cts = pl.getInventory().getContents();

      for (int i = 0; i < cts.length; i++) {
         if (this.deItem(cts[i]) == t) {
            pl.getInventory().setItem(i, null);
         }
      }
   }

   public Reliquias.TipoReliquia tentarConcederLivre(Player heroi) {
      if (heroi == null) {
         return null;
      } else {
         List<Reliquias.TipoReliquia> livres = new ArrayList<>();

         for (Reliquias.TipoReliquia t : Reliquias.TipoReliquia.values()) {
            Reliquias.Registro r = this.registros.get(t);
            if (r == null || r.portador == null) {
               livres.add(t);
            }
         }

         if (livres.isEmpty()) {
            return null;
         } else {
            Reliquias.TipoReliquia escolhida = livres.get(new Random().nextInt(livres.size()));
            this.atribuir(heroi, escolhida);
            return escolhida;
         }
      }
   }

   private void tique() {
      long agora = System.currentTimeMillis();

      for (Reliquias.TipoReliquia t : Reliquias.TipoReliquia.values()) {
         Reliquias.Registro r = this.registros.get(t);
         if (r != null && r.portador != null) {
            Player dono = Bukkit.getPlayer(r.portador);
            if (dono != null) {
               r.vistoEm = agora;
               r.nomePortador = dono.getName();
               if (this.jogadorPossui(dono, t)) {
                  this.aplicarAura(dono, t);
               }
            } else if (agora - r.vistoEm > 432000000L) {
               r.portador = null;
               r.nomePortador = null;
               this.salvar();
               Bukkit.broadcast(
                  Component.text(
                     "\ud83d\udc51 A Relíquia "
                        + t.iconeTxt
                        + " "
                        + t.nome
                        + " retornou ao mundo (portador inativo)! Derrote um Chefe Mundial para conquistá-la!",
                     NamedTextColor.GOLD
                  )
               );
            }
         }
      }

      for (Player pl : Bukkit.getOnlinePlayers()) {
         for (ItemStack it : pl.getInventory().getContents()) {
            Reliquias.TipoReliquia tx = this.deItem(it);
            if (tx != null) {
               Reliquias.Registro r = this.registros.get(tx);
               if (r == null || !pl.getUniqueId().equals(r.portador)) {
                  this.removerDoInventario(pl, tx);
               }
            }
         }
      }
   }

   private void aplicarAura(Player pl, Reliquias.TipoReliquia t) {
      switch (t) {
         case COROA_ECLIPSE:
            pl.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 300, 0, true, false, false));
            if (pl.getFireTicks() > 0 && pl.getLocation().getBlock().getLightFromSky() >= 14) {
               pl.setFireTicks(0);
            }
            break;
         case CALICE_SANGUE:
            pl.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 80, 0, true, false, false));
            break;
         case ORBE_MARES:
            pl.addPotionEffect(new PotionEffect(PotionEffectType.CONDUIT_POWER, 80, 0, true, false, false));
            if (pl.isInWater()) {
               pl.addPotionEffect(new PotionEffect(PotionEffectType.DOLPHINS_GRACE, 80, 0, true, false, false));
            }
            break;
         case MARTELO_PRIMORDIAL:
            pl.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, 80, 1, true, false, false));
            pl.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 80, 0, true, false, false));
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void combateReliquia(EntityDamageByEntityEvent e) {
      Player atk = e.getDamager() instanceof Player plx ? plx : (e.getDamager() instanceof Projectile pr && pr.getShooter() instanceof Player pl ? pl : null);
      if (atk != null) {
         double mult = 1.0;
         if (this.jogadorPossui(atk, Reliquias.TipoReliquia.COROA_ECLIPSE)
            && (Racas.noite(atk) || this.p.climaLocal != null && this.p.climaLocal.emNoiteLocal(atk.getLocation()))) {
            mult += 0.15;
         }

         if (this.jogadorPossui(atk, Reliquias.TipoReliquia.ORBE_MARES) && (atk.isInWater() || atk.getWorld().hasStorm())) {
            mult += 0.2;
         }

         if (this.jogadorPossui(atk, Reliquias.TipoReliquia.MARTELO_PRIMORDIAL) && e.getDamager() instanceof Player) {
            mult += 0.12;
         }

         if (mult > 1.0) {
            e.setDamage(e.getDamage() * mult);
         }

         if (this.jogadorPossui(atk, Reliquias.TipoReliquia.CALICE_SANGUE)) {
            long agora = System.currentTimeMillis();
            if (agora - this.cdCalice.getOrDefault(atk.getUniqueId(), 0L) >= 4000L) {
               this.cdCalice.put(atk.getUniqueId(), agora);
               AttributeInstance max = atk.getAttribute(Attribute.MAX_HEALTH);
               if (max != null) {
                  atk.setHealth(Math.min(max.getValue(), atk.getHealth() + 2.0));
               }
            }
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH
   )
   public void mortePortador(PlayerDeathEvent e) {
      Player vit = e.getEntity();
      Player killer = vit.getKiller();

      for (Reliquias.TipoReliquia t : Reliquias.TipoReliquia.values()) {
         Reliquias.Registro r = this.registros.get(t);
         if (r != null && vit.getUniqueId().equals(r.portador)) {
            e.getDrops().removeIf(it -> this.deItem(it) == t);
            if (killer != null && !killer.equals(vit)) {
               this.atribuir(killer, t);
            } else {
               r.portador = null;
               r.nomePortador = null;
               this.salvar();
               Bukkit.broadcast(
                  Component.text(
                     "\ud83d\udc51 " + vit.getName() + " perdeu a Relíquia " + t.nome + "! Ela voltou para os Chefes Mundiais!", NamedTextColor.GOLD
                  )
               );
            }
         }
      }
   }

   private void carregar() {
      this.registros.clear();
      if (this.arquivo.exists()) {
         YamlConfiguration y = YamlConfiguration.loadConfiguration(this.arquivo);
         ConfigurationSection sec = y.getConfigurationSection("reliquias");
         if (sec != null) {
            for (String k : sec.getKeys(false)) {
               Reliquias.TipoReliquia t = Reliquias.TipoReliquia.porChave(k);
               if (t != null) {
                  Reliquias.Registro r = new Reliquias.Registro();
                  String u = sec.getString(k + ".portador");
                  if (u != null && !u.isBlank()) {
                     try {
                        r.portador = UUID.fromString(u);
                     } catch (Exception var9) {
                     }
                  }

                  r.nomePortador = sec.getString(k + ".nome", null);
                  r.vistoEm = sec.getLong(k + ".vistoEm", System.currentTimeMillis());
                  this.registros.put(t, r);
               }
            }
         }
      }
   }

   public void salvar() {
      YamlConfiguration y = new YamlConfiguration();

      for (Entry<Reliquias.TipoReliquia, Reliquias.Registro> e : this.registros.entrySet()) {
         String k = "reliquias." + e.getKey().chave + ".";
         y.set(k + "portador", e.getValue().portador == null ? null : e.getValue().portador.toString());
         y.set(k + "nome", e.getValue().nomePortador);
         y.set(k + "vistoEm", e.getValue().vistoEm);
      }

      try {
         y.save(this.arquivo);
      } catch (IOException var5) {
      }
   }

   public void abrir(Player pl) {
      Reliquias.HolderMenu h = new Reliquias.HolderMenu();
      Inventory inv = Bukkit.createInventory(h, 27, Component.text("Relíquias Únicas (1-de-1)"));
      h.inv = inv;
      int[] slots = new int[]{10, 12, 14, 16};
      Reliquias.TipoReliquia[] vals = Reliquias.TipoReliquia.values();

      for (int i = 0; i < vals.length; i++) {
         Reliquias.TipoReliquia t = vals[i];
         Reliquias.Registro r = this.registros.get(t);
         List<String> lore = new ArrayList<>();
         lore.add(t.efeito);
         lore.add("");
         if (r != null && r.portador != null) {
            Player on = Bukkit.getPlayer(r.portador);
            Dados.Reino rk = this.p.armazem.reinoDe(r.portador);
            lore.add("Portador: " + (r.nomePortador == null ? "?" : r.nomePortador) + (on != null ? " (ONLINE)" : " (offline)"));
            lore.add("Reino: " + (rk == null ? "Sem reino" : rk.nome));
            if (on != null) {
               int rx = on.getLocation().getBlockX() / 100 * 100;
               int rz = on.getLocation().getBlockZ() / 100 * 100;
               lore.add("Região aproximada: ~" + rx + ", ~" + rz + " (" + on.getWorld().getName() + ")");
            }
         } else {
            lore.add("Status: ✦ LIVRE NO MUNDO!");
            lore.add("Derrote um Chefe Mundial (/chefe) para conquistar!");
         }

         ItemStack it = new ItemStack(t.material);
         it.setData(DataComponentTypes.ITEM_NAME, Component.text("\ud83d\udc51 " + t.iconeTxt + " " + t.nome, NamedTextColor.GOLD));
         it.setData(
            DataComponentTypes.LORE,
            ItemLore.lore(lore.stream().map(s -> Component.text(s, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false)).toList())
         );
         it.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
         inv.setItem(slots[i], it);
      }

      pl.openInventory(inv);
   }

   @EventHandler
   public void clicar(InventoryClickEvent e) {
      if (e.getView().getTopInventory().getHolder() instanceof Reliquias.HolderMenu) {
         e.setCancelled(true);
      }
   }

   @EventHandler
   public void arrastar(InventoryDragEvent e) {
      if (e.getView().getTopInventory().getHolder() instanceof Reliquias.HolderMenu) {
         e.setCancelled(true);
      }
   }

   @Override
   public boolean onCommand(CommandSender s, Command cmd, String label, String[] args) {
      if (args.length >= 3 && args[0].equalsIgnoreCase("dar") && s.hasPermission("reinos.admin")) {
         Player alvo = Bukkit.getPlayerExact(args[1]);
         Reliquias.TipoReliquia t = Reliquias.TipoReliquia.porChave(args[2]);
         if (alvo != null && t != null) {
            this.atribuir(alvo, t);
            return true;
         } else {
            s.sendMessage(Component.text("Use: /reliquias dar <jogador> <coroa_eclipse|calice_sangue|orbe_mares|martelo_primordial>", NamedTextColor.RED));
            return true;
         }
      } else if (args.length >= 2 && args[0].equalsIgnoreCase("resetar") && s.hasPermission("reinos.admin")) {
         Reliquias.TipoReliquia t = Reliquias.TipoReliquia.porChave(args[1]);
         if (t != null) {
            this.registros.remove(t);

            for (Player on : Bukkit.getOnlinePlayers()) {
               this.removerDoInventario(on, t);
            }

            this.salvar();
            s.sendMessage(Component.text("Relíquia " + t.nome + " resetada para o mundo.", NamedTextColor.YELLOW));
         }

         return true;
      } else {
         if (s instanceof Player pl) {
            this.abrir(pl);
         }

         return true;
      }
   }

   @Override
   public List<String> onTabComplete(CommandSender s, Command cmd, String alias, String[] args) {
      if (!s.hasPermission("reinos.admin")) {
         return List.of();
      } else if (args.length == 1) {
         return List.of("dar", "resetar");
      } else if (args.length == 2 && args[0].equalsIgnoreCase("dar")) {
         return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
      } else if (args.length == 2 && args[0].equalsIgnoreCase("resetar")) {
         return Arrays.stream(Reliquias.TipoReliquia.values()).map(t -> t.chave).toList();
      } else {
         return args.length == 3 && args[0].equalsIgnoreCase("dar") ? Arrays.stream(Reliquias.TipoReliquia.values()).map(t -> t.chave).toList() : List.of();
      }
   }

   private static final class HolderMenu implements InventoryHolder {
      Inventory inv;

      @Override
      public Inventory getInventory() {
         return this.inv;
      }
   }

   public static final class Registro {
      public UUID portador;
      public String nomePortador;
      public long vistoEm;
   }

   public static enum TipoReliquia {
      COROA_ECLIPSE(
         "coroa_eclipse", "Coroa do Eclipse", "\ud83c\udf11", Material.NETHERITE_HELMET, "Imunidade solar total, Visão Noturna e +15% de dano à noite/eclipse."
      ),
      CALICE_SANGUE(
         "calice_sangue",
         "Cálice de Sangue Eterno",
         "\ud83e\ude78",
         Material.TOTEM_OF_UNDYING,
         "Roubo de vida (+2 HP / 4s), Regeneração I e -50% gasto de sangue (Vampiros)!"
      ),
      ORBE_MARES(
         "orbe_mares", "Orbe das Marés", "\ud83c\udf0a", Material.HEART_OF_THE_SEA, "Poder do Conduto, Graça do Golfinho e +20% de dano na água ou chuva."
      ),
      MARTELO_PRIMORDIAL(
         "martelo_primordial", "Martelo Primordial", "\ud83d\udd28", Material.MACE, "Pressa II constante, Resistência I e +12% de dano corpo a corpo."
      );

      public final String chave;
      public final String nome;
      public final String iconeTxt;
      public final Material material;
      public final String efeito;

      private TipoReliquia(String chave, String nome, String iconeTxt, Material material, String efeito) {
         this.chave = chave;
         this.nome = nome;
         this.iconeTxt = iconeTxt;
         this.material = material;
         this.efeito = efeito;
      }

      public static Reliquias.TipoReliquia porChave(String s) {
         if (s == null) {
            return null;
         } else {
            for (Reliquias.TipoReliquia t : values()) {
               if (t.chave.equalsIgnoreCase(s) || t.name().equalsIgnoreCase(s)) {
                  return t;
               }
            }

            return null;
         }
      }
   }
}
