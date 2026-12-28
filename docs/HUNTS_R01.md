# REINOS — Hunts Evolution R0.1

> **Nota de 28/12/2026, Issue #49:** documento histórico. A Caçada Imperial foi retirada da proposta Renaissance; não implementar Hunts. As regras de pagamentos já constituídos e os contratos restantes são preservados. As sondas antigas foram adaptadas para verificar a retirada e a integridade de pagamentos de colheita.

## Estado auditado

| Área | Implementação e limite |
| --- | --- |
| Progressão e objetivo | A Caçada Imperial faz parte da rotação de `/contrato`. Dura uma semana e pontua por reino. É um ranking de abates, com um ponto fixo por `Monster`, sem metas intermediárias e sem requisitos por bioma, espécie ou patamar. |
| Dificuldade | O valor fixo favorece volume. A base usava `getKiller()`, que pode atribuir um abate ao último jogador mesmo quando a causa final foi outra. Ainda não há regra sobre monstros criados em farms. |
| Recompensa | O primeiro colocado recebe 1.500 coroas no tesouro e o título de Reino Campeão. O desempate e os requisitos para receber prêmio ainda precisam de regra explícita. |
| Persistência | `contratos.yml` guarda rodada, placar, data inicial e campeão. Na base, os abates só alteravam o placar em memória e a rotação era o ponto de gravação. |
| NPC caçador | `Trabalho` já seleciona presas adultas comuns, respeita as zonas e protege animais de curral, nomeados, presos ou domesticados. Exige pelo menos dois animais elegíveis da espécie. Persegue a presa e aplica dano alto em alcance. O crédito de comida e couro é imediato e independe da confirmação da morte. A concorrência do PR #12 abrange `Trabalho` e `EstoqueBau`. |

## Incremento entregue

- A Caçada Imperial aceita o causador do golpe final em Sobrevivência ou Aventura, inclusive por projétil. O abate de um monstro só vale uma vez por UUID na rodada ativa. Ambiente, causadores NPC e Criativo ficam fora da pontuação.
- A gravação atômica de `contratos.yml` persiste o placar e os UUIDs aceitos juntos. Arquivos existentes carregam sem migração. Se a gravação falhar, o abate pode ser processado novamente com o mesmo UUID.
- O encerramento grava a rotação antes de creditar o tesouro. Reabrir o servidor não torna a rodada elegível a um segundo prêmio. Há uma janela entre a gravação da rotação e do tesouro em que uma queda pode interromper o pagamento. Uma transação com identificador registrado junto do saldo fica para a integração de economia. Medir também o custo da gravação síncrona em rodadas longas.

## Contratos e caçadores nos próximos incrementos

1. Manter a Caçada Imperial e pilotar um contrato opcional com criaturas vanilla. Começar por uma espécie, objetivo curto, limite de tempo e uma recompensa fixa após comprovação do último golpe. Definir em teste três patamares de dificuldade por espécie e ameaça, elegibilidade de spawns e desempate do ranking.
2. Dar ao contrato uma chave estável e registrar estados de aceite, progresso, conclusão e pagamento. Vincular a deduplicação à rodada e ao UUID da criatura. Registrar o identificador único de pagamento junto do tesouro para recuperar uma entrega interrompida sem pagar duas vezes.
3. Com Felipe, reservar cada presa para um único NPC por tempo limitado. Revalidar alvo, território e linha de visão antes do golpe. Liberar a reserva ao perder a rota ou o alvo, recuar e escolher outra presa. Entregar comida e couro só após morte confirmada e usar um único caminho de recompensa para evitar somar drops físicos e virtuais.
4. Integrar criaturas e equipamentos do Renaissance por identificadores estáveis quando seus contratos estiverem definidos. Manter objetivos vanilla como opção funcional. O progresso e o pagamento devem depender dos eventos do jogo.

## Homologação reproduzível

No Paper descartável, compile `testes/paper/CacadaContratoHomologacao.java` com a API Paper e o plugin Reinos no classpath. Empacote `testes/paper/cacada-contrato-plugin.yml` como `plugin.yml` do JAR auxiliar. Em `plugins/Reinos/contratos.yml`, configure `atual: CACADA`, `inicioMs` com o horário atual em milissegundos e `pontos.teste-hunt: 3`. Instale o auxiliar ao lado do Reinos e inicie três vezes com a mesma pasta de dados. A sonda desliga cada execução após verificar o resultado.

O ensaio dispara eventos Bukkit controlados com entidades do mundo e causadores de jogador simulados. Verifica abate direto e por projétil, rejeita causas inelegíveis e repete o mesmo UUID antes e depois de reiniciar. Simula falha de escrita para conferir rollback e nova tentativa. No fechamento, verifica o crédito de 1.500 coroas uma vez e a persistência do campeão e do saldo após o segundo reinício.
