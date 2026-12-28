# Problemas conhecidos

| Problema | Evidência e escopo | Próxima validação | Responsável |
| --- | --- | --- | --- |
| Deslocamento de tritões | O [PR #10](https://github.com/ZogaP/Reinos/pull/10) valida a ocupação do percurso misto e recalcula a rota bloqueada. | Corredor com teto baixo, porta de ferro e porta de madeira exercitados em Paper. Validar também os acessos do Bila em cópia de teste. | Miguel |
| Agricultura seca | O PR #10 habilita cultivo terrestre em área coberta do reino e mantém o cultivo de algas. | Confirmados replantio das quatro culturas, preservação da base de alga e transporte ao baú em Paper descartável. | Miguel |
| Trabalhador preso | O percurso é reavaliado ao perder progresso ou encontrar bloqueio. A busca por posto ou alvo é limitada e retoma após o intervalo. | A mesma entidade voltou a trabalhar quando o acesso ficou operável. Validar outros formatos de entrada e chunks da cópia do Bila. | Miguel |
| Contador de serviços | O 0/60 é a vistoria de ampliação de `MateriaisObras`. A disponibilidade do habitat e a chegada ao posto impediam a execução em cúpulas secas. Uma ampliação já paga também podia ficar fora do agendamento com obra automática desligada. | No Paper, confirmou-se 0/60, 1/60 e conclusão da evolução com 8 unidades de comida no estoque. Validar o estado original do reino do Bila em cópia descartável. | Miguel |
| Identidade dos tritões após reinício | A inicialização recriava os trabalhadores de reinos tritões de jogadores. A chamada automática foi removida no PR #10. | Mesmo UUID, nível 2 e oito unidades de comida confirmados após reinício no cenário descartável. Repetir na cópia do Bila. | Miguel |
| Estoque e Colônia | `EstoqueBau` trabalha com um ponto vinculado; o planejador multibaú do PR #8 está em revisão, sem integração física. | Testar baú duplo, inventário cheio, reinício e salas em chunks diferentes. | Felipe |
| Testes históricos desatualizados | Contexto registra diferenças em `RegrasTest` e `PackTest`. O PR #8 contém ajustes e CI verde no seu próprio SHA. | Comparar a base e a revisão da Colônia com a mesma versão de Java/Paper. | Compartilhado |
| Concorrência e desempenho | Contexto técnico sinaliza leitura de `Armazem` no chat assíncrono e I/O de YAML na thread principal. Sem perfil atual de carga. | Medir MSPT e rever acesso a estado mutável com várias vilas ativas. | Compartilhado |
| Proteção de móveis e plantações do Mundo | O contexto técnico pede revisão da integração com proteções Bukkit. | Conferir colocação/remoção em território protegido em servidor descartável. | Compartilhado |

A comparação do JAR do servidor com a árvore atual permanece pendente. Registre em Issue a reprodução, a versão e o commit envolvidos quando houver evidência nova. [Contexto técnico original](../CONTEXTO_PROJETO.md)
