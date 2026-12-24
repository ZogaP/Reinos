# Estúdio REINOS

Interface local para ver, importar, recolorir, versionar, comparar, validar e empacotar os modelos do Renaissance.
Roda só neste computador: atende em `127.0.0.1`, recusa pedidos de outros sites e não envia nada para a internet.

## Abrir

No Windows, dê dois cliques em `abrir-estudio.cmd`. Na primeira vez ele cria um Python isolado nesta pasta e baixa `numpy` e `pillow`.
Pela linha de comando: `python estudio.py [--porta 8790] [--sem-navegador]`.

## O que faz

| Tarefa | Onde |
|---|---|
| Ver em 3D, na mão, vestido e em primeira pessoa | Botões do palco |
| Importar `.bbmodel`, ou `.json` com o PNG | Importar |
| Editar no Blockbench e trazer de volta | Ficha |
| Trocar um material inteiro ou um tom | Cores |
| Rever versões antigas | Versões |
| Ver dois itens ou duas versões lado a lado, com as diferenças | Comparar |
| Baixar sprite, textura, modelo e fonte | Ficha, no fim |
| Procurar arquivos que um pacote esconde de outro | Conferir conflitos |
| Montar um resource pack de teste com os comandos `/give` | Montar pacote |

As coleções publicadas são só leitura. Para mudar um item, leve uma cópia para a oficina: cada alteração vira uma pasta `oficina/<id>/vN`, e nenhuma versão é sobrescrita.

## Limites

- Só aceita cubos, que é o que o Minecraft aceita em modelos de item. Malhas livres do Blockbench são recusadas com o nome do elemento.
- Animações não são importadas. As criaturas animadas continuam nos arquivos-fonte de cada coleção.
- As texturas do projeto precisam estar incorporadas no `.bbmodel`.
- O pacote montado usa o espaço de nomes `reinos_oficina` e não mexe no pacote do servidor. Entrar no jogo de verdade é outro passo, feito pela integração.

## Testes

`python testes.py` importa todos os `.bbmodel` da A02 e confere que o desenho sai idêntico ao modelo publicado, além de versões, cores, giros de UV, grupos girados, recusas, pacote e conflitos.
