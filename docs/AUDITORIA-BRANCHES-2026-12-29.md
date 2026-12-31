# Auditoria de branches do REINOS

Base GitHub verificada em 29/12/2026, `ed2393db7912fabe8c63ba852554ba226dca525b`. Inventário anterior à publicação deste PR. O [CSV](AUDITORIA-BRANCHES-2026-12-29.csv) registra nomes, SHAs e estado. A lista de candidatas é um manifesto de recuperação, sem implicar que tenham sido removidas.

| Grupo | Total |
| --- | ---: |
| Permanentes | 4 |
| Integradas e sem PR aberto | 46 |
| Integradas e vinculadas ao PR aberto #63 | 2 |
| Fora da ancestralidade da main, excluídas as permanentes | 18 |
| Total | 70 |

As permanentes são `main`, `dev/caio`, `dev/miguel` e `dev/felipe`. O #79 é de um fork, então sua branch não entra nessas 70. Preservar tanto a origem quanto o destino do #63 até concluir esse fluxo. A exclusão exige nova leitura do SHA e dos PRs abertos.

## Pendências por branch

A análise usa ancestralidade, equivalência de patches, assuntos, arquivos e simulação de merge. Histórico sem ancestral comum exige comparação dos trabalhos por tema. Os rótulos abaixo expressam encaminhamento, sem declarar cada patch antigo equivalente.

| Branch | Achado e encaminhamento |
| --- | --- |
| `claude/mundo` | Raiz independente com sons de criaturas, atlas e guia inicial. Sobrepõe o ReinosMundo atual. Arquivar e comparar por recurso se necessário. |
| `claude/rotina-0.4.2` | Importa a rotina de uma base antiga. O expediente, os leitos e o mundo foram evoluídos na main. Preservar como histórico. |
| `claude/validacao-jogabilidade` | Protótipo com teste de robôs, avisos e atalhos. Aproveitar cenários inéditos individualmente, sem mesclar a base antiga. |
| `codex/atualizacao-18-12` | Agrega aventura, obras, sangue, defesas e wiki em raiz independente. Conteúdo misto e sobreposto à main. Fazer seleção por tema. |
| `codex/aventura-0.5.0` | Fotografia anterior à integração 0.5.0. Progressão legada de larga sobreposição. Guardar para comparação histórica. |
| `codex/cultivos-cidadaos-progressao` | Obras persistentes, habitat, cultivos e trocas diárias. As áreas existem na main, com versões posteriores. Revisar diferenças pontuais. |
| `codex/racas-plantas-site` | Guia do site e propostas de plantas e raças. Conferir itens editoriais aproveitáveis à parte. |
| `codex/selecao-perfis-progressao` | Proposta de perfis e progressão com sistemas antigos de bússola e mundo. Manter em arquivo até comparar UX e dados. |
| `dev/codex` | Três commits de CI e colaboração com conflito na simulação. Conferir documentação útil e manter os workflows atuais. |
| `docs/racas-20` | Design histórico das 20 raças e armas. Comparar com o guia atual e recuperar só seções ausentes. |
| `feat/efeitos-poderes` | PR #44. Parte foi absorvida pelo #80 a partir de outro SHA. Restam diferenças de efeitos, som e evidências. Revisar no PR, sem aplicar tudo automaticamente. |
| `feat/miguel-r08-experiencia` | PR #86. Experiência e insígnias ainda inéditas na main e incluídas na candidata. |
| `feat/renaissance-r04-obras` | PR #82. Prévia física de obras e critérios de gameplay ainda em revisão. Pode sobrepor Huts, equipe e construtor. |
| `fix/hut-ganho-no-atril` | PR #83. Feedback de ganhos e cobrança de melhorias, com sobreposição nos menus de Huts. Revisão separada. |
| `fix/miguel-r08-diagnostico-rotas` | PR #85. Diagnóstico inédito de desvio e falta de movimento, incluído na candidata. |
| `integracao/0.5.0` | União anterior da rotina e aventura, sem ancestral comum. Referência histórica de homologação. |
| `integracao/racas-plantas-site` | Integração antiga com portas, cura, sangue e reaparecimento. A main tem versões posteriores em áreas compartilhadas. Não mesclar em bloco. |
| `test/miguel-dia-normal-main` | PR #84. Sonda do dia completo e job de CI ainda fora da main. Manter independente da R0.8. |

## Coordenação com #79

O PR de integração R0.8 preserva os arquivos de comportamento do #79 em sua própria frente. O merge descartável apontou conflitos em `Comandos.java` e `MateriaisObras.java`, já no cruzamento entre #79 e a main. A conciliação de teste manteve os comandos de moradia e reunião, a limpeza da fila de vistorias e o intervalo da R0.7. Antes de integrar qualquer um dos lados, repetir a composição para o SHA aprovado e rodar a sonda de tridente e troféu, a vistoria do Construtor e o cenário tritão.
