# Criaturas A03

`python gerar.py gerar` escreve modelos, texturas, fontes `.bbmodel` e manifestos; `python gerar.py folha saida.png` desenha parada, andando e atacando; `python gerar.py pacote` copia para `../resource-pack` e grava `ossos.json`.

| Criatura | Situação no catálogo | Entrega |
|---|---|---|
| cervo_astral, lobo_gigante, duende_ladrao, vagalume_arcano, rei_lich | existem, com modelo único sem ossos | modelo articulado; os papéis de osso já existem em `Esqueleto.java` |
| mimic, mimic_acordado | existem como dois modelos fixos trocados pelo plugin | dois modelos fixos novos, mesmo contrato |
| raia_lunar, caranguejo_coral | **não existem** | arte preparada; ativar exige entrada no catálogo com atributos e nascimento, decisão de gameplay |

O mimic não recebeu ossos de propósito: `acordarMimic` cria um segundo modelo fixo, e um esqueleto ficaria sobreposto a ele.

A prévia repete as fórmulas de `Esqueleto.java`; as poses de asa e nadadeira foram acrescentadas aqui sem alterar a A02.
