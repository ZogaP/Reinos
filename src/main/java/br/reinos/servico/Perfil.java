package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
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
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class Perfil implements CommandExecutor, Listener {
   private final ReinosPlugin p;
   private final File arquivo;
   private final Map<UUID, long[]> stats = new HashMap<>();
   private final Map<UUID, String> nomes = new HashMap<>();
   private final Map<UUID, Double> cabecas = new HashMap<>();
   private final Map<UUID, Long> entrou = new HashMap<>();
   private boolean sujo;

   public Perfil(ReinosPlugin p) {
      this.p = p;
      this.arquivo = new File(p.getDataFolder(), "perfil.yml");
      this.carregar();

      for (Player pl : Bukkit.getOnlinePlayers()) {
         this.entrou.put(pl.getUniqueId(), System.currentTimeMillis());
         this.nomes.put(pl.getUniqueId(), pl.getName());
      }

      Bukkit.getScheduler().runTaskTimer(p, () -> {
         if (this.sujo) {
            this.salvar();
         }
      }, 1200L, 1200L);
   }

   private long[] de(UUID u) {
      return this.stats.computeIfAbsent(u, k -> new long[Perfil.Stat.values().length]);
   }

   public void somar(UUID u, Perfil.Stat s, long v) {
      this.de(u)[s.ordinal()] += v;
      this.sujo = true;
   }

   @EventHandler
   public void entrar(PlayerJoinEvent e) {
      this.entrou.put(e.getPlayer().getUniqueId(), System.currentTimeMillis());
      this.nomes.put(e.getPlayer().getUniqueId(), e.getPlayer().getName());
   }

   @EventHandler
   public void sair(PlayerQuitEvent e) {
      Long t = this.entrou.remove(e.getPlayer().getUniqueId());
      if (t != null) {
         this.somar(e.getPlayer().getUniqueId(), Perfil.Stat.TEMPO, (System.currentTimeMillis() - t) / 60000L);
      }
   }

   @EventHandler(
      priority = EventPriority.MONITOR
   )
   public void morte(PlayerDeathEvent e) {
      Player morto = e.getEntity();
      Player matador = morto.getKiller();
      this.somar(morto.getUniqueId(), Perfil.Stat.MORTES, 1L);
      if (matador != null && matador != morto) {
         this.somar(matador.getUniqueId(), Perfil.Stat.PVP, 1L);
         Double premio = this.cabecas.get(morto.getUniqueId());
         if (premio != null) {
            Dados.Reino rm = this.p.armazem.reinoDe(morto.getUniqueId());
            if (rm == null || rm != this.p.armazem.reinoDe(matador.getUniqueId())) {
               this.cabecas.remove(morto.getUniqueId());
               Dados.Jogador var10000 = this.p.armazem.jogador(matador.getUniqueId(), matador.getName());
               var10000.coroas = var10000.coroas + premio;
               this.somar(matador.getUniqueId(), Perfil.Stat.RECOMPENSAS, Math.round(premio));
               this.p.armazem.salvar();
               this.salvar();
               Bukkit.broadcast(
                  Component.text(
                     "☠ " + matador.getName() + " cobrou a recompensa de " + Painel.formatar(premio) + " coroas pela cabeça de " + morto.getName() + ".",
                     NamedTextColor.GOLD
                  )
               );
            }
         }
      }
   }

   @EventHandler(
      priority = EventPriority.MONITOR
   )
   public void abate(EntityDeathEvent e) {
      if (e.getEntity() instanceof Monster && e.getEntity().getKiller() != null) {
         this.somar(e.getEntity().getKiller().getUniqueId(), Perfil.Stat.MONSTROS, 1L);
      }
   }

   @Override
   public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
      if (cmd.getName().equalsIgnoreCase("recompensa")) {
         return this.recompensa(s, a);
      } else if (a.length > 0 && a[0].equalsIgnoreCase("top")) {
         this.top(s, a.length > 1 ? a[1] : "pvp");
         return true;
      } else {
         UUID alvo;
         String nome;
         if (a.length > 0) {
            OfflinePlayer o = Bukkit.getOfflinePlayerIfCached(a[0]);
            if (o == null) {
               s.sendMessage(Component.text("Jogador não encontrado: " + a[0], NamedTextColor.RED));
               return true;
            }

            alvo = o.getUniqueId();
            nome = o.getName();
         } else {
            if (!(s instanceof Player pl)) {
               s.sendMessage("Use /perfil <jogador>.");
               return true;
            }

            alvo = pl.getUniqueId();
            nome = pl.getName();
         }

         long[] v = (long[])this.de(alvo).clone();
         Long t = this.entrou.get(alvo);
         if (t != null) {
            v[Perfil.Stat.TEMPO.ordinal()] += (System.currentTimeMillis() - t) / 60000L;
         }

         Dados.Reino r = this.p.armazem.reinoDe(alvo);
         s.sendMessage(Component.text("— " + nome + (r != null ? " · " + r.nome : "") + " —", NamedTextColor.GOLD));

         for (Perfil.Stat st : Perfil.Stat.values()) {
            String valor = st == Perfil.Stat.TEMPO ? horas(v[st.ordinal()]) : String.valueOf(v[st.ordinal()]);
            s.sendMessage(Component.textOfChildren(Component.text(" " + rotulo(st) + ": ", NamedTextColor.GRAY), Component.text(valor, NamedTextColor.WHITE)));
         }

         Double c = this.cabecas.get(alvo);
         if (c != null) {
            s.sendMessage(Component.text(" Recompensa pela cabeça: " + Painel.formatar(c) + " coroas", NamedTextColor.RED));
         }

         return true;
      }
   }

   private static String rotulo(Perfil.Stat st) {
      String n = st.nome;
      return Character.toUpperCase(n.charAt(0)) + n.substring(1);
   }

   private static String horas(long min) {
      return min < 60L ? min + " min" : min / 60L + " h " + min % 60L + " min";
   }

   private void top(CommandSender s, String qual) {
      String l = qual.toLowerCase(Locale.ROOT);

      Perfil.Stat st = switch (l) {
         case "monstros" -> Perfil.Stat.MONSTROS;
         case "tempo" -> Perfil.Stat.TEMPO;
         case "vendas" -> Perfil.Stat.VENDAS;
         case "duelos" -> Perfil.Stat.DUELOS;
         default -> Perfil.Stat.PVP;
      };
      List<Entry<UUID, long[]>> lista = new ArrayList<>(this.stats.entrySet());
      lista.sort((x, y) -> Long.compare(y.getValue()[st.ordinal()], x.getValue()[st.ordinal()]));
      s.sendMessage(Component.text("— Top 10: " + st.nome + " —", NamedTextColor.GOLD));

      for (int i = 0; i < Math.min(10, lista.size()); i++) {
         long v = lista.get(i).getValue()[st.ordinal()];
         if (v <= 0L) {
            break;
         }

         String n = this.nomes.getOrDefault(lista.get(i).getKey(), "?");
         s.sendMessage(
            Component.text(i + 1 + ". " + n + " — " + (st == Perfil.Stat.TEMPO ? horas(v) : v), i < 3 ? NamedTextColor.YELLOW : NamedTextColor.WHITE)
         );
      }

      s.sendMessage(Component.text("Outros: /perfil top pvp | monstros | tempo | vendas | duelos", NamedTextColor.DARK_GRAY));
   }

   private boolean recompensa(CommandSender s, String[] a) {
      if (a.length == 0 || a[0].equalsIgnoreCase("lista")) {
         s.sendMessage(Component.text("— Cabeças com recompensa —", NamedTextColor.GOLD));
         if (this.cabecas.isEmpty()) {
            s.sendMessage(Component.text("Nenhuma.", NamedTextColor.GRAY));
         }

         this.cabecas
            .entrySet()
            .stream()
            .sorted((x, y) -> Double.compare(y.getValue(), x.getValue()))
            .limit(15L)
            .forEach(
               c -> s.sendMessage(
                  Component.text(this.nomes.getOrDefault(c.getKey(), "?") + " — " + Painel.formatar(c.getValue()) + " coroas", NamedTextColor.WHITE)
               )
            );
         return true;
      } else if (s instanceof Player pl) {
         if (!this.p.getConfig().getBoolean("recompensa.ativo", true)) {
            pl.sendMessage(Component.text("Recompensas estão desligadas.", NamedTextColor.GRAY));
            return true;
         } else if (a.length < 2) {
            pl.sendMessage(Component.text("Use /recompensa <jogador> <valor>.", NamedTextColor.RED));
            return true;
         } else {
            OfflinePlayer alvo = Bukkit.getOfflinePlayerIfCached(a[0]);
            if (alvo != null && !alvo.getUniqueId().equals(pl.getUniqueId())) {
               double valor;
               try {
                  valor = Math.floor(Double.parseDouble(a[1].replace(',', '.')));
               } catch (NumberFormatException var10) {
                  valor = -1.0;
               }

               double minimo = this.p.getConfig().getDouble("recompensa.minimo", 50.0);
               if (valor >= minimo && valor <= 1000000.0) {
                  Dados.Jogador j = this.p.armazem.jogador(pl.getUniqueId(), pl.getName());
                  if (j.coroas < valor) {
                     pl.sendMessage(Component.text("Você tem só " + Painel.formatar(j.coroas) + " coroas.", NamedTextColor.RED));
                     return true;
                  } else {
                     j.coroas -= valor;
                     this.cabecas.merge(alvo.getUniqueId(), valor, Double::sum);
                     this.nomes.put(alvo.getUniqueId(), alvo.getName());
                     this.p.armazem.salvar();
                     this.salvar();
                     Bukkit.broadcast(
                        Component.text(
                           "☠ "
                              + pl.getName()
                              + " pôs "
                              + Painel.formatar(valor)
                              + " coroas pela cabeça de "
                              + alvo.getName()
                              + " (total "
                              + Painel.formatar(this.cabecas.get(alvo.getUniqueId()))
                              + ").",
                           NamedTextColor.RED
                        )
                     );
                     return true;
                  }
               } else {
                  pl.sendMessage(Component.text("Valor de " + Painel.formatar(minimo) + " a 1.000.000 coroas.", NamedTextColor.RED));
                  return true;
               }
            } else {
               pl.sendMessage(Component.text("Jogador inválido.", NamedTextColor.RED));
               return true;
            }
         }
      } else {
         s.sendMessage("Só jogadores.");
         return true;
      }
   }

   private void carregar() {
      YamlConfiguration y = YamlConfiguration.loadConfiguration(this.arquivo);
      ConfigurationSection sj = y.getConfigurationSection("jogadores");
      if (sj != null) {
         for (String k : sj.getKeys(false)) {
            try {
               UUID u = UUID.fromString(k);
               this.nomes.put(u, sj.getString(k + ".nome", "?"));
               long[] v = this.de(u);

               for (Perfil.Stat st : Perfil.Stat.values()) {
                  v[st.ordinal()] = sj.getLong(k + "." + st.name().toLowerCase(Locale.ROOT));
               }
            } catch (IllegalArgumentException var12) {
            }
         }
      }

      ConfigurationSection sc = y.getConfigurationSection("recompensas");
      if (sc != null) {
         for (String k : sc.getKeys(false)) {
            try {
               this.cabecas.put(UUID.fromString(k), sc.getDouble(k));
            } catch (IllegalArgumentException var11) {
            }
         }
      }
   }

   public void salvar() {
      YamlConfiguration y = new YamlConfiguration();

      for (Entry<UUID, long[]> e : this.stats.entrySet()) {
         String k = "jogadores." + e.getKey();
         y.set(k + ".nome", this.nomes.getOrDefault(e.getKey(), "?"));

         for (Perfil.Stat st : Perfil.Stat.values()) {
            y.set(k + "." + st.name().toLowerCase(Locale.ROOT), e.getValue()[st.ordinal()]);
         }
      }

      for (Entry<UUID, Double> c : this.cabecas.entrySet()) {
         y.set("recompensas." + c.getKey(), c.getValue());
      }

      try {
         y.save(this.arquivo);
         this.sujo = false;
      } catch (Exception var9) {
         this.p.getLogger().warning("Não salvou perfil.yml: " + var9.getMessage());
      }
   }

   public void encerrar() {
      for (Player pl : Bukkit.getOnlinePlayers()) {
         Long t = this.entrou.remove(pl.getUniqueId());
         if (t != null) {
            this.somar(pl.getUniqueId(), Perfil.Stat.TEMPO, (System.currentTimeMillis() - t) / 60000L);
         }
      }

      this.salvar();
   }

   public static enum Stat {
      PVP("abates PvP"),
      MORTES("mortes"),
      MONSTROS("monstros"),
      TEMPO("minutos jogados"),
      VENDAS("vendas no mercado"),
      RECOMPENSAS("coroas de recompensa"),
      DUELOS("duelos vencidos");

      final String nome;

      private Stat(String nome) {
         this.nome = nome;
      }
   }
}
