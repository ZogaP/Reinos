# Comércio com o rei NPC não conta para a missão

**Situação:** possível bug, visto no código em `71af3d0`. Não reproduzido em jogo.

`Menus.acaoDiplomacia` só registra o evento `mercado` quando a ação é exatamente `comprar` ou `vender`. Os botões enviam `comprar:madeira`, `vender:ferro` e assim por diante. A comparação nunca é verdadeira.

**Efeito:** comprar e vender nesse menu não avança "A primeira negociação" nem a atividade de mercado. O comando de venda do estoque e a caravana registram normalmente.

**Reproduzir:** jogador sem a missão, vender 1 ferro ao rei NPC, conferir `/missoes`.

**Sugestão:** trocar `equals` por `startsWith("comprar:")` e `startsWith("vender:")`, com teste. A entrega de missão usa `missao` e não é afetada.
