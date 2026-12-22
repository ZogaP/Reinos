package br.reinos.modelo;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public final class Progresso {
   public static final int NIVEL_MAXIMO = 20;
   public static final long HORA = 3600000L;
   public static final long JANELA = 86400000L;
   public int xp;
   public int descanso;
   public long saiuEm;
   public long janelaEm;
   public long recargaRacial;
   public int xpAtividades;
   public String acompanhada = "origem";
   public final Set<String> concluidas = new HashSet<>();
   public final Set<String> locais = new HashSet<>();
   public final Map<String, Integer> contadores = new HashMap<>();
   public final Map<String, Integer> repeticoes = new HashMap<>();
   public final Map<String, int[]> talentos = new HashMap<>();
   public final Map<String, String> especializacoes = new HashMap<>();
   public final Map<String, Integer> nosArvore = new LinkedHashMap<>();
   public int pontosBonusArvore;
   public final Map<String, Long> recargasClasse = new HashMap<>();

   public static int limiar(int nivel) {
      int n = Math.max(1, Math.min(20, nivel)) - 1;
      return 60 * n + 10 * n * (n - 1);
   }

   public int nivel() {
      int n = 1;

      while (n < 20 && this.xp >= limiar(n + 1)) {
         n++;
      }

      return n;
   }

   public int[] arvore(Classe c) {
      return this.talentos.computeIfAbsent(c.name(), k -> new int[3]);
   }

   public int pontos(Classe c) {
      return this.nivel() / 2 - Arrays.stream(this.arvore(c)).sum() - (this.especializacoes.containsKey(c.name()) ? 1 : 0);
   }

   public boolean treinar(Classe c, int ramo) {
      if (ramo >= 0 && ramo <= 2 && this.pontos(c) > 0 && this.arvore(c)[ramo] < 3) {
         this.arvore(c)[ramo]++;
         return true;
      } else {
         return false;
      }
   }

   public boolean especializar(Classe c, String tipo) {
      if (this.nivel() >= 10
         && this.pontos(c) > 0
         && !this.especializacoes.containsKey(c.name())
         && this.concluidas.contains("prova_" + c.name())
         && Set.of("disciplina", "versatilidade").contains(tipo)) {
         this.especializacoes.put(c.name(), tipo);
         return true;
      } else {
         return false;
      }
   }

   public double recarga(Classe c) {
      return 1.0 - 0.04 * this.arvore(c)[0] - ("disciplina".equals(this.especializacoes.get(c.name())) ? 0.05 : 0.0);
   }

   public double alcance(Classe c) {
      return 1.0 + 0.05 * this.arvore(c)[1] + ("versatilidade".equals(this.especializacoes.get(c.name())) ? 0.05 : 0.0);
   }

   public double duracao(Classe c) {
      return 1.0 + 0.1 * this.arvore(c)[2] + ("versatilidade".equals(this.especializacoes.get(c.name())) ? 0.05 : 0.0);
   }

   public int pontosArvoreTotais() {
      return 1 + this.nivel() + Math.max(0, this.pontosBonusArvore);
   }

   public int pontosArvoreGastos() {
      int s = 0;

      for (int v : this.nosArvore.values()) {
         s += Math.max(0, v);
      }

      return s;
   }

   public int pontosArvoreLivres() {
      return Math.max(0, this.pontosArvoreTotais() - this.pontosArvoreGastos());
   }

   public int nivelNo(String id) {
      return this.nosArvore.getOrDefault(id, 0);
   }

   public void limparArvore() {
      this.nosArvore.clear();
   }

   public void entrar(long agora) {
      if (this.saiuEm > 0L && agora > this.saiuEm) {
         this.descanso = (int)Math.min(240L, this.descanso + Math.min(48L, (agora - this.saiuEm) / 3600000L) * 5L);
      }

      this.saiuEm = 0L;
   }

   public int conceder(int base, int maiorNivel) {
      if (base > 0 && this.nivel() < 20) {
         base = Math.min(10000, base);
         int recuperacao = maiorNivel - this.nivel() >= 3 ? base / 2 : 0;
         int extra = Math.min(base, this.descanso);
         int ganho = Math.min(limiar(20) - this.xp, base + extra + recuperacao);
         this.descanso = this.descanso - Math.min(extra, Math.max(0, ganho - base - recuperacao));
         this.xp += ganho;
         return ganho;
      } else {
         return 0;
      }
   }

   public int atividade(String origem, int base, int maiorNivel, long agora) {
      if (this.janelaEm <= 0L || agora - this.janelaEm >= 86400000L) {
         this.janelaEm = agora;
         this.xpAtividades = 0;
         this.repeticoes.clear();
      }

      if (this.nivel() < 20 && base > 0) {
         int vezes = this.repeticoes.getOrDefault(origem, 0);
         if (vezes >= 3) {
            return 0;
         } else {
            int pago = Math.min(120 - this.xpAtividades, Math.min(30, base) / (1 << vezes));
            if (pago <= 0) {
               return 0;
            } else {
               this.repeticoes.put(origem, vezes + 1);
               this.xpAtividades += pago;
               return this.conceder(pago, maiorNivel);
            }
         }
      } else {
         return 0;
      }
   }

   public void contar(String chave) {
      this.contadores.merge(chave, 1, (a, b) -> Math.min(1000, a + b));
   }

   public int contador(String chave) {
      return this.contadores.getOrDefault(chave, 0);
   }

   public boolean concluir(String id) {
      return this.concluidas.add(id);
   }
}
