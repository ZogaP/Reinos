package br.reinos.colonia;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.Material;

/** Planta v1. O atril existente fica no centro da fachada, fora da lista de blocos pagos. */
public record ProjetoHut(String reino, long fundacao, UUID dono, UUID mundo, int x, int y, int z,
                         Hut.Tipo tipo, int giro) {
    public record Ponto(int x, int y, int z) {}
    public record Peca(Ponto local, Material material) {
        public String recurso() { return material == Material.COBBLESTONE ? "pedra" : "madeira"; }
    }

    public ProjetoHut {
        if (giro < 0 || giro > 3) throw new IllegalArgumentException("Rotação inválida.");
        if (!temPlanta(tipo)) throw new IllegalArgumentException("Ainda não há planta para este posto.");
    }

    /** O posto agrícola depende de canteiros ou cultivo marinho e só pode ser registrado sobre um terreno pronto. */
    public static boolean temPlanta(Hut.Tipo tipo) { return tipo != Hut.Tipo.AGRICULTOR; }

    public ProjetoHut girar() {
        return new ProjetoHut(reino, fundacao, dono, mundo, x, y, z, tipo, (giro + 1) % 4);
    }

    public Ponto ponto(int lado, int altura, int fundo) {
        return switch (giro) {
            case 0 -> new Ponto(x + lado, y + altura, z + fundo);
            case 1 -> new Ponto(x - fundo, y + altura, z + lado);
            case 2 -> new Ponto(x - lado, y + altura, z - fundo);
            default -> new Ponto(x + fundo, y + altura, z - lado);
        };
    }

    public Area area() {
        // A floresta atrás do posto fica reservada, sem blocos de obra nas árvores.
        boolean bosque = tipo == Hut.Tipo.LENHADOR;
        Ponto a = ponto(bosque ? -7 : -2, 0, 0);
        Ponto b = ponto(bosque ? 7 : 2, bosque ? 15 : 3, bosque ? 14 : 4);
        return Area.entre(a.x, a.y, a.z, b.x, b.y, b.z);
    }

    public List<Peca> pecas() {
        List<Peca> lista = new ArrayList<>();
        Material madeira = switch (tipo) {
            case SEDE -> Material.DARK_OAK_PLANKS;
            case RESIDENCIA -> Material.BIRCH_PLANKS;
            case ARMAZEM -> Material.SPRUCE_PLANKS;
            case LENHADOR -> Material.OAK_PLANKS;
            case CONSTRUTOR -> Material.ACACIA_PLANKS;
            case AGRICULTOR -> throw new IllegalStateException("Posto sem planta.");
        };
        for (int h = 0; h < 3; h++) {
            for (int lado : new int[]{-2, 2}) {
                for (int fundo : new int[]{0, 4})
                    lista.add(new Peca(ponto(lado, h, fundo), h == 0 ? Material.COBBLESTONE : madeira));
                if (h == 0 && tipo != Hut.Tipo.LENHADOR)
                    for (int i = 1; i <= 3; i++) lista.add(new Peca(ponto(lado, h, i), Material.COBBLESTONE));
            }
            if (h == 0 || tipo == Hut.Tipo.ARMAZEM || tipo == Hut.Tipo.RESIDENCIA)
                for (int i = -1; i <= 1; i++) lista.add(new Peca(ponto(i, h, 4), h == 0 ? Material.COBBLESTONE : madeira));
        }
        for (int fundo = 4; fundo >= 0; fundo--)
            for (int i = -2; i <= 2; i++) lista.add(new Peca(ponto(i, 3, fundo), madeira));
        return List.copyOf(lista);
    }
}
