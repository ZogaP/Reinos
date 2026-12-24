#!/usr/bin/env python3
"""Aplica a coleção Renaissance aos packs oficiais, sempre com o mesmo resultado para a mesma entrada.

Uso: python scripts/aplicar_renaissance.py [--conferir]
Entrada: arte/renaissance-integracao/a02 (cópia da A02) e arte/skins.
Saída: src/main/resources/{REINOS-pack.zip,visuais.json} e mundo/src/main/resources/{mundo-pack.zip,catalogo.json}.
Rode de novo depois de mundo/ferramentas/gerar.py, que recria o pack do Mundo do zero.
"""
import io, json, re, sys, zipfile
from pathlib import Path
from PIL import Image

R = Path(__file__).resolve().parents[1]
FONTE = R / 'arte/renaissance-integracao/a02'
A = FONTE / 'assets/reinos_a02'
PACK, PACK_MUNDO = R / 'src/main/resources/REINOS-pack.zip', R / 'mundo/src/main/resources/mundo-pack.zip'
CATALOGO, VISUAIS = R / 'mundo/src/main/resources/catalogo.json', R / 'src/main/resources/visuais.json'

# chave que o plugin já grava nos itens -> modelo A02
RACIAIS = {
    'humano_1': 'humano_espada_milicia', 'humano_2': 'humano_espada_cavaleiro', 'humano_3': 'humano_espada_legado',
    'anao_1': 'anao_picareta_martelo_aprendiz', 'anao_2': 'anao_picareta_martelo_veio', 'anao_3': 'anao_picareta_martelo_forja',
    'elfo_1': 'elfo_arco_galho', 'elfo_2': 'elfo_arco_luar', 'elfo_3': 'elfo_arco_madeira_viva',
    'tritao_1': 'tritao_tridente_pescador', 'tritao_2': 'tritao_tridente_coral', 'tritao_3': 'tritao_tridente_mares'}
MUNDO = {'adaga': 'humano_adaga_batedor', 'martelo_guerra': 'humano_martelo_juramento', 'cajado_cura': 'elfo_cajado_raiz'}
OFICIOS = {'lenhador': 'LENHADOR', 'agricultor': 'FAZENDEIRO', 'minerador': 'MINERADOR', 'cacador': 'CACADOR', 'ferreiro': 'FERREIRO'}
CRIATURAS = ('javali', 'caracol_musgo', 'ent_guardiao', 'rastejador_cristal')


def ler_zip(p):
    with zipfile.ZipFile(p) as z:
        return {n: z.read(n) for n in z.namelist() if not n.endswith('/')}


def zip_bytes(d):
    b = io.BytesIO()
    with zipfile.ZipFile(b, 'w', zipfile.ZIP_DEFLATED, compresslevel=9) as z:
        for n in sorted(d):
            i = zipfile.ZipInfo(n, (2026, 12, 24, 0, 0, 0)); i.compress_type = zipfile.ZIP_DEFLATED; i.external_attr = 0o644 << 16
            z.writestr(i, d[n])
    return b.getvalue()


def js(o): return json.dumps(o, ensure_ascii=False, separators=(',', ':')).encode()


def png(im):
    """PNG sem perda; usa paleta indexada quando a imagem tem até 256 cores."""
    cores = im.getcolors(256)
    if cores:
        cores = sorted((c for _, c in cores), key=lambda c: (c[3], c)); ind = {c: i for i, c in enumerate(cores)}
        p = Image.new('P', im.size); p.putpalette([v for c in cores for v in c[:3]]); p.putdata([ind[c] for c in im.getdata()])
        b = io.BytesIO(); p.save(b, 'PNG', optimize=True, transparency=bytes(c[3] for c in cores))
        if list(Image.open(io.BytesIO(b.getvalue())).convert('RGBA').getdata()) == list(im.getdata()): return b.getvalue()
    b = io.BytesIO(); im.save(b, 'PNG', optimize=True); return b.getvalue()


def trocar(d, origem, ns, destino, item):
    """Copia definição, modelos (com estados) e texturas de `origem` para `ns:item/<destino>`, na definição items/<item>."""
    pre = f'assets/{ns}'; antigo = re.compile(re.escape(f'{pre}/') + r'(models|textures)/item/' + re.escape(destino) + r'(_gui|_puxando_\d|_carregando|_bloqueando)?\.(json|png)$')
    for n in [n for n in d if antigo.match(n)]: del d[n]
    troca = lambda t: re.sub(r'reinos_a02:item/' + re.escape(origem) + r'(?=["_])', f'{ns}:item/{destino}', t)
    ok = lambda f: f.stem == origem or re.fullmatch(re.escape(origem) + r'_(gui|puxando_\d|carregando|bloqueando)', f.stem)
    d[f'{pre}/items/{item}.json'] = js(json.loads(troca((A / f'items/{origem}.json').read_text(encoding='utf8'))))
    for f in (A / 'models/item').glob(origem + '*.json'):
        if ok(f):
            t = troca(f.read_text(encoding='utf8'))
            if 'reinos_a02:' in t: raise SystemExit(f'referência não convertida em {f.name}')
            d[f'{pre}/models/item/{destino}{f.stem[len(origem):]}.json'] = js(json.loads(t))
    for f in (A / 'textures/item').glob(origem + '*.png'):
        if ok(f): d[f'{pre}/textures/item/{destino}{f.stem[len(origem):]}.png'] = f.read_bytes()


def braco_fino(roupa):
    """Skins femininas têm braço de 3 px: tira uma coluna da frente, das costas, do topo e da base."""
    s = roupa.copy()
    for x, y in ((40, 32), (48, 48)):
        s.paste((0, 0, 0, 0), (x, y, x + 16, y + 16))
        for de, para in ((0, 0), (1, 1), (2, 2), (3, 3), (4, 4), (5, 5), (7, 6), (8, 7), (9, 8), (10, 9), (11, 10), (12, 11), (13, 12), (15, 13)):
            s.paste(roupa.crop((x + de, y + 4, x + de + 1, y + 16)), (x + para, y + 4))
        for de, para in ((4, 4), (5, 5), (7, 6), (8, 7), (9, 8), (11, 9)):
            s.paste(roupa.crop((x + de, y, x + de + 1, y + 4)), (x + para, y))
    return s


def montar():
    d, m, c = ler_zip(PACK), ler_zip(PACK_MUNDO), json.loads(CATALOGO.read_text(encoding='utf8'))
    for n in [n for n in d if '/visual/' in n or '/oficio/' in n or n.startswith('assets/reinos/equipment/')]: del d[n]
    for chave, origem in RACIAIS.items(): trocar(d, origem, 'reinos', 'armas/' + chave, 'armas/' + chave)
    for chave, origem in MUNDO.items(): trocar(m, origem, 'reinos_mundo', chave, chave)

    lista = json.loads((FONTE / 'visuais.json').read_text(encoding='utf8'))
    for i, v in lista.items():
        if v['grupo'] in ('peitoral', 'calcas', 'botas'):
            d[f'assets/reinos/textures/item/visual/{i}.png'] = (A / f'textures/item/{i}.png').read_bytes()
            d[f'assets/reinos/models/item/visual/{i}.json'] = js({'parent': 'minecraft:item/generated', 'textures': {'layer0': f'reinos:item/visual/{i}'}})
            d[f'assets/reinos/items/visual/{i}.json'] = js({'model': {'type': 'minecraft:model', 'model': f'reinos:item/visual/{i}'}})
        else: trocar(d, i, 'reinos', 'visual/' + i, 'visual/' + i)
    for f in (A / 'equipment').glob('*.json'): d[f'assets/reinos/equipment/{f.name}'] = js(json.loads(f.read_text(encoding='utf8').replace('reinos_a02:', 'reinos:')))
    for f in (A / 'textures/entity/equipment').rglob('*.png'): d['assets/reinos/textures/' + f.relative_to(A / 'textures').as_posix()] = f.read_bytes()

    n = 0
    for of, prof in OFICIOS.items():
        trocar(d, 'oficio_' + of, 'reinos', 'oficio/' + prof.lower(), 'oficio/' + prof.lower())
        roupa = Image.open(FONTE / f'roupas/roupa_{of}.png').convert('RGBA'); fina = braco_fino(roupa)
        for s in sorted((n_ for n_ in d if re.search(r'/raca/reinos_.+_[mf]_v0[1-4]\.png$', n_))):
            im = Image.open(io.BytesIO(d[s])).convert('RGBA'); r = fina if '_f_v0' in s else roupa
            if im.size != r.size: r = r.resize(im.size, Image.NEAREST)  # algumas raças têm skin de 128 px
            im.paste(r, (0, 0), r.getchannel('A').point(lambda a: 255 if a else 0))
            im = Image.composite(im, Image.new('RGBA', im.size), im.getchannel('A').point(lambda a: 255 if a else 0))
            d[s.replace('/raca/', '/oficio/').replace('.png', f'_{prof.lower()}.png')] = png(im); n += 1

    ossos = json.loads((FONTE / 'ossos.json').read_text(encoding='utf8'))
    for k in CRIATURAS:
        for x in [x for x in m if re.match(rf'assets/reinos_mundo/(items/rig_{k}_|models/rig/{k}/|textures/rig/{k}\.png)', x)]: del m[x]
        for o in ossos[k]:
            t = (A / f'models/item/criatura/{k}_{o["nome"]}.json').read_text(encoding='utf8').replace(f'reinos_a02:item/criatura_{k}', f'reinos_mundo:rig/{k}')
            if 'reinos_a02:' in t: raise SystemExit(f'referência não convertida em {k}/{o["nome"]}')
            m[f'assets/reinos_mundo/models/rig/{k}/{o["nome"]}.json'] = js(json.loads(t))
            m[f'assets/reinos_mundo/items/rig_{k}_{o["nome"]}.json'] = js({'model': {'type': 'minecraft:model', 'model': f'reinos_mundo:rig/{k}/{o["nome"]}'}})
        m[f'assets/reinos_mundo/textures/rig/{k}.png'] = (A / f'textures/item/criatura_{k}.png').read_bytes()
        c['criaturas'][k].update(rig=k, ossos=ossos[k])
    return {PACK: zip_bytes(d), PACK_MUNDO: zip_bytes(m), CATALOGO: catalogo_bytes(c), VISUAIS: (json.dumps(lista, ensure_ascii=False, indent=1) + '\n').encode()}, len(d), len(m), n


def catalogo_bytes(c):
    bruto = CATALOGO.read_text(encoding='utf8')
    return (json.dumps(c, ensure_ascii=False, indent=2) if '\n' in bruto.strip() else json.dumps(c, ensure_ascii=False)).encode()


if __name__ == '__main__':
    saida, a, b, n = montar()
    if '--conferir' in sys.argv:
        dif = [p.name for p, x in saida.items() if (p.read_bytes() if p.suffix == '.zip' else p.read_bytes().replace(b'\r\n', b'\n')) != x]
        print('Diferente da fonte:', dif) if dif else print('Packs iguais à fonte.'); sys.exit(bool(dif))
    for p, x in saida.items(): p.write_bytes(x)
    print(f'REINOS-pack: {a} arquivos, {len(saida[PACK]) / 1e6:.2f} MB, {n} roupas · mundo-pack: {b} arquivos, {len(saida[PACK_MUNDO]) / 1e3:.0f} KB')
