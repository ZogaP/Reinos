# Handoff da Renaissance R0.3.2 — rotas terrestres

Miguel · 24/12/2026, 17h32 BRT (UTC−03). Branch `fix/miguel-r032-rotas` com base `integracao/renaissance-r031` em `e09be75006917c36bb952ef46e4784dc44bf1956`. O trabalho parte do #20 e tem PR próprio. Issue avulsa pendente. [PR #20](https://github.com/ZogaP/Reinos/pull/20) · [PR #22 em rascunho](https://github.com/ZogaP/Reinos/pull/22) · [SHA de código](https://github.com/ZogaP/Reinos/commit/e5d8e85d54721f995a000e989fb1f31fc1cddb18)

## Implementação e aceitação

- `FilaRotasTrabalho` mantém uma solicitação por morador e até 1.024 pendências. O serviço atende até quatro solicitações por tique na thread principal. Cada solicitação examina até três candidatos de rota. Assim o pico medido de quatro se refere às solicitações atendidas, e o teto de chamadas ao pathfinder dentro desta fila é doze por tique.
- `Trabalho` valida morador, tarefa, destino, reino, chunk e recebimento antes de calcular a rota. O intervalo terrestre é de 2,5 s para chegar ao alvo e 3 s para entregas. `ReinosPlugin` agenda a fila. O teste de regressão cobre ordem, coalescimento, cancelamento e limite por execução. A sonda Paper registra a maior quantidade de solicitações atendidas no mesmo tique.
- O commit foi compilado com Java 25 e executou 117/117 testes JUnit. O CI do PR foi solicitado. [Checks do PR #22](https://github.com/ZogaP/Reinos/pull/22/checks)

## Paper descartável

Paper 26.3 build 273, Java 25, 240 tiques por amostra, 50 NPCs ativos, estoque cheio e quatro jogadores simulados no VeinMiner. Na parede fixa, o comparável direto usa agricultores. O cenário misto usa agricultores, lenhadores e mineradores com obstáculo dinâmico.

| Build e cenário | TPS | MSPT médio | p95 | p99 | Memória de pico MiB | Eventos de rota | Pico de solicitações/tique | Tarefas concluídas | Diferença na colheita |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| R0.3.1, parede fixa | 19,58 | 18,83 | 43,41 | 176,92 | 540,82 | 793 | — | 9 | 0 |
| R0.3.2, parede fixa A | 19,91 | 12,09 | 25,63 | 40,87 | 540,47 | 541 | 4 | 9 | 0 |
| R0.3.2, parede fixa B | 19,75 | 11,38 | 20,90 | 48,14 | 556,72 | 524 | 4 | 8 | 0 |
| R0.3.2, misto | 19,74 | 12,67 | 27,10 | 59,00 | 561,81 | 357 | 4 | 31 | 0 |

O misto contabilizou 4 colheitas, 18 toras e 21 minérios. As toras e minérios correspondem aos blocos removidos. O diagnóstico registrou zero saídas com alvo maduro. O balanço de comida inclui estoque virtual, itens físicos e carga em trânsito no fim da janela. As duas amostras com parede fixa observaram p99 de 40,87 e 48,14 ms. A quantidade de colheitas variou entre oito e nove.

Reprodução com `testes/paper/rodar-carga-core.sh <Paper.jar> <classpath da API> <Reinos.jar> <pasta nova> 50 true true true`, Java 25. Defina `PAPER_TEST_PAREDE_FIXA=true` para as duas amostras comparáveis ou `PAPER_TEST_MISTO=true` para o caso com três profissões e obstáculo dinâmico.

## Próximos passos

- Erros de persistência entre dados da entidade e bloco, retomada após evacuação de chunks e carga longa continuam na homologação. Os 240 tiques descrevem as amostras acima. A aprovação para produção depende de ensaios maiores e do filesystem de destino.
- Revisar o #22 depois do #20 e manter o hotfix do tridente aplicável à linha operacional. Iniciar R0.4 pela segurança da pedreira, com proteção de coordenadas alteradas, construções e trechos inacessíveis.
