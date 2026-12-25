# Film spec (vertical 1080x1920, 60 fps, ~2 min)
Working folder F = /tmp/claude-0/s/421364676933/scratchpad/film . World: 1 unit = 1 cm, **z up, camera looks along +y** (Blender coordinates; use them unchanged in three.js: set camera.matrixAutoUpdate=false and copy matrices; Blender cameras also look along their local -Z with +Y up). Matrices in JSON are row-major lists of 4 rows.

## Rendered by Blender (F/out), appear over time, not all exist yet
- Plate per scene end: `<scene>.a.png`, `<scene>.b.png` 1080x1920 RGBA (straight alpha, sRGB): phone with BLACK screen (only reflections), toys, near sand; transparent where sky/sea shows. `<scene>.a.bin`: float32 little-endian, 162 wide x 288 high, row 0 = top, planar depth (distance along the camera axis) sampled at pixel positions i/(w-1), j/(h-1) of the frame. `<scene>.a.json`: {cam: 4x4 camera-to-world, fov: vertical degrees, phone: 4x4 phone-to-world or null}.
- Background per light: `back_day|back_day2|back_dusk.png` 1296x1728 opaque + `.bin` (162x216, sky = 3000) + `.json`. Sea loop: `sea_day/000.png..071.png`, `sea_dusk/…` 12 fps: the horizontal band of the background between border_min_y .36 and border_max_y .56 measured from the BOTTOM of the picture, full width. Loop = 60 frames: frames 60..71 cross-fade over 0..11. Interpolate neighbouring frames linearly. day2 uses sea_day, with the band's top edge feathered into its own sky.
- Pop-outs: `pop_<id>.png` (RGBA) + `pop_<id>.json` {center:[x,y,z], right:[x,y,z], up:[x,y,z], w, h} = a flat picture standing in the world (w,h in cm along unit vectors right/up, centred on center). Turning objects: `pop_<id>_00.png …` with "frames": n in the JSON.
- App screens: 1080x2340 PNG in F/ui411/<name>.png (fallback F/ui/<name>.png while missing).
Phone-local coordinates: screen centre (0, -.46, 0), width SW=7.1 along +x, height SH=7.1*2340/1080 along +z, front faces -y, corner radius .84. Pixel (px,py) -> local ((px/1080-.5)*SW, -.46-lift, (.5-py/2340)*SH).

## How a frame is built (projection of paintings onto their own depth)
1. Camera(t): in a scene, eased move from pose a to pose b (matrix: interpolate position + quaternion). Same set next: travel from b to next a during the last .35 s of this scene and first .35 s of the next, smooth ease in-out. Different set next: straight cross-dissolve of .4 s centred on the cut.
2. Each picture (back, plates) is a grid mesh (one vertex per depth sample) put at its true 3D position from its own camera + depth, textured with the picture, seen from Camera(t). Draw back first, then plates over it. Mix the two nearest plates by weight (premultiplied; draw order/blending must not make the sand see-through: render plate A and plate B to targets, then mix). No tone mapping, no colour management: all sRGB values pass through untouched. Textures: premultiplied, mipmaps + anisotropy.
3. App screen: an offscreen 1080x2340 2D canvas painted by the ui operations below, on a rounded-corner plane at the phone's real pose, blended ADDITIVELY over the plate (so real reflections stay), antialiased edge. Must look pixel-sharp.
4. Pop-outs in world space over that; then the caption.
Phone bbox drift: phone matrix is the same for all scenes of a set.

## film.resolved.json (written by me; F/film.sample.json has the same shape now)
{"scenes":[{"id","set","light":"day|day2|dusk","len":sec,"cap":"text","ui":[op…],"taps":[{"t","x","y"}],"pops":[pop…],"sfx":[{"t","name","gain"}]}]}  — all t in seconds from the start of the scene; x,y,boxes in screen px; box = [x,y,w,h].
ui ops (sorted by t; the first is the starting image `{"t":0,"img"}`):
- {"t","img"} cut; + "fade":s cross-fade; + "slide":s new screen slides in from the right over the old one (app navigation), ease-out
- + "wipe":{"box","dir":"x"|"y","d"} reveal the new image only inside box, progressively along dir (ease in-out), rest of the picture unchanged; after d the whole new image is shown if "full":true
- + "flip":{"box","d"} the box turns like a card round its vertical middle (old image's box shrinks to 0 width, then the new one grows), slight lift/scale 1.04 in the middle, soft shadow
- + "move":{"box","to":[x,y,w,h],"d"} the tile at box (pixels of the old image) glides in an arc to `to` with scale 1.12 mid-way and a soft shadow, then the new image is shown (fade .15)
- + "scroll":{"dy","d","top","bottom"} content between y=top and y=bottom moves up by dy px while the new image (already scrolled by dy) comes in; header/footer fixed
- {"t","press":box} the box shrinks to .96 and springs back over .3 s
taps: a translucent white fingertip disc (72 px radius, soft shadow) that lands at t-.25, dips at t, leaves by t+.3, with a ripple ring. Not a hand.
pops: {"id","t","from":[px,py],"out":t2?,"float":amp?,"path":[[t,dx,dy,dz,scale,roll]…]?,"spin":framesPerSecond?,"k":scale?}
- springs from the screen point `from` (scale 0) to its own center: s(u)=1-exp(-6u)cos(11u) for scale, ease-out-back along a slightly arced path for position; then floats (sin, about .12 cm and 1.5 deg, phase per id)
- `path` overrides: keyframes relative to center (cm along right/up/towards camera), smooth Catmull-Rom
- at `out` (default len-.45) it shrinks/lifts away in .3 s. Soft dark contact shadow on the screen plane under it (opacity .22, blurred, only within the phone's screen).
Caption: cream pill #fffaf0, navy #2a2850 text, Sour Gummy Bold (F/font/sour_gummy_bold.ttf) 72 px at 1080 wide, line-height 1.2, padding 12/56/28, max width 940 px, balanced lines, centred, top 150 px; springs in at .15 s, scales out in the last .25 s. Soft shadow. "dusk" scenes: gentle fade instead of spring, everything slower.
Scene "end": no phone, no screen; pops still work.
