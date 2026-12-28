# REINOS Renaissance A03

Expansão da A02 para as 20 raças: equipamentos, criaturas, móveis, cidadãos e construções. Lista completa em [CATALOGO.md](CATALOGO.md).

| Pasta | Conteúdo | No jogo |
| --- | --- | --- |
| [equipamentos](equipamentos/README.md) | 48 armas e 16 escudos das raças restantes, escudo élfico, chapéus de ofício e capacete da guarda | integrado |
| [cidadaos](cidadaos/README.md) | roupas de coletor e mercador, farda da guarda e da guarda de elite | integrado |
| [criaturas](criaturas/README.md) | cinco com ossos e o mimic; raia e caranguejo só como arte | seis integradas |
| [decoracao](decoracao/README.md) | 27 móveis, 22 raciais | integrado |
| [construcoes](construcoes/README.md) | dez construções em cinco níveis, `.nbt` e `.litematic` | arquivos prontos; o plugin ainda não os carrega |
| [estudio](estudio/README.md) | interface local para ver, editar, versionar e validar modelos | ferramenta |

A integração ao plugin fica no ramo `feat/renaissance-a03-integracao`.

## No Minecraft 26.3

Fotos do cliente, com o pacote baixado do servidor de teste.

![Construções](galeria/jogo-construcoes.jpg)
![Criaturas](galeria/jogo-criaturas.jpg)
![Cidadãos e guardas](galeria/jogo-cidadaos-e-guardas.jpg)
![Armas e escudos](galeria/jogo-armas-e-escudos.jpg)
![Móveis](galeria/jogo-moveis.jpg)

Criaturas invocadas pelo comando do plugin e paradas para a foto. Cidadãos, guardas, armas e móveis foram montados por comando com os mesmos modelos que o plugin usa.

## Prévias do gerador

[Construções por nível](galeria/previa-construcoes.jpg) · [Interiores](galeria/previa-interiores.jpg) · [Criaturas em movimento](galeria/previa-criaturas.jpg) · [Móveis](galeria/previa-moveis.jpg) · [Cidadãos](galeria/previa-cidadaos.jpg)

## Conferido

- Geradores: nenhum erro nos 156 itens (limites do Minecraft, peças soltas, UV; nas construções, também caminho a pé e luz).
- Construções no servidor Paper 26.3: 83.441 blocos comparados um a um nas 50 estruturas, sem diferença.
- Blockbench 5.2.4: dez fontes abertas (seis equipamentos, duas criaturas, dois móveis), com grupos e texturas corretos.

## Não conferido

- `.litematic` no mod Litematica: o arquivo segue o formato 6, mas não foi aberto no mod.
- As demais fontes `.bbmodel` só passaram pela validação automática.
- Aprovação artística de Felipe e Bila.
