# Balanceamento simulado (1x1)

Gerado por `scripts/simular_balanceamento.py` com 400 lutas por par e cenário. Não muda nada no jogo.
Mostra quanto cada raça vence, em média, contra todas as outras num duelo em campo aberto com a mesma armadura.
50% é o equilíbrio. Acima de 60% ou abaixo de 40% merece olhar. `*` = raça nova do guia, números do guia e algumas suposições.

## Vitórias médias por cenário

| Raça | Geral | Tier I, dia | Tier I, noite | Tier III, dia | Tier III, noite | Vida | Arma I→III |
|---|---|---|---|---|---|---|---|
| Escolhidos de Valhalla * | **78%** | 85% | 82% | 75% | 68% | 14 ♥ | 7.5→13 |
| Elfo | **76%** | 76% | 71% | 83% | 75% | 9 ♥ | 8→15.5 (distância) |
| Meio-gigante | **74%** | 83% | 77% | 74% | 64% | 15 ♥ | 10.5→17.5 |
| Kitsune * | **70%** | 76% | 71% | 72% | 62% | 10 ♥ | 6.5→11 (distância) |
| Draconiano | **62%** | 56% | 44% | 76% | 70% | 11 ♥ | 7.5→14.5 |
| Orc | **60%** | 66% | 62% | 60% | 53% | 13 ♥ | 9.5→16.5 |
| Licantropo | **57%** | 36% | 87% | 22% | 85% | 10 ♥ | 6.5→11.5 |
| Fada | **56%** | 58% | 51% | 63% | 54% | 5 ♥ | 7→14 (distância) |
| Tritão | **55%** | 55% | 49% | 63% | 54% | 10 ♥ | 7.5→14 |
| Anão | **50%** | 52% | 43% | 56% | 50% | 11 ♥ | 8.5→15.5 |
| Vampiro | **48%** | 33% | 37% | 55% | 68% | 10 ♥ | 6.5→12.5 |
| Saci * | **45%** | 58% | 52% | 39% | 32% | 10 ♥ | 6→10 |
| Aracnídeo de Anansi * | **40%** | 50% | 40% | 39% | 30% | 12 ♥ | 5.5→9.5 |
| Elfo Sombrio | **39%** | 8% | 56% | 20% | 71% | 10 ♥ | 6→11 |
| Goblin | **36%** | 42% | 35% | 35% | 31% | 7 ♥ | 6→11 |
| Múmia | **34%** | 23% | 18% | 53% | 42% | 10 ♥ | 7.5→14 |
| Arbóreo * | **32%** | 48% | 36% | 26% | 17% | 16 ♥ | 7→12 |
| Gnomo | **30%** | 36% | 32% | 28% | 24% | 8 ♥ | 6.5→11.5 |
| Humano | **30%** | 32% | 26% | 34% | 26% | 10 ♥ | 7.5→14 |
| Morto-vivo | **27%** | 27% | 31% | 25% | 26% | 10 ♥ | 7.5→13.5 |

## Duelos mais desequilibrados (Tier III, noite e dia)

| Cenário | Vence | Perde | Vitórias |
|---|---|---|---|
| Tier III, dia | Escolhidos de Valhalla * | Arbóreo * | 100% |
| Tier III, noite | Vampiro | Arbóreo * | 100% |
| Tier III, noite | Elfo Sombrio | Arbóreo * | 100% |
| Tier III, dia | Escolhidos de Valhalla * | Morto-vivo | 100% |
| Tier III, noite | Escolhidos de Valhalla * | Arbóreo * | 100% |
| Tier III, dia | Escolhidos de Valhalla * | Licantropo | 100% |
| Tier III, dia | Escolhidos de Valhalla * | Elfo Sombrio | 100% |
| Tier III, noite | Escolhidos de Valhalla * | Morto-vivo | 100% |
| Tier III, dia | Escolhidos de Valhalla * | Aracnídeo de Anansi * | 100% |
| Tier III, dia | Orc | Arbóreo * | 100% |
| Tier III, dia | Meio-gigante | Arbóreo * | 100% |
| Tier III, noite | Licantropo | Arbóreo * | 100% |
| Tier III, dia | Draconiano | Elfo Sombrio | 100% |
| Tier III, noite | Escolhidos de Valhalla * | Aracnídeo de Anansi * | 100% |
| Tier III, noite | Meio-gigante | Arbóreo * | 100% |

## Matriz completa (Tier III, noite)

Linha vence coluna nesta porcentagem.

| | Human | Anão | Gnomo | Elfo | Elfo  | Gobli | Orc | Meio- | Draco | Morto | Tritã | Lican | Fada | Múmia | Vampi | Saci | Aracn | Kitsu | Escol | Arbór |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Humano | — | 31 | 58 | 12 | 4 | 69 | 11 | 3 | 5 | 46 | 17 | 2 | 22 | 22 | 15 | 52 | 25 | 11 | 1 | 90 |
| Anão | 69 | — | 90 | 13 | 25 | 63 | 69 | 21 | 21 | 64 | 30 | 32 | 49 | 50 | 31 | 86 | 73 | 40 | 34 | 83 |
| Gnomo | 42 | 10 | — | 20 | 5 | 54 | 25 | 21 | 1 | 34 | 7 | 11 | 42 | 28 | 13 | 45 | 30 | 18 | 2 | 54 |
| Elfo | 88 | 87 | 80 | — | 70 | 75 | 86 | 84 | 92 | 90 | 90 | 34 | 68 | 83 | 11 | 69 | 96 | 70 | 78 | 73 |
| Elfo Sombrio | 96 | 75 | 95 | 31 | — | 80 | 59 | 82 | 55 | 95 | 67 | 17 | 55 | 89 | 85 | 91 | 98 | 27 | 53 | 100 |
| Goblin | 31 | 37 | 46 | 25 | 20 | — | 24 | 13 | 16 | 58 | 8 | 5 | 32 | 26 | 34 | 38 | 61 | 30 | 15 | 59 |
| Orc | 89 | 31 | 75 | 15 | 41 | 76 | — | 26 | 10 | 85 | 64 | 5 | 34 | 66 | 54 | 68 | 80 | 39 | 45 | 100 |
| Meio-gigante | 97 | 79 | 79 | 17 | 18 | 87 | 74 | — | 77 | 92 | 68 | 22 | 34 | 76 | 29 | 92 | 88 | 42 | 37 | 100 |
| Draconiano | 95 | 79 | 99 | 8 | 45 | 84 | 90 | 23 | — | 96 | 72 | 36 | 44 | 79 | 78 | 98 | 98 | 31 | 84 | 100 |
| Morto-vivo | 54 | 36 | 66 | 9 | 5 | 42 | 15 | 7 | 4 | — | 15 | 1 | 18 | 37 | 8 | 59 | 28 | 8 | 0 | 82 |
| Tritão | 83 | 70 | 93 | 10 | 33 | 92 | 36 | 32 | 28 | 85 | — | 8 | 20 | 71 | 51 | 89 | 74 | 13 | 40 | 97 |
| Licantropo | 98 | 68 | 89 | 66 | 83 | 95 | 95 | 78 | 64 | 99 | 92 | — | 82 | 99 | 78 | 90 | 96 | 71 | 65 | 100 |
| Fada | 78 | 51 | 58 | 32 | 45 | 68 | 66 | 66 | 55 | 82 | 80 | 18 | — | 68 | 10 | 28 | 60 | 43 | 60 | 55 |
| Múmia | 78 | 50 | 72 | 17 | 11 | 74 | 34 | 24 | 21 | 63 | 29 | 1 | 32 | — | 25 | 63 | 72 | 28 | 6 | 97 |
| Vampiro | 85 | 69 | 87 | 89 | 15 | 66 | 46 | 71 | 22 | 92 | 49 | 21 | 90 | 75 | — | 88 | 97 | 98 | 37 | 100 |
| Saci | 48 | 14 | 55 | 31 | 9 | 62 | 32 | 8 | 3 | 41 | 11 | 10 | 72 | 37 | 12 | — | 59 | 51 | 5 | 54 |
| Aracnídeo de Anansi | 75 | 27 | 70 | 4 | 2 | 39 | 20 | 12 | 2 | 72 | 26 | 4 | 40 | 28 | 3 | 41 | — | 14 | 0 | 88 |
| Kitsune | 89 | 60 | 82 | 30 | 73 | 70 | 61 | 57 | 69 | 92 | 87 | 29 | 57 | 72 | 2 | 49 | 86 | — | 52 | 55 |
| Escolhidos de Valhalla | 99 | 66 | 98 | 22 | 47 | 85 | 55 | 63 | 17 | 100 | 60 | 35 | 40 | 94 | 63 | 95 | 100 | 48 | — | 100 |
| Arbóreo | 10 | 17 | 46 | 27 | 0 | 41 | 0 | 0 | 0 | 18 | 3 | 0 | 45 | 3 | 0 | 46 | 12 | 45 | 0 | — |

## O que o modelo não cobre

- Poderes ativos com recarga (fúria orc, morcego, faixas da múmia, bote do licantropo, cópias da kitsune, raízes, redemoinho) e as classes.
- Terreno: água (tritão, draconiano), escuro de caverna, portas e vãos, muralhas, quedas.
- Luta em grupo: cura e escudo de aliados (Arbóreo, Valhalla) valem muito mais em guerra do que num 1x1.
- Habilidade do jogador: mirar com arco e fugir bem (elfo, fada, kitsune) depende muito de quem joga.

Para testar uma mudança: altere o número em `Raca.java`, `ArmasRaciais.java` ou em `NOVAS`/`HIP` no script e rode de novo.
