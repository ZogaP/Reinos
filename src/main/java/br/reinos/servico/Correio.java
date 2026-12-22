package br.reinos.servico;

import br.reinos.ReinosPlugin;
import java.io.File;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public final class Correio implements CommandExecutor, Listener {
   private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM HH:mm").withZone(ZoneId.of("America/Sao_Paulo"));
   private final ReinosPlugin p;
   private final File arquivo;
   private final Map<UUID, List<String>> caixa = new HashMap<>();
   private int proximaDica;

   public Correio(ReinosPlugin p) {
      this.p = p;
      this.arquivo = new File(p.getDataFolder(), "correio.yml");
      YamlConfiguration y = YamlConfiguration.loadConfiguration(this.arquivo);

      for (String k : y.getKeys(false)) {
         try {
            this.caixa.put(UUID.fromString(k), new ArrayList<>(y.getStringList(k)));
         } catch (IllegalArgumentException var6) {
         }
      }

      long t = Math.max(1L, p.getConfig().getLong("dicas.intervalo-minutos", 10L)) * 1200L;
      Bukkit.getScheduler().runTaskTimer(p, this::dica, t, t);
   }

   @Override
   public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
      if (s instanceof Player pl) {
         if (!cmd.getName().equalsIgnoreCase("cartas")) {
            if (a.length < 2) {
               pl.sendMessage(Component.text("Use /carta <jogador> <mensagem>.", NamedTextColor.RED));
               return true;
            } else {
               OfflinePlayer alvo = Bukkit.getOfflinePlayerIfCached(a[0]);
               if (alvo == null) {
                  pl.sendMessage(Component.text("Jogador não encontrado: " + a[0], NamedTextColor.RED));
                  return true;
               } else {
                  String texto = String.join(" ", Arrays.copyOfRange(a, 1, a.length));
                  if (texto.length() > 240) {
                     texto = texto.substring(0, 240);
                  }

                  List<String> l = this.caixa.computeIfAbsent(alvo.getUniqueId(), k -> new ArrayList<>());
                  int max = this.p.getConfig().getInt("correio.max-por-jogador", 20);
                  if (l.size() >= max) {
                     pl.sendMessage(Component.text("A caixa de " + alvo.getName() + " está cheia.", NamedTextColor.RED));
                     return true;
                  } else {
                     l.add(DATA.format(Instant.now()) + " · " + pl.getName() + ": " + texto);
                     this.salvar();
                     pl.sendMessage(Component.text("Carta deixada para " + alvo.getName() + ".", NamedTextColor.GOLD));
                     Player on = alvo.getPlayer();
                     if (on != null) {
                        on.sendMessage(Component.text("✉ Nova carta de " + pl.getName() + ". Leia com /cartas.", NamedTextColor.GOLD));
                     }

                     return true;
                  }
               }
            }
         } else {
            if (a.length > 0 && a[0].equalsIgnoreCase("limpar")) {
               this.caixa.remove(pl.getUniqueId());
               this.salvar();
               pl.sendMessage(Component.text("Caixa de cartas vazia.", NamedTextColor.GRAY));
            } else {
               this.ler(pl, true);
            }

            return true;
         }
      } else {
         s.sendMessage("Só jogadores.");
         return true;
      }
   }

   private void ler(Player pl, boolean vazio) {
      List<String> l = this.caixa.get(pl.getUniqueId());
      if (l != null && !l.isEmpty()) {
         pl.sendMessage(Component.text("✉ Cartas (" + l.size() + ") — /cartas limpar apaga", NamedTextColor.GOLD));

         for (String c : l) {
            pl.sendMessage(Component.text(" " + c, NamedTextColor.WHITE));
         }
      } else {
         if (vazio) {
            pl.sendMessage(Component.text("Nenhuma carta.", NamedTextColor.GRAY));
         }
      }
   }

   @EventHandler
   public void entrou(PlayerJoinEvent e) {
      List<String> l = this.caixa.get(e.getPlayer().getUniqueId());
      if (l != null && !l.isEmpty()) {
         Bukkit.getScheduler().runTaskLater(this.p, () -> this.ler(e.getPlayer(), false), 60L);
      }
   }

   private void dica() {
      if (this.p.getConfig().getBoolean("dicas.ativo", true) && !Bukkit.getOnlinePlayers().isEmpty()) {
         List<String> l = this.p.getConfig().getStringList("dicas.lista");
         if (!l.isEmpty()) {
            String d = l.get(this.proximaDica++ % l.size());

            for (Player pl : Bukkit.getOnlinePlayers()) {
               pl.sendMessage(Component.text("Dica: " + d, NamedTextColor.DARK_AQUA));
            }
         }
      }
   }

   private void salvar() {
      YamlConfiguration y = new YamlConfiguration();

      for (Entry<UUID, List<String>> e : this.caixa.entrySet()) {
         if (!e.getValue().isEmpty()) {
            y.set(e.getKey().toString(), e.getValue());
         }
      }

      try {
         y.save(this.arquivo);
      } catch (Exception var4) {
         this.p.getLogger().warning("Não salvou correio.yml: " + var4.getMessage());
      }
   }
}
