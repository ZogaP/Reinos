package br.reinos.servico;

import java.util.Locale;

/** Saved palette context: later biome edits must not recolour an existing settlement. */
public enum AmbienteBase {
    PADRAO("ambiente original"), CEREJEIRA("bosque de cerejeiras"), TAIGA("taiga"),
    CAVERNA_EXUBERANTE("caverna exuberante"), PROFUNDEZAS("profundezas");
    public final String nome;
    AmbienteBase(String nome){this.nome=nome;}
    public static AmbienteBase detectar(String bioma) {
        if(bioma==null)return PADRAO;
        String b=bioma.toLowerCase(Locale.ROOT);
        if(b.contains("cherry")||b.contains("sakura"))return CEREJEIRA;
        if(b.contains("taiga"))return TAIGA;
        if(b.contains("lush"))return CAVERNA_EXUBERANTE;
        if(b.contains("deep_dark"))return PROFUNDEZAS;
        return PADRAO;
    }
    public static AmbienteBase carregar(String id) {
        if(id!=null)try{return valueOf(id);}catch(IllegalArgumentException ignored){}
        return PADRAO;
    }
}
