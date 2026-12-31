# A08: marcadores de agricultor, minerador e ferreiro

Arte pronta para os três postos que Miguel descreveu na R0.7. **Nenhuma regra de jogo aqui.** Os marcadores ficam no pack e só aparecem quando os postos existirem no código.

| Posto | Símbolo | Ofício que já existe |
| --- | --- | --- |
| Agricultor | Feixe de trigo | `FAZENDEIRO` |
| Minerador | Rocha com veio e picareta | `MINERADOR` |
| Ferreiro | Bigorna com brasa | `FERREIRO` |

Os cinco níveis seguem os marcadores da A07: madeira, cantos de ferro, flâmulas, passadeira com latão, lanternas e ouro. Trigo e bigorna já existiam como proposta e não mudaram; a picareta foi redesenhada.

## Contrato

| Uso | Identificador |
| --- | --- |
| Símbolo sobre o atril | `reinos:huts/hut_agricultor_1` a `_5`, o mesmo para `minerador` e `ferreiro` |
| Item fabricável | `minecraft:lectern` com `custom_model_data.strings[0] = reinos:marcador_agricultor`, `reinos:marcador_minerador`, `reinos:marcador_ferreiro` |
| Texto gravado no bloco | `reinos:marcador_hut` = `agricultor`, `minerador`, `ferreiro` |
| Placa de parede | `reinos:placas/placa_agricultor` e assim por diante |

`SimbolosHuts` monta o nome a partir de `Hut.Tipo`. Ao criar `AGRICULTOR`, `MINERADOR` e `FERREIRO` no enum, o símbolo aparece sem mudar a classe.

## O que falta do lado das regras

Está em `docs/RENAISSANCE-R07.md`, do #65: limites de área e equipe para agricultor e minerador, e troca real de insumo por produto antes do ferreiro.

`python scripts/marcadores_a07.py --aplicar` grava tudo. SHA-1 do pack neste PR: `f63a6980e698f743e8db27fa01dc21858a3310dc`.

Prévias em `arte/renaissance/A07/previas/postos-niveis.png` e `postos-usos.png`, renderizadas. **Não verificado:** cliente Minecraft.
