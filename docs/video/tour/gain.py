# brighten a finished pop-out in linear light: gain.py <id> <gain> [r g b tint]  (film.py calls it for pops with "gain")
import sys, glob, os; import numpy as np; from PIL import Image
def gain(i, k, tint=(1, 1, 1)):
    for f in glob.glob(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out', f'pop_{i}*.png')):
        n = os.path.basename(f)[4 + len(i):-4]
        if n and not n[1:].isdigit(): continue
        a = np.asarray(Image.open(f).convert('RGBA')).astype(np.float32) / 255; c = a[..., :3] ** 2.2 * k * np.array(tint); m = c.max(2, keepdims=True); c = c * np.where(m > .75, (.75 + .25 * (1 - np.exp(-(m - .75) / .25))) / np.maximum(m, 1e-6), 1)
        Image.fromarray((np.dstack([c ** (1 / 2.2), a[..., 3:]]).clip(0, 1) * 255 + .5).astype(np.uint8)).save(f)
if __name__ == '__main__': gain(sys.argv[1], float(sys.argv[2]), tuple(map(float, sys.argv[3:6])) or (1, 1, 1))
