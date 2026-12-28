package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Classe;
import br.reinos.modelo.Dados;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

public final class Lockpick implements Listener {
   public static final int MAX_ERROS = 3;
   private static final long JANELA_ARROMBADO_MS = 20000L;
   private static final long RECARGA_FALHA_MS = 20000L;
   private final ReinosPlugin p;
   private final Map<UUID, Lockpick.Sessao> sessoes = new HashMap<>();
   private final Map<String, Long> destravados = new HashMap<>();
   private final Map<UUID, Long> recargaFalha = new HashMap<>();

   public Lockpick(ReinosPlugin p) {
      this.p = p;
   }

   public void iniciar() {
      Bukkit.getPluginManager().registerEvents(this, this.p);
      Bukkit.getScheduler().runTaskTimer(this.p, this::tique, 4L, 4L);
   }

   private static String chaveBau(UUID u, Block b) {
      return u + "|" + b.getWorld().getName() + "_" + b.getX() + "_" + b.getY() + "_" + b.getZ();
   }

   public static boolean alguemOnline(Dados.Reino r) {
      if (r == null) {
         return false;
      } else if (r.dono != null && Bukkit.getPlayer(r.dono) != null) {
         return true;
      } else {
         for (UUID m : r.membros) {
            if (Bukkit.getPlayer(m) != null) {
               return true;
            }
         }

         return false;
      }
   }

   public void tentarAbrir(PlayerInteractEvent e) {
      Player pl = e.getPlayer();
      Block b = e.getClickedBlock();
      if (b != null && b.getState() instanceof Container) {
         String ck = chaveBau(pl.getUniqueId(), b);
         if (this.destravados.getOrDefault(ck, 0L) <= System.currentTimeMillis()) {
            e.setCancelled(true);
            Dados.Reino r = this.p.reinos.reinoEm(b.getWorld().getName(), b.getX(), b.getZ());
            if (r == null) {
               BarraAcao.enviar(pl, Component.text("Área protegida do Spawn — não é possível roubar aqui.", NamedTextColor.RED));
            } else if (r.npc) {
               BarraAcao.enviar(pl, Component.text("Baú de reino NPC protegido.", NamedTextColor.RED));
            } else if (!alguemOnline(r)) {
               BarraAcao.enviar(pl, Component.text("\ud83d\udd12 Ninguém de " + r.nome + " está online! Só dá para roubar enquanto estiverem no servidor.", NamedTextColor.RED)
               );
            } else {
               long faltaCd = this.recargaFalha.getOrDefault(pl.getUniqueId(), 0L) - System.currentTimeMillis();
               if (faltaCd > 0L) {
                  BarraAcao.enviar(pl, Component.text("\ud83d\udd27 Gazua quebrada! Tente novamente em " + (faltaCd / 1000L + 1L) + "s.", NamedTextColor.YELLOW));
               } else if (pl.getGameMode() == GameMode.SURVIVAL) {
                  this.abrirMinigame(pl, r, b);
               }
            }
         }
      }
   }

   private void abrirMinigame(Player pl, Dados.Reino r, Block b) {
      Dados.Jogador j = this.p.armazem.jogadores.get(pl.getUniqueId());
      boolean perito = j != null && (j.classe == Classe.LADINO || j.classe == Classe.ASSASSINO);
      int pinos = perito ? 4 : 5;
      int largura = perito ? 2 : 2;
      int zona = ThreadLocalRandom.current().nextInt(0, 9 - largura + 1);
      Lockpick.Sessao s = new Lockpick.Sessao(pl.getUniqueId(), r.id, r.nome, b, pinos, zona, largura);
      Lockpick.HolderLockpick h = new Lockpick.HolderLockpick(pl.getUniqueId());
      Inventory inv = Bukkit.createInventory(h, 27, Component.text("\ud83d\udd10 Lockpick · " + r.nome));
      h.inv = inv;
      s.inv = inv;
      this.sessoes.put(pl.getUniqueId(), s);
      this.desenhar(s);
      pl.openInventory(inv);
      pl.playSound(pl.getLocation(), Sound.BLOCK_IRON_DOOR_CLOSE, 0.5F, 1.5F);
   }

   private static ItemStack item(Material m, String nome, TextColor cor, List<String> lore, boolean brilho) {
      ItemStack it = new ItemStack(m);
      it.setData(DataComponentTypes.ITEM_NAME, Component.text(nome, cor));
      it.setData(
         DataComponentTypes.LORE,
         ItemLore.lore(lore.stream().map(s -> Component.text(s, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false)).toList())
      );
      if (brilho) {
         it.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
      }

      it.unsetData(DataComponentTypes.ATTRIBUTE_MODIFIERS);
      return it;
   }

   private void desenhar(Lockpick.Sessao s) {
      if (s.inv != null) {
         s.inv.clear();
         int inicioPinos = (9 - s.totalPinos) / 2;

         for (int i = 0; i < s.totalPinos; i++) {
            Material m = i < s.pinoAtual ? Material.LIME_DYE : (i == s.pinoAtual ? Material.YELLOW_DYE : Material.GRAY_DYE);
            String st = i < s.pinoAtual
               ? "✔ Pino " + (i + 1) + " destravado"
               : (i == s.pinoAtual ? "▶ Pino " + (i + 1) + " atual" : "\ud83d\udd12 Pino " + (i + 1) + " travado");
            s.inv
               .setItem(
                  inicioPinos + i,
                  item(
                     m,
                     st,
                     i < s.pinoAtual ? NamedTextColor.GREEN : NamedTextColor.GOLD,
                     List.of("Erros: " + s.erros + "/3", s.erros == 0 ? "✦ 0 erros = ROUBO SILENCIOSO (sem aviso)!" : "⚠ Com erro = alarme global ao abrir!"),
                     i == s.pinoAtual
                  )
               );
         }

         for (int i = 0; i < 9; i++) {
            boolean alvo = i >= s.zonaInicio && i < s.zonaInicio + s.zonaLargura;
            boolean aqui = i == s.cursor;
            if (aqui) {
               s.inv
                  .setItem(
                     9 + i,
                     item(
                        Material.TRIPWIRE_HOOK,
                        alvo ? "\ud83d\udd13 CLIQUE AGORA! (NO ALVO!)" : "\ud83d\udd11 Gazua em movimento...",
                        alvo ? NamedTextColor.GREEN : NamedTextColor.YELLOW,
                        List.of("Clique quando a chave passar sobre o vidro VERDE!"),
                        true
                     )
                  );
            } else if (alvo) {
               s.inv
                  .setItem(
                     9 + i,
                     item(Material.LIME_STAINED_GLASS_PANE, "✦ ZONA DE DESTRAVE", NamedTextColor.GREEN, List.of("Clique quando a gazua estiver aqui!"), false)
                  );
            } else {
               s.inv
                  .setItem(
                     9 + i,
                     item(Material.BLACK_STAINED_GLASS_PANE, "▪ Fechadura", NamedTextColor.DARK_GRAY, List.of("Evite clicar fora da zona verde!"), false)
                  );
            }
         }

         s.inv
            .setItem(
               22,
               item(
                  Material.IRON_NUGGET,
                  "\ud83d\udd13 FORÇAR PINO (" + (s.pinoAtual + 1) + "/" + s.totalPinos + ")",
                  NamedTextColor.AQUA,
                  List.of(
                     "Clique AQUI (ou em qualquer slot) no tempo certo!",
                     s.erros == 0 ? "Status: \ud83e\udd2b Silencioso (sem erros!)" : "Status: \ud83d\udea8 Barulhento (" + s.erros + " erro(s))"
                  ),
                  false
               )
            );
      }
   }

   private void tique() {
      Iterator<Entry<UUID, Lockpick.Sessao>> it = this.sessoes.entrySet().iterator();

      while (it.hasNext()) {
         Lockpick.Sessao s = it.next().getValue();
         Player pl = Bukkit.getPlayer(s.ladrao);
         if (pl != null && pl.isOnline() && pl.getOpenInventory().getTopInventory().getHolder() instanceof Lockpick.HolderLockpick) {
            if (pl.getWorld().equals(s.bloco.getWorld()) && !(pl.getLocation().distanceSquared(s.bloco.getLocation()) > 36.0)) {
               s.avancarCursor();
               this.desenhar(s);
            } else {
               pl.closeInventory();
               it.remove();
            }
         } else {
            it.remove();
         }
      }
   }

   @EventHandler
   public void clicar(InventoryClickEvent e) {
      if (e.getView().getTopInventory().getHolder() instanceof Lockpick.HolderLockpick h) {
         e.setCancelled(true);
         if (e.getWhoClicked() instanceof Player pl && h.ladrao.equals(pl.getUniqueId())) {
            Lockpick.Sessao s = this.sessoes.get(pl.getUniqueId());
            if (s != null) {
               if (s.noAlvo()) {
                  s.pinoAtual++;
                  pl.playSound(pl.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 0.8F, 1.4F + s.pinoAtual * 0.1F);
                  if (s.pinoAtual >= s.totalPinos) {
                     this.concluirSucesso(pl, s);
                  } else {
                     s.zonaInicio = ThreadLocalRandom.current().nextInt(0, 9 - s.zonaLargura + 1);
                     this.desenhar(s);
                  }
               } else {
                  s.erros++;
                  pl.playSound(pl.getLocation(), Sound.ENTITY_ITEM_BREAK, 0.9F, 0.75F);
                  if (s.erros >= 3) {
                     this.sessoes.remove(pl.getUniqueId());
                     this.recargaFalha.put(pl.getUniqueId(), System.currentTimeMillis() + 20000L);
                     pl.closeInventory();
                     pl.sendMessage(Component.text("✖ A gazua quebrou (3 erros)! O alarme disparou!", NamedTextColor.RED));
                     this.dispararAlarme(s.reinoId, s.reinoNome, false);
                  } else {
                     BarraAcao.enviar(pl, Component.text("⚠ Pino escapou! (" + s.erros + "/3 erros — o roubo já não será silencioso!)", NamedTextColor.RED));
                     this.desenhar(s);
                  }
               }
            }
         }
      }
   }

   private void concluirSucesso(Player pl, Lockpick.Sessao s) {
      this.sessoes.remove(pl.getUniqueId());
      this.destravados.put(chaveBau(pl.getUniqueId(), s.bloco), System.currentTimeMillis() + 20000L);
      pl.closeInventory();
      boolean silencioso = s.erros == 0;
      if (silencioso) {
         pl.sendMessage(Component.text("\ud83d\udd13 Fechadura aberta SEM ERROS! Roubo silencioso — nenhum alarme foi disparado!", NamedTextColor.GREEN));
         pl.playSound(pl.getLocation(), Sound.BLOCK_CHEST_OPEN, 0.6F, 1.2F);
      } else {
         pl.sendMessage(
            Component.text("\ud83d\udd13 Fechadura aberta com barulho (" + s.erros + " erro(s))! O alarme disparou para o servidor!", NamedTextColor.GOLD)
         );
         this.dispararAlarme(s.reinoId, s.reinoNome, true);
      }

      Bukkit.getScheduler().runTask(this.p, () -> {
         if (pl.isOnline()) {
            if (s.bloco.getState() instanceof Container c) {
               pl.openInventory(c.getInventory());
            }
         }
      });
   }

   private void dispararAlarme(String reinoId, String reinoNome, boolean roubou) {
      Dados.Reino r = this.p.armazem.reinos.get(reinoId);
      Component avisoDono = Component.text(
         roubou
            ? "\ud83d\udea8 ALARME! Alguém arrombou um baú e está roubando o seu reino (" + reinoNome + ")!"
            : "\ud83d\udea8 ALARME! Alguém tentou arrombar um baú em " + reinoNome + "!",
         NamedTextColor.RED
      );
      if (r != null) {
         Set<UUID> notificar = new HashSet<>(r.membros);
         if (r.dono != null) {
            notificar.add(r.dono);
         }

         for (UUID u : notificar) {
            Player m = Bukkit.getPlayer(u);
            if (m != null) {
               m.sendMessage(avisoDono);
               m.playSound(m.getLocation(), Sound.BLOCK_BELL_USE, 1.0F, 0.7F);
            }
         }
      }

      Component global = Component.text(
         roubou
            ? "\ud83d\udea8 ROUBO! Alguém acabou de roubar um baú do reino " + reinoNome + "!"
            : "\ud83d\udea8 INVASÃO! Alguém disparou o alarme tentando arrombar um baú em " + reinoNome + "!",
         NamedTextColor.GOLD
      );
      Bukkit.broadcast(global);
   }

   @EventHandler
   public void arrastar(InventoryDragEvent e) {
      if (e.getView().getTopInventory().getHolder() instanceof Lockpick.HolderLockpick) {
         e.setCancelled(true);
      }
   }

   @EventHandler
   public void fechar(InventoryCloseEvent e) {
      this.sessoes.remove(e.getPlayer().getUniqueId());
   }

   @EventHandler
   public void saiu(PlayerQuitEvent e) {
      this.sessoes.remove(e.getPlayer().getUniqueId());
   }

   private static final class HolderLockpick implements InventoryHolder {
      final UUID ladrao;
      Inventory inv;

      HolderLockpick(UUID ladrao) {
         this.ladrao = ladrao;
      }

      @Override
      public Inventory getInventory() {
         return this.inv;
      }
   }

   public static final class Sessao {
      public final UUID ladrao;
      public final String reinoId;
      public final String reinoNome;
      public final Block bloco;
      public final int totalPinos;
      public int pinoAtual = 0;
      public int erros = 0;
      public int cursor = 0;
      public int direcao = 1;
      public int zonaInicio;
      public int zonaLargura;
      public Inventory inv;

      public Sessao(UUID ladrao, String reinoId, String reinoNome, Block bloco, int totalPinos, int zonaInicio, int zonaLargura) {
         this.ladrao = ladrao;
         this.reinoId = reinoId;
         this.reinoNome = reinoNome;
         this.bloco = bloco;
         this.totalPinos = totalPinos;
         this.zonaInicio = zonaInicio;
         this.zonaLargura = zonaLargura;
      }

      public boolean noAlvo() {
         return this.cursor >= this.zonaInicio && this.cursor < this.zonaInicio + this.zonaLargura;
      }

      public void avancarCursor() {
         this.cursor = this.cursor + this.direcao;
         if (this.cursor >= 8) {
            this.cursor = 8;
            this.direcao = -1;
         } else if (this.cursor <= 0) {
            this.cursor = 0;
            this.direcao = 1;
         }
      }
   }
}
