"""Prévia das skins no boneco do jogo: clássico e slim, as duas camadas, item na mão, elmo e farda.
Usa o renderizador da A02 e os mesmos `display` que o cliente lê."""
import functools, io, json, sys, zipfile
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFont
AQUI = Path(__file__).resolve().parent; REN = AQUI.parents[1]; RAIZ = REN.parents[1]
sys.path.insert(0, str(REN / 'A03/equipamentos'))
import base  # noqa: E402,F401
from reinos_studio import armadura as AR, boneco as B, render as R  # noqa: E402

PACK = RAIZ / 'src/main/resources/REINOS-pack.zip'
VISTAS = {'frente': 200, 'costas': 20, 'perfil': 270}
FINOS = {'braco_d': ((-5, 2, 0), (-2, -2, -2), (3, 12, 4), (40, 16), (40, 32)), 'braco_e': ((5, 2, 0), (-1, -2, -2), (3, 12, 4), (32, 48), (48, 48))}


@functools.lru_cache(None)
def zip_pack(p=PACK): return zipfile.ZipFile(p)


def do_pack(nome): return np.array(Image.open(io.BytesIO(zip_pack().read(nome))).convert('RGBA'))


def item(chave):
    """(modelo, textura) de um item do pack oficial, por exemplo `armas/orc_1`."""
    j = json.loads(zip_pack().read(f'assets/reinos/models/item/{chave}.json')); t = next(iter(j['textures'].values()))
    t = do_pack('assets/reinos/textures/' + t.split(':')[1] + '.png')
    return j, t[:t.shape[1]]  # textura animada: só o primeiro quadro


def boneco(skin, slim=False, arma=None, escudo=None, cabeca=None, farda=None):
    """Lista de faces do jogador vestido."""
    guarda = dict(B.PARTES)
    if slim: B.PARTES.update(FINOS)
    try:
        esc = skin.shape[0] // 64; P = B.poses('segurar'); q = []
        if escudo: P['braco_e'] = (-18, 0, 0)
        for n, (pv, o, d, uv, uv2) in B.PARTES.items():
            M = B.matriz_parte(n, P[n])
            q += B.caixa_skin(M, o, d, uv, skin, esc=esc) + B.caixa_skin(M, o, d, uv2, skin, .5 if n == 'cabeca' else .25, esc=esc)
        if farda:  # a armadura do jogo usa sempre braço de 4 px
            fino = dict(B.PARTES); B.PARTES.update({k: guarda[k] for k in FINOS})
            AR.vestir(q, P, *(do_pack(f'assets/reinos/textures/entity/equipment/{c}/{farda}.png') for c in ('humanoid', 'humanoid_leggings')))
            B.PARTES.update({k: fino[k] for k in FINOS})
        if arma: q += B.item_na_mao(item(arma), P, 'd')
        if escudo: q += B.item_na_mao(item(escudo), P, 'e')
        if cabeca: q += B.item_na_cabeca(item(cabeca), P)
        return q
    finally:
        B.PARTES.clear(); B.PARTES.update(guarda)


def foto(q, yaw=200, tam=(220, 380), escala=None, pitch=8, foco=(0, 16.5, 0), ss=2, fundo=('56667c', '2a313c')):
    return R.desenhar(q, tam, R.camera(yaw, pitch), foco=foco, escala=escala or tam[1] / 38, ss=ss, fundo=fundo, sombra=True).convert('RGB')


@functools.lru_cache(None)
def fonte(t):
    for f in ('C:/Windows/Fonts/segoeuib.ttf', 'DejaVuSans-Bold.ttf'):
        try: return ImageFont.truetype(f, t)
        except OSError: pass
    return ImageFont.load_default()


def titulo(im, texto, t=20, cor=(240, 236, 224), fundo=(24, 27, 34)):
    s = Image.new('RGB', (im.width, im.height + t + 14), fundo); s.paste(im, (0, t + 14)); ImageDraw.Draw(s).text((10, 5), texto, font=fonte(t), fill=cor); return s


def lado(ims, vao=0, cor=(24, 27, 34)):
    s = Image.new('RGB', (sum(i.width for i in ims) + vao * (len(ims) - 1), max(i.height for i in ims)), cor); x = 0
    for i in ims: s.paste(i, (x, 0)); x += i.width + vao
    return s


def pilha(ims, vao=0, cor=(24, 27, 34)):
    s = Image.new('RGB', (max(i.width for i in ims), sum(i.height for i in ims) + vao * (len(ims) - 1)), cor); y = 0
    for i in ims: s.paste(i, (0, y)); y += i.height + vao
    return s
