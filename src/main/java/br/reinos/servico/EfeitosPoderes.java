package br.reinos.servico;

import br.reinos.ReinosPlugin;

/** Entrada dos efeitos dos poderes: raças de um lado, habilidades de classe do outro. */
public final class EfeitosPoderes {
   public final EfeitosRacas racas;
   public final EfeitosClasses classes;

   public EfeitosPoderes(ReinosPlugin p) {
      this.racas = new EfeitosRacas(p);
      this.classes = new EfeitosClasses(p);
   }

   public void limpar() {
      PincelEfeitos.limpar();
   }
}
