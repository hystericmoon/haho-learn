# work folder -> docs/video/tour (pictures packed small as WebP). usage: bash save.sh <repo>
set -e; D=$1/docs/video/tour; P=${P:-../bl/v/bin/python}; mkdir -p $D/out $D/ui411 $D/player
cp SPEC.md WalkthroughShots.kt *.py *.sh scenes.json pops.json title.json film.sample.json film.resolved.json $D/; cp -rL nodes411 glb $D/
cp player/{player.js,export.mjs,server.mjs,page.html} $D/player/; [ -f player/STATE.md ] && cp player/STATE.md $D/player/
$P - $D <<'P'
import sys, glob, os, json
from PIL import Image
D = sys.argv[1]
def put(f, g, **k):
    if not os.path.exists(g) or os.path.getmtime(g) < os.path.getmtime(f): Image.open(f).save(g, 'WEBP', method=4, **k)
for f in glob.glob('ui411/*.png'): put(f, f'{D}/ui411/{os.path.basename(f)[:-4]}.webp', lossless=True)
import shutil
for j in glob.glob('out/*.json'): # only finished pictures: the .json is written last
    n = os.path.basename(j)[:-5]
    if n.startswith('t_'): continue
    shutil.copy2(j, D + '/out/')
    if os.path.exists(f'out/{n}.bin'): shutil.copy2(f'out/{n}.bin', D + '/out/')
    k = json.load(open(j)).get('frames', 1)
    for f in ([f'out/{n}.png'] if k == 1 else [f'out/{n}_{i:02d}.png' for i in range(k)]): put(f, f'{D}/out/{os.path.basename(f)[:-4]}.webp', quality=95, exact=True)
for f in glob.glob('out/sea_*/*.png'): os.makedirs(D + '/' + os.path.dirname(f), exist_ok=True); put(f, D + '/' + f[:-4] + '.webp', quality=95)
P
du -sh $D
