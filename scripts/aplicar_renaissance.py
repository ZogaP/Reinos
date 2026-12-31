#!/usr/bin/env python3
"""Aplica a coleção Renaissance aos packs oficiais, sempre com o mesmo resultado para a mesma entrada.

Uso: python scripts/aplicar_renaissance.py [--conferir]
Entrada: arte/renaissance-integracao/{a02,a03} (cópias dos resource packs das coleções), a04/skins (as skins das raças) e arte/painel-poderes.
Saída: src/main/resources/{REINOS-pack.zip,visuais.json,painel_poderes.json} e mundo/src/main/resources/{mundo-pack.zip,catalogo.json}.
Rode de novo depois de mundo/ferramentas/gerar.py, que recria o pack do Mundo do zero.
"""
import io, json, math, re, sys, zipfile
from pathlib import Path
from PIL import Image

R = Path(__file__).resolve().parents[1]
FONTE = R / 'arte/renaissance-integracao/a02'
A = FONTE / 'assets/reinos_a02'
A03 = R / 'arte/renaissance-integracao/a03'
A04 = R / 'arte/renaissance-integracao/a04/skins'
PACK, PACK_MUNDO = R / 'src/main/resources/REINOS-pack.zip', R / 'mundo/src/main/resources/mundo-pack.zip'
CATALOGO, VISUAIS = R / 'mundo/src/main/resources/catalogo.json', R / 'src/main/resources/visuais.json'

PODERES, MAPA_PODERES = R / 'arte/painel-poderes', R / 'src/main/resources/painel_poderes.json'

# chave que o plugin já grava nos itens -> modelo A02
RACIAIS = {
    'humano_1': 'humano_espada_milicia', 'humano_2': 'humano_espada_cavaleiro', 'humano_3': 'humano_espada_legado',
    'anao_1': 'anao_picareta_martelo_aprendiz', 'anao_2': 'anao_picareta_martelo_veio', 'anao_3': 'anao_picareta_martelo_forja',
    'elfo_1': 'elfo_arco_galho', 'elfo_2': 'elfo_arco_luar', 'elfo_3': 'elfo_arco_madeira_viva',
    'tritao_1': 'tritao_tridente_pescador', 'tritao_2': 'tritao_tridente_coral', 'tritao_3': 'tritao_tridente_mares'}
# na A03 o identificador do modelo já é a chave do plugin
RACAS_A03 = ('gnomo', 'elfo_sombrio', 'goblin', 'orc', 'meio_gigante', 'draconiano', 'morto_vivo', 'licantropo', 'fada', 'vampiro', 'mumia', 'saci', 'anansi', 'kitsune', 'valhalla', 'arboreo')
RACIAIS_A03 = {f'{raca}_{n}': f'{raca}_{n}' for raca in RACAS_A03 for n in (1, 2, 3)}
MUNDO = {'adaga': 'humano_adaga_batedor', 'martelo_guerra': 'humano_martelo_juramento', 'cajado_cura': 'elfo_cajado_raiz'}
OFICIOS = {'lenhador': 'LENHADOR', 'agricultor': 'FAZENDEIRO', 'minerador': 'MINERADOR', 'cacador': 'CACADOR', 'ferreiro': 'FERREIRO'}
OFICIOS_A03 = {'coletor': 'COLETOR', 'mercador': 'MERCADOR'}
CRIATURAS = ('javali', 'caracol_musgo', 'ent_guardiao', 'rastejador_cristal')
CRIATURAS_A03 = ('cervo_astral', 'lobo_gigante', 'duende_ladrao', 'vagalume_arcano', 'rei_lich')
MAO_3P = (-0.7353, 1.335)  # (y, z) do ponto em que a mão segura o cabo, igual ao das espadas do jogo
MIMIC = ('mimic', 'mimic_acordado')  # dois modelos fixos: o plugin troca um pelo outro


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


def inclinar(o):
    """Armas longas da A02 em 3ª pessoa: gira de -74° (em pé, na frente do rosto) para -10°, sem tirar a mão do cabo."""
    for lado, sinal in (('right', 1), ('left', -1)):
        t = o.get('display', {}).get(f'thirdperson_{lado}hand')
        if not t or t['rotation'] != [0, -90 * sinal, -74 * sinal]: continue
        # com giro Y de -90°, a translação (z, y) acompanha a rotação em torno do ponto da mão (só y e z mudam)
        a, b = math.radians(-74), math.radians(-10); x, y, z = t['translation']; my, mz = MAO_3P; dy, dz = my - y, mz - z
        c, s = math.cos(b - a), math.sin(b - a)
        t.update(rotation=[0, -90 * sinal, -10 * sinal], translation=[x, round(my - (c * dy + s * dz), 3), round(mz - (c * dz - s * dy), 3)])
    return o


def trocar(d, origem, ns, destino, item, col='a02'):
    """Copia definição, modelos (com estados) e texturas de `origem` para `ns:item/<destino>`, na definição items/<item>."""
    A = R / f'arte/renaissance-integracao/{col}/assets/reinos_{col}'; pre = f'assets/{ns}'; antigo = re.compile(re.escape(f'{pre}/') + r'(models|textures)/item/' + re.escape(destino) + r'(_gui|_puxando_\d|_carregando|_bloqueando)?\.(json|png)$')
    for n in [n for n in d if antigo.match(n)]: del d[n]
    troca = lambda t: re.sub(f'reinos_{col}:item/' + re.escape(origem) + r'(?=["_])', f'{ns}:item/{destino}', t)
    ok = lambda f: f.stem == origem or re.fullmatch(re.escape(origem) + r'_(gui|puxando_\d|carregando|bloqueando)', f.stem)
    d[f'{pre}/items/{item}.json'] = js(json.loads(troca((A / f'items/{origem}.json').read_text(encoding='utf8'))))
    for f in (A / 'models/item').glob(origem + '*.json'):
        if ok(f):
            t = troca(f.read_text(encoding='utf8'))
            if f'reinos_{col}:' in t: raise SystemExit(f'referência não convertida em {f.name}')
            d[f'{pre}/models/item/{destino}{f.stem[len(origem):]}.json'] = js(inclinar(json.loads(t)))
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


def painel_poderes(d):
    """Fonte reinos:poderes, desenhada na linha de avisos ao lado da barra de itens. Os caracteres fixos estão em regras/LinhaPainel.java."""
    pre = 'assets/reinos/textures/font/poderes/'
    for n in [n for n in d if n.startswith(pre)]: del d[n]
    fonte, mapa = [], {}
    def glifo(pasta, nome, topo, chars):
        im = Image.open(PODERES / pasta / f'{nome}.png').convert('RGBA'); d[f'{pre}{nome}.png'] = png(im)
        # a linha de avisos começa 72 px acima do fim da tela; `topo` é a distância do glifo até o fim da tela
        fonte.append({'type': 'bitmap', 'file': f'reinos:font/poderes/{nome}.png', 'ascent': topo - 65, 'height': im.height, 'chars': [chars]})
    faixa = lambda ini, n: ''.join(chr(ini + i) for i in range(n))
    glifo('pecas', 'moldura_pronta', 21, '\ue000'); glifo('pecas', 'moldura_recarga', 21, '\ue001')
    glifo('pecas', 'sombra', 19, faixa(0xe010, 8)); glifo('pecas', 'numeros', 15, faixa(0xe020, 10)); glifo('pecas', 'teclas', 29, faixa(0xe030, 4))
    for i, f in enumerate(sorted((PODERES / 'icones').glob('*.png'))):
        if Image.open(f).size != (16, 16): raise SystemExit(f'{f.name}: o ícone precisa ter 16x16')
        glifo('icones', f.stem, 19, chr(0xe100 + i)); mapa[f.stem] = f'{0xe100 + i:x}'
    fonte.append({'type': 'space', 'advances': {chr(0xf800 + s * 16 + i): (-1 if s else 1) * 2 ** i for s in (0, 1) for i in range(10)}})
    d['assets/reinos/font/poderes.json'] = json.dumps({'providers': fonte}, separators=(',', ':')).encode()
    return (json.dumps(mapa, indent=1) + '\n').encode()


def icone(skin):
    """Ícone da raça no menu: o rosto da skin, 8x8, ampliado para 12x12 com borda escura."""
    rosto = skin.crop((8, 8, 16, 16)); rosto.alpha_composite(skin.crop((40, 8, 48, 16)))
    ic = Image.new('RGBA', (16, 16)); ic.paste((30, 28, 34, 255), (1, 1, 15, 15)); ic.paste(rosto.resize((12, 12), Image.NEAREST), (2, 2)); return ic


def por_skins(d):
    """Troca as skins das raças pelas da A04, com os mesmos nomes, e refaz os ícones do menu a partir delas."""
    pasta = 'assets/reinos/textures/entity/raca/'; novas = {f.name: f for f in A04.glob('*.png')}
    dif = {n[len(pasta):] for n in d if n.startswith(pasta)} ^ novas.keys()
    if dif: raise SystemExit(f'nomes de skin diferentes dos do pack: {sorted(dif)}')
    for n, f in novas.items():
        im = Image.open(f).convert('RGBA'); d[pasta + n] = png(im)
        r = re.fullmatch(r'reinos_(.+)_m_v01\.png', n)
        if r and not r[1].endswith('_fera'): d[f'assets/reinos/textures/item/racas/{r[1]}.png'] = png(icone(im))


def montar():
    d, m, c = ler_zip(PACK), ler_zip(PACK_MUNDO), json.loads(CATALOGO.read_text(encoding='utf8'))
    for n in [n for n in d if '/visual/' in n or '/oficio/' in n or n.startswith('assets/reinos/equipment/')]: del d[n]
    por_skins(d)
    for chave, origem in RACIAIS.items(): trocar(d, origem, 'reinos', 'armas/' + chave, 'armas/' + chave)
    for chave, origem in RACIAIS_A03.items(): trocar(d, origem, 'reinos', 'armas/' + chave, 'armas/' + chave, 'a03')
    for chave, origem in MUNDO.items(): trocar(m, origem, 'reinos_mundo', chave, chave)

    mapa = painel_poderes(d)
    lista, nova = (json.loads((f / 'visuais.json').read_text(encoding='utf8')) for f in (FONTE, A03))
    if lista.keys() & nova.keys(): raise SystemExit('identificador repetido entre as coleções')
    for i in nova: trocar(d, i, 'reinos', 'visual/' + i, 'visual/' + i, 'a03')
    for i, v in lista.items():
        if v['grupo'] in ('peitoral', 'calcas', 'botas'):
            d[f'assets/reinos/textures/item/visual/{i}.png'] = (A / f'textures/item/{i}.png').read_bytes()
            d[f'assets/reinos/models/item/visual/{i}.json'] = js({'parent': 'minecraft:item/generated', 'textures': {'layer0': f'reinos:item/visual/{i}'}})
            d[f'assets/reinos/items/visual/{i}.json'] = js({'model': {'type': 'minecraft:model', 'model': f'reinos:item/visual/{i}'}})
        else: trocar(d, i, 'reinos', 'visual/' + i, 'visual/' + i)
    for col, fonte in (('a02', FONTE), ('a03', A03)):
        B = fonte / f'assets/reinos_{col}'
        for f in (B / 'equipment').glob('*.json'): d[f'assets/reinos/equipment/{f.name}'] = js(json.loads(f.read_text(encoding='utf8').replace(f'reinos_{col}:', 'reinos:')))
        for f in (B / 'textures/entity/equipment').rglob('*.png'): d['assets/reinos/textures/' + f.relative_to(B / 'textures').as_posix()] = f.read_bytes()
    trocar(d, 'oficio_guarda', 'reinos', 'oficio/guarda', 'oficio/guarda', 'a03')

    n = 0
    for col, fonte, of, prof in [('a02', FONTE, *x) for x in OFICIOS.items()] + [('a03', A03, *x) for x in OFICIOS_A03.items()]:
        trocar(d, 'oficio_' + of, 'reinos', 'oficio/' + prof.lower(), 'oficio/' + prof.lower(), col)
        roupa = Image.open(fonte / f'roupas/roupa_{of}.png').convert('RGBA'); fina = braco_fino(roupa)
        for s in sorted((n_ for n_ in d if re.search(r'/raca/reinos_.+_[mf]_v0[1-4]\.png$', n_))):
            im = Image.open(io.BytesIO(d[s])).convert('RGBA'); r = fina if '_f_v0' in s else roupa
            if not im.crop((16, 48, 32, 64)).getchannel('A').getbbox(): r = r.copy(); r.paste((0, 0, 0, 0), (0, 48, 32, 64))  # o saci não tem a perna esquerda
            im.paste(r, (0, 0), r.getchannel('A').point(lambda a: 255 if a else 0))
            im = Image.composite(im, Image.new('RGBA', im.size), im.getchannel('A').point(lambda a: 255 if a else 0))
            d[s.replace('/raca/', '/oficio/').replace('.png', f'_{prof.lower()}.png')] = png(im); n += 1

    for col, fonte, k in [('a02', FONTE, x) for x in CRIATURAS] + [('a03', A03, x) for x in CRIATURAS_A03]:
        A_, ossos = fonte / f'assets/reinos_{col}', json.loads((fonte / 'ossos.json').read_text(encoding='utf8'))
        for x in [x for x in m if re.match(rf'assets/reinos_mundo/(items/rig_{k}_|models/rig/{k}/|textures/rig/{k}\.png)', x)]: del m[x]
        for o in ossos[k]:
            t = (A_ / f'models/item/criatura/{k}_{o["nome"]}.json').read_text(encoding='utf8').replace(f'reinos_{col}:item/criatura_{k}', f'reinos_mundo:rig/{k}')
            if f'reinos_{col}:' in t: raise SystemExit(f'referência não convertida em {k}/{o["nome"]}')
            m[f'assets/reinos_mundo/models/rig/{k}/{o["nome"]}.json'] = js(json.loads(t))
            m[f'assets/reinos_mundo/items/rig_{k}_{o["nome"]}.json'] = js({'model': {'type': 'minecraft:model', 'model': f'reinos_mundo:rig/{k}/{o["nome"]}'}})
        m[f'assets/reinos_mundo/textures/rig/{k}.png'] = (A_ / f'textures/item/criatura_{k}.png').read_bytes()
        c['criaturas'][k].update(rig=k, ossos=ossos[k])
    N3 = A03 / 'assets/reinos_a03'
    for origem, destino in [(f'criatura_{k}', f'criatura/{k}') for k in MIMIC] + [(f.stem, 'movel/' + f.stem[6:]) for f in sorted((N3 / 'models/item').glob('movel_*.json'))]:
        n_ = f'assets/reinos_mundo/models/{destino}.json'; velho = json.loads(m[n_])  # só troca peças que o Mundo já conhece
        novo = json.loads((N3 / f'models/item/{origem}.json').read_text(encoding='utf8').replace(f'reinos_a03:item/{origem}', f'reinos_mundo:{destino}'))
        novo['display'] = velho['display']; m[n_] = js(novo); m[f'assets/reinos_mundo/textures/{destino}.png'] = (N3 / f'textures/item/{origem}.png').read_bytes()
    return {PACK: zip_bytes(d), PACK_MUNDO: zip_bytes(m), CATALOGO: catalogo_bytes(c), VISUAIS: (json.dumps(dict(sorted({**lista, **nova}.items())), ensure_ascii=False, indent=1) + '\n').encode(), MAPA_PODERES: mapa}, len(d), len(m), n


def catalogo_bytes(c):
    bruto = CATALOGO.read_text(encoding='utf8')
    return (json.dumps(c, ensure_ascii=False, indent=2) if '\n' in bruto.strip() else json.dumps(c, ensure_ascii=False)).encode()


if __name__ == '__main__':
    saida, a, b, n = montar()
    if '--conferir' in sys.argv:
        dif = [p.name for p, x in saida.items() if not p.exists() or (p.read_bytes() if p.suffix == '.zip' else p.read_bytes().replace(b'\r\n', b'\n')) != x]
        print('Diferente da fonte:', dif) if dif else print('Packs iguais à fonte.'); sys.exit(bool(dif))
    for p, x in saida.items(): p.write_bytes(x)
    print(f'REINOS-pack: {a} arquivos, {len(saida[PACK]) / 1e6:.2f} MB, {n} roupas · mundo-pack: {b} arquivos, {len(saida[PACK_MUNDO]) / 1e3:.0f} KB')
