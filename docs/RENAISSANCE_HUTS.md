# REINOS Renaissance R0.2 — Motor Universal de Huts

A base usa `Hut` como identidade estável por reino e mundo. `Area` reaproveita a regra espacial da Colônia. `RegistroHuts` impede áreas, trabalhadores e inventários compartilhados indevidamente e valida requisitos de evolução até o nível 5. `ArquivoHuts` grava o registro em YAML com substituição atômica. Os primeiros tipos são sede, residência, lenhador, armazém e construtor. O modelo guarda IDs de inventários físicos e índices de cidadãos sem mudar dados dos reinos existentes.

Esta etapa entrega o núcleo e a persistência explícita. Ainda falta ligar os comandos de registro, detecção de construções do mundo, atribuição de trabalhadores e inventários reais aos serviços Bukkit. Nenhuma migração automática ocorre ao carregar mundos antigos.

Referência de design: [MineColonies Wiki](https://minecolonies.com/wiki/), especialmente Town Hall, Residence, Forester, Warehouse e Builder's Hut. O REINOS mantém suas próprias regras de raças, reinos e progressão.
# Renaissance R0.3 em andamento

O serviço `HutsJogo` liga o registro YAML ao comando `/reino hut`. O soberano pode marcar dois cantos, registrar uma estrutura existente com atril como identificador, abrir um menu com botão direito, atribuir ou remover índices de cidadãos, associar um baú e pagar madeira do estoque para elevar o nível até 5. O atril é a representação vanilla provisória. Os identificadores artísticos reservados são `reinos:hut_sede`, `reinos:hut_residencia`, `reinos:hut_lenhador`, `reinos:hut_armazem` e `reinos:hut_construtor`.

Ainda falta integrar as atribuições ao ciclo real de trabalho, entregar em múltiplos baús, impedir a coleta em estruturas e conectar requisições de materiais. O menu atual informa vínculos e não executa mudanças por clique. Não instalar esta build em produção.

## Contratos de R0.3

Os identificadores do piloto art?stico em `feat/renaissance-assets` usam `reinos:huts/hut_sede`, `reinos:huts/hut_residencia`, `reinos:huts/hut_lenhador`, `reinos:huts/hut_armazem` e `reinos:huts/hut_construtor`. O atril vanilla identifica a constru??o at? a integra??o do pacote visual.

Atribui??o usa o ?ndice persistente do cidad?o no PDC. Um lenhador atribu?do procura ?rvores naturais dentro da ?rea da hut, mant?m a prote??o de troncos colocados por jogadores e n?o corta blocos dentro de outras huts. A madeira fica em `reinos:carga_madeira` no NPC at? chegar ao ba? vinculado. O estoque distribui recursos pelos ba?s carregados do armaz?m antes de usar o ba? legado. O livro fica em `/reino hut cronicas`.

A homologa??o local at? este ponto verifica inicializa??o e salvamento no Paper. Falta observar o ciclo f?sico integral de um NPC com colheita, replantio, caminhada e entrega, al?m das requisi??es e reservas.
