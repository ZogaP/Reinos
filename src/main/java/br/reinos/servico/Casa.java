package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

/**
 * /reino casa: volta ao centro do próprio reino depois de alguns segundos parado.
 * Mexer-se mais de um bloco, levar dano ou estar em combate cancela. Tem recarga por jogador.
 * Configuração em casa.* (espera-segundos, recarga-minutos, ativo).
 */
public final class Casa implements Listener {
    private final ReinosPlugin p;
    private final Map<UUID, BukkitTask> esperando = new HashMap<>();
    private final Map<UUID, Location> origem = new HashMap<>();
    private final Map<UUID, Long> recarga = new HashMap<>();

    public Casa(ReinosPlugin p) { this.p = p; }

    public void voltar(Player pl) {
        if (!p.getConfig().getBoolean("casa.ativo", true)) { pl.sendMessage(Component.text("/reino casa está desligado neste servidor.", NamedTextColor.GRAY)); return; }
        Dados.Reino r = p.armazem.reinoDe(pl.getUniqueId());
        if (r == null || r.mundo == null) { pl.sendMessage(Component.text("Você não tem reino para onde voltar.", NamedTextColor.RED)); return; }
        World w = Bukkit.getWorld(r.mundo);
        if (w == null) { pl.sendMessage(Component.text("O mundo do seu reino não está carregado.", NamedTextColor.RED)); return; }
        if (p.aventura.emCombate(pl)) { pl.sendMessage(Component.text("Espere sair de combate.", NamedTextColor.RED)); return; }
        long agora = System.currentTimeMillis(), livre = recarga.getOrDefault(pl.getUniqueId(), 0L);
        if (livre > agora) {
            pl.sendMessage(Component.text("Você poderá voltar para casa em " + ((livre - agora) / 60000 + 1) + " min.", NamedTextColor.RED));
            return;
        }
        cancelar(pl.getUniqueId(), null);
        int espera = Math.max(0, p.getConfig().getInt("casa.espera-segundos", 5));
        origem.put(pl.getUniqueId(), pl.getLocation());
        pl.sendMessage(Component.text("Voltando para " + r.nome + " em " + espera + " s. Não se mexa.", NamedTextColor.GOLD));
        esperando.put(pl.getUniqueId(), Bukkit.getScheduler().runTaskLater(p, () -> chegar(pl, r, w), espera * 20L));
    }

    private void chegar(Player pl, Dados.Reino r, World w) {
        esperando.remove(pl.getUniqueId());
        origem.remove(pl.getUniqueId());
        if (!pl.isOnline()) return;
        Location destino = w.getHighestBlockAt(r.x, r.z).getLocation().add(0.5, 1, 0.5);
        pl.teleportAsync(destino).thenAccept(ok -> {
            if (!ok) return;
            recarga.put(pl.getUniqueId(), System.currentTimeMillis() + p.getConfig().getLong("casa.recarga-minutos", 5) * 60000L);
            w.playSound(destino, Sound.ENTITY_ENDERMAN_TELEPORT, 0.6f, 1.2f);
            w.spawnParticle(Particle.PORTAL, destino, 40, 0.4, 0.8, 0.4, 0.2);
            pl.sendActionBar(Component.text("Bem-vindo de volta a " + r.nome + ".", NamedTextColor.GOLD));
        });
    }

    private void cancelar(UUID u, String motivo) {
        BukkitTask t = esperando.remove(u);
        origem.remove(u);
        if (t == null) return;
        t.cancel();
        Player pl = Bukkit.getPlayer(u);
        if (pl != null && motivo != null) pl.sendMessage(Component.text("Volta para casa cancelada: " + motivo + ".", NamedTextColor.RED));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void mexeu(PlayerMoveEvent e) {
        Location o = origem.get(e.getPlayer().getUniqueId());
        if (o == null || !e.hasChangedBlock()) return;
        if (o.getWorld() != e.getTo().getWorld() || o.distanceSquared(e.getTo()) > 1.5) cancelar(e.getPlayer().getUniqueId(), "você se mexeu");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void dano(EntityDamageEvent e) {
        if (e.getEntity() instanceof Player pl && esperando.containsKey(pl.getUniqueId())) cancelar(pl.getUniqueId(), "você levou dano");
    }

    @EventHandler
    public void saiu(PlayerQuitEvent e) { cancelar(e.getPlayer().getUniqueId(), null); }
}
