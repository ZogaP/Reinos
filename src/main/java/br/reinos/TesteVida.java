package br.reinos;

import br.reinos.modelo.Classe;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import br.reinos.regras.Mundo;
import br.reinos.regras.Regras;
import br.reinos.servico.Construtor;
import br.reinos.servico.Reinos;
import br.reinos.servico.Vida;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.logging.Level;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.TreeType;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.Ageable;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Cow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.IronGolem;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Villager;

public final class TesteVida {
   private final ReinosPlugin p;
   private CommandSender s;
   private int ok;
   private int falhas;
   private World w;
   private Dados.Reino vila;
   private Dados.Reino npc;
   private UUID dono;
   private final List<Chunk> tickets = new ArrayList<>();
   private final Map<UUID, Location> pos0 = new HashMap<>();
   private Dados.Reino aldeia;
   private String raid;
   private double tesouroAntes;

   public TesteVida(ReinosPlugin p) {
      this.p = p;
   }

   private void checar(String n, boolean c) {
      if (c) {
         this.ok++;
         this.s.sendMessage("  [OK] " + n);
      } else {
         this.falhas++;
         this.s.sendMessage("  [FALHOU] " + n);
      }
   }

   private void depois(long ticks, Runnable r) {
      Bukkit.getScheduler().runTaskLater(this.p, () -> {
         try {
            r.run();
         } catch (Exception var3x) {
            this.falhas++;
            this.s.sendMessage("  [ERRO] " + var3x);
            this.p.getLogger().log(Level.SEVERE, "testevida", (Throwable)var3x);
            this.limpar();
         }
      }, ticks);
   }

   public void rodar(CommandSender s) {
      this.s = s;
      s.sendMessage("=== REINOS teste de vida (mundo real) ===");
      this.w = Bukkit.getWorlds().get(0);
      Location sp = this.w.getSpawnLocation();
      int cx = sp.getBlockX() + 40;
      int cz = sp.getBlockZ() + 40;

      for (int dx = -4; dx <= 4; dx++) {
         for (int dz = -4; dz <= 4; dz++) {
            Chunk c = this.w.getChunkAt((cx >> 4) + dx, (cz >> 4) + dz);
            c.addPluginChunkTicket(this.p);
            this.tickets.add(c);
         }
      }

      this.dono = UUID.randomUUID();
      Dados.Jogador j = this.p.armazem.jogador(this.dono, "Teste_Rei");
      j.raca = Raca.ANAO;
      j.classe = Classe.GUERREIRO;
      Reinos.R r = this.p.reinos.fundar(this.dono, "Teste_Rei", "T Vila", this.w.getName(), cx, this.w.getHighestBlockYAt(cx, cz), cz);
      this.vila = this.p.armazem.reinos.get("t_vila");
      this.checar("Reino de teste fundado no mundo (" + r.msg() + ")", r.ok() && this.vila != null);
      this.depois(60L, this::passo1);
   }

   private List<Villager> cidadaos() {
      return this.p.vida.entidades(this.vila, "cidadao").stream().filter(e -> e instanceof Villager).map(e -> (Villager)e).toList();
   }

   private void passo1() {
      this.p.vida.sincronizar();
      List<Villager> c = this.cidadaos();
      this.checar("Acampamento ganha 3 cidadãos andando (" + c.size() + ")", c.size() == 3);
      this.checar(
         "Nomes com profissão (ex.: " + (c.isEmpty() ? "-" : PlainTextComponentSerializer.plainText().serialize(c.get(0).customName())) + ")",
         c.stream().allMatch(v -> v.customName() != null && PlainTextComponentSerializer.plainText().serialize(v.customName()).contains("·"))
      );
      double esc = c.isEmpty() ? 0.0 : c.get(0).getAttribute(Attribute.SCALE).getValue();
      this.checar("Cidadãos têm o tamanho da raça do rei (anão: " + esc + ")", Math.abs(esc - 0.7) < 0.01);
      this.checar("Cidadãos não vendem nada (sem trocas de aldeão)", c.stream().allMatch(v -> v.getRecipeCount() == 0));
      this.p.vida.sincronizar();
      this.checar("Sincronizar de novo não duplica ninguém", this.cidadaos().size() == 3);
      int comCorpo = 0;
      int invisiveis = 0;

      for (Villager v2 : this.cidadaos()) {
         UUID u = this.p.corpos.corpoDe(v2);
         Entity corpo = u == null ? null : Bukkit.getEntity(u);
         Mannequin mq;
         if (corpo instanceof Mannequin
            && (mq = (Mannequin)corpo).getProfile().skinPatch().body() != null
            && mq.getProfile().skinPatch().body().value().startsWith("entity/raca/reinos_anao_")) {
            comCorpo++;
         }

         if (v2.isInvisible()) {
            invisiveis++;
         }
      }

      this.checar("Cada cidadão tem corpo de anão (manequim com skin da raça): " + comCorpo + "/3", comCorpo == 3);
      this.checar("O aldeão por baixo fica invisível (sem cara de villager): " + invisiveis + "/3", invisiveis == 3);

      for (Villager v2 : c) {
         this.pos0.put(v2.getUniqueId(), v2.getLocation().clone());
      }

      for (int k = 0; k < 4; k++) {
         this.depois(k * 100L, this.p.vida::passear);
      }

      this.depois(420L, this::passo2);
   }

   private void passo2() {
      int andaram = 0;
      double maior = 0.0;
      boolean dentro = true;
      Location c = this.p.vida.centro(this.vila);

      for (Villager villager : this.cidadaos()) {
         Location a = this.pos0.get(villager.getUniqueId());
         if (a != null) {
            double d = a.distance(villager.getLocation());
            maior = Math.max(maior, d);
            if (d > 1.5) {
               andaram++;
            }

            if (Math.hypot(villager.getX() - c.getX(), villager.getZ() - c.getZ()) > Regras.raioTerritorio(this.vila.nivel) + 3) {
               dentro = false;
            }
         }
      }

      int juntos = 0;

      for (Villager v : this.cidadaos()) {
         UUID u = this.p.corpos.corpoDe(v);
         Entity cp = u == null ? null : Bukkit.getEntity(u);
         if (cp != null && cp.getLocation().distance(v.getLocation()) < 0.6) {
            juntos++;
         }
      }

      this.checar("O corpo acompanha o cidadão enquanto ele anda (" + juntos + "/3)", juntos == 3);
      this.checar(
         "Cidadãos andaram pela vila em 20 s (" + andaram + " de 3; maior distância " + String.format(Locale.ROOT, "%.1f", maior) + " blocos)", andaram >= 2
      );
      this.checar("Todos continuam dentro do território", dentro);
      if (andaram < 2) {
         for (Entity e : this.p.vida.entidades(this.vila, "cidadao")) {
            this.s
               .sendMessage(
                  "    diag parado "
                     + e.getName()
                     + " em "
                     + e.getLocation().toVector().toBlockVector()
                     + " bloco "
                     + e.getLocation().getBlock().getType()
                     + "/"
                     + e.getLocation().clone().add(0.0, -1.0, 0.0).getBlock().getType()
                     + ": "
                     + this.p.trabalho.estado(e.getUniqueId())
               );
         }
      }

      Villager villagerx = this.cidadaos().get(0);
      villagerx.teleport(c.clone().add(Regras.raioTerritorio(this.vila.nivel) + 40, 0.0, 0.0).toHighestLocation().add(0.0, 1.0, 0.0));
      this.p.vida.sincronizar();
      this.depois(
         20L,
         () -> {
            this.checar(
               "Cidadão que foge para longe é trazido de volta",
               Math.hypot(villagerx.getX() - c.getX(), villagerx.getZ() - c.getZ()) <= Regras.raioTerritorio(this.vila.nivel)
            );
            this.passo3();
         }
      );
   }

   private void passo3() {
      this.vila.nivel = 3;
      this.p.vida.sincronizar();
      long guardas = this.p.vida.entidades(this.vila, "guarda").stream().filter(e -> e instanceof IronGolem).count();
      int cid = this.cidadaos().size();
      this.checar("Cidade: 10 físicos (limite da config) = " + cid + " cidadãos + " + guardas + " guarda(s)", cid + guardas == 10L && guardas >= 1L);
      this.checar(
         "Cidade tem minerador e ferreiro andando",
         this.cidadaos().stream().anyMatch(v -> this.nome(v).contains("Minerador"))
            && this.cidadaos().stream().anyMatch(v -> this.nome(v).contains("Ferreiro"))
      );
      this.npc = this.p
         .diplomacia
         .criarNpc(
            "T Barbaros",
            Raca.ORC,
            Mundo.Personalidade.BARBARO,
            this.w.getName(),
            this.vila.x + 120,
            this.w.getHighestBlockYAt(this.vila.x + 120, this.vila.z),
            this.vila.z
         );

      for (int dx = -2; dx <= 2; dx++) {
         for (int dz = -2; dz <= 2; dz++) {
            Chunk ch = this.w.getChunkAt((this.npc.x >> 4) + dx, (this.npc.z >> 4) + dz);
            ch.addPluginChunkTicket(this.p);
            this.tickets.add(ch);
         }
      }

      this.depois(
         20L,
         () -> {
            this.p.vida.sincronizar();
            List<Entity> reis = this.p.vida.entidades(this.npc, "rei");
            Villager v;
            Entity patt0$temp;
            this.checar(
               "Reino NPC tem um rei clicável parado no centro (" + (reis.isEmpty() ? "-" : this.nome(reis.get(0))) + ")",
               reis.size() == 1 && (patt0$temp = reis.get(0)) instanceof Villager && !(v = (Villager)patt0$temp).hasAI() && v.isInvulnerable()
            );
            this.checar("Reino NPC também tem cidadãos andando", this.p.vida.entidades(this.npc, "cidadao").size() == 3);
            this.checar("Bárbaros nasceram em guerra com o reino de teste", this.p.armazem.relacao(this.npc.id, this.vila.id) == Mundo.Relacao.GUERRA);
            this.passoAldeia();
         }
      );
   }

   private String nome(Entity e) {
      return e.customName() == null ? "" : PlainTextComponentSerializer.plainText().serialize(e.customName());
   }

   private int contar(Dados.Reino r, int raio, Predicate<Block> f) {
      int n = 0;

      for (int x = r.x - raio; x <= r.x + raio; x++) {
         for (int z = r.z - raio; z <= r.z + raio; z++) {
            for (int y = r.y - 10; y <= r.y + 14; y++) {
               if (f.test(this.w.getBlockAt(x, y, z))) {
                  n++;
               }
            }
         }
      }

      return n;
   }

   private void passoAldeia() {
      int ax = this.vila.x - 160;
      int az = this.vila.z;
      this.aldeia = this.p
         .diplomacia
         .criarNpc(
            "T Aldeia",
            Raca.ANAO,
            Mundo.Personalidade.MERCADOR,
            this.w.getName(),
            ax,
            this.w.getHighestBlockYAt(ax, az, HeightMap.MOTION_BLOCKING_NO_LEAVES),
            az
         );
      this.aldeia.aldeiaReal = false;

      for (int dx = -3; dx <= 3; dx++) {
         for (int dz = -3; dz <= 3; dz++) {
            Chunk ch = this.w.getChunkAt((ax >> 4) + dx, (az >> 4) + dz);
            ch.addPluginChunkTicket(this.p);
            this.tickets.add(ch);
         }
      }

      long t0 = System.currentTimeMillis();
      this.p
         .construtor
         .construir(
            this.aldeia,
            () -> {
               this.s.sendMessage("  (obra concluída em " + (System.currentTimeMillis() - t0) + " ms)");
               this.checar(
                  "Acampamento anão usa assento de pedra, sem palácio de ouro",
                  this.w.getBlockAt(this.aldeia.x, this.aldeia.y + 1, this.aldeia.z - 3).getType() == Material.DEEPSLATE_BRICK_STAIRS
                     && this.contar(this.aldeia, 30, b -> b.getType() == Material.GOLD_BLOCK) == 0
               );
               int camas = this.contar(this.aldeia, 30, b -> b.getType() == Material.WHITE_BED) / 2;
               this.checar("Acampamento NPC tem " + camas + " casas com cama (esperado " + Construtor.casasPara(1) + ")", camas == Construtor.casasPara(1));
               int fazenda = this.contar(this.aldeia, 30, b -> b.getType() == Material.FARMLAND);
               this.checar("Fazenda com " + fazenda + " blocos de terra arada", fazenda >= 20);
               this.checar("Acampamento não recebe pedreira industrial", this.aldeia.pedreira == null);
               this.checar(
                  "Abrigos anões usam pedra e têm cobertura baixa",
                  this.contar(this.aldeia, 30, b -> b.getType() == Material.DEEPSLATE_BRICKS) > 30
                     && this.w.getBlockAt(this.aldeia.x - 9, this.aldeia.y + 4, this.aldeia.z - 7).getType() == Material.POLISHED_TUFF
               );
               int estantes = this.contar(this.aldeia, 30, b -> b.getType() == Material.BOOKSHELF);
               int baus = this.contar(this.aldeia, 30, b -> b.getType() == Material.CHEST);
               this.checar("Interior mobiliado: " + estantes + " estantes e " + baus + " baús (palácio e casas)", estantes >= 3 && baus >= 3);
               this.checar("Acampamento ainda não tem forja completa", this.contar(this.aldeia, 16, b -> b.getType() == Material.ANVIL) == 0);
               this.depois(
                  40L,
                  () -> {
                     this.p.vida.sincronizar();
                     List<Entity> rei = this.p.vida.entidades(this.aldeia, "rei");
                     if (rei.isEmpty()) {
                        for (Entity e : this.w.getNearbyEntities(this.p.vida.centro(this.aldeia), 20.0, 30.0, 20.0)) {
                           this.s
                              .sendMessage(
                                 "    diag: "
                                    + e.getType()
                                    + " "
                                    + e.getName()
                                    + " "
                                    + e.getLocation().toVector()
                                    + " reino="
                                    + this.p.vida.reinoDe(e)
                                    + " papel="
                                    + this.p.vida.papel(e)
                              );
                        }
                     }

                     if (rei.isEmpty()) {
                        this.s
                           .sendMessage(
                              "    diag: carregado="
                                 + this.w.isChunkLoaded(this.aldeia.x >> 4, this.aldeia.z >> 4)
                                 + " npc="
                                 + this.aldeia.npc
                                 + " id="
                                 + this.aldeia.id
                                 + " reinos="
                                 + this.p.armazem.reinos.containsKey(this.aldeia.id)
                           );
                     }

                     this.checar(
                        "O rei aparece dentro do palácio ("
                           + rei.size()
                           + " rei, y="
                           + (rei.isEmpty() ? "-" : rei.get(0).getLocation().getBlockY())
                           + ", chão="
                           + this.aldeia.y
                           + ")",
                        rei.size() == 1 && Math.abs(rei.get(0).getLocation().getBlockY() - (this.aldeia.y + 1)) <= 1
                     );
                     this.aldeia.nivel = 3;
                     this.p.construtor.construir(this.aldeia, () -> {
                        int camas3 = this.contar(this.aldeia, 30, b -> b.getType() == Material.WHITE_BED) / 2;
                        this.checar("Ao virar Cidade a aldeia ganha casas novas (" + camas + " → " + camas3 + ")", camas3 == Construtor.casasPara(3));
                        this.passoTrabalho();
                     });
                  }
               );
            }
         );
   }

   private Location rel(int dx, int dz) {
      int x = this.vila.x + dx;
      int z = this.vila.z + dz;
      return new Location(this.w, x, this.w.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES), z);
   }

   private void passoTrabalho() {
      this.w.setTime(3000L);
      this.p.trabalho.feito.remove(this.vila.id);
      int raioT = Regras.raioTerritorio(this.vila.nivel) + 20;

      for (int x = this.vila.x - raioT; x <= this.vila.x + raioT; x++) {
         for (int z = this.vila.z - raioT; z <= this.vila.z + raioT; z++) {
            for (int yOriginal = this.vila.y - 4; yOriginal <= this.vila.y + 30; yOriginal++) {
               Block b = this.w.getBlockAt(x, yOriginal, z);
               if (Tag.LOGS.isTagged(b.getType()) || Tag.LEAVES.isTagged(b.getType())) {
                  b.setType(Material.AIR, false);
               }
            }
         }
      }

      for (int var24 = this.vila.x - 16; var24 <= this.vila.x + 16; var24++) {
         for (int z = this.vila.z - 16; z <= this.vila.z + 16; z++) {
            for (int yOriginalx = this.vila.y - 3; yOriginalx < this.vila.y; yOriginalx++) {
               this.w.getBlockAt(var24, yOriginalx, z).setType(Material.DIRT, false);
            }

            this.w.getBlockAt(var24, this.vila.y, z).setType(Material.GRASS_BLOCK, false);

            for (int var21 = this.vila.y + 1; var21 <= this.vila.y + 20; var21++) {
               Block b = this.w.getBlockAt(var24, var21, z);
               if (!b.getType().isAir()) {
                  b.setType(Material.AIR, false);
               }
            }
         }
      }

      for (Entity e : this.w.getNearbyEntities(new Location(this.w, this.vila.x, this.vila.y, this.vila.z), 17.0, 24.0, 17.0)) {
         if (e.getLocation().getY() < this.vila.y + 1) {
            e.teleport(e.getLocation().clone().add(0.0, this.vila.y + 1 - e.getLocation().getY(), 0.0));
         }
      }

      Location ta = this.rel(9, 9);
      ta.getBlock().setType(Material.GRASS_BLOCK);

      for (int y2 = 1; y2 <= 8; y2++) {
         ta.clone().add(0.0, y2, 0.0).getBlock().setType(Material.AIR);
      }

      boolean arv = this.w.generateTree(ta.clone().add(0.0, 1.0, 0.0), TreeType.TREE);
      if (!arv) {
         arv = this.w.generateTree(ta.clone().add(0.0, 1.0, 0.0), TreeType.BIRCH);
      }

      if (!arv) {
         ta.getBlock().setType(Material.DIRT, false);

         for (int yOriginalx = 1; yOriginalx <= 5; yOriginalx++) {
            ta.clone().add(0.0, yOriginalx, 0.0).getBlock().setType(Material.OAK_LOG, false);
         }

         Leaves lf = (Leaves)Material.OAK_LEAVES.createBlockData();
         lf.setPersistent(false);
         lf.setDistance(1);

         for (int dx = -2; dx <= 2; dx++) {
            for (int dzOriginal = -2; dzOriginal <= 2; dzOriginal++) {
               for (int y3 = 4; y3 <= 7; y3++) {
                  Block b2;
                  if (Math.abs(dx) + Math.abs(dzOriginal) <= (y3 >= 6 ? 1 : 3) && (b2 = ta.clone().add(dx, y3, dzOriginal).getBlock()).getType().isAir()) {
                     b2.setBlockData(lf, false);
                  }
               }
            }
         }

         arv = true;
      }

      this.checar("Árvore natural plantada para o lenhador", arv);
      Block achada = null;

      for (int k = 0; k < 60 && achada == null; k++) {
         achada = this.p.trabalho.arvoreNatural(this.vila, ta);
      }

      if (achada == null) {
         for (int dx = -2; dx <= 2; dx++) {
            for (int dzOriginal = -2; dzOriginal <= 2; dzOriginal++) {
               Block tp = this.w.getHighestBlockAt(ta.getBlockX() + dx, ta.getBlockZ() + dzOriginal);
               if (dx == 0 || dzOriginal == 0) {
                  this.s.sendMessage("    diag topo " + dx + "," + dzOriginal + ": " + tp.getBlockData().getAsString() + " yOriginal=" + tp.getY());
               }
            }
         }

         for (int y4 = 0; y4 <= 8; y4++) {
            this.s.sendMessage("    diag col yOriginal+" + y4 + ": " + ta.clone().add(0.0, y4, 0.0).getBlock().getType());
         }
      }

      this.checar("O lenhador reconhece a árvore como natural", achada != null);
      Location pa = this.rel(-9, -9);

      for (int y5 = 1; y5 <= 4; y5++) {
         Block b3 = pa.clone().add(0.0, y5, 0.0).getBlock();
         b3.setType(Material.OAK_LOG);
         this.p.trabalho.marcarColocado(b3);
      }

      Leaves folha = (Leaves)Material.OAK_LEAVES.createBlockData();
      folha.setPersistent(true);
      pa.clone().add(0.0, 5.0, 0.0).getBlock().setBlockData(folha);
      Location fa = this.rel(6, -7);

      for (int dx = 0; dx < 3; dx++) {
         for (int dz2 = 0; dz2 < 3; dz2++) {
            Block b4 = fa.clone().add(dx, 0.0, dz2).getBlock();
            if (dx == 1 && dz2 == 1) {
               b4.setType(Material.WATER, false);
               b4.getRelative(BlockFace.UP).setType(Material.AIR, false);
            } else {
               b4.getRelative(BlockFace.DOWN).setType(Material.DIRT, false);
               b4.setType(Material.FARMLAND, false);

               for (int k = 2; k <= 4; k++) {
                  b4.getRelative(0, k, 0).setType(Material.AIR, false);
               }

               Ageable ag = (Ageable)Material.WHEAT.createBlockData();
               ag.setAge(7);
               b4.getRelative(BlockFace.UP).setBlockData(ag, false);
            }
         }
      }

      for (int k = 0; k < 7; k++) {
         this.w.spawn(this.rel(-3 + k, 6).add(0.5, 1.0, 0.5), Cow.class);
      }

      Location qa = this.rel(-14, 5);

      for (int dx = 0; dx < 7; dx++) {
         for (int dz3 = 0; dz3 < 7; dz3++) {
            for (int dy = -2; dy <= 0; dy++) {
               qa.clone().add(dx, dy, dz3).getBlock().setType(Material.STONE);
            }
         }
      }

      this.vila.pedreira = qa.getBlockX() + "," + qa.getBlockY() + "," + qa.getBlockZ();
      this.vila.pedreiraFundo = qa.getBlockY() - 2;
      Location troncoArv = ta.clone();
      long inicio = System.currentTimeMillis();
      int[] ciclos = new int[]{0};
      Bukkit.getScheduler()
         .runTaskTimer(
            this.p,
            tarefa -> {
               ciclos[0]++;
               Map<String, Integer> f = this.p.trabalho.feito.getOrDefault(this.vila.id, Map.of());
               int tr = 0;
               int mad = 0;

               for (int dx2 = -2; dx2 <= 2; dx2++) {
                  for (int dz = -2; dz <= 2; dz++) {
                     for (int dyxx = 1; dyxx <= 9; dyxx++) {
                        if (Tag.LOGS.isTagged(troncoArv.clone().add(dx2, dyxx, dz).getBlock().getType())) {
                           tr++;
                        }
                     }
                  }
               }

               for (int dx3 = 0; dx3 < 3; dx3++) {
                  for (int dz = 0; dz < 3; dz++) {
                     BlockData patt0$temp = fa.clone().add(dx3, 1.0, dz).getBlock().getBlockData();
                     Ageable ag;
                     if (patt0$temp instanceof Ageable && (ag = (Ageable)patt0$temp).getAge() == 7) {
                        mad++;
                     }
                  }
               }

               boolean pronto = tr == 0 && mad == 0 && f.getOrDefault("pedra", 0) > 3 && f.getOrDefault("couro", 0) > 0;
               if (pronto || ciclos[0] >= 48) {
                  tarefa.cancel();
                  this.s.sendMessage("  (trabalho observado por " + (System.currentTimeMillis() - inicio) / 1000L + " s: " + f + ")");
                  int troncos = 0;

                  for (int dx4 = -2; dx4 <= 2; dx4++) {
                     for (int dzx = -2; dzx <= 2; dzx++) {
                        for (int dyx = 1; dyx <= 9; dyx++) {
                           if (Tag.LOGS.isTagged(troncoArv.clone().add(dx4, dyx, dzx).getBlock().getType())) {
                              troncos++;
                           }
                        }
                     }
                  }

                  this.checar(
                     "Lenhador derrubou a árvore natural (+" + f.getOrDefault("madeira", 0) + " madeira; troncos restantes " + troncos + ")",
                     f.getOrDefault("madeira", 0) > 0 && troncos == 0
                  );
                  if (troncos > 0) {
                     for (Entity ex : this.p.vida.entidades(this.vila, "cidadao")) {
                        if (ex.getName().contains("Lenhador")
                           || ex.customName() != null && PlainTextComponentSerializer.plainText().serialize(ex.customName()).contains("Lenhador")) {
                           this.s
                              .sendMessage(
                                 "    diag lenhador em "
                                    + ex.getLocation().toVector().toBlockVector()
                                    + " (dist árvore "
                                    + Math.round(ex.getLocation().distance(troncoArv))
                                    + "): "
                                    + this.p.trabalho.estado(ex.getUniqueId())
                                    + "; árvore em "
                                    + troncoArv.toVector().toBlockVector()
                              );
                        }
                     }
                  }

                  this.checar("Lenhador replantou uma muda", Tag.SAPLINGS.isTagged(troncoArv.clone().add(0.0, 1.0, 0.0).getBlock().getType()));
                  int pilar = 0;

                  for (int y = 1; y <= 4; y++) {
                     if (pa.clone().add(0.0, y, 0.0).getBlock().getType() == Material.OAK_LOG) {
                        pilar++;
                     }
                  }

                  this.checar("Pilar de troncos construído por jogador ficou intacto (" + pilar + "/4)", pilar == 4);
                  int maduros = 0;
                  int replantados = 0;

                  for (int dx = 0; dx < 3; dx++) {
                     for (int dzx = 0; dzx < 3; dzx++) {
                        Block t = fa.clone().add(dx, 1.0, dzx).getBlock();
                        if (t.getBlockData() instanceof Ageable ag) {
                           if (ag.getAge() == 7) {
                              maduros++;
                           } else {
                              replantados++;
                           }
                        }
                     }
                  }

                  if (maduros > 0) {
                     for (Entity ex : this.p.vida.entidades(this.vila, "cidadao")) {
                        String n = ex.customName() == null ? "" : PlainTextComponentSerializer.plainText().serialize(ex.customName());
                        if (n.contains("Fazendeiro") || n.contains("Coletor")) {
                           this.s
                              .sendMessage(
                                 "    diag " + n + " em " + ex.getLocation().toVector().toBlockVector() + ": " + this.p.trabalho.estado(ex.getUniqueId())
                              );
                        }
                     }

                     for (int var24x = 0; var24x < 3; var24x++) {
                        for (int dzxx = 0; dzxx < 3; dzxx++) {
                           Block t = fa.clone().add(var24x, 1.0, dzxx).getBlock();
                           this.s
                              .sendMessage(
                                 "    diag trigo "
                                    + t.getLocation().toVector().toBlockVector()
                                    + " "
                                    + t.getBlockData().getAsString()
                                    + " sobre "
                                    + t.getRelative(0, -1, 0).getType()
                              );
                        }
                     }
                  }

                  this.checar(
                     "Fazendeiro/coletor colheu o trigo maduro e replantou (" + replantados + " replantados, " + maduros + " ainda maduros)",
                     maduros == 0 && replantados >= 6
                  );
                  int vacas = this.contarVacas();
                  if (vacas >= 7) {
                     for (Entity exx : this.p.vida.entidades(this.vila, "cidadao")) {
                        if (exx.customName() != null && PlainTextComponentSerializer.plainText().serialize(exx.customName()).contains("Caçador")) {
                           this.s
                              .sendMessage(
                                 "    diag caçador em "
                                    + exx.getLocation().toVector().toBlockVector()
                                    + ": "
                                    + this.p.trabalho.estado(exx.getUniqueId())
                                    + "; vacas perto do centro: "
                                    + vacas
                              );
                        }
                     }
                  }

                  this.checar(
                     "Caçador caçou dentro do território e deixou o rebanho (+"
                        + f.getOrDefault("couro", 0)
                        + " couro; "
                        + vacas
                        + " vacas por perto, mínimo 4)",
                     f.getOrDefault("couro", 0) > 0 && vacas >= 4
                  );
                  if (f.getOrDefault("pedra", 0) <= 3) {
                     for (Entity exxx : this.p.vida.entidades(this.vila, "cidadao")) {
                        if (exxx.customName() != null && PlainTextComponentSerializer.plainText().serialize(exxx.customName()).contains("Minerador")) {
                           this.s
                              .sendMessage(
                                 "    diag minerador em "
                                    + exxx.getLocation().toVector().toBlockVector()
                                    + ": "
                                    + this.p.trabalho.estado(exxx.getUniqueId())
                                    + "; pedreira "
                                    + this.vila.pedreira
                                    + " fundo "
                                    + this.vila.pedreiraFundo
                              );
                        }
                     }
                  }

                  this.checar("Minerador cavou a pedreira marcada (+" + f.getOrDefault("pedra", 0) + " pedra)", f.getOrDefault("pedra", 0) > 3);
                  this.checar("Tudo que fizeram entrou no estoque do reino", this.vila.estoque.getOrDefault("madeira", 0) >= f.getOrDefault("madeira", 0));
                  this.passo4();
               }
            },
            100L,
            100L
         );
   }

   private int contarVacas() {
      Location c = this.p.vida.centro(this.vila);
      return (int)this.w.getNearbyEntities(c, 40.0, 20.0, 40.0).stream().filter(e -> e instanceof Cow && !e.isDead()).count();
   }

   private void passo4() {
      this.tesouroAntes = this.vila.tesouro;
      this.raid = this.p.vida.iniciarRaid(this.npc, this.vila);
      Vida.Raid r = this.p.vida.raids.get(this.raid);
      this.checar("Raid começa com " + Mundo.tamanhoRaid(this.npc.nivel) + " saqueadores", r != null && r.mobs.size() == Mundo.tamanhoRaid(this.npc.nivel));
      Location c = this.p.vida.centro(this.vila);
      HashMap<UUID, Double> dist0 = new HashMap<>();

      for (UUID u : r.mobs) {
         if (Bukkit.getEntity(u) != null) {
            dist0.put(u, Bukkit.getEntity(u).getLocation().distance(c));
         }
      }

      this.depois(
         200L,
         () -> {
            int aproximaram = 0;
            int lutando = 0;

            for (UUID uxx : r.mobs) {
               Entity e = Bukkit.getEntity(uxx);
               if (e != null && dist0.containsKey(uxx) && e.getLocation().distance(c) < dist0.get(uxx) - 2.0) {
                  aproximaram++;
               }

               Mob m;
               if (e instanceof Mob && (m = (Mob)e).getTarget() != null) {
                  lutando++;
               }
            }

            int vivos = r.mobs.size();
            this.checar(
               "Saqueadores avançam para o centro ou atacam alguém do reino (" + aproximaram + " avançaram, " + lutando + " lutando, de " + vivos + ")",
               vivos == 0 || aproximaram + lutando >= 1
            );

            for (UUID ux : new ArrayList<>(r.mobs)) {
               if (Bukkit.getEntity(ux) instanceof LivingEntity le) {
                  le.damage(1000.0);
               }
            }

            this.depois(
               5L,
               () -> {
                  this.p.vida.conferirRaids();
                  this.checar(
                     "Raid repelida: termina e paga o prêmio ao tesouro (+" + String.format(Locale.ROOT, "%.0f", this.vila.tesouro - this.tesouroAntes) + ")",
                     !this.p.vida.raids.containsKey(this.raid) && this.vila.tesouro > this.tesouroAntes
                  );
                  this.checar("Cidadãos continuam vivos depois da raid (" + this.cidadaos().size() + ")", this.cidadaos().size() >= 5);
                  this.limpar();
               }
            );
         }
      );
   }

   private void limpar() {
      for (Dados.Reino r : new Dados.Reino[]{this.vila, this.npc, this.aldeia}) {
         if (r != null) {
            for (Entity e : this.p.vida.entidades(r, null)) {
               e.remove();
            }

            this.p.armazem.reinos.remove(r.id);
         }
      }

      this.p.armazem.tratados.keySet().removeIf(k -> k.contains("t_vila") || k.contains("t_barbaros") || k.contains("t_aldeia"));
      Location cv = this.vila == null ? null : new Location(this.w, this.vila.x, this.vila.y, this.vila.z);
      if (cv != null) {
         for (Entity e : this.w.getNearbyEntities(cv, 40.0, 20.0, 40.0)) {
            if (e instanceof Cow) {
               e.remove();
            }
         }
      }

      this.p.armazem.jogadores.remove(this.dono);

      for (Chunk c : this.tickets) {
         c.removePluginChunkTicket(this.p);
      }

      this.p.armazem.salvar();
      this.s.sendMessage("=== Resultado do teste de vida: " + this.ok + " ok, " + this.falhas + " falhas ===");
   }
}
