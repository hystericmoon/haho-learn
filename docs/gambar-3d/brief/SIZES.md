# NEW FINAL SIZES (owner's order: "very sharp and in a high resolution"). Overrides "exact old pixel size" in BRIEF.md
Same aspect ratio, same framing, same centre and same relative extent inside the canvas as decided; only more pixels.
| pictures | new size |
|---|---|
| clay_nav_*, clay_ic_* | 384x384 |
| clay_subj_*, clay_studio_*, clay_story_corner | 768x768 |
| clay_peta_misi | 1080x897 · clay_stikerku 1080x672 |
| st_* | old width x3, old height x3 (about 700 on the long side) |
| ill_home_hero | keep 1152x864 · ill_login_world 1920x1440 |
| ill_map_bg | 2400x1350 · ill_scene_* 1920x1080 |
| story_scene_* | 1600x900 |
| *_bg_land, *_bg_port, lyg_bg_* | 1920x1200 / 1200x1920 |
| *_wood | 2048x1024 · batik_cloth_* 1920x1200 · batik_tile_* 512x512 |
| *_tile (menu pictures) | 768x768 |
| balls, seeds, marbles, pieces, gaco, pinwheel, ring | 384x384 (bkl_seed 320 -> also 384x384) |
| egk_flower | 384x384 · egk_house, egk_sandal, lyg_spool 512x512 · lyg_cloud_soft 768x384 |
Website copies in website/src/img: 448x448.
SHARPNESS
- Render at the final size or larger and shrink with a high-quality filter (Lanczos), never enlarge a render.
- Real texture detail must survive: enough samples (64 at the final size, 96 if grain or denoiser smear shows). The denoiser must not turn wood, linen, clay into plastic. If a texture is blurry because the texture image itself is too small for the new size, take the 2k version or lower its scale so the grain is crisp.
- No depth-of-field blur. A last light unsharp (radius ~0.8 px, 40-60%) is allowed, without halos on the alpha edge.
- WebP: method 6, quality 88-90 for objects with alpha (alpha_quality 100), 84-88 for big opaque pictures. No visible blocks or banding: look at a 100% crop of the finished .webp, not the PNG.
- Size guide: sprites up to 25 KB, stickers/subject pictures up to 90 KB, tiles up to 120 KB, backgrounds up to 220 KB, big scenes up to 350 KB.
CHECK: view a 100% crop (about 600x600) of each finished .webp with the Read tool.

TEXTURES: set the environment variable TEXRES=2k for finals: kit.tex() then uses the 2k Poly Haven files (drafts stay 1k).
