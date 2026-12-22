package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.dados.ArquivoAtomico;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import br.reinos.regras.EconomiaVila;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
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
import org.bukkit.block.data.Bisected.Half;
import org.bukkit.block.data.type.TrapDoor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.persistence.PersistentDataType;

public final class FazendaCidadao {
   private final ReinosPlugin p;
   private final File arquivo;
   private final YamlConfiguration y;
   public final NamespacedKey kCurral;
   private final Map<String, Long> ultimaProducaoCasa = new HashMap<>();
   private final Map<String, Long> proximaTentativaCasa = new HashMap<>();
   private static final PlainTextComponentSerializer PLANO = PlainTextComponentSerializer.plainText();
   private static final Material[] CULTIVOS = new Material[]{Material.WHEAT, Material.CARROTS, Material.POTATOES, Material.BEETROOTS};
   private static final EntityType[] ANIMAIS = new EntityType[]{EntityType.SHEEP, EntityType.COW, EntityType.PIG, EntityType.CHICKEN};
   private static final String[] NOMES_ANIMAIS = new String[]{"ovelhas", "vacas", "porcos", "galinhas"};

   public FazendaCidadao(ReinosPlugin p) {
      this.p = p;
      this.arquivo = new File(p.getDataFolder(), "fazendas.yml");
      this.y = YamlConfiguration.loadConfiguration(this.arquivo);
      this.kCurral = new NamespacedKey(p, "curral_cidadao");
   }

   public void iniciar() {
      Bukkit.getScheduler().runTaskTimer(this.p, this::tique, 260L, 200L);
      Bukkit.getScheduler().runTaskTimer(this.p, this::salvar, 2400L, 2400L);
   }

   public void salvar() {
      try {
         ArquivoAtomico.salvar(this.y, this.arquivo);
      } catch (IOException var2) {
         this.p.getLogger().log(Level.SEVERE, "Falha ao salvar fazendas.yml", (Throwable)var2);
      }
   }

   public boolean ehAnimalDeCurral(Entity e) {
      return e != null && e.getPersistentDataContainer().has(this.kCurral, PersistentDataType.STRING);
   }

   public static boolean hortaPermitida(Dados.Reino r, double distCentro) {
      return r != null && (!Trabalho.apenasFora(r, "colheita") || distCentro > r.raio() + 1.0);
   }

   private static String chaveCasa(Location porta) {
      return porta.getBlockX() + "_" + porta.getBlockY() + "_" + porta.getBlockZ();
   }

   private static Material cercaDaRaca(Raca r) {
      if (r == null) {
         return Material.OAK_FENCE;
      } else {
         return switch (r) {
            case VAMPIRO, ELFO_SOMBRIO, MORTO_VIVO, ANANSI -> Material.DARK_OAK_FENCE;
            case ANAO, LICANTROPO, MEIO_GIGANTE -> Material.SPRUCE_FENCE;
            case ELFO, FADA, VALHALLA -> Material.BIRCH_FENCE;
            case SACI, KITSUNE -> Material.BAMBOO_FENCE;
            case ORC, GOBLIN, MUMIA, DRACONIANO -> Material.ACACIA_FENCE;
            default -> Material.OAK_FENCE;
         };
      }
   }

   private static Material portaoDaRaca(Raca r) {
      Material c = cercaDaRaca(r);
      Material g = Material.matchMaterial(c.name() + "_GATE");
      return g != null ? g : Material.OAK_FENCE_GATE;
   }

   private static Material alcapaoDaRaca(Raca r) {
      Material c = cercaDaRaca(r);
      Material t = Material.matchMaterial(c.name().replace("_FENCE", "_TRAPDOOR"));
      return t != null ? t : Material.OAK_TRAPDOOR;
   }

   private void tique() {
      if (this.p.getConfig().getBoolean("cidadaos.fazendas-proprias", true)) {
         long agora = System.currentTimeMillis();

         for (Dados.Reino r : this.p.armazem.reinos.values()) {
            if (!r.npc && r.mundo != null) {
               Location centro = this.p.vida.centro(r);
               if (centro != null && centro.getWorld().isChunkLoaded(centro.getBlockX() >> 4, centro.getBlockZ() >> 4)) {
                  List<Location> portas = this.p.evolucao == null ? List.of() : this.p.evolucao.locaisDeObra(r);
                  if (!portas.isEmpty()) {
                     List<Entity> cidadaos = this.p.vida.entidades(r, "cidadao");
                     if (!cidadaos.isEmpty()) {
                        Raca raca = this.p.vida.racaDo(r);
                        boolean tritao = raca == Raca.TRITAO;
                        int construidosNesteTique = 0;

                        for (Entity en : cidadaos) {
                           if (en instanceof Villager v
                              && v.isValid()
                              && !v.isSleeping()
                              && (this.p.construtor == null || !this.p.construtor.ocupadoEmObra(v.getUniqueId()))) {
                              int indice = v.getPersistentDataContainer().getOrDefault(this.p.vida.kIndice, PersistentDataType.INTEGER, 0);
                              Location porta = portas.get(Math.floorMod(indice, portas.size()));
                              String ck = chaveCasa(porta);
                              String secPath = "reinos." + r.id + "." + ck;
                              String idCasa = r.id + ":" + ck;
                              boolean colheitaFora = Trabalho.apenasFora(r, "colheita");
                              boolean temHorta = this.y.contains(secPath + ".horta");
                              boolean temCurral = tritao || this.y.contains(secPath + ".curral");
                              boolean podeMontarHorta = !temHorta && !colheitaFora;
                              if ((podeMontarHorta || !temCurral) && construidosNesteTique < 1 && agora >= this.proximaTentativaCasa.getOrDefault(idCasa, 0L)) {
                                 this.proximaTentativaCasa.put(idCasa, agora + 45000L);
                                 String nomeCid = v.customName() == null ? "Um cidadão" : PLANO.serialize(v.customName()).replace("❗ ", "").split(" · ")[0];
                                 if (podeMontarHorta) {
                                    Location loc = tritao ? this.acharEspacoSubmerso(r, porta, 3) : this.acharTerrenoPlano(r, porta, 3, null);
                                    if (loc != null) {
                                       if (tritao) {
                                          this.montarHortaMarinha(loc);
                                       } else {
                                          this.montarHortaTerrestre(loc, raca, indice);
                                       }

                                       this.y.set(secPath + ".horta", loc.getBlockX() + "," + loc.getBlockY() + "," + loc.getBlockZ());
                                       this.y.set(secPath + ".donoIndice", indice);
                                       this.salvar();
                                       if (!tritao) {
                                          v.getPathfinder().moveTo(loc.clone().add(1.5, 1.0, 1.5), 0.65);
                                       }

                                       this.notificar(
                                          r,
                                          "\ud83c\udf31 "
                                             + nomeCid
                                             + (
                                                zonaRoca(r) != null && !tritao
                                                   ? " plantou uma horta na roça comunitária!"
                                                   : " construiu uma pequena horta perto de sua casa!"
                                             )
                                       );
                                       construidosNesteTique++;
                                       continue;
                                    }
                                 } else if (!temCurral) {
                                    Location hortaLoc = this.lerLoc(porta.getWorld(), this.y.getString(secPath + ".horta"));
                                    Location loc = this.acharTerrenoPlano(r, porta, 4, hortaLoc);
                                    if (loc != null) {
                                       int tipoIdx = Math.floorMod(indice + r.id.hashCode(), ANIMAIS.length);
                                       this.montarCurral(r, loc, porta, raca, ANIMAIS[tipoIdx]);
                                       this.y.set(secPath + ".curral", loc.getBlockX() + "," + loc.getBlockY() + "," + loc.getBlockZ());
                                       this.y.set(secPath + ".animal", ANIMAIS[tipoIdx].name());
                                       this.salvar();
                                       v.getPathfinder().moveTo(loc.clone().add(2.0, 1.0, 2.0), 0.65);
                                       this.notificar(
                                          r,
                                          "\ud83d\udc3e "
                                             + nomeCid
                                             + " montou um curral com "
                                             + NOMES_ANIMAIS[tipoIdx]
                                             + (zonaRoca(r) != null ? " na roça comunitária!" : " perto de sua casa!")
                                       );
                                       construidosNesteTique++;
                                       continue;
                                    }
                                 }
                              }

                              if ((temHorta || (!tritao && this.y.contains(secPath + ".curral")))
                                 && agora - this.ultimaProducaoCasa.getOrDefault(idCasa, 0L) >= 150000L) {
                                 this.ultimaProducaoCasa.put(idCasa, agora);
                                 this.produzirDaCasa(r, porta.getWorld(), secPath, tritao);
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void produzirDaCasa(Dados.Reino r, World w, String secPath, boolean tritao) {
      double mult = EconomiaVila.multiplicadorProdutividade(r.lealdade);
      int comidaGerada = 0;
      int couroGerado = 0;
      Location horta = this.lerLoc(w, this.y.getString(secPath + ".horta"));
      if (horta != null
         && hortaPermitida(r, Math.hypot(horta.getX() + 1.5 - r.x, horta.getZ() + 1.5 - r.z))
         && w.isChunkLoaded(horta.getBlockX() >> 4, horta.getBlockZ() >> 4)) {
         if (tritao) {
            int algas = 0;

            for (int dx = 0; dx < 3; dx++) {
               for (int dz = 0; dz < 3; dz++) {
                  Block b = w.getBlockAt(horta.getBlockX() + dx, horta.getBlockY() + 1, horta.getBlockZ() + dz);
                  if (b.getType() == Material.KELP || b.getType() == Material.KELP_PLANT) {
                     algas++;
                  }
               }
            }

            if (algas >= 3) {
               comidaGerada += 2;
            }
         } else {
            int plantas = 0;

            for (int dx = 0; dx < 3; dx++) {
               for (int dzx = 0; dzx < 3; dzx++) {
                  Block b = w.getBlockAt(horta.getBlockX() + dx, horta.getBlockY() + 1, horta.getBlockZ() + dzx);
                  if (b.getBlockData() instanceof Ageable ag) {
                     plantas++;
                     if (ag.getAge() >= ag.getMaximumAge()) {
                        ag.setAge(0);
                        b.setBlockData(ag, false);
                        comidaGerada++;
                     } else if (ag.getAge() < ag.getMaximumAge()) {
                        ag.setAge(Math.min(ag.getMaximumAge(), ag.getAge() + 1));
                        b.setBlockData(ag, false);
                     }
                  }
               }
            }

            if (plantas >= 4 && comidaGerada == 0) {
               comidaGerada = 1;
            }
         }
      }

      Location curral = this.lerLoc(w, this.y.getString(secPath + ".curral"));
      if (!tritao && curral != null && w.isChunkLoaded(curral.getBlockX() >> 4, curral.getBlockZ() >> 4)) {
         int vivos = 0;
         Location meio = curral.clone().add(2.0, 1.0, 2.0);

         for (Entity e : w.getNearbyEntities(meio, 3.0, 2.5, 3.0)) {
            if (e instanceof Animals && r.id.equals(e.getPersistentDataContainer().get(this.kCurral, PersistentDataType.STRING))) {
               vivos++;
            }
         }

         if (vivos > 0) {
            comidaGerada++;
            String anNome = this.y.getString(secPath + ".animal", "SHEEP");
            if ("COW".equals(anNome)) {
               couroGerado++;
            }
         }
      }

      int totalComida = (int)Math.round(comidaGerada * mult);
      int totalCouro = (int)Math.round(couroGerado * mult);
      if (totalComida > 0 && this.p.trabalho != null) {
         this.p.trabalho.entregarComCota(r, "comida", totalComida);
      }

      if (totalCouro > 0 && this.p.trabalho != null) {
         this.p.trabalho.entregarComCota(r, "couro", totalCouro);
      }
   }

   private Location lerLoc(World w, String s) {
      if (w != null && s != null && !s.isBlank()) {
         try {
            String[] p = s.split(",");
            return new Location(w, Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2]));
         } catch (RuntimeException var4) {
            return null;
         }
      } else {
         return null;
      }
   }

   private void notificar(Dados.Reino r, String msg) {
      for (UUID u : r.membros) {
         Player pl = Bukkit.getPlayer(u);
         if (pl != null) {
            pl.sendMessage(Component.text(msg, NamedTextColor.GREEN));
         }
      }
   }

   private static boolean soloNatural(Material m) {
      return m == Material.GRASS_BLOCK || m == Material.DIRT || m == Material.COARSE_DIRT || m == Material.PODZOL;
   }

   private static boolean livreAcima(Material m) {
      return m.isAir()
         || m == Material.SHORT_GRASS
         || m == Material.TALL_GRASS
         || m == Material.FERN
         || m == Material.LARGE_FERN
         || m == Material.DEAD_BUSH
         || m == Material.SNOW
         || Tag.FLOWERS.isTagged(m);
   }

   private boolean longeDeExistentes(Dados.Reino r, int x, int z, int tam, Location extraEvitar) {
      if (extraEvitar != null && Math.hypot(x - extraEvitar.getBlockX(), z - extraEvitar.getBlockZ()) < tam + 2.5) {
         return false;
      } else {
         ConfigurationSection sec = this.y.getConfigurationSection("reinos." + r.id);
         if (sec == null) {
            return true;
         } else {
            for (String ck : sec.getKeys(false)) {
               for (String campo : new String[]{"horta", "curral"}) {
                  String raw = sec.getString(ck + "." + campo);
                  if (raw != null) {
                     String[] pts = raw.split(",");
                     if (pts.length >= 3) {
                        try {
                           int ox = Integer.parseInt(pts[0]);
                           int oz = Integer.parseInt(pts[2]);
                           if (Math.hypot(x - ox, z - oz) < tam + 2.5) {
                              return false;
                           }
                        } catch (NumberFormatException var17) {
                        }
                     }
                  }
               }
            }

            return true;
         }
      }
   }

   private Location acharTerrenoPlano(Dados.Reino r, Location porta, int tam, Location evitar) {
      World w = porta.getWorld();
      Location centro = this.p.vida.centro(r);
      if (centro == null) {
         return null;
      } else {
         int raioLim = Math.max(8, r.raio() - 4);
         int[] roca = zonaRoca(r);
         Location origem = roca == null ? porta : new Location(w, roca[0], roca[1], roca[2]);
         int distMin = roca == null ? 4 : 0;
         int distMax = roca == null ? 13 : Math.max(0, roca[3] - (tam + 1) / 2);
         int passo = roca == null ? 2 : 1;
         int angulos = roca == null ? 8 : 16;

         for (int dist = distMin; dist <= distMax; dist += passo) {
            for (int ang = 0; ang < (dist == 0 ? 1 : angulos); ang++) {
               double rad = ang * ((Math.PI * 2) / angulos) + dist * 0.35;
               int bx = origem.getBlockX() + (int)Math.round(Math.cos(rad) * dist) - (roca == null ? 0 : tam / 2);
               int bz = origem.getBlockZ() + (int)Math.round(Math.sin(rad) * dist) - (roca == null ? 0 : tam / 2);
               if (!(Math.hypot(bx + tam / 2.0 - centro.getX(), bz + tam / 2.0 - centro.getZ()) > raioLim)
                  && (roca == null || cabeNaRoca(roca, bx, bz, tam))
                  && !Evolucao.dentroDeCasaPrivada(r, bx + tam / 2, bz + tam / 2)
                  && this.longeDeExistentes(r, bx, bz, tam, evitar)
                  && w.isChunkLoaded(bx >> 4, bz >> 4)
                  && w.isChunkLoaded(bx + tam >> 4, bz + tam >> 4)) {
                  int yRef = w.getHighestBlockYAt(bx, bz, HeightMap.MOTION_BLOCKING_NO_LEAVES);
                  if (Math.abs(yRef - origem.getBlockY()) <= 4) {
                     boolean ok = true;

                     for (int dx = -1; dx <= tam && ok; dx++) {
                        for (int dz = -1; dz <= tam && ok; dz++) {
                           int tx = bx + dx;
                           int tz = bz + dz;
                           if (dx >= 0 && dx < tam && dz >= 0 && dz < tam) {
                              int ty = w.getHighestBlockYAt(tx, tz, HeightMap.MOTION_BLOCKING_NO_LEAVES);
                              if (ty != yRef) {
                                 ok = false;
                                 break;
                              }

                              Material chao = w.getBlockAt(tx, yRef, tz).getType();
                              Material ac1 = w.getBlockAt(tx, yRef + 1, tz).getType();
                              Material ac2 = w.getBlockAt(tx, yRef + 2, tz).getType();
                              if (!soloNatural(chao) || !livreAcima(ac1) || !ac2.isAir()) {
                                 ok = false;
                                 break;
                              }
                           } else {
                              Material b1 = w.getBlockAt(tx, yRef + 1, tz).getType();
                              if (!livreAcima(b1) && !b1.name().endsWith("_LOG") && !b1.name().endsWith("_LEAVES")) {
                                 ok = false;
                              }
                           }
                        }
                     }

                     if (ok) {
                        return new Location(w, bx, yRef, bz);
                     }
                  }
               }
            }
         }

         return null;
      }
   }

   static int[] zonaRoca(Dados.Reino r) {
      if (r.rocaComunitaria != null && !r.rocaComunitaria.isBlank()) {
         String[] pts = r.rocaComunitaria.split(",");
         if (pts.length < 4) {
            return null;
         } else {
            try {
               return new int[]{
                  Integer.parseInt(pts[0].trim()),
                  Integer.parseInt(pts[1].trim()),
                  Integer.parseInt(pts[2].trim()),
                  Math.max(3, Integer.parseInt(pts[3].trim()))
               };
            } catch (NumberFormatException var3) {
               return null;
            }
         }
      } else {
         return null;
      }
   }

   static boolean cabeNaRoca(int[] roca, int bx, int bz, int tam) {
      for (int[] c : new int[][]{{bx, bz}, {bx + tam - 1, bz}, {bx, bz + tam - 1}, {bx + tam - 1, bz + tam - 1}}) {
         if (Math.hypot(c[0] + 0.5 - (roca[0] + 0.5), c[1] + 0.5 - (roca[2] + 0.5)) > roca[3]) {
            return false;
         }
      }

      return true;
   }

   public int esquecerFazendas(Dados.Reino r) {
      ConfigurationSection sec = this.y.getConfigurationSection("reinos." + r.id);
      int n = 0;
      if (sec != null) {
         for (String ck : sec.getKeys(false)) {
            if (sec.contains(ck + ".horta")) {
               n++;
            }

            if (sec.contains(ck + ".curral")) {
               n++;
            }
         }
      }

      this.y.set("reinos." + r.id, null);
      this.proximaTentativaCasa.keySet().removeIf(k -> k.startsWith(r.id + ":"));
      this.salvar();
      return n;
   }

   private Location acharEspacoSubmerso(Dados.Reino r, Location porta, int tam) {
      World w = porta.getWorld();
      Location centro = this.p.vida.centro(r);
      if (centro == null) {
         return null;
      } else {
         int raioLim = Math.max(8, r.raio() - 4);

         for (int dist = 4; dist <= 12; dist += 2) {
            for (int ang = 0; ang < 8; ang++) {
               double rad = ang * (Math.PI / 4);
               int bx = porta.getBlockX() + (int)Math.round(Math.cos(rad) * dist);
               int bz = porta.getBlockZ() + (int)Math.round(Math.sin(rad) * dist);
               if (!(Math.hypot(bx - centro.getX(), bz - centro.getZ()) > raioLim)
                  && this.longeDeExistentes(r, bx, bz, tam, null)
                  && w.isChunkLoaded(bx >> 4, bz >> 4)) {
                  int yRef = porta.getBlockY() - 1;
                  boolean ok = true;

                  for (int dx = 0; dx < tam && ok; dx++) {
                     for (int dz = 0; dz < tam && ok; dz++) {
                        Material ch = w.getBlockAt(bx + dx, yRef, bz + dz).getType();
                        if (ch != Material.SAND && ch != Material.GRAVEL && ch != Material.DIRT && ch != Material.CLAY
                           || w.getBlockAt(bx + dx, yRef + 1, bz + dz).getType() != Material.WATER
                           || w.getBlockAt(bx + dx, yRef + 2, bz + dz).getType() != Material.WATER) {
                           ok = false;
                        }
                     }
                  }

                  if (ok) {
                     return new Location(w, bx, yRef, bz);
                  }
               }
            }
         }

         return null;
      }
   }

   private void montarHortaTerrestre(Location origem, Raca raca, int indice) {
      World w = origem.getWorld();
      int bx = origem.getBlockX();
      int by = origem.getBlockY();
      int bz = origem.getBlockZ();
      Material cultivo = CULTIVOS[Math.floorMod(indice, CULTIVOS.length)];
      Material cerca = cercaDaRaca(raca);
      Material alcapao = alcapaoDaRaca(raca);

      for (int dx = 0; dx < 3; dx++) {
         for (int dz = 0; dz < 3; dz++) {
            Block solo = w.getBlockAt(bx + dx, by, bz + dz);
            Block cima = w.getBlockAt(bx + dx, by + 1, bz + dz);
            if (dx == 1 && dz == 1) {
               solo.setType(Material.WATER, false);
               cima.setType(alcapao, false);
               if (cima.getBlockData() instanceof TrapDoor td) {
                  td.setHalf(Half.BOTTOM);
                  td.setOpen(false);
                  cima.setBlockData(td, false);
               }
            } else {
               solo.setType(Material.FARMLAND, false);
               cima.setType(cultivo, false);
            }
         }
      }

      Block poste = w.getBlockAt(bx - 1, by + 1, bz - 1);
      if (livreAcima(poste.getType()) && w.getBlockAt(bx - 1, by, bz - 1).getType().isSolid()) {
         poste.setType(cerca, false);
         Block topo = poste.getRelative(BlockFace.UP);
         if (topo.getType().isAir()) {
            topo.setType(Material.TORCH, false);
         }
      }

      w.playSound(origem, Sound.ITEM_HOE_TILL, 0.8F, 1.0F);
      w.spawnParticle(Particle.HAPPY_VILLAGER, origem.clone().add(1.5, 1.3, 1.5), 10, 0.8, 0.3, 0.8);
   }

   private void montarHortaMarinha(Location origem) {
      World w = origem.getWorld();
      int bx = origem.getBlockX();
      int by = origem.getBlockY();
      int bz = origem.getBlockZ();

      for (int dx = 0; dx < 3; dx++) {
         for (int dz = 0; dz < 3; dz++) {
            if (dx == 1 && dz == 1) {
               w.getBlockAt(bx + dx, by, bz + dz).setType(Material.SEA_LANTERN, false);
            } else {
               w.getBlockAt(bx + dx, by + 1, bz + dz).setType(Material.KELP, false);
            }
         }
      }

      w.playSound(origem, Sound.BLOCK_WET_GRASS_PLACE, 0.8F, 1.0F);
   }

   private void montarCurral(Dados.Reino r, Location origem, Location porta, Raca raca, EntityType animal) {
      World w = origem.getWorld();
      int bx = origem.getBlockX();
      int by = origem.getBlockY();
      int bz = origem.getBlockZ();
      Material cerca = cercaDaRaca(raca);
      Material portao = portaoDaRaca(raca);
      int dxCasa = porta.getBlockX() - (bx + 2);
      int dzCasa = porta.getBlockZ() - (bz + 2);
      int gx = 1;
      int gz = 0;
      if (Math.abs(dxCasa) >= Math.abs(dzCasa)) {
         gx = dxCasa >= 0 ? 3 : 0;
         gz = 1;
      } else {
         gx = 1;
         gz = dzCasa >= 0 ? 3 : 0;
      }

      for (int dx = 0; dx < 4; dx++) {
         for (int dz = 0; dz < 4; dz++) {
            boolean borda = dx == 0 || dx == 3 || dz == 0 || dz == 3;
            Block cima = w.getBlockAt(bx + dx, by + 1, bz + dz);
            if (borda) {
               cima.setType(dx == gx && dz == gz ? portao : cerca, true);
            } else if (!cima.getType().isAir()) {
               cima.setType(Material.AIR, false);
            }
         }
      }

      for (int i = 0; i < 2; i++) {
         Location sp = new Location(w, bx + 1.5 + i * 0.9, by + 1.05, bz + 1.8);
         w.spawnEntity(sp, animal, SpawnReason.CUSTOM, en -> {
            en.setPersistent(true);
            en.getPersistentDataContainer().set(this.kCurral, PersistentDataType.STRING, r.id);
         });
      }

      w.playSound(origem, Sound.BLOCK_WOOD_PLACE, 0.9F, 1.0F);
      w.spawnParticle(Particle.HAPPY_VILLAGER, origem.clone().add(2.0, 1.5, 2.0), 12, 0.9, 0.4, 0.9);
   }

   public int[] contarEstruturas(Dados.Reino r) {
      ConfigurationSection sec = this.y.getConfigurationSection("reinos." + r.id);
      if (sec == null) {
         return new int[]{0, 0};
      } else {
         int hortas = 0;
         int currais = 0;

         for (String k : sec.getKeys(false)) {
            if (sec.contains(k + ".horta")) {
               hortas++;
            }

            if (sec.contains(k + ".curral")) {
               currais++;
            }
         }

         return new int[]{hortas, currais};
      }
   }
}
