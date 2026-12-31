# Renaissance R0.5 — Benefícios dos níveis das Huts

Primeiro incremento da [Issue #45](https://github.com/ZogaP/Reinos/issues/45). O cadastro atual persiste níveis de 1 a 5, vínculos, área e inventários. O incremento aplica um ganho de produção ao lenhador e permite ampliar a capacidade física do armazém.

## Primeiro incremento

| Nível | Lenhador vinculado | Armazém registrado |
| --- | --- | --- |
| 1 | Duração atual do trabalho por árvore. | Mesma área e recipientes atuais. |
| 2 | 5% a menos no tempo de corte. | Pode vincular um recipiente em um anexo contíguo aprovado. |
| 3 | 10% a menos no tempo de corte. | Pode vincular até dois recipientes no anexo. |
| 4 | 15% a menos no tempo de corte. | Pode vincular até três recipientes no anexo. |
| 5 | 20% a menos no tempo de corte. | Pode vincular até quatro recipientes no anexo. |

Os percentuais e limites desta tabela foram aprovados para o primeiro incremento. O bônus de produção se aplica à etapa de corte de um trabalhador vinculado, com os mesmos limites de área, seleção de árvores, replantio, carga e entrega. O ganho deve aparecer na quantidade de ciclos concluídos por minuto, sem multiplicar itens por árvore. O tempo de deslocamento continua afetando o rendimento real.

A capacidade extra vem de recipientes colocados pelo jogador e vinculados pelo atril. O anexo precisa ser contíguo, ficar no território e passar pela validação de proteção e sobreposição. Um baú duplo consome uma vaga de recipiente e soma seus espaços físicos uma vez. Todos os recipientes previamente vinculados dentro da área continuam acessíveis. O menu deve mostrar o benefício atual, o benefício seguinte, o custo e o espaço utilizável que já está disponível.

## Critérios de aceite

- Compare o tempo de corte nos níveis 1, 2 e 5 com o mesmo trabalhador, terreno e árvore. Conte toras e replantios e verifique que o estoque cheio continua interrompendo a entrega no ponto esperado.
- Compare dois armazéns idênticos antes e depois de permitir o primeiro recipiente adicional. Confira capacidade, permissão sobre o anexo, limite de vínculos, baú duplo e conservação das pilhas.
- Abra um arquivo de huts anterior à R0.5, mantenha seus IDs, níveis, equipes e baús e confirme os efeitos após reinício. Uma melhoria em andamento deve aplicar o benefício só depois do pagamento confirmado. Exercite repetição do clique e falhas entre pagamento e gravação do nível.
- Compare a manutenção de rotas, orçamento por tique e MSPT com a carga mista da R0.4. Prefira ajustar a duração do trabalho e a capacidade dos inventários antes de aumentar a concorrência de trabalhadores.

Depois do primeiro incremento, a residência pode ampliar a capacidade de moradores conforme leitos válidos. A construtora pode reduzir o tempo de construção conforme equipe e materiais disponíveis. A sede pode habilitar ampliações conforme os requisitos vigentes do reino. Esses tipos entram após definir seus vínculos e limites reais, sem iniciar nova logística nesta etapa.

## Contrato para a A06

`HutsJogo.progresso(Dados.Reino, Hut)` retorna `ProgressoHut`, uma leitura imutável da construção registrada. A divisão com a interface foi registrada na [Issue #51](https://github.com/ZogaP/Reinos/issues/51#issuecomment-8152324055).

| Dado | Significado |
| --- | --- |
| `atual` | Nível e benefícios vigentes. O corte usa a redução percentual e o armazém usa o limite de anexos. |
| `proxima` | Opcional vazio no nível 5. Quando presente, traz os benefícios seguintes, categoria e quantidade do custo, madeira disponível, nível mínimo e nível atual do reino e existência de pagamento pendente. |
| `proxima.comGanho()` | Falso quando o próximo nível não muda nada no jogo. Hoje vale para Sede, Residência e o Lenhador de reino tritão. O menu e o comando recusam antes de cobrar. A resposta vem de `Beneficios.ganhaAoSubir`, que deve incluir cada ganho novo. |
| `proxima.disponivel()` | Verifica condições econômicas e de nível do servidor. A ação ainda valida soberania e se o registro continua igual ao que a tela abriu. |
| `anexosVinculados` | Vagas de anexo já ocupadas. Um baú duplo é um recipiente e ocupa uma vaga. |
| `recipientesAcessiveis`, `vagasFisicas` e `vagasLivres` | Contagem de recipientes e slots físicos carregados e utilizáveis. |

O prazo do corte é fixado no começo de cada corte e a conclusão antecipada é verificada no servidor. Cada tronco continua sendo retirado de um bloco real e entra na carga do cidadão. O armazém usa o vínculo existente de recipientes, com um grupo persistente para as partes de cada anexo. Para aprovar um anexo pelo atril, vincule um recipiente que toque horizontalmente a área original. O serviço verifica território, proteção, sobreposição e limite do nível.

A melhoria registra uma ordem antes de debitar. A baixa física grava o recibo no mesmo estado persistido do recipiente e a baixa virtual grava o recibo com o saldo. Após o pagamento, o nível é gravado em `huts.yml`. No reinício, recibos já registrados impedem nova cobrança e permitem concluir a ordem. Se faltar um recipiente necessário para retomar, o pagamento fica pendente e a mensagem do servidor identifica o depósito.
