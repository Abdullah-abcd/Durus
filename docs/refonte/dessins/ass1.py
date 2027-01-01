from assise import *
def lignes(a,x,poly,flou=.7):
    m=np.array(masque((640,640),poly,flou))/255.; c=np.repeat(a[:,x:x+1],640,1).astype(float); return (a*(1-m[...,None])+c*m[...,None]).astype('uint8')
LAV=(186,155,205)
def bas(a,px=172,ech=.33):
    # le pied du fond effacé ; celui de devant, à plat, devient le pied gauche sous lui
    a=lignes(a,132,[(150,540),(154,518),(186,512),(203,500),(207,509),(201,513),(188,527),(170,532.5),(158,536),(152,541)])
    im=Image.fromarray(a).convert('RGBA')
    # ombre sur le pied gauche
    o=Image.new('RGBA',im.size,(40,10,60,0));m=masque(im.size,[(144,556),(150,542),(168,535),(188,529),(203,513),(218,520),(217,558),(150,559)],1);o.putalpha(m.point(lambda v:int(v*.14)));im.alpha_composite(o)
    f=pied(ech,(.93,.78,.86)); im.alpha_composite(f,(px,563-f.size[1]))
    # le bas de l'habit couvre la cheville : bord net à gauche, fondu dans l'habit à droite, deux plis
    X=px+ech*182;Y=563-f.size[1]
    from gomme import lisse
    p=lisse([(X-7,Y-4),(X-1,Y+8),(X+4,Y+30),(X+3,Y+62),(X+2,566),(X+40,567.5),(X+95,569),(X+100,Y+52),(X+62,Y+22),(X+24,Y+2)])
    yy,xx=np.mgrid[:640,:640]; m=np.array(masque(im.size,p,.5))/255.
    u=(xx-X)/95.; fade=np.clip(1.25-1.25*np.clip(u,0,1)**1.1,0,1)*np.clip((yy-(Y-6)+ (xx-X)*-.18)/9.,0,1)
    base=np.array([190,160,208.]); omb=np.array([160,128,188.]); cl=np.array([206,180,216.])
    v=(yy-Y)/80.; t=np.exp(-((u-.10)/.10)**2)*.8; r=np.exp(-((u-.34-.25*v)/.09)**2)*.55
    c=base*(1-t[...,None]*.6)+cl*t[...,None]*.6; c=c*(1-r[...,None])+omb*r[...,None]
    q=np.dstack([c,255*m*fade]).clip(0,255).astype('uint8'); im.alpha_composite(Image.fromarray(q,'RGBA'))
    k=4;c=Image.new('RGBA',(640*k,640*k));d=ImageDraw.Draw(c); lg=p[:14*4]
    d.line([(x*k,y*k) for x,y in lg],fill=(28,16,40,255),width=6,joint='curve'); d.line([((X+2)*k,566*k),((X+40)*k,567.6*k),((X+75)*k,568.4*k)],fill=(28,16,40,255),width=6)
    ht=lisse([(X-7,Y-4),(X+4,Y-1),(X+16,Y+6),(X+30,Y+17),(X+40,Y+27),(X+40,Y+27)])[:14*4]; d.line([(x*k,y*k) for x,y in ht],fill=(70,48,96,210),width=5,joint='curve')
    im.alpha_composite(c.resize((640,640),Image.LANCZOS)); return im
if __name__=='__main__':
    im=bas(np.array(Image.open('e_assis.png').convert('RGB'))); im.convert('RGB').save('h_assis.png'); im.crop((120,420,460,610)).resize((1360,760),3).convert('RGB').save('v5.png')
