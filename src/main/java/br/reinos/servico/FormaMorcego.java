package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.bukkit.entity.Bat;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public final class FormaMorcego implements Listener {
   private static final float VELOCIDADE_MORCEGO = 0.095F;
   private static final double REDUCAO_VIDA_MORCEGO = -12.0;
   private final ReinosPlugin p;
   private final NamespacedKey chave;
   private final NamespacedKey chaveVida;
   private final Map<UUID, FormaMorcego.Estado> ativos = new HashMap<>();

   public FormaMorcego(ReinosPlugin p) {
      this.p = p;
      this.chave = new NamespacedKey(p, "morcego_estado");
      this.chaveVida = new NamespacedKey(p, "morcego_vida");
   }

   public boolean ativa(Player pl) {
      return this.ativos.containsKey(pl.getUniqueId());
   }

   public void encerrarSeAtivo(Player pl) {
      if (this.ativa(pl)) {
         this.encerrar(pl);
      }
   }

   private boolean permitido(Player pl) {
      Dados.Jogador j = this.p.armazem.jogadores.get(pl.getUniqueId());
      return j != null
         && j.raca == Raca.VAMPIRO
         && this.p.aventura.jogando(pl)
         && this.p.sangue != null
         && this.p.sangue.nivel(pl) > 0.0
         && !pl.isDead()
         && !pl.isInsideVehicle();
   }

   private boolean criativo(Player pl) {
      return pl.getGameMode() == GameMode.CREATIVE || pl.getGameMode() == GameMode.SPECTATOR;
   }

   private void aplicarVidaMorcego(Player pl) {
      AttributeInstance at = pl.getAttribute(Attribute.MAX_HEALTH);
      if (at != null) {
         at.getModifiers().stream().filter(m -> m.getKey().equals(this.chaveVida)).toList().forEach(at::removeModifier);
         double maxAtual = at.getValue();
         double delta = Math.max(-12.0, 4.0 - maxAtual);
         if (delta < 0.0) {
            at.addModifier(new AttributeModifier(this.chaveVida, delta, Operation.ADD_NUMBER));
         }

         double novoMax = at.getValue();
         if (pl.getHealth() > novoMax) {
            pl.setHealth(novoMax);
         }
      }
   }

   private void removerVidaMorcego(Player pl) {
      AttributeInstance at = pl.getAttribute(Attribute.MAX_HEALTH);
      if (at != null) {
         at.getModifiers().stream().filter(m -> m.getKey().equals(this.chaveVida)).toList().forEach(at::removeModifier);
      }
   }

   public void alternar(Player pl) {
      if (this.ativa(pl)) {
         this.encerrar(pl);
      } else if (!this.permitido(pl)) {
         pl.sendMessage("Morcego: precisa de sangue, estar fora do Salão e sem montaria.");
      } else {
         boolean vooOrig = this.criativo(pl) && pl.getAllowFlight();
         double vidaOrig = pl.getHealth();
         pl.getPersistentDataContainer()
            .set(this.chave, PersistentDataType.STRING, vooOrig + ";" + pl.isFlying() + ";" + pl.getFlySpeed() + ";" + pl.isInvisible() + ";" + vidaOrig);
         Bat bat = pl.getWorld().spawn(pl.getLocation().add(0.0, 0.8, 0.0), Bat.class, b -> {
            b.setAI(false);
            b.setGravity(false);
            b.setInvulnerable(false);
            b.setPersistent(false);
            b.setSilent(true);
            b.setAwake(true);
            b.getPersistentDataContainer().set(this.chave, PersistentDataType.STRING, "corpo");
         });
         this.aplicarVidaMorcego(pl);
         double vidaMorcego = pl.getHealth();
         this.ativos.put(pl.getUniqueId(), new FormaMorcego.Estado(vooOrig, pl.isFlying(), pl.getFlySpeed(), pl.isInvisible(), vidaOrig, vidaMorcego, bat));
         pl.setInvisible(true);
         pl.setAllowFlight(true);
         pl.setFlySpeed(0.095F);
         pl.setFlying(true);

         for (Player o : Bukkit.getOnlinePlayers()) {
            if (o != pl) {
               o.hidePlayer(this.p, pl);
            }
         }

         pl.sendMessage("Forma de morcego (mais rápido, 4 corações). Pule 2x de novo ou use /poder morcego para voltar.");
      }
   }

   public void encerrar(Player pl) {
      FormaMorcego.Estado e = this.ativos.remove(pl.getUniqueId());
      if (e != null) {
         double danoSofrido = Math.max(0.0, e.vidaMorcego() - pl.getHealth());
         e.corpo().remove();
         this.restaurar(pl, e.voo(), e.voando(), e.velocidade(), e.invisivel(), e.vidaOrig() - danoSofrido);
      } else {
         this.removerVidaMorcego(pl);
         String texto = pl.getPersistentDataContainer().get(this.chave, PersistentDataType.STRING);
         if (texto != null) {
            String[] a = texto.split(";");
            if (a.length >= 4) {
               try {
                  double vOrig = a.length >= 5 ? Double.parseDouble(a[4]) : -1.0;
                  this.restaurar(pl, Boolean.parseBoolean(a[0]), Boolean.parseBoolean(a[1]), Float.parseFloat(a[2]), Boolean.parseBoolean(a[3]), vOrig);
               } catch (NumberFormatException var7) {
                  this.p.getLogger().warning("Estado antigo de voo inválido para " + pl.getName());
               }
            }
         }
      }

      pl.getPersistentDataContainer().remove(this.chave);

      for (Player o : Bukkit.getOnlinePlayers()) {
         o.showPlayer(this.p, pl);
      }
   }

   private void restaurar(Player pl, boolean voo, boolean voando, float velocidade, boolean invisivel, double vidaRestaurar) {
      this.removerVidaMorcego(pl);
      if (!pl.isDead() && vidaRestaurar > 0.0) {
         AttributeInstance at = pl.getAttribute(Attribute.MAX_HEALTH);
         double max = at == null ? 20.0 : at.getValue();
         pl.setHealth(Math.max(1.0, Math.min(max, vidaRestaurar)));
      }

      pl.setInvisible(invisivel);
      pl.setFlySpeed(Math.max(-1.0F, Math.min(1.0F, velocidade)));
      if (!this.criativo(pl)) {
         pl.setFlying(false);
         pl.setAllowFlight(this.permitido(pl));
      }

      if (!pl.isOnGround()) {
         pl.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 100, 0));
      }
   }

   public void tique() {
      for (Player pl : Bukkit.getOnlinePlayers()) {
         if (!this.criativo(pl) && !this.ativa(pl)) {
            Dados.Jogador j = this.p.armazem.jogadores.get(pl.getUniqueId());
            if (j != null && j.raca == Raca.VAMPIRO) {
               boolean ok = this.permitido(pl);
               if (pl.getAllowFlight() != ok) {
                  pl.setAllowFlight(ok);
                  if (!ok) {
                     pl.setFlying(false);
                  }
               }
            }
         }
      }

      for (Entry<UUID, FormaMorcego.Estado> entry : new ArrayList<>(this.ativos.entrySet())) {
         Player plx = Bukkit.getPlayer(entry.getKey());
         if (plx == null) {
            entry.getValue().corpo().remove();
            this.ativos.remove(entry.getKey());
         } else if (this.permitido(plx) && entry.getValue().corpo().isValid()) {
            entry.getValue().corpo().teleport(plx.getLocation().add(0.0, 0.8, 0.0));
         } else {
            this.encerrar(plx);
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void pularDuplo(PlayerToggleFlightEvent e) {
      Player pl = e.getPlayer();
      if (!this.criativo(pl)) {
         Dados.Jogador j = this.p.armazem.jogadores.get(pl.getUniqueId());
         if (j != null && j.raca == Raca.VAMPIRO) {
            if (!this.ativa(pl)) {
               if (e.isFlying() && this.permitido(pl)) {
                  this.alternar(pl);
               } else {
                  e.setCancelled(true);
                  if (!this.permitido(pl)) {
                     pl.setAllowFlight(false);
                     pl.setFlying(false);
                  }
               }
            } else if (!e.isFlying()) {
               this.encerrar(pl);
            }
         }
      }
   }

   public void limpar() {
      for (Player pl : Bukkit.getOnlinePlayers()) {
         this.encerrar(pl);
      }

      for (FormaMorcego.Estado e : this.ativos.values()) {
         e.corpo().remove();
      }

      this.ativos.clear();
   }

   @EventHandler(
      priority = EventPriority.LOWEST
   )
   public void entrou(PlayerJoinEvent e) {
      this.encerrar(e.getPlayer());

      for (UUID id : this.ativos.keySet()) {
         Player pl = Bukkit.getPlayer(id);
         if (pl != null) {
            e.getPlayer().hidePlayer(this.p, pl);
         }
      }

      for (Entity en : e.getPlayer().getWorld().getEntities()) {
         if (en instanceof Bat
            && en.getPersistentDataContainer().has(this.chave)
            && !this.ativos.values().stream().anyMatch(s -> s.corpo().getUniqueId().equals(en.getUniqueId()))) {
            en.remove();
         }
      }
   }

   @EventHandler
   public void saiu(PlayerQuitEvent e) {
      this.encerrar(e.getPlayer());
   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void ferido(EntityDamageEvent e) {
      if (e.getEntity() instanceof Player pl && this.ativa(pl) && e.getFinalDamage() >= pl.getHealth()) {
         FormaMorcego.Estado s = this.ativos.remove(pl.getUniqueId());
         if (s != null) {
            s.corpo().remove();
            this.restaurar(pl, s.voo(), s.voando(), s.velocidade(), s.invisivel(), -1.0);
         }

         pl.getPersistentDataContainer().remove(this.chave);

         for (Player o : Bukkit.getOnlinePlayers()) {
            o.showPlayer(this.p, pl);
         }
      }
   }

   @EventHandler
   public void morreu(PlayerDeathEvent e) {
      if (this.ativa(e.getEntity())) {
         FormaMorcego.Estado s = this.ativos.remove(e.getEntity().getUniqueId());
         if (s != null) {
            s.corpo().remove();
         }

         this.removerVidaMorcego(e.getEntity());
         e.getEntity().getPersistentDataContainer().remove(this.chave);

         for (Player o : Bukkit.getOnlinePlayers()) {
            o.showPlayer(this.p, e.getEntity());
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void atingirCorpo(EntityDamageEvent e) {
      if (e.getEntity() instanceof Bat) {
         for (Entry<UUID, FormaMorcego.Estado> entrada : this.ativos.entrySet()) {
            if (entrada.getValue().corpo().getUniqueId().equals(e.getEntity().getUniqueId())) {
               e.setCancelled(true);
               Player dono = Bukkit.getPlayer(entrada.getKey());
               if (dono == null) {
                  return;
               }

               if (e instanceof EntityDamageByEntityEvent golpe) {
                  Entity origem = golpe.getDamager();
                  Player autor = origem instanceof Player plx ? plx : (origem instanceof Projectile pr && pr.getShooter() instanceof Player pl ? pl : null);
                  if (autor != null && !this.p.combate.pode(autor, dono)) {
                     return;
                  }

                  dono.damage(e.getDamage(), origem);
               }

               return;
            }
         }
      }
   }

   private record Estado(boolean voo, boolean voando, float velocidade, boolean invisivel, double vidaOrig, double vidaMorcego, Bat corpo) {
   }
}
