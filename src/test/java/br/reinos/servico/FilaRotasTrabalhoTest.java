package br.reinos.servico;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class FilaRotasTrabalhoTest {
   @Test void respeitaLimiteMantemOrdemECancelaSolicitacoesInvalidas() {
      FilaRotasTrabalho fila = new FilaRotasTrabalho();
      List<Integer> processadas = new ArrayList<>();
      UUID primeiro = UUID.randomUUID();
      UUID cancelado = UUID.randomUUID();
      assertTrue(fila.solicitar(primeiro, () -> processadas.add(1)));
      assertFalse(fila.solicitar(primeiro, () -> processadas.add(99)));
      fila.solicitar(cancelado, () -> processadas.add(2));
      fila.solicitar(UUID.randomUUID(), () -> processadas.add(3));
      fila.solicitar(UUID.randomUUID(), () -> processadas.add(4));
      fila.cancelar(cancelado);
      assertEquals(2, fila.processar(2));
      assertEquals(List.of(1, 3), processadas);
      assertEquals(1, fila.processar(2));
      assertEquals(List.of(1, 3, 4), processadas);
   }
}
