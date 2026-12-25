# join finished parts + sound into one mp4 under 100 MB. usage: bash join.sh <list.txt> <tour.wav> <out.mp4>
# list.txt: lines "file '/abs/part.mp4'" in film order (each *.mp4.parts folder has one; put them together if exported in ranges)
set -e; L=${1:-film.mp4.parts/list.txt}; S=${2:-tour.wav}; O=${3:-haho-learn-tour.mp4}
ffmpeg -y -loglevel error -f concat -safe 0 -i "$L" -i "$S" -map 0:v -map 1:a -c:v libx264 -preset medium -crf 19 -maxrate 9M -bufsize 18M -pix_fmt yuv420p \
 -color_range tv -colorspace bt709 -color_primaries bt709 -color_trc bt709 -c:a aac -b:a 192k -shortest -movflags +faststart "$O"
ls -la "$O"
