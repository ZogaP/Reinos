# Contexto do REINOS

REINOS é um RPG medieval multiplayer para Minecraft Java 26.3 em Paper. O cliente usa resource packs do servidor e pode jogar sem mods. O desenvolvimento acontece em [ZogaP/Reinos](https://github.com/ZogaP/Reinos) com Miguel, Felipe, Caio, ChatGPT e Codex. A base inspecionada é `f31c25fb63cf223db2973913d12b35c47bc25dea`, em `main`, em 23/12/2026.

| Peça | Escopo |
| --- | --- |
| **Reinos 0.5.0** | Escolha de origem e aparência, 20 raças, 16 classes, habilidades, níveis e missões, reinos e soberanos, cidadãos, obras, cultivos, estoque, fronteiras, diplomacia, cercos e economia. |
| **ReinosMundo 0.1.0** | Biomas via datapack e gerador, criaturas e montarias, itens, receitas, móveis, plantações, magia, eventos noturnos, spawn e baú inicial. |
| **Servidor real** | Mundo, dados e configuração ficam fora do Git. O contexto anterior menciona `ConvocacaoReinos` como auxiliar externo e relata sincronização anterior de JARs. A equivalência com o servidor atual exige verificação separada. |

No Reinos, a origem define aparência, escala e particularidades raciais. Classes definem habilidades e progressão. O ciclo de vila envolve território, moradia, população e estoque. Cidadãos são entidades físicas com rotina, profissão e trabalho. A expansão de conteúdo inclui armas evolutivas, poderes, pets 3D, duelos, masmorras, chefes, relíquias, runas, forja, comércio, postos avançados, estações, festivais, pesca e utilidades.

A Colônia do PR [#8](https://github.com/ZogaP/Reinos/pull/8) propõe regras testáveis de área, postos, lenhador e distribuição entre inventários. O fluxo atual do jogo usa `Vida`, `Trabalho`, `Evolucao`, `Construtor` e `EstoqueBau`. O trabalho da Colônia deve preservar o comportamento desses serviços enquanto ganha integração.

A frente Miguel começa pela navegação de cidadãos tritões. O jogo já possui assentamento submerso, nado, algas e estoque. Cúpulas secas, cultivo terrestre pelos tritões e transporte físico ao estoque ainda precisam de implementação e validação conforme o [roadmap](ROADMAP.md).

## Referências

- [Arquitetura](ARCHITECTURE.md), [estado](STATUS.md), [design de jogo](GAME_DESIGN.md), [problemas conhecidos](KNOWN_BUGS.md) e [testes](TESTING.md).
- [Contexto técnico original](../CONTEXTO_PROJETO.md) com catálogo de comandos, pacotes, configurações, YAML, dados persistentes, APIs Paper e inventário histórico dos dois plugins.
- [Integração histórica](INTEGRACAO.md) e [documentação do ReinosMundo](../mundo/README.md). Use a revisão atual e o estado consolidado ao comparar instruções antigas.
