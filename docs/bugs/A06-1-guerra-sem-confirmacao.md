# Guerra contra reino NPC sem confirmação

**Situação:** possível bug, visto no código em `71af3d0`. Não reproduzido em jogo.

Ao falar com o rei NPC, abre `Menus.abrirDiplomacia`. O slot 40 chama `declararGuerra` no primeiro clique. O menu de `/diplomacia` (`DiplomaciaGui`) pede dois cliques para a mesma ação.

**Efeito:** um clique errado do soberano inicia a guerra, tira 30 de reputação e avisa o servidor. Membros comuns já são barrados.

**Reproduzir:** soberano, rei NPC em relação neutra, clicar uma vez na espada de ferro.

**Sugestão:** a mesma confirmação de `DiplomaciaGui`.
