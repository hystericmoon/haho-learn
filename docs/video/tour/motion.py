# look for sudden jumps in finished video parts: motion.py files…
import subprocess,sys,numpy as np
for f in sys.argv[1:]:
    r=subprocess.run(['ffmpeg','-v','error','-i',f,'-vf','scale=270:480','-pix_fmt','gray','-f','rawvideo','-'],capture_output=True).stdout
    a=np.frombuffer(r,np.uint8).reshape(-1,480,270).astype(np.int16); d=np.abs(np.diff(a,axis=0)).mean((1,2)); j=d-np.maximum(np.roll(d,1),np.roll(d,-1)); k=[int(i) for i in np.argsort(-j)[:3]]
    print(f[-16:-4],len(a),'mean %.2f'%d.mean(),'spikes',[(i,round(float(d[i]),2),round(float(j[i]),2)) for i in k])
