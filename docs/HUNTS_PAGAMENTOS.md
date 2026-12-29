# Integridade dos pagamentos semanais

> **Nota de 28/12/2026, Issue #49:** documento histórico. A Caçada Imperial foi retirada da proposta Renaissance; não implementar Hunts. As regras de pagamentos já constituídos e os contratos restantes são preservados. As sondas antigas foram adaptadas para verificar a retirada e a integridade de pagamentos de colheita.

O fechamento da Caçada Imperial e dos demais contratos semanais usa o mesmo fluxo de pagamento. A base é o PR [#16](https://github.com/ZogaP/Reinos/pull/16), commit `704afb543e6f4041439bd39fe6b414aab38480ed`. Felipe aprovou a alteração pontual em `Armazem.java` para persistir saldo e recibo.

## Estados persistidos

| Ponto de interrupção | Estado em disco | Ação no reinício |
| --- | --- | --- |
| Antes de persistir a rotação | Rodada e placar anteriores | A rodada pode ser encerrada novamente. |
| Depois da rotação, antes do crédito | Nova rodada e prêmio pendente em `contratos.yml` | Creditar o prêmio identificado pelo UUID da ordem. |
| Depois do crédito, antes da confirmação | Prêmio pendente e recibo em `dados.yml`, junto do saldo | Reconhecer o recibo, preservar o saldo e confirmar a ordem. |
| Depois da confirmação | Recibo e saldo persistidos. Ordem retirada. | Nenhum crédito adicional é necessário. |

Nas transições do prêmio, a gravação prepara o YAML em arquivo temporário no mesmo diretório, sincroniza seu conteúdo, faz substituição atômica e sincroniza o diretório. Se a substituição aconteceu e a sincronização do diretório falhou, a tentativa conserva o par de valores em memória e repete a confirmação antes de retirar a ordem. A gravação normal de `dados.yml` preserva todos os recibos e mantém a mesma durabilidade após o primeiro prêmio.

Comandos e tarefas da economia operam em sequência na thread principal do Paper. O repositório serializa a gravação e o crédito. Uma falha anterior à substituição desfaz apenas o crédito tentado. A recuperação aplica o prêmio ao saldo atual. Ela reconhece o recibo mesmo após um gasto ou após exclusão do reino. A data de fundação impede crédito a um novo reino com o mesmo identificador. Se o reino original estiver indisponível e ainda não houver recibo, a ordem permanece pendente, a próxima rotação aguarda resolução e o console identifica a ordem.

## Compatibilidade e auditoria econômica

Os dois YAML legados abrem sem chaves novas. `campeao` sozinho não identifica um pagamento. Uma perda histórica anterior a esta atualização precisa de conciliação pelos registros disponíveis. Para backup e restauração, preserve `dados.yml` e `contratos.yml` do mesmo ponto, com o servidor parado. Uma versão antiga do plugin descarta os campos novos em seus próximos salvamentos. Homologue o filesystem de destino para substituição atômica e sincronização de diretório antes de usar a build em produção.

O PR #16 já recusa golpe fatal inelegível e deduplica por UUID. Farms, spawners, troca de reino antes do golpe, contas alternadas e rotação administrativa repetida permanecem superfícies de abuso. Monitorar volume de abates por origem do spawn e por jogador, manter acesso restrito a `/contrato girar` e definir regras de elegibilidade e desempate antes de mudar o valor do prêmio. A coleta por NPC e o registro de recompensas coletivas exigem desenho com Felipe.

Para caçadas coletivas, preservar uma única bolsa de recompensa por contrato. Propor rastrear participantes no momento da contribuição com congelamento da afiliação, limitar contribuição repetida e só contar ações vinculadas ao alvo confirmado. Começar com dano efetivo, presença e critérios de encerramento claros. Tratar suporte por objetivos verificáveis em uma segunda etapa. A soma das parcelas precisa respeitar o teto da bolsa e cada entrega terá identidade própria. Esta etapa avalia o desenho e mantém o prêmio atual no tesouro do reino.

## Reproduzir no Paper

Compile `testes/paper/PremioContratoHomologacao.java` com a API Paper e o JAR Reinos. Empacote `testes/paper/premio-contrato-plugin.yml` como `plugin.yml` do JAR auxiliar. Instale ambos em um servidor Paper 26.3 build 273 descartável. Em `plugins/Reinos/contratos.yml`, use `atual: CACADA`, `inicioMs` com o horário atual em milissegundos e `pontos.reino-teste: 3`.

Prepare duas pastas independentes. Faça três partidas em cada pasta, mantendo os dados do cenário entre as partidas. Use `-Dreinos.teste.depoisDoCredito=false` em uma e `true` na outra. A primeira partida bloqueia temporariamente as duas substituições por meio de diretórios no lugar dos YAML e para abruptamente com código 71. As duas partidas seguintes devem registrar `HUNTS_PAGAMENTO PASS` com saldo 1640 antes do crédito ou 1615 depois do crédito, um recibo e nenhum pendente. O caso de 1640 inclui um crédito externo de 40. O caso de 1615 inclui também débito externo de 25. Rode ainda a sonda de abates do [PR #16](HUNTS_R01.md#homologação-reproduzível).
