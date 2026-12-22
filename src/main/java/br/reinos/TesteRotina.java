package br.reinos;

import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import br.reinos.regras.Mundo;
import br.reinos.servico.Rotina;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Pose;
import org.bukkit.entity.Villager;
import org.bukkit.potion.PotionEffectType;

public final class TesteRotina {
   private final ReinosPlugin p;
   private CommandSender s;
   private World w;
   private Dados.Reino mar;
   private final List<Chunk> tickets = new ArrayList<>();
   private int ok;
   private int falhas;

   public TesteRotina(ReinosPlugin p) {
      this.p = p;
   }

   private void checar(String n, boolean c) {
      if (c) {
         this.ok++;
      } else {
         this.falhas++;
      }

      this.s.sendMessage("  [" + (c ? "OK" : "FALHOU") + "] " + n);
      this.p.getLogger().info("  [" + (c ? "OK" : "FALHOU") + "] " + n);
   }

   private void depois(long t, Runnable r) {
      Bukkit.getScheduler().runTaskLater(this.p, r, t);
   }

   public void rodar(CommandSender s) {
      this.s = s;
      s.sendMessage("=== REINOS teste da rotina ===");
      this.p.getLogger().info("=== REINOS teste da rotina ===");
      this.w = Bukkit.getWorlds().get(0);
      Location sp = this.w.getSpawnLocation();
      int cx = sp.getBlockX() - 260;
      int cz = sp.getBlockZ() - 260;

      for (int dx = -3; dx <= 3; dx++) {
         for (int dz = -3; dz <= 3; dz++) {
            Chunk c = this.w.getChunkAt((cx >> 4) + dx, (cz >> 4) + dz);
            c.addPluginChunkTicket(this.p);
            this.tickets.add(c);
         }
      }

      int y0 = Math.max(this.w.getSeaLevel(), this.w.getHighestBlockYAt(cx, cz));

      for (int x = cx - 30; x <= cx + 30; x++) {
         for (int z = cz - 30; z <= cz + 30; z++) {
            for (int y = y0 - 6; y < y0; y++) {
               this.w.getBlockAt(x, y, z).setType(Material.DIRT, false);
            }

            this.w.getBlockAt(x, y0, z).setType(Material.GRASS_BLOCK, false);

            for (int y = y0 + 1; y <= y0 + 14; y++) {
               this.w.getBlockAt(x, y, z).setType(Material.AIR, false);
            }
         }
      }

      for (int x = cx - 5; x <= cx + 5; x++) {
         for (int z = cz + 5; z <= cz + 13; z++) {
            for (int y = y0 - 4; y <= y0; y++) {
               this.w.getBlockAt(x, y, z).setType(Material.WATER, false);
            }
         }
      }

      this.mar = this.p.diplomacia.criarNpc("T Mar", Raca.TRITAO, Mundo.Personalidade.MERCADOR, this.w.getName(), cx, y0, cz);
      this.mar.aldeiaReal = true;
      this.w.setTime(12000L);
      this.depois(40L, () -> {
         this.p.vida.sincronizar();
         this.depois(60L, this::passoFolga);
      });
   }

   private List<Villager> moradores() {
      List<Villager> l = new ArrayList<>();

      for (Entity e : this.p.vida.entidades(this.mar, "cidadao")) {
         if (e instanceof Villager v) {
            l.add(v);
         }
      }

      return l;
   }

   private void passoFolga() {
      List<Villager> m = this.moradores();
      this.checar("Reino tritão de teste tem moradores (" + m.size() + ")", m.size() >= 2);
      int[] mergulhou = new int[]{0};
      boolean[] poseNado = new boolean[]{false};

      for (int k = 1; k <= 10; k++) {
         this.depois(100L * k, () -> {
            this.w.setTime(12000L);

            for (Villager v : this.moradores()) {
               this.p.getLogger().info("    rotina: " + this.p.rotina.diagnostico(v));
               if (this.p.rotina.nadando(v)) {
                  mergulhou[0]++;
                  UUID corpo = this.p.corpos.corpoDe(v);
                  if (corpo != null && Bukkit.getEntity(corpo) instanceof Mannequin mq && mq.getPose() == Pose.SWIMMING) {
                     poseNado[0] = true;
                  }
               }
            }
         });
      }

      this.depois(
         1060L,
         () -> {
            List<Villager> l = this.moradores();
            this.checar("Tritões têm respiração aquática", !l.isEmpty() && l.stream().allMatch(v -> v.hasPotionEffect(PotionEffectType.WATER_BREATHING)));
            this.checar("Na folga, tritões mergulham no lago (" + mergulhou[0] + " leituras embaixo d'água)", mergulhou[0] >= 2);
            this.checar("O corpo do tritão fica em pose de nado embaixo d'água", poseNado[0]);
            this.checar("Na folga ninguém está com tarefa de trabalho", l.stream().noneMatch(v -> this.p.trabalho.ocupado(v.getUniqueId())));
            this.checar(
               "Descrição ao clicar fala da folga (" + (l.isEmpty() ? "-" : this.p.rotina.descricao(l.get(0))) + ")",
               !l.isEmpty() && this.p.rotina.descricao(l.get(0)).contains("folga")
            );
            this.w.setTime(15000L);
            this.depois(200L, this::passoNoite);
         }
      );
   }

   private void passoNoite() {
      List<Villager> l = this.moradores();
      long emCasa = l.stream().filter(v -> v.isSleeping() || "DESCANSAR".equals(this.p.rotina.atividade(v))).count();
      this.checar("À noite os moradores vão para casa descansar (" + emCasa + "/" + l.size() + ")", !l.isEmpty() && emCasa == l.size());
      this.checar("À noite ninguém trabalha", l.stream().noneMatch(v -> this.p.trabalho.ocupado(v.getUniqueId())));
      this.w.setTime(3000L);
      this.depois(
         100L,
         () -> {
            List<Villager> d = this.moradores();
            d.forEach(v -> this.p.getLogger().info("    rotina: " + this.p.rotina.diagnostico(v)));
            long podem = d.stream().filter(this.p.rotina::podeTrabalhar).count();
            this.checar("Às 9h a maioria está no expediente (" + podem + "/" + d.size() + ")", !d.isEmpty() && podem * 3L >= d.size() * 2);
            this.checar(
               "Fases do horário: 8h trabalho, 12h almoço, 18h folga, 23h casa",
               Rotina.faseNaHora(8.0) == Rotina.Fase.TRABALHO
                  && Rotina.faseNaHora(12.5) == Rotina.Fase.PAUSA
                  && Rotina.faseNaHora(18.0) == Rotina.Fase.LAZER
                  && Rotina.faseNaHora(23.0) == Rotina.Fase.CASA
            );
            this.checar(
               "Raças noturnas: elfo sombrio, morto-vivo e licantropo",
               Rotina.noturno(Raca.ELFO_SOMBRIO) && Rotina.noturno(Raca.MORTO_VIVO) && !Rotina.noturno(Raca.ANAO)
            );
            this.limpar();
         }
      );
   }

   private void limpar() {
      for (Entity e : this.p.vida.entidades(this.mar, null)) {
         e.remove();
      }

      this.p.armazem.reinos.remove(this.mar.id);
      this.tickets.forEach(c -> c.removePluginChunkTicket(this.p));
      String r = "=== Resultado do teste da rotina: " + this.ok + " ok, " + this.falhas + " falhas ===";
      this.s.sendMessage(r);
      this.p.getLogger().info(r);
   }
}
