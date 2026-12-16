package br.reinos.servico;

import br.reinos.ReinosPlugin;
import org.bukkit.Bukkit;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityTransformEvent;
import org.bukkit.event.world.EntitiesLoadEvent;

/**
 * Mundo sem aldeões vanilla: só as raças. Aldeões de vila, mercadores ambulantes (e suas lhamas),
 * aldeões zumbis e curas/infecções não acontecem. Os cidadãos dos reinos (marcados pelo REINOS) continuam.
 */
public final class SemAldeoes implements Listener {
    private final ReinosPlugin p;
    public SemAldeoes(ReinosPlugin p) { this.p = p; }

    private boolean ligado() { return p.getConfig().getBoolean("mundo.sem-aldeoes", true); }

    private boolean proibido(Entity e) {
        if (!(e instanceof Villager || e instanceof WanderingTrader || e instanceof TraderLlama || e instanceof ZombieVillager)) return false;
        // cidadãos, reis e caravanas do REINOS são marcados; o resto é aldeão vanilla
        return e.getPersistentDataContainer().getKeys().stream().noneMatch(k -> k.getNamespace().equals("reinos"));
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void nascer(CreatureSpawnEvent e) {
        if (ligado() && e.getSpawnReason() != CreatureSpawnEvent.SpawnReason.CUSTOM && proibido(e.getEntity())) e.setCancelled(true);
    }

    /** Aldeões que vêm com a estrutura da vila (ou de mundos antigos) somem quando o chunk carrega. */
    @EventHandler
    public void carregar(EntitiesLoadEvent e) {
        if (!ligado()) return;
        for (Entity en : e.getEntities()) if (proibido(en)) en.remove();
    }

    /** Zumbi que mata cidadão não cria aldeão zumbi; aldeão zumbi não vira aldeão. */
    @EventHandler(ignoreCancelled = true)
    public void transformar(EntityTransformEvent e) {
        if (!ligado()) return;
        if (e.getTransformReason() == EntityTransformEvent.TransformReason.INFECTION || e.getTransformReason() == EntityTransformEvent.TransformReason.CURED)
            if (e.getTransformedEntity() instanceof ZombieVillager || e.getTransformedEntity() instanceof Villager && proibido(e.getEntity())) e.setCancelled(true);
    }

    /** Limpa os que já existem nos mundos carregados (ao ligar o plugin). */
    public void limparCarregados() {
        if (!ligado()) return;
        int n = 0;
        for (var w : Bukkit.getWorlds()) for (Entity en : w.getEntities()) if (proibido(en)) { en.remove(); n++; }
        if (n > 0) p.getLogger().info("Sem aldeões: " + n + " aldeões vanilla removidos.");
    }
}
