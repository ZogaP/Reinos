#!/usr/bin/env python3
"""Mede a fonte padrão do Minecraft e grava src/main/resources/larguras_fonte.txt (só números, nenhuma arte do jogo).

O painel de poderes divide a linha com os avisos e precisa saber quanto cada aviso ocupa.
Uso: python scripts/larguras_fonte.py <cliente.jar> <pasta assets>   (rode de novo ao mudar a versão do jogo)
"""
import io, json, sys, zipfile
from pathlib import Path
from PIL import Image

FAIXAS = [(0x20, 0x17F), (0x2000, 0x2BFF), (0x1F300, 0x1FAFF)]
SAIDA = Path(__file__).resolve().parents[1] / 'src/main/resources/larguras_fonte.txt'


def bitmap(jar, prov, larg):
    im = Image.open(io.BytesIO(jar.read('assets/minecraft/textures/' + prov['file'].split(':')[1]))).convert('RGBA').getchannel('A')
    cols, lins = len(prov['chars'][0]), len(prov['chars']); w, h = im.width // cols, im.height // lins; escala = prov.get('height', 8) / h
    for y, linha in enumerate(prov['chars']):
        for x, ch in enumerate(linha):
            if ch == '\0' or ord(ch) in larg: continue
            caixa = im.crop((x * w, y * h, x * w + w, y * h + h)).getbbox()
            larg[ord(ch)] = int(.5 + (caixa[2] if caixa else 0) * escala) + 1


def unifont(assets, larg):
    objetos = json.loads(max((assets / 'indexes').glob('*.json'), key=lambda p: int(p.stem) if p.stem.isdigit() else 0).read_text())['objects']
    ler = lambda n: (assets / 'objects' / objetos[n]['hash'][:2] / objetos[n]['hash']).read_bytes()
    for prov in json.loads(ler('minecraft/font/include/unifont.json'))['providers']:
        if prov['type'] != 'unihex' or prov.get('filter', {}).get('jp'): continue
        with zipfile.ZipFile(io.BytesIO(ler('minecraft/' + prov['hex_file'].split(':')[1]))) as z:
            for n in z.namelist():
                if not n.endswith('.hex'): continue
                for linha in z.read(n).decode().split():
                    cod, hexa = linha.split(':'); cod = int(cod, 16)
                    if cod in larg or not any(a <= cod <= b for a, b in FAIXAS): continue
                    bits = len(hexa) // 16 * 4; uniao = 0
                    for i in range(16): uniao |= int(hexa[i * bits // 4:(i + 1) * bits // 4], 16)
                    esq, dir_ = (bits - uniao.bit_length(), bits - 1 - ((uniao & -uniao).bit_length() - 1)) if uniao else (0, bits - 1)
                    for o in prov.get('size_overrides', []):
                        if ord(o['from']) <= cod <= ord(o['to']): esq, dir_ = o['left'], o['right']
                    larg[cod] = (dir_ - esq + 1) // 2 + 1


def main():
    jar, larg = zipfile.ZipFile(sys.argv[1]), {}
    for ref in ('space', 'default'):
        for prov in json.loads(jar.read(f'assets/minecraft/font/include/{ref}.json'))['providers']:
            if prov['type'] == 'space': larg.update({ord(k): int(v) for k, v in prov['advances'].items()})
            else: bitmap(jar, prov, larg)
    unifont(Path(sys.argv[2]), larg)
    grupos = {}
    for c in sorted(c for c in larg if any(a <= c <= b for a, b in FAIXAS)):
        g = grupos.setdefault(larg[c], [])
        if g and g[-1][1] == c - 1: g[-1][1] = c
        else: g.append([c, c])
    SAIDA.write_text('# largura=faixas de caracteres (hexadecimal); gerado por scripts/larguras_fonte.py\n' + ''.join(
        f'{w}=' + ','.join(f'{a:x}' if a == b else f'{a:x}-{b:x}' for a, b in g) + '\n' for w, g in sorted(grupos.items())), encoding='utf8', newline='\n')
    print(len(larg), 'caracteres ·', ' '.join(f'{c}={larg.get(ord(c))}' for c in 'AiI ãç✦⚔☀·—🩸'))


if __name__ == '__main__': main()
