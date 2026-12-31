package br.reinos.servico;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.reinos.dados.Armazem;
import br.reinos.modelo.Dados;
import java.nio.file.Path;
import java.util.Random;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class IntrigasAbastecimentoTest {
   private static final long DIA = 86_400_000L;
   @TempDir Path pasta;

   private Armazem abrir() {
      Armazem armazem = new Armazem(this.pasta.toFile(), Logger.getLogger("IntrigasAbastecimentoTest"));
      armazem.carregar();
      return armazem;
   }

   private Intrigas intrigas(Armazem armazem) {
      return new Intrigas(armazem, null, new Random(1));
   }

   @Test
   void usaCargaEntregueUmaVezEPreservaFracaoDaProducao() throws Exception {
      Armazem armazem = this.abrir();
      Dados.Reino r = new Dados.Reino("vila", "Vila");
      r.dono = UUID.randomUUID();
      r.fundadoEm = 1L;
      r.ultimoConsumo = armazem.agora() - DIA;
      r.producao.put("comida", 0.75);
      r.reservaCidadaos.put("madeira", 5);
      UUID agricultor = UUID.randomUUID();
      armazem.reinos.put(r.id, r);

      assertEquals(2, armazem.receberCarga(r, agricultor, "comida", 1, 4));
      Intrigas intrigas = this.intrigas(armazem);
      assertEquals(4.0, intrigas.comidaDisponivel(r));
      intrigas.povo(r);
      assertEquals(0, r.reservaCidadaos.getOrDefault("comida", 0));
      assertEquals(1, r.estoque.get("comida"));
      assertEquals(0.75, r.producao.get("comida"));
      assertEquals(5, r.reservaCidadaos.get("madeira"));
      armazem.salvar();

      Armazem reiniciado = this.abrir();
      Dados.Reino salvo = reiniciado.reinos.get(r.id);
      assertEquals(0, reiniciado.receberCarga(salvo, agricultor, "comida", 1, 4));
      this.intrigas(reiniciado).povo(salvo);
      assertEquals(1, salvo.estoque.get("comida"));
      assertEquals(r.ultimoConsumo, salvo.ultimoConsumo);
      assertEquals(0.75, salvo.producao.get("comida"));
   }

   @Test
   void preservaTempoParcialERegistraRodadaMesmoSemComida() {
      Armazem armazem = this.abrir();
      Dados.Reino r = new Dados.Reino("vila", "Vila");
      r.ultimoConsumo = armazem.agora() - DIA / 2;
      long inicio = r.ultimoConsumo;
      Intrigas intrigas = this.intrigas(armazem);

      intrigas.povo(r);
      assertEquals(inicio + DIA / 3, r.ultimoConsumo);
      r.estoque.put("comida", 2);
      intrigas.povo(r);
      assertEquals(2, r.estoque.get("comida"));

      armazem.deslocamento += DIA / 6 + 1000L;
      intrigas.povo(r);
      assertEquals(inicio + 2 * DIA / 3, r.ultimoConsumo);
      assertEquals(1, r.estoque.get("comida"));
   }

   @Test
   void limitaConsumoOfflineADoisDias() {
      Armazem armazem = this.abrir();
      Dados.Reino r = new Dados.Reino("vila", "Vila");
      r.ultimoConsumo = armazem.agora() - 5 * DIA;
      r.estoque.put("comida", 20);

      this.intrigas(armazem).povo(r);

      assertEquals(20 - 2 * r.cidadaos(), r.estoque.get("comida"));
   }

   @Test
   void festaNaoUsaReservaNemDebitaQuandoFaltaComidaOuDinheiro() {
      Armazem armazem = this.abrir();
      Dados.Reino r = new Dados.Reino("vila", "Vila");
      r.reservaCidadaos.put("comida", 10);
      r.estoque.put("comida", 4);
      r.producao.put("comida", 1.75);
      r.tesouro = 100;
      Intrigas intrigas = this.intrigas(armazem);

      assertFalse(intrigas.festa(r).ok());
      assertEquals(4, r.estoque.get("comida"));
      assertEquals(1.75, r.producao.get("comida"));
      assertEquals(100.0, r.tesouro);

      r.estoque.put("comida", 5);
      r.tesouro = 14;
      assertFalse(intrigas.festa(r).ok());
      assertEquals(5, r.estoque.get("comida"));
      assertEquals(1.75, r.producao.get("comida"));

      r.tesouro = 100;
      assertTrue(intrigas.festa(r).ok());
      assertEquals(0, r.estoque.getOrDefault("comida", 0));
      assertEquals(0.75, r.producao.get("comida"));
      assertEquals(10, r.reservaCidadaos.get("comida"));
      assertEquals(85.0, r.tesouro);
      assertFalse(intrigas.festa(r).ok());
   }
}
