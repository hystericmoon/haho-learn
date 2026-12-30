"""Small tiling textures for Haho's clothes: height maps (_h) and pattern masks, written with bpy so nothing else is needed."""
import numpy as np, bpy, os
T=os.path.dirname(os.path.abspath(__file__))+'/ktex/';os.makedirs(T,exist_ok=True)
def save(name,a):
    a=np.clip(np.asarray(a,np.float32),0,1);h,w=a.shape[:2]
    if a.ndim==2:a=np.repeat(a[...,None],3,2)
    px=np.concatenate([a,np.ones((h,w,1),np.float32)],2)[::-1];im=bpy.data.images.new(name,w,h,alpha=False,float_buffer=False);im.colorspace_settings.name='Non-Color';im.pixels.foreach_set(px.ravel());im.filepath_raw=T+name+'.png';im.file_format='PNG';im.save();bpy.data.images.remove(im)
def uv(n,m=None):
    m=m or n;return np.meshgrid((np.arange(n)+.5)/n,(np.arange(m)+.5)/m)
def make():
    # stocking stitch: 4 x 4 little V's
    u,v=uv(512);h=np.zeros_like(u);k=4
    for di in(-1,0,1):
        for dj in(-1,0,1):
            x=(u*k)%1+di;y=(v*k)%1+dj
            for s in(-1,1):
                cx,cy=x-.5-s*.24,y-.5;a=s*.52;p=cx*np.cos(a)+cy*np.sin(a);q=-cx*np.sin(a)+cy*np.cos(a);d=(p/.25)**2+(q/.66)**2;h=np.maximum(h,np.sqrt(np.clip(1-d,0,1))*(.93+.07*np.sin(p*70)))
    save('knit_h',h)
    # crochet peci: one tile holds two staggered diamond holes
    u,v=uv(704,1216);X=u*.22;Y=v*.38;D=np.full_like(u,9.)
    for cx,cy in((0,0),(.22,0),(0,.38),(.22,.38),(.11,.19)): D=np.minimum(D,np.abs(X-cx)/.062+np.abs(Y-cy)/.074)
    hole=np.clip((1.0-D)/.12,0,1);rim=np.exp(-((D-1.22)/.16)**2);st=(np.abs(np.sin(X*np.pi/.0275))**.7)*(np.abs(np.sin(Y*np.pi/.02375))**.7)
    save('peci_h',np.clip(.42+.16*st+.34*rim-.42*hole,0,1));save('peci_m',hole)
    # kawung batik, same numbers as the app
    u,v=uv(520);X,Y=u*26,v*26;c=np.array([246,225,185.])/255;img=np.ones(u.shape+(3,))*c
    def put(m,col):
        m=np.clip(m,0,1)[...,None];img[:]=img*(1-m)+m*np.array(col)/255.
    for x,y,a,b in((13,6,3.4,5.4),(13,20,3.4,5.4),(6,13,5.4,3.4),(20,13,5.4,3.4)): put((1-np.hypot((X-x)/a,(Y-y)/b))*12,(169,96,47))
    for x in(0,26):
        for y in(0,26): put((2.6-np.hypot(X-x,Y-y))*4,(59,134,214))
    save('batik',img)
if __name__=='__main__':make()
