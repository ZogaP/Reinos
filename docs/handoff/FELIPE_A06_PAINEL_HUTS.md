# Handoff: painel de consulta das Huts (A06)

28/12/2026, 11h29 BRT (UTC−03). Responsável: Felipe. Branch `feat/felipe-a06-painel-huts` no fork `lipefp/Reinos`, sobre a R0.5 de Miguel (`45e559e`, PR #53). Último SHA de trabalho `c4bd370ca0d9d5e85007762f15aaf5f51fe843cf`. [Issue #51](https://github.com/ZogaP/Reinos/issues/51). [PR em rascunho no fork](https://github.com/lipefp/Reinos/pull/2).

**Entrega.** Lista e detalhe de leitura, com benefícios, capacidade, requisitos e custo do contrato `HutsJogo.progresso`. Desligado por padrão. Ver [RENAISSANCE_A06_INTERFACE.md](../RENAISSANCE_A06_INTERFACE.md).

**Arquivo de Miguel tocado.** `HutsJogo.comando`: uma linha, que abre o painel em `/reino hut painel`.

## Testes no SHA de trabalho

| Verificação | Resultado |
| --- | --- |
| `mvn verify`, com o pack atual e com o candidato | 154 testes, nenhuma falha |
| Sonda `painel-huts`, Paper 26.3 build 273, duas partidas | 10 de 10 |
| 13 cenários existentes, com `hut-beneficios` e `menu-huts` | todos passaram |
| Mesclagem simulada com #44, #46 e #50 | sem conflito de texto |

A sonda vincula um baú, melhora o armazém pelo serviço da R0.5 e confere que o painel só relê. O jogador é simulado.

## Não testado

* Cliente Minecraft. Não há capturas. `previa-conteudo-paper.png` é um desenho.
* Aparência dos ícones e do fundo dentro do jogo.
* Vários jogadores conectados, queda abrupta e Bedrock.

## Pendências

1. Miguel confirmar a gravação no `REINOS-pack.zip`. Depois, `python scripts/interface_a06.py --aplicar`.
2. Issue #54 homologada, antes de qualquer botão que altere algo.
3. Capturas no cliente, em servidor de teste.
4. Decidir a [permissão de retirada](../A06_PERMISSOES_ESTOQUE.md).
5. PR #53 entrar na `main`, para este PR sair do fork.

Nada foi instalado em servidor.
