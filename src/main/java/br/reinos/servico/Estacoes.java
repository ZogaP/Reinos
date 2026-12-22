package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.GameRule;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.World.Environment;
import org.bukkit.block.Block;
import org.bukkit.block.data.Ageable;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockGrowEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public final class Estacoes implements Listener, CommandExecutor, TabCompleter {
   private static final Set<Material> PLANTACOES = Set.of(
      Material.WHEAT, Material.CARROTS, Material.POTATOES, Material.BEETROOTS, Material.NETHER_WART, Material.COCOA, Material.SWEET_BERRY_BUSH
   );
   private static final Material[] SEMENTES_RARAS = new Material[]{
      Material.MELON_SEEDS, Material.PUMPKIN_SEEDS, Material.BEETROOT_SEEDS, Material.TORCHFLOWER_SEEDS, Material.PITCHER_POD, Material.COCOA_BEANS
   };
   private final ReinosPlugin p;
   private Estacoes.Estacao forcaManual = null;
   private Estacoes.Estacao ultimaAnunciada = null;
   private long ultimoDiaInvernoConsumido = -1L;
   private boolean frearNoite = false;

   public Estacoes(ReinosPlugin p) {
      this.p = p;
   }

   public void iniciar() {
      Bukkit.getPluginManager().registerEvents(this, this.p);
      this.ultimaAnunciada = this.atual();
      Bukkit.getScheduler().runTaskTimer(this.p, this::tique, 40L, 40L);
   }

   public int diasPorEstacao() {
      return Math.max(1, this.p.getConfig().getInt("estacoes.dias-por-estacao", 4));
   }

   private World mundoPrincipal() {
      for (World w : Bukkit.getWorlds()) {
         if (w.getEnvironment() == Environment.NORMAL) {
            return w;
         }
      }

      return Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().get(0);
   }

   public static Estacoes.Estacao calcular(long diaJogo, int diasPorEstacao) {
      int d = Math.max(1, diasPorEstacao);
      long idx = Math.floorDiv(Math.max(0L, diaJogo), d) % 4L;
      return Estacoes.Estacao.values()[(int)idx];
   }

   public long diaJogoAtual() {
      World w = this.mundoPrincipal();
      return w == null ? 0L : Math.max(0L, w.getFullTime() / 24000L);
   }

   public int diaNaEstacao() {
      return (int)(this.diaJogoAtual() % this.diasPorEstacao()) + 1;
   }

   public Estacoes.Estacao atual() {
      return this.forcaManual != null ? this.forcaManual : calcular(this.diaJogoAtual(), this.diasPorEstacao());
   }

   public double multComercio() {
      return this.atual() == Estacoes.Estacao.VERAO ? 1.2 : 1.0;
   }

   public int multColheita() {
      return this.atual() == Estacoes.Estacao.OUTONO ? 2 : 1;
   }

   private void tique() {
      World w = this.mundoPrincipal();
      if (w != null) {
         Estacoes.Estacao e = this.atual();
         if (this.ultimaAnunciada != e) {
            this.ultimaAnunciada = e;
            this.anunciarEstacao(e);
         }

         if (e == Estacoes.Estacao.INVERNO && Racas.noite(w)) {
            this.frearNoite = !this.frearNoite;
            if (this.frearNoite && Boolean.TRUE.equals(w.getGameRuleValue(GameRule.DO_DAYLIGHT_CYCLE))) {
               long t = w.getTime();
               if (t > 13200L && t < 22800L) {
                  w.setTime(t - 20L);
               }
            }
         }

         if (e == Estacoes.Estacao.VERAO && !Racas.noite(w)) {
            for (Player pl : Bukkit.getOnlinePlayers()) {
               if (pl.getGameMode() == GameMode.SURVIVAL && pl.getWorld().equals(w)) {
                  Dados.Jogador j = this.p.armazem.jogadores.get(pl.getUniqueId());
                  if (j != null
                     && j.raca != null
                     && (j.raca.queimaNoSol() || j.raca == Raca.ELFO_SOMBRIO)
                     && pl.getLocation().getBlock().getLightFromSky() >= 14
                     && !pl.isInWater()
                     && (this.p.climaLocal == null || !this.p.climaLocal.protegidoDoSol(pl.getLocation()))
                     && (this.p.runas == null || !this.p.runas.temRunaArmadura(pl, Runas.TipoRuna.ESCUDO_SOLAR))) {
                     pl.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, 65, 0, true, false, false));
                     if (j.raca.queimaNoSol() && pl.getFireTicks() < 40) {
                        pl.setFireTicks(60);
                     }
                  }
               }
            }
         }

         if (e == Estacoes.Estacao.INVERNO) {
            long dia = this.diaJogoAtual();
            if (this.ultimoDiaInvernoConsumido != dia) {
               this.ultimoDiaInvernoConsumido = dia;
               this.consumoInvernoVilas();
            }
         }
      }
   }

   private void consumoInvernoVilas() {
      for (Dados.Reino r : this.p.armazem.reinos.values()) {
         if (!r.npc && r.cidadaos() > 0) {
            int precisar = Math.max(2, r.cidadaos() * 2);
            int disponivel = this.p.estoqueBau != null ? this.p.estoqueBau.totalDisponivel(r, "comida") : r.estoque.getOrDefault("comida", 0);
            if (disponivel >= precisar) {
               if (this.p.estoqueBau != null) {
                  this.p.estoqueBau.retirar(r, "comida", precisar);
               } else {
                  r.estoque.put("comida", Math.max(0, disponivel - precisar));
               }

               this.avisarReino(
                  r, Component.text("❄ Inverno: a vila consumiu " + precisar + " alimentos do estoque e manteve o povo aquecido!", NamedTextColor.AQUA)
               );
            } else {
               if (this.p.estoqueBau != null && disponivel > 0) {
                  this.p.estoqueBau.retirar(r, "comida", disponivel);
               }

               r.estoque.put("comida", 0);
               r.lealdade = Math.max(10, r.lealdade - 8);
               this.avisarReino(
                  r,
                  Component.text(
                     "❄ Inverno rigoroso! Faltou comida no estoque de " + r.nome + " (precisava de " + precisar + "). Lealdade caiu -8% (" + r.lealdade + "%).",
                     NamedTextColor.RED
                  )
               );
            }
         }
      }

      this.p.armazem.salvar();
   }

   private void avisarReino(Dados.Reino r, Component msg) {
      for (UUID u : r.membros) {
         Player pl = Bukkit.getPlayer(u);
         if (pl != null) {
            pl.sendMessage(msg);
         }
      }
   }

   private void anunciarEstacao(Estacoes.Estacao e) {
      Component titulo = Component.text(e.icone + " " + e.nome, e.cor);
      Component sub = Component.text(e.resumo, NamedTextColor.GRAY);

      for (Player pl : Bukkit.getOnlinePlayers()) {
         pl.showTitle(Title.title(titulo, sub));
         pl.sendMessage(Component.text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.DARK_GRAY));
         pl.sendMessage(Component.text("  " + e.icone + " Chegou a estação: " + e.nome + "!", e.cor));
         pl.sendMessage(Component.text("  " + e.resumo, NamedTextColor.GRAY));
         pl.sendMessage(Component.text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.DARK_GRAY));
         pl.playSound(pl.getLocation(), Sound.BLOCK_BELL_USE, 0.7F, e == Estacoes.Estacao.INVERNO ? 0.75F : 1.15F);
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void crescer(BlockGrowEvent e) {
      if (e.getNewState().getBlockData() instanceof Ageable ag) {
         Estacoes.Estacao st = this.atual();
         if (st == Estacoes.Estacao.INVERNO) {
            if (ThreadLocalRandom.current().nextBoolean()) {
               e.setCancelled(true);
            }
         } else if (st == Estacoes.Estacao.PRIMAVERA && ag.getAge() < ag.getMaximumAge() && ThreadLocalRandom.current().nextBoolean()) {
            ag.setAge(Math.min(ag.getMaximumAge(), ag.getAge() + 1));
            e.getNewState().setBlockData(ag);
         }
      }
   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void quebrarPlanta(BlockBreakEvent e) {
      Player pl = e.getPlayer();
      if (pl.getGameMode() == GameMode.SURVIVAL) {
         Block b = e.getBlock();
         Material m = b.getType();
         Estacoes.Estacao st = this.atual();
         if (st == Estacoes.Estacao.PRIMAVERA
            && (m == Material.SHORT_GRASS || m == Material.TALL_GRASS || PLANTACOES.contains(m))
            && ThreadLocalRandom.current().nextDouble() < 0.08) {
            Material seed = SEMENTES_RARAS[ThreadLocalRandom.current().nextInt(SEMENTES_RARAS.length)];
            b.getWorld().dropItemNaturally(b.getLocation().add(0.5, 0.5, 0.5), new ItemStack(seed, 1));
         }

         boolean madura = false;
         if (b.getBlockData() instanceof Ageable ag && PLANTACOES.contains(m) && ag.getAge() >= ag.getMaximumAge()) {
            madura = true;
         } else if (m == Material.MELON || m == Material.PUMPKIN) {
            madura = true;
         }

         if (madura) {
            if (st == Estacoes.Estacao.OUTONO) {
               for (ItemStack d : b.getDrops(pl.getInventory().getItemInMainHand(), pl)) {
                  if (d != null && !d.getType().isAir()) {
                     b.getWorld().dropItemNaturally(b.getLocation().add(0.5, 0.5, 0.5), d.clone());
                  }
               }
            }

            if (this.p.contratos != null) {
               this.p.contratos.registrarProgresso(pl, ContratosTorneio.TipoContrato.COLHEITA, st == Estacoes.Estacao.OUTONO ? 2 : 1);
            }
         }
      }
   }

   @Override
   public boolean onCommand(CommandSender s, Command cmd, String label, String[] args) {
      if (args.length < 2 || !args[0].equalsIgnoreCase("definir")) {
         Estacoes.Estacao e = this.atual();
         s.sendMessage(Component.text("━━━━ " + e.icone + " Estação Atual: " + e.nome + " ━━━━", e.cor));
         s.sendMessage(Component.text(e.resumo, NamedTextColor.GRAY));
         if (this.forcaManual != null) {
            s.sendMessage(Component.text("Modo manual ativo (admin).", NamedTextColor.YELLOW));
         } else {
            int falta = this.diasPorEstacao() - this.diaNaEstacao() + 1;
            Estacoes.Estacao prox = Estacoes.Estacao.values()[(e.ordinal() + 1) % 4];
            s.sendMessage(
               Component.text(
                  "Dia "
                     + this.diaNaEstacao()
                     + "/"
                     + this.diasPorEstacao()
                     + " desta estação · Próxima: "
                     + prox.icone
                     + " "
                     + prox.nome
                     + " (em "
                     + falta
                     + " dia(s) de jogo).",
                  NamedTextColor.AQUA
               )
            );
         }

         return true;
      } else if (!s.hasPermission("reinos.admin")) {
         s.sendMessage(Component.text("Apenas administradores podem alterar a estação.", NamedTextColor.RED));
         return true;
      } else if (args[1].equalsIgnoreCase("auto")) {
         this.forcaManual = null;
         this.ultimaAnunciada = this.atual();
         s.sendMessage(Component.text("Estação voltou para o ciclo automático: " + this.ultimaAnunciada.nome, NamedTextColor.GREEN));
         return true;
      } else {
         try {
            Estacoes.Estacao nova = Estacoes.Estacao.valueOf(args[1].toUpperCase(Locale.ROOT));
            this.forcaManual = nova;
            this.ultimaAnunciada = nova;
            this.anunciarEstacao(nova);
            s.sendMessage(
               Component.text("Estação definida manualmente para " + nova.nome + " (use /estacao definir auto para voltar ao ciclo).", NamedTextColor.GOLD)
            );
         } catch (IllegalArgumentException var8) {
            s.sendMessage(Component.text("Use: primavera, verao, outono, inverno ou auto.", NamedTextColor.RED));
         }

         return true;
      }
   }

   @Override
   public List<String> onTabComplete(CommandSender s, Command cmd, String alias, String[] args) {
      if (!s.hasPermission("reinos.admin")) {
         return List.of();
      } else if (args.length == 1) {
         return List.of("definir");
      } else if (args.length == 2 && args[0].equalsIgnoreCase("definir")) {
         String pref = args[1].toLowerCase(Locale.ROOT);
         return List.of("primavera", "verao", "outono", "inverno", "auto").stream().filter(v -> v.startsWith(pref)).toList();
      } else {
         return List.of();
      }
   }

   public static enum Estacao {
      PRIMAVERA("Primavera", "\ud83c\udf38", TextColor.color(8054146), "Plantações crescem 2x mais rápido e caem mais sementes raras."),
      VERAO("Verão", "☀", TextColor.color(16758531), "Sol mais intenso (proteja-se com Obelisco do Eclipse!) e mercadores/caravanas pagam +20%."),
      OUTONO("Outono", "\ud83c\udf42", TextColor.color(16483584), "Colheita dobrada (2x drops)! Hora de encher o Baú de Estoque antes do Inverno."),
      INVERNO("Inverno", "❄", TextColor.color(9358054), "Noites mais longas, plantações mais lentas e o povo consome mais comida.");

      public final String nome;
      public final String icone;
      public final TextColor cor;
      public final String resumo;

      private Estacao(String nome, String icone, TextColor cor, String resumo) {
         this.nome = nome;
         this.icone = icone;
         this.cor = cor;
         this.resumo = resumo;
      }
   }
}
