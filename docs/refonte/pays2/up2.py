from PIL import Image
from stable_diffusion_cpp import StableDiffusion
u=StableDiffusion(upscaler_path="m/up.pth",n_threads=4,verbose=False)
for k in ["chefchaouen","oasis","sidibou","riad"]:
    r=u.upscale(Image.open(k+"-b.png").convert("RGB"))
    r=r[0] if isinstance(r,list) else r
    r.resize((1152,2052),Image.LANCZOS).save(f"page2/{k}-b.webp",quality=90,method=6); print(k,flush=True)
