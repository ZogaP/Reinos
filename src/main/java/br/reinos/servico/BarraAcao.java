package br.reinos.servico;

import br.reinos.regras.LinhaPainel;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/**
 * Única porta para a linha acima da barra de itens. O Minecraft guarda só o último texto enviado ali,
 * então avisos e painel de poderes precisam sair juntos. Outros plugins usam ReinosPlugin.avisar.
 */
public final class BarraAcao {
   static final long AVISO_MS = 2500L;
   /** O cliente apaga a linha em 3 s e começa a esmaecer em 2 s. */
   static final long REENVIO_MS = 1500L;
   private static final Map<UUID, Linha> LINHAS = new ConcurrentHashMap<>();

   /** O que o jogador tem na linha agora. `enviado` nulo força o próximo envio. */
   record Linha(Component aviso, long avisoAte, List<LinhaPainel.Poder> poderes, boolean canhoto, Component enviado, long enviadoEm) {
      static final Linha VAZIA = new Linha(Component.empty(), 0L, List.of(), false, null, 0L);

      Linha comAviso(Component novo, long agora) {
         return new Linha(novo, agora + AVISO_MS, this.poderes, this.canhoto, null, 0L);
      }

      Linha comPoderes(List<LinhaPainel.Poder> novos, boolean lado) {
         boolean sumiu = novos.isEmpty() && !this.poderes.isEmpty();
         return new Linha(this.aviso, this.avisoAte, novos, lado, sumiu ? null : this.enviado, this.enviadoEm);
      }

      Component texto(long agora) {
         return LinhaPainel.montar(agora < this.avisoAte ? this.aviso : Component.empty(), this.poderes, this.canhoto);
      }

      /** Sem painel, o próprio jogo cuida de apagar o aviso; com painel, a linha é renovada antes de esmaecer. */
      boolean precisaEnviar(Component texto, long agora) {
         return this.enviado == null || !this.poderes.isEmpty() && (!texto.equals(this.enviado) || agora - this.enviadoEm >= REENVIO_MS);
      }

      Linha enviada(Component texto, long agora) {
         return new Linha(this.aviso, this.avisoAte, this.poderes, this.canhoto, texto, agora);
      }
   }

   private BarraAcao() {
   }

   public static void enviar(Player pl, Component aviso) {
      long agora = System.currentTimeMillis();
      despachar(pl, LINHAS.compute(pl.getUniqueId(), (k, l) -> (l == null ? Linha.VAZIA : l).comAviso(aviso, agora)), agora);
   }

   static void painel(Player pl, List<LinhaPainel.Poder> poderes, boolean canhoto) {
      Linha antes = LINHAS.get(pl.getUniqueId());
      if (antes != null || !poderes.isEmpty()) {
         long agora = System.currentTimeMillis();
         despachar(pl, LINHAS.compute(pl.getUniqueId(), (k, l) -> (l == null ? Linha.VAZIA : l).comPoderes(poderes, canhoto)), agora);
      }
   }

   static void esquecer(UUID id) {
      LINHAS.remove(id);
   }

   private static void despachar(Player pl, Linha l, long agora) {
      Component texto = l.texto(agora);
      if (l.precisaEnviar(texto, agora)) {
         pl.sendActionBar(texto);
         LINHAS.computeIfPresent(pl.getUniqueId(), (k, atual) -> atual == l ? l.enviada(texto, agora) : atual);
      }
   }
}
