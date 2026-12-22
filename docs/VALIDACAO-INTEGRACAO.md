# Validação da integração — 14/12/2026

Branch: `integracao/0.5.0`. Base Codex `99bdea3` e frente Claude `773e5d9`. Integração de desenvolvimento, não é uma versão final para instalar.

## União revisada

- Ciclo de vida de Rotina/Eventos e de Aventura/Poderes/FormaMorcego/Armas/Materiais registrado uma vez; comandos, configuração e versão combinados.
- Build segue a versão do pom e resolve `${project.version}` no plugin.yml. Conferido no JAR: versão 0.5.0, API 26.3.
- Backup inicial inclui dados.yml, obras.yml, eventos.yml e config.yml, antes da migração aditiva.
- Eventos de comércio das caravanas e menus alimentam as missões. Menu de talentos rejeita clique após troca de classe. Poderes ofensivos ignoram manequins e entidades invulneráveis.
- Rotina noturna inclui vampiros; bases dos novos pedestais do Salão são criadas. Modelos das armas adicionados ao pack, referências conferidas por teste.
- Goblin usa BOW com modelo de besta: comportamento de arco, sem besta carregada. Não é confirmação da causa original de set_equipment.
- Teste de vida atualizado para conferir a arquitetura anã. Um assento simples foi acrescentado aos acampamentos raciais; continuam sem palácio de ouro. Interiores são verificados por camas, estantes e baús.

## Ambiente e resultados

Java 25, compilador ECJ 3.43, Paper 26.3 build 277. JUnit Platform 1.11.3. Os testes de servidor rodaram num mundo plano descartável, com geração automática de reinos NPC desligada e obra acelerada. Não usaram o mundo nem os dados do Miguel.

| Verificação | Resultado |
| --- | --- |
| Compilação integral | Passou |
| JUnit: regras, intrigas, pack, XP/talentos, materiais, persistência/migração | 44/44 |
| `reinos verificar` (inclui plantas das 15 raças) | 78/78, 165 estados de bloco |
| `reinos autoteste` | 91/91 |
| `reinos testevida` | 39/39 |
| `reinos testerotina` | 11/11 |

O primeiro teste de vida encontrou três expectativas antigas de arquitetura humana na aldeia anã; foram revistas para a planta racial e o teste foi repetido em mundo limpo. A rotina passou 11/11 nas duas rodadas.

JAR de teste usado no Paper: SHA-256 `995920fda5647c9eefda170bf0252ef384347e8b55e5e3516413664fef5264a3`.

Pack embutido idêntico ao versionado: SHA-256 `9fa3908d1406e40e592de113a31097b4fdfa0ff368b83ac6205606868b5424bf`.

A rede do teste não resolveu discovery.minecraftservices.com e fill.papermc.io; isso limita a validação de autenticação online/consulta de versão. Não houve clientes reais nesta rodada. Os robôs citados pelo Claude não foram executados novamente aqui.

## O que ainda falta

- Geração de assentamentos nos locais próprios de cada raça; a planta de tritão não garante sozinha uma cidade inteiramente submersa.
- Cultivo/coleta marinhos e subterrâneos, integração com a rotina, proteção de árvores decorativas e receitas adequadas.
- Skins próprias de múmia/vampiro; os modelos de cidadão e rei atuais reaproveitam morto-vivo.
- Inspeção no Minecraft dos prédios/interiores, acessórios, armas, livro, talentos, poderes, morcego e fluidez dos corpos com jogadores pela internet.
- Exercitar obra com reinício no meio, pagamento/espera em servidor real de teste, terreno irregular e cavernas, além de balanceamento jogado. Os testes JUnit de pagamento único e YAML não substituem isso.

Não distribuir este JAR de teste como atualização pronta. Atualizações finais devem manter os mundos e os dados e incluir instruções de backup.
