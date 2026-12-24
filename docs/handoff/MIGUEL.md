# Handoff de Miguel

## VeinMiner de homologação — 24/12/2026, 11h18 BRT

- **Responsável e base** — Miguel, `feat/miguel-veinminer-homologacao` sobre `be5184c86ff369afff0dea08ab6d90675ffcebff` de `main`. Código `e69fdb287222310ab0553fb1ae6815b0a0ae8537`, [PR #18](https://github.com/ZogaP/Reinos/pull/18) em rascunho. Sem Issue associada. Os PRs #15 e #16 seguem em outras bases. A frente de pagamentos está no [PR #17](https://github.com/ZogaP/Reinos/pull/17).
- **Entrega** — `VeinMiner.java` e `Utilidades.java`. Fila progressiva e orçamento global, tabela configurável, suporte a materiais e PDC sem assets, proteção territorial, cancela em troca de equipamento, preserva loot e desgaste Paper. A escavação respeita a criação de caminhos e a arma anã com 3×3 tem precedência.
- **Evidência** — Quatro linhas `VEIN_PASS` no Paper 26.3 build 273, Java 25. Quatro jogadores simulados, 50 blocos extras e limite de três operações por tique, uma jazida de 64 blocos com ferramenta inquebrável e a borda com chunk mantido descarregado. Sonda e configuração em `testes/paper/`. Detalhes de execução, compatibilidade e limites em [VeinMiner de homologação](../VEINMINER_HOMOLOGACAO.md).
- **Suíte e CI** — 78/82 na suíte JUnit local desta linha. As três falhas de `RegrasTest` e uma de `PackTest` são conhecidas na base compartilhada. As mesmas quatro falhas foram reproduzidas na base. Nenhum workflow disparou no SHA de código em consulta ao GitHub.
- **Continuação** — Medir a fila e o custo junto de trabalhadores em Paper. Homologar com cliente e validar Fortune, Unbreaking e XP. Verificar integrações externas de proteção antes da distribuição. Nenhum deploy foi realizado.

## Histórico

- **Data e horário** — 23/12/2026, 15h11 BRT (UTC−03).
- **Responsável** — Miguel.
- **Branch e base** — `docs/miguel-protocolo-v1` e `fix/miguel-navegacao-tritoes`, ambas a partir de `f31c25fb63cf223db2973913d12b35c47bc25dea`.
- **Últimos commits de trabalho** — Código [baf7bd0](https://github.com/ZogaP/Reinos/commit/baf7bd0a7fe85f34c13fc0b839b147cda6ecd542). Consolidação inicial dos documentos [7395a3e](https://github.com/ZogaP/Reinos/commit/7395a3eeee005b5042b83d0bf06bb65f23d982dd). Consulte o histórico deste arquivo para o SHA do fechamento.
- **Issue e PRs** — Nenhuma Issue associada localizada. Documentação no [PR #9](https://github.com/ZogaP/Reinos/pull/9), navegação submersa no [PR #10](https://github.com/ZogaP/Reinos/pull/10), em rascunho. A Colônia segue no [PR #8](https://github.com/ZogaP/Reinos/pull/8), com Felipe.
- **Objetivo** — Inspecionar a árvore oficial, registrar o protocolo e corrigir a escolha de posto submerso e a retomada do nado.
- **Arquivos** — `AGENTS.md`, `README.md`, seis documentos em `docs/` e três handoffs. Na branch de código, `CaminhoAquatico.java`, `HabitatCidadao.java`, `Rotina.java`, `Trabalho.java` e `CaminhoAquaticoTest.java`.
- **Implementações** — O nado procura posto alcançável, interrompe caminhos obstruídos ou sem avanço e permite nova busca com intervalo limitado. O trabalho submerso em algas, pedreira e forja verifica acesso direto ao alvo, inclusive quando está dentro da distância de interação.
- **Testes executados** — Compilação com Java 25, alvo Java 21 e Paper API `26.3.build.273-stable`. JUnit completo na base 78/82 e no código 82/86. As três falhas de `RegrasTest` e uma de `PackTest` ocorreram nas duas revisões. Os quatro testes novos de navegação passaram. O Maven direto esbarrou na resolução de dependências, então compilação e testes rodaram pelo `javac` e JUnit Console.
- **Validação em servidor de teste** — Paper `26.3-273-main@f9a9898` local e descartável. Um villager tritão ignorou um posto isolado, respeitou o bloqueio e chegou ao posto alcançável quando a passagem reabriu. Log às 15h11 BRT, tique 383, `REINOS_SMOKE PASS`. O ensaio exercitou o movimento submerso sem cliente, escavação ou inventário.
- **Resultado real do CI** — Nenhuma execução de GitHub Actions retornada para o SHA de código ou para o primeiro SHA de documentação. A base compartilhada ainda não contém o workflow do PR #8.
- **Problemas conhecidos e decisões** — A travessia água–ar, as portas de cúpulas e a agricultura seca continuam pendentes. Priorizar também observação do ciclo completo de trabalho e do rendimento ao estoque num reino existente de teste. Nenhum deploy em produção foi executado.
- **Continuação** — Confira o [PR #10](https://github.com/ZogaP/Reinos/pull/10), atualize a base e valide portas operáveis, teto baixo, mudanças de chunk e uma colheita integral conforme [TESTING](../TESTING.md). Depois, modele a transição água–ar em acesso válido e reutilize a colheita existente em `Trabalho`. Antes de tocar estoque ou postos, compare o PR #8 e combine a divisão com Felipe.
