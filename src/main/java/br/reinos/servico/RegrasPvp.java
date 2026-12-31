package br.reinos.servico;

import br.reinos.ReinosPlugin;
import java.util.Collection;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.AnimalTamer;
import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.AreaEffectCloudApplyEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionEffectTypeCategory;

public final class RegrasPvp implements Listener {
   private final ReinosPlugin p;

   public RegrasPvp(ReinosPlugin p) {
      this.p = p;
   }

   static boolean nociva(Collection<PotionEffect> efeitos) {
      for (PotionEffect e : efeitos) {
         if (nociva(e.getType())) {
            return true;
         }
      }

      return false;
   }

   static boolean nociva(PotionEffectType t) {
      return t.getCategory() == PotionEffectTypeCategory.HARMFUL;
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void pocao(PotionSplashEvent e) {
      if (e.getPotion().getShooter() instanceof Player autor && nociva(e.getPotion().getEffects())) {
         int barrados = 0;

         for (LivingEntity alvo : e.getAffectedEntities()) {
            if (!alvo.equals(autor) && this.protegido(alvo) && !this.p.combate.pode(autor, alvo)) {
               e.setIntensity(alvo, 0.0);
               barrados++;
            }
         }

         if (barrados > 0) {
            BarraAcao.enviar(autor, Component.text("A poção não afeta quem você não pode atacar (sem guerra, aliado ou reino pequeno).", NamedTextColor.RED));
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void nuvem(AreaEffectCloudApplyEvent e) {
      AreaEffectCloud n = e.getEntity();
      if (n.getSource() instanceof Player autor) {
         boolean ruim = nociva(n.getCustomEffects()) || n.getBasePotionType() != null && nociva(n.getBasePotionType().getPotionEffects());
         if (ruim) {
            e.getAffectedEntities().removeIf(alvo -> !alvo.equals(autor) && this.protegido(alvo) && !this.p.combate.pode(autor, alvo));
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void animal(EntityDamageByEntityEvent e) {
      if (e.getDamager() instanceof Tameable bicho && bicho.getOwner() instanceof Player) {
         if (e.getEntity() instanceof Player alvo) {
            Player dono = ((Player)bicho.getOwner()).isOnline() ? (Player)bicho.getOwner() : null;
            if (dono == null) {
               AnimalTamer t = bicho.getOwner();
               if (this.p.reinos.mesmoLado(t.getUniqueId(), alvo.getUniqueId())) {
                  e.setCancelled(true);
               }
            } else {
               if (!this.p.combate.pode(dono, alvo)) {
                  e.setCancelled(true);
                  if (bicho instanceof Mob) {
                     bicho.setTarget(null);
                  }

                  BarraAcao.enviar(dono, Component.text("Seu animal não ataca " + alvo.getName() + ": vocês não estão em guerra.", NamedTextColor.RED));
               }
            }
         }
      }
   }

   private boolean protegido(LivingEntity alvo) {
      if (alvo instanceof Player) {
         return true;
      } else if (alvo instanceof Tameable t && t.getOwner() != null) {
         return true;
      } else {
         String papel = this.p.vida.papel(alvo);
         return papel != null && !papel.equals("raid");
      }
   }
}
