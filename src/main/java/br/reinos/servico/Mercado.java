package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.menu.Menus;
import br.reinos.modelo.Dados;
import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public final class Mercado implements CommandExecutor, Listener {
   private static final int POR_PAGINA = 45;
   private final ReinosPlugin p;
   private final File arquivo;
   private final Map<String, Mercado.Oferta> ofertas = new LinkedHashMap<>();

   public Mercado(ReinosPlugin p) {
      this.p = p;
      this.arquivo = new File(p.getDataFolder(), "mercado.yml");
      this.carregar();
   }

   private double taxa() {
      return Math.max(0.0, Math.min(50.0, this.p.getConfig().getDouble("mercado.taxa-percentual", 5.0))) / 100.0;
   }

   private long validade() {
      return this.p.getConfig().getLong("mercado.dias-validade", 7L) * 86400000L;
   }

   private boolean vencida(Mercado.Oferta o) {
      return System.currentTimeMillis() - o.criada > this.validade();
   }

   @Override
   public boolean onCommand(CommandSender s, Command cmd, String label, String[] a) {
      if (s instanceof Player pl) {
         if (!this.p.getConfig().getBoolean("mercado.ativo", true)) {
            pl.sendMessage(Component.text("O mercado está fechado neste servidor.", NamedTextColor.GRAY));
            return true;
         } else {
            String sub = a.length == 0 ? "" : a[0].toLowerCase();
            switch (sub) {
               case "vender":
                  this.vender(pl, a);
                  break;
               case "minhas":
                  this.abrir(pl, true, 0);
                  break;
               default:
                  this.abrir(pl, false, 0);
            }

            return true;
         }
      } else {
         s.sendMessage("Só jogadores.");
         return true;
      }
   }

   private void vender(Player pl, String[] a) {
      if (a.length < 2) {
         pl.sendMessage(Component.text("Use /mercado vender <preço>, com o item na mão.", NamedTextColor.RED));
      } else {
         double preco;
         try {
            preco = Math.floor(Double.parseDouble(a[1].replace(',', '.')));
         } catch (NumberFormatException var10) {
            preco = -1.0;
         }

         if (preco >= 1.0 && preco <= 1000000.0) {
            ItemStack mao = pl.getInventory().getItemInMainHand();
            if (mao.getType() == Material.AIR) {
               pl.sendMessage(Component.text("Segure na mão o que quer vender.", NamedTextColor.RED));
            } else {
               long minhas = this.ofertas.values().stream().filter(ox -> ox.dono.equals(pl.getUniqueId())).count();
               int max = this.p.getConfig().getInt("mercado.max-ofertas", 10);
               if (minhas >= max) {
                  pl.sendMessage(Component.text("Você já tem " + max + " ofertas. Retire alguma em /mercado minhas.", NamedTextColor.RED));
               } else {
                  Mercado.Oferta o = new Mercado.Oferta(
                     UUID.randomUUID().toString().substring(0, 8), pl.getUniqueId(), pl.getName(), mao.clone(), preco, System.currentTimeMillis()
                  );
                  pl.getInventory().setItemInMainHand(null);
                  this.ofertas.put(o.id, o);
                  this.salvar();
                  pl.sendMessage(
                     Component.text(
                        "À venda por "
                           + Painel.formatar(preco)
                           + " coroas: "
                           + o.item.getAmount()
                           + "x "
                           + nome(o.item)
                           + ". Taxa de "
                           + Math.round(this.taxa() * 100.0)
                           + "% na venda.",
                        NamedTextColor.GOLD
                     )
                  );
               }
            }
         } else {
            pl.sendMessage(Component.text("Preço inválido: de 1 a 1.000.000 coroas.", NamedTextColor.RED));
         }
      }
   }

   private void abrir(Player pl, boolean minhas, int pagina) {
      List<Mercado.Oferta> lista = new ArrayList<>();

      for (Mercado.Oferta o : this.ofertas.values()) {
         if (minhas ? o.dono.equals(pl.getUniqueId()) : !this.vencida(o)) {
            lista.add(o);
         }
      }

      int paginas = Math.max(1, (lista.size() + 45 - 1) / 45);
      pagina = Math.max(0, Math.min(pagina, paginas - 1));
      Mercado.Tela t = new Mercado.Tela(minhas, pagina);
      t.inv = Bukkit.createInventory(t, 54, Menus.titulo(5, minhas ? "Minhas ofertas" : "Mercado · página " + (pagina + 1) + "/" + paginas));

      for (int i = 0; i < 45 && pagina * 45 + i < lista.size(); i++) {
         Mercado.Oferta ox = lista.get(pagina * 45 + i);
         t.inv.setItem(i, this.vitrine(ox, minhas));
         t.ids.add(ox.id);
      }

      if (pagina > 0) {
         t.inv.setItem(45, botao(Material.ARROW, "Página anterior"));
      }

      if (pagina < paginas - 1) {
         t.inv.setItem(53, botao(Material.ARROW, "Próxima página"));
      }

      Dados.Jogador j = this.p.armazem.jogadores.get(pl.getUniqueId());
      t.inv.setItem(49, botao(Material.GOLD_NUGGET, "Suas coroas: " + Painel.formatar(j == null ? 0.0 : j.coroas)));
      pl.openInventory(t.inv);
   }

   private ItemStack vitrine(Mercado.Oferta o, boolean minhas) {
      ItemStack it = o.item.clone();
      ItemMeta m = it.getItemMeta();
      List<Component> lore = m.hasLore() && m.lore() != null ? new ArrayList<>(m.lore()) : new ArrayList<>();
      lore.add(Component.empty());
      lore.add(Component.text("Preço: " + Painel.formatar(o.preco) + " coroas", NamedTextColor.GOLD).decoration(TextDecoration.ITALIC, false));
      lore.add(Component.text("Vendedor: " + o.nomeDono, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
      if (minhas && this.vencida(o)) {
         lore.add(Component.text("Vencida: clique para pegar de volta", NamedTextColor.RED).decoration(TextDecoration.ITALIC, false));
      } else {
         lore.add(Component.text(minhas ? "Clique para retirar" : "Clique para comprar", NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false));
      }

      m.lore(lore);
      it.setItemMeta(m);
      return it;
   }

   private static ItemStack botao(Material mat, String texto) {
      ItemStack it = new ItemStack(mat);
      ItemMeta m = it.getItemMeta();
      m.displayName(Component.text(texto, NamedTextColor.GOLD).decoration(TextDecoration.ITALIC, false));
      it.setItemMeta(m);
      return it;
   }

   @EventHandler
   public void clicar(InventoryClickEvent e) {
      if (e.getInventory().getHolder() instanceof Mercado.Tela t) {
         e.setCancelled(true);
         if (e.getWhoClicked() instanceof Player pl && e.getClickedInventory() == t.inv) {
            int slot = e.getRawSlot();
            if (slot == 45) {
               this.abrir(pl, t.minhas, t.pagina - 1);
            } else if (slot == 53) {
               this.abrir(pl, t.minhas, t.pagina + 1);
            } else if (slot >= 0 && slot < t.ids.size()) {
               Mercado.Oferta o = this.ofertas.get(t.ids.get(slot));
               if (o == null) {
                  pl.sendMessage(Component.text("Essa oferta já saiu do mercado.", NamedTextColor.RED));
                  this.abrir(pl, t.minhas, t.pagina);
               } else {
                  if (t.minhas) {
                     this.retirar(pl, o);
                  } else {
                     this.comprar(pl, o);
                  }

                  this.abrir(pl, t.minhas, t.pagina);
               }
            }
         }
      }
   }

   @EventHandler
   public void arrastar(InventoryDragEvent e) {
      if (e.getInventory().getHolder() instanceof Mercado.Tela) {
         e.setCancelled(true);
      }
   }

   private void retirar(Player pl, Mercado.Oferta o) {
      if (o.dono.equals(pl.getUniqueId())) {
         if (pl.getInventory().firstEmpty() < 0) {
            pl.sendMessage(Component.text("Inventário cheio.", NamedTextColor.RED));
         } else {
            this.ofertas.remove(o.id);
            this.salvar();
            pl.getInventory().addItem(new ItemStack[]{o.item.clone()});
            pl.sendMessage(Component.text("Oferta retirada.", NamedTextColor.GRAY));
         }
      }
   }

   private void comprar(Player pl, Mercado.Oferta o) {
      if (o.dono.equals(pl.getUniqueId())) {
         pl.sendMessage(Component.text("Essa oferta é sua; retire em /mercado minhas.", NamedTextColor.RED));
      } else if (this.vencida(o)) {
         pl.sendMessage(Component.text("Essa oferta venceu.", NamedTextColor.RED));
      } else {
         Dados.Jogador comprador = this.p.armazem.jogador(pl.getUniqueId(), pl.getName());
         if (comprador.coroas < o.preco) {
            pl.sendMessage(Component.text("Faltam " + Painel.formatar(o.preco - comprador.coroas) + " coroas.", NamedTextColor.RED));
         } else if (pl.getInventory().firstEmpty() < 0) {
            pl.sendMessage(Component.text("Inventário cheio.", NamedTextColor.RED));
         } else {
            this.ofertas.remove(o.id);
            comprador.coroas = comprador.coroas - o.preco;
            double imposto = Math.floor(o.preco * this.taxa());
            Dados.Jogador vendedor = this.p.armazem.jogador(o.dono, o.nomeDono);
            vendedor.coroas = vendedor.coroas + (o.preco - imposto);
            Dados.Reino rv = this.p.armazem.reinoDe(o.dono);
            if (rv != null) {
               rv.tesouro += imposto;
            }

            if (this.p.perfil != null) {
               this.p.perfil.somar(o.dono, Perfil.Stat.VENDAS, 1L);
            }

            this.salvar();
            this.p.armazem.salvar();
            pl.getInventory().addItem(new ItemStack[]{o.item.clone()});
            pl.sendMessage(
               Component.text("Comprado: " + o.item.getAmount() + "x " + nome(o.item) + " por " + Painel.formatar(o.preco) + " coroas.", NamedTextColor.GOLD)
            );
            Player v = Bukkit.getPlayer(o.dono);
            if (v != null) {
               v.sendMessage(
                  Component.text(
                     pl.getName() + " comprou seu " + nome(o.item) + "; você recebeu " + Painel.formatar(o.preco - imposto) + " coroas.", NamedTextColor.GOLD
                  )
               );
            }
         }
      }
   }

   @EventHandler
   public void entrou(PlayerJoinEvent e) {
      Player pl = e.getPlayer();
      int devolvidas = 0;

      for (Mercado.Oferta o : List.copyOf(this.ofertas.values())) {
         if (o.dono.equals(pl.getUniqueId()) && this.vencida(o)) {
            this.ofertas.remove(o.id);
            pl.getInventory().addItem(new ItemStack[]{o.item.clone()}).values().forEach(sobra -> pl.getWorld().dropItemNaturally(pl.getLocation(), sobra));
            devolvidas++;
         }
      }

      if (devolvidas > 0) {
         this.salvar();
         pl.sendMessage(Component.text(devolvidas + " oferta(s) venceram no mercado e voltaram para você.", NamedTextColor.GOLD));
      }
   }

   private static String nome(ItemStack it) {
      ItemMeta m = it.getItemMeta();
      return m != null && m.hasDisplayName() && m.displayName() != null
         ? PlainTextComponentSerializer.plainText().serialize(m.displayName())
         : it.getType().name().toLowerCase().replace('_', ' ');
   }

   private void carregar() {
      YamlConfiguration y = YamlConfiguration.loadConfiguration(this.arquivo);
      ConfigurationSection sec = y.getConfigurationSection("ofertas");
      if (sec != null) {
         for (String id : sec.getKeys(false)) {
            ConfigurationSection o = sec.getConfigurationSection(id);
            ItemStack it = o == null ? null : o.getItemStack("item");
            if (it != null) {
               try {
                  this.ofertas
                     .put(
                        id,
                        new Mercado.Oferta(id, UUID.fromString(o.getString("dono")), o.getString("nome", "?"), it, o.getDouble("preco"), o.getLong("criada"))
                     );
               } catch (IllegalArgumentException var8) {
                  this.p.getLogger().warning("mercado.yml: oferta inválida " + id);
               }
            }
         }
      }
   }

   private void salvar() {
      YamlConfiguration y = new YamlConfiguration();

      for (Mercado.Oferta o : this.ofertas.values()) {
         String k = "ofertas." + o.id;
         y.set(k + ".dono", o.dono.toString());
         y.set(k + ".nome", o.nomeDono);
         y.set(k + ".item", o.item);
         y.set(k + ".preco", o.preco);
         y.set(k + ".criada", o.criada);
      }

      try {
         y.save(this.arquivo);
      } catch (Exception var5) {
         this.p.getLogger().warning("Não salvou mercado.yml: " + var5.getMessage());
      }
   }

   private static final class Oferta {
      final String id;
      final UUID dono;
      final String nomeDono;
      final ItemStack item;
      final double preco;
      final long criada;

      Oferta(String id, UUID dono, String nomeDono, ItemStack item, double preco, long criada) {
         this.id = id;
         this.dono = dono;
         this.nomeDono = nomeDono;
         this.item = item;
         this.preco = preco;
         this.criada = criada;
      }
   }

   private static final class Tela implements InventoryHolder {
      final boolean minhas;
      final int pagina;
      final List<String> ids = new ArrayList<>();
      Inventory inv;

      Tela(boolean minhas, int pagina) {
         this.minhas = minhas;
         this.pagina = pagina;
      }

      @Override
      public Inventory getInventory() {
         return this.inv;
      }
   }
}
