"""Segundo grupo da A04: humano, anão, gnomo, elfo, elfo sombrio, goblin e meio-gigante."""
from atelier import variar

# cabelo curto e comprido, usados por quem tem cabeça de gente
CIMA = 'bccd bcdd ccdd cdde cdde cdee cdee cdde'
CURTO = 'bcddddcc bccdddcc bccddc33 bbcc3233 abc32344 1b223344 12223344 01122233'
LONGO = 'bcddddcc bccdddcd bccddcd3 bccdcc33 bccdcb44 bccdcb44 bbcccb43 abbcb233'
NUCA = 'bccd bcdd bccd bccd bbcc abbc 1bab 1122'
NUCA_L = 'bccd bcdd bcdd bccd bccd bccd bbcd abcc'
QUEIXO = '2233 2233 2233 2333 2333 3344 3344 3344'

# ------------------------------------------------------------------ humano: azul, linho, couro e ouro. Cabeça sem volume: o elmo da guarda cobre só a primeira camada
_hm = {
  'cabeca': dict(cima=CIMA, baixo=QUEIXO, lado=CURTO, costas=NUCA, frente='cdde dcd4 3bb4 3s*4 3344 3344 3432 2333'),
  'corpo': dict(cima='CDDC CDDC CDDC CDDC', baixo='BCCB BCCB BCCB BCCB',
    frente='CDQ4 CDoQ CDDo DEDD DEnp CEno CDDn ghij hijp BCnD BCnD ABnC',
    costas='CDDD CDDD CDDD CCDD CCDD BCCD BBCC ghii ghii BCCC BCCC ABBB',
    lado='CDDC CDDC BCCB BCCB BCCB ABBA ABBA ghhg giig BCCB BCCB ABBA'),
  'corpo+': dict(frente='BC....CB AB....BA o......o', lado='BCC. BCB. ABB. AB.. AB.. AB.. AB.. AB.. nn..',
    costas='BCDD BCDD BCCD ABCD ABCC ABCC ABBC ABBC ABBC nnoo'),
  'braco': dict(cima='CDDC DEED DEED CDDC', baixo='2332 2332 2332 2332',
    fora='CDDC DEED CDDC noon OPPO OPPO NOON ghhg hiih ghhg 3443 2332', frente='CDDC DEED CDEC nopn OPQO OPPO NOPN ghhg hijh ghhg 3443 2323',
    dentro='BCCB CDDC BCCB mnnm NOON NOON NOON gggg ghhg gggg 2332 2222', costas='BCCB CDDC BCCB mnnm NOON NOON NOON gggg ghhg gggg 2332 2222'),
  'braco_e+': dict(cima='IJJI JKKJ JKKJ IJJI', fora='JKKJ IJJI noon', frente='JKKJ IJJI nopn', costas='IJJI HIIH mnnm'),
  'perna': dict(cima='BCCB BCCB BCCB BCCB', baixo='gggg gggg gggg gggg',
    fora='BCCB ABBA NOON NOON NOON MNNM MNNM hiih ghhg hiih ghhg gggg', frente='BCnD ABnC NOPO NOPO NOPO NOON MNNM hijh ghih hijh ghhg gggg',
    dentro='BCCB ABBA MNNM MNNM MNNM MNNM MMMM ghhg gggg ghhg gggg gggg', costas='BCCB ABBA NOON NOON MNNM MNNM MMMM ghhg gggg ghhg gggg gggg'),
  'perna+': dict(fora='CDDC BCCB .... .... .... .... .... ijji', frente='CDnD BCnC ..n. .... .... .... .... ijki', costas='CDDC BCCB .... .... .... .... .... hiih')}
HUMANO = {'m': _hm, 'f': variar(_hm,
  cabeca=dict(lado=LONGO, costas=NUCA_L, frente='cdde dcd4 c344 dx*4 cs@4 c~44 334! 2344'),
  corpo=dict(frente='OP34 CPQ4 CDoQ hiDo hijn ghio ghin ghij mnop CDEE CDDE BCDE', costas='OPPP CDDD CDDD hiin hiio hiin ghhi ghhh mnoo CDDD CDDC BCDC',
    lado='OPPO CDDC BCCB hiih hiih ghhg ghhg ghhg mnnm CDDC CDDC BCCB'),
  corpo_f=dict(so=True, costas='.bcd .cdd ..cd ..cd ..bc ..po ..cd ...c'),
  braco=dict(cima='PQQP QRRQ QRRQ PQQP', fora='PQQP QRRQ PQQP OPPO noon 3443 3443 3443 3443 noon 3443 2332', frente='PQQP QRRQ PQRP OPPO nopn 3443 3454 3443 3443 nopn 3443 2323',
    dentro='OPPO PQQP OPPO NOON mnnm 2332 2332 2332 2332 mnnm 2332 2222', costas='OPPO PQQP OPPO NOON mnnm 2332 3333 2332 2332 mnnm 2332 2222'),
  braco_e_f=None,
  perna=dict(fora='CDDC CDEC CDDC CDEC CDDC BCDC BCDC BCCB noon ghhg ghhg gggg', frente='CDEE CDED CDEE BDED CDED BDED CCDE BCDD nopp hijh ghih gggg',
    dentro='BCCB BCCB BCCB BCCB ABCB ABBB ABBA ABBA mnnm gggg gggg gggg', costas='CDDC BCDC CDDC BCDC CDCC BCDB BCCB ABCB mnnm ghhg ghhg gggg'),
  perna_f=dict(so=True, fora='CDDC BCCB B..B', frente='DEED CDDC .CC.', costas='CDDC BCCB B..B'))}

# ------------------------------------------------------------------ anão: barba trançada, avental de forja e bronze
_an = {
  'cabeca': dict(cima=CIMA, baixo='bccb bccb bccb cddc cddc cddc cddc cddc', costas=NUCA,
    lado='bcddddcc bccdddcc bccddc33 bbcc3233 abc32334 bbc23cdd bbccccdd abbccccd', frente='cdde dc34 bcc3 3s*4 2~35 ccde dee1 cdde'),
  'cabeca+': dict(frente='.... .... cdd. .... ...5 .def dede cded', lado='........ ........ ........ ........ ........ .....cdd ....cdcd ....ccdc'),
  'corpo': dict(cima='CDDC CDDC CDDC CDDC', baixo='ghhg ghhg ghhg ghhg',
    frente='BCDD CDDD CDjj CDjk hijk hijk ghij GHIJ nHoq hijj hijk ghij', costas='CDDC CDDD hCDD DhCD DDhh DhCD hCCD GHII HIIJ BCCC BCCC ABBB',
    lado='CDDC BCCB BCCB BCCB BCCB ABBA ABBA GHHG HIIH BCCB BCCB ABBA'),
  'corpo+': dict(frente='dede cded .ded .dpe .cod ..cd ..dc ...c'),
  'braco': dict(cima='CDDC CDDC CDDC CDDC', baixo='2332 2332 2332 2332',
    fora='CDDC CDDC BCCB ABBA 3443 3443 2332 GHHG HJJH GHHG 3443 2332', frente='CDDC CDEC BCCB ABBA 3443 3454 2332 GHHG IKJI GHHG 3443 2323',
    dentro='BCCB BCCB BCCB ABBA 2332 2332 2222 GGGG GHHG GGGG 2332 2222', costas='BCCB BCCB BCCB ABBA 2332 3333 2222 GGGG GHHG GGGG 2332 2222'),
  'braco+': dict(cima='HIIH IJJI IJJI HIIH', fora='IJKI HoIH GHHG', frente='IKJI HIoH GHHG', costas='HIIH HIIH GHHG'),
  'perna': dict(cima='hiih hiih hiih hiih', baixo='GGGG GGGG GGGG GGGG',
    fora='hiih hiih NOON NOON MNNM MNNM hiih GHHG ghhg hiih ghhg GGGG', frente='hijj hijk hijj NhiO MNNM MNNM hijh HIJH ghhg hiih HIJH HJJH',
    dentro='hiih hiih MNNM MNNM MNNM MMMM ghhg GHHG gggg ghhg gggg GGGG', costas='NOON NOON NOON MNNM MNNM MNNM ghhg GHHG gggg ghhg ghhg GGGG')}
ANAO = {'m': _an, 'f': variar(_an,
  cabeca=dict(baixo=QUEIXO, lado=LONGO, costas=NUCA_L, frente='cdde dcd4 cbb4 dx*4 cs@4 3~45 334! 2344'),
  cabeca_f=dict(so=True, cima='.... .... .... .... .... .... .de. .ed.', frente='.... .... c... d... c... d... o... d...', lado='........ ........ ....dcd. ....cdc. ....dcd. ....cdc. ....oooo ....dcd.'.replace('oooo', '.oo.')),
  corpo=dict(frente='BC34 CD44 CDoC hijn hijo ghin ghij GHIJ nHoq CDDE CDEE BCDE', costas='CDDD CDDD CDDD hiin hiio hiin ghhh GHII HIIJ CDDD CDDC BCDC'),
  corpo_f=dict(so=True, frente='.de. .cd. .ed. .po. .de. .cd. .c..', costas='.... .... ..bc ..cd ...c'),
  perna=dict(fora='CDDC CDDC CDEC BCCB noon MNNM hiih GHHG ghhg hiih ghhg GGGG', frente='CDEE CDED CDEE BCDD nopp MNNM hijh HIJH ghhg hiih HIJH HJJH',
    dentro='BCCB BCCB BCCB ABBA mnnm MMMM ghhg GHHG gggg ghhg gggg GGGG', costas='CDDC BCDC CDDC BCCB mnnm MNNM ghhg GHHG gggg ghhg ghhg GGGG'))}

# ------------------------------------------------------------------ gnomo: inventor de latão, óculos na testa e mochila de engrenagem
_gn = {
  'cabeca': dict(cima=CIMA, baixo='bccb bccb bccb cddc cddc cddc cddc cddc', lado='bcddddcc bccdddcc bccddc33 bbcc3233 abc32344 1b2233cd 1122cddd 0112bcdd',
    costas=NUCA, frente='cdde cdd3 3bb4 3s*4 2~45 dee5 dff1 cdef'),
  'cabeca+': dict(frente='.... .... GrqH .... ...5 .ef. def. .def', lado='........ ........ hhhhhhhG .23..... .12..... ........ ......cd .....dcd', costas='.... .... hhhi'),
  'corpo': dict(cima='CDDC CDDC CDDC CDDC', baixo='NOON NOON NOON NOON',
    frente='CDPQ CDDP CDDo CDDD BCDo BCDD ABCn ghij HIJK NOPO NOPP MNOO', costas='CDDC CDDD CDDD CCDD BCCD BCCD ABBC ghhi GHII NOOO NOOO MNNN',
    lado='CDDC CDDC BCCB BCCB BCCB ABBA ABBA ghhg GHHG NOON NOON MNNM'),
  'corpo+': dict(frente='h.dedd.h h.cdde.h h..dd..h h......h h......h ........ ........ .hh..hh. .ijj..K. .hih..J. ......I.',
    costas='........ .hiiiih. .iKJJKi. .iJqqJi. .iJqqJi. .iKJJKi. .hiiiih. .hh..hh.', lado='.... hi.. hi.. hi.. hi.. hi.. hh..'),
  'braco': dict(cima='CDDC CDDC CDDC CDDC', baixo='hiih hiih hiih hiih',
    fora='CDDC CDDC BCCB OPPO OPPO NOON 3443 3443 HIIH hiih ijji hiih', frente='CDDC CDEC BCCB OPPO OPQO NOON 3443 3443 HKJH hijh ijji hihi',
    dentro='BCCB BCCB BCCB NOON NOON MNNM 2332 2332 GHHG ghhg hiih gggg', costas='BCCB BCCB BCCB NOON NOON MNNM 2332 3333 GHHG ghhg hiih gggg'),
  'braco+': dict(fora='.... .... PQQP OPPO', frente='.... .... PQQP OPPO', costas='.... .... OPPO NOON'),
  'perna': dict(cima='NOON NOON NOON NOON', baixo='gggg gggg gggg gggg',
    fora='NOON NOON NOON MNNM hiih CDDC PQQP CDDC PQQP CDDC jkkj hiih', frente='NOPO NOPO NOON MNNM hijh CDEC PQQP CDEC PQQP CDDC jkkj ijkk',
    dentro='MNNM MNNM MNNM MMMM ghhg BCCB OPPO BCCB OPPO BCCB hiih ghhg', costas='NOON NOON MNNM MNNM ghhg BCCB OPPO BCCB OPPO BCCB hiih ghhg'),
  'perna+': dict(fora='.... .... .... .... .... .... .... .... .... .... .... ijji', frente='.... .... .... NOON .... .... .... .... .... .... .... KJki'.replace('KJki', 'ijkj'))}
GNOMO = {'m': _gn, 'f': variar(_gn,
  cabeca=dict(baixo=QUEIXO, lado=LONGO, costas=NUCA_L, frente='cdde dcd4 c344 dx*4 cs@4 3~45 334! 2344'),
  cabeca_f=dict(frente='.... .... GrqH', lado='........ ........ hhhhhhhG .cd..... cde..... cded.... bcd..... .bc.....'),
  corpo=dict(frente='OP44 CPQ4 CDPP CPQQ COPQ BOPP BnoP ghij HIJK COPQ COPP BNOP', costas='OPPP CDDD CDDD CCDD BCCD BCCD ABBC ghhi GHII CDDD CDDC BCDC', lado='OPPO CDDC BCCB BCCB BCCB ABBA ABBA ghhg GHHG CDDC CDDC BCCB'),
  corpo_f=dict(frente='h......h h......h h......h h......h h......h ........ ........ ........ ......K. ......J. ......I.'),
  perna=dict(fora='CDDC CDEC CDDC BCCB noon CDDC PQQP CDDC PQQP CDDC jkkj hiih', frente='COPQ COPP CNOP BCCD nopp CDEC PQQP CDEC PQQP CDDC jkkj ijkk',
    costas='CDDC BCDC CDDC BCCB mnnm BCCB OPPO BCCB OPPO BCCB hiih ghhg', dentro='BCCB BCCB BCCB ABBA mnnm BCCB OPPO BCCB OPPO BCCB hiih ghhg'),
  perna_f=dict(so=True, fora='CDDC CDEC BCCB', frente='CDDE CDED BCCD', costas='CDDC BCDC BCCB'))}

# ------------------------------------------------------------------ elfo: folha bordada em prata, capa da mata
_el = {
  'cabeca': dict(cima=CIMA, baixo=QUEIXO, lado=LONGO, costas=NUCA_L, frente='cdde dc44 cbb4 ds*4 c444 c443 3342 2344'),
  'cabeca+': dict(frente='.... HJK@', lado='........ HIIJIIJI .34..... ..34.... ...3.... ........ ........ ........', costas='.... HIJI'),
  'corpo': dict(cima='CDDC CDDC CDDC CDDC', baixo='BCCB BCCB BCCB BCCB',
    frente='CDQ4 CDoQ DEDn DEKD CDJK CDDJ BCDD ghij hipq PCDJ PBCJ OBCI', costas='CDDC CDDD BCDD BCCD BCCD ABCC ABBC ghhi hiio BCCD BCCC ABBB',
    lado='CDDC CDDC BCCB BCCB BCCB ABBA ABBA ghhg hiih OPPO OPPO NOON'),
  'corpo+': dict(frente='Dn....nD C......C', costas='Bcde Bcde ABcd ABCc ABCC ABBC ABBC ABBC ABBC AABC .ABC .nAB', lado='BCC. BC.. AB.. AB.. AB.. A... A... A... A...'),
  'braco': dict(cima='CDDC DEED DEED CDDC', baixo='2332 2332 2332 2332',
    fora='CDDC DEED CDDC noon OPPO PQQP OPPO hiih HJJH hiih 3443 2332', frente='CDDC DEED CDEC nopn OPQO PQQP OPPO hijh HKJH hijh 3443 2323',
    dentro='BCCB CDDC BCCB mnnm NOON OPPO NOON ghhg GIIG ghhg 2332 2222', costas='BCCB CDDC BCCB mnnm NOON OPPO NOON ghhg GIIG ghhg 2332 2222'),
  'braco+': dict(cima='CDDC DEED DEED CDDC', fora='DEFD CDEC .DC. ..C.', frente='DED. CD.. C...', costas='DEED CDDC .CB.'),
  'perna': dict(cima='BCCB BCCB BCCB BCCB', baixo='gggg gggg gggg gggg',
    fora='CDDC BCCB NOON NOON NOON MNNM hiih ijji hiih ghhg hiih gggg', frente='CDEI BCDI NOPO NOPO NOON MNNM hijh ijki hijh ghih hijh gggg',
    dentro='BCCB ABBA MNNM MNNM MNNM MMMM ghhg hiih ghhg gggg ghhg gggg', costas='BCCB ABCB NOON NOON MNNM MNNM ghhg hiih ghhg gggg ghhg gggg'),
  'perna+': dict(fora='CDDC BDCB .C.B', frente='CDEJ BCDJ .C.I', costas='BCCB ABCB .A.B')}
ELFO = {'m': _el, 'f': variar(_el,
  cabeca=dict(frente='cdde dcd4 c344 dx*4 cs@4 d~44 d34! c344'),
  cabeca_f=dict(cima='.... .cde .de. .ed. .de. .ed. .... ....', frente='.... HJK@ .... d... c... d... c... c...', lado='........ HIIJIIJI .34..cd. ..34.dc. .cd3..d. .dc..... .cd..... .bc.....'),
  corpo=dict(frente='34Q4 PQQQ PQQR CPQK CPJK COPJ BOPQ HIJK OPop CPQQ CPQR BOPQ', costas='3444 PQQQ PQQQ CPQQ CPPQ COPP BOOP HIJJ OPPn OPQQ OPPQ NOPP', lado='3443 OPPO OPPO CDDC CDDC BCCB BCCB HIIH CDDC CDDC CDDC BCCB'),
  corpo_f=dict(so=True, costas='.cde .cde .bcd .bcd ..cd ..cd ..HJ ..bc', frente='D......D CD....DC'),
  braco=dict(fora='CDDC DEED HIIH 3443 3443 PQQP PQQP PQQP OPPO HIIH 3443 2332', frente='CDDC DEED HJJH 3454 3443 PQRP PQQP PQQP OPPO HJKH 3443 2323',
    dentro='BCCB CDDC GHHG 2332 2332 OPPO OPPO OPPO NOON GHHG 2332 2222', costas='BCCB CDDC GHHG 2332 3333 OPPO OPPO OPPO NOON GHHG 2332 2222'),
  braco_f=dict(so=True, cima='CDDC DEED DEED CDDC', fora='DEED CDDC .... .... .... .... .... OPPO PQQP O..O', frente='DEED CDDC .... .... .... .... .... OPPO PQQP O..O', costas='CDDC BCCB .... .... .... .... .... NOON OPPO N..N'),
  perna=dict(fora='CDDC CDDC CDDC CPPC CPPC OPPO OPPO OPPO NOON HIIH hiih gggg', frente='CPQQ CPQR CPQQ CPQR COPQ COPQ BOPQ BOPP BNOP HIJK hijh gggg',
    dentro='OPPO OPPO NOON NOON NOON NOON MNNM MNNM MNNM GHHG gggg gggg', costas='CDPP CDPP COPP COPP COOP BOOP BNOP BNOP ANNO HIIJ ghhg gggg'),
  perna_f=dict(so=True, fora='CDDC BCCB .CC. .B..', frente='CD.. CD.. C...  C...'.replace('  ', ' ')))}

# ------------------------------------------------------------------ elfo sombrio: seda negra, ametista e prata da lua
_es = {
  'cabeca': dict(cima=CIMA, baixo=QUEIXO, lado=LONGO, costas=NUCA_L, frente='cdde dc34 c113 d*@3 c234 co32 2p31 1223'),
  'cabeca+': dict(cima='AABB ABBC ABCC BCC. BCC. BC.. CD.. D...', frente='D... C... C... B... B... A... A...', costas='BCCD BCCD BCCC ABCC ABBC ABBB AABB .AAB',
    lado='BBCCCCDD BCCDDDCC BCCDC... ABCC.... ABCB.... ABB..... AAB..... .AA.....'),
  'corpo': dict(cima='ghhg ghhg ghhg ghhg', baixo='BCCB BCCB BCCB BCCB',
    frente='hi23 iji3 ijOi hijO hipP hijq ghin GHIJ IHoq BCDo BCDn ABCn', costas='hiij hijj hiij ghii ghhi ghhi gghh GHII HIIJ BCCD BCCC ABBB',
    lado='hiih hiih ghhg ghhg ghhg gggg gggg GHHG HIIH BCCB BCCB ABBA'),
  'corpo+': dict(frente='DN....ND CO....OC B......B', costas='BCDD BCCD ABCC ABCD ABCC ABBC ABCC ABBC AABC ABAB A.AB ..A.', lado='CCD. BC.. AB.. AB.. AB.. A... AB.. A...'),
  'braco': dict(cima='hiih hiih hiih hiih', baixo='ghhg ghhg ghhg ghhg',
    fora='hiih ijji hiih noon BCCB CDDC BCCB HIIH IJJI HIIH hiih ghhg', frente='hiih ijji hiji nopn BCDB CDDC BCCB HJIH IpoI HJIH hiih 2323',
    dentro='ghhg hiih ghhg mnnm ABBA BCCB ABBA GHHG HIIH GHHG ghhg gggg', costas='ghhg hiih ghhg mnnm ABBA BCCB ABBA GHHG HIIH GHHG ghhg gggg'),
  'braco+': dict(cima='HIIH IJJI IJJI HIIH', fora='JKKJ HIIH OHHO N..N', frente='JKJH HIHG OH..', costas='HIIH GHHG N..N'),
  'perna': dict(cima='BCCB BCCB BCCB BCCB', baixo='gggg gggg gggg gggg',
    fora='BCCB CDDC BCCB BCCB ghhg HIIH IJJI HIIH hiih ghhg ghhg gggg', frente='BCDo BCDn CDDn BCCB hiih HIJH IJKI HJIH hijh NOON hijh gggg',
    dentro='BCCB ABBA ABBA ABBA gggg GHHG GHHG GHHG gggg gggg gggg gggg', costas='BCCB ABCB BCCB ABBA gggg GHHG HIIH GHHG ghhg gggg ghhg gggg'),
  'perna+': dict(fora='CDDC BCCB AB.B A...', frente='CD.. BCo. A.n.', costas='CDDC BCCB BA.B .A.A')}
SOMBRIO = {'m': _es, 'f': variar(_es,
  cabeca=dict(frente='cdde dcd4 c344 dx*3 c*@4 co44 d34p b344'),
  cabeca_f=dict(so=True, cima='.... .de. .ed. .de. .ed. .... .... ....', frente='.... OPQp ...P d... c... d... c... c...', lado='........ NOOOPOPO .34..cd. ..34.dc. .cd3..d. .dc..... .cd..... .bc.....', costas='.... NOPO .c.d .cde .cde .bcd ..cd ..bc'),
  corpo=dict(frente='34O4 B4p4 CD44 CDo4 CDEo hDpO ghiP HIJK OPop CDDE C4DE B3CD', costas='3444 3444 C344 CD34 CDDD hCDD ghhi HIJJ OPPn CDDD CDDC BCDC', lado='3443 BCCB CDDC CDDC BCCB hiih ghhg HIIH NOON CDDC CDDC BCCB'),
  corpo_f=dict(so=True, costas='.cde .cde .bcd .bcd ..cd ..cd ..bc ...c', frente='O......O DN....ND'),
  braco=dict(fora='3443 NOON 3443 3443 BCCB CDDC CDDC BCCB BCCB NOON 3443 2332', frente='3443 OPPO 3443 3454 BCDB CDDC CDpC BCCB BCCB NOPN 3443 2323',
    dentro='2332 MNNM 2332 2332 ABBA BCCB BCCB ABBA ABBA MNNM 2332 2222', costas='2332 MNNM 2332 3333 ABBA BCCB BCCB ABBA ABBA MNNM 2332 2222'),
  braco_f=dict(so=True, cima='NOON OPPO OPPO NOON', fora='OPPO N..N', frente='OPPO N..N', costas='NOON M..M'),
  perna=dict(fora='CDDC CDEC CDDC BCDC BCCB BCDB BCCB BCCB ABBA NOON hiih gggg', frente='C34D C34E C34D B34D o44n HiiH IjjI HIJH hijh NOPN hijh gggg',
    dentro='BCCB BCCB BCCB BCCB ABBA GHHG GHHG GHHG gggg MNNM gggg gggg', costas='CDDC BCDC CDDC BCDC BCCB BCDB BCCB ABCB ABBA NOON ghhg gggg'),
  perna_f=dict(so=True, fora='CDDC CDDC BCCB BCCB BCCB ABBA .BB. .A..', costas='CDDC CDCC BCCB BCCB ABCB ABBA .BA. .A..', frente='C... C..n B..n B..o B... A...'))}

# ------------------------------------------------------------------ goblin: sucata, frascos de veneno e narigão
_go = {
  'cabeca': dict(cima='2332 233b 23bc 23cc 23cd 23bc 233c 234c', baixo='1111 1111 1222 1222 1222 2333 2333 2333',
    lado='12222333 12233333 13323322 14432233 13322334 12222344 0112222x 00112223', frente='233c 2344 1123 1s*5 2@s5 3345 xtxt 1233', costas='122b 223c 233b 2332 1232 1221 1121 0111'),
  'cabeca+': dict(cima='.... ...b ..bc ...d ..cd ...d ..de ...d', frente='..cd ...c 344. .... ...5 ..45 ....', lado='........ 3....... 44...... 344..... .334.... ..2.....', costas='...c ..bd ...c'),
  'corpo': dict(cima='CDDC CDDC CDDC CDDC', baixo='ghhg ghhg ghhg ghhg',
    frente='CDDh34DC DhEO44EC ChOO34DC BDDh4DEC CEDh4OOB BDEhDOOB BCDC3CDB ghiijihg ijjJKhih CDCBDDCB CNODDECB BNOCCDBA',
    costas='CDDCDDDC DDOOCDEC CDOOCDDC CDDCChhC BCDDhDDB BCDhDDCB BChCCDCB ghhiihhg hiijjiih CDDCOODC BCDCOOCB ABBCCBBA', lado='CDDC BCDC BCCB BCCB BCCB ABBA ABBA ghhg hiih BCCB BCCB ABBA'),
  'corpo+': dict(frente='hh...... .ih..... ..pi.... ..o.ih.. ....qh.. ....p.ih .......h ........ .....qh. .....ph. .....oh.',
    costas='......hh .....hi. ....ih.. ...ih... ..ih.... .ih..... hh......'),
  'braco': dict(cima='CDDC CDDC CDDC CDDC', baixo='1221 1221 1221 1221',
    fora='CDDC CDDC BDCB B.CB'.replace('B.CB', 'B2CB') + ' 3443 3443 2332 ghhg 2332 ghhg 3443 2332', frente='CDDC CDEC BDCB 2C3B 3443 3454 2332 ghhg 2332 ghhg 3443 2t2t',
    dentro='BCCB BCCB BCCB 2B22 2332 2332 1221 gggg 1221 gggg 2332 1111', costas='BCCB BCCB BCCB B22B 2332 3333 1221 gggg 1221 gggg 2332 1111'),
  'braco_e+': dict(cima='HIIH IJJI IKJI HIIH', fora='IJJI HKIH HIIG G..G', frente='IJKI HIIH GH..', costas='HIIH GHKG G..G'),
  'perna': dict(cima='BCCB BCCB BCCB BCCB', baixo='1111 1111 1111 1111',
    fora='CDDC CDDC BOOB BOOB BCCB 2CB2 3443 3443 ghhg 2332 3443 2332', frente='CDDC CDEC CDDC BDCB B2CB 3443 3454 3443 ghhg 2332 3443 t3t3',
    dentro='BCCB BCCB BCCB BCCB ABBA 2AA2 2332 2332 gggg 1221 2332 1111', costas='BCCB CDDC BCCB BCCB BCB2 2332 2332 2332 gggg 1221 2332 1111')}
GOBLIN = {'m': _go, 'f': variar(_go,
  cabeca=dict(cima=CIMA, lado='bcddddcc bccddc33 13323322 14432233 b3322334 bc222344 bcb2222x abb12223', frente='cdde b344 2113 xs*5 2@s5 3~45 2xtx 1233', costas='bccd bcdd bccd bccd bbcc abbc abbc 1ab1'),
  cabeca_f=dict(so=True, cima='.... .cd. .de. .ee. .ed. .de. .... ....', frente='.cd. c... .... .... ...5 ...4', lado='......dc 3....cd. 44...... 344..... cd34.... dcd..... cd...... .c......', costas='.... .... c..d d... c..c b... ....'),
  corpo=dict(frente='C34443DC DD444EEC CEOO3DDC CDOOhDEC 2BDEhDB2 23322332 12344321 ghiijihg ijjJKhih CDCBDDCB CNODDECB BNOCCDBA', costas='CD3443DC DDO44DEC CDOODDDC BCDDhDDB 22CDhC22 12322321 12211221 ghhiihhg hiijjiih CDDCOODC BCDCOOCB ABBCCBBA', lado='CDDC BCDC BCCB BCCB 1221 2332 1221 ghhg hiih BCCB BCCB ABBA'),
  perna=dict(fora='CDDC BOOB BOOC B2CB 3443 3443 2332 2332 ghhg 2332 3443 2332', frente='CDDC CDEC BDCD 2C3B 3454 3443 2332 3443 ghhg 2332 3443 t3t3', costas='CDDC BCCB CBCB 2B2B 2332 2332 2332 2332 gggg 1221 2332 1111', dentro='BCCB BCCB BBCB 2AB2 2332 2332 1221 2332 gggg 1221 2332 1111'),
  perna_f=dict(fora='DEED C.DC C..B', frente='DEDD CD.C .C.B', costas='CDDC B.CB B..A'))}

# ------------------------------------------------------------------ meio-gigante: pedra, musgo, pele de urso e runas azuis
_mg = {
  'cabeca': dict(cima=CIMA, baixo='bccb bccb bccb cddc cddc cddc cddc cddc', costas=NUCA,
    lado='bcddddcc bccdddcc bccddc22 bbcc3233 abc32334 1b22bccd 11bbccdd 01abbccc', frente='cddd dc33 1bb2 2s*3 2234 b234 cdd1 bccd'),
  'cabeca+': dict(frente='.... .... 344. .... ...4 .... dee. cded', lado='........ ........ ........ ........ ........ ........ .....cdd .....bcd'),
  'corpo': dict(cima='2332 2332 2332 2332', baixo='BCCB BCCB BCCB BCCB',
    frente='23322332 34o33q43 3p4o4p43 23p3p342 122p1221 13322331 12322321 ghiHIihg hiIKJIih BCDjjDCB BCDijDCB ABChiCBA', costas='23322332 34411443 34311343 233o1332 12p11p21 122o1221 12211221 ghhiihhg hiijjiih BCCDDCCB BCCDDCCB ABBCCBBA',
    lado='1221 2332 2332 1221 1221 1221 1111 ghhg hiih BCCB BCCB ABBA'),
  'corpo+': dict(frente='NOPPPPON NOQOOQON MNO..ONM .M....M.', costas='NOPQQPON NOPPPPON MNOPPONM MNOOPONM .NONNON. .M.NM.M.', lado='NOPO NOON MNNM .M.N'),
  'braco': dict(cima='2332 2332 2332 2332', baixo='1221 1221 1221 1221',
    fora='2332 3443 3p43 3o43 2pp2 1221 ghhg hiih ghhg hiih 2332 1221', frente='2332 3443 3454 3443 2332 1221 ghhg hijh ghhg hijh 2332 1212',
    dentro='1221 2332 2332 2332 1221 1111 gggg ghhg gggg ghhg 1221 1111', costas='1221 2332 2332 2332 1221 1111 gggg ghhg gggg ghhg 1221 1111'),
  'braco_d+': dict(cima='NOPN OPQO OPQO NOPN', fora='OPQO NOPN MNON M.NM', frente='OPO. NOPN MN.. ', costas='NOON MNOM M.NM'),
  'braco_e+': dict(cima='nIJI IJKJ IJnI Hnoo'.replace('nIJI', 'VIJI').replace('IJnI', 'IJVI').replace('Hnoo', 'HVWI'), fora='JKJI IVJH HWVH GHHG', frente='JKJI VJIH WVHG', costas='IJVI HIVH GHHG'),
  'perna': dict(cima='1111 1111 1111 1111', baixo='gggg gggg gggg gggg',
    fora='BCCB CDDC BCCB ghhg 2332 1221 NOON OPPO NONO hiih NOON gggg', frente='BCDj CDEj BCDi hghh 2332 1221 OPPO PQPO ONOP hiih OPPO gggg',
    dentro='BCCB BCCB ABBA gggg 1221 1111 MNNM NOON MNMN ghhg MNNM gggg', costas='BCCB CDDC BCCB ghhg 2332 1221 MNNM NOON MNMN ghhg MNNM gggg'),
  'perna+': dict(fora='.... .... .... .... .... .... OPPO N.ON', frente='..jk ..jk ..ij ..h. .... .... OPQO O.PN', costas='.... .... .... .... .... .... NOON M.NM')}
GIGANTE = {'m': _mg, 'f': variar(_mg,
  cabeca=dict(baixo=QUEIXO, lado=LONGO, costas=NUCA_L, frente='cddd dcd3 cbb3 dx*3 cs@4 c~34 233! 1233'),
  cabeca_f=dict(so=True, frente='.... .... .... .... .... d... c... I...', lado='........ ........ ........ ........ .....cd. .....dc. .....cd. .....II.'),
  corpo=dict(frente='23322332 34433443 CDEDDEDC BCDhhDCB ABCDDCBA 2332o332 123oo321 ghiHIihg hiIKJIih BCDjjDCB BCDijDCB ABChiCBA', costas='23322332 34411443 BCDCCDCB BCCDDCCB 1ABBBBA1 122o1221 12211221 ghhiihhg hiijjiih BCCDDCCB BCCDDCCB ABBCCBBA', lado='1221 2332 BCCB BCCB ABBA 1221 1111 ghhg hiih BCCB BCCB ABBA'),
  corpo_f=dict(frente='NOPPPPON NOQHHQON M.cIIc.M ..dHHd.. ..c..c.. ..I..I..'),
  braco_e_f=None, braco_d_f=None, braco_f=dict(cima='NOPN OPQO OPQO NOPN', fora='OPQO NOPN M.NM', frente='OPPO NOPN M..N', costas='NOON M.NM'))}

DESENHOS = {'humano': HUMANO, 'anao': ANAO, 'gnomo': GNOMO, 'elfo': ELFO, 'elfo_sombrio': SOMBRIO, 'goblin': GOBLIN, 'meio_gigante': GIGANTE}

PELES = ['7a4038 a8634c cf8d6b eab391 f7d2b3 ffeedb', '693528 95543c bd7b56 dca27a f0c69f fce6cb', '4a2419 713d29 97593b bb7c55 d9a27a f0caa4', '2a1410 472419 673a28 8a553a ab7854 cda17b']
CASTANHO, PRETO, LOURO, RUIVO = '24130f 402418 613b25 855637 ab7a50 d0a678', '0d0a10 1b161c 2e272c 473d40 655a58 8b7f78', '5f3d1c 8f6428 bf923c e0ba5c f3dc8c fff5c6', '3f120c 6d2412 a0401c cb642c e88f4c f9c184'
AZUL, VERDE = ('2458a8', '6cb0ec'), ('2a7a48', '7ad08c'); MEL, CINZA = ('6a3a18', 'c08040'), ('4a5668', 'a0b0c0')
_hu = dict(couro='couro', metal='aco', destaque='ouro', pano2='pano_cru')
_aa = dict(couro='couro', metal='bronze', destaque='ouro', pano2='261b1c 3e2e2b 5a4539 79604b 9a7f63 bda483')
_gg = dict(couro='couro', metal='latao', destaque='ambar', pano2='pano_cru')
_ee = dict(couro='ancestral', metal='prata', destaque='ouro', pano2='38483e 5a705c 879d80 b3c6a2 d8e5c6 f5fae8')
_ss = dict(couro='0f0c14 1c1722 2d2634 443a4c 62566a 877a8e', metal='crepusculo', destaque='violeta', pano2='prata')
_bb = dict(couro='couro', metal='sucata', destaque='veneno', pano='2a1b16 493022 6e4a31 96693f bd8f5a dfba84', pelo='16111a 29202a 40333a 5c4b4a 7d6a60 a4917c')
_mm = dict(couro='couro', metal='pedra', destaque='runa', pano2='pelo'); MUSGO = {'V': '5f8c3a', 'W': '3d6a31'}
OG = {'s': 'ffe28a', 't': 'f4ead0'}
VARIACOES = {
 'humano': [(dict(_hu, pele=PELES[0], pelo=CASTANHO, pano='pano_azul'), AZUL), (dict(_hu, pele=PELES[1], pelo=PRETO, pano='10281f 1d4430 2f6443 4c875a 7bad7c b4d3a4'), MEL),
            (dict(_hu, pele=PELES[2], pelo=LOURO, pano='pano_verm'), VERDE), (dict(_hu, pele=PELES[3], pelo=RUIVO, pano='20222e 353a4a 50586a 717b8c 98a2ae c6ccd0'), CINZA)],
 'anao': [(dict(_aa, pele='7a3a30 a85c46 d08865 ebaf8a f8d0ae ffecd6', pelo=RUIVO, pano='pano_verm'), AZUL), (dict(_aa, pele=PELES[1], pelo=CASTANHO, pano='pano_azul'), MEL),
          (dict(_aa, pele=PELES[2], pelo=PRETO, pano='1f2027 34363f 4f525b 70747a 959a9a bfc2bc'), VERDE), (dict(_aa, pele=PELES[3], pelo=LOURO, pano='1b2a1a 2f4527 4a6636 6c8a48 98ae68 c8d496'), MEL)],
 'gnomo': [(dict(_gg, pele=PELES[0], pelo=RUIVO, pano='1e0f33 3a1d5c 5b3189 7d4bb3 a479d4 cfaef0'), AZUL), (dict(_gg, pele=PELES[1], pelo=LOURO, pano='pano_azul'), VERDE),
           (dict(_gg, pele=PELES[2], pelo='54546a 80809a acacc0 d0d0dc ececf0 ffffff', pano='pano_verm'), MEL), (dict(_gg, pele=PELES[3], pelo=CASTANHO, pano='0c2a2a 14474a 20696a 379088 6bb8a6 aedcc6'), AZUL)],
 'elfo': [(dict(_ee, pele=PELES[0], pelo=LOURO, pano='0f2a24 1b4436 2b6347 44865a 73ad74 b2d69c'), VERDE), (dict(_ee, pele=PELES[0], pelo='4d5470 7a84a0 a9b3c8 d0d8e4 ecf1f6 ffffff', pano='0c2838 14455a 20677c 38909e 6cbac0 aee0dc'), AZUL),
          (dict(_ee, pele=PELES[1], pelo=CASTANHO, pano='2a1a14 4a2f1e 6e4a2a 966c3c bf9858 e2c688'), ('6a3aa8', 'b48cf0')), (dict(_ee, pele=PELES[2], pelo=PRETO, pano='1f1540 352660 513f8a 735fb0 9f8cd2 d0c2ee'), ('b87a14', 'ffd060'))],
 'elfo_sombrio': [(dict(_ss, pele='2a2140 453a5e 655880 8a7ca3 b0a2c3 d6cbe2', pelo='5d5c7c 8a89a8 b4b4cc d7d7e6 f0f0f8 ffffff', pano='0c0a16 17132a 261f42 3a3062 574a88 8474b4'), ('d02848', 'ff8a9a')),
          (dict(_ss, pele='1f1c30 353048 504a66 716a88 978fac c2bbd0', pelo='4a3a6c 70589a 9a80c4 c0a8e0 dfd0f2 f8f0ff', pano='0a0c14 141824 222838 353e50 525e70 7e8a98', destaque='flor'), ('b040c8', 'f0a0ff')),
          (dict(_ss, pele='332a44 54476a 7a6a92 a292b6 c8bad6 e8e0f0', pelo='0c0a14 1a1626 2c263e 443c5a 645a7c 8e84a6', pano='1c0812 340f1e 54182c 7a2840 a44858 cc7c80', destaque='sangue'), ('d8a020', 'ffe070')),
          (dict(_ss, pele='1a1a2c 2c2d46 454765 646788 898cac b4b7cc', pelo='3a0c1c 641630 942846 c04460 e07684 f8b4b4', pano='0c1220 16203a 233258 364a7a 5870a0 8aa0c4', destaque='cristal'), ('28b088', '90ffd0'))],
 'goblin': [(dict(_bb, pele='1f2a10 37491a 567026 7c9a36 a7c24f d3e28a', pano2='330d1f 5a1426 8a2030 b83a3a d9654f f0a07a'), ('c8401c', 'ffb040', OG)), (dict(_bb, pele='14281a 234428 38663a 558a4c 80b06a b8d69c', pano='23241a 3c3d2a 5a5c3e 7e8056 a4a676 cccda0', pano2='1d2a5e 2b458c 4169b4 6d98d4 8ab0de a9cbee'), ('d86018', 'ffc850', OG)),
            (dict(_bb, pele='33300e 565018 7f7826 aba23a d0c85c eee89a', pano='2e1512 502018 7a3322 a44e30 c97848 e8ac74', pano2='1b4d38 31754a 5c9f47 7ab050 98c557 d8ea8c'), ('a81c28', 'ff7060', OG)), (dict(_bb, pele='1c2a26 30463e 4a6858 6c8c74 98b296 c8d8bc', pelo='4c4a52 74727a 9c9a9e c0bebe dcdad6 f6f4ee', pano='1c241c 303c2c 4a5a40 687a56 8e9e74 bac49c', pano2='bambu'), ('c8401c', 'ffb040', OG))],
 'meio_gigante': [(dict(_mm, pele='4f2c26 7a4a3a a26e54 c49474 dfb896 f4dcc0', pelo='1a1216 30221f 4c372c 6c5140 90705a b89a80', pano='1c2028 2e3542 47505f 66707e 8a939c b3b9bb'), ('2c1a12', '8a5c38', MUSGO)), (dict(_mm, pele=PELES[2], pelo=RUIVO, pano='2a1b16 493022 6e4a31 96693f bd8f5a dfba84', destaque='brasa'), ('2c5c94', '80b8e8', MUSGO)),
            (dict(_mm, pele='38302e 5a4f48 807268 a5978a c6baaa e4dccc', pelo=PRETO, pano='2e1218 501e24 782f30 9c4a40 c07460 e0a88c'), ('2c1a12', '8a5c38', MUSGO)), (dict(_mm, pele=PELES[3], pelo=LOURO, pano='1b2413 303d1d 4d5a2a 6d7a3a 929c55 bcc283', destaque='ambar'), ('4a6a38', '98c078', MUSGO))],
}
