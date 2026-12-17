package br.reinos.regras;

/** Curva comum a habilidades de raça e classe. Sem reino usa o Acampamento. */
public final class ProgressaoHabilidades {
    private ProgressaoHabilidades() {}

    public static int nivel(int nivelVila) { return Math.max(1, Math.min(5, nivelVila)); }
    public static boolean liberada(int habilidade) { return habilidade >= 1 && habilidade <= 3; }
    public static double potencia(int nivelVila) { return 1.0 + .10 * (nivel(nivelVila) - 1); }
    public static double duracao(int nivelVila) { return 1.0 + .05 * (nivel(nivelVila) - 1); }
    public static double recarga(int nivelVila) { return 1.0 - .05 * (nivel(nivelVila) - 1); }

    public static double valor(double base, int nivelVila) { return base * potencia(nivelVila); }

    public static int ticks(int base, int nivelVila) {
        // Efeitos instantâneos não se transformam em efeitos de vários ticks.
        return base <= 1 ? base : Math.max(1, (int)Math.round(base * duracao(nivelVila)));
    }

    public static long recargaMillis(long base, int nivelVila) {
        return base <= 0 ? 0 : Math.max(1, Math.round(base * recarga(nivelVila)));
    }

    public static java.util.List<String> resumo() {
        java.util.ArrayList<String> linhas = new java.util.ArrayList<>();
        for (int n = 1; n <= 5; n++) {
            linhas.add(Regras.nomeNivel(n) + ": poder " + Math.round(potencia(n) * 100)
                    + "%, duração " + Math.round(duracao(n) * 100) + "%");
        }
        linhas.add("Recarga: 100% / 95% / 90% / 85% / 80%");
        return java.util.List.copyOf(linhas);
    }
}
