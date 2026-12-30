"""Packs the app icon and the logo with Haho from two renders of studio.py: icon.py boy.png logo_boy.png ../../app/src/main/res
Add ../../website/src/img at the end to also write the website's icon.png and icon-touch.png."""
from PIL import Image,ImageDraw,ImageFilter
import numpy as np,sys
B,G,R=Image.open(sys.argv[1]).convert('RGBA'),Image.open(sys.argv[2]).convert('RGBA'),sys.argv[3]+'/'
def shaded(f,dark=.38):
    """soft shadow on the wall behind him, light from the upper left"""
    n=f.width;s=Image.new('L',f.size);s.paste(f.getchannel('A'),(int(n*.022),int(n*.026)));s=s.filter(ImageFilter.GaussianBlur(n*.022)).point(lambda v:int(v*dark));o=Image.new('RGBA',f.size,(10,38,92,0));o.putalpha(s);o.alpha_composite(f);return o
fg=shaded(B);fg.resize((432,432),Image.LANCZOS).save(R+'drawable-nodpi/ic_launcher_boy_fg.webp',quality=90,method=6)
n=fg.width;y,x=np.mgrid[0:n,0:n]/(n-1);t=((x+y)/2)[...,None]
a,m,b=[np.array([int(h[i:i+2],16) for i in(0,2,4)],float) for h in('3D8CF0','2070DC','185FC4')] # same as ic_launcher_bg.xml
w=Image.fromarray(np.where(t<.5,a+(m-a)*t*2,m+(b-m)*(t*2-1)).round().astype(np.uint8)).convert('RGBA');w.alpha_composite(fg);k=n//6;w=w.crop((k,k,n-k,n-k))
for d,s in dict(mdpi=48,hdpi=72,xhdpi=96,xxhdpi=144,xxxhdpi=192).items():
    for nm in('ic_launcher','ic_launcher_round'):
        i=w.resize((s,s),Image.LANCZOS);q=Image.new('L',(s*8,s*8));e=ImageDraw.Draw(q);e.ellipse((0,0,s*8-1,s*8-1),255) if 'round' in nm else e.rounded_rectangle((0,0,s*8-1,s*8-1),s*8*.24,255);i.putalpha(q.resize((s,s),Image.LANCZOS));i.save(R+f'mipmap-{d}/{nm}.png',optimize=True)
if len(sys.argv)>4:
    v=sys.argv[4]+'/';Image.open(R+'mipmap-xxxhdpi/ic_launcher.png').save(v+'icon.png',optimize=True);w.convert('RGB').resize((180,180),Image.LANCZOS).save(v+'icon-touch.png',optimize=True) # iOS rounds the corners itself
# logo: the letters stay as they are, only the boy beside them changes
p=R+'drawable-nodpi/logo_haho_boy.webp';l=Image.open(p).convert('RGBA');px=np.array(l);px[:,:294]=0;l=Image.fromarray(px)
g=G.crop(G.getbbox());h=368;g=g.resize((round(g.width*h/g.height),h),Image.LANCZOS);assert g.width<=286,g.width
l.alpha_composite(g,(288-g.width,408-h));l.save(p,quality=90,method=6)
