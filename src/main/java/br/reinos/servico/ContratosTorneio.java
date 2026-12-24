package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.dados.ArquivoAtomico;
import br.reinos.dados.ArquivoDuravel;
import br.reinos.dados.PremioContrato;
import br.reinos.modelo.Dados;
import java.io.File;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.logging.Level;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class ContratosTorneio implements Listener, CommandExecutor, TabCompleter {
   private static final long DURACAO_SEMANA_MS = 604800000L;
   private static final int PREMIO_CONTRATO = 1500;
   private final ReinosPlugin p;
   private final File arquivo;
   public ContratosTorneio.TipoContrato contratoAtual = ContratosTorneio.TipoContrato.CACADA;
   public long inicioContratoMs = System.currentTimeMillis();
   public final Map<String, Integer> pontosReino = new HashMap<>();
   private final Set<String> abatesDaSemana = new HashSet<>();
   private PremioContrato premioPendente;
   private boolean pendenciaConfirmada;
   private boolean dadosCarregados;
   public String reinoCampeaoId = null;
   private boolean inscricoesAbertas = false;
   private boolean emAndamento = false;
   private int premioTorneio = 500;
   private final List<UUID> inscritos = new ArrayList<>();
   private final Queue<UUID> filaRodada = new ArrayDeque<>();
   private final List<UUID> proximaRodada = new ArrayList<>();
   private int numeroRodada = 0;
   private UUID lutaA = null;
   private UUID lutaB = null;
   private long lutaInicioMs = 0L;
   private final Map<UUID, Location> retornoPos = new HashMap<>();

   public ContratosTorneio(ReinosPlugin p) {
      this.p = p;
      this.arquivo = new File(p.getDataFolder(), "contratos.yml");
   }

   public void iniciar() {
      this.carregar();
      this.recuperarPagamento();
      Bukkit.getScheduler().runTaskTimer(this.p, this::recuperarPagamento, 100L, 100L);
      Bukkit.getPluginManager().registerEvents(this, this.p);
      Bukkit.getScheduler().runTaskTimer(this.p, this::tique, 40L, 40L);
   }

   public boolean ehCampeaoSemanal(Dados.Reino r) {
      return r != null && r.id.equals(this.reinoCampeaoId);
   }

   public void registrarProgresso(Player pl, ContratosTorneio.TipoContrato tipo, int qtd) {
      if (pl != null && tipo == this.contratoAtual && qtd > 0) {
         Dados.Reino r = this.p.armazem.reinoDe(pl.getUniqueId());
         if (r != null && !r.npc) {
            this.pontosReino.merge(r.id, qtd, Integer::sum);
         }
      }
   }

   private void tique() {
      long agora = System.currentTimeMillis();
      if (this.premioPendente == null && agora - this.inicioContratoMs >= DURACAO_SEMANA_MS) {
         this.encerrarEGirarContrato();
      }

      if (this.emAndamento && this.lutaA != null && this.lutaB != null && agora - this.lutaInicioMs > 180000L) {
         Player pa = Bukkit.getPlayer(this.lutaA);
         Player pb = Bukkit.getPlayer(this.lutaB);
         if (pa == null && pb != null) {
            this.finalizarLuta(this.lutaB, "desistência");
         } else if (pb == null && pa != null) {
            this.finalizarLuta(this.lutaA, "desistência");
         } else if (pa != null && pb != null) {
            UUID win = pa.getHealth() >= pb.getHealth() ? this.lutaA : this.lutaB;
            this.finalizarLuta(win, "decisão por vida restante");
         }
      }
   }

   public void encerrarEGirarContrato() {
      if (!Bukkit.isPrimaryThread()) {
         throw new IllegalStateException("O fechamento do contrato deve rodar na thread principal");
      }
      if (!this.dadosCarregados || this.premioPendente != null) {
         return;
      }

      String vencId = this.pontosReino
         .entrySet()
         .stream()
         .filter(e -> {
            Dados.Reino reino = this.p.armazem.reinos.get(e.getKey());
            return reino != null && !reino.npc && e.getValue() > 0;
         })
         .max(Entry.comparingByValue())
         .map(Entry::getKey)
         .orElse(null);
      TipoContrato anterior = this.contratoAtual;
      long inicioAnterior = this.inicioContratoMs;
      String campeaoAnterior = this.reinoCampeaoId;
      Map<String, Integer> pontosAnteriores = new HashMap<>(this.pontosReino);
      Set<String> abatesAnteriores = new HashSet<>(this.abatesDaSemana);
      TipoContrato[] vals = TipoContrato.values();
      this.contratoAtual = vals[(anterior.ordinal() + 1) % vals.length];
      this.inicioContratoMs = System.currentTimeMillis();
      if (vencId != null) {
         Dados.Reino venc = this.p.armazem.reinos.get(vencId);
         this.reinoCampeaoId = vencId;
         this.premioPendente = new PremioContrato(UUID.randomUUID(), vencId, venc.fundadoEm, PREMIO_CONTRATO);
         this.pendenciaConfirmada = false;
      }
      this.pontosReino.clear();
      this.abatesDaSemana.clear();
      try {
         this.gravarEstado(this.premioPendente != null);
         this.pendenciaConfirmada = this.premioPendente != null;
      } catch (ArquivoDuravel.SubstituicaoSemConfirmacao erro) {
         this.p.getLogger().log(Level.WARNING, "Fechamento do contrato aguarda confirmação da gravação", erro);
         return;
      } catch (IOException erro) {
         this.contratoAtual = anterior;
         this.inicioContratoMs = inicioAnterior;
         this.reinoCampeaoId = campeaoAnterior;
         this.pontosReino.putAll(pontosAnteriores);
         this.abatesDaSemana.addAll(abatesAnteriores);
         this.premioPendente = null;
         this.p.getLogger().log(Level.WARNING, "Falha ao salvar o fechamento do contrato", erro);
         return;
      }

      if (vencId != null) {
         Bukkit.broadcast(Component.text("🏆 Contrato encerrado: " + anterior.titulo + ". Reino campeão: "
            + this.p.armazem.reinos.get(vencId).nome + "!", NamedTextColor.GOLD));
         this.recuperarPagamento();
      }

      Bukkit.broadcast(
         Component.text(
            "\ud83d\udcdc Novo Contrato Semanal iniciado: "
               + this.contratoAtual.titulo
               + " — "
               + this.contratoAtual.objetivo
               + "! Veja o ranking em /contrato.",
            NamedTextColor.AQUA
         )
      );
   }

   private void recuperarPagamento() {
      PremioContrato premio = this.premioPendente;
      if (premio == null) {
         return;
      }
      try {
         if (!this.pendenciaConfirmada) {
            this.gravarEstado(true);
            this.pendenciaConfirmada = true;
         }
         this.p.armazem.creditarPremioContrato(premio);
         this.premioPendente = null;
         try {
            this.gravarEstado(true);
         } catch (IOException erro) {
            this.premioPendente = premio;
            throw erro;
         }
         this.pendenciaConfirmada = false;
         Bukkit.broadcast(Component.text("Prêmio do contrato creditado ao reino " + premio.reino() + " (+"
            + premio.coroas() + " coroas no tesouro).", NamedTextColor.YELLOW));
      } catch (IOException erro) {
         this.p.getLogger().log(Level.WARNING, "Prêmio do contrato pendente: " + premio.id(), erro);
      }
   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void abateMonstro(EntityDeathEvent e) {
      if (!this.dadosCarregados || this.contratoAtual != TipoContrato.CACADA || System.currentTimeMillis() - this.inicioContratoMs >= DURACAO_SEMANA_MS
         || !(e.getEntity() instanceof Monster monstro) || !(e.getDamageSource().getCausingEntity() instanceof Player jogador)
         || jogador.getGameMode() != GameMode.SURVIVAL && jogador.getGameMode() != GameMode.ADVENTURE) {
         return;
      }
      Dados.Reino reino = this.p.armazem.reinoDe(jogador.getUniqueId());
      String abate = monstro.getUniqueId().toString();
      if (reino == null || reino.npc || !this.abatesDaSemana.add(abate)) {
         return;
      }
      Integer anterior = this.pontosReino.get(reino.id);
      this.pontosReino.merge(reino.id, 1, Integer::sum);
      if (!this.gravar()) {
         this.abatesDaSemana.remove(abate);
         if (anterior == null) {
            this.pontosReino.remove(reino.id);
         } else {
            this.pontosReino.put(reino.id, anterior);
         }
      }
   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void minerar(BlockBreakEvent e) {
      if (e.getPlayer().getGameMode() == GameMode.SURVIVAL && e.getBlock().getType().name().endsWith("_ORE")) {
         this.registrarProgresso(e.getPlayer(), ContratosTorneio.TipoContrato.MINERACAO, 1);
      }
   }

   public boolean emLutaTorneio(Player x, Player y) {
      if (this.emAndamento && this.lutaA != null && this.lutaB != null) {
         UUID ux = x.getUniqueId();
         UUID uy = y.getUniqueId();
         return ux.equals(this.lutaA) && uy.equals(this.lutaB) || ux.equals(this.lutaB) && uy.equals(this.lutaA);
      } else {
         return false;
      }
   }

   public boolean participandoLuta(UUID u) {
      return this.emAndamento && (u.equals(this.lutaA) || u.equals(this.lutaB));
   }

   private void abrirTorneio(CommandSender criador, int premio) {
      if (!this.inscricoesAbertas && !this.emAndamento) {
         this.inscricoesAbertas = true;
         this.emAndamento = false;
         this.premioTorneio = Math.max(100, Math.min(10000, premio));
         this.inscritos.clear();
         this.filaRodada.clear();
         this.proximaRodada.clear();
         this.retornoPos.clear();
         this.numeroRodada = 0;
         Bukkit.broadcast(Component.text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.GOLD));
         Bukkit.broadcast(Component.text(" ⚔ TORNEIO DE DUELOS ABERTO! Prêmio: " + this.premioTorneio + " coroas!", NamedTextColor.GOLD));
         Bukkit.broadcast(Component.text(" Digite /torneio entrar em até 60 segundos! (Ninguém morre nem perde itens)", NamedTextColor.GREEN));
         Bukkit.broadcast(Component.text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.GOLD));
         Bukkit.getScheduler().runTaskLater(this.p, this::iniciarChave, 1200L);
      } else {
         criador.sendMessage(Component.text("Já existe um Torneio de Duelos aberto ou em andamento!", NamedTextColor.RED));
      }
   }

   private void iniciarChave() {
      if (this.inscricoesAbertas) {
         this.inscricoesAbertas = false;
         this.inscritos.removeIf(u -> Bukkit.getPlayer(u) == null);
         if (this.inscritos.size() < 2) {
            Bukkit.broadcast(Component.text("⚔ Torneio cancelado: precisava de pelo menos 2 lutadores inscritos.", NamedTextColor.GRAY));
            this.inscritos.clear();
         } else {
            this.emAndamento = true;
            Collections.shuffle(this.inscritos);
            this.filaRodada.addAll(this.inscritos);
            this.numeroRodada = 1;
            Bukkit.broadcast(Component.text("⚔ Torneio iniciado com " + this.inscritos.size() + " lutadores! Rodada 1 começando...", NamedTextColor.GOLD));
            this.proximaLuta();
         }
      }
   }

   private void proximaLuta() {
      if (this.emAndamento) {
         this.filaRodada.removeIf(u -> Bukkit.getPlayer(u) == null);
         if (this.filaRodada.size() == 1) {
            UUID bye = this.filaRodada.poll();
            this.proximaRodada.add(bye);
            Player pb = Bukkit.getPlayer(bye);
            if (pb != null) {
               pb.sendMessage(Component.text("⚔ Você avançou direto para a próxima rodada (chave ímpar)!", NamedTextColor.AQUA));
            }
         }

         if (this.filaRodada.isEmpty()) {
            this.proximaRodada.removeIf(u -> Bukkit.getPlayer(u) == null);
            if (this.proximaRodada.size() <= 1) {
               this.coroarCampeao(this.proximaRodada.isEmpty() ? null : this.proximaRodada.get(0));
            } else {
               this.numeroRodada++;
               this.filaRodada.addAll(this.proximaRodada);
               this.proximaRodada.clear();
               Bukkit.broadcast(
                  Component.text("⚔ Rodada " + this.numeroRodada + " do Torneio (" + this.filaRodada.size() + " lutadores restantes)!", NamedTextColor.GOLD)
               );
               this.proximaLuta();
            }
         } else {
            this.lutaA = this.filaRodada.poll();
            this.lutaB = this.filaRodada.poll();
            Player pa = Bukkit.getPlayer(this.lutaA);
            Player pb = Bukkit.getPlayer(this.lutaB);
            if (pa != null && pb != null) {
               this.lutaInicioMs = System.currentTimeMillis();
               this.retornoPos.putIfAbsent(this.lutaA, pa.getLocation().clone());
               this.retornoPos.putIfAbsent(this.lutaB, pb.getLocation().clone());
               World w = Bukkit.getWorlds().get(0);
               Location sp = w.getSpawnLocation();
               int yA = w.getHighestBlockYAt(sp.getBlockX() - 6, sp.getBlockZ()) + 1;
               int yB = w.getHighestBlockYAt(sp.getBlockX() + 6, sp.getBlockZ()) + 1;
               pa.teleport(new Location(w, sp.getBlockX() - 5.5, yA, sp.getBlockZ() + 0.5, -90.0F, 0.0F));
               pb.teleport(new Location(w, sp.getBlockX() + 6.5, yB, sp.getBlockZ() + 0.5, 90.0F, 0.0F));
               curarTotal(pa);
               curarTotal(pb);
               Bukkit.broadcast(Component.text("⚔ [Torneio R" + this.numeroRodada + "] " + pa.getName() + " VS " + pb.getName() + "!", NamedTextColor.GOLD));
            } else {
               if (pa != null) {
                  this.proximaRodada.add(this.lutaA);
               }

               if (pb != null) {
                  this.proximaRodada.add(this.lutaB);
               }

               this.lutaA = this.lutaB = null;
               this.proximaLuta();
            }
         }
      }
   }

   private void finalizarLuta(UUID vencedor, String motivo) {
      UUID a = this.lutaA;
      UUID b = this.lutaB;
      this.lutaA = null;
      this.lutaB = null;
      Player pa = a == null ? null : Bukkit.getPlayer(a);
      Player pb = b == null ? null : Bukkit.getPlayer(b);
      if (pa != null) {
         curarTotal(pa);
      }

      if (pb != null) {
         curarTotal(pb);
      }

      UUID perdedor = vencedor == null ? null : (vencedor.equals(a) ? b : a);
      if (perdedor != null) {
         Player pp = Bukkit.getPlayer(perdedor);
         Location ret = this.retornoPos.remove(perdedor);
         if (pp != null && ret != null) {
            pp.teleport(ret);
         }
      }

      if (vencedor != null) {
         this.proximaRodada.add(vencedor);
         Player pv = Bukkit.getPlayer(vencedor);
         if (pv != null) {
            this.registrarProgresso(pv, ContratosTorneio.TipoContrato.DUELOS, 1);
            Bukkit.broadcast(Component.text("⚔ " + pv.getName() + " venceu a luta (" + motivo + ") e avança!", NamedTextColor.GREEN));
         }
      }

      Bukkit.getScheduler().runTaskLater(this.p, this::proximaLuta, 60L);
   }

   private void coroarCampeao(UUID campId) {
      this.emAndamento = false;
      this.lutaA = this.lutaB = null;
      if (campId != null) {
         Player camp = Bukkit.getPlayer(campId);
         Location ret = this.retornoPos.remove(campId);
         if (camp != null) {
            if (ret != null) {
               camp.teleport(ret);
            }

            Dados.Jogador j = this.p.armazem.jogador(camp.getUniqueId(), camp.getName());
            j.coroas = j.coroas + this.premioTorneio;
            this.p.armazem.salvar();
            if (this.p.perfil != null) {
               this.p.perfil.somar(camp.getUniqueId(), Perfil.Stat.DUELOS, 1L);
            }

            if (this.p.aventura != null) {
               this.p.aventura.atividade(camp, "torneio_campeao");
            }

            Bukkit.broadcast(Component.text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.GOLD));
            Bukkit.broadcast(Component.text(" \ud83c\udfc6 CAMPEÃO DO TORNEIO DE DUELOS: " + camp.getName() + "!", NamedTextColor.GOLD));
            Bukkit.broadcast(Component.text(" Prêmio: +" + this.premioTorneio + " coroas e glória eterna!", NamedTextColor.YELLOW));
            Bukkit.broadcast(Component.text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.GOLD));
            camp.playSound(camp.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0F, 1.1F);
         }
      }

      this.retornoPos.clear();
      this.inscritos.clear();
   }

   private static void curarTotal(Player pl) {
      AttributeInstance max = pl.getAttribute(Attribute.MAX_HEALTH);
      if (max != null) {
         pl.setHealth(max.getValue());
      }

      pl.setFoodLevel(20);
      pl.setFireTicks(0);
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void danoTorneio(EntityDamageEvent e) {
      if (this.emAndamento && e.getEntity() instanceof Player vit) {
         if (this.participandoLuta(vit.getUniqueId())) {
            if (e instanceof EntityDamageByEntityEvent ed) {
               Player atk = ed.getDamager() instanceof Player plx
                  ? plx
                  : (ed.getDamager() instanceof Projectile pr && pr.getShooter() instanceof Player pl ? pl : null);
               if (atk != null && !this.emLutaTorneio(atk, vit)) {
                  e.setCancelled(true);
                  return;
               }
            }

            if (e.getFinalDamage() >= vit.getHealth()) {
               e.setCancelled(true);
               vit.setHealth(1.0);
               UUID win = vit.getUniqueId().equals(this.lutaA) ? this.lutaB : this.lutaA;
               this.finalizarLuta(win, "nocaute técnico");
            }
         }
      }
   }

   @EventHandler
   public void saiuTorneio(PlayerQuitEvent e) {
      UUID u = e.getPlayer().getUniqueId();
      this.inscritos.remove(u);
      if (this.participandoLuta(u)) {
         UUID win = u.equals(this.lutaA) ? this.lutaB : this.lutaA;
         this.finalizarLuta(win, "desconectou");
      }
   }

   private void carregar() {
      if (this.arquivo.exists()) {
         YamlConfiguration y = new YamlConfiguration();
         try {
            y.load(this.arquivo);
            String id = y.getString("premioPendente.id");
            if (y.contains("premioPendente")) {
               this.premioPendente = PremioContrato.ler(UUID.fromString(id), y.getConfigurationSection("premioPendente"));
            }
         } catch (IOException | InvalidConfigurationException | IllegalArgumentException | NullPointerException erro) {
            this.p.getLogger().log(Level.SEVERE, "Falha ao carregar contratos.yml. Fechamento e gravação suspensos.", erro);
            return;
         }

         try {
            this.contratoAtual = ContratosTorneio.TipoContrato.valueOf(y.getString("atual", "CACADA"));
         } catch (Exception var5) {
            this.contratoAtual = ContratosTorneio.TipoContrato.CACADA;
         }

         this.inicioContratoMs = y.getLong("inicioMs", System.currentTimeMillis());
         this.reinoCampeaoId = y.getString("campeao", null);
         this.abatesDaSemana.clear();
         if (this.contratoAtual == TipoContrato.CACADA) {
            this.abatesDaSemana.addAll(y.getStringList("abates"));
         }
         this.pontosReino.clear();
         ConfigurationSection sec = y.getConfigurationSection("pontos");
         if (sec != null) {
            for (String k : sec.getKeys(false)) {
               this.pontosReino.put(k, sec.getInt(k));
            }
         }
      }
      this.dadosCarregados = true;
   }

   public void salvar() {
      this.gravar();
   }

   private boolean gravar() {
      try {
         this.gravarEstado(this.premioPendente != null);
         return true;
      } catch (IOException erro) {
         this.p.getLogger().log(Level.WARNING, "Falha ao salvar o contrato semanal", erro);
         return false;
      }
   }

   private void gravarEstado(boolean duravel) throws IOException {
      if (!this.dadosCarregados) {
         throw new IOException("contratos.yml precisa ser carregado antes de gravar");
      }
      YamlConfiguration y = new YamlConfiguration();
      y.set("atual", this.contratoAtual.name());
      y.set("inicioMs", this.inicioContratoMs);
      y.set("campeao", this.reinoCampeaoId);
      if (this.premioPendente != null) {
         ConfigurationSection pendente = y.createSection("premioPendente");
         pendente.set("id", this.premioPendente.id().toString());
         this.premioPendente.gravar(pendente);
      }
      if (!this.abatesDaSemana.isEmpty()) {
         y.set("abates", this.abatesDaSemana.stream().sorted().toList());
      }

      for (Entry<String, Integer> e : this.pontosReino.entrySet()) {
         y.set("pontos." + e.getKey(), e.getValue());
      }

      if (duravel) {
         ArquivoDuravel.salvar(y, this.arquivo);
      } else {
         ArquivoAtomico.salvar(y, this.arquivo);
      }
   }

   @Override
   public boolean onCommand(CommandSender s, Command cmd, String label, String[] args) {
      if (cmd.getName().equalsIgnoreCase("contrato")) {
         if (args.length < 1 || !args[0].equalsIgnoreCase("girar")) {
            long faltaH = Math.max(0L, (604800000L - (System.currentTimeMillis() - this.inicioContratoMs)) / 3600000L);
            s.sendMessage(Component.text("━━━━ \ud83d\udcdc Contrato Semanal: " + this.contratoAtual.titulo + " ━━━━", NamedTextColor.GOLD));
            s.sendMessage(Component.text("Objetivo: " + this.contratoAtual.objetivo + " · Prêmio: +1500 coroas + título ★ Reino Campeão", NamedTextColor.GRAY));
            s.sendMessage(Component.text("Tempo restante: ~" + faltaH + " hora(s)", NamedTextColor.AQUA));
            List<Entry<String, Integer>> top = this.pontosReino
               .entrySet()
               .stream()
               .filter(ex -> this.p.armazem.reinos.containsKey(ex.getKey()))
               .sorted(Entry.<String, Integer>comparingByValue().reversed())
               .limit(5L)
               .toList();
            if (top.isEmpty()) {
               s.sendMessage(Component.text("Nenhum reino pontuou ainda nesta semana!", NamedTextColor.YELLOW));
            } else {
               int pos = 1;

               for (Entry<String, Integer> e : top) {
                  Dados.Reino r = this.p.armazem.reinos.get(e.getKey());
                  s.sendMessage(Component.text(" #" + pos++ + " " + r.nome + " — " + e.getValue() + " pontos", NamedTextColor.YELLOW));
               }
            }

            if (this.reinoCampeaoId != null && this.p.armazem.reinos.containsKey(this.reinoCampeaoId)) {
               s.sendMessage(Component.text("★ Atual Reino Campeão: " + this.p.armazem.reinos.get(this.reinoCampeaoId).nome, NamedTextColor.GREEN));
            }

            return true;
         } else if (!s.hasPermission("reinos.admin")) {
            s.sendMessage(Component.text("Apenas administradores.", NamedTextColor.RED));
            return true;
         } else {
            this.recuperarPagamento();
            if (this.premioPendente != null) {
               s.sendMessage(Component.text("O prêmio da rodada anterior ainda aguarda confirmação.", NamedTextColor.YELLOW));
            } else {
               this.encerrarEGirarContrato();
            }
            return true;
         }
      } else if (args.length == 0) {
         s.sendMessage(Component.text("━━━━ ⚔ Torneio de Duelos ━━━━", NamedTextColor.GOLD));
         s.sendMessage(Component.text("• /torneio abrir [premio] — abre inscrições de 60s para mata-mata no Spawn", NamedTextColor.GRAY));
         s.sendMessage(Component.text("• /torneio entrar — entra no torneio aberto (ninguém morre nem perde itens)", NamedTextColor.GRAY));
         s.sendMessage(Component.text("• /torneio sair — sai da inscrição antes de começar", NamedTextColor.GRAY));
         return true;
      } else {
         String sub = args[0].toLowerCase(Locale.ROOT);
         if (sub.equals("abrir")) {
            int premio = 500;
            if (args.length >= 2) {
               try {
                  premio = Integer.parseInt(args[1]);
               } catch (NumberFormatException var12) {
               }
            }

            if (!s.hasPermission("reinos.admin")) {
               premio = 500;
            }

            this.abrirTorneio(s, premio);
            return true;
         } else if (s instanceof Player pl) {
            if (sub.equals("entrar")) {
               if (!this.inscricoesAbertas) {
                  pl.sendMessage(Component.text("Não há torneio com inscrições abertas. Use /torneio abrir!", NamedTextColor.RED));
                  return true;
               } else if (this.inscritos.contains(pl.getUniqueId())) {
                  pl.sendMessage(Component.text("Você já está inscrito!", NamedTextColor.YELLOW));
                  return true;
               } else {
                  this.inscritos.add(pl.getUniqueId());
                  Bukkit.broadcast(
                     Component.text("⚔ " + pl.getName() + " entrou no Torneio de Duelos! (" + this.inscritos.size() + " inscritos)", NamedTextColor.GREEN)
                  );
                  return true;
               }
            } else if (sub.equals("sair")) {
               if (this.inscritos.remove(pl.getUniqueId())) {
                  pl.sendMessage(Component.text("Você saiu das inscrições do torneio.", NamedTextColor.YELLOW));
               } else {
                  pl.sendMessage(Component.text("Você não está inscrito em nenhum torneio aberto.", NamedTextColor.GRAY));
               }

               return true;
            } else {
               return true;
            }
         } else {
            s.sendMessage("Use dentro do jogo.");
            return true;
         }
      }
   }

   @Override
   public List<String> onTabComplete(CommandSender s, Command cmd, String alias, String[] args) {
      if (!cmd.getName().equalsIgnoreCase("contrato")) {
         return args.length == 1 ? List.of("abrir", "entrar", "sair") : List.of();
      } else {
         return s.hasPermission("reinos.admin") && args.length == 1 ? List.of("girar") : List.of();
      }
   }

   public static enum TipoContrato {
      CACADA("Caçada Imperial", "Abater o maior número de monstros hostis"),
      COLHEITA("Grande Celeiro", "Colher o maior número de plantações maduras"),
      DUELOS("Lâminas da Glória", "Vencer o maior número de duelos e partidas de torneio"),
      MINERACAO("Forja dos Reis", "Minerar o maior número de minérios");

      public final String titulo;
      public final String objetivo;

      private TipoContrato(String titulo, String objetivo) {
         this.titulo = titulo;
         this.objetivo = objetivo;
      }
   }
}
