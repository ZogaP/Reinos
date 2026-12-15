# Parte Claude 0.4.2 (branch `claude/rotina-0.4.2`)

Base: `main` (0.4.1). Nada da aventura 0.5.0 está nesta branch.

## Arquivos

Novos:
- `servico/Rotina.java`: horário, folga, casa, preferências por raça, nado dos tritões e conversa entre moradores.
- `servico/Eventos.java`: pedidos dos cidadãos, caravanas, títulos e crônica. Guarda os dados em `plugins/Reinos/eventos.yml`.
- `TesteRotina.java`: `/reinos testerotina`. Altera o mundo: só em servidor de teste.
- `src/test/...`: JUnit com regras, mundo, intrigas e pack (Maven: `mvn test`).

Alterados (pontos de união com a 0.5.0):
- `ReinosPlugin`:
  - cria e inicia `eventos` e `rotina` logo depois de `salao`;
  - desliga os dois no `onDisable`;
  - lê `diplomacia.protecao-novato-dias`;
  - mostra o título escolhido no prefixo do chat.
- `Comandos`:
  - `/titulo`;
  - `/reino pedidos` e `/reino cronica`, desviados antes de `reino(pl, a)`;
  - admin `/reinos caravana <reino> [dist]`, `/reinos pedidos <reino>`, `/reinos testerotina`.
- `Construtor`:
  - `natural(Material)` virou lista de materiais feitos pelo homem: vegetação e terreno não bloqueiam a obra;
  - log de motivo por área pulada;
  - `desenterrar()` depois de cada etapa, para quem fica preso dentro de um bloco subir à superfície.
- `Trabalho`:
  - só manda trabalhar quem `rotina.podeTrabalhar()`;
  - fora do expediente larga a tarefa e a ferramenta;
  - caçador usa ARCO em vez de besta (suspeita `set_equipment`).
- `Vida`:
  - `passear()` desligado quando a rotina está ativa;
  - descrição da atividade ao clicar no morador;
  - clique só com a mão principal.
- `Corpos`:
  - movimento e rotação suavizados;
  - pose de nado (`Pose.SWIMMING`) quando `rotina.nadando()`;
  - clique só com a mão principal.
- `Diplomacia`:
  - a deriva de reputação só conta desde a fundação do reino;
  - `protecaoNovatoDias` bloqueia guerra e raid de NPC contra reino novo.
- `TesteVida`: o passo de trabalho roda às 9h (expediente).
- `config.yml` (aditivo):
  - `cidadaos.rotina: horario|livre|desligada`;
  - `eventos.*`;
  - `diplomacia.protecao-novato-dias`.
- `plugin.yml`: comando `titulo`; versão 0.4.2 escrita direto (o `compilar.py` não filtra variáveis).
- `pom.xml` 0.4.2; `compilar.py` lê a versão do pom.

Ao integrar com a 0.5.0:
- **Tritões:** a 0.5.0 quer assentamentos submersos, e a `Rotina` já procura água no território e mantém os tritões embaixo d'água. Com a vila no fundo, o "lugar preferido" deles vira a própria vila.
- **Áreas próprias de cultivo:** se a 0.5.0 trocar onde cada raça cultiva ou coleta, só o `Trabalho` muda. A `Rotina` só decide se é hora de trabalhar.
- **Arma goblin com besta:** mesmo risco `set_equipment` (não confirmado). Testar no cliente antes de liberar.

## Testes desta branch

Servidor Paper 26.3 de teste (Linux, Java 25), JAR gerado por `compilar.py` (ECJ) e também por Maven:

| Teste | Resultado |
|---|---|
| `reinos verificar` | 70/70 |
| `reinos autoteste` | 91/91 |
| `reinos testevida` | 39/39 (Maven) |
| `reinos testerotina` | 11/11 (ECJ e Maven) |
| JUnit | 27/27 |

Robôs (mineflayer, Paper 26.1.2), fora do repositório:
- origem e reino 23/23;
- mundo e cidadãos 28/28;
- conteúdo 0.4.2 (pedidos, caravana, balcão, título, crônica) 15/15;
- intrigas 14/15: a investigação tem 25% de chance por tentativa e o tesouro de teste acaba.

Visto no cliente real (Minecraft 26.3, PC do Miguel):
- pedidos com ❗;
- caravana com corpo da raça e lhama;
- balcão de negócio;
- título no chat;
- livro da crônica.

A rotina, o nado e a fluidez dos corpos ainda não foram vistos no cliente.
