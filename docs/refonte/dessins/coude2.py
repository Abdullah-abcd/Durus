from assise import *
im=Image.open('g/za_coude.png').convert('RGB').resize((640,640),3); T=(640,640)
# avant-bras et main de za_coude (repère 640)
A=[(200,255),(260,266),(330,275),(383,274),(420,256),(446,249),(470,256),(500,258),(511,268),(505,284),(485,284),(530,302),(560,318),(567,334),(556,346),(530,356),(520,378),(492,396),(450,388),(410,376),(383,356),(330,366),(260,380),(165,388),(180,330)]
s=im.convert('RGBA'); s.putalpha(masque(T,A,.5))
bg=Image.new('RGBA',T,(33,31,88,255)); C=Image.new('RGBA',T)
g=Image.new('RGBA',(1400,1400)); g.paste(s,(700-190,700-325)); g=g.rotate(42,resample=Image.BICUBIC); C.alpha_composite(g.crop((700-290,700-440,700-290+640,700-440+640)))
k=4; c=Image.new('RGBA',(640*k,640*k)); d=ImageDraw.Draw(c); from gomme import lisse
P=lambda l:[(x*k,y*k) for x,y in l]
br=lisse([(40,215),(120,250),(200,330),(262,372),(330,395),(362,430),(355,480),(318,512),(268,515),(215,490),(130,430),(20,360),(-60,300),(-60,180)])
d.polygon(P(br),fill=(238,160,112,255)); d.line(P(br)+P(br)[:1],fill=(18,10,20,255),width=11,joint='curve')
omb=lisse([(355,480),(318,511),(268,514),(215,489),(130,429),(20,359),(-40,310),(40,335),(140,390),(230,440),(300,455)]); d.polygon(P(omb),fill=(208,104,98,255))
bras=c.resize(T,Image.LANCZOS); bg.alpha_composite(C); bg.alpha_composite(bras)
# l'avant-bras repasse devant à la jointure
q=np.array(C); q[...,3]=(q[...,3]*(np.array(masque(T,[(300,300),(640,0),(640,640),(345,440)],10))/255.)).astype('uint8'); bg.alpha_composite(Image.fromarray(q))
c=Image.new('RGBA',(640*k,640*k)); d=ImageDraw.Draw(c)
m=lisse([(-20,120),(70,190),(150,225),(175,260),(140,330),(95,420),(60,425),(-20,370)]); d.polygon(P(m),fill=(236,226,238,255)); d.line(P(m)+P(m)[:1],fill=(18,10,20,255),width=10,joint='curve')
bg.alpha_composite(c.resize(T,Image.LANCZOS)); bg.convert('RGB').save('g/zc_coude.png'); bg.convert('RGB').save('v5.png')
import json; json.dump([dict(out='g/ze_coude.png',w=640,h=640,seed=5,im=['g/zc_coude.png'],p='Clean this rough collage into one finished illustration, keep exactly the same composition. One bare bent arm: the upper arm comes down from the white rolled sleeve at the left, the round pointed elbow is at the bottom in the center, the forearm rises to the right and the hand with five fingers is at the top right. Continuous natural skin, one single arm, a clear elbow with a soft fold. Clear water runs along the forearm down to the elbow and drips from the elbow in light blue drops. Thin dark outlines, soft cel shading, warm light from the right, plain deep indigo background. No head, no text.')],open('k8.json','w'))
