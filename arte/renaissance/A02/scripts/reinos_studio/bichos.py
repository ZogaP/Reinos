"""Criaturas: fonte .bbmodel com ossos e animações, um modelo de item por osso (formato do Esqueleto.java),
fragmento de catálogo, folha conceitual, prévias, GIFs e funções de teste no jogo."""
import hashlib, json, math
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from . import exportar as X, render as R, rig as G, validar as V, boneco as B
from .nucleo import rot, FACES
from .colecao.criaturas import ITENS, ESCALA
from .conjuntos import AUTORIA

FUNDO = ('46566a', '1d232c')
MEDIDA = {'idle': (2.6, lambda u: (0, 0, u * 2 * math.pi / .12, False)), 'andar': (.9, lambda u: (u * 2 * math.pi, 1, u * 2 * math.pi / .12, False)), 'atacar': (.63, lambda u: (0, 0, u * 2 * math.pi / .5, True)), 'recolher': (2.4, lambda u: (0, 0, 0, False, u))}
NOTAS = {
 'ent_guardiao': ('IRON_GOLEM', 'Guardião de casca viva: tronco largo, punhos de pedra, copa viva nos ombros. Direção do golem de musgo pedida no briefing, com rosto, raízes e coração de cristal próprios de REINOS.'),
 'javali': ('HORSE', 'Montaria robusta: cernelha alta, crina escura em degraus e presas claras que marcam a leitura do rosto.'),
 'rastejador_cristal': ('ZOMBIE', 'Aracnídeo de basalto que carrega um jardim de cristais; o brilho fica só nos cristais, olhos e veio do dorso.'),
 'caracol_musgo': ('ARMADILLO', 'Caracol dócil de concha em espiral quadrada, musgo escorrendo e cogumelos que justificam a tosquia.')}

def _kw(v): return dict(zip(('fase', 'amp', 't', 'atacando', 'rec'), v))
def fazer(f): m = f(); G.animar(m); m.fechar(); return m

def quads(m, **k):
    M = G.matrizes(m, **k); q = []
    for b in m.ossos: q += R.quads_mc(X.mcjson(m, 'x', osso=b.nome), m.tex, M[b.nome])
    return q

def fator_osso(m, o):
    """Osso grande demais para -16..32 é gravado reduzido; o catálogo já tem 'fator' para devolver o tamanho."""
    pior = 1
    for e in m.el:
        if e.osso != o.nome or not e.faces: continue
        for c, h, p in zip(e.c, e.dim / 2, o.pivo): pior = max(pior, (c + h - p) / 24, (p - c + h) / 24)
    return math.ceil(pior * 1e4) / 1e4

def _partes(A, chave): return A / 'models' / 'criaturas' / chave

def gerar_um(A, f):
    m = fazer(f); k = m.meta['chave']; fat = {}
    X.gravar(A / 'sources/criaturas' / f'{k}.bbmodel', X.bbmodel(m, None, 'free')); X.gravar(A / 'textures/criaturas' / f'{k}.png', X.png(m.tex))
    arqs = [f'sources/criaturas/{k}.bbmodel', f'textures/criaturas/{k}.png']; erros, avisos, nel, nf = [], [], 0, 0
    for o in m.ossos:
        j = X.mcjson(m, f'reinos_a02:item/criatura_{k}', osso=o.nome, pivo=o.pivo); fat[o.nome] = fator_osso(m, o)
        if fat[o.nome] > 1:
            for e in j['elements']:
                for c in ('from', 'to'): e[c] = X.n4([(v - 8) / fat[o.nome] + 8 for v in e[c]])
                if 'rotation' in e: e['rotation']['origin'] = X.n4([(v - 8) / fat[o.nome] + 8 for v in e['rotation']['origin']])
        r = f'models/criaturas/{k}/{o.nome}.json'; X.gravar(A / r, j); arqs.append(r)
        v = V.validar(A / r, A / f'textures/criaturas/{k}.png', 99, False); erros += [f'{o.nome}: {x}' for x in v['erros']]; avisos += [f'{o.nome}: {x}' for x in v['avisos'] if 'texel' not in x or fat[o.nome] == 1]; nel += v['elementos']; nf += v['faces']
    solto = V.soltos(X.mcjson(m, 'x'))  # conexão vale para o corpo montado, não por osso
    if solto: erros.append('desconectados: ' + ', '.join(solto))
    cat = [{'nome': o.nome, 'pivo': list(o.pivo), 'pai': o.pai, 'papel': o.papel, 'rot': [0, 0, 0], 'fator': fat[o.nome]} for o in m.ossos]
    lo, hi = m.limites(); esc = ESCALA[k]
    X.gravar(A / 'manifests/criaturas' / f'{k}.json', {'id': k, 'nome': m.meta['nome'], 'familia': 'criatura', 'raca': 'mundo', 'versao': 'A02', 'conceito': NOTAS[k][1], 'base_vanilla_no_catalogo': NOTAS[k][0],
        'dimensoes_px': [round(float(x), 1) for x in hi - lo], 'escala_base': esc, 'altura_blocos': round(float(hi[1]) / 16 * esc, 2), 'tecnico': {'ok': not erros, 'erros': erros, 'avisos': avisos, 'elementos': nel, 'faces': nf, 'textura': m.T, 'ossos': len(m.ossos)},
        'animacoes': {n: {'duracao_s': a['dur'], 'ossos': list(a['ossos'])} for n, a in m.animacoes.items()},
        'arquivos': {a: hashlib.sha256((A / a).read_bytes()).hexdigest() for a in arqs}, 'previas': [f'previews/criaturas/{k}_{p}.png' for p in ('frente', 'lado', 'costas', 'perspectiva')] + [f'animations/{k}_{n}.gif' for n in m.animacoes], 'folha': f'concepts/{k}.png',
        'integracao_servidor': {'estado': 'NÃO integrado; arte e dados apenas', 'fragmento_catalogo': {k: {'rig': k, 'escala_base': esc, 'ossos': cat}}, 'chave_modelo': f'reinos_mundo:rig_{k}_<osso>', 'observacao': 'Papéis já existentes em Esqueleto.java; sem código Java novo' + ('; a animação recolher é só arte e exigiria um papel novo no servidor' if m.meta.get('passivo') else '') + '. Comportamento, atributos e IA não foram tocados.'}, **AUTORIA})
    return k, not erros, erros, avisos, nel, len(m.ossos)

def _fonte(t):
    for n in ('segoeuib.ttf' if t < 0 else 'segoeui.ttf', 'arial.ttf'):
        try: return ImageFont.truetype('C:/Windows/Fonts/' + n, abs(t))
        except OSError: pass
    return ImageFont.load_default()

def previas_um(A, f, skin):
    m = fazer(f); k = m.meta['chave']; q = quads(m); (A / 'previews/criaturas').mkdir(parents=True, exist_ok=True)
    cams = {'frente': (0, 4), 'lado': (-90, 4), 'costas': (180, 4), 'perspectiva': (-35, 18)}; im = {}
    for n, (y, p) in cams.items():
        im[n] = R.desenhar(q, (640, 640), R.camera(y, p), ss=2, persp=.004 if n == 'perspectiva' else 0, fundo=FUNDO, sombra=True); im[n].save(A / 'previews/criaturas' / f'{k}_{n}.png')
    # folha conceitual: silhueta, giro, paleta e escala real ao lado de um jogador
    W, H = 1600, 1000; S = Image.new('RGB', (W, H), '#171c24'); d = ImageDraw.Draw(S)
    d.text((48, 34), m.meta['nome'], font=_fonte(-44), fill='#f1e6cf'); d.multiline_text((48, 96), _quebra(NOTAS[k][1], 92), font=_fonte(22), fill='#a9b4c2', spacing=6)
    for i, n in enumerate(('frente', 'lado', 'costas')): S.paste(im[n].convert('RGB').resize((340, 340), 3), (48 + 356 * i, 190)); d.text((52 + 356 * i, 534), n, font=_fonte(18), fill='#7f8b9a')
    si = R.desenhar(q, (340, 340), R.camera(-35, 18), ss=2, contorno=False); a = np.array(si.convert('RGBA')); sil = Image.new('RGB', (340, 340), '#c9b48a'); sil.paste('#171c24', (0, 0), Image.fromarray(a[..., 3])); S.paste(sil, (48, 590)); d.text((52, 936), 'silhueta', font=_fonte(18), fill='#7f8b9a')
    e = ESCALA[k]; jog = B.jogador(skin, ''); lado = []
    # jogador vanilla: 32 px de modelo = 1,875 bloco (escala 0,9375)
    for (O, U, Vv, N, *r), dx, s, gira in [(x, 17 + 10, .9375, True) for x in jog] + [(x, -9, e, False) for x in q]:
        Q = rot(0, 180, 0) if gira else np.eye(3); lado.append((Q @ O * s + np.array([dx, 0, 0]), Q @ U * s, Q @ Vv * s, Q @ N, *r))
    S.paste(R.desenhar(lado, (696, 340), R.camera(-20, 8), ss=2, fundo=FUNDO, sombra=True).convert('RGB'), (404, 590)); d.text((408, 936), f'escala no jogo ao lado de um jogador (escala_base {e})', font=_fonte(18), fill='#7f8b9a')
    cores, n = np.unique(m.tex[m.tex[..., 3] > 0][:, :3], axis=0, return_counts=True); cores = cores[np.argsort(-n)][:24]; cores = cores[np.argsort(cores @ [.3, .59, .11])]
    d.text((1140, 190), 'paleta extraída da textura', font=_fonte(18), fill='#7f8b9a')
    for i, c in enumerate(cores): d.rectangle([1140 + (i % 8) * 50, 222 + i // 8 * 50, 1184 + (i % 8) * 50, 266 + i // 8 * 50], fill=tuple(int(v) for v in c))
    for i, (n, (dur, fn)) in enumerate((n, MEDIDA[n]) for n in m.animacoes):
        kw = _kw(fn(.22 if n == 'andar' else .25 if n != 'recolher' else .4)); S.paste(R.desenhar(quads(m, **kw), (200, 200), R.camera(-60, 12), ss=2, fundo=FUNDO).convert('RGB'), (1140 + (i % 2) * 212, 400 + i // 2 * 236)); d.text((1144 + (i % 2) * 212, 604 + i // 2 * 236), n, font=_fonte(18), fill='#7f8b9a')
    d.text((1140, 890), f'{len(m.ossos)} ossos · {len(m.el)} elementos · textura {m.T}px', font=_fonte(20), fill='#f1e6cf')
    (A / 'concepts').mkdir(exist_ok=True); S.save(A / 'concepts' / f'{k}.png')
    return k

def gif_um(A, f, n):
    m = fazer(f); k = m.meta['chave']; dur, fn = MEDIDA[n]; N = 14; L = []; lo, hi = m.limites(); foco = (0, float(hi[1]) / 2, 0); esc = 300 / float(max(np.linalg.norm([(hi - lo)[0], (hi - lo)[2]]), hi[1]) * 1.12)
    for i in range(N):
        kw = _kw(fn(i / N)); L.append(R.desenhar(quads(m, **kw), (360, 360), R.camera(-50, 14), foco=foco, escala=esc, ss=2, fundo=('2c3644', '2c3644')).convert('RGB').quantize(255, dither=0))
    (A / 'animations').mkdir(exist_ok=True); L[0].save(A / 'animations' / f'{k}_{n}.gif', save_all=True, append_images=L[1:], duration=max(20, round(dur * 1000 / N / 10) * 10), loop=0); return f'{k}_{n}'

def _quebra(t, n):
    L, l = [], ''
    for p in t.split():
        if len(l) + len(p) > n: L.append(l); l = ''
        l += p + ' '
    return '\n'.join(L + [l])

def no_pack(A, N):
    import shutil
    for f in ITENS:
        k = f.__name__; t = N / 'textures/item' / f'criatura_{k}.png'; t.parent.mkdir(parents=True, exist_ok=True); shutil.copyfile(A / 'textures/criaturas' / f'{k}.png', t)
        for p in sorted(_partes(A, k).glob('*.json')):
            d = N / 'models/item/criatura' / f'{k}_{p.stem}.json'; d.parent.mkdir(parents=True, exist_ok=True); shutil.copyfile(p, d)
            X.gravar(N / 'items' / f'rig_{k}_{p.stem}.json', {'model': {'type': 'minecraft:model', 'model': f'reinos_a02:item/criatura/{k}_{p.stem}'}})

def _quat(Q):
    w = math.sqrt(max(0, 1 + np.trace(Q))) / 2
    if w > 1e-3: v = [(Q[2, 1] - Q[1, 2]) / (4 * w), (Q[0, 2] - Q[2, 0]) / (4 * w), (Q[1, 0] - Q[0, 1]) / (4 * w), w]
    else: i = int(np.argmax(np.diag(Q))); v = [0, 0, 0, 0]; v[i] = 1
    return '[' + ','.join(f'{x:.5f}f' for x in v) + ']'

def _transf(m, o, M, e, fat):
    T = (M[:3, :3] @ np.array(o.pivo, float) + M[:3, 3]) / 16 * e; s = e * fat
    # o cliente gira 180° em Y o conteúdo do item_display; right_rotation desfaz, como em criaturas.girar-modelo
    return f'{{translation:[{T[0]:.4f}f,{T[1]:.4f}f,{T[2]:.4f}f],left_rotation:{_quat(M[:3, :3])},right_rotation:[0f,1f,0f,0f],scale:[{s:.4f}f,{s:.4f}f,{s:.4f}f]}}'

def funcoes(quadros=8):
    """Mostruário parado e três laços animados por função agendada (só para teste; o servidor usa Esqueleto.java)."""
    F = {}; S = ['kill @e[tag=reinos_a02_cri]', 'scoreboard objectives add reinos_a02 dummy']; lugar = {'ent_guardiao': 3.6, 'javali': 1.1, 'rastejador_cristal': -1.2, 'caracol_musgo': -3.6}
    ms = [fazer(f) for f in ITENS]
    for m in ms:
        k = m.meta['chave']; M = G.matrizes(m)
        for o in m.ossos: S.append(f'summon item_display ~{lugar[k]} ~ ~6 {{Tags:["reinos_a02_cri","a02_{k}_{o.nome}"],item_display:"none",Rotation:[180f,0f],interpolation_duration:2,item:{{id:"paper",count:1,components:{{"minecraft:item_model":"reinos_a02:rig_{k}_{o.nome}"}}}},transformation:{_transf(m, o, M[o.nome], ESCALA[k], fator_osso(m, o))}}}')
    F['mostruario_criaturas'] = S
    for n, (dur, fn) in MEDIDA.items():
        tk = max(1, round(dur * 20 / quadros))
        for i in range(quadros):
            kw = _kw(fn(i / quadros)); L = []
            for m in ms:
                if n not in m.animacoes: continue
                M = G.matrizes(m, **kw); k = m.meta['chave']
                L += [f'data merge entity @e[tag=a02_{k}_{o.nome},limit=1] {{start_interpolation:0,interpolation_duration:{tk},transformation:{_transf(m, o, M[o.nome], ESCALA[k], fator_osso(m, o))}}}' for o in m.ossos]
            F[f'anim/{n}_{i}'] = L + [f'schedule function reinos_a02:anim/{n}_{(i + 1) % quadros} {tk}t replace']
        F[f'criaturas_{n}'] = [f'schedule clear reinos_a02:anim/{x}_{i}' for x in MEDIDA for i in range(quadros)] + [f'function reinos_a02:anim/{n}_0']
    F['criaturas_parar'] = [f'schedule clear reinos_a02:anim/{x}_{i}' for x in MEDIDA for i in range(quadros)]
    return F
