package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import br.reinos.regras.EconomiaVila;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Chunk;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Chicken;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.IronGolem;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Pig;
import org.bukkit.entity.Player;
import org.bukkit.entity.Rabbit;
import org.bukkit.entity.Sheep;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

public final class Trabalho implements Listener {
   public static final List<String> ATIVIDADES = List.of("lenhador", "colheita", "frutos", "minerador", "cacador", "forja");
   public static final int MARGEM_EXTERNA_PADRAO = 28;
   public static final long COOLDOWN_FORJA_VAZIA_MS = 45000L;
   public static final int COLUNAS_PLANTACOES_POR_TIQUE = 512;
   public static final int COLUNAS_FORJA_POR_TIQUE = 256;
   private final ReinosPlugin p;
   private final Random rnd = new Random();
   private final NamespacedKey kColocados;
   private final Map<UUID, Trabalho.Tarefa> tarefas = new HashMap<>();
   private final Map<Location, Long> inalcancaveis = new HashMap<>();
   public final Map<String, Map<String, Integer>> feito = new HashMap<>();
   private final Map<String, Map<String, Double>> restosCota = new HashMap<>();
   private final Map<String, Location> forjas = new HashMap<>();
   private final Map<String, Long> forjaBuscadaEm = new HashMap<>();
   private final Map<String, Trabalho.VarreduraForja> varredurasForja = new HashMap<>();
   private final Map<String, Long> forjaAvancadaEm = new HashMap<>();
   private final Map<String, List<Location>> plantacoes = new HashMap<>();
   private final Map<String, Long> varridoEm = new HashMap<>();
   private final Map<String, Trabalho.VarreduraPlantacoes> varredurasPlantacoes = new HashMap<>();
   private final Map<String, Long> plantacoesAvancadasEm = new HashMap<>();

   public String estado(UUID u) {
      Trabalho.Tarefa t = this.tarefas.get(u);
      return t == null
         ? "sem tarefa"
         : t.tipo
            + " em "
            + t.alvo.getBlockX()
            + ","
            + t.alvo.getBlockY()
            + ","
            + t.alvo.getBlockZ()
            + " há "
            + (System.currentTimeMillis() - t.criada) / 1000L
            + "s";
   }

   public Trabalho(ReinosPlugin p) {
      this.p = p;
      this.kColocados = new NamespacedKey(p, "troncos_colocados");
   }

   private static long pack(Block b) {
      return (long)(b.getX() & 15) << 40 | (long)(b.getZ() & 15) << 32 | b.getY() & 4294967295L;
   }

   private Set<Long> colocados(Chunk c) {
      long[] arr = c.getPersistentDataContainer().get(this.kColocados, PersistentDataType.LONG_ARRAY);
      HashSet<Long> s = new HashSet<>();
      if (arr != null) {
         for (long v : arr) {
            s.add(v);
         }
      }

      return s;
   }

   private void salvarColocados(Chunk c, Set<Long> s) {
      c.getPersistentDataContainer().set(this.kColocados, PersistentDataType.LONG_ARRAY, s.stream().mapToLong(Long::longValue).toArray());
   }

   public boolean colocadoPorJogador(Block b) {
      return this.colocados(b.getChunk()).contains(pack(b));
   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void colocou(BlockPlaceEvent e) {
      Material tipo = e.getBlock().getType();
      if (Tag.LOGS.isTagged(tipo)) {
         Chunk c = e.getBlock().getChunk();
         Set<Long> s = this.colocados(c);
         s.add(pack(e.getBlock()));
         this.salvarColocados(c, s);
      } else if (ehBlocoForja(tipo)) {
         Location loc = e.getBlock().getLocation();
         for (Dados.Reino r : this.p.armazem.reinos.values()) {
            Location c = this.centro(r);
            if (c != null && c.getWorld().equals(loc.getWorld()) && Math.hypot(loc.getX() - c.getX(), loc.getZ() - c.getZ()) <= this.raio(r) + this.margemExterna() + 2) {
               this.forjaBuscadaEm.remove(r.id);
               this.varredurasForja.remove(r.id);
            }
         }
      }
   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void quebrou(BlockBreakEvent e) {
      if (Tag.LOGS.isTagged(e.getBlock().getType())) {
         Chunk c = e.getBlock().getChunk();
         Set<Long> s = this.colocados(c);
         if (s.remove(pack(e.getBlock()))) {
            this.salvarColocados(c, s);
         }
      }
   }

   private boolean arvoreProtegida(Block b) {
      return this.colocadoPorJogador(b) || this.p.construtor.protegidoDaColeta(b);
   }

   public void marcarColocado(Block b) {
      Chunk c = b.getChunk();
      Set<Long> s = this.colocados(c);
      s.add(pack(b));
      this.salvarColocados(c, s);
   }

   private Location centro(Dados.Reino r) {
      return this.p.vida.centro(r);
   }

   private int raio(Dados.Reino r) {
      return r.raio();
   }

   public static String normalizarAtividade(String entrada) {
      if (entrada == null) {
         return null;
      }

      return switch (entrada.trim().toLowerCase(Locale.ROOT)) {
         case "lenhador", "arvore", "arvores", "árvore", "árvores", "madeira" -> "lenhador";
         case "colheita", "fazendeiro", "plantacao", "plantacoes", "plantação", "plantações", "alga", "algas" -> "colheita";
         case "frutos", "fruto", "coletor", "bagas" -> "frutos";
         case "minerador", "pedreira", "minerar" -> "minerador";
         case "cacador", "caçador", "caca", "caça" -> "cacador";
         case "forja", "ferreiro" -> "forja";
         default -> null;
      };
   }

   public static String rotuloAtividade(String atividade) {
      return switch (atividade) {
         case "lenhador" -> "Lenhador (árvores)";
         case "colheita" -> "Colheita (plantações/algas)";
         case "frutos" -> "Frutos (bagas/melancia/abóbora)";
         case "minerador" -> "Minerador (pedreira)";
         case "cacador" -> "Caçador (animais)";
         case "forja" -> "Forja (bigorna/fornalha)";
         default -> atividade;
      };
   }

   public static boolean apenasFora(Dados.Reino r, String atividade) {
      return r != null && atividade != null && r.trabalhoFora.contains(atividade);
   }

   public static boolean alvoPermitidoNaZona(double distCentro, int raioReino, boolean apenasFora, int margemExterna) {
      if (apenasFora) {
         return distCentro > raioReino + 1.0 && distCentro <= raioReino + Math.max(8, margemExterna);
      } else {
         return distCentro <= Math.max(1, raioReino - 2);
      }
   }

   public int margemExterna() {
      return Math.max(8, Math.min(64, this.p.getConfig().getInt("cidadaos.margem-trabalho-fora", MARGEM_EXTERNA_PADRAO)));
   }

   public boolean trabalhandoFora(UUID u) {
      Trabalho.Tarefa t = this.tarefas.get(u);
      return t != null && t.externa;
   }

   public void reconfigurar(Dados.Reino r) {
      if (r != null) {
         this.varridoEm.remove(r.id);
         this.plantacoes.remove(r.id);
         this.varredurasPlantacoes.remove(r.id);
         this.plantacoesAvancadasEm.remove(r.id);
         this.forjas.remove(r.id);
         this.forjaBuscadaEm.remove(r.id);
         this.varredurasForja.remove(r.id);
         this.forjaAvancadaEm.remove(r.id);
         for (Entity e : this.p.vida.entidades(r, "cidadao")) {
            Trabalho.Tarefa t = this.tarefas.get(e.getUniqueId());
            if (t != null && !this.alvoValidoParaAtividade(r, atividadeDe(t.tipo), t.alvo)) {
               this.tarefas.remove(e.getUniqueId());
               if (e instanceof Mob m) {
                  m.getPathfinder().stopPathfinding();
                  m.getEquipment().setItemInMainHand(null);
               }
            }
         }
      }
   }

   public static double raioBuscaEntidades(int raioReino, int margemTrabalhoFora) {
      return Math.max(0, raioReino) + Math.max(48, Math.max(0, margemTrabalhoFora) + 16);
   }

   public static boolean devePularBuscaForja(boolean temForjaEmCache, long ultimaBuscaVazia, long agora) {
      return !temForjaEmCache && ultimaBuscaVazia > 0L && agora - ultimaBuscaVazia < COOLDOWN_FORJA_VAZIA_MS;
   }

   public static int limparTarefasOrfas(Map<UUID, ?> tarefas, Set<UUID> cidadaosAtivos) {
      if (tarefas == null || tarefas.isEmpty()) {
         return 0;
      }
      int antes = tarefas.size();
      if (cidadaosAtivos == null || cidadaosAtivos.isEmpty()) {
         tarefas.clear();
      } else {
         tarefas.keySet().retainAll(cidadaosAtivos);
      }
      return antes - tarefas.size();
   }

   public static long timeoutTarefaMs(double distanciaInicial, boolean externa) {
      long base = externa ? 60000L : 45000L;
      long deslocamento = Math.round(Math.max(0.0, distanciaInicial) * 800.0);
      return Math.max(base, Math.min(180000L, 45000L + deslocamento));
   }

   public static boolean tarefaTravada(long agora, long ultimoAvanco, long ultimoMovimento, boolean externa) {
      if (agora - ultimoMovimento > 10000L) {
         return true;
      }
      long limiteDesvio = externa ? 20000L : 15000L;
      return agora - ultimoAvanco > limiteDesvio;
   }

   private static boolean ehBlocoForja(Material m) {
      return m == Material.ANVIL
         || m == Material.CHIPPED_ANVIL
         || m == Material.DAMAGED_ANVIL
         || m == Material.SMITHING_TABLE
         || m == Material.BLAST_FURNACE;
   }

   private static boolean ehRochaExterna(Material m) {
      return m == Material.STONE
         || m == Material.COBBLESTONE
         || m == Material.DEEPSLATE
         || m == Material.ANDESITE
         || m == Material.DIORITE
         || m == Material.GRANITE
         || m == Material.TUFF
         || m.name().endsWith("_ORE")
         || m == Material.GRAVEL;
   }

   private static String atividadeDe(Trabalho.Tipo tipo) {
      return switch (tipo) {
         case ARVORE -> "lenhador";
         case COLHEITA, ALGA -> "colheita";
         case FRUTO -> "frutos";
         case PEDREIRA -> "minerador";
         case CACA -> "cacador";
         case FORJA -> "forja";
         default -> null;
      };
   }

   private boolean dentroDoReino(Dados.Reino r, Location l) {
      Location c = this.centro(r);
      return c != null && l.getWorld() != null && l.getWorld().equals(c.getWorld()) && Math.hypot(l.getX() - c.getX(), l.getZ() - c.getZ()) <= this.raio(r);
   }

   private boolean emAreaBloqueadaExterna(Dados.Reino r, Location l) {
      if (l == null || l.getWorld() == null) {
         return true;
      }

      Dados.Reino dono = this.p.reinos.reinoEm(l.getWorld().getName(), l.getBlockX(), l.getBlockZ());
      if (dono != null && dono != r) {
         return true;
      }

      int raioSpawn = this.p.raioSpawnProtegido();
      if (raioSpawn > 0 && l.getWorld().getEnvironment() == World.Environment.NORMAL) {
         Location sp = l.getWorld().getSpawnLocation();
         if (Math.hypot(l.getX() - sp.getX(), l.getZ() - sp.getZ()) <= raioSpawn) {
            return true;
         }
      }

      return false;
   }

   private boolean alvoValidoParaAtividade(Dados.Reino r, String atividade, Location l) {
      Location c = this.centro(r);
      if (c == null || l == null || l.getWorld() == null || !l.getWorld().equals(c.getWorld())) {
         return false;
      }

      boolean fora = apenasFora(r, atividade);
      double dist = Math.hypot(l.getX() - c.getX(), l.getZ() - c.getZ());
      if (!alvoPermitidoNaZona(dist, this.raio(r), fora, this.margemExterna())) {
         return false;
      }

      return !fora || !this.emAreaBloqueadaExterna(r, l);
   }

   private boolean noTerritorio(Dados.Reino r, Location l) {
      Location c = this.centro(r);
      return Math.hypot(l.getX() - c.getX(), l.getZ() - c.getZ()) <= this.raio(r) - 2;
   }

   private Location ondeFicar(Block alvo) {
      for (int passe = 0; passe < 2; passe++) {
         for (int raio = 1; raio <= 2; raio++) {
            for (int dx = -raio; dx <= raio; dx++) {
               for (int dz = -raio; dz <= raio; dz++) {
                  if (Math.max(Math.abs(dx), Math.abs(dz)) == raio) {
                     for (int dy = 0; dy >= -1; dy--) {
                        Block pe = alvo.getRelative(dx, dy, dz);
                        boolean livre = passe == 0 ? pe.getType().isAir() : pe.isPassable();
                        if (livre
                           && pe.getRelative(BlockFace.UP).isPassable()
                           && pe.getRelative(BlockFace.DOWN).getType().isSolid()
                           && pe.getRelative(BlockFace.DOWN).getType() != Material.FARMLAND) {
                           return pe.getLocation().add(0.5, 0.0, 0.5);
                        }
                     }
                  }
               }
            }
         }
      }

      return alvo.getLocation().add(0.5, 0.0, 0.5);
   }

   public Block arvoreNatural(Dados.Reino r, Location perto) {
      World w = perto.getWorld();
      Location c = this.centro(r);
      int rr = Math.max(8, this.raio(r));
      boolean fora = apenasFora(r, "lenhador");
      int margem = this.margemExterna();
      int tentativas = fora ? 36 : 16;

      for (int tent = 0; tent < tentativas; tent++) {
         int x;
         int z;
         if (fora && c != null) {
            double ang = this.rnd.nextDouble() * Math.PI * 2.0;
            double dist = rr + 2.0 + this.rnd.nextDouble() * Math.max(4, margem - 2);
            x = c.getBlockX() + (int)Math.round(Math.cos(ang) * dist);
            z = c.getBlockZ() + (int)Math.round(Math.sin(ang) * dist);
         } else {
            boolean local = tent % 2 == 0 || c == null;
            x = local ? perto.getBlockX() + this.rnd.nextInt(33) - 16 : c.getBlockX() + this.rnd.nextInt(2 * rr + 1) - rr;
            z = local ? perto.getBlockZ() + this.rnd.nextInt(33) - 16 : c.getBlockZ() + this.rnd.nextInt(2 * rr + 1) - rr;
         }

         Leaves lv;
         Block topo;
         BlockData blockData;
         if (w.isChunkLoaded(x >> 4, z >> 4)
            && (blockData = (topo = w.getHighestBlockAt(x, z)).getBlockData()) instanceof Leaves
            && !(lv = (Leaves)blockData).isPersistent()
            && this.alvoValidoParaAtividade(r, "lenhador", topo.getLocation())) {
            Block b = topo;
            int lim = 0;

            while (
               lim++ < 12
                  && !Tag.LOGS.isTagged(b.getType())
                  && ((b = b.getRelative(BlockFace.DOWN)).getBlockData() instanceof Leaves || Tag.LOGS.isTagged(b.getType()))
            ) {
            }

            if (!Tag.LOGS.isTagged(b.getType())) {
               Block achou = null;

               for (int dx = -2; dx <= 2 && achou == null; dx++) {
                  for (int dz = -2; dz <= 2 && achou == null; dz++) {
                     for (int dy = -4; dy <= 0 && achou == null; dy++) {
                        Block q = topo.getRelative(dx, dy, dz);
                        if (Tag.LOGS.isTagged(q.getType())) {
                           achou = q;
                        }
                     }
                  }
               }

               if (achou == null) {
                  continue;
               }

               b = achou;
            }

            while (Tag.LOGS.isTagged(b.getRelative(BlockFace.DOWN).getType())) {
               b = b.getRelative(BlockFace.DOWN);
            }

            Material chao;
            if (this.alvoValidoParaAtividade(r, "lenhador", b.getLocation())
               && !this.arvoreProtegida(b)
               && (
                  (chao = b.getRelative(BlockFace.DOWN).getType()) == Material.DIRT
                     || chao == Material.GRASS_BLOCK
                     || chao == Material.PODZOL
                     || chao == Material.COARSE_DIRT
                     || chao == Material.MYCELIUM
                     || chao == Material.ROOTED_DIRT
               )) {
               return b;
            }
         }
      }

      return null;
   }

   private List<Location> plantacoes(Dados.Reino r) {
      long agora = System.currentTimeMillis();
      Trabalho.VarreduraPlantacoes scan = this.varredurasPlantacoes.get(r.id);
      if (scan == null && (!this.plantacoes.containsKey(r.id) || agora - this.varridoEm.getOrDefault(r.id, 0L) >= 20000L)) {
         Location c = this.centro(r);
         if (c != null) {
            boolean precisaFora = apenasFora(r, "colheita") || apenasFora(r, "frutos");
            int rr = this.raio(r) + (precisaFora ? this.margemExterna() : 0);
            scan = new Trabalho.VarreduraPlantacoes(c.clone(), rr);
            this.varredurasPlantacoes.put(r.id, scan);
         }
      }

      if (scan != null && agora - this.plantacoesAvancadasEm.getOrDefault(r.id, 0L) >= 900L) {
         this.plantacoesAvancadasEm.put(r.id, agora);
         this.avancarVarreduraPlantacoes(r, scan, agora);
      }

      List<Location> prontas = this.plantacoes.get(r.id);
      if (prontas != null && !prontas.isEmpty()) {
         return prontas;
      }
      Trabalho.VarreduraPlantacoes emCurso = this.varredurasPlantacoes.get(r.id);
      return emCurso != null ? emCurso.encontradas : (prontas != null ? prontas : List.of());
   }

   private void avancarVarreduraPlantacoes(Dados.Reino r, Trabalho.VarreduraPlantacoes scan, long agora) {
      World w = scan.centro.getWorld();
      if (w == null) {
         this.varredurasPlantacoes.remove(r.id);
         return;
      }

      int cx = scan.centro.getBlockX();
      int cz = scan.centro.getBlockZ();
      int processadas = 0;

      while (scan.dx <= scan.rr && processadas < COLUNAS_PLANTACOES_POR_TIQUE) {
         int x = cx + scan.dx;
         int z = cz + scan.dz;
         if (Math.hypot(scan.dx, scan.dz) <= scan.rr && w.isChunkLoaded(x >> 4, z >> 4)) {
            processadas++;
            int y0 = w.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES);

            for (int y = y0 + 1; y >= y0 - 2; y--) {
               if (y < w.getMinHeight() || y >= w.getMaxHeight()) {
                  continue;
               }
               Block b = w.getBlockAt(x, y, z);
               Material m = b.getType();
               if (m == Material.WHEAT
                  || m == Material.CARROTS
                  || m == Material.POTATOES
                  || m == Material.BEETROOTS
                  || m == Material.SWEET_BERRY_BUSH
                  || m == Material.MELON
                  || m == Material.PUMPKIN) {
                  boolean ehFruto = m == Material.SWEET_BERRY_BUSH || m == Material.MELON || m == Material.PUMPKIN;
                  if (this.alvoValidoParaAtividade(r, ehFruto ? "frutos" : "colheita", b.getLocation())) {
                     scan.encontradas.add(b.getLocation());
                  }
                  break;
               }
            }
         }

         scan.dz++;
         if (scan.dz > scan.rr) {
            scan.dz = -scan.rr;
            scan.dx++;
         }
      }

      if (scan.dx > scan.rr) {
         this.plantacoes.put(r.id, scan.encontradas);
         this.varridoEm.put(r.id, agora);
         this.varredurasPlantacoes.remove(r.id);
      }
   }

   private boolean madura(Block b, boolean fruto) {
      Material m = b.getType();
      if (!fruto) {
         Ageable ag;
         BlockData blockData;
         return (m == Material.WHEAT || m == Material.CARROTS || m == Material.POTATOES || m == Material.BEETROOTS)
            && (blockData = b.getBlockData()) instanceof Ageable
            && (ag = (Ageable)blockData).getAge() == ag.getMaximumAge()
            && b.getRelative(BlockFace.DOWN).getType() == Material.FARMLAND;
      } else if (m == Material.SWEET_BERRY_BUSH) {
         BlockData blockData = b.getBlockData();
         Ageable ag;
         return blockData instanceof Ageable && (ag = (Ageable)blockData).getAge() >= 2;
      } else {
         return (m == Material.MELON || m == Material.PUMPKIN) && this.temCaule(b);
      }
   }

   private Block colheitaMadura(Dados.Reino r, Location perto, boolean fruto) {
      HashSet<Location> jaTomadas = new HashSet<>();

      for (Trabalho.Tarefa t : this.tarefas.values()) {
         if (t.tipo == Trabalho.Tipo.COLHEITA || t.tipo == Trabalho.Tipo.FRUTO) {
            jaTomadas.add(t.alvo.getBlock().getLocation());
         }
      }

      Block melhor = null;
      double md = Double.MAX_VALUE;

      for (Location l : this.plantacoes(r)) {
         Block b = l.getBlock();
         double d;
         if (this.alvoValidoParaAtividade(r, fruto ? "frutos" : "colheita", l)
            && this.madura(b, fruto)
            && !jaTomadas.contains(l)
            && !this.inalcancavel(l)
            && (d = l.distanceSquared(perto)) < md) {
            md = d;
            melhor = b;
         }
      }

      return melhor;
   }

   private boolean temCaule(Block b) {
      for (BlockFace f : new BlockFace[]{BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST}) {
         Material m = b.getRelative(f).getType();
         if (m == Material.ATTACHED_MELON_STEM || m == Material.ATTACHED_PUMPKIN_STEM) {
            return true;
         }
      }

      return false;
   }

   private int[] pedreira(Dados.Reino r) {
      if (r.pedreira == null) {
         return null;
      } else {
         String[] v = r.pedreira.split(",");
         return new int[]{Integer.parseInt(v[0]), Integer.parseInt(v[1]), Integer.parseInt(v[2])};
      }
   }

   private static boolean cavavel(Material m) {
      return m == Material.STONE
         || m == Material.COBBLESTONE
         || m == Material.DEEPSLATE
         || m == Material.ANDESITE
         || m == Material.DIORITE
         || m == Material.GRANITE
         || m == Material.TUFF
         || m.name().endsWith("_ORE")
         || m == Material.GRAVEL
         || m == Material.DIRT;
   }

   private Block blocoPedreira(Dados.Reino r, Location perto) {
      int[] q = this.pedreira(r);
      if (q != null) {
         World w = this.centro(r).getWorld();

         for (int y = q[1]; y >= r.pedreiraFundo; y--) {
            Block melhor = null;
            double md = Double.MAX_VALUE;
            boolean camadaTem = false;

            for (int x = q[0]; x < q[0] + 7; x++) {
               for (int z = q[2]; z < q[2] + 7; z++) {
                  Block b = w.getBlockAt(x, y, z);
                  if (cavavel(b.getType()) && this.alvoValidoParaAtividade(r, "minerador", b.getLocation())) {
                     camadaTem = true;
                     if (!this.inalcancavel(b.getLocation())) {
                        double d = perto == null ? 0.0 : b.getLocation().distanceSquared(perto);
                        if (d < md) {
                           md = d;
                           melhor = b;
                        }
                     }
                  }
               }
            }

            if (melhor != null) {
               return melhor;
            }

            if (camadaTem) {
               return null;
            }
         }

         if (r.npc && !apenasFora(r, "minerador")) {
            for (int var17 = r.pedreiraFundo; var17 < q[1]; var17++) {
               for (int x = q[0]; x < q[0] + 7; x++) {
                  for (int zx = q[2]; zx < q[2] + 7; zx++) {
                     w.getBlockAt(x, var17, zx).setType((x + var17 + zx) % 11 == 0 ? Material.IRON_ORE : Material.STONE, false);
                  }
               }
            }
         }
      }

      return apenasFora(r, "minerador") ? this.blocoMineracaoExterna(r, perto) : null;
   }

   private Block blocoMineracaoExterna(Dados.Reino r, Location perto) {
      Location c = this.centro(r);
      if (c == null || c.getWorld() == null) {
         return null;
      }

      World w = c.getWorld();
      int raioReino = this.raio(r);
      int margem = this.margemExterna();
      Block melhor = null;
      double md = Double.MAX_VALUE;

      for (int tent = 0; tent < 36; tent++) {
         double ang = this.rnd.nextDouble() * Math.PI * 2.0;
         double dist = raioReino + 1.5 + this.rnd.nextDouble() * Math.max(4.0, margem - 2.0);
         int x = (int)Math.floor(c.getX() + Math.cos(ang) * dist);
         int z = (int)Math.floor(c.getZ() + Math.sin(ang) * dist);
         if (!w.isChunkLoaded(x >> 4, z >> 4)) {
            continue;
         }

         int y0 = w.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES);
         for (int y = y0; y >= Math.max(w.getMinHeight() + 1, y0 - 4); y--) {
            Block b = w.getBlockAt(x, y, z);
            if (ehRochaExterna(b.getType())
               && this.alvoValidoParaAtividade(r, "minerador", b.getLocation())
               && !this.arvoreProtegida(b)
               && !this.inalcancavel(b.getLocation())
               && this.tarefas.values().stream().noneMatch(t -> t.alvo.getBlock().equals(b))) {
               double d = perto == null ? 0.0 : b.getLocation().distanceSquared(perto);
               if (d < md) {
                  md = d;
                  melhor = b;
               }
               break;
            }
         }
      }

      return melhor;
   }

   private LivingEntity presa(Dados.Reino r, Location c) {
      HashMap<EntityType, List> por = new HashMap<>();
      boolean fora = apenasFora(r, "cacador");
      double raioBusca = this.raio(r) + (fora ? this.margemExterna() : 0);

      for (Entity e : c.getWorld().getNearbyEntities(c, raioBusca, 24.0, raioBusca)) {
         Tameable t;
         if (e instanceof Animals an
            && (e instanceof Cow || e instanceof Pig || e instanceof Sheep || e instanceof Chicken || e instanceof Rabbit)
            && this.alvoValidoParaAtividade(r, "cacador", e.getLocation())
            && an.isAdult()
            && an.customName() == null
            && !an.isLeashed()
            && (this.p.fazendas == null || !this.p.fazendas.ehAnimalDeCurral(e))
            && (!(an instanceof Tameable) || !(t = (Tameable)an).isTamed())) {
            ((List)por.computeIfAbsent(e.getType(), k -> new ArrayList())).add(an);
         }
      }

      for (List l : por.values()) {
         if (l.size() > 4) {
            return (LivingEntity)l.get(this.rnd.nextInt(l.size()));
         }
      }

      return null;
   }

   private Location forja(Dados.Reino r) {
      Location existente = this.forjas.get(r.id);
      if (existente != null
         && existente.getWorld().isChunkLoaded(existente.getBlockX() >> 4, existente.getBlockZ() >> 4)
         && this.alvoValidoParaAtividade(r, "forja", existente)
         && ehBlocoForja(existente.getBlock().getType())) {
         return existente;
      }

      this.forjas.remove(r.id);
      long agora = System.currentTimeMillis();
      if (devePularBuscaForja(false, this.forjaBuscadaEm.getOrDefault(r.id, 0L), agora)) {
         return null;
      }

      Trabalho.VarreduraForja scan = this.varredurasForja.get(r.id);
      if (scan == null) {
         Location c = this.centro(r);
         if (c == null || c.getWorld() == null) {
            return null;
         }
         boolean fora = apenasFora(r, "forja");
         int alcance = fora ? this.raio(r) + this.margemExterna() : this.raio(r);
         scan = new Trabalho.VarreduraForja(c.clone(), alcance, fora);
         this.varredurasForja.put(r.id, scan);
      }

      if (agora - this.forjaAvancadaEm.getOrDefault(r.id, 0L) < 900L) {
         return null;
      }

      this.forjaAvancadaEm.put(r.id, agora);
      World w = scan.centro.getWorld();
      int cx = scan.centro.getBlockX();
      int cy = scan.centro.getBlockY();
      int cz = scan.centro.getBlockZ();
      int yMin = Math.max(w.getMinHeight(), cy - 8);
      int yMax = Math.min(w.getMaxHeight() - 1, cy + 16);
      int raioReino = this.raio(r);
      int processadas = 0;

      while (scan.dx <= scan.alcance && processadas < COLUNAS_FORJA_POR_TIQUE) {
         double dist = Math.hypot(scan.dx, scan.dz);
         boolean naFaixa = scan.fora ? (dist > raioReino + 1.0 && dist <= scan.alcance) : (dist <= scan.alcance);
         int bx = cx + scan.dx;
         int bz = cz + scan.dz;
         if (naFaixa && w.isChunkLoaded(bx >> 4, bz >> 4)) {
            processadas++;
            for (int y = yMin; y <= yMax; y++) {
               Material m = w.getBlockAt(bx, y, bz).getType();
               if (ehBlocoForja(m)) {
                  Location cand = new Location(w, bx + 0.5, y, bz + 0.5);
                  if (this.alvoValidoParaAtividade(r, "forja", cand)) {
                     this.forjas.put(r.id, cand);
                     this.forjaBuscadaEm.remove(r.id);
                     this.varredurasForja.remove(r.id);
                     return cand;
                  }
               }
            }
         }

         scan.dz++;
         if (scan.dz > scan.alcance) {
            scan.dz = -scan.alcance;
            scan.dx++;
         }
      }

      if (scan.dx > scan.alcance) {
         this.varredurasForja.remove(r.id);
         this.forjaBuscadaEm.put(r.id, agora);
      }

      return null;
   }

   private Block algaCultivada(Dados.Reino r, Mob m) {
      if (r.cultivoMarinho != null) {
         String[] xyz = r.cultivoMarinho.split(",");

         try {
            int x = Integer.parseInt(xyz[0]);
            int y = Integer.parseInt(xyz[1]);
            int z = Integer.parseInt(xyz[2]);

            for (int dx = -4; dx <= 4; dx++) {
               for (int dz = -4; dz <= 4; dz++) {
                  if (m.getWorld().isChunkLoaded(x + dx >> 4, z + dz >> 4)) {
                     for (int dy = 6; dy >= -6; dy--) {
                        if (y + dy > m.getWorld().getMinHeight() && y + dy < m.getWorld().getMaxHeight() - 2) {
                           Block b = m.getWorld().getBlockAt(x + dx, y + dy, z + dz);
                           if (b.getType() == Material.KELP
                              && b.getRelative(BlockFace.DOWN).getType() == Material.KELP_PLANT
                              && this.alvoValidoParaAtividade(r, "colheita", b.getLocation())
                              && !this.inalcancavel(b.getLocation())
                              && this.tarefas.values().stream().noneMatch(t -> t.alvo.getBlock().equals(b))) {
                              return b;
                           }
                        }
                     }
                  }
               }
            }
         } catch (RuntimeException var11) {
         }
      }

      return apenasFora(r, "colheita") ? this.algaExterna(r, m) : null;
   }

   private Block algaExterna(Dados.Reino r, Mob m) {
      Location c = this.centro(r);
      if (c == null || c.getWorld() == null) {
         return null;
      }

      World w = c.getWorld();
      int raioReino = this.raio(r);
      int margem = this.margemExterna();

      for (int tent = 0; tent < 28; tent++) {
         double ang = this.rnd.nextDouble() * Math.PI * 2.0;
         double dist = raioReino + 1.5 + this.rnd.nextDouble() * Math.max(4.0, margem - 2.0);
         int x = (int)Math.floor(c.getX() + Math.cos(ang) * dist);
         int z = (int)Math.floor(c.getZ() + Math.sin(ang) * dist);
         if (!w.isChunkLoaded(x >> 4, z >> 4)) {
            continue;
         }

         int yTopo = Math.min(w.getMaxHeight() - 2, w.getSeaLevel() + 2);
         int yFundo = Math.max(w.getMinHeight() + 2, c.getBlockY() - 16);
         for (int y = yTopo; y >= yFundo; y--) {
            Block b = w.getBlockAt(x, y, z);
            if (b.getType() == Material.KELP
               && b.getRelative(BlockFace.DOWN).getType() == Material.KELP_PLANT
               && this.alvoValidoParaAtividade(r, "colheita", b.getLocation())
               && !this.inalcancavel(b.getLocation())
               && this.tarefas.values().stream().noneMatch(t -> t.alvo.getBlock().equals(b))) {
               return b;
            }
         }
      }

      return null;
   }

   private boolean tritao(Dados.Reino r) {
      return this.p.vida.racaDo(r) == Raca.TRITAO;
   }

   private Location postoSubmerso(Dados.Reino r, Location alvo) {
      Location c = this.centro(r);
      double maxDist = this.raio(r) + this.margemExterna() + 2.0;
      for (int dy = -1; dy <= 1; dy++) {
         for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
               Location l = alvo.clone().add(dx + 0.5, dy + 0.05, dz + 0.5);
               if (l.getWorld().isChunkLoaded(l.getBlockX() >> 4, l.getBlockZ() >> 4)
                  && HabitatCidadao.submerso(l)
                  && (this.noTerritorio(r, l) || c != null && Math.hypot(l.getX() - c.getX(), l.getZ() - c.getZ()) <= maxDist && !this.emAreaBloqueadaExterna(r, l))) {
                  return l;
               }
            }
         }
      }

      return null;
   }

   private Trabalho.Tarefa novaTarefa(Dados.Reino r, Mob m) {
      String nome = m.customName() == null ? "" : PlainTextComponentSerializer.plainText().serialize(m.customName());
      if (m instanceof IronGolem) {
         double ang = this.rnd.nextDouble() * Math.PI * 2.0;
         Location c = this.centro(r);
         Location l = c.clone().add(Math.cos(ang) * this.raio(r) * 0.8, 0.0, Math.sin(ang) * this.raio(r) * 0.8);
         l.setY(c.getWorld().getHighestBlockYAt(l) + 1);
         if (this.tritao(r)) {
            l = this.p.rotina.localSubmerso(r, l);
            if (l == null) {
               return null;
            }
         }

         return new Trabalho.Tarefa(Trabalho.Tipo.PATRULHA, l);
      } else if (this.p.vida.ehEspiao(m) && Racas.noite(m.getWorld())) {
         double ang = this.rnd.nextDouble() * Math.PI * 2.0;
         Location c = this.centro(r);
         Location l = c.clone().add(Math.cos(ang) * this.raio(r) * 0.95, 0.0, Math.sin(ang) * this.raio(r) * 0.95);
         l.setY(c.getWorld().getHighestBlockYAt(l) + 1);
         return new Trabalho.Tarefa(Trabalho.Tipo.ESPIAR, l);
      } else if (this.tritao(r)) {
         Block b;
         if ((nome.contains("Fazendeiro") || nome.contains("Coletor")) && (b = this.algaCultivada(r, m)) != null) {
            return new Trabalho.Tarefa(Trabalho.Tipo.ALGA, b.getLocation());
         } else if (nome.contains("Minerador") && (b = this.blocoPedreira(r, m.getLocation())) != null && this.postoSubmerso(r, b.getLocation()) != null) {
            return new Trabalho.Tarefa(Trabalho.Tipo.PEDREIRA, b.getLocation());
         } else {
            Location f;
            return nome.contains("Ferreiro") && (f = this.forja(r)) != null && this.postoSubmerso(r, f) != null
               ? new Trabalho.Tarefa(Trabalho.Tipo.FORJA, f)
               : null;
         }
      } else {
         Block b;
         if (nome.contains("Lenhador") && (b = this.arvoreNatural(r, m.getLocation())) != null && !this.inalcancavel(b.getLocation())) {
            return new Trabalho.Tarefa(Trabalho.Tipo.ARVORE, b.getLocation());
         } else if (nome.contains("Fazendeiro") && (b = this.colheitaMadura(r, m.getLocation(), false)) != null) {
            return new Trabalho.Tarefa(Trabalho.Tipo.COLHEITA, b.getLocation());
         } else if (nome.contains("Coletor")
            && ((b = this.colheitaMadura(r, m.getLocation(), true)) != null || (b = this.colheitaMadura(r, m.getLocation(), false)) != null)) {
            return new Trabalho.Tarefa(
               b.getType() != Material.SWEET_BERRY_BUSH && b.getType() != Material.MELON && b.getType() != Material.PUMPKIN
                  ? Trabalho.Tipo.COLHEITA
                  : Trabalho.Tipo.FRUTO,
               b.getLocation()
            );
         } else if (nome.contains("Minerador") && (b = this.blocoPedreira(r, m.getLocation())) != null) {
            return new Trabalho.Tarefa(Trabalho.Tipo.PEDREIRA, b.getLocation());
         } else {
            LivingEntity pr;
            if (nome.contains("Caçador") && (pr = this.presa(r, this.centro(r))) != null) {
               Trabalho.Tarefa t = new Trabalho.Tarefa(Trabalho.Tipo.CACA, pr.getLocation());
               t.presa = pr;
               return t;
            } else {
               Location f;
               return nome.contains("Ferreiro") && (f = this.forja(r)) != null ? new Trabalho.Tarefa(Trabalho.Tipo.FORJA, f) : null;
            }
         }
      }
   }

   public void tique() {
      long agora = System.currentTimeMillis();
      Set<UUID> ativos = new HashSet<>();

      for (Dados.Reino r : this.p.armazem.reinos.values()) {
         Location c = this.centro(r);
         if (c != null && c.getWorld().isChunkLoaded(c.getBlockX() >> 4, c.getBlockZ() >> 4)) {
            for (Entity e : this.p.vida.entidades(r, null)) {
               String papel = this.p.vida.papel(e);
               if (e instanceof Mob m && m.isValid() && !m.isDead() && !this.p.construtor.ocupadoEmObra(e.getUniqueId())) {
                  Villager v;
                  if ("cidadao".equals(papel) && (!(m instanceof Villager) || !(v = (Villager)m).isSleeping())) {
                     if (this.p.rotina != null && !this.p.rotina.podeTrabalhar(m)) {
                        if (this.tarefas.remove(e.getUniqueId()) != null) {
                           m.getEquipment().setItemInMainHand(null);
                        }
                     } else {
                        ativos.add(e.getUniqueId());
                        Trabalho.Tarefa t = this.tarefas.get(e.getUniqueId());
                        if (t == null || (t.inicio < 0L && agora - t.criada > t.timeoutMs)) {
                           t = this.novaTarefa(r, m);
                           if (t == null) {
                              this.tarefas.remove(e.getUniqueId());
                              continue;
                           }

                           t.externa = !this.dentroDoReino(r, t.alvo);
                           double distIni = t.alvo.getWorld() != null && t.alvo.getWorld().equals(m.getWorld())
                              ? m.getLocation().distance(t.alvo)
                              : 0.0;
                           t.timeoutMs = timeoutTarefaMs(distIni, t.externa);
                           t.ultimaPos = m.getLocation().clone();
                           t.ultimoMovimento = agora;
                           this.tarefas.put(e.getUniqueId(), t);
                           this.ferramenta(m, t.tipo);
                        }

                        this.executar(r, m, t);
                     }
                  }
               }
            }
         }
      }

      limparTarefasOrfas(this.tarefas, ativos);
      this.inalcancaveis.entrySet().removeIf(en -> en.getValue() < agora);
   }

   private void ferramenta(Mob m, Trabalho.Tipo t) {
      Material it = switch (t) {
         case ARVORE -> Material.IRON_AXE;
         case COLHEITA, ALGA -> Material.IRON_HOE;
         case FRUTO -> Material.SWEET_BERRIES;
         case PEDREIRA -> Material.IRON_PICKAXE;
         case CACA -> Material.BOW;
         case FORJA -> Material.IRON_INGOT;
         default -> Material.IRON_SWORD;
      };
      m.getEquipment().setItemInMainHand(new ItemStack(it));
   }

   private double distancia(Mob m, Trabalho.Tarefa t, Location alvo) {
      Location olho = m.getEyeLocation();
      if (t.tipo == Trabalho.Tipo.COLHEITA || t.tipo == Trabalho.Tipo.FRUTO) {
         return olho.distance(alvo.clone().add(0.5, 0.5, 0.5));
      } else if (t.tipo != Trabalho.Tipo.ARVORE) {
         return m.getLocation().distance(alvo.clone().add(0.5, 0.0, 0.5));
      } else {
         double min = Double.MAX_VALUE;

         Block b;
         for (int y = 0; y < 10 && Tag.LOGS.isTagged((b = t.alvo.getBlock().getRelative(0, y, 0)).getType()); y++) {
            min = Math.min(min, olho.distance(b.getLocation().add(0.5, 0.5, 0.5)));
         }

         return min == Double.MAX_VALUE ? olho.distance(alvo.clone().add(0.5, 0.5, 0.5)) : min;
      }
   }

   private boolean inalcancavel(Location l) {
      Long ate = this.inalcancaveis.get(l);
      if (ate == null) {
         return false;
      } else if (ate < System.currentTimeMillis()) {
         this.inalcancaveis.remove(l);
         return false;
      } else {
         return true;
      }
   }

   private void executar(Dados.Reino r, Mob m, Trabalho.Tarefa t) {
      Location alvo = t.presa != null ? t.presa.getLocation() : t.alvo;
      double d = this.distancia(m, t, alvo);
      double alcance = t.tipo == Trabalho.Tipo.PEDREIRA
         ? (this.tritao(r) ? 3.0 : 9.0)
         : (
            t.tipo == Trabalho.Tipo.PATRULHA || t.tipo == Trabalho.Tipo.ESPIAR
               ? 2.5
               : (t.tipo == Trabalho.Tipo.ARVORE ? 4.5 : (t.tipo != Trabalho.Tipo.COLHEITA && t.tipo != Trabalho.Tipo.FRUTO ? 2.8 : 4.0))
         );
      if (t.tipo != Trabalho.Tipo.CACA || t.presa != null && t.presa.isValid()) {
         if (d > alcance) {
            t.inicio = -1L;
            Location destino = t.tipo == Trabalho.Tipo.ARVORE || t.tipo == Trabalho.Tipo.COLHEITA || t.tipo == Trabalho.Tipo.FRUTO
               ? this.ondeFicar(t.alvo.getBlock())
               : (t.presa != null ? this.ondeFicar(t.presa.getLocation().getBlock()) : alvo.clone().add(0.5, t.tipo == Trabalho.Tipo.PEDREIRA ? 1.0 : 0.0, 0.5));
            if (this.tritao(r)) {
               destino = this.postoSubmerso(r, alvo);
               if (destino == null || !this.p.rotina.moverNaAgua(m, destino)) {
                  this.inalcancaveis.put(t.alvo.getBlock().getLocation(), System.currentTimeMillis() + 30000L);
                  this.tarefas.remove(m.getUniqueId());
                  return;
               }
            } else {
               m.getPathfinder().moveTo(destino, t.tipo == Trabalho.Tipo.CACA ? 0.8 : 0.6);
            }

            long agoraExec = System.currentTimeMillis();
            if (t.ultimaPos == null || !t.ultimaPos.getWorld().equals(m.getWorld()) || m.getLocation().distanceSquared(t.ultimaPos) >= 0.36) {
               t.ultimaPos = m.getLocation().clone();
               t.ultimoMovimento = agoraExec;
            }

            if (d < t.melhorDist - 0.5) {
               t.melhorDist = d;
               t.ultimoAvanco = agoraExec;
            } else if (tarefaTravada(agoraExec, t.ultimoAvanco, t.ultimoMovimento, t.externa)) {
               if (t.presa == null) {
                  this.inalcancaveis.put(t.alvo.getBlock().getLocation(), agoraExec + 60000L);
               }

               m.getPathfinder().stopPathfinding();
               this.tarefas.remove(m.getUniqueId());
               m.getEquipment().setItemInMainHand(null);
            }
         } else if (t.tipo != Trabalho.Tipo.PATRULHA && t.tipo != Trabalho.Tipo.ESPIAR) {
            m.getPathfinder().stopPathfinding();
            if (this.tritao(r)) {
               this.p.rotina.pararNaAgua(m);
            }

            m.lookAt(alvo.clone().add(0.5, 0.5, 0.5));
            if (t.inicio < 0L) {
               t.inicio = System.currentTimeMillis();
            }
            long dur = switch (t.tipo) {
               case ARVORE -> 5000L;
               default -> 2000L;
               case PEDREIRA -> 3000L;
               case CACA -> 0L;
               case FORJA -> 8000L;
            };
            m.swingMainHand();
            this.p.corpos.balancar(m);
            Block b = t.alvo.getBlock();
            if (t.tipo != Trabalho.Tipo.CACA && t.tipo != Trabalho.Tipo.FORJA) {
               float prog = Math.min(0.99F, (float)(System.currentTimeMillis() - t.inicio) / (float)dur);

               for (Player pl : m.getWorld().getPlayers()) {
                  if (pl.getLocation().distanceSquared(b.getLocation()) < 2304.0) {
                     pl.sendBlockDamage(b.getLocation(), prog, m);
                  }
               }

               b.getWorld().playSound(b.getLocation(), b.getBlockSoundGroup().getHitSound(), 0.6F, 1.0F);
            }

            if (t.tipo == Trabalho.Tipo.FORJA) {
               b.getWorld().playSound(alvo, Sound.BLOCK_ANVIL_USE, 0.4F, 1.2F);
            }

            if (System.currentTimeMillis() - t.inicio >= dur) {
               this.concluir(r, m, t);
               this.tarefas.remove(m.getUniqueId());
            }
         } else {
            if (t.tipo == Trabalho.Tipo.PATRULHA && r.nivel == 3) {
               r.patrulhasEtapa = Math.min(5, r.patrulhasEtapa + 1);
               this.p.armazem.salvar();
            }

            this.tarefas.remove(m.getUniqueId());
         }
      } else {
         this.tarefas.remove(m.getUniqueId());
      }
   }

   private void ganhar(Dados.Reino r, String cat, int q) {
      this.entregarComCota(r, cat, q);
   }

   public void entregarComCota(Dados.Reino r, String cat, int q) {
      if (q > 0) {
         if (r.npc) {
            r.estoque.merge(cat, q, Integer::sum);
            this.feito.computeIfAbsent(r.id, k -> new LinkedHashMap<>()).merge(cat, q, Integer::sum);
         } else {
            EconomiaVila.Divisao div = EconomiaVila.dividir(q, r.cotaVila);
            Map<String, Double> restos = this.restosCota.computeIfAbsent(r.id, k -> new HashMap<>());
            double acum = restos.getOrDefault(cat, 0.0) + div.paraVila();
            int paraVila = Math.min(q, (int)Math.floor(acum + 1.0E-9));
            restos.put(cat, Math.max(0.0, acum - paraVila));
            int paraCid = q - paraVila;
            if (paraVila > 0) {
               if (this.p.estoqueBau != null) {
                  this.p.estoqueBau.depositar(r, cat, paraVila);
               } else {
                  r.estoque.merge(cat, paraVila, Integer::sum);
               }

               this.feito.computeIfAbsent(r.id, k -> new LinkedHashMap<>()).merge(cat, paraVila, Integer::sum);
            }

            if (paraCid > 0) {
               r.reservaCidadaos.merge(cat, paraCid, Integer::sum);
            }
         }
      }
   }

   private void quebrar(Block b) {
      b.getWorld().spawnParticle(Particle.BLOCK, b.getLocation().add(0.5, 0.5, 0.5), 25, 0.3, 0.3, 0.3, b.getBlockData());
      b.getWorld().playSound(b.getLocation(), b.getBlockSoundGroup().getBreakSound(), 1.0F, 1.0F);

      for (Player pl : b.getWorld().getPlayers()) {
         if (pl.getLocation().distanceSquared(b.getLocation()) < 2304.0) {
            pl.sendBlockDamage(b.getLocation(), 0.0F);
         }
      }
   }

   private void concluir(Dados.Reino r, Mob m, Trabalho.Tarefa t) {
      Block b = t.alvo.getBlock();
      if (t.tipo == Trabalho.Tipo.ALGA) {
         if (b.getType() == Material.KELP && b.getRelative(BlockFace.DOWN).getType() == Material.KELP_PLANT) {
            this.quebrar(b);
            b.setType(Material.WATER, false);
            b.getRelative(BlockFace.DOWN).setType(Material.KELP, false);
            this.ganhar(r, "comida", 1);
         }
      } else {
         switch (t.tipo) {
            case ARVORE:
               if (!Tag.LOGS.isTagged(b.getType()) || this.arvoreProtegida(b) || !this.alvoValidoParaAtividade(r, "lenhador", b.getLocation())) {
                  return;
               }

               boolean lenhadorFora = apenasFora(r, "lenhador");
               Material tronco = b.getType();
               ArrayDeque<Block> filax = new ArrayDeque<>(List.of(b));
               HashSet<Block> vistos = new HashSet<>();
               int cortados = 0;

               while (!filax.isEmpty() && cortados < 48) {
                  Block x = filax.poll();
                  if (vistos.add(x)
                     && Tag.LOGS.isTagged(x.getType())
                     && !this.arvoreProtegida(x)
                     && (!lenhadorFora || !this.dentroDoReino(r, x.getLocation()) && !this.emAreaBloqueadaExterna(r, x.getLocation()))
                     && Math.abs(x.getX() - b.getX()) <= 2
                     && Math.abs(x.getZ() - b.getZ()) <= 2
                     && x.getY() >= b.getY()) {
                     this.quebrar(x);
                     x.setType(Material.AIR);
                     cortados++;

                     for (int dx = -1; dx <= 1; dx++) {
                        for (int dy = 0; dy <= 1; dy++) {
                           for (int dz = -1; dz <= 1; dz++) {
                              filax.add(x.getRelative(dx, dy, dz));
                           }
                        }
                     }
                  }
               }

               this.ganhar(r, "madeira", cortados);
               Material muda = Material.matchMaterial(tronco.name().replace("STRIPPED_", "").replace("_LOG", "_SAPLING").replace("_WOOD", "_SAPLING"));
               if (tronco == Material.MANGROVE_LOG) {
                  muda = Material.MANGROVE_PROPAGULE;
               }

               if (tronco == Material.CRIMSON_STEM || tronco == Material.WARPED_STEM) {
                  muda = null;
               }

               if (muda != null && muda.isBlock()) {
                  b.setType(muda);
               }
               break;
            case COLHEITA:
               BlockData bdColheita = b.getBlockData();
               Ageable ag;
               if (!(bdColheita instanceof Ageable) || (ag = (Ageable)bdColheita).getAge() < ag.getMaximumAge()) {
                  return;
               }

               this.quebrar(b);
               ag.setAge(0);
               b.setBlockData(ag);
               this.ganhar(r, "comida", b.getType() == Material.WHEAT ? 1 : 2);
               break;
            case FRUTO:
               BlockData fila;
               if (b.getType() == Material.SWEET_BERRY_BUSH && (fila = b.getBlockData()) instanceof Ageable) {
                  Ageable agFruto = (Ageable)fila;
                  agFruto.setAge(1);
                  b.setBlockData(agFruto);
                  this.ganhar(r, "comida", 2);
                  b.getWorld().playSound(b.getLocation(), Sound.BLOCK_SWEET_BERRY_BUSH_PICK_BERRIES, 1.0F, 1.0F);
               } else if (b.getType() == Material.MELON || b.getType() == Material.PUMPKIN) {
                  this.quebrar(b);
                  b.setType(Material.AIR);
                  this.ganhar(r, "comida", 3);
               }
               break;
            case PEDREIRA:
               Material mt = b.getType();
               if (mt.isAir()) {
                  return;
               }

               this.quebrar(b);
               b.setType(this.tritao(r) ? Material.WATER : Material.AIR);
               if (mt == Material.IRON_ORE || mt == Material.DEEPSLATE_IRON_ORE) {
                  this.ganhar(r, "ferro", 1);
               } else if (mt == Material.GOLD_ORE || mt == Material.DEEPSLATE_GOLD_ORE) {
                  this.ganhar(r, "ouro", 1);
               } else if (mt != Material.DIAMOND_ORE && mt != Material.DEEPSLATE_DIAMOND_ORE) {
                  this.ganhar(r, "pedra", 1);
               } else {
                  this.ganhar(r, "diamante", 1);
               }
               break;
            case CACA:
               LivingEntity pr = (LivingEntity)t.presa;
               if (pr == null || !pr.isValid() || !this.alvoValidoParaAtividade(r, "cacador", pr.getLocation())) {
                  return;
               }

               m.getWorld().playSound(m.getLocation(), Sound.ITEM_CROSSBOW_SHOOT, 1.0F, 1.0F);
               boolean vaca = pr instanceof Cow;
               pr.damage(1000.0, m);
               this.ganhar(r, "comida", 2);
               if (vaca) {
                  this.ganhar(r, "couro", 1);
               }
               break;
            case FORJA:
               this.ganhar(r, "ferro", this.rnd.nextDouble() < 0.25 ? 1 : 0);
         }
      }
   }

   public void esquecer(UUID u) {
      this.tarefas.remove(u);
   }

   public boolean ocupado(UUID u) {
      return this.tarefas.containsKey(u);
   }

   @EventHandler
   public void morteCaca(EntityDeathEvent e) {
      this.tarefas.remove(e.getEntity().getUniqueId());
      EntityDamageEvent entityDamageEvent = e.getEntity().getLastDamageCause();
      EntityDamageByEntityEvent ed;
      if (entityDamageEvent instanceof EntityDamageByEntityEvent && this.p.vida.papel((ed = (EntityDamageByEntityEvent)entityDamageEvent).getDamager()) != null
         )
       {
         e.getDrops().clear();
         e.setDroppedExp(0);
      }
   }

   static final class VarreduraPlantacoes {
      final Location centro;
      final int rr;
      int dx;
      int dz;
      final List<Location> encontradas = new ArrayList<>();

      VarreduraPlantacoes(Location centro, int rr) {
         this.centro = centro;
         this.rr = rr;
         this.dx = -rr;
         this.dz = -rr;
      }
   }

   static final class VarreduraForja {
      final Location centro;
      final int alcance;
      final boolean fora;
      int dx;
      int dz;

      VarreduraForja(Location centro, int alcance, boolean fora) {
         this.centro = centro;
         this.alcance = alcance;
         this.fora = fora;
         this.dx = -alcance;
         this.dz = -alcance;
      }
   }

   static final class Tarefa {
      final Trabalho.Tipo tipo;
      final Location alvo;
      Entity presa;
      long inicio = -1L;
      final long criada = System.currentTimeMillis();
      long timeoutMs = 45000L;
      boolean externa;
      int golpes;
      double melhorDist = Double.MAX_VALUE;
      long ultimoAvanco = System.currentTimeMillis();
      Location ultimaPos;
      long ultimoMovimento = System.currentTimeMillis();
      int saltos;

      Tarefa(Trabalho.Tipo t, Location l) {
         this.tipo = t;
         this.alvo = l;
      }
   }

   static enum Tipo {
      ARVORE,
      COLHEITA,
      FRUTO,
      PEDREIRA,
      CACA,
      FORJA,
      PATRULHA,
      ESPIAR,
      ALGA;
   }
}
