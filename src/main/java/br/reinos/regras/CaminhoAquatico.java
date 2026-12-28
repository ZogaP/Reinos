package br.reinos.regras;

import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.function.Predicate;
import java.util.function.BiPredicate;
import java.util.function.ToIntFunction;

public final class CaminhoAquatico {
   private CaminhoAquatico() {
   }

   public static List<Ponto> buscar(Ponto inicio, Ponto fim, Predicate<Ponto> livre, int limite) {
      if (inicio.equals(fim) || !livre.test(fim)) {
         return List.of();
      }
      return buscarAte(inicio, fim::equals, q -> q.distancia(fim), livre, limite);
   }

   /** A estimativa deve ser um limite inferior até qualquer ponto aceito como destino. */
   public static List<Ponto> buscarAte(
      Ponto inicio, Predicate<Ponto> destino, ToIntFunction<Ponto> estimativa, Predicate<Ponto> livre, int limite
   ) {
      return buscarAte(inicio, destino, estimativa, livre, (a, b) -> true, limite);
   }

   public static List<Ponto> buscarAte(
      Ponto inicio, Predicate<Ponto> destino, ToIntFunction<Ponto> estimativa, Predicate<Ponto> livre,
      BiPredicate<Ponto, Ponto> atravessavel, int limite
   ) {
      PriorityQueue<Passo> fila = new PriorityQueue<>(Comparator.comparingInt(Passo::estimativa));
      Map<Ponto, Integer> custo = new HashMap<>();
      Map<Ponto, Ponto> anterior = new HashMap<>();
      custo.put(inicio, 0);
      fila.add(new Passo(inicio, 0, estimativa.applyAsInt(inicio)));
      int[][] direcoes = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

      int visitados = 0;
      while (!fila.isEmpty() && visitados < limite) {
         Passo passo = fila.poll();
         Ponto ponto = passo.ponto();
         if (passo.custo() != custo.getOrDefault(ponto, Integer.MAX_VALUE)) {
            continue;
         }
         visitados++;
         if (destino.test(ponto) && livre.test(ponto)) {
            LinkedList<Ponto> caminho = new LinkedList<>();
            for (Ponto atual = ponto; !atual.equals(inicio); atual = anterior.get(atual)) {
               caminho.addFirst(atual);
            }
            return caminho.isEmpty() ? List.of(inicio) : List.copyOf(caminho);
         }

         for (int[] d : direcoes) {
            Ponto vizinho = new Ponto(ponto.x() + d[0], ponto.y() + d[1], ponto.z() + d[2]);
            int novo = passo.custo() + 1;
            if (novo < custo.getOrDefault(vizinho, Integer.MAX_VALUE) && livre.test(vizinho) && atravessavel.test(ponto, vizinho)) {
               custo.put(vizinho, novo);
               anterior.put(vizinho, ponto);
               fila.add(new Passo(vizinho, novo, novo + estimativa.applyAsInt(vizinho)));
            }
         }
      }
      return List.of();
   }

   private record Passo(CaminhoAquatico.Ponto ponto, int custo, int estimativa) {
   }

   public record Ponto(int x, int y, int z) {
      public int distancia(CaminhoAquatico.Ponto p) {
         return Math.abs(this.x - p.x) + Math.abs(this.y - p.y) + Math.abs(this.z - p.z);
      }
   }
}
