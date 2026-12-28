package br.reinos.colonia;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Contas do painel de construções. Só lê o registro: nada aqui grava, cobra ou move itens. */
public final class ResumoHuts {
    public static final int POR_PAGINA = 27;

    public enum Estado { EM_ORDEM, PENDENTE, FORA_DE_ALCANCE }

    public record Situacao(Estado estado, String texto) {}

    /** Leitura do mundo no momento em que a tela abriu. */
    public record Leitura(int depositos, int livres, boolean reinoTemDeposito, boolean aquatico) {}

    private ResumoHuts() {}

    public static Map<Hut.Tipo, Integer> contar(List<Hut> huts) {
        Map<Hut.Tipo, Integer> total = new EnumMap<>(Hut.Tipo.class);
        for (Hut.Tipo tipo : Hut.Tipo.values()) total.put(tipo, 0);
        for (Hut h : huts) total.merge(h.tipo(), 1, Integer::sum);
        return total;
    }

    /** Tipo nulo mostra todas. */
    public static List<Hut> filtrar(List<Hut> huts, Hut.Tipo tipo) {
        return huts.stream().filter(h -> tipo == null || h.tipo() == tipo).toList();
    }

    public static int paginas(int quantidade) {
        return Math.max(1, (quantidade + POR_PAGINA - 1) / POR_PAGINA);
    }

    /** A lista pode encolher com a tela aberta. A página pedida é ajustada à última que existe. */
    public static int ajustarPagina(int pagina, int quantidade) {
        return Math.max(0, Math.min(pagina, paginas(quantidade) - 1));
    }

    public static List<Hut> pagina(List<Hut> huts, int pagina) {
        int inicio = ajustarPagina(pagina, huts.size()) * POR_PAGINA;
        return huts.subList(inicio, Math.min(huts.size(), inicio + POR_PAGINA));
    }

    public static Situacao situacao(Hut h, Leitura l) {
        return switch (h.tipo()) {
            case ARMAZEM -> {
                if (h.inventarios().isEmpty()) yield pendente("Falta vincular um baú");
                if (l.depositos() == 0) yield new Situacao(Estado.FORA_DE_ALCANCE, "Baús fora de alcance ou sem acesso");
                yield l.livres() == 0 ? pendente("Sem espaços vazios") : emOrdem();
            }
            case LENHADOR -> {
                if (l.aquatico()) yield pendente("Tritões mantêm os ofícios aquáticos");
                if (h.trabalhadores().isEmpty()) yield pendente("Falta escolher um cidadão");
                yield l.reinoTemDeposito() ? emOrdem() : pendente("Falta um depósito no reino");
            }
            default -> emOrdem();
        };
    }

    private static Situacao pendente(String texto) { return new Situacao(Estado.PENDENTE, texto); }
    private static Situacao emOrdem() { return new Situacao(Estado.EM_ORDEM, "Em ordem"); }
}
