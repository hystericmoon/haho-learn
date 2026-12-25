import sys
from PIL import Image, ImageDraw
import os
W,cw,ch=int(sys.argv[1]),int(sys.argv[2]),int(sys.argv[3]); fs=[f for f in sys.argv[4:] if os.path.exists(f)]
r=-(-len(fs)//W); s=Image.new('RGB',(W*cw,r*ch),(150,180,190)); d=ImageDraw.Draw(s)
for i,f in enumerate(fs):
    im=Image.open(f).convert('RGBA'); im.thumbnail((cw-6,ch-16)); x,y=i%W*cw,i//W*ch; s.paste(im,(x+3,y+13),im); d.text((x+3,y),os.path.basename(f)[:-4],fill=(0,0,0))
s.save('t.png')
