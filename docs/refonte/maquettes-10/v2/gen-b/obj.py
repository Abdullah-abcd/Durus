import sys;sys.path.insert(0,'/tmp/t14b')
from land import *
from mathutils import Vector
def area(loc,tgt,size,pw,col='#ffffff'):
    l=bpy.data.lights.new('a','AREA');l.size=size;l.energy=pw;l.color=tuple(hexl(col));o=bpy.data.objects.new('a',l);bpy.context.collection.objects.link(o);o.location=loc;o.rotation_euler=(Vector(tgt)-Vector(loc)).to_track_quat('-Z','Y').to_euler();o.visible_camera=False;return o
def pt(loc,pw,col,r=.05):
    l=bpy.data.lights.new('p','POINT');l.energy=pw;l.color=tuple(hexl(col));l.shadow_soft_size=r;o=bpy.data.objects.new('p',l);bpy.context.collection.objects.link(o);o.location=loc
def lathe(prof,m,loc=(0,0,0),seg=96,name='l'):
    v=[];f=[];n=len(prof)
    for i in range(seg):
        a=2*math.pi*i/seg
        for r,z in prof:v.append((r*math.cos(a),r*math.sin(a),z))
    for i in range(seg):
        for j in range(n-1):
            a=i*n+j;b=((i+1)%seg)*n+j;f.append((a,b,b+1,a+1))
    me=bpy.data.meshes.new(name);me.from_pydata(v,[],f);me.validate();import bmesh;bm=bmesh.new();bm.from_mesh(me);bmesh.ops.remove_doubles(bm,verts=bm.verts,dist=1e-5);bmesh.ops.recalc_face_normals(bm,faces=bm.faces);bm.to_mesh(me);bm.free();o=bpy.data.objects.new(name,me);bpy.context.collection.objects.link(o);o.location=loc;me.materials.append(m)
    for p in me.polygons:p.use_smooth=True
    return o
def box(sz,loc,rot,m,bev=.02,seg=3):
    bpy.ops.mesh.primitive_cube_add(size=1,location=loc,rotation=rot);o=bpy.context.object;o.scale=sz;bpy.ops.object.transform_apply(location=False,rotation=False,scale=True)
    b=o.modifiers.new('b','BEVEL');b.width=bev;b.segments=seg;o.data.materials.append(m);
    return o
def blob(loc,sc,m,seed=0,amp=.08,rot=(0,0,0),f=1.2,sub=5):
    bpy.ops.mesh.primitive_ico_sphere_add(subdivisions=sub,radius=1,location=loc,rotation=rot);o=bpy.context.object
    from mathutils import noise as N
    for v in o.data.vertices:
        c=v.co*f+Vector((seed*7.3,seed*3.1,0));v.co=v.co*(1+amp*N.fractal(c,1,2,4,noise_basis='PERLIN_ORIGINAL'))
    o.scale=sc;o.data.materials.append(m)
    for p in o.data.polygons:p.use_smooth=True
    return o
def glass(col='#ffffff',rough=0,ior=1.45):
    m=mat(col,rough,trans=1,spec=.5);m.node_tree.nodes['Principled BSDF'].inputs['IOR'].default_value=ior;return m
def emit(col,p):
    m=mat(col);b=m.node_tree.nodes['Principled BSDF'];b.inputs['Emission Color'].default_value=(*hexl(col),1);b.inputs['Emission Strength'].default_value=p;return m
def wood(c1,c2,sc=2.2):
    m=mat(c1,.55,spec=.35);t=m.node_tree;N=t.nodes.new;L=t.links.new;b=t.nodes['Principled BSDF']
    tc=N('ShaderNodeTexCoord');mp=N('ShaderNodeMapping');mp.inputs['Scale'].default_value=(sc*.12,sc*2.2,sc);n=N('ShaderNodeTexNoise');n.inputs['Scale'].default_value=2.2;n.inputs['Detail'].default_value=9;n.inputs['Distortion'].default_value=.6;r=N('ShaderNodeValToRGB');r.color_ramp.elements[0].position=.32;r.color_ramp.elements[1].position=.68;r.color_ramp.elements[0].color=(*hexl(c1),1);r.color_ramp.elements[1].color=(*hexl(c2),1)
    L(tc.outputs['Object'],mp.inputs[0]);L(mp.outputs[0],n.inputs['Vector']);L(n.outputs[0],r.inputs[0]);L(r.outputs[0],b.inputs['Base Color']);bp=N('ShaderNodeBump');bp.inputs['Strength'].default_value=.25;bp.inputs['Distance'].default_value=.02;L(n.outputs[0],bp.inputs['Height']);L(bp.outputs[0],b.inputs['Normal']);return m
def start(W,H,bg=('#1a1512','#0a0807'),sm=72,exp=0):
    s=reset(W,H,sm);s.view_settings.exposure=exp;world([(0,bg[0]),(30,bg[1]),(90,bg[1])]);s.cycles.max_bounces=12;s.cycles.transmission_bounces=12;return s
def dof(c,d,f):
    c.data.dof.use_dof=True;c.data.dof.focus_distance=d;c.data.dof.aperture_fstop=f
def table(m,y=3,wall=None):
    t=box((14,8,.3),(0,0,-.15),(0,0,0),m,.03)
    if wall: 
        w=box((20,.2,12),(0,y,4),(0,0,0),wall,.01)
def eau(n,W,H):
    start(W,H,('#5fa3a8','#0b2a33'),64)
    k=1100;x=np.linspace(-6,6,k);X,Y=np.meshgrid(x,x);r=np.hypot(X,Y);Z=.16*np.cos(r*5.2)*np.exp(-r*.42)*np.clip(r*1.3,.25,1)+.30*np.exp(-(r/.22)**2)
    r2=np.hypot(X-3.4,Y-3);Z+=.035*np.cos(r2*6)*np.exp(-r2*.5)+.012*fbm(k,5,3,4)
    m=mat('#0a4350',.03,spec=.9);o=grid(Z,-6,6,-6,6);o.data.materials.append(m)
    g=glass('#d8f4f4');blob((0,0,1.18),(.21,.21,.23),g,1,.0)
    area((2,7,5),(0,0,0),5,900,'#bfeaf0');area((-6,3,3),(0,0,0),2,260,'#ffd9a8')
    c=cam((0,-6.2,2.7),(0,0,.42),58);dof(c,6.6,1.0*.4);go(n)
def pierre(n,W,H):
    start(W,H,('#27312f','#0c1211'),72)
    k=900;x=np.linspace(-7,7,k);X,Y=np.meshgrid(x,x);r=np.hypot(X,Y-.0)
    Z=.05*np.sin(np.maximum(r-1.5,0)*9)*(r>1.4)*np.exp(-np.maximum(r-3.6,0)*1.2)
    o=grid(Z,-7,7,-7,7);o.data.materials.append(mat('#8d8778',.95,bump=(60,.5,(1,1,1),.02)))
    M=[mat(c,.5,bump=(9,.25,(1,1,1),.03),spec=.4) for c in('#33393a','#8f8a80','#4c5a57')]
    blob((0,0,.42),(1.35,1.15,.47),M[0],1,.10);blob((.06,0,1.13),(.98,.86,.33),M[1],2,.12,(0.02,.05,.4));blob((-.02,0,1.66),(.62,.56,.25),M[2],3,.12,(0,-.04,1))
    area((-5,-1,5),(0,0,.6),2.4,620,'#ffe2bd');area((4,4,3),(0,0,1),3,260,'#a5d8cf')
    c=cam((0,-7.6,3.1),(0,0,.86),62);dof(c,7.9,.8);go(n)
def tapis(n,W,H):
    start(W,H,('#2b1a14','#0c0706'),72)
    k=1500;u=np.linspace(-3,3,k);U,V=np.meshgrid(u,u)
    # motif geometrique tisse, sur une trame
    q=60;gu=np.round(U*q/3)/q*3;gv=np.round(V*q/3)/q*3
    C=np.zeros((k,k,3));C[:]=hexl('#7c1f22')
    p=1.0;a=np.abs((gu/p+.5)%1-.5);b=np.abs((gv/p+.5)%1-.5);d=a+b
    for lo,hi,c in((0,.09,'#e2c48d'),(.09,.17,'#1f3a4d'),(.17,.25,'#c98f45'),(.33,.38,'#e2c48d'),(.44,.5,'#1f3a4d')):C[(d>=lo)&(d<hi)]=hexl(c)
    for e,c in((2.05,'#e2c48d'),(2.12,'#1f3a4d'),(2.5,'#c98f45'),(2.57,'#7c1f22')):
        C[np.abs(gu)>e]=hexl(c)
    band=(np.abs(gu)>2.12)&(np.abs(gu)<2.5);z=np.abs((gv*2.4)%1-.5)*2;zz=(np.abs(np.abs(gu)-2.31)/.19);C[band&(z>zz)]=hexl('#e2c48d')
    C*= (0.8+.28*noise(k,60,4)[...,None]+.25*np.random.default_rng(1).uniform(size=(k,k,1)))
    Z=.022*np.abs(np.sin(U*q*np.pi/3*2))*np.abs(np.sin(V*q*np.pi/3*2))+.20*np.exp(-((V-.9-U*.25)/.33)**2)+.10*np.exp(-((V+.5+U*.35)/.4)**2)+fbm(k,3,8,3)*.10
    o=grid(Z,-3,3,-3,3);me=o.data;ca=me.color_attributes.new('Col','FLOAT_COLOR','POINT');x=np.ones((k*k,4),np.float32);x[:,:3]=np.clip(C.reshape(-1,3),0,1);ca.data.foreach_set('color',x.ravel())
    m=mat('#ffffff',.95,spec=.1);t=m.node_tree;v=t.nodes.new('ShaderNodeVertexColor');v.layer_name='Col';t.links.new(v.outputs[0],t.nodes['Principled BSDF'].inputs['Base Color']);t.nodes['Principled BSDF'].inputs['Sheen Weight'].default_value=.4;me.materials.append(m)
    area((-4.5,3,2.6),(0,0,0),1.2,520,'#ffd2a0');area((4,-3,4),(0,0,0),4,60,'#9fb8ff')
    c=cam((.9,-3.6,2.5),(.1,-.1,0),50);dof(c,4.3,.7);go(n)
def book(L,D,T,loc,rot,col):
    m=mat(col,.55,bump=(38,.35,(1,1,1),.012),spec=.35);pg=mat('#d9c6a0',.9,bump=(1,.8,(.2,.2,90),.02));au=mat('#c89a4a',.3,metal=1)
    from mathutils import Matrix
    P=bpy.data.objects.new('b',None);bpy.context.collection.objects.link(P);P.location=loc;P.rotation_euler=(0,0,rot)
    ob=[box((L,D,.05),(0,0,T/2-.025),(0,0,0),m,.02),box((L,D,.05),(0,0,-T/2+.025),(0,0,0),m,.02),box((L-.1,D-.12,T-.1),(0,.03,0),(0,0,0),pg,.01)]
    sp=box((L,.13,T),(0,-D/2+.02,0),(0,0,0),m,.06,6);ob.append(sp)
    for x in(-.40,-.33,.33,.40):ob.append(box((.018*L/2,.137,T+.006),(x*L,-D/2+.018,0),(0,0,0),au,.06,6))
    for x in(-.2,0,.2):ob.append(box((.035,.16,T+.012),(x*L,-D/2+.02,0),(0,0,0),m,.06,6))
    for o in ob:o.parent=P
def livres(n,W,H):
    start(W,H,('#2a1c12','#0a0705'),80);table(wood('#3a2012','#7a4a28'),3.4,mat('#2a1d16',.95))
    z=0
    for i,(L,D,T,r,c,dx) in enumerate(((2.9,2.0,.46,.05,'#4a1b17',0),(2.7,1.9,.36,-.10,'#1d3a34',.05),(2.75,1.85,.52,.08,'#5b3a1c',-.04),(2.4,1.7,.32,-.04,'#1f2c45',.08))):
        book(L,D,T,(dx,0,z+T/2),r,c);z+=T+.004
    area((-4,-2.5,4.6),(0,0,.8),1.6,420,'#ffd09a');area((4,2,3),(0,0,1),2,120,'#ffb070');area((3,-5,2),(0,0,1),3,26,'#9db4ff')
    c=cam((1.6,-6.6,2.7),(0,0,.82),60);dof(c,6.2,.9);go(n)
def lantern(loc,s=1,pw=60):
    P=[];mt=mat('#6b4a2a',.32,metal=1,bump=(20,.15,(1,1,1),.01));x,y,z=loc
    f=lambda pr:[(r*s,h*s) for r,h in pr]
    lathe(f([(0,0),(.62,0),(.66,.05),(.62,.12),(.5,.16),(.48,.26),(0,.26)]),mt,loc)
    lathe(f([(.40,.26),(.50,.55),(.52,.9),(.44,1.25),(.36,1.42),(.345,1.42),(.425,1.25),(.505,.9),(.485,.55),(.385,.26)]),glass('#fff3dc',.02),loc).visible_shadow=False
    lathe(f([(0,1.42),(.46,1.42),(.50,1.47),(.42,1.55),(.30,1.72),(.16,1.86),(.08,1.95),(.1,2.02),(0,2.05)]),mt,loc)
    for i in range(6):
        a=math.pi/3*i+.2;bpy.ops.mesh.primitive_cylinder_add(radius=.018*s,depth=1.2*s,location=(x+.56*s*math.cos(a),y+.56*s*math.sin(a),z+.82*s));bpy.context.object.data.materials.append(mt)
    for h in(.24,1.43):
        bpy.ops.mesh.primitive_torus_add(major_radius=.56*s,minor_radius=.024*s,location=(x,y,z+h*s),major_segments=64);bpy.context.object.data.materials.append(mt)
    bpy.ops.mesh.primitive_torus_add(major_radius=.2*s,minor_radius=.02*s,location=(x,y,z+2.2*s),rotation=(math.pi/2,0,.3),major_segments=64);bpy.context.object.data.materials.append(mt)
    lathe(f([(0,.40),(.05,.42),(.095,.52),(.085,.64),(.045,.78),(.015,.86),(0,.9)]),emit('#ffb24a',14),loc).visible_shadow=False;lathe(f([(0,.26),(.2,.26),(.2,.4),(0,.41)]),mat('#efe2c8',.6),loc)
    pt((x,y,z+.72*s),pw,'#ff9d45',.09)
def teaglass(loc,s=1):
    f=lambda pr:[(r*s,h*s) for r,h in pr]
    o=[(0,0),(.27,0),(.29,.04),(.255,.22),(.25,.4),(.30,.72),(.36,.98)];i=[(.335,.98),(.275,.72),(.226,.4),(.228,.22),(.20,.09),(0,.08)]
    lathe(f(o+i),glass(),loc)
    lathe(f([(0,.085),(.196,.095),(.224,.22),(.222,.4),(.268,.70),(.285,.78),(0,.78)]),glass('#c4580f',0,1.34),loc)
    sm=mat('#c9a060',.25,metal=1);lathe(f([(0,-.05),(.3,-.05),(.52,0),(.54,.03),(.3,-.02),(0,-.01)]),sm,loc)
def lampe(n,W,H):
    start(W,H,('#1a120d','#060403'),110,-.1);table(wood('#2e1a0f','#6b4024'),3.2,mat('#4a3528',.95,bump=(5,.3,(1,1,1),.05)))
    lantern((-.55,.3,0),1.12,150);z=0
    for L,D,T,r,c in((1.9,1.35,.34,-.12,'#20403a'),(1.75,1.25,.26,.07,'#6a2a1c')):
        book(L,D,T,(1.45,.45,z+T/2),r,c);z+=T+.003
    teaglass((.75,-1.0,.05),.82)
    area((-5,-4,5),(0,0,1),3,190,'#8fa3e0');area((3.5,-3,4),(.8,0,.5),1.5,90,'#ffc890')
    c=cam((.9,-7.2,2.5),(.35,0,.98 if W>=H else .55),56 if W>=H else 40);dof(c,7.4,1.2);go(n)
def the(n,W,H):
    start(W,H,('#6b4c38','#2a1a14'),110);table(wood('#34200f','#6d4526'),3,mat('#3a2920',.95))
    for p in((-.55,0,.05),(.5,.55,.05),(.62,-.75,.05)):teaglass(p,1)
    area((-3,3.5,3.4),(0,0,.4),1.4,330,'#ffcb90');area((4,-3,3),(0,0,.5),2,60,'#ffdfc0');area((0,2.8,1.2),(0,0,.5),1.6,60,'#ffb060')
    c=cam((0,-5.6,2.3),(.05,0,.46),66);dof(c,5.9,1.0);go(n)
def dattes(n,W,H):
    start(W,H,('#2a1c14','#0a0605'),90);table(wood('#2c1a10','#5f3b22'),3,mat('#33241b',.95))
    lathe([(0,0),(.7,0),(.72,.08),(1.15,.32),(1.5,.66),(1.46,.68),(1.1,.38),(.7,.15),(0,.13)],mat('#2f5a58',.25,bump=(6,.1,(1,1,1),.02),spec=.6))
    r=np.random.default_rng(4);ms=[mat(c,.28,bump=(7,.75,(3,3,.8),.05),spec=.6) for c in('#3a1408','#5a230e','#4a1b0a','#7a3614')]
    P=[]
    for ring,(R,z,k) in enumerate(((1.02,.62,11),(.62,.70,7),(.2,.78,3),(.70,.98,8),(.28,1.10,4),(.05,1.33,1))):
        for i in range(k):
            a=2*math.pi*i/k+ring*.7;blob((R*math.cos(a),R*math.sin(a),z+r.uniform(-.03,.03)),(.40,.19,.18),ms[r.integers(4)],i+ring*9,.10,(r.uniform(-.3,.3),r.uniform(-.25,.25),a+math.pi/2+r.uniform(-.5,.5)),2.2,4)
    blob((1.75,-.9,.17),(.40,.19,.18),ms[1],50,.1,(0,0,.5),2.2,4);blob((1.35,-1.35,.17),(.40,.19,.18),ms[3],51,.1,(0,0,-.4),2.2,4)
    area((-4,2,4),(0,0,.6),1.5,430,'#ffdcb0');area((4,-3,4),(0,0,.6),2.5,110,'#ffe8d0')
    c=cam((.2,-6,3.5),(.12,-.05,.55),62);dof(c,6.6,1.2);go(n)
def papier(n,W,H):
    start(W,H,('#2a241c','#0b0907'),80);table(wood('#33200f','#6a4526'),3.6,mat('#2c241c',.95))
    k=500;x=np.linspace(-1,1,k);X,Y=np.meshgrid(x,x)
    pm=mat('#e6d5b0',.9,bump=(9,.3,(1,1,1),.03))
    for a,dx,dy,z in((.12,-.1,.1,.01),(-.05,0,0,.035)):
        Z=.26*np.clip(-X-.62,0,1)**1.7*3+.16*np.clip(X+Y-1.35,0,2)**1.5+.008*fbm(k,4,9,3);o=grid(Z,-1.7,1.7,-1.25,1.25);o.data.materials.append(pm);o.location=(dx,dy,z);o.rotation_euler=(0,0,a)
    ink=glass('#dfeef0',.02);lathe([(0,0),(.36,0),(.42,.05),(.42,.42),(.36,.52),(.2,.58),(.19,.72),(.25,.74),(.25,.79),(.165,.79),(.165,.58),(.33,.49),(.38,.4),(.38,.08),(0,.06)],ink,(1.45,.75,.05));lathe([(0,.065),(.375,.085),(.375,.34),(0,.34)],mat('#05070c',.1,spec=.8),(1.45,.75,.05))
    prof=[(0,0),(.02,.02),(.055,.30),(.062,.34),(.062,2.5),(.05,2.52),(0,2.52)];q=lathe(prof,mat('#a5703a',.4,bump=(4,.3,(9,9,.5),.02)),(-.35,-.55,.105));q.rotation_euler=(0,math.radians(88),.55)
    for z in(1.0,1.9):
        bpy.ops.mesh.primitive_torus_add(major_radius=.062,minor_radius=.012,location=(0,0,z));t=bpy.context.object;t.data.materials.append(mat('#6a4220',.5));t.parent=q
    area((-4,2.5,3.2),(0,0,0),1.2,380,'#ffd9a6');area((4,-2,4),(0,0,0),3,60,'#bcd0ff')
    c=cam((.3,-5.2,3.3),(.15,0,.12),58);dof(c,6,1.0);go(n)
def maison(n,W,H):
    s=reset(W,H,80);world([(0,'#e0916a'),(7,'#a0607a'),(22,'#4b4276'),(50,'#1c2050'),(90,'#0c1030')],(25,1),'#ffab70',.8,9,900,.5,'#d98090',strength=.9)
    w=mat('#9a6b4a',.95,bump=(3,.35,(1,1,1),.08));e=emit('#ffb45c',9);dk=mat('#3a2416',.7)
    k=300;o=grid(fbm(k,6,4,4)*.25-.1,-20,60,-40,40);o.data.materials.append(mat('#6e4a35',.95,'#a0657a',(25,80),.8,bump=(4,.4,(1,1,1),.1)))
    for (x,y,sx,sy,h) in((12,0,5,6,3.6),(13,3.6,4,4.4,5.6),(15,-4.6,5,5,4.6),(20,9,5,5,4.2),(22,-11,5,6,3.6)):
        box((sx,sy,h),(x,y,h/2),(0,0,0),w,.14,4);
        for dy in np.arange(-sy/2+.35,sy/2,.62):box((.35,.34,.34),(x-sx/2+.16,y+dy,h+.12),(0,0,0),w,.06)
        for dy in(-sy/4,sy/4):
            box((.12,.62,.95),(x-sx/2-.01,y+dy,h-1.25),(0,0,0),dk,.02);box((.12,.46,.8),(x-sx/2-.04,y+dy,h-1.25),(0,0,0),e,.02);box((.13,.05,.8),(x-sx/2-.06,y+dy,h-1.25),(0,0,0),dk,.005)
    box((.12,1.1,1.9),(9.45,0,.95),(0,0,0),dk,.02);pt((8.9,.95,2.0),45,'#ffa050',.1)
    # palmier
    tr=mat('#4a3322',.9);gl=mat('#2c4a34',.7)
    for px,py,ph in((9.5,-5.4,6.6),(16,7,8.2)):
        for i in range(26):
            t=i/26;bpy.ops.mesh.primitive_cone_add(radius1=.24-.07*t,radius2=.29-.07*t,depth=ph/25,location=(px+.5*t*t,py-.3*t,ph*t),vertices=14);bpy.context.object.data.materials.append(tr)
        top=Vector((px+.5,py-.3,ph));r=np.random.default_rng(int(px))
        for i in range(17):
            a=2*math.pi*i/17+r.uniform(-.1,.1);up=r.uniform(.1,1.0);v=[];f=[]
            for j in range(23):
                t=j/22;R=2.7*t;c=Vector((math.cos(a)*R,math.sin(a)*R,up*R-.52*R*R*.62));sd=Vector((-math.sin(a),math.cos(a),0));l=.62*math.sin(math.pi*min(1,t*.9+.1))**.7
                v+= [c,c+sd*l+Vector((math.cos(a)*.25,math.sin(a)*.25,-l*.55)),c-sd*l+Vector((math.cos(a)*.25,math.sin(a)*.25,-l*.55)),c+Vector((math.cos(a)*.07,math.sin(a)*.07,0))];b=4*j;f+=[(b,b+1,b+3),(b,b+3,b+2)]
            me=bpy.data.meshes.new('f');me.from_pydata([top+x for x in v],[],f);oo=bpy.data.objects.new('f',me);bpy.context.collection.objects.link(oo);me.materials.append(gl)
    sunl(-120,18,1.1,'#8f9be0');sunl(150,14,.8,'#ffa070')
    cam((-6,-2.2,2.6),(12,.2,3.7),46);go(n)
O=dict(eau=eau,pierre=pierre,tapis=tapis,livres=livres,lampe=lampe,the=the,dattes=dattes,papier=papier,maison=maison)
if __name__=='__main__':
    W,H=int(sys.argv[1]),int(sys.argv[2])
    for k in sys.argv[3:]:O[k](k+('_v' if H>W else ''),W,H)
