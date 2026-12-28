"""Terceiro grupo da A04: morto-vivo, tritão, licantropo (e fera), múmia e vampiro."""
from atelier import variar
from racas2 import CIMA, CURTO, LONGO, NUCA, NUCA_L, QUEIXO, PELES, CASTANHO, PRETO, RUIVO

# ------------------------------------------------------------------ morto-vivo: farrapos, costelas à mostra e ectoplasma num olho só
_mv = {
  'cabeca': dict(cima='bccd bcdd 2cdd cdde c3de cdee cd3e cdde', baixo='1122 1122 1222 1222 2222 2333 2333 2333',
    lado='bcddddcc bccd3dcc bccddc33 b2cc3233 ab232344 1b223GH4 1222HIH3 0112xGx3', frente='cddeed3e d3344d33 11244312 1xx33oq3 1xx34op2 22311342 IxIxI233 JIJIJ221',
    costas='bccd b2dd bccd bc3d bbcc a2bc 1bab 0112'),
  'corpo': dict(cima='CDDC CDDC CDDC CDDC', baixo='ABBA ABBA ABBA ABBA',
    frente='CDD23DDC CDE33EDC BDxJJxDC CDJIIJHC BCxJJxDB CDJIIJBC BBx22xCB AghhihgB BgiijhgC BCDCMNCB ACDBNOBC ABCAMNAB',
    costas='CDDCDDDC CDDCDD2C BDDCD23C BCDCC2DC BCCBCCCB BCCACCAB ABBABBBA gghiihgg ghhiihhg BCNNCCCB BCMNCCBA ABAMBBAA', lado='CDDC BCDC BCCB BCAB BCCB ABBA ABAA gghg ghhg BCCB ABCB A1BA'),
  'corpo+': dict(frente='Dd....CD C......C B......D .......C', costas='EDCDDCDE CDDCDDCD BCCBCCDB .CB.CC.C .B...B..'),
  'braco_d': dict(cima='CDDC CDDC CDDC CDDC', baixo='1221 1221 1221 1221', fora='CDDC CDDC BCDB B2CB 2B32 3443 2332 2132 2332 3443 2332 1221', frente='CDDC CDEC BCDB 2C3B 3443 3454 2342 2132 2332 3443 3443 1212',
    dentro='BCCB BCCB BCCB 2B22 2332 2332 1221 2122 1221 2332 1221 1111', costas='BCCB BCCB BCCB B22B 2332 3333 1221 2122 1221 2332 1221 1111'),
  'braco_e': dict(cima='CDDC CDDC CDDC CDDC', baixo='1HH1 1HH1 1HH1 1HH1', fora='CDDC CDDC BCCB CB2B 3223 xIJx xJKx xJKx xIJx xJJx IKKI HIIH', frente='CDDC CDEC BCCB 2B3B 3223 xJKx xJKx xJKx xIJx IKKI JxJx IxIx',
    dentro='BCCB BCCB BCCB 2B22 2112 xHIx xIJx xIJx xHIx xIIx HIIH GHHG', costas='BCCB BCCB BCCB B22B 2112 xHIx xIJx xIJx xHIx xIIx HIIH GHHG'),
  'perna': dict(cima='BCCB BCCB BCCB BCCB', baixo='gggg gggg gggg gggg',
    fora='MNNM NOON MNNM MNNM MNMN 2M32 3443 2332 ghhg hiih ghhg gggg', frente='MNON NOPN MNON MNNM NMN2 23M3 3443 2342 ghih hijh ghhg g2hg',
    dentro='MNNM MNNM MNNM MMNM MMM2 2M22 2332 1221 gggg ghhg gggg gggg', costas='MNNM NONM MNNM MMNM M2NM 2222 2332 1221 gggg ghhg gggg gggg'),
  'perna_e': dict(fora='MNNM NOON MNNM MNNM MNNM MNMN 2MN2 2332 2332 2132 2332 1221', frente='MNON NOPN MNON MNNM MNNM NMN3 M343 3443 2332 2132 3443 2323', dentro='MNNM MNNM MNNM MMNM MNNM MMN2 2M22 1221 1221 1121 1221 1111', costas='MNNM NONM MNNM MMNM MNNM NMM2 2222 1221 1221 2122 1221 1111'),
  'perna+': dict(fora='BCCB BCBB C.B.', frente='CD.. BC.. C...', costas='BCCB CBBC .C.B')}
MORTO = {'m': _mv, 'f': variar(_mv,
  cabeca=dict(lado=LONGO, costas=NUCA_L, frente='cddeeddc d344443d c1244314 cxx33oqc dxx34opd c~31134d d34!!2Jc c234443b'),
  cabeca_f=dict(frente='....de.. ........ ........ d......d c......c d......d c......c ........', lado='........ ........ ........ .cd..... cde...cd bcd....c .cd....d .b.....c', costas='.... .... .c.d .cde .bcd .cde .b.d ..c.'),
  corpo=dict(frente='34444443 CD4334DC CDE33EDC CDhDDhDC BDEhhEDB BCDhhDCB ABxJJxBA ghJIIJhg hixJJxih CDDEEDDC CDEDDECD BCDDDDCB', costas='34444443 CD4334DC CDDCDDDC BCDCCDCB BCCBCCCB BCCACCAB ABBABBBA gghiihgg ghhiihhg CDDCDDDC CDCDDCDC BCDCCDCB'),
  corpo_f=dict(so=True, costas='.cde .cde .bcd .bcd ..cd .bcd ..cd ..b.', frente='DE....ED C......C'),
  braco_d=dict(fora='3443 CDDC B2CB 3443 3443 2332 PQQP OPPO PQQP OPPO 2332 1221', frente='3443 CDEC 2C3B 3443 3454 2332 PQQP OPPO PQQP OPPO 3443 1212', dentro='2332 BCCB 2B22 2332 2332 1221 OPPO NOON OPPO NOON 1221 1111', costas='2332 BCCB B22B 2332 3333 1221 OPPO NOON OPPO NOON 1221 1111'),
  perna=dict(fora='CDDC CDEC CDDC BCDC BCCB BDCB BCCB C2CB 2332 3443 2332 1221', frente='CDDE CDED CDDE BCED BCDD BDCD CBDC 3C2C 3443 3443 2342 1212', dentro='BCCB BCCB BCCB BCCB ABBA ABBA ABBA 2B22 1221 2332 1221 1111', costas='CDDC BCDC CDDC BCDC BCCB BCDB ABCB C2B2 1221 2332 1221 1111'),
  perna_e=dict(fora='CDDC CDEC CDDC BCDC BCCB BDCB BC2B C2J2 2IJ2 2332 2332 1221', frente='CDDE CDED CDDE BCED BCDD BDCD CBDC 3C2C xJJx 3443 2342 2323', dentro='BCCB BCCB BCCB BCCB ABBA ABBA ABBA 2B22 1221 2332 1221 1111', costas='CDDC BCDC CDDC BCDC BCCB BCDB ABCB C2B2 1221 2332 1221 1111'),
  perna_f=dict(so=True, fora='CDDC BCCB B.CB ..B.', frente='CDED CDDC C.CB', costas='CDDC BCCB .CB. .B..'))}

# ------------------------------------------------------------------ tritão: escamas, coral, concha e pérola
_tr = {
  'cabeca': dict(cima='1221 122b 223c 223d 233d 233d 234d 344d', baixo='2333 2333 2333 2333 2334 3444 3444 3444',
    lado='12222333 22333344 23333333 22332333 22323234 1x2x2344 1x2x2334 11222333', frente='234d 3445 1233 1s*3 2s@4 3445 2311 2344', costas='122b 223c 233d 223c 233c 122b 1221 1121'),
  'cabeca+': dict(cima='...b ...c ..bd ..ce ..cd ..de ..ce ...d', frente='...e', lado='........ .f...... eed..... .edcd... eeddc... .ed..... ..d.....', costas='..cd ..de ..cd ..bd ...d ...c'),
  'corpo': dict(cima='2332 2332 2332 2332', baixo='ghhg ghhg ghhg ghhg',
    frente='234Q 34P5 3445 2344 1223 1334 1234 ghij HIKL hijC hijD ghCD', costas='234c 344d 334d 234d 133d 123c 122c ghhi HIIJ hiii hiih ghhh', lado='2332 2332 3223 2332 1221 1221 1111 ghhg HIIH hiih ghhg ghhg'),
  'corpo+': dict(frente='P..PQ..P .P.OP.P. ..PQQP.. ...IJ... ........ ........ ........ ........ ...pq...', costas='...ce... ...de... ...ce... ...de... ...cd... ...de... ...c....'.replace('...c....', '...cd...')),
  'braco': dict(cima='2332 2332 2332 2332', baixo='1221 1221 1221 1221',
    fora='2332 3443 3443 2332 2332 1221 HIIH IJJI HIIH CDDC 2332 1221', frente='2332 3443 3454 3443 2332 1221 HIJH IJKI HIJH CDEC 3443 c3c3', dentro='1221 2332 2332 2332 1221 1111 GHHG HIIH GHHG BCCB 1221 1111', costas='1221 2332 2332 2332 1221 1111 GHHG HIIH GHHG BCCB 1221 1111'),
  'braco+': dict(fora='.... .... .... .... e... ed.. ee.. .e..', costas='.... .... .... .... ...d ..de ...e'),
  'braco_e+': dict(cima='CDDC DEED DEED CDDC', fora='DEFD CDED DCEC C.D.', frente='DEFD CDED CD.. ', costas='CDDC BCDC C.B.'),
  'perna': dict(cima='2332 2332 2332 2332', baixo='1221 1221 1221 1221',
    fora='hiih ghih 2332 2343 3443 2332 1221 2332 1221 HIIH 2332 1221', frente='hiCD hiCE 23DC 34DC 344B 2332 1221 2343 2332 HIJH 3443 c3c3', dentro='CCih CBhg CB21 B221 2332 1221 1111 1221 1221 GHHG 1221 1111', costas='hiih ghhg 2332 2332 2332 1221 1111 1221 1221 GHHG 1221 1111'),
  'perna+': dict(frente='..DE ..CE ..DC ...D ..C.', fora='.... .... .... .... .... e... ed.. ee.. .d..', costas='.... .... .... .... .... ...d ..de ...e')}
TRITAO = {'m': _tr, 'f': variar(_tr,
  cabeca=dict(cima=CIMA, lado='bcddddcc bccdddcd bccddcd3 bccdcc33 bccdcb44 bx2dcb44 bx2ccb43 abbcb233', costas=NUCA_L, frente='cdde dcd4 c344 dx*4 cs@4 c~45 334! 2344'),
  cabeca_f=dict(so=True, cima='.... .de. .ed. .de. .ed. .de. .... ....', frente='D.de EQ.. DP.. c... d... c... d... c...', lado='...de.CD .DE...DE CDEDc..D .fe..cd. feed.dc. .ed..cd. ..d..dc. .....c..', costas='.... .c.d .cde .bcd .cde .bcd .c.d ..cd'),
  corpo=dict(frente='2344 34Q5 IJK5 IKLJ HIJI 1334 1244 ghij HIKL 23CD 344D 2344', costas='234c 344d HIIJ HIIJ GHHI 123c 122c ghhi HIIJ 2333 2343 2332', lado='2332 2332 HIIH HIIH GHHG 1221 1111 ghhg HIIH 2332 2343 2332'),
  corpo_f=dict(so=True, frente='P......P .P.QQ.P. ...IJ... ........ ........ ........ ........ ........ ...pq... E......E DE....ED', costas='.cde .cde .bcd .cde .bcd ..cd ..de ..cd ..c.'),
  braco_e_f=None, braco=dict(fora='2332 3443 PQQP 3443 2332 1221 2332 HIIH OPPO HIIH 2332 1221', frente='2332 3443 PQRP 3454 3443 2332 2332 HJJH PQQP HJJH 3443 c3c3', dentro='1221 2332 OPPO 2332 1221 1111 1221 GHHG NOON GHHG 1221 1111', costas='1221 2332 OPPO 2332 1221 1111 1221 GHHG NOON GHHG 1221 1111'),
  perna=dict(fora='CDDC DEED CDDC 2C3C 3443 2343 2332 2332 1221 CDDC DEED CDDC', frente='CDEE DEFE CDED 3C4D 3454 3443 2343 2332 2332 CDEC DEFD CDED', dentro='BCCB CDDC BCCB 2B22 2332 1221 1221 1221 1111 BCCB CDDC BCCB', costas='CDDC DEED CDDC 2C3C 2332 2332 1221 1221 1111 BCCB CDDC BCCB'),
  perna_f=dict(so=True, fora='DEED CDDC D.C. .... .... .... .... .... .... e..e DEED D.DE', frente='DEFE CDED .D.C .... .... .... .... .... .... .... DEFD D.ED', costas='DEED CDDC .C.D .... .... .... .... .... .... e..e CDDC C.DC'))}

# ------------------------------------------------------------------ licantropo: gola de lobo, camisa rasgada, faixas e prata da lua
_li = {
  'cabeca': dict(cima=CIMA, baixo='bccb bccb bccb c33c c33c 3333 3333 3333', costas='bccd bcdd bccd bcdd bbcd abcc bbcb abab',
    lado='bcddddcc bcdddddc bccddcd3 bcdc3c33 bccc33c4 bbccccd3 abbcccd3 0abbcc33', frente='cdde dcd4 bbc4 3s*4 2334 d344 d331 cd33'),
  'cabeca+': dict(cima='.de. d.ed .e.e ed.e .ee. e.ed .de. de.d', frente='e.de d..e .d.. .... .... c... d... .c..', lado='d.ded.ed .d.ded.. ..d..d.. ........ ........ .....cde ....cdd. .....c..', costas='d.ed .d.e c.d. .c.d d.c. .c.b'),
  'corpo': dict(cima='CDDC CDDC CDDC CDDC', baixo='ghhg ghhg ghhg ghhg',
    frente='CD3443DC CDE34EDC CDD34DmC CCDCDmoC BCnDmnDB BmnDnDCB BnBCCCBA ghiHJihg hijIKjih CDCDDCDC BCDCCDCB AB.BB.BA'.replace('AB.BB.BA', 'AB3BB3BA'), costas='CDDCCDDC CDDDDDDC CDDCDDCB BCDCCDCB BCCCCCCB ABCBBCBA ABBBBBBA ghhiihhg hiijjiih CDCDDCDC BCDCCDCB AB3BBBBA', lado='CDDC BCDC BCCB BCCB BCCB ABBA ABBA ghhg hiih BCCB BCCB ABBA'),
  'corpo+': dict(frente='OPQPPQPO NOPOOPON N.OJKO.N M..IJ..M', costas='OPQQQQPO NOPQQPON NOPOOPON MNOPPONM M.NOON.M ..M.NM..', lado='OPPO NOON M.NM'),
  'braco': dict(cima='CDDC CDDC CDDC CDDC', baixo='2332 2332 2332 2332',
    fora='CDDC CDDC BCDB B3CB 3443 3443 PQQP OPPO PQQP OPPO 3443 2332', frente='CDDC CDEC BCDB 3C4B 3443 3454 PQQP OPPO PQQP OPPO 3443 b3b3', dentro='BCCB BCCB BCCB 2B22 2332 2332 OPPO NOON OPPO NOON 2332 2222', costas='BCCB BCCB BCCB B22B 2332 cccc OPPO NOON OPPO NOON 2332 2222'),
  'braco+': dict(cima='NOPN OPQO OPQO NOPN', fora='OPQO N.PN', frente='OPPO N..N', costas='NOON N.M.'),
  'perna': dict(cima='hiih hiih hiih hiih', baixo='gggg gggg gggg gggg',
    fora='hiih hijh hiih ghhg ghhg ghih OPPO PQQP NOPN hiih ghhg gggg', frente='hijh hjjh hijh ghih gh3h ghhg OPQO PQQP NPON hijh ghih gggg', dentro='ghhg ghhg ghhg gggg gggg gggg NOON OPPO NOON ghhg gggg gggg', costas='hiih hiih ghhg ghhg gggg gggg NOON OPPO NOON ghhg gggg gggg'),
  'perna+': dict(fora='CDDC BCCB B.CB ..B.', frente='CDDC CBDC C.B.', costas='CDDC BCBB .B.B')}
LICANTROPO = {'m': _li, 'f': variar(_li,
  cabeca=dict(baixo=QUEIXO, lado=LONGO, costas=NUCA_L, frente='cdde dcd4 cbb4 dx*4 cs@4 d344 c34! d234'),
  cabeca_f=dict(cima='.... .de. d.ed .ed. d.de .ed. .... ....', frente='..de d... .... c... d... c... d... .c..', lado='....de.. .d....d. d..d..c. .cd...d. d.dc..c. .cd..dc. d.c..cd. .c....c.', costas='.... d.cd .cde d.cd .cde c.bd .b.c c..b'),
  corpo=dict(frente='34444443 C344443C CDh44hDC CDEhhEDC BCDhhDCB BhijjihB ghiijihg ghiHJihg hijIKjih CDCDDCDC BCDCCDCB ABCBBCBA', costas='34444443 CD3443DC CDDDDDDC BCDDDDCB BCCCCCCB ghiijihg ghhiihhg ghhiihhg hiijjiih CDCDDCDC BCDCCDCB ABBBBBBA'),
  corpo_f=dict(so=True, frente='OP....PO NO....ON N..JJ..N ...IK...', costas='OPcdecPO NOcdedON .Ncdec.. ..bcdc.. ..bcdb.. ...cd... ...bc...'.replace('NOcdedON', 'NOcddcON'), lado='OPPO NOON N.N.'),
  perna=dict(fora='CDDC CDDC BCDC B3CB 3443 2332 OPPO PQQP NOPN hiih ghhg gggg', frente='CDDE CDED BDCD 3C4C 3454 3443 OPQO PQQP NPON hijh ghih gggg', dentro='BCCB BCCB BCCB 2B22 2332 1221 NOON OPPO NOON ghhg gggg gggg', costas='CDDC BCDC BCCB C2B2 2332 2332 NOON OPPO NOON ghhg gggg gggg'))}
_fe = {
  'cabeca': dict(cima='bccd bcdd bcdd bcde bcde bccd bccd bccd', baixo='bccb bccb bccb cddc 2EE2 xEEx xDDx CDDC'.replace('2EE2', 'cEEc'), costas='bcde bcde bccd bcde bbcd bccd bbcc abbc',
    lado='bccddccc bcddddcd bccdddcc bbccddcd bccdddcD bbcddcDE abbccxxx aabbccDD', frente='cdcb ddcb bbac bx*c ccbD cDEE DEExx'[:0] or 'ccdc cddd abbc c@*c dcDE cDEE DtxE CDxx', ),
  'cabeca+': dict(cima='.... .... .... .cd. .bc. .... .... ....', frente='bcd. bab. .... .... ..DE ..Ex .DEE .tCD', lado='...bcdc. ...cdab. c.d..... .d.c.... d.dc.... .cd.d..E c.c....D .b.c...t', costas='bc.d .d.e d.cd .cde c.cd .bcd .c.c b.b.'),
  'corpo': dict(cima='bccd bccd bccd bccd', baixo='ghhg ghhg ghhg ghhg',
    frente='ccDEEDcc cDEFFEDc cDEEEEDc cdDEEDdc bcDEEDcb bcdDDdcb abcDDcba ghhiihhg hiijjiih ghiiiihg ghihhihg cghccghc', costas='bcdeedcb bcdeedcb bcddddcb bccddccb bbcddcbb abccccba abbccbba ghhiihhg hiijjiih ghiiiihg ghihhihg cghcchgc', lado='bccb bcdc bccb bccb bcbb abba abba ghhg hiih ghhg ghhg gccg'),
  'corpo+': dict(frente='cdEFFEdc dc.EE.cd c......c', costas='cdeffedc dcdeedcd cd.de.dc .c.cd.c. ...bc... ...c....'.replace('...c....', '...bc...'), lado='cddc dc.d c...'),
  'braco': dict(cima='bccd bccd bccd bccd', baixo='abba abba abba abba', fora='bccb cddc ccdc bcdb cddc bccb PQQP OPPO bccb cddc bccb abba', frente='bcdb cdec cdDc bcdb cdec bcdb PQQP OPPO bcdb cddc bcdb tbtb', dentro='abba bccb bccb abcb bccb abba OPPO NOON abba bccb abba aaaa', costas='bccb cddc bcdc bccb cdcb bcbb OPPO NOON abba bccb abba aaaa'),
  'braco+': dict(cima='cdec dedd ddec cdec', fora='dede cd.c .c.. .... c..d .d.c', frente='ded. c.d. ...c', costas='dedd c.dc .c.. .... d.c. .c.d', baixo='.... .... .... ....'),
  'perna': dict(cima='hiih hiih hiih hiih', baixo='abba abba abba abba', fora='hiih hijh hiih ghhg gchg ccgc cddc bcdc bccb cddc bccb abba', frente='hijh hjjh hijh ghih ghcg cgdc cdec bcdc bcdb cddc cdec tbtb', dentro='ghhg ghhg ghhg gggg gbgg bgbb bccb abcb abba bccb abba aaaa', costas='hiih hiih ghhg ghhg cggg gcbc bccb bcbb abba bccb abba aaaa'),
  'perna+': dict(fora='.... .... .... .... .... .... d.cd .c.. c..c dcdd', costas='.... .... .... .... .... .... c.dc ..c. .c.c cddc', frente='.... .... .... .... .... .... .d.c .... .c.. dcd.')}
FERA = {'m': _fe, 'f': variar(_fe, corpo=dict(frente='CDEFFEDC CDEEEEDC CDEEEEDC BCDEEDCB BCDDDDCB bCDDDDCb abCDDCba ghhiihhg hiijjiih ghiiiihg ghihhihg cghccghc'.replace('CDEFFEDC CDEEEEDC CDEEEEDC BCDEEDCB BCDDDDCB', 'cDEFFEDc cdEEEEdc OPQPPQPO NOPQQPON cNOPPONc')), corpo_f=dict(frente='c.EFFE.c', lado='cd.c c...'),
  braco_f=dict(fora='ded. c.c.', costas='dcd. .c..', frente='d.c.'), cabeca_f=dict(lado='...bcdc. ...cdab. c.d..o.. .d.c.p.. d.dc.... .cd.d..E c.c....D .b.c...t'))}

# ------------------------------------------------------------------ múmia: linho cruzado, colar de ouro e lápis-lazúli
_mu = {
  'cabeca': dict(cima='CDDDDDDC DDDEEDDD CCDDDDCC DEEEEEED CDDDDDDC DDEEEEDD CCDDDDCC DEEEEEED', baixo='BCCB CDDC BCCB CDDC BCCB CDDC CDDC CDDC',
    lado='CDDEEDDC DDDDCCDE BCCBCDEE CDDDEE11 DDECCC01 BBCDDEED CDDEEDDC BCCDDCCB', frente='DEEEEEDD CDDDCCBB EEDDDEED 1*@11@*1 01100110 DEED2CDE CCDD1BCC DDEEEDCC', costas='CDDEEDDC DDDDCCDD BCCBCDDC CDDDDDCC DDCCCDDD BBCDDDCB CDDDCCDC BCCBBCCB'),
  'cabeca+': dict(frente='........ D....... CD...... ........ ........ ......ED .....DDC', lado='........ ......DD ....DDC. ..CD.... CD...... C....... C....... ........', costas='........ ........ .......C ......DC ....DDC. ..DDC... DDC..... C.......'),
  'corpo': dict(cima='CDDC DEED DEED CDDC', baixo='NOON NOON NOON NOON',
    frente='HJKLLKJH INOJJONI JKIOOIKJ DHJNNJHD CDEHHDCB DEDCCDED BBCDDECC HIJqqJIH GHOPPOHG EFEOPEFE DEDNODED EFENONFE'.replace('EFENONFE', 'EFENOEFE'),
    costas='HIJJJJIH INOIIONI CDDEEDDC DECCDDED BCDEDCCB CDDCDEDC BBCDDCCB HIIJJIIH GHHIIHHG DEEDDEED CDDDDDDC DEEDDEED', lado='HIIH INOI CDDC DECD BCCB CDDC ABBA HIIH GHHG DEED CDDC DEED'),
  'braco': dict(cima='CDDC DEED DEED CDDC', baixo='1221 1221 1221 1221',
    fora='CDDC DEED BCDE HIIH HOOH HIIH DECC CDED BCCD HJJH 2332 1221', frente='CDEC DEED BCDE HJJH HOPH HJJH DECC CDED BCCD HKKH 2343 1212', dentro='BCCB CDDC BBCD GHHG GNNG GHHG CDBB BCDC ABBC GIIG 1221 1111', costas='BCCB CDDC BBCD GHHG GNNG GHHG CDBB BCDC ABBC GIIG 1221 1111'),
  'braco_e+': dict(fora='.... .... .... .... .... .... .... D... CD.. .CD. ..C.', costas='.... .... .... .... .... .... .... ..DC ...D ...C'),
  'perna': dict(cima='DEED DEED DEED DEED', baixo='ABBA ABBA ABBA ABBA',
    fora='DEED EFFE DEED CDDC HIIH BCDC DEED CDBC BCDD DECC CDDE BCCB', frente='DEFO EFEO DEFN CDEN HIJI CDED DECC BCDE DDCC CDED DECD BCCB', dentro='OEED OEFE NEED NDDC HIIH BCCB CDBB ABCC CCBB BCDC CDBB ABBA', costas='DEED EFFE DEED CDDC GHHG BCCB CDDC BCBB ABCC CDBB BCDC ABBA'),
  'perna+': dict(frente='..KJ ..OP ..OP ..NO ..IJ', fora='DEFE CDED')}
MUMIA = {'m': _mu, 'f': variar(_mu,
  cabeca=dict(lado=LONGO, costas=NUCA_L, cima=CIMA, frente='cddeeddc JKJOOJKJ c344443c xx*44*xx d2s44s2d c344443c d34!!43d c234432c'),
  cabeca_f=dict(so=True, frente='........ JKLPPLKJ I......I O......O J......J O......O I......I O......O', lado='........ JKJKJKJK I.J.I.IO O.O.O.O. J.J.J.J. O.O.O.O. I.I.I.I. J.J.J.J.', costas='........ JKJKKJKJ I.J.J.I. O.O.O.O. J.J.J.J. O.O.O.O. I.I.I.I. J.J.J.J.'),
  corpo=dict(frente='HJKLLKJH INOJJONI JKIOOIKJ EHJNNJHE DEFHHFED DEFEEFED CDEFFEDC HIJqqJIH GHOPPOHG DEFOPFED DEFNOFED CDENOEDC', costas='HIJJJJIH INOIIONI CDDEEDDC CDEEEEDC CDDEEDDC CDDEEDDC BCDDDDCB HIIJJIIH GHHIIHHG CDEEEEDC CDEDDEDC BCDDDDCB'),
  braco=dict(fora='2332 HIIH HOOH 3443 3443 2332 DEED CDDC HIIH HOOH 3443 2332', frente='2332 HJJH HOPH 3443 3454 3443 DEED CDDC HJJH HOPH 3443 2323', dentro='1221 GHHG GNNG 2332 2332 1221 CDDC BCCB GHHG GNNG 2332 1111', costas='1221 GHHG GNNG 2332 3333 1221 CDDC BCCB GHHG GNNG 2332 1111'), braco_e_f=None,
  perna=dict(fora='CDDC CDED CDDC CDED BCDC CDDC BCDC CDDC BCCB HIIH 2332 1221', frente='DEFO DEFO DEFN DEFN CDEO CDEO CDEN CDEN BCDO HIJJ 3443 2323', dentro='NDDC NDDC NCDC NCDC NCDB NCCB NBCB NBCB ABBA GHHG 1221 1111', costas='CDDC CDDC BCDC CDDC BCDC BCDC BCCB BCCB ABBA GHHG 2332 1111'),
  perna_f=dict(so=True, frente='..KJ ..OP ..OP ..NO ..NO ..IJ'))}

# ------------------------------------------------------------------ vampiro: casaca de seda, colete de sangue e capa forrada
_va = {
  'cabeca': dict(cima=CIMA, baixo=QUEIXO, lado='bcddeddc bccddddc bccdddc3 bbccdc33 abbc3344 1bb23344 12233334 01122233', costas='bcde bcde bcdd bccd bccd bbcc abbc 1ab1', frente='bccd bc3c 3443 2s*4 2N34 3344 3341 23t4'),
  'cabeca+': dict(cima='bcde bcde bcde bcde .cde .cde ..de ...e', frente='...d ...c', lado='.cde.... ..cd....'),
  'corpo': dict(cima='CDDC CDDC CDDC CDDC', baixo='ABBA ABBA ABBA ABBA',
    frente='CDkl CDjl CDNk DEOl CDPo CDOP BCNo BCOP ABNo BCDN BCDD ABCD', costas='CDDD CDDC BCDC BCDC BCCB BCCB ABCB oCCo BCCB BCDC BCDC ABCB', lado='CDDC BCCB BCCB BCCB BCCB ABBA ABBA nBBn BCCB BCCB BCCB ABBA'),
  'corpo+': dict(frente='pD.kk.Dp oC.ll.Co nB.pp.Bn .o.kk.o. .n....n. n......n', costas='pDCDDCDp nCCDDCCn NBCDDCBN NBCCCCBN NBBCCBBN NABCCBAN NABCCBAN NABBBBAN NAABBAAN NAABBAAN NAAAAAAN ONNNNNNO', lado='CDDp BCD. BC.. BB.. AB.. AB.. A... A... A... A... A... N...'),
  'braco': dict(cima='CDDC CDDC CDDC CDDC', baixo='2332 2332 2332 2332',
    fora='CDDC CDDC BCCB BCCB BCCB BCCB ABBA noon NOON klkl 3443 2332', frente='CDDC CDEC BCDB BCDB BCDB BCCB ABCB nopn NOPN lkll 3443 2323', dentro='BCCB BCCB BCCB ABBA ABBA ABBA AAAA mnnm MNNM jkjk 2332 2222', costas='BCCB BCCB BCCB ABBA ABBA ABBA AAAA mnnm MNNM jkjk 2332 2222'),
  'braco+': dict(cima='nppn pCCp pCCp nppn'.replace('pp', 'oo'), fora='nCCn .nn.', frente='nCCn .nn.', costas='mBBm'),
  'perna': dict(cima='ABBA ABBA ABBA ABBA', baixo='GGGG GGGG GGGG GGGG',
    fora='BCCB ABBA BCCB BCCB BCCB ABBA noon GHHG GIIG GHHG GHHG GGGG', frente='BCDB BCCA CDDB BCDB BCCB ABCA noon GIJG GIJG GHIG GHIG GHHG', dentro='ABBA AAAA ABBA ABBA AAAA AAAA mnnm GGGG GHHG GGGG GGGG GGGG', costas='BCCB ABBA BCCB ABBA ABBA AAAA mnnm GHHG GHHG GGGG GGGG GGGG'),
  'perna+': dict(fora='CDDC BCCB BC.. B...', costas='DCCN CBBN BBAN AAAN AAN. .N..')}
VAMPIRO = {'m': _va, 'f': variar(_va,
  cabeca=dict(lado=LONGO, costas=NUCA_L, frente='cddd dcd4 c244 dx*4 cs@4 d344 c34P b3t4'),
  cabeca_f=dict(so=True, cima='.... .de. .ed. .de. .ed. .... .... ....', frente='..de .... c... d... c... d... e... c...', lado='........ .de...d. ..cd..c. .d...cd. ..cd..c. .cde..d. ..cd..e. ...c..c.', costas='.... .c.d .cde .bcd .cde .bcd .cde ..cd'),
  corpo=dict(frente='34NN N444 OP44 OPQB CPQA CDPA BCOA nopq NOPP NPPQ NOPP MOOP', costas='3444 3444 OPPP CDDA CDDA BCCA ABBA nooo NOOP NOPO NOOP MNOO', lado='3443 3443 NOON BCCB BCCB ABBA ABBA noon NOON NOON NOON MNNM'),
  corpo_f=dict(so=True, frente='n......n C......C Bn....nB ........ ........ ........ ........ ...pq... D......D CD....DC', costas='.cde .cde .bcd .cde .bcd ..cd ..de ..bc ..c. CC.. BCC. BBC.', lado='nCCn CB.. .... .... .... .... .... .... CDDC BCCB BCCB BCCB'),
  braco=dict(fora='3443 noon CDDC CDDC BCCB BCCB BCCB BCCB noon klkl 3443 2332', frente='3443 nopn CDEC CDDC BCDB BCDB BCCB BCCB nopn lkll 3443 2323', dentro='2332 mnnm BCCB BCCB ABBA ABBA ABBA ABBA mnnm jkjk 2332 2222', costas='2332 mnnm BCCB BCCB ABBA ABBA ABBA ABBA mnnm jkjk 2332 2222'),
  braco_f=dict(so=True, fora='.... .... .... .... .... .... CDDC BCCB n..n', frente='.... .... .... .... .... .... CDDC BCCB n..n', costas='.... .... .... .... .... .... BCCB ABBA n..n'),
  perna=dict(fora='CDDC CDDC BCDC BCCB BCCB BCDB BCCB BCCB ABCB noon ABBA GGGG', frente='DNPQ DNPP CNOP CNPQ CNOP BMOP BMOP BMNO BMNO nopp ABBA GGGG', dentro='NOON NOON NOON MNNM NOON MNNM MNNM MNNM MMMM mnnm AAAA GGGG', costas='CDDC BCDC CDDC BCDC BCCB BCDB BCCB ABCB ABBA mnnm AAAA GGGG'),
  perna_f=dict(so=True, fora='CDDC CDDC BCCB BCCB ABBA .... .... .... CDDC noon', costas='CDDC CDCC BCCB BCDB ABBA .... .... .... BCCB mnnm', frente='D... D... C... Cn.. B... .... .... .... CD.. n...'))}

DESENHOS = {'morto_vivo': MORTO, 'tritao': TRITAO, 'licantropo': LICANTROPO, 'mumia': MUMIA, 'vampiro': VAMPIRO}
_mo = dict(couro='couro', metal='osso', destaque='ectoplasma', pano2='2a1b1c 452d2c 67473f 8b6656 b08c74 d2b59a')
_tt = dict(couro='mare', metal='concha', destaque='ouro', pano2='perola', pano='coral')
_ll = dict(couro='couro', metal='luar', destaque='sangue', pano2='pelo')
_uu = dict(couro='couro', metal='ouro', destaque='turquesa', pano2='lapis', pelo='0d0a12 1a1620 2b2532 40394a 5e566a 847c90')
_vv = dict(couro='4a4552 7a7480 aaa4aa d0cbca ece8e2 ffffff', metal='0c0a10 18151e 2a2632 423d4c 625c6e 8c8698', destaque='ouro', pano2='sangue', pano='0e0a14 1b1424 2c2038 42314f 5f4a6c 847092')
_pv = '1f2b26 3a4d42 5c7564 839e86 adc2a5 d5e0c6'; DENTE = {'t': 'fbf6de'}
VARIACOES = {
 'morto_vivo': [(dict(_mo, pele=_pv, pelo='15161a 25272c 3a3d40 555854 74756c 98968a', pano='1a2026 2d373f 46535a 667579 8b9a98 b6c0b8'), ('36cba6', '8ff5cf')), (dict(_mo, pele='28291c 47492e 6b6e47 929566 b9ba8a dcdbb4', pelo='2e2119 4a372a 6c5440 8f755b b39a7c d3bf9f', pano='261a16 432f26 654a39 896850 ae8c6e cfb294', destaque='ambar'), ('f5a62b', 'ffd765')),
                (dict(_mo, pele='2c2a30 4d4a50 737074 9a9797 bfbcb6 e0ddd2', pelo='0f0d14 1d1a24 302c38 484250 676070 8c8492', pano='1e1420 36253a 523a56 725676 957a98 bba4bc', destaque='sangue'), ('db4a48', 'f79a86')), (dict(_mo, pele='182a30 2f4a50 4d6e72 739496 9cb8b4 c8dcd4', pelo='5a5c60 7f8284 a4a6a4 c4c5bf dddcd4 f2f0e8', pano='16241c 283c2e 415a46 607c62 86a084 b2c4a8', destaque='fatuo'), ('5fc8f7', 'b2f0ff'))],
 'tritao': [(dict(_tt, pele='0a3038 125460 1d7e85 35a8a2 6fd0b8 b8efd4', pelo='08203c 0f3560 17528a 2478b4 4fa6d6 9ad6f0'), ('123a78', '3a8ae0')), (dict(_tt, pele='0c2050 163a7c 2560a8 418cce 7cb8e6 c0e2f8', pelo='4a1034 881d44 c8384c ee6858 ff9d79 ffd6b4', pano='perola', pano2='concha', metal='perola'), ('b87a14', 'ffd060')),
            (dict(_tt, pele='0f3a28 1c5c3c 2f8656 55b076 90d49a cef0c4', pelo='5a6a78 8498a4 aec2ca d2e0e4 ecf4f4 ffffff', pano='violeta'), ('2a62b8', '6cc4f4')), (dict(_tt, pele='1c1a4c 302e76 4a4ca2 7074c8 a0a4e4 d2d4f8', pelo='0b3547 106b70 21a78e 63dfae bdf8cf f6fff0', pano='ambar'), ('28b088', '90ffd0'))],
 'licantropo': [(dict(_ll, pele=PELES[0], pelo='1d1513 35261f 52392b 745340 987357 c09b78', pano='141c17 243228 384a39 52684c 76895f a3b083'), ('c87a10', 'ffc040')), (dict(_ll, pele=PELES[1], pelo='121216 212228 353740 4f525c 71747c 9a9c9e', pano='20160f 3a291c 59412c 7c5e41 a2825c caae84', pano2='1b1b20 2e2f36 484a52 686a70 8e8f90 b8b7b2'), ('c87a10', 'ffc040')),
                (dict(_ll, pele=PELES[2], pelo='4c3a2c 705844 967a60 b99e82 d8c4a8 f2e6d0', pano='1a1e2a 2c3446 455066 647288 8a98aa b6c0c8', pano2='54432f 7a6448 a08864 c4ae86 e0d0ac f6ecd4'), ('a04c10', 'f0a040')), (dict(_ll, pele=PELES[3], pelo='0e0a0c 1c1617 2f2626 473a38 665552 8c7872', pano='2c1014 4c1c1e 742e2a 9a4a3c c07054 e2a07c', pano2='120e10 211a1b 362c2b 524440 746460 9c8c84'), ('b8a020', 'fff070'))],
 'mumia': [(dict(_uu, pele='1d1512 33251d 4f3a2b 6e533b 8f7152 b39670', pano='linho'), ('efb23a', 'fff5b9')), (dict(_uu, pele='4a2419 713d29 97593b bb7c55 d9a27a f0caa4', pano='4a3320 735236 9c7850 c09c6e dcc094 f2e0bc', pano2='turquesa', destaque='rubi'), ('30c878', 'b8ffd0')),
            (dict(_uu, pele='26201e 403834 5e544c 7e7266 a09482 c4b8a0', pano='4a4a48 706e68 98958a bcb8a8 dad6c4 f4f0e2', pano2='rubi'), ('4cb0f0', 'c8f0ff')), (dict(_uu, pele='160f10 2a1c1a 44302a 624a3e 846a58 aa9078', pano='3c2414 603e24 87603a ad8656 cfae7c eed4a8', pano2='violeta', destaque='ambar'), ('ff8a2a', 'ffe08a'))],
 'vampiro': [(dict(_vv, pele='4a3a4c 7c6878 ab98a2 d0c2c4 e9dfdc fbf5f0', pelo='0a080e 17131d 292230 3f3646 5d5263 83778a'), ('b8101c', 'ff5a50', DENTE)), (dict(_vv, pele='3c4054 666c84 9298ac bcc2ce dce2e6 f6fafa', pelo='5e6070 8a8c9c b2b4c0 d2d4da ebecee ffffff', pano='240810 3f101c 611b2a 87303c ac5054 cc8078', pano2='pano_negro'), ('b8101c', 'ff5a50', DENTE)),
             (dict(_vv, pele='5a4640 8a7064 b49c8a d6c4b0 ece0cc fcf6e8', pelo='2a080e 4c1016 761c20 a03030 c65a4c e6917a', pano='0a1020 141d36 223052 364872 566a96 8494b8', pano2='flor'), ('b8101c', 'ff5a50', DENTE)), (dict(_vv, pele='38323a 5e5660 887e86 b0a6aa d2cac8 eee8e2', pelo='1c100c 341f18 523528 755040 9a745e c0a084', pano='14140f 26261c 3c3c2c 585842 7a7a5e a0a082', destaque='prata'), ('b8101c', 'ff5a50', DENTE))],
}
PELAGEM = [  # fera: pelo, peito, olho
 ('1d1513 35261f 52392b 745340 987357 c09b78', '4a3626 735840 9c7e5e c4a884 e0ccaa f6eada'), ('0e0e12 1c1c22 2e2f38 484a54 6a6c76 92949a', '2c2d34 4a4c54 6c6e76 94969a babab8 dcdad4'),
 ('4c3a2c 705844 967a60 b99e82 d8c4a8 f2e6d0', '6a5a48 948268 bcaa8c dccfb2 f2ead4 ffffff'), ('0a0809 171213 281f20 3e3231 5c4b48 80706a', '301c18 50302a 78503f a0785c c4a082 e4c8a8')]
FERAS = [(dict(_ll, pele='pelo', pelo=p, pano=b, pano2='pano_cru'), ('8a3a08', 'ffc030', DENTE)) for p, b in PELAGEM]
