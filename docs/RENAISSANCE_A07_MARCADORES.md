# A07: marcadores de construção

Piloto, desligado por padrão. Liga com `interface.marcadores-huts: true`.

Cada construção registrada ganha, em cima do próprio atril, um modelo que mostra a função e o nível. Só visual: registro, clique, custo e permissão continuam em `MenuHuts` e `HutsJogo`, que não mudaram.

| Função | Símbolo |
| --- | --- |
| Sede | Brasão com coroa |
| Residência | Casinha com janela acesa |
| Lenhador | Tora com machado |
| Armazém | Caixote, saco e barril |
| Construtor | Muro em obra e martelo |

| Nível | O que acrescenta |
| --- | --- |
| 1 | Travessa de madeira, um cravo |
| 2 | Ferragem, dois cravos |
| 3 | Travessa mais larga e flâmula, três cravos |
| 4 | Latão e lanterna, quatro cravos |
| 5 | Remates e friso de ouro, cinco cravos |

O número de cravos é o nível, então não depende de cor. O símbolo não muda.

## Identificadores

* `reinos:huts/hut_<função>_<nível>`: os 25 marcadores.
* `reinos:huts/hut_<função>`: o nível 1, com o nome já reservado em [RENAISSANCE_HUTS.md](RENAISSANCE_HUTS.md).
* `reinos:placas/placa_<função>`: placas de profissão. Encaixam na moldura do jogo, sem sistema novo. Ainda não há como o jogador obter.

Para Miguel: a função vem de `Hut.Tipo` em minúsculas. Tipo novo sem modelo faz `PackTest` falhar. Há modelos de nível 1 prontos para agricultor, minerador, pescador, ferreiro, guarda e mercador, fora do pack.

## Arquivos

`arte/renaissance/A07/marcadores`: `marcadores.py` (formas), `gerar.py` (modelos, texturas, `.bbmodel`, ícones, conferência), `previa.py`. Depois, `python scripts/marcadores_a07.py --aplicar`, sempre por último. O mesmo conteúdo gera o mesmo pack.

| Pack | Antes | Depois |
| --- | --- | --- |
| Arquivos | 3.226 | 3.343 |
| Tamanho | 3.533.643 bytes | 3.633.451 bytes |
| SHA-1 | `ad5eeef6f2fe4cf48cd147302168c3e7d9abcce0` | `2671034a876ed9f7037ec402caaf7fbac29973cf` |

Os 3.226 arquivos antigos continuam iguais, byte a byte. O servidor usa o pack preso ao commit da release, então o merge não afeta quem joga.

## Custo e proteção

* Um `ItemDisplay` por construção em área carregada, conferido a cada dois segundos. Não fica gravado no mundo.
* Só aparece se o cliente recebe o pack deste JAR. Senão, fica o atril comum.
* Some quando o atril é quebrado, a construção é apagada ou a chave é desligada.

## Verificado

| Verificação | Resultado |
| --- | --- |
| Geometria e UV das 42 peças | sem erro, até 35 cubos cada, nenhuma face coincidente |
| JUnit | 155, sem falhas |
| Cenários em Paper 26.3 | 17 de 17. `marcadores-huts` tem 7 conferências, com reinício |

**Não verificado:** cliente Minecraft. As imagens em `arte/renaissance/A07/previas` são renderizações. No jogo, conferir o lado da frente, a luz dentro do atril, a mão e a moldura.

**Limite:** o símbolo ocupa o bloco acima do atril. Do nível 3 em diante, a travessa passa quatro pixels para cada lado. Com bloco sólido nesses lugares, parte do modelo fica escondida.
