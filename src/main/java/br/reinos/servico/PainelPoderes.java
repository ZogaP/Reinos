package br.reinos.servico;

import br.reinos.ReinosPlugin;
import br.reinos.modelo.Classe;
import br.reinos.modelo.Dados;
import br.reinos.modelo.Raca;
import br.reinos.regras.LinhaPainel;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.MainHand;
import org.bukkit.persistence.PersistentDataType;

/** Poder da raça e habilidades da classe ao lado da barra de itens, com a recarga de cada um. */
public final class PainelPoderes implements Listener {
   private static final Map<String, Character> ICONES = carregarIcones();
   private final ReinosPlugin p;
   private final NamespacedKey kDesligado;
   private final Map<UUID, Map<String, Recarga>> recargas = new HashMap<>();

   /** Só o fim da recarga é salvo; a duração vem do momento em que o painel viu esse fim pela primeira vez. */
   record Recarga(long ate, long total) {
      static Recarga acompanhar(Recarga antes, long ate, long agora) {
         if (ate <= agora) {
            return null;
         } else {
            return antes == null || ate > antes.ate ? new Recarga(ate, ate - agora) : new Recarga(ate, antes.total);
         }
      }

      /** Quadro da sombra: 7 cobre o ícone inteiro, 0 é quase pronto. */
      int sombra(long agora) {
         return (int)Math.max(0L, Math.min(7L, (this.ate - agora) * 8L / Math.max(1L, this.total)));
      }

      int segundos(long agora) {
         return (int)Math.max(0L, (this.ate - agora + 999L) / 1000L);
      }
   }

   public PainelPoderes(ReinosPlugin p) {
      this.p = p;
      this.kDesligado = new NamespacedKey(p, "painel_poderes_desligado");
      Bukkit.getScheduler().runTaskTimer(p, this::tique, 40L, 5L);
   }

   private static Map<String, Character> carregarIcones() {
      Map<String, Character> m = new HashMap<>();

      try (Reader r = new InputStreamReader(PainelPoderes.class.getResourceAsStream("/painel_poderes.json"), StandardCharsets.UTF_8)) {
         JsonParser.parseReader(r).getAsJsonObject().entrySet().forEach(e -> m.put(e.getKey(), (char)Integer.parseInt(e.getValue().getAsString(), 16)));
      } catch (IOException e) {
         throw new IllegalStateException("painel_poderes.json ilegível", e);
      }

      return m;
   }

   static String chave(Raca r) {
      return "raca_" + r.chave();
   }

   static String chave(Classe c, int n) {
      return c.name().toLowerCase(Locale.ROOT) + "_" + n;
   }

   /** Enquanto faltar um ícone da combinação, o painel não aparece: melhor nada do que um quadrado vazio. */
   static boolean completo(Raca r, Classe c) {
      return ICONES.containsKey(chave(r)) && ICONES.containsKey(chave(c, 1)) && ICONES.containsKey(chave(c, 2)) && ICONES.containsKey(chave(c, 3));
   }

   static boolean mostrar(boolean armaNaMao, boolean emCombate, boolean recarregando) {
      return armaNaMao || emCombate || recarregando;
   }

   private boolean ligado(Player pl) {
      Byte b = pl.getPersistentDataContainer().get(this.kDesligado, PersistentDataType.BYTE);
      return b != null ? b == 0 : this.p.getConfig().getBoolean("painel-poderes.ligado-por-padrao", true);
   }

   public void alternar(Player pl) {
      boolean agora = !this.ligado(pl);
      pl.getPersistentDataContainer().set(this.kDesligado, PersistentDataType.BYTE, (byte)(agora ? 0 : 1));
      if (agora) {
         Component agachar = Component.keybind("key.sneak");
         pl.sendMessage(Component.text("Painel de poderes ligado: aparece ao lado da barra de itens com arma na mão, em combate ou durante a recarga. ", NamedTextColor.GRAY)
            .append(Component.text("Suas teclas, sempre com ").append(agachar).append(Component.text(": ")))
            .append(Component.keybind("key.attack")).append(Component.text(" (raça), "))
            .append(Component.keybind("key.use")).append(Component.text(", "))
            .append(Component.keybind("key.swapOffhand")).append(Component.text(" e "))
            .append(Component.keybind("key.drop")).append(Component.text(" (classe).")));
      } else {
         pl.sendMessage(Component.text("Painel de poderes desligado. /reino poderes liga de novo.", NamedTextColor.GRAY));
      }

      this.atualizar(pl);
   }

   @EventHandler
   public void saiu(PlayerQuitEvent e) {
      this.recargas.remove(e.getPlayer().getUniqueId());
      BarraAcao.esquecer(e.getPlayer().getUniqueId());
   }

   private void tique() {
      for (Player pl : Bukkit.getOnlinePlayers()) {
         this.atualizar(pl);
      }
   }

   private void atualizar(Player pl) {
      BarraAcao.painel(pl, this.poderes(pl), pl.getMainHand() == MainHand.LEFT);
   }

   private List<LinhaPainel.Poder> poderes(Player pl) {
      Dados.Jogador j = this.p.armazem.jogadores.get(pl.getUniqueId());
      if (j == null || pl.isDead() || !this.p.aventura.jogando(pl) || !this.ligado(pl) || !completo(j.raca, j.classe)) {
         this.recargas.remove(pl.getUniqueId());
         return List.of();
      }

      long agora = System.currentTimeMillis();
      Map<String, Recarga> antes = this.recargas.getOrDefault(pl.getUniqueId(), Map.of());
      Map<String, Recarga> depois = new HashMap<>();
      List<LinhaPainel.Poder> l = new ArrayList<>();
      boolean passivo = j.raca == Raca.HUMANO;
      LinhaPainel.Poder racial = this.poder(chave(j.raca), passivo ? -1 : 0, passivo ? 0L : j.aventura.recargaRacial, antes, depois, agora);
      l.add(this.p.poderes.segundoUso(pl) ? racial.pronto() : racial);

      for (int n = 1; n <= 3; n++) {
         l.add(this.poder(chave(j.classe, n), n, j.aventura.recargasClasse.getOrDefault(j.classe.name() + "_" + n, 0L), antes, depois, agora));
      }

      this.recargas.put(pl.getUniqueId(), depois);
      boolean combate = this.p.aventura.emCombate(pl) || this.p.utilidades != null && this.p.utilidades.emCombatePvp(pl);
      return mostrar(Habilidades.arma(pl.getInventory().getItemInMainHand()), combate, !depois.isEmpty()) ? l : List.of();
   }

   private LinhaPainel.Poder poder(String chave, int tecla, long ate, Map<String, Recarga> antes, Map<String, Recarga> depois, long agora) {
      Recarga r = Recarga.acompanhar(antes.get(chave), ate, agora);
      if (r == null) {
         return new LinhaPainel.Poder(ICONES.get(chave), tecla, 0, 0);
      } else {
         depois.put(chave, r);
         return new LinhaPainel.Poder(ICONES.get(chave), tecla, r.segundos(agora), r.sombra(agora));
      }
   }
}
