# VeinMiner de homologação

A fila processa uma etapa por vez e alterna entre jogadores. `utilidades.veinminer` é a chave do servidor. `/veinminer ativar`, `desativar` e `status` preservam as preferências individuais. A fila exige quebra inicial autorizada, Survival, picareta compatível, mesma mão e jogador a até seis blocos do início. O raio da tabela se mede em três dimensões a partir do primeiro minério e vale para os blocos da jazida.

| Perfil | Blocos incluindo o inicial | Raio |
| --- | ---: | ---: |
| Madeira a diamante | 64 | 12 |
| Netherite | 80 | 14 |
| Renaissance comum | 80 | 14 |
| Incomum | 96 | 16 |
| Raro | 112 | 18 |
| Épico | 128 | 20 |
| Lendário | 128 | 24 |

Os padrões e limites ficam em `VeinMiner`. Para alterar uma homologação, configure `utilidades.veinminer-homologacao.<perfil>.blocos` e `.raio`. Os nomes dos perfis são `vanilla`, `netherite`, `comum`, `incomum`, `raro`, `epico` e `lendario`. As chaves antigas `veinminer-limite` foram substituídas por esse perfil. `utilidades.veinminer-homologacao.passos-por-tick` tem padrão 8 e intervalo de 1 a 32. A confirmação da quebra inicial, a leitura de um candidato ou seu descarte também consomem um passo. Cada expansão verifica até 26 vizinhos, apenas em chunks carregados. Esses valores são candidatos à homologação.

O item personalizado é identificado por PDC `reinos:veinminer_raridade` do tipo string, preenchido pelo futuro serviço de equipamentos. Ícone, lore e texturas têm apenas função visual. Itens com metadado desconhecido usam o perfil do material. A picareta racial anã que já ativa 3×3 fica com o modo racial, assim como os eventos secundários dela. A escavação por área cancela uma extração em andamento, e a pá mantém o clique do caminho de terra. O graveto ou os comandos do `/escavar` continuam marcando a seleção.

A quebra extra usa loot, XP e desgaste do Paper. Os itens vão para o minério inicial e o XP aparece na posição de cada minério. O bloco inicial preserva sua progressão normal. Os extras verificam território, spawn e marcação de bloco colocado sem redisparar o evento de progressão, o que evita multiplicar bônus de mineração, pets, runas e placares. Instalações com outras proteções baseadas em `BlockBreakEvent` precisam de integração específica antes de homologar nesses espaços. Filas são efêmeras e o reinício abandona trabalho futuro. Bloco já quebrado, item no mundo e inventário seguem o salvamento normal do Paper.

## Evidência

Em Paper 26.3 build 273, a sonda executou quatro operações de jogadores simulados e removeu 50 minérios extras. Aplicou o teto configurado de três por tique, observou três raios vanilla de 12 e 14 extras disponíveis na jazida lendária da fixture, manteve Silk Touch e levou 50 itens ao bloco inicial. Cada ferramenta recebeu o desgaste correspondente. A segunda jazida removeu 64 blocos contando o ponto inicial e manteve a ferramenta inquebrável. A sonda passou em proteção territorial alterada em execução, cancelamento ao trocar slot, flag, precedência da arma racial, clique da pá e borda de chunk. O clique e o jogador inicial são simulados, enquanto blocos, drops, durabilidade e agendamento são reais.

Para reproduzir, compile `testes/paper/VeinMinerHomologacao.java` contra o JAR Reinos e a API Paper e use `testes/paper/veinminer-plugin.yml` como `plugin.yml` em um JAR auxiliar. Inicie ambos em mundo plano descartável com `pause-when-empty-seconds=-1`, geração automática de reinos NPC desativada e servidor ouvindo apenas em `127.0.0.1`. A sonda executa ao iniciar e encerra o processo. Confira as quatro linhas `VEIN_PASS` e a ausência de `VEIN_FAIL`.

Falta homologar uso interativo em cliente, Fortune, Unbreaking, XP e reaplicar o teste em uma árvore integrada. A revisão local da suíte retornou 78/82 na base desta frente. O branch de Hunts, com as correções de domínio que já vinham do PR #11, passou com 111/111.
