import json,sys,time
from stable_diffusion_cpp import StableDiffusion
jobs=json.load(open(sys.argv[1]))
s=StableDiffusion(diffusion_model_path="m/dit.gguf",llm_path="m/llm.gguf",vae_path="m/ae.safetensors",n_threads=4,vae_decode_only=True,diffusion_flash_attn=True,verbose=False)
for j in jobs:
    t=time.time()
    im=s.generate_image(prompt=j["p"],width=j.get("w",576),height=j.get("h",1024),sample_steps=j.get("steps",8),cfg_scale=1.0,seed=j.get("seed",11))[0]
    im.save(j["out"]); print(j["out"],round(time.time()-t),"s",flush=True)
