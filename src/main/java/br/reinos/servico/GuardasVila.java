package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import br.reinos.regras.Mundo;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

public final class GuardasVila implements Listener {
   private final ReinosPlugin p;
   private final Random rnd = new Random();
   private final Map<UUID, Long> ultimoGolpe = new HashMap<>();
   private final Map<UUID, Location> pontoPatrulha = new HashMap<>();
   private final Map<UUID, Long> proximaPatrulha = new HashMap<>();
   private final Map<UUID, UUID> alvoAtual = new HashMap<>();

   public GuardasVila(ReinosPlugin p) {
      this.p = p;
   }

   public void iniciar() {
      Bukkit.getPluginManager().registerEvents(this, this.p);
      Bukkit.getScheduler().runTaskTimer(this.p, this::tique, 20L, 6L);
   }

   public String status(Entity guarda) {
      UUID alvoId = this.alvoAtual.get(guarda.getUniqueId());
      if (alvoId != null) {
         Entity a = Bukkit.getEntity(alvoId);
         if (a != null && a.isValid() && !a.isDead()) {
            return "Em combate protegendo a vila!";
         }
      }

      return "Patrulhando a vila contra monstros e inimigos em guerra.";
   }

   public boolean ehAmeaca(Dados.Reino r, LivingEntity alvo, Location centro) {
      if (r == null || alvo == null || !alvo.isValid() || alvo.isDead() || alvo.isInvulnerable()) {
         return false;
      } else if (!(alvo instanceof Mannequin) && !(alvo instanceof ArmorStand)) {
         if (centro != null && centro.getWorld().equals(alvo.getWorld())) {
            double distCentro = Math.hypot(alvo.getLocation().getX() - centro.getX(), alvo.getLocation().getZ() - centro.getZ());
            if (distCentro > r.raio() + 6.0) {
               return false;
            } else if (alvo instanceof Player pl) {
               if (pl.getGameMode() != GameMode.CREATIVE && pl.getGameMode() != GameMode.SPECTATOR) {
                  if (!r.membros.contains(pl.getUniqueId()) && !this.p.reinos.temAcesso(pl.getUniqueId(), r)) {
                     Dados.Reino outro = this.p.armazem.reinoDe(pl.getUniqueId());
                     return outro != null && this.p.diplomacia.relacao(r, outro) == Mundo.Relacao.GUERRA;
                  } else {
                     return false;
                  }
               } else {
                  return false;
               }
            } else {
               String papelAlvo = this.p.vida.papel(alvo);
               if (papelAlvo == null) {
                  UUID invocador = Invocacoes.dono(alvo);
                  if (invocador != null) {
                     if (this.p.reinos.temAcesso(invocador, r)) {
                        return false;
                     } else {
                        Dados.Reino outro = this.p.armazem.reinoDe(invocador);
                        return outro != null && this.p.diplomacia.relacao(r, outro) == Mundo.Relacao.GUERRA;
                     }
                  } else if (alvo instanceof Tameable t && t.getOwner() != null) {
                     UUID dono = t.getOwner().getUniqueId();
                     if (this.p.reinos.temAcesso(dono, r)) {
                        return false;
                     } else {
                        Dados.Reino outro = this.p.armazem.reinoDe(dono);
                        return outro != null && this.p.diplomacia.relacao(r, outro) == Mundo.Relacao.GUERRA;
                     }
                  } else {
                     return alvo instanceof Enemy;
                  }
               } else if (!"raid".equals(papelAlvo)) {
                  return false;
               } else {
                  String origem = this.p.vida.reinoDe(alvo);
                  return origem == null || !origem.equals(r.id);
               }
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private void tique() {
      long agora = System.currentTimeMillis();
      Set<UUID> vivos = new HashSet<>();

      for (Dados.Reino r : this.p.armazem.reinos.values()) {
         Location centro = this.p.vida.centro(r);
         if (centro != null && centro.getWorld().isChunkLoaded(centro.getBlockX() >> 4, centro.getBlockZ() >> 4)) {
            List<Entity> guardas = this.p.vida.entidades(r, "guarda");
            if (!guardas.isEmpty()) {
               double buscaRaio = r.raio() + 6.0;
               List<LivingEntity> ameacas = new ArrayList<>();

               for (Entity en : centro.getWorld().getNearbyEntities(centro, buscaRaio, 32.0, buscaRaio)) {
                  if (en instanceof LivingEntity le && this.ehAmeaca(r, le, centro)) {
                     ameacas.add(le);
                  }
               }

               boolean tritao = this.p.vida.racaDo(r) == Raca.TRITAO;
               boolean temQuartel = this.p.monumentos != null && this.p.monumentos.tem(r, Monumentos.TipoMonumento.QUARTEL);
               Material espada = r.nivel < 4 && !temQuartel ? Material.IRON_SWORD : Material.DIAMOND_SWORD;
               double dano = (5.0 + Math.min(6, r.nivel) * 1.0) * (this.p.monumentos != null ? this.p.monumentos.multDanoGuardas(r) : 1.0);

               for (Entity ge : guardas) {
                  if (ge instanceof Mob m && m.isValid() && !m.isDead()) {
                     UUID gid = m.getUniqueId();
                     vivos.add(gid);
                     if (m.getEquipment() != null && m.getEquipment().getItemInMainHand().getType() != espada) {
                        m.getEquipment().setItemInMainHand(new ItemStack(espada));
                     }

                     if (m.getFireTicks() > 0 && HabitatCidadao.temeSol(this.p.vida.racaDo(r))) {
                        m.setFireTicks(0);
                     }

                     LivingEntity melhor = null;
                     double md2 = 676.0;

                     for (LivingEntity a : ameacas) {
                        if (a.isValid() && !a.isDead()) {
                           double d2 = a.getLocation().distanceSquared(m.getLocation());
                           if (d2 < md2) {
                              md2 = d2;
                              melhor = a;
                           }
                        }
                     }

                     if (melhor != null) {
                        this.alvoAtual.put(gid, melhor.getUniqueId());
                        this.pontoPatrulha.remove(gid);
                        m.lookAt(melhor);
                        if (md2 <= 7.290000000000001) {
                           m.getPathfinder().stopPathfinding();
                           if (tritao && this.p.rotina != null) {
                              this.p.rotina.pararNaAgua(m);
                           }

                           if (agora - this.ultimoGolpe.getOrDefault(gid, 0L) >= 950L) {
                              this.ultimoGolpe.put(gid, agora);
                              m.swingMainHand();
                              this.p.corpos.balancar(m);
                              melhor.damage(dano, m);
                              Vector kb = melhor.getLocation().toVector().subtract(m.getLocation().toVector());
                              kb.setY(0);
                              if (kb.lengthSquared() > 0.01) {
                                 melhor.setVelocity(melhor.getVelocity().add(kb.normalize().multiply(0.35).setY(0.18)));
                              }

                              m.getWorld().playSound(m.getLocation(), Sound.ENTITY_PLAYER_ATTACK_SWEEP, 0.7F, 1.05F);
                              m.getWorld().spawnParticle(Particle.SWEEP_ATTACK, melhor.getLocation().add(0.0, 1.0, 0.0), 1);
                              if (melhor instanceof Creeper cr) {
                                 cr.setFuseTicks(0);
                              }
                           }
                        } else if (tritao && this.p.rotina != null) {
                           Location sub = this.p.rotina.localSubmerso(r, melhor.getLocation());
                           if (sub != null) {
                              this.p.rotina.moverNaAgua(m, sub);
                           }
                        } else {
                           m.getPathfinder().moveTo(melhor, 0.9);
                        }
                     } else {
                        this.alvoAtual.remove(gid);
                        if (tritao && this.p.rotina != null && this.p.rotina.recuperarProfundidade(r, m)) {
                           this.pontoPatrulha.remove(gid);
                           continue;
                        }
                        AttributeInstance maxHp = m.getAttribute(Attribute.MAX_HEALTH);
                        if (maxHp != null && m.getHealth() < maxHp.getValue() && agora % 3000L < 350L) {
                           m.setHealth(Math.min(maxHp.getValue(), m.getHealth() + 1.0));
                        }

                        Location dest = this.pontoPatrulha.get(gid);
                        if (dest == null || m.getLocation().distanceSquared(dest) <= 6.25 || agora >= this.proximaPatrulha.getOrDefault(gid, 0L)) {
                           if (dest != null && m.getLocation().distanceSquared(dest) <= 6.25 && r.nivel == 3 && r.patrulhasEtapa < 5) {
                              r.patrulhasEtapa = Math.min(5, r.patrulhasEtapa + 1);
                              this.p.armazem.salvar();
                           }

                           double ang = this.rnd.nextDouble() * Math.PI * 2.0;
                           double dist = Math.max(4.0, r.raio() * (0.25 + this.rnd.nextDouble() * 0.55));
                           int px = (int)Math.floor(centro.getX() + Math.cos(ang) * dist);
                           int pz = (int)Math.floor(centro.getZ() + Math.sin(ang) * dist);
                           if (centro.getWorld().isChunkLoaded(px >> 4, pz >> 4)) {
                              int py = centro.getWorld().getHighestBlockYAt(px, pz) + 1;
                              Location novo = new Location(centro.getWorld(), px + 0.5, py, pz + 0.5);
                              if (tritao && this.p.rotina != null) {
                                 novo = this.p.rotina.localSubmerso(r, novo);
                              }

                              if (novo != null) {
                                 this.pontoPatrulha.put(gid, novo);
                                 this.proximaPatrulha.put(gid, agora + 16000L + this.rnd.nextInt(10000));
                                 if (tritao && this.p.rotina != null) {
                                    this.p.rotina.moverNaAgua(m, novo);
                                 } else {
                                    m.getPathfinder().moveTo(novo, 0.58);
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

      this.ultimoGolpe.keySet().retainAll(vivos);
      this.pontoPatrulha.keySet().retainAll(vivos);
      this.proximaPatrulha.keySet().retainAll(vivos);
      this.alvoAtual.keySet().retainAll(vivos);
   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void mobMirouCidadao(EntityTargetLivingEntityEvent e) {
      if (e.getEntity() instanceof Enemy) {
         LivingEntity pa = e.getTarget();
         if (pa instanceof LivingEntity) {
            LivingEntity alvo = pa;
            String var9 = this.p.vida.papel(pa);
            if (!"cidadao".equals(var9)) {
               return;
            }

            String rid = this.p.vida.reinoDe(pa);
            if (rid == null) {
               return;
            }

            Dados.Reino r = this.p.armazem.reinos.get(rid);
            if (r == null) {
               return;
            }

            for (Entity g : this.p.vida.entidades(r, "guarda")) {
               if (g instanceof Mob gm && g.getLocation().distanceSquared(alvo.getLocation()) < 1024.0) {
                  gm.getPathfinder().moveTo(e.getEntity().getLocation(), 0.95);
               }
            }

            return;
         }
      }
   }
}
