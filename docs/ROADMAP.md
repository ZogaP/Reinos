# Roadmap

**[Revisão do plano inicial e roteiro de validação para abertura pública](ROADMAP_JOGAVEL.md)** · Casa do Estoque, produção dos cidadãos, experiência visual e prioridades por frente. As anotações de versão abaixo preservam o histórico.

## Miguel

| Ordem | Entrega | Critério de validação |
| --- | --- | --- |
| 1 | Corrigir navegação de tritões | Deslocamento submerso com bloqueios, percurso até posto de trabalho, transição com cúpulas e controle de recuperação verificados em Paper de teste. Divida em PRs se as causas forem independentes. |
| 2 | Agricultura em cúpulas secas | Fazenda em espaço seco adequado no território tritão. O agricultor entra, trabalha e consegue retornar à zona submersa pelo acesso válido. |
| 3 | Cenoura, beterraba, batata, trigo e algas | Cada cultivo é detectado na maturidade e colhido no habitat apropriado. Conservar bases de algas e canteiros. |
| 4 | Replantio e transporte | Replantar com o insumo adequado, levar ao estoque e conferir inventário cheio, descarregamento e reinício sem perda ou duplicação. Definir a integração com Felipe. |
| 5 | Contador de serviços | Identificar tela, comando e métrica esperada. Montar reprodução com operações que devem contar uma vez e confirmar origem da divergência. |
| 6 | Recuperação de cidadãos presos | Detectar falta de progresso e retomar em destino válido, com limites de busca e sem atravessar paredes. Verificar aldeias terrestres e submersas. |

## Felipe

| Ordem | Entrega | Estado observado |
| --- | --- | --- |
| 1 | Lenhador funcional | `Trabalho` tem coleta por profissão. O PR #8 acrescenta regras e testes da Colônia, com integração em jogo pendente. |
| 2 | Postos de trabalho | Regras espaciais e zonas no PR #8. Revisar colocação, vínculo, persistência e reabertura. |
| 3 | Armazém com múltiplos baús | Planejador no PR #8. Integrar inventários físicos, baús duplos e capacidade. |
| 4 | Contratação e demissão | Validação de contratação/limites no PR #8. Integrar ciclo de vida e validar com cidadão real. |
| 5 | Almoxarife | Definir rota, estoque e movimentação com o armazém integrado. |
| 6 | Construtor autônomo | Reusar as obras e materiais do `Construtor`, com atribuição e fila integradas. |

## Compartilhado

- Felipe mantém a Colônia. Miguel mantém a frente Tritão. A próxima entrega de Caio depende de atribuição registrada.
- Estabilidade, segurança e CI devem acompanhar PRs com código. O CI de referência está em revisão no PR #8.
- Verificar persistência, desempenho, compatibilidade de mundos, backups restauráveis e carregamento de chunks.
- Revisar em conjunto alterações no fluxo de cidadãos, estoque, postos, território e obras. [Protocolo](../AGENTS.md).

## Renaissance R0.2 — Motor Universal de Huts

- Núcleo de níveis 1–5, registro e persistência YAML implementados em feat/renaissance-huts.
- Próximo passo: ligar registro de estruturas existentes, trabalhadores e inventários físicos aos serviços do servidor e testar em Paper descartável.

## R0.4 · Construções

- [Ferramenta e construtor](RENAISSANCE_HUTS.md) em teste no [PR #82](https://github.com/ZogaP/Reinos/pull/82). Graveto no atril, cinco plantas com prévia privada e rotação, painel de progresso, obra por cidadão, custo por bloco e retomada após reinício.
- Próximos passos da frente de obras incluem revisão visual em dois clientes, transporte de materiais e avaliação de plantas para ambientes aquáticos. A frente de pedreira segue independente.

## Renaissance R0.3

- [PR #37](https://github.com/ZogaP/Reinos/pull/37) em teste. [Guia do atril](RENAISSANCE_HUTS.md). Cadastro, contorno, equipe, Crônicas, estoque por baú ou sala e melhoria pela interface. Ciclo do lenhador terrestre e reinício validados em Paper isolado.
- Próximos passos. Revisão do #35 por Miguel, validação no cliente com soberano e membro, pedidos de materiais entre construções, desgaste de ferramentas e benefícios de evolução por ofício.

## Situação em 28/12/2026

| Etapa | Situação |
| --- | --- |
| R0.4 | Integrada: entregas físicas, rotas terrestres, cúpulas e piso dos tritões (PRs #47, #48 e #52) |
| R0.5 | Integrada para lenhador e armazém (PR #53). Residência, sede e construtor ainda sem ganho por nível |
| Estoque | Conservação de materiais integrada (PR #55, Issue #54) |
| A06 | Painel de construções integrado, só consulta. Demais telas em conceito |
| Próximo passo | Instalar e estabilizar esta versão. A R0.6 não começa antes disso |

## Renaissance R0.3.2 a R1.0

| Etapa | Entrega e critério |
| --- | --- |
| R0.3.2 | Distribuir rotas terrestres ao longo dos tiques. Comparar cauda de MSPT e saldo físico com a R0.3.1 em Paper. [PR #22](https://github.com/ZogaP/Reinos/pull/22) |
| R0.4 | Consolidar o ciclo das profissões existentes. Começar pela segurança da pedreira. Homologar sementes e replantio, seleção de árvores, abastecimento, transporte e retomada de obras com a arquitetura existente. |
| R0.5 | Evoluir os postos existentes nos níveis 1–5 com requisitos configuráveis e registro de estruturas dos jogadores. Validar capacidade, área, armazenamento, ferramentas, especializações e compatibilidade com os registros atuais. |
| R0.6 | Unir pedidos, reservas, prioridades, estoques mínimos, movimentações, relatórios e tesouraria. Conciliar produção física e passiva com testes contra crédito duplo. |
| R0.7 | Acrescentar rotinas, moradia, alimentação, população e defesa aos sistemas existentes. Limitar atividade por proximidade, manter a recuperação após reinício e medir o uso do servidor. |
| R0.8 | Usar a matriz das 20 raças para propor afinidades profissionais e preparar identificadores de equipamento. Submeter mudanças de balanceamento a Felipe. |
| R0.9 | Consolidar a matriz de testes. Cobrir Paper, carga prolongada, concorrência, permissões, desligamento abrupto, economia e compatibilidade dos dados. |
| R1.0 | Fechar os contratos com a produção artística A02. Validar registro de itens, resource packs, configuração externa, migração, atualização, backups, reversão e documentação para jogadores. |

O hotfix do tridente segue na linha operacional do Bila. A retomada da Renaissance parte do handoff da R0.3.2. [PR #21](https://github.com/ZogaP/Reinos/pull/21) · [Handoff R0.3.2](handoff/MIGUEL_R032.md)

## Direção aprovada em 29/12/2026 — prevalece sobre as etapas históricas acima
A R0.9 passa a ser **Economia Viva**, mantendo todos os portões de estabilidade anteriores. [Especificação funcional e critérios de aceite](RENAISSANCE_R09_ECONOMIA_VIVA.md) · [Direção artística e 22 referências](RENAISSANCE_R09_REFERENCIAS_CLAUDE.md).
| Marco | Prioridade |
| --- | --- |
| R0.8 / A08.2 | Consolidar #89; estabilizar e preservar o que já existe |
| R0.9.1 | Integrar #90 e homologar alimentação e integridade |
| R0.9.2 | Cozinheiro N1–N5, receitas vanilla e rotina física |
| R0.9.3 | Transportador N1–N5 e logística física |
| R0.9.4 | XP, benefícios profissionais e identidade visual |
| R0.9.5 | Sociedade integrada, receitas raciais, refeitórios e teste real |
| R0.9 final | Candidata, documentação, packs e rollback |
| R0.10 | Identidade racial e construções diferenciadas (direção futura) |
| R0.11 | Comércio e diplomacia, cooperação opcional (direção futura) |
| R0.12 | Mundo vivo, visitantes e eventos (direção futura) |
| R1.0 | Polimento, desempenho, balanceamento, documentação e estabilidade |

Branch exclusiva da R0.9: `feat/miguel-r09-economia` (PR #90), reaproveitada para evitar proliferação de branches. Sem novo PR por incremento. Não integrar ou implantar sem autorização.
