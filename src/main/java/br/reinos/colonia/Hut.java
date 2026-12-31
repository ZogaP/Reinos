package br.reinos.colonia;

import java.util.HashSet;
import java.util.List;

public record Hut(String id, String reinoId, String mundo, Tipo tipo, int x, int y, int z, int nivel,
                  Area area, List<Integer> trabalhadores, List<String> inventarios, List<List<String>> anexos) {
    public enum Tipo { SEDE, RESIDENCIA, LENHADOR, ARMAZEM, CONSTRUTOR, AGRICULTOR }

    public Hut {
        if (id == null || id.isBlank() || reinoId == null || reinoId.isBlank() || mundo == null || mundo.isBlank()
            || tipo == null || area == null || nivel < 1 || nivel > 5 || !area.contem(x, y, z)) {
            throw new IllegalArgumentException("Hut inválida");
        }
        trabalhadores = List.copyOf(trabalhadores);
        inventarios = List.copyOf(inventarios);
        anexos = anexos.stream().map(List::copyOf).toList();
        if (new HashSet<>(trabalhadores).size() != trabalhadores.size()
            || new HashSet<>(inventarios).size() != inventarios.size()) {
            throw new IllegalArgumentException("Vínculo duplicado");
        }
        var partes = new HashSet<String>();
        List<String> vinculados = inventarios;
        if (anexos.size() > ProgressoHut.Beneficios.de(tipo, nivel).limiteAnexos()
            || anexos.stream().anyMatch(anexo -> anexo.isEmpty() || anexo.size() > 2
                || !inventariosValidos(anexo, vinculados, partes))) {
            throw new IllegalArgumentException("Anexo inválido");
        }
    }

    private static boolean inventariosValidos(List<String> anexo, List<String> inventarios, HashSet<String> partes) {
        return inventarios.containsAll(anexo) && anexo.stream().allMatch(partes::add);
    }

    public Hut(String id, String reinoId, String mundo, Tipo tipo, int x, int y, int z, int nivel, Area area,
               List<Integer> trabalhadores, List<String> inventarios) {
        this(id, reinoId, mundo, tipo, x, y, z, nivel, area, trabalhadores, inventarios, List.of());
    }

    public Hut evoluir() {
        if (nivel == 5) throw new IllegalStateException("Nível máximo");
        return new Hut(id, reinoId, mundo, tipo, x, y, z, nivel + 1, area, trabalhadores, inventarios, anexos);
    }
}
