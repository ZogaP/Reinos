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
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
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
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.world.EntitiesUnloadEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

public final class HabitatCidadao implements Listener {
   private static final int[] ALTURAS_DA_VILA = {0, -1, 1, -2, 2, -3, 3, -4, 4};
   private static final int TIQUES_ANTES_DO_RESGATE = 400;
   private final ReinosPlugin p;
   private final NamespacedKey kGravidade;
   private final Map<UUID, BuscaSemRota> buscasSemRota = new HashMap<>();
   private final Map<UUID, Location> abrigos = new HashMap<>();
   private final Map<UUID, Long> buscarAbrigoApos = new HashMap<>();
   private final Map<UUID, Boolean> gravidade = new HashMap<>();
   private final Map<UUID, HabitatCidadao.Nado> nadadores = new HashMap<>();
   private final Map<UUID, Location> repousos = new HashMap<>();
   private final Map<UUID, Subida> subidas = new HashMap<>();

   public HabitatCidadao(ReinosPlugin p) {
      this.p = p;
      this.kGravidade = new NamespacedKey(p, "gravidade_antes_nado");
      Bukkit.getPluginManager().registerEvents(this, p);
   }

   public static boolean temeSol(Raca r) {
      return r != null && r.queimaNoSol();
   }

   /** O sol fere o cidadão só até metade da vida. Sem abrigo alcançável, ele queimava até morrer e renascia ao sol, sem parar. */
   public static boolean solAindaQueima(double vida, double maximo) {
      return vida > maximo / 2.0;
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
         && (r != Raca.TRITAO || e instanceof Mob m && this.habitatDeTrabalho(m));
   }

   private boolean habitatDeTrabalho(Mob m) {
      if (m.isInWater()) {
         return true;
      }
      Dados.Reino reino = this.p.armazem.reinos.get(this.p.vida.reinoDe(m));
      if (reino == null) {
         return false;
      }
      NavegacaoTritao navegacao = new NavegacaoTritao(this.p, reino, m, 0);
      return navegacao.pontoValido(local(m.getWorld(), ponto(m.getLocation())));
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
         if (v.isSleeping()) {
            v.wakeup();
         }
         if (this.nadadores.containsKey(v.getUniqueId())) {
            return false;
         }
         if (v.isInWater()) {
            this.assumirNado(v);
         } else if (!this.habitatDeTrabalho(v)) {
            return true;
         }
      }

      if (temeSol(r) && diaSolar(v.getWorld()) && !this.sobEclipse(v.getLocation())) {
         if (exposto(v.getEyeLocation()) && solAindaQueima(v.getHealth(), v.getAttribute(Attribute.MAX_HEALTH).getValue())) {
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

   Location postoNoNivelDaVila(Dados.Reino r, Mob morador, Location referencia, boolean somenteAgua) {
      World mundo = referencia.getWorld();
      NavegacaoTritao navegacao = new NavegacaoTritao(this.p, r, morador, 0);
      for (int raio = 0; raio <= 8; raio++) {
         for (int dx = -raio; dx <= raio; dx++) {
            for (int dz = -raio; dz <= raio; dz++) {
               if (Math.max(Math.abs(dx), Math.abs(dz)) != raio) {
                  continue;
               }
               int x = referencia.getBlockX() + dx;
               int z = referencia.getBlockZ() + dz;
               if (!mundo.isChunkLoaded(x >> 4, z >> 4)) {
                  continue;
               }
               for (int dy : ALTURAS_DA_VILA) {
                  Location local = new Location(mundo, x + 0.5, r.y + dy + 0.015625, z + 0.5);
                  if ((!somenteAgua || submerso(local)) && navegacao.postoSeguro(local)) {
                     return local;
                  }
               }
            }
         }
      }
      return null;
   }

   boolean recuperarProfundidade(Dados.Reino r, Mob morador) {
      Location atual = morador.getLocation();
      UUID id = morador.getUniqueId();
      int altura = atual.getBlockY();
      Subida subida = this.subidas.get(id);
      if (subida == null && (!morador.isInWater() || altura >= r.y - 12)) {
         return false;
      }
      NavegacaoTritao navegacao = new NavegacaoTritao(this.p, r, morador, 0);
      Location casa = null;
      if (this.p.evolucao != null && "cidadao".equals(this.p.vida.papel(morador))) {
         int indice = morador.getPersistentDataContainer().getOrDefault(this.p.vida.kIndice, PersistentDataType.INTEGER, -1);
         if (indice >= 0) {
            Location porta = this.p.evolucao.portaDeCasa(r, indice);
            if (porta != null && navegacao.postoSeguro(porta)) {
               casa = porta;
            }
         }
      }
      boolean pertoDaCasa = casa == null || atual.distanceSquared(casa) <= 4.0;
      if ((!morador.isInWater() || altura >= r.y - 4) && pertoDaCasa) {
         this.subidas.remove(id);
         return false;
      }
      int tique = Bukkit.getCurrentTick();
      if (subida == null || altura > subida.altura()) {
         this.subidas.put(id, new Subida(altura, tique));
      } else if (tique - subida.tique() >= TIQUES_ANTES_DO_RESGATE) {
         this.subidas.put(id, new Subida(altura, tique));
         Location posto = casa;
         if (posto == null) {
            posto = this.postoNoNivelDaVila(r, morador, this.p.vida.centro(r), false);
         }
         if (posto == null) {
            posto = this.postoNoNivelDaVila(r, morador, atual, true);
         }
         // Em bolsões isolados, resgata a entidade existente para um posto livre do mesmo reino.
         if (posto != null && morador.teleport(posto)) {
            this.pararNado(morador);
            this.subidas.remove(id);
            return true;
         }
      }
      Nado percurso = this.nadadores.get(id);
      if (percurso != null && percurso.passos.getLast().getBlockY() > altura + 1) {
         return true;
      }
      if (casa != null && altura >= r.y - 4) {
         CaminhoAquatico.Ponto chegada = ponto(casa);
         return this.irParaTritao(morador, r, casa, 0, posto -> ponto(posto).equals(chegada));
      }
      int acima = Math.min(r.y - 4, altura + 8);
      Location referencia = atual.clone();
      referencia.setY(acima);
      return this.nadar(morador, referencia, true,
         q -> q.y() >= acima && submerso(local(morador.getWorld(), q)),
         q -> Math.max(0, acima - q.y()), navegacao);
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
      CaminhoAquatico.Ponto fim = ponto(destino);
      if (!submersoCarregado(destino)) {
         return false;
      }
      return this.nadar(m, destino, false, fim::equals, q -> q.distancia(fim), null);
   }

   public boolean irParaPosto(Mob m, Location alvo, Predicate<Location> posto) {
      CaminhoAquatico.Ponto centro = ponto(alvo);
      World mundo = m.getWorld();
      return this.nadar(
         m, alvo, true,
         q -> {
            if (Math.abs(q.x() - centro.x()) > 2 || Math.abs(q.y() - centro.y()) > 1 || Math.abs(q.z() - centro.z()) > 2) {
               return false;
            }
            Location localPosto = local(mundo, q);
            return submersoCarregado(localPosto) && posto.test(localPosto);
         },
         q -> Math.max(0, Math.abs(q.x() - centro.x()) - 2)
            + Math.max(0, Math.abs(q.y() - centro.y()) - 1)
            + Math.max(0, Math.abs(q.z() - centro.z()) - 2), null
      );
   }

   boolean irParaTritao(Mob m, Dados.Reino reino, Location alvo, int margem, Predicate<Location> posto) {
      World mundo = m.getWorld();
      NavegacaoTritao navegacao = new NavegacaoTritao(this.p, reino, m, margem);
      CaminhoAquatico.Ponto centro = ponto(alvo);
      return this.nadar(
         m, alvo, true,
         q -> Math.abs(q.x() - centro.x()) <= 2 && Math.abs(q.y() - centro.y()) <= 1 && Math.abs(q.z() - centro.z()) <= 2
            && posto.test(local(mundo, q)),
         q -> Math.max(0, Math.abs(q.x() - centro.x()) - 2) + Math.max(0, Math.abs(q.y() - centro.y()) - 1)
            + Math.max(0, Math.abs(q.z() - centro.z()) - 2),
         navegacao
      );
   }

   private boolean nadar(
      Mob m, Location referencia, boolean posto, Predicate<CaminhoAquatico.Ponto> destino,
      ToIntFunction<CaminhoAquatico.Ponto> estimativa, NavegacaoTritao navegacao
   ) {
      World mundo = m.getWorld();
      if (!mundo.equals(referencia.getWorld()) || navegacao == null && !m.isInWater()) {
         return false;
      }

      UUID id = m.getUniqueId();
      CaminhoAquatico.Ponto inicio = ponto(m.getLocation());
      CaminhoAquatico.Ponto alvo = ponto(referencia);
      Predicate<Location> navegavel = navegacao == null ? HabitatCidadao::submersoCarregado : navegacao::pontoValido;
      Nado atual = this.nadadores.get(id);
      if (atual != null && atual.mundo.equals(mundo) && atual.referencia.equals(alvo) && atual.posto == posto
         && (atual.navegacao == null) == (navegacao == null)
         && navegavel.test(atual.passos.getLast()) && destino.test(ponto(atual.passos.getLast()))) {
         return true;
      }

      BuscaSemRota anterior = this.buscasSemRota.get(id);
      long agora = System.currentTimeMillis();
      if (anterior != null && anterior.ate() > agora && anterior.mundo().equals(mundo)
         && anterior.origem().equals(inicio) && anterior.referencia().equals(alvo) && anterior.posto() == posto
         && anterior.misto() == (navegacao != null)) {
         return false;
      }

      List<CaminhoAquatico.Ponto> caminho = CaminhoAquatico.buscarAte(
         inicio, destino, estimativa,
         q -> q.distancia(inicio) <= 64 && navegavel.test(local(mundo, q)),
         (a, b) -> navegacao == null || navegacao.trechoValido(local(mundo, a), local(mundo, b)),
         2048
      );
      if (caminho.isEmpty()) {
         this.pararNado(m);
         this.buscasSemRota.put(id, new BuscaSemRota(mundo, inicio, alvo, posto, navegacao != null, agora + 2000L));
         return false;
      }

      this.buscasSemRota.remove(id);
      Deque<Location> passos = new ArrayDeque<>();
      for (CaminhoAquatico.Ponto q : caminho) {
         passos.add(local(mundo, q));
      }

      this.assumirNado(m);
      m.getPathfinder().stopPathfinding();
      this.nadadores.put(id, new Nado(mundo, alvo, posto, passos, navegacao));
      return true;
   }

   private static CaminhoAquatico.Ponto ponto(Location l) {
      return new CaminhoAquatico.Ponto(l.getBlockX(), l.getBlockY(), l.getBlockZ());
   }

   private static Location local(World w, CaminhoAquatico.Ponto q) {
      return new Location(w, q.x() + 0.5, q.y() + 0.015625, q.z() + 0.5);
   }

   private static boolean submersoCarregado(Location l) {
      World w = l.getWorld();
      return w != null && l.getBlockY() >= w.getMinHeight() && l.getBlockY() < w.getMaxHeight() - 1
         && w.isChunkLoaded(l.getBlockX() >> 4, l.getBlockZ() >> 4) && submerso(l);
   }

   public void pararNado(Mob m) {
      UUID id = m.getUniqueId();
      this.nadadores.remove(id);
      if (m.isInWater()) {
         this.assumirNado(m);
         Location l = m.getLocation();
         if (submersoCarregado(l)) {
            this.repousos.put(id, l);
         } else {
            this.repousos.remove(id);
         }
         m.setVelocity(new Vector());
      } else if (this.gravidade.containsKey(id)) {
         this.devolver(id, m);
         m.setVelocity(new Vector());
      }
   }

   private void devolver(UUID id, Entity e) {
      this.nadadores.remove(id);
      this.repousos.remove(id);
      Boolean anterior = this.gravidade.remove(id);
      this.buscasSemRota.remove(id);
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
         this.subidas.remove(e.getUniqueId());
         if (this.gravidade.containsKey(e.getUniqueId()) || e.getPersistentDataContainer().has(this.kGravidade)) {
            this.devolver(e.getUniqueId(), e);
            this.abrigos.remove(e.getUniqueId());
         }
      }
   }

   @EventHandler
   public void morreu(EntityDeathEvent evento) {
      this.subidas.remove(evento.getEntity().getUniqueId());
   }

   public void tiqueNado() {
      for (UUID id : new ArrayList<>(this.gravidade.keySet())) {
         Entity e = Bukkit.getEntity(id);
         Nado n = this.nadadores.get(id);
         if (!(e instanceof Mob m) || !m.isValid() || this.raca(m) != Raca.TRITAO
            || !m.isInWater() && (n == null || n.navegacao == null)) {
            this.devolver(id, e);
            continue;
         }

         m.setJumping(false);
         Location posicao = m.getLocation();
         if (n == null) {
            Location ancora = this.repousos.get(id);
            if (ancora != null && ancora.getWorld().equals(m.getWorld()) && ancora.distanceSquared(posicao) <= 4.0
               && submersoCarregado(ancora)) {
               Vector correcao = ancora.toVector().subtract(posicao.toVector());
               double tamanho = correcao.length();
               m.setVelocity(tamanho > 0.01 ? correcao.multiply(Math.min(0.12, tamanho * 0.5) / tamanho) : new Vector());
            } else {
               this.repousos.remove(id);
               m.setVelocity(new Vector());
            }
            continue;
         }

         Location passo = n.passos.peek();
         if (!n.mundo.equals(m.getWorld()) || passo.distanceSquared(posicao) > 9.0
            || (n.navegacao == null ? !submersoCarregado(passo) : !n.navegacao.avancar(posicao, passo))) {
            this.pararNado(m);
            continue;
         }

         Vector direcao = passo.toVector().subtract(posicao.toVector());
         double distancia = direcao.length();
         if (distancia < 0.09) {
            if (n.passos.size() == 1) {
               this.pararNado(m);
            } else {
               n.passos.poll();
               n.melhorDistancia = Double.POSITIVE_INFINITY;
               n.tiquesSemAvanco = 0;
               m.setVelocity(new Vector());
            }
            continue;
         }

         if (distancia < n.melhorDistancia - 0.025) {
            n.melhorDistancia = distancia;
            n.tiquesSemAvanco = 0;
         } else if (++n.tiquesSemAvanco >= 50) {
            this.pararNado(m);
            this.buscasSemRota.put(id, new BuscaSemRota(
               n.mundo, ponto(posicao), n.referencia, n.posto, n.navegacao != null, System.currentTimeMillis() + 2000L
            ));
            continue;
         }

         m.setVelocity(direcao.multiply(Math.min(0.12, distancia) / distancia));
         m.setRotation((float)Math.toDegrees(Math.atan2(-direcao.getX(), direcao.getZ())), 0.0F);
      }
   }

   public void desligar() {
      for (UUID id : new ArrayList<>(this.gravidade.keySet())) {
         this.devolver(id, Bukkit.getEntity(id));
      }

      this.abrigos.clear();
      this.buscarAbrigoApos.clear();
      this.buscasSemRota.clear();
      this.subidas.clear();
   }

   private record Subida(int altura, int tique) {}

   private record BuscaSemRota(
      World mundo, CaminhoAquatico.Ponto origem, CaminhoAquatico.Ponto referencia, boolean posto, boolean misto, long ate
   ) {
   }

   private static final class Nado {
      private final World mundo;
      private final CaminhoAquatico.Ponto referencia;
      private final boolean posto;
      private final Deque<Location> passos;
      private final NavegacaoTritao navegacao;
      private double melhorDistancia = Double.POSITIVE_INFINITY;
      private int tiquesSemAvanco;

      private Nado(World mundo, CaminhoAquatico.Ponto referencia, boolean posto, Deque<Location> passos, NavegacaoTritao navegacao) {
         this.mundo = mundo;
         this.referencia = referencia;
         this.posto = posto;
         this.passos = passos;
         this.navegacao = navegacao;
      }
   }
}
