package br.reinos.modelo;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public enum PerfilRacial {
   HUMANO("Humano", PerfilRacial.Papel.VERSATIL, "Combatente versátil", "Liderança e sobrevivência"),
   ANAO("Anão", PerfilRacial.Papel.TANQUE, "Tanque", "Combate pesado"),
   GNOMO("Gnomo", PerfilRacial.Papel.MAGO, "Mago de emboscada", "Controle e camuflagem"),
   ELFO("Elfo", PerfilRacial.Papel.ATIRADOR, "Atirador", "Mobilidade"),
   ELFO_SOMBRIO("Elfo Sombrio", PerfilRacial.Papel.ASSASSINO, "Assassino", "Veneno e enfraquecimento"),
   GOBLIN("Goblin", PerfilRacial.Papel.ASSASSINO, "Assassino", "Fuga e ataques pelas costas"),
   ORC("Orc", PerfilRacial.Papel.LUTADOR, "Lutador", "Fúria e abates em sequência"),
   MEIO_GIGANTE("Gigante", PerfilRacial.Papel.TANQUE, "Tanque", "Alcance e impacto"),
   DRACONIANO("Draconiano", PerfilRacial.Papel.LUTADOR, "Lutador resistente", "Pressão com fogo"),
   MORTO_VIVO("Morto-vivo", PerfilRacial.Papel.TANQUE, "Tanque de sustentação", "Regeneração e sobrevivência"),
   TRITAO("Tritão", PerfilRacial.Papel.LUTADOR, "Duelista aquático", "Domínio submerso"),
   LICANTROPO("Licantropo", PerfilRacial.Papel.LUTADOR, "Caçador", "Perseguição e combate próximo"),
   FADA("Fada", PerfilRacial.Papel.SUPORTE, "Suporte", "Cura e evasão"),
   VAMPIRO("Vampiro", PerfilRacial.Papel.LUTADOR, "Duelista de sustentação", "Roubo de vida"),
   MUMIA("Múmia", PerfilRacial.Papel.TANQUE, "Tanque de iniciação", "Imobilização e maldições"),
   SACI("Saci", PerfilRacial.Papel.ESCARAMUCADOR, "Escaramuçador", "Mobilidade e perturbação"),
   ANANSI("Aracnídeo de Anansi", PerfilRacial.Papel.CONTROLADOR, "Controlador", "Armadilhas e emboscadas"),
   KITSUNE("Kitsune", PerfilRacial.Papel.MAGO, "Mago de ilusões", "Engano e reposicionamento"),
   VALHALLA("Escolhidos de Valhalla", PerfilRacial.Papel.TANQUE, "Tanque de suporte", "Proteção de aliados"),
   ARBOREO("Arbóreo", PerfilRacial.Papel.TANQUE, "Tanque de controle", "Escudos e cura");

   public final String nome;
   public final PerfilRacial.Papel papel;
   public final String estilo;
   public final String destaque;

   private PerfilRacial(String nome, PerfilRacial.Papel papel, String estilo, String destaque) {
      this.nome = nome;
      this.papel = papel;
      this.estilo = estilo;
      this.destaque = destaque;
   }

   public static PerfilRacial de(String chave) {
      return switch (chave) {
         case "GIGANTE" -> MEIO_GIGANTE;
         case "ARACNIDEO_ANANSI", "ARACNIDEO_DE_ANANSI" -> ANANSI;
         case "ESCOLHIDO_VALHALLA", "ESCOLHIDOS_VALHALLA" -> VALHALLA;
         default -> (PerfilRacial)Arrays.stream(values())
            .filter(p -> p.name().equals(chave))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Raça sem perfil: " + chave));
      };
   }

   public static List<String> quebrar(String texto, int largura) {
      if (largura < 1) {
         throw new IllegalArgumentException("Largura precisa ser positiva");
      } else {
         ArrayList<String> linhas = new ArrayList<>();
         StringBuilder linha = new StringBuilder();

         for (String palavra : texto.trim().split("\\s+")) {
            if (!linha.isEmpty() && linha.length() + 1 + palavra.length() > largura) {
               linhas.add(linha.toString());
               linha.setLength(0);
            }

            if (!linha.isEmpty()) {
               linha.append(' ');
            }

            linha.append(palavra);
         }

         if (!linha.isEmpty()) {
            linhas.add(linha.toString());
         }

         return List.copyOf(linhas);
      }
   }

   public static enum Papel {
      VERSATIL("Versáteis"),
      TANQUE("Tanques"),
      LUTADOR("Lutadores"),
      ASSASSINO("Assassinos"),
      ATIRADOR("Atiradores"),
      MAGO("Magos"),
      SUPORTE("Suportes"),
      CONTROLADOR("Controladores"),
      ESCARAMUCADOR("Escaramuçadores");

      public final String nome;

      private Papel(String nome) {
         this.nome = nome;
      }
   }
}
