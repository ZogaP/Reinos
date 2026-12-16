package br.reinos.servico;

import br.reinos.ReinosPlugin;
import java.util.Collection;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.AreaEffectCloudApplyEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.potion.PotionEffectTypeCategory;

/**
 * Fecha os caminhos de PvP indireto que não passam pelo golpe direto (ReinosPlugin.fogoAmigo):
 * poção arremessada, nuvem persistente e animal domesticado. A regra é a mesma de {@link Combate#pode}:
 * fora de guerra, entre aliados ou contra reino pequeno demais, o efeito nocivo não pega.
 * Poções benéficas (cura, regeneração...) continuam valendo para qualquer um.
 */
public final class RegrasPvp implements Listener {
    private final ReinosPlugin p;

    public RegrasPvp(ReinosPlugin p) { this.p = p; }

    static boolean nociva(Collection<PotionEffect> efeitos) {
        for (PotionEffect e : efeitos) if (nociva(e.getType())) return true;
        return false;
    }

    static boolean nociva(PotionEffectType t) {
        return t.getCategory() == PotionEffectTypeCategory.HARMFUL;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void pocao(PotionSplashEvent e) {
        if (!(e.getPotion().getShooter() instanceof Player autor) || !nociva(e.getPotion().getEffects())) return;
        int barrados = 0;
        for (LivingEntity alvo : e.getAffectedEntities()) {
            if (alvo.equals(autor) || !protegido(alvo)) continue;
            if (!p.combate.pode(autor, alvo)) { e.setIntensity(alvo, 0); barrados++; }
        }
        if (barrados > 0) autor.sendActionBar(net.kyori.adventure.text.Component.text("A poção não afeta quem você não pode atacar (sem guerra, aliado ou reino pequeno).", net.kyori.adventure.text.format.NamedTextColor.RED));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void nuvem(AreaEffectCloudApplyEvent e) {
        AreaEffectCloud n = e.getEntity();
        if (!(n.getSource() instanceof Player autor)) return;
        boolean ruim = nociva(n.getCustomEffects()) || (n.getBasePotionType() != null && nociva(n.getBasePotionType().getPotionEffects()));
        if (!ruim) return;
        e.getAffectedEntities().removeIf(alvo -> !alvo.equals(autor) && protegido(alvo) && !p.combate.pode(autor, alvo));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void animal(EntityDamageByEntityEvent e) {
        if (!(e.getDamager() instanceof Tameable bicho) || !(bicho.getOwner() instanceof Player)) return;
        if (!(e.getEntity() instanceof Player alvo)) return;
        Player dono = ((Player) bicho.getOwner()).isOnline() ? (Player) bicho.getOwner() : null;
        if (dono == null) {
            org.bukkit.entity.AnimalTamer t = bicho.getOwner();
            if (p.reinos.mesmoLado(t.getUniqueId(), alvo.getUniqueId())) e.setCancelled(true);
            return;
        }
        if (!p.combate.pode(dono, alvo)) {
            e.setCancelled(true);
            if (bicho instanceof Mob m) m.setTarget(null);
            dono.sendActionBar(net.kyori.adventure.text.Component.text("Seu animal não ataca " + alvo.getName() + ": vocês não estão em guerra.", net.kyori.adventure.text.format.NamedTextColor.RED));
        }
    }

    /** Só jogadores e os alvos que o Combate protege (cidadãos, animais de outros jogadores). Monstros comuns não. */
    private boolean protegido(LivingEntity alvo) {
        if (alvo instanceof Player) return true;
        if (alvo instanceof Tameable t && t.getOwner() != null) return true;
        String papel = p.vida.papel(alvo);
        return papel != null && !papel.equals("raid");
    }
}
