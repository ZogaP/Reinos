#!/usr/bin/env python3
"""Technical isometric views of actual Java output. Not Minecraft screenshots.
Run after mvn compile. Requires Pillow; draws simplified cubes, not vanilla models.
"""
import argparse, hashlib, json, subprocess
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
p=argparse.ArgumentParser();p.add_argument('--java',default='java');p.add_argument('--saida',default='target/vistas-arquitetura');p.add_argument('--humanos-v4',action='store_true');opts=p.parse_args()
root=Path(__file__).resolve().parents[1];out=root/opts.saida;out.mkdir(parents=True,exist_ok=True)
font=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',18)
small=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',13)
def color(s):
    for k,c in [('lantern',(242,191,92)),('glass',(109,172,184)),('cherry',(184,117,142)),('blue',(48,92,146)),('prismarine',(51,122,131)),('quartz',(213,218,202)),('copper',(177,117,71)),('leaves',(64,112,67)),('moss',(81,113,68)),('grass',(95,127,71)),('dirt',(125,105,78)),('path',(155,127,82)),('terracotta',(211,194,163)),('wool',(223,212,186)),('deepslate',(61,68,80)),('blackstone',(56,55,66)),('stone',(128,136,135)),('brick',(130,106,91)),('log',(94,71,49)),('wood',(125,94,62)),('planks',(161,128,82)),('spruce',(119,89,57)),('oak',(154,119,73)),('fence',(133,103,70)),('water',(45,101,140))]:
        if k in s:return c
    return (159,140,109)
def view(r,n,seed,option=0,version=3):
    cmd=[opts.java,'-cp',str(root/'target/classes'),str(root/'scripts/ExportarPlantas.java'),r,str(n),str(seed),str(option),str(version)]
    raw=subprocess.check_output(cmd,cwd=root,text=True)
    file=f'{r.lower()}-n{n}-s{seed}-p{option}-v{version}'
    (out/(file+'.tsv')).write_text(raw)
    blocks={}
    for l in raw.splitlines():
        x,y,z,s,g=l.split('\t');x,y,z=map(int,(x,y,z))
        if s in ('air','water') or 'kelp' in s:continue
        blocks[x,y,z]=s
    im=Image.new('RGB',(760,540),(22,29,35));d=ImageDraw.Draw(im)
    def proj(x,y,z):return (380+(x-z)*5,335+(x+z)*2.5-y*5)
    def face(v,c):d.polygon([proj(*q) for q in v],fill=c)
    for (x,y,z),s in sorted(blocks.items(),key=lambda kv:(sum(kv[0][::2]),kv[0][1])):
        c=color(s)
        if (x+1,y,z) not in blocks:face([(x+1,y,z),(x+1,y,z+1),(x+1,y+1,z+1),(x+1,y+1,z)],tuple(int(v*.65) for v in c))
        if (x,y,z+1) not in blocks:face([(x,y,z+1),(x+1,y,z+1),(x+1,y+1,z+1),(x,y+1,z+1)],tuple(int(v*.8) for v in c))
        if (x,y+1,z) not in blocks:face([(x,y+1,z),(x+1,y+1,z),(x+1,y+1,z+1),(x,y+1,z+1)],c)
    d.rectangle((0,0,760,63),fill=(22,29,35))
    d.text((18,10),f'{r} / estágio {n} / semente {seed} / projeto {option+1} / v{version}',font=font,fill='white')
    d.text((18,39),'VISTA TÉCNICA DOS BLOCOS DO CÓDIGO — NÃO É CAPTURA DO JOGO',font=small,fill=(227,183,107))
    d.text((18,505),'Cubos simplificados; sem texturas, física, terreno ou modelos vanilla.',font=small,fill=(175,189,198))
    im.save(out/(file+'.png'))
    return im,{'arquivo':file,'blocos_sem_ar_agua':len(blocks),'sha256_tsv':hashlib.sha256(raw.encode()).hexdigest()}
records=[]
if opts.humanos_v4:
    atlas=Image.new('RGB',(1520,1620))
    for n in range(1,6):
        im,record=view('HUMANO',n,73,0,4);records.append(record)
        atlas.paste(im,(((n-1)%2)*760,((n-1)//2)*540))
    # The last panel shows a second layout at kingdom level, not a repeated view.
    im,record=view('HUMANO',5,73,1,4);records.append(record);atlas.paste(im,(760,1080))
    atlas.save(out/'humanos-cinco-estagios-v4.png')
    comparacao=Image.new('RGB',(1520,1080))
    for row,n in enumerate([3,5]):
        for col,v in enumerate([3,4]):
            im,record=view('HUMANO',n,73,0,v);records.append(record)
            comparacao.paste(im,(col*760,row*540))
    comparacao.save(out/'humanos-v3-v4.png')
else:
    cases=[(r,3,73) for r in ['HUMANO','ANAO','GNOMO','ELFO','GOBLIN','TRITAO']]
    records=[];atlas=Image.new('RGB',(1520,1620))
    for i,args in enumerate(cases):
        im,record=view(*args);atlas.paste(im,((i%2)*760,(i//2)*540));records.append(record)
    atlas.save(out/'atlas-v3.png')
    for n in [1,2,4,5]:
        _,record=view('HUMANO',n,73);records.append(record)
    comparacao=Image.new('RGB',(1520,1620))
    for v in [2,3]:
        for option in [0,1,2]:
            im,record=view('HUMANO',3,73,option,v);records.append(record)
            comparacao.paste(im,((v-2)*760,option*540))
    comparacao.save(out/'humanos-v2-v3.png')
(out/'manifesto.json').write_text(json.dumps(records,ensure_ascii=False,indent=2))
print(out)
