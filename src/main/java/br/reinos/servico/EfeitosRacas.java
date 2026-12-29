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
import org.bukkit.entity.Player;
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
   private static final Cor TUMULO = Cor.de(0x82E678, 0x1E3C28);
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
      switch (raca) {
         case ANAO -> {
            this.som(quem, Sound.BLOCK_DEEPSLATE_PLACE, 1.0F, 0.6F);
            this.som(quem, Sound.ENTITY_IRON_GOLEM_REPAIR, 0.5F, 0.6F);
            this.orbita(quem, Material.COBBLESTONE, 5, 26, 0.45F, PEDRA);
            this.lascas(quem.getLocation().add(0.0, 0.2, 0.0), Material.STONE, 24, 0.5);
            this.brilho(quem, PEDRA, ainda);
         }
         case GNOMO -> {
            this.som(quem, Sound.ENTITY_BREEZE_JUMP, 0.8F, 1.4F);
            this.onda(quem.getLocation(), 1.6, VENTO, 4);
            this.rastro(quem, 40, VENTO);
         }
         case ELFO -> {
            this.som(quem, Sound.ITEM_CROSSBOW_LOADING_END, 0.8F, 1.2F);
            this.som(quem, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.9F, 1.5F);
            this.espiral(quem, alto, FOLHA);
            this.brilho(quem, FOLHA, ainda);
         }
         case ELFO_SOMBRIO -> {
            this.som(quem, Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 0.7F, 0.7F);
            this.esfera(quem.getLocation().add(0.0, alto * 0.6, 0.0), 1.4, SOMBRA, true);
            this.solta(Particle.LARGE_SMOKE, quem.getLocation().add(0.0, 0.5, 0.0), 14, 0.3, 0.02);
         }
         case GOBLIN -> {
            this.som(quem, Sound.ENTITY_FIREWORK_ROCKET_BLAST, 0.8F, 0.6F);
            this.som(quem, Sound.BLOCK_FIRE_EXTINGUISH, 0.5F, 0.7F);
            Location c = quem.getLocation();
            this.onda(c, alcance, SUJO, 7);
            this.animar(7, 1, i -> {
               for (Vector v : FormasEfeito.anel(alcance * (i + 1) / 7.0, 5, i)) {
                  this.solta(Particle.LARGE_SMOKE, c.clone().add(v).add(0.0, 0.5, 0.0), 2, 0.2, 0.01);
               }
            });
         }
         case ORC -> {
            this.som(quem, Sound.ENTITY_PIGLIN_BRUTE_ANGRY, 1.0F, 0.7F);
            this.onda(quem.getLocation(), 1.8, FURIA, 5);
            this.espiral(quem, alto, FURIA);
            this.brilho(quem, FURIA, ainda);
         }
         case MEIO_GIGANTE -> {
            this.som(quem, Sound.ITEM_MACE_SMASH_GROUND_HEAVY, 1.0F, 0.7F);
            Location c = quem.getLocation();
            Material chao = c.clone().subtract(0.0, 0.2, 0.0).getBlock().getType();
            Material pedra = chao.isSolid() ? chao : Material.STONE;
            this.onda(c, alcance, TERRA, 6);
            this.animar(6, 1, i -> {
               for (Vector v : FormasEfeito.anel(alcance * (i + 1) / 6.0, 8, i * 0.4)) {
                  this.lascas(c.clone().add(v).add(0.0, 0.2, 0.0), pedra, 5, 0.2);
               }
            });
         }
         case DRACONIANO -> this.sopro(quem, alcance, Poderes.COSSENO_SOPRO);
         case MORTO_VIVO -> {
            this.som(quem, Sound.ENTITY_WITHER_AMBIENT, 0.4F, 0.6F);
            this.espiral(null, quem, alto, TUMULO, i -> {
               if (i % 4 == 0) {
                  this.solta(Particle.SOUL, quem.getLocation().add(0.0, 0.2, 0.0), 1, 0.4, 0.02);
               }
            });
            this.brilho(quem, TUMULO, ainda);
         }
         case VAMPIRO -> {
            this.som(quem, Sound.ENTITY_BAT_TAKEOFF, 0.5F, 0.7F);
            this.som(quem, Sound.ENTITY_WARDEN_HEARTBEAT, 0.8F, 1.3F);
            this.espiral(quem, alto, SANGUE);
            this.brilho(quem, SANGUE, ainda);
         }
         case TRITAO -> {
            this.som(quem, Sound.ITEM_TRIDENT_THROW, 0.7F, 0.8F);
            this.feixe(null, quem, alvo, MAR, 4);
            this.som(alvo, Sound.ENTITY_DOLPHIN_SPLASH, 1.0F, 0.8F);
            this.solta(Particle.SPLASH, meio(alvo), 40, 0.5, 0.1);
            double raio = Math.max(0.9, alvo.getHeight() * 0.6);
            this.animar(alvo, 20, 4, i -> {
               for (int k = 0; k < 14; k++) {
                  Vector v = new Vector(this.r.nextGaussian(), this.r.nextGaussian(), this.r.nextGaussian()).add(new Vector(0.0, 0.01, 0.0)).normalize();
                  this.po(meio(alvo).add(v.multiply(raio)), MAR, 1.1F);
               }
            });
         }
         case LICANTROPO -> {
            if (quem instanceof Player so) {
               this.somSo(so, Sound.ENTITY_WOLF_BIG_GROWL, 0.9F, 0.8F);
               this.feixe(so, quem, alvo, SANGUE, 6);
               this.espiral(so, alvo, alvo.getHeight(), SANGUE, i -> {
               });
            }
         }
         case FADA -> {
            this.som(quem, Sound.ENTITY_ALLAY_ITEM_THROWN, 0.8F, 1.3F);
            this.feixe(null, quem, alvo, FADA, 4);
            this.som(alvo, Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1.0F, 1.6F);
            this.circulo(alvo.getLocation(), 1.2, FADA);
            this.espiral(null, alvo, alvo.getHeight(), FADA, i -> {
               if (i % 3 == 0) {
                  this.solta(Particle.END_ROD, alvo.getLocation().add(0.0, 0.3, 0.0), 1, 0.4, 0.02);
               }
            });
         }
         case MUMIA -> {
            this.som(quem, Sound.ITEM_ARMOR_EQUIP_LEATHER, 1.0F, 0.6F);
            this.feixe(null, quem, alvo, FAIXA, 4);
            this.som(alvo, Sound.BLOCK_WOOL_PLACE, 1.0F, 0.6F);
            this.animar(alvo, 10, 4, i -> {
               for (int faixa = 0; faixa < 3; faixa++) {
                  double y = alvo.getHeight() * (0.2 + faixa * 0.28);
                  for (Vector v : FormasEfeito.anel(alvo.getWidth() * 0.5 + 0.2, 12, faixa)) {
                     this.po(alvo.getLocation().add(v).add(0.0, y + v.getX() * 0.3, 0.0), FAIXA, 1.0F);
                  }
               }
            });
         }
         case SACI -> {
            this.som(quem, Sound.ENTITY_BREEZE_WHIRL, 0.9F, 1.2F);
            this.animar(quem, 16, 1, i -> {
               for (int k = 0; k < 5; k++) {
                  double t = k / 4.0;
                  for (Vector v : FormasEfeito.anel(0.35 + t * 0.7, 2, i * 0.7 + t * 4.0)) {
                     this.po(quem.getLocation().add(v).add(0.0, 0.1 + alto * t, 0.0), VENTO, 1.2F);
                  }
               }
            });
         }
         case ANANSI -> {
            this.som(quem, Sound.BLOCK_COBWEB_PLACE, 1.0F, 0.7F);
            this.som(quem, Sound.ENTITY_SPIDER_AMBIENT, 0.6F, 0.7F);
            Location c = quem.getLocation().add(0.0, 0.15, 0.0);
            this.animar(8, 1, i -> {
               double raio = alcance * (i + 1) / 8.0;
               for (Vector v : FormasEfeito.anel(raio, 8, 0.0)) {
                  this.po(c.clone().add(v), TEIA, 1.4F);
               }
               if (i % 2 == 1) {
                  for (Vector v : FormasEfeito.anel(raio, FormasEfeito.pontos(raio, 40), 0.0)) {
                     this.po(c.clone().add(v), TEIA, 1.0F);
                  }
               }
            });
         }
         case KITSUNE -> {
            this.som(quem, Sound.ENTITY_FOX_TELEPORT, 0.8F, 1.2F);
            this.esfera(quem.getLocation().add(0.0, alto * 0.6, 0.0), 1.3, RAPOSA, false);
            this.solta(Particle.SOUL_FIRE_FLAME, quem.getLocation().add(0.0, 0.6, 0.0), 12, 0.35, 0.03);
         }
         case VALHALLA -> {
            this.som(quem, Sound.ITEM_SHIELD_BLOCK, 0.8F, 1.3F);
            this.som(quem, Sound.BLOCK_BELL_USE, 0.6F, 0.8F);
            this.coluna(quem, DIVINO);
            this.orbita(quem, Material.GOLDEN_AXE, 3, 26, 0.7F, DIVINO);
            this.brilho(quem, DIVINO, ainda);
         }
         case ARBOREO -> {
            this.som(quem, Sound.BLOCK_ROOTS_BREAK, 1.0F, 0.6F);
            this.som(quem, Sound.BLOCK_AZALEA_LEAVES_PLACE, 1.0F, 0.8F);
            this.circulo(quem.getLocation(), 1.4, FOLHA);
            this.espiral(quem, alto, FOLHA);
            this.lascas(quem.getLocation().add(0.0, 0.2, 0.0), Material.MANGROVE_ROOTS, 20, 0.6);
            this.brilho(quem, FOLHA, ainda);
         }
         case HUMANO -> {
         }
      }
   }

   /** Draconiano: jato de fogo no mesmo cone que queima os alvos. */
   private void sopro(LivingEntity quem, double alcance, double cosseno) {
      Vector dir = quem.getEyeLocation().getDirection();
      this.som(quem, Sound.ENTITY_ENDER_DRAGON_GROWL, 0.35F, 1.7F);
      this.som(quem, Sound.ITEM_FIRECHARGE_USE, 0.9F, 0.7F);
      this.animar(quem, 10, 1, i -> {
         Location boca = quem.getEyeLocation().add(dir.clone().multiply(0.7)).subtract(0.0, 0.35, 0.0);
         for (Vector v : FormasEfeito.cone(dir, 0.94, 12, this.r)) {
            this.jato(Particle.FLAME, boca, v, alcance * (0.05 + this.r.nextDouble() * 0.03));
         }
         for (Vector v : FormasEfeito.cone(dir, cosseno, 8, this.r)) {
            this.jato(Particle.SMALL_FLAME, boca, v, alcance * (0.035 + this.r.nextDouble() * 0.03));
         }
         for (Vector v : FormasEfeito.cone(dir, 0.97, 4, this.r)) {
            this.po(boca.clone().add(v.multiply(0.6 + this.r.nextDouble() * alcance * 0.4)), BRASA, 1.3F);
         }
         if (i % 3 == 0) {
            boca.getWorld().spawnParticle(Particle.LAVA, boca.clone().add(dir.clone().multiply(alcance * 0.5)), 1, 0.6, 0.3, 0.6, 0.0);
            this.som(quem, Sound.ENTITY_BLAZE_SHOOT, 0.45F, 0.6F + i * 0.03F);
         }
      });
   }

   /** Morto-vivo e vampiro: a vida corre do alvo para quem mordeu. */
   public void drenou(LivingEntity quem, LivingEntity alvo, boolean vampiro) {
      this.som(alvo, vampiro ? Sound.ENTITY_PHANTOM_BITE : Sound.ENTITY_ZOMBIE_INFECT, 0.7F, vampiro ? 0.9F : 1.3F);
      if (vampiro) {
         this.riscos(quem, alvo, SANGUE, 2, false);
      }
      this.feixe(null, alvo, quem, vampiro ? SANGUE : TUMULO, 6);
   }

   /** Elfo: rastro da flecha preparada. */
   public void flecha(LivingEntity quem, Entity flecha) {
      this.som(quem, Sound.BLOCK_AMETHYST_BLOCK_RESONATE, 0.7F, 1.6F);
      this.seguir(flecha, FOLHA, null);
   }

   /** Licantropo: o salto do bote. */
   public void bote(LivingEntity quem) {
      this.som(quem, Sound.ENTITY_WOLF_BIG_GROWL, 1.0F, 0.7F);
      this.rastro(quem, 8, SANGUE);
   }

   /** Licantropo: três garras no alvo do bote. */
   public void garras(LivingEntity quem, LivingEntity alvo) {
      this.som(alvo, Sound.ENTITY_PLAYER_ATTACK_CRIT, 1.0F, 0.7F);
      this.riscos(quem, alvo, SANGUE, 3, false);
      this.solta(Particle.DAMAGE_INDICATOR, meio(alvo), 6, 0.3, 0.1);
   }
}
