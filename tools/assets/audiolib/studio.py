"""Studio layer on top of dsp.py: friction, strings, spaces, time and pitch tools, dynamics and mastering.
Everything is made from code; nothing is sampled. Non-loop tools return arrays that may be longer than the input (tails)."""
import numpy as np
from scipy.signal import fftconvolve, resample_poly, butter, sosfilt, sosfiltfilt, lfilter
from dsp import *

# ---- layering ----
def fit(x, sec): n = N(sec); return x[:n] if len(x) >= n else np.pad(x, (0, n - len(x)))
def layer(sec, *parts):
    """layer(1.2, (sound, at_seconds, gain), ...) on one canvas."""
    y = buf(sec)
    for x, at, g in parts: put(y, x, at, g)
    return y
def fade(x, a=.005, b=.05): return x * adsr(len(x), a, b)
def curve(n, *pts):
    """Break-point curve, points as (0..1 position, value)."""
    p, v = zip(*pts); return np.interp(np.linspace(0, 1, n), p, v)

# ---- friction: metal under load, claws, hinges, tendons ----
def stickslip(r, sec, rate, jitter=.25, soft=6000):
    """Irregular slip pulses. rate is a number or a curve in Hz: 4-30 Hz creaks, 40-200 Hz groans, 300+ Hz squeals."""
    n = N(sec); f = np.broadcast_to(np.asarray(rate, float), n) * (1 + jitter * wander(r, n, 18, -1, 1)); ph = np.cumsum(np.maximum(f, .1)) / FS
    i = np.nonzero(np.diff(np.floor(ph)) > 0)[0]; y = np.zeros(n); y[i] = r.uniform(.35, 1, len(i)) * np.where(r.random(len(i)) < .12, 1.8, 1); return lp(y, soft, 1)
def modes(x, f0, mat='iron', q=60, spread=.04, r=None, count=9, glide=0.0):
    """Rings any excitation through a body's modes. High q sings, low q knocks."""
    y = np.zeros(len(x)); rat = MAT[mat][0][:count]
    for k, m in enumerate(rat):
        f = f0 * m * (1 + (r.normal(0, spread) if r is not None else 0))
        if f < FS * .45: y += reso(x, f, q * (1 + .15 * k)) / (1 + .25 * k)
    return y
def groan(r, sec, f0=70, rate=(28, 60), mat='iron', q=35, body=.6, jitter=.3):
    """Stressed hull: slip pulses rising and falling through a big body, with a sub that follows."""
    n = N(sec); e = hump(n, r.uniform(.35, .65), 1.3); f = rate[0] + (rate[1] - rate[0]) * wander(r, n, 1.6 / max(sec, .5) * 2); x = stickslip(r, sec, f, jitter, 2500) * e
    y = unit(modes(x, f0, mat, q, r=r)) + unit(lp(x, 240)) * .4; return unit(y) + sine(f0 * .5 * (1 + .12 * wander(r, n, 3, -1, 1)), n) * e * body
def bowed(r, sec, f, bow=.5, bright=3500, vib=.004):
    """Bowed wire or string cluster voice: unstable saw with scratch, for dissonant beds and stings."""
    n = N(sec); g = np.broadcast_to(np.asarray(f, float), n) * (1 + vib * np.sin(2 * np.pi * 5.1 * T(n) + r.uniform(0, 6)) + .006 * wander(r, n, 7, -1, 1))
    x = saw(g, n, 1.1, 40) + bp(white(r, n), 900, 6000, 1) * bow * (.3 + .7 * wander(r, n, 22)); return lp(tract(x, [(320, 3, 1), (780, 4, .7), (1650, 5, .5), (2900, 6, .35)]) + x * .15, bright)
def pluck(r, f, sec, damp=.35, bright=.5):
    """Struck wire (waveguide). damp 0 long .. 1 short."""
    n = N(sec); p = max(2, int(FS / f)); b = r.uniform(-1, 1, p); b = lp(b, FS * .45 * bright + 200, 1); x = np.zeros(n); x[:min(p, n)] = b[:n]; g = .9995 - damp * .03
    a = np.zeros(p + 2); a[0] = 1; a[p] = -g * .5; a[p + 1] = -g * .5; return lfilter([1], a, x)

# ---- time, pitch, texture ----
def speed(x, k):
    """Tape speed: k a number or a curve; below 1 is lower and longer."""
    if np.isscalar(k): t = np.arange(0, len(x) - 1, k)
    else: s = np.interp(np.linspace(0, 1, len(x) * 4), np.linspace(0, 1, len(k)), k); t = np.cumsum(s); t = t[t < len(x) - 1]
    return np.interp(t, np.arange(len(x)), x)
def grains(r, x, sec, size=.08, density=30, spread=1.0, pitch=(1, 1), at=None):
    """Granular cloud of x stretched to sec. at: optional 0..1 reading-position curve."""
    out = buf(sec + size * 2); n = N(sec)
    for t in np.arange(0, sec, 1 / density):
        k = r.uniform(*pitch); m = N(size * r.uniform(.7, 1.3)); q = (t / sec if at is None else float(np.interp(t / sec, np.linspace(0, 1, len(at)), at))); q = np.clip(q + r.normal(0, .04 * spread), 0, 1)
        i = int(q * max(0, len(x) - m * k - 2)); g = np.interp(i + np.arange(m) * k, np.arange(len(x)), x) * np.hanning(m); put(out, g, max(0, t + r.uniform(0, 1 / density)), 1)
    return out[:n]
def ring(x, f): return x * sine(f, len(x))
def smear(r, x, sec=.3): """Diffuse a sound into a breathy ghost of itself."""; h = white(r, N(sec)) * decay(N(sec), sec, .02); return unit(fftconvolve(x, h)) * np.max(np.abs(x))
def reverse(x): return x[::-1]
def doppler(x, k0, k1): return speed(x, np.linspace(k0, k1, 64))

# ---- spaces ----
SPACE = {   # tail s, pre-delay s, tone Hz, low cut Hz, comb pitch (0 none), early reflections, wet default
    'close': (.09, .002, 6500, 180, 0, 6, .15), 'duct': (.55, .003, 2600, 160, 148, 14, .55), 'corridor': (.8, .009, 4200, 140, 0, 10, .3), 'room': (.45, .006, 5200, 160, 0, 9, .22),
    'hall': (2.2, .022, 3800, 110, 0, 12, .35), 'hull': (3.6, .05, 1100, 40, 41, 8, .7), 'far': (2.6, .07, 900, 60, 0, 6, .9), 'suit': (.05, .001, 3000, 250, 310, 8, .35)}
def place(r, x, where, wet=None, sec=None):
    """Convolution with a synthetic space; returns x plus tail. In-game rooms add their own reverb: use 'close' or little wet on
    sounds that play near the listener, 'duct', 'hull' and 'far' as part of a sound's character."""
    t, pre, tone, cut, comb, er, w = SPACE[where]; t = sec or t; n = N(t); w = w if wet is None else wet
    h = white(r, n); d = np.exp(-6.9 * T(n) / t); hi = np.exp(-6.9 * T(n) / (t * .4)); h = lp(h, tone * .35) * d * 1.6 + hp(lp(h, tone), tone * .35) * hi; p = N(pre); h[:p] = 0; h = h / (np.sqrt(np.sum(h * h)) + 1e-9)
    for _ in range(er): h[min(n - 1, p + int(r.exponential(N(.012))))] += r.uniform(-.25, .25)
    if comb: h = h + sum(reso(h, comb * k, 24) for k in (1, 2.1, 3.3)) * 2.2
    h = hp(h, cut); y = np.pad(x, (0, n)); z = fftconvolve(x, h)[:len(y)]; z = np.pad(z, (0, len(y) - len(z))); return y * (1 - w * .5) + z * w * (np.max(np.abs(x)) + 1e-9) / (np.max(np.abs(z)) + 1e-9)
def behind(x, f=500, g=.7): """Heard through a bulkhead."""; return lp(lp(x, f), f * 1.6) * g

# ---- dynamics and mastering ----
def envelope(x, a=.003, b=.08):
    e = np.abs(x); k = N(a); e = np.convolve(e, np.ones(k) / k, 'same'); g = np.exp(-1 / (b * FS)); return np.maximum(e, lfilter([1 - g], [1, -g], e))
def comp(x, thr=.25, ratio=4.0, a=.004, b=.09):
    x = unit(x); e = envelope(x, a, b) + 1e-6; g = np.where(e > thr, (e / thr) ** (1 / ratio - 1), 1); return unit(x * g)
def punch(x, amount=.6, t=.012):
    """Transient shaper: positive sharpens the attack, negative softens it."""
    f, s = envelope(x, .0008, .01), envelope(x, t, .08); return x * np.clip(1 + amount * 2 * (f - s) / (s + .02), .2, 4)
def sat(x, k=1.5, even=.15):
    """Oversampled warm saturation, no aliasing."""
    y = resample_poly(unit(x), 4, 1); y = np.tanh(k * (y + even * y * y)); y = resample_poly(y, 1, 4)[:len(x)]; return unit(y - y.mean())
def shelf(x, lo=0.0, hi=0.0, fl=180, fh=5000):
    """Tone in dB for lows and highs."""
    return x + lp(x, fl, 1) * (10 ** (lo / 20) - 1) + hp(x, fh, 1) * (10 ** (hi / 20) - 1)
def weight(r, x, f=48, t60=.3, g=.5, at=0.0): """Sub impact under a hit."""; y = np.pad(x, (0, max(0, N(at + t60) - len(x)))); return put(y, sine(f * (1 + 1.2 * np.exp(-T(N(t60)) * 30)), N(t60)) * decay(N(t60), t60, .002), at, g * np.max(np.abs(x)))
def master(x, k=1.25, thr=.35, ratio=2.5, lo=0.0, hi=0.0): return sat(comp(shelf(x, lo, hi), thr, ratio), k)

# ---- stereo loops for sounds that play in the listener's head (score, deck bed) ----
def wide(f):
    """Wraps a loop recipe fn(r, seconds) into a decorrelated stereo pair, shape (n, 2). Only for non-positional sounds."""
    def g(r, d): a, b, c = f(r, d), f(r, d), f(r, d); return np.stack([c * .6 + a * .8, c * .6 + b * .8], 1)
    return g
def circ(f, x):
    """Applies a filter to a loop without breaking its seam."""
    return f(np.concatenate([x, x, x]))[len(x):2 * len(x)]
def circspace(r, x, where, wet=None):
    y = place(r, np.concatenate([x, x, x]), where, wet); return y[len(x):2 * len(x)]
