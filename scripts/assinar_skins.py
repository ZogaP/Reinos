#!/usr/bin/env python3
"""Assina no MineSkin as skins de jogador do pack e grava em src/main/resources/skins_assinadas.json.

Skin de jogador só aparece se for assinada pela Mojang; o MineSkin faz isso. Os moradores não precisam:
usam o pack direto. Este script sobe as 128 skins de jogador (15 raças × 2 sexos × 4 variantes, mais as 8
formas de fera do licantropo), espera cada uma ficar pronta e salva value + signature.

Uso:
    MINESKIN_KEY=<sua chave de account.mineskin.org/keys> python scripts/assinar_skins.py
    python scripts/assinar_skins.py --so mumia vampiro      # só algumas raças
    python scripts/assinar_skins.py --faltando              # só as que ainda não estão no json

Pode parar e rodar de novo: o json é salvo depois de cada skin.
Só biblioteca padrão do Python. Precisa de internet e de uma chave do MineSkin.
"""
from pathlib import Path
import argparse, io, json, os, sys, time, uuid, zipfile
import urllib.request, urllib.error

ROOT = Path(__file__).resolve().parents[1]
PACK = ROOT / 'src/main/resources/REINOS-pack.zip'
SAIDA = ROOT / 'src/main/resources/skins_assinadas.json'
API = 'https://api.mineskin.org/v2'
RACAS = ['humano', 'anao', 'gnomo', 'elfo', 'elfo_sombrio', 'goblin', 'orc', 'meio_gigante', 'draconiano',
         'morto_vivo', 'tritao', 'licantropo', 'fada', 'mumia', 'vampiro']


def chaves(so):
    for r in RACAS:
        if so and r not in so:
            continue
        for s in 'mf':
            for v in range(1, 5):
                yield f'reinos_{r}_{s}_v0{v}'
                if r == 'licantropo':
                    yield f'reinos_licantropo_{s}_fera_v0{v}'


def pedido(metodo, url, chave, corpo=None, tipo=None):
    h = {'Authorization': f'Bearer {chave}', 'User-Agent': 'REINOS-assinar-skins/1.0', 'Accept': 'application/json'}
    if tipo:
        h['Content-Type'] = tipo
    while True:
        try:
            with urllib.request.urlopen(urllib.request.Request(url, data=corpo, headers=h, method=metodo), timeout=60) as r:
                return r.status, json.loads(r.read() or b'{}')
        except urllib.error.HTTPError as e:
            if e.code == 429:
                espera = float(e.headers.get('Retry-After') or 5)
                print(f'  limite do MineSkin, esperando {espera:.0f}s')
                time.sleep(espera)
                continue
            raise SystemExit(f'MineSkin respondeu {e.code}: {e.read()[:300]!r}')


def multipart(campos, png, nome_arquivo):
    limite = uuid.uuid4().hex
    b = io.BytesIO()
    for k, v in campos.items():
        b.write(f'--{limite}\r\nContent-Disposition: form-data; name="{k}"\r\n\r\n{v}\r\n'.encode())
    b.write(f'--{limite}\r\nContent-Disposition: form-data; name="file"; filename="{nome_arquivo}"\r\n'
            f'Content-Type: image/png\r\n\r\n'.encode())
    b.write(png)
    b.write(f'\r\n--{limite}--\r\n'.encode())
    return b.getvalue(), f'multipart/form-data; boundary={limite}'


def assinar(chave_api, nome, png):
    corpo, tipo = multipart({'variant': 'slim' if '_f_' in nome else 'classic', 'visibility': 'unlisted',
                             'name': nome[:48]}, png, nome + '.png')
    status, r = pedido('POST', f'{API}/queue', chave_api, corpo, tipo)
    while 'skin' not in r or not r['skin']:
        job = r.get('job') or {}
        if job.get('status') == 'failed':
            raise SystemExit(f'{nome}: falhou no MineSkin: {r.get("errors")}')
        time.sleep(2)
        status, r = pedido('GET', f'{API}/queue/{job["id"]}', chave_api)
    d = r['skin']['texture']['data']
    return {'value': d['value'], 'signature': d['signature']}


def main():
    a = argparse.ArgumentParser()
    a.add_argument('--so', nargs='*', help='só estas raças (ex.: mumia vampiro)')
    a.add_argument('--faltando', action='store_true', help='só as que ainda não estão no json')
    o = a.parse_args()
    chave_api = os.environ.get('MINESKIN_KEY', '').strip()
    if not chave_api:
        sys.exit('Defina MINESKIN_KEY com a chave de account.mineskin.org/keys.')
    assinadas = json.loads(SAIDA.read_text(encoding='utf-8')) if SAIDA.exists() else {}
    with zipfile.ZipFile(PACK) as z:
        lista = [k for k in chaves(o.so) if not (o.faltando and k in assinadas)]
        print(f'{len(lista)} skins para assinar')
        for i, k in enumerate(lista, 1):
            png = z.read(f'assets/reinos/textures/entity/raca/{k}.png')
            print(f'[{i}/{len(lista)}] {k}')
            assinadas[k] = assinar(chave_api, k, png)
            SAIDA.write_text(json.dumps(dict(sorted(assinadas.items())), indent=1, ensure_ascii=False) + '\n', encoding='utf-8')
    print('Pronto:', len(assinadas), 'skins em', SAIDA.relative_to(ROOT))


if __name__ == '__main__':
    main()
