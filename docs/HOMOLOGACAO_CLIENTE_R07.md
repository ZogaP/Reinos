# Homologação no cliente Minecraft e ativação gradual

Servidor de teste com a integração [R0.6 + R0.7 + A07.2](INTEGRACAO_R07.md). Precisa de duas contas em reinos diferentes, e uma terceira pessoa ajuda na parte de invisibilidade. Conta cerca de uma hora.

**Situação: nenhum item foi feito ainda.** O CI testa regras no Paper, com jogadores sintéticos. Ele não vê imagem nem ouve som.

Marcar cada linha com `ok`, `falhou` ou `não testado`, com uma captura quando for visual. Captura do jogo e renderização ficam em pastas separadas.

## Preparar

1. Copiar o mundo do backup para o servidor de teste. Nunca usar o oficial.
2. Pôr os dois JARs, os dois packs com `url` e `sha1`, e conferir `/reinos verificar` e `/mundo verificar`.
3. Deixar as chaves de `interface` desligadas. Elas ligam na ordem da última seção.

## 1. Entrada e packs

O pack do Reinos é obrigatório: quem recusa não entra. Para testar sem ele, usar `pack.obrigatorio: false` só no servidor de teste.

| Situação | Conferir |
| --- | --- |
| Aceita os dois | Arma, skin, móvel, planta e criatura com a arte certa |
| Aceita o Reinos e recusa o Mundo | Móvel antigo com a arte antiga. Anotar o que ficou roxo e preto |
| Recusa os dois | Menus com itens do jogo, atril comum, som do jogo |
| Sai e entra com os packs em cache | Igual à primeira entrada |
| Vem do pack antigo | O cliente baixa os novos sem apagar nada à mão |

## 2. Regras da R0.6 e R0.7

| Fazer | Esperado |
| --- | --- |
| Entrar com um reino antigo | Mesmos cidadãos, níveis, baús e estoque |
| `/reino fundar` sem nome, com uma casa pequena | Reino fundado, primeiro morador perto da cama |
| `/reino moradia` numa casa sem porta | Diz o motivo da recusa |
| Fabricar os cinco marcadores na bancada | Aparecem no livro de receitas e abrem a confirmação da construção |
| Esperar anoitecer | Cada cidadão vai para a própria cama e volta ao trabalho de manhã |
| Quebrar uma cama ocupada e repor | O morador recebe um leito de novo |
| Casa com escada de mão | O cidadão chega à cama do andar de cima |

## 3. Confirmação

| Fazer | Esperado |
| --- | --- |
| Declarar guerra pelo menu e pelo comando | Pede confirmação nos dois. Fechar cancela |
| Terminar aliança | Igual |
| Abrir a confirmação e perder a condição antes de clicar | Recusa, sem gastar nada |

## 4. Visual e som, nas escalas de interface 1, 2, 3, 4 e automática

| Item | Conferir |
| --- | --- |
| Painel, cidadãos e residências | Texto sem corte, ícone nítido, fundo alinhado. Informação legível sem depender da cor |
| Marcadores no mundo | Frente virada para o lado certo nos quatro sentidos, luz normal, nível contado pelos cravos |
| Marcador no inventário, na mão e na moldura | Ícone legível e modelo sem ficar gigante |
| Decoração | Virada certa nos quatro sentidos, quebra e devolve a peça |
| Sons | Nenhum incomoda com dez cidadãos trabalhando. O alerta se ouve em combate. Legendas em português |
| Insígnias | Só arquivos no pack. Ainda não aparecem no jogo |

## 5. Efeitos dos poderes

| Fazer | Esperado |
| --- | --- |
| Usar escudo, investida e grito, visível | A outra pessoa vê |
| Tomar invisibilidade e repetir | A outra pessoa não vê escudo, rastro nem anel. Quem usa vê |
| Ficar invisível no meio do escudo | Some para os outros na hora |
| Soprar fogo invisível | O fogo aparece para todos. É ataque, e quem é atingido precisa ver |

Um defeito encontrado aqui vai para a issue sem passo a passo de reprodução público.

## 6. Desempenho

Vinte minutos com a vila cheia. TPS perto de 20 e nenhum erro repetido do REINOS no console. Comparar com cinco minutos do JAR atual no mesmo mundo.

## 7. A08, se o servidor de teste usar `ensaio/a08`

| Fazer | Esperado |
| --- | --- |
| Pegar tábua, lã ou corante | Receitas de decoração aparecem no livro |
| Fabricar uma peça de cada tipo | Placa, caixote, bandeira e brasão saem da bancada comum |
| Olhar os móveis sem o pack do Mundo | Item do jogo parecido, sem cubo roxo e preto. Começar pelas bandeiras |
| Abrir baú com decoração antiga | O item é atualizado e a quantidade não muda |
| `/reino brasao` como soberano e como membro | Só o soberano altera. O membro copia o estandarte |
| Estoque, produção, histórico e permissões no painel | Números iguais aos de `/reino recolher`. Texto sem corte na escala 4 |

Criaturas, plantas e blocos do Mundo continuam roxos e pretos sem o pack.

## Quando parar

Reino, item ou cidadão faltando, jogador que não entra, cobrança em dobro ou erro repetido de estoque. Parar, guardar o log e voltar ao backup. Problema só de imagem não para o teste: desligar a chave e seguir.

## Ativação gradual no servidor oficial

Só depois do roteiro e da autorização de Felipe. Tudo começa desligado. Entre uma etapa e outra, pelo menos um dia com gente jogando.

| Etapa | Mudar em `plugins/Reinos/config.yml` | Observar |
| --- | --- | --- |
| 0 | Nada. Só a atualização | Entrada, estoque, cidadãos, TPS |
| 1 | `interface.painel-huts: true` | Leitura nas escalas, cliques |
| 2 | `interface.marcadores-huts: true` | TPS, posição do símbolo |
| 3 | `interface.sons.ativo: true` | Reclamação de volume. Ajustar em `interface.sons.volume` |
| 4 | `interface.brasao-reino: true`, só com a A08 | Dois reinos com brasões parecidos |

`/reinos recarregar` lê o arquivo de novo, sem reiniciar. Para desfazer uma etapa, voltar a chave para `false` e recarregar. Nenhuma delas apaga dado.

**Entram junto com o JAR, sem chave:** confirmação de guerra e aliança, regras da R0.6 e R0.7, receitas dos marcadores e efeitos dos poderes. Para tirar um desses, só voltando o JAR.

A decoração depende de `/mundo dar` até a A08, que traz as receitas.

## Voltar a versão

Com as chaves desligadas, voltar os dois JARs e os quatro valores de pack (`url` e `sha1` dos dois plugins). Antes, ver se há operação pendente em `melhoria-hut.yml` e `estoque-manual.yml`, como em [INSTALACAO_R05_A06.md](INSTALACAO_R05_A06.md). O CI ensaia ida e volta com os dois plugins a cada mudança.
