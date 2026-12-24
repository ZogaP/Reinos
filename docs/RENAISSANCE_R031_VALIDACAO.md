# Renaissance R0.3.1 — Validação comparativa

Paper `26.3-273-main@f9a9898`, Java 25.0.1, heap `256–950 MiB`, seed `20261224`, mundo plano, loopback e dados descartáveis. Cada janela amostra 240 tiques após 60 de aquecimento, com índice de canteiros preenchido. As sondas usam a fase do servidor e entidades reais. Os jogadores de mineração são simulados, sem uma sessão de cliente Minecraft.

## Carga de trabalho

| Cenário | TPS R0.3 → R0.3.1 | MSPT R0.3 → R0.3.1 | p95 / p99 R0.3.1 | Soma dos tiques | Heap pico | Eventos de rota | Pico tarefas / veios |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 10 agricultores | 19,67 → 19,83 | 7,97 → 7,16 | 14,97 / 53,47 ms | 1.719,05 ms | 523,00 MiB | 57 | 10 / 0 |
| 25 agricultores | 19,27 → 19,75 | 11,20 → 9,92 | 32,93 / 64,79 ms | 2.379,63 ms | 531,50 MiB | 239 | 25 / 0 |
| 50 agricultores | 19,82 → 19,66 | 10,25 → 13,57 | 55,49 / 99,47 ms | 3.257,47 ms | 566,36 MiB | 603 | 50 / 0 |
| 50, parede fixa, baú cheio, 4 mineradores | 19,26 → 19,58 | 16,06 → 18,83 | 43,41 / 176,92 ms | 4.518,34 ms | 540,82 MiB | 793 | 50 / 4 |
| 50, aberturas durante a medição, baú cheio, 4 mineradores | — → 19,74 | — → 11,58 | 22,28 / 82,92 ms | 2.778,98 ms | 554,50 MiB | 577 | 50 / 4 |
| 50 mistos, parede dinâmica, 4 mineradores simulados | — → 19,83 | — → 11,46 | 28,45 / 62,96 ms | 2.749,69 ms | 569,42 MiB | 426 | 48 / 4 |
| 100 agricultores, exploratório | — → 19,82 | — → 14,90 | 39,18 / 125,99 ms | 3.575,89 ms | 582,32 MiB | 1.002 | 100 / 0 |

| Cenário | Canteiros concluídos | Comida física | Virtual | Em trânsito | Diferença apurada | Saídas com alvo maduro |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| 10 | 10 | 0 | 6 | 4 | 0 | 0 |
| 25 | 25 | 0 | 5 | 20 | 0 | 0 |
| 50 | 47 | 1 | 6 | 40 | 0 | 0 |
| 50, parede fixa | 9 | 0 | 3 | 6 | 0 | 0 |
| 50, aberturas durante a medição | 8 | 0 | 0 | 8 | 0 | 0 |
| 50, profissões mistas | 3 | 0 | 3 | 0 | 0 | 0 |
| 100 | 78 | 0 | 7 | 71 | 0 | 0 |

A execução exploratória inicial de 100 apontou 77 unidades para 75 colheitas. Havia dois recibos de carga e quatro unidades no baú. O coletor periódico também materializava a produção passiva por relógio. O controle repetido isolou essa origem, fixando a referência de produção passiva da vila durante a sonda. Conciliou 78 colheitas com 7 unidades virtuais e 71 em trânsito.

Na parede fixa, o #19 anotou 14 saídas com cultura madura e 21 colheitas. A R0.3.1 registrou zero saídas e nove colheitas. O p95 foi de 36,17 ms no #19 e 43,41 ms nesta repetição. A auditoria anterior não coletou p99. Os cenários atuais acrescentam deslocamento com carga e confirmação persistente. Com alvos atrás da parede, os NPCs aguardam ou replanejam; a queda no número de saídas durante os 240 tiques não demonstra que todos chegarão ao recurso. A janela também não comprova o desfecho de toda a fila de entregas. Com 50 agricultores em terreno aberto, a tarefa de entrega continuava para 40 dos 47 itens no fim. Acompanha-se o número de rotas e o tamanho da fila para evitar trocar abandono por espera excessiva. No caso misto, 27 trabalhos foram concluídos. As três colheitas, 12 toras e 20 minérios reconciliaram com os saldos de comida, madeira e ferro. Houve seis rodadas com quatro jogadores simulados usando VeinMiner.

## Cortes de persistência e regressões

- **Hunts** — Dois cortes abruptos com bloqueio deliberado das escritas. Dois reinícios por caso preservaram 1.640 coroas na queda antes do crédito, com a entrada externa de 40, e 1.615 depois do crédito, incluindo o débito de 25. Um recibo e nenhuma ordem pendente em cada execução. A sonda de abates do #16 também passou nas três partidas, incluindo carregamento de placar legado, reenvio do UUID, falha de escrita, campeão e prêmio único.
- **Armazém** — Baú duplo identificado como um só inventário, seleção por categoria, retirada distribuída, barril substituído e depósito particular ignorados. A queda após reservar ocorreu com cinco madeiras físicas. A queda após gravar o baú ocorreu com quatorze. A recuperação convergiu para quatorze madeiras físicas, três na reserva e saldo virtual de madeira zero. Reapresentar a mesma carga preservou os saldos. O prêmio das Hunts creditado enquanto havia reserva de estoque permaneceu em 1.500 coroas.
- **VeinMiner** — Quatro operações simultâneas e 50 extras com teto de três por tique. A sonda passou em Silk Touch, limites, ímã, durabilidade, ferramenta inquebrável, flag, pá, território, borda de chunk e precedência da arma racial. Em 48 quebras extras de diamante, Fortune III rendeu 115 diamantes, Unbreaking III consumiu 15 pontos de durabilidade e foram observados 245 de XP em orbes. Esses valores dependem do sorteio. Troca de ferramenta e mudança do estado online interromperam uma extração em curso.
- **Suíte** — 113/113 testes na composição de controle e 116/116 após o incremento. Os três novos testes de JUnit cobrem saldo, reserva, resto de cota, falha de escrita, devolução de ordem e coexistência com o recibo das Hunts.

## Reprodução

Para carga, use o [roteiro da R0.3](RENAISSANCE_R03_DESEMPENHO.md) com o JAR da branch R0.3.1 e o script `testes/paper/rodar-carga-core.sh` desta revisão. Acrescente os cenários abaixo executando com diretórios novos.

```bash
PAPER_TEST_PAREDE_FIXA=true bash testes/paper/rodar-carga-core.sh "$PAPER_JAR" "$PAPER_API_CLASSPATH" "$REINOS_JAR" /tmp/core-r031-fixo 50 true true true
bash testes/paper/rodar-carga-core.sh "$PAPER_JAR" "$PAPER_API_CLASSPATH" "$REINOS_JAR" /tmp/core-r031-dinamico 50 true true true
bash testes/paper/rodar-carga-core.sh "$PAPER_JAR" "$PAPER_API_CLASSPATH" "$REINOS_JAR" /tmp/core-r031-100 100 false false false
PAPER_TEST_MISTO=true bash testes/paper/rodar-carga-core.sh "$PAPER_JAR" "$PAPER_API_CLASSPATH" "$REINOS_JAR" /tmp/core-r031-misto 50 true false true
```

Para os cortes do estoque, compile `testes/paper/EstoqueR031Homologacao.java` contra o JAR Reinos e a API Paper e empacote `estoque-r031-plugin.yml` como `plugin.yml` do auxiliar. Use dois mundos vazios em pastas distintas com `pause-when-empty-seconds=-1`, nas variantes `-Dreinos.teste.depoisDoCredito=false` e `true`. A primeira inicialização de cada variante termina com código 71 por interrupção deliberada. As duas seguintes precisam emitir `ESTOQUE_R031 PASS` e desligar normalmente. As sondas de Hunts e VeinMiner seguem o mesmo empacotamento, com os descritores e parâmetros de seus relatórios.

## Prontidão

O teste de capacidade a 100 é exploratório. O p99 e o volume de recálculos na parede fixa ainda exigem redução de custo. A rodada de 240 tiques mostra várias cargas em trânsito. É preciso medir o desfecho após uma janela maior e conferir os bloqueios prolongados. O teste local no ext4 não cobre o filesystem da implantação. Ainda faltam validação interativa no cliente, revisão da autorização de baús legados em cópias existentes e o ensaio de interrupção entre a colheita e a gravação da entidade. A revisão é de homologação e **não atende, nesta etapa, aos critérios de build candidata para produção**.
