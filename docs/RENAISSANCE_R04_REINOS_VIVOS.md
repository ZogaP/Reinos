# Renaissance R0.4 — Reinos Vivos

Auditoria de Miguel em 28/12/2026, a partir de `main` em `71af3d07d80a747d4f3a7aa9007dcfb244e0f9e4`. A [Issue #45](https://github.com/ZogaP/Reinos/issues/45) delimita profissões e tritões. A base já inclui o cadastro pelo atril e a integração de equipes e depósitos do [PR #37](https://github.com/ZogaP/Reinos/pull/37). Os PRs #44 e #46 em revisão tratavam de poderes e verificação dos plugins.

## Profissões na base integrada

| Profissão | Fluxo observado no código | Evidência e lacunas |
| --- | --- | --- |
| Fazendeiro | Trigo, cenoura, batata e beterraba replantam com idade zero. O tritão também pode colher algas e mantém a base. A comida fica em dados persistentes do cidadão durante o trajeto. | Trigo replantado e saldo conservado com baú cheio no cenário misto. Travessia com os quatro cultivos e algas tem evidência anterior nos PRs #10 e #15. Repetir o ciclo completo com o armazém registrado nesta base. |
| Lenhador | No reino terrestre, o posto de lenhador pode prevalecer sobre a profissão cadastrada enquanto estiver vinculado. O lenhador vinculado guarda a carga até alcançar um depósito com espaço. | No cenário de menu, o cidadão caminhou, recolheu três toras, replantou e deixou a viga protegida. Reteve três unidades com o baú cheio, entregou ao liberar espaço e o estoque persistiu após reinício. |
| Minerador | A seleção e a execução verificam proteção do bloco. O material é creditado ao minerar; o fluxo ainda não registra carga física do minerador. A pedreira esgotada deixa o terreno intacto. | Na carga mista, 10 minérios naturais geraram 10 unidades de ferro. Cinco blocos protegidos ficaram intactos. Consultar uma pedreira distante preservou o chunk descarregado. |
| Coletor | Em terra, trabalha com frutos ou cultivos. Para tritões, usa cultivos terrestres e algas. O fluxo de frutos credita comida diretamente. | Leitura de código. Falta rodada por fruto e destino. |
| Caçador | Em terra, reserva uma presa e credita recompensa quando a morte é confirmada. | Leitura de código. A caçada profissional é um fluxo distinto dos contratos Hunts. |
| Ferreiro | Procura um bloco de forja e usa o rendimento existente. Para tritões, a tarefa exige posto no habitat apropriado. | Leitura de código. Falta validar posto, etapas e rendimento em Paper. |

## Interrupções observadas e pontos a investigar

- **Piso retirado durante o percurso tritão.** A base aceitava um passo seco sem apoio quando o piso sumia depois do planejamento. A sonda do [PR #47](https://github.com/ZogaP/Reinos/pull/47) reproduziu o caso e passou com a revalidação. Ela testa o passo em blocos reais. Falta percorrer uma cúpula inteira com trabalhador e cliente nesta revisão.
- **Alvo inválido.** O ensaio misto registrou duas reservas invalidadas, incluindo minério protegido depois da seleção. A tarefa é liberada para preservar o bloco. O diagnóstico deve distinguir essa interrupção de uma falha de navegação.
- **Expediente e disponibilidade.** A rotina pode suspender trabalho por fase, sono, habitat ou ocupação em obra. A descarga do centro do reino pode suspender o processamento ainda que o cidadão esteja em outra área carregada. São caminhos observados no código. Falta isolar a descarga apenas do centro, com o trabalhador e seu destino ativos.
- **Entrega terrestre.** O planejamento da ida até o alvo alterna os postos candidatos. A entrega chama a mesma busca com índice inicial zero a cada nova tentativa. Uma entrega pode repetir os primeiros três candidatos quando só um posterior for alcançável. Reproduzir com um acesso válido fora das primeiras opções antes da correção.
- **Prazo e estoque.** A colheita tem um fallback depois de 15 s de tentativa de retorno e também pode entrar pelo estoque virtual. O lenhador vinculado retém a carga sem espaço. A diferença precisa entrar no teste por profissão antes de definir quando transportadores poderão assumir a carga.

## Homologação executada

| Cenário | Resultado |
| --- | --- |
| JUnit na base | 144/144. Java 25, ECJ e JUnit Console, com os recursos do JAR no classpath. |
| Carga mista e baú cheio | Paper 26.3 build 273, 50 cidadãos e 240 tiques. A sonda confirmou sete pés de trigo replantados, sete unidades de comida ainda em trânsito, 15 toras para 15 unidades de madeira e 10 minérios para 10 unidades de ferro. TPS médio 19,82 e p95 de 40,90 ms na janela. |
| Agricultura terrestre com parede fixa | Oito pés replantados com saldo total de oito unidades, seis em trânsito e duas no estoque virtual. A parede permaneceu durante a janela. O ensaio mede produção e conservação, sem forçar cada agricultor a atravessar a parede. |
| Menu do atril | Duas inicializações do Paper. Cadastro, equipe, permissões, baú duplo, pagamento, lenhador físico com carga retida, entrega e persistência passaram. |
| Descarga e recarga de cidadãos | A sonda de corpos recuperou o mesmo UUID e um único corpo visual. A proteção contra afogamento continuou válida durante a indisponibilidade do dono do corpo. |

Os ensaios usaram mundos novos e o JAR da base `a4b1ff29e5219bc9481900e26b53f7f8a76aae17a7da854639615a06307a1c79`. O cenário misto desativa a rotina e isola a produção passiva. A retomada de carga agrícola e de mineração após reinício ou descarga ainda precisa de cobertura na base integrada.

Para reproduzir a carga, use Java 25 e Paper 26.3 build 273 inicializado. Defina `PAPER_TEST_MISTO=true` e `PAPER_TEST_PEDREIRA_SEGURA=true`. Execute `testes/paper/rodar-carga-core.sh` com 50 moradores e os três argumentos finais em `true`. Confira `PEDREIRA_SEGURA_PASS` e `PROFISSOES_PASS`. Os cenários `menu-huts` e `corpos` usam `testes/paper/rodar-sonda.sh`.

## Escopo proposto para alinhamento

1. Em `Trabalho`, reproduzir a entrega terrestre presa aos primeiros candidatos. Cobrir também a retomada do navegador após trocar o depósito. Em `Rotina` e `HabitatCidadao`, separar fim de expediente, ação de obra e perda de acesso. Registrar o motivo por cidadão antes de alterar as regras de prioridade.
2. Para a pedreira, alinhar com Felipe a integração entre `Trabalho`, `Armazem` e `EstoqueBau`. Definir o instante em que o minério passa a existir como carga persistente. Provar conservação com baú cheio, descarga, reinício e retomada com o mesmo UUID. Conferir recibo, cota da vila e depósito, inclusive com um baú duplo.
3. Na R0.5, alinhar o contrato dos níveis 1–5 com a frente dos huts. Registrar quais postos ganham capacidade, área, estoque ou especialização por nível e quais requisitos poderão ser configurados. Antes de implementar, testar a leitura dos huts atuais, os vínculos com cidadãos, o pagamento único e a persistência de cargo, inventário e progresso ao melhorar um posto em uso.
