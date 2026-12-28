"""Biblioteca de componentes reutilizáveis. Cada função acrescenta elementos a um Modelo e devolve o Y onde terminou."""
import math

R2 = math.sqrt(2)

# ---------------------------------------------------------------- lâminas
def lamina(m, y0, y1, w0, w1, mat='aco', canal='ferro', canal_ate=1.0, brilho_canal=0, x=8, z=8, canal_px=None, esp=1.6):
    """Lâmina com bisel real: fios finos por fora, corpo mais grosso por dentro e sulco rebaixado que fecha em direção à ponta."""
    b = w1 / 2
    for l, n in ((-1, 'esq'), (1, 'dir')):
        m.segmento(f'fio_{n}', (x + l * (w0 / 2 - b / 2), y0), (x + l * (w1 / 2 - b / 2), y1), b, .8 - (.04 if l > 0 else 0), mat + ':gume@3.9', z=z, eixo=x, sem_id='fio')
        m.segmento(f'corpo_{n}', (x + l * (w0 / 2 - 1.5), y0), (x + l * (w1 / 2 - 1.5), y1 - .4), 1, esp - (.04 if l > 0 else 0), mat + ':gume@2.9', z=z, eixo=x, sem_id='corpo')
    cl = max(1, w0 - w1)
    o = {'px': canal_px} if canal_px else {}
    m.caixa('sulco', (x - cl / 2, y0, z - .5), (x + cl / 2, y0 + (y1 - y0) * canal_ate - .5, z + .5), canal, brilho=brilho_canal, borda=0, **o)
    m.losango('ponta', (x, y1, z), w1 / R2, .72, mat + ':ponta@3.6', eixo=x)
    m.losango('ponta_corpo', (x, y1 - .4, z), (w1 - 2) / R2, esp - .08, mat + ':ponta@2.9', eixo=x)
    return y1 + w1 / 2

def lamina_folha(m, y0, pts, mat='prata', esp=1.2, x=8, z=8):
    """Lâmina de contorno curvo (folha): pts = [(y, meia-largura)...]."""
    m.caixa('folha_miolo', (x - 1, y0 + pts[0][0], z - esp * .3), (x + 1, y0 + pts[-1][0], z + esp * .3), mat + ':gume@2.4', eixo=x)
    for i, ((ya, wa), (yb, wb)) in enumerate(zip(pts, pts[1:])):
        for l, n in ((-1, 'esq'), (1, 'dir')):
            b = max(1, round(max(wa, wb)))
            m.segmento(f'folha_{n}_{i+1}', (x + l * (wa - b / 2), y0 + ya), (x + l * (wb - b / 2), y0 + yb), b, esp - .03 * (i % 2) - (.05 if l > 0 else 0), mat + ':gume', z=z, sobra=.25, eixo=x)

# ---------------------------------------------------------------- empunhaduras
def cabo(m, y0, y1, mat='couro', larg=2, prof=2, aneis=(), mat_anel='bronze', x=8, z=8, nome='cabo'):
    m.caixa(nome, (x - larg / 2, y0, z - prof / 2), (x + larg / 2, y1, z + prof / 2), mat)
    for i, y in enumerate(aneis):
        anel(m, y, larg + 1, prof + 1, mat_anel, 1, x, z, f'{nome}_anel_{i+1}')
    return y1

def anel(m, y, larg=3, prof=3, mat='bronze', alt=1, x=8, z=8, nome='anel'):
    m.caixa(nome, (x - larg / 2, y, z - prof / 2), (x + larg / 2, y + alt, z + prof / 2), mat)

# ---------------------------------------------------------------- pomos
def pomo_disco(m, y, mat='ferro', d=4, prof=3, x=8, z=8):
    """Pomo de contrapeso: botão largo com rebite embaixo. Termina em y + d."""
    m.caixa('pomo', (x - d / 2, y + 1, z - prof / 2), (x + d / 2, y + d, z + prof / 2), mat)
    m.caixa('pomo_rebite', (x - 1, y, z - 1), (x + 1, y + 1.2, z + 1), mat)

def pomo_losango(m, y, mat='bronze', gema=None, lado=2.8, prof=2.6, x=8, z=8):
    m.losango('pomo', (x, y, z), lado, prof, mat)
    if gema: m.losango('pomo_gema', (x, y, z), lado - 1.4, prof + .7, gema)

# ---------------------------------------------------------------- joias
def joia(m, c, lado, aro, gema, prof=3, brilho=0, folga=1.0):
    """Gema em losango dentro de um aro mais escuro."""
    m.losango('joia_aro', c, lado, prof, aro)
    m.losango('joia_gema', c, lado - folga * 1.4, prof + .8, gema, brilho=brilho)

def flecha(m, y0, y1, z=8, x=8):
    m.caixa('flecha_haste', (x - .5, y0, z - .5), (x + .5, y1, z + .5), 'carvalho')

# ---------------------------------------------------------------- guardas
def asa(m, l, origem, penas, mat='aco', ponta='ouro', z=8, nome='pena'):
    """Leque de penas: penas = [(ângulo acima da horizontal, comprimento, largura, profundidade)...], da mais baixa à mais alta."""
    for i, (a, c, w, d) in enumerate(penas):
        r = math.radians(a); ux, uy = math.cos(r) * l, math.sin(r)
        ox, oy = origem
        m.segmento(f'{nome}_{i+1}', (ox, oy), (ox + ux * c, oy + uy * c), w, d, mat, z=z, sem_id=f'{nome}{i}')
        m.cx(f'{nome}_{i+1}_ponta', (ox + ux * c, oy + uy * c, z), (w / R2, w / R2, d - .1), ponta or mat, (0, 0, 45 + math.degrees(math.atan2(uy, ux)) - 90), sem_id=f'{nome}p{i}')

# ---------------------------------------------------------------- vegetais e marinhos
FOLHA = [' 4 ', ' 43', '443', '432', '432', ' 2 ']
FOLHINHA = [' 4 ', '443', '432', ' 2 ']
def folha(m, x, y, z, ang, giro=20, px=FOLHA, mat='folha', nome='folha'):
    """Plano com alfa: detalhe orgânico sem elementos extras. (x, y) é a base do pecíolo."""
    w, h = len(px[0]), len(px)
    with m.giro(0, giro, 0, em=(x, y, z)):
        with m.giro(0, 0, ang, em=(x, y, z)):
            m.caixa(nome, (x - w / 2, y - .5, z), (x + w / 2, y - .5 + h, z), mat, px={'*': (px, {})}, vazado=True)

def perola(m, c, d=4, prof=4, nome='perola'):
    """Pérola redonda: duas caixas cruzadas com brilho pintado à mão."""
    m.cx(nome + '_h', c, (d, d - 2, prof), 'perola', px={'frente': (['4543', '3321'], {})})
    m.cx(nome + '_v', c, (d - 2, d, prof - .06), 'perola', px={'frente': (['54', '..', '..', '21'], {})})

def cabeca_arpao(m, x, y0, y1, w, mat, prof=2, z=8, nome='dente', farpa=None, inclin=0):
    """Dente reto com ponta a 45° e metade clara / metade escura; farpa: +1/-1/None."""
    with m.giro(0, 0, inclin, em=(x, y0, z)):
        m.caixa(nome, (x - w / 2, y0, z - prof / 2), (x + w / 2, y1, z + prof / 2), mat + ':gume@3', eixo=x)
        m.losango(nome + '_ponta', (x, y1, z), w / R2, prof - .08, mat + ':ponta@3.8', eixo=x)
        for l in ([farpa] if farpa in (-1, 1) else (-1, 1) if farpa == 2 else []):
            m.segmento(nome + '_farpa', (x + l * w * .3, y1 - .6), (x + l * (w * .5 + 1.5), y1 - 3.2), 1.2, prof - .3, mat, z=z)

# ---------------------------------------------------------------- lâminas de machado e placas de escudo
def lamina_machado(m, l, x0, y, alt0, alt1, comp, mat, prof=2.4, z=8, nome='gume', fio=None):
    """Cunha de machado que abre do olho ao gume: três placas em leque + fio curvo afinado."""
    xb = x0 + l * comp; h = alt1 / 2; k = alt0 / 2
    m.caixa(nome + '_miolo', (min(x0, xb), y - k, z - prof / 2), (max(x0, xb), y + k, z + prof / 2), mat)
    for t in (-1, 1):  # abas que abrem do olho até as pontas do gume, encostadas no miolo
        m.segmento(nome + '_aba', (x0 + l * .4, y + t * (k - 1.2)), (xb - l * .9, y + t * (h - 1.9)), 3.6, prof - .3, mat, z=z, sem_id=nome)
        m.segmento(nome + '_aba2', (x0 + l * comp * .55, y + t * (k * .55)), (xb - l * .3, y + t * (h - 3.4)), 2.8, prof - .2, mat, z=z, sem_id=nome)
    pts = [(xb - l * 1.5, y + h + 1), (xb + l * .5, y + h * .48), (xb + l * .5, y - h * .48), (xb - l * 1.5, y - h - 1)]
    m.curva(nome + '_fio', pts, 2, prof - .9, fio or mat + ':metal@4', z=z, sobra=.4)
    for t in (-1, 1): m.cx(nome + '_quina', (xb - l * 1.6, y + t * (h + 1.2), z), (2 / R2, 2 / R2, prof - 1), fio or mat + ':metal@4', (0, 0, 45 + l * t * 24), sem_id='qg')

def escudo_base(m, contorno, mat, prof=1.4, z=8, x=8, nome='placa'):
    """Placa em faixas verticais: contorno = [(x0, x1, y0, y1)...]."""
    for i, (a, b, c, d) in enumerate(contorno):
        m.caixa(f'{nome}_{i+1}', (a, c, z - prof / 2), (b, d, z + prof / 2 - .04 * (i % 2)), mat)

def alca(m, z=8, mat='couro', y=8):
    m.grupo('alca')
    m.caixa('alca', (7, y - 3, z - 5), (9, y + 3, z - 3.6), mat)
    for s in (-1, 1): m.caixa('alca_pe', (7, y + s * 2.4 - .6, z - 4.4), (9, y + s * 2.4 + .6, z - .5), mat, sem_id='ap')
