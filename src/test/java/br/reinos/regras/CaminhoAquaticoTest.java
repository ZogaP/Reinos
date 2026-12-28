package br.reinos.regras;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import br.reinos.regras.CaminhoAquatico.Ponto;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CaminhoAquaticoTest {
   @Test
   void escolhePostoAlcancavelQuandoOutroEstaIsolado() {
      Ponto origem = new Ponto(0, 0, 0);
      Ponto subida = new Ponto(0, 1, 0);
      Ponto desvio = new Ponto(1, 1, 0);
      Ponto acessivel = new Ponto(2, 1, 0);
      Ponto isolado = new Ponto(2, 0, 1);
      Set<Ponto> livres = Set.of(origem, subida, desvio, acessivel, isolado);
      Set<Ponto> postos = Set.of(acessivel, isolado);

      assertEquals(List.of(subida, desvio, acessivel),
         CaminhoAquatico.buscarAte(origem, postos::contains, q -> 0, livres::contains, 32));
   }

   @Test
   void respeitaObstaculoEEncontraDesvioQuandoEleAbre() {
      Ponto origem = new Ponto(0, 0, 0);
      Ponto vao = new Ponto(0, 0, 1);
      Ponto curva = new Ponto(1, 0, 1);
      Ponto ultimaCurva = new Ponto(2, 0, 1);
      Ponto alvo = new Ponto(2, 0, 0);

      assertTrue(CaminhoAquatico.buscar(origem, alvo, Set.of(origem, curva, ultimaCurva, alvo)::contains, 32).isEmpty());
      assertEquals(List.of(vao, curva, ultimaCurva, alvo),
         CaminhoAquatico.buscar(origem, alvo, Set.of(origem, vao, curva, ultimaCurva, alvo)::contains, 32));
   }

   @Test
   void procuraOutraPassagemQuandoAConexaoDiretaEstaBloqueada() {
      Ponto origem = new Ponto(0, 0, 0);
      Ponto passagem = new Ponto(0, 0, 1);
      Ponto curva = new Ponto(1, 0, 1);
      Ponto alvo = new Ponto(1, 0, 0);
      Set<Ponto> livres = Set.of(origem, passagem, curva, alvo);

      assertEquals(List.of(passagem, curva, alvo), CaminhoAquatico.buscarAte(
         origem, alvo::equals, q -> q.distancia(alvo), livres::contains,
         (anterior, proximo) -> !anterior.equals(origem) || !proximo.equals(alvo), 16
      ));
   }

   @Test
   void distinguePostoNaOrigemDeBuscaSemRota() {
      Ponto origem = new Ponto(0, 0, 0);
      assertEquals(List.of(origem), CaminhoAquatico.buscarAte(origem, origem::equals, q -> 0, origem::equals, 1));
      assertTrue(CaminhoAquatico.buscarAte(origem, origem::equals, q -> 0, q -> false, 1).isEmpty());
   }

   @Test
   void respeitaOrcamentoMesmoComDestinoAlcancavel() {
      Ponto origem = new Ponto(0, 0, 0);
      Ponto alvo = new Ponto(4, 0, 0);

      assertTrue(CaminhoAquatico.buscar(origem, alvo, q -> true, 4).isEmpty());
      assertFalse(CaminhoAquatico.buscar(origem, alvo, q -> true, 5).isEmpty());
   }

   @Test
   void entradaObsoletaDaFilaNaoConsomeUmaVisita() {
      String[] mapa = {"A.....", "#..#..", "......", "#####.", "..#...", "B....#"};
      Set<Ponto> livres = new HashSet<>();
      for (int z = 0; z < mapa.length; z++) {
         for (int x = 0; x < mapa[z].length(); x++) {
            if (mapa[z].charAt(x) != '#') {
               livres.add(new Ponto(x, 0, z));
            }
         }
      }
      Ponto origem = new Ponto(0, 0, 0);
      Ponto alvo = new Ponto(0, 0, 5);

      assertTrue(CaminhoAquatico.buscar(origem, alvo, livres::contains, 24).isEmpty());
      List<Ponto> rota = CaminhoAquatico.buscar(origem, alvo, livres::contains, 25);
      assertEquals(15, rota.size());
      assertEquals(alvo, rota.getLast());
   }
}
