# final_check.sh video.mp4: specs, loudness, black frames, seams
v=$1; ls -la $v
(ffprobe -v error -count_packets -show_entries stream=codec_name,width,height,r_frame_rate,nb_read_packets,duration,color_space -of csv=p=0 $v) &
(ffmpeg -nostdin -hide_banner -i $v -vn -af ebur128=peak=true -f null - 2>&1 | grep -E "^ +(I|Peak):") &
(ffmpeg -nostdin -hide_banner -i $v -an -vf scale=135:-1,blackdetect=d=0.01:pix_th=0.08 -f null - 2>&1 | grep black_start || echo "no black frames") &
wait
../bl/v/bin/python - $v <<'P'
import subprocess,sys,numpy as np
r=subprocess.run(['ffmpeg','-v','error','-i',sys.argv[1],'-vf','scale=135:240','-pix_fmt','gray','-f','rawvideo','-'],capture_output=True).stdout
a=np.frombuffer(r,np.uint8).reshape(-1,240,135).astype(np.int16); d=np.abs(np.diff(a,axis=0)).mean((1,2)); j=d-np.maximum(np.roll(d,1),np.roll(d,-1))
print('frames',len(a)); print('seams',{s:round(float(j[s*60-1]),2) for s in (40,44,52,60,72,76,84,88,108,116)}); print('biggest jumps (s, size)',[(round((i+1)/60,2),round(float(j[i]),2)) for i in np.argsort(-j)[:12]])
P
