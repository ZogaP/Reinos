# Instalação e volta: Renaissance R0.5 + A06

Release: `renaissance-r0.5-a06`. Só começa com a autorização de Felipe para ela. Tempo estimado de servidor parado: 10 a 15 minutos, pelo registro das instalações anteriores.

## Situação do servidor em 28/12/2026, 12h13

Consulta de leitura. `Reinos-0.5.0.jar` do commit `e00cf32` e `ReinosMundo-0.1.0.jar` do `b5ebe18`. 5,35 GB de 10 GB em uso. Os três espaços de backup do painel estão ocupados, então o backup vai para a raiz, como nas instalações anteriores.

## Antes

1. Release publicada, com `SHA256SUMS.txt`. Baixar e conferir os quatro arquivos.
2. Abrir no navegador as duas `url` de pack das notas da release e conferir o SHA-1.
3. Avisar os jogadores e esperar o servidor vazio.

## Backup

1. `save-all flush` no console, e depois Desligar. Esperar o processo encerrar.
2. Compactar na raiz: `world`, `plugins`, `config`, `bukkit.yml`, `spigot.yml` e `server.properties`. Anotar nome e tamanho.
3. Provar a restauração antes de trocar qualquer arquivo: copiar o arquivo para `restauracao-teste/`, extrair ali e comparar com o original a quantidade de itens e o tamanho de `world/level.dat`, `plugins/Reinos/dados.yml`, `plugins/Reinos/huts.yml` e `plugins/Reinos/contratos.yml`. O teste ocupa cerca de 1,5 GB. Apagar só essa pasta depois.
4. Baixar uma cópia para fora do servidor.

Se algum item não bater, religar o servidor como estava e parar.

## Troca

1. Renomear os dois JARs atuais com o final `.pre-r05-AAAAMMDD`.
2. Enviar `Reinos-0.5.0.jar` e `ReinosMundo-0.1.0.jar`. Conferir o tamanho: 4.448.931 e 493.875 bytes.
3. Em `plugins/Reinos/config.yml`, trocar `url` para `https://raw.githubusercontent.com/ZogaP/Reinos/ecb13d25e9dc97da6aaa8afc08ffaa9d05bb10c1/src/main/resources/REINOS-pack.zip` e `sha1` para `ad5eeef6f2fe4cf48cd147302168c3e7d9abcce0`. O pack do Mundo não mudou desde a instalação da A03 (SHA-1 `cce15f831352f14ab613a1f4ab0893a4d4d8d48e`): conferir e deixar `plugins/ReinosMundo/config.yml` como está. **Pack e SHA-1 diferentes impedem a entrada de todos.**
4. O painel de construções fica desligado. Para ligar depois: `interface.painel-huts: true`.
5. Iniciar.

## Conferir

| Item | Esperado |
| --- | --- |
| Console | Os dois plugins ligados, nenhum erro do REINOS, mesma contagem de reinos e jogadores de antes |
| Contratos | Aviso da troca para Grande Celeiro, uma vez |
| Entrada | Um jogador entra e aceita os dois packs |
| Visual | Armas, skins, pets e painel de poderes |
| Huts | Atril abre, equipe e baús continuam vinculados |
| Estoque | Depositar e retirar um item com nome, e ele volta igual |
| NPCs | Cidadãos na vila, um lenhador e um fazendeiro trabalhando |
| TPS | Perto de 20 depois de cinco minutos, e sem travada longa ao depositar |
| Mineradores | Reinos sem baú: avisar os donos, porque o minerador passa a esperar um depósito |

## Quando voltar

Volta imediata se o servidor não inicia, se jogador não entra, se faltar reino, item ou cidadão, ou se houver erro repetido de estoque.

1. Ver `plugins/Reinos/melhoria-hut.yml` e `estoque-manual.yml`. **Se algum tiver uma operação pendente, não trocar só o JAR**: o antigo não sabe terminá-la. Restaurar o backup inteiro.
2. Desligar.
3. Devolver os dois JARs `.pre-r05-` ao nome original e as linhas `url` e `sha1` anteriores: commit `e00cf327d0ed76ad1880a19a471cf8185fdb149a`, SHA-1 `e6f4134cb048de348ce358266c90ba8db0bcb524`.
4. Se houve perda de dados, restaurar `world`, `plugins` e `config` do backup. Isso apaga o que foi jogado depois dele.

A volta só com os JARs foi ensaiada no Paper: níveis, baús, cidadãos e armas continuam. O contrato segue em Grande Celeiro. Baús em anexo deixam de ser usados pelo reino, com os itens dentro.
