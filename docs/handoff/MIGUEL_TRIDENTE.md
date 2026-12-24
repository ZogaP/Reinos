# Hotfix do Tridente das Marés

Miguel · 24/12/2026, 17h30 BRT (UTC−03). Branch `fix/miguel-tridente-racial`, base `fix/codex-bila` em `1de3706ac8b44e027edd5552b751003ec00dfad4`. O handoff do #11 registra `f9a8311209bfb5cb513ba93de95e7b296dc08281` como código instalado. Git confirmou a aplicação limpa da mudança de Java em `main` `be5184c` e na integração R0.3.1 `e09be75`. O relato veio do Bila, sem Issue associada. [PR #11](https://github.com/ZogaP/Reinos/pull/11) · [PR #21 em rascunho](https://github.com/ZogaP/Reinos/pull/21) · [Commit de código](https://github.com/ZogaP/Reinos/commit/422e6d1cacd0968fd0167185d05d6c30032d60d7)

## Implementação

- Os estágios I–II eram gerados sem Lealdade. Agora recebem Lealdade I, e III–IV recebem Lealdade III. A correção do item legado preserva modelo, atributos, desgaste, dados persistentes, nome e encantamentos existentes. O caminho de melhoria preserva a Correnteza legada, que é um movimento vanilla.
- O clique de NPC e a abertura de uma interface interrompem a carga. Em baús e portas, o listener nega somente o uso do tridente e mantém o resultado de uso do bloco. No Paper 26.3, `PlayerInteractAtEntityEvent` compartilha os handlers de `PlayerInteractEntityEvent`. Um listener cobre os dois.
- O jogador agacha, mira longe de uma interação e segura e solta o botão de usar. A autorização de arremesso corresponde à mão ativa e é consumida no `PlayerLaunchProjectileEvent`. O Paper dispara esse evento antes do spawn e do consumo. Um cancelamento posterior em `ProjectileLaunchEvent`, como o da sombrinha, também preserva o item.
- O Paper leva a pilha original no projétil e executa o retorno por Lealdade. O plugin recusa a coleta por um jogador com UUID diferente do dono e bloqueia `/arma recuperar` quando o projétil está carregado. O mesmo item fica em órbita quando o inventário está cheio e pode voltar assim que há espaço.

Arquivos de código e sonda em `ArmasRaciais.java` e `testes/paper/{TridenteRacialHomologacao.java,tridente-racial.yml,rodar-tridente-racial.sh}`.

## Evidência e critérios de aceitação

| Cenário | Resultado |
| --- | --- |
| Java 25 e JUnit na linha operacional | 108/108. |
| Clique no NPC principal, menu de missões e pacote de uso alternativo | A interface abriu uma vez. O uso alternativo, inclusive durante agachamento, deixou zero projéteis. |
| Mercador vanilla, baú e porta | Interações abriram normalmente com o tridente na mão. |
| Tridente vanilla e arco racial élfico | Uso padrão confirmado pelo início da carga com o jogador de pé. |
| Lançamento cancelado no `ProjectileLaunchEvent` | O inventário conservou uma unidade e houve zero projéteis. |
| `/arma recuperar` durante voo carregado | Uma unidade em voo, nenhuma unidade criada e materiais intactos. |
| Bloco em terra | Uma unidade retornou com os mesmos encantamentos, dano do item, modelo, atributos e dados persistentes. |
| Entidade submersa, mão secundária e inventário cheio | O projétil atingiu a entidade e permaneceu em voo. Após desconectar, reconectar e liberar espaço, voltou uma unidade. |
| Reinício limpo com o projétil em voo | A primeira instância parou com uma unidade em voo e nenhuma no jogador. A segunda recuperou uma unidade no inventário, com os mesmos dados. |

A sonda executou os handlers de pacotes do Paper 26.3 build 273 com um jogador de servidor e uma conexão em memória. A execução local terminou às 17h29 BRT, com `TRIDENTE_PASS` nos dois processos. Consulte o estado do CI do commit de código. [GitHub Actions](https://github.com/ZogaP/Reinos/actions/runs/51661972368)

## Pendências

- Repetir com o cliente visual 26.3, inclusive NPC com corpo visual e comerciante do REINOS. O robô disponível só suporta protocolo até 26.1.
- Testar encerramento abrupto entre gravações do jogador e da entidade. O retorno atual usa a persistência vanilla do Paper e a proteção do comando só cobre projéteis carregados. A eventual recuperação de um tridente em chunk descarregado ou de armas já perdidas exige tratamento separado.
- `PassivasArmas.varinha` ainda ativa Fada, Gnomo e Kitsune em `RIGHT_CLICK_BLOCK` e cancela o evento inteiro no modo Aventura. A revisão desse conflito é separada. O arco élfico trata flechas em `EntityShootBowEvent`. Nas demais armas raciais, a inspeção do catálogo e dos listeners encontrou o tridente como único caminho de arremesso de equipamento.
- Reproduzir o Paper com `testes/paper/rodar-tridente-racial.sh <runtime Paper 26.3 inicializado> <JAR Reinos> <diretório novo>`, Java 25 e runtime descartável. A branch foi publicada para homologação.

## Complemento para interface aberta

Em 24/12/2026, 17h43 BRT, a validação foi repetida com a janela de missões aberta, o jogador agachado e a mira afastada do NPC. O pacote de uso deixou o tridente desarmado. A autorização e o lançamento consultam também a interface atualmente aberta. Java 25 aprovou 108/108 testes e as duas instâncias Paper repetiram todos os cenários da tabela, inclusive o retorno após reinício limpo. [Complemento do hotfix](https://github.com/ZogaP/Reinos/commit/95086a5a4f2385480bb9d061a8164b31f93b7c0e) · [Checks do PR #21](https://github.com/ZogaP/Reinos/pull/21/checks)
