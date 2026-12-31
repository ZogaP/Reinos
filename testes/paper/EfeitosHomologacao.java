import br.reinos.ReinosPlugin;
import br.reinos.modelo.Raca;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.plugin.java.JavaPlugin;

/** O escudo não pode entregar quem está invisível. Usa um zumbi parado no lugar do jogador; a aparência só se vê num cliente. */
public final class EfeitosHomologacao extends JavaPlugin {
    private ReinosPlugin plugin;
    private Zombie quem;

    @Override public void onEnable() { Bukkit.getScheduler().runTaskLater(this, this::iniciar, 20); }

    private static void exigir(boolean ok, String erro) { if (!ok) throw new IllegalStateException(erro); }

    private List<ItemDisplay> escudos() {
        return quem.getWorld().getEntitiesByClass(ItemDisplay.class).stream().filter(d -> d.getItemStack().getType() == Material.SHIELD).toList();
    }

    private void passo(int tiques, Runnable r) {
        Bukkit.getScheduler().runTaskLater(this, () -> {
            try { r.run(); }
            catch (Throwable e) { getLogger().log(java.util.logging.Level.SEVERE, "EFEITOS FAIL", e); Bukkit.shutdown(); }
        }, tiques);
    }

    private void iniciar() {
        passo(1, () -> {
            plugin = JavaPlugin.getPlugin(ReinosPlugin.class);
            World w = Bukkit.getWorlds().getFirst();
            w.getChunkAt(0, 0).addPluginChunkTicket(this);
            quem = w.spawn(new Location(w, 8, 120, 8), Zombie.class, z -> { z.setAI(false); z.setGravity(false); z.setSilent(true); });
            quem.setInvisible(true);
            plugin.efeitos.classes.escudo(quem);
            exigir(escudos().size() == 3 && escudos().stream().noneMatch(Entity::isVisibleByDefault), "escudo nasceu à vista: " + escudos());
            plugin.efeitos.classes.investida(quem, 8);
            plugin.efeitos.classes.golpe(quem, 2.5, List.of(), false);
            plugin.efeitos.classes.grito(quem, 10, List.of());
            for (Raca r : Raca.values()) plugin.efeitos.racas.usar(r, quem, quem, () -> true);
            var giram = quem.getWorld().getEntitiesByClass(ItemDisplay.class).stream().filter(d -> Set.of(Material.COBBLESTONE, Material.GOLDEN_AXE).contains(d.getItemStack().getType())).toList();
            exigir(giram.size() == 8 && giram.stream().noneMatch(Entity::isVisibleByDefault), "poder de raça mostrou quem está invisível: " + giram);
        });
        passo(6, () -> {
            exigir(escudos().stream().noneMatch(Entity::isVisibleByDefault), "escudo apareceu no meio");
            getLogger().info("EFEITOS PASS invisivel nao mostra escudo, rastro, corte nem anel");
            quem.setInvisible(false);
        });
        passo(12, () -> {
            exigir(escudos().size() == 3 && escudos().stream().allMatch(Entity::isVisibleByDefault), "quem ficou visível continua sem escudo");
            quem.setInvisible(true);
        });
        passo(18, () -> {
            exigir(escudos().stream().noneMatch(Entity::isVisibleByDefault), "quem ficou invisível no meio continua com escudo");
            getLogger().info("EFEITOS PASS acompanha a mudanca no meio do efeito");
        });
        passo(45, () -> {
            exigir(escudos().isEmpty(), "sobrou escudo: " + escudos().size());
            plugin.efeitos.classes.escudo(quem);
            plugin.efeitos.limpar();
            exigir(escudos().isEmpty(), "limpar deixou escudo");
            getLogger().info("EFEITOS PASS nada sobra no mundo");
            Bukkit.shutdown();
        });
    }
}
