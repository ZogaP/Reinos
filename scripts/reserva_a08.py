#!/usr/bin/env python3
"""Dá a cada móvel do ReinosMundo uma aparência do próprio jogo para quem não tem o pack.

  python scripts/reserva_a08.py --aplicar

O móvel passa a ser um item comum (barril, estandarte, bigorna) com um texto em custom_model_data. O pack ensina o item a trocar
de modelo quando lê o texto. Sem o pack, sobra o item comum, e nunca o cubo roxo e preto.
Rode por último, depois de decoracao_a07.py. --vanilla ARQUIVO refaz a cópia das definições do jogo ao mudar de versão do Minecraft.
"""
import hashlib, json, sys, zipfile
from pathlib import Path

RAIZ = Path(__file__).resolve().parents[1]
PACK = RAIZ / 'mundo/src/main/resources/mundo-pack.zip'
CATALOGO = RAIZ / 'mundo/src/main/resources/catalogo.json'
VANILLA = RAIZ / 'mundo/ferramentas/itens-vanilla-26.3.json'
COR = {'humano': 'BLUE', 'orc': 'RED', 'elfo': 'GREEN', 'anao': 'GRAY', 'tritao': 'CYAN', 'vampiro': 'BLACK', 'kitsune': 'ORANGE', 'fada': 'PINK', 'licantropo': 'BROWN', 'gnomo': 'YELLOW', 'elfo_sombrio': 'PURPLE',
       'goblin': 'LIME', 'meio_gigante': 'LIGHT_GRAY', 'draconiano': 'ORANGE', 'morto_vivo': 'LIGHT_GRAY', 'mumia': 'WHITE', 'saci': 'LIGHT_BLUE', 'anansi': 'MAGENTA', 'valhalla': 'BLUE', 'arboreo': 'GREEN'}
# Só onde a base do catálogo não lembra a peça. As outras usam a própria base.
TROCA = {'pote_vagalume': 'LANTERN', 'flor_de_lua': 'LILY_OF_THE_VALLEY', 'candelabro_gotico': 'CANDLE', 'estandarte_real': 'BLUE_BANNER', 'forja_ana': 'ANVIL', 'relogio_gnomico': 'COPPER_BLOCK', 'harpa_elfica': 'JUKEBOX',
         'braseiro_umbral': 'SOUL_CAMPFIRE', 'bau_tesouro_goblin': 'BARREL', 'lapide_cripta': 'COBBLESTONE_WALL', 'lanterna_feica': 'LANTERN', 'braseiro_saci': 'CAMPFIRE', 'tear_anansi': 'LOOM', 'lanterna_torii': 'SOUL_LANTERN'}
js = lambda o: json.dumps(o, separators=(',', ':')).encode()

def reserva(k, d):
    for tipo, fim in (('bandeira_', '_BANNER'), ('brasao_', '_WOOL')):
        if d.get('colecao') == 'A07' and k.startswith(tipo): return COR[k[len(tipo):]] + fim
    return TROCA.get(k, d['base'])

def main():
    texto = CATALOGO.read_text('utf-8'); cat = json.loads(texto); moveis = {k: d for k, d in cat['itens'].items() if d['tipo'] == 'movel'}
    for k, d in moveis.items(): d['reserva'] = reserva(k, d)
    usados = sorted({d['reserva'].lower() for d in moveis.values()} | {'paper'})
    if sys.argv[1:2] == ['--vanilla']:
        todos = json.loads(Path(sys.argv[2]).read_text('utf-8')); VANILLA.write_text(json.dumps({m: todos[m] for m in usados}, indent=1) + '\n', 'utf-8'); return print(len(usados), 'definições do jogo')
    if sys.argv[1:] != ['--aplicar']: raise SystemExit(__doc__)
    vanilla = json.loads(VANILLA.read_text('utf-8')); assert set(usados) == vanilla.keys(), set(usados) ^ vanilla.keys()
    with zipfile.ZipFile(PACK) as z: arquivos = [(i, z.read(i)) for i in z.infolist() if not i.is_dir() and not i.filename.startswith('assets/minecraft/items/')]
    dados = {i.filename: b for i, b in arquivos}; modelo = lambda n: json.loads(dados[f'assets/reinos_mundo/items/{n}.json'])['model']; casos = {m: [] for m in usados}
    for k, d in moveis.items():
        m = d.get('modelo'); casos[d['reserva'].lower()].append({'when': f'reinos_mundo:movel/{m or k}', 'model': modelo(f'movel/{m}' if m else k)}); casos['paper'].append({'when': f'reinos_mundo:{k}', 'model': modelo(k)})
    novo = {}
    for m in usados:
        base = vanilla[m]; novo[f'assets/minecraft/items/{m}.json'] = js({**base, 'model': {'type': 'minecraft:select', 'property': 'minecraft:custom_model_data', 'index': 0, 'cases': casos[m], 'fallback': base['model']}})
    tmp = PACK.with_suffix('.tmp')
    with zipfile.ZipFile(tmp, 'w', zipfile.ZIP_DEFLATED) as z:
        for i, b in arquivos: z.writestr(i, b)
        for n, b in sorted(novo.items()):
            i = zipfile.ZipInfo(n, (2026, 12, 28, 0, 0, 0)); i.compress_type = zipfile.ZIP_DEFLATED; i.external_attr = 0o644 << 16; z.writestr(i, b)
    with zipfile.ZipFile(tmp) as d: assert d.testzip() is None and all(d.read(i.filename) == b for i, b in arquivos)
    tmp.replace(PACK); CATALOGO.write_text(json.dumps(cat, ensure_ascii=False, indent=2) + ('\n' if texto.endswith('\n') else ''), 'utf-8')
    print(f'{len(arquivos)} arquivos preservados, {len(novo)} itens do jogo ensinados, {len(moveis)} móveis com reserva, {PACK.stat().st_size} bytes\nSHA-1', hashlib.sha1(PACK.read_bytes()).hexdigest())

if __name__ == '__main__': main()
