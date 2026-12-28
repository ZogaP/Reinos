package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Dados;
import br.reinos.regras.Mundo;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent.Builder;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.Particle.DustOptions;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

public final class BordaReino implements Listener {
   private final ReinosPlugin p;
   private final Set<UUID> ligados = new HashSet<>();
   private final Map<UUID, String> dentroDe = new HashMap<>();
   private final Map<UUID, Long> entrouEm = new HashMap<>();
   private long tiques;

   public BordaReino(ReinosPlugin p) {
      this.p = p;
   }

   public boolean ligado(Player pl) {
      return this.ligados.contains(pl.getUniqueId());
   }

   public void comando(Player pl, String[] a) {
      String arg = a.length > 1 ? a[1].toLowerCase(Locale.ROOT) : "";

      boolean ligar = switch (arg) {
         case "on", "ligar", "sim" -> true;
         case "off", "desligar", "nao", "não" -> false;
         default -> !this.ligado(pl);
      };
      if (ligar) {
         this.ligados.add(pl.getUniqueId());
         pl.sendMessage(
            Component.text(
               "Borda dos reinos visível. Verde: seu reino · Azul: aliado · Amarelo: neutro · Vermelho: inimigo. (/reino borda para esconder)",
               NamedTextColor.GREEN
            )
         );
         this.desenhar(pl);
      } else {
         this.ligados.remove(pl.getUniqueId());
         pl.sendMessage(Component.text("Borda dos reinos escondida.", NamedTextColor.GRAY));
      }
   }

   public void tique() {
      this.tiques++;
      if (!this.ligados.isEmpty()) {
         for (UUID id : this.ligados) {
            Player pl = Bukkit.getPlayer(id);
            if (pl != null && pl.isOnline()) {
               this.desenhar(pl);
            }
         }
      }
   }

   private void desenhar(Player pl) {
      Location l = pl.getLocation();
      World w = l.getWorld();
      if (w != null) {
         int alcance = Math.max(8, Math.min(64, this.p.getConfig().getInt("territorio.borda.alcance", 32)));
         int altura = Math.max(1, Math.min(8, this.p.getConfig().getInt("territorio.borda.altura", 4)));
         double passo = Math.max(0.5, this.p.getConfig().getDouble("territorio.borda.espacamento", 1.0));
         Dados.Reino meu = this.p.armazem.reinoDe(pl.getUniqueId());
         Dados.Reino dentro = this.p.reinos.reinoEm(w.getName(), l.getBlockX(), l.getBlockZ());
         double px = l.getX();
         double pz = l.getZ();
         Dados.Reino maisPerto = null;
         double distBorda = Double.MAX_VALUE;

         for (Dados.Reino r : this.p.armazem.reinos.values()) {
            if (r.mundo != null && r.mundo.equals(w.getName())) {
               double cx = r.x + 0.5;
               double cz = r.z + 0.5;
               double raio = r.raio() + 0.5;
               double d = Math.hypot(px - cx, pz - cz);
               double ate = Math.abs(d - raio);
               if (ate < distBorda) {
                  distBorda = ate;
                  maisPerto = r;
               }

               if (!(ate > alcance)) {
                  DustOptions cor = new DustOptions(this.cor(meu, r), 1.4F);
                  double angJog = Math.atan2(pz - cz, px - cx);
                  double meia;
                  if (d < 1.0E-6) {
                     meia = Math.PI;
                  } else {
                     double c = (d * d + raio * raio - (double)alcance * alcance) / (2.0 * d * raio);
                     meia = c <= -1.0 ? Math.PI : (c >= 1.0 ? 0.0 : Math.acos(c));
                  }

                  double dAng = passo / raio;
                  int n = (int)Math.ceil(2.0 * meia / dAng);

                  for (int i = 0; i <= n; i++) {
                     double ang = angJog - meia + i * dAng;
                     double x = cx + Math.cos(ang) * raio;
                     double z = cz + Math.sin(ang) * raio;
                     int bx = (int)Math.floor(x);
                     int bz = (int)Math.floor(z);
                     if (w.isChunkLoaded(bx >> 4, bz >> 4)) {
                        double chao = w.getHighestBlockYAt(bx, bz) + 1;
                        double base = Math.abs(chao - l.getY()) <= 8.0 ? chao : Math.floor(l.getY());

                        for (int k = 0; k < altura; k++) {
                           pl.spawnParticle(Particle.DUST, x, base + 0.3 + k, z, 1, 0.0, 0.0, 0.0, 0.0, cor);
                        }
                     }
                  }
               }
            }
         }

         String idDentro = dentro == null ? "" : dentro.id;
         if (!idDentro.equals(this.dentroDe.put(pl.getUniqueId(), idDentro))) {
            this.entrouEm.put(pl.getUniqueId(), System.currentTimeMillis());
         }

         boolean recente = System.currentTimeMillis() - this.entrouEm.getOrDefault(pl.getUniqueId(), 0L) < 4000L;
         if (!recente && maisPerto != null && distBorda <= alcance * 2 && this.tiques % 2L == 0L) {
            String txt = dentro == maisPerto
               ? "Borda de " + maisPerto.nome + " a " + (int)Math.round(distBorda) + " blocos"
               : maisPerto.nome + " começa a " + (int)Math.round(distBorda) + " blocos";
            BarraAcao.enviar(pl, Component.text(txt, NamedTextColor.GOLD));
         }
      }
   }

   public void mapa(Player pl) {
      Location l = pl.getLocation();
      World w = l.getWorld();
      if (w != null) {
         int cel = Math.max(2, Math.min(32, this.p.getConfig().getInt("territorio.mapa.blocos-por-quadrado", 8)));
         int cols = 33;
         int lins = 11;
         int pcx = Math.floorDiv(l.getBlockX(), cel);
         int pcz = Math.floorDiv(l.getBlockZ(), cel);
         Dados.Reino meu = this.p.armazem.reinoDe(pl.getUniqueId());
         Map<Dados.Reino, NamedTextColor> vistos = new LinkedHashMap<>();
         pl.sendMessage(Component.text("—— Mapa dos reinos · " + cel + " blocos por quadrado · Norte ↑ ——", NamedTextColor.GOLD));

         for (int lz = 0; lz < lins; lz++) {
            Builder linha = Component.text();
            StringBuilder trecho = new StringBuilder();
            NamedTextColor corTrecho = null;

            for (int cx = 0; cx < cols; cx++) {
               int gx = pcx + cx - cols / 2;
               int gz = pcz + lz - lins / 2;
               int bx = gx * cel + cel / 2;
               int bz = gz * cel + cel / 2;
               Dados.Reino r = this.p.reinos.reinoEm(w.getName(), bx, bz);
               Dados.Reino comCentro = null;

               for (Dados.Reino o : this.p.armazem.reinos.values()) {
                  if (w.getName().equals(o.mundo) && Math.floorDiv(o.x, cel) == gx && Math.floorDiv(o.z, cel) == gz) {
                     comCentro = o;
                     break;
                  }
               }

               char ch;
               NamedTextColor c;
               if (gx == pcx && gz == pcz) {
                  ch = 'X';
                  c = NamedTextColor.WHITE;
               } else if (comCentro != null) {
                  ch = '+';
                  c = this.corNome(meu, comCentro);
                  vistos.put(comCentro, c);
               } else if (r != null) {
                  ch = '#';
                  c = this.corNome(meu, r);
                  vistos.put(r, c);
               } else {
                  ch = '-';
                  c = NamedTextColor.DARK_GRAY;
               }

               if (c != corTrecho && trecho.length() > 0) {
                  linha.append(Component.text(trecho.toString(), corTrecho));
                  trecho.setLength(0);
               }

               corTrecho = c;
               trecho.append(ch);
            }

            if (trecho.length() > 0) {
               linha.append(Component.text(trecho.toString(), corTrecho));
            }

            pl.sendMessage(linha.build());
         }

         Builder leg = Component.text().append(Component.text("X você  + centro  ", NamedTextColor.GRAY));
         if (vistos.isEmpty()) {
            leg.append(Component.text("Nenhum reino por perto.", NamedTextColor.DARK_GRAY));
         }

         for (Entry<Dados.Reino, NamedTextColor> e : vistos.entrySet()) {
            leg.append(Component.text("# " + e.getKey().nome + "  ", e.getValue()));
         }

         pl.sendMessage(leg.build());
      }
   }

   private NamedTextColor corNome(Dados.Reino meu, Dados.Reino r) {
      Mundo.Relacao tratado = meu == null ? Mundo.Relacao.NEUTRO : this.p.armazem.relacao(meu.id, r.id);
      String var4 = Fronteiras.relacao(meu == r, this.p.reinos.aliados(meu, r), tratado);

      return switch (var4) {
         case "Seu reino" -> NamedTextColor.GREEN;
         case "Aliado" -> NamedTextColor.AQUA;
         case "Inimigo" -> NamedTextColor.RED;
         default -> NamedTextColor.YELLOW;
      };
   }

   private Color cor(Dados.Reino meu, Dados.Reino r) {
      Mundo.Relacao tratado = meu == null ? Mundo.Relacao.NEUTRO : this.p.armazem.relacao(meu.id, r.id);
      String var4 = Fronteiras.relacao(meu == r, this.p.reinos.aliados(meu, r), tratado);

      return switch (var4) {
         case "Seu reino" -> Color.fromRGB(80, 230, 90);
         case "Aliado" -> Color.fromRGB(70, 160, 255);
         case "Inimigo" -> Color.fromRGB(235, 50, 45);
         default -> Color.fromRGB(245, 205, 60);
      };
   }

   @EventHandler
   public void sair(PlayerQuitEvent e) {
      UUID id = e.getPlayer().getUniqueId();
      this.ligados.remove(id);
      this.dentroDe.remove(id);
      this.entrouEm.remove(id);
   }
}
