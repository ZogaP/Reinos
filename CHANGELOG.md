# Mudanças

## Renaissance R0.5 + A06, em homologação

Ainda não instalada. O número do plugin continua 0.5.0, porque a migração de dados usa esse texto. A versão instalada se confere pelo SHA-256.

### Para os jogadores

- **Construções com ganho por nível.** O lenhador corta até 20% mais rápido. O armazém aceita até quatro baús em anexo.
- **Transporte de verdade.** Pedra e minério vão com o cidadão até um depósito com espaço.
- **Lavouras.** Agricultura em terra e em cúpula submersa, com replantio e entrega.
- **Painel de poderes** ao lado da barra de itens. `/reino poderes` liga e desliga.
- **Painel de construções.** `/reino hut painel` mostra benefício, capacidade, exigência e custo. Só consulta, e nasce desligado no servidor.
- **Contratos.** A Caçada Imperial saiu. Quem estava nela começa o Grande Celeiro do zero.

### Correções

- Depositar e retirar materiais preserva o item exato. Item sem espaço no destino não é debitado.
- Melhoria interrompida por queda do servidor termina sem cobrar duas vezes.
- Tritões conferem o piso durante a travessia.
- Cidadãos tentam outros acessos quando a entrega terrestre trava.

### Dados novos na pasta do plugin

`melhoria-hut.yml` e `estoque-manual.yml` guardam operações em andamento. Entram no backup junto de `dados.yml`, `huts.yml` e do mundo.
