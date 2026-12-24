"""Criaturas A03. Uso: python gerar.py gerar|folha|pacote [--saida png]"""
import hashlib, json, math, sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
import numpy as np
from PIL import Image
import colecao as C
from reinos_studio import bichos as Z, exportar as X, render as R, rig as G, validar as V

A = Path(__file__).resolve().parent; FUNDO = ('46566a', '1d232c')
_pose = G.pose
def pose(papel, seg, fase, amp, t, atacando):
    """Completa o espelho de Esqueleto.java com asas e nadadeiras, que a A02 não usava."""
    if papel in ('asa_e', 'asa_d'): return 0, 0, math.sin(t * .7) * .85 * (1 if papel == 'asa_e' else -1)
    if papel in ('nadadeira_e', 'nadadeira_d'): return 0, 0, math.sin(t * .25) * .45 * (1 if papel == 'nadadeira_e' else -1)
    return _pose(papel, seg, fase, amp, t, atacando)
G.pose = pose
def a03(o): return json.loads(json.dumps(o, ensure_ascii=False).replace('reinos_a02', 'reinos_a03').replace('Renaissance A02', 'Renaissance A03'))

def gerar_rig(f):
    m = Z.fazer(f); k = m.meta['chave']; er, av, nel = [], [], 0; ossos = []
    X.gravar(A / f'sources/{k}.bbmodel', a03(X.bbmodel(m, None, 'free'))); X.gravar(A / f'textures/{k}.png', X.png(m.tex)); arqs = [f'sources/{k}.bbmodel', f'textures/{k}.png']
    for o in m.ossos:
        fat = Z.fator_osso(m, o); j = a03(X.mcjson(m, f'reinos_a03:item/criatura_{k}', osso=o.nome, pivo=o.pivo))
        if fat > 1:
            enc = lambda L: X.n4([(v - 8) / fat + 8 for v in L])
            for e in j['elements']:
                for c in ('from', 'to'): e[c] = enc(e[c])
                if 'rotation' in e: e['rotation']['origin'] = enc(e['rotation']['origin'])
        r = f'models/{k}/{o.nome}.json'; X.gravar(A / r, j); arqs.append(r); v = V.validar(A / r, A / f'textures/{k}.png', 99, False); nel += v['elementos']
        er += [f'{o.nome}: {x}' for x in v['erros']]; av += [f'{o.nome}: {x}' for x in v['avisos'] if 'texel' not in x]
        ossos.append({'nome': o.nome, 'pivo': [float(v) for v in o.pivo], 'pai': o.pai, 'papel': o.papel, 'rot': [0, 0, 0], 'fator': fat})
    solto = V.soltos(X.mcjson(m, 'x'))
    if solto: er.append('desconectados: ' + ', '.join(solto))
    lo, hi = m.limites()
    X.gravar(A / f'manifests/{k}.json', {'id': k, 'nome': m.meta['nome'], 'familia': 'criatura', 'versao': 'A03', 'dimensoes_px': [round(float(x), 1) for x in hi - lo], 'escala_no_catalogo': C.ESCALA[k], 'tecnico': {'ok': not er, 'erros': er, 'avisos': av, 'elementos': nel, 'ossos': len(ossos), 'textura': m.T}, 'animacoes': list(m.animacoes), 'ossos': ossos,
        'arquivos': {a: hashlib.sha256((A / a).read_bytes()).hexdigest() for a in arqs}, 'autoria': 'REINOS Renaissance, produzido com Claude (Asset Studio A03)', 'licenca': 'Propriedade do projeto REINOS; criação original, sem geometria ou textura de terceiros'})
    print('OK  ' if not er else 'ERRO', k, nel, 'el', len(ossos), 'ossos', m.T, 'px', er[:4], av[:2]); return not er

def gerar_fixo(f):
    m = f(); m.fechar(); k = m.id; X.gravar(A / f'sources/{k}.bbmodel', a03(X.bbmodel(m))); X.gravar(A / f'textures/{k}.png', X.png(m.tex)); X.gravar(A / f'models/{k}.json', a03(X.mcjson(m, f'reinos_a03:item/criatura_{k}'))); v = V.validar(A / f'models/{k}.json', A / f'textures/{k}.png')
    X.gravar(A / f'manifests/{k}.json', {'id': k, 'nome': m.meta['nome'], 'familia': 'criatura fixa', 'versao': 'A03', 'tecnico': v, 'autoria': 'REINOS Renaissance, produzido com Claude (Asset Studio A03)', 'licenca': 'Propriedade do projeto REINOS; criação original, sem geometria ou textura de terceiros'})
    print('OK  ' if v['ok'] else 'ERRO', k, v['elementos'], 'el', v['erros'][:3], v['avisos'][:2]); return v['ok']

def folha(saida):
    L = []
    for f in C.RIGS:
        m = Z.fazer(f); I = [R.desenhar(Z.quads(m), (360, 380), R.camera(-35, 16), ss=2, fundo=FUNDO, sombra=True), R.desenhar(Z.quads(m, fase=1.4, amp=1, t=2.2), (360, 260), R.camera(-90, 6), ss=2, fundo=FUNDO), R.desenhar(Z.quads(m, t=3.2, atacando=True), (360, 260), R.camera(20, 10), ss=2, fundo=FUNDO)]; L.append(np.vstack([np.array(i.convert('RGB')) for i in I]))
    for f in C.FIXOS:
        m = f(); m.fechar(); q = R.quads_mc(X.mcjson(m, 'x'), m.tex); L.append(np.vstack([np.array(R.desenhar(q, (360, h), R.camera(y, p), ss=2, fundo=FUNDO).convert('RGB')) for h, y, p in ((380, -35, 16), (260, -90, 6), (260, 20, 10))]))
    Image.fromarray(np.hstack(L)).save(saida)

def pacote():
    N = A.parent / 'resource-pack/assets/reinos_a03'; J = lambda p, o: X.gravar(p, json.dumps(o, ensure_ascii=False, separators=(',', ':')) + '\n'); ossos = {}
    for f in C.RIGS:
        k = f.__name__; ossos[k] = json.loads((A / f'manifests/{k}.json').read_text(encoding='utf8'))['ossos']; X.gravar(N / f'textures/item/criatura_{k}.png', (A / f'textures/{k}.png').read_bytes())
        for o in ossos[k]: J(N / f'models/item/criatura/{k}_{o["nome"]}.json', json.loads((A / f'models/{k}/{o["nome"]}.json').read_text(encoding='utf8'))); J(N / f'items/rig_{k}_{o["nome"]}.json', {'model': {'type': 'minecraft:model', 'model': f'reinos_a03:item/criatura/{k}_{o["nome"]}'}})
    for f in C.FIXOS:
        k = f.__name__; X.gravar(N / f'textures/item/criatura_{k}.png', (A / f'textures/{k}.png').read_bytes()); J(N / f'models/item/criatura_{k}.json', json.loads((A / f'models/{k}.json').read_text(encoding='utf8'))); J(N / f'items/criatura_{k}.json', {'model': {'type': 'minecraft:model', 'model': f'reinos_a03:item/criatura_{k}'}})
    X.gravar(A / 'ossos.json', json.dumps(ossos, ensure_ascii=False, indent=1) + '\n'); print(len(ossos), 'criaturas com ossos e', len(C.FIXOS), 'modelos fixos no pacote')

if __name__ == '__main__':
    sys.stdout.reconfigure(encoding='utf8'); a = sys.argv[1]
    if a == 'gerar': sys.exit(not all([gerar_rig(f) for f in C.RIGS] + [gerar_fixo(f) for f in C.FIXOS]))
    if a == 'folha': folha(sys.argv[2])
    if a == 'pacote': pacote()
