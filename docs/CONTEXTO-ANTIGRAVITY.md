# REINOS — contexto para continuar em outra ferramenta (Antigravity)

Atualizado em 16/12/2026. Leia isto inteiro antes de mexer em qualquer coisa. Depois leia `AGENTS.md`, `README.md` e `docs/INTEGRACAO.md`.

## 1. O que é

Dois plugins Paper para um servidor de Minecraft com 5 a 10 amigos:

- **REINOS** (raiz do repositório): raças, classes, reinos com níveis, cidadãos NPC, reinos NPC, diplomacia, guerra, espiões, raids, missões, armas raciais, sol e hidratação, Salão das Origens.
- **REINOS Mundo** (pasta `mundo/`): um "modpack via plugin": 7 biomas de raça (gerador próprio), 24 criaturas com modelos (ItemDisplay), 60 itens, 42 receitas, magia com mana, móveis, plantas, spawn protegido com baú de boas-vindas e o livro "Guia do REINOS".

Plataforma: **Paper 26.3**, **Java 25**. O cliente usa resource packs: um do REINOS e um do Mundo. Os dois são enviados juntos (o do REINOS substitui os outros, e o do Mundo é somado depois com UUID fixo).

Dono: Miguel (nick no jogo **ZogaP**). Ele fala português do Brasil: responda sempre em pt-BR.

## 2. Repositório e branches

GitHub: `ZogaP/Reinos` (público).

| Branch | O que tem |
|---|---|
| `claude/mundo` | **Branch de trabalho atual e mais completa.** Contém REINOS 0.5.0 + Mundo + tudo de 15–16/12. É a que está (ou vai estar) no servidor. |
| `main` | Base 0.4.1 (referência antiga). |
| `integracao/0.5.0` | Integração 0.4.2 + aventura do Codex (já incluída em `claude/mundo`). |
| `claude/validacao-jogabilidade` | Já mesclada em `claude/mundo`. |
| `claude/rotina-0.4.2` | Histórico. |
| `codex/aventura-0.5.0` | Frente do ChatGPT/Codex (Vida, Trabalho, Rotina, Construtor, plantas, habitats). Sem commits novos. |
| `docs/racas-20` | **Compêndio das 20 raças** (`docs/racas/COMPENDIO.md`, `racas.json`, PDF). É **design**, ainda não implementado. |

Regras do repositório (de `AGENTS.md`): mudanças pequenas e aditivas, commits descritivos, nunca substituir uma frente inteira pela outra, preservar dados e mundos, não versionar mundos, dados de jogadores, tokens ou bibliotecas do servidor.

## 3. Como compilar e testar

Precisa de Python 3, Java 25 e a pasta `libraries` de um Paper 26.3 que já tenha sido iniciado uma vez.

```
# REINOS (na raiz)
python compilar.py --java <java25> --libraries <paper-26.3>/libraries
#   -> target/Reinos-0.5.0.jar
python testar.py --java <java25> --libraries <paper-26.3>/libraries   # JUnit (não altera mundo)

# REINOS Mundo
cd mundo
python ferramentas/gerar.py --vanilla <pasta com client.jar 26.3>   # gera catálogo, pack e datapack
python compilar.py --java <java25> --libraries <paper-26.3>/libraries
#   -> mundo/target/ReinosMundo-0.1.0.jar
```

- O `gerar.py` reescreve `mundo/src/main/resources/mundo-pack.zip` e `catalogo.json`. Se o pack mudar, o SHA-1 muda (veja a seção 5).
- O pack do REINOS é refeito com `python scripts/atualizar_pack.py` (modelos das armas raciais etc.).
- Dentro do jogo, como admin: `/reinos verificar` (hoje 78 ok, 0 falhas) e `/mundo verificar` (69/69). Esses dois só leem.
- **Nunca** rode `/reinos autoteste`, `testevida` ou `testerotina` no servidor real: eles alteram o mundo.
- Testes com robôs (mineflayer) em `mundo/testes/*.js`: spawn, evolução, sol/água, raça única, armas, gnomo, tritão, guerra. Rodam contra um servidor **descartável** (porta 25566, modo offline). Últimos resultados: spawn 29/29, guerra 7/7, raça única ok, tritão 6/6, armas 14/15 (a falha foi contagem de itens coletados, não a regra).

## 4. O que já está pronto (resumo do estado atual)

**Raças (15):** Humano, Anão, Gnomo, Elfo, Elfo Sombrio, Goblin, Orc, Meio-gigante, Draconiano, Morto-vivo, Tritão, Licantropo, Fada, Vampiro, Múmia.

- **Raça única:** depois que alguém escolhe uma raça no Salão das Origens, ela aparece bloqueada para os outros. Para ser dela, só entrando no reino dessa pessoa (`/reino entrar` troca a raça do jogador pela do reino).
- **Um reino por raça.**
- **Gnomo:** escala 0,75, 8 corações, −40% de dano de queda, alcance −0,5, 12% de esquiva e Olho de Joalheiro (2% de pepita/gema ao cavar, que não vale em bloco colocado por jogador).
- **Tritão:** embaixo d'água minera e coloca blocos normalmente. Fora d'água minera 5x mais devagar e coloca no máximo 2 blocos/s. Tem barra de hidratação.
- **Sol:** vampiro e morto-vivo queimam, elfo sombrio fica ofuscado. Capacete só atrasa. Proteção total vem de: roupa de couro completa, Capuz das Sombras, Sombrinha na mão secundária, Elixir de Filtro Solar e Ataduras (para a Múmia).

**Armas raciais:** 15 raças × 3 tiers, todas inquebráveis e com passivas (`ArmasRaciais.java` e `PassivasArmas.java`).

- **Tier 2:** reino nível 3 + 1 netherite + 8 diamantes.
- **Tier 3:** reino nível 5 + 2 netherites + 1 troféu de chefe (Estrela do Nether, Coroa do Rei Lich ou Coração de Bronze).
- **Armas antigas** são convertidas sozinhas.

**Reinos:**

- **Evolução por construção** (`Evolucao.java`): casas, oficinas, plantações, luzes, muralha, torres, trono. Não pula nível. `/reino requisitos`.
- **Trabalhadores** ajudam com obras, moldes e ajudantes.
- **Localização:** reino só pode ser fundado entre **400 e 1.500 blocos** do spawn.
- **Bússola de Guerra:** os dois lados recebem ao declarar guerra (`/reino bussola`) e ela some com a paz.
- **Espião:** `/espiao enviar <reino>` traz as coordenadas.

**Mundo:**

- **Sem aldeões vanilla:** só cidadãos das raças.
- **Criaturas:** têm sons próprios (o mob base fica mudo).
- **Texturas:** as pastas de textura do pack (criatura, movel, planta, rig) foram registradas nos atlas. Antes apareciam roxo e preto.
- **Baú de boas-vindas:** traz o **Guia do REINOS** (texto editável em `plugins/ReinosMundo/livro.txt`, e o jogador pega outro com `/mundo livro`).

## 5. Servidor de produção (Enxada Host)

- **Painel:** `https://painel.enxadahost.com/server/40e23e04` (tipo Pterodactyl). O login é do Miguel: nunca peça nem digite senha.
- **Endereço do jogo:** `enx-ext-11.enx.host:10300`. Paper 26.3 (build 273), Java 25, 5 GB de RAM.
- **Configuração no servidor:**
  - `server.properties`: `level-seed=-1059138344533102145`, `spawn-protection=0` (o spawn é protegido pelo plugin), `online-mode=false` (Miguel decidiu manter assim), whitelist desligada.
  - `bukkit.yml` usa o gerador `ReinosMundo` no mundo `world`.
  - Op: só ZogaP.
- **Packs** (URLs fixadas por commit, servidas pelo raw do GitHub):
  - REINOS: `https://raw.githubusercontent.com/ZogaP/Reinos/4d055a1e4f8304f812b0153e89c3612be021489b/src/main/resources/REINOS-pack.zip`, sha1 `2362ae21ea6a04a0528f1dc79537cf2b4f18ceb5` (em `plugins/Reinos/config.yml`).
  - Mundo: `https://raw.githubusercontent.com/ZogaP/Reinos/40de43f6e9fc6626aee9dccc1c6db182e5bedfb1/mundo/src/main/resources/mundo-pack.zip`, sha1 `5fe29b5271d696b9f7ae952caf7a0a41badffff1` (em `plugins/ReinosMundo/config.yml`).
  - Se mudar um pack: faça commit e push, aponte a URL para o commit novo e atualize o sha1. Confira baixando o arquivo e calculando o SHA-1.
- **Estado em 16/12:** servidor **desligado**, mundo apagado e dados de reinos zerados (para começar do zero com a seed nova). Falta o Miguel enviar os jars novos para a pasta `plugins` (`Reinos-0.5.0.jar` de ~848 KB e `ReinosMundo-0.1.0.jar` de ~358 KB). Depois é ligar e conferir no log: os dois plugins carregam, a praça do spawn é construída e os 4 reinos NPC nascem.
- **Cuidado com a API do painel:** já aconteceu de uma leitura voltar com erro 504 do Cloudflare e esse texto ser gravado por cima de um config. Sempre confira status e conteúdo da leitura antes de escrever.

## 6. Pendências e ideias em aberto

1. **Ligar o servidor com o mundo novo** e conferir no cliente: texturas das criaturas (não podem estar roxas), sons, criaturas viradas de frente, altura de quem senta, baú e livro.
2. **Compêndio das 20 raças** (`docs/racas-20`): implementar as fichas novas. Isso inclui 5 raças novas (Saci, Aracnídeo de Anansi, Kitsune, Escolhidos de Valhalla e Arbóreo), Gigante no lugar de Meio-gigante (preservando os IDs antigos), Presas Sanguinárias no lugar do Florete do Vampiro, e números de vida e armas diferentes dos atuais. Sete armas ainda estão sem aprovação individual. Avaliação de equilíbrio já feita: Orc, Gigante, Múmia e Draconiano estão acima das outras; Fada e Goblin estão abaixo.
3. **Reinos NPC em terreno ruim** (Valdoria construiu 0 blocos por causa de terreno íngreme): lógica do Codex em `Construtor`/`Vida`.
4. **Backlog antigo:** sistema de relíquias e guerra, produtos raciais exclusivos, Eras, `/receitas`, importar modelos do Sketchfab, atualizar o convite antigo (ainda fala em 1.21 e 13 raças).
5. **Segurança:** com online-mode desligado e sem whitelist, qualquer um entra com o nick ZogaP (que tem op). Miguel preferiu manter assim por enquanto.

## 7. Regras de trabalho (o que o Miguel já combinou)

- Responder em português, direto e sem enrolação.
- Testar em servidor descartável antes de mexer em produção. Diferenciar o que foi compilado, o que foi testado com robô e o que só dá para ver no cliente real.
- Nunca digitar senhas e nunca sugerir launcher pirata.
- Ele não gostou das bases geradas automaticamente ("cara de amador"). Os jogadores constroem os próprios reinos, e o plugin só cobra requisitos.
- Os jars para o servidor vão para a pasta `Downloads\REINOS-servidor` do PC dele, e ele envia pelo painel.
