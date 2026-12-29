package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Raca;
import br.reinos.regras.FormasEfeito;
import java.util.function.BooleanSupplier;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.util.Vector;

/** Partículas e sons dos poderes raciais. Só aparência: dano, alcance e duração ficam em {@link Poderes}. */
public final class EfeitosRacas extends PincelEfeitos {
   private static final Cor BRASA = Cor.de(0xFF9628, 0x461E14);
   private static final Cor PEDRA = Cor.de(0xB4B4B4, 0x505050);
   private static final Cor VENTO = Cor.de(0xE8FFF4, 0x78C8B4);
   private static final Cor FOLHA = Cor.de(0xBEFF78, 0x2D8C32);
   private static final Cor SOMBRA = Cor.de(0x8C46D2, 0x1E0A32);
   private static final Cor SUJO = Cor.de(0x96A03C, 0x3C4619);
   private static final Cor FURIA = Cor.de(0xFF3C28, 0x640A0A);
   private static final Cor TERRA = Cor.de(0xB48250, 0x5A3C1E);
   private static final Cor TUMULO = Cor.de(0xC8FFBE, 0x32A05A);
   private static final Cor SANGUE = Cor.de(0xE61E32, 0x500010);
   private static final Cor MAR = Cor.de(0x78DCFF, 0x1450B4);
   private static final Cor FADA = Cor.de(0xFFB4F0, 0xFFE682);
   private static final Cor FAIXA = Cor.de(0xFAF0D2, 0xBEAA78);
   private static final Cor TEIA = Cor.de(0xFFFFFF, 0xB4B4C8);
   private static final Cor RAPOSA = Cor.de(0xFFB45A, 0x5A78FF);
   private static final Cor DIVINO = Cor.de(0xFFF5BE, 0xE6A01E);

   EfeitosRacas(ReinosPlugin p) {
      super(p);
   }

   /** Chamado quando o poder já funcionou; {@code ainda} diz se ele continua valendo. */
   public void usar(Raca raca, LivingEntity quem, LivingEntity alvo, BooleanSupplier ainda) {
      double alcance = Poderes.alcance(raca);
      double alto = altura(quem);
      Vista v = raca == Raca.ELFO_SOMBRIO || raca == Raca.KITSUNE || raca == Raca.LICANTROPO ? so(quem) : de(quem);
      switch (raca) {
         case ANAO -> {
            this.somDe(quem, Sound.BLOCK_DEEPSLATE_PLACE, 1.0F, 0.6F);
            this.somDe(quem, Sound.ENTITY_IRON_GOLEM_REPAIR, 0.5F, 0.6F);
            this.orbita(quem, Material.COBBLESTONE, 5, 26, 0.65F, PEDRA);
            this.lascas(v, quem.getLocation().add(0.0, 0.2, 0.0), Material.STONE, 24, 0.5);
            this.brilho(v, quem, PEDRA, ainda);
         }
         case GNOMO -> {
            this.somDe(quem, Sound.ENTITY_BREEZE_JUMP, 0.8F, 1.4F);
            this.onda(v, quem.getLocation(), 1.6, VENTO, 4);
            this.rastro(v, quem, 40, VENTO);
         }
         case ELFO -> {
            this.somDe(quem, Sound.ITEM_CROSSBOW_LOADING_END, 0.8F, 1.2F);
            this.somDe(quem, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.9F, 1.5F);
            this.espiral(v, quem, alto, FOLHA);
            this.brilho(v, quem, FOLHA, ainda);
         }
         case ELFO_SOMBRIO -> {
            this.somSo(quem, Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 0.7F, 0.7F);
            this.esfera(v, quem.getLocation().add(0.0, alto * 0.6, 0.0), 1.4, SOMBRA, true);
            this.solta(v, Particle.LARGE_SMOKE, quem.getLocation().add(0.0, 0.5, 0.0), 14, 0.3, 0.02);
         }
         case GOBLIN -> {
            this.somDe(quem, Sound.ENTITY_FIREWORK_ROCKET_BLAST, 0.8F, 0.6F);
            this.somDe(quem, Sound.BLOCK_FIRE_EXTINGUISH, 0.5F, 0.7F);
            Location c = quem.getLocation();
            this.onda(v, c, alcance, SUJO, 7);
            this.animar(7, 1, i -> {
               for (Vector q : FormasEfeito.anel(alcance * (i + 1) / 7.0, 5, i)) {
                  this.solta(v, Particle.LARGE_SMOKE, c.clone().add(q).add(0.0, 0.5, 0.0), 2, 0.2, 0.01);
               }
            });
         }
         case ORC -> {
            this.somDe(quem, Sound.ENTITY_PIGLIN_BRUTE_ANGRY, 1.0F, 0.7F);
            this.onda(v, quem.getLocation(), 1.8, FURIA, 5);
            this.espiral(v, quem, alto, FURIA);
            this.brilho(v, quem, FURIA, ainda);
         }
         case MEIO_GIGANTE -> {
            this.somDe(quem, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 1.0F, 0.7F);
            Location c = quem.getLocation();
            Material chao = c.clone().subtract(0.0, 0.2, 0.0).getBlock().getType();
            Material pedra = chao.isSolid() ? chao : Material.STONE;
            this.onda(v, c, alcance, TERRA, 6);
            this.animar(6, 1, i -> {
               for (Vector q : FormasEfeito.anel(alcance * (i + 1) / 6.0, 8, i * 0.4)) {
                  this.lascas(v, c.clone().add(q).add(0.0, 0.2, 0.0), pedra, 5, 0.2);
               }
            });
         }
         case DRACONIANO -> this.sopro(quem, alcance, Poderes.COSSENO_SOPRO);
         case MORTO_VIVO -> {
            this.somDe(quem, Sound.ENTITY_WITHER_AMBIENT, 0.4F, 0.6F);
            this.espiral(v, quem, alto, TUMULO, i -> {
               if (i % 4 == 0) {
                  this.solta(v, Particle.SOUL, quem.getLocation().add(0.0, 0.2, 0.0), 1, 0.4, 0.02);
               }
            });
            this.brilho(v, quem, TUMULO, ainda);
         }
         case VAMPIRO -> {
            this.somDe(quem, Sound.ENTITY_BAT_TAKEOFF, 0.5F, 0.7F);
            this.somDe(quem, Sound.ENTITY_WARDEN_HEARTBEAT, 0.8F, 1.3F);
            this.espiral(v, quem, alto, SANGUE);
            this.brilho(v, quem, SANGUE, ainda);
         }
         case TRITAO -> {
            this.somDe(quem, Sound.ITEM_TRIDENT_THROW, 0.7F, 0.8F);
            this.feixe(v, quem, alvo, MAR, 4);
            this.som(alvo, Sound.ENTITY_DOLPHIN_SPLASH, 1.0F, 0.8F);
            this.solta(TODOS, Particle.SPLASH, meio(alvo), 40, 0.5, 0.1);
            double raio = Math.max(0.9, alvo.getHeight() * 0.6);
            this.animar(alvo, 20, 4, i -> {
               for (int k = 0; k < 14; k++) {
                  Vector q = new Vector(this.r.nextGaussian(), this.r.nextGaussian(), this.r.nextGaussian()).add(new Vector(0.0, 0.01, 0.0)).normalize();
                  this.po(TODOS, meio(alvo).add(q.multiply(raio)), MAR, 1.1F);
               }
            });
         }
         case LICANTROPO -> {
            this.somSo(quem, Sound.ENTITY_WOLF_BIG_GROWL, 0.9F, 0.8F);
            this.feixe(v, quem, alvo, SANGUE, 6);
            this.espiral(v, alvo, alvo.getHeight(), SANGUE);
         }
         case FADA -> {
            this.somDe(quem, Sound.ENTITY_ALLAY_ITEM_THROWN, 0.8F, 1.3F);
            this.feixe(v, quem, alvo, FADA, 4);
            this.som(alvo, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.0F, 1.6F);
            this.circulo(TODOS, alvo.getLocation(), 1.2, FADA);
            this.espiral(TODOS, alvo, alvo.getHeight(), FADA, i -> {
               if (i % 3 == 0) {
                  this.solta(TODOS, Particle.END_ROD, alvo.getLocation().add(0.0, 0.3, 0.0), 1, 0.4, 0.02);
               }
            });
         }
         case MUMIA -> {
            this.somDe(quem, Sound.ITEM_ARMOR_EQUIP_LEATHER, 1.0F, 0.6F);
            this.feixe(v, quem, alvo, FAIXA, 4);
            this.som(alvo, Sound.BLOCK_WOOL_PLACE, 1.0F, 0.6F);
            this.animar(alvo, 10, 4, i -> {
               for (int faixa = 0; faixa < 3; faixa++) {
                  double y = alvo.getHeight() * (0.2 + faixa * 0.28);
                  for (Vector q : FormasEfeito.anel(alvo.getWidth() * 0.5 + 0.2, 12, faixa)) {
                     this.po(TODOS, alvo.getLocation().add(q).add(0.0, y + q.getX() * 0.3, 0.0), FAIXA, 1.0F);
                  }
               }
            });
         }
         case SACI -> {
            this.somDe(quem, Sound.ENTITY_BREEZE_WHIRL, 0.9F, 1.2F);
            this.animar(quem, 16, 1, i -> {
               for (int k = 0; k < 5; k++) {
                  double t = k / 4.0;
                  for (Vector q : FormasEfeito.anel(0.35 + t * 0.7, 2, i * 0.7 + t * 4.0)) {
                     this.po(v, quem.getLocation().add(q).add(0.0, 0.1 + alto * t, 0.0), VENTO, 1.2F);
                  }
               }
            });
         }
         case ANANSI -> {
            this.somDe(quem, Sound.BLOCK_COBWEB_PLACE, 1.0F, 0.7F);
            this.somDe(quem, Sound.ENTITY_SPIDER_AMBIENT, 0.6F, 0.7F);
            Location c = quem.getLocation().add(0.0, 0.15, 0.0);
            this.animar(8, 1, i -> {
               double raio = alcance * (i + 1) / 8.0;
               for (Vector q : FormasEfeito.anel(raio, 8, 0.0)) {
                  this.po(v, c.clone().add(q), TEIA, 1.4F);
               }
               if (i % 2 == 1) {
                  for (Vector q : FormasEfeito.anel(raio, FormasEfeito.pontos(raio, 40), 0.0)) {
                     this.po(v, c.clone().add(q), TEIA, 1.0F);
                  }
               }
            });
         }
         case KITSUNE -> {
            this.somSo(quem, Sound.ENTITY_FOX_TELEPORT, 0.8F, 1.2F);
            this.esfera(v, quem.getLocation().add(0.0, alto * 0.6, 0.0), 1.3, RAPOSA, false);
            this.solta(v, Particle.SOUL_FIRE_FLAME, quem.getLocation().add(0.0, 0.6, 0.0), 12, 0.35, 0.03);
         }
         case VALHALLA -> {
            this.somDe(quem, Sound.ITEM_SHIELD_BLOCK, 0.8F, 1.3F);
            this.somDe(quem, Sound.BLOCK_BELL_USE, 0.6F, 0.8F);
            this.coluna(v, quem, DIVINO);
            this.orbita(quem, Material.GOLDEN_AXE, 3, 26, 0.7F, DIVINO);
            this.brilho(v, quem, DIVINO, ainda);
         }
         case ARBOREO -> {
            this.somDe(quem, Sound.BLOCK_ROOTS_BREAK, 1.0F, 0.6F);
            this.somDe(quem, Sound.BLOCK_AZALEA_LEAVES_PLACE, 1.0F, 0.8F);
            this.circulo(v, quem.getLocation(), 1.4, FOLHA);
            this.espiral(v, quem, alto, FOLHA);
            this.lascas(v, quem.getLocation().add(0.0, 0.2, 0.0), Material.MANGROVE_ROOTS, 20, 0.6);
            this.brilho(v, quem, FOLHA, ainda);
         }
         case HUMANO -> {
         }
      }
   }

   /** Draconiano: jato de fogo no mesmo cone que queima os alvos. */
   private void sopro(LivingEntity quem, double alcance, double cosseno) {
      Vista v = TODOS;
      Vector dir = quem.getEyeLocation().getDirection();
      this.som(quem, Sound.ENTITY_ENDER_DRAGON_GROWL, 0.35F, 1.7F);
      this.som(quem, Sound.ITEM_FIRECHARGE_USE, 0.9F, 0.7F);
      this.animar(quem, 10, 1, i -> {
         Location boca = quem.getEyeLocation().add(dir.clone().multiply(0.7)).subtract(0.0, 0.35, 0.0);
         for (Vector q : FormasEfeito.cone(dir, 0.94, 12, this.r)) {
            this.jato(v, Particle.FLAME, boca, q, alcance * (0.05 + this.r.nextDouble() * 0.03));
         }
         for (Vector q : FormasEfeito.cone(dir, cosseno, 8, this.r)) {
            this.jato(v, Particle.SMALL_FLAME, boca, q, alcance * (0.035 + this.r.nextDouble() * 0.03));
         }
         for (Vector q : FormasEfeito.cone(dir, 0.97, 4, this.r)) {
            this.po(v, boca.clone().add(q.multiply(0.6 + this.r.nextDouble() * alcance * 0.4)), BRASA, 1.3F);
         }
         if (i % 3 == 0) {
            boca.getWorld().spawnParticle(Particle.LAVA, boca.clone().add(dir.clone().multiply(alcance * 0.5)), 1, 0.6, 0.3, 0.6, 0.0);
            this.som(quem, Sound.ENTITY_BLAZE_SHOOT, 0.45F, 0.6F + i * 0.03F);
         }
      });
   }

   /** Morto-vivo e vampiro: a vida corre do alvo para quem mordeu. */
   public void drenou(LivingEntity quem, LivingEntity alvo, boolean vampiro) {
      Vista v = de(quem);
      this.som(alvo, vampiro ? Sound.ENTITY_PHANTOM_BITE : Sound.ENTITY_ZOMBIE_INFECT, 0.7F, vampiro ? 0.9F : 1.3F);
      if (vampiro) {
         this.riscos(TODOS, quem, alvo, SANGUE, 2, false);
      }
      this.feixe(v, alvo, quem, vampiro ? SANGUE : TUMULO, 6);
   }

   /** Elfo: rastro da flecha preparada. */
   public void flecha(LivingEntity quem, Entity flecha) {
      this.somDe(quem, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 0.7F, 1.6F);
      this.seguir(TODOS, flecha, FOLHA, null);
   }

   /** Licantropo: o salto do bote. */
   public void bote(LivingEntity quem) {
      Vista v = de(quem);
      this.somDe(quem, Sound.ENTITY_WOLF_BIG_GROWL, 1.0F, 0.7F);
      this.rastro(v, quem, 8, SANGUE);
   }

   /** Licantropo: três garras no alvo do bote. */
   public void garras(LivingEntity quem, LivingEntity alvo) {
      this.som(alvo, Sound.ENTITY_PLAYER_ATTACK_CRIT, 1.0F, 0.7F);
      this.riscos(TODOS, quem, alvo, SANGUE, 3, false);
      this.solta(TODOS, Particle.DAMAGE_INDICATOR, meio(alvo), 6, 0.3, 0.1);
   }
}
