package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataType;

/**
 * Comando /acessorio: consulta e recuperação do acessório/item inicial herdado da raça
 * mediante pagamento em itens vanilla temáticos.
 */
public final class AcessoriosRaciais implements CommandExecutor, TabCompleter {
   public record Ingrediente(Material material, int quantidade, String nome) {
   }

   public record Definicao(String chaveAcessorio, String nomeExibicao, List<Ingrediente> custo) {
   }

   private static final Map<Raca, Definicao> DEFINICOES = criarDefinicoes();
   private final ReinosPlugin p;

   public AcessoriosRaciais(ReinosPlugin p) {
      this.p = p;
   }

   private static Map<Raca, Definicao> criarDefinicoes() {
      Map<Raca, Definicao> m = new EnumMap<>(Raca.class);
      m.put(Raca.ANAO, new Definicao("barba_anao", "Barba de anão", List.of(
         new Ingrediente(Material.BROWN_WOOL, 4, "Lã Marrom"),
         new Ingrediente(Material.IRON_INGOT, 4, "Barra de Ferro"),
         new Ingrediente(Material.GOLD_NUGGET, 2, "Pepita de Ouro")
      )));
      m.put(Raca.GNOMO, new Definicao("touca_gnomo", "Touca de gnomo", List.of(
         new Ingrediente(Material.RED_WOOL, 4, "Lã Vermelha"),
         new Ingrediente(Material.STRING, 4, "Linha"),
         new Ingrediente(Material.AMETHYST_SHARD, 2, "Fragmento de Ametista")
      )));
      m.put(Raca.ELFO, new Definicao("orelhas_elfo", "Orelhas de elfo", List.of(
         new Ingrediente(Material.EMERALD, 2, "Esmeralda"),
         new Ingrediente(Material.OAK_LEAVES, 8, "Folhas de Carvalho"),
         new Ingrediente(Material.GOLD_NUGGET, 2, "Pepita de Ouro")
      )));
      m.put(Raca.ELFO_SOMBRIO, new Definicao("orelhas_elfo_sombrio", "Orelhas de elfo sombrio", List.of(
         new Ingrediente(Material.AMETHYST_SHARD, 4, "Fragmento de Ametista"),
         new Ingrediente(Material.OBSIDIAN, 2, "Obsidiana"),
         new Ingrediente(Material.ENDER_PEARL, 2, "Pérola do Fim")
      )));
      m.put(Raca.GOBLIN, new Definicao("orelhas_goblin", "Orelhas de goblin", List.of(
         new Ingrediente(Material.SLIME_BALL, 4, "Bola de Slime"),
         new Ingrediente(Material.COPPER_INGOT, 4, "Barra de Cobre"),
         new Ingrediente(Material.GOLD_NUGGET, 2, "Pepita de Ouro")
      )));
      m.put(Raca.ORC, new Definicao("presas_orc", "Presas de orc", List.of(
         new Ingrediente(Material.BONE, 6, "Osso"),
         new Ingrediente(Material.LEATHER, 4, "Couro"),
         new Ingrediente(Material.IRON_INGOT, 2, "Barra de Ferro")
      )));
      m.put(Raca.MEIO_GIGANTE, new Definicao("faixa_meio_gigante", "Faixa de meio-gigante", List.of(
         new Ingrediente(Material.LEATHER, 6, "Couro"),
         new Ingrediente(Material.IRON_INGOT, 4, "Barra de Ferro"),
         new Ingrediente(Material.STRING, 4, "Linha")
      )));
      m.put(Raca.DRACONIANO, new Definicao("chifres_draconiano", "Chifres de draconiano", List.of(
         new Ingrediente(Material.BLAZE_POWDER, 4, "Pó de Blaze"),
         new Ingrediente(Material.MAGMA_CREAM, 2, "Creme de Magma"),
         new Ingrediente(Material.BONE, 4, "Osso")
      )));
      m.put(Raca.MORTO_VIVO, new Definicao("flecha_morto_vivo", "Flecha de morto-vivo", List.of(
         new Ingrediente(Material.ARROW, 8, "Flecha"),
         new Ingrediente(Material.BONE, 4, "Osso"),
         new Ingrediente(Material.ROTTEN_FLESH, 4, "Carne Podre")
      )));
      m.put(Raca.TRITAO, new Definicao("barbatanas_tritao", "Barbatanas de tritão", List.of(
         new Ingrediente(Material.PRISMARINE_SHARD, 6, "Fragmento de Prismarinho"),
         new Ingrediente(Material.PRISMARINE_CRYSTALS, 4, "Cristais de Prismarinho"),
         new Ingrediente(Material.KELP, 4, "Alga")
      )));
      m.put(Raca.LICANTROPO, new Definicao("orelhas_licantropo", "Orelhas de licantropo", List.of(
         new Ingrediente(Material.GRAY_WOOL, 4, "Lã Cinza"),
         new Ingrediente(Material.LEATHER, 4, "Couro"),
         new Ingrediente(Material.BONE, 4, "Osso")
      )));
      m.put(Raca.FADA, new Definicao("halo_fada", "Auréola de fada", List.of(
         new Ingrediente(Material.GOLD_INGOT, 4, "Barra de Ouro"),
         new Ingrediente(Material.GLOWSTONE_DUST, 8, "Pó de Pedra Luminosa"),
         new Ingrediente(Material.AMETHYST_SHARD, 4, "Fragmento de Ametista")
      )));
      m.put(Raca.MUMIA, new Definicao("faixas_mumia", "Faixas de múmia", List.of(
         new Ingrediente(Material.PAPER, 8, "Papel"),
         new Ingrediente(Material.STRING, 6, "Linha"),
         new Ingrediente(Material.GOLD_INGOT, 2, "Barra de Ouro")
      )));
      m.put(Raca.VAMPIRO, new Definicao("gola_vampiro", "Gola de vampiro", List.of(
         new Ingrediente(Material.RED_WOOL, 4, "Lã Vermelha"),
         new Ingrediente(Material.BLACK_WOOL, 4, "Lã Preta"),
         new Ingrediente(Material.REDSTONE, 4, "Pó de Redstone")
      )));
      return Collections.unmodifiableMap(m);
   }

   public static Definicao definicao(Raca r) {
      return r == null ? null : DEFINICOES.get(r);
   }

   public static boolean possuiAcessorioHerdado(Raca r) {
      return r != null && r.acessorio != null && DEFINICOES.containsKey(r);
   }

   public static Map<Raca, Definicao> todasDefinicoes() {
      return DEFINICOES;
   }

   @Override
   public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
      if (!(sender instanceof Player pl)) {
         sender.sendMessage(Component.text("Este comando só pode ser usado por jogadores.", NamedTextColor.RED));
         return true;
      }

      Dados.Jogador j = this.p.armazem.jogadores.get(pl.getUniqueId());
      if (j == null || !j.escolheuOrigem() || j.raca == null) {
         pl.sendMessage(Component.text("Você ainda não escolheu sua raça. Use /origem primeiro.", NamedTextColor.RED));
         return true;
      }

      Raca r = j.raca;
      Definicao def = definicao(r);
      if (r.acessorio == null || def == null) {
         pl.sendMessage(
            Component.text(
               "A sua raça (" + r.nome(j.sexo) + ") não possui acessório ou item inicial herdado para recuperar.",
               NamedTextColor.YELLOW
            )
         );
         return true;
      }

      String sub = args.length == 0 ? "info" : args[0].toLowerCase(Locale.ROOT);
      switch (sub) {
         case "info" -> this.mostrarInfo(pl, j, def);
         case "recuperar" -> this.recuperar(pl, j, def);
         default -> pl.sendMessage(Component.text("Uso: /acessorio [info|recuperar]", NamedTextColor.YELLOW));
      }
      return true;
   }

   private void mostrarInfo(Player pl, Dados.Jogador j, Definicao def) {
      boolean jaTem = this.p.racas.temAcessorio(pl, def.chaveAcessorio());
      pl.sendMessage(Component.text("— Acessório Racial (" + j.raca.nome(j.sexo) + ") —", NamedTextColor.GOLD));
      pl.sendMessage(
         Component.text("Item herdado: ", NamedTextColor.GRAY)
            .append(Component.text(def.nomeExibicao(), NamedTextColor.YELLOW))
            .append(Component.text(jaTem ? " (você já está com ele)" : " (não encontrado no inventário/cabeça)", jaTem ? NamedTextColor.GREEN : NamedTextColor.RED))
      );
      pl.sendMessage(Component.text("Custo para recuperar:", NamedTextColor.GRAY));
      for (Ingrediente ing : def.custo()) {
         int tem = contarVanilla(pl.getInventory(), ing.material());
         boolean ok = tem >= ing.quantidade();
         pl.sendMessage(
            Component.text(" • " + ing.quantidade() + "x " + ing.nome(), ok ? NamedTextColor.GREEN : NamedTextColor.WHITE)
               .append(Component.text(" (você tem " + tem + ")", ok ? NamedTextColor.DARK_GREEN : NamedTextColor.RED))
         );
      }
      if (jaTem) {
         pl.sendMessage(Component.text("Você já possui este acessório; não é necessário recuperá-lo.", NamedTextColor.GRAY));
      } else {
         pl.sendMessage(Component.text("Use /acessorio recuperar quando tiver os itens acima no inventário.", NamedTextColor.GOLD));
      }
   }

   private void recuperar(Player pl, Dados.Jogador j, Definicao def) {
      if (this.p.racas.temAcessorio(pl, def.chaveAcessorio())) {
         pl.sendMessage(
            Component.text(
               "Você já possui " + def.nomeExibicao() + " no inventário ou equipado na cabeça.",
               NamedTextColor.YELLOW
            )
         );
         return;
      }

      PlayerInventory inv = pl.getInventory();
      Map<Ingrediente, Integer> faltando = new LinkedHashMap<>();
      for (Ingrediente ing : def.custo()) {
         int tem = contarVanilla(inv, ing.material());
         if (tem < ing.quantidade()) {
            faltando.put(ing, ing.quantidade() - tem);
         }
      }

      if (!faltando.isEmpty()) {
         pl.sendMessage(Component.text("Faltam itens para recuperar " + def.nomeExibicao() + ":", NamedTextColor.RED));
         for (Ingrediente ing : def.custo()) {
            int falta = faltando.getOrDefault(ing, 0);
            if (falta > 0) {
               pl.sendMessage(
                  Component.text(" • " + ing.quantidade() + "x " + ing.nome() + " (faltam " + falta + ")", NamedTextColor.RED)
               );
            } else {
               pl.sendMessage(Component.text(" • " + ing.quantidade() + "x " + ing.nome() + " (OK)", NamedTextColor.GREEN));
            }
         }
         return;
      }

      for (Ingrediente ing : def.custo()) {
         consumirVanilla(inv, ing.material(), ing.quantidade());
      }

      ItemStack acessorio = this.p.racas.itemAcessorio(def.chaveAcessorio());
      pl.getPersistentDataContainer().set(new NamespacedKey(this.p, "acessorio_entregue"), PersistentDataType.STRING, def.chaveAcessorio());

      ItemStack capacete = inv.getHelmet();
      boolean equipado = capacete == null || capacete.isEmpty();
      if (equipado) {
         inv.setHelmet(acessorio);
      } else {
         Map<Integer, ItemStack> sobra = inv.addItem(acessorio);
         if (!sobra.isEmpty()) {
            sobra.values().forEach(s -> pl.getWorld().dropItemNaturally(pl.getLocation(), s));
         }
      }

      pl.playSound(pl.getLocation(), Sound.ITEM_ARMOR_EQUIP_GOLD, 1.0F, 1.15F);
      pl.sendMessage(
         Component.text(
            "✦ Você recuperou " + def.nomeExibicao() + "! " + (equipado ? "Equipado automaticamente na cabeça." : "Colocado no seu inventário."),
            NamedTextColor.GREEN
         )
      );
   }

   /** Garante que itens customizados com PDC (ex.: itens do REINOS/ReinosMundo feitos de papel/osso) nunca sejam consumidos como ingrediente vanilla. */
   public static boolean ehItemVanillaSimples(ItemStack it, Material mat) {
      if (it == null || it.isEmpty() || it.getType() != mat) {
         return false;
      }
      return !it.hasItemMeta() || it.getItemMeta().getPersistentDataContainer().isEmpty();
   }

   private static int contarVanilla(PlayerInventory inv, Material mat) {
      int total = 0;
      for (ItemStack it : inv.getStorageContents()) {
         if (ehItemVanillaSimples(it, mat)) {
            total += it.getAmount();
         }
      }
      ItemStack off = inv.getItemInOffHand();
      if (ehItemVanillaSimples(off, mat)) {
         total += off.getAmount();
      }
      return total;
   }

   private static void consumirVanilla(PlayerInventory inv, Material mat, int qtd) {
      int restante = qtd;
      ItemStack[] storage = inv.getStorageContents();
      for (int i = 0; i < storage.length && restante > 0; i++) {
         ItemStack it = storage[i];
         if (!ehItemVanillaSimples(it, mat)) continue;
         int tirar = Math.min(restante, it.getAmount());
         if (tirar == it.getAmount()) {
            storage[i] = null;
         } else {
            it.setAmount(it.getAmount() - tirar);
         }
         restante -= tirar;
      }
      inv.setStorageContents(storage);

      if (restante > 0) {
         ItemStack off = inv.getItemInOffHand();
         if (ehItemVanillaSimples(off, mat)) {
            int tirar = Math.min(restante, off.getAmount());
            if (tirar == off.getAmount()) {
               inv.setItemInOffHand(null);
            } else {
               off.setAmount(off.getAmount() - tirar);
               inv.setItemInOffHand(off);
            }
         }
      }
   }

   @Override
   public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
      if (args.length == 1) {
         String pref = args[0].toLowerCase(Locale.ROOT);
         List<String> out = new ArrayList<>();
         for (String op : List.of("info", "recuperar")) {
            if (op.startsWith(pref)) {
               out.add(op);
            }
         }
         return out;
      }
      return List.of();
   }
}
