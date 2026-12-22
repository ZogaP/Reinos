package br.reinos.modelo;

public enum Raca {
   HUMANO("Humano", "Humana", 1.0, 0, 0.0, 0, 0.0, 1, null, "Equilibrado; reino evolui mais barato; diplomacia mais fácil.", "Nada extremo."),
   ANAO("Anão", "Anã", 0.7, 2, -0.05, 0, 0.3, 1, "barba_anao", "Minera mais rápido; resiste a fogo e lava.", "Mais lento."),
   GNOMO(
      "Gnomo",
      "Gnoma",
      0.75,
      -4,
      0.05,
      0,
      0.0,
      2,
      "touca_gnomo",
      "Corpo compacto: passa em vãos de 1,5 bloco, cai melhor e é difícil de acertar; Olho de Joalheiro: acha pepitas e gemas ao cavar.",
      "Pouca vida (8 corações) e alcance corpo a corpo menor."
   ),
   ELFO("Elfo", "Elfa", 1.05, -2, 0.08, 0, 0.0, 1, "orelhas_elfo", "Rápido, pula alto, enxerga no escuro.", "Menos vida."),
   ELFO_SOMBRIO(
      "Elfo Sombrio",
      "Elfa Sombria",
      1.0,
      0,
      0.0,
      0,
      0.0,
      2,
      "orelhas_elfo_sombrio",
      "Invisível no escuro; mais forte à noite.",
      "Ofuscado pelo sol (fica fraco, lento e sem vista)."
   ),
   GOBLIN("Goblin", "Goblin", 0.55, -6, 0.05, 0, 0.0, 1, "orelhas_goblin", "Passa em buracos de 1 bloco; rouba mais em invasões.", "Muito pouca vida."),
   ORC("Orc", "Orc", 1.2, 6, -0.06, 1, 0.0, 1, "presas_orc", "Muita força e vida.", "Lento."),
   MEIO_GIGANTE(
      "Meio-gigante", "Meio-gigante", 1.5, 10, -0.08, 2, 0.0, 2, "faixa_meio_gigante", "Derruba muralhas, muita vida.", "Alvo fácil; não cabe em porta comum."
   ),
   DRACONIANO("Draconiano", "Draconiana", 1.15, 2, 0.0, 0, 0.0, 2, "chifres_draconiano", "Imune a fogo.", "Sofre na água."),
   MORTO_VIVO("Morto-vivo", "Morta-viva", 1.0, 0, 0.0, 0, 0.0, 2, "flecha_morto_vivo", "Não se afoga; não passa fome.", "Queima no sol; capacete só atrasa."),
   TRITAO(
      "Tritão",
      "Tritã",
      1.0,
      0,
      0.0,
      0,
      0.0,
      2,
      "barbatanas_tritao",
      "Respira e nada rápido na água; embaixo d'água quebra e coloca blocos como em terra.",
      "Seca longe da água (barra de hidratação); fora d'água é lento com blocos."
   ),
   LICANTROPO(
      "Licantropo", "Licantropa", 1.0, 0, 0.0, 0, 0.0, 2, "orelhas_licantropo", "À noite vira fera: maior, rápido e forte.", "Forma de fera só à noite."
   ),
   FADA("Fada", "Fada", 0.4, -10, 0.1, 0, 0.0, 2, "halo_fada", "Voa livremente (pular 2x) e cai devagar.", "Vida mínima."),
   MUMIA("Múmia", "Múmia", 1.0, 0, 0.0, 0, 0.0, 2, "faixas_mumia", "Corpo preservado; faixas prendem um inimigo.", "Vulnerável ao fogo."),
   VAMPIRO(
      "Vampiro",
      "Vampira",
      1.0,
      0,
      0.0,
      0,
      0.0,
      2,
      "gola_vampiro",
      "Visão noturna; morcego à noite (pular 2x); mordida vampírica.",
      "Queima no sol; capacete só atrasa."
   ),
   SACI("Saci", "Saci", 0.85, -2, 0.12, 0, 0.0, 2, null, "Escaramuçador veloz: mobilidade alta, pulo ágil e perturbação em combate.", "Menos vida base."),
   ANANSI(
      "Aracnídeo de Anansi",
      "Aracnídea de Anansi",
      0.95,
      0,
      0.06,
      0,
      0.0,
      2,
      null,
      "Controlador: emboscadas, visão noturna e domínio de terrenos fechados.",
      "Menos resistência em combate aberto."
   ),
   KITSUNE("Kitsune", "Kitsune", 0.95, -2, 0.08, 0, 0.0, 2, null, "Mago de ilusões: ágil, furtivo e especialista em reposicionamento.", "Menos vida base."),
   VALHALLA(
      "Escolhido de Valhalla",
      "Escolhida de Valhalla",
      1.1,
      4,
      0.0,
      1,
      0.0,
      2,
      null,
      "Tanque de suporte: alta resistência e presença de linha de frente.",
      "Alvo maior em combate."
   ),
   ARBOREO(
      "Arbóreo",
      "Arbórea",
      1.25,
      6,
      -0.05,
      0,
      0.0,
      2,
      null,
      "Tanque de controle: muita vida, regeneração natural e firmeza.",
      "Mais lento e vulnerável ao fogo."
   );

   public final String masculino;
   public final String feminino;
   public final double escala;
   public final double velocidade;
   public final double quebra;
   public final int vidaExtra;
   public final int danoExtra;
   public final int fase;
   public final String acessorio;
   public final String vantagem;
   public final String desvantagem;

   private Raca(
      String m,
      String f,
      double escala,
      int vidaExtra,
      double velocidade,
      int danoExtra,
      double quebra,
      int fase,
      String acessorio,
      String vantagem,
      String desvantagem
   ) {
      this.masculino = m;
      this.feminino = f;
      this.escala = escala;
      this.vidaExtra = vidaExtra;
      this.velocidade = velocidade;
      this.danoExtra = danoExtra;
      this.quebra = quebra;
      this.fase = fase;
      this.acessorio = acessorio;
      this.vantagem = vantagem;
      this.desvantagem = desvantagem;
   }

   public String nome(char sexo) {
      return sexo == 'F' ? this.feminino : this.masculino;
   }

   public boolean queimaNoSol() {
      return this == VAMPIRO || this == MORTO_VIVO;
   }

   public boolean sofreComSol() {
      return this.queimaNoSol() || this == ELFO_SOMBRIO;
   }

   public String chave() {
      return this.name().toLowerCase();
   }
}
