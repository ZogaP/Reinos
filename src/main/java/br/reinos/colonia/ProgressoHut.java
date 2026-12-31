package br.reinos.colonia;

import java.util.Optional;

/** Contrato de leitura da evolução para interfaces. As ações são revalidadas pelo serviço. */
public record ProgressoHut(String hutId, Hut.Tipo tipo, Beneficios atual, Optional<Melhoria> proxima,
                           int anexosVinculados, int recipientesAcessiveis, int vagasFisicas, int vagasLivres) {
    public record Beneficios(int nivel, int reducaoCortePercentual, int limiteAnexos) {
        public static Beneficios de(Hut.Tipo tipo, int nivel) {
            return new Beneficios(nivel, tipo == Hut.Tipo.LENHADOR ? (nivel - 1) * 5 : 0,
                tipo == Hut.Tipo.ARMAZEM ? nivel - 1 : 0);
        }

        /** Falso quando o próximo nível não muda nada no jogo. Tritões não cortam árvores. */
        public static boolean ganhaAoSubir(Hut.Tipo tipo, int nivel, boolean aquatico) {
            if (tipo == Hut.Tipo.LENHADOR && aquatico) return false;
            Beneficios agora = de(tipo, nivel), depois = de(tipo, nivel + 1);
            return depois.reducaoCortePercentual > agora.reducaoCortePercentual || depois.limiteAnexos > agora.limiteAnexos
                || depois.reducaoVistoriaPercentual(tipo) > agora.reducaoVistoriaPercentual(tipo);
        }

        public int reducaoVistoriaPercentual(Hut.Tipo tipo) {
            return tipo == Hut.Tipo.CONSTRUTOR ? (nivel - 1) * 5 : 0;
        }

        public int intervaloVistoriaTicks(Hut.Tipo tipo, int base) {
            return Math.max(1, (int)((long)base * (100 - reducaoVistoriaPercentual(tipo)) / 100));
        }

        public long tempoCorteMs(long tempoBaseMs) {
            return tempoBaseMs * (100 - reducaoCortePercentual) / 100;
        }
    }

    public record Melhoria(Beneficios beneficios, String categoriaCusto, int custo, int madeiraDisponivel,
                           int nivelReinoMinimo, int nivelReinoAtual, boolean pagamentoPendente, boolean comGanho) {
        public Melhoria(Beneficios beneficios, String categoriaCusto, int custo, int madeiraDisponivel,
                        int nivelReinoMinimo, int nivelReinoAtual, boolean pagamentoPendente) {
            this(beneficios, categoriaCusto, custo, madeiraDisponivel, nivelReinoMinimo, nivelReinoAtual, pagamentoPendente, true);
        }

        public boolean disponivel() {
            return comGanho && !pagamentoPendente && madeiraDisponivel >= custo && nivelReinoAtual >= nivelReinoMinimo;
        }
    }
}
