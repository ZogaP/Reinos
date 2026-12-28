# Handoff Codex — retirada da Caçada Imperial

- Data: 28/12/2026, 10h20 BRT. Responsável: GPT do Felipe/Codex.
- Branch `fix/codex-remover-cacada-imperial`, base `71af3d07d80a747d4f3a7aa9007dcfb244e0f9e4`, destino main; commit de trabalho `773a3b00180fe3f57fb0600943d4ccf3e9451789`.
- [Issue #49](https://github.com/ZogaP/Reinos/issues/49), [PR #50](https://github.com/ZogaP/Reinos/pull/50) em rascunho; relacionado à [Issue #45](https://github.com/ZogaP/Reinos/issues/45).
- Decisão de Felipe: Huts não são Hunts; não desenvolver caçada de reino. Preservar outros contratos, torneios, caça vanilla/PvE e Huts.
- Arquivos: ContratosTorneio.java, Comandos.java, CacadaContratoHomologacao.java, PremioContratoHomologacao.java e notas históricas HUNTS_R01/HUNTS_PAGAMENTOS.
- Migração: CACADA ativa vira COLHEITA com novo início e pontos descartados; antigas ordens pendentes são preservadas, assim como recibos e campeão. Não recria prêmio da rodada cancelada. Falha na migração suspende operações de contrato até reiniciar. Backup de dados.yml e contratos.yml juntos é obrigatório antes de instalação; restauração em conjunto.
- Validação: consulta de referências dos fontes Java e testes na base; remoção do listener e enum; comparação textual dos métodos de torneio sem diferenças; JavacTask.parse nos quatro arquivos Java sem erros (sem resolução de tipos). A tentativa inicial com opção --release 21 foi rejeitada; repetição com configuração padrão do compilador analisou os arquivos. Não há Maven, Java 25 ou runtime Paper local; JUnit/Paper não executados. Sondas existentes foram adaptadas para validação no CI (nomes históricos preservados para não editar runner do Miguel). CI pendente para o SHA atual.
- Coordenação: sem interseção do diff com #44, #46, #47 e #48 nos arquivos publicados quando consultados. A frente Miguel pode continuar R0.4 sem tocar nos contratos.
- Próximo passo: confirmar compilação e testes de PR, principalmente cenários hunts-abates (agora remoção), hunts-pagamento-antes/depois (agora colheita), estoque-antes/depois e torneio em Paper de teste; validar falha de migração e ordem pendente legada. Comparar resultado por SHA. Não instalar produção sem aprovação distinta.

Produção intacta.
