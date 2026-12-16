#!/usr/bin/env python3
"""Modelos de itens em cubos, usando apenas texturas vanilla; sem rasterização externa."""
from pathlib import Path
import json,zipfile

ROOT=Path(__file__).resolve().parents[1]
PACK=ROOT/'src/main/resources/REINOS-pack.zip'
def elemento(a,b,textura):
    return {'from':a,'to':b,'faces':{face:{'uv':[0,0,16,16],'texture':'#'+textura} for face in ['north','south','east','west','up','down']}}

def pecas(tipo):
    cabo=([7,0,7],[9,9,9],'cabo')
    lamina=([7,8,7],[9,16,9],'metal')
    if tipo in ['humano','vampiro','elfo_sombrio']:
        ponta=([7.4,14,7.4],[8.6,16,8.6],'metal')
        return [cabo,([4,7,6.5],[12,8.5,9.5],'acento'),lamina,ponta]
    if tipo=='anao':return [([7,0,7],[9,12,9],'cabo'),([3,10,5],[13,15,11],'metal'),([2,11,6],[3,14,10],'acento'),([13,11,6],[14,14,10],'acento')]
    # picareta-adaga: lâmina curta para cima e cabeça de picareta atravessada
    if tipo=='gnomo':return [([7,0,7],[9,8,9],'cabo'),([4,7,6.5],[12,8.5,9.5],'acento'),([7.2,8.5,7.2],[8.8,14,8.8],'metal'),([7.6,14,7.6],[8.4,16,8.4],'metal'),([2,11,7.3],[14,12.5,8.7],'metal'),([1,10,7.4],[2.5,11.5,8.6],'metal'),([13.5,10,7.4],[15,11.5,8.6],'metal')]
    if tipo=='orc':return [([7,0,7],[9,15,9],'cabo'),([2,9,6],[7,15,10],'metal'),([1,10,6],[3,14,10],'metal'),([9,11,7],[11,14,9],'acento')]
    if tipo=='meio_gigante':return [cabo,([4,7,4],[12,15,12],'cabo'),([3,10,3],[13,12,13],'acento')]
    if tipo=='draconiano':return [([7.3,0,7.3],[8.7,13,8.7],'cabo'),([6,10,7],[10,14,9],'metal'),([7,13,7],[9,16,9],'metal'),([4,9,7],[12,10,9],'acento')]
    if tipo=='tritao':return [cabo,([3,8,6.5],[13,10,9.5],'metal'),([3,9,7],[5,15,9],'metal'),([7,9,7],[9,16,9],'metal'),([11,9,7],[13,15,9],'metal')]
    if tipo=='morto_vivo':return [([7,0,7],[9,15,9],'cabo'),([2,13,7],[8,16,9],'metal'),([1,10,7],[3,15,9],'metal')]
    if tipo=='licantropo':return [([4,4,5],[12,7,10],'cabo'),*([ [x,7,6],[x+1,15,8],'metal'] for x in [4,7,10])]
    # khopesh: lâmina reta que faz o gancho no alto
    if tipo=='mumia':return [([7,0,7],[9,6,9],'cabo'),([5,5.5,6.5],[11,6.5,9.5],'acento'),([7.2,6.5,7.5],[8.8,12,8.5],'metal'),([8.2,11,7.5],[10.5,14,8.5],'metal'),([9.5,13,7.5],[12,15,8.5],'metal'),([11,12,7.5],[12.5,13.5,8.5],'metal')]
    if tipo=='fada':return [([7.2,0,7.2],[8.8,12,8.8],'cabo'),([5,10,6],[11,15,10],'acento'),([7,13,7],[9,16,9],'metal')]
    # faca dentada: lâmina larga com dentes num lado
    if tipo=='goblin':return [([7.2,0,7.2],[8.8,6,8.8],'cabo'),([6,6,6.8],[10,7,9.2],'cabo'),([7,7,7.6],[9.6,14,8.4],'metal'),([7.3,14,7.7],[8.8,15.5,8.3],'metal'),([9.6,8,7.7],[10.4,9,8.3],'metal'),([9.6,10,7.7],[10.4,11,8.3],'metal'),([9.6,12,7.7],[10.4,13,8.3],'metal')]
    return [cabo,lamina]

def main():
    with zipfile.ZipFile(PACK) as z:data={n:z.read(n) for n in z.namelist() if not n.endswith('/')}
    racas=['humano','anao','gnomo','elfo','elfo_sombrio','goblin','orc','meio_gigante','draconiano','morto_vivo','tritao','licantropo','fada','mumia','vampiro']
    for r in racas:
        if r=='elfo':continue  # preserva animações de arco vanilla
        for tier in [1,2,3]:
            base='item/armas/'+r+'_'+str(tier)
            madeira='minecraft:block/'+('cherry_planks' if r=='fada' else 'acacia_planks' if r=='orc' else 'dark_oak_planks' if r=='vampiro' else 'spruce_planks')
            metal='minecraft:block/'+('prismarine_bricks' if r=='tritao' else ['copper_block','iron_block','diamond_block'][tier-1])
            modelo={'parent':'minecraft:item/handheld','textures':{'cabo':madeira,'metal':metal,'acento':'minecraft:block/gold_block','particle':metal},'elements':[elemento(*p) for p in pecas(r)],'display':{'gui':{'rotation':[25,-35,0],'translation':[0,0,0],'scale':[.8,.8,.8]},'thirdperson_righthand':{'rotation':[0,-90,45],'translation':[0,2,0],'scale':[.8,.8,.8]},'firstperson_righthand':{'rotation':[0,-90,25],'translation':[1,2,1],'scale':[.8,.8,.8]}}}
            data['assets/reinos/models/'+base+'.json']=json.dumps(modelo,separators=(',',':')).encode()
            data['assets/reinos/items/armas/'+r+'_'+str(tier)+'.json']=json.dumps({'model':{'type':'minecraft:model','model':'reinos:'+base}},separators=(',',':')).encode()
    # Múmia e vampiro têm arte própria (scripts/skins_racas.py); só cai no morto-vivo se ela faltar.
    for r in ['mumia','vampiro']:
        data.setdefault('assets/reinos/items/racas/'+r+'.json',data['assets/reinos/items/racas/morto_vivo.json'])
        data.setdefault('assets/reinos/models/item/racas/'+r+'.json',data['assets/reinos/models/item/racas/morto_vivo.json'])
        data.setdefault('assets/reinos/textures/entity/raca/reinos_rei_'+r+'.png',data['assets/reinos/textures/entity/raca/reinos_rei_morto_vivo.png'])
    temp=PACK.with_suffix('.tmp')
    with zipfile.ZipFile(temp,'w',zipfile.ZIP_DEFLATED) as z:
        for n,b in sorted(data.items()):z.writestr(n,b)
    temp.replace(PACK)
    print('Pack:',len(data),'arquivos;',PACK.stat().st_size,'bytes')
if __name__=='__main__':main()
