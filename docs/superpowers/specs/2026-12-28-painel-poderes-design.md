# Painel de poderes ao lado da barra de itens

Aprovado por Felipe em 28/12/2026: arranjo **B, em fila**, entre as prévias A (bloco) e B (fila).

**Por quê:** ver num relance qual poder está pronto e quanto falta para os outros, sem mod no cliente. Referência de estilo: painel do Iron's Spells (ícone pintado preenchendo o quadrado, moldura cinza). Todos os ícones são desenhados do zero.

## O que o jogador vê

- Quatro quadrados colados à direita da barra de itens: poder da raça e as três habilidades da classe, com a tecla em cima (clique esquerdo, clique direito, F, Q, sempre agachado). Canhotos veem à esquerda, porque a mão secundária deles ocupa a direita.
- Pronto: colorido, moldura clara. Recarregando: escuro, com os segundos em cima e uma sombra que diminui.
- Aparece com arma na mão, em combate ou enquanto algo recarrega. `/reino poderes` liga e desliga.
- Humano aparece como passivo, sem tecla. Armas ficam fora.

## Abordagens consideradas

1. **Action bar com fonte própria (escolhida):** único texto preso à barra de itens. Exige juntar os avisos que já usam essa linha.
2. Placar lateral: já tem 9 linhas e fica longe do olhar na luta.
3. Barra de chefe: preso ao topo da tela.

## Limites aceitos

- As teclas desenhadas são as padrão: o servidor não conhece as do jogador, e `Component.keybind` tem largura desconhecida e desalinharia os ícones. `/reino poderes` mostra as teclas reais em texto.
- A posição foi medida no cliente 26.3 (texto em `altura - 72`, centralizado). Interface com menos de 338 px de largura corta parte do último ícone; em 16:9 a menor largura é 426 px.
- Indicador de ataque configurado como "barra de itens" ocupa o mesmo espaço.
- Avisos do próprio Minecraft (cama, limite de altura) somem em até 1,5 s, quando o painel é reenviado.

## Etapas

1. Draconiano + Guerreiro. Outras combinações não mostram o painel enquanto faltar ícone. (feita, visual aprovado em 28/12/2026)
2. Depois do OK de Felipe: demais raças e classes.
3. Partículas e sons.
