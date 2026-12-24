"""Deterministic, dependency-free source, texture, vanilla JSON and preview builder."""
import base64, json, math, re, struct, sys, uuid, zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
PALETTE = ['#493426','#765037','#a2784c','#d0ad70','#22252b','#525c65','#a3abb0','#e1d4b4','#315048','#4f8072','#a3bd9b','#643a35','#a75e3f','#d69a58','#c4a144','#efe0a2']

def box(x0,y0,z0,x1,y1,z1,c):
    assert x1>x0 and y1>y0 and z1>z0
    return [x0,y0,z0,x1,y1,z1,c]

def base(c=1):
    return [box(1,0,1,15,2,15,c),box(0,0,0,2,15,2,0),box(14,0,0,16,15,2,0),box(0,0,14,2,15,16,0),box(14,0,14,16,15,16,0),box(1,13,1,15,15,15,2),box(2,2,2,14,13,3,3),box(2,2,13,14,13,14,2),box(2,2,3,3,13,13,2),box(13,2,3,14,13,13,2),box(2,3,1,14,4,2,0),box(2,10,1,14,11,2,0),box(2,15,2,14,16,14,0)]

def hut(kind):
    b=base()
    b += [box(2,3,0,14,11,1,3),box(5,5,-.5,11,10,0,4)]
    if kind=='sede': b += [box(6,15,6,10,22,10,3),box(5,20,5,11,22,11,14),box(7,16,0,9,21,1,14),box(5,5,-1,11,9,0,14)]
    if kind=='lenhador': b += [box(4,15,4,12,17,12,8),box(5,17,5,11,19,11,9),box(7,17,0,9,21,2,1),box(4,19,0,12,22,2,6),box(3,5,-1,13,7,0,8)]
    if kind=='armazem': b += [box(3,15,3,13,19,13,1),box(4,17,2,12,20,14,12),box(6,17,1,10,20,2,14),box(3,4,-1,13,5,0,11),box(4,7,-1,12,8,0,11)]
    if kind=='construtor': b += [box(3,15,3,13,17,13,5),box(7,17,4,9,23,6,1),box(4,21,3,12,23,7,6),box(3,4,-1,13,6,0,5),box(6,6,-1,10,10,0,14)]
    if kind=='residencia': b += [box(3,15,3,13,18,13,11),box(5,18,5,11,21,11,12),box(6,6,-1,10,11,0,9),box(4,4,-1,12,5,0,11),box(4,10,-1,12,11,0,11)]
    return b

def weapon(kind):
    b=[box(7,0,7,9,20,9,1),box(6,1,6,10,3,10,14)]
    if kind=='sword': b += [box(4,18,6,12,20,10,14),box(7,20,7,9,31,9,6),box(7.5,31,7.5,8.5,34,8.5,7)]
    if kind=='spear': b += [box(6,20,6,10,25,10,5),box(5,25,6,11,29,10,6),box(7,29,7,9,35,9,7)]
    if kind=='staff': b += [box(5,20,5,11,24,11,14),box(4,24,4,12,30,12,8),box(6,30,6,10,34,10,10)]
    if kind=='axe': b += [box(3,19,6,13,27,10,5),box(2,21,6,5,25,10,6),box(11,21,6,14,25,10,6)]
    if kind=='hammer': b += [box(2,20,5,14,26,11,5),box(2,21,4,4,25,12,6),box(12,21,4,14,25,12,6)]
    return b

def person(kind):
    b=[box(4,12,4,12,24,12,1),box(5,24,5,11,32,11,3),box(4,0,5,7,12,11,4),box(9,0,5,12,12,11,4),box(1,12,5,4,23,11,3),box(12,12,5,15,23,11,3),box(6,27,4,7,29,5,0),box(9,27,4,10,29,5,0)]
    if kind=='woodcutter': b += [box(3,18,3,13,22,4,9),box(6,29,4,10,31,6,8),box(12,17,11,15,25,15,1)]
    else: b += [box(3,18,3,13,22,4,14),box(5,29,4,11,31,6,5),box(5,14,12,11,21,16,12)]
    return b

def creature():
    return [box(2,0,2,14,3,14,5),box(3,3,3,13,17,13,8),box(4,17,4,12,24,12,9),box(5,23,5,11,27,11,10),box(0,5,4,3,16,12,8),box(13,5,4,16,16,12,8),box(4,25,4,6,29,6,10),box(10,25,4,12,29,6,10),box(6,19,3,10,21,4,15)]

def armor():
    return [box(5,21,5,11,29,11,5),box(3,26,4,13,29,12,6),box(4,10,4,12,22,12,5),box(2,18,4,5,23,12,6),box(11,18,4,14,23,12,6),box(4,0,4,7,10,12,5),box(9,0,4,12,10,12,5),box(6,15,3,10,19,4,14),box(6,27,3,10,29,4,14)]

def workshop(kind):
    if kind=='workbench': return base()+[box(2,15,2,14,17,14,3),box(4,17,4,12,19,12,2),box(7,19,6,9,21,10,6)]
    if kind=='forge': return base(5)+[box(2,2,2,14,13,14,5),box(4,7,1,12,12,2,0),box(5,8,.5,11,11,1,12),box(6,10,.2,10,13,.5,14),box(3,13,3,13,17,13,6)]
    if kind=='crate': return [box(1,0,1,15,14,15,2),box(0,0,0,2,16,2,0),box(14,0,0,16,16,2,0),box(0,0,14,2,16,16,0),box(14,0,14,16,16,16,0),box(0,14,0,16,16,16,1),box(5,14,5,11,17,11,14)]
    return [box(3,0,4,13,17,12,12),box(2,4,3,14,14,4,11),box(2,4,12,14,14,13,11),box(4,9,2,12,11,3,9),box(6,2,3,10,5,4,14)]

SPECS=[]
for name in ('sede','lenhador','armazem','construtor','residencia'): SPECS.append(('hut_'+name,'huts',hut(name)))
for name in ('sword','spear','staff'): SPECS.append(('weapon_'+name,'weapons',weapon(name)))
for name in ('axe','hammer'): SPECS.append(('tool_'+name,'tools',weapon(name)))
for name in ('woodcutter','builder'): SPECS.append(('citizen_'+name,'citizens',person(name)))
SPECS += [('creature_moss_golem','creatures',creature()),('armor_wardens_set','armor',armor())]
for name in ('workbench','forge','crate','backpack'): SPECS.append((name,'workshop',workshop(name)))

def png(path,w,h,pixels):
    raw=b''.join(b'\0'+bytes(v for px in pixels[y*w:(y+1)*w] for v in px) for y in range(h))
    def chunk(t,b): return struct.pack('>I',len(b))+t+b+struct.pack('>I',zlib.crc32(t+b))
    path.write_bytes(b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',w,h,8,6,0,0,0))+chunk(b'IDAT',zlib.compress(raw,9))+chunk(b'IEND',b''))

def rgba(h): return tuple(bytes.fromhex(h[1:]))+(255,)
def atlas(path):
    px=[]
    for y in range(64):
        for x in range(64):
            i=(y//16)*4+x//16; c=list(rgba(PALETTE[i])); shade=((x//4+y//4)%3)-1
            px.append(tuple(max(0,min(255,v+shade*7)) for v in c[:3])+(255,))
    png(path,64,64,px)

def faces(c,blockbench=False):
    u=(c%4)*16; v=(c//4)*16
    if not blockbench: u/=4; v/=4
    q=16 if blockbench else 4
    return {side:{'uv':[u,v,u+q,v+q],'texture':'#0' if not blockbench else 0} for side in ('north','south','east','west','up','down')}

def model(name,category,boxes):
    elements=[{'from':b[:3],'to':b[3:6],'faces':faces(b[6])} for b in boxes]
    ident='reinos:'+category+'/'+name
    vanilla={'credit':'REINOS Renaissance A01 original','textures':{'0':'reinos:renaissance/'+name,'particle':'reinos:renaissance/'+name},'elements':elements,'display':{'gui':{'rotation':[30,225,0],'translation':[0,0,0],'scale':[.55,.55,.55]},'thirdperson_righthand':{'rotation':[0,90,0],'scale':[.5,.5,.5]},'firstperson_righthand':{'rotation':[0,90,0],'scale':[.65,.65,.65]}}}
    source='data:image/png;base64,'+base64.b64encode((ROOT/'textures'/f'{name}.png').read_bytes()).decode('ascii')
    bb={'meta':{'format_version':'4.10','model_format':'free','box_uv':False},'name':name,'resolution':{'width':64,'height':64},'elements':[{'name':name+'_'+str(i),'type':'cube','uuid':str(uuid.uuid5(uuid.NAMESPACE_DNS,ident+str(i))),'from':b[:3],'to':b[3:6],'faces':faces(b[6],True)} for i,b in enumerate(boxes)],'outliner':[str(uuid.uuid5(uuid.NAMESPACE_DNS,ident+str(i))) for i in range(len(boxes))],'textures':[{'name':name+'.png','folder':'','namespace':'','id':'0','relative_path':'../textures/'+name+'.png','source':source,'uuid':str(uuid.uuid5(uuid.NAMESPACE_DNS,ident+'texture'))}]}
    return vanilla,bb

def poly(px,w,h,pts,color):
    ys=[p[1] for p in pts]
    for y in range(max(0,int(min(ys))),min(h,int(max(ys))+1)):
        hits=[]
        for a,b in zip(pts,pts[1:]+pts[:1]):
            if (a[1]<=y<b[1]) or (b[1]<=y<a[1]): hits.append(a[0]+(y-a[1])*(b[0]-a[0])/(b[1]-a[1]))
        hits.sort()
        for l,r in zip(hits[::2],hits[1::2]):
            for x in range(max(0,int(l)),min(w,int(r)+1)): px[y*w+x]=color

def preview(path,boxes):
    w=h=256; bg=(35,41,49,255); px=[bg]*(w*h)
    maxdim=max(max(b[3],b[4],b[5]) for b in boxes); s=5.6 if maxdim<=24 else 4.2
    def p(x,y,z): return (128+(x-z)*s*.8,205-(x+z)*s*.32-y*s)
    order=sorted(boxes,key=lambda b:(b[0]+b[2]+b[3]+b[5])/4+b[4]*.08,reverse=True)
    for x0,y0,z0,x1,y1,z1,c in order:
        col=rgba(PALETTE[c]); dark=tuple(int(v*.65) for v in col[:3])+(255,); mid=tuple(int(v*.82) for v in col[:3])+(255,)
        poly(px,w,h,[p(x0,y0,z1),p(x1,y0,z1),p(x1,y1,z1),p(x0,y1,z1)],mid)
        poly(px,w,h,[p(x1,y0,z0),p(x1,y0,z1),p(x1,y1,z1),p(x1,y1,z0)],dark)
        poly(px,w,h,[p(x0,y1,z0),p(x1,y1,z0),p(x1,y1,z1),p(x0,y1,z1)],col)
    png(path,w,h,px)
    return px

def build():
    for d in ('sources','models','textures','previews'): (ROOT/d).mkdir(exist_ok=True)
    manifest=[]; board=[]
    for name,category,boxes in SPECS:
        atlas(ROOT/'textures'/f'{name}.png')
        vanilla,bb=model(name,category,boxes)
        (ROOT/'models'/f'{name}.json').write_text(json.dumps(vanilla,indent=2)+'\n',encoding='utf8')
        (ROOT/'sources'/f'{name}.bbmodel').write_text(json.dumps(bb,indent=2)+'\n',encoding='utf8')
        board.append(preview(ROOT/'previews'/f'{name}.png',boxes))
        manifest.append({'id':'reinos:'+category+'/'+name,'category':category,'source':'sources/'+name+'.bbmodel','model':'models/'+name+'.json','texture':'textures/'+name+'.png','preview':'previews/'+name+'.png','origin':'original REINOS A01','license':'project-owned','geometry':'cube','status':'visual pilot'})
    (ROOT/'manifest.json').write_text(json.dumps({'version':'A01','assets':manifest},indent=2)+'\n',encoding='utf8')
    cols=5; rows=math.ceil(len(board)/cols); w=cols*256; h=rows*256; out=[(22,26,33,255)]*(w*h)
    for i,tile in enumerate(board):
        ox=i%cols*256; oy=i//cols*256
        for y in range(256): out[(oy+y)*w+ox:(oy+y)*w+ox+256]=tile[y*256:(y+1)*256]
    png(ROOT/'previews'/'collection.png',w,h,out)
    validate()

def validate():
    m=json.loads((ROOT/'manifest.json').read_text(encoding='utf8'))['assets']; ids=[a['id'] for a in m]
    assert len(ids)==len(set(ids)) and len(ids)>=17
    for a in m:
        assert re.fullmatch(r'reinos:[a-z_]+/[a-z_]+',a['id'])
        for k in ('source','model','texture','preview'): assert (ROOT/a[k]).is_file(),a[k]
        j=json.loads((ROOT/a['model']).read_text(encoding='utf8'))
        assert j['elements'] and all(all(x<y for x,y in zip(e['from'],e['to'])) for e in j['elements'])
        assert all(e['faces'][side]['texture']=='#0' for e in j['elements'] for side in e['faces'])
        assert (ROOT/a['texture']).read_bytes()[:8]==b'\x89PNG\r\n\x1a\n'
    print(f'PASS: {len(ids)} unique assets, geometry, textures, sources, exports and previews')

if __name__=='__main__':
    validate() if '--check' in sys.argv else build()
