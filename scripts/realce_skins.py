#!/usr/bin/env python3
"""Realce das skins das raças: sombra por face, sombra embaixo de cabelo/cinto/gola, leve textura e cabelo em 3D.

A cor e o desenho de cada skin continuam os mesmos; o script só dá volume. Trabalha sempre a partir das
originais guardadas em arte/skins-originais/ (copiadas do pack na primeira vez), então rodar de novo não
acumula efeito. Múmia, vampiro e as raças redesenhadas (REDESENHADAS) ficam de fora: são redesenhadas por scripts/skins_racas.py.

Vale para os cidadãos na hora (eles usam o pack). Para os jogadores, as skins precisam ser assinadas de novo (scripts/assinar_skins.py faz todas de uma vez)
(ver arte/skins/LEIA.md); até lá eles continuam com a versão assinada antiga.
"""
from pathlib import Path
import io, random, zipfile
from PIL import Image

ROOT = Path(__file__).resolve().parents[1]
PACK = ROOT / 'src/main/resources/REINOS-pack.zip'
ORIG = ROOT / 'arte/skins-originais'
PREFIXO = 'assets/reinos/textures/entity/raca/'

# (u,v) base, (u,v) camada de fora, (w,h,d)
PARTES = [((0, 0), (32, 0), (8, 8, 8)), ((16, 16), (16, 32), (8, 12, 4)),
          ((40, 16), (40, 32), (4, 12, 4)), ((32, 48), (48, 48), (4, 12, 4)),
          ((0, 16), (0, 32), (4, 12, 4)), ((16, 48), (0, 48), (4, 12, 4))]
LUZ = {'cima': 1.10, 'baixo': 0.78, 'frente': 1.0, 'dir': 0.90, 'esq': 0.90, 'costas': 0.86}


def faces(uv, w, h, d):
    u, v = uv
    return {'cima': (u + d, v, w, d), 'baixo': (u + d + w, v, w, d), 'dir': (u, v + d, d, h),
            'frente': (u + d, v + d, w, h), 'esq': (u + d + w, v + d, d, h), 'costas': (u + 2 * d + w, v + d, w, h)}


def dist(a, b):
    return sum(abs(a[i] - b[i]) for i in range(3))


def mult(c, k):
    return tuple(max(0, min(255, round(c[i] * k))) for i in range(3)) + (c[3],)


def realcar(im, semente):
    im = im.convert('RGBA')
    src = im.copy()
    rnd = random.Random(semente)
    slim = False
    for (uv0, uv1, (w, h, d)) in PARTES:
        if uv0 in ((40, 16), (32, 48)) and slim:
            w = 3
        for camada in (uv0, uv1):
            for nome, (x0, y0, fw, fh) in faces(camada, w, h, d).items():
                for y in range(fh):
                    for x in range(fw):
                        c = src.getpixel((x0 + x, y0 + y))
                        if c[3] == 0:
                            continue
                        k = LUZ[nome]
                        if nome not in ('cima', 'baixo') and fh > 1:
                            k *= 1.07 - 0.16 * y / (fh - 1)      # mais claro em cima da face
                            if y > 0:
                                acima = src.getpixel((x0 + x, y0 + y - 1))
                                if acima[3] and dist(acima, c) > 60 and sum(acima[:3]) < sum(c[:3]) + 60:
                                    k *= 0.82                    # sombra embaixo de cabelo, cinto, gola
                        k *= 1 + rnd.uniform(-0.03, 0.03)
                        im.putpixel((x0 + x, y0 + y), mult(c, k))
    cabelo_3d(src, im)
    return im


def cabelo_3d(src, im):
    """Copia o cabelo da cabeça para a camada de fora (só onde ela está vazia), um tom mais claro."""
    topo = [src.getpixel((8 + x, y)) for x in range(8) for y in range(8)]
    cont = {}
    for c in topo:
        cont[c[:3]] = cont.get(c[:3], 0) + 1
    cor = max(cont, key=cont.get)
    pele = src.getpixel((8 + 3, 8 + 5))[:3]
    if cont[cor] < 24 or dist(cor, pele) < 90:
        return  # careca, capacete ou topo sem cor dominante
    for nome, (x0, y0, fw, fh) in faces((0, 0), 8, 8, 8).items():
        if nome == 'baixo':
            continue
        for y in range(fh):
            for x in range(fw):
                c = src.getpixel((x0 + x, y0 + y))
                if dist(c, cor) > 40:
                    continue
                if nome == 'frente' and y > 1:
                    continue  # franja só nas duas primeiras linhas, o rosto fica livre
                alvo = (x0 + x + 32, y0 + y)
                if im.getpixel(alvo)[3] == 0:
                    im.putpixel(alvo, mult(c, 1.08 if nome == 'cima' else 1.0))


REDESENHADAS = ('humano', 'elfo', 'orc', 'anao', 'gnomo', 'elfo_sombrio', 'goblin', 'draconiano', 'morto_vivo', 'tritao', 'licantropo', 'fada', 'meio_gigante')


def redesenhada(nome):
    """Skins comuns, ancião e rei das raças que scripts/skins_racas.py redesenha (não bárbaro, espião, mercador)."""
    if '_fera_' in nome or nome.startswith(('reinos_espiao_', 'reinos_mercador_', 'reinos_barbaro_', 'reinos_chefe_', 'reinos_capitao_')):
        return True
    for r in REDESENHADAS:
        if nome in (f'reinos_rei_{r}.png',) or any(nome == f'reinos_{r}_{s}_{v}.png' for s in 'mf' for v in ('v01', 'v02', 'v03', 'v04', 'anciao')):
            return True
    return False


def png(im):
    b = io.BytesIO(); im.save(b, 'PNG'); return b.getvalue()


def main():
    with zipfile.ZipFile(PACK) as z:
        data = {n: z.read(n) for n in z.namelist() if not n.endswith('/')}
    alvos = sorted(n for n in data if n.startswith(PREFIXO) and n.endswith('.png')
                   and 'mumia' not in n and 'vampiro' not in n
                   and not redesenhada(n[len(PREFIXO):]))
    ORIG.mkdir(parents=True, exist_ok=True)
    for n in alvos:
        nome = n[len(PREFIXO):]
        o = ORIG / nome
        if not o.exists():
            o.write_bytes(data[n])
        im = Image.open(io.BytesIO(o.read_bytes()))
        data[n] = png(realcar(im, nome))
    temp = PACK.with_suffix('.tmp')
    with zipfile.ZipFile(temp, 'w', zipfile.ZIP_DEFLATED) as z:
        for n, b in sorted(data.items()):
            z.writestr(zipfile.ZipInfo(n, (2026, 1, 1, 0, 0, 0)), b, zipfile.ZIP_DEFLATED)
    temp.replace(PACK)
    print('Skins realçadas:', len(alvos), '| originais em', ORIG.relative_to(ROOT))


if __name__ == '__main__':
    main()
