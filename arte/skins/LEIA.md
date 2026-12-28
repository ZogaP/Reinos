# Skins de múmia e vampiro

> Desde a A04, as skins do pack vêm de `arte/renaissance-integracao/a04/skins` (veja `arte/renaissance/A04/skins/README.md`).
> Os PNGs desta pasta ficam só como histórico. A parte sobre assinar as skins de jogador continua valendo.

Estes PNGs são gerados por `scripts/skins_racas.py` e já estão no pack. Os cidadãos (manequins) usam o pack
direto, então para eles nada mais precisa ser feito.

Skin de **jogador** é diferente: o Minecraft só aceita skin assinada pela Mojang.

**Jeito rápido (todas de uma vez):** crie uma chave em account.mineskin.org/keys e rode
`MINESKIN_KEY=<chave> python scripts/assinar_skins.py`. O script sobe as 128 skins de jogador do pack, espera
cada uma e grava em `src/main/resources/skins_assinadas.json`. Pode parar e continuar com `--faltando`.

**Jeito manual, uma por uma:**

1. Suba cada `reinos_<raça>_<m|f>_v0N.png` no MineSkin (mineskin.org). As `_m_` usam o modelo clássico; as `_f_`, o slim.
2. Copie o `value` e a `signature` que o MineSkin devolve.
3. Acrescente em `src/main/resources/skins_assinadas.json`, com a mesma chave do nome do arquivo:
   `"reinos_mumia_m_v01": {"value": "...", "signature": "..."}`.

O plugin passa a usar a skin própria assim que a chave existir; as que faltarem continuam caindo no morto-vivo.
As skins `reinos_rei_*` são só de cidadão e não precisam ser assinadas.

## Realce das outras raças

`scripts/realce_skins.py` deu volume (sombra por face, sombra embaixo de cabelo e cinto, cabelo em 3D) às skins
das outras 13 raças no pack. As originais ficam em `arte/skins-originais/`. Os cidadãos já usam a versão realçada.
Os jogadores continuam com a versão assinada antiga até alguém assinar as novas; para isso, use os PNGs de
`assets/reinos/textures/entity/raca/` dentro do `REINOS-pack.zip`, seguindo os mesmos passos acima.
