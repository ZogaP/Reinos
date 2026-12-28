#!/usr/bin/env python3
"""Coloca no pack do Reinos os equipamentos de ofício da A08 e os três sinais de experiência da A07.

  python scripts/equipamentos_a08.py --aplicar

Só acrescenta. Ninguém os veste enquanto o código não pedir. Rode depois de interface_a06.py; o mesmo conteúdo gera sempre o mesmo pack.
"""
import hashlib, json, sys, zipfile
from pathlib import Path

RAIZ = Path(__file__).resolve().parents[1]
PACK = RAIZ / 'src/main/resources/REINOS-pack.zip'
A08, A07 = RAIZ / 'arte/renaissance/A08/equipamentos', RAIZ / 'arte/renaissance/A07/cidadaos'
js = lambda o: json.dumps(o, separators=(',', ':')).encode()

def main():
    if sys.argv[1:] != ['--aplicar']: raise SystemExit(__doc__)
    ficha = json.loads((A08 / 'manifest.json').read_text('utf-8')); novo = {}
    for f in ficha['pecas']:
        assert f['ok'], f['id']; n = f['id'].split('/')[1]
        novo[f'assets/reinos/items/oficios/{n}.json'] = js({'model': {'type': 'minecraft:model', 'model': f'reinos:item/oficios/{n}'}})
        novo[f'assets/reinos/models/item/oficios/{n}.json'] = js(json.loads((A08 / f'models/{n}.json').read_text('utf-8')))
        novo[f'assets/reinos/textures/item/oficios/{n}.png'] = (A08 / f'textures/{n}.png').read_bytes()
    camadas = {k: A08 / f'camadas/{k}.png' for k in ficha['camadas']} | {f'insignia_{k}': A07 / f'insignia_{k}.png' for k in ('aprendiz', 'oficial', 'mestre')}
    for k, p in camadas.items():
        novo[f'assets/reinos/equipment/{k}.json'] = js({'layers': {'humanoid': [{'texture': f'reinos:{k}'}]}})
        novo[f'assets/reinos/textures/entity/equipment/humanoid/{k}.png'] = p.read_bytes()
    with zipfile.ZipFile(PACK) as z: velhos = [(i, z.read(i)) for i in z.infolist() if not i.is_dir() and i.filename not in novo]
    tmp = PACK.with_suffix('.tmp')
    with zipfile.ZipFile(tmp, 'w', zipfile.ZIP_DEFLATED) as z:
        for i, b in velhos: z.writestr(i, b)
        for n, b in sorted(novo.items()):
            i = zipfile.ZipInfo(n, (2026, 12, 28, 0, 0, 0)); i.compress_type = zipfile.ZIP_DEFLATED; i.external_attr = 0o644 << 16; z.writestr(i, b)
    with zipfile.ZipFile(tmp) as d: assert d.testzip() is None and all(d.read(i.filename) == b for i, b in velhos)
    tmp.replace(PACK); print(f'{len(velhos)} arquivos preservados, {len(novo)} de ofício, {PACK.stat().st_size} bytes\nSHA-1', hashlib.sha1(PACK.read_bytes()).hexdigest())

if __name__ == '__main__': main()
