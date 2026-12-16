package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import io.papermc.paper.event.player.AsyncChatEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Chat só do reino (/rc) e do reino com os aliados (/ac).
 * Com mensagem, manda uma vez: "/rc vamos atacar ao anoitecer". Sem mensagem, liga o modo e tudo o que
 * a pessoa digitar vai para aquele canal até ela usar o mesmo comando de novo.
 */
public final class ChatReino implements CommandExecutor, Listener {
    public enum Canal {
        REINO("Reino", NamedTextColor.GREEN), ALIANCA("Aliança", NamedTextColor.AQUA);
        final String nome; final NamedTextColor cor;
        Canal(String nome, NamedTextColor cor) { this.nome = nome; this.cor = cor; }
    }

    private final ReinosPlugin p;
    private final Map<UUID, Canal> modo = new ConcurrentHashMap<>();

    public ChatReino(ReinosPlugin p) { this.p = p; }

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
        if (!(s instanceof Player pl)) { s.sendMessage("Só jogadores."); return true; }
        Canal c = cmd.getName().equalsIgnoreCase("ac") ? Canal.ALIANCA : Canal.REINO;
        Dados.Reino meu = p.armazem.reinoDe(pl.getUniqueId());
        if (meu == null) {
            pl.sendMessage(Component.text("Você não faz parte de nenhum reino.", NamedTextColor.RED));
            return true;
        }
        if (a.length > 0) {
            enviar(pl, meu, c, Component.text(String.join(" ", a)));
            return true;
        }
        if (modo.get(pl.getUniqueId()) == c) {
            modo.remove(pl.getUniqueId());
            pl.sendMessage(Component.text("Chat de volta para todos.", NamedTextColor.GRAY));
        } else {
            modo.put(pl.getUniqueId(), c);
            pl.sendMessage(Component.text("Agora você fala só no chat " + (c == Canal.REINO ? "do reino" : "da aliança")
                + ". Use /" + cmd.getName().toLowerCase() + " de novo para voltar.", c.cor));
        }
        return true;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void chat(AsyncChatEvent e) {
        Canal c = modo.get(e.getPlayer().getUniqueId());
        if (c == null) return;
        Dados.Reino meu = p.armazem.reinoDe(e.getPlayer().getUniqueId());
        if (meu == null) {   // saiu do reino com o modo ligado
            modo.remove(e.getPlayer().getUniqueId());
            return;
        }
        e.setCancelled(true);
        enviar(e.getPlayer(), meu, c, e.message());
    }

    @EventHandler
    public void saiu(PlayerQuitEvent e) { modo.remove(e.getPlayer().getUniqueId()); }

    private void enviar(Player de, Dados.Reino meu, Canal c, Component msg) {
        Component linha = Component.textOfChildren(
            Component.text("[" + c.nome + (c == Canal.REINO ? "" : " · " + meu.nome) + "] ", c.cor),
            Component.text(de.getName(), NamedTextColor.WHITE),
            Component.text(": ", NamedTextColor.GRAY),
            msg.colorIfAbsent(c.cor));
        List<Player> para = new ArrayList<>();
        for (Player o : Bukkit.getOnlinePlayers()) {
            Dados.Reino r = p.armazem.reinoDe(o.getUniqueId());
            if (r == meu || (c == Canal.ALIANCA && p.reinos.aliados(meu, r))) para.add(o);
        }
        for (Player o : para) o.sendMessage(linha);
        Bukkit.getConsoleSender().sendMessage(linha);
        if (para.size() <= 1) {
            de.sendActionBar(Component.text(c == Canal.REINO ? "Ninguém do seu reino está online." : "Ninguém do reino ou dos aliados está online.", NamedTextColor.GRAY));
        }
    }
}
