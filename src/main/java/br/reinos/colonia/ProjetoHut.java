package br.reinos.colonia;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.structure.StructureRotation;

/**
 * Planta v2, 7 × 7 com beiral. O atril existente fica no centro da frente, fora da lista de blocos pagos,
 * e a entrada fica ao lado dele. A ordem das peças faz parte do arquivo de obras: mudou a ordem, muda a versão.
 */
public record ProjetoHut(String reino, long fundacao, UUID dono, UUID mundo, int x, int y, int z,
                         Hut.Tipo tipo, int giro) {
    public static final int VERSAO = 2;
    /** O construtor trabalha parado no centro e precisa alcançar da base à cumeeira. */
    public static final double ALCANCE = 5.0;

    public record Ponto(int x, int y, int z) {}
    /** Um bloco no mundo. O estado vale para a planta sem giro. */
    public record Parte(Ponto local, String estado) {}
    /** Uma unidade paga. A porta ocupa dois blocos e é colocada inteira. */
    public record Peca(Ponto local, Material material, String estado) {
        public String recurso() { return material.name().startsWith("COBBLESTONE") ? "pedra" : "madeira"; }

        public List<Parte> partes() {
            if (!material.name().endsWith("_DOOR")) return List.of(new Parte(local, estado));
            return List.of(new Parte(local, estado + ",half=lower"),
                new Parte(new Ponto(local.x, local.y + 1, local.z), estado + ",half=upper"));
        }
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

    /** Onde o construtor fica até a obra terminar. */
    public Ponto posto() { return ponto(0, 0, 3); }

    public BlockData dados(Peca peca, Parte parte) {
        BlockData dados = peca.material().createBlockData(parte.estado().isEmpty() ? "" : "[" + parte.estado() + "]");
        dados.rotate(switch (giro) {
            case 0 -> StructureRotation.NONE;
            case 1 -> StructureRotation.CLOCKWISE_90;
            case 2 -> StructureRotation.CLOCKWISE_180;
            default -> StructureRotation.COUNTERCLOCKWISE_90;
        });
        return dados;
    }

    public int custo(String recurso) {
        return (int)pecas().stream().filter(p -> p.recurso().equals(recurso)).count();
    }

    public Area area() {
        // A floresta atrás do posto fica reservada, sem blocos de obra nas árvores.
        boolean bosque = tipo == Hut.Tipo.LENHADOR;
        Ponto a = ponto(bosque ? -7 : -3, 0, 0);
        Ponto b = ponto(bosque ? 7 : 3, bosque ? 15 : 5, bosque ? 14 : 6);
        return Area.entre(a.x, a.y, a.z, b.x, b.y, b.z);
    }

    public List<Peca> pecas() {
        var obra = new Obra(switch (tipo) {
            case SEDE -> "DARK_OAK";
            case RESIDENCIA -> "BIRCH";
            case ARMAZEM -> "SPRUCE";
            case LENHADOR -> "OAK";
            case CONSTRUTOR -> "ACACIA";
            case AGRICULTOR -> throw new IllegalStateException("Posto sem planta.");
        });
        switch (tipo) {
            case RESIDENCIA -> obra.residencia();
            case SEDE -> obra.sede();
            case ARMAZEM -> obra.armazem();
            case LENHADOR -> obra.lenhador();
            default -> obra.oficina();
        }
        return List.copyOf(obra.lista);
    }

    /** Desenho em coordenadas da planta: lado cresce para a esquerda de quem sai, fundo cresce para dentro. */
    private final class Obra {
        final List<Peca> lista = new ArrayList<>();
        final String madeira;

        Obra(String madeira) { this.madeira = madeira; }

        void por(int lado, int altura, int fundo, Material material, String estado) {
            lista.add(new Peca(ponto(lado, altura, fundo), material, estado));
        }

        void pedra(int lado, int altura, int fundo) { por(lado, altura, fundo, Material.COBBLESTONE, ""); }

        void de(int lado, int altura, int fundo, String peca, String estado) {
            por(lado, altura, fundo, Material.valueOf(madeira + "_" + peca), estado);
        }

        void tabua(int lado, int altura, int fundo) { de(lado, altura, fundo, "PLANKS", ""); }
        void tora(int lado, int altura, int fundo) { de(lado, altura, fundo, "LOG", "axis=y"); }

        /** Grade que fecha a janela sem usar vidro. */
        void grade(int lado, int altura, int fundo) {
            boolean lateral = Math.abs(lado) == 2;
            de(lado, altura, fundo, "FENCE", lateral ? "north=true,south=true" : "east=true,west=true");
        }

        /** Uma fiada das paredes, do fundo para a frente, com vão de entrada opcional. */
        void fiada(int altura, int vaoDe, int vaoAte, String cantos, boolean emPedra, boolean janelas) {
            for (int fundo = 5; fundo >= 1; fundo--) {
                for (int lado = -2; lado <= 2; lado++) {
                    boolean frente = fundo == 1, canto = Math.abs(lado) == 2 && (frente || fundo == 5);
                    if (Math.abs(lado) != 2 && !frente && fundo != 5) continue;
                    if (frente && lado >= vaoDe && lado <= vaoAte) continue;
                    boolean janela = janelas && (Math.abs(lado) == 2 && fundo == 3 || lado == 0 && fundo == 5
                        || frente && lado == -1);
                    if (canto && cantos.equals("tora")) tora(lado, altura, fundo);
                    else if (janela) grade(lado, altura, fundo);
                    else if (emPedra) pedra(lado, altura, fundo);
                    else tabua(lado, altura, fundo);
                }
            }
        }

        /** Duas águas com beiral de um bloco, cumeeira da frente ao fundo e as empenas fechadas. */
        void duasAguas() {
            for (int fundo : new int[]{5, 1}) {
                for (int lado = -1; lado <= 1; lado++) tabua(lado, 3, fundo);
                tabua(0, 4, fundo);
            }
            for (int fundo = 6; fundo >= 0; fundo--) {
                for (int passo = 3; passo >= 1; passo--) {
                    de(-passo, 5 - passo, fundo, "STAIRS", "facing=east,half=bottom");
                    de(passo, 5 - passo, fundo, "STAIRS", "facing=west,half=bottom");
                }
                de(0, 5, fundo, "SLAB", "type=bottom");
            }
        }

        void residencia() {
            fiada(0, 1, 1, "pedra", true, false);
            fiada(1, 1, 1, "tora", false, true);
            // Vão livre sobre a porta. Um morador de raça alta não passa sob dois blocos.
            fiada(2, 1, 1, "tora", false, false);
            duasAguas();
            de(1, 0, 1, "DOOR", "facing=south,hinge=right");
        }

        /** Salão de pedra com arco aberto e varanda sobre o atril. */
        void sede() {
            fiada(0, -1, 1, "pedra", true, false);
            fiada(1, -1, 1, "pedra", true, true);
            fiada(2, -1, 1, "tora", false, false);
            for (int altura = 0; altura <= 2; altura++) for (int lado : new int[]{-2, 2}) tora(lado, altura, 0);
            duasAguas();
        }

        /** Galpão de frente larga, para os carregadores entrarem, com paredes fechadas. */
        void armazem() {
            fiada(0, -1, 1, "pedra", true, false);
            for (int altura = 1; altura <= 2; altura++) fiada(altura, -1, 1, "tora", false, false);
            duasAguas();
        }

        /** Telheiro aberto de uma água só, com lenha empilhada. */
        void lenhador() {
            for (int lado = -2; lado <= 2; lado++) pedra(lado, 0, 5);
            for (int lado : new int[]{-2, 2}) {
                for (int fundo = 4; fundo >= 2; fundo--) grade(lado, 0, fundo);
                pedra(lado, 0, 1);
                for (int altura = 1; altura <= 2; altura++) {
                    tora(lado, altura, 5);
                    tora(lado, altura, 1);
                }
                tora(lado, 3, 1);
            }
            for (int altura = 1; altura <= 2; altura++) for (int lado = -1; lado <= 1; lado++) tabua(lado, altura, 5);
            for (int lado = -1; lado <= 1; lado++) de(lado, 3, 1, "LOG", "axis=x");
            de(-1, 0, 4, "LOG", "axis=x");
            de(-1, 1, 4, "LOG", "axis=x");
            for (int fundo = 6; fundo >= 0; fundo--) {
                int altura = fundo == 6 ? 2 : fundo >= 2 ? 3 : 4;
                boolean topo = fundo == 6 || fundo == 2 || fundo == 3;
                for (int lado = -2; lado <= 2; lado++) de(lado, altura, fundo, "SLAB", topo ? "type=top" : "type=bottom");
            }
        }

        /** Oficina de meia parede, com bancada e claraboia. */
        void oficina() {
            fiada(0, -1, 1, "pedra", true, false);
            for (int lado : new int[]{-2, 2}) {
                for (int altura = 1; altura <= 2; altura++) {
                    tora(lado, altura, 5);
                    tora(lado, altura, 1);
                }
                for (int fundo = 4; fundo >= 2; fundo--) grade(lado, 1, fundo);
                for (int fundo = 4; fundo >= 2; fundo--) tabua(lado, 2, fundo);
            }
            for (int altura = 1; altura <= 2; altura++) for (int lado = -1; lado <= 1; lado++) tabua(lado, altura, 5);
            por(1, 0, 4, Material.CRAFTING_TABLE, "");
            for (int fundo = 6; fundo >= 0; fundo--) {
                for (int lado = -3; lado <= 3; lado++) {
                    boolean beiral = Math.abs(lado) == 3 || fundo == 0 || fundo == 6;
                    boolean claraboia = Math.abs(lado) <= 1 && fundo >= 2 && fundo <= 4;
                    if (beiral) de(lado, 3, fundo, "SLAB", "type=bottom");
                    else if (!claraboia) tabua(lado, 3, fundo);
                }
            }
            for (int fundo = 4; fundo >= 2; fundo--) for (int lado = -1; lado <= 1; lado++) de(lado, 4, fundo, "SLAB", "type=bottom");
        }
    }
}
