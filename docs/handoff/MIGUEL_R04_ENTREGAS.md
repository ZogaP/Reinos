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
