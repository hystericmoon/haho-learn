# Hari Ini: ship, sea and glass logo

How the pictures behind Haho on "Hari Ini" and the glass logo in the left bar were made. The app only ships the finished WebP files; nothing here runs in the app.

| File | What it does |
|---|---|
| `ship.py` | Blender 4.5 (Cycles) scene: ship, sea, islands, clouds. Writes the picture and a `_mask.png` that says which part of the hull is in front of Haho |
| `art.py` | Draws the sails and the flag into `tex/` |
| `glass2d.py`, `letters.json` | Satin glass letters from the locked logo outline |
| `pack.py` | Turns the renders into `sea_ship_*.webp`, the front rims and `logo_haho_glass.webp` |

Haho himself is **not** in the pictures: `HahoKidShip.kt` draws him in code, so he wears what the child picked. `tex/boy.png` is only there for his shadow on the sail. The camera numbers (feet, scale, rim box) in `ship.py`, `pack.py` and `HahoKidShip.kt` belong together: change one, change all.

## Haho in 3D (proposal, not in the app yet)
`kid.py` models him from the same numbers and colours as `HahoKidFigure.kt`, with every outfit, scarf colour and pose. Scarf patterns other than Garis Tegak and Polos are not modelled yet. `kidtex.py` makes the knit, peci and batik textures, `studio.py` renders him alone and `ship_with_haho.py` on the ship. His face stays fully blank and his hands have no fingers.

```
python3 studio.py -- outfit=langit pose=jalan out=haho.png
```

## Make them again
Needs `pip install bpy==4.5.0 numpy pillow scipy` and these free (CC0) files from Poly Haven in `tex/`, 1k size, JPG `diff`, `disp`, `nor_gl`, `rough`: `blue_painted_planks`, `hessian_230`, `raw_plank_wall`, `rough_linen`, `white_planks_clean`; plus the sky `kloofendal_48d_partly_cloudy_puresky_1k.hdr`, saved as `tex/sky.hdr`.

```
python3 art.py
python3 ship.py -- shape=tablet spp=24 k=2 out=wide.png
python3 ship.py -- shape=phone spp=24 k=2 out=tall.png
python3 glass2d.py k=6 w=900 win=.16 twin=.08 pool=.30 mid=.10 deep=.20 rim=.22 sh=.16 c0=#2070DC c1=#2070DC c2=#2070DC c3=#2070DC out=logo.png
python3 pack.py wide.png tall.png logo.png ../../app/src/main/res/drawable-nodpi
```
