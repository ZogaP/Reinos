package br.reinos.dados;

import static org.junit.jupiter.api.Assertions.*;

import br.reinos.modelo.Dados;
import br.reinos.regras.ExperienciaOficio;
import br.reinos.regras.ExperienciaOficio.Oficio;
import br.reinos.regras.ExperienciaOficio.Graduacao;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EntregaEstoqueTest {
   @TempDir Path pasta;
   private final UUID operario = UUID.randomUUID();

   private Armazem abrir() {
      Armazem armazem = new Armazem(this.pasta.toFile(), Logger.getLogger("EntregaEstoqueTest"));
      armazem.carregar();
      return armazem;
   }

   private Armazem legado() {
      Armazem armazem = this.abrir();
      Dados.Reino r = new Dados.Reino("vila", "Vila");
      r.fundadoEm = 123L;
      r.cotaVila = 50;
      r.tesouro = 100;
      armazem.reinos.put(r.id, r);
      armazem.salvar();
      return armazem;
   }

   @Test
   void persisteSaldoReservaReciboERestoSemRepetirCargasAntigas() throws Exception {
      Armazem armazem = this.legado();
      assertEquals(0, armazem.receberCarga(armazem.reinos.get("vila"), this.operario, "madeira", 1, 1));

      Armazem reiniciado = this.abrir();
      var vila = reiniciado.reinos.get("vila");
      assertEquals(1, vila.reservaCidadaos.get("madeira"));
      assertEquals(0, reiniciado.receberCarga(vila, this.operario, "madeira", 1, 1));
      assertEquals(1, reiniciado.receberCarga(vila, this.operario, "madeira", 2, 1));
      assertEquals(0, reiniciado.receberCarga(vila, this.operario, "madeira", 1, 1));
      reiniciado.creditarPremioContrato(new PremioContrato(UUID.randomUUID(), "vila", 123L, 1500));

      Armazem fim = this.abrir();
      assertEquals(1, fim.reinos.get("vila").estoque.get("madeira"));
      assertEquals(1, fim.reinos.get("vila").reservaCidadaos.get("madeira"));
      assertEquals(2, fim.ultimaCarga(this.operario, "madeira"));
      assertEquals(1600, fim.reinos.get("vila").tesouro);
   }

   @Test
   void escritaFalhaNaoConsomeCargaNemReserva() throws Exception {
      Armazem armazem = this.legado();
      var vila = armazem.reinos.get("vila");
      Path dados = this.pasta.resolve("dados.yml");
      Path salvo = Files.move(dados, this.pasta.resolve("dados-fixture.yml"));
      Files.createDirectory(dados);
      Path bloqueio = Files.createFile(dados.resolve("bloqueio"));
      assertThrows(IOException.class, () -> armazem.receberCarga(vila, this.operario, "madeira", 0, 8));
      assertEquals(-1, armazem.ultimaCarga(this.operario, "madeira"));
      assertEquals(0, armazem.experienciaOficio(operario, Oficio.LENHADOR));
      assertFalse(vila.estoque.containsKey("madeira"));
      assertFalse(vila.reservaCidadaos.containsKey("madeira"));
      Files.delete(bloqueio);
      Files.delete(dados);
      Files.move(salvo, dados);
      assertEquals(4, armazem.receberCarga(vila, this.operario, "madeira", 0, 8));
      assertEquals(4, this.abrir().reinos.get("vila").reservaCidadaos.get("madeira"));
   }

   @Test
   void experienciaSegueReciboSemRepetirOuGerarItens() throws Exception {
      Armazem armazem = this.legado();
      var vila = armazem.reinos.get("vila");
      for (int n = 1; n <= 60; n++)
         armazem.receberCarga(vila, operario, "madeira", n, 2);
      armazem = this.abrir();
      vila = armazem.reinos.get("vila");
      assertEquals(0, armazem.receberCarga(vila, operario, "madeira", 60, 2));
      assertEquals(60, armazem.experienciaOficio(operario, Oficio.LENHADOR));
      assertEquals(0, armazem.experienciaOficio(operario, Oficio.MINERADOR));
      assertEquals(60, vila.estoque.get("madeira"));
      assertEquals(60, vila.reservaCidadaos.get("madeira"));
      assertEquals(Graduacao.APRENDIZ, ExperienciaOficio.grau(1));
      assertEquals(Graduacao.OFICIAL, ExperienciaOficio.grau(20));
      assertEquals(Graduacao.MESTRE, ExperienciaOficio.grau(60));
   }

   @Test
   void reservaSobreviveAoReinicioEDevolucaoAconteceUmaVez() throws Exception {
      Armazem armazem = this.legado();
      var vila = armazem.reinos.get("vila");
      vila.estoque.put("madeira", 12);
      TransferenciaEstoque ordem = new TransferenciaEstoque(UUID.randomUUID(), vila.id, vila.fundadoEm, "madeira", 8,
         UUID.randomUUID(), 1, 2, 3, UUID.randomUUID());
      armazem.reservarDeposito(ordem);

      Armazem reiniciado = this.abrir();
      assertEquals(ordem, reiniciado.depositoPendente());
      assertEquals(4, reiniciado.reinos.get("vila").estoque.get("madeira"));
      assertThrows(IOException.class, () -> reiniciado.reservarDeposito(ordem));
      reiniciado.encerrarDeposito(ordem, true);
      assertThrows(IOException.class, () -> reiniciado.encerrarDeposito(ordem, true));
      assertEquals(12, this.abrir().reinos.get("vila").estoque.get("madeira"));
      assertNull(this.abrir().depositoPendente());
   }
}
