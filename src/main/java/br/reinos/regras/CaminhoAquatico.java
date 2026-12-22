package br.reinos.regras;

import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.function.Predicate;

public final class CaminhoAquatico {
   private CaminhoAquatico() {
   }

   public static List<CaminhoAquatico.Ponto> buscar(CaminhoAquatico.Ponto inicio, CaminhoAquatico.Ponto fim, Predicate<CaminhoAquatico.Ponto> livre, int limite) {
      if (inicio.equals(fim)) {
         return List.of();
      } else if (!livre.test(fim)) {
         return List.of();
      } else {
         PriorityQueue<CaminhoAquatico.Passo> fila = new PriorityQueue<>(Comparator.comparingInt(CaminhoAquatico.Passo::estimativa));
         Map<CaminhoAquatico.Ponto, Integer> custo = new HashMap<>();
         Map<CaminhoAquatico.Ponto, CaminhoAquatico.Ponto> anterior = new HashMap<>();
         custo.put(inicio, 0);
         fila.add(new CaminhoAquatico.Passo(inicio, 0, inicio.distancia(fim)));
         int[][] direcoes = new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

         for (int visitados = 0; !fila.isEmpty() && visitados < limite; visitados++) {
            CaminhoAquatico.Passo p = fila.poll();
            if (p.custo() == custo.getOrDefault(p.ponto(), Integer.MAX_VALUE)) {
               if (p.ponto().equals(fim)) {
                  LinkedList<CaminhoAquatico.Ponto> caminho = new LinkedList<>();

                  for (CaminhoAquatico.Ponto atual = fim; !atual.equals(inicio); atual = anterior.get(atual)) {
                     caminho.addFirst(atual);
                  }

                  return List.copyOf(caminho);
               }

               for (int[] d : direcoes) {
                  CaminhoAquatico.Ponto q = new CaminhoAquatico.Ponto(p.ponto().x() + d[0], p.ponto().y() + d[1], p.ponto().z() + d[2]);
                  int novo = p.custo() + 1;
                  if (novo < custo.getOrDefault(q, Integer.MAX_VALUE) && livre.test(q)) {
                     custo.put(q, novo);
                     anterior.put(q, p.ponto());
                     fila.add(new CaminhoAquatico.Passo(q, novo, novo + q.distancia(fim)));
                  }
               }
            }
         }

         return List.of();
      }
   }

   private record Passo(CaminhoAquatico.Ponto ponto, int custo, int estimativa) {
   }

   public record Ponto(int x, int y, int z) {
      public int distancia(CaminhoAquatico.Ponto p) {
         return Math.abs(this.x - p.x) + Math.abs(this.y - p.y) + Math.abs(this.z - p.z);
      }
   }
}
