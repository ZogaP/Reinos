import sys, math; sys.path.insert(0,'.')
from PIL import Image
from reinos_studio import render as R, exportar as X, rig as G
from reinos_studio.colecao.criaturas import ITENS
o=Image.new('RGB',(430*4,430*3))
for i,f in enumerate(ITENS):
    m=f(); m.fechar(); lo,hi=m.limites(); print(m.id,len(m.el),m.T,lo.round(1),hi.round(1))
    for j,(c,k) in enumerate(((R.camera(-35,18),{}),(R.camera(145,18),{}),(R.camera(-60,12),dict(fase=1.5,amp=1,t=3,atacando=i==0)))):
        M=G.matrizes(m,**k); q=[]
        for b in m.ossos: q+=R.quads_mc(X.mcjson(m,'x',osso=b.nome),m.tex,M[b.nome])
        o.paste(R.desenhar(q,(430,430),c,ss=2,persp=.004,fundo=('46566a','1d232c'),sombra=True).convert('RGB'),(430*i,430*j))
o.save(sys.argv[1])
