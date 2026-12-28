# Testes que falhavam às vezes

Medido em 28/12/2026, no GitHub Actions, com Paper 26.3-273. Três causas, todas reproduzidas ou medidas antes da correção.

| Cenário | Causa | Frequência | Depois da correção |
| --- | --- | --- | --- |
| `tridente` | O alvo do teste, um husk, nasce filhote 5% das vezes. O tridente passa por cima dele | Filhote forçado: 10 falhas em 10 | Alvo adulto: 0 em 166 |
| `carga-mista`, lenhador | O lenhador sorteia árvores e às vezes nenhum dos 9 corta uma nos 12 segundos medidos | Cerca de 2%, por cálculo. 1 em 29 observada | 0 em 80 |
| `carga-mista`, entrega agrícola | A comida entra no estoque depois de 15 segundos de caminho, mesmo com o cidadão longe do baú. O teste não aceitava | 4 em 96 rodadas usaram o prazo | 0 em 96 |

## O que mudou nos testes

- **Tridente:** o alvo é sempre adulto. A mensagem de falha mostra altura, posição e projétil.
- **Lenhador:** a medição de desempenho continua com os mesmos 240 tiques. Se faltar a primeira árvore, lavoura ou minério, o teste espera até um minuto a mais, fora dos números.
- **Entrega agrícola:** longe do baú só vale depois do prazo, e no máximo uma das quatro entregas por rodada. Antes do prazo continua sendo falha. O log mostra distância e tempo de cada entrega.

Nenhuma regra do jogo mudou neste PR.

## Para Miguel avaliar

1. **Às vezes o fazendeiro fica parado na passagem.** As quatro entregas por prazo aconteceram a 5,80 blocos do baú, na passagem da cúpula, entre 16 e 21 segundos depois da colheita. As 380 entregas normais levaram em geral 6 segundos. Parece uma espera na porta da travessia do tritão. O jogador não perde comida, mas ela aparece no estoque sem o cidadão chegar.
2. **O prazo de 15 segundos** em `Trabalho.entregarCarga` vale para comida. Minério não tem prazo.
3. **`arvoreNatural` tenta 32 pontos ao acaso.** Em floresta rala, o lenhador pode ficar um tempo parado com árvore perto.
