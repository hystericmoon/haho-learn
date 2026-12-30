"""Icons of the app, part two (clay_*). ikon2.py <name> ... or all: ART_WORK=<folder> python ikon2.py subj_seni nav_studio"""
import sys,os;sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *

# ---------- helpers
def pl(pts,h,m,y=0,bev=.05,**k):return plate(pts,h,m,bev=bev,loc=(0,y,0),**k)
def spark(x,z,R,m,n=4,y=0,h=None):return puff([(x+a,z+b) for a,b in star(R,R*(.42 if n==4 else .55),n=n,soft=.22)],h or R*.6,m,loc=(0,y,0))
def rr(cx,cz,w,h,r):return [(cx+x,cz+z) for x,z in rrect(w,h,r)]
def closed_book(g,cover,w,h,t,spine=None):
    """upright closed book, cover to the front (-y), spine left, centred on the group"""
    for y in(-t/2+.07,t/2-.07):pl(rr(0,0,w,h,.14),.14,cover,y=y,bev=.05,parent=g)
    box((-w/2+.1,0,0),(.24,t,h),spine or cover,bev=.11,parent=g)
    pg=M('edge','FFE6A8',tx='bamboo_veneer',scale=1.6,mix=.5,bump=.5,rough=.8,emit=.06)
    box((.05,0,0),(w-.14,t-.24,h-.12),pg,bev=.04,parent=g)

# ---------- navigation
def nav_studio():
    g=group(rot=(0,.74,0))
    lathe([(0,.35),(.17,.4),(.21,.8),(.3,1.55),(.3,1.85),(.2,2.05),(0,2.1)],paint('EF5A48',wear=.7,coat=.3),smooth_line=6,parent=g)
    lathe([(0,-.12),(.27,-.12),(.3,-.04),(.25,.05),(.23,.3),(.26,.38),(.19,.46),(0,.46)],gold(),parent=g)
    lathe([(0,-1.0),(.09,-.92),(.25,-.74),(.38,-.46),(.34,-.24),(.24,-.1),(0,-.08)],M('hair','B9713A',tx='hessian_230',scale=1.6,mix=.7,bump=1.,rough=.7),smooth_line=8,sc=(1,.75,1),parent=g)
    b=clay('2F86DD',rough=.22,coat=.6,clay=.6)
    lathe([(0,-1.1),(.11,-1.0),(.28,-.77),(.395,-.52),(.39,-.45),(.28,-.5),(0,-.48)],b,smooth_line=8,sc=(1.03,.79,1),parent=g)
    ball((-.2,-.24,-.43),.1,b,sc=(1,.6,1.4),parent=g)
    y=clay('FFD02E',rough=.35,coat=.3);spark(-.83,1.12,.52,y);spark(.95,-.45,.37,y)
    return dict(el=8,az=-8)
def nav_mystuff():
    g=group(rot=(0,0,-.5));c=linen('2FA460',mix=.6);closed_book(g,c,1.9,2.3,.66,spine=linen('248A4E'))
    au=gold('FFC22E');pl([(x+.08,z+.04) for x,z in star(.66,.51,n=8,soft=.07)],.14,au,y=-.36,bev=.04,parent=g)
    pl([(x+.08,z+.04) for x,z in star(.37,.29,n=8,soft=.07)],.1,c,y=-.43,bev=.03,parent=g)
    ball((.08,-.47,.04),.13,au,sc=(1,.6,1),parent=g)
    rb=linen('FFD02E',mix=.5);pl([(.2,-.95),(.58,-.95),(.58,-1.62),(.39,-1.46),(.2,-1.62)],.09,rb,y=-.12,bev=.025,parent=g)
    return dict(el=15)
def ic_boat():
    W,Ln=.68,1.55
    def P(u,v,s):
        x=-Ln+2*Ln*u;w=W*math.sin(pi*(.09+.875*u))**.75 if u<.999 else .02;q=2*u-1
        zk=.0+.42*abs(q)**3;zg=.86+.26*q*q+(.12*q if q>0 else 0);a=v*pi/2
        return (x*(1+.1*v),s*w*math.sin(a)**.55,zk+(zg-zk)*(1-math.cos(a))**.85)
    red=paint('EF5A48',wear=.45,scale=.8,mix=.45);cr=paint('FFF2D0',wear=0,mix=.3);bl=paint('D9432F',wear=.4,scale=.8,mix=.45)
    for s in(-1,1):
        for a,b,m in((0,.5,bl),(.5,.74,red),(.74,.89,cr),(.89,1,red)):sheet(lambda u,v:P(u,a+(b-a)*v,s),40,8,m)
        tube([P(u,1,s) for u in np.linspace(0,1,11)],.085,wood('D08B45'),n=6)
    for u in(0,1):
        tube([P(u,v,1) for v in np.linspace(0,1,7)],.075,wood('D08B45'),n=4)
        a=[P(u,v,-1) for v in np.linspace(0,1,10)];b=[P(u,v,1) for v in np.linspace(1,0,10)];mesh(a+b,[tuple(range(20))],red)
    sheet(lambda u,v:(P(u,.86,1)[0],P(u,.86,1)[1]*(2*v-1),P(u,.86,1)[2]),40,4,plank('C98848'))
    wd=wood('9A5E33');tube([(-.05,0,.5),(-.05,0,3.05)],.085,wd,n=0);ball((-.05,0,3.08),.12,gold())
    ln=linen('FFF0CE',mix=.45)
    def S(u,v):
        z=1.18+1.55*v;hw=1.05-.2*v;return (-.05+hw*(2*u-1),-.14-.3*math.sin(pi*u)*math.sin(pi*(.1+.8*v)),z)
    sheet(S,24,24,ln,thick=.05)
    sheet(lambda u,v:(lambda p:(p[0],p[1]-.035,p[2]))(S(u,.36+.22*v)),24,4,linen('FFC22E',mix=.45),thick=.02)
    for v,hw in((0,1.13),(1,.93)):tube([(-.05-hw,-.14,1.18+1.55*v),(-.05+hw,-.14,1.18+1.55*v)],.075,wd,n=0)
    pl([(.0,3.04),(.8,3.0),(.6,2.89),(.8,2.76),(.0,2.8)],.08,linen('EF5A48',mix=.4),bev=.025)
    return dict(el=12,az=-16,pad=.02)

# ---------- home cards
def palm(x,y,z,k=1.):
    g=group(loc=(x,y,z),sc=k);tr=wood('B5773C',mix=.8)
    pts=[(0,0,0),(-.04,0,.35),(-.02,0,.7),(.08,0,1.05),(.2,0,1.35)]
    for i in range(4):tube([pts[i],pts[i+1]],[.17-.018*i,.125-.015*i],tr,n=0,parent=g)
    top=(.2,0,1.38);lm=leafm('2FA04E')
    for a in(.15,1.45,2.75,3.6,4.75,5.6):
        def L(u,v,a=a):
            r=.95*u;w=.27*math.sin(pi*min(u*.92+.04,1))**.8*(2*v-1);h=top[2]+.55*u-.8*u*u
            return (top[0]+math.cos(a)*r-math.sin(a)*w,top[1]+math.sin(a)*r+math.cos(a)*w,h-.3*abs(w))
        sheet(L,14,6,lm,thick=.06,parent=g)
    for d in((-.12,-.1),(.13,-.08),(0,.12)):ball((top[0]+d[0],d[1],top[2]-.1),.12,wood('8A5A2B'),parent=g)
def peta_misi():
    def blob(r,sy,a,ph,c=(0,0)):return [(c[0]+r*(1+a*math.sin(3*t+ph)+a*.6*math.sin(5*t+2*ph))*math.cos(t),c[1]+r*sy*(1+a*math.sin(3*t+ph)+a*.6*math.sin(5*t+2*ph))*math.sin(t)) for t in np.arange(72)/72*2*pi]
    sea=M('sea','2396E0',rough=.16,coat=.5,clay=1.2)
    plate(blob(2.15,.82,.05,1),.36,sea,flat=True,bev=.16,loc=(0,0,.18))
    plate(blob(1.82,.8,.06,1.4),.1,M('foam','BFEAF5',rough=.4,clay=1),flat=True,bev=.04,loc=(0,0,.36))
    plate(blob(1.66,.79,.07,1.4),.3,M('sand','FFD27A',tx='hessian_230',scale=2,mix=.3,bump=.5,rough=.85),flat=True,bev=.14,loc=(0,0,.46))
    plate(blob(1.22,.76,.1,2.6,(-.05,.08)),.28,leafm('45B06C',clay=1),flat=True,bev=.13,loc=(0,0,.66))
    palm(-1.3,.2,.72,1.02)
    s=stone('E7B073');arch=[(.45,0),(.45,1.08),(1.29,1.08),(1.29,0),(1.04,0),(1.04,.52)]+[(.87+.17*math.cos(t),.56+.22*math.sin(t)) for t in np.linspace(0,pi,14)]+[(.7,.52),(.7,0)]
    plate(arch,.32,s,bev=.07,loc=(.1,.25,.74))
    for x,y,r in((-.35,-.55,.17),(-.08,-.68,.11),(1.05,-.35,.14)):ball((x,y,.82),r,stone('C9BBA6'),sc=(1.2,1,.8))
    cx,cz,R=.08,2.2,.63;pin=[(cx,.95)]+[(cx+R*math.cos(t),cz+R*math.sin(t)) for t in np.linspace(-.62,pi+.62,40)]
    plate(pin,.42,clay('EF5A48',rough=.3,coat=.4,clay=.6),bev=.18,loc=(0,-.1,0))
    cyl((cx,-.3,cz),.27,.08,paint('FFF6E2',wear=0,mix=.3),rot=(pi/2,0,0),bev=.03)
    return dict(el=24,pad=.02)
def card(g,col,face,w=1.5,h=2.1,frame=None):
    pl(rr(0,0,w,h,.2),.2,frame or paint('FFF6E2',wear=.5,under='D9A066',mix=.35),bev=.07,parent=g)
    pl(rr(0,0,w-.24,h-.24,.13),.08,face,y=-.1,bev=.025,parent=g)
def stikerku():
    A=group(loc=(-1.36,.3,-.12),rot=(0,-.2,0));B=group(loc=(0,-.25,.12));C=group(loc=(1.36,.3,-.12),rot=(0,.2,0))
    card(A,0,linen('2F86DD',mix=.5),h=2.15);card(B,0,linen('FFC22E',mix=.45),h=2.2);card(C,0,linen('EF5A48',mix=.45),h=2.15)
    # mosque
    wh=paint('FFF6E2',wear=0,mix=.3);au=gold('FFC22E')
    pl(rr(-.08,-.46,.86,.62,.06),.18,wh,y=-.19,parent=A)
    pl([(-.08+.39*math.cos(t)*(1+.12*math.sin(t)*(1-math.sin(t))*2),-.14+.5*math.sin(t)**1.15) for t in np.linspace(0,pi,30)],.2,au,y=-.19,parent=A)
    pl(crescent(.11),.08,au,y=-.19,bev=.02,parent=A).location=(-.08,-.19,.5)
    pl(rr(.44,-.17,.17,1.2,.04),.18,wh,y=-.19,parent=A);pl(rr(.44,.18,.27,.1,.04),.22,au,y=-.19,parent=A)
    pl([(.34,.4),(.54,.4),(.44,.68)],.18,au,y=-.19,parent=A)
    pl([(-.24,-.77),(.08,-.77)]+[(-.08+.16*math.cos(t),-.52+.19*math.sin(t)) for t in np.linspace(0,pi,14)],.06,paint('2A9D8F',wear=0),y=-.3,bev=.02,parent=A)
    # lantern
    c=clay('EF5A48',rough=.3,coat=.3);lit=M('lit','FFF0A8',emit=.5,rough=.3)
    tube([(.13*math.cos(a),-.2,.7+.13*math.sin(a)) for a in np.linspace(0,2*pi,17)[:-1]],.05,c,cyclic=True,n=3,parent=B)
    pl([(-.43,.27),(.43,.27),(.24,.5),(.08,.61),(-.08,.61),(-.24,.5)],.26,c,y=-.22,parent=B)
    pl([(-.3,-.5),(.3,-.5),(.4,.22),(-.4,.22)],.2,c,y=-.2,parent=B)
    pl([(-.18,-.4),(.18,-.4),(.25,.12),(-.25,.12)],.08,lit,y=-.31,bev=.02,parent=B)
    tube([(0,-.36,-.45),(0,-.36,.18)],.035,c,n=0,parent=B)
    pl(rr(0,.25,.95,.13,.05),.3,c,y=-.22,parent=B);pl(rr(0,-.57,.76,.15,.05),.3,c,y=-.22,parent=B)
    # ketupat
    g1=M('k1','3DA64C',tx='hessian_230',scale=3,mix=.35,bump=.5,rough=.5);g2=M('k2','9BD05A',tx='hessian_230',scale=3,mix=.35,bump=.5,rough=.5)
    k=group(parent=C,loc=(0,-.22,.04),rot=(0,pi/4,0))
    for i in range(3):
        for j in range(3):
            o=(i+j)%2;box(((i-1)*.285,-.03*o,(j-1)*.285),(.285,.2+.06*o,.285),g2 if o else g1,bev=.085,parent=k)
    for pts in([(0,.58),(.04,.74),(-.08,.84)],[(0,-.56),(-.1,-.7),(-.3,-.82)],[(0,-.56),(.1,-.72),(.26,-.85)]):
        tube([(x,-.22,z) for x,z in pts],[.075,.075,.06],g1 if pts[0][1]<0 else g2,parent=C)
    return dict(el=8,pad=.02)
def story_corner():
    g=group(rot=(.72,0,0),loc=(0,0,.75))
    pg=M('page','FFF3CC',tx='plastered_wall',scale=.6,mix=.25,bump=.1,rough=.85,emit=.12)
    book_open(linen('2A9D8F',mix=.6),w=1.55,d=1.9,parent=g,ribbon=linen('EF5A48'),page=pg)
    for m in bpy.data.materials: # the page edges face the floor: warm them, or they read grey
        if m.name.startswith('edge'):I=m.node_tree.nodes['Principled BSDF'].inputs;I['Emission Color'].default_value=(*lin('F2C56A'),1);I['Emission Strength'].default_value=.45
    au=gold('FFC22E',clay=.5)
    A=np.linspace(math.radians(62),math.radians(308),24)
    tube([(-.42+.52*math.cos(t),0,2.62+.52*math.sin(t)) for t in A],[.05+.2*math.sin(pi*i/23)**.8 for i in range(24)],au,n=3)
    for t,k in((A[0],0),(A[-1],23)):ball((-.42+.52*math.cos(t),0,2.62+.52*math.sin(t)),.05,au)
    spark(.72,2.55,.4,clay('FFC21C',rough=.3,emit=.05,coat=.3),n=5)
    s=M('spk','FFC02A',emit=.5,rough=.4)
    spark(.12,1.88,.17,s,y=-.3);spark(.6,1.78,.11,s,y=-.2);spark(-.62,1.82,.12,s,y=-.3)
    glow((0,-.35,1.45),22,col=(1,.66,.25),size=.3)
    return dict(el=20,az=-8,pad=.08)

# ---------- studio
def jig(s,e,cx=0,cz=0):
    """puzzle outline, e = knobs of bottom, right, top, left: 1 out, -1 in, 0 straight"""
    C=[(-.5,-.5),(.5,-.5),(.5,.5),(-.5,.5)];o=[]
    for i,t in enumerate(e):
        a=np.array(C[i]);b=np.array(C[(i+1)%4]);d=b-a;n=np.array((d[1],-d[0]));m=(a+b)/2;o.append(a)
        if t:
            o+=[m-d*.2,m-d*.11+n*t*.006]
            o+=[m+d*.165*math.cos(x)+n*t*(.175+.165*math.sin(x)) for x in np.radians(np.linspace(235,-55,30))]
            o+=[m+d*.11+n*t*.006,m+d*.2]
    return [(cx+p[0]*s,cz+p[1]*s) for p in o]
def studio_coplay():
    b=group(loc=(1.0,1.05,1.95),rot=(0,.14,-.2));closed_book(b,linen('45B06C',mix=.6),1.85,2.4,.6)
    pl(star(.45,.34,n=8,soft=.07),.12,gold('FFC22E'),y=-.33,parent=b)
    g=group(loc=(-.3,-.35,.78),rot=(-.1,-.07,0));s=1.45
    pl(jig(s,(0,1,1,-1),-s/2-.008),.46,paint('EF5A48',wear=.6,under='FFD9A0'),bev=.085,parent=g)
    pl(jig(s,(0,0,-1,-1),s/2+.008),.46,paint('2F86DD',wear=.6,under='BFE3FF'),bev=.085,parent=g)
    return dict(el=16,az=8)
def studio_flashcards():
    for x,y,z,r,c,f in((-.62,.55,.08,-.36,'2F86DD','63B2F2'),(0,.28,.16,-.08,'2A9D8F','55C8B8'),(.45,-.1,-.02,.17,None,'FFF0CC')):
        g=group(loc=(x,y,z),rot=(0,r,0));card(g,0,linen(f,mix=.45),w=1.8,h=2.5,frame=paint(c or 'EF5A48',wear=.7))
    spark(0,.05,.66,clay('FFD02E',rough=.32,coat=.35),n=5,y=-.25,h=.4).parent=g
    pl(rr(0,-.82,.85,.15,.07),.08,paint('2A9D8F',wear=0),y=-.15,parent=g)
    return dict(el=10,az=8)
def studio_speaking():
    wd=wood('D08B45');co=paint('EF5A48',wear=.6);au=gold('FFC95A')
    cyl((0,0,0),.82,.24,wd,bev=.1);cyl((0,0,.22),.55,.1,au);cyl((0,0,.3),.14,.5,au)
    tube([(.72*math.cos(a),0,1.78+.9*math.sin(a)) for a in np.linspace(pi*.97,2.03*pi,13)],.13,co)
    for s in(-1,1):ball((s*.73,0,1.82),.2,au)
    tube([(-.7,0,1.82),(.7,0,1.82)],.09,au,n=0)
    z0,z1,R=1.35,3.05,.56
    lathe([(0,z0),(.34,z0+.04),(.5,z0+.3),(.5,z0+.55),(0,z0+.55)],co,smooth_line=4)
    def rad(z):return R*math.sqrt(max(1-(max(z-(z1-R),0)/R)**2,0))
    core=M('core','8B5E3C',rough=.6);lathe([(0,z0+.5)]+[(rad(z)*.9,z) for z in np.linspace(z0+.5,z1,24)],core)
    w=gold('FFE3A3',clay=0)
    for a in np.arange(10)*pi/5+.15:tube([(rad(z)*.94*math.cos(a),rad(z)*.94*math.sin(a),z) for z in np.linspace(z0+.55,z1-.02,16)],.04,w,n=3)
    for z in(2.14,2.4,2.66,2.9):tube([(rad(z)*.95*math.cos(a),rad(z)*.95*math.sin(a),z) for a in np.linspace(0,2*pi,41)[:-1]],.04,w,cyclic=True,n=2)
    tube([(.55*math.cos(a),.55*math.sin(a),1.92) for a in np.linspace(0,2*pi,41)[:-1]],.1,au,cyclic=True,n=2)
    for r,c in((.98,'2F86DD'),(1.42,'9C7BF2')):
        m=clay(c,rough=.35);tube([(r*math.cos(a)+.08,0,2.38+r*math.sin(a)) for a in np.linspace(-.58,.58,9)],[.07,.11,.13,.13,.13,.13,.13,.11,.07],m)
        for a in(-.58,.58):ball((r*math.cos(a)+.08,0,2.38+r*math.sin(a)),.07,m)
    return dict(el=12,az=-8)
def studio_tracing():
    g=group(rot=(-.3,0,0),loc=(0,0,1.2))
    pl(rr(0,0,3.0,2.3,.24),.2,M('slate','23645C',tx='plastered_wall',scale=.8,mix=.35,bump=.2,rough=.75,spec=.2),bev=.05,parent=g)
    pl(rr(0,0,3.12,2.42,.3),.42,wood('D08B45'),bev=.11,holes=[rr(0,0,2.44,1.74,.14)],parent=g)
    ch=M('chalk','FFF8E6',rough=.95,clay=2)
    L=[(x,-.15,z) for x,z in((-.9,.02),(-.6,.5),(-.28,.5),(0,.1),(.3,-.14),(.62,.02),(.86,.45))]
    tube(L,.085,ch,parent=g);ball(L[0],.085,ch,parent=g);ball(L[-1],.085,ch,parent=g)
    c=group(loc=(.45,-.5,-.72),rot=(0,1.3,0),parent=g);red=clay('E8332A',rough=.3,coat=.3,clay=.4)
    lathe([(0,-1.05),(.21,-1.02),(.23,-.95),(.23,.62),(.19,.68),(.07,1.02),(.03,1.07),(0,1.08)],red,parent=c)
    lathe([(.245,-.72),(.255,-.68),(.255,.32),(.245,.36)],paper('FFD9B0'),parent=c)
    for z in(-.6,.2):lathe([(.262,z),(.27,z+.04),(.262,z+.09)],red,parent=c)
    return dict(el=16,az=-8)

# ---------- subjects
def bubble(x,z,w,h,side,m,y=0):
    pts=[];a0=-pi/2+side*.55
    for t in np.linspace(a0+.28,a0+2*pi-.28,56):
        c,s=math.cos(t),math.sin(t);pts.append((x+w/2*math.copysign(abs(c)**.7,c),z+h/2*math.copysign(abs(s)**.7,s)))
    pts.append((x+side*w*.43,z-h*.82))
    puff(pts,.36,m,p=3.5,loc=(0,y,0))
def subj_baina():
    wd=wood('B8733A');te=linen('159485',mix=.55);au=gold('FFC22E');ink=M('ink','D9A95C',rough=.8)
    cyl((0,.1,0),.8,.18,wd,bev=.08);lathe([(.3,.16),(.19,.3),(.16,.5),(.24,.66),(.2,.74)],wd,smooth_line=6,loc=(0,.1,0))
    box((0,-.1,.82),(2.5,.95,.2),wd,bev=.08);box((0,-.56,.98),(2.5,.14,.22),wd,bev=.06)
    for x in(-1.0,1.0):ball((x,-.56,1.12),.11,au)
    pg=M('leafpage','FFF4D4',tx='plastered_wall',scale=.6,mix=.25,bump=.12,rough=.85,emit=.05);edge=M('edge','F2CF7E',tx='bamboo_veneer',scale=1.6,mix=.5,bump=.5,rough=.8)
    w,h=1.2,1.75
    for s in(-1,1):
        g=group(loc=(0,.36,.93+h/2),rot=(0,0,-s*.6))
        box((s*(w+.08)/2,0,0),(w+.12,.14,h+.16+.012*s),te,bev=.06,parent=g)
        box((s*w/2,-.13,0),(w-.04,.16,h-.04+.012*s),edge,bev=.03,parent=g)
        P=lambda u,z,s=s:(s*(w-.02)*u,-.215-.11*math.sin(pi*min(u,1)**.55*.92),z)
        sheet(lambda u,v:P(u,(v-.5)*(h-.04)),30,4,pg,parent=g)
        for v in(0,1):sheet(lambda u,t,v=v:(lambda p:(p[0],p[1]*(1-t)-.2*t,p[2]))(P(u,(v-.5)*(h-.04+.016*s))),30,1,edge,parent=g)
        for i,z in enumerate((.5,.24,-.02,-.28,-.54)):
            tube([(lambda p:(p[0],p[1]-.012,p[2]))(P(u,z)) for u in np.linspace(.16 if i!=4 or s<0 else .4,.84 if i!=4 or s>0 else .6,10)],.026,ink,n=2,parent=g)
        for sz in(-1,1):
            cx,cz=s*(w+.14),sz*(h+.16)/2;pl([(cx,cz),(cx-s*.34,cz),(cx,cz-sz*.34)],.2,au,bev=.04,parent=g)
    tube([(0,.04,1.3),(0,-.1,1.04),(.02,-.62,1.06),(.05,-.7,.62)],.065,linen('EF5A48',mix=.4))
    bubble(-.82,3.55,1.45,1.0,-1,clay('1FB5A2',rough=.35,coat=.3),y=.15);bubble(.8,3.3,1.3,.9,1,clay('FFD02E',rough=.35,coat=.3),y=-.05)
    return dict(el=17,az=12)
def subj_mengaji():
    wd=wood('B8733A');st=star(.35,.24,n=8,soft=.07)
    R=group(rot=(0,0,-.72))
    for s,off in((-1,-.015),(1,.015)):
        q=group(parent=R,loc=(off,0,.95),rot=(0,s*.8,0));h=group(parent=q,rot=(0,0,pi/2))
        out=[(-.82,-1.2),(-.45,-1.2)]+[(.45*math.cos(t),-1.2+.3*math.sin(t)) for t in np.linspace(pi,0,14)]+[(.45,-1.2),(.82,-1.2),(.82,-.62),(.68,-.45),(.68,.2),(.82,.4),(.82,1.22),(-.82,1.22),(-.82,.4),(-.68,.2),(-.68,-.45),(-.82,-.62)]
        hole=[(x,z-.36) for x,z in st]
        pl(out,.17,wd,bev=.05,holes=[hole],parent=h);pl(hole,.09,wood('5E3519'),bev=.01,parent=h)
    au=gold('FFC22E');pg=paper('FFF6DC');cov=linen('1E8C62',mix=.6)
    B=group(loc=(0,0,1.76),rot=(0,0,-.3))
    for s in(-1,1):
        q=group(parent=B,rot=(0,-s*.34,0))
        box((s*.62,0,.05),(1.28,1.8,.13),cov,bev=.05,parent=q)
        H=lambda u:.13+.25*math.sin(min(u,1)**.55*pi*.9)
        top=lambda u,v,s=s:(s*1.16*u,(v-.5)*1.62,H(u))
        sheet(top,30,4,pg,parent=q)
        for v in(0,1):sheet(lambda u,t,v=v,s=s:(s*1.16*u,(v-.5)*1.62,.1+(H(u)-.1)*t),30,4,M('edge','F0C35A',metal=.6,rough=.35),parent=q)
        sheet(lambda u,t,s=s:(s*1.16,(u-.5)*1.62,.1+(H(1)-.1)*t),2,4,au,parent=q)
        rect=[(a,-.0) for a in()]+[(u,.1) for u in np.linspace(.14,.86,12)]+[(.86,v) for v in np.linspace(.1,.9,10)][1:]+[(u,.9) for u in np.linspace(.86,.14,12)][1:]+[(.14,v) for v in np.linspace(.9,.1,10)][1:-1]
        tube([(s*1.16*u,(v-.5)*1.62,H(u)+.012) for u,v in rect],.04,au,n=0,cyclic=True,parent=q)
    lantern(group(loc=(1.55,-.95,0)),h=1.35);glow((1.55,-.95,.5),6)
    return dict(el=21,pad=.03)
def leaf_outline(n=40):
    L=[(0,-1.5)];R=[]
    for t in np.linspace(0,1,n)[1:-1]:
        w=1.02*math.sin(pi*t**.82)**.85;R.append((w,-1.5+3.1*t));L.append((-w,-1.5+3.1*t))
    return [(0,-1.5)]+R+[(.06,1.68)]+L[1:][::-1]
def subj_ipas():
    g=group(rot=(0,.5,0),loc=(-.35,.25,.2))
    puff(leaf_outline(),.42,leafm('35A853'),parent=g,p=3)
    v=leafm('B5E36A',clay=0)
    tube([(0,-.2,-1.85),(0,-.2,-1.3),(0,-.23,0),(0,-.19,1.2)],[.11,.09,.07,.035],v,parent=g)
    for z in(-.85,-.2,.45):
        for s in(-1,1):tube([(0,-.21,z),(s*.34,-.21,z+.22),(s*.68,-.15,z+.55)],[.055,.045,.025],v,parent=g)
    cx,cz,R=.18,-.12,.86;y=-.75
    ring=[(cx+R*math.cos(a),y,cz+R*math.sin(a)) for a in np.linspace(0,2*pi,49)[:-1]]
    tube(ring,.17,paint('9C7BF2',wear=.6,coat=.3),cyclic=True,n=3)
    gl=M('lens','9FDCFF',rough=.03,spec=.6);gl.node_tree.nodes['Principled BSDF'].inputs['Alpha'].default_value=.3
    ball((cx,y,cz),R-.08,gl,sc=(1,.16,1)).visible_shadow=False
    hi=M('hi','FFFFFF',emit=1.2)
    tube([(cx+.58*math.cos(a),y-.17,cz+.58*math.sin(a)) for a in np.linspace(1.95,2.85,7)],[.02,.05,.065,.07,.065,.05,.02],hi)
    d=np.array((.66,0,-.75));c=np.array((cx,y,cz))
    tube([c+d*(R+.08),c+d*(R+.42)],.14,gold(),n=0)
    a=group(loc=tuple(c+d*(R+.36)),rot=(0,pi-math.atan2(.66,.75),0))
    lathe([(0,0),(.17,.02),(.22,.14),(.2,.5),(.25,.95),(.18,1.08),(0,1.1)],wood('D08B45'),smooth_line=5,parent=a)
    return dict(el=8,az=8)
def subj_jepang():
    piv=(.25,0,.2);a0,a1=math.radians(14),math.radians(166);n=12
    def P(i,r):
        a=a0+(a1-a0)*i/(2*n);return (piv[0]+r*math.cos(a),piv[1]+(-.13 if int(i)%2 else .05),piv[2]+r*math.sin(a))
    co=linen('EF5A48',mix=.45);cr=linen('FFF0CC',mix=.4)
    for r0,r1,m in((1.0,1.45,cr),(1.45,2.15,co),(2.15,2.5,cr)):
        for i in range(2*n):mesh([P(i,r0),P(i+1,r0),P(i+1,r1),P(i,r1)],[(0,1,2,3)],m,smooth=False)
    wd=wood('A8652F')
    for i in range(0,2*n+1,2):
        p=P(i,1.5);tube([(piv[0],.02,piv[2]),(p[0],p[1]+.09,p[2])],.05,wd,n=0)
    for i in(0,2*n):
        p=P(i,2.54);tube([(piv[0],-.08,piv[2]),(p[0],p[1]-.03,p[2])],[.1,.085],wd,n=0)
    cyl((piv[0],-.14,piv[2]),.15,.14,gold(),rot=(pi/2,0,0))
    pk=clay('F4628E',rough=.4);cx,cz=-1.15,.55
    for k in range(5):
        a=pi/2+k*2*pi/5+.25;c,s=math.cos(a),math.sin(a)
        o=[(.06,0),(.3,-.22),(.62,-.42),(.93,-.36),(1.07,-.17),(.9,0),(1.07,.17),(.93,.36),(.62,.42),(.3,.22)]
        o=[tuple(q) for q in curve(o+o[:1],5)[:-1]]
        puff([(cx+.95*(x*c-z*s),cz+.95*(x*s+z*c)) for x,z in o],.26,pk,p=3,loc=(0,-.55-.012*k,0))
    y=clay('FFD02E',rough=.35)
    ball((cx,-.72,cz),.19,y,sc=(1,.6,1))
    for k in range(5):
        a=pi/2+k*2*pi/5+.25+pi/5;e=(cx+.43*math.cos(a),-.75,cz+.43*math.sin(a));tube([(cx,-.69,cz),e],.03,gold(),n=0);ball(e,.075,y)
    return dict(el=12,az=-6)
def clip(P,axis,keep,v):
    o=[]
    for i,q in enumerate(P):
        p=P[i-1];a,b=(p[axis]-v)*keep,(q[axis]-v)*keep
        if (a>=0)!=(b>=0):t=a/(a-b);o.append((p[0]+(q[0]-p[0])*t,p[1]+(q[1]-p[1])*t))
        if b>=0:o.append(q)
    return o
def shield(k=1.):
    R=[(0,-1.55),(.5,-1.28),(.92,-.88),(1.17,-.38),(1.27,.2),(1.28,1.22)];T=[(1.28,1.22),(.65,1.3),(0,1.48)]
    r=[tuple(q) for q in curve(R,8)]+[tuple(q) for q in curve(T,8)[1:]]
    o=r+[(-x,z) for x,z in r[::-1][1:-1]]
    return [(x*k,z*k) for x,z in o]
def subj_pancasila():
    au=gold('FFC22E',clay=.6);pl(shield(1),.38,au,y=.1,bev=.1)
    inner=shield(.83);nv=paint('1F3F86',wear=0,mix=.4,coat=.5,rough=.25);cr=paint('FFF6E2',wear=0,mix=.45,coat=.3)
    for sx in(-1,1):
        for sz in(-1,1):pl(clip(clip(inner,0,sx,sx*.012),1,sz,sz*.012),.2,nv if sx*sz<0 else cr,y=-.13,bev=.07)
    tube([(x,-.12,z) for x,z in shield(.85)][::3],.075,au,cyclic=True,n=2)
    tube([(0,-.19,-1.22),(0,-.19,1.19)],.092,au,n=0);tube([(-1.04,-.19,0),(1.04,-.19,0)],.092,au,n=0)
    cyl((0,-.2,0),.5,.13,au,rot=(pi/2,0,0),bev=.05)
    spark(0,0,.4,clay('FFD02E',rough=.3,coat=.5,emit=.08),n=5,y=-.37,h=.22)
    return dict(el=8,az=-12)
def subj_seni():
    pts=[(1.55,.1),(1.4,.75),(.85,1.15),(0,1.3),(-.9,1.12),(-1.5,.6),(-1.65,-.1),(-1.35,-.82),(-.65,-1.22),(.15,-1.22),(.55,-.88),(.5,-.55),(.75,-.35),(1.25,-.45),(1.55,.1)]
    o=[tuple(q) for q in curve(pts,7)[:-1]]
    g=group(loc=(0,0,1.3),rot=(-.22,0,0))
    pl(o,.3,wood('E2A558',mix=.8,coat=.3),bev=.1,holes=[circle(.24,32,(.82,-.02))],parent=g)
    for x,z,c,r,ph in((-1.12,-.28,'EF5A48',.3,0),(-1.0,.4,'FFD02E',.3,1),(-.32,.8,'45B06C',.32,2),(.46,.78,'2F86DD',.3,3),(1.03,.4,'9C7BF2',.26,4)):
        puff([(x+r*(1+.09*math.sin(3*t+ph))*math.cos(t),z+r*(1+.09*math.sin(3*t+ph))*math.sin(t)) for t in np.arange(48)/48*2*pi],.3,clay(c,rough=.2,coat=.6,clay=.5),parent=g,loc=(0,-.17,0),p=2.2)
    b=group(loc=(-.15,-.5,-.66),rot=(0,1.22,0),parent=g)
    lathe([(0,.2),(.11,.24),(.13,.7),(.18,1.45),(.16,1.75),(0,1.85)],paint('2A9D8F',wear=.7),smooth_line=6,parent=b)
    lathe([(0,-.17),(.16,-.17),(.15,.15),(.17,.22),(.11,.3),(0,.3)],steel(),parent=b)
    hair=M('hair','B9713A',tx='hessian_230',scale=1.8,mix=.7,bump=1.,rough=.7)
    lathe([(0,-.78),(.07,-.7),(.18,-.5),(.23,-.32),(.16,-.15),(0,-.13)],hair,smooth_line=8,sc=(1,.7,1),parent=b)
    lathe([(0,-.86),(.09,-.74),(.195,-.52),(.22,-.45),(0,-.44)],clay('EF5A48',rough=.2,coat=.6),smooth_line=8,sc=(1.05,.75,1),parent=b)
    return dict(el=14,az=-6)

SIZE=dict(nav_studio=(384,384),nav_mystuff=(384,384),ic_boat=(384,384),peta_misi=(1080,897),stikerku=(1080,672),story_corner=(1024,1024)) # others 768x768
WEB='arab bindo eng ipas jepang math mengaji pai pancasila seni'.split()
NAMES='nav_studio nav_mystuff ic_boat peta_misi stikerku story_corner studio_coplay studio_flashcards studio_speaking studio_tracing subj_baina subj_mengaji subj_ipas subj_jepang subj_pancasila subj_seni'.split()
def finish(name,w,h,q=90,out=None):
    """from out/<name>.png: Lanczos to w x h, a light unsharp kept away from the alpha edge, then webp"""
    from PIL import Image,ImageFilter
    im=Image.open(OUT+name+'.png').convert('RGBA')
    if im.size!=(w,h):im=im.convert('RGBa').resize((w,h),Image.LANCZOS).convert('RGBA')
    A=im.getchannel('A');rgb=im.convert('RGB');inside=A.point(lambda v:255 if v>250 else 0).filter(ImageFilter.MinFilter(5))
    r=Image.composite(rgb.filter(ImageFilter.UnsharpMask(radius=.8,percent=45,threshold=1)),rgb,inside)
    if A.getextrema()[0]<253:r.putalpha(A)
    p=out or OUT+name+'.webp';r.save(p,quality=q,method=6,alpha_quality=100);print('DONE',name,r.size,r.mode,os.path.getsize(p))
def on_cream(name):
    """story corner is opaque: the picture over the app's cream, with a soft halo behind the book"""
    from PIL import Image
    im=np.asarray(Image.open(OUT+name+'.png').convert('RGBA'),np.float32)/255;h,w=im.shape[:2];y,x=np.mgrid[0:h,0:w]
    k=np.exp(-(((x/w-.5)/.34)**2+((y/h-.52)/.3)**2))[...,None];bg=np.array((250,238,213))/255*(1-k)+np.array((255,225,140))/255*k
    A=im[...,3];ys,xs=np.nonzero(A>.5);cx=(xs.min()+xs.max())/2;by=ys.max()-h*.015;hw=(xs.max()-xs.min())/2
    sh=np.clip(1.25-np.hypot((x-cx)/(hw*1.08),(y-by)/(h*.04)),0,1)[...,None]*.55;bg=bg*(1-sh)+bg*np.array((.82,.66,.42))*sh
    out=im[...,:3]*im[...,3:]+bg*(1-im[...,3:]);o=Image.fromarray((out*255+.5).astype(np.uint8),'RGB');o.save(OUT+name+'.png')
if __name__=='__main__':
    a=sys.argv[1:];o=dict(x.split('=') for x in a if '=' in x);n=[x for x in a if '=' not in x]
    if n==['all']:n=NAMES
    for k in n:
        reset(spp=int(o.get('spp',64)),threads=int(o.get('t',0)));r=globals()[k]();w,h=SIZE.get(k,(768,768))
        shoot('clay_'+k,w,h,ss=1 if w>400 else 2,**{**dict(pad=.04),**r})
        if k=='story_corner':on_cream('clay_'+k)
        finish('clay_'+k,w,h,88 if k=='story_corner' else 90)
