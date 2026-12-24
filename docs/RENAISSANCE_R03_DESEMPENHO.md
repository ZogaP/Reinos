# Medições da Renaissance R0.3 em Paper

A sonda usa Paper `26.3-273-main@f9a9898`, OpenJDK 25, `-Xms256m -Xmx950m`, seed `20261224`, distância de visão e simulação 5, mundo plano e quatro cargas sintéticas. A composição local usa o SHA `7b5bc36ef4efc37b37a1b2d7f1d7d5b006f66279` do #15 e somente as duas classes de gameplay do SHA `e69fdb287222310ab0553fb1ae6815b0a0ae8537` do #18. A composição passou em 109/109 testes JUnit. Os PRs #12, #16 e #17 não entram nessa composição.

## Reprodução

Em um checkout atualizado, crie uma árvore descartável de compilação sobre o SHA do #15 e copie apenas as classes de mineração do #18. Os arquivos abaixo ficam dentro da árvore descartável. As branches e os PRs originais continuam como referências do ensaio.

```bash
git worktree add --detach /tmp/reinos-r03-paper 7b5bc36ef4efc37b37a1b2d7f1d7d5b006f66279
for nome in Utilidades VeinMiner; do
  arquivo="src/main/java/br/reinos/servico/$nome.java"
  git show "e69fdb287222310ab0553fb1ae6815b0a0ae8537:$arquivo" > "/tmp/reinos-r03-paper/$arquivo"
done
mvn -f /tmp/reinos-r03-paper/pom.xml --batch-mode package
```

Defina `JAVA_HOME` com Java 25 e use caminhos absolutos para o JAR Paper, o classpath da API com dependências e o JAR Reinos compilado. `PAPER_TEST_RUNTIME` pode apontar para uma distribuição Paper já preparada em outra pasta descartável, com `cache`, `libraries` e `versions`. Execute uma linha por vez e confira a saída `CORE_CARGA`. O processo encerra sozinho. As quatro linhas usam pastas novas e o mesmo Java, Paper, classpath e JAR Reinos.

```bash
bash testes/paper/rodar-carga-core.sh "$PAPER_JAR" "$PAPER_API_CLASSPATH" "$REINOS_JAR" /tmp/core-10 10 false false false
bash testes/paper/rodar-carga-core.sh "$PAPER_JAR" "$PAPER_API_CLASSPATH" "$REINOS_JAR" /tmp/core-25 25 false false false
bash testes/paper/rodar-carga-core.sh "$PAPER_JAR" "$PAPER_API_CLASSPATH" "$REINOS_JAR" /tmp/core-50 50 false false false
bash testes/paper/rodar-carga-core.sh "$PAPER_JAR" "$PAPER_API_CLASSPATH" "$REINOS_JAR" /tmp/core-combinado 50 true true true
```

A sonda cria agricultores e culturas reais, pré-carrega os chunks e semeia o índice de canteiros para medir um cache quente. Desliga a agenda de descanso no cenário. Mede 240 tiques por execução após 60 de aquecimento. Contabiliza tentativas observadas por `EntityPathfindEvent` e saídas de tarefas cujo alvo anterior ainda está maduro. O último número indica trabalho interrompido ou reatribuído durante a janela. TPS vem dos tiques observados por tempo decorrido. MSPT vem de `ServerTickEndEvent`. Heap amostrado inclui servidor e plugins. As seis rodadas concorrentes de mineração usam quatro jogadores simulados, sem conexão de cliente.

## Resultado observado

Quatro execuções consecutivas, uma instância Paper por vez. Cada uma atingiu no pico a quantidade de tarefas correspondente ao número de agricultores da fixture.

| Cenário | TPS | MSPT médio / p95 | Processamento total | Heap de pico | Eventos de rota | Saídas com alvo maduro |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| 10 agricultores | 19,67 | 7,97 / 15,85 ms | 1.913,68 ms | 531,60 MiB | 25 | 0 |
| 25 agricultores | 19,27 | 11,20 / 20,73 ms | 2.687,84 ms | 555,86 MiB | 70 | 0 |
| 50 agricultores | 19,82 | 10,25 / 25,39 ms | 2.460,50 ms | 545,21 MiB | 193 | 0 |
| 50 agricultores, parede, baú cheio e quatro mineradores simulados | 19,26 | 16,06 / 36,17 ms | 3.853,78 ms | 579,97 MiB | 410 | 14 |

| Cenário | Pico da fila de tarefas | Pico da fila de veios | Colheitas | Comida no baú | Virtual | Diferença entre colheitas e saldo |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| 10 agricultores | 10 | 0 | 10 | 10 | 0 | 0 |
| 25 agricultores | 25 | 0 | 25 | 25 | 0 | 0 |
| 50 agricultores | 50 | 0 | 48 | 48 | 0 | 0 |
| Cenário combinado | 50 | 4 | 21 | 0 | 21 | 0 |

O cenário combinado executou seis rodadas de extração, produziu 410 eventos de rota em cerca de 12,46 s e registrou 14 saídas com o cultivo ainda maduro. O baú cheio enviou as 21 unidades ao virtual. A variação conjunta de obstáculos, lotação de estoque e mineração exige cenários separados para atribuir custo. As filas cresceram com as tarefas existentes e a fila de mineração chegou a quatro operações simultâneas. A sonda contabiliza produção do trigo. A contagem de drops da mineração foi conferida à parte no #18.

A medição com cache frio, feita antes do aquecimento explícito do índice, terminou as janelas de 240 tiques com zero tarefas no pico para 10, 25 e 50 NPCs, apesar da presença das entidades. O código avança a varredura em lotes com intervalo e a área do reino da fixture é grande. Isso justifica medir separadamente o tempo até a primeira tarefa, considerar cache indexado por zona de produção e distribuir o custo de varredura entre reinos. A execução em cache quente demonstra o custo do ciclo já ativo.

A sonda de desempenho é curta, usa um único reino e não reinicia durante a medição. As interrupções de processo das Hunts e os reinícios com carga de agricultor têm evidência própria nos PRs #17 e #15. Para liberar implantação, repetir em uma composição que inclua o #12 e com usuários reais, várias vilas, alternância de trechos carregados e desfecho dos ciclos em estoque cheio.
