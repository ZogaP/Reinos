# REINOS — desenvolvimento compartilhado

[Acesso e instruções para o Cowork](docs/CONEXAO-GITHUB.md).

Plugin de fantasia medieval para Minecraft Java 26.3, Paper e Java 25. O mundo de produção fica fora deste repositório. Classes mudam habilidades; raças definem aparência, poderes e cultura. Atualizações devem preservar mundos e dados.

## Estado das frentes

| Branch | Base e situação |
| --- | --- |
| `main` | Código 0.4.1 reconstruído do JAR e validado na rodada anterior; referência comum |
| `claude/rotina-0.4.2` | Parte da mesma 0.4.1; aguardando importar o código/patch 0.4.2 que está com o Cowork |
| `codex/aventura-0.5.0` | Missões, níveis, talentos, poderes, armas, materiais e arquitetura em desenvolvimento; não instalar |
| `integracao/0.5.0` | Ponto de integração, inicialmente igual à branch do Codex; ainda sem a 0.4.2 |

O código original 0.4.0 não foi recebido como repositório: a base foi reconstruída do plugin e corrigida. O relatório da parte Claude foi recebido, mas os arquivos 0.4.2 ainda precisam ser importados. Não chamar a 0.5.0 de pronta apenas porque compila.

## Compilar

Com Python, Java 25 e `libraries` de um Paper 26.3 inicializado:

```powershell
python compilar.py --java 'C:\caminho\java.exe' --libraries 'C:\caminho\servidor-teste\libraries'
```

O script usa ECJ e gera bytecode Java 21 contra a API do Paper. O resultado fica em `target`. O Maven também tem declaração das dependências; o caminho de build validado foi o script.

## Trabalho conjunto

Use a pasta de trabalho correspondente à sua branch. Leia `AGENTS.md`, `CLAUDE.md` e `docs/INTEGRACAO.md`. O Git compartilha código e histórico; não compartilha automaticamente as conversas dos assistentes.

As alterações vão para a branch da frente e depois são integradas. Se dois assistentes modificarem o mesmo arquivo, a integração compara as mudanças e resolve o conflito. Não compilar enquanto outra frente escreve nos mesmos arquivos.

Não guardar aqui mundos, dados dos jogadores, tokens, Java instalado ou bibliotecas de servidor. O resource pack e as skins públicas assinadas em `src/main/resources` fazem parte do código e são versionados.

## Prévia e variações da base (frente Codex)

`/reino fundar <nome>` abre uma prévia no terreno antes de fundar e construir.
Novas aldeias usam arquitetura própria da raça e uma semente salva por assentamento.
Os botões no chat alternam três projetos com distribuições, proporções e detalhes
diferentes dentro da mesma cultura. Confirme ou cancele antes de iniciar a obra.
Aldeias antigas mantêm seus modelos, sem migração automática. Para um reino existente, use `/reino construir` perto do centro.
A escolha e o contexto do bioma ficam salvos para as ampliações. Taverna, torre de vigia
e santuário entram nos níveis 3, 4 e 5, com formatos próprios. Consulte [uso, validação e limitações](docs/PREVIA-BASE.md).

Teste de geometria sem servidor e sem gerar o JAR do plugin: `python3 testar-plantas.py`
(com JDK 21 ou superior). A compilação completa foi validada com Java 25 e a API
Paper declarada no Maven. A inspeção no cliente real e a integração 0.4.2/0.5.0
continuam necessárias antes de liberar a funcionalidade.

### Arquitetura das referências (gerador v2)

Novas fundações usam plantas refeitas: acampamento, vila, cidade, fortaleza e reino.
Casas têm beirais, fachadas enquadradas, alpendres, janelas e mobília; cidades ganham
oficina/taverna e os níveis maiores acrescentam salão principal, torres e defesas.
Terraços anões, plataformas élficas, palafitas goblins e pavilhões atlantes usam
composição própria. O campo `versaoProjeto` conserva o gerador de bases já salvas.
A aproximação às referências ainda exige revisão visual no Minecraft e adaptação
validada ao relevo real; as imagens de referência não são capturas do servidor.

### Revisão de composição v3

Novas bases selecionam `PlantaComposta`; os geradores anteriores ficam preservados
para saves existentes. Há entradas orientadas para o núcleo, variação de largura e
anexos, coberturas gnômicas plantadas, nervuras anãs, varandas e colunatas atlantes.
A prévia usa o mesmo plano de fundações e preservação da obra e solicita nova
confirmação quando esse plano muda. O encaixe completo em relevo/cavernas e a
validação no Minecraft ainda estão pendentes. Vistas técnicas reproduzíveis e limites
estão em [PREVIA-BASE.md](docs/PREVIA-BASE.md#revisão-v3-composição-e-plano-de-obra-compartilhado).

### Composição humana v4

Novas bases humanas usam `PlantaHumana`: praça aberta, térreas/sobrados, anexos,
oficina aberta, taverna em L, moinho e castelo separado da vila, com torres e muralha
poligonal. As outras raças permanecem na v3; saves construídos não migram. Para as
vistas técnicas dos cinco estágios, use `scripts/renderizar-plantas.py --humanos-v4`
após a compilação. A adaptação ao terreno e a inspeção real no Minecraft continuam
pendentes; não interpretar essas vistas como capturas do jogo.
