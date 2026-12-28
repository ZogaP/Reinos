#!/usr/bin/env python3
"""Coloca os ícones e o fundo da A06 num resource pack.

  python scripts/interface_a06.py --saida /tmp/candidato.zip   # candidato, sem tocar no pack do projeto
  python scripts/interface_a06.py --aplicar                    # grava em src/main/resources (só após acordo com Miguel)

Rode depois de aplicar_renaissance.py e gerar.py. O mesmo conteúdo gera sempre o mesmo arquivo.
"""
import argparse, hashlib, json, re, zipfile
from pathlib import Path

RAIZ = Path(__file__).resolve().parents[1]
PACK = RAIZ / 'src/main/resources/REINOS-pack.zip'
ARTE = RAIZ / 'arte/renaissance-a06'
GLIFO = '\ue008'
FONTE = 'assets/reinos/font/gui.json'

def arquivos():
    icones = {p.stem: p.read_bytes() for p in sorted((ARTE / 'icones').glob('*.png'))}
    painel = (RAIZ / 'src/main/java/br/reinos/colonia/PainelHuts.java').read_text('utf-8')
    usados = set(re.findall(r't\.item\([^,"]+, "([a-z]+)", Material', painel)) | set(re.findall(r'-> "([a-z]+)";', painel)) | {'ok', 'cadeado'}
    assert usados <= icones.keys(), f'Ícones sem arte: {usados - icones.keys()}'
    novo = {'assets/reinos/textures/font/gui/huts_lista.png': (ARTE / 'fundos/huts_lista.png').read_bytes()}
    for nome, png in icones.items():
        novo[f'assets/reinos/textures/item/interface/{nome}.png'] = png
        novo[f'assets/reinos/models/item/interface/{nome}.json'] = json.dumps(
            {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'reinos:item/interface/{nome}'}}).encode()
        novo[f'assets/reinos/items/interface/{nome}.json'] = json.dumps(
            {'model': {'type': 'minecraft:model', 'model': f'reinos:item/interface/{nome}'}}).encode()
    return novo

def conferir(antes, depois, novo):
    """Todo arquivo que já existia continua igual, byte a byte. Só gui.json muda, e só ganha o glifo novo."""
    with zipfile.ZipFile(antes) as a, zipfile.ZipFile(depois) as d:
        assert d.testzip() is None, 'zip corrompido'
        velhos, atuais = [{n for n in z.namelist() if not n.endswith('/')} for z in (a, d)]
        assert len(d.namelist()) == len(set(d.namelist())), 'entrada repetida'
        assert atuais == velhos | novo.keys(), f'faltou ou sobrou arquivo: {(velhos | novo.keys()) ^ atuais}'
        mudou = [n for n in sorted(velhos - novo.keys() - {FONTE}) if a.read(n) != d.read(n)]
        assert not mudou, f'arquivos alterados: {mudou[:5]}'
        sem = lambda z: [p for p in json.loads(z.read(FONTE))['providers'] if GLIFO not in ''.join(p.get('chars', []))]
        assert sem(a) == sem(d), 'gui.json perdeu algo'
        assert all(d.read(n) == b for n, b in novo.items())
    return len(velhos)

def main():
    a = argparse.ArgumentParser(); g = a.add_mutually_exclusive_group(required=True)
    g.add_argument('--saida', type=Path); g.add_argument('--aplicar', action='store_true')
    a = a.parse_args()
    with zipfile.ZipFile(PACK) as z:
        antigos = [(i, z.read(i)) for i in z.infolist() if not i.is_dir()]
    novo = arquivos()
    destino = PACK.with_suffix('.tmp') if a.aplicar else a.saida
    with zipfile.ZipFile(destino, 'w', zipfile.ZIP_DEFLATED) as z:
        for info, dados in antigos:
            if info.filename in novo: continue
            if info.filename == FONTE:
                fonte = json.loads(dados)
                fonte['providers'] = [p for p in fonte['providers'] if GLIFO not in ''.join(p.get('chars', []))]
                fonte['providers'].insert(0, {'type': 'bitmap', 'file': 'reinos:font/gui/huts_lista.png', 'ascent': 13, 'height': 222, 'chars': [GLIFO]})
                dados = json.dumps(fonte, indent=2, ensure_ascii=False).encode()  # como o arquivo original
            z.writestr(info, dados)
        for nome, dados in sorted(novo.items()):
            info = zipfile.ZipInfo(nome, (2026, 12, 28, 0, 0, 0)); info.compress_type = zipfile.ZIP_DEFLATED; info.external_attr = 0o644 << 16
            z.writestr(info, dados)
    total = conferir(PACK, destino, novo)
    if a.aplicar: destino.replace(PACK); destino = PACK
    print(f'{destino}: {total} arquivos conferidos, {len(novo)} da A06, {destino.stat().st_size} bytes')
    print('SHA-1', hashlib.sha1(destino.read_bytes()).hexdigest())

if __name__ == '__main__': main()
