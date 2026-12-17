package br.reinos.modelo;

import java.util.Arrays;
import java.util.List;

/** Estilo de jogo da raça, independente da classe e do equipamento escolhido. */
public enum PerfilRacial {
    HUMANO("Humano", Papel.VERSATIL, "Combatente versátil", "Liderança e sobrevivência"),
    ANAO("Anão", Papel.TANQUE, "Tanque", "Combate pesado"),
    GNOMO("Gnomo", Papel.MAGO, "Mago de emboscada", "Controle e camuflagem"),
    ELFO("Elfo", Papel.ATIRADOR, "Atirador", "Mobilidade"),
    ELFO_SOMBRIO("Elfo Sombrio", Papel.ASSASSINO, "Assassino", "Veneno e enfraquecimento"),
    GOBLIN("Goblin", Papel.ASSASSINO, "Assassino", "Fuga e ataques pelas costas"),
    ORC("Orc", Papel.LUTADOR, "Lutador", "Fúria e abates em sequência"),
    MEIO_GIGANTE("Gigante", Papel.TANQUE, "Tanque", "Alcance e impacto"),
    DRACONIANO("Draconiano", Papel.LUTADOR, "Lutador resistente", "Pressão com fogo"),
    MORTO_VIVO("Morto-vivo", Papel.TANQUE, "Tanque de sustentação", "Regeneração e sobrevivência"),
    TRITAO("Tritão", Papel.LUTADOR, "Duelista aquático", "Domínio submerso"),
    LICANTROPO("Licantropo", Papel.LUTADOR, "Caçador", "Perseguição e combate próximo"),
    FADA("Fada", Papel.SUPORTE, "Suporte", "Cura e evasão"),
    VAMPIRO("Vampiro", Papel.LUTADOR, "Duelista de sustentação", "Roubo de vida"),
    MUMIA("Múmia", Papel.TANQUE, "Tanque de iniciação", "Imobilização e maldições"),
    SACI("Saci", Papel.ESCARAMUCADOR, "Escaramuçador", "Mobilidade e perturbação"),
    ANANSI("Aracnídeo de Anansi", Papel.CONTROLADOR, "Controlador", "Armadilhas e emboscadas"),
    KITSUNE("Kitsune", Papel.MAGO, "Mago de ilusões", "Engano e reposicionamento"),
    VALHALLA("Escolhidos de Valhalla", Papel.TANQUE, "Tanque de suporte", "Proteção de aliados"),
    ARBOREO("Arbóreo", Papel.TANQUE, "Tanque de controle", "Escudos e cura");

    public final String nome;
    public final Papel papel;
    public final String estilo;
    public final String destaque;

    PerfilRacial(String nome, Papel papel, String estilo, String destaque) {
        this.nome = nome;
        this.papel = papel;
        this.estilo = estilo;
        this.destaque = destaque;
    }

    public static PerfilRacial de(String chave) {
        // Compatibilidade com o nome legado e possíveis aliases na integração.
        return switch (chave) {
            case "GIGANTE" -> MEIO_GIGANTE;
            case "ARACNIDEO_ANANSI", "ARACNIDEO_DE_ANANSI" -> ANANSI;
            case "ESCOLHIDO_VALHALLA", "ESCOLHIDOS_VALHALLA" -> VALHALLA;
            default -> Arrays.stream(values()).filter(p -> p.name().equals(chave)).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Raça sem perfil: " + chave));
        };
    }

    public static List<String> quebrar(String texto, int largura) {
        if (largura < 1) throw new IllegalArgumentException("Largura precisa ser positiva");
        java.util.ArrayList<String> linhas = new java.util.ArrayList<>();
        StringBuilder linha = new StringBuilder();
        for (String palavra : texto.trim().split("\\s+")) {
            if (!linha.isEmpty() && linha.length() + 1 + palavra.length() > largura) {
                linhas.add(linha.toString());
                linha.setLength(0);
            }
            if (!linha.isEmpty()) linha.append(' ');
            linha.append(palavra);
        }
        if (!linha.isEmpty()) linhas.add(linha.toString());
        return List.copyOf(linhas);
    }

    public enum Papel {
        VERSATIL("Versáteis"), TANQUE("Tanques"), LUTADOR("Lutadores"),
        ASSASSINO("Assassinos"), ATIRADOR("Atiradores"), MAGO("Magos"),
        SUPORTE("Suportes"), CONTROLADOR("Controladores"), ESCARAMUCADOR("Escaramuçadores");

        public final String nome;
        Papel(String nome) { this.nome = nome; }
    }
}
