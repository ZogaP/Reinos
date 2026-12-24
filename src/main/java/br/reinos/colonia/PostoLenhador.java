package br.reinos.colonia;

import java.util.List;
import java.util.Objects;

/**
 * Regra de um posto de lenhador. Persistência, identificação do cidadão
 * e aplicação no mundo pertencem à integração com o servidor.
 */
public record PostoLenhador(String reinoId, String mundo, Area area, Integer indiceCidadao) {
    public PostoLenhador {
        Objects.requireNonNull(reinoId, "reinoId");
        Objects.requireNonNull(mundo, "mundo");
        Objects.requireNonNull(area, "area");
        if (reinoId.isBlank() || mundo.isBlank()) {
            throw new IllegalArgumentException("Reino e mundo são obrigatórios");
        }
        if (indiceCidadao != null && indiceCidadao < 0) {
            throw new IllegalArgumentException("Índice de cidadão inválido");
        }
    }

    public PostoLenhador contratar(int indice) {
        if (indiceCidadao != null) throw new IllegalStateException("Posto ocupado");
        return new PostoLenhador(reinoId, mundo, area, indice);
    }

    public PostoLenhador demitir() {
        return new PostoLenhador(reinoId, mundo, area, null);
    }

    public boolean permiteColeta(String reinoDoCidadao, String mundoDoAlvo, int indice,
                                 int x, int y, int z, List<Area> proibidas) {
        return indiceCidadao != null
            && indiceCidadao == indice
            && reinoId.equals(reinoDoCidadao)
            && mundo.equals(mundoDoAlvo)
            && RegrasAreaPosto.permiteTrabalho(area, proibidas, x, y, z);
    }
}
