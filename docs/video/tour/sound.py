"""Sound track of the film: app sounds + handmade clay sounds + synthesised sea. No music.
Usage: sound.py <film.json> <out.wav>   ->  48 kHz stereo 16-bit, exactly the film's length."""
import sys, json, math, wave, zlib, subprocess
import numpy as np

SR = 48000
RAW = '/home/user/haho-learn/app/src/main/res/raw/'
TARGET, SEA_LUFS, CEIL = -18.0, -34.0, 10 ** (-2.4 / 20)
db = lambda d: 10 ** (d / 20)
n_of = lambda s: int(round(s * SR))
rng_for = lambda *k: np.random.default_rng(zlib.crc32('|'.join(map(str, k)).encode()))


# ---------- loudness (BS.1770, K-weighting applied in the frequency domain)
def _kir(n=8192, N=32768):
    z = np.exp(-2j * np.pi * np.arange(N // 2 + 1) / N)
    H = ((1.53512485958697 - 2.69169618940638 * z + 1.19839281085285 * z * z) / (1 - 1.69065929318241 * z + .73248077421585 * z * z)
         * (1 - 2 * z + z * z) / (1 - 1.99004745483398 * z + .99007225036621 * z * z))
    return np.fft.rfft(np.fft.irfft(H, N)[:n], N), n, N


KIR = _kir()


def kweight(x):
    """overlap-add convolution with the K filter's impulse response"""
    H, m, N = KIR
    hop = N - m
    n, out = len(x), []
    blocks = -(-n // hop)
    for c in range(x.shape[1]):
        v = np.pad(x[:, c], (0, blocks * hop - n)).reshape(blocks, hop)
        y = np.fft.irfft(np.fft.rfft(v, N) * H, N)
        z = y[:, :hop].copy()
        z[1:, :m] += y[:-1, hop:]
        out.append(z.ravel()[:n])
    return np.stack(out, 1)


def lufs(x):
    p = (kweight(x) ** 2).sum(1)
    cs = np.concatenate([[0.], np.cumsum(p)])
    w, h = n_of(.4), n_of(.1)
    i = np.arange(0, max(1, len(p) - w + 1), h)
    z = (cs[np.minimum(i + w, len(p))] - cs[i]) / w
    l = lambda v: -0.691 + 10 * math.log10(v + 1e-20)
    g = z[z > 10 ** ((-70 + .691) / 10)]
    if not len(g): return -99.
    g = g[g > g.mean() * .1]
    return l(g.mean())


def rms100(x):
    """loudest 100 ms RMS of a sound (mean of the channels' power)"""
    p = x ** 2 if x.ndim == 1 else (x ** 2).mean(1)
    w = n_of(.1)
    cs = np.concatenate([[0.], np.cumsum(np.pad(p, (0, w)))])
    return math.sqrt((cs[w:] - cs[:-w]).max() / w)


# ---------- synth: a port of website/src/kit.js (Web Audio nodes redone in numpy)
def expramp(a, b, n):
    return a * (b / a) ** np.linspace(0, 1, n)


def biquad(x, kind, f, q):
    """RBJ filter as in Web Audio; f may vary per sample"""
    f = np.broadcast_to(f, x.shape)
    y = np.empty_like(x)
    x1 = x2 = y1 = y2 = 0.
    for i, (s, fr) in enumerate(zip(x.tolist(), f.tolist())):
        if i % 32 == 0:
            w = 2 * math.pi * min(fr, SR * .45) / SR
            cw, sw = math.cos(w), math.sin(w)
            al = sw / (2 * (q if kind == 'bandpass' else 10 ** (q / 20)))
            if kind == 'bandpass': b0, b1, b2 = al, 0, -al
            elif kind == 'lowpass': b0 = b2 = (1 - cw) / 2; b1 = 1 - cw
            else: b0 = b2 = (1 + cw) / 2; b1 = -(1 + cw)
            a0 = 1 + al
            b0, b1, b2, a1, a2 = b0 / a0, b1 / a0, b2 / a0, -2 * cw / a0, (1 - al) / a0
        o = b0 * s + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
        x2, x1, y2, y1 = x1, s, y1, o
        y[i] = o
    return y


def noise(n, r):
    """the website's slightly darkened white noise"""
    w = r.uniform(-1, 1, n) * .4
    k = .6 ** np.arange(24)
    return np.convolve(w, k)[:n]


def env(peak, a, length):
    na, n = max(1, n_of(a)), n_of(length)
    return np.concatenate([expramp(1e-4, peak, na), expramp(peak, 1e-4, n - na)])


def add(buf, x, at=0.):
    i = n_of(at)
    if len(buf) < i + len(x): buf = np.pad(buf, (0, i + len(x) - len(buf)))
    buf[i:i + len(x)] += x
    return buf


def synth(name, r, pitch=1.0):
    j = lambda v: v * (.94 + r.random() * .12) * pitch
    buf = np.zeros(1)

    def tone(f0, f1, peak, a, length, at=0.):
        nonlocal buf
        ph = 2 * np.pi * np.cumsum(expramp(f0, f1, n_of(length))) / SR
        buf = add(buf, np.sin(ph) * env(peak, a, length), at)

    def hiss(kind, f0, f1, q, peak, a, length, at=0.):
        nonlocal buf
        n = n_of(length)
        buf = add(buf, biquad(noise(n, r), kind, expramp(f0, f1, n), q) * env(peak, a, length), at)

    if name == 'squish':
        hiss('bandpass', j(950), 190 * pitch, 5, .9, .05, .26); hiss('bandpass', j(420), j(900), 9, .4, .03, .15, .12); tone(j(150), 62 * pitch, .4, .01, .18)
    elif name == 'pop':
        tone(j(300), 880 * pitch, .28, .008, .09); hiss('lowpass', 1300, 400, 1, .25, .004, .06)
    elif name == 'clack':
        tone(j(2350), 2200 * pitch, .16, .001, .05); tone(j(3600), 3400 * pitch, .08, .001, .035); hiss('bandpass', 1700, 900, 3, .5, .001, .035)
    elif name == 'ting':
        f = j(1560)
        for k, g, l in ((1, .12, .9), (2.76, .05, .5), (5.4, .025, .25)): tone(f * k, f * k * .998, g, .002, l)
    elif name == 'thud':
        tone(j(140), 60 * pitch, .35, .003, .13); hiss('lowpass', 700, 200, 1, .3, .003, .09)
    elif name == 'wood':
        tone(j(520), 470 * pitch, .22, .001, .07); hiss('bandpass', 1100, 700, 4, .3, .001, .04)
    elif name == 'splash':
        hiss('bandpass', 500, 1500, 1.2, .35, .06, .5); hiss('highpass', 2500, 4000, 1, .08, .1, .5, .05)
    elif name == 'paper':
        hiss('bandpass', 1800, 3800, .8, .16, .05, .22)
    else:
        raise SystemExit('unknown sfx name: ' + name)
    return buf


# peak level of each sound before the master gain (app files are about .75)
APP = {'tap': .40, 'tab': .20, 'card_flip': .36, 'sticker': .42, 'correct': .46, 'retry': .34, 'star': .46}
CLAY = {'squish': .26, 'pop': .30, 'clack': .30, 'ting': .20, 'thud': .34, 'wood': .26, 'splash': .22, 'paper': .12}


def edges(x, a=.002, b=.006):
    x = x.copy()
    na, nb = min(len(x), n_of(a)), min(len(x), n_of(b))
    x[:na] *= np.linspace(0, 1, na)
    x[len(x) - nb:] *= np.linspace(1, 0, nb)
    return x


def level(x, peak, drive=1.8):
    """peak-normalise with soft saturation: a fuller sound, so the limiter has little to do"""
    x = edges(x) / (np.abs(x).max() + 1e-12)
    return np.tanh(x * drive) * (peak / math.tanh(drive))


def room(x):
    """a few early reflections and a very short tail, so dry synths and files sit in one place"""
    n, k = n_of(.22), n_of(.012)
    out = []
    for c in (0, 1):
        r = np.random.default_rng(100 + c)
        h = r.standard_normal(n) * np.exp(-np.arange(n) / SR / .045)
        h[:k] = 0
        h = np.convolve(h, np.ones(6) / 6)[:n]
        h *= .28 / math.sqrt((h ** 2).sum())
        h[0] = 1
        N = fastlen(len(x) + n)
        out.append(np.fft.irfft(np.fft.rfft(x[:, c], N) * np.fft.rfft(h, N), N)[:len(x) + n - 1])
    return np.stack([edges(o, .0005, .02) for o in out], 1)


_app = {}
def app(name):
    if name not in _app:
        raw = subprocess.run(['ffmpeg', '-v', 'error', '-i', f'{RAW}sfx_{name}.ogg', '-f', 'f32le', '-ac', '1', '-ar', str(SR), '-'],
                             check=True, capture_output=True).stdout
        _app[name] = level(np.frombuffer(raw, '<f4').astype(float), APP[name])
    return _app[name]


def clay(name, r, pitch=1.0):
    return level(synth(name, r, pitch), CLAY[name])


def swish(d, f0, f1, q, r, peak, grain=0.):
    """paper / crayon / air noise lasting d; grain > 0 gives back-and-forth crayon strokes"""
    n = max(n_of(.12), n_of(d))
    t = np.arange(n) / SR
    x = biquad(noise(n, r), 'bandpass', expramp(f0, f1, n), q)
    e = np.sin(np.pi * np.linspace(0, 1, n)) ** (1.4 if not grain else .35)
    if grain:
        k = max(2, int(n / SR * 90) + 2)
        tooth = np.interp(t, np.linspace(0, t[-1], k), r.uniform(.25, 1, k))
        strokes = max(1, round(n / SR * 4.5))
        e *= (1 - grain + grain * np.abs(np.sin(np.pi * strokes * t / (n / SR))) ** .7) * tooth
        x = biquad(x, 'lowpass', 5200, 0)
    x = edges(x * e, .012, .02)
    return x * (peak / (np.abs(x).max() + 1e-12))


def pan(x, p):
    a = (p + 1) * math.pi / 4
    return np.stack([x * math.cos(a), x * math.sin(a)], 1) * math.sqrt(2)


def pan_x(px, width=.35):
    return max(-width, min(width, (px / 1080 * 2 - 1) * width))


# ---------- events
def events(film):
    """list of (global time, stereo sound, is_dusk, is_pop, label)"""
    ev, start, prev = [], 0.0, None
    for sc in film['scenes']:
        sid, ln, dusk = sc['id'], float(sc['len']), sc.get('light') == 'dusk'

        def put(t, x, label, p=0.0, pop=False):
            if dusk:  # calmer: softer, rounder highs
                k = np.exp(-np.arange(12) / 2.0)
                x = np.convolve(x, k / k.sum())[:len(x) + 11]
                x = edges(x, .001, .001) * db(-5)
            ev.append((start + t, room(pan(x, p)), dusk, pop, f'{sid}:{label}'))

        if prev is not None and sc.get('set') != prev:
            r = rng_for('whoosh', sid)
            n = n_of(.5)
            f = np.concatenate([expramp(450, 1500, n // 2), expramp(1500, 600, n - n // 2)])
            w = np.stack([biquad(noise(n, r), 'bandpass', f * m, .8) for m in (1.0, 1.12)], 1)
            w *= (np.sin(np.pi * np.linspace(0, 1, n)) ** 2)[:, None]
            w *= .22 / np.abs(w).max() * (db(-5) if dusk else 1)
            ev.append((start - .25, w, dusk, False, f'{sid}:whoosh'))
        prev = sc.get('set')

        for tp in sc.get('taps', []):
            put(tp['t'], app('tap'), 'tap', pan_x(tp.get('x', 540), .2))
        for i, op in enumerate(sc.get('ui', [])):
            t, r = op.get('t', 0), rng_for('ui', sid, i)
            if 'slide' in op: put(t, app('tab'), 'slide')
            if 'flip' in op: put(t, app('card_flip'), 'flip', pan_x(op['flip']['box'][0] + op['flip']['box'][2] / 2, .25))
            if 'move' in op:
                m = op['move']
                d, box, to = m.get('d', op.get('d', .5)), m.get('box'), m.get('to', op.get('to'))
                put(t, swish(d, 1500, 3200, .8, r, .16), 'glide', pan_x(box[0] + box[2] / 2, .25))
                put(t + d, clay('clack', r, .62) * .5, 'land-clack', pan_x(to[0] + to[2] / 2, .25))
                put(t + d, clay('wood', r) * .8, 'land-wood', pan_x(to[0] + to[2] / 2, .25))
            if 'wipe' in op:
                w = op['wipe']
                put(t, swish(w.get('d', .8), 2300, 2700, .7, r, .32, grain=.75), 'wipe', pan_x(w['box'][0] + w['box'][2] / 2, .25))
            if 'scroll' in op:
                put(t, swish(op['scroll'].get('d', .8), 900, 2100, .7, r, .13), 'scroll')
        for k, pp in enumerate(sc.get('pops', [])):
            r = rng_for('pop', sid, pp['id'], k)
            pitch = 2 ** (((zlib.crc32(str(pp['id']).encode()) % 7) - 3) / 12)
            p = pan_x(pp.get('from', [540])[0])
            near = any(o is not pp and 0 < pp['t'] - o['t'] < .45 for o in sc['pops'][:k])
            soft = r.uniform(.3, .65) if near else 1  # quick rows of pops: uneven, so they don't sound like a beat
            put(pp['t'], clay('squish', r, pitch) * soft, f"squish-{pp['id']}", p, pop=True)
            put(pp['t'] + .08 + (r.uniform(0, .05) if near else 0), clay('pop', r, pitch) * soft, f"pop-{pp['id']}", p, pop=True)
            out = pp.get('out')
            out = ln - .45 if out is None else out
            if out < ln:
                put(out, level(synth('pop', r, pitch * .85)[::-1], .07), f"unpop-{pp['id']}", p, pop=True)
        for k, c in enumerate(sc.get('sfx', [])):
            name, gain, r = c['name'], c.get('gain', 1), rng_for('cue', sid, k, c['name'])
            if dusk and name in ('correct', 'star'): name = 'wood'  # no chimes in the calm scenes
            x = app(name) if name in APP else clay(name, r)
            if name == 'sticker':  # never twice the same, so a row of them is no beat
                q = 2 ** (r.uniform(-2.5, 2.5) / 12)
                x = edges(np.interp(np.arange(0, len(x) - 1, q), np.arange(len(x)), x))
                gain *= r.uniform(.35, .8)
            put(c['t'], x * gain, f'sfx-{name}')
        start += ln
    return ev, start


# ---------- sea
def fastlen(n):
    return min(m for a in range(25) for b in range(16) for c in range(11) if (m := 2 ** a * 3 ** b * 5 ** c) >= n)


def sea(n, seed=7):
    r = np.random.default_rng(seed)
    N = fastlen(n + SR)
    f = np.fft.rfftfreq(N, 1 / SR)
    f[0] = 1

    def band(lo, hi, tilt):
        """noise between lo and hi Hz with soft skirts and a 1/f^tilt slope, unit RMS"""
        H = (f / lo) ** 6 / (1 + (f / lo) ** 6) / (1 + (f / hi) ** 4) * (f / 500) ** -tilt
        x = np.fft.irfft((r.standard_normal(2 * len(f)).view(complex)) * H, N)[:n]
        return x / x.std()

    t = np.arange(n) / SR
    low_c, mid_c = band(60, 380, .6), band(250, 1100, .5)
    out = np.zeros((n, 2))
    env_low, env_mid, env_foam = (np.zeros((n, 2)) for _ in range(3))
    at = -r.uniform(2.0, 3.0)  # a wave is already on its way in at the start
    while at < n / SR:
        size, side = r.uniform(.7, 1.0), r.uniform(-.45, .45)
        rise, fall = r.uniform(2.2, 3.2), r.uniform(1.7, 2.4)
        crest = at + rise
        i0, i1 = max(0, n_of(at)), min(n, n_of(crest + fall * 4))
        if i1 > i0:
            u = t[i0:i1] - crest
            for c in (0, 1):
                g = size * (1 + (side if c else -side) * .6)
                up = np.clip(1 + u / rise, 0, 1)
                body = np.where(u < 0, up * up * (3 - 2 * up), np.exp(-(np.maximum(u, 0) / fall) ** 1.3 * 1.2))
                env_low[i0:i1, c] += g * body
                v = u - .35 - .12 * c * np.sign(side)  # the break, a little after the swell
                env_mid[i0:i1, c] += g * np.where(v < 0, np.exp(-(v / .7) ** 2), np.exp(-v / (fall * .75)))
                w = u - 1.3 - .2 * c * np.sign(side)  # foam running up the sand
                env_foam[i0:i1, c] += g * np.exp(-(w / np.where(w < 0, .6, 1.5)) ** 2)
        at += r.uniform(6.0, 8.0)
    for c in (0, 1):
        low = .7 * low_c + .7 * band(60, 380, .6)
        mid = .55 * mid_c + .83 * band(250, 1100, .5)
        foam = band(1200, 3600, .5)
        ripple = 1 + .25 * np.interp(t, np.arange(0, n / SR + 1, .09), r.uniform(-1, 1, len(np.arange(0, n / SR + 1, .09))))
        out[:, c] = low * (.35 + .75 * env_low[:, c]) + mid * (.07 + .42 * env_mid[:, c]) + foam * ripple * (.006 + .085 * env_foam[:, c])
    return out * db(SEA_LUFS - lufs(out))


# ---------- mix
def duck_curve(fx):
    """gain for the sea: down up to 4 dB while effects play"""
    hop = n_of(.01)
    a = np.abs(fx).max(1)
    a = np.pad(a, (0, -len(a) % hop)).reshape(-1, hop).max(1)
    a = np.minimum(1, a / .12)
    a = np.array([a[i:i + 4].max() for i in range(len(a))])  # 40 ms look-ahead
    y, s = np.empty_like(a), 0.
    for i, v in enumerate(a):
        s += (v - s) * (.25 if v > s else .025)
        y[i] = s
    return db(-4 * np.interp(np.arange(len(fx)), np.arange(len(y)) * hop + hop / 2, y))


def limiter(x, ceil, half=n_of(.02)):
    """look-ahead peak limiter: sliding minimum of the needed gain, then smoothed"""
    g = np.minimum(1, ceil / (np.abs(x).max(1) + 1e-12))
    m = np.pad(g, (half, half), constant_values=1)
    width, have = 2 * half + 1, 1
    while have < width:
        s = min(have, width - have)
        m = np.minimum(m[:-s], m[s:])
        have += s
    m = m[:len(g)]
    cs = np.concatenate([[0.], np.cumsum(np.pad(m, (half, half), mode='edge'))])
    sm = (cs[width:] - cs[:-width]) / width
    return x * sm[:, None], float(sm.min())


def mix(film):
    ev, length = events(film)
    n = n_of(length)
    bed = sea(n)
    sea_rms = math.sqrt((bed ** 2).mean())
    fade = np.ones(n)
    a, b = min(n, n_of(.4)), min(n, n_of(1.2))
    fade[:a] *= .5 - .5 * np.cos(np.pi * np.arange(a) / a)
    fade[n - b:] *= .5 + .5 * np.cos(np.pi * (np.arange(b) + 1) / b)

    def render(master):
        fx = np.zeros((n, 2))
        for t, x, dusk, pop, _ in ev:
            x = x * master
            if dusk and pop:  # a pop (squish + pop overlap, so 3 dB each less) never over sea + 10 dB
                x = x * min(1, sea_rms * db(7) / (rms100(x) + 1e-12))
            i = n_of(t)
            j0, j1 = max(0, -i), min(len(x), n - i)
            if j1 > j0: fx[i + j0:i + j1] += x[j0:j1]
        y = (fx + bed * duck_curve(fx)[:, None]) * fade[:, None]
        return limiter(y, CEIL)

    master = 1.0
    for _ in range(6):
        y, gmin = render(master)
        err = TARGET - lufs(y)
        if abs(err) < .1 or not ev: break
        master = min(master * db(err), 6.0)
    print(f'{len(ev)} sounds, {length:.3f} s, effects gain {20 * math.log10(master):+.1f} dB, '
          f'limiter max {-20 * math.log10(gmin):.1f} dB, loudness {lufs(y):.1f} LUFS', file=sys.stderr)
    return y


def main(src, dst):
    y = mix(json.load(open(src)))
    pcm = np.clip(np.round(y * 32767), -32768, 32767).astype('<i2')
    with wave.open(dst, 'wb') as w:
        w.setnchannels(2); w.setsampwidth(2); w.setframerate(SR); w.writeframes(pcm.tobytes())


if __name__ == '__main__':
    if len(sys.argv) != 3: raise SystemExit(__doc__)
    main(*sys.argv[1:])
