package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.World.Environment;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Firework;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.WanderingTrader;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public final class EventosMundo implements Listener, CommandExecutor, TabCompleter {
   private final ReinosPlugin p;
   private UUID mercadorId = null;
   private long feiraAteMs = 0L;
   private long proximaFeiraAutoMs = System.currentTimeMillis() + 3600000L;
   private List<EventosMundo.OfertaFeira> ofertasAtuais = new ArrayList<>();
   private final Set<UUID> hordaMobs = new HashSet<>();
   private final Set<UUID> defensoresHorda = new HashSet<>();
   private long hordaAteMs = 0L;

   public EventosMundo(ReinosPlugin p) {
      this.p = p;
   }

   public void iniciar() {
      Bukkit.getPluginManager().registerEvents(this, this.p);
      Bukkit.getScheduler().runTaskTimer(this.p, this::tique, 40L, 40L);
   }

   private World mundoPrincipal() {
      for (World w : Bukkit.getWorlds()) {
         if (w.getEnvironment() == Environment.NORMAL) {
            return w;
         }
      }

      return Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().get(0);
   }

   public void abrirFeira() {
      World w = this.mundoPrincipal();
      if (w != null) {
         this.fecharFeira();
         Location sp = w.getSpawnLocation();
         int y = w.getHighestBlockYAt(sp.getBlockX() + 4, sp.getBlockZ() + 4) + 1;
         Location loc = new Location(w, sp.getBlockX() + 4.5, y, sp.getBlockZ() + 4.5);
         WanderingTrader wt = w.spawn(loc, WanderingTrader.class, m -> {
            m.customName(Component.text("\ud83c\udfaa Feira Itinerante · Mercador Viajante", NamedTextColor.GOLD, TextDecoration.BOLD));
            m.setCustomNameVisible(true);
            m.setAI(false);
            m.setInvulnerable(true);
            m.setRemoveWhenFarAway(false);
            m.setGlowing(true);
         });
         this.mercadorId = wt.getUniqueId();
         this.feiraAteMs = System.currentTimeMillis() + 1200000L;
         this.proximaFeiraAutoMs = System.currentTimeMillis() + 4500000L;
         this.ofertasAtuais = new ArrayList<>();
         this.ofertasAtuais.add(new EventosMundo.OfertaFeira(new ItemStack(Material.GOLDEN_APPLE, 4), "4× Maçã Dourada", 140));
         this.ofertasAtuais.add(new EventosMundo.OfertaFeira(new ItemStack(Material.EXPERIENCE_BOTTLE, 16), "16× Frasco de XP", 120));
         this.ofertasAtuais.add(new EventosMundo.OfertaFeira(new ItemStack(Material.TOTEM_OF_UNDYING, 1), "Totem da Imortalidade", 380));
         this.ofertasAtuais.add(new EventosMundo.OfertaFeira(new ItemStack(Material.NETHERITE_SCRAP, 2), "2× Fragmento de Netherite", 420));
         if (this.p.runas != null) {
            this.ofertasAtuais.add(new EventosMundo.OfertaFeira(this.p.runas.criarPedraAleatoria(), "✦ Pedra Rúnica Misteriosa", 550));
         }

         Bukkit.broadcast(Component.text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.GOLD));
         Bukkit.broadcast(Component.text(" \ud83c\udfaa A FEIRA ITINERANTE CHEGOU AO SPAWN! (Fica 20 minutos)", NamedTextColor.GOLD));
         Bukkit.broadcast(Component.text(" Fale com o Mercador Viajante ou digite /feira para ver itens raros e Pedras Rúnicas!", NamedTextColor.YELLOW));
         Bukkit.broadcast(Component.text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.GOLD));
      }
   }

   private void fecharFeira() {
      if (this.mercadorId != null) {
         Entity en = Bukkit.getEntity(this.mercadorId);
         if (en != null) {
            en.remove();
         }

         this.mercadorId = null;
      }

      this.feiraAteMs = 0L;
   }

   public void abrirGuiFeira(Player pl) {
      if (System.currentTimeMillis() <= this.feiraAteMs && !this.ofertasAtuais.isEmpty()) {
         EventosMundo.HolderFeira h = new EventosMundo.HolderFeira(this.ofertasAtuais);
         Inventory inv = Bukkit.createInventory(h, 27, Component.text("Feira Itinerante do Spawn"));
         h.inv = inv;
         int[] slots = new int[]{11, 12, 13, 14, 15};

         for (int i = 0; i < this.ofertasAtuais.size() && i < slots.length; i++) {
            EventosMundo.OfertaFeira o = this.ofertasAtuais.get(i);
            ItemStack show = o.item().clone();
            show.setData(DataComponentTypes.ITEM_NAME, Component.text(o.titulo(), NamedTextColor.GOLD));
            show.setData(
               DataComponentTypes.LORE,
               ItemLore.lore(
                  List.of(
                     Component.text("Preço: " + o.preco() + " coroas", NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false),
                     Component.text("▶ Clique para comprar!", NamedTextColor.GREEN).decoration(TextDecoration.ITALIC, false)
                  )
               )
            );
            inv.setItem(slots[i], show);
         }

         pl.openInventory(inv);
      } else {
         pl.sendMessage(Component.text("\ud83c\udfaa A Feira Itinerante não está no Spawn agora! Volte em breve.", NamedTextColor.GRAY));
      }
   }

   @EventHandler
   public void interagirFeirante(PlayerInteractEntityEvent e) {
      if (this.mercadorId != null && this.mercadorId.equals(e.getRightClicked().getUniqueId())) {
         e.setCancelled(true);
         this.abrirGuiFeira(e.getPlayer());
      }
   }

   @EventHandler
   public void clicarFeira(InventoryClickEvent e) {
      if (e.getView().getTopInventory().getHolder() instanceof EventosMundo.HolderFeira h) {
         e.setCancelled(true);
         if (e.getWhoClicked() instanceof Player pl) {
            int idx = e.getRawSlot() - 11;
            if (idx >= 0 && idx < h.ofertas.size()) {
               EventosMundo.OfertaFeira o = h.ofertas.get(idx);
               Dados.Jogador j = this.p.armazem.jogador(pl.getUniqueId(), pl.getName());
               if (j.coroas < o.preco()) {
                  pl.sendMessage(Component.text("Faltam coroas! Precisa de " + o.preco() + ".", NamedTextColor.RED));
               } else {
                  j.coroas = j.coroas - o.preco();
                  this.p.armazem.salvar();
                  pl.getInventory().addItem(new ItemStack[]{o.item().clone()}).values().forEach(s -> pl.getWorld().dropItem(pl.getLocation(), s));
                  pl.sendMessage(Component.text("\ud83c\udfaa Comprou " + o.titulo() + " por " + o.preco() + " coroas!", NamedTextColor.GREEN));
                  pl.playSound(pl.getLocation(), Sound.ENTITY_VILLAGER_YES, 0.9F, 1.2F);
               }
            }
         }
      }
   }

   @EventHandler
   public void arrastarFeira(InventoryDragEvent e) {
      if (e.getView().getTopInventory().getHolder() instanceof EventosMundo.HolderFeira) {
         e.setCancelled(true);
      }
   }

   public void iniciarHorda(Location centro) {
      if (this.hordaMobs.isEmpty()) {
         World w = centro.getWorld();
         if (w != null) {
            this.hordaMobs.clear();
            this.defensoresHorda.clear();
            this.hordaAteMs = System.currentTimeMillis() + 480000L;
            EntityType[] tipos = new EntityType[]{EntityType.PILLAGER, EntityType.VINDICATOR, EntityType.ZOMBIE, EntityType.SKELETON, EntityType.RAVAGER};

            for (int i = 0; i < 16; i++) {
               double ang = (Math.PI * 2) * i / 16.0;
               int mx = centro.getBlockX() + (int)Math.round(Math.cos(ang) * 14.0);
               int mz = centro.getBlockZ() + (int)Math.round(Math.sin(ang) * 14.0);
               int my = w.getHighestBlockYAt(mx, mz) + 1;
               EntityType et = i == 15 ? EntityType.RAVAGER : tipos[i % 4];
               LivingEntity m = (LivingEntity)w.spawnEntity(new Location(w, mx + 0.5, my, mz + 0.5), et);
               m.customName(Component.text("\ud83d\udd25 Invasor da Horda", NamedTextColor.RED));
               m.setRemoveWhenFarAway(false);
               this.hordaMobs.add(m.getUniqueId());
            }

            Bukkit.broadcast(Component.text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.DARK_RED));
            Bukkit.broadcast(
               Component.text(
                  " \ud83d\udd25 INVASÃO DE HORDA! 16 invasores surgiram em ["
                     + centro.getBlockX()
                     + ", "
                     + centro.getBlockY()
                     + ", "
                     + centro.getBlockZ()
                     + "]!",
                  NamedTextColor.RED
               )
            );
            Bukkit.broadcast(
               Component.text(" Reúnam os reinos para defender! Todos que abaterem invasores ganham coroas e chance de Runa!", NamedTextColor.GOLD)
            );
            Bukkit.broadcast(Component.text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.DARK_RED));
         }
      }
   }

   @EventHandler(
      priority = EventPriority.MONITOR
   )
   public void morteHorda(EntityDeathEvent e) {
      if (this.hordaMobs.remove(e.getEntity().getUniqueId())) {
         if (e.getEntity().getKiller() != null) {
            this.defensoresHorda.add(e.getEntity().getKiller().getUniqueId());
         }

         if (this.hordaMobs.isEmpty()) {
            for (UUID u : this.defensoresHorda) {
               Player pl = Bukkit.getPlayer(u);
               if (pl != null) {
                  Dados.Jogador j = this.p.armazem.jogador(pl.getUniqueId(), pl.getName());
                  j.coroas += 140.0;
                  if (this.p.runas != null && ThreadLocalRandom.current().nextDouble() < 0.35) {
                     pl.getInventory().addItem(new ItemStack[]{this.p.runas.criarPedraAleatoria()});
                  }

                  pl.sendMessage(Component.text("\ud83c\udfc6 Horda derrotada! Você recebeu +140 coroas pela defesa!", NamedTextColor.GOLD));
               }
            }

            this.p.armazem.salvar();
            Bukkit.broadcast(Component.text("\ud83c\udfc6 A Invasão de Horda foi repelida pelos defensores de REINOS!", NamedTextColor.GREEN));
            this.defensoresHorda.clear();
         }
      }
   }

   public void iniciarFestival(Player rei) {
      Dados.Reino r = this.p.armazem.reinoDe(rei.getUniqueId());
      if (r != null && rei.getUniqueId().equals(r.dono)) {
         long agora = this.p.armazem.agora();
         if (r.festaAte > agora) {
            rei.sendMessage(Component.text("Seu reino já está em festa!", NamedTextColor.YELLOW));
         } else if (r.tesouro < 150.0) {
            rei.sendMessage(Component.text("O tesouro do reino precisa de 150 coroas para dar um Festival (/reino tesouro depositar).", NamedTextColor.RED));
         } else {
            r.tesouro -= 150.0;
            r.festaAte = agora + 900000L;
            r.lealdade = Math.min(100, r.lealdade + 25);
            this.p.armazem.salvar();
            Bukkit.broadcast(
               Component.text(
                  "\ud83c\udf86 FESTIVAL EM "
                     + r.nome.toUpperCase(Locale.ROOT)
                     + "! Visite a vila nos próximos 15 min para receber Velocidade, Pressa e Regeneração! (+25% felicidade!)",
                  NamedTextColor.GOLD
               )
            );
            Location c = this.p.vida.centro(r);
            if (c != null) {
               c.getWorld().spawn(c.clone().add(0.0, 2.0, 0.0), Firework.class);
            }
         }
      } else {
         rei.sendMessage(Component.text("Apenas o soberano pode organizar um Festival do Reino!", NamedTextColor.RED));
      }
   }

   private void tique() {
      long agora = System.currentTimeMillis();
      if (this.feiraAteMs > 0L && agora > this.feiraAteMs) {
         this.fecharFeira();
         Bukkit.broadcast(Component.text("\ud83c\udfaa A Feira Itinerante partiu para outras terras!", NamedTextColor.GRAY));
      } else if (this.feiraAteMs == 0L && !Bukkit.getOnlinePlayers().isEmpty() && agora >= this.proximaFeiraAutoMs) {
         this.abrirFeira();
      }

      if (!this.hordaMobs.isEmpty() && agora > this.hordaAteMs) {
         for (UUID id : this.hordaMobs) {
            Entity e = Bukkit.getEntity(id);
            if (e != null) {
               e.remove();
            }
         }

         this.hordaMobs.clear();
         this.defensoresHorda.clear();
      }

      long agoraReino = this.p.armazem.agora();

      for (Player pl : Bukkit.getOnlinePlayers()) {
         Dados.Reino r = this.p.reinos.reinoEm(pl.getWorld().getName(), pl.getLocation().getBlockX(), pl.getLocation().getBlockZ());
         if (r != null && r.festaAte > agoraReino) {
            pl.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 80, 0, true, false, false));
            pl.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, 80, 0, true, false, false));
            pl.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 80, 0, true, false, false));
         }
      }
   }

   @Override
   public boolean onCommand(CommandSender s, Command cmd, String label, String[] args) {
      String n = cmd.getName().toLowerCase(Locale.ROOT);
      if (n.equals("feira")) {
         if (args.length >= 1 && args[0].equalsIgnoreCase("abrir") && s.hasPermission("reinos.admin")) {
            this.abrirFeira();
            return true;
         } else {
            if (s instanceof Player pl) {
               this.abrirGuiFeira(pl);
            }

            return true;
         }
      } else if (n.equals("festival")) {
         if (s instanceof Player pl) {
            this.iniciarFestival(pl);
         }

         return true;
      } else if (args.length >= 1 && args[0].equalsIgnoreCase("horda") && s.hasPermission("reinos.admin")) {
         Location l = s instanceof Player pl
            ? pl.getLocation()
            : (this.mundoPrincipal() == null ? null : this.mundoPrincipal().getSpawnLocation().clone().add(320.0, 0.0, 0.0));
         if (l != null) {
            this.iniciarHorda(l);
         }

         return true;
      } else if (args.length >= 1 && args[0].equalsIgnoreCase("feira") && s.hasPermission("reinos.admin")) {
         this.abrirFeira();
         return true;
      } else {
         s.sendMessage(Component.text("━━━━ \ud83c\udf89 Eventos do REINOS ━━━━", NamedTextColor.GOLD));
         s.sendMessage(Component.text("• /feira — Abre a loja da Feira Itinerante quando estiver no Spawn", NamedTextColor.GRAY));
         s.sendMessage(Component.text("• /festival — (Rei) Inicia 15 min de Festival na vila (150 coroas, buffs + +25% felicidade)", NamedTextColor.GRAY));
         if (s.hasPermission("reinos.admin")) {
            s.sendMessage(Component.text("• Admin: /eventos feira | /eventos horda", NamedTextColor.AQUA));
         }

         return true;
      }
   }

   @Override
   public List<String> onTabComplete(CommandSender s, Command cmd, String alias, String[] args) {
      if (!s.hasPermission("reinos.admin")) {
         return List.of();
      } else if (cmd.getName().equalsIgnoreCase("feira")) {
         return args.length == 1 ? List.of("abrir") : List.of();
      } else if (cmd.getName().equalsIgnoreCase("eventos")) {
         return args.length == 1 ? List.of("feira", "horda") : List.of();
      } else {
         return List.of();
      }
   }

   private static final class HolderFeira implements InventoryHolder {
      final List<EventosMundo.OfertaFeira> ofertas;
      Inventory inv;

      HolderFeira(List<EventosMundo.OfertaFeira> ofertas) {
         this.ofertas = ofertas;
      }

      @Override
      public Inventory getInventory() {
         return this.inv;
      }
   }

   private record OfertaFeira(ItemStack item, String titulo, int preco) {
   }
}
