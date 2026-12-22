package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.regras.Mundo;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TraderLlama;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

public final class RotasComerciais implements Listener, CommandExecutor, TabCompleter {
   private static final long INTERVALO_CARAVANA_MS = 900000L;
   private static final long DURACAO_VIAGEM_MS = 120000L;
   private final ReinosPlugin p;
   private final File arquivo;
   public final NamespacedKey kCaravana;
   public final Map<String, RotasComerciais.Rota> rotas = new LinkedHashMap<>();
   private final Map<String, String> propostas = new HashMap<>();
   private final Map<UUID, RotasComerciais.CaravanaAtiva> caravanas = new HashMap<>();

   public RotasComerciais(ReinosPlugin p) {
      this.p = p;
      this.arquivo = new File(p.getDataFolder(), "rotas.yml");
      this.kCaravana = new NamespacedKey(p, "rota_caravana");
   }

   public void iniciar() {
      this.carregar();
      Bukkit.getPluginManager().registerEvents(this, this.p);
      Bukkit.getScheduler().runTaskTimer(this.p, this::tique, 60L, 40L);
   }

   private static String chaveRota(String a, String b) {
      return a.compareTo(b) < 0 ? a + "__" + b : b + "__" + a;
   }

   private void tique() {
      long agora = System.currentTimeMillis();
      Iterator<Entry<UUID, RotasComerciais.CaravanaAtiva>> it = this.caravanas.entrySet().iterator();

      while (it.hasNext()) {
         RotasComerciais.CaravanaAtiva ca = it.next().getValue();
         Entity en = Bukkit.getEntity(ca.entidadeId);
         if (agora >= ca.terminaEm) {
            if (en != null && en.isValid() && !en.isDead()) {
               en.remove();
               this.entregarLucro(ca.rota);
            }

            it.remove();
         } else if (en == null || !en.isValid() || en.isDead()) {
            it.remove();
         }
      }

      for (RotasComerciais.Rota r : new ArrayList<>(this.rotas.values())) {
         Dados.Reino ra = this.p.armazem.reinos.get(r.reinoA);
         Dados.Reino rb = this.p.armazem.reinos.get(r.reinoB);
         if (ra == null || rb == null || this.p.diplomacia.relacao(ra, rb) == Mundo.Relacao.GUERRA) {
            this.rotas.remove(r.id);
            this.salvar();
         } else if (agora - r.ultimaCaravanaMs >= 900000L) {
            boolean temOnline = ra.membros.stream().anyMatch(u -> Bukkit.getPlayer(u) != null)
               || rb.membros.stream().anyMatch(u -> Bukkit.getPlayer(u) != null);
            if (temOnline) {
               r.ultimaCaravanaMs = agora;
               this.salvar();
               this.iniciarCaravana(r, ra, rb);
            }
         }
      }
   }

   private void iniciarCaravana(RotasComerciais.Rota r, Dados.Reino ra, Dados.Reino rb) {
      Location la = this.p.vida.centro(ra);
      Location lb = this.p.vida.centro(rb);
      if (la != null && lb != null && la.getWorld().equals(lb.getWorld())) {
         World w = la.getWorld();
         int mx = (la.getBlockX() + lb.getBlockX()) / 2;
         int mz = (la.getBlockZ() + lb.getBlockZ()) / 2;
         int my = w.getHighestBlockYAt(mx, mz) + 1;
         Location meio = new Location(w, mx + 0.5, Math.max(64, my), mz + 0.5);
         TraderLlama lhama = w.spawn(meio, TraderLlama.class, l -> {
            l.customName(Component.text("\ud83d\udc2a Caravana: " + ra.nome + " ↔ " + rb.nome, NamedTextColor.GOLD));
            l.setCustomNameVisible(true);
            l.setGlowing(true);
            l.setRemoveWhenFarAway(false);
            l.getPersistentDataContainer().set(this.kCaravana, PersistentDataType.STRING, r.id);
         });
         this.caravanas.put(lhama.getUniqueId(), new RotasComerciais.CaravanaAtiva(r, lhama.getUniqueId(), System.currentTimeMillis() + 120000L));
         Component aviso = Component.text(
            "\ud83d\udc2a Caravana Comercial " + ra.nome + " ↔ " + rb.nome + " em trânsito próximo a [" + mx + ", " + my + ", " + mz + "]! (2 min até entrega)",
            NamedTextColor.GOLD
         );

         for (UUID u : ra.membros) {
            Player pl = Bukkit.getPlayer(u);
            if (pl != null) {
               pl.sendMessage(aviso);
            }
         }

         for (UUID ux : rb.membros) {
            Player pl = Bukkit.getPlayer(ux);
            if (pl != null) {
               pl.sendMessage(aviso);
            }
         }

         for (Dados.Reino inim : this.p.armazem.reinos.values()) {
            if (!inim.npc
               && !inim.id.equals(ra.id)
               && !inim.id.equals(rb.id)
               && (this.p.diplomacia.relacao(inim, ra) == Mundo.Relacao.GUERRA || this.p.diplomacia.relacao(inim, rb) == Mundo.Relacao.GUERRA)) {
               Component emb = Component.text(
                  "⚔ ESPIONAGEM: Caravana inimiga ("
                     + ra.nome
                     + " ↔ "
                     + rb.nome
                     + ") passando por ["
                     + mx
                     + ", "
                     + my
                     + ", "
                     + mz
                     + "]! Embosque em 2 min para saquear!",
                  NamedTextColor.RED
               );

               for (UUID uxx : inim.membros) {
                  Player pl = Bukkit.getPlayer(uxx);
                  if (pl != null) {
                     pl.sendMessage(emb);
                  }
               }
            }
         }
      } else {
         this.entregarLucro(r);
      }
   }

   private void entregarLucro(RotasComerciais.Rota r) {
      Dados.Reino ra = this.p.armazem.reinos.get(r.reinoA);
      Dados.Reino rb = this.p.armazem.reinos.get(r.reinoB);
      double multEst = this.p.estacoes != null ? this.p.estacoes.multComercio() : 1.0;
      int coroas = (int)Math.round(120.0 * multEst);

      for (Dados.Reino rk : new Dados.Reino[]{ra, rb}) {
         if (rk != null) {
            rk.tesouro += coroas;
            if (this.p.estoqueBau != null && this.p.estoqueBau.temBau(rk)) {
               this.p.estoqueBau.depositarItem(rk, new ItemStack(Material.GOLD_INGOT, 4));
               this.p.estoqueBau.depositarItem(rk, new ItemStack(Material.EMERALD, 3));
            }

            for (UUID u : rk.membros) {
               Player pl = Bukkit.getPlayer(u);
               if (pl != null) {
                  pl.sendMessage(
                     Component.text(
                        "\ud83d\udc2a Caravana chegou com sucesso! +" + coroas + " coroas no tesouro e carga no Baú de Estoque!", NamedTextColor.GREEN
                     )
                  );
               }
            }
         }
      }

      this.p.armazem.salvar();
   }

   @EventHandler(
      priority = EventPriority.HIGH
   )
   public void emboscar(EntityDeathEvent e) {
      RotasComerciais.CaravanaAtiva ca = this.caravanas.remove(e.getEntity().getUniqueId());
      if (ca != null) {
         e.getDrops().clear();
         Player killer = e.getEntity().getKiller();
         if (killer != null) {
            Dados.Jogador j = this.p.armazem.jogador(killer.getUniqueId(), killer.getName());
            j.coroas += 150.0;
            this.p.armazem.salvar();
            e.getEntity().getWorld().dropItemNaturally(e.getEntity().getLocation(), new ItemStack(Material.GOLD_INGOT, 8));
            e.getEntity().getWorld().dropItemNaturally(e.getEntity().getLocation(), new ItemStack(Material.EMERALD, 5));
            Bukkit.broadcast(
               Component.text("⚔ EMBOSCADA! " + killer.getName() + " saqueou a Caravana Comercial e levou +150 coroas e ouro!", NamedTextColor.RED)
            );
         }
      }
   }

   private void carregar() {
      this.rotas.clear();
      if (this.arquivo.exists()) {
         YamlConfiguration y = YamlConfiguration.loadConfiguration(this.arquivo);
         ConfigurationSection sec = y.getConfigurationSection("rotas");
         if (sec != null) {
            for (String id : sec.getKeys(false)) {
               ConfigurationSection s = sec.getConfigurationSection(id);
               if (s != null) {
                  this.rotas.put(id, new RotasComerciais.Rota(id, s.getString("a"), s.getString("b"), s.getLong("ultima", 0L)));
               }
            }
         }
      }
   }

   public void salvar() {
      YamlConfiguration y = new YamlConfiguration();

      for (RotasComerciais.Rota r : this.rotas.values()) {
         String k = "rotas." + r.id + ".";
         y.set(k + "a", r.reinoA);
         y.set(k + "b", r.reinoB);
         y.set(k + "ultima", r.ultimaCaravanaMs);
      }

      try {
         y.save(this.arquivo);
      } catch (IOException var5) {
      }
   }

   private Dados.Reino acharReino(String nome) {
      if (nome == null) {
         return null;
      } else {
         for (Dados.Reino r : this.p.armazem.reinos.values()) {
            if (r.nome.equalsIgnoreCase(nome)) {
               return r;
            }
         }

         return null;
      }
   }

   @Override
   public boolean onCommand(CommandSender s, Command cmd, String label, String[] args) {
      if (s instanceof Player pl) {
         Dados.Reino meu = this.p.armazem.reinoDe(pl.getUniqueId());
         if (meu == null) {
            pl.sendMessage(Component.text("Você precisa de um reino.", NamedTextColor.RED));
            return true;
         } else if (args.length < 2 || !args[0].equalsIgnoreCase("abrir") && !args[0].equalsIgnoreCase("propor")) {
            if (args.length >= 1 && args[0].equalsIgnoreCase("aceitar")) {
               if (!pl.getUniqueId().equals(meu.dono)) {
                  pl.sendMessage(Component.text("Apenas o soberano.", NamedTextColor.RED));
                  return true;
               } else {
                  String propId = this.propostas.remove(meu.id);
                  Dados.Reino prop = propId == null ? null : this.p.armazem.reinos.get(propId);
                  if (prop == null) {
                     pl.sendMessage(Component.text("Nenhuma proposta de rota pendente.", NamedTextColor.RED));
                     return true;
                  } else {
                     String cid = chaveRota(meu.id, prop.id);
                     this.rotas.put(cid, new RotasComerciais.Rota(cid, meu.id, prop.id, System.currentTimeMillis() - 900000L + 60000L));
                     this.salvar();
                     Bukkit.broadcast(
                        Component.text("\ud83d\udc2a Nova Rota Comercial inaugurada entre " + meu.nome + " e " + prop.nome + "!", NamedTextColor.GOLD)
                     );
                     return true;
                  }
               }
            } else if (args.length >= 2 && args[0].equalsIgnoreCase("encerrar")) {
               if (!pl.getUniqueId().equals(meu.dono)) {
                  pl.sendMessage(Component.text("Apenas o soberano.", NamedTextColor.RED));
                  return true;
               } else {
                  Dados.Reino alvo = this.acharReino(args[1]);
                  if (alvo != null && this.rotas.remove(chaveRota(meu.id, alvo.id)) != null) {
                     this.salvar();
                     pl.sendMessage(Component.text("Rota comercial com " + alvo.nome + " encerrada.", NamedTextColor.YELLOW));
                  } else {
                     pl.sendMessage(Component.text("Rota não encontrada.", NamedTextColor.RED));
                  }

                  return true;
               }
            } else {
               pl.sendMessage(Component.text("━━━━ \ud83d\udc2a Rotas Comerciais de " + meu.nome + " ━━━━", NamedTextColor.GOLD));
               int count = 0;

               for (RotasComerciais.Rota r : this.rotas.values()) {
                  if (r.reinoA.equals(meu.id) || r.reinoB.equals(meu.id)) {
                     String outroId = r.reinoA.equals(meu.id) ? r.reinoB : r.reinoA;
                     Dados.Reino outro = this.p.armazem.reinos.get(outroId);
                     if (outro != null) {
                        count++;
                        pl.sendMessage(Component.text(" • " + meu.nome + " ↔ " + outro.nome + " (+120 coroas e ouro a cada 15 min)", NamedTextColor.YELLOW));
                     }
                  }
               }

               if (count == 0) {
                  pl.sendMessage(Component.text("Nenhuma rota ativa. Use /rotas propor <reino>!", NamedTextColor.GRAY));
               }

               return true;
            }
         } else if (!pl.getUniqueId().equals(meu.dono)) {
            pl.sendMessage(Component.text("Apenas o soberano pode abrir rotas comerciais.", NamedTextColor.RED));
            return true;
         } else {
            Dados.Reino alvo = this.acharReino(args[1]);
            if (alvo != null && !alvo.npc && !alvo.id.equals(meu.id)) {
               if (this.p.diplomacia.relacao(meu, alvo) == Mundo.Relacao.GUERRA) {
                  pl.sendMessage(Component.text("Não dá para abrir rota em guerra!", NamedTextColor.RED));
                  return true;
               } else {
                  String cid = chaveRota(meu.id, alvo.id);
                  if (this.rotas.containsKey(cid)) {
                     pl.sendMessage(Component.text("Essa rota comercial já existe!", NamedTextColor.YELLOW));
                     return true;
                  } else {
                     this.propostas.put(alvo.id, meu.id);
                     pl.sendMessage(Component.text("\ud83d\udc2a Proposta de Rota Comercial enviada para " + alvo.nome + "!", NamedTextColor.GOLD));
                     Player reiAlvo = Bukkit.getPlayer(alvo.dono);
                     if (reiAlvo != null) {
                        reiAlvo.sendMessage(
                           Component.text("\ud83d\udc2a " + meu.nome + " propôs uma Rota Comercial! Use /rotas aceitar " + meu.nome, NamedTextColor.GOLD)
                        );
                     }

                     return true;
                  }
               }
            } else {
               pl.sendMessage(Component.text("Escolha outro reino de jogadores.", NamedTextColor.RED));
               return true;
            }
         }
      } else {
         s.sendMessage("Use dentro do jogo.");
         return true;
      }
   }

   @Override
   public List<String> onTabComplete(CommandSender s, Command cmd, String alias, String[] args) {
      if (args.length == 1) {
         return List.of("propor", "aceitar", "encerrar");
      } else {
         return args.length == 2 ? this.p.armazem.reinos.values().stream().filter(r -> !r.npc).map(r -> r.nome).toList() : List.of();
      }
   }

   private static final class CaravanaAtiva {
      final RotasComerciais.Rota rota;
      final UUID entidadeId;
      final long terminaEm;

      CaravanaAtiva(RotasComerciais.Rota rota, UUID entidadeId, long terminaEm) {
         this.rota = rota;
         this.entidadeId = entidadeId;
         this.terminaEm = terminaEm;
      }
   }

   public static final class Rota {
      public final String id;
      public final String reinoA;
      public final String reinoB;
      public long ultimaCaravanaMs;

      public Rota(String id, String reinoA, String reinoB, long ultimaCaravanaMs) {
         this.id = id;
         this.reinoA = reinoA;
         this.reinoB = reinoB;
         this.ultimaCaravanaMs = ultimaCaravanaMs;
      }
   }
}
