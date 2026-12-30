# Hari Ini: Haho, ship, sea and glass logo in 3D

How the 3D pictures were made. The app only ships the finished WebP files; nothing here runs in the app.

| File | What it does |
|---|---|
| `kid.py`, `kidtex.py` | Haho himself: every outfit, scarf pattern, pose, thing to hold and little sign; knit, peci and batik textures |
| `pieces.py` | Renders Haho in loose pieces (legs, body, arms, head, scarf, peci, item, sign), all from one camera |
| `pack_haho.py` | Crops them into `assets/haho/*.webp` and writes `index.txt`: where each piece goes and how the grey scarf and signs turn into each colour |
| `layers.py` | Blender 4.5 (Cycles) scene: ship, sea, islands, clouds, in loose layers |
| `cutlayers.py` | Turns those into `sea_wide_*.webp` and `sea_tall_*.webp`, and prints where each layer goes |
| `studio.py` | One picture of the whole Haho, to look at a change |
| `web_haho.py` | Makes him light for the boat on the website: `website/src/haho.bin` (shapes and colours only, no textures). Run `python3 web_haho.py` after a change to `kid.py` |
| `icon.py` | App icon and the logo with Haho beside it, from two pictures of `studio.py` |
| `art.py` | Draws the sails and the flag into `tex/` |
| `glass2d.py`, `letters.json`, `pack.py` | Satin glass logo from the locked logo outline, in the yellow of the Hari Ini tab (`ClaySunnyYellow`, edge `ClaySunnyLip`); `pack.py` writes all three app logos |

His face stays fully blank and his hands have no fingers.

## How the app uses them
- `HahoKidFigure.kt` lays the pieces on top of each other and colours the scarf. `kidParts` there holds the small head tilts and lifts of each pose; they come from the poses in `kid.py`. The names of the pieces are the ids in `HahoKidLook.kt`.
- `HahoKidShip.kt` moves the sea layers. Its numbers (feet, scale, where each layer goes) come from `layers.py` and `cutlayers.py`: change one, change all.
- A new outfit is 12 new pieces, about 60 KB. A new scarf colour costs nothing: add it to `kid.py`, render `jobs=tint` and pack again.

- His head is 0.84 of the flat drawing (`HEAD` in `kid.py`). Change it and the crops in `HahoKid.kt`, the peci numbers in `HahoKidFigure.kt` and `KID_HEAD_TOP` in `HahoKidShip.kt` change too.

## Make them again
Needs `pip install bpy==4.5.0 numpy pillow scipy` and these free (CC0) files from Poly Haven in `tex/`, 1k size, JPG `diff`, `disp`, `nor_gl`, `rough`: `blue_painted_planks`, `hessian_230`, `raw_plank_wall`, `rough_linen`, `white_planks_clean`; plus the sky `kloofendal_48d_partly_cloudy_puresky_1k.hdr`, saved as `tex/sky.hdr`.

```
python3 art.py
python3 pieces.py -- jobs=n,d,m,k,item,sign,tint,sekolah,langit,taman,lebaran,batik,karang out=pcs/
python3 pack_haho.py pcs ../../app/src/main/assets/haho
python3 studio.py -- clear=1 el=6 pose=berdiri u=308.57 w=1296 h=1296 cx=0 cz=2.42 spp=64 out=boy.png
python3 studio.py -- clear=1 el=6 pose=angkat u=320 w=1200 h=1500 cx=-.2 cz=1.9 spp=64 out=logo_boy.png
python3 icon.py boy.png logo_boy.png ../../app/src/main/res
python3 layers.py -- shape=tablet k=1.6 out=wide/
python3 layers.py -- shape=phone k=2 out=tall/
python3 cutlayers.py wide sea wide_ 1.6 574
python3 cutlayers.py tall sea tall_ 2 668
python3 glass2d.py k=6 w=1200 win=.35 twin=.2 mid=.10 pool=.45 deep=.75 rim=.9 sh=.30 c0=#FFD54F c1=#FFD54F c2=#FFD54F c3=#FFD54F poolc=#FFF0B0 midc=#FFE588 deepc=#E0AD24 rimc=#C98A10 shc=#7A5200 out=logo.png
python3 pack.py logo.png ../../app/src/main/res/drawable-nodpi
```
All of Haho takes about 45 minutes on four processor cores. `pieces.py` skips what is already there.
