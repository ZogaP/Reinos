package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.regras.ModoMineracao;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.title.Title.Times;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;

public final class Utilidades implements Listener, CommandExecutor, TabCompleter {
   private final ReinosPlugin p;
   private final Map<UUID, Utilidades.PedidoTpa> pedidos = new HashMap<>();
   private final Map<UUID, BukkitTask> teleportando = new HashMap<>();
   private final Map<UUID, Long> combatePvp = new HashMap<>();
   private final Set<UUID> cortando = new HashSet<>();
   private final Set<UUID> minerandoVeio = new HashSet<>();
   private final NamespacedKey modoVeio;
   private final NamespacedKey modoEscavar;
   private final Map<UUID, Location> selPos1 = new HashMap<>();
   private final Map<UUID, Location> selPos2 = new HashMap<>();
   private final Map<UUID, Long> selTempo = new HashMap<>();
   private final Map<UUID, BukkitTask> escavando = new HashMap<>();

   public Utilidades(ReinosPlugin var1) {
      this.p = var1;
      this.modoVeio = new NamespacedKey(var1, "veinminer_ativo");
      this.modoEscavar = new NamespacedKey(var1, "escavar_ativo");
      Bukkit.getScheduler().runTaskTimer(var1, this::tiqueCombate, 20L, 20L);
      Bukkit.getScheduler().runTaskTimer(var1, this::lembrarEchestTodos, 1200L, 1200L);
   }

   public static boolean echestTemItens(Player var0) {
      if (var0 == null) {
         return false;
      } else {
         for (ItemStack var4 : var0.getEnderChest().getContents()) {
            if (var4 != null && !var4.getType().isAir()) {
               return true;
            }
         }

         return false;
      }
   }

   public static boolean ehOpEchest(Player var0) {
      return var0 != null && (var0.isOp() || var0.hasPermission("reinos.admin"));
   }

   private void avisarRetirarEchest(Player var1) {
      var1.showTitle(
         Title.title(
            Component.text("⚠ RETIRE SEUS ITENS DO /ECHEST", NamedTextColor.RED),
            Component.text("Use /echest para esvaziar! Depois ele será só para OP.", NamedTextColor.YELLOW),
            Times.times(Duration.ofMillis(400L), Duration.ofSeconds(5L), Duration.ofMillis(700L))
         )
      );
      var1.sendMessage(
         Component.text(
            "⚠ Você ainda tem itens guardados no /echest! Use /echest para retirar tudo — assim que esvaziar, o acesso será encerrado (exclusivo OP).",
            NamedTextColor.GOLD
         )
      );
      var1.playSound(var1.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.8F, 0.9F);
   }

   private void lembrarEchestTodos() {
      for (Player var2 : Bukkit.getOnlinePlayers()) {
         if (!ehOpEchest(var2) && echestTemItens(var2)) {
            this.avisarRetirarEchest(var2);
         }
      }
   }

   @EventHandler
   public void entrouVerificarEchest(PlayerJoinEvent var1) {
      Player var2 = var1.getPlayer();
      Bukkit.getScheduler().runTaskLater(this.p, () -> {
         if (var2.isOnline() && !ehOpEchest(var2) && echestTemItens(var2)) {
            this.avisarRetirarEchest(var2);
         }
      }, 40L);
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void abrirEnderChestFisico(PlayerInteractEvent var1) {
      if (var1.getAction() == Action.RIGHT_CLICK_BLOCK && var1.getClickedBlock() != null) {
         if (var1.getClickedBlock().getType() == Material.ENDER_CHEST) {
            Player var2 = var1.getPlayer();
            if (!ehOpEchest(var2)) {
               if (!echestTemItens(var2)) {
                  var1.setCancelled(true);
                  var2.sendMessage(Component.text("\ud83d\udd12 O Baú do Fim (/echest) agora é exclusivo para administradores (OP).", NamedTextColor.RED));
               } else {
                  var2.sendMessage(
                     Component.text("⚠ Modo de retirada: tire todos os seus itens do Baú do Fim! Depois o acesso será encerrado.", NamedTextColor.GOLD)
                  );
               }
            }
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void cliqueEnderChestSoRetirada(InventoryClickEvent var1) {
      if (var1.getWhoClicked() instanceof Player var2) {
         if (var1.getView().getTopInventory().getType() == InventoryType.ENDER_CHEST) {
            if (!ehOpEchest(var2)) {
               int var9 = var1.getView().getTopInventory().getSize();
               int var4 = var1.getRawSlot();
               boolean var5 = var4 >= 0 && var4 < var9;
               if (!var5 && var1.isShiftClick()) {
                  var1.setCancelled(true);
                  var2.sendActionBar(Component.text("\ud83d\udd12 Apenas retirada permitida! Retire seus itens do /echest.", NamedTextColor.RED));
               } else {
                  if (var5) {
                     ItemStack var6 = var1.getCursor();
                     boolean var7 = var6 != null && !var6.getType().isAir();
                     if (var7) {
                        var1.setCancelled(true);
                        var2.sendActionBar(Component.text("\ud83d\udd12 Apenas retirada permitida! Não dá para guardar itens no /echest.", NamedTextColor.RED));
                        return;
                     }

                     if (var1.getClick() == ClickType.NUMBER_KEY) {
                        ItemStack var8 = var2.getInventory().getItem(var1.getHotbarButton());
                        if (var8 != null && !var8.getType().isAir()) {
                           var1.setCancelled(true);
                           var2.sendActionBar(Component.text("\ud83d\udd12 Apenas retirada permitida!", NamedTextColor.RED));
                           return;
                        }
                     }

                     if (var1.getClick() == ClickType.SWAP_OFFHAND) {
                        ItemStack var10 = var2.getInventory().getItemInOffHand();
                        if (var10 != null && !var10.getType().isAir()) {
                           var1.setCancelled(true);
                           var2.sendActionBar(Component.text("\ud83d\udd12 Apenas retirada permitida!", NamedTextColor.RED));
                           return;
                        }
                     }

                     Bukkit.getScheduler().runTask(this.p, () -> {
                        if (var2.isOnline() && var2.getOpenInventory().getTopInventory().getType() == InventoryType.ENDER_CHEST && !echestTemItens(var2)) {
                           var2.closeInventory();
                        }
                     });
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
   public void arrastarEnderChestSoRetirada(InventoryDragEvent var1) {
      if (var1.getWhoClicked() instanceof Player var2) {
         if (var1.getView().getTopInventory().getType() == InventoryType.ENDER_CHEST) {
            if (!ehOpEchest(var2)) {
               int var6 = var1.getView().getTopInventory().getSize();

               for (int var5 : var1.getRawSlots()) {
                  if (var5 < var6) {
                     var1.setCancelled(true);
                     var2.sendActionBar(Component.text("\ud83d\udd12 Apenas retirada permitida no /echest!", NamedTextColor.RED));
                     return;
                  }
               }
            }
         }
      }
   }

   @EventHandler
   public void fechouEnderChest(InventoryCloseEvent var1) {
      if (var1.getPlayer() instanceof Player var2) {
         if (var1.getInventory().getType() == InventoryType.ENDER_CHEST) {
            if (!ehOpEchest(var2)) {
               if (!echestTemItens(var2)) {
                  var2.showTitle(
                     Title.title(
                        Component.text("✔ /echest esvaziado!", NamedTextColor.GREEN),
                        Component.text("Todos os itens foram retirados. Acesso encerrado.", NamedTextColor.GRAY),
                        Times.times(Duration.ofMillis(250L), Duration.ofSeconds(3L), Duration.ofMillis(500L))
                     )
                  );
                  var2.sendMessage(
                     Component.text("✔ Você retirou todos os seus itens do /echest! A partir de agora o /echest é exclusivo para OP.", NamedTextColor.GREEN)
                  );
               } else {
                  var2.sendMessage(Component.text("⚠ Ainda restam itens no seu /echest! Retire tudo com /echest.", NamedTextColor.YELLOW));
               }
            }
         }
      }
   }

   private long duracaoCombateMs() {
      return Math.max(5, this.p.getConfig().getInt("utilidades.combate-segundos", 15)) * 1000L;
   }

   public boolean emCombatePvp(Player var1) {
      return this.combatePvp.getOrDefault(var1.getUniqueId(), 0L) > System.currentTimeMillis();
   }

   private void marcarPvp(Player var1) {
      if (var1.getGameMode() != GameMode.CREATIVE && var1.getGameMode() != GameMode.SPECTATOR) {
         boolean var2 = this.emCombatePvp(var1);
         this.combatePvp.put(var1.getUniqueId(), System.currentTimeMillis() + this.duracaoCombateMs());
         this.cancelarTeleporte(var1, "Teleporte cancelado: você entrou em combate!");
         if (!var2) {
            var1.sendMessage(
               Component.text(
                  "⚔ Você entrou em combate PvP! Não desconecte por " + this.duracaoCombateMs() / 1000L + "s ou perderá seus itens.", NamedTextColor.RED
               )
            );
         }
      }
   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void danoPvp(EntityDamageByEntityEvent var1) {
      if (this.p.getConfig().getBoolean("utilidades.anti-combat-log", true)) {
         if (var1.getEntity() instanceof Player var2 && !(var1.getFinalDamage() <= 0.0)) {
            Player var8 = null;
            if (var1.getDamager() instanceof Player var4) {
               var8 = var4;
            } else if (var1.getDamager() instanceof Projectile var5 && var5.getShooter() instanceof Player var6) {
               var8 = var6;
            }

            if (var8 != null && !var8.equals(var2)) {
               if (this.p.duelos == null || !this.p.duelos.duelando(var8, var2)) {
                  this.marcarPvp(var2);
                  this.marcarPvp(var8);
               }
            }
         }
      }
   }

   @EventHandler
   public void mortePvp(PlayerDeathEvent var1) {
      this.combatePvp.remove(var1.getEntity().getUniqueId());
      this.cancelarTeleporte(var1.getEntity(), null);
   }

   @EventHandler
   public void sairEmCombate(PlayerQuitEvent var1) {
      Player var2 = var1.getPlayer();
      this.cancelarTeleporte(var2, null);
      this.cancelarEscavacao(var2, null);
      if (this.p.getConfig().getBoolean("utilidades.anti-combat-log", true)) {
         if (this.emCombatePvp(var2) && !var2.isDead()) {
            this.combatePvp.remove(var2.getUniqueId());
            var2.setHealth(0.0);
            Bukkit.broadcast(Component.text("☠ " + var2.getName() + " desconectou em combate e foi eliminado!", NamedTextColor.DARK_RED));
         }
      }
   }

   private void tiqueCombate() {
      long var1 = System.currentTimeMillis();
      Iterator var3 = this.combatePvp.entrySet().iterator();

      while (var3.hasNext()) {
         Entry var4 = (Entry)var3.next();
         Player var5 = Bukkit.getPlayer((UUID)var4.getKey());
         if (var5 != null && var5.isOnline()) {
            long var6 = (Long)var4.getValue() - var1;
            if (var6 <= 0L) {
               var3.remove();
               var5.sendActionBar(Component.text("✔ Você saiu de combate.", NamedTextColor.GREEN));
            } else {
               var5.sendActionBar(Component.text("⚔ Em combate: " + (var6 + 999L) / 1000L + "s — não desconecte!", NamedTextColor.RED));
            }
         } else {
            var3.remove();
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void quebrarArvore(BlockBreakEvent var1) {
      if (this.p.getConfig().getBoolean("utilidades.treecapitator", true)) {
         Player var2 = var1.getPlayer();
         if (!var2.isSneaking() && var2.getGameMode() != GameMode.CREATIVE && !this.cortando.contains(var2.getUniqueId())) {
            Block var3 = var1.getBlock();
            Material var4 = var3.getType();
            if (Tag.LOGS.isTagged(var4)) {
               ItemStack var5 = var2.getInventory().getItemInMainHand();
               if (var5 != null && var5.getType().name().endsWith("_AXE")) {
                  if (this.p.trabalho == null || !this.p.trabalho.colocadoPorJogador(var3)) {
                     int var6 = Math.max(8, Math.min(128, this.p.getConfig().getInt("utilidades.treecapitator-limite", 64)));
                     ArrayList<Block> var7 = new ArrayList<>();
                     HashSet<Block> var8 = new HashSet<>();
                     ArrayDeque<Block> var9 = new ArrayDeque<>();
                     var9.add(var3);
                     var8.add(var3);
                     boolean var10 = false;

                     while (!var9.isEmpty() && var7.size() < var6) {
                        Block var11 = (Block)var9.poll();
                        if (!var11.equals(var3)) {
                           var7.add(var11);
                        }

                        for (int var12 = -1; var12 <= 1; var12++) {
                           for (int var13 = 0; var13 <= 1; var13++) {
                              for (int var14 = -1; var14 <= 1; var14++) {
                                 if (var12 != 0 || var13 != 0 || var14 != 0) {
                                    Block var15 = var11.getRelative(var12, var13, var14);
                                    if (Math.abs(var15.getX() - var3.getX()) <= 5
                                       && Math.abs(var15.getZ() - var3.getZ()) <= 5
                                       && var15.getY() - var3.getY() <= 28) {
                                       if (Tag.LEAVES.isTagged(var15.getType())) {
                                          if (var15.getBlockData() instanceof Leaves var16 && !var16.isPersistent()) {
                                             var10 = true;
                                          }
                                       } else if (var4 == Material.WARPED_STEM && var15.getType() == Material.WARPED_WART_BLOCK) {
                                          var10 = true;
                                       } else if (var15.getType() == var4
                                          && var8.add(var15)
                                          && (this.p.trabalho == null || !this.p.trabalho.colocadoPorJogador(var15))
                                          && !this.p.bloqueadoNoSpawn(var2, var15.getLocation())) {
                                          Dados.Reino var28 = this.p.reinos.reinoEm(var15.getWorld().getName(), var15.getX(), var15.getZ());
                                          if (var28 == null
                                             || this.p.reinos.temAcesso(var2.getUniqueId(), var28)
                                             || var2.hasPermission("reinos.admin.territorio")) {
                                             var9.add(var15);
                                          }
                                       }
                                    }
                                 }
                              }
                           }
                        }
                     }

                     if (var10 && !var7.isEmpty()) {
                        this.cortando.add(var2.getUniqueId());

                        try {
                           int var21 = 0;

                           for (Block var24 : var7) {
                              if (var24.getType() == var4) {
                                 var24.breakNaturally(var5);
                                 var21++;
                              }
                           }

                           if (var21 > 0) {
                              ItemMeta var23 = var5.getItemMeta();
                              if (var23 != null && !var23.isUnbreakable() && var23 instanceof Damageable var25) {
                                 short var26 = var5.getType().getMaxDurability();
                                 int var27 = var25.getDamage() + var21;
                                 if (var27 >= var26) {
                                    var2.getInventory().setItemInMainHand(null);
                                    var2.playSound(var2.getLocation(), Sound.ENTITY_ITEM_BREAK, 1.0F, 1.0F);
                                 } else {
                                    var25.setDamage(var27);
                                    var5.setItemMeta(var23);
                                 }
                              }
                           }
                        } finally {
                           this.cortando.remove(var2.getUniqueId());
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private boolean preferenciaMineracao(Player var1, boolean var2) {
      NamespacedKey var3 = var2 ? this.modoVeio : this.modoEscavar;
      return ModoMineracao.preferencia(var1.getPersistentDataContainer().get(var3, PersistentDataType.BYTE), var2);
   }

   private boolean modoMineracaoAtivo(Player var1, boolean var2) {
      return ModoMineracao.efetivo(
         this.p.getConfig().getBoolean(var2 ? "utilidades.veinminer" : "utilidades.escavar", true), this.preferenciaMineracao(var1, var2)
      );
   }

   private void alterarModoMineracao(Player var1, boolean var2, ModoMineracao.Acao var3) {
      String var4 = var2 ? "Vein Mining" : "Escavação em área (pá/picareta)";
      if (var3 != ModoMineracao.Acao.STATUS) {
         boolean var5 = ModoMineracao.proximo(var3, this.preferenciaMineracao(var1, var2));
         var1.getPersistentDataContainer().set(var2 ? this.modoVeio : this.modoEscavar, PersistentDataType.BYTE, (byte)(var5 ? 1 : 0));
         if (!var2 && !var5) {
            this.cancelarEscavacao(var1, "Escavação interrompida.");
            this.selPos1.remove(var1.getUniqueId());
            this.selPos2.remove(var1.getUniqueId());
            this.selTempo.remove(var1.getUniqueId());
            if (var1.getOpenInventory().getTopInventory().getHolder() instanceof Utilidades.MenuEscavar) {
               var1.closeInventory();
            }
         }
      }

      boolean var7 = this.p.getConfig().getBoolean(var2 ? "utilidades.veinminer" : "utilidades.escavar", true);
      boolean var6 = this.modoMineracaoAtivo(var1, var2);
      var1.sendMessage(
         Component.text(
            var4 + ": " + (var6 ? "ATIVADO" : "DESATIVADO") + (var7 ? "" : " (bloqueado pela configuração do servidor)"),
            var6 ? NamedTextColor.GREEN : NamedTextColor.YELLOW
         )
      );
   }

   private static boolean ehMinerio(Material var0) {
      String var1 = var0.name();
      return var1.endsWith("_ORE") || var1.equals("ANCIENT_DEBRIS");
   }

   private static boolean mesmoMinerio(Material var0, Material var1) {
      return var0 == var1 ? true : var0.name().replace("DEEPSLATE_", "").equals(var1.name().replace("DEEPSLATE_", ""));
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void minerarVeio(BlockBreakEvent var1) {
      Player var2 = var1.getPlayer();
      if (this.modoMineracaoAtivo(var2, true)) {
         if (!var2.isSneaking() && var2.getGameMode() != GameMode.CREATIVE && !this.minerandoVeio.contains(var2.getUniqueId())) {
            Block var3 = var1.getBlock();
            Material var4 = var3.getType();
            if (ehMinerio(var4)) {
               ItemStack var5 = var2.getInventory().getItemInMainHand();
               if (var5 != null && var5.getType().name().endsWith("_PICKAXE")) {
                  if (this.p.trabalho == null || !this.p.trabalho.colocadoPorJogador(var3)) {
                     if (!var3.getDrops(var5).isEmpty()) {
                        int var6 = Math.max(4, Math.min(64, this.p.getConfig().getInt("utilidades.veinminer-limite", 32)));
                        ArrayList<Block> var7 = new ArrayList<>();
                        HashSet<Block> var8 = new HashSet<>();
                        ArrayDeque<Block> var9 = new ArrayDeque<>();
                        var9.add(var3);
                        var8.add(var3);

                        while (!var9.isEmpty() && var7.size() < var6) {
                           Block var10 = (Block)var9.poll();
                           if (!var10.equals(var3)) {
                              var7.add(var10);
                           }

                           for (int var11 = -1; var11 <= 1; var11++) {
                              for (int var12 = -1; var12 <= 1; var12++) {
                                 for (int var13 = -1; var13 <= 1; var13++) {
                                    if (var11 != 0 || var12 != 0 || var13 != 0) {
                                       Block var14 = var10.getRelative(var11, var12, var13);
                                       if (ehMinerio(var14.getType())
                                          && mesmoMinerio(var4, var14.getType())
                                          && var8.add(var14)
                                          && (this.p.trabalho == null || !this.p.trabalho.colocadoPorJogador(var14))
                                          && !this.p.bloqueadoNoSpawn(var2, var14.getLocation())) {
                                          Dados.Reino var15 = this.p.reinos.reinoEm(var14.getWorld().getName(), var14.getX(), var14.getZ());
                                          if (var15 == null
                                             || this.p.reinos.temAcesso(var2.getUniqueId(), var15)
                                             || var2.hasPermission("reinos.admin.territorio")) {
                                             var9.add(var14);
                                          }
                                       }
                                    }
                                 }
                              }
                           }
                        }

                        if (!var7.isEmpty()) {
                           this.minerandoVeio.add(var2.getUniqueId());

                           try {
                              int var21 = var1.getExpToDrop();
                              int var22 = 0;
                              ItemMeta var23 = var5.getItemMeta();
                              boolean var24 = var23 != null && var23.isUnbreakable();
                              short var25 = var5.getType().getMaxDurability();
                              int var26 = var23 instanceof Damageable var16 ? var16.getDamage() : 0;

                              for (Block var17 : var7) {
                                 if (ehMinerio(var17.getType())) {
                                    if (!var24 && var25 > 0 && var26 + var22 + 1 >= var25) {
                                       break;
                                    }

                                    // Os blocos vizinhos são consumidos, mas seus drops saem
                                    // do minério que o jogador quebrou, como um ímã.
                                    java.util.Collection<ItemStack> drops = var17.getDrops(var5);
                                    var17.setType(Material.AIR, false);
                                    for (ItemStack drop : drops) {
                                       var3.getWorld().dropItemNaturally(var3.getLocation().add(0.5, 0.5, 0.5), drop);
                                    }
                                    var22++;
                                 }
                              }

                              if (var22 > 0) {
                                 if (var21 > 0) {
                                    int var28 = var21 * var22;
                                    var3.getWorld().spawn(var3.getLocation().add(0.5, 0.5, 0.5), ExperienceOrb.class, var1x -> var1x.setExperience(var28));
                                 }

                                 if (!var24 && var23 instanceof Damageable var29) {
                                    int var30 = var26 + var22;
                                    if (var30 >= var25) {
                                       var2.getInventory().setItemInMainHand(null);
                                       var2.playSound(var2.getLocation(), Sound.ENTITY_ITEM_BREAK, 1.0F, 1.0F);
                                    } else {
                                       var29.setDamage(var30);
                                       var5.setItemMeta(var23);
                                    }
                                 }
                              }
                           } finally {
                              this.minerandoVeio.remove(var2.getUniqueId());
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void cancelarTeleporte(Player var1, String var2) {
      BukkitTask var3 = this.teleportando.remove(var1.getUniqueId());
      if (var3 != null) {
         var3.cancel();
         if (var2 != null) {
            var1.sendMessage(Component.text(var2, NamedTextColor.RED));
         }
      }
   }

   private void cancelarEscavacao(Player var1, String var2) {
      BukkitTask var3 = this.escavando.remove(var1.getUniqueId());
      if (var3 != null) {
         var3.cancel();
         if (var2 != null) {
            var1.sendMessage(Component.text(var2, NamedTextColor.YELLOW));
         }
      }
   }

   private static boolean ferramentaCompativel(Material var0, Material var1) {
      if (!var1.isAir()
         && var1 != Material.WATER
         && var1 != Material.LAVA
         && var1 != Material.BEDROCK
         && var1 != Material.END_PORTAL_FRAME
         && var1 != Material.BARRIER
         && var1 != Material.COMMAND_BLOCK) {
         String var2 = var0.name();
         if (var2.endsWith("_SHOVEL")) {
            return Tag.MINEABLE_SHOVEL.isTagged(var1);
         } else if (var2.endsWith("_PICKAXE")) {
            return Tag.MINEABLE_PICKAXE.isTagged(var1);
         } else if (var2.endsWith("_AXE")) {
            return Tag.MINEABLE_AXE.isTagged(var1);
         } else {
            return var2.endsWith("_HOE") ? Tag.MINEABLE_HOE.isTagged(var1) : false;
         }
      } else {
         return false;
      }
   }

   private void comandoEscavar(Player var1, String[] var2) {
      if (var2.length == 1) {
         ModoMineracao.Acao var3 = ModoMineracao.acao(var2[0]);
         if (var3 != ModoMineracao.Acao.INVALIDA) {
            this.alterarModoMineracao(var1, false, var3);
            return;
         }
      }

      if (var2.length == 1 && var2[0].equalsIgnoreCase("cancelar")) {
         this.cancelarEscavacao(var1, "Escavação interrompida.");
         this.selPos1.remove(var1.getUniqueId());
         this.selPos2.remove(var1.getUniqueId());
         this.selTempo.remove(var1.getUniqueId());
         var1.sendMessage(Component.text("Seleção limpa.", NamedTextColor.GRAY));
      } else if (!this.modoMineracaoAtivo(var1, false)) {
         var1.sendMessage(Component.text("Modo escavação desligado. Use /escavar ativar ou /escavar status.", NamedTextColor.YELLOW));
      } else if (!this.emCombatePvp(var1) && (this.p.aventura == null || !this.p.aventura.emCombate(var1))) {
         if (var2.length == 0) {
            var1.sendMessage(Component.text("— Escavação e Terraplanagem (Survival) —", NamedTextColor.GOLD));
            var1.sendMessage(Component.text("/escavar ativar | desativar | status — controla seu modo pessoal", NamedTextColor.YELLOW));
            var1.sendMessage(Component.text("/escavar pos1 | /escavar pos2 — marca os 2 cantos onde você está", NamedTextColor.YELLOW));
            var1.sendMessage(Component.text("/escavar raio <1..10> — seleciona uma área ao seu redor (altura até +6)", NamedTextColor.YELLOW));
            var1.sendMessage(Component.text("/escavar minerar — escava a área usando a ferramenta na mão (gasta durabilidade)", NamedTextColor.GREEN));
            var1.sendMessage(Component.text("/escavar planar — remove tudo acima dos seus pés na área selecionada", NamedTextColor.GREEN));
            var1.sendMessage(Component.text("/escavar cancelar — limpa seleção ou para a escavação", NamedTextColor.GRAY));
         } else {
            String var11 = var2[0].toLowerCase(Locale.ROOT);
            switch (var11) {
               case "pos1":
                  Location var14 = var1.getLocation().getBlock().getLocation();
                  this.selPos1.put(var1.getUniqueId(), var14);
                  var1.sendMessage(
                     Component.text(
                        "✔ Canto 1 marcado em " + var14.getBlockX() + ", " + var14.getBlockY() + ", " + var14.getBlockZ() + ".", NamedTextColor.GREEN
                     )
                  );
                  this.mostrarResumoSelecao(var1);
                  break;
               case "pos2":
                  Location var13 = var1.getLocation().getBlock().getLocation();
                  this.selPos2.put(var1.getUniqueId(), var13);
                  var1.sendMessage(
                     Component.text(
                        "✔ Canto 2 marcado em " + var13.getBlockX() + ", " + var13.getBlockY() + ", " + var13.getBlockZ() + ".", NamedTextColor.GREEN
                     )
                  );
                  this.mostrarResumoSelecao(var1);
                  break;
               case "raio":
                  int var6 = 4;
                  if (var2.length >= 2) {
                     try {
                        var6 = Integer.parseInt(var2[1]);
                     } catch (NumberFormatException var10) {
                     }
                  }

                  var6 = Math.max(1, Math.min(10, var6));
                  Location var7 = var1.getLocation().getBlock().getLocation();
                  Location var8 = var7.clone().add(-var6, 0.0, -var6);
                  Location var9 = var7.clone().add(var6, 6.0, var6);
                  this.selPos1.put(var1.getUniqueId(), var8);
                  this.selPos2.put(var1.getUniqueId(), var9);
                  var1.sendMessage(
                     Component.text(
                        "✔ Área de raio "
                           + var6
                           + " marcada ao seu redor (do seu Y até +6 de altura). Use /escavar planar ou /escavar minerar com pá/picareta na mão!",
                        NamedTextColor.GREEN
                     )
                  );
                  break;
               case "cancelar":
                  this.cancelarEscavacao(var1, "Escavação interrompida.");
                  this.selPos1.remove(var1.getUniqueId());
                  this.selPos2.remove(var1.getUniqueId());
                  var1.sendMessage(Component.text("Seleção limpa.", NamedTextColor.GRAY));
                  break;
               case "minerar":
               case "limpar":
               case "planar":
                  this.iniciarEscavacao(var1, var11.equals("planar"));
                  break;
               default:
                  var1.sendMessage(Component.text("Use /escavar pos1 | pos2 | raio <1..10> | minerar | planar | cancelar", NamedTextColor.YELLOW));
            }
         }
      } else {
         var1.sendMessage(Component.text("Você não pode escavar em área durante combate!", NamedTextColor.RED));
      }
   }

   private static boolean blocoInterativo(Block var0) {
      if (var0.getState() instanceof Container) {
         return true;
      } else {
         Material var1 = var0.getType();
         String var2 = var1.name();
         return var2.endsWith("_DOOR")
            || var2.endsWith("_TRAPDOOR")
            || var2.endsWith("_FENCE_GATE")
            || var2.endsWith("_BUTTON")
            || var2.endsWith("_BED")
            || var2.endsWith("_SIGN")
            || var2.endsWith("_ANVIL")
            || var1 == Material.LEVER
            || var1 == Material.CRAFTING_TABLE
            || var1 == Material.ENCHANTING_TABLE
            || var1 == Material.ENDER_CHEST
            || var1 == Material.SMITHING_TABLE
            || var1 == Material.GRINDSTONE
            || var1 == Material.STONECUTTER
            || var1 == Material.LOOM
            || var1 == Material.CARTOGRAPHY_TABLE
            || var1 == Material.LECTERN
            || var1 == Material.BELL
            || var1 == Material.NOTE_BLOCK
            || var1 == Material.JUKEBOX;
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH
   )
   public void marcarComGraveto(PlayerInteractEvent var1) {
      if (var1.getHand() == EquipmentSlot.HAND) {
         Player var2 = var1.getPlayer();
         if (this.modoMineracaoAtivo(var2, false)) {
            if (!var2.isSneaking() && (this.p.salao == null || !this.p.salao.dentro(var2))) {
               ItemStack var3 = var2.getInventory().getItemInMainHand();
               if (var3 != null && !var3.getType().isAir()) {
                  String var4 = var3.getType().name();
                  boolean var5 = var4.endsWith("_SHOVEL") || var4.endsWith("_PICKAXE");
                  boolean var6 = var3.getType() == Material.STICK && (this.p.armas == null || !this.p.armas.ehArma(var3));
                  if (var5 || var6) {
                     Action var7 = var1.getAction();
                     if (var5) {
                        if (var7 == Action.RIGHT_CLICK_BLOCK && var1.getClickedBlock() != null) {
                           if (blocoInterativo(var1.getClickedBlock())) {
                              return;
                           }

                           var1.setCancelled(true);
                           Location var15 = var1.getClickedBlock().getLocation();
                           long var9 = System.currentTimeMillis();
                           Location var11 = this.selPos1.get(var2.getUniqueId());
                           long var12 = this.selTempo.getOrDefault(var2.getUniqueId(), 0L);
                           if (var11 != null
                              && var11.getWorld().equals(var15.getWorld())
                              && var9 - var12 <= 60000L
                              && !this.selPos2.containsKey(var2.getUniqueId())) {
                              this.selPos2.put(var2.getUniqueId(), var15);
                              this.selTempo.put(var2.getUniqueId(), var9);
                              var15.getWorld().spawnParticle(Particle.END_ROD, var15.clone().add(0.5, 1.1, 0.5), 10, 0.3, 0.3, 0.3, 0.0);
                              var2.playSound(var15, Sound.UI_BUTTON_CLICK, 0.7F, 1.5F);
                              this.abrirMenuEscavar(var2);
                           } else {
                              this.selPos1.put(var2.getUniqueId(), var15);
                              this.selPos2.remove(var2.getUniqueId());
                              this.selTempo.put(var2.getUniqueId(), var9);
                              var15.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, var15.clone().add(0.5, 1.1, 0.5), 10, 0.3, 0.3, 0.3, 0.0);
                              var2.playSound(var15, Sound.UI_BUTTON_CLICK, 0.7F, 1.3F);
                              var2.sendActionBar(Component.text("✔ Canto 1 marcado! Dê Clique Direito no Canto 2 para escavar/planar", NamedTextColor.GREEN));
                           }
                        }
                     } else {
                        if (var7 == Action.LEFT_CLICK_BLOCK && var1.getClickedBlock() != null) {
                           var1.setCancelled(true);
                           Location var14 = var1.getClickedBlock().getLocation();
                           this.selPos1.put(var2.getUniqueId(), var14);
                           this.selTempo.put(var2.getUniqueId(), System.currentTimeMillis());
                           var14.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, var14.clone().add(0.5, 1.1, 0.5), 10, 0.3, 0.3, 0.3, 0.0);
                           var2.playSound(var14, Sound.UI_BUTTON_CLICK, 0.7F, 1.3F);
                           var2.sendActionBar(
                              Component.text(
                                 "✔ Canto 1 marcado ("
                                    + var14.getBlockX()
                                    + ", "
                                    + var14.getBlockY()
                                    + ", "
                                    + var14.getBlockZ()
                                    + ") — Clique Direito no Canto 2",
                                 NamedTextColor.GREEN
                              )
                           );
                           this.mostrarResumoSelecao(var2);
                        } else if (var7 == Action.RIGHT_CLICK_BLOCK && var1.getClickedBlock() != null) {
                           var1.setCancelled(true);
                           Location var8 = var1.getClickedBlock().getLocation();
                           this.selPos2.put(var2.getUniqueId(), var8);
                           this.selTempo.put(var2.getUniqueId(), System.currentTimeMillis());
                           var8.getWorld().spawnParticle(Particle.END_ROD, var8.clone().add(0.5, 1.1, 0.5), 10, 0.3, 0.3, 0.3, 0.0);
                           var2.playSound(var8, Sound.UI_BUTTON_CLICK, 0.7F, 1.5F);
                           var2.sendActionBar(Component.text("✔ Canto 2 marcado! Clique Direito no AR com o graveto para abrir o menu", NamedTextColor.AQUA));
                           this.mostrarResumoSelecao(var2);
                        } else if (var7 == Action.RIGHT_CLICK_AIR
                           && this.selPos1.containsKey(var2.getUniqueId())
                           && this.selPos2.containsKey(var2.getUniqueId())) {
                           var1.setCancelled(true);
                           this.abrirMenuEscavar(var2);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private int acharSlotFerramenta(Player var1, boolean var2) {
      ItemStack var3 = var1.getInventory().getItemInMainHand();
      if (var3 != null && ehFerramentaEscavar(var3.getType())) {
         return var1.getInventory().getHeldItemSlot();
      } else {
         int var4 = -1;

         for (int var5 = 0; var5 < 9; var5++) {
            ItemStack var6 = var1.getInventory().getItem(var5);
            if (var6 != null && ehFerramentaEscavar(var6.getType())) {
               if (var2 && var6.getType().name().endsWith("_SHOVEL")) {
                  return var5;
               }

               if (var4 < 0) {
                  var4 = var5;
               }
            }
         }

         return var4;
      }
   }

   private static boolean ehFerramentaEscavar(Material var0) {
      String var1 = var0.name();
      return var1.endsWith("_SHOVEL") || var1.endsWith("_PICKAXE") || var1.endsWith("_AXE") || var1.endsWith("_HOE");
   }

   private void abrirMenuEscavar(Player var1) {
      Utilidades.MenuEscavar var2 = new Utilidades.MenuEscavar();
      var2.inv = Bukkit.createInventory(var2, 27, Component.text("Escavar / Planar Área"));
      ItemStack var3 = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
      ItemMeta var4 = var3.getItemMeta();
      var4.displayName(Component.text(" "));
      var3.setItemMeta(var4);

      for (int var5 = 0; var5 < 27; var5++) {
         var2.inv.setItem(var5, var3);
      }

      int var17 = this.acharSlotFerramenta(var1, true);
      int var6 = -1;

      for (int var7 = 0; var7 < 9; var7++) {
         ItemStack var8 = var1.getInventory().getItem(var7);
         if (var8 != null && var8.getType().name().endsWith("_PICKAXE")) {
            var6 = var7;
            break;
         }
      }

      String var18 = var17 >= 0 ? var1.getInventory().getItem(var17).getType().name().toLowerCase(Locale.ROOT) : "nenhuma na hotbar";
      String var19 = var6 >= 0 ? var1.getInventory().getItem(var6).getType().name().toLowerCase(Locale.ROOT) : "nenhuma picareta na hotbar";
      ItemStack var9 = new ItemStack(Material.IRON_SHOVEL);
      ItemMeta var10 = var9.getItemMeta();
      var10.displayName(Component.text("✔ Escavar tudo (usa ferramenta da hotbar)", NamedTextColor.GREEN));
      var10.lore(
         List.of(
            Component.text("Ferramenta encontrada: " + var18, NamedTextColor.GRAY),
            Component.text("Gasta durabilidade real por bloco quebrado!", NamedTextColor.YELLOW)
         )
      );
      var9.setItemMeta(var10);
      var2.inv.setItem(10, var9);
      ItemStack var11 = new ItemStack(Material.GRASS_BLOCK);
      ItemMeta var12 = var11.getItemMeta();
      var12.displayName(Component.text("✔ Planar terreno (acima dos seus pés)", NamedTextColor.GOLD));
      var12.lore(
         List.of(
            Component.text("Remove só o que está acima do seu Y", NamedTextColor.GRAY),
            Component.text("Usa sua pá/ferramenta (" + var18 + ") e gasta durabilidade!", NamedTextColor.YELLOW)
         )
      );
      var11.setItemMeta(var12);
      var2.inv.setItem(12, var11);
      ItemStack var13 = new ItemStack(Material.IRON_PICKAXE);
      ItemMeta var14 = var13.getItemMeta();
      var14.displayName(Component.text("⛏ Minerar pedras/minérios na área", NamedTextColor.AQUA));
      var14.lore(
         List.of(
            Component.text("Picareta encontrada: " + var19, NamedTextColor.GRAY),
            Component.text("Quebra pedra/ardósia/minérios gastando a picareta!", NamedTextColor.YELLOW)
         )
      );
      var13.setItemMeta(var14);
      var2.inv.setItem(14, var13);
      ItemStack var15 = new ItemStack(Material.RED_CONCRETE);
      ItemMeta var16 = var15.getItemMeta();
      var16.displayName(Component.text("✖ Limpar seleção / Parar", NamedTextColor.RED));
      var16.lore(List.of(Component.text("Cancela a área marcada", NamedTextColor.GRAY)));
      var15.setItemMeta(var16);
      var2.inv.setItem(16, var15);
      var1.openInventory(var2.inv);
   }

   @EventHandler
   public void cliqueMenuEscavar(InventoryClickEvent var1) {
      if (var1.getInventory().getHolder() instanceof Utilidades.MenuEscavar) {
         var1.setCancelled(true);
         if (var1.getWhoClicked() instanceof Player var2 && var1.getClickedInventory() == var1.getInventory()) {
            int var7 = var1.getRawSlot();
            if (var7 == 16) {
               this.cancelarEscavacao(var2, "Escavação interrompida.");
               this.selPos1.remove(var2.getUniqueId());
               this.selPos2.remove(var2.getUniqueId());
               var2.sendMessage(Component.text("Seleção limpa.", NamedTextColor.GRAY));
               var2.closeInventory();
            } else {
               if (var7 == 10 || var7 == 12 || var7 == 14) {
                  var2.closeInventory();
                  int var4 = -1;
                  if (var7 == 14) {
                     for (int var5 = 0; var5 < 9; var5++) {
                        ItemStack var6 = var2.getInventory().getItem(var5);
                        if (var6 != null && var6.getType().name().endsWith("_PICKAXE")) {
                           var4 = var5;
                           break;
                        }
                     }
                  } else {
                     var4 = this.acharSlotFerramenta(var2, true);
                  }

                  if (var4 < 0) {
                     var2.sendMessage(Component.text("Coloque uma pá, picareta ou machado na sua barra rápida (hotbar)!", NamedTextColor.RED));
                     return;
                  }

                  var2.getInventory().setHeldItemSlot(var4);
                  this.iniciarEscavacao(var2, var7 == 12);
               }
            }
         }
      }
   }

   private void mostrarResumoSelecao(Player var1) {
      Location var2 = this.selPos1.get(var1.getUniqueId());
      Location var3 = this.selPos2.get(var1.getUniqueId());
      if (var2 != null && var3 != null && var2.getWorld().equals(var3.getWorld())) {
         int var4 = Math.abs(var2.getBlockX() - var3.getBlockX()) + 1;
         int var5 = Math.abs(var2.getBlockY() - var3.getBlockY()) + 1;
         int var6 = Math.abs(var2.getBlockZ() - var3.getBlockZ()) + 1;
         var1.sendMessage(
            Component.text(
               "Área selecionada: "
                  + var4
                  + "×"
                  + var5
                  + "×"
                  + var6
                  + " ("
                  + var4 * var5 * var6
                  + " blocos). Dê Clique Direito no AR com o graveto para abrir o menu!",
               NamedTextColor.AQUA
            )
         );
      }
   }

   private void iniciarEscavacao(Player var1, boolean var2) {
      if (!this.modoMineracaoAtivo(var1, false)) {
         var1.sendMessage(Component.text("Modo escavação desligado. Use /escavar ativar.", NamedTextColor.YELLOW));
      } else if (this.escavando.containsKey(var1.getUniqueId())) {
         var1.sendMessage(Component.text("Você já tem uma escavação em andamento (/escavar cancelar para parar).", NamedTextColor.RED));
      } else {
         Location var3 = this.selPos1.get(var1.getUniqueId());
         Location var4 = this.selPos2.get(var1.getUniqueId());
         if (var3 != null && var4 != null && var3.getWorld().equals(var4.getWorld())) {
            ItemStack var5 = var1.getInventory().getItemInMainHand();
            String var6 = var5 == null ? "" : var5.getType().name();
            if (!var6.endsWith("_SHOVEL") && !var6.endsWith("_PICKAXE") && !var6.endsWith("_AXE") && !var6.endsWith("_HOE")) {
               var1.sendMessage(Component.text("Segure uma pá, picareta, machado ou enxada na mão principal!", NamedTextColor.RED));
            } else {
               World var7 = var3.getWorld();
               int var8 = Math.min(var3.getBlockX(), var4.getBlockX());
               int var9 = Math.max(var3.getBlockX(), var4.getBlockX());
               int var10 = var2 ? var1.getLocation().getBlockY() : Math.min(var3.getBlockY(), var4.getBlockY());
               int var11 = Math.max(var3.getBlockY(), var4.getBlockY());
               int var12 = Math.min(var3.getBlockZ(), var4.getBlockZ());
               int var13 = Math.max(var3.getBlockZ(), var4.getBlockZ());
               int var14 = Math.max(64, Math.min(4000, this.p.getConfig().getInt("utilidades.escavar-limite", 1500)));
               ArrayDeque var15 = new ArrayDeque();

               for (int var16 = var11; var16 >= var10 && var15.size() < var14; var16--) {
                  for (int var17 = var8; var17 <= var9 && var15.size() < var14; var17++) {
                     for (int var18 = var12; var18 <= var13 && var15.size() < var14; var18++) {
                        Block var19 = var7.getBlockAt(var17, var16, var18);
                        if (ferramentaCompativel(var5.getType(), var19.getType())
                           && !(var19.getState() instanceof Container)
                           && !this.p.bloqueadoNoSpawn(var1, var19.getLocation())) {
                           Dados.Reino var20 = this.p.reinos.reinoEm(var7.getName(), var17, var18);
                           if (var20 == null || this.p.reinos.temAcesso(var1.getUniqueId(), var20) || var1.hasPermission("reinos.admin.territorio")) {
                              var15.add(var19);
                           }
                        }
                     }
                  }
               }

               if (var15.isEmpty()) {
                  var1.sendMessage(
                     Component.text(
                        "Nenhum bloco compatível com " + var5.getType().name().toLowerCase(Locale.ROOT) + " encontrado nessa área.", NamedTextColor.YELLOW
                     )
                  );
               } else {
                  Material var21 = var5.getType();
                  int var22 = var15.size();
                  int[] var23 = new int[]{0};
                  Random var24 = new Random();
                  var1.sendMessage(
                     Component.text(
                        "⛏ Iniciando " + (var2 ? "terraplanagem" : "escavação") + " de até " + var22 + " blocos (gastando sua ferramenta)...",
                        NamedTextColor.GREEN
                     )
                  );
                  BukkitTask var25 = Bukkit.getScheduler()
                     .runTaskTimer(
                        this.p,
                        () -> {
                           if (var1.isOnline() && !var1.isDead() && this.modoMineracaoAtivo(var1, false)) {
                              if (!this.emCombatePvp(var1) && (this.p.aventura == null || !this.p.aventura.emCombate(var1))) {
                                 ItemStack var7x = var1.getInventory().getItemInMainHand();
                                 if (var7x != null && var7x.getType() == var21) {
                                    ItemMeta var8x = var7x.getItemMeta();
                                    boolean var9x = var8x != null && var8x.isUnbreakable();
                                    int var10x = var7x.getEnchantmentLevel(Enchantment.UNBREAKING);
                                    short var11x = var7x.getType().getMaxDurability();
                                    int var12x = var8x instanceof Damageable var13x ? var13x.getDamage() : 0;
                                    int var16x = 0;

                                    while (!var15.isEmpty() && var16x < 20) {
                                       Block var14x = (Block)var15.poll();
                                       if (ferramentaCompativel(var21, var14x.getType())
                                          && !(var14x.getState() instanceof Container)
                                          && !this.p.bloqueadoNoSpawn(var1, var14x.getLocation())) {
                                          Dados.Reino var15x = this.p.reinos.reinoEm(var14x.getWorld().getName(), var14x.getX(), var14x.getZ());
                                          if (var15x == null
                                             || this.p.reinos.temAcesso(var1.getUniqueId(), var15x)
                                             || var1.hasPermission("reinos.admin.territorio")) {
                                             if (!var9x && var11x > 0 && var12x >= var11x) {
                                                var1.getInventory().setItemInMainHand(null);
                                                var1.playSound(var1.getLocation(), Sound.ENTITY_ITEM_BREAK, 1.0F, 1.0F);
                                                this.cancelarEscavacao(var1, "Sua ferramenta quebrou após escavar " + var23[0] + " blocos!");
                                                return;
                                             }

                                             var14x.breakNaturally(var7x);
                                             var23[0]++;
                                             var16x++;
                                             if (!var9x && var11x > 0 && (var10x <= 0 || var24.nextInt(var10x + 1) == 0)) {
                                                var12x++;
                                             }
                                          }
                                       }
                                    }

                                    if (var16x > 0 && !var9x && var8x instanceof Damageable var17x) {
                                       if (var12x >= var11x) {
                                          var1.getInventory().setItemInMainHand(null);
                                          var1.playSound(var1.getLocation(), Sound.ENTITY_ITEM_BREAK, 1.0F, 1.0F);
                                          this.cancelarEscavacao(var1, "Sua ferramenta quebrou após escavar " + var23[0] + " blocos!");
                                          return;
                                       }

                                       var17x.setDamage(var12x);
                                       var7x.setItemMeta(var8x);
                                       var1.playSound(var1.getLocation(), Sound.BLOCK_GRAVEL_BREAK, 0.35F, 1.0F);
                                    }

                                    var1.sendActionBar(Component.text("⛏ Escavando: " + var23[0] + "/" + var22 + " blocos", NamedTextColor.GOLD));
                                    if (var15.isEmpty()) {
                                       this.cancelarEscavacao(var1, null);
                                       var1.sendMessage(Component.text("✔ Escavação concluída! " + var23[0] + " blocos removidos.", NamedTextColor.GREEN));
                                    }
                                 } else {
                                    this.cancelarEscavacao(var1, "Escavação interrompida: você trocou de ferramenta (" + var23[0] + " blocos escavados).");
                                 }
                              } else {
                                 this.cancelarEscavacao(var1, "Escavação pausada: você entrou em combate!");
                              }
                           } else {
                              this.cancelarEscavacao(var1, null);
                           }
                        },
                        2L,
                        2L
                     );
                  this.escavando.put(var1.getUniqueId(), var25);
               }
            }
         } else {
            var1.sendMessage(Component.text("Marque a área primeiro com /escavar pos1 e /escavar pos2 (ou /escavar raio 5).", NamedTextColor.RED));
         }
      }
   }

   @Override
   public boolean onCommand(CommandSender var1, Command var2, String var3, String[] var4) {
      if (!(var1 instanceof Player var5)) {
         var1.sendMessage("Use dentro do jogo.");
         return true;
      } else if (this.p.salao != null && this.p.salao.dentro(var5)) {
         var5.sendMessage(Component.text("Conclua sua origem antes de usar este comando.", NamedTextColor.RED));
         return true;
      } else {
         String var6 = var2.getName().toLowerCase(Locale.ROOT);
         switch (var6) {
            case "veinminer":
               ModoMineracao.Acao var18 = var4.length == 0
                  ? ModoMineracao.Acao.ALTERNAR
                  : (var4.length == 1 ? ModoMineracao.acao(var4[0]) : ModoMineracao.Acao.INVALIDA);
               if (var18 == ModoMineracao.Acao.INVALIDA) {
                  var5.sendMessage(Component.text("Use /veinminer [ativar|desativar|status]", NamedTextColor.YELLOW));
               } else {
                  this.alterarModoMineracao(var5, true, var18);
               }

               return true;
            case "escavar":
               this.comandoEscavar(var5, var4);
               return true;
            case "echest":
               if (!this.p.getConfig().getBoolean("utilidades.echest", true)) {
                  var5.sendMessage(Component.text("/echest está desativado neste servidor.", NamedTextColor.GRAY));
                  return true;
               } else if (ehOpEchest(var5)) {
                  if (var4.length >= 1) {
                     Player var17 = Bukkit.getPlayerExact(var4[0]);
                     if (var17 == null) {
                        var5.sendMessage(Component.text("Jogador não está online: " + var4[0], NamedTextColor.RED));
                        return true;
                     }

                     var5.openInventory(var17.getEnderChest());
                     var5.sendMessage(Component.text("Abrindo /echest de " + var17.getName() + ".", NamedTextColor.GOLD));
                     return true;
                  }

                  var5.openInventory(var5.getEnderChest());
                  var5.playSound(var5.getLocation(), Sound.BLOCK_ENDER_CHEST_OPEN, 0.8F, 1.0F);
                  return true;
               } else if (!echestTemItens(var5)) {
                  var5.sendMessage(Component.text("\ud83d\udd12 O /echest agora é exclusivo para administradores (OP).", NamedTextColor.RED));
                  return true;
               } else {
                  if (!this.emCombatePvp(var5) && (this.p.aventura == null || !this.p.aventura.emCombate(var5))) {
                     var5.sendMessage(
                        Component.text(
                           "⚠ Retire seus itens do /echest! Não é possível colocar novos itens — ao esvaziar, você perde o acesso.", NamedTextColor.GOLD
                        )
                     );
                     var5.openInventory(var5.getEnderChest());
                     var5.playSound(var5.getLocation(), Sound.BLOCK_ENDER_CHEST_OPEN, 0.8F, 1.0F);
                     return true;
                  }

                  var5.sendMessage(Component.text("Você não pode abrir o Baú do Fim em combate!", NamedTextColor.RED));
                  return true;
               }
            case "tpa":
               if (!this.p.getConfig().getBoolean("utilidades.tpa", true)) {
                  var5.sendMessage(Component.text("/tpa está desativado neste servidor.", NamedTextColor.GRAY));
                  return true;
               } else {
                  if (!this.emCombatePvp(var5) && (this.p.aventura == null || !this.p.aventura.emCombate(var5))) {
                     if (var4.length < 1) {
                        var5.sendMessage(Component.text("Use /tpa <jogador>", NamedTextColor.YELLOW));
                        return true;
                     }

                     Player var16 = Bukkit.getPlayerExact(var4[0]);
                     if (var16 == null || !var16.isOnline()) {
                        var16 = Bukkit.getPlayer(var4[0]);
                     }

                     if (var16 != null && var16.isOnline()) {
                        if (var16.equals(var5)) {
                           var5.sendMessage(Component.text("Você não pode mandar TPA para si mesmo.", NamedTextColor.RED));
                           return true;
                        }

                        if (this.p.salao != null && this.p.salao.dentro(var16)) {
                           var5.sendMessage(Component.text(var16.getName() + " ainda está no Salão das Origens.", NamedTextColor.RED));
                           return true;
                        }

                        this.pedidos.put(var16.getUniqueId(), new Utilidades.PedidoTpa(var5.getUniqueId(), System.currentTimeMillis() + 60000L));
                        var5.sendMessage(Component.text("Pedido de teleporte enviado para " + var16.getName() + " (expira em 60s).", NamedTextColor.GREEN));
                        var16.sendMessage(
                           Component.text(
                              "✦ " + var5.getName() + " quer se teleportar até você! Use /tpaccept para aceitar ou /tpdeny para recusar.", NamedTextColor.GOLD
                           )
                        );
                        return true;
                     }

                     var5.sendMessage(Component.text("Jogador não encontrado online.", NamedTextColor.RED));
                     return true;
                  }

                  var5.sendMessage(Component.text("Você não pode pedir teleporte em combate!", NamedTextColor.RED));
                  return true;
               }
            case "tpaccept":
               Utilidades.PedidoTpa var15 = this.pedidos.remove(var5.getUniqueId());
               if (var15 != null && var15.expiraEm() >= System.currentTimeMillis()) {
                  Player var19 = Bukkit.getPlayer(var15.origem());
                  if (var19 != null && var19.isOnline()) {
                     if (!this.emCombatePvp(var19) && (this.p.aventura == null || !this.p.aventura.emCombate(var19))) {
                        int var11 = Math.max(1, this.p.getConfig().getInt("utilidades.tpa-espera-segundos", 3));
                        var5.sendMessage(Component.text("Teleporte aceito! " + var19.getName() + " chegará em " + var11 + "s.", NamedTextColor.GREEN));
                        var19.sendMessage(Component.text(var5.getName() + " aceitou! Fique parado por " + var11 + "s...", NamedTextColor.YELLOW));
                        this.cancelarTeleporte(var19, null);
                        Location var12 = var19.getLocation().clone();
                        int[] var13 = new int[]{var11};
                        BukkitTask var14 = Bukkit.getScheduler().runTaskTimer(this.p, () -> {
                           if (var19.isOnline() && var5.isOnline() && !var19.isDead()) {
                              if (!this.emCombatePvp(var19) && (this.p.aventura == null || !this.p.aventura.emCombate(var19))) {
                                 if (var19.getWorld().equals(var12.getWorld()) && !(var19.getLocation().distanceSquared(var12) > 0.6)) {
                                    if (--var13[0] <= 0) {
                                       this.cancelarTeleporte(var19, null);
                                       var19.teleport(var5.getLocation());
                                       var19.playSound(var19.getLocation(), Sound.ENTITY_ENDERMAN_TELEPORT, 1.0F, 1.0F);
                                       var19.sendMessage(Component.text("✔ Teleportado até " + var5.getName() + "!", NamedTextColor.GREEN));
                                    } else {
                                       var19.sendActionBar(Component.text("Teleportando em " + var13[0] + "s...", NamedTextColor.YELLOW));
                                    }
                                 } else {
                                    this.cancelarTeleporte(var19, "Teleporte cancelado porque você se mexeu!");
                                 }
                              } else {
                                 this.cancelarTeleporte(var19, "Teleporte cancelado: você entrou em combate!");
                              }
                           } else {
                              this.cancelarTeleporte(var19, null);
                           }
                        }, 20L, 20L);
                        this.teleportando.put(var19.getUniqueId(), var14);
                        return true;
                     }

                     var5.sendMessage(Component.text(var19.getName() + " entrou em combate; teleporte cancelado.", NamedTextColor.RED));
                     var19.sendMessage(Component.text("Teleporte cancelado porque você está em combate.", NamedTextColor.RED));
                     return true;
                  }

                  var5.sendMessage(Component.text("Quem pediu o teleporte saiu do servidor.", NamedTextColor.RED));
                  return true;
               }

               var5.sendMessage(Component.text("Você não tem nenhum pedido de teleporte pendente.", NamedTextColor.GRAY));
               return true;
            case "tpdeny":
               Utilidades.PedidoTpa var9 = this.pedidos.remove(var5.getUniqueId());
               if (var9 != null && var9.expiraEm() >= System.currentTimeMillis()) {
                  Player var10 = Bukkit.getPlayer(var9.origem());
                  if (var10 != null && var10.isOnline()) {
                     var10.sendMessage(Component.text(var5.getName() + " recusou seu pedido de teleporte.", NamedTextColor.RED));
                  }

                  var5.sendMessage(Component.text("Pedido de teleporte recusado.", NamedTextColor.YELLOW));
                  return true;
               }

               var5.sendMessage(Component.text("Nenhum pedido de teleporte pendente.", NamedTextColor.GRAY));
               return true;
            default:
               return false;
         }
      }
   }

   @Override
   public List<String> onTabComplete(CommandSender var1, Command var2, String var3, String[] var4) {
      if (var2.getName().equalsIgnoreCase("veinminer") && var4.length == 1) {
         String var7 = var4[0].toLowerCase(Locale.ROOT);
         return List.of("ativar", "desativar", "status", "alternar", "on", "off").stream().filter(var1x -> var1x.startsWith(var7)).toList();
      } else if (var2.getName().equalsIgnoreCase("escavar") && var4.length == 1) {
         String var6 = var4[0].toLowerCase(Locale.ROOT);
         return List.of("ativar", "desativar", "status", "alternar", "pos1", "pos2", "raio", "minerar", "planar", "cancelar")
            .stream()
            .filter(var1x -> var1x.startsWith(var6))
            .toList();
      } else if (var2.getName().equalsIgnoreCase("tpa") && var4.length == 1) {
         String var5 = var4[0].toLowerCase(Locale.ROOT);
         return Bukkit.getOnlinePlayers()
            .stream()
            .map(Player::getName)
            .filter(var2x -> !var2x.equalsIgnoreCase(var1.getName()) && var2x.toLowerCase(Locale.ROOT).startsWith(var5))
            .toList();
      } else {
         return List.of();
      }
   }

   private static final class MenuEscavar implements InventoryHolder {
      Inventory inv;

      @Override
      public Inventory getInventory() {
         return this.inv;
      }
   }

   private record PedidoTpa(UUID origem, long expiraEm) {
   }
}
