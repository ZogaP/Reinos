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

        public long tempoCorteMs(long tempoBaseMs) {
            return tempoBaseMs * (100 - reducaoCortePercentual) / 100;
        }
    }

    public record Melhoria(Beneficios beneficios, String categoriaCusto, int custo, int madeiraDisponivel,
                           int nivelReinoMinimo, int nivelReinoAtual, boolean pagamentoPendente) {
        public boolean disponivel() {
            return !pagamentoPendente && madeiraDisponivel >= custo && nivelReinoAtual >= nivelReinoMinimo;
        }
    }
}
