from assise import *
im=Image.open('g/zd_genou.png').convert('RGB'); a=np.array(im).astype(float); T=im.size
MAIN=[(221,163),(219,175),(206,200),(201,220),(198,240),(194,258),(186,275),(170,291),(160,307),(158,319),(164,325),(180,317),(200,299),(214,281),(222,265),(216,282),(200,308),(180,332),(174,348),(181,358),(191,353),(208,331),(218,318),(207,338),(197,355),(204,368),(215,358),(226,342),(224,353),(231,364),(241,354),(257,330),(269,300),(281,275),(293,251),(302,275),(309,298),(320,307),(331,300),(323,275),(321,250),(322,228),(315,200),(308,158)]
MAN=[(173,-5),(180,154),(200,161),(221,165),(250,168),(285,165),(308,161),(319,155),(324,-5)]
H,W=T[1],T[0]; yy,xx=np.mgrid[:H,:W]
# l'habit repeint, doux : ombre à gauche, crème à droite, le genou en lumière
x0=150+18*np.sin(yy/140); t=np.clip((xx-x0+60)/110,0,1)[...,None]; t=t*t*(3-2*t)
r=np.array([172,154,208.])*(1-t)+np.array([250,230,203.])*t; g=np.exp(-(((xx-300)/60)**2+((yy-250)/90)**2))[...,None]; r=r*(1-.35*g)+np.array([255,240,200.])*.35*g
rob=np.array(masque(T,[(-5,-5),(320,-5),(318,155),(343,215),(340,292),(310,368),(306,517),(-5,517)],.6))[...,None]/255.
a=a*(1-rob)+r*rob
mm=masque(T,MAIN,.5); omb=Image.new('L',T,0); omb.paste(mm,(-13,14)); s2=masque(T,MAN,.5); o2=Image.new('L',T,0); o2.paste(s2,(-14,8)); omb=np.maximum(np.array(omb),np.array(o2)); omb=np.array(Image.fromarray(omb).filter(ImageFilter.GaussianBlur(5)))[...,None]/255.*.62*rob
a=a*(1-omb)+np.array([150,120,178.])*omb
im0=np.array(im).astype(float)
for m in (s2,mm): m=np.array(m)[...,None]/255.; a=a*(1-m)+im0*m
o=Image.fromarray(a.clip(0,255).astype('uint8')); k=4;c=Image.new('RGBA',(W*k,H*k));d=ImageDraw.Draw(c); from gomme import lisse
d.line([(x*k,y*k) for x,y in lisse([(201,220),(198,240),(194,258),(186,275),(170,291),(162,304)])[14:14*5]],fill=(8,4,10,255),width=9,joint='curve')
o=o.convert('RGBA');o.alpha_composite(c.resize(T,Image.LANCZOS)); o.convert('RGB').save('g/ze_genou.png'); o=o.convert('RGB')
# dans l'image entière : la main ouverte sur le genou
b=Image.open('e_incline.png').convert('RGB'); A=np.array(b).astype(float)
z=np.array(masque(b.size,[(255,400),(284,398),(290,408),(311,419),(324,409),(326,420),(316,440),(304,456),(280,460),(256,450)],.6))[...,None]/255.
# colonnes de l'habit, prises plus bas
src=np.repeat(A[470:471],640,0); A=A*(1-z)+src*z
e=.31; hand=Image.fromarray(im0.astype('uint8')).convert('RGBA'); hand.putalpha(mm); hand.alpha_composite(Image.new('RGBA',T)); hc=Image.new('RGBA',T); hc.paste(hand,(0,0)); hc.alpha_composite(c.resize(T,Image.LANCZOS)) ; hc=hc.crop((150,150,340,375)); w,h=hc.size; hc=hc.resize((round(w*e*1.02),round(h*e)),Image.LANCZOS).rotate(-12,expand=True,resample=Image.BICUBIC)
R=Image.fromarray(A.clip(0,255).astype('uint8')).convert('RGBA'); px,py=253,402
L=Image.new('RGBA',R.size); L.alpha_composite(hc,(px,py)); q=np.array(L); 
# la manche reste devant
mask=np.array(masque(R.size,[(284,405),(290,408),(300,414),(311,419),(319,412),(322,408),(345,420),(345,520),(230,520),(230,410),(280,404)],.4))/255.; q[...,3]=(q[...,3]*mask).astype('uint8')
sh=Image.fromarray(q).getchannel('A'); S=Image.new('RGBA',R.size,(120,80,140,0)); t2=Image.new('L',R.size,0); t2.paste(sh,(-3,4)); S.putalpha(t2.filter(ImageFilter.GaussianBlur(2)).point(lambda v:int(v*.4)))
jambe=np.array(masque(R.size,[(200,300),(301,300),(302,600),(200,600)],.5))/255.; s4=np.array(S); s4[...,3]=(s4[...,3]*jambe).astype('uint8'); R.alpha_composite(Image.fromarray(s4)); R.alpha_composite(Image.fromarray(q)); R.convert('RGB').save('h_incline.png')
V=Image.new('RGB',(1500,700)); V.paste(o.crop((110,120,350,400)).resize((600,700)),(0,0)); V.paste(R.convert('RGB').crop((200,300,400,440+60)).resize((700,700),3),(610,0)); V.save('v5.png')
