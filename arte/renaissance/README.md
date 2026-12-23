# REINOS Renaissance Asset Studio A01

Coleção piloto original. Arquivos existentes do jogo permanecem intactos.

Execute `python tools/build.py` para gerar fontes Blockbench, modelos JSON, texturas PNG e previews. Execute `python tools/build.py --check` para validar a saída.

## Convenções

- Identificadores: `reinos:<categoria>/<nome>`, ASCII minúsculo e underscore.
- Eixos Blockbench/Minecraft: X leste, Y cima, Z sul; frente em Z negativo.
- Unidade: bloco = 16 unidades. A base dos marcadores ocupa 16³; seus emblemas chegam a 23 unidades. Itens e personagens chegam a 35 e 32 unidades, respectivamente. O ajuste de escala em mão e GUI ainda depende de observação no cliente.
- Texturas: atlas 64×64, pixels RGBA, filtro nearest, sem suavização. Cada cor ocupa uma célula de 16×16. O export vanilla converte UVs para a faixa 0–16; o Blockbench guarda UVs em pixels do atlas.
- Fontes `.bbmodel` e exports JSON são gerados do mesmo catálogo. Para ajustes finos, edite `tools/build.py` e regenere; alterações manuais em arquivos gerados serão substituídas.
- Os modelos de cidadãos, criatura e armadura são estudos visuais. Paper só distribui resource packs; renderização articulada requer entidade vanilla/Display com montagem, lógica de poses e sincronização no plugin. Nenhuma animação ou montagem de entidade foi integrada.
- Os JSONs são modelos vanilla de item com geometria cúbica. A biblioteca não altera os ZIPs atuais nem registra os itens no plugin. A associação a item components e respectivos displays precisa de validação no cliente 26.3 antes da integração.

## Auditoria de entrada e ferramentas

- Base: `ea9ceef2a569670768e919d5cb28bea1fce7d811` (`origin/main`). A branch das huts não possui diff em `arte/renaissance`.
- O repositório mantém skins em `arte/skins` e `arte/skins-originais` e dois packs versionados: `src/main/resources/REINOS-pack.zip` e `mundo/src/main/resources/mundo-pack.zip`. O pack principal tem 1.593 entradas, 275 caminhos de modelos de item e `min_format`/`max_format` 97. Nada nesta entrega modifica esses arquivos.
- Ferramentas observadas: Blockbench 5.2.4, Python 3.14.10, Node.js 26.13.1 e Git 2.56.0. O gerador usa apenas a biblioteca padrão do Python.
- `python tools/build.py --check` verifica IDs, existência de arquivos, geometria de cubos e referências de textura. A abertura efetiva no Blockbench e a visualização no cliente 26.3 continuam pendentes de revisão visual.

## Referências

As seis imagens fornecidas pelo usuário guiam a direção visual: bloco de ofício, armas, mochila, equipamentos, cidadãos e oficinas. Autoria e licença dos modelos mostrados não foram verificadas; nenhum deles foi copiado ou incluído. Todos os modelos e atlas desta pasta são criações originais para REINOS.
