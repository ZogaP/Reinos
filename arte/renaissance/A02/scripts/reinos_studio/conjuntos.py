"""Peças de armadura vestíveis: textura de equipamento, ícones, fonte .bbmodel editável, manifesto e funções de teste."""
import base64, hashlib
import numpy as np
from PIL import Image
from . import armadura as AR, boneco as B, render as R, icone as I, exportar as X
from .nucleo import rot
from .colecao.armaduras import CONJUNTOS

PECAS = {'peitoral': ('Peitoral', 'chest', 'iron_chestplate', ('peito',), 1), 'calcas': ('Calças', 'legs', 'iron_leggings', ('pernas',), 2), 'botas': ('Botas', 'feet', 'iron_boots', ('botas',), 1)}
AUTORIA = {'autoria': 'REINOS Renaissance, produzido com Claude (Asset Studio A02)', 'licenca': 'Propriedade do projeto REINOS; criação original, sem geometria ou textura de terceiros'}

def camadas(c): return AR.camada(c['c1'], c['rampas']), AR.camada(c['c2'], c['rampas'])

def fonte(k, t1, t2):
    """.bbmodel (formato livre) com as caixas do corpo dilatadas como no cliente; UV de caixa sobre as texturas 64x32."""
    els, out = [], []
    P = {'peitoral': [('corpo', (-4, 12, -2), (8, 12, 4), (16, 16), 1, 0, False), ('braco_direito', (4, 12, -2), (4, 12, 4), (40, 16), 1, 0, False), ('braco_esquerdo', (-8, 12, -2), (4, 12, 4), (40, 16), 1, 0, True)],
         'calcas': [('cintura', (-4, 12, -2), (8, 12, 4), (16, 16), .5, 1, False), ('perna_direita', (0, 0, -2), (4, 12, 4), (0, 16), .5, 1, False), ('perna_esquerda', (-4, 0, -2), (4, 12, 4), (0, 16), .5, 1, True)],
         'botas': [('bota_direita', (0, 0, -2), (4, 12, 4), (0, 16), 1, 0, False), ('bota_esquerda', (-4, 0, -2), (4, 12, 4), (0, 16), 1, 0, True)]}
    for g, L in P.items():
        filhos = []
        for n, o, d, uv, inf, tex, esp in L:
            u = X.uid(k, g, n); filhos.append(u); w, h, p = d; a, b = uv
            f = {'east': [a, b + p, a + p, b + p + h], 'north': [a + p, b + p, a + p + w, b + p + h], 'west': [a + p + w, b + p, a + 2 * p + w, b + p + h], 'south': [a + 2 * p + w, b + p, a + 2 * p + 2 * w, b + p + h], 'up': [a + p + w, b + p, a + p, b], 'down': [a + p + 2 * w, b, a + p + w, b + p]}
            if esp: f['east'], f['west'] = f['west'], f['east']; f = {q: [v[2], v[1], v[0], v[3]] for q, v in f.items()}
            els.append({'name': n, 'box_uv': True, 'rescale': False, 'locked': False, 'from': list(o), 'to': [o[i] + d[i] for i in range(3)], 'autouv': 0, 'color': tex, 'inflate': inf, 'origin': [0, 0, 0], 'uv_offset': list(uv), 'mirror_uv': esp,
                        'faces': {q: {'uv': v, 'texture': tex} for q, v in f.items()}, 'type': 'cube', 'uuid': u})
        out.append({'name': g, 'origin': [0, 0, 0], 'uuid': X.uid(k, 'g', g), 'export': True, 'isOpen': True, 'visibility': True, 'autouv': 0, 'children': filhos})
    tx = [{'path': '', 'name': f'{k}{s}.png', 'id': str(i), 'width': 64, 'height': 32, 'uv_width': 64, 'uv_height': 32, 'visible': True, 'internal': True, 'saved': False, 'uuid': X.uid(k, 'tex', i),
           'source': 'data:image/png;base64,' + base64.b64encode(X.png(t)).decode()} for i, (s, t) in enumerate((('_humanoid', t1), ('_humanoid_leggings', t2)))]
    return {'meta': {'format_version': '4.10', 'model_format': 'free', 'box_uv': True}, 'name': k, 'resolution': {'width': 64, 'height': 32}, 'elements': els, 'outliner': out, 'textures': tx}

def gerar(A, fil=''):
    for k, c in CONJUNTOS.items():
        if fil and fil not in k: continue
        t1, t2 = camadas(c)
        X.gravar(A / 'textures/equipment/humanoid' / f'{k}.png', X.png(t1)); X.gravar(A / 'textures/equipment/humanoid_leggings' / f'{k}.png', X.png(t2))
        X.gravar(A / 'sources' / f'{k}.bbmodel', fonte(k, t1, t2)); pecas = {}
        for p, (n, slot, base, faz, _) in PECAS.items():
            q = AR.vestir([], B.poses(''), t1, t2, faz)
            def abre(x, d):  # pernas afastadas para o ícone ler como calça/bota
                O, U, V, *r = x; m = O + (U + V) / 2
                return (O + np.array([np.sign(m[0]) * d, 0, 0]), U, V, *r) if m[1] < 12.2 else x
            if p == 'calcas': q = [abre(x, 1.5) for x in q]
            if p == 'botas': q = [abre(x, 1.9) for x in q]
            I.icone(q, giro=rot(8, 0, 0) @ rot(0, 180 if p != 'botas' else 205, 0)).save(A / 'icons' / f'{k}_{p}.png')
            pecas[p] = {'id': f'reinos_a02:{k}_{p}', 'nome': f'{n} · {c["nome"]}', 'slot': slot, 'item_base': 'minecraft:' + base, 'icone': f'icons/{k}_{p}.png'}
        arqs = [f'textures/equipment/humanoid/{k}.png', f'textures/equipment/humanoid_leggings/{k}.png', f'sources/{k}.bbmodel'] + [v['icone'] for v in pecas.values()]
        X.gravar(A / 'manifests/armaduras' / f'{k}.json', {'id': f'reinos_a02:{k}', 'nome': c['nome'], 'raca': c['raca'], 'familia': 'armadura', 'raridade': 'raro', 'versao': 'A02', 'tecnica': 'Textura de equipamento vanilla 64x32 (EQUIPPABLE asset_id) + elmo 3D como item de cabeça',
                 'limite': 'Peitoral, calças e botas usam a geometria vanilla; volume 3D nessas peças não é suportado só por resource pack', 'elmo': f"reinos_a02:{c['elmo']}", 'pecas': pecas, 'arquivos': {a: hashlib.sha256((A / a).read_bytes()).hexdigest() for a in arqs},
                 'previas': [f'previews/{k}_frente.png', f'previews/{k}_costas.png'], **AUTORIA})

def previas(A, SKIN, FUNDO, fil=''):
    import json
    for k, c in CONJUNTOS.items():
        if fil and fil not in k: continue
        t1, t2 = camadas(c); P = B.poses('segurar'); e = c['elmo']
        q = AR.vestir(B.jogador(A.parents[1] / 'skins' / f"reinos_{SKIN[c['raca']]}.png", 'segurar', camada=False), P, t1, t2)
        q += B.item_na_cabeca((json.load(open(A / 'models' / f'{e}.json', encoding='utf8')), np.array(Image.open(A / 'textures' / f'{e}.png').convert('RGBA'))), P)
        for n, y in (('frente', 205), ('costas', 30)): R.desenhar(q, (512, 640), R.camera(y, 10), foco=(0, 18, 0), escala=14.5, ss=2, fundo=FUNDO, sombra=True).save(A / 'previews' / f'{k}_{n}.png')

def no_pack(A, N):
    import shutil
    for k in CONJUNTOS:
        X.gravar(N / 'equipment' / f'{k}.json', {'layers': {'humanoid': [{'texture': f'reinos_a02:{k}'}], 'humanoid_leggings': [{'texture': f'reinos_a02:{k}'}]}})
        for l in ('humanoid', 'humanoid_leggings'):
            d = N / 'textures/entity/equipment' / l / f'{k}.png'; d.parent.mkdir(parents=True, exist_ok=True); shutil.copyfile(A / 'textures/equipment' / l / f'{k}.png', d)
        for p in PECAS:
            shutil.copyfile(A / 'icons' / f'{k}_{p}.png', N / 'textures/item' / f'{k}_{p}.png')
            X.gravar(N / 'models/item' / f'{k}_{p}.json', {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'reinos_a02:item/{k}_{p}'}})
            X.gravar(N / 'items' / f'{k}_{p}.json', {'model': {'type': 'minecraft:model', 'model': f'reinos_a02:item/{k}_{p}'}})

def funcoes():
    F = {}; todos = ['kill @e[tag=reinos_a02_arm]']
    for n, (k, c) in enumerate(CONJUNTOS.items()):
        it = {'head': f'iron_helmet[item_model="reinos_a02:{c["elmo"]}",equippable={{slot:"head"}}]'}
        for p, (nm, slot, base, *_ ) in PECAS.items(): it[slot] = f'{base}[item_model="reinos_a02:{k}_{p}",custom_name={{text:"{nm} · {c["nome"]}",italic:false}},equippable={{slot:"{slot}",asset_id:"reinos_a02:{k}"}}]'
        F[f'vestir_{c["raca"]}'] = [f'item replace entity @s armor.{s} with {v}' for s, v in it.items()]
        t = f'reinos_a02_{k}'
        todos.append(f'summon mannequin ~{-(n - 1.5) * 2.2:.1f} ~ ~4.5 {{Tags:["reinos_a02_arm","{t}"],Rotation:[180f,0f],immovable:true,hide_description:true,profile:{{texture:"reinos_a02:entity/{c["raca"]}"}}}}')
        todos += [f'item replace entity @e[tag={t},limit=1] armor.{s} with {v}' for s, v in it.items()]
    F['mostruario_armaduras'] = todos
    return F
