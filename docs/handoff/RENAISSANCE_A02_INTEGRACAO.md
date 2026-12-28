# Renaissance A02: integração ao plugin

Felipe · 24/12/2026, 18h35 BRT (UTC−03). Branch `feat/renaissance-a02-integracao`, sobre `fix/miguel-tridente-racial` (`3e0684e`, PR #21) com `origin/main` (`d1ad099`). A arte vem do marco A02, commit `657c682` do PR #14, que continua intacto. Esta linha **não** inclui R0.3.1, R0.3.2 nem R0.4.

## O que muda

- **Armas raciais.** Humano, anão, elfo e tritão usam os modelos A02 nas mesmas chaves `reinos:armas/<raça>_<1..3>`. Itens que os jogadores já têm mudam de aparência com o pacote. Dano, velocidade, encantamentos e identificadores não mudam.
- **Arco élfico.** Era o único sem modelo próprio. Os novos já saem com ele, e os antigos o recebem quando o jogador entra.
- **`/visual`.** Aplica 31 aparências a equipamento comum da raça do jogador. `/visual remover` devolve o item original.
- **Cidadãos.** Lenhador, fazendeiro, minerador, caçador e ferreiro vestem a roupa do ofício sobre a pele de cada raça. Só humanos usam chapéu. A inteligência dos NPCs não foi tocada.
- **Mundo.** Javali, caracol, ent e rastejador usam ossos animados. Adaga, martelo de guerra e cajado de cura têm modelos novos.
- **Trava de segurança.** Roupas e `/visual` só ligam quando o SHA-1 entregue é o do pacote deste JAR (`renaissance.ativo: auto`).

`tritao_cajado_correnteza` é o único modelo A02 sem item correspondente no plugin.

## Dois defeitos corrigidos no caminho

1. **Tridente sem arremesso para quem tem classe.** Agachar + usar já aciona a primeira habilidade de toda classe, que cancelava o clique mesmo em recarga. Com o PR #21 sozinho, quem tem essa habilidade liberada não arremessa. Agora segurar arremessa, e o toque rápido (menos de 10 ticks) usa a habilidade. A sonda do PR #21 ganhou esse cenário e falhava antes da correção.
2. **Pacote perdido na primeira entrada.** O cliente 26.3 descarta a janela de confirmação aberta durante o carregamento. O jogador novo ficava sem texturas até reconectar. O servidor agora pede de novo quando o mundo termina de carregar, se ainda não houve resposta.

## Evidência

| Verificação | Resultado |
| --- | --- |
| `mvn verify`, Java 25 | 113 testes, nenhuma falha |
| 80 armas emitidas pelo JAR de produção e por este | 72 idênticas. As 4 do elfo mudam só o modelo. As 4 do tritão mudam pelo PR #21 |
| Itens salvos na cópia do mundo | 8 jogadores e 130 itens lidos sem falha. `/visual` aplicado e desfeito 39 vezes sem diferença |
| `/visual` em itens novos | 191 combinações reversíveis, com atributos, desgaste e encantamentos iguais |
| Reinos existentes | 11 reinos e 8 jogadores carregados, 86 cidadãos com corpo |
| Pacote antigo com JAR novo | A trava desliga roupas e `/visual` e avisa no console |
| Tridente, Paper em duas instâncias | 11 cenários aprovados, com classe definida |
| Cliente 26.3 | Pacotes baixados do servidor, armas das quatro raças, arco antigo atualizado, troca com aldeão com tridente na mão, arremesso e retorno, 23 aparências por `/visual`, cidadãos em vila real e quatro criaturas |

Servidor: Paper 26.3 build 273 em cópia descartável. A comparação de `dados.yml` antes e depois mostrou só produção, impostos e contagem de casas, que o jogo recalcula em andamento.

Imagens em `arte/renaissance-integracao/a02/evidencias`.

## Não testado

- Vários jogadores ao mesmo tempo e carga prolongada.
- Encerramento abrupto do servidor.
- Bedrock/Geyser.
- Combinação com R0.3.1 ou posteriores.
- Aprovação artística de Felipe e Bila.

## Produção: pontos de atenção

- O `pack.url` copiado da produção aponta para o arquivo na `main`, com SHA-1 fixo. **Mesclar um pacote novo na `main` sem trocar o SHA-1 impede a entrada dos jogadores**, porque o pacote é obrigatório. Use um endereço preso a um commit.
- Na cópia local da produção, `plugins/ReinosMundo/config.yml` contém a configuração do Reinos. O Mundo envia então o pacote errado e as criaturas ficam sem modelo. Confira no servidor e corrija junto com a instalação.

## Refazer

```
python scripts/aplicar_renaissance.py            # recria os dois pacotes e catálogos
python scripts/aplicar_renaissance.py --conferir # só compara
```

Execute depois de `mundo/ferramentas/gerar.py`. As sondas estão em `testes/paper/RenaissanceHomologacao.java` e `TridenteRacialHomologacao.java`.
