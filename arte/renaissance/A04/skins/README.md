# Skins das raças A04

Situação em 28/12/2026: as 20 raças estão refeitas. São 236 skins, com os mesmos nomes de antes: homem e mulher, v01 a v04, anciãos, reis, feras do licantropo e personagens especiais. O Felipe aprovou o estilo em draconiano, orc e fada; as outras 17 seguem a mesma linha. Em 28/12/2026 todas foram vistas dentro do Minecraft 26.3, num servidor de teste local (`folhas/jogo/`).

| Arquivo | Para quê |
| --- | --- |
| `racas1.py` a `racas4.py` | desenho de cada face em texto e as cores de v01 a v04 |
| `racas5.py` | anciãos, reis e especiais, feitos sobre o desenho da própria raça |
| `atelier.py` | transforma os desenhos em skin 64x64, clássica (`_m_`, reis e especiais) ou slim (`_f_`) |
| `gerar_skins.py` | grava os PNGs em `arte/renaissance-integracao/a04/skins` e recusa buraco na camada de base ou transparência parcial |
| `visor.py`, `prova.py`, `folha_*.py` | folhas de conferência com armas, escudos, roupas e fardas do pack |

Para mudar uma skin: edite o desenho, rode `gerar_skins.py`, depois `scripts/aplicar_renaissance.py` e `scripts/aplicar_renaissance.py --conferir`. O segundo passo também refaz as roupas de ofício e os ícones das raças no menu, e para se algum nome sobrar ou faltar.

Folhas: [antes e depois](folhas/antes_depois.jpg) · [reis](folhas/reis.jpg) · [especiais](folhas/especiais.jpg) · [variações e anciãos](folhas/variacoes.jpg) · [roupas de ofício](folhas/roupas.jpg) · [armas, escudos e fardas](folhas/equipamento.jpg) · [as 20 raças antes da A04](folhas/atual.jpg)

## O que estava fraco antes

Problema comum: 13 raças usam o mesmo molde de corpo com a cor trocada, sombreado por ruído, sem material reconhecível nem ligação com as armas da A03.

| Raça | Ponto fraco |
| --- | --- |
| Humano | camisa e calça lisas; perfil e costas vazios |
| Anão | barba se mistura à túnica; avental some no marrom |
| Gnomo | gorro é uma faixa reta; mulher com avental que parece mancha |
| Elfo | cabelo claro quase da cor da pele; parece idoso |
| Elfo sombrio | roupa escura sem leitura; olhos são o único detalhe |
| Goblin | remendos viram ruído; não se distingue do orc |
| Orc | presas parecem lágrimas; moicano é um risco; sem músculo nem couro |
| Meio-gigante | parece um humano; gola de pele quase invisível |
| Draconiano | cabeça lisa sem focinho nem chifre; camisa bege comum |
| Morto-vivo | podridão vira ruído; parece humano cinza |
| Tritão | barbatana e guelra não aparecem; camisa bege igual à do draconiano |
| Licantropo | nada indica o lobo na forma humana; parece camponês |
| Fada | asas são manchas no meio das costas; bota marrom pesada; rosto apagado |
| Múmia | faixas uniformes; corpo inteiro com o mesmo peso |
| Vampiro | quase tudo preto; mulher sem leitura de costas |
| Saci | skin de 128 px, fora da escala das outras; homem, mulher e variações iguais |
| Anansi | listras confusas; as 11 skins são o mesmo arquivo |
| Kitsune | máscara e cauda pouco legíveis; as 11 skins são o mesmo arquivo |
| Valhalla | elmo e cabelo se confundem; as 11 skins são o mesmo arquivo |
| Arbóreo | rosto some na casca; as 11 skins são o mesmo arquivo |

## Limites conhecidos

- O Elmo da Guarda Real deixa passar o que estiver na segunda camada da cabeça. O plugin só o põe em guardas humanos, por isso as skins do humano não têm volume ali.
- Roupas de ofício que cobrem as costas escondem as asas da fada, a teia do anansi e as caudas do kitsune.
- O saci tem uma perna só, inclusive com roupa de ofício. A farda da guarda é armadura do jogo e continua mostrando as duas pernas.
- Os jogadores continuam com as skins assinadas antigas até alguém assinar as novas no MineSkin (veja `arte/skins/LEIA.md`). Os cidadãos usam o pack direto.
- O acessório racial do jogador anão é uma barba marrom, igual para homem e mulher. Ele cobre a barba da skin e não acompanha a cor do cabelo. É um item da A02, os cidadãos não o usam.
- As folhas de `folhas/` são prévias do renderizador da A02; as de `folhas/jogo/` são capturas do jogo.

## Conferência no jogo

Servidor Paper e cliente 26.3 locais, com o `REINOS-pack.zip` desta branch. Os manequins usaram o mesmo perfil de textura que o plugin monta em `Corpos.java`, mas foram criados por comando, sem o plugin.

- 236 skins, de frente e de costas, com os reis usando a coroa.
- 280 combinações de roupa de ofício (20 raças, homem e mulher, 7 ofícios).
- 40 com arma e escudo da raça e 40 com farda: guarda nos homens, guarda de elite nas mulheres.
- As v01 também agachadas.

Nada precisou de correção. Não foi visto: cidadão andando ou atacando, e o plugin trocando as roupas sozinho.
