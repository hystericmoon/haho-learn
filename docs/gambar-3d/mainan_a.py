"""Mini-game pictures, group A: bola bekel (bkl_*), congklak (cgk_*), damdaman (dmd_*).
ART_WORK=<folder> python mainan_a.py <name> ... (or a prefix: bkl, cgk_seed, dmd_piece) [spp=64 t=2]"""
import sys,os;sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from PIL import Image
rng=np.random.default_rng(7)

# ---------- helpers
def vc(mat,o,cols):
    """colour per vertex (sRGB 0..1, one row per vertex) instead of the material's flat colour; texture stays"""
    d=o.data;a=d.color_attributes.new('c','FLOAT_COLOR','POINT');c=np.ones((len(d.vertices),4),np.float32);x=np.clip(cols,0,1);c[:,:3]=np.where(x<.04045,x/12.92,((x+.055)/1.055)**2.4);a.data.foreach_set('color',c.ravel())
    N,L=mat.node_tree.nodes,mat.node_tree.links;at=N.new('ShaderNodeAttribute');at.attribute_name='c';rgbs=[n for n in N if n.type=='RGB']
    if rgbs:
        for n in rgbs:
            for l in list(n.outputs[0].links):L.new(at.outputs['Color'],l.to_socket)
    else:L.new(at.outputs['Color'],N['Principled BSDF'].inputs['Base Color'])
    return o
def rgbf(h):return np.array([int(h[i:i+2],16)/255 for i in(0,2,4)])
def step(x,w):t=np.clip(.5+x/(2*w),0,1);return t*t*(3-2*t)
def top_light(spp,t,**k):
    """things seen from above (and turned by the game): the sun stands high, upper left"""
    return reset(spp,t,**{**dict(sun_dir=(.45,-.55,-1.15),sun=3.6,sky=.85,soft=.35),**k})
def grid(X,Y,Z,m,**k):
    """height field from arrays shaped (ny,nx)"""
    ny,nx=X.shape;v=np.stack([X,Y,Z],-1).reshape(-1,3);i=np.arange(ny*nx).reshape(ny,nx);f=np.stack([i[:-1,:-1],i[:-1,1:],i[1:,1:],i[1:,:-1]],-1).reshape(-1,4)
    d=bpy.data.meshes.new('g');d.from_pydata(v.tolist(),[],f.tolist());d.update();return fin(link(bpy.data.objects.new('g',d)),m,**k)
def gain(name,target,quality):
    """same overall lightness as the old picture: the finished render made lighter or darker, in linear light so hues stay"""
    p=OUT+name+'.png';im=Image.open(p).convert('RGB');a=np.asarray(im,np.float32)/255;la=np.where(a<.04045,a/12.92,((a+.055)/1.055)**2.4);lo,hi=.2,5.
    out=lambda x,k:np.where(x*k<.0031308,x*k*12.92,1.055*np.clip(x*k,0,1)**(1/2.4)-.055)
    lum=lambda x:float((x@np.array([.299,.587,.114],np.float32)).mean())*255
    for _ in range(30):
        k=(lo+hi)/2
        if lum(out(la[::3,::3],k))<target:lo=k
        else:hi=k
    r=out(la,k);Image.fromarray((r*255+.5).astype(np.uint8)).save(p);print('LUM',name,round(lum(r),1),'gain',round(k,2))

def sized(fn,sx,sy):
    """the same maker, stretched a little so the outline fills the canvas as the old picture did"""
    def f(*a):
        old={o.name for o in bpy.context.scene.collection.objects};res=fn(*a);S=bpy.context.scene.collection.objects;new=[o for o in S if o.parent is None and o.type in('MESH','CURVE') and o.name not in old]
        g=group(sc=(sx,sy,1))
        for o in new:o.parent=g
        return res
    return f

# ====================== bola bekel: balls
def ball_pic(cols,kind,spp,t):
    top_light(spp,t,sun=3.3,sky=.9)
    nu,nv=480,300;th=np.linspace(0,pi,nv+1)[1:-1];ph=np.arange(nu)/nu*2*pi;TH,PH=np.meshgrid(th,ph,indexing='ij')
    d=np.stack([np.sin(TH)*np.cos(PH),np.sin(TH)*np.sin(PH),np.cos(TH)],-1).reshape(-1,3);d=np.vstack([d,[0,0,1],[0,0,-1]])
    # pattern space: its pole leans towards the upper left of the picture
    ax=np.array([-.34,.30,.89]);ax/=np.linalg.norm(ax);e1=np.cross([0,1,0],ax);e1/=np.linalg.norm(e1);e2=np.cross(ax,e1);z=d@ax;x=d@e1;y=d@e2;lat=np.arccos(np.clip(z,-1,1));lon=np.arctan2(y,x)
    C=[rgbf(c) for c in cols];base=np.tile(C[0],(len(d),1));up=np.zeros(len(d))
    def paint_(w,c):
        nonlocal base,up
        base=base*(1-w[:,None])+C[c]*w[:,None];up=np.maximum(up,w)
    W_=.012
    def stripes(u,n,duty=.5):  # u in turns
        f=(u*n)%1;return step((duty/2-np.abs(f-.5))/n*2*pi*np.maximum(np.sin(lat),.02),W_)
    if kind=='swirl':   # spiral arms from the pole
        paint_(stripes((lon+lat*1.7)/(2*pi),5),1);paint_(step(.2-lat,W_),1)
    elif kind=='waves': # wavy rings round the pole
        u=lat+.15*np.sin(6*lon)*np.sin(lat);
        for c0 in(.42,1.14,1.86,2.6):paint_(step(.175-np.abs(u-c0),W_),1)
    elif kind=='zigzag':
        tri=np.abs((lon/(2*pi)*7)%1-.5)*4-1;u=lat+.17*tri*np.clip(np.sin(lat)*1.5,0,1)
        for c0 in(.62,1.5,2.38):paint_(step(.2-np.abs(u-c0),W_),1)
        paint_(step(.2-lat,W_),1)
    elif kind=='dots':  # one broad belt and big dots
        paint_(step(.2-np.abs(lat-1.25),W_),1);paint_(step(.07-np.abs(lat-1.72),W_),1)
        P=[(0,0)]+[(.74,a) for a in np.arange(6)/6*2*pi]+[(2.2,a+.3) for a in np.arange(6)/6*2*pi]
        for la,lo in P:
            c=np.array([math.sin(la)*math.cos(lo),math.sin(la)*math.sin(lo),math.cos(la)]);ang=np.arccos(np.clip(x*c[0]+y*c[1]+z*c[2],-1,1));paint_(step((.23 if la==0 else .19)-ang,W_),1)
    elif kind=='petals': # four fat leaves from the pole
        r=.35+.95*np.abs(np.cos(lon*2))**.8
        paint_(step((r-lat)*.6,W_),1);paint_(step(.17-lat,W_),0);paint_(step(.17-np.abs(lat-1.72),W_),1);paint_(step(.13-np.abs(lat-2.3),W_),1)
    elif kind=='rainbow':
        u=((lon+lat*1.1)/(2*pi))%1*6;i=np.floor(u).astype(int)%6;f=u-np.floor(u)
        for k in range(6):
            w=np.where(i==k,step(f*np.sin(lat)*1.0,W_*.8),0.);base=base*(1-w[:,None])+C[k]*w[:,None]
            base=np.where((i==(k+1)%6)[:,None]&(step(f*np.sin(lat),W_*.8)<1)[:,None],base,base)
        base=np.array(C)[i];
        g=np.minimum(f,1-f)*np.maximum(np.sin(lat),.05);up=step(g-.02,.02)
        w=step(.2-lat,W_)[:,None];base=base*(1-w)+rgbf('FFF6E2')*w;up=np.maximum(up,w[:,0])
    R=1+.028*up
    V=d*R[:,None];n=nv-1;f=[]
    for i in range(n-1):
        for j in range(nu):f.append((i*nu+j,(i+1)*nu+j,(i+1)*nu+(j+1)%nu,i*nu+(j+1)%nu))
    for j in range(nu):f.append((n*nu,j,(j+1)%nu));f.append((n*nu+1,(n-1)*nu+(j+1)%nu,(n-1)*nu+j))
    m=M('rubber','FF0000',rough=.27,spec=.5,clay=.22,coat=.15);o=mesh(V,f,m);vc(m,o,base)
    return dict(el=90,pad=1/12+.001)
def B(cols,kind):return lambda spp,t:ball_pic(cols,kind,spp,t)
bkl_ball_merah=B(('EF3F33','FFD02E'),'swirl')
bkl_ball_teal=B(('12998C','FFF3D6'),'waves')
bkl_ball_jingga=B(('FF7F11','FFF3D6'),'zigzag')
bkl_ball_biru=B(('2074DB','CDEBFF'),'dots')
bkl_ball_pandan=B(('2E9E4B','FFD83A'),'petals')
bkl_ball_pelangi=B(('EF4438','FF8A14','FFCF1F','3DAF52','2B84E0','9466EE'),'rainbow')

# ====================== bola bekel: metal jacks
def jack(col,hi,spp,t,rough=.27,metal=.72,**kw):
    top_light(spp,t,sun=4.0,sky=.75)
    a=M('arm',col,metal=metal,rough=rough+.06,spec=.7,clay=.25,**kw);b=M('knob',hi,metal=metal,rough=rough,spec=.8,clay=.2,coat=.2,**kw)
    L=1.0
    for i in range(4):
        q=pi/4+i*pi/2;u=Vector((math.cos(q),math.sin(q),0))
        tube([u*.1,u*L],.155,a,n=0);ball(u*L,.285,b)
        lathe([(.15,-.07),(.21,-.045),(.21,.045),(.15,.07)],a,loc=u*(L*.6),rot=(0,pi/2,q),smooth_line=5)
    ball((0,0,0),.4,a);lathe([(.3,0),(.33,.05),(.28,.11),(0,.12)],a,loc=(0,0,.3),smooth_line=4);ball((0,0,.47),.2,b)
    return dict(el=90,pad=26.6/160)
def J(*a,**k):return sized(lambda spp,t:jack(*a,spp,t,**k),1,.975)
bkl_seed_emas=J('F5A800','FFD23A')
bkl_seed_kuningan=J('8A6A1C','BC9A3C',rough=.34)
bkl_seed_mawar=J('D9486E','F4809C',rough=.3,metal=.6)
bkl_seed_mutiara=J('A79CB6','F4E9E4',rough=.16,metal=.35)
bkl_seed_perak=J('77828F','C4CDD8',rough=.2,metal=.9)
bkl_seed_tembaga=J('A83C10','E0692C')

# ====================== damdaman: pieces
def ngon(n,R,soft=.12,a0=None):
    a0=pi/n if a0 is None else a0;P=[np.array((R*math.cos(a0+i*2*pi/n),R*math.sin(a0+i*2*pi/n))) for i in range(n)];o=[]
    for i in range(n):
        a,b,c=P[i-1],P[i],P[(i+1)%n];u=b+(a-b)*soft;v=b+(c-b)*soft;o+=[tuple(u*(1-s)**2+2*b*s*(1-s)+v*s*s) for s in np.linspace(0,1,7)]
    return o
def rdisc(R,h,m,z=0,bev=.16):return lathe([(0,0),(R-bev,0),(R-bev*.3,bev*.25),(R,bev),(R,h-bev),(R-bev*.3,h-bev*.3),(R-bev,h),(0,h)],m,loc=(0,0,z),seg=180,smooth_line=3)
def ring(r,th,m,z,n=64,**k):return tube([(r*math.cos(a),r*math.sin(a),z) for a in np.arange(n)/n*2*pi],th,m,n=2,cyclic=True,**k)
def flat(pts,h,m,z,bev=.05,**k):return plate(pts,h,m,bev=bev,flat=True,loc=(0,0,z),**k)
def pill(a,b,r,m,z):
    p=[(a[0],a[1],z),(b[0],b[1],z)];tube(p,r,m,n=0);ball(p[0],r,m,seg=24);ball(p[1],r,m,seg=24)
def leaf_outline(l,w,a):
    s=np.linspace(0,1,20);P=[(w*math.sin(pi*u)**.8*(1-.25*u),l*(u-.5)) for u in s]+[(-w*math.sin(pi*u)**.8*(1-.25*u),l*(u-.5)) for u in s[::-1][1:-1]];c,sn=math.cos(a),math.sin(a);return [(x*c-y*sn,x*sn+y*c) for x,y in P]
def leaf_stamp(m,m2,z,s=1.,a=-.6):
    flat(leaf_outline(1.3*s,.42*s,a),.14,m,z+.02,bev=.06);c,sn=math.cos(a),math.sin(a);R=lambda x,y:(x*c-y*sn,x*sn+y*c);zz=z+.1
    pill(R(0,-.66*s),R(0,.45*s),.045*s,m2,zz)
    for y in(-.28,.02,.3):
        for q in(-1,1):pill(R(0,(y-.1)*s),R(q*.21*s*(1-.5*max(y,0)),(y+.09)*s),.032*s,m2,zz)
H=.56
def base_(col,shape,pad_r=1.):
    """darker foot layer: makes the thickness of the piece show"""
    m=M('base',col,rough=.45,spec=.4,clay=.4,coat=.1)
    if shape=='disc':rdisc(pad_r,.3,m,bev=.14)
    else:flat(shape,.3,m,.15,bev=.13)
def PM(col,**k):return M('p',col,**{**dict(rough=.4,spec=.45,clay=.3,coat=.15),**k})
def piece(kind,spp,t):
    reset(spp,t,sun_dir=(.8,-.35,-1.15),sun=3.3,sky=.65,soft=.15);bpy.context.scene.view_settings.exposure=.08
    B_,T_=.17,H-.17  # top part starts above the foot
    sq=kind in('genteng','daun','kuning');pad=42/192 if sq else 28/192
    if kind=='batu':
        m=M('st','6E8CA8',tx='plastered_wall',scale=.8,mix=.9,bump=.6,rough=.55,spec=.4,clay=.9);hi=stone('C6D8E8',rough=.55)
        base_('3F5A75','disc');rdisc(.985,T_,m,z=B_,bev=.16);ring(.6,.085,hi,H+.005);[ball((.28*math.cos(a),.28*math.sin(a),H),.14,hi,sc=(1,1,.7)) for a in(pi/2,pi*7/6,pi*11/6)]
    elif kind=='genteng':
        m=M('tc','D85A2C',tx='plastered_wall',scale=.9,mix=.7,bump=.5,rough=.7,clay=.8);hi=clay('FFC08A',rough=.6)
        base_('963214',rrect(2,2,.34));flat(rrect(1.96,1.96,.33),T_,m,B_+T_/2,bev=.14);flat(ngon(4,.66,.14,0),.16,hi,H+.02,bev=.06);flat(ngon(4,.3,.14,0),.16,m,H+.08,bev=.05)
    elif kind=='kayu':
        m=wood('7A4220',scale=.55,rough=.35,coat=.3);d=wood('4A240F',scale=.55,rough=.4);hi=wood('C98746',scale=.55,rough=.35,coat=.3)
        base_('3A1C0C','disc');rdisc(.985,T_,m,z=B_,bev=.15);ring(.72,.075,hi,H);ring(.44,.07,hi,H);ball((0,0,H),.19,hi,sc=(1,1,.6))
    elif kind=='krem':
        m=paint('FFF0CC',wear=.55,under='D49A55',scale=.6,mix=.45);hi=wood('D9A45E',scale=.6)
        base_('B9782F',ngon(8,1.035,.14));flat(ngon(8,1.01,.14),T_,m,B_+T_/2,bev=.14);flat(ngon(8,.66,.1),.12,hi,H+.02,bev=.05,holes=[ngon(8,.48,.1)])
        for a in np.arange(4)/4*2*pi:pill((0,0),(.27*math.cos(a),.27*math.sin(a)),.085,hi,H+.02)
    elif kind=='saga':
        m=PM('E12B22',rough=.22,coat=.6,clay=.15);hi=gold('FFC640')
        base_('8E0F12','disc');rdisc(.985,T_,m,z=B_,bev=.18);ring(.76,.055,hi,H)
        for a in np.arange(6)/6*2*pi+pi/6:ball((.45*math.cos(a),.45*math.sin(a),H),.135,PM('FF7A62',rough=.2,coat=.5),sc=(1,1,.7))
        ball((0,0,H),.19,hi,sc=(1,1,.7))
    elif kind=='daun':
        m=paint('2E9E48',wear=.45,under='B9DE6A',scale=.6,mix=.55);hi=leafm('A8DC50');v=leafm('2F7D32')
        base_('14582A',rrect(2,2,.34));flat(rrect(1.96,1.96,.33),T_,m,B_+T_/2,bev=.14);leaf_stamp(hi,v,H,1.12,-.7)
    elif kind=='kerang':
        hw,hh=.83,1.02;th=np.linspace(0,2*pi,96,endpoint=False);rs=np.linspace(0,1,30)
        def shell(r,a,z):return (hw*r*np.cos(a),hh*r*np.sin(a),z)
        V=[];C=[];F=[];n=len(th)
        prof=[(0,0),(.86,0),(.97,.06),(1.0,.22),(.98,.42),(.9,.52)]+[(r,.53+.2*(1-(r/.9)**2)) for r in np.linspace(.86,.04,26)]
        for r,z in prof:
            for a in th:
                # ridges fan out from the foot of the shell
                px,py=hw*r*math.cos(a),hh*r*math.sin(a);q=math.atan2(px,py+1.25);rid=abs(math.sin(q*9.5));top=1 if z>.52 else 0
                V.append((px,py,z+top*(.17*rid**.55-.09)*min(1,(py+1.05)*1.4)*(1-.3*r**6)))
                k=max(0,min(1,(rid-.15)*2.2));c=rgbf('D9925A')*(1-k)+rgbf('FFEBCB')*k
                if .48<math.hypot(px,py+1.25)/2.2<.6 or .8<math.hypot(px,py+1.25)/2.2<.9:c=c*.35+rgbf('EC6F55')*.65
                if z<.3:c=c*.3+rgbf('A85C34')*.7
                C.append(c)
        for i in range(len(prof)-1):
            for j in range(n):F.append((i*n+j,i*n+(j+1)%n,(i+1)*n+(j+1)%n,(i+1)*n+j))
        F.append(tuple((len(prof)-1)*n+j for j in range(n)))
        m=M('sh','FFEFD8',rough=.25,spec=.55,coat=.4,clay=.15);o=mesh(V,F,m,bev=0);vc(m,o,np.array(C));pad=0
    elif kind=='biru':
        m=paint('2B7FE0',wear=.6,under='E8C28C',scale=.6,mix=.6);hi=paint('FFF6E2',wear=.25,scale=.8,mix=.4)
        base_('10427F',ngon(8,1.035,.13));flat(ngon(8,1.01,.13),T_,m,B_+T_/2,bev=.14);flat(star(.74,.33,4,soft=.2,a0=pi/2),.16,hi,H+.03,bev=.045);ball((0,0,H+.08),.14,gold('FFC640'),sc=(1,1,.6))
    elif kind=='kaca':
        m=M('gl','0FA596',rough=.06,spec=.8,coat=.8,emit=0);hi=M('gl2','8FF0DC',rough=.06,spec=.8,coat=.8);d=M('gl3','06685F',rough=.08,coat=.8)
        base_('04554D','disc');lathe([(0,.17),(.9,.17),(.99,.27),(.95,.42),(.82,.54),(.72,.57),(.66,.52),(.5,.54),(.3,.64),(0,.69)],m,seg=180,smooth_line=8)
        ring(.82,.04,hi,.54)
        for k in range(3):
            a=k*2*pi/3+.4;tube([((.06+.4*s)*math.cos(a+s*2.1),(.06+.4*s)*math.sin(a+s*2.1),.69-.14*s*s) for s in np.linspace(0,1,8)],[.05,.09,.1,.1,.095,.085,.065,.03],hi,n=4)
    elif kind=='kuning':
        m=paint('FFC514',wear=.5,under='F08A1E',scale=.6,mix=.45);hi=paint('FFF6E2',wear=.25,scale=.8,mix=.4);d=paint('E8761A',wear=.3,scale=.8)
        base_('C2700C',rrect(2,2,.34));flat(rrect(1.96,1.96,.33),T_,m,B_+T_/2,bev=.14);flat(ngon(4,.72,.14,0),.14,d,H+.02,bev=.05);flat(ngon(4,.46,.14,0),.16,hi,H+.07,bev=.05)
    elif kind=='emas':
        m=gold('F5A90F',rough=.3,clay=.25);hi=gold('FFDA5A',rough=.24);v=gold('B9760C',rough=.35)
        base_('8F5606',ngon(8,1.035,.13));flat(ngon(8,1.01,.13),T_,m,B_+T_/2,bev=.14);ring(.77,.05,hi,H);leaf_stamp(hi,v,H,1.0,-.65)
    elif kind=='ungu':
        m=PM('8A5CE6',rough=.3,clay=.4);hi=PM('D9C8FF',rough=.3)
        base_('442491','disc');rdisc(.985,T_,m,z=B_,bev=.16);ring(.74,.065,hi,H);flat(star(.56,.27,5,soft=.2),.16,hi,H+.03,bev=.06)
    if kind=='kerang':return dict(el=66,pad=27/192+.001)
    return dict(el=66,pad=pad)
def P_(k):return sized(lambda spp,t:piece(k,spp,t),*((.938,1) if k=='kerang' else (1,1.013)))
for k in('batu','genteng','kayu','krem','saga','daun','kerang','biru','kaca','kuning','emas','ungu'):globals()['dmd_piece_'+k]=P_(k)

# ====================== shared by congklak, mats and menu pictures
def noise2(X,Y,sc,seed=0):
    g=np.random.default_rng(seed).uniform(-1,1,(256,256));x,y=X*sc,Y*sc;i,j=np.floor(x).astype(int),np.floor(y).astype(int);u,v=x-i,y-j;u=u*u*(3-2*u);v=v*v*(3-2*v);A=lambda a,b:g[a%256,b%256]
    return (A(i,j)*(1-u)+A(i+1,j)*u)*(1-v)+(A(i,j+1)*(1-u)+A(i+1,j+1)*u)*v
def mix(a,b,t):t=np.clip(t,0,1)[...,None];return a*(1-t)+b*t
def blob(pos,col,m,nu=360,nv=200,**k):
    """closed rounded thing seen from above: pos and col take unit directions (n,3), pole = up"""
    th=np.linspace(0,pi,nv+1)[1:-1];ph=np.arange(nu)/nu*2*pi;TH,PH=np.meshgrid(th,ph,indexing='ij')
    d=np.stack([np.sin(TH)*np.cos(PH),np.sin(TH)*np.sin(PH),np.cos(TH)],-1).reshape(-1,3);d=np.vstack([d,[0,0,1],[0,0,-1]]);n=nv-1;f=[]
    for i in range(n-1):
        for j in range(nu):f.append((i*nu+j,(i+1)*nu+j,(i+1)*nu+(j+1)%nu,i*nu+(j+1)%nu))
    for j in range(nu):f.append((n*nu,j,(j+1)%nu));f.append((n*nu+1,(n-1)*nu+(j+1)%nu,(n-1)*nu+j))
    o=mesh(pos(d),f,m,**k);return vc(m,o,col(d))
def group_of(fn,**k):
    """everything fn makes, as one thing that can be placed"""
    old=set(bpy.context.scene.collection.objects);fn();g=group(**k)
    for o in set(bpy.context.scene.collection.objects)-old-{g}:
        if o.parent is None:o.parent=g
    return g

# ====================== congklak: seeds (the game turns them and adds a small shine)
def seed_emas():
    g=gold('F6B22C',rough=.36,clay=1.1,metal=.55);hi=gold('FFD65C',rough=.34,clay=.5,metal=.5);v=gold('A9660F',rough=.45,metal=.5)
    group_of(lambda:(rdisc(.98,.4,g,bev=.19),ring(.76,.07,hi,.39),leaf_stamp(hi,v,.36,.98,-.6)),sc=(.982,1,1))
def seed_kaca():
    def col(d):
        r=np.hypot(d[:,0],d[:,1]);a=np.arctan2(d[:,1],d[:,0]);c=mix(np.tile(rgbf('12A866'),(len(d),1)),rgbf('04603F'),(r-.55)/.4)
        for k,(tint,off) in enumerate((('C8FF9E',0),('4FE0C0',pi*2/3),('9CF26A',pi*4/3))):
            q=np.angle(np.exp(1j*(a-off-r*3.6)));c=mix(c,rgbf(tint),step(.55*np.sin(np.clip(r/.78,0,1)*pi)-np.abs(q),.25)*step(d[:,2],.1))
        return c
    m=M('glassy','FF0000',rough=.06,spec=.8,coat=.8,emit=0);blob(lambda d:d*np.array([1,1,.55]),col,m)
def seed_kerang():
    hy=-.92;A=.66;na,nr=360,180;a=np.linspace(-A,A,na);r=np.linspace(0,1,nr);AA,RR=np.meshgrid(a,r)
    wave=np.abs(np.sin((AA+A)/(2*A)*7*pi));out=1.78+.11*wave**.6-.22*(np.abs(AA)/A)**3
    X=out*RR*np.sin(AA)*1.07;Y=hy+out*RR*np.cos(AA);edge=np.clip((1-np.abs(AA/A))*7,0,1)**.5*np.clip((1-RR)*8,0,1)**.5
    Z=.08+edge*(.38*np.sin(np.clip(RR,0,1)*pi*.75)+.06)+(.11*wave**.7-.05)*np.clip(RR*2.2,0,1)*(.4+.6*edge)
    k=np.clip((wave-.2)*1.8,0,1);c=mix(np.tile(rgbf('E58A5C'),(nr,na,1)),rgbf('FFEBD2'),k)
    for q,w in((.52,.07),(.8,.06)):c=mix(c,rgbf('E4604A'),step(w-np.abs(RR-q),.03)*.8)
    c=mix(c,rgbf('FFF6E8'),step(RR-.94,.03))
    m=M('sh','FF0000',rough=.3,spec=.5,coat=.3,clay=.2);o=grid(X,Y,Z,m);vc(m,o,c.reshape(-1,3));grid(X,Y,Z*0,m.copy())
    ear=M('ear','E9A074',rough=.35,coat=.3);flat([(-.36,hy-.05),(.36,hy-.05),(.24,hy+.32),(-.24,hy+.32)],.24,ear,.12,bev=.11)
def seed_kerikil():
    def pos(d):
        a=np.arctan2(d[:,1],d[:,0]);k=1+.05*np.sin(2*a+1)+.035*np.sin(3*a+2.5);return np.stack([d[:,0]*k,d[:,1]*k*.92,d[:,2]*.56],-1)
    def col(d):
        x,y=d[:,0],d[:,1];n=noise2(x+3,y+3,7,2)*.6+noise2(x+3,y+3,16,3)*.4;c=mix(np.tile(rgbf('4F86B4'),(len(d),1)),rgbf('35638F'),n*1.3)
        c=mix(c,rgbf('A9D0E8'),(noise2(x+d[:,2],y+7,30,5)-.35)*2)
        v=y-.52*x+.16*np.sin(x*4+1)+.06*noise2(x+9,y+9,6,4);c=mix(c,rgbf('F4F6F2'),step(.075-np.abs(v+.12),.03));return mix(c,rgbf('DDEAF2'),step(.028-np.abs(v-.2),.02))
    m=M('pb','FF0000',rough=.2,spec=.6,coat=.4,clay=.35);blob(pos,col,m)
def seed_saga():
    def col(d):
        r=np.hypot(d[:,0],d[:,1]);c=mix(np.tile(rgbf('EE1F1B'),(len(d),1)),rgbf('A8060C'),(r-.6)/.4);return mix(c,rgbf('FF5A3C'),step(.05-np.abs(r-.6),.03)*step(d[:,2],0))
    m=M('saga','FF0000',rough=.14,spec=.6,coat=.6,clay=.12)
    blob(lambda d:np.stack([d[:,0]*.78,d[:,1],d[:,2]*.5+.028*step(.05-np.abs(np.hypot(d[:,0],d[:,1])-.6),.05)*(d[:,2]>0)],-1),col,m)
def seed_sawo():
    def pos(d):
        x=d[:,0];k=(1-.34*np.clip(x,0,1)**3);y=d[:,1]*.592*k-.035*x*x
        return np.stack([x+.05*np.clip(x,0,1)**6,y,d[:,2]*.42],-1)
    def col(d):
        x,y=d[:,0],d[:,1];c=mix(np.tile(rgbf('5A2A14'),(len(d),1)),rgbf('7E4020'),noise2(x+2,y*5+2,3,6))
        v=y+.55-.1*x*x;scar=step(.17-np.abs(v),.04)*step(.78-np.abs(x+.06),.06)*step(d[:,2]+.05,.05);return mix(c,rgbf('F2D29A'),scar)
    m=M('sawo','FF0000',rough=.16,spec=.6,coat=.6,clay=.15);blob(pos,col,m)
def S_(fn):
    def f(spp,t):
        top_light(spp,t);fn();return dict(el=90,pad=14/192)
    return f
seed_kerang=sized(seed_kerang,.741,1);seed_kerikil=sized(seed_kerikil,1,1.083)
for k in('emas','kaca','kerang','kerikil','saga','sawo'):globals()['cgk_seed_'+k]=S_(globals()['seed_'+k])

# ====================== wood surfaces (boards are cut out of them by the game)
def wood_field(W_,H_,base,dark,light_,spp,t,seed,contrast=1.):
    top_light(spp,t,sun=2.8,sky=.9,soft=.6)
    x=np.linspace(-W_/2-.1,W_/2+.1,1700);y=np.linspace(-H_/2-.1,H_/2+.1,900);X,Y=np.meshgrid(x,y)
    warp=noise2(X+20,Y+20,.45,seed)*.55+noise2(X+20,Y+20,1.3,seed+1)*.12
    for cx,cy in((-W_*.24,H_*.18),(W_*.3,-H_*.24)):warp+=.34*np.exp(-(((X-cx)/1.1)**2+((Y-cy)/.33)**2))*np.tanh((Y-cy)/.22)  # grain flows round two knots
    v=(Y+warp)*2.5;f=v-np.floor(v);line=np.clip(1-np.abs(f-.62)/.34,0,1)**1.6;line*=.55+.45*noise2(X+7,np.floor(v)*3.7+40,.5,seed+2)
    c=mix(np.tile(rgbf(base),X.shape+(1,)),rgbf(light_),(noise2(X+3,(Y+warp)*5+30,.8,seed+3)*.8+noise2(X,Y+9,.35,seed+4)*.5)*contrast)
    c=mix(c,rgbf(dark),line*.75*contrast);c=mix(c,rgbf(dark),np.clip(noise2(X*3+11,(Y+warp)*34+50,1,seed+5)-.25,0,1)*.45*contrast)
    Z=-.012*line+.02*noise2(X+5,Y+5,.6,seed+6)
    m=M('wd','FF0000',rough=.42,spec=.4,coat=.25);o=grid(X,Y,Z,m);vc(m,o,c.reshape(-1,3))
def scene(name,w,h,target,quality):
    """flat picture from straight above, 1 unit = 100 px, lightness matched to the old one"""
    bpy.context.scene.view_settings.exposure=-.45
    shoot(name,*final_size(name),el=90,at=(0,0,0),dist=w/100*85/36,ss=1,quality=quality);gain(name,target,quality)
def cgk_wood(spp,t):
    wood_field(10.24,5.12,'BC6F30','7C3E16','DA9148',spp,t,11);scene('cgk_wood',1024,512,124.8,86)
def dmd_wood(spp,t):
    wood_field(10.24,5.12,'AC5F26','74370F','C77C38',spp,t,31,.85);scene('dmd_wood',1024,512,109.1,86)

# ---------- plants, bowl
def leaf(p0,p1,width,z=.3,col='3E9E46',rib='A8D65A',teeth=True,bend=.12):
    p0,p1=np.array(p0,float),np.array(p1,float);L=np.linalg.norm(p1-p0);e=(p1-p0)/L;n=np.array([-e[1],e[0]]);nu,nv=220,96
    u=np.linspace(0,1,nu);v=np.linspace(-1,1,nv);U,V=np.meshgrid(u,v)
    w=width*np.sin(np.clip(U*.93+.035,0,1)**.8*pi)**.7
    if teeth:w=w*(1-.13*np.clip(1-np.abs(((U*5.3+.25*(V>0))%1)-.5)*9,0,1)*np.clip(np.abs(V)*2-1,0,1))
    side=V*w/2+bend*L*.25*np.sin(U*pi);along=U*L+.0*V
    X=p0[0]+e[0]*along+n[0]*side;Y=p0[1]+e[1]*along+n[1]*side
    vein=np.clip(1-np.abs(((U*9-np.abs(V)*2.2)%1)-.5)*5,0,1)*np.clip(np.abs(V)*6,0,1)*np.clip((1-np.abs(V))*4,0,1)
    mid=np.clip(1-np.abs(V)/.09,0,1)*np.clip((1-U)*5,0,1)
    Z=z+.16*width*np.abs(V)**1.4+.1*width*np.sin(U*pi)+.045*mid-.035*vein
    c=mix(np.tile(rgbf(col),U.shape+(1,)),rgbf('2A7A36'),np.clip((V>0)*.6,0,1));c=mix(c,rgbf(rib),np.maximum(mid,vein*.7))
    m=M('lf','FF0000',rough=.48,spec=.4,clay=.5,sheen=.1);o=grid(X,Y,Z,m);vc(m,o,c.reshape(-1,3));so=o.modifiers.new('so','SOLIDIFY');so.thickness=.035;so.offset=0
    tube([(*p0,z),(*(p0+e*L*.1+n*bend*L*.07),z+.06)],.06,leafm(rib),n=4)
def flower(c,R,z=.45,a0=0.):
    for i in range(5):
        a=a0+i*2*pi/5;nu,nv=72,52;u=np.linspace(0,1,nu);v=np.linspace(-1,1,nv);U,V=np.meshgrid(u,v)
        w=R*.72*np.sin(np.clip(U,0,1)**1.25*pi*.985+.015)**.62;r=U*R;side=V*w/2+R*.13*np.sin(U*pi*.85)
        X=c[0]+r*math.cos(a)-side*math.sin(a);Y=c[1]+r*math.sin(a)+side*math.cos(a)
        Z=z+R*(.26*U-.1*U*U+.07*V*U+.05*np.abs(V)**2*U)+.006*i
        col=mix(np.tile(rgbf('FFFBF0'),U.shape+(1,)),rgbf('FFC51E'),1-(np.hypot(U,V*w/R*.9)-.28)/.34);col=mix(col,rgbf('FF9A14'),1-(U-.06)/.22)
        m=M('pt','FF0000',rough=.5,spec=.3,clay=.25,sss=.15);o=grid(X,Y,Z,m);vc(m,o,col.reshape(-1,3));so=o.modifiers.new('so','SOLIDIFY');so.thickness=R*.075;so.offset=0
    ball((c[0],c[1],z+R*.04),R*.09,clay('F49A14'))
def bowl(c,R,fill=True):
    m=M('tc','C8582C',tx='plastered_wall',scale=.8,mix=.7,bump=.4,rough=.55,clay=.8)
    lathe([(0,0),(R*.62,0),(R*.88,R*.14),(R,R*.34),(R*.99,R*.44),(R*.93,R*.48),(R*.85,R*.45),(R*.76,R*.27),(R*.55,R*.15),(0,R*.13)],m,loc=(c[0],c[1],.06),smooth_line=8)
    if fill:
        for i,(dx,dy,a) in enumerate(((-.3,.12,.4),(.18,.3,-.7),(.28,-.16,1.2),(-.1,-.3,-.2),(.02,.02,2.3),(.42,.1,.2),(-.42,-.14,1.6))):
            group_of(seed_saga if i%3==1 else seed_kaca if i%3==2 else seed_sawo,loc=(c[0]+dx*R,c[1]+dy*R,R*.27+.09+.012*i),sc=R*.21,rot=(0,0,a))

# ---------- woven pandan mat
def weave(x0,x1,y0,y1,sw,base='E9B858',seed=3,step_=.0105):
    """mat of flat strips woven two over, two under; sw = strip width"""
    x=np.arange(x0,x1+step_,step_);y=np.arange(y0,y1+step_,step_);X,Y=np.meshgrid(x,y);u,v=(X-x0)/sw,(Y-y0)/sw;i,j=np.floor(u).astype(int),np.floor(v).astype(int);fu,fv=u-i,v-j
    g=np.random.default_rng(seed).uniform(-1,1,(512,2))
    over=((i-j)%4)<2  # True: the upright strip is on top
    across=np.where(over,fu,fv);k=np.where(over,(j-i)%4,(i-j-2)%4);along=(np.clip(k,0,3)%2+np.where(over,fv,fu))/2
    round_=np.clip(np.sin(across*pi),0,1)**.4;arch=np.clip(np.sin(along*pi),0,1)**.35
    tone=np.where(over,g[i%512,0],g[j%512,1]*.8-.3)
    c=mix(np.tile(rgbf(base),X.shape+(1,)),rgbf('F8D47E'),tone*.55);c=mix(c,rgbf('CE9238'),-tone*.6)
    c=mix(c,rgbf('AC7526'),(1-round_*arch)*.65);c=mix(c,rgbf('C68A30'),np.clip(noise2(np.where(over,X*14,X*1.5)+9,np.where(over,Y*1.5,Y*14)+9,1,seed+1),0,1)*.3)
    Z=.05+.055*round_*(.45+.55*arch);edge=np.clip(np.minimum(np.minimum(X-x0,x1-X),np.minimum(Y-y0,y1-Y))/.05,0,1);Z=Z*edge
    m=M('mat','FF0000',rough=.55,spec=.3);o=grid(X,Y,Z,m);vc(m,o,c.reshape(-1,3))
    box(((x0+x1)/2,(y0+y1)/2,.0),(x1-x0,y1-y0,.06),M('under','A87128',rough=.8),bev=.02)
def braid(a,b,r):
    a,b=np.array(a,float),np.array(b,float);L=np.linalg.norm(b-a);e=(b-a)/L;ang=math.atan2(e[1],e[0]);m=[M('br',c,tx='hessian_230',scale=2,mix=.4,bump=.3,rough=.7) for c in('EFC264','DCA646')]
    for i in range(int(L/(r*1.25))+1):
        q=a+e*i*r*1.25
        for s in(-1,1):ball((q[0]-e[1]*s*r*.55,q[1]+e[0]*s*r*.55,.12),r,m[(i+(s>0))%2],sc=(1.25,.55,.55),seg=16,rot=(0,0,ang+s*.6))
def planks(W_,H_,along_x,seams):
    """table of wide boards; seams = positions of the joints across"""
    span=H_ if along_x else W_;cuts=[-span/2-.3]+sorted(seams)+[span/2+.3];L=(W_ if along_x else H_)+.6
    for i,(a,b) in enumerate(zip(cuts,cuts[1:])):
        x=np.linspace(-L/2,L/2,int(L*90));y=np.linspace(a+.015,b-.015,max(int((b-a)*120),20));X,Y=np.meshgrid(x,y);warp=noise2(X+i*13,Y,.5,i)*.3+noise2(X,Y+i,1.6,i+1)*.06
        v=(Y+warp)*4.2;line=np.clip(1-np.abs(v-np.floor(v)-.6)/.33,0,1)**1.5
        c=mix(np.tile(rgbf(('AE6A33','A2602B','B5733A')[i%3]),X.shape+(1,)),rgbf('6E3A16'),line*.65*(.6+noise2(X+4,v//1*2.3+9,.5,i+2)));c=mix(c,rgbf('CB8A4C'),noise2(X+2,(Y+warp)*9+i,.7,i+3)*.7)
        rim=np.clip(np.minimum(Y-a,b-Y)/.06,0,1);Z=-.14+.08*rim**.5-.008*line;m=M('pl','FF0000',rough=.5,spec=.35);o=grid(X,Y if along_x else Y,Z,m) if along_x else grid(Y[::-1],X[::-1],Z[::-1],m)
        vc(m,o,(c if along_x else c[::-1]).reshape(-1,3))
    box((0,0,-.3),(W_+1,H_+1,.2),M('gap','4A2610',rough=.9))
def PX(w,h):return lambda x,y:((x-w/2)/100,(h/2-y)/100)

# ====================== backgrounds
def cgk_bg_land(spp,t):
    top_light(spp,t,sun_dir=(.55,-.7,-1.1),sun=3.4,sky=.8,soft=.25);P=PX(1280,800)
    planks(12.8,8,True,[P(0,247)[1],P(0,618)[1]]);(x0,y1),(x1,y0)=P(106,66),P(1274,748);weave(x0,x1,y0,y1,.215)
    for y in(y0,y1):braid((x0,y),(x1,y),.075)
    for x in(x0,x1):braid((x,y0),(x,y1),.075)
    leaf(P(-30,20),P(312,108),1.12,.42);leaf(P(-40,30),P(190,285),1.25,.34,col='358F3E');leaf(P(10,-10),P(196,156),.9,.62,col='56B04C');leaf(P(-60,110),P(62,275),.85,.25)
    bowl(P(-18,410),.95)
    flower(P(1196,748),.92,.4,.35);flower(P(1272,636),.68,.3,-.2)
    scene('cgk_bg_land',1280,800,148.0,80)
def cgk_bg_port(spp,t):
    top_light(spp,t,sun_dir=(.55,-.7,-1.1),sun=3.4,sky=.85,soft=.25);P=PX(800,1280)
    planks(8,12.8,False,[P(214,0)[0],P(575,0)[0]]);(x0,y1),(x1,y0)=P(-30,70),P(830,1236);weave(x0,x1,y0,y1,.16,base='EDC266')
    for y in(y0,y1):braid((x0,y),(x1,y),.09)
    leaf(P(40,-60),P(425,118),1.7,.5,teeth=False);bowl(P(14,170),1.17,fill=False)
    flower(P(750,1180),1.02,.45,.5);flower(P(628,1262),.9,.35,-.25)
    scene('cgk_bg_port',800,1280,175.6,80)
def cloth(W_,H_,sw,base,lite,deep,px,seed=4,zamp=.016,k=1.):
    """calm linen: real threads, one over one, each its own slight tone; sw = thread width, px = output pixels per unit"""
    x=np.linspace(-W_/2,W_/2,int(W_*px/2));y=np.linspace(-H_/2,H_/2,int(H_*px/2));X,Y=np.meshgrid(x,y)
    u=(X+.012*noise2(X+5,Y+5,2.3,seed))/sw+999;v=(Y+.012*noise2(X+8,Y+8,2.3,seed+1))/sw+999;i,j=np.floor(u).astype(int),np.floor(v).astype(int);fu,fv=u-i,v-j
    g=np.random.default_rng(seed).uniform(-1,1,(1024,2));up=(i+j)%2==0;across=np.where(up,fu,fv);along=np.where(up,fv,fu);tone=np.where(up,g[i%1024,0],g[j%1024,1])
    h=np.clip(np.sin(across*pi),0,1)**.6*(.7+.3*np.sin(along*pi))
    c=mix(np.tile(rgbf(base),X.shape+(1,)),rgbf(lite),noise2(X+9,Y+9,.55,seed+2)*.8+tone*.3*k);c=mix(c,rgbf(deep),np.clip(-tone-.45,0,1)*.6*k+(1-h)*.28*k)
    m=M('cl','FF0000',rough=.85,spec=.15,sheen=.2);o=grid(X,Y,zamp*h,m);vc(m,o,c.reshape(-1,3))
def mat_dmd(w,h,target,name,leaves,flowers,spp,t):
    top_light(spp,t,sun_dir=(.55,-.7,-1.1),sun=3.2,sky=.85,soft=.3);P=PX(w,h);W_,H_=w/100,h/100
    cloth(W_,H_,.068,'F4CB8A','FFDDA0','D9A862',200)
    wd=wood('A8622C',scale=.4,rough=.4,coat=.2);T_=.2
    for s in(-1,1):
        box((0,s*(H_/2-.02),.1),(W_+.3,T_*1.15,.2),wd,bev=.09);box((s*(W_/2-.02),0,.11),(T_*1.15,H_+.3,.2),M('wdv','A8622C',tx='oak_veneer_01',scale=.4,mix=1,bump=.8,rough=.4,rot=(0,0,pi/2),coat=.2),bev=.09)
    for a,b,wid,col in leaves:leaf(P(*a),P(*b),wid,.24,col=col,teeth=False,bend=.08)
    for q,(cx,cy,r,a) in enumerate(flowers):flower(P(cx,cy),r/100*1.05,.22+.1*(q%2),a)
    scene(name,w,h,target,80)
def dmd_bg_land(spp,t):
    mat_dmd(1280,800,168.,'dmd_bg_land',[((-10,0),(182,184),.58,'3E9E46'),((45,24),(230,97),.46,'56B04C'),((1300,22),(1115,176),.56,'358F3E')],[(95,712,60,.3),(1196,697,66,1.3),(1134,735,48,.7)],spp,t)
def dmd_bg_port(spp,t):
    mat_dmd(800,1280,168.,'dmd_bg_port',[((62,-20),(192,163),.58,'3E9E46'),((122,-20),(272,97),.46,'56B04C'),((570,1147),(764,1286),.6,'358F3E')],[(630,62,64,1.3),(683,104,48,.5),(163,1208,66,.3),(227,1235,46,1.)],spp,t)
def mat_bkl(w,h,name,spp,t):
    top_light(spp,t,sun_dir=(.55,-.7,-1.1),sun=2.8,sky=.95,soft=.5);W_,H_=w/100,h/100
    cloth(W_+.2,H_+.2,.062,'F8E3BC','FFF0D2','E6C58E',2560/9.6,zamp=.012,k=.75)
    scene(name,w,h,223.0 if w>h else 222.8,82)
def bkl_bg_land(spp,t):mat_bkl(960,600,'bkl_bg_land',spp,t)
def bkl_bg_port(spp,t):mat_bkl(600,960,'bkl_bg_port',spp,t)

# ====================== menu pictures
def tile_stage(spp,t,col,**k):
    reset(spp,t,**{**dict(sun_dir=(.75,.2,-1.15),sun=3.6,sky=.75,soft=.12),**k});bpy.context.scene.view_settings.exposure=.08
    box((0,0,-.3),(30,30,.6),linen(col,scale=.55,mix=.4,bump=.7),bev=0)
def quiet(fn):
    """run a sprite maker inside another scene: no new scene"""
    g=globals();keep=g['reset'],g['top_light'];g['reset']=g['top_light']=lambda *a,**k:None;S=bpy.context.scene;e=S.view_settings.exposure
    try:fn(0,0)
    finally:g['reset'],g['top_light']=keep;S.view_settings.exposure=e
def put(fn,x,y,z,sc,rz=0.,rot=(0,0)):return group_of(lambda:quiet(fn),loc=(x,y,z),sc=sc,rot=(rot[0],rot[1],rz))
def frame(half,el,at=(0,0,.3)):return dict(el=el,at=at,dist=2*half*85/36)
def bkl_tile(spp,t):
    tile_stage(spp,t,'1F9E93')
    put(bkl_ball_merah,0,.05,1.3,1.3,.25,(.25,-.1))
    for k,(x,y,a) in zip(('emas','mawar','perak','emas','tembaga'),((-1.7,1.95,.3),(-2.15,.25,-.25),(2.05,.8,.55),(-1.4,-1.65,.1),(1.5,-1.55,-.5))):
        put(globals()['bkl_seed_'+k],x,y,.3,.55,a)
    return frame(2.98,62,(0,.1,.55))
def dmd_tile(spp,t):
    tile_stage(spp,t,'2F86DD')
    def board():
        wd=wood('CE8740',scale=.3,rough=.4,coat=.25);edge=wood('8F4F22',scale=.35,rough=.4,coat=.2);flat(rrect(5,5,.45),.4,edge,.2,bev=.16);flat(rrect(4.55,4.55,.3),.2,wd,.42,bev=.06)
        gr=M('gr','5A2C0E',rough=.6);q=1.75;z=.52
        L=lambda a,b:tube([(a[0],a[1],z),(b[0],b[1],z)],.045,gr,n=0)
        for i in range(5):v=-q+i*q/2;L((v,-q),(v,q));L((-q,v),(q,v))
        for a,b in(((-q,-q),(q,q)),((-q,q),(q,-q)),((-q,0),(0,q)),((0,q),(q,0)),((q,0),(0,-q)),((0,-q),(-q,0))):L(a,b)
        for i in range(3):
            put(dmd_piece_biru,-q+i*q,-q,.52,.43);put(dmd_piece_genteng,-q+i*q,q,.52,.43)
        put(dmd_piece_biru,q/2,-q/2,.52,.43);put(dmd_piece_genteng,-q/2,q/2,.52,.43)
    group_of(board,rot=(0,0,-.16))
    return frame(3.05,56,(0,0,.2))
def cgk_tile(spp,t):
    tile_stage(spp,t,'EF6A52')
    def board():
        L_,W_,T_=7.2,2.9,.62;R=W_/2;nx,ny=950,420
        holes=[(sx*2.92,0,.5,.82) for sx in(-1,1)]+[(-1.62+i*.81,s*.66,.37,.37) for i in range(5) for s in(-1,1)]
        yy=np.linspace(-R+.001,R-.001,ny);u=np.linspace(-1,1,nx);U,Y=np.meshgrid(u,yy);half=(L_/2-R)+np.sqrt(np.clip(R*R-Y*Y,0,None))*1.12;X=U*half
        Z=np.full(X.shape,T_);dist_edge=np.minimum(half-np.abs(X),R-np.abs(Y));Z=T_-.13*(1-np.clip(dist_edge/.16,0,1))**2
        warp=noise2(X+20,Y+20,.6,1)*.35;v=(Y+warp)*4.5;line=np.clip(1-np.abs(v-np.floor(v)-.6)/.34,0,1)**1.5
        c=mix(np.tile(rgbf('BE7231'),X.shape+(1,)),rgbf('7A3C14'),line*.55);c=mix(c,rgbf('DB9449'),noise2(X+2,(Y+warp)*7+9,.8,2)*.7)
        for cx,cy,a,b in holes:
            q=np.hypot((X-cx)/a,(Y-cy)/b);inside=q<1;Z=np.where(inside,T_-.42*np.sqrt(np.clip(1-q*q,0,1))**.8,Z)
            c=mix(c,rgbf('8A4618'),step((1-q)*a,.02)*(.45+.35*np.clip(1-q,0,1)));c=mix(c,rgbf('F2B870'),step(.05-np.abs(q-1.07)*a,.02))
        m=M('bd','FF0000',rough=.38,spec=.45,coat=.3);o=grid(X,Y,Z,m);vc(m,o,c.reshape(-1,3))
        side=M('sd','8A4A1E',tx='oak_veneer_01',scale=.4,mix=1,bump=.6,rough=.4,coat=.2)
        rim=np.concatenate([np.stack([X[0],Y[0]],1),np.stack([X[:,-1],Y[:,-1]],1),np.stack([X[-1,::-1],Y[-1,::-1]],1),np.stack([X[::-1,0],Y[::-1,0]],1)])[::4]
        n=len(rim);V=[(x,y,T_-.13) for x,y in rim]+[(x*.985,y*.97,.08) for x,y in rim];mesh(V,[(i,n+i,n+(i+1)%n,(i+1)%n) for i in range(n)],side,bev=0)
        kinds=[M('s'+c_,c_,rough=.14,spec=.6,coat=.6,clay=.2) for c_ in('12A866','1E7FE0','FFC21A','E8261F','FFF0D4')]
        g=np.random.default_rng(5)
        for h,(cx,cy,a,b) in enumerate(holes):
            store=a!=b;pts=[(-.14,-.1),(.15,-.07),(0,.15),(-.02,-.02)] if not store else [(-.17,-.45),(.16,-.3),(-.08,-.08),(.15,.1),(-.16,.24),(.07,.44),(0,-.56),(.0,.2)]
            for k,(dx,dy) in enumerate(pts):
                col=kinds[(h*3+(k==3))%5];ball((cx+dx,cy+dy,T_-.27+(.13 if (k==3 and not store) else 0)),.165,col,sc=(1,.86,.66),rot=(0,0,float(g.uniform(0,3))),seg=32)
    group_of(board,rot=(0,0,.74),sc=1.0)
    return frame(3.45,58,(0,0,.25))

# final sizes: large tablets; (long side, short side) of the old layout stays, only more pixels
def final_size(name):
    k=name.split('_')
    if k[1]=='bg':return (2560,1600) if k[2]=='land' else (1600,2560)
    if k[1]=='wood':return (2560,1280)
    if k[1]=='tile':return (1024,1024)
    return (384,384)
def pores(im):
    """open pores of the wood: short fine strokes along the grain, finer than the render can carry (mean stays)"""
    w,h=im.size;g=np.random.default_rng(3)
    def streak(sx,sy):n=g.standard_normal((int(h/sy)+1,int(w/sx)+1)).astype(np.float32);return np.asarray(Image.fromarray(n,'F').resize((w,h),Image.BICUBIC))
    d=np.clip(streak(11,1.6)-1.1,0,2);f=.028*streak(5,1.3)+.014*streak(1.2,1.2)-.13*(d-d.mean())
    a=np.asarray(im.convert('RGB'),np.float32)*(1+f[...,None]);return Image.fromarray(np.clip(a+.5,0,255).astype(np.uint8)).convert('RGBA')
def finish(name,w,h):
    """the finished .webp: shrunk in premultiplied colour, a light unsharp that stays off the edge, under the size cap"""
    from PIL import ImageFilter
    im=Image.open(OUT+name+'.png').convert('RGBA')
    if im.size!=(w,h):
        a=np.asarray(im,np.float32)/255;a[...,:3]*=a[...,3:];a=np.asarray(Image.fromarray((a*255+.5).astype(np.uint8),'RGBA').resize((w,h),Image.LANCZOS),np.float32)/255;a[...,:3]=np.clip(a[...,:3]/np.maximum(a[...,3:],1e-3),0,1);im=Image.fromarray((a*255+.5).astype(np.uint8),'RGBA')
    if name.endswith('_wood'):im=pores(im)
    al=im.getchannel('A');rgb=im.convert('RGB');sh=rgb.filter(ImageFilter.UnsharpMask(radius=.8,percent=50,threshold=1))
    clear=al.getextrema()[0]<255
    out=Image.composite(sh,rgb,al.filter(ImageFilter.MinFilter(5)).point(lambda v:255 if v>250 else 0)) if clear else sh
    if clear:out.putalpha(al)
    k=name.split('_')[1];cap={'bg':300,'wood':300,'tile':170}.get(k,25)*1000;q=90 if clear or k not in('bg','wood') else 88
    while True:
        out.save(OUT+name+'.webp',quality=q,method=6,alpha_quality=100);n=os.path.getsize(OUT+name+'.webp')
        if n<=cap or q<=78:break
        q-=2
    print('MADE',name,out.size,n,'q',q)
def run(name,spp,t):
    W,H_=final_size(name);r=globals()[name](spp,t)
    if r is not None:
        shoot(name,W,H_,**{**dict(ss=1),**r})
    finish(name,W,H_)
if __name__=='__main__':
    a=sys.argv[1:];o=dict(x.split('=') for x in a if '=' in x);names=[]
    allk=[k for k in list(globals()) if k.split('_')[0] in('bkl','cgk','dmd')]
    for n in(x for x in a if '=' not in x):names+=[n] if n in allk else [k for k in allk if k.startswith(n)]
    for n in names:run(n,int(o.get('spp',64)),int(o.get('t',2)))
