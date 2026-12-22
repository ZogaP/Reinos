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

public final class ChatReino implements CommandExecutor, Listener {
   private final ReinosPlugin p;
   private final Map<UUID, ChatReino.Canal> modo = new ConcurrentHashMap<>();

   public ChatReino(ReinosPlugin p) {
      this.p = p;
   }

   @Override
   public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
      if (s instanceof Player pl) {
         ChatReino.Canal c = cmd.getName().equalsIgnoreCase("ac") ? ChatReino.Canal.ALIANCA : ChatReino.Canal.REINO;
         Dados.Reino meu = this.p.armazem.reinoDe(pl.getUniqueId());
         if (meu == null) {
            pl.sendMessage(Component.text("Você não faz parte de nenhum reino.", NamedTextColor.RED));
            return true;
         } else if (a.length > 0) {
            this.enviar(pl, meu, c, Component.text(String.join(" ", a)));
            return true;
         } else {
            if (this.modo.get(pl.getUniqueId()) == c) {
               this.modo.remove(pl.getUniqueId());
               pl.sendMessage(Component.text("Chat de volta para todos.", NamedTextColor.GRAY));
            } else {
               this.modo.put(pl.getUniqueId(), c);
               pl.sendMessage(
                  Component.text(
                     "Agora você fala só no chat "
                        + (c == ChatReino.Canal.REINO ? "do reino" : "da aliança")
                        + ". Use /"
                        + cmd.getName().toLowerCase()
                        + " de novo para voltar.",
                     c.cor
                  )
               );
            }

            return true;
         }
      } else {
         s.sendMessage("Só jogadores.");
         return true;
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void chat(AsyncChatEvent e) {
      ChatReino.Canal c = this.modo.get(e.getPlayer().getUniqueId());
      if (c != null) {
         Dados.Reino meu = this.p.armazem.reinoDe(e.getPlayer().getUniqueId());
         if (meu == null) {
            this.modo.remove(e.getPlayer().getUniqueId());
         } else {
            e.setCancelled(true);
            this.enviar(e.getPlayer(), meu, c, e.message());
         }
      }
   }

   @EventHandler
   public void saiu(PlayerQuitEvent e) {
      this.modo.remove(e.getPlayer().getUniqueId());
   }

   private void enviar(Player de, Dados.Reino meu, ChatReino.Canal c, Component msg) {
      Component linha = Component.textOfChildren(
         Component.text("[" + c.nome + (c == ChatReino.Canal.REINO ? "" : " · " + meu.nome) + "] ", c.cor),
         Component.text(de.getName(), NamedTextColor.WHITE),
         Component.text(": ", NamedTextColor.GRAY),
         msg.colorIfAbsent(c.cor)
      );
      List<Player> para = new ArrayList<>();

      for (Player o : Bukkit.getOnlinePlayers()) {
         Dados.Reino r = this.p.armazem.reinoDe(o.getUniqueId());
         if (r == meu || c == ChatReino.Canal.ALIANCA && this.p.reinos.aliados(meu, r)) {
            para.add(o);
         }
      }

      for (Player ox : para) {
         ox.sendMessage(linha);
      }

      Bukkit.getConsoleSender().sendMessage(linha);
      if (para.size() <= 1) {
         de.sendActionBar(
            Component.text(
               c == ChatReino.Canal.REINO ? "Ninguém do seu reino está online." : "Ninguém do reino ou dos aliados está online.", NamedTextColor.GRAY
            )
         );
      }
   }

   public static enum Canal {
      REINO("Reino", NamedTextColor.GREEN),
      ALIANCA("Aliança", NamedTextColor.AQUA);

      final String nome;
      final NamedTextColor cor;

      private Canal(String nome, NamedTextColor cor) {
         this.nome = nome;
         this.cor = cor;
      }
   }
}
