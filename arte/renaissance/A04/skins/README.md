# Skins das raças A04

Situação em 28/12/2026: draconiano, orc e fada desenhados e **aguardando a aprovação do Felipe**. As outras 17 raças ainda não começaram. Nada disto está no pack.

| Arquivo | Para quê |
| --- | --- |
| `racas1.py` | desenho de cada face em texto e as cores de v01 a v04 |
| `atelier.py` | transforma os desenhos em skin 64x64, clássica (`_m_`) ou slim (`_f_`) |
| `gerar_skins.py` | grava os PNGs com os mesmos nomes de hoje e recusa buraco na camada de base ou transparência parcial |
| `visor.py`, `folha_atual.py`, `folha_provas.py` | folhas de conferência com armas, escudos, roupas e fardas do pack |

Folhas: [as 20 raças hoje](folhas/atual.jpg) · [antes e depois](folhas/antes_depois.jpg) · [variações](folhas/variacoes.jpg) · [encaixe](folhas/encaixe.jpg)

## O que está fraco hoje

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

- O Elmo da Guarda Real deixa passar o que estiver na segunda camada da cabeça. Já acontecia com as skins antigas. O plugin só o põe em guardas humanos, então as skins do humano não devem ter volume ali.
- Roupas de ofício que cobrem as costas escondem as asas da fada.
- As prévias usam o renderizador da A02. Ainda não foram vistas dentro do Minecraft.
