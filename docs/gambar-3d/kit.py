"""Shared kit for every 3D picture in Haho Learn: same light, camera and materials as Haho and his ship.
Units: an object is about 2 units tall, stands on z=0, its front looks at -y.
Hard rule: no living beings with faces; no eyes, nose, mouth or fingers on anything."""
import bpy,math,os,sys,subprocess,numpy as np
from mathutils import Vector,Matrix
HERE=os.path.dirname(os.path.abspath(__file__));sys.path.insert(0,os.path.join(HERE,'..','hari-ini'))
W=os.environ.get('ART_WORK',HERE);T=os.path.join(W,'tex','');OUT=os.path.join(W,'out','');os.makedirs(T,exist_ok=True);os.makedirs(OUT,exist_ok=True)
FONT=os.path.join(HERE,'..','..','app/src/main/res/font/sour_gummy_extrabold.ttf')
pi=math.pi

def lin(h):
    h=h.lstrip('#');v=[int(h[i:i+2],16)/255 for i in(0,2,4)];return tuple(x/12.92 if x<.04045 else((x+.055)/1.055)**2.4 for x in v)
def link(o):bpy.context.scene.collection.objects.link(o);return o
def tex(name,k):
    """CC0 picture from Poly Haven, fetched once: k = diff or disp"""
    r=os.environ.get('TEXRES','1k');p=f'{T}{name}_{k}{"" if r=="1k" else "_"+r}.jpg'  # TEXRES=2k for sharp finals
    if not os.path.exists(p):subprocess.run(['curl','-sf','-o',p,f'https://dl.polyhaven.org/file/ph-assets/Textures/jpg/{r}/{name}/{name}_{k}_{r}.jpg'],check=True)
    i=bpy.data.images.load(p,check_existing=True)
    if k!='diff':i.colorspace_settings.name='Non-Color'
    return i

# ---------- scene
def reset(spp=48,threads=0,el=20,bg=None,sun=4.2,sky=.8,sun_dir=(.75,1,-1.05),sun_col=(1,.92,.78),soft=.09):
    """empty scene with the light Haho stands in; bg = colour of a floor and wall, None = see-through"""
    bpy.ops.wm.read_factory_settings(use_empty=True);S=bpy.context.scene;S.render.engine='CYCLES';C=S.cycles;C.samples=spp;C.use_denoising=True;C.denoiser='OPENIMAGEDENOISE';C.max_bounces=8;C.transparent_max_bounces=12;C.sample_clamp_indirect=4;C.caustics_reflective=C.caustics_refractive=False
    if threads:S.render.threads_mode='FIXED';S.render.threads=threads
    S.view_settings.view_transform='Khronos PBR Neutral';S.view_settings.exposure=.22;S.render.film_transparent=True;S.render.image_settings.file_format='PNG';S.render.image_settings.color_mode='RGBA'
    w=bpy.data.worlds.new('w');S.world=w;w.use_nodes=True;N,L=w.node_tree.nodes,w.node_tree.links;b=N['Background'];e=N.new('ShaderNodeTexEnvironment');e.image=bpy.data.images.load(T+'sky.hdr');tc=N.new('ShaderNodeTexCoord');mp=N.new('ShaderNodeMapping');mp.inputs['Rotation'].default_value[2]=math.radians(150);L.new(tc.outputs['Generated'],mp.inputs[0]);L.new(mp.outputs[0],e.inputs[0]);L.new(e.outputs[0],b.inputs[0]);b.inputs[1].default_value=sky
    s=bpy.data.lights.new('sun','SUN');s.energy=sun;s.angle=soft;s.color=sun_col;o=link(bpy.data.objects.new('sun',s));o.rotation_euler=Vector(sun_dir).to_track_quat('-Z','Y').to_euler()
    return S
def glow(loc,power=60,col=(1,.72,.35),size=.15):
    l=bpy.data.lights.new('glow','POINT');l.energy=power;l.color=col;l.shadow_soft_size=size;o=link(bpy.data.objects.new('glow',l));o.location=loc;return o
def bounds():
    dg=bpy.context.evaluated_depsgraph_get();P=[]
    for o in bpy.context.scene.objects:
        if o.type in('MESH','CURVE','FONT') and not o.hide_render:
            e=o.evaluated_get(dg);m=e.to_mesh();v=np.empty(len(m.vertices)*3,np.float32);m.vertices.foreach_get('co',v);M=np.array(o.matrix_world);P.append(v.reshape(-1,3)@M[:3,:3].T+M[:3,3]);e.to_mesh_clear()
    return np.concatenate(P)
def shoot(name,w,h,el=18,az=0,pad=.03,lens=85,ss=2,fit=True,at=None,dist=None,quality=88):
    """fits everything into w x h (pad = empty share per side), renders ss times larger, saves out/<name>.webp"""
    S=bpy.context.scene;bpy.context.view_layer.update();cam=bpy.data.cameras.new('c');co=link(bpy.data.objects.new('c',cam));S.camera=co;cam.lens=lens;cam.sensor_fit='HORIZONTAL';cam.sensor_width=36;cam.clip_end=500
    e,a=math.radians(el),math.radians(az);f=Vector((math.sin(a)*math.cos(e),math.cos(a)*math.cos(e),-math.sin(e)));R=(-f).to_track_quat('Z','Y');co.rotation_euler=R.to_euler();S.render.resolution_x,S.render.resolution_y=w*ss,h*ss
    if at is None:
        P=bounds();c=(P.min(0)+P.max(0))/2;D=dist or 14.;M=np.array(R.to_matrix());tw=36/lens/2*(1-2*pad);th=tw*h/w*(1-2*pad)/(1-2*pad);pos=np.array(c)-np.array(f)*D
        for _ in range(12): # move until the outline is centred and touches the frame
            q=(P-pos)@M;z=-q[:,2];x,y=q[:,0]/z,q[:,1]/z;cx,cy=(x.min()+x.max())/2,(y.min()+y.max())/2;k=max((x.max()-x.min())/2/tw,(y.max()-y.min())/2/th);zc=z.mean();pos=pos+M[:,0]*cx*zc+M[:,1]*cy*zc
            if fit:pos=pos-np.array(f)*(zc*(k-1))
        co.location=pos
    else:co.location=Vector(at)-f*(dist or 14)
    p=OUT+name+'.png';S.render.filepath=p;bpy.ops.render.render(write_still=True)
    bpy.context.view_layer.update();pack(name,w,h,quality)
def pack(name,w,h,quality=88):
    from PIL import Image
    im=Image.open(OUT+name+'.png').convert('RGBA');a=np.asarray(im,np.float32)/255;a[...,:3]*=a[...,3:];big=Image.fromarray((a*255+.5).astype(np.uint8),'RGBA').resize((w,h),Image.LANCZOS);a=np.asarray(big,np.float32)/255;a[...,:3]=np.clip(a[...,:3]/np.maximum(a[...,3:],1e-3),0,1);im=Image.fromarray((a*255+.5).astype(np.uint8),'RGBA')
    if a[...,3].min()>.99:im=im.convert('RGB')
    im.save(OUT+name+'.webp',quality=quality,method=6);print('MADE',name,im.size,os.path.getsize(OUT+name+'.webp'))

# ---------- materials (box-projected, so any mesh works without UVs)
def M(name,col='FFFFFF',tx=None,scale=.5,mix=.6,bump=.5,rough=.6,spec=.4,metal=0,sheen=0,sss=0,clay=0,wear=0,under='D9A066',rot=(0,0,0),glass=0,emit=0,pic=None,coat=0):
    """col = colour. tx = Poly Haven name: its light and dark (mix) and relief (bump) go under the colour.
    clay = hand-made dents. wear = paint rubbed off at the edges, `under` shows. pic = own picture instead of col."""
    m=bpy.data.materials.new(name);m.use_nodes=True;N,L=m.node_tree.nodes,m.node_tree.links;b=N['Principled BSDF'];I=b.inputs
    I['Roughness'].default_value=rough;I['Specular IOR Level'].default_value=spec;I['Metallic'].default_value=metal;I['Base Color'].default_value=(*lin(col),1)
    if coat:I['Coat Weight'].default_value=coat;I['Coat Roughness'].default_value=.15
    if sheen:I['Sheen Weight'].default_value=sheen;I['Sheen Roughness'].default_value=.45;I['Sheen Tint'].default_value=(*[c*.6+.4 for c in lin(col)],1)
    if sss:I['Subsurface Weight'].default_value=sss;I['Subsurface Radius'].default_value=(1,.5,.3);I['Subsurface Scale'].default_value=.1
    if glass:I['Transmission Weight'].default_value=glass;I['IOR'].default_value=1.3
    if emit:I['Emission Color'].default_value=(*lin(col),1);I['Emission Strength'].default_value=emit
    tc=N.new('ShaderNodeTexCoord');colr=None;nrm=None
    def rgb(h):n=N.new('ShaderNodeRGB');n.outputs[0].default_value=(*lin(h),1);return n.outputs[0]
    def bumpn(h,dist,st=1.):
        nonlocal nrm
        n=N.new('ShaderNodeBump');n.inputs['Strength'].default_value=st;n.inputs['Distance'].default_value=dist;L.new(h,n.inputs['Height'])
        if nrm:L.new(nrm,n.inputs['Normal'])
        nrm=n.outputs[0]
    def noise(sc,det=3):n=N.new('ShaderNodeTexNoise');n.inputs['Scale'].default_value=sc;n.inputs['Detail'].default_value=det;L.new(tc.outputs['Object'],n.inputs[0]);return n.outputs[0]
    def box(im,sc,ro=rot):
        mp=N.new('ShaderNodeMapping');mp.inputs['Scale'].default_value=(sc,)*3;mp.inputs['Rotation'].default_value=ro;L.new(tc.outputs['Object'],mp.inputs[0]);i=N.new('ShaderNodeTexImage');i.image=im;i.projection='BOX';i.projection_blend=.25;L.new(mp.outputs[0],i.inputs[0]);return i.outputs[0]
    if pic:
        i=N.new('ShaderNodeTexImage');i.image=bpy.data.images.load(pic,check_existing=True);uv=N.new('ShaderNodeUVMap');L.new(uv.outputs[0],i.inputs[0]);colr=i.outputs[0]
    if tx:
        im=tex(tx,'diff');a=np.empty(len(im.pixels),np.float32);im.pixels.foreach_get(a);a=a.reshape(-1,4)[::37,:3]@np.array([.2126,.7152,.0722]);v=np.clip(a,0,1)**2.2;mean=float(v.mean())
        bw=N.new('ShaderNodeRGBToBW');L.new(box(im,scale),bw.inputs[0]);r=N.new('ShaderNodeMapRange');r.clamp=False;r.inputs[1].default_value=0;r.inputs[2].default_value=mean;r.inputs[3].default_value=1-mix;r.inputs[4].default_value=1;L.new(bw.outputs[0],r.inputs[0])
        s=N.new('ShaderNodeVectorMath');s.operation='SCALE';L.new(colr or rgb(col),s.inputs[0]);L.new(r.outputs[0],s.inputs['Scale']);colr=s.outputs[0];bumpn(box(tex(tx,'disp'),scale),.05*bump/max(scale,.1))
    if clay:bumpn(noise(2.2),.09*clay,.6);bumpn(noise(9,4),.012*clay,.7);bumpn(noise(55,4),.0025*clay,.6)
    if wear:
        bv=N.new('ShaderNodeBevel');bv.inputs['Radius'].default_value=.04;bv.samples=6;g=N.new('ShaderNodeNewGeometry');d=N.new('ShaderNodeVectorMath');d.operation='DOT_PRODUCT';L.new(bv.outputs[0],d.inputs[0]);L.new(g.outputs['Normal'],d.inputs[1])
        r=N.new('ShaderNodeMapRange');r.inputs[1].default_value=.985;r.inputs[2].default_value=.88;L.new(d.outputs['Value'],r.inputs[0]);r2=N.new('ShaderNodeMapRange');r2.inputs[1].default_value=.46;r2.inputs[2].default_value=.62;r2.inputs[4].default_value=wear;L.new(noise(5,4),r2.inputs[0]);q=N.new('ShaderNodeMath');q.operation='MULTIPLY';L.new(r.outputs[0],q.inputs[0]);L.new(r2.outputs[0],q.inputs[1])
        x=N.new('ShaderNodeMix');x.data_type='RGBA';L.new(q.outputs[0],x.inputs[0]);L.new(colr or rgb(col),x.inputs[6]);x.inputs[7].default_value=(*lin(under),1);colr=x.outputs[2]
    if colr:
        L.new(colr,I['Base Color'])
        if emit and pic:L.new(colr,I['Emission Color'])
    if nrm:L.new(nrm,I['Normal'])
    return m
# the house materials: use these first
def clay(col,**k):return M('clay',col,**{**dict(clay=1,rough=.5,sss=.12,sheen=.1,spec=.4),**k})
def paint(col,**k):return M('paint',col,**{**dict(tx='white_planks_clean',scale=.45,mix=.7,bump=.5,rough=.42,wear=.85),**k}) # painted wood, like the ship
def wood(col='C98848',**k):return M('wood',col,**{**dict(tx='oak_veneer_01',scale=.45,mix=1.,bump=.8,rough=.5),**k})
def plank(col='C98848',**k):return M('plank',col,**{**dict(tx='raw_plank_wall',scale=.3,mix=1.,bump=.7,rough=.55),**k})
def linen(col,**k):return M('linen',col,**{**dict(tx='rough_linen',scale=1.2,mix=.75,bump=.35,rough=.85,sheen=.35,spec=.2),**k}) # cloth, book covers
def paper(col='FFF8E8',**k):return M('paper',col,**{**dict(tx='plastered_wall',scale=.6,mix=.35,bump=.12,rough=.85,spec=.2,sss=.1),**k})
def leather(col,**k):return M('leather',col,**{**dict(tx='leather_white',scale=.8,mix=.6,bump=.35,rough=.45),**k})
def stone(col='F4EDDD',**k):return M('stone',col,**{**dict(tx='plastered_wall',scale=.7,mix=.7,bump=.4,rough=.8,spec=.25,clay=.4),**k})
def gold(col='FFC95A',**k):return M('gold',col,**{**dict(metal=.72,rough=.3,clay=.3,spec=.7),**k}) # not fully metal: stays sunny instead of brown
def steel(col='D5DAE4',**k):return gold(col,**{**dict(rough=.25,clay=0),**k})
def glass(col='FFFFFF',**k):return M('glass',col,**{**dict(glass=1,rough=.04,spec=.5),**k})
def rope(col='E3C48E',**k):return M('rope',col,**{**dict(tx='hessian_230',scale=2.5,mix=.5,bump=.4,rough=.9),**k})
def leafm(col='4FAE62',**k):return M('leaf',col,**{**dict(clay=.6,rough=.5,sheen=.15,sss=.15,spec=.4),**k})
def light(col='FFD98A',e=3.,**k):return M('light',col,emit=e,**k)

# ---------- shapes
def fin(o,m,bev=0,seg=4,sub=0,smooth=True,parent=None,rot=None,loc=None,sc=None,ang=.6):
    o.data.materials.clear();o.data.materials.append(m)
    if loc is not None:o.location=loc
    if rot is not None:o.rotation_euler=rot
    if sc is not None:o.scale=sc
    if parent:o.parent=parent
    if bev:b=o.modifiers.new('b','BEVEL');b.width=bev;b.segments=seg;b.limit_method='ANGLE';b.angle_limit=ang
    if sub:s=o.modifiers.new('s','SUBSURF');s.levels=s.render_levels=sub
    if smooth and o.type=='MESH':
        for p in o.data.polygons:p.use_smooth=True
        if bev:o.modifiers.new('w','WEIGHTED_NORMAL').keep_sharp=True
    return o
def group(loc=(0,0,0),rot=(0,0,0),sc=1,parent=None):o=link(bpy.data.objects.new('g',None));o.location=loc;o.rotation_euler=rot;o.scale=(sc,)*3 if np.isscalar(sc) else sc;o.parent=parent;return o
def mesh(v,f,m,**k):d=bpy.data.meshes.new('m');d.from_pydata([tuple(map(float,p)) for p in v],[],[tuple(map(int,q)) for q in f]);d.update();return fin(link(bpy.data.objects.new('m',d)),m,**k)
def box(c,s,m,bev=.05,**k):
    """c = centre, s = full size, bev = rounded edge"""
    x,y,z=[q/2 for q in s];return mesh([(a*x,b*y,d*z) for d in(-1,1) for b in(-1,1) for a in(-1,1)],[(0,2,3,1),(4,5,7,6),(0,1,5,4),(2,6,7,3),(0,4,6,2),(1,3,7,5)],m,bev=min(bev,min(s)*.49),loc=c,**k)
def lathe(pts,m,loc=(0,0,0),seg=72,sub=0,smooth_line=0,**k):
    """pts = [(radius,z)...] from bottom to top, turned around z; smooth_line = extra points per piece (Catmull-Rom)"""
    p=curve(pts,smooth_line) if smooth_line else np.array(pts,float);n=len(p);a=np.arange(seg)/seg*2*pi;v=[(r*math.cos(t),r*math.sin(t),z) for r,z in p for t in a];f=[(i*seg+j,i*seg+(j+1)%seg,(i+1)*seg+(j+1)%seg,(i+1)*seg+j) for i in range(n-1) for j in range(seg)]
    if p[0][0]>1e-4:f.append(tuple(range(seg))[::-1])
    if p[-1][0]>1e-4:f.append(tuple((n-1)*seg+j for j in range(seg)))
    o=mesh(v,f,m,loc=loc,**{**dict(bev=0),**k});w=o.modifiers.new('weld','WELD');w.merge_threshold=1e-5
    if not k.get('bev') and not smooth_line:o.modifiers.new('es','EDGE_SPLIT').split_angle=math.radians(40)
    return o
def cyl(c,r,h,m,r2=None,bev=.04,seg=72,**k):
    """standing cylinder or cone, c = middle of its foot"""
    r2=r if r2 is None else r2;b=min(bev,h*.45,max(r,r2)*.9);t=[(math.sin(x)*b,b-math.cos(x)*b) for x in np.linspace(0,pi/2,6)];return lathe([(0,0)]+[(max(r-b+u,0),z) for u,z in t]+[(max(r2-b+u,0),h-z) for u,z in t[::-1]]+[(0,h)],m,loc=c,seg=seg,**k)
def ball(c,r,m,sc=(1,1,1),seg=48,**k):
    th=np.linspace(0,pi,seg//2+1);return lathe([(r*math.sin(t),-r*math.cos(t)) for t in th],m,loc=c,seg=seg,sc=sc,smooth_line=0,**k)
def curve(P,n=12):
    P=np.array(P,float);Q=np.concatenate([2*P[:1]-P[1:2],P,2*P[-1:]-P[-2:-1]]);o=[]
    for i in range(1,len(Q)-2):
        for t in np.linspace(0,1,n,endpoint=False):a,b,c,d=Q[i-1:i+3];o.append(.5*(2*b+(c-a)*t+(2*a-5*b+4*c-d)*t*t+(3*b-a-3*c+d)*t**3))
    return np.array(o+[P[-1]])
def tube(pts,r,m,n=12,cyclic=False,**k):
    """round bar through points (list of xyz), r = number or list, one per point given"""
    P=curve(pts,n) if n else np.array(pts,float);c=bpy.data.curves.new('t','CURVE');c.dimensions='3D';c.bevel_depth=1;c.bevel_resolution=6;c.use_fill_caps=True;s=c.splines.new('POLY');s.points.add(len(P)-1);R=np.broadcast_to(np.asarray(r,float),(len(pts),)) if np.ndim(r)==0 else np.asarray(r,float);R=np.interp(np.linspace(0,1,len(P)),np.linspace(0,1,len(pts)),R)
    for q,p,rr in zip(s.points,P,R):q.co=(*p,1);q.radius=rr
    s.use_cyclic_u=cyclic;s.use_smooth=True;o=link(bpy.data.objects.new('t',c));return fin(o,m,**k)
def plate(pts,h,m,bev=.05,holes=(),flat=False,**k):
    """flat outline [(x,z)...] standing up and facing the front, h thick (flat=True: lying on the ground, x,y)"""
    c=bpy.data.curves.new('p','CURVE');c.dimensions='2D';c.fill_mode='BOTH'
    for P in[pts,*holes]:
        s=c.splines.new('POLY');s.points.add(len(P)-1);s.use_cyclic_u=True
        for q,p in zip(s.points,P):q.co=(p[0],p[1],0,1)
    b=min(bev,h*.45);c.extrude=h/2-b;c.bevel_depth=b;c.bevel_resolution=4;c.offset=-b;o=link(bpy.data.objects.new('p',c));bpy.context.view_layer.update();d=bpy.data.meshes.new_from_object(o.evaluated_get(bpy.context.evaluated_depsgraph_get()));bpy.data.objects.remove(o);d.transform(Matrix.Identity(4) if flat else Matrix.Rotation(pi/2,4,'X'));o=link(bpy.data.objects.new('p',d));fin(o,m,**k);o.modifiers.new('weld','WELD').merge_threshold=1e-4;o.modifiers.new('es','EDGE_SPLIT').split_angle=math.radians(35);return o
def rrect(w,h,r,n=8):return [(sx*(w/2-r)+r*math.cos(a),sy*(h/2-r)+r*math.sin(a)) for (sx,sy,a0) in((1,1,0),(-1,1,pi/2),(-1,-1,pi),(1,-1,1.5*pi)) for a in np.linspace(a0,a0+pi/2,n)]
def circle(r,n=64,c=(0,0)):return [(c[0]+r*math.cos(a),c[1]+r*math.sin(a)) for a in np.arange(n)/n*2*pi]
def star(R,r,n=5,soft=.12,a0=pi/2):
    """rounded star outline"""
    P=np.array([((R if i%2==0 else r)*math.cos(a0+i*pi/n),(R if i%2==0 else r)*math.sin(a0+i*pi/n)) for i in range(2*n)]);o=[]
    for i in range(2*n):
        a,b,c=P[i-1],P[i],P[(i+1)%(2*n)];d=min(soft*R,.45*np.linalg.norm(a-b));u=b+(a-b)/np.linalg.norm(a-b)*d;v=b+(c-b)/np.linalg.norm(c-b)*d
        o+=[tuple(u*(1-t)**2+2*b*t*(1-t)+v*t*t) for t in np.linspace(0,1,8)]
    return o
def puff(outline,h,m,back=.6,rings=14,p=2.4,**k):
    """pillow with this outline (must be visible from its middle): star, heart, cloud, leaf; faces the front"""
    P=np.array(outline,float);c=P.mean(0);n=len(P);v=[(c[0],-h/2,c[1])];s=np.sin(np.linspace(0,pi/2,rings+1)[1:])
    for sg in(1,back):
        for q in(s if sg==1 else s[:-1][::-1]):v+=[(c[0]+(x-c[0])*q,(-1 if sg==1 else 1)*h/2*sg*(1-q**p)**(1/p),c[1]+(z-c[1])*q) for x,z in P]
    v.append((c[0],h/2*back,c[1]));t=(len(v)-2)//n;f=[(0,1+(j+1)%n,1+j) for j in range(n)]+[(1+i*n+j,1+i*n+(j+1)%n,1+(i+1)*n+(j+1)%n,1+(i+1)*n+j) for i in range(t-1) for j in range(n)]+[(len(v)-1,1+(t-1)*n+j,1+(t-1)*n+(j+1)%n) for j in range(n)]
    return mesh(v,f,m,**k)
def crescent(R,k=.82,off=.36,n=48):
    """moon outline open to the upper right"""
    r=R*k;d=R*off;x=(R*R-r*r+d*d)/(2*d);y=math.sqrt(max(R*R-x*x,0));a=math.atan2(y,x);b=math.atan2(y,x-d);o=[(R*math.cos(t),R*math.sin(t)) for t in np.linspace(a,2*pi-a,n)]+[(d+r*math.cos(t),r*math.sin(t)) for t in np.linspace(2*pi-b,b,n)];c,s=math.cos(.6),math.sin(.6);return [(p*c-q*s,p*s+q*c) for p,q in o]
def text(t,size,h,m,bev=.02,font=FONT,**k):
    """raised letters, centred, facing the front"""
    c=bpy.data.curves.new('x','FONT');c.body=t;c.font=bpy.data.fonts.load(font);c.size=size;c.align_x='CENTER';c.align_y='CENTER';c.extrude=h/2;c.bevel_depth=bev;c.bevel_resolution=3;o=link(bpy.data.objects.new('x',c));r=k.pop('rot',(0,0,0));o=fin(o,m,**k);o.rotation_euler=(Matrix.Rotation(r[2],3,'Z')@Matrix.Rotation(r[1],3,'Y')@Matrix.Rotation(r[0]+pi/2,3,'X')).to_euler();return o
def sheet(fn,nu,nv,m,thick=0,**k):
    """surface: fn(u,v)->(x,y,z), u and v run 0..1"""
    v=[fn(i/nu,j/nv) for i in range(nu+1) for j in range(nv+1)];f=[(i*(nv+1)+j,(i+1)*(nv+1)+j,(i+1)*(nv+1)+j+1,i*(nv+1)+j+1) for i in range(nu) for j in range(nv)];o=mesh(v,f,m,**{**dict(bev=0),**k})
    if thick:s=o.modifiers.new('so','SOLIDIFY');s.thickness=thick;s.offset=0
    return o
def drop(items,parent):
    for o in items:o.parent=parent
    return parent

# ---------- things many pictures share
def lantern(g=None,frame=None,h=1.9,lit=True):
    """small mosque lantern, foot on z=0"""
    g=g or group();f=frame or gold('F2B548');k=h/1.9;n=6
    for z,r,t in((0,.52,.12),(.12,.44,.08),(1.14,.44,.08),(1.22,.54,.1)):cyl((0,0,z),r,t,f,seg=n,bev=.02,parent=g,smooth=False)
    cyl((0,0,.18),.36,.98,M('pane','FFE2A0',glass=.55,rough=.25,emit=.55 if lit else 0),seg=n,bev=.01,parent=g,smooth=False)
    for i in range(n):a=i*2*pi/n;tube([(.41*math.cos(a),.41*math.sin(a),.16),(.41*math.cos(a),.41*math.sin(a),1.18)],.045,f,n=0,parent=g)
    lathe([(.5,1.3),(.42,1.42),(.3,1.56),(.13,1.66),(.09,1.74),(0,1.76)],f,smooth_line=6,parent=g)
    tube([(.13*math.cos(a),0,1.88+.13*math.sin(a)) for a in np.linspace(0,2*pi,17)[:-1]],.035,f,cyclic=True,n=3,parent=g);g.scale=[s*k for s in g.scale];return g
def book_open(cover,w=1.5,d=2.0,parent=None,lines=True,ribbon=None,page=None):
    """open book lying on z=0, spine along y"""
    g=group(parent=parent);pg=page or paper()
    H=lambda x:.10+.30*np.sin(np.clip(abs(x)/w,0,1)**.55*pi*.93)**1. if abs(x)>1e-6 else .10
    for s in(-1,1):
        box((s*w*.53,0,.03),(w*1.09,d*1.08,.07),cover,bev=.03,parent=g)
        for i in range(3):
            o=1-.03*(2-i);sheet(lambda u,v,i=i,o=o,s=s:(s*w*u*o,(v-.5)*d*(1-.012*(2-i)),.07+(H(u*w)-.03)*(i+1)/3),40,2,pg,thick=.0,parent=g)
        sheet(lambda u,v,s=s:(s*w*u,-d/2,.07+(H(u*w)-.03)*v),40,8,M('edge','EFE3C8',tx='bamboo_veneer',scale=2,mix=.8,bump=.3,rough=.9),parent=g);sheet(lambda u,v,s=s:(s*w*u,d/2,.07+(H(u*w)-.03)*v),40,8,pg,parent=g);sheet(lambda u,v,s=s:(s*w,(u-.5)*d,.07+(H(w)-.03)*v),2,8,pg,parent=g)
        if lines:
            ink=M('ink','B9A98C',rough=.8)
            for r in range(6):
                y=d*(.34-.125*r);e=.86 if r%3!=2 else .6;tube([(s*w*u,y,H(u*w)+.045) for u in np.linspace(.16,e,12)] if s>0 else [(s*w*u,y,H(u*w)+.045) for u in np.linspace(1.02-e,.86,12)],.017,ink,n=2,parent=g)
    if ribbon:tube([(0,d*.45,.16),(.06,0,.19),(.02,-d*.5,.17),(.10,-d*.62,.05)],.05,ribbon,parent=g,sc=(1,1,1))
    return g
def rehal(m,parent=None,w=1.35,d=1.5):
    """folding stand for a Qur'an; the book rests on top"""
    g=group(parent=parent)
    for s in(-1,1):
        q=group(parent=g,loc=(0,0,.95),rot=(0,s*.72,0));box((0,0,-.12),(.11,d,2.5),m,bev=.05,parent=q)
    return g
