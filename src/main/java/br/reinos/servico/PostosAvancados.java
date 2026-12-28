package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.World.Environment;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Display.Billboard;
import org.bukkit.inventory.ItemStack;

public final class PostosAvancados implements CommandExecutor, TabCompleter {
   public static final int RAIO_CAPTURA = 12;
   public static final int TEMPO_CAPTURA_SEG = 60;
   public static final long INTERVALO_PAGAMENTO_MS = 600000L;
   private final ReinosPlugin p;
   private final File arquivo;
   public final Map<String, PostosAvancados.Posto> postos = new LinkedHashMap<>();

   public PostosAvancados(ReinosPlugin p) {
      this.p = p;
      this.arquivo = new File(p.getDataFolder(), "postos.yml");
   }

   public void iniciar() {
      this.carregar();
      if (this.postos.isEmpty() && this.p.getConfig().getBoolean("postos.gerar-automatico", true)) {
         Bukkit.getScheduler().runTaskLater(this.p, this::gerarPadraoSeVazio, 120L);
      }

      Bukkit.getScheduler().runTaskTimer(this.p, this::tique, 40L, 20L);
   }

   private World mundoPrincipal() {
      for (World w : Bukkit.getWorlds()) {
         if (w.getEnvironment() == Environment.NORMAL) {
            return w;
         }
      }

      return Bukkit.getWorlds().isEmpty() ? null : Bukkit.getWorlds().get(0);
   }

   public void gerarPadraoSeVazio() {
      if (this.postos.isEmpty()) {
         World w = this.mundoPrincipal();
         if (w != null) {
            Location sp = w.getSpawnLocation();
            int dist = Math.max(420, this.p.getConfig().getInt("postos.distancia-spawn", 550));
            int[][] dirs = new int[][]{{1, 0}, {0, 1}, {-1, 0}, {0, -1}};
            PostosAvancados.TipoPosto[] tipos = PostosAvancados.TipoPosto.values();

            for (int i = 0; i < tipos.length; i++) {
               int px = sp.getBlockX() + dirs[i][0] * dist;
               int pz = sp.getBlockZ() + dirs[i][1] * dist;
               int py = w.getHighestBlockYAt(px, pz) + 1;
               if (py < 60) {
                  py = 64;
               }

               PostosAvancados.Posto po = this.criarPosto(tipos[i], tipos[i].nomePadrao, w, px, py, pz);
               if (po != null) {
                  this.p.getLogger().info("REINOS: Posto Avançado gerado — " + po.nome + " em " + px + ", " + py + ", " + pz);
               }
            }

            this.salvar();
         }
      }
   }

   public PostosAvancados.Posto criarPosto(PostosAvancados.TipoPosto tipo, String nome, World w, int x, int y, int z) {
      String id = tipo.name().toLowerCase(Locale.ROOT) + "_" + (this.postos.size() + 1);
      PostosAvancados.Posto po = new PostosAvancados.Posto(id, nome, tipo, w.getName(), x, y, z);
      this.postos.put(id, po);
      this.construirBandeira(po);
      this.atualizarHolograma(po);
      this.salvar();
      return po;
   }

   private void construirBandeira(PostosAvancados.Posto po) {
      World w = Bukkit.getWorld(po.mundo);
      if (w != null) {
         for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
               w.getBlockAt(po.x + dx, po.y - 1, po.z + dz).setType(dx == 0 && dz == 0 ? po.tipo.blocoBase : Material.POLISHED_DEEPSLATE, false);
               w.getBlockAt(po.x + dx, po.y, po.z + dz).setType(Material.AIR, false);
            }
         }

         w.getBlockAt(po.x, po.y, po.z).setType(po.tipo.blocoBase, false);
         w.getBlockAt(po.x, po.y + 1, po.z).setType(Material.DARK_OAK_FENCE, false);
         w.getBlockAt(po.x, po.y + 2, po.z).setType(Material.DARK_OAK_FENCE, false);
         w.getBlockAt(po.x, po.y + 3, po.z).setType(po.tipo.bandeira, false);
      }
   }

   private void atualizarHolograma(PostosAvancados.Posto po) {
      World w = Bukkit.getWorld(po.mundo);
      if (w != null && w.isChunkLoaded(po.x >> 4, po.z >> 4)) {
         Location loc = new Location(w, po.x + 0.5, po.y + 4.4, po.z + 0.5);
         TextDisplay td = null;
         if (po.hologramaId != null && Bukkit.getEntity(po.hologramaId) instanceof TextDisplay ex && ex.isValid()) {
            td = ex;
         } else {
            for (Entity e : w.getNearbyEntities(loc, 2.0, 3.0, 2.0)) {
               if (e instanceof TextDisplay && e.getScoreboardTags().contains("reinos_posto_" + po.id)) {
                  e.remove();
               }
            }

            td = w.spawn(loc, TextDisplay.class, d -> {
               d.setBillboard(Billboard.CENTER);
               d.setShadowed(true);
               d.addScoreboardTag("reinos_posto_" + po.id);
               d.setPersistent(true);
            });
            po.hologramaId = td.getUniqueId();
         }

         Dados.Reino dono = po.donoReinoId == null ? null : this.p.armazem.reinos.get(po.donoReinoId);
         String linhaDono = dono == null ? "§7Neutro (Livre para capturar!)" : "§6Domínio: §e" + dono.nome;
         String linhaProg = "";
         if (po.capturandoReinoId != null && po.progressoSeg > 0) {
            Dados.Reino cap = this.p.armazem.reinos.get(po.capturandoReinoId);
            int pct = Math.min(100, po.progressoSeg * 100 / 60);
            linhaProg = "\n§aCapturando (" + (cap == null ? "?" : cap.nome) + "): §f" + pct + "%";
         }

         td.text(
            Component.text(po.tipo.icone + " " + po.nome + "\n", NamedTextColor.GOLD)
               .append(
                  Component.text(linhaDono.replace("§7", "").replace("§6", "").replace("§e", ""), dono == null ? NamedTextColor.GRAY : NamedTextColor.YELLOW)
               )
               .append(Component.text(linhaProg.replace("§a", "").replace("§f", ""), NamedTextColor.GREEN))
         );
      }
   }

   private void tique() {
      long agora = System.currentTimeMillis();
      boolean mudou = false;

      for (PostosAvancados.Posto po : this.postos.values()) {
         World w = Bukkit.getWorld(po.mundo);
         if (w != null) {
            if (po.donoReinoId != null && agora - po.ultimoPagamento >= 600000L) {
               Dados.Reino dono = this.p.armazem.reinos.get(po.donoReinoId);
               if (dono == null) {
                  po.donoReinoId = null;
                  mudou = true;
               } else {
                  boolean temOnline = dono.membros.stream().anyMatch(u -> Bukkit.getPlayer(u) != null);
                  po.ultimoPagamento = agora;
                  if (temOnline) {
                     this.entregarProducao(po, dono);
                     mudou = true;
                  }
               }
            }

            if (w.isChunkLoaded(po.x >> 4, po.z >> 4)) {
               Set<String> reinosPresentes = new HashSet<>();
               List<Player> naArea = new ArrayList<>();

               for (Player pl : w.getPlayers()) {
                  if (pl.getGameMode() == GameMode.SURVIVAL && !pl.isDead()) {
                     double d = Math.hypot(pl.getLocation().getX() - (po.x + 0.5), pl.getLocation().getZ() - (po.z + 0.5));
                     if (d <= 12.0 && Math.abs(pl.getLocation().getY() - po.y) <= 10.0) {
                        Dados.Reino r = this.p.armazem.reinoDe(pl.getUniqueId());
                        if (r != null) {
                           reinosPresentes.add(r.id);
                           naArea.add(pl);
                        }
                     }
                  }
               }

               if (reinosPresentes.size() == 1) {
                  String candId = reinosPresentes.iterator().next();
                  if (!candId.equals(po.donoReinoId)) {
                     if (!candId.equals(po.capturandoReinoId)) {
                        po.capturandoReinoId = candId;
                        po.progressoSeg = 1;
                        Dados.Reino cand = this.p.armazem.reinos.get(candId);
                        Bukkit.broadcast(
                           Component.text(
                              "⚔ "
                                 + (cand == null ? "Um reino" : cand.nome)
                                 + " começou a capturar "
                                 + po.tipo.icone
                                 + " "
                                 + po.nome
                                 + " ("
                                 + po.x
                                 + ", "
                                 + po.z
                                 + ")!",
                              NamedTextColor.GOLD
                           )
                        );
                     } else {
                        po.progressoSeg++;
                     }

                     int pct = Math.min(100, po.progressoSeg * 100 / 60);

                     for (Player plx : naArea) {
                        BarraAcao.enviar(plx, Component.text("⚑ Capturando " + po.nome + ": " + pct + "%", NamedTextColor.GREEN));
                     }

                     if (po.progressoSeg >= 60) {
                        po.donoReinoId = candId;
                        po.capturandoReinoId = null;
                        po.progressoSeg = 0;
                        po.ultimoPagamento = agora;
                        Dados.Reino novo = this.p.armazem.reinos.get(candId);
                        Bukkit.broadcast(
                           Component.text(
                              "⚑ " + (novo == null ? "Um reino" : novo.nome) + " conquistou o Posto Avançado " + po.tipo.icone + " " + po.nome + "!",
                              NamedTextColor.GOLD
                           )
                        );

                        for (Player plx : naArea) {
                           plx.playSound(plx.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.9F, 1.1F);
                        }

                        mudou = true;
                     }

                     this.atualizarHolograma(po);
                  }
               } else if (reinosPresentes.size() > 1) {
                  for (Player plx : naArea) {
                     BarraAcao.enviar(plx, Component.text("⚔ Posto contestado! Expulse os rivais para capturar.", NamedTextColor.RED));
                  }
               } else if (po.progressoSeg > 0) {
                  po.progressoSeg = Math.max(0, po.progressoSeg - 2);
                  if (po.progressoSeg == 0) {
                     po.capturandoReinoId = null;
                  }

                  this.atualizarHolograma(po);
               }
            }
         }
      }

      if (mudou) {
         this.salvar();
      }
   }

   private void entregarProducao(PostosAvancados.Posto po, Dados.Reino r) {
      int coroasGanhas = (int)Math.round(po.tipo.coroasPorCiclo * (this.p.senado != null ? this.p.senado.multCoroasPostos() : 1.0));
      r.tesouro += coroasGanhas;
      if (this.p.estoqueBau != null && this.p.estoqueBau.temBau(r)) {
         this.p.estoqueBau.depositarItem(r, new ItemStack(po.tipo.itemComum, po.tipo.qtdComum));
         this.p.estoqueBau.depositarItem(r, new ItemStack(po.tipo.itemRaro, po.tipo.qtdRaro));
         if (this.p.runas != null && ThreadLocalRandom.current().nextDouble() < 0.12) {
            this.p.estoqueBau.depositarItem(r, this.p.runas.criarPedraAleatoria());
         }
      } else {
         r.estoque.merge(po.tipo.categoriaEstoque, po.tipo.qtdComum + po.tipo.qtdRaro, Integer::sum);
      }

      this.p.armazem.salvar();

      for (UUID u : r.membros) {
         Player pl = Bukkit.getPlayer(u);
         if (pl != null) {
            pl.sendMessage(
               Component.text(
                  po.tipo.icone + " " + po.nome + " gerou +" + po.tipo.coroasPorCiclo + " coroas no tesouro e recursos para " + r.nome + "!",
                  NamedTextColor.GOLD
               )
            );
         }
      }
   }

   public void carregar() {
      this.postos.clear();
      if (this.arquivo.exists()) {
         YamlConfiguration y = YamlConfiguration.loadConfiguration(this.arquivo);
         ConfigurationSection sec = y.getConfigurationSection("postos");
         if (sec != null) {
            for (String id : sec.getKeys(false)) {
               ConfigurationSection s = sec.getConfigurationSection(id);
               if (s != null) {
                  try {
                     PostosAvancados.TipoPosto tipo = PostosAvancados.TipoPosto.valueOf(s.getString("tipo", "MINA_ORICALCO"));
                     PostosAvancados.Posto po = new PostosAvancados.Posto(
                        id, s.getString("nome", tipo.nomePadrao), tipo, s.getString("mundo", "world"), s.getInt("x"), s.getInt("y"), s.getInt("z")
                     );
                     po.donoReinoId = s.getString("dono", null);
                     po.ultimoPagamento = s.getLong("ultimoPagamento", System.currentTimeMillis());
                     this.postos.put(id, po);
                  } catch (Exception var8) {
                  }
               }
            }
         }
      }
   }

   public void salvar() {
      YamlConfiguration y = new YamlConfiguration();

      for (PostosAvancados.Posto po : this.postos.values()) {
         String k = "postos." + po.id + ".";
         y.set(k + "nome", po.nome);
         y.set(k + "tipo", po.tipo.name());
         y.set(k + "mundo", po.mundo);
         y.set(k + "x", po.x);
         y.set(k + "y", po.y);
         y.set(k + "z", po.z);
         y.set(k + "dono", po.donoReinoId);
         y.set(k + "ultimoPagamento", po.ultimoPagamento);
      }

      try {
         y.save(this.arquivo);
      } catch (IOException var5) {
         this.p.getLogger().warning("Falha ao salvar postos.yml: " + var5.getMessage());
      }
   }

   @Override
   public boolean onCommand(CommandSender s, Command cmd, String label, String[] args) {
      if (args.length >= 1 && args[0].equalsIgnoreCase("criar")) {
         if (s instanceof Player pl && pl.hasPermission("reinos.admin")) {
            PostosAvancados.TipoPosto tipo = PostosAvancados.TipoPosto.MINA_ORICALCO;
            if (args.length >= 2) {
               try {
                  tipo = PostosAvancados.TipoPosto.valueOf(args[1].toUpperCase(Locale.ROOT));
               } catch (Exception var10) {
               }
            }

            String nome = args.length >= 3 ? String.join(" ", Arrays.copyOfRange(args, 2, args.length)) : tipo.nomePadrao;
            Location l = pl.getLocation();
            PostosAvancados.Posto po = this.criarPosto(tipo, nome, l.getWorld(), l.getBlockX(), l.getBlockY(), l.getBlockZ());
            pl.sendMessage(Component.text("⚑ Posto criado: " + po.tipo.icone + " " + po.nome + " em " + po.x + ", " + po.y + ", " + po.z, NamedTextColor.GREEN));
            return true;
         } else {
            s.sendMessage(Component.text("Apenas administradores dentro do jogo podem criar postos.", NamedTextColor.RED));
            return true;
         }
      } else if (args.length >= 1 && args[0].equalsIgnoreCase("gerar")) {
         if (!s.hasPermission("reinos.admin")) {
            s.sendMessage(Component.text("Apenas administradores.", NamedTextColor.RED));
            return true;
         } else {
            this.gerarPadraoSeVazio();
            s.sendMessage(Component.text("Postos verificados (" + this.postos.size() + " ativos).", NamedTextColor.GOLD));
            return true;
         }
      } else if (args.length < 2 || !args[0].equalsIgnoreCase("remover")) {
         s.sendMessage(Component.text("━━━━ ⚑ Postos Avançados & Minas Ricas ━━━━", NamedTextColor.GOLD));
         if (this.postos.isEmpty()) {
            s.sendMessage(Component.text("Nenhum posto ativo no momento.", NamedTextColor.GRAY));
            return true;
         } else {
            for (PostosAvancados.Posto po : this.postos.values()) {
               Dados.Reino dono = po.donoReinoId == null ? null : this.p.armazem.reinos.get(po.donoReinoId);
               String st = dono == null ? "Neutro" : "Domínio: " + dono.nome;
               s.sendMessage(
                  Component.text(" " + po.tipo.icone + " " + po.nome + " ", NamedTextColor.YELLOW)
                     .append(Component.text("[" + po.x + ", " + po.y + ", " + po.z + "] ", NamedTextColor.AQUA))
                     .append(Component.text("— " + st + " (+" + po.tipo.coroasPorCiclo + " coroas/10min)", NamedTextColor.GRAY))
               );
            }

            s.sendMessage(Component.text("Fique a até 12 blocos da bandeira por 60s para conquistar para o seu reino!", NamedTextColor.GREEN));
            return true;
         }
      } else if (!s.hasPermission("reinos.admin")) {
         s.sendMessage(Component.text("Apenas administradores.", NamedTextColor.RED));
         return true;
      } else {
         PostosAvancados.Posto rem = this.postos.remove(args[1]);
         if (rem == null) {
            s.sendMessage(Component.text("Posto não encontrado: " + args[1], NamedTextColor.RED));
         } else {
            if (rem.hologramaId != null && Bukkit.getEntity(rem.hologramaId) != null) {
               Bukkit.getEntity(rem.hologramaId).remove();
            }

            this.salvar();
            s.sendMessage(Component.text("Posto removido: " + rem.nome, NamedTextColor.YELLOW));
         }

         return true;
      }
   }

   @Override
   public List<String> onTabComplete(CommandSender s, Command cmd, String alias, String[] args) {
      if (!s.hasPermission("reinos.admin")) {
         return List.of();
      } else if (args.length == 1) {
         return List.of("criar", "gerar", "remover");
      } else if (args.length == 2 && args[0].equalsIgnoreCase("criar")) {
         return Arrays.stream(PostosAvancados.TipoPosto.values()).map(t -> t.name().toLowerCase(Locale.ROOT)).toList();
      } else {
         return (List<String>)(args.length == 2 && args[0].equalsIgnoreCase("remover") ? new ArrayList<>(this.postos.keySet()) : List.of());
      }
   }

   public static final class Posto {
      public final String id;
      public String nome;
      public PostosAvancados.TipoPosto tipo;
      public String mundo;
      public int x;
      public int y;
      public int z;
      public String donoReinoId;
      public String capturandoReinoId;
      public int progressoSeg;
      public long ultimoPagamento;
      public UUID hologramaId;

      public Posto(String id, String nome, PostosAvancados.TipoPosto tipo, String mundo, int x, int y, int z) {
         this.id = id;
         this.nome = nome;
         this.tipo = tipo;
         this.mundo = mundo;
         this.x = x;
         this.y = y;
         this.z = z;
         this.ultimoPagamento = System.currentTimeMillis();
      }
   }

   public static enum TipoPosto {
      MINA_ORICALCO("Mina de Oricalco", "⛏", Material.DEEPSLATE_DIAMOND_ORE, Material.BLUE_BANNER, 45, "ferro", Material.IRON_INGOT, 8, Material.DIAMOND, 1),
      RUINA_ESTELAR(
         "Ruína Estelar", "✦", Material.AMETHYST_BLOCK, Material.PURPLE_BANNER, 50, "ouro", Material.AMETHYST_SHARD, 12, Material.EXPERIENCE_BOTTLE, 4
      ),
      PORTO_ANTIGO("Porto Antigo", "⚓", Material.PRISMARINE_BRICKS, Material.CYAN_BANNER, 60, "comida", Material.EMERALD, 3, Material.GOLDEN_CARROT, 8),
      FORJA_ANCESTRAL(
         "Forja Ancestral", "\ud83d\udd25", Material.MAGMA_BLOCK, Material.RED_BANNER, 55, "ouro", Material.GOLD_INGOT, 6, Material.BLAZE_POWDER, 4
      );

      public final String nomePadrao;
      public final String icone;
      public final Material blocoBase;
      public final Material bandeira;
      public final int coroasPorCiclo;
      public final String categoriaEstoque;
      public final Material itemComum;
      public final int qtdComum;
      public final Material itemRaro;
      public final int qtdRaro;

      private TipoPosto(
         String nomePadrao,
         String icone,
         Material blocoBase,
         Material bandeira,
         int coroasPorCiclo,
         String categoriaEstoque,
         Material itemComum,
         int qtdComum,
         Material itemRaro,
         int qtdRaro
      ) {
         this.nomePadrao = nomePadrao;
         this.icone = icone;
         this.blocoBase = blocoBase;
         this.bandeira = bandeira;
         this.coroasPorCiclo = coroasPorCiclo;
         this.categoriaEstoque = categoriaEstoque;
         this.itemComum = itemComum;
         this.qtdComum = qtdComum;
         this.itemRaro = itemRaro;
         this.qtdRaro = qtdRaro;
      }
   }
}
