"""Reward stickers (st_*). stiker.py <name> ... or all: ART_WORK=<folder> python stiker.py st_monas spp=64 t=2
SIZES holds the first drawables' sizes; pictures are made 3 times as large (x=1 for a quick draft)."""
import sys,os,random;sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
from PIL import Image,ImageDraw

# ---------- shared by this family
def M2(o,*ms):
    """more materials on one mesh; faces pick one with material_index"""
    for m in ms:o.data.materials.append(m)
    return o
def arch(w,h,k=1.15,n=20):
    """pointed arch outline, foot on 0, half width w, straight part h"""
    return [(-w,0),(w,0)]+[(math.copysign(abs(math.cos(a))**.85,math.cos(a))*w,h+w*k*math.sin(a)**1.1) for a in np.linspace(0,pi,n)]
def door(x,y,z,w,h,frame,fill,parent=None,t=.12,rot=None):
    g=group(loc=(x,y,z),parent=parent,rot=rot or(0,0,0));plate(arch(w,h),t,frame,bev=.03,parent=g);plate([(p,q+w*.14) for p,q in arch(w*.7,h-w*.1)],t,fill,bev=.02,parent=g,loc=(0,-.025,0));return g
def dome(x,y,z,r,m,g,parent=None,h=1.,spire=True,moon=True):
    """onion dome with its gold tip, foot at z"""
    lathe([(r*.9,0),(r*1.04,r*.22*h),(r*1.04,r*.46*h),(r*.9,r*.78*h),(r*.6,r*1.04*h),(r*.26,r*1.22*h),(r*.07,r*1.36*h),(0,r*1.4*h)],m,smooth_line=8,loc=(x,y,z),parent=parent)
    lathe([(r*.93,-.02),(r*.99,.02),(r*.93,.07)],g,loc=(x,y,z),parent=parent,smooth_line=4)
    if spire:
        t=z+r*1.36*h;s=max(r,.28);ball((x,y,t+s*.1),s*.13,g,parent=parent);tube([(x,y,t),(x,y,t+s*.45)],s*.055,g,n=0,parent=parent)
        if moon:plate(crescent(s*.2),s*.09,g,bev=.02,loc=(x,y,t+s*.6),parent=parent)
        else:ball((x,y,t+s*.45),s*.09,g,parent=parent)
def minaret(x,y,z,h,r,wall,trim,cap,g,parent=None):
    cyl((x,y,z),r*1.35,h*.07,trim,parent=parent);cyl((x,y,z),r,h*.62,wall,r2=r*.85,parent=parent)
    cyl((x,y,z+h*.6),r*1.45,h*.05,trim,parent=parent);cyl((x,y,z+h*.64),r*.72,h*.19,wall,parent=parent);cyl((x,y,z+h*.82),r*1.05,h*.035,trim,parent=parent)
    dome(x,y,z+h*.85,r*.95,cap,g,parent=parent,h=1.05)
# bowls, dishes, blocks of land
def revolve(prof,m,parent=None,seg=96,n=8,loc=(0,0,0),**k):
    """like lathe but never capped, so rings and open bowls stay open"""
    P=curve([(r,z) for r,z in prof],n)
    return sheet(lambda u,v:(P[round(v*(len(P)-1))][0]*math.cos(u*2*pi),P[round(v*(len(P)-1))][0]*math.sin(u*2*pi),P[round(v*(len(P)-1))][1]),seg,len(P)-1,m,parent=parent,loc=loc,**k)
def bowl(col,band,inside,R=1.25,H=.95,parent=None,loc=(0,0,0)):
    """thick ceramic bowl standing on z=0, open top at z=H"""
    g=group(parent=parent,loc=loc);m=M('glaze',col,clay=.25,rough=.22,spec=.5,coat=.4);bd=paint(band,wear=.2,mix=.35,rough=.3)
    revolve([(.02,0),(R*.52,0),(R*.56,.1*H),(R*.7,.15*H),(R*.9,H*.45),(R*.99,H*.8),(R,H)],m,parent=g)
    revolve([(R,H),(R*.975,H+.085),(R*.93,H+.09),(R*.9,H)],bd,parent=g)
    revolve([(R*.9,H),(R*.86,H*.7),(R*.66,H*.38),(.02,H*.3)],M('glazein',inside,clay=.25,rough=.25,coat=.3),parent=g)
    revolve([(R*.945,H*.56),(R*.99,H*.62),(R*1.005,H*.74),(R*.995,H*.79)],bd,parent=g,n=4)
    cyl((0,0,0),R*.52,.06,m,parent=g)
    return g
def dish(col,band,R=1.6,parent=None,loc=(0,0,0)):
    """flat ceramic plate, food lies on z=.12"""
    g=group(parent=parent,loc=loc)
    lathe([(0,0),(R*.72,0),(R*.98,.17),(R*1.0,.22),(R*.96,.25),(R*.82,.13),(R*.6,.11),(0,.11)],M('glaze',col,clay=.25,rough=.24,spec=.5,coat=.4),parent=g,seg=96,smooth_line=5)
    revolve([(R*.99,.2),(R*.985,.262),(R*.93,.262),(R*.88,.19)],paint(band,wear=.3,mix=.4),parent=g)
    return g
def land(top,w=3.0,d=3.0,parent=None,r=.55,hole=None):
    """square piece of the world: earth below, its top surface at z=0 (same thickness in every picture)"""
    g=group(parent=parent);earth=M('earth','B8743F',tx='plastered_wall',scale=.5,mix=.8,bump=.9,rough=.85,clay=1.2);dark=clay('8F5530',rough=.8);o=rrect(w,d,r,10)
    plate([(x*.985,y*.985) for x,y in o],.56,earth,bev=.1,flat=True,loc=(0,0,-.44),parent=g);plate([(x*.99,y*.99) for x,y in o],.14,dark,bev=.05,flat=True,loc=(0,0,-.66),parent=g)
    rnd=random.Random(5)
    for i in range(26):
        x,y=o[(i*len(o))//26 ];t=rnd.random();ball((x*.978,y*.978,-.58+.3*t),.05+.05*rnd.random(),clay(rnd.choice(('D99A5C','E9B675','9A5E33'))),sc=(1,1,.7),seg=16,parent=g)
    if top:plate(o,.24,top,bev=.09,flat=True,loc=(0,0,-.09),parent=g)
    return g
def leaf(L,W,m,loc=(0,0,0),rot=(0,0,0),bend=0,cup=.25,thick=.05,parent=None,p=.8,rib=None,saw=0,teeth=11,nu=28):
    """blade along +x from loc, bend = how far the tip rises (negative: hangs)"""
    g=group(loc=loc,rot=rot,parent=parent)
    def f(u,v):
        w=W*math.sin(pi*min(max(u,.015),.985)**p)*(1-saw*((u*teeth)%1));y=(v-.5)*2*w;return (u*L,y,bend*u*u+cup*abs(y)**1.5)
    o=sheet(f,nu,10,m,thick=thick,parent=g);s=o.modifiers.new('s','SUBSURF');s.levels=s.render_levels=1
    if rib:tube([f(u,.5) for u in np.linspace(0,.9,8)],[thick*.75]*4+[thick*.55]*3+[thick*.3],rib,n=4,parent=g)
    return g
def puffs(P,m,parent=None):
    for x,y,z,r in P:ball((x,y,z),r,m,parent=parent)
def cloudm():return M('cloud','FFFFFF',clay=.7,rough=.7,sss=.3,emit=.06)

# ---------- pictures
def st_anggrek():
    pot=M('terra','E0693C',tx='plastered_wall',scale=.8,mix=.5,bump=.5,rough=.6,clay=1.3);lathe([(0,0),(.42,0),(.47,.06),(.62,.72),(.64,.76)],pot,smooth_line=4,bev=0)
    lathe([(.62,.72),(.74,.73),(.77,.8),(.77,.92),(.72,.97),(.63,.95),(.6,.86)],pot,smooth_line=5);lathe([(.62,.86),(.4,.93),(0,.96)],M('soil','6E4025',clay=2.5,rough=.9),smooth_line=5)
    lathe([(.5,.2),(.555,.27),(.57,.38),(.54,.44)],paint('FFD02E',wear=.4),smooth_line=4)
    gm=leafm('3FA856');rib=leafm('7DCB62')
    for a,L,b,el in((pi*1.08,1.2,-.15,-.35),(-.12,1.25,-.2,-.3),(pi*1.45,.9,-.3,-.45),(pi*.7,.95,.1,-.6)):leaf(L,.34,gm,loc=(0,0,.93),rot=(0,el,a),bend=b-.25,cup=.3,thick=.07,rib=rib)
    st=leafm('5E9E3A');S=[(0,.05,.9),(-.18,.1,1.7),(-.22,.08,2.5),(.05,0,3.1),(.55,-.05,3.3),(1.0,-.05,3.1),(1.2,-.05,2.7)];tube(S,.065,st,n=12)
    tube([(.02,.1,.9),(.04,.12,3.0)],.05,wood('E3B877'),n=0);tube([(.04,.02,2.45),(-.18,.02,2.45),(-.22,.1,2.5)],.04,rope('F2D79A'),n=6)
    def bloom(x,z,s,tilt,yaw,col='D94FC4'):
        g=group(loc=(x,-.2,z),rot=(-.12,tilt,yaw),sc=s);a=clay(col,rough=.45);b=clay('EC7BD8',rough=.45);vein=clay('FFD6F4')
        def petal(ang,L,W,y,m):
            o=[(0,0)]
            pts=[(L*u,W*math.sin(pi*u**.85)**.7) for u in np.linspace(.06,.97,12)];o+=[(u,-v) for u,v in pts]+[(L,0)]+[(u,v) for u,v in pts[::-1]]
            c,sn=math.cos(ang),math.sin(ang);P=[(u*c-v*sn,u*sn+v*c) for u,v in o];puff(P,.11,m,back=.7,parent=g,loc=(0,y,0),rings=8)
        for ang,L,W in((pi/2,.62,.23),(pi*1.27,.56,.2),(pi*1.73,.56,.2)):petal(ang,L,W,.06,a)
        for ang in(.12,pi-.12):petal(ang,.66,.37,-.02,b)
        petal(-pi/2,.4,.19,-.12,clay('FFC01E',rough=.4));petal(-pi/2,.27,.07,-.19,clay('E8364F'));ball((0,-.17,.04),.075,clay('F9B8EE'),sc=(1,1,1.3),parent=g)
    bloom(-.42,2.45,1.08,-.2,-.18);bloom(.36,3.2,1.0,.25,.1);bloom(1.12,2.48,.9,.55,.3);bloom(.3,2.1,.82,.1,0)
    for x,z,r in((1.38,1.78,.13),(1.27,2.0,.1)):ball((x,-.08,z),r,clay('E06BD0'),sc=(.9,.9,1.15));tube([(1.2,-.05,2.6),(x,-.08,z+r)],.033,st,n=0)
    return dict(el=12,az=-8)
def st_baiturrahman():
    w=stone('FFF9EC',scale=.9,mix=.45);tr=stone('EBD6AE');g=gold('FFC23C');blk=M('blackdome','2B2D3C',tx='white_planks_clean',scale=.8,mix=.35,bump=.25,rough=.24,coat=.6,spec=.6);gr=paint('2A9D8F',wear=.35)
    box((0,0,.07),(4.3,2.5,.14),stone('C9B58F'),bev=.06);box((0,0,.2),(4.05,2.25,.14),tr,bev=.05)
    for i in range(3):box((0,-1.2-.14*i,.2-.065*i),(1.5,.16,.07),tr,bev=.025)
    # wings
    for s in(-1,1):
        box((s*1.27,.05,.78),(1.15,1.45,1.05),w,bev=.05);box((s*1.27,.05,1.34),(1.28,1.58,.14),tr,bev=.05);box((s*1.27,.05,1.43),(1.2,1.5,.07),blk,bev=.03)
        for k in(-1,1):door(s*1.27+k*.27,-.69,.27,.19,.42,tr,gr)
        cyl((s*1.3,.05,1.4),.4,.34,w,seg=8,smooth=False);box((s*1.3,.05,1.76),(.86,.86,.08),tr,bev=.03);dome(s*1.3,.05,1.8,.44,blk,g,h=1.05)
    # middle
    box((0,0,1.02),(1.5,1.7,1.55),w,bev=.05);box((0,0,1.84),(1.64,1.84,.14),tr,bev=.05)
    plate([(-.82,0),(.82,0),(.82,.12),(.34,.5),(0,.8),(-.34,.5),(-.82,.12)],.16,w,bev=.05,loc=(0,-.86,1.88))
    door(0,-.87,.27,.34,.72,tr,paint('9A5E33',wear=.3),t=.16)
    for s in(-1,1):door(s*.54,-.87,.27,.17,.55,tr,gr)
    for s in(-1,0,1):door(s*.36,-.88,1.42 if s else 1.46,.11,.16,tr,gr,t=.1)
    cyl((0,.1,1.9),.72,.55,w,seg=8,smooth=False)
    for i in range(8):
        a=-pi/2+i*pi/4;door(.69*math.cos(a),.1+.69*math.sin(a),2.0,.11,.18,tr,gr,rot=(0,0,a+pi/2),t=.08)
    cyl((0,.1,2.45),.8,.1,tr,seg=8,smooth=False);dome(0,.1,2.52,.78,blk,g,h=1.05)
    for s in(-1,1):
        x=s*1.93;minaret(x,-.82,.27,2.1,.15,w,tr,blk,g)
        for y in(-.8,.8):box((s*.72,y,2.0),(.16,.16,.25),w,bev=.04);dome(s*.72,y,2.12,.13,blk,g,moon=False)
    return dict(el=17,az=-22)

# ----- batik cloth
def batik_pics():
    S=768;brown,dark,cream,gold_='#A9501F','#54230F','#FFEBC2','#F2A832'
    im=Image.new('RGB',(S,S),brown);d=ImageDraw.Draw(im);n=4;c=S/n
    def petal(cx,cy,ang,L,W,col):
        P=[];ca,sa=math.cos(ang),math.sin(ang)
        for u,sg in[(t,1) for t in np.linspace(0,1,14)]+[(t,-1) for t in np.linspace(1,0,14)]:
            x,y=u*L,sg*W*math.sin(pi*u)**.6;P.append((cx+x*ca-y*sa,cy+x*sa+y*ca))
        d.polygon(P,fill=col)
    for i in range(-1,n+1):
        for j in range(-1,n+1):
            x,y=(i+.5)*c,(j+.5)*c
            for k in range(4):
                a=pi/4+k*pi/2;petal(x+math.cos(a)*c*.07,y+math.sin(a)*c*.07,a,c*.6,c*.2,cream);petal(x+math.cos(a)*c*.2,y+math.sin(a)*c*.2,a,c*.34,c*.085,brown)
                d.line([(x+math.cos(a)*c*.26,y+math.sin(a)*c*.26),(x+math.cos(a)*c*.46,y+math.sin(a)*c*.46)],fill=dark,width=9)
            d.ellipse([x-c*.08,y-c*.08,x+c*.08,y+c*.08],fill=gold_)
            d.ellipse([x+c/2-c*.11,y-c*.11,x+c/2+c*.11,y+c*.11],fill=gold_);d.ellipse([x+c/2-c*.05,y-c*.05,x+c/2+c*.05,y+c*.05],fill=dark)
    a=T+'kawung.png';im.save(a)
    # parang: slanting bands of curled blades, worked out per pixel so that it repeats without a seam
    P,Q=S/2,S/3;y,x=np.mgrid[0:S,0:S].astype(np.float32);ac=np.mod(x+y,P);al=np.mod(x-y,Q)
    def field(pts):
        m=np.full(x.shape,1e9,np.float32)
        for pa,pl,r in pts:
            for k in(-Q,0,Q):m=np.minimum(m,np.hypot(ac-pa*P,al+k-pl*Q)-r*P)
        return m
    w=2*math.pi*al/Q;mid=P*(.5+.17*np.sin(w));wave=np.abs(ac-mid)-P*(.07+.035*np.cos(w)**2)
    bud=np.minimum(np.hypot(ac-P*.27,al-Q*.25),np.hypot(ac-P*.73,al-Q*.75))-P*.09
    out=np.empty((S,S,3),np.uint8);rgb=lambda h:[int(h[i:i+2],16) for i in(1,3,5)]
    out[:]=rgb(brown);out[(ac<P*.1)|(ac>P*.9)]=rgb(dark);out[(ac<P*.025)|(ac>P*.975)|((ac>P*.1)&(ac<P*.135))|((ac<P*.9)&(ac>P*.865))]=rgb(gold_)
    out[(wave<0)|(bud<0)]=rgb(cream);out[wave<-P*.05]=rgb(dark);out[bud<-P*.045]=rgb(gold_)
    out[(np.hypot(np.minimum(ac,P-ac),np.mod(al,Q/2)-Q/4)<P*.055)]=rgb(cream)
    b=T+'parang.png';Image.fromarray(out).save(b);return a,b
def st_batik():
    ka,pa=batik_pics()
    def cloth(p):return M('batik',tx='rough_linen',scale=2.2,mix=.5,bump=1.4,rough=.9,sheen=.25,spec=.12,pic=p)
    mk,mp=cloth(ka),cloth(pa);thread=linen('F6B640');cream=linen('FFEBC2');inner=cloth(ka)
    def surf(f,nu,nv,m,su,sv,thick=0,parent=None):
        o=sheet(f,nu,nv,m,thick=thick,parent=parent);lay=o.data.uv_layers.new(name='u')
        for p in o.data.polygons:
            for li in p.loop_indices:
                k=o.data.loops[li].vertex_index;i,j=divmod(k,nv+1);lay.data[li].uv=(i/nu*su,j/nv*sv)
        return o
    def fringe(P,out):
        for i,p in enumerate(P):q=Vector(p);o=Vector(out);tube([tuple(q),tuple(q+o*.5+Vector((0,.012*math.sin(i*2.3),-.03))),tuple(q+o+Vector((0,.03*math.sin(i*1.7),-.07)))],[.036,.033,.022],thread,n=4)
    rnd=random.Random(6)
    # three thin soft layers, folded at the front
    for k,(z,dx,dy,rz) in enumerate(((.11,0,0,0),(.33,.06,.03,.025),(.55,-.03,.07,-.02))):
        g=group(loc=(dx,dy,z),rot=(0,0,rz));h=.2;ph=k*2.1
        r=h/2;prof=[(.9-r+r*math.cos(a),r*math.sin(a)) for a in np.linspace(-pi/2,pi/2,9)]+[(y,r+.0) for y in np.linspace(.6,-.8,9)]+[(-1.0+r+r*math.cos(a),r*math.sin(a)) for a in np.linspace(pi/2,3*pi/2,9)]+[(y,-r) for y in np.linspace(-.8,.6,9)]
        prof.append(prof[0]);n=len(prof)
        def f(u,v,prof=prof,ph=ph,n=n):
            x=-1.55+3.1*u;j=v*(n-1);i=min(int(j),n-2);t=j-i;y=prof[i][0]*(1-t)+prof[i+1][0]*t;zz=prof[i][1]*(1-t)+prof[i+1][1]*t
            end=abs(2*u-1)**6;return (x+.035*math.sin(y*4+ph),y+.035*math.sin(x*3.3+ph),zz*(1-.55*end)+.04*math.sin(x*3.4+y*2.2+ph)-.07*abs(2*u-1)**4*(1 if k else 0))
        surf(f,48,n-1,mp,1.45,2.0,parent=g)
        for u in(0,1):
            tube([f(u,v) for v in np.linspace(0,1,40)],.026,thread,n=0,parent=g)
        for u,s in((0,-1),(1,1)):
            before=set(bpy.context.scene.objects);fringe([f(u,v) for v in np.concatenate([np.linspace(.0,.24,4),np.linspace(.53,.76,9)])],(s*.2,0,0));[setattr(o,'parent',g) for o in set(bpy.context.scene.objects)-before]
    # roll behind, its free end flowing over the stack to the floor
    r=.55;q=group(loc=(-.1,.4,1.18),rot=(0,0,-.04))
    def roll(u,v):
        x=-1.3+2.6*u;a=v*2*pi;rr=r*(1+.025*math.sin(a*3+x*4)+.02*math.sin(x*7));return (x,rr*math.cos(a),rr*math.sin(a)*.93)
    surf(roll,40,64,mk,1.3,1.75,parent=q)
    for x,sg in((-1.3,-1),(1.3,1)):
        u=.5+sg*.5;rim=[roll(u,v) for v in np.linspace(0,1,49)[:-1]];plate([(p[1],p[2]) for p in rim],.05,cream,bev=.015,loc=(x-sg*.02,0,0),rot=(0,0,pi/2),parent=q)
        tube([(x+sg*.035,r*.92*(1-t*.9)*math.cos(t*5*pi),r*.86*(1-t*.9)*math.sin(t*5*pi)) for t in np.linspace(0,1,100)],.05,linen('A9501F'),n=0,parent=q)
        tube(rim,.028,thread,n=0,cyclic=True,parent=q)
    path=curve([(.45,1.68),(-.05,1.3),(-.25,.82),(-.65,.76),(-1.02,.74),(-1.17,.55),(-1.2,.2),(-1.34,.05),(-1.62,.05)],10)
    def flap(u,v):
        j=v*(len(path)-1);i=min(int(j),len(path)-2);t=j-i;y,z=path[i]*(1-t)+path[i+1]*t
        x=-1.2+1.35*u+.12*v*(u-.5);w=math.sin(u*pi*3+.4)*v
        return (x+.04*math.sin(v*6),y-.05*w,z+.055*w+.025*math.sin(v*9+u*3))
    surf(flap,30,60,inner,.68,1.5,thick=.045)
    for u in(0,1):tube([flap(u,v) for v in np.linspace(0,1,40)],.03,thread,n=0)
    tube([flap(u,1) for u in np.linspace(0,1,20)],.035,thread,n=0);fringe([flap(u,1) for u in np.linspace(.03,.97,13)],(0,-.2,0))
    return dict(el=34,az=-24)
def st_bromo():
    rock=M('rock','D9904F',tx='plastered_wall',scale=.8,mix=.6,bump=.8,rough=.85,clay=1);ridge=M('rock2','B4663A',tx='plastered_wall',scale=.8,mix=.6,bump=.8,rough=.85,clay=1);green=M('veg','55AF4C',tx='hessian_230',scale=1.3,mix=.55,bump=.8,rough=.8,clay=1.5);crater=clay('8A4630',rough=.8);lip=clay('F4B877',rough=.7)
    nt,nz=480,70;K=13;H=1.75
    prof=curve([(2.25,0),(1.85,.2),(1.45,.55),(1.08,1.05),(.84,1.5),(.74,1.72),(.66,1.78),(.55,1.7),(.4,1.42),(.02,1.32)],48);v=[];info=[]
    for i,(r,z) in enumerate(prof):
        for j in range(nt):
            t=j/nt*2*pi;inner=i>288
            g=abs(math.sin(t*K/2+.6*math.sin(t*3)))**.45
            fall=max(0,1-z/1.75)**.3 if not inner else 0
            k=1+(g-.7)*.26*fall*min(1,z/.3+.5)
            v.append((r*k*math.cos(t),r*k*math.sin(t),z+(0 if inner else .025*math.sin(t*5)*(z>1.5))));info.append((i,z,g,t))
    f=[(i*nt+j,i*nt+(j+1)%nt,(i+1)*nt+(j+1)%nt,(i+1)*nt+j) for i in range(len(prof)-1) for j in range(nt)]
    o=mesh(v,f,rock,sc=(1,1,1.12));M2(o,ridge,green,crater,lip)
    for p in o.data.polygons:
        i,z,g,t=info[p.vertices[0]]
        p.material_index=3 if i>299 else 4 if i>=258 else 2 if z<.5+.16*math.sin(t*7)+.25*(g-.6) else 1 if g<.55 else 0
    lathe([(2.32,0),(2.25,.09),(2.0,.09)],green,smooth_line=4)
    cl=cloudm();rnd=random.Random(3)
    def cloud(a,rad,z,s):
        x,y=rad*math.cos(a),rad*math.sin(a);tx,ty=-math.sin(a),math.cos(a)
        for k,(dx,dz,r) in enumerate(((-.34,0,.2),(-.08,.09,.29),(.22,.03,.23),(.45,-.03,.15))):ball((x+tx*dx*s,y+ty*dx*s,z+dz*s),r*s,cl)
    cloud(-2.55,1.38,.9,1.15);cloud(-.75,1.34,.82,1.0);cloud(.35,1.3,1.05,.8);cloud(2.4,1.2,1.0,.9)
    puffs([(.0,0,1.9,.3),(.22,0,2.22,.34),(.55,0,2.48,.3),(.85,0,2.6,.2),(-.18,0,2.18,.2),(.25,-.05,2.55,.22)],cl)
    return dict(el=21,az=0)
def carve(path):
    """painted carving of a Minang wall: flowers in diamonds"""
    W_,H_=512,256;im=Image.new('RGB',(W_,H_),'#A8321F');d=ImageDraw.Draw(im);c=128
    for i in range(5):
        for j in range(3):
            x,y=i*c+(c/2 if j%2 else 0),j*c
            d.polygon([(x-60,y),(x,y-60),(x+60,y),(x,y+60)],outline='#FFC23C',width=12)
            for k in range(4):
                a=k*pi/2;px,py=x+24*math.cos(a),y+24*math.sin(a);d.ellipse([px-18,py-18,px+18,py+18],fill='#FFD02E' if (i+j)%2 else '#3FB06A')
            d.ellipse([x-12,y-12,x+12,y+12],fill='#FFF1CC')
    im.save(path);return path
def st_gadang():
    w=wood('A0572C',mix=.8);dk=wood('6E371D');g=gold('FFBE35');ij=M('ijuk','51312B',tx='hessian_230',scale=1.6,mix=.8,bump=1,rough=.75,sheen=.2);cr=M('carve',pic=carve(T+'carve.png'),tx='oak_veneer_01',scale=.6,mix=.4,bump=.5,rough=.45,coat=.2)
    def panel(c,wd,ht,axis='y'):
        x,y,z=c;v=[(-wd/2,0,0),(wd/2,0,0),(wd/2,0,ht),(-wd/2,0,ht)];o=mesh(v,[(0,1,2,3)],cr,loc=(x,y,z),smooth=False,rot=(0,0,0 if axis=='y' else pi/2));lay=o.data.uv_layers.new()
        for li,uv in zip(range(4),((0,0),(wd/1.3,0),(wd/1.3,ht/.65),(0,ht/.65))):lay.data[li].uv=uv
    # stilts and floor
    for x in np.linspace(-1.42,1.42,5):
        for y in(-.62,.62):cyl((x,y,0),.1,.75,dk,r2=.09);cyl((x,y,0),.15,.1,stone('D9C9A8'))
    box((0,0,.76),(3.2,1.55,.16),dk,bev=.05)
    # walls lean outward
    def walls():
        v=[(-1.42,-.66,.82),(1.42,-.66,.82),(1.42,.66,.82),(-1.42,.66,.82),(-1.62,-.74,1.82),(1.62,-.74,1.82),(1.62,.74,1.82),(-1.62,.74,1.82)]
        mesh(v,[(0,1,5,4),(1,2,6,5),(2,3,7,6),(3,0,4,7),(4,5,6,7)],w,bev=.04,smooth=False)
    walls()
    for z,ht in((.87,.33),(1.62,.17)):panel((0,-.755 if z>1.5 else -.71,z),2.7 if z<1 else 2.95,ht)
    for x in(-1.16,-.66,.66,1.16):
        box((x,-.73,1.42),(.34,.07,.46),g,bev=.03);box((x,-.75,1.42),(.24,.08,.36),paint('2A9D8F',wear=.5),bev=.02);box((x,-.8,1.42),(.05,.03,.36),g,bev=.01)
    for s in(-1,1):mesh([(s*1.43,-.5,.95),(s*1.43,.5,.95),(s*1.57,.5,1.65),(s*1.57,-.5,1.65)],[(0,1,2,3)],paint('E3A33A',wear=.5),smooth=False,loc=(s*.015,0,0))
    # horned roofs
    def roof(L,D,ze,zr,up,x0=0,y0=0,z0=0):
        Zr=lambda u:zr+up*abs(u)**2.6
        def Ze(u):return ze+.38*abs(u)**3+(Zr(u)-ze-.38*abs(u)**3)*max(0,(abs(u)-.7)/.3)**1.6
        for s in(-1,1):
            f=lambda u,v,s=s:(x0+(2*u-1)*L*(1+.1*v*abs(2*u-1)**3),y0+s*D*(1-v)**1.25*(1-.92*abs(2*u-1)**5),z0+Ze(2*u-1)*(1-v)+Zr(2*u-1)*v)
            sheet(f,60,16,ij,thick=.07)
            tube([f(u,0) for u in np.linspace(0,1,31)],.05,g,n=0)
            for q in(.36,.68):tube([(p[0],p[1]+s*.04,p[2]+.02) for p in[f(u,q) for u in np.linspace(0,1,31)]],.028,M('ijuk2','80503A',rough=.7),n=0)
        r=[(x0+u*L*(1+.1*abs(u)**3),y0,z0+Zr(u)+.02) for u in np.linspace(-1,1,31)];tube(r,.055,g,n=0)
        for s in(-1,1):
            p=(x0+s*L*1.1,y0,z0+Zr(1));tube([(p[0]-s*.06,y0,p[2]-.08),(p[0]+s*.08,y0,p[2]+.18),(p[0]+s*.12,y0,p[2]+.42)],[.07,.052,.03],g,n=8);ball((p[0]+s*.06,y0,p[2]+.14),.085,g)
        # gable ends
        for s in(-1,1):
            u=.74;x=x0+s*u*L*1.02;mesh([(x,y0-D*.6,z0+Ze(u)+.02),(x,y0+D*.6,z0+Ze(u)+.02),(x,y0,z0+Zr(u)-.05)],[(0,1,2)],paint('C8412B',wear=.3),smooth=False)
    roof(1.8,.98,1.83,2.35,1.05)
    roof(.98,.5,0,.62,.72,z0=2.27)
    # front porch with its own horns and stair
    box((0,-.86,1.27),(.82,.42,1.0),w,bev=.04);panel((0,-1.075,1.72),.8,.16)
    door(0,-1.09,.84,.2,.48,g,paint('2A9D8F',wear=.4),t=.08)
    def small():
        z=1.8
        for s in(-1,1):
            f=lambda u,v,s=s:((s*(1-v)*.6)*(1-.5*abs(2*u-1)**6) ,-1.2+u*.62, z+(1-v)*.06*(2*u-1)**2+v*(.55+.0*u)+.1*(1-u)**2*v*3)
            sheet(f,20,10,ij,thick=.06);tube([f(u,0) for u in np.linspace(0,1,11)],.04,g,n=0);tube([f(0,v) for v in np.linspace(0,1,11)],.045,g,n=0)
        mesh([(-.5,-1.14,z+.04),(.5,-1.14,z+.04),(0,-1.14,z+.56)],[(0,1,2)],paint('C8412B',wear=.3),smooth=False)
        tube([(0,-1.2,z+.82),(0,-1.28,z+1.12),(0,-1.36,z+1.3)],[.065,.045,.025],g);ball((0,-1.22,z+.9),.08,g)
    small()
    for i in range(5):box((0,-1.12-.14*i,.76-.15*i),(.66,.2,.09),w,bev=.03)
    for s in(-1,1):tube([(s*.38,-1.05,.82),(s*.38,-1.75,.08)],.06,dk,n=0)
    return dict(el=13,az=-24)
def st_istiqlal():
    w=stone('FFF9EE',scale=.9,mix=.45);tr=stone('E9D3A8');g=gold('FFC23C');blue=paint('2F86DD',wear=.35);wd=M('dome','FFFDF6',tx='white_planks_clean',scale=.7,mix=.25,bump=.25,rough=.3,coat=.4)
    box((-.1,0,.06),(4.0,2.7,.12),clay('45B06C',rough=.8),bev=.05);box((-.25,0,.17),(3.2,2.3,.12),tr,bev=.05)
    for i in range(3):box((-.25,-1.22-.13*i,.17-.055*i),(1.2,.15,.06),tr,bev=.02)
    box((-.25,0,.82),(2.55,1.7,1.2),M('core','2A9D8F',rough=.4),bev=.02)
    for x in np.linspace(-1.55,1.05,9):
        for y in(-.92,.92):
            if not(y<0 and abs(x+.25)<.4):box((x,y,.82),(.14,.16,1.2),w,bev=.04)
    for x in(-1.55,1.05):
        for y in np.linspace(-.62,.62,4):box((x,y,.82),(.16,.14,1.2),w,bev=.04)
    box((-.25,0,.86),(2.66,1.9,.09),tr,bev=.03)
    box((-.25,0,1.48),(2.85,2.05,.16),w,bev=.06);box((-.25,0,1.62),(2.65,1.85,.14),tr,bev=.04)
    box((-.25,-.95,.85),(.85,.14,1.26),w,bev=.05);door(-.25,-1.04,.23,.3,.62,g,blue,t=.1)
    cyl((-.25,0,1.68),.92,.28,w);
    for i in range(20):a=i*pi/10;box((-.25+.92*math.cos(a),.92*math.sin(a),1.82),(.09,.09,.22),blue,bev=.02,rot=(0,0,a))
    cyl((-.25,0,1.94),1.0,.11,tr)
    lathe([(.94,0),(.96,.2),(.88,.48),(.68,.72),(.4,.9),(.14,.98),(0,1.0)],wd,smooth_line=8,loc=(-.25,0,2.04))
    tube([(-.25,0,3.0),(-.25,0,3.42)],.05,g,n=0);ball((-.25,0,3.14),.11,g);ball((-.25,0,3.3),.075,g);plate(crescent(.17),.08,g,bev=.025,loc=(-.25,0,3.56))
    x,y=1.68,-.72
    cyl((x,y,.1),.3,.3,tr);cyl((x,y,.4),.18,2.9,w,r2=.15)
    for z in(1.1,1.75,2.4):cyl((x,y,z),.21,.07,tr)
    cyl((x,y,3.27),.34,.12,tr);cyl((x,y,3.39),.19,.34,blue)
    for i in range(8):a=i*pi/4;box((x+.2*math.cos(a),y+.2*math.sin(a),3.56),(.07,.07,.34),w,bev=.02,rot=(0,0,a))
    cyl((x,y,3.72),.29,.09,tr);lathe([(.24,0),(.15,.14),(.06,.3),(0,.36)],wd,smooth_line=5,loc=(x,y,3.8));tube([(x,y,4.1),(x,y,4.45)],.045,g,n=0);ball((x,y,4.3),.085,g)
    return dict(el=17,az=-20)
def copies(src,n,fn):
    """n more of src sharing its mesh; fn(o,i) places each"""
    for i in range(n):o=link(src.copy());fn(o,i)
    bpy.data.objects.remove(src)
def st_kebunteh():
    grass=M('grass','63C24E',tx='hessian_230',scale=1.2,mix=.45,bump=.8,rough=.8,clay=1);land(grass,3.4,3.2)
    hill=[M('t%d'%i,c,tx='hessian_230',scale=1.2,mix=.4,bump=.8,rough=.8,clay=1) for i,c in enumerate(('86CF52','6FC04A','8FD655','78C84C','9BDB5C'))]
    def blob(rx,ry,cx,cy,ph):
        out=[]
        for a in np.linspace(0,2*pi,90)[:-1]:
            k=1+.09*math.sin(3*a+ph)+.05*math.sin(5*a+2*ph);x,y=cx+rx*k*math.cos(a),cy+ry*k*math.sin(a);out.append((max(-1.64,min(1.64,x)),max(-1.54,min(1.54,y))))
        return out
    leafg=clay('2E8B3E',rough=.6,clay=2.5);leafl=clay('48A845',rough=.6,clay=2.5);rnd=random.Random(2);bushes=[[],[]]
    levels=[(2.05,1.7,-.3,.35,.3),(1.58,1.32,-.55,.6,1.7),(1.12,.95,-.72,.82,3.1),(.66,.56,-.88,1.0,4.4)]
    for i,(rx,ry,cx,cy,ph) in enumerate(levels):plate(blob(rx,ry,cx,cy,ph),.2,hill[i],bev=.09,flat=True,loc=(0,0,.08+.18*i))
    def row(rx,ry,cx,cy,ph,z):
        pts=blob(rx,ry,cx,cy,ph);acc=0
        for a,b in zip(pts,pts[1:]):
            acc+=math.dist(a,b)
            if acc>.14:
                acc=0;x,y=a
                if abs(x)<1.55 and abs(y)<1.45:bushes[rnd.random()<.35].append((x,y,z,.105+.025*rnd.random()))
    for i,(rx,ry,cx,cy,ph) in enumerate(levels):row(rx-.13,ry-.13,cx,cy,ph,.23+.18*i)
    row(.16,.14,-.9,1.04,0,.82)
    for x0 in(.55,.85,1.15,1.45):
        for k in range(9):
            y=-1.42+k*.19;x=x0+.06*math.sin(y*4)
            if ((x+.45)/1.75)**2+((y-.5)/1.5)**2>1.12:bushes[k%3==0].append((x,y,.08,.115))
    for m,B in zip((leafg,leafl),bushes):
        src=ball((0,0,0),1,m,seg=20)
        def put(o,i,B=B):x,y,z,r=B[i];o.location=(x,y,z);o.scale=(r,r,r*.85);o.rotation_euler=(0,0,i*1.7)
        copies(src,len(B),put)
    # little hut
    g=group(loc=(1.05,.75,0),rot=(0,0,-.2))
    for x in(-.24,.24):
        for y in(-.2,.2):cyl((x,y,0),.05,.42,wood('9A5E33'),parent=g)
    box((0,0,.42),(.68,.56,.1),wood('D08B45'),parent=g);mesh([(-.46,-.4,.62),(.46,-.4,.62),(.46,.4,.62),(-.46,.4,.62),(0,0,1.06)],[(0,1,4),(1,2,4),(2,3,4),(3,0,4),(3,2,1,0)],M('roof','EF5A48',tx='hessian_230',scale=2,mix=.55,bump=.8),bev=.04,parent=g,smooth=False)
    return dict(el=33,az=-30)
def st_kelapa():
    sand=M('sand','FFD27A',tx='plastered_wall',scale=1.4,mix=.4,bump=.7,rough=.9,clay=1.5)
    lathe([(0,-.05),(1.05,0),(.98,.14),(.6,.28),(0,.33)],sand,smooth_line=8)
    C=curve([(-.28,0,.15),(-.28,0,.8),(-.12,0,1.6),(.14,0,2.35),(.42,0,2.95)],8);n=13
    bk=[M('bark%d'%i,c,tx='oak_veneer_01',scale=1,mix=.9,bump=1.2,rough=.75) for i,c in enumerate(('B9773F','9E6232'))]
    for i in range(n):
        a=C[int(i*(len(C)-1)/n)];b=C[int((i+1)*(len(C)-1)/n)];d=Vector(b-a);r=.27-.11*i/n;q=group(loc=tuple(a),rot=tuple(d.to_track_quat('Z','Y').to_euler()))
        lathe([(0,0),(r*.86,0),(r*1.13,d.length*1.08),(r*.9,d.length*1.14),(0,d.length*1.1)],bk[i%2],parent=q,seg=20)
    top=Vector((.45,0,3.02));g1=leafm('35A548');g2=leafm('62C247');rib=leafm('C9D85A')
    for i,(a,L,lift,drop,m) in enumerate(((.12,1.75,.55,-1.0,g1),(pi-.1,1.75,.55,-1.0,g1),(pi*.3,1.45,.85,-.8,g2),(pi*.72,1.4,.85,-.8,g2),(-pi*.3,1.45,.35,-1.15,g2),(-pi*.72,1.5,.3,-1.15,g1),(pi*.5,1.2,1.15,-.7,g1))):
        g=group(loc=tuple(top),rot=(0,0,a))
        def f(u,v,L=L,lift=lift,drop=drop):
            w=.4*math.sin(pi*min(max(u,.03),.985)**.75)*(1-.42*((u*8)%1));y=(v-.5)*2*w
            return (u*L,y,lift*u*1.5+drop*u*u*1.4-.55*abs(y)**1.3)
        sheet(f,96,8,m,thick=.05,parent=g);tube([(u*L,0,lift*u*1.5+drop*u*u*1.4+.02) for u in np.linspace(0,.93,9)],[.075,.07,.062,.055,.048,.04,.035,.03,.025],rib,n=4,parent=g)
    nut=M('nut','A8652C',tx='hessian_230',scale=2,mix=.6,bump=.8,rough=.55);gn=clay('8CBF3A',rough=.45)
    for x,y,z,r,m in((.08,-.5,2.66,.29,nut),(.78,-.48,2.6,.29,gn),(.43,-.68,2.4,.28,nut),(.45,.2,2.75,.24,gn)):ball((x,y,z),r,m,sc=(1,1,1.12))
    ball((.55,-.55,.34),.23,nut,sc=(1.1,1,.95));ball((.45,0,3.05),.18,rib)
    for i in range(3):leaf(.45,.13,g2,loc=(.55,.1,.2),rot=(0,-.7,.4+i*1.1),bend=-.15)
    return dict(el=11,az=-6)
def st_kitab():
    w=wood('B4662F',mix=.9);dk=wood('8A4A24');g=gold('FFBE35')
    for s,y in((1,-.56),(-1,-.5),(1,.56),(-1,.5)):
        q=group(loc=(0,y,.9),rot=(0,s*.78,0))
        plate([(-.14,-1.22),(.14,-1.22),(.11,-.3),(.17,0),(.11,.3),(.16,1.05),(-.16,1.05),(-.11,.3),(-.17,0),(-.11,-.3)],.13,w if s>0 else dk,bev=.04,parent=q)
        box((0,0,-1.17),(.44,.2,.14),dk,bev=.05,parent=q)
    cyl((0,-.66,.9),.1,1.32,g,rot=(-pi/2,0,0))
    for s in(-1,1):
        q=group(loc=(s*.76,0,1.69),rot=(0,-s*.55,0));box((0,0,0),(.12,1.3,.1),dk,parent=q)
    green=linen('1F8A70');pg=paper('FFF4D8');edge=M('edge','F0DDB0',tx='bamboo_veneer',scale=2,mix=.8,bump=.3,rough=.9);ink=M('ink','8A7656',rough=.8)
    for s in(-1,1):
        q=group(loc=(0,0,1.36),rot=(0,-s*.42,0));W_,D=1.42,1.95
        plate([(s*x,y) for x,y in((0,-D*.54),(W_*1.07,-D*.54),(W_*1.07,D*.54),(0,D*.54))],.11,green,bev=.04,flat=True,parent=q,loc=(0,0,0))
        H=lambda u:.15+.17*math.sin(min(u,1)**.55*pi*.9)
        top=lambda u,v,s=s:(s*W_*(.02+.98*u),(v-.5)*D,.05+H(u));sheet(top,32,4,pg,parent=q)
        for y in(-D/2,D/2):sheet(lambda u,v,y=y,s=s:(s*W_*(.02+.98*u),y,.05+H(u)*v),32,4,edge,parent=q)
        sheet(lambda u,v,s=s:(s*W_,(u-.5)*D,.05+H(1)*v),2,4,edge,parent=q)
        # gold frame and lines on the page
        fr=[top(u,.09) for u in np.linspace(.1,.9,14)]+[top(.9,v) for v in np.linspace(.09,.91,6)]+[top(u,.91) for u in np.linspace(.9,.1,14)]+[top(.1,v) for v in np.linspace(.91,.09,6)]
        tube([(x,y,z+.015) for x,y,z in fr],.024,g,n=0,cyclic=True,parent=q)
        for r in range(5):tube([(x,y,z+.012) for x,y,z in[top(u,.76-.13*r) for u in np.linspace(.2,.8,12)]],.026,ink,n=0,parent=q)
        for y in(-D*.54,D*.54):box((s*W_*.98,y*.97,.012),(.2,.16,.14),g,bev=.03,parent=q)
    tube([(0,.6,1.55),(.02,-.3,1.57),(.05,-1.0,1.5),(.1,-1.09,1.05)],.05,linen('EF5A48'))
    return dict(el=33,az=-24)
def st_klepon():
    dish('FFF3D8','2A9D8F',R=1.75);gr=[clay(c,rough=.55,clay=1.8) for c in('7CC63F','6DBA38')];rnd=random.Random(7);B=[]
    for i in range(5):a=i*2*pi/5+.2;B.append((.82*math.cos(a),.82*math.sin(a),.53,.43))
    B+=[(0,0,.54,.43)]
    for i in range(3):a=i*2*pi/3-1.3;B.append((.45*math.cos(a),.45*math.sin(a),1.08,.42))
    B.append((0,.02,1.6,.4))
    flakes=[]
    for i,(x,y,z,r) in enumerate(B):
        ball((x,y,z),r,gr[i%2],sc=(1,1,.95))
        for k in range(120):
            u=rnd.uniform(-.15,1);a=rnd.uniform(0,2*pi);q=math.sqrt(1-u*u);flakes.append((x+r*1.01*q*math.cos(a),y+r*1.01*q*math.sin(a),z+r*.96*u))
    for k in range(260):
        a=rnd.uniform(0,2*pi);d=1.4*math.sqrt(rnd.random());flakes.append((d*math.cos(a),d*math.sin(a),.135))
    white=M('coco','FFFDF3',rough=.7,sss=.3,emit=.08);src=tube([(-.06,0,0),(0,.025,.012),(.06,0,0)],[.014,.022,.012],white,n=4)
    def put(o,i):o.location=flakes[i];o.rotation_euler=(rnd.uniform(-.5,.5),rnd.uniform(-.5,.5),rnd.uniform(0,6.3));o.scale=(rnd.uniform(.8,1.3),)*3
    copies(src,len(flakes),put)
    pan=leafm('3F9E45')
    leaf(1.0,.3,pan,loc=(.75,.75,.17),rot=(0,-.12,.55),bend=.2,rib=leafm('7DCB62'));leaf(.85,.26,pan,loc=(.95,.6,.17),rot=(0,-.1,-.05),bend=.15,rib=leafm('7DCB62'))
    return dict(el=30,az=-8)
def date_fruit(loc,rz,L,r,m,ry=0):
    o=ball(loc,r,m,seg=56);me=o.data;ph=random.random()*9
    for v in me.vertices:
        x,y,z=v.co;a=math.atan2(y,x);t=z/r;k=1+.085*math.sin(a*9+ph+3*t+1.4*math.sin(5*t+a))*(1-t*t)+.045*math.sin(a*5+7*t+ph)
        v.co=(x*k,y*k,z*L/r)
    o.rotation_euler=(0,pi/2+ry,rz);return o
def st_kurma():
    tray=wood('E0A055',mix=.9);dk=wood('A8662F',mix=1)
    plate(rrect(3.3,2.1,.55),.16,dk,bev=.05,flat=True,loc=(0,0,.08))
    plate(rrect(3.45,2.25,.6),.34,tray,bev=.09,flat=True,holes=[rrect(3.0,1.8,.42)],loc=(0,0,.27))
    for s in(-1,1):tube([(s*1.68,-.55,.3),(s*1.98,-.42,.36),(s*2.02,0,.37),(s*1.98,.42,.36),(s*1.68,.55,.3)],.13,dk)
    ms=[M('date%d'%i,c,tx='leather_white',scale=1.4,mix=.55,bump=1.1,rough=.24,coat=.5,spec=.6) for i,c in enumerate(('7A2A0C','621F0A','94390F'))];cap=clay('F2C46A')
    random.seed(4);P=[(-1.08,-.42,.36,.3),(-1.0,.4,.36,-.2),(-.36,-.45,.36,-.15),(-.3,.4,.36,.35),(.34,-.44,.36,.2),(.4,.42,.36,-.3),(1.05,-.4,.36,-.25),(1.08,.4,.36,.15),(-.72,-.02,.74,.5),(.02,.04,.76,-.25),(.74,-.02,.74,.35),(-.33,.02,1.08,-.1),(.4,0,1.08,.3)]
    for i,(x,y,z,a) in enumerate(P):
        L=.43+random.random()*.05;date_fruit((x,y,z),a+(random.random()-.5)*.3,L,.25,ms[i%3],ry=random.uniform(-.12,.12))
        if y<0 or z>.5:ball((x-L*.97*math.cos(a),y-L*.97*math.sin(a),z),.065,cap,sc=(.8,1,1))
    return dict(el=34,az=-18)
def st_lentera():
    g=gold('FFB82E',rough=.26);dk=gold('D98A20');n=6
    def hexa(z,r,h,m):cyl((0,0,z),r,h,m,seg=n,bev=.03,smooth=False,rot=(0,0,pi/6+pi/6))
    for i in range(3):a=i*2*pi/3+pi/2+.25;ball((.6*math.cos(a),.6*math.sin(a),.1),.12,dk)
    for i in range(3):a=i*2*pi/3-pi/2+.25;ball((.6*math.cos(a),.6*math.sin(a),.1),.12,dk)
    hexa(.17,.8,.14,g);hexa(.3,.55,.2,dk);hexa(.49,.76,.13,g)
    cols=['2A9D8F','EF5A48','8F6BF0'];R=.6;ap=R*math.cos(pi/6)
    cyl((0,0,.62),.34,1.2,light('FFD066',1.6),seg=24)
    for i in range(n):
        a=pi/6*0+i*2*pi/n-pi/2+.0;q=group(loc=(ap*math.cos(a),ap*math.sin(a),.62),rot=(0,0,a+pi/2))
        o=arch(.21,.72,1.3)
        plate(o,.03,M('pane',cols[i%3],glass=.35,rough=.2,emit=.75),bev=.008,parent=q)
        plate([(-.31,0),(.31,0),(.31,1.2),(-.31,1.2)],.09,g,bev=.025,holes=[[(x,max(z,.07)) for x,z in o]],parent=q,loc=(0,-.01,0))
        tube([(x,-.07,max(z,.07)) for x,z in o],.035,dk,n=0,cyclic=True,parent=q)
        plate(star(.14,.08,8,soft=.15),.07,g,bev=.02,parent=q,loc=(0,-.04,.62))
        for sx in(-.25,.25):ball((sx,-.06,1.08),.045,dk,parent=q)
    for i in range(n):a=i*2*pi/n-pi/2+pi/6;tube([(R*math.cos(a),R*math.sin(a),.6),(R*math.cos(a),R*math.sin(a),1.86)],.065,dk,n=0);ball((.8*math.cos(a),.8*math.sin(a),2.06),.085,g)
    hexa(1.82,.74,.11,g);hexa(1.92,.86,.13,dk)
    lathe([(.64,0),(.72,.14),(.72,.3),(.58,.52),(.34,.7),(.14,.82),(.11,.92),(0,.93)],g,smooth_line=8,loc=(0,0,2.04))
    for i in range(12):a=i*pi/6+.1;tube([(r*math.cos(a)*1.0,r*math.sin(a),2.04+z) for r,z in((.66,.02),(.73,.2),(.69,.38),(.5,.6),(.24,.78))],.032,dk,n=8)
    cyl((0,0,2.94),.2,.1,dk);ball((0,0,3.13),.13,g);tube([(.21*math.cos(a),0,3.44+.21*math.sin(a)) for a in np.linspace(0,2*pi,25)[:-1]],.06,g,cyclic=True,n=3)
    glow((0,-.1,1.2),8)
    return dict(el=12,az=-8)
def st_madu():
    def amber(mid,edge,e):
        m=M('honey',mid,rough=.06,spec=.8,coat=.8);N,L=m.node_tree.nodes,m.node_tree.links;b=N['Principled BSDF']
        lw=N.new('ShaderNodeLayerWeight');lw.inputs['Blend'].default_value=.45;x=N.new('ShaderNodeMix');x.data_type='RGBA';L.new(lw.outputs['Facing'],x.inputs[0]);x.inputs[6].default_value=(*lin(mid),1);x.inputs[7].default_value=(*lin(edge),1)
        L.new(x.outputs[2],b.inputs['Base Color']);L.new(x.outputs[2],b.inputs['Emission Color']);b.inputs['Emission Strength'].default_value=e;return m
    honey=amber('F7A800','B04A00',.28);deep=amber('E07800','A04000',.2);gl=M('jar','FFFFFF',glass=.95,rough=.02,spec=.9,coat=.6)
    lathe([(0,.0),(.74,.02),(1.02,.22),(1.13,.65),(1.06,1.12),(.88,1.4),(.72,1.52),(0,1.53)],honey,smooth_line=8)
    lathe([(0,.0),(.76,.015),(1.0,.18),(1.04,.26),(.9,.2),(0,.18)],deep,smooth_line=6)
    revolve([(.7,1.5),(.68,1.82)],gl)
    revolve([(.68,1.78),(.78,1.8),(.78,1.9),(.68,1.93)],gl,n=4)
    wd=wood('D9913F',mix=1.1);cyl((0,0,1.9),.84,.3,wd,bev=.1);cyl((0,0,2.19),.5,.08,wood('B97430'),bev=.03)
    rp=rope('F0C77A')
    for z in(1.63,1.74):tube([(.72*math.cos(a),.72*math.sin(a),z) for a in np.linspace(0,2*pi,49)[:-1]],.062,rp,n=0,cyclic=True)
    for s in(-1,1):tube([(.05,-.76,1.69),(.05+s*.3,-.93,1.78),(.05+s*.34,-.98,1.56),(.05,-.8,1.67),(.05+s*.18,-1.02,1.35),(.05+s*.24,-1.1,1.14)],.05,rp,n=10)
    ball((.05,-.8,1.68),.11,rp)
    # dipper
    g=group(loc=(1.45,-.55,.34),rot=(0,.34,0));w2=wood('F0B45C',mix=1)
    for z,r in((-.24,.2),(-.08,.29),(.09,.31),(.26,.27),(.41,.18)):cyl((0,0,z-.05),r,.11,w2,bev=.04,parent=g)
    cyl((0,0,-.3),.11,.8,honey,parent=g);tube([(0,0,.35),(0,0,1.75)],.085,w2,n=0,parent=g);ball((0,0,1.78),.14,w2,parent=g)
    lathe([(0,0),(.5,0),(.62,.04),(.4,.09),(0,.1)],honey,loc=(1.35,-.6,0),sc=(1,.75,1),smooth_line=5)
    return dict(el=16,az=-6)
def planar(o,fn):
    lay=o.data.uv_layers.new(name='u')
    for p in o.data.polygons:
        for li in p.loop_indices:lay.data[li].uv=fn(o.data.vertices[o.data.loops[li].vertex_index].co)
def cake_pics():
    from PIL import ImageFilter
    S=512;rnd=random.Random(8);im=Image.new('RGB',(S,S),'#FFBE3C');d=ImageDraw.Draw(im)
    for r,c in((.45,'#F29A1E'),(.34,'#E07F14'),(.2,'#CC6A10')):d.ellipse([S*(.5-r),S*(.5-r),S*(.5+r),S*(.5+r)],fill=c)
    im=im.filter(ImageFilter.GaussianBlur(20));d=ImageDraw.Draw(im)
    for i in range(140):
        x,y=rnd.random()*S,rnd.random()*S;r=rnd.uniform(5,17);d.ellipse([x-r,y-r,x+r,y+r*.8],fill=rnd.choice(('#C46512','#E58A1C','#FFB53A')))
    top=T+'cake_top.png';im.filter(ImageFilter.GaussianBlur(5)).save(top)
    im=Image.new('RGB',(S,S),'#FFD35A');d=ImageDraw.Draw(im);P=[]
    while len(P)<170:
        x,y,r=rnd.random()*S,rnd.random()*S,rnd.uniform(7,22)
        if all((x-a)**2+(y-b)**2>(r+c+5)**2 for a,b,c in P):P.append((x,y,r))
    for x,y,r in P:
        for dx in(-S,0,S):
            for dy in(-S,0,S):d.ellipse([x+dx-r*.7,y+dy-r,x+dx+r*.7,y+dy+r],fill='#C9750F');d.ellipse([x+dx-r*.45,y+dy-r*.45,x+dx+r*.55,y+dy+r*.75],fill='#E99A1E')
    c=T+'cake_crumb.png';im.save(c);return top,c
def st_martabak():
    dish('FFF3D8','2F86DD',R=2.05)
    tp,cp=cake_pics()
    top=M('cake',pic=tp,tx='plastered_wall',scale=1.1,mix=.25,bump=.8,rough=.3,sss=.15,coat=.35);crumb=M('crumb',pic=cp,tx='hessian_230',scale=2,mix=.2,bump=1,rough=.75,sss=.2)
    choc=[M('choc',c,rough=.18,coat=.5) for c in('4A1F0C','6E3012')];ch=clay('FFE25A',rough=.4,emit=0);R=1.5
    def uvs(o,fn):
        lay=o.data.uv_layers.new(name='u')
        for p in o.data.polygons:
            for li in p.loop_indices:lay.data[li].uv=fn(o.data.vertices[o.data.loops[li].vertex_index].co)
    def sector(a0,a1,prof,parent,n=60,R=R):
        """thick pancake piece between two angles; prof = [(r/R, z)] of its edge"""
        m=len(prof);v=[]
        for i in range(n+1):
            a=a0+(a1-a0)*i/n
            for r,z in prof:v.append((r*R*math.cos(a),r*R*math.sin(a),z))
        f=[(i*m+j,(i+1)*m+j,(i+1)*m+j+1,i*m+j+1) for i in range(n) for j in range(m-1)]
        o=mesh(v,f,top,parent=parent);uvs(o,lambda c:(c.x/(2.1*R)+.5,c.y/(2.1*R)+.5))
        for i,a in((0,a0),(n,a1)):
            q=[v[i*m+j] for j in range(m)];c=mesh(q,[tuple(range(m))[::1 if i==0 else -1]],crumb,parent=parent,smooth=False)
            uvs(c,lambda p:((p.x*math.cos(a)+p.y*math.sin(a))*.9,p.z*.9))
        return o
    low=[(0,0),(.9,0),(.97,.06),(1.0,.17),(.97,.3),(.9,.34),(.5,.34),(0,.34)]
    up=[(0,0),(.5,0),(.93,0),(.98,.05),(1.0,.14),(.96,.27),(.86,.37),(.65,.43),(.35,.46),(0,.47)]
    rnd=random.Random(12)
    def sprinkle(n,pos,m):
        src=tube([(-.085,0,0),(.085,0,0)],.036,m,n=0);P=[pos() for _ in range(n)]
        def put(o,i,P=P):o.location=P[i];o.rotation_euler=(0,rnd.uniform(-.5,.5),rnd.uniform(0,6.3))
        copies(src,len(P),put)
    def shred(x,y,z,a,L=.2):
        dx,dy=math.cos(a)*L,math.sin(a)*L;tube([(x-dx,y-dy,z-.05),(x,y,z+.05),(x+dx,y+dy,z-.09)],.033,ch,n=4)
    def onrim(a0,a1,c,z0,z1,r0,r1):
        def f():
            a=rnd.uniform(a0,a1);r=R*rnd.uniform(r0,r1);return (c[0]+r*math.cos(a),c[1]+r*math.sin(a),rnd.uniform(z0,z1))
        return f
    # the folded half moon: fold at the back, open round edge to the front
    c=(-.3,.95);g=group(loc=(c[0],c[1],.13),rot=(0,0,-.08))
    sector(pi,2*pi,low,g)
    lid=group(parent=g,loc=(0,0,.56),rot=(-.13,0,0));sector(pi,2*pi,up,lid)
    mesh([(R*.9*math.cos(a),R*.9*math.sin(a),.45) for a in np.linspace(pi,2*pi,40)],[tuple(range(40))],choc[0],parent=g,smooth=False)
    for m in choc:sprinkle(150,onrim(pi+.05,2*pi-.05,c,.56,.82,.82,1.02),m)
    for i in range(70):
        x,y,z=onrim(pi+.1,2*pi-.1,c,.6,.86,.88,1.06)();shred(x,y,z,math.atan2(y-c[1],x-c[0])+rnd.uniform(-.9,.9))
    for a in(3.6,4.35,5.2,5.9):ball((c[0]+R*1.0*math.cos(a),c[1]+R*1.0*math.sin(a),.46),.14,choc[1],sc=(1,1,1.15))
    # one cut piece in front, showing its spongy face
    k=group(loc=(.42,-1.18,.13),rot=(0,0,pi+.04));R2=1.55;a0,a1=pi*1.07,pi*1.34
    sector(a0,a1,low,k,n=20,R=R2);sector(a0,a1,[(r,z+.56) for r,z in up],k,n=20,R=R2)
    o=sector(a0+.01,a1-.01,[(0,.34),(.96,.34),(.96,.56),(0,.56)],k,n=16,R=R2)
    for x in list(k.children)[-3:]:x.data.materials[0]=choc[0]
    for i in range(54):
        a=a0-.012 if i<22 else a1+.012 if i<30 else rnd.uniform(a0,a1);r=rnd.uniform(.08,.98)*R2 if i<30 else R2*.99
        x,y,z=r*math.cos(a),r*math.sin(a),rnd.uniform(.41,.6)
        if i%2:
            d=a+rnd.uniform(-.2,.2);tube([(x-.12*math.cos(d),y-.12*math.sin(d),z-.04),(x,y,z+.04),(x+.12*math.cos(d),y+.12*math.sin(d),z-.05)],.032,ch,n=4,parent=k)
        else:ball((x,y,z),.075,choc[i%4//2],sc=(1.3,1,.8),seg=16,parent=k)
    box((-.45,-.62,1.17),(.46,.38,.2),clay('FFE46B',rough=.25,coat=.4),bev=.09,rot=(.08,0,.35))
    return dict(el=31,az=-6)
def st_monas():
    w=stone('FFF9EC',scale=1.2,mix=.4);tr=stone('E6D2AE');g=gold('FFC02A',rough=.24)
    def frustum(z,a,b,h,m,bev=.04):
        v=[(sx*a,sy*a,z) for sx,sy in((-1,-1),(1,-1),(1,1),(-1,1))]+[(sx*b,sy*b,z+h) for sx,sy in((-1,-1),(1,-1),(1,1),(-1,1))]
        mesh(v,[(3,2,1,0),(4,5,6,7),(0,1,5,4),(1,2,6,5),(2,3,7,6),(3,0,4,7)],m,bev=bev,smooth=True)
    grass=M('grass','55B848',tx='hessian_230',scale=1.5,mix=.45,bump=.8,rough=.85,clay=1)
    frustum(0,1.15,1.15,.16,grass,.06);frustum(.16,.95,.95,.2,tr);frustum(.36,.8,.8,.18,w)
    for i in range(3):box((0,-.98-.1*i,.34-.08*i),(.55,.14,.09),tr,bev=.02)
    frustum(.54,.48,.48,.34,w);frustum(.88,.52,1.02,.38,w,.06);frustum(1.26,1.08,1.08,.18,tr,.05)
    frustum(1.44,.52,.33,2.15,w,.08);frustum(3.59,.6,.6,.16,tr);frustum(3.75,.44,.44,.16,w)
    cyl((0,0,3.91),.34,.16,g,r2=.52)
    def fl(u,v):
        t=v;r=.58*math.sin(pi*(.18+.82*t))**.9*(1-.25*t);a=u*2*pi+t*2.2;r*=1+.22*math.sin(a*3-t*5)*(.3+t);return (r*math.cos(a)+.16*t*t*math.sin(t*4),r*math.sin(a),4.05+1.35*t)
    sheet(fl,72,24,M('flame','FFB61E',metal=.55,rough=.22,emit=.18,spec=.8))
    return dict(el=12,az=-24)
def st_pena():
    g=gold('FFC23C',rough=.22);body=M('lacq','D8432F',tx='oak_veneer_01',scale=1.3,mix=.55,bump=.3,rough=.15,coat=.7,spec=.6);blk=clay('2A2F55',rough=.25)
    a=Vector((-1.35,-.55,.02));b=Vector((.62,.1,2.55));d=(b-a).normalized();q=group(loc=tuple(a),rot=tuple(d.to_track_quat('Z','Y').to_euler()));L=(b-a).length
    nib=[(0,0),(.07,.1),(.2,.34),(.23,.55),(.16,.72),(-.16,.72),(-.23,.55),(-.2,.34),(-.07,.1)]
    n=group(parent=q,rot=(0,0,.0));face=d.to_track_quat('Z','Y').inverted()@Vector((0,-1,.25));n.rotation_euler=(0,0,math.atan2(face.x,-face.y))
    plate(nib,.09,g,bev=.03,parent=n);tube([(0,-.055,.04),(0,-.055,.43)],.012,blk,n=0,parent=n);ball((0,-.05,.45),.045,blk,parent=n,sc=(1,.4,1))
    cyl((0,0,.66),.17,.4,blk,r2=.22,parent=q);cyl((0,0,1.06),.27,.13,g,parent=q)
    lathe([(0,0),(.25,0),(.29,.3),(.3,1.0),(.28,1.5),(.22,1.66),(0,1.67)],body,loc=(0,0,1.19),parent=q,smooth_line=6)
    cyl((0,0,2.3),.315,.12,g,parent=q);lathe([(.24,0),(.25,.08),(.14,.2),(0,.23)],g,loc=(0,0,2.8),parent=q,smooth_line=6)
    tube([(.0,-.31,2.36),(0,-.4,2.2),(0,-.37,1.6),(0,-.36,1.45)],[.055,.06,.055,.07],g,parent=q)
    # ink bottle
    b_=group(loc=(.85,-.45,0));ink=M('ink','1646E8',rough=.05,coat=.8,spec=.8,emit=.22);gl=M('jar','FFFFFF',glass=.95,rough=.02,spec=.9,coat=.5)
    lathe([(0,0),(.62,0),(.76,.15),(.76,.62),(.62,.8),(.4,.87),(0,.88)],ink,smooth_line=6,parent=b_)
    revolve([(.38,.84),(.36,1.02)],gl,parent=b_,n=4)
    revolve([(.36,.98),(.45,1.0),(.45,1.1),(.35,1.11)],gl,parent=b_,n=4)
    cyl((0,0,1.1),.42,.3,g,parent=b_,bev=.07);[tube([(.42*math.cos(t),.42*math.sin(t),1.15),(.42*math.cos(t),.42*math.sin(t),1.34)],.025,gold('D99318'),n=0,parent=b_) for t in np.linspace(0,2*pi,21)[:-1]]
    revolve([(.765,.22),(.785,.24),(.785,.5),(.765,.53)],paper('FFF1C8'),parent=b_,n=3)
    revolve([(.785,.32),(.8,.34),(.8,.41),(.785,.43)],g,parent=b_,n=3)
    tube([(-1.35,-.57,.03),(-1.05,-.8,.03),(-.7,-.72,.03),(-.45,-.9,.03),(-.15,-.88,.03)],[.05,.07,.06,.045,.02],ink,n=10,sc=(1,1,.6))
    return dict(el=17,az=0)
def st_pinisi():
    g=group(rot=(0,0,0))
    woodm=wood('B9692F',mix=1.1);pole=wood('D98F45',mix=.9);red=paint('E4503E',wear=.7);cream=paint('FFF1D0',wear=.5,mix=.4);blue=paint('2F86DD',wear=.7);dk=wood('7A401F')
    N=48
    def half(x):
        """x along the ship -> (half width, keel z, rail z)"""
        t=(x+1.65)/3.3;w=.66*math.sin(pi*min(max(.16+.84*t,0),1))**.6 if t<1 else .02
        return max(w,.04),.05+.55*max(0,(t-.72)/.28)**2+.22*max(0,(.14-t)/.14)**2,.78+.55*max(0,(t-.55)/.45)**2+.34*max(0,(.45-t)/.45)**2
    def hull(x,v,s):
        w,k,r=half(x);a=v*pi/2;return (x,s*w*math.sin(a)**.7*(1 if v<1 else 1),k+(r-k)*(1-math.cos(a))**.9)
    bands=((0,.6,red),(.6,.72,cream),(.72,.86,blue),(.86,1.0,woodm))
    for s in(-1,1):
        for lo,hi,m in bands:sheet(lambda u,v,s=s,lo=lo,hi=hi:hull(-1.65+3.3*u,lo+(hi-lo)*v,s),60,8,m,thick=.05)
        for v in(.2,.4,):tube([(p[0],p[1]*1.035,p[2]) for p in[hull(x,v,s) for x in np.linspace(-1.55,1.55,30)]],.016,paint('B93A2D'),n=0)
        tube([hull(x,1,s) for x in np.linspace(-1.65,1.65,40)],.075,pole,n=0)
    xs=np.linspace(-1.65,1.65,30);deck=[(x,-half(x)[0]*.94,half(x)[2]-.12) for x in xs]
    sheet(lambda u,v:(-1.65+3.3*u,(2*v-1)*half(-1.65+3.3*u)[0]*.96,half(-1.65+3.3*u)[2]-.16),40,2,plank('E0AC66'))
    mesh([hull(-1.65,v,s) for s in(-1,1) for v in np.linspace(0,1,8)],[(i,i+1,i+9,i+8) for i in range(7)],woodm)
    # deck house at the back
    box((-1.05,0,1.14),(.66,.62,.38),woodm);box((-1.05,0,1.37),(.82,.76,.1),red,bev=.04)
    for x in(-1.2,-.9):box((x,-.32,1.14),(.14,.04,.18),dk,bev=.02)
    canvas=M('sail','FFE6AE',emit=.06,tx='rough_linen',scale=1.6,mix=.45,bump=.6,rough=.85,sheen=.3,sss=.25);seam=linen('E8C98A');rp=rope('E9C886')
    def quad(A,B,C,D,belly=.22):
        """sail: A B bottom corners, C D top (same order)"""
        A,B,C,D=map(np.array,(A,B,C,D))
        def f(u,v):
            p=(A*(1-u)+B*u)*(1-v)+(D*(1-u)+C*u)*v;return tuple(p+np.array((0,-belly*math.sin(pi*u)*math.sin(pi*(.12+.76*v)),0)))
        sheet(f,30,30,canvas,thick=.035)
        for v in(.3,.55,.8):tube([(q[0],q[1]-.025,q[2]) for q in[f(u,v) for u in np.linspace(.01,.99,20)]],.012,seam,n=0)
        for e in([f(u,0) for u in np.linspace(0,1,16)],[f(u,1) for u in np.linspace(0,1,16)],[f(0,v) for v in np.linspace(0,1,16)],[f(1,v) for v in np.linspace(0,1,16)]):tube(e,.022,rp,n=0)
    for x,h in((-.42,3.35),(.66,3.05)):
        tube([(x,0,.5),(x,0,h)],[.085,.06],pole,n=0);ball((x,0,h+.06),.1,gold())
        # fore-and-aft sail behind each mast, small topsail above
        quad((x-.08,0,1.55),(x-.95,0,1.6),(x-.82,0,2.38),(x-.08,0,2.55));tube([(x,0,1.52),(x-1.02,0,1.58)],.05,pole,n=0);tube([(x,0,2.54),(x-.88,0,2.38)],.045,pole,n=0)
        quad((x-.08,0,2.66),(x-.72,0,2.5),(x-.14,0,h-.1),(x-.08,0,h-.06),belly=.12)
    for a,b,c in(((.74,0,2.95),(2.25,0,1.62),(1.22,0,1.62)),((.72,0,2.45),(1.55,0,1.34),(.8,0,1.36))):
        A,B,C=map(np.array,(a,b,c))
        def f(u,v,A=A,B=B,C=C):p=A*(1-v)+(C*(1-u)+B*u)*v;return tuple(p+np.array((0,-.16*math.sin(pi*u)*math.sin(pi*v),0)))
        sheet(f,20,20,canvas,thick=.035);tube([a,b,c,a],.022,rp,n=0)
    tube([(1.45,0,1.12),(2.42,0,1.66)],[.085,.055],pole,n=0)
    for a,b in(((.66,0,3.08),(2.4,0,1.66)),((-.42,0,3.38),(.66,0,3.1)),((-.42,0,3.38),(-1.65,0,1.45))):tube([a,b],.018,rp,n=0)
    for x,h in((-.42,3.35),(.66,3.05)):plate([(0,0),(-.55,.02),(-.4,.13),(-.55,.26),(0,.24)],.04,linen('EF5A48'),bev=.01,loc=(x-.06,0,h+.1))
    return dict(el=10,az=-20)
def st_rajaampat():
    water=M('water','16C4C9',rough=.06,coat=.6,spec=.7,emit=.04);g=land(None,3.3,3.1)
    plate(rrect(3.3,3.1,.55,10),.24,water,bev=.1,flat=True,loc=(0,0,-.09),parent=g)
    rock=M('karst','E8CDA0',tx='plastered_wall',scale=1.1,mix=.75,bump=1.2,rough=.85,clay=1.4);moss=[clay(c,rough=.7,clay=2.2) for c in('2F9A45','4DB845','76CC48')];sand=clay('FFE1A0',rough=.9);foam=cloudm();shallow=M('shallow','7BEAD8',rough=.08,coat=.5,emit=.06)
    rnd=random.Random(9)
    for i,(x,y,r,h) in enumerate(((-.68,.55,.55,1.55),(.55,.75,.42,1.2),(.82,-.35,.48,.95),(-.2,-.5,.3,.68),(-1.05,-.6,.33,.55),(.1,.2,.2,.42))):
        cyl((x,y,0),r*1.5,.05,shallow,bev=.02)
        o=lathe([(r*.8,0),(r*.66,.16*h),(r*.84,.45*h),(r*.9,.7*h),(r*.84,.86*h),(r*.6,.95*h),(0,.97*h)],rock,loc=(x,y,.02),smooth_line=8,seg=40)
        for v in o.data.vertices:
            a=math.atan2(v.co.y,v.co.x);k=1+.13*abs(math.sin(a*3+i+v.co.z*2))-.08+.07*math.sin(a*11+i*2);v.co.x*=k;v.co.y*=k
        ball((x,y,h*.9),r*.86,moss[1],sc=(1,1,.55),seg=40)
        for n in range(int(34*r/.4)):
            t=rnd.random();a=rnd.uniform(0,2*pi);rr=r*.9*math.sqrt(1-t*t*.9)
            ball((x+rr*math.cos(a),y+rr*math.sin(a),h*.9+r*.5*t),r*rnd.uniform(.14,.22),moss[n%3],seg=14)
        for a,z,q in((-1.2,.62,.17),(-2.3,.4,.13),(-.3,.3,.12)):ball((x+r*.9*math.cos(a+i),y-abs(r*.9*math.sin(a+i)),h*z),r*q,moss[n%3],sc=(1,1,1.4),seg=16)
        for n in range(9):a=rnd.uniform(0,2*pi);ball((x+r*.95*math.cos(a),y+r*.95*math.sin(a),.04),.06+.03*rnd.random(),foam,sc=(1.3,1.3,.6),seg=12)
    for x,y,a in((-.55,-1.15,.3),(.5,-1.2,-.2),(1.25,.25,1.4),(-1.3,.1,1.2),(0,1.3,0)):
        tube([(x+math.cos(a)*u-math.sin(a)*.05*math.sin(u*14),y+math.sin(a)*u+math.cos(a)*.05*math.sin(u*14),.04) for u in np.linspace(-.22,.22,14)],[.012]+[.024]*12+[.012],foam,n=0)
    return dict(el=30,az=-30)
def st_toba():
    g=land(None,3.3,3.1)
    water=M('water','1F9BE0',rough=.06,coat=.6,spec=.7,emit=.04)
    grass=M('grass','5CBE47',tx='hessian_230',scale=1.6,mix=.45,bump=.8,rough=.85,clay=1);dg=M('grass2','3C9B43',tx='hessian_230',scale=1.6,mix=.45,bump=.8,rough=.85,clay=1);sand=clay('F2D088',rough=.9);peak=M('peak','A8CF55',tx='hessian_230',scale=1.6,mix=.45,bump=.8,rough=.85,clay=1)
    def lake(x,y):
        a=math.atan2(y,x);return math.hypot(x/1.12,(y+.18)/.98)/(1+.12*math.sin(3*a+.5)+.07*math.sin(5*a+2))
    def height(x,y):
        d=lake(x,y)
        if d<1:return -.12
        a=math.atan2(y,x);back=.35+.65*max(0,math.sin(a))**.6+.12*max(0,-math.cos(a))
        ridge=(.72+.28*math.sin(a*7+1)+.16*math.sin(a*13))*back
        return .02+min((d-1)/.42,1)**1.3*ridge*.95
    W_,D=1.64,1.54;N=420
    def f(u,v):
        x,y=(2*u-1)*W_,(2*v-1)*D;r=.55;qx,qy=max(abs(x)-(W_-r),0),max(abs(y)-(D-r),0);l=math.hypot(qx,qy)
        if l>r:x=math.copysign(W_-r+qx*r/l,x);y=math.copysign(D-r+qy*r/l,y)
        e=min(1,(r-math.hypot(max(abs(x)-(W_-r),0),max(abs(y)-(D-r),0)))/.14 if (abs(x)>W_-r and abs(y)>D-r) else min(W_-abs(x),D-abs(y))/.14)
        h=height(x,y);e=max(0,e);return (x,y,h if h<0 else h*e**.5+.02)
    o=sheet(f,N,N,grass);M2(o,dg,sand,peak)
    for p in o.data.polygons:
        c=np.mean([o.data.vertices[i].co for i in p.vertices],axis=0);d=lake(c[0],c[1])
        p.material_index=2 if d<1.08 else 3 if c[2]>.62 else 1 if math.sin(c[0]*5+c[1]*3)*math.sin(c[1]*4)>.15 else 0
    plate([(x*.97,y*.97) for x,y in rrect(3.3,3.1,.55,10)],.06,water,bev=.02,flat=True,loc=(0,0,-.03))
    plate(rrect(3.3,3.1,.55,10),.22,grass,bev=.07,flat=True,holes=[rrect(3.1,2.9,.47,10)],loc=(0,0,-.085),parent=g)
    # island in the lake
    def blob(rx,ry,cx,cy):return [(cx+rx*(1+.1*math.sin(3*a))*math.cos(a),cy+ry*(1+.1*math.sin(4*a+1))*math.sin(a)) for a in np.linspace(0,2*pi,50)[:-1]]
    plate(blob(.52,.36,.02,-.2),.12,sand,bev=.04,flat=True,loc=(0,0,.03));plate(blob(.44,.29,.02,-.2),.22,grass,bev=.1,flat=True,loc=(0,0,.11))
    pine=clay('1F7A3C',rough=.7,clay=1.5);pine2=clay('2E9446',rough=.7,clay=1.5)
    def tree(x,y,z,s,m):cyl((x,y,z-.04),.035*s/.2,.1,wood('8A4A24'),seg=8);lathe([(0,0),(.55*s,.08*s),(.3*s,.6*s),(.06*s,1.25*s),(0,1.3*s)],m,loc=(x,y,z+.04),smooth_line=5,seg=20)
    for x,y,s in((-.2,-.18,.24),(.06,-.08,.3),(.26,-.26,.2),(-.05,-.34,.18)):tree(x,y,.2,s,pine)
    rnd=random.Random(3);placed=[]
    while len(placed)<70:
        x,y=rnd.uniform(-1.5,1.5),rnd.uniform(-1.4,1.4);h=height(x,y)
        if 1.12<lake(x,y) and h<.6 and min(1.64-abs(x),1.54-abs(y))>.12 and abs(x)+abs(y)<2.6 and all((x-a)**2+(y-b)**2>.022 for a,b in placed):
            placed.append((x,y));tree(x,y,h,rnd.uniform(.14,.2),(pine,pine2)[len(placed)%2])
    return dict(el=36,az=-28)
def lumpy(o,a,sc,seed=0):
    for v in o.data.vertices:
        p=v.co;k=1+a*(math.sin(p.x*sc+seed)*math.sin(p.y*sc*1.3+seed*2)+math.sin(p.z*sc*1.7+seed*3)*.7);v.co=p*k
    return o
def meat(loc,size,m,rot=(0,0,0),seed=0,bev=.14):
    o=box(loc,size,m,bev=bev,rot=rot)
    s=o.modifiers.new('r','REMESH');s.mode='VOXEL';s.voxel_size=.035;s.use_smooth_shade=True
    t=bpy.data.textures.new('n%d'%seed,'CLOUDS');t.noise_scale=.16;d=o.modifiers.new('d','DISPLACE');d.texture=t;d.strength=.09;d.mid_level=.5;d.texture_coords='LOCAL'
    return o
def st_rendang():
    bowl('2F86DD','FFF3D8','FFF3D8',R=1.6,H=1.05)
    sauce=M('sauce','8A2E08',rough=.12,coat=.7,spec=.7,clay=2.2,emit=.02);beef=[M('beef%d'%i,c,tx='leather_white',scale=1.1,mix=.55,bump=1.6,rough=.2,coat=.6,spec=.7) for i,c in enumerate(('7E2E0C','93390E','6A240A'))]
    lathe([(0,.93),(1.0,.92),(1.45,.86)],sauce,smooth_line=6)
    rnd=random.Random(5)
    P=[(-.78,-.35,1.05,.5),(0,-.72,1.03,-.2),(.76,-.34,1.06,.35),(.82,.45,1.04,-.6),(.05,.72,1.04,.2),(-.75,.45,1.04,-.3),(-.05,-.02,1.1,.8),(-.38,.14,1.5,-.4),(.38,-.14,1.48,.5),(.18,.42,1.43,1.1),(-.1,-.36,1.46,.1)]
    for i,(x,y,z,a) in enumerate(P):meat((x,y,z),(.66,.58,.48),beef[i%3],rot=(rnd.uniform(-.25,.25),rnd.uniform(-.25,.25),a),seed=i)
    g1=leafm('4FAE3E');rib=leafm('B7D85A')
    leaf(.85,.26,g1,loc=(-.12,.02,1.78),rot=(.15,-.25,2.5),bend=.14,rib=rib);leaf(.75,.23,g1,loc=(.05,0,1.76),rot=(-.1,-.2,.5),bend=.1,rib=rib)
    red=clay('E8331C',rough=.22,coat=.5);gn=leafm('4C9C30')
    for pts in([(-.75,-.75,1.22),(-.4,-.92,1.34),(-.02,-.98,1.28),(.22,-1.1,1.18)],[(.55,.1,1.7),(.82,-.12,1.66),(1.1,-.2,1.46),(1.22,-.34,1.28)]):
        tube(pts,[.11,.13,.09,.025],red,n=10);tube([pts[0],tuple(np.array(pts[0])+(-.14,.06,.06))],[.055,.035],gn,n=4)
    for i in range(26):a=rnd.uniform(0,6.3);d=rnd.uniform(.95,1.3);ball((d*math.cos(a),d*math.sin(a),.93),rnd.uniform(.035,.06),clay(rnd.choice(('D9771E','F2A93B','B4481A')),rough=.25),sc=(1,1,.6),seg=12)
    return dict(el=33,az=-10)
def st_sate():
    dish('FFF3D8','45B06C',R=1.85)
    meatm=[M('sate%d'%i,c,tx='leather_white',scale=1.2,mix=.45,bump=1.3,rough=.18,coat=.7,spec=.7) for i,c in enumerate(('B4581A','9C4410','C96A20'))];char=M('char','4A1C08',rough=.25,coat=.5);stick=wood('FFD48A',mix=.7)
    rnd=random.Random(3)
    for k,(x0,y0) in enumerate(((-.72,.66),(-.42,.18),(-.55,-.32),(-.3,-.82))):
        g=group(loc=(x0,y0,.36),rot=(0,0,.3))
        tube([(-1.35,0,0),(1.7,0,.0)],.068,stick,n=0,parent=g);ball((1.7,0,0),.08,stick,parent=g)
        for i in range(4):
            x=-.82+i*.47
            o=meat((x,0,.0),(.45,.42,.42),meatm[(i+k)%3],rot=(rnd.uniform(-.3,.3),rnd.uniform(-.15,.15),rnd.uniform(-.15,.15)),seed=k*4+i,bev=.15);o.parent=g
            for dx in(-.09,.09):tube([(x+dx+u*.6,u,.212-2.2*u*u) for u in np.linspace(-.16,.16,9)],.022,char,n=0,parent=g)
    bx,by=1.12,-.5
    bowl('EF5A48','FFF3D8','FFF3D8',R=.62,H=.46,loc=(bx,by,.11))
    pn=M('peanut','D98A2A',rough=.2,coat=.5,clay=2.5,sss=.15);lathe([(0,.51),(.4,.5),(.57,.44)],pn,loc=(bx,by,0),smooth_line=6)
    for i in range(30):a=rnd.uniform(0,6.3);d=.48*math.sqrt(rnd.random());ball((bx+d*math.cos(a),by+d*math.sin(a),.515),rnd.uniform(.025,.045),clay(rnd.choice(('F2C56A','B4641C'))),seg=10)
    for dx,dy in((-.12,.05),(.14,-.1),(.08,.16)):tube([(bx+dx-.07,by+dy,.54),(bx+dx,by+dy+.03,.56),(bx+dx+.07,by+dy,.54)],.022,clay('E8331C'),n=4)
    # pools of soy glaze under the skewers
    for x,y,r in((-.9,-.25,.35),(-.2,.1,.5),(.1,-.85,.3)):ball((x,y,.12),r,M('kecap','5C2408',rough=.08,coat=.8),sc=(1.3,.75,.07))
    return dict(el=40,az=-12)
def st_soto():
    bowl('EF5A48','FFF3D8','FFF3D8',R=1.6,H=1.1)
    broth=M('broth','DDB000',rough=.12,coat=0,emit=.04,spec=.25,clay=.6)
    lathe([(0,.98),(1.0,.97),(1.46,.93)],broth,smooth_line=6)
    rnd=random.Random(11);noo=M('noodle','FFF3B8',rough=.3,sss=.3,emit=.12)
    for k in range(26):
        x,y=rnd.uniform(-.55,.25),rnd.uniform(-.55,.55);a=rnd.uniform(0,6.3);pts=[]
        for i in range(6):a+=rnd.uniform(.5,1.1);pts.append((x+.34*math.cos(a)+rnd.uniform(-.08,.08),y+.3*math.sin(a),1.07+rnd.uniform(0,.24)*(1-abs(x))))
        tube(pts,.047,noo,n=8)
    chick=M('chick','E9A445',tx='leather_white',scale=1.3,mix=.5,bump=1.2,rough=.35,coat=.3)
    for i in range(26):
        x,y=.5+rnd.uniform(-.38,.38),.32+rnd.uniform(-.38,.38);a=rnd.uniform(0,6.3);z=1.12+rnd.uniform(0,.22)*(1-math.hypot(x-.5,y-.32))
        tube([(x-.2*math.cos(a),y-.2*math.sin(a),z-.03),(x,y,z+.04),(x+.2*math.cos(a),y+.2*math.sin(a),z-.04)],[.035,.07,.035],chick,n=6)
    tofu=M('tofu','FFD45A',rough=.4,sss=.3,clay=1.5)
    for x,y,a in((-.95,.15,.3),(-.62,.72,-.4),(.32,-.62,.7)):meat((x,y,1.1),(.36,.36,.28),tofu,rot=(.15,-.1,a),seed=int(x*9)+20,bev=.08)
    herb=[leafm('3FA040'),leafm('86CC4A')]
    for i in range(34):
        a=rnd.uniform(0,6.3);d=1.1*math.sqrt(rnd.random());x,y=d*math.cos(a),d*math.sin(a);box((x,y,1.3-.16*d),(.13,.08,.05),herb[i%2],bev=.02,rot=(rnd.uniform(-.4,.4),rnd.uniform(-.4,.4),rnd.uniform(0,6.3)))
    for a in(.2,2.3,4.0):leaf(.34,.15,herb[0],loc=(-.05,.0,1.38),rot=(0,-.15,a),bend=.05,saw=.3,teeth=4,nu=40)
    for i in range(14):x,y=rnd.uniform(-.8,.9),rnd.uniform(-.8,.3);tube([(x,y,1.22),(x+.08,y+.03,1.25),(x+.15,y,1.22)],.03,clay('A8521A',rough=.4),n=4)
    # lime half-moon standing in the soup
    g=group(loc=(.92,.38,1.28),rot=(.12,.1,-.45))
    def half(r):return [(r*math.cos(a),r*math.sin(a)) for a in np.linspace(0,pi,30)]
    plate(half(.7),.26,leafm('4DB52E',rough=.35),bev=.07,parent=g)
    plate(half(.59),.28,clay('F4FFD0'),bev=.03,parent=g,loc=(0,0,.035))
    for i in range(4):
        a0,a1=i*pi/4+.05,(i+1)*pi/4-.05;plate([(.1*math.cos((a0+a1)/2),.1*math.sin((a0+a1)/2)+.02)]+[(.5*math.cos(a),.5*math.sin(a)+.02) for a in np.linspace(a0,a1,8)],.3,M('lime','B4E63A',rough=.12,coat=.6,emit=.1,clay=2),bev=.025,parent=g,loc=(0,0,.05))
    return dict(el=33,az=-10)
def st_terumbu():
    sand=M('sand','FFD98A',tx='plastered_wall',scale=1.4,mix=.45,bump=1,rough=.9,clay=1.8)
    lathe([(0,0),(1.6,0),(1.68,.1),(1.45,.27),(.9,.36),(0,.4)],sand,smooth_line=8,sc=(1,.78,1))
    def cm(c):return clay(c,rough=.55,clay=2,sss=.2)
    def branch(base,col,H,seed,r=.14):
        m=cm(col);rnd=random.Random(seed);b=Vector(base)
        def grow(p,d,L,rr,n):
            q=p+d*L*.5+Vector((rnd.uniform(-.04,.04),0,0));e=p+d*L+Vector((0,0,.12*L))
            tube([tuple(p),tuple(q),tuple(e)],[rr,rr*.9,rr*.8],m,n=8);ball(tuple(e),rr*.95 if n==0 else rr*.82,m,seg=20)
            if n>0:
                for s in(-1,1):grow(p.lerp(e,.55 if s<0 else .95),(d+Vector((s*rnd.uniform(.55,.85),rnd.uniform(-.25,.25),.15))).normalized(),L*.7,rr*.8,n-1)
        grow(b,Vector((0,0,1)),H,r,2)
    branch((-.35,.35,.3),'F5523E',1.05,1,.17);branch((.8,.3,.3),'1FB8B0',.82,2,.14)
    # tube sponges
    for x,y,h,r in((.12,-.02,1.0,.2),(.45,.1,.72,.17),(-.12,-.18,.6,.16),(.33,-.28,.45,.14)):
        m=cm('9C6CF2');tilt=(x-.15)*.35
        g=group(loc=(x,y,.3),rot=(0,tilt,0))
        revolve([(r*.8,0),(r*.85,h*.5),(r,h*.9),(r*1.22,h),(r*.95,h+.07),(r*.7,h),(r*.65,h-.2),(.01,h-.25)],m,parent=g,seg=40)
        revolve([(r*1.2,h-.01),(r*1.06,h+.07),(r*.86,h+.055)],cm('C9A6FF'),parent=g,seg=40,n=4)
    # brain coral
    o=ball((-.92,-.2,.42),.52,cm('FFB21E'),sc=(1,.95,.8),seg=128)
    for v in o.data.vertices:
        p=v.co/.52;k=1+.075*math.sin(9*p.x+3*math.sin(6*p.z))*math.sin(8*p.y+3*math.sin(7*p.x))**1+.0;w=abs(math.sin(7*p.x+2.5*math.sin(5*p.y+p.z*3)+4*p.z));v.co*=.9+.15*w**.4
    # sea fan
    f=cm('FF6FB0')
    def fan(c,R):
        x,y,z=c
        for i,a in enumerate(np.linspace(.35,pi-.35,7)):
            tube([(x,y,z),(x+R*.5*math.cos(a),y,z+R*.55*math.sin(a)),(x+R*math.cos(a+.08*math.sin(i*3)),y,z+R*math.sin(a))],[.07,.055,.04],f,n=8);ball((x+R*math.cos(a+.08*math.sin(i*3)),y,z+R*math.sin(a)),.07,f,seg=16)
        for k in(.45,.75):tube([(x+R*k*math.cos(a),y,z+R*k*math.sin(a)) for a in np.linspace(.35,pi-.35,9)],.04,f,n=8)
    fan((-1.02,.45,.25),.95)
    # knobbly clumps
    for cx,cy,col,s in((1.08,-.22,'FF7E5F',1.0),(-.3,-.62,'35C7A8',.75)):
        m=cm(col);rnd=random.Random(int(cx*10))
        for i in range(30):
            a=i*2.4;t=(i/30)**.5;ux,uy=math.cos(a)*t,math.sin(a)*t;hz=math.sqrt(max(0,1-t*t*.85));tube([(cx+ux*.2*s,cy+uy*.2*s,.32),(cx+ux*.42*s,cy+uy*.36*s,.34+.4*hz*s)],[.09*s,.075*s],m,n=4);ball((cx+ux*.42*s,cy+uy*.36*s,.34+.4*hz*s),.085*s,m,seg=14)
    for x,y,c in((.55,-.68,'FFF1DC'),(-1.25,-.55,'F5523E'),(1.4,.15,'FFD02E'),(.05,-.82,'9C6CF2')):ball((x,y,.3),.1,cm(c),sc=(1.3,1,.7),seg=20)
    for x,y,a in((.75,-.6,.4),(-.68,-.66,2.5),(.2,-.55,1.7)):
        for i in range(3):leaf(.45,.07,leafm('4FC05A'),loc=(x,y,.3),rot=(0,-1.0-.2*i,a+i*1.6),bend=.12,thick=.06)
    return dict(el=17,az=-6)
def st_zaitun():
    bark=M('bark','A8682F',tx='oak_veneer_01',scale=1.5,mix=.9,bump=1.4,rough=.75)
    S=[(-1.55,0,.0),(-.95,0,.55),(-.3,0,1.0),(.35,0,1.55),(.9,0,2.15),(1.35,0,2.75)]
    tube(S,[.14,.12,.105,.085,.07,.05],bark,n=14);ball(S[0],.14,clay('E9B675'),sc=(1,1,1))
    lm=[leafm('3E9C50',rough=.4),leafm('6DB85A',rough=.4)];rib=leafm('C4DF8A')
    for k,(i,ang,L,y) in enumerate(((1,2.2,1.05,.1),(1,-.12,1.15,.05),(2,1.75,1.15,-.02),(2,.1,1.0,.14),(3,2.4,1.1,.08),(3,.0,1.15,-.04),(4,1.85,1.05,.1),(4,.3,1.05,.02),(5,1.15,.9,0))):
        x,_,z=S[i];g=group(loc=(x,y,z),rot=(0,-ang,0));tube([(0,0,0),(.2,0,.0)],.045,bark,n=0,parent=g)
        h=group(parent=g,loc=(.12,0,0),rot=(pi/2+(.35 if k%2 else -.3),0,0));leaf(L*1.05,.31,lm[k%2],parent=h,bend=.12 if k%2 else -.1,cup=.35,rib=rib,p=.75,thick=.07)
    ol=[M('olive',c,rough=.22,coat=.6,spec=.7,clay=.4) for c in('A8C930','7FAA1E','6B2F63')]
    for x,z,tx,tz,m,y,r in((-.62,.22,-.8,.72,0,-.28,.27),(-.12,.5,-.3,1.0,1,-.34,.29),(.34,.95,.35,1.52,0,-.36,.29),(.98,1.48,.75,1.98,2,-.28,.27),(.62,.6,.35,1.5,1,-.18,.25)):
        a=math.atan2(tx-x,tz-z);r*=1.1;ball((x,y,z),r,ol[m],sc=(1,1,1.32),rot=(0,a,0))
        p=(x+math.sin(a)*r*1.3,y,z+math.cos(a)*r*1.3);tube([p,((p[0]+tx)/2,y*.6,(p[2]+tz)/2+.06),(tx,0,tz)],.042,bark,n=8)
    return dict(el=8,az=-6)

SIZES={'st_anggrek':(189, 232),'st_baiturrahman':(239, 206),'st_batik':(210, 172),'st_bromo':(234, 168),'st_gadang':(207, 193),'st_istiqlal':(217, 213),'st_kebunteh':(232, 173),'st_kelapa':(190, 211),'st_kitab':(221, 195),'st_klepon':(235, 175),'st_kurma':(224, 144),'st_lentera':(132, 232),'st_madu':(179, 179),'st_martabak':(208, 157),'st_monas':(152, 229),'st_pena':(182, 195),'st_pinisi':(235, 221),'st_rajaampat':(233, 191),'st_rendang':(229, 189),'st_sate':(219, 159),'st_soto':(216, 188),'st_terumbu':(228, 210),'st_toba':(239, 189),'st_zaitun':(205, 202)}
def sharpen(name,w,h,quality,amount=.45,radius=.8):
    """light unsharp on the finished size; colour is compared only with solid neighbours, so no halo at the edge"""
    from PIL import Image,ImageFilter
    f=OUT+name+'.webp';im=Image.open(OUT+name+'.png').convert('RGBA');a=np.asarray(im,np.float32)/255;a[...,:3]*=a[...,3:]
    if im.size!=(w,h):a=np.asarray(Image.fromarray((a*255+.5).astype(np.uint8),'RGBA').resize((w,h),Image.LANCZOS),np.float32)/255
    def blur(x):return np.asarray(Image.fromarray((np.clip(x,0,1)*255+.5).astype(np.uint8)).filter(ImageFilter.GaussianBlur(radius)),np.float32)/255
    al=a[...,3];col=np.clip(a[...,:3]/np.maximum(al[...,None],1e-3),0,1);near=np.dstack([blur(col[...,i]*al) for i in range(3)])/np.maximum(blur(al)[...,None],1e-3)
    col=np.where(al[...,None]>.02,np.clip(col+amount*(col-near),0,1),col)
    Image.fromarray((np.dstack([col,al])*255+.5).astype(np.uint8),'RGBA').save(f,quality=quality,alpha_quality=100,method=6);print('FINAL',name,(w,h),os.path.getsize(f))
if __name__=='__main__':
    a=sys.argv[1:];q=[x for x in a if '=' in x];o=dict(x.split('=') for x in q);n=[x for x in a if '=' not in x]
    if n==['all']:n=[k for k,v in list(globals().items()) if callable(v) and k.startswith('st_')]
    for k in n:
        reset(spp=int(o.get('spp',64)),threads=int(o.get('t',0)));r=globals()[k]();k3=int(o.get('x',3));w,h=[v*k3 for v in SIZES[k]];q=int(o.get('q',90));shoot(k,w,h,ss=1,**{**dict(pad=.012,quality=q),**r});sharpen(k,w,h,q)
