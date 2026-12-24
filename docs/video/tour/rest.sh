P=../bl/v/bin/python
while pgrep -f "film.py pop boat" >/dev/null; do sleep 2; done
$P film.py pop tile3 dengar alif cert report soal row1 row2 row3
while pgrep -f plates.sh >/dev/null; do sleep 2; done
$P film.py back day:0-71 & $P film.py back dusk:0-71 & wait
echo ALLDONE
