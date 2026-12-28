# Construções A03

Dez construções, cada uma em cinco níveis no mesmo lote e com a mesma frente (sul, +Z): prefeitura, castelo, armazém, ferraria, serraria, fazenda, mina, quartel, residência e posto subaquático.

```
python gerar.py gerar                      # .nbt, .litematic e manifests, com verificação
python gerar.py folha --saida folha.png    # vista externa de tudo
python gerar.py cortes residencia --niveis 35 --saida corte.png
python datapack.py <mundo descartável>/datapacks   # colocar e conferir no servidor
```

- A 26.3 grava a paleta do `.nbt` com `id`/`properties`; até a 1.21.11 era `Name`/`Properties`. Com a chave errada o jogo coloca só ar, sem avisar. Por isso estes `.nbt` são para a 26.3. O `.litematic` usa os nomes antigos e declara a versão 4671.
- `estruturas/<nome>/<nome>_<nivel>.nbt` serve ao bloco de estrutura, a `/place template` e à API de estruturas do Paper. O `.litematic` serve ao Litematica.
- Cada arquivo ocupa o lote inteiro com ar (água no posto subaquático), para um nível substituir o anterior sem sobras. **Colocar uma estrutura apaga o que estiver no lote.**
- `manifests/<nome>.json` traz tamanho, `camada_do_chao`, entrada, `posto` (lugar livre para o bloco da hut), camas e lista de materiais. As coordenadas são relativas ao lote; some `-canto` para obter a posição dentro do arquivo.
- `kit.py` verifica: blocos e estados existentes na 26.3, nada solto, caminho a pé da entrada ao posto e às camas, e luz interna.
- `jogo.py` lê blockstates e texturas do cliente instalado só para validar e desenhar (`MC_JAR` aponta outro caminho). Nenhum arquivo do jogo entra no repositório.
- `datapack.py` cria `/function reinos_construcoes:colocar` e `:conferir`, que coloca as 50 estruturas e acusa cada bloco diferente. Em 24/12/2026, no Paper 26.3 build 273: 83.441 blocos, nenhuma diferença.

A ideia de níveis no mesmo lote vem da jogabilidade do MineColonies; nenhuma planta, modelo ou código dele foi usado. As estruturas são referência: o plugin ainda não as carrega, e ligar cada uma a uma hut é trabalho da frente de colônias.
