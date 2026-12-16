# Integração das duas frentes

## O que está guardado

- Base 0.4.1 na branch `main`: base comum, sem alterações do Claude 0.4.2 nem da aventura 0.5.0.
- Branch Claude (`claude/rotina-0.4.2`): trabalho 0.4.2 importado sobre a 0.4.1. Detalhes, arquivos tocados e testes em `docs/CLAUDE-0.4.2.md`.
- Branch Codex: checkpoint original da aventura, preservado como referência.
- Branch integração: merge do checkpoint Codex com Claude `773e5d9`, incluindo correções de união e testes da aventura. Consulte `VALIDACAO-INTEGRACAO.md` para os resultados e limites.

## Importação já concluída

As instruções abaixo são referência histórica. A 0.4.2 já foi importada e unida na integração; não reaplicar o patch sobre a versão integrada.

### Procedimento original

Na pasta de trabalho do Claude, confirme `git status` e `git branch --show-current`. Deve ser `claude/rotina-0.4.2`. Não há alterações 0.5.0 nessa branch.

Para um patch simples contra a 0.4.1:

```powershell
git apply --check 'C:\caminho\REINOS-0.4.2-claude.patch'
git apply 'C:\caminho\REINOS-0.4.2-claude.patch'
git diff --stat
```

Se o prefixo de caminhos do patch diferir, inspecione-o antes de escolher `-p`; não force a aplicação com perda de conteúdo. Para código completo, compare somente os arquivos alterados com esta base. Preserve os documentos de coordenação e o histórico Git.

Commitar com nome/e-mail já configurados pelo usuário; não inventar identidade. Enviar a branch após configurar o remoto e a autenticação.

## Pontos de união

| Área | União necessária |
| --- | --- |
| ReinosPlugin | Registrar Rotina/Eventos e também Aventura/Poderes/Armas/Materiais/FormaMorcego, sem tarefas duplicadas |
| Construtor | Manter desenterrar e detecção de terreno 0.4.2; preservar fila, procedência, plantas raciais e pagamento 0.5.0 |
| Trabalho/Vida/Corpos | Rotina por raça, poses, horários, corpos e proteção; usar áreas próprias de cultivo e coleta |
| Diplomacia | Preservar proteção de novatos, data de fundação e eventos novos |
| Comandos/Menus | Pedidos, crônica e títulos junto de missões, talentos, armas e pedidos de construção |
| Testes | Manter testes antigos, teste de rotina e acrescentar cobertura da aventura e materiais |
| pom/plugin/config | Versão única final, filtragem consistente e defaults aditivos sem apagar configurações |

A versão final deve conter as duas frentes. Uma substituição pelo JAR 0.4.2 perde a aventura; uma substituição pelo checkpoint 0.5.0 perde a rotina.

## Pendências do checkpoint Codex

- Modelos das armas adicionados ao pack: 42 modelos/definições para 14 raças e 3 tiers; elfo mantém o arco vanilla para preservar a animação. Aparência ainda exige inspeção no cliente.
- Múmia e vampiro têm arte própria no pack (cidadãos, rei, ícone) desde `claude/visual-felipe`. A skin dos JOGADORES dessas raças continua a do morto-vivo até as 16 skins de `arte/skins/` serem assinadas (ver `arte/skins/LEIA.md`).
- Geração por locais raciais (mar, cavernas, montanhas e biomas) ainda não concluída.
- Plantas raciais em código ainda não foram validadas no terreno real nem comparadas com a nova rotina.
- Cultivo subterrâneo/marinho e receitas correspondentes ainda em definição/integração.
- Regras de XP/talentos, pagamento único e migração têm cobertura JUnit. Poderes, livro, GUI, retomada de obra durante reinício e jogabilidade precisam de testes com jogadores.
- Arma goblin usa BOW com visual próprio de besta para evitar a besta carregada durante esta investigação; segue a mecânica de arco. A causa original de `set_equipment` continua não confirmada.

## Validação antes de distribuir

Compilar em Java 25 / Paper 26.3. Em servidor separado, executar as verificações disponíveis e documentar o resultado real. Testar pagamento único, pedidos incompletos, reinício, conflitos de terreno, cultivo, PvP e efeitos, troca de classe e backup/migração. Inspecionar no cliente os modelos, o livro, o morcego, os corpos e a rotina. Não usar o mundo dos amigos para esses testes invasivos.

## Fontes das instruções de colaboração

- https://learn.chatgpt.com/docs/environments/git-worktrees
- https://support.claude.com/en/articles/13345190-get-started-with-claude-cowork
- https://git-scm.com/docs/git-bundle
- https://cli.github.com/manual/gh_repo_create
