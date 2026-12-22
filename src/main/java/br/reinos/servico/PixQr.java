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

public final class PixQr implements Listener {
   private static final String TAG_QUADRO = "reinos_pix_quadro";
   private final ReinosPlugin p;
   private final Map<UUID, Long> ultimoAviso = new HashMap<>();
   private BufferedImage imagem128;
   private Integer mapId;

   public PixQr(ReinosPlugin p) {
      this.p = p;
      this.recarregar();
   }

   public void recarregar() {
      this.imagem128 = this.carregarImagem();
      this.mapId = null;
      if (this.ativo()) {
         this.garantirMapa();
         Bukkit.getScheduler().runTaskLater(this.p, this::restaurarQuadroSalvo, 40L);
      }
   }

   public boolean ativo() {
      return this.p.getConfig().getBoolean("pix.ativo", true);
   }

   public File arquivoImagem() {
      String nome = this.p.getConfig().getString("pix.arquivo", "pix-qr.png");
      return new File(this.p.getDataFolder(), nome != null && !nome.isBlank() ? nome : "pix-qr.png");
   }

   private BufferedImage carregarImagem() {
      File f = this.arquivoImagem();
      if (!f.isFile() && this.p.getResource(f.getName()) != null) {
         this.p.saveResource(f.getName(), false);
      }

      if (!f.isFile()) {
         return null;
      } else {
         try {
            BufferedImage orig = ImageIO.read(f);
            if (orig == null) {
               return null;
            } else {
               BufferedImage img = new BufferedImage(128, 128, 1);
               Graphics2D g = img.createGraphics();
               g.setColor(Color.WHITE);
               g.fillRect(0, 0, 128, 128);
               g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
               g.drawImage(orig, 4, 4, 120, 120, null);
               g.dispose();

               for (int x = 0; x < 128; x++) {
                  for (int y = 0; y < 128; y++) {
                     int rgb = img.getRGB(x, y);
                     int r = rgb >> 16 & 0xFF;
                     int gr = rgb >> 8 & 0xFF;
                     int b = rgb & 0xFF;
                     int lum = (r * 299 + gr * 587 + b * 114) / 1000;
                     img.setRGB(x, y, lum < 128 ? 0 : 16777215);
                  }
               }

               return img;
            }
         } catch (Exception var12) {
            this.p.getLogger().warning("Falha ao ler QR Code Pix (" + f.getName() + "): " + var12.getMessage());
            return null;
         }
      }
   }

   private MapView garantirMapa() {
      World w = Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().get(0);
      if (w == null) {
         return null;
      } else {
         int salvo = this.p.getConfig().getInt("pix.mapa-id", -1);
         MapView view = null;
         if (this.mapId != null) {
            view = Bukkit.getMap(this.mapId);
         } else if (salvo >= 0) {
            view = Bukkit.getMap(salvo);
         }

         if (view == null) {
            view = Bukkit.createMap(w);
            this.p.getConfig().set("pix.mapa-id", view.getId());
            this.p.saveConfig();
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
               if (!this.desenhado) {
                  this.desenhado = true;
                  if (img == null) {
                     for (int x = 0; x < 128; x++) {
                        for (int y = 0; y < 128; y++) {
                           boolean borda = x < 4 || x >= 124 || y < 4 || y >= 124;
                           canvas.setPixelColor(x, y, borda ? Color.BLACK : Color.WHITE);
                        }
                     }
                  } else {
                     for (int x = 0; x < 128; x++) {
                        for (int y = 0; y < 128; y++) {
                           canvas.setPixelColor(x, y, (img.getRGB(x, y) & 16777215) == 0 ? Color.BLACK : Color.WHITE);
                        }
                     }
                  }
               }
            }
         });
         return view;
      }
   }

   public ItemStack criarItemMapa() {
      MapView view = this.garantirMapa();
      ItemStack it = new ItemStack(Material.FILLED_MAP);
      MapMeta meta = (MapMeta)it.getItemMeta();
      if (meta != null && view != null) {
         meta.setMapView(view);
         String titulo = this.p.getConfig().getString("pix.titulo", "Apoie o REINOS (Pix)");
         meta.displayName(Component.text(titulo, NamedTextColor.GOLD).decoration(TextDecoration.ITALIC, false));
         it.setItemMeta(meta);
      }

      return it;
   }

   public String colocarOndeOlha(Player pl) {
      Block alvo = pl.getTargetBlockExact(6);
      if (alvo != null && !alvo.getType().isAir()) {
         BlockFace face = pl.getTargetBlockFace(6);
         if (face != null && face != BlockFace.UP && face != BlockFace.DOWN) {
            Block frente = alvo.getRelative(face);
            return !frente.getType().isAir() ? "O espaço na frente da parede precisa estar livre." : this.posicionarQuadro(frente.getLocation(), face);
         } else {
            return "Olhe para a face lateral de um bloco/parede para pendurar o QR Code.";
         }
      } else {
         return "Olhe para uma parede (até 6 blocos) e use /reinos pix colocar.";
      }
   }

   public String colocarNoSpawn(Player pl) {
      World w = pl.getWorld();
      Location sp = w.getSpawnLocation();
      int x = sp.getBlockX() + 3;
      int z = sp.getBlockZ();
      int y = w.getHighestBlockYAt(x, z) + 1;
      w.getBlockAt(x, y, z).setType(Material.POLISHED_ANDESITE);
      w.getBlockAt(x, y + 1, z).setType(Material.POLISHED_ANDESITE);
      w.getBlockAt(x - 1, y + 1, z).setType(Material.AIR);
      return this.posicionarQuadro(new Location(w, x - 1, y + 1, z), BlockFace.WEST);
   }

   private String posicionarQuadro(Location loc, BlockFace face) {
      this.removerQuadrosAntigos(loc.getWorld());
      GlowItemFrame frame = loc.getWorld().spawn(loc, GlowItemFrame.class, f -> {
         f.setFacingDirection(face, true);
         f.setFixed(true);
         f.setInvulnerable(true);
         f.addScoreboardTag("reinos_pix_quadro");
         f.setItem(this.criarItemMapa(), false);
      });
      this.p.getConfig().set("pix.quadro.mundo", loc.getWorld().getName());
      this.p.getConfig().set("pix.quadro.x", loc.getBlockX());
      this.p.getConfig().set("pix.quadro.y", loc.getBlockY());
      this.p.getConfig().set("pix.quadro.z", loc.getBlockZ());
      this.p.getConfig().set("pix.quadro.face", face.name());
      this.p.saveConfig();
      String avisoImg = this.imagem128 == null ? " (coloque o PNG em plugins/Reinos/" + this.arquivoImagem().getName() + " e use /reinos pix recarregar)" : "";
      return "QR Code Pix posicionado em " + loc.getBlockX() + ", " + loc.getBlockY() + ", " + loc.getBlockZ() + avisoImg + ".";
   }

   private void removerQuadrosAntigos(World w) {
      if (w != null) {
         for (Entity e : w.getEntitiesByClass(ItemFrame.class)) {
            if (e.getScoreboardTags().contains("reinos_pix_quadro")) {
               e.remove();
            }
         }
      }
   }

   private void restaurarQuadroSalvo() {
      String mundo = this.p.getConfig().getString("pix.quadro.mundo", "");
      if (mundo != null && !mundo.isBlank()) {
         World w = Bukkit.getWorld(mundo);
         if (w != null) {
            int x = this.p.getConfig().getInt("pix.quadro.x");
            int y = this.p.getConfig().getInt("pix.quadro.y");
            int z = this.p.getConfig().getInt("pix.quadro.z");
            Location loc = new Location(w, x + 0.5, y + 0.5, z + 0.5);

            for (Entity e : w.getNearbyEntities(loc, 1.5, 1.5, 1.5)) {
               if (e instanceof ItemFrame f && f.getScoreboardTags().contains("reinos_pix_quadro")) {
                  f.setItem(this.criarItemMapa(), false);
                  return;
               }
            }
         }
      } else {
         World w0 = Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().get(0);
         if (w0 != null) {
            this.colocarNoSpawnMundo(w0);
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
      return this.posicionarQuadro(new Location(w, x - 1, y + 1, z), BlockFace.WEST);
   }

   public void mostrarNoChat(Player pl) {
      if (!this.ativo()) {
         pl.sendMessage(Component.text("Contribuições via Pix estão desativadas no momento.", NamedTextColor.GRAY));
      } else {
         String titulo = this.p.getConfig().getString("pix.titulo", "Apoie o REINOS (Pix)");
         String msg = this.p.getConfig().getString("pix.mensagem", "Gostou do servidor? Você pode contribuir voluntariamente via Pix!");
         String codigo = this.p.getConfig().getString("pix.codigo", "");
         pl.sendMessage(Component.text("✦ " + titulo + " ✦", NamedTextColor.GOLD, TextDecoration.BOLD));
         pl.sendMessage(Component.text(msg, NamedTextColor.YELLOW));
         if (codigo != null && !codigo.isBlank()) {
            Component botao = Component.text("[Clique aqui para copiar o código Pix]", NamedTextColor.GREEN, TextDecoration.BOLD)
               .clickEvent(ClickEvent.copyToClipboard(codigo.trim()))
               .hoverEvent(
                  HoverEvent.showText((Component)Component.text("Copia o código Pix Copia e Cola para sua área de transferência", NamedTextColor.GRAY))
               );
            pl.sendMessage(botao);
         } else {
            pl.sendMessage(Component.text("Escaneie o QR Code no quadro do Spawn com a câmera do celular!", NamedTextColor.GRAY));
         }
      }
   }

   @EventHandler
   public void aoEntrar(PlayerJoinEvent ev) {
      if (this.ativo() && this.p.getConfig().getBoolean("pix.aviso-ao-entrar", true)) {
         int horas = Math.max(1, this.p.getConfig().getInt("pix.intervalo-aviso-horas", 24));
         long agora = System.currentTimeMillis();
         long ult = this.ultimoAviso.getOrDefault(ev.getPlayer().getUniqueId(), 0L);
         if (agora - ult >= horas * 3600000L) {
            this.ultimoAviso.put(ev.getPlayer().getUniqueId(), agora);
            Bukkit.getScheduler().runTaskLater(this.p, () -> {
               if (ev.getPlayer().isOnline()) {
                  this.mostrarNoChat(ev.getPlayer());
               }
            }, 60L);
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void protegerQuebra(HangingBreakEvent ev) {
      if (ev.getEntity().getScoreboardTags().contains("reinos_pix_quadro")) {
         if (ev instanceof HangingBreakByEntityEvent by && by.getRemover() instanceof Player pl && pl.hasPermission("reinos.admin")) {
            return;
         }

         ev.setCancelled(true);
      }
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void protegerDano(EntityDamageByEntityEvent ev) {
      if (ev.getEntity().getScoreboardTags().contains("reinos_pix_quadro")) {
         if (ev.getDamager() instanceof Player pl && pl.hasPermission("reinos.admin")) {
            return;
         }

         ev.setCancelled(true);
      }
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void protegerInteracao(PlayerInteractEntityEvent ev) {
      if (ev.getRightClicked().getScoreboardTags().contains("reinos_pix_quadro")) {
         ev.setCancelled(true);
         this.mostrarNoChat(ev.getPlayer());
      }
   }
}
