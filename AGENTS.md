# Trabalho no REINOS

Este arquivo se aplica em todo o repositório. O [GitHub](https://github.com/ZogaP/Reinos) é a referência compartilhada. Comece pelo [contexto](docs/PROJECT_CONTEXT.md), pelo [estado atual](docs/STATUS.md) e pelo [roadmap](docs/ROADMAP.md). [README.md](README.md) descreve a entrada do projeto. [INTEGRAÇÃO](docs/INTEGRACAO.md) registra a integração histórica 0.4.2/0.5.0.

## Antes de criar uma branch

1. Leia este arquivo, o roadmap e os handoffs de [Felipe](docs/handoff/FELIPE.md), [Miguel](docs/handoff/MIGUEL.md) e [Caio](docs/handoff/CAIO.md).
2. Atualize as referências do remoto e consulte [Issues](https://github.com/ZogaP/Reinos/issues) e [PRs abertos](https://github.com/ZogaP/Reinos/pulls). Confira os arquivos em alteração e as diferenças nas branches das frentes que possam trabalhar nos mesmos serviços.
3. Confirme responsável, escopo, branch de destino e SHA inteiro do commit-base. Se houver sobreposição, combine a divisão antes de editar. O GitHub mostra o trabalho publicado. Mudanças ainda locais precisam ser comunicadas pelo responsável.
4. Trabalhe em branch própria, como `fix/miguel-navegacao-cupulas`, `feat/miguel-tritao-agricultura` ou `docs/miguel-protocolo-v1`. Use uma árvore de trabalho isolada quando preciso. Preserve alterações locais alheias e commits existentes.
5. Abra PR para a base definida e inclua o teste executado e as pendências. Preserve o trabalho dos demais durante conflitos. Use commits descritivos e pushes de avanço normal.

`main` é a linha compartilhada. `dev/felipe`, `dev/miguel`, `dev/caio`, `dev/codex` e `dev/claude` pertencem às respectivas frentes. As etapas históricas de `codex/aventura-0.5.0`, `claude/rotina-0.4.2`, `integracao/0.5.0` e outras linhas antigas estão preservadas em `arquivo/historico-2026-12-29` (README com SHAs; pais Git reais). Não mescle o arquivo histórico na `main`; recupere os SHAs individualmente quando necessário. Confira a base de cada PR antes de integrar.

## Transferência de Felipe para Miguel

Obtenha autorização explícita do usuário. Leia o [handoff de Felipe](docs/handoff/FELIPE.md), consulte commits recentes de `dev/felipe`, compare o trabalho ainda fora da base e identifique a próxima tarefa disponível. Registre a transferência, o escopo e o SHA-base no handoff de Miguel e no PR. Use uma branch própria. Preserve o PR e os commits do Felipe. Force push é proibido.

## Código e testes

- Compare com atenção `ReinosPlugin`, `Comandos`, `Construtor`, `Vida`, `Trabalho`, `Corpos`, `config.yml` e `plugin.yml` ao integrar frentes. Preserve comportamento, dados e mundos. Faça backup verificável antes de migrações.
- Classes mudam habilidades. Armas raciais são tradicionais e opcionais. Progressão preserva recuperação de quem joga pouco. Use o [design de jogo](docs/GAME_DESIGN.md) ao alterar rotinas e habitats.
- Use os fluxos de [validação](docs/TESTING.md). Diferencie compilação, testes automáticos, CI e observação no cliente. Registre o resultado real do SHA testado. Comandos administrativos que alteram o mundo só podem rodar em servidor descartável.
- Backups, mundos, dados de jogadores, configuração privada, credenciais e JARs do servidor ficam fora do Git. Builds locais servem para validação. Empacotamento para distribuição e instalação em produção exigem autorização distinta. O PR não implanta nada.

## Fechamento da sessão

Atualize o handoff da sua frente e inclua horário com fuso, responsável, branch, SHA-base, último SHA de trabalho, Issue e PR, objetivo, arquivos, entregas, testes, CI do SHA consultado, problemas conhecidos, decisões e próximo passo reproduzível. Se faltar Issue, PR ou CI, registre a situação real. O SHA de um commit que edita o próprio handoff pode ser consultado no histórico do arquivo. Use o último SHA de trabalho verificável dentro do documento.
