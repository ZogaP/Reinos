package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.World.Environment;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.entity.Skeleton;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

public final class CacaTesouro implements Listener, CommandExecutor, TabCompleter {
   private final ReinosPlugin p;
   public final NamespacedKey kMapa;
   private final Map<UUID, CacaTesouro.Expedicao> ativas = new HashMap<>();
   private final Map<UUID, Long> cdCompra = new HashMap<>();

   public CacaTesouro(ReinosPlugin p) {
      this.p = p;
      this.kMapa = new NamespacedKey(p, "mapa_tesouro_lacrado");
   }

   public void iniciar() {
      Bukkit.getPluginManager().registerEvents(this, this.p);
      Bukkit.getScheduler().runTaskTimer(this.p, this::tique, 40L, 40L);
   }

   public ItemStack criarMapa() {
      ItemStack it = new ItemStack(Material.FILLED_MAP);
      it.setData(DataComponentTypes.ITEM_NAME, Component.text("\ud83d\uddfa Mapa do Tesouro Lacrado", NamedTextColor.GOLD));
      it.setData(
         DataComponentTypes.LORE,
         ItemLore.lore(
            List.of(
               Component.text("Revela um Baú Ancestral enterrado nas terras selvagens!", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
               Component.text("• Clique direito para abrir a expedição", NamedTextColor.GREEN).decoration(TextDecoration.ITALIC, false),
               Component.text("• Contém coroas, diamantes e chance de Pedra Rúnica!", NamedTextColor.AQUA).decoration(TextDecoration.ITALIC, false)
            )
         )
      );
      it.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
      it.editMeta(m -> m.getPersistentDataContainer().set(this.kMapa, PersistentDataType.BYTE, (byte)1));
      return it;
   }

   public boolean ehMapa(ItemStack it) {
      return it != null && it.hasItemMeta() && it.getItemMeta().getPersistentDataContainer().has(this.kMapa, PersistentDataType.BYTE);
   }

   @EventHandler(
      priority = EventPriority.HIGH
   )
   public void abrirMapa(PlayerInteractEvent e) {
      if (e.getHand() == EquipmentSlot.HAND) {
         if (e.getAction() == Action.RIGHT_CLICK_AIR || e.getAction() == Action.RIGHT_CLICK_BLOCK) {
            Player pl = e.getPlayer();
            ItemStack mao = pl.getInventory().getItemInMainHand();
            if (this.ehMapa(mao)) {
               e.setCancelled(true);
               if (this.ativas.containsKey(pl.getUniqueId())) {
                  CacaTesouro.Expedicao ex = this.ativas.get(pl.getUniqueId());
                  pl.sendMessage(
                     Component.text("\ud83d\uddfa Você já tem um tesouro marcado em [" + ex.x + ", " + ex.y + ", " + ex.z + "]!", NamedTextColor.YELLOW)
                  );
               } else {
                  World w = pl.getWorld();
                  if (w.getEnvironment() != Environment.NORMAL) {
                     pl.sendMessage(Component.text("Abra o Mapa do Tesouro no mundo normal!", NamedTextColor.RED));
                  } else {
                     double ang = ThreadLocalRandom.current().nextDouble(Math.PI * 2);
                     int dist = ThreadLocalRandom.current().nextInt(320, 820);
                     int tx = pl.getLocation().getBlockX() + (int)Math.round(Math.cos(ang) * dist);
                     int tz = pl.getLocation().getBlockZ() + (int)Math.round(Math.sin(ang) * dist);
                     int ty = Math.max(62, w.getHighestBlockYAt(tx, tz));
                     mao.setAmount(mao.getAmount() - 1);
                     this.ativas.put(pl.getUniqueId(), new CacaTesouro.Expedicao(w.getName(), tx, ty, tz));
                     pl.sendMessage(
                        Component.text(
                           "\ud83d\uddfa Mapa decifrado! O Baú Ancestral está perto de ["
                              + tx
                              + ", ~"
                              + ty
                              + ", "
                              + tz
                              + "] (~"
                              + dist
                              + " blocos)! Siga o radar na tela!",
                           NamedTextColor.GOLD
                        )
                     );
                     pl.playSound(pl.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 1.0F, 1.0F);
                  }
               }
            }
         }
      }
   }

   private void tique() {
      long agora = System.currentTimeMillis();
      Iterator<Entry<UUID, CacaTesouro.Expedicao>> it = this.ativas.entrySet().iterator();

      while (it.hasNext()) {
         Entry<UUID, CacaTesouro.Expedicao> entry = it.next();
         CacaTesouro.Expedicao ex = entry.getValue();
         if (agora - ex.criadaEm > 2700000L) {
            it.remove();
         } else {
            Player pl = Bukkit.getPlayer(entry.getKey());
            if (pl != null && pl.getWorld().getName().equals(ex.mundo)) {
               double dist = Math.hypot(pl.getLocation().getX() - (ex.x + 0.5), pl.getLocation().getZ() - (ex.z + 0.5));
               if (dist <= 6.0 && !ex.bauGerado) {
                  ex.bauGerado = true;
                  this.gerarTesouroEGuardioes(pl, ex);
                  it.remove();
               } else {
                  String dir = direcao(pl.getLocation().getX(), pl.getLocation().getZ(), ex.x + 0.5, ex.z + 0.5);
                  BarraAcao.enviar(pl, Component.text("\ud83d\uddfa Tesouro Ancestral: " + (int)Math.round(dist) + " blocos (" + dir + ")", NamedTextColor.GOLD));
               }
            }
         }
      }
   }

   private static String direcao(double x1, double z1, double x2, double z2) {
      double dx = x2 - x1;
      double dz = z2 - z1;
      String ns = Math.abs(dz) > Math.abs(dx) * 0.4 ? (dz < 0.0 ? "Norte" : "Sul") : "";
      String lo = Math.abs(dx) > Math.abs(dz) * 0.4 ? (dx > 0.0 ? "Leste" : "Oeste") : "";
      if (!ns.isEmpty() && !lo.isEmpty()) {
         return ns + "-" + lo;
      } else {
         return !ns.isEmpty() ? ns : lo;
      }
   }

   private void gerarTesouroEGuardioes(Player pl, CacaTesouro.Expedicao ex) {
      World w = pl.getWorld();
      int y = w.getHighestBlockYAt(ex.x, ex.z) + 1;
      Block b = w.getBlockAt(ex.x, y, ex.z);
      b.setType(Material.CHEST, true);
      if (b.getState() instanceof Chest c) {
         Inventory inv = c.getBlockInventory();
         inv.addItem(new ItemStack(Material.DIAMOND, ThreadLocalRandom.current().nextInt(3, 8)));
         inv.addItem(new ItemStack(Material.GOLD_INGOT, ThreadLocalRandom.current().nextInt(6, 15)));
         inv.addItem(new ItemStack(Material.EXPERIENCE_BOTTLE, 8));
         if (ThreadLocalRandom.current().nextDouble() < 0.35) {
            inv.addItem(new ItemStack(Material.NETHERITE_SCRAP, 1));
         }

         if (ThreadLocalRandom.current().nextDouble() < 0.4) {
            inv.addItem(new ItemStack(Material.GOLDEN_APPLE, 2));
         }

         if (this.p.runas != null && ThreadLocalRandom.current().nextDouble() < 0.4) {
            inv.addItem(this.p.runas.criarPedraAleatoria());
         }
      }

      for (int i = 0; i < 3; i++) {
         Skeleton sk = w.spawn(b.getLocation().add(i - 1, 1.0, 1.0), Skeleton.class);
         sk.customName(Component.text("☠ Guardião do Tesouro", NamedTextColor.RED));
         sk.setCustomNameVisible(true);
      }

      Dados.Jogador j = this.p.armazem.jogador(pl.getUniqueId(), pl.getName());
      j.coroas += 160.0;
      this.p.armazem.salvar();
      w.spawnParticle(Particle.TOTEM_OF_UNDYING, b.getLocation().add(0.5, 1.2, 0.5), 35, 0.6, 0.6, 0.6, 0.1);
      pl.playSound(b.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0F, 1.1F);
      pl.sendMessage(
         Component.text("\ud83d\uddfa VOCÊ ACHOU O BAÚ ANCESTRAL! (+160 coroas imediatas + tesouro no baú! Cuidado com os 3 Guardiões!)", NamedTextColor.GOLD)
      );
   }

   @Override
   public boolean onCommand(CommandSender s, Command cmd, String label, String[] args) {
      if (args.length >= 2 && args[0].equalsIgnoreCase("dar") && s.hasPermission("reinos.admin")) {
         Player alvo = Bukkit.getPlayerExact(args[1]);
         if (alvo != null) {
            alvo.getInventory().addItem(new ItemStack[]{this.criarMapa()});
            s.sendMessage(Component.text("\ud83d\uddfa Mapa entregue para " + alvo.getName() + ".", NamedTextColor.GREEN));
         }

         return true;
      } else if (s instanceof Player pl) {
         if (args.length >= 1 && args[0].equalsIgnoreCase("comprar")) {
            long agora = System.currentTimeMillis();
            long falta = this.cdCompra.getOrDefault(pl.getUniqueId(), 0L) - agora;
            if (falta > 0L) {
               pl.sendMessage(Component.text("Aguarde " + (falta / 60000L + 1L) + " min para comprar outro Mapa do Tesouro.", NamedTextColor.YELLOW));
               return true;
            } else {
               Dados.Jogador j = this.p.armazem.jogador(pl.getUniqueId(), pl.getName());
               if (j.coroas < 120.0) {
                  pl.sendMessage(Component.text("Precisa de 120 coroas para comprar um Mapa Lacrado.", NamedTextColor.RED));
                  return true;
               } else {
                  j.coroas -= 120.0;
                  this.p.armazem.salvar();
                  this.cdCompra.put(pl.getUniqueId(), agora + 1800000L);
                  pl.getInventory().addItem(new ItemStack[]{this.criarMapa()});
                  pl.sendMessage(Component.text("\ud83d\uddfa Mapa do Tesouro Lacrado comprado! Clique direito com ele na mão!", NamedTextColor.GOLD));
                  return true;
               }
            }
         } else {
            CacaTesouro.Expedicao ex = this.ativas.get(pl.getUniqueId());
            if (ex != null) {
               pl.sendMessage(Component.text("\ud83d\uddfa Tesouro ativo em [" + ex.x + ", ~" + ex.y + ", " + ex.z + "]!", NamedTextColor.GOLD));
            } else {
               pl.sendMessage(
                  Component.text("\ud83d\uddfa Use /tesouro comprar (120 coroas) ou pesque/minere para achar um Mapa Lacrado!", NamedTextColor.AQUA)
               );
            }

            return true;
         }
      } else {
         s.sendMessage("Use dentro do jogo.");
         return true;
      }
   }

   @Override
   public List<String> onTabComplete(CommandSender s, Command cmd, String alias, String[] args) {
      if (args.length == 1) {
         return s.hasPermission("reinos.admin") ? List.of("comprar", "dar") : List.of("comprar");
      } else {
         return args.length == 2 && args[0].equalsIgnoreCase("dar") && s.hasPermission("reinos.admin")
            ? Bukkit.getOnlinePlayers().stream().map(Player::getName).toList()
            : List.of();
      }
   }

   private static final class Expedicao {
      final String mundo;
      final int x;
      final int y;
      final int z;
      boolean bauGerado;
      final long criadaEm = System.currentTimeMillis();

      Expedicao(String mundo, int x, int y, int z) {
         this.mundo = mundo;
         this.x = x;
         this.y = y;
         this.z = z;
      }
   }
}
