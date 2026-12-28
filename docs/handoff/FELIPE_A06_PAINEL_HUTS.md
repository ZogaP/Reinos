# Handoff: painel de consulta das Huts (A06)

28/12/2026, 11h05 BRT (UTC−03). Responsável: Felipe. Branch `feat/felipe-a06-painel-huts` no fork `lipefp/Reinos`. Base `71af3d07d80a747d4f3a7aa9007dcfb244e0f9e4`. Último SHA de trabalho `f6f8cab09e9c4d5a64b3cf753b022b1f684570a4`. Issue #51. [PR em rascunho no fork](https://github.com/lipefp/Reinos/pull/2).

**Entrega.** Duas telas de leitura, desligadas por padrão. Detalhes em [RENAISSANCE_A06_INTERFACE.md](../RENAISSANCE_A06_INTERFACE.md).

## Testes no SHA de trabalho

| Verificação | Resultado |
| --- | --- |
| `mvn verify` | 148 testes, nenhuma falha |
| Sonda `painel-huts`, Paper 26.3 build 273, duas partidas | 9 de 9 |
| Os 12 cenários que já existiam, com `menu-huts`, `hut-melhorar` e `estoque-*` | todos passaram |
| Mesclagem simulada com #44, #46, #47, #48, #50 e #52 | sem conflito de texto |

A sonda cobre todos os tipos de clique, arraste, cinco cliques no mesmo tique, equipe alterada e Hut apagada com a tela aberta, saída do reino, desligamento, reinício e retirada repetida por duas pessoas. O jogador é simulado. Inventários, eventos, baú, comandos e arquivos são reais.

## Não testado

* Cliente Minecraft: não há capturas do jogo. `previa-conteudo-paper.png` é um desenho.
* Vários jogadores conectados, latência, queda abrupta e Bedrock.

## Pendências

1. Miguel confirmar o escopo antes de qualquer edição em `MenuHuts` ou no pack.
2. Capturas no cliente com `interface.painel-huts: true` em servidor de teste.
3. Decidir a [permissão de retirada](../A06_PERMISSOES_ESTOQUE.md).
4. Tratar os registros em `docs/bugs/A06-*`. O terceiro é duplicação confirmada.
5. Levar o PR para `ZogaP/Reinos`.

Nada foi instalado em servidor.
