# Depositar e retirar multiplica madeira e comida

**Situação:** confirmado em Paper 26.3 build 273 pela sonda `painel-huts`, sobre `71af3d0`. Já existia antes da A06.

`Regras.categoria` conta tora e tábua como 1 madeira, e trigo como 1 comida. A retirada devolve sempre tora e pão.

| Entrada | Saída | Ganho |
| --- | --- | --- |
| 4 tábuas (feitas de 1 tora) | 4 toras | 4 vezes |
| 3 trigos (receita de 1 pão) | 3 pães | 3 vezes |

**Reproduzir:** com 4 tábuas no inventário, `/reino depositar` e depois `/reino retirar madeira 4`. O ciclo pode ser repetido sem limite.

**Efeito:** madeira infinita, que paga melhorias de Hut e pode ser vendida.

**Opções:** aceitar só o item que a retirada devolve, ou dar peso por item (tábua vale 1/4). A segunda muda saldos e custos que usam a mesma conta. A decisão é de Felipe e Miguel, porque `EstoqueBau` e os custos dependem dela.

**Menor, no mesmo comando:** `/reino retirar madeira abc` lança `NumberFormatException` em vez de avisar o jogador.
