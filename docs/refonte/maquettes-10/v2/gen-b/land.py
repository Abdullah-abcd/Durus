import bpy,numpy as np,sys,math,os
OUT='/tmp/t14b/img/'
rng=np.random.default_rng(7)
def noise(n,cells,seed,wrapx=False):
    r=np.random.default_rng(seed);a=r.uniform(0,2*np.pi,(cells+1,cells+1))
    if wrapx:a[:,-1]=a[:,0]
    if isinstance(n,int):n=(n,n)
    y=np.linspace(0,cells,n[0],endpoint=False);x=np.linspace(0,cells,n[1],endpoint=False)
    yi=y.astype(int);xi=x.astype(int);fy=(y-yi)[:,None];fx=(x-xi)[None,:]
    def g(dy,dx):
        A=a[np.ix_(yi+dy,xi+dx)];return np.cos(A)*(fx-dx)+np.sin(A)*(fy-dy)
    u=fx*fx*fx*(fx*(fx*6-15)+10);v=fy*fy*fy*(fy*(fy*6-15)+10)
    return ((g(0,0)*(1-u)+g(0,1)*u)*(1-v)+(g(1,0)*(1-u)+g(1,1)*u)*v)*1.5
def fbm(n,c,seed,o=6,gain=.5,ridge=False,wrapx=False):
    s=0;a=1;w=1
    for i in range(o):
        k=noise(n,c*2**i,seed+i,wrapx)
        if ridge:
            k=(1-np.abs(k))**2.2;s=s+a*k*w;w=np.clip(k*1.4,0,1)
        else: s=s+a*k
        a*=gain
    return s
def reset(w,h,samples=48):
    bpy.ops.wm.read_factory_settings(use_empty=True)
    s=bpy.context.scene;s.render.engine='CYCLES';s.cycles.device='CPU';s.cycles.samples=samples;s.cycles.use_denoising=True
    s.render.resolution_x=w;s.render.resolution_y=h;s.render.image_settings.file_format='PNG'
    s.view_settings.view_transform='AgX'
    s.cycles.max_bounces=6
    return s
def hexl(h):
    c=np.array([int(h[i:i+2],16)/255 for i in(1,3,5)]);return np.where(c<=.04045,c/12.92,((c+.055)/1.055)**2.4)
def world(stops,sun=None,suncol='#ffffff',sunpow=1,glow=8,stars=0,clouds=0,cloudcol='#ffffff',moon=None,strength=1,cseed=30):
    H,W=2048,4096
    el=np.linspace(-90,90,H)[:,None];az=np.linspace(-180,180,W,endpoint=False)[None,:]
    e=np.array([s[0] for s in stops]);cs=np.array([hexl(s[1]) for s in stops])
    im=np.stack([np.interp(np.abs(el[:,0]),e,cs[:,i]) for i in range(3)],-1)[:,None,:].repeat(W,1)
    if clouds:
        x=fbm((H,W),6,cseed,7,.55,wrapx=True)
        # etire
        idx=np.clip((np.linspace(0,1,H)*6%1*H).astype(int),0,H-1)
        c=np.clip((x[idx]+.05)*1.6,0,1)**1.5*np.exp(-((el-13)/11)**2)*clouds
        im=im*(1-c[...,None])+hexl(cloudcol)*c[...,None]
    if sun:
        d=np.degrees(np.arccos(np.clip(np.sin(np.radians(el))*math.sin(math.radians(sun[1]))+np.cos(np.radians(el))*math.cos(math.radians(sun[1]))*np.cos(np.radians(az-sun[0])),-1,1)))
        im=im+hexl(suncol)*(sunpow*(np.exp(-d/glow)))[...,None]
    if stars:
        r=np.random.default_rng(3)
        for _ in range(stars):
            y=int(H/2+r.uniform(.03,.98)*H/2);x=int(r.uniform(0,W));b=r.pareto(1.6)*.35+.15;b=min(b,6)
            im[y,x]+=b*np.array([.9,.95,1.1]);
            if b>1.6:
                for q in(-1,1): im[min(y+q,H-1),x]+=b*.35;im[y,(x+q)%W]+=b*.35
        # voie lactee
        m=np.clip(fbm((H,W),5,90,7,.6,wrapx=True)+.55,0,2)*np.exp(-((el-38-az*.55)/13)**2)
        im+=m[...,None]*np.array([.030,.036,.060])
    if moon:
        d=lambda a,b:np.sqrt(((az-a)*np.cos(np.radians(el)))**2+(el-b)**2)
        R=moon[2];k=np.clip((R-d(moon[0],moon[1]))*8,0,1)*np.clip((d(moon[0]+R*.42,moon[1]+R*.3)-R*.93)*5,0,1)
        im+=k[...,None]*np.array([5,4.8,4.2])+(np.exp(-d(moon[0],moon[1])/3.2)*.09)[...,None]*np.array([.8,.9,1.2])
    px=np.ones((H,W,4),np.float32);px[...,:3]=im
    I=bpy.data.images.new('w',W,H,float_buffer=True);I.colorspace_settings.name='Linear Rec.709';I.pixels.foreach_set(px.ravel());I.update()
    w=bpy.data.worlds.new('w');bpy.context.scene.world=w
    try:w.use_nodes=True
    except:pass
    t=w.node_tree;t.nodes.clear();e=t.nodes.new('ShaderNodeTexEnvironment');e.image=I;b=t.nodes.new('ShaderNodeBackground');b.inputs[1].default_value=strength;o=t.nodes.new('ShaderNodeOutputWorld')
    t.links.new(e.outputs[0],b.inputs[0]);t.links.new(b.outputs[0],o.inputs[0])
# equirect blender : az=0 au centre = +X ... -> on vise +X
def cam(loc,target,lens=35):
    from mathutils import Vector
    c=bpy.data.cameras.new('c');c.lens=lens;c.sensor_fit='VERTICAL';c.sensor_height=36;c.clip_end=2000;o=bpy.data.objects.new('c',c);bpy.context.collection.objects.link(o)
    o.location=loc;o.rotation_euler=(Vector(target)-Vector(loc)).to_track_quat('-Z','Y').to_euler();bpy.context.scene.camera=o;return o
def sunl(az,el,power,col,ang=1.5):
    from mathutils import Vector
    l=bpy.data.lights.new('s','SUN');l.energy=power;l.color=tuple(hexl(col));l.angle=math.radians(ang);o=bpy.data.objects.new('s',l);bpy.context.collection.objects.link(o)
    a,e=math.radians(az),math.radians(el);d=Vector((math.cos(e)*math.cos(a),-math.cos(e)*math.sin(a),math.sin(e)));o.rotation_euler=d.to_track_quat('Z','Y').to_euler()
def grid(Z,x0,x1,y0,y1,name='g'):
    ny,nx=Z.shape;X,Y=np.meshgrid(np.linspace(x0,x1,nx),np.linspace(y0,y1,ny))
    v=np.stack([X,Y,Z],-1).reshape(-1,3).astype(np.float32)
    i=np.arange(ny*nx).reshape(ny,nx);f=np.stack([i[:-1,:-1],i[:-1,1:],i[1:,1:],i[1:,:-1]],-1).reshape(-1,4)
    m=bpy.data.meshes.new(name);m.from_pydata(v,[],f.tolist()) if f.size<1 else None
    m.vertices.add(len(v));m.vertices.foreach_set('co',v.ravel());m.loops.add(f.size);m.loops.foreach_set('vertex_index',f.ravel().astype(np.int32));m.polygons.add(len(f));m.polygons.foreach_set('loop_start',np.arange(0,f.size,4,dtype=np.int32));m.update(calc_edges=True);m.polygons.foreach_set('use_smooth',np.ones(len(f),bool))
    o=bpy.data.objects.new(name,m);bpy.context.collection.objects.link(o);return o
def mat(col,rough=.9,haze=None,hd=(20,160),hs=1,bump=None,spec=.2,slope=None,metal=0,trans=0):
    m=bpy.data.materials.new('m')
    try:m.use_nodes=True
    except:pass
    t=m.node_tree;t.nodes.clear();N=t.nodes.new;L=t.links.new
    b=N('ShaderNodeBsdfPrincipled');b.inputs['Base Color'].default_value=(*hexl(col),1);b.inputs['Roughness'].default_value=rough;b.inputs['Specular IOR Level'].default_value=spec;b.inputs['Metallic'].default_value=metal;b.inputs['Transmission Weight'].default_value=trans
    if slope:
        g=N('ShaderNodeNewGeometry');s=N('ShaderNodeSeparateXYZ');L(g.outputs['Normal'],s.inputs[0]);r=N('ShaderNodeValToRGB');L(s.outputs[2],r.inputs[0])
        r.color_ramp.elements[0].position=slope[0];r.color_ramp.elements[0].color=(*hexl(col),1);r.color_ramp.elements[1].position=slope[1];r.color_ramp.elements[1].color=(*hexl(slope[2]),1);L(r.outputs[0],b.inputs['Base Color'])
    if bump:
        tc=N('ShaderNodeTexCoord');mp=N('ShaderNodeMapping');mp.inputs['Scale'].default_value=bump[2];L(tc.outputs['Object'],mp.inputs[0]);n=N('ShaderNodeTexNoise');n.inputs['Scale'].default_value=bump[0];n.inputs['Detail'].default_value=6;L(mp.outputs[0],n.inputs['Vector']);B=N('ShaderNodeBump');B.inputs['Strength'].default_value=bump[1];B.inputs['Distance'].default_value=bump[3];L(n.outputs[0],B.inputs['Height']);L(B.outputs[0],b.inputs['Normal'])
    o=N('ShaderNodeOutputMaterial');out=b.outputs[0]
    if haze:
        c=N('ShaderNodeCameraData');r=N('ShaderNodeMapRange');r.inputs[1].default_value=hd[0];r.inputs[2].default_value=hd[1];r.inputs[4].default_value=hs;L(c.outputs['View Distance'],r.inputs[0]);e=N('ShaderNodeEmission');e.inputs[0].default_value=(*hexl(haze),1);x=N('ShaderNodeMixShader');L(r.outputs[0],x.inputs[0]);L(out,x.inputs[1]);L(e.outputs[0],x.inputs[2]);out=x.outputs[0]
    L(out,o.inputs[0]);return m
def go(name):
    s=bpy.context.scene;s.render.filepath=OUT+name+'.png';bpy.ops.render.render(write_still=True);print('OK',name,flush=True)
def lake(name,W,H,stops,sun,suncol,sunpow,glow,haze,lightp,lightcol,lightaz,lightel,rock,snow,stars=0,moon=None,clouds=.5,cloudcol='#fff',strength=1,exp=0,smp=40,ty=5.6):
    s=reset(W,H,smp);s.view_settings.exposure=exp
    world(stops,sun,suncol,sunpow,glow,stars,clouds,cloudcol,moon,strength)
    n=1100;R=fbm(n,4,11,9,.5,True);x=np.linspace(0,1,n)[None,:];y=np.linspace(-1,1,n)[:,None]
    # vallee centrale, montagnes au fond et sur les cotes
    m=np.clip((np.abs(y+.02)-.05-.10*np.sin(x*9))*2.6,0,1)*.75+np.clip((x-.50)*2.4,0,1)*.95
    m=np.clip(m,0,1.25);Z=(R-.62)*m*30+ (m-.16)*9 +fbm(n,20,40,5)*.5*np.clip(m*4,0,1)
    o=grid(Z,2,170,-85,85);o.data.materials.append(mat(rock,.95,haze,(15,190),.93,slope=(.62,.80,snow)))
    w=grid(np.zeros((2,2)),-60,400,-300,300);w.data.materials.append(mat('#04090c',.05,haze,(60,330),.8,bump=(1.1,.10,(.5,1.6,1),.12),spec=.6))
    sunl(lightaz,lightel,lightp,lightcol)
    cam((-10,0,2.6),(30,0,ty),30);go(name)
def dunes(name,W,H,night=True):
    s=reset(W,H,48)
    if night: world([(0,'#33415f'),(8,'#1c2746'),(30,'#0c132b'),(90,'#050817')],None,stars=5200,moon=(-7,23,2.0),strength=1.5)
    else: world([(0,'#f0a56a'),(6,'#c9716a'),(18,'#6b4a78'),(45,'#262650'),(90,'#10122c')],(6,3),'#ffb070',1.6,7,clouds=.35,cloudcol='#e08a78')
    n=1300;x=np.linspace(0,1,n)[None,:];y=np.linspace(0,1,n)[:,None]
    Z=0
    for k,(f,a,sd) in enumerate([(3.2,8,1),(6.5,3.2,2),(12,1.1,3)]):
        ph=(x*f+y*f*.35+noise(n,3,60+sd)*.9+noise(n,7,70+sd)*.25)%1
        p=np.where(ph<.72,ph/.72,(1-ph)/.28);p=p**1.6;Z=Z+p*a*(0.5+.7*(noise(n,4,80+sd)+.5))
    rp=np.sin((x*620+y*130+noise(n,9,5)*26))*.018
    Z=Z+rp
    o=grid(Z,0,170,-85,85);o.data.materials.append(mat('#b89a7c' if night else '#c98a55',.95,'#2b3857' if night else '#e09a72',(25,200),.9,bump=(26,.35,(1,1,1),.04)))
    if night: sunl(-78,26,3.4,'#a9c0f0',1)
    else: sunl(82,17,6.5,'#ffb478',1)
    zc=float(Z[n//2,2]);cam((0,0,Z[n//2-60:n//2+60,:60].max()+6.5),(40,0,15 if night else 14),30);go(name)
def sea(name,W,H):
    s=reset(W,H,56);world([(0,'#e9b48a'),(5,'#c98d8f'),(16,'#6d6a93'),(40,'#2a3560'),(90,'#121a3a')],(3,4),'#ffd0a0',2.6,5,clouds=.7,cloudcol='#f0a590',cseed=51)
    n=1400;Z=0;r=np.random.default_rng(5);X,Y=np.meshgrid(np.linspace(0,120,n)**1.0,np.linspace(-45,45,n))
    for i in range(60):
        L=r.uniform(.7,9);a=r.normal(0,.55);k=2*np.pi/L;p=r.uniform(0,6.28);h=np.sin(k*(X*np.cos(a)+Y*np.sin(a))+p);Z=Z+np.exp(h-1)*L*.012
    o=grid(Z,0,120,-45,45);M=mat('#06141c',.09,'#c9959a',(50,200),.6,bump=(3,.12,(1,1,1),.05),spec=.6);o.data.materials.append(M)
    f=grid(np.zeros((2,2))+.2,119,900,-700,700);f.data.materials.append(mat('#0a1a24',.25,'#c9959a',(50,220),.7))
    cam((-1,0,2.2),(30,0,4.6),30);go(name)
J=dict(
 aube=lambda W,H,n:lake(n,W,H,[(0,'#f3b08e'),(6,'#dd8f86'),(18,'#8a6484'),(42,'#3b3358'),(90,'#1a1836')],(2,5),'#ffc290',1.6,8,'#b98389',2.6,'#ffb48c',-48,14,'#4a3b44','#d9b3ac',clouds=.75,cloudcol='#f5a78f'),
 jour=lambda W,H,n:lake(n,W,H,[(0,'#c4dcea'),(8,'#8fbbd8'),(25,'#4d86b4'),(55,'#245586'),(90,'#173c66')],(2,6),'#ffffff',.35,10,'#86a9bf',3.2,'#fff1dc',-55,15,'#3f4a45','#c9d6dc',clouds=.8,cloudcol='#f4f8fb',exp=-.3),
 nuit=lambda W,H,n:lake(n,W,H,[(0,'#2c3d60'),(8,'#1a274a'),(28,'#0c142e'),(90,'#040716')],None,'#fff',0,1,'#1e2c4c',1.1,'#a8c0f5',-50,30,'#2a3140','#8d9ab8',stars=5200,moon=(8,24,1.7),clouds=.12,cloudcol='#33456e'),
 desert=lambda W,H,n:dunes(n,W,H,True), sable=lambda W,H,n:dunes(n,W,H,False), mer=lambda W,H,n:sea(n,W,H))
if __name__=='__main__':
    a=sys.argv; sc=float(a[1])
    for k in a[2:]: J[k](int(720*sc),int(1476*sc),k)
