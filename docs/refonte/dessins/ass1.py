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
    # le bas de l'habit couvre la cheville
    k=4;c=Image.new('RGBA',(640*k,640*k));d=ImageDraw.Draw(c);X=px+ech*182;Y=563-f.size[1]
    p=[(X-6,Y-3),(X+1,Y+14),(X+4,Y+36),(X+2,566),(X+44,567),(X+64,556),(X+50,Y+44),(X+28,Y+14),(X+8,Y+0)]
    from gomme import lisse
    d.polygon([(x*k,y*k) for x,y in p],fill=LAV+(255,))
    d.line([(x*k,y*k) for x,y in [p[0],p[1],p[2],p[3]]],fill=(28,16,40,255),width=6,joint='curve')
    q=[(X-6,Y-3),(X+8,Y+0),(X+28,Y+14),(X+50,Y+44),(X+64,556)]
    d.line([(x*k,y*k) for x,y in q],fill=(120,88,150,255),width=5,joint='curve')
    d.line([((X+2)*k,566*k),((X+44)*k,567.3*k)],fill=(28,16,40,255),width=6)
    im.alpha_composite(c.resize((640,640),Image.LANCZOS)); return im
if __name__=='__main__':
    im=bas(np.array(Image.open('e_assis.png').convert('RGB'))); im.convert('RGB').save('h_assis.png'); im.crop((120,420,460,610)).resize((1360,760),3).convert('RGB').save('v5.png')
