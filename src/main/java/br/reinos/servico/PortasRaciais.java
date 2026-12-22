package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Bisected.Half;
import org.bukkit.block.data.type.Door;
import org.bukkit.block.data.type.Slab;
import org.bukkit.block.data.type.Door.Hinge;
import org.bukkit.block.data.type.Slab.Type;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.inventory.RecipeChoice.MaterialChoice;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

public final class PortasRaciais implements Listener, CommandExecutor {
   private final ReinosPlugin p;
   public final NamespacedKey kItemPorta;
   public final NamespacedKey kEntidadePorta;
   private final File arquivo;
   public final Map<String, PortasRaciais.PortaInstancia> portas = new LinkedHashMap<>();

   public PortasRaciais(ReinosPlugin p) {
      this.p = p;
      this.kItemPorta = new NamespacedKey(p, "porta_racial_item");
      this.kEntidadePorta = new NamespacedKey(p, "porta_racial_id");
      this.arquivo = new File(p.getDataFolder(), "portas.yml");
   }

   public void iniciar() {
      this.registrarReceitas();
      this.carregar();
      Bukkit.getPluginManager().registerEvents(this, this.p);
      Bukkit.getScheduler().runTaskTimer(this.p, this::garantirEntidades, 40L, 100L);
   }

   public ItemStack criarItem(PortasRaciais.TipoPorta tipo, int qtd) {
      ItemStack it = new ItemStack(tipo.portaMat, Math.max(1, qtd));
      it.setData(DataComponentTypes.ITEM_NAME, Component.text(tipo.iconeTxt + " " + tipo.nome, NamedTextColor.GOLD));
      it.setData(
         DataComponentTypes.LORE,
         ItemLore.lore(
            List.of(
               Component.text(tipo.desc, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
               Component.text("• Clique direito no chão para colocar", NamedTextColor.GREEN).decoration(TextDecoration.ITALIC, false),
               Component.text("• Clique direito na porta para abrir/fechar", NamedTextColor.AQUA).decoration(TextDecoration.ITALIC, false),
               Component.text("• Agache + clique esquerdo para recolher!", NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false)
            )
         )
      );
      it.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
      it.editMeta(m -> m.getPersistentDataContainer().set(this.kItemPorta, PersistentDataType.STRING, tipo.chave));
      return it;
   }

   public PortasRaciais.TipoPorta tipoDeItem(ItemStack it) {
      return it != null && it.hasItemMeta()
         ? PortasRaciais.TipoPorta.porChave(it.getItemMeta().getPersistentDataContainer().get(this.kItemPorta, PersistentDataType.STRING))
         : null;
   }

   private void registrarReceitas() {
      NamespacedKey r1 = new NamespacedKey(this.p, "porta_feerica");
      Bukkit.removeRecipe(r1);
      ShapelessRecipe rec1 = new ShapelessRecipe(r1, this.criarItem(PortasRaciais.TipoPorta.FEERICA, 2));
      rec1.addIngredient(new MaterialChoice(Tag.WOODEN_DOORS));
      rec1.addIngredient(Material.GLOWSTONE_DUST);
      Bukkit.addRecipe(rec1);
      NamespacedKey r2 = new NamespacedKey(this.p, "porta_compacta");
      Bukkit.removeRecipe(r2);
      ShapelessRecipe rec2 = new ShapelessRecipe(r2, this.criarItem(PortasRaciais.TipoPorta.COMPACTA, 2));
      rec2.addIngredient(new MaterialChoice(Tag.WOODEN_DOORS));
      rec2.addIngredient(new MaterialChoice(Tag.WOODEN_SLABS));
      Bukkit.addRecipe(rec2);
      NamespacedKey r3 = new NamespacedKey(this.p, "portao_gigante");
      Bukkit.removeRecipe(r3);
      ShapelessRecipe rec3 = new ShapelessRecipe(r3, this.criarItem(PortasRaciais.TipoPorta.GIGANTE, 1));
      rec3.addIngredient(new MaterialChoice(Tag.WOODEN_DOORS));
      rec3.addIngredient(new MaterialChoice(Tag.WOODEN_DOORS));
      rec3.addIngredient(Material.IRON_INGOT);
      rec3.addIngredient(Material.IRON_INGOT);
      Bukkit.addRecipe(rec3);
   }

   private static BlockFace direcaoLateral(BlockFace face) {
      return switch (face) {
         case NORTH -> BlockFace.EAST;
         case SOUTH -> BlockFace.WEST;
         case EAST -> BlockFace.SOUTH;
         default -> BlockFace.NORTH;
      };
   }

   private static BlockFace normalizarFace(BlockFace f) {
      return switch (f) {
         case NORTH, SOUTH, EAST, WEST -> f;
         default -> BlockFace.NORTH;
      };
   }

   private List<Block> blocosDoVao(PortasRaciais.PortaInstancia po) {
      World w = Bukkit.getWorld(po.mundo);
      if (w == null) {
         return List.of();
      } else {
         List<Block> lista = new ArrayList<>();
         BlockFace lat = direcaoLateral(po.face);
         int alturaVao = po.tipo == PortasRaciais.TipoPorta.COMPACTA ? 1 : po.tipo.alturaBlocos;

         for (int dx = 0; dx < po.tipo.largura; dx++) {
            for (int dy = 0; dy < alturaVao; dy++) {
               lista.add(w.getBlockAt(po.x + lat.getModX() * dx, po.y + dy, po.z + lat.getModZ() * dx));
            }
         }

         return lista;
      }
   }

   private void aplicarBlocosFisicos(PortasRaciais.PortaInstancia po) {
      World w = Bukkit.getWorld(po.mundo);
      if (w != null && w.isChunkLoaded(po.x >> 4, po.z >> 4)) {
         for (Block b : this.blocosDoVao(po)) {
            b.setType(po.aberta ? Material.AIR : Material.BARRIER, false);
         }

         if (po.tipo == PortasRaciais.TipoPorta.COMPACTA) {
            Block topo = w.getBlockAt(po.x, po.y + 1, po.z);
            if (topo.getType().isAir() || topo.getType() == Material.BARRIER || topo.getType() == po.tipo.lajeMat) {
               Slab slab = (Slab)Bukkit.createBlockData(po.tipo.lajeMat);
               slab.setType(Type.TOP);
               topo.setBlockData(slab, false);
            }
         }
      }
   }

   private void limparEntidades(PortasRaciais.PortaInstancia po) {
      for (UUID u : po.entidades) {
         Entity en = Bukkit.getEntity(u);
         if (en != null) {
            en.remove();
         }
      }

      po.entidades.clear();
      World w = Bukkit.getWorld(po.mundo);
      if (w != null && w.isChunkLoaded(po.x >> 4, po.z >> 4)) {
         for (Entity en : w.getNearbyEntities(new Location(w, po.x + 0.5, po.y + 1.0, po.z + 0.5), 4.0, 4.0, 4.0)) {
            if (po.id.equals(en.getPersistentDataContainer().get(this.kEntidadePorta, PersistentDataType.STRING))) {
               en.remove();
            }
         }
      }
   }

   private void spawnarVisual(PortasRaciais.PortaInstancia po) {
      World w = Bukkit.getWorld(po.mundo);
      if (w != null && w.isChunkLoaded(po.x >> 4, po.z >> 4)) {
         this.limparEntidades(po);
         BlockFace lat = direcaoLateral(po.face);
         float sy = po.tipo.escalaY;

         for (int folha = 0; folha < po.tipo.largura; folha++) {
            int bx = po.x + lat.getModX() * folha;
            int bz = po.z + lat.getModZ() * folha;
            Hinge hinge = folha == 1 ? Hinge.RIGHT : Hinge.LEFT;

            for (int halfIdx = 0; halfIdx < 2; halfIdx++) {
               Door bd = (Door)Bukkit.createBlockData(po.tipo.portaMat);
               bd.setFacing(po.face);
               bd.setHinge(hinge);
               bd.setOpen(po.aberta);
               bd.setHalf(halfIdx == 0 ? Half.BOTTOM : Half.TOP);
               Location loc = new Location(w, bx, po.y + halfIdx * sy, bz);
               BlockDisplay disp = w.spawn(loc, BlockDisplay.class, d -> {
                  d.setBlock(bd);
                  d.setTransformation(new Transformation(new Vector3f(0.0F, 0.0F, 0.0F), new AxisAngle4f(), new Vector3f(1.0F, sy, 1.0F), new AxisAngle4f()));
                  d.getPersistentDataContainer().set(this.kEntidadePorta, PersistentDataType.STRING, po.id);
                  d.setPersistent(true);
               });
               po.entidades.add(disp.getUniqueId());
            }

            float altHitbox = sy * 2.0F;
            Location hitLoc = new Location(w, bx + 0.5, po.y, bz + 0.5);
            Interaction inter = w.spawn(hitLoc, Interaction.class, in -> {
               in.setInteractionWidth(0.95F);
               in.setInteractionHeight(altHitbox);
               in.setResponsive(true);
               in.getPersistentDataContainer().set(this.kEntidadePorta, PersistentDataType.STRING, po.id);
               in.setPersistent(true);
            });
            po.entidades.add(inter.getUniqueId());
         }
      }
   }

   private void garantirEntidades() {
      for (PortasRaciais.PortaInstancia po : this.portas.values()) {
         World w = Bukkit.getWorld(po.mundo);
         if (w != null && w.isChunkLoaded(po.x >> 4, po.z >> 4)) {
            boolean ok = !po.entidades.isEmpty() && po.entidades.stream().allMatch(u -> {
               Entity en = Bukkit.getEntity(u);
               return en != null && en.isValid();
            });
            if (!ok) {
               this.aplicarBlocosFisicos(po);
               this.spawnarVisual(po);
            }
         }
      }
   }

   private boolean podeConstruir(Player pl, Location loc) {
      if (this.p.bloqueadoNoSpawn(pl, loc)) {
         return false;
      } else {
         Dados.Reino dono = this.p.reinos.reinoEm(loc.getWorld().getName(), loc.getBlockX(), loc.getBlockZ());
         return dono == null || this.p.reinos.temAcesso(pl.getUniqueId(), dono) || pl.hasPermission("reinos.admin.territorio");
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void colocarOuUsar(PlayerInteractEvent e) {
      if (e.getHand() == EquipmentSlot.HAND && e.getAction() == Action.RIGHT_CLICK_BLOCK) {
         Block b = e.getClickedBlock();
         if (b != null) {
            Player pl = e.getPlayer();
            PortasRaciais.PortaInstancia existente = this.acharPorBloco(b);
            if (existente != null) {
               e.setCancelled(true);
               this.alternar(pl, existente);
            } else {
               ItemStack mao = pl.getInventory().getItemInMainHand();
               PortasRaciais.TipoPorta tipo = this.tipoDeItem(mao);
               if (tipo != null) {
                  e.setCancelled(true);
                  Block base = b.getRelative(e.getBlockFace());
                  if (!this.podeConstruir(pl, base.getLocation())) {
                     pl.sendActionBar(Component.text("Sem permissão para colocar portas aqui.", NamedTextColor.RED));
                  } else {
                     BlockFace face = normalizarFace(pl.getFacing());
                     String id = base.getWorld().getName() + "_" + base.getX() + "_" + base.getY() + "_" + base.getZ();
                     if (!this.portas.containsKey(id)) {
                        PortasRaciais.PortaInstancia po = new PortasRaciais.PortaInstancia(
                           id, tipo, base.getWorld().getName(), base.getX(), base.getY(), base.getZ(), face, false
                        );

                        for (Block vb : this.blocosDoVao(po)) {
                           if (!vb.getType().isAir() && vb.getType() != Material.WATER) {
                              pl.sendActionBar(
                                 Component.text(
                                    "Espaço bloqueado! Precisa de vão livre de "
                                       + tipo.largura
                                       + "×"
                                       + (tipo == PortasRaciais.TipoPorta.COMPACTA ? "1,5" : tipo.alturaBlocos)
                                       + " blocos.",
                                    NamedTextColor.RED
                                 )
                              );
                              return;
                           }
                        }

                        this.portas.put(id, po);
                        this.aplicarBlocosFisicos(po);
                        this.spawnarVisual(po);
                        this.salvar();
                        if (this.p.evolucao != null) {
                           this.p.evolucao.invalidarEReexaminar(base.getLocation());
                        }
                        if (pl.getGameMode() != GameMode.CREATIVE) {
                           mao.setAmount(mao.getAmount() - 1);
                        }

                        pl.playSound(base.getLocation(), Sound.BLOCK_WOOD_PLACE, 1.0F, tipo == PortasRaciais.TipoPorta.GIGANTE ? 0.7F : 1.25F);
                        pl.sendActionBar(
                           Component.text("✔ " + tipo.iconeTxt + " " + tipo.nome + " colocada! (Agache + Esq para recolher)", NamedTextColor.GREEN)
                        );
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
   public void clicarEntidadePorta(PlayerInteractEntityEvent e) {
      String id = e.getRightClicked().getPersistentDataContainer().get(this.kEntidadePorta, PersistentDataType.STRING);
      if (id != null) {
         PortasRaciais.PortaInstancia po = this.portas.get(id);
         if (po != null) {
            e.setCancelled(true);
            this.alternar(e.getPlayer(), po);
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void recolherPorta(EntityDamageByEntityEvent e) {
      if (e.getDamager() instanceof Player pl) {
         String id = e.getEntity().getPersistentDataContainer().get(this.kEntidadePorta, PersistentDataType.STRING);
         if (id != null) {
            e.setCancelled(true);
            PortasRaciais.PortaInstancia po = this.portas.get(id);
            if (po != null) {
               if (!pl.isSneaking()) {
                  pl.sendActionBar(Component.text("Dica: agache + clique esquerdo para recolher a porta (clique direito abre/fecha).", NamedTextColor.GRAY));
               } else {
                  World w = Bukkit.getWorld(po.mundo);
                  if (w != null && this.podeConstruir(pl, new Location(w, po.x, po.y, po.z))) {
                     this.removerPorta(po);
                     pl.getInventory().addItem(new ItemStack[]{this.criarItem(po.tipo, 1)}).values().forEach(s -> pl.getWorld().dropItem(pl.getLocation(), s));
                     pl.playSound(pl.getLocation(), Sound.BLOCK_WOOD_BREAK, 0.9F, 1.1F);
                     pl.sendActionBar(Component.text("✔ " + po.tipo.nome + " recolhida!", NamedTextColor.YELLOW));
                  } else {
                     pl.sendActionBar(Component.text("Sem permissão para remover esta porta.", NamedTextColor.RED));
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
   public void quebrarLajeCompacta(BlockBreakEvent e) {
      Block b = e.getBlock();

      for (PortasRaciais.PortaInstancia po : new ArrayList<>(this.portas.values())) {
         if (po.tipo == PortasRaciais.TipoPorta.COMPACTA
            && po.mundo.equals(b.getWorld().getName())
            && b.getX() == po.x
            && b.getY() == po.y + 1
            && b.getZ() == po.z) {
            e.setDropItems(false);
            this.removerPorta(po);
            b.getWorld().dropItemNaturally(b.getLocation(), this.criarItem(po.tipo, 1));
            return;
         }
      }
   }

   private void alternar(Player pl, PortasRaciais.PortaInstancia po) {
      po.aberta = !po.aberta;
      this.aplicarBlocosFisicos(po);
      this.spawnarVisual(po);
      this.salvar();
      World w = Bukkit.getWorld(po.mundo);
      if (w != null) {
         Sound som = po.aberta
            ? (po.tipo == PortasRaciais.TipoPorta.GIGANTE ? Sound.BLOCK_IRON_DOOR_OPEN : Sound.BLOCK_WOODEN_DOOR_OPEN)
            : (po.tipo == PortasRaciais.TipoPorta.GIGANTE ? Sound.BLOCK_IRON_DOOR_CLOSE : Sound.BLOCK_WOODEN_DOOR_CLOSE);
         float pitch = po.tipo == PortasRaciais.TipoPorta.GIGANTE ? 0.65F : (po.tipo == PortasRaciais.TipoPorta.FEERICA ? 1.45F : 1.1F);
         w.playSound(new Location(w, po.x + 0.5, po.y + 0.5, po.z + 0.5), som, 0.9F, pitch);
      }
   }

   private void removerPorta(PortasRaciais.PortaInstancia po) {
      this.portas.remove(po.id);
      this.limparEntidades(po);
      World w = Bukkit.getWorld(po.mundo);
      if (w != null) {
         for (Block vb : this.blocosDoVao(po)) {
            if (vb.getType() == Material.BARRIER) {
               vb.setType(Material.AIR, false);
            }
         }

         if (po.tipo == PortasRaciais.TipoPorta.COMPACTA) {
            Block topo = w.getBlockAt(po.x, po.y + 1, po.z);
            if (topo.getType() == po.tipo.lajeMat) {
               topo.setType(Material.AIR, false);
            }
         }
      }

      this.salvar();
      if (w != null && this.p.evolucao != null) {
         this.p.evolucao.invalidarEReexaminar(new Location(w, po.x, po.y, po.z));
      }
   }

   private PortasRaciais.PortaInstancia acharPorBloco(Block b) {
      String mw = b.getWorld().getName();

      for (PortasRaciais.PortaInstancia po : this.portas.values()) {
         if (po.mundo.equals(mw)) {
            for (Block vb : this.blocosDoVao(po)) {
               if (vb.getX() == b.getX() && vb.getY() == b.getY() && vb.getZ() == b.getZ()) {
                  return po;
               }
            }
         }
      }

      return null;
   }

   private void carregar() {
      this.portas.clear();
      if (this.arquivo.exists()) {
         YamlConfiguration y = YamlConfiguration.loadConfiguration(this.arquivo);
         ConfigurationSection sec = y.getConfigurationSection("portas");
         if (sec != null) {
            for (String id : sec.getKeys(false)) {
               ConfigurationSection s = sec.getConfigurationSection(id);
               if (s != null) {
                  PortasRaciais.TipoPorta t = PortasRaciais.TipoPorta.porChave(s.getString("tipo"));
                  if (t != null) {
                     BlockFace f = BlockFace.NORTH;

                     try {
                        f = BlockFace.valueOf(s.getString("face", "NORTH"));
                     } catch (Exception var9) {
                     }

                     this.portas
                        .put(
                           id,
                           new PortasRaciais.PortaInstancia(
                              id, t, s.getString("mundo", "world"), s.getInt("x"), s.getInt("y"), s.getInt("z"), f, s.getBoolean("aberta", false)
                           )
                        );
                  }
               }
            }
         }
      }
   }

   private void salvar() {
      YamlConfiguration y = new YamlConfiguration();

      for (PortasRaciais.PortaInstancia po : this.portas.values()) {
         String k = "portas." + po.id + ".";
         y.set(k + "tipo", po.tipo.chave);
         y.set(k + "mundo", po.mundo);
         y.set(k + "x", po.x);
         y.set(k + "y", po.y);
         y.set(k + "z", po.z);
         y.set(k + "face", po.face.name());
         y.set(k + "aberta", po.aberta);
      }

      try {
         y.save(this.arquivo);
      } catch (IOException var5) {
      }
   }

   public void abrirGuia(Player pl) {
      PortasRaciais.HolderGuia h = new PortasRaciais.HolderGuia();
      Inventory inv = Bukkit.createInventory(h, 27, Component.text("Portas de Tamanhos Raciais"));
      h.inv = inv;
      int[] slots = new int[]{11, 13, 15};
      PortasRaciais.TipoPorta[] tipos = PortasRaciais.TipoPorta.values();

      for (int i = 0; i < tipos.length; i++) {
         PortasRaciais.TipoPorta t = tipos[i];
         ItemStack it = this.criarItem(t, 1);
         it.setData(
            DataComponentTypes.LORE,
            ItemLore.lore(
               List.of(
                  Component.text(t.desc, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                  Component.text(t.receitaTxt, NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false),
                  Component.text(
                        pl.hasPermission("reinos.admin") ? "▶ Admin: clique para pegar 1 unidade!" : "Crafte na Bancada de Trabalho!", NamedTextColor.GREEN
                     )
                     .decoration(TextDecoration.ITALIC, false)
               )
            )
         );
         inv.setItem(slots[i], it);
      }

      pl.openInventory(inv);
   }

   @EventHandler
   public void clicarGuia(InventoryClickEvent e) {
      if (e.getView().getTopInventory().getHolder() instanceof PortasRaciais.HolderGuia) {
         e.setCancelled(true);
         if (e.getWhoClicked() instanceof Player pl && pl.hasPermission("reinos.admin")) {
            int idx = e.getRawSlot() == 11 ? 0 : (e.getRawSlot() == 13 ? 1 : (e.getRawSlot() == 15 ? 2 : -1));
            if (idx >= 0) {
               pl.getInventory().addItem(new ItemStack[]{this.criarItem(PortasRaciais.TipoPorta.values()[idx], 1)});
               pl.playSound(pl.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.8F, 1.2F);
            }
         }
      }
   }

   @EventHandler
   public void arrastarGuia(InventoryDragEvent e) {
      if (e.getView().getTopInventory().getHolder() instanceof PortasRaciais.HolderGuia) {
         e.setCancelled(true);
      }
   }

   @Override
   public boolean onCommand(CommandSender s, Command cmd, String label, String[] args) {
      if (s instanceof Player pl) {
         this.abrirGuia(pl);
      }

      return true;
   }

   private static final class HolderGuia implements InventoryHolder {
      Inventory inv;

      @Override
      public Inventory getInventory() {
         return this.inv;
      }
   }

   public static final class PortaInstancia {
      public final String id;
      public final PortasRaciais.TipoPorta tipo;
      public final String mundo;
      public final int x;
      public final int y;
      public final int z;
      public final BlockFace face;
      public boolean aberta;
      public final List<UUID> entidades = new ArrayList<>();

      public PortaInstancia(String id, PortasRaciais.TipoPorta tipo, String mundo, int x, int y, int z, BlockFace face, boolean aberta) {
         this.id = id;
         this.tipo = tipo;
         this.mundo = mundo;
         this.x = x;
         this.y = y;
         this.z = z;
         this.face = face;
         this.aberta = aberta;
      }
   }

   public static enum TipoPorta {
      FEERICA(
         "feerica",
         "Porta Feérica (1 bloco)",
         "\ud83e\uddda",
         Material.CHERRY_DOOR,
         Material.CHERRY_SLAB,
         1,
         1,
         0.5F,
         "Ideal para Fadas e Goblins (1 bloco de altura — humanos não passam!).",
         "Receita: 1 Porta + 1 Pó de Pedra Luminosa (rende 2)"
      ),
      COMPACTA(
         "compacta",
         "Porta Compacta (1,5 bloco)",
         "⛏",
         Material.SPRUCE_DOOR,
         Material.SPRUCE_SLAB,
         1,
         2,
         0.75F,
         "Ideal para Anões e Gnomos (vão exato de 1,5 bloco — humanos não passam!).",
         "Receita: 1 Porta + 1 Laje de Pinheiro/Carvalho (rende 2)"
      ),
      GIGANTE(
         "gigante",
         "Portão Gigante (2×3 blocos)",
         "\ud83d\uddff",
         Material.DARK_OAK_DOOR,
         Material.DARK_OAK_SLAB,
         2,
         3,
         1.5F,
         "Portão duplo majestoso de 2×3 blocos para Meio-Gigantes, Orcs, Arbóreos e Licantropos!",
         "Receita: 2 Portas + 2 Lingotes de Ferro (rende 1)"
      );

      public final String chave;
      public final String nome;
      public final String iconeTxt;
      public final Material portaMat;
      public final Material lajeMat;
      public final int largura;
      public final int alturaBlocos;
      public final float escalaY;
      public final String desc;
      public final String receitaTxt;

      private TipoPorta(
         String chave,
         String nome,
         String iconeTxt,
         Material portaMat,
         Material lajeMat,
         int largura,
         int alturaBlocos,
         float escalaY,
         String desc,
         String receitaTxt
      ) {
         this.chave = chave;
         this.nome = nome;
         this.iconeTxt = iconeTxt;
         this.portaMat = portaMat;
         this.lajeMat = lajeMat;
         this.largura = largura;
         this.alturaBlocos = alturaBlocos;
         this.escalaY = escalaY;
         this.desc = desc;
         this.receitaTxt = receitaTxt;
      }

      public static PortasRaciais.TipoPorta porChave(String s) {
         if (s == null) {
            return null;
         } else {
            for (PortasRaciais.TipoPorta t : values()) {
               if (t.chave.equalsIgnoreCase(s) || t.name().equalsIgnoreCase(s)) {
                  return t;
               }
            }

            return null;
         }
      }
   }
}
