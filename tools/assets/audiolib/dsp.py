"""Synthesis toolkit: modal bodies, filtered noise, granular scatter, vocal tract, seamless loops. Mono float64, 44.1 kHz."""
import numpy as np
from scipy.signal import butter, sosfilt, lfilter, fftconvolve

FS = 44100
def N(sec): return max(1, int(round(sec * FS)))
def T(n): return np.arange(n) / FS
def buf(sec): return np.zeros(N(sec))

# ---- filters ----
def _sos(kind, f, order):
    f = np.clip(np.asarray(f, float), 12, FS * .49)
    return butter(order, f, kind, fs=FS, output='sos')
def lp(x, f, o=2): return sosfilt(_sos('low', f, o), x)
def hp(x, f, o=2): return sosfilt(_sos('high', f, o), x)
def bp(x, a, b, o=2): return sosfilt(_sos('band', [a, max(b, a * 1.05)], o), x)
def reso(x, f, q):
    """Two-pole resonator, unity peak."""
    f = min(f, FS * .47); r = np.exp(-np.pi * f / q / FS); w = 2 * np.pi * f / FS
    return lfilter([(1 - r * r) * .5, 0, -(1 - r * r) * .5], [1, -2 * r * np.cos(w), r * r], x)
def sweep_lp(x, f0, f1, curve=1.0):
    """Low-pass whose corner glides, by crossfading blocks."""
    n = len(x); out = np.zeros(n); h = 1024; win = np.hanning(2 * h + 1)[:-1]
    for i in range(-h, n, h):
        a, b = max(0, i), min(n, i + 2 * h)
        if b <= a: continue
        k = np.clip((i + h) / n, 0, 1) ** curve; f = f0 * (f1 / f0) ** k
        pre = max(0, a - 400)
        out[a:b] += lp(x[pre:b], f)[a - pre:] * win[a - i:b - i]
    return out

# ---- envelopes ----
def decay(n, t60, atk=.0008):
    e = np.exp(-6.9 * T(n) / t60); a = min(n, N(atk)); e[:a] *= np.linspace(0, 1, a, endpoint=False) ** .7
    return e
def hump(n, peak=.4, sharp=2.0):
    x = np.linspace(0, 1, n); y = np.where(x < peak, x / max(peak, 1e-6), (1 - x) / max(1 - peak, 1e-6))
    return np.sin(np.clip(y, 0, 1) * np.pi / 2) ** sharp
def adsr(n, a, r):
    e = np.ones(n); A, R = min(n, N(a)), min(n, N(r))
    e[:A] *= np.sin(np.linspace(0, np.pi / 2, A)) ** 2; e[n - R:] *= np.cos(np.linspace(0, np.pi / 2, R)) ** 2
    return e
def wander(r, n, rate, lo=0.0, hi=1.0):
    """Smooth random curve."""
    k = max(4, int(n / FS * rate) + 4); p = r.uniform(lo, hi, k); x = np.linspace(0, k - 3.001, n)
    i = x.astype(int); f = x - i; f = f * f * (3 - 2 * f)
    return p[i] * (1 - f) + p[i + 1] * f

# ---- sources ----
def white(r, n): return r.standard_normal(n)
def pink(r, n):
    return lfilter([0.049922035, -0.095993537, 0.050612699, -0.004408786], [1, -2.494956002, 2.017265875, -0.522189400], r.standard_normal(n)) * 5
def sine(f, n, ph=0.0):
    f = np.broadcast_to(f, n); return np.sin(2 * np.pi * np.cumsum(f) / FS + ph)
def saw(f, n, tilt=1.0, partials=40):
    f = np.broadcast_to(np.asarray(f, float), n); ph = 2 * np.pi * np.cumsum(f) / FS; y = np.zeros(n); fm = f.max()
    for k in range(1, partials + 1):
        if k * fm > FS * .45: break
        y += np.sin(k * ph) / k ** tilt
    return y

# ---- mixing ----
def put(out, x, at, g=1.0):
    i = N(at) if at > 0 else 0
    if i >= len(out): return out
    m = min(len(x), len(out) - i); out[i:i + m] += x[:m] * g
    return out
def drive(x, k): return np.tanh(x * k) / np.tanh(k)
def unit(x):
    p = np.max(np.abs(x)); return x / p if p > 1e-9 else x
def space(r, x, sec=.12, wet=.15, tone=5000):
    """A few early reflections and a short diffuse tail, so close sounds are not glued to the ear."""
    h = lp(r.standard_normal(N(sec)) * np.exp(-6.9 * T(N(sec)) / sec), tone); h[:N(.004)] = 0
    for _ in range(5): h[r.integers(N(.004), N(min(sec, .03)))] += r.uniform(-6, 6)
    h /= np.sqrt(np.sum(h * h)) + 1e-9
    y = np.concatenate([x, np.zeros(N(sec))]); w = fftconvolve(x, h)[:len(y)]; w = np.pad(w, (0, len(y) - len(w)))
    return y + w * wet

# ---- struck bodies ----
BAR = [1, 2.756, 5.404, 8.933, 13.34, 18.64]
PLATE = [1, 1.47, 2.09, 2.56, 3.18, 3.75, 4.41, 5.2, 6.1, 7.05, 8.3, 9.6]
SHELL = [1, 1.18, 1.62, 1.95, 2.41, 2.83, 3.36, 3.9, 4.7, 5.6, 6.6, 7.7, 9.1]
CUP = [1, 2.32, 4.25, 6.63, 9.38, 12.2]
BLOCK = [1, 1.57, 2.43, 3.11, 4.2, 5.3]
BOX = [1, 1.33, 1.71, 2.2, 2.9]
# body, ring time at the fundamental, damping growth with frequency, contact hardness (Hz), grit
MAT = {
    'steel': (BAR, .95, .35, 9000, .25), 'iron': (PLATE, .6, .5, 6000, .35), 'sheet': (SHELL, .42, .5, 7000, .5),
    'can': (SHELL, .09, .5, 8000, .7), 'pan': (PLATE, 1.7, .45, 7000, .3), 'glass': (CUP, .4, .4, 11000, .3), 'ceramic': (CUP, .09, .6, 8000, .45),
    'wood': (BLOCK, .07, .8, 3500, .5), 'plastic': (BLOCK, .045, .7, 5000, .55), 'rubber': (BOX, .05, 1.3, 1200, .35), 'card': (BOX, .05, 1.1, 1500, .8),
    'stone': (BLOCK, .035, .7, 5500, .8), 'bone': (BLOCK, .05, .55, 6500, .4), 'chitin': (BLOCK, .06, .9, 3200, .7), 'laminate': (CUP, .06, .8, 5000, .5),
}
def strike(r, mat, f0, sec=.5, force=1.0, spread=.03, ring=1.0, hard=1.0):
    """One hit on a body: modes excited through a finite contact, plus the contact noise itself."""
    ratios, t, growth, contact, grit = MAT[mat]; n = N(sec); y = np.zeros(n); tt = T(n); pos = r.uniform(.15, .45); cut = contact * hard * (.6 + .4 * force)
    for k, q in enumerate(ratios):
        f = f0 * q * (1 + r.normal(0, spread))
        if f > FS * .45: continue
        a = abs(np.sin(np.pi * (k + 1) * pos)) * r.uniform(.6, 1.2) / (1 + (f / cut) ** 2) / (1 + .12 * k)
        d = t * ring / (q ** growth) * r.uniform(.8, 1.2)
        y += a * np.sin(2 * np.pi * f * tt + r.uniform(0, 6.28)) * np.exp(-6.9 * tt / max(d, .004) / 1.0)
        if mat in ('steel', 'pan', 'glass', 'sheet'):   # split modes beat, as real rims do
            y += a * .5 * np.sin(2 * np.pi * f * (1 + r.uniform(.001, .006)) * tt) * np.exp(-6.9 * tt / max(d, .004))
    c = white(r, n) * decay(n, r.uniform(.006, .014), .0003); c = lp(c, cut)
    a = min(n, N(.0006)); y[:a] *= np.linspace(0, 1, a)
    return unit(y) * .8 + c * grit * .9
def thud(r, f=80, sec=.25, drop=1.8, t60=.18, body=.5):
    """Mass meeting mass: a falling low tone and a damp noise body."""
    n = N(sec); fr = f * (1 + (drop - 1) * np.exp(-T(n) * 45)); y = sine(fr, n) * decay(n, t60, .002)
    return y + lp(white(r, n), f * 6) * decay(n, t60 * .55, .001) * body * 2.2
def bounces(r, hit, sec, first=.12, ratio=.62, count=4, loss=.45):
    out = buf(sec); t = 0.0; g = 1.0; gap = first
    for _ in range(count):
        put(out, hit(g), t, g); t += gap * r.uniform(.85, 1.15); gap *= ratio; g *= loss * r.uniform(.8, 1.2)
        if t > sec - .02: break
    return out
def scatter(r, grain, sec, count, bias=1.0, lo=.15, start=0.0):
    out = buf(sec)
    for _ in range(count): put(out, grain(), start + (sec - start) * r.uniform(0, 1) ** bias, r.uniform(lo, 1))
    return out

# ---- soft and moving things ----
def cloth(r, sec=.25, bright=4000, strokes=2):
    n = N(sec); y = np.zeros(n)
    for _ in range(strokes):
        m = int(n * r.uniform(.35, .8)); i = r.integers(0, max(1, n - m)); g = bp(white(r, m), 500, bright, 1) * (.4 + .6 * wander(r, m, 60)) * hump(m, r.uniform(.2, .5), 1.5)
        y[i:i + m] += g
    return y * .5
def whoosh(r, sec, lo, hi, peak=.55, body=.0):
    n = N(sec); e = hump(n, peak, 2.2); y = np.zeros(n); x = white(r, n)
    k = 5
    for j in range(k):   # swept band, brightest when fastest
        f = lo * (hi / lo) ** (j / (k - 1)); w = np.exp(-((np.clip(e, 0, 1) * (k - 1) - j) / 1.1) ** 2); y += bp(x, f * .75, f * 1.45, 1) * w
    y *= e
    return y + (sine(60 + 50 * e, n) * e * body if body else 0)
def hiss(r, sec, lo=2500, hi=11000, a=.03, rel=.12, flutter=.25):
    n = N(sec); return bp(white(r, n), lo, hi, 1) * adsr(n, a, rel) * (1 - flutter + flutter * wander(r, n, 35))
def crackle(r, sec, rate=90, lo=1500, hi=9000):
    n = N(sec); y = np.zeros(n); m = r.poisson(rate * sec); y[r.integers(0, n, m)] = r.normal(0, 1, m) * r.uniform(.2, 1, m); return bp(y, lo, hi, 1) * 6
def arc(r, sec):
    n = N(sec); hum = np.sign(sine(100, n)) * .5 + .5; y = bp(white(r, n), 1800, 9000, 1) * (hum * .8 + .2) * (wander(r, n, 70) > .38); return y + crackle(r, sec, 260) * .7 + saw(100, n, .6, 30) * .06
def bubble(r, f, sec=.06):
    n = N(sec); return sine(f * (1 + .9 * T(n) / sec), n) * decay(n, sec * .9, .003)

# ---- breath and voice ----
def tract(x, forms):
    y = np.zeros(len(x))
    for f, q, g in forms: y += reso(x, f, q) * g
    return y
def vocal(r, sec, f0, f1, forms, rough=.02, breath=.25, tilt=1.4, a=.02, rel=.1, sub=0.0):
    n = N(sec); f = np.linspace(f0, f1, n) * (1 + (wander(r, n, 45, -1, 1)) * rough + np.sin(2 * np.pi * 5.5 * T(n)) * .008)
    g = saw(f, n, tilt, 45)
    if sub: g = g * (1 - sub + sub * np.sign(sine(f / 2, n)) * .9)
    x = g * (1 - breath) + white(r, n) * breath * .8
    return tract(x, forms) * adsr(n, a, rel)
def breath(r, sec, forms, peak=.35, dark=5200):
    n = N(sec); return lp(tract(white(r, n), forms) + bp(white(r, n), 600, 3000, 1) * .15, dark) * hump(n, peak, 1.6) * (.8 + .2 * wander(r, n, 14))

# ---- seamless loops: everything is periodic in the loop length ----
def loopnoise(r, n, shape):
    f = np.fft.rfftfreq(n, 1 / FS); m = shape(np.maximum(f, 1)); m[0] = 0
    y = np.fft.irfft(m * np.exp(1j * r.uniform(0, 2 * np.pi, len(f))) * r.rayleigh(1, len(f)), n); return y / (np.std(y) + 1e-12)
def band(lo, hi, s=2): return lambda f: 1 / np.sqrt(1 + (lo / f) ** (2 * s)) / np.sqrt(1 + (f / hi) ** (2 * s))
def pinkband(lo, hi, s=2): b = band(lo, hi, s); return lambda f: b(f) / np.sqrt(f)
def looptone(n, f, ph=0.0): c = max(1, round(f * n / FS)); return np.sin(2 * np.pi * c * np.arange(n) / n + ph)
def loopmod(r, n, rate, lo=0.0, hi=1.0):
    k = max(2, round(rate * n / FS)); y = np.zeros(n)
    for j in range(1, k + 1): y += np.sin(2 * np.pi * j * np.arange(n) / n + r.uniform(0, 6.28)) * r.uniform(.3, 1) / np.sqrt(j)
    y = (y - y.min()) / (np.ptp(y) + 1e-9); return lo + (hi - lo) * y
def wrap(out, x, at, g=1.0):
    n = len(out); i = N(at) % n if at > 0 else 0; idx = (i + np.arange(len(x))) % n; np.add.at(out, idx, x * g); return out

# ---- finishing ----
def loud(x):
    """Loudest 60 ms, weighted roughly like an ear. dB."""
    y = hp(x, 90, 1); y = y + .6 * hp(y, 1800, 1); w = N(.06)
    if len(y) < w: y = np.pad(y, (0, w - len(y)))
    p = np.convolve(y * y, np.ones(w) / w, 'valid')[::64]; return 10 * np.log10(p.max() + 1e-12)
def finish(x, db, loop=False, peak=.84, trim=True):
    x = np.nan_to_num(np.asarray(x, float)); x = x - x.mean(0)
    if x.ndim == 2:   # stereo, never trimmed: loops and long stings
        g = 10 ** ((db - loud(x.mean(1))) / 20); x = x * g; m = np.max(np.abs(x)); return x * min(1, peak / m) if m else x
    if not loop and trim:
        x = np.concatenate([x, np.zeros(N(.01))]); x = hp(x, 24, 1); m = np.max(np.abs(x)) + 1e-12
        on = np.nonzero(np.abs(x) > m * .0018)[0]; x = x[max(0, on[0] - N(.001)):min(len(x), on[-1] + N(.012))]
        a = min(len(x), N(.0008)); x[:a] *= np.linspace(0, 1, a); b = min(len(x), max(N(.012), int(len(x) * .1))); x[-b:] *= np.cos(np.linspace(0, np.pi / 2, b)) ** 2
    x = x * 10 ** ((db - loud(x)) / 20); m = np.max(np.abs(x))
    if m > peak:   # round transients instead of turning the whole sound down
        k = peak * .6; s = np.abs(x) > k; x[s] = np.sign(x[s]) * (k + (peak - k) * np.tanh((np.abs(x[s]) - k) / (peak - k)))
    return x
