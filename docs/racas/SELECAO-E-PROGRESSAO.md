# Apresentação, perfis e evolução pela vila

## Pedido e escopo

Antes de implementar os novos kits completos, o jogador pediu que clicar na
cabeça de uma raça mostre forças e fraquezas antes das skins; pediu também
perfis como tanque e assassino no Minecraft e um PDF com personagens e
armas nos três tiers. Confirmou que as habilidades **de raça e de classe**
devem estar disponíveis desde o início e que a vila também deve melhorar
**recargas e controles**, além da potência.

Os dados anteriores foram reaproveitados. A nova apresentação está em
[REINOS-PERSONAGENS-E-ARMAS.pdf](REINOS-PERSONAGENS-E-ARMAS.pdf), com fonte
em [apresentacao.json](apresentacao.json). O compêndio original continua
disponível como registro da conversa anterior.

## Fluxo no Minecraft

1. Clicar na cabeça do menu ou na figura do Salão abre **Conheça a raça**.
2. A ficha traz perfil, vida base, pontos fortes, pontos fracos e evolução
   das habilidades. Os textos de forças/fraquezas usam os dados da raça
   efetivamente implementada na versão, sem anunciar poderes futuros como
   se já estivessem funcionando.
3. **Continuar: escolher aparência** abre o provador, ou o menu de skins se
   o provador estiver desativado. Voltar do menu de aparência retorna à ficha.
4. Abrir a ficha não grava `Jogador.raca`, sexo, variante ou classe. Esses
   campos continuam sendo definidos pelo fluxo existente de escolha.
5. A lista possui filtro por perfil. O perfil aparece também na descrição
   das figuras do Salão e não impõe classe, arma ou equipamento.

A lista comporta 21 raças sem cortar a vigésima entrada. Consultar a ficha
de uma raça ocupada é permitido, mas a continuação fica bloqueada. A
disponibilidade é conferida novamente antes do provador, mantendo as
checagens já existentes na confirmação da aparência.

O catálogo de perfis cobre 20 raças, com o nome visível **Gigante** e o
identificador legado `MEIO_GIGANTE` preservado. A versão de código usada
como base tem 15 raças implementadas; as cinco novas não foram cadastradas
como escolhas jogáveis sem os seus kits e modelos. O PDF apresenta o design
das 20, distinguindo propostas de recursos já implementados.

## Curva inicial de evolução

Todas as três habilidades de classe ficam acessíveis sem exigir nível
pessoal ou nível mínimo do reino. Os poderes raciais existentes já estavam
disponíveis ao concluir a origem; agora recebem a curva comum. Sem reino,
usa-se o Acampamento. Evolução acima de Reino mantém o teto deste patamar.

| Vila | Potência | Duração | Tempo de recarga |
| --- | ---: | ---: | ---: |
| Acampamento | 100% | 100% | 100% |
| Vila | 110% | 105% | 95% |
| Cidade | 120% | 110% | 90% |
| Fortaleza | 130% | 115% | 85% |
| Reino | 140% | 120% | 80% |

Exemplo: 8 de dano → 11,2 no Reino; controle de 1,5 s → 1,8 s;
recarga de 15 s → 12 s. É uma curva inicial para balanceamento, não uma
comprovação de equilíbrio em PvP. Fraquezas, vida base, corpo, imunidades,
alcances e gatilhos não são multiplicados automaticamente.

`ProgressaoHabilidades` centraliza os multiplicadores. Em `Habilidades`,
dano direto, curas numéricas, projéteis de habilidade, invocados, benefícios
e controles recebem a evolução. Benefícios de escudo de poção mantêm a
quantidade original e evoluem pela duração e recarga; o amplificador de
poções não é promovido automaticamente. Cura completa continua limitada à
vida máxima. Efeitos instantâneos de um tick continuam instantâneos.

Em `Poderes`, duração de controle, janelas de preparação do poder, dano,
bônus ofensivos quantificados e limites de cura recebem a evolução. A
penalidade de receber dano durante a fúria orc e as fraquezas raciais não
são apagadas. Capuzes solares não são concedidos no início.

Talentos, proteções de combate, recargas persistidas e registro de uso da
aventura foram preservados. Seus modificadores se combinam com o fator da
vila; não foram substituídos por mapas temporários. A curva não promove
automaticamente o tier de uma arma. Os novos kits ainda precisam usar a
mesma política quando forem implementados.

## Integração e verificação

A mudança foi preparada sobre `claude/mundo` em `58ffcb2`, que contém
Vampiro, Múmia, seleção exclusiva e os sistemas atuais. Não substituir
`Menus`, `Regras`, `Habilidades` ou `Poderes` por versões da base antiga.
As alterações locais de arquitetura foram preservadas e não entram nesta
mudança. A publicação usa branch separada para revisão e integração.

Foi compilado um snapshot dessa base com os arquivos alterados, usando
Java 25 / Paper 26.3. A suíte contém 50 testes; o teste que exigia bloquear
habilidades no Acampamento foi atualizado para a regra solicitada. Foram
acrescentadas verificações de cobertura dos perfis, alias de Gigante,
texto do menu, acesso imediato, progressão e limites dos multiplicadores.

O PDF foi lido de volta, com checagem das 20 fichas, dos 60 tiers e das
43 páginas, além de inspeção visual de páginas renderizadas. Essas páginas
são do PDF; não são capturas de um Minecraft com a funcionalidade instalada.

Ainda falta validar no cliente real, em servidor descartável:

- Cabeça → ficha → provador/skins, voltar e fechar, com e sem pack.
- Raça ocupada, escolha simultânea e desconexão durante a origem.
- Filtros com perfis vazios e todas as raças liberadas na configuração.
- Habilidades 1–3 no Acampamento e sem reino; efeitos dos cinco níveis,
  aliados, PvP, escudos, projéteis e invocados.
- Reinício e troca de classe sem apagar ou contornar recargas persistidas.

Não foi gerado ou instalado JAR final, nem alterado um mundo de produção.
A restrição de integração continua valendo. A conclusão dos 20 kits,
modelos (especialmente a perna única do Saci) e sete propostas de armas
continua separada deste trabalho de apresentação e progressão.
