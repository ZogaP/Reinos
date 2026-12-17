# Raças de REINOS — referência para implementação

Este diretório registra o design discutido com o jogador para **20 raças**.
A primeira publicação guardou as fichas para implementação posterior. A
rodada seguinte acrescentou apresentação antes das skins, perfis de combate
e evolução das habilidades existentes pela vila. Os novos kits completos
continuam como trabalho posterior.

- [Apresentação dos personagens e armas](REINOS-PERSONAGENS-E-ARMAS.pdf):
  nova edição, com 43 páginas, perfis, forças, fraquezas e tiers 1, 2 e 3.
- [Menu, progressão e validação](SELECAO-E-PROGRESSAO.md): mudanças no
  código, curva inicial e limitações desta entrega.
- [Fonte da apresentação](apresentacao.json): perfis e os 60 tiers explícitos.

- [Compêndio completo, editável](COMPENDIO.md): passivas, ativas, fraquezas, armas, progressão e arquitetura.
- [PDF das 20 raças](REINOS-20-RACAS.pdf): 26 páginas, índice clicável e uma ficha por raça.
- [Fichas em JSON](racas.json): os mesmos textos por raça; arquivo de referência, **não configuração executável** nem esquema final de balanceamento.

## Decisões e aprovação

As 20 raças escolhidas são Humano, Anão, Gnomo, Elfo, Elfo Sombrio, Goblin,
Orc, Gigante, Draconiano, Morto-vivo, Tritão, Licantropo, Fada, Vampiro, Múmia,
Saci, Aracnídeo de Anansi, Kitsune, Escolhidos de Valhalla e Arbóreo.

Os kits raciais foram discutidos e aprovados. As armas de Humano até
Licantropo e as **Presas Sanguinárias do Vampiro** foram aprovadas. As armas
de Fada, Múmia, Saci, Aracnídeo de Anansi, Kitsune, Escolhidos de Valhalla e
Arbóreo foram apresentadas na rodada final, sem confirmação individual
inequívoca registrada. Estão identificadas como propostas: não tratar o
pedido de publicar este material como aprovação adicional desses efeitos.

Correções finais do usuário têm prioridade sobre versões anteriores:

- **Gigante** substitui o nome visível Meio-Gigante; preservar dados que usem `MEIO_GIGANTE`.
- Gnomo passa a ter identidade telúrica, com camuflagem e percepção da terra.
- Elfo também recebe bônus de dano com arco.
- Licantropo e Fada têm vulnerabilidade a **ferro**, sem criar material de prata.
- Morto-vivo e Vampiro começam vulneráveis ao sol. Capacete comum apenas
  atrasa a ignição e reduz o dano solar pela metade; capuzes de proteção
  total são conquistados a partir da Vila, nunca dados no início.
- Múmia usa **Atadura do Sepulcro**, que leva a própria Múmia até o primeiro
  inimigo e o enraíza. A invocação de dois guardiões foi descartada.
- Afinidade Aquática no capacete do Tritão remove sua penalidade de
  mineração em terra; não elimina hidratação ou o limite de colocação.
- Saci precisa mostrar **uma única perna**, com modelo e animações reais.
  Uma skin com a perna pintada ou invisível não cumpre a exigência.
- O Florete Carmesim do Vampiro foi rejeitado. A arma é **Presas Sanguinárias**;
  seu roubo de vida substitui o racial ao morder, sem somar ambos.
- Armas são permanentes, inquebráveis e evoluem em três estágios,
  preservando identidade, progresso e encantamentos. São opcionais e
  independentes da classe. Os cinco estágios da base são outra progressão.

## Conferência do Git antes de implementar

Consulta desta publicação: `main` estava em `21fc636`, `claude/mundo` em
`58ffcb2`, `integracao/0.5.0` em `41aeca1` e `codex/aventura-0.5.0` em
`99bdea3`. São referências históricas desta conferência, não garantia de
que continuem sendo os últimos commits quando a implementação começar.

O checkout local de base possuía 13 raças, mas `claude/mundo` já possui
15, incluindo `VAMPIRO` e `MUMIA`. Também já existem armas raciais,
passivas de armas, exposição solar, hidratação e seleção exclusiva.
Comparar esses trabalhos; não recriar nem sobrescrever uma frente inteira.

Consultar primeiro `AGENTS.md`, `README.md`, `docs/INTEGRACAO.md` e as
mudanças atuais das branches. As alterações locais de arquitetura não
fazem parte deste commit e devem ser preservadas.

## Roteiro de implementação

1. **Inventário e compatibilidade.** Conferir `Raca`, persistência, seleção
   exclusiva, menus, corpos, skins e pack. Registrar diferenças entre o
   comportamento atual e as fichas. Preservar jogadores, reinos e escolhas
   antigas; tratar a mudança de nome de Gigante sem invalidar o enum salvo.
2. **Regras compartilhadas.** Definir composição de percentuais, recargas,
   prioridades de efeitos, combate válido, aliados e origem do dano. Impedir
   recursão e dupla aplicação em ondas, sangramentos, venenos e invocações.
   Usar dano real para roubo de vida; não permitir farm com aliados ou cópias.
3. **Quinze raças existentes.** Atualizar seus kits comparando `Racas`,
   `Exposicao`, `TritaoBlocos`, `Combate`, `Poderes` e `FormaMorcego` nas
   frentes que já os têm. Conciliar os sistemas solares e de hidratação,
   sem perder o trabalho publicado.
4. **Cinco novas raças.** Acrescentar Saci, Aracnídeo de Anansi, Kitsune,
   Escolhidos de Valhalla e Arbóreo, com enum, persistência, seleção,
   aparência e habilidades. Definir identificadores estáveis antes de
   salvar os primeiros jogadores. Protótipo visual do Saci é obrigatório.
5. **Armas permanentes.** Revisar `ArmasRaciais` e `PassivasArmas`, preservando
   encantamentos, identidade e estágio em evolução e recuperação. Não
   permitir que recuperar uma arma duplique o item ou resete a evolução.
   Fechar as sete propostas de arma ainda pendentes antes de implementar
   seus efeitos como definitivos.
6. **Interface e ativação.** Definir controles das ativas raciais sem
   conflitar com habilidades de classe, uso de itens ou seleção de arma.
   Mostrar vantagens, fraquezas e recargas de maneira clara.
7. **Verificação.** Compilar com a API Paper/Java do projeto; validar
   recargas, reinício, aliados, escudos, projéteis, linha de visão,
   cura, imunidades e recuperação. Testar modelos, animações e equilíbrio
   no cliente Minecraft. Testes que alterem o mundo usam servidor descartável.

## Decisões ainda abertas

- Custos, receitas e condições de evolução de cada arma; não assumir que os
  custos de um sistema antigo foram aprovados para este redesign.
- Atalhos de ativação, acumulação entre fontes diferentes e composição de
  bônus raciais, armas, classes e encantamentos.
- Alguns alcances e raios, intensidade exata de saltos/empurrões e a
  representação da peneira contra Saci.
- Interação da perfuração do arco élfico com escudos e função completa da
  marca do Leque das Chamas de Raposa no estágio II.
- Modelos e animações de uma perna, presas, morcego, ilusões e novas armas.
- Arquitetura das cinco raças novas. As culturas anteriores continuam
  sujeitas à revisão visual exigida no compêndio.

## Limites da entrega

**Não gerar ou instalar o JAR final enquanto a integração estiver pendente.**
Não modificar mundos reais para testar. Não confundir referência conceitual,
renderização técnica e captura real do Minecraft. Compilar ou passar testes
geométricos não prova qualidade visual nem equilíbrio do combate.

As decisões da conversa orientam este material. Os documentos de integração
registram instruções e pendências técnicas; não são uma aprovação automática
de propostas nem uma autorização para apagar alterações existentes.
