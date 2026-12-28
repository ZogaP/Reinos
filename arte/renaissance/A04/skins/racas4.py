"""Quarto grupo da A04: saci, anansi, kitsune, valhalla e arbóreo. Antes, cada uma repetia a mesma skin em todas as variações."""
from atelier import variar
from racas2 import CIMA, CURTO, LONGO, NUCA, NUCA_L, QUEIXO, PELES, CASTANHO, PRETO, LOURO, RUIVO

# ------------------------------------------------------------------ saci: gorro caído, cachimbo aceso, bambu e uma perna só
_sa = {
  'cabeca': dict(cima='CDDC CDDC CDDC CDDC CDDC CDDC CDDC CDDC'.replace('CDDC', 'CDED'), baixo=QUEIXO, lado='BCCDDDDC BCCDDCCB AABBBBBB bbcc3233 abc32344 1b223344 12223344 01122233',
    costas='BCDD BCCD AABB bbcc abbc 1ab1 1222 0112', frente='CDEE BCDD ABBB 3*@4 2344 3445 2s1s'[:0] or 'CDEEEDDC BCDDDDCB AABBBBAA 3*@44@*3 23444432 23355332 12xsssx2 12333321'),
  'cabeca+': dict(cima='BCCDDCCB CDDEEDDC CDEFFEDC CDEFEDDC CDEEEDDC CDDEDDCC BCDDDCCB BCCDCCBB', frente='CDEEEDDC CDDEDDCB BBCCCCBB ........ ........ .......q ......GI .......H', lado='CDEEDDDC BCDDDDCC BBCCCCBB ........ ........ ........ ........ ........',
    costas='CDEEEDDC CDDEEDCC BCCDDCCB .CDDC... .BCDC... ..CDB... ..EF.... ..DE....'),
  'corpo': dict(cima='2332 2332 2332 2332', baixo='BCCB BCCB BCCB BCCB',
    frente='23322332 34433443 34455443 23344332 12233221 13322331 12322321 MNOPPONM NOPQQPON BCDEEDCB CDEEDDCB BCDDDDCB', costas='23322332 34411443 34311343 23311332 12311321 12211221 12211221 MNOOOONM NOPPPPON BCDDDDCB CDDDDCCB BCCCCCBB', lado='1221 2332 2332 1221 1221 1221 1111 MNNM NOON BCCB CDDC BCCB'),
  'corpo+': dict(frente='O......O PO....OP .P.OP.P. ..OPQO.. ...IJ... ........ ........ ........ .....CD. .....DC. .....C..', costas='P......P OP....PO .OP..PO. ..OPPO..'),
  'braco': dict(cima='2332 2332 2332 2332', baixo='1221 1xx1 1xx1 1221',
    fora='2332 3443 3443 2332 NOPN MNOM 2332 1221 2332 OPPO 3443 2332', frente='2332 3443 3454 3443 NOPO MNON 2332 1221 2332 OPQO 3x43 2332', dentro='1221 2332 2332 2332 MNNM MMNM 1221 1111 1221 NOON 2x32 1221', costas='1221 2332 2332 2332 MNNM MMNM 1221 1111 1221 NOON 2332 1221'),
  'perna_d': dict(cima='BCCB BCCB BCCB BCCB', baixo='1221 1221 1221 1221',
    fora='CDDC CDED CDDC BDCB 3BC3 3443 2332 2332 1221 OPPO 3443 2332', frente='CDED CDEE CDED BDCD 3C4B 3454 3443 2332 2332 OPQO 3443 4343', dentro='BCCB CDDC BCCB BCCB 2BB2 2332 1221 1221 1111 NOON 2332 1221', costas='BCCB CDDC CDCC BCCB 2BC2 2332 2332 1221 1221 NOON 2332 1221'),
  'perna_d+': dict(fora='CDDC CDDC CDDC B.CB ..B.', frente='CDDC CDED CDDC C.CB .B..', costas='CDDC CDDC BCCB .CB. .B..')}
SACI = {'m': _sa, 'f': variar(_sa,
  cabeca=dict(lado='BCCDDDDC BCCDDCCB AABBBBBB bccdcc33 bccdcb44 bccdcb44 bbcccb43 abbcb233', costas='BCDD BCCD AABB bccd bccd bbcd bbcd abcc', frente='CDEEEDDC BCDDDDCB AABBBBAA cx*44*xc c*@44@*c c~4554~c 234ss432 2344!432'.replace('2344!432', '23!!!!32').replace('234ss432 23!!!!32', '334ss433 234!!432')),
  cabeca_f=dict(frente='CDEEEDDC CDDEDDCB BBCCCCBB d......d c......c d......d o......o c......c', lado='CDEEDDDC BCDDDDCC BBCCCCBB .cd..... cde..d.. bcd..c.. .cd..... ..c.....'),
  corpo=dict(frente='34444443 C344443C CDE44EDC BCDEEDCB ABCDDCBA 23344332 12344321 MNOPPONM NOPQQPON BCDEEDCB CDEEDDCB BCDDDDCB', costas='34444443 C344443C CDDDDDDC BCCDDCCB ABBCCBBA 12333321 12211221 MNOOOONM NOPPPPON BCDDDDCB CDDDDCCB BCCCCCBB', lado='2332 2332 CDDC BCCB ABBA 1221 1111 MNNM NOON BCCB CDDC BCCB'),
  corpo_f=dict(frente='O......O PO....OP .P....P. ..OPQO.. ...pq... ...IJ... ........ ........ .....CD. .....DC. .....C..'),
  perna_d=dict(fora='CDDC CDED CDDC CDED BDCB CDDC B2CB 2332 1221 OPPO 3443 2332', frente='CDED CDEE CDED CDEE BDCD CDED 3C4B 3443 2332 OPQO 3443 4343', dentro='BCCB CDDC BCCB BCCB BCCB ABBA 2B22 1221 1111 NOON 2332 1221', costas='BCCB CDDC CDCC CDDC BCCB BCDB B22B 2332 1221 NOON 2332 1221'),
  perna_d_f=dict(so=True, fora='CDDC CDDC BCCB CDDC CDDC C.DC ..C.', frente='CDED CDDE BCCB CDDC CDED CD.C .C..', costas='CDDC CDDC BCCB CDDC BCCB .CB. .B..'))}

# ------------------------------------------------------------------ anansi: manto kente, dreads com ouro, teia de seda e quitina
_aa = {
  'cabeca': dict(cima='bcbdbcbd cbdbdbdb bcbdbdbc dbdcbdbd bdbdcdbc cbdbdbdb bcbdbcbd dbcbdbdb', baixo=QUEIXO, lado='bdbcbdcc cbdbcbdc bcbdbc33 bdbcb233 cb2b2344 b2b23344 12223344 01122233', costas='bdbccbdb cbdbbdbc bcbddbcb bdbccbdb cbdbbdbc bcbccbcb b1b11b1b 11222211',
    frente='cbdcbdcb dcq44qcd 3b4qq4b3 3s*44*s3 23444432 23355332 23411432 12333321'),
  'cabeca+': dict(cima='d.c.d.c. .d.c.d.d d.d.c.d. .c.d.d.c d.d.d.d. .d.e.d.e d.e.d.e. .e.d.e.d', frente='d.e.e.d.', lado='c.d.d.e. d.c.d.d. c.d.c... d.c.d... E.d.c... c.E..... d.c..... c.......', costas='d.c.d.c. c.d.c.d. d.c.d.c. c.d.c.d. d.E.d.E. E.d.E.d. c.c.d.c. ..c...c.'),
  'corpo': dict(cima='CDDC CDDC MNNM MNNM', baixo='MNNM MNNM MNNM MNNM',
    frente='DEMN2332 EDNO3443 MNDE3443 NODEE332 DEMNDE21 EDNOEDN1 MNDEMNDE GHIJJIHG HIopqIIH DEMNDEMN EDNOEDNO MNDEMNDE'.replace('HIopqIIH', 'HIIpqIIH'),
    costas='2332DEMN 3443EDNO 3443MNDE 23DENODE 1DEMNDEM 1EDNOEDN MNDEMNDE GHIIIIHG HIIJJIIH DEMNDEMN EDNOEDNO MNDEMNDE', lado='DEMN EDNO MNDE NOED DEMN EDNO MNDE GHHG HIIH DEMN EDNO MNDE'),
  'corpo+': dict(costas='J..II..J .J.II.J. ..JIIJ.. IIIqpIII ..JIIJ.. .J.II.J. J..II..J ...II...', frente='CEDC.... .CEDC... ..CEDC.. ...CEDC. ....CEDC .....CED ......CE .......C'),
  'braco': dict(cima='2332 2332 2332 2332', baixo='ghhg ghhg ghhg ghhg',
    fora='2332 3443 3443 DEED CDDC 3443 2332 ghhg hijh hiih ijji ghhg', frente='2332 3443 3454 DEFE CDED 3443 2332 ghhg hijh hikh ijki hghg', dentro='1221 2332 2332 CDDC BCCB 2332 1221 gggg ghhg ghhg hiih gggg', costas='1221 2332 2332 CDDC BCCB 2332 1221 gggg ghhg ghhg hiih gggg'),
  'braco_e+': dict(cima='DEMN EDNO MNDE NOED', fora='DEMN EDNO MNDE NOED D.MN .D..', frente='DEMN EDNO MNDE N.ED .O..', costas='DEMN EDNO MNDE NO.D ..M.'),
  'perna': dict(cima='MNNM MNNM MNNM MNNM', baixo='gggg gggg gggg gggg',
    fora='DEMN EDNO MNDE NOED MNNM CDDC 2332 ghhg hiih ghih hijh ghhg', frente='DEMN EDNO MNDE NOED MNNM CDEC 3443 ghih hijh gijh hikh hghg', dentro='MNNM MNNM MNNM MNNM MMMM BCCB 1221 gggg ghhg gggg ghhg gggg', costas='DEMN EDNO MNDE NOED MNNM BCCB 2332 gggg ghhg gghg ghhg gggg'),
  'perna+': dict(fora='DEMN EDNO MNDE CDDC .C.C', frente='DEMN EDNO MNDE CDEC C.C.', costas='DEMN EDNO MNDE CDDC C.C.')}
ANANSI = {'m': _aa, 'f': variar(_aa,
  cabeca=dict(cima='MNDEMNDE NODENODE DEMNDEMN EDNOEDNO MNDEMNDE NODENODE DEMNDEMN EDNOEDNO', lado='DEMNDEMN EDNOEDNO MNDEMNDE bdbcb233 cbdb2344 bcb23344 b2223344 11122233', frente='DEMNDEMN EDNOEDNO CDDqqDDC cx*44*xc 3s@44@s3 3~4554~3 334!!433 23444432', costas='DEMNDEMN EDNOEDNO MNDEMNDE bdbccbdb cbdbbdbc bcbccbcb b1b11b1b 11222211'),
  cabeca_f=dict(so=True, cima='MNDEMNDE NODENODE DEMNDEMN EDNOEDNO MNDEMNDE NODENODE DEMNDEMN EDNOEDNO', frente='DEMNDEMN EDNOEDNO BCDqqDCB', lado='DEMNDEMN EDNOEDNO BCDDDDCB E....... D....J.. .....J.. ........ ........', costas='DEMNDEMN EDNOEDNO BCDDDDCB .EDNOED. .DEMNDE. ..EDNO.. ........ ........'),
  corpo=dict(frente='34444443 D344443E MNDEEDNM NODEEDON BCDDDDCB MNEDDENM NODEEDON GHIJJIHG HIIpqIIH DEMNDEMN EDNOEDNO MNDEMNDE', costas='34444443 34444443 MNDEEDNM NODEEDON BCDDDDCB MNEDDENM NODEEDON GHIIIIHG HIIJJIIH DEMNDEMN EDNOEDNO MNDEMNDE', lado='3443 3443 MNDE NOED BCCB MNDE NOED GHHG HIIH DEMN EDNO MNDE'),
  corpo_f=dict(frente='I......I JI....IJ ..I..I.. ...JJ... ...pq...'),
  braco_e_f=None, braco=dict(fora='2332 3443 CDDC DEED 3443 3443 2332 CDDC DEED ghhg ijji ghhg', frente='2332 3443 CDEC DEFE 3454 3443 2332 CDEC DEFE ghih ijki hghg', dentro='1221 2332 BCCB CDDC 2332 2332 1221 BCCB CDDC gggg hiih gggg', costas='1221 2332 BCCB CDDC 2332 2332 1221 BCCB CDDC gggg hiih gggg'),
  braco_f=dict(cima='IJJI J..J J..J IJJI', fora='JIIJ .JJ. J..J', frente='JIIJ .JJ. ', costas='JIIJ .JJ.'),
  perna=dict(fora='DEMN EDNO MNDE NOED DEMN EDNO MNDE BCDC ghhg ghih hijh ghhg', frente='DEMN EDNO MNDE NOED DEMN EDNO MNDE CDEC ghih gijh hikh hghg', costas='DEMN EDNO MNDE NOED DEMN EDNO MNDE BCCB ghhg gghg ghhg gggg'),
  perna_f=dict(fora='DEMN EDNO MNDE NOED DEMN CDDC .C.C', frente='DEMN EDNO MNDE NOED DEMN CDEC C.C.', costas='DEMN EDNO MNDE NOED DEMN CDDC C.C.'))}

# ------------------------------------------------------------------ kitsune: quimono branco e laca, orelhas, máscara e caudas
_ki = {
  'cabeca': dict(cima=CIMA, baixo=QUEIXO, lado=CURTO, costas=NUCA_L, frente='dede cde3 3d44 N*x4 3s@4 O444 3342 2344'),
  'cabeca+': dict(cima='.... .... .... NOb. dec. dee. .ff. ....', frente='fb.. e... .... .... .... .... .... ....', lado='....bfe. ....bed. ..CDDEN. ..DxENE. ..DEEDE. ...CDN.. .d...... ..c.....', costas='.... .d.e d.de .cde .cd. ..cd ..de ...e'),
  'corpo': dict(cima='DEED DEED DEED DEED', baixo='NOON NOON NOON NOON',
    frente='EFO44OFE EEFOOFEE DEEFOEED DEEOFEED CDEFEEDC CDDEEDDC BCDDDDCB MNOOOONM mnopponm NOPQQPON NOPOPOON MNOPONNM', costas='DEEEEEED DEEEEEED DEEDDEED CDEDDEDC CDDDDDDC CDDCCDDC BCCCCCCB MNNNNNNM mnoooonm NOPPPPON NOPOOPON MNOOOONM', lado='DEED DEED CDDC CDDC CDDC BCCB BCCB MNNM mnnm NOON NOON MNNM'),
  'corpo+': dict(costas='........ ........ ........ ........ ........ ........ .d.dd.d. dedeeded deeeeede cdeddedc fcedecdf .f.ff.f.'.replace('deeeeede', 'deeeeeed'), frente='........ ........ ........ ........ ........ ........ ........ ........ ........ ......OP ......PO ......O.'),
  'braco': dict(cima='DEED EFFE EFFE DEED', baixo='2332 2332 2332 2332',
    fora='DEED EFFE DEED DEED CDDC DEED DEED CDDC NOON OPPO 3443 2332', frente='DEED EFFE DEFD DEED CDED DEED DEFD CDDC NOPN OPPO 3443 2323', dentro='CDDC DEED CDDC CDDC BCCB CDDC CDDC BCCB MNNM NOON 2332 2222', costas='CDDC DEED CDDC CDDC BCCB CDDC CDDC BCCB MNNM NOON 2332 2222'),
  'braco+': dict(fora='.... .... .... .... .... DEED DEED DEED NOON OPPO', frente='.... .... .... .... .... DEED DEFD CDDC NOPN O..O', costas='.... .... .... .... .... CDDC DEED CDDC NOON OPPO', dentro='.... .... .... .... .... .... CDDC BCCB MNNM O..O'),
  'perna': dict(cima='NOON NOON NOON NOON', baixo='ghhg ghhg ghhg ghhg',
    fora='NOON NOPN NOON NOPN MOON NOON NONN MNNM MMNM DEED EFFE ghhg', frente='NOPO NPOP NOPO NPOO NOPO NOOP MOPO MNOO MNNO DEOD EFOF hNOh', dentro='MNNM MNNM MNNM MNNM MNNM MNNM MMNM MMMM MMMM CDDC DEED gggg', costas='NOON NONO NOON NONO MOON NONN MNNM MNNM MMNM CDDC DEED ghhg'),
  'perna+': dict(fora='.... .... .... .... NOON NOON NOPN MNNM N.NM', frente='.... .... .... .... NOPO NPOP NOPO MNON N.NM', costas='.... .... .... .... NOON NONO NOON MNNM M.NM')}
KITSUNE = {'m': _ki, 'f': variar(_ki,
  cabeca=dict(lado=LONGO, frente='dede cde3 c344 cx*4 ds@4 cO44 d34! c344'),
  cabeca_f=dict(frente='fb.. e... .... d... c... d... e... c...', lado='....bfe. ....bed. .de...d. .cde..c. .dcd..d. .cde..c. .dcd..e. ..cd..c.', costas='.... .d.e d.de .cde .bNO .cON .cde ..cd'),
  corpo=dict(frente='EFO44OFE EEFOOFEE DEEFOEED DEEOFEED CDEFEEDC MNOPPONM NOPQQPON NOoppoON MNOPPONM NOPOPOON NOPPOPON MNOPONNM'),
  corpo_f=dict(so=True, costas='.cdeedc. .bcdedc. ..cdec.. ..bdcb.. ..PNNP.. .PONNOP. .ON..NO. dedeeded deeeeeed cdeddedc fcedecdf .f.ff.f.', frente='........ ........ ........ ........ ........ ........ ........ ...oo... ...po... ...o....'),
  perna=dict(frente='NOPO NPOP NOPO NPOO NOPO NOOP MOPO MNOO mnoo DEOD EFOF hNOh', fora='NOON NOPN NOON NOPN MOON NOON NONN MNNM mnnm DEED EFFE ghhg'),
  perna_f=dict(fora='NOON NOPN NOON NOPN MOON NOON NONN MNNM mnnm', frente='NOPO NPOP NOPO NPOO NOPO NOOP MOPO MNOO mn.o', costas='NOON NONO NOON NONO MOON NONN MNNM MNNM mnnm'))}

# ------------------------------------------------------------------ valhalla: elmo alado, malha, runas de ouro e capa azul com pele
_vh = {
  'cabeca': dict(cima=' '.join(['HIIJJIIH'] * 8), baixo='bccb bccb bccb cddc cddc cddc cddc cddc', lado='HIIJJJIH HIJJJIIH mnnnnnnm bccd3233 bccd3344 bcdd34cd bbcddddd abbccccd', costas='HIJJJJIH HIIJJIIH mnnnnnnm bccddccb bcddddcb bccddccb bbccccbb abbccbba',
    frente='IJKoo JIH'.replace(' ', '') + ' HIJppJIH mnopponm 3s*HH*s3 234HH432 cde55edc dee11eed cdeeeedc'),
  'cabeca+': dict(cima='...op... ...op... ...op... ...op... ...op... ...op... ...op... ...op...', frente='...op... ...op... noopqoon ........ ........ .de..ed. de.dd.ed cdeddedc', lado='FF...... EFF..... DEFFo..o CDEFo... .CDE.... ......cd ....d.de .....dcd'.replace('DEFFo..o', 'DEFFonno'), costas='...op... ...op... nooooooo'),
  'corpo': dict(cima='HIIH HIIH HIIH HIIH', baixo='BCCB BCCB BCCB BCCB',
    frente='HIIJJIIH IJHooHJI HIoppoIH IoHIIHoI HInooнIH'.replace('н', 'n') + ' IHIHHIHI HIHIIHIH ghijjihg hinppnih CDonnoDC CDDooDDC BCDDDDCB', costas='HIIHHIIH IHIHHIHI HIHIIHIH IHIHHIHI HIHIIHIH IHIHHIHI HIHIIHIH ghhiihhg hiijjiih CDDCCDDC CDDDDDDC BCDDDDCB', lado='HIIH IHIH HIHI IHIH HIHI IHIH HIHI ghhg hiih CDDC CDDC BCCB'),
  'corpo+': dict(frente='OPQPPQPO NOoNNoON N......N ........ ....d... ...cd... ....c...'.replace('....d... ...cd... ....c...', '...de... ...ed... ...op...'), costas='OPQPPQPO NOPQQPON BCDDDDCB BCDEEDCB BCDDDDCB BCCDDCCB ABCDDCBA ABCCCCBA ABCDDCBA ABBCCBBA ABCCCCBA onoooono', lado='OPPO NOON CCB. BC.. BB.. AB.. AB.. AB.. A... A... A... n...'),
  'braco': dict(cima='HIIH IJJI IJJI HIIH', baixo='2332 2332 2332 2332',
    fora='HIHI IHIH HIHI noon CDDC 3443 ghhg IJJI HooH IJJI 3443 2332', frente='HIHI IHIH HIHI nopn CDEC 3443 ghhg IJKI HopI IJJI 3443 2323', dentro='HIHI IHIH GHHG mnnm BCCB 2332 gggg HIIH GnnG HIIH 2332 2222', costas='HIHI IHIH GHHG mnnm BCCB 2332 gggg HIIH GnnG HIIH 2332 2222'),
  'braco+': dict(cima='IJJI JooJ JooJ IJJI', fora='JKKJ IooI noon', frente='JKKJ IopI n..n', costas='IJJI HnnH mnnm'),
  'perna': dict(cima='BCCB BCCB BCCB BCCB', baixo='gggg gggg gggg gggg',
    fora='CDDC CDDC noon hiih ghhg IJJI JooJ IJJI HIIH IJJI hiih gggg', frente='CDDo CDDo noop hijh ghih IJKJ JopJ IJKI HIJH IJJI hijh gggg', dentro='BCCB BCCB mnnm ghhg gggg HIIH HIIH HIIH GHHG HIIH ghhg gggg', costas='CDDC CDDC mnnm hiih ghhg HIIH IJJI HIIH GHHG HIIH ghhg gggg'),
  'perna+': dict(fora='CDDC CDDC noon', frente='CDDo CDDo no.p', costas='BCCB ABBA ABBA ABBA nnnn', )}
VALHALLA = {'m': _vh, 'f': variar(_vh,
  cabeca=dict(baixo=QUEIXO, lado='HIIJJJIH bccddccd mnnnnnnm bccdcc33 bccdcb44 bccdcb44 bbcccb43 abbcb233', costas='bccddccb bcddddcb mnnnnnnm bccddccb bccddccb bccddccb bbcddcbb abccccba', frente='cddeeddc dcdeedcd mnopponm cx*44*xc ds@44@sd c~4554~c d34!!43d c344443c', cima=CIMA),
  cabeca_f=dict(so=True, frente='........ ........ noopqoon d......d c......c d......d o......o d......d', lado='FFF..... EEFF.... DDEFoooo .CDE.cd. ..CD.dc. .....cd. .....oo. .....dc.', costas='........ ........ oooooooo ..cdec.. ..dced.. ..cdec.. ..dced.. ..cdec..'),
  corpo=dict(frente='34444443 IJ3443JI JKoIIoKJ IKJooJKI HIoppoIH ghHIIHgh ghiJJihg ghijjihg hinppnih CDonnoDC CDDooDDC BCDDDDCB'.replace('ghHIIHgh', 'hgHIIHgh')),
  corpo_f=dict(frente='OP....PO NO....ON o......o', costas='OPcdecPO NOdcedON BCcdecCB BCdcedCB BCcdecCB BC.oo.CB ABCDDCBA ABCCCCBA ABCDDCBA ABBCCBBA ABCCCCBA onoooono'.replace('BC.oo.CB', 'BCDooDCB')),
  braco=dict(fora='3443 noon 3443 3443 3443 2332 ghhg IJJI HooH IJJI 3443 2332', frente='3443 nopn 3443 3454 3443 2332 ghhg IJKI HopI IJJI 3443 2323', dentro='2332 mnnm 2332 2332 2332 1221 gggg HIIH GnnG HIIH 2332 2222', costas='2332 mnnm 2332 3333 2332 1221 gggg HIIH GnnG HIIH 2332 2222'),
  perna=dict(fora='CDDC CDEC CDDC noon 3443 IJJI JooJ IJJI HIIH IJJI hiih gggg', frente='CDDE CDED CDDE noop 3443 IJKJ JopJ IJKI HIJH IJJI hijh gggg', costas='CDDC BCDC CDDC mnnm 2332 HIIH IJJI HIIH GHHG HIIH ghhg gggg', dentro='BCCB BCCB BCCB mnnm 1221 HIIH HIIH HIIH GHHG HIIH ghhg gggg'),
  perna_f=dict(fora='CDDC CDDC CDDC noon n..n', frente='CDED CDDE CDED noon .n..', costas='BCCB ABBA ABBA ABBA nnnn'))}

# ------------------------------------------------------------------ arbóreo: casca, copa de folhas, seiva acesa e raízes
_ar = {
  'cabeca': dict(cima='bcdc cddb dcde bcdc cdeb dcdc bddc cbcd', baixo='1213 1213 1213 2324 2324 2324 2324 2324', costas='cddcbdcc bccd2bcb 1c3b1c21 13212312 12312312 13213212 12312321 01210121',
    lado='cddcbddc bcc1cbcc 2b3123b3 13213243 12312334 13213234 12312323 01210212', frente='dcdedcdd c4dc3bdc 14311342 2xq43qx2 2xp44px1 13244231 13xxxx42 1213x221'.replace('1213x221', '12144221')),
  'cabeca+': dict(cima='dcededcd cdedefed dedfeded edeefdee cdefedfe dedeefed edfedede cdededce', frente='dedefded .de.d.ed c......c 34....43 ........ ........ ........ ........', lado='dedfeded .ded.ede ..d...d. ........ ........ .43..... ........ ........', costas='edefdede d.dede.d .d.c..c. ...c.... ...d....'),
  'corpo': dict(cima='CDDC CDDC CDDC CDDC', baixo='1221 1221 1221 1221',
    frente='CDDC2DEC 3CD433D2 23143412 2314x412 13xppx31 13xpqx32 231xx412 23143312 12143C21 13C32D31 12DC31C1 1213C121'.replace('2314x412', '231xx412'), costas='CDEDDCDC DCDD3DC2 3D2CC3D1 23134213 13124312 1C123121 2DC13212 13D12312 12CD1321 131C2131 1213D121 01213C10', lado='CDDC D3C2 2313 1321 2312 1231 2313 1321 C312 1D21 2C12 1210'),
  'corpo+': dict(frente='CDE..EDC .CD..DC. ..C....C .......D ......C. ........ ........ ........ .D...... ..C..... ...D.... ....C...', costas='CDEDDEDC DCDEEDCD .D.CD.C. ...D.... ...CD... ....C... ...DC... ..C..... ..D.....'),
  'braco': dict(cima='CDDC DEED DEED CDDC', baixo='1221 1221 1221 1221',
    fora='CDDC DC3D 3D13 2312 1321 2313 1C21 13D2 12C3 2312 3423 2312', frente='CDED D3DC 31D3 2412 1431 2413 13C1 1D32 C341 2413 3424 3232', dentro='BCCB C2BC 1221 1211 1121 1211 1121 1211 1121 1211 2312 1121', costas='BCCB CBC2 2131 1221 1211 1231 1121 1221 1C12 D121 2312 1211'),
  'braco_d+': dict(cima='CDDC DEED DEED CDDC', fora='DEDE CDED .D.C .C..', frente='DEED CD.D .C..', costas='CDDC .C.D ...C'),
  'braco_e+': dict(cima='CDDC DOPD DPQD CDDC', fora='DEDE POPD .OD. .3..', frente='DEOP CD.O .C..', costas='CDDC .C.D ...C', ),
  'perna': dict(cima='1221 1221 1221 1221', baixo='0110 0110 0110 0110',
    fora='2312 1321 2413 1312 2321 1C31 1D12 2C32 13D1 2312 3423 2332', frente='2412 1431 2413 13p2 2431 1342 C413 D342 1C31 2413 3434 4243', dentro='1211 1121 1211 1121 1211 1121 1211 1121 1211 1121 1221 1121', costas='1221 1211 1231 1121 1221 1211 1231 C121 1D11 1221 2312 1221'),
  'perna+': dict(fora='.... .... .... .... .... .... .... .... .... .... 3..3 4323', frente='.... .... .... .... .... .... .... .... .... .... 4..3 3.43', costas='.... .... .... .... .... .... .... .... .... .... .3.. 3232')}
ARBOREO = {'m': _ar, 'f': variar(_ar,
  cabeca=dict(frente='dcdedcdd cd3443dc 3b4444b3 cxq44qxd 2xp44pxc c~4334~d d34!!42c c234432c'.replace('!!', 'OO').replace('~', 'O'), lado='cddcbddc bcdcdbcd bdccdcd3 cbdcbd34 bcdbcd34 cbdcbc34 bcbdcb23 abcbcb12', costas='cddcbdcc bccdcbcb cdbccdbc bcdbbcdb cbdccbdc bcdbcdcb cbdcbdbc bcbcbcbc'),
  cabeca_f=dict(cima='dcedOdcd cdOPeOed dedfOded edeefdOe cOefedfe OPdeefOd eOfedPOe cdedeOce', frente='dOPefOPd .Oe.d.Od d......d c......c d......O O......d d......c c......d', lado='dOPfeOed .ded.OPe d.d.d.Od .c.d.c.d d.O.d.d. .d.c.O.c c.d.d.d. .c...c..', costas='edOfdede dOPede.d d.dedcd. .cdOdc.d d.cded.c .dOdcd.d c.dcdOd. .c.d.c.c'),
  corpo=dict(frente='34444443 C344443D DC4334CD CDCppCDC BCDCCDCB 2CDDDDC2 13CDDC31 CDEDDEDC OPOPPOPO NOPOPOON DNOPONOD CDNONDCD'.replace('CDNONDCD', 'CDNONOCD'), costas='C343343D DC4334CD CDC33CDC BCDCCDCB 2CDCCDC2 23CDDC32 1312C131 CDDEDDDC NOPOOPON DNOOPOND CDNOONDC BCDNNDCB', lado='C33D DC3C CDDC BCCB 2CC2 2332 1221 CDDC NOON DNOD CDDC BCCB'),
  corpo_f=dict(so=True, frente='DE....ED C......C ........ ........ ........ ........ .D....D. DOP.DOPD .O.DE.O.', costas='.d.de.d. d.cd.c.d .d.cd.d. ..d.c... ...d..d. ..c.d... ...d....'),
  braco=dict(fora='CDDC C34C 3443 2343 3432 C343 2D32 3C43 23D3 2343 3443 2332', frente='CDED C44D 3454 3443 3454 34C3 3D43 C343 34D3 2343 3454 3232', dentro='BCCB 2332 2232 2322 2232 2332 2232 2322 2232 2332 2332 1221', costas='BCCB 2332 2332 2232 2322 2C32 2D22 2322 2332 2232 2332 1221'),
  braco_e_f=None, braco_d_f=None, braco_f=dict(cima='CDDC DOPD DPOD CDDC', fora='DEOP C.DO .D..', frente='DOPE CD.D ..C.', costas='CDDC .C.D'),
  perna=dict(fora='DNOD OPPO NOPN DNOD CDNC C3DC 3443 23C3 3D43 2C32 3443 2332', frente='DOPO OPQP NOPO DNOP CDNO C3DN 3454 34C3 D443 3C43 3454 4243', dentro='CNND NOON NOON DNND CDDC 2CC2 2332 2232 2322 2232 2332 1221', costas='DNOD NOPO NOON DNOD CDNC C2DC 2332 2C32 3D22 2332 2332 1221'),
  perna_f=dict(fora='OPPO NOPN O.NO .N.. .... .... .... .... .... .... D..C 4323', frente='OPQO NOPO O.OP .N.O .... .... .... .... .... .... D..C 3.43', costas='NOON NOPN .N.O ..N. .... .... .... .... .... .... .C.. 3232'))}

DESENHOS = {'saci': SACI, 'anansi': ANANSI, 'kitsune': KITSUNE, 'valhalla': VALHALLA, 'arboreo': ARBOREO}
RUBRO, NEGRO = '3c0a12 681319 9c1f20 cc3529 ea6248 f9a37e', '0b0a0e 18151b 29252c 3f3a40 5c5558 827a78'
_sc = dict(couro='couro', metal='latao', destaque='brasa', pano2='bambu', pelo=NEGRO)
_as = dict(couro='quitina', metal='seda', destaque='violeta', pelo=NEGRO)
_kk = dict(couro='pano_negro', metal='ouro', destaque='ouro', pano='655a66 938892 c2b6b8 e4dbd8 f8f3ec ffffff', pano2='laca')
_vl = dict(couro='couro', metal='2c3448 495670 6e7f98 98aabd c4d1da f0f6f6', destaque='ouro', pano2='pelo')
_ab = dict(couro='couro', metal='casca', destaque='ambar', pano='musgo', pano2='flor', pelo='folha')
VARIACOES = {
 'saci': [(dict(_sc, pele='1d0f0c 371c14 56301f 78482e 9b6844 c09068', pano=RUBRO), ('e8780c', 'ffc030')), (dict(_sc, pele='2a1410 472419 6d3c27 93583a b87c54 dba67c', pano='571414 8c1f1a c03a24 e4663a f79a5c fdd09a', pano2='carvalho'), ('38a038', 'a0f080')),
          (dict(_sc, pele='140b0c 281614 402520 5e3a30 7f5846 a68068', pano='4a0a24 7c1236 b0224a d84868 f08494 fcc4c4', pano2='couro_verde'), ('d8b010', 'fff080')), (dict(_sc, pele='3a1d12 633420 8c5032 b27148 d29a6c ecc89c', pano='400d0a 6c1a10 9a2e18 c64c24 e67e42 f8b880', pelo=CASTANHO), ('c84018', 'ffa060'))],
 'anansi': [(dict(_as, pele='2a1410 472419 673a28 8a553a ab7854 cda17b', pano='4c2408 844408 bf7212 e6a128 f7ca5a fdeba6', pano2='0f0c12 1e1a22 322c36 4b434e 6c626c 958a90'), ('a848e0', 'e0b0ff')), (dict(_as, pele='1d0f0c 371c14 56301f 78482e 9b6844 c09068', pano='pano_verm', pano2='0c2a1c 16482e 277046 469a62 7cc08a b8e0b0', destaque='ambar'), ('d8801c', 'ffd070')),
            (dict(_as, pele='4a2419 713d29 97593b bb7c55 d9a27a f0caa4', pano='pano_azul', pano2='4c2408 844408 bf7212 e6a128 f7ca5a fdeba6', destaque='turquesa'), ('20a898', '90f0e0')), (dict(_as, pele='221015 3f1f22 5f3430 815044 a5745e caa084', pano='violeta', pano2='6a5a4a 98866e c2b090 e0d2b2 f2e8d0 ffffff', destaque='rubi', pelo='4c4a50 747078 9e9a9e c2bebe dedad6 f6f4ee'), ('d83040', 'ff9090'))],
 'kitsune': [(dict(_kk, pele=PELES[0], pelo='5a1f0c 94400f cf6a1c f0943a fcc070 ffe9bf'), ('b8780c', 'ffd850')), (dict(_kk, pele=PELES[0], pelo='545870 8288a0 b2b8ca d8dce6 f0f2f6 ffffff', pano='1c2038 303a5e 4a5a88 6e82b0 9cb0d2 cedcee', pano2='fatuo'), ('2470d0', '90d8ff')),
             (dict(_kk, pele=PELES[1], pelo='14101a 241e2e 3a3246 564c62 7a7086 a69eae', pano='2a1420 4c2638 744056 9c6078 c08c9e e2bcc6', pano2='4c2408 844408 bf7212 e6a128 f7ca5a fdeba6'), ('c83868', 'ff98b8')), (dict(_kk, pele=PELES[2], pelo='3a120e 662018 963626 c25636 e08450 f6bc84', pano='3c4a3a 63755c 8ea484 b8cba8 dce6cc f8fbee', pano2='0f2a24 1b4436 2b6347 44865a 73ad74 b2d69c'), ('3c9838', 'b0f090'))],
 'valhalla': [(dict(_vl, pele=PELES[0], pelo=LOURO, pano='pano_azul'), AZ) for AZ in [('2458a8', '6cb0ec')]] + [(dict(_vl, pele=PELES[0], pelo=RUIVO, pano='0f2a24 1b4436 2b6347 44865a 73ad74 b2d69c'), ('2a7a48', '7ad08c')),
             (dict(_vl, pele=PELES[1], pelo=CASTANHO, pano='pano_verm', pano2='1b1b20 2e2f36 484a52 686a70 8e8f90 b8b7b2'), ('6a3a18', 'c08040')), (dict(_vl, pele=PELES[3], pelo=PRETO, pano='1e0f33 3a1d5c 5b3189 7d4bb3 a479d4 cfaef0', pano2='54432f 7a6448 a08864 c4ae86 e0d0ac f6ecd4'), ('b87a14', 'ffd060'))],
 'arboreo': [(dict(_ab, pele='20150f 3a271a 5a3f28 7c5a38 a07a4e c9a576'), ('f5a62b', 'ffd765')), (dict(_ab, pele='38343a 5e585a 88807c b2aaa0 d6d0c2 f2eee0', pelo='4a1c10 86340f c25c1a e88c30 f8be5c fde8a0', pano2='brasa'), ('f5a62b', 'ffd765')),
             (dict(_ab, pele='1c0f12 361c1e 56302c 7a4a3e a06c58 c89a80', pelo='5a1446 93286a cf4e92 f285b5 ffbdd6 fff0f4', pano2='perola', destaque='estrela'), ('f5a62b', 'ffd765')), (dict(_ab, pele='151d1a 28352c 41523f 5f7356 849874 b2c29c', pelo='0b3547 106b70 21a78e 63dfae bdf8cf f6fff0', pano='mare', pano2='lua', destaque='cristal'), ('63dfae', 'bdf8cf'))],
}
