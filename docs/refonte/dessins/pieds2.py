from ass1 import *
def fait(n,col,zone,px,ech,t,bord):
    a=lignes(np.array(Image.open(f'e_{n}.png').convert('RGB')),col,zone,.5); im=Image.fromarray(a).convert('RGBA')
    f2=pied(ech,tuple(v*.8 for v in t)); f=pied(ech,t); y=561-f.size[1]
    c=Image.new('RGBA',im.size); c.alpha_composite(f2,(px+5,y-5)); c.alpha_composite(f,(px,y))
    ar=np.array(c).astype(float); ar[...,3]*=np.array(masque(im.size,bord,.4))/255.; im.alpha_composite(Image.fromarray(ar.astype('uint8'))); im.convert('RGB').save(f'h_{n}.png'); return im
H=[(0,0),(163,0),(163,480)]
A=fait('prosterne',102,[(103,565),(103,546),(110,540),(122,520),(134,500),(142,488),(152,488),(160,500),(158.8,515),(158.5,530),(160,545),(161,552),(120,561)],117,.27,(1.0,.92,.88),[(0,0),(161.5,0),(161,500),(159.3,515),(159,530),(161,546),(165,562),(165,640),(0,640)])
B=fait('leve',134,[(140,565),(140,545),(160,530),(178,505),(180,480),(195,465),(212,468),(229,483),(226.5,495),(227,510),(230,526),(231,535),(180,560)],171,.345,(.92,.76,.84),[(0,0),(230,0),(230,484),(227.3,495),(228,510),(231,526),(238,562),(238,640),(0,640)])
S=Image.new('RGB',(1600,700)); S.paste(A.convert('RGB').crop((80,450,280,620)).resize((800,680),3),(0,0)); S.paste(B.convert('RGB').crop((120,440,320,610)).resize((800,680),3),(800,0)); S.save('v5.png')
