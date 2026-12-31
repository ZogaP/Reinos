package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import java.util.List;
import java.util.Objects;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Bee;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Cow;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Goat;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Llama;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Rabbit;
import org.bukkit.entity.Sheep;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.Wither;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.hanging.HangingBreakEvent;
import org.bukkit.event.hanging.HangingBreakEvent.RemoveCause;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.persistence.PersistentDataType;

public final class ProtecaoTerritorio implements Listener {
   private static final NamespacedKey CRIATURA_MUNDO = Objects.requireNonNull(NamespacedKey.fromString("reinosmundo:tipo"));
   private final ReinosPlugin p;

   public ProtecaoTerritorio(ReinosPlugin p) {
      this.p = p;
   }

   private Dados.Reino dono(Location l) {
      return this.p.reinos.reinoEm(l.getWorld().getName(), l.getBlockX(), l.getBlockZ());
   }

   private boolean pode(Player pl, Location l) {
      if (pl.hasPermission("reinos.admin.territorio")) {
         return true;
      } else {
         return this.p.noSpawnProtegido(l) ? false : this.p.reinos.temAcesso(pl.getUniqueId(), this.dono(l));
      }
   }

   private boolean areaProtegida(Location l) {
      return this.p.noSpawnProtegido(l) || this.dono(l) != null;
   }

   private boolean ligado(String chave) {
      return this.p.getConfig().getBoolean("protecao." + chave, true);
   }

   private static void avisar(Player pl, String msg) {
      BarraAcao.enviar(pl, Component.text(msg, NamedTextColor.RED));
   }

   static Player responsavel(Entity e) {
      if (e instanceof Player pl) {
         return pl;
      } else if (e instanceof Projectile pr) {
         return pr.getShooter() instanceof Player pl ? pl : null;
      } else if (!(e instanceof TNTPrimed t)) {
         return null;
      } else {
         Entity s = t.getSource();
         return s != null && s != e ? responsavel(s) : null;
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void explosao(EntityExplodeEvent e) {
      if (this.ligado("explosoes")) {
         this.filtrar(e.blockList(), responsavel(e.getEntity()));
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void explosaoBloco(BlockExplodeEvent e) {
      if (this.ligado("explosoes")) {
         this.filtrar(e.blockList(), null);
      }
   }

   private void filtrar(List<Block> blocos, Player quem) {
      blocos.removeIf(b -> {
         Location l = b.getLocation();
         return !this.areaProtegida(l) ? false : quem == null || !this.pode(quem, l);
      });
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void mobMexe(EntityChangeBlockEvent e) {
      if (this.ligado("explosoes")) {
         if (e.getEntity() instanceof Monster || e.getEntity() instanceof Wither || e.getEntity() instanceof EnderDragon) {
            if (this.areaProtegida(e.getBlock().getLocation())) {
               e.setCancelled(true);
            }
         }
      }
   }

   @EventHandler(
      priority = EventPriority.LOW,
      ignoreCancelled = true
   )
   public void despejar(PlayerBucketEmptyEvent e) {
      if (this.ligado("baldes") && !this.pode(e.getPlayer(), e.getBlock().getLocation())) {
         e.setCancelled(true);
         avisar(e.getPlayer(), "Território de outro reino: o balde não pode ser usado aqui.");
      }
   }

   @EventHandler(
      priority = EventPriority.LOW,
      ignoreCancelled = true
   )
   public void encher(PlayerBucketFillEvent e) {
      if (this.ligado("baldes") && !this.pode(e.getPlayer(), e.getBlock().getLocation())) {
         e.setCancelled(true);
         avisar(e.getPlayer(), "Território de outro reino: o balde não pode ser usado aqui.");
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void acender(BlockIgniteEvent e) {
      if (this.ligado("fogo")) {
         Location l = e.getBlock().getLocation();
         Player quem = e.getPlayer() != null ? e.getPlayer() : (e.getIgnitingEntity() == null ? null : responsavel(e.getIgnitingEntity()));
         if (quem != null) {
            if (!this.pode(quem, l)) {
               e.setCancelled(true);
               avisar(quem, "Território de outro reino: não dá para pôr fogo aqui.");
            }
         } else {
            switch (e.getCause()) {
               case SPREAD:
               case LAVA:
               case LIGHTNING:
               case FIREBALL:
                  if (this.areaProtegida(l)) {
                     e.setCancelled(true);
                  }
            }
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void queimar(BlockBurnEvent e) {
      if (this.ligado("fogo") && this.areaProtegida(e.getBlock().getLocation())) {
         e.setCancelled(true);
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void empurrar(BlockPistonExtendEvent e) {
      if (this.ligado("pistoes") && this.cruzaFronteira(e.getBlock(), e.getBlocks(), e.getDirection())) {
         e.setCancelled(true);
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void puxar(BlockPistonRetractEvent e) {
      if (this.ligado("pistoes") && this.cruzaFronteira(e.getBlock(), e.getBlocks(), e.getDirection())) {
         e.setCancelled(true);
      }
   }

   private boolean cruzaFronteira(Block pistao, List<Block> movidos, BlockFace dir) {
      Dados.Reino aqui = this.dono(pistao.getLocation());
      boolean spawnAqui = this.p.noSpawnProtegido(pistao.getLocation());
      Block cabeca = pistao.getRelative(dir);
      if (this.dono(cabeca.getLocation()) == aqui && this.p.noSpawnProtegido(cabeca.getLocation()) == spawnAqui) {
         for (Block b : movidos) {
            if (this.dono(b.getLocation()) != aqui
               || this.dono(b.getRelative(dir).getLocation()) != aqui
               || this.p.noSpawnProtegido(b.getLocation()) != spawnAqui
               || this.p.noSpawnProtegido(b.getRelative(dir).getLocation()) != spawnAqui) {
               return true;
            }
         }

         return false;
      } else {
         return true;
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void arrancar(HangingBreakByEntityEvent e) {
      if (this.ligado("entidades")) {
         Player quem = e.getRemover() == null ? null : responsavel(e.getRemover());
         if (quem != null && !this.pode(quem, e.getEntity().getLocation())) {
            e.setCancelled(true);
            avisar(quem, "Território de outro reino.");
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void arrancarExplosao(HangingBreakEvent e) {
      if (this.ligado("explosoes") && e.getCause() == RemoveCause.EXPLOSION && this.areaProtegida(e.getEntity().getLocation())) {
         e.setCancelled(true);
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void mexerEntidade(PlayerInteractEntityEvent e) {
      if (this.ligado("entidades")) {
         Entity alvo = e.getRightClicked();
         if (alvo instanceof ItemFrame || alvo instanceof ArmorStand) {
            if (!this.pode(e.getPlayer(), alvo.getLocation())) {
               e.setCancelled(true);
               avisar(e.getPlayer(), "Território de outro reino.");
            }
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void suporte(PlayerArmorStandManipulateEvent e) {
      if (this.ligado("entidades") && !this.pode(e.getPlayer(), e.getRightClicked().getLocation())) {
         e.setCancelled(true);
         avisar(e.getPlayer(), "Território de outro reino.");
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void ferir(EntityDamageByEntityEvent e) {
      if (this.ligado("entidades") && protegida(e.getEntity())) {
         Player quem = responsavel(e.getDamager());
         if (quem != null && !this.pode(quem, e.getEntity().getLocation())) {
            e.setCancelled(true);
            avisar(quem, "Território de outro reino.");
         }
      }
   }

   static boolean protegida(Entity e) {
      if (!(e instanceof ItemFrame) && !(e instanceof ArmorStand)) {
         if (e.getPersistentDataContainer().has(CRIATURA_MUNDO, PersistentDataType.STRING)) {
            return false;
         } else {
            return e instanceof Tameable t && t.isTamed()
               ? true
               : e instanceof Cow
                  || e instanceof Sheep
                  || e instanceof Pig
                  || e instanceof Chicken
                  || e instanceof Goat
                  || e instanceof Rabbit
                  || e instanceof Bee
                  || e instanceof Llama;
         }
      } else {
         return true;
      }
   }
}
