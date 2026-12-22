package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import java.io.File;
import java.io.IOException;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.data.Ageable;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

public final class Senado implements Listener, CommandExecutor, TabCompleter {
   private static final long CICLO_MS = 259200000L;
   private final ReinosPlugin p;
   private final File arquivo;
   public Senado.LeiGlobal leiAtiva = Senado.LeiGlobal.ARCANA;
   public long inicioCicloMs = System.currentTimeMillis();
   public final Map<String, Senado.LeiGlobal> votosPorReino = new HashMap<>();

   public Senado(ReinosPlugin p) {
      this.p = p;
      this.arquivo = new File(p.getDataFolder(), "senado.yml");
   }

   public void iniciar() {
      this.carregar();
      Bukkit.getPluginManager().registerEvents(this, this.p);
      Bukkit.getScheduler().runTaskTimer(this.p, this::tique, 200L, 600L);
   }

   public double multXpAventura() {
      return this.leiAtiva == Senado.LeiGlobal.ARCANA ? 1.25 : 1.0;
   }

   public double multCustoExpansao() {
      return this.leiAtiva == Senado.LeiGlobal.EXPANSAO ? 0.7 : 1.0;
   }

   public double multCoroasPostos() {
      return this.leiAtiva == Senado.LeiGlobal.FRONTEIRA ? 1.5 : 1.0;
   }

   private void tique() {
      if (System.currentTimeMillis() - this.inicioCicloMs >= 259200000L) {
         this.apurarVotacao();
      }
   }

   public void apurarVotacao() {
      EnumMap<Senado.LeiGlobal, Integer> contagem = new EnumMap<>(Senado.LeiGlobal.class);

      for (Senado.LeiGlobal l : Senado.LeiGlobal.values()) {
         contagem.put(l, 0);
      }

      for (Senado.LeiGlobal voto : this.votosPorReino.values()) {
         contagem.merge(voto, 1, Integer::sum);
      }

      Senado.LeiGlobal vencedora = contagem.entrySet()
         .stream()
         .max(Entry.comparingByValue())
         .filter(e -> e.getValue() > 0)
         .map(Entry::getKey)
         .orElse(Senado.LeiGlobal.values()[(this.leiAtiva.ordinal() + 1) % Senado.LeiGlobal.values().length]);
      this.leiAtiva = vencedora;
      this.inicioCicloMs = System.currentTimeMillis();
      this.votosPorReino.clear();
      this.salvar();
      Bukkit.broadcast(Component.text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.GOLD));
      Bukkit.broadcast(Component.text(" \ud83c\udfdb DECRETO DO SENADO DOS REIS: " + this.leiAtiva.nome + "!", NamedTextColor.GOLD));
      Bukkit.broadcast(Component.text(" Efeito global: " + this.leiAtiva.efeito + " (/senado para votar na próxima!)", NamedTextColor.YELLOW));
      Bukkit.broadcast(Component.text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.GOLD));
   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void bonusColheitaLei(BlockBreakEvent e) {
      if (this.leiAtiva == Senado.LeiGlobal.COLHEITA && e.getPlayer().getGameMode() == GameMode.SURVIVAL) {
         if (e.getBlock().getBlockData() instanceof Ageable ag && ag.getAge() >= ag.getMaximumAge()) {
            if (ThreadLocalRandom.current().nextDouble() < 0.25) {
               for (ItemStack d : e.getBlock().getDrops(e.getPlayer().getInventory().getItemInMainHand(), e.getPlayer())) {
                  if (d != null && !d.getType().isAir()) {
                     e.getBlock().getWorld().dropItemNaturally(e.getBlock().getLocation().add(0.5, 0.3, 0.5), new ItemStack(d.getType(), 1));
                     break;
                  }
               }
            }
         }
      }
   }

   public void abrir(Player pl) {
      Senado.HolderSenado h = new Senado.HolderSenado();
      Inventory inv = Bukkit.createInventory(h, 27, Component.text("Senado dos Reis"));
      h.inv = inv;
      Dados.Reino meu = this.p.armazem.reinoDe(pl.getUniqueId());
      boolean podeVotar = meu != null && pl.getUniqueId().equals(meu.dono);
      Senado.LeiGlobal meuVoto = meu == null ? null : this.votosPorReino.get(meu.id);
      long faltaH = Math.max(0L, (259200000L - (System.currentTimeMillis() - this.inicioCicloMs)) / 3600000L);
      ItemStack atual = new ItemStack(this.leiAtiva.icone);
      atual.setData(DataComponentTypes.ITEM_NAME, Component.text("\ud83c\udfdb Lei Ativa: " + this.leiAtiva.nome, NamedTextColor.GREEN));
      atual.setData(
         DataComponentTypes.LORE,
         ItemLore.lore(
            List.of(
               Component.text(this.leiAtiva.efeito, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
               Component.text("Próxima apuração em ~" + faltaH + "h · Total de votos: " + this.votosPorReino.size(), NamedTextColor.AQUA)
                  .decoration(TextDecoration.ITALIC, false)
            )
         )
      );
      atual.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
      inv.setItem(4, atual);
      int[] slots = new int[]{10, 12, 14, 16};
      Senado.LeiGlobal[] leis = Senado.LeiGlobal.values();

      for (int i = 0; i < leis.length; i++) {
         Senado.LeiGlobal l = leis[i];
         long votos = this.votosPorReino.values().stream().filter(v -> v == l).count();
         boolean votado = meuVoto == l;
         ItemStack it = new ItemStack(l.icone);
         it.setData(
            DataComponentTypes.ITEM_NAME, Component.text((votado ? "✔ " : "\ud83c\udfdb ") + l.nome, votado ? NamedTextColor.GREEN : NamedTextColor.GOLD)
         );
         it.setData(
            DataComponentTypes.LORE,
            ItemLore.lore(
               List.of(
                  Component.text(l.efeito, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                  Component.text("Votos atuais: " + votos, NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false),
                  Component.text(
                        podeVotar ? "▶ Clique para votar pelo seu reino!" : "Apenas soberanos de reinos votam.",
                        podeVotar ? NamedTextColor.GREEN : NamedTextColor.DARK_GRAY
                     )
                     .decoration(TextDecoration.ITALIC, false)
               )
            )
         );
         if (votado) {
            it.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
         }

         inv.setItem(slots[i], it);
      }

      pl.openInventory(inv);
   }

   @EventHandler
   public void clicar(InventoryClickEvent e) {
      if (e.getView().getTopInventory().getHolder() instanceof Senado.HolderSenado) {
         e.setCancelled(true);
         if (e.getWhoClicked() instanceof Player pl) {
            int idx = e.getRawSlot() == 10 ? 0 : (e.getRawSlot() == 12 ? 1 : (e.getRawSlot() == 14 ? 2 : (e.getRawSlot() == 16 ? 3 : -1)));
            if (idx >= 0) {
               Dados.Reino meu = this.p.armazem.reinoDe(pl.getUniqueId());
               if (meu != null && pl.getUniqueId().equals(meu.dono)) {
                  Senado.LeiGlobal escolhida = Senado.LeiGlobal.values()[idx];
                  this.votosPorReino.put(meu.id, escolhida);
                  this.salvar();
                  pl.sendMessage(Component.text("\ud83c\udfdb " + meu.nome + " votou em: " + escolhida.nome + "!", NamedTextColor.GOLD));
                  pl.playSound(pl.getLocation(), Sound.UI_BUTTON_CLICK, 0.8F, 1.2F);
                  this.abrir(pl);
               } else {
                  pl.sendMessage(Component.text("Apenas o soberano de um reino pode votar no Senado!", NamedTextColor.RED));
               }
            }
         }
      }
   }

   @EventHandler
   public void arrastar(InventoryDragEvent e) {
      if (e.getView().getTopInventory().getHolder() instanceof Senado.HolderSenado) {
         e.setCancelled(true);
      }
   }

   private void carregar() {
      if (this.arquivo.exists()) {
         YamlConfiguration y = YamlConfiguration.loadConfiguration(this.arquivo);

         try {
            this.leiAtiva = Senado.LeiGlobal.valueOf(y.getString("ativa", "ARCANA"));
         } catch (Exception var7) {
         }

         this.inicioCicloMs = y.getLong("inicioMs", System.currentTimeMillis());
         this.votosPorReino.clear();
         ConfigurationSection sec = y.getConfigurationSection("votos");
         if (sec != null) {
            for (String k : sec.getKeys(false)) {
               try {
                  this.votosPorReino.put(k, Senado.LeiGlobal.valueOf(sec.getString(k)));
               } catch (Exception var6) {
               }
            }
         }
      }
   }

   private void salvar() {
      YamlConfiguration y = new YamlConfiguration();
      y.set("ativa", this.leiAtiva.name());
      y.set("inicioMs", this.inicioCicloMs);

      for (Entry<String, Senado.LeiGlobal> e : this.votosPorReino.entrySet()) {
         y.set("votos." + e.getKey(), e.getValue().name());
      }

      try {
         y.save(this.arquivo);
      } catch (IOException var4) {
      }
   }

   @Override
   public boolean onCommand(CommandSender s, Command cmd, String label, String[] args) {
      if (args.length >= 1 && args[0].equalsIgnoreCase("apurar") && s.hasPermission("reinos.admin")) {
         this.apurarVotacao();
         return true;
      } else {
         if (s instanceof Player pl) {
            this.abrir(pl);
         }

         return true;
      }
   }

   @Override
   public List<String> onTabComplete(CommandSender s, Command cmd, String alias, String[] args) {
      return s.hasPermission("reinos.admin") && args.length == 1 ? List.of("apurar") : List.of();
   }

   private static final class HolderSenado implements InventoryHolder {
      Inventory inv;

      @Override
      public Inventory getInventory() {
         return this.inv;
      }
   }

   public static enum LeiGlobal {
      COLHEITA("colheita", "Lei da Colheita Abundante", Material.WHEAT, "+25% de chance de drop extra em toda colheita do servidor!"),
      EXPANSAO("expansao", "Lei da Expansão Imperial", Material.FILLED_MAP, "-30% de custo em coroas ao expandir o território com /reino expandir!"),
      FRONTEIRA("fronteira", "Lei da Fronteira Rica", Material.GOLD_BLOCK, "+50% coroas geradas em todos os Postos Avançados (/posto)!"),
      ARCANA("arcana", "Lei da Era Arcana", Material.EXPERIENCE_BOTTLE, "+25% de XP de aventura em todo o servidor!");

      public final String chave;
      public final String nome;
      public final Material icone;
      public final String efeito;

      private LeiGlobal(String chave, String nome, Material icone, String efeito) {
         this.chave = chave;
         this.nome = nome;
         this.icone = icone;
         this.efeito = efeito;
      }
   }
}
