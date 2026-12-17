package br.reinos.servico;

import br.reinos.ReinosPlugin;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.imageio.ImageIO;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.GlowItemFrame;
import org.bukkit.entity.ItemFrame;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.hanging.HangingBreakEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.MapMeta;
import org.bukkit.map.MapCanvas;
import org.bukkit.map.MapRenderer;
import org.bukkit.map.MapView;

/**
 * Exibe um QR Code Pix escaneável (128x128) em uma moldura protegida no Spawn
 * e oferece /pix com botão clicável de Pix Copia e Cola.
 */
public final class PixQr implements Listener {
    private static final String TAG_QUADRO = "reinos_pix_quadro";
    private final ReinosPlugin p;
    private final Map<UUID, Long> ultimoAviso = new HashMap<>();
    private BufferedImage imagem128;
    private Integer mapId;

    public PixQr(ReinosPlugin p) {
        this.p = p;
        recarregar();
    }

    public void recarregar() {
        this.imagem128 = carregarImagem();
        this.mapId = null;
        if (ativo()) {
            garantirMapa();
            Bukkit.getScheduler().runTaskLater(p, this::restaurarQuadroSalvo, 40L);
        }
    }

    public boolean ativo() {
        return p.getConfig().getBoolean("pix.ativo", true);
    }

    public File arquivoImagem() {
        String nome = p.getConfig().getString("pix.arquivo", "pix-qr.png");
        return new File(p.getDataFolder(), nome == null || nome.isBlank() ? "pix-qr.png" : nome);
    }

    private BufferedImage carregarImagem() {
        File f = arquivoImagem();
        if (!f.isFile() && p.getResource(f.getName()) != null) {
            p.saveResource(f.getName(), false);
        }
        if (!f.isFile()) return null;
        try {
            BufferedImage orig = ImageIO.read(f);
            if (orig == null) return null;
            BufferedImage img = new BufferedImage(128, 128, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, 128, 128);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            // Margem branca de 4px (quiet zone) ajuda muito a câmera do celular a ler o QR Code
            g.drawImage(orig, 4, 4, 120, 120, null);
            g.dispose();
            // Binariza para preto/branco puro para contraste máximo no mapa do Minecraft
            for (int x = 0; x < 128; x++) {
                for (int y = 0; y < 128; y++) {
                    int rgb = img.getRGB(x, y);
                    int r = (rgb >> 16) & 0xFF;
                    int gr = (rgb >> 8) & 0xFF;
                    int b = rgb & 0xFF;
                    int lum = (r * 299 + gr * 587 + b * 114) / 1000;
                    img.setRGB(x, y, lum < 128 ? 0x000000 : 0xFFFFFF);
                }
            }
            return img;
        } catch (Exception ex) {
            p.getLogger().warning("Falha ao ler QR Code Pix (" + f.getName() + "): " + ex.getMessage());
            return null;
        }
    }

    private MapView garantirMapa() {
        World w = Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().get(0);
        if (w == null) return null;
        int salvo = p.getConfig().getInt("pix.mapa-id", -1);
        MapView view = null;
        if (this.mapId != null) {
            view = Bukkit.getMap(this.mapId);
        } else if (salvo >= 0) {
            view = Bukkit.getMap(salvo);
        }
        if (view == null) {
            view = Bukkit.createMap(w);
            p.getConfig().set("pix.mapa-id", view.getId());
            p.saveConfig();
        }
        this.mapId = view.getId();
        view.setTrackingPosition(false);
        view.setUnlimitedTracking(false);
        view.setLocked(true);
        for (MapRenderer r : List.copyOf(view.getRenderers())) {
            view.removeRenderer(r);
        }
        final BufferedImage img = this.imagem128;
        view.addRenderer(new MapRenderer(false) {
            private boolean desenhado = false;
            @Override
            public void render(MapView map, MapCanvas canvas, Player player) {
                if (desenhado) return;
                desenhado = true;
                if (img == null) {
                    // Fundo branco com borda preta indicando que falta pix-qr.png
                    for (int x = 0; x < 128; x++) {
                        for (int y = 0; y < 128; y++) {
                            boolean borda = x < 4 || x >= 124 || y < 4 || y >= 124;
                            canvas.setPixelColor(x, y, borda ? Color.BLACK : Color.WHITE);
                        }
                    }
                    return;
                }
                for (int x = 0; x < 128; x++) {
                    for (int y = 0; y < 128; y++) {
                        canvas.setPixelColor(x, y, (img.getRGB(x, y) & 0xFFFFFF) == 0 ? Color.BLACK : Color.WHITE);
                    }
                }
            }
        });
        return view;
    }

    public ItemStack criarItemMapa() {
        MapView view = garantirMapa();
        ItemStack it = new ItemStack(Material.FILLED_MAP);
        MapMeta meta = (MapMeta) it.getItemMeta();
        if (meta != null && view != null) {
            meta.setMapView(view);
            String titulo = p.getConfig().getString("pix.titulo", "Apoie o REINOS (Pix)");
            meta.displayName(Component.text(titulo, NamedTextColor.GOLD).decoration(TextDecoration.ITALIC, false));
            it.setItemMeta(meta);
        }
        return it;
    }

    /** Coloca a moldura brilhante no bloco onde o admin está olhando. */
    public String colocarOndeOlha(Player pl) {
        Block alvo = pl.getTargetBlockExact(6);
        if (alvo == null || alvo.getType().isAir()) {
            return "Olhe para uma parede (até 6 blocos) e use /reinos pix colocar.";
        }
        BlockFace face = pl.getTargetBlockFace(6);
        if (face == null || face == BlockFace.UP || face == BlockFace.DOWN) {
            return "Olhe para a face lateral de um bloco/parede para pendurar o QR Code.";
        }
        Block frente = alvo.getRelative(face);
        if (!frente.getType().isAir()) {
            return "O espaço na frente da parede precisa estar livre.";
        }
        return posicionarQuadro(frente.getLocation(), face);
    }

    /** Cria um pequeno totem de 2 blocos de altura ao lado do Spawn do mundo atual e pendura o QR Code. */
    public String colocarNoSpawn(Player pl) {
        World w = pl.getWorld();
        Location sp = w.getSpawnLocation();
        int x = sp.getBlockX() + 3;
        int z = sp.getBlockZ();
        int y = w.getHighestBlockYAt(x, z) + 1;
        w.getBlockAt(x, y, z).setType(Material.POLISHED_ANDESITE);
        w.getBlockAt(x, y + 1, z).setType(Material.POLISHED_ANDESITE);
        w.getBlockAt(x - 1, y + 1, z).setType(Material.AIR);
        return posicionarQuadro(new Location(w, x - 1, y + 1, z), BlockFace.WEST);
    }

    private String posicionarQuadro(Location loc, BlockFace face) {
        removerQuadrosAntigos(loc.getWorld());
        GlowItemFrame frame = loc.getWorld().spawn(loc, GlowItemFrame.class, f -> {
            f.setFacingDirection(face, true);
            f.setFixed(true);
            f.setInvulnerable(true);
            f.addScoreboardTag(TAG_QUADRO);
            f.setItem(criarItemMapa(), false);
        });
        p.getConfig().set("pix.quadro.mundo", loc.getWorld().getName());
        p.getConfig().set("pix.quadro.x", loc.getBlockX());
        p.getConfig().set("pix.quadro.y", loc.getBlockY());
        p.getConfig().set("pix.quadro.z", loc.getBlockZ());
        p.getConfig().set("pix.quadro.face", face.name());
        p.saveConfig();
        String avisoImg = imagem128 == null
                ? " (coloque o PNG em plugins/Reinos/" + arquivoImagem().getName() + " e use /reinos pix recarregar)"
                : "";
        return "QR Code Pix posicionado em " + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ() + avisoImg + ".";
    }

    private void removerQuadrosAntigos(World w) {
        if (w == null) return;
        for (Entity e : w.getEntitiesByClass(ItemFrame.class)) {
            if (e.getScoreboardTags().contains(TAG_QUADRO)) {
                e.remove();
            }
        }
    }

    private void restaurarQuadroSalvo() {
        String mundo = p.getConfig().getString("pix.quadro.mundo", "");
        if (mundo == null || mundo.isBlank()) {
            World w0 = Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().get(0);
            if (w0 != null) {
                colocarNoSpawnMundo(w0);
            }
            return;
        }
        World w = Bukkit.getWorld(mundo);
        if (w == null) return;
        int x = p.getConfig().getInt("pix.quadro.x");
        int y = p.getConfig().getInt("pix.quadro.y");
        int z = p.getConfig().getInt("pix.quadro.z");
        Location loc = new Location(w, x + 0.5, y + 0.5, z + 0.5);
        for (Entity e : w.getNearbyEntities(loc, 1.5, 1.5, 1.5)) {
            if (e instanceof ItemFrame f && f.getScoreboardTags().contains(TAG_QUADRO)) {
                f.setItem(criarItemMapa(), false);
                return;
            }
        }
    }

    private String colocarNoSpawnMundo(World w) {
        Location sp = w.getSpawnLocation();
        int x = sp.getBlockX() + 3;
        int z = sp.getBlockZ();
        int y = w.getHighestBlockYAt(x, z) + 1;
        w.getBlockAt(x, y, z).setType(Material.POLISHED_ANDESITE);
        w.getBlockAt(x, y + 1, z).setType(Material.POLISHED_ANDESITE);
        w.getBlockAt(x - 1, y + 1, z).setType(Material.AIR);
        return posicionarQuadro(new Location(w, x - 1, y + 1, z), BlockFace.WEST);
    }

    public void mostrarNoChat(Player pl) {
        if (!ativo()) {
            pl.sendMessage(Component.text("Contribuições via Pix estão desativadas no momento.", NamedTextColor.GRAY));
            return;
        }
        String titulo = p.getConfig().getString("pix.titulo", "Apoie o REINOS (Pix)");
        String msg = p.getConfig().getString("pix.mensagem", "Gostou do servidor? Você pode contribuir voluntariamente via Pix!");
        String codigo = p.getConfig().getString("pix.codigo", "");
        pl.sendMessage(Component.text("✦ " + titulo + " ✦", NamedTextColor.GOLD, TextDecoration.BOLD));
        pl.sendMessage(Component.text(msg, NamedTextColor.YELLOW));
        if (codigo != null && !codigo.isBlank()) {
            Component botao = Component.text("[Clique aqui para copiar o código Pix]", NamedTextColor.GREEN, TextDecoration.BOLD)
                    .clickEvent(ClickEvent.copyToClipboard(codigo.trim()))
                    .hoverEvent(HoverEvent.showText(Component.text("Copia o código Pix Copia e Cola para sua área de transferência", NamedTextColor.GRAY)));
            pl.sendMessage(botao);
        } else {
            pl.sendMessage(Component.text("Escaneie o QR Code no quadro do Spawn com a câmera do celular!", NamedTextColor.GRAY));
        }
    }

    @EventHandler
    public void aoEntrar(PlayerJoinEvent ev) {
        if (!ativo() || !p.getConfig().getBoolean("pix.aviso-ao-entrar", true)) return;
        int horas = Math.max(1, p.getConfig().getInt("pix.intervalo-aviso-horas", 24));
        long agora = System.currentTimeMillis();
        long ult = ultimoAviso.getOrDefault(ev.getPlayer().getUniqueId(), 0L);
        if (agora - ult < horas * 3600_000L) return;
        ultimoAviso.put(ev.getPlayer().getUniqueId(), agora);
        Bukkit.getScheduler().runTaskLater(p, () -> {
            if (ev.getPlayer().isOnline()) mostrarNoChat(ev.getPlayer());
        }, 60L);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void protegerQuebra(HangingBreakEvent ev) {
        if (ev.getEntity().getScoreboardTags().contains(TAG_QUADRO)) {
            if (ev instanceof HangingBreakByEntityEvent by && by.getRemover() instanceof Player pl && pl.hasPermission("reinos.admin")) {
                return;
            }
            ev.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void protegerDano(EntityDamageByEntityEvent ev) {
        if (ev.getEntity().getScoreboardTags().contains(TAG_QUADRO)) {
            if (ev.getDamager() instanceof Player pl && pl.hasPermission("reinos.admin")) return;
            ev.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void protegerInteracao(PlayerInteractEntityEvent ev) {
        if (ev.getRightClicked().getScoreboardTags().contains(TAG_QUADRO)) {
            ev.setCancelled(true);
            mostrarNoChat(ev.getPlayer());
        }
    }
}
