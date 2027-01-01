from assise import *
im=Image.open('g/zd_doua.png').convert('RGB'); s=640/900
G=[(x-500,y) for x,y in [(712,578),(735,560),(743,520),(738,440),(738,400),(750,360),(765,295),(795,250),(825,205),(838,197),(849,207),(860,190),(872,185.5),(886,192),(894,210),(893,235),(901,225.5),(912,228),(917.5,245),(906,290),(891,340),(890,430),(908,390),(925,357),(940,346.5),(951,350),(950.5,410),(926,470),(891,531),(846,570),(826,630),(790,608),(740,585)]]
G=[(x*s,y*s) for x,y in G]; M=masque(im.size,G,.5); a=np.array(im).astype(float)
AX=im.size[0]/2
# le fond derrière les mains
big=np.array(M.filter(ImageFilter.MaxFilter(25)).filter(ImageFilter.GaussianBlur(1)))/255.; big=np.maximum(big,big[:,::-1]); 
x0,x1=int(232*s),int(668*s); L=a[:,x0:x0+1];R=a[:,x1:x1+1]; t=np.linspace(0,1,x1-x0+1)[None,:,None]; f=a.copy(); f[:,x0:x1+1]=L*(1-t)+R*t
for u,v,c in ((300,436,437),(464,600,463)):
    yy=slice(int(490*s),int(665*s)); f[yy,int(u*s):int(v*s)]=a[yy,int(c*s)][:,None]
    big[yy,int(u*s):int(v*s)]=1
# garder les manches
man=np.array(masque(im.size,[(x*s,y*s) for x,y in [(200,578),(250,583),(300,615),(331,652),(300,720),(250,905),(0,905)]],.5))/255.; man=np.maximum(man,man[:,::-1])
B=a*(1-big[...,None])+f*big[...,None]; B=B*(1-man[...,None])+a*man[...,None]
h=im.convert('RGBA'); h.putalpha(M); px=int(278*s); W=h.size[0]
fl=Image.new('RGBA',(W,W)); fl.paste(h.transpose(Image.FLIP_LEFT_RIGHT),(2*px-W,0)); fl=fl.rotate(-24,center=(px,int(600*s)),resample=Image.BICUBIC,translate=(int(-14*s),int(34*s)))
o=Image.fromarray(B.clip(0,255).astype('uint8')).convert('RGBA'); 
o.alpha_composite(fl); o.alpha_composite(fl.transpose(Image.FLIP_LEFT_RIGHT))
m2=np.array(o.convert('RGB')).astype(float); m2=m2*(1-man[...,None])+a*man[...,None]
o=Image.fromarray(m2.clip(0,255).astype('uint8')); o.save('g/ze_doua.png'); o.resize((900,900)).save('v5.png')
