# Estado consolidado

**28/12/2026.** R0.5 + A06 na `main` e publicada como `renaissance-r0.5-a06` (`ecb13d2`). Instalada no servidor em 28/12/2026, 12h54 ([registro](handoff/LANCAMENTO_A03.md)). Falta a validação com jogador. Ver [handoff](handoff/FELIPE_INTEGRACAO_R05_A06.md), [mudanças](../CHANGELOG.md) e [instalação](INSTALACAO_R05_A06.md). O texto abaixo é o registro de 23/12.

Inspeção de 23/12/2026 em `main` no commit [f31c25f](https://github.com/ZogaP/Reinos/commit/f31c25fb63cf223db2973913d12b35c47bc25dea). A versão no POM é 0.5.0. O README e as notas de integração ainda carregavam referências antigas à 0.4.1.

## Branches e commits

| Branch | SHA observado | Situação |
| --- | --- | --- |
| `main`, `dev/miguel`, `dev/caio`, `dev/claude` | `f31c25f` | Base compartilhada na inspeção. Automação de portas, moradias, opções de trabalho e testes relacionados no commit mais recente. |
| `dev/felipe` | `2969dd1` | Colônia, testes de contratação/coleta e PR #8 em rascunho. |
| `dev/codex` | `e7ea7e0` | Histórico de colaboração, regras espaciais e CI em sequência própria. |
| `integracao/racas-plantas-site` | `3af5330` | Base do PR #7. |
| `integracao/0.5.0` | `41aeca1` | Integração histórica entre Claude e Codex. |
| `claude/mundo`, `claude/rotina-0.4.2`, `claude/validacao-jogabilidade` | `5a7d114`, `773e5d9`, `10173dd` | Histórico de mundo, rotina e validação. |
| `codex/atualizacao-18-12`, `codex/aventura-0.5.0`, `codex/cultivos-cidadaos-progressao`, `codex/racas-plantas-site`, `codex/selecao-perfis-progressao` | `675f85b`, `99bdea3`, `91c89d0`, `def3862`, `f5e017e` | Checkpoints de desenvolvimento. |
| `docs/racas-20` | `2fced80` | Histórico de design racial. |

O commit `3947238` antecede a base e trata estoque de obras, carga de forja/plantações e trabalho externo. `a5cb636` atualizou os dois plugins e packs. Compare commits individuais antes de portar trechos entre frentes.

## PRs, Issues e workflows

- [#9](https://github.com/ZogaP/Reinos/pull/9) documenta o protocolo e os handoffs. [#10](https://github.com/ZogaP/Reinos/pull/10) corrige a navegação submersa em branch própria do Miguel. Consulte o [handoff](handoff/MIGUEL.md) para evidência de validação e pendências.
- [#8](https://github.com/ZogaP/Reinos/pull/8) aberto em rascunho, `dev/felipe → main`. Regras de Colônia, testes e workflow `Verificar Reinos`. Navegação de cidadãos fora dos arquivos desse PR.
- [#7](https://github.com/ZogaP/Reinos/pull/7) aberto, `lipefp:felipe/pets-3d → integracao/racas-plantas-site`. Toca `Pets.java`, config, pack e gerador. A `main` já contém pets 3D. Compare a implementação e o pack antes de integrar.
- [PRs #1–#6](https://github.com/ZogaP/Reinos/pulls?q=is%3Apr+is%3Aclosed) fechados no levantamento. Cobrem visuais, profundidade racial, duelos e armas. A busca de Issues não retornou registros.
- `main` não tinha arquivos em `.github/workflows` na base. `dev/felipe` e `dev/codex` contêm `verificar-reinos.yml`. O workflow de Felipe usa Java 25, Maven `verify`, relatórios Surefire e artefato de desenvolvimento. Usa push em `dev/caio`, `dev/miguel`, `dev/felipe`, eventos de PR e disparo manual.
- No SHA `2969dd1`, [Actions do PR #8](https://github.com/ZogaP/Reinos/actions/runs/51373114746) e [Actions do push](https://github.com/ZogaP/Reinos/actions/runs/51373102273) concluíram com sucesso. A contagem de 96 testes citada no corpo do PR é de `1aeb177`. A consulta por push da base `f31c25f` não retornou execução.

## Divergências entre contexto e árvore

| Contexto anterior | Inspeção da base |
| --- | --- |
| `main` como referência 0.4.1 | Versão 0.5.0 no POM. Frente histórica preservada nas branches antigas. |
| Verificar portas raciais na contagem de moradias | `Evolucao` já reúne portas raciais e vanilla, com `PortasCasasTest`. Falta observação atual em mundo real de teste. |
| 48 testes / 44 passaram na compilação histórica | A validação local da base executou 82 testes, com 78 aprovados. O PR #10 executou 86 testes, com 82 aprovados e as mesmas quatro falhas. O PR #8 revisa expectativas antigas de progressão e textura. |
| JAR de produção sincronizado | Declaração histórica. O PR #8 relata divergência com o JAR então inspecionado. Esta auditoria cobre o Git. |
| Colheitas e cidadãos físicos disponíveis | Nado, algas e lógica de cultivo existem. Cidadão tritão com olhos fora da água tem trabalho bloqueado e a seleção tritã de tarefas agrícolas procura algas. |

[Problemas conhecidos](KNOWN_BUGS.md) · [Roadmap](ROADMAP.md) · [Relatórios históricos](VALIDACAO-INTEGRACAO.md)
