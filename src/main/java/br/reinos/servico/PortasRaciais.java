package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import java.io.File;
import java.io.IOException;
import java.util.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Bisected;
import org.bukkit.block.data.type.Door;
import org.bukkit.block.data.type.Slab;
import org.bukkit.command.*;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

/**
 * Portas de Tamanhos Reais para as Raças (/portas):
 *  1) 🧚 Porta Feérica (1×1 bloco)   — perfeita para Fadas (0,4) e Goblins (0,55): raças maiores não cabem!
 *  2) ⛏ Porta Compacta (1×1,5 bloco) — perfeita para Anões (0,7) e Gnomos (0,75): com verga superior de 1,5 bloco!
 *  3) 🗿 Portão Gigante (2×3 blocos) — perfeito para Meio-Gigantes (1,5), Licantropos Fera (1,3), Arbóreos (1,25) e Orcs (1,2)!
 *
 * Usa modelos reais de portas Minecraft via BlockDisplay escalados + barreira física ao fechar e Interaction clicável para abrir/fechar/quebrar!
 */
public final class PortasRaciais implements Listener, CommandExecutor {

    public enum TipoPorta {
        FEERICA("feerica", "Porta Feérica (1 bloco)", "🧚", Material.CHERRY_DOOR, Material.CHERRY_SLAB,
                1, 1, 0.5f, "Ideal para Fadas e Goblins (1 bloco de altura — humanos não passam!).",
                "Receita: 1 Porta + 1 Pó de Pedra Luminosa (rende 2)"),
        COMPACTA("compacta", "Porta Compacta (1,5 bloco)", "⛏", Material.SPRUCE_DOOR, Material.SPRUCE_SLAB,
                1, 2, 0.75f, "Ideal para Anões e Gnomos (vão exato de 1,5 bloco — humanos não passam!).",
                "Receita: 1 Porta + 1 Laje de Pinheiro/Carvalho (rende 2)"),
        GIGANTE("gigante", "Portão Gigante (2×3 blocos)", "🗿", Material.DARK_OAK_DOOR, Material.DARK_OAK_SLAB,
                2, 3, 1.5f, "Portão duplo majestoso de 2×3 blocos para Meio-Gigantes, Orcs, Arbóreos e Licantropos!",
                "Receita: 2 Portas + 2 Lingotes de Ferro (rende 1)");

        public final String chave;
        public final String nome;
        public final String iconeTxt;
        public final Material portaMat;
        public final Material lajeMat;
        public final int largura;
        public final int alturaBlocos;
        public final float escalaY;
        public final String desc;
        public final String receitaTxt;

        TipoPorta(String chave, String nome, String iconeTxt, Material portaMat, Material lajeMat,
                  int largura, int alturaBlocos, float escalaY, String desc, String receitaTxt) {
            this.chave = chave;
            this.nome = nome;
            this.iconeTxt = iconeTxt;
            this.portaMat = portaMat;
            this.lajeMat = lajeMat;
            this.largura = largura;
            this.alturaBlocos = alturaBlocos;
            this.escalaY = escalaY;
            this.desc = desc;
            this.receitaTxt = receitaTxt;
        }

        public static TipoPorta porChave(String s) {
            if (s == null) return null;
            for (TipoPorta t : values()) if (t.chave.equalsIgnoreCase(s) || t.name().equalsIgnoreCase(s)) return t;
            return null;
        }
    }

    public static final class PortaInstancia {
        public final String id;
        public final TipoPorta tipo;
        public final String mundo;
        public final int x, y, z;
        public final BlockFace face; // NORTH, SOUTH, EAST, WEST
        public boolean aberta;
        public final List<UUID> entidades = new ArrayList<>();

        public PortaInstancia(String id, TipoPorta tipo, String mundo, int x, int y, int z, BlockFace face, boolean aberta) {
            this.id = id;
            this.tipo = tipo;
            this.mundo = mundo;
            this.x = x;
            this.y = y;
            this.z = z;
            this.face = face;
            this.aberta = aberta;
        }
    }

    private static final class HolderGuia implements InventoryHolder {
        Inventory inv;
        @Override public Inventory getInventory() { return inv; }
    }

    private final ReinosPlugin p;
    public final NamespacedKey kItemPorta;
    public final NamespacedKey kEntidadePorta;
    private final File arquivo;
    public final Map<String, PortaInstancia> portas = new LinkedHashMap<>();

    public PortasRaciais(ReinosPlugin p) {
        this.p = p;
        this.kItemPorta = new NamespacedKey(p, "porta_racial_item");
        this.kEntidadePorta = new NamespacedKey(p, "porta_racial_id");
        this.arquivo = new File(p.getDataFolder(), "portas.yml");
    }

    public void iniciar() {
        registrarReceitas();
        carregar();
        Bukkit.getPluginManager().registerEvents(this, p);
        Bukkit.getScheduler().runTaskTimer(p, this::garantirEntidades, 40L, 100L);
    }

    public ItemStack criarItem(TipoPorta tipo, int qtd) {
        ItemStack it = new ItemStack(tipo.portaMat, Math.max(1, qtd));
        it.setData(DataComponentTypes.ITEM_NAME, Component.text(tipo.iconeTxt + " " + tipo.nome, NamedTextColor.GOLD));
        it.setData(DataComponentTypes.LORE, ItemLore.lore(List.of(
                Component.text(tipo.desc, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                Component.text("• Clique direito no chão para colocar", NamedTextColor.GREEN).decoration(TextDecoration.ITALIC, false),
                Component.text("• Clique direito na porta para abrir/fechar", NamedTextColor.AQUA).decoration(TextDecoration.ITALIC, false),
                Component.text("• Agache + clique esquerdo para recolher!", NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false)
        )));
        it.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
        it.editMeta(m -> m.getPersistentDataContainer().set(kItemPorta, PersistentDataType.STRING, tipo.chave));
        return it;
    }

    public TipoPorta tipoDeItem(ItemStack it) {
        if (it == null || !it.hasItemMeta()) return null;
        return TipoPorta.porChave(it.getItemMeta().getPersistentDataContainer().get(kItemPorta, PersistentDataType.STRING));
    }

    private void registrarReceitas() {
        // 1. Porta Feérica (1 bloco)
        NamespacedKey r1 = new NamespacedKey(p, "porta_feerica");
        Bukkit.removeRecipe(r1);
        ShapelessRecipe rec1 = new ShapelessRecipe(r1, criarItem(TipoPorta.FEERICA, 2));
        rec1.addIngredient(new RecipeChoice.MaterialChoice(Tag.WOODEN_DOORS));
        rec1.addIngredient(Material.GLOWSTONE_DUST);
        Bukkit.addRecipe(rec1);

        // 2. Porta Compacta (1,5 bloco)
        NamespacedKey r2 = new NamespacedKey(p, "porta_compacta");
        Bukkit.removeRecipe(r2);
        ShapelessRecipe rec2 = new ShapelessRecipe(r2, criarItem(TipoPorta.COMPACTA, 2));
        rec2.addIngredient(new RecipeChoice.MaterialChoice(Tag.WOODEN_DOORS));
        rec2.addIngredient(new RecipeChoice.MaterialChoice(Tag.WOODEN_SLABS));
        Bukkit.addRecipe(rec2);

        // 3. Portão Gigante (2x3 blocos)
        NamespacedKey r3 = new NamespacedKey(p, "portao_gigante");
        Bukkit.removeRecipe(r3);
        ShapelessRecipe rec3 = new ShapelessRecipe(r3, criarItem(TipoPorta.GIGANTE, 1));
        rec3.addIngredient(new RecipeChoice.MaterialChoice(Tag.WOODEN_DOORS));
        rec3.addIngredient(new RecipeChoice.MaterialChoice(Tag.WOODEN_DOORS));
        rec3.addIngredient(Material.IRON_INGOT);
        rec3.addIngredient(Material.IRON_INGOT);
        Bukkit.addRecipe(rec3);
    }

    private static BlockFace direcaoLateral(BlockFace face) {
        return switch (face) {
            case NORTH -> BlockFace.EAST;
            case SOUTH -> BlockFace.WEST;
            case EAST -> BlockFace.SOUTH;
            default -> BlockFace.NORTH;
        };
    }

    private static BlockFace normalizarFace(BlockFace f) {
        return switch (f) {
            case NORTH, SOUTH, EAST, WEST -> f;
            default -> BlockFace.NORTH;
        };
    }

    private List<Block> blocosDoVao(PortaInstancia po) {
        World w = Bukkit.getWorld(po.mundo);
        if (w == null) return List.of();
        List<Block> lista = new ArrayList<>();
        BlockFace lat = direcaoLateral(po.face);
        int alturaVao = po.tipo == TipoPorta.COMPACTA ? 1 : po.tipo.alturaBlocos;
        for (int dx = 0; dx < po.tipo.largura; dx++) {
            for (int dy = 0; dy < alturaVao; dy++) {
                lista.add(w.getBlockAt(po.x + lat.getModX() * dx, po.y + dy, po.z + lat.getModZ() * dx));
            }
        }
        return lista;
    }

    private void aplicarBlocosFisicos(PortaInstancia po) {
        World w = Bukkit.getWorld(po.mundo);
        if (w == null || !w.isChunkLoaded(po.x >> 4, po.z >> 4)) return;
        for (Block b : blocosDoVao(po)) {
            b.setType(po.aberta ? Material.AIR : Material.BARRIER, false);
        }
        // Na Porta Compacta (1,5 bloco): coloca uma laje superior (TOP) no bloco y+1 para criar o vão físico exato de 1,5 bloco!
        if (po.tipo == TipoPorta.COMPACTA) {
            Block topo = w.getBlockAt(po.x, po.y + 1, po.z);
            if (topo.getType().isAir() || topo.getType() == Material.BARRIER || topo.getType() == po.tipo.lajeMat) {
                Slab slab = (Slab) Bukkit.createBlockData(po.tipo.lajeMat);
                slab.setType(Slab.Type.TOP);
                topo.setBlockData(slab, false);
            }
        }
    }

    private void limparEntidades(PortaInstancia po) {
        for (UUID u : po.entidades) {
            Entity en = Bukkit.getEntity(u);
            if (en != null) en.remove();
        }
        po.entidades.clear();
        World w = Bukkit.getWorld(po.mundo);
        if (w != null && w.isChunkLoaded(po.x >> 4, po.z >> 4)) {
            for (Entity en : w.getNearbyEntities(new Location(w, po.x + 0.5, po.y + 1.0, po.z + 0.5), 4, 4, 4)) {
                if (po.id.equals(en.getPersistentDataContainer().get(kEntidadePorta, PersistentDataType.STRING))) {
                    en.remove();
                }
            }
        }
    }

    private void spawnarVisual(PortaInstancia po) {
        World w = Bukkit.getWorld(po.mundo);
        if (w == null || !w.isChunkLoaded(po.x >> 4, po.z >> 4)) return;
        limparEntidades(po);

        BlockFace lat = direcaoLateral(po.face);
        float sy = po.tipo.escalaY;

        for (int folha = 0; folha < po.tipo.largura; folha++) {
            int bx = po.x + lat.getModX() * folha;
            int bz = po.z + lat.getModZ() * folha;
            Door.Hinge hinge = (folha == 1) ? Door.Hinge.RIGHT : Door.Hinge.LEFT;

            // Metade inferior + metade superior da porta real escalada em Y!
            for (int halfIdx = 0; halfIdx < 2; halfIdx++) {
                Door bd = (Door) Bukkit.createBlockData(po.tipo.portaMat);
                bd.setFacing(po.face);
                bd.setHinge(hinge);
                bd.setOpen(po.aberta);
                bd.setHalf(halfIdx == 0 ? Bisected.Half.BOTTOM : Bisected.Half.TOP);

                Location loc = new Location(w, bx, po.y + halfIdx * sy, bz);
                BlockDisplay disp = w.spawn(loc, BlockDisplay.class, d -> {
                    d.setBlock(bd);
                    d.setTransformation(new Transformation(
                            new Vector3f(0f, 0f, 0f),
                            new AxisAngle4f(),
                            new Vector3f(1f, sy, 1f),
                            new AxisAngle4f()));
                    d.getPersistentDataContainer().set(kEntidadePorta, PersistentDataType.STRING, po.id);
                    d.setPersistent(true);
                });
                po.entidades.add(disp.getUniqueId());
            }

            // Interaction invisível para permitir clicar facilmente (mesmo quando aberta!) para abrir/fechar ou Shift+Esq recolher!
            float altHitbox = sy * 2.0f;
            Location hitLoc = new Location(w, bx + 0.5, po.y, bz + 0.5);
            Interaction inter = w.spawn(hitLoc, Interaction.class, in -> {
                in.setInteractionWidth(0.95f);
                in.setInteractionHeight(altHitbox);
                in.setResponsive(true);
                in.getPersistentDataContainer().set(kEntidadePorta, PersistentDataType.STRING, po.id);
                in.setPersistent(true);
            });
            po.entidades.add(inter.getUniqueId());
        }
    }

    private void garantirEntidades() {
        for (PortaInstancia po : portas.values()) {
            World w = Bukkit.getWorld(po.mundo);
            if (w == null || !w.isChunkLoaded(po.x >> 4, po.z >> 4)) continue;
            boolean ok = !po.entidades.isEmpty() && po.entidades.stream().allMatch(u -> {
                Entity en = Bukkit.getEntity(u);
                return en != null && en.isValid();
            });
            if (!ok) {
                aplicarBlocosFisicos(po);
                spawnarVisual(po);
            }
        }
    }

    private boolean podeConstruir(Player pl, Location loc) {
        if (p.bloqueadoNoSpawn(pl, loc)) return false;
        Dados.Reino dono = p.reinos.reinoEm(loc.getWorld().getName(), loc.getBlockX(), loc.getBlockZ());
        return dono == null || p.reinos.temAcesso(pl.getUniqueId(), dono) || pl.hasPermission("reinos.admin.territorio");
    }

    // ------------------------------------------------------------------ Eventos: Colocar, Abrir/Fechar, Recolher

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void colocarOuUsar(PlayerInteractEvent e) {
        if (e.getHand() != EquipmentSlot.HAND || e.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Block b = e.getClickedBlock();
        if (b == null) return;
        Player pl = e.getPlayer();

        // 1. Clicou num bloco BARRIER de uma porta existente -> alterna abrir/fechar!
        PortaInstancia existente = acharPorBloco(b);
        if (existente != null) {
            e.setCancelled(true);
            alternar(pl, existente);
            return;
        }

        // 2. Segurando item de Porta Racial -> coloca no local!
        ItemStack mao = pl.getInventory().getItemInMainHand();
        TipoPorta tipo = tipoDeItem(mao);
        if (tipo == null) return;
        e.setCancelled(true);

        Block base = b.getRelative(e.getBlockFace());
        if (!podeConstruir(pl, base.getLocation())) {
            pl.sendActionBar(Component.text("Sem permissão para colocar portas aqui.", NamedTextColor.RED));
            return;
        }
        BlockFace face = normalizarFace(pl.getFacing());
        String id = base.getWorld().getName() + "_" + base.getX() + "_" + base.getY() + "_" + base.getZ();
        if (portas.containsKey(id)) return;

        PortaInstancia po = new PortaInstancia(id, tipo, base.getWorld().getName(), base.getX(), base.getY(), base.getZ(), face, false);
        for (Block vb : blocosDoVao(po)) {
            if (!vb.getType().isAir() && vb.getType() != Material.WATER) {
                pl.sendActionBar(Component.text("Espaço bloqueado! Precisa de vão livre de "
                        + tipo.largura + "×" + (tipo == TipoPorta.COMPACTA ? "1,5" : tipo.alturaBlocos) + " blocos.", NamedTextColor.RED));
                return;
            }
        }

        portas.put(id, po);
        aplicarBlocosFisicos(po);
        spawnarVisual(po);
        salvar();
        if (pl.getGameMode() != GameMode.CREATIVE) mao.setAmount(mao.getAmount() - 1);
        pl.playSound(base.getLocation(), Sound.BLOCK_WOOD_PLACE, 1f, tipo == TipoPorta.GIGANTE ? 0.7f : 1.25f);
        pl.sendActionBar(Component.text("✔ " + tipo.iconeTxt + " " + tipo.nome + " colocada! (Agache + Esq para recolher)", NamedTextColor.GREEN));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void clicarEntidadePorta(PlayerInteractEntityEvent e) {
        String id = e.getRightClicked().getPersistentDataContainer().get(kEntidadePorta, PersistentDataType.STRING);
        if (id == null) return;
        PortaInstancia po = portas.get(id);
        if (po == null) return;
        e.setCancelled(true);
        alternar(e.getPlayer(), po);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void recolherPorta(EntityDamageByEntityEvent e) {
        if (!(e.getDamager() instanceof Player pl)) return;
        String id = e.getEntity().getPersistentDataContainer().get(kEntidadePorta, PersistentDataType.STRING);
        if (id == null) return;
        e.setCancelled(true);
        PortaInstancia po = portas.get(id);
        if (po == null) return;
        if (!pl.isSneaking()) {
            pl.sendActionBar(Component.text("Dica: agache + clique esquerdo para recolher a porta (clique direito abre/fecha).", NamedTextColor.GRAY));
            return;
        }
        World w = Bukkit.getWorld(po.mundo);
        if (w == null || !podeConstruir(pl, new Location(w, po.x, po.y, po.z))) {
            pl.sendActionBar(Component.text("Sem permissão para remover esta porta.", NamedTextColor.RED));
            return;
        }
        removerPorta(po);
        pl.getInventory().addItem(criarItem(po.tipo, 1)).values().forEach(s -> pl.getWorld().dropItem(pl.getLocation(), s));
        pl.playSound(pl.getLocation(), Sound.BLOCK_WOOD_BREAK, 0.9f, 1.1f);
        pl.sendActionBar(Component.text("✔ " + po.tipo.nome + " recolhida!", NamedTextColor.YELLOW));
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void quebrarLajeCompacta(BlockBreakEvent e) {
        Block b = e.getBlock();
        for (PortaInstancia po : new ArrayList<>(portas.values())) {
            if (po.tipo == TipoPorta.COMPACTA && po.mundo.equals(b.getWorld().getName())
                    && b.getX() == po.x && b.getY() == po.y + 1 && b.getZ() == po.z) {
                e.setDropItems(false);
                removerPorta(po);
                b.getWorld().dropItemNaturally(b.getLocation(), criarItem(po.tipo, 1));
                return;
            }
        }
    }

    private void alternar(Player pl, PortaInstancia po) {
        po.aberta = !po.aberta;
        aplicarBlocosFisicos(po);
        spawnarVisual(po);
        salvar();
        World w = Bukkit.getWorld(po.mundo);
        if (w != null) {
            Sound som = po.aberta
                    ? (po.tipo == TipoPorta.GIGANTE ? Sound.BLOCK_IRON_DOOR_OPEN : Sound.BLOCK_WOODEN_DOOR_OPEN)
                    : (po.tipo == TipoPorta.GIGANTE ? Sound.BLOCK_IRON_DOOR_CLOSE : Sound.BLOCK_WOODEN_DOOR_CLOSE);
            float pitch = po.tipo == TipoPorta.GIGANTE ? 0.65f : (po.tipo == TipoPorta.FEERICA ? 1.45f : 1.1f);
            w.playSound(new Location(w, po.x + 0.5, po.y + 0.5, po.z + 0.5), som, 0.9f, pitch);
        }
    }

    private void removerPorta(PortaInstancia po) {
        portas.remove(po.id);
        limparEntidades(po);
        World w = Bukkit.getWorld(po.mundo);
        if (w != null) {
            for (Block vb : blocosDoVao(po)) {
                if (vb.getType() == Material.BARRIER) vb.setType(Material.AIR, false);
            }
            if (po.tipo == TipoPorta.COMPACTA) {
                Block topo = w.getBlockAt(po.x, po.y + 1, po.z);
                if (topo.getType() == po.tipo.lajeMat) topo.setType(Material.AIR, false);
            }
        }
        salvar();
    }

    private PortaInstancia acharPorBloco(Block b) {
        String mw = b.getWorld().getName();
        for (PortaInstancia po : portas.values()) {
            if (!po.mundo.equals(mw)) continue;
            for (Block vb : blocosDoVao(po)) {
                if (vb.getX() == b.getX() && vb.getY() == b.getY() && vb.getZ() == b.getZ()) return po;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ persistência portas.yml

    private void carregar() {
        portas.clear();
        if (!arquivo.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(arquivo);
        ConfigurationSection sec = y.getConfigurationSection("portas");
        if (sec == null) return;
        for (String id : sec.getKeys(false)) {
            ConfigurationSection s = sec.getConfigurationSection(id);
            if (s == null) continue;
            TipoPorta t = TipoPorta.porChave(s.getString("tipo"));
            if (t == null) continue;
            BlockFace f = BlockFace.NORTH;
            try { f = BlockFace.valueOf(s.getString("face", "NORTH")); } catch (Exception ignored) {}
            portas.put(id, new PortaInstancia(id, t, s.getString("mundo", "world"),
                    s.getInt("x"), s.getInt("y"), s.getInt("z"), f, s.getBoolean("aberta", false)));
        }
    }

    private void salvar() {
        YamlConfiguration y = new YamlConfiguration();
        for (PortaInstancia po : portas.values()) {
            String k = "portas." + po.id + ".";
            y.set(k + "tipo", po.tipo.chave);
            y.set(k + "mundo", po.mundo);
            y.set(k + "x", po.x);
            y.set(k + "y", po.y);
            y.set(k + "z", po.z);
            y.set(k + "face", po.face.name());
            y.set(k + "aberta", po.aberta);
        }
        try { y.save(arquivo); } catch (IOException ignored) {}
    }

    // ------------------------------------------------------------------ GUI /portas

    public void abrirGuia(Player pl) {
        HolderGuia h = new HolderGuia();
        Inventory inv = Bukkit.createInventory(h, 27, Component.text("Portas de Tamanhos Raciais"));
        h.inv = inv;
        int[] slots = {11, 13, 15};
        TipoPorta[] tipos = TipoPorta.values();
        for (int i = 0; i < tipos.length; i++) {
            TipoPorta t = tipos[i];
            ItemStack it = criarItem(t, 1);
            it.setData(DataComponentTypes.LORE, ItemLore.lore(List.of(
                    Component.text(t.desc, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                    Component.text(t.receitaTxt, NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false),
                    Component.text(pl.hasPermission("reinos.admin") ? "▶ Admin: clique para pegar 1 unidade!" : "Crafte na Bancada de Trabalho!", NamedTextColor.GREEN).decoration(TextDecoration.ITALIC, false)
            )));
            inv.setItem(slots[i], it);
        }
        pl.openInventory(inv);
    }

    @EventHandler
    public void clicarGuia(InventoryClickEvent e) {
        if (!(e.getView().getTopInventory().getHolder() instanceof HolderGuia)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player pl) || !pl.hasPermission("reinos.admin")) return;
        int idx = e.getRawSlot() == 11 ? 0 : (e.getRawSlot() == 13 ? 1 : (e.getRawSlot() == 15 ? 2 : -1));
        if (idx >= 0) {
            pl.getInventory().addItem(criarItem(TipoPorta.values()[idx], 1));
            pl.playSound(pl.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.8f, 1.2f);
        }
    }

    @EventHandler public void arrastarGuia(InventoryDragEvent e) { if (e.getView().getTopInventory().getHolder() instanceof HolderGuia) e.setCancelled(true); }

    @Override
    public boolean onCommand(CommandSender s, Command cmd, String label, String[] args) {
        if (s instanceof Player pl) abrirGuia(pl);
        return true;
    }
}
