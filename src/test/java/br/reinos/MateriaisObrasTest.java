package br.reinos;
import br.reinos.modelo.Dados;
import br.reinos.servico.MateriaisObras;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MateriaisObrasTest {
    @Test void pedidoIncompletoNaoConsomeMateriais(){Dados.Reino r=new Dados.Reino("teste","Teste");r.estoque.put("madeira",31);assertFalse(MateriaisObras.pagarInicial(r));assertEquals(31,r.estoque.get("madeira"));assertEquals(0,r.obraPagaAte);assertEquals(1,MateriaisObras.faltam(r,1).get("madeira"));}
    @Test void pedidoCompletoEPagoUmaUnicaVez(){Dados.Reino r=new Dados.Reino("teste","Teste");r.estoque.putAll(MateriaisObras.receita(1));r.estoque.merge("madeira",5,Integer::sum);assertTrue(MateriaisObras.pagarInicial(r));assertEquals(1,r.obraPagaAte);assertEquals(5,r.estoque.get("madeira"));assertFalse(MateriaisObras.pagarInicial(r));assertEquals(5,r.estoque.get("madeira"));}
    @Test void custoDaAmpliacaoEOMesmoDaEvolucao(){assertEquals(br.reinos.regras.Regras.recursosParaNivel(3),MateriaisObras.receita(3));assertFalse(MateriaisObras.receita(1).isEmpty());}
}
