# Problemas conhecidos

| Problema | Evidência e escopo | Próxima validação | Responsável |
| --- | --- | --- | --- |
| Deslocamento de tritões | A base exige espaço submerso em cada ponto da busca, reutiliza rotas e escolhe o primeiro posto geométrico. O [PR #10](https://github.com/ZogaP/Reinos/pull/10) corrige seleção do posto e recuperação de rota aquática. | Validar portas e transição para cúpula. Consulte o [handoff](handoff/MIGUEL.md) para os casos já testados. | Miguel |
| Agricultura seca | `HabitatCidadao.podeTrabalhar` exige olhos na água para tritões. `Trabalho.novaTarefa` procura algas para agricultor/coletor tritão. `FazendaCidadao` escolhe local e produção tritã submersos. | Reproduzir numa cúpula com acesso fisicamente transitável e inspecionar cada uma das quatro culturas terrestres. | Miguel |
| Trabalhador preso | Rotina e trabalho já têm detecção parcial de falta de progresso, com critérios diferentes. Confirmar em qual etapa o cidadão fica retido e qual ação reinicia a tarefa. | Testar rota obstruída, chunk descarregado e remoção de bloqueio com o mesmo cidadão. | Miguel |
| Contador de serviços | Relato de prioridade. Tela, fluxo, valor esperado e causa ainda precisam de identificação. | Registrar comando/tela, configuração e diferença antes/depois de uma única ação. | Miguel |
| Estoque e Colônia | `EstoqueBau` trabalha com um ponto vinculado; o planejador multibaú do PR #8 está em revisão, sem integração física. | Testar baú duplo, inventário cheio, reinício e salas em chunks diferentes. | Felipe |
| Testes históricos desatualizados | Contexto registra diferenças em `RegrasTest` e `PackTest`. O PR #8 contém ajustes e CI verde no seu próprio SHA. | Comparar a base e a revisão da Colônia com a mesma versão de Java/Paper. | Compartilhado |
| Concorrência e desempenho | Contexto técnico sinaliza leitura de `Armazem` no chat assíncrono e I/O de YAML na thread principal. Sem perfil atual de carga. | Medir MSPT e rever acesso a estado mutável com várias vilas ativas. | Compartilhado |
| Proteção de móveis e plantações do Mundo | O contexto técnico pede revisão da integração com proteções Bukkit. | Conferir colocação/remoção em território protegido em servidor descartável. | Compartilhado |

A comparação do JAR do servidor com a árvore atual permanece pendente. Registre em Issue a reprodução, a versão e o commit envolvidos quando houver evidência nova. [Contexto técnico original](../CONTEXTO_PROJETO.md)
