# A08: brasão e cores de cada reino

Proposta com piloto funcionando. Desligado por padrão em `interface.brasao-reino`.

## Como funciona

1. O soberano abre `/reino brasao` e escolhe um símbolo, a cor do pano e a cor do detalhe.
2. A tela mostra como vai ficar. Só o botão "Guardar brasão" grava.
3. Qualquer membro copia o brasão para um estandarte do jogo. Gasta um estandarte liso da cor do pano e um corante da cor do detalhe.

| Regra | Motivo |
| --- | --- |
| 20 símbolos, um por raça, abertos a todos | O reino não fica preso à raça do soberano |
| 16 cores do Minecraft | A mesma escolha vale no pack e no estandarte comum |
| Quem não escolheu usa símbolo e cores da raça | Todo reino já começa com identidade |
| Pano e detalhe diferentes | Senão o símbolo some |
| Aviso de pouco contraste | Ajuda quem não distingue bem as cores. Não impede |
| Dois reinos não guardam o mesmo brasão | Evita confusão em guerra |

São 4.800 combinações com 22 texturas pequenas: o jogo pinta o desenho cinza com as cores escolhidas.

![Brasões](../arte/renaissance/A08/brasoes/previa.png)
_Montagem com a arte do pack, não é captura do Minecraft._

## Com e sem o pack

| | Com o pack | Sem o pack |
| --- | --- | --- |
| Menu | Escudo com o símbolo desenhado | Estandarte com padrões do jogo |
| Estandarte no mundo | Estandarte com padrões do jogo | Igual |

O estandarte usa só padrões do Minecraft, então todos veem a mesma coisa. Cada símbolo tem um desenho diferente, mas aproximado: não existe padrão de dragão no jogo.

## Onde fica guardado

`plugins/Reinos/brasoes.yml`, uma linha por reino, por exemplo `dragao;RED;BLUE`. Não toca nos dados do reino. Linha ilegível volta às cores da raça, com aviso no log. Reino apagado libera o brasão.

## Próximos usos, para decidir

1. Cor do reino nas flâmulas dos marcadores de construção.
2. Brasão no topo do painel de construções e na diplomacia.
3. Faixa da guarda na cor do pano.
4. Cobrar coroas para trocar, ou limitar a uma troca por semana.

**Teste:** cenário `brasoes` em Paper, com jogador sintético e reinício. **Não verificado:** cliente Minecraft.
