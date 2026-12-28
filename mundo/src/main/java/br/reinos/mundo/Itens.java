package br.reinos.mundo;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.FoodProperties;
import io.papermc.paper.datacomponent.item.ItemAttributeModifiers;
import io.papermc.paper.datacomponent.item.ItemLore;
import io.papermc.paper.datacomponent.item.attribute.AttributeModifierDisplay;
import java.util.*;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public final class Itens implements Listener {
    private final MundoPlugin p;
    public final NamespacedKey chave;
    private final List<NamespacedKey> receitas = new ArrayList<>();
    private final Map<Material, List<NamespacedKey>> pistas = new EnumMap<>(Material.class);
    private int total;
    private static final Set<String> SEM_BLOCO = Set.of("movel", "semente", "material", "bloco");

    public Itens(MundoPlugin p) {
        this.p = p;
        this.chave = new NamespacedKey(p, "item");
    }

    public String id(ItemStack it) {
        if (it == null || it.getType().isAir() || !it.hasItemMeta()) return null;
        return it.getItemMeta().getPersistentDataContainer().get(chave, PersistentDataType.STRING);
    }

    public JsonObject dados(ItemStack it) { String id = id(it); return id == null ? null : p.catalogo.itens.get(id); }

    public ItemStack criar(String id, int qtd) {
        JsonObject d = p.catalogo.itens.get(id);
        if (d == null) throw new IllegalArgumentException("item desconhecido: " + id);
        String tipo = Catalogo.txt(d, "tipo", "material");
        Material base = Material.matchMaterial(Catalogo.txt(d, "base", "PAPER"));
        // itens que viram bloco ou servem de ingrediente vanilla usam papel por baixo (não colocam bloco errado)
        if (base == null || SEM_BLOCO.contains(tipo) && base.isBlock() || tipo.equals("semente") || tipo.equals("movel") || tipo.equals("bloco")) base = Material.PAPER;
        ItemStack it = ItemStack.of(base, Math.max(1, qtd));
        aparencia(it, id, tipo);
        it.setData(DataComponentTypes.ITEM_NAME, Component.text(Catalogo.txt(d, "nome", id), cor(tipo)));
        List<Component> lore = new ArrayList<>();
        switch (tipo) {
            case "magia" -> {
                it.setData(DataComponentTypes.MAX_STACK_SIZE, 1);
                lore.add(linha("Mana: " + (int) Catalogo.num(d, "mana", 10) + " · Recarga: " + fmt(Catalogo.num(d, "recarga", 1)) + "s", NamedTextColor.AQUA));
                lore.add(linha(descricaoMagia(id), NamedTextColor.GRAY));
                lore.add(linha("Clique direito para lançar", NamedTextColor.DARK_GRAY));
            }
            case "arma" -> {
                double dano = Catalogo.num(d, "dano", 5), vel = Catalogo.num(d, "velocidade", 1.6), alc = Catalogo.num(d, "alcance", 3);
                var mods = ItemAttributeModifiers.itemAttributes();
                mods.addModifier(Attribute.ATTACK_DAMAGE, mod("dano", dano - 1), EquipmentSlotGroup.MAINHAND, AttributeModifierDisplay.reset());
                mods.addModifier(Attribute.ATTACK_SPEED, mod("velocidade", vel - 4), EquipmentSlotGroup.MAINHAND, AttributeModifierDisplay.reset());
                if (alc != 3) mods.addModifier(Attribute.ENTITY_INTERACTION_RANGE, mod("alcance", alc - 3), EquipmentSlotGroup.MAINHAND, AttributeModifierDisplay.reset());
                it.setData(DataComponentTypes.ATTRIBUTE_MODIFIERS, mods.build());
                lore.add(linha(descricaoArma(id), NamedTextColor.GRAY));
            }
            case "comida" -> {
                it.setData(DataComponentTypes.FOOD, FoodProperties.food().nutrition((int) Catalogo.num(d, "fome", 4))
                        .saturation((float) Catalogo.num(d, "saturacao", 2)).canAlwaysEat(d.has("efeitos")).build());
                if (d.has("efeitos")) for (var e : d.getAsJsonArray("efeitos")) {
                    JsonArray ef = e.getAsJsonArray();
                    lore.add(linha("+ " + nomeEfeito(ef.get(0).getAsString()) + " (" + ef.get(1).getAsInt() + "s)", NamedTextColor.BLUE));
                }
            }
            case "semente" -> lore.add(linha("Plante em terra arada (clique direito)", NamedTextColor.GRAY));
            case "bloco" -> lore.add(linha("Bloco do REINOS Mundo" + (d.has("luz") && d.get("luz").getAsBoolean() ? " · brilha" : ""), NamedTextColor.GRAY));
            case "movel" -> lore.add(linha(Catalogo.txt(d, "teto", "").equals("true") || d.has("teto") ? "Clique embaixo de um bloco para pendurar" : "Clique direito num bloco para colocar", NamedTextColor.GRAY));
            case "equipamento", "ferramenta" -> it.setData(DataComponentTypes.MAX_STACK_SIZE, 1);
            default -> { if (!d.has("descricao")) lore.add(linha("Material do REINOS Mundo", NamedTextColor.DARK_GRAY)); }
        }
        if (d.has("descricao")) lore.add(linha(Catalogo.txt(d, "descricao", ""), NamedTextColor.GRAY));
        if (d.has("tingir")) it.setData(DataComponentTypes.DYED_COLOR, io.papermc.paper.datacomponent.item.DyedItemColor.dyedItemColor(Color.fromRGB(Integer.parseInt(Catalogo.txt(d, "tingir", "#000000").substring(1), 16))));
        it.setData(DataComponentTypes.LORE, ItemLore.lore(lore));
        it.editMeta(m -> m.getPersistentDataContainer().set(chave, PersistentDataType.STRING, id));
        return it;
    }

    /**
     * Móvel é papel com um texto que o pack reconhece: sem o pack aparece papel com o nome, e não o cubo roxo e preto.
     * Se o servidor entrega um pack que não é o deste JAR, fica o jeito antigo, que o pack antigo entende.
     */
    private void aparencia(ItemStack it, String id, String tipo) {
        if (tipo.equals("movel") && p.pack.doJar()) {
            it.resetData(DataComponentTypes.ITEM_MODEL);
            it.setData(DataComponentTypes.CUSTOM_MODEL_DATA, texto(id));
        } else {
            it.resetData(DataComponentTypes.CUSTOM_MODEL_DATA);
            it.setData(DataComponentTypes.ITEM_MODEL, Key.key(MundoPlugin.NS, id));
        }
    }

    static io.papermc.paper.datacomponent.item.CustomModelData texto(String caminho) {
        return io.papermc.paper.datacomponent.item.CustomModelData.customModelData().addString(MundoPlugin.NS + ":" + caminho).build();
    }

    /** Móvel feito por uma versão anterior passa a ter a aparência de reserva. Devolve se mudou. */
    boolean atualizar(ItemStack it) {
        String id = id(it);
        JsonObject d = id == null ? null : p.catalogo.itens.get(id);
        if (d == null || !"movel".equals(Catalogo.txt(d, "tipo", "")) || it.isDataOverridden(DataComponentTypes.CUSTOM_MODEL_DATA) == p.pack.doJar()) return false;
        aparencia(it, id, "movel");
        return true;
    }

    private void atualizar(Inventory inv) {
        ItemStack[] itens = inv.getContents();
        for (int i = 0; i < itens.length; i++) if (itens[i] != null && atualizar(itens[i])) inv.setItem(i, itens[i]);
    }

    @EventHandler
    public void abriu(org.bukkit.event.inventory.InventoryOpenEvent e) { atualizar(e.getInventory()); }

    private AttributeModifier mod(String nome, double v) {
        return new AttributeModifier(new NamespacedKey(p, "arma_" + nome), v, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND);
    }

    private static Component linha(String t, NamedTextColor c) { return Component.text(t, c).decoration(TextDecoration.ITALIC, false); }
    private static String fmt(double d) { return d == Math.floor(d) ? String.valueOf((int) d) : String.valueOf(d); }

    private static NamedTextColor cor(String tipo) {
        return switch (tipo) {
            case "magia" -> NamedTextColor.LIGHT_PURPLE;
            case "arma" -> NamedTextColor.GOLD;
            case "comida" -> NamedTextColor.GREEN;
            case "movel", "bloco" -> NamedTextColor.YELLOW;
            default -> NamedTextColor.WHITE;
        };
    }

    static String descricaoMagia(String id) {
        return switch (id) {
            case "varinha_faiscas" -> "Dispara faíscas que queimam o alvo";
            case "varinha_brisa" -> "Rajada de vento: impulsiona você e empurra inimigos";
            case "cajado_glacial" -> "Raio de gelo que fere e congela uma área";
            case "cajado_cura" -> "Cura você e os aliados próximos";
            case "grimorio_teleporte" -> "Teleporta até o bloco que você mira (24 blocos)";
            case "cajado_estelar" -> "Invoca 3 estrelas cadentes no ponto mirado (dano em área)";
            case "amuleto_celeste" -> "Bênção estelar: +4 corações de absorção, Resistência, Velocidade e limpa venenos";
            case "orbe_retorno" -> "Teleporta você de volta para sua cama ou Spawn";
            default -> "";
        };
    }

    static String descricaoArma(String id) {
        return switch (id) {
            case "adaga" -> "Rápida; dano dobrado pelas costas";
            case "alabarda" -> "Alcance longo (4,5 blocos)";
            case "martelo_guerra" -> "Lento e pesado; atordoa e quebra escudos";
            case "foice" -> "Golpe em arco que atinge quem estiver ao lado";
            case "espada_celeste" -> "Lâmina estelar: +2 dano mágico (+4 à noite) e marca o alvo com Brilho";
            default -> "";
        };
    }

    static PotionEffectType efeito(String nome) {
        return Registry.EFFECT.get(NamespacedKey.minecraft(nome.toLowerCase(Locale.ROOT)));
    }

    static String nomeEfeito(String n) {
        return switch (n) {
            case "STRENGTH" -> "Força"; case "REGENERATION" -> "Regeneração"; case "HASTE" -> "Pressa";
            case "SPEED" -> "Velocidade"; case "RESISTANCE" -> "Resistência"; case "NAUSEA" -> "Tontura";
            case "ABSORPTION" -> "Absorção"; case "NIGHT_VISION" -> "Visão Noturna";
            default -> n.toLowerCase(Locale.ROOT);
        };
    }

    // ------------------------------------------------------------ receitas
    public void registrarReceitas() {
        for (var e : p.catalogo.receitas.entrySet()) {
          try {
            String id = e.getKey();
            if (!p.catalogo.itens.containsKey(id)) continue;
            JsonObject r = e.getValue();
            NamespacedKey k = new NamespacedKey(p, id);
            ShapedRecipe sr = new ShapedRecipe(k, criar(id, (int) Catalogo.num(r, "quantidade", 1)));
            List<String> forma = Catalogo.lista(r, "forma");
            sr.shape(forma.toArray(String[]::new));
            for (var l : r.getAsJsonObject("legenda").entrySet()) {
                String v = l.getValue().getAsString();
                char c = l.getKey().charAt(0);
                if (!forma.stream().anyMatch(s -> s.indexOf(c) >= 0)) continue;
                if (v.startsWith("#")) sr.setIngredient(c, new RecipeChoice.MaterialChoice(grupo(v)));
                else if (v.equals(v.toLowerCase(Locale.ROOT))) sr.setIngredient(c, new RecipeChoice.ExactChoice(comoIngrediente(v)));
                else sr.setIngredient(c, new RecipeChoice.MaterialChoice(Objects.requireNonNull(Material.matchMaterial(v), v)));
            }
            if (r.has("grupo")) { sr.setGroup("reinos_mundo_" + Catalogo.txt(r, "grupo", "")); sr.setCategory(org.bukkit.inventory.recipe.CraftingBookCategory.BUILDING); }
            Bukkit.removeRecipe(k);
            if (!Bukkit.addRecipe(sr)) continue;
            String pista = Catalogo.txt(r, "descoberta", "");
            total++;
            if (pista.isEmpty()) receitas.add(k);
            else for (Material m : pista.startsWith("#") ? grupo(pista).getValues() : Set.of(Objects.requireNonNull(Material.matchMaterial(pista), pista))) pistas.computeIfAbsent(m, x -> new ArrayList<>()).add(k);
          } catch (RuntimeException ex) {
            p.getLogger().warning("Receita " + e.getKey() + " ignorada: " + ex.getMessage());
          }
        }
    }

    /** Móvel usado como ingrediente vale também no formato antigo, que pode estar guardado em algum baú. */
    private List<ItemStack> comoIngrediente(String id) {
        ItemStack atual = criar(id, 1);
        if (!atual.isDataOverridden(DataComponentTypes.CUSTOM_MODEL_DATA)) return List.of(atual);
        ItemStack antigo = atual.clone();
        aparencia(antigo, id, "");
        return List.of(atual, antigo);
    }

    /** "#PLANKS" aceita qualquer tábua: o jogador usa a madeira que tem. */
    private static Tag<Material> grupo(String nome) {
        return Objects.requireNonNull(Bukkit.getTag(Tag.REGISTRY_ITEMS, NamespacedKey.minecraft(nome.substring(1).toLowerCase(Locale.ROOT)), Material.class), nome);
    }

    public int totalReceitas() { return total; }

    /** Receitas que o livro mostra quando a pessoa consegue este item, como no jogo. */
    public List<NamespacedKey> reveladasPor(Material m) { return List.copyOf(pistas.getOrDefault(m, List.of())); }

    @EventHandler
    public void conseguiu(io.papermc.paper.event.player.PlayerInventorySlotChangeEvent e) {
        List<NamespacedKey> novas = pistas.get(e.getNewItemStack().getType());
        if (novas != null && id(e.getNewItemStack()) == null) e.getPlayer().discoverRecipes(novas);
    }

    @EventHandler
    public void entrou(PlayerJoinEvent e) {
        atualizar(e.getPlayer().getInventory());
        e.getPlayer().discoverRecipes(receitas);
        // quem já tinha o item antes da atualização
        for (ItemStack it : e.getPlayer().getInventory().getContents())
            if (it != null && pistas.containsKey(it.getType()) && id(it) == null) e.getPlayer().discoverRecipes(pistas.get(it.getType()));
    }

    /** Item do REINOS Mundo não serve de ingrediente em receita vanilla (ex.: papel virando livro). */
    @EventHandler
    public void craft(PrepareItemCraftEvent e) {
        Recipe r = e.getRecipe();
        if (r instanceof Keyed kd && kd.getKey().getNamespace().equals(new NamespacedKey(p, "x").getNamespace())) return;
        for (ItemStack it : e.getInventory().getMatrix()) {
            if (id(it) != null) { e.getInventory().setResult(null); return; }
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.LOW)
    public void colocar(BlockPlaceEvent e) {
        JsonObject d = dados(e.getItemInHand());
        if (d == null) return;
        // o bloco novo do REINOS Mundo é colocado pelo próprio plugin (Blocos), que chama este evento para respeitar proteções
        if ("bloco".equals(Catalogo.txt(d, "tipo", "")) && e.getBlockPlaced().getType() == Material.NOTE_BLOCK) return;
        e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void comer(PlayerItemConsumeEvent e) {
        JsonObject d = dados(e.getItem());
        if (d == null || !d.has("efeitos")) return;
        Player pl = e.getPlayer();
        for (var el : d.getAsJsonArray("efeitos")) {
            JsonArray ef = el.getAsJsonArray();
            PotionEffectType t = efeito(ef.get(0).getAsString());
            if (t != null) pl.addPotionEffect(new PotionEffect(t, ef.get(1).getAsInt() * 20, ef.get(2).getAsInt()));
        }
    }

    /** Sementes novas saem do mato. */
    @EventHandler(ignoreCancelled = true)
    public void mato(BlockBreakEvent e) {
        Material m = e.getBlock().getType();
        if (m != Material.SHORT_GRASS && m != Material.TALL_GRASS && m != Material.FERN) return;
        if (e.getPlayer().getGameMode() == GameMode.CREATIVE) return;
        if (Math.random() >= p.getConfig().getDouble("plantas.chance-semente-mato", 0.04)) return;
        List<String> sementes = p.catalogo.itens.entrySet().stream().filter(x -> Catalogo.txt(x.getValue(), "tipo", "").equals("semente")).map(Map.Entry::getKey).toList();
        if (sementes.isEmpty()) return;
        String s = sementes.get((int) (Math.random() * sementes.size()));
        e.getBlock().getWorld().dropItemNaturally(e.getBlock().getLocation().add(0.5, 0.2, 0.5), criar(s, 1));
    }
}
