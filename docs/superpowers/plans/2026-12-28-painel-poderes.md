# Painel de poderes, etapa 1: plano

**Goal:** painel com Draconiano + Guerreiro funcionando, visto no cliente 26.3.
**Architecture:** o gerador do pack cria a fonte `reinos:poderes` a partir de PNGs e escreve o mapa `painel_poderes.json`. `PainelPoderes` decide o que mostrar; `BarraAcao` é a única porta da action bar e junta aviso + painel numa linha de largura fixa.
**Spec:** `docs/superpowers/specs/2026-12-28-painel-poderes-design.md`

## Restrições

- Sem mudar regra de jogo; a troca de `sendActionBar` é mecânica.
- Ícones em `arte/painel-poderes/`, nunca só no zip. `aplicar_renaissance.py --conferir` precisa passar.
- Sem push na `main`, merge ou instalação.

## Review Focus

- Aviso repetido a cada segundo (combate, sol) não apaga nem empurra o painel.
- `adiantarRecarga` encurta a recarga: a sombra continua coerente.
- Trocar de raça ou classe no meio da recarga não mostra número velho.
- Sair do servidor limpa o estado; aviso vindo de outra thread não quebra.
- Criativo, espectador, morto ou sem origem: nada de painel.

## Tarefas

- [x] 1. `scripts/icones_poderes.py` desenha PNGs em `arte/painel-poderes/`; `aplicar_renaissance.py` gera fonte, texturas e `painel_poderes.json`. Teste: `PainelPoderesTest` confere que todo glifo do mapa existe na fonte e todo PNG existe no zip.
- [x] 2. `regras/LinhaPainel` (puro): `largura(Component)`, `espaco(int)`, `montar(aviso, painel, larguraPainel, canhoto)`. Testes: largura total igual à do aviso; posição do painel independe do aviso.
- [x] 3. `servico/PainelPoderes`: `segundos(ate, agora)`, `quadro(ate, total, agora)`, `mostrar(...)`, `alternar(pl)`. Testes de recarga e visibilidade.
- [x] 4. `servico/BarraAcao.enviar(Player, Component)` e troca de todas as chamadas nos dois plugins. Teste: nenhum `sendActionBar` fora da `BarraAcao` e da reserva do Mundo.
- [x] 5. Servidor descartável + cliente: capturas pronto, recarregando, com aviso, canhoto, tela estreita.
- [x] 6. PR em rascunho e handoff.
