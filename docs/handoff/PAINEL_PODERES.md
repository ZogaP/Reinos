# Painel de poderes: handoff

- **Data:** 28/12/2026, 01:40 (UTC-3)
- **Responsável:** frente de Felipe, sessão Claude
- **Branch:** `feat/painel-poderes`, base `998443f` (`main`)
- **Desenho e plano:** `docs/superpowers/specs/2026-12-28-painel-poderes-design.md` e `docs/superpowers/plans/2026-12-28-painel-poderes.md`
- **Situação:** visual aprovado por Felipe em 28/12/2026; painel completo para as 20 raças e as 16 classes. `main` (`13202c8`) já juntada na branch. Sem merge do PR e sem instalação no servidor.

## O que existe

Quatro quadrados à direita da barra de itens (à esquerda para canhotos): poder da raça e as três habilidades da classe, com tecla, recarga em segundos e sombra. `/reino poderes` liga e desliga; o padrão está em `painel-poderes.ligado-por-padrao`. São 68 ícones: 20 de raça (o Humano é passivo, sem tecla) e 48 de habilidades. O do Licantropo aparece pronto enquanto houver alvo marcado, porque o bote pode ser usado durante a recarga.

| Parte | Onde |
|---|---|
| Ícones e peças | `scripts/figuras_poderes.py` tem as figuras; `scripts/icones_poderes.py` desenha em `arte/painel-poderes/` |
| Fonte `reinos:poderes` e mapa de ícones | `scripts/aplicar_renaissance.py` (`painel_poderes`) gera o zip e `painel_poderes.json` |
| Montagem da linha | `regras/LinhaPainel.java` |
| Quando mostrar e recarga | `servico/PainelPoderes.java` |
| Única saída da action bar | `servico/BarraAcao.java`; no Mundo, `Avisos.java` |

**Regra nova:** ninguém chama `sendActionBar` direto, senão apaga o painel. Use `BarraAcao.enviar(jogador, texto)` ou, no Mundo, `Avisos.enviar`. Um teste cobra isso. As 122 chamadas antigas foram trocadas sem mudar texto nem condição; isso encosta em `Construtor`, `MadeiraSubmersa`, `PostosAvancados` e `PreviaBase`, só na linha do aviso. Ao juntar a `main`, os dois avisos do `MenuHuts` novo passaram pela mesma troca.

## Como acrescentar ou mudar um ícone

1. Entrada `raca_<chave>` ou `<classe>_<1..3>` em `figuras_poderes.py`: fundo, paleta e desenho em letras. Os testes cobram os quatro ícones de toda combinação e que nenhum se repita.
2. `python scripts/icones_poderes.py folha.png`, depois `python scripts/aplicar_renaissance.py` e `--conferir`.

Ao mudar a versão do Minecraft, rode `scripts/larguras_fonte.py`.

## Verificado

- **Automático (Windows):** 144 de 144 passam. O CI Linux do PR também passou.
- **No cliente 26.3**, com Paper 26.3 descartável e os dois plugins: pronto, recarga depois de usar poderes, aviso repetido a cada segundo junto do painel, aviso do Mundo, pão na mão sem painel, liga/desliga, criativo, canhoto, recarga mantida após reiniciar. 24 capturas seguidas sem piscar nem sair do lugar.
- **Janelas em escala 3:** 1600x900, 1280x720 e 1024x768 mostram tudo; em 960x720 (320 px de interface, o mínimo do jogo) o último ícone perde metade.
- **Todos os ícones no jogo:** 20 combinações cobrindo as 20 raças e as 16 classes, cada ícone comparado com o arquivo original.
- **Licantropo:** pronto com o alvo marcado, recarga depois do bote e recarga quando a marca vence.
- **Pack enviado pelo servidor**, sem instalar nada no cliente.
- Evidências: `arte/painel-poderes/evidencia-etapa1.jpg` e `evidencia-todas.jpg`.

Os poderes foram disparados pelo console do servidor de teste; as teclas não foram testadas de forma controlada. O aviso de combate foi simulado com o mesmo texto. Não houve teste com vários jogadores nem com a fonte Unicode forçada.

## Limites

- As teclas desenhadas são as padrão. `/reino poderes` escreve as teclas reais do jogador.
- Indicador de ataque configurado como "barra de itens" ocupa o mesmo espaço do painel (não testado).
- Avisos do próprio Minecraft podem ser cobertos em até 1,5 s.
- A duração da recarga não é salva: depois de reconectar, a sombra recomeça cheia; os segundos continuam certos.

## Próximo passo

1. Partículas e sons dos poderes.
2. Revisão, merge e instalação, só com OK.

O zip do pack também muda na frente das skins das raças: ao juntar, fique com qualquer versão e rode `aplicar_renaissance.py` de novo.
