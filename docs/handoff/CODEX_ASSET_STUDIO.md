# Handoff — REINOS Renaissance Asset Studio A01

- Horário: 23/12/2026, 18h11 BRT (UTC−03). Responsável: Codex, arte e pipeline 3D.
- Branch: `feat/renaissance-assets`. Base: `ea9ceef2a569670768e919d5cb28bea1fce7d811` (`origin/main`). Último SHA de trabalho verificável: `027087e72687ec5a326e5303a5518a191070c2d3`.
- Issue: nenhuma Issue aberta encontrada. PR: [#14](https://github.com/ZogaP/Reinos/pull/14), em rascunho, base `main`. Branch de huts: `feat/renaissance-huts`, PR #12; sem arquivos alterados em `arte/renaissance`.
- Objetivo: coleção piloto A01 com 5 marcadores de huts, 3 armas, 2 ferramentas, 2 cidadãos, 1 criatura, 1 conjunto de armadura e 4 objetos/acessórios de oficina (18 assets).
- Arquivos: `arte/renaissance/README.md`, `manifest.json`, `tools/build.py`, 18 fontes `.bbmodel`, 18 modelos JSON, 18 texturas PNG, 18 previews PNG e prancha PNG. Nenhum código de huts ou ZIP de resource pack alterado.
- Entrega: produção original a partir da direção visual fornecida. Referências de terceiros não foram importadas porque a autoria/licença não está estabelecida. Manifesto registra a origem de cada asset.
- Testes: `python arte/renaissance/tools/build.py` e `--check` passaram para 18 IDs únicos, geometria cúbica, arquivos e texturas. Inspeção visual da prancha realizada. Pack atual auditado: 1.593 entradas e formato 97. Compatibilidade por integração e observação no cliente ainda não testada.
- CI: nenhuma execução consultada para o SHA acima. A branch não altera Java. Blockbench 5.2.4 localizado, mas os arquivos `.bbmodel` ainda não foram abertos manualmente nele.
- Problemas conhecidos: modelos de cidadãos/criatura/armadura são estudos visuais sem montagem de entidade ou animação no Paper. Escalas de item/GUI, legibilidade dos emblemas e validade visual de atlas UV no cliente aguardam avaliação. O gerador substitui os arquivos gerados a cada execução.
- Próximo passo: revisar a prancha e os fontes no Blockbench; após aprovação visual, testar uma cópia isolada do pack no cliente 26.3 e integrar os mapeamentos de item/Display sem tocar a lógica das huts.
