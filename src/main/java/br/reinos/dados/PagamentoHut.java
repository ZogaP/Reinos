package br.reinos.dados;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Ordem persistida antes de debitar madeira de uma melhoria. Uma baixa corresponde a um bloco de inventário. */
public record PagamentoHut(UUID id, String hut, String reino, long fundadoEm, UUID mundo, int nivelAnterior,
                           int virtual, List<Baixa> baixas) {
    public PagamentoHut {
        Objects.requireNonNull(id);
        Objects.requireNonNull(hut);
        Objects.requireNonNull(reino);
        Objects.requireNonNull(mundo);
        baixas = List.copyOf(baixas);
        if (nivelAnterior < 1 || nivelAnterior >= 5 || virtual < 0
            || virtual + baixas.stream().mapToInt(Baixa::quantidade).sum() != 16 * nivelAnterior
            || baixas.stream().map(Baixa::posicao).distinct().count() != baixas.size()) {
            throw new IllegalArgumentException("Ordem de melhoria inválida");
        }
    }

    public record Baixa(String posicao, UUID identidade, int quantidade) {
        public Baixa {
            Objects.requireNonNull(posicao);
            Objects.requireNonNull(identidade);
            if (quantidade <= 0) throw new IllegalArgumentException("Baixa sem madeira");
        }
    }
}
