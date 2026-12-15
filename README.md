# REINOS — desenvolvimento compartilhado

[Acesso e instruções para o Cowork](docs/CONEXAO-GITHUB.md).

Plugin de fantasia medieval para Minecraft Java 26.3, Paper e Java 25. O mundo de produção fica fora deste repositório. Classes mudam habilidades; raças definem aparência, poderes e cultura. Atualizações devem preservar mundos e dados.

## Estado das frentes

| Branch | Base e situação |
| --- | --- |
| `main` | Código 0.4.1 reconstruído do JAR e validado na rodada anterior; referência comum |
| `claude/rotina-0.4.2` | Parte Claude 0.4.2 preservada, integrada na branch abaixo |
| `codex/aventura-0.5.0` | Missões, níveis, talentos, poderes, armas, materiais e arquitetura em desenvolvimento; não instalar |
| `integracao/0.5.0` | União das duas frentes, com rotina/eventos e aventura; validação automática em docs/VALIDACAO-INTEGRACAO.md; ainda não distribuir |

O código original 0.4.0 não foi recebido como repositório: a base foi reconstruída do plugin e corrigida. A parte Claude 0.4.2 foi unida à aventura em `integracao/0.5.0`, preservando as duas branches de origem. Não chamar a 0.5.0 de pronta apenas porque compila.

## Compilar

Com Python, Java 25 e `libraries` de um Paper 26.3 inicializado:

```powershell
python compilar.py --java 'C:\caminho\java.exe' --libraries 'C:\caminho\servidor-teste\libraries'
```

O script usa ECJ e gera bytecode Java 21 contra a API do Paper. O resultado fica em `target`. O Maven também tem declaração das dependências; o caminho de build validado foi o script.

Os testes JUnit podem ser executados com `python testar.py --java <java25> --libraries <libraries-do-Paper>`. Esse comando compila o projeto e testa regras, dados e pack; não altera um mundo de servidor.

## Trabalho conjunto

Use a pasta de trabalho correspondente à sua branch. Leia `AGENTS.md`, `CLAUDE.md` e `docs/INTEGRACAO.md`. O Git compartilha código e histórico; não compartilha automaticamente as conversas dos assistentes.

As alterações vão para a branch da frente e depois são integradas. Se dois assistentes modificarem o mesmo arquivo, a integração compara as mudanças e resolve o conflito. Não compilar enquanto outra frente escreve nos mesmos arquivos.

Não guardar aqui mundos, dados dos jogadores, tokens, Java instalado ou bibliotecas de servidor. O resource pack e as skins públicas assinadas em `src/main/resources` fazem parte do código e são versionados.
