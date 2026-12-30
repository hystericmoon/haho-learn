"""Turns the Blender renders into the app's pictures: python3 pack.py wide.png tall.png logo.png <drawable-nodpi>"""
import sys
import numpy as np
from PIL import Image

RIMS = {'wide': (152, 536, 268, 48), 'tall': (62, 640, 192, 36)}  # same numbers as in HahoKidShip.kt

def pack(kind, src, out):
    im = Image.open(src).convert('RGB')
    im.save(f'{out}/sea_ship_{kind}.webp', quality=82, method=6)
    x, y, w, h = (v * 2 for v in RIMS[kind])
    box = (x, y, x + w, y + h)
    hidden = np.asarray(Image.open(src.replace('.png', '_mask.png')).convert('L').crop(box))
    rim = im.crop(box).convert('RGBA')
    rim.putalpha(Image.fromarray(255 - hidden))
    rim.save(f'{out}/sea_ship_{kind}_rim.webp', quality=88, method=6)

wide, tall, logo, out = sys.argv[1:]
pack('wide', wide, out)
pack('tall', tall, out)
im = Image.open(logo).convert('RGBA')
im = im.crop(im.getbbox())
im.resize((352, round(352 * im.height / im.width)), Image.LANCZOS).save(f'{out}/logo_haho_glass.webp', quality=92, method=6)
