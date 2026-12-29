package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.regras.FormasEfeito;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

/**
 * Peças comuns dos efeitos dos poderes. O que nasce em volta de alguém fica abaixo dos olhos, para não tapar a visão de quem usa.
 * Onde houver {@code so}, só aquele jogador vê ou ouve: serve para poderes furtivos, que não podem denunciar quem usou.
 */
abstract class PincelEfeitos {
   /** Cor que nasce e cor para a qual a partícula escurece. */
   record Cor(Color de, Color para) {
      static Cor de(int de, int para) {
         return new Cor(Color.fromRGB(de), Color.fromRGB(para));
      }
   }

   private static final Set<Entity> OBJETOS = new HashSet<>();
   protected final ReinosPlugin p;
   protected final Random r = new Random();

   PincelEfeitos(ReinosPlugin p) {
      this.p = p;
   }

   /** Ao desligar o plugin, as tarefas param sem avisar: tira do mundo o que ainda estiver girando. */
   static void limpar() {
      OBJETOS.forEach(Entity::remove);
      OBJETOS.clear();
   }

   protected static double altura(LivingEntity e) {
      return Math.min(3.0, e.getEyeHeight() * 0.8);
   }

   protected static Location meio(LivingEntity e) {
      return e.getLocation().add(0.0, Math.min(3.0, e.getHeight()) * 0.55, 0.0);
   }

   /** Repete o quadro e para sozinho se a pessoa sair, morrer ou trocar de mundo. */
   protected void animar(Entity quem, int quadros, int intervalo, IntConsumer quadro) {
      this.animar(quem, quadros, intervalo, quadro, () -> {
      });
   }

   protected void animar(Entity quem, int quadros, int intervalo, IntConsumer quadro, Runnable fim) {
      World w = quem.getWorld();
      int[] i = new int[]{0};
      Bukkit.getScheduler().runTaskTimer(this.p, t -> {
         if (i[0] < quadros && quem.isValid() && !quem.isDead() && w.equals(quem.getWorld())) {
            quadro.accept(i[0]++);
         } else {
            t.cancel();
            fim.run();
         }
      }, 0L, intervalo);
   }

   /** Animação presa a um lugar, que continua mesmo se quem usou sair. */
   protected void animar(int quadros, int intervalo, IntConsumer quadro) {
      int[] i = new int[]{0};
      Bukkit.getScheduler().runTaskTimer(this.p, t -> {
         if (i[0] < quadros) {
            quadro.accept(i[0]++);
         } else {
            t.cancel();
         }
      }, 0L, intervalo);
   }

   protected void po(Location l, Cor c, float tamanho) {
      this.po(null, l, c, tamanho);
   }

   protected void po(Player so, Location l, Cor c, float tamanho) {
      Particle.DustTransition d = new Particle.DustTransition(c.de(), c.para(), tamanho);
      if (so == null) {
         l.getWorld().spawnParticle(Particle.DUST_COLOR_TRANSITION, l, 1, 0.0, 0.0, 0.0, 0.0, d);
      } else {
         so.spawnParticle(Particle.DUST_COLOR_TRANSITION, l, 1, 0.0, 0.0, 0.0, 0.0, d);
      }
   }

   protected void solta(Particle tipo, Location l, int n, double raio, double velocidade) {
      l.getWorld().spawnParticle(tipo, l, n, raio, raio, raio, velocidade);
   }

   protected void lascas(Location l, Material m, int n, double raio) {
      l.getWorld().spawnParticle(Particle.BLOCK, l, n, raio, 0.15, raio, 0.05, m.createBlockData());
   }

   /** Quantidade zero faz o cliente ler o deslocamento como direção. */
   protected void jato(Particle tipo, Location l, Vector dir, double velocidade) {
      l.getWorld().spawnParticle(tipo, l, 0, dir.getX(), dir.getY(), dir.getZ(), velocidade);
   }

   protected void som(Entity quem, Sound s, float volume, float tom) {
      this.som(quem.getLocation(), s, volume, tom);
   }

   protected void som(Location l, Sound s, float volume, float tom) {
      l.getWorld().playSound(l, s, SoundCategory.PLAYERS, volume, tom);
   }

   protected void somSo(Player so, Sound s, float volume, float tom) {
      so.playSound(so.getLocation(), s, SoundCategory.PLAYERS, volume, tom);
   }

   /** Altura do chão perto do ponto, para as ondas acompanharem morros; nulo se for um buraco. */
   private static Location chao(Location l) {
      if (!l.isChunkLoaded()) {
         return null;
      }
      Block b = l.clone().add(0.0, 1.0, 0.0).getBlock();
      for (int i = 0; i < 5; i++) {
         Block baixo = b.getRelative(0, -1, 0);
         if (b.isPassable() && !baixo.isPassable()) {
            Location c = l.clone();
            c.setY(b.getY() + 0.2);
            return c;
         }
         b = baixo;
      }
      return null;
   }

   /** Onda no chão que cresce até o alcance real do poder. */
   protected void onda(Location centro, double alcance, Cor c, int ticks) {
      this.animar(ticks, 1, i -> {
         double raio = alcance * (i + 1) / ticks;
         for (Vector v : FormasEfeito.anel(raio, FormasEfeito.pontos(raio, 64), i * 0.15)) {
            Location l = chao(centro.clone().add(v));
            if (l != null) {
               this.po(l, c, 2.0F);
            }
         }
      });
   }

   /** Duas fitas que sobem em volta do corpo. */
   protected void espiral(LivingEntity quem, double altura, Cor c) {
      this.espiral(null, quem, altura, c, i -> {
      });
   }

   protected void espiral(Player so, LivingEntity quem, double altura, Cor c, IntConsumer extra) {
      double raio = quem.getWidth() * 0.5 + 0.5;
      this.animar(quem, 14, 1, i -> {
         for (int k = 0; k < 3; k++) {
            double t = (i + k / 3.0) / 14.0;
            for (Vector v : FormasEfeito.anel(raio, 2, t * 9.0)) {
               this.po(so, quem.getLocation().add(v).add(0.0, 0.1 + altura * t, 0.0), c, 1.3F);
            }
         }
         extra.accept(i);
      });
   }

   /** Lascas discretas girando enquanto o poder durar. Quem está invisível não é denunciado. */
   protected void brilho(LivingEntity quem, Cor c, BooleanSupplier ainda) {
      this.brilho(null, quem, c, ainda);
   }

   protected void brilho(Player so, LivingEntity quem, Cor c, BooleanSupplier ainda) {
      int[] i = new int[]{0};
      World w = quem.getWorld();
      Bukkit.getScheduler().runTaskTimer(this.p, t -> {
         if (++i[0] > 300 || !quem.isValid() || quem.isDead() || !w.equals(quem.getWorld()) || !ainda.getAsBoolean()) {
            t.cancel();
         } else if (so != null || !quem.isInvisible()) {
            for (Vector v : FormasEfeito.anel(quem.getWidth() * 0.5 + 0.55, 2, i[0] * 0.5)) {
               this.po(so, quem.getLocation().add(v).add(0.0, altura(quem) * 0.65, 0.0), c, 0.9F);
            }
         }
      }, 16L, 4L);
   }

   /** Traço que corre de um ponto ao outro; as pontas acompanham quem se mexe. */
   protected void feixe(Player so, LivingEntity de, LivingEntity ate, Cor c, int ticks) {
      this.animar(ate, ticks, 1, i -> {
         if (de.isValid() && de.getWorld().equals(ate.getWorld())) {
            Location a = meio(de);
            Vector d = meio(ate).toVector().subtract(a.toVector());
            int n = Math.max(2, Math.min(12, (int)Math.ceil(d.length() * 3.0 / ticks)));
            for (int k = 0; k < n; k++) {
               double t = (i + (double)k / n) / ticks;
               this.po(so, a.clone().add(d.clone().multiply(t)).add(0.0, Math.sin(t * Math.PI) * 0.4, 0.0), c, 1.4F);
            }
         }
      });
   }

   /** Esfera que abre a partir do ponto (ou fecha, se {@code dentro}). */
   protected void esfera(Location l, double raio, Cor c, boolean dentro) {
      this.animar(4, 1, i -> {
         double raioAgora = raio * (dentro ? 4 - i : i + 1) / 4.0;
         for (int k = 0; k < 22; k++) {
            Vector v = new Vector(this.r.nextGaussian(), this.r.nextGaussian(), this.r.nextGaussian());
            if (v.lengthSquared() > 1.0E-6) {
               this.po(l.clone().add(v.normalize().multiply(raioAgora)), c, 1.3F);
            }
         }
      });
   }

   /** Coluna de luz que desce sobre alguém. */
   protected void coluna(LivingEntity quem, Cor c) {
      this.animar(quem, 8, 1, i -> {
         for (int k = 0; k < 4; k++) {
            double y = 4.0 * (1.0 - (i + k / 4.0) / 8.0);
            for (Vector v : FormasEfeito.anel(0.45, 3, y * 2.0)) {
               this.po(quem.getLocation().add(v).add(0.0, y, 0.0), c, 1.4F);
            }
         }
      });
   }

   /** Círculo com estrela no chão, de onde sai a criatura chamada. */
   protected void circulo(Location l, double raio, Cor c) {
      Location base = l.clone().add(0.0, 0.12, 0.0);
      List<Vector> estrela = FormasEfeito.estrela(raio, 5, 6);
      this.animar(5, 3, i -> {
         for (Vector v : FormasEfeito.anel(raio, 24, i * 0.1)) {
            this.po(base.clone().add(v), c, 1.2F);
         }
         for (Vector v : estrela) {
            this.po(base.clone().add(v), c, 0.9F);
         }
      });
   }

   /** Meia-lua de lâmina do tamanho do alcance do golpe. */
   protected void corte(LivingEntity quem, double alcance, Cor c) {
      Location l = quem.getLocation().add(0.0, altura(quem) * 0.75, 0.0);
      Cor fio = new Cor(Color.WHITE, c.para());
      this.animar(3, 1, i -> {
         for (int faixa = 0; faixa < 4; faixa++) {
            List<Vector> arco = FormasEfeito.corte(l.getDirection(), alcance - faixa * 0.16, 0.7, 36);
            for (Vector v : arco.subList(i * 12, i * 12 + 12)) {
               this.po(l.clone().add(v), faixa == 0 ? fio : c, 1.7F - faixa * 0.35F);
            }
            if (faixa == 1) {
               this.solta(Particle.SWEEP_ATTACK, l.clone().add(arco.get(i * 12 + 6)), 1, 0.0, 0.0);
            }
         }
      });
   }

   /** Riscos diagonais sobre o alvo, vistos de frente por quem golpeia: garras com três, um X com dois cruzados. */
   protected void riscos(LivingEntity quem, LivingEntity alvo, Cor c, int n, boolean cruzados) {
      Location l = meio(alvo);
      Vector frente = l.toVector().subtract(quem.getLocation().toVector()).setY(0);
      frente = frente.lengthSquared() < 1.0E-6 ? new Vector(1, 0, 0) : frente.normalize();
      Vector lado = new Vector(-frente.getZ(), 0.0, frente.getX());
      Location face = l.clone().subtract(frente.multiply(alvo.getWidth() * 0.5 + 0.15));
      this.animar(3, 1, i -> {
         for (int k = 0; k < n; k++) {
            double sentido = cruzados && k % 2 == 1 ? -1.0 : 1.0;
            double desvio = cruzados ? 0.0 : (k - (n - 1) / 2.0) * 0.32;
            for (int q = 0; q < 6; q++) {
               double t = (i * 6 + q) / 17.0 - 0.5;
               this.po(face.clone().add(lado.clone().multiply(sentido * t * 1.1 + desvio)).subtract(0.0, t * 1.4, 0.0), c, 1.2F);
            }
         }
      });
   }

   /** Rastro no ar atrás de quem avança. */
   protected void rastro(LivingEntity quem, int ticks, Cor c) {
      this.animar(quem, ticks, 1, i -> {
         Location l = quem.getLocation();
         this.solta(Particle.CLOUD, l.clone().add(0.0, 0.1, 0.0), 1, 0.15, 0.02);
         for (Vector v : FormasEfeito.corte(l.getDirection(), 0.55, 0.0, 3)) {
            Vector atras = v.subtract(l.getDirection().setY(0).multiply(0.7));
            this.po(l.clone().add(atras).add(0.0, 0.4, 0.0), c, 1.1F);
            this.po(l.clone().add(atras).add(0.0, altura(quem) * 0.8, 0.0), c, 1.1F);
         }
      });
   }

   /** Rastro de um projétil, até ele acertar ou por 3 segundos. */
   protected void seguir(Entity projetil, Cor c, Particle tipo) {
      Location[] antes = new Location[]{projetil.getLocation()};
      this.animar(projetil, 60, 1, i -> {
         if (projetil.isOnGround()) {
            return;
         }
         Location l = projetil.getLocation();
         Vector d = l.toVector().subtract(antes[0].toVector());
         for (int k = 0; k < 5; k++) {
            this.po(antes[0].clone().add(d.clone().multiply(k / 5.0)), c, 1.1F);
         }
         if (tipo != null) {
            this.solta(tipo, l, 2, 0.05, 0.01);
         }
         antes[0] = l;
      });
   }

   /** Itens que giram em volta da pessoa por um instante. */
   protected void orbita(LivingEntity quem, Material item, int quantos, int ticks, float escala, Cor fim) {
      for (int k = 0; k < quantos; k++) {
         double fase = k * Math.PI * 2.0 / quantos;
         ItemDisplay d = quem.getWorld().spawn(ponto(quem, fase, 0), ItemDisplay.class, e -> {
            e.setItemStack(new ItemStack(item));
            e.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.FIXED);
            e.setPersistent(false);
            e.setTeleportDuration(2);
            e.setBrightness(new Display.Brightness(15, 15));
            org.bukkit.util.Transformation t = e.getTransformation();
            t.getScale().set(escala);
            e.setTransformation(t);
         });
         OBJETOS.add(d);
         this.animar(quem, ticks / 2, 2, i -> d.teleport(ponto(quem, fase, i)), () -> {
            if (d.isValid()) {
               this.po(d.getLocation(), fim, 1.6F);
            }
            OBJETOS.remove(d);
            d.remove();
         });
      }
   }

   private static Location ponto(LivingEntity quem, double fase, int i) {
      Vector v = FormasEfeito.anel(quem.getWidth() * 0.5 + 0.85, 1, fase + i * 0.35).getFirst();
      return quem.getLocation().add(v).add(0.0, altura(quem) * 0.65, 0.0).setDirection(v);
   }

   protected void emCada(Collection<? extends LivingEntity> quem, Particle tipo, int n) {
      for (LivingEntity e : quem) {
         this.solta(tipo, meio(e), n, 0.3, 0.05);
      }
   }
}
