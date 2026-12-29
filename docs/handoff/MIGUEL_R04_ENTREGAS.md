# Renaissance R0.4 — Entregas e cúpulas

Miguel · [Issue #45](https://github.com/ZogaP/Reinos/issues/45) · `feat/miguel-r04-entregas` · base `main` em `71af3d07d80a747d4f3a7aa9007dcfb244e0f9e4`.

## Escopo registrado antes das alterações

| Arquivo | Escopo |
| --- | --- |
| `Trabalho.java` | Rodar os pontos candidatos nas novas tentativas de entrega terrestre e reiniciar a busca quando o depósito mudar. Guardar minério e pedra no cidadão até alcançar um depósito com capacidade. Reusar os recibos e o rateio existentes. |
| `testes/paper/` | Sondas de cúpula, entrega em terra e reinício. Medir a combinação de profissões e contabilizar minério no depósito e em trânsito. |
| `src/test/java/br/reinos/servico/` | Cobrir o avanço sobre os pontos candidatos após esgotar as primeiras opções. |
| `docs/handoff/MIGUEL_R04_ENTREGAS.md` | Registrar o SHA, os ensaios e, após a homologação, os critérios de benefícios de produção e capacidade na R0.5. |

O PR #50 de Felipe altera comandos, contratos e suas próprias sondas. A mudança de produção aqui fica em `Trabalho.java`. `Armazem`, `EstoqueBau`, `Rotina`, `HutsJogo` e níveis de construções são consultados pelas interfaces vigentes. Os PRs #47 e #48 conservam suas branches e serão incluídos em uma composição descartável para validação conjunta. O transporte físico vale para reinos de jogadores. As pedreiras de reinos NPC mantêm o fluxo existente.

## Implementação

[PR #52 em rascunho](https://github.com/ZogaP/Reinos/pull/52) · [SHA de código publicado](https://github.com/ZogaP/Reinos/commit/4e51d44986839379fb8b52f0e3781a1b8313d56f).

- A entrega terrestre mantém o próximo ponto por destino do trabalhador. Cada pedido calcula até três pontos. Se o caminho atual estagnar ou o depósito mudar, a fila recalcula a aproximação e continua a rotação.
- Em reinos de jogadores, pedra, ferro, ouro e diamante permanecem na entidade até chegar a um depósito que aceite a categoria e tenha espaço. Sem depósito disponível, o trabalhador conserva a carga. A contabilização reutiliza a sequência e o recibo por cidadão e categoria. A transferência para o inventário segue o ciclo existente do armazém.
- A sonda Paper verifica a rotação bloqueando as três primeiras aproximações. Os testes JUnit existentes foram reexecutados. O PR #50 permaneceu fora da composição testada.

## Evidência de 28/12/2026, 10h33 BRT (UTC−03)

- 144/144 JUnit em Java 25 tanto na candidata como na composição descartável `2252f8bc1206c872edaaadf353a6376093440b44` com os PRs #47 e #48. Paper 26.3 build 273, JAR dessa composição com SHA-256 `42bfbd646906d5a851ff8e03b4b5fc16d50ccc89a8eb170b6b8dbc11fbd5ec72`.
- Três partidas da mesma cúpula e pedreira, com dois encerramentos limpos. O fazendeiro saiu da água por uma porta de madeira e replantou trigo, cenoura, batata e beterraba. Fazendeiro e minerador reiniciaram com as cargas retidas. O minerador contornou os três pontos bloqueados, guardou o minério com o armazém cheio e concluiu a entrega quando foi liberado um espaço. No segundo reinício foram confirmados os mesmos UUIDs, sete comidas, um ferro, 26 pilhas de pedregulho preservadas e o recibo. Uma repetição com a sonda final também exigiu a presença do fazendeiro junto ao baú nas quatro entregas.
- Carga mista com 50 cidadãos e baú cheio durante 240 tiques. 19,91 TPS, 10,42 MSPT médio, p95 de 22,26 ms e p99 de 61,94 ms. 404 eventos de rota e pico de quatro pedidos terrestres processados por tique. Saldo conferido com dois trigos replantados para duas comidas, 12 toras para 12 madeiras e nove minérios para nove ferros ainda em trânsito. As proteções da pedreira e a consulta de chunk descarregado passaram.
- Na mesma composição, a sonda de piso tritão passou. O lenhador associado à hut caminhou, replantou, conservou a carga com o baú cheio e manteve a entrega e o vínculo após reinício.
- Reproduzir com `testes/paper/rodar-entregas-r04.sh PAPER.jar REINOS.jar PASTA_NOVA`. Executar a carga com `PAPER_TEST_MISTO=true`, `PAPER_TEST_PEDREIRA_SEGURA=true` e `testes/paper/rodar-carga-core.sh` para 50 cidadãos. Os ensaios usam mundos descartáveis e encerramentos limpos. Queda abrupta entre a alteração do bloco e o salvamento do cidadão ficou fora deste recorte.

## R0.5

Os primeiros benefícios de produção e capacidade, com critérios de verificação e compatibilidade de níveis, estão descritos na [proposta R0.5](../RENAISSANCE_R05_BENEFICIOS.md).
