"""Gera CATALOGO.md a partir dos manifestos da A03. Uso: python catalogo.py"""
import json
from pathlib import Path

AQUI = Path(__file__).parent
SITUACAO = {'raia_lunar': 'arte pronta, fora do catálogo do jogo', 'caranguejo_coral': 'arte pronta, fora do catálogo do jogo'}


def ler(pasta): return [json.loads(p.read_text(encoding='utf8')) for p in sorted((AQUI / pasta / 'manifests').glob('*.json'))]


def tabela(cabecalho, linhas): return ['| ' + ' | '.join(cabecalho) + ' |', '|' + ' --- |' * len(cabecalho), *('| ' + ' | '.join(map(str, x)) + ' |' for x in linhas), '']


def main():
    eq, cri, mov, con = map(ler, ('equipamentos', 'criaturas', 'decoracao', 'construcoes'))
    T = ['# Catálogo A03', '', '*Gerado por `catalogo.py`; não edite à mão.*', '',
         f'{len(eq)} equipamentos, {len(cri)} criaturas, {len(mov)} móveis e {sum(len(c["niveis"]) for c in con)} estruturas.', '', '## Equipamentos', '']
    T += tabela(['Id', 'Nome', 'Raça', 'Tipo', 'Raridade', 'Cubos'], [(f'`{e["id"].split(":")[-1]}`', e['nome'], e.get('raca') or 'todas', e['familia'], e.get('raridade') or '', e['tecnico']['elementos']) for e in eq])
    T += ['## Criaturas', ''] + tabela(['Id', 'Nome', 'Cubos', 'Ossos', 'Situação'], [(f'`{c["id"]}`', c['nome'], c['tecnico']['elementos'], c['tecnico'].get('ossos') or 'fixo', SITUACAO.get(c['id'], 'integrada')) for c in cri])
    T += ['## Móveis', ''] + tabela(['Id', 'Nome', 'Raça', 'Cubos'], [(f'`{m["id"]}`', m['nome'], m.get('raca') or 'todas', m['tecnico']['elementos']) for m in mov])
    T += ['## Construções', '', 'Blocos por nível, sem contar ar e água de preenchimento.', '']
    T += tabela(['Id', 'Nome', 'Lote', *(f'Nível {n}' for n in range(1, 6)), 'Camas no nível 5'], [(f'`{c["id"]}`', c['nome'], '×'.join(map(str, c['lote'])), *(n['blocos'] for n in c['niveis']), c['niveis'][-1]['camas']) for c in con])
    (AQUI / 'CATALOGO.md').write_text('\n'.join(T), encoding='utf8', newline='\n')
    print(T[4])


if __name__ == '__main__': main()
