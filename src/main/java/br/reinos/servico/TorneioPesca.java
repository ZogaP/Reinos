package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.bossbar.BossBar.Color;
import net.kyori.adventure.bossbar.BossBar.Overlay;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerFishEvent.State;
import org.bukkit.inventory.ItemStack;

public final class TorneioPesca implements Listener, CommandExecutor, TabCompleter {
   private static final String[] ESPECIES = new String[]{
      "Bacalhau Real", "Salmão das Corredeiras", "Peixe-Palhaço Dourado", "Baiacu Abissal", "Enguia Estelar", "Robalo Imperial", "Carpa de Cristal"
   };
   private final ReinosPlugin p;
   private boolean ativo = false;
   private long terminaEm = 0L;
   private int premioBase = 400;
   private BossBar barra = null;
   private final Map<UUID, TorneioPesca.Peixe> melhores = new HashMap<>();
   private final Map<UUID, String> nomes = new HashMap<>();

   public TorneioPesca(ReinosPlugin p) {
      this.p = p;
   }

   public void iniciar() {
      Bukkit.getPluginManager().registerEvents(this, this.p);
      Bukkit.getScheduler().runTaskTimer(this.p, this::tique, 20L, 20L);
   }

   public static TorneioPesca.Peixe rolarPeixe(double sorte01, int idxEspecie) {
      String esp = ESPECIES[Math.floorMod(idxEspecie, ESPECIES.length)];
      if (sorte01 >= 0.96) {
         return new TorneioPesca.Peixe(esp, "Lendário", NamedTextColor.GOLD, Math.round((20.0 + (sorte01 - 0.96) * 200.0) * 10.0) / 10.0);
      } else if (sorte01 >= 0.85) {
         return new TorneioPesca.Peixe(esp, "Épico", NamedTextColor.LIGHT_PURPLE, Math.round((14.5 + (sorte01 - 0.85) * 45.0) * 10.0) / 10.0);
      } else if (sorte01 >= 0.65) {
         return new TorneioPesca.Peixe(esp, "Raro", NamedTextColor.AQUA, Math.round((9.5 + (sorte01 - 0.65) * 25.0) * 10.0) / 10.0);
      } else {
         return sorte01 >= 0.35
            ? new TorneioPesca.Peixe(esp, "Incomum", NamedTextColor.GREEN, Math.round((4.5 + (sorte01 - 0.35) * 16.0) * 10.0) / 10.0)
            : new TorneioPesca.Peixe(esp, "Comum", NamedTextColor.WHITE, Math.round((1.0 + sorte01 * 10.0) * 10.0) / 10.0);
      }
   }

   private void abrir(int premio) {
      this.ativo = true;
      this.premioBase = Math.max(100, Math.min(5000, premio));
      this.terminaEm = System.currentTimeMillis() + 600000L;
      this.melhores.clear();
      this.nomes.clear();
      this.barra = BossBar.bossBar(
         (Component)Component.text("\ud83c\udfa3 TORNEIO DE PESCA · Prêmio: " + this.premioBase + " coroas!", NamedTextColor.AQUA),
         1.0F,
         Color.BLUE,
         Overlay.NOTCHED_10
      );
      Bukkit.broadcast(Component.text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.AQUA));
      Bukkit.broadcast(
         Component.text(" \ud83c\udfa3 TORNEIO DE PESCA ABERTO! (10 minutos · Prêmio: " + this.premioBase + " coroas + Runa!)", NamedTextColor.AQUA)
      );
      Bukkit.broadcast(Component.text(" Pesque em qualquer rio/mar para competir pelo maior peixe! Veja o placar em /pesca!", NamedTextColor.YELLOW));
      Bukkit.broadcast(Component.text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.AQUA));
   }

   private void tique() {
      if (this.ativo) {
         long falta = Math.max(0L, (this.terminaEm - System.currentTimeMillis()) / 1000L);
         if (this.barra != null) {
            this.barra.progress((float)Math.max(0.0, Math.min(1.0, falta / 600.0)));
            Entry<UUID, TorneioPesca.Peixe> lider = this.melhores.entrySet().stream().max(Comparator.comparingDouble(e -> e.getValue().pesoKg())).orElse(null);
            String lTxt = lider == null ? "Nenhuma captura ainda" : this.nomes.get(lider.getKey()) + " (" + lider.getValue().pesoKg() + " kg)";
            this.barra
               .name(
                  (Component)Component.text(
                     "\ud83c\udfa3 Torneio de Pesca · " + falta / 60L + ":" + String.format("%02d", falta % 60L) + " · Líder: " + lTxt, NamedTextColor.AQUA
                  )
               );

            for (Player pl : Bukkit.getOnlinePlayers()) {
               pl.showBossBar(this.barra);
            }
         }

         if (falta <= 0L) {
            this.encerrar();
         }
      }
   }

   private void encerrar() {
      this.ativo = false;
      if (this.barra != null) {
         for (Player pl : Bukkit.getOnlinePlayers()) {
            pl.hideBossBar(this.barra);
         }

         this.barra = null;
      }

      List<Entry<UUID, TorneioPesca.Peixe>> rank = this.melhores
         .entrySet()
         .stream()
         .sorted(Comparator.<Entry<UUID, TorneioPesca.Peixe>>comparingDouble(e -> e.getValue().pesoKg()).reversed())
         .limit(3L)
         .toList();
      Bukkit.broadcast(Component.text("━━━━ \ud83c\udfa3 FIM DO TORNEIO DE PESCA ━━━━", NamedTextColor.AQUA));
      if (rank.isEmpty()) {
         Bukkit.broadcast(Component.text("Ninguém fisgou um peixe nesta edição!", NamedTextColor.GRAY));
      } else {
         double[] fracs = new double[]{1.0, 0.5, 0.25};

         for (int i = 0; i < rank.size(); i++) {
            UUID u = rank.get(i).getKey();
            TorneioPesca.Peixe px = rank.get(i).getValue();
            int pr = (int)Math.round(this.premioBase * fracs[i]);
            String nome = this.nomes.getOrDefault(u, "?");
            Dados.Jogador j = this.p.armazem.jogador(u, nome);
            j.coroas += pr;
            Player on = Bukkit.getPlayer(u);
            if (i == 0 && on != null && this.p.runas != null) {
               on.getInventory().addItem(new ItemStack[]{this.p.runas.criarPedraAleatoria()});
            }

            Bukkit.broadcast(
               Component.text(
                  " #"
                     + (i + 1)
                     + " "
                     + nome
                     + " — "
                     + px.especie()
                     + " "
                     + px.raridade()
                     + " ("
                     + px.pesoKg()
                     + " kg) → +"
                     + pr
                     + " coroas"
                     + (i == 0 ? " + Pedra Rúnica!" : "!"),
                  px.cor()
               )
            );
         }

         this.p.armazem.salvar();
      }
   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void pescar(PlayerFishEvent e) {
      if (this.ativo && e.getState() == State.CAUGHT_FISH) {
         Player pl = e.getPlayer();
         TorneioPesca.Peixe px = rolarPeixe(ThreadLocalRandom.current().nextDouble(), ThreadLocalRandom.current().nextInt(ESPECIES.length));
         this.nomes.put(pl.getUniqueId(), pl.getName());
         pl.sendMessage(Component.text("\ud83c\udfa3 Você fisgou: " + px.especie() + " [" + px.raridade() + "] — " + px.pesoKg() + " kg!", px.cor()));
         TorneioPesca.Peixe anterior = this.melhores.get(pl.getUniqueId());
         if (anterior == null || px.pesoKg() > anterior.pesoKg()) {
            double recordeGlobal = this.melhores.values().stream().mapToDouble(TorneioPesca.Peixe::pesoKg).max().orElse(0.0);
            this.melhores.put(pl.getUniqueId(), px);
            if (px.pesoKg() > recordeGlobal) {
               Bukkit.broadcast(
                  Component.text(
                     "\ud83c\udfa3 NOVO RECORDE NO TORNEIO! "
                        + pl.getName()
                        + " fisgou um(a) "
                        + px.especie()
                        + " "
                        + px.raridade()
                        + " de "
                        + px.pesoKg()
                        + " kg!",
                     px.cor()
                  )
               );
            }
         }
      }
   }

   @Override
   public boolean onCommand(CommandSender s, Command cmd, String label, String[] args) {
      if (args.length < 1 || !args[0].equalsIgnoreCase("abrir")) {
         s.sendMessage(Component.text("━━━━ \ud83c\udfa3 Torneio de Pesca ━━━━", NamedTextColor.AQUA));
         if (!this.ativo) {
            s.sendMessage(Component.text("Nenhum torneio aberto agora. Use /pesca abrir para começar um de 10 minutos!", NamedTextColor.GRAY));
            return true;
         } else {
            List<Entry<UUID, TorneioPesca.Peixe>> top = this.melhores
               .entrySet()
               .stream()
               .sorted(Comparator.<Entry<UUID, TorneioPesca.Peixe>>comparingDouble(ex -> ((TorneioPesca.Peixe)ex.getValue()).pesoKg()).reversed())
               .limit(5L)
               .toList();
            if (top.isEmpty()) {
               s.sendMessage(Component.text("Nenhum peixe fisgado ainda!", NamedTextColor.YELLOW));
            }

            int pos = 1;

            for (Entry<UUID, TorneioPesca.Peixe> e : top) {
               s.sendMessage(
                  Component.text(
                     " #"
                        + pos++
                        + " "
                        + this.nomes.getOrDefault(e.getKey(), "?")
                        + " — "
                        + e.getValue().especie()
                        + " ("
                        + e.getValue().pesoKg()
                        + " kg · "
                        + e.getValue().raridade()
                        + ")",
                     e.getValue().cor()
                  )
               );
            }

            return true;
         }
      } else if (this.ativo) {
         s.sendMessage(Component.text("Já há um Torneio de Pesca em andamento!", NamedTextColor.RED));
         return true;
      } else {
         int pr = 400;
         if (args.length >= 2 && s.hasPermission("reinos.admin")) {
            try {
               pr = Integer.parseInt(args[1]);
            } catch (NumberFormatException var9) {
            }
         }

         this.abrir(pr);
         return true;
      }
   }

   @Override
   public List<String> onTabComplete(CommandSender s, Command cmd, String alias, String[] args) {
      return args.length == 1 ? List.of("abrir") : List.of();
   }

   public record Peixe(String especie, String raridade, TextColor cor, double pesoKg) {
   }
}
