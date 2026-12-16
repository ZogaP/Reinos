package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.NamespacedKey;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Tritão invertido: embaixo d'água quebra e coloca blocos como qualquer um em terra firme
 * (sem a lentidão de estar submerso nem a de estar nadando). Fora d'água é desajeitado:
 * quebra devagar e só consegue colocar um bloco a cada meio segundo.
 */
public final class TritaoBlocos implements Listener {
    private final ReinosPlugin p;
    private final NamespacedKey chave;
    private final Map<UUID, Long> ultimoBloco = new HashMap<>();
    private final Map<UUID, Long> avisado = new HashMap<>();

    public TritaoBlocos(ReinosPlugin p) {
        this.p = p;
        this.chave = new NamespacedKey(p, "tritao_blocos");
        Bukkit.getScheduler().runTaskTimer(p, this::tique, 20L, 5L);
    }

    private boolean tritao(Player pl) {
        Dados.Jogador j = p.armazem.jogadores.get(pl.getUniqueId());
        return j != null && j.raca == Raca.TRITAO && p.getConfig().getBoolean("racas.tritao.blocos-invertidos", true);
    }

    private void mod(Player pl, Attribute at, double v, AttributeModifier.Operation op) {
        AttributeInstance in = pl.getAttribute(at);
        if (in == null) return;
        AttributeModifier atual = in.getModifier(chave);
        if (atual != null && atual.getAmount() == v && atual.getOperation() == op) return;
        if (atual != null) in.removeModifier(chave);
        if (v != 0) in.addModifier(new AttributeModifier(chave, v, op));
    }

    public void limpar(Player pl) {
        mod(pl, Attribute.SUBMERGED_MINING_SPEED, 0, AttributeModifier.Operation.ADD_NUMBER);
        mod(pl, Attribute.BLOCK_BREAK_SPEED, 0, AttributeModifier.Operation.MULTIPLY_SCALAR_1);
    }

    private void tique() {
        double terra = Math.max(0.05, Math.min(1, p.getConfig().getDouble("racas.tritao.mineracao-fora-dagua", 0.2)));
        for (Player pl : Bukkit.getOnlinePlayers()) {
            if (!tritao(pl)) { limpar(pl); continue; }
            boolean naAgua = pl.isInWater();
            // submerso: tira a penalidade vanilla de 5x (0.2 → 1.0)
            mod(pl, Attribute.SUBMERGED_MINING_SPEED, 0.8, AttributeModifier.Operation.ADD_NUMBER);
            if (naAgua) {
                // nadando sem pé no chão o jogo divide por 5 de novo: compensa
                mod(pl, Attribute.BLOCK_BREAK_SPEED, pl.isOnGround() ? 0 : 4.0, AttributeModifier.Operation.MULTIPLY_SCALAR_1);
            } else {
                mod(pl, Attribute.BLOCK_BREAK_SPEED, terra - 1.0, AttributeModifier.Operation.MULTIPLY_SCALAR_1);
            }
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void colocar(BlockPlaceEvent e) {
        Player pl = e.getPlayer();
        if (pl.getGameMode() == GameMode.CREATIVE || !tritao(pl) || pl.isInWater()) return;
        long agora = System.currentTimeMillis();
        long intervalo = p.getConfig().getLong("racas.tritao.intervalo-colocar-fora-dagua-ms", 500);
        Long antes = ultimoBloco.get(pl.getUniqueId());
        if (antes != null && agora - antes < intervalo) {
            e.setCancelled(true);
            if (agora - avisado.getOrDefault(pl.getUniqueId(), 0L) > 4000) {
                pl.sendActionBar(Component.text("Fora d'água suas mãos são desajeitadas: mais devagar.", NamedTextColor.AQUA));
                avisado.put(pl.getUniqueId(), agora);
            }
            return;
        }
        ultimoBloco.put(pl.getUniqueId(), agora);
    }

    @EventHandler
    public void saiu(PlayerQuitEvent e) { ultimoBloco.remove(e.getPlayer().getUniqueId()); avisado.remove(e.getPlayer().getUniqueId()); }
}
