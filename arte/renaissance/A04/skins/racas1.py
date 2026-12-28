"""Primeiro grupo da A04: draconiano, orc e fada. Desenhos em texto lidos pelo `atelier`."""

# ------------------------------------------------------------------ draconiano: escama, obsidiana e ouro
DRACONIANO = {
 'm': {
  'cabeca': dict(
    cima='23322332 23311332 23311332 23411432 23411432 24411442 34422443 34433443',
    baixo='1122 1222 1222 2CDD 2CDD CDEE CDEE CDEE',
    lado='12222233 12233333 12333332 22333321 22333333 12233444 11223444 0112BCDD',
    frente='2334 2345 3223 1*x2 2234 2345 1244 1CDD',
    costas='2221 2321 2331 2331 2321 2321 1221 1121'),
  'cabeca+': dict(
    cima='...1 ...e ...1 ...d ...1 ...e ...2 ...1',
    lado='f....... eedd.... ..dddcb. ....ccb. ........ ........ de....34 .cd.....',
    frente='...2 .... 344. .... ...4 ..45 ..14 ..eC',
    costas='f..1 e..d ...1 ...e ...1 ...d d..1 ....'),
  'corpo': dict(
    cima='2332 2332 2332 2332'.replace(' ', ' '), baixo='1NN1 1NN1 1NN1 1NN1',
    frente='23CD 34DE 34CD 34DE 23CD 23DE 12CD ghij gnop 2mNO 2mNO 1mNN',
    costas='2321 3431 3431 3431 2331 2321 2221 ghii gnoo 1MNN 1MNN 1MMN',
    lado='2332 2333 2333 2332 2232 1222 1221 ghih gnng 1222 1221 1121'),
  'corpo+': dict(
    frente='HIi..iIH gh....hg .gh..hg. ..gopg.. ...no... ........ ........ ........ ...np... ...on...',
    costas='HIi1.iIH ghie.ihg .gh1.hg. ..gdhg.. ...1.... ...e.... ...1.... ........'),
  'braco': dict(
    cima='2332 2332 2332 2332', baixo='1221 1221 1221 1221',
    fora='2332 3443 3443 2343 2332 2332 1221 GHHG GIIG noon 2332 1221',
    frente='2332 3443 3443 2343 2332 2332 1221 GHHG GIIG nopn 2332 d1d1',
    dentro='2222 2332 2332 2232 2222 2221 1111 GHHG GHHG mnnm 1221 1111',
    costas='2222 2332 2332 2232 2222 2222 1111 GHHG GHHG mnnm 1221 1111'),
  'braco+': dict(
    cima='GHHI HIIJ HIIJ GHHI',
    fora='HIJI IJKI HIJH noon .GG.',
    frente='IJI. IJI. HIH. noo.',
    costas='.HIH .HIH .GHG .nnn .... .... .... ....'),
  'perna': dict(
    cima='1221 1221 1221 1221', baixo='0110 0110 0110 0110',
    fora='2332 2343 3443 2332 1221 1221 GIIG HJJH GIIG nnnn 2332 1221',
    frente='23Nm 24Nm 34Nm 23Mm 1221 2332 HJJH IKJI HJJH noon 2343 d1d1',
    dentro='mNN1 mNN1 mMN1 mMM1 1111 1221 GHHG GHHG GHHG mnnm 1221 1111',
    costas='22Mm 23Mm 23Mm 12Mm 1111 1221 GHHG HIIH GHHG mnnm 1221 1111'),
  'perna+': dict(
    frente='..OP ..OP ..NO ..NO ..mn'),
 },
 'f': {
  'cabeca': dict(
    cima='23322332 23311332 23311332 23411432 23411432 24411442 34422443 34433443',
    baixo='1122 1222 1222 2CDD 2CDD CDEE CDEE CDEE',
    lado='12222233 12233334 12333333 22333332 22333344 12233444 11233444 0112CDDD',
    frente='3344 3445 4334 x*x3 3344 3444 2344 1CDD',
    costas='2221 2321 2331 2331 2321 2321 1221 1121'),
  'cabeca+': dict(
    cima='.1.. .1.1 .2.1 .2.2 .3.2 .3.2 ...3 ....',
    lado='..fee... 112dddc. 1234.cb. .1223... ..o..... ..p..... ........ ........',
    frente='...4 .... .... .... .... ...4 ..14 ....',
    costas='1.23 1323 1323 1.23 2.23 ..23 ..12 ..12'),
  'corpo': dict(
    cima='2332 2332 2332 2332', baixo='1NN1 1NN1 1NN1 1NN1',
    frente='234D 34DE nMDE OMnD PNmo ONMp nNMo ghij MnoP NMnO NMMO nNMN',
    costas='2321 3431 nMNm OMNN ONmN ONNm nNNN ghii MnnO NMNN NMMN nNMN',
    lado='2332 2332 nMNn MNNM MNNM MMNM mMMm ghih noon MNNM MNNM mMMm'),
  'corpo+': dict(
    frente='.n....n. .on..no. ..o..o.. ...pp... ...qq... ........ ........ ........ ...po... ...on...',
    costas='..1221.. ..1331.. ...22... ...33... ...22... ...44... ........'),
  'braco': dict(
    cima='2332 2332 2332 2332', baixo='1221 1221 1221 1221',
    fora='2332 3443 3443 noon 2332 2332 NOON MNNM MNNM noon 2332 1221',
    frente='2332 3443 3443 nopn 2332 2332 NPON MONM MNNM nopn 2332 d1d1',
    dentro='2222 2332 2332 mnnm 2222 2221 MNNM MNNM MMMM mnnm 1221 1111',
    costas='2222 2332 2332 mnnm 2222 2222 MNNM MNNM MMMM mnnm 1221 1111'),
  'braco+': dict(
    cima='1221 2332 2332 1221',
    fora='3443 2332 .12.',
    frente='2332'),
  'perna': dict(
    cima='1221 1221 1221 1221', baixo='0110 0110 0110 0110',
    fora='MNNM MNNM nNNn 2nn2 2332 1221 noon GIIG HJJH GIIG GHHG GGGG',
    frente='MNPm MNPm nNOm 2nNm 23nm 2332 nopn HJJH IKJI HJJH GIIG d1d1',
    dentro='mNN1 mNN1 mMN1 mMM1 1m11 1221 mnnm GHHG GHHG GHHG GHHG GGGG',
    costas='MNNm MNNm nMNm 2nMm 12nm 1221 mnnm GHHG HIIH GHHG GHHG GGGG'),
  'perna+': dict(frente='..OP ..PO ..NO ..NO ...n'),
 }}

# ------------------------------------------------------------------ orc: músculo, couro cru, osso e ferro
ORC = {
 'm': {
  'cabeca': dict(
    cima='1221 122b 23bc 23bc 23bc 23bc 34bc 34bc',
    baixo='1111 1111 1111 1111 1222 1222 2333 2333',
    lado='12222223 12233333 12222332 1234s*x1 12341233 11223332 01122222 00112222'[:0] or '12222223 12233333 12223321 12143222 12313333 11222332 01122222 00112222',
    frente='2344 2O45 1O12 1s*1 2O34 2324 2q00 1p23',
    costas='122b 223b 233c 233c 122b 1221 2332 1221'),
  'cabeca+': dict(
    cima='..bc ..cd ..cd ..de ..cd ..de ..de ..ef',
    lado='........ ........ ........ .23..... 234..... .1......',
    frente='..de ...c 344. .... ...4 .r15 .q.. ....',
    costas='..cd ..bc ..cd ..bc ...c ...b'),
  'corpo': dict(
    cima='2332 2332 2332 2332', baixo='ghhg ghhg ghhg ghhg',
    frente='23322332 34433443 34543454 23432343 12211221 13322331 12322321 ghiHIihg hijJKjih gNOPPONg gNOOOONg hMNOONMh',
    costas='23322332 34411443 34311343 23311332 12311321 12211221 12211221 ghhiihhg hiijjiih gNNNNNNg gNNNNNNg hMNNNNMh',
    lado='1221 2332 2332 1221 1221 1221 1111 ghhg hiih gNNg gNNg hMMh'),
  'corpo+': dict(
    frente='BCDDhh.. CqDrhiq. ..q.qhih .....ghi ......gh .......g ........ ...qq... ..qxxq.. ...rr...',
    costas='..hhDDCB ..ihDDDC .hihCDC. ihg..C.. hg...... g.......'),
  'braco': dict(
    cima='2332 2332 2332 2332', baixo='1221 1221 1221 1221',
    fora='2332 3443 3453 3443 2332 1221 ghhg hiih GHHG hiih 2332 1221',
    frente='2332 3443 3454 3443 2332 1221 ghhg hijh GJHG hijh 2332 1212',
    dentro='1221 2332 2332 2332 1221 1111 gggg ghhg GGGG ghhg 1221 1111',
    costas='1221 2332 2332 2332 1221 1111 gggg ghhg GGGG ghhg 1221 1111'),
  'braco_d+': dict(
    cima='BCDC CDED CDED BCDC',
    fora='CDED DEDC CDCD BCBC .B.B', frente='DEDC CDED DCDB B.C. ....', costas='CDCB BCDC CBCB .B.B', dentro='BC.. B...'),
  'braco_e+': dict(
    cima='HIIH IJJI IJJI HIIH',
    fora='IKJI HJIH qGGq', frente='IKJ. HIH. qG..', costas='.IJI .HIH ..Gq'),
  'perna': dict(
    cima='1111 1111 1111 1111', baixo='gggg gggg gggg gggg',
    fora='hiih hiih ghhg ghhg gggg BCCB CDDC BCDB hiih BCCB ghhg gggg',
    frente='hiNO hiNO ghNN ghMN gggM CDDC DEDC CDCB hiih CDDC hijh gggg',
    dentro='NNhg NNhg MNhg MMgg Mggg BCCB CDCB BCBB ghhg BCBB ghhg gggg',
    costas='hiMN hiMN ghMN ghhg gggg BCCB CDCB BCBB ghhg BCBB ghhg gggg'),
  'perna+': dict(fora='.... .... .... .... .... CDDC B.CB', frente='..OP ..PO ..NO ..NO ...N CDEC C.DB', costas='.... .... .... .... .... BCDC B.CB'),
 },
 'f': {
  'cabeca': dict(
    cima='bccb bccc bcdc bcdc bcdc bcdc bcdd bcdd',
    baixo='1111 1111 1111 1111 1222 1222 2333 2333',
    lado='bccdccbb bccdcccb abccba12 a1212333 b2133333 ba223332 bb122222 ab012222',
    frente='bccd b344 2112 xs*2 3O34 3324 32q1 1233',
    costas='bccb bcdc bcdc bcdc bcdc bcdc bcdb abcb'),
  'cabeca+': dict(
    cima='.bcd .cdd .cde .cde .cde .cdd .cd. .cd.',
    lado='..cddcb. ..bccb.. .23..... 234r.... .12p....',
    frente='.cde .b.. .... .... .... .... .... ....',
    costas='.bcd .cde .cdd ..cd ..cd ..pq ..cd ..bc'),
  'corpo': dict(
    cima='2332 2332 2332 2332', baixo='ghhg ghhg ghhg ghhg',
    frente='23322332 34433443 NOPhhPON NOPihPON MNNNhNNM 23433432 12322321 ghiHIihg hijJKjih gNOPPONg gNOOOONg hMNOONMh',
    costas='23322332 3h4114h3 NNNNNNNN MNNNNNNM MMNNNNMM 12211221 12211221 ghhiihhg hiijjiih gNNNNNNg gNNNNNNg hMNNNNMh',
    lado='1221 2332 NNNN MNNM MMMM 1221 1111 ghhg hiih gNNg gNNg hMMh'),
  'corpo+': dict(
    frente='.h....CD ..q..qDC ...rr... ........ ........ ........ ........ ...qq... ..qxxq.. ...rr...',
    costas='DC.cd... CD.cd... ...pq... ...cd... ...bc... ...ab...'),
  'braco': dict(
    cima='2332 2332 2332 2332', baixo='1221 1221 1221 1221',
    fora='2332 3443 3443 NOON 2332 1221 ghhg hiih GHHG hiih 2332 1221',
    frente='2332 3443 3443 NOON 2332 1221 ghhg hijh GJHG hijh 2332 1212',
    dentro='1221 2332 2332 MNNM 1221 1111 gggg ghhg GGGG ghhg 1221 1111',
    costas='1221 2332 2332 MNNM 1221 1111 gggg ghhg GGGG ghhg 1221 1111'),
  'braco_e+': dict(
    cima='BCDC CDED CDED BCDC',
    fora='CDED DCDC BCBC .B.B', frente='DEDC CDCB B.C.', costas='CDCB BCBC .B.B'),
  'perna': dict(
    cima='1111 1111 1111 1111', baixo='gggg gggg gggg gggg',
    fora='hiih ghhg 2332 2332 1221 BCCB CDDC BCDB hiih BCCB ghhg gggg',
    frente='hiNO ghNO 23NN 23MN 122M CDDC DEDC CDCB hiih CDDC hijh gggg',
    dentro='NNhg NNhg MN21 MM21 M111 BCCB CDCB BCBB ghhg BCBB ghhg gggg',
    costas='hiMN hiMN 22MN 1221 1111 BCCB CDCB BCBB ghhg BCBB ghhg gggg'),
  'perna+': dict(fora='.... .... .... .... .... CDDC B.CB', frente='..OP ..PO ..NO ..NO ...N CDEC C.DB', costas='.... .... .... .... .... BCDC B.CB'),
 }}

# ------------------------------------------------------------------ fada: pétala, folha, asa e estrela
FADA = {
 'm': {
  'cabeca': dict(
    cima='bccd bcdd ccdd cdde cdde cdee cdee cdde',
    baixo='2233 2233 2233 2333 2333 3344 3344 3344',
    lado='bcddddcc bccddcdc bccdccd3 bbccc233 abcc3344 .'.replace(' .', '') + ' 2bb33444 22333443 12233333',
    frente='dede cd3d 3d34 4x*4 4s@4 4344 4342 2344',
    costas='bccd bccd bccc bbcc bbcc abbc 1bab 2112'),
  'cabeca+': dict(
    cima='.... .de. .dee .eef ddee .def .eef .ef.',
    lado='..deed.. .cd..de. BCDDCDDC .C....B. .34..... ..3.....',
    frente='.eef f..e CDqD',
    costas='.ded .c.d BCDC ..c. .b.b'),
  'corpo': dict(
    cima='CDDC CDDC CDDC CDDC', baixo='BCCB BCCB BCCB BCCB',
    frente='CD34 DE43 CDE3 CDDE BCDE BCDD ABCD MNOO mopq BCDE CDCD BDBC',
    costas='CDDC CDDD BCDD BCCD BCCD ABCC ABBC MNNO mnoo BCCD CDCC BDBC',
    lado='CDDC BCDC BCCB BCCB BCCB ABBA ABBA MNNM mnnm BCCB CDDC BDCB'),
  'corpo+': dict(
    lado='.... i... k... i... h... .... .... j... i... h...',
    frente='E.....E. DE...ED. .D...D.. ........ ........ ........ ........ ........ ...pq... ...o....'.replace('E.....E.', 'E......E').replace('DE...ED.', 'DE....ED').replace('.D...D..', '.D....D.'),
    costas='.j.. jk.. klj. klk. jlkh ijkh .hih .ij. jkj. klj. jk.. .j..'),
  'braco': dict(
    cima='CDDC DEED DEED CDDC', baixo='2332 2332 2332 2332',
    fora='CDDC DEED CDDC BDCB 3443 3443 2332 BCCB CDDC BCCB 3443 2332',
    frente='CDDC DEED CDEC BDCB 3443 3454 3343 BCCB CDEC BCCB 3443 2323',
    dentro='BCCB CDDC BCCB BCBB 2332 2332 2332 ABBA BCCB ABBA 2332 2222',
    costas='BCCB CDDC BCCB BCBB 2332 3333 2332 ABBA BCCB ABBA 2332 2222'),
  'braco+': dict(cima='CDEC DEFD DEFD CDEC', fora='DEFD CDEC .DC. ..C.', frente='DFED CED. .D..', costas='.DED ..DC'),
  'perna': dict(
    cima='BCCB BCCB BCCB BCCB', baixo='ABBA ABBA ABBA ABBA',
    fora='CDDC BDCB MNNM MNNM MNNM MNNM MNNM MMMM CDDC BCCB BCCB ABBA',
    frente='CDED BDCE MNDN MNON MNON MNNM MNNM MMNM CDEC BCDB BCDB qBCB',
    dentro='BCCB BCCB MMNM MMNM MMMM MMNM MMMM MMMM BCCB ABBA ABBA ABBA',
    costas='BCCB BDCB MNNM MNNM MNNM MMNM MMNM MMMM BCCB ABCB ABBA ABBA'),
  'perna+': dict(fora='.... .... .... .... .... .... .... .E.D CDDC', frente='CDED .D.E .... .... .... .... .... D.E. CDEC', costas='.... .... .... .... .... .... .... D.D. BCCB'),
 },
 'f': {
  'cabeca': dict(
    cima='bccd bcdd ccdd cdde cdde cdee cdee cdde',
    baixo='2233 2233 2233 2333 2333 3344 3344 3344',
    lado='bcddddcc bccdddcd bccddcd3 bccdcc33 bccdcb44 bccdcb44 bbcccb43 abbcb233',
    frente='dede cde3 d344 cx*4 ds@4 c~44 d34! b344',
    costas='bccd bcdd bcdd bccd bccd bccd bbcd abcc'),
  'cabeca+': dict(
    cima='.... .... .de. .dee .dee .def .... ....',
    lado='.....de. DIJDDJKD .D.ed.C. ...de... ..34.d.. ..cde... ..bcd... ...bc...',
    frente='.... DJKq e..C e... d... d... c... ....',
    costas='.... DJKD .C.d .cd. .cde .bcd ..cd ..bc'),
  'corpo': dict(
    cima='3443 3443 3443 3443', baixo='HIIH HIIH HIIH HIIH',
    frente='3444 4C44 CDE4 CDEE BCDE BCDE ABCD mnop HIJK IJKK IKJJ HJIJ',
    costas='bcdd bcdd 3bcd BCDD BCCD ABCC ABBC mnoo HIIJ IJJJ IJIJ HJII',
    lado='3443 3443 CDDC BCCB BCCB ABBA ABBA mnnm HIIH IJJI IJJI HJIH'),
  'corpo+': dict(
    lado='.... i... k... i... h... .... .... j... i... h...',
    frente='J......J KJ....JK .D....D. ........ ........ ........ ........ ........ I..qq..I JI.pq.IJ',
    costas='.j.. jk.. klj. klk. jlkh ijkh .hih .ij. jkj. klj. jk.. .j..'),
  'braco': dict(
    cima='3443 3443 3443 3443', baixo='2332 2332 2332 2332',
    fora='3443 IJJI 3443 3443 3443 3443 2332 BCCB 3443 CDDC 3443 2332',
    frente='3443 IJJI 3443 3454 3443 3443 2332 CDDB 3443 BCDC 3443 2323',
    dentro='2332 HIIH 2332 2332 2332 2332 2332 ABBA 2332 BCCB 2332 2222',
    costas='2332 HIIH 2332 3333 2332 2332 2332 ABBA 2332 BCCB 2332 2222'),
  'braco+': dict(cima='IJKI JKLJ JKLJ IJKI', fora='JKLJ IJKI .JI.', frente='JLKJ IKJ. .J..', costas='.JKJ .IJI', dentro='J... '),
  'perna': dict(
    cima='HIIH HIIH HIIH HIIH', baixo='ABBA ABBA ABBA ABBA',
    fora='IJJI JKKJ IJKI HIIH 3HH3 BCDC 3443 CDCB 3443 CDDC BCCB ABBA',
    frente='IJKJ JKLK IKJK HIHJ 3H4I CDCB 3454 BCDC 3443 CDEC BCDB qBCB',
    dentro='HIIH IJJI HIIH HHIH 2H32 BCBB 2332 BBCB 2332 BCCB ABBA ABBA',
    costas='HIIH IJJI HIJH HIHH 2H32 BBCB 2332 BCBB 2332 BCCB ABBA ABBA'),
  'perna+': dict(fora='JKKJ IJKI J..J', frente='JKLK IJKJ J.KI ..J.', costas='IJJI HIJI I..I', dentro='IJ.. I...'),
 }}

DESENHOS = {'draconiano': DRACONIANO, 'orc': ORC, 'fada': FADA}

_dr = dict(pelo='osso', couro='couro', metal='2a0f16 1b1720 332d38 524a55 7d747c b3aaa6', destaque='ouro', pano2='140a12 2a1620 43232f 653443 8d4d58 b87a78')
_or = dict(pano='pelo', couro='couro', metal='ferro', destaque='osso', pano2='pano_verm')
_fa = dict(couro='asa', destaque='estrela')
VARIACOES = {  # materiais, olho (íris, íris clara) de cada variação
 'draconiano': [
  (dict(_dr, pele='escama', pano='5a2320 94482c cc8048 eab26c f8d898 fff0c4'), ('ffc93a', 'fff0a0')),
  (dict(_dr, pele='0c2018 16382a 24573a 3b7d48 68a65a a8d27e', pano='3c4a22 6a7434 9fa152 c9c77a e6e2a4 f8f6cc'), ('ffc93a', 'fff0a0')),
  (dict(_dr, pele='34180e 5e3014 8f531d bf802e e2af4e f8dc8c', pano='6a4a2c 9c7446 cda268 e8c78e f6e2b6 fff5da', pano2='220a0c 3d1116 611c20 8a2c2a b34b3c d9805e'), ('e8432e', 'ff9a6a')),
  (dict(_dr, pele='0c1433 172557 26418a 3e68b8 6b9bdc a9cff4', pano='3a4a6c 6478a0 98aecb c4d6e4 e2eef2 ffffff'), ('b8f4ff', 'ffffff'))],
 'orc': [
  (dict(_or, pele='18291b 294424 41642e 5d863b 82a84d b2cc74', pelo='120e13 211a20 352a2d 4f3f3b 725c50 9a8069'), ('d8322a', 'ff7a4a', {'s': 'f0dc8a'})),
  (dict(_or, pele='1a2620 2b3f31 446046 638460 8aa980 b9cfa6', pelo='24110f 40201a 633327 8c4c33 b26f45 d59c69', pano2='131638 1d2a5e 2b458c 4169b4 6d98d4 a9cbee'), ('e8a020', 'ffd060', {'s': 'f0e2a8'})),
  (dict(_or, pele='262614 42421f 67672c 8f8d3d b6b157 dcd587', pelo='17151c 2a2630 443e4a 655d68 8f868d bdb4b4', pano2='3a1b10 6a3216 a0541d cf7d2c eba94c fbd68a'), ('d8322a', 'ff7a4a', {'s': 'f0dc8a'})),
  (dict(_or, pele='14231f 213a31 335846 4c7a5c 71a07a a6c9a2', pelo='330d14 5c1a1a 8c2f20 b8502a dc7f40 f3b36c', pano2='1b1522 2d2433 443848 615263 85748a b0a0b0'), ('e8a020', 'ffd060', {'s': 'f0e2a8'}))],
 'fada': [
  (dict(_fa, pele='7d4a55 b67d7c dda391 f1c5ad fbdfcb fff2e4', pelo='petala', pano='folha', metal='petala', pano2='violeta'), ('2a62b8', '6cc4f4')),
  (dict(_fa, pele='6e4650 a87872 d29d86 eabf9f f7d9bd fff0dc', pelo='3a2a78 5d47a8 8a70d0 b49ce8 d8c8f8 f4ecff', pano='mare', metal='lua', pano2='petala'), ('7a35c0', 'c890ff')),
  (dict(_fa, pele='54332f 85564a b07a62 cf9d7e e6bf9e f6dec2', pelo='0b4a46 157a68 2fae86 6cd8a4 aef0c4 e4ffe8', pano='bambu', metal='coral', pano2='mare'), ('1c8a5c', '6ce0a0')),
  (dict(_fa, pele='3f2428 663d38 8e5b48 b17d5f cfa17d e8c8a4', pelo='7a3c10 b0641a de9428 f6c048 ffe07c fff6c4', pano='folha', metal='ambar', pano2='pano_verm'), ('b05a14', 'ffb040'))],
}
