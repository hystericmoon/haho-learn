"""The app's three logos from one glass picture: python3 pack.py logo.png <drawable-nodpi>
Run icon.py afterwards only if Haho himself changed: it keeps the letters made here."""
import sys
from PIL import Image

logo, out = sys.argv[1:]
im = Image.open(logo).convert('RGBA')
# glass2d.py leaves 16 units around letters that are 437 units wide, so this is the letters without their shadow
unit = im.width / 469
edge = round(16 * unit)


def letters(width):
    """The picture scaled so that the letters alone are this wide, and where they start in it."""
    k = width / (im.width - 2 * edge)
    return im.resize((round(im.width * k), round(im.height * k)), Image.LANCZOS), round(edge * k)


bar = im.crop(im.getbbox())
bar.resize((352, round(352 * bar.height / bar.width)), Image.LANCZOS).save(f'{out}/logo_haho_glass.webp', quality=88, method=6)

# (file, letters left, top, width, everything left of this stays)
for name, x, y, w, keep in (('logo_haho_name', 14, 4, 572, 0), ('logo_haho_boy', 302, 33, 592, 292)):
    old = Image.open(f'{out}/{name}.webp').convert('RGBA')
    new = Image.new('RGBA', old.size)
    pic, e = letters(w)
    new.alpha_composite(pic, (max(0, x - e), max(0, y - e)), (max(0, e - x), max(0, e - y)))
    new.paste((0, 0, 0, 0), (0, 0, keep, old.height))
    new.alpha_composite(old.crop((0, 0, keep, old.height)) if keep else Image.new('RGBA', (1, 1)))
    new.save(f'{out}/{name}.webp', quality=88, method=6)
