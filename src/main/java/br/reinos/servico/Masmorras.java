package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.bossbar.BossBar.Color;
import net.kyori.adventure.bossbar.BossBar.Overlay;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.World.Environment;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

public final class Masmorras implements Listener, CommandExecutor, TabCompleter {
   public static final String MUNDO_MASMORRA = "reinos_masmorra";
   private final ReinosPlugin p;
   private Masmorras.Sessao sessaoAtual = null;

   public Masmorras(ReinosPlugin p) {
      this.p = p;
   }

   public void iniciar() {
      Bukkit.getPluginManager().registerEvents(this, this.p);
      Bukkit.getScheduler().runTaskTimer(this.p, this::tique, 20L, 20L);
   }

   public boolean emMasmorra(Player pl) {
      return this.sessaoAtual != null && this.sessaoAtual.ativa && this.sessaoAtual.grupo.contains(pl.getUniqueId());
   }

   private World obterMundoArena() {
      World w = Bukkit.getWorld("reinos_masmorra");
      if (w != null) {
         return w;
      } else {
         WorldCreator wc = new WorldCreator("reinos_masmorra");
         wc.environment(Environment.NORMAL);
         wc.generator(new ChunkGenerator() {});
         w = Bukkit.createWorld(wc);
         if (w != null) {
            w.setGameRule(GameRule.DO_MOB_SPAWNING, false);
            w.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false);
            w.setGameRule(GameRule.DO_WEATHER_CYCLE, false);
            w.setGameRule(GameRule.KEEP_INVENTORY, true);
            w.setTime(18000L);
         }

         return w;
      }
   }

   private void construirArena(World w, Masmorras.TipoMasmorra tipo) {
      int cy = 80;

      for (int x = -13; x <= 13; x++) {
         for (int z = -13; z <= 13; z++) {
            boolean borda = Math.abs(x) == 13 || Math.abs(z) == 13;

            for (int y = cy; y <= cy + 7; y++) {
               if (y == cy) {
                  Material m = (x + z) % 4 == 0 ? tipo.detalhe : tipo.piso;
                  w.getBlockAt(x, y, z).setType(m, false);
               } else if (borda && y <= cy + 5) {
                  w.getBlockAt(x, y, z).setType(y == cy + 5 ? Material.STONE_BRICK_SLAB : tipo.piso, false);
               } else {
                  w.getBlockAt(x, y, z).setType(Material.AIR, false);
               }
            }
         }
      }

      int[][] pil = new int[][]{{-7, -7}, {7, -7}, {-7, 7}, {7, 7}};

      for (int[] c : pil) {
         for (int yx = cy + 1; yx <= cy + 4; yx++) {
            w.getBlockAt(c[0], yx, c[1]).setType(tipo.piso, false);
         }

         w.getBlockAt(c[0], cy + 5, c[1]).setType(tipo.luz, false);
      }
   }

   private void abrirRecrutamento(Player lider, Masmorras.TipoMasmorra tipo, boolean dificil) {
      if (this.sessaoAtual != null) {
         lider.sendMessage(Component.text("Já há uma expedição em andamento ou recrutando! Use /masmorra entrar.", NamedTextColor.RED));
      } else if (this.p.aventura != null && this.p.aventura.emCombate(lider)) {
         lider.sendMessage(Component.text("Saia de combate antes de iniciar uma Masmorra.", NamedTextColor.RED));
      } else {
         Masmorras.Sessao s = new Masmorras.Sessao(tipo, dificil);
         s.grupo.add(lider.getUniqueId());
         this.sessaoAtual = s;
         Bukkit.broadcast(Component.text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.DARK_PURPLE));
         Bukkit.broadcast(
            Component.text(
               " \ud83c\udff0 MASMORRA CO-OP: " + lider.getName() + " abriu " + tipo.nome + (dificil ? " [DIFÍCIL 2×]" : " [Normal]") + "!",
               NamedTextColor.LIGHT_PURPLE
            )
         );
         Bukkit.broadcast(Component.text(" Digite /masmorra entrar em até 30s para participar (até 5 jogadores, sem perder itens)!", NamedTextColor.GOLD));
         Bukkit.broadcast(Component.text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.DARK_PURPLE));
         Bukkit.getScheduler().runTaskLater(this.p, () -> this.iniciarCorrida(s), 600L);
      }
   }

   private void iniciarCorrida(Masmorras.Sessao s) {
      if (this.sessaoAtual == s && s.recrutando) {
         s.recrutando = false;
         s.grupo.removeIf(ux -> Bukkit.getPlayer(ux) == null);
         if (s.grupo.isEmpty()) {
            this.sessaoAtual = null;
         } else {
            World w = this.obterMundoArena();
            if (w == null) {
               this.sessaoAtual = null;
            } else {
               for (Entity e : w.getEntities()) {
                  if (e instanceof Monster) {
                     e.remove();
                  }
               }

               this.construirArena(w, s.tipo);
               s.ativa = true;
               s.inicioMs = System.currentTimeMillis();
               Location spawn = new Location(w, 0.5, 81.2, 8.5, 180.0F, 0.0F);

               for (UUID u : s.grupo) {
                  Player pl = Bukkit.getPlayer(u);
                  if (pl != null) {
                     s.retorno.put(u, pl.getLocation().clone());
                     pl.teleport(spawn);
                     pl.showBossBar(s.barra);
                     pl.sendMessage(
                        Component.text("\ud83c\udff0 A Masmorra " + s.tipo.nome + " começou! Sobrevivam às 4 ondas e ao Chefe!", NamedTextColor.GOLD)
                     );
                  }
               }

               this.lancarOnda(s, 1);
            }
         }
      }
   }

   private void lancarOnda(Masmorras.Sessao s, int onda) {
      World w = Bukkit.getWorld("reinos_masmorra");
      if (w != null && s.ativa) {
         s.onda = onda;
         s.monstros.clear();
         int jogadores = Math.max(1, s.grupo.size());
         double multVida = (s.dificil ? 1.55 : 1.0) * (1.0 + (jogadores - 1) * 0.25);
         if (onda <= 4) {
            int qtd = 3 + onda * 2 + (jogadores - 1) * 2;

            for (int i = 0; i < qtd; i++) {
               double ang = (Math.PI * 2) * i / qtd;
               Location loc = new Location(w, Math.cos(ang) * 9.0, 81.2, Math.sin(ang) * 9.0 - 2.0);
               EntityType et = i % 2 == 0 ? s.tipo.mobA : s.tipo.mobB;
               LivingEntity m = (LivingEntity)w.spawnEntity(loc, et);
               AttributeInstance hp = m.getAttribute(Attribute.MAX_HEALTH);
               if (hp != null) {
                  hp.setBaseValue(hp.getBaseValue() * multVida);
                  m.setHealth(hp.getBaseValue());
               }

               m.setRemoveWhenFarAway(false);
               s.monstros.add(m.getUniqueId());
            }

            this.avisoGrupo(s, "⚔ Onda " + onda + "/4 — " + qtd + " inimigos surgiram!", NamedTextColor.YELLOW);
         } else {
            Location loc = new Location(w, 0.5, 81.2, -6.5);
            LivingEntity boss = (LivingEntity)w.spawnEntity(loc, s.tipo.chefe);
            boss.customName(Component.text("☠ " + s.tipo.nomeChefe, NamedTextColor.RED, TextDecoration.BOLD));
            boss.setCustomNameVisible(true);
            AttributeInstance hp = boss.getAttribute(Attribute.MAX_HEALTH);
            double vidaChefe = (140.0 + jogadores * 40.0) * (s.dificil ? 1.5 : 1.0);
            if (hp != null) {
               hp.setBaseValue(vidaChefe);
               boss.setHealth(vidaChefe);
            }

            AttributeInstance scale = boss.getAttribute(Attribute.SCALE);
            if (scale != null) {
               scale.setBaseValue(1.3);
            }

            boss.setRemoveWhenFarAway(false);
            s.monstros.add(boss.getUniqueId());
            this.avisoGrupo(s, "☠ CHEFE DA MASMORRA: " + s.tipo.nomeChefe + " surgiu!", NamedTextColor.DARK_RED);
         }
      }
   }

   private void tique() {
      Masmorras.Sessao s = this.sessaoAtual;
      if (s != null && s.ativa) {
         if (System.currentTimeMillis() - s.inicioMs > 900000L) {
            this.encerrar(s, false, "O tempo da masmorra acabou!");
         } else {
            s.monstros.removeIf(id -> {
               Entity e = Bukkit.getEntity(id);
               return e == null || !e.isValid() || e.isDead();
            });
            boolean alguemVivo = false;

            for (UUID u : s.grupo) {
               Player pl = Bukkit.getPlayer(u);
               if (pl != null && !s.caidos.contains(u) && pl.getWorld().getName().equals("reinos_masmorra")) {
                  alguemVivo = true;
               }
            }

            if (!alguemVivo) {
               this.encerrar(s, false, "Todos os aventureiros caíram na masmorra!");
            } else {
               String rotulo = s.onda <= 4 ? "Onda " + s.onda + "/4 · Inimigos: " + s.monstros.size() : "CHEFE: " + s.tipo.nomeChefe;
               s.barra.name((Component)Component.text("\ud83c\udff0 " + s.tipo.nome + " — " + rotulo, NamedTextColor.GOLD));
               s.barra.progress(s.onda <= 4 ? Math.min(1.0F, s.onda / 5.0F) : 1.0F);
               if (s.monstros.isEmpty()) {
                  if (s.onda < 5) {
                     this.lancarOnda(s, s.onda + 1);
                  } else {
                     this.encerrar(s, true, "Vitória épica na " + s.tipo.nome + "!");
                  }
               }
            }
         }
      }
   }

   private void encerrar(Masmorras.Sessao s, boolean vitoria, String motivo) {
      if (this.sessaoAtual == s) {
         s.ativa = false;
         this.sessaoAtual = null;
         World w = Bukkit.getWorld("reinos_masmorra");
         if (w != null) {
            for (Entity e : w.getEntities()) {
               if (e instanceof Monster) {
                  e.remove();
               }
            }
         }

         double mult = s.dificil ? 2.0 : 1.0;
         int coroas = (int)Math.round(s.tipo.coroasBase * mult);
         int diamantes = (int)Math.round(s.tipo.diamantesBase * mult);

         for (UUID u : s.grupo) {
            Player pl = Bukkit.getPlayer(u);
            if (pl != null) {
               pl.hideBossBar(s.barra);
               if (pl.getGameMode() == GameMode.SPECTATOR) {
                  pl.setGameMode(GameMode.SURVIVAL);
               }

               Location ret = s.retorno.get(u);
               if (ret != null) {
                  pl.teleport(ret);
               }

               AttributeInstance max = pl.getAttribute(Attribute.MAX_HEALTH);
               if (max != null) {
                  pl.setHealth(max.getValue());
               }

               pl.setFireTicks(0);
               if (vitoria) {
                  Dados.Jogador j = this.p.armazem.jogador(pl.getUniqueId(), pl.getName());
                  j.coroas += coroas;
                  pl.getInventory().addItem(new ItemStack[]{new ItemStack(Material.DIAMOND, diamantes)});
                  if (this.p.runas != null && (s.dificil || s.tipo != Masmorras.TipoMasmorra.CATACUMBA || ThreadLocalRandom.current().nextDouble() < 0.5)) {
                     pl.getInventory().addItem(new ItemStack[]{this.p.runas.criarPedraAleatoria()});
                  }

                  if (this.p.aventura != null) {
                     this.p.aventura.atividade(pl, "masmorra_" + s.tipo.chave);
                  }

                  pl.sendMessage(
                     Component.text(
                        "\ud83c\udfc6 "
                           + motivo
                           + " Recompensa: +"
                           + coroas
                           + " coroas, +"
                           + diamantes
                           + " diamantes"
                           + (this.p.runas != null ? " e Pedra Rúnica!" : "!"),
                        NamedTextColor.GOLD
                     )
                  );
                  pl.playSound(pl.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0F, 1.1F);
               } else {
                  pl.sendMessage(Component.text("✖ " + motivo + " Seus itens foram preservados.", NamedTextColor.RED));
               }
            }
         }

         this.p.armazem.salvar();
         if (vitoria) {
            Bukkit.broadcast(
               Component.text(
                  "\ud83c\udff0 Um grupo de " + s.grupo.size() + " aventureiro(s) conquistou a Masmorra " + s.tipo.nome + (s.dificil ? " [DIFÍCIL]" : "") + "!",
                  NamedTextColor.LIGHT_PURPLE
               )
            );
         }
      }
   }

   private void avisoGrupo(Masmorras.Sessao s, String txt, TextColor cor) {
      for (UUID u : s.grupo) {
         Player pl = Bukkit.getPlayer(u);
         if (pl != null) {
            pl.sendMessage(Component.text(txt, cor));
            pl.playSound(pl.getLocation(), Sound.EVENT_RAID_HORN, 0.7F, 1.1F);
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void danoFatalMasmorra(EntityDamageEvent e) {
      if (e.getEntity() instanceof Player pl && this.emMasmorra(pl)) {
         if (e.getFinalDamage() >= pl.getHealth()) {
            e.setCancelled(true);
            pl.setHealth(pl.getAttribute(Attribute.MAX_HEALTH).getValue());
            this.sessaoAtual.caidos.add(pl.getUniqueId());
            pl.setGameMode(GameMode.SPECTATOR);
            pl.sendMessage(Component.text("☠ Você caiu! Ficará assistindo até o grupo vencer ou cair (seus itens estão salvos).", NamedTextColor.RED));
         }
      }
   }

   @EventHandler
   public void saiu(PlayerQuitEvent e) {
      Masmorras.Sessao s = this.sessaoAtual;
      if (s != null) {
         UUID u = e.getPlayer().getUniqueId();
         if (s.grupo.remove(u)) {
            e.getPlayer().hideBossBar(s.barra);
            Location ret = s.retorno.remove(u);
            if (ret != null && e.getPlayer().getWorld().getName().equals("reinos_masmorra")) {
               e.getPlayer().teleport(ret);
            }
         }
      }
   }

   private static ItemStack icone(Material m, String nome, TextColor cor, List<String> lore) {
      ItemStack it = new ItemStack(m);
      it.setData(DataComponentTypes.ITEM_NAME, Component.text(nome, cor));
      it.setData(
         DataComponentTypes.LORE,
         ItemLore.lore(lore.stream().map(s -> Component.text(s, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false)).toList())
      );
      it.unsetData(DataComponentTypes.ATTRIBUTE_MODIFIERS);
      return it;
   }

   public void abrirMenu(Player pl) {
      Masmorras.HolderMenu h = new Masmorras.HolderMenu();
      Inventory inv = Bukkit.createInventory(h, 27, Component.text("Masmorras Co-op"));
      h.inv = inv;
      int[] slots = new int[]{11, 13, 15};
      Masmorras.TipoMasmorra[] tipos = Masmorras.TipoMasmorra.values();

      for (int i = 0; i < tipos.length; i++) {
         Masmorras.TipoMasmorra t = tipos[i];
         inv.setItem(
            slots[i],
            icone(
               t.icone,
               "\ud83c\udff0 " + t.nome,
               NamedTextColor.GOLD,
               List.of(
                  "4 Ondas + Chefe: " + t.nomeChefe,
                  "Normal: +" + t.coroasBase + " coroas, +" + t.diamantesBase + " diamantes",
                  "Difícil: RECOMPENSA 2× + Pedra Rúnica garantida!",
                  "",
                  "▶ Clique esquerdo: abrir [Normal]",
                  "▶ Clique direito: abrir [Difícil 2×]"
               )
            )
         );
      }

      pl.openInventory(inv);
   }

   @EventHandler
   public void clicar(InventoryClickEvent e) {
      if (e.getView().getTopInventory().getHolder() instanceof Masmorras.HolderMenu) {
         e.setCancelled(true);
         if (e.getWhoClicked() instanceof Player pl) {
            int idx = e.getRawSlot() == 11 ? 0 : (e.getRawSlot() == 13 ? 1 : (e.getRawSlot() == 15 ? 2 : -1));
            if (idx >= 0) {
               pl.closeInventory();
               this.abrirRecrutamento(pl, Masmorras.TipoMasmorra.values()[idx], e.isRightClick());
            }
         }
      }
   }

   @EventHandler
   public void arrastar(InventoryDragEvent e) {
      if (e.getView().getTopInventory().getHolder() instanceof Masmorras.HolderMenu) {
         e.setCancelled(true);
      }
   }

   @Override
   public boolean onCommand(CommandSender s, Command cmd, String label, String[] args) {
      if (s instanceof Player pl) {
         if (args.length >= 1 && args[0].equalsIgnoreCase("entrar")) {
            if (this.sessaoAtual == null || !this.sessaoAtual.recrutando) {
               pl.sendMessage(Component.text("Nenhuma masmorra recrutando agora. Abra uma com /masmorra!", NamedTextColor.RED));
               return true;
            } else if (this.sessaoAtual.grupo.size() >= 5) {
               pl.sendMessage(Component.text("O grupo já está cheio (5/5 jogadores)!", NamedTextColor.RED));
               return true;
            } else {
               if (this.sessaoAtual.grupo.add(pl.getUniqueId())) {
                  Bukkit.broadcast(
                     Component.text(
                        "\ud83c\udff0 " + pl.getName() + " entrou na expedição " + this.sessaoAtual.tipo.nome + " (" + this.sessaoAtual.grupo.size() + "/5)!",
                        NamedTextColor.GREEN
                     )
                  );
               }

               return true;
            }
         } else if (args.length >= 1 && args[0].equalsIgnoreCase("sair")) {
            if (this.sessaoAtual != null && this.sessaoAtual.grupo.remove(pl.getUniqueId())) {
               pl.hideBossBar(this.sessaoAtual.barra);
               if (pl.getGameMode() == GameMode.SPECTATOR) {
                  pl.setGameMode(GameMode.SURVIVAL);
               }

               Location ret = this.sessaoAtual.retorno.remove(pl.getUniqueId());
               if (ret != null) {
                  pl.teleport(ret);
               }

               pl.sendMessage(Component.text("Você saiu da masmorra.", NamedTextColor.YELLOW));
            }

            return true;
         } else {
            this.abrirMenu(pl);
            return true;
         }
      } else {
         s.sendMessage("Use dentro do jogo.");
         return true;
      }
   }

   @Override
   public List<String> onTabComplete(CommandSender s, Command cmd, String alias, String[] args) {
      return args.length == 1 ? List.of("entrar", "sair") : List.of();
   }

   private static final class HolderMenu implements InventoryHolder {
      Inventory inv;

      @Override
      public Inventory getInventory() {
         return this.inv;
      }
   }

   private static final class Sessao {
      final Masmorras.TipoMasmorra tipo;
      final boolean dificil;
      final Set<UUID> grupo = new LinkedHashSet<>();
      final Set<UUID> caidos = new HashSet<>();
      final Map<UUID, Location> retorno = new HashMap<>();
      final Set<UUID> monstros = new HashSet<>();
      final BossBar barra;
      boolean recrutando = true;
      boolean ativa = false;
      int onda = 0;
      long inicioMs = System.currentTimeMillis();

      Sessao(Masmorras.TipoMasmorra tipo, boolean dificil) {
         this.tipo = tipo;
         this.dificil = dificil;
         this.barra = BossBar.bossBar(
            (Component)Component.text("\ud83c\udff0 " + tipo.nome, NamedTextColor.GOLD), 1.0F, dificil ? Color.RED : Color.PURPLE, Overlay.NOTCHED_10
         );
      }
   }

   public static enum TipoMasmorra {
      CATACUMBA(
         "catacumba",
         "Catacumba Sombria",
         Material.SKELETON_SKULL,
         Material.DEEPSLATE_BRICKS,
         Material.CRACKED_DEEPSLATE_BRICKS,
         Material.SOUL_LANTERN,
         120,
         4,
         EntityType.ZOMBIE,
         EntityType.SKELETON,
         EntityType.WITHER_SKELETON,
         "Guardião da Cripta"
      ),
      ATLANTE(
         "atlante",
         "Ruína Atlante",
         Material.PRISMARINE_SHARD,
         Material.PRISMARINE_BRICKS,
         Material.DARK_PRISMARINE,
         Material.SEA_LANTERN,
         180,
         6,
         EntityType.DROWNED,
         EntityType.GUARDIAN,
         EntityType.DROWNED,
         "Sentinela das Marés"
      ),
      FORJA(
         "forja",
         "Forja Infernal",
         Material.BLAZE_POWDER,
         Material.POLISHED_BLACKSTONE_BRICKS,
         Material.MAGMA_BLOCK,
         Material.LANTERN,
         240,
         8,
         EntityType.PIGLIN_BRUTE,
         EntityType.BLAZE,
         EntityType.WITHER_SKELETON,
         "Senhor das Cinzas"
      );

      public final String chave;
      public final String nome;
      public final Material icone;
      public final Material piso;
      public final Material detalhe;
      public final Material luz;
      public final int coroasBase;
      public final int diamantesBase;
      public final EntityType mobA;
      public final EntityType mobB;
      public final EntityType chefe;
      public final String nomeChefe;

      private TipoMasmorra(
         String chave,
         String nome,
         Material icone,
         Material piso,
         Material detalhe,
         Material luz,
         int coroasBase,
         int diamantesBase,
         EntityType mobA,
         EntityType mobB,
         EntityType chefe,
         String nomeChefe
      ) {
         this.chave = chave;
         this.nome = nome;
         this.icone = icone;
         this.piso = piso;
         this.detalhe = detalhe;
         this.luz = luz;
         this.coroasBase = coroasBase;
         this.diamantesBase = diamantesBase;
         this.mobA = mobA;
         this.mobB = mobB;
         this.chefe = chefe;
         this.nomeChefe = nomeChefe;
      }
   }
}
