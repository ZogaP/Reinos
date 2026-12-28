# Handoff técnico A02

Destinado a quem vai integrar. Nada aqui está ligado ao servidor nem ao pacote de produção.

## Testar em cinco minutos

1. Copie `resource-pack/REINOS-A02-experimental.zip` para `.minecraft/resourcepacks` e ative no jogo (26.3).
2. Crie um mundo novo, criativo, com comandos ligados. Copie `resource-pack/datapack-teste.zip` para `saves/<mundo>/datapacks` e rode `/reload`.
3. Use as funções abaixo. Elas criam entidades marcadas com `reinos_a02*` e não devem rodar em mundo real, porque os kits limpam o inventário.

| Função | Resultado |
|---|---|
| `reinos_a02:kit_humano` (`anao`, `elfo`, `tritao`) | equipamentos da raça no inventário |
| `reinos_a02:vestir_humano` (idem) | veste o conjunto de armadura |
| `reinos_a02:maos_humano` (idem) | cada arma na mão de um manequim |
| `reinos_a02:mostruario` | as 29 armas no ar |
| `reinos_a02:mostruario_quadros` | contextos de moldura e de item caído |
| `reinos_a02:mostruario_armaduras` | quatro conjuntos vestidos |
| `reinos_a02:mostruario_criaturas` | quatro criaturas montadas |
| `reinos_a02:criaturas_idle` (`andar`, `atacar`, `recolher`, `parar`) | animação de teste |
| `reinos_a02:mostruario_cidadaos` | oito ofícios |

## Formato

- Resource pack 97, datapack 121. Espaço de nomes `reinos_a02`, separado de `reinos` e `reinos_mundo`.
- Cada arma tem `items/<id>.json`: sprite no inventário, modelo 3D no resto, estados de uso para arco, tridente e escudo.
- Armadura: `equipment/<id>.json` com camadas `humanoid` e `humanoid_leggings`, mais elmo 3D com `equippable={slot:"head"}`.

## Armas

O plugin registra armas raciais em `ArmasRaciais.java` (`reinos:armas/<raça>_<n>`). O manifesto traz `arma_racial_do_plugin` quando há correspondência. Para adotar, copie modelo, textura e sprite para o caminho oficial ou aponte `item_model` para o novo id. Atributos e habilidades não foram definidos aqui.

## Criaturas

O servidor já anima ossos com `Esqueleto.java`, um ItemDisplay por osso. Não é preciso Java novo para repouso, andar e atacar.

- Cada manifesto em `manifests/criaturas` traz o fragmento pronto para `catalogo.json` (`integracao_servidor.fragmento_catalogo`) e a chave de modelo `reinos_mundo:rig_<criatura>_<osso>`.
- O osso pai precisa vir antes do filho na lista. A ordem do fragmento já respeita isso.
- `rastejador_cristal` já tem rig no catálogo. Os nomes de osso foram mantidos e há um novo, `queliceras`.
- `ent_guardiao`, `javali` e `caracol_musgo` ainda não têm rig no catálogo.
- `recolher`, do caracol, exige um papel novo no servidor. Sem ele o caracol usa só repouso e andar.

## Cidadãos

- No plugin existem LENHADOR, COLETOR, FAZENDEIRO, CACADOR, MINERADOR, FERREIRO e GUARDA.
- Há arte para cinco: Agricultor (FAZENDEIRO), Lenhador, Caçador, Minerador e Ferreiro. Coletor e Guarda ficaram sem arte nova.
- Construtor, Transportador e Cultivador das Marés são só arte; não existem no plugin.
- A skin vai no manequim e o chapéu 3D pode usar o mesmo caminho dos acessórios atuais (`racas.itemAcessorio`).
- Nenhum comportamento de NPC foi alterado.

## Asset Studio

Requer Python 3 com `Pillow` e `numpy`. Rode em `A02/scripts`:

```
python studio.py lista
python studio.py gerar [filtro]
python studio.py previas [filtro]
python studio.py validar [filtro]
python studio.py componentes
python studio.py variar [id chave=valor ...]
python studio.py duplicatas
python studio.py versoes ["nota"]
python studio.py licencas
python studio.py livro
python studio.py galeria
python studio.py relatorios
python studio.py pacote
```

Exemplo de variação: `python studio.py variar espada_patrulha lamina=21 metal=aco enfeite=bronze guarda=erguida raridade=incomum`.

Para uma peça nova, escreva uma função em `reinos_studio/colecao/<raça>.py` usando `componentes.py` e inclua em `ITENS`. Edições feitas à mão no `.bbmodel` são sobrescritas por `gerar`; para mantê-las, salve com outro nome.

`livro` lê as imagens de referência em `D:/REINOS/references`. `testar_minecraft.py` usa caminhos desta máquina.

## Limites conhecidos

- Peitoral, calça e botas não têm volume 3D. Isso exigiria mod no cliente ou entidades extras no servidor.
- Martelos demoram mais para subir na troca de item porque o item-base é a maça (`mace`).
- Construtor e Transportador têm o contorno mais fraco da coleção.
