"""Crops and packs the renders of pieces.py for the app: python3 pack_haho.py pcs ../../app/src/main/assets/haho"""
from PIL import Image;import numpy as np,json,sys,os,glob
I,O=sys.argv[1]+'/',sys.argv[2]+'/';os.makedirs(O,exist_ok=True)
for f in glob.glob(O+'*'):os.remove(f)
L=lambda n:np.asarray(Image.open(I+n+'.png').convert('RGBA')).astype(float)
fr=json.load(open(I+'frame.json'));out=[f"feet {fr['feet'][0]:.1f} {fr['feet'][1]:.1f}"];tot={}
names=sorted(os.path.basename(f)[:-4] for f in glob.glob(I+'*.png') if '.tmp' not in f and 'tint_' not in f)
for n in names:
    if n.endswith('_2'):a=L(n[:-2]);a[...,3]*=np.clip(L(n)[...,:3].mean(-1)/255/np.maximum(L(n)[...,3]/255,1e-3),0,1)
    else:a=L(n)
    im=Image.fromarray(np.clip(a.round(),0,255).astype(np.uint8));b=im.getchannel('A').point(lambda v:255*(v>4)).getbbox();im=im.crop(b);im.save(O+n+'.webp',quality=82,alpha_quality=80,method=6)
    out.append(f'piece {n} {b[0]} {b[1]} {im.width} {im.height}');k=n.split('_')[0];tot[k]=tot.get(k,0)+os.path.getsize(O+n+'.webp')/1024
# grey to colour: one straight line per channel, measured on renders of the real dyes
def fit(name,grey,col):
    w,r=L(grey),L(col);m=(w[...,3]>250)&(r[...,3]>250);g=w[...,:3].mean(-1);v=[];e=0
    for i in range(3):b,a=np.polyfit(g[m],r[...,i][m],1);v+=[a,b];e+=np.abs(np.clip(a+b*g,0,255)-r[...,i])[m].mean()/3
    out.append('tint '+name+' '+' '.join(f'{x:.3f}' for x in v));print(name,'off by',round(e,1),'of 255')
for c in('merah','krem','biru','hijau','putih','koral'):
    for w in'01':fit(c+w,'tint_abu0',f'tint_{c}{w}')
fit('sign_blue','tint_sign_A6A6A6','tint_sign_2070DC');fit('sign_cream','tint_sign_A6A6A6','tint_sign_FFF6E8')
open(O+'index.txt','w').write('\n'.join(out)+'\n');print({k:round(v) for k,v in tot.items()},'total',round(sum(tot.values())),'KB,',len(names),'pieces')
