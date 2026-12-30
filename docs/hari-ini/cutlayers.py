"""Cuts the renders of layers.py into the loose WebP layers the app moves: python3 cutlayers.py <in dir> <out dir> <prefix> <k> <feet y>"""
from PIL import Image,ImageFilter;import numpy as np,json,sys,os
from scipy import ndimage as nd
I,O,PF,K,FY=sys.argv[1]+'/',sys.argv[2]+'/',sys.argv[3],float(sys.argv[4]),float(sys.argv[5]);os.makedirs(O,exist_ok=True)
L=lambda n:np.asarray(Image.open(I+n+'.png').convert('RGBA')).astype(float)
bg,cl,sh,shh,k,kh=[L(n) for n in('bg','cloud','ship','shiph','slab','slabh')];H,W=bg.shape[:2];pos={};Y=np.arange(H)[:,None];tot=0
def out(n,a,q,rgb=False):
    global tot
    im=Image.fromarray(np.clip(a,0,255).astype(np.uint8));box=(0,0,W,H)
    if rgb:im=im.convert('RGB')
    else:box=im.getchannel('A').point(lambda v:255*(v>6)).getbbox();im=im.crop(box)
    im.save(O+PF+n+'.webp',quality=q,method=6);pos[n]=[round(v/K,2) for v in box];z=os.path.getsize(O+PF+n+'.webp')/1024;tot+=z;print(n,im.size,round(z,1),'KB',pos[n])
out('bg',bg,80,True);out('ship',sh,84)
lab,n=nd.label(nd.binary_dilation(cl[...,3]>6,iterations=3))
cs=sorted([(np.sum(lab==i),i) for i in range(1,n+1)],reverse=True)[:3]
for j,(_,i) in enumerate(cs):a=cl.copy();a[...,3]*=(lab==i);out(f'cloud{j+1}',a,80)
hid=np.clip(k[...,3]-kh[...,3],0,255)*(Y>(FY-22)*K)*(Y<(FY+16)*K);hid=np.maximum.accumulate(hid,0)*(Y<(FY+16)*K);rim=sh.copy();rim[...,3]=np.minimum(rim[...,3],hid);out('rim',rim,86)
cut=(sh[...,3]>200)&(shh[...,3]<60)&(Y>(FY-43)*K);cut=nd.binary_opening(cut,np.ones((5,3)));top=np.array([np.where(cut[:,x])[0].min() if cut[:,x].any() else -1 for x in range(W)],float);xs=np.where(top>0)[0];print('waterline',xs.min(),xs.max(),top[xs][::60])
t=nd.gaussian_filter1d(np.interp(np.arange(W),xs,nd.median_filter(top[xs],25)),4);w=bg.copy();w[...,3]=255*np.clip((Y-t[None]+1)/5,0,1)*np.clip((t.max()+45*K-Y)/(15*K),0,1);out('water',w,80)
json.dump(pos,open(O+PF+'pos.json','w'));print('total',round(tot),'KB')
