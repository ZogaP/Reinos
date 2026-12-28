"""Resource pack experimental independente (namespace reinos_a02) e datapack de teste. Nunca toca no pack de produção."""
import json, shutil, zipfile
from pathlib import Path
from .exportar import gravar

M = lambda i: {'type': 'minecraft:model', 'model': f'reinos_a02:item/{i}'}

def definicao(i, fam, plano=False):
    if fam == 'arco':
        base = {'type': 'minecraft:condition', 'property': 'minecraft:using_item', 'on_false': M(i), 'on_true': {
            'type': 'minecraft:range_dispatch', 'property': 'minecraft:use_duration', 'scale': .05,
            'entries': [{'threshold': .65, 'model': M(i + '_puxando_1')}, {'threshold': .9, 'model': M(i + '_puxando_2')}], 'fallback': M(i + '_puxando_0')}}
    elif fam == 'tridente': base = {'type': 'minecraft:condition', 'property': 'minecraft:using_item', 'on_false': M(i), 'on_true': M(i + '_carregando')}
    elif fam == 'escudo': base = {'type': 'minecraft:condition', 'property': 'minecraft:using_item', 'on_false': M(i), 'on_true': M(i + '_bloqueando')}
    else: base = M(i)
    if plano: return {'model': M(i + '_gui')}
    return {'model': {'type': 'minecraft:select', 'property': 'minecraft:display_context', 'cases': [{'when': ['gui'], 'model': M(i + '_gui')}], 'fallback': base}}

def zipar(pasta, saida):
    saida.parent.mkdir(parents=True, exist_ok=True)
    with zipfile.ZipFile(saida, 'w', zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for f in sorted(p for p in pasta.rglob('*') if p.is_file()):
            info = zipfile.ZipInfo(f.relative_to(pasta).as_posix(), (2026, 12, 24, 0, 0, 0)); info.compress_type = zipfile.ZIP_DEFLATED
            z.writestr(info, f.read_bytes())

def montar(A, itens, extras=None):
    """itens: manifestos. Monta A/resource-pack/REINOS-A02-experimental e o zip."""
    R = A / 'resource-pack' / 'REINOS-A02-experimental'
    if R.exists(): shutil.rmtree(R)
    N = R / 'assets' / 'reinos_a02'
    gravar(R / 'pack.mcmeta', {'pack': {'description': '§6REINOS§r Renaissance · A02 experimental', 'min_format': 97, 'max_format': 97}})
    for m in itens:
        i = m['id'].split(':')[1]
        for a in m['arquivos']:
            src = A / a; pasta, nome = a.split('/', 1)
            if pasta == 'models': d = N / 'models/item' / nome
            elif pasta == 'textures': d = N / 'textures/item' / nome
            elif pasta == 'icons': d = N / 'textures/item' / nome.replace('.png', '_gui.png')
            else: continue
            d.parent.mkdir(parents=True, exist_ok=True); shutil.copyfile(src, d)
        for e in m['estados']:  # texturas próprias dos estados
            t = A / 'textures' / f'{e}.png'
            if t.exists(): shutil.copyfile(t, N / 'textures/item' / t.name)
        gravar(N / 'models/item' / f'{i}_gui.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'reinos_a02:item/{i}_gui'}})
        gravar(N / 'items' / f'{i}.json', definicao(i, m['familia'], m.get('so_icone', False)))
    if extras: extras(N)
    ic = A / 'icons' / 'humano_espada_legado.png'
    if ic.exists():
        from PIL import Image
        Image.open(ic).resize((128, 128), 0).save(R / 'pack.png')
    zipar(R, A / 'resource-pack' / 'REINOS-A02-experimental.zip')
    return R

def conferir(R):
    """Referências do pack: todo item -> modelo -> textura deve existir."""
    N = R / 'assets' / 'reinos_a02'; falta, usados = [], set()
    def mods(o):
        if isinstance(o, dict):
            if isinstance(o.get('model'), str): yield o['model']
            for v in o.values(): yield from mods(v)
        elif isinstance(o, list):
            for v in o: yield from mods(v)
    for f in N.glob('items/**/*.json'):
        for m in mods(json.load(open(f, encoding='utf8'))):
            p = N / 'models' / (m.split(':')[1] + '.json')
            if not p.exists(): falta.append(f'{f.name}: {m}'); continue
            usados.add(p)
            for t in json.load(open(p, encoding='utf8')).get('textures', {}).values():
                if t.startswith('reinos_a02:') and not (N / 'textures' / (t.split(':')[1] + '.png')).exists(): falta.append(f'{p.name}: {t}')
    orf = [p.name for p in N.glob('models/**/*.json') if p not in usados]
    return falta, orf

def datapack(A, itens, extras=None):
    """Funções /function reinos_a02:kit_<raça> e :mostruario para avaliar o conjunto em um mundo de teste."""
    D = A / 'resource-pack' / 'datapack-teste'
    if D.exists(): shutil.rmtree(D)
    gravar(D / 'pack.mcmeta', {'pack': {'description': 'REINOS A02 · itens de teste', 'min_format': 121, 'max_format': 121}})
    F = D / 'data' / 'reinos_a02' / 'function'; F.mkdir(parents=True, exist_ok=True); por = {}
    cab = lambda m: ',equippable={slot:"head"}' if m['familia'] == 'elmo' else ''
    comp = lambda m: f'''{m['item_base']}[item_model="{m['id']}",custom_name={{text:"{m['nome']}",italic:false}}{cab(m)}]'''
    for m in itens: por.setdefault(m['raca'], []).append(m)
    for r, L in por.items(): (F / f'kit_{r}.mcfunction').write_text('clear @s\n' + '\n'.join('give @s ' + comp(m) for m in L) + '\n', encoding='utf8')
    L = ['kill @e[tag=reinos_a02]']
    for y, (r, ms) in enumerate(por.items()):
        for x, m in enumerate(ms):
            L.append(f'summon item_display ~{-(x - len(ms) / 2 + .5) * 1.9:.2f} ~{1.2 + (len(por) - 1 - y) * 2.2:.2f} ~9 {{Tags:["reinos_a02"],item_display:"none",brightness:{{sky:15,block:15}},Rotation:[180f,0f],item:{{id:"{m["item_base"]}",count:1,components:{{"minecraft:item_model":"{m["id"]}"}}}},transformation:{{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[.7f,.7f,.7f]}}}}')
    (F / 'mostruario.mcfunction').write_text('\n'.join(L) + '\n', encoding='utf8')
    for r, ms in por.items():  # cada arma na mão de um manequim da raça (escudos na esquerda)
        ms = [m for m in ms if m['familia'] not in ('elmo', 'chapeu') and not m['id'].startswith('reinos_a02:oficio')]; L = ['kill @e[tag=reinos_a02_mao]']
        for x, m in enumerate(ms):
            t = f'a02_mao_{x}'; L.append(f'summon mannequin ~{-(x - len(ms) / 2 + .5) * 1.7:.2f} ~ ~4.5 {{Tags:["reinos_a02_mao","{t}"],Rotation:[180f,0f],immovable:true,hide_description:true,profile:{{texture:"reinos_a02:entity/{r}"}}}}')
            L.append(f'item replace entity @e[tag={t},limit=1] weapon.{"offhand" if m["familia"] == "escudo" else "mainhand"} with {m["item_base"]}[item_model="{m["id"]}"]')
        if ms: (F / f'maos_{r}.mcfunction').write_text('\n'.join(L) + '\n', encoding='utf8')
    L = ['kill @e[tag=reinos_a02]']
    for k, (ctx, base) in enumerate((('fixed', 3.4), ('ground', .8))):  # como em moldura e como item caído
        for x, m in enumerate(m for m in itens if m['familia'] != 'elmo'):
            L.append(f'summon item_display ~{-(x % 15 - 7) * .95:.2f} ~{base + (1 - x // 15) * 1.1:.2f} ~7 {{Tags:["reinos_a02"],item_display:"{ctx}",brightness:{{sky:15,block:15}},Rotation:[180f,0f],item:{{id:"{m["item_base"]}",count:1,components:{{"minecraft:item_model":"{m["id"]}"}}}}}}')
    (F / 'mostruario_quadros.mcfunction').write_text('\n'.join(L) + '\n', encoding='utf8')
    for n, L in (extras or {}).items(): (F / f'{n}.mcfunction').parent.mkdir(parents=True, exist_ok=True); (F / f'{n}.mcfunction').write_text('\n'.join(L) + '\n', encoding='utf8')
    zipar(D, A / 'resource-pack' / 'datapack-teste.zip')
    return D
