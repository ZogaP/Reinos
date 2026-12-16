# Visual das raças: acessórios que faltavam e skins de múmia e vampiro

Branch `claude/visual-felipe`, a partir de `claude/mundo` (86d5bd7).

## Por quê

Cinco raças apareciam sem nada 3D na cabeça e múmia e vampiro usavam a skin do morto-vivo, então três raças
diferentes ficavam iguais no jogo.

## O que entra

- Acessórios 3D (item de cabeça, mesmo formato dos outros): barba com tranças do anão, faixa de couro com pedras e
  coque do meio-gigante, flecha atravessada com musgo do morto-vivo, faixas soltas da múmia, gola alta do vampiro.
- Humano continua sem acessório, de propósito: é a raça "sem nada extremo".
- Quem já era dessas raças recebe o acessório uma vez ao entrar; quem jogar fora não recebe de novo.
- Múmia e vampiro: 4 variantes por sexo, rei e ícone próprios no pack. Cidadãos usam já.
  Jogadores continuam com a skin do morto-vivo até as skins serem assinadas (`arte/skins/LEIA.md`).

## Abordagens consideradas

- Gerar os modelos e skins por script (escolhida): dá para refazer, ajustar cor e revisar no Git.
- Desenhar à mão no Blockbench: resultado mais fino, mas sem histórico legível e mais lento de ajustar.
- Assinar as skins daqui: impossível sem conta e acesso ao MineSkin; fica como passo manual documentado.

## Limites

- Prévias foram renderizadas fora do jogo. Escala, posição na cabeça e cores precisam ser vistas no cliente 26.3.
- A barba vale para anões dos dois sexos (o acessório é por raça). Se não quiserem, dá para separar por sexo depois.
