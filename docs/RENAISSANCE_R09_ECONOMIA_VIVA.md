# Renaissance R0.9 — Economia Viva
Aprovado por Felipe em 29/12/2026. Direção oficial de desenvolvimento; números abaixo são parâmetros iniciais para testes e ajuste, não funcionalidades prontas.

## Princípios
- Minecraft Vanilla+: cidadãos físicos com camas, casas, rotinas, trabalho, descanso e entregas visíveis. Nada de substituir por produção abstrata padrão.
- Construções livres reconhecidas no mundo; huts N1–N5. Marcadores acessíveis no early game, sem atril/estante ou diamante como requisito de craft.
- Solo pode construir grandes reinos. Comércio opcional, sem manutenção punitiva, dependência obrigatória de outros reinos ou penalidades offline desproporcionais. Não migrar banco sem justificativa.
- Reutilizar sistemas, identificadores, assets, recibos e registros existentes; preservar mundos, UUIDs, inventários, packs, permissões e identidade racial.
- Branch única R0.9: `feat/miguel-r09-economia`, PR #90 em rascunho. Felipe coordena a consolidação #89; Miguel desenvolve R0.9. Não criar branches por subetapa. Atualizar a base em avanço normal coordenado depois da consolidação, sem force push; não fazer deploy/merge na main sem autorização.

## Roadmap e portões
| Marco | Escopo | Aceite |
|---|---|---|
| R0.9.1 | Fundação econômica (#90 sobre #89) | ciclo integrado, consumo físico/virtual/reserva, queda abrupta, reinício, rollback, conservação |
| R0.9.2 | Cozinheiro | hut N1–N5, receitas vanilla, coleta e preparo físico, entrega, recuperação |
| R0.9.3 | Transportador | posto N1–N5, pedidos, rotas, reservas, carga em trânsito, prioridades e retomada |
| R0.9.4 | Mestres de ofício | XP por atividade única, benefícios equilibrados, identidade visual, sem farm artificial |
| R0.9.5 | Sociedade integrada | refeitórios, receitas raciais, rotas terrestres/tritãs, clientes reais e ciclo normal |
| R0.9 final | Candidata | dois plugins e packs compatíveis, testes, desempenho, documentação, hashes e rollback |

## Cozinheiro
O cidadão acorda, busca ingredientes no estoque, prepara na cozinha, entrega e retorna à rotina. Sem ingredientes não produz; busca outra receita disponível ou aguarda/descansa. Não exigir cozinha para alimentação básica.
| Nível | Nome | Infraestrutura cumulativa proposta | Bônus de velocidade de trabalho |
|---|---|---|---:|
| N1 | Cozinha rústica | fornalha, bancada, barril | 0% |
| N2 | Cozinha equipada | defumador | 5% |
| N3 | Cozinha comunitária | segundo recipiente e bancada adicional | 10% |
| N4 | Cozinha especializada | estações adicionais | 15% |
| N5 | Cozinha real | área de preparo e armazenamento ampliados | 20% |

Marcador conceitual: 6 tábuas, pão, fornalha e barril (validar grade, colisões de receitas/IDs e requisitos atuais). Aparência de colher/panela, distinção legível por níveis. Não impor formato fixo ao prédio. Não cobrar upgrade sem ganho.

Receitas piloto: 3 trigos → 1 pão; batata, carne ou peixe crus → unidade cozida + combustível conforme regras vanilla; cogumelos e tigela → ensopado; abóbora, açúcar e ovo → torta. Receitas de nível 1 para pão e cocção básica; nível 2 para ensopado e torta. Validar ingredientes, combustível, recipientes e resultados na edição em uso; não gerar itens gratuitamente. Não confundir unidade de alimento no estoque categorizado com item físico: mapear e testar conversões sem criar valor por ida e volta. Integrar ao registro de itens existente.

Receitas raciais propostas (efeitos, custos e desbloqueios a calibrar):
- Caldo das Marés (tritões): algas, bacalhau, tigela; benefício temporário discreto de natação.
- Torta do Bosque (fadas): frutas doces, mel e trigo; recuperação temporária discreta.
- Ensopado Real: carne, batata, cenoura e tigela; festas/assentamentos maiores.
- Preservar utilidade dos alimentos comuns, sem dependência racial compulsória. Conferir poderes, cooldowns, IDs e receitas já existentes antes de implementação.

## Transportador
Não produz recursos. Move cargas reais entre postos e armazéns, com reserva exclusiva e recibo idempotente. Trabalhadores antigos continuam entregando por conta própria; logística é opcional. Reusar almoxarife/logística existente se aplicável; não duplicar sistemas.
| Nível | Capacidade proposta por viagem | Bônus de trabalho (não caminhada) | Função |
|---|---:|---:|---|
| N1 | 8 | 0% | dois postos |
| N2 | 16 | 5% | vários destinos |
| N3 | 24 | 10% | prioridade por demanda |
| N4 | 32 | 15% | consolidar entregas |
| N5 | 64 | 20% | logística avançada |

Prioridades: (1) comida dos cidadãos, (2) ingredientes da cozinha, (3) materiais do construtor, (4) produção dos trabalhadores, (5) excedentes. Evitar starvation de tarefas de menor prioridade. Respeitar capacidade real, território, permissões, bloqueio manual, baú duplo, inventário cheio e rotas aquáticas. Não teleportar carga como padrão.

## Alimentação integrada
Agricultor → armazém → cozinha → reserva/estoque → população. Lenhador/minerador → armazém → construtor. Transportador atende pedidos entre os pontos. PR #90 é a autoridade de consumo coletivo; preparar/transportar/animação de refeição jamais deve causar segunda cobrança. Reserva, produção inteira e estoque retirável, preservando frações e relógio. Festas não usam reserva dos cidadãos. Refeitório/taverna opcional e cúpula tritã; falha de rota ao refeitório não pune automaticamente fome/lealdade. Validar como o estoque físico e virtual convivem com a produção já creditada para impedir crédito duplo.

## XP e balanceamento
Hut = infraestrutura; XP = habilidade pessoal; raça = especialização. Candidato: níveis N1–N5, bônus de velocidade 0/3/6/9/12%, thresholds ilustrativos 0/100/350/900/2000 de XP. NÃO substituir os limiares existentes do #87 sem calibração/migração compatível. XP somente por atividade concluída com recibo único, nunca por movimentação repetida do mesmo lote. Somar bônus de infraestrutura e ofício com teto proposto de 35% (sem empilhar bônus raciais indefinidamente); tempo de ciclo = base/(1+bônus). Comparar com regra já aplicada a cada ofício antes de alterar.
| Profissão | 5 | 10 | 25 | 50 |
|---|---:|---:|---:|---:|
| Agricultor | 1 | 2 | 5 | 10 |
| Lenhador | 1 | 2 | 4 | 8 |
| Minerador | 1 | 2 | 4 | 8 |
| Construtor | 1 | 2 | 5 | 10 |
| Cozinheiro | 0 | 1 | 2 | 4 |
| Transportador | 0 | 1 | 3 | 6 |
| Livre/outros | 1 | 0 | 2 | 4 |
Distribuição de referência, nunca obrigação. 5: fundação e trabalho manual; 10: cozinha e logística; 25: equipes e postos; 50: grande reino autônomo. Não limitar solo.

## Direção artística
[Caderno com as 22 referências](RENAISSANCE_R09_REFERENCIAS_CLAUDE.md). Modelos originais Blockbench, pixel art Vanilla+, silhueta legível, reutilizar roupas/IDs/pipeline existentes. Cozinheiro: avental, colher, luvas, chapéu simples; movimentos de cortar, mexer, preparar, entregar. Transportador: mochila, bolsas laterais e caixas; carregar, retirar, depositar e descansar sem carga. Tritões: conchas, algas, tons aquáticos, ferramentas adaptadas; fadas: folhas, flores e tecidos naturais. Marcadores N1–N5, utensílios, alimentos, decoração para cozinha, armazém, refeitórios e assentamentos. Usar referências como inspiração, não copiar assets protegidos. Sem substituir cidadãos físicos. Claude segue exclusivamente na GammaIA até liberação; validar pack, geometria, desempenho e cliente, preservando assets anteriores.

## Integridade e aceite técnico
- Uma carga: origem disponível → reserva exclusiva → retirada/em trânsito → recibo único/entrega → destino disponível. Um recurso não pode estar disponível em dois pontos simultaneamente.
- Testar dois transportadores concorrentes, retirada manual, baú cheio, remoção/downgrade de hut, morte/demissão, chunk descarregado, rota bloqueada, retomada, repetição de recibo, reinício limpo, queda abrupta nos limites de gravação mundo/YAML (recibo sozinho não garante atomicidade), rollback e conservação de todos os insumos/resultados, inclusive combustível.
- Testar festas com estoque ocupado/insuficiente, tempo offline longo seguido de vários ciclos, frações e alimentação/escassez com mudança de população; garantir que receita não cria recursos nem XP artificial.
- Paper descartável, Maven dos dois plugins, matriz 10/25/50, dia normal com clientes e cenário aquático/terrestre, medir TPS, MSPT médio/p95, heap, SEM_ROTA e recuperação. Metas iniciais 50 cidadãos: TPS ≥19,5, MSPT médio ≤10 ms, p95 ≤25 ms, nenhuma duplicação/perda indevida/carga abandonada irrecuperável. Reutilizar rotas e repartir trabalho por tick; não forçar chunks indiscriminadamente.
- Evidências anteriores #90: 186 JUnit e 26 jobs regressão relatados no SHA b514dd9; 5/5 jobs workflow R0.9 no SHA 199f63c (run 52580863035); 50 cidadãos 19,98 TPS/2,81 ms médio/6,81 ms p95 em cenário acelerado, não certifica novas profissões. R0.9.1 continua pendente da base integrada #89, ensaio de crash e ciclo normal.

## Responsáveis
Felipe/ChatGPT: arquitetura, integração, aprovação e release. Miguel/GPT: R0.9 na branch única, commits pequenos e handoff. Gemini: design/balanceamento de receitas e progressão, sem escrever código concorrente. Muse: conceitos visuais. DeepSeek: auditoria de conservação. Claude: modelagem depois de liberação da GammaIA. Coordenação na Issue #45 e PR #90.
