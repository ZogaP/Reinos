# Projeto conectado ao GitHub

Repositório: https://github.com/ZogaP/Reinos

Criado pelo Miguel como público. A visibilidade não foi alterada pelo assistente. Somente código e recursos do plugin foram enviados: mundos, dados de jogadores, servidor configurado e credenciais ficam fora do Git.

## Pastas dos assistentes

O GitHub agora é a referência compartilhada. O ChatGPT desta conversa trabalha num ambiente separado do Windows; recebe e envia código pelo GitHub. O Cowork usa a pasta local conectada pelo usuário e precisa enviar seus commits para que a outra frente os receba. Conversas e arquivos não enviados não se sincronizam automaticamente.

Clone o repositório numa pasta NOVA de desenvolvimento, fora do servidor de jogo. Para o Cowork:

```
git clone --branch claude/rotina-0.4.2 https://github.com/ZogaP/Reinos.git REINOS-claude
```

Conecte essa pasta ao Cowork. Leia AGENTS.md, CLAUDE.md e docs/INTEGRACAO.md. Importe o patch/código 0.4.2 que já está com o Claude, faça commit e envie para a branch claude/rotina-0.4.2. Não substitua a branch Codex pelo projeto completo 0.4.2.

A versão em desenvolvimento está na branch codex/aventura-0.5.0. A união será feita em integracao/0.5.0 depois da importação da parte Claude. main permanece na base 0.4.1.

## Pacote Git local anterior

O bundle de preparação foi criado antes do repositório online. O GitHub foi inicializado pelo conector e tem uma raiz de histórico diferente. Quem ainda não começou deve clonar DIRETAMENTE deste GitHub; não precisa executar os scripts antigos de criação do repositório.

Se você já começou a alterar um clone do bundle antigo, preserve a pasta e os commits. Exporte a diferença contra a base original e aplique-a numa branch derivada deste GitHub, ou peça ao assistente para importar por comparação. Não use force push para substituir o histórico online.

## Status de entrega

A parte Claude 0.4.2 continua pendente de importação. O checkpoint Codex 0.5.0 compila, mas não é versão pronta para instalar. Pendências e testes estão documentados em INTEGRACAO.md e ESTADO-CODEX.md (na branch Codex).
