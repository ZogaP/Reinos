import sys, importlib; sys.path.insert(0,'.')
from PIL import Image
from reinos_studio import render as R
ids=sys.argv[2:]; n=len(ids); T=340; o=Image.new('RGB',(T*n,T*2))
for i,k in enumerate(ids):
    q=R.carregar(f'../models/{k}.json',f'../textures/{k}.png')
    for j,c in enumerate((R.camera(0,0),R.camera(-35,20))): o.paste(R.desenhar(q,(T,T),c,ss=2,fundo=('3b4a5c','1c222c'),persp=.008*j).convert('RGB'),(T*i,T*j))
o.save(sys.argv[1])
