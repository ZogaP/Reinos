# Renaissance A03: integração ao plugin

Felipe · 24/12/2026, 19h31 BRT (UTC−03). Branch `feat/renaissance-a03-integracao`, sobre `feat/renaissance-a02-integracao` (`12ea1ba`, PR #24). A arte vem de `feat/renaissance-a03-construcoes` (`26567e5`). A A02 continua disponível à parte e este ramo não a altera. Esta linha **não** inclui R0.3.1 nem posteriores.

## O que muda

- **Armas raciais.** As 16 raças restantes ganham os três modelos, nas mesmas chaves `reinos:armas/<raça>_<1..3>`. Itens existentes mudam de aparência com o pacote; dano, encantamentos e identificadores não mudam.
- **`/visual`.** De 31 para 48 aparências: um escudo por raça nova e o escudo élfico.
- **Cidadãos.** Coletor e mercador vestem roupa de ofício.
- **Guardas.** Farda, escudo da raça e, para humanos, capacete. A guarda de elite tem armadura própria. Só muda a aparência dos mesmos itens.
- **Criaturas.** Cervo astral, lobo gigante, duende ladrão, vaga-lume arcano e rei lich usam ossos animados. O mimic tem modelos novos.
- **Móveis.** 27 modelos novos nas mesmas chaves, sem migração.

A inteligência dos NPCs, hunts, armazenamento e persistência não foram tocados. A trava `renaissance.ativo: auto` vale também para roupas e fardas novas.

## Defeito corrigido no caminho

**Criaturas queimando ao sol.** Duende, mimic e lobo usam um zumbi invisível como base. O plugin pedia `setShouldBurnInDay(false)`, mas no Paper 26.3 eles pegavam fogo: em oito segundos o duende ficava com 1 de vida. `Criaturas.aoSol` cancela só o fogo do sol; lava, fogo e flechas flamejantes continuam valendo.

**Armas longas cobrindo o rosto (27/12/2026).** Felipe viu no jogo que cajados, lanças e tridentes passavam na frente do rosto em terceira pessoa. Eles ficavam em pé, com a ponta na altura da cabeça; quando o corpo gira e a cabeça não, a ponta cobre o rosto. Agora ficam inclinados para a frente, com a mão no mesmo ponto do cabo. São 22 modelos, da A02 e da A03. Só mudou a pose em terceira pessoa: forma, textura, primeira pessoa e escudos são os mesmos. A arte original da A02 não foi alterada; `inclinar`, em `aplicar_renaissance.py`, faz o ajuste.

Num simulador com nove vistas por arma, a cobertura média do rosto caiu de 15% para menos de 1%; no pior caso, o bastão arbóreo, de 88% para cerca de 30%. No cliente, quatro armas foram vistas em cinco giros do corpo, e o bastão arbóreo também em F5 com escudo: `evidencias/pose-armas-longas.jpg`. Não foram vistas em movimento, atacando ou na mão esquerda.

## Evidência

| Verificação | Resultado |
| --- | --- |
| `mvn verify`, Java 25 | 116 testes, nenhuma falha |
| `aplicar_renaissance.py --conferir` | pacotes iguais à fonte |
| 80 armas emitidas pelo JAR de produção e por este | 72 idênticas. As 4 do elfo mudam só o modelo. As 4 do tritão mudam pelo PR #21 |
| Dados salvos na cópia do mundo | 9 jogadores e 130 itens lidos; `/visual` aplicado e desfeito 56 vezes sem diferença |
| `/visual` em itens novos | 208 combinações reversíveis |
| Cidadãos existentes | 86 com corpo; 13 coletores e 7 mercadores com roupa nova |
| Fogo do sol, antes e depois | 8 s ao meio-dia: antes, 121 s de fogo e perda de vida; depois, fogo 0 e vida cheia nas criaturas de base zumbi |
| Cliente 26.3 | pacotes baixados do servidor; 48 armas, 16 escudos, 27 móveis, 7 ofícios, guardas e seis criaturas vistos no jogo |

Servidor: Paper 26.3 build 273 em cópia descartável. Nas fotos, as criaturas vieram do comando do plugin. Armas, móveis, cidadãos e guardas foram montados por comando com os mesmos modelos. Nos guardas criados pelo plugin, a farda e o escudo foram conferidos pelos dados da entidade.

Imagens em `arte/renaissance-integracao/a03/evidencias`.

## Não testado

- Combate prolongado com as criaturas novas e móveis colocados pelo item do plugin.
- Vários jogadores ao mesmo tempo, carga prolongada e encerramento abrupto.
- Bedrock/Geyser e combinação com R0.3.1 ou posteriores.
- Aprovação artística de Felipe e Bila.

## Fora desta integração

- Raia-lunar e caranguejo-coral: arte pronta; entrar no jogo pede atributos e nascimento, decisão de gameplay.
- Roupas de pedreiro e armazenista: prontas, à espera das profissões.
- Construções: `.nbt` e `.litematic` prontos. Ligar cada uma a um posto é da frente de colônias.

## Produção

Vale o aviso da A02: **mesclar um pacote novo na `main` sem trocar o SHA-1 impede a entrada dos jogadores**. Use um endereço preso a um commit.
