# A07 e A08: decoração

Cinquenta e duas peças para o ReinosMundo, todas com receita de sobrevivência.

| Coleção | Peças |
| --- | --- |
| Placas de estabelecimento | Taverna, padaria, biblioteca, estábulo, correio, botica, ferraria, mercado. Penduram embaixo de um bloco e têm os dois lados |
| Caixotes | Simples, reforçado, de maçãs, de peixes. Só enfeite, não guardam item |
| Bandeiras e brasões | As 20 raças. As 9 da A07 não mudaram; entraram 11 na A08 |

## Receitas

Só materiais do mundo comum. Qualquer madeira e qualquer lã servem. O que muda de uma peça para outra é o **sinal**, e é ele que faz a receita aparecer no livro.

| Peça | Bancada | Rende |
| --- | --- | --- |
| Placa | 1 corrente de ferro em cima, sinal no centro, 5 tábuas em volta e embaixo | 1 |
| Caixote | 5 tábuas em cruz, 4 gravetos nos cantos | 2 |
| Caixote reforçado | 5 tábuas em cruz, 4 pepitas de ferro nos cantos | 1 |
| Caixote de maçãs ou de peixes | 3 maçãs ou 3 peixes em cima, 5 tábuas em U | 1 |
| Bandeira | Lã, sinal, lã; embaixo, 2 gravetos | 1 |
| Brasão | Lã, sinal, lã; lã, tábua, lã; tábua | 1 |

| Placa | Sinal | Placa | Sinal |
| --- | --- | --- | --- |
| Taverna | Tigela | Correio | Pena |
| Padaria | Trigo | Botica | Frasco de vidro |
| Biblioteca | Livro | Ferraria | Barra de ferro |
| Estábulo | Couro | Mercado | Pepita de ouro |

| Raça | Sinal | Raça | Sinal |
| --- | --- | --- | --- |
| Humano | Pepita de ouro | Elfo Sombrio | Linha |
| Orc | Couro | Goblin | Pólvora |
| Elfo | Muda de carvalho | Meio-Gigante | Pedregulho |
| Anão | Carvão | Draconiano | Sílex |
| Tritão | Alga | Morto-Vivo | Farinha de osso |
| Vampiro | Redstone | Múmia | Areia |
| Kitsune | Carvão vegetal | Saci | Cana-de-açúcar |
| Fada | Açúcar | Anansi | Olho de aranha |
| Licantropo | Osso | Valhalla | Pena |
| Gnomo | Barra de cobre | Arbóreo | Tora de carvalho |

`/mundo itens moveis 2` mostra a segunda página para administrador.

Cada peça é um móvel comum do Mundo: colocar, girar e desmontar usam o código que já existe.

As placas de **profissão** são outra coleção e estão no PR dos marcadores.

## Arquivos

`arte/renaissance/A07/decoracao/gerar.py` faz modelos, texturas, `.bbmodel` e ícones de 16 × 16. `python scripts/decoracao_a07.py --aplicar` grava no catálogo e no pack. Só acrescenta, e o mesmo conteúdo gera os mesmos arquivos.

| Pack do Mundo | Antes | Depois |
| --- | --- | --- |
| Arquivos | 777 | 1.141 |
| Tamanho | 446.012 bytes | 659.461 bytes |
| SHA-1 | `cce15f831352f14ab613a1f4ab0893a4d4d8d48e` | `2e3cbd5b7596856a1e6ede6830e5e96c6f8fe005` |

**Na instalação, a `url` e o `sha1` do pack do Mundo também mudam.** Até aqui só os do Reinos mudavam.

Ao voltar para uma versão anterior, peça já colocada fica sem modelo até alguém desmontar. Mundo e itens continuam.

**Sem o pack do Mundo**, a peça aparece como o cubo roxo e preto, como já acontece com todo móvel do Mundo. O nome no inventário continua legível.

`previas/decoracao-orientacao.png` mostra as quatro orientações e o ícone nas escalas 1 a 4. O teste em Paper coloca as 52 peças, uma em cada direção, monta cada receita na bancada e confere de novo depois do reinício.

**Não verificado:** cliente Minecraft. A prancha em `arte/renaissance/A07/previas/decoracao.png` é renderização.
