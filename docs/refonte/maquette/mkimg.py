import base64, io, json
from PIL import Image
D='/tmp/fable/img/'
F={ # key: (ytid, frames, vertical)
'v1':('n2wU6kvE808','13',1),'v2':('SyonkKaU4SU','123',1),
'v4':('XFjXJomagI0','h23',0),'v5':('qnqdMoTF5YM','1h23',0),'v6':('eVIjTqfXr2k','h12',0),'v7':('F3LFWyEw84A','h123',0),
'v8':('aILKYwwtvFo','h2',0),'v9':('Sjui-BE-V7U','h23',0),'v10':('v745M9AoRJQ','h23',0),'v11':('rTIxmqEVdXg','123',0),
'v12':('gLAdKaAYfPU','13',0),'v13':('aYx2eEXV6PQ','h12',0),'v14':('wwjs23iSvHY','h123',0),'v15':('6PPHvxOrQSY','123',0),
'v16':('3Fg9hHdkeKc','h123',0),'v17':('jFvj3sWLnJw','h1',0),
'v18':('_GinXc0bxtc','h',0),'v19':('DtrwFJAD_Fk','h',0),'v20':('QU_YkpsfPjQ','h',0),'v21':('1QEd9llZ2Hs','h',0),'v22':('qykYxN9aDzU','h',0),
'v23':('qh7MJJoZpJ8','h',0),'v24':('eFCnJZp4uVQ','h',0),'v26':('yd9VmpHAG4o','h',0),'v27':('lePRtS-D-Tc','h',0),
'v28':('skKa3pd0UDw','h',0),'v29':('g_BpeWVF8b4','h',0),'v30':('1CwDjeL5sVo','h1',0),
't1':('_HekLZ9wcT0','h',0),'t2':('Yy2kzSRdcwk','h',0),'t35':('pI0IBYzRUyU','h',0),'t47':('-hJaNe-uMYs','h',0),
'r17':('p5VAreTAldU','h',0),'r43':('NCsRgeEjmqA','h',0),'u32':('nXWrLWJFp2A','h',0),'u36':('XV4zUF5M_9E','h',0),'a70':('V5nWUxuZ3cI','h',0),
}
out={};tot=0
for k,(y,fr,vert) in F.items():
    L=[]
    for f in fr:
        im=Image.open(D+y+'.'+({'h':'hqdefault','1':'hq1','2':'hq2','3':'hq3'}[f])+'.jpg').convert('RGB')
        w,h=im.size
        if vert: im=im.crop((139,0,341,h))
        else:
            th=int(w*9/16); t=(h-th)//2; im=im.crop((0,t,w,t+th))
            many=len(fr)>1
            im=im.resize((448,252) if many else (384,216), Image.LANCZOS)
        b=io.BytesIO(); im.save(b,'JPEG',quality=62,optimize=True,progressive=True)
        tot+=len(b.getvalue()); L.append('data:image/jpeg;base64,'+base64.b64encode(b.getvalue()).decode())
    out[k]=L
open('/tmp/fable/build/img.js','w').write('const IMG='+json.dumps(out,separators=(',',':'))+';\n')
print(tot, sum(len(v) for v in out.values()))
