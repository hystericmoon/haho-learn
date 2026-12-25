# docs/video/tour -> a fresh work folder. usage: bash setup.sh <empty work folder>   then work in <folder>/film
set -e; S=$(cd "$(dirname "$0")" && pwd); R=$(cd "$S/../../.." && pwd); mkdir -p "$1/bl/hdri" "$1/bl/tex"; W=$(cd "$1" && pwd)
cp -r "$S" "$W/film"; cd "$W/film"; ln -s "$R/app/src/main/res/drawable-nodpi" art; ln -s "$R/app/src/main/res/font" font; ln -s ../bl/hdri hdri; ln -s ../bl/tex tex; ln -s ui411 ui
python3 -m venv "$W/bl/v"; "$W/bl/v/bin/pip" -q install bpy==5.2.6 numpy pillow # needs Python 3.13
for h in kloofendal_48d_partly_cloudy_puresky belfast_sunset_puresky; do curl -fsSL -o ../bl/hdri/$h.hdr https://dl.polyhaven.org/file/ph-assets/HDRIs/hdr/4k/${h}_4k.hdr; done # Poly Haven, CC0
for m in diff disp nor_gl rough; do curl -fsSL -o ../bl/tex/sand_03_$m.jpg https://dl.polyhaven.org/file/ph-assets/Textures/jpg/2k/sand_03/sand_03_${m}_2k.jpg; done
../bl/v/bin/python - <<'P'
import glob, os
from PIL import Image
for f in glob.glob('ui411/*.webp') + glob.glob('out/**/*.webp', recursive=True): Image.open(f).save(f[:-5] + '.png', compress_level=1); os.remove(f)
P
[ -d "$R/website/node_modules" ] || (cd "$R/website" && npm ci); ln -s "$R/website/node_modules" player/node_modules; echo "ready: $W/film"
