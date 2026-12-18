#!/usr/bin/env python3
"""Simulador de 1x1 entre raças do REINOS, para conversar sobre balanceamento com números.

Não muda nada no jogo. Lê vida, tamanho, velocidade e dano extra de Raca.java e as armas de
ArmasRaciais.java; as 5 raças do guia de 20 (Saci, Anansi, Kitsune, Valhalla, Arbóreo) vêm de NOVAS,
copiadas do guia (o que o guia não diz está marcado "suposição").

Modelo (simples de propósito; cada número está em HIP e pode ser mexido):
- Ninguém leva mais de 2 golpes por segundo (invulnerabilidade de 10 ticks do Minecraft).
- Duelo em campo aberto, mesma armadura nos dois (ferro no tier 1, diamante no tier 3), fórmula de
  armadura do Minecraft, golpe sempre carregado.
- Chance de acertar cai com o tamanho do alvo; gnomo esquiva 12% (config do servidor).
- Quem luta à distância ganha disparos livres enquanto o outro se aproxima e, se for mais rápido,
  segue fugindo e atirando (o corpo a corpo acerta menos).
- Efeitos das armas e das raças que mudam um 1x1 entram como multiplicadores ou dano por segundo
  (veneno, sangramento, fogo, roubo de vida, sol, noite, fera, críticos pelas costas).
- Poderes ativos com recarga longa (redemoinho, cópias, estandarte, raízes, fúria...) entram como média
  aproximada ou ficam de fora; a tabela no fim lista o que não está no modelo.

Uso:  python3 scripts/simular_balanceamento.py [--lutas 300] [--saida docs/BALANCEAMENTO-SIMULADO.md]
"""
from pathlib import Path
import argparse, random, re

ROOT = Path(__file__).resolve().parents[1]
JAVA = ROOT / 'src/main/java/br/reinos'

HIP = dict(
    acerto_corpo=0.90, acerto_distancia=0.70,   # chance de acertar um alvo de tamanho normal
    distancia_inicial=12.0,                      # blocos entre os dois quando a luta começa
    corrida=5.6,                                 # m/s correndo (vanilla)
    critico_costas=0.30, critico_costas_noite=0.45,
    dps_sol=0.5,                                 # queimando no sol com capacete (morto-vivo, vampiro)
    tempo_max=60.0,
    golpes_max=2.0,                              # meio segundo de invulnerabilidade depois de cada dano
)

# (nome, corações, escala, velocidade, arma: [danos I-III], golpes/s ou recarga do disparo, alcance extra, distância?)
NOVAS = {
    'SACI':     dict(nome='Saci', coracoes=10, escala=0.8, vel=0.15, dano=[6, 8, 10], ritmo=1.6, alcance=0.5, distancia=False),
    'ANANSI':   dict(nome='Aracnídeo de Anansi', coracoes=12, escala=1.0, vel=0.0, dano=[5.5, 7.5, 9.5], ritmo=2.0, alcance=-0.5, distancia=False),
    'KITSUNE':  dict(nome='Kitsune', coracoes=10, escala=1.0, vel=0.15, dano=[6.5, 8.5, 11], ritmo=1.0, alcance=0.0, distancia=True),
    'VALHALLA': dict(nome='Escolhidos de Valhalla', coracoes=14, escala=1.0, vel=0.0, dano=[7.5, 10, 13], ritmo=1.3, alcance=1.0, distancia=False),
    'ARBOREO':  dict(nome='Arbóreo', coracoes=16, escala=1.1, vel=-0.08, dano=[7, 9.5, 12], ritmo=1.2, alcance=0.0, distancia=False),
}
# ritmo das 5 novas, escala do Saci/Arbóreo e alcance da Agulha (2,5 blocos = -0,5) são suposição
DISTANCIA_RITMO = {'ELFO': 1.0, 'FADA': 1 / 1.2}   # disparos por segundo (arco carregado; recarga de 1,2 s)

def ler_racas():
    src = (JAVA / 'modelo/Raca.java').read_text(encoding='utf-8')
    racas = {}
    for m in re.finditer(r'^\s*([A-Z_]+)\("([^"]+)",\s*"[^"]+",\s*([-\d.]+),\s*(-?\d+),\s*([-\d.]+),\s*(-?\d+),', src, re.M):
        k, nome, esc, vida, vel, dano = m.groups()
        racas[k] = dict(nome=re.sub(r'\\u([0-9a-fA-F]{4})', lambda u: chr(int(u.group(1), 16)), nome),
                        coracoes=10 + int(vida) / 2, escala=float(esc), vel=float(vel), dano_extra=int(dano))
    armas = (JAVA / 'servico/ArmasRaciais.java').read_text(encoding='utf-8')
    for m in re.finditer(r'case ([A-Z_]+)->new Arma\(s\([^)]*\),s\([^)]*\),d\(([^)]*)\),d\(([^)]*)\),([-\d.]+),', armas):
        k, danos, vels, alc = m.groups()
        if k not in racas: continue
        d = [float(x) for x in danos.split(',')]; v = [float(x) for x in vels.split(',')]
        racas[k].update(dano=d, ritmo=v, alcance=float(alc), distancia=v[0] == 0)
    for k, r in racas.items():
        if r.get('distancia'): r['ritmo'] = [DISTANCIA_RITMO.get(k, 1.0)] * 3
        if not isinstance(r['ritmo'], list): r['ritmo'] = [r['ritmo']] * 3
    for k, n in NOVAS.items():
        racas[k] = dict(nome=n['nome'], coracoes=n['coracoes'], escala=n['escala'], vel=n['vel'], dano_extra=0,
                        dano=n['dano'], ritmo=[n['ritmo']] * 3, alcance=n['alcance'], distancia=n['distancia'])
    return racas

ARMADURA = {1: (15, 0), 3: (20, 8)}   # ferro / diamante (defesa, resistência)

def reduz(dano, tier):
    d, t = ARMADURA[tier]
    return dano * (1 - min(20, max(d / 5, d - dano / (2 + t / 4))) / 25)

def lutador(k, r, tier, noite):
    i = tier - 1
    f = dict(k=k, vida=r['coracoes'] * 2, escala=r['escala'], vel=r['vel'], dist=r['distancia'],
             dano=r['dano'][i] + (0 if r['distancia'] else r['dano_extra']), ritmo=r['ritmo'][i],
             alcance=3 + r['alcance'] - (0.5 if k == 'GNOMO' else 0), dps=0.0, multi=1.0, recebe=1.0,
             roubo=0.0, esquiva=0.0, escudo=0.0, dot_alvo=0.0, contra_fogo=1.0, contra_machado=1.0, contra_flecha=1.0)
    sol = not noite
    if k == 'GNOMO': f['esquiva'] = 0.12
    if k == 'GOBLIN': f['dot_alvo'] = [0.25, 0.4, 0.4][i] * [0.8, 0.8, 1.6][i] * min(1.0, 4 * f['ritmo'])   # veneno médio por segundo
    if k == 'VAMPIRO':
        f['roubo'] = [0, .15, .25][i]; f['dot_alvo'] = 0.5
        if sol: f['dps'] += HIP['dps_sol']
        elif tier == 3: f['vel'] += 0.4
    if k == 'MORTO_VIVO' and sol: f['dps'] += HIP['dps_sol']
    if k == 'ELFO_SOMBRIO':
        crit = [1.6, 1.8, 2.2][i]; ch = HIP['critico_costas_noite'] if noite else HIP['critico_costas']
        f['multi'] *= 1 + ch * (crit - 1)
        if sol: f['multi'] *= 0.75; f['vel'] -= 0.1     # ofuscado
    if k == 'LICANTROPO' and noite:
        f['dano'] += [2, 3, 5][i] + 2; f['escala'] = 1.3; f['vel'] += 0.15
    if k == 'DRACONIANO': f['fogo'] = [3, 5, 5][i]; f['alcance'] += 1.5 if tier >= 2 else 0
    if k == 'ORC': f['machado'] = True; f['multi'] *= 1.05     # quebra escudos
    if k == 'MEIO_GIGANTE': f['machado'] = True
    if k == 'MUMIA' and tier >= 2: f['recebe_alvo'] = 0.85      # Fraqueza no alvo
    if k == 'SACI': f['multi'] *= 1 + 0.3 * [0.25, 0.35, 0.45][i]; f['recebe'] *= 0.95   # golpe no salto 30% das vezes; fumaça
    if k == 'ANANSI': f['multi'] *= 1.15; f['alcance'] += 0.5   # rede prende: +20% e Lentidão II parte do tempo
    if k == 'KITSUNE': f['multi'] *= 1 + 0.3 * 0.2 + 0.15 * [0.25, 0.35, 0.5][i]   # marca e eco
    if k == 'VALHALLA': f['escudo'] = 4; f['recebe'] *= 0.9                      # investida e estandarte
    if k == 'ARBOREO': f['contra_fogo'] = 1.5; f['contra_machado'] = 1.25; f['contra_flecha'] = 0.8; f['escudo'] = 8 * 5 / 30   # casca média
    if k == 'DRACONIANO': f['contra_fogo'] = 0.0
    return f

def chance_acerto(a, b):
    base = HIP['acerto_distancia'] if a['dist'] else HIP['acerto_corpo']
    tam = min(1.12, max(0.45, b['escala'] ** 0.7))
    c = base * tam * (1 - b['esquiva'])
    if not a['dist'] and not b['dist']: c *= 1 + 0.12 * (a['alcance'] - b['alcance'])
    if not a['dist'] and b['dist']:   # corpo a corpo correndo atrás de quem atira
        c *= min(0.9, max(0.35, 0.55 + 2.5 * (a['vel'] - b['vel'])))
    return max(0.05, min(0.98, c))

def golpe(a, b, tier):
    d = a['dano'] * a['multi'] * b['recebe'] * a.get('recebe_alvo_de_b', 1)
    if a.get('machado'): d *= b['contra_machado']
    if a['dist']: d *= b['contra_flecha']
    return reduz(d, tier)

def luta(ka, kb, racas, tier, noite, rnd):
    a, b = lutador(ka, racas[ka], tier, noite), lutador(kb, racas[kb], tier, noite)
    a['recebe_alvo_de_b'] = b.get('recebe_alvo', 1); b['recebe_alvo_de_b'] = a.get('recebe_alvo', 1)
    for x in (a, b): x['hp'] = x['vida'] + x['escudo']; x['max'] = x['vida']; x['queima'] = 0.0
    t = 0.0
    # aproximação: quem atira dispara enquanto o outro chega
    for x, y in ((a, b), (b, a)):
        x['prox'], x['dot'] = 0.0, 0.0
        if not x['dist'] and y['dist']:
            x['prox'] = HIP['distancia_inicial'] / (HIP['corrida'] * (1 + x['vel']))
        elif not x['dist'] and not y['dist']:
            x['prox'] = rnd.uniform(0, 1 / x['ritmo'])
    dt = 0.05
    while t < HIP['tempo_max']:
        t += dt
        for x, y in ((a, b), (b, a)):
            if t >= x['prox']:
                x['prox'] = t + 1 / min(x['ritmo'], HIP['golpes_max'])
                if rnd.random() < chance_acerto(x, y):
                    d = golpe(x, y, 3 if tier == 3 else 1)
                    y['hp'] -= d
                    x['hp'] = min(x['max'], x['hp'] + d * x['roubo'])
                    if x.get('fogo'): y['queima'] = max(y['queima'], x['fogo'])
                    y['dot'] = max(y['dot'], x['dot_alvo'])
            fogo = x['contra_fogo'] if x['queima'] > 0 else 0.0   # 1 de dano por segundo queimando
            if x['queima'] > 0: x['queima'] -= dt
            x['hp'] -= (x['dps'] + x['dot'] + fogo) * dt
        if a['hp'] <= 0 or b['hp'] <= 0:
            if a['hp'] <= 0 and b['hp'] <= 0: return 0.5
            return 1.0 if b['hp'] <= 0 else 0.0
    return 0.5 if abs(a['hp'] / a['max'] - b['hp'] / b['max']) < 0.1 else (1.0 if a['hp'] / a['max'] > b['hp'] / b['max'] else 0.0)

def matriz(racas, tier, noite, n, seed=7):
    ks = list(racas); rnd = random.Random(seed); m = {}
    for i, ka in enumerate(ks):
        for kb in ks[i + 1:]:
            v = sum(luta(ka, kb, racas, tier, noite, rnd) if j % 2 == 0 else 1 - luta(kb, ka, racas, tier, noite, rnd) for j in range(n)) / n
            m[ka, kb] = v; m[kb, ka] = 1 - v
    return m

def main():
    ap = argparse.ArgumentParser(); ap.add_argument('--lutas', type=int, default=300)
    ap.add_argument('--saida', default=str(ROOT / 'docs/BALANCEAMENTO-SIMULADO.md')); a = ap.parse_args()
    racas = ler_racas(); ks = list(racas)
    cenarios = [(1, False, 'Tier I, dia'), (1, True, 'Tier I, noite'), (3, False, 'Tier III, dia'), (3, True, 'Tier III, noite')]
    res = {c[2]: matriz(racas, c[0], c[1], a.lutas) for c in cenarios}
    media = {c: {k: sum(m[k, o] for o in ks if o != k) / (len(ks) - 1) for k in ks} for c, m in res.items()}
    geral = {k: sum(media[c][k] for c in media) / len(media) for k in ks}
    nome = lambda k: racas[k]['nome'] + (' *' if k in NOVAS else '')
    L = ['# Balanceamento simulado (1x1)', '',
         f'Gerado por `scripts/simular_balanceamento.py` com {a.lutas} lutas por par e cenário. Não muda nada no jogo.',
         'Mostra quanto cada raça vence, em média, contra todas as outras num duelo em campo aberto com a mesma armadura.',
         '50% é o equilíbrio. Acima de 60% ou abaixo de 40% merece olhar. `*` = raça nova do guia, números do guia e algumas suposições.', '',
         '## Vitórias médias por cenário', '',
         '| Raça | Geral | ' + ' | '.join(c[2] for c in cenarios) + ' | Vida | Arma I→III |', '|' + '---|' * (len(cenarios) + 4)]
    for k in sorted(ks, key=lambda k: -geral[k]):
        r = racas[k]
        L.append(f'| {nome(k)} | **{geral[k]:.0%}** | ' + ' | '.join(f'{media[c[2]][k]:.0%}' for c in cenarios)
                 + f' | {r["coracoes"]:g} ♥ | {r["dano"][0]:g}→{r["dano"][2]:g}{" (distância)" if r["distancia"] else ""} |')
    L += ['', '## Duelos mais desequilibrados (Tier III, noite e dia)', '']
    pares = sorted({(c, x, y) for c in ('Tier III, dia', 'Tier III, noite') for (x, y) in res[c] if res[c][x, y] > 0.5},
                   key=lambda p: -res[p[0]][p[1], p[2]])[:15]
    L += ['| Cenário | Vence | Perde | Vitórias |', '|---|---|---|---|']
    L += [f'| {c} | {nome(x)} | {nome(y)} | {res[c][x, y]:.0%} |' for c, x, y in pares]
    L += ['', '## Matriz completa (Tier III, noite)', '', 'Linha vence coluna nesta porcentagem.', '',
          '| | ' + ' | '.join(racas[k]['nome'][:5] for k in ks) + ' |', '|' + '---|' * (len(ks) + 1)]
    m = res['Tier III, noite']
    for x in ks: L.append(f'| {racas[x]["nome"]} | ' + ' | '.join('—' if x == y else f'{m[x, y]*100:.0f}' for y in ks) + ' |')
    L += ['', '## O que o modelo não cobre', '',
          '- Poderes ativos com recarga (fúria orc, morcego, faixas da múmia, bote do licantropo, cópias da kitsune, raízes, redemoinho) e as classes.',
          '- Terreno: água (tritão, draconiano), escuro de caverna, portas e vãos, muralhas, quedas.',
          '- Luta em grupo: cura e escudo de aliados (Arbóreo, Valhalla) valem muito mais em guerra do que num 1x1.',
          '- Habilidade do jogador: mirar com arco e fugir bem (elfo, fada, kitsune) depende muito de quem joga.', '',
          'Para testar uma mudança: altere o número em `Raca.java`, `ArmasRaciais.java` ou em `NOVAS`/`HIP` no script e rode de novo.']
    Path(a.saida).write_text('\n'.join(L) + '\n', encoding='utf-8')
    for k in sorted(ks, key=lambda k: -geral[k]): print(f'{nome(k):28s} {geral[k]:5.0%}  ' + '  '.join(f'{media[c[2]][k]:4.0%}' for c in cenarios))

if __name__ == '__main__': main()
