# Renaissance R0.3.1 — Integrated Core

[Handoff de Miguel](handoff/MIGUEL_R031.md) · [Evidências e reprodução](RENAISSANCE_R031_VALIDACAO.md)

## Composição e ordem de integração

A branch de revisão parte da ponta autorizada do #12. Os deltas de navegação, Hunts, VeinMiner e auditoria foram compostos apenas na árvore isolada. Os handoffs anteriores seguem acessíveis pelos PRs de origem.

| Linha | SHA usado | Dependência e verificação |
| --- | --- | --- |
| `main` | `be5184c86ff369afff0dea08ab6d90675ffcebff` | Ponta observada, base de #18 e #19. O ímã do VeinMiner foi preservado. |
| [#11](https://github.com/ZogaP/Reinos/pull/11) | `1de3706ac8b44e027edd5552b751003ec00dfad4` | Base comum de #12 e #13, com as correções de Colônia, testes e navegação anteriores. |
| [#12](https://github.com/ZogaP/Reinos/pull/12) | `958e93685d78651e351788cbc43894bbb061108a` | Base imediata da revisão. Mantém huts, índices de cidadãos, postos e arquivos existentes. |
| [#13](https://github.com/ZogaP/Reinos/pull/13) | `c721d1adfb154aed65e5d0f30afb4a8cb68da196` | Recuperação de NPCs e base do #15 e #16. |
| [#15](https://github.com/ZogaP/Reinos/pull/15) | `7b5bc36ef4efc37b37a1b2d7f1d7d5b006f66279` | Orçamento de busca aquática e regressão de agricultura. |
| [#16](https://github.com/ZogaP/Reinos/pull/16) | `704afb543e6f4041439bd39fe6b414aab38480ed` | Abates elegíveis, deduplicação e rotação das Hunts. |
| [#17](https://github.com/ZogaP/Reinos/pull/17) | `67f38e11dcd0a4f68643a0089a11ba6a4978453c` | Recibos idempotentes de contratos e recuperação. Revisar em conjunto com as escritas novas em `dados.yml`. |
| [#18](https://github.com/ZogaP/Reinos/pull/18) | `6fd82b68e31c09f1296bda5f506a8dc6448cc0ea` | Perfis, orçamento, bloqueio de 3×3 e chave `reinos:veinminer_raridade` para equipamentos futuros. |
| [#19](https://github.com/ZogaP/Reinos/pull/19) | `50e4390b708fd51eed7d214d1e63ec961d72f3b0` | Baseline, sonda de carga e auditoria racial. |

A ordem recomendada é revisar a base comum #11, os deltas #12 e #13, as cadeias #15 e #16 → #17, e o #18. Em seguida, revisar o delta R0.3.1 sobre essa composição e aplicar a documentação do #19. Resolver histórico dos handoffs e conferir comportamento de `Trabalho` e `EstoqueBau` em uma cópia de mundo existente. O pipeline visual permanece na frente independente #14.

### Quatro falhas herdadas

O controle de `main` reproduziu três falhas de `RegrasTest` (`niveisTemTempoMinimoIgualParaTodos`, `reinoAtrasadoEsperaMetade`, `habilidadesPorNivelDoReino`) e uma de `PackTest` (`armasReferenciadasPeloPluginExistemNosTresTiers`). Os testes antigos esperavam outras regras de progressão e arquivos de textura vanilla embutidos. A base comum já incorpora `a3cea2f` (expectativas de progressão atualizadas) e `7fb4737` (validação das referências de texturas próprias e vanilla). A composição antes das alterações passou 113/113. O delta preserva a solução existente, sem alterar regras de raça ou arquivos do pack para fazer a suíte passar.

## Trabalho dos NPCs

A sonda anterior observou 14 saídas com cultura madura e não registrava um motivo por saída. O código escolhia um posto terrestre só pela geometria, chamava `moveTo` mesmo com rota ativa e entrava em penalidade de espera quando o NPC deixava de avançar. A R0.3.1 calcula postos com piso, altura, alcance e visão, testa se a rota realmente alcança o candidato e reutiliza o caminho enquanto há avanço. Reavalia candidatos quando o percurso deixa de funcionar, preserva uma tentativa de recuperação e distingue falta de rota, prazo, alvo inválido, expediente, indisponibilidade e reconfiguração.

A reserva usa posição do bloco ou UUID para a presa. Seleção por proximidade para colheita e pedreira e reservas evitam que dois NPCs processem o mesmo alvo. A validação ocorre antes de trabalhar, inclusive para casas privadas e para lenhadores vinculados a uma hut. Por ciclo de trabalho, há até 32 novas buscas, 48 oportunidades de planejamento terrestre e oito confirmações de carga. Cada planejamento testa até três rotas. A busca agrícola também cede após um teto global de colunas examinadas, contando as ignoradas por descarga. O caminho aquático permanece com o navegador do #15.

Agricultores carregam a produção em PDC e usam o mesmo processo de entrega do lenhador vinculado a uma hut. Mineração, coleta de frutos, forja e lenhador legado preservam o crédito por categoria direto. O caçador só credita após confirmar que a presa morreu. A carga retém a mesma sequência se o recebimento falhar. O motivo da falha e o saldo em trânsito podem ser observados separadamente do estoque. As reservas de alvo são refeitas após recarga. As cargas já persistidas no NPC mantêm a sequência.

## Estoque e durabilidade

O comando de soberano `/reino hut bau <id> [categoria]` autoriza o container inteiro dentro da área da hut, do território e fora de casas privadas. Um baú duplo só entra no índice de huts se ambas as metades estiverem vinculadas, carregadas e autorizadas; o inventário combinado conta uma vez. Baús de categoria têm prioridade, seguidos dos gerais. A leitura, retirada e depósito percorrem o mesmo conjunto de inventários carregados. Containers removidos, substituídos ou inacessíveis ficam fora da seleção. Entradas antigas de `huts.yml` sem marcador precisam de nova autorização pelo soberano. No baú legado, a metade apontada pelo vínculo antigo permanece disponível. Para habilitar as duas metades de um baú legado, reafirmar o vínculo mirando nele com `/reino estoque definir`.

O recebimento grava saldo virtual, reserva, resto do rateio e sequência do trabalhador no mesmo `dados.yml`. Uma carga repetida após reiniciar vê o recibo antes de alterar o saldo. A fila física reserva uma quantidade do virtual no YAML, aponta para uma identidade de container já salva e grava itens e recibo no mesmo snapshot de uma metade do baú. A confirmação só retira a ordem após o flush do Paper. Se o baú válido lotar antes de receber, a reserva volta ao virtual. Se o container reservado desaparecer e não houver evidência do recibo, a ordem fica retida para conferência. A fila física tem uma ordem global por vez. Reservas pendentes não são contabilizadas como saldo livre.

O volume do ensaio é `ext4`. A escrita YAML faz force do arquivo, substituição atômica e force do diretório. Foram ensaiados cortes antes e depois do crédito no Paper. A produção precisa homologar o filesystem de destino, as opções de persistência do Paper e a recuperação a partir de backup de `dados.yml`, `contratos.yml`, `huts.yml`, regiões e entidades do mesmo ponto. O flush síncrono da região tem custo medível. A janela entre **colher o bloco e o Paper salvar a entidade com a nova carga** ainda cruza dois componentes do mundo. Os testes de queda certificam as transições a partir do recebimento de uma carga identificada e da reserva de depósito. A implantação também depende de testar restauração com mundos existentes, cliente e movimentação de jogadores junto aos containers.

A tabela racial orienta a revisão com Felipe. [Matriz de raças e profissões](RENAISSANCE_R031_RACAS.md)
