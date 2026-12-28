package br.reinos.servico;

import java.util.LinkedHashMap;
import java.util.UUID;

/** Uma solicitação terrestre por morador, atendida na thread principal. */
final class FilaRotasTrabalho {
   private static final int MAX_PENDENTES = 1024;
   private final LinkedHashMap<UUID, Runnable> pendentes = new LinkedHashMap<>();

   boolean solicitar(UUID morador, Runnable calcular) {
      if (this.pendentes.size() == MAX_PENDENTES || this.pendentes.containsKey(morador)) {
         return false;
      }
      this.pendentes.put(morador, calcular);
      return true;
   }

   void cancelar(UUID morador) {
      this.pendentes.remove(morador);
   }

   int processar(int limite) {
      int processadas = 0;
      while (processadas < limite && !this.pendentes.isEmpty()) {
         this.pendentes.pollFirstEntry().getValue().run();
         processadas++;
      }
      return processadas;
   }
}
