# sheet.sh out.png part...: one row per part, a picture every half second
o=$1; shift; d=$(mktemp -d); n=0; for p in "$@"; do ffmpeg -nostdin -v error -y -i $p -vf "select='not(mod(n,30))',scale=236:-1,tile=8x1" -frames:v 1 -vsync 0 $d/$n.png & n=$((n+1)); done; wait
i=""; for k in $(seq 0 $((n-1))); do i="$i -i $d/$k.png"; done; [ $n = 1 ] && cp $d/0.png $o || ffmpeg -nostdin -v error -y $i -filter_complex vstack=$n $o; rm -r $d
