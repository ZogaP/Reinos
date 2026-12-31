# Efeitos dos poderes: handoff

- **Data:** 28/12/2026
- **Responsável:** frente de Felipe, sessão Claude
- **Branch:** `feat/efeitos-poderes` (PR 44), com a `main` `ed2393d` já juntada
- **Situação:** a etapa 1 (Draconiano e Guerreiro) já está na `main`. Este PR traz os outros poderes raciais e as outras 45 habilidades. Estilo aprovado por Felipe em 28/12/2026. Sem merge e sem instalação no servidor.

## O que mudou

Só partículas e sons. Dano, alcance, duração e recarga continuam em `Poderes` e `Habilidades`, sem alteração. O pack não muda.

| Parte | Onde |
|---|---|
| Peças comuns (onda, espiral, feixe, corte, círculo) e quem pode ver | `servico/PincelEfeitos.java` |
| Poderes raciais | `servico/EfeitosRacas.java` |
| Habilidades de classe | `servico/EfeitosClasses.java` |
| Formas, com testes | `regras/FormasEfeito.java` |

Regras do estilo: forma e direção em vez de nuvem solta; o desenho mostra o alcance real; o que nasce em volta do jogador fica abaixo dos olhos; as ondas acompanham o relevo; a animação para se a pessoa sair, morrer ou trocar de mundo. Os itens que giram são `ItemDisplay` não persistentes, retirados no fim e em `limpar()`.

**Quem está invisível.** Toda partícula declara quem pode vê-la (`Vista`):

- `de(quem)`: efeito em volta de alguém. Invisível, só a própria pessoa vê; a regra acompanha a mudança no meio do efeito e vale para jogador oculto por outro plugin.
- `so(quem)`: poder furtivo, nunca aparece para os outros: Elfo Sombrio, Kitsune, marca do Licantropo, preparo do Ladino e do Assassino.
- `TODOS`: marcas em quem foi atingido, projéteis, armadilhas, totens, invocações, o fogo do sopro e a fumaça do Ladino, que já era pública.

Sons que já existiam continuam para todos. Os que nasceram agora só tocam para a própria pessoa enquanto ela estiver invisível.

## Pendência: cinco raças sem poder

**Saci, Anansi, Kitsune, Valhalla e Arbóreo têm nome, descrição e ícone, mas `Poderes.usar` não faz nada para elas** (cai no `default` e não gasta recarga). Confirmado no jogo; já era assim antes deste PR. O painel mostra o ícone sempre pronto. Os efeitos delas já existem em `EfeitosRacas` e passam a tocar quando o poder for implementado. O alcance de 5 blocos da teia de Anansi é provisório: a descrição não diz qual é.

## Verificado

- 184 de 184 testes no Windows.
- Cliente 26.3 com Paper descartável: os efeitos filmados de fora, sem erro no console. Evidências em `arte/efeitos-poderes/`.
- Comportamento: os 19 poderes e as 48 habilidades usados em sequência na versão sem efeitos e nesta, comparando vida e efeitos dos alvos, recarga e invocações. As diferenças foram só de sorteio, IA das criaturas e posição ao fim da corrida. Os golpes de espada divergiram na primeira rodada; repetidos em ambiente controlado, deram 16 de 16 iguais.
- Invisibilidade no cliente: Goblin, Orc e Meio-gigante não mostram nada; o fogo do Draconiano aparece. O cenário `efeitos` do Paper cobre os itens que giram e foi ampliado para todas as raças.

**Não verificado:** os sons não foram ouvidos, só tocados sem erro; vários jogadores ao mesmo tempo; ondas em terreno inclinado; teclas reais.

## Próximo passo

1. Felipe ouvir os sons no jogo.
2. Decidir os poderes das cinco raças.
3. Revisão, merge e instalação, só com OK.
