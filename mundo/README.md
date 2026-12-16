# REINOS Mundo 0.1.0

Plugin separado do REINOS que muda o mundo como um modpack, mas roda só no servidor: **ninguém instala mod**.
O jogador recebe um pack de texturas automático (86 KB) e pronto. Funciona com ou sem o REINOS; com ele, as
regras de PvP do REINOS valem também para magias e armas, e o pack vai pela mesma porta (8164).

## Instalar (mundo novo)

1. Copie `ReinosMundo-0.1.0.jar` para `plugins/`, junto do `Reinos-0.5.0.jar` (esta versão do REINOS tem o `servirExtra` do pack).
2. Em `bukkit.yml`, no fim do arquivo:
   ```yaml
   worlds:
     world:              # o mesmo nome de level-name do server.properties
       generator: ReinosMundo
   ```
3. Apague (ou troque o nome de) `world`, `world_nether` e `world_the_end` para o servidor criar um mundo novo.
4. Ligue o servidor e rode `/mundo verificar` (precisa dar tudo OK e "gerador REINOS Mundo").

O relevo, as cavernas, os minérios e as estruturas continuam os do Minecraft. O que muda: biomas das raças, criaturas,
itens, comida, plantas, móveis e eventos. Mundo antigo também funciona com o plugin, só que sem os biomas novos.

## O que tem

**Biomas das raças** (trocam parte dos biomas parecidos, em regiões grandes):

| Bioma | Raça | Onde aparece | O que muda |
|---|---|---|---|
| Bosque Prateado | Elfo | florestas e bétulas | folhas prateadas, céu claro, brilhos no ar |
| Pântano Goblin | Goblin | pântanos e mangues | água verde, neblina, lama e musgo, esporos |
| Picos Anões | Anão | picos e colinas | pedra e cascalho, céu frio, cinzas brancas |
| Recife dos Tritões | Tritão | oceanos mornos | água turquesa muito clara, fundo de areia |
| Ermos Cinzentos | Draconiano | badlands e savanas altas | céu alaranjado, cinza caindo, tufo, pedra negra e magma |
| Clareira das Fadas | Fada | floresta de flores, prado, cerejeiras | folhas rosas, céu lilás, pétalas no ar |
| Terras das Criptas | Morto-vivo | floresta escura, jardim pálido | névoa roxa, almas no ar, podzol e terra das almas |

**Criaturas** (modelo 3D próprio; nascem no lugar de parte dos animais e monstros):
Cervo Astral, Javali Selvagem (montaria), Caracol Gigante de Musgo (tosquia com tesoura), Vaga-lume Arcano
(capture com frasco), Rastejador de Cristal (devolve flechas, estoura em estilhaços), Mimic (parece baú),
Gárgula de Vigia (estátua de dia), Duende Ladrão (rouba um item e foge; mate para recuperar), Grifo (montaria
que voa), Lobo Gigante (montaria), Ent Guardião (defende a floresta de quem corta árvores) e o chefe **Rei Lich**.

**Criaturas com partes que se mexem** (feitas do zero, no padrão dos mobs do Minecraft, com pernas, asas, cabeça e cauda animadas):
Raposa Espiritual, Tigre-dente-de-sabre (montaria, carne crua), Cabra-Montês Blindada (montaria, trigo; sobe 1,5 bloco),
Coruja das Neves, Fênix Filhote (pode renascer), Sapo-Boi, Escaravelho de Areia, Salamandra de Lava (montaria, creme de magma;
imune a fogo), Cavaleiro Sem Cabeça (mini-chefe noturno), Espectro (atravessa paredes), Verme Escavador e o chefe Colosso de Bronze
(Picos Anões; pisão em área). Grifo, Gárgula e Rastejador de Cristal também foram refeitos assim.

**Blocos novos** (receita: 8 do bloco base em volta de 1 ingrediente = 8 blocos): Mármore Élfico, Pedra Rúnica Anã, Coral Luminoso,
Basalto Dracônico, Pedra de Cripta, Chapéu e Caule de Cogumelo Gigante, Cristal Bruto. Mais a Flor de Lua (decoração que brilha).
Eles usam estados de bloco de nota que o jogo normal não usa; o plugin guarda onde cada um está e corrige se um vizinho mudar o estado.

Montarias: ofereça a comida até domar (Javali: cenoura, Grifo: bacalhau cru, Lobo: osso) e clique para montar.
W/A/S/D anda, Ctrl corre, Espaço pula (no grifo, sobe), olhar para baixo desce, Shift desmonta. Grifo não dá dano de queda.

Rei Lich: à noite, nas Terras das Criptas, clique em terra/areia das almas com 4 Fragmentos de Filactério
(caem de Mimics e Gárgulas). Ele invoca esqueletos, teleporta e usa os feitiços do invocador.

**Magia** (barra de mana azul no topo, 100 pontos, volta sozinha): Varinha de Faíscas, Varinha de Brisa,
Cajado Glacial, Cajado de Cura Natural, Grimório de Teleporte.

**Armas**: Adaga (rápida, dano dobrado pelas costas), Alabarda (alcance 4,5), Martelo de Guerra (lento, atordoa,
quebra escudo), Foice (golpe em arco).

**Plantas e comida**: tomate, milho e uva (sementes saem do mato). Plante em terra arada, clique para ver quanto
falta e para colher (a planta fica); farinha de osso acelera. Pratos: Ensopado de Javali (força + regeneração),
Torta de Frutas Silvestres (pressa + velocidade), Vinho Élfico (resistência), Pão de Milho.

**Móveis**: Cadeira e Banco de Taverna (clique para sentar), Mesa, Barril de Taverna, Lustre de Velas (pendure
no teto), Cristais Luminosos azul/rosa/verde e Pote de Vaga-lume (dão luz), Runa de Impulso (velocidade) e Runa
de Salto. Clique direito coloca, clique esquerdo desmonta e devolve o item.

**Eventos**: Lua de Sangue (tela avermelhada, monstros com +50% de vida e força, XP dobrado) e Chuva de Estrelas
(Fragmentos Celestes caem brilhando; 4 viram Essência Arcana). Ao entrar num bioma de raça aparece o nome dele.

Todas as receitas aparecem no livro de receitas.

## Comandos

- `/mundo guia`: o que existe e onde achar
- `/mundo mana` · `/mundo pack` (reenviar o pack)
- Admin: `/mundo verificar`, `/mundo dar <item> [qtd] [jogador]`, `/mundo itens` (baú com tudo),
  `/mundo invocar <criatura> [x y z mundo]`, `/mundo evento <lua|estrelas|parar>`

## Configuração (`plugins/ReinosMundo/config.yml`)

Tamanho e quantidade dos biomas de raça, chance de cada criatura nascer, mana, chance de semente no mato,
chance dos eventos e o pack (porta própria 8165 só é usada se o REINOS não estiver servindo o pack).
`criaturas.girar-modelo: 180`: se no jogo os bichos e móveis aparecerem de costas, troque para `0`.

## Como é feito (para quem for mexer)

- `ferramentas/catalogo.py` é a fonte única: biomas, criaturas (modelos de cubos), itens, móveis, plantas, receitas.
- `ferramentas/gerar.py --vanilla <pasta com data/minecraft/worldgen/biome do jar 26.3>` gera o pack
  (`mundo-pack.zip`), o datapack de biomas e o `catalogo.json` lido pelo plugin.
- `compilar.py --java <java 25> --libraries <libraries do Paper>` gera o jar (sem Maven; `pom.xml` também serve).
- Criatura = mob vanilla invisível (corpo, IA, som, colisão) + ItemDisplay com o modelo, recriado quando o mob carrega.
- Criatura com ossos (`ferramentas/rigs.py`, `rig.py`): um ItemDisplay por osso, matriz própria por osso (`Esqueleto.java`);
  textura de 1 texel por pixel pintada face a face (padrões de pelo, penas, escamas, pedra, metal...).
- Modelos do Sketchfab: `ferramentas/importar_bbmodel.py arquivo.bbmodel nome` gera `importados/<nome>/rig.json`;
  créditos em `importados/escolhidos.json` e `/mundo creditos`.
- Blocos: `ferramentas/blocos.py` (texturas + `note_block.json`) e `Blocos.java` (registro por chunk).
- Móvel/planta = ItemDisplay + Interaction (salvos no mundo).
- Biomas: datapack registrado no bootstrap; o gerador delega tudo ao vanilla e só troca o bioma por regiões de ruído.
- Testes com robôs: `mundo/testes/mundo.js` (servidor 26.1.2 + variante 26.1 do datapack, ver `docs/VALIDACAO-MUNDO.md`).
