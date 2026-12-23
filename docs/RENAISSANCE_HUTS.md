# REINOS Renaissance R0.2 — Motor Universal de Huts

A base usa `Hut` como identidade estável por reino e mundo. `Area` reaproveita a regra espacial da Colônia. `RegistroHuts` impede áreas, trabalhadores e inventários compartilhados indevidamente e valida requisitos de evolução até o nível 5. `ArquivoHuts` grava o registro em YAML com substituição atômica. Os primeiros tipos são sede, residência, lenhador, armazém e construtor. O modelo guarda IDs de inventários físicos e índices de cidadãos sem mudar dados dos reinos existentes.

Esta etapa entrega o núcleo e a persistência explícita. Ainda falta ligar os comandos de registro, detecção de construções do mundo, atribuição de trabalhadores e inventários reais aos serviços Bukkit. Nenhuma migração automática ocorre ao carregar mundos antigos.

Referência de design: [MineColonies Wiki](https://minecolonies.com/wiki/), especialmente Town Hall, Residence, Forester, Warehouse e Builder's Hut. O REINOS mantém suas próprias regras de raças, reinos e progressão.
