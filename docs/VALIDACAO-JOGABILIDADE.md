# Validação de jogabilidade 0.5.0, 15/12/2026

Branch `claude/validacao-jogabilidade`, a partir de `integracao/0.5.0` (`41aeca1`). Feita só em servidores descartáveis, sem o mundo nem os dados do Miguel.

**Não alterados** (frente do Codex): `Vida`, `Trabalho`, `Rotina`, `Construtor`, `PlantaAldeia`, `EstilosAldeia` e habitats.

## Bugs encontrados e corrigidos

| # | Bug | Como apareceu | Correção |
|---|---|---|---|
| 1 | **Trocar de classe no meio do combate era permitido.** Cada classe tem recargas próprias, então a troca dava habilidades "novas" na hora da luta. | Robô bate num zumbi, abre `/origem classe` e troca: "Classe trocada para Arqueiro". | `menu/Menus.java`: troca recusada com "Espere sair de combate para trocar de classe." A primeira escolha de classe não muda. |
| 2 | **Poção nociva arremessada furava a regra de PvP.** Fora de guerra, sem reino, entre aliados ou contra reino pequeno, o veneno pegava. O filtro `fogoAmigo` só olha golpe direto e projétil. | Robô Bia, sem guerra com Ana, arremessa veneno e Ana fica envenenada. | Novo `servico/RegrasPvp.java`, registrado no `ReinosPlugin`, com a mesma regra de `Combate.pode`. |

Detalhes da correção 2:
- **Poção arremessada:** a intensidade fica 0 para quem está protegido, quando a poção tem algum efeito nocivo (categoria HARMFUL).
- **Nuvem persistente:** quem está protegido sai da lista de afetados.
- **Lobo ou gato domesticado:** não morde um jogador que o dono não poderia atacar.
- **Poção benéfica** (cura, regeneração) continua pegando em qualquer um.
- **Monstros comuns** não são protegidos.

## Teste com jogadores-robô: 41/41

`testes/robos/jogabilidade.js`, em Paper 26.1.2 com o mesmo código (`api-version` 26.1), mundo novo. Dois jogadores: Ana (anã engenheira) e Bia (goblin arqueira), sem op.

**Livro e missões**
- `/missoes` envia o livro (pacote `open_book`).
- `origem` dá 100 XP; concluir de novo é recusado, sem XP.
- Missão bloqueada (requisito anterior) é recusada.
- Fundar reino libera `cidadao` (+180).

**Recompensa sem duplicação**
- Entrega parcial (20 de 32 troncos) é recusada e os 20 troncos ficam.
- Com 64 troncos, **cinco cliques seguidos** em "Concluir" pagam **uma vez**: sai uma mensagem e +200 XP uma vez, e saem só 32 troncos.

**XP**
- Total 100 + 180 + 200 = 480.
- Recuperação: Bia, 3+ níveis atrás, ganha 150 pela origem (+50%).
- Zumbi invocado por comando morre sem XP de aventura (anti-fazenda).

**Talentos**
- Nível 5 dá 2 pontos.
- Logo após lutar, o talento é recusado ("em combate").
- O menu abre. Shift-clique de um item do inventário não coloca nada no menu nem some com o item.
- Clique aprende; sem pontos, recusa. Redefinir devolve os pontos.

**Troca de classe**
- Antes de 3 dias: recusada ("daqui a 2d 23h").
- Em combate: recusada (correção 1).
- Fora de combate, depois do prazo: troca.
- A nova classe tem seus 2 pontos. Ao voltar à classe anterior, o talento investido (ritmo 1/3) foi guardado.

**Armas tradicionais**
- A arma chega ao concluir a origem; `/arma` de novo não dá outra.
- Recuperar com a arma no inventário é recusado.
- Melhorar no Acampamento é recusado (pede Cidade).
- A goblin recebe a "Besta de Engenhocas" como ARCO (sem besta carregada).

**Poderes raciais**
- Anã: Pele de Pedra dá Resistência; usar em seguida mostra "recarregando".
- Goblin, Truque Sujo:
  - **sem guerra, não cega a Ana**;
  - **em guerra, cega** (contraprova).

**Restrições de PvP**
- Sem guerra:
  - golpe não tira vida;
  - poção de veneno arremessada não envenena (correção 2);
  - **poção de cura arremessada ainda cura**.
- Bia declara guerra a Pedraforte; em guerra:
  - o golpe tira vida (22 → 19);
  - a poção de veneno pega.

Cada "não pega" tem contraprova de que o arremesso ou o poder acertou: a cura acertou o mesmo alvo, e em guerra o mesmo arremesso e o mesmo Truque fazem efeito. A primeira versão do teste errou o arremesso e foi corrigida antes de valer.

## Regressão (Paper 26.3 build 273, Java 25, ECJ via `compilar.py`)

| Verificação | Resultado |
|---|---|
| `reinos verificar` | 78/78 (165 estados de bloco) |
| `reinos autoteste` | 91/91 |
| JUnit (`mvn test`) | 44/44 |
| Log do servidor durante os testes | sem exceções |

## Não validado aqui (depende do cliente Minecraft 26.3 ou de tempo real)

- **Aparência do livro:**
  - quebra de página, botões clicáveis "[Acompanhar]" e "[Concluir]";
  - acentos e caracteres especiais.
  
  O robô só confirma que o servidor envia o livro.
- **Tenacidade humana** (efeitos negativos 25% mais curtos): no servidor dos robôs (26.1.2) o evento tem outra assinatura e dá `NoSuchMethodError`. Testar no 26.3 com cliente: em humano, `/effect give <humano> minecraft:poison 20` deve durar cerca de 15 s.
- **Descanso por tempo offline** (+5 XP de descanso por hora, teto 240): usa o relógio real, não o `/reinos tempo`. Está coberto por JUnit (`ProgressoTest`); no jogo, precisa ficar 1 h ou mais offline.
- **Especialização e prova de classe:** pedem nível 10 e habilidades 2/3, que só liberam em Vila/Cidade/Reino. Cobertas por JUnit, não jogadas.
- **Demais poderes raciais** (elfo, elfo sombrio, orc, meio-gigante, draconiano, morto-vivo, tritão, licantropo, fada, múmia, vampiro e morcego):
  - passam pelo mesmo `Combate.pode` já exercitado;
  - efeitos visuais, sons e a forma de morcego precisam de olho no cliente.
- **Visual das armas:** modelos 3D das 14 raças e 3 tiers, animação do arco élfico, arco com cara de besta do goblin. Tier 2/3 exige reino Cidade/Reino.
- **Bloqueio de criar ou fundir arma** em bancada e mesa de ferraria. A bigorna **não** é bloqueada (renomear ou consertar continua possível; avaliar se é desejado).
- **PvP indireto não coberto:** TNT/cama/âncora explodidas por jogador, lava/fogo colocados, empurrar para queda. Seguem as regras vanilla.
- **`set_equipment`:** a suspeita da besta carregada continua não confirmada no cliente real.

## Observações (não corrigidas, para decidir)

- `/arma recuperar` fabrica uma arma tier 1 se a pessoa não estiver carregando a própria. Guardar a arma num baú e repetir gera várias armas tier 1 (custo 2 ferros + 8 troncos cada). Não duplica tiers altos.
- O XP de aventura usa o relógio real, e o reino usa o relógio com deslocamento (`/reinos tempo`). Só afeta testes; em produção o deslocamento é zero.
