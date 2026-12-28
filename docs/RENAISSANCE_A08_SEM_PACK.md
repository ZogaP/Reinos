# A08: decoração para quem não tem o pack

Antes, móvel do ReinosMundo sem o pack aparecia como cubo roxo e preto. Agora aparece um item parecido do próprio Minecraft.

| Peça | Sem o pack |
| --- | --- |
| Placas | Placa de carvalho |
| Caixotes | Barril |
| Bandeiras | Estandarte do jogo, na cor mais próxima da raça |
| Brasões | Bloco de lã, na cor mais próxima da raça |
| Cadeira, mesa, totens, altares | Escada, tábua, tora ou pedra do material da peça |
| Forja, tear, candelabro, lanternas, braseiros | Bigorna, tear, vela, lanterna, fogueira |
| No inventário | Papel com o nome da peça |

São 16 cores para 20 raças, então quatro cores se repetem.

## Como funciona

O servidor manda um item comum, por exemplo um barril, com o texto `reinos_mundo:movel/caixote_tabuas` em `custom_model_data`. O pack ensina o barril a trocar de modelo quando lê esse texto. É o mesmo contrato dos marcadores de construção.

Cada peça continua com uma só entidade, igual para todos os jogadores. Não há envio separado por pessoa.

| Alternativa | Por que não |
| --- | --- |
| Duas peças, uma para quem tem o pack e outra para quem não tem | Dobra as entidades e precisa controlar quem vê cada uma |
| Pacote alterado por jogador | Usa código interno do servidor, que muda a cada versão |

## Compatibilidade

- **Peça e item antigos** são atualizados ao carregar o chunk, entrar no servidor ou abrir o baú. Nada precisa ser recolocado.
- **Pack de outra versão em `pack.url`:** o plugin percebe pelo SHA-1 e mantém o formato antigo, com aviso no log.
- **Voltar de versão:** a peça continua no mundo com a aparência do item do jogo.
- **Item comum não muda.** Papel, barril e os outros 60 itens mantêm a definição original do Minecraft 26.3, guardada em `mundo/ferramentas/itens-vanilla-26.3.json`. Ao mudar a versão do Minecraft, refaça essa cópia com `scripts/reserva_a08.py --vanilla`.

`python scripts/reserva_a08.py --aplicar` roda por último, depois de `decoracao_a07.py`. O pack passa a 1.203 arquivos e 682.042 bytes, SHA-1 `62702624f4475c65b3495cfdbe4c5cf304a6e63e`.

## Fica para depois

Criaturas, plantações e blocos novos do Mundo ainda usam o modo antigo. Sem o pack, continuam roxos e pretos.

**Não verificado:** cliente Minecraft sem o pack. O estandarte usa um modelo especial do jogo e é o primeiro a conferir.
