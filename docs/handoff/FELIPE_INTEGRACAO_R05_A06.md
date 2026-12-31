# Handoff: integração R0.5 + A06

28/12/2026, 12h11 BRT (UTC−03). Responsável: Felipe. Branch `integracao/felipe-r05-a06`, no fork `lipefp/Reinos`. Base `71af3d07d80a747d4f3a7aa9007dcfb244e0f9e4`. SHA homologado `8f571914755d6e2cc7d72653ab4b2101191728df`. [PR #56](https://github.com/ZogaP/Reinos/pull/56).

## Release

[`renaissance-r0.5-a06`](https://github.com/ZogaP/Reinos/releases/tag/renaissance-r0.5-a06), commit `ecb13d25e9dc97da6aaa8afc08ffaa9d05bb10c1`, com a mesma árvore de arquivos do último commit do PR #56. Os hashes saíram iguais aos do ensaio. Arquivos baixados e conferidos, e o endereço do pack devolve o SHA-1 certo. **Instalada em 28/12/2026, 12h54** ([registro](LANCAMENTO_A03.md)).

| Arquivo | SHA-256 |
| --- | --- |
| `Reinos-0.5.0.jar` | `61881e336a8b0a13eafb67500f6b1c41e509f0c9098d47204b30d5678f86fd6a` |
| `ReinosMundo-0.1.0.jar` | `64e5a3f30382ccf7de90ed4de416ce3397fb0b51668372a0a68fc7da3c63ed03` |
| `REINOS-pack.zip` | `34831e63adaae323acedd419347e3d22741fb8b918b783cba88bdee80989349f` |
| `mundo-pack.zip` | `ea9f50e10e1bb7ca78786d23b3779b5b1f231bc64f6a419e1d248ceaf75afe4d` |

#53 e #55 foram fechados com nota, porque a base deles não era a `main`. #49 e #54 encerradas. #51 e #45 seguem abertas: falta ver no cliente, e o #44 não entrou.

## Auditoria

| PR | Destino |
| --- | --- |
| #52, #53, #55 | Em cadeia. O #55 contém os outros dois |
| #47, #48 | O conteúdo já vinha copiado no #53. Mesclados para registrar a autoria |
| #50 | Entrou. Caçada removida, com migração |
| #46 | Entrou. O CI agora compila o ReinosMundo |
| fork #2 | Entrou. Painel A06 |
| #44 | **Fora.** O próprio handoff pede o OK de Felipe no estilo, e os sons nunca foram ouvidos. A branch continua |

Conflitos só em `homologacao-paper.yml` e `rodar-sonda.sh`. Ficou a versão que contém os dois lados.

## Homologação

| Verificação | Resultado |
| --- | --- |
| Compilação dos dois plugins | passou |
| JUnit | 154, nenhuma falha. O ReinosMundo não tem testes |
| Cenários Paper 26.3 build 273 | 16 de 16. `carga-mista` também roda as entregas da R0.4, e `hut-melhorar` os benefícios da R0.5 |
| Carga prolongada, 50 cidadãos e 2.400 tiques | 19,95 TPS, 4,72 ms de média, p95 de 15,59 ms, diferença de saldo zero |
| Atualização e volta com os dois plugins, a partir do JAR instalado | 4 partidas. 80 armas iguais, 6 cidadãos com o mesmo UUID, jogador, tesouro e itens mantidos |
| Resource pack | 3.089 arquivos iguais, `gui.json` com um glifo a mais e 136 novos. SHA-1 `ad5eeef6f2fe4cf48cd147302168c3e7d9abcce0` |
| Montagem da release | JARs, packs e hashes. O pack dentro de cada JAR é igual ao publicado |

Rodou no Actions do fork, com o pack já gravado no repositório.

Felipe assumiu a integração e dispensou a confirmação de Miguel sobre o pack em 28/12/2026, 12h19. Antes de gravar, nenhuma branch publicada tinha pack mais novo que o da `main`. Se Miguel tiver alteração local, basta juntar a dele e rodar `scripts/interface_a06.py --aplicar` de novo.

Revisão do diff: sem erro crítico. Dois pontos de rotina estão no fim do [CHANGELOG](../../CHANGELOG.md).

## Não executado

* Cliente Minecraft. Nenhuma captura desta integração.
* Cópia do mundo oficial. O ensaio usa um mundo de teste.
* Robôs de `testes/robos` e `mundo/testes`, que dependem de um computador preparado.
* Vários jogadores ao mesmo tempo e Bedrock.

## Pendências

1. Validação com jogador no servidor oficial. Volta em [INSTALACAO_R05_A06.md](../INSTALACAO_R05_A06.md).
2. Ver no cliente: painel de poderes, painel de construções, ícones e fundo.
3. PR #44, para a próxima versão.
4. [Permissão de retirada](../A06_PERMISSOES_ESTOQUE.md), à espera de decisão.
5. [Guerra sem confirmação](../bugs/A06-1-guerra-sem-confirmacao.md) e [progresso comercial](../bugs/A06-2-progresso-comercial.md), ainda sem correção.
6. R0.6 só depois de esta versão ficar estável no servidor.
