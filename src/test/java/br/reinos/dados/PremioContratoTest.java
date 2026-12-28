package br.reinos.dados;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import br.reinos.modelo.Dados;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PremioContratoTest {
   @TempDir Path pasta;
   private final PremioContrato premio = new PremioContrato(UUID.randomUUID(), "vila", 123L, 1500);

   @Test
   void confirmaSaldoEReciboSemSobrescreverOutrasOperacoes() throws IOException {
      Armazem armazem = this.legado();
      armazem.reinos.get("vila").tesouro += 40;
      armazem.creditarPremioContrato(this.premio);
      armazem.reinos.get("vila").tesouro -= 25;
      armazem.salvar();

      Armazem reiniciado = this.reabrir();
      reiniciado.creditarPremioContrato(this.premio);
      assertEquals(1615, reiniciado.reinos.get("vila").tesouro);
      assertEquals(1615, this.reabrir().reinos.get("vila").tesouro);

      PremioContrato divergente = new PremioContrato(this.premio.id(), "vila", 123L, 1501);
      assertThrows(IOException.class, () -> reiniciado.creditarPremioContrato(divergente));
      assertEquals(1615, this.reabrir().reinos.get("vila").tesouro);
   }

   @Test
   void desfazCreditoEmMemoriaQuandoSubstituicaoFalha() throws IOException {
      Armazem armazem = this.legado();
      Path dados = this.pasta.resolve("dados.yml");
      Path anterior = Files.move(dados, this.pasta.resolve("dados-anteriores.yml"));
      Files.createDirectory(dados);
      Path bloqueio = Files.writeString(dados.resolve("bloqueio"), "teste");
      assertThrows(IOException.class, () -> armazem.creditarPremioContrato(this.premio));
      assertEquals(100, armazem.reinos.get("vila").tesouro);

      Files.delete(bloqueio);
      Files.delete(dados);
      Files.move(anterior, dados);
      armazem.creditarPremioContrato(this.premio);
      assertEquals(1600, this.reabrir().reinos.get("vila").tesouro);
   }

   @Test
   void preservaPremioDeReinoExtintoQuandoNomeForReutilizado() throws IOException {
      Armazem armazem = this.legado();
      Dados.Reino outro = new Dados.Reino("vila", "Outra vila");
      outro.fundadoEm = 456L;
      armazem.reinos.put(outro.id, outro);
      assertThrows(IOException.class, () -> armazem.creditarPremioContrato(this.premio));
      assertEquals(0, outro.tesouro);
   }

   private Armazem legado() {
      Armazem armazem = this.reabrir();
      Dados.Reino reino = new Dados.Reino("vila", "Vila");
      reino.fundadoEm = 123L;
      reino.tesouro = 100;
      armazem.reinos.put(reino.id, reino);
      armazem.salvar();
      return this.reabrir();
   }

   private Armazem reabrir() {
      Armazem armazem = new Armazem(this.pasta.toFile(), Logger.getLogger("PremioContratoTest"));
      armazem.carregar();
      return armazem;
   }
}
