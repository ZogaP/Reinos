# Painel de poderes: handoff da etapa 1

- **Data:** 28/12/2026, 01:25 (UTC-3)
- **Responsável:** frente de Felipe, sessão Claude
- **Branch:** `feat/painel-poderes`, base `998443f` (`main`)
- **Desenho e plano:** `docs/superpowers/specs/2026-12-28-painel-poderes-design.md` e `docs/superpowers/plans/2026-12-28-painel-poderes.md`
- **Situação:** etapa 1 pronta para Felipe ver. Sem merge e sem instalação no servidor.

## O que existe

Quatro quadrados à direita da barra de itens (à esquerda para canhotos): poder da raça e as três habilidades da classe, com tecla, recarga em segundos e sombra. `/reino poderes` liga e desliga; o padrão está em `painel-poderes.ligado-por-padrao`. Só **Draconiano + Guerreiro** tem ícones; as outras combinações não mostram o painel.

| Parte | Onde |
|---|---|
| Ícones e peças | `scripts/icones_poderes.py` desenha em `arte/painel-poderes/` |
| Fonte `reinos:poderes` e mapa de ícones | `scripts/aplicar_renaissance.py` (`painel_poderes`) gera o zip e `painel_poderes.json` |
| Montagem da linha | `regras/LinhaPainel.java` |
| Quando mostrar e recarga | `servico/PainelPoderes.java` |
| Única saída da action bar | `servico/BarraAcao.java`; no Mundo, `Avisos.java` |

**Regra nova:** ninguém chama `sendActionBar` direto, senão apaga o painel. Use `BarraAcao.enviar(jogador, texto)` ou, no Mundo, `Avisos.enviar`. Um teste cobra isso. As 122 chamadas antigas foram trocadas sem mudar texto nem condição; isso encosta em `Construtor`, `MadeiraSubmersa`, `PostosAvancados` e `PreviaBase`, só na linha do aviso.

## Como acrescentar um ícone

1. Função `raca_<chave>` ou `<classe>_<1..3>` em `icones_poderes.py`, e o nome na lista `ICONES`.
2. `python scripts/icones_poderes.py folha.png`, depois `python scripts/aplicar_renaissance.py` e `--conferir`.

O painel da combinação aparece sozinho quando os quatro ícones existem. Ao mudar a versão do Minecraft, rode `scripts/larguras_fonte.py`.

## Verificado

- **Automático (Windows):** 141 testes, 136 passam. Os 5 restantes (`EntregaEstoqueTest`, `PremioContratoTest`) falham por `ArquivoDuravel` no Windows e dependem do CI.
- **No cliente 26.3**, com Paper 26.3 descartável e os dois plugins: pronto, recarga depois de usar poderes, aviso repetido a cada segundo junto do painel, aviso do Mundo, pão na mão sem painel, liga/desliga, criativo, raça sem ícone, canhoto, recarga mantida após reiniciar. 24 capturas seguidas sem piscar nem sair do lugar.
- **Janelas em escala 3:** 1600x900, 1280x720 e 1024x768 mostram tudo; em 960x720 (320 px de interface, o mínimo do jogo) o último ícone perde metade.
- Evidência: `arte/painel-poderes/evidencia-etapa1.jpg`.

Os poderes foram disparados pelo console do servidor de teste, não pelas teclas, e o aviso de combate foi simulado com o mesmo texto. Não houve teste com vários jogadores, com a fonte Unicode forçada nem com o pack enviado pelo servidor (ele foi instalado direto no cliente).

## Limites

- As teclas desenhadas são as padrão. `/reino poderes` escreve as teclas reais do jogador.
- Indicador de ataque configurado como "barra de itens" ocupa o mesmo espaço do painel (não testado).
- Avisos do próprio Minecraft podem ser cobertos em até 1,5 s.
- A duração da recarga não é salva: depois de reconectar, a sombra recomeça cheia; os segundos continuam certos.

## Próximo passo

1. OK de Felipe na etapa 1.
2. Faltam 19 ícones de raça (18 ativos e o Humano passivo) e 45 de habilidades. O Licantropo precisa mostrar o segundo uso do bote, que funciona durante a recarga.
3. Partículas e sons.

O zip do pack também muda na frente das skins das raças: ao juntar, fique com qualquer versão e rode `aplicar_renaissance.py` de novo.
