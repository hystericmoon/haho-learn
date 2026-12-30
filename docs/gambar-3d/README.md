# How the 3D pictures are made

Every picture is a Blender scene written in Python (`pip install bpy pillow numpy`). `kit.py` holds the shared light, camera and materials; textures are CC0 from Poly Haven, fetched once.

| Script | Makes |
|---|---|
| `ikon.py`, `ikon2.py` | icons in the bars, subjects, Studio, Peta, Stikerku, Pojok Cerita |
| `stiker.py` | the 24 stickers |
| `pemandangan.py` | story backgrounds, login, map, scenes, home |
| `mainan_a.py` | Bola Bekel, Congklak, Dam-daman |
| `mainan_b.py` | Layangan, Kelereng, Engklek, Susun Batik |

Run from an empty work folder:

```bash
ART_WORK=$PWD TEXRES=2k python /path/to/docs/gambar-3d/pemandangan.py map_bg spp=48 t=2
```

The result is `out/<name>.webp`. Look at it, then copy it to `app/src/main/res/drawable-nodpi/`. `k=0.4` (only `pemandangan.py`) makes a quick small draft; delete it before the real run.

Sizes and rules: `brief/`. Hard rule: no living being has eyes or facial features. If a picture breaks it, make it again, never retouch.

## Not made at final size yet
The app still has the **old** picture for these. Small drafts looked right, so only the full-size run is needed:

- `pemandangan.py`: `login_world`, `map_bg`, `scene_beach`, `scene_classroom`, `scene_sawah`
- `mainan_a.py`: `bkl_bg_port`, `dmd_bg_port`
