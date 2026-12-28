package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import br.reinos.regras.Mundo;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World.Environment;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.AbstractArrow;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Skeleton;
import org.bukkit.entity.Trident;
import org.bukkit.entity.AbstractArrow.PickupStatus;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

public final class PassivasArmas implements Listener {
   private final ReinosPlugin p;
   private final NamespacedKey kFlecha;
   private final NamespacedKey kFera;
   private final NamespacedKey kAliado;
   private boolean extra;
   private final Map<UUID, Long> esperas = new HashMap<>();
   private final Map<UUID, Long> cargaTelurica = new HashMap<>();
   private final Map<UUID, UUID> aliados = new HashMap<>();
   private final Map<UUID, BlockFace> faces = new HashMap<>();
   private final Set<String> colocados = Collections.newSetFromMap(new LinkedHashMap<String, Boolean>() {
      @Override
      protected boolean removeEldestEntry(Entry<String, Boolean> e) {
         return this.size() > 20000;
      }
   });
   private boolean minerando;

   public PassivasArmas(ReinosPlugin p) {
      this.p = p;
      this.kFlecha = new NamespacedKey(p, "flecha_racial");
      this.kFera = new NamespacedKey(p, "fera");
      this.kAliado = new NamespacedKey(p, "esqueleto_aliado");
      Bukkit.getScheduler().runTaskTimer(p, this::tique, 40L, 40L);
   }

   private PassivasArmas.Em arma(ItemStack it) {
      Raca r = this.p.armas.raca(it);
      return r == null ? null : new PassivasArmas.Em(r, this.p.armas.nivel(it));
   }

   private PassivasArmas.Em naMao(Player pl) {
      return this.arma(pl.getInventory().getItemInMainHand());
   }

   private Raca raca(Player pl) {
      Dados.Jogador j = this.p.armazem.jogadores.get(pl.getUniqueId());
      return j == null ? null : j.raca;
   }

   private boolean espera(Player pl, String o, long ms) {
      UUID k = UUID.nameUUIDFromBytes((pl.getUniqueId() + o).getBytes());
      long agora = System.currentTimeMillis();
      if (this.esperas.getOrDefault(k, 0L) > agora) {
         return true;
      } else {
         this.esperas.put(k, agora + ms);
         return false;
      }
   }

   private static boolean chance(double c) {
      return Math.random() < c;
   }

   private static void fx(Location l, Particle pa, int n) {
      l.getWorld().spawnParticle(pa, l, n, 0.35, 0.35, 0.35, 0.02);
   }

   private void efeito(LivingEntity e, PotionEffectType t, int ticks, int amp) {
      e.addPotionEffect(new PotionEffect(t, ticks, amp, false, true, true));
   }

   private void ferir(Player pl, LivingEntity alvo, double dano) {
      if (!(dano <= 0.0) && this.p.combate.pode(pl, alvo)) {
         boolean antes = this.extra;
         this.extra = true;

         try {
            int nd = alvo.getNoDamageTicks();
            alvo.setNoDamageTicks(0);
            alvo.damage(dano, pl);
            if (alvo.isValid()) {
               alvo.setNoDamageTicks(Math.max(nd, alvo.getNoDamageTicks()));
            }
         } finally {
            this.extra = antes;
         }

         if (alvo instanceof Player o) {
            this.p.aventura.marcarCombate(o);
         }
      }
   }

   private List<LivingEntity> ao(Player pl, Location c, double raio, LivingEntity menos) {
      List<LivingEntity> l = new ArrayList<>();

      for (Entity e : c.getWorld().getNearbyEntities(c, raio, raio, raio)) {
         if (e instanceof LivingEntity le
            && le != menos
            && le != pl
            && (le instanceof Enemy || le instanceof Player || menos != null && le.getType() == menos.getType())
            && !this.aliados.containsKey(le.getUniqueId())
            && this.p.combate.pode(pl, le)) {
            l.add(le);
         }
      }

      return l;
   }

   private void sangrar(Player pl, LivingEntity alvo, int pulsos) {
      int[] n = new int[]{0};
      Bukkit.getScheduler().runTaskTimer(this.p, t -> {
         if (++n[0] <= pulsos && pl.isOnline() && !alvo.isDead() && alvo.isValid()) {
            this.ferir(pl, alvo, 1.0);
            fx(alvo.getLocation().add(0.0, 1.0, 0.0), Particle.DAMAGE_INDICATOR, 2);
         } else {
            t.cancel();
         }
      }, 20L, 20L);
   }

   private void roubarVida(Player pl, double dano, double fracao) {
      double max = pl.getAttribute(Attribute.MAX_HEALTH).getValue();
      pl.setHealth(Math.min(max, pl.getHealth() + dano * fracao));
   }

   private static boolean pelasCostas(Player pl, LivingEntity v) {
      Vector olhar = v.getLocation().getDirection().setY(0);
      Vector ate = v.getLocation().toVector().subtract(pl.getLocation().toVector()).setY(0);
      return olhar.lengthSquared() > 0.0 && ate.lengthSquared() > 0.0 && olhar.normalize().dot(ate.normalize()) > 0.5;
   }

   private static boolean quente(Player pl) {
      return pl.getWorld().getEnvironment() == Environment.NETHER || pl.getLocation().getBlock().getTemperature() >= 1.5;
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void golpe(EntityDamageByEntityEvent e) {
      if (!this.extra) {
         if (e.getDamager() instanceof AbstractArrow a && a.getPersistentDataContainer().has(this.kFlecha) && e.getEntity() instanceof LivingEntity) {
            this.flechaAcertou(e, a);
         } else if (e.getDamager() instanceof Trident tr && e.getEntity() instanceof LivingEntity v) {
            this.tridente(e, tr, v);
         } else if (e.getDamager() instanceof Player pl && e.getEntity() instanceof LivingEntity v && e.getCause() == DamageCause.ENTITY_ATTACK) {
            PassivasArmas.Em a = this.naMao(pl);
            if (a != null && a.r() != Raca.ELFO && a.r() != Raca.FADA && a.r() != Raca.GNOMO && a.r() != Raca.KITSUNE) {
               int t = a.t();
               boolean cheio = pl.getAttackCooldown() > 0.85F;
               switch (a.r()) {
                  case HUMANO:
                     if (t >= 2 && v instanceof Monster) {
                        e.setDamage(e.getDamage() * 1.2);
                     }
                     break;
                  case ANAO:
                     if (t >= 2 && cheio) {
                        Vector d = v.getLocation().toVector().subtract(pl.getLocation().toVector()).setY(0);
                        if (d.lengthSquared() > 0.01) {
                           v.setVelocity(v.getVelocity().add(d.normalize().multiply(0.6).setY(0.25)));
                        }
                     }

                     if (t >= 3) {
                        this.quebrarEscudo(v, 100);
                     }
                     break;
                  case GNOMO:
                     if (t >= 3 && cheio && chance(0.3)) {
                        fx(v.getLocation().add(0.0, 1.0, 0.0), Particle.WAX_ON, 14);
                        v.getWorld().playSound(v.getLocation(), Sound.BLOCK_AMETHYST_CLUSTER_BREAK, 0.8F, 1.3F);

                        for (LivingEntity oxx : this.ao(pl, v.getLocation(), 3.0, v)) {
                           this.ferir(pl, oxx, 3.0);
                        }
                     }
                     break;
                  case GOBLIN:
                     double c = t == 1 ? 0.25 : 0.4;
                     if (chance(c)) {
                        this.efeito(v, PotionEffectType.POISON, 80, t >= 3 ? 1 : 0);
                     }

                     if (t >= 3 && cheio && chance(0.2)) {
                        this.roubar(pl, v);
                     }
                     break;
                  case ELFO_SOMBRIO:
                     boolean costas = pelasCostas(pl, v);
                     boolean escuro = pl.getLocation().getBlock().getLightLevel() <= 7;
                     boolean critico = t == 1 ? costas : costas || escuro;
                     if (critico && cheio) {
                        e.setDamage(e.getDamage() * (t == 1 ? 1.6 : (t == 2 ? 1.8 : 2.2)));
                        fx(v.getLocation().add(0.0, 1.0, 0.0), Particle.ENCHANTED_HIT, 10);
                        if (t >= 2) {
                           this.efeito(v, PotionEffectType.BLINDNESS, 40, 0);
                        }
                     }
                     break;
                  case ORC:
                     this.quebrarEscudo(v, 100);
                     if (t >= 2 && cheio) {
                        Vector dir = pl.getLocation().getDirection().setY(0).normalize();

                        for (LivingEntity ox : this.ao(pl, pl.getLocation(), 3.5, v)) {
                           Vector d = ox.getLocation().toVector().subtract(pl.getLocation().toVector()).setY(0);
                           if (d.lengthSquared() > 0.01 && dir.dot(d.normalize()) > 0.5) {
                              this.ferir(pl, ox, e.getDamage() * 0.4);
                           }
                        }

                        fx(pl.getLocation().add(dir.multiply(1.5)).add(0.0, 1.0, 0.0), Particle.SWEEP_ATTACK, 3);
                        this.sangrar(pl, v, 4);
                     }
                     break;
                  case MEIO_GIGANTE:
                     this.efeito(v, PotionEffectType.SLOWNESS, 60, 0);
                     if (t >= 2 && cheio) {
                        fx(v.getLocation(), Particle.CLOUD, 30);
                        v.getWorld().playSound(v.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 0.5F, 0.6F);

                        for (LivingEntity o : this.ao(pl, v.getLocation(), 3.0, v)) {
                           this.ferir(pl, o, e.getDamage() * 0.4);
                           Vector d = o.getLocation().toVector().subtract(v.getLocation().toVector()).setY(0);
                           if (d.lengthSquared() > 0.01) {
                              o.setVelocity(d.normalize().multiply(0.7).setY(t >= 3 ? 0.9 : 0.3));
                           }
                        }

                        if (t >= 3) {
                           Bukkit.getScheduler().runTask(this.p, () -> {
                              if (v.isValid()) {
                                 v.setVelocity(v.getVelocity().setY(0.9));
                              }
                           });
                        }
                     }
                     break;
                  case DRACONIANO:
                     v.setFireTicks(Math.max(v.getFireTicks(), t == 1 ? 60 : 100));
                     if (t >= 3 && cheio) {
                        fx(v.getLocation().add(0.0, 1.0, 0.0), Particle.FLAME, 25);

                        for (LivingEntity ox : this.ao(pl, v.getLocation(), 3.0, v)) {
                           this.ferir(pl, ox, 2.0);
                           ox.setFireTicks(Math.max(ox.getFireTicks(), 60));
                        }
                     }
                     break;
                  case MORTO_VIVO:
                     if (t >= 2 && cheio) {
                        for (LivingEntity ox : this.ao(pl, v.getLocation(), 2.5, v)) {
                           this.ferir(pl, ox, e.getDamage() * 0.5);
                        }

                        fx(v.getLocation().add(0.0, 1.0, 0.0), Particle.SWEEP_ATTACK, 2);
                     }

                     if (t >= 3) {
                        this.efeito(v, PotionEffectType.WITHER, 60, 1);
                     }
                     break;
                  case TRITAO:
                     if (pl.isInWater()) {
                        e.setDamage(e.getDamage() + 2.5);
                     }

                     if (t >= 3) {
                        this.raio(pl, v, e);
                     }
                     break;
                  case LICANTROPO:
                     boolean fera = "sim".equals(pl.getPersistentDataContainer().get(this.kFera, PersistentDataType.STRING));
                     if (Racas.noite(pl)) {
                        e.setDamage(e.getDamage() + (t == 1 ? 2 : 3));
                     }

                     if (t >= 3 && fera) {
                        e.setDamage(e.getDamage() + 5.0);
                     }

                     if (t >= 2 && cheio) {
                        this.sangrar(pl, v, 3);
                     }

                     if (t >= 3) {
                        this.roubarVida(pl, e.getDamage(), 0.15);
                     }
                     break;
                  case VAMPIRO:
                     if (cheio) {
                        this.sangrar(pl, v, 3);
                     }

                     if (t >= 2) {
                        this.roubarVida(pl, e.getDamage(), t == 2 ? 0.15 : 0.25);
                     }
                     break;
                  case MUMIA:
                     this.efeito(v, PotionEffectType.HUNGER, 100, t >= 2 ? 1 : 0);
                     this.efeito(v, PotionEffectType.BLINDNESS, 20, 0);
                     if (t >= 2) {
                        this.efeito(v, PotionEffectType.WEAKNESS, 80, 0);

                        for (LivingEntity ox : this.ao(pl, v.getLocation(), 3.0, v)) {
                           this.efeito(ox, PotionEffectType.HUNGER, 100, 1);
                           this.efeito(ox, PotionEffectType.WEAKNESS, 80, 0);
                        }
                     }

                     if (t >= 3 && cheio && chance(0.2) && !this.espera(pl, "areia", 12000L)) {
                        this.tempestade(pl, v.getLocation());
                     }
                     break;
                  case SACI:
                     if (!pl.isOnGround() && cheio) {
                        e.setDamage(e.getDamage() * 1.2);
                     }

                     this.efeito(pl, PotionEffectType.SPEED, 40, 0);
                     if (t >= 2 && cheio) {
                        Vector emp = v.getLocation().toVector().subtract(pl.getLocation().toVector()).setY(0);
                        if (emp.lengthSquared() > 0.01) {
                           v.setVelocity(v.getVelocity().add(emp.normalize().multiply(0.45).setY(0.25)));
                        }
                     }

                     if (t >= 3 && cheio && !this.espera(pl, "saci_vento", 4000L)) {
                        this.rajada(pl, v.getLocation());
                     }
                     break;
                  case ANANSI:
                     if (v.hasPotionEffect(PotionEffectType.SLOWNESS)) {
                        e.setDamage(e.getDamage() * (t >= 3 ? 1.25 : 1.15));
                     }

                     this.efeito(v, PotionEffectType.SLOWNESS, 50, t >= 2 ? 1 : 0);
                     if (t >= 2 && chance(0.35)) {
                        this.efeito(v, PotionEffectType.POISON, 60, 0);
                     }
                     break;
                  case VALHALLA:
                     if (t >= 2 && cheio) {
                        this.quebrarEscudo(v, 80);
                     }

                     if (cheio && !this.espera(pl, "valhalla_aura", 5000L)) {
                        this.efeito(pl, PotionEffectType.RESISTANCE, 60, 0);
                        if (t >= 2) {
                           for (Player al : pl.getWorld().getPlayers()) {
                              if (al != pl && al.getLocation().distanceSquared(pl.getLocation()) <= 64.0 && !this.p.combate.pode(pl, al)) {
                                 this.efeito(al, PotionEffectType.ABSORPTION, 80, 0);
                              }
                           }
                        }
                     }
                     break;
                  case ARBOREO:
                     this.efeito(v, PotionEffectType.SLOWNESS, 40, 0);
                     if (cheio && !this.espera(pl, "arboreo_seiva", 4000L)) {
                        Bukkit.getScheduler().runTaskLater(this.p, () -> {
                           if (pl.isOnline() && !pl.isDead()) {
                              double max = pl.getAttribute(Attribute.MAX_HEALTH).getValue();
                              pl.setHealth(Math.min(max, pl.getHealth() + (t >= 3 ? 3.0 : 2.0)));
                              fx(pl.getLocation().add(0.0, 1.0, 0.0), Particle.HAPPY_VILLAGER, 8);
                           }
                        }, 30L);
                     }
               }
            }
         }
      }
   }

   private void quebrarEscudo(LivingEntity v, int ticks) {
      if (v instanceof Player o && o.isBlocking()) {
         o.setCooldown(Material.SHIELD, ticks);
         o.getWorld().playSound(o.getLocation(), Sound.ITEM_SHIELD_BREAK, 1.0F, 1.0F);
      }
   }

   private void roubar(Player pl, LivingEntity v) {
      Material[] valiosos = new Material[]{Material.EMERALD, Material.GOLD_INGOT, Material.GOLD_NUGGET};
      if (v instanceof Player o) {
         for (Material m : valiosos) {
            int slot = o.getInventory().first(m);
            if (slot >= 0) {
               ItemStack it = o.getInventory().getItem(slot);
               it.setAmount(it.getAmount() - 1);
               pl.getInventory().addItem(new ItemStack[]{new ItemStack(m, 1)}).values().forEach(s -> pl.getWorld().dropItem(pl.getLocation(), s));
               BarraAcao.enviar(pl, Component.text("Você surrupiou 1 " + m.name().toLowerCase(Locale.ROOT).replace('_', ' ') + "!", NamedTextColor.GOLD));
               return;
            }
         }
      } else if (v instanceof Enemy) {
         v.getWorld().dropItemNaturally(v.getLocation(), new ItemStack(Material.GOLD_NUGGET, 1 + (int)(Math.random() * 2.0)));
      }
   }

   private void tempestade(Player pl, Location c) {
      int[] n = new int[]{0};
      c.getWorld().playSound(c, Sound.WEATHER_RAIN_ABOVE, 1.0F, 0.5F);
      Bukkit.getScheduler().runTaskTimer(this.p, t -> {
         if (++n[0] <= 6 && pl.isOnline()) {
            c.getWorld().spawnParticle(Particle.WHITE_ASH, c.clone().add(0.0, 1.0, 0.0), 120, 2.5, 1.2, 2.5, 0.05);

            for (LivingEntity o : this.ao(pl, c, 4.0, null)) {
               this.efeito(o, PotionEffectType.BLINDNESS, 40, 0);
               this.efeito(o, PotionEffectType.WITHER, 40, 0);
               this.ferir(pl, o, 1.0);
            }
         } else {
            t.cancel();
         }
      }, 0L, 10L);
   }

   private void raio(Player pl, LivingEntity v, EntityDamageByEntityEvent e) {
      boolean molhado = v.isInWater() || v.getWorld().hasStorm() && v.getLocation().getBlock().getLightFromSky() >= 14;
      if (molhado && chance(0.3) && !this.espera(pl, "raio", 5000L)) {
         v.getWorld().strikeLightningEffect(v.getLocation());
         e.setDamage(e.getDamage() + 4.0);
      }
   }

   private void tridente(EntityDamageByEntityEvent e, Trident tr, LivingEntity v) {
      PassivasArmas.Em a = this.arma(tr.getItemStack());
      if (a != null) {
         double dano = ArmasRaciais.perfil(a.r()).dano(a.t());
         if (tr.getShooter() instanceof Player pl) {
            if (pl.isInWater() || v.isInWater()) {
               dano += 2.5;
            }

            e.setDamage(dano);
            if (a.t() >= 3) {
               this.raio(pl, v, e);
            }
         } else {
            e.setDamage(dano);
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void disparo(EntityShootBowEvent e) {
      if (e.getEntity() instanceof Player pl && e.getProjectile() instanceof AbstractArrow a) {
         PassivasArmas.Em em = this.arma(e.getBow());
         if (em != null && em.r() == Raca.ELFO) {
            int t = em.t();
            a.setDamage(ArmasRaciais.perfil(Raca.ELFO).dano(t) / 3.0);
            a.getPersistentDataContainer().set(this.kFlecha, PersistentDataType.INTEGER, t);
            a.setGravity(false);
            if (t >= 2) {
               a.setPierceLevel(Math.max(1, a.getPierceLevel()));
            }

            if (t >= 3) {
               e.setConsumeItem(false);
               a.setPickupStatus(PickupStatus.CREATIVE_ONLY);
               pl.updateInventory();
            }

            Bukkit.getScheduler().runTaskLater(this.p, () -> {
               if (a.isValid() && !a.isInBlock()) {
                  a.remove();
               }
            }, t == 1 ? 50L : 70L);
         }
      }
   }

   private void flechaAcertou(EntityDamageByEntityEvent e, AbstractArrow a) {
      int t = a.getPersistentDataContainer().getOrDefault(this.kFlecha, PersistentDataType.INTEGER, 1);
      if (t >= 3 && a.getShooter() instanceof Player pl) {
         this.rajada(pl, e.getEntity().getLocation());
      }
   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void flechaBloco(ProjectileHitEvent e) {
      if (e.getHitBlock() != null && e.getEntity() instanceof AbstractArrow a && a.getShooter() instanceof Player pl) {
         if (a.getPersistentDataContainer().getOrDefault(this.kFlecha, PersistentDataType.INTEGER, 0) >= 3) {
            this.rajada(pl, a.getLocation());
            a.remove();
         }
      }
   }

   private void rajada(Player pl, Location c) {
      c.getWorld().spawnParticle(Particle.GUST, c.clone().add(0.0, 0.5, 0.0), 3, 0.5, 0.3, 0.5, 0.0);
      c.getWorld().playSound(c, Sound.ENTITY_BREEZE_WIND_BURST, 0.8F, 1.1F);

      for (LivingEntity o : this.ao(pl, c, 3.0, null)) {
         Vector d = o.getLocation().toVector().subtract(c.toVector()).setY(0);
         if (d.lengthSquared() < 0.01) {
            d = new Vector(0, 0, 0);
         }

         o.setVelocity(o.getVelocity().add((d.lengthSquared() > 0.0 ? d.normalize().multiply(0.9) : d).setY(0.5)));
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH
   )
   public void varinha(PlayerInteractEvent e) {
      if (e.getHand() == EquipmentSlot.HAND && (e.getAction() == Action.RIGHT_CLICK_AIR || e.getAction() == Action.RIGHT_CLICK_BLOCK)) {
         Player pl = e.getPlayer();
         PassivasArmas.Em a = this.naMao(pl);
         if (a != null && (a.r() == Raca.FADA || a.r() == Raca.GNOMO || a.r() == Raca.KITSUNE) && this.p.aventura.jogando(pl)) {
            e.setCancelled(true);
            if (!pl.hasCooldown(Material.BLAZE_ROD)) {
               int t = a.t();
               if (a.r() == Raca.KITSUNE) {
                  int cdTicks = t == 1 ? 26 : (t == 2 ? 24 : (t == 3 ? 22 : 20));
                  pl.setCooldown(Material.BLAZE_ROD, cdTicks);
                  double alcance = t == 1 ? 14.0 : (t == 2 ? 18.0 : (t == 3 ? 21.0 : 24.0));
                  double dano = ArmasRaciais.perfil(Raca.KITSUNE).dano(t);
                  Location olho = pl.getEyeLocation();
                  Vector dir = olho.getDirection();
                  RayTraceResult hit = pl.getWorld()
                     .rayTrace(
                        olho,
                        dir,
                        alcance,
                        FluidCollisionMode.NEVER,
                        true,
                        0.45,
                        en -> en instanceof LivingEntity le && le != pl && !this.aliados.containsKey(le.getUniqueId()) && this.p.combate.pode(pl, le)
                     );
                  double dist = hit == null ? alcance : hit.getHitPosition().distance(olho.toVector());

                  for (double d = 1.0; d < dist; d += 0.6) {
                     pl.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, olho.clone().add(dir.clone().multiply(d)), 1, 0.0, 0.0, 0.0, 0.0);
                  }

                  pl.getWorld().playSound(olho, Sound.ENTITY_BLAZE_SHOOT, 0.8F, 1.4F);
                  if (hit != null && hit.getHitEntity() instanceof LivingEntity alvo) {
                     this.ferir(pl, alvo, dano);
                     this.p.aventura.marcarCombate(pl);
                     fx(alvo.getLocation().add(0.0, 1.0, 0.0), Particle.FLAME, 10);
                     if (t >= 3) {
                        this.efeito(alvo, PotionEffectType.BLINDNESS, 30, 0);
                     }

                     if (t >= 4) {
                        alvo.setFireTicks(Math.max(alvo.getFireTicks(), 60));
                     }
                  }
               } else if (a.r() == Raca.GNOMO) {
                  int cdTicks = t == 1 ? 24 : (t == 2 ? 22 : (t == 3 ? 20 : 18));
                  pl.setCooldown(Material.BLAZE_ROD, cdTicks);
                  long agora = System.currentTimeMillis();
                  long ult = this.cargaTelurica.getOrDefault(pl.getUniqueId(), 0L);
                  boolean carregado = t >= 2 && ult > 0L && agora - ult >= 3000L;
                  this.cargaTelurica.put(pl.getUniqueId(), agora);
                  double alcance = t == 1 ? 12.0 : (t == 2 ? 14.0 : (t == 3 ? 17.0 : 20.0));
                  double base = ArmasRaciais.perfil(Raca.GNOMO).dano(t);
                  double mult = !carregado ? 1.0 : (t == 2 ? 1.25 : (t == 3 ? 1.35 : 1.5));
                  double dano = base * mult;
                  Location olho = pl.getEyeLocation();
                  Vector dir = olho.getDirection();
                  RayTraceResult hit = pl.getWorld()
                     .rayTrace(
                        olho,
                        dir,
                        alcance,
                        FluidCollisionMode.NEVER,
                        true,
                        0.4,
                        en -> en instanceof LivingEntity le && le != pl && !this.aliados.containsKey(le.getUniqueId()) && this.p.combate.pode(pl, le)
                     );
                  double dist = hit == null ? alcance : hit.getHitPosition().distance(olho.toVector());
                  Particle trilha = carregado ? Particle.WAX_ON : Particle.CRIT;

                  for (double d = 1.0; d < dist; d += 0.6) {
                     pl.getWorld().spawnParticle(trilha, olho.clone().add(dir.clone().multiply(d)), carregado ? 2 : 1, 0.0, 0.0, 0.0, 0.0);
                  }

                  pl.getWorld()
                     .playSound(olho, carregado ? Sound.BLOCK_AMETHYST_CLUSTER_BREAK : Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.0F, carregado ? 1.1F : 1.5F);
                  if (carregado) {
                     BarraAcao.enviar(pl, Component.text("✦ Carga Telúrica disparada!", NamedTextColor.GOLD));
                  }

                  if (hit != null && hit.getHitEntity() instanceof LivingEntity alvo) {
                     this.ferir(pl, alvo, dano);
                     this.p.aventura.marcarCombate(pl);
                     fx(alvo.getLocation().add(0.0, 1.0, 0.0), Particle.WAX_ON, carregado ? 16 : 8);
                     if (carregado) {
                        if (t == 2) {
                           Vector emp = dir.clone().setY(0);
                           if (emp.lengthSquared() > 0.01) {
                              alvo.setVelocity(alvo.getVelocity().add(emp.normalize().multiply(0.45).setY(0.2)));
                           }
                        } else {
                           this.efeito(alvo, PotionEffectType.SLOWNESS, 40, 0);
                        }

                        if (t >= 4) {
                           for (LivingEntity o : this.ao(pl, alvo.getLocation(), 2.0, alvo)) {
                              this.ferir(pl, o, dano * 0.4);
                              fx(o.getLocation().add(0.0, 1.0, 0.0), Particle.CRIT, 6);
                           }
                        }
                     }
                  }
               } else {
                  pl.setCooldown(Material.BLAZE_ROD, t == 1 ? 26 : (t == 2 ? 24 : (t == 3 ? 22 : 20)));
                  double alcanceFada = t == 1 ? 14.0 : (t == 2 ? 18.0 : (t == 3 ? 21.0 : 24.0));
                  double dano = ArmasRaciais.perfil(Raca.FADA).dano(t);
                  Location olho = pl.getEyeLocation();
                  Vector dir = olho.getDirection();
                  RayTraceResult hit = pl.getWorld()
                     .rayTrace(
                        olho,
                        dir,
                        alcanceFada,
                        FluidCollisionMode.NEVER,
                        true,
                        t >= 3 ? 1.1 : 0.35,
                        en -> en instanceof LivingEntity le && le != pl && !this.aliados.containsKey(le.getUniqueId()) && this.p.combate.pode(pl, le)
                     );
                  double dist = hit == null ? alcanceFada : hit.getHitPosition().distance(olho.toVector());

                  for (double d = 1.0; d < dist; d += 0.6) {
                     pl.getWorld().spawnParticle(Particle.END_ROD, olho.clone().add(dir.clone().multiply(d)), 1, 0.0, 0.0, 0.0, 0.0);
                  }

                  pl.getWorld().playSound(olho, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.0F, 1.6F);
                  if (t >= 3) {
                     this.curarAliados(pl);
                  }

                  if (hit != null && hit.getHitEntity() instanceof LivingEntity alvo) {
                     this.ferir(pl, alvo, dano);
                     this.p.aventura.marcarCombate(pl);
                     fx(alvo.getLocation().add(0.0, 1.0, 0.0), Particle.WAX_OFF, 10);
                     if (t >= 4) {
                        int extras = 0;

                        for (LivingEntity o : this.ao(pl, alvo.getLocation(), 6.0, alvo)) {
                           if (extras++ >= 2) {
                              break;
                           }

                           Location de = alvo.getLocation().add(0.0, 1.0, 0.0);
                           Vector v = o.getLocation().add(0.0, 1.0, 0.0).toVector().subtract(de.toVector());

                           for (double d = 0.0; d < v.length(); d += 0.5) {
                              pl.getWorld().spawnParticle(Particle.END_ROD, de.clone().add(v.clone().normalize().multiply(d)), 1, 0.0, 0.0, 0.0, 0.0);
                           }

                           this.ferir(pl, o, dano * 0.5);
                        }

                        this.p.poderes.adiantarRecarga(pl, 2000L);
                     }
                  }
               }
            }
         }
      }
   }

   private boolean ehInimigo(Player pl, Player o) {
      if (pl.equals(o)) {
         return false;
      } else if (this.p.duelos != null && this.p.duelos.duelando(pl, o)) {
         return true;
      } else if (this.p.contratos != null && this.p.contratos.emLutaTorneio(pl, o)) {
         return true;
      } else {
         Dados.Reino ra = this.p.armazem.reinoDe(pl.getUniqueId());
         Dados.Reino rb = this.p.armazem.reinoDe(o.getUniqueId());
         return ra != null && rb != null && !ra.id.equals(rb.id) && this.p.armazem.relacao(ra.id, rb.id) == Mundo.Relacao.GUERRA;
      }
   }

   private void curarAliados(Player pl) {
      for (Player o : pl.getWorld().getPlayers()) {
         if (!o.isDead() && o.getGameMode() != GameMode.SPECTATOR && o.getLocation().distanceSquared(pl.getLocation()) <= 100.0 && !this.ehInimigo(pl, o)) {
            AttributeInstance attr = o.getAttribute(Attribute.MAX_HEALTH);
            if (attr != null) {
               double max = attr.getValue();
               if (o.getHealth() < max) {
                  o.setHealth(Math.min(max, o.getHealth() + 2.0));
                  o.getWorld().spawnParticle(Particle.HEART, o.getLocation().add(0.0, 1.4, 0.0), 4, 0.3, 0.3, 0.3, 0.0);
               }
            }
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH
   )
   public void abate(EntityDeathEvent e) {
      Player pl = e.getEntity().getKiller();
      if (pl != null) {
         PassivasArmas.Em a = this.naMao(pl);
         if (a != null) {
            int t = a.t();
            switch (a.r()) {
               case HUMANO:
                  e.setDroppedExp((int)Math.round(e.getDroppedExp() * (t == 1 ? 1.15 : 1.25)));
                  if (t >= 3) {
                     this.efeito(pl, PotionEffectType.STRENGTH, 120, 0);
                     this.efeito(pl, PotionEffectType.RESISTANCE, 120, 0);
                  }
               case ANAO:
               case GNOMO:
               case GOBLIN:
               case MEIO_GIGANTE:
               case DRACONIANO:
               default:
                  break;
               case ELFO_SOMBRIO:
                  if (t >= 3) {
                     this.p.poderes.adiantarRecarga(pl, -1L);
                     BarraAcao.enviar(pl, Component.text("Manto Sombrio pronto de novo.", NamedTextColor.DARK_PURPLE));
                  }
                  break;
               case ORC:
                  if (t >= 3 && this.p.poderes.estenderFuria(pl, 4000L)) {
                     BarraAcao.enviar(pl, Component.text("A Fúria se estende!", NamedTextColor.RED));
                  }
                  break;
               case MORTO_VIVO:
                  double max = pl.getAttribute(Attribute.MAX_HEALTH).getValue();
                  pl.setHealth(Math.min(max, pl.getHealth() + (t == 1 ? 2 : 3)));
                  if (t >= 3 && chance(0.3) && this.aliadosDe(pl) < 2L) {
                     this.erguer(pl, e.getEntity().getLocation());
                  }
            }
         }
      }
   }

   private long aliadosDe(Player pl) {
      return this.aliados.values().stream().filter(pl.getUniqueId()::equals).count();
   }

   private void erguer(Player pl, Location l) {
      Skeleton s = l.getWorld().spawn(l, Skeleton.class, sk -> {
         sk.customName(Component.text("Esqueleto de " + pl.getName(), NamedTextColor.GRAY));
         sk.setCustomNameVisible(false);
         sk.setPersistent(false);
         sk.setRemoveWhenFarAway(true);
         sk.getPersistentDataContainer().set(this.kAliado, PersistentDataType.STRING, pl.getUniqueId().toString());
         sk.getEquipment().setHelmet(new ItemStack(Material.LEATHER_HELMET));
         sk.getEquipment().setHelmetDropChance(0.0F);
         sk.getEquipment().setItemInMainHandDropChance(0.0F);
      });
      this.p.invocacoes.registrar(s, pl, 600);
      this.aliados.put(s.getUniqueId(), pl.getUniqueId());
      fx(l.clone().add(0.0, 1.0, 0.0), Particle.SOUL, 15);
      Bukkit.getScheduler().runTaskLater(this.p, () -> {
         this.aliados.remove(s.getUniqueId());
         if (s.isValid()) {
            fx(s.getLocation().add(0.0, 1.0, 0.0), Particle.SMOKE, 10);
            s.remove();
         }
      }, 600L);
   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void alvoDoAliado(EntityTargetLivingEntityEvent e) {
      UUID dono = this.aliados.get(e.getEntity().getUniqueId());
      if (dono == null) {
         if (e.getTarget() != null && this.aliados.containsKey(e.getTarget().getUniqueId()) && !(e.getEntity() instanceof Player)) {
            e.setCancelled(true);
         }
      } else {
         Player pl = Bukkit.getPlayer(dono);
         if (pl == null
            || e.getTarget() == null
            || !(e.getTarget() instanceof Enemy) && !(e.getTarget() instanceof Player)
            || !this.p.combate.pode(pl, e.getTarget())) {
            e.setCancelled(true);
         }
      }
   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void aliadoAtaca(EntityDamageByEntityEvent e) {
      Entity atacante = e.getDamager() instanceof Projectile pr && pr.getShooter() instanceof Entity en ? en : e.getDamager();
      UUID dono = this.aliados.get(atacante.getUniqueId());
      if (dono != null) {
         Player pl = Bukkit.getPlayer(dono);
         if (pl == null || !(e.getEntity() instanceof LivingEntity v && this.p.combate.pode(pl, v))) {
            e.setCancelled(true);
         }
      }
   }

   @EventHandler
   public void aliadoMorreu(EntityDeathEvent e) {
      if (this.aliados.remove(e.getEntity().getUniqueId()) != null) {
         e.getDrops().clear();
         e.setDroppedExp(0);
      }
   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void donoAtacou(EntityDamageByEntityEvent e) {
      if (e.getDamager() instanceof Player pl && e.getEntity() instanceof LivingEntity v && !this.aliados.isEmpty()) {
         for (Entry<UUID, UUID> en : this.aliados.entrySet()) {
            if (en.getValue().equals(pl.getUniqueId()) && Bukkit.getEntity(en.getKey()) instanceof Skeleton s && this.p.combate.pode(pl, v)) {
               s.setTarget(v);
            }
         }
      }
   }

   @EventHandler(
      ignoreCancelled = true
   )
   public void mirarBloco(PlayerInteractEvent e) {
      if (e.getAction() == Action.LEFT_CLICK_BLOCK && e.getBlockFace() != null) {
         this.faces.put(e.getPlayer().getUniqueId(), e.getBlockFace());
      }
   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void colocou(BlockPlaceEvent e) {
      if (joia(e.getBlockPlaced().getType())) {
         this.colocados.add(chave(e.getBlockPlaced()));
      }
   }

   private static String chave(Block b) {
      return b.getWorld().getName() + "," + b.getX() + "," + b.getY() + "," + b.getZ();
   }

   private static boolean joia(Material m) {
      return switch (m) {
         case STONE, DEEPSLATE, TUFF, GRANITE, DIORITE, ANDESITE, CALCITE, GRAVEL, CLAY, DIRT, COARSE_DIRT, ROOTED_DIRT, MUD, SAND, RED_SAND -> true;
         default -> false;
      };
   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void quebrou(BlockBreakEvent e) {
      Player pl = e.getPlayer();
      if (pl.getGameMode() == GameMode.SURVIVAL || pl.getGameMode() == GameMode.ADVENTURE) {
         Block b = e.getBlock();
         boolean colocadoPorJogador = this.colocados.remove(chave(b));
         PassivasArmas.Em a = this.naMao(pl);
         if (this.raca(pl) == Raca.GNOMO && joia(b.getType()) && !colocadoPorJogador) {
            double c = this.p.getConfig().getDouble("racas.gnomo.olho-de-joalheiro", 0.02) * (a != null && a.r() == Raca.GNOMO ? 2 : 1);
            if (chance(c)) {
               double sorte = Math.random();
               Material m = sorte < 0.5
                  ? Material.IRON_NUGGET
                  : (sorte < 0.8 ? Material.GOLD_NUGGET : (sorte < 0.95 ? Material.AMETHYST_SHARD : Material.EMERALD));
               int n = m == Material.EMERALD ? 1 : 1 + (int)(Math.random() * 3.0);
               b.getWorld().dropItemNaturally(b.getLocation().add(0.5, 0.5, 0.5), new ItemStack(m, n));
               b.getWorld().spawnParticle(Particle.WAX_ON, b.getLocation().add(0.5, 0.5, 0.5), 8, 0.3, 0.3, 0.3, 0.0);
               b.getWorld().playSound(b.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.7F, 1.4F);
            }
         }

         if (a != null && a.r() == Raca.ANAO && a.t() >= 3 && !this.minerando && !pl.isSneaking()) {
            ItemStack ferramenta = pl.getInventory().getItemInMainHand();
            if (!b.isPreferredTool(ferramenta)) {
               return;
            }

            BlockFace f = this.faces.getOrDefault(pl.getUniqueId(), BlockFace.UP);
            this.minerando = true;

            try {
               for (int i = -1; i <= 1; i++) {
                  for (int j = -1; j <= 1; j++) {
                     if (i != 0 || j != 0) {
                        Block o = switch (f) {
                           case UP, DOWN -> b.getRelative(i, 0, j);
                           case NORTH, SOUTH -> b.getRelative(i, j, 0);
                           default -> b.getRelative(0, i, j);
                        };
                        if (!o.getType().isAir()
                           && !o.isLiquid()
                           && !(o.getType().getHardness() < 0.0F)
                           && !(o.getType().getHardness() > 50.0F)
                           && o.isPreferredTool(ferramenta)) {
                           BlockBreakEvent ev = new BlockBreakEvent(o, pl);
                           if (ev.callEvent()) {
                              if (ev.isDropItems()) {
                                 o.breakNaturally(ferramenta, true);
                              } else {
                                 o.setType(Material.AIR);
                              }

                              if (ev.getExpToDrop() > 0) {
                                 o.getWorld().spawn(o.getLocation().add(0.5, 0.5, 0.5), ExperienceOrb.class, x -> x.setExperience(ev.getExpToDrop()));
                              }
                           }
                        }
                     }
                  }
               }
            } finally {
               this.minerando = false;
            }
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void esquiva(EntityDamageByEntityEvent e) {
      if (!this.extra && e.getEntity() instanceof Player pl && this.raca(pl) == Raca.GNOMO) {
         DamageCause c = e.getCause();
         if (c == DamageCause.ENTITY_ATTACK || c == DamageCause.PROJECTILE || c == DamageCause.ENTITY_SWEEP_ATTACK) {
            if (chance(this.p.getConfig().getDouble("racas.gnomo.esquiva", 0.12))) {
               e.setCancelled(true);
               pl.getWorld().spawnParticle(Particle.CLOUD, pl.getLocation().add(0.0, 0.6, 0.0), 6, 0.2, 0.2, 0.2, 0.02);
               BarraAcao.enviar(pl, Component.text("Esquivou!", NamedTextColor.GREEN));
            }
         }
      }
   }

   private void tique() {
      for (Player pl : Bukkit.getOnlinePlayers()) {
         PassivasArmas.Em a = this.naMao(pl);
         if (a != null && this.p.aventura.jogando(pl)) {
            switch (a.r()) {
               case GNOMO:
                  if (a.t() >= 3) {
                     this.minerios(pl);
                  }
                  break;
               case DRACONIANO:
                  if (a.t() >= 3 && quente(pl)) {
                     this.efeito(pl, PotionEffectType.REGENERATION, 60, 0);
                  }
                  break;
               case TRITAO:
                  if (a.t() >= 3 && pl.isInWater()) {
                     this.efeito(pl, PotionEffectType.DOLPHINS_GRACE, 60, 0);
                  }
                  break;
               case VAMPIRO:
                  if (a.t() >= 3 && Racas.noite(pl)) {
                     this.efeito(pl, PotionEffectType.SPEED, 60, 1);
                  }
                  break;
               case ELFO:
                  this.efeito(pl, PotionEffectType.SPEED, 60, 0);
            }
         }
      }

      long agora = System.currentTimeMillis();
      this.esperas.values().removeIf(v -> v < agora);
   }

   private void minerios(Player pl) {
      Location c = pl.getLocation();
      int mostrados = 0;

      for (int x = -5; x <= 5 && mostrados < 24; x++) {
         for (int y = -4; y <= 4 && mostrados < 24; y++) {
            for (int z = -5; z <= 5 && mostrados < 24; z++) {
               Block b = c.getWorld().getBlockAt(c.getBlockX() + x, c.getBlockY() + y, c.getBlockZ() + z);
               if (b.getType().name().endsWith("_ORE") || b.getType() == Material.ANCIENT_DEBRIS || b.getType() == Material.AMETHYST_CLUSTER) {
                  pl.spawnParticle(Particle.WAX_ON, b.getLocation().add(0.5, 0.5, 0.5), 3, 0.3, 0.3, 0.3, 0.0);
                  mostrados++;
               }
            }
         }
      }
   }

   private record Em(Raca r, int t) {
   }
}
