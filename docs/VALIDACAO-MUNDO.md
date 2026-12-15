# Validação do REINOS Mundo 0.1.0 (branch `claude/mundo`)

Base: `integracao/0.5.0` (41aeca1). Nada de `Vida`, `Trabalho`, `Rotina`, `Construtor`, plantas ou habitats foi alterado.
No REINOS só mudou `ServidorPack`: ganhou `servirExtra(nome, bytes)` e `urlExtra(jogador, nome)` para o pack do
Mundo ir pela mesma porta 8164. JUnit do REINOS: 44/44.

## Servidor descartável Paper 26.3 (versão do Miguel), mundo novo com `generator: ReinosMundo`

- Datapack de biomas registrado no bootstrap e carregado ("Found new data pack ReinosMundo/biomas").
- `/mundo verificar` 48/48 (7 biomas registrados, 24 receitas, 39 itens, pack).
- `/locate biome` acha os 7 biomas (90 a 3054 blocos do spawn).
- Pack servido junto com o do REINOS em `:8164/REINOS-Mundo-pack.zip`; o SHA-1 baixado é o mesmo anunciado.
- Regras de PvP do REINOS ligadas às magias e armas.
- Criaturas e chefe invocados sem erro; nenhum erro do REINOS Mundo no log.

## Robôs (mineflayer) no servidor 26.1.2: `mundo/testes/mundo.js`, resultado 43/43

O mineflayer só fala até 26.1, então o teste usa uma variante só de teste: mesmo código, `api-version 26.1` e
datapack gerado dos biomas vanilla do 26.1 (`gerar.py --formato-dados 101`; o 26.1 guarda partículas e spawns em
outro formato). Nesse servidor a porta 8164 estava ocupada pelo servidor 26.3, então o Mundo usou a porta própria
8165 (o caminho alternativo também ficou testado).

Verificado com dois jogadores reais:
- gerador ativo no mundo, 7 biomas localizáveis, pack do Mundo recebido;
- itens entregues; Faíscas gastam mana (barra), acertam e incendeiam; recarga bloqueia; magia não fere jogador
  sem guerra; Grimório teleporta; Brisa impulsiona e evita dano de queda;
- Cervo = mob invisível + modelo; o modelo acompanha o corpo (distância 0); drops próprios; modelos somem na morte;
- Grifo: domado com bacalhau, montado, anda com W, voa com Espaço, Shift desmonta, sem dano de queda;
- Mimic acorda ao ser aberto; Duende rouba um item e devolve ao morrer;
- tomate: planta sem virar trigo, avisa o tempo, farinha de osso amadurece, colhe e continua plantado, some sem terra arada;
- cadeira: coloca sem bloco vanilla, senta, Shift levanta e remove o assento, clique esquerdo devolve o item;
  cristal acende luz; runa dá velocidade;
- adaga pelas costas; Lua de Sangue (título + vinheta vermelha) e Chuva de Estrelas; aviso ao entrar na Clareira das Fadas;
- ritual do Rei Lich nas Terras das Criptas (barra de chefe);
- criaturas nascendo sozinhas em terra nova, todas com modelo (10/10).

Bugs achados pelos robôs e corrigidos:
- **Mob recarregado ficava sem modelo.** Quando o chunk saía e voltava, o Paper criava outro objeto com o mesmo UUID,
  e o modelo antigo era apagado sem um novo no lugar. Agora o modelo é religado ao objeto novo.
- **Animal trocado durante a geração do chunk podia sumir.** Agora ele é marcado e trocado quando o chunk termina de carregar.
- **`CHAIN` não existe no 26.x** (agora é `IRON_CHAIN`). Receitas passaram a ser registradas uma a uma, sem derrubar o plugin.
- **Lista de biomas durante a criação do mundo.** O `vanillaBiomeProvider()` ainda não existe nesse momento;
  agora a lista vem da tag `#minecraft:is_overworld`.

## Depende do cliente Minecraft (não dá para testar com robô)

- Aparência dos modelos e ícones. As renderizações prévias dos 32 modelos estão boas, mas faltam a luz e a escala no jogo.
- **Para onde os modelos olham.** O item display gira 180° no cliente; o padrão `criaturas.girar-modelo: 180`
  compensa isso. Se aparecerem de costas, use `0`.
- Altura de quem senta (`moveis.ajuste-assento`).
- Cores de céu, neblina, água e folhas, as partículas e a música dos biomas.
- Vinheta vermelha da Lua de Sangue (a borda virtual foi enviada).
- Fluidez da montaria guiada pelo servidor (a posição foi verificada; a sensação, não).

## Atualização: criaturas com ossos e blocos novos (robôs 56/56)

- 15 criaturas com ossos: cada uma nasce com o número certo de partes (tigre 7, cabra 7, grifo 9, rastejador 10,
  colosso 6, sapo 6; no 26.3: grifo + colosso + fênix = 20), as partes se mexem quando o bicho anda e somem quando ele morre.
- Criaturas que nascem sozinhas em terra nova: 17/17 com o modelo junto.
- Blocos: colocar vira o estado certo; trocar o bloco de baixo ou pôr cabeça em cima não estraga (o plugin corrige);
  clique direito não afina; quebrar devolve o item.
- Bugs achados e corrigidos: escaravelho sobre traça (sumia dentro da pedra), placa de proteção cancelava o próprio bloco novo,
  mini-chefe raro virava 100% das trocas em biomas sem outras opções (agora compete com o mob vanilla e é 1 por área),
  mensagem de morte com nome da criatura sem dar nome à entidade (evita o servidor registrar cada morte).
- No 26.x as regras de jogo mudaram de nome (`spawn_mobs`, `advance_time`); o teste já usa os novos.

Depende do cliente: o sentido do giro e a suavidade das partes (interpolação de 3 tiques), a cara dos blocos e das texturas.
