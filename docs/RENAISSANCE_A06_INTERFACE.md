# Renaissance A06: interface do jogador

Segue a [identidade Vanilla+](RENAISSANCE_IDENTIDADE.md). Pranchas em `arte/renaissance-a06/pranchas`. A Issue #51 não pôde ser lida nesta sessão. O escopo vem do pedido de Felipe.

## Piloto: consulta das Huts

`/reino hut painel`, ligado por `interface.painel-huts` (padrão `false`).

| Tela | Conteúdo |
| --- | --- |
| Construções | Nível, população, tesouro e total. Filtro por tipo, 27 por página, situação de cada uma |
| Detalhe | Tipo e nível, equipe, situação, local do atril e, no armazém, depósitos |

* Só lê. Registrar, vincular, melhorar e apagar continuam no atril.
* `MenuHuts` e o resource pack não mudaram. O fundo da lista é o glifo `perfil.png`, que já estava no pack.
* No piloto os ícones são itens do jogo. Os ícones 16 × 16 e o fundo novo estão em `arte/renaissance-a06`, prontos para entrar no pack depois do acordo com Miguel.
* Custo e bônus de nível não aparecem. A regra é de Miguel e a tela não a copia.
* "População" é a quantidade de vagas do nível. A dica mostra quantos cidadãos estão na vila.

Arquivos de produção: `PainelHuts.java`, `ResumoHuts.java`, duas linhas de registro e um campo em `ReinosPlugin`, uma linha em `HutsJogo.comando` e a chave em `config.yml`.

## Proteções

1. O slot tem só cópia de exibição. Todo clique e arraste é cancelado, inclusive no inventário de baixo.
2. Cada tela aceita uma ação. Cliques repetidos no mesmo tique são ignorados.
3. A ação roda no tique seguinte e confere tela aberta, reino e chave ligada.
4. O detalhe busca a construção de novo a cada abertura.
5. Quando o plugin desliga, as telas são fechadas.

## Próximas telas

Painel do reino, cidadãos, estoque, evolução, diplomacia e economia estão só em conceito. Cidadãos e evolução dependem das regras de Miguel. O painel do reino mexe em `Comandos`, em uso no PR #50.
