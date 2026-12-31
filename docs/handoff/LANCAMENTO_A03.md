# Lançamento A03 — junção dos PRs e correção dos moradores que queimavam

Felipe, 27/12/2026. Branch `integracao/lancamento-a03`, partindo do PR #29. Felipe autorizou juntar tudo e instalar no servidor oficial, só com backup antes e sem ensaio em cópia.

## O que entrou

- PRs #8, #10 a #29. O conteúdo do #7 (pets 3D) já estava no código e no pack; daqui só voltou o gerador `scripts/pets_3d.py`.
- Nenhum ramo de origem foi reescrito.

## Conflitos e escolhas

| Arquivo | Escolha |
| --- | --- |
| `Corpos.java` | Ciclo de chunk do Miguel (não recria o corpo enquanto há vínculo) com as roupas e fardas da A02 |
| `Utilidades.java` | VeinMiner antigo removido; vale o `VeinMiner.java` do R0.3.1 |
| `Armazem.java` | Versão do R0.3.1, que já contém os recibos de pagamento das Hunts e soma os das cargas |
| `testes/paper/VeinMinerHomologacao.java`, `CargaCoreHomologacao.java`, `rodar-carga-core.sh` | Versão do R0.3.1, posterior às dos PRs #18 e #19 |
| `docs/handoff/MIGUEL.md` | Registros dos dois lados mantidos |

## Moradores queimando em Capotilvânia

- **Sintoma** — "Maren · Lenhador" e "Gunnar · Coletor" morriam com "burned to death" e renasciam sem parar.
- **Causa** — O reino é vampiro. `HabitatCidadao.priorizar` renovava o fogo enquanto o morador estivesse ao sol, sem limite. Sem abrigo alcançável em 20 blocos ele morria, e `Vida` o recriava no centro, de novo ao sol.
- **Correção** — O sol só acende o fogo com a vida acima da metade (`solAindaQueima`). A raça continua sofrendo com o sol e procurando abrigo. Fogo e lava de outras origens não mudaram.
- **Teste** — `HabitatCidadaoSolTest` simula dez minutos de sol sem abrigo.

## Testes

- No Windows, cinco testes de `EntregaEstoqueTest` e `PremioContratoTest` falham com `AccessDenied`: `ArquivoDuravel` abre a pasta como canal, o que o Windows não permite. O CI roda em Linux, como o servidor.
- Não houve ensaio do conjunto em Paper nem em cópia do mundo antes da instalação. Continuam valendo as ressalvas dos handoffs `MIGUEL_R031.md`, `MIGUEL_R032.md` e `MIGUEL_R04_PEDREIRA.md`.

## Depois da instalação

- Entradas antigas de `huts.yml` sem marcador pedem nova autorização: `/reino hut bau <id> [categoria]`.
- Para usar as duas metades de um baú de estoque antigo, mirar nele e repetir `/reino estoque definir`.
- A pedreira esgotada não se preenche mais sozinha.

## Instalação no servidor oficial — 27/12/2026, 23h51 a 23h55 BRT

- **Código** — [PR #30](https://github.com/ZogaP/Reinos/pull/30), `main` em `b5ebe18`. CI em Linux com 127/127 testes.
- **JARs** — `Reinos-0.5.0.jar` é o artefato do CI, SHA-256 `26fc380473f480b981a0b2dfd3e57b916654300ac1ef7d6df5100a200d8d94d8`. `ReinosMundo-0.1.0.jar` saiu de `mundo/compilar.py`, SHA-256 `f42d997eb5782cf637d1d5cb37b0245975614447dc84ba7ac1ac7c43ef07642b`.
- **Backup** — Com o servidor parado, `archive-2026-12-28T025215Z.tar.gz` (613,95 MB) na raiz: `world`, `plugins`, `config`, `bukkit.yml`, `spigot.yml` e `server.properties`. Os JARs anteriores também ficaram em `plugins` com o final `.pre-a03-20261227`.
- **Pack** — A configuração apontava para a `main`. Agora os dois `config.yml` apontam para o commit `f4b1b91`, com o SHA-1 correspondente. Mudar o pack na `main` não afeta mais o servidor; cada pack novo exige trocar `url` e `sha1`.
- **Resultado** — Início em 14,8 s, 11 reinos e 9 jogadores carregados, nenhum erro no log. Um jogador entrou e carregou os dois packs. TPS 18,5 logo após o início.
- **Falta conferir** — Os moradores de Capotilvânia de dia, com um jogador por perto.

### Voltar à versão anterior

1. Desligar o servidor.
2. Devolver os dois JARs `.pre-a03-20261227` ao nome original, ou restaurar o arquivo do backup. Restaurar o backup desfaz tudo o que foi jogado depois dele.
3. Em `plugins/Reinos/config.yml` e `plugins/ReinosMundo/config.yml`, usar `url: https://raw.githubusercontent.com/ZogaP/Reinos/be5184c86ff369afff0dea08ab6d90675ffcebff/src/main/resources/REINOS-pack.zip` e `sha1: f4d14e2a99c22d4727e7b117aef1a76925d98e46`. A configuração antiga, que aponta para a `main`, não serve mais: o arquivo de lá mudou e o SHA-1 não bate.

## Correção seguinte: armas com o fio para cima

Felipe viu no servidor oficial que a cimitarra dracônica ficava com a ponta caída. A causa era o lado em que o modelo foi desenhado: o fio olhava para cima na mão. Outras armas tinham o mesmo defeito.

- **Só vistas de fora** — cimitarra dracônica, khopesh da múmia e faca goblin, níveis I a III. Em primeira pessoa elas não mudam, porque viradas a ponta sairia da tela.
- **Nas duas visões** — foice do morto-vivo, níveis I a III, e machado do orc, níveis I e II. O machado III tem fio dos dois lados e não precisou.

Forma, textura e ícone não mudaram. A comparação está em `arte/renaissance-integracao/a03/evidencias/pose-armas-viradas.jpg`: é uma simulação, não uma captura do jogo. O pack novo do REINOS tem SHA-1 `a0ef415f7633b93a7e462ac9a28869072c9e78c8`; o do Mundo não mudou.

### Instalação da correção — 28/12/2026, 0h11 a 0h15 BRT

- **O que mudou** — Só `plugins/Reinos-0.5.0.jar` e as linhas `url` e `sha1` de `plugins/Reinos/config.yml`. O JAR difere do anterior apenas no pack que leva dentro. O ReinosMundo não foi tocado.
- **JAR** — Artefato do CI para o commit `4715fe4`, SHA-256 `2002df093899edf6faa2376dd06b67f3e6ba30152b396539f7ddce735c1e9813`.
- **Pack** — `https://raw.githubusercontent.com/ZogaP/Reinos/4715fe4f5f7b25ddcedebd1df63df7f48414b7ab/src/main/resources/REINOS-pack.zip`, SHA-1 `a0ef415f7633b93a7e462ac9a28869072c9e78c8`.
- **Backup** — Com o servidor parado, `archive-2026-12-28T031207Z.tar.gz` (621,11 MB) na raiz, com os mesmos itens do anterior.
- **Resultado** — Início em 16,6 s, 11 reinos e 9 jogadores carregados, nenhum erro no log.
- **Falta conferir** — As armas na mão, dentro do jogo. Ninguém tinha entrado até este registro.

**Voltar só esta correção:** desligar o servidor, devolver `Reinos-0.5.0.jar.pre-armas-20261228` ao nome original e, em `plugins/Reinos/config.yml`, usar o commit `f4b1b91267ee3cb54fe04c4a73618654291bd5be` na `url` e `sha1: 9b2e7fe30afda8b858f25bf1be1eb4e50dcfd53c`.

## Segunda correção: as armas curvas também na mão

Em 28/12/2026, já com a primeira correção no servidor, Felipe confirmou que a visão de fora (F5) ficou certa e mostrou que, em primeira pessoa, a cimitarra continuava virada.

- **O que muda** — Cimitarra, khopesh e faca goblin, níveis I a III, agora giram também em primeira pessoa. Para a ponta não sair da tela, inclinam para a frente: 35° na cimitarra, 30° na faca, 20° na khopesh I e II e 32° na III (`inclina1`).
- **O que não muda** — Visão de fora, forma, textura, ícone e as demais armas. Só `firstperson_righthand` e `firstperson_lefthand` das nove armas são diferentes.
- **Comparação** — `arte/renaissance-integracao/a03/evidencias/pose-armas-primeira-pessoa.jpg`, uma simulação. A linha "antes" bate com a captura que Felipe mandou do jogo.
- **Pack** — SHA-1 `0447d2b195c1232ae2bf6e92e289cf1e28e9688c`. O do Mundo não mudou. Instalado em 28/12/2026; veja abaixo.

### Instalação — 28/12/2026, 0h34 a 0h39 BRT

- **Autorização** — Felipe, no chat: "Pode subir". O [PR 34](https://github.com/ZogaP/Reinos/pull/34) entrou na `main` em `8058ccf`.
- **Backup** — com o servidor parado: `archive-2026-12-28T033609Z.tar.gz`, 627,82 MB, com mundo, plugins e configurações.
- **JAR** — o do CI do commit `6e7e9e3`, SHA-256 `2aaf13a62625401ad5dc375c728b659f9f3f55f7050b6f054882a39786a27082`. O anterior ficou em `plugins/Reinos-0.5.0.jar.pre-fp-20261228`.
- **Pack** — `plugins/Reinos/config.yml` aponta para o commit `6e7e9e3c00db70bed832fab7de1662c7d2716f6f`, SHA-1 `0447d2b195c1232ae2bf6e92e289cf1e28e9688c`. O arquivo publicado e o que vai dentro do JAR têm o mesmo SHA-1.
- **Partida** — "Done" às 0h38min55s, com 11 reinos e 9 jogadores carregados e sem erro do REINOS no trecho lido.
- **Falta** — ver as nove armas na mão, no jogo.
- **Para voltar** — com o servidor parado, restaurar o JAR anterior e, no `config.yml`, o commit `4715fe4f5f7b25ddcedebd1df63df7f48414b7ab` com o SHA-1 `a0ef415f7633b93a7e462ac9a28869072c9e78c8`.

## Construções pelo atril e moradores de reino extinto

### Instalação — 28/12/2026, 1h25 a 1h29 BRT

- **Autorização** — Felipe, no chat: "sobe tudo pro git e pro srv". Entraram na `main` o [PR 37](https://github.com/ZogaP/Reinos/pull/37), que já trazia o 35 e o 39, e o [PR 38](https://github.com/ZogaP/Reinos/pull/38). Miguel ainda não tinha revisado; vale olhar `Trabalho.java`.
- **O que mudou no servidor** — só `plugins/Reinos-0.5.0.jar`. O pack e o `config.yml` são os mesmos.
- **Backup** — com o servidor parado: `archive-2026-12-28T042624Z.tar.gz`, 634,44 MB, com `world`, `plugins`, `config`, `bukkit.yml`, `spigot.yml` e `server.properties`.
- **JAR** — compilado localmente do commit `13202c8`, SHA-256 `75ad9d2747719d6acc1b543184cd016aa57aae8c0dd137d2610ed6dab911a493`. O anterior ficou em `plugins/Reinos-0.5.0.jar.pre-atril-20261228`.
- **Testes antes** — `mvn verify` 128 de 128. Paper local com os dois PRs juntos: `menu-huts` com reinício e `corpos`.
- **Partida** — "Done" em 14,8 s, com 11 reinos e 9 jogadores carregados e sem erro do REINOS no trecho lido. Os cinco moradores do Reino Peugeotiano continuaram na vila.
- **Falta** — usar o atril com jogador real, como soberano e como membro.
- **Para voltar** — com o servidor parado, devolver o JAR `.pre-atril-20261228` ao nome original. O `huts.yml` tem o mesmo formato.

## Skins A04 das 20 raças

### Instalação — 28/12/2026, 1h40 a 1h45 BRT

- **Autorização** — Felipe, no chat: "Pode subir as skins". O [PR 40](https://github.com/ZogaP/Reinos/pull/40) entrou na `main` em `e00cf32`.
- **O que mudou** — `plugins/Reinos-0.5.0.jar` e as linhas `url` e `sha1` de `plugins/Reinos/config.yml`. No pack mudaram 236 skins, 1.120 roupas de ofício e 20 ícones de raça. Nenhum arquivo entrou ou saiu.
- **Pack** — commit `e00cf327d0ed76ad1880a19a471cf8185fdb149a`, SHA-1 `e6f4134cb048de348ce358266c90ba8db0bcb524`, igual no arquivo publicado e no JAR.
- **JAR** — compilado localmente do mesmo commit, SHA-256 `49bb9c7a70559ecf7c40c7043bc9f87b45d5d900bc1cc8759981e1b5cbb0231c`. O anterior ficou em `plugins/Reinos-0.5.0.jar.pre-skins-20261228`.
- **Backup** — com o servidor parado: `archive-2026-12-28T044121Z.tar.gz`, 641,1 MB, com os mesmos seis itens dos anteriores.
- **Testes antes** — `mvn verify` 128 de 128. As skins foram vistas no Minecraft 26.3 num servidor local.
- **Partida** — "Done" em 13,8 s, com 11 reinos e 9 jogadores carregados e sem erro do REINOS no trecho lido.
- **Falta** — um jogador entrar e baixar o pack; ver cidadãos andando e trocando de roupa. A skin que o jogador veste não mudou: depende da assinatura no MineSkin.
- **Para voltar** — com o servidor parado, devolver o JAR `.pre-skins-20261228` ao nome original e, no `config.yml`, usar o commit `6e7e9e3c00db70bed832fab7de1662c7d2716f6f` com o SHA-1 `0447d2b195c1232ae2bf6e92e289cf1e28e9688c`.

## Renaissance R0.5 + A06

### Instalação — 28/12/2026, 12h47 a 12h54 BRT

- **Autorização** — Felipe, no chat, às 12h44, para a release [`renaissance-r0.5-a06`](https://github.com/ZogaP/Reinos/releases/tag/renaissance-r0.5-a06), commit `ecb13d25e9dc97da6aaa8afc08ffaa9d05bb10c1`.
- **O que mudou** — os dois JARs e as linhas `url` e `sha1` de `plugins/Reinos/config.yml`. O pack do Mundo é o mesmo.
- **Backup** — com o servidor parado: `archive-2026-12-28T154735Z.tar.gz`, 647,47 MB, com os seis itens de sempre mais `commands.yml`, `ops.json`, `usercache.json`, `whitelist.json` e as listas de banidos.
- **Restauração testada** — extraído em `restauracao-teste/`. Os 671 arquivos de `world`, `plugins` e `config` batem em nome e tamanho, e 11 arquivos principais também em SHA-256. Só a pasta vazia `world/datapacks` não entrou.
- **JARs** — baixados do servidor depois da troca: `Reinos` `61881e336a8b0a13eafb67500f6b1c41e509f0c9098d47204b30d5678f86fd6a` e `ReinosMundo` `64e5a3f30382ccf7de90ed4de416ce3397fb0b51668372a0a68fc7da3c63ed03`. Os anteriores ficaram com o final `.pre-r05-20261228`.
- **Partida** — "Done" em 14,3 s, com 11 reinos e 9 jogadores e nenhum erro no log. Caçada Imperial virou Grande Celeiro. `/mundo verificar` deu 113 de 113.
- **Dados** — em `dados.yml` mudaram só produção, estoque produzido, tesouro e hora do imposto. Pets, postos, profissões, fazendas e mercado ficaram iguais.
- **Cidadãos** — os cinco moradores do Reino Peugeotiano continuam lá. A vila ficou carregada por três minutos, só para esta conferência.
- **Desempenho** — 19,9 TPS e 6,1 ms por tique, sem jogadores. Um pico de 620 ms no último minuto medido. O salvamento do mundo após depósito, causa provável, já existia na versão anterior.
- **Falta** — um jogador entrar. Ver no jogo os packs, as armas, o painel de poderes, o atril e o estoque manual. Não há Hut registrada no servidor. `interface.painel-huts` está `false`.
- **Para voltar** — [INSTALACAO_R05_A06.md](../INSTALACAO_R05_A06.md), "Quando voltar".

## Construir do zero, casas novas e tridente no vazio

### Instalação — 31/12/2026, 15h31 a 15h36 BRT

- **Autorização** — Felipe, no chat: "Pode instalar". Commit `e564be3`, com os PRs [92](https://github.com/ZogaP/Reinos/pull/92), [82](https://github.com/ZogaP/Reinos/pull/82) e [93](https://github.com/ZogaP/Reinos/pull/93) sobre a versão do [91](https://github.com/ZogaP/Reinos/pull/91), que estava no ar desde 30/12. Miguel ainda não revisou.
- **O que mudou no servidor** — só `plugins/Reinos-0.5.0.jar`. ReinosMundo, packs e `config.yml` são os mesmos.
- **Backup** — com o servidor parado: `archive-2026-12-31T183302Z.tar.gz`, 616,64 MB, com `world`, `plugins`, `config`, `bukkit.yml`, `spigot.yml` e `server.properties`. O JAR anterior ficou em `plugins/Reinos-0.5.0.jar.pre-pr93-20261231`.
- **JAR** — compilado localmente do commit, SHA-256 `6201beb334666ab60c1c4b392568ff24771d68a3501ee098309da52f5aa72a1c`.
- **Testes antes** — `mvn verify` 197 de 197, CI do PR 93 com 30 verificações aprovadas, e obra completa vista num cliente 26.3 com servidor local.
- **Partida** — "Done" em 13,8 s, com 11 reinos e 9 jogadores carregados e sem erro do REINOS no trecho lido.
- **Falta** — ver no servidor uma obra com horário de trabalho e casa obrigatória, e dois jogadores ao mesmo tempo.
- **Para voltar** — com o servidor parado, devolver o JAR `.pre-pr93-20261231` ao nome original. `obras-huts.yml` é novo e a versão anterior o ignora. Uma construção terminada continua em `huts.yml`, no mesmo formato.
