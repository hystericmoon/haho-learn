import bpy,math,sys,os,numpy as np,random
from mathutils import Vector,Matrix
from bpy_extras.object_utils import world_to_camera_view as w2c
H='/tmp/claude-0/s/348607242127/scratchpad/k3/';T=H+'tex/'
A=dict(a.split('=') for a in sys.argv[sys.argv.index('--')+1:]) if '--' in sys.argv else {}
SHAPE=A.get('shape','tablet');SPP=int(A.get('spp',24));K=float(A.get('k',1));OUT=A.get('out',H+'out.png')
bpy.ops.wm.read_factory_settings(use_empty=True);S=bpy.context.scene;S.render.engine='CYCLES';C=S.cycles;C.samples=SPP;C.use_denoising=True;C.denoiser='OPENIMAGEDENOISE';C.max_bounces=6;C.caustics_reflective=C.caustics_refractive=False;C.sample_clamp_indirect=4
S.view_settings.view_transform='Khronos PBR Neutral';S.render.image_settings.file_format='PNG'
def lin(h):
    h=h.lstrip('#');v=[int(h[i:i+2],16)/255 for i in(0,2,4)];return tuple(x/12.92 if x<.04045 else((x+.055)/1.055)**2.4 for x in v)
def link(o): S.collection.objects.link(o);return o
SHIP=link(bpy.data.objects.new('ship',None))
def mat(name,col='#ffffff',tex=None,scale=1,rough=.6,bump=.5,img=None,mix=.6,spec=.4,wear=0,sheen=0,metal=0,rot=0,sss=0):
    m=bpy.data.materials.new(name);m.use_nodes=True;N,L=m.node_tree.nodes,m.node_tree.links;b=N['Principled BSDF'];b.inputs['Roughness'].default_value=rough;b.inputs['Specular IOR Level'].default_value=spec;b.inputs['Metallic'].default_value=metal;b.inputs['Base Color'].default_value=(*lin(col),1)
    if sheen: b.inputs['Sheen Weight'].default_value=sheen;b.inputs['Sheen Roughness'].default_value=.5
    if sss: b.inputs['Subsurface Weight'].default_value=sss;b.inputs['Subsurface Radius'].default_value=(.3,.2,.12);b.inputs['Subsurface Scale'].default_value=.3
    uv=N.new('ShaderNodeUVMap');colr=None
    if img:
        i=N.new('ShaderNodeTexImage');i.image=bpy.data.images.load(T+img+'.png');L.new(uv.outputs[0],i.inputs[0]);colr=i.outputs[0];ih=N.new('ShaderNodeTexImage');ih.image=bpy.data.images.load(T+img+'_h.png');ih.image.colorspace_settings.name='Non-Color';L.new(uv.outputs[0],ih.inputs[0])
    nrm=None
    if tex:
        mp=N.new('ShaderNodeMapping');mp.inputs['Scale'].default_value=(scale,)*3;mp.inputs['Rotation'].default_value[2]=rot;L.new(uv.outputs[0],mp.inputs[0])
        def im(k):
            i=N.new('ShaderNodeTexImage');i.image=bpy.data.images.load(f'{T}{tex}_{k}.jpg',check_existing=True);L.new(mp.outputs[0],i.inputs[0])
            if k!='diff': i.image.colorspace_settings.name='Non-Color'
            return i
        d=im('diff');bi=d.image;a=np.empty(len(bi.pixels),np.float32);bi.pixels.foreach_get(a);a=a.reshape(-1,4)[::37,:3]@np.array([.2126,.7152,.0722]);mean=float((np.clip(a,0,1)**2.2).mean())
        bw=N.new('ShaderNodeRGBToBW');L.new(d.outputs[0],bw.inputs[0]);mr=N.new('ShaderNodeMapRange');mr.clamp=False;mr.inputs[1].default_value=0;mr.inputs[2].default_value=mean;mr.inputs[3].default_value=1-mix;mr.inputs[4].default_value=1;L.new(bw.outputs[0],mr.inputs[0])
        ml=N.new('ShaderNodeVectorMath');ml.operation='SCALE';L.new(mr.outputs[0],ml.inputs['Scale'])
        if colr: L.new(colr,ml.inputs[0])
        else: ml.inputs[0].default_value=lin(col)
        colr=ml.outputs[0];nm=N.new('ShaderNodeNormalMap');nm.inputs['Strength'].default_value=bump;L.new(im('nor_gl').outputs[0],nm.inputs['Color']);nrm=nm.outputs[0]
    if wear: # paint worn on the edges, wood shows
        bv=N.new('ShaderNodeBevel');bv.inputs['Radius'].default_value=.05;bv.samples=4;g=N.new('ShaderNodeNewGeometry');dt=N.new('ShaderNodeVectorMath');dt.operation='DOT_PRODUCT';L.new(bv.outputs[0],dt.inputs[0]);L.new(g.outputs['Normal'],dt.inputs[1]);nz=N.new('ShaderNodeTexNoise');nz.inputs['Scale'].default_value=7;nz.inputs['Detail'].default_value=6;tc=N.new('ShaderNodeTexCoord');L.new(tc.outputs['Object'],nz.inputs[0])
        r=N.new('ShaderNodeMapRange');r.inputs[1].default_value=.985;r.inputs[2].default_value=.9;L.new(dt.outputs['Value'],r.inputs[0]);r2=N.new('ShaderNodeMapRange');r2.inputs[1].default_value=.46;r2.inputs[2].default_value=.62;L.new(nz.outputs[0],r2.inputs[0]);mu=N.new('ShaderNodeMath');mu.operation='MULTIPLY';L.new(r.outputs[0],mu.inputs[0]);L.new(r2.outputs[0],mu.inputs[1]);mw=N.new('ShaderNodeMath');mw.operation='MULTIPLY';L.new(mu.outputs[0],mw.inputs[0]);mw.inputs[1].default_value=wear
        mx=N.new('ShaderNodeMix');mx.data_type='RGBA';L.new(mw.outputs[0],mx.inputs[0]);mx.inputs[7].default_value=(*lin('#D9A066'),1)
        if colr: L.new(colr,mx.inputs[6])
        else: mx.inputs[6].default_value=(*lin(col),1)
        colr=mx.outputs[2]
    if img:
        bp=N.new('ShaderNodeBump');bp.inputs['Strength'].default_value=.55;bp.inputs['Distance'].default_value=.05;L.new(ih.outputs[0],bp.inputs['Height']);nrm and L.new(nrm,bp.inputs['Normal']);nrm=bp.outputs[0]
    if colr: L.new(colr,b.inputs['Base Color'])
    if nrm: L.new(nrm,b.inputs['Normal'])
    return m
def grid(name,P,UV,m,parent=SHIP,solid=0,bevel=0,closed=False):
    n,k=P.shape[:2];v=P.reshape(-1,3);I=np.arange(n*k).reshape(n,k)
    if closed: I=np.concatenate([I,I[:,:1]],1)
    f=np.stack([I[:-1,:-1],I[:-1,1:],I[1:,1:],I[1:,:-1]],-1).reshape(-1,4);me=bpy.data.meshes.new(name);me.from_pydata(v.tolist(),[],f.tolist())
    if UV is not None:
        u=me.uv_layers.new(name='UVMap');li=np.zeros(len(me.loops),int);me.loops.foreach_get('vertex_index',li);u.data.foreach_set('uv',UV.reshape(-1,2)[li].astype(np.float32).ravel())
    me.polygons.foreach_set('use_smooth',[True]*len(me.polygons));o=link(bpy.data.objects.new(name,me));o.parent=parent;me.materials.append(m)
    if solid: s=o.modifiers.new('s','SOLIDIFY');s.thickness=solid;s.offset=-1;s.use_even_offset=True
    if bevel: b=o.modifiers.new('b','BEVEL');b.width=bevel;b.segments=3;b.limit_method='ANGLE';b.angle_limit=.9
    return o
def tube(pts,r,m,seg=14,parent=SHIP,uvs=1,cap=True):
    p=np.array(pts,float);n=len(p);r=np.broadcast_to(np.asarray(r,float),(n,));t=np.gradient(p,axis=0);t/=np.linalg.norm(t,axis=1)[:,None]+1e-9;u=np.cross(t[0],[0,0,1.]);u=np.cross(t[0],[0,1.,0]) if np.linalg.norm(u)<.1 else u;u/=np.linalg.norm(u);F=[]
    for i in range(n):
        u=u-t[i]*np.dot(u,t[i]);u/=np.linalg.norm(u);F.append((u.copy(),np.cross(t[i],u)))
    a=np.linspace(0,2*np.pi,seg+1);U,V=np.array([f[0] for f in F]),np.array([f[1] for f in F]);P=p[:,None]+r[:,None,None]*(np.cos(a)[None,:,None]*U[:,None]+np.sin(a)[None,:,None]*V[:,None]);L=np.concatenate([[0],np.cumsum(np.linalg.norm(np.diff(p,axis=0),axis=1))])
    uv=np.stack(np.broadcast_arrays(L[:,None]*uvs,a[None]/6.283*.35),-1)
    if cap: P=np.concatenate([np.repeat(p[:1,None],seg+1,1),P,np.repeat(p[-1:,None],seg+1,1)]);uv=np.concatenate([uv[:1],uv,uv[-1:]])
    return grid('tube',P,uv,m,parent)
def rope(pts,r,m,parent=SHIP,tw=1.0):
    p=np.array(pts,float);L=np.concatenate([[0],np.cumsum(np.linalg.norm(np.diff(p,axis=0),axis=1))]);n=max(24,int(L[-1]/(r*.8)));s=np.linspace(0,L[-1],n);q=np.stack([np.interp(s,L,p[:,i]) for i in range(3)],1);t=np.gradient(q,axis=0);t/=np.linalg.norm(t,axis=1)[:,None]+1e-9;ref=np.array([.3,.8,.52]);u=np.cross(t,ref);u/=np.linalg.norm(u,axis=1)[:,None];v=np.cross(t,u)
    for k in range(3):
        a=s/(r*7)*6.283*tw+k*2.094;tube(q+r*.52*(np.cos(a)[:,None]*u+np.sin(a)[:,None]*v),r*.6,m,6,parent)
def bez(a,b,sag=0,n=24): a,b=np.array(a,float),np.array(b,float);t=np.linspace(0,1,n)[:,None];return a+(b-a)*t-np.array([0,0,1])*sag*4*t*(1-t)
def box(c,s,m,rot=(0,0,0),bev=.04,parent=SHIP):
    bpy.ops.mesh.primitive_cube_add(size=1);o=bpy.context.object;o.scale=s;o.location=c;bpy.ops.object.transform_apply(location=False,scale=True);o.rotation_euler=rot;o.parent=parent;o.data.materials.append(m);b=o.modifiers.new('b','BEVEL');b.width=bev;b.segments=4;[setattr(p,'use_smooth',True) for p in o.data.polygons];return o
def ball(c,r,m,parent=SHIP,sc=(1,1,1)):
    bpy.ops.mesh.primitive_uv_sphere_add(radius=r,segments=32,ring_count=16,location=c);o=bpy.context.object;o.scale=sc;o.parent=parent;o.data.materials.append(m);bpy.ops.object.shade_smooth();return o
# materials
WP='white_planks_clean';RP='raw_plank_wall'
coral=mat('coral','#EF5A48',WP,.6,.42,.9,mix=.85,wear=.9,rot=1.571);cream=mat('cream','#FFF1D8',WP,.6,.45,.9,mix=.8,wear=.8,rot=1.571);blue=mat('blue','#2F7FD0',WP,.6,.4,.9,mix=.85,wear=.9,rot=1.571)
wood=mat('wood','#C98848',RP,.3,.5,1.2,mix=1.0);dark=mat('dark','#9A5E33',RP,.25,.5,.6,mix=.7);deckm=mat('deck','#E0AE72',RP,.42,.55,.9,mix=.75)
ropem=mat('rope','#E3C48E','hessian_230',2.5,.9,.8,mix=.5);brass=mat('brass','#E8B548',rough=.28,metal=1)
sailm=mat('sail',tex='rough_linen',scale=2.2,rough=.85,bump=.9,img='main',mix=.7,sheen=.3);jibm=mat('jib',tex='rough_linen',scale=2.2,rough=.85,bump=.9,img='jib',mix=.7,sheen=.3);flagm=mat('flag',tex='rough_linen',scale=1,rough=.8,bump=.8,img='flag',mix=.7)
for m in(sailm,jibm,flagm):
    N,L=m.node_tree.nodes,m.node_tree.links;b=N['Principled BSDF'];tr=N.new('ShaderNodeBsdfTranslucent');mx=N.new('ShaderNodeMixShader');mx.inputs[0].default_value=.4;src=b.inputs['Base Color'].links[0].from_socket;L.new(src,tr.inputs[0]);L.new(b.outputs[0],mx.inputs[1]);L.new(tr.outputs[0],mx.inputs[2]);b.inputs['Emission Strength'].default_value=.22;L.new(src,b.inputs['Emission Color']);L.new(mx.outputs[0],N['Material Output'].inputs[0])
# hull
X0,X1,HB=-2.95,2.75,1.55
def beam(t): return HB*np.where(t<.42,.74+.26*np.sin(np.pi/2*np.clip(t/.42,0,1)),(1-np.clip((t-.42)/.58,0,1)**2.5)**.85)
def sheer(t): return 1.22+.5*np.clip((.42-t)/.42,0,1)**2+1.05*np.clip((t-.42)/.58,0,1)**2.1
def keel(t): return -.75+.75*np.clip((t-.62)/.38,0,1)**2.2+.25*np.clip((.2-t)/.2,0,1)**2
def hull(t,u,out=0.):
    t,u=np.broadcast_arrays(np.asarray(t,float),np.asarray(u,float));b,s,k=beam(t),sheer(t),keel(t);w=np.sin(np.pi/2*np.clip(u,0,1.2))**.62;y=b*w*(.9+.1*u)+out;z=k+(s-k)*u**1.25;x=X0+(X1-X0)*t+.85*u**1.2*np.clip((t-.45)/.55,0,1)**2.2-.28*u*np.clip((.3-t)/.3,0,1);return np.stack([x,y,z],-1)
t=np.linspace(0,1,120);NS=9
for sd in(-1,1):
    for j in range(NS):
        u=np.linspace(j/NS-.012,(j+1)/NS+.02,8);lap=.1*(1-(u-u[0])/(u[-1]-u[0]));P=hull(t[:,None],u[None],0);P[...,1]+=lap*np.clip((1.02-t)/.12,0.12,1)[:,None];P[...,1]*=sd
        uv=np.stack(np.broadcast_arrays(t[:,None]*6+j*1.37,u[None]*1.6+j*.31),-1);grid('strake',P if sd<0 else P[::-1],uv if sd<0 else uv[::-1],coral if j<6 else(cream if j==6 else blue),solid=.07,bevel=.018)
    g=hull(t,1.03);g[:,1]=(g[:,1]+.02)*sd;tube(g,.105,wood,16,uvs=1.2)
    r=hull(t[4:112],.885);r[:,1]=(r[:,1]+.17)*sd;rope(r,.045,ropem)
st=hull(np.ones(40),np.linspace(.0,1.22,40));st[:,1]=0;st[:,0]+=.03;st[-9:,0]-=np.linspace(0,.16,9)**1;tube(st,np.linspace(.13,.17,40),wood,16)
u=np.linspace(0,1.0,24);e=hull(np.zeros(24),u);tr=np.stack([np.stack([np.repeat(e[i,0]+.02,16),np.linspace(-e[i,1],e[i,1],16),np.repeat(e[i,2],16)],-1) for i in range(24)]);grid('transom',tr,np.stack(np.broadcast_arrays(np.linspace(0,1,16)[None]*2,u[:,None]*2),-1),wood,solid=.1)
tube(np.stack([np.repeat(e[-1,0],20),np.linspace(-e[-1,1],e[-1,1],20),np.repeat(e[-1,2]+.04,20)],1),.105,wood,16)
DZ=1.08
def deck(t): return np.minimum(sheer(t)-.2,DZ+.9*np.clip((t-.62)/.38,0,1)**2)
td=np.linspace(.01,.97,70);v=np.linspace(-1,1,30);P=np.zeros((70,30,3));q=hull(td,.86);P[...,0]=q[:,0:1];P[...,1]=(q[:,1:2]-.02)*v;P[...,2]=deck(td)[:,None];grid('deck',P,np.stack([P[...,0]*.55,P[...,1]*.55],-1),deckm)
for k in range(7): # ribs
    tt=.12+k*.12;r=hull(np.repeat(tt,12),np.linspace(.72,1,12))
    for sd in(-1,1): a=r.copy();a[:,1]=(a[:,1]-.05)*sd;tube(a,.055,wood,10)
# mast, spars
MX=.98;tube([(MX,.25,z) for z in np.linspace(.6,7.6,30)],np.linspace(.16,.1,30),wood,18);ball((MX,.25,7.65),.15,brass)
for z in(2.55,2.75,6.35): bpy.ops.mesh.primitive_torus_add(major_radius=.15,minor_radius=.045,location=(MX,.25,z));o=bpy.context.object;o.parent=SHIP;o.data.materials.append(brass);bpy.ops.object.shade_smooth()
B0,B1=np.array([MX-.08,.3,2.32]),np.array([-2.75,.62,2.5]);G0,G1=np.array([MX-.08,.3,6.45]),np.array([-2.55,.75,7.55])
tube([B0+(B1-B0)*k for k in np.linspace(0,1.05,20)],.085,dark,14);tube([G0+(G1-G0)*k for k in np.linspace(0,1.05,20)],.075,dark,14)
def cloth(c00,c10,c01,c11,bil,m,n=150,leech=0,fold=1.):
    a=np.linspace(0,1,n)[:,None];b=np.linspace(0,1,n)[None];c=[np.array(k,float) for k in(c00,c10,c01,c11)];P=((1-a)*(1-b))[...,None]*c[0]+(a*(1-b))[...,None]*c[1]+((1-a)*b)[...,None]*c[2]+(a*b)[...,None]*c[3];P=P.copy()
    B=(4*a*(1-a))**.8*(4*b*(1-b))**.7;P[...,1]+=bil*B;P[...,0]-=leech*4*b*(1-b)*a**2
    w=.045*fold*(np.sin(9*a+5*b*(1+a)+.6)*np.sin(np.pi*b)**.5+.6*np.sin(23*b-7*a)*a*(1-a)*2+.5*np.sin(40*a)*np.exp(-b*9)+.5*np.sin(38*a)*np.exp(-(1-b)*9));P[...,1]+=w
    return grid('cloth',P,np.stack(np.broadcast_arrays(a,1-b),-1)*np.array([1,-1])+np.array([0,1]),m,solid=.02)
off=np.array([0,0,.13]);cloth(B0+off,B1+off,G0-off,G1-off,.62,sailm,leech=-.12)
for k in np.linspace(.04,.97,12):
    for a0,a1,z in((B0,B1,.0),(G0,G1,0)):
        p=a0+(a1-a0)*k;an=np.linspace(0,6.283,20);tube(np.stack([np.repeat(p[0],20)+.015*np.sin(an),p[1]+.12*np.cos(an),p[2]+.12*np.sin(an)],1),.02,ropem,6)
bow=st[-1]+np.array([.02,0,.02]);cloth((MX+.28,.1,2.35),bow+[-.28,0,.2],(MX+.12,.22,6.1),(MX+.2,.2,6.25),-.3,jibm,n=110,fold=.7)
rope(bez(bow,(MX,.25,7.3),.02),.032,ropem);rope(bez((MX,.25,7.42),(-2.55,.75,7.6),.06),.028,ropem);rope(bez((MX,.25,7.1),(-2.95,.9,1.75),.05),.028,ropem);rope(bez((-2.5,.6,2.45),(-2.7,-.7,1.6),.1),.03,ropem)
# flag
a=np.linspace(0,1,60)[:,None];b=np.linspace(0,1,24)[None];P=np.zeros((60,24,3));P[...,0]=MX-.06-1.15*a;P[...,2]=7.58-.02-.6*b*(1-.0*a)-(.3*a)*(b-.5)*-1.4+.05*np.sin(7*a);P[...,1]=.25+.12*np.sin(8*a+1.5*b)*a**.6;grid('flag',P,np.stack(np.broadcast_arrays(a,1-b),-1),flagm,solid=.015)
# life ring on the near side, hung from the rail
tr_=.4;p=hull(tr_,.66)
def ring(c,R,r,tilt):
    for k in range(8):
        an=np.linspace(k*np.pi/4-.001,(k+1)*np.pi/4+.001,14);pts=np.stack([R*np.cos(an),0*an,R*np.sin(an)],1)@np.array(Matrix.Rotation(tilt,3,'X')).T+c;tube(pts,r,cream if k%2 else ringm,18)
    an=np.linspace(0,6.283,60);w=np.stack([(R+r*.95+.03*np.cos(an*4))*np.cos(an),0*an-r*.2,(R+r*.95+.03*np.cos(an*4))*np.sin(an)],1)@np.array(Matrix.Rotation(tilt,3,'X')).T+c;rope(w,.026,ropem)
ringm=mat('ring','#FFB52E',rough=.35,spec=.5);px=hull(.17,.74);ring(np.array([px[0],-px[1]-.2,px[2]-.02]),.33,.115,-.32)
rope(bez((px[0]-.1,-px[1]-.2,1.62),(px[0],-px[1]-.22,1.02)),.022,ropem)
# lantern on the bow, books on the deck
lx=np.array([2.45,-.02,2.0]);lant=mat('glass','#FFE9A8',rough=.1);lant.node_tree.nodes['Principled BSDF'].inputs['Emission Color'].default_value=(*lin('#FFCB57'),1);lant.node_tree.nodes['Principled BSDF'].inputs['Emission Strength'].default_value=1.6
bk=[('#3F86D2',.0,.86),('#7CCFA0',.14,.78),('#FFC83D',-.1,.7)];z=DZ+.02
for zz in(.09,.27): box((1.7,-.55,DZ+.02+zz),(.98,.74,.15),wood,(0,0,.05),.02)
box((1.7,-.55,DZ+.2),(.9,.66,.34),dark,(0,0,.05),.01);z+=.38
for c,ro,w in bk:
    cx=np.array([1.75,-.55,z+.1]);cm=mat('bk'+c,c,'rough_linen',1.2,.55,.6,mix=.5);pg=mat('pg','#FFF6E2',rough=.9)
    for dz in(-.085,.085): box(cx+[0,0,dz],(w,.62,.035),cm,(0,0,ro),.016)
    box(cx,(w*.94,.56,.14),pg,(0,0,ro),.01);sp=box(cx,(.05,.62,.2),cm,(0,0,ro),.022);sp.location=Vector(cx)+Matrix.Rotation(ro,3,'Z')@Vector((-w/2+.01,0,0));z+=.212
lx=np.array([1.75,-.5,z+.02]);ball(lx+[0,0,.21],.17,lant,sc=(1,1,1.05))
for zz,r in((.03,.17),(.4,.15)): bpy.ops.mesh.primitive_cylinder_add(radius=r,depth=.07,location=lx+[0,0,zz],vertices=40);o=bpy.context.object;o.parent=SHIP;o.data.materials.append(brass);b=o.modifiers.new('b','BEVEL');b.width=.02;b.segments=3;bpy.ops.object.shade_smooth()
for an in np.arange(0,6.28,1.5708)+.5: tube([lx+[.185*math.cos(an)*k,.185*math.sin(an)*k,zz] for zz,k in((.03,.8),(.21,1.02),(.4,.75))],.014,brass,8)
an=np.linspace(0,np.pi,20);tube(np.stack([lx[0]+.16*np.cos(an),0*an+lx[1],lx[2]+.42+.2*np.sin(an)],1),.014,brass,8)
# rope coil at the stern
an=np.linspace(0,6.283*3.6,150);rope(np.stack([-2.3+.3*np.cos(an),-.35+.24*np.sin(an),DZ+.06+an*.012],1),.045,ropem)
YAW=math.radians(-29);SHIP.rotation_euler=(math.radians(-1.5),math.radians(-2.0),YAW);SHIP.location=(0,0,.02)
# sea
def waves(x,y,seed=4):
    r=np.random.default_rng(seed);z=np.zeros_like(x)
    for lam,amp in((9,.17),(5.5,.13),(3.4,.08),(2.1,.05),(1.2,.026),(.7,.013)):
        for _ in range(3):
            th=r.normal(1.45,.55);p=r.uniform(0,6.28);k=6.283/lam;ph=k*(x*np.cos(th)+y*np.sin(th))+p;z+=amp*.72*(1-2*np.abs(np.sin(ph/2))**1.35)
    return z
n1,n2=1100,900;gx=np.sign(np.linspace(-1,1,n1))*np.abs(np.linspace(-1,1,n1))**1.7*60;gy=-11+(np.linspace(0,1,n2)**2.2)*130;X,Y=np.meshgrid(gx,gy);Z=waves(X,Y)*np.clip(1.15-Y/70,.25,1)
c,s_=math.cos(-YAW),math.sin(-YAW);lxx=c*X-s_*Y;lyy=s_*X+c*Y;tt=np.clip((lxx-X0)/(X1-X0+.3),0,1);wl=beam(tt)*.93;dy=np.abs(lyy)-wl;dx=np.maximum(np.maximum(X0-.1-lxx,lxx-X1-.15),0);dist=np.hypot(np.maximum(dy,0),dx)
Z=Z*np.clip(.35+dist*.5,0,1)+.1*np.exp(-dist*2.2);nz=np.random.default_rng(1);fn=sum(np.sin(X*f*np.cos(q)+Y*f*np.sin(q)+p_) for f,q,p_ in zip(nz.uniform(2,11,14),nz.uniform(0,6.28,14),nz.uniform(0,6.28,14)))/5
foam=np.clip(1.15-dist*2.1+fn*.42,0,1)*(dist<1.4)+np.clip(np.exp(-((dist-1.05+.12*fn)/.07)**2)*.8*(fn>-.35),0,1);crest=np.clip((Z-.2)*5+fn*.4-.12,0,1)*(Y<30);foam=np.clip(foam+crest*.85,0,1)
o=grid('sea',np.stack([X,Y,Z],-1),None,bpy.data.materials.new('sea'),None);me=o.data
for nm,d in(('foam',foam),('h',Z)): at=me.attributes.new(nm,'FLOAT','POINT');at.data.foreach_set('value',d.astype(np.float32).ravel())
m=me.materials[0];m.use_nodes=True;N,L=m.node_tree.nodes,m.node_tree.links;b=N['Principled BSDF'];b.inputs['Roughness'].default_value=.13;b.inputs['Specular IOR Level'].default_value=.45
ah,af=N.new('ShaderNodeAttribute'),N.new('ShaderNodeAttribute');ah.attribute_name='h';af.attribute_name='foam';cr=N.new('ShaderNodeValToRGB');cr.color_ramp.elements[0].position=.0;cr.color_ramp.elements[0].color=(*lin('#0E7490'),1);cr.color_ramp.elements[1].position=1;cr.color_ramp.elements[1].color=(*lin('#86DED2'),1);el=cr.color_ramp.elements.new(.5);el.color=(*lin('#25A5B4'),1);mr=N.new('ShaderNodeMapRange');mr.inputs[1].default_value=-.42;mr.inputs[2].default_value=.42;L.new(ah.outputs['Fac'],mr.inputs[0]);L.new(mr.outputs[0],cr.inputs[0]);mx=N.new('ShaderNodeMix');mx.data_type='RGBA'
tc=N.new('ShaderNodeTexCoord');vz=N.new('ShaderNodeTexVoronoi');vz.inputs['Scale'].default_value=5;L.new(tc.outputs['Object'],vz.inputs[0]);fs=N.new('ShaderNodeMath');fs.operation='MULTIPLY_ADD';L.new(vz.outputs[0],fs.inputs[0]);fs.inputs[1].default_value=-.55;L.new(af.outputs['Fac'],fs.inputs[2]);fr=N.new('ShaderNodeMapRange');fr.inputs[1].default_value=.0;fr.inputs[2].default_value=.35;L.new(fs.outputs[0],fr.inputs[0]);L.new(fr.outputs[0],mx.inputs[0]);L.new(cr.outputs[0],mx.inputs[6]);mx.inputs[7].default_value=(.93,.97,.95,1);L.new(mx.outputs[2],b.inputs['Base Color'])
ro=N.new('ShaderNodeMapRange');ro.inputs[3].default_value=.13;ro.inputs[4].default_value=.8;L.new(fr.outputs[0],ro.inputs[0]);L.new(ro.outputs[0],b.inputs['Roughness']);nt=N.new('ShaderNodeTexNoise');nt.inputs['Scale'].default_value=3.2;nt.inputs['Detail'].default_value=5;L.new(tc.outputs['Object'],nt.inputs[0]);bp=N.new('ShaderNodeBump');bp.inputs['Strength'].default_value=.35;bp.inputs['Distance'].default_value=.12;L.new(nt.outputs[0],bp.inputs['Height']);b2=N.new('ShaderNodeBump');b2.inputs['Strength'].default_value=.6;b2.inputs['Distance'].default_value=.05;L.new(fr.outputs[0],b2.inputs['Height']);L.new(bp.outputs[0],b2.inputs['Normal']);L.new(b2.outputs[0],b.inputs['Normal'])
# islands and clouds
def blob(cs,m,vox,disp,nscale):
    obs=[]
    for c_,r in cs: bpy.ops.mesh.primitive_ico_sphere_add(radius=r,subdivisions=4,location=c_);obs.append(bpy.context.object)
    bpy.ops.object.select_all(action='DESELECT');[o.select_set(True) for o in obs];bpy.context.view_layer.objects.active=obs[0];bpy.ops.object.join();o=bpy.context.object;r=o.modifiers.new('r','REMESH');r.mode='VOXEL';r.voxel_size=vox;r.use_smooth_shade=True;sm=o.modifiers.new('sm','SMOOTH');sm.factor=.8;sm.iterations=6;tx=bpy.data.textures.new('n','CLOUDS');tx.noise_scale=nscale;tx.noise_depth=3;d=o.modifiers.new('d','DISPLACE');d.texture=tx;d.strength=disp;d.texture_coords='GLOBAL';o.data.materials.append(m);return o
rnd=random.Random(7)
def isle(ix,iy,iw,ih,col,sand,trees):
    n=140;a=np.linspace(-1,1,n);X_,Y_=np.meshgrid(a,a);R=np.hypot(X_,Y_);nn=sum(np.sin(X_*f*np.cos(q)*iw/6+Y_*f*np.sin(q)*iw/6+p_)/f for f,q,p_ in zip(nz.uniform(1,7,9),nz.uniform(0,6.28,9),nz.uniform(0,6.28,9)));Zz=(np.clip(1-R**2,0,1)**1.3)*ih*(1+.22*nn)-.35*(R>.98)+.12
    grid('isle',np.stack([ix+X_*iw,iy+Y_*iw*.4,Zz],-1),None,mat('isl'+col,col,rough=.95),None);grid('sand',np.stack([ix+X_*iw*1.12,iy-.4+Y_*iw*.44,np.clip(1-R,0,1)*1.1-.05],-1),None,mat('snd'+col,sand,rough=1),None)
    cs=[]
    for k in range(trees):
        x=rnd.uniform(-.8,.8);y=rnd.uniform(-.7,.0);h=max(0,1-x*x-y*y)**1.3*ih;cs.append(((ix+x*iw,iy+y*iw*.4,h+.35),rnd.uniform(.45,1.0)*iw/11))
    blob(cs,mat('tr'+col,col,rough=.9),iw/90,iw*.02,iw*.03)
isle(-24,92,10,3.8,'#63B98A','#F3DDAE',46);isle(24,104,13,3.2,'#8CCDB0','#F5E6C4',30);isle(6,125,16,3.4,'#B2DDD0','#F2EAD2',26)
cm=mat('cloud','#FFFFFF',rough=1,spec=.1,sss=.5);cm.node_tree.nodes['Principled BSDF'].inputs['Emission Color'].default_value=(.8,.92,1,1);cm.node_tree.nodes['Principled BSDF'].inputs['Emission Strength'].default_value=.16
def cloud(cx,cy,cz,w):
    cs=[]
    for k in range(26):
        a=rnd.uniform(-1,1);e_=(1-a*a)**.5;cs.append(((cx+a*w,cy+rnd.uniform(-.25,.25)*w,cz+rnd.uniform(0,.34)*w*e_),w*rnd.uniform(.12,.27)*(.55+.6*e_)))
    blob(cs,cm,w/38,w*.07,w*.16)
for q in {'tablet':((-14,70,6.6,4.2),(12,80,8.6,4.4),(33,84,6.5,3.6)),'phone':((-9,70,17.5,4.4),(9,80,22,5.2),(-3,92,29,4.4))}[SHAPE]: cloud(*q)
# light and sky
W=bpy.data.worlds.new('w');S.world=W;W.use_nodes=True;N,L=W.node_tree.nodes,W.node_tree.links;bg=N['Background'];e=N.new('ShaderNodeTexEnvironment');e.image=bpy.data.images.load(T+'sky.hdr');tc=N.new('ShaderNodeTexCoord');mp=N.new('ShaderNodeMapping');mp.inputs['Rotation'].default_value[2]=math.radians(float(A.get('rot',150)));L.new(tc.outputs['Generated'],mp.inputs[0]);L.new(mp.outputs[0],e.inputs[0]);L.new(e.outputs[0],bg.inputs[0]);bg.inputs[1].default_value=float(A.get('env',.75))
b2=N.new('ShaderNodeBackground');sp=N.new('ShaderNodeSeparateXYZ');L.new(tc.outputs['Generated'],sp.inputs[0]);rp=N.new('ShaderNodeValToRGB');E=rp.color_ramp.elements;E[0].position=0;E[0].color=(*[c*1.22 for c in lin('#FFF0D2')],1);q_=.34 if SHAPE=='tablet' else 1;E[1].position=.3*q_;E[1].color=(*lin('#57BFEA'),1);k_=E.new(.035*q_);k_.color=(*lin('#DDF4EE'),1);k_=E.new(.12*q_);k_.color=(*lin('#9ADFF2'),1);L.new(sp.outputs['Z'],rp.inputs[0]);L.new(rp.outputs[0],b2.inputs[0]);lp=N.new('ShaderNodeLightPath');ms=N.new('ShaderNodeMixShader');L.new(lp.outputs['Is Camera Ray'],ms.inputs[0]);L.new(bg.outputs[0],ms.inputs[1]);L.new(b2.outputs[0],ms.inputs[2]);L.new(ms.outputs[0],N['World Output'].inputs[0])
sn=bpy.data.lights.new('sun','SUN');sn.energy=float(A.get('sun',4.4));sn.angle=.035;sn.color=(1,.9,.74);so=link(bpy.data.objects.new('sun',sn));so.rotation_euler=Vector((.62,1,-.95)).to_track_quat('-Z','Y').to_euler()
# camera: U = pixels per unit at the boy
cam=bpy.data.cameras.new('c');co=link(bpy.data.objects.new('c',cam));S.camera=co
FW,FH,U,BX,FY={'tablet':(1024,696,68,312,574),'phone':(411,891,48.5,176,668)}[SHAPE];U=float(A.get('u',U))
S.render.resolution_x,S.render.resolution_y=int(FW*K),int(FH*K);D=34;EL=math.radians(11);tgt=Vector((-.62,-.55,DZ+.0));tgt=SHIP.matrix_basis@tgt
fw=Vector((0,math.cos(EL),-math.sin(EL)));up=Vector((0,math.sin(EL),math.cos(EL)));co.location=tgt-fw*D;co.rotation_euler=(-fw).to_track_quat('Z','Y').to_euler();M=max(FW,FH);cam.sensor_fit='AUTO';cam.sensor_width=36;cam.lens=36*D*U/M;cam.shift_x=(FW/2-BX)/M;cam.shift_y=-(FH/2-FY)/M;cam.clip_end=500

sys.path.insert(0,H);import kid
g=kid.build(*[A.get(k,d) for k,d in(('outfit','sekolah'),('scarf','cocok'),('pattern','tegak'),('item','pensil_merah'),('pose','angkat'))],yaw=float(A.get('ang',0)));g.scale=(1.28,)*3;g.location=tgt+Vector((0,0,float(A.get('lift',0))))
if 'kid' not in A.get('what','').split(','): g.scale[1]*=.4;g.location.y-=.35 # only his shadow is seen: thin, so the rope and the sail do not run through him

def under(o,r):
    while o:
        if o==r:return True
        o=o.parent
    return False
M_=[o for o in S.objects if o.type=='MESH'];KID=[o for o in M_ if under(o,g)];SHP=[o for o in M_ if under(o,SHIP)];CLD=[o for o in M_ if o.data.materials and o.data.materials[0] and o.data.materials[0].name.startswith('cloud')];REST=[o for o in M_ if o not in KID and o not in SHP and o not in CLD]
def go(name,show,hold=(),trans=True,spp=None):
    for o in M_:
        o.visible_camera=o in show or o in hold;o.is_holdout=o in hold
    S.render.film_transparent=trans;S.cycles.samples=spp or SPP;S.render.image_settings.color_mode='RGBA' if trans else 'RGB';S.render.filepath=OUT+name+'.png';bpy.ops.render.render(write_still=True)
# a board where he stands: what of it the ship hides is the front rim, wide enough for every pose
bpy.ops.mesh.primitive_plane_add(size=1,location=tgt+Vector((0,-.1,1.0)),rotation=(math.pi/2,0,0));SL=bpy.context.object;SL.scale=(3.3,2,1);SL.visible_camera=False;SL.visible_shadow=False;SL.visible_diffuse=SL.visible_glossy=SL.visible_transmission=False;M_.append(SL)
W_=A.get('what','bg,cloud,ship,shiph,slab,slabh').split(',')
P_={'slab':lambda:go('slab',[SL],spp=4),'slabh':lambda:go('slabh',[SL],SHP,spp=4),'bg':lambda:go('bg',REST,trans=False),'cloud':lambda:go('cloud',CLD,REST),'ship':lambda:go('ship',SHP),'shiph':lambda:go('shiph',SHP,REST,spp=4),'kid':lambda:go('kid',KID),'kidh':lambda:go('kidh',KID,SHP,spp=4)}
for w in W_:P_[w]()
