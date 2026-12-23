# Trabalho conjunto no REINOS

O repositório principal é `ZogaP/Reinos`.

- `main`: linha principal compartilhada.
- `dev/caio`: frente do Caio.
- `dev/miguel`: frente do Miguel.
- `dev/felipe`: frente do Felipe. Agentes trabalham na branch da pessoa que os orienta.

As branches `dev/codex` e `dev/claude` foram criadas por engano e são históricas. O trabalho de áreas foi copiado para `dev/felipe`.

As três branches foram criadas a partir de `main` em `f31c25fb63cf223db2973913d12b35c47bc25dea`. Cada frente pode fazer commits e propor pull requests para `main`. Antes de integrar, comparar arquivos compartilhados, executar os testes pertinentes e preservar alterações de outras frentes.

O fork `lipefp/Reinos` contém trabalho anterior, incluindo refatoração e testes. O comparador do GitHub informou que sua branch `dev` não possui ancestral comum com a `main` principal. Portar mudanças por arquivos ou commits depois de comparar conteúdo e histórico, evitando substituir o projeto inteiro. A branch `dev` do fork e as branches antigas permanecem disponíveis.

Não colocar mundos, dados de jogadores ou credenciais no Git. Antes de uma atualização de servidor, validar build, plugins e dados em ambiente apropriado e manter backup recuperável. Um teste automático bem-sucedido não comprova o funcionamento visual no cliente.
