# Handoff: integração R0.5 + A06

28/12/2026, 12h11 BRT (UTC−03). Responsável: Felipe. Branch `integracao/felipe-r05-a06`, no fork `lipefp/Reinos`. Base `71af3d07d80a747d4f3a7aa9007dcfb244e0f9e4`. SHA homologado `328c181cdacd105b66288e1cb11214ab706bdf08`.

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
| Carga prolongada, 50 cidadãos e 2.400 tiques | 19,97 TPS, 4,31 ms de média, p95 de 12,66 ms, diferença de saldo zero |
| Atualização e volta com os dois plugins, a partir do JAR instalado | 4 partidas. 80 armas iguais, 6 cidadãos com o mesmo UUID, jogador, tesouro e itens mantidos |
| Pack candidato | 3.090 arquivos iguais, menos `gui.json`, que ganha um glifo |

Rodou no Actions do fork, com o pack candidato montado durante o teste.

## Não executado

* Cliente Minecraft. Nenhuma captura desta integração.
* Cópia do mundo oficial. O ensaio usa um mundo de teste.
* Robôs de `testes/robos` e `mundo/testes`, que dependem de um computador preparado.
* Vários jogadores ao mesmo tempo e Bedrock.

## Pendências

1. Miguel confirmar que não tem alteração local no `REINOS-pack.zip` (Issue #51). Depois: `python3 scripts/interface_a06.py --aplicar`, tirar o passo provisório do CI e homologar de novo.
2. Revisão do Miguel no PR oficial.
3. Tag `renaissance-r0.5-a06-rc1`, que gera a release com os hashes.
4. Autorização de Felipe para instalar.
