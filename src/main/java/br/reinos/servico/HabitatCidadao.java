package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import br.reinos.regras.CaminhoAquatico;
import com.destroystokyo.paper.entity.Pathfinder.PathResult;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.World.Environment;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.attribute.AttributeModifier.Operation;
import org.bukkit.block.Block;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.EntitiesUnloadEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

public final class HabitatCidadao implements Listener {
   private final ReinosPlugin p;
   private final NamespacedKey kGravidade;
   private final Map<UUID, Long> proximaBusca = new HashMap<>();
   private final Map<UUID, Location> abrigos = new HashMap<>();
   private final Map<UUID, Long> buscarAbrigoApos = new HashMap<>();
   private final Map<UUID, Boolean> gravidade = new HashMap<>();
   private final Map<UUID, HabitatCidadao.Nado> nadadores = new HashMap<>();
   private final Map<UUID, Location> repousos = new HashMap<>();

   public HabitatCidadao(ReinosPlugin p) {
      this.p = p;
      this.kGravidade = new NamespacedKey(p, "gravidade_antes_nado");
      Bukkit.getPluginManager().registerEvents(this, p);
   }

   public static boolean temeSol(Raca r) {
      return r != null && r.queimaNoSol();
   }

   public static boolean diaSolar(World w) {
      return w.getEnvironment() == Environment.NORMAL && w.getTime() < 12300L && !w.hasStorm();
   }

   public static boolean agua(Block b) {
      return b.getType() == Material.WATER
         || b.getType() == Material.BUBBLE_COLUMN
         || b.getType() == Material.KELP
         || b.getType() == Material.KELP_PLANT
         || b.getType() == Material.SEAGRASS
         || b.getType() == Material.TALL_SEAGRASS
         || b.getBlockData() instanceof Waterlogged a && a.isWaterlogged() && b.isPassable();
   }

   public static boolean submerso(Location l) {
      return agua(l.getBlock()) && agua(l.clone().add(0.0, 1.0, 0.0).getBlock());
   }

   public static boolean coberto(Location l) {
      return l.getWorld().getHighestBlockYAt(l, HeightMap.MOTION_BLOCKING) > l.getBlockY();
   }

   public static boolean exposto(Location l) {
      return diaSolar(l.getWorld()) && !agua(l.getBlock()) && l.getBlock().getLightFromSky() >= 14 && !coberto(l);
   }

   private Raca raca(Entity e) {
      Dados.Reino r = this.p.armazem.reinos.get(this.p.vida.reinoDe(e));
      return r == null ? null : this.p.vida.racaDo(r);
   }

   private boolean sobEclipse(Location l) {
      return this.p.climaLocal != null && this.p.climaLocal.protegidoDoSol(l);
   }

   public boolean podeTrabalhar(Entity e) {
      Raca r = this.raca(e);
      return (!temeSol(r) || !diaSolar(e.getWorld()) || this.sobEclipse(e.getLocation()))
         && (r != Raca.TRITAO || e instanceof LivingEntity le && agua(le.getEyeLocation().getBlock()));
   }

   private void atributo(LivingEntity e, Attribute atributo, double valor, Operation operacao) {
      AttributeInstance a = e.getAttribute(atributo);
      if (a != null) {
         NamespacedKey chave = new NamespacedKey(this.p, "raca_cidadao");
         AttributeModifier anterior = a.getModifiers().stream().filter(m -> m.getKey().equals(chave)).findFirst().orElse(null);
         if (anterior == null || anterior.getAmount() != valor || anterior.getOperation() != operacao) {
            if (anterior != null) {
               a.removeModifier(anterior);
            }

            if (valor != 0.0) {
               a.addModifier(new AttributeModifier(chave, valor, operacao));
            }
         }
      }
   }

   public void atributos(Villager v, Raca r) {
      this.atributo(v, Attribute.MAX_HEALTH, r.vidaExtra, Operation.ADD_NUMBER);
      this.atributo(v, Attribute.MOVEMENT_SPEED, r.velocidade, Operation.ADD_SCALAR);
      this.atributo(v, Attribute.FALL_DAMAGE_MULTIPLIER, r == Raca.GNOMO ? -0.4 : 0.0, Operation.ADD_NUMBER);
      if (v.getHealth() > v.getAttribute(Attribute.MAX_HEALTH).getValue()) {
         v.setHealth(v.getAttribute(Attribute.MAX_HEALTH).getValue());
      }
   }

   private void efeito(LivingEntity e, PotionEffectType tipo) {
      e.addPotionEffect(new PotionEffect(tipo, 80, 0, true, false, false));
   }

   public boolean priorizar(Dados.Reino reino, Villager v, Raca r) {
      this.atributos(v, r);
      if (r == Raca.FADA) {
         this.efeito(v, PotionEffectType.SLOW_FALLING);
      }

      if (r == Raca.DRACONIANO && v.isInWater()) {
         this.efeito(v, PotionEffectType.SLOWNESS);
      }

      if (r == Raca.ELFO_SOMBRIO && exposto(v.getEyeLocation()) && !this.sobEclipse(v.getLocation())) {
         this.efeito(v, PotionEffectType.WEAKNESS);
         this.efeito(v, PotionEffectType.SLOWNESS);
      }

      if (r == Raca.ELFO || r == Raca.ELFO_SOMBRIO || r == Raca.VAMPIRO) {
         this.efeito(v, PotionEffectType.NIGHT_VISION);
      }

      if (r == Raca.ANAO || r == Raca.DRACONIANO) {
         this.efeito(v, PotionEffectType.FIRE_RESISTANCE);
      }

      if (r == Raca.TRITAO || r == Raca.MORTO_VIVO || r == Raca.MUMIA) {
         this.efeito(v, PotionEffectType.WATER_BREATHING);
         v.setRemainingAir(v.getMaximumAir());
      }

      if (r == Raca.TRITAO) {
         if (!agua(v.getEyeLocation().getBlock())) {
            Location destino = this.localSubmerso(reino, v.getLocation());
            if (destino != null) {
               if (v.isInWater()) {
                  this.irNaAgua(v, destino);
               } else {
                  v.getPathfinder().moveTo(destino, 0.65);
               }
            }

            return true;
         }

         this.assumirNado(v);
         if (v.isSleeping()) {
            v.wakeup();
         }
      }

      if (temeSol(r) && diaSolar(v.getWorld()) && !this.sobEclipse(v.getLocation())) {
         if (exposto(v.getEyeLocation())) {
            v.setFireTicks(Math.max(v.getFireTicks(), 60));
         }

         Location abrigo = coberto(v.getEyeLocation()) ? v.getLocation() : this.abrigos.get(v.getUniqueId());
         if (abrigo == null || !coberto(abrigo) || !abrigo.getBlock().isPassable()) {
            if (this.buscarAbrigoApos.getOrDefault(v.getUniqueId(), 0L) <= System.currentTimeMillis()) {
               abrigo = this.localAbrigo(reino, v.getLocation(), v);
               this.buscarAbrigoApos.put(v.getUniqueId(), System.currentTimeMillis() + 3000L);
            }

            if (abrigo != null) {
               this.abrigos.put(v.getUniqueId(), abrigo);
            }
         }

         if (abrigo != null) {
            if (v.getLocation().distanceSquared(abrigo) > 2.0) {
               v.getPathfinder().moveTo(abrigo, 0.85);
            } else {
               v.getPathfinder().stopPathfinding();
            }
         }

         return true;
      } else {
         this.abrigos.remove(v.getUniqueId());
         return false;
      }
   }

   public Location localSubmerso(Dados.Reino r, Location origem) {
      World w = origem.getWorld();

      for (int raio = 0; raio <= 16; raio++) {
         for (int dx = -raio; dx <= raio; dx++) {
            for (int dz = -raio; dz <= raio; dz++) {
               if (Math.max(Math.abs(dx), Math.abs(dz)) == raio) {
                  int x = origem.getBlockX() + dx;
                  int z = origem.getBlockZ() + dz;
                  if (w.isChunkLoaded(x >> 4, z >> 4) && !(Math.hypot(x - r.x, z - r.z) > r.raio()) && !Evolucao.dentroDeCasaPrivada(r, x, z)) {
                     int cima = Math.min(w.getMaxHeight() - 2, origem.getBlockY() + 5);
                     int baixo = Math.max(w.getMinHeight(), Math.min(r.y - 4, origem.getBlockY() - 36));

                     for (int y = cima; y >= baixo; y--) {
                        Location l = new Location(w, x + 0.5, y + 0.05, z + 0.5);
                        if (submerso(l)) {
                           return l;
                        }
                     }
                  }
               }
            }
         }
      }

      return null;
   }

   public Location localAbrigo(Dados.Reino r, Location origem) {
      return this.localAbrigo(r, origem, null);
   }

   private Location localAbrigo(Dados.Reino r, Location origem, Mob morador) {
      int tentativas = 0;
      World w = origem.getWorld();

      for (int raio = 0; raio <= 20; raio++) {
         for (int dx = -raio; dx <= raio; dx++) {
            for (int dz = -raio; dz <= raio; dz++) {
               if (Math.max(Math.abs(dx), Math.abs(dz)) == raio) {
                  int x = origem.getBlockX() + dx;
                  int z = origem.getBlockZ() + dz;
                  if (w.isChunkLoaded(x >> 4, z >> 4) && !(Math.hypot(x - r.x, z - r.z) > r.raio()) && !Evolucao.dentroDeCasaPrivada(r, x, z)) {
                     for (int dy = -5; dy <= 5; dy++) {
                        int y = origem.getBlockY() + dy;
                        if (y > w.getMinHeight() && y < w.getMaxHeight() - 2) {
                           Location l = new Location(w, x + 0.5, y, z + 0.5);
                           if (l.getBlock().isPassable()
                              && !l.getBlock().isLiquid()
                              && l.clone().add(0.0, 1.0, 0.0).getBlock().isPassable()
                              && w.getBlockAt(x, y - 1, z).getType().isSolid()
                              && coberto(l)) {
                              if (morador == null) {
                                 return l;
                              }

                              if (++tentativas > 24) {
                                 return null;
                              }

                              PathResult caminho = morador.getPathfinder().findPath(l);
                              if (caminho != null && caminho.canReachFinalPoint()) {
                                 return l;
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }

      return null;
   }

   private void assumirNado(Mob m) {
      PersistentDataContainer dados = m.getPersistentDataContainer();
      if (!dados.has(this.kGravidade, PersistentDataType.BYTE)) {
         dados.set(this.kGravidade, PersistentDataType.BYTE, (byte)(m.hasGravity() ? 1 : 0));
      }

      this.gravidade.putIfAbsent(m.getUniqueId(), dados.get(this.kGravidade, PersistentDataType.BYTE) != 0);
      this.repousos.putIfAbsent(m.getUniqueId(), m.getLocation().clone());
      m.setGravity(false);
      m.setAware(false);
      m.setJumping(false);
   }

   public boolean irNaAgua(Mob m, Location destino) {
      if (m.getWorld().equals(destino.getWorld()) && m.isInWater()) {
         CaminhoAquatico.Ponto inicio = new CaminhoAquatico.Ponto(m.getLocation().getBlockX(), m.getLocation().getBlockY(), m.getLocation().getBlockZ());
         CaminhoAquatico.Ponto fim = new CaminhoAquatico.Ponto(destino.getBlockX(), destino.getBlockY(), destino.getBlockZ());
         HabitatCidadao.Nado atual = this.nadadores.get(m.getUniqueId());
         if (atual != null && atual.alvo().getBlock().equals(destino.getBlock())) {
            return true;
         } else if (this.proximaBusca.getOrDefault(m.getUniqueId(), 0L) > System.currentTimeMillis()) {
            return false;
         } else {
            World w = m.getWorld();
            List<CaminhoAquatico.Ponto> caminho = CaminhoAquatico.buscar(
               inicio,
               fim,
               qx -> qx.distancia(inicio) <= 48
                  && qx.y() > w.getMinHeight()
                  && qx.y() < w.getMaxHeight() - 2
                  && w.isChunkLoaded(qx.x() >> 4, qx.z() >> 4)
                  && submerso(new Location(w, qx.x(), qx.y(), qx.z())),
               2048
            );
            if (caminho.isEmpty() && !inicio.equals(fim)) {
               this.proximaBusca.put(m.getUniqueId(), System.currentTimeMillis() + 2000L);
               return false;
            } else {
               this.proximaBusca.remove(m.getUniqueId());
               Deque<Location> passos = new ArrayDeque<>();

               for (CaminhoAquatico.Ponto q : caminho) {
                  passos.add(new Location(w, q.x() + 0.5, q.y() + 0.05, q.z() + 0.5));
               }

               if (passos.isEmpty()) {
                  passos.add(destino.clone());
               }

               this.assumirNado(m);
               m.getPathfinder().stopPathfinding();
               this.nadadores.put(m.getUniqueId(), new HabitatCidadao.Nado(destino.clone(), passos));
               return true;
            }
         }
      } else {
         return false;
      }
   }

   public void pararNado(Mob m) {
      this.nadadores.remove(m.getUniqueId());
      if (m.isInWater()) {
         this.assumirNado(m);
         Location l = m.getLocation();
         l.setY(Math.min(l.getY(), l.getBlockY() + 0.05));
         this.repousos.put(m.getUniqueId(), l);
         m.setVelocity(new Vector());
      }
   }

   private void devolver(UUID id, Entity e) {
      this.nadadores.remove(id);
      this.repousos.remove(id);
      Boolean anterior = this.gravidade.remove(id);
      this.proximaBusca.remove(id);
      if (e instanceof Mob m) {
         PersistentDataContainer dados = m.getPersistentDataContainer();
         if (dados.has(this.kGravidade, PersistentDataType.BYTE)) {
            anterior = dados.get(this.kGravidade, PersistentDataType.BYTE) != 0;
            dados.remove(this.kGravidade);
         }

         if (anterior != null) {
            m.setGravity(anterior);
         }

         m.setAware(true);
      }
   }

   @EventHandler
   public void descarregar(EntitiesUnloadEvent evento) {
      for (Entity e : evento.getEntities()) {
         if (this.gravidade.containsKey(e.getUniqueId()) || e.getPersistentDataContainer().has(this.kGravidade)) {
            this.devolver(e.getUniqueId(), e);
            this.abrigos.remove(e.getUniqueId());
         }
      }
   }

   public void tiqueNado() {
      for (UUID id : new ArrayList<>(this.gravidade.keySet())) {
         Entity e = Bukkit.getEntity(id);
         if (e instanceof Mob m && m.isValid() && m.isInWater() && this.raca(m) == Raca.TRITAO) {
            m.setJumping(false);
            HabitatCidadao.Nado n = this.nadadores.get(id);
            if (n == null) {
               Location ancora = this.repousos.get(id);
               if (ancora != null && submerso(ancora)) {
                  Vector correcao = ancora.toVector().subtract(m.getLocation().toVector());
                  double tamanho = correcao.length();
                  m.setVelocity(tamanho > 0.01 ? correcao.multiply(Math.min(0.12, tamanho * 0.5) / tamanho) : new Vector());
               } else {
                  m.setVelocity(new Vector());
               }
            } else {
               while (!n.passos().isEmpty() && m.getLocation().distanceSquared(n.passos().peek()) < 0.01) {
                  n.passos().poll();
               }

               if (n.passos().isEmpty()) {
                  Vector correcao = n.alvo().toVector().subtract(m.getLocation().toVector());
                  double tamanho = correcao.length();
                  m.setVelocity(tamanho > 0.01 ? correcao.multiply(Math.min(0.12, tamanho * 0.5) / tamanho) : new Vector());
               } else {
                  Location alvo = n.passos().peek();
                  if (!submerso(alvo)) {
                     this.pararNado(m);
                  } else {
                     Vector d = alvo.toVector().subtract(m.getLocation().toVector());
                     double len = d.length();
                     if (len > 0.01) {
                        m.setVelocity(d.multiply(0.12 / len));
                        m.setRotation((float)Math.toDegrees(Math.atan2(-d.getX(), d.getZ())), 0.0F);
                     }
                  }
               }
            }
         } else {
            this.devolver(id, e);
         }
      }
   }

   public void desligar() {
      for (UUID id : new ArrayList<>(this.gravidade.keySet())) {
         this.devolver(id, Bukkit.getEntity(id));
      }

      this.abrigos.clear();
      this.buscarAbrigoApos.clear();
   }

   private record Nado(Location alvo, Deque<Location> passos) {
   }
}
