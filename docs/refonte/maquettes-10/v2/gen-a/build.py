import re,base64,subprocess,os,sys,io,cv2,numpy as np
os.chdir('/tmp/gena');FD='fonts'
lib=open('src/lib.js').read()
def img(n,w,q,dark=1.,sat=1.,crop=None):
    im=cv2.imread(SRC[n]).astype(np.float32)
    if n=='ville':
        h=im.shape[0];ciel=(np.abs(im-im[4,4]).max(-1)<16)&(np.arange(h)[:,None]<h*.25);ciel=cv2.GaussianBlur(ciel.astype(np.float32),(0,0),.8)[...,None]
        t=np.linspace(0,1,int(h*.2));g=np.zeros_like(im);g[:len(t)]=(np.array([92,52,34])*(1-t[:,None])+np.array([96,128,206])*t[:,None])[:,None];im=im*(1-ciel)+g*ciel
        r=np.random.RandomState(1);im*=1+.05*cv2.GaussianBlur(r.randn(*im.shape[:2]).astype(np.float32),(0,0),1.2)[...,None]*3
    if crop: h=im.shape[0];im=im[int(h*crop[0]):int(h*crop[1])]
    g=im.mean(-1,keepdims=True);im=(g+(im-g)*sat)*dark
    if im.shape[1]>w: im=cv2.resize(im,(w,int(im.shape[0]*w/im.shape[1])),interpolation=cv2.INTER_AREA)
    ok,b=cv2.imencode('.webp',np.clip(im,0,255).astype(np.uint8),[cv2.IMWRITE_WEBP_QUALITY,q]);return 'data:image/webp;base64,'+base64.b64encode(b).decode()
SRC=dict(aube='m1_0.0.png',sommet='m2_sommet.png',brume='m2_brume.png',nuit='m2_nuit.png',dune='m2_soir.png',pic='m2_alpenuit.png',eau='s_eau.png',route='s_route.png',tapis='s_tapis.png',ville='s_ville.png',livres='s_livres.png',lanterne='s_lanterne.png',**{f'c_{c}':f'cuir_{c}.png' for c in('brun','vert','rouge','bleu','noir','ocre')},bois='bois.png')
def font(pk,var,fam,txt,axes=None):
    f=[x for x in os.listdir(f'{FD}/{pk}/files') if re.search(var,x) and x.endswith('.woff2')][0]
    out=f'{FD}/o.woff2';subprocess.run(['pyftsubset',f'{FD}/{pk}/files/{f}','--text='+txt,'--layout-features=*','--flavor=woff2','--output-file='+out],check=True)
    return base64.b64encode(open(out,'rb').read()).decode()
for n in(sys.argv[1:] or ['1','2','3','4','5']):
    p=f'src/d0{n}.src.js'
    if not os.path.exists(p): continue
    s=open(p).read();s=s.replace('/*@LIB@*/',lambda_ if 0 else lib)
    txt=''.join(sorted(set(s)|set(map(chr,range(32,127)))|set('àâäçéèêëîïôöùûüœÀÂÇÉÈÊËÎÏÔÙÛŒ’‘“”«»…·–—✓✕°ﷺ')))
    s=re.sub(r'@F:([^:@]+):([^:@]+)@',lambda m:font(m[1],m[2],'',txt),s)
    s=re.sub(r'@I:(\w+):(\d+):(\d+)(?::([\d.]+):([\d.]+))?(?::([\d.]+)-([\d.]+))?@',lambda m:img(m[1],int(m[2]),int(m[3]),float(m[4] or 1),float(m[5] or 1),(float(m[6]),float(m[7])) if m[6] else None),s)
    open(f'/tmp/t14/designs/d0{n}.js','w').write(s);print(n,len(s)//1024,'Ko')
