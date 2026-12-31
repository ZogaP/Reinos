# Consolidação da main — 29/12/2026 (BRT)

Responsável: Felipe/Codex. Escopo autorizado: consolidar branches e limpar referências sem perda de histórico; não instalar no servidor.

Base: `ed2393db7912fabe8c63ba852554ba226dca525b`. Branch própria: `integracao/consolidacao-main-2026-12-29`.

## Composição candidata
- #44 — `57b2bdc8e7f2a4192adad689c27aefdc0d78dc87` — Efeitos e sons dos poderes: todas as raças e classes
- #87 — `c6397db26e3e15843717556af9910491bfd8ab57` — R0.8 — Integração de rotas, experiência e posto agrícola
- #88 — `472aa84fb262afcfc7f4035807b3e3a20a3f9804` — Renaissance A08.2 — estabilização e candidata

A árvore contém a união dos diffs de #44, #87 e #88 em relação à mesma main. Os quatro arquivos com blobs diferentes (MenuHuts, ResumoHuts, Trabalho e rodar-sonda) foram reconciliados por git merge-file de três vias, sem marcadores de conflito, revisando as diferenças relativas a #88 e preservando a experiência, posto agrícola, proteção contra melhoria sem ganho e as sondas. As demais alterações foram copiadas como blobs Git existentes, sem substituir arquivos alheios. Os três SHAs são pais reais do commit de integração. A CI acrescenta a sonda experiencia-oficio e habilita o dia-normal desta branch. `bash -n` passou no runner combinado; não há compilação local Java 25/Maven nesta estação. CI da árvore combinada é obrigatória antes do merge.

#82 (prévia física de obras) diverge em 8 commits e está 153 commits atrás da base, sobrepõe Huts e Construtor; não foi incluído nesta composição. Seus dados e branch permanecem. #63 encerrado administrativamente porque as duas pontas já pertencem à ancestralidade da main. As 11 linhas históricas independentes foram preservadas com pais Git reais em `arquivo/historico-2026-12-29`, SHA `80de37c79d01c3b8903fca0b64e06a5a758cacd7`; ver manifesto do arquivo. Não mesclar o arquivo histórico na main. Dev/codex preservado enquanto os seus sete commits exclusivos não forem conciliados.

Pendências: observar CI no SHA de integração, comparar PRs de origem com a árvore candidata antes de encerrar, validar #82 separadamente; nenhum deploy. Não afirmar aprovação do SHA combinado antes da conclusão dos checks.
