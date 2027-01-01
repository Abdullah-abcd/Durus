from PIL import Image
S=2.25
def efface(px,x0,x1,y0,y1):
    for y in range(int(y0*S),int(y1*S)):
        a,b=px[int(x0*S)-1,y],px[int(x1*S),y]
        for x in range(int(x0*S),int(x1*S)):
            t=(x-int(x0*S)+1)/(int(x1*S)-int(x0*S)+1); px[x,y]=tuple(round(a[i]*(1-t)+b[i]*t) for i in range(3))
for f,zones in [("page2/sidibou-b.webp",[(103,120,343,386),(358,372,403,434)]),("page2/chefchaouen-b.webp",[(146,167,416,446)])]:
    im=Image.open(f).convert("RGB"); px=im.load()
    for z in zones: efface(px,*z)
    im.save(f,quality=90,method=6)
im=Image.open("page2/oasis-b.webp").convert("RGB")
if not getattr(im,"done",0): im.crop((int(20*S),int(22*S),int(492*S),int(876*S))).resize((1152,2052),Image.LANCZOS).save("page2/oasis-b.webp",quality=90,method=6)
