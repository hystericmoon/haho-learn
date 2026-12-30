"""Pictures of the mini games kelereng (klr_), engklek (egk_), layangan (lyg_) and batik (batik_).
ART_WORK=<folder> python mainan_b.py <name|prefix_*|all> [spp=64] [t=2]   -> out/<name>.png/.webp
The batik tiles and cloths are built from the pictures of commit BASE (their patterns must stay exact)."""
import sys,os,io,subprocess,fnmatch;sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from PIL import Image,ImageFilter,ImageDraw
BASE='13387d0'
RES='app/src/main/res/drawable-nodpi/'
ROOT=os.path.join(HERE,'..','..')
SPP=64;TH=0
os.environ['TEXRES']='2k'   # sharp grain at the big final sizes

# ================================================================ helpers
def old(name):
    return Image.open(io.BytesIO(subprocess.check_output(['git','-C',ROOT,'show',f'{BASE}:{RES}{name}.webp'])))
def oldlum(name):return float(np.asarray(old(name).convert('L'),np.float32).mean())
def farr(im):return np.asarray(im,np.float32)/255
def im8(a):return Image.fromarray((np.clip(a,0,1)*255+.5).astype(np.uint8))
def save(name,a,quality=86):
    """a = float RGB or RGBA (straight alpha)"""
    im=im8(a)
    if im.mode=='RGBA' and a[...,3].min()>.99:im=im.convert('RGB')
    im.save(OUT+name+'.png');im.save(OUT+name+'.webp',quality=quality,method=6,alpha_quality=100);print('MADE',name,im.size,os.path.getsize(OUT+name+'.webp'))
def resize(a,w,h):
    """RGBA float, resized with premultiplied alpha"""
    p=a.copy();p[...,:3]*=p[...,3:];q=farr(im8(p).resize((w,h),Image.LANCZOS));q[...,:3]=np.clip(q[...,:3]/np.maximum(q[...,3:],1e-3),0,1);return q
def render(w,h,**o):
    """renders through kit.shoot, returns the big RGBA picture"""
    n=f'_gb_tmp{os.getpid()}';shoot(n,w,h,**o);a=farr(Image.open(OUT+n+'.png').convert('RGBA'));os.remove(OUT+n+'.png');os.remove(OUT+n+'.webp');return a
def over(bg,fg):
    """fg RGBA (straight) over bg RGB"""
    return fg[...,:3]*fg[...,3:]+bg*(1-fg[...,3:])
def tolum(a,target):
    """brightness to the old picture's mean luminance (soft, keeps highlights)"""
    lo,hi=.4,2.5
    for _ in range(30):
        g=(lo+hi)/2;b=1-(1-np.clip(a[...,:3],0,1))**g if g>1 else a[...,:3]*g;m=(b@np.array([.299,.587,.114])).mean()*255
        lo,hi=(g,hi) if m<target else (lo,g)
    return b
def fit_box(a,name,size,keep_center=False):
    """scales the drawn shape so its outline sits where the old sprite's did"""
    ob=old(name).convert('RGBA').getchannel('A').point(lambda v:255 if v>8 else 0).getbbox()
    al=im8(a[...,3]).point(lambda v:255 if v>8 else 0).getbbox()
    k_=size/old(name).width;ob=tuple(round(v*k_) for v in ob);out=np.zeros((size,size,4),np.float32)
    if keep_center:
        c=a.shape[0]/2;ext=max(c-al[0],al[2]-c,c-al[1],al[3]-c);oext=max(size/2-ob[0],ob[2]-size/2,size/2-ob[1],ob[3]-size/2);n=round(a.shape[0]*oext/ext/2)*2
        s=resize(a,n,n);o=(n-size)//2;return s[o:o+size,o:o+size] if o>=0 else np.pad(s,((-o,-o),(-o,-o),(0,0)))
    w,h=ob[2]-ob[0],ob[3]-ob[1];out[ob[1]:ob[3],ob[0]:ob[2]]=resize(a[al[1]:al[3],al[0]:al[2]],w,h);return out
def scene(sdir=(.75,-.8,-1.15),**k):
    """top view: sun from the upper left of the picture"""
    reset(spp=SPP,threads=TH,sun_dir=sdir,**k)
def top(w,h,ss=1,unit=100):
    """straight down, 1 unit = `unit` px of the final picture, origin in the middle"""
    C=bpy.context.scene.cycles;C.max_bounces=4;C.adaptive_threshold=.025   # flat ground scenes: fewer samples are enough
    return render(w,h,el=90,at=(0,0,0),dist=w/unit*85/36,ss=ss)
def P(x,y,W,H,z=0):return((x-W/2)/100,(H/2-y)/100,z)

def vcol(o,fn):
    """colour per vertex: fn(coords Nx3) -> Nx3 sRGB 0..1"""
    d=o.data;v=np.empty(len(d.vertices)*3,np.float32);d.vertices.foreach_get('co',v);c=fn(v.reshape(-1,3))
    c=np.where(c<.04045,c/12.92,((c+.055)/1.055)**2.4);at=d.attributes.new('c','FLOAT_COLOR','POINT');at.data.foreach_set('color',np.c_[c,np.ones(len(c))].astype(np.float32).ravel());return o
def vmat(rough=.55,clay=.6,tx=None,scale=1.,bump=.3,coat=0,sheen=.1,spec=.35):
    m=M('v','FFFFFF',clay=clay,rough=rough,coat=coat,sheen=0,spec=spec);N,L=m.node_tree.nodes,m.node_tree.links;a=N.new('ShaderNodeAttribute');a.attribute_name='c';b=N['Principled BSDF'];L.new(a.outputs['Color'],b.inputs['Base Color'])
    if sheen:b.inputs['Sheen Weight'].default_value=sheen
    if tx:
        tc=N.new('ShaderNodeTexCoord');mp=N.new('ShaderNodeMapping');mp.inputs['Scale'].default_value=(scale,)*3;L.new(tc.outputs['Object'],mp.inputs[0]);i=N.new('ShaderNodeTexImage');i.image=tex(tx,'disp');i.projection='BOX';L.new(mp.outputs[0],i.inputs[0]);n=N.new('ShaderNodeBump');n.inputs['Distance'].default_value=.05*bump
        L.new(i.outputs[0],n.inputs['Height'])
        if b.inputs['Normal'].links:L.new(b.inputs['Normal'].links[0].from_socket,n.inputs['Normal'])
        L.new(n.outputs[0],b.inputs['Normal'])
    return m
def rgbv(h):h=h.lstrip('#');return np.array([int(h[i:i+2],16)/255 for i in(0,2,4)])
def mixv(a,b,t):t=np.clip(t,0,1)[:,None];return rgbv(a)*(1-t)+rgbv(b)*t
def smooth(a,b,x):t=np.clip((x-a)/(b-a),0,1);return t*t*(3-2*t)
def vnoise(p,sc,seed=0):
    r=np.random.RandomState(seed);K=r.randn(6,3)*sc;ph=r.rand(6)*7;return np.sin(p@K.T+ph).mean(1)

def flat(o):o.rotation_euler=(-pi/2,0,o.rotation_euler[2]);return o
def petal_outline(L,W,n=40,point=False):
    t=np.linspace(0,1,n//2+1);w=W/2*np.sin(pi*t**(1. if point else 1.45))**(.8 if point else .55)
    return [(L*a,-b) for a,b in zip(t,w)]+[(L*a,b) for a,b in zip(t[::-1][1:-1],w[::-1][1:-1])]
def frangipani(c=(0,0,0),r=1.,rot=0.,parent=None):
    g=group(loc=c,rot=(0,0,rot),sc=r,parent=parent);m=vmat(rough=.65,clay=.35,sheen=0,spec=.15)
    for i in range(5):
        a=group(rot=(0,0,i*2*pi/5),parent=g,loc=(0,0,.04+.004*i))
        q=group(rot=(.34,-.14,0),parent=a);o=puff(petal_outline(1.,.82),.16,m,loc=(0,0,0),parent=q,rot=(-pi/2,0,0),back=.7,rings=16,p=2.2)
        vcol(o,lambda v:mixv('FFA300','F7F0DF',smooth(.24,.58,np.hypot(v[:,0],v[:,2])+.02*vnoise(v,9))))
    ball((0,0,.09),.09,clay('F5A21B'),parent=g,sc=(1,1,.5));return g
def leaf(c,L,W,ang,m,parent=None,tilt=0.,rib=None):
    g=group(loc=c,rot=(0,-tilt,ang),parent=parent);puff(petal_outline(L,W,point=True),min(W*.28,.14),m,rot=(-pi/2,0,0),parent=g)
    if rib:tube([(L*.06,0,W*.13),(L*.5,0,min(W*.28,.14)/2+.008),(L*.86,0,min(W*.28,.14)*.32)],[.026,.018,.008],rib,parent=g)
    return g
def tuft(c,r,seed=0):
    rn=np.random.RandomState(seed);ms=[leafm('3E9B52'),leafm('5DB85A'),leafm('2F8A55')]
    for i in range(10):
        a=i*2*pi/10+rn.rand()*.4;leaf((c[0],c[1],.03),r*(.75+.35*rn.rand()),r*.24,a,ms[i%3],tilt=.15+.55*(i%2)*rn.rand()+.15*(i%2))
def ground(col,w,h,cl=1.,z=0):
    """smooth packed clay: only broad dents, no grain (keeps play calm and files small)"""
    m=M('g',col,rough=.85,spec=.12);N,L=m.node_tree.nodes,m.node_tree.links;I=N['Principled BSDF'].inputs;tc=N.new('ShaderNodeTexCoord');last=None
    for sc,det,dist in((.9,1,.16),(2.6,2,.05),(9,2,.006)):
        n=N.new('ShaderNodeTexNoise');n.inputs['Scale'].default_value=sc;n.inputs['Detail'].default_value=det;L.new(tc.outputs['Object'],n.inputs[0]);b=N.new('ShaderNodeBump');b.inputs['Strength'].default_value=.6;b.inputs['Distance'].default_value=dist*cl;L.new(n.outputs[0],b.inputs['Height'])
        if last:L.new(last,b.inputs['Normal'])
        last=b.outputs[0]
    L.new(last,I['Normal']);box((0,0,z-.3),(w/100+6,h/100+6,.6),m,bev=0,smooth=False)   # smooth shading would bend the flat top
def pebble(c,r,col,sq=(1,.8,.45),rot=0):ball((c[0],c[1],r*sq[2]*.6),r,clay(col,rough=.6,sss=0),sc=sq,rot=(0,0,rot))

# ================================================================ kelereng: glass marbles, drawn ray by ray
def _norm(v):return v/np.linalg.norm(v,axis=-1,keepdims=True)
def _rot(ax,ay,az):
    def R(a,i):
        c,s=math.cos(a),math.sin(a);M_=np.eye(3);j,k=(i+1)%3,(i+2)%3;M_[j,j]=M_[k,k]=c;M_[j,k]=-s;M_[k,j]=s;return M_
    return R(az,2)@R(ay,1)@R(ax,0)
def _vanes(p,n,tw,th,R,Z):
    x,y,z=p.T;r=np.hypot(x,y);a=np.arctan2(y,x)+tw*z;s=2*pi/n;d=np.mod(a,s)-s/2;env=np.sqrt(np.clip(1-(z/Z)**2,0,1));return np.maximum(r*np.abs(np.sin(d))-th*(.35+.65*env),r-R*env**.7)
def _star2(x,y,R,r):
    a=np.arctan2(x,y);s=2*pi/5;a=np.abs(np.mod(a+s/2,s)-s/2);rr=np.hypot(x,y);px,py=rr*np.cos(a),rr*np.sin(a)
    ax,ay=R,0;bx,by=r*math.cos(pi/5),r*math.sin(pi/5);ex,ey=bx-ax,by-ay;t=np.clip(((px-ax)*ex+(py-ay)*ey)/(ex*ex+ey*ey),0,1);d=np.hypot(px-ax-ex*t,py-ay-ey*t);return np.where(ex*(py-ay)-ey*(px-ax)>0,-d,d)
def _core(kind):
    """returns (pose, sdf(p), colour(p)) of what floats inside the glass"""
    if kind=='merah':
        return _rot(.95,.5,.3),lambda p:_vanes(p,3,3.4,.13,.74,.86),lambda p:mixv('E81F1F','FFF4DC',smooth(.4,.47,np.hypot(p[:,0],p[:,1])))
    if kind=='putih':
        return _rot(1.45,.1,.75),lambda p:_vanes(p,2,3.9,.17,.72,.86),lambda p:mixv('FFFFFF','1E7BE0',smooth(.45,.5,np.hypot(p[:,0],p[:,1])))
    if kind=='teal':
        def sdf(p):
            x,y,z=p.T;d=9
            for k in(0,pi):
                a=4.9*z+k;d=np.minimum(d,np.sqrt((x-.4*np.cos(a))**2+(y-.4*np.sin(a))**2)*.62-.105)
            return np.maximum(d,np.abs(z)-.72)
        return _rot(1.35,.2,-.75),sdf,lambda p:mixv('FFFFFF','FFE14A',((np.cos(4.9*p[:,2])*p[:,0]+np.sin(4.9*p[:,2])*p[:,1])<0).astype(float))
    if kind=='ungu':
        rn=np.random.RandomState(4);C=[]
        while len(C)<15:
            q=rn.uniform(-.72,.72,3);r=rn.uniform(.1,.165)
            if np.linalg.norm(q)<.74 and q[2]>-.25 and all(np.hypot(q[0]-c[0],q[1]-c[1])>r+cr+.07 for c,cr in C):C.append((q,r))
            elif rn.rand()<.003:break
        cols=np.array([rgbv(h) for h in('FFFFFF','FFD83A','FF9AD5')])
        sdf=lambda p:np.min([np.linalg.norm(p-c,axis=1)-r for c,r in C],0)
        return np.eye(3),sdf,lambda p:cols[np.argmin([np.linalg.norm(p-c,axis=1)-r for c,r in C],0)%3]
    if kind=='pandan':
        def sdf(p):
            x,y,z=p.T;r=np.hypot(x,y);a=np.arctan2(y,x)-5.2*r;s=2*pi/3;d=np.mod(a,s)-s/2;w=.21*(1-.55*r/.8)
            return np.maximum.reduce([r*np.abs(d)*.55-w*.55,r-.77,np.abs(z-.18*r)-.1])
        return _rot(-.42,.28,.4),sdf,lambda p:mixv('FFF25A','FFFFF0',smooth(.3,.55,np.hypot(p[:,0],p[:,1]))*0+smooth(.0,.03,.3-np.hypot(p[:,0],p[:,1])))
    if kind=='emas':
        sdf=lambda p:np.maximum(_star2(p[:,0],p[:,1],.76,.36)-.035,np.abs(p[:,2])-.2*np.clip(1-np.hypot(p[:,0],p[:,1])/.95,.15,1))
        return _rot(-.3,.25,.22),sdf,lambda p:mixv('FFF6B0','FFFFFF',smooth(.25,.1,np.hypot(p[:,0],p[:,1])))
    return None
BODY=dict(biru=('1673E6','7FD0FF'),hijau=('0E9E49','86F58F'),kuning=('F7B500','FFF27A'),merah=('F2736B','FFE0D2'),putih=('A9D3F0','F4FDFF'),teal=('0A9C9A','7DF7E6'),ungu=('7A35D6','D7A6FF'),
    pandan=('4E9A06','D6F93F'),emas=('C86F00','FFC93A'),coklat=('8A4515','F0A556'),jingga=('F4660A','FFC04A'),susu=('F3D9BC','FFF8EC'))
def marble(kind,size=384,rad=180,ss=3):
    n=size*ss;g=(np.arange(n)+.5)/ss;x=(g[None,:]-size/2)/rad*np.ones((n,1));y=(size/2-g[:,None])/rad*np.ones((1,n));r=np.hypot(x,y);ins=r<1
    X,Y=x[ins],y[ins];Z=np.sqrt(np.clip(1-X*X-Y*Y,0,1));N=np.stack([X,Y,Z],1);R2=np.hypot(X,Y)
    deep,lite=(rgbv(c) for c in BODY[kind])
    sun=_norm(np.array([-.55,.65,.55]))
    # the glass body: deep towards the upper left, light gathers at the lower right
    cau=np.exp(-(((X-.30)/.52)**2+((Y+.50)/.34)**2))
    t=np.clip(.30-.42*(-.55*X+.7*Y)-.1,0,1)*.75
    col=deep*(1-t[:,None])+lite*t[:,None]
    col=col*(1-.30*smooth(.55,.97,R2)*(1-cau))[:,None]
    col=col+(lite*1.08-col)*(cau*.95)[:,None]
    c=_core(kind)
    if c:
        pose,sdf,colf=c;eta=1/1.3;d=np.array([0,0,-1.])
        T=_norm(eta*d+(eta*Z-np.sqrt(1-eta*eta*(1-Z*Z)))[:,None]*N);L=-2*(N*T).sum(1)
        hit=np.zeros(len(X),bool);s=np.zeros(len(X));live=np.arange(len(X))
        for i in range(170):
            if not len(live):break
            q=(N[live]+T[live]*s[live,None])@pose;dist=sdf(q);h=dist<.002;hit[live[h]]=True;s[live]+=np.clip(dist*.5,.006,.05);live=live[~h&(s[live]<L[live])]
        H=np.where(hit)[0];q=(N[H]+T[H]*s[H,None])@pose;e=.012;nr=_norm(np.stack([sdf(q+v)-sdf(q-v) for v in np.eye(3)*e],1)+1e-9)@pose.T
        nr=np.where((nr*T[H]).sum(1,keepdims=True)>0,-nr,nr)
        lam=np.clip(nr@sun,0,1);half=_norm(sun+[0,0,1]);sp=np.clip(nr@half,0,1)**24
        depth=np.clip(s[H]/1.6,0,1)
        cc=colf(q)*(.80+.30*lam)[:,None]+sp[:,None]*.28
        cc=cc*(1-.2*depth[:,None])+deep*(.2*depth[:,None])
        col[H]=cc
    elif kind in('coklat','jingga','susu'):
        q=N@_rot(.6,.45,-.5)
        if kind=='coklat':
            u=q[:,1]+.04*np.sin(q[:,0]*5);k=sum(smooth(.035,0,np.abs(u-v)-w) for v,w in((.42,.085),(-.04,.13),(-.52,.07)));pc=rgbv('FFF0CE')
        elif kind=='jingga':
            q=N@_rot(1.05,.35,.2);a=np.arctan2(q[:,1],q[:,0])+2.3*q[:,2];w=np.sin(a*5);k=smooth(.15,.32,w);pc=rgbv('FFE23A')
        else:
            u=q[:,1]*6.8+1.9*np.sin(q[:,0]*3.1+q[:,2]*2)+vnoise(q,3.2,2)*2.2;k=smooth(.3,.6,np.sin(u));pc=mixv('D8763C','E99A8E',smooth(-.2,.3,q[:,0]))
        shade=(.82+.24*np.clip(N@sun,0,1))[:,None]
        if kind=='susu':col=rgbv('FFF4E2')*shade;col=col+(pc-col)*np.clip(k,0,1)[:,None]
        else:col=col+(pc*shade-col)*(np.clip(k,0,1)*.97)[:,None]
        col=col+(lite-col)*(cau*.45)[:,None]
    if kind in('biru','hijau','kuning'):
        rn=np.random.RandomState(dict(biru=1,hijau=5,kuning=9)[kind])
        for bx,by,br in((.18,.12,.075),(-.22,-.3,.05),(.42,-.02,.038),(-.05,.34,.03)):
            d=np.hypot(X-bx,Y-by)/br;ring=smooth(.55,.85,d)*smooth(1.15,.9,d)*np.clip(.6+.6*(-(Y-by)+(X-bx))/br,0,1);col=col+(1-col)*(ring*.8+smooth(.4,.0,np.hypot(X-bx+br*.35,Y-by-br*.35)/br)*.7)[:,None]
    # surface: thin bright rim, one soft window of light, a faint sky reflection low left
    fr=smooth(.86,.99,R2);rimc=lite*.45+.55
    col=col+(rimc-col)*(fr*(.30+.55*np.clip((X*.6-Y*.8),0,1)+.35*np.clip((-X*.6+Y*.8),0,1)))[:,None]
    col=col*(1-.22*smooth(.975,1.,R2))[:,None]
    ca,sa=math.cos(.7),math.sin(.7);u=(X+.40)*ca+(Y-.48)*sa;v=-(X+.40)*sa+(Y-.48)*ca
    hl=smooth(1.35,.55,np.hypot(u/.25,v/.15))*.93
    col=col+(1-col)*hl[:,None]
    low=smooth(.7,.8,R2)*smooth(.93,.84,R2)*smooth(.4,.95,(-X*.75-Y*.66)/np.maximum(R2,1e-3))*.35
    col=col+(1-col)*low[:,None]
    a=np.zeros((n,n,4),np.float32);a[ins,:3]=np.clip(col,0,1);a[ins,3]=1
    return resize(a,size,size)
MARBLES='biru hijau kuning merah putih jingga teal ungu pandan emas coklat susu'.split()
for k in MARBLES:globals()['klr_marble_'+k]=(lambda k=k:save('klr_marble_'+k,marble(k),90))

def _klr_bg(name,W,H):
    scene(sky=.85,sun=3.6,soft=.3)
    ground('DDA06A',W,H,cl=.4)
    rim=clay('A96B42',rough=.7,sss=0)
    for y in(5,H-5):box(P(W/2,y,W,H,.04),(W/100+.3,.16,.16),rim,bev=.07)
    for x in(5,W-5):box(P(x,H/2,W,H,.04),(.16,H/100+.3,.16),rim,bev=.07)
    g1,g2,rib=leafm('2E9E55'),leafm('55BB52'),leafm('A8DC7A')
    def L(x,y,ex,ey,wd,m):
        d=(ex-x,-(ey-y));leaf(P(x,y,W,H,.09),math.hypot(*d)/100,wd/100,math.atan2(d[1],d[0]),m,rib=rib,tilt=.04)
    L(8,8,143,93,56,g1);L(16,20,94,143,50,g2);L(20,4,112,30,34,g2)
    L(W-6,8,W-126,101,52,g1);L(W-4,22,W-62,122,34,g2)
    for x,y,r,c in((52,H-52,30,'C8875E'),(96,H-42,17,'F6E6CC'),(W-58,H-55,33,'B9764F'),(W-104,H-47,19,'E8957A')):pebble(P(x,y,W,H),r/100,c)
    a=top(W,H,ss=2);save(name,tolum(a,oldlum(name)*1.035),86)
def klr_bg_land():_klr_bg('klr_bg_land',1280,800)
def klr_bg_port():_klr_bg('klr_bg_port',800,1280)

def klr_tile():
    W=512;scene(sky=.8,sun=4.,soft=.15);ground('E0955A',W,W,cl=.8)
    pts=[(1.82*math.cos(t),1.82*math.sin(t),.06) for t in np.linspace(0,2*pi,49)[:-1]]
    tube(pts,.12,clay('FFF3DA',clay=1.3,rough=.7,sss=0,emit=.22),cyclic=True,n=4)
    for x,y,r,c in((-2.15,1.9,.13,'B9764F'),(-1.9,2.12,.07,'F6E6CC'),(2.12,-1.95,.11,'C8875E')):pebble((x,y),r,c)
    g1=leafm('2E9E55')
    for a_,L in((-.25,.75),(-1.25,.65)):leaf((-2.5,2.45,.05),L,L*.45,a_,g1,rib=leafm('A8DC7A'))
    bg=tolum(top(W,W,ss=2),152)
    W*=2;yy,xx=np.mgrid[0:W,0:W].astype(np.float32)
    for k,cx,cy,d in(('merah',185,190,128),('biru',322,168,122),('kuning',258,285,140),('putih',136,315,112),('ungu',377,297,116),('hijau',262,392,108),('teal',428,90,96)):
        cx*=2;cy*=2;d*=2;R=d/2
        sh=np.exp(-((((xx-cx-R*.28)/(R*.98))**2+((yy-cy-R*.42)/(R*.86))**2))**2.2);bg=bg*(1-.42*sh[...,None]*(1-rgbv('5A2A10')*.6))
        ca=np.exp(-(((xx-cx-R*.55)/(R*.36))**2+((yy-cy-R*.92)/(R*.2))**2));bg=bg+(rgbv(BODY[k][1])-bg)*(ca*.6)[...,None]
        m=marble(k,d,R,ss=4);x0,y0=round(cx-R),round(cy-R);bg[y0:y0+d,x0:x0+d]=over(bg[y0:y0+d,x0:x0+d],m)
    save('klr_tile',bg,90)

# ================================================================ engklek
def egk_flower():
    scene(sky=.6,sun=3.0);frangipani(r=1.,rot=1.35);a=render(768,768,el=90,pad=.02,ss=1);save('egk_flower',fit_box(a,'egk_flower',384),90)
def _oval(rx,ry,n=72,k=0.,p=2.2):
    t=np.arange(n)/n*2*pi;c,s=np.cos(t),np.sin(t);return list(zip(rx*np.sign(c)*np.abs(c)**(2/p)*(1+k*s),ry*np.sign(s)*np.abs(s)**(2/p)))
def gaco_batu_obj(g=None):
    m=vmat(rough=.42,clay=.8,coat=.25,tx='plastered_wall',scale=1.4,bump=.5)
    o=ball((0,0,.3),1.,m,sc=(1,1,1),seg=128,parent=g)
    d=o.data;v=np.empty(len(d.vertices)*3,np.float32);d.vertices.foreach_get('co',v);v=v.reshape(-1,3);v=v*np.array([.83,1.02,.46])*(1+.035*vnoise(v,2.2,3))[:,None];d.vertices.foreach_set('co',v.ravel().astype(np.float32))
    def col(q):
        u=q[:,1]-.55*q[:,0]+.07*np.sin(q[:,0]*6)+.04*vnoise(q,7,1)
        c=mixv('3F77AE','6FA8D6',smooth(-.5,.5,vnoise(q,3.1,5)*1.6))
        w=smooth(.03,0,np.abs(u+.22)-.085)+smooth(.02,0,np.abs(u+.46)-.028);c=c+(rgbv('F3F8FA')-c)*np.clip(w,0,1)[:,None]
        sp=smooth(.62,.8,vnoise(q,23,8));return c+(rgbv('D7ECF8')-c)*sp[:,None]*.8
    vcol(o,col)
def egk_gaco_batu():
    scene(sky=.8,sun=4.);gaco_batu_obj();a=render(768,768,el=90,pad=.04,ss=1);save('egk_gaco_batu',fit_box(a,'egk_gaco_batu',384),90)
def gaco_genteng_obj(g=None):
    pts=curve([(-.96,-.7),(-.3,-.9),(.45,-.82),(1.0,-.6),(.93,-.18),(.5,.42),(.17,.92),(-.14,.93),(-.45,.55),(-.82,-.05),(-1.03,-.45),(-.96,-.7)],8)[:-1]
    m=clay('E0602F',clay=1.6,rough=.75,sss=.05,tx='plastered_wall',scale=1.1,mix=.55,bump=.8)
    plate([tuple(p) for p in pts],.34,m,bev=.14,flat=True,loc=(0,0,.17),parent=g)
    r=clay('F57F45',clay=1.2,rough=.7)
    for p_ in(((-.66,-.5),(-.34,-.02),(-.08,.6)),((-.16,-.66),(.12,-.14),(.22,.42)),((.42,-.6),(.6,-.4),(.68,-.24))):tube([(x,y,.34) for x,y in p_],[.06,.095,.06],r,parent=g)
    rn=np.random.RandomState(3)
    for x,y in((-.62,.0),(.66,-.64),(-.68,-.66),(.34,.3)):ball((x,y,.335),.035+.02*rn.rand(),clay('A8391C'),parent=g,sc=(1,1,.5))
def egk_gaco_genteng():
    scene(sky=.8,sun=4.);gaco_genteng_obj();a=render(768,768,el=90,pad=.04,ss=1);save('egk_gaco_genteng',fit_box(a,'egk_gaco_genteng',384),90)
def gaco_keramik_obj(g=None):
    glaze=lambda c:M('gl',c,clay=.5,rough=.16,coat=.6,spec=.6,tx='plastered_wall',scale=.9,mix=.25,bump=.1)
    plate(rrect(2.,2.,.36),.4,glaze('0E7A68'),bev=.16,flat=True,loc=(0,0,.2),parent=g)
    tube([(x,y,.41) for x,y in rrect(1.6,1.6,.22,10)],.065,glaze('2FB59A'),cyclic=True,n=0,parent=g)
    cr=clay('FFF0C9',clay=.6,rough=.3,coat=.4)
    q=group(loc=(-.45,-.45,.44),rot=(0,0,pi/4),parent=g);o=puff(petal_outline(1.34,.8,point=True),.2,cr,rot=(-pi/2,0,0),parent=q)
    v=glaze('16907A');tube([(-.14,0,.06),(.2,0,.11),(.7,0,.12),(1.12,0,.08)],[.05,.042,.034,.016],v,parent=q)
    for x in(.34,.62,.88):
        for s in(-1,1):tube([(x,0,.115),(x+.14,s*.13,.105),(x+.24,s*(.24 if x<.8 else .17),.075)],[.028,.022,.012],v,parent=q)
    tube([(-.02,0,.08),(-.2,-.0,.06)],.055,cr,parent=q)
def egk_gaco_keramik():
    scene(sky=.8,sun=3.8);gaco_keramik_obj();a=render(768,768,el=90,pad=.04,ss=1);save('egk_gaco_keramik',fit_box(a,'egk_gaco_keramik',384),90)

def sandal_obj(g=None):
    half=[(0,-1.62),(.42,-1.5),(.55,-1.1),(.47,-.4),(.58,.3),(.7,.9),(.58,1.4),(.2,1.62),(-.25,1.6),(-.6,1.3),(-.68,.7),(-.55,0),(-.52,-.7),(-.5,-1.3),(-.3,-1.56),(0,-1.62)]
    pts=[tuple(p) for p in curve(half,8)[:-1]]
    plate([(x*1.07,y*1.025) for x,y in pts],.2,clay('F08A12',clay=.7,rough=.5),bev=.09,flat=True,loc=(0,0,.1),parent=g)
    y_=clay('FFC400',clay=.8,rough=.45);plate(pts,.24,y_,bev=.11,flat=True,loc=(0,0,.27),parent=g)
    dm=clay('F2AE0C',rough=.5)
    for row,(yy,n) in enumerate(((-.82,3),(-1.02,3),(-1.22,3))):
        for i in range(n):ball(((i-1)*.2+.01,yy,.39),.055,dm,parent=g,sc=(1,1,.4))
    b=clay('1F6FD6',clay=.6,rough=.32,coat=.3)
    post=(.04,.98)
    for end,mid in(((-.6,.06),(-.4,.66)),((.52,.0),(.42,.6))):
        tube([(post[0],post[1],.55),(mid[0],mid[1],.72),(end[0],end[1],.4)],[.12,.16,.12],b,parent=g)
        ball((end[0],end[1],.39),.14,b,parent=g,sc=(1,1,.55))
    cyl((post[0],post[1],.34),.11,.24,b,parent=g);ball((post[0],post[1],.56),.15,b,parent=g,sc=(1,1,.65))
def egk_sandal():
    scene(sky=.7,sun=2.9,soft=.3);sandal_obj();a=render(1024,1024,el=90,pad=.02,ss=1);save('egk_sandal',fit_box(a,'egk_sandal',512),90)

def egk_house():
    reset(spp=SPP,threads=TH)
    wall=paper('FFF0D2',mix=.55,bump=.5,clay=.8)
    box((0,0,.66),(1.9,1.35,1.32),wall,bev=.1)
    box((0,0,.06),(2.02,1.46,.16),stone('C9A27A'),bev=.06)
    for s in(-1,1):   # gable walls
        g=group(loc=(s*.9,0,1.28),rot=(0,0,pi/2));plate([(-.66,0),(.66,0),(0,.72)],.14,wall,bev=.04,parent=g)
    ridge=2.2;eave=1.24;dp=.92;tc=[clay(c,rough=.55,sss=0) for c in('E2582C','EE6C34','D74C28')]
    ang=math.atan2(ridge-eave,dp);sl=math.hypot(dp,ridge-eave)
    for s in(-1,1):
        q=group(loc=(0,0,ridge),rot=(-s*ang,0,0))
        box((0,s*sl/2,-.03),(2.24,sl,.1),tc[2],bev=.03,parent=q)
        for row in range(4):
            y=s*(sl-.02-row*sl/4)
            for i in range(8 if row%2==0 else 7):
                x=-.98+(i+(row%2)*.5)*.28;tube([(x,y,.06),(x,y-s*sl/4*1.12,.035)],[.135,.125],tc[(i+row*2)%3],n=2,parent=q)
    tube([(-1.14,0,ridge+.06),(1.14,0,ridge+.06)],.12,clay('B83C1E'),n=0)
    for x in(-1.14,1.14):ball((x,0,ridge+.06),.13,clay('B83C1E'))
    arch=lambda w,h:[(-w,0),(w,0)]+[(w*math.cos(a),h+w*math.sin(a)) for a in np.linspace(0,pi,20)]
    plate(arch(.37,.52),.12,stone('E7B98A'),bev=.04,loc=(.0,-.69,.14))
    plate(arch(.28,.52),.12,wood('A4602E'),bev=.03,loc=(0,-.74,.12))
    for x in(-.093,.093):box((x,-.805,.5),(.018,.02,.7),M('gap','5A3018',rough=.8),bev=0)
    ball((.16,-.82,.48),.055,gold())
    box((0,-.87,.07),(.8,.34,.14),stone('D9B48C'),bev=.05)
    pot=clay('2A9D8F',coat=.3)
    for x in(-.66,.66):
        cyl((x,-.82,.12),.13,.24,pot,r2=.18)
        for dx,dz,r in((0,.5,.17),(-.11,.42,.12),(.11,.42,.12)):ball((x+dx,-.82,dz),r,leafm('3E9B52'))
        for dx,dz in((-.08,.58),(.09,.5),(0,.42)):ball((x+dx,-.99,dz),.05,clay('FF7BA5'))
    cyl((0,0,ridge+.1),.07,.3,gold())
    puff(star(.4,.2,soft=.2),.22,gold('FFC93A',rough=.25),loc=(0,0,ridge+.72))
    a=render(1024,1024,el=16,az=-24,pad=.03,ss=1);save('egk_house',fit_box(a,'egk_house',512),90)

def bamboo_tray(c,R):
    """round woven tray (tampah)"""
    g=group(loc=c);m=[wood('E8B96B',mix=.5),wood('C98E45',mix=.5),wood('F2CC82',mix=.5)]
    cyl((0,0,0),R,.05,wood('9A6630'),parent=g)
    s=.2
    n=int(R/s)+1
    for i in range(-n,n+1):
        for j in range(-n,n+1):
            x,y=i*s,j*s
            if math.hypot(x,y)>R-.08:continue
            h=((i+j)//2)%2==0;box((x,y,.07+(.012 if (i+j)%2 else 0)),(s*1.05,s*.62,.06) if h else (s*.62,s*1.05,.06),m[0 if h else 1],bev=.025,parent=g)
    for r,z,w,mm in((R,.12,.11,m[2]),(R-.13,.11,.06,m[1])):tube([(r*math.cos(t),r*math.sin(t),z) for t in np.linspace(0,2*pi,65)[:-1]],w,mm,cyclic=True,n=0,parent=g)
    for i in range(16):
        t=i*2*pi/16;tube([((R-.17)*math.cos(t),(R-.17)*math.sin(t),.2),(R*math.cos(t),R*math.sin(t),.24),((R+.13)*math.cos(t),(R+.13)*math.sin(t),.1)],.035,m[1],parent=g)

def whites(a):
    """the flowers stay white although the ground is kept dark: lift only pale pixels"""
    hi=a.max(2);sat=(hi-a.min(2))/np.maximum(hi,1e-3);m=smooth(.42,.25,sat)*smooth(.45,.65,hi);return a+(1-a)*(m*.55)[...,None]
def _egk_bg(name,W,H):
    scene(sky=.8,sun=3.8,soft=.12)
    ground('AE7048',W,H,cl=1.)
    land=W>H;Q=lambda x,y,z=0:P(x,y,W,H,z)
    rn=np.random.RandomState(7 if land else 11)
    def T(x,y,r,s):tuft(Q(x,y),r/100,s)
    def F(x,y,r,rot):frangipani(Q(x,y,.03),r/100,rot)
    if land:
        for i,(x,y,r) in enumerate(((0,14,52),(55,22,60),(122,26,56),(198,36,38),(6,62,40),(1092,20,56),(1176,22,50),(1244,30,70),(1278,70,36),(1260,180,34),(1036,42,20),(22,652,36),(8,766,60),(72,780,48),(142,784,52),(216,776,46),(1086,780,48),(1030,786,24))):T(x,y,r,i)
        for x,y,r,a in((73,103,30,.3),(1172,88,31,1.4),(1235,112,32,2.6),(53,712,33,.9),(114,716,27,2.2),(1133,730,31,.1)):F(x,y,r,a)
        bamboo_tray(Q(1292,752),1.14);pebble(Q(1011,772),.13,'D9B38C')
    else:
        for i,(x,y,r) in enumerate(((16,28,62),(62,52,34),(126,4,56),(192,22,40),(14,96,50),(722,24,58),(786,30,48),(752,116,36),(794,92,40),(8,1192,40),(68,1232,62),(130,1256,42),(774,1190,52))):T(x,y,r,i)
        for x,y,r,a in((108,98,38,.5),(679,83,39,2.1)):F(x,y,r,a)
        bamboo_tray(Q(518,-38),1.36)
    dry=clay('D9A13A',rough=.6)
    for x,y,a in(((60,165,.7),(42,1154,-.5),(124,1192,1.9),(692,1204,.6)) if not land else ((180,110,.7),(1150,700,2.4),(250,730,-.4))):leaf(Q(x,y,.03),.42,.22,a,dry,rib=clay('A97322'))
    for i in range(70):
        e=rn.rand()<.5;x=rn.uniform(0,W) if e else (rn.uniform(0,70) if rn.rand()<.5 else rn.uniform(W-70,W));y=(rn.uniform(0,60) if rn.rand()<.5 else rn.uniform(H-70,H)) if e else rn.uniform(0,H)
        pebble(Q(x,y),rn.uniform(.02,.055),['9A5A32','D9A070','B87448'][i%3],rot=rn.rand()*3)
    a=top(W,H,ss=2)
    # soft shadow of leaves in the upper left
    yy,xx=np.mgrid[0:H,0:W].astype(np.float32);m=Image.new('L',(W,H),0)
    from PIL import ImageDraw
    d=ImageDraw.Draw(m)
    for cx,cy,ang,L in((40,20,.5,190),(20,60,1.1,170),(90,0,.9,200),(160,0,1.45,130),(0,130,.25,160)):
        for k in range(1,6):
            px,py=cx+math.cos(ang)*L*k/5,cy+math.sin(ang)*L*k/5
            for s in(-1,1):
                a2=ang+s*.8;pts=[(px+x*math.cos(a2)-y*math.sin(a2),py+x*math.sin(a2)+y*math.cos(a2)) for x,y in petal_outline(62,24,point=True)];d.polygon(pts,fill=255)
    sh=farr(m.filter(ImageFilter.GaussianBlur(7)).resize((W*2,H*2),Image.BICUBIC));rgb=a[...,:3]*(1-.17*sh[...,None])
    save(name,whites(tolum(rgb,oldlum(name)*1.01)),86)
def egk_bg_land():_egk_bg('egk_bg_land',1280,800)
def egk_bg_port():_egk_bg('egk_bg_port',800,1280)

def egk_tile():
    W=512;scene(sky=.8,sun=4.,soft=.1);ground('B96C40',W,W,cl=.9)
    g=group(loc=(-.22,-.02,0),rot=(0,0,.1))
    chalk=clay('FFF8E6',clay=1.6,rough=.85,sss=0,tx='plastered_wall',scale=2,mix=.3,bump=.5)
    h=.66;w=.98;y0=-2.22
    cells=[(0,0),(0,1),(-.5,2),(.5,2),(0,3),(-.5,4),(.5,4)]
    for (cx,row),c in zip(cells,('F2645A','FFC527','3FAE6A','3B8FE0','F2645A','3FAE6A','FFC527')):
        x,y=cx*w,y0+(row+.5)*h
        plate(rrect(w-.06,h-.06,.08),.05,clay(c,clay=1.2,rough=.85,sss=0),bev=.015,flat=True,loc=(x,y,.015),parent=g)
        tube([(x+a,y+b,.06) for a,b in rrect(w,h,.07,6)],.042,chalk,cyclic=True,n=0,parent=g)
    ty=y0+5*h;semi=[(w*math.cos(t),ty+.86*math.sin(t)) for t in np.linspace(0,pi,30)]
    plate([(x*.96,ty+.03+(y-ty)*.94) for x,y in semi],.05,clay('9C7BF2',clay=1.2,rough=.85,sss=0),bev=.015,flat=True,loc=(0,0,.015),parent=g)
    tube([(x,y,.06) for x,y in semi],.045,chalk,cyclic=True,n=0,parent=g)
    puff(star(.3,.15,soft=.2),.14,clay('FFF3C4'),rot=(-pi/2,0,0),loc=(0,ty+.38,.1),parent=g)
    q=group(loc=(0,y0+1.5*h,.05),sc=.29,rot=(0,0,-.3),parent=g);gaco_genteng_obj(q)
    for x,y,r in((1.38,-1.3,.38),(1.93,-1.55,.38)):
        q=group(loc=(x,y,.02),sc=r,rot=(0,0,-.1 if x<1.7 else -.25));sandal_obj(q)
        if x>1.7:q.scale=(-r,r,r)
    frangipani((-1.82,.55,.04),.55,.4);frangipani((1.72,1.55,.04),.46,2.);frangipani((-1.68,-.28,.04),.3,1.3)
    q=group(loc=(1.62,.35,.02),sc=.34,rot=(0,0,.35));gaco_keramik_obj(q)
    for a_ in(.3,1.5,2.5):leaf((-2.5,-2.45,.04),.75,.28,a_*.62,leafm('2E9E55'),rib=leafm('A8DC7A'))
    for x,y,r,c in((-1.75,1.85,.12,'D9A070'),(-1.5,2.0,.07,'F2D2A8'),(2.1,-.55,.08,'8E4C28')):pebble((x,y),r,c)
    a=top(W,W,ss=2);save('egk_tile',tolum(a,oldlum('egk_tile')*1.04),88)

# ================================================================ layangan
def sky_grad(W,H,stops):
    y=(np.arange(H)+.5)/H;f=[s[0] for s in stops];c=np.stack([np.interp(y,f,[rgbv(s[1])[i] for s in stops]) for i in range(3)],1)
    return np.repeat(c[:,None,:],W,1).astype(np.float32)
SKY_PADANG=[(0,'9DC9E4'),(.1,'A5CDE4'),(.2,'ACCFE3'),(.4,'BDD5E1'),(.6,'CCD8DD'),(.75,'D7DBDC'),(.86,'DBDCD7'),(1,'DCDDD8')]
SKY_PANTAI=[(0,'AAC5D5'),(.1,'B1C6D3'),(.2,'BDC7CF'),(.3,'C7C8CC'),(.4,'CFCBCA'),(.5,'D5CAC5'),(.6,'DCCDC4'),(.7,'DECEC1'),(.8,'E1CFC1'),(1,'E1CFC1')]
SKY_SENJA=[(0,'959AC4'),(.1,'9F9DC4'),(.2,'A9A1C4'),(.3,'B3A5C3'),(.4,'BAABC0'),(.5,'C4AFBF'),(.6,'CBB3BD'),(.7,'D2B6B9'),(.8,'D7BBB4'),(1,'D7BBB2')]
def felt(col,**k):return M('felt',col,**{**dict(tx='rough_linen',scale=.9,mix=.3,bump=.5,rough=.9,sheen=.25,spec=.1,clay=.8),**k})
class Land:
    """front view of W x H px; at depth d the same pixel rules hold"""
    def __init__(s,W,H):s.W,s.H=W,H;s.D=W/100*85/36
    def p(s,x,y,d=0):k=(s.D+d)/s.D;return((x-s.W/2)/100*k,d,(s.H/2-y)/100*k+s.H/200)
    def hill(s,xs,ys,d,m,thick=.9):
        """rounded ridge through the px points, down to below the frame"""
        c=curve(list(zip(xs,ys)),16);pts=[(s.p(x,y,d)[0],s.p(x,y,d)[2]) for x,y in c];b=s.p(0,s.H+80,d)[2]
        plate(pts+[(pts[-1][0],b),(pts[0][0],b)],thick,m,bev=.3,loc=(0,d,0))
    def tree(s,x,y,h,d,col,trunk='8A5630'):
        r=h/100*.36;c=s.p(x,y,d);cyl((c[0],d,c[2]-.06),h/100*.085,h/100*.55,clay(trunk),bev=.02)
        m=felt(col,scale=3,clay=1.2)
        for dx,dz,k in((0,1.75,1.),(-.62,1.3,.7),(.62,1.3,.7)):ball((c[0]+dx*r,d-.03*(k<1),c[2]+dz*r),r*k,m)
    def shoot(s):
        return render(s.W,s.H,el=0,at=(0,0,s.H/200),dist=s.D,ss=2)
def land_scene(**k):reset(spp=SPP,threads=TH,sun_dir=(.7,.9,-.8),sky=.8,sun=3.6,soft=.2,**k)
def compose(name,sky,land,q=88,soft=None):
    out=over(sky_grad(land.shape[1],land.shape[0],sky),land)
    n=np.random.RandomState(1).rand(*out.shape[:2]).astype(np.float32)-.5;out=out+n[...,None]/255*.9
    save(name,out,q)
def _padang(name,W,H):
    land_scene();L=Land(W,H);port=H>W
    y=lambda f:f*H
    if not port:
        L.hill([-60,120,300,470,640,830,1010,1150,1340],[y(.875),y(.842),y(.872),y(.905),y(.872),y(.838),y(.85),y(.885),y(.87)],2.2,felt('A9D56B'))
        L.hill([-60,160,420,640,860,1100,1340],[y(.90),y(.915),y(.878),y(.90),y(.93),y(.888),y(.905)],1.1,felt('7DC257'))
        L.hill([-60,200,450,700,950,1200,1340],[y(.958),y(.935),y(.965),y(.94),y(.962),y(.945),y(.95)],0,felt('55A845'))
        trees=((70,.862,44,2.1),(128,.852,58,2.1),(836,.846,40,2.1),(1092,.868,56,2.1),(1140,.884,36,1.8),(468,.882,46,1.0),(1222,.90,50,1.0),(40,.955,62,-.05),(1246,.956,58,-.05))
    else:
        L.hill([-60,80,230,400,560,700,870],[y(.915),y(.895),y(.915),y(.935),y(.91),y(.893),y(.905)],2.2,felt('A9D56B'))
        L.hill([-60,130,330,520,690,870],[y(.935),y(.95),y(.922),y(.936),y(.955),y(.93)],1.1,felt('7DC257'))
        L.hill([-60,150,370,590,760,870],[y(.975),y(.96),y(.978),y(.962),y(.977),y(.97)],0,felt('55A845'))
        trees=((62,.906,40,2.1),(112,.899,52,2.1),(712,.90,44,2.1),(326,.928,42,1.0),(748,.943,48,1.0),(48,.975,54,-.05))
    for i,(x,f,h,d) in enumerate(trees):L.tree(x,y(f)+4,h,d-.45 if d>0 else d,['2F9150','43A24C','27805A'][i%3])
    compose(name,SKY_PADANG,L.shoot(),90)
def lyg_bg_land():_padang('lyg_bg_land',1280,800)
def lyg_bg_port():_padang('lyg_bg_port',800,1280)
def palm(L,x,y,h,d,lean):
    pts=[L.p(x+lean*h*t*t*.55,y-h*t,d) for t in np.linspace(0,1,9)]
    tube(pts,np.linspace(.13,.075,9),clay('A9713C',clay=1.2))
    ball(L.p(x,y+4,d-.05),.3,felt('F2CB80',mix=.22),sc=(1.35,.8,.42))
    for i in range(1,8):p=pts[i];ball((p[0],p[1],p[2]),.145-.008*i,clay('94602F'),sc=(1,1,.35))
    tx,ty=x+lean*h*.55,y-h;c=L.p(tx,ty,d-.1)
    ms=[leafm('2E9E55'),leafm('46B257')]
    for i,(ang,ln,droop) in enumerate(((.05,1.,.55),(.75,.95,.45),(1.57,.7,.15),(2.35,.95,.45),(3.1,1.,.55),(3.75,.8,.35),(5.7,.8,.35))):
        R=h/100*.5*ln;ux,uz=math.cos(ang),math.sin(ang);P_=[(R*t*ux,R*(t*uz-droop*t*t*1.3)) for t in np.linspace(0,1,14)]
        w=[R*.17*math.sin(pi*min(.08+t*.92,1))**.7 for t in np.linspace(0,1,14)];up,dn=[],[]
        for k,(px,pz) in enumerate(P_):
            a,b=P_[max(k-1,0)],P_[min(k+1,13)];tx_,tz_=b[0]-a[0],b[1]-a[1];n=math.hypot(tx_,tz_);nx,nz=-tz_/n,tx_/n;j=.78 if k%2 else 1.
            up.append((px+nx*w[k]*j,pz+nz*w[k]*j));dn.append((px-nx*w[k]*j,pz-nz*w[k]*j))
        plate(up+dn[::-1][1:-1],.12,ms[i%2],bev=.05,loc=(c[0],c[1]-.03*i,c[2]))
        tube([(c[0]+px,c[1]-.03*i-.07,c[2]+pz) for px,pz in P_[:-1:2]],.022,leafm('A8DC7A'))
    for dx,dz in((-.13,-.14),(.13,-.15),(0,-.22)):ball((c[0]+dx,c[1]-.35,c[2]+dz),.12,clay('8A5A22'))
def lyg_bg_pantai_land():
    W,H=1280,800;land_scene();L=Land(W,H);y=lambda f:f*H
    L.hill([-60,90,170,280,330],[y(.845),y(.822),y(.842),y(.872),y(.9)],3.,felt('7DC257'))
    L.hill([950,1010,1120,1200,1340],[y(.9),y(.872),y(.838),y(.828),y(.85)],3.,felt('7DC257'))
    L.hill([-60,320,640,960,1340],[y(.857)]*5,2.,M('sea','35B5BE',clay=.6,rough=.3,coat=.3),thick=.4)
    foam=clay('F4FFFF',rough=.6)
    for f,cl,dd,amp,off in((.877,'5CCBCB',1.8,3,0),(.897,'2AA7B8',1.6,3.5,80)):
        xs=np.arange(-80+off%160,1380,80);ys=[y(f)+(amp if i%2 else -amp) for i in range(len(xs))]
        L.hill(list(xs),ys,dd,M('sea2',cl,clay=.4,rough=.35,coat=.3),thick=.2)
    xs=[-60,140,330,520,720,900,1100,1340];ys=[y(f) for f in(.915,.928,.912,.93,.914,.928,.91,.924)]
    c=curve(list(zip(xs,ys)),12);tube([L.p(a,b-1,.8) for a,b in c],.055,foam,n=0)
    L.hill(xs,ys,.8,felt('F6D595',mix=.22))
    L.hill([-60,260,560,840,1080,1340],[y(.965),y(.952),y(.972),y(.955),y(.968),y(.95)],0,felt('EFC67E',mix=.22))
    palm(L,66,y(.945),205,-.2,.35);palm(L,1226,y(.93),172,-.2,-.4);palm(L,1092,y(.892),100,.3,.2)
    sc=clay('FF8A70')
    for x,f in((230,.962),(905,.975),(690,.955)):puff(star(.15,.075,soft=.25),.1,sc,loc=L.p(x,y(f),-.45))
    for x,f,cl in((420,.97,'FFFFFF'),(1040,.958,'F7B7A3'),(160,.985,'FFF1CF')):ball(L.p(x,y(f),-.45),.085,clay(cl),sc=(1.3,.7,.75))
    compose('lyg_bg_pantai_land',SKY_PANTAI,L.shoot(),90)
def lyg_bg_senja_land():
    W,H=1280,800;land_scene(sun_col=(1,.82,.68));L=Land(W,H);y=lambda f:f*H
    L.hill([-60,150,330,520,700,880,1060,1340],[y(.875),y(.845),y(.87),y(.892),y(.868),y(.838),y(.855),y(.88)],2.2,felt('A88FC4'))
    L.hill([-60,200,430,660,900,1100,1340],[y(.90),y(.915),y(.884),y(.91),y(.928),y(.895),y(.905)],1.1,felt('72609C'))
    L.hill([-60,220,470,720,960,1200,1340],[y(.952),y(.93),y(.962),y(.938),y(.958),y(.94),y(.945)],0,felt('43667A'))
    for i,(x,f,h,d) in enumerate(((96,.861,46,1.75),(150,.853,60,1.75),(958,.855,42,1.75),(1012,.848,56,1.75),(520,.899,44,.65),(1180,.90,52,.65),(52,.945,66,-.05),(98,.946,44,-.05),(1228,.945,62,-.05))):
        L.tree(x,y(f)+4,h,d,['2F4F63','3B5570','4A4A78'][i%3],'4A3450')
    lamp=light('FFD27A',2.2)
    for x,f in((330,.93),(372,.938),(846,.944)):ball(L.p(x,y(f),-.55),.045,lamp)
    compose('lyg_bg_senja_land',SKY_SENJA,L.shoot(),90)

def cloud_obj(balls,parent=None,name='cloud'):
    """one soft lump of clay from balls (x,z,r)"""
    V=[];F=[];n=0
    for x,z,r in balls:
        th=np.linspace(0,pi,17);ph=np.arange(32)/32*2*pi
        v=[(x+r*math.sin(t)*math.cos(p),r*math.sin(t)*math.sin(p)*.8,z-r*math.cos(t)) for t in th for p in ph]
        F+=[(n+i*32+j,n+i*32+(j+1)%32,n+(i+1)*32+(j+1)%32,n+(i+1)*32+j) for i in range(16) for j in range(32)];V+=v;n+=len(v)
    o=mesh(V,F,vmat(rough=.6,clay=.45,sheen=.2),parent=parent,bev=0)
    bpy.context.view_layer.objects.active=o;r=o.modifiers.new('r','REMESH');r.mode='VOXEL';r.voxel_size=.045;r.use_smooth_shade=True
    s=o.modifiers.new('s','SMOOTH');s.factor=.8;s.iterations=8
    d=bpy.data.meshes.new_from_object(o.evaluated_get(bpy.context.evaluated_depsgraph_get()));o.modifiers.clear();m=o.data.materials[0];o.data=d;d.materials.clear();d.materials.append(m)
    lo=min(z-r for x,z,r in balls);hi=max(z+r for x,z,r in balls)
    vcol(o,lambda v:mixv('A9CFF5','FFFFFF',smooth(.0,.62,(v[:,2]-lo)/(hi-lo))));return o
CLOUD=[(-1.5,.45,.45),(-.9,.75,.68),(0,1.02,.95),(.9,.78,.74),(1.55,.46,.46),(-.4,.42,.55),(.45,.42,.55),(-1.0,.38,.45),(1.1,.38,.42)]
def cloud_scene():reset(spp=SPP,threads=TH,sky=1.15,sun=2.8,sun_dir=(.6,.8,-1.2),sun_col=(1,.96,.9),soft=.4)
def lyg_cloud_soft():
    cloud_scene();cloud_obj(CLOUD);a=render(1536,768,el=4,pad=.02,ss=1)
    ob=(19,0,237,109);al=im8(a[...,3]).point(lambda v:255 if v>8 else 0).getbbox();out=np.zeros((384,768,4),np.float32);out[0:327,57:711]=resize(a[al[1]:al[3],al[0]:al[2]],654,327)
    out[...,:3]=1-(1-out[...,:3])*.82;save('lyg_cloud_soft',out,90)

def lyg_pinwheel():
    reset(spp=SPP,threads=TH,sun_dir=(.35,1,-.55),sky=.9,sun=3.6,soft=.4)
    cols=(('F04E3E','FF9C8C'),('FFC617','FFE585'),('2F86DD','8CC4F5'),('36A85F','93DCA4'))
    for i,(c,c2) in enumerate(cols):
        g=group(rot=(0,i*pi/2,0))
        # sail: flat paper with the outer corner folded back to the middle
        plate([(0,0),(.04,1.5),(.34,1.46),(1.02,.72),(.98,.55)],.12,paint(c,wear=.35,mix=.45,scale=.8),bev=.05,parent=g,loc=(0,0,0))
        plate([(0,0),(.04,1.5),(.62,.62)],.12,paint(c2,wear=.2,mix=.4,scale=.8),bev=.05,parent=g,loc=(0,-.14,0))
    w=wood('B9752F');cyl((0,-.18,0),.33,.2,w,rot=(pi/2,0,0),bev=.07);ball((0,-.4,0),.15,gold(),sc=(1,.7,1))
    a=render(1024,1024,el=0,at=(0,0,0),dist=4.2*85/36,ss=1);save('lyg_pinwheel',fit_box(a,'lyg_pinwheel',384,keep_center=True),90)

def lyg_ring_pita():
    reset(spp=SPP,threads=TH,sun_dir=(.5,1,-.8),sky=.85,sun=3.8,soft=.25)
    # 100 px = 1 unit, ring centre at pixel (96,84)
    R=.58;w=wood('D9943F',mix=.7)
    tube([(R*math.cos(t),0,R*math.sin(t)) for t in np.linspace(0,2*pi,65)[:-1]],.105,w,cyclic=True,n=0)
    cols=('EF5A48','FFF6E2','2F86DD','FFD02E','45B06C','FFF6E2','EF5A48','FFD02E','2F86DD','FFF6E2')
    for i,c in enumerate(cols):
        t=pi/2+i*2*pi/len(cols)
        tube([(R*math.cos(t+a),0,R*math.sin(t+a)) for a in np.linspace(-.105,.105,5)],.138,linen(c,scale=4,clay=.3),n=0)
    for x,c,ln,sw in((-.14,'EF5A48',.86,-.05),(.13,'2F86DD',.84,.05)):
        m=linen(c,scale=4)
        z0=-R+.02;pts=[(-.075,0),(.075,0),(.075+sw,-ln+.55),(.085+sw,-ln+.04),(sw,-ln+.13),(-.085+sw,-ln+.04),(-.075+sw,-ln+.55)]
        plate([(a,b) for a,b in pts],.07,m,bev=.025,loc=(x,-.1,z0))
    ball((0,-.13,-R),.13,linen('FFD02E',scale=4),sc=(1.3,.8,.9))
    a=render(1024,1024,el=0,at=(0,0,-.12),dist=1.92*85/36,ss=1);save('lyg_ring_pita',fit_box(a,'lyg_ring_pita',384),90)

def spool_obj(g=None):
    w=wood('D58F42',mix=.8);wd=wood('A86428')
    for z in(0,1.42):
        lathe([(0,0),(.86,0),(.98,.07),(.99,.17),(.9,.27),(0,.28)],w,loc=(0,0,z),smooth_line=4,parent=g)
    cyl((0,0,.25),.55,1.2,wd,parent=g)
    th=paper('FFF2D4',mix=.3,rough=.6,sheen=.3)
    lathe([(.5,.28),(.7,.34),(.76,.55),(.76,1.15),(.7,1.36),(.5,1.42)],th,smooth_line=5,parent=g)
    ln=clay('EAD6AC',rough=.6)
    pts=[];turns=17
    for t in np.linspace(0,1,turns*40):
        z=.34+1.02*t;r=.755 if .55<z<1.15 else .72;a=t*turns*2*pi;pts.append((r*math.cos(a),r*math.sin(a),z))
    tube(pts,.026,ln,n=0,parent=g)
    cyl((0,0,1.69),.36,.05,wd,parent=g);cyl((0,0,1.72),.17,.06,M('hole','5B3414',rough=.9),parent=g)
    tube([(.62,-.45,1.1),(.95,-.55,1.3),(1.08,-.45,1.62),(.98,-.3,1.9)],.04,th,parent=g)
def lyg_spool():
    reset(spp=SPP,threads=TH);spool_obj();a=render(1024,1024,el=30,az=14,pad=.03,ss=1);save('lyg_spool',fit_box(a,'lyg_spool',512),90)

def lyg_tile():
    W=512;S=5.12
    reset(spp=SPP,threads=TH,sun_dir=(.6,1,-.9),sky=1.05,sun=4.5,soft=.25)
    X=lambda x,y,d=0:((x-256)/100*(14+d)/14,d,(256-y)/100*(14+d)/14)
    for cx,cy,sc in((118,118,.52),(424,410,.36)):
        g=group(loc=X(cx,cy,1.6),sc=sc);o=cloud_obj(CLOUD,parent=g);o.location=(0,0,-.75)
    kite=group(loc=X(268,208),rot=(0,.3,0))
    T,Rr,B,Lf,C=(0,1.72),(1.3,.45),(0,-1.55),(-1.3,.45),(0,.45)
    for tri,c in(((T,Rr,C),'FF6E58'),((C,Rr,B),'FFE03A'),((Lf,C,B),'FF6E58'),((T,C,Lf),'FFE03A')):
        plate(list(tri),.09,linen(c,scale=1.6,mix=.28,bump=.6,emit=.2,sheen=0),bev=.02,parent=kite,loc=(0,0,0))
    st=wood('B9752F')
    tube([(0,-.1,1.74),(0,-.1,-1.57)],.06,st,n=0,parent=kite);tube([(x,-.1-.06*math.cos(x/1.3*pi/2),.45+.22*math.cos(x/1.3*pi/2)) for x in np.linspace(-1.3,1.3,15)],.055,st,n=0,parent=kite)
    for a,b in((T,Rr),(Rr,B),(B,Lf),(Lf,T)):tube([(a[0],-.04,a[1]),(b[0],-.04,b[1])],.05,paper('FFF6E2'),n=0,parent=kite)
    ball((0,-.18,.66),.1,gold(),parent=kite)
    # tail with bows
    base=kite.matrix_basis;bpy.context.view_layer.update();b0=kite.matrix_world@Vector((0,0,B[1]))
    tail=[(b0.x,0,b0.z),(b0.x-.45,0,b0.z-.38),(b0.x-1.15,0,b0.z-.3),(b0.x-1.75,0,b0.z-.62),(b0.x-2.15,0,b0.z-.45)]
    tube(tail,.04,paper('FFF6E2'))
    q=curve(tail,12)
    for i,c in((13,'45B06C'),(29,'9C7BF2'),(48,'EF4F3E')):
        p=q[min(i,len(q)-1)];a_,b_=q[max(i-2,0)],q[min(i+2,len(q)-1)];an=math.atan2(b_[2]-a_[2],b_[0]-a_[0])
        g=group(loc=tuple(p),rot=(0,pi/2-an,0));m=linen(c,scale=3)
        for s in(-1,1):plate([(0,0),(s*.34,.23),(s*.39,.18),(s*.36,0),(s*.39,-.18),(s*.34,-.23)],.11,m,bev=.045,parent=g,loc=(0,-.05,0))
        ball((0,-.1,0),.11,paper('FFF6E2'),parent=g)
    sp=group(loc=X(408,300,-.3),sc=.52,rot=(.45,.55,0));inner=group(loc=(0,0,-.85),parent=sp);spool_obj(inner)
    bpy.context.view_layer.update()
    top_=sp.matrix_world@Vector((0,-.45,.1));br=kite.matrix_world@Vector((0,-.2,.45))
    tube([tuple(br),(.55,-.6,-.55),(1.05,-.7,-1.1),tuple(top_)],.02,paper('FFF6E2'))
    a=render(W,W,el=0,at=(0,0,0),dist=14,ss=2);W*=2
    bg=sky_grad(W,W,[(0,'56AEEA'),(1,'A9DEFA')])
    # soft shadow that lifts the kite off the sky
    al=farr(im8(a[...,3]).filter(ImageFilter.GaussianBlur(18)));al=np.roll(al,(28,24),(0,1));bg=bg*(1-.16*al[...,None]*np.array([1.,.7,.35]))
    save('lyg_tile',over(bg,a),90)

# ================================================================ batik
MOTIFS='kawung parang megamendung truntum ceplok tambal'.split()
BCOL=dict(kawung=('8A4A24',),parang=('1F4A7A',),megamendung=('7A2D5C',),truntum=('A6401F',),ceplok=('22714A',),tambal=('C77F14',))
def _erode(m,n):
    d=m.astype(np.float32);cur=m.copy()
    for i in range(n):
        nb=cur&np.roll(cur,1,0)&np.roll(cur,-1,0)&np.roll(cur,1,1)&np.roll(cur,-1,1)
        if i%2:nb&=np.roll(cur,(1,1),(0,1))&np.roll(cur,(-1,-1),(0,1))&np.roll(cur,(1,-1),(0,1))&np.roll(cur,(-1,1),(0,1))
        cur=nb;d+=cur
    return d
def _blur(a,r):
    k=np.exp(-.5*(np.arange(-int(3*r),int(3*r)+1)/r)**2);k/=k.sum()
    for ax in(0,1):a=sum(w*np.roll(a,i-len(k)//2,ax) for i,w in enumerate(k))
    return a
def motif_mask(name,n):
    """where the cream wax of the old tile is"""
    a=farr(old(name).convert('RGB').resize((n,n),Image.BICUBIC).filter(ImageFilter.GaussianBlur(n/300)))
    flat_=a.reshape(-1,3);L=flat_@[.299,.587,.114]
    cream=np.median(flat_[L>np.percentile(L,88)],0);bg=np.median(flat_[L<np.percentile(L,45)],0)
    v=cream-bg;t=((a-bg)@v)/(v@v);m=t>.46
    b=int(n*.022);m[:b]=m[-b:]=False;m[:,:b]=m[:,-b:]=False
    return farr(im8(m.astype(np.float32)).filter(ImageFilter.MedianFilter(7)))>.5
def _batik_tile(k):
    name='batik_tile_'+k;n=720;m=motif_mask(name,n);R=19
    d=_erode(m,R);h=np.sqrt(np.clip(1-(1-np.clip(d/R,0,1))**2,0,1));h=_blur(h,3.3)
    cov=_blur(m.astype(np.float32),1.2)
    scene(sky=.75,sun=3.8,soft=.12,sdir=(.7,-.75,-.85))
    S=2.56;u=np.linspace(-1,1,n)
    zz=h*.105+.035*_blur(_blur(m.astype(np.float32),9),6)*0
    V=np.stack([np.tile(u*S/2,n),np.repeat(-u*S/2,n),zz.ravel()],1)
    idx=np.arange(n*n).reshape(n,n);F=np.stack([idx[:-1,:-1],idx[1:,:-1],idx[1:,1:],idx[:-1,1:]],-1).reshape(-1,4)
    mat=vmat(rough=.6,clay=.45,sheen=.05,spec=.25,tx='rough_linen',scale=1.3,bump=.5)
    o=mesh(V,F,mat,bev=0)
    base=rgbv(BCOL[k][0]);cream=rgbv('FFE9BC')
    weave=_blur(np.random.RandomState(2).rand(n,n),1.4);weave=(weave-weave.mean())*.3
    edge=_blur(m.astype(np.float32),10.5)
    c=base*(1+weave[...,None]*(1-cov[...,None]))*(1-.24*np.clip(edge*2,0,1)*(1-cov))[...,None]
    c=c*(1-cov[...,None])+cream*cov[...,None]
    cc=np.clip(c.reshape(-1,3),0,1);vcol(o,lambda v:cc)
    a=top(256,256,ss=4,unit=100);a=resize(a,512,512)
    save(name,tolum(a,oldlum(name)*1.02),90)
for k in MOTIFS:globals()['batik_tile_'+k]=(lambda k=k:_batik_tile(k))

class Kain:
    """draws in the units of the first pictures (1024 x 640), twice as large as the final, then shrinks"""
    def __init__(s,W,H,bg):
        s.W,s.H=W,H;s.f=W*2/1024;s.im=Image.new('RGB',(W*2,H*2),'#'+bg);s.d=ImageDraw.Draw(s.im)
    def q(s,P_):return [(x*s.f,y*s.f) for x,y in P_]
    def poly(s,P_,c):s.d.polygon(s.q(P_),fill='#'+c)
    def line(s,P_,w,c,closed=False):
        p=s.q(P_);p=p+p[:2] if closed else p;s.d.line(p,fill='#'+c,width=max(1,round(w*s.f)),joint='curve')
        if not closed:
            r=w*s.f/2
            for x,y in(p[0],p[-1]):s.d.ellipse((x-r,y-r,x+r,y+r),fill='#'+c)
    def dot(s,x,y,r,c):f=s.f;s.d.ellipse(((x-r)*f,(y-r)*f,(x+r)*f,(y+r)*f),fill='#'+c)
    def done(s):return farr(s.im.resize((s.W,s.H),Image.LANCZOS))
def _lens(a,b,w,n=24):
    a,b=np.array(a,float),np.array(b,float);d=b-a;nr=np.array([-d[1],d[0]])/np.linalg.norm(d);t=np.linspace(0,1,n);s=np.sin(pi*t)**.72*w/2
    return [tuple(a+d*u+nr*v) for u,v in zip(t,s)]+[tuple(a+d*u-nr*v) for u,v in zip(t[::-1],s[::-1])]
def _kawung(W,H):
    bg,cr='6B2B09','FDD99F';k=Kain(W,H,bg);px,py=97.6,92.6
    C=[(i*px+25+(j%2)*px/2,j*py/2+43) for j in range(-2,17) for i in range(-2,13)]
    for x,y in C:
        for dx,dy in((px/2,py/2),(-px/2,py/2)):
            e=(x+dx,y+dy);a=(x+dx*.07,y+dy*.07);b=(x+dx*.93,y+dy*.93)
            k.poly(_lens(a,b,29),cr);k.line([(x+dx*.14,y+dy*.14),(x+dx*.86,y+dy*.86)],2.1,bg)
        k.dot(x,y,3.4,'B87743');k.dot(x,y,1.6,bg)
        for u in(-3.3,3.3):
            for v in(-3.3,3.3):k.dot(x+px/2+u,y+v,2.3,cr)
    return k.done()
def _truntum(W,H):
    bg,cr='9C2410','FDD39A';k=Kain(W,H,bg);px,py=76.8,82.6
    for j in range(-1,18):
        for i in range(-1,16):
            x,y=i*px+(j%2)*px/2+14,j*py/2+37.5
            for n in range(8):
                a=n*pi/4+pi/2;c,s_=math.cos(a),math.sin(a);k.poly(_lens((x+c*5,y+s_*5),(x+c*22.5,y+s_*22.5),7.6),cr)
            k.dot(x,y,2.6,cr)
            for n in range(6):a=n*pi/3;k.dot(x+px/2+4.6*math.cos(a),y+4.6*math.sin(a),1.5,cr)
    return k.done()
def _ceplok(W,H):
    bg,cr='105B37','E9E5A8';k=Kain(W,H,bg);px,py=85.3,97.4
    for j in range(-1,15):
        for i in range(-1,14):
            x,y=i*px+(j%2)*px/2+22,j*py/2+24
            D=lambda s:[(x,y-py/2*s),(x+px/2*s,y),(x,y+py/2*s),(x-px/2*s,y)]
            k.line(D(1.),4.4,cr,closed=True)
            E=D(.79)
            for a,b in zip(E,E[1:]+E[:1]):
                for t in np.arange(8)/8:k.dot(a[0]+(b[0]-a[0])*t,a[1]+(b[1]-a[1])*t,1.25,cr)
            k.line(D(.56),3.,cr,closed=True);k.line(D(.33),2.6,cr,closed=True)
            E=D(.22)
            for a,b in zip(E,E[1:]+E[:1]):
                for t in(0,.5):k.dot(a[0]+(b[0]-a[0])*t,a[1]+(b[1]-a[1])*t,.9,cr)
            k.dot(x,y,3.6,cr)
    return k.done()
def _tambal(W,H):
    bg,cr='B96C0C','FEE5A1';k=Kain(W,H,bg);cw,ch=145.,160.;x0,y0=-65.,-2.
    rn=np.random.RandomState(11);lw=4.
    def clip(tri,p,d):
        """the part of the line p+t*d inside the triangle"""
        lo,hi=-1e9,1e9;cen=np.mean(tri,0)
        for a,b in zip(tri,np.roll(tri,-1,0)):
            e=b-a;n=np.array([-e[1],e[0]])/np.linalg.norm(e)
            if (cen-a)@n<0:n=-n
            num=(p-a)@n-6.5;den=d@n
            if abs(den)<1e-9:
                if num<0:return None
                continue
            t=-num/den
            if den>0:lo=max(lo,t)
            else:hi=min(hi,t)
        return (p+d*lo,p+d*hi) if hi-lo>3 else None
    def stripes(tri,ang,zig=False):
        d=np.array([math.cos(ang),math.sin(ang)]);n=np.array([-d[1],d[0]]);c=tri.mean(0);sp=21 if zig else 14.5
        for m in np.arange(-12,13):
            s=clip(tri,c+n*(m*sp+3),d)
            if s is None:continue
            a,b=s
            if zig:
                L=np.linalg.norm(b-a);N_=max(2,int(L/9));P_=[a+d*(L*i/N_)+n*(3.6 if i%2 else -3.6) for i in range(N_+1)];k.line([tuple(q) for q in P_],3.,cr)
            else:k.line([tuple(a),tuple(b)],lw,cr)
    def dots(tri):
        c=tri.mean(0)
        for u in np.arange(-5,6):
            for v in np.arange(-6,7):
                p=c+np.array([u*30+(v%2)*15,v*27])
                if clip(tri,p,np.array([1.,0])) and clip(tri,p,np.array([0,1.])):
                    ok=all((( (p-a)@(np.array([-(b-a)[1],(b-a)[0]])/np.linalg.norm(b-a)))*np.sign((c-a)@np.array([-(b-a)[1],(b-a)[0]])))>11 for a,b in zip(tri,np.roll(tri,-1,0)))
                    if ok:k.dot(p[0],p[1],6,cr)
    def diamonds(tri):
        a,b,c_=tri;s=np.linalg.norm(b-a);t=np.linalg.norm(c_-b);u=np.linalg.norm(a-c_);c=(a*t+b*u+c_*s)/(s+t+u)
        D=lambda r:[(c[0],c[1]-r*1.25),(c[0]+r,c[1]),(c[0],c[1]+r*1.25),(c[0]-r,c[1])]
        k.line(D(23),3.6,cr,closed=True);k.poly(D(8),cr)
        for q in tri:
            p=c+(q-c)*.56;k.dot(p[0],p[1],4.2,cr)
    kinds=['h','v','d','dots','zig','diamond','h','dots','v','d'];order=[]
    for j in range(-1,6):
        for i in range(-1,10):
            x,y=x0+i*cw,y0+j*ch;A,B,C,D_=(np.array(p,float) for p in((x,y),(x+cw,y),(x+cw,y+ch),(x,y+ch)))
            tris=[np.array([A,B,C]),np.array([A,C,D_])] if (i+j)%2 else [np.array([A,B,D_]),np.array([B,C,D_])]
            for t_,tri in enumerate(tris):
                if not order:order=list(rn.permutation(kinds))
                kd=order.pop()
                if kd=='h':stripes(tri,0)
                elif kd=='v':stripes(tri,pi/2)
                elif kd=='d':stripes(tri,math.atan2(ch,cw)*(1 if (i+j)%2 else -1)+(0 if t_ else 0))
                elif kd=='zig':stripes(tri,0,zig=True)
                elif kd=='dots':dots(tri)
                else:diamonds(tri)
                k.line([tuple(q) for q in tri],lw,cr,closed=True)
    for j in range(-1,7):
        for i in range(-1,11):
            if (i+j)%2==0:k.dot(x0+i*cw,y0+j*ch,6.5,cr)
    return k.done()
def _parang(W,H):
    bg,cr,mid,pale='143565','FDE4AF','3D5F93','CBD3D8';k=Kain(W,H,bg)
    th=math.radians(47);e=np.array([math.cos(th),-math.sin(th)]);n=np.array([math.sin(th),math.cos(th)])   # along the band, across it
    lg=math.radians(79);d=np.array([math.cos(lg),-math.sin(lg)])                                            # the legs of the S
    P_=150.;half=58.;st=math.sin(lg-th);A=(half-15)/st;step=32/st
    at=lambda u,v:e*u+n*v
    for b in range(-8,10):
        v0=b*P_+20
        # the serpentine: up one leg, over the round top, down the next, round the bottom
        pts=[];r=step/2
        for i in range(-16,36):
            u=i*step;up=i%2==0;c=at(u,v0);s0,s1=(-A,A) if up else (A,-A)
            pts+=[c+d*v+e*(-5)*math.sin(pi*v/A) for v in s0+(s1-s0)*np.linspace(0,1,20)]
            # half turn into the next leg
            c1=at(u+step/2,v0)+d*s1;ax=e*(step/2)
            pts+=[c1-ax*math.cos(a)+d*(1 if up else -1)*math.sin(a)*r*.62 for a in np.linspace(0,pi,14)[1:-1]]
        k.line([tuple(p) for p in pts],24,'A8966F');k.line([tuple(p) for p in pts],21.4,cr)
        for i in range(-16,36):   # the fat rounded head of each turn
            c=at(i*step+step/2,v0)+d*(A if i%2==0 else -A);k.dot(*c,14.5,cr)
        for i in range(-16,36,2):   # round seed beside every turn, and the little zigzag
            for sgn,off in((1,1),(-1,0)):
                u=(i+off)*step+step/2;c=at(u,v0)+d*sgn*(A+3);k.dot(*c,15.4,'143565');k.dot(*c,13.4,cr)
                z=c-d*sgn*20;w_=np.array([-d[1],d[0]]);Z=[z-d*sgn*(j*4.6)+w_*(3.2 if j%2 else -3.2) for j in range(7)];k.line([tuple(p) for p in Z],2.2,pale)
        # the thin band between two rows: two lines and a string of diamonds
        v1=v0+P_/2
        for s_ in(-12.5,12.5):k.line([tuple(at(-900,v1+s_)),tuple(at(1900,v1+s_))],2.6,'8FA0BC')
        for u in np.arange(-900,1900,31.):
            c=at(u,v1);k.poly([tuple(c+e*13),tuple(c+n*9),tuple(c-e*13),tuple(c-n*9)],mid);k.dot(*c,4.6,cr)
            k.dot(*(c+e*15.5+n*6.5),1.8,pale)
    return k.done()
def _scallop(anchors,bulge,n=18):
    """closed outline: an arc bulging outward between each pair of points"""
    out=[]
    for i,(a,b) in enumerate(zip(anchors,anchors[1:]+anchors[:1])):
        a,b=np.array(a,float),np.array(b,float);dd=b-a;nr=np.array([dd[1],-dd[0]])/np.linalg.norm(dd);t=np.linspace(0,1,n,endpoint=False)
        out+=[a+dd*u+nr*bulge[i]*np.linalg.norm(dd)*math.sin(pi*u)**.8 for u in t]
    return np.array(out)
def _spiral(c,r,turns,dirn,a0):
    t=np.linspace(0,1,80);a=a0+dirn*t*turns*2*pi;rr=r*(1-.82*t)
    return [(c[0]+x*math.cos(y),c[1]+x*math.sin(y)) for x,y in zip(rr,a)]
def _megamendung(W,H):
    bg,cr,mid,dk='682150','FDCFA5','984E82','6A2254';k=Kain(W,H,bg)
    A=[(-222,4),(-132,-34),(-98,-76),(-44,-86),(40,-104),(96,-66),(150,-40),(222,-6),(140,28),(104,66),(34,100),(-54,82),(-100,52),(-150,32)]
    B=[-.08,.22,.2,.24,.22,.2,-.09,-.08,.2,.24,.2,.24,.2,-.09]
    out=_scallop(A,B)
    def cloud(cx,cy,flip):
        P_=lambda sx,sy,ox=0.:[(cx+flip*(x*sx+ox),cy+y*sy) for x,y in out]
        k.poly(P_(1.05,1.07),bg)
        for i,(sx,sy) in enumerate(((1.,1.),(.775,.74),(.55,.49),(.33,.27))):
            ox=i*7;k.poly(P_(sx,sy,ox),mid);k.poly(P_(sx*.89,sy*.83,ox),dk);k.line(P_(sx,sy,ox),5.4,cr,closed=True)
        for (x,y,r,dn,a0) in((30,-17,19,1,pi*.9),(40,21,21,-1,pi*1.1),(62,86,27,-1,pi*.7)):
            c=(cx+flip*x,cy+y);S_=_spiral((0,0),r,1.7,dn,a0);S_=[(c[0]+flip*u,c[1]+v) for u,v in S_]
            k.dot(*c,r+5,mid);k.line(S_,5,cr)
    def tendril(cx,cy,flip):
        T_=lambda P_:[(cx+flip*x,cy+y) for x,y in P_]
        stem=curve([(-96,26),(-40,30),(6,8),(46,-22),(86,-20)],14)
        k.line(T_(stem),17,mid);k.line(T_([(x,y-9) for x,y in stem]),4.6,cr);k.line(T_([(x,y+9) for x,y in stem]),4.6,cr)
        for (x,y,r,dn,a0) in((92,-2,25,1,-pi/2),(-102,8,24,-1,pi/2),(44,-38,18,-1,pi*.6)):
            S_=[(x+u,y+v) for u,v in _spiral((0,0),r,1.6,dn,a0)];k.dot(cx+flip*x,cy+y,r+4,mid);k.line(T_(S_),4.8,cr)
    px,py=614.,380.
    for j in range(-2,4):
        for i in range(-2,3):
            x,y=i*px+512,j*py+290
            tendril(x-px/2+4,y-10,1);tendril(x+10,y+py/2+2,-1)
    for j in range(-2,4):
        for i in range(-2,3):
            x,y=i*px+512,j*py+290
            cloud(x,y,1);cloud(x+px/2,y-py/2,1)
    return k.done()
def kain(k,W,H):return globals()['_'+k](W,H)
def _cloth(k):
    """the motif drawn sharp in code, on a gently waving cloth: folds, weave and a slight sheen"""
    name='batik_cloth_'+k;a=kain(k,2560,1600);H,W=a.shape[:2];seed=MOTIFS.index(k)
    yy,xx=np.mgrid[0:H,0:W].astype(np.float32);rn=np.random.RandomState(20+seed)
    def height(x,y):
        z=0
        for ang,per,amp,ph in((.42,520,1.,.9+seed),(-.25,330,.5,2.1+seed*2),(1.25,760,.45,.3*seed),(.8,210,.14,4.+seed)):
            u=x*math.cos(ang)+y*math.sin(ang)+38*np.sin((y*math.cos(ang)-x*math.sin(ang))/150+ph);z=z+amp*np.sin(u*2*pi/per+ph)
        return z
    z=height(xx/2.5,yy/2.5);gy,gx=np.gradient(z);gx*=55*2.5;gy*=55*2.5
    # drape: the pattern follows the folds a little
    sx=np.clip(xx+gx*12,0,W-1.001);sy=np.clip(yy+gy*12,0,H-1.001);x0,y0=sx.astype(int),sy.astype(int);fx,fy=(sx-x0)[...,None],(sy-y0)[...,None]
    c=(a[y0,x0]*(1-fx)+a[y0,x0+1]*fx)*(1-fy)+(a[y0+1,x0]*(1-fx)+a[y0+1,x0+1]*fx)*fy
    light_=(gx*.75+gy*.66);light_=(light_-light_.mean())
    shade=1+np.clip(light_*.2,-.2,.17)
    # weave: fine warp and weft, uneven like cotton
    t=farr(Image.open(tex('rough_linen','diff').filepath).convert('L').resize((1600,1600),Image.LANCZOS));t=np.tile(t,(1,2))[:H,:W];t=t-_blur(t,5);t=t/(t.std()+1e-6)
    g=(np.sin(xx*pi/4+2*np.sin(yy/90))*np.sin(yy*pi/4+2*np.sin(xx/101)))
    fine=.2 if k=='ceplok' else 1.;weave=1+fine*(.019*np.clip(t,-2.5,2.5)+.009*g)
    out=c*(shade*weave)[...,None]
    sheen=np.clip(light_,0,None)**2;out=out+(1-out)*np.clip(sheen*.09,0,.09)[...,None]
    out=tolum(out,oldlum(name))
    q=86;save(name,out,q)
    while os.path.getsize(OUT+name+'.webp')>460000 and q>78:q-=4;save(name,out,q)
for k in MOTIFS:globals()['batik_cloth_'+k]=(lambda k=k:_cloth(k))

def canting(tip,ang,s=1.):
    """wax pen: copper cup with a spout on a wooden handle; tip = where the spout ends, ang = towards the handle"""
    g=group(loc=tip,rot=(0,0,ang),sc=s);cu=gold('E8874A',rough=.25)
    tube([(0,0,.2),(.2,0,.25),(.36,0,.33)],[.04,.06,.09],cu,parent=g)
    lathe([(0,.0),(.17,.02),(.27,.18),(.29,.34),(.22,.36),(.2,.2),(0,.16)],cu,loc=(.55,0,.12),smooth_line=4,parent=g)
    tube([(.72,0,.3),(.98,0,.27)],.11,cu,parent=g)
    for x in(1.0,1.12):tube([(x,0,.27),(x+.07,0,.27)],.17,gold('D9A04A'),n=0,parent=g)
    w=wood('B5702F');tube([(1.16,0,.27),(1.5,0,.25),(2.2,0,.23),(2.75,0,.22)],[.14,.17,.13,.16],w,parent=g);ball((2.76,0,.22),.16,w,parent=g)
def wax_pot(c,r):
    g=group(loc=c,sc=r)
    lathe([(0,0),(.8,0),(1.0,.18),(1.02,.45),(.96,.56),(.82,.56),(.76,.42),(0,.4)],clay('C4653A',rough=.45),smooth_line=5,parent=g)
    cyl((0,0,.38),.8,.08,M('wax','FFDC8C',clay=.5,rough=.18,coat=.6,sss=.2),parent=g)
def cloth_piece(c,sx,sy,ang,motif,wavy=.05,zoom=(1.,1.),thick=.07):
    """a piece of batik cloth lying on the table, pattern taken from the old cloth"""
    nu,nv=60,60
    z=lambda u,v:.1+wavy*math.sin(u*9+v*3)*math.sin(v*7+1)
    g=group(loc=c,rot=(0,0,ang));m=M('bc','FFFFFF',pic=CLOTHPIC[motif],tx=None,rough=.8,sheen=.25,spec=.2)
    o=sheet(lambda u,v:((u-.5)*sx,(v-.5)*sy,z(u,v)),nu,nv,m,thick=thick,parent=g)
    uv=o.data.uv_layers.new()
    V=np.array([v.co[:] for v in o.data.vertices])
    for p in o.data.polygons:
        for li in p.loop_indices:
            v=V[o.data.loops[li].vertex_index];uv.data[li].uv=((v[0]/sx+.5)*zoom[0],(v[1]/sy+.5)*zoom[1])
    return g
CLOTHPIC={}
def _batik_bg(name,W,H):
    for k in('kawung','parang'):
        CLOTHPIC[k]=T+f'gb_cloth_{k}.png';old('batik_cloth_'+k).convert('RGB').save(CLOTHPIC[k])
    scene(sky=.9,sun=3.2,soft=.25);Q=lambda x,y,z=0:P(x,y,W,H,z)
    box((0,0,-.3),(W/100+4,H/100+4,.6),wood('EDBB76',scale=.17,mix=1.15,bump=.3,rough=.55),bev=0,smooth=False)
    if W>H:
        x0,y0,x1,y1=Q(2,215)[0],Q(2,215)[1],Q(258,58)[0],Q(258,58)[1]
        canting(Q(262,58,.0),math.atan2(y0-y1,x0-x1),1.)
        wax_pot(Q(-22,394),1.0)
        g=cloth_piece(Q(1292,370),1.05,3.6,0,'parang',wavy=.02,zoom=(.3,.85))
        for dy in(-.9,.95):box((-.25,dy,.2),(.5,.04,.02),M('fold','4A2A18',rough=.9),bev=0,parent=g)
        frangipani(Q(1172,738,.05),.78,.55);frangipani(Q(1262,676,.12),.72,2.0)
        leaf(Q(1205,775,.04),.95,.45,-.4,leafm('3E9B52'),rib=leafm('A8DC7A'))
    else:
        wax_pot(Q(124,44),1.02)
        x0,y0=Q(510,8)[:2];x1,y1=Q(800,130)[:2];canting(Q(510,8),math.atan2(y1-y0,x1-x0),1.05)
        g=cloth_piece(Q(92,1248),5.0,1.25,-.5,'kawung',wavy=.035,zoom=(.62,.25))
        frangipani(Q(741,1172,.1),.9,.4);frangipani(Q(636,1266,.06),.86,1.9)
        leaf(Q(800,1255,.04),1.0,.48,2.3,leafm('3E9B52'),rib=leafm('A8DC7A'))
    a=top(W,H,ss=2);save(name,tolum(a,oldlum(name)*1.0),86)
def batik_bg_land():_batik_bg('batik_bg_land',1280,800)
def batik_bg_port():_batik_bg('batik_bg_port',800,1280)

ALL=[k for k,v in list(globals().items()) if callable(v) and k.split('_')[0] in('klr','egk','lyg','batik')]
if __name__=='__main__':
    a=sys.argv[1:];o=dict(x.split('=') for x in a if '=' in x);SPP=int(o.get('spp',64));TH=int(o.get('t',0))
    for pat in [x for x in a if '=' not in x]:
        for n in (ALL if pat=='all' else fnmatch.filter(ALL,pat)):globals()[n]()
