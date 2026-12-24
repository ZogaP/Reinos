# Renaissance R0.3 — Integrated Core Build

Estado de integração em 24/12/2026. A base compartilhada observada é `be5184c86ff369afff0dea08ab6d90675ffcebff`. A inspeção do Git cobre o estágio de desenvolvimento. A classificação do servidor de produção permanece a informada na auditoria independente.

[Handoff de Miguel](handoff/MIGUEL_R03.md)

## Revisões e dependências

| Revisão | Situação e critério |
| --- | --- |
| [#11](https://github.com/ZogaP/Reinos/pull/11) | Linha de homologação anterior. Já incorpora a integração da Colônia do #8 e o trabalho submerso do #10. Comparar a árvore resultante antes de reaplicar qualquer trabalho desses PRs. |
| [#13](https://github.com/ZogaP/Reinos/pull/13) | Sobre o #11. Preserva NPCs e UUIDs na recuperação do Aquário. Muda `Vida`, `Rotina`, `HabitatCidadao` e `NavegacaoTritao`. A integração precisa preservar essas rotinas quando acrescentar as huts. |
| [#15](https://github.com/ZogaP/Reinos/pull/15) | Sobre o #13. O limite da busca desconta apenas visitas válidas. O Paper já comprovou alternativa ao bloquear a porta, colheita, baú cheio, liberação de espaço e três reinícios. Repetir a regressão com os destinos de armazém do #12. |
| [#16](https://github.com/ZogaP/Reinos/pull/16) | Sobre o #13. O golpe fatal elegível, placar e deduplicação por UUID têm regressão em Paper. Isolado do #15 no código. |
| [#17](https://github.com/ZogaP/Reinos/pull/17) | Sobre o #16. Corrige a janela de perda de prêmio e passou nos dois cortes abruptos, no CI e na regressão R0.1. Alteração pontual em `Armazem.java` aprovada por Felipe. Revisar a compatibilidade do filesystem e a restauração coordenada. |
| [#18](https://github.com/ZogaP/Reinos/pull/18) | Sobre `main`. Altera `Utilidades` e acrescenta `VeinMiner`. Os 109 testes locais passaram na composição descartável com o #15. Valores de homologação. Pendente teste com cliente e de proteções externas. |
| [#12](https://github.com/ZogaP/Reinos/pull/12) | Sobre `main`, ponta `958e936`. Huts com registro Bukkit, lenhador vinculado e distribuição física inicial. Experimental até homologar ciclo integral, autorização de containers, baú duplo, descarga e reinício. Acrescenta ganchos em `ReinosPlugin`, `Trabalho` e `EstoqueBau` após a base comum com o #11. |
| [#14](https://github.com/ZogaP/Reinos/pull/14) | Direção artística e assets em frente de Felipe. Huts funcionam com atril e equipamentos podem usar PDC antes da integração artística. |

Ordem proposta para revisão de Felipe. Fechar a árvore funcional #11 → #13. Aplicar a correção do #15 e a cadeia #16 → #17, em qualquer ordem entre as duas cadeias de código. Validar o #18 cedo, em cópia conjunta, sem depender de huts. Adaptar os deltas reais do #12 à árvore resultante sob coordenação de Felipe. A composição #15 + #18 nesta sessão copiou apenas as duas classes da mineração para um checkout de teste. O único delta prévio em `Utilidades` era o ímã já preservado pelo #18. Os handoffs de Miguel se sobrepõem entre as branches e precisam ser conciliados como histórico. O #12 e o #15 têm ancestral comum `1de3706ac8b44e027edd5552b751003ec00dfad4`. A comparação a partir dele não mostrou arquivos editados em comum. A dependência é funcional entre as novas rotas, o carregamento e os destinos de estoque.

Para uma build candidata, reproduzir os cortes das Hunts e validar a troca de versão com backup em conjunto de `dados.yml` e `contratos.yml`. Em cópia de mundo existente, conferir IDs de reino e cidadãos, posições, moradias, dados PDC, baú legado, progressão e restauração. Homologar por cliente mineração, rotinas terrestres e transições aquáticas. Comparar proteção de terrenos no Paper com os plugins ativos no destino. Inventários físicos e dados do plugin precisam de um plano coordenado antes de liberar transporte multiestoque. `huts.yml` é adicional, sem migração automática do baú legado. Integrar assets depois do contrato de IDs e de aceitação de Felipe.

## Trabalhadores e profissões

A leitura de código distingue atribuição persistida da tarefa em andamento. `Vida` mantém profissão e índice no NPC. `Rotina` arbitra expediente e habitat. `Trabalho` agenda tarefas em memória, evita alguns alvos já reservados e descarta tarefas órfãs. O trabalhador terrestre usa o pathfinder do Paper. O aquático procura postos acessíveis, mantém uma rota com prazo e reavalia bloqueios. Na recarga, os alvos são recalculados e as cargas persistidas no PDC podem continuar. O PR #15 já confirma esse fluxo para o agricultor tritão em um caso real de teste.

| Profissão | Seleção, navegação e trabalho | Transporte e estoque |
| --- | --- | --- |
| Lenhador | Árvores naturais, limite de troncos, proteção de construções e replantio de muda quando o tipo oferece uma. Ferramenta equipada pelo serviço. | Na linha #15, créditos por corte vão direto ao estoque. No #12, o lenhador atribuído carrega madeira no PDC e caminha a um destino. A distribuição física pode usar outro baú que o trabalhador não visitou. Falta homologação ponta a ponta no #12. |
| Agricultor terrestre | Busca trigo, cenoura, batata e beterraba maduros. Trabalha em alvo real e reinicia a idade. O replantio não consome sementes do estoque. | Crédito por categoria direto ao estoque e à reserva conforme a cota. |
| Agricultor e coletor tritão | Escolha por proximidade entre canteiro seco protegido e algas cultivadas. O topo de alga é retirado com a base preservada. A espera de rota e a alternativa constam no #15. | Carga persistida no trabalhador e deslocamento real até o baú. O #15 validou transição para a contingência virtual, liberação de espaço e saldo final após reinícios limpos. |
| Coletor terrestre | Busca de bagas, melancias, abóboras e de cultivo como contingência. Reseta bagas e remove frutos maduros. | Crédito direto por categoria. Sem entrega física própria. |
| Minerador, inclusive submerso | Seleciona bloco da pedreira, navega e retira o bloco real. O aquático revalida o posto e repõe água. A interação terrestre admite distância maior. | Produção de uma unidade por categoria lançada diretamente. |
| Caçador terrestre | Persegue presa elegível e apresenta um arco, mas o trabalho aplica dano direto. Credita comida e couro sem aguardar confirmação da morte. | Crédito virtual por categoria e supressão de drops de abates atribuídos a NPCs. Reserva de presa e confirmação de morte ainda necessárias. |
| Ferreiro, inclusive submerso | Navega a um ponto de forja. Usa animação e produção por chance, sem cadeia real de insumos. | Crédito direto. Sem transporte próprio. |
| Guarda | Papel de patrulha e combate; a profissão está enumerada em `Regras`, porém o ciclo produtivo é de cidadãos. | Fora do fluxo de transporte. |
| Transportador | Não existe uma profissão separada. O agricultor tritão e o lenhador atribuído do #12 transportam a própria carga. | Aproveitar esses fluxos existentes para ampliar a logística. |

Proposta para Felipe. Expor o estado observado da tarefa em `Trabalho` e reaproveitar `Rotina` para expediente e descanso. Usar aguardando, buscando, trabalhando, transportando, armazenando, bloqueado, sem ferramenta e sem espaço apenas para transições verificáveis. Hoje as ferramentas são atribuídas pelo serviço, portanto o estado de falta depende de um futuro contrato de equipamento. Reter carga até confirmar destino e quantidade aceita. Persistir a carga e sua identidade, revalidar o recurso depois de retomar a tarefa e liberar reservas expiradas. Limitar recálculos por cidadão, invalidar após mudanças e medir tentativas e retomadas nos mesmos mapas. No caçador, marcar uma presa por prazo e creditar apenas uma morte confirmada, com um único mecanismo de entrega.

## Contrato proposto para armazenamento

| Campo ou operação | Contrato a alinhar |
| --- | --- |
| Área e identidade | Reutilizar `Hut.Tipo.ARMAZEM` e o registro de área. Identificar container por mundo e bloco, com uma chave canônica para as duas metades do baú duplo. |
| Autorização | No #12, o comando de vínculo confere container e mundo. Ainda precisa conferir inclusão na área e permissão do reino para cada posição. Revalidar ao usar e invalidar quando o bloco é removido, destruído ou substituído. A identidade por objeto `Inventory` merece teste com wrappers distintos e baú duplo. |
| Seleção | Consultar apenas containers autorizados em chunks já carregados. Priorizar categoria e capacidade. Entre destinos equivalentes, escolher rota alcançável e menor custo, com desempate estável. |
| Transporte | `Trabalho` pede destino e caminha até o container. `EstoqueBau` confirma o que cabe no inventário naquele momento. Se o jogador preencher ou remover o baú, conservar o restante em carga e replanejar com prazo. |
| Concorrência e reinício | Enfileirar decisões na thread principal. Reservas temporárias de espaço não contam como itens. Separar saldo em trânsito de saldo armazenado e identificar cada entrega. Um recibo só confirma o que foi efetivamente transferido. Testar quedas entre gravação de entidade, inventário do chunk e YAML antes de afirmar entrega exatamente uma vez. |
| Contingência | Baú vinculado prévio e estoque virtual continuam disponíveis por configuração. A consulta e a retirada devem ler os mesmos depósitos que a inserção usa. O #12 adiciona distribuição à entrada, com APIs antigas de consulta/retirada ainda centradas no baú legado. Definir como material em contingência volta ao físico. |

A mudança de interfaces em `Trabalho` e `EstoqueBau` fica para alinhamento com Felipe. Priorizar confirmação de entrega, autorização espacial e inventário consultável antes de novos postos ou profissões.

## Raças e acumulação

A tabela resume atributos base e poderes observados no código, além dos casos que merecem homologação. Árvore, arma e equipamento podem acrescentar efeitos sobre essas camadas. Nenhum ajuste racial foi aplicado.

| Raça | Vantagens e contrapartidas atuais | Revisão proposta a Felipe |
| --- | --- | --- |
| Humano | Atributos base equilibrados. Tenacidade reduz efeitos negativos em 25%. A descrição promete evolução mais barata, porém as rotas de custo inspecionadas usam a mesma tabela para todos. | Alinhar descrição à regra vigente ou aprovar desconto único com teste de custo, cancelamento e retomada. |
| Anão | +30% de velocidade de quebra, dois pontos de vida extra, redução de movimento, Resistência ao Fogo renovada e Pele de Pedra. A arma já aciona 3×3 a partir do nível 3, enquanto a descrição do nível 3 fala em repulsão. A árvore também concede velocidade e chance de minério extra. | Medir lava, dano, durabilidade e progressão da arma. Confirmar o nível do 3×3 e manter exclusividade com VeinMiner. |
| Gnomo | Pequeno, pouca vida e menor alcance corpo a corpo. Esquiva e extração de gemas, com bônus de equipamento e árvore. | Conferir chance e itens acumulados por quebra inicial. Medir mineração e ganho por abate em farms. |
| Elfo | Mobilidade, pulo, visão noturna e menos vida. Poder amplia o próximo disparo. O arco racial nível 3+ dispensa consumo e marca a flecha como recolhível só em Criativo. | Testar flecha comum, especial e Infinity em Sobrevivência, incluindo perda de durabilidade e efeito de perfuração. |
| Elfo sombrio | Visão noturna, força à noite e invisibilidade em condições de escuridão. Exposição solar impõe penalidades. | Medir combinação de invisibilidade, força, armas e transições de iluminação. |
| Goblin | Corpo reduzido, mobilidade e pouca vida. Cegueira de área, com vantagem de roubo indicada na origem. | Verificar o valor efetivo de saque, assim como os limites contra alvos sob proteção. |
| Orc | Mais vida e dano, menor velocidade. Fúria amplifica dano de ida e de volta. | Testar acumulação com arma, atributos de classe e resistência. |
| Meio-gigante | Muito mais vida, força, corpo maior e movimento menor. Pisada empurra inimigos. | Verificar colisões e limites de dano em estruturas e em PvP. |
| Draconiano | Resistência ao Fogo renovada, sopro ofensivo, lentidão em água. | Comparar resistência com a do Anão e verificar remoção de efeitos na troca de origem. |
| Morto-vivo | Respiração aquática, alimento reposto e drenagem de vida. Sol é a principal contrapartida. | Verificar custo de sustento e acúmulo de cura. |
| Tritão | Respiração, nado, visão e mineração submersa. Mineração em terra tem fator padrão 0,20, há intervalo para colocar blocos fora da água e gestão de hidratação. Prisão das Marés funciona em terra. | Avaliar utilidade fora da água sem anular habitat. Medir velocidade de disparo da fila do VeinMiner sob fadiga em terra e com equipamento aquático. |
| Licantropo | Forma noturna com mais tamanho, força e velocidade. Bote e sangramento. | Medir transição dia/noite e combinação da arma com sangramento. |
| Fada | Voo e queda lenta, corpo muito pequeno e vida reduzida. Poder de levitação. | Medir mobilidade em combate e custo da exposição. |
| Múmia | Alimentação reposta, respiração aquática e imobilização. Vulnerabilidade ao fogo. | Conferir resistência efetiva contra fogo e permanência de efeitos após trocar equipamento. |
| Vampiro | Visão noturna, morcego, cura por mordida e exposição ao sol. | Medir sustentação com sangue e cura combinados. |
| Saci | Velocidade alta, impulso de vento e menor vida. | Limitar a combinação de deslocamento de classe, efeito e arma pelo resultado medido. |
| Aracnídeo de Anansi | Mobilidade e controle por lentidão, com vantagem de terreno indicada no design. | Conferir o que é atributo aplicado, condição ativa ou texto de origem. |
| Kitsune | Velocidade, furtividade, reposicionamento e menos vida. | Testar janelas de invisibilidade e interação com ataques. |
| Escolhido de Valhalla | Vida e dano extras, corpo maior, absorção e resistência. | Medir sobreposição de fontes de mitigação. |
| Arbóreo | Vida extra, corpo maior, menor velocidade e vulnerabilidade a fogo. Regeneração e resistência ativa. | Testar contrapartida contra fogo e sustentação com efeitos externos. |

O VeinMiner dispara uma quebra de jogador na origem e aplica loot vanilla aos extras. Na progressão normal, o bônus de minério da árvore e as runas são acionados pelo evento de quebra, então o modo progressivo mantém uma oportunidade inicial. O 3×3 legado tem seu próprio fluxo de eventos e ainda merece revisão de desgaste, custo e progressão. As imunidades desta tabela precisam de teste de combate real quando equipadas com melhorias e itens de outros sistemas.

## Desempenho em Paper

As medições e os comandos de reprodução estão no [apêndice de desempenho](RENAISSANCE_R03_DESEMPENHO.md). Os resultados da sonda usam server ticks de um mundo sintético e não equivalem a capacidade de produção. Propor rodízio entre reinos, orçamento de varredura também para colunas ignoradas, cache territorial invalidado por alterações e pausa ao descarregar. Medir cache frio e quente separadamente. Para rotas, preservar a tentativa e o ritmo enquanto houver progresso, com prazo curto para bloqueio. Medir novamente no mesmo mundo e com a mesma composição.
