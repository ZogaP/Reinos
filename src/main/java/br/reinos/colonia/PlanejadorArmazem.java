package br.reinos.colonia;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

/**
 * Planeja distribuição sem modificar inventários. O adaptador de jogo deve
 * fornecer identificadores canônicos, capacidade real e fazer a transferência.
 */
public final class PlanejadorArmazem {
    private PlanejadorArmazem() {}

    public record Capacidade(String inventarioId, int espaco) {
        public Capacidade {
            Objects.requireNonNull(inventarioId, "inventarioId");
            if (inventarioId.isBlank()) throw new IllegalArgumentException("identificador vazio");
            if (espaco < 0) throw new IllegalArgumentException("espaço negativo");
        }
    }

    public record Destino(String inventarioId, int quantidade) {}
    public record Plano(List<Destino> destinos, int restante) {
        public Plano { destinos = List.copyOf(destinos); }
    }

    public static Plano planejar(int quantidade, List<Capacidade> inventarios) {
        if (quantidade < 0) throw new IllegalArgumentException("quantidade negativa");
        Objects.requireNonNull(inventarios, "inventarios");
        var vistos = new HashSet<String>();
        var destinos = new ArrayList<Destino>();
        int restante = quantidade;
        for (Capacidade capacidade : inventarios) {
            Objects.requireNonNull(capacidade, "inventário");
            if (!vistos.add(capacidade.inventarioId())) {
                throw new IllegalArgumentException("inventário repetido: " + capacidade.inventarioId());
            }
            int alocado = Math.min(restante, capacidade.espaco());
            if (alocado > 0) {
                destinos.add(new Destino(capacidade.inventarioId(), alocado));
                restante -= alocado;
            }
        }
        return new Plano(destinos, restante);
    }
}
