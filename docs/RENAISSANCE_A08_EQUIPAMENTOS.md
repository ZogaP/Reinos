# A08: equipamentos de ofício

Oito objetos de mão e três camadas de roupa para transportador e ofícios futuros. Estão no pack, prontos para o código pedir. **Hoje nenhum cidadão os usa.**

| Ofício | Na mão | No corpo |
| --- | --- | --- |
| Transportador | Caixa de carga ou saco de grãos | Mochila vazia ou carregada |
| Pescador | Vara na direita, samburá na esquerda | |
| Construtor | Colher de pedreiro | Cinto de obra |
| Armazenista | Prancheta na esquerda | |
| Cozinheiro | Concha | |
| Pastor | Cajado | |

![Equipamentos](../arte/renaissance/A08/equipamentos/previa.png)
_Renderização, não é captura do Minecraft._

Roupas e chapéus já existem: transportador e construtor na A02, armazenista na A03, pescador na A07. Cozinheiro e pastor ainda não têm roupa.

## Contrato

| Tipo | Identificador | Como aplicar |
| --- | --- | --- |
| Objeto | `reinos:oficios/caixa_carga`, `saco_carga`, `vara_pesca`, `sambura`, `trolha`, `prancheta`, `concha`, `cajado_pastor` | `ITEM_MODEL` de um item comum na mão do corpo |
| Camada | `reinos:mochila_vazia`, `mochila_cheia`, `cinto_obra` | `EQUIPPABLE` com `assetId`, no peito, como a farda da guarda |
| Experiência | `reinos:insignia_aprendiz`, `insignia_oficial`, `insignia_mestre` | O mesmo do anterior |

`Corpos.vestir` já faz os dois para a guarda. Não entra entidade nova por cidadão.

**Limite:** o corpo tem um só lugar no peito. Mochila e sinal de experiência não aparecem juntos. Sugestão: mochila enquanto carrega, sinal no resto do tempo.

**Sem o pack:** use um item parecido como base do objeto (baú, vara de pescar, livro). O `ITEM_MODEL` só deve ser aplicado quando `servidorPack.renaissance()` for verdadeiro, como nas roupas.

`python scripts/equipamentos_a08.py --aplicar` acrescenta 36 arquivos ao pack do Reinos.
