"""python testes.py: confere importação, versões, cores, conflitos e pacote numa pasta temporária."""
import json, sys, tempfile, unittest, zipfile
from pathlib import Path
import numpy as np
import oficina as O


class Oficina(unittest.TestCase):
    def setUp(s):
        s.tmp = tempfile.TemporaryDirectory(); O.OFICINA = Path(s.tmp.name)
    def tearDown(s): s.tmp.cleanup()

    def test_ida_e_volta_de_toda_a_a02(s):
        """O .bbmodel de cada item da A02 importado precisa desenhar a mesma malha do modelo publicado."""
        n = 0
        for id in O._so_a02():
            j, t = O.ler(O.A02 / 'models' / f'{id}.json'), O.rgba(O.A02 / 'textures' / f'{id}.png')
            k, u, _ = O.de_bbmodel((O.A02 / 'sources' / f'{id}.bbmodel').read_bytes())
            a, b = np.array(O._malha(O.quads(j, t))), np.array(O._malha(O.quads(k, u)))
            s.assertEqual(a.shape, b.shape, id); s.assertLess(np.abs(a - b).max(), .02, id); s.assertTrue((t == u).all(), id); n += 1
        s.assertGreater(n, 25)

    def test_versoes_nao_se_sobrescrevem(s):
        O.copiar('humano_espada_legado'); a = (O.OFICINA / 'humano_espada_legado/v1/textura.png').read_bytes()
        _, v = O.recolorir('humano_espada_legado', 1, {O.rampas()['ouro'][3]: 'ff0000'}, 'teste'); s.assertEqual(v, 2)
        s.assertEqual(a, (O.OFICINA / 'humano_espada_legado/v1/textura.png').read_bytes())
        with s.assertRaises(O.Erro): O.copiar('humano_espada_legado')
        d = O.comparar(('oficina', 'humano_espada_legado', 1), ('oficina', 'humano_espada_legado', 2))['diferencas']
        s.assertEqual((d['cubos_so_a'], d['cubos_so_b'], d['cores_so_b']), (0, 0, ['ff0000']))

    def test_volta_do_blockbench(s):
        O.copiar('anao_machado_quebra_rocha'); p = O.editar('anao_machado_quebra_rocha', 1)
        with s.assertRaises(O.Erro): O.trazer('anao_machado_quebra_rocha')  # sem edição, sem versão nova
        d = json.loads(p.read_text(encoding='utf8')); d['elements'][0]['to'][1] += 1; p.write_text(json.dumps(d), encoding='utf8')
        s.assertEqual(O.trazer('anao_machado_quebra_rocha', 'cabo maior')[1], 2)

    def test_grupo_girado_duas_texturas_e_uv_girado(s):
        import base64
        def tx(cor, w): a = np.zeros((16, w, 4), np.uint8); a[:] = cor; return 'data:image/png;base64,' + base64.b64encode(O.png(a)).decode()
        f = lambda t, g=0: {k: {'uv': [0, 0, 4, 4], 'texture': t, 'rotation': g} for k in ('north', 'south', 'east', 'west', 'up', 'down')}
        d = {'meta': {}, 'name': 'x', 'resolution': {'width': 16, 'height': 16}, 'textures': [{'uuid': 'a', 'source': tx((255, 0, 0, 255), 16)}, {'uuid': 'b', 'source': tx((0, 255, 0, 255), 32)}],
             'elements': [{'uuid': '1', 'name': 'um', 'from': [8, 0, 7], 'to': [10, 8, 9], 'faces': f(0)}, {'uuid': '2', 'name': 'dois', 'from': [8, 8, 7], 'to': [10, 12, 9], 'origin': [8, 8, 8], 'faces': f(1, 90)}],
             'outliner': ['1', {'uuid': 'g', 'origin': [8, 8, 8], 'rotation': [0, 0, 90], 'children': ['2']}]}
        j, t, _ = O.de_bbmodel(json.dumps(d).encode()); e = j['elements'][1]; c = [(a + b) / 2 for a, b in zip(e['from'], e['to'])]
        np.testing.assert_allclose(c, [6, 9, 8], atol=1e-3); s.assertEqual(e['rotation']['angle'], 90)  # (9,10) girado 90° em torno de (8,8)
        u = e['faces']['north']['uv']; T = t.shape[0]; s.assertEqual(tuple(t[int((u[1] + .1) * T / 16), int((u[0] + .1) * T / 16)]), (0, 255, 0, 255))

    def test_recusas_com_mensagem(s):
        for b in (b'nada', b'{}', json.dumps({'meta': {}, 'elements': [{'type': 'mesh', 'name': 'm'}], 'textures': []}).encode()):
            with s.assertRaises(O.Erro): O.de_bbmodel(b)
        for id in ('../fora', 'A', 'com espaço', ''):
            with s.assertRaises(O.Erro): O._pasta(id)

    def test_pacote_e_conflitos(s):
        O.copiar('elfo_espada_folha_prata'); r = O.empacotar('teste', [['elfo_espada_folha_prata', 1]]); s.assertEqual(r['conflitos'], [])
        with zipfile.ZipFile(r['arquivo']) as z: s.assertEqual(len(z.namelist()), 6)
        p = O.OFICINA / 'outro.zip'
        with zipfile.ZipFile(p, 'w') as z: z.writestr('assets/reinos_oficina/items/elfo_espada_folha_prata.json', '{}')
        s.assertEqual(len(O.conflitos({'um': Path(r['arquivo']), 'dois': p})['conflitos']), 1)


if __name__ == '__main__': unittest.main()
