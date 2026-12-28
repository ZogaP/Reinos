import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import br.reinos.servico.Utilidades;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

/** Usa jogadores simulados com blocos, entidades, loot e desgaste reais do Paper. */
public final class VeinMinerHomologacao extends JavaPlugin {
   private static final int Y = 140;
   private static final int Z = 96;
   private ReinosPlugin plugin;
   private World mundo;
   private Object veio;
   private Method iniciar;
   private Map<?, ?> fila;
   private final List<Minerador> jogadores = new ArrayList<>();
   private int removidos;

   @Override public void onEnable() {
      Bukkit.getScheduler().runTaskLater(this, () -> this.verificar(this::preparar), 15L);
   }

   private void preparar() throws Exception {
      this.plugin = JavaPlugin.getPlugin(ReinosPlugin.class);
      this.mundo = Bukkit.getWorlds().getFirst();
      var campo = Utilidades.class.getDeclaredField("veinMiner");
      campo.setAccessible(true);
      this.veio = campo.get(this.plugin.utilidades);
      this.iniciar = this.veio.getClass().getMethod("iniciar", BlockBreakEvent.class);
      this.iniciar.setAccessible(true);
      var campoFila = this.veio.getClass().getDeclaredField("fila");
      campoFila.setAccessible(true);
      this.fila = (Map<?, ?>)campoFila.get(this.veio);

      this.plugin.getConfig().set("utilidades.veinminer", true);
      this.plugin.getConfig().set("utilidades.veinminer-homologacao.passos-por-tick", 3);
      for (int x = 1024; x < 1120; x += 16) {
         this.mundo.getChunkAt(x >> 4, Z >> 4).addPluginChunkTicket(this);
      }

      for (int i = 0; i < 4; i++) {
         int x = 1028 + i * 24;
         this.linha(x, Z, 15, Material.DIAMOND_ORE);
         ItemStack ferramenta = new ItemStack(Material.DIAMOND_PICKAXE);
         ferramenta.addEnchantment(Enchantment.SILK_TOUCH, 1);
         if (i == 1) {
            ferramenta.editPersistentDataContainer(pdc -> pdc.set(new NamespacedKey(this.plugin, "veinminer_raridade"),
               PersistentDataType.STRING, "lendario"));
         }
         this.jogadores.add(this.jogador(x, Z, ferramenta));
         this.ativar(this.jogadores.getLast(), this.bloco(x, Z));
      }
      exigir(this.fila.size() == 4, "quatro trabalhos simultâneos não foram aceitos");
      Bukkit.getScheduler().runTaskTimer(this, tarefa -> this.verificar(() -> {
         int minerados = 0;
         for (Minerador jogador : this.jogadores) {
            for (int dx = 1; dx < 15; dx++) {
               if (this.bloco(jogador.x + dx, Z).getType().isAir()) minerados++;
            }
         }
         exigir(minerados - this.removidos <= 3, "orçamento global excedido");
         this.removidos = minerados;
         if (this.fila.isEmpty()) {
            tarefa.cancel();
            this.validarResultado();
            this.casosLimite();
         }
      }), 1L, 1L);
   }

   private void validarResultado() {
      exigir(this.removidos == 50, "contagem por raio divergente: " + this.removidos);
      for (int i = 0; i < this.jogadores.size(); i++) {
         Minerador jogador = this.jogadores.get(i);
         int esperado = i == 1 ? 14 : 12;
         ItemStack ferramenta = jogador.suporte.getEquipment().getItemInMainHand();
         exigir(((Damageable)ferramenta.getItemMeta()).getDamage() == esperado, "desgaste por bloco divergente");
         int drops = this.mundo.getNearbyEntitiesByType(Item.class, new Location(this.mundo, jogador.x + 0.5, Y + 0.5, Z + 0.5),
            2, 10, 2).stream().filter(item -> item.getItemStack().getType() == Material.DIAMOND_ORE)
            .mapToInt(item -> item.getItemStack().getAmount()).sum();
         exigir(drops == esperado, "Silk Touch ou ímã divergente: " + drops + "/" + esperado);
      }
      getLogger().info("VEIN_PASS jogadoresSimulados=4 extras=50 tetoPorTick=3 SilkTouch desgaste e ímã");
   }

   private void casosLimite() throws Exception {
      Minerador jogador = this.jogadores.getFirst();
      int x = jogador.x;
      this.linha(x, Z, 5, Material.COAL_ORE);
      this.ativar(jogador, this.bloco(x, Z));
      Dados.Reino dono = new Dados.Reino("teste-vein", "Território da sonda");
      dono.dono = UUID.randomUUID();
      dono.nivel = 1;
      dono.x = x + 1;
      dono.y = Y;
      dono.z = Z;
      dono.mundo = this.mundo.getName();
      this.plugin.armazem.reinos.put(dono.id, dono);

      Bukkit.getScheduler().runTaskLater(this, () -> this.verificar(() -> {
         exigir(this.fila.isEmpty() && this.bloco(x + 1, Z).getType() == Material.COAL_ORE, "proteção territorial violada");
         this.plugin.armazem.reinos.remove(dono.id);
         this.linha(x, Z, 5, Material.COAL_ORE);
         this.ativar(jogador, this.bloco(x, Z));
         var trocar = this.veio.getClass().getMethod("trocarSlot", PlayerItemHeldEvent.class);
         trocar.setAccessible(true);
         trocar.invoke(this.veio, new PlayerItemHeldEvent(jogador.player, 0, 1));
         exigir(this.fila.isEmpty(), "troca de slot não cancelou");

         this.linha(x, Z, 5, Material.COAL_ORE);
         this.plugin.getConfig().set("utilidades.veinminer", false);
         this.ativar(jogador, this.bloco(x, Z));
         exigir(this.fila.isEmpty(), "flag permitiu nova operação");
         this.plugin.getConfig().set("utilidades.veinminer", true);

         this.linha(x, Z, 5, Material.COAL_ORE);
         jogador.suporte.getEquipment().setItemInMainHand(this.plugin.armas.criar(Raca.ANAO, 3));
         this.ativar(jogador, this.bloco(x, Z));
         exigir(this.fila.isEmpty(), "equipamento anão 3×3 acumulou VeinMiner");

         this.plugin.getConfig().set("utilidades.escavar", true);
         jogador.suporte.getPersistentDataContainer().set(new NamespacedKey(this.plugin, "escavar_ativo"), PersistentDataType.BYTE, (byte)1);
         jogador.suporte.getEquipment().setItemInMainHand(new ItemStack(Material.IRON_SHOVEL));
         Block terra = this.bloco(x, Z);
         terra.setType(Material.GRASS_BLOCK, false);
         ItemStack pa = new ItemStack(Material.IRON_SHOVEL);
         PlayerInteractEvent direito = new PlayerInteractEvent(jogador.player, Action.RIGHT_CLICK_BLOCK, pa, terra, BlockFace.UP, EquipmentSlot.HAND);
         this.plugin.utilidades.marcarComGraveto(direito);
         exigir(direito.useInteractedBlock() != Event.Result.DENY, "a escavação interceptou o caminho da pá");
         getLogger().info("VEIN_PASS território, slot, flag, ferramenta racial e pá");
         this.fronteira();
      }), 8L);
   }

   private void fronteira() throws Exception {
      var borda = java.util.Arrays.stream(this.mundo.getLoadedChunks())
         .filter(chunk -> chunk.getX() >= 64 && !this.mundo.isChunkLoaded(chunk.getX() + 1, chunk.getZ()))
         .findFirst().orElseThrow(() -> new IllegalStateException("a fixture precisa de uma fronteira de chunks"));
      int cx = borda.getX() + 1;
      int cz = borda.getZ();
      int x = (cx << 4) - 1;
      int z = (cz << 4) + 8;
      this.linha(x - 1, z, 2, Material.COAL_ORE);
      exigir(!this.mundo.isChunkLoaded(cx, cz), "a fixture carregou o chunk vizinho");
      Minerador jogador = this.jogador(x - 1, z, new ItemStack(Material.DIAMOND_PICKAXE));
      this.ativar(jogador, this.bloco(x - 1, z));
      Bukkit.getScheduler().runTaskLater(this, () -> this.verificar(() -> {
         exigir(this.fila.isEmpty() && this.bloco(x, z).getType().isAir()
            && !this.mundo.isChunkLoaded(cx, cz), "extração não respeitou chunk descarregado");
         getLogger().info("VEIN_PASS chunk vizinho continuou descarregado");
         this.tetoDeBlocos();
      }), 8L);
   }

   private void tetoDeBlocos() throws Exception {
      int x = 1040;
      int z = Z + 8;
      List<Block> jazida = new ArrayList<>();
      for (int dx = -4; dx <= 4; dx++) {
         for (int dz = -4; dz <= 4; dz++) {
            Block bloco = this.bloco(x + dx, z + dz);
            bloco.setType(Material.COAL_ORE, false);
            jazida.add(bloco);
         }
      }

      ItemStack ferramenta = new ItemStack(Material.DIAMOND_PICKAXE);
      ferramenta.editMeta(meta -> meta.setUnbreakable(true));
      Minerador jogador = this.jogador(x, z, ferramenta);
      this.ativar(jogador, this.bloco(x, z));
      this.plugin.getConfig().set("utilidades.veinminer-homologacao.passos-por-tick", 8);
      Bukkit.getScheduler().runTaskLater(this, () -> this.verificar(() -> {
         long removidos = jazida.stream().filter(bloco -> bloco.getType().isAir()).count();
         exigir(this.fila.isEmpty() && removidos == 64 && jogador.suporte.getEquipment().getItemInMainHand().equals(ferramenta),
            "limite de blocos ou ferramenta inquebrável divergentes: " + removidos);
         getLogger().info("VEIN_PASS limite=64 inclui bloco inicial e ferramenta inquebrável preservada");
         this.encantamentos();
      }), 30L);
   }

   private void encantamentos() throws Exception {
      int x = 1045;
      int z = Z + 7;
      List<Block> jazida = new ArrayList<>();
      for (int dx = -3; dx <= 3; dx++) {
         for (int dz = -3; dz <= 3; dz++) {
            Block bloco = this.bloco(x + dx, z + dz);
            bloco.getRelative(BlockFace.DOWN).setType(Material.STONE, false);
            bloco.setType(Material.DIAMOND_ORE, false);
            jazida.add(bloco);
         }
      }
      ItemStack ferramenta = new ItemStack(Material.DIAMOND_PICKAXE);
      ferramenta.addEnchantment(Enchantment.FORTUNE, 3);
      ferramenta.addEnchantment(Enchantment.UNBREAKING, 3);
      Minerador jogador = this.jogador(x, z, ferramenta);
      this.ativar(jogador, this.bloco(x, z));
      Bukkit.getScheduler().runTaskLater(this, () -> this.verificar(() -> {
         Location local = new Location(this.mundo, x + 0.5, Y + 0.5, z + 0.5);
         int diamantes = this.mundo.getNearbyEntitiesByType(Item.class, local, 3, 10, 3).stream()
            .filter(item -> item.getItemStack().getType() == Material.DIAMOND).mapToInt(item -> item.getItemStack().getAmount()).sum();
         int xp = this.mundo.getNearbyEntitiesByType(ExperienceOrb.class, local, 8, 12, 8).stream()
            .mapToInt(ExperienceOrb::getExperience).sum();
         int dano = ((Damageable)jogador.suporte.getEquipment().getItemInMainHand().getItemMeta()).getDamage();
         exigir(this.fila.isEmpty() && jazida.stream().allMatch(b -> b.getType().isAir())
            && diamantes > 48 && dano > 0 && dano < 48 && xp > 0,
            "Fortune, Unbreaking ou XP divergente: diamantes=" + diamantes + " dano=" + dano + " xp=" + xp);
         getLogger().info("VEIN_PASS Fortune III diamantes=" + diamantes + " Unbreaking III desgaste=" + dano + " XP em orbes=" + xp);
         this.interromper(false);
      }), 30L);
   }

   private void interromper(boolean desconectar) throws Exception {
      int x = 1054;
      int z = Z + 10;
      this.linha(x, z, 10, Material.COAL_ORE);
      this.plugin.getConfig().set("utilidades.veinminer-homologacao.passos-por-tick", 1);
      Minerador jogador = this.jogador(x, z, new ItemStack(Material.DIAMOND_PICKAXE));
      this.ativar(jogador, this.bloco(x, z));
      Bukkit.getScheduler().runTaskLater(this, () -> this.verificar(() -> {
         exigir(this.fila.size() == 1 && this.bloco(x + 1, z).getType().isAir(), "a extração ainda não iniciou");
         if (desconectar) {
            jogador.online[0] = false;
         } else {
            jogador.suporte.getEquipment().setItemInMainHand(new ItemStack(Material.IRON_PICKAXE));
         }
         Bukkit.getScheduler().runTaskLater(this, () -> this.verificar(() -> {
            exigir(this.fila.isEmpty() && this.bloco(x + 7, z).getType() == Material.COAL_ORE,
               "mudança no jogador não interrompeu a extração em curso");
            if (desconectar) {
               getLogger().info("VEIN_PASS troca de ferramenta e desconexão simulada durante extração");
               Bukkit.shutdown();
            } else {
               this.interromper(true);
            }
         }), 5L);
      }), 4L);
   }

   private void linha(int x, int z, int quantidade, Material material) {
      for (int dx = 0; dx < quantidade; dx++) this.bloco(x + dx, z).setType(material, false);
   }

   private Block bloco(int x, int z) {
      return this.mundo.getBlockAt(x, Y, z);
   }

   private void ativar(Minerador jogador, Block bloco) throws Exception {
      this.iniciar.invoke(this.veio, new BlockBreakEvent(bloco, jogador.player));
      bloco.setType(Material.AIR, false);
   }

   private Minerador jogador(int x, int z, ItemStack ferramenta) {
      Location local = new Location(this.mundo, x + 0.5, Y + 0.5, z + 0.5);
      ArmorStand suporte = this.mundo.spawn(local.clone().add(0, 0, 3), ArmorStand.class, entidade -> {
         entidade.setInvisible(true);
         entidade.setGravity(false);
         entidade.setPersistent(false);
         entidade.getEquipment().setItemInMainHand(ferramenta);
      });
      suporte.getPersistentDataContainer().set(new NamespacedKey(this.plugin, "veinminer_ativo"), PersistentDataType.BYTE, (byte)1);
      UUID id = UUID.randomUUID();
      boolean[] online = {true};
      PlayerInventory inventario = (PlayerInventory)Proxy.newProxyInstance(PlayerInventory.class.getClassLoader(),
         new Class<?>[]{PlayerInventory.class}, (obj, metodo, args) -> switch (metodo.getName()) {
            case "getHeldItemSlot" -> 0;
            case "getItemInMainHand" -> suporte.getEquipment().getItemInMainHand();
            default -> throw new UnsupportedOperationException(metodo.getName());
         });
      Player jogador = (Player)Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
         (obj, metodo, args) -> switch (metodo.getName()) {
            case "getGameMode" -> GameMode.SURVIVAL;
            case "getInventory" -> inventario;
            case "getUniqueId" -> id;
            case "getPersistentDataContainer" -> suporte.getPersistentDataContainer();
            case "isOnline" -> online[0];
            case "isDead", "isSneaking", "isOp", "hasPermission" -> false;
            case "getWorld" -> this.mundo;
            case "getLocation" -> local.clone();
            case "damageItemStack" -> {
               suporte.damageItemStack((EquipmentSlot)args[0], (Integer)args[1]);
               yield null;
            }
            default -> throw new UnsupportedOperationException(metodo.getName());
         });
      return new Minerador(jogador, suporte, x, online);
   }

   private static void exigir(boolean condicao, String problema) {
      if (!condicao) throw new IllegalStateException(problema);
   }

   private void verificar(Tarefa tarefa) {
      try {
         tarefa.rodar();
      } catch (Throwable erro) {
         getLogger().log(java.util.logging.Level.SEVERE, "VEIN_FAIL", erro);
         Bukkit.shutdown();
      }
   }

   @FunctionalInterface private interface Tarefa {
      void rodar() throws Exception;
   }

   private record Minerador(Player player, ArmorStand suporte, int x, boolean[] online) {
   }
}
