"""Monta um datapack de teste: as 50 estruturas, uma função que as coloca e outra que compara cada bloco.

python datapack.py <pasta datapacks do mundo descartável> [x y z]
No console: /function reinos_construcoes:colocar  e depois  /function reinos_construcoes:conferir
"""
import json, shutil, sys
from pathlib import Path
import gerar as G, jogo as J
A = Path(__file__).resolve().parent; D = Path(sys.argv[1]) / 'reinos_a03_construcoes'; X, Y, Z = map(int, sys.argv[2:5]) if len(sys.argv) > 4 else (2000, 200, 2000); PASSO = 52
shutil.rmtree(D, ignore_errors=True); N = D / 'data/reinos_construcoes'; (N / 'structure').mkdir(parents=True); (N / 'function').mkdir()
v = json.loads(J.Z.read('version.json'))['pack_version']; f = v.get('data_major', v.get('data')); (D / 'pack.mcmeta').write_text(json.dumps({'pack': {'description': 'REINOS A03: teste de construções', 'min_format': f, 'max_format': f}}))
por, conf = [], []; n_ = 0
def escreve(nome, L): (N / f'function/{nome}.mcfunction').write_text('\n'.join(L) + '\n', encoding='utf8')
for i, k in enumerate(G.NOMES):
    for n in range(1, 6):
        shutil.copy(A / f'estruturas/{k}/{k}_{n}.nbt', N / f'structure/{k}_{n}.nbt'); o = G.fazer(k, n); lo, _ = o.limites(); x, z = X + (n - 1) * PASSO, Z + i * PASSO; L = []
        chao = 'sand' if o.agua else 'grass_block'; por += [f'fill {x - 3} {Y - 1} {z - 3} {x + 48} {Y - 1} {z + 48} dirt', f'fill {x - 3} {Y} {z - 3} {x + 48} {Y} {z + 48} {chao}', f'place template reinos_construcoes:{k}_{n} {x + lo[0]} {Y + lo[1]} {z + lo[2]}']
        for (a, b, c), s in o.d.items():
            if s == 'air' or s.startswith('water'): continue
            L.append(f'execute unless block {x + a} {Y + b} {z + c} minecraft:{s} run say DIF {k}_{n} {a} {b} {c} {s}'); n_ += 1
        L.append(f'say CONFERIDO {k}_{n} {len(L)}'); escreve(f'conf_{k}_{n}', L); conf.append(f'schedule function reinos_construcoes:conf_{k}_{n} {len(conf) * 4 + 1}t')
x1, z1 = X + 5 * PASSO, Z + 10 * PASSO; meio = Z + 5 * PASSO
escreve('carregar', [f'forceload add {X - 16} {a} {x1} {a + 160}' for a in range(Z - 16, z1, 160)]); escreve('colocar', por + ['say COLOCADO']); escreve('conferir', conf); print(n_, 'blocos a conferir')
