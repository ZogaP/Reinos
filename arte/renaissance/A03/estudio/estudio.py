"""Estúdio REINOS: interface local. Uso: python estudio.py [--porta 8790] [--sem-navegador]

Atende só este computador (127.0.0.1) e só pedidos feitos pela própria página.
"""
import argparse, json, mimetypes, os, subprocess, sys, threading, traceback, webbrowser, base64
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import parse_qs, unquote, urlsplit
import oficina as O

WEB = O.AQUI / 'web'
BLOCKBENCH = [Path(p) / 'Blockbench/Blockbench.exe' for p in (os.environ.get('ProgramFiles', ''), os.environ.get('LOCALAPPDATA', '') + '/Programs') if p]
TRAVA = threading.Lock()


def blockbench(id, v):
    p = O.editar(id, v); exe = next((e for e in BLOCKBENCH if e.exists()), None)
    if not exe: raise O.Erro(f'Não achei o Blockbench instalado. O arquivo para editar está em {p}')
    subprocess.Popen([str(exe), str(p)], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL); return {'arquivo': str(p)}


def alvo(s): o, i, v = s.split('/'); return o, i, int(v)
def novo(r): return {'id': r[0], 'v': r[1]}


GET = {'itens': lambda q: {'itens': O.itens(), 'rampas': O.rampas(), 'familias': list(O.FAMILIAS), 'racas': sorted({p.stem.split('_')[1] for p in O.SKINS.glob('reinos_*_m_v01.png')})},
       'item': lambda q: O.abrir(q['origem'], q['id'], q.get('v')), 'comparar': lambda q: O.comparar(alvo(q['a']), alvo(q['b'])), 'conflitos': lambda q: O.conflitos()}
POST = {'importar': lambda d: novo(O.importar(d['arquivo'], base64.b64decode(d['dados']), base64.b64decode(d['textura']) if d.get('textura') else None, d.get('id', ''), d.get('nome', ''), d.get('familia', ''), d.get('raca', ''), d.get('versao_de', ''))),
        'copiar': lambda d: novo(O.copiar(d['id'])), 'recolorir': lambda d: novo(O.recolorir(d['id'], d['v'], d['mapa'], d.get('nota', ''))),
        'blockbench': lambda d: blockbench(d['id'], d['v']), 'trazer': lambda d: novo(O.trazer(d['id'], d.get('nota', ''))), 'empacotar': lambda d: O.empacotar(d['nome'], d['itens'])}


class Pagina(BaseHTTPRequestHandler):
    def log_message(s, *a): pass

    def _local(s):
        """Barra outros sites: o nome do host e a origem precisam ser desta página."""
        eu = {f'127.0.0.1:{s.server.server_port}', f'localhost:{s.server.server_port}'}; o = s.headers.get('Origin')
        return s.headers.get('Host') in eu and (not o or urlsplit(o).netloc in eu)

    def _manda(s, cod, corpo, tipo='application/json; charset=utf-8'):
        s.send_response(cod); s.send_header('Content-Type', tipo); s.send_header('Content-Length', str(len(corpo))); s.send_header('Cache-Control', 'no-store'); s.send_header('X-Content-Type-Options', 'nosniff')
        s.send_header('Content-Security-Policy', "default-src 'self'; img-src 'self' data:; style-src 'self' 'unsafe-inline'"); s.end_headers(); s.wfile.write(corpo)

    def _json(s, fn, arg):
        try:
            with TRAVA: r = fn(arg)
            s._manda(200, json.dumps(r, ensure_ascii=False).encode())
        except O.Erro as e: s._manda(400, json.dumps({'erro': str(e)}, ensure_ascii=False).encode())
        except (KeyError, ValueError, TypeError): traceback.print_exc(); s._manda(400, json.dumps({'erro': 'Não entendi o arquivo ou o pedido. O detalhe técnico está na janela do estúdio.'}, ensure_ascii=False).encode())

    def do_GET(s):
        if not s._local(): return s._manda(403, b'{}')
        u = urlsplit(s.path); c = unquote(u.path)
        if c.startswith('/api/') and c[5:] in GET: return s._json(GET[c[5:]], {k: v[0] for k, v in parse_qs(u.query).items()})
        base, rel = next(((b, c[len(p):]) for p, b in (('/arquivo/oficina/', O.OFICINA), ('/arquivo/a02/', O.A02), ('/', WEB)) if c.startswith(p)), (WEB, '')); f = (base / (rel or 'index.html')).resolve()
        if not f.is_relative_to(base.resolve()) or not f.is_file(): return s._manda(404, b'{"erro":"nao existe"}')
        s._manda(200, f.read_bytes(), {'.js': 'text/javascript; charset=utf-8', '.html': 'text/html; charset=utf-8'}.get(f.suffix) or mimetypes.guess_type(f.name)[0] or 'application/octet-stream')

    def do_POST(s):
        n = int(s.headers.get('Content-Length') or 0); c = s.path.removeprefix('/api/')
        if not s._local() or s.headers.get('Content-Type') != 'application/json' or c not in POST: return s._manda(403, b'{}')
        if n > 40_000_000: return s._manda(413, '{"erro":"Arquivo grande demais (limite de 30 MB)."}'.encode())
        s._json(POST[c], json.loads(s.rfile.read(n)))


if __name__ == '__main__':
    a = argparse.ArgumentParser(); a.add_argument('--porta', type=int, default=8790); a.add_argument('--sem-navegador', action='store_true'); a = a.parse_args(); url = f'http://127.0.0.1:{a.porta}'
    try: srv = ThreadingHTTPServer(('127.0.0.1', a.porta), Pagina)
    except OSError: sys.exit(f'A porta {a.porta} está ocupada. O estúdio talvez já esteja aberto em {url}. Para usar outra: --porta 8791')
    print(f'Estúdio REINOS aberto em {url}\nFeche esta janela para encerrar.', flush=True)
    if not a.sem_navegador: threading.Timer(.5, webbrowser.open, (url,)).start()
    try: srv.serve_forever()
    except KeyboardInterrupt: pass
