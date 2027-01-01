from PIL import Image,ImageDraw,ImageFilter
import numpy as np
P=Image.open('g/zd_pied.png').convert('RGB')
def masque(size,poly,flou=.7,k=4):
    m=Image.new('L',(size[0]*k,size[1]*k),0);ImageDraw.Draw(m).polygon([(x*k,y*k) for x,y in poly],fill=255);return m.resize(size,Image.LANCZOS).filter(ImageFilter.GaussianBlur(flou))
PIED=[(135,175),(148,160),(165,156),(190,165),(225,175),(262,172),(280,166),(292,210),(299,256),(268,268),(238,292),(216,322),(204,350),(214,372),(212,398),(190,408),(174,418),(160,414),(130,411),(117,398),(116,378),(119,350),(122,300),(126,240),(128,200)]
def pied(ech,teinte):
    a=np.array(P).astype(float)*np.array(teinte); im=Image.fromarray(a.clip(0,255).astype('uint8')).convert('RGBA'); im.putalpha(masque(P.size,PIED,.6)); im=im.crop((110,150,304,424)); w,h=im.size
    return im.resize((round(w*ech),round(h*ech)),Image.LANCZOS)
