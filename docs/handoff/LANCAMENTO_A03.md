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
- Não houve ensaio do conjunto em Paper nem em cópia do mundo. Continuam valendo as ressalvas dos handoffs `MIGUEL_R031.md`, `MIGUEL_R032.md` e `MIGUEL_R04_PEDREIRA.md`.

## Depois da instalação

- Entradas antigas de `huts.yml` sem marcador pedem nova autorização: `/reino hut bau <id> [categoria]`.
- Para usar as duas metades de um baú de estoque antigo, mirar nele e repetir `/reino estoque definir`.
- A pedreira esgotada não se preenche mais sozinha.
