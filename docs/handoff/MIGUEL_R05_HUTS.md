# Renaissance R0.5 — Benefícios das Huts

Miguel · 28/12/2026 às 11h04 BRT (UTC−03) · [Issue #45](https://github.com/ZogaP/Reinos/issues/45) e [coordenação A06](https://github.com/ZogaP/Reinos/issues/51#issuecomment-8152324055).

- **Base:** `main` estava em `71af3d07d80a747d4f3a7aa9007dcfb244e0f9e4`. A [composição descartável](https://github.com/ZogaP/Reinos/tree/integracao/miguel-r04-huts-r05) em `fbd2916c150daafaeb127014f631677db49f9206` reúne o #52 e as alterações publicadas pelos #47 e #48. Manteve a sonda de piso no workflow, a sonda de entregas junto da carga mista e os saldos de produção e minério em trânsito. No Paper de integração, carga mista, piso e as três partidas de entregas passaram.
- **Branch de implementação:** `feat/miguel-r05-huts`, [PR #53 em rascunho](https://github.com/ZogaP/Reinos/pull/53), sobre a composição. [SHA de código](https://github.com/ZogaP/Reinos/commit/4fd84d2b0e5e3b3d4a7082f2871769537a3d7983). Os PRs originais conservam seus refs. A frente de Caçada Imperial não entrou na composição.
- **Arquivos:** `HutsJogo`, `Hut`, `RegistroHuts`, `Area`, `ArquivoHuts`, `ProgressoHut` e `MelhoriasHut` para cadastro, contrato e retomada. `Trabalho` aplica os tempos de corte. `EstoqueBau`, `InventariosArmazem`, `Armazem` e `PagamentoHut` cuidam das baixas de madeira, recipientes e recibos. O redesenho de `MenuHuts` permanece com Claude/Felipe.
- **Persistência:** `huts.yml` existente continua legível quando não tem anexos. O novo `melhoria-hut.yml` deve seguir junto de `huts.yml`, `dados.yml` e do mundo em backup/restauração. Se a ordem estiver pendente, mantenha autorizados os blocos indicados no diário até retomar. Um depósito indisponível deixa a ordem pendente no servidor e preserva o nível anterior.
- **Reprodução:** `rodar-sonda.sh` com `hut-beneficios` em Paper 26.3 build 273 descartável executa o corte entre os recibos e a subida de nível, o reinício, a validação de anexos e os tempos de lenhador. Para a carga prolongada, defina `PAPER_TEST_AMOSTRAS=2400`, `PAPER_TEST_BENEFICIOS_HUT=true`, `PAPER_TEST_MISTO=true` e `PAPER_TEST_PEDREIRA_SEGURA=true` no runner de carga com 50 cidadãos e os três argumentos finais em `true`.

[Contrato para a interface e regras aprovadas](../RENAISSANCE_R05_BENEFICIOS.md)

## Resultados

- Java 25 e 147/147 JUnit na árvore da R0.5. Paper 26.3 build 273 descartável. SHA-256 do JAR `71eb48fff5ef652e95e44e9d2ee070805570881838c8b278dc9e9df5f39e94c8`.
- A sonda de melhoria encerrou o processo depois de gravar os recibos físico e virtual e antes de subir o nível. No primeiro reinício, o armazém subiu de 1 para 2 uma vez e o débito ficou em 16 madeiras. O baú duplo anexado passou a contar como uma vaga e acrescentou 54 slots aos 27 existentes. O segundo reinício conservou o nível, o vínculo e cinco ferros. O nível 1 recusou um anexo, e o nível 2 recusou um segundo e um recipiente distante.
- Os cortes dos níveis 1, 2 e 5 levaram aproximadamente 5.308, 5.163 e 4.088 ms observados. A regra usa prazos nominais de 5.000, 4.750 e 4.000 ms. Cada cidadão carregou apenas seus três troncos reais e deixou a muda.
- Passaram os oito casos antigos de pagamento, a sonda de piso tritão e os cenários R0.4 de agricultura, entrega e persistência. O ensaio de menu usou os eventos Bukkit com jogador simulado.
- Carga prolongada com 50 cidadãos presentes por 2.400 tiques, lenhadores vinculados nos níveis 1–5, parede dinâmica, armazém cheio e pedreira protegida. Foram 19,97 TPS, 6,55 MSPT médio, p95 de 18,55 ms, p99 de 58,32 ms e 2.981 eventos de rota, com pico de quatro pedidos de rota terrestre por tique. A janela fechou com 28 replantios para 28 comidas, 27 toras para 27 madeiras e nove minérios para nove ferros. Houve 60 cancelamentos por falta de rota e um alvo invalidado. O saldo incluiu as cargas mantidas pelos cidadãos.
- CI consultado no SHA de código. Verificação em execução e homologação na fila. Falta a integração visual no menu A06. Produção preservada.
