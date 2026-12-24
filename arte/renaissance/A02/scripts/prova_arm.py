import sys; sys.path.insert(0,'.')
from PIL import Image
from reinos_studio import render as R, boneco as B, armadura as A, exportar as X
from reinos_studio.colecao.armaduras import CONJUNTOS, ITENS
SK={'humano':'humano_m_v01','anao':'anao_m_v01','elfo':'elfo_f_v01','tritao':'tritao_m_v01'}
o=Image.new('RGB',(400*4,480*2+400))
for i,(k,c) in enumerate(CONJUNTOS.items()):
    t1,t2=A.camada(c['c1'],c['rampas']),A.camada(c['c2'],c['rampas'])
    q=B.jogador(f"../../../skins/reinos_{SK[c['raca']]}.png",'segurar'); A.vestir(q,B.poses('segurar'),t1,t2)
    for j,y in enumerate((205,30)): o.paste(R.desenhar(q,(400,480),R.camera(y,10),foco=(0,16,0),escala=12,ss=2,fundo=('46566a','1d232c')).convert('RGB'),(400*i,480*j))
    m=ITENS[i](); m.fechar(); o.paste(R.desenhar(R.quads_mc(X.mcjson(m,'x'),m.tex),(400,400),R.camera(-30,15),ss=2,persp=.008,fundo=('3b4a5c','1c222c')).convert('RGB'),(400*i,960)); print(m.id,len(m.el))
o.save(sys.argv[1])
