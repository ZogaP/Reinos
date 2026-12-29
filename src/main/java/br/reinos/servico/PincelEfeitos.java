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
 * Toda partícula diz quem pode vê-la: o que nasce em volta de alguém usa {@link #de}, e quem está invisível só mostra a si mesmo.
 */
abstract class PincelEfeitos {
   /** Cor que nasce e cor para a qual a partícula escurece. */
   record Cor(Color de, Color para) {
      static Cor de(int de, int para) {
         return new Cor(Color.fromRGB(de), Color.fromRGB(para));
      }
   }

   /** Quem recebe a partícula; nulo é todo mundo por perto. */
   @FunctionalInterface
   interface Vista {
      Collection<Player> jogadores();
   }

   /** Marcas em quem foi atingido, projéteis e coisas deixadas no mundo: servem de aviso a todos. */
   static final Vista TODOS = () -> null;
   private static final double LONGE = 48.0 * 48.0;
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

   /** Poder furtivo: só quem usou vê. */
   protected static Vista so(LivingEntity quem) {
      List<Player> l = quem instanceof Player pl ? List.of(pl) : List.of();
      return () -> l;
   }

   /** Efeito em volta de alguém; acompanha a invisibilidade no meio do caminho, conferida uma vez por tique. */
   protected static Vista de(LivingEntity quem) {
      return new Vista() {
         private int tique = -1;
         private Collection<Player> lista;

         @Override
         public Collection<Player> jogadores() {
            if (this.tique != Bukkit.getCurrentTick()) {
               this.tique = Bukkit.getCurrentTick();
               this.lista = publico(quem);
            }
            return this.lista;
         }
      };
   }

   /** Quem pode ver os efeitos desta pessoa. Invisível: só ela mesma. Oculta para alguém por outro plugin: esse alguém não. */
   static List<Player> publico(LivingEntity quem) {
      if (quem.isInvisible()) {
         return quem instanceof Player pl ? List.of(pl) : List.of();
      }
      return quem.getWorld().getPlayers().stream()
         .filter(v -> v.canSee(quem) && v.getLocation().distanceSquared(quem.getLocation()) < LONGE).toList();
   }

   /** Entra no mundo já escondido; quem usa o poder continua vendo o próprio objeto. */
   private void mostrarSoAQuemPode(LivingEntity quem, Entity objeto) {
      objeto.setVisibleByDefault(!quem.isInvisible());
      if (quem instanceof Player pl) {
         pl.showEntity(this.p, objeto);
      }
      for (Player v : quem.getWorld().getPlayers()) {
         if (!v.canSee(quem)) {
            v.hideEntity(this.p, objeto);
         }
      }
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

   private static void emite(Vista v, Particle tipo, Location l, int n, double x, double y, double z, double extra, Object dado) {
      Collection<Player> quem = v.jogadores();
      if (quem == null) {
         l.getWorld().spawnParticle(tipo, l, n, x, y, z, extra, dado);
      } else {
         for (Player pl : quem) {
            pl.spawnParticle(tipo, l, n, x, y, z, extra, dado);
         }
      }
   }

   protected void po(Vista v, Location l, Cor c, float tamanho) {
      emite(v, Particle.DUST_COLOR_TRANSITION, l, 1, 0.0, 0.0, 0.0, 0.0, new Particle.DustTransition(c.de(), c.para(), tamanho));
   }

   protected void solta(Vista v, Particle tipo, Location l, int n, double raio, double velocidade) {
      emite(v, tipo, l, n, raio, raio, raio, velocidade, null);
   }

   protected void lascas(Vista v, Location l, Material m, int n, double raio) {
      emite(v, Particle.BLOCK, l, n, raio, 0.15, raio, 0.05, m.createBlockData());
   }

   /** Quantidade zero faz o cliente ler o deslocamento como direção. */
   protected void jato(Vista v, Particle tipo, Location l, Vector dir, double velocidade) {
      emite(v, tipo, l, 0, dir.getX(), dir.getY(), dir.getZ(), velocidade, null);
   }

   protected void som(Entity quem, Sound s, float volume, float tom) {
      this.som(quem.getLocation(), s, volume, tom);
   }

   protected void som(Location l, Sound s, float volume, float tom) {
      l.getWorld().playSound(l, s, SoundCategory.PLAYERS, volume, tom);
   }

   /** Som de poder que antes era mudo: invisível, só quem usou ouve. */
   protected void somDe(LivingEntity quem, Sound s, float volume, float tom) {
      if (quem.isInvisible()) {
         this.somSo(quem, s, volume, tom);
      } else {
         this.som(quem, s, volume, tom);
      }
   }

   protected void somSo(LivingEntity quem, Sound s, float volume, float tom) {
      if (quem instanceof Player pl) {
         pl.playSound(pl.getLocation(), s, SoundCategory.PLAYERS, volume, tom);
      }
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
   protected void onda(Vista v, Location centro, double alcance, Cor c, int ticks) {
      this.animar(ticks, 1, i -> {
         double raio = alcance * (i + 1) / ticks;
         for (Vector q : FormasEfeito.anel(raio, FormasEfeito.pontos(raio, 64), i * 0.15)) {
            Location l = chao(centro.clone().add(q));
            if (l != null) {
               this.po(v, l, c, 2.0F);
            }
         }
      });
   }

   /** Duas fitas que sobem em volta do corpo. */
   protected void espiral(Vista v, LivingEntity quem, double altura, Cor c) {
      this.espiral(v, quem, altura, c, i -> {
      });
   }

   protected void espiral(Vista v, LivingEntity quem, double altura, Cor c, IntConsumer extra) {
      double raio = quem.getWidth() * 0.5 + 0.5;
      this.animar(quem, 14, 1, i -> {
         for (int k = 0; k < 3; k++) {
            double t = (i + k / 3.0) / 14.0;
            for (Vector q : FormasEfeito.anel(raio, 2, t * 9.0)) {
               this.po(v, quem.getLocation().add(q).add(0.0, 0.1 + altura * t, 0.0), c, 1.3F);
            }
         }
         extra.accept(i);
      });
   }

   /** Lascas discretas girando enquanto o poder durar. */
   protected void brilho(Vista v, LivingEntity quem, Cor c, BooleanSupplier ainda) {
      int[] i = new int[]{0};
      World w = quem.getWorld();
      Bukkit.getScheduler().runTaskTimer(this.p, t -> {
         if (++i[0] > 300 || !quem.isValid() || quem.isDead() || !w.equals(quem.getWorld()) || !ainda.getAsBoolean()) {
            t.cancel();
         } else {
            for (Vector q : FormasEfeito.anel(quem.getWidth() * 0.5 + 0.55, 2, i[0] * 0.5)) {
               this.po(v, quem.getLocation().add(q).add(0.0, altura(quem) * 0.65, 0.0), c, 0.9F);
            }
         }
      }, 16L, 4L);
   }

   /** Traço que corre de um ponto ao outro; as pontas acompanham quem se mexe. */
   protected void feixe(Vista v, LivingEntity de, LivingEntity ate, Cor c, int ticks) {
      this.animar(ate, ticks, 1, i -> {
         if (de.isValid() && de.getWorld().equals(ate.getWorld())) {
            Location a = meio(de);
            Vector d = meio(ate).toVector().subtract(a.toVector());
            int n = Math.max(2, Math.min(16, (int)Math.ceil(d.length() * 4.0 / ticks)));
            for (int k = 0; k < n; k++) {
               double t = (i + (double)k / n) / ticks;
               this.po(v, a.clone().add(d.clone().multiply(t)).add(0.0, Math.sin(t * Math.PI) * 0.4, 0.0), c, 1.7F);
            }
         }
      });
   }

   /** Esfera que abre a partir do ponto (ou fecha, se {@code dentro}). */
   protected void esfera(Vista v, Location l, double raio, Cor c, boolean dentro) {
      this.animar(4, 1, i -> {
         double raioAgora = raio * (dentro ? 4 - i : i + 1) / 4.0;
         for (int k = 0; k < 22; k++) {
            Vector q = new Vector(this.r.nextGaussian(), this.r.nextGaussian(), this.r.nextGaussian());
            if (q.lengthSquared() > 1.0E-6) {
               this.po(v, l.clone().add(q.normalize().multiply(raioAgora)), c, 1.3F);
            }
         }
      });
   }

   /** Coluna de luz que desce sobre alguém. */
   protected void coluna(Vista v, LivingEntity quem, Cor c) {
      this.animar(quem, 8, 1, i -> {
         for (int k = 0; k < 4; k++) {
            double y = 4.0 * (1.0 - (i + k / 4.0) / 8.0);
            for (Vector q : FormasEfeito.anel(0.45, 3, y * 2.0)) {
               this.po(v, quem.getLocation().add(q).add(0.0, y, 0.0), c, 1.4F);
            }
         }
      });
   }

   /** Círculo com estrela no chão, de onde sai a criatura chamada. */
   protected void circulo(Vista v, Location l, double raio, Cor c) {
      Location base = l.clone().add(0.0, 0.12, 0.0);
      List<Vector> estrela = FormasEfeito.estrela(raio, 5, 6);
      this.animar(5, 3, i -> {
         for (Vector q : FormasEfeito.anel(raio, 24, i * 0.1)) {
            this.po(v, base.clone().add(q), c, 1.2F);
         }
         for (Vector q : estrela) {
            this.po(v, base.clone().add(q), c, 0.9F);
         }
      });
   }

   /** Meia-lua de lâmina do tamanho do alcance do golpe. */
   protected void corte(LivingEntity quem, double alcance, Cor c) {
      Vista v = de(quem);
      Location l = quem.getLocation().add(0.0, altura(quem) * 0.75, 0.0);
      Cor fio = new Cor(Color.WHITE, c.para());
      this.animar(3, 1, i -> {
         for (int faixa = 0; faixa < 4; faixa++) {
            List<Vector> arco = FormasEfeito.corte(l.getDirection(), alcance - faixa * 0.16, 0.7, 36);
            for (Vector q : arco.subList(i * 12, i * 12 + 12)) {
               this.po(v, l.clone().add(q), faixa == 0 ? fio : c, 1.7F - faixa * 0.35F);
            }
            if (faixa == 1) {
               this.solta(v, Particle.SWEEP_ATTACK, l.clone().add(arco.get(i * 12 + 6)), 1, 0.0, 0.0);
            }
         }
      });
   }

   /** Riscos diagonais sobre o alvo, vistos de frente por quem golpeia: garras com três, um X com dois cruzados. */
   protected void riscos(Vista v, LivingEntity quem, LivingEntity alvo, Cor c, int n, boolean cruzados) {
      Location l = meio(alvo);
      Vector frente = l.toVector().subtract(quem.getLocation().toVector()).setY(0);
      frente = frente.lengthSquared() < 1.0E-6 ? new Vector(1, 0, 0) : frente.normalize();
      Vector lado = new Vector(-frente.getZ(), 0.0, frente.getX());
      Location face = l.clone().subtract(frente.multiply(alvo.getWidth() * 0.5 + 0.15));
      this.animar(3, 1, i -> {
         for (int k = 0; k < n; k++) {
            double sentido = cruzados && k % 2 == 1 ? -1.0 : 1.0;
            double desvio = cruzados ? 0.0 : (k - (n - 1) / 2.0) * 0.32;
            for (int z = 0; z < 6; z++) {
               double t = (i * 6 + z) / 17.0 - 0.5;
               this.po(v, face.clone().add(lado.clone().multiply(sentido * t * 1.1 + desvio)).subtract(0.0, t * 1.4, 0.0), c, 1.2F);
            }
         }
      });
   }

   /** Rastro no ar atrás de quem avança. */
   protected void rastro(Vista v, LivingEntity quem, int ticks, Cor c) {
      this.animar(quem, ticks, 1, i -> {
         Location l = quem.getLocation();
         this.solta(v, Particle.CLOUD, l.clone().add(0.0, 0.1, 0.0), 1, 0.15, 0.02);
         for (Vector q : FormasEfeito.corte(l.getDirection(), 0.55, 0.0, 3)) {
            Vector atras = q.subtract(l.getDirection().setY(0).multiply(0.7));
            this.po(v, l.clone().add(atras).add(0.0, 0.4, 0.0), c, 1.1F);
            this.po(v, l.clone().add(atras).add(0.0, altura(quem) * 0.8, 0.0), c, 1.1F);
         }
      });
   }

   /** Rastro de um projétil, até ele acertar ou por 3 segundos. */
   protected void seguir(Vista v, Entity projetil, Cor c, Particle tipo) {
      Location[] antes = new Location[]{projetil.getLocation()};
      this.animar(projetil, 60, 1, i -> {
         if (projetil.isOnGround()) {
            return;
         }
         Location l = projetil.getLocation();
         Vector d = l.toVector().subtract(antes[0].toVector());
         for (int k = 0; k < 5; k++) {
            this.po(v, antes[0].clone().add(d.clone().multiply(k / 5.0)), c, 1.1F);
         }
         if (tipo != null) {
            this.solta(v, tipo, l, 2, 0.05, 0.01);
         }
         antes[0] = l;
      });
   }

   /** Itens que giram em volta da pessoa por um instante. */
   protected void orbita(LivingEntity quem, Material item, int quantos, int ticks, float escala, Cor fim) {
      Vista v = de(quem);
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
            this.mostrarSoAQuemPode(quem, e);
         });
         OBJETOS.add(d);
         this.animar(quem, ticks / 2, 2, i -> {
            d.setVisibleByDefault(!quem.isInvisible());
            d.teleport(ponto(quem, fase, i));
         }, () -> {
            if (d.isValid()) {
               this.po(v, d.getLocation(), fim, 1.6F);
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

   protected void emCada(Vista v, Collection<? extends LivingEntity> quem, Particle tipo, int n) {
      for (LivingEntity e : quem) {
         this.solta(v, tipo, meio(e), n, 0.3, 0.05);
      }
   }
}
