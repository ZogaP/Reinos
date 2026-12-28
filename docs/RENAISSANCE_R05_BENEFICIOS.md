# Renaissance R0.5 — Benefícios dos níveis das Huts

Preparação para a próxima etapa da [Issue #45](https://github.com/ZogaP/Reinos/issues/45). O cadastro atual persiste níveis de 1 a 5, vínculos, área e inventários. O primeiro incremento funcional deve dar ao jogador um ganho verificável de produção no lenhador e de capacidade física no armazém.

## Primeiro incremento

| Nível | Lenhador vinculado | Armazém registrado |
| --- | --- | --- |
| 1 | Duração atual do trabalho por árvore. | Mesma área e recipientes atuais. |
| 2 | Proposta de 5% a menos no tempo de corte. | Pode vincular um recipiente em um anexo contíguo aprovado. |
| 3 | Proposta de 10% a menos no tempo de corte. | Pode vincular até dois recipientes no anexo. |
| 4 | Proposta de 15% a menos no tempo de corte. | Pode vincular até três recipientes no anexo. |
| 5 | Proposta de 20% a menos no tempo de corte. | Pode vincular até quatro recipientes no anexo. |

Os percentuais e limites são parâmetros de homologação para ajustar com Felipe. O bônus de produção se aplica à etapa de corte de um trabalhador vinculado, com os mesmos limites de área, seleção de árvores, replantio, carga e entrega. O ganho deve aparecer na quantidade de ciclos concluídos por minuto, sem multiplicar itens por árvore. O tempo de deslocamento continua afetando o rendimento real.

A capacidade extra vem de recipientes colocados pelo jogador e vinculados pelo atril. O anexo precisa ser contíguo, ficar no território e passar pela validação de proteção e sobreposição. Um baú duplo consome uma vaga de recipiente e soma seus espaços físicos uma vez. Todos os recipientes previamente vinculados dentro da área continuam acessíveis. O menu deve mostrar o benefício atual, o benefício seguinte, o custo e o espaço utilizável que já está disponível.

## Critérios de aceite

- Compare o tempo de corte nos níveis 1, 2 e 5 com o mesmo trabalhador, terreno e árvore. Conte toras e replantios e verifique que o estoque cheio continua interrompendo a entrega no ponto esperado.
- Compare dois armazéns idênticos antes e depois de permitir o primeiro recipiente adicional. Confira capacidade, permissão sobre o anexo, limite de vínculos, baú duplo e conservação das pilhas.
- Abra um arquivo de huts anterior à R0.5, mantenha seus IDs, níveis, equipes e baús e confirme os efeitos após reinício. Uma melhoria em andamento deve aplicar o benefício só depois do pagamento confirmado. Exercite repetição do clique e falhas entre pagamento e gravação do nível.
- Compare a manutenção de rotas, orçamento por tique e MSPT com a carga mista da R0.4. Prefira ajustar a duração do trabalho e a capacidade dos inventários antes de aumentar a concorrência de trabalhadores.

Depois do primeiro incremento, a residência pode ampliar a capacidade de moradores conforme leitos válidos. A construtora pode reduzir o tempo de construção conforme equipe e materiais disponíveis. A sede pode habilitar ampliações conforme os requisitos vigentes do reino. Esses tipos entram após definir seus vínculos e limites reais, sem iniciar nova logística nesta etapa.
