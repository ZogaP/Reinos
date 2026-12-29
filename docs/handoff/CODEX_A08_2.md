# Renaissance A08.2 — candidata de estabilização

Base: main ed2393db7912fabe8c63ba852554ba226dca525b (A08.1).
Responsável: Codex / Felipe. Branch: integracao/renaissance-a08-2.
Escopo autorizado em 29/12/2026 (BRT). Claude permanece na GammaIA.

## Integração
- #79 (6413ad6): conflito no texto de ajuda e limpeza da fila de vistoria resolvido mantendo a moradia e o intervalo por nível. Reunião tritã preserva entidades, busca posições distintas no nível da vila. Fila alterna tentativas e distingue causas de bloqueio.
- #83 (4f2b0b1): ganhos no atril e bloqueio de melhorias sem efeito; não altera níveis pagos.
- #84 (59c9e1c): dia normal habilitado nesta branch.
- #85 (ab762a1): diagnóstico de abandono sem deslocamento ou sem aproximação.
- Retorno de tridente: retentativa periódica em entidades carregadas, sem fabricar cópias; preserva item e Lealdade existente, testa espaço e proprietário. Não é um recibo transacional de arremesso: chunk descarregado, void e queda abrupta continuam exigindo investigação.
- Chefe recupera identidade e contribuições PDC; entrega direta do troféu ao herói presente com espaço e queda física se não houver. Não inclui compensação retroativa em dados reais.
- Sonda tridente inclui retorno, reunião sem recriar moradores, avanço físico de obra paga, troféu físico e direto. Fixtures sintéticas, não cópia do mundo oficial.
- Packs, configuração, catálogos e schemas de dados existentes não foram modificados. A integração não reintroduz Hunts; testes históricos permanecem como regressões.

## Portões
- Verificar Reinos: Maven verify dos dois módulos, relatórios e JARs de desenvolvimento.
- Homologação em Paper: build fixada 26.3-273, sondas existentes, dia natural e atualização/rollback A08.1 → candidata → A08.1. Artefato candidata com hashes e packs conferidos byte a byte pelo script de montagem.
- Validação nesta estação: diff --check e sintaxe shell. Java 21 apenas runtime, sem javac/Maven; CI remoto é necessário.
- Não afirmar aprovação até consultar a conclusão do SHA publicado. Testar mundo real clonado e cliente antes de instalar. Não executar deploy, merge na main, remover branches ou lançar release pública.
