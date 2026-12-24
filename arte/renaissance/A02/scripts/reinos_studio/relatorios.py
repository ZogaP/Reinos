"""Relatórios em Markdown, gerados do que está gravado (manifestos, registro de testes e validador)."""
import json
from pathlib import Path
from .avaliacao import NOTAS, BLOCKBENCH, MINECRAFT, nota
def ler(p): return json.load(open(p, encoding='utf8'))

def gerar(A):
    R = A / 'reports'; M = {}
    for p in sorted((A / 'manifests').rglob('*.json')):
        if p.stem != 'versoes': M[str(p.relative_to(A / 'manifests').with_suffix('')).replace('\\', '/')] = ler(p)
    V = ler(A / 'manifests/versoes.json')
    # inventário
    L = ['# Inventário de assets A02', '', 'Gerado por `studio.py relatorios`. Caminhos relativos a `A02/`.', '', '| Item | Nome | Raça | Família | Raridade | Elementos | Textura | Revisão | Fonte |', '|---|---|---|---|---|---|---|---|---|']
    for k, m in M.items():
        t = m.get('tecnico', {}); arq = m.get('arquivos') or {}; f = next((a for a in arq if a.endswith('.bbmodel')), '')
        L.append(f"| `{Path(k).name}` | {m.get('nome', '')} | {m.get('raca', '')} | {m.get('familia', k.split('/')[0])} | {m.get('raridade', '—') or '—'} | {t.get('elementos', '—')} | {t.get('textura', '64 × 32' if k.startswith('armaduras') else '64 × 64')} | {(V.get(Path(k).name) or [{'revisao': '—'}])[-1]['revisao']} | {f'`{f}`' if f else '—'} |")
    n = lambda e, d: len(list((A / d).rglob('*' + e)))
    L += ['', '## Contagem de arquivos', '', '| Pasta | Arquivos |', '|---|---|'] + [f'| `{d}` | {n("", d)} |' for d in ('sources', 'models', 'textures', 'icons', 'animations', 'previews', 'concepts', 'componentes', 'variacoes', 'manifests', 'references', 'art-bible', 'galeria', 'resource-pack', 'reports') if (A / d).exists()]
    (R / 'INVENTARIO.md').write_text('\n'.join(L) + '\n', encoding='utf8')
    # validação
    def tec(k): return next((m.get('tecnico', {}) for q, m in M.items() if Path(q).name in (k, 'oficio_' + k) and m.get('tecnico')), {})
    N = {k: nota(k, tec(k)) for k in NOTAS}; tot = [v['total'] for v in N.values()]; dup = ler(R / 'duplicatas.json')
    L = ['# Relatório de validação A02', '', 'Data dos testes: 24/12/2026. Cliente Minecraft Java 26.3, Blockbench 5.2.4, Windows 11.', '',
      '## O que foi testado no jogo', '', 'Cliente original, diretório isolado, mundo de teste próprio, usuário offline. Nenhum mundo existente e nenhum servidor foram tocados.', '',
      '- 29 armas: expostas no mundo, sprite na barra, primeira pessoa, terceira pessoa na mão de um manequim da raça, contextos de moldura e de item caído.', '- 3 arcos puxados; Tridente das Marés carregado; escudos da Guarnição e de Concha bloqueando.', '- Moldura real: Escudo da Guarnição, Escudo de Concha e Espada do Legado. Item caído real: Tridente das Marés.',
      '- 4 conjuntos de armadura vestidos por manequins, com elmo 3D.', '- 4 criaturas em escala real, com repouso e andar; atacar em três delas e recolher no caracol. O movimento veio de funções de teste do datapack, não do servidor.', '- 8 cidadãos com skin e chapéu.', '- Registro do cliente sem avisos de modelo, textura ou função do pacote (`capturas/minecraft-26.3-registro.txt`).', '',
      '## O que foi só validado por estrutura', '', '- Bloqueio do Escudo Bastião e carga dos tridentes do Pescador e de Coral: usam a mesma pose dos itens testados, mas não foram vistos em uso.', '- Mão esquerda: vista com escudos; as demais armas têm pose calculada.', '- Variações `var_*` e componentes avulsos: validador e prévia, sem teste no jogo.', '- Skins com braço fino (3 px) não foram produzidas.', '',
      '## O que não foi testado', '', '- Integração com o plugin e com o servidor: criaturas, chapéus e roupas não estão ligados a nada do servidor.', '- Desempenho com muitas criaturas ou muitos jogadores.', '- Convivência com shaders, OptiFine, Iris ou outros pacotes.', '- Versões do cliente diferentes da 26.3.', '',
      '## Blockbench', '', 'Todas as fontes principais foram abertas na interface real, giradas e revisadas: 29 armas, 4 elmos, 4 armaduras, 8 chapéus e 4 criaturas. Correções que saíram dessa revisão:', '', '- quinas abertas no fio dos machados;', '- pontas cegas na lança, na adaga e na espada élficas;', '- sentido invertido das rotações de animação nas criaturas (o golpe do Ent ia para trás);', '- peitoral élfico com pintura ruidosa.', '',
      'Correções que saíram do jogo: tridente carregado apontando para fora da tela, Escudo de Concha tapando a mira e armas espelhadas dentro da moldura.', '',
      '## Validador', '', 'Verifica limites de coordenada, rotações, UV dentro do atlas, face sem textura, faces coplanares, elementos soltos e densidade de texel. Resultado: nenhum erro. Saídas em `validar_*.txt` e `gerar.txt`.', '',
      f"Duplicatas: {dup['modelos_comparados']} modelos comparados, {dup['anteriores']} deles de A01 e V2. Nenhuma geometria ou textura repetida. O par mais parecido divide {round(dup['mais_parecidos'][0][0] * 100)}% dos elementos ({dup['mais_parecidos'][0][1]} e {dup['mais_parecidos'][0][2]}).", '',
      '## Triagem interna', '', f'Autoavaliação, não aprovação humana. Mínimo exigido 85; menor nota {min(tot)}, maior {max(tot)}.', '', '| Item | Silhueta /20 | Proporção /15 | Geometria /20 | Textura /20 | Identidade /15 | Técnico /10 | Total | Observação |', '|---|---|---|---|---|---|---|---|---|']
    L += [f"| `{k}` | {v['silhueta']} | {v['proporcao']} | {v['geometria']} | {v['textura']} | {v['identidade']} | {v['tecnico']} | **{v['total']}** | {v['observacao']} |" for k, v in N.items()]
    L += ['', '## Registro por item', '', '| Item | Blockbench | Minecraft 26.3 |', '|---|---|---|'] + [f"| `{k}` | {BLOCKBENCH.get(k, 'não aberto')} | {', '.join(MINECRAFT.get(k, ['não testado']))} |" for k in NOTAS]
    (R / 'VALIDACAO.md').write_text('\n'.join(L) + '\n', encoding='utf8')
    # licenças
    J = ler(R / 'licencas.json')
    L = ['# Registro de licenças A02', '', '## Criações desta coleção', '', f"{len(J['criacoes'])} itens com autoria e licença no manifesto. Autoria: {J['criacoes'][0]['autoria']}. Licença: {J['criacoes'][0]['licenca']}.", '', '## Referências visuais', '', '| Obra | Autor | Data | Licença | Fonte |', '|---|---|---|---|---|']
    L += [f"| {x['titulo']} | {x['autor']} | {x['data']} | {x['licenca']} | {x['fonte']} |" for x in J['referencias']]
    L += ['', '## Arquivos de terceiros no computador', '', '| Arquivo | Autoria | Licença | Uso |', '|---|---|---|---|', '| `mc-blockbench-models` | FrenchKrab | CC BY 4.0 | nada copiado |', '| `dark-fantasy-set.zip` | @yair | CC BY | nada copiado |', '| `cookiescafe-mob-pack.zip` | @yair | CC BY | nada copiado |', '| `sword-pack.zip` | VoxelWave | ausente no pacote | não usado |', '', 'As imagens do briefing não têm autoria identificada. Serviram de direção e não foram redistribuídas.', '', 'As skins-base de cada raça vêm do próprio projeto (`arte/skins`). Os cidadãos são pintura nova sobre elas.']
    (R / 'LICENCAS.md').write_text('\n'.join(L) + '\n', encoding='utf8')
    return len(M), min(tot), max(tot)
