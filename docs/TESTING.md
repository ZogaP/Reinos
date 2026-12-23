# Validação do REINOS

## Automação local

Use Java 25 com Paper 26.3 e anote o SHA testado. Para compilar e executar a suíte JUnit da raiz:

```bash
mvn --batch-mode --no-transfer-progress test
```

O caminho alternativo histórico usa ECJ e as bibliotecas de um Paper 26.3 de teste já inicializado:

```bash
python testar.py --java /caminho/java25/bin/java --libraries /caminho/paper-teste/libraries
```

Se precisar validar o empacotamento de desenvolvimento, use `mvn verify` ou o script `compilar.py` com as mesmas opções. O ReinosMundo tem POM separado. Use `mvn -f mundo/pom.xml verify` quando alterar o módulo ou sua integração. Para produção, siga autorização própria de instalação. [Guia do Mundo](../mundo/README.md)

## CI

Confirme se o workflow está presente na árvore do PR, se houve execução e o SHA ao qual pertence. O [PR #8](https://github.com/ZogaP/Reinos/pull/8) introduz Maven `verify` para o plugin raiz no workflow. Consulte status e conclusão em [Actions](https://github.com/ZogaP/Reinos/actions). Quando não houver execução, registre a ausência. Resultados de outro SHA servem como referência histórica.

## Paper descartável

1. Crie um servidor separado com Paper 26.3, Java 25 e cópia de teste sem dados privados. Instale somente os builds necessários e anote versões, SHA, plugins carregados e seed.
2. Use `/reinos verificar` e `/mundo verificar` para inspeção inicial. `/reinos autoteste`, `/reinos testevida` e `/reinos testerotina` alteram o mundo. Reserve cópias descartáveis para eles.
3. Em um reino tritão, acompanhe cidadão indo a um alvo em água aberta, num corredor com desvio, por uma abertura vertical e diante de uma obstrução. Coloque e remova o bloqueio durante a rota. Observe movimento real, chegada, retomada e colisões.
4. Na cúpula seca, teste entrada e saída por acesso válido, porta que possa operar, vidro contínuo e rota sem retorno. Para agricultura, valide maturidade, replantio e quantidades de cada cultivo no estoque. Teste baú cheio e preserve áreas privadas.
5. Recarregue chunks e reinicie. Confira identidade, gravidade, posição e estado das tarefas dos cidadãos, além de inventário e persistência. Compare um reino terrestre com os mesmos testes aplicáveis.
6. Registre esperado e observado, console, falhas, tempo de tick e evidência no cliente. Para mundos existentes, valide em uma cópia e confirme restauração do backup.

[Roteiro de jogabilidade](VALIDACAO-JOGABILIDADE.md) · [Roteiro de integração](VALIDACAO-INTEGRACAO.md) · [Testes com bots](../testes/robos/README.md) · [Roteiro visual de Felipe](TESTE-FELIPE.md)

## Cenário de regressão do nado

No [PR #10](https://github.com/ZogaP/Reinos/pull/10), foi executado um cenário local em Paper 26.3, build 273, com um villager associado a um reino tritão. A área tinha dois blocos livres de altura, piso e teto de vidro, um corredor aquático em L e dois postos elegíveis no raio do alvo. Apenas um posto era conectado ao corredor.

1. Peça uma rota submersa enquanto ambos os postos existem e inicie o deslocamento.
2. Bloqueie o corredor à frente do villager com vidro nos dois blocos de altura. Confira que o cidadão não atravessa.
3. Recoloque a água e repita o pedido de rota ao mesmo alvo. Confira que o cidadão chega ao posto conectado, mantendo o isolado intocado.
4. Para estender a validação ao ciclo completo, atribua uma profissão real, confirme a colheita do bloco maduro e compare o inventário de estoque antes e depois.

A execução verificou a escolha entre postos, o bloqueio durante a rota e a chegada depois de reabrir. O resultado local consta no [handoff](handoff/MIGUEL.md).

## Homologação da agricultura e dos serviços dos tritões

A preparação da build combinou o PR #10 com o estado `2969dd1` do PR #8 numa árvore isolada. Use Java 25 e Paper 26.3 build 273. Instale os JARs de Reinos e ReinosMundo somente no servidor descartável.

- Crie um corredor com dois blocos de altura ligando um trecho inundado e um recinto coberto com piso seco. Use primeiro uma porta de ferro fechada. Após constatar que uma tarefa de colheita não atravessa essa porta, substitua por uma de madeira e confirme retomada, abertura e retorno do mesmo cidadão.
- Prepare quatro canteiros maduros e mantenha o baú do reino no trecho inundado. Com cota de 100% e sem geração passiva durante a medição, acompanhe o agricultor levando a carga. Valide idade zero nas quatro culturas e sete unidades de comida no baú. Depois habilite um cultivo marinho de dois blocos, confirme a base preservada e a oitava unidade.
- Abra uma ampliação já paga em 0/60 com uma moradia detectada para vistoria, população e lealdade suficientes. A primeira vistoria deve mostrar 1/60 com as mesmas oito unidades no baú. No cenário automatizado, aplicou-se a aceleração administrativa só após a primeira unidade, para completar a transição ao nível 2 em menos ciclos.
- Após alcançar Vila, reinicie com encerramento limpo e confira o nível 2, os oito itens da categoria comida e o UUID do mesmo agricultor. O ensaio descartável confirmou os três.
- Na homologação do Bila, use os requisitos reais de construções, missão e lealdade, além do baú, dos cidadãos e da ampliação já paga que constarem na cópia. Anote os valores e a mensagem diagnóstica de `/reino requisitos` antes e depois do primeiro serviço. Use uma cópia independente de mundo e de `plugins/Reinos` e `plugins/ReinosMundo`.

[Handoff da revisão testada](handoff/MIGUEL.md)
