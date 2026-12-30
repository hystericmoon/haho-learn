"""The 12 full scenes (ill_* and story_scene_*). Same kit, sea and sky as the home screen.
ART_WORK=<folder> python pemandangan.py home_hero desert_night ... | all  [spp=64 t=2 k=1]   (k=.5 = half size draft)"""
import sys,os,random;sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
import kit,ikon,bmesh
V=Vector;R=random.Random(5)

# ---------- scene, camera
def sky(stops):
    """what the camera sees behind everything: [(height in the picture from the top 0..1, colour)]; the light stays the HDRI"""
    w=bpy.context.scene.world;N,L=w.node_tree.nodes,w.node_tree.links;bg=N['Background'];tc=N.new('ShaderNodeTexCoord');sp=N.new('ShaderNodeSeparateXYZ');L.new(tc.outputs['Window'],sp.inputs[0])
    rp=N.new('ShaderNodeValToRGB');E=rp.color_ramp.elements;st=sorted((1-v,c) for v,c in stops)
    while len(E)<len(st):E.new(.5)
    for e,(p,c) in zip(E,st):e.position=p;e.color=(*[x/1.16+.006 for x in lin(c)],1)
    L.new(sp.outputs['Y'],rp.inputs[0]);b2=N.new('ShaderNodeBackground');L.new(rp.outputs[0],b2.inputs[0]);lp=N.new('ShaderNodeLightPath');ms=N.new('ShaderNodeMixShader');L.new(lp.outputs['Is Camera Ray'],ms.inputs[0]);L.new(bg.outputs[0],ms.inputs[1]);L.new(b2.outputs[0],ms.inputs[2]);L.new(ms.outputs[0],N['World Output'].inputs[0])
    bpy.context.scene.render.film_transparent=False
class Cam:
    """fixed camera: looks at `at` from `dist`, el = degrees looking down, w:h of the picture"""
    def __init__(s,at,el,dist,lens,w,h):
        s.at,s.el,s.dist,s.lens,s.asp=V(at),el,dist,lens,h/w;e=math.radians(el);s.f=V((0,math.cos(e),-math.sin(e)));s.up=V((0,math.sin(e),math.cos(e)));s.pos=s.at-s.f*dist
    def ray(s,u,v):return (s.f+V((1,0,0))*(u-.5)*36/s.lens+s.up*(.5-v)*36/s.lens*s.asp)
    def z(s,u,v,z=0.):
        """point of the picture (u,v from top left) on the level z"""
        d=s.ray(u,v);return s.pos+d*((z-s.pos.z)/d.z)
    def y(s,u,v,y):
        d=s.ray(u,v);return s.pos+d*((y-s.pos.y)/d.y)
    def wide(s,y):return 36/s.lens*(V((0,y,s.at.z))-s.pos).dot(s.f) # width of the picture at depth y
    def horizon(s):return .5-math.tan(math.radians(s.el))*s.lens/36/s.asp
    def opt(s):return dict(el=s.el,at=tuple(s.at),dist=s.dist,lens=s.lens,fit=False,pad=0,ss=1)
def area(loc,power,col,size,to):
    l=bpy.data.lights.new('a','AREA');l.energy=power;l.color=col;l.size=size;o=link(bpy.data.objects.new('a',l));o.location=loc;o.rotation_euler=(V(to)-V(loc)).to_track_quat('-Z','Y').to_euler();o.visible_camera=False;return o
def flat(col,e=1.):
    """pure glowing colour, not touched by light"""
    m=bpy.data.materials.new('flat');m.use_nodes=True;N,L=m.node_tree.nodes,m.node_tree.links;n=N.new('ShaderNodeEmission');n.inputs[0].default_value=(*[x/1.16 for x in lin(col)],1);n.inputs[1].default_value=e;L.new(n.outputs[0],N['Material Output'].inputs[0]);return m
def inst(o,loc,rot=(0,0,0),sc=1,parent=None):
    q=link(bpy.data.objects.new('i',o.data));q.location=loc;q.rotation_euler=rot;q.scale=(sc,)*3 if np.isscalar(sc) else sc;q.parent=parent
    for m in o.modifiers:
        n=q.modifiers.new(m.name,m.type)
        for p in m.bl_rna.properties:
            if not p.is_readonly:
                setattr(n,p.identifier,getattr(m,p.identifier))
    return q
def since(before):return [o for o in bpy.context.scene.objects if o not in before and o.parent is None]
def made(fn,loc,sc,rot=(0,0,0)):
    """build something with fn (standing near the origin) and put it at loc"""
    b=set(bpy.context.scene.objects);fn();new=since(b);g=group(loc=loc,sc=sc,rot=rot)
    for o in new:o.parent=g
    return g

# ---------- nature
def terrain(fn,x0,x1,y0,y1,m,nx=300,ny=240,col=None,bias=1.6,**k):
    """ground z=fn(X,Y) (numpy); rows are denser near y0. col(X,Y,Z)->(...,3) linear colours overrides the material colour"""
    u=np.linspace(0,1,nx);v=np.linspace(0,1,ny)**bias;X,Y=np.meshgrid(x0+(x1-x0)*u,y0+(y1-y0)*v,indexing='ij');Z=fn(X,Y)*np.ones_like(X)
    P=np.stack([X,Y,Z],-1).reshape(-1,3);I=np.arange(nx*ny).reshape(nx,ny);F=np.stack([I[:-1,:-1],I[1:,:-1],I[1:,1:],I[:-1,1:]],-1).reshape(-1,4)
    d=bpy.data.meshes.new('t');d.from_pydata(P.tolist(),[],F.tolist());d.polygons.foreach_set('use_smooth',[True]*len(d.polygons));o=link(bpy.data.objects.new('t',d));d.materials.append(m)
    if col is not None:paintv(o,col(X,Y,Z).reshape(-1,3))
    return o
def paintv(o,rgb,name='c'):
    """colour per point, fed into the material's base colour (keeping its relief)"""
    a=o.data.attributes.new(name,'FLOAT_COLOR','POINT');a.data.foreach_set('color',np.concatenate([rgb,np.ones((len(rgb),1))],1).astype(np.float32).ravel())
    m=o.data.materials[0];N,L=m.node_tree.nodes,m.node_tree.links;b=N['Principled BSDF'];n=N.new('ShaderNodeAttribute');n.attribute_name=name;L.new(n.outputs['Color'],b.inputs['Base Color'])
def L3(h):return np.array(lin(h))
def mixc(a,b,t):t=np.clip(t,0,1)[...,None];return a*(1-t)+b*t
def smooth(a,b,x):t=np.clip((x-a)/(b-a),0,1);return t*t*(3-2*t)
def noise2(X,Y,sc,seed=1,n=8):
    r=np.random.default_rng(seed);z=0
    for f,q,p in zip(r.uniform(.6,1.6,n),r.uniform(0,6.28,n),r.uniform(0,6.28,n)):z=z+np.sin((X*np.cos(q)+Y*np.sin(q))*f*sc+p)
    return z/n*1.8
def sea(x0,x1,y0,y1,foam=None,shallow=None,amp=1.,z0=0.,nx=700,ny=600):
    """the sea of the home screen (docs/hari-ini/layers.py): same waves, colours and foam"""
    def waves(x,y):
        r=np.random.default_rng(4);z=np.zeros_like(x)
        for lam,a in((9,.17),(5.5,.13),(3.4,.08),(2.1,.05),(1.2,.026),(.7,.013)):
            for _ in range(3):
                th=r.normal(1.45,.55);p=r.uniform(0,6.28);k=6.283/lam;ph=k*(x*np.cos(th)+y*np.sin(th))+p;z+=a*.72*(1-2*np.abs(np.sin(ph/2))**1.35)
        return z
    m=bpy.data.materials.new('sea');m.use_nodes=True
    u=np.linspace(-1,1,nx);u=np.sign(u)*np.abs(u)**1.5;v=np.linspace(0,1,ny)**2.2
    X,Y=np.meshgrid((x0+x1)/2+(x1-x0)/2*u,y0+(y1-y0)*v,indexing='ij');Z=waves(X,Y)*np.clip(1.15-(Y-y0)/80,.25,1)*amp+z0
    F=foam(X,Y) if foam else 0*X;fn=noise2(X,Y,6,9,14);F=np.clip(F+np.clip((Z-z0-.27*amp)*4+fn*.4-.2,0,1)*(Y<y0+40)*.6,0,1);H=shallow(X,Y) if shallow else 0*X
    P=np.stack([X,Y,Z],-1).reshape(-1,3);I=np.arange(nx*ny).reshape(nx,ny);Fc=np.stack([I[:-1,:-1],I[1:,:-1],I[1:,1:],I[:-1,1:]],-1).reshape(-1,4)
    d=bpy.data.meshes.new('sea');d.from_pydata(P.tolist(),[],Fc.tolist());d.polygons.foreach_set('use_smooth',[True]*len(d.polygons));o=link(bpy.data.objects.new('sea',d));d.materials.append(m)
    for nm,val in(('foam',F),('h',(Z-z0)/max(amp,.3)),('sh',H)):a=d.attributes.new(nm,'FLOAT','POINT');a.data.foreach_set('value',val.astype(np.float32).ravel())
    N,L=m.node_tree.nodes,m.node_tree.links;b=N['Principled BSDF'];b.inputs['Specular IOR Level'].default_value=.45
    at={}
    for nm in('foam','h','sh'):at[nm]=N.new('ShaderNodeAttribute');at[nm].attribute_name=nm
    cr=N.new('ShaderNodeValToRGB');E=cr.color_ramp.elements;E[0].position=0;E[0].color=(*lin('#0E7490'),1);E[1].position=1;E[1].color=(*lin('#86DED2'),1);e=E.new(.5);e.color=(*lin('#25A5B4'),1)
    mr=N.new('ShaderNodeMapRange');mr.inputs[1].default_value=-.42;mr.inputs[2].default_value=.42;L.new(at['h'].outputs['Fac'],mr.inputs[0]);L.new(mr.outputs[0],cr.inputs[0])
    ms=N.new('ShaderNodeMix');ms.data_type='RGBA';L.new(at['sh'].outputs['Fac'],ms.inputs[0]);L.new(cr.outputs[0],ms.inputs[6]);ms.inputs[7].default_value=(*lin('#8FE6D4'),1)
    tc=N.new('ShaderNodeTexCoord');vz=N.new('ShaderNodeTexVoronoi');vz.inputs['Scale'].default_value=5;L.new(tc.outputs['Object'],vz.inputs[0]);fs=N.new('ShaderNodeMath');fs.operation='MULTIPLY_ADD';L.new(vz.outputs[0],fs.inputs[0]);fs.inputs[1].default_value=-.55;L.new(at['foam'].outputs['Fac'],fs.inputs[2])
    fr=N.new('ShaderNodeMapRange');fr.inputs[2].default_value=.35;L.new(fs.outputs[0],fr.inputs[0]);mx=N.new('ShaderNodeMix');mx.data_type='RGBA';L.new(fr.outputs[0],mx.inputs[0]);L.new(ms.outputs[2],mx.inputs[6]);mx.inputs[7].default_value=(.93,.97,.95,1);L.new(mx.outputs[2],b.inputs['Base Color'])
    ro=N.new('ShaderNodeMapRange');ro.inputs[3].default_value=.13;ro.inputs[4].default_value=.8;L.new(fr.outputs[0],ro.inputs[0]);L.new(ro.outputs[0],b.inputs['Roughness'])
    nt=N.new('ShaderNodeTexNoise');nt.inputs['Scale'].default_value=3.2;nt.inputs['Detail'].default_value=5;L.new(tc.outputs['Object'],nt.inputs[0]);bp=N.new('ShaderNodeBump');bp.inputs['Strength'].default_value=.35;bp.inputs['Distance'].default_value=.12;L.new(nt.outputs[0],bp.inputs['Height']);L.new(bp.outputs[0],b.inputs['Normal'])
    return o
def blob(cs,m,vox,disp=0,nscale=1,sm=4):
    """balls [(centre,radius)] melted into one soft lump"""
    bm=bmesh.new()
    for c,r in cs:bmesh.ops.create_icosphere(bm,subdivisions=3,radius=r,matrix=Matrix.Translation(V(c)))
    d=bpy.data.meshes.new('b');bm.to_mesh(d);bm.free();o=link(bpy.data.objects.new('b',d));d.materials.append(m);r=o.modifiers.new('r','REMESH');r.mode='VOXEL';r.voxel_size=vox;r.use_smooth_shade=True
    s=o.modifiers.new('sm','SMOOTH');s.factor=.8;s.iterations=sm
    if disp:t=bpy.data.textures.new('n','CLOUDS');t.noise_scale=nscale;t.noise_depth=2;q=o.modifiers.new('d','DISPLACE');q.texture=t;q.strength=disp;q.texture_coords='GLOBAL'
    return o
def cloud(c,w,col='FFFFFF',e=.2,ec=(.82,.92,1)):
    m=M('cloud',col,rough=1,spec=.08,sss=.4,clay=.35);I=m.node_tree.nodes['Principled BSDF'].inputs;I['Emission Color'].default_value=(*ec,1);I['Emission Strength'].default_value=e;cx,cy,cz=c
    cs=[((cx+a*w,cy,cz+w*z),w*r) for a,z,r in((-.72,0,.24),(-.36,.12,.36),(.08,.24,.46),(.5,.1,.34),(.8,-.01,.22),(-.05,-.02,.34),(.3,-.02,.3))]
    return blob(cs,m,w/40,w*.03,w*.2)
def rock(c,r,col='B9A48C',sc=(1,.9,.7)):
    d=[(c,r),((c[0]+r*.6*sc[0],c[1],c[2]-r*.2),r*.6),((c[0]-r*.5,c[1]+r*.2,c[2]-r*.25),r*.55)];o=blob(d,stone(col,mix=.6),r/14,r*.25,r*.7,2);return o
def frond(base,az,L,up,droop,m,w=.22,twist=0):
    ca,sa=math.cos(az),math.sin(az)
    def fn(u,v):
        x=u*L;z=up*u*L-droop*u*u*L;hw=w*L*max(math.sin(math.pi*min(u*.93+.04,1)),0)**.6*(1-.34*((u*9)%1)*(u>.08));q=(v-.5)*2;y=q*hw;z+=-abs(q)*hw*.55+hw*.25
        return (base[0]+ca*x-sa*y,base[1]+sa*x+ca*y,base[2]+z)
    sheet(fn,108,12,m,thick=L*.018);tube([fn(u,.5) for u in np.linspace(0,.92,8)],list(np.linspace(L*.022,L*.006,8)),m,n=4)
def palm(base,h,lean=(.25,0),r=None,leaf=None,nut=True,trunk=None,n=8,seed=1,fl=.55):
    r=r or h*.052;rr=random.Random(seed);b=V(base);top=b+V((lean[0]*h,lean[1]*h,h));mid=b+V((lean[0]*h*.25,lean[1]*h*.25,h*.55))
    P=[b*(1-t)**2+mid*2*t*(1-t)+top*t*t for t in np.linspace(0,1,90)];rad=[r*(1.15-.45*t)*(1+.26*((t*11)%1)) for t in np.linspace(0,1,90)]
    tube(P,rad,trunk or M('trunk','B5773F',tx='hessian_230',scale=1.5,mix=.7,bump=.6,rough=.8,clay=.5),n=0)
    lm=[leaf or leafm('3DA44F'),leafm('63BC4A')] if not leaf else [leaf,leaf]
    for i in range(n):
        a=i*2*math.pi/n+rr.uniform(-.2,.2)+.35;frond(top+V((0,0,h*.01)),a,h*fl*rr.uniform(.85,1.08),rr.uniform(.45,.85),rr.uniform(.8,1.15),lm[i%2])
    for i in range(3):a=i*2.1-.4;frond(top,a+.9,h*fl*.6,1.3,.8,lm[0],w=.18)
    if nut:
        for dx,dy,dz in((-1.15,-.8,-1.3),(1.15,-.6,-1.45),(.05,-1.35,-2.0)):ball(top+V((dx*r*1.1,dy*r*1.1,dz*r)),r*.98,wood('A9672F',mix=.6),seg=24)
def leaf_mesh(m,l=1.,w=.42,t=.05):
    """one pointed leaf lying along +x, kept out of view; copy it with inst()"""
    P=[(x*l,w*l*math.sin(math.pi*x)**.8*.5) for x in np.linspace(0,1,9)];P+=[(x,-y) for x,y in P[-2:0:-1]];o=plate(P,t*l,m,flat=True,bev=t*l*.3);o.location=(0,0,-999);return o
def clump(c,r,leaf,n,sc=1,flatz=.75):
    for i in range(n):
        while True:
            p=V((R.uniform(-1,1),R.uniform(-1,1),R.uniform(-1,1)))
            if .35<p.length<1:break
        inst(leaf,V(c)+V((p.x*r,p.y*r,p.z*r*flatz)),(R.uniform(-.8,.8),R.uniform(-.9,.5),R.uniform(0,6.28)),sc*R.uniform(.75,1.2))
def bush(c,r,col='3FA653',n=None):
    m=leafm(col);lf=leaf_mesh(m,r*.62,.6,.1);ball(V(c)+V((0,0,r*.1)),r*.55,m,sc=(1,1,.8),seg=24);clump(V(c)+V((0,0,r*.25)),r,lf,n or 90,1,.7)
def tuft(c,h,m,n=7,spread=.5):
    for i in range(n):
        a=i*2*math.pi/n+R.random();d=V((math.cos(a),math.sin(a),0))*h*spread*R.uniform(.4,1);tube([V(c),V(c)+d*.4+V((0,0,h*.7)),V(c)+d+V((0,0,h*R.uniform(.75,1.05)))],[h*.07,h*.055,h*.012],m,n=4)
def pot(c,s,col='D8683C'):
    cyl(c,.34*s,.55*s,clay(col),r2=.46*s);cyl((c[0],c[1],c[2]+.52*s),.52*s,.13*s,clay(col));cyl((c[0],c[1],c[2]+.62*s),.42*s,.04*s,clay('6B4226'))

# ---------- 1 home: the study desk
def home_hero(w,h):
    reset(**RS);sky([(0,'#FFF3D8'),(.45,'#FCEFD6'),(1,'#A9DDEA')])
    c=Cam((0,0,.45),24,17.3,62,w,h)
    top=wood('E3A45C',mix=.75);leg=wood('C8853F')
    box((0,0,-.19),(7.9,4.3,.38),top,bev=.14);box((0,0,-.55),(7.2,3.7,.4),leg,bev=.05)
    for x in(-3.5,3.5):
        for y in(-1.65,1.65):box((x,y,-2.9),(.46,.46,4.6),leg,bev=.1)
    cloth=linen('2A9D8F');box((-1.0,-.45,.03),(4.6,3.0,.07),cloth,bev=.02)
    for s in(-1,1):box((-1.0,-.45+s*1.36,.07),(4.6,.09,.02),linen('FFF6E2'),bev=.008)
    g=group(loc=(-1.1,-.55,.1),sc=1.3,rot=(0,0,.06));book_open(linen('EF5A48'),parent=g,ribbon=linen('FFD02E'))
    made(ikon.subj_math,(.75,1.25,.02),1.1,(0,0,.08))
    # pencils in a glass jar
    jx,jy=2.85,-.1;see=M('jar','7FD6DA',rough=.04,spec=.8);see.node_tree.nodes['Principled BSDF'].inputs['Alpha'].default_value=.3
    lathe([(.66,.02),(.73,.1),(.75,1.38),(.78,1.45)],see,loc=(jx,jy,0));cyl((jx,jy,0),.7,.12,clay('2A9D8F',rough=.25))
    tube([(jx+.78*math.cos(a),jy+.78*math.sin(a),1.45) for a in np.linspace(0,2*pi,40)[:-1]],.065,clay('2A9D8F',rough=.25),cyclic=True,n=2)
    for i,(col,a,b,H) in enumerate((('EF5A48',-.34,.0,2.5),('FFD02E',-.1,.28,2.85),('2F86DD',.16,-.18,2.65),('45B06C',.38,.12,2.35),('9C7BF2',.04,-.34,2.2))):
        q=group(loc=(jx+a*.7,jy+b*.6,.16),rot=(-b*.3,a*.75,0));p=paint(col,wear=.5,mix=.4);cyl((0,0,0),.17,H-.55,p,seg=6,bev=.02,parent=q,smooth=False)
        cyl((0,0,H-.55),.17,.38,wood('F0C68E',mix=.5),r2=.06,seg=6,bev=.005,parent=q,smooth=False);cyl((0,0,H-.17),.062,.14,p,r2=.012,seg=12,bev=.008,parent=q)
    # ruler and two clay stars
    q=group(loc=(2.35,-1.5,.07),rot=(0,0,.45));box((0,0,0),(2.3,.42,.12),wood('F2C879',mix=.7),bev=.04,parent=q)
    for i in range(9):box((-.96+i*.24,.1,.062),(.045,.2 if i%2==0 else .12,.02),clay('7A4A24'),bev=.008,parent=q)
    y=clay('FFD02E',rough=.38,coat=.3)
    for u,v,s,rz in((.155,.26,.62,.25),(.275,.135,.42,-.3)):
        p=c.y(u,v,.9);puff(star(1,.6,soft=.3),.75,y,loc=p,sc=(s,s,s),rot=(0,rz,.2))
    # floor and a soft shadow under the desk
    terrain(lambda X,Y:-5.2+0*X,-30,30,-12,6,clay('F6DDB0',clay=.5),40,40)
    return c.opt()

# ---------- 2 login: calm sea, island on the right, the coral boat
def ship(loc,yaw,sc):
    """Haho's ship, the very same code as the home screen (from # materials up to the camera part)"""
    src=open(os.path.join(HERE,'..','hari-ini','layers.py')).read();a=src.index('def lin(h):');b=src.index('YAW=math.radians')
    S=bpy.context.scene;ns=dict(bpy=bpy,math=math,np=np,Mathutils=None,Matrix=Matrix,Vector=Vector,S=S,T=kit.T,link=link)
    exec(src[a:b],ns);SH=ns['SHIP'];SH.location=loc;SH.rotation_euler=(math.radians(-1.5),math.radians(-2),yaw);SH.scale=(sc,)*3;return SH
def login_world(w,h):
    reset(**{**RS,'sun':4.3});sky([(0,'#63C2EC'),(.2,'#9ADBF2'),(.38,'#D9F3EE'),(.49,'#FFF0D2'),(1,'#FFF0D2')])
    c=Cam((0,4,3.5),1,27,45,w,h)
    bx=c.z(.625,.775).x;by=c.z(.625,.775).y;IX,IY=10.2,10.0
    def foam(X,Y):
        d=np.hypot((X-bx)/2.1,(Y-by)/.8);f=np.clip(1.25-d*1.1+noise2(X,Y,5,3)*.5,0,1)*(d<1.3)
        q=np.hypot((X-IX)/7.2,(Y-IY)/4.0);return np.clip(f*.8+np.clip(1-abs(q-1.03)/.09,0,1)*.9,0,1)
    sea(-50,50,-14,170,foam=foam,shallow=lambda X,Y:np.clip(1.7-np.hypot((X-IX)/7.2,(Y-IY)/4.0),0,1)*.9,amp=.45)
    ship((bx,by,.1),math.radians(-24),.7)
    # the island
    def isle(X,Y):
        X=(X-IX)/.88+9.6;Y=(Y-IY)/.88+15
        q=np.hypot((X-9.6)/8.0,(Y-15)/4.4)+noise2(X,Y,.9,5)*.05
        return -.8+1.25*smooth(1.08,.82,q)+2.5*np.exp(-(((X-11.4)/3.3)**2+((Y-17)/2.4)**2))+1.2*np.exp(-(((X-7.2)/2.2)**2+((Y-16.5)/1.8)**2))
    terrain(isle,IX-9,IX+9,IY-6,IY+8,clay('FFFFFF'),260,220,col=lambda X,Y,Z:mixc(L3('#F6D58C'),mixc(L3('#63C255'),L3('#35984A'),(Z-1)/1.6),smooth(.45,.75,Z)),bias=1)
    def at_(x,y):return IX+(x-9.6)*.88,IY+(y-15)*.88
    def onz(x,y):return float(isle(*map(np.array,at_(x,y))))-.1
    for x,y,H,l,s in((5.3,13.6,4.4,-.22,3),(7.0,14.6,5.6,-.04,4),(13.2,14.0,4.8,.2,5)):palm((*at_(x,y),onz(x,y)),H*1.08,(l,-.05),seed=s,fl=.5)
    for x,y,r in((8.6,13.2,.8),(10.2,14.5,1.0),(11.8,13.3,.75),(9.4,16.6,.9),(12.6,16.5,1.0),(6.3,13,.5)):bush((*at_(x,y),onz(x,y)+r*.3),r,R.choice(['3FA653','2E9150','6CC04A']),70)
    for x,y,r in((3.4,13.4,.55),(4.3,12.6,.34),(14.6,12.4,.7),(9.2,11.4,.3)):rock((*at_(x,y),onz(x,y)+.15),r,'C9B49C')
    for x,y,col in((7.7,12.2,'F2708A'),(8.4,11.9,'FFD02E'),(11,12,'F2708A'),(12.2,11.9,'9C7BF2')):
        z=onz(x,y)+.25;x,y=at_(x,y)
        for k in range(5):a=k*2*pi/5;ball((x+.17*math.cos(a),y,z+.17*math.sin(a)),.13,clay(col),seg=16)
        ball((x,y-.1,z),.1,clay('FFF6E2'),seg=16)
    # far islands, as on the home screen
    for x,y,a,b,col in((26,110,15,3.6,'8CCDB0'),(2,135,13,2.6,'B2DDD0')):
        m=clay(col,rough=.9);blob([((x+i*a*.28,y,-.6+b*.2*(1-i*i/9)),a*.3*(1-abs(i)*.14)*.7) for i in range(-3,4)],m,a/50,a*.02,a*.1).scale=(1,1,.7)
    for u,v,wd in((.63,.2,3.4),(.87,.13,4.4),(.37,.075,2.2),(.99,.34,2.8)):
        p=c.y(u,v,42);cloud(tuple(p),wd*1.0)
    return c.opt()

# ---------- 3 the map of Indonesia, seen from straight above
def mapmask():
    """land of the old map by colour, smoothed (numpy only)"""
    from PIL import Image,ImageFilter
    p=os.path.join(HERE,'..','..','app/src/main/res/drawable-nodpi/ill_map_bg.webp');old=os.path.join(W,'old_ill_map_bg.png');im=Image.open(old if os.path.exists(old) else p).convert('RGB')
    a=np.asarray(im,np.float32);r,g,b=a[...,0],a[...,1],a[...,2]
    green=(g-b>14)&(g>r-18);sand=(r-b>28)&(r>g-4);land=green|sand
    yy,xx=np.mgrid[0:675,0:1200]
    land&=~((yy<34)|((xx<44)&(yy<560))&~((xx>40)&(yy>140))|(xx<20)|(yy>640))
    land&=~(((xx>1162)&(yy<325)));land&=~((xx-1047)**2+(yy-570)**2<95**2);land&=~((xx>420)&(xx<515)&(yy>505)&(yy<590))
    land&=~((yy<64)&(xx>1110))
    # the slanted old frame
    land&=~(yy<36-xx*.028);land&=~(xx<30-(yy-30)*.05)
    m=Image.fromarray((land*255).astype(np.uint8));m=m.filter(ImageFilter.MaxFilter(5)).filter(ImageFilter.MinFilter(5)).filter(ImageFilter.GaussianBlur(1.3))
    return np.asarray(m,np.float32)/255>.5
def dist_in(mask,n):
    """how many pixels inside the mask, up to n (smooth enough for shores)"""
    d=np.zeros(mask.shape,np.float32);m=mask.copy()
    for i in range(n):
        d+=m;e=m&np.roll(m,1,0)&np.roll(m,-1,0)&np.roll(m,1,1)&np.roll(m,-1,1)
        if i%2:e&=np.roll(np.roll(m,1,0),1,1)&np.roll(np.roll(m,-1,0),-1,1)&np.roll(np.roll(m,1,0),-1,1)&np.roll(np.roll(m,-1,0),1,1)
        m=e
    return d
def blur(a,r):
    a=a.astype(np.float64)
    for _ in range(2):
        for ax in(0,1):
            p=np.pad(a,[(r+1,r) if i==ax else (0,0) for i in(0,1)],'edge');c=np.cumsum(p,ax);n=a.shape[ax];a=(np.take(c,range(2*r+1,2*r+1+n),ax)-np.take(c,range(n),ax))/(2*r+1)
    return a
def map_bg(w,h):
    reset(**{**RS,'sun':3.4,'sky':.7,'sun_dir':(.75,-.8,-1.0),'soft':.12})
    from PIL import Image
    G=1.6;gw,gh=int(1200*G),int(675*G);land=np.asarray(Image.fromarray(mapmask().astype(np.float32),'F').resize((gw,gh),Image.BICUBIC));px,py=np.meshgrid((np.arange(gw)+.5)/G,(np.arange(gh)+.5)/G);X,Y=(px-600)/100,(337.5-py)/100
    land=blur(land,3)>.5;din=blur(dist_in(land,21),3)/G;dout=dist_in(~land,68)/G;dd=blur(dout*(~land),10)
    hz=np.where(land,.07+.06*smooth(0,3,din)+.07*smooth(3,14,din),0)
    hz=np.where(land,blur(hz,3),0)
    wn=noise2(X,Y,3.2,11,10);ridge=np.exp(-((dd-19-4*noise2(X,Y,1.6,4))/3.2)**2)
    sz=(wn*.022+noise2(X,Y,7,2)*.008+ridge*.028)*smooth(8,26,dd)
    Z=np.where(land,hz,sz)
    # mountains: (picture x, y, radius px, height)
    mts=[(100,172,17,.2),(150,235,20,.26),(196,300,19,.24),(240,352,16,.2),(318,425,15,.22),(392,440,17,.24),(462,447,15,.2),(520,214,30,.3),(560,244,26,.36),(474,268,20,.22),(578,163,19,.22),(540,335,16,.18),(672,310,13,.2),(697,357,11,.17),(968,304,27,.34),(1008,345,20,.26),(1096,362,32,.4),(1140,400,20,.28),(1112,455,16,.2)]
    mt=np.zeros_like(Z);cap=np.zeros_like(Z)
    for x,y,r,hh in mts:
        d=np.minimum(np.hypot(px-x,(py-y)*1.2)/r,np.hypot(px-x-r*.8,(py-y-r*.25)*1.2)/(r*.62)+.12)*(1+.06*np.sin(np.arctan2(py-y,px-x)*3+x));t=np.clip(1-d,0,1);q=hh*t**.9;mt=np.maximum(mt,q);cap=np.maximum(cap,smooth(.7,.85,t)*(hh>.3))
    mt=blur(mt,2)*smooth(2,7,din);Z=Z+mt
    g=mixc(L3('#3A9E44'),L3('#7CBF3C'),noise2(X,Y,3,7)*.7+.4);g=mixc(g,L3('#2F9250'),np.clip(noise2(X,Y,4.5,8)*1.4-.35,0,1))
    g=mixc(g,L3('#A89A38'),smooth(.05,.16,mt));g=mixc(g,L3('#A0602F'),smooth(.14,.26,mt));g=mixc(g,L3('#FFF1D0'),cap*smooth(.24,.3,mt))
    g=mixc(L3('#FFE3A0'),g,smooth(2.2,4.2,din))
    s=mixc(L3('#178C9E'),L3('#127CA0'),noise2(X,Y,.9,6)*.8+.3);s=mixc(s,L3('#2AA9AE'),smooth(34,28,dd+3*noise2(X,Y,2.5,12)));s=mixc(s,L3('#5CC8BC'),smooth(16,11,dd+2*noise2(X,Y,3,13)));s=mixc(s,L3('#F4FBF2'),smooth(5.2,2.6,dout+noise2(X,Y,9,14)*1.2))
    rgb=np.where(land[...,None],g,s)
    P=np.stack([X,Y,Z],-1).reshape(-1,3);I=np.arange(gh*gw).reshape(gh,gw);F=np.stack([I[:-1,:-1],I[1:,:-1],I[1:,1:],I[:-1,1:]],-1).reshape(-1,4)
    d=bpy.data.meshes.new('map');d.from_pydata(P.tolist(),[],F.tolist());d.polygons.foreach_set('use_smooth',[True]*len(d.polygons));o=link(bpy.data.objects.new('map',d));d.materials.append(M('mapclay','FFFFFF',clay=.45,rough=.5,spec=.35));paintv(o,rgb.reshape(-1,3))
    at=lambda x,y,z=0.:((x-600)/100,(337.5-y)/100,z)
    zz=lambda x,y:float(Z[int(y*G),int(x*G)])
    # tree clumps
    lm=[leafm('2C8C48'),leafm('1F7A45')]
    for x,y in((78,166),(98,190),(183,283),(205,318),(236,364),(322,408),(345,436),(437,452),(405,250),(425,300),(500,320),(596,190),(655,300),(652,330),(648,385),(775,244),(930,290),(1050,372),(1160,335),(1120,430)):
        if not land[int(y*G),int(x*G)]:continue
        for dx,dy,r in((0,0,.085),(.11,-.04,.062),(-.05,-.1,.055)):
            p=V(at(x,y,zz(x,y)+.04))+V((dx,dy,0));ball(p,r,lm[int(dx>0)],sc=(1,1,.85),seg=20)
    # thin wooden frame
    fr=wood('D08B45',mix=.85)
    for c_,s_,rot in(((0,3.25,.14),(12.1,.25,.34),0),((0,-3.25,.14),(12.1,.25,.34),0),((-5.875,0,.14),(6.75,.25,.34),pi/2),((5.875,0,.14),(6.75,.25,.34),pi/2)):box(c_,s_,fr,bev=.08,rot=(0,0,rot))
    for x in(-5.87,5.87):
        for y in(-3.245,3.245):ball((x,y,.3),.075,gold(),seg=24)
    # compass
    cx,cy,_=at(1047,570);g_=group(loc=(cx,cy,.04),sc=.85)
    cyl((0,0,0),.86,.1,wood('B8763A'),bev=.04,parent=g_);cyl((0,0,.08),.74,.05,paper('FFF3D6'),parent=g_)
    tube([(.8*math.cos(a),.8*math.sin(a),.11) for a in np.linspace(0,2*pi,49)[:-1]],.05,gold(),cyclic=True,n=2,parent=g_)
    for R_,r_,a0,col,z in((.56,.12,pi/4+pi/2,'2F86DD',.15),(.82,.15,pi/2,'EF5A48',.18)):
        plate(star(R_,r_,4,soft=.03,a0=a0),.08,paint(col,wear=.5,mix=.4) if R_<.6 else gold('FFC23D'),flat=True,bev=.025,loc=(0,0,z),parent=g_)
    plate([(0,.8),(.14,.05),(-.14,.05)],.06,paint('EF5A48',wear=.3),flat=True,bev=.02,loc=(0,0,.22),parent=g_);ball((0,0,.22),.11,gold(),sc=(1,1,.7),parent=g_)
    # the little boat
    bx,by,_=at(468,562);b=group(loc=(bx,by,.02),sc=1.15)
    hull=[(-.34,.1),(.36,.1),(.25,-.07),(-.22,-.07)];plate(hull,.2,paint('EF5A48',wear=.4),bev=.05,loc=(0,0,.1),rot=(-.5,0,0),parent=b)
    q=group(parent=b,loc=(0,0,.18),rot=(-1.0,0,0));tube([(0,0,0),(0,0,.66)],.022,wood(),n=0,parent=q)
    plate([(.03,.1),(.34,.12),(.03,.62)],.05,linen('FFF6E2'),bev=.015,parent=q);plate([(-.03,.1),(-.27,.13),(-.03,.5)],.05,linen('FFD02E'),bev=.015,parent=q)
    wm=clay('F4FBF2')
    for dx,dy,l in((-.62,-.12,.34),(-.5,-.25,.22),(.6,-.16,.2)):tube([(bx+dx-l/2,by+dy,.04),(bx+dx,by+dy+.035,.04),(bx+dx+l/2,by+dy,.04)],[.008,.022,.008],wm,n=8)
    for x,y in((300,118),(95,500),(250,540),(870,610),(1120,215),(720,75),(890,140),(640,600)):
        p=V(at(x,y,.035));tube([p+V((u,.045*math.sin(u*14),0)) for u in np.linspace(-.3,.3,9)],list(.024*np.sin(np.linspace(.15,pi-.15,9))),clay('7FD8D2'),n=6)
    return dict(el=90,at=(0,0,0),dist=12*85/36,lens=85,fit=False,pad=0,ss=1,quality=82)

# ---------- 4 beach with a pinisi
def pinisi(loc,yaw,sc):
    g=group(loc=loc,rot=(0,0,yaw),sc=sc);wd=wood('B8702F',mix=1);dk=wood('7E4A24');cr=paint('FFF6E2',wear=.5);sl=linen('FFF2D6');sl2=linen('F6C987')
    def hull(u,v,sd):
        x=-2.6+5.4*u;b=.85*math.sin(math.pi*min(max(u*.86+.08,0),1))**.7;s=.78+.55*max(0,(.4-u)/.4)**2+.95*max(0,(u-.55)/.45)**2;k=-.25+.5*max(0,(u-.7)/.3)**2+.2*max(0,(.2-u)/.2)**2
        return (x+.5*v*max(0,(u-.6)/.4)**2,sd*b*math.sin(math.pi/2*v)**.6,k+(s-k)*v**1.2)
    for sd in(-1,1):
        for v0,v1,m in((0,.56,wd),(.56,.72,cr),(.72,1,dk)):sheet(lambda u,v,sd=sd,v0=v0,v1=v1:hull(u,v0+(v1-v0)*v,sd),60,6,m,thick=.08,parent=g)
        tube([hull(u,1.02,sd) for u in np.linspace(0,1,30)],.085,wd,n=3,parent=g);tube([hull(u,.56,sd) for u in np.linspace(0,1,30)],.04,dk,n=3,parent=g)
    for u in(0,1):
        P=[hull(u,v,1) for v in np.linspace(0,1,12)]+[hull(u,v,-1) for v in np.linspace(1,0,12)];mesh(P,[tuple(range(len(P)))],wd,parent=g,smooth=False)
    sheet(lambda u,v:(hull(u,.85,1)[0],(2*v-1)*hull(u,.85,1)[1],hull(u,.85,1)[2]-.04),50,4,wood('E0AE72'),parent=g)
    box((-1.55,0,1.2),(1.1,.85,.6),cr,bev=.06,parent=g);box((-1.55,0,1.56),(1.3,1.05,.14),paint('EF5A48'),bev=.05,parent=g)
    box((-1.55,-.43,1.2),(.3,.05,.42),dk,bev=.02,parent=g)
    def cloth(c00,c10,c01,c11,bil,m):
        C=[np.array(c,float) for c in(c00,c10,c01,c11)]
        def fn(a,b):
            p=C[0]*(1-a)*(1-b)+C[1]*a*(1-b)+C[2]*(1-a)*b+C[3]*a*b;p=p.copy();p[1]-=bil*(4*a*(1-a))**.7*(4*b*(1-b))**.7;return tuple(p)
        sheet(fn,24,24,m,thick=.03,parent=g)
    for x,H in((-.55,4.5),(1.0,4.9)):
        tube([(x,.05,.6),(x,.05,H)],[.11,.075],dk,n=8,parent=g);ball((x,.05,H+.08),.11,gold(),parent=g)
        cloth((x-.95,.05,1.55),(x-.04,0,1.7),(x-.82,.05,H-.75),(x-.04,0,H-.45),.34,sl);tube([(x-1.02,.05,1.5),(x,.02,1.66)],.06,wd,n=0,parent=g);tube([(x-.9,.05,H-.76),(x,.02,H-.42)],.055,wd,n=0,parent=g)
    for a,b,c_,m in(((1.15,0,1.75),(2.85,0,1.95),(1.1,0,4.3),sl),((1.2,.12,1.7),(3.45,0,2.15),(1.12,.1,4.75),sl2)):cloth(a,b,c_,c_,.26,m)
    tube([(2.55,0,1.6),(3.65,0,2.25)],[.1,.05],wd,n=4,parent=g)
    rp=rope()
    for a,b in(((1.0,0,4.9),(3.6,0,2.22)),((-.55,0,4.5),(1.0,0,4.8)),((-.55,0,4.5),(-2.5,0,1.35))):tube([a,b],.022,rp,n=0,parent=g)
    for x,c_ in((-.55,'EF5A48'),(1.0,'FFD02E')):
        H=4.5 if x<0 else 4.9;sheet(lambda a,b,x=x,H=H:(x-.62*a,.05+.08*math.sin(6*a),H+.02-.34*b-.1*a*(1-2*b)),16,4,linen(c_),thick=.02,parent=g)
    return g
def scene_beach(w,h):
    reset(**RS);sky([(0,'#5CBEEB'),(.17,'#95DAF2'),(.31,'#D9F3EE'),(.37,'#FFF0D2'),(1,'#FFF0D2')])
    c=Cam((0,4,2.3),9,21,42,w,h)
    shore=lambda Y:np.interp(Y,[-12,-6,-3,0,3,6,10,16,22,30],[9,6.2,3.2,.2,-1.9,-2.2,-1.6,-3.5,-8,-16])
    D=lambda X,Y:X-shore(Y)+noise2(X,Y,.8,3)*.22 # >0 = out in the water
    land=lambda X,Y:-.6*smooth(-.4,1.6,D(X,Y))+.3*smooth(.6,-2.5,D(X,Y))+.55*smooth(-2,-8,D(X,Y))*(noise2(X,Y,.45,8)*.4+.8)+noise2(X,Y,2.6,2)*.02-.3*smooth(20,30,Y)
    sea(-45,45,-12,160,foam=lambda X,Y:np.clip(np.exp(-((D(X,Y)-.55)/.24)**2)*(1.05+noise2(X,Y,4,5)*.4)+np.exp(-((D(X,Y)-1.65-noise2(X,Y,1.1,6)*.3)/.1)**2)*.65*(noise2(X,Y,1.7,7)>-.2),0,1)*(Y<28),shallow=lambda X,Y:smooth(4.5,.2,D(X,Y)),amp=.55,z0=-.12)
    terrain(land,-26,14,-12,30,clay('FFFFFF',clay=.8),420,340,col=lambda X,Y,Z:mixc(mixc(L3('#FBD98E'),L3('#D9A55A'),smooth(-.5,.25,D(X,Y))),L3('#FFE7AE'),noise2(X,Y,1.4,12)*.5),bias=1.2)
    z=lambda x,y:float(land(np.array(x),np.array(y)))
    pinisi(tuple(c.z(.72,.6)),math.radians(-16),1.05)
    for u,v,H,l,s in((.165,.88,4.5,.3,2),(.062,.74,3.8,.04,7)):
        p=c.z(u,v,.5);palm((p.x,p.y,z(p.x,p.y)-.1),H,(l,-.02),r=.3,seed=s,fl=.47)
    for x,y,r in((-10,14,1.3),(-8.4,16,1.5),(-12.5,12,1.6),(-7,19,1.2),(-13,18,2)):bush((x,y,z(x,y)+r*.4),r,R.choice(['3FA653','2E9150','6CC04A']),80)
    for x,y,H,s in((-11,19,4.2,3),(-7.6,22,3.6,4),(-14,23,4.8,5)):palm((x,y,z(x,y)),H,(.08,0),seed=s,nut=False)
    for u,v,r in((.05,.94,.62),(.12,.985,.34),(.22,.95,.22),(.30,.74,.2),(.335,.755,.12)):
        p=c.z(u,v,.3);rock((p.x,p.y,z(p.x,p.y)+r*.3),r,R.choice(['BBA48A','9FAFB8','D9B98C']))
    for u,v,r in((.012,.89,.8),(.085,.995,.5)):
        p=c.z(u,v,.3);bush((p.x,p.y,z(p.x,p.y)+r*.35),r,'2E9150',80)
    p=c.z(.43,.9,.05);
    for x,y,a in((p.x,p.y,.4),(p.x-1.1,p.y+1.6,2.1)):
        for i in range(2):tube([(x+i*.35*math.cos(a),y+i*.35,z(x,y)+.05),(x+.5+i*.3,y+.1+i*.35,z(x,y)+.04)],.035,clay('EFC376'),n=4)
    # far green hills
    for x,y,a,hh,col in((-30,75,16,6.5,'45B06C'),(-16,95,13,4.5,'7FCBA0'),(8,130,16,4,'ABDCCB'),(40,100,15,5,'7FCBA0')):
        terrain(lambda X,Y,x=x,y=y,a=a,hh=hh:-.5+hh*np.clip(1-((X-x)/a)**2-((Y-y)/(a*.5))**2,0,1)**1.2*(1+.25*noise2(X,Y,.45,int(a))),x-a,x+a,y-a*.5,y+a*.5,clay(col,rough=.95),90,60,bias=1)
        for i in range(16):
            dx=R.uniform(-.7,.7)*a;dy=R.uniform(-.3,0)*a;zz=hh*max(0,1-(dx/a)**2-(dy/(a*.5))**2)**1.2-.5;ball((x+dx,y+dy,zz),R.uniform(.5,1.1)*a/13,clay(col,rough=.95),seg=20)
    for u,v,wd in((.3,.13,3.2),(.55,.085,2.0),(.83,.17,4.0),(.69,.27,1.6)):cloud(tuple(c.y(u,v,45)),wd)
    return c.opt()

# ---------- 5 a corner of the classroom
def scene_classroom(w,h):
    reset(**{**RS,'sun':3.6,'sky':.75,'sun_dir':(.7,1,-.95)});sky([(0,'#8FD3F0'),(1,'#D9F3EE')])
    c=Cam((0,0,2.45),10,17.5,50,w,h)
    wallm=paper('FFE9BE',mix=.3);low=paint('2A9D8F',wear=.4,mix=.5);trim=wood('C8853F')
    box((0,2.3,4),(20,.3,9),wallm);box((0,2.1,.75),(20,.14,1.5),low,bev=.03);box((0,2.02,1.55),(20,.22,.14),trim,bev=.05)
    for x in np.arange(-6,7,.8):box((x,2.02,.75),(.06,.05,1.45),paint('248A7E'),bev=.02)
    for i,y in enumerate(np.arange(-6,2.4,.62)):
        x=-9+((i*1.9)%4)
        while x<8:
            box((x+1.99,y,-.15),(3.96,.6,.3),wood(R.choice(['D99A57','CB8A49','E2A862']),mix=.8),bev=.035);x+=4
    # the board
    bx,bz=-2.3,3.45;box((bx,2.05,bz),(4.6,.2,2.6),M('board','1F7A55',clay=.35,rough=.6),bev=.02)
    for dz in(-1.38,1.38):box((bx,1.98,bz+dz),(5.0,.32,.24),trim,bev=.08)
    for dx in(-2.38,2.38):box((bx+dx,1.98,bz),(.24,.32,2.95),trim,bev=.08)
    box((bx,1.78,bz-1.5),(4.6,.45,.12),trim,bev=.04)
    for i,col in enumerate(('FFF6E2','FFD02E','EF5A48')):tube([(bx+.5+i*.55,1.7,bz-1.39),(bx+.9+i*.55,1.68,bz-1.39)],.055,clay(col),n=0)
    box((bx-1.5,1.72,bz-1.33),(.7,.3,.14),linen('2F86DD'),bev=.04);box((bx-1.5,1.72,bz-1.22),(.72,.32,.12),wood(),bev=.05)
    # window with daylight
    wx,wz=3.55,3.35
    sheet(lambda u,v:(wx-1.25+2.5*u,2.13,wz-1.5+3.0*v),2,2,flat('#A9E2F6'))
    for u,v,r in((-.6,.55,.34),(-.2,.68,.46),(.22,.55,.32)):ball((wx+u,2.14,wz+v),r,flat('#FFFFFF'),sc=(1,.02,.75))
    blob([((wx+dx,2.14,wz-1.5),r) for dx,r in((-.9,.55),(-.2,.75),(.55,.6),(1.05,.45))],flat('#6CC46A'),.05).scale=(1,1,1)
    fr=paint('FFF6E2',wear=.5)
    for dz in(-1.55,0,1.55):box((wx,1.98,wz+dz),(2.75,.26,.22 if dz else .13),fr,bev=.05)
    for dx in(-1.28,0,1.28):box((wx+dx,1.99,wz),(.22 if dx else .13,.24,3.2),fr,bev=.05)
    box((wx,1.78,wz-1.7),(3.1,.55,.18),trim,bev=.06)
    for s in(-1,1):
        sheet(lambda u,v,s=s:(wx+s*(1.95-.62*u*(1-.55*math.sin(pi*v*.8))),1.82+.09*math.sin(u*22),wz-1.62+3.45*v),40,30,linen('EF5A48'),thick=.04)
    tube([(wx-2.3,1.76,wz+1.88),(wx+2.3,1.76,wz+1.88)],.07,trim,n=0)
    for x in(wx-2.35,wx+2.35):ball((x,1.76,wz+1.88),.13,gold())
    area((wx,1.5,wz),90,(1,.93,.75),2.2,(0,-3,0))
    # desk and chair
    dk=wood('E0A154',mix=.85);lg=wood('B9753A')
    def table(cx,cy,wd,dp,ht,g=None):
        box((cx,cy,ht),(wd,dp,.22),dk,bev=.08,parent=g);box((cx,cy,ht-.24),(wd-.35,dp-.3,.28),lg,bev=.04,parent=g)
        for x in(-1,1):
            for y in(-1,1):box((cx+x*(wd/2-.24),cy+y*(dp/2-.2),ht/2-.06),(.2,.2,ht-.1),lg,bev=.06,parent=g)
    table(-.1,0,4.1,1.9,1.9)
    g=group(loc=(-.75,-1.75,0),rot=(0,0,.22));p=paint('FFD02E',wear=.8)
    box((0,0,1.08),(1.35,1.2,.18),p,bev=.07,parent=g)
    for x in(-.54,.54):
        for y in(-.46,.46):box((x,y,.52),(.17,.17,1.04),p,bev=.06,parent=g)
        box((x,-.48,1.75),(.17,.17,1.35),p,bev=.06,parent=g)
    box((0,-.48,2.22),(1.34,.16,.4),p,bev=.1,parent=g);box((0,-.48,1.72),(1.1,.12,.2),p,bev=.05,parent=g)
    # globe
    gx,gy=.95,.15;cyl((gx,gy,2.01),.5,.14,wood('9A5E33'),bev=.06);tube([(gx,gy,2.1),(gx,gy,2.45)],.09,gold(),n=0)
    cz=3.12;rg=.68;o=ball((gx,gy,cz),rg,clay('FFFFFF',clay=.6,rough=.4),seg=200)
    co=np.array([v.co for v in o.data.vertices]);n=co/np.linalg.norm(co,axis=1)[:,None]
    f=noise2(n[:,0]*1.0+n[:,2]*.7,n[:,1]+n[:,2]*.4,3.4,21,9)+.3*noise2(n[:,0],n[:,2],7,22);paintv(o,mixc(L3('#2F86DD'),L3('#63C255'),smooth(.12,.2,f)))
    tube([(gx+(rg+.1)*math.sin(a)*.97-0,gy,cz+(rg+.1)*math.cos(a)) for a in np.linspace(-.42-pi,-.42,30)],.05,gold(),n=3)
    for a in(-.42,-.42-pi):ball((gx+(rg+.1)*math.sin(a),gy,cz+(rg+.1)*math.cos(a)),.11,gold())
    # books and pencil cup
    z=2.02
    for col,wd,ro,th in(('EF5A48',1.25,.05,.26),('2F86DD',1.12,-.1,.22),('45B06C',1.0,.08,.2)):
        g=group(loc=(-1.2,.05,z+th/2),rot=(0,0,ro))
        for dz in(-th/2+.03,th/2-.03):box((0,0,dz),(wd,.95,.065),linen(col),bev=.025,parent=g)
        box((.03,0,0),(wd-.12,.89,th-.1),paper(),bev=.01,parent=g);box((-wd/2+.04,0,0),(.09,.95,th),linen(col),bev=.035,parent=g);z+=th
    cyl((.05,-.4,2.01),.25,.55,clay('9C7BF2'),r2=.29)
    for i,col in enumerate(('FFD02E','EF5A48','45B06C')):
        q=group(loc=(.05+(i-1)*.1,-.4,2.2),rot=(.1*(i-1),(i-1)*.28,0));cyl((0,0,0),.075,.72,paint(col,wear=.2),seg=6,bev=.01,parent=q,smooth=False);cyl((0,0,.72),.075,.17,wood('F0C68E'),r2=.015,seg=6,bev=.004,parent=q,smooth=False)
    # plant, shelf and bunting
    pot((3.75,.25,0),1.35,'D8683C');lf=leaf_mesh(leafm('2E9A50'),.85,.62,.07)
    for i in range(26):
        a=i*2.4;t=i/26;p=V((3.75+math.cos(a)*(.42-.2*t),.25+math.sin(a)*(.42-.2*t),1.0+1.35*t));tube([(3.75,.25,.75),p],.04,leafm('2E7A40'),n=0);inst(lf,p,(.25,-.35-t*.5,a),.9+.2*(1-t))
    wd_=wood('C8853F');box((-5.9,1.9,2.6),(2.0,.55,.13),wd_,bev=.04)
    for i,col in enumerate(('FFD02E','2F86DD','EF5A48','45B06C','9C7BF2')):
        hh=.85+.2*(i%3);box((-5.45+i*.27-.6,1.9,2.67+hh/2),(.23,.42,hh),linen(col),bev=.05)
    pot((-5.3,1.8,0),1.0,'2A9D8F');bush((-5.3,1.8,1.1),.5,'3FA653',70)
    def bunt(x):return 5.62-.34*math.sin(pi*((x+6)/4%1))
    tube([(x,1.95,bunt(x)) for x in np.linspace(-6,6,70)],.025,rope(),n=0)
    for i,x in enumerate(np.arange(-5.6,6,.62)):
        col=('EF5A48','FFD02E','2F86DD','45B06C','9C7BF2')[i%5];z=bunt(x);plate([(-.22,0),(.22,0),(0,-.45)],.07,linen(col),bev=.02,loc=(x,1.9,z-.02))
    return c.opt()

# ---------- 6 rice terraces
def scene_sawah(w,h):
    reset(**{**RS,'sun':4.4});sky([(0,'#45B6EC'),(.2,'#8AD6F4'),(.36,'#D9F3EE'),(.45,'#FFF0D2'),(1,'#FFF0D2')])
    c=Cam((0,6,3.4),9,27,42,w,h)
    def hill(X,Y):
        side=2.6*np.exp(-((X+13)/7.5)**2)+2.9*np.exp(-((X-14)/8)**2)
        return np.clip((Y+7)/26,0,1.2)*2.4+side*smooth(-10,9,Y)+noise2(X,Y,.33,3)*.55+noise2(X,Y,.8,4)*.14
    ST=.62
    def lvl(X,Y):return np.floor(hill(X,Y)/ST)
    def frac(X,Y):return hill(X,Y)/ST-np.floor(hill(X,Y)/ST)
    def grad(X,Y):e=.05;return np.hypot(hill(X+e,Y)-hill(X-e,Y),hill(X,Y+e)-hill(X,Y-e))/(2*e)/ST
    def land(X,Y):
        f=frac(X,Y);g=np.maximum(grad(X,Y),.05);d=f/g;d2=(1-f)/g # distance to the lower / upper edge
        rim=.14*np.exp(-((d-.2)/.17)**2)
        return lvl(X,Y)*ST+rim-ST*smooth(.17,0,d)+.04
    def col(X,Y,Z):
        g=np.maximum(grad(X,Y),.05);d=frac(X,Y)/g;d2=(1-frac(X,Y))/g;l=lvl(X,Y)
        paddy=np.where((np.mod(l,3)==1)[...,None],mixc(L3('#2AA3AE'),L3('#56C4BE'),noise2(X,Y,1.2,6)*.6+.4),mixc(L3('#7CC53C'),L3('#B5D93A'),np.mod(l,2)*.8+noise2(X,Y,.7,9)*.2))
        cl=mixc(paddy,L3('#3E9B3F'),smooth(.5,.4,d));cl=mixc(cl,L3('#B8733C'),smooth(.2,.13,d));cl=mixc(cl,L3('#2F8540'),smooth(.22,.1,d2))
        return cl
    terrain(land,-32,32,-9,30,M('field','FFFFFF',clay=.5,rough=.45,spec=.4),900,700,col=col,bias=1.35)
    z=lambda x,y:float(land(np.array(x),np.array(y)))
    # young rice, in rows
    blades=[]
    for colr in('9BD63C','5DBB3F'):
        b=set(bpy.context.scene.objects);tuft((0,0,0),.34,leafm(colr),6,.55);new=[o for o in bpy.context.scene.objects if o not in b]
        dg=bpy.context.evaluated_depsgraph_get();bm=bmesh.new()
        for o in new:
            me=bpy.data.meshes.new_from_object(o.evaluated_get(dg),depsgraph=dg);bm.from_mesh(me);bpy.data.meshes.remove(me)
        me=bpy.data.meshes.new('tuft');bm.to_mesh(me);bm.free();me.materials.append(new[0].data.materials[0]);[bpy.data.objects.remove(o) for o in new];o=link(bpy.data.objects.new('tf',me));o.location=(0,0,-99);blades.append(o)
    yy=-8.6
    while yy<15:
        xs=np.arange(-19,19,.46)+((yy*7)%1)*.3;xs=xs+np.array([R.uniform(-.07,.07) for _ in xs]);ys=yy+np.sin(xs*.7)*.12
        g=np.maximum(grad(xs,ys),.05);d=frac(xs,ys)/g;d2=(1-frac(xs,ys))/g;l=lvl(xs,ys);zz=land(xs,ys)
        for x,y,z_,a,b,lv in zip(xs,ys,zz,d,d2,l):
            if a>.55 and b>.28:inst(blades[int(lv)%2],(x,y,z_-.02),(0,0,R.uniform(0,6)),R.uniform(.8,1.1)*(.75 if lv%3==1 else 1))
        yy+=.55+max(0,yy)*.012
    # the hut
    p=c.z(.34,.66,1.3);hx,hy=p.x,p.y;hz=z(hx,hy)+.02
    g=group(loc=(hx,hy,hz),rot=(0,0,.35),sc=1.35);wd=wood('B9783C')
    for x in(-.95,.95):
        for y in(-.7,.7):tube([(x,y,-.3),(x,y,1.95)],.11,wd,n=0,parent=g)
    box((0,0,.62),(2.3,1.75,.16),plank('D99A57'),bev=.05,parent=g)
    for x in(-.95,.95):tube([(x,-.7,1.1),(x,.7,1.1)],.07,wd,n=0,parent=g)
    tube([(-.95,.7,1.1),(.95,.7,1.1)],.07,wd,n=0,parent=g)
    th=M('thatch','E2AE4A',tx='hessian_230',scale=1.2,mix=.8,bump=.8,rough=.9)
    for k,(z0,s) in enumerate(((1.72,1.0),(2.12,.7),(2.48,.42))):
        lathe([(1.95*s,z0),(1.9*s,z0+.1),(.95*s,z0+.52),(0,z0+.72)],th,seg=4,parent=g,smooth=False,rot=(0,0,pi/4),sc=(1,.82,1))
    tube([(0,0,2.9),(0,0,3.45)],.07,wd,n=0,parent=g)
    for i in range(3):tube([(-.3,-.82-i*.22,.42-i*.2),(.3,-.82-i*.22,.42-i*.2)],.08,wd,n=0,parent=g)
    # palms on the ridges
    for u,v,H,l,s,yd in((.045,.66,6.4,.12,2,6),(.14,.46,4.6,-.08,3,13),(.215,.40,3.8,.1,4,17),(.56,.40,3.6,-.1,6,19),(.64,.42,4.2,.08,8,16),(.89,.50,5.6,-.14,5,9),(.965,.62,6.6,-.08,9,5)):
        p=c.y(u,v,yd);x=p.x;palm((x,yd,z(x,yd)-.1),H*1.0,(l,0),seed=s,nut=yd<12,fl=.5)
    for u,v,yd,r in((.01,.93,-3,1.1),(.995,.9,-2,1.0),(.93,.97,-4.5,.6)):
        p=c.y(u,v,yd);bush((p.x,yd,z(p.x,yd)+r*.3),r,'2E9150',90)
    for i in range(34):
        x=R.uniform(-24,24);y=R.uniform(19,27)
        bush((x,y,z(x,y)+.3),R.uniform(.6,1.2),R.choice(['2E9150','3FA653','55B055']),40)
    # volcano and hills far away
    def mount(x,y,a,hh,col,snow=None):
        o=terrain(lambda X,Y:-1+hh*np.clip(1-np.hypot(X-x,(Y-y)*1.6)/a,0,1)**1.35*(1+.06*noise2(X,Y,.6,3))*1.0,x-a,x+a,y-a*.62,y+a*.62,clay(col,rough=.95),130,90,bias=1)
    mount(9,70,22,12,'3F93BC');mount(-10,85,24,8,'79BFD0');mount(30,62,20,7,'55B48A');mount(-30,55,22,8,'55B48A')
    for u,v,wd in((.12,.12,3.6),(.36,.09,2.2),(.63,.2,2.4),(.9,.14,3.8)):cloud(tuple(c.y(u,v,50)),wd)
    p=c.y(.745,.125,52);ball(p,2.0,M('sun','FFD02E',clay=.8,emit=.55,rough=.6),sc=(1,.35,1))
    return c.opt()

def moon(loc,R,m):
    """clean crescent: a fat arc that thins to two points"""
    t=np.linspace(0,1,80);a=np.radians(105)+t*np.radians(245);P=np.stack([R*.72*np.cos(a),0*a,R*.72*np.sin(a)],1)
    return tube(P,list(R*.3*np.sin(np.pi*np.clip(t,.012,.988))**.75),m,n=0,loc=loc)
# ---------- story scenes: the app draws moving things on top
def dunes(horizon_y,extra):
    """flat desert with soft hills given as [(x,y,rx,ry,height)]"""
    def f(X,Y):
        z=noise2(X,Y,.7,5)*.05*smooth(horizon_y,horizon_y-20,Y)
        for x,y,rx,ry,hh in extra:
            d=((X-x)/rx)**2+((Y-y)/ry)**2;z=z+hh*np.exp(-d*1.6)
        return z+np.sin(X*5.2+Y*2.1+noise2(X,Y,.9,8)*2.5)*.014*smooth(20,6,Y)
    return f
def desert_night(w,h):
    reset(**{**RS,'sun':2.0,'sky':.3,'sun_col':(.55,.68,1),'sun_dir':(-.7,.8,-.9)});sky([(0,'#171C56'),(.25,'#27307E'),(.46,'#5A45A8'),(.555,'#C66FA8'),(.6,'#F2A07E'),(1,'#F2A07E')])
    c=Cam((0,0,2.19),math.degrees(math.atan((.5-.59)*36*9/16/40)),13,40,w,h) # horizon at .59
    g=dunes(200,[(-30,45,18,14,3.8),(34,50,20,16,3.2),(-55,150,45,30,6),(70,170,50,30,5),(-13,26,7,6,.5),(17,24,8,6,.5),(-9,9,5,5,.55),(10,11,5,5,.6),(-4,0,3,2.5,.22),(8,-1,3,3,.3),(14,30,9,7,.4),(-16,25,8,7,.45)])
    sand=clay('D98D52',clay=.5,rough=.7)
    terrain(g,-120,120,-10,420,sand,500,420,col=lambda X,Y,Z:mixc(mixc(L3('#C9774A'),L3('#E29A58'),noise2(X,Y,.5,4)*.5+.4),L3('#A9606A'),smooth(40,300,Y)),bias=3)
    z=lambda x,y:float(g(np.array(x),np.array(y)))
    p=c.y(.79,.17,60);mm=M('moon','FFF0B0',emit=1.05,clay=.8,rough=.6);moon(p,2.6,mm)
    for u,v,s in((.045,.45,.09),(.37,.33,.07),(.54,.27,.05),(.69,.36,.07),(.95,.27,.09),(.24,.26,.05),(.6,.45,.05)):puff(star(1,.42,4,soft=.1),.4,flat('#FFF3C4'),loc=c.y(u,v,50),sc=(s*3,)*3)
    trunk=M('trunk','8A5434',tx='hessian_230',scale=1.5,mix=.7,bump=.6,rough=.8);lm=leafm('1E7F68')
    for u,yd,H,l,s in((.095,4,4.9,.1,3),(.2,11,4.2,-.1,5),(.965,6,4.7,-.14,7)):
        x=c.y(u,.7,yd).x;palm((x,yd,z(x,yd)-.1),H,(l,0),seed=s,leaf=lm,trunk=trunk,nut=s==3)
    # tent in the middle distance
    p=c.z(.33,.855);tx,ty=p.x,p.y;t=group(loc=(tx,ty,z(tx,ty)-.03),sc=.6,rot=(0,0,1.12))
    red=linen('D9483C');cream=linen('F6D9A0')
    for i in range(6):
        x0,x1=-1.35+i*.45,-1.35+(i+1)*.45
        for s_ in(-1,1):sheet(lambda u,v,x0=x0,x1=x1,s_=s_:(x0*(1-v*.38)+(x1-x0)*(1-v*.38)*u,s_*.85*(1-v)-.02,1.35*v-.1*math.sin(pi*v)),4,10,red if i%2 else cream,thick=.04,parent=t)
    for s_ in(-1,1):tube([(s_*.86,0,1.3),(s_*.86,0,1.65)],.035,wood(),n=0,parent=t);ball((s_*.86,0,1.68),.06,gold(),parent=t)
    tube([(-.86,0,1.34),(.86,0,1.34)],.06,wood(),n=0,parent=t)
    glow((tx,ty-.6,.3),10,(1,.62,.25),.25)
    # lantern, lower right
    ly=-.4;lx=c.y(.805,.8,ly).x;zz=z(lx,ly);lantern(group(loc=(lx,ly,zz)),h=1.0);glow((lx,ly-.45,zz+.6),50,(1,.62,.22),.2);glow((lx,ly,zz+.36),12,(1,.7,.3),.08)
    for x,y,r in((lx+1.0,ly+.3,.2),(lx-1.1,ly-.4,.13),(-3.6,.5,.28),(-3.1,.2,.14)):rock((x,y,z(x,y)+r*.25),r,'A86A5A')
    dry=leafm('6E8A5A')
    for x,y in((-4.6,1.5),(-2.9,.7),(lx+1.6,1.2),(5.8,7),(-7,10),(1.5,14)):tuft((x,y,z(x,y)-.03),.42,dry,9,.7)
    return c.opt()
def oasis_well(w,h):
    reset(**{**RS,'sun':4.3});sky([(0,'#3FB2EC'),(.22,'#7FD2F4'),(.4,'#D4F1EE'),(.47,'#FFF0D2'),(1,'#FFF0D2')])
    c=Cam((0,0,2.3),math.degrees(math.atan((.5-.47)*36*9/16/40)),13,40,w,h) # horizon at .47
    a,b=c.z(.36,.66),c.z(.36,.82);px_,py_=(a.x+b.x)/2,(a.y+b.y)/2;ry=(a.y-b.y)/2;rx=abs(c.y(.48,.74,py_).x-c.y(.36,.74,py_).x)*1.04
    px_=c.y(.36,.74,py_).x
    q=lambda X,Y:np.hypot((X-px_)/rx,(Y-py_)/ry)*(1+.04*noise2(X,Y,2,3))
    g0=dunes(150,[(-34,60,18,16,5),(-6,95,30,20,4.5),(30,55,18,14,5.5),(12,120,30,20,5),(14,16,6,6,.55),(-13,18,6,7,.6),(9,-1,3,3,.3)])
    g=lambda X,Y:g0(X,Y)*smooth(1.2,2.2,q(X,Y))-.35*smooth(1.12,.85,q(X,Y))
    def col(X,Y,Z):
        s=mixc(mixc(L3('#F2B45C'),L3('#FFCE76'),noise2(X,Y,.45,4)*.6+.4),L3('#F7C98A'),smooth(30,120,Y))
        s=mixc(s,mixc(L3('#357F30'),L3('#569A32'),noise2(X,Y,7,3)*.5+.5),smooth(1.42,1.33,q(X,Y)+noise2(X,Y,3.5,6)*.14));s=mixc(s,L3('#C99255'),smooth(1.14,1.08,q(X,Y)));return mixc(s,L3('#2E8F7C'),smooth(1.04,.96,q(X,Y)))
    terrain(g,-90,90,-9,300,clay('FFFFFF',clay=.7,rough=.7),600,500,col=col,bias=2.8)
    z=lambda x,y:float(g(np.array(x),np.array(y)))
    water=M('water','1FB3C4',rough=.06,spec=.7,coat=.3)
    mesh([(px_+rx*1.09*math.cos(t),py_+ry*1.09*math.sin(t),-.07) for t in np.linspace(0,2*pi,90)[:-1]],[tuple(range(89))],water,smooth=False)
    for k in range(26):
        t=k*2*pi/26+R.uniform(-.05,.05)
        if math.sin(t)>-.35 or k%3==0:
            x,y=px_+rx*1.1*math.cos(t),py_+ry*1.12*math.sin(t);rock((x,y,.0),R.uniform(.11,.17),R.choice(['D9C3A0','C9AD88','E6D4B2']),(1.2,1,.6))
    gm=leafm('3E9A3A');gm2=leafm('6FB034')
    for i in range(130):
        t=R.uniform(0,6.28);k=R.uniform(1.17,1.4);x,y=px_+rx*k*math.cos(t),py_+ry*k*math.sin(t);tuft((x,y,z(x,y)-.02),R.uniform(.1,.2),gm if i%2 else gm2,6,.8)
    for t in(.15,.6,1.0,1.9,2.5,2.9,3.4,3.9,5.7,6.0):
        x,y=px_+rx*1.3*math.cos(t),py_+ry*1.35*math.sin(t);tuft((x,y,z(x,y)-.03),R.uniform(.38,.6),gm if R.random()<.6 else gm2,11,.55)
    # well
    p=c.z(.715,.76);wx,wy=p.x,p.y;zz=z(wx,wy)-.02
    st=[stone('EBDCC0'),stone('D4BC98'),stone('C9C3B8')]
    for row in range(3):
        n=13
        for i in range(n):
            a_=(i+.5*(row%2))*2*pi/n;box((wx+.82*math.cos(a_),wy+.82*math.sin(a_),zz+.17+row*.31),(.3,.39,.28),R.choice(st),bev=.07,rot=(0,0,a_))
    for i in range(15):
        a_=i*2*pi/15;box((wx+.84*math.cos(a_),wy+.84*math.sin(a_),zz+1.04),(.4,.36,.17),stone('F4E8D0'),bev=.06,rot=(0,0,a_))
    cyl((wx,wy,zz),.72,.8,clay('1C6E80',rough=.15))
    wd=wood('A8682F')
    for s in(-1,1):box((wx+s*.96,wy,zz+1.25),(.2,.24,2.5),wd,bev=.07)
    box((wx,wy,zz+2.45),(2.3,.24,.2),wd,bev=.08);tube([(wx-1.2,wy,zz+1.95),(wx+1.2,wy,zz+1.95)],.11,wd,n=0)
    for s in(-1,1):
        for i in range(2):
            box((wx,wy+s*(.22+i*.36),zz+2.88-i*.19),(2.55,.44,.12),paint('EF5A48' if i else 'F2704E',wear=.8),bev=.04,rot=(-s*.5,0,0))
    tube([(wx-.1,wy,zz+1.9),(wx-.1,wy-.05,zz+1.6)],.035,rope(),n=0)
    lathe([(0,0),(.2,0),(.27,.34),(.3,.36),(.24,.36),(.19,.06),(0,.05)],wood('C8853F'),loc=(wx-.1,wy-.05,zz+1.2));tube([(wx-.36,wy-.05,zz+1.54),(wx-.1,wy-.05,zz+1.68),(wx+.16,wy-.05,zz+1.54)],.025,steel(),n=8)
    j=V((wx+1.3,wy-.6,z(wx+1.3,wy-.6)));lathe([(0,0),(.22,0),(.42,.25),(.4,.55),(.18,.78),(.16,.9),(.24,.98),(.18,1.0),(0,.96)],clay('D8683C'),loc=j,smooth_line=5)
    # palms
    for u,yd,H,l,s,n_ in((.085,3.5,5.0,.12,3,True),(.175,9,4.6,-.1,4,True),(.92,7,5.0,-.14,6,True),(.985,3,3.9,-.05,9,False)):
        x=c.y(u,.6,yd).x;palm((x,yd,z(x,yd)-.1),H,(l,0),seed=s,nut=n_)
    for u,v,r in((.055,.93,.42),(.97,.92,.45),(.57,.62,.3),(.085,.64,.5)):
        p=c.z(u,v,.1);bush((p.x,p.y,z(p.x,p.y)+r*.25),r,'3FA653',60)
    for u,v,r in((.93,.95,.2),(.53,.93,.16),(.6,.9,.1),(.13,.965,.2)):
        p=c.z(u,v);rock((p.x,p.y,z(p.x,p.y)+r*.2),r,'CBA57E')
    for u,v,wd_ in((.33,.14,3.4),(.78,.11,2.6),(.56,.27,1.8)):cloud(tuple(c.y(u,v,55)),wd_)
    return c.opt()

# ---------- rooms
def rug(cx,cy,wd,dp,col,edge,fringe=True):
    box((cx,cy,.025),(wd,dp,.05),linen(edge),bev=.015);box((cx,cy,.05),(wd-.5,dp-.45,.03),linen('FFF0CC'),bev=.008);box((cx,cy,.07),(wd-.7,dp-.62,.03),linen(col),bev=.008)
    for x in np.arange(-wd/2+.7,wd/2-.6,.56):
        for s in(-1,1):plate(rrect(.2,.2,.03),.03,linen('FFD02E'),flat=True,bev=.008,loc=(cx+x,cy+s*(dp/2-.43),.095),rot=(0,0,pi/4))
    if fringe:
        for y in np.arange(-dp/2+.1,dp/2,.17):
            for s in(-1,1):tube([(cx+s*wd/2,cy+y,.03),(cx+s*(wd/2+.3),cy+y,.02)],.035,rope('F6E2B8'),n=0)
def arch_pts(hw,z0,zs,n=20,pk=1.15):
    """outline of a pointed arch opening, clockwise from bottom left"""
    top=[]
    for t in np.linspace(0,1,n):x=-hw+hw*t;top.append((x,zs+hw*pk*math.sin(t*pi/2)**.8))
    return [(-hw,z0)]+top+[(-x,z) for x,z in top[::-1][1:]]+[(hw,z0)]
def cushion(c,wd,hh,col,rot=(0,0,0),pipe='FFD02E'):
    o=puff(rrect(wd,hh,min(wd,hh)*.3),min(wd,hh)*.55,linen(col),back=1,p=2.0,loc=c,rot=rot);tube([(x,0,z) for x,z in rrect(wd*.99,hh*.99,min(wd,hh)*.3)],.035,linen(pipe),cyclic=True,n=0,loc=c,rot=rot);return o
def lantern_study(w,h):
    reset(**{**RS,'sun':.7,'sky':.22,'sun_col':(.6,.72,1),'sun_dir':(.5,1,-.9)});sky([(0,'#141A4C'),(.3,'#2B3A86'),(.6,'#5468C0'),(1,'#5468C0')])
    c=Cam((0,0,1.55),13,13.5,48,w,h)
    wallm=paper('39418C',mix=.4,bump=.3)
    # back wall with a wide arched window
    wy=3.0;ow=2.75;hole=arch_pts(ow,1.15,2.65,30,.6)
    plate([(-9,-1),(9,-1),(9,8),(-9,8)],.5,wallm,holes=(hole,),loc=(0,wy,0),bev=.05)
    tube([(x,wy-.28,z) for x,z in hole],.17,wood('C8853F'),n=0)
    box((0,wy-.34,1.08),(2*ow+.7,.6,.2),wood('C8853F'),bev=.07)
    for x in(-.92,.92):box((x,wy,2.9),(.13,.18,3.6),wood('B9753A'),bev=.04)
    mm=M('moon','FFE9A0',emit=1.1,clay=.8,rough=.6);p=c.y(.64,.165,8);moon(p,.55,mm)
    for u,v,s in((.36,.23,.07),(.43,.29,.05),(.56,.26,.05),(.7,.29,.06),(.3,.3,.04),(.73,.17,.04)):puff(star(1,.42,4,soft=.1),.4,flat('#FFF3C4'),loc=c.y(u,v,7),sc=(s*1.6,)*3)
    # roofs and palm in the night outside
    for x,hh,rr_ in((-3.1,1.4,.9),(-1.6,1.0,.6),(2.2,1.25,.7),(3.4,1.6,1.0)):
        box((x,7,hh/2),(rr_*1.8,.6,hh),flat('#232C66'),bev=.05);ball((x,7,hh),rr_*.62,flat('#232C66'),sc=(1,.4,1))
        box((x,6.66,hh*.55),(.2,.05,.32),flat('#FFC55A'),bev=.05)
    palm((-2.2,6,0),2.9,(.08,0),seed=4,leaf=flat('#1D4A66'),trunk=flat('#1D3A5C'),nut=False)
    # floor (with a dark board under it so no sky shows through the joints)
    box((0,-.6,-.5),(16,8.4,.1),clay('4A2414'))
    for i,x in enumerate(np.arange(-7,7.2,.72)):box((x,-.6,-.2),(.7,8,.4),plank(('8A5230','7A4628','945A34')[i%3],rot=(0,0,pi/2),scale=.25),bev=.03)
    rug(0,-.25,8.6,3.9,'8E3B6E','2A7F86')
    # rehal and book
    g=group(loc=(0,-.45,.05),sc=.98);wd=wood('C8853F',mix=1)
    for s in(-1,1):
        q=group(parent=g,loc=(0,0,.62),rot=(0,s*.86,0))
        for y in(-.68,.68):box((0,y,0),(.2,.24,1.9),wd,bev=.08,parent=q)
        box((0,0,.68),(.13,1.55,.52),wd,bev=.05,parent=q)
        for y in(-.3,.0,.3):tube([(-.075,y,.56),(-.075,y+.15,.74),(-.075,y+.0,.88)],.035,gold(),n=8,parent=q) if False else None
    cyl((0,.8,.62),.09,1.6,gold(),rot=(pi/2,0,0))
    bk=group(parent=g,loc=(0,0,1.12),rot=(.42,0,0));book_open(linen('1F7A55'),w=1.28,d=1.65,parent=bk,ribbon=linen('EF5A48'))
    for s in(-1,1):tube([(s*.13,-.89,.075),(s*1.36,-.89,.075)],.028,gold(),n=0,parent=bk)
    # lantern on the right
    lantern(group(loc=(3.05,-.2,.08)),h=2.35);glow((3.05,-.9,1.3),60,(1,.63,.25),.2);glow((2.7,-.3,1.2),22,(1,.66,.3),.1);glow((.5,-1.6,3.0),45,(1,.75,.45),.6)
    cyl((3.05,-.2,.06),.8,.08,gold('D9A23C'),bev=.03)
    # scrolls and ink
    def scroll(x,y,z,rz,col,l=1.5,r=.19):
        q=group(loc=(x,y,z),rot=(0,0,rz));cyl((-l/2,0,0),r,l,paper('FFE9B8'),rot=(0,pi/2,0),parent=q)
        for s in(-1,1):
            cyl((s*l/2-.06,0,0),r*.6,.12,wood('9A5E33'),rot=(0,pi/2,0),parent=q);ball((s*(l/2+.11),0,0),r*.45,gold(),parent=q)
        cyl((-.12,0,0),r*1.08,.24,linen(col),rot=(0,pi/2,0),parent=q,bev=.02)
    scroll(-2.9,-.45,.27,.3,'EF5A48');scroll(-2.75,.25,.27,-.05,'2A9D8F');scroll(-2.82,-.1,.6,.14,'FFD02E',1.35)
    ix,iy=-1.95,-1.3;lathe([(0,0),(.3,0),(.36,.1),(.34,.42),(.16,.54),(.15,.62),(.2,.65),(.16,.69),(0,.69)],glass('2F6FE0',rough=.08),loc=(ix,iy,.08),smooth_line=4);cyl((ix,iy,.72),.14,.17,wood('B9753A'),bev=.05)
    q=group(loc=(ix-.75,iy-.02,.17),rot=(0,0,.5));tube([(-.5,0,0),(.55,0,0)],[.065,.065],wood('E3A857'),n=0,parent=q);tube([(.55,0,0),(.75,0,-.01)],[.065,.012],clay('33245A'),n=0,parent=q)
    cushion((-4.0,1.7,.75),1.7,1.3,'EF8A3A',(-.2,0,.25));cushion((4.15,1.6,.72),1.6,1.25,'2A9D8F',(-.2,0,-.3))
    area((0,2.2,3.6),40,(.55,.68,1),3,(0,-1,0))
    return c.opt()
def warm_home(w,h):
    reset(**{**RS,'sun':2.4,'sky':.5,'sun_col':(1,.74,.48)});sky([(0,'#6C62C8'),(.2,'#C879B8'),(.34,'#FF9A6A'),(.47,'#FFD27A'),(1,'#FFD27A')])
    c=Cam((0,0,1.5),12,14,48,w,h)
    wy=3.0;hole=arch_pts(1.75,1.2,3.0,30,.85)
    plate([(-9,-1),(9,-1),(9,8),(-9,8)],.5,paper('F0A462',mix=.35),holes=(hole,),loc=(0,wy,0),bev=.05)
    wd=wood('A8622E');tube([(x,wy-.27,z) for x,z in hole],.18,wd,n=0);box((0,wy-.36,1.12),(4.2,.65,.22),wd,bev=.08)
    for x in(-.58,.58):box((x,wy,2.8),(.12,.18,3.4),wd,bev=.04)
    box((0,wy,3.05),(3.5,.18,.12),wd,bev=.04)
    # evening outside
    p=c.y(.55,.19,12);ball(p,.55,flat('#FFF0A8'),sc=(1,.2,1))
    for x,y,rr_,col in((-2.8,12,2.6,'#8A5AA8'),(1.8,13,3.0,'#7A52A6'),(0,9,1.4,'#5C468E')):ball((x,y,-.6),rr_,flat(col),sc=(1.4,.3,.75))
    palm((-1.3,8,.3),2.6,(.1,0),seed=6,leaf=flat('#453272'),trunk=flat('#453272'),nut=False)
    for u,v,wd_ in((.42,.11,.9),(.63,.3,.6)):cloud(tuple(c.y(u,v,11)),wd_,'FFC0A8',.45,(1,.55,.45))
    box((0,2.68,.34),(18,.2,.68),paint('B9493C',wear=.5),bev=.05)
    # curtains
    for s in(-1,1):
        sheet(lambda u,v,s=s:(s*(2.75-1.0*u*(1-.6*math.sin(pi*min(v*1.1,1)))),2.5+.1*math.sin(u*24),.55+4.6*v),48,40,linen('2A9D8F'),thick=.05)
        tube([(s*(2.72-.0),2.4,1.95),(s*2.2,2.3,1.9),(s*1.98,2.45,1.98)],.09,linen('FFD02E'),n=8)
    for i,x in enumerate(np.arange(-7,7.2,.72)):box((x,-.6,-.2),(.7,8,.4),plank(('B06C3A','A06030','BC7844')[i%3],rot=(0,0,pi/2),scale=.25),bev=.03)
    rug(0,-.3,8.2,4.0,'C8433A','2F5FA8')
    # low table, tray, dates and jug
    tb=wood('C8853F',mix=1);cyl((0,-.3,.6),2.0,.2,tb,bev=.08)
    for a in(.5,2.64,3.64,5.78):cyl((1.45*math.cos(a),-.3+1.2*math.sin(a),.05),.14,.58,wood('9A5E33'),r2=.2)
    gd=gold('F2B548');cyl((0,-.3,.8),1.6,.07,gd,bev=.02);tube([(1.6*math.cos(a),-.3+1.6*math.sin(a),.9) for a in np.linspace(0,2*pi,60)[:-1]],.07,gd,cyclic=True,n=2)
    jx,jy=-.75,-.15;jm=clay('2F86DD',rough=.3,coat=.4)
    lathe([(0,0),(.3,0),(.33,.08),(.56,.4),(.55,.72),(.36,.98),(.22,1.15),(.22,1.4),(.33,1.56),(.27,1.57),(.17,1.45),(0,1.42)],jm,loc=(jx,jy,.86),smooth_line=5)
    tube([(jx-.22,jy,.86+1.38),(jx-.66,jy,.86+1.34),(jx-.74,jy,.86+.95),(jx-.52,jy,.86+.68)],.085,jm)
    for zz,rr_ in((.47,.575),(1.17,.245)):tube([(jx+rr_*math.cos(a),jy+rr_*math.sin(a),.86+zz) for a in np.linspace(0,2*pi,40)[:-1]],.045,gd,cyclic=True,n=2)
    for x,y in((-.05,-1.15),(-.62,-1.0)):
        lathe([(0,0),(.14,0),(.17,.04),(.22,.42),(.19,.43),(.14,.09),(0,.08)],glass('FFE8C0'),loc=(x,y,.87),smooth_line=3);cyl((x,y,.96),.15,.2,M('tea','C8621F',rough=.15,emit=.08),r2=.175,bev=.01)
    bx,by=.72,-.5;lathe([(0,.0),(.45,0),(.76,.22),(.82,.3),(.74,.31),(.6,.16),(0,.12)],clay('FFF0D2',rough=.35),loc=(bx,by,.87),smooth_line=4)
    tube([(bx+.8*math.cos(a),by+.8*math.sin(a),1.17) for a in np.linspace(0,2*pi,44)[:-1]],.045,clay('2A9D8F'),cyclic=True,n=2)
    dm=M('date','8A3E1C',clay=1.4,rough=.28,coat=.5);dm2=M('date2','B25A22',clay=1.4,rough=.28,coat=.5)
    spots=[(r*math.cos(a),r*math.sin(a),zz) for r,n,zz in((.52,9,1.14),(.27,6,1.28),(.05,2,1.44)) for a in np.linspace(0,2*pi,n,endpoint=False)]
    for dx,dy,zz in spots:ball((bx+dx,by+dy,zz),.16,dm if R.random()<.65 else dm2,sc=(1.45,1,.92),seg=28,rot=(0,R.uniform(-.3,.3),math.atan2(dy,dx)+R.uniform(-.5,.5)))
    # lantern, cushions, plant
    lantern(group(loc=(3.25,-.1,.08)),h=2.3);glow((3.25,-.8,1.3),55,(1,.6,.22),.2);glow((2.9,-.2,1.2),18,(1,.66,.3),.1)
    cushion((-3.2,1.6,.82),1.8,1.45,'FFD02E',(-.22,0,.2),'EF5A48');cushion((-4.3,.6,.6),1.5,1.15,'45B06C',(-.3,0,.45));cushion((2.25,1.8,.78),1.7,1.35,'9C7BF2',(-.2,0,-.15))
    pot((4.45,1.8,.05),1.3,'2A9D8F');lf=leaf_mesh(leafm('3A9A48'),.8,.55,.07)
    for i in range(30):
        a=i*2.4;t=i/30;p=V((4.45+math.cos(a)*(.45-.25*t),1.8+math.sin(a)*(.45-.25*t),1.1+1.5*t));tube([(4.45,1.8,.8),p],.035,leafm('2E7A40'),n=0);inst(lf,p,(.25,-.4-t*.5,a),.95)
    # a shelf with books on the left wall
    box((-3.9,2.55,2.75),(2.1,.55,.14),wd,bev=.04)
    for i,col in enumerate(('2F86DD','45B06C','EF5A48','FFD02E')):
        hh=.85+.16*((i*2)%3);box((-4.6+i*.3,2.55,2.82+hh/2),(.25,.4,hh),linen(col),bev=.05)
    lathe([(0,0),(.18,0),(.34,.26),(.25,.5),(.12,.62),(.19,.72),(0,.7)],clay('D8683C'),loc=(-3.2,2.55,2.82),smooth_line=5)
    area((0,2.4,3.0),55,(1,.62,.36),2.5,(0,-2,0));glow((-2,-2.5,3.5),50,(1,.8,.55),.8)
    return c.opt()

# ---------- Madinah courtyard
def madinah_courtyard(w,h):
    reset(**{**RS,'sun':4.3,'sun_dir':(.6,1,-1.1)});sky([(0,'#3FB2EC'),(.3,'#8AD6F4'),(.62,'#E4F5EC'),(1,'#FFF0D2')])
    c=Cam((0,0,2.35),math.degrees(math.atan((.5-.62)*36*9/16/42)),15,42,w,h)
    st=stone('FFF2D8',mix=.55);sd=stone('F0D6A4',mix=.6);te=paint('2A9D8F',wear=.5,mix=.45);gd=gold('F2B233')
    # tiled floor
    for i in range(-14,15):
        for j in range(-9,9):
            x=i*1.1;y=j*1.1+1;box((x,y,-.15),(1.06,1.06,.3),stone(('F6E2BC','EBCB98')[(i+j)%2],mix=.45),bev=.03,rot=(0,0,0))
    box((0,11,-.2),(34,2,.3),sd)
    # arcade
    ay=4.6;span=2.9
    for i in range(-4,4):
        x0=(i+.5)*span
        hole=[(x+x0+span/2 if False else x+x0,z) for x,z in arch_pts(span/2-.24,2.3,2.55,18,.9)]
        outline=[(x0-span/2,2.55)]+hole[1:-1]+[(x0+span/2,2.55),(x0+span/2,4.45),(x0-span/2,4.45)]
        plate(outline,.62,st,bev=.04,loc=(0,ay,0))
        tube([(x,ay-.33,z) for x,z in hole[1:-1]],.085,te,n=0);tube([(x,ay-.33,z+.0) for x,z in [(x0+(x-x0)*.86,2.55+(z-2.55)*.86) for x,z in hole[1:-1]]],.04,gd,n=0)
    for i in range(-4,5):
        x=i*span
        cyl((x,ay,0),.4,.28,sd);cyl((x,ay,.28),.25,2.1,st,r2=.21);cyl((x,ay,.34),.3,.12,gd);cyl((x,ay,2.26),.3,.12,gd);cyl((x,ay,2.36),.3,.24,sd,r2=.4);box((x,ay,2.66),(.78,.68,.14),sd,bev=.04)
        ball((x,ay-.34,3.75),.17,te,sc=(1,.4,1));ball((x,ay-.4,3.75),.08,gd,sc=(1,.5,1))
    box((0,ay,4.55),(30,.8,.22),sd,bev=.07)
    for x in np.arange(-13,13.1,.62):plate([(-.22,0),(.22,0),(.22,.18),(0,.45),(-.22,.18)],.4,st,bev=.04,loc=(x,ay,4.66))
    # green dome behind
    dz=4.05;g_=clay('1F9E62',rough=.38,coat=.35)
    cyl((0,9.5,0),2.05,dz+.55,st);cyl((0,9.5,dz+.45),2.2,.3,sd)
    for k in range(9):
        a=pi+(k+.5)*pi/9;box((2.06*math.cos(a),9.5+2.06*math.sin(a),dz+.05),(.12,.3,.6),te,bev=.05,rot=(0,0,a))
    door=[(-.55,dz-1.9)]+[(x,z+dz-1.9) for x,z in arch_pts(.55,0,1.3,16)[1:-1]]+[(.55,dz-1.9)]
    plate(door,.2,te,bev=.04,loc=(0,7.45,0));tube([(x,7.33,z) for x,z in door[1:-1]],.08,gd,n=0)
    prof=[(1.95,0),(2.18,.45),(2.2,1.0),(1.9,1.7),(1.2,2.28),(.45,2.62),(.1,2.82),(0,2.85)]
    lathe(prof,g_,loc=(0,9.5,dz+.72),smooth_line=8)
    pr=curve(prof,8)
    for k in range(16):
        a=k*2*pi/16;tube([((r+.015)*math.cos(a),9.5+(r+.015)*math.sin(a),dz+.72+zz) for r,zz in pr[::3]],.045,clay('3DBA78',rough=.4),n=0)
    tube([(0,9.5,dz+3.5),(0,9.5,dz+4.1)],.07,gd,n=0);ball((0,9.5,dz+3.72),.18,gd);plate(crescent(.34),.14,gd,bev=.04,loc=(0,9.5,dz+4.38))
    # minarets
    for u in(.085,.915):
        x=c.y(u,.3,8.5).x;cyl((x,8.5,0),.42,5.9,st,r2=.36);cyl((x,8.5,5.85),.62,.2,sd);cyl((x,8.5,6.05),.3,.7,st);lathe([(.34,0),(.42,.22),(.3,.55),(.07,.8),(0,.84)],g_,smooth_line=6,loc=(x,8.5,6.72));plate(crescent(.16),.08,gd,bev=.025,loc=(x,8.5,7.75));tube([(x,8.5,7.5),(x,8.5,7.66)],.035,gd,n=0)
    # a low wall beyond the arches, with greenery
    box((0,7.6,.55),(34,.5,1.1),sd,bev=.05);box((0,7.55,1.14),(34,.65,.14),te,bev=.04)
    for u,yd,H,s in((.205,10.5,4.6,2),(.8,11,4.9,5),(.02,11,4.2,7),(.985,10,4.0,9)):
        x=c.y(u,.5,yd).x;palm((x,yd,0),H,(.03 if u<.5 else -.03,0),seed=s,nut=False)
    for x in(-9.5,-6.2,-4.2,4.0,6.4,9.6):bush((x,8.4,1.2),.8,R.choice(['3FA653','2E9150','6CC04A']),60)
    # bench
    by=.3;sb=stone('E8D3AE',mix=.7)
    box((0,by,.92),(3.5,1.05,.28),stone('F4E3C0',mix=.7),bev=.09)
    for x in(-1.28,1.28):box((x,by,.42),(.45,.85,.76),sb,bev=.09);box((x,by,.09),(.62,.98,.18),sb,bev=.06)
    box((0,by-.54,.92),(3.1,.05,.1),te,bev=.02)
    # potted palms and shrubs
    for u,yd in((.135,.6),(.865,.6)):
        x=c.y(u,.7,yd).x
        lathe([(0,0),(.48,0),(.55,.12),(.72,.86),(.82,.92),(.82,1.08),(.66,1.1),(0,1.0)],clay('D8683C'),loc=(x,yd,0),smooth_line=3)
        tube([(x+.7*math.cos(a),yd+.7*math.sin(a),.66) for a in np.linspace(0,2*pi,40)[:-1]],.06,paint('2A9D8F'),cyclic=True,n=2)
        palm((x,yd,.95),2.0,(.02 if u<.5 else -.02,0),r=.13,seed=int(u*20),nut=False,fl=.62,n=9)
    for u,yd,r in((.265,2.4,.5),(.735,2.4,.5)):
        x=c.y(u,.7,yd).x;pot((x,yd,0),.85,'2F86DD');bush((x,yd,.85),.45,'3FA653',60)
    for u,v,wd in((.22,.075,2.4),(.73,.1,2.0)):cloud(tuple(c.y(u,v,30)),wd)
    return c.opt()

# ---------- olive garden
def olive(base,sc,seed,lf):
    rr=random.Random(seed);g=group(loc=base,sc=sc);bark=M('bark','9C7048',tx='raw_plank_wall',scale=.8,mix=1,bump=1,rough=.85,clay=1.4)
    for k in range(3):
        a0=k*2.1+rr.random();P=[];r=[]
        for t in np.linspace(0,1,14):a=a0+t*3.6;d=.24*(1-t*.5);P.append((d*math.cos(a)+.12*math.sin(t*7+k),d*math.sin(a),t*1.7));r.append(.27*(1-.5*t)*(1+.18*math.sin(t*17+k*2)))
        tube(P,r,bark,n=6,parent=g)
        tube([(.34*math.cos(a0),.34*math.sin(a0),-.05),(.18*math.cos(a0),.18*math.sin(a0),.25),(0,0,.5)],[.08,.18,.2],bark,parent=g)
    ends=[(-1.15,-.1,2.3),(1.2,.0,2.45),(-.45,-.3,2.95),(.55,.2,3.05),(0,.1,2.5),(-.8,.4,2.85),(.95,-.35,2.85)]
    for i,e in enumerate(ends):
        s=V((0,0,1.35+.05*i));E=V(e);m=(s+E)/2+V((rr.uniform(-.2,.2),rr.uniform(-.2,.2),-.18));tube([s,m,E],[.16,.11,.06],bark,parent=g)
    core=leafm('5E9474')
    for e in ends:
        ball(e,.45,core,sc=(1.15,1,.8),seg=24,parent=g)
        b=set(bpy.context.scene.objects);clump(e,.74,lf[0],85,1,.72);clump((e[0],e[1],e[2]+.08),.76,lf[1],60,1,.7);[setattr(o,'parent',g) for o in since(b)]
    olv=M('olive','4A5A2A',clay=.5,rough=.3,coat=.4)
    for i in range(14):
        e=V(rr.choice(ends));a=rr.uniform(3.6,5.8);ball(e+V((math.cos(a)*.72,math.sin(a)*.72,rr.uniform(-.35,.15))),.075,olv,sc=(1,1,1.3),seg=16,parent=g)
def olive_garden(w,h):
    reset(**{**RS,'sun':3.9});sky([(0,'#45B6EC'),(.24,'#90D8F2'),(.4,'#E2F5EA'),(.47,'#FFF0D2'),(1,'#FFF0D2')])
    c=Cam((0,0,2.0),5,14,42,w,h)
    g=lambda X,Y:noise2(X,Y,.35,6)*.12+3.6*np.exp(-(((X+15)/10)**2+((Y-30)/10)**2))+4.6*np.exp(-(((X-14)/11)**2+((Y-34)/11)**2))+2.6*np.exp(-(((X-1)/9)**2+((Y-46)/12)**2))+.45*np.exp(-(((X-.2)/6)**2+((Y-7)/4)**2))
    path=lambda X,Y:np.abs(X-(.2+np.sin(Y*.33)*1.3))-(.95+.0*Y)
    def col(X,Y,Z):
        cl=mixc(mixc(L3('#4FA63A'),L3('#8CBE3A'),noise2(X,Y,.6,2)*.6+.4),L3('#2F8642'),np.clip(noise2(X,Y,.28,9)*1.2-.2,0,1))
        return mixc(cl,mixc(L3('#F2CF90'),L3('#E0B370'),noise2(X,Y,3,4)*.5+.5),smooth(.18,-.12,path(X,Y)+noise2(X,Y,2.2,5)*.2)*smooth(30,18,Y))
    terrain(g,-45,45,-10,75,clay('FFFFFF',clay=.8,rough=.75),520,460,col=col,bias=1.8)
    z=lambda x,y:float(g(np.array(x),np.array(y)))
    lm=[M('oliveleaf','8DB89A',clay=.4,rough=.42,sss=.1),M('oliveleaf2','B9D3B0',clay=.4,rough=.42)];lf=[leaf_mesh(m,.33,.42,.08) for m in lm]
    for u,yd,s,sd in((.13,2.6,1.3,3),(.875,3.6,1.28,8),(.335,13,1.15,5),(.68,17,1.1,11)):
        x=c.y(u,.6,yd).x;olive((x,yd,z(x,yd)-.08),s,sd,lf)
    for i in range(46):
        x=R.uniform(-24,24);y=R.uniform(23,48);zz=z(x,y);r=R.uniform(.55,.95)
        tube([(x,y,zz-.1),(x+.1,y,zz+r)],.14,wood('8A6038'),n=0);blob([((x+dx*r,y,zz+r*(1.4+dz)),r*q) for dx,dz,q in((0,.15,.75),(-.6,-.1,.55),(.6,-.05,.55))],leafm(R.choice(['7FB090','93C09A','5FA070'])),r/8,r*.2,r*.4,2)
    # bench
    by=2.8;bx=c.y(.52,.7,by).x;sb=stone('D8CBB4',mix=.75);zz=z(bx,by)
    box((bx,by,zz+.83),(2.9,.95,.26),stone('EDE0C4',mix=.75),bev=.09)
    for x in(-1.05,1.05):box((bx+x,by,zz+.36),(.4,.75,.72),sb,bev=.1);box((bx+x,by,zz+.07),(.56,.88,.16),sb,bev=.06)
    # low dry-stone wall
    for x in np.arange(-22,23,.62):
        y=19+math.sin(x*.3)*1.2
        if abs(x-.3)<1.6:continue
        for k in range(2):
            xx=x+k*.3;box((xx,y,z(xx,y)+.18+k*.36),(.62,.5,.36),stone(R.choice(['D9C8A8','C4B090','E4D8BC'])),bev=.13,rot=(0,R.uniform(-.08,.08),R.uniform(-.1,.1)))
    # stepping stones, rocks, grass and flowers
    for y in(-3.6,-2.0,-.5,.9):
        x=.2+math.sin(y*.33)*1.3+R.uniform(-.25,.25);cyl((x,y,z(x,y)-.04),.55,.12,stone('CDBB9C'),bev=.05,sc=(1.15,.85,1))
    gm=[leafm('4FA83C'),leafm('7DBF40')]
    for i in range(200):
        x=R.uniform(-11,11);y=R.uniform(-4.5,13)
        if path(x,y)<.35:continue
        tuft((x,y,z(x,y)-.04),R.uniform(.18,.34),gm[i%2],7,.7)
    for u,v in((.06,.9),(.11,.95),(.29,.86),(.68,.9),(.74,.84),(.94,.93),(.9,.88),(.23,.93)):
        p=c.z(u,v,.15);zz=z(p.x,p.y)+.22;fc=clay(R.choice(['FFF6E2','FFD02E','9C7BF2','EF5A48']))
        for j in range(3):
            x,y=p.x+R.uniform(-.3,.3),p.y+R.uniform(-.3,.3)
            for k in range(5):a=k*2*pi/5;ball((x+.08*math.cos(a),y,zz+j*.04+.08*math.sin(a)),.062,fc,seg=12)
            ball((x,y-.05,zz+j*.04),.05,clay('F2A93B'),seg=12);tube([(x,y,zz-.25),(x,y,zz+j*.04)],.022,gm[0],n=0)
    for u,v,r in((.955,.82,.34),(.045,.8,.3),(.39,.66,.2)):
        p=c.z(u,v,.1);rock((p.x,p.y,z(p.x,p.y)+r*.3),r,'C4B294')
    for u,v,wd in((.3,.11,2.8),(.56,.22,1.8),(.74,.08,3.2)):cloud(tuple(c.y(u,v,55)),wd*1.5)
    return c.opt()

def finish(name,w,h,lim,q=88):
    """a light unsharp mask, then webp as sharp as the size limit allows"""
    from PIL import Image,ImageFilter
    im=Image.open(kit.OUT+name+'.png').convert('RGB')
    if im.size!=(w,h):im=im.resize((w,h),Image.LANCZOS)
    im=im.filter(ImageFilter.UnsharpMask(radius=.8,percent=45,threshold=1))
    while True:
        im.save(kit.OUT+name+'.webp',quality=q,method=6)
        if os.path.getsize(kit.OUT+name+'.webp')<=lim or q<=84:break
        q-=1
    print('MADE',name,im.size,q,os.path.getsize(kit.OUT+name+'.webp'))
# name in the app -> (function, width, height, byte limit)
PIC={f'ill_{n}':(globals()[n],w,h,lim) for n,w,h,lim in(('home_hero',1152,864,350000),('login_world',2560,1920,450000),('map_bg',3200,1800,700000),('scene_beach',2560,1440,400000),('scene_classroom',2560,1440,400000),('scene_sawah',2560,1440,400000))}
PIC.update({f'story_scene_{n}':(globals()[n],2048,1152,300000) for n in('desert_night','oasis_well','lantern_study','madinah_courtyard','olive_garden','warm_home')})
RS={}
if __name__=='__main__':
    a=sys.argv[1:];o=dict(x.split('=') for x in a if '=' in x);n=[x for x in a if '=' not in x];K=float(o.get('k',1))
    if n==['all']:n=list(PIC)
    RS=dict(spp=int(o.get('spp',48)),threads=int(o.get('t',2)))
    import time
    for k in n:
        k=next(p for p in PIC if p==k or p.endswith('_'+k));fn,w,h,lim=PIC[k];w,h=int(w*K),int(h*K);t=time.time();R.seed(5);r=fn(w,h);r.pop('quality',None);bpy.context.scene.cycles.adaptive_threshold=.05 if w>2400 else .035;bpy.context.scene.cycles.max_bounces=5;shoot(k,w,h,**r);finish(k,w,h,lim)
        print('TIME',k,round(time.time()-t),flush=True)
