# A07: auditoria e pilotos de cidadãos e sons

28/12/2026. Base `2a076bc`. Os marcadores de construção estão em outro PR. Nada daqui entra no pack ou no servidor.

## Os dois packs

| Item | Reinos | Mundo |
| --- | --- | --- |
| Arquivos | 3.226 | 777 |
| Tamanho | 3,53 MB | 446 KB |
| Referência a modelo ou textura que não existe | nenhuma | nenhuma |
| Sons próprios | nenhum | nenhum |

O pack do Reinos traz: 48 peças de `/visual`, 60 armas raciais, 45 ícones de interface, 20 pets, 20 ícones de raça, 15 acessórios, 236 skins e 1.120 roupas de ofício.

Pontos encontrados:

1. **Cópia do Mundo dentro do Reinos.** 655 arquivos aparecem nos dois packs, e 89 estão diferentes (a cópia é mais antiga). O pack do Mundo entra por cima, então o jogador vê a versão certa. O custo é de uns 230 KB. Retirar a cópia só depois de testar um jogador que recuse o pack do Mundo.
2. **Marcadores da A01** quase iguais entre si por fora. Refeitos na A07.
3. **Frasco e balde de sangue** usam a mesma textura.
4. Nenhum identificador antigo precisa mudar.

## Cidadãos: skin individual funciona

O corpo do cidadão é um `Mannequin`, e o plugin já escolhe a textura pelo pack (`Corpos.perfilTextura`). Não precisa de assinatura da Mojang nem de trocar o sistema de NPCs. Só a skin que o **jogador** veste depende de assinatura.

| Parte | Situação |
| --- | --- |
| Raça, rosto e cabelo | 20 raças, homem e mulher, 4 variações. Coerentes entre si, sem motivo para refazer |
| Comum, lenhador, fazendeiro, minerador, caçador, ferreiro, coletor, mercador | No jogo |
| Guarda | No jogo, com farda e escudo por raça |
| Construtor, armazenista | Roupa e chapéu prontos desde a A02 e a A03. O ofício não existe no código |
| Pescador | **Roupa nova na A07.** O ofício não existe no código |
| Experiência | Não existe no código. **Insígnias novas na A07** |

### Quanto custa cada caminho

| Caminho | Arquivos | Peso | Limite |
| --- | --- | --- | --- |
| Roupa pintada sobre a skin (atual) | 160 por ofício | cerca de 190 KB | Multiplica por raça. Três graduações em sete ofícios somariam 3.360 arquivos e 4 MB |
| Insígnia como camada de equipamento (A07) | 3 no total | menos de 1 KB | Fica um pixel afastada do corpo. Não serve ao guarda, que já usa peitoral |
| Modelo montado com `ItemDisplay` | 6 ou mais entidades por cidadão | alto | Pesado no servidor e no cliente. Não recomendo |

Recomendação: ofício pela skin, graduação pela camada. Nenhum dos dois cria entidade nova.

Prova de conceito: `arte/renaissance/A07/cidadaos`, com prévia em `arte/renaissance/A07/previas/cidadaos.png`. A forma muda junto com a cor: uma faixa, duas faixas, duas faixas com gola.

## Interfaces

| Tela | Situação |
| --- | --- |
| Construções, detalhe e melhorias | No jogo, só consulta, desligadas (`interface.painel-huts`) |
| Painel, cidadãos, estoque, raças e classes, árvore, diplomacia, economia, histórico, permissões | Prancha da A06 |
| Residências, confirmação de ação sem volta | **Prancha nova na A07** (12 e 13) |

Próxima a programar: a confirmação. Resolve a [guerra sem confirmação](bugs/A06-1-guerra-sem-confirmacao.md) e vale para todas as outras telas.

## Sons

Hoje só tocam sons do Minecraft. O [PR #44](https://github.com/ZogaP/Reinos/pull/44) também usa só sons do jogo, em quatro poderes, e ninguém os ouviu ainda. Não há conflito com as amostras daqui.

| Amostra | Uso | Duração |
| --- | --- | --- |
| `registro.ogg` | Construção registrada | 0,5 s |
| `melhoria.ogg` | Melhoria concluída | 1,8 s |
| `interface.ogg` | Clique em botão | 0,1 s |
| `trabalho.ogg` | Cidadão trabalhando | 0,2 s |
| `alerta.ogg` | Aviso ao soberano | 1,1 s |

Sintetizadas por `arte/renaissance/A07/sons/gerar.py`, sem gravação de terceiros. **Falta alguém ouvir.** Só depois do OK de Felipe entram em `sounds.json`. O som de trabalho precisa de intervalo mínimo e alcance curto, senão cansa.

## Bedrock

Pelo Geyser, o pack Java não vai para o jogador de Bedrock. Itens com `item_model`, `Mannequin` e `ItemDisplay` precisam de conversão e teste próprios. Nada foi testado. O jogo continua utilizável porque atril, baús e menus são do Minecraft.

## Próximas coleções

1. Tela de confirmação programada.
2. Insígnias, quando Miguel tiver experiência por cidadão.
3. Pescador e construtor, quando os ofícios existirem.
4. Sons aprovados.
