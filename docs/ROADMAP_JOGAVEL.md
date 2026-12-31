# REINOS • Do primeiro atril à abertura pública

Revisão de 28/12/2026 por Codex. [Base auditada](https://github.com/ZogaP/Reinos/tree/ed2393db7912fabe8c63ba852554ba226dca525b) · [A08.1 publicada](https://github.com/ZogaP/Reinos/releases/tag/renaissance-a08.1) · [Plano inicial](ROADMAP.md). O registro de instalação localizado cobre R0.5 + A06. Confirmar a build efetiva antes de anunciar recursos ao público.

## O que já está disponível no GitHub

| Meta original | Evidência e pendência |
| --- | --- |
| R0.2–0.3 • postos e equipes | Registro pelo atril, equipe, baú principal, sala, baú duplo, níveis e remoção de registro. [Guia](RENAISSANCE_HUTS.md). A prévia 3D e a obra física ainda estão no [rascunho](https://github.com/ZogaP/Reinos/pull/82). |
| R0.4 • produção física | [Entregas do Miguel](https://github.com/ZogaP/Reinos/pull/52), replantio, mineração, proteção e retomada. Repetir a jornada com jogadores reais e depósitos cheios. |
| R0.5 • ganhos por nível | [Lenhador e armazém](https://github.com/ZogaP/Reinos/pull/53) e [intervalos de vistoria do construtor](https://github.com/ZogaP/Reinos/pull/64). Rever sede e residência. |
| R0.6 • economia | [Conservação do estoque](https://github.com/ZogaP/Reinos/pull/55) e [telas de gestão](https://github.com/ZogaP/Reinos/pull/76). O pacote chamado R0.6 entregou também fundação e moradias. Pedidos entre postos, prioridade, mínimo reservado e tesouraria integrada ainda precisam de demonstração conjunta. |
| R0.7 • rotina | Moradias e ensaio diário integrados. [Leitos persistentes](https://github.com/ZogaP/Reinos/pull/63) e [retorno dos tritões](https://github.com/ZogaP/Reinos/pull/79) seguem em revisão. Validar sono, alimentação, defesa e recuperação de rota no mesmo ciclo. |
| R0.8–1.0 • abertura | [A08](https://github.com/ZogaP/Reinos/pull/80) acrescenta arte, mobiliário e bandeiras. A numeração artística não comprova conclusão das afinidades e do balanceamento das 20 raças. Há testes de carga e reversão. Faltam aceite humano e ensaio público controlado. |

## Ordem proposta para a equipe

As frentes abaixo usam os registros publicados. Confirmar a posse de cada arquivo antes de editar. Trabalho local de outras sessões não foi verificado.

1. **Codex • Casa do Estoque.** Entregar ao soberano um marcador de armazém na fundação com reposição segura. Escolher entre registrar uma sala existente e construir uma casa. A casa é a entrada do estoque geral. Depósitos vinculados continuam distribuídos. Mostrar ocupação, livre, reservado, em trânsito, pendente e inacessível separadamente. Permitir vincular ou soltar recipientes com confirmação. Conservar baú antigo e permissões. Nunca incluir baú privado automaticamente. Conferir que o mesmo baú duplo conta uma única vez mesmo como principal e anexo. Oferecer um primeiro depósito antes da obra para evitar depender do próprio armazém para construí-lo.
2. **Miguel • trabalhadores.** Medir antes de alterar rendimentos. Mostrar o motivo da pausa e como resolver. Priorizar entrega de carga antes de aceitar outra tarefa, alternar destino quando cheio, preservar sementes e ferramentas. Medir espera sem tarefa, tempo até a primeira entrega, caminhadas sem destino, produção líquida por dia e saldo após reinício. Comparar cinco dias com a mesma semente e população. Separar expediente, sono, falta de insumos e rota impossível.
3. **Felipe e Claude • experiência visual.** Aproveitar o [painel de poderes](https://github.com/ZogaP/Reinos/pull/41) e as [telas de gestão](https://github.com/ZogaP/Reinos/pull/76). Ligar cada aviso a uma ação no menu. Mostrar cabeça do cidadão, ferramenta, carga, destino e motivo da parada. Sinalizar o armazém com placa, caixas e bandeira. Usar texto e ícone juntos, testar com e sem pacote. Conferir o que já entrou antes de retomar [efeitos](https://github.com/ZogaP/Reinos/pull/44).
4. **Equipe • transporte e economia.** O construtor atual debita por bloco no local. Próximo ciclo com pedido, reserva por ordem, retirada, caminhada, entrega e consumo. Cancelar libera somente a reserva não usada. Interromper e retomar entre etapas sem duplicar nem perder itens. Evitar crédito passivo duplicado.

## Ensaio de aceitação antes de abrir

Usar Paper descartável e dois clientes vanilla, soberano e membro. Repetir com pacote recusado. Registrar build, mundo descartável, evidência e resultado por linha. Parar a liberação se houver perda, duplicação, acesso indevido ou dano à construção.

| Cenário | Critério para aprovar |
| --- | --- |
| Primeiro reino | Um jogador novo funda, cadastra casa, atribui trabalhador e localiza a primeira entrega sem comando nem instrução externa. |
| Estoque geral | Testar baú antigo, duplo, barril, depósito cheio, chunk descarregado e baú privado. Reabrir e reiniciar. Permissões e quantidades físicas permanecem. |
| Lenhador | Percorre o bosque, protege uma viga e árvore decorativa, replanta e conserva a carga sem espaço. Liberar uma vaga e conferir uma única entrega. |
| Fazenda | Trigo, batata, cenoura, beterraba e algas. Verificar maturidade, replantio, falta de semente, base de alga, turno e caminho interrompido. |
| Pedreira e oficina | Bloquear três acessos, preservar minério colocado e construção vizinha. Medir entrega e custo real. Testar saída de cidadão em plena carga. |
| Outros ofícios | Observar coleta de frutos, caça e forja até o destino. Distinguir rendimento direto de entrega física. Não anunciar autonomia sem evidência. |
| Obra | Só o autor vê a prévia. Girar, cancelar, interromper após três peças, inserir obstáculo e retomar. Oficina final com 33 madeiras e 13 pedras debitadas. |
| Operação pública | Testar acessos de membro e visitante, proteção, recuperação de cópia, quedas e carga simultânea. Comparar tempos de tique e filas com o controle. Fazer beta fechado antes de divulgar. |

**Receita futura.** Começar com pesquisa de interesse por bandeiras, decorações e aparências opcionais. Evitar vantagem de produção comprada. Antes de cobrar, revisar as regras comerciais vigentes do Minecraft, privacidade, atendimento e reembolso. Abertura e monetização dependem de decisão dos responsáveis.

## Como colaborar

Usar o guia acima por resultado jogável. Cada frente deve registrar no PR o ponto de partida, arquivos em comum, teste, evidência, pendência e quem assume a próxima etapa. Atualizar esta página quando a entrega entrar na linha principal. [Coordenação geral](https://github.com/ZogaP/Reinos/issues/45) · [Menus](https://github.com/ZogaP/Reinos/issues/51).
