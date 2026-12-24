# R0.4 — segurança da pedreira

Miguel · 24/12/2026, 17h39 BRT (UTC−03). Branch `feat/miguel-r04-pedreira`, base `integracao/renaissance-r031` em `e09be75006917c36bb952ef46e4784dc44bf1956`. A alteração se aplica sobre o #22. Issue avulsa pendente. [PR #23 em rascunho](https://github.com/ZogaP/Reinos/pull/23) · [SHA de código](https://github.com/ZogaP/Reinos/commit/baabc3c9f2c7bce490bf8b42405e55854f7b6780)

A seleção e a execução do minerador usam a mesma regra para território, casas privadas, obras registradas, coordenadas alteradas pelos jogadores e área de posto. Consultam blocos vizinhos só em chunks carregados. Recusam lava adjacente, suporte de material com gravidade e o apoio imediatamente abaixo do próprio trabalhador. O modo externo continua sujeito às regras já existentes de território, distância e autorização.

A pedreira esgotada deixa de preencher o terreno automaticamente. A reposição anterior escrevia em toda a área e podia substituir estruturas. O aviso orienta o soberano a ajustar a área ou autorizar o modo externo. A alteração é compartilhada pelos reinos NPC e pelos jogadores. Reutiliza o registro em `obras.yml` e as áreas de `huts.yml`, com leitura apenas e sem migração. Coordenadas alteradas antes da criação do registro podem depender da proteção de uma obra, casa ou posto.

Arquivos de produção em `Trabalho.java`, `Construtor.java` e `HutsJogo.java`. Sonda em `testes/paper/CargaCoreHomologacao.java` e `testes/paper/rodar-carga-core.sh`.

## Evidência

- Java 25, 116/116 JUnit aprovados. [CI do PR #23](https://github.com/ZogaP/Reinos/pull/23/checks)
- Paper 26.3 build 273. Com 50 moradores, três profissões, obstáculos dinâmicos, estoque cheio e quatro jogadores simulando VeinMiner, quatro blocos protegidos desde o início e um protegido após a reserva ficaram intactos. A consulta à pedreira exaurida preservou uma estrutura. A busca da pedreira descarregada deixou o chunk descarregado.
- A janela de 240 tiques registrou 19,82 TPS, 12,23 MSPT médio, p95 de 29,80 ms, p99 de 105,25 ms e pico de 551,87 MiB. Foram 12 minérios naturais para 12 ferro, 15 toras para 15 madeira, 3 colheitas para 3 unidades contabilizadas entre estoque e trânsito, 20 conclusões e um alvo invalidado.
- Reproduzir com `PAPER_TEST_PEDREIRA_SEGURA=true`, `PAPER_TEST_MISTO=true` e o runner de carga para 50 moradores com os três argumentos booleanos em `true`. Evidência esperada com `PEDREIRA_SEGURA_PASS`.

O minerador ainda credita diretamente ao estoque pela operação existente. Transporte físico, especialização por minério e importação de estruturas legadas são próximos recortes da R0.4. A aprovação de produção depende da composição com os demais PRs e de homologação prolongada.
