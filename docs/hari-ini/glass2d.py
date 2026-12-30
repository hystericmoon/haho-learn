# Glass letters from the exact locked outline: the edge is the outline itself, only the inside is lit.
import json,os,sys,numpy as np
from PIL import Image,ImageDraw,ImageChops
from scipy.ndimage import distance_transform_edt as edt,gaussian_filter as gf,shift
A=dict(a.split('=') for a in sys.argv[1:]);K=int(A.get('k',12));OUT=A['out'];RIM=float(A.get('r',15));edge=float(A.get('edge',0))
subs=[np.array(q) for q in json.load(open(os.path.join(os.path.dirname(os.path.abspath(__file__)),"letters.json")))[0]];xs=sorted(subs,key=lambda q:q[:,0].min())
outer=[q for q in xs if not any(o is not q and o[:,0].min()<q[:,0].min() and o[:,0].max()>q[:,0].max() and o[:,1].min()<q[:,1].min() for o in xs)]
cut=(outer[3][:,0].max()+outer[4][:,0].min())/2;w1=outer[3][:,0].max();x2=outer[4][:,0].min();k=w1/(outer[-1][:,0].max()-x2);M=16
P=[q if q[:,0].max()<cut else np.stack([(q[:,0]-x2)*k,q[:,1]*k+151],1) for q in subs]
W,H=int((w1+2*M)*K),int((140*k+151+2*M)*K);m=Image.new('1',(W,H))
for q in P:
    t=Image.new('1',(W,H));ImageDraw.Draw(t).polygon([tuple((p+M)*K) for p in q],fill=1);m=ImageChops.logical_xor(m,t)
a=np.array(m);d=edt(a)/K
# inflate like a blown-glass balloon: solve a soap film over each letter, so there are no creases
from scipy.sparse import coo_matrix;from scipy.sparse.linalg import spsolve;from scipy.ndimage import zoom
q=max(1,round(K/1.5));lo=a[::q,::q];idx=-np.ones(lo.shape,int);ii=np.argwhere(lo);idx[lo]=np.arange(len(ii));r=[np.arange(len(ii))];cc=[np.arange(len(ii))];v=[np.full(len(ii),4.)]
for dy,dx in((0,1),(0,-1),(1,0),(-1,0)):
    nb=idx[ii[:,0]+dy,ii[:,1]+dx];o=nb>=0;r.append(np.nonzero(o)[0]);cc.append(nb[o]);v.append(-np.ones(o.sum()))
u=np.zeros(lo.shape);u[lo]=spsolve(coo_matrix((np.concatenate(v),(np.concatenate(r),np.concatenate(cc)))).tocsc(),np.full(len(ii),(q/K)**2))
u=zoom(u,(H/lo.shape[0],W/lo.shape[1]),order=1)[:H,:W];u=gf(u,1.0*K);h=np.sqrt(np.maximum(u,0)+1.5)*float(A.get('puff',1.5))
gy,gx=np.gradient(h,1/K);n=1/np.sqrt(gx**2+gy**2+1);nx,ny,nz=-gx*n,-gy*n,n
hexc=lambda s:np.array([int(s[i:i+2],16)/255 for i in(1,3,5)])
yy=((np.arange(H)/K-M)/(140*k+151)).clip(0,1)[:,None]
st=[(0,A.get('c0','#10C79A')),(.42,A.get('c1','#06A9A6')),(.62,A.get('c2','#0B8AD8')),(1,A.get('c3','#0B57D8'))]
base=np.stack([np.interp(yy,[s[0] for s in st],[hexc(s[1])[i] for s in st]) for i in range(3)],-1)*np.ones((H,W,1))
# light comes from the top left, crosses the glass and pools at the bottom right
mix=lambda c,to,w:c*(1-w[...,None])+np.array(to)*w[...,None]
ss=lambda x,a,b:(lambda u:u*u*(3-2*u))(np.clip((x-a)/(b-a),0,1))
lit=-(nx*.45+ny*.89)                                             # 1 = facing the light, top left
col=lambda k,d:hexc(A[k]) if k in A else np.array(d)   # deepc, rimc: colour the shade goes to (black if left out); poolc, midc: the light; shc: the shadow
thick=1-ss(d,0,11);c=mix(base,col('deepc',[0,0,0]),float(A.get('deep',.34))*thick*ss(lit,-.35,.5))                # deep at the edge near the light
c=mix(c,col('poolc',[.55,1,.96]),float(A.get('pool',.62))*ss(-lit,.10,.62))                        # light pools at the far side
c=mix(c,col('midc',[.75,1,.97]),float(A.get('mid',.20))*ss(d,5,17)*ss(-lit,-.25,.15))            # see-through middle
c=mix(c,col('rimc',[0,0,0]),float(A.get('rim',.40))*np.exp(-(d/1.7)**2))                        # thin dark outline
win=ss(ny,-.62,-.56)*(1-ss(ny,-.36,-.31))*ss(-nx,-.42,-.30)*ss(d,2.6,3.6)  # a window reflected along the top
c=mix(c,[1,1,1],float(A.get('win',.78))*win)
bk=ss(ny,.52,.60)*ss(d,2.0,2.8)*(1-ss(d,4.2,5.4));c=mix(c,[1,1,1],float(A.get('twin',.55))*bk)       # its faint twin along the bottom
al=a.astype(float);rgb=c.clip(0,1)
if edge:   # white backing
    od=edt(~a)/K;ea=np.clip((edge-od)*K+.5,0,1);w=np.array([1,.995,.97]);rgb=np.where(a[...,None],rgb,w*(1-.10*np.exp(-(od/1.6)**2))[...,None]);al=ea
sh=gf(shift(al,(5*K,1.2*K),order=0),2.6*K)*float(A.get('sh',.3));fa=al+sh*(1-al);rgb=(rgb*al[...,None]+hexc(A.get('shc','#0A3F78'))*(sh*(1-al))[...,None])/np.maximum(fa,1e-6)[...,None]
im=Image.fromarray((np.dstack([rgb*fa[...,None],fa]).clip(0,1)*255).astype('uint8'),'RGBa');w=int(A.get('w',880));im.resize((w,round(w*H/W)),Image.LANCZOS).convert('RGBA').save(OUT);print(im.size,W/K,H/K)
