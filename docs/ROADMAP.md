# Roadmap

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

## Renaissance R0.2 � Motor Universal de Huts

- N�cleo de n�veis 1�5, registro e persist�ncia YAML implementados em feat/renaissance-huts.
- Pr�ximo passo: ligar registro de estruturas existentes, trabalhadores e invent�rios f�sicos aos servi�os do servidor e testar em Paper descart�vel.

## Renaissance R0.3

- Em andamento na branch `feat/renaissance-huts`: registro em jogo por atril, seleção de área, menu de consulta, vínculos, baú e custo de melhoria.
- Pendente antes de homologação: vínculo com rotinas de trabalho, distribuição em baús, segurança da coleta, requisições e livro Crônicas do Reino.
