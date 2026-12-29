package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.regras.FormasEfeito;
import java.util.Collection;
import java.util.function.BooleanSupplier;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

/** Partículas e sons das habilidades de classe. Só aparência: dano, alcance e duração ficam em {@link Habilidades}. */
public final class EfeitosClasses extends PincelEfeitos {
   private static final Cor ACO = Cor.de(0xCEE0F0, 0x4682DC);
   private static final Cor GRITO = Cor.de(0xE63C32, 0x5A0A14);
   private static final Cor FURIA = Cor.de(0xFF7828, 0x8C140A);
   private static final Cor TERRA = Cor.de(0xB48250, 0x5A3C1E);
   private static final Cor OURO = Cor.de(0xFFF0A0, 0xE69614);
   private static final Cor LUZ = Cor.de(0xFFFFFF, 0xFFDC78);
   private static final Cor FLECHA = Cor.de(0xDCFFFF, 0x50B4A0);
   private static final Cor CACA = Cor.de(0xDCBE82, 0x785028);
   private static final Cor MIRA = Cor.de(0xFF3232, 0x960014);
   private static final Cor FUMACA = Cor.de(0x787882, 0x1E1E28);
   private static final Cor SANGUE = Cor.de(0xE61E32, 0x500010);
   private static final Cor VENENO = Cor.de(0xA0F03C, 0x285A14);
   private static final Cor VAZIO = Cor.de(0xD282FF, 0x32145A);
   private static final Cor BRASA = Cor.de(0xFF9628, 0x781E50);
   private static final Cor RAIZ = Cor.de(0xD2AA64, 0x643C1E);
   private static final Cor ALMA = Cor.de(0x8CFFDC, 0x145050);
   private static final Cor FOLHA = Cor.de(0xBEFF78, 0x2D8C32);
   private static final Cor BRISA = Cor.de(0xA0E6FF, 0x3C78DC);
   private static final Cor CURA = Cor.de(0xFFB4C8, 0xFFE6A0);
   private static final Cor POCAO = Cor.de(0xFF8CE6, 0x8C28B4);
   private static final Cor MOTOR = Cor.de(0xFFD28C, 0x5A646E);
   private static final Cor[] CANCOES = new Cor[]{Cor.de(0xFFF082, 0xF0A01E), Cor.de(0xFF6E5A, 0xA01428), Cor.de(0xAAFFAA, 0x3CB478)};
   private static final float[][] MELODIAS = new float[][]{{1.0F, 1.26F, 1.5F, 2.0F}, {0.75F, 0.75F, 1.0F, 1.12F}, {1.5F, 1.26F, 1.0F, 1.26F}};

   EfeitosClasses(ReinosPlugin p) {
      super(p);
   }

   // Guerreiro

   public void investida(LivingEntity quem, int ticks) {
      Vista v = de(quem);
      this.som(quem, Sound.ITEM_TRIDENT_RIPTIDE_1, 0.5F, 1.5F);
      this.rastro(v, quem, ticks, ACO);
   }

   /** Corte no fim da investida ou da carga. */
   public void golpe(LivingEntity quem, double alcance, Collection<? extends LivingEntity> atingidos, boolean montado) {
      this.som(quem, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1.0F, 0.8F);
      this.corte(quem, alcance, montado ? OURO : ACO);
      this.acertou(quem, atingidos);
   }

   private void acertou(LivingEntity quem, Collection<? extends LivingEntity> atingidos) {
      if (!atingidos.isEmpty()) {
         this.emCada(TODOS, atingidos, Particle.CRIT, 12);
         this.som(quem, Sound.ENTITY_PLAYER_ATTACK_STRONG, 0.9F, 0.8F);
      }
   }

   public void grito(LivingEntity quem, double alcance, Collection<? extends LivingEntity> provocados) {
      Vista v = de(quem);
      this.som(quem, Sound.ENTITY_RAVAGER_ROAR, 1.0F, 1.0F);
      this.onda(v, quem.getLocation(), alcance, GRITO, 10);
      for (LivingEntity e : provocados) {
         e.getWorld().spawnParticle(Particle.ANGRY_VILLAGER, e.getLocation().add(0.0, e.getHeight() + 0.3, 0.0), 3, 0.25, 0.1, 0.25, 0.0);
      }
   }

   public void escudo(LivingEntity quem) {
      Vista v = de(quem);
      this.som(quem, Sound.ITEM_SHIELD_BLOCK, 1.0F, 0.8F);
      this.som(quem, Sound.ITEM_ARMOR_EQUIP_NETHERITE, 1.0F, 0.8F);
      this.orbita(quem, Material.SHIELD, 3, 26, 1.0F, ACO);
      this.brilho(v, quem, ACO, () -> quem.hasPotionEffect(PotionEffectType.RESISTANCE));
   }

   // Berserker

   public void furia(LivingEntity quem) {
      Vista v = de(quem);
      this.somDe(quem, Sound.ENTITY_VINDICATOR_CELEBRATE, 1.0F, 0.6F);
      this.somDe(quem, Sound.ITEM_FIRECHARGE_USE, 0.5F, 0.6F);
      this.espiral(v, quem, altura(quem), FURIA, i -> this.jato(v, Particle.SMALL_FLAME, quem.getLocation().add(this.r.nextGaussian() * 0.4, 0.2, this.r.nextGaussian() * 0.4), new Vector(0, 1, 0), 0.08));
      this.brilho(v, quem, FURIA, () -> quem.hasPotionEffect(PotionEffectType.STRENGTH));
   }

   public void giro(LivingEntity quem, double alcance, Collection<? extends LivingEntity> atingidos) {
      Vista v = de(quem);
      this.som(quem, Sound.ENTITY_PLAYER_ATTACK_SWEEP, 1.0F, 0.6F);
      this.som(quem, Sound.ITEM_TRIDENT_RIPTIDE_1, 0.4F, 0.9F);
      Location l = quem.getLocation().add(0.0, altura(quem) * 0.65, 0.0);
      double inicio = Math.toRadians(l.getYaw());
      this.animar(6, 1, i -> {
         for (int z = 0; z < 12; z++) {
            double a = inicio + (i * 12 + z) * Math.PI * 2.0 / 72.0;
            for (int faixa = 0; faixa < 3; faixa++) {
               double raio = alcance - faixa * 0.25;
               this.po(v, l.clone().add(Math.cos(a) * raio, 0.0, Math.sin(a) * raio), faixa == 0 ? new Cor(Color.WHITE, FURIA.para()) : FURIA, 1.7F - faixa * 0.4F);
            }
            if (z == 6) {
               this.solta(v, Particle.SWEEP_ATTACK, l.clone().add(Math.cos(a) * alcance * 0.75, 0.0, Math.sin(a) * alcance * 0.75), 1, 0.0, 0.0);
            }
         }
      });
      this.acertou(quem, atingidos);
   }

   public void salto(LivingEntity quem, int ticks) {
      Vista v = de(quem);
      this.som(quem, Sound.ENTITY_BREEZE_JUMP, 0.8F, 0.7F);
      this.onda(v, quem.getLocation(), 1.4, TERRA, 4);
      this.rastro(v, quem, ticks, FURIA);
   }

   /** Pancada no chão: salto esmagador e pisoteio. */
   public void impacto(LivingEntity quem, double alcance, boolean pesado) {
      Vista v = de(quem);
      this.som(quem, pesado ? Sound.ITEM_MACE_SMASH_GROUND_HEAVY : Sound.ITEM_MACE_SMASH_GROUND, 1.0F, pesado ? 0.8F : 1.0F);
      this.pancada(v, quem.getLocation(), alcance, TERRA);
      if (pesado) {
         this.som(quem, Sound.ENTITY_GENERIC_EXPLODE, 0.5F, 1.0F);
         this.solta(v, Particle.EXPLOSION, quem.getLocation().add(0.0, 0.3, 0.0), 2, 0.4, 0.0);
      } else {
         this.som(quem, Sound.ENTITY_HORSE_LAND, 1.0F, 0.7F);
      }
   }

   private void pancada(Vista v, Location c, double alcance, Cor cor) {
      Material m = c.clone().subtract(0.0, 0.2, 0.0).getBlock().getType();
      Material chao = m.isSolid() ? m : Material.STONE;
      this.onda(v, c, alcance, cor, 6);
      this.animar(6, 1, i -> {
         for (Vector q : FormasEfeito.anel(alcance * (i + 1) / 6.0, 8, i * 0.4)) {
            this.lascas(v, c.clone().add(q).add(0.0, 0.2, 0.0), chao, 5, 0.2);
         }
      });
   }

   // Paladino

   public void escudoSagrado(LivingEntity quem) {
      Vista v = de(quem);
      this.som(quem, Sound.BLOCK_BEACON_POWER_SELECT, 0.9F, 1.3F);
      this.som(quem, Sound.ITEM_SHIELD_BLOCK, 0.7F, 1.4F);
      double raio = quem.getWidth() * 0.5 + 0.7;
      this.animar(quem, 10, 1, i -> {
         double y = altura(quem) * (i + 1) / 10.0;
         for (Vector q : FormasEfeito.anel(raio, 14, i * 0.2)) {
            this.po(v, quem.getLocation().add(q).add(0.0, y, 0.0), i > 7 ? LUZ : OURO, 1.3F);
         }
      });
      this.brilho(v, quem, OURO, () -> quem.hasPotionEffect(PotionEffectType.ABSORPTION));
   }

   public void aura(LivingEntity quem, double alcance, Collection<? extends LivingEntity> aliados) {
      this.som(quem, Sound.BLOCK_BEACON_ACTIVATE, 0.8F, 1.3F);
      this.apoio(quem, alcance, aliados, OURO);
   }

   private void apoio(LivingEntity quem, double alcance, Collection<? extends LivingEntity> aliados, Cor c) {
      Vista v = de(quem);
      this.onda(v, quem.getLocation(), alcance, c, 10);
      aliados.forEach(a -> this.espiral(de(a), a, altura(a), c));
   }

   public void golpeSagrado(LivingEntity quem, double alcance, Collection<? extends LivingEntity> atingidos) {
      Vista v = de(quem);
      this.som(quem, Sound.BLOCK_BEACON_POWER_SELECT, 0.9F, 0.8F);
      this.som(quem, Sound.BLOCK_BELL_USE, 1.0F, 0.8F);
      this.onda(v, quem.getLocation(), alcance, LUZ, 8);
      atingidos.forEach(e -> {
         this.coluna(TODOS, e, LUZ);
         this.solta(TODOS, Particle.END_ROD, meio(e), 14, 0.2, 0.12);
      });
   }

   // Cavaleiro

   public void carga(LivingEntity quem, LivingEntity montaria, int ticks) {
      Vista v = de(quem);
      this.somDe(quem, Sound.ENTITY_HORSE_GALLOP, 1.0F, 1.1F);
      this.somDe(quem, Sound.ITEM_SPEAR_USE, 1.0F, 0.8F);
      this.rastro(v, montaria, ticks, OURO);
      this.animar(montaria, ticks, 1, i -> this.lascas(v, montaria.getLocation().add(0.0, 0.1, 0.0), Material.DIRT, 3, 0.4));
   }

   public void cavalo(LivingEntity quem) {
      Vista v = de(quem);
      this.som(quem, Sound.ENTITY_HORSE_AMBIENT, 1.0F, 1.0F);
      this.circulo(v, quem.getLocation(), 1.6, OURO);
      this.solta(v, Particle.CLOUD, quem.getLocation().add(0.0, 0.3, 0.0), 14, 0.6, 0.03);
   }

   // Arqueiro

   /** Mira no chão onde as flechas vão cair; o lado do quadrado é o da queda. */
   public void chuva(LivingEntity quem, Location alvo, double raio) {
      Vista v = TODOS;
      this.som(quem, Sound.ENTITY_ARROW_SHOOT, 1.0F, 0.8F);
      this.animar(5, 2, i -> {
         this.som(alvo, Sound.ENTITY_ARROW_SHOOT, 0.4F, 0.7F + i * 0.1F);
         for (int k = 0; k < 6; k++) {
            Location g = alvo.clone().add((this.r.nextDouble() - 0.5) * 2.0 * raio, 7.0, (this.r.nextDouble() - 0.5) * 2.0 * raio);
            for (int q = 0; q < 6; q++) {
               this.po(v, g.clone().subtract(0.0, q * 0.3, 0.0), FLECHA, 0.9F);
            }
         }
      });
      this.onda(v, alvo.clone().add(0.0, 1.0, 0.0), raio, FLECHA, 6);
   }

   public void perfurante(LivingEntity quem, Entity flecha) {
      Vista v = TODOS;
      this.som(quem, Sound.ITEM_CROSSBOW_SHOOT, 1.0F, 0.7F);
      this.seguir(v, flecha, FLECHA, Particle.CRIT);
   }

   public void saltoTras(LivingEntity quem) {
      Vista v = de(quem);
      this.somDe(quem, Sound.ENTITY_BREEZE_JUMP, 0.8F, 1.2F);
      this.onda(v, quem.getLocation(), 1.4, FLECHA, 4);
      this.solta(v, Particle.CLOUD, quem.getLocation().add(0.0, 0.2, 0.0), 10, 0.3, 0.05);
      this.animar(quem, 9, 1, i -> this.po(v, quem.getLocation().add(0.0, altura(quem) * 0.5, 0.0), FLECHA, 1.3F));
   }

   // Invocações: Caçador, Necromante, Druida e Engenheiro

   public enum Invocacao {
      LOBOS(CACA, null, Sound.ENTITY_WOLF_AMBIENT, 1.0F),
      ESQUELETOS(ALMA, Particle.SOUL, Sound.ENTITY_EVOKER_PREPARE_SUMMON, 1.2F),
      SERVO(ALMA, Particle.SOUL, Sound.ENTITY_EVOKER_PREPARE_SUMMON, 0.7F),
      ABELHAS(FOLHA, Particle.HAPPY_VILLAGER, Sound.ENTITY_BEE_POLLINATE, 1.0F),
      LOBO_DRUIDA(FOLHA, Particle.HAPPY_VILLAGER, Sound.ENTITY_WOLF_AMBIENT, 1.1F),
      TORRETA(MOTOR, Particle.ELECTRIC_SPARK, Sound.BLOCK_ANVIL_USE, 1.4F);

      final Cor cor;
      final Particle solta;
      final Sound som;
      final float tom;

      Invocacao(Cor cor, Particle solta, Sound som, float tom) {
         this.cor = cor;
         this.solta = solta;
         this.som = som;
         this.tom = tom;
      }
   }

   public void invocou(LivingEntity criatura, Invocacao i) {
      Vista v = TODOS;
      Location l = criatura.getLocation();
      this.som(l, i.som, 0.6F, i.tom);
      this.circulo(v, l, criatura.getWidth() * 0.5 + 0.6, i.cor);
      if (i.solta != null) {
         this.solta(v, i.solta, l.clone().add(0.0, 0.5, 0.0), 8, 0.35, 0.03);
      }
   }

   // Armadilha do Caçador e do Engenheiro

   public void armou(Location l, double alcance) {
      this.som(l, Sound.BLOCK_IRON_TRAPDOOR_OPEN, 0.9F, 0.7F);
      this.som(l, Sound.BLOCK_TRIPWIRE_ATTACH, 1.0F, 0.8F);
      this.dentes(l, alcance, false);
   }

   public void fechou(Location l, double alcance) {
      Vista v = TODOS;
      this.som(l, Sound.BLOCK_IRON_TRAPDOOR_CLOSE, 1.0F, 0.6F);
      this.som(l, Sound.ENTITY_EVOKER_FANGS_ATTACK, 0.8F, 1.0F);
      this.dentes(l, alcance, true);
      this.solta(v, Particle.CRIT, l.clone().add(0.0, 0.6, 0.0), 24, 0.5, 0.3);
   }

   private void dentes(Location l, double alcance, boolean fechando) {
      Vista v = TODOS;
      this.animar(5, 1, i -> {
         double raio = fechando ? alcance * (1.0 - i * 0.17) : alcance;
         for (Vector q : FormasEfeito.anel(raio, 10, 0.0)) {
            double topo = fechando ? 0.3 + i * 0.2 : 0.35 - i * 0.05;
            for (double y = 0.1; y <= topo; y += 0.2) {
               this.po(v, l.clone().add(q).add(0.0, y, 0.0), ACO, 1.5F);
            }
         }
      });
   }

   public void marcou(LivingEntity quem, LivingEntity alvo) {
      Vista v = de(quem);
      this.somDe(quem, Sound.ITEM_CROSSBOW_LOADING_END, 1.0F, 0.8F);
      this.som(alvo, Sound.BLOCK_NOTE_BLOCK_BIT, 0.7F, 0.8F);
      this.feixe(v, quem, alvo, MIRA, 5);
      Vector lado = this.lado(quem, alvo);
      this.animar(alvo, 12, 2, i -> {
         Location c = meio(alvo);
         double raio = 1.3 - Math.min(i, 6) * 0.08;
         for (int k = 0; k < 20; k++) {
            double a = k * Math.PI / 10.0;
            this.po(TODOS, c.clone().add(lado.clone().multiply(Math.cos(a) * raio)).add(0.0, Math.sin(a) * raio, 0.0), MIRA, 0.9F);
         }
         for (int k = 0; k < 4; k++) {
            double a = k * Math.PI / 2.0;
            for (double d = raio * 0.7; d < raio * 1.3; d += 0.15) {
               this.po(TODOS, c.clone().add(lado.clone().multiply(Math.cos(a) * d)).add(0.0, Math.sin(a) * d, 0.0), MIRA, 0.9F);
            }
         }
      });
   }

   private Vector lado(LivingEntity quem, LivingEntity alvo) {
      Vector d = alvo.getLocation().toVector().subtract(quem.getLocation().toVector()).setY(0);
      return d.lengthSquared() < 1.0E-6 ? new Vector(1, 0, 0) : new Vector(-d.getZ(), 0.0, d.getX()).normalize();
   }

   // Ladino e Assassino: o preparo só aparece para quem usou

   public void sumiu(LivingEntity quem) {
      Vista v = TODOS;
      this.som(quem, Sound.BLOCK_FIRE_EXTINGUISH, 0.4F, 0.6F);
      this.esfera(v, quem.getLocation().add(0.0, altura(quem) * 0.6, 0.0), 1.2, FUMACA, false);
      this.solta(v, Particle.LARGE_SMOKE, quem.getLocation().add(0.0, 0.6, 0.0), 18, 0.35, 0.03);
   }

   public void preparouCostas(Player quem, BooleanSupplier ainda) {
      this.somSo(quem, Sound.ITEM_ARMOR_EQUIP_CHAIN, 0.8F, 1.6F);
      this.espiral(so(quem), quem, altura(quem), SANGUE, i -> {
      });
      this.brilho(so(quem), quem, SANGUE, ainda);
   }

   public void costas(LivingEntity quem, LivingEntity alvo) {
      Vista v = TODOS;
      this.som(alvo, Sound.ENTITY_PLAYER_ATTACK_CRIT, 1.0F, 0.6F);
      this.riscos(v, quem, alvo, SANGUE, 2, true);
      this.solta(v, Particle.CRIT, meio(alvo), 20, 0.25, 0.3);
   }

   public void arrombou(Player quem, BooleanSupplier ainda) {
      this.somSo(quem, Sound.BLOCK_CHEST_LOCKED, 0.8F, 1.4F);
      this.somSo(quem, Sound.BLOCK_TRIPWIRE_CLICK_ON, 1.0F, 1.6F);
      this.espiral(so(quem), quem, altura(quem), OURO, i -> {
      });
      this.brilho(so(quem), quem, OURO, ainda);
   }

   public void envenenou(Player quem, BooleanSupplier ainda) {
      this.somSo(quem, Sound.BLOCK_BREWING_STAND_BREW, 0.8F, 1.3F);
      this.espiral(so(quem), quem, altura(quem), VENENO, i -> {
      });
      this.brilho(so(quem), quem, VENENO, ainda);
   }

   public void veneno(LivingEntity alvo) {
      Vista v = TODOS;
      this.som(alvo, Sound.ENTITY_BEE_STING, 0.6F, 0.7F);
      this.esfera(v, meio(alvo), 0.8, VENENO, false);
   }

   /** Some num lugar e aparece em outro; usado pelo Assassino e pelo Mago. */
   public void saltou(LivingEntity quem, Location de, boolean mago) {
      Vista v = de(quem);
      Cor c = mago ? VAZIO : FUMACA;
      double alto = altura(quem) * 0.6;
      this.som(de, Sound.ENTITY_ENDERMAN_TELEPORT, 0.6F, mago ? 1.3F : 0.8F);
      this.som(quem, Sound.ENTITY_ENDERMAN_TELEPORT, 0.6F, mago ? 1.5F : 0.7F);
      this.esfera(v, de.clone().add(0.0, alto, 0.0), 1.2, c, true);
      this.solta(v, mago ? Particle.PORTAL : Particle.LARGE_SMOKE, de.clone().add(0.0, alto, 0.0), mago ? 24 : 12, 0.3, 0.1);
      this.onda(v, quem.getLocation(), 1.4, c, 4);
      if (mago) {
         this.solta(v, Particle.REVERSE_PORTAL, quem.getLocation().add(0.0, 0.4, 0.0), 24, 0.3, 0.05);
      }
   }

   public void executou(LivingEntity quem, LivingEntity alvo, boolean fatal) {
      Vista v = TODOS;
      this.som(alvo, Sound.ENTITY_PLAYER_ATTACK_CRIT, 1.0F, 0.6F);
      this.riscos(v, quem, alvo, SANGUE, 2, true);
      if (fatal) {
         this.som(alvo, Sound.ENTITY_WARDEN_ATTACK_IMPACT, 0.9F, 0.8F);
         this.esfera(v, meio(alvo), 1.6, SANGUE, false);
      }
   }

   // Mago

   public void bola(LivingEntity quem, Entity fogo) {
      Vista v = de(quem);
      this.conjurou(quem);
      this.som(quem, Sound.ENTITY_BLAZE_SHOOT, 0.8F, 0.8F);
      this.seguir(TODOS, fogo, BRASA, Particle.FLAME);
   }

   public void raizes(LivingEntity quem, double alcance, Collection<? extends LivingEntity> presos) {
      Vista v = de(quem);
      this.conjurou(quem);
      this.som(quem, Sound.BLOCK_ROOTS_BREAK, 1.0F, 0.6F);
      this.onda(v, quem.getLocation(), alcance, RAIZ, 8);
      for (LivingEntity e : presos) {
         this.lascas(TODOS, e.getLocation().add(0.0, 0.2, 0.0), Material.MANGROVE_ROOTS, 16, 0.4);
         double raio = e.getWidth() * 0.5 + 0.25;
         double topo = Math.min(1.6, e.getHeight() * 0.7);
         this.animar(e, 12, 4, i -> {
            for (Vector q : FormasEfeito.anel(raio, 4, 0.0)) {
               for (int k = 0; k <= Math.min(i * 2, 6); k++) {
                  double t = k / 6.0;
                  Vector torto = q.clone().rotateAroundY(t * 1.6).multiply(1.25 - t * 0.4);
                  this.po(TODOS, e.getLocation().add(torto).add(0.0, 0.05 + topo * t, 0.0), RAIZ, 1.2F);
               }
            }
         });
      }
   }

   private void conjurou(LivingEntity quem) {
      this.som(quem, Sound.ENTITY_EVOKER_CAST_SPELL, 0.8F, 1.2F);
   }

   // Necromante

   public void roubou(LivingEntity quem, LivingEntity alvo) {
      Vista v = de(quem);
      this.som(quem, Sound.ENTITY_WITHER_SKELETON_AMBIENT, 0.8F, 0.8F);
      this.som(alvo, Sound.ENTITY_WARDEN_HEARTBEAT, 1.0F, 1.0F);
      this.esfera(TODOS, meio(alvo), 0.9, SANGUE, true);
      this.feixe(v, alvo, quem, SANGUE, 8);
      this.espiral(v, quem, altura(quem), SANGUE);
   }

   // Druida e Clérigo

   public void curaEmArea(LivingEntity quem, double alcance, Collection<? extends LivingEntity> aliados) {
      this.somDe(quem, Sound.BLOCK_AZALEA_LEAVES_PLACE, 1.0F, 0.8F);
      this.somDe(quem, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.9F, 0.9F);
      this.apoio(quem, alcance, aliados, FOLHA);
      aliados.forEach(a -> this.solta(de(a), Particle.HEART, meio(a), 3, 0.3, 0.05));
   }

   public void cresceu(LivingEntity quem, double alcance) {
      Vista v = de(quem);
      this.somDe(quem, Sound.ITEM_BONE_MEAL_USE, 1.0F, 0.8F);
      this.somDe(quem, Sound.BLOCK_MOSS_PLACE, 1.0F, 0.8F);
      Location c = quem.getLocation();
      this.onda(v, c, alcance, FOLHA, 10);
      this.animar(10, 1, i -> {
         for (Vector q : FormasEfeito.anel(alcance * (i + 1) / 10.0, 5, i * 0.7)) {
            this.solta(v, Particle.HAPPY_VILLAGER, c.clone().add(q).add(0.0, 0.5, 0.0), 2, 0.3, 0.0);
         }
      });
   }

   public void curou(LivingEntity quem, LivingEntity curado) {
      Vista v = de(quem);
      this.som(quem, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.0F, 1.2F);
      if (!quem.equals(curado)) {
         this.feixe(v, quem, curado, CURA, 5);
      }
      this.espiral(de(curado), curado, altura(curado), CURA);
      this.solta(de(curado), Particle.HEART, meio(curado), 5, 0.35, 0.0);
   }

   public void bencao(LivingEntity quem, double alcance, Collection<? extends LivingEntity> aliados) {
      this.som(quem, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.0F, 0.8F);
      this.som(quem, Sound.BLOCK_BELL_RESONATE, 0.6F, 1.4F);
      this.apoio(quem, alcance, aliados, LUZ);
   }

   public void soproDeVida(LivingEntity quem, LivingEntity curado) {
      Vista v = de(quem);
      this.som(curado, Sound.ITEM_TOTEM_USE, 0.5F, 1.2F);
      if (!quem.equals(curado)) {
         this.feixe(v, quem, curado, LUZ, 5);
      }
      this.coluna(de(curado), curado, LUZ);
      this.circulo(de(curado), curado.getLocation(), 1.3, CURA);
      this.solta(de(curado), Particle.TOTEM_OF_UNDYING, meio(curado), 24, 0.3, 0.25);
   }

   // Xamã

   public enum Totem {
      CURA(FOLHA, 1.0F),
      DANO(FURIA, 0.6F),
      VELOCIDADE(BRISA, 1.4F);

      final Cor cor;
      final float tom;

      Totem(Cor cor, float tom) {
         this.cor = cor;
         this.tom = tom;
      }
   }

   public void fincou(Location l, Totem t) {
      Vista v = TODOS;
      this.som(l, Sound.BLOCK_STONE_PLACE, 1.0F, 0.6F);
      this.som(l, Sound.BLOCK_NOTE_BLOCK_DIDGERIDOO, 1.0F, t.tom);
      this.circulo(v, l, 1.2, t.cor);
   }

   public void pulsou(Location l, Totem t, double alcance) {
      Vista v = TODOS;
      this.som(l, Sound.BLOCK_NOTE_BLOCK_BASEDRUM, 0.5F, t.tom);
      this.onda(v, l, alcance, t.cor, 8);
      this.animar(6, 1, i -> {
         for (Vector q : FormasEfeito.anel(0.8, 3, i * 0.6)) {
            this.po(v, l.clone().add(q).add(0.0, 0.2 + i * 0.2, 0.0), t.cor, 1.2F);
         }
      });
   }

   // Bardo

   public void cancao(LivingEntity quem, int n, double alcance, Collection<? extends LivingEntity> ouvintes) {
      Vista v = de(quem);
      Cor c = CANCOES[n - 1];
      float[] notas = MELODIAS[n - 1];
      this.animar(quem, notas.length, 4, i -> {
         this.som(quem, n == 2 ? Sound.BLOCK_NOTE_BLOCK_GUITAR : Sound.BLOCK_NOTE_BLOCK_HARP, 1.0F, notas[i]);
         for (Vector q : FormasEfeito.anel(1.1, 3, i * 0.8)) {
            this.solta(v, Particle.NOTE, quem.getLocation().add(q).add(0.0, altura(quem) * 0.8, 0.0), 1, 0.1, 1.0);
         }
      });
      this.apoio(quem, alcance, ouvintes, c);
   }

   // Alquimista

   public void arremessou(LivingEntity quem, Entity pocao) {
      Vista v = de(quem);
      this.som(quem, Sound.ENTITY_SPLASH_POTION_THROW, 1.0F, 0.8F);
      this.seguir(TODOS, pocao, POCAO, Particle.WITCH);
   }

   public void estourou(Location l, double alcance) {
      Vista v = TODOS;
      this.som(l, Sound.ENTITY_SPLASH_POTION_BREAK, 1.0F, 0.7F);
      this.som(l, Sound.ENTITY_GENERIC_EXPLODE, 0.8F, 1.3F);
      this.solta(v, Particle.EXPLOSION, l.clone().add(0.0, 0.5, 0.0), 2, 0.5, 0.0);
      this.esfera(v, l.clone().add(0.0, 0.5, 0.0), alcance * 0.7, POCAO, false);
      this.onda(v, l, alcance, POCAO, 5);
   }

   public void nevoa(LivingEntity quem, double alcance) {
      Vista v = de(quem);
      this.som(quem, Sound.BLOCK_BREWING_STAND_BREW, 1.0F, 1.0F);
      this.som(quem, Sound.ENTITY_SPLASH_POTION_BREAK, 0.6F, 1.2F);
      this.onda(v, quem.getLocation(), alcance, CURA, 8);
   }

   public void bebeu(LivingEntity quem, PotionEffectType tipo) {
      Vista v = de(quem);
      this.som(quem, Sound.ENTITY_GENERIC_DRINK, 1.0F, 1.0F);
      this.som(quem, Sound.BLOCK_BREWING_STAND_BREW, 0.7F, 1.4F);
      this.espiral(v, quem, altura(quem), new Cor(tipo.getColor(), POCAO.para()));
      this.solta(v, Particle.WITCH, quem.getLocation().add(0.0, 0.6, 0.0), 10, 0.35, 0.0);
   }

   // Engenheiro

   public void catapulta(LivingEntity quem, Location alvo, double alcance) {
      Vista v = de(quem);
      this.som(quem, Sound.ENTITY_BREEZE_SHOOT, 0.8F, 0.6F);
      this.som(alvo, Sound.ENTITY_GENERIC_EXPLODE, 1.0F, 0.8F);
      this.som(alvo, Sound.ITEM_MACE_SMASH_GROUND, 1.0F, 0.6F);
      Vector de = quem.getLocation().add(0.0, altura(quem), 0.0).toVector();
      int n = (int)Math.max(8.0, Math.min(60.0, de.distance(alvo.toVector()) * 2.5));
      for (Vector q : FormasEfeito.arco(de, alvo.toVector(), 3.0, n)) {
         this.po(v, q.toLocation(alvo.getWorld()), MOTOR, 1.4F);
      }
      this.solta(TODOS, Particle.EXPLOSION, alvo.clone().add(0.0, 0.5, 0.0), 4, 0.8, 0.0);
      this.pancada(TODOS, alvo, alcance, MOTOR);
      this.lascas(TODOS, alvo.clone().add(0.0, 0.4, 0.0), Material.COBBLESTONE, 40, 0.8);
   }
}
