/*
 * Decompiled with CFR 0.152.
 */
package br.reinos;

import br.reinos.ReinosPlugin;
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
import org.bukkit.plugin.Plugin;

public final class TesteVida {
    private final ReinosPlugin p;
    private CommandSender s;
    private int ok;
    private int falhas;
    private World w;
    private Dados.Reino vila;
    private Dados.Reino npc;
    private UUID dono;
    private final List<Chunk> tickets = new ArrayList<Chunk>();
    private final Map<UUID, Location> pos0 = new HashMap<UUID, Location>();
    private Dados.Reino aldeia;
    private String raid;
    private double tesouroAntes;

    public TesteVida(ReinosPlugin p) {
        this.p = p;
    }

    private void checar(String n, boolean c) {
        if (c) {
            ++this.ok;
            this.s.sendMessage("  [OK] " + n);
        } else {
            ++this.falhas;
            this.s.sendMessage("  [FALHOU] " + n);
        }
    }

    private void depois(long ticks, Runnable r) {
        Bukkit.getScheduler().runTaskLater((Plugin)this.p, () -> {
            try {
                r.run();
            }
            catch (Exception e) {
                ++this.falhas;
                this.s.sendMessage("  [ERRO] " + String.valueOf(e));
                this.p.getLogger().log(Level.SEVERE, "testevida", e);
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
        for (int dx = -4; dx <= 4; ++dx) {
            for (int dz = -4; dz <= 4; ++dz) {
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
        this.checar("Acampamento ganha 3 cidad\u00e3os andando (" + c.size() + ")", c.size() == 3);
        this.checar("Nomes com profiss\u00e3o (ex.: " + (c.isEmpty() ? "-" : PlainTextComponentSerializer.plainText().serialize(c.get(0).customName())) + ")", c.stream().allMatch(v -> v.customName() != null && PlainTextComponentSerializer.plainText().serialize(v.customName()).contains("\u00b7")));
        double esc = c.isEmpty() ? 0.0 : c.get(0).getAttribute(Attribute.SCALE).getValue();
        this.checar("Cidad\u00e3os t\u00eam o tamanho da ra\u00e7a do rei (an\u00e3o: " + esc + ")", Math.abs(esc - 0.7) < 0.01);
        this.checar("Cidad\u00e3os n\u00e3o vendem nada (sem trocas de alde\u00e3o)", c.stream().allMatch(v -> v.getRecipeCount() == 0));
        this.p.vida.sincronizar();
        this.checar("Sincronizar de novo n\u00e3o duplica ningu\u00e9m", this.cidadaos().size() == 3);
        int comCorpo = 0;
        int invisiveis = 0;
        for (Villager v2 : this.cidadaos()) {
            Mannequin mq;
            Entity corpo;
            UUID u = this.p.corpos.corpoDe(v2);
            Entity entity = corpo = u == null ? null : Bukkit.getEntity(u);
            if (corpo instanceof Mannequin && (mq = (Mannequin)corpo).getProfile().skinPatch().body() != null && mq.getProfile().skinPatch().body().value().startsWith("entity/raca/reinos_anao_")) {
                ++comCorpo;
            }
            if (!v2.isInvisible()) continue;
            ++invisiveis;
        }
        this.checar("Cada cidad\u00e3o tem corpo de an\u00e3o (manequim com skin da ra\u00e7a): " + comCorpo + "/3", comCorpo == 3);
        this.checar("O alde\u00e3o por baixo fica invis\u00edvel (sem cara de villager): " + invisiveis + "/3", invisiveis == 3);
        for (Villager v2 : c) {
            this.pos0.put(v2.getUniqueId(), v2.getLocation().clone());
        }
        for (int k = 0; k < 4; ++k) {
            this.depois((long)k * 100L, this.p.vida::passear);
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
            if (a == null) continue;
            double d = a.distance(villager.getLocation());
            maior = Math.max(maior, d);
            if (d > 1.5) {
                ++andaram;
            }
            if (!(Math.hypot(villager.getX() - c.getX(), villager.getZ() - c.getZ()) > (double)(Regras.raioTerritorio(this.vila.nivel) + 3))) continue;
            dentro = false;
        }
        int juntos = 0;
        for (Villager v : this.cidadaos()) {
            UUID u = this.p.corpos.corpoDe(v);
            Entity cp = u == null ? null : Bukkit.getEntity(u);
            if (cp == null || !(cp.getLocation().distance(v.getLocation()) < 0.6)) continue;
            ++juntos;
        }
        this.checar("O corpo acompanha o cidad\u00e3o enquanto ele anda (" + juntos + "/3)", juntos == 3);
        this.checar("Cidad\u00e3os andaram pela vila em 20 s (" + andaram + " de 3; maior dist\u00e2ncia " + String.format(Locale.ROOT, "%.1f", maior) + " blocos)", andaram >= 2);
        this.checar("Todos continuam dentro do territ\u00f3rio", dentro);
        if (andaram < 2) {
            for (Entity e : this.p.vida.entidades(this.vila, "cidadao")) {
                this.s.sendMessage("    diag parado " + e.getName() + " em " + String.valueOf(e.getLocation().toVector().toBlockVector()) + " bloco " + String.valueOf(e.getLocation().getBlock().getType()) + "/" + String.valueOf(e.getLocation().clone().add(0.0, -1.0, 0.0).getBlock().getType()) + ": " + this.p.trabalho.estado(e.getUniqueId()));
            }
        }
        Villager villager = this.cidadaos().get(0);
        villager.teleport(c.clone().add(Regras.raioTerritorio(this.vila.nivel) + 40, 0.0, 0.0).toHighestLocation().add(0.0, 1.0, 0.0));
        this.p.vida.sincronizar();
        this.depois(20L, () -> {
            this.checar("Cidad\u00e3o que foge para longe \u00e9 trazido de volta", Math.hypot(villager.getX() - c.getX(), villager.getZ() - c.getZ()) <= (double)Regras.raioTerritorio(this.vila.nivel));
            this.passo3();
        });
    }

    private void passo3() {
        this.vila.nivel = 3;
        this.p.vida.sincronizar();
        long guardas = this.p.vida.entidades(this.vila, "guarda").stream().filter(e -> e instanceof IronGolem).count();
        int cid = this.cidadaos().size();
        this.checar("Cidade: 10 f\u00edsicos (limite da config) = " + cid + " cidad\u00e3os + " + guardas + " guarda(s)", (long)cid + guardas == 10L && guardas >= 1L);
        this.checar("Cidade tem minerador e ferreiro andando", this.cidadaos().stream().anyMatch(v -> this.nome((Entity)v).contains("Minerador")) && this.cidadaos().stream().anyMatch(v -> this.nome((Entity)v).contains("Ferreiro")));
        this.npc = this.p.diplomacia.criarNpc("T Barbaros", Raca.ORC, Mundo.Personalidade.BARBARO, this.w.getName(), this.vila.x + 120, this.w.getHighestBlockYAt(this.vila.x + 120, this.vila.z), this.vila.z);
        for (int dx = -2; dx <= 2; ++dx) {
            for (int dz = -2; dz <= 2; ++dz) {
                Chunk ch = this.w.getChunkAt((this.npc.x >> 4) + dx, (this.npc.z >> 4) + dz);
                ch.addPluginChunkTicket(this.p);
                this.tickets.add(ch);
            }
        }
        this.depois(20L, () -> {
            Villager v;
            Entity patt0$temp;
            this.p.vida.sincronizar();
            List<Entity> reis = this.p.vida.entidades(this.npc, "rei");
            this.checar("Reino NPC tem um rei clic\u00e1vel parado no centro (" + (reis.isEmpty() ? "-" : this.nome(reis.get(0))) + ")", reis.size() == 1 && (patt0$temp = reis.get(0)) instanceof Villager && !(v = (Villager)patt0$temp).hasAI() && v.isInvulnerable());
            this.checar("Reino NPC tamb\u00e9m tem cidad\u00e3os andando", this.p.vida.entidades(this.npc, "cidadao").size() == 3);
            this.checar("B\u00e1rbaros nasceram em guerra com o reino de teste", this.p.armazem.relacao(this.npc.id, this.vila.id) == Mundo.Relacao.GUERRA);
            this.passoAldeia();
        });
    }

    private String nome(Entity e) {
        return e.customName() == null ? "" : PlainTextComponentSerializer.plainText().serialize(e.customName());
    }

    private int contar(Dados.Reino r, int raio, Predicate<Block> f) {
        int n = 0;
        for (int x = r.x - raio; x <= r.x + raio; ++x) {
            for (int z = r.z - raio; z <= r.z + raio; ++z) {
                for (int y = r.y - 10; y <= r.y + 14; ++y) {
                    if (!f.test(this.w.getBlockAt(x, y, z))) continue;
                    ++n;
                }
            }
        }
        return n;
    }

    private void passoAldeia() {
        int ax = this.vila.x - 160;
        int az = this.vila.z;
        this.aldeia = this.p.diplomacia.criarNpc("T Aldeia", Raca.ANAO, Mundo.Personalidade.MERCADOR, this.w.getName(), ax, this.w.getHighestBlockYAt(ax, az, HeightMap.MOTION_BLOCKING_NO_LEAVES), az);
        this.aldeia.aldeiaReal = false;
        for (int dx = -3; dx <= 3; ++dx) {
            for (int dz = -3; dz <= 3; ++dz) {
                Chunk ch = this.w.getChunkAt((ax >> 4) + dx, (az >> 4) + dz);
                ch.addPluginChunkTicket(this.p);
                this.tickets.add(ch);
            }
        }
        long t0 = System.currentTimeMillis();
        this.p.construtor.construir(this.aldeia, () -> {
            this.s.sendMessage("  (obra conclu\u00edda em " + (System.currentTimeMillis() - t0) + " ms)");
            this.checar("Acampamento anão usa assento de pedra, sem palácio de ouro", this.w.getBlockAt(this.aldeia.x, this.aldeia.y + 1, this.aldeia.z - 3).getType() == Material.DEEPSLATE_BRICK_STAIRS && this.contar(this.aldeia, 30, b -> b.getType() == Material.GOLD_BLOCK) == 0);
            int camas = this.contar(this.aldeia, 30, b -> b.getType() == Material.WHITE_BED) / 2;
            this.checar("Acampamento NPC tem " + camas + " casas com cama (esperado " + Construtor.casasPara(1) + ")", camas == Construtor.casasPara(1));
            int fazenda = this.contar(this.aldeia, 30, b -> b.getType() == Material.FARMLAND);
            this.checar("Fazenda com " + fazenda + " blocos de terra arada", fazenda >= 20);
            this.checar("Acampamento não recebe pedreira industrial", this.aldeia.pedreira == null);
            this.checar("Abrigos anões usam pedra e têm cobertura baixa", this.contar(this.aldeia, 30, b -> b.getType() == Material.DEEPSLATE_BRICKS) > 30 && this.w.getBlockAt(this.aldeia.x - 9, this.aldeia.y + 4, this.aldeia.z - 7).getType() == Material.POLISHED_TUFF);
            int estantes = this.contar(this.aldeia, 30, b -> b.getType() == Material.BOOKSHELF);
            int baus = this.contar(this.aldeia, 30, b -> b.getType() == Material.CHEST);
            this.checar("Interior mobiliado: " + estantes + " estantes e " + baus + " ba\u00fas (pal\u00e1cio e casas)", estantes >= 3 && baus >= 3);
            this.checar("Acampamento ainda não tem forja completa", this.contar(this.aldeia, 16, b -> b.getType() == Material.ANVIL) == 0);
            this.depois(40L, () -> {
                this.p.vida.sincronizar();
                List<Entity> rei = this.p.vida.entidades(this.aldeia, "rei");
                if (rei.isEmpty()) {
                    for (Entity e : this.w.getNearbyEntities(this.p.vida.centro(this.aldeia), 20.0, 30.0, 20.0)) {
                        this.s.sendMessage("    diag: " + String.valueOf(e.getType()) + " " + e.getName() + " " + String.valueOf(e.getLocation().toVector()) + " reino=" + this.p.vida.reinoDe(e) + " papel=" + this.p.vida.papel(e));
                    }
                }
                if (rei.isEmpty()) {
                    this.s.sendMessage("    diag: carregado=" + this.w.isChunkLoaded(this.aldeia.x >> 4, this.aldeia.z >> 4) + " npc=" + this.aldeia.npc + " id=" + this.aldeia.id + " reinos=" + this.p.armazem.reinos.containsKey(this.aldeia.id));
                }
                this.checar("O rei aparece dentro do pal\u00e1cio (" + rei.size() + " rei, y=" + String.valueOf(rei.isEmpty() ? "-" : Integer.valueOf(rei.get(0).getLocation().getBlockY())) + ", ch\u00e3o=" + this.aldeia.y + ")", rei.size() == 1 && Math.abs(rei.get(0).getLocation().getBlockY() - (this.aldeia.y + 1)) <= 1);
                this.aldeia.nivel = 3;
                this.p.construtor.construir(this.aldeia, () -> {
                    int camas3 = this.contar(this.aldeia, 30, b -> b.getType() == Material.WHITE_BED) / 2;
                    this.checar("Ao virar Cidade a aldeia ganha casas novas (" + camas + " \u2192 " + camas3 + ")", camas3 == Construtor.casasPara(3));
                    this.passoTrabalho();
                });
            });
        });
    }

    private Location rel(int dx, int dz) {
        int x = this.vila.x + dx;
        int z = this.vila.z + dz;
        return new Location(this.w, x, this.w.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING_NO_LEAVES), z);
    }

    private void passoTrabalho() {
        int dzOriginal;
        Block b;
        int yOriginal;
        int z;
        int x;
        this.w.setTime(3000L);   // 9h: expediente da rotina
        this.p.trabalho.feito.remove(this.vila.id);
        int raioT = Regras.raioTerritorio(this.vila.nivel) + 20;
        for (x = this.vila.x - raioT; x <= this.vila.x + raioT; ++x) {
            for (z = this.vila.z - raioT; z <= this.vila.z + raioT; ++z) {
                for (yOriginal = this.vila.y - 4; yOriginal <= this.vila.y + 30; ++yOriginal) {
                    b = this.w.getBlockAt(x, yOriginal, z);
                    if (!Tag.LOGS.isTagged(b.getType()) && !Tag.LEAVES.isTagged(b.getType())) continue;
                    b.setType(Material.AIR, false);
                }
            }
        }
        for (x = this.vila.x - 16; x <= this.vila.x + 16; ++x) {
            for (z = this.vila.z - 16; z <= this.vila.z + 16; ++z) {
                for (yOriginal = this.vila.y - 3; yOriginal < this.vila.y; ++yOriginal) {
                    this.w.getBlockAt(x, yOriginal, z).setType(Material.DIRT, false);
                }
                this.w.getBlockAt(x, this.vila.y, z).setType(Material.GRASS_BLOCK, false);
                for (yOriginal = this.vila.y + 1; yOriginal <= this.vila.y + 20; ++yOriginal) {
                    b = this.w.getBlockAt(x, yOriginal, z);
                    if (b.getType().isAir()) continue;
                    b.setType(Material.AIR, false);
                }
            }
        }
        for (Entity e : this.w.getNearbyEntities(new Location(this.w, this.vila.x, this.vila.y, this.vila.z), 17.0, 24.0, 17.0)) {
            if (!(e.getLocation().getY() < (double)(this.vila.y + 1))) continue;
            e.teleport(e.getLocation().clone().add(0.0, (double)(this.vila.y + 1) - e.getLocation().getY(), 0.0));
        }
        Location ta = this.rel(9, 9);
        ta.getBlock().setType(Material.GRASS_BLOCK);
        for (int y2 = 1; y2 <= 8; ++y2) {
            ta.clone().add(0.0, y2, 0.0).getBlock().setType(Material.AIR);
        }
        boolean arv = this.w.generateTree(ta.clone().add(0.0, 1.0, 0.0), TreeType.TREE);
        if (!arv) {
            arv = this.w.generateTree(ta.clone().add(0.0, 1.0, 0.0), TreeType.BIRCH);
        }
        if (!arv) {
            ta.getBlock().setType(Material.DIRT, false);
            for (yOriginal = 1; yOriginal <= 5; ++yOriginal) {
                ta.clone().add(0.0, yOriginal, 0.0).getBlock().setType(Material.OAK_LOG, false);
            }
            Leaves lf = (Leaves)Material.OAK_LEAVES.createBlockData();
            lf.setPersistent(false);
            lf.setDistance(1);
            for (int dx = -2; dx <= 2; ++dx) {
                for (dzOriginal = -2; dzOriginal <= 2; ++dzOriginal) {
                    for (int y3 = 4; y3 <= 7; ++y3) {
                        Block b2;
                        if (Math.abs(dx) + Math.abs(dzOriginal) > (y3 >= 6 ? 1 : 3) || !(b2 = ta.clone().add(dx, y3, dzOriginal).getBlock()).getType().isAir()) continue;
                        b2.setBlockData(lf, false);
                    }
                }
            }
            arv = true;
        }
        this.checar("\u00c1rvore natural plantada para o lenhador", arv);
        Block achada = null;
        for (int k = 0; k < 60 && achada == null; ++k) {
            achada = this.p.trabalho.arvoreNatural(this.vila, ta);
        }
        if (achada == null) {
            for (int dx = -2; dx <= 2; ++dx) {
                for (dzOriginal = -2; dzOriginal <= 2; ++dzOriginal) {
                    Block tp = this.w.getHighestBlockAt(ta.getBlockX() + dx, ta.getBlockZ() + dzOriginal);
                    if (dx != 0 && dzOriginal != 0) continue;
                    this.s.sendMessage("    diag topo " + dx + "," + dzOriginal + ": " + tp.getBlockData().getAsString() + " yOriginal=" + tp.getY());
                }
            }
            for (int y4 = 0; y4 <= 8; ++y4) {
                this.s.sendMessage("    diag col yOriginal+" + y4 + ": " + String.valueOf(ta.clone().add(0.0, y4, 0.0).getBlock().getType()));
            }
        }
        this.checar("O lenhador reconhece a \u00e1rvore como natural", achada != null);
        Location pa = this.rel(-9, -9);
        for (int y5 = 1; y5 <= 4; ++y5) {
            Block b3 = pa.clone().add(0.0, y5, 0.0).getBlock();
            b3.setType(Material.OAK_LOG);
            this.p.trabalho.marcarColocado(b3);
        }
        Leaves folha = (Leaves)Material.OAK_LEAVES.createBlockData();
        folha.setPersistent(true);
        pa.clone().add(0.0, 5.0, 0.0).getBlock().setBlockData(folha);
        Location fa = this.rel(6, -7);
        for (int dx = 0; dx < 3; ++dx) {
            for (int dz2 = 0; dz2 < 3; ++dz2) {
                Block b4 = fa.clone().add(dx, 0.0, dz2).getBlock();
                if (dx == 1 && dz2 == 1) {
                    b4.setType(Material.WATER, false);
                    b4.getRelative(BlockFace.UP).setType(Material.AIR, false);
                    continue;
                }
                b4.getRelative(BlockFace.DOWN).setType(Material.DIRT, false);
                b4.setType(Material.FARMLAND, false);
                for (int k = 2; k <= 4; ++k) {
                    b4.getRelative(0, k, 0).setType(Material.AIR, false);
                }
                Ageable ag = (Ageable)Material.WHEAT.createBlockData();
                ag.setAge(7);
                b4.getRelative(BlockFace.UP).setBlockData(ag, false);
            }
        }
        for (int k = 0; k < 7; ++k) {
            this.w.spawn(this.rel(-3 + k, 6).add(0.5, 1.0, 0.5), Cow.class);
        }
        Location qa = this.rel(-14, 5);
        for (int dx = 0; dx < 7; ++dx) {
            for (int dz3 = 0; dz3 < 7; ++dz3) {
                for (int dy = -2; dy <= 0; ++dy) {
                    qa.clone().add(dx, dy, dz3).getBlock().setType(Material.STONE);
                }
            }
        }
        this.vila.pedreira = qa.getBlockX() + "," + qa.getBlockY() + "," + qa.getBlockZ();
        this.vila.pedreiraFundo = qa.getBlockY() - 2;
        Location troncoArv = ta.clone();
        long inicio = System.currentTimeMillis();
        int[] ciclos = new int[]{0};
        Bukkit.getScheduler().runTaskTimer((Plugin)this.p, tarefa -> {
            Block t;
            int dx;
            boolean pronto;
            ciclos[0] = ciclos[0] + 1;
            Map<String, Integer> f = this.p.trabalho.feito.getOrDefault(this.vila.id, Map.of());
            int tr = 0;
            int mad = 0;
            for (int dx2 = -2; dx2 <= 2; ++dx2) {
                for (int dz = -2; dz <= 2; ++dz) {
                    for (int dy = 1; dy <= 9; ++dy) {
                        if (!Tag.LOGS.isTagged(troncoArv.clone().add(dx2, dy, dz).getBlock().getType())) continue;
                        ++tr;
                    }
                }
            }
            for (int dx3 = 0; dx3 < 3; ++dx3) {
                for (int dz = 0; dz < 3; ++dz) {
                    Ageable ag;
                    BlockData patt0$temp = fa.clone().add(dx3, 1.0, dz).getBlock().getBlockData();
                    if (!(patt0$temp instanceof Ageable) || (ag = (Ageable)patt0$temp).getAge() != 7) continue;
                    ++mad;
                }
            }
            boolean bl = pronto = tr == 0 && mad == 0 && f.getOrDefault("pedra", 0) > 3 && f.getOrDefault("couro", 0) > 0;
            if (!pronto && ciclos[0] < 48) {
                return;
            }
            tarefa.cancel();
            this.s.sendMessage("  (trabalho observado por " + (System.currentTimeMillis() - inicio) / 1000L + " s: " + String.valueOf(f) + ")");
            int troncos = 0;
            for (int dx4 = -2; dx4 <= 2; ++dx4) {
                for (int dz = -2; dz <= 2; ++dz) {
                    for (int dy = 1; dy <= 9; ++dy) {
                        if (!Tag.LOGS.isTagged(troncoArv.clone().add(dx4, dy, dz).getBlock().getType())) continue;
                        ++troncos;
                    }
                }
            }
            this.checar("Lenhador derrubou a \u00e1rvore natural (+" + String.valueOf(f.getOrDefault("madeira", 0)) + " madeira; troncos restantes " + troncos + ")", f.getOrDefault("madeira", 0) > 0 && troncos == 0);
            if (troncos > 0) {
                for (Entity e : this.p.vida.entidades(this.vila, "cidadao")) {
                    if (!e.getName().contains("Lenhador") && (e.customName() == null || !PlainTextComponentSerializer.plainText().serialize(e.customName()).contains("Lenhador"))) continue;
                    this.s.sendMessage("    diag lenhador em " + String.valueOf(e.getLocation().toVector().toBlockVector()) + " (dist \u00e1rvore " + Math.round(e.getLocation().distance(troncoArv)) + "): " + this.p.trabalho.estado(e.getUniqueId()) + "; \u00e1rvore em " + String.valueOf(troncoArv.toVector().toBlockVector()));
                }
            }
            this.checar("Lenhador replantou uma muda", Tag.SAPLINGS.isTagged(troncoArv.clone().add(0.0, 1.0, 0.0).getBlock().getType()));
            int pilar = 0;
            for (int y = 1; y <= 4; ++y) {
                if (pa.clone().add(0.0, y, 0.0).getBlock().getType() != Material.OAK_LOG) continue;
                ++pilar;
            }
            this.checar("Pilar de troncos constru\u00eddo por jogador ficou intacto (" + pilar + "/4)", pilar == 4);
            int maduros = 0;
            int replantados = 0;
            for (dx = 0; dx < 3; ++dx) {
                for (int dz = 0; dz < 3; ++dz) {
                    t = fa.clone().add(dx, 1.0, dz).getBlock();
                    BlockData patt1$temp = t.getBlockData();
                    if (!(patt1$temp instanceof Ageable)) continue;
                    Ageable ag = (Ageable)patt1$temp;
                    if (ag.getAge() == 7) {
                        ++maduros;
                        continue;
                    }
                    ++replantados;
                }
            }
            if (maduros > 0) {
                for (Entity e : this.p.vida.entidades(this.vila, "cidadao")) {
                    String n;
                    String string = n = e.customName() == null ? "" : PlainTextComponentSerializer.plainText().serialize(e.customName());
                    if (!n.contains("Fazendeiro") && !n.contains("Coletor")) continue;
                    this.s.sendMessage("    diag " + n + " em " + String.valueOf(e.getLocation().toVector().toBlockVector()) + ": " + this.p.trabalho.estado(e.getUniqueId()));
                }
                for (dx = 0; dx < 3; ++dx) {
                    for (int dz = 0; dz < 3; ++dz) {
                        t = fa.clone().add(dx, 1.0, dz).getBlock();
                        this.s.sendMessage("    diag trigo " + String.valueOf(t.getLocation().toVector().toBlockVector()) + " " + t.getBlockData().getAsString() + " sobre " + String.valueOf(t.getRelative(0, -1, 0).getType()));
                    }
                }
            }
            this.checar("Fazendeiro/coletor colheu o trigo maduro e replantou (" + replantados + " replantados, " + maduros + " ainda maduros)", maduros == 0 && replantados >= 6);
            int vacas = this.contarVacas();
            if (vacas >= 7) {
                for (Entity e : this.p.vida.entidades(this.vila, "cidadao")) {
                    if (e.customName() == null || !PlainTextComponentSerializer.plainText().serialize(e.customName()).contains("Ca\u00e7ador")) continue;
                    this.s.sendMessage("    diag ca\u00e7ador em " + String.valueOf(e.getLocation().toVector().toBlockVector()) + ": " + this.p.trabalho.estado(e.getUniqueId()) + "; vacas perto do centro: " + vacas);
                }
            }
            this.checar("Ca\u00e7ador ca\u00e7ou dentro do territ\u00f3rio e deixou o rebanho (+" + String.valueOf(f.getOrDefault("couro", 0)) + " couro; " + vacas + " vacas por perto, m\u00ednimo 4)", f.getOrDefault("couro", 0) > 0 && vacas >= 4);
            if (f.getOrDefault("pedra", 0) <= 3) {
                for (Entity e : this.p.vida.entidades(this.vila, "cidadao")) {
                    if (e.customName() == null || !PlainTextComponentSerializer.plainText().serialize(e.customName()).contains("Minerador")) continue;
                    this.s.sendMessage("    diag minerador em " + String.valueOf(e.getLocation().toVector().toBlockVector()) + ": " + this.p.trabalho.estado(e.getUniqueId()) + "; pedreira " + this.vila.pedreira + " fundo " + this.vila.pedreiraFundo);
                }
            }
            this.checar("Minerador cavou a pedreira marcada (+" + String.valueOf(f.getOrDefault("pedra", 0)) + " pedra)", f.getOrDefault("pedra", 0) > 3);
            this.checar("Tudo que fizeram entrou no estoque do reino", this.vila.estoque.getOrDefault("madeira", 0) >= f.getOrDefault("madeira", 0));
            this.passo4();
        }, 100L, 100L);
    }

    private int contarVacas() {
        Location c = this.p.vida.centro(this.vila);
        return (int)this.w.getNearbyEntities(c, 40.0, 20.0, 40.0).stream().filter(e -> e instanceof Cow && !e.isDead()).count();
    }

    private void passo4() {
        this.tesouroAntes = this.vila.tesouro;
        this.raid = this.p.vida.iniciarRaid(this.npc, this.vila);
        Vida.Raid r = this.p.vida.raids.get(this.raid);
        this.checar("Raid come\u00e7a com " + Mundo.tamanhoRaid(this.npc.nivel) + " saqueadores", r != null && r.mobs.size() == Mundo.tamanhoRaid(this.npc.nivel));
        Location c = this.p.vida.centro(this.vila);
        HashMap<UUID, Double> dist0 = new HashMap<UUID, Double>();
        for (UUID u : r.mobs) {
            if (Bukkit.getEntity(u) == null) continue;
            dist0.put(u, Bukkit.getEntity(u).getLocation().distance(c));
        }
        this.depois(200L, () -> {
            int aproximaram = 0;
            int lutando = 0;
            for (UUID u : r.mobs) {
                Mob m;
                Entity e = Bukkit.getEntity(u);
                if (e != null && dist0.containsKey(u) && e.getLocation().distance(c) < (Double)dist0.get(u) - 2.0) {
                    ++aproximaram;
                }
                if (!(e instanceof Mob) || (m = (Mob)e).getTarget() == null) continue;
                ++lutando;
            }
            int vivos = r.mobs.size();
            this.checar("Saqueadores avan\u00e7am para o centro ou atacam algu\u00e9m do reino (" + aproximaram + " avan\u00e7aram, " + lutando + " lutando, de " + vivos + ")", vivos == 0 || aproximaram + lutando >= 1);
            for (UUID u : new ArrayList<UUID>(r.mobs)) {
                Entity patt0$temp = Bukkit.getEntity(u);
                if (!(patt0$temp instanceof LivingEntity)) continue;
                LivingEntity le = (LivingEntity)patt0$temp;
                le.damage(1000.0);
            }
            this.depois(5L, () -> {
                this.p.vida.conferirRaids();
                this.checar("Raid repelida: termina e paga o pr\u00eamio ao tesouro (+" + String.format(Locale.ROOT, "%.0f", this.vila.tesouro - this.tesouroAntes) + ")", !this.p.vida.raids.containsKey(this.raid) && this.vila.tesouro > this.tesouroAntes);
                this.checar("Cidad\u00e3os continuam vivos depois da raid (" + this.cidadaos().size() + ")", this.cidadaos().size() >= 5);
                this.limpar();
            });
        });
    }

    private void limpar() {
        Location cv;
        for (Dados.Reino r : new Dados.Reino[]{this.vila, this.npc, this.aldeia}) {
            if (r == null) continue;
            for (Entity e : this.p.vida.entidades(r, null)) {
                e.remove();
            }
            this.p.armazem.reinos.remove(r.id);
        }
        this.p.armazem.tratados.keySet().removeIf(k -> k.contains("t_vila") || k.contains("t_barbaros") || k.contains("t_aldeia"));
        Location location = cv = this.vila == null ? null : new Location(this.w, this.vila.x, this.vila.y, this.vila.z);
        if (cv != null) {
            for (Entity e : this.w.getNearbyEntities(cv, 40.0, 20.0, 40.0)) {
                if (!(e instanceof Cow)) continue;
                e.remove();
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

