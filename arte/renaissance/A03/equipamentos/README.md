# Equipamentos A03: as 16 raças que faltavam

48 armas raciais (três estágios por raça) e 16 escudos, todos modelados do zero. Os identificadores `<raça>_<1..3>` são os mesmos que o plugin já grava nos itens (`reinos:armas/<raça>_<n>`), então a arte nova vale também para armas que os jogadores já têm.

| Raça | Arma | Ideia de cada estágio | Escudo |
| --- | --- | --- | --- |
| Gnomo | Cetro Telúrico | geodo, engrenagem, esfera armilar | Escotilha |
| Elfo sombrio | Adaga do Crepúsculo | lâmina em gancho, raio, aranha de prata | Lua Negra |
| Goblin | Faca do Trapaceiro | sucata, serra, lâmina com veneno | Tampa Roubada |
| Orc | Machado do Clã | pedra lascada, dois gumes, crânio com presas | Mandíbula |
| Meio-gigante | Clava dos Antigos | tronco, pilar, menir com runas | Umbral |
| Draconiano | Cimitarra da Brasa | ferro, brasa no sulco, cabeça de dragão | Escama-Mãe |
| Morto-vivo | Foice das Criptas | ferrugem, costelas, caveira espectral | Tampa do Caixão |
| Licantropo | Garra da Lua | osso amarrado, aço lunar, lobo e crescente | Matilha |
| Fada | Varinha do Pólen | botão, flor aberta, borboleta | Corola |
| Vampiro | Presas Sanguinárias | espada curta, presas gêmeas, morcego | Linhagem |
| Múmia | Khopesh dos Selos | bronze e linho, ankh, naja e escaravelho | Sol Alado |
| Saci | Bastão de Taquara | bambu, cachimbo, carapuça no redemoinho | Palha Trançada |
| Anansi | Agulha do Tecelão | carretel, patas, viúva na teia | Teia-Mãe |
| Kitsune | Leque das Chamas | papel, guerra, nove caudas | Máscara Branca |
| Valhalla | Lança do Salão | folha de aço, asas de ouro, asas de corvo e runas | Corvo |
| Arbóreo | Bastão de Seiva | forquilha, voluta, árvore viva | Cerne |

## Uso

```powershell
python gerar.py gerar            # modelos, texturas, .bbmodel, ícones e manifestos
python gerar.py gerar escudo     # só os que contêm "escudo" no nome
python gerar.py folha kitsune    # folha de revisão com perspectiva, mão e ícone
python gerar.py pacote           # ../resource-pack, namespace reinos_a03
```

`base.py` usa os moldes da A02 sem alterá-la e acrescenta materiais (latão, crepúsculo, escama, seda, papel…) e formas (lâmina curva, engrenagem, caveira). Cada módulo em `racas/` é uma família visual.

A validação automática cobre limites do Minecraft, peças soltas, faces coplanares, UV e densidade de texel. O resultado de cada item está em `manifests/`.

## Armas longas na mão

Cajados, lanças e tridentes ficam inclinados para a frente em terceira pessoa (`GIRO_PE = -10`). Em pé (-74, valor da A02), a ponta fica na altura do rosto e o cobre quando o corpo gira e a cabeça não: até 88% no bastão arbóreo. A A02 original não foi regerada; a integração aplica o mesmo ajuste ao montar o pacote.
