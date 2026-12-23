# REINOS — desenvolvimento compartilhado

[Acesso e instruções para o Cowork](docs/CONEXAO-GITHUB.md).

Plugin de fantasia medieval para Minecraft Java 26.3, Paper e Java 25. O mundo de produção fica fora deste repositório. Classes mudam habilidades; raças definem aparência, poderes e cultura. Atualizações devem preservar mundos e dados.

## Estado atual

A branch compartilhada é `main`. Para começar, leia [AGENTS.md](AGENTS.md), [estado consolidado](docs/STATUS.md), [contexto do projeto](docs/PROJECT_CONTEXT.md) e [roadmap](docs/ROADMAP.md).

## Histórico da integração 0.4.1–0.5.0

| Branch | Base e situação |
| --- | --- |
| `main` | Código 0.4.1 reconstruído do JAR e validado na rodada anterior; referência comum |
| `claude/rotina-0.4.2` | Parte Claude 0.4.2 preservada, integrada na branch abaixo |
| `codex/aventura-0.5.0` | Missões, níveis, talentos, poderes, armas, materiais e arquitetura em desenvolvimento; não instalar |
| `integracao/0.5.0` | União das duas frentes, com rotina/eventos e aventura; validação automática em docs/VALIDACAO-INTEGRACAO.md; ainda não distribuir |
| `claude/mundo` | Integração + validação de jogabilidade + plugin REINOS Mundo |
| `claude/visual-felipe` (fork `lipefp/Reinos`) | Sobre `claude/mundo`: skins redesenhadas de todas as raças, acessórios 3D, proteção do território, chat do reino, painel, ranking e Discord; roteiro em docs/TESTE-FELIPE.md |
| `felipe/fase3-mapa-defesa`, `felipe/fase4-cerco` | Propostas sobre a anterior: torres de defesa, BlueMap e cerco; dependem do aval do Miguel |

O código original 0.4.0 não foi recebido como repositório: a base foi reconstruída do plugin e corrigida. A parte Claude 0.4.2 foi unida à aventura em `integracao/0.5.0`, preservando as duas branches de origem. Não chamar a 0.5.0 de pronta apenas porque compila.

## Compilar

Com Python, Java 25 e `libraries` de um Paper 26.3 inicializado:

```powershell
python compilar.py --java 'C:\caminho\java.exe' --libraries 'C:\caminho\servidor-teste\libraries'
```

O script usa ECJ e gera bytecode Java 21 contra a API do Paper. O resultado fica em `target`. O Maven também tem declaração das dependências; o caminho de build validado foi o script.

Os testes JUnit podem ser executados com `python testar.py --java <java25> --libraries <libraries-do-Paper>`. Esse comando compila o projeto e testa regras, dados e pack; não altera um mundo de servidor.

## Comandos novos da frente do Felipe

| Comando | O que faz |
| --- | --- |
| `/rc [mensagem]` | Chat só do reino; sem mensagem, liga e desliga o modo |
| `/ac [mensagem]` | Chat do reino com os aliados |
| `/reino painel` | Liga ou desliga o painel lateral |
| `/reino casa` | Volta ao centro do reino depois de 5 s parado (branch `felipe/mercado-e-casa`) |
| `/mercado [vender <preço>\|minhas]` | Mercado entre jogadores em coroas (branch `felipe/mercado-e-casa`) |
| `/perfil [jogador\|top <pvp\|monstros\|tempo\|vendas>]` | Estatísticas e ranking de jogadores (branch `felipe/mercado-e-casa`) |
| `/recompensa <jogador> <valor>`, `/recompensa lista` | Coroas pela cabeça de alguém (branch `felipe/mercado-e-casa`) |
| `/carta <jogador> <mensagem>`, `/cartas` | Correio entre jogadores, lido ao entrar (branch `felipe/mercado-e-casa`) |
| `/reino ranking [nivel\|populacao\|riqueza]` | Ranking dos reinos |
| `/reino torre`, `/reino torres` | Comprar e listar torres de defesa (Fase 3) |
| `/reino cerco` | Comprar o estandarte de cerco, em guerra (Fase 4) |

Configuração nova no `config.yml`: `protecao.*`, `painel.*`, `discord.*` e, nas fases 3 e 4, `torres.*`, `mapa.*` e `cerco.*`.
Arte: `scripts/skins_racas.py` gera todas as skins, `scripts/acessorios_racas.py` os acessórios e `scripts/assinar_skins.py` assina as de jogador no MineSkin.

## Trabalho conjunto

Siga [AGENTS.md](AGENTS.md) e use uma árvore de trabalho própria para cada tarefa. A coordenação acontece no GitHub e nos [handoffs](docs/handoff/). Os documentos [CLAUDE.md](CLAUDE.md) e [INTEGRAÇÃO](docs/INTEGRACAO.md) guardam instruções da integração histórica.

Não guardar aqui mundos, dados dos jogadores, tokens, Java instalado ou bibliotecas de servidor. O resource pack e as skins públicas assinadas em `src/main/resources` fazem parte do código e são versionados.
