package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.dados.ArquivoAtomico;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import br.reinos.regras.Regras;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Container;
import org.bukkit.block.data.BlockData;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

public final class Construtor implements Listener {
   private final ReinosPlugin p;
   private final File arquivo;
   private final YamlConfiguration registro;
   private final Set<String> emObra = new HashSet<>();
   private final Set<UUID> operarios = new HashSet<>();
   private final Set<String> alterados = new HashSet<>();
   private final Map<String, Integer> progresso = new HashMap<>();
   private final Map<String, Integer> aceleracao = new HashMap<>();
   private final Map<String, BukkitTask> tarefasAtivas = new HashMap<>();
   private final Map<String, Runnable> passosAtivos = new HashMap<>();
   private static final String[] FEITO_PELO_HOMEM = new String[]{
      "PLANKS",
      "BRICK",
      "GLASS",
      "DOOR",
      "BED",
      "TORCH",
      "LANTERN",
      "FENCE",
      "WOOL",
      "CARPET",
      "SLAB",
      "STAIRS",
      "_WALL",
      "CHEST",
      "BARREL",
      "CRAFTING",
      "FURNACE",
      "SMOKER",
      "SIGN",
      "CONCRETE",
      "RAIL",
      "LADDER",
      "POLISHED",
      "SMOOTH",
      "CHISELED",
      "CUT_",
      "BOOKSHELF",
      "HAY_BLOCK",
      "DIRT_PATH",
      "FARMLAND",
      "COBBLESTONE",
      "STRIPPED",
      "BANNER",
      "BELL",
      "ANVIL",
      "LECTERN",
      "COMPOSTER",
      "CAULDRON",
      "PRESSURE_PLATE",
      "BUTTON",
      "LEVER",
      "TRAPDOOR",
      "CAMPFIRE",
      "SHULKER",
      "HOPPER",
      "SPAWNER",
      "TABLE",
      "LOOM",
      "STONECUTTER",
      "GRINDSTONE",
      "JUKEBOX",
      "NOTE_BLOCK",
      "CANDLE",
      "POT",
      "SCAFFOLDING",
      "IRON_BARS",
      "CHAIN",
      "BEACON",
      "_BLOCK_OF",
      "OBSIDIAN"
   };

   public Construtor(ReinosPlugin p) {
      this.p = p;
      this.arquivo = new File(p.getDataFolder(), "obras.yml");
      this.registro = YamlConfiguration.loadConfiguration(this.arquivo);
      this.alterados.addAll(this.registro.getStringList("blocos-dos-jogadores"));
      Bukkit.getPluginManager().registerEvents(this, p);
      Bukkit.getScheduler().runTaskTimer(p, this::salvar, 1200L, 1200L);
   }

   public static int casasPara(int nivel) {
      return PlantaAldeia.casasPara(nivel);
   }

   static int[] posCasa(int i) {
      return PlantaAldeia.casa(i);
   }

   public static int[] posPedreira() {
      return new int[]{-20, 17};
   }

   public static int[] posFazenda() {
      return new int[]{8, 18};
   }

   public boolean emObra(Dados.Reino r) {
      return this.emObra.contains(r.id);
   }

   public boolean estaAcelerada(Dados.Reino r) {
      if (r == null || !this.emObra(r)) {
         return false;
      }
      int a = this.aceleracao.getOrDefault(r.id, 1);
      return a > 1 || a == -1;
   }

   public boolean estaInstantanea(Dados.Reino r) {
      return r != null && this.emObra(r) && this.aceleracao.getOrDefault(r.id, 1) == -1;
   }

   public static int calcularBlocosPorEtapa(int base, int multiplicador, int tetoPorTick) {
      int b = Math.max(1, base);
      int m = Math.max(1, multiplicador);
      int teto = Math.max(10, Math.min(250, tetoPorTick));
      long desejado = (long)b * m;
      return (int)Math.max(1L, Math.min(teto, desejado));
   }

   public boolean acelerar(Dados.Reino r, int multiplicador, boolean instantaneo) {
      if (r == null || !this.emObra(r)) {
         return false;
      }

      if (instantaneo) {
         this.aceleracao.put(r.id, -1);
         Runnable passo = this.passosAtivos.get(r.id);
         if (passo != null) {
            BukkitTask antiga = this.tarefasAtivas.remove(r.id);
            if (antiga != null) {
               antiga.cancel();
            }
            this.tarefasAtivas.put(r.id, Bukkit.getScheduler().runTaskTimer(this.p, passo, 1L, 1L));
         }
         return true;
      } else {
         if (this.estaAcelerada(r)) {
            return false;
         }
         this.aceleracao.put(r.id, Math.max(2, multiplicador));
         return true;
      }
   }

   public boolean ocupadoEmObra(UUID id) {
      return this.operarios.contains(id);
   }

   public void reservar(UUID id) {
      this.operarios.add(id);
   }

   public void liberar(UUID id) {
      this.operarios.remove(id);
   }

   public String estado(Dados.Reino r) {
      if (!this.emObra(r)) {
         return "sem obra";
      }
      int a = this.aceleracao.getOrDefault(r.id, 1);
      String sufixo = a == -1 ? " ⚡ instantâneo" : (a > 1 ? " ⚡ " + a + "x" : "");
      return this.progresso.getOrDefault(r.id, 0) + "%" + sufixo;
   }

   private String base(Dados.Reino r) {
      return "reinos." + r.id + ".";
   }

   private String identidade(Dados.Reino r) {
      return r.mundo + ":" + r.x + "," + r.y + "," + r.z + ":" + r.fundadoEm;
   }

   public boolean temProjeto(Dados.Reino r) {
      return this.registro.contains(this.base(r) + "nivel") && this.identidade(r).equals(this.registro.getString(this.base(r) + "identidade"));
   }

   public boolean precisaConstruir(Dados.Reino r) {
      if (!r.aldeiaReal && !this.emObra(r)) {
         int concluido = this.temProjeto(r) ? this.registro.getInt(this.base(r) + "nivel", 0) : 0;
         return concluido > 0 ? r.nivel > concluido : r.casasConstruidas < 0;
      } else {
         return false;
      }
   }

   private String chave(Block b) {
      return b.getWorld().getUID() + ":" + b.getX() + "," + b.getY() + "," + b.getZ();
   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void colocado(BlockPlaceEvent e) {
      this.alterados.add(this.chave(e.getBlockPlaced()));
   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void quebrado(BlockBreakEvent e) {
      this.alterados.add(this.chave(e.getBlock()));
   }

   /** As obras escolhidas pelo soberano recebem a mesma proteção nas reformas da vila. */
   public void preservarBlocoDaHut(Block bloco) {
      this.alterados.add(this.chave(bloco));
   }

   boolean alteradoPorJogador(Block bloco) {
      return this.alterados.contains(this.chave(bloco));
   }

   public boolean protegidoDaColeta(Block b) {
      for (Dados.Reino r : this.p.armazem.reinos.values()) {
         if (Objects.equals(r.mundo, b.getWorld().getName()) && this.identidade(r).equals(this.registro.getString(this.base(r) + "identidade"))) {
            String pos = b.getX() - r.x + "," + (b.getY() - r.y) + "," + (b.getZ() - r.z);
            if (this.registro.contains(this.base(r) + "blocos." + pos)) {
               return true;
            }
         }
      }

      return false;
   }

   public void salvar() {
      this.registro.set("blocos-dos-jogadores", new ArrayList<>(this.alterados));

      try {
         ArquivoAtomico.salvar(this.registro, this.arquivo);
      } catch (IOException var2) {
         this.p.getLogger().log(Level.SEVERE, "Falha ao salvar obras", (Throwable)var2);
      }
   }

   public void reconstruir(Dados.Reino r, Runnable fim) {
      this.planejar(r, fim, true);
   }

   public void construir(Dados.Reino r, Runnable fim) {
      this.planejar(r, fim, false);
   }

   static boolean natural(Material m) {
      if (m.isAir()) {
         return true;
      } else {
         String n = m.name();
         if (!n.endsWith("_LOG") && (!n.endsWith("_WOOD") || n.startsWith("STRIPPED"))) {
            if (n.equals("MOSSY_COBBLESTONE")) {
               return true;
            } else if (m == Material.CRYING_OBSIDIAN) {
               return false;
            } else {
               for (String f : FEITO_PELO_HOMEM) {
                  if (n.contains(f)) {
                     return false;
                  }
               }

               return m != Material.GOLD_BLOCK
                  && m != Material.IRON_BLOCK
                  && m != Material.DIAMOND_BLOCK
                  && m != Material.EMERALD_BLOCK
                  && m != Material.NETHERITE_BLOCK;
            }
         } else {
            return true;
         }
      }
   }

   private void planejar(Dados.Reino r, Runnable fim, boolean reformaManual) {
      World w = r.mundo == null ? null : Bukkit.getWorld(r.mundo);
      if (w != null && !r.aldeiaReal && this.emObra.add(r.id)) {
         List<CompletableFuture<Chunk>> carregados = new ArrayList<>();
         int alcance = r.versaoProjeto == 4 ? 48 : 36;

         for (int x = r.x - alcance >> 4; x <= r.x + alcance >> 4; x++) {
            for (int z = r.z - alcance >> 4; z <= r.z + alcance >> 4; z++) {
               carregados.add(w.getChunkAtAsync(x, z, true));
            }
         }

         CompletableFuture.allOf(carregados.toArray(new CompletableFuture[0]))
            .thenRun(
               () -> Bukkit.getScheduler()
                  .runTask(
                     this.p,
                     () -> {
                        List<Chunk> tickets = new ArrayList<>();

                        try {
                           for (CompletableFuture<Chunk> futuro : carregados) {
                              Chunk ch = futuro.join();
                              if (!ch.getPluginChunkTickets().contains(this.p)) {
                                 ch.addPluginChunkTicket(this.p);
                                 tickets.add(ch);
                              }
                           }

                           int nivelAlvo = r.nivel;
                           List<PlantaAldeia.Bloco> planta = new ArrayList<>(
                              PlantaAldeia.desenhar(this.p.vida.racaDo(r), nivelAlvo, r.variacaoBase, r.sementeBase, r.ambienteBase, r.versaoProjeto)
                           );
                           if (r.sementeBase != null && this.p.vida.racaDo(r) == Raca.TRITAO && !TerrenoBase.submerso(w, r.x, r.y, r.z, planta)) {
                              throw new IllegalArgumentException("A aldeia atlante precisa ficar totalmente submersa; escolha um fundo mais profundo.");
                           }

                           planta.removeIf(op -> r.y + op.y() < w.getMinHeight() || r.y + op.y() >= w.getMaxHeight());
                           Map<String, BlockData> dados = new HashMap<>();

                           for (PlantaAldeia.Bloco op : planta) {
                              dados.computeIfAbsent(op.estado(), Bukkit::createBlockData);
                           }

                           Construtor.Projeto projeto = this.projetar(r, planta, this.p.vida.racaDo(r), reformaManual);
                           String prefixo = this.base(r);
                           if (!this.identidade(r).equals(this.registro.getString(prefixo + "identidade"))) {
                              this.registro.set("reinos." + r.id, null);
                           }

                           this.registro.set(prefixo + "identidade", this.identidade(r));
                           List<PlantaAldeia.Bloco> fila = projeto.blocos();
                           Set<String> impedidos = projeto.preservados();
                           if (!impedidos.isEmpty()) {
                              this.p.getLogger().warning("Obra de " + r.nome + ": áreas preservadas: " + impedidos);
                           }

                           this.aplicar(w, r, nivelAlvo, fila, dados, tickets, impedidos.isEmpty(), fim);
                        } catch (Exception var14) {
                           for (Chunk ch : tickets) {
                              ch.removePluginChunkTicket(this.p);
                           }

                           this.emObra.remove(r.id);
                           this.p.getLogger().log(Level.SEVERE, "Plano inválido; nenhuma obra iniciada em " + r.nome, (Throwable)var14);
                        }
                     }
                  )
            )
            .exceptionally(ex -> {
               Bukkit.getScheduler().runTask(this.p, () -> this.emObra.remove(r.id));
               this.p.getLogger().log(Level.SEVERE, "Falha ao carregar terreno de " + r.nome, ex);
               return null;
            });
      }
   }

   public Construtor.Projeto projetar(Dados.Reino r, List<PlantaAldeia.Bloco> planta, Raca raca, boolean reformaManual) {
      World w = Bukkit.getWorld(r.mundo);
      if (w == null) {
         throw new IllegalArgumentException("Mundo indisponível");
      } else {
         Map<String, BlockData> dados = new HashMap<>();

         for (PlantaAldeia.Bloco op : planta) {
            if (r.y + op.y() < w.getMinHeight() || r.y + op.y() >= w.getMaxHeight()) {
               throw new IllegalArgumentException("Projeto fora da altura do mundo");
            }

            if (!w.isChunkLoaded(r.x + op.x() >> 4, r.z + op.z() >> 4)) {
               throw new IllegalArgumentException("Carregue o terreno antes de visualizar");
            }

            dados.computeIfAbsent(op.estado(), Bukkit::createBlockData);
         }

         String prefixo = this.base(r);
         ConfigurationSection antigos = this.identidade(r).equals(this.registro.getString(prefixo + "identidade"))
            ? this.registro.getConfigurationSection(prefixo + "blocos")
            : null;
         Map<String, String> anteriores = new HashMap<>();
         if (antigos != null) {
            for (String k : antigos.getKeys(false)) {
               anteriores.put(k, antigos.getString(k));
            }
         }

         Set<String> impedidos = new HashSet<>();
         Map<String, PlantaAldeia.Bloco> alvos = new LinkedHashMap<>();

         for (PlantaAldeia.Bloco op : planta) {
            alvos.put(op.pos(), op);
         }

         List<PlantaAldeia.Bloco> fila = new ArrayList<>();

         for (Entry<String, String> e : anteriores.entrySet()) {
            if (!alvos.containsKey(e.getKey())) {
               String[] xyz = e.getKey().split(",");
               int x = Integer.parseInt(xyz[0]);
               int y = Integer.parseInt(xyz[1]);
               int z = Integer.parseInt(xyz[2]);
               Block b = w.getBlockAt(r.x + x, r.y + y, r.z + z);
               if (!this.alterados.contains(this.chave(b)) && b.getBlockData().getAsString().equals(e.getValue()) && !(b.getState() instanceof Container)) {
                  fila.add(new PlantaAldeia.Bloco(x, y, z, "air", this.registro.getString(prefixo + "grupos." + e.getKey(), "limpeza")));
               }
            }
         }

         for (PlantaAldeia.Bloco op : planta) {
            Block b = w.getBlockAt(r.x + op.x(), r.y + op.y(), r.z + op.z());
            if (this.alterados.contains(this.chave(b))
               || this.p.trabalho.colocadoPorJogador(b)
               || b.getState() instanceof Container c && !c.getInventory().isEmpty()) {
               impedidos.add(op.grupo());
            }

            String antes = anteriores.get(op.pos());
            if (antes != null && !b.getBlockData().getAsString().equals(antes) && !b.getBlockData().equals(dados.get(op.estado()))) {
               impedidos.add(op.grupo());
            }

            if (antes == null && (Tag.LOGS.isTagged(b.getType()) || Tag.LEAVES.isTagged(b.getType()))) {
               impedidos.add(op.grupo());
            }

            if (antes == null && !reformaManual && !natural(b.getType()) && !b.getBlockData().equals(dados.get(op.estado()))) {
               impedidos.add(op.grupo());
            }
         }

         for (PlantaAldeia.Bloco op : planta) {
            if (op.y() == 0 && !Set.of("air", "water").contains(op.estado())) {
               int x = r.x + op.x();
               int z = r.z + op.z();
               int y = r.y - 1;

               while (y >= w.getMinHeight() && y >= r.y - 12 && (w.getBlockAt(x, y, z).getType().isAir() || w.getBlockAt(x, y, z).getType() == Material.WATER)) {
                  y--;
               }

               if (y >= w.getMinHeight() && y >= r.y - 12) {
                  for (int yy = y + 1; yy < r.y; yy++) {
                     Block bx = w.getBlockAt(x, yy, z);
                     if (this.alterados.contains(this.chave(bx)) || bx.getState() instanceof Container) {
                        impedidos.add(op.grupo());
                     }

                     fila.add(new PlantaAldeia.Bloco(op.x(), yy - r.y, op.z(), paleta(raca).base(), op.grupo()));
                  }
               } else {
                  impedidos.add(op.grupo());
               }
            }
         }

         fila.addAll(planta);
         fila.removeIf(opx -> impedidos.contains(opx.grupo()));
         return new Construtor.Projeto(List.copyOf(fila), Set.copyOf(impedidos));
      }
   }

   private void aplicar(
      World w, Dados.Reino r, int nivelAlvo, List<PlantaAldeia.Bloco> fila, Map<String, BlockData> dados, List<Chunk> tickets, boolean completo, Runnable fim
   ) {
      int[] indice = new int[]{0};
      int[] alteracoes = new int[]{0};
      long periodo = Math.max(1L, this.p.getConfig().getLong("construcoes.intervalo-ticks", 4L));
      String prefixo = this.base(r);
      List<UUID> equipe = new ArrayList<>();
      if (this.p.getConfig().getBoolean("construcoes.moradores-constroem", true)) {
         for (Entity e : this.p.vida.entidades(r, "cidadao")) {
            if (e instanceof Mob && equipe.size() < 2 && !this.ocupadoEmObra(e.getUniqueId())) {
               equipe.add(e.getUniqueId());
               this.operarios.add(e.getUniqueId());
            }
         }
      }

      for (UUID id : r.membros) {
         Player pl = Bukkit.getPlayer(id);
         if (pl != null) {
            pl.sendMessage(
               Component.text("Obras em " + r.nome + ": melhorias de " + Regras.nomeNivel(nivelAlvo) + " iniciadas. Os benefícios do nível já estão ativos.")
            );
         }
      }

      Runnable passo = () -> {
         try {
            int baseLimite = Math.max(1, this.p.getConfig().getInt("construcoes.blocos-por-etapa", 12));
            int tetoTick = Math.max(10, Math.min(250, this.p.getConfig().getInt("construcoes.aceleracao.teto-blocos-por-tick", 60)));
            int acel = this.aceleracao.getOrDefault(r.id, 1);
            int limite = acel == -1 ? Math.max(tetoTick, 250) : calcularBlocosPorEtapa(baseLimite, acel, tetoTick);
            int maxVisitas = Math.max(2000, limite * 10);
            int visitados = 0;
            int mudados = 0;

            while (indice[0] < fila.size() && visitados++ < maxVisitas && mudados < limite) {
               PlantaAldeia.Bloco op = fila.get((int)(indice[0]++));
               Block b = w.getBlockAt(r.x + op.x(), r.y + op.y(), r.z + op.z());
               if (!this.alterados.contains(this.chave(b)) && b.getType() != Material.BEDROCK) {
                  BlockData bd = dados.computeIfAbsent(op.estado(), Bukkit::createBlockData);
                  if (!(b.getState() instanceof Container c && !c.getInventory().isEmpty())) {
                     if (!b.getBlockData().equals(bd)) {
                        b.setBlockData(bd, false);
                        mudados++;
                        alteracoes[0]++;
                     }

                     this.registro.set(prefixo + "blocos." + op.pos(), bd.getAsString());
                     this.registro.set(prefixo + "grupos." + op.pos(), op.grupo());
                     if (op.estado().equals("air")) {
                        this.registro.set(prefixo + "blocos." + op.pos(), null);
                        this.registro.set(prefixo + "grupos." + op.pos(), null);
                     }
                  }
               }
            }

            if (mudados > 0) {
               this.desenterrar(w, r);
            }

            this.progresso.put(r.id, fila.isEmpty() ? 100 : indice[0] * 100 / fila.size());
            if (indice[0] < fila.size() && indice[0] > 0 && this.p.getServer().getCurrentTick() % 20 < periodo) {
               PlantaAldeia.Bloco op = fila.get(indice[0] - 1);
               Location alvo = new Location(w, r.x + op.x() + 0.5, r.y + 1, r.z + op.z() + 0.5);

               for (UUID idx : equipe) {
                  if (Bukkit.getEntity(idx) instanceof Mob mob && (this.p.rotina == null || this.p.rotina.moverEmObra(r, mob, alvo))) {
                     mob.getEquipment().setItemInMainHand(new ItemStack(Material.IRON_AXE));
                     if (mob.getLocation().distanceSquared(alvo) < 100.0) {
                        mob.swingMainHand();
                        this.p.corpos.balancar(mob);
                     }
                  }
               }
            }

            if (indice[0] >= fila.size()) {
               BukkitTask atual = this.tarefasAtivas.remove(r.id);
               if (atual != null) {
                  atual.cancel();
               }

               this.passosAtivos.remove(r.id);
               this.aceleracao.remove(r.id);
               this.emObra.remove(r.id);
               this.progresso.remove(r.id);
               equipe.forEach(this.operarios::remove);
               tickets.forEach(ch -> ch.removePluginChunkTicket(this.p));
               this.registro.set(prefixo + "nivel", nivelAlvo);
               this.registro.set(prefixo + "completo", completo);
               this.registro.set(prefixo + "mundo", r.mundo);
               r.casasConstruidas = casasPara(nivelAlvo);
               if (nivelAlvo >= 3 && r.pedreira == null) {
                  r.pedreira = r.x - (r.versaoProjeto >= 2 ? 24 : 22) + "," + r.y + "," + (r.z + (r.versaoProjeto >= 2 ? 14 : 15));
                  r.pedreiraFundo = Math.max(w.getMinHeight() + 1, r.y - 4);
               }

               this.salvar();
               this.p.armazem.salvar();
               this.p
                  .getLogger()
                  .info(
                     "Obra de "
                        + r.nome
                        + " concluída: "
                        + alteracoes[0]
                        + " blocos alterados; nível "
                        + nivelAlvo
                        + (completo ? "" : "; com áreas preservadas")
                  );
               if (fim != null) {
                  fim.run();
               }
            }
         } catch (Exception var25) {
            BukkitTask atual = this.tarefasAtivas.remove(r.id);
            if (atual != null) {
               atual.cancel();
            }

            this.passosAtivos.remove(r.id);
            this.aceleracao.remove(r.id);
            this.emObra.remove(r.id);
            equipe.forEach(this.operarios::remove);
            tickets.forEach(ch -> ch.removePluginChunkTicket(this.p));
            this.salvar();
            this.p.getLogger().log(Level.SEVERE, "Obra pausada; será replanejada no reinício: " + r.nome, (Throwable)var25);
         }
      };
      this.passosAtivos.put(r.id, passo);
      this.tarefasAtivas.put(r.id, Bukkit.getScheduler().runTaskTimer(this.p, passo, 1L, periodo));
   }

   private void desenterrar(World w, Dados.Reino r) {
      Location c = new Location(w, r.x + 0.5, r.y, r.z + 0.5);

      for (Entity e : w.getNearbyEntities(c, 48.0, 48.0, 48.0)) {
         if ((e instanceof Player || this.p.vida.papel(e) != null) && e instanceof LivingEntity le) {
            Block pes = le.getLocation().getBlock();
            Block cabeca = le.getEyeLocation().getBlock();
            if (!pes.isPassable() || !cabeca.isPassable()) {
               int x = pes.getX();
               int z = pes.getZ();
               int y = w.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES) + 1;
               Location alvo = new Location(w, x + 0.5, y, z + 0.5, le.getLocation().getYaw(), le.getLocation().getPitch());
               if (!(e instanceof Player) && this.p.rotina != null) {
                  Dados.Reino dono = this.p.armazem.reinos.get(this.p.vida.reinoDe(e));
                  if (dono != null) {
                     Location habitat = this.p.rotina.nascimento(dono, alvo);
                     if (habitat == null && this.p.vida.racaDo(dono) == Raca.TRITAO) {
                        habitat = this.p.rotina.localSubmerso(dono, le.getLocation());
                     }

                     if (habitat != null) {
                        alvo = habitat;
                     } else if (this.p.vida.racaDo(dono) == Raca.TRITAO) {
                        continue;
                     }
                  }
               }

               le.teleport(alvo);
               if (e instanceof Player pl) {
                  BarraAcao.enviar(pl, Component.text("Cuidado: obra em andamento em " + r.nome + "!"));
               }
            }
         }
      }
   }

   static PaletaAldeia paleta(Raca r) {
      return PaletaAldeia.porRaca(r);
   }

   public record Projeto(List<PlantaAldeia.Bloco> blocos, Set<String> preservados) {
   }
}
