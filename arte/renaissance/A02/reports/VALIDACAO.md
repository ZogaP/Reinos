# Relatório de validação A02

Data dos testes: 24/12/2026. Cliente Minecraft Java 26.3, Blockbench 5.2.4, Windows 11.

## O que foi testado no jogo

Cliente original, diretório isolado, mundo de teste próprio, usuário offline. Nenhum mundo existente e nenhum servidor foram tocados.

- 29 armas: expostas no mundo, sprite na barra, primeira pessoa, terceira pessoa na mão de um manequim da raça, contextos de moldura e de item caído.
- 3 arcos puxados; Tridente das Marés carregado; escudos da Guarnição e de Concha bloqueando.
- Moldura real: Escudo da Guarnição, Escudo de Concha e Espada do Legado. Item caído real: Tridente das Marés.
- 4 conjuntos de armadura vestidos por manequins, com elmo 3D.
- 4 criaturas em escala real, com repouso e andar; atacar em três delas e recolher no caracol. O movimento veio de funções de teste do datapack, não do servidor.
- 8 cidadãos com skin e chapéu.
- Registro do cliente sem avisos de modelo, textura ou função do pacote (`capturas/minecraft-26.3-registro.txt`).

## O que foi só validado por estrutura

- Bloqueio do Escudo Bastião e carga dos tridentes do Pescador e de Coral: usam a mesma pose dos itens testados, mas não foram vistos em uso.
- Mão esquerda: vista com escudos; as demais armas têm pose calculada.
- Variações `var_*` e componentes avulsos: validador e prévia, sem teste no jogo.
- Skins com braço fino (3 px) não foram produzidas.

## O que não foi testado

- Integração com o plugin e com o servidor: criaturas, chapéus e roupas não estão ligados a nada do servidor.
- Desempenho com muitas criaturas ou muitos jogadores.
- Convivência com shaders, OptiFine, Iris ou outros pacotes.
- Versões do cliente diferentes da 26.3.

## Blockbench

Todas as fontes principais foram abertas na interface real, giradas e revisadas: 29 armas, 4 elmos, 4 armaduras, 8 chapéus e 4 criaturas. Correções que saíram dessa revisão:

- quinas abertas no fio dos machados;
- pontas cegas na lança, na adaga e na espada élficas;
- sentido invertido das rotações de animação nas criaturas (o golpe do Ent ia para trás);
- peitoral élfico com pintura ruidosa.

Correções que saíram do jogo: tridente carregado apontando para fora da tela, Escudo de Concha tapando a mira e armas espelhadas dentro da moldura.

## Validador

Verifica limites de coordenada, rotações, UV dentro do atlas, face sem textura, faces coplanares, elementos soltos e densidade de texel. Resultado: nenhum erro. Saídas em `validar_*.txt` e `gerar.txt`.

Duplicatas: 64 modelos comparados, 23 deles de A01 e V2. Nenhuma geometria ou textura repetida. O par mais parecido divide 11% dos elementos (humano_escudo_guarnicao e anao_escudo_bastiao).

## Triagem interna

Autoavaliação, não aprovação humana. Mínimo exigido 85; menor nota 89, maior 95.

| Item | Silhueta /20 | Proporção /15 | Geometria /20 | Textura /20 | Identidade /15 | Técnico /10 | Total | Observação |
|---|---|---|---|---|---|---|---|---|
| `humano_espada_milicia` | 17 | 14 | 18 | 17 | 13 | 10 | **89** | Simples de propósito; guarda de ferro sem ornamento. |
| `humano_espada_cavaleiro` | 18 | 14 | 18 | 18 | 14 | 10 | **92** | Guarda azul e pomo de bronze dão leitura à distância. |
| `humano_espada_legado` | 19 | 14 | 19 | 18 | 15 | 10 | **95** | Peça-chave: lâmina larga com canal azul e guarda em asa. |
| `humano_adaga_batedor` | 17 | 14 | 18 | 17 | 13 | 10 | **89** | Curta e legível no tamanho de sprite. |
| `humano_lanca_vigia` | 18 | 14 | 18 | 17 | 14 | 10 | **91** | Flâmula lateral quebra a haste. |
| `humano_escudo_guarnicao` | 18 | 14 | 18 | 18 | 14 | 10 | **92** | Campo azul e umbo central; verso com alça. |
| `humano_machado_estandarte` | 18 | 13 | 18 | 18 | 14 | 10 | **91** | Quina do fio corrigida nesta rodada. |
| `humano_martelo_juramento` | 18 | 13 | 18 | 18 | 14 | 10 | **91** | Cabeça pesada; no limite do volume aceitável. |
| `anao_picareta_martelo_aprendiz` | 17 | 14 | 18 | 18 | 14 | 10 | **91** | Bico em ferro bruto, sem runa. |
| `anao_picareta_martelo_veio` | 18 | 14 | 18 | 18 | 15 | 10 | **93** | Braçadeiras de bronze. |
| `anao_picareta_martelo_forja` | 19 | 14 | 19 | 18 | 15 | 10 | **95** | Runa acesa e bico duplo reforçado. |
| `anao_picareta_mineiro` | 17 | 14 | 18 | 17 | 14 | 10 | **90** | Ferramenta de trabalho. |
| `anao_machado_quebra_rocha` | 17 | 14 | 17 | 17 | 14 | 10 | **89** | Lâmina de pedra lascada. |
| `anao_martelo_salao` | 18 | 13 | 18 | 18 | 15 | 10 | **92** | Runa frontal grande. |
| `anao_escudo_bastiao` | 17 | 14 | 18 | 18 | 15 | 10 | **92** | Placa retangular com moldura de bronze. |
| `elfo_arco_galho` | 17 | 14 | 17 | 17 | 14 | 10 | **89** | Galho torto com poucas folhas. |
| `elfo_arco_luar` | 18 | 14 | 18 | 18 | 14 | 10 | **92** | Prata nas pontas, curva dupla. |
| `elfo_arco_madeira_viva` | 19 | 14 | 18 | 18 | 15 | 10 | **94** | Folhas e cristal no punho. |
| `elfo_adaga_espinho` | 17 | 14 | 17 | 17 | 14 | 10 | **89** | Ponta afiada nesta rodada. |
| `elfo_espada_folha_prata` | 19 | 14 | 18 | 18 | 15 | 10 | **94** | Lâmina em folha com veio verde. |
| `elfo_lanca_alvorada` | 18 | 14 | 17 | 18 | 15 | 10 | **92** | Folha de lança afiada nesta rodada. |
| `elfo_cajado_raiz` | 19 | 14 | 18 | 18 | 15 | 10 | **94** | Raízes seguram o cristal. |
| `tritao_tridente_pescador` | 18 | 14 | 18 | 17 | 14 | 10 | **91** | Amarração de corda clara. |
| `tritao_tridente_coral` | 18 | 13 | 18 | 18 | 15 | 10 | **92** | Dentes de coral refeitos para não lembrar mão. |
| `tritao_tridente_mares` | 19 | 14 | 19 | 18 | 15 | 10 | **95** | Três farpas e pérola. |
| `tritao_lanca_baixio` | 17 | 14 | 18 | 17 | 14 | 10 | **90** | Farpa única, haste escura. |
| `tritao_espada_coral` | 18 | 14 | 18 | 18 | 15 | 10 | **93** | Farpas regulares e guarda de coral. |
| `tritao_cajado_correnteza` | 19 | 14 | 18 | 18 | 15 | 10 | **94** | Onda enrolada em torno da pérola. |
| `tritao_escudo_concha` | 19 | 13 | 18 | 18 | 15 | 10 | **93** | Grande; reduzido em primeira pessoa. |
| `humano_guarda_real` | 18 | 14 | 17 | 18 | 14 | 10 | **91** | Tabardo azul e ombreiras douradas. |
| `anao_forjador` | 18 | 14 | 17 | 18 | 15 | 10 | **92** | Chifres e runa no elmo. |
| `elfo_sentinela` | 18 | 14 | 17 | 17 | 15 | 10 | **91** | Galhada; peitoral repintado nesta rodada para reduzir ruído. |
| `tritao_mares` | 18 | 14 | 17 | 17 | 15 | 10 | **91** | Escamas discretas e barbatanas laterais. |
| `ent_guardiao` | 19 | 14 | 18 | 18 | 15 | 10 | **94** | Leitura imediata; rosto coberto por musgo. |
| `javali` | 18 | 14 | 18 | 17 | 13 | 10 | **90** | Presas claras; costas simples. |
| `rastejador_cristal` | 19 | 13 | 18 | 18 | 14 | 10 | **92** | Cristais dominam a silhueta; pequeno no jogo. |
| `caracol_musgo` | 19 | 14 | 18 | 18 | 14 | 10 | **93** | Espiral quadrada e cogumelos. |
| `agricultor` | 18 | 14 | 17 | 17 | 14 | 10 | **90** | Chapéu largo. |
| `lenhador` | 18 | 14 | 17 | 17 | 14 | 10 | **90** | Xadrez refeito para reduzir ruído. |
| `minerador` | 18 | 14 | 17 | 18 | 15 | 10 | **92** | Lamparina acesa. |
| `cacador` | 18 | 14 | 17 | 17 | 14 | 10 | **90** | Capuz e pena. |
| `ferreiro` | 18 | 14 | 17 | 18 | 14 | 10 | **91** | Óculos na testa e avental. |
| `construtor` | 17 | 14 | 17 | 17 | 14 | 10 | **89** | Colete e cinto de ferramentas. |
| `transportador` | 17 | 14 | 17 | 17 | 14 | 10 | **89** | Mochila só pintada, sem volume. |
| `cultivador_mares` | 18 | 14 | 17 | 17 | 15 | 10 | **91** | Chapéu de concha com algas. |

## Registro por item

| Item | Blockbench | Minecraft 26.3 |
|---|---|---|
| `humano_espada_milicia` | aberta na interface do Blockbench 5.2.4, girada e revisada | modelo exposto no mundo, sprite na barra, primeira pessoa, terceira pessoa, contextos de moldura e de item caído |
| `humano_espada_cavaleiro` | aberta na interface do Blockbench 5.2.4, girada e revisada | modelo exposto no mundo, sprite na barra, primeira pessoa, terceira pessoa, contextos de moldura e de item caído |
| `humano_espada_legado` | aberta na interface do Blockbench 5.2.4, girada e revisada | modelo exposto no mundo, sprite na barra, primeira pessoa, terceira pessoa, contextos de moldura e de item caído, em moldura real |
| `humano_adaga_batedor` | aberta na interface do Blockbench 5.2.4, girada e revisada | modelo exposto no mundo, sprite na barra, primeira pessoa, terceira pessoa, contextos de moldura e de item caído |
| `humano_lanca_vigia` | aberta na interface do Blockbench 5.2.4, girada e revisada | modelo exposto no mundo, sprite na barra, primeira pessoa, terceira pessoa, contextos de moldura e de item caído |
| `humano_escudo_guarnicao` | aberta na interface do Blockbench 5.2.4, girada e revisada | modelo exposto no mundo, sprite na barra, primeira pessoa, terceira pessoa, contextos de moldura e de item caído, bloqueando e em moldura real |
| `humano_machado_estandarte` | aberta na interface do Blockbench 5.2.4, girada e revisada | modelo exposto no mundo, sprite na barra, primeira pessoa, terceira pessoa, contextos de moldura e de item caído |
| `humano_martelo_juramento` | aberta na interface do Blockbench 5.2.4, girada e revisada | modelo exposto no mundo, sprite na barra, primeira pessoa, terceira pessoa, contextos de moldura e de item caído |
| `anao_picareta_martelo_aprendiz` | aberta na interface do Blockbench 5.2.4, girada e revisada | modelo exposto no mundo, sprite na barra, primeira pessoa, terceira pessoa, contextos de moldura e de item caído |
| `anao_picareta_martelo_veio` | aberta na interface do Blockbench 5.2.4, girada e revisada | modelo exposto no mundo, sprite na barra, primeira pessoa, terceira pessoa, contextos de moldura e de item caído |
| `anao_picareta_martelo_forja` | aberta na interface do Blockbench 5.2.4, girada e revisada | modelo exposto no mundo, sprite na barra, primeira pessoa, terceira pessoa, contextos de moldura e de item caído |
| `anao_picareta_mineiro` | aberta na interface do Blockbench 5.2.4, girada e revisada | modelo exposto no mundo, sprite na barra, primeira pessoa, terceira pessoa, contextos de moldura e de item caído |
| `anao_machado_quebra_rocha` | aberta na interface do Blockbench 5.2.4, girada e revisada | modelo exposto no mundo, sprite na barra, primeira pessoa, terceira pessoa, contextos de moldura e de item caído |
| `anao_martelo_salao` | aberta na interface do Blockbench 5.2.4, girada e revisada | modelo exposto no mundo, sprite na barra, primeira pessoa, terceira pessoa, contextos de moldura e de item caído |
| `anao_escudo_bastiao` | aberta na interface do Blockbench 5.2.4, girada e revisada | modelo exposto no mundo, sprite na barra, primeira pessoa, terceira pessoa, contextos de moldura e de item caído |
| `elfo_arco_galho` | aberta na interface do Blockbench 5.2.4, girada e revisada | modelo exposto no mundo, sprite na barra, primeira pessoa, terceira pessoa, contextos de moldura e de item caído, puxando |
| `elfo_arco_luar` | aberta na interface do Blockbench 5.2.4, girada e revisada | modelo exposto no mundo, sprite na barra, primeira pessoa, terceira pessoa, contextos de moldura e de item caído, puxando |
| `elfo_arco_madeira_viva` | aberta na interface do Blockbench 5.2.4, girada e revisada | modelo exposto no mundo, sprite na barra, primeira pessoa, terceira pessoa, contextos de moldura e de item caído, puxando |
| `elfo_adaga_espinho` | aberta na interface do Blockbench 5.2.4, girada e revisada | modelo exposto no mundo, sprite na barra, primeira pessoa, terceira pessoa, contextos de moldura e de item caído |
| `elfo_espada_folha_prata` | aberta na interface do Blockbench 5.2.4, girada e revisada | modelo exposto no mundo, sprite na barra, primeira pessoa, terceira pessoa, contextos de moldura e de item caído |
| `elfo_lanca_alvorada` | aberta na interface do Blockbench 5.2.4, girada e revisada | modelo exposto no mundo, sprite na barra, primeira pessoa, terceira pessoa, contextos de moldura e de item caído |
| `elfo_cajado_raiz` | aberta na interface do Blockbench 5.2.4, girada e revisada | modelo exposto no mundo, sprite na barra, primeira pessoa, terceira pessoa, contextos de moldura e de item caído |
| `tritao_tridente_pescador` | aberta na interface do Blockbench 5.2.4, girada e revisada | modelo exposto no mundo, sprite na barra, primeira pessoa, terceira pessoa, contextos de moldura e de item caído |
| `tritao_tridente_coral` | aberta na interface do Blockbench 5.2.4, girada e revisada | modelo exposto no mundo, sprite na barra, primeira pessoa, terceira pessoa, contextos de moldura e de item caído |
| `tritao_tridente_mares` | aberta na interface do Blockbench 5.2.4, girada e revisada | modelo exposto no mundo, sprite na barra, primeira pessoa, terceira pessoa, contextos de moldura e de item caído, carregando e caído no chão |
| `tritao_lanca_baixio` | aberta na interface do Blockbench 5.2.4, girada e revisada | modelo exposto no mundo, sprite na barra, primeira pessoa, terceira pessoa, contextos de moldura e de item caído |
| `tritao_espada_coral` | aberta na interface do Blockbench 5.2.4, girada e revisada | modelo exposto no mundo, sprite na barra, primeira pessoa, terceira pessoa, contextos de moldura e de item caído |
| `tritao_cajado_correnteza` | aberta na interface do Blockbench 5.2.4, girada e revisada | modelo exposto no mundo, sprite na barra, primeira pessoa, terceira pessoa, contextos de moldura e de item caído |
| `tritao_escudo_concha` | aberta na interface do Blockbench 5.2.4, girada e revisada | modelo exposto no mundo, sprite na barra, primeira pessoa, terceira pessoa, contextos de moldura e de item caído, bloqueando e em moldura real |
| `humano_guarda_real` | peças e elmo abertos na interface do Blockbench 5.2.4 e revisados | vestida por um manequim, com elmo 3D |
| `anao_forjador` | peças e elmo abertos na interface do Blockbench 5.2.4 e revisados | vestida por um manequim, com elmo 3D |
| `elfo_sentinela` | peças e elmo abertos na interface do Blockbench 5.2.4 e revisados | vestida por um manequim, com elmo 3D |
| `tritao_mares` | peças e elmo abertos na interface do Blockbench 5.2.4 e revisados | vestida por um manequim, com elmo 3D |
| `ent_guardiao` | aberta no Blockbench 5.2.4; atacar e andar reproduzidos (sentido da rotação corrigido) | ossos montados em escala real, repouso, andar, atacar |
| `javali` | aberta no Blockbench 5.2.4; atacar reproduzido | ossos montados em escala real, repouso, andar, atacar |
| `rastejador_cristal` | aberta no Blockbench 5.2.4; andar reproduzido | ossos montados em escala real, repouso, andar, atacar |
| `caracol_musgo` | aberta no Blockbench 5.2.4; recolher reproduzido | ossos montados em escala real, repouso, andar, recolher |
| `agricultor` | chapéu aberto na interface do Blockbench 5.2.4, girado e revisado | skin e chapéu em um manequim |
| `lenhador` | chapéu aberto na interface do Blockbench 5.2.4, girado e revisado | skin e chapéu em um manequim |
| `minerador` | chapéu aberto na interface do Blockbench 5.2.4, girado e revisado | skin e chapéu em um manequim |
| `cacador` | chapéu aberto na interface do Blockbench 5.2.4, girado e revisado | skin e chapéu em um manequim |
| `ferreiro` | chapéu aberto na interface do Blockbench 5.2.4, girado e revisado | skin e chapéu em um manequim |
| `construtor` | chapéu aberto na interface do Blockbench 5.2.4, girado e revisado | skin e chapéu em um manequim |
| `transportador` | chapéu aberto na interface do Blockbench 5.2.4, girado e revisado | skin e chapéu em um manequim |
| `cultivador_mares` | chapéu aberto na interface do Blockbench 5.2.4, girado e revisado | skin e chapéu em um manequim |
