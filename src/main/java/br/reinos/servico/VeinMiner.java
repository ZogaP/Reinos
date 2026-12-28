package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Raca;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.persistence.PersistentDataType;

final class VeinMiner implements Listener {
   private static final String CONFIG = "utilidades.veinminer-homologacao.";
   private static final double DISTANCIA_ORIGEM_QUADRADA = 36;

   private final ReinosPlugin plugin;
   private final Predicate<Player> habilitado;
   private final NamespacedKey raridade;
   private final LinkedHashMap<UUID, Extracao> fila = new LinkedHashMap<>();
   private final List<Item> drops = new ArrayList<>();
   private Block quebrando;

   VeinMiner(ReinosPlugin plugin, Predicate<Player> habilitado) {
      this.plugin = plugin;
      this.habilitado = habilitado;
      this.raridade = new NamespacedKey(plugin, "veinminer_raridade");
      Bukkit.getPluginManager().registerEvents(this, plugin);
      Bukkit.getScheduler().runTaskTimer(plugin, this::tique, 1L, 1L);
   }

   @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
   public void iniciar(BlockBreakEvent evento) {
      Player jogador = evento.getPlayer();
      Block bloco = evento.getBlock();
      ItemStack ferramenta = jogador.getInventory().getItemInMainHand();
      if (!evento.isDropItems() || jogador.getGameMode() != GameMode.SURVIVAL || jogador.isSneaking()
         || !this.habilitado.test(jogador) || this.fila.containsKey(jogador.getUniqueId())
         || !ehMinerio(bloco.getType()) || !Tag.ITEMS_PICKAXES.isTagged(ferramenta.getType())
         || !bloco.isPreferredTool(ferramenta) || !this.permitido(jogador, bloco)) {
         return;
      }

      // A picareta racial com 3×3 mantém a prioridade também nos eventos que ela própria dispara.
      if (this.plugin.armas != null && this.plugin.armas.raca(ferramenta) == Raca.ANAO && this.plugin.armas.nivel(ferramenta) >= 3) {
         return;
      }

      Perfil perfil = this.perfil(ferramenta);
      int blocos = this.limite(perfil.chave + ".blocos", perfil.blocos, 1, 128);
      int raio = this.limite(perfil.chave + ".raio", perfil.raio, 1, 24);
      if (blocos > 1) {
         this.fila.put(jogador.getUniqueId(), new Extracao(jogador, bloco, ferramenta, blocos, raio));
      }
   }

   private Perfil perfil(ItemStack ferramenta) {
      String valor = ferramenta.getPersistentDataContainer().get(this.raridade, PersistentDataType.STRING);
      if (valor != null) {
         String nome = valor.trim().toLowerCase(Locale.ROOT);
         for (Perfil perfil : Perfil.values()) {
            if (perfil.personalizado && perfil.chave.equals(nome)) {
               return perfil;
            }
         }
      }
      return ferramenta.getType() == Material.NETHERITE_PICKAXE ? Perfil.NETHERITE : Perfil.VANILLA;
   }

   private int limite(String chave, int padrao, int minimo, int maximo) {
      return Math.clamp(this.plugin.getConfig().getInt(CONFIG + chave, padrao), minimo, maximo);
   }

   private static boolean ehMinerio(Material material) {
      return material.name().endsWith("_ORE") || material == Material.ANCIENT_DEBRIS;
   }

   private static String familia(Material material) {
      return material.name().replace("DEEPSLATE_", "");
   }

   private boolean permitido(Player jogador, Block bloco) {
      Location local = bloco.getLocation();
      if (this.plugin.bloqueadoNoSpawn(jogador, local)
         || this.plugin.trabalho != null && this.plugin.trabalho.colocadoPorJogador(bloco)) {
         return false;
      }
      return jogador.hasPermission("reinos.admin.territorio") || this.plugin.reinos.temAcesso(jogador.getUniqueId(),
         this.plugin.reinos.reinoEm(bloco.getWorld().getName(), bloco.getX(), bloco.getZ()));
   }

   private void tique() {
      if (this.fila.isEmpty()) {
         return;
      }

      int orcamento = this.limite("passos-por-tick", 8, 1, 32);
      while (orcamento-- > 0 && !this.fila.isEmpty()) {
         var vez = this.fila.firstEntry();
         Extracao extracao = vez.getValue();
         boolean continuar = false;
         try {
            continuar = this.passo(extracao);
         } finally {
            if (this.fila.remove(vez.getKey(), extracao) && continuar) {
               this.fila.put(vez.getKey(), extracao);
            }
         }
      }
   }

   private boolean passo(Extracao extracao) {
      Player jogador = extracao.jogador;
      Block origem = extracao.origem;
      if (!jogador.isOnline() || jogador.isDead() || jogador.isSneaking()
         || jogador.getGameMode() != GameMode.SURVIVAL || !this.habilitado.test(jogador)
         || !jogador.getWorld().equals(origem.getWorld()) || !Posicao.de(origem).carregado(origem.getWorld())
         || jogador.getLocation().distanceSquared(extracao.destino) > DISTANCIA_ORIGEM_QUADRADA
         || jogador.getInventory().getHeldItemSlot() != extracao.slot) {
         return false;
      }

      ItemStack ferramenta = jogador.getInventory().getItemInMainHand();
      ItemStack atual = extracao.confirmada ? ferramenta : semDano(ferramenta);
      if (!extracao.ferramenta.equals(atual)) {
         return false;
      }

      if (!extracao.confirmada) {
         // O evento raiz precede a remoção e o desgaste vanilla do bloco inicial.
         if (!origem.getType().isAir()) {
            return false;
         }
         extracao.confirmada = true;
         extracao.ferramenta = ferramenta.clone();
         extracao.expandir(origem);
         return !extracao.pendentes.isEmpty();
      }

      Posicao posicao = extracao.pendentes.removeFirst();
      World mundo = origem.getWorld();
      if (posicao.carregado(mundo)) {
         Block alvo = mundo.getBlockAt(posicao.x, posicao.y, posicao.z);
         if (extracao.familia.equals(familia(alvo.getType())) && alvo.isPreferredTool(ferramenta)
            && this.permitido(jogador, alvo) && this.quebrar(alvo, ferramenta, extracao.destino)) {
            jogador.damageItemStack(EquipmentSlot.HAND, 1);
            ItemStack depois = jogador.getInventory().getItemInMainHand();
            if (depois.isEmpty() || !semDano(extracao.ferramenta).equals(semDano(depois))) {
               return false;
            }
            extracao.ferramenta = depois.clone();
            if (--extracao.restantes == 0) {
               return false;
            }
            extracao.expandir(alvo);
         }
      }

      return !extracao.pendentes.isEmpty();
   }

   private boolean quebrar(Block alvo, ItemStack ferramenta, Location destino) {
      this.quebrando = alvo;
      try {
         // A rotina Paper aplica loot e XP vanilla, sem repetir eventos de progressão do bloco inicial.
         if (!alvo.breakNaturally(ferramenta, false, true)) {
            return false;
         }
         for (Item item : this.drops) {
            item.teleport(destino);
         }
         return true;
      } finally {
         this.quebrando = null;
         this.drops.clear();
      }
   }

   @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
   public void recolherDrop(ItemSpawnEvent evento) {
      if (this.quebrando != null && this.quebrando.equals(evento.getLocation().getBlock())) {
         this.drops.add(evento.getEntity());
      }
   }

   void cancelar(Player jogador) {
      this.fila.remove(jogador.getUniqueId());
   }

   @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
   public void trocarSlot(PlayerItemHeldEvent evento) {
      this.cancelar(evento.getPlayer());
   }

   @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
   public void trocarMao(PlayerSwapHandItemsEvent evento) {
      this.cancelar(evento.getPlayer());
   }

   @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
   public void soltarItem(PlayerDropItemEvent evento) {
      this.cancelar(evento.getPlayer());
   }

   @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
   public void teleporte(PlayerTeleportEvent evento) {
      this.cancelar(evento.getPlayer());
   }

   @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
   public void inventario(InventoryClickEvent evento) {
      if (evento.getWhoClicked() instanceof Player jogador) {
         this.cancelar(jogador);
      }
   }

   private static ItemStack semDano(ItemStack item) {
      ItemStack copia = item.clone();
      if (!copia.isEmpty() && copia.getItemMeta() instanceof Damageable meta && meta.hasDamage()) {
         meta.resetDamage();
         copia.setItemMeta(meta);
      }
      return copia;
   }

   private enum Perfil {
      VANILLA("vanilla", 64, 12, false),
      NETHERITE("netherite", 80, 14, false),
      COMUM("comum", 80, 14, true),
      INCOMUM("incomum", 96, 16, true),
      RARO("raro", 112, 18, true),
      EPICO("epico", 128, 20, true),
      LENDARIO("lendario", 128, 24, true);

      private final String chave;
      private final int blocos;
      private final int raio;
      private final boolean personalizado;

      Perfil(String chave, int blocos, int raio, boolean personalizado) {
         this.chave = chave;
         this.blocos = blocos;
         this.raio = raio;
         this.personalizado = personalizado;
      }
   }

   private record Posicao(int x, int y, int z) {
      static Posicao de(Block b) {
         return new Posicao(b.getX(), b.getY(), b.getZ());
      }

      boolean carregado(World mundo) {
         return this.y >= mundo.getMinHeight() && this.y < mundo.getMaxHeight()
            && mundo.isChunkLoaded(this.x >> 4, this.z >> 4);
      }
   }

   private static final class Extracao {
      private final Player jogador;
      private final Block origem;
      private final Location destino;
      private final String familia;
      private final int slot;
      private final int raioQuadrado;
      private final ArrayDeque<Posicao> pendentes = new ArrayDeque<>();
      private final Set<Posicao> visitadas = new HashSet<>();
      private ItemStack ferramenta;
      private int restantes;
      private boolean confirmada;

      Extracao(Player jogador, Block origem, ItemStack ferramenta, int blocos, int raio) {
         this.jogador = jogador;
         this.origem = origem;
         this.destino = origem.getLocation().add(0.5, 0.5, 0.5);
         this.familia = familia(origem.getType());
         this.slot = jogador.getInventory().getHeldItemSlot();
         this.ferramenta = semDano(ferramenta);
         this.restantes = blocos - 1;
         this.raioQuadrado = raio * raio;
         this.visitadas.add(Posicao.de(origem));
      }

      void expandir(Block bloco) {
         World mundo = bloco.getWorld();
         for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
               for (int z = -1; z <= 1; z++) {
                  Posicao vizinho = new Posicao(bloco.getX() + x, bloco.getY() + y, bloco.getZ() + z);
                  int dx = vizinho.x - this.origem.getX();
                  int dy = vizinho.y - this.origem.getY();
                  int dz = vizinho.z - this.origem.getZ();
                  if (dx * dx + dy * dy + dz * dz <= this.raioQuadrado && vizinho.carregado(mundo)
                     && this.visitadas.add(vizinho) && this.familia.equals(familia(mundo.getBlockAt(vizinho.x, vizinho.y, vizinho.z).getType()))) {
                     this.pendentes.addLast(vizinho);
                  }
               }
            }
         }
      }
   }
}
