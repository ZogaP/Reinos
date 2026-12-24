kill @e[tag=reinos_a02_cid]
summon mannequin ~5.25 ~ ~5 {Tags:["reinos_a02_cid","a02_cid_agricultor"],Rotation:[180f,0f],immovable:true,hide_description:true,profile:{texture:"reinos_a02:entity/cidadao/humano_agricultor"}}
item replace entity @e[tag=a02_cid_agricultor,limit=1] armor.head with leather_helmet[item_model="reinos_a02:oficio_agricultor",equippable={slot:"head"}]
summon mannequin ~3.75 ~ ~5 {Tags:["reinos_a02_cid","a02_cid_lenhador"],Rotation:[180f,0f],immovable:true,hide_description:true,profile:{texture:"reinos_a02:entity/cidadao/humano_lenhador"}}
item replace entity @e[tag=a02_cid_lenhador,limit=1] armor.head with leather_helmet[item_model="reinos_a02:oficio_lenhador",equippable={slot:"head"}]
item replace entity @e[tag=a02_cid_lenhador,limit=1] weapon.mainhand with iron_axe[item_model="reinos_a02:anao_machado_quebra_rocha"]
summon mannequin ~2.25 ~ ~5 {Tags:["reinos_a02_cid","a02_cid_minerador"],Rotation:[180f,0f],immovable:true,hide_description:true,profile:{texture:"reinos_a02:entity/cidadao/anao_minerador"}}
item replace entity @e[tag=a02_cid_minerador,limit=1] armor.head with leather_helmet[item_model="reinos_a02:oficio_minerador",equippable={slot:"head"}]
item replace entity @e[tag=a02_cid_minerador,limit=1] weapon.mainhand with iron_axe[item_model="reinos_a02:anao_picareta_mineiro"]
summon mannequin ~0.75 ~ ~5 {Tags:["reinos_a02_cid","a02_cid_cacador"],Rotation:[180f,0f],immovable:true,hide_description:true,profile:{texture:"reinos_a02:entity/cidadao/elfo_cacador"}}
item replace entity @e[tag=a02_cid_cacador,limit=1] armor.head with leather_helmet[item_model="reinos_a02:oficio_cacador",equippable={slot:"head"}]
item replace entity @e[tag=a02_cid_cacador,limit=1] weapon.mainhand with iron_axe[item_model="reinos_a02:elfo_arco_galho"]
summon mannequin ~-0.75 ~ ~5 {Tags:["reinos_a02_cid","a02_cid_ferreiro"],Rotation:[180f,0f],immovable:true,hide_description:true,profile:{texture:"reinos_a02:entity/cidadao/anao_ferreiro"}}
item replace entity @e[tag=a02_cid_ferreiro,limit=1] armor.head with leather_helmet[item_model="reinos_a02:oficio_ferreiro",equippable={slot:"head"}]
item replace entity @e[tag=a02_cid_ferreiro,limit=1] weapon.mainhand with iron_axe[item_model="reinos_a02:anao_martelo_salao"]
summon mannequin ~-2.25 ~ ~5 {Tags:["reinos_a02_cid","a02_cid_construtor"],Rotation:[180f,0f],immovable:true,hide_description:true,profile:{texture:"reinos_a02:entity/cidadao/humano_construtor"}}
item replace entity @e[tag=a02_cid_construtor,limit=1] armor.head with leather_helmet[item_model="reinos_a02:oficio_construtor",equippable={slot:"head"}]
summon mannequin ~-3.75 ~ ~5 {Tags:["reinos_a02_cid","a02_cid_transportador"],Rotation:[180f,0f],immovable:true,hide_description:true,profile:{texture:"reinos_a02:entity/cidadao/humano_transportador"}}
item replace entity @e[tag=a02_cid_transportador,limit=1] armor.head with leather_helmet[item_model="reinos_a02:oficio_transportador",equippable={slot:"head"}]
summon mannequin ~-5.25 ~ ~5 {Tags:["reinos_a02_cid","a02_cid_cultivador_mares"],Rotation:[180f,0f],immovable:true,hide_description:true,profile:{texture:"reinos_a02:entity/cidadao/tritao_cultivador_mares"}}
item replace entity @e[tag=a02_cid_cultivador_mares,limit=1] armor.head with leather_helmet[item_model="reinos_a02:oficio_cultivador_mares",equippable={slot:"head"}]
item replace entity @e[tag=a02_cid_cultivador_mares,limit=1] weapon.mainhand with iron_axe[item_model="reinos_a02:tritao_lanca_baixio"]
