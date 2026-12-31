package br.reinos.regras;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.ShadowColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;

/**
 * Monta a linha acima da barra de itens com o aviso no centro e o painel de poderes preso ao lado da barra.
 * O cliente centraliza a linha inteira, então o painel sempre volta ao ponto de partida: a largura total é só a do aviso.
 */
public final class LinhaPainel {
   public static final Key FONTE = Key.key("reinos", "poderes");
   /** Da metade da tela até a ponta da barra de itens, mais uma folga. */
   static final int LADO = 91 + 4;
   private static final int PASSO = 18;
   private static final int QUADRO = 20;
   private static final int NAO_MEDIDO = 6;
   private static final TextColor ICONE_RECARREGANDO = TextColor.color(0x9E9E9E);
   private static final Map<Integer, Integer> LARGURAS = carregarLarguras();

   /** Um quadrado do painel: segundos 0 significa pronto; tecla negativa significa passivo. */
   public record Poder(char icone, int tecla, int segundos, int sombra) {
      /** Pode ser usado agora, mesmo com a recarga correndo. */
      public Poder pronto() {
         return new Poder(this.icone, this.tecla, 0, 0);
      }
   }

   private LinhaPainel() {
   }

   private static Map<Integer, Integer> carregarLarguras() {
      Map<Integer, Integer> m = new HashMap<>();

      try (InputStream in = LinhaPainel.class.getResourceAsStream("/larguras_fonte.txt")) {
         BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));

         for (String l; (l = r.readLine()) != null; ) {
            if (!l.startsWith("#") && l.contains("=")) {
               int largura = Integer.parseInt(l.substring(0, l.indexOf('=')));

               for (String faixa : l.substring(l.indexOf('=') + 1).split(",")) {
                  String[] pontas = faixa.split("-");
                  int fim = Integer.parseInt(pontas[pontas.length - 1], 16);

                  for (int c = Integer.parseInt(pontas[0], 16); c <= fim; c++) {
                     m.put(c, largura);
                  }
               }
            }
         }
      } catch (IOException e) {
         throw new IllegalStateException("larguras_fonte.txt ilegível", e);
      }

      return m;
   }

   /** Largura do texto na fonte padrão do jogo, em pixels de interface. */
   public static int largura(Component c) {
      return largura(c, false);
   }

   private static int largura(Component c, boolean negritoDeCima) {
      TextDecoration.State estado = c.decoration(TextDecoration.BOLD);
      boolean negrito = estado == TextDecoration.State.NOT_SET ? negritoDeCima : estado == TextDecoration.State.TRUE;
      int soma = 0;
      if (c instanceof TextComponent t) {
         soma = t.content().codePoints().map(p -> LARGURAS.getOrDefault(p, NAO_MEDIDO) + (negrito ? 1 : 0)).sum();
      }

      for (Component filho : c.children()) {
         soma += largura(filho, negrito);
      }

      return soma;
   }

   /** Caracteres da fonte do painel que andam `px` pixels para a direita (ou para a esquerda, se negativo). */
   public static String espaco(int px) {
      StringBuilder s = new StringBuilder();
      int base = px < 0 ? 0xF810 : 0xF800;
      int resto = Math.min(Math.abs(px), 1023);

      for (int bit = 9; bit >= 0; bit--) {
         if ((resto & 1 << bit) != 0) {
            s.append((char)(base + bit));
         }
      }

      return s.toString();
   }

   public static int larguraPainel(int poderes) {
      return poderes == 0 ? 0 : (poderes - 1) * PASSO + QUADRO;
   }

   /** Desenha os quadrados da esquerda para a direita e devolve o cursor ao começo do painel. */
   static Component desenhar(List<Poder> poderes) {
      List<Component> partes = new ArrayList<>();
      int x = 0;

      for (Poder o : poderes) {
         boolean pronto = o.segundos() <= 0;
         partes.add(peca(pronto ? "\ue000" : "\ue001", QUADRO + 1, 0));
         partes.add(peca(String.valueOf(o.icone()), 17, 2).color(pronto ? NamedTextColor.WHITE : ICONE_RECARREGANDO));
         if (!pronto) {
            partes.add(peca(String.valueOf((char)(0xE010 + Math.max(0, Math.min(7, o.sombra())))), 17, 2));
            String n = String.valueOf(Math.min(999, o.segundos()));
            StringBuilder digitos = new StringBuilder();
            n.chars().forEach(d -> digitos.append((char)(0xE020 + d - '0')));
            int largura = n.length() * 6 - 1;
            partes.add(peca(digitos.toString(), largura + 1, 2 + (16 - largura) / 2).shadowColor(ShadowColor.shadowColor(0xFF141414)));
         }

         if (o.tecla() >= 0) {
            partes.add(peca(String.valueOf((char)(0xE030 + o.tecla())), 8, 6));
         }

         partes.add(Component.text(espaco(PASSO)));
         x += PASSO;
      }

      partes.add(Component.text(espaco(-x)));
      return Component.text().font(FONTE).color(NamedTextColor.WHITE).shadowColor(ShadowColor.none())
         .decoration(TextDecoration.BOLD, false).append(partes).build();
   }

   /** Desenha um glifo `x` pixels à frente e volta ao ponto de partida. */
   private static Component peca(String glifo, int avanco, int x) {
      return Component.text(espaco(x) + glifo + espaco(-avanco - x));
   }

   /** Aviso centralizado + painel ao lado da barra. Sem poderes, devolve o próprio aviso. */
   public static Component montar(Component aviso, List<Poder> poderes, boolean canhoto) {
      if (poderes.isEmpty()) {
         return aviso;
      }

      int m = largura(aviso);
      // o cliente começa a desenhar em -(m / 2); depois do aviso o cursor está em m - m / 2
      int ida = (canhoto ? -LADO - larguraPainel(poderes.size()) : LADO) - (m - m / 2);
      return Component.textOfChildren(
         aviso, Component.text(espaco(ida)).font(FONTE), desenhar(poderes), Component.text(espaco(-ida)).font(FONTE)
      );
   }
}
