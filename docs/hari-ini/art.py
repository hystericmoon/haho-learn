# sail / jib / flag pictures: colour with seams, stitches, patches, eyelets
from PIL import Image, ImageDraw, ImageFilter
import numpy as np, os
H=os.path.dirname(os.path.abspath(__file__))+'/tex/'
def stitch(d,pts,c,w=5,dash=26,gap=16):
    for (x0,y0),(x1,y1) in zip(pts,pts[1:]):
        L=((x1-x0)**2+(y1-y0)**2)**.5;n=int(L/(dash+gap))
        for i in range(n):
            a=i*(dash+gap)/L;b=a+dash/L;d.line([(x0+(x1-x0)*a,y0+(y1-y0)*a),(x0+(x1-x0)*b,y0+(y1-y0)*b)],fill=c,width=w)
def sail(name,base,band,seams,edge,thread,patch=None):
    N=2048;im=Image.new('RGB',(N,N),base);d=ImageDraw.Draw(im);hm=Image.new('L',(N,N),128);h=ImageDraw.Draw(hm)
    for a,b,c in band: d.rectangle([0,a*N,N,b*N],fill=c)
    for s in seams:
        y=int(s*N);h.rectangle([0,y-20,N,y+20],fill=168);d.line([(0,y+21),(N,y+21)],fill=tuple(int(v*.82) for v in im.getpixel((9,min(N-1,y+40)))),width=5)
        for q in(-12,12): stitch(d,[(0,y+q),(N,y+q)],thread);stitch(h,[(0,y+q),(N,y+q)],120)
    e=62
    for r in([0,0,N,e],[0,N-e,N,N],[0,0,e,N],[N-e,0,N,N]): d.rectangle(r,fill=edge);h.rectangle(r,fill=185)
    q=e-14
    for p in([(0,q),(N,q)],[(0,N-q),(N,N-q)],[(q,0),(q,N)],[(N-q,0),(N-q,N)]): stitch(d,p,thread);stitch(h,p,130)
    for cx in(0,N):
        for cy in(0,N):
            R=230;d.pieslice([cx-R,cy-R,cx+R,cy+R],0,360,fill=edge);h.pieslice([cx-R,cy-R,cx+R,cy+R],0,360,fill=190)
            pts=[(cx+(R-20)*np.cos(t),cy+(R-20)*np.sin(t)) for t in np.linspace(0,6.283,33)];stitch(d,pts,thread,5,20,14)
    for i in range(9):
        t=(i+.5)/9*N
        for x,y in((t,34),(t,N-34),(34,t),(N-34,t)): d.ellipse([x-15,y-15,x+15,y+15],fill='#C99B3F');d.ellipse([x-7,y-7,x+7,y+7],fill='#5b3a20');h.ellipse([x-15,y-15,x+15,y+15],fill=225);h.ellipse([x-7,y-7,x+7,y+7],fill=90)
    if patch:
        x,y,s,c=patch;x*=N;y*=N;s*=N;pp=[(x,y),(x+s,y+s*.06),(x+s*.96,y+s*.9),(x-s*.05,y+s*.85)];d.polygon(pp,fill=c);h.polygon(pp,fill=175);m=[(a+(x+s/2-a)*.12,b+(y+s/2-b)*.12) for a,b in pp];stitch(d,m+m[:1],thread)
    im.save(H+name+'.png');hm.filter(ImageFilter.GaussianBlur(2.2)).save(H+name+'_h.png')
sail('main','#FFD04A',[(.0,.2,'#FFF3D6'),(.8,1,'#FFF3D6')],[.2,.4,.6,.8],'#FFF7E6','#C9702F',(.12,.63,.11,'#7CCFC6'))
sail('jib','#FFF3DC',[(.42,.66,'#EF5A48')],[.2,.42,.66,.84],'#FFFaf0','#C9702F')
sail('flag','#EF5A48',[],[.5],'#EF5A48','#FFE2C0')
