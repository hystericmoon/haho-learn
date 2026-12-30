"""Haho in 3D. Same shapes and colours as HahoKidFigure.kt: flat units / 100, feet at z=0, front is -y.
Hard rule: fully blank face (no eyes, nose, mouth, brows, glasses), round hands without fingers."""
import bpy,math,os,numpy as np
from mathutils import Vector,Matrix
H=os.path.dirname(os.path.abspath(__file__))+'/';T=H+'tex/';KT=H+'ktex/'
def lin(h):
    h=h.lstrip('#');v=[int(h[i:i+2],16)/255 for i in(0,2,4)];return tuple(x/12.92 if x<.04045 else((x+.055)/1.055)**2.4 for x in v)
CL=dict(sekolah='EF5A48 FFF1DC FBF6EA D8433A FBE0CF FF6B5A B63A38 3F86D2 2F6BB0 8A5230',langit='3F8AD6 D9EEFB A9D8F5 2F74B5 E3F3FC 4FA9F0 2E5B8E FFC83D E3A51F 8E4632',taman='469C69 DDF2D8 A9D9A6 33795A E1F3DB 49B98A 8A5F48 FFC83D E3A51F 33473F',lebaran='EBDDBF 9C7BF2 FBF4E6 7A5CD0 EBE1FB 9C7BF2 4C4088 3DB8A8 2A958A 2D2A4A',batik='FFFDF6 E6D6B6 F6E1B9 9A5A30 FBEBCB C9793A 4A4658 D67D45 B5622F 5E3A26',karang='D4533B FFE3D6 FF9F86 C24E3E FFE0D4 2FBFAE 2F5288 8F73E6 7155C6 26355A')
KEYS='scarf scarf2 koko trim placket button trousers strap bag shoe'.split()
SC=dict(merah='EF5A48 FFF1DC',krem='EBDDBF 9C7BF2',biru='3F8AD6 D9EEFB',hijau='469C69 DDF2D8',putih='FFFDF6 E6D6B6',koral='D4533B FFE3D6')
def img(p,data=True):
    i=bpy.data.images.load(p,check_existing=True)
    if data:i.colorspace_settings.name='Non-Color'
    return i
def fab(name,col,h=None,tile=(1,1),hs=.5,hd=.02,weave=0,ws=3.,wb=.5,mask=None,col2=None,pic=None,rough=.8,sheen=.35,sss=0,clay=0,spec=.3,ao=.35,glow=0,attr=None):
    """cloth or clay: colour, optional tiling height map, optional woven linen on top, soft dents"""
    m=bpy.data.materials.new(name);m.use_nodes=True;N,L=m.node_tree.nodes,m.node_tree.links;b=N['Principled BSDF'];b.inputs['Roughness'].default_value=rough;b.inputs['Specular IOR Level'].default_value=spec
    if sheen:b.inputs['Sheen Weight'].default_value=sheen;b.inputs['Sheen Roughness'].default_value=.45;b.inputs['Sheen Tint'].default_value=(*[min(1,c*.6+.4) for c in lin(col)],1)
    if sss:b.inputs['Subsurface Weight'].default_value=sss;b.inputs['Subsurface Radius'].default_value=(1,.45,.25);b.inputs['Subsurface Scale'].default_value=.09
    uv=N.new('ShaderNodeUVMap');nrm=None
    def tex(p,sc,data=True):
        mp=N.new('ShaderNodeMapping');mp.inputs['Scale'].default_value=(sc[0],sc[1],1);L.new(uv.outputs[0],mp.inputs[0]);i=N.new('ShaderNodeTexImage');i.image=img(p,data);L.new(mp.outputs[0],i.inputs[0]);return i.outputs[0]
    def mul(c,f):
        x=N.new('ShaderNodeVectorMath');x.operation='SCALE';L.new(c,x.inputs[0]);L.new(f,x.inputs['Scale']);return x.outputs[0]
    def rng(s,a,b_,c,d):
        r=N.new('ShaderNodeMapRange');r.inputs[1].default_value=a;r.inputs[2].default_value=b_;r.inputs[3].default_value=c;r.inputs[4].default_value=d;L.new(s,r.inputs[0]);return r.outputs[0]
    if pic:
        c=N.new('ShaderNodeTexImage');c.image=bpy.data.images.load(pic);mp=N.new('ShaderNodeMapping');mp.inputs['Scale'].default_value=(tile[0],tile[1],1);L.new(uv.outputs[0],mp.inputs[0]);L.new(mp.outputs[0],c.inputs[0]);colr=c.outputs[0]
    else:
        c=N.new('ShaderNodeRGB');c.outputs[0].default_value=(*lin(col),1);colr=c.outputs[0]
    if mask:
        mx=N.new('ShaderNodeMix');mx.data_type='RGBA';L.new(tex(mask,tile),mx.inputs[0]);L.new(colr,mx.inputs[6]);mx.inputs[7].default_value=(*lin(col2),1);colr=mx.outputs[2]
    if attr: # second colour where the mesh says so: attribute 'm' = 1 + signed distance to the edge
        at=N.new('ShaderNodeAttribute');at.attribute_name='m';rg=N.new('ShaderNodeMapRange');rg.name='MASK';rg.inputs[1].default_value=1-.006;rg.inputs[2].default_value=1+.006;L.new(at.outputs['Fac'],rg.inputs[0]);mx=N.new('ShaderNodeMix');mx.data_type='RGBA';L.new(rg.outputs[0],mx.inputs[0]);L.new(colr,mx.inputs[6]);mx.inputs[7].default_value=(*lin(attr),1);colr=mx.outputs[2]
    tc=N.new('ShaderNodeTexCoord');nz=N.new('ShaderNodeTexNoise');nz.inputs['Scale'].default_value=2.2;nz.inputs['Detail'].default_value=3;L.new(tc.outputs['Object'],nz.inputs[0]);bp=N.new('ShaderNodeBump');bp.inputs['Strength'].default_value=.35;bp.inputs['Distance'].default_value=.10 if clay else .13;L.new(nz.outputs[0],bp.inputs['Height']);nrm=bp.outputs[0]
    if clay:
        for sc,ds in((9,.018*clay),(55,.004*clay)):
            n2=N.new('ShaderNodeTexNoise');n2.inputs['Scale'].default_value=sc;n2.inputs['Detail'].default_value=4;L.new(tc.outputs['Object'],n2.inputs[0]);b2=N.new('ShaderNodeBump');b2.inputs['Strength'].default_value=.6;b2.inputs['Distance'].default_value=ds;L.new(n2.outputs[0],b2.inputs['Height']);L.new(nrm,b2.inputs['Normal']);nrm=b2.outputs[0]
    if h:
        o=tex(h,tile);b2=N.new('ShaderNodeBump');b2.inputs['Strength'].default_value=hs;b2.inputs['Distance'].default_value=hd;L.new(o,b2.inputs['Height']);L.new(nrm,b2.inputs['Normal']);nrm=b2.outputs[0];colr=mul(colr,rng(o,0,.8,1-ao,1.04))
    if weave:
        d=tex(T+'rough_linen_diff.jpg',(ws,ws));bw=N.new('ShaderNodeRGBToBW');L.new(d,bw.inputs[0]);colr=mul(colr,rng(bw.outputs[0],0.2789,0.3986,1-weave,1));hh=tex(T+'rough_linen_disp.jpg',(ws,ws));b2=N.new('ShaderNodeBump');b2.inputs['Strength'].default_value=wb;b2.inputs['Distance'].default_value=.03;L.new(hh,b2.inputs['Height']);L.new(nrm,b2.inputs['Normal']);nrm=b2.outputs[0]
    if glow:L.new(colr,b.inputs['Emission Color']);b.inputs['Emission Strength'].default_value=glow
    L.new(colr,b.inputs['Base Color']);L.new(nrm,b.inputs['Normal']);return m
def link(o):bpy.context.scene.collection.objects.link(o);return o
def empty(name,parent,loc=(0,0,0),rot=(0,0,0)):
    o=link(bpy.data.objects.new(name,None));o.parent=parent;o.location=loc;o.rotation_euler=rot;return o
def grid(name,P,UV,m,parent,solid=0,bevel=0,off=-1,sub=0,attr=None):
    n,k=P.shape[:2];I=np.arange(n*k).reshape(n,k);f=np.stack([I[:-1,:-1],I[:-1,1:],I[1:,1:],I[1:,:-1]],-1).reshape(-1,4);me=bpy.data.meshes.new(name);me.from_pydata(P.reshape(-1,3).tolist(),[],f.tolist());u=me.uv_layers.new(name='UVMap');li=np.zeros(len(me.loops),int);me.loops.foreach_get('vertex_index',li);u.data.foreach_set('uv',np.asarray(UV).reshape(-1,2)[li].astype(np.float32).ravel());me.polygons.foreach_set('use_smooth',[True]*len(me.polygons));o=link(bpy.data.objects.new(name,me));o.parent=parent;me.materials.append(m)
    if attr is not None:me.attributes.new('m','FLOAT','POINT').data.foreach_set('value',(1+np.asarray(attr,np.float32)).ravel())
    w=o.modifiers.new('w','WELD');w.merge_threshold=1e-5
    if solid:s=o.modifiers.new('s','SOLIDIFY');s.thickness=solid;s.offset=off;s.use_even_offset=False
    if bevel:b=o.modifiers.new('b','BEVEL');b.width=bevel;b.segments=3;b.limit_method='ANGLE';b.angle_limit=.9
    if sub:q=o.modifiers.new('q','SUBSURF');q.levels=q.render_levels=sub
    return o
def sp(a,e):return np.sign(a)*np.abs(a)**e
def loft(name,z,a,b,m,parent,n=2.6,cx=0,cy=0,seg=160,cap=True,warp=None):
    """stack of superellipse rings; UV in units, u=0 at the front"""
    z,a,b,n,cx,cy=[np.broadcast_to(np.asarray(q,float),np.shape(z)).copy() for q in(z,a,b,n,cx,cy)]
    t=np.linspace(-np.pi,np.pi,seg+1);P=np.stack([cx[:,None]+a[:,None]*sp(np.sin(t)[None],2/n[:,None]),cy[:,None]-b[:,None]*sp(np.cos(t)[None],2/n[:,None]),np.repeat(z[:,None],seg+1,1)],-1)
    if warp:P=warp(P,t)
    mid=len(z)//2;per=np.concatenate([[0],np.cumsum(np.linalg.norm(np.diff(P[mid],axis=0),axis=1))]);per-=per[seg//2];mer=np.concatenate([[0],np.cumsum(np.hypot(np.diff(z),np.diff(b)))]);UV=np.stack(np.broadcast_arrays(per[None],mer[:,None]),-1)
    if cap:
        P=np.concatenate([np.repeat(P[:1].mean(1,keepdims=True),seg+1,1),P,np.repeat(P[-1:].mean(1,keepdims=True),seg+1,1)]);UV=np.concatenate([UV[:1],UV,UV[-1:]])
    return grid(name,P,UV,m,parent)
def pill(name,z0,z1,a,b,m,parent,r=.2,n=2.6,seg=120,rows=60,**k):
    """rounded block"""
    th=np.linspace(0,np.pi/2,rows//3);zz=np.concatenate([z0+r-r*np.cos(th),np.linspace(z0+r,z1-r,rows//3+2)[1:-1],z1-r+r*np.sin(th)]);s=np.concatenate([r-r*np.sin(th),np.zeros(rows//3),r-r*np.cos(th)]);a=np.broadcast_to(np.asarray(a(zz) if callable(a) else a),zz.shape);b=np.broadcast_to(np.asarray(b(zz) if callable(b) else b),zz.shape);return loft(name,zz,np.maximum(a-s,.004),np.maximum(b-s,.004),m,parent,n,seg=seg,**k)
def tube(name,p,ra,m,parent,rb=None,seg=48,cap=False,ref=(0,1,0),uvr=1):
    """tube along p; ra, rb = half width across and towards ref"""
    p=np.asarray(p,float);n=len(p);ra=np.broadcast_to(np.asarray(ra,float),(n,));rb=ra if rb is None else np.broadcast_to(np.asarray(rb,float),(n,));t=np.gradient(p,axis=0);t/=np.linalg.norm(t,axis=1)[:,None]+1e-9;v=np.array(ref,float)[None]-t*(t@np.array(ref,float))[:,None];v/=np.linalg.norm(v,axis=1)[:,None]+1e-9;u=np.cross(t,v);an=np.linspace(0,2*np.pi,seg+1);P=p[:,None]+ra[:,None,None]*np.cos(an)[None,:,None]*u[:,None]+rb[:,None,None]*np.sin(an)[None,:,None]*v[:,None];L=np.concatenate([[0],np.cumsum(np.linalg.norm(np.diff(p,axis=0),axis=1))]);UV=np.stack(np.broadcast_arrays(an[None]*ra.mean()*uvr,L[:,None]),-1)
    if cap:
        th=np.linspace(np.pi/2,0,9)[:-1]
        def dome(i,s):
            return np.stack([p[i]+s*t[i]*rb[i]*np.sin(q)+np.cos(q)*(ra[i]*np.cos(an)[:,None]*u[i]+rb[i]*np.sin(an)[:,None]*v[i]) for q in th])
        A,B=dome(0,-1),dome(-1,1)[::-1];P=np.concatenate([A,P,B]);UV=np.concatenate([np.repeat(UV[:1],8,0),UV,np.repeat(UV[-1:],8,0)])
    return grid(name,P,UV,m,parent)
def ball(name,c,r,m,parent):
    th=np.linspace(0,np.pi,49)[:,None];t=np.linspace(-np.pi,np.pi,81)[None];r=np.broadcast_to(np.asarray(r,float),(3,));P=np.stack(np.broadcast_arrays(c[0]+r[0]*np.sin(th)*np.sin(t),c[1]-r[1]*np.sin(th)*np.cos(t),c[2]+r[2]*np.cos(th)),-1);return grid(name,P,np.stack(np.broadcast_arrays(t*r[0],-th*r[2]),-1),m,parent)
def bez(a,b,c,n=40):
    t=np.linspace(0,1,n)[:,None];a,b,c=[np.array(q,float) for q in(a,b,c)];return a*(1-t)**2+2*b*t*(1-t)+c*t*t
# body surface
BN=2.7
def BA(z):return np.interp(z,[.5,.66,1.0,1.3,1.68,1.8],[.745,.74,.715,.675,.60,.56])
def BB(z):return np.interp(z,[.5,.66,1.0,1.3,1.68,1.8],[.60,.60,.585,.55,.48,.45])
def bsurf(ph,z,o=0):
    return np.stack(np.broadcast_arrays((BA(z)+o)*sp(np.sin(ph),2/BN),-(BB(z)+o)*sp(np.cos(ph),2/BN),z),-1)
def phx(x,z):return np.arcsin(np.clip(np.abs(x)/BA(z),0,1)**(BN/2))*np.sign(x)
HEAD=.84 # head, scarf and peci against the flat drawing, measured from the neck
POSES={
 'berdiri':{},'angkat':dict(L='up'),
 'syukur':dict(L='up',scarf=5),
 'jalan':dict(L=(-.74,1.10,-.90,.86,-.42,.40),R=(.80,1.20,.92,1.16,-.30,-.62),legs='march',yaw=24,lean=2),
 'senang':dict(L=(-1.14,1.38,-1.28,1.90),R=(1.14,1.38,1.28,1.90),legs='jump',dz=.26,tilt=-4,peciY=-8,peciT=-6,scarf=12),
 'sedih':dict(L=(-.72,1.18,-.70,.76,-.1,-.25),R=(.72,1.18,.70,.76,-.1,-.25),legs='in',tilt=7,drop=8,nod=9,peciY=4,peciT=3),
 'marah':dict(L=(-1.24,1.30,-.86,.92,-.1,-.42),R=(1.24,1.30,.86,.92,-.1,-.42),drop=5,nod=5,peciY=8),
 'kaget':dict(L=(-.84,1.22,-1.06,1.40,-.2,-.35),R=(.84,1.22,1.06,1.40,-.2,-.35),drop=-4,peciY=-34,peciT=8,nod=-3),
 'pikir':dict(R=(1.22,1.00,.62,1.62,-.95,-1.16),tilt=-6,peciT=5)}
def build(outfit='sekolah',scarfc='cocok',pattern='tegak',item='pensil_merah',pose='angkat',yaw=0,signs=None,head=HEAD):
    """returns the root empty, feet at the origin"""
    c=dict(zip(KEYS,CL[outfit].split()));q=POSES[pose]
    if scarfc!='cocok':c['scarf'],c['scarf2']=SC[scarfc].split()
    root=empty('haho',None);fig=empty('fig',root,(0,0,q.get('dz',0)),(0,0,math.radians(q.get('yaw',0)+yaw)))
    lean=empty('lean',fig,(0,0,.6),(0,math.radians(q.get('lean',0)),0));up=empty('up',lean,(0,0,-.6))
    W=dict(weave=.13,ws=1.1,wb=.8,glow=.16)
    if outfit=='batik':koko=fab('koko','F6E1B9',pic=KT+'batik.png',tile=(1/.26,1/.26),**W)
    else:koko=fab('koko',c['koko'],**W)
    trim=fab('trim',c['trim'],weave=.18,ws=2.5,wb=.4);plk=fab('placket',c['placket'],**W);btn=fab('button',c['button'],rough=.28,sheen=0,spec=.5);tro=fab('trousers',c['trousers'],weave=.32,ws=1.9,wb=.6);strp=fab('strap',c['strap'],weave=.35,ws=3,wb=.8,rough=.7);bag=fab('bag',c['bag'],weave=.35,ws=2.2,wb=.8,rough=.7);shoe=fab('shoe',c['shoe'],clay=1,rough=.5,sheen=.1,spec=.45);sole=fab('sole','F0AE4A',clay=.8,rough=.6,sheen=0)
    skin=fab('skin','F2B88A',clay=1,rough=.52,sheen=.12,sss=.22,spec=.35);hair=fab('hair','2B2433',clay=1.6,rough=.5,sheen=.2,spec=.4)
    KN=dict(h=KT+'knit_h.png',hs=.7,hd=.014,ao=.26,rough=.92,sheen=.55)
    if pattern=='rajut':KN.update(hs=1,hd=.05,ao=.5)
    two=pattern in('datar','wajik','zigzag');TL=(1.5,1.9) if pattern=='rajut' else(4.6,4.6)
    scf=fab('scarf',c['scarf'],tile=TL,attr=c['scarf2'] if two else None,**KN)
    def wajik(u,s,su,sv):
        # staggered diamonds; u runs around, s runs across
        row=np.round(s/sv);du=np.abs((u/su+.5*(row%2)+.5)%1-.5)*su;dv=np.abs(s-row*sv);return .055-(du*.055/.066+dv*.055/.074)
    # legs
    def foot(par):
        loft('shoe',.05+np.array([0,.06,.12,.17,.215,.245,.262,.268]),np.array([.285,.29,.285,.268,.235,.18,.10,.01]),np.array([.40,.405,.395,.36,.31,.235,.13,.01]),shoe,par,2.5,cy=np.array([-.09,-.09,-.085,-.06,-.02,.02,.05,.06]));pill('sole',0,.105,.312,.43,sole,par,r=.04,n=2.6,cy=-.09)
        tube('welt',[(.298*sp(np.sin(a),.77),-.09-.413*sp(np.cos(a),.77),.118) for a in np.linspace(-np.pi,np.pi,121)],.012,fab('welt','FFF1DC',sheen=0),par,seg=10,ref=(0,0,1))
    def trouser(par,p,r=.225):
        p=np.asarray(p,float);n=len(p);s=np.linspace(0,1,n);rr=r*(1+.025*np.sin(s*13)*s+.03*np.exp(-((s-1)/.12)**2));tube('leg',p,rr,tro,par,seg=64);e=p[-1];d=p[-1]-p[-3];d/=np.linalg.norm(d);tube('fold',[e-d*.10,e-d*.09,e-d*.02,e],[r*1.02,r*1.10,r*1.10,r*1.02],tro,par,seg=64)
    lg=q.get('legs','stand')
    if lg in('stand','in','jump'):
        for s in(-1,1):
            x,an={'stand':(.29,0),'jump':(.30,-24),'in':(.26,5)}[lg];g=empty('leg',fig,(s*x,0,.70),(math.radians({'jump':-10}.get(lg,0)),math.radians(s*an),math.radians({'stand':s*7,'in':-s*10,'jump':s*8}[lg])));g2=empty('l2',g,(0,0,-.70));trouser(g2,[(0,0,z) for z in np.linspace(.84,.27,20)]);foot(g2)
    else:
        for s,kn,an_,rx in((-1,(-.24,.02,.42),(-.24,.50,.40),58),(1,(.24,-.46,.62),(.24,-.62,.30),-14)):
            trouser(fig,bez((s*.24,0,.80),kn,an_,24),.215);g=empty('foot',fig,(an_[0],an_[1],an_[2]),(math.radians(rx),0,0));foot(empty('f2',g,(0,0,-.27)))
    # bag
    if 1:
        o=pill('bag',.62,1.66,.92,.36,bag,up,r=.22,n=3.6,cy=.72);pill('flap',1.02,1.71,.945,.385,bag,up,r=.24,n=3.6,cy=.72);tube('handle',bez((-.2,.62,1.66),(0,.62,2.02),(.2,.62,1.66)),.045,strp,up,seg=20)
    # koko
    def wr(P,t):
        z=P[...,2];k=np.clip((z-.5)/.25,0,1);w=.012*np.sin(9*t[None]+2.2*np.sin(3*z)+.7)*np.clip((1.25-z)/.5,0,1)+.010*np.sin(5*t[None]*1.3+z*11)*np.clip((z-.8)/.4,0,1);r=np.stack([np.sin(t),-np.cos(t)],-1)[None];P[...,:2]+=w[...,None]*r;return P
    z=np.concatenate([[.54,.545,.56],np.linspace(.58,1.60,44),[1.65,1.70,1.74,1.765]]);f=np.concatenate([[.93,.975,.995],np.ones(44),[.97,.88,.70,.4]]);loft('koko',z,BA(z)*f,BB(z)*f,koko,up,BN,warp=wr)
    ph=np.linspace(-np.pi,np.pi,161);tube('hem',bsurf(ph,np.full(161,.655),.008),.045,trim,up,rb=.022,seg=20,ref=(0,0,1)) if 0 else grid('hem',np.stack([bsurf(ph,np.full(161,zz),oo) for zz,oo in((.605,.004),(.612,.026),(.66,.032),(.70,.026),(.707,.004))]),np.stack([np.stack([ph*.7,np.full(161,zz)],-1) for zz in(.605,.612,.66,.70,.707)]),trim,up,sub=1)
    def patch(x0,x1,z0,z1,o,m,n=30,solid=.03,**k):
        zz=np.linspace(z0,z1,n);xx=np.linspace(x0,x1,16);P=np.stack([bsurf(phx(xx,a),np.full(16,a),o) for a in zz]);return grid('patch',P,np.stack(np.meshgrid(xx,zz),-1),m,up,solid=solid,bevel=.012,off=-1,**k)
    patch(-.155,.155,.855,1.72,.032,plk);pp=[(-.155,a) for a in np.linspace(1.70,.855,26)]+[(a,.855) for a in np.linspace(-.145,.145,10)]+[(.155,a) for a in np.linspace(.855,1.70,26)];tube('piping',[bsurf(phx(np.array([x]),a),np.array([a]),.034)[0] for x,a in pp],.022,trim,up,seg=14)
    for a in(1.32,1.08):
        p=bsurf(np.zeros(1),np.array([a]),.045)[0];ball('btn',p,(.062,.030,.062),btn,up);tube('btnrim',[(p[0]+.045*np.cos(k),p[1]-.018,a+.045*np.sin(k)) for k in np.linspace(0,6.283,33)],.012,btn,up,seg=10)
    # straps: a webbing band that follows the body, over the shoulder
    for s in(-1,1):
        zs=np.concatenate([np.linspace(.74,1.62,30)]);xc=s*np.interp(zs,[.74,1.10,1.62],[.655,.60,.49]);P=[]
        for zz,x in zip(zs,xc):P.append(bsurf(phx(np.linspace(x-.075,x+.075,10),zz),np.full(10,zz),.035))
        P=np.array(P);top=P[-1];
        for a in np.linspace(0,1,10)[1:]:P=np.concatenate([P,(top*(1-a)+np.stack([top[:,0]*.95,np.full(10,.40),np.full(10,1.72)],-1)*a+np.array([0,0,.10*math.sin(math.pi*a)]))[None]])
        v=np.concatenate([[0],np.cumsum(np.linalg.norm(np.diff(P[:,5],axis=0),axis=1))]);o=grid('strap',P,np.stack(np.broadcast_arrays(np.linspace(0,.15,10)[None],v[:,None]),-1),strp,up,solid=.03,bevel=.01)
    # arms
    def arm(s,a):
        hold=a=='up'
        if hold:a=(-1.20,1.34,-1.37,1.90,-.05,-.22)
        if a is None:a=(s*.78,1.22,s*.84,.88,-.02,-.12)
        ex,ez,hx,hz=a[:4];ey,hy=(a[4:]+(-.05,-.12)[len(a)-4:]) if len(a)>4 else(-.05,-.12)
        p=bez((s*.44,0,1.42),(ex,ey,ez),(hx,hy,hz),50);t=np.linspace(0,1,50);r=.205-.012*t+.007*np.sin(t*22)*np.exp(-((t-.55)/.25)**2);tube('sleeve',p,r,koko,up,seg=72,cap=False,ref=(0,1,.2));ball('sh',p[0],(.21,.21,.21),koko,up)
        d=p[-1]-p[-4];d/=np.linalg.norm(d);e=p[-1];tube('cuff',[e-d*.06,e-d*.055,e-d*.0,e+d*.045,e+d*.05,e+d*.02],[.18,.215,.222,.215,.185,.10],trim,up,seg=64,ref=(0,1,.2))
        hc=e+(np.array([0,0,1.])*.55+d*.45 if hold else d)*(.20 if hold else .17);ball('hand',hc,(.195,.19,.195) if hold else(.178,.172,.178),skin,up)
        if not hold:return
        if item=='bendera':
            g=empty('it',up,tuple(hc),(0,math.radians(-3),0));tube('pole',[(0,0,-.1),(0,0,.86)],.036,fab('pole','8A5F48',clay=1),g,seg=20,cap=True);A=np.linspace(0,1,40)[None];B=np.linspace(0,1,24)[:,None];P=np.zeros((24,40,3));P[...,0]=-.03-A*(.42+.16*np.abs(2*B-1));P[...,2]=.86-.36*B;P[...,1]=.05*np.sin(A*6)*A;grid('flag',P,np.stack(np.broadcast_arrays(A*.5,B*.36),-1),fab('flag','2FBFAE',**W),g,solid=.014);return
        ma,dk,bd={'pensil_toska':('13A08E','0C7A6C','FFFFFF'),'pensil_biru':('2070DC','164F9E','FFFFFF'),'pensil_putih':('FFFFFF','DCE3EE','E2352B')}.get(item,('E2352B','B3241F','FFFFFF'))
        g=empty('it',up,tuple(hc),(math.radians(4),math.radians(-4),math.radians(12)));pm=fab('pm',ma,rough=.32,sheen=0,spec=.5,clay=.3);wd=fab('wd','F3CE97',clay=.8,rough=.75,sheen=0);ld=fab('ld','2B2433',rough=.45,sheen=0)
        def hexa(z,r,m,sg=6):
            an=np.linspace(0,2*np.pi,sg+1);P=np.array([[(rr*np.cos(k),rr*np.sin(k),zz) for k in an] for zz,rr in zip(z,r)]);o=grid('hex',P,np.zeros(P.shape[:2]+(2,)),m,g,bevel=.014 if sg==6 else 0);return o
        hexa([-.26,-.26,.70,.70],[.0,.125,.125,.09],pm);hexa([.20,.20,.28,.28],[.10,.136,.136,.10],fab('bd',bd,rough=.4,sheen=0),48)
        # the sharpened cone cuts the six sides into scallops
        an=np.linspace(0,2*np.pi,97);hx_=.125*np.cos(np.pi/6)/np.cos((an+np.pi/6)%(np.pi/3)-np.pi/6);hx_=.125*np.cos(np.pi/6)/np.cos(an%(np.pi/3)-np.pi/6);P=[];k=.34/.125
        for f in np.linspace(0,1,24):P.append(np.stack([hx_*(1-f)*np.cos(an),hx_*(1-f)*np.sin(an),.70+f*.34+(.125-hx_)*k*(1-f)],-1))
        P=np.array(P);P[:,:,:2]*=1.002;grid('cone',P,np.zeros(P.shape[:2]+(2,)),wd,g);z=np.linspace(.94,1.03,8);tube('lead',[(0,0,a) for a in z],np.linspace(.0385,.012,8)+.004,ld,g,seg=30,cap=True)
    arm(-1,q.get('L'));arm(1,q.get('R'))
    # head group
    hg=empty('head',up,(0,0,1.90-q.get('drop',0)/100),(math.radians(q.get('nod',0)),math.radians(q.get('tilt',0)),0));hg.scale=(head,)*3;hd=empty('hd',hg,(0,0,-1.90))
    th=np.linspace(0,np.pi,50)
    def sball(nm,cz,rz,a,b,m,ez,n,cy=0):
        z=cz-rz*sp(np.cos(th),ez);s=np.maximum(np.sin(th),1e-3)**ez;return loft(nm,z,a*s,b*s,m,hd,n,cy=cy)
    sball('face',2.62,.80,.875,.86,skin,.55,2.9,cy=-.02);sball('hair',2.68,.80,.985,.86,hair,.55,2.9,cy=.09)
    for s in(-1,1):
        ball('ear',(s*1.02,.0,2.62),(.155,.115,.18),skin,hd)
    # scarf: two fat rolls and one hanging end
    lf=q.get('scarf',0)/100
    def roll(nm,z0,a,b,r,rz,tilt,nr,ph0):
        t=np.linspace(-np.pi,np.pi,721);k=np.linspace(0,2*np.pi,61);n=2.5;cx,cy=(a-r)*sp(np.sin(t),2/n),-(b-r)*sp(np.cos(t),2/n)
        al=np.concatenate([[0],np.cumsum(np.hypot(np.diff(cx),np.diff(cy)))]);rib=np.abs(np.cos(al/al[-1]*np.pi*nr+ph0))**.55 if pattern=='tegak' else np.ones_like(t);g=1+.26*(rib-1);lump=1+.03*np.sin(3*t+ph0)+.02*np.sin(7*t)
        dn=np.stack([np.sin(t),-np.cos(t)],-1);P=np.zeros((721,61,3));R=r*g*lump;sag=.03*np.cos(t);ck,sk=sp(np.cos(k),.85),sp(np.sin(k),.85);P[...,0]=cx[:,None]+dn[:,0:1]*R[:,None]*ck[None];P[...,1]=cy[:,None]+dn[:,1:2]*R[:,None]*ck[None];P[...,2]=z0+lf+tilt*np.sin(t)[:,None]+rz*(g*lump)[:,None]*sk[None]-sag[:,None];per=np.concatenate([[0],np.cumsum(np.hypot(np.diff(cx),np.diff(cy)))]);
        sv=((k+np.pi)%(2*np.pi)-np.pi)[None]*(r+rz)/2;u=per[:,None]-per[360];tot=per[-1];at=None
        if pattern=='datar':at=np.broadcast_to(.036-np.abs(np.abs(sv+.02)-.125),(721,61))
        if pattern=='wajik':at=wajik(u,sv,tot/round(tot/.27),.185)
        if pattern=='zigzag':st=tot/round(tot/.56);lean=1 if nm=='lower' else -1;at=.075-np.abs(((u+lean*.62*sv)/st+.5)%1-.5)*st*.85
        return grid(nm,P,np.stack(np.broadcast_arrays(per[:,None]*1.15,k[None]*(r+rz)/2),-1),scf,hd,attr=at)
    roll('lower',1.86,.97,.93,.27,.235,-.025,34,.3);roll('upper',2.195,1.0,.985,.285,.235,.03,36,1.1)
    # hanging end
    x0,x1=.20,.66;N1,N2=60,81;zz=np.linspace(1.70,.98,N1);xx=np.linspace(x0,x1,N2);yf=np.array([min(-.60-(max(a-1.35,0)/.35)**1.5*.09,float(bsurf(phx(np.array([.43]),min(a,1.7)),np.array([min(a,1.7)]),.10)[0][1])) for a in zz]);u=(xx-x0)/(x1-x0);rb=(np.abs(np.sin(u*np.pi*5))**.55 if pattern=='tegak' else np.full(N2,.9));P=np.zeros((N1,N2,3));P[...,0]=xx[None]+.03*(1.8-zz[:,None])*(u[None]-.5);P[...,1]=yf[:,None]+.09*(np.abs(u-.5)*2)[None]**3-.12*rb[None]+.012*np.sin(zz*9)[:,None];P[...,2]=zz[:,None]+lf*.5;U_,Z_=np.meshgrid(xx-.43,zz);at={'datar':.036-np.abs(np.abs(Z_-1.15)-.075),'zigzag':.06-np.abs(Z_-1.15),'wajik':wajik(U_,Z_-1.34,.23,.185)}.get(pattern);grid('tail',P,np.stack(np.broadcast_arrays(xx[None],zz[:,None]),-1),scf,hd,solid=.05,bevel=.015,off=-1,attr=at)
    for i in range(9):
        fx=x0+(i+.5)*(x1-x0)/9;g=np.linspace(0,1,14);yy=yf[-1]+.09*(abs((i+.5)/9-.5)*2)**3-.05;p=np.stack([fx+.012*np.sin(i*2.1)*g,yy+.02*np.sin(g*3+i),.99+lf*.5-.17*g*(1+.08*math.sin(i*3.3))],-1);tube('fringe',p,np.interp(g,[0,.08,.16,.24,1],[.024,.03,.019,.022,.026]),scf,hd,seg=16,cap=True)
    # peci
    py=q.get('peciY',0);py=py+20 if py>-20 else py;pg=empty('peci',hd,(0,.03,3.0-py/100),(math.radians(-2),math.radians(q.get('peciT',0)),0))
    pe=fab('peci','FFFDF6',h=KT+'peci_h.png',tile=(1/.22,1/.38),hs=1,hd=.045,mask=KT+'peci_m.png',col2='D2C3A6',rough=.9,sheen=.4,ao=.28);pb=fab('pband','FFFDF6',h=KT+'knit_h.png',tile=(4.2,4.2),hs=.6,hd=.014,ao=.22,rough=.9,sheen=.4)
    k=np.linspace(0,np.pi/2,40);z=np.concatenate([np.linspace(-.02,.46,24)[:-1],.46+.40*np.sin(k)**.96]);ab=np.concatenate([np.interp(np.linspace(-.02,.46,24)[:-1],[-.02,.2,.46],[1.045,1.045,1.02]),1.02*np.maximum(np.cos(k),.0005)**.44]);loft('cap',z,ab,ab*.965,pe,pg,2.6,seg=240)
    t=np.linspace(-np.pi,np.pi,241);B=[]
    for zz,o in((-.045,-.02),(-.055,.02),(-.035,.045),(.05,.05),(.10,.045),(.118,.02),(.115,-.02)):B.append(np.stack([(1.045+o)*sp(np.sin(t),2/2.6),-(1.045*.965+o)*sp(np.cos(t),2/2.6),np.full(241,zz)],-1))
    grid('band',np.array(B),np.stack([np.stack([t*1.05,np.full(241,v)],-1) for v in(-.07,-.05,-.03,.05,.1,.12,.14)]),pb,pg,sub=1)
    if signs:sg=empty('signs',root,(0,0,1.9*(1-(head+1)/2)-(.25 if pose=='sedih' else 0)));sg.scale=((head+1)/2,)*3;sign(pose,sg,fab('sign',signs,clay=1,rough=.5,sheen=.1,spec=.45))
    return root

def plate(outline,x,z,m,parent,t=.05,bv=.03):
    """flat shape with soft edges, facing the viewer"""
    cu=bpy.data.curves.new('sign','CURVE');cu.dimensions='2D';cu.fill_mode='BOTH';cu.extrude=t;cu.bevel_depth=bv;cu.bevel_resolution=4;sp_=cu.splines.new('POLY');sp_.points.add(len(outline)-1);sp_.points.foreach_set('co',np.concatenate([np.asarray(outline,np.float32),np.zeros((len(outline),1)),np.ones((len(outline),1))],1).astype(np.float32).ravel());sp_.use_cyclic_u=True
    o=link(bpy.data.objects.new('sign',cu));o.parent=parent;o.location=(x,-.2,z);o.rotation_euler=(math.pi/2,0,0);cu.materials.append(m);dg=bpy.context.evaluated_depsgraph_get();me=bpy.data.meshes.new_from_object(o.evaluated_get(dg));mw=o.location.copy(),o.rotation_euler.copy();bpy.data.objects.remove(o);o=link(bpy.data.objects.new('sign',me));o.parent=parent;o.location,o.rotation_euler=mw;return o
def star(x,z,r,m,parent):
    P=[];i=.2*r;q=[(0,r),(r,0),(0,-r),(-r,0)];c=[(i,i),(i,-i),(-i,-i),(-i,i)]
    for k in range(4):
        a,b,d=np.array(q[k],float),np.array(c[k],float),np.array(q[(k+1)%4],float)
        for t in np.linspace(0,1,24)[:-1]:P.append(a*(1-t)**2+2*b*t*(1-t)+d*t*t)
    plate(P,x,z,m,parent)
def sign(pose,g,m):
    """little clay signs that say how he feels, same places as the flat drawing"""
    S=lambda *p:tube('sign',[(x/100,-.2,-y/100) for x,y in p],.065,m,g,cap=True,seg=28)
    if pose=='syukur':star(1.46,3.30,.26,m,g);star(1.34,3.78,.16,m,g)
    if pose=='senang':star(-1.66,3.36,.22,m,g);star(1.66,3.46,.28,m,g)
    if pose=='sedih':
        obs=[]
        for x,z,r in((-.36,4.80,.20),(-.10,4.98,.27),(.24,4.90,.23),(.42,4.76,.17),(.03,4.76,.20),(-.18,4.74,.18)):bpy.ops.mesh.primitive_uv_sphere_add(radius=r,segments=40,ring_count=24,location=(x,-.2,z));obs.append(bpy.context.object)
        bpy.ops.object.select_all(action='DESELECT');[o.select_set(True) for o in obs];bpy.context.view_layer.objects.active=obs[0];bpy.ops.object.join();o=bpy.context.object;o.name='sign';o.parent=g;r=o.modifiers.new('r','REMESH');r.mode='VOXEL';r.voxel_size=.02;r.use_smooth_shade=True;q=o.modifiers.new('q','SMOOTH');q.factor=.8;q.iterations=8;o.data.materials.append(m)
        for x in(-.30,.02,.32):tube('sign',[(x,-.2,4.48),(x-.05,-.2,4.33)],.05,m,g,cap=True,seg=24)
    if pose=='marah':
        for s in(-1,1):
            for x,z,r in((1.40,2.92,.15),(1.63,3.05,.21),(1.88,2.99,.13)):ball('sign',(s*x,-.1,z),r,m,g)
    if pose=='kaget':
        for s in(-1,1):S((s*134,-392),(s*156,-412));S((s*144,-360),(s*170,-366))
    if pose=='pikir':
        an=np.linspace(math.pi,-.9,26);p=[(136+26*math.cos(a),-396-26*math.sin(a)) for a in an]+[(141,-366),(136,-356),(136,-344)];S(*p);ball('sign',(1.36,-.2,3.16),.085,m,g)
