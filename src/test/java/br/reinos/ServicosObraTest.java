package br.reinos;

import br.reinos.modelo.Dados;
import br.reinos.servico.Evolucao;
import br.reinos.servico.MateriaisObras;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ServicosObraTest {
   @Test void arredondaELimita() {
      assertEquals(0, Evolucao.calcularServicosPorObra(0, 8, 15, 30));
      assertEquals(15, Evolucao.calcularServicosPorObra(1, 8, 15, 30));
      assertEquals(16, Evolucao.calcularServicosPorObra(121, 8, 15, 30));
      assertEquals(30, Evolucao.calcularServicosPorObra(Integer.MAX_VALUE, 8, 15, 30));
      assertEquals(5, Evolucao.calcularServicosPorObra(12, 0, 5, 2));
   }

   @Test void somaComVistoriasSemUltrapassarMeta() {
      var r = new Dados.Reino("teste", "Teste");
      r.nivel = 1;
      r.ampliacaoAlvo = 2;
      r.ampliacaoProgresso = 53;
      var resultado = MateriaisObras.aplicarServicosDeObra(r, 200, 8, 15, 30, 0);
      assertEquals(new MateriaisObras.ResultadoServicosObra(7, 60, 60, true), resultado);
      assertEquals(1, r.nivel);
      assertEquals(60, r.ampliacaoProgresso);
   }

   @Test void exigeAmpliacaoValidaEConcluiUmaVez() {
      var r = new Dados.Reino("teste", "Teste");
      r.nivel = 1;
      assertEquals(0, MateriaisObras.aplicarServicosDeObra(r, 10, 8, 15, 30, 1).somados());
      r.ampliacaoAlvo = 2;
      r.npc = true;
      assertEquals(0, MateriaisObras.aplicarServicosDeObra(r, 10, 8, 15, 30, 1).somados());
      r.npc = false;
      r.ampliacaoProgresso = 45;
      assertTrue(MateriaisObras.aplicarServicosDeObra(r, 10, 8, 15, 30, 1).concluiuAmpliacao());
      assertEquals(2, r.nivel);
      assertEquals(0, MateriaisObras.aplicarServicosDeObra(r, 10, 8, 15, 30, 1).somados());
   }
}
