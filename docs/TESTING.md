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
