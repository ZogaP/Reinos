# -*- coding: utf-8 -*-
"""
Converte um modelo do Blockbench (.bbmodel) para o formato de ossos do REINOS Mundo.

- Grupos do Blockbench viram ossos (pivô = origin do grupo; rotação do grupo = pose inicial).
- Cubos girados viram um osso filho com a rotação dele (o formato de item do Minecraft só gira em 1 eixo
  e em passos de 22,5°; como cada osso é um ItemDisplay com matriz própria, qualquer rotação funciona).
- O papel de cada osso (perna, asa, cabeça, cauda...) sai do nome do grupo; dá para corrigir no mapa.
- Textura embutida é exportada; UV por face ou box UV.

Uso: python3 importar_bbmodel.py arquivo.bbmodel nome_no_jogo [--girar 180] [--escala 1.0]
Gera: importados/<nome>/textura*.png e importados/<nome>/rig.json (lido pelo gerar.py).
"""
import argparse, base64, io, json, math, re, sys
from pathlib import Path
from PIL import Image

PAPEIS = [
    (r'(front|f|fore|arm)?[_ ]?(left|l)[_ ]?(front|f)?[_ ]?leg|leg[_ ]?(front|f)[_ ]?(left|l)|leg_?fl|fl_?leg|frontleftleg', 'perna_fe'),
    (r'(front|f)?[_ ]?(right|r)[_ ]?(front|f)?[_ ]?leg|leg[_ ]?(front|f)[_ ]?(right|r)|leg_?fr|fr_?leg|frontrightleg', 'perna_fd'),
    (r'(back|b|hind|rear)[_ ]?(left|l)[_ ]?leg|leg[_ ]?(back|b|hind)[_ ]?(left|l)|leg_?bl|bl_?leg|backleftleg|hindleftleg', 'perna_te'),
    (r'(back|b|hind|rear)[_ ]?(right|r)[_ ]?leg|leg[_ ]?(back|b|hind)[_ ]?(right|r)|leg_?br|br_?leg|backrightleg|hindrightleg', 'perna_td'),
    (r'(left|l)[_ ]?leg|leg[_ ]?(left|l)|leftleg', 'perna_fe'),
    (r'(right|r)[_ ]?leg|leg[_ ]?(right|r)|rightleg', 'perna_fd'),
    (r'(left|l)[_ ]?arm|arm[_ ]?(left|l)|leftarm', 'braco_e'),
    (r'(right|r)[_ ]?arm|arm[_ ]?(right|r)|rightarm', 'braco_d'),
    (r'(left|l)[_ ]?wing|wing[_ ]?(left|l)|leftwing', 'asa_e'),
    (r'(right|r)[_ ]?wing|wing[_ ]?(right|r)|rightwing', 'asa_d'),
    (r'(left|l)[_ ]?fin|fin[_ ]?(left|l)', 'nadadeira_e'),
    (r'(right|r)[_ ]?fin|fin[_ ]?(right|r)', 'nadadeira_d'),
    (r'jaw|mouth|mandible', 'mandibula'),
    (r'lid|tampa', 'tampa'),
    (r'head|cabeca|skull', 'cabeca'),
    (r'tail|cauda', 'cauda'),
    (r'^body$|torso|corpo|chest', 'corpo'),
]

def papel(nome):
    n = nome.lower().replace('-', '_')
    for rx, p in PAPEIS:
        if re.search(rx, n): return p
    return None

def ler_texturas(bb, saida, nome):
    arqs = []
    for i, t in enumerate(bb.get('textures', [])):
        src = t.get('source', '')
        if not src.startswith('data:image'): raise SystemExit(f'textura {i} não está embutida no .bbmodel')
        img = Image.open(io.BytesIO(base64.b64decode(src.split(',', 1)[1]))).convert('RGBA')
        caminho = saida / f'textura{i}.png'; img.save(caminho); arqs.append((caminho, img.size, t.get('uuid'), t.get('id', str(i))))
    return arqs

def faces_box_uv(e, tw, th):
    """UV no modo box (estilo entidade): devolve uv por face em pixels."""
    w, h, d = [abs(e['to'][k] - e['from'][k]) for k in range(3)]
    u, v = e.get('uv_offset', [0, 0])
    return {
        'east': [u, v + d, u + d, v + d + h], 'north': [u + d, v + d, u + d + w, v + d + h],
        'west': [u + d + w, v + d, u + d + w + d, v + d + h], 'south': [u + d + w + d, v + d, u + 2 * d + 2 * w, v + d + h],
        'up': [u + d + w, v + d, u + d, v], 'down': [u + d + 2 * w, v, u + d + w, v + d],
    }

def converter(arq, nome, girar=180, escala=1.0):
    bb = json.loads(Path(arq).read_text(encoding='utf-8'))
    saida = Path(__file__).parent / 'importados' / nome; saida.mkdir(parents=True, exist_ok=True)
    texs = ler_texturas(bb, saida, nome)
    res = bb.get('resolution', {'width': 16, 'height': 16})
    tw, th = res.get('width', 16), res.get('height', 16)
    box = bb.get('meta', {}).get('box_uv', False)
    elems = {e['uuid']: e for e in bb['elements'] if e.get('type', 'cube') == 'cube'}

    ossos = []
    def visitar(no, pai_nome, pai_pivo):
        if isinstance(no, str):  # cubo solto no topo
            return [no]
        g_nome = re.sub(r'[^a-z0-9_]', '_', no.get('name', 'osso').lower()) or 'osso'
        base = g_nome; k = 2
        while any(o['nome'] == g_nome for o in ossos): g_nome = f'{base}_{k}'; k += 1
        pivo = no.get('origin', [0, 0, 0])
        o = dict(nome=g_nome, pivo=pivo, pai=pai_nome, papel=papel(no.get('name', '')), rot=no.get('rotation', [0, 0, 0]), cubos=[])
        ossos.append(o)
        for filho in no.get('children', []):
            if isinstance(filho, str):
                e = elems.get(filho)
                if not e or e.get('visibility') is False: continue
                rot = e.get('rotation', [0, 0, 0])
                if any(abs(r) > 1e-6 for r in rot):
                    sub = dict(nome=f'{g_nome}_r{len(ossos)}', pivo=e.get('origin', pivo), pai=g_nome, papel=None, rot=rot, cubos=[e])
                    ossos.append(sub)
                else:
                    o['cubos'].append(e)
            else:
                visitar(filho, g_nome, pivo)
    soltos = []
    for no in bb.get('outliner', []):
        r = visitar(no, None, [0, 0, 0])
        if r: soltos += r
    if soltos:
        ossos.insert(0, dict(nome='raiz', pivo=[0, 0, 0], pai=None, papel='corpo', rot=[0, 0, 0], cubos=[elems[u] for u in soltos if u in elems]))

    # centraliza: pés em y=0, centro em x/z=0
    pts = [c[k] for o in ossos for e in o['cubos'] for c in (e['from'], e['to']) for k in (0,)]
    xs = [v for o in ossos for e in o['cubos'] for v in (e['from'][0], e['to'][0])]
    ys = [v for o in ossos for e in o['cubos'] for v in (e['from'][1], e['to'][1])]
    zs = [v for o in ossos for e in o['cubos'] for v in (e['from'][2], e['to'][2])]
    dx, dy, dz = -(min(xs) + max(xs)) / 2, -min(ys), -(min(zs) + max(zs)) / 2

    modelos, meta = {}, []
    for o in ossos:
        pv = [o['pivo'][0] + dx, o['pivo'][1] + dy, o['pivo'][2] + dz]
        ext = max([abs(e[c][k] + (dx, dy, dz)[k] - pv[k]) for e in o['cubos'] for c in ('from', 'to') for k in range(3)] + [0])
        fator = 1.0 if ext <= 23.5 else 23.5 / ext
        els = []
        for e in o['cubos']:
            inf = e.get('inflate', 0)
            de = [8 + (e['from'][k] - inf + (dx, dy, dz)[k] - pv[k]) * fator for k in range(3)]
            at = [8 + (e['to'][k] + inf + (dx, dy, dz)[k] - pv[k]) * fator for k in range(3)]
            faces = {}
            uvs = faces_box_uv(e, tw, th) if (box or e.get('box_uv')) else None
            for f, fd in e.get('faces', {}).items():
                if fd.get('texture') is None: continue
                uv = uvs[f] if uvs else fd.get('uv', [0, 0, tw, th])
                ti = fd['texture'] if isinstance(fd['texture'], int) else next((i for i, t in enumerate(texs) if t[2] == fd['texture']), 0)
                tws, ths = texs[ti][1]
                fx, fy = 16 / tws * (tws / tw), 16 / ths * (ths / th)
                face = {'uv': [round(uv[0] * fx, 4), round(uv[1] * fy, 4), round(uv[2] * fx, 4), round(uv[3] * fy, 4)], 'texture': f'#{ti}'}
                if fd.get('rotation'): face['rotation'] = fd['rotation']
                faces[f] = face
            if faces: els.append({'from': [round(v, 4) for v in de], 'to': [round(v, 4) for v in at], 'faces': faces})
        modelos[o['nome']] = {'textures': {str(i): f'reinos_mundo:rig/{nome}_{i}' for i in range(len(texs))} | {'particle': f'reinos_mundo:rig/{nome}_0'},
                              'elements': els}
        meta.append(dict(nome=o['nome'], pivo=[round(v, 4) for v in pv], pai=o['pai'], papel=o['papel'],
                         rot=[-o['rot'][0], -o['rot'][1], o['rot'][2]], fator=round(1 / fator, 4)))
    rig = dict(nome=nome, girar=girar, escala=escala, ossos=meta, modelos=modelos, texturas=[str(t[0].name) for t in texs],
               animacoes=[a.get('name') for a in bb.get('animations', [])])
    (saida / 'rig.json').write_text(json.dumps(rig, ensure_ascii=False, indent=1), encoding='utf-8')
    papeis = {m['nome']: m['papel'] for m in meta}
    print(f'{nome}: {len(meta)} ossos, {sum(len(m["elements"]) for m in modelos.values())} cubos, papéis: {papeis}')
    return rig

if __name__ == '__main__':
    ap = argparse.ArgumentParser()
    ap.add_argument('arquivo'); ap.add_argument('nome')
    ap.add_argument('--girar', type=float, default=180); ap.add_argument('--escala', type=float, default=1.0)
    a = ap.parse_args()
    converter(a.arquivo, a.nome, a.girar, a.escala)
