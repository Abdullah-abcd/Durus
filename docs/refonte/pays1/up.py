from PIL import Image
from stable_diffusion_cpp import StableDiffusion
im=Image.open("sidibou.png").convert("RGB"); px=im.load()
for x0,x1,y0,y1 in [(398,415,297,334),(127,144,334,363)]:
    for y in range(y0,y1):
        a,b=px[x0-1,y],px[x1,y]
        for x in range(x0,x1):
            t=(x-x0+1)/(x1-x0+1); px[x,y]=tuple(round(a[i]*(1-t)+b[i]*t) for i in range(3))
im.save("sidibou-net.png")
u=StableDiffusion(upscaler_path="m/up.pth",n_threads=4,verbose=False)
for k,src in [("sidibou","sidibou-net.png"),("riad","riad.png")]:
    r=u.upscale(Image.open(src).convert("RGB"))
    r=r[0] if isinstance(r,list) else r
    r.resize((1152,2052),Image.LANCZOS).save(f"page/{k}.webp",quality=90,method=6); print(k,flush=True)
