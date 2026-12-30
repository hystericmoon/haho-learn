"""The left bar logo: python3 pack.py logo.png <drawable-nodpi>"""
import sys
from PIL import Image

logo, out = sys.argv[1:]
im = Image.open(logo).convert('RGBA')
im = im.crop(im.getbbox())
im.resize((352, round(352 * im.height / im.width)), Image.LANCZOS).save(f'{out}/logo_haho_glass.webp', quality=92, method=6)
