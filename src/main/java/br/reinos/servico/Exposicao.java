package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.World.Environment;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.entity.Trident;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public final class Exposicao implements Listener {
   private final ReinosPlugin p;
   private final NamespacedKey kExp;
   private final NamespacedKey kHid;
   private final NamespacedKey kFiltro;
   private final NamespacedKey kAtaduras;
   private final NamespacedKey kAnfibia;
   private final NamespacedKey kBalde;
   private final NamespacedKey kCargas;
   private final NamespacedKey kMundo;
   private final Set<UUID> queimandoComCapacete = new HashSet<>();
   private final Map<UUID, Integer> passo = new HashMap<>();

   public Exposicao(ReinosPlugin p) {
      this.p = p;
      this.kExp = new NamespacedKey(p, "exposicao_sol");
      this.kHid = new NamespacedKey(p, "hidratacao");
      this.kFiltro = new NamespacedKey(p, "filtro_solar_ate");
      this.kAtaduras = new NamespacedKey(p, "ataduras_ate");
      this.kAnfibia = new NamespacedKey(p, "pele_anfibia_ate");
      this.kBalde = new NamespacedKey(p, "balde_ate");
      this.kCargas = new NamespacedKey(p, "cantil_cargas");
      this.kMundo = NamespacedKey.fromString("reinosmundo:item");
      Bukkit.getPluginManager().registerEvents(this, p);
      Bukkit.getScheduler().runTaskTimer(p, () -> Bukkit.getOnlinePlayers().forEach(this::tique), 20L, 20L);
   }

   private Raca raca(Player pl) {
      Dados.Jogador j = this.p.armazem.jogadores.get(pl.getUniqueId());
      return j == null ? null : j.raca;
   }

   static boolean sofreComSol(Raca r) {
      return r != null && r.sofreComSol();
   }

   private String idMundo(ItemStack it) {
      return it != null && !it.getType().isAir() && it.hasItemMeta() && this.kMundo != null
         ? it.getItemMeta().getPersistentDataContainer().get(this.kMundo, PersistentDataType.STRING)
         : null;
   }

   private long agora() {
      return System.currentTimeMillis();
   }

   private double num(Player pl, NamespacedKey k, double padrao) {
      return pl.getPersistentDataContainer().getOrDefault(k, PersistentDataType.DOUBLE, padrao);
   }

   private long ate(Player pl, NamespacedKey k) {
      return pl.getPersistentDataContainer().getOrDefault(k, PersistentDataType.LONG, 0L);
   }

   private void tique(Player pl) {
      if (pl.getGameMode() != GameMode.CREATIVE && pl.getGameMode() != GameMode.SPECTATOR && !pl.isDead()) {
         Raca r = this.raca(pl);
         if (r != null) {
            int n = this.passo.merge(pl.getUniqueId(), 1, Integer::sum);
            if (sofreComSol(r)) {
               this.sol(pl, r, n);
            }

            if (r == Raca.TRITAO) {
               this.agua(pl, n);
            }
         }
      }
   }

   static double intensidade(World w) {
      if (w.getEnvironment() == Environment.NORMAL && !w.hasStorm()) {
         long t = Math.floorMod(w.getTime() + 500L, 24000L);
         return t > 13000L ? 0.0 : Math.max(0.15, Math.sin(Math.PI * t / 13000.0));
      } else {
         return 0.0;
      }
   }

   static boolean exposto(Player pl) {
      if (!(intensidade(pl.getWorld()) <= 0.0) && !pl.isInWater()) {
         Block olhos = pl.getEyeLocation().getBlock();
         return olhos.getLightFromSky() >= 14;
      } else {
         return false;
      }
   }

   private Exposicao.Protecao protecao(Player pl) {
      long t = this.agora();
      if (this.ate(pl, this.kFiltro) <= t && this.ate(pl, this.kAtaduras) <= t) {
         PlayerInventory inv = pl.getInventory();
         if ("sombrinha".equals(this.idMundo(inv.getItemInOffHand()))) {
            return Exposicao.Protecao.TOTAL;
         } else {
            ItemStack cab = inv.getHelmet();
            if ("capuz_sombrio".equals(this.idMundo(cab))) {
               return Exposicao.Protecao.TOTAL;
            } else if (couro(cab) && couro(inv.getChestplate()) && couro(inv.getLeggings()) && couro(inv.getBoots())) {
               return Exposicao.Protecao.TOTAL;
            } else {
               return cab != null && !cab.getType().isAir() && !this.p.racas.ehAcessorio(cab) ? Exposicao.Protecao.CAPACETE : Exposicao.Protecao.NENHUMA;
            }
         }
      } else {
         return Exposicao.Protecao.TOTAL;
      }
   }

   private static boolean couro(ItemStack it) {
      return it != null && it.getType().name().startsWith("LEATHER_");
   }

   private String motivo(Player pl) {
      long t = this.agora();
      if (this.ate(pl, this.kFiltro) > t) {
         return "filtro solar " + (this.ate(pl, this.kFiltro) - t) / 60000L + "min";
      } else if (this.ate(pl, this.kAtaduras) > t) {
         return "ataduras " + (this.ate(pl, this.kAtaduras) - t) / 60000L + "min";
      } else if ("sombrinha".equals(this.idMundo(pl.getInventory().getItemInOffHand()))) {
         return "sombrinha";
      } else {
         return "capuz_sombrio".equals(this.idMundo(pl.getInventory().getHelmet())) ? "capuz" : "roupa de couro";
      }
   }

   private void sol(Player pl, Raca r, int n) {
      PersistentDataContainer d = pl.getPersistentDataContainer();
      double exp = this.num(pl, this.kExp, 0.0);
      boolean sobEclipse = this.p.climaLocal != null && this.p.climaLocal.protegidoDoSol(pl.getLocation());
      boolean exp0 = !sobEclipse && exposto(pl);
      Exposicao.Protecao pr = exp0 ? this.protecao(pl) : Exposicao.Protecao.TOTAL;
      double forca = intensidade(pl.getWorld());
      if (exp0 && pr != Exposicao.Protecao.TOTAL) {
         exp += 0.35 + 0.65 * forca;
      } else {
         exp = Math.max(0.0, exp - 2.0);
      }

      d.set(this.kExp, PersistentDataType.DOUBLE, exp);
      boolean capacete = pr == Exposicao.Protecao.CAPACETE;
      if (r == Raca.ELFO_SOMBRIO) {
         double f = capacete ? 3.0 : 1.0;
         if (exp >= 3.0 * f) {
            this.efeito(pl, PotionEffectType.WEAKNESS, 0);
         }

         if (exp >= 10.0 * f) {
            this.efeito(pl, PotionEffectType.SLOWNESS, 0);
         }

         if (exp >= 20.0 * f) {
            this.efeito(pl, PotionEffectType.DARKNESS, 0);
         }

         if (exp >= 45.0 * f) {
            this.efeito(pl, PotionEffectType.BLINDNESS, 0);
         }

         if (exp0 && pr != Exposicao.Protecao.TOTAL && exp > 0.0) {
            pl.sendActionBar(
               Component.text(
                  "☀ Ofuscado pelo sol" + (exp >= 20.0 * f ? ": a vista escurece!" : "") + (capacete ? " · o capacete ajuda um pouco" : " · procure sombra"),
                  NamedTextColor.YELLOW
               )
            );
         } else if (exp0 && n % 15 == 0) {
            pl.sendActionBar(Component.text("☂ Protegido do sol (" + this.motivo(pl) + ")", NamedTextColor.GRAY));
         }
      } else {
         int limite = capacete ? 10 : 3;
         if (exp >= limite && exp0 && pr != Exposicao.Protecao.TOTAL) {
            pl.setFireTicks(Math.max(pl.getFireTicks(), 40));
            if (capacete) {
               this.queimandoComCapacete.add(pl.getUniqueId());
            } else {
               this.queimandoComCapacete.remove(pl.getUniqueId());
            }

            pl.sendActionBar(
               Component.text("☀ Queimando no sol!" + (capacete ? " O capacete reduz o dano pela metade." : " Procure sombra."), NamedTextColor.RED)
            );
         } else {
            this.queimandoComCapacete.remove(pl.getUniqueId());
            if (exp0 && pr != Exposicao.Protecao.TOTAL) {
               pl.sendActionBar(
                  Component.text(
                     "☀ Sol: queima em " + (int)Math.ceil((limite - exp) / (0.35 + 0.65 * forca)) + "s" + (capacete ? " (o capacete atrasa)" : ""),
                     NamedTextColor.GOLD
                  )
               );
            } else if (exp0 && n % 15 == 0) {
               pl.sendActionBar(Component.text("☂ Protegido do sol (" + this.motivo(pl) + ")", NamedTextColor.GRAY));
            }
         }
      }
   }

   private void efeito(Player pl, PotionEffectType t, int amp) {
      pl.addPotionEffect(new PotionEffect(t, 50, amp, true, false, true));
   }

   @EventHandler(
      ignoreCancelled = true,
      priority = EventPriority.HIGH
   )
   public void dano(EntityDamageEvent e) {
      if (e.getEntity() instanceof Player pl) {
         DamageCause c = e.getCause();
         if ((c == DamageCause.FIRE_TICK || c == DamageCause.FIRE) && this.queimandoComCapacete.contains(pl.getUniqueId())) {
            e.setDamage(e.getDamage() * 0.5);
         }
      }
   }

   @EventHandler
   public void morte(PlayerDeathEvent e) {
      Player pl = e.getPlayer();
      EntityDamageEvent ultimo = pl.getLastDamageCause();
      if (this.raca(pl) == Raca.VAMPIRO && ultimo != null) {
         DamageCause c = ultimo.getCause();
         if ((c == DamageCause.FIRE_TICK || c == DamageCause.FIRE) && this.num(pl, this.kExp, 0.0) >= 3.0) {
            ItemStack cinzas = this.itemMundo("cinzas_vampiro", 1 + new Random().nextInt(2));
            if (cinzas != null) {
               e.getDrops().add(cinzas);
            }
         }

         pl.getPersistentDataContainer().set(this.kExp, PersistentDataType.DOUBLE, 0.0);
      }
   }

   private boolean quente(Player pl) {
      Block b = pl.getLocation().getBlock();
      return b.getTemperature() >= 1.5;
   }

   private static boolean marOuRio(Block b) {
      String k = b.getBiome().getKey().getKey();
      return k.contains("ocean") || k.contains("river") || k.contains("beach") || k.contains("recife") || k.contains("mar");
   }

   public double hidratacao(Player pl) {
      return this.num(pl, this.kHid, 100.0);
   }

   private void hidratar(Player pl, double v) {
      pl.getPersistentDataContainer().set(this.kHid, PersistentDataType.DOUBLE, Math.max(0.0, Math.min(100.0, v)));
   }

   private void agua(Player pl, int n) {
      double h = this.hidratacao(pl);
      boolean molhado = pl.isInWaterOrRain() || this.p.climaLocal != null && this.p.climaLocal.emChuvaLocal(pl.getLocation());
      if (this.ate(pl, this.kAnfibia) > this.agora()) {
         h = 100.0;
      } else if (molhado) {
         h += 10.0;
      } else {
         double perda = 0.3333333333333333;
         if (pl.getWorld().getEnvironment() == Environment.NETHER) {
            perda *= 10.0;
         } else if (this.quente(pl)) {
            perda *= 3.0;
         }

         if ("peitoral_escamas".equals(this.idMundo(pl.getInventory().getChestplate()))) {
            perda *= 0.5;
         }

         h -= perda;
      }

      h = Math.max(0.0, Math.min(100.0, h));
      this.hidratar(pl, h);
      if (h < 30.0) {
         this.efeito(pl, PotionEffectType.SLOWNESS, h < 10.0 ? 1 : 0);
      }

      if (h < 10.0) {
         this.efeito(pl, PotionEffectType.WEAKNESS, 0);
         if (n % 3 == 0 && pl.getHealth() > 2.0) {
            pl.damage(1.0);
         }
      }

      if ((h < 100.0 || h < 100.0) && (n % 2 == 0 || h < 30.0 || h > h)) {
         int cheios = (int)Math.round(h / 10.0);
         NamedTextColor cor = h < 10.0 ? NamedTextColor.RED : (h < 30.0 ? NamedTextColor.GOLD : NamedTextColor.AQUA);
         pl.sendActionBar(
            Component.text("\ud83d\udca7 Hidratação " + (int)h + "% ", cor)
               .append(Component.text("▮".repeat(cheios), cor))
               .append(Component.text("▯".repeat(10 - cheios), NamedTextColor.DARK_GRAY))
               .append(Component.text(h > h ? "  ↑" : (h < 30.0 ? "  procure água!" : ""), cor))
         );
      }
   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void balde(PlayerBucketEmptyEvent e) {
      Player pl = e.getPlayer();
      if (this.raca(pl) == Raca.TRITAO && e.getBucket() == Material.WATER_BUCKET) {
         if (!marOuRio(e.getBlock())) {
            long falta = this.ate(pl, this.kBalde) - this.agora();
            if (falta > 0L) {
               pl.sendActionBar(
                  Component.text("\ud83d\udca7 A pele ainda está úmida: o balde só ajuda de novo em " + (falta / 1000L + 1L) + "s", NamedTextColor.GRAY)
               );
            } else {
               this.hidratar(pl, this.hidratacao(pl) + 20.0);
               pl.getPersistentDataContainer().set(this.kBalde, PersistentDataType.LONG, this.agora() + 60000L);
               pl.sendActionBar(Component.text("\ud83d\udca7 +20% de hidratação (água doce de balde ajuda pouco)", NamedTextColor.AQUA));
            }
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH
   )
   public void usar(PlayerInteractEvent e) {
      if (e.getAction() == Action.RIGHT_CLICK_AIR || e.getAction() == Action.RIGHT_CLICK_BLOCK) {
         ItemStack it = e.getItem();
         String id = this.idMundo(it);
         if (id != null) {
            Player pl = e.getPlayer();
            switch (id) {
               case "ataduras_mumia":
                  e.setCancelled(true);
                  if (e.getHand() != EquipmentSlot.HAND && e.getHand() != EquipmentSlot.OFF_HAND) {
                     return;
                  }

                  if (!sofreComSol(this.raca(pl))) {
                     pl.sendActionBar(
                        Component.text("As ataduras protegem do sol quem sofre com ele (vampiros, mortos-vivos e elfos sombrios).", NamedTextColor.GRAY)
                     );
                     return;
                  }

                  it.setAmount(it.getAmount() - 1);
                  pl.getPersistentDataContainer().set(this.kAtaduras, PersistentDataType.LONG, Math.max(this.agora(), this.ate(pl, this.kAtaduras)) + 1200000L);
                  pl.getWorld().playSound(pl.getLocation(), Sound.ITEM_ARMOR_EQUIP_LEATHER, 1.0F, 0.8F);
                  pl.sendMessage(
                     Component.text(
                        "Você se enfaixou: protegido do sol por " + (this.ate(pl, this.kAtaduras) - this.agora()) / 60000L + " minutos.", NamedTextColor.GOLD
                     )
                  );
                  break;
               case "cantil_mares":
                  e.setCancelled(true);
                  if (e.getHand() != EquipmentSlot.HAND) {
                     return;
                  }

                  int cargas = it.getItemMeta().getPersistentDataContainer().getOrDefault(this.kCargas, PersistentDataType.INTEGER, 0);
                  Block alvo = pl.getTargetBlockExact(5, FluidCollisionMode.ALWAYS);
                  boolean aguaSalgada = alvo != null && alvo.getType() == Material.WATER && marOuRio(alvo)
                     || pl.isInWater() && marOuRio(pl.getLocation().getBlock());
                  if (aguaSalgada && cargas < 3) {
                     this.cargas(it, 3);
                     pl.getWorld().playSound(pl.getLocation(), Sound.ITEM_BOTTLE_FILL, 1.0F, 1.0F);
                     pl.sendActionBar(Component.text("Cantil cheio: 3 goles", NamedTextColor.AQUA));
                     return;
                  }

                  if (alvo != null && alvo.getType() == Material.WATER && !aguaSalgada) {
                     pl.sendActionBar(Component.text("O cantil só se enche no mar ou num rio.", NamedTextColor.GRAY));
                     return;
                  }

                  if (cargas <= 0) {
                     pl.sendActionBar(Component.text("Cantil vazio. Encha no mar ou num rio.", NamedTextColor.GRAY));
                     return;
                  }

                  if (this.raca(pl) != Raca.TRITAO) {
                     pl.sendActionBar(Component.text("Água salgada... só um tritão aproveita isso.", NamedTextColor.GRAY));
                     return;
                  }

                  if (this.hidratacao(pl) >= 100.0) {
                     pl.sendActionBar(Component.text("Você já está hidratado.", NamedTextColor.GRAY));
                     return;
                  }

                  this.cargas(it, cargas - 1);
                  this.hidratar(pl, this.hidratacao(pl) + 50.0);
                  pl.getWorld().playSound(pl.getLocation(), Sound.ENTITY_GENERIC_DRINK, 1.0F, 1.0F);
                  pl.sendActionBar(Component.text("\ud83d\udca7 +50% de hidratação · restam " + (cargas - 1) + " goles", NamedTextColor.AQUA));
            }
         }
      }
   }

   private void cargas(ItemStack it, int n) {
      it.editMeta(m -> m.getPersistentDataContainer().set(this.kCargas, PersistentDataType.INTEGER, n));
      List<Component> lore = new ArrayList<>();
      lore.add(
         Component.text("3 goles: cada um devolve 50% de hidratação. Encha no mar ou num rio", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false)
      );
      lore.add(Component.text("Goles: " + "●".repeat(n) + "○".repeat(3 - n), NamedTextColor.AQUA).decoration(TextDecoration.ITALIC, false));
      it.setData(DataComponentTypes.LORE, ItemLore.lore(lore));
   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void beber(PlayerItemConsumeEvent e) {
      String id = this.idMundo(e.getItem());
      if (id != null) {
         Player pl = e.getPlayer();
         switch (id) {
            case "elixir_filtro_solar":
            case "elixir_filtro_forte":
               long min = id.equals("elixir_filtro_forte") ? 20L : 6L;
               pl.getPersistentDataContainer().set(this.kFiltro, PersistentDataType.LONG, Math.max(this.agora(), this.ate(pl, this.kFiltro)) + min * 60000L);
               pl.sendMessage(
                  Component.text("Filtro solar ativo por " + (this.ate(pl, this.kFiltro) - this.agora()) / 60000L + " minutos.", NamedTextColor.GOLD)
               );
               break;
            case "pocao_pele_anfibia":
               pl.getPersistentDataContainer().set(this.kAnfibia, PersistentDataType.LONG, this.agora() + 480000L);
               if (this.raca(pl) == Raca.TRITAO) {
                  this.hidratar(pl, 100.0);
                  pl.sendMessage(Component.text("Pele anfíbia: hidratação travada em 100% por 8 minutos.", NamedTextColor.AQUA));
               }
         }
      }
   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void arco(EntityShootBowEvent e) {
      if (e.getEntity() instanceof Player pl && "sombrinha".equals(this.idMundo(pl.getInventory().getItemInOffHand()))) {
         e.setCancelled(true);
         pl.sendActionBar(Component.text("Com a sombrinha na mão não dá para atirar.", NamedTextColor.GRAY));
      }
   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void tridente(ProjectileLaunchEvent e) {
      if (e.getEntity() instanceof Trident t && t.getShooter() instanceof Player pl && "sombrinha".equals(this.idMundo(pl.getInventory().getItemInOffHand()))) {
         e.setCancelled(true);
         pl.sendActionBar(Component.text("Com a sombrinha na mão não dá para arremessar.", NamedTextColor.GRAY));
      }
   }

   private Raca exigida(String id) {
      String var2 = id == null ? "" : id;

      return switch (var2) {
         case "ataduras_mumia" -> Raca.MUMIA;
         case "po_de_fada" -> Raca.FADA;
         default -> null;
      };
   }

   @EventHandler
   public void preparar(PrepareItemCraftEvent e) {
      ItemStack res = e.getInventory().getResult();
      Raca precisa = this.exigida(this.idMundo(res));
      if (precisa != null) {
         if (!(e.getView().getPlayer() instanceof Player pl && this.raca(pl) == precisa)) {
            e.getInventory().setResult(null);
         }
      }
   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void fabricar(CraftItemEvent e) {
      Raca precisa = this.exigida(this.idMundo(e.getRecipe().getResult()));
      if (precisa != null) {
         if (!(e.getWhoClicked() instanceof Player pl && this.raca(pl) == precisa)) {
            e.setCancelled(true);
            e.getWhoClicked()
               .sendMessage(
                  Component.text("Só " + (precisa == Raca.MUMIA ? "múmias" : "fadas") + " sabem fazer isso. Compre de quem sabe.", NamedTextColor.RED)
               );
         }
      }
   }

   @EventHandler
   public void sair(PlayerQuitEvent e) {
      this.queimandoComCapacete.remove(e.getPlayer().getUniqueId());
      this.passo.remove(e.getPlayer().getUniqueId());
   }

   private ItemStack itemMundo(String id, int q) {
      try {
         Plugin m = Bukkit.getPluginManager().getPlugin("ReinosMundo");
         if (m != null && m.isEnabled()) {
            Object itens = m.getClass().getField("itens").get(m);
            return (ItemStack)itens.getClass().getMethod("criar", String.class, int.class).invoke(itens, id, q);
         } else {
            return null;
         }
      } catch (RuntimeException | ReflectiveOperationException var5) {
         return null;
      }
   }

   public String estado(Player pl) {
      Raca r = this.raca(pl);
      if (r == Raca.TRITAO) {
         return "Hidratação: " + (int)this.hidratacao(pl) + "%";
      } else {
         return sofreComSol(r)
            ? "Sol: " + (exposto(pl) ? (this.protecao(pl) == Exposicao.Protecao.TOTAL ? "protegido (" + this.motivo(pl) + ")" : "exposto") : "na sombra")
            : null;
      }
   }

   static enum Protecao {
      NENHUMA,
      CAPACETE,
      TOTAL;
   }
}
