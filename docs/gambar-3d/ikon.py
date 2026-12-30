"""Icons of the app (clay_*). ikon.py <name> ... or all: ART_WORK=<folder> python ikon.py subj_math nav_today"""
import sys,os;sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
from kit import *
def subj_math():
    fr=wood('D08B45');g=group(rot=(0,0,-.42))
    for s in(-1,1):box((s*1.05,0,1.15),(.26,.34,2.2),fr,bev=.1,parent=g);box((s*1.05,0,.1),(.34,.86,.22),fr,bev=.09,parent=g)
    box((0,0,2.24),(2.5,.36,.28),fr,bev=.12,parent=g);box((0,0,.3),(2.1,.28,.2),fr,bev=.07,parent=g)
    for i,(c,l,r) in enumerate((('EF4F45',3,2),('FFCB2B',2,3),('3FAE6A',4,1),('2F86DD',1,4))):
        z=1.92-i*.42;tube([(-1,0,z),(1,0,z)],.035,steel(),n=0,parent=g);b=paint(c,scale=.9,wear=.35,mix=.55)
        for k in range(l):lathe([(.05,-.115),(.14,-.1),(.2,0),(.14,.1),(.05,.115)],b,smooth_line=6,loc=(-.79+k*.235,0,z),rot=(0,pi/2,0),parent=g)
        for k in range(r):lathe([(.05,-.115),(.14,-.1),(.2,0),(.14,.1),(.05,.115)],b,smooth_line=6,loc=(.79-k*.235,0,z),rot=(0,pi/2,0),parent=g)
    return dict(el=16)
def nav_today():
    y=clay('FFD02E',rough=.42);ball((0,0,0),.78,y,sc=(1,.62,1))
    for i in range(8):
        a=i*pi/4;tube([(1.08*math.cos(a),0,1.08*math.sin(a)),(1.5*math.cos(a),0,1.5*math.sin(a))],.15,y,n=4);[ball((r*math.cos(a),0,r*math.sin(a)),.15,y) for r in(1.08,1.5)]
    return dict(el=8,az=-10)
def nav_subjects():
    for i,c in enumerate(('EF5A48','FFD02E','2F86DD','45B06C')):plate(rrect(1.12,1.12,.24),.42,paint(c,wear=.7),bev=.12,loc=(-.65+1.3*(i%2),0,.65-1.3*(i//2)))
    return dict(el=12,az=16)
def ic_lock():
    b=paint('F2A93B',wear=.6);plate(rrect(1.7,1.42,.34),.7,b,bev=.14,loc=(0,0,.71));tube([(-.5,0,1.3),(-.5,0,1.85),(-.35,0,2.2),(0,0,2.36),(.35,0,2.2),(.5,0,1.85),(.5,0,1.3)],.15,steel())
    k=M('k','4A3226',rough=.6);cyl((0,-.33,.86),.17,.06,k,rot=(pi/2,0,0));box((0,-.36,.62),(.13,.06,.4),k,bev=.03);return dict(el=10,az=14)
def ic_star():puff(star(1.1,.64,soft=.3),.9,clay('FFD02E',rough=.38,coat=.3));return dict(el=8,az=14)
def subj_bindo():
    g=group(rot=(.62,0,-.22));book_open(linen('EF5A48'),parent=g,ribbon=linen('FFD02E'),w=1.35,d=2.2)
    p=group(loc=(.42,-.62,.98),rot=(0,.62,0));b=paint('2F86DD',wear=.5)
    cyl((0,0,0),.17,1.75,b,parent=p);cyl((0,0,1.75),.18,.16,gold('F2B233'),parent=p);cyl((0,0,1.91),.165,.2,clay('EF5A48'),parent=p);cyl((0,0,-.36),.05,.36,wood('F0CB92'),r2=.165,parent=p);cyl((0,0,-.5),.012,.15,paint('33302E',wear=0),r2=.052,parent=p)
    return dict(el=26)
def subj_eng():
    for c,x,z,r,t,a in(('EF5A48',.02,1.5,.22,'A','FFF6E2'),('2F86DD',-.74,0,-.12,'B','FFF6E2'),('FFCB2B',.76,0,.3,'C','FFF6E2')):
        g=group(loc=(x,0,z+.68),rot=(0,0,r));p=paint(c,wear=.8);w=wood('E9C48D',mix=.6);box((0,0,0),(1.34,1.34,1.34),p,bev=.13,parent=g);l=paint('FFF6E2',wear=.3,mix=.4)
        for q in range(4):h=group(rot=(0,0,q*pi/2),parent=g);plate(rrect(1.06,1.06,.14),.05,p,bev=.02,loc=(0,-.68,0),parent=h);text(t,1.05,.07,l,loc=(0,-.72,0),parent=h)
    return dict(el=20,az=-12)
def subj_pai():
    s=stone('FFF6E6');g=gold('F2B233');box((0,0,.12),(3.0,2.2,.24),stone('E9D8B8'),bev=.06);box((0,0,.8),(2.5,1.8,1.2),s,bev=.06);box((0,0,1.44),(2.66,1.96,.14),stone('E9D8B8'),bev=.05);cyl((0,0,1.5),.86,.3,s)
    lathe([(.86,0),(.98,.18),(1.0,.42),(.86,.76),(.55,1.04),(.2,1.22),(.05,1.34),(0,1.36)],g,smooth_line=8,loc=(0,0,1.78));tube([(0,0,3.1),(0,0,3.35)],.035,g,n=0);plate(crescent(.17),.07,g,bev=.025,loc=(0,0,3.5))
    arch=lambda w,h:[(-w,0),(w,0)]+[(w*math.cos(a)**.8 if math.cos(a)>0 else -w*abs(math.cos(a))**.8,h+w*1.25*math.sin(a)) for a in np.linspace(0,pi,20)]
    plate(arch(.36,.6),.16,g,bev=.03,loc=(0,-.9,.2));plate(arch(.28,.56),.18,paint('2A9D8F',wear=.4),bev=.02,loc=(0,-.92,.2))
    for x in(-1.02,-.68,.68,1.02):plate(arch(.115,.55),.1,stone('E9D8B8'),bev=.02,loc=(x,-.88,.42));plate(arch(.075,.52),.12,M('w','2A9D8F',rough=.15,coat=.5),bev=.01,loc=(x,-.89,.45))
    x,y=-1.5,-.55;cyl((x,y,0),.34,.3,stone('E9D8B8'));cyl((x,y,.3),.25,2.0,s,r2=.21);cyl((x,y,2.2),.36,.12,stone('E9D8B8'));cyl((x,y,2.32),.19,.5,s);lathe([(.2,0),(.26,.12),(.2,.34),(.04,.5),(0,.52)],g,smooth_line=6,loc=(x,y,2.8));plate(crescent(.12),.05,g,bev=.018,loc=(x,y,3.46));return dict(el=14,az=-18)
def subj_arab():lantern();glow((0,0,.65),12);return dict(el=12)
def tumbleweed():
    """ball of dry twigs that rolls through the desert stories; it turns, so no side is the top"""
    R=np.random.default_rng(5);ms=[wood(c,mix=.5) for c in('C2925C','94683F','D9B27C')]
    for i in range(64):
        q=np.linalg.qr(R.normal(size=(3,3)))[0];r=R.uniform(.5,1.0)**.6;t=np.linspace(0,R.uniform(1.8,4.6),26);f=R.uniform(0,6.28,3)
        w=r*(1+.05*np.sin(3*t+f[0])+.035*np.sin(7*t+f[1]));o=.12*np.sin(2*t+f[2])
        tube([tuple(w[k]*np.cos(t[k])*q[0]+w[k]*np.sin(t[k])*q[1]+o[k]*q[2]) for k in range(26)],[R.uniform(.024,.042)*(1-.6*abs(2*k/25-1)**3) for k in range(26)],ms[i%3],n=2)
    return dict(el=0,pad=.02)
SIZE={'nav':384,'ic':384} # everything else 768
if __name__=='__main__':
    from ikon2 import finish
    a=sys.argv[1:];q=[x for x in a if '=' in x];o=dict(x.split('=') for x in q);n=[x for x in a if '=' not in x]
    if n==['all']:n=[k for k,v in list(globals().items()) if callable(v) and k.split('_')[0] in('nav','ic','subj','studio')]
    for k in n:
        reset(spp=int(o.get('spp',64)),threads=int(o.get('t',0)));r=globals()[k]();s=SIZE.get(k.split('_')[0],768);shoot('clay_'+k,s,s,ss=1 if s>400 else 2,**{**dict(pad=.04),**r});finish('clay_'+k,s,s)
