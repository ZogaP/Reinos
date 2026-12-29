# Construções pelo atril

O [PR #37](https://github.com/ZogaP/Reinos/pull/37) continua o #12 e usa a cobrança do [PR #35](https://github.com/ZogaP/Reinos/pull/35). Este guia descreve a branch de teste.

## Começar sem comandos

1. Como soberano, coloque um atril sem livro no seu território. Clique nele com a mão principal vazia.
2. Escolha sede, residência, lenhador, estoque e armazém ou construtor. No estoque, escolha **Usar um baú** para definir o depósito principal ou **Criar armazém** para registrar uma sala.
3. Confira a sugestão de 9 × 9 blocos ou 21 × 21 no bosque. A luneta mostra o contorno privado durante oito segundos, na altura do atril. Volte ao mesmo atril em até um minuto. Para personalizar, escolha a pá e clique em dois cantos opostos do chão com a mão vazia. Agache para cancelar.
4. A marcação inclui o piso inferior até 15 blocos acima do piso mais alto. Inclua o atril. A área máxima é 64 × 32 × 64. Confira e confirme para gravar.
5. Abra **Equipe** para atribuir ou dispensar um morador pelo nome. No armazém, abra **Vincular baú**, selecione uma categoria ou qualquer material e clique no recipiente. Repita para cada baú ou barril. As duas metades de um baú duplo precisam estar autorizadas dentro da área. Marcar uma sala não abre os baús pessoais ao reino.
6. Os membros podem consultar os painéis e abrir as Crônicas. O soberano pode pagar 16, 32, 48 e 64 madeiras para alcançar os níveis 2 a 5, respeitando o nível do reino. Ainda não há bônus de produção por nível.
7. Errou a área? O soberano usa **Apagar construção** no painel, ou `/reino hut apagar <id>`. O registro, a equipe e os vínculos dos baús são desfeitos. Atril, blocos e itens ficam no lugar. O nível e a madeira paga não voltam. Se o atril foi quebrado, abra a construção pela lista **Construções do reino**. Um baú que também é o principal continua sendo o principal, com as duas metades.

## Compatibilidade

- `/reino estoque` mirando um recipiente mantém o atalho antigo de definição. Mirando no ar abre o painel. `/reino estoque menu` sempre abre a tela. `/reino estoque area` inicia a escolha do atril. Remover o baú principal conserva os armazéns.
- Os comandos de `/reino hut` usam os mesmos serviços. Ao marcar por comando, a altura vem das posições dos pés. A seleção no menu acrescenta altura automaticamente. O índice do primeiro cidadão é 0.
- O fluxo usa itens vanilla. O manifesto da arte reserva `reinos:huts/hut_sede`, `reinos:huts/hut_residencia`, `reinos:huts/hut_lenhador`, `reinos:huts/hut_armazem` e `reinos:huts/hut_construtor`. Referência funcional em [MineColonies](https://minecolonies.com/wiki/).

## Arquitetura e limites

`MenuHuts` trata os eventos com inventário identificado por dono e tela. As ações são executadas no próximo tique, com nova verificação do reino e da permissão. `HutsJogo` valida o registro, grava uma cópia do conjunto e atualiza o registro em memória após a escrita. Os dados antigos continuam em `huts.yml`. O registro impede sobreposição dentro do mesmo reino, trabalhador duplicado e compartilhamento indevido de recipientes.

O lenhador terrestre vinculado recebe tarefas de corte na área sem apagar a profissão persistida. O trabalho usa a ferramenta visual do sistema, as reservas de alvos, a proteção de troncos marcados e a fila de rotas. A carga acompanha o NPC até um depósito acessível com espaço. O rateio e o diário do estoque continuam responsáveis pela entrega. Um baú cheio ou inacessível pode parar a entrega. A produção no painel é a soma de madeira do reino no ciclo. Tritões mantêm sua rotina aquática. Sede, residência e construtor ainda não ganham rotinas novas por vínculo.

O painel do atril mostra o ganho atual e o do próximo nível. Se o próximo nível não muda nada, a melhoria é recusada antes de qualquer cobrança. A melhoria verifica madeira física acessível e saldo pendente, grava a hut e só então cobra. A troca de arquivo, o saldo e os itens no mundo ainda não compõem uma transação única contra quedas de energia. No Windows o JDK não abre o diretório para sincronização. A gravação preserva o force do arquivo e a troca atômica. No Linux também sincroniza o diretório.

## Reproduzir

Execute `mvn -B verify` com Java 25. Em Linux, use dois diretórios novos para as sondas de Paper 26.3-273.

```sh
bash testes/paper/rodar-sonda.sh /caminho/paper.jar target/Reinos-0.5.0.jar /tmp/reinos-menu-novo menu-huts
bash testes/paper/rodar-sonda.sh /caminho/paper.jar target/Reinos-0.5.0.jar /tmp/reinos-custo-novo hut-melhorar
```

O jogador dos eventos é sintético. Inventários, aldeão, terreno, movimentação, carga e reinício são do Paper. O ensaio usa cota de 100%, sem exigência de casa ou horário e com aldeões ativos sem cliente. Para validar a apresentação no cliente, conferir o contorno em terreno inclinado, a legibilidade dos nomes e a troca de telas com duas pessoas do mesmo reino.
