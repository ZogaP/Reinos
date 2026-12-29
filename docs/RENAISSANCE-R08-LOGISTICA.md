# Renaissance R0.8 — Produção e Logística

Base `ed2393db7912fabe8c63ba852554ba226dca525b`, após a integração #80 e a correção #81. A A08 já contém modelos dos três postos. Os serviços de produção continuam sendo responsabilidade da R0.8. Os limiares abaixo são propostas de teste, com validação por tipo.

| Construção | Nível 1 | Nível 2 | Nível 3 | Nível 4 | Nível 5 |
|---|---|---|---|---|---|
| Sede | Cadastro manual | 1 aviso de pendência | Filtros de ofício | Filtro de logística | Histórico de pendências |
| Residência | Leitos detectados | 1 leito marcável | 2 leitos marcáveis | 3 leitos marcáveis | 4 leitos marcáveis |
| Lenhador vigente | Corte base | −5% | −10% | −15% | −20% |
| Armazém vigente | Sem anexos | 1 anexo | 2 anexos | 3 anexos | 4 anexos |
| Construtor vigente | 100 tiques | 95 | 90 | 85 | 80 |
| Agricultor | 1 zona | 2 zonas | 3 zonas | 4 zonas | 5 zonas |
| Minerador | 1 frente | 2 frentes | 3 frentes | 4 frentes | 5 frentes |
| Ferreiro | 1 fornalha vinculável | 2 | 3 | 4 | 5 |

As zonas licenciam pontos de trabalho físicos. A quantidade produzida continua limitada ao recurso extraído, colhido ou transformado. Leitos marcáveis representam preferência de atribuição em camas válidas, com as capacidades existentes preservadas. A forja futura precisa de receita fechada, insumo, combustível e retirada do resultado físico, inclusive quando a saída do armazém está cheia. A geração aleatória da forja legada não deve ser reaproveitada pelo novo posto.

## Transporte

Manter produtor como origem do lote até que o transporte seja reservado. Uma ordem persistente deve incluir reino, fonte, destino, categoria, quantidade e identificador do recibo. O trabalhador transportador recebe a carga somente após o débito confirmado da fonte. A entrega usa o mecanismo idempotente do armazém. Destino indisponível mantém a carga em trânsito com o mesmo recibo. Começar por transferência entre recipientes de um único reino, com proteção territorial, controle de capacidade e recuperação após desligamento. Uma corrida entre produtor e transportador precisa terminar com um único débito e uma única entrega.

Para experiência, usar entregas confirmadas e registrar a graduação no mesmo commit do recibo. Repetir, dividir ou redirecionar uma carga antiga não deve gerar nova experiência. Manter o contrato das três insígnias da A07 com uma camada de equipamento no corpo já existente. Não prometer bônus de rendimento ao subir de graduação.

## Diagnóstico de rota

Regressão inicial em Paper 26.3-273, 25 trabalhadores, 800 tiques, parede com abertura no meio, inventário disponível e mineração desligada. JUnit 183/183. Houve 20 abandonos por ausência de movimento e zero por desvio sem aproximação. O saldo de 11 colheitas fechou. TPS 19,97, MSPT médio 4,49, p95 11,54 ms. A classificação ocorreu somente ao abandonar, depois da recuperação terrestre original.

O caso da parede orienta medir portas, desníveis, escadas e janelas de obstrução separadamente. A vistoria de casas aprova a geometria da escada, enquanto o tempo de caminho do NPC exige prova em Paper. A sonda de dia normal da integração registra o uso do andar superior, mas uma presença no andar de cima por si só não prova subida: o cidadão também pode nascer ali.
