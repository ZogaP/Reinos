package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.ItemLore;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.DyeColor;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Axolotl;
import org.bukkit.entity.Cat;
import org.bukkit.entity.CaveSpider;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Fox;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Monster;
import org.bukkit.entity.Parrot;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.Wolf;
import org.bukkit.entity.Cat.Type;
import org.bukkit.entity.ItemDisplay.ItemDisplayTransform;
import org.bukkit.entity.Parrot.Variant;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class Pets implements Listener, CommandExecutor, TabCompleter {
   private final ReinosPlugin p;
   private final File arquivo;
   public final NamespacedKey kPet;
   private final Map<UUID, Pets.DadosPet> dados = new HashMap<>();
   private final Map<UUID, UUID> entidadeAtiva = new HashMap<>();
   private final Map<UUID, UUID> visual = new HashMap<>();
   private final Map<UUID, Pets.TipoPet> visualTipo = new HashMap<>();
   private final Map<UUID, double[]> anim = new HashMap<>();
   private final Map<UUID, Long> descansoAte = new HashMap<>();
   private final Map<UUID, Long> cdVampiro = new HashMap<>();

   public Pets(ReinosPlugin p) {
      this.p = p;
      this.arquivo = new File(p.getDataFolder(), "pets.yml");
      this.kPet = new NamespacedKey(p, "pet_dono");
   }

   public void iniciar() {
      this.carregar();
      this.reembolsarComprasAntigas();
      Bukkit.getPluginManager().registerEvents(this, this.p);
      Bukkit.getScheduler().runTaskTimer(this.p, this::tique, 40L, 40L);
      Bukkit.getScheduler().runTaskTimer(this.p, this::moverVisuais, 5L, 2L);
   }

   private void reembolsarComprasAntigas() {
      int totalJogadores = 0;

      for (Entry<UUID, Pets.DadosPet> e : this.dados.entrySet()) {
         Pets.DadosPet dp = e.getValue();
         if (!dp.reembolsoFeito) {
            dp.reembolsoFeito = true;
            if (!dp.desbloqueados.isEmpty() || dp.qtdSalva > 0) {
               int qtd = Math.max(dp.desbloqueados.size(), dp.qtdSalva);
               int valor = qtd * 250;
               Dados.Jogador j = this.p.armazem.jogadores.get(e.getKey());
               if (j != null) {
                  j.coroas += valor;
                  dp.avisoReembolso = valor;
                  totalJogadores++;
               }
            }
         }
      }

      if (totalJogadores > 0) {
         this.p.armazem.salvar();
         this.salvar();
         this.p.getLogger().info("REINOS: Reembolso automático de pets concluído para " + totalJogadores + " jogador(es).");
      } else {
         this.salvar();
      }
   }

   @EventHandler
   public void entrou(PlayerJoinEvent e) {
      Pets.DadosPet dp = this.dados.get(e.getPlayer().getUniqueId());
      if (dp != null && dp.avisoReembolso > 0) {
         int val = dp.avisoReembolso;
         dp.avisoReembolso = 0;
         this.salvar();
         Bukkit.getScheduler()
            .runTaskLater(
               this.p,
               () -> {
                  if (e.getPlayer().isOnline()) {
                     e.getPlayer()
                        .sendMessage(
                           Component.text(
                              "\ud83d\udcb0 Reembolso automático: +" + val + " coroas devolvidas! Agora os Mascotes Raciais em /pet são GRATUITOS!",
                              NamedTextColor.GOLD
                           )
                        );
                  }
               },
               40L
            );
      }
   }

   public static int nivelDeXp(int xp) {
      int n = 1;

      while (n < 10 && xp >= n * n * 60) {
         n++;
      }

      return n;
   }

   public Pets.DadosPet de(UUID u) {
      return this.dados.computeIfAbsent(u, k -> new Pets.DadosPet());
   }

   public Pets.TipoPet petAtivo(Player pl) {
      if (pl != null && this.entidadeAtiva.containsKey(pl.getUniqueId())) {
         Pets.DadosPet dp = this.dados.get(pl.getUniqueId());
         return dp == null ? null : dp.ativo;
      } else {
         return null;
      }
   }

   public double multXpPet(Player pl) {
      Pets.TipoPet t = this.petAtivo(pl);
      return t != Pets.TipoPet.HUMANO && t != Pets.TipoPet.KITSUNE ? 1.0 : 1.1;
   }

   public double multSanguePet(Player pl) {
      return this.petAtivo(pl) == Pets.TipoPet.VAMPIRO ? 0.85 : 1.0;
   }

   private void invocarEntidade(Player dono, Pets.TipoPet tipo) {
      this.dispensarEntidade(dono.getUniqueId());
      Pets.DadosPet dp = this.de(dono.getUniqueId());
      int nv = nivelDeXp(dp.xp);
      Location loc = dono.getLocation().add(1.2, 0.4, 1.2);
      LivingEntity e = (LivingEntity)dono.getWorld().spawnEntity(loc, tipo.tipo);
      e.customName(Component.text(tipo.iconeTxt + " " + tipo.nome + " de " + dono.getName() + " [Nv." + nv + "]", NamedTextColor.GOLD));
      e.setCustomNameVisible(true);
      e.setRemoveWhenFarAway(false);
      e.setPersistent(false);
      e.getPersistentDataContainer().set(this.kPet, PersistentDataType.STRING, dono.getUniqueId().toString());
      if (e instanceof Ageable ag
         && (tipo == Pets.TipoPet.MEIO_GIGANTE || tipo == Pets.TipoPet.MUMIA || tipo == Pets.TipoPet.ARBOREO || tipo == Pets.TipoPet.MORTO_VIVO)) {
         ag.setBaby();
         ag.setAgeLock(true);
      }

      if (e instanceof Tameable t) {
         t.setOwner(dono);
         t.setTamed(true);
      }

      if (e instanceof Wolf w) {
         w.setCollarColor(tipo == Pets.TipoPet.LICANTROPO ? DyeColor.RED : DyeColor.BLUE);
      } else if (e instanceof Cat cat && tipo == Pets.TipoPet.ELFO_SOMBRIO) {
         cat.setCatType(Type.ALL_BLACK);
      } else if (e instanceof Fox fox) {
         fox.setFoxType(tipo == Pets.TipoPet.KITSUNE ? org.bukkit.entity.Fox.Type.SNOW : org.bukkit.entity.Fox.Type.RED);
      } else if (e instanceof Parrot pa) {
         pa.setVariant(tipo == Pets.TipoPet.ELFO ? Variant.GREEN : (tipo == Pets.TipoPet.SACI ? Variant.RED : Variant.GRAY));
      } else if (e instanceof Axolotl ax) {
         ax.setVariant(org.bukkit.entity.Axolotl.Variant.CYAN);
      } else if (e instanceof CaveSpider cs) {
         cs.setTarget(null);
      }
      double esc = switch (tipo) {
         case ANAO -> 0.42;
         default -> 0.85;
         case MORTO_VIVO, MUMIA, ARBOREO -> 0.65;
         case VAMPIRO -> 1.15;
         case ANANSI -> 0.55;
      };
      AttributeInstance sc = e.getAttribute(Attribute.SCALE);
      if (sc != null) {
         sc.setBaseValue(esc);
      }

      this.entidadeAtiva.put(dono.getUniqueId(), e.getUniqueId());
      this.criarVisual(e, tipo, dono.getUniqueId());
   }

   private static float escalaModelo(Pets.TipoPet t) {
      return switch (t) {
         case ANAO, ORC, MORTO_VIVO, LICANTROPO -> 1.1F;
         case GNOMO, ELFO, FADA, SACI, VALHALLA -> 0.75F;
         default -> 1.0F;
         case GOBLIN, TRITAO, VAMPIRO, ANANSI -> 0.85F;
         case MEIO_GIGANTE, MUMIA -> 1.25F;
      };
   }

   private void criarVisual(LivingEntity pet, Pets.TipoPet tipo, UUID dono) {
      if (this.p.getConfig().getBoolean("pets.modelo-3d", true)) {
         float s = escalaModelo(tipo);
         ItemStack it = new ItemStack(Material.PAPER);
         it.setData(DataComponentTypes.ITEM_MODEL, Key.key("reinos", "pets/" + tipo.name().toLowerCase(Locale.ROOT)));
         Location l = pet.getLocation();
         l.setPitch(0.0F);
         l.setYaw(l.getYaw() + (float)this.p.getConfig().getDouble("pets.modelo-giro", 180.0));
         ItemDisplay d = pet.getWorld().spawn(l, ItemDisplay.class, x -> {
            x.setItemStack(it);
            x.setItemDisplayTransform(ItemDisplayTransform.NONE);
            x.setTransformation(new Transformation(new Vector3f(0.0F, 0.5F * s, 0.0F), new AxisAngle4f(), new Vector3f(s, s, s), new AxisAngle4f()));
            x.setTeleportDuration(2);
            x.setInterpolationDuration(2);
            x.setShadowRadius(0.35F * s);
            x.setShadowStrength(0.6F);
            x.setPersistent(false);
            x.getPersistentDataContainer().set(this.kPet, PersistentDataType.STRING, dono.toString());
         });
         pet.setInvisible(true);
         pet.setSilent(false);
         this.visual.put(pet.getUniqueId(), d.getUniqueId());
         this.visualTipo.put(pet.getUniqueId(), tipo);
      }
   }

   private void removerVisual(UUID petId) {
      UUID vid = this.visual.remove(petId);
      this.visualTipo.remove(petId);
      this.anim.remove(petId);
      if (vid != null) {
         Entity v = Bukkit.getEntity(vid);
         if (v != null) {
            v.remove();
         }
      }
   }

   private void moverVisuais() {
      if (!this.visual.isEmpty()) {
         float giro = (float)this.p.getConfig().getDouble("pets.modelo-giro", 180.0);
         Iterator<Entry<UUID, UUID>> itv = this.visual.entrySet().iterator();

         while (itv.hasNext()) {
            Entry<UUID, UUID> en = itv.next();
            Entity pet = Bukkit.getEntity(en.getKey());
            Entity v = Bukkit.getEntity(en.getValue());
            if (pet != null && pet.isValid() && v != null && v.isValid()) {
               if (v instanceof ItemDisplay d && this.p.getConfig().getBoolean("pets.animacao", true)) {
                  this.animar(d, pet, this.visualTipo.get(en.getKey()));
               }

               Location l = pet.getLocation();
               float yaw = pet instanceof LivingEntity le ? le.getBodyYaw() : l.getYaw();
               l.setYaw(yaw + giro);
               l.setPitch(0.0F);
               if (!v.getWorld().equals(l.getWorld()) || v.getLocation().distanceSquared(l) > 4.0E-4 || Math.abs(v.getLocation().getYaw() - l.getYaw()) > 0.5F) {
                  v.teleport(l);
               }
            } else {
               if (v != null) {
                  v.remove();
               }

               itv.remove();
               this.visualTipo.remove(en.getKey());
               this.anim.remove(en.getKey());
            }
         }
      }
   }

   private static boolean voa(Pets.TipoPet t) {
      return t == Pets.TipoPet.DRACONIANO || t == Pets.TipoPet.ELFO || t == Pets.TipoPet.FADA || t == Pets.TipoPet.VAMPIRO;
   }

   private void animar(ItemDisplay d, Entity pet, Pets.TipoPet tipo) {
      if (tipo != null) {
         float s = escalaModelo(tipo);
         Location l = pet.getLocation();
         double[] a = this.anim.computeIfAbsent(pet.getUniqueId(), k -> new double[]{l.getX(), l.getZ(), Math.random() * 6.0});
         double andou = Math.hypot(l.getX() - a[0], l.getZ() - a[1]);
         a[0] = l.getX();
         a[1] = l.getZ();
         boolean andando = andou > 0.03;
         a[2] += voa(tipo) ? (andando ? 0.55 : 0.35) : (andando ? 0.9 : 0.22);
         double f = a[2];
         float dy = 0.0F;
         float giro = 0.0F;
         float sx = 1.0F;
         float sy = 1.0F;
         if (voa(tipo)) {
            dy = (float)(0.09 * s * Math.sin(f * 0.5) + 0.05 * s);
            giro = (float)Math.toRadians(7.0 * Math.sin(f * 0.5 + 1.2));
         } else if (andando) {
            dy = (float)(0.07 * s * Math.abs(Math.sin(f)));
            giro = (float)Math.toRadians(5.0 * Math.sin(f));
         } else {
            sy = (float)(1.0 + 0.025 * Math.sin(f * 0.6));
            sx = (float)(1.0 - 0.012 * Math.sin(f * 0.6));
         }

         d.setInterpolationDelay(0);
         d.setInterpolationDuration(2);
         d.setTransformation(
            new Transformation(
               new Vector3f(0.0F, 0.5F * s * sy + dy, 0.0F), new Quaternionf().rotateZ(giro), new Vector3f(s * sx, s * sy, s * sx), new Quaternionf()
            )
         );
      }
   }

   public void dispensarEntidade(UUID donoId) {
      UUID eid = this.entidadeAtiva.remove(donoId);
      if (eid != null) {
         this.removerVisual(eid);
         Entity en = Bukkit.getEntity(eid);
         if (en != null) {
            en.remove();
         }
      }
   }

   private void ganharXp(Player pl, int qtd) {
      Pets.DadosPet dp = this.dados.get(pl.getUniqueId());
      if (dp != null && dp.ativo != null) {
         int antes = nivelDeXp(dp.xp);
         dp.xp += qtd;
         int depois = nivelDeXp(dp.xp);
         if (depois > antes) {
            pl.sendMessage(Component.text(dp.ativo.iconeTxt + " Seu pet " + dp.ativo.nome + " subiu para o Nível " + depois + "!", NamedTextColor.GOLD));
            if (depois == 5) {
               pl.sendMessage(Component.text("\ud83c\udf92 Mochila do Pet expandida para 18 slots (/pet mochila)!", NamedTextColor.GREEN));
            }

            UUID eid = this.entidadeAtiva.get(pl.getUniqueId());
            if (eid != null && Bukkit.getEntity(eid) instanceof LivingEntity le) {
               le.customName(Component.text(dp.ativo.iconeTxt + " " + dp.ativo.nome + " de " + pl.getName() + " [Nv." + depois + "]", NamedTextColor.GOLD));
            }
         }
      }
   }

   private void tique() {
      long agora = System.currentTimeMillis();

      for (Player pl : Bukkit.getOnlinePlayers()) {
         Pets.DadosPet dp = this.dados.get(pl.getUniqueId());
         if (dp != null && dp.ativo != null) {
            Dados.Jogador j = this.p.armazem.jogadores.get(pl.getUniqueId());
            if (j != null && j.raca != null && dp.ativo.raca != j.raca) {
               this.dispensarEntidade(pl.getUniqueId());
               dp.ativo = null;
            } else if (pl.getGameMode() != GameMode.SPECTATOR && !pl.isDead()) {
               if (this.descansoAte.getOrDefault(pl.getUniqueId(), 0L) <= agora) {
                  UUID eid = this.entidadeAtiva.get(pl.getUniqueId());
                  if ((eid == null ? null : Bukkit.getEntity(eid)) instanceof LivingEntity pet && pet.isValid() && !pet.isDead()) {
                     if (!pet.getWorld().equals(pl.getWorld()) || pet.getLocation().distanceSquared(pl.getLocation()) > 256.0) {
                        pet.teleport(pl.getLocation().add(1.0, 0.5, 1.0));
                     } else if (pet instanceof Mob m && pet.getLocation().distanceSquared(pl.getLocation()) > 10.0) {
                        m.getPathfinder().moveTo(pl.getLocation(), 1.25);
                     }

                     if (dp.ativo == Pets.TipoPet.DRACONIANO) {
                        pet.getWorld().spawnParticle(Particle.FLAME, pet.getLocation().add(0.0, 0.4, 0.0), 2, 0.15, 0.15, 0.15, 0.01);
                     } else if (dp.ativo == Pets.TipoPet.VAMPIRO) {
                        pet.getWorld().spawnParticle(Particle.CRIMSON_SPORE, pet.getLocation().add(0.0, 0.3, 0.0), 2, 0.15, 0.15, 0.15, 0.01);
                     } else if (dp.ativo == Pets.TipoPet.FADA) {
                        pet.getWorld().spawnParticle(Particle.END_ROD, pet.getLocation().add(0.0, 0.3, 0.0), 1, 0.15, 0.15, 0.15, 0.01);
                     }

                     boolean noite = Racas.noite(pl) || this.p.climaLocal != null && this.p.climaLocal.emNoiteLocal(pl.getLocation());
                     switch (dp.ativo) {
                        case ANAO:
                           pl.addPotionEffect(new PotionEffect(PotionEffectType.HASTE, 80, 0, true, false, false));
                           if (pl.getLocation().getBlockY() < 50) {
                              pl.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 260, 0, true, false, false));
                           }
                           break;
                        case GNOMO:
                           pl.addPotionEffect(new PotionEffect(PotionEffectType.LUCK, 80, 0, true, false, false));
                           pl.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 80, 0, true, false, false));
                           break;
                        case ELFO:
                           pl.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 80, 0, true, false, false));
                           break;
                        case ELFO_SOMBRIO:
                           pl.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, 260, 0, true, false, false));
                           break;
                        case GOBLIN:
                           pl.addPotionEffect(new PotionEffect(PotionEffectType.LUCK, 80, 0, true, false, false));
                        case ORC:
                        case VAMPIRO:
                        case ANANSI:
                        case VALHALLA:
                        default:
                           break;
                        case MEIO_GIGANTE:
                           pl.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 80, 0, true, false, false));
                           break;
                        case DRACONIANO:
                           pl.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 80, 0, true, false, false));

                           for (Entity perto : pet.getNearbyEntities(5.0, 4.0, 5.0)) {
                              if (perto instanceof Monster m && m.getFireTicks() <= 0) {
                                 m.setFireTicks(60);
                                 break;
                              }
                           }
                           break;
                        case MORTO_VIVO:
                           if (noite) {
                              pl.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 80, 0, true, false, false));
                           }
                           break;
                        case TRITAO:
                           pl.addPotionEffect(new PotionEffect(PotionEffectType.WATER_BREATHING, 80, 0, true, false, false));
                           if (pl.isInWater()) {
                              pl.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 80, 0, true, false, false));
                           }
                           break;
                        case LICANTROPO:
                           if (noite) {
                              pl.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 80, 0, true, false, false));
                           }
                           break;
                        case FADA:
                           if (pl.getFallDistance() > 4.0F) {
                              pl.addPotionEffect(new PotionEffect(PotionEffectType.SLOW_FALLING, 60, 0, true, false, false));
                           }

                           if (this.p.aventura == null || !this.p.aventura.emCombate(pl)) {
                              pl.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 80, 0, true, false, false));
                           }
                           break;
                        case MUMIA:
                           pl.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 80, 0, true, false, false));
                           break;
                        case SACI:
                           pl.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 80, 0, true, false, false));
                           pl.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, 80, 0, true, false, false));
                           break;
                        case KITSUNE:
                           pl.addPotionEffect(new PotionEffect(PotionEffectType.LUCK, 80, 0, true, false, false));
                           pl.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 80, 0, true, false, false));
                           break;
                        case ARBOREO:
                           pl.addPotionEffect(new PotionEffect(PotionEffectType.REGENERATION, 80, 0, true, false, false));
                     }
                  } else {
                     this.invocarEntidade(pl, dp.ativo);
                  }
               }
            } else {
               this.dispensarEntidade(pl.getUniqueId());
            }
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void petNaoAtacaJogador(EntityTargetLivingEntityEvent e) {
      if (e.getEntity().getPersistentDataContainer().has(this.kPet, PersistentDataType.STRING)) {
         if (e.getTarget() instanceof Player) {
            e.setCancelled(true);
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void danoComPet(EntityDamageByEntityEvent e) {
      if (e.getDamager() instanceof Player pl) {
         Pets.TipoPet t = this.petAtivo(pl);
         if (t != null) {
            int nv = nivelDeXp(this.de(pl.getUniqueId()).xp);
            double bonusEscala = nv * 0.006;
            boolean noite = Racas.noite(pl) || this.p.climaLocal != null && this.p.climaLocal.emNoiteLocal(pl.getLocation());
            if (t != Pets.TipoPet.ORC && t != Pets.TipoPet.VALHALLA) {
               if ((t == Pets.TipoPet.ELFO_SOMBRIO || t == Pets.TipoPet.LICANTROPO || t == Pets.TipoPet.MORTO_VIVO) && noite) {
                  e.setDamage(e.getDamage() * (1.07 + bonusEscala));
               } else if (t == Pets.TipoPet.ANANSI && e.getEntity() instanceof LivingEntity vit) {
                  if (vit.hasPotionEffect(PotionEffectType.SLOWNESS)) {
                     e.setDamage(e.getDamage() * (1.06 + bonusEscala));
                  }

                  vit.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 50, 0, true, false, true));
               } else if (t == Pets.TipoPet.VAMPIRO) {
                  long agora = System.currentTimeMillis();
                  if (agora - this.cdVampiro.getOrDefault(pl.getUniqueId(), 0L) >= 5000L) {
                     this.cdVampiro.put(pl.getUniqueId(), agora);
                     AttributeInstance max = pl.getAttribute(Attribute.MAX_HEALTH);
                     if (max != null) {
                        pl.setHealth(Math.min(max.getValue(), pl.getHealth() + 1.0));
                     }
                  }
               }
            } else {
               e.setDamage(e.getDamage() * (1.06 + bonusEscala));
            }
         }
      }
   }

   @EventHandler(
      priority = EventPriority.HIGH,
      ignoreCancelled = true
   )
   public void quedaComPet(EntityDamageEvent e) {
      if (e.getCause() == DamageCause.FALL && e.getEntity() instanceof Player pl && this.petAtivo(pl) == Pets.TipoPet.ELFO) {
         e.setDamage(e.getDamage() * 0.75);
      }
   }

   @EventHandler(
      priority = EventPriority.HIGHEST,
      ignoreCancelled = true
   )
   public void petNuncaMorre(EntityDamageEvent e) {
      String donoStr = e.getEntity().getPersistentDataContainer().get(this.kPet, PersistentDataType.STRING);
      if (donoStr != null && e.getEntity() instanceof LivingEntity le) {
         if (e.getFinalDamage() >= le.getHealth()) {
            e.setCancelled(true);

            try {
               UUID u = UUID.fromString(donoStr);
               this.dispensarEntidade(u);
               this.descansoAte.put(u, System.currentTimeMillis() + 60000L);
               Player pl = Bukkit.getPlayer(u);
               if (pl != null) {
                  pl.sendMessage(Component.text("\ud83d\udc3e Seu mascote racial ficou cansado e voltou a descansar (retorna em 60s)!", NamedTextColor.YELLOW));
               }
            } catch (Exception var6) {
            }
         }
      }
   }

   @EventHandler(
      priority = EventPriority.MONITOR
   )
   public void xpAbate(EntityDeathEvent e) {
      Player killer = e.getEntity().getKiller();
      if (killer != null && e.getEntity() instanceof Monster) {
         Pets.TipoPet t = this.petAtivo(killer);
         if (t != null) {
            this.ganharXp(killer, 8);
            if (t == Pets.TipoPet.GOBLIN || t == Pets.TipoPet.MUMIA) {
               Dados.Jogador j = this.p.armazem.jogador(killer.getUniqueId(), killer.getName());
               j.coroas += 4.0;
            } else if (t == Pets.TipoPet.VALHALLA) {
               killer.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 100, 0, true, false, false));
            }
         }
      }
   }

   @EventHandler(
      priority = EventPriority.MONITOR,
      ignoreCancelled = true
   )
   public void xpMinerar(BlockBreakEvent e) {
      if (e.getPlayer().getGameMode() == GameMode.SURVIVAL && e.getBlock().getType().name().endsWith("_ORE")) {
         this.ganharXp(e.getPlayer(), 4);
      }
   }

   @EventHandler
   public void saiu(PlayerQuitEvent e) {
      this.dispensarEntidade(e.getPlayer().getUniqueId());
      this.salvar();
   }

   public void abrirMochila(Player pl) {
      Pets.DadosPet dp = this.de(pl.getUniqueId());
      if (dp.desbloqueados.isEmpty()) {
         pl.sendMessage(Component.text("Adote o mascote da sua raça primeiro em /pet para liberar a Mochila!", NamedTextColor.RED));
      } else {
         int slots = nivelDeXp(dp.xp) >= 5 ? 18 : 9;
         Pets.HolderMochila h = new Pets.HolderMochila(pl.getUniqueId());
         Inventory inv = Bukkit.createInventory(h, slots, Component.text("\ud83c\udf92 Mochila do Pet (" + slots + " slots)"));
         h.inv = inv;

         for (int i = 0; i < slots; i++) {
            if (dp.mochila[i] != null) {
               inv.setItem(i, dp.mochila[i].clone());
            }
         }

         pl.openInventory(inv);
      }
   }

   @EventHandler
   public void fecharMochila(InventoryCloseEvent e) {
      if (e.getInventory().getHolder() instanceof Pets.HolderMochila h) {
         Pets.DadosPet dp = this.de(h.dono);
         int max = Math.min(dp.mochila.length, e.getInventory().getSize());

         for (int i = 0; i < max; i++) {
            ItemStack it = e.getInventory().getItem(i);
            dp.mochila[i] = it != null && !it.getType().isAir() ? it.clone() : null;
         }

         this.salvar();
      }
   }

   public void abrirMenu(Player pl) {
      Dados.Jogador j = this.p.armazem.jogador(pl.getUniqueId(), pl.getName());
      Pets.TipoPet meuPet = Pets.TipoPet.daRaca(j.raca);
      Pets.DadosPet dp = this.de(pl.getUniqueId());
      int nv = nivelDeXp(dp.xp);
      Pets.HolderMenu h = new Pets.HolderMenu();
      Inventory inv = Bukkit.createInventory(h, 54, Component.text("Mascotes Raciais · Nv." + nv));
      h.inv = inv;
      if (meuPet != null) {
         boolean tem = dp.desbloqueados.contains(meuPet);
         boolean ativo = dp.ativo == meuPet;
         List<String> lore = new ArrayList<>();
         lore.add("Raça: " + meuPet.raca.masculino);
         lore.add(meuPet.desc);
         lore.add("");
         if (ativo) {
            lore.add("✔ ATIVO AGORA (clique para guardar)");
         } else if (tem) {
            lore.add("▶ Clique para chamar seu mascote!");
         } else {
            lore.add("✦ GRATUITO! Clique para adotar agora!");
         }

         ItemStack it = new ItemStack(meuPet.icone);
         it.setData(
            DataComponentTypes.ITEM_NAME,
            Component.text("★ SEU MASCOTE: " + meuPet.iconeTxt + " " + meuPet.nome, ativo ? NamedTextColor.GREEN : NamedTextColor.GOLD)
         );
         it.setData(
            DataComponentTypes.LORE,
            ItemLore.lore(lore.stream().map(s -> Component.text(s, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false)).toList())
         );
         it.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
         it.unsetData(DataComponentTypes.ATTRIBUTE_MODIFIERS);
         inv.setItem(4, it);
      }

      ItemStack moc = new ItemStack(Material.CHEST);
      moc.setData(DataComponentTypes.ITEM_NAME, Component.text("\ud83c\udf92 Mochila do Pet", NamedTextColor.AQUA));
      moc.setData(
         DataComponentTypes.LORE,
         ItemLore.lore(
            List.of(
               Component.text("Slots: " + (nv >= 5 ? "18" : "9 (18 no Nv. 5!)"), NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
               Component.text("▶ Clique para abrir!", NamedTextColor.GREEN).decoration(TextDecoration.ITALIC, false)
            )
         )
      );
      inv.setItem(8, moc);
      int[] slotsCat = new int[]{19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34, 38, 39, 40, 41, 42, 43};
      Pets.TipoPet[] todos = Pets.TipoPet.values();

      for (int i = 0; i < todos.length && i < slotsCat.length; i++) {
         Pets.TipoPet t = todos[i];
         boolean ehMeu = t == meuPet;
         boolean tem = dp.desbloqueados.contains(t);
         boolean ativo = dp.ativo == t;
         List<String> lore = new ArrayList<>();
         lore.add("Exclusivo da raça: " + t.raca.masculino);
         lore.add(t.desc);
         lore.add("");
         if (ehMeu) {
            if (ativo) {
               lore.add("✔ ATIVO (clique para guardar)");
            } else if (tem) {
               lore.add("▶ Clique para chamar!");
            } else {
               lore.add("✦ GRATUITO! Clique para adotar!");
            }
         } else {
            lore.add("\ud83d\udd12 Exclusivo para jogadores da raça " + t.raca.masculino);
         }

         ItemStack it = new ItemStack(t.icone);
         it.setData(
            DataComponentTypes.ITEM_NAME,
            Component.text(t.iconeTxt + " " + t.nome, ehMeu ? (ativo ? NamedTextColor.GREEN : NamedTextColor.GOLD) : NamedTextColor.GRAY)
         );
         it.setData(
            DataComponentTypes.LORE,
            ItemLore.lore(lore.stream().map(s -> Component.text(s, NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false)).toList())
         );
         if (ativo) {
            it.setData(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true);
         }

         it.unsetData(DataComponentTypes.ATTRIBUTE_MODIFIERS);
         inv.setItem(slotsCat[i], it);
      }

      pl.openInventory(inv);
   }

   @EventHandler
   public void clicarMenu(InventoryClickEvent e) {
      if (e.getView().getTopInventory().getHolder() instanceof Pets.HolderMenu) {
         e.setCancelled(true);
         if (e.getWhoClicked() instanceof Player pl) {
            int slot = e.getRawSlot();
            if (slot == 8) {
               this.abrirMochila(pl);
            } else {
               Dados.Jogador j = this.p.armazem.jogador(pl.getUniqueId(), pl.getName());
               Pets.TipoPet meuPet = Pets.TipoPet.daRaca(j.raca);
               if (meuPet == null) {
                  pl.sendMessage(Component.text("Escolha sua raça em /origem primeiro!", NamedTextColor.RED));
               } else {
                  Pets.TipoPet clicado = null;
                  if (slot == 4) {
                     clicado = meuPet;
                  } else {
                     int[] slotsCat = new int[]{19, 20, 21, 22, 23, 24, 25, 28, 29, 30, 31, 32, 33, 34, 38, 39, 40, 41, 42, 43};

                     for (int i = 0; i < slotsCat.length; i++) {
                        if (slotsCat[i] == slot) {
                           clicado = Pets.TipoPet.values()[i];
                           break;
                        }
                     }
                  }

                  if (clicado != null) {
                     if (clicado != meuPet) {
                        pl.sendMessage(
                           Component.text(
                              "\ud83d\udd12 "
                                 + clicado.nome
                                 + " é exclusivo da raça "
                                 + clicado.raca.masculino
                                 + "! Seu mascote racial é: "
                                 + meuPet.iconeTxt
                                 + " "
                                 + meuPet.nome
                                 + ".",
                              NamedTextColor.RED
                           )
                        );
                     } else {
                        Pets.DadosPet dp = this.de(pl.getUniqueId());
                        if (dp.desbloqueados.contains(meuPet)) {
                           if (dp.ativo == meuPet) {
                              dp.ativo = null;
                              this.dispensarEntidade(pl.getUniqueId());
                              pl.sendMessage(Component.text("\ud83d\udc3e " + meuPet.nome + " guardado.", NamedTextColor.YELLOW));
                           } else {
                              dp.ativo = meuPet;
                              this.invocarEntidade(pl, meuPet);
                              pl.sendMessage(Component.text(meuPet.iconeTxt + " " + meuPet.nome + " chamado para sua aventura!", NamedTextColor.GREEN));
                           }

                           this.salvar();
                           this.abrirMenu(pl);
                        } else {
                           if (meuPet.preco > 0) {
                              if (j.coroas < meuPet.preco) {
                                 pl.sendMessage(Component.text("Faltam coroas! Precisa de " + meuPet.preco + ".", NamedTextColor.RED));
                                 return;
                              }

                              j.coroas = j.coroas - meuPet.preco;
                              this.p.armazem.salvar();
                           }

                           dp.reembolsoFeito = true;
                           dp.desbloqueados.add(meuPet);
                           dp.ativo = meuPet;
                           this.invocarEntidade(pl, meuPet);
                           this.salvar();
                           pl.sendMessage(
                              Component.text(
                                 meuPet.iconeTxt + " Você adotou seu mascote racial: " + meuPet.nome + "! Use /pet mochila para abrir sua mochila portátil!",
                                 NamedTextColor.GOLD
                              )
                           );
                           pl.playSound(pl.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 0.8F, 1.2F);
                           this.abrirMenu(pl);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @EventHandler
   public void arrastarMenu(InventoryDragEvent e) {
      if (e.getView().getTopInventory().getHolder() instanceof Pets.HolderMenu) {
         e.setCancelled(true);
      }
   }

   private void carregar() {
      this.dados.clear();
      if (this.arquivo.exists()) {
         YamlConfiguration y = YamlConfiguration.loadConfiguration(this.arquivo);

         for (String uStr : y.getKeys(false)) {
            try {
               UUID u = UUID.fromString(uStr);
               ConfigurationSection s = y.getConfigurationSection(uStr);
               if (s != null) {
                  Pets.DadosPet dp = new Pets.DadosPet();
                  dp.xp = s.getInt("xp", 0);
                  dp.ativo = Pets.TipoPet.porChave(s.getString("ativo"));
                  dp.reembolsoFeito = s.getBoolean("reembolsoFeito", false);
                  dp.avisoReembolso = s.getInt("avisoReembolso", 0);
                  List<String> listaDesb = s.getStringList("desbloqueados");
                  dp.qtdSalva = listaDesb.size();

                  for (String k : listaDesb) {
                     Pets.TipoPet t = Pets.TipoPet.porChave(k);
                     if (t != null) {
                        dp.desbloqueados.add(t);
                     }
                  }

                  ConfigurationSection ms = s.getConfigurationSection("mochila");
                  if (ms != null) {
                     for (String idx : ms.getKeys(false)) {
                        int i = Integer.parseInt(idx);
                        if (i >= 0 && i < dp.mochila.length) {
                           dp.mochila[i] = ms.getItemStack(idx);
                        }
                     }
                  }

                  this.dados.put(u, dp);
               }
            } catch (Exception var12) {
            }
         }
      }
   }

   public void salvar() {
      YamlConfiguration y = new YamlConfiguration();

      for (Entry<UUID, Pets.DadosPet> e : this.dados.entrySet()) {
         String k = e.getKey().toString() + ".";
         Pets.DadosPet dp = e.getValue();
         y.set(k + "xp", dp.xp);
         y.set(k + "ativo", dp.ativo == null ? null : dp.ativo.chave);
         y.set(k + "reembolsoFeito", dp.reembolsoFeito);
         if (dp.avisoReembolso > 0) {
            y.set(k + "avisoReembolso", dp.avisoReembolso);
         }

         y.set(k + "desbloqueados", dp.desbloqueados.stream().map(t -> t.chave).toList());

         for (int i = 0; i < dp.mochila.length; i++) {
            if (dp.mochila[i] != null) {
               y.set(k + "mochila." + i, dp.mochila[i]);
            }
         }
      }

      try {
         y.save(this.arquivo);
      } catch (IOException var7) {
      }
   }

   @Override
   public boolean onCommand(CommandSender s, Command cmd, String label, String[] args) {
      if (s instanceof Player pl) {
         if (args.length >= 1 && args[0].equalsIgnoreCase("mochila")) {
            this.abrirMochila(pl);
            return true;
         } else if (args.length >= 1 && args[0].equalsIgnoreCase("guardar")) {
            this.de(pl.getUniqueId()).ativo = null;
            this.dispensarEntidade(pl.getUniqueId());
            this.salvar();
            pl.sendMessage(Component.text("\ud83d\udc3e Mascote guardado.", NamedTextColor.YELLOW));
            return true;
         } else {
            this.abrirMenu(pl);
            return true;
         }
      } else {
         s.sendMessage("Use dentro do jogo.");
         return true;
      }
   }

   @Override
   public List<String> onTabComplete(CommandSender s, Command cmd, String alias, String[] args) {
      return args.length == 1 ? List.of("mochila", "guardar") : List.of();
   }

   public static final class DadosPet {
      public final EnumSet<Pets.TipoPet> desbloqueados = EnumSet.noneOf(Pets.TipoPet.class);
      public Pets.TipoPet ativo;
      public int xp;
      public ItemStack[] mochila = new ItemStack[18];
      public boolean reembolsoFeito = false;
      public int avisoReembolso = 0;
      public int qtdSalva = 0;
   }

   private static final class HolderMenu implements InventoryHolder {
      Inventory inv;

      @Override
      public Inventory getInventory() {
         return this.inv;
      }
   }

   private static final class HolderMochila implements InventoryHolder {
      final UUID dono;
      Inventory inv;

      HolderMochila(UUID dono) {
         this.dono = dono;
      }

      @Override
      public Inventory getInventory() {
         return this.inv;
      }
   }

   public static enum TipoPet {
      HUMANO(Raca.HUMANO, "Cão de Guarda Real", "\ud83d\udc15", EntityType.WOLF, Material.BONE, 0, "+10% XP de aventura e ajuda fiel contra monstros!"),
      ANAO(
         Raca.ANAO,
         "Golem da Forja",
         "\ud83e\udd16",
         EntityType.IRON_GOLEM,
         Material.IRON_BLOCK,
         0,
         "Pressa I constante e Visão Noturna automática em cavernas (Y < 50)!"
      ),
      GNOMO(
         Raca.GNOMO, "Lebre das Colinas", "\ud83d\udc07", EntityType.RABBIT, Material.RABBIT_FOOT, 0, "Aura de Sorte I e Velocidade I ao minerar e explorar!"
      ),
      ELFO(Raca.ELFO, "Falcão Silvestre", "\ud83e\udd9c", EntityType.PARROT, Material.FEATHER, 0, "Velocidade I e -25% dano de queda nas florestas e campos!"),
      ELFO_SOMBRIO(
         Raca.ELFO_SOMBRIO,
         "Pantera Umbral",
         "\ud83d\udc08",
         EntityType.CAT,
         Material.ENDER_EYE,
         0,
         "Visão Noturna e +8% dano à noite ou sob Obelisco do Eclipse!"
      ),
      GOBLIN(Raca.GOBLIN, "Raposa Ladina", "\ud83e\udd8a", EntityType.FOX, Material.GOLD_NUGGET, 0, "Sorte I e +4 coroas extras em cada monstro abatido!"),
      ORC(Raca.ORC, "Javali de Guerra", "\ud83d\udc17", EntityType.PIG, Material.PORKCHOP, 0, "+6% dano corpo a corpo (escala com o nível do pet)!"),
      MEIO_GIGANTE(
         Raca.MEIO_GIGANTE,
         "Urso Titânico",
         "\ud83d\udc3b",
         EntityType.POLAR_BEAR,
         Material.SNOW_BLOCK,
         0,
         "Resistência I em combate e presença imponente ao seu lado!"
      ),
      DRACONIANO(
         Raca.DRACONIANO,
         "Dragãozinho de Brasa",
         "\ud83d\udd25",
         EntityType.ALLAY,
         Material.BLAZE_POWDER,
         0,
         "Resistência ao Fogo constante e incendeia inimigos próximos!"
      ),
      MORTO_VIVO(
         Raca.MORTO_VIVO,
         "Corcel Espectral",
         "\ud83d\udc80",
         EntityType.SKELETON_HORSE,
         Material.BONE_BLOCK,
         0,
         "Regeneração I à noite/sombra e +6% dano noturno!"
      ),
      TRITAO(
         Raca.TRITAO,
         "Axolote Atlante",
         "\ud83e\udd8e",
         EntityType.AXOLOTL,
         Material.AXOLOTL_BUCKET,
         0,
         "Respiração Aquática e Regeneração I automática na água!"
      ),
      LICANTROPO(Raca.LICANTROPO, "Lobo Alfa Sombrio", "\ud83d\udc3a", EntityType.WOLF, Material.MUTTON, 0, "Velocidade I à noite e +8% dano sob a lua!"),
      FADA(Raca.FADA, "Abelhinha Feérica", "✨", EntityType.BEE, Material.HONEYCOMB, 0, "Queda Lenta automática ao cair e Regeneração leve fora de combate!"),
      MUMIA(
         Raca.MUMIA,
         "Camelo das Dunas",
         "\ud83d\udc2a",
         EntityType.CAMEL,
         Material.SANDSTONE,
         0,
         "Resistência ao Fogo constante e +4 coroas extras ao abater monstros!"
      ),
      VAMPIRO(
         Raca.VAMPIRO,
         "Morcego Carmesim",
         "\ud83e\udd87",
         EntityType.BAT,
         Material.REDSTONE,
         0,
         "-15% gasto de sangue (inclusive voando!) e roubo de vida (+1 HP / 5s)!"
      ),
      SACI(Raca.SACI, "Arara do Redemoinho", "\ud83e\udd9c", EntityType.PARROT, Material.WIND_CHARGE, 0, "Velocidade I e Pulo Turbinado I constantes!"),
      ANANSI(
         Raca.ANANSI,
         "Aranhinha Tecelã",
         "\ud83d\udd77",
         EntityType.CAVE_SPIDER,
         Material.COBWEB,
         0,
         "Inimigos atingidos sofrem Lentidão I e +6% dano em alvos lentos!"
      ),
      KITSUNE(
         Raca.KITSUNE, "Raposa Espiritual Branca", "\ud83e\udd8a", EntityType.FOX, Material.AMETHYST_SHARD, 0, "Sorte I, Velocidade I e +10% XP de aventura!"
      ),
      VALHALLA(
         Raca.VALHALLA,
         "Corvo de Odin",
         "\ud83e\udd85",
         EntityType.PARROT,
         Material.GOLDEN_SWORD,
         0,
         "+6% dano corpo a corpo e Absorção breve ao abater inimigos!"
      ),
      ARBOREO(
         Raca.ARBOREO, "Broto Farejador", "\ud83c\udf3f", EntityType.SNIFFER, Material.OAK_SAPLING, 0, "Regeneração I na natureza e afinidade com a flora!"
      );

      public final Raca raca;
      public final String chave;
      public final String nome;
      public final String iconeTxt;
      public final EntityType tipo;
      public final Material icone;
      public final int preco;
      public final String desc;

      private TipoPet(Raca raca, String nome, String iconeTxt, EntityType tipo, Material icone, int preco, String desc) {
         this.raca = raca;
         this.chave = raca.chave();
         this.nome = nome;
         this.iconeTxt = iconeTxt;
         this.tipo = tipo;
         this.icone = icone;
         this.preco = preco;
         this.desc = desc;
      }

      public static Pets.TipoPet daRaca(Raca r) {
         if (r == null) {
            return null;
         } else {
            for (Pets.TipoPet t : values()) {
               if (t.raca == r) {
                  return t;
               }
            }

            return null;
         }
      }

      public static Pets.TipoPet porChave(String s) {
         if (s == null) {
            return null;
         } else {
            for (Pets.TipoPet t : values()) {
               if (t.chave.equalsIgnoreCase(s) || t.name().equalsIgnoreCase(s)) {
                  return t;
               }
            }

            return null;
         }
      }
   }
}
