# python3 peins.py travaux.json : [{out,w,h,seed,p,im:[...],pas}]. Le dessin se fait ici, rien ne sort de la machine.
import sys,json,time,gc,torch
from PIL import Image
from diffusers import Flux2KleinPipeline
torch.set_num_threads(4); J=json.load(open(sys.argv[1])); D='/tmp/s/klein'; t=time.time()
a=Flux2KleinPipeline.from_pretrained(D,transformer=None,vae=None,torch_dtype=torch.bfloat16)
E={}
with torch.inference_mode():
    for j in J:
        if j['p'] not in E: E[j['p']]=a.encode_prompt(prompt=j['p'],device='cpu')[0]
del a; gc.collect(); print('texte',round(time.time()-t),flush=True)
b=Flux2KleinPipeline.from_pretrained(D,text_encoder=None,tokenizer=None,torch_dtype=torch.bfloat16); b.set_progress_bar_config(disable=True); print('charge',round(time.time()-t),flush=True)
for j in J:
    t=time.time(); im=[Image.open(x).convert('RGB') for x in j.get('im',[])]
    with torch.inference_mode(): r=b(prompt_embeds=E[j['p']],image=im or None,width=j['w'],height=j['h'],num_inference_steps=j.get('pas',4),guidance_scale=1.0,generator=torch.Generator().manual_seed(j['seed'])).images[0]
    r.save(j['out']); print(j['out'],round(time.time()-t),'s',flush=True)
