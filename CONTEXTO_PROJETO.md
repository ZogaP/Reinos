# CONTEXTO DO PROJETO — REINOS (& REINOS Mundo)

Documento técnico de referência atualizado após a sincronização integral do repositório local com os `.jar` de produção (`Reinos-0.5.0.jar` e `ReinosMundo-0.1.0.jar`).

---

## 1. Visão Geral e Ambiente

O repositório contém **dois plugins Minecraft independentes, porém integrados em runtime** (nota: no servidor de produção também existe um terceiro plugin auxiliar independente `ConvocacaoReinos-1.0.0.jar`, fora deste repositório):

| Atributo | Plugin Principal (`Reinos`) | Plugin Complementar (`ReinosMundo`) |
| --- | --- | --- |
| **Nome** | `Reinos` (`br.reinos.ReinosPlugin`) | `ReinosMundo` (`br.reinos.mundo.MundoPlugin`) |
| **Versão atual** | `0.5.0` | `0.1.0` |
| **Autor** | Miguel | Miguel |
| **Descritor** | `src/main/resources/plugin.yml` (legado Bukkit/Paper) | `mundo/src/main/resources/paper-plugin.yml` (Paper Plugin + `PluginBootstrap`, `load: STARTUP`) |
| **Objetivo principal** | RPG medieval multiplayer sem mods: **20 raças** (aparência, 168 skins assinadas, escala, acessórios 3D, poderes, armas raciais em 4 estágios, voo de fada/morcego, reserva e rios de sangue), **16 classes** (3 habilidades cada, árvore de habilidades, níveis pessoais 1–20, talentos e missões), fundação/expansão/evolução de reinos (sem espera mínima por dias reais), cidadãos físicos com rotina, trabalho real, fazendas próprias, necessidades e guardas de vila, **portas de tamanhos raciais** (`/portas`), diplomacia com GUI, cercos oficiais (`/cerco`), senado global (`/senado`), estações (`/estacao`), obeliscos do eclipse (`/reino eclipse`), monumentos, postos avançados, chefes mundiais, runas, masmorras co-op, relíquias 1-de-1, profissões/forja, bestiário, mascotes 3D (`/pet`), caça ao tesouro, lojas físicas em baú (`/lojabau`), torneios/contratos/pesca, feiras/festivais, casamentos com buffs, duelos (`/duelo`), utilidades (`/tpa`, `/echest`, `/veinminer`, `/escavar`, TreeCapitator) e Pix QR (`/pix`). | Expansão "modpack server-side" sem mods: 7 biomas raciais via datapack + `ChunkGenerator`, 24 criaturas 3D (modelos `ItemDisplay` e esqueletos articulados + montarias), **104 itens customizados** (incluindo itens celestes e blocos/móveis para todas as novas raças), **86 receitas**, sistema de mana e **8 magias** (com `cajado_estelar`, `amuleto_celeste`, `orbe_retorno`), **5 armas especiais** (com `espada_celeste`), móveis/plantações (`ItemDisplay` + `Interaction`), **25 blocos customizados** via `NoteBlock`, eventos noturnos balanceados (Lua de Sangue, Chuva de Estrelas com limite/jogador, chefe Rei Lich), praça do Spawn protegido (raio 300) e Baú Inicial individual. |

### Plataforma Alvo e API
- **Plataforma:** **Paper** (incompatível com Spigot puro e incompatível com Folia por usar `Bukkit.getScheduler()`).
- **Versão da API do Minecraft:** `26.3` (`io.papermc.paper:paper-api:26.3.build.273-stable`).
- **APIs exclusivas do Paper utilizadas:** `DataComponentTypes` (item model, food, lore, dyed color, enchantment glint override, equippable), `ResolvableProfile`, entidade `Mannequin`, `AsyncChatEvent`, `PrePlayerAttackEntityEvent`, `Player.getCurrentInput()`, `World.getChunkAtAsync()`, `PluginBootstrap`, `LifecycleEvents` (`DATAPACK_DISCOVERY`, `COMMANDS`), `BasicCommand` (Brigadier), `Mob.getPathfinder()`, `NumberFormat.blank()` em Scoreboards.

### Sistema de Build e Java
- **Maven:** `pom.xml` (raiz) e `mundo/pom.xml` — configurados com `<maven.compiler.release>21</maven.compiler.release>` e UTF-8.
- **Scripts de Build Validados (Python + ECJ 3.43.0):**
  - `compilar.py` e `mundo/compilar.py`: compilam com **ECJ** (`-21`, bytecode alvo **Java 21**) usando executável **Java 25** e o classpath da pasta `libraries/` de um servidor Paper 26.3 inicializado, gerando `target/Reinos-0.5.0.jar` e `mundo/target/ReinosMundo-0.1.0.jar`.
  - `testar.py`: compila o projeto e executa a suíte JUnit 5 (`org.junit.jupiter:junit-jupiter:5.11.3`) via `junit-platform-console-standalone`.
- **Linguagem:** 100% **Java** (sem Kotlin). Ferramentas auxiliares de assets em **Python 3** e bots de teste em **Node.js** (`mineflayer`).

### Dependências Externas
- **Dependências de plugins (`depend` / `softdepend`):** **Nenhuma declarada.** Dispensa Vault, PlaceholderAPI, WorldGuard, LuckPerms, SkinsRestorer e bancos de dados externos.
- **Bibliotecas `provided` (via Paper API):** `paper-api`, Kyori Adventure, Gson (`com.google.gson`), Guava (`com.google.common`), JOML (`org.joml`), SnakeYAML.
- **Recursos do JDK usados diretamente:** `com.sun.net.httpserver.HttpServer` (servidor HTTP embutido para entregar resource packs) e `java.net.http.HttpClient` (envio assíncrono de webhooks ao Discord).
- **Acoplamento inter-plugin (via Reflexão em runtime):**
  - `Reinos` → `ReinosMundo`: leitura de PDC `reinosmundo:item`, `reinosmundo:tipo` e criação de itens via reflexão.
  - `ReinosMundo` → `Reinos`: `MundoPlugin.ligarReinos()` delega PvP para `Reinos.combate.pode(Player, LivingEntity)`; `PackMundo` serve `mundo-pack.zip` na mesma porta HTTP (`8164`) via `Reinos.servidorPack.servirExtra(...)`; `Spawn.fundar()` intercepta `/reino fundar` para impor raio mínimo do spawn.

---

## 2. Estrutura de Diretórios e Pacotes

```text
Reinos-main/
├── pom.xml, compilar.py, testar.py        # Build Maven / ECJ e executor JUnit do Reinos
├── README.md, AGENTS.md, CLAUDE.md        # Documentação e regras de integração entre frentes
├── docs/                                  # Notas de integração, validações e specs visuais
├── arte/                                  # Texturas de skins e artes fonte
├── scripts/                               # Scripts Python de skins, acessórios 3D, MineSkin e pack
├── testes/robos/                          # Bots Mineflayer (Node.js) para testes de jogabilidade
├── src/
│   ├── main/
│   │   ├── resources/                     # plugin.yml, config.yml, REINOS-pack.zip (~2.4 MB),
│   │   │                                  # skins_assinadas.json (168), invocacoes.json, sistemas.json, pix-qr.png
│   │   └── java/br/reinos/                # 115 classes Java no total
│   │       ├── *.java                     # ReinosPlugin, Comandos, AutoTeste, TesteVida, TesteRotina, Verificar
│   │       ├── dados/                     # Armazem, ArquivoAtomico, Migracao, ProgressoYaml
│   │       ├── menu/                      # Menus (Inventory GUIs)
│   │       ├── modelo/                    # Classe, Dados, PerfilRacial, Progresso, Raca (20 raças)
│   │       ├── regras/                    # 12 classes de regras puras determinísticas
│   │       └── servico/                   # 87 serviços de lógica, listeners e schedulers
│   └── test/java/br/reinos/               # 8 classes de testes unitários JUnit 5
└── mundo/                                 # Subprojeto do plugin complementar ReinosMundo
    ├── pom.xml, compilar.py, README.md    # Build e guia do ReinosMundo
    ├── ferramentas/                       # Pipeline Python (catalogo.py -> gerar.py, rigs, blocos, bbmodel)
    ├── testes/                            # Bots Mineflayer e scripts de teste específicos do Mundo
    └── src/main/
        ├── resources/                     # paper-plugin.yml, config.yml, catalogo.json (104 itens / 86 receitas),
        │                                  # mundo-pack.zip (~368 KB), datapack/reinos_mundo/
        └── java/br/reinos/mundo/          # 14 classes do ReinosMundo
```

### Papel de Cada Pacote Principal
- **`br.reinos` (6 classes):** `ReinosPlugin` (ciclo de vida, proteção básica de blocos/baús/spawn, PvP direto, formatação do chat global), `Comandos` (executor/tab-completer de 10 comandos centrais incluindo `/pix`), e utilitários diagnósticos/destrutivos de admin (`AutoTeste`, `TesteVida`, `TesteRotina`, `Verificar`).
- **`br.reinos.dados` (4 classes):** `Armazem` (`dados.yml` + concessão de coroas iniciais), `ProgressoYaml`, `ArquivoAtomico`, `Migracao` (backups pré-0.5.0, cultivos de cidadãos e sangue/defesas).
- **`br.reinos.modelo` (5 classes):** `Dados`, `Progresso`, `Raca` (**20 raças**: Humano, Anão, Gnomo, Elfo, Elfo Sombrio, Goblin, Orc, Meio-gigante, Draconiano, Morto-vivo, Tritão, Licantropo, Fada, Múmia, Vampiro + novas **Saci**, **Aracnídeo de Anansi**, **Kitsune**, **Escolhido de Valhalla** e **Arbóreo**), `PerfilRacial` e `Classe` (16 classes).
- **`br.reinos.regras` (12 classes):** Regras puras determinísticas sem Bukkit: `Regras` (evolução sem espera mínima em dias, delegação de habilidades para `ProgressaoHabilidades`), `Mundo`, `Intriga`, mais 9 novas: `Ampliacao`, `ArvoreHabilidades`, `CaminhoAquatico`, `EconomiaVila`, `ModoMineracao`, `PosicaoBloco`, `ProgressaoHabilidades`, `SangueRegras`, `TrocaDiaria`.
- **`br.reinos.menu` (1 classe):** `Menus` — GUIs de baú (54 slots) com fundos customizados (`reinos:gui`).
- **`br.reinos.servico` (87 classes):**
  - *Origem, Aparência e Raças:* `Salao`, `Provador`, `Skins` (168 skins), `Racas`, `ServidorPack`, `Exposicao`, `TritaoBlocos`, `FormaMorcego`, `VooFada`, `Sangue`, `RiosSangue`, `MadeiraSubmersa`, `PortasRaciais` (portas Feérica 1 bloco, Compacta 1,5 bloco e Portão Gigante 2×3).
  - *Aventura, Combate e Progressão:* `Aventura`, `ArvoreService`, `Habilidades`, `Poderes`, `ArmasRaciais` (4 estágios + glint épico no estágio 4), `PassivasArmas`, `Combate`, `RegrasPvp`, `Duelos` (`/duelo`), `Runas` (`/runas`), `Reliquias` (`/reliquias`), `MaestriaForja` (`/profissoes`), `Bestiario` (`/bestiario`), `ItensSistemas`, `Invocacoes`, `Pets` (`/pet`, modelos 3D), `Lockpick`.
  - *Reinos, Obras, Construção e Território:* `Reinos` (expansão manual `/reino expandir`, casas privadas, cultivo marinho), `ProtecaoTerritorio`, `Fronteiras` (**agora registrado e ativo**), `BordaReino` (`/reino borda`), `Construtor`, `MateriaisObras`, `Evolucao`, `PlantaAldeia`, `EstilosAldeia`, `PaletaAldeia`, `PlantaHumana`, `PlantaRacial`, `PlantaComposta`, `PlantaReferencias`, `AmbienteBase`, `TerrenoBase`, `VariacaoBase`, `PreviaBase`, `Monumentos` (`/monumentos`), `EstoqueBau` (`/reino estoque`), `Defesas` (armadilhas/camuflagens por reino), `ClimaLocal` (Obelisco do Eclipse).
  - *Diplomacia, Guerra e Mundo Dinâmico:* `Diplomacia`, `DiplomaciaGui`, `Intrigas`, `Cerco` (`/cerco`), `PostosAvancados` (`/posto`), `Senado` (`/senado`), `Estacoes` (`/estacao`), `ChefesMundiais` (`/chefe`), `Masmorras` (`/masmorra`), `ContratosTorneio` (`/contrato`, `/torneio`), `EventosMundo` (`/feira`, `/festival`, `/eventos`), `CacaTesouro` (`/tesouro`), `TorneioPesca` (`/pesca`), `RotasComerciais`, `CasamentoBuffs`.
  - *Cidadãos e Sociedade:* `Vida`, `Corpos`, `Rotina`, `Trabalho`, `HabitatCidadao`, `FazendaCidadao`, `MercadorVila`, `GuardasVila`, `NecessidadesVila` (`/necessidades`), `Eventos`, `ChatReino`, `Painel`, `Casa`, `Mercado`, `LojaBau` (`/lojabau`), `Perfil`, `Correio`, `Discord`, `PixQr` (`/pix`), `Utilidades` (`/tpa`, `/tpaccept`, `/tpdeny`, `/echest`, `/veinminer`, `/escavar`, TreeCapitator, anti-combat log).
- **`br.reinos.mundo` (14 classes):** `MundoBootstrap`, `MundoPlugin` (`/mundo itens` com paginação/filtros `1|2|blocos|moveis`), `Catalogo`, `Gerador`, `Itens` (descrições para itens celestes e efeitos `ABSORPTION`/`NIGHT_VISION`), `Criaturas`, `Esqueleto`, `Magia` (`chuvaEstelar`, `bencaoCeleste`, `retornoEstelar`, `espada_celeste`), `Moveis`, `Blocos`, `EventosMundo` (limite `max-estrelas-por-jogador` e `chance-estrela-por-ciclo`), `Spawn`, `BauInicial`, `PackMundo`.

---

## 3. Ciclo de Vida e Fluxo Principal

### `ReinosPlugin.onEnable()` e `onDisable()`
- **`onEnable()`:**
  1. Executa `Migracao.preparar(...)`, `Migracao.prepararCultivosCidadaos(...)` e `Migracao.prepararSangueDefesas(...)` (aborta se backup falhar).
  2. Salva `config.yml` padrão, grava `versao-config: "0.5.0"`, copia defaults e salva.
  3. Carrega `Armazem` (`dados.yml`) e concede `economia.coroas-iniciais` (`300`) para jogadores pendentes.
  4. Instancia e inicia ~65 serviços (núcleo de reinos, cidadãos, obras, combate/PvP, sangue/defesas/invocações, voo de fada/morcego, armas/passivas, fronteiras/borda, duelos, fazendas, clima local, estoque baú, guardas, runas, monumentos, estações, postos, chefes, contratos/torneio, masmorras, relíquias, maestria forja, bestiário, eventos de mundo, buffs de casamento, pets, caça ao tesouro, loja baú, senado, cerco, pesca, lockpick, madeira submersa, necessidades, portas raciais, rotina, salão, Pix QR e utilidades).
  5. Registra listeners e executores/tab-completers para todos os **51 comandos** de `plugin.yml`.
  6. Agenda schedulers recorrentes e tarefas diferidas (`salao::iniciar` +2t, reunião de moradores Tritões +80t, geração de NPCs +100t) e reaplica atributos raciais aos jogadores online.
- **`onDisable()`:**
  1. Desliga e limpa recursos de `riosSangue`, `defesas`, `invocacoes`, `perfil`, `aventura`, `poderes`, `morcego`, `vooFada`, `servidorPack`, `salao`, `eventos`, `fazendas`, `climaLocal`, `evolucao`, `rotina`, `previaBase`, `construtor`, `corpos`, `provador`, `habilidades`, `vida` e salva `armazem` (`dados.yml`).

### `MundoBootstrap` e `MundoPlugin`
- **`MundoBootstrap.bootstrap()`:** Extrai `/datapack/reinos_mundo` e registra em `LifecycleEvents.DATAPACK_DISCOVERY`.
- **`MundoPlugin.onLoad()` / `onEnable()` / `onDisable()`:** Carrega `catalogo.json` (104 itens, 86 receitas), registra 9 listeners, 6 schedulers (`criaturas::tique`, `magia::regenerar`, `moveis::runas`, `moveis::crescer`, `eventos::verificar`, `blocos::varrer`), comandos Brigadier (`/mundo`, `/spawn`) e acopla ao `Reinos` via `ligarReinos()`.

### Comandos Registrados

#### Plugin `Reinos` (51 comandos em `plugin.yml`)
- **Núcleo (`Comandos`):** `/reino`, `/casar`, `/origem`, `/habilidades`, `/coroas`, `/diplomacia`, `/espiao`, `/titulo`, `/pix` (`apoiar`, `doar`), `/reinos` (`reinos.admin`).
- **Aventura, Armas e Poderes:** `/arma` (`ArmasRaciais`), `/missoes` (`quests`, `livro`), `/nivel`, `/talentos` (`Aventura`), `/poder` (`Poderes`), `/runas` (`runa`), `/reliquias` (`reliquia`), `/profissoes` (`forja`, `profissao`), `/bestiario` (`codex`).
- **Social, Economia e Comércio:** `/rc` (`chatreino`), `/ac` (`chataliados`), `/perfil`, `/recompensa` (`cabeca`), `/carta`, `/cartas`, `/mercado` (`loja`), `/lojabau` (`barraca`), `/duelo` (`x1`), `/feira`, `/festival` (`banquete`).
- **Reinos, Construção e Guerra:** `/monumentos` (`monumento`), `/necessidades` (`povo`), `/portas` (`porta`), `/posto` (`postos`), `/senado` (`leis`), `/cerco`, `/contrato` (`contratos`), `/torneio` (`torneioduelos`).
- **Mundo Dinâmico e Atividades:** `/estacao` (`estacoes`), `/chefe` (`chefes`, `boss`), `/masmorra` (`masmorras`, `dungeon`), `/eventos`, `/pet` (`pets`, `mascote`), `/tesouro` (`mapa`), `/pesca` (`torneiopesca`).
- **Utilidades (`Utilidades`):** `/tpa`, `/tpaccept` (`tpaceitar`), `/tpdeny` (`tprecusar`), `/echest` (`ec`, `baufim`), `/veinminer` (`veinmining`, `vein`, `vm`), `/escavar` (`planar`, `area`).

#### Plugin `ReinosMundo` (Paper Brigadier)
- `/mundo` (`rm`): `ajuda`, `guia`, `creditos`, `mana`, `pack`, `spawn`, `verificar`, `dar`, `itens [1|2|blocos|moveis]`, `invocar`, `evento <lua|estrelas|parar>`.
- `/spawn`: teleporte para a praça protegida do spawn.

---

## 4. Configurações e Persistência de Dados

### Arquivos em `resources/`
- **`src/main/resources/` (`Reinos`):**
  - `plugin.yml` (7,1 KB): 51 comandos, `api-version: '26.3'`, 3 permissões (`reinos.admin`, `reinos.admin.territorio`, `reinos.admin.habilidades`).
  - `config.yml` (10,2 KB): todas as seções anteriores + `cidadaos.exigir-casa`, `cidadaos.fazendas-proprias`, `cidadaos.guardas-minimo`, `duelo.*`, `pvp.*`, `protecao.raio-spawn` (`300`), `territorio.borda.*` e `mapa.*`, `reinos.expansao-custo-por-bloco`/`raio-maximo`, `pix.*`, `utilidades.*` (`tpa`, `treecapitator`, `veinminer`, `escavar`, `echest`, `anti-combat-log`), `economia.coroas-iniciais` (`300`), `sangue.*`, `defesas.*`, `eclipse.*`, `pets.*`.
  - `REINOS-pack.zip` (2,43 MB): resource pack expandido com novas texturas de armas, skins, acessórios, mascotes 3D (`reinos:pets/<raça>`) e UI.
  - `skins_assinadas.json` (219,6 KB): **168 skins assinadas** Mojang/MineSkin.
  - `invocacoes.json` (5,1 KB), `sistemas.json` (2,7 KB) e `pix-qr.png` (3,7 KB): definições de invocações, itens de sistemas e QR Code do Pix.
- **`mundo/src/main/resources/` (`ReinosMundo`):**
  - `paper-plugin.yml`, `config.yml` (spawn `raio-protecao: 300`, `raio-sem-reino: 300`; eventos `chance-chuva-de-estrelas: 0.04`, `chance-estrela-por-ciclo: 0.06`, `max-estrelas-por-jogador: 3`), `catalogo.json` (7 biomas, 24 criaturas, **104 itens**, **86 receitas**, 3 plantas, 25 blocos), `mundo-pack.zip` (368 KB), `datapack/reinos_mundo/` (7 biomas).

### Persistência em Runtime (YAML + PDC, sem SQL)
- **`plugins/Reinos/` (22 arquivos YAML):**
  - Núcleo/migração: `dados.yml` (`Armazem`), `obras.yml` (`Construtor`), `eventos.yml` (`Eventos`), `evolucao.yml` (`Evolucao`), `correio.yml` (`Correio`), `mercado.yml` (`Mercado`), `perfil.yml` (`Perfil`).
  - Novos sistemas: `bestiario.yml`, `trofeus.yml` (`ChefesMundiais`), `eclipses.yml` (`ClimaLocal`), `contratos.yml` (`ContratosTorneio`), `defesas.yml`, `fazendas.yml` (`FazendaCidadao`), `lojasbau.yml` (`LojaBau`), `profissoes.yml` (`MaestriaForja`), `pets.yml`, `portas.yml` (`PortasRaciais`), `postos.yml` (`PostosAvancados`), `reliquias.yml`, `sangue-rios.yml` (`RiosSangue`), `rotas.yml` (`RotasComerciais`), `senado.yml`.
- **PDC:** usado extensivamente em jogadores, entidades, itens e chunks por `Reinos` e 100% da persistência de `ReinosMundo`.

---

## 5. Padrões de Código e Pontos de Atenção

### Padrões Arquiteturais
- **Service Locator em `ReinosPlugin` / `MundoPlugin`:** campos públicos para os serviços + injeção da instância principal no construtor.
- **Regras puras em `br.reinos.regras`:** 12 classes isoladas do Bukkit para testes unitários.
- **Entidades Compostas Server-Side:** `Villager`+`Mannequin` (`Corpos`), `ItemDisplay`+`Interaction` (`Moveis`, `PortasRaciais`, `LojaBau`, `Pets`, `Criaturas`/`Esqueleto`).
- **Observação de código recuperado:** os `.java` sincronizados do `Reinos-0.5.0.jar` foram descompilados com Vineflower 1.11.1 a partir do bytecode de produção (`javac`), preservando nomes de variáveis locais e parâmetros onde disponíveis; os 4 arquivos alterados de `ReinosMundo` foram mesclados manualmente preservando o código original limpo.

### Pontos de Atenção, Mudanças de Regra e Dívidas Técnicas
1. **Mudanças intencionais em produção que divergem da suíte de testes antiga (`src/test/`):**
   - `Regras.diasParaNivel()` e `Regras.esperaNecessaria()` agora retornam `0` (evolução não exige mais espera em dias reais), fazendo 2 testes antigos de `RegrasTest` falharem.
   - `Regras.habilidadeLiberada(habilidade, nivelReino)` agora delega para `ProgressaoHabilidades.liberada(...)`, fazendo `RegrasTest.habilidadesPorNivelDoReino` falhar.
   - `REINOS-pack.zip` substituiu texturas vanilla (`minecraft:block/`) dos modelos de armas por texturas próprias do pack, fazendo `PackTest.armasReferenciadasPeloPluginExistemNosTresTiers` falhar na asserção antiga.
2. **Itens corrigidos em produção vs. snapshot anterior:**
   - `Fronteiras` agora **está registrado** em `ReinosPlugin.onEnable()` (avisos de fronteira ativos).
   - `skins_assinadas.json` cresceu de 112 para **168 skins**.
3. **Pontos de atenção mantidos / novos:**
   - **Detecção de portas raciais em `Evolucao.java`:** `PortasRaciais` persiste portas customizadas (Feérica 1 bloco, Compacta 1,5 bloco, Portão Gigante 2×3) em `portas.yml` / entidades; validar se `Evolucao.examinar()` contabiliza essas portas na regra `porta + teto + cama`.
   - **Concorrência no chat assíncrono:** `ReinosPlugin.chat(AsyncChatEvent)` e `ChatReino.chat(AsyncChatEvent)` ainda acessam coleções não sincronizadas de `Armazem`.
   - **I/O síncrono e carga de schedulers:** com ~65 serviços ativos e 22 arquivos YAML, `Armazem.salvar()` e vários `salvar()` rodam na main thread; manter atenção ao TPS sob muitos jogadores/reinos.
   - **`onDisable()` incompleto para serviços novos:** alguns serviços novos que possuem `yml` próprio salvam durante a operação, mas nem todos têm chamada explícita de shutdown em `ReinosPlugin.onDisable()` — verificar ao mexer em persistência.
   - **`Moveis` (`ReinosMundo`):** continua colocando/quebrando móveis e plantações sem checar `BlockPlaceEvent`/`BlockBreakEvent`.
   - **Compatibilidade 26.3 (`Pillager`):** `Vida.iniciarRaid()` ainda instancia `Pillager.class`.

---

## 6. Resumo Executivo para IA Externa

```text
Projeto REINOS: ecossistema medieval sem mods para Paper 26.3 (bytecode Java 21, runtime Java 25, build ECJ via compilar.py / mundo/compilar.py), composto por dois plugins sem dependências externas, sincronizados com os JARs de produção:
1) Reinos (v0.5.0, br.reinos.ReinosPlugin, 115 classes, 51 comandos em plugin.yml): 20 raças (168 skins assinadas, escala, acessórios 3D, poderes, armas raciais em 4 estágios, voo de fada/morcego, sangue/rios de sangue), 16 classes (árvore de habilidades, nível pessoal 1–20, missões e talentos), fundação/expansão/evolução de reinos (construções reais, moldes, ajudantes, monumentos, baú de estoque, sem espera mínima de dias), cidadãos físicos (Villager+Mannequin, rotina, trabalho real, fazendas, guardas, necessidades), portas de tamanhos raciais (/portas em PortasRaciais + portas.yml), diplomacia GUI, cercos (/cerco), senado (/senado), estações, obelisco do eclipse, postos avançados, chefes mundiais, masmorras co-op, runas, relíquias 1-de-1, profissões/forja, bestiário, mascotes 3D (/pet), caça ao tesouro, loja física em baú (/lojabau), torneios/pesca, feiras/festivais, duelos (/duelo), utilidades (/tpa, /echest, /veinminer, /escavar, TreeCapitator) e /pix.
2) ReinosMundo (v0.1.0, br.reinos.mundo.MundoPlugin + MundoBootstrap, 14 classes, paper-plugin.yml): 7 biomas raciais via datapack + ChunkGenerator, 24 criaturas 3D (rigs ItemDisplay + montarias), 104 itens (25 blocos customizados via NoteBlock, itens celestes e móveis/blocos raciais), 86 receitas, mana + 8 magias, 5 armas especiais, Lua de Sangue/Chuva de Estrelas (com limite por jogador)/Rei Lich, Spawn protegido (raio 300) e Baú Inicial.
Integração inter-plugin via reflexão (PvP em Reinos.combate.pode, resource pack na porta HTTP 8164 do Reinos.servidorPack, PDC reinosmundo:*).
Persistência 100% local (sem SQL): Reinos usa 22 arquivos YAML em plugins/Reinos/ + PDC; ReinosMundo usa 100% PDC.
Build validado: compilar.py e mundo/compilar.py compilam com 0 erros; testar.py executa 48 testes JUnit (44 passam; 4 testes antigos em RegrasTest/PackTest falham por mudanças intencionais de regra/pack em produção).
```
