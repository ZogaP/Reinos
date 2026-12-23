package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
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
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Openable;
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
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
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
   public static final double ALCANCE_ABERTURA_AUTO = 2.0;
   public static final long FECHAMENTO_AUTO_MS = 2800L;
   public static final long ADIAR_FECHAMENTO_MS = 1000L;
   private final ReinosPlugin p;
   public final NamespacedKey kItemPorta;
   public final NamespacedKey kEntidadePorta;
   private final File arquivo;
   public final Map<String, PortasRaciais.PortaInstancia> portas = new LinkedHashMap<>();
   private final Map<String, Long> abertasAutoRaciais = new HashMap<>();
   private final Map<String, PortasRaciais.AberturaBloco> abertasAutoBlocos = new HashMap<>();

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
      Bukkit.getScheduler().runTaskTimer(this.p, this::tiquePassagemCidadaos, 20L, 10L);
   }

   public void desligar() {
      for (String id : new ArrayList<>(this.abertasAutoRaciais.keySet())) {
         PortasRaciais.PortaInstancia po = this.portas.get(id);
         if (po != null && po.aberta) {
            this.definirEstadoAutomatico(po, false);
         }
      }
      this.abertasAutoRaciais.clear();

      for (PortasRaciais.AberturaBloco ab : new ArrayList<>(this.abertasAutoBlocos.values())) {
         this.fecharBlocoAutomatico(ab.local);
      }
      this.abertasAutoBlocos.clear();
   }

   public static boolean ehBlocoPassagemAutomatica(Material m, boolean abaixoSolido) {
      if (m == null || m == Material.IRON_TRAPDOOR) {
         return false;
      }
      String n = m.name();
      if (n.endsWith("_FENCE_GATE")) {
         return true;
      }
      return n.endsWith("_TRAPDOOR") && abaixoSolido;
   }

   public static boolean portaRacialNoAlcance(double mx, double my, double mz, PortasRaciais.PortaInstancia po, double alcanceMax) {
      if (po == null || po.tipo == null) {
         return false;
      }
      int altVao = po.tipo == PortasRaciais.TipoPorta.COMPACTA ? 2 : po.tipo.alturaBlocos;
      if (my < po.y - 1.2 || my > po.y + altVao + 0.5) {
         return false;
      }
      BlockFace lat = direcaoLateral(po.face);
      double lim = Math.max(0.5, alcanceMax);
      for (int dx = 0; dx < po.tipo.largura; dx++) {
         double px = po.x + lat.getModX() * dx + 0.5;
         double pz = po.z + lat.getModZ() * dx + 0.5;
         if (Math.hypot(mx - px, mz - pz) <= lim) {
            return true;
         }
      }
      return false;
   }

   public static boolean deveAbrirAutomaticamente(boolean jaAberta, boolean emCasaPrivada, boolean jaTocadaNoTique) {
      return !jaAberta && !emCasaPrivada && !jaTocadaNoTique;
   }

   public static PortasRaciais.AcaoFechamento decidirFechamentoAutomatico(long agora, long fecharApos, boolean alguemNoVao) {
      if (agora < fecharApos) {
         return PortasRaciais.AcaoFechamento.AGUARDAR;
      }
      return alguemNoVao ? PortasRaciais.AcaoFechamento.ADIAR : PortasRaciais.AcaoFechamento.FECHAR;
   }

   private boolean podeAbrirPassagem(Dados.Reino r, Mob m, String papel) {
      if (m == null || !m.isValid() || m.isDead()) {
         return false;
      }
      if (m instanceof Villager v && v.isSleeping()) {
         return false;
      }
      if (m.getPathfinder().hasPath() || m.getVelocity().lengthSquared() > 4.0E-4) {
         return true;
      }
      if ("guarda".equals(papel)) {
         return true;
      }
      UUID id = m.getUniqueId();
      if (this.p.trabalho != null && this.p.trabalho.ocupado(id)) {
         return true;
      }
      if (this.p.construtor != null && this.p.construtor.ocupadoEmObra(id)) {
         return true;
      }
      return this.p.rotina != null && (this.p.rotina.emDeslocamento(id) || this.p.rotina.nadando(m));
   }

   private void atualizarVisualOuSpawnar(PortasRaciais.PortaInstancia po) {
      if (po.entidades.isEmpty()) {
         this.spawnarVisual(po);
         return;
      }
      boolean todosValidos = true;
      for (UUID u : po.entidades) {
         Entity en = Bukkit.getEntity(u);
         if (en == null || !en.isValid()) {
            todosValidos = false;
            break;
         }
         if (en instanceof BlockDisplay bd && bd.getBlock() instanceof Door dr) {
            dr.setOpen(po.aberta);
            bd.setBlock(dr);
         }
      }
      if (!todosValidos) {
         this.spawnarVisual(po);
      }
   }

   private void definirEstadoAutomatico(PortasRaciais.PortaInstancia po, boolean aberta) {
      if (po.aberta == aberta) {
         return;
      }
      po.aberta = aberta;
      this.aplicarBlocosFisicos(po);
      this.atualizarVisualOuSpawnar(po);
      World w = Bukkit.getWorld(po.mundo);
      if (w != null) {
         Sound som = po.aberta
            ? (po.tipo == PortasRaciais.TipoPorta.GIGANTE ? Sound.BLOCK_IRON_DOOR_OPEN : Sound.BLOCK_WOODEN_DOOR_OPEN)
            : (po.tipo == PortasRaciais.TipoPorta.GIGANTE ? Sound.BLOCK_IRON_DOOR_CLOSE : Sound.BLOCK_WOODEN_DOOR_CLOSE);
         float pitch = po.tipo == PortasRaciais.TipoPorta.GIGANTE ? 0.65F : (po.tipo == PortasRaciais.TipoPorta.FEERICA ? 1.45F : 1.1F);
         w.playSound(new Location(w, po.x + 0.5, po.y + 0.5, po.z + 0.5), som, 0.7F, pitch);
      }
   }

   private PortaInstancia portaRacialNoBloco(Block bloco) {
      if (bloco.getType() != Material.BARRIER) {
         return null;
      }
      for (PortaInstancia porta : this.portas.values()) {
         if (porta.aberta || !porta.mundo.equals(bloco.getWorld().getName())) {
            continue;
         }
         BlockFace lateral = direcaoLateral(porta.face);
         int altura = porta.tipo == TipoPorta.COMPACTA ? 1 : porta.tipo.alturaBlocos;
         if (bloco.getY() >= porta.y && bloco.getY() < porta.y + altura) {
            for (int dx = 0; dx < porta.tipo.largura; dx++) {
               if (bloco.getX() == porta.x + lateral.getModX() * dx && bloco.getZ() == porta.z + lateral.getModZ() * dx) {
                  return porta;
               }
            }
         }
      }
      return null;
   }

   boolean podeAbrirNoPercursoTritao(Block bloco) {
      return Tag.WOODEN_DOORS.isTagged(bloco.getType()) || bloco.getType().name().endsWith("_FENCE_GATE")
         || this.portaRacialNoBloco(bloco) != null;
   }

   boolean abrirNoPercursoTritao(Block bloco) {
      long fecharApos = System.currentTimeMillis() + FECHAMENTO_AUTO_MS;
      PortaInstancia porta = this.portaRacialNoBloco(bloco);
      if (porta != null) {
         this.definirEstadoAutomatico(porta, true);
         this.abertasAutoRaciais.put(porta.id, fecharApos);
         return true;
      }
      if (!this.podeAbrirNoPercursoTritao(bloco)) {
         return false;
      }
      if (bloco.getBlockData() instanceof Door d && d.getHalf() == Bisected.Half.TOP) {
         bloco = bloco.getRelative(BlockFace.DOWN);
      }
      if (!(bloco.getBlockData() instanceof Openable abertura)) {
         return false;
      }
      if (!abertura.isOpen()) {
         definirAbertura(bloco, abertura, true);
         this.abertasAutoBlocos.put(
            bloco.getWorld().getName() + ":" + bloco.getX() + "," + bloco.getY() + "," + bloco.getZ(),
            new AberturaBloco(bloco.getLocation(), fecharApos)
         );
      }
      return true;
   }

   private static void definirAbertura(Block bloco, Openable abertura, boolean aberta) {
      abertura.setOpen(aberta);
      if (abertura instanceof Door) {
         Block cima = bloco.getRelative(BlockFace.UP);
         if (cima.getType() == bloco.getType() && cima.getBlockData() instanceof Door portaCima
            && portaCima.getHalf() == Bisected.Half.TOP) {
            portaCima.setOpen(aberta);
            cima.setBlockData(portaCima, false);
         }
         bloco.setBlockData(abertura, false);
      } else {
         bloco.setBlockData(abertura, true);
      }
   }

   private void fecharBlocoAutomatico(Location loc) {
      if (loc == null || loc.getWorld() == null) {
         return;
      }
      World w = loc.getWorld();
      if (!w.isChunkLoaded(loc.getBlockX() >> 4, loc.getBlockZ() >> 4)) {
         return;
      }
      Block b = loc.getBlock();
      BlockData bd = b.getBlockData();
      if (bd instanceof Openable op && op.isOpen()) {
         definirAbertura(b, op, false);
         Sound som = bd instanceof Door ? Sound.BLOCK_WOODEN_DOOR_CLOSE
            : b.getType().name().endsWith("_FENCE_GATE") ? Sound.BLOCK_FENCE_GATE_CLOSE : Sound.BLOCK_WOODEN_TRAPDOOR_CLOSE;
         w.playSound(loc.clone().add(0.5, 0.5, 0.5), som, 0.65F, 1.0F);
      }
   }

   private boolean alguemNoVaoRacial(PortasRaciais.PortaInstancia po) {
      World w = Bukkit.getWorld(po.mundo);
      if (w == null || !w.isChunkLoaded(po.x >> 4, po.z >> 4)) {
         return false;
      }
      BlockFace lat = direcaoLateral(po.face);
      for (int dx = 0; dx < po.tipo.largura; dx++) {
         Location centro = new Location(w, po.x + lat.getModX() * dx + 0.5, po.y + 0.5, po.z + lat.getModZ() * dx + 0.5);
         for (Entity en : w.getNearbyEntities(centro, 1.25, 1.5, 1.25)) {
            if (en instanceof Player) {
               return true;
            }
            if (this.p.vida != null) {
               String pa = this.p.vida.papel(en);
               if ("cidadao".equals(pa) || "guarda".equals(pa)) {
                  return true;
               }
            }
         }
      }
      return false;
   }

   private boolean alguemNoBloco(Location loc) {
      World w = loc.getWorld();
      if (w == null || !w.isChunkLoaded(loc.getBlockX() >> 4, loc.getBlockZ() >> 4)) {
         return false;
      }
      Location centro = loc.clone().add(0.5, 0.5, 0.5);
      for (Entity en : w.getNearbyEntities(centro, 1.1, 1.2, 1.1)) {
         if (en instanceof Player) {
            return true;
         }
         if (this.p.vida != null) {
            String pa = this.p.vida.papel(en);
            if ("cidadao".equals(pa) || "guarda".equals(pa)) {
               return true;
            }
         }
      }
      return false;
   }

   public void tiquePassagemCidadaos() {
      if (this.p.armazem == null || this.p.vida == null) {
         return;
      }
      long agora = System.currentTimeMillis();
      Set<String> tocadasNesteTique = new HashSet<>();

      for (Dados.Reino r : this.p.armazem.reinos.values()) {
         Location centro = this.p.vida.centro(r);
         if (centro == null || !centro.getWorld().isChunkLoaded(centro.getBlockX() >> 4, centro.getBlockZ() >> 4)) {
            continue;
         }

         String mundoReino = centro.getWorld().getName();
         List<PortasRaciais.PortaInstancia> portasMundo = new ArrayList<>();
         for (PortasRaciais.PortaInstancia po : this.portas.values()) {
            if (mundoReino.equals(po.mundo)) {
               portasMundo.add(po);
            }
         }

         for (Entity en : this.p.vida.entidades(r, null)) {
            String papel = this.p.vida.papel(en);
            if (!"cidadao".equals(papel) && !"guarda".equals(papel)) {
               continue;
            }
            if (!(en instanceof Mob m) || !this.podeAbrirPassagem(r, m, papel)) {
               continue;
            }

            Location ml = m.getLocation();
            // 1. Portas raciais próximas
            for (PortasRaciais.PortaInstancia po : portasMundo) {
               if (!portaRacialNoAlcance(ml.getX(), ml.getY(), ml.getZ(), po, ALCANCE_ABERTURA_AUTO)) {
                  continue;
               }
               boolean privada = Evolucao.dentroDeCasaPrivada(r, po.x, po.z);
               if (privada) {
                  continue;
               }
               if (this.abertasAutoRaciais.containsKey(po.id)) {
                  this.abertasAutoRaciais.put(po.id, agora + FECHAMENTO_AUTO_MS);
               } else if (deveAbrirAutomaticamente(po.aberta, false, tocadasNesteTique.contains("R:" + po.id))) {
                  tocadasNesteTique.add("R:" + po.id);
                  this.definirEstadoAutomatico(po, true);
                  this.abertasAutoRaciais.put(po.id, agora + FECHAMENTO_AUTO_MS);
               }
            }

            // 2. Portões de cerca (*_FENCE_GATE) e alçapões de passagem (*_TRAPDOOR) próximos
            Block base = ml.getBlock();
            World w = ml.getWorld();
            for (int dx = -1; dx <= 1; dx++) {
               for (int dz = -1; dz <= 1; dz++) {
                  for (int dy = 0; dy <= 1; dy++) {
                     int bx = base.getX() + dx;
                     int by = base.getY() + dy;
                     int bz = base.getZ() + dz;
                     if (by <= w.getMinHeight() || by >= w.getMaxHeight() - 1 || !w.isChunkLoaded(bx >> 4, bz >> 4)) {
                        continue;
                     }
                     if (Math.hypot(ml.getX() - (bx + 0.5), ml.getZ() - (bz + 0.5)) > 1.85) {
                        continue;
                     }
                     Block b = w.getBlockAt(bx, by, bz);
                     boolean abaixoSolido = dy == 0
                        ? b.getRelative(BlockFace.DOWN).getType().isSolid()
                        : b.getRelative(BlockFace.DOWN).isPassable() && b.getRelative(BlockFace.DOWN, 2).getType().isSolid();
                     if (!ehBlocoPassagemAutomatica(b.getType(), abaixoSolido)) {
                        continue;
                     }
                     if (Evolucao.dentroDeCasaPrivada(r, bx, bz)) {
                        continue;
                     }
                     if (!(b.getBlockData() instanceof Openable op)) {
                        continue;
                     }
                     String chave = mundoReino + ":" + bx + "," + by + "," + bz;
                     PortasRaciais.AberturaBloco existente = this.abertasAutoBlocos.get(chave);
                     if (existente != null) {
                        existente.fecharApos = agora + FECHAMENTO_AUTO_MS;
                     } else if (deveAbrirAutomaticamente(op.isOpen(), false, tocadasNesteTique.contains("B:" + chave))) {
                        tocadasNesteTique.add("B:" + chave);
                        op.setOpen(true);
                        b.setBlockData(op, true);
                        Sound som = b.getType().name().endsWith("_FENCE_GATE") ? Sound.BLOCK_FENCE_GATE_OPEN : Sound.BLOCK_WOODEN_TRAPDOOR_OPEN;
                        w.playSound(b.getLocation().add(0.5, 0.5, 0.5), som, 0.65F, 1.0F);
                        this.abertasAutoBlocos.put(chave, new PortasRaciais.AberturaBloco(b.getLocation(), agora + FECHAMENTO_AUTO_MS));
                     }
                  }
               }
            }
         }
      }

      // 3. Fechamento automático de portas raciais
      Iterator<Entry<String, Long>> itR = this.abertasAutoRaciais.entrySet().iterator();
      while (itR.hasNext()) {
         Entry<String, Long> en = itR.next();
         PortasRaciais.PortaInstancia po = this.portas.get(en.getKey());
         if (po == null || !po.aberta) {
            itR.remove();
            continue;
         }
         PortasRaciais.AcaoFechamento acao = decidirFechamentoAutomatico(agora, en.getValue(), this.alguemNoVaoRacial(po));
         if (acao == PortasRaciais.AcaoFechamento.ADIAR) {
            en.setValue(agora + ADIAR_FECHAMENTO_MS);
         } else if (acao == PortasRaciais.AcaoFechamento.FECHAR) {
            this.definirEstadoAutomatico(po, false);
            itR.remove();
         }
      }

      // 4. Fechamento automático de portões de cerca e alçapões
      Iterator<Entry<String, PortasRaciais.AberturaBloco>> itB = this.abertasAutoBlocos.entrySet().iterator();
      while (itB.hasNext()) {
         Entry<String, PortasRaciais.AberturaBloco> en = itB.next();
         PortasRaciais.AberturaBloco ab = en.getValue();
         if (ab.local.getWorld() == null || !ab.local.getWorld().isChunkLoaded(ab.local.getBlockX() >> 4, ab.local.getBlockZ() >> 4)) {
            itB.remove();
            continue;
         }
         BlockData bd = ab.local.getBlock().getBlockData();
         if (!(bd instanceof Openable op) || !op.isOpen()) {
            itB.remove();
            continue;
         }
         PortasRaciais.AcaoFechamento acao = decidirFechamentoAutomatico(agora, ab.fecharApos, this.alguemNoBloco(ab.local));
         if (acao == PortasRaciais.AcaoFechamento.ADIAR) {
            ab.fecharApos = agora + ADIAR_FECHAMENTO_MS;
         } else if (acao == PortasRaciais.AcaoFechamento.FECHAR) {
            this.fecharBlocoAutomatico(ab.local);
            itB.remove();
         }
      }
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
      this.abertasAutoRaciais.remove(po.id);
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
      this.abertasAutoRaciais.remove(po.id);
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

   public static enum AcaoFechamento {
      AGUARDAR,
      ADIAR,
      FECHAR;
   }

   private static final class AberturaBloco {
      final Location local;
      long fecharApos;

      AberturaBloco(Location local, long fecharApos) {
         this.local = local;
         this.fecharApos = fecharApos;
      }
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
