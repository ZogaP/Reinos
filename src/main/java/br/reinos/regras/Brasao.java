package br.reinos.regras;

import java.util.List;
import java.util.Optional;
import org.bukkit.DyeColor;

/** Símbolo e duas cores de um reino. As cores são as 16 do Minecraft, para a mesma escolha valer em estandarte do jogo. */
public record Brasao(String simbolo, DyeColor pano, DyeColor detalhe) {
    /** Um por raça, na ordem de Raca. O nome é o do ícone no pack. Qualquer reino pode usar qualquer um. */
    public static final List<String> SIMBOLOS = List.of("coroa", "martelo", "engrenagem", "folha", "lua", "bomba", "espadas", "montanha", "dragao", "caveira",
        "gota", "pata", "estrela", "escaravelho", "morcego", "redemoinho", "aranha", "chama", "elmo", "arvore");
    private static final DyeColor[][] DAS_RACAS = {
        {DyeColor.BLUE, DyeColor.YELLOW}, {DyeColor.GRAY, DyeColor.ORANGE}, {DyeColor.GREEN, DyeColor.ORANGE}, {DyeColor.GREEN, DyeColor.WHITE}, {DyeColor.PURPLE, DyeColor.WHITE},
        {DyeColor.LIME, DyeColor.BLACK}, {DyeColor.RED, DyeColor.BLACK}, {DyeColor.BROWN, DyeColor.LIGHT_GRAY}, {DyeColor.BLACK, DyeColor.ORANGE}, {DyeColor.GRAY, DyeColor.WHITE},
        {DyeColor.CYAN, DyeColor.WHITE}, {DyeColor.BROWN, DyeColor.WHITE}, {DyeColor.PINK, DyeColor.YELLOW}, {DyeColor.WHITE, DyeColor.BLUE}, {DyeColor.BLACK, DyeColor.RED},
        {DyeColor.CYAN, DyeColor.RED}, {DyeColor.BLACK, DyeColor.PURPLE}, {DyeColor.WHITE, DyeColor.RED}, {DyeColor.BLUE, DyeColor.ORANGE}, {DyeColor.BROWN, DyeColor.LIME}};

    public Brasao {
        if (!SIMBOLOS.contains(simbolo) || pano == null || detalhe == null) throw new IllegalArgumentException("brasão inválido");
    }

    /** Quem ainda não escolheu usa as cores da raça. */
    public static Brasao daRaca(int ordem) {
        int i = Math.floorMod(ordem, SIMBOLOS.size());
        return new Brasao(SIMBOLOS.get(i), DAS_RACAS[i][0], DAS_RACAS[i][1]);
    }

    /** Motivo para não poder guardar, ou null. */
    public String problema() { return pano == detalhe ? "Pano e detalhe precisam de cores diferentes." : null; }

    /** Claridade parecida: o símbolo some de longe e para quem não distingue as cores. É aviso, não impede. */
    public boolean poucoContraste() { return Math.abs(luz(pano) - luz(detalhe)) < 28; }

    private static double luz(DyeColor c) {
        var x = c.getColor();
        return .299 * x.getRed() + .587 * x.getGreen() + .114 * x.getBlue();
    }

    public Brasao comSimbolo(String s) { return new Brasao(s, pano, detalhe); }
    public Brasao comPano(DyeColor c) { return new Brasao(simbolo, c, detalhe); }
    public Brasao comDetalhe(DyeColor c) { return new Brasao(simbolo, pano, c); }

    public String texto() { return simbolo + ";" + pano + ";" + detalhe; }

    /** Arquivo editado à mão ou de versão futura não derruba nada: o reino volta às cores da raça. */
    public static Optional<Brasao> ler(String texto) {
        try {
            String[] p = texto.split(";");
            Brasao b = new Brasao(p[0], DyeColor.valueOf(p[1]), DyeColor.valueOf(p[2]));
            return p.length == 3 && b.problema() == null ? Optional.of(b) : Optional.empty();
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }
}
