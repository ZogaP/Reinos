"""Exportação: .bbmodel (Blockbench 5.2, formato java_block 26.3 ou free com animações) e JSON do Minecraft 26.3."""
import base64, io, json, uuid
from pathlib import Path
import numpy as np
from PIL import Image
from .nucleo import FACES, euler, rot

NS = uuid.UUID('6ba7b811-9dad-11d1-80b4-00c04fd430c8')
def uid(*a): return str(uuid.uuid5(NS, 'reinos/A02/' + '/'.join(map(str, a))))
def n4(v): return [round(float(x), 4) + 0.0 for x in v]

def png(a):
    b = io.BytesIO(); Image.fromarray(a, 'RGBA').save(b, 'PNG', optimize=True); return b.getvalue()

def bbmodel(m, display=None, formato='java_block'):
    els, grupos, ordem = [], {}, []
    for i, e in enumerate(m.el):
        if not e.faces: continue
        h = e.dim / 2; u = uid(m.id, i, e.nome)
        fs = {f: ({'uv': e.faces[f]['uv'], 'texture': 0} if f in e.faces else {'uv': [0, 0, 0, 0], 'texture': None}) for f in FACES}
        d = {'name': e.nome, 'box_uv': False, 'rescale': False, 'locked': False, 'light_emission': int(e.brilho), 'render_order': 'default',
             'allow_mirror_modeling': True, 'from': n4(e.c - h), 'to': n4(e.c + h), 'autouv': 0, 'color': len(grupos) % 8,
             'origin': n4(e.c), 'faces': fs, 'type': 'cube', 'uuid': u}
        r = euler(e.R)
        if any(abs(x) > 1e-4 for x in r): d['rotation'] = r
        if e.brilho: d['shade'] = False
        els.append(d)
        if e.grupo not in grupos: grupos[e.grupo] = []; ordem.append(e.grupo)
        grupos[e.grupo].append(u)
    oss = {o.nome: o for o in m.ossos}
    def no(g):
        o = oss.get(g)
        c = list(grupos.get(g, []))
        if o: c += [no(k.nome) for k in m.ossos if k.pai == g]
        return {'name': g, 'origin': o.pivo if o else [8, 8, 8], 'color': 0, 'uuid': uid(m.id, 'g', g), 'export': True, 'mirror_uv': False,
                'isOpen': False, 'locked': False, 'visibility': True, 'autouv': 0, 'children': c}
    out = [no(o.nome) for o in m.ossos if not o.pai] + [no(g) for g in ordem if g not in oss]
    d = {'meta': {'format_version': '4.10', 'model_format': formato, 'box_uv': False}, 'name': m.id, 'parent': '',
         'ambientocclusion': True, 'front_gui_light': True, 'java_block_version': '26.3', 'credit': 'REINOS Renaissance A02',
         'visible_box': [3, 3, 1], 'resolution': {'width': m.T, 'height': m.T}, 'elements': els, 'outliner': out,
         'textures': [{'path': '', 'name': m.id + '.png', 'folder': 'item/' + m.meta.get('pasta', 'a02'), 'namespace': 'reinos_a02', 'id': '0', 'particle': True,
                       'width': m.T, 'height': m.T, 'uv_width': m.T, 'uv_height': m.T, 'render_mode': 'default', 'visible': True, 'internal': True, 'saved': False,
                       'uuid': uid(m.id, 'tex'), 'source': 'data:image/png;base64,' + base64.b64encode(png(m.tex)).decode()}]}
    if display: d['display'] = display
    if m.animacoes:
        d['animations'] = []
        for nome, a in m.animacoes.items():
            an = {}
            for osso, canais in a['ossos'].items():
                ks = []
                for canal, quadros in canais.items():
                    for t, v in quadros:
                        # Blockbench aplica rotação X/Y e posição X de animação com sinal invertido (conferido na interface 5.2.4)
                        v = [-v[0], -v[1] if canal == 'rotation' else v[1], v[2]]
                        ks.append({'channel': canal, 'data_points': [{'x': str(v[0]), 'y': str(v[1]), 'z': str(v[2])}], 'uuid': uid(m.id, nome, osso, canal, t),
                                   'time': t, 'color': -1, 'interpolation': 'catmullrom'})
                an[uid(m.id, 'g', osso)] = {'name': osso, 'type': 'bone', 'keyframes': ks}
            d['animations'].append({'uuid': uid(m.id, 'an', nome), 'name': nome, 'loop': 'loop' if a.get('loop', True) else 'once', 'override': False,
                                    'length': a['dur'], 'snapping': 24, 'selected': False, 'anim_time_update': '', 'blend_weight': '', 'start_delay': '', 'loop_delay': '', 'animators': an})
    return d

def mcjson(m, textura, display=None, osso=None, pivo=None):
    """Modelo de item vanilla. Com `osso`, exporta só aquele osso, com o pivô levado para (8,8,8)."""
    els = []
    for e in m.el:
        if not e.faces or (osso and e.osso != osso): continue
        h = e.dim / 2
        c = e.c if pivo is None else e.c - np.array(pivo) + 8
        d = {'name': e.nome, 'from': n4(c - h), 'to': n4(c + h)}
        r = euler(e.R)
        nz = [i for i in range(3) if abs(r[i]) > 1e-4]
        if len(nz) == 1: d['rotation'] = {'angle': r[nz[0]], 'axis': 'xyz'[nz[0]], 'origin': n4(c)}
        elif nz: d['rotation'] = {'x': r[0], 'y': r[1], 'z': r[2], 'origin': n4(c)}
        if e.brilho: d['light_emission'] = int(e.brilho)
        d['faces'] = {f: {'uv': [round(v * 16 / m.T, 5) for v in q['uv']], 'texture': '#0'} for f, q in e.faces.items()}
        els.append(d)
    o = {'credit': 'REINOS Renaissance A02', 'texture_size': [m.T, m.T], 'gui_light': 'front', 'textures': {'0': textura, 'particle': textura}, 'elements': els}
    if display: o['display'] = display
    return o

def gravar(p, dado):
    p = Path(p); p.parent.mkdir(parents=True, exist_ok=True)
    if isinstance(dado, (bytes, bytearray)): p.write_bytes(dado)
    elif isinstance(dado, str): p.write_text(dado, encoding='utf8')
    else: p.write_text(json.dumps(dado, ensure_ascii=False, indent=1) + '\n', encoding='utf8')
