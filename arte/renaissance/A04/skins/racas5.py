"""Anciãos, reis e especiais da A04. Partem do desenho da própria raça e recebem peças por cima.
Tons extras (só destas skins): `S T U Z` capa ou capuz, `u v w z` pele de animal ou arminho, `Y` pintura de guerra."""
import atelier as AT
from atelier import variar
from racas1 import DRACONIANO, ORC, FADA
from racas2 import HUMANO, ANAO, GNOMO, ELFO, SOMBRIO, GOBLIN, GIGANTE, PELES, CASTANHO, PRETO, LOURO, LONGO, NUCA_L, CIMA
from racas3 import MORTO, TRITAO, LICANTROPO, MUMIA, VAMPIRO
from racas4 import SACI, ANANSI, KITSUNE, VALHALLA, ARBOREO, RUBRO
import racas1, racas2, racas3, racas4

RACAS = {'humano': HUMANO, 'anao': ANAO, 'gnomo': GNOMO, 'elfo': ELFO, 'elfo_sombrio': SOMBRIO, 'goblin': GOBLIN, 'meio_gigante': GIGANTE, 'morto_vivo': MORTO, 'tritao': TRITAO, 'licantropo': LICANTROPO,
         'mumia': MUMIA, 'vampiro': VAMPIRO, 'saci': SACI, 'anansi': ANANSI, 'kitsune': KITSUNE, 'valhalla': VALHALLA, 'arboreo': ARBOREO, 'draconiano': DRACONIANO, 'orc': ORC, 'fada': FADA}
VAR = {k: v for m in (racas1, racas2, racas3, racas4) for k, v in m.VARIACOES.items()}


def tons(letras, rampa): return dict(zip(letras, rampa.split()))
def capa(r): return tons('STUZ', r)
def pelica(r): return tons('uvwz', r)
def troca(F, de, para): return {k: t.translate(str.maketrans(de, para)) if t else t for k, t in F.items()}
def hexa(r): return ' '.join(bytes(c[:3]).hex() for c in AT.rampa(r))


def desbota(r, q, alvo=(168, 164, 158)):
    """Aproxima a rampa de um cinza quente sem mexer na luz."""
    S = []
    for c in AT.rampa(r):
        l = sum(c[:3]) / 3 / 165; S.append(bytes(int(a * (1 - q) + min(255, b * l) * q) for a, b in zip(c[:3], alvo)).hex())
    return ' '.join(S)


def skin(D, mats, olho, extra=None, slim=False, escamas=()):
    e = {**(olho[2] if len(olho) > 2 else {}), **(extra or {})}
    return AT.Skin(mats, (olho[0], olho[1], e), slim, escamas).montar(D)


# ------------------------------------------------------------------ anciãos
GRISALHO, NEVE = '4e4c54 76747a a09ea0 c4c2c0 e2e0da faf8f2', '6a6c78 9698a4 bcbec6 dadce0 f0f0f0 ffffff'
XALE = dict(frente='PQPP OPQP NOPQ .NOP ..NO ...m', costas='PQPP OPQP NOPQ NOPP .NOP .NOO ..NO ...N', lado='OPPO NOPO NOON .NN.')
XALE_F = dict(frente='PPQP OPPO NOP. MN.. .M..', costas='PQPP OPQP NOPQ NOPP NNOP .NOP .MNO ..MN ...M', lado='OPQO NOPO NOON MNNM .MM.')
MANTO = dict(fora='CDDC CDEC CDDC BCDC CDDC BCDC BCCB BCDB BCCB OPPO NOON gggg', frente='CDDE CDED CDDE CCED BCDE CDED BCDD CDED BCDD OPPQ NOOP ghhg',
             dentro='BCCB BCCB BCCB BCCB BCCB ABCB ABBA ABBA ABBA NOON MNNM gggg', costas='CDDC BCDC CDDC CDCC BCDC BCDC BCCB BCDB ABCB NOPO MNOO gggg')
MANTO_P2 = troca(MANTO, 'ABCDEFNOPQM', 'MNOPQRnopqm')
BARBA_L, BARBA_C = '.... .... .... .... .... cdde cded bcde', '.... .... .... .... .... .... .dee ..de'
BARBA_LADO, BARBA_PEITO = '........ ........ ........ ........ ........ ......cd .....cdd ......cd', '.cde .cde ..dd ..cd ...d'
VELHO = 'c344 d334 3ee4 2s*4 3243 dee4 eed! cdde'; VELHA = 'cdde dcd4 3dd4 3s*4 3243 2~44 334! 2434'
#            troca de cara m, de cara f, barba, manto, outros
ANCIOES = {
 'humano': (VELHO, VELHA, False, MANTO), 'anao': ('c344 dc34 3ee3 2s*4 2~35 ccde dee! cdde', VELHA, True, MANTO), 'gnomo': ('c344 dcd3 3ee4 2s*4 2~45 dee5 dff! cdef', VELHA, True, MANTO),
 'elfo': ('cdde dc44 cdd4 2s*4 c243 c443 dde! bcde', VELHA.replace('3dd4 3s*4', 'cdd4 cs*4'), False, MANTO), 'elfo_sombrio': ('cdde dc34 c223 d*@3 c234 cdd2 3dep 1cde', 'cdde dcd4 cdd4 2x*3 c*@4 c234 d34p b323', False, MANTO),
 'goblin': ('233c 2344 1ee3 1s*5 2@s5 3245 xtxt 1ede', 'cdde b344 2ee3 xs*5 2@s5 3245 2xtx 1233', False, MANTO), 'meio_gigante': ('c334 dc33 1ee2 2s*3 1234 cdd4 dee! cdee', 'cddd dcd3 cdd3 2s*3 cs@4 c234 233! 1323', True, None),
 'morto_vivo': (None, None, False, None), 'tritao': ('234d 3445 1ee3 1s*3 2s@4 3245 d3de cdde', 'cdde dcd4 cdd4 2x*4 cs@4 c245 334! 2434', False, None), 'licantropo': ('c3de dcd4 3ee4 2s*4 2234 dde4 eed! cdde', 'cdde dcd4 cdd4 3x*4 cs@4 d243 c34! d234', False, MANTO),
 'saci': ('CDEEEDDC BCDDDDCB AABBBBAA 3ee44ee3 2*@44@*2 23355332 d2xsss2d cdeeeedc', None, False, None), 'anansi': (None, None, False, None), 'kitsune': ('dede cde3 3ee4 N*x4 3s@4 O244 dde! cdee', 'dede cde3 cdd4 cx*4 ds@4 cO24 d34! c344', False, None),
 'valhalla': (None, None, False, None), 'arboreo': (None, None, False, None),
 'draconiano': (None, None, False, None), 'orc': ('2344 2O45 1ee2 1s*1 2O34 2324 2q00 1p23', None, False, MANTO_P2), 'fada': ('dede cd3d 3ee4 2s*4 4s@4 4244 dd42 2dee', 'dede cde3 dee4 cx*4 ds@4 c~24 d34! b344', False, None)}
_barba = dict(frente=BARBA_L, lado=BARBA_LADO)


def anciao(r, s):
    fm, ff, barba, manto = ANCIOES[r]; D = RACAS[r][s]; mats, olho = VAR[r][0]; mats = dict(mats)
    mats['pele'] = desbota(mats['pele'], .16); mats['pelo'] = GRISALHO if s == 'm' else NEVE
    for k in ('pano', 'pano2'):
        if k in mats: mats[k] = desbota(mats[k], .22)
    f = fm if s == 'm' else ff
    if f: D = variar(D, cabeca=dict(frente=f.replace('!', '2') if s == 'm' else f))
    if r not in ('valhalla', 'kitsune', 'fada', 'saci', 'arboreo', 'tritao', 'anansi', 'draconiano'): D = variar(D, corpo_f=dict(so=True, **(XALE if s == 'm' else XALE_F)))
    if manto: D = variar(D, perna=manto, perna_f=None)
    if barba and s == 'm': D = variar(D, cabeca_f=dict(so=True, **_barba), corpo_f=dict(frente='PQcd OPde NOcd .Nbd ..Ncd'.replace('..Ncd', '..Nc').replace('.Nbd', '.Nbd')))
    # detalhes de quem não usa xale
    if r == 'draconiano': mats['pelo'] = 'osso'; mats['pele'] = desbota(VAR[r][0][0]['pele'], .5); D = D if s == 'f' else variar(D, cabeca_f=dict(frente='...2 .... eee. .... ...4 ..45 e.14 fded'))
    if r == 'orc': mats['pano'] = desbota(VAR[r][0][0]['pelo'], .3); mats['pano2'] = VAR[r][0][0]['pano2']; D = variar(D, corpo_f=dict(so=True, **troca(XALE, 'NOPQ', 'BCDE')), cabeca_f={} if s == 'f' else dict(frente='..de ...c eee. .... ...4 .r15 .q.. cdee'.replace('cdee', '.cde')))
    if r == 'anansi': D = variar(D, cabeca=dict(frente=D['cabeca']['frente'].replace('23411432', '2ce11ec2').replace('12333321', '1cdeedc1') if s == 'm' else D['cabeca']['frente']))
    if r == 'arboreo':
        mats['pelo'] = '4c4a30 74704a 9a9868 bcba8c d8d6b0 f0eed4'
        if s == 'm': D = variar(D, cabeca_f=dict(frente='dedefded .de.d.ed c......c 34....43 ........ cd....dc cdeddedc dcdeedcd'), corpo_f=dict(frente='CDceecDC .CdeedC. ..cdec.. ...dd..D ...c..C. ........ ........ ........ .D...... ..C..... ...D.... ....C...'))
    if r == 'valhalla' and s == 'm': D = variar(D, corpo_f=dict(frente='OPdeedPO NOcedcON N.cdec.N ...de... ...cd...'))
    if r == 'morto_vivo': mats['pano'] = '241c2c 3c3046 584862 786682 9a88a2 beb0c4'
    if r in ('kitsune', 'fada', 'tritao') and s == 'm': D = variar(D, corpo_f=dict(frente={'kitsune': '..deed.. ..cedc.. ...dd... ...cd...', 'fada': 'E.deed.E DEceecED .D.dd.D. ...cd... ........ ........ ........ ...pq... ...o....', 'tritao': 'P.deed.P .PcedcP. ..PddP.. ...cd... ........ ........ ........ ........ ........ ...pq...'}[r]))
    if r == 'saci' and s == 'm': D = variar(D, corpo_f=dict(frente='O.deed.O POcedcOP .P.dd.P. ..OcdO.. ...IJ... ........ ........ ........ .....CD. .....DC. .....C..'))
    return skin(D, mats, olho, None, s == 'f', ('pele',) if r == 'draconiano' else ())


# ------------------------------------------------------------------ reis (modelo clássico, com a coroa por cima)
CAPA_P = dict(costas='UUTS UTTS UUTS TUTS UTTS poon', fora='S... S... S... S... S... n...')
def manto(estilo, capa_ate=True):
    if estilo == 'arminho': k = dict(corpo_f=dict(so=True, frente='wzvw zwwz vuop S..q T... S... S... S... S... S... S... n...', costas='wzwz zwuw wzwz STUU STTU STUU STTU STUU STUT STTU STUU STTU', lado='wzwz zwzu vwwv ST.. ST.. SS.. ST.. S... S... S... S... S...'),
                                    braco_f=dict(so=True, cima='wzzw zuwz wzzw zwwz', fora='zwzw wzuz noon', frente='zwzw wuzw noon', costas='wzwz zwuw mnnm'))
    elif estilo == 'nobre': k = dict(corpo_f=dict(so=True, frente='po.. Tpn. S.po T..q S... S... S... S... S... S... S... n...', costas='poop STUZ STUU STTU STUU STTU nTUU STTq STUp STTU STUU STTU', lado='SToo ST.. ST.. ST.. SS.. ST.. S... S... S... S... S... S...'),
                                    braco_f=dict(so=True, cima='nTTn TUUT TUUT nTTn', fora='TUUT noon S..S', frente='TUUT noqn S..S', costas='STTS mnnm S..S'))
    else: k = dict(corpo_f=dict(so=True, frente='wvwu vwu. uv.n .u.o ...q S... S... S...', costas='vwzw wvwz uvwv SuTu STUU STTU ST.U STUU S.TU STU. .TTU S.U.', lado='wvwv vwuw uv.u S... ST.. S... S... S... S... S...'),
                  braco_f=dict(so=True, cima='vwwv wzzw wvzw vwwv', fora='wvzw vwuw .u.v', frente='wzvw uvwu v..u', costas='vwwv uvuw u.u.'))
    if capa_ate: k['perna_f'] = CAPA_P if estilo != 'tribal' else dict(costas='UUTS UTTS .UTS UT.S .T..', fora='S... S... S...')
    return k


ARMINHO, URSO, LOBO = '2a2430 cfc8cc ece8e6 ffffff', '3a2a20 604632 846648 a98a64', '46444c 74727a a09ea4 ccc8c8'
VERMELHA, DOURADA, VERDE_C, ROXA = '4a0f1a 7c1a24 aa2a2e d04a40', '7a4a10 b07a1c d8a834 f4d468', '12382c 1e5a40 2f8056 52a872', '2e1048 501c78 7830a8 a458d4'
ROXO_P, BRANCO_P = '1e0f33 3a1d5c 5b3189 7d4bb3 a479d4 cfaef0', '5c6468 929a9a c2c8c4 e2e6de f6f8f0 ffffff'
REIS = {  # estilo, variação base, materiais trocados, capa, pele de animal, trocas no desenho
 'humano': ('arminho', 0, dict(pele=PELES[1], pelo=LOURO, pano=ROXO_P, pano2=ROXO_P), VERMELHA, ARMINHO, dict(cabeca=dict(frente='cdde dcd4 3bb4 3s*4 3344 bcc4 cd3! bcdd'), braco_e_f=None)),
 'anao': ('arminho', 0, dict(pano='pano_azul', metal='ouro', pano2='pano_azul'), VERMELHA, '4a3020 b8a488 dccdb0 f6ecd6', dict()),
 'gnomo': ('arminho', 0, dict(pelo=NEVE, pano='360d3c 5c1866 8a2a94 b84cc0 dc84e0 f6c4f6'), DOURADA, ARMINHO, dict(cabeca_f=dict(so=True, cima='CDDC CDED DEED DEFE DEED DEED CDED CDDC', frente='CDDE BCDD nopq .... ...5 .ef. def. .def', lado='CDDEDDDC BCCDDCCB nopoonon ........ ........ ........ ......cd .....dcd', costas='CDDE BCCD nopo'))),
 'elfo': ('nobre', 1, dict(pelo='8a7c5c b0a078 d0c4a0 e6dec4 f6f2e2 ffffff', pano=BRANCO_P, pano2='0f2a24 1b4436 2b6347 44865a 73ad74 b2d69c'), VERDE_C, ARMINHO, dict()),
 'elfo_sombrio': ('nobre', 0, dict(destaque='violeta'), ROXA, ARMINHO, dict(cabeca_f=None)),
 'goblin': ('tribal', 0, dict(destaque='ouro', pano2='pano_verm'), DOURADA, URSO, dict()),
 'meio_gigante': ('tribal', 0, dict(), '2c2e34 484c54 686e76 8c949a', URSO, dict(braco_d_f=None, braco_e_f=None)),
 'morto_vivo': ('tribal', 0, dict(pano='1a1426 2e243e 463a58 625476 84749a aa9cbc', destaque='ectoplasma'), '2c2a34 484652 6a6874 908e98', '1e2024 3a3e42 5c6264 82898a', dict()),
 'tritao': ('nobre', 0, dict(pano='0c1a44 162c6c 244898 3c6cc0 6c9cdc a8ccf4', metal='ouro'), DOURADA, ARMINHO, dict(braco_e_f=None)),
 'licantropo': ('tribal', 0, dict(pano='261a16 432f26 654a39 896850 ae8c6e cfb294', destaque='ouro'), '2e2a28 4c4642 6e665e 948a7e', LOBO, dict()),
 'mumia': (None, 0, dict(), VERMELHA, ARMINHO, dict(
    cabeca_f=dict(so=True, cima='OPPP JKKK OPPP JKKK OPPP JKKK OPPP JKKK', frente='OPPP JKLr OO.. JK.. O... J... O... J...', lado='OPPPPPPO JKKKKKKJ OPPPPPPO JKKKKKKJ OPPPPPO. JKKKKKJ. OPPPPPO. JKKKKKJ.', costas='OPPP JKKK OPPP JKKK OPPP JKKK OPPP JKKK'),
    corpo_f=dict(so=True, frente='.OP. .JK. .OP. .JK. .OP. .JJ.', costas='..OP ..JK ..OP ..JK ..OP ..JK ...O ...J'))),
 'vampiro': ('nobre', 0, dict(pano='180a26 2a1242 42205f 60347f 8656a4 b48ccc'), '140a1e 281238 421e58 603080', ARMINHO, dict()),
 'saci': ('tribal', 0, dict(), VERDE_C, '1e4a24 347434 5c9c48 98c86a', dict(corpo=dict(frente='23322332 34433443 34455443 23344332 12233221 13322331 12322321 mnoqqonm nopqqpon CDEEEEDC CDEEEDDC noppppon'))),
 'anansi': ('nobre', 0, dict(), '6c6a7a a2a2b2 d0d2de f8f8ff', ARMINHO, dict(braco_e_f=None)),
 'kitsune': ('nobre', 0, dict(), VERMELHA, ARMINHO, dict()),
 'valhalla': ('arminho', 0, dict(pele=PELES[1]), '14204c 223a7c 3658a8 5c84d0', '6a6c78 bcc2cc e2e8ee ffffff', dict()),
 'arboreo': ('tribal', 0, dict(), '1c4a28 2e7038 52983e 88c454', '7a2a6a b24a92 e080b4 ffc4dc', dict(braco_d_f=None, braco_e_f=None)),
 'orc': ('tribal', 0, dict(destaque='ouro', pano2='1a1418 2c2226 44363a 604e50 827070 a89692'), VERMELHA, '4c4438 7c705c a89a7e d0c4a4', dict(braco_d_f=None, braco_e_f=None)),
 'draconiano': ('nobre', 0, dict(pano2='pano_verm'), DOURADA, ARMINHO, dict()),
 'fada': ('nobre', 0, dict(pano='6a6484 9c98b4 c8c6d8 e6e4ee f8f6fc ffffff', pano2='violeta'), ROXA, ARMINHO, dict()),
}


def rei(r):
    estilo, v, troca_m, cor, pel, muda = REIS[r]; mats, olho = VAR[r][v]; mats = {**mats, **troca_m}; D = RACAS[r]['m']
    if 'destaque' not in troca_m and r not in ('elfo_sombrio', 'meio_gigante', 'anansi', 'arboreo', 'morto_vivo', 'mumia'): mats['destaque'] = 'ouro'
    if estilo:
        k = manto(estilo, r not in ('saci', 'kitsune', 'fada'))
        if r == 'fada': k['corpo_f'].update({f: D['corpo+'][f] for f in ('lado', 'costas')})
        if r == 'kitsune': k['corpo_f']['costas'] = 'poop STUZ STUU STTU STUU SdUd .d.dd.d. dedeeded deeeeeed cdeddedc fcedecdf fcfddfcf'.replace('SdUd', 'STTU'); k['perna_f'] = dict(costas='dedc edcf dcfc cf.f .f..', fora='d... c... f...')
        D = variar(D, **k)
    D = variar(D, **muda)
    return skin(D, mats, olho, {**capa(cor), **pelica(pel)}, False, ('pele',) if r == 'draconiano' else ())


# ------------------------------------------------------------------ especiais
CAPUZ = troca(SOMBRIO['m']['cabeca+'], 'ABCD', 'STUZ'); LENCO = 'Z... U... U... T... T... TUUZ STUU STTU'
MANTELETE = dict(frente='ZU.. TUZU STU. .ST.', costas='UZZU TUUZ TUTU STUU STTU STUU STTU STUT STTS .STT .S.S', lado='TUUT STUT ST.S S...')
TURBANTE = dict(cima='TUUT TUZU UZZU UZUZ UUZZ UZUZ TUZU TUUT', frente='TUZU onoq TUUT', lado='TUUZUZUT nonopono STTUTUTS', costas='TUUZ onon STTU')
COLETE = dict(frente='SUo. STo. STn. SUo. STn. STo. SUo. nno.', costas='TUUU STUU STUp STUq STUp STUU STTU nnoo', lado='STUT STUT STTS STUT STTS STUT STTS nnnn')
COURACA = dict(frente='IJJK HKJI GIJJ pHIJ GpHI GHpI .GHp ....', costas='IJJK HIJI GHIJ GpIJ GHpI GHIp .GHI ..GH', lado='HIIH HIJH GHHG GpHG GHpG .GG.')
OMBRO = dict(cima='HIIH IKJI IJKI HIIH', fora='IJKI HpIH GGHG G..G', frente='IKJI HIpH GHGG', costas='HIIH GpHG GGGG')
CHIFRE = {'cima': '........ w......w z......z ........ ........ ........ ........ ........', 'lado': '....vw.. ...uvwz. ....uv.. ........ ........ ........ ........ ........', 'frente': 'w... z...'}
NOITE = '0c0c14 181822 282834 3c3c4c'
_pele_m = manto('tribal', False)
ESPECIAIS = {}
for r, pano, v in (('elfo', '262e2c 3e4a46 5c6c64 808f84 a8b4a6 ced6c8', 1), ('goblin', '2a120e 4a2016 6e3420 965030 bc7848 e0a878', 0), ('humano', '2a0f10 4c1a1a 742a26 9c4234 c0664c e09c7c', 1)):
    D = variar(RACAS[r]['m'], cabeca_f=dict(so=True, **{**CAPUZ, 'frente': LENCO}), corpo_f=dict(so=True, **MANTELETE), braco_e_f=None, braco_f=None)
    ESPECIAIS[f'espiao_{r}'] = (D, {**VAR[r][v][0], 'pano': pano, 'pano2': '1a1a22 2c2c38 424252 5e5e70 80808e a8a8b0', 'metal': 'aco', 'couro': 'couro'}, VAR[r][v][1], capa(NOITE))
for r, pano in (('anao', '22242c 3a3e48 585e6a 7c848e a4aab0 ccd0d0'), ('goblin', '2a120e 4a2016 6e3420 965030 bc7848 e0a878'), ('tritao', 'coral')):
    D = variar(RACAS[r]['m'], cabeca_f=dict(so=True, **TURBANTE), corpo_f=dict(so=True, **COLETE), braco_e_f=None)
    if r == 'anao': D = variar(D, cabeca_f=dict(frente='TUZU onoq TUUT .... ...5 .def dede cded', lado='TUUZUZUT nonopono STTUTUTS ........ ........ .....cdd ....cdcd ....ccdc'))
    D = variar(D); D['perna_d+'] = dict(D.get('perna_d+', {}), fora='.... .hi. hijh hqph ghhg .gg.', frente='.... .i.. ji.. ph.. hg..')
    ESPECIAIS[f'mercador_{r}'] = (D, {**VAR[r][1 if r == 'anao' else 2 if r == 'tritao' else 0][0], 'pano': pano, 'destaque': 'ouro', **({'pelo': PRETO} if r == 'anao' else {})}, VAR[r][0][1], capa(ROXA))
for r, v, f, pel in (('licantropo', 2, 'cdde dcd4 YbY4 Ys*4 2YY4 d344 d3Y1 cdY3', URSO), ('meio_gigante', 2, 'cddd dc33 YbY2 Ys*3 2YY4 b234 cdY1 bcYd', LOBO), ('orc', 0, '2Y44 2Y45 1Y12 Ys*1 2YY4 2324 2qY0 1pY3', '4c4438 7c705c a89a7e d0c4a4')):
    D = variar(RACAS[r]['m'], cabeca=dict(frente=f), corpo=dict(frente='23Y22Y32 34Y44Y43 345Y4Y43 23Y3Y342 122Y12Y1 13322331 12322321 ghiHIihg hijIKjih ' + ' '.join(RACAS[r]['m']['corpo']['frente'].split()[9:]), costas=ORC['m']['corpo']['costas'].split()[0] + ' ' + ' '.join(ORC['m']['corpo']['costas'].split()[1:9]) + ' ' + ' '.join(RACAS[r]['m']['corpo']['costas'].split()[9:]),
               lado='1221 2332 2332 1221 1221 1221 1111 ghhg hiih ' + ' '.join(RACAS[r]['m']['corpo']['lado'].split()[9:])), braco=dict(ORC['m']['braco'], fora='2332 3Y43 34Y3 3Y43 2332 1221 ghhg hiih GHHG hiih 2332 1221'), braco_e_f=None, braco_d_f=None,
               corpo_f=dict(**{**_pele_m['corpo_f'], 'frente': 'wzvw vwwu uvh. .uih ...q', 'costas': 'vwzw wvwz uvwv .uvw ..uv ..u.', 'lado': 'wvwv vwuw uv.u .u..'}), braco_f=_pele_m['braco_f'])
    ESPECIAIS[f'barbaro_{r}'] = (D, {**VAR[r][v][0], 'destaque': 'osso'}, VAR[r][v][1], {**pelica(pel), 'Y': 'b0242c'})
for r in ('morto_vivo', 'orc'):
    D = variar(RACAS[r]['m'], cabeca_f=dict(so=True, **CHIFRE), corpo_f=dict(so=True, **COURACA), braco_f=OMBRO, braco_d_f=None, braco_e_f=None)
    ESPECIAIS[f'chefe_{r}'] = (D, {**VAR[r][2 if r == 'morto_vivo' else 0][0], 'metal': '121016 211e28 353140 504a5c 736c80 a29aac', 'destaque': 'sangue', 'pano2': '240a10 40121a 641c24 8c2c30 b04a48 d48078'}, ('ff2a20', 'ff9a70', dict(VAR[r][0][1][2]) if r == 'orc' else {}), pelica('5c5038 94866a c8bc98 f2ead0'))
ELMO = dict(cima='IJrq JKrq JKrq JKrq JKrq JKrq JKrq IJrq', frente='IJKr IJJq nopq HI.. H... ....', lado='IJKKKKJI IJJJJJJI nnoooonn HIIJJIIH HIIJJ..H GHHI....', costas='IJKr IJJq noop HIIJ HIIJ GHHI')
D = variar(HUMANO['m'], cabeca_f=dict(so=True, **ELMO), corpo=dict(frente='IJDD IDDE HDEo HDoq HDop HDEo HDDo ghij hijp BCDD BCDE nnoo'), corpo_f=dict(so=True, frente='KJ.. J...', costas='IJJK HSTU HSTU HSTU .STU .STT .STU .STU .STT .STU .STU .nno', lado='IJKI HIIH GHHG'),
           braco=dict(fora='CDDC DEED CDDC HIIH IJJI HIIH IJJI HIIH IJJI HIIH 3443 2332', frente='CDDC DEED CDEC HIIH IJKI HIIH IJKI HIJH IJKI HIIH 3443 2323', dentro='BCCB CDDC BCCB GHHG HIIH GHHG HIIH GHHG HIIH GHHG 2332 2222', costas='BCCB CDDC BCCB GHHG HIIH GHHG HIIH GHHG HIIH GHHG 2332 2222'),
           braco_e_f=None, braco_f=dict(cima='IJJI JKKJ JKKJ IJJI', fora='JKKJ IJJI noon H..H', frente='JKKJ IJJI nopn H..H', costas='IJJI HIIH mnnm'))
ESPECIAIS['capitao_guarda'] = (D, dict(pele=PELES[2], pelo=CASTANHO, pano='pano_verm', couro='couro', metal='aco', destaque='ouro', pano2='1c1e2a 30344a 484e68 666e8a 8c94aa b8bece'), ('2a7a48', '7ad08c'), {**capa(VERMELHA)})


def especial(n): return skin(*ESPECIAIS[n])

