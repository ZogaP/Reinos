package br.reinos.regras;

import br.reinos.modelo.Dados;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/** Contas das telas de estoque, produção, histórico e permissões. Só lê: não produz, não recolhe e não grava. */
public final class ResumoReino {
    private static final double HORA = 3_600_000.0;
    private static final long TETO_MS = 172_800_000L; // dois dias, o mesmo limite de Reinos.produzir

    private ResumoReino() {}

    /** porHora já conta a lealdade. aRecolher é o que /reino recolher traria agora. */
    public record Producao(String categoria, double porHora, double paraVila, double paraCidadaos, int aRecolher, int teto) {
        public boolean cheia() { return teto > 0 && aRecolher >= teto; }
    }

    /** Projeta a produção até agora sem mexer no reino: abrir a tela não pode adiantar nem perder nada. */
    public static List<Producao> producao(Dados.Reino r, long agora) {
        double lealdade = r.npc ? 1 : EconomiaVila.multiplicadorProdutividade(r.lealdade);
        int cota = r.npc ? 100 : EconomiaVila.limitarCota(r.cotaVila);
        Map<String, Double> hora = Regras.producao(r.nivel, r.cidadaos(), 0L, (long)HORA), teto = Regras.producao(r.nivel, r.cidadaos(), 0L, TETO_MS);
        Map<String, Double> desde = Regras.producao(r.nivel, r.cidadaos(), r.ultimaProducao, agora);
        List<Producao> l = new ArrayList<>();
        for (var e : new TreeMap<>(hora).entrySet()) {
            if (e.getValue() <= 0) continue;
            String k = e.getKey();
            var div = EconomiaVila.dividir(e.getValue() * lealdade, cota);
            double guardado = r.producao.getOrDefault(k, 0.0) + EconomiaVila.dividir(desde.getOrDefault(k, 0.0) * lealdade, cota).paraVila();
            l.add(new Producao(k, e.getValue() * lealdade, div.paraVila(), div.paraCidadao(), (int)Math.floor(Math.min(guardado, teto.getOrDefault(k, guardado))), (int)Math.floor(teto.getOrDefault(k, 0.0))));
        }
        return l;
    }

    public enum Assunto { GUERRA, PAZ, CRESCIMENTO, FAMILIA, PESSOAS, OUTRO }

    public record Fato(String data, String texto, Assunto assunto) {}

    /** Crônica do reino, do mais novo para o mais antigo. Cada linha chega como "dd/MM — texto". */
    public static List<Fato> historico(List<String> cronica) {
        List<Fato> l = new ArrayList<>();
        for (int i = cronica.size() - 1; i >= 0; i--) {
            String[] p = cronica.get(i).split(" — ", 2);
            String texto = p[p.length - 1];
            l.add(new Fato(p.length == 2 ? p[0] : "", texto, assunto(texto)));
        }
        return l;
    }

    static Assunto assunto(String texto) {
        String t = texto.toLowerCase(Locale.ROOT);
        if (tem(t, "guerra", "raid", "ataca", "saqueador", "invas")) return Assunto.GUERRA;
        if (tem(t, "paz", "trégua", "aliad", "aliança")) return Assunto.PAZ;
        if (tem(t, "casou", "casamento", "divorci", "herdeiro", "nasceu", "família")) return Assunto.FAMILIA;
        if (tem(t, "agora é", "cresceu", "evolu", "ampliação", "fundação")) return Assunto.CRESCIMENTO;
        if (tem(t, "entrou", "saiu", "traidor", "espi")) return Assunto.PESSOAS;
        return Assunto.OUTRO;
    }

    private static boolean tem(String t, String... partes) {
        for (String p : partes) if (t.contains(p)) return true;
        return false;
    }

    /** Quebra o texto em linhas de até n letras, sem cortar palavra, para caber na dica do item. */
    public static List<String> quebrar(String texto, int n) {
        List<String> l = new ArrayList<>();
        StringBuilder s = new StringBuilder();
        for (String p : texto.trim().split("\\s+")) {
            if (!s.isEmpty() && s.length() + 1 + p.length() > n) {
                l.add(s.toString());
                s.setLength(0);
            }
            s.append(s.isEmpty() ? "" : " ").append(p);
        }
        if (!s.isEmpty()) l.add(s.toString());
        return l;
    }

    /** Regra que já vale hoje no código. A tela só mostra. */
    public record Permissao(String acao, String icone, boolean soberano, boolean membro, boolean aliado, String detalhe) {}

    public static final List<Permissao> PERMISSOES = List.of(
        new Permissao("Construir e quebrar nas terras", "martelo", true, true, true, "Vale também para casados."),
        new Permissao("Abrir baús nas terras", "bau", true, true, true, "Ladino de fora pode tentar arrombar."),
        new Permissao("Depositar no estoque", "entrada", true, true, false, "/reino depositar"),
        new Permissao("Retirar do estoque", "saida", true, true, false, "Sem limite e sem registro, por enquanto."),
        new Permissao("Vender o estoque a outro reino", "esmeralda", true, false, false, "/reino vender e comprar"),
        new Permissao("Retirar do tesouro", "moeda", true, false, false, "Qualquer membro pode depositar coroas."),
        new Permissao("Registrar e melhorar construções", "atril", true, false, false, "Pelo atril."),
        new Permissao("Guerra, paz e aliança", "espadas", true, false, false, "/diplomacia"),
        new Permissao("Convidar pessoas", "povo", true, false, false, "/reino convidar"),
        new Permissao("Regras de trabalho e cota", "sino", true, false, false, "/reino trabalho e /reino cota"));
}
