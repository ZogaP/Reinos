"""Baixa referências CC0 (Cleveland Museum of Art, Open Access) e grava o catálogo.

Uso: python baixar_referencias.py [pasta-de-referencias]
"""
import json, sys, urllib.request
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

DEST = Path(sys.argv[1] if len(sys.argv) > 1 else r'D:\REINOS\references')
AQUI = Path(__file__).resolve().parents[1]
API = 'https://openaccess-api.clevelandart.org/api/artworks/%d'
# id: (raça que usa, categoria, o que foi estudado)
OBRAS = {
    147960: ('humanos', 'espadas', 'Proporção lâmina/empunhadura de espada de mão e meia; guarda reta e pomo de contrapeso.'),
    102585: ('humanos', 'espadas', 'Silhueta cruciforme do início do século XV; afinamento até a ponta.'),
    97050: ('humanos', 'espadas', 'Ornamento concentrado na guarda e no terço forte da lâmina, não na lâmina toda.'),
    95909: ('humanos', 'espadas', 'Canelura central curta e lâmina larga de seção constante.'),
    97044: ('humanos', 'adagas', 'Guarda larga em relação à lâmina curta.'),
    95934: ('humanos', 'adagas', 'Anel e braços da guarda, leitura de adaga em tamanho pequeno.'),
    96207: ('humanos', 'lancas', 'Partasana: asas laterais na base da ponta para diferenciar da lança comum.'),
    96054: ('humanos', 'lancas', 'Lança de parada: transição ponta, soquete, haste.'),
    95818: ('humanos', 'escudos', 'Hierarquia de aro, campo e umbo.'),
    95901: ('humanos', 'machados', 'Barba do machado e encaixe do olho no cabo.'),
    95882: ('humanos', 'machados', 'Massa da cabeça contrabalançada por esporão.'),
    95895: ('humanos', 'martelos', 'Flanges radiais: volume que se lê de qualquer ângulo.'),
    170184: ('humanos', 'armaduras', 'Armadura maximiliana: nervuras paralelas para dar direção ao metal.'),
    97032: ('humanos', 'armaduras', 'Peitoral gótico: placas em V sobrepostas.'),
    95899: ('anoes', 'machados', 'Machado inteiramente metálico, cabo curto.'),
    95881: ('anoes', 'machados', 'Bardiche: lâmina longa presa em dois pontos.'),
    95817: ('anoes', 'armaduras', 'Elmo robusto, crista central baixa.'),
    96109: ('anoes', 'armaduras', 'Elmo fechado com foles; ritmo horizontal.'),
    95876: ('anoes', 'martelos', 'Encaixe com talas de ferro descendo pelo cabo.'),
    112292: ('elfos', 'adagas', 'Khanjar: curva em S e empunhadura esculpida.'),
    112281: ('elfos', 'espadas', 'Curvatura progressiva da lâmina e pomo em disco.'),
    112293: ('elfos', 'adagas', 'Contraste entre material claro da empunhadura e lâmina escura.'),
    96090: ('elfos', 'lancas', 'Ponta foliácea, leitura de folha.'),
    104111: ('tritoes', 'lancas', 'Farpas voltadas para trás, função de arpão.'),
    104094: ('tritoes', 'lancas', 'Ponta longa com soquete amarrado.'),
    144279: ('tritoes', 'tridentes', 'Trishula: dentes laterais que nascem curvos da base e dente central mais alto.'),
    168569: ('tritoes', 'ornamentos', 'Motivo de sereias e lótus em relevo circular.'),
    680766: ('tritoes', 'armaduras', 'Elmo coríntio: abertura em T usada no elmo tritão.'),
}

def pega(url, binario=False):
    r = urllib.request.Request(url, headers={'User-Agent': 'Mozilla/5.0 art-reference-catalog'})
    with urllib.request.urlopen(r, timeout=30) as f:
        return f.read() if binario else json.load(f)

def uma(par):
    i, (raca, cat, porque) = par
    try:
        o = pega(API % i)['data']
        if o['share_license_status'] != 'CC0':
            return {'id': i, 'erro': 'licença ' + o['share_license_status']}
        img = pega(o['images']['web']['url'], True)
        rel = Path(raca) / cat / f'cma_{i}.jpg'
        (DEST / rel).parent.mkdir(parents=True, exist_ok=True)
        (DEST / rel).write_bytes(img)
        autores = '; '.join(c['description'] for c in o.get('creators') or []) or 'autor não identificado pelo museu'
        return {'id': i, 'arquivo': rel.as_posix(), 'titulo': o['title'], 'autor': autores,
                'cultura': '; '.join(o.get('culture') or []), 'data': o.get('creation_date'),
                'fonte': o['url'], 'acervo': 'The Cleveland Museum of Art, Open Access', 'licenca': 'CC0 1.0',
                'raca': raca, 'categoria': cat, 'justificativa': porque}
    except Exception as e:
        return {'id': i, 'erro': repr(e)[:160]}

if __name__ == '__main__':
    with ThreadPoolExecutor(8) as t:
        res = list(t.map(uma, OBRAS.items()))
    ok = [r for r in res if 'erro' not in r]
    (AQUI / 'references').mkdir(exist_ok=True)
    (AQUI / 'references' / 'museus.json').write_text(json.dumps(ok, ensure_ascii=False, indent=1), encoding='utf8')
    print(len(ok), 'baixadas;', [r for r in res if 'erro' in r])
