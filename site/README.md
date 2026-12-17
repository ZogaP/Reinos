# REINOS — guia visual interativo

Site estático em português, redesenhado a partir do PDF visual e dos
personagens enviados. Não precisa de Node, instalação de pacotes ou backend
para funcionar. As imagens, as skins e o PDF estão incluídos no pacote.

## Abrir

Extraia o ZIP completo e abra `index.html`. Preserve as pastas `assets` e
`downloads` junto dos arquivos HTML, CSS e JavaScript.

Para servir localmente, dentro desta pasta:

```sh
python -m http.server 3090
```

Acesse `http://localhost:3090`. Também pode ser hospedado em qualquer
servidor de arquivos estáticos, inclusive em uma subpasta ou no GitHub Pages.

## O que mudou

- Abertura com personagens alternáveis e as ilustrações originais do guia.
- Galeria com 20 raças, busca que ignora acentos e filtros por perfil.
- Fichas com arte, pontos fortes, fraquezas, armas com tiers interativos,
  arquitetura, referência da versão enviada e download individual de skin.
- Navegação anterior/próxima entre os personagens, fechamento com Escape,
  contenção de foco nos diálogos e navegação por teclado.
- Navegação horizontal e menu de exploração para as ferramentas existentes.
- Comparador de até três raças, quiz, classes, talentos, simulador, reinos,
  diplomacia, biomas, receitas, sobrevivência e comandos preservados.
- Checklist salvo no navegador, cópia do endereço do servidor, download do
  guia e do pacote de skins.
- Layout para celular, tablet e desktop; movimentos reduzidos quando essa
  preferência estiver ativa no sistema.

## Arquivos

- `index.html`: estrutura e navegação.
- `app.js`: interações e renderização das telas.
- `style.css`: estilos de base das ferramentas existentes.
- `visual.css`: composição visual, galeria, fichas e responsividade.
- `data-races.js` e `data-world.js`: dados enviados, preservados.
- `assets/personagens`: 20 ilustrações PNG originais, sem geração de arte nova.
- `assets/skins`: 20 texturas Java 64 × 64 do pacote enviado.
- `downloads`: PDF visual original e pacote original de skins.

O site não consulta o estado do servidor em tempo real. Os dados de v0.5.0
são referência do material fornecido; as propostas do compêndio continuam
identificadas. O redesign não instala nem modifica o plugin Minecraft.

As ilustrações são conceituais, não capturas do jogo. A skin Java padrão
não representa automaticamente os volumes e acessórios dessas ilustrações.
No caso do Saci, o modelo padrão ainda tem duas pernas: representar uma
única perna exige um modelo específico no jogo.

## Verificação

Verificadas 41 condições no Chromium: navegação, filtros, busca, tiers,
fichas, skins, quiz, comparador, ferramentas, clipboard e persistência.
O site foi conferido em larguras de 320, 390, 768 e 1440 pixels.

Os testes funcionais foram executados por HTTP local, sem arquivos ausentes
ou erros JavaScript. A abertura direta por `file://` foi bloqueada pela
política do Chromium deste ambiente e não foi contornada. Em navegadores
com a mesma restrição, use o servidor local acima.

O pacote inclui todos os recursos e não depende de Google Fonts, CDN ou
serviço externo para renderizar as páginas.
