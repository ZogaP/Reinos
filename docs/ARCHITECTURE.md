# Arquitetura técnica

| Componente | Entrada e responsabilidades |
| --- | --- |
| Plugin raiz | [ReinosPlugin.java](../src/main/java/br/reinos/ReinosPlugin.java) registra listeners, schedulers, serviços e comandos a partir de [plugin.yml](../src/main/resources/plugin.yml). `Comandos` e `Menus` expõem comandos e inventários de interface. |
| Modelos e armazenamento | `br.reinos.modelo` mantém dados de reino, raça, classe e progressão. `br.reinos.dados` mantém `Armazem`, YAML, gravação atômica e migrações. PDC guarda marcações em entidades, jogadores e itens. |
| Regras | `br.reinos.regras` contém funções testáveis sem servidor, como `CaminhoAquatico`, `EconomiaVila` e `ProgressaoHabilidades`. |
| Vila e cidadãos | `Vida` mantém moradores e papeis. `Corpos` associa o villager ao visual Mannequin. `Rotina` controla fases e delega habitat a `HabitatCidadao`. `Trabalho` procura alvos, agenda e executa tarefas. `FazendaCidadao` cuida de hortas e currais. |
| Navegação | `HabitatCidadao` alterna o controle do morador entre o pathfinder Paper e o nado por pontos de `CaminhoAquatico`. `PortasRaciais` opera portas e portões em runtime. `Evolucao` analisa moradias e obras. A movimentação e a escolha de um alvo de trabalho têm critérios próprios. |
| Estoque e obras | `EstoqueBau` insere ou retira itens de um baú/barril vinculado e retém excedente em `Dados.Reino.estoque`. `Construtor` gerencia fila de obras e `MateriaisObras` resolve materiais e custos. A Colônia do PR #8 adiciona lógica de domínio em uma branch separada. |
| Plugin complementar | [MundoPlugin.java](../mundo/src/main/java/br/reinos/mundo/MundoPlugin.java) e `MundoBootstrap` carregam catálogo, datapack, gerador, eventos e comandos Brigadier. Empacotamento separado em `mundo/pom.xml`. |
| Integração em runtime | Reflexão é usada entre plugins para regras PvP, itens e hospedagem de packs. O prefixo `reinosmundo:` identifica itens customizados por PDC. Packs versionados vivem em `src/main/resources` e `mundo/src/main/resources`. |

Paper 26.3 usa APIs como `Mob.getPathfinder()`, `Mannequin`, Data Components e eventos de lifecycle. O runtime de referência é Java 25. Os dois POMs configuram bytecode Java 21. As tarefas de vila usam o scheduler Bukkit principal e o caminho de integração suportado é Paper. O código toca blocos, inventários e entidades na thread do servidor. Buscas devem respeitar chunks já carregados e ter orçamento explícito.

A recuperação de dados usa backups das migrações e leitura de YAML/PDC existentes. Antes de mudar um formato, defina como ler o formato anterior e como recuperar uma escrita interrompida. A listagem detalhada de comandos, recursos e arquivos de persistência está no [contexto técnico original](../CONTEXTO_PROJETO.md).
