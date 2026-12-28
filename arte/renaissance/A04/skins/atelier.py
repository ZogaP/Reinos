"""Ateliê das skins A04. Cada face é um desenho em texto, sem ruído aleatório.

Letras: seis tons por material, do escuro ao claro.
  0-5 pele   a-f cabelo ou osso   A-F pano 1   g-l couro   G-L metal   m-r destaque   M-R pano 2
  '.' transparente   '*' íris   '@' íris clara   's' branco do olho   'x' preto quente   '!' boca   '~' bochecha
Linhas separadas por espaço. Linha com metade da largura é espelhada.
Lado: a face `fora` do braço e da perna e a face `lado` da cabeça e do corpo vão de trás para a frente.
O lado esquerdo do corpo é o espelho do direito, a não ser que a skin defina `braco_e` ou `perna_e`."""
import numpy as np
from reinos_studio import paleta as PL

GRUPOS = {'pele': '012345', 'pelo': 'abcdef', 'pano': 'ABCDEF', 'couro': 'ghijkl', 'metal': 'GHIJKL', 'destaque': 'mnopqr', 'pano2': 'MNOPQR'}
ONDE = {c: (g, i) for g, t in GRUPOS.items() for i, c in enumerate(t)}
CAIXAS = {  # uv da base, uv de fora, (larg, alt, prof)
    'cabeca': ((0, 0), (32, 0), (8, 8, 8)), 'corpo': ((16, 16), (16, 32), (8, 12, 4)),
    'braco_d': ((40, 16), (40, 32), (4, 12, 4)), 'braco_e': ((32, 48), (48, 48), (4, 12, 4)),
    'perna_d': ((0, 16), (0, 32), (4, 12, 4)), 'perna_e': ((16, 48), (0, 48), (4, 12, 4))}


def rampa(r): return PL.RAMPAS[r] if r in PL.RAMPAS else PL._r(r)


def retangulos(uv, w, h, d):
    u, v = uv
    return {'cima': (u + d, v, w, d), 'baixo': (u + d + w, v, w, d), 'dir': (u, v + d, d, h), 'frente': (u + d, v + d, w, h),
            'esq': (u + d + w, v + d, d, h), 'costas': (u + 2 * d + w, v + d, w, h)}


def linhas(t, larg, alt, onde):
    L = t.split() if isinstance(t, str) else list(t)
    L = [l + l[::-1] if len(l) * 2 == larg else l for l in L]
    if any(len(l) != larg for l in L) or len(L) > alt: raise ValueError(f'{onde}: {larg}x{alt}, veio {[len(l) for l in L]}')
    return L + ['.' * larg] * (alt - len(L))


class Skin:
    def __init__(self, mats, olho, slim=False, escamas=()):
        self.r = {g: rampa(m) for g, m in mats.items()}; self.slim = slim; self.escamas = escamas
        self.esp = {'*': olho[0], '@': olho[1], 's': 'f4efe4', 'x': '1a1118', '!': 'b84a5c', '~': 'ea9a92', **(olho[2] if len(olho) > 2 else {})}
        self.img = np.zeros((64, 64, 4), np.uint8)

    def cor(self, ch, x, y):
        if ch in self.esp: return tuple(bytes.fromhex(self.esp[ch])) + (255,)
        g, i = ONDE[ch]; R = self.r[g]
        if g in self.escamas and i and y % 2 == 0 and x % 2 == (y // 2) % 2:  # escama: meio tom mais escuro em fileiras alternadas
            return tuple(int(a * .55 + b * .45) for a, b in zip(R[i], R[i - 1]))
        return R[i]

    def face(self, parte, f, L, fora):
        uv, uvf, (w, h, d) = CAIXAS[parte]
        if parte.startswith('braco') and self.slim: w = 3
        x0, y0, larg, alt = retangulos(uvf if fora else uv, w, h, d)[f]
        for y, l in enumerate(L):
            if len(l) == 4 and larg == 3: l = l[:2] + l[3]  # braço slim perde a terceira coluna, igual às roupas de ofício
            for x, ch in enumerate(l):
                if ch != '.': self.img[y0 + y, x0 + x] = self.cor(ch, x0 + x, y0 + y)

    def tronco(self, parte, F, fora=False):
        """Cabeça e corpo: `lado` vale para os dois lados."""
        w, h, d = CAIXAS[parte][2]
        for f, t in F.items():
            if f in ('lado', 'dir', 'esq'):
                L = linhas(t, d, h, (parte, f))
                if f != 'esq': self.face(parte, 'dir', L, fora)
                if f != 'dir': self.face(parte, 'esq', [l[::-1] for l in L], fora)
            else: self.face(parte, f, linhas(t, w, d if f in ('cima', 'baixo') else h, (parte, f)), fora)

    def membro(self, parte, F, fora=False, lados='de'):
        """Braço ou perna, descrito como o membro direito: `fora`, `frente`, `dentro`, `costas`, `cima`, `baixo`."""
        w, h, d = CAIXAS[parte + '_d'][2]; F = dict(F); F.setdefault('dentro', None); F.setdefault('costas', None)
        for s in lados:
            for f, t in F.items():
                if t is None: continue
                L = [l for l in (t.split() if isinstance(t, str) else t)]
                L = [l + l[::-1] if len(l) == 2 else l for l in L]
                if any(len(l) != 4 for l in L) or len(L) > (d if f in ('cima', 'baixo') else h): raise ValueError((parte, f, L))
                alvo = {'fora': 'dir', 'dentro': 'esq'}.get(f, f)
                if s == 'e': alvo = {'dir': 'esq', 'esq': 'dir'}.get(alvo, alvo); L = [l[::-1] for l in L]
                self.face(f'{parte}_{s}', alvo, L, fora)

    def montar(self, D):
        for k, F in D.items():
            fora = k.endswith('+'); n = k.rstrip('+')
            if n in ('cabeca', 'corpo'): self.tronco(n, F, fora)
            elif n[-2:] in ('_d', '_e'): self.membro(n[:-2], F, fora, n[-1])
            else: self.membro(n, F, fora)
        return self.img


def conferir(img, nome=''):
    """Erros que o jogo mostraria: buraco na camada de base ou alfa parcial."""
    e = []
    for p, (uv, _, (w, h, d)) in CAIXAS.items():
        if p.startswith('braco') and nome_slim(nome): w = 3
        for f, (x, y, a, b) in retangulos(uv, w, h, d).items():
            n = int((img[y:y + b, x:x + a, 3] < 255).sum())
            if n: e.append(f'{nome}: {n} px vazios em {p}/{f}')
    if ((img[..., 3] > 0) & (img[..., 3] < 255)).any(): e.append(f'{nome}: transparência parcial')
    return e


def nome_slim(n): return '_f_' in n


def variar(base, **muda):
    """Copia um desenho trocando só as faces citadas (`corpo_f` vale para `corpo+`); None tira a parte ou a face."""
    d = {k: dict(v) for k, v in base.items()}
    for k, F in muda.items():
        k = k[:-2] + '+' if k.endswith('_f') else k
        if F is None: d.pop(k, None); continue
        F = dict(F); novo = F.pop('so', False); a = {} if novo else d.get(k, {})
        d[k] = {f: t for f, t in {**a, **F}.items() if t is not None}
    return d
