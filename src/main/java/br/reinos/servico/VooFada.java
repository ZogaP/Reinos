package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public final class VooFada implements Listener {
   private static final float VELOCIDADE_VOO = 0.06F;
   private final ReinosPlugin p;
   private final Map<UUID, Float> voando = new HashMap<>();
   private final Set<UUID> comPermissao = new HashSet<>();
   private final Map<UUID, Long> ultimoAviso = new HashMap<>();

   public VooFada(ReinosPlugin p) {
      this.p = p;
   }

   public boolean voando(Player pl) {
      return pl != null && !this.criativo(pl) ? this.voando.containsKey(pl.getUniqueId()) && pl.isFlying() : false;
   }

   public void avisarSemAtaque(Player pl) {
      long agora = System.currentTimeMillis();
      long ant = this.ultimoAviso.getOrDefault(pl.getUniqueId(), 0L);
      if (agora - ant >= 900L) {
         this.ultimoAviso.put(pl.getUniqueId(), agora);
         BarraAcao.enviar(pl, Component.text("✦ Fada não pode atacar enquanto voa! Pouse para lutar.", NamedTextColor.LIGHT_PURPLE));
      }
   }

   private boolean criativo(Player pl) {
      return pl.getGameMode() == GameMode.CREATIVE || pl.getGameMode() == GameMode.SPECTATOR;
   }

   private boolean ehFada(Player pl) {
      Dados.Jogador j = this.p.armazem.jogadores.get(pl.getUniqueId());
      return j != null && j.raca == Raca.FADA;
   }

   private boolean naAgua(Player pl) {
      if (!pl.isInWater() && !pl.isSwimming()) {
         Material pes = pl.getLocation().getBlock().getType();
         Material olhos = pl.getEyeLocation().getBlock().getType();
         return pes == Material.WATER || olhos == Material.WATER;
      } else {
         return true;
      }
   }

   private boolean permitido(Player pl) {
      return this.ehFada(pl) && this.p.aventura.jogando(pl) && !pl.isDead() && !pl.isInsideVehicle() && !this.naAgua(pl);
   }

   public static double alturaDoChao(Location l) {
      World w = l.getWorld();
      if (w == null) {
         return 99.0;
      } else {
         int bx = l.getBlockX();
         int bz = l.getBlockZ();
         int yInicio = l.getBlockY();
         int yMin = Math.max(w.getMinHeight(), yInicio - 6);

         for (int y = yInicio; y >= yMin; y--) {
            Block b = w.getBlockAt(bx, y, bz);
            if (!b.isPassable() || b.getType().isSolid() || b.isLiquid()) {
               double topo = y + 1.0;
               return Math.max(0.0, l.getY() - topo);
            }
         }

         return 99.0;
      }
   }

   private void iniciarVoo(Player pl, boolean forcarFlying) {
      UUID id = pl.getUniqueId();
      this.voando.putIfAbsent(id, pl.getFlySpeed());
      this.comPermissao.add(id);
      if (!pl.getAllowFlight()) {
         pl.setAllowFlight(true);
      }

      pl.setFlySpeed(0.06F);
      if (forcarFlying && !pl.isFlying()) {
         pl.setFlying(true);
      }

      pl.getWorld().playSound(pl.getLocation(), Sound.ENTITY_ALLAY_AMBIENT_WITHOUT_ITEM, 0.5F, 1.8F);
      BarraAcao.enviar(pl, Component.text("✦ Asas da Fada", NamedTextColor.LIGHT_PURPLE));
   }

   private void encerrarVoo(Player pl, boolean revogarPermissao) {
      UUID id = pl.getUniqueId();
      Float velOrig = this.voando.remove(id);
      if (velOrig != null) {
         pl.setFlySpeed(Math.max(-1.0F, Math.min(1.0F, velOrig)));
      }

      if (!this.criativo(pl)) {
         if (pl.isFlying()) {
            pl.setFlying(false);
         }

         if (revogarPermissao) {
            this.comPermissao.remove(id);
            Dados.Jogador j = this.p.armazem.jogadores.get(id);
            if (j == null || j.raca != Raca.VAMPIRO) {
               pl.setAllowFlight(false);
            }
         }

         if (!pl.isOnGround() && this.ehFada(pl)) {
            pl.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 80, 0, true, false, true));
         }
      }
   }

   public void tique() {
      for (Player pl : Bukkit.getOnlinePlayers()) {
         UUID id = pl.getUniqueId();
         if (this.criativo(pl)) {
            this.voando.remove(id);
            this.comPermissao.remove(id);
         } else if (!this.ehFada(pl)) {
            if (this.voando.containsKey(id) || this.comPermissao.contains(id)) {
               this.encerrarVoo(pl, true);
            }
         } else {
            boolean ok = this.permitido(pl);
            if (!ok) {
               if (this.voando.containsKey(id) || this.comPermissao.contains(id) || pl.getAllowFlight()) {
                  this.encerrarVoo(pl, true);
               }
            } else {
               if (!pl.getAllowFlight()) {
                  pl.setAllowFlight(true);
               }

               this.comPermissao.add(id);
               if (this.voando.containsKey(id)) {
                  if (!pl.isFlying()) {
                     this.encerrarVoo(pl, false);
                  }
               } else if (pl.isFlying()) {
                  this.iniciarVoo(pl, false);
               }
            }
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void pularDuplo(PlayerToggleFlightEvent e) {
      Player pl = e.getPlayer();
      if (!this.criativo(pl) && this.ehFada(pl)) {
         if (e.isFlying()) {
            if (!this.permitido(pl)) {
               e.setCancelled(true);
               this.encerrarVoo(pl, true);
               return;
            }

            this.iniciarVoo(pl, false);
         } else if (this.voando.containsKey(pl.getUniqueId())) {
            this.encerrarVoo(pl, false);
         }
      }
   }

   @EventHandler(
      priority = EventPriority.LOWEST
   )
   public void entrou(PlayerJoinEvent e) {
      Player pl = e.getPlayer();
      if (!this.criativo(pl) && pl.getFlySpeed() == 0.06F) {
         pl.setFlySpeed(0.1F);
      }
   }

   @EventHandler
   public void saiu(PlayerQuitEvent e) {
      this.encerrarVoo(e.getPlayer(), true);
      this.ultimoAviso.remove(e.getPlayer().getUniqueId());
   }

   @EventHandler
   public void morreu(PlayerDeathEvent e) {
      this.encerrarVoo(e.getEntity(), true);
   }

   @EventHandler
   public void mudouModo(PlayerGameModeChangeEvent e) {
      if (e.getNewGameMode() == GameMode.CREATIVE || e.getNewGameMode() == GameMode.SPECTATOR) {
         UUID id = e.getPlayer().getUniqueId();
         Float velOrig = this.voando.remove(id);
         if (velOrig != null) {
            e.getPlayer().setFlySpeed(Math.max(-1.0F, Math.min(1.0F, velOrig)));
         }

         this.comPermissao.remove(id);
      }
   }

   public void limpar() {
      for (Player pl : Bukkit.getOnlinePlayers()) {
         if (this.voando.containsKey(pl.getUniqueId()) || this.comPermissao.contains(pl.getUniqueId())) {
            this.encerrarVoo(pl, true);
         }
      }

      this.voando.clear();
      this.comPermissao.clear();
      this.ultimoAviso.clear();
   }
}
