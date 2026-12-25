import sys; from PIL import Image
d,cols,w=sys.argv[1],int(sys.argv[2]),int(sys.argv[3]); ts=[float(x) for x in sys.argv[4:]]; h=w*16//9
s=Image.new('RGB',(cols*(w+4),-(-len(ts)//cols)*(h+4)))
for i,t in enumerate(ts): s.paste(Image.open(f'{d}/t{t:.3f}.png').convert('RGB').resize((w,h),Image.LANCZOS),(i%cols*(w+4),i//cols*(h+4)))
s.save('t.png')
