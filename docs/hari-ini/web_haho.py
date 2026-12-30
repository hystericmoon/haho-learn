"""Haho for the website's boat: the real model from kid.py, made light enough for a browser.
   python3 web_haho.py            writes ../../website/src/haho.bin
No textures are needed: only his shapes and colours are taken. The page draws the peci's diamonds itself.
File: uint32 header length, JSON header (padded to 4), then Int16 positions, Int8 normals (padded to 2),
Uint16 indices, and Int16 peci coordinates for the parts marked peci. Y is up, he faces +z, feet at y=0."""
import bpy,sys,os,json,math,struct,numpy as np
from mathutils import Vector
from mathutils.bvhtree import BVHTree
H=os.path.dirname(os.path.abspath(__file__))+'/';sys.path.insert(0,H)
OUT=sys.argv[sys.argv.index('--')+1] if '--' in sys.argv else H+'../../website/src/haho.bin'
import kid
bpy.ops.wm.read_factory_settings(use_empty=True);S=bpy.context.scene;S.render.threads_mode='FIXED';S.render.threads=2

# colours only: stand-ins for the cloth and clay materials
def fab(name,col,**k):
    m=bpy.data.materials.new(name);m['col']=col.lstrip('#');return m
kid.fab=fab
# fewer rows and columns of the same surfaces: (rows, columns)
SIZE={'face':(17,37),'hair':(15,33),'ear':(9,13),'cap':(19,41),'band':(6,41),'hem':(4,37),'koko':(13,31),'piping':(28,5),
 'patch':(5,4),'btn':(5,9),'btnrim':(7,4),'strap':(13,3),'sleeve':(10,13),'sh':(7,11),'cuff':(6,15),'hand':(11,17),'leg':(5,13),
 'fold':(4,13),'bag':(11,21),'flap':(11,21),'handle':(8,6),'tail':(6,21),'fringe':(5,6),
 'cone':(3,25),'lead':(3,8),'face':(16,33),'cap':(16,35),'piping':(24,5),'sleeve':(9,13),'hand':(10,15)}
grid0=kid.grid
def pick(n,k):
    if not k or n<=k:return np.arange(n)
    i=np.unique(np.round(np.linspace(0,n-1,k)).astype(int))
    return np.unique(np.concatenate([i,[1,n-2]])) if k>8 else i # keeps the rim of a capped end
def grid(name,P,UV,m,parent,solid=0,bevel=0,off=-1,sub=0,attr=None):
    n,c=P.shape[:2]
    if name in('lower','upper'): # sample every rib at its groove and three points across it, so the ribs stay
        d=np.linalg.norm(P[:-1,0]-P[:-1,c//2],axis=1);N=len(d)
        g=[i for i in range(N) if d[i]<=min(d[(i+j)%N] for j in range(-7,8))];cols=[]
        for a,b in zip(g,g[1:]+[g[0]+N]):cols+=[a,a+(b-a)*.17,a+(b-a)*.5,a+(b-a)*.83]
        cols=np.round(cols).astype(int)%N;cols=np.append(cols,cols[0]);I=cols;J=pick(c,10);print(name,'ribs',len(g))
        P,UV=P[I][:,J],UV[I][:,J]
    elif name=='hex' and c>20:J=pick(c,13);P,UV=P[:,J],UV[:,J] # the white band round the pencil
    elif name in SIZE:
        r,k=SIZE[name];I,J=pick(n,r),pick(c,k);P,UV=P[I][:,J],UV[I][:,J]
    return grid0(name,P,UV,m,parent,solid=solid,bevel=0,off=off,sub=0)
kid.grid=grid
root=kid.build('sekolah','cocok','tegak','pensil_merah','angkat')
bpy.context.view_layer.update();dg=bpy.context.evaluated_depsgraph_get()

# every object as triangles in the page's space, grouped by material
parts={};order=[]
peci=None
for o in S.objects:
    if o.type!='MESH' or o.name.split('.')[0] in('shoe','sole','welt'):continue # his feet never show: he stands in a boat
    ev=o.evaluated_get(dg);me=ev.to_mesh();me.calc_loop_triangles()
    V=np.array([tuple(o.matrix_world@v.co) for v in me.vertices]);V=np.stack([V[:,0],V[:,2],-V[:,1]],1)
    F=np.array([t.vertices for t in me.loop_triangles]);m=o.data.materials[0];name=m.name.split('.')[0]
    a=V[F[:,0]];cr=np.cross(V[F[:,1]]-a,V[F[:,2]]-a);F=F[np.linalg.norm(cr,axis=1)>1e-7]
    # turn each loose piece so that its faces look outwards
    up=list(range(len(V)))
    def top(i):
        while up[i]!=i:up[i]=up[up[i]];i=up[i]
        return i
    for t in F:
        for i in t[1:]:up[top(i)]=top(t[0])
    lab=np.array([top(t[0]) for t in F])
    for l in np.unique(lab):
        s=np.where(lab==l)[0];a,b,c=V[F[s,0]],V[F[s,1]],V[F[s,2]];mid=V[np.unique(F[s])].mean(0)
        if np.einsum('ij,ij->i',(a+b+c)/3-mid,np.cross(b-a,c-a)).sum()<0:F[s]=F[s][:,::-1]
    loc=None
    if name=='peci': # where each point sits on the crown: turns around it, and length up and over it
        inv=np.array(o.matrix_world.inverted());B=np.array([tuple(o.matrix_world@v.co) for v in me.vertices]);loc=B@inv[:3,:3].T+inv[:3,3]
    if name not in parts:parts[name]=dict(V=[],F=[],col=m['col'],loc=[],n=0);order.append(name)
    p=parts[name];p['V'].append(V);p['F'].append(F+p['n']);p['n']+=len(V)
    if loc is not None:p['loc'].append(loc)
    ev.to_mesh_clear()
for p in parts.values():p['V']=np.concatenate(p['V']);p['F']=np.concatenate(p['F'])

# drop what nobody can ever see: faces from which no ray gets out
allV=[];allF=[];n=0
for k in order:allV+=parts[k]['V'].tolist();allF+=(parts[k]['F']+n).tolist();n+=len(parts[k]['V'])
bvh=BVHTree.FromPolygons(allV,allF)
g=(1+5**.5)/2;D=[];N=96
for i in range(N):
    y=1-2*(i+.5)/N;r=math.sqrt(1-y*y);D.append(np.array([r*math.cos(2*math.pi*i/g),y,r*math.sin(2*math.pi*i/g)]))
def seen(a,b,c):
    nn=np.cross(b-a,c-a);nn/=np.linalg.norm(nn)
    out=[d for d in D if d@nn>.12];mid=(a+b+c)/3
    for q in(mid,mid+(a-mid)*.8,mid+(b-mid)*.8,mid+(c-mid)*.8):
        o=Vector(q+nn*.006)
        for d in out:
            if bvh.ray_cast(o,Vector(d))[0] is None:return True
    return False
for k in order:
    p=parts[k];V=p['V'];p['F']=p['F'][[seen(*V[t]) for t in p['F']]]

# smooth normals, split at hard edges; only the points still in use
def finish(p):
    V,F=p['V'],p['F'];fn=np.cross(V[F[:,1]]-V[F[:,0]],V[F[:,2]]-V[F[:,0]]);area=np.linalg.norm(fn,axis=1);un=fn/area[:,None]
    key=np.round(V*2000).astype(int);ids={};vid=np.array([ids.setdefault(tuple(q),i) for i,q in enumerate(key)])
    around={}
    for f,t in enumerate(F):
        for i in t:around.setdefault(vid[i],[]).append(f)
    loc=np.concatenate(p['loc']) if p['loc'] else None
    P=[];Nn=[];UV=[];I=[];seenv={}
    for f,t in enumerate(F):
        uv=None
        if loc is not None:
            q=loc[t];turn=np.arctan2(q[:,0],-q[:,1])/(2*math.pi)*30
            if np.ptp(turn)>15:turn=np.where(turn<0,turn+30,turn)
            rad=np.hypot(q[:,0],q[:,1]);along=np.where(q[:,2]<.46,q[:,2],.46+(1.02-np.minimum(rad,1.02))*.8+np.maximum(q[:,2]-.46,0)*.45)
            uv=np.stack([turn,along/.38],1)
        for j,i in enumerate(t):
            s=[g for g in around[vid[i]] if un[g]@un[f]>.55];nn=fn[s].sum(0);nn/=np.linalg.norm(nn)
            k=(vid[i],tuple(np.round(nn*40).astype(int)),None if uv is None else tuple(np.round(uv[j]*100).astype(int)))
            if k not in seenv:
                seenv[k]=len(P);P.append(V[i]);Nn.append(nn)
                if uv is not None:UV.append(uv[j])
            I.append(seenv[k])
    return np.array(P),np.array(Nn),np.array(I),np.array(UV)
SOFT={'skin','hair','button','pm','wd','ld','bd'} # smooth clay; everything else is cloth
head=[];pos=[];nor=[];ind=[];uvs=[];v0=0;i0=0
for k in order:
    p=parts[k]
    if not len(p['F']):continue
    P,Nn,I,UV=finish(p)
    head.append(dict(name=k,color='#'+p['col'],cloth=k not in SOFT,peci=k=='peci',v=[v0,len(P)],i=[i0,len(I)]))
    pos.append(P);nor.append(Nn);ind.append(I);uvs+=[UV] if len(UV) else [];v0+=len(P);i0+=len(I)
    print(k,len(P),'points',len(I)//3,'triangles')
assert v0<65536
P=np.concatenate(pos);SC=8000
assert np.abs(P).max()*SC<32767
meta=json.dumps(dict(scale=SC,verts=v0,indices=i0,top=round(float(P[:,1].max()),3),parts=head),separators=(',',':')).encode()
meta+=b' '*(-len(meta)%4)
nb=np.round(np.concatenate(nor)*127).astype(np.int8).tobytes();nb+=b'\0'*(len(nb)%2)
data=struct.pack('<I',len(meta))+meta+np.round(P*SC).astype('<i2').tobytes()+nb+np.concatenate(ind).astype('<u2').tobytes()+np.round(np.concatenate(uvs)*512).astype('<i2').tobytes()
open(OUT,'wb').write(data)
import zlib
print('TOTAL',v0,'points',i0//3,'triangles',len(data),'bytes',len(zlib.compress(data,9)),'compressed; top',P[:,1].max())
