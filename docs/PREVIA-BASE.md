# Escolha e prévia da base

Implementação na frente Codex; não é um JAR final nem a integração 0.5.0 concluída.

## Uso

- Complete a origem. No terreno desejado, use `/reino fundar <nome>`. O bloco sob seus pés fixa o piso da base; caminhar para observá-la não move esse centro.
- Veja a base no próprio terreno e clique em **Anterior** / **Próxima** no chat. Novas aldeias têm três projetos procedurais da cultura da sua raça. Eles mudam a distribuição das casas e do cultivo, proporções, alturas, silhuetas, coberturas e detalhes. A semente é gerada ao abrir a escolha e salva ao confirmar; os mesmos dados alimentam a prévia e a obra. Aldeias já construídas sem semente conservam as alternativas antigas Tradicional, Pavilhões e Terraços.
- Clique em **Confirmar construção** para fundar e iniciar a obra, ou **Cancelar** para desistir sem fundar/construir. Também há `/reino base anterior|proxima|confirmar|cancelar` e autocompletar.
- Quem já fundou pode abrir a prévia com `/reino construir`, perto do centro do reino. Só o soberano confirma. Depois da primeira obra, a variação fica fixa para preservar construções e ampliações.

A prévia é feita com blocos enviados apenas ao cliente do jogador. Não altera o mundo, não reserva território e não cobra recursos. Não exige outro plugin. Expira em dois minutos; afastamento superior a 64 blocos, teleporte, morte, saída ou mudança do reino encerram a sessão. Os envios e a restauração ocorrem em lotes de até 512 blocos por jogador por tick, com até oito vistas simultâneas. Ao cancelar, os blocos reais são consultados novamente, preservando mudanças feitas por outras pessoas durante a escolha.

A prévia mostra o projeto arquitetônico. A obra avalia o terreno, acrescenta fundações e preserva áreas ocupadas conforme o Construtor; essas adaptações podem diferir da imagem do projeto. A prévia só abre em chunks carregados e dentro da altura válida do mundo. Durante a visualização, interação/edição de blocos projetados é bloqueada para o observador. Outros jogadores continuam vendo o mundo real.

`variacaoBase` e `sementeBase` são salvos em `dados.yml`. Ausência de semente conserva exatamente o gerador anterior; a atualização não redesenha bases existentes. Só uma base ainda não construída recebe a nova geração ao confirmar a prévia. Dentro de um projeto novo, as casas, camas e cultivo mantêm suas posições ao ampliar. Os moradores localizam camas, cultivos e oficinas no mundo, e a pedreira conserva sua referência anterior.

Novos reinos NPC também recebem sementes. A escolha do local apropriado por bioma continua pendente: especialmente, o construtor recusa um novo projeto de Tritões que não caiba totalmente sob a água, em vez de construí-lo em terra. As novas plantas atlantes usam cúpulas, prismarina, iluminação marinha e canteiro de algas, sem trigo terrestre. O cultivo funcional e a rotina submersa ainda precisam da integração e de teste no servidor. A coleta de madeira passa a respeitar os blocos registrados nas obras, além dos troncos colocados por jogadores.

## Famílias arquitetônicas

| Raça | Identidade compartilhada |
| --- | --- |
| Humanos | Enxaimel, madeira e fachadas claras |
| Anões | Bastiões baixos de pedra, coberturas pesadas e cobre |
| Gnomos | Moradas arredondadas, tijolos e cúpulas de cobre oxidado |
| Elfos | Pavilhões arredondados, madeira clara e coberturas verdes altas |
| Elfos sombrios | Agulhas de obsidiana, ardósia e ametista |
| Goblins | Oficinas de barro e cobre, coberturas assimétricas |
| Orcs | Fortins de madeira escura, pedra negra e ameias |
| Meio-gigantes | Salões altos, vãos amplos e pilares robustos |
| Draconianos | Arenito vermelho e templos em patamares |
| Mortos-vivos | Criptas alongadas, basalto e coberturas abobadadas |
| Tritões | Cúpulas atlantes totalmente submersas, vidro azul e prismarina |
| Licantropos | Cabanas de caça, troncos de pinheiro e telhados inclinados |
| Fadas | Moradas arredondadas, musgo e coberturas de pétalas |

A identidade não é só uma troca de cor. Cada raça seleciona uma família geométrica; cada aldeia combina posições, proporções, alturas e acabamentos por semente. As três alternativas usam a mesma cultura. A amostra automática verifica 32 sementes por raça sem plantas repetidas; isso não é uma garantia matemática de ausência de colisões em todo mundo possível.

## Verificação automática

Com Python e JDK 21 ou superior (o plugin completo exige JDK 25):

```sh
python3 testar-plantas.py --java /workspace/.reinos-tools/jdk-25+36/bin/java --javac /workspace/.reinos-tools/jdk-25+36/bin/javac
```

O runner baixa JUnit 1.11.3 do Maven Central e verifica SHA-512. Compila as classes reais de geometria, sem mocks do Paper, sem gerar JAR do plugin. Os quatorze testes cobrem as 13 raças e cinco níveis, incluindo 32 sementes por raça e três alternativas: determinismo, três variações distintas, limites territoriais, coordenadas únicas, camas e postos preservados, fallback de persistência e comparação SHA-256 com as plantas tradicionais da referência 0.4.1. Com dependências Paper disponíveis, os mesmos testes podem ser executados por `mvn test`.

A sessão anterior encontrou HTTP 403 ao acessar `repo.papermc.io`. Na retomada, o artefato exato respondeu HTTP 200 e a compilação completa passou com Java 25, Maven 3.9.11 e Paper `26.3.build.273-stable`. Foi necessário corrigir um `LinkedHashMap` sem tipos em `Trabalho.ganhar`, já presente na base, para resolver `Integer::sum` no javac. Os 21 testes atuais de geometria passaram pelo runner independente; a execução em servidor Bukkit e a aparência no cliente real ainda não foram validadas.

Também passaram pelo ciclo completo do Maven: 21 testes, nenhuma falha, erro ou
teste ignorado. Com as ferramentas do pacote de continuação preparadas:

```sh
/workspace/.reinos-tools/mvn-cloud -B -ntp compile
/workspace/.reinos-tools/mvn-cloud -B -ntp -DargLine=-Xmx1g test
```

Esses comandos não empacotam o plugin. Não foi gerado nem instalado JAR final,
e nenhum mundo ou dado de jogador foi usado nesta validação. Permanecem avisos
de APIs obsoletas e operações sem tipos no código-base.

## Roteiro posterior no servidor descartável

Respeitar a proibição em AGENTS.md de gerar/instalar o JAR final enquanto a integração estiver pendente. Quando houver autorização e artefato de teste apropriado:

1. Usar dois jogadores: só o observador deve ver a prévia. Conferir três alternativas no mesmo centro; verificar que os dados de reino e o mundo permanecem intactos antes da confirmação.
2. Cancelar durante o envio e após completar; repetir ao sair, morrer, teleportar, afastar-se, descarregar chunks e desativar o plugin. Nenhum bloco fictício deve continuar visível ao voltar.
3. Alterar um bloco com o segundo jogador durante a prévia; cancelar e verificar que aparece o estado atual, sem desfazer a edição.
4. Confirmar antes de terminar o envio (deve aguardar), depois confirmar duas vezes (só uma fundação/obra). Antes de confirmar, tentar ocupar o nome/território com outra conta: a validação deve recusar a fundação obsoleta.
5. Tentar confirmar após perder a soberania, entrar em outro reino ou evoluir o nível durante a escolha. A sessão deve encerrar.
6. Confirmar cada estilo, reiniciar e ampliar: o estilo deve persistir. Abrir um save anterior sem a chave nova e conferir a arquitetura Tradicional.
7. Inspecionar a base no cliente: coberturas, mobília, acessos, paleta racial e recortes de terreno. Comparar projeção e obra em terreno plano, declive, áreas ocupadas e perto dos limites de altura. Distinguir defeitos anteriores dos modelos de eventuais regressões desta alteração.

8. Em novas aldeias, comparar dois reinos da mesma raça: devem compartilhar a cultura, mas variar na distribuição e nos detalhes. Conferir três projetos da mesma sessão, cancelar/reabrir, salvar/recarregar e ampliar sem mover as camas existentes.
9. Escolher Tritão em terra e em água rasa: a prévia/obra deve recusar. Em fundo suficientemente profundo, verificar cúpulas e restauração da água ao cancelar; cultivo e comportamento dos moradores exigem validação própria.
10. Aproximar uma árvore natural de uma construção e acionar o lenhador: os troncos registrados da construção e a decoração não podem ser cortados.

## Inspiração aproveitada: função, porte e ambiente

O projeto usa o nível já existente do reino como hierarquia visual, sem alterar as regras econômicas:

| Nível | Módulos arquitetônicos acrescentados |
| --- | --- |
| 1 | Salão, moradias e cultivo |
| 2 | Oficina com bigorna, alto-forno e bancada de ferraria |
| 3 | Taverna alongada, balcão de barris, mesas, bancos visuais e púlpito de avisos |
| 4 | Torre de vigia com escada interna, abertura no piso superior e plataforma com ameias |
| 5 | Santuário aberto com pilares, altar e púlpito |

As dimensões e funções desses módulos diferem das casas. A arquitetura racial fornece os materiais, mantendo a identidade do assentamento. Os locais dos novos módulos não substituem as casas anteriores. Os módulos têm mobília/blocos vanilla; não foi implementado sistema de sentar, comércio novo, missões, teleporte, buffs de altar ou patrulhas específicas da torre.

`ambienteBase` fica salvo junto da semente e da opção da base. A prévia de uma base nova detecta o bioma do centro; confirmação, reinício e ampliações usam esse contexto salvo. Saves sem a chave usam `PADRAO`, preservando a paleta. A detecção reconhece chaves vanilla e nomes compatíveis com os termos `cherry`/`sakura`, `taiga`, `lush` e `deep_dark`, inclusive com outro namespace; isso não constitui uma integração geral testada com Terralith.

Adaptações implementadas:

- Elfos em cerejeiras: madeira e troncos de cerejeira, cobertura de folhas rosadas.
- Elfos em taigas: pinheiro, troncos altos e cobertura de folhas de pinheiro.
- Fadas em cerejeiras: paleta de cerejeira mantendo sua geometria de moradas de pétalas.
- Anões em cavernas exuberantes: tufo, musgo e detalhes luminosos.
- Anões nas profundezas: ardósia profunda, basalto, pedra negra e cobre.

Clima, desgaste, ruínas e versões sitiadas ficam como referência para estruturas separadas no futuro. Não se transforma uma aldeia habitada em dungeon nem se destrói a base de jogadores por um evento visual. O texto externo de inspiração não muda a versão alvo do Paper nem instala Origins, ItemsAdder, MythicMobs, Waystones ou outros plugins.

Validação adicional: detecção/fallback do ambiente, paletas distintas sem mover camas, determinismo com contexto salvo e nascimento dos módulos nos níveis corretos. Os 14 testes da geração anterior passaram e fazem parte dos 21 testes atuais; a inspeção visual, a física de blocos/mobília e os fluxos Bukkit ainda dependem de servidor descartável. O bloqueio de acesso ao Paper não se repetiu na retomada.

## Revisão v2 orientada pelas referências visuais

As descrições anteriores da geração procedural v1 continuam válidas para saves
com `versaoProjeto: 1` (também o valor de leitura quando a chave não existe).
Saves sem semente ainda usam as plantas antigas 0.4.1. A v2 é selecionada para
novas fundações ou mediante confirmação de uma base ainda não construída.
Nenhuma base construída muda de versão automaticamente.

`PlantaReferencias` separa a arquitetura nova da v1. Preview, obra e persistência
usam a mesma semente, variação, ambiente e versão. Versões futuras desconhecidas
são rejeitadas; não são reinterpretadas como uma planta antiga.

| Estágio v2 | Composição |
| --- | --- |
| Acampamento | Abrigos, camas, armazenamento, cultivo, poço e fogueira; Tritões começam com pequenos pavilhões de pedra e Meio-gigantes com abrigos altos |
| Vila | Casas enquadradas, coberturas de escadas/lajes, alpendres, janelas, bandeiras, luzes e oficina |
| Cidade | Moradias adicionais, taverna mobiliada, áreas de trabalho, pedreira e caminhos conectando os acessos |
| Fortaleza | Salão principal elevado, escadaria, torre de vigia, muralha/defesa e portão com torres |
| Reino | Salão maior, santuário interno e perímetro ampliado; a vizinhança residencial permanece |

A composição racial foi revista a partir das imagens enviadas pelo usuário:
humanos com enxaimel e telhados azuis; anões com terraços e arcos; gnomos com
acabamento de cobre e encostas ajardinadas; elfos e fadas com plataformas e
árvores protegidas; goblins com palafitas; orcs/licantropos com paliçadas;
Tritões com pavilhões marinhos e quartzo. As 13 raças presentes no código têm
paletas e detalhes próprios. Vampiros e Múmias das referências ainda não constam
no enum desta branch; não foram simulados como outras raças nem adicionados
com habilidades incompletas nesta revisão arquitetônica.

Os caminhos desviam dos lotes e geram acessos em degraus até os pisos elevados.
Camas, sua orientação e coordenadas permanecem estáveis ao passar de abrigo para
casa e ampliar o assentamento. A pedreira da v2 usa uma posição própria para
não se sobrepor às moradias; saves anteriores conservam a posição anterior.
Os registros de obras continuam protegendo modificações e armazenamento dos jogadores.

Há 21 testes automáticos no total: os 14 da geração anterior mais versão/preservação,
variedade e determinismo da v2, camas pareadas/livres nos cinco estágios, patamares
de acesso, diferenças de composição entre estágios e detalhes construtivos/raciais.
A amostra de novas alternativas detectou e corrigiu repetição de sementes próximas.
O teste de acesso também detectou e corrigiu um abrigo sem patamar alcançável na
borda do primeiro território.

Limites atuais: os testes exercitam geometria real, não o carregamento da API Paper,
a física dos blocos, a navegação de NPCs ou qualidade artística no cliente. A
compilação completa passou na retomada, com acesso à dependência Paper; isso não
valida o comportamento no servidor. Os terraços/plataformas são estruturas planejadas em alturas
relativas, não uma detecção completa de ravinas, montanhas e cavernas reais. A
adaptação ao terreno existente ainda depende das verificações conservadoras do
Construtor e de teste em servidor descartável. Não afirmar equivalência visual
às ilustrações, nem usar testes de geometria como aprovação artística final.

Revisão no jogo: conferir continuidade das coberturas, sustentação das luzes,
encaixe das portas/bandeiras, escadas de acesso, passagens dos Meio-gigantes,
submersão dos Tritões, transição entre estágios e restauração da prévia. Usar
câmeras comparáveis às referências e mundo descartável; não instalar no mundo
principal enquanto a integração continuar pendente.

## Revisão v3: composição e plano de obra compartilhado

`PlantaComposta` é o gerador separado para novas fundações (`versaoProjeto: 3`).
`PlantaReferencias` (v2) foi preservado byte a byte nesta revisão. Bases sem semente
continuam usando o gerador tradicional; sementes v1 e v2 não migram automaticamente.
Uma base não construída pode escolher v3 pela prévia. Não alterar versões de bases
construídas para obter a aparência nova.

Mudanças concretas:

- Moradias voltam as entradas para o núcleo, girando também camas, portas e estados
  direcionais. Recuos, largura, altura e anexos variam por semente. Ruas mais largas
  estreitam junto aos lotes, e o desempate de rotas depende da semente.
- Humanos têm enxaimel marcado, painéis azuis na cobertura, bordas de ardósia e
  anexos laterais. Gnomos recebem abóbadas plantadas sobre os quartos; anões e
  elfos sombrios ganham nervuras transversais e contrafortes. Elfos, fadas e goblins
  têm varandas com guarda-corpos e pilares. Tritões recebem colunatas de quartzo,
  entablamentos e fachadas abertas à água.
- Oficina aberta, taverna alongada, mercado coberto, salão principal e defesas
  mantêm volumes e funções diferentes. As bancas são decoração com armazenamento,
  sem adicionar comércio ou plugins. O santuário ainda é um espaço interno do salão.
- A árvore central não muda de lugar no estágio 3, e o perímetro defensivo não
  salta para outro raio entre fortaleza e reino. Camas permanecem no mesmo lugar,
  incluindo sua orientação, durante os cinco estágios.

`Construtor.projetar` agora resolve um plano somente de leitura usado tanto pela
prévia quanto pela obra. Inclui fundações e omite grupos que colidem com edições,
armazenamento, árvores ou terreno inviável. A prévia informa os grupos omitidos.
Antes de confirmar, recalcula o plano: se ele mudar, atualiza a prévia e exige nova
confirmação. A obra reavalia a proteção ao iniciar e preserva edições feitas durante
a fila; nesse caso pode ficar incompleta. A igualdade não é uma reserva de terreno.

As fundações procuram apoio abaixo da implantação, limitado a 12 blocos, em vez de
usar a superfície mais alta da coluna — que podia ser a copa ou o teto de uma caverna.
Troncos e folhas naturais que colidam com a planta preservam o grupo inteiro, inclusive
em reforma manual. Não foi implementada escavação automática de grandes salões,
encaixe de moradias em colinas reais nem distribuição completa guiada pelo relevo.
Os pisos ainda têm alturas relativas planejadas; em relevo difícil, a estratégia
é recusar/preservar trechos. Não equivale à cidade orgânica das referências.

### Evidência visual reproduzível

Após `mvn compile`, execute (Pillow precisa estar disponível no Python):

```sh
python3 scripts/renderizar-plantas.py --java /workspace/.reinos-tools/jdk-25+36/bin/java
```

O exportador usa as classes Java compiladas e grava cada estado de bloco em TSV,
com SHA-256 no manifesto. O atlas mostra seis raças no estágio 3; também são geradas
vistas dos cinco estágios humanos e das três alternativas humanas v2/v3. São **vistas
técnicas dos blocos do código, não capturas do Minecraft nem imagens conceituais**.
O desenho simplifica escadas, lajes, cercas e plantas como cubos; não representa
texturas vanilla, água, terreno, iluminação, física ou navegação. A geometria ainda
mostra uma estrutura de lotes regular e os edifícios precisam de refinamento artístico.

### Verificações e limites

A suíte acrescenta preservação/pareamento das camas em todas as orientações, três
opções, 13 raças e cinco estágios; patamares externos das portas; determinismo e
variedade; separação v2/v3; e estabilidade do perímetro. A API Paper e o Java 25
compilam o projeto completo. Isso não testa sessões de prévia com jogadores,
física de blocos, proteção em servidor, transições visuais ou navegação dos cidadãos.
Esses fluxos continuam pendentes em servidor descartável e cliente real. Nenhum
JAR final foi produzido, nenhum servidor foi implantado e nenhum mundo foi alterado.

Vampiros e Múmias continuam ausentes das 13 raças do enum. O documento de integração
menciona essas raças em outra frente, mas o checkout só contém `work` e `origin/main`,
sem o código 0.4.2/0.5.0 correspondente. Não foram acrescentados substitutos incompletos.

Resultado desta rodada: **26 testes aprovados no Maven e no runner independente**, sem falhas, erros ou
itens ignorados. O teste novo de patamares encontrou uma passagem ausente entre
moradia e praça; o recuo dos quatro lotes internos foi corrigido antes da aprovação.
A suíte v3 amostra 585 combinações raça/opção/semente/estágio para as camas; isso
não prova correção para todas as sementes possíveis. A comparação direta do arquivo
`PlantaReferencias.java` com a cópia anterior confirmou que a v2 não foi editada.

## Revisão humana v4: composição refeita

A crítica à v3 levou a uma substituição da composição humana, implementada em
`PlantaHumana`, sem modificar os geradores salvos v1/v2/v3. `versaoNova` seleciona
v4 apenas para humanos em novas fundações/prévias de bases ainda não construídas;
as outras raças continuam na v3. Não apresentar esta revisão como melhoria já
concluída das outras culturas.

O centro agora é uma praça aberta com fogueira/poço. Três implantações autorais
organizam as moradias; a semente varia proporções e anexos dentro delas. Não são
aldeias de topologia ilimitada. Abrigos viram casas térreas e sobrados com enxaimel,
varandas acessíveis e alas de serviço. Oficina aberta, taverna em L, bancas e moinho
estático têm silhuetas próprias. A fortaleza/reino recebe um castelo separado ao
fundo, com escadaria, salão elevado, cobertura em quatro águas, quatro torres,
bandeiras e santuário lateral. A muralha acompanha um perímetro poligonal. Não foi
adicionado comércio, animação do moinho ou um plugin novo.

As camas e a implantação das moradias se conservam nos cinco estágios. O estágio 5
acrescenta coberturas e bandeiras às torres existentes e um santuário; o castelo não
substitui a vila. As regras de preservação do plano compartilhado continuam ativas.
O alcance do carregamento de chunks foi ampliado para o tamanho da composição v4.
Foram corrigidos patamares de anexos, conflitos de portas com postes da taverna,
saídas de varandas, espaço sobre escadas e ligação explícita das cercas.

As vistas podem ser reproduzidas depois da compilação:

```sh
python3 scripts/renderizar-plantas.py --java /workspace/.reinos-tools/jdk-25+36/bin/java --humanos-v4 --saida target/vistas-humanas-v4
```

São gerados os cinco estágios e o comparativo v3/v4 na mesma escala/câmera, com TSV
dos blocos e manifesto SHA-256. Continuam sendo vistas técnicas, sem terreno,
texturas ou modelos vanilla. Não são capturas do Minecraft. A nova composição ainda
precisa de revisão artística no cliente e implantação validada em terreno real;
não foi implementada adaptação completa a declives nesta revisão. Nenhum mundo foi
alterado e nenhum JAR final foi gerado ou instalado.

Verificação da v4: compilação completa e **32 testes aprovados no Maven** (26
anteriores e 6 novos). Os novos testes cobrem camas entre estágios, três implantações,
hierarquia de volumes, portas e patamares livres, escadas/varandas acessíveis na
geometria e seleção de versão por raça. Isso não substitui navegação ou inspeção
no cliente. Os dez TSVs das vistas humanas tiveram seus checksums conferidos.
