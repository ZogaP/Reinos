package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import java.io.File;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Display.Billboard;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

public final class LojaBau implements Listener, CommandExecutor, TabCompleter {
   private final ReinosPlugin p;
   private final File arquivo;
   public final Map<String, LojaBau.Loja> lojas = new LinkedHashMap<>();
   private float angulo = 0.0F;

   public LojaBau(ReinosPlugin p) {
      this.p = p;
      this.arquivo = new File(p.getDataFolder(), "lojasbau.yml");
   }

   public void iniciar() {
      this.carregar();
      Bukkit.getPluginManager().registerEvents(this, this.p);
      Bukkit.getScheduler().runTaskTimer(this.p, this::animar, 10L, 4L);
   }

   private static String key(String m, int x, int y, int z) {
      return m + "_" + x + "_" + y + "_" + z;
   }

   private void spawnarVitrine(LojaBau.Loja l) {
      World w = Bukkit.getWorld(l.mundo);
      if (w != null && w.isChunkLoaded(l.x >> 4, l.z >> 4)) {
         Location base = new Location(w, l.x + 0.5, l.y + 1.35, l.z + 0.5);
         ItemDisplay id = w.spawn(base, ItemDisplay.class, d -> {
            d.setItemStack(l.amostra.clone());
            d.setTransformation(new Transformation(new Vector3f(0.0F, 0.0F, 0.0F), new AxisAngle4f(), new Vector3f(0.55F, 0.55F, 0.55F), new AxisAngle4f()));
            d.addScoreboardTag("reinos_loja_" + l.chave);
         });
         TextDisplay td = w.spawn(
            base.clone().add(0.0, 0.55, 0.0),
            TextDisplay.class,
            d -> {
               d.text(
                  Component.text(
                        "\ud83c\udfea " + l.qtdLote + "× " + l.amostra.getType().name().replace('_', ' ').toLowerCase(Locale.ROOT) + "\n", NamedTextColor.GOLD
                     )
                     .append(Component.text("\ud83d\udcb0 " + Diplomacia.fmt(l.preco) + " coroas · " + l.nomeDono, NamedTextColor.GREEN))
               );
               d.setBillboard(Billboard.CENTER);
               d.setShadowed(true);
               d.addScoreboardTag("reinos_loja_" + l.chave);
            }
         );
         l.itemDisplayId = id.getUniqueId();
         l.textDisplayId = td.getUniqueId();
      }
   }

   private void removerVitrine(LojaBau.Loja l) {
      if (l.itemDisplayId != null && Bukkit.getEntity(l.itemDisplayId) != null) {
         Bukkit.getEntity(l.itemDisplayId).remove();
      }

      if (l.textDisplayId != null && Bukkit.getEntity(l.textDisplayId) != null) {
         Bukkit.getEntity(l.textDisplayId).remove();
      }

      World w = Bukkit.getWorld(l.mundo);
      if (w != null && w.isChunkLoaded(l.x >> 4, l.z >> 4)) {
         for (Entity en : w.getNearbyEntities(new Location(w, l.x + 0.5, l.y + 1.4, l.z + 0.5), 2.0, 3.0, 2.0)) {
            if (en.getScoreboardTags().contains("reinos_loja_" + l.chave)) {
               en.remove();
            }
         }
      }
   }

   private void animar() {
      this.angulo = (this.angulo + 0.12F) % (float) (Math.PI * 2);

      for (LojaBau.Loja l : this.lojas.values()) {
         World w = Bukkit.getWorld(l.mundo);
         if (w != null && w.isChunkLoaded(l.x >> 4, l.z >> 4)) {
            if ((l.itemDisplayId == null ? null : Bukkit.getEntity(l.itemDisplayId)) instanceof ItemDisplay id && id.isValid()) {
               id.setTransformation(
                  new Transformation(
                     new Vector3f(0.0F, (float)Math.sin(this.angulo * 2.0F) * 0.06F, 0.0F),
                     new AxisAngle4f(this.angulo, 0.0F, 1.0F, 0.0F),
                     new Vector3f(0.55F, 0.55F, 0.55F),
                     new AxisAngle4f()
                  )
               );
            } else {
               this.removerVitrine(l);
               this.spawnarVitrine(l);
            }
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void comprarNaVitrine(PlayerInteractEvent e) {
      if (e.getHand() == EquipmentSlot.HAND && e.getAction() == Action.RIGHT_CLICK_BLOCK) {
         Block b = e.getClickedBlock();
         if (b != null) {
            String k = key(b.getWorld().getName(), b.getX(), b.getY(), b.getZ());
            LojaBau.Loja l = this.lojas.get(k);
            if (l != null) {
               Player pl = e.getPlayer();
               if (!pl.getUniqueId().equals(l.dono)) {
                  e.setCancelled(true);
                  if (!(b.getState() instanceof Container c)) {
                     this.lojas.remove(k);
                     this.removerVitrine(l);
                     this.salvar();
                  } else {
                     Inventory var14 = c.getInventory();
                     int tem = 0;

                     for (ItemStack it : var14.getContents()) {
                        if (it != null && it.isSimilar(l.amostra)) {
                           tem += it.getAmount();
                        }
                     }

                     if (tem < l.qtdLote) {
                        pl.sendMessage(Component.text("\ud83c\udfea Esta loja de " + l.nomeDono + " está sem estoque no momento!", NamedTextColor.RED));
                     } else {
                        Dados.Jogador comprador = this.p.armazem.jogador(pl.getUniqueId(), pl.getName());
                        if (comprador.coroas + 1.0E-6 < l.preco) {
                           pl.sendMessage(Component.text("Faltam coroas! Preço: " + Diplomacia.fmt(l.preco) + " coroas.", NamedTextColor.RED));
                        } else {
                           int falta = l.qtdLote;

                           for (int i = 0; i < var14.getSize() && falta > 0; i++) {
                              ItemStack itx = var14.getItem(i);
                              if (itx != null && itx.isSimilar(l.amostra)) {
                                 int tirar = Math.min(falta, itx.getAmount());
                                 if (tirar >= itx.getAmount()) {
                                    var14.setItem(i, null);
                                 } else {
                                    itx.setAmount(itx.getAmount() - tirar);
                                 }

                                 falta -= tirar;
                              }
                           }

                           comprador.coroas = comprador.coroas - l.preco;
                           Dados.Jogador donoJ = this.p.armazem.jogador(l.dono, l.nomeDono);
                           donoJ.coroas = donoJ.coroas + l.preco;
                           this.p.armazem.salvar();
                           ItemStack entrega = l.amostra.clone();
                           entrega.setAmount(l.qtdLote);
                           pl.getInventory().addItem(new ItemStack[]{entrega}).values().forEach(s -> pl.getWorld().dropItem(pl.getLocation(), s));
                           pl.sendMessage(
                              Component.text(
                                 "\ud83c\udfea Comprou " + l.qtdLote + "× na barraca de " + l.nomeDono + " por " + Diplomacia.fmt(l.preco) + " coroas!",
                                 NamedTextColor.GREEN
                              )
                           );
                           pl.playSound(pl.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.9F, 1.2F);
                           Player donoOn = Bukkit.getPlayer(l.dono);
                           if (donoOn != null) {
                              donoOn.sendMessage(
                                 Component.text(
                                    "\ud83c\udfea " + pl.getName() + " comprou na sua Loja de Baú! +" + Diplomacia.fmt(l.preco) + " coroas.",
                                    NamedTextColor.GOLD
                                 )
                              );
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void quebrarLoja(BlockBreakEvent e) {
      Block b = e.getBlock();
      String k = key(b.getWorld().getName(), b.getX(), b.getY(), b.getZ());
      LojaBau.Loja l = this.lojas.get(k);
      if (l != null) {
         if (!e.getPlayer().getUniqueId().equals(l.dono) && !e.getPlayer().hasPermission("reinos.admin")) {
            e.setCancelled(true);
            e.getPlayer().sendMessage(Component.text("Você não pode quebrar a Loja de Baú de " + l.nomeDono + "!", NamedTextColor.RED));
         } else {
            this.lojas.remove(k);
            this.removerVitrine(l);
            this.salvar();
            e.getPlayer().sendMessage(Component.text("\ud83c\udfea Loja de Baú removida.", NamedTextColor.YELLOW));
         }
      }
   }

   private void carregar() {
      this.lojas.clear();
      if (this.arquivo.exists()) {
         YamlConfiguration y = YamlConfiguration.loadConfiguration(this.arquivo);
         ConfigurationSection sec = y.getConfigurationSection("lojas");
         if (sec != null) {
            for (String k : sec.getKeys(false)) {
               ConfigurationSection s = sec.getConfigurationSection(k);
               if (s != null) {
                  try {
                     UUID dono = UUID.fromString(s.getString("dono"));
                     ItemStack am = s.getItemStack("item");
                     if (am != null) {
                        this.lojas
                           .put(
                              k,
                              new LojaBau.Loja(
                                 k,
                                 dono,
                                 s.getString("nome", "?"),
                                 s.getString("mundo", "world"),
                                 s.getInt("x"),
                                 s.getInt("y"),
                                 s.getInt("z"),
                                 am,
                                 s.getInt("qtd", 1),
                                 s.getDouble("preco", 10.0)
                              )
                           );
                     }
                  } catch (Exception var8) {
                  }
               }
            }
         }
      }
   }

   private void salvar() {
      YamlConfiguration y = new YamlConfiguration();

      for (LojaBau.Loja l : this.lojas.values()) {
         String k = "lojas." + l.chave + ".";
         y.set(k + "dono", l.dono.toString());
         y.set(k + "nome", l.nomeDono);
         y.set(k + "mundo", l.mundo);
         y.set(k + "x", l.x);
         y.set(k + "y", l.y);
         y.set(k + "z", l.z);
         y.set(k + "item", l.amostra);
         y.set(k + "qtd", l.qtdLote);
         y.set(k + "preco", l.preco);
      }

      try {
         y.save(this.arquivo);
      } catch (IOException var5) {
      }
   }

   @Override
   public boolean onCommand(CommandSender s, Command cmd, String label, String[] args) {
      if (!(s instanceof Player pl)) {
         s.sendMessage("Use dentro do jogo.");
         return true;
      } else {
         Block alvo = pl.getTargetBlockExact(6);
         if (alvo != null && alvo.getState() instanceof Container) {
            String k = key(alvo.getWorld().getName(), alvo.getX(), alvo.getY(), alvo.getZ());
            if (args.length >= 1 && args[0].equalsIgnoreCase("remover")) {
               LojaBau.Loja ex = this.lojas.get(k);
               if (ex != null && (pl.getUniqueId().equals(ex.dono) || pl.hasPermission("reinos.admin"))) {
                  this.lojas.remove(k);
                  this.removerVitrine(ex);
                  this.salvar();
                  pl.sendMessage(Component.text("\ud83c\udfea Loja de Baú removida.", NamedTextColor.YELLOW));
                  return true;
               } else {
                  pl.sendMessage(Component.text("Nenhuma loja sua neste baú.", NamedTextColor.RED));
                  return true;
               }
            } else if (args.length == 0) {
               pl.sendMessage(
                  Component.text(
                     "Segure o item que deseja vender, mire num baú e use /lojabau <preco> [quantidade] (ou /lojabau remover).", NamedTextColor.GOLD
                  )
               );
               return true;
            } else {
               double preco;
               try {
                  preco = Double.parseDouble(args[0].replace(',', '.'));
               } catch (NumberFormatException var15) {
                  pl.sendMessage(Component.text("Preço inválido. Ex.: /lojabau 25 16", NamedTextColor.RED));
                  return true;
               }

               if (!(preco <= 0.0) && !(preco > 1000000.0)) {
                  int qtd = 1;
                  if (args.length >= 2) {
                     try {
                        qtd = Math.max(1, Math.min(64, Integer.parseInt(args[1])));
                     } catch (NumberFormatException var14) {
                     }
                  }

                  ItemStack mao = pl.getInventory().getItemInMainHand();
                  if (mao != null && !mao.getType().isAir()) {
                     if (this.lojas.containsKey(k)) {
                        LojaBau.Loja antiga = this.lojas.remove(k);
                        this.removerVitrine(antiga);
                     }

                     ItemStack amostra = mao.clone();
                     amostra.setAmount(1);
                     LojaBau.Loja nova = new LojaBau.Loja(
                        k, pl.getUniqueId(), pl.getName(), alvo.getWorld().getName(), alvo.getX(), alvo.getY(), alvo.getZ(), amostra, qtd, preco
                     );
                     this.lojas.put(k, nova);
                     this.spawnarVitrine(nova);
                     this.salvar();
                     pl.sendMessage(
                        Component.text(
                           "\ud83c\udfea Loja 3D criada! Vendendo " + qtd + "× por " + Diplomacia.fmt(preco) + " coroas. Coloque o estoque dentro do baú!",
                           NamedTextColor.GREEN
                        )
                     );
                     return true;
                  } else {
                     pl.sendMessage(Component.text("Segure na mão o item que será vendido neste baú!", NamedTextColor.RED));
                     return true;
                  }
               } else {
                  pl.sendMessage(Component.text("Use um preço positivo.", NamedTextColor.RED));
                  return true;
               }
            }
         } else {
            pl.sendMessage(Component.text("Mire em um Baú ou Barril (até 6 blocos) para configurar sua /lojabau <preco> [qtd]!", NamedTextColor.RED));
            return true;
         }
      }
   }

   @Override
   public List<String> onTabComplete(CommandSender s, Command cmd, String alias, String[] args) {
      return args.length == 1 ? List.of("10", "25", "50", "remover") : (args.length == 2 ? List.of("1", "8", "16", "64") : List.of());
   }

   public static final class Loja {
      public final String chave;
      public final UUID dono;
      public final String nomeDono;
      public final String mundo;
      public final int x;
      public final int y;
      public final int z;
      public final ItemStack amostra;
      public final int qtdLote;
      public final double preco;
      public UUID itemDisplayId;
      public UUID textDisplayId;

      public Loja(String chave, UUID dono, String nomeDono, String mundo, int x, int y, int z, ItemStack amostra, int qtdLote, double preco) {
         this.chave = chave;
         this.dono = dono;
         this.nomeDono = nomeDono;
         this.mundo = mundo;
         this.x = x;
         this.y = y;
         this.z = z;
         this.amostra = amostra;
         this.qtdLote = qtdLote;
         this.preco = preco;
      }
   }
}
