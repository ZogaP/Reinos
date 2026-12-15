package br.reinos;

import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import br.reinos.regras.Mundo;
import java.util.ArrayList;
import java.util.List;
import org.bukkit.*;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Pose;
import org.bukkit.entity.Villager;
import org.bukkit.potion.PotionEffectType;

/** /reinos testerotina — testa a rotina dos moradores num reino tritão de teste com um lago (use em servidor de teste). */
public final class TesteRotina {
    private final ReinosPlugin p;
    private CommandSender s;
    private World w;
    private Dados.Reino mar;
    private final List<Chunk> tickets = new ArrayList<>();
    private int ok, falhas;

    public TesteRotina(ReinosPlugin p) { this.p = p; }

    private void checar(String n, boolean c) {
        if (c) ok++; else falhas++;
        s.sendMessage("  [" + (c ? "OK" : "FALHOU") + "] " + n);
        p.getLogger().info("  [" + (c ? "OK" : "FALHOU") + "] " + n);
    }

    private void depois(long t, Runnable r) { Bukkit.getScheduler().runTaskLater(p, r, t); }

    public void rodar(CommandSender s) {
        this.s = s;
        s.sendMessage("=== REINOS teste da rotina ===");
        p.getLogger().info("=== REINOS teste da rotina ===");
        w = Bukkit.getWorlds().get(0);
        Location sp = w.getSpawnLocation();
        int cx = sp.getBlockX() - 260, cz = sp.getBlockZ() - 260;
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            Chunk c = w.getChunkAt((cx >> 4) + dx, (cz >> 4) + dz);
            c.addPluginChunkTicket(p);
            tickets.add(c);
        }
        int y0 = Math.max(w.getSeaLevel(), w.getHighestBlockYAt(cx, cz));
        // terreno plano de grama e um lago fundo dentro do território
        for (int x = cx - 30; x <= cx + 30; x++) for (int z = cz - 30; z <= cz + 30; z++) {
            for (int y = y0 - 6; y < y0; y++) w.getBlockAt(x, y, z).setType(Material.DIRT, false);
            w.getBlockAt(x, y0, z).setType(Material.GRASS_BLOCK, false);
            for (int y = y0 + 1; y <= y0 + 14; y++) w.getBlockAt(x, y, z).setType(Material.AIR, false);
        }
        for (int x = cx - 5; x <= cx + 5; x++) for (int z = cz + 5; z <= cz + 13; z++)
            for (int y = y0 - 4; y <= y0; y++) w.getBlockAt(x, y, z).setType(Material.WATER, false);
        mar = p.diplomacia.criarNpc("T Mar", Raca.TRITAO, Mundo.Personalidade.MERCADOR, w.getName(), cx, y0, cz);
        mar.aldeiaReal = true;   // sem obra: só o lago e a grama
        w.setTime(12000L);       // 18h: meio da folga
        depois(40L, () -> { p.vida.sincronizar(); depois(60L, this::passoFolga); });
    }

    private List<Villager> moradores() {
        List<Villager> l = new ArrayList<>();
        for (Entity e : p.vida.entidades(mar, "cidadao")) if (e instanceof Villager v) l.add(v);
        return l;
    }

    private void passoFolga() {
        List<Villager> m = moradores();
        checar("Reino tritão de teste tem moradores (" + m.size() + ")", m.size() >= 2);
        // deixa a folga correr ~50 s, conferindo a cada 5 s quem chegou a mergulhar
        int[] mergulhou = {0};
        boolean[] poseNado = {false};
        for (int k = 1; k <= 10; k++) {
            depois(100L * k, () -> {
                w.setTime(12000L);
                for (Villager v : moradores()) {
                    p.getLogger().info("    rotina: " + p.rotina.diagnostico(v));
                    if (p.rotina.nadando(v)) {
                        mergulhou[0]++;
                        java.util.UUID corpo = p.corpos.corpoDe(v);
                        if (corpo != null && Bukkit.getEntity(corpo) instanceof Mannequin mq && mq.getPose() == Pose.SWIMMING) poseNado[0] = true;
                    }
                }
            });
        }
        depois(1060L, () -> {
            List<Villager> l = moradores();
            checar("Tritões têm respiração aquática", !l.isEmpty() && l.stream().allMatch(v -> v.hasPotionEffect(PotionEffectType.WATER_BREATHING)));
            checar("Na folga, tritões mergulham no lago (" + mergulhou[0] + " leituras embaixo d'água)", mergulhou[0] >= 2);
            checar("O corpo do tritão fica em pose de nado embaixo d'água", poseNado[0]);
            checar("Na folga ninguém está com tarefa de trabalho", l.stream().noneMatch(v -> p.trabalho.ocupado(v.getUniqueId())));
            checar("Descrição ao clicar fala da folga (" + (l.isEmpty() ? "-" : p.rotina.descricao(l.get(0))) + ")", !l.isEmpty() && p.rotina.descricao(l.get(0)).contains("folga"));
            w.setTime(15000L);   // 21h
            depois(200L, this::passoNoite);
        });
    }

    private void passoNoite() {
        List<Villager> l = moradores();
        long emCasa = l.stream().filter(v -> v.isSleeping() || "DESCANSAR".equals(p.rotina.atividade(v))).count();
        checar("À noite os moradores vão para casa descansar (" + emCasa + "/" + l.size() + ")", !l.isEmpty() && emCasa == l.size());
        checar("À noite ninguém trabalha", l.stream().noneMatch(v -> p.trabalho.ocupado(v.getUniqueId())));
        w.setTime(3000L);    // 9h
        depois(100L, () -> {
            List<Villager> d = moradores();
            d.forEach(v -> p.getLogger().info("    rotina: " + p.rotina.diagnostico(v)));
            long podem = d.stream().filter(p.rotina::podeTrabalhar).count();
            checar("Às 9h a maioria está no expediente (" + podem + "/" + d.size() + ")", !d.isEmpty() && podem * 3 >= d.size() * 2);
            checar("Fases do horário: 8h trabalho, 12h almoço, 18h folga, 23h casa",
                    br.reinos.servico.Rotina.faseNaHora(8) == br.reinos.servico.Rotina.Fase.TRABALHO
                    && br.reinos.servico.Rotina.faseNaHora(12.5) == br.reinos.servico.Rotina.Fase.PAUSA
                    && br.reinos.servico.Rotina.faseNaHora(18) == br.reinos.servico.Rotina.Fase.LAZER
                    && br.reinos.servico.Rotina.faseNaHora(23) == br.reinos.servico.Rotina.Fase.CASA);
            checar("Raças noturnas: elfo sombrio, morto-vivo e licantropo", br.reinos.servico.Rotina.noturno(Raca.ELFO_SOMBRIO) && br.reinos.servico.Rotina.noturno(Raca.MORTO_VIVO) && !br.reinos.servico.Rotina.noturno(Raca.ANAO));
            limpar();
        });
    }

    private void limpar() {
        for (Entity e : p.vida.entidades(mar, null)) e.remove();
        p.armazem.reinos.remove(mar.id);
        tickets.forEach(c -> c.removePluginChunkTicket(p));
        String r = "=== Resultado do teste da rotina: " + ok + " ok, " + falhas + " falhas ===";
        s.sendMessage(r);
        p.getLogger().info(r);
    }
}
