package br.reinos.regras;

import java.util.Locale;

public final class ExperienciaOficio {
    private ExperienciaOficio() {}

    public enum Oficio {
        AGRICULTOR, LENHADOR, MINERADOR;

        public static Oficio daCarga(String categoria) {
            return switch (categoria) {
                case "comida" -> AGRICULTOR;
                case "madeira" -> LENHADOR;
                case "ferro", "ouro", "diamante", "pedra" -> MINERADOR;
                default -> null;
            };
        }

        public static Oficio daProfissao(String profissao) {
            return switch (profissao == null ? "" : profissao) {
                case "FAZENDEIRO", "COLETOR" -> AGRICULTOR;
                case "LENHADOR" -> LENHADOR;
                case "MINERADOR" -> MINERADOR;
                default -> null;
            };
        }
    }

    public enum Graduacao {
        APRENDIZ, OFICIAL, MESTRE;

        public String modelo() { return "insignia_" + name().toLowerCase(Locale.ROOT); }
    }

    public static Graduacao grau(int entregas) {
        if (entregas < 1) return null;
        if (entregas < 20) return Graduacao.APRENDIZ;
        if (entregas < 60) return Graduacao.OFICIAL;
        return Graduacao.MESTRE;
    }
}
