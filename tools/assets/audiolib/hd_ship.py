"""The station as a character: one bed per room, its machines, and the rare far-away events of the hull (`ship.*`).
Beds are mixed in dB: lv() sets the RMS of a steady layer, pk() the peak of a detail, both relative to the main layer at 0.
All of a bed is periodic in its length. 1-4 kHz is kept nearly empty there, so that voices and creature cues pass."""
import hashlib
from studio import *
from human import add

# ---------------------------------------------------------------- helpers
G = lambda db: 10 ** (db / 20)
def lv(x, db): return x * G(db) / (np.sqrt(np.mean(x * x)) + 1e-12)
def pk(x, db): return unit(x) * G(db)
def mix(*parts):
    y = np.zeros(max(len(p) for p in parts))
    for p in parts: y[:len(p)] += p
    return y
def at(x, t): return np.concatenate([np.zeros(N(t)), x]) if t > 0 else x
def pan(*p):
    """Noise colour made of a few broad duct resonances (centre, width, level) instead of a flat band."""
    return lambda f: np.sqrt(sum(g * g / (1 + ((f - c) / (w / 2)) ** 2) ** 2 for c, w, g in p)) * np.minimum(1, (f / 25) ** 2)
def duct(r, n, *p): return loopnoise(r, n, pan(*p))
def swell(n, k, ph=0., lo=0., sharp=1.): return lo + (1 - lo) * (.5 + .5 * np.sin(2 * np.pi * (k * np.arange(n) / n + ph))) ** sharp
def hum(r, n, f, amps, life=.35, rate=.3):
    """Machine tone from an explicit list of partials; each partial breathes on its own."""
    return sum(a * looptone(n, f * (k + 1), r.uniform(0, 6.28)) * loopmod(r, n, rate, 1 - life, 1) for k, a in enumerate(amps) if a)
def glide(n, f):
    """Loop-safe tone with a moving pitch (f periodic)."""
    ph = np.cumsum(f) / FS; return np.sin(2 * np.pi * ph * max(1, round(ph[-1])) / ph[-1])
def cyc(n, *pts):
    """Periodic break-point curve, points as (0..1, value)."""
    p, v = zip(*pts); y = np.interp(np.arange(n) / n, p, v, period=1.); k = N(.03); w = np.hanning(k); w /= w.sum(); return np.convolve(np.concatenate([y[-k:], y, y[:k]]), w, 'same')[k:-k]
def noise(r, sec, lo, hi, o=1): return bp(white(r, N(sec)), lo, hi, o)
def clonk(r, f, sec=.5, dull=900, ring_=.6, mat='iron', low=.8): return lp(mix(strike(r, mat, f, sec, .8, ring=ring_), thud(r, f * .45, min(sec, .3), 1.6, .16) * low), dull)
def tick(r, f=900, dull=3000, mat='plastic', sec=.06): return lp(strike(r, mat, f * r.uniform(.94, 1.06), sec, .4), dull)
def rotor(sec, f, amps): ph = 2 * np.pi * np.cumsum(np.broadcast_to(f, N(sec))) / FS; return sum(a * np.sin((k + 1) * ph + k * 1.3) for k, a in enumerate(amps) if a)
def turb(r, n, rate=9, depth=.6): return 1 - depth + depth * wander(r, n, rate)
def onset(x, cap=7.):
    """Far sounds swell in; start them where they become audible and let them end inside the cap."""
    m = np.max(np.abs(x)); i = max(0, np.nonzero(np.abs(x) > m * .035)[0][0] - N(.012)); x = x[i:i + N(cap)].copy(); a = min(len(x), N(.012)); x[:a] *= np.linspace(0, 1, a)
    b = min(len(x), N(1.2)); x[-b:] *= np.cos(np.linspace(0, np.pi / 2, b)) ** 2; return x
def away(r, x, tone=700, where='far', wet=.75, cap=7.): return onset(place(r, lp(x, tone), where, wet), cap)

SHIP = {}
def takes(name, *fns, cap=None, **o):
    """Every take is its own composition. The renderer only hands over a seeded generator, so its first draw tells which take it is."""
    first = [int(np.random.default_rng(int.from_bytes(hashlib.sha256(f'{name}#{i}'.encode()).digest()[:8], 'little')).integers(1 << 62)) for i in range(len(fns))]
    def fn(r, d): k = int(r.integers(1 << 62)); x = fns[first.index(k) if k in first else 0](r); return x if cap is None else onset(x, cap)
    SHIP[name] = fns; add(name, fn, **{'hd': True, 'dur': 1., 'var': len(fns), **o})

# ---------------------------------------------------------------- room beds
def calm(x):
    """Turns the loop so that its seam lies where the wave is stillest: Vorbis leaves a small step at the file ends."""
    m = x if x.ndim == 2 else x[:, None]; w = N(.012); p = np.sum(m * m + (40 * (m - np.roll(m, 1, 0))) ** 2, 1); c = np.cumsum(np.concatenate([p[-w:], p, p[:w]])); return np.roll(x, -int(np.argmin(c[2 * w:] - c[:-2 * w])), 0)
def bed(name, db, dur=13.):
    def deco(fn): add('ambient.' + name, lambda r, d: calm(fn(r, d)), db=db, range=48, dur=dur, var=1, sub=None, loop=True, stream=True, hd=True, q=5); return fn
    return deco

@bed('deck', -34, 14.)
def _(r, d):   # in the head, everywhere: only weight and slow life, nothing one could learn to expect
    n = N(d); sub = hum(r, n, 31, [1, .75, .35, .2], .6, .2) + hum(r, n, 46.6, [.5, .3, .2], .7, .15)
    def side():
        return lv(duct(r, n, (92, 40, 1), (147, 36, .8), (236, 60, .42), (390, 90, .12)) * loopmod(r, n, .25, .45, 1), 0)
    mid = lv(sub, -1) + side() * .6 + lv(hum(r, n, 118, [1, 0, .3], .8, .15), -17); return np.stack([mid + side() * .7, mid + side() * .7], 1)

@bed('shuttle', -31, 13.)
def _(r, d):   # a small tired craft: drive throb, gyro, seat frames that answer it, trim jets outside the skin
    n = N(d); throb = 1 + .28 * looptone(n, 1.54) + .12 * looptone(n, 3.08, 1); m = lv(hum(r, n, 58, [1, .8, .5, .32, .16, .1, .05], .25) * throb, 0) + lv(looptone(n, 412) * loopmod(r, n, .4) + .5 * looptone(n, 415.2) * loopmod(r, n, .3), -24)
    det = np.zeros(n)
    for t, k in ((1.9, 5), (6.4, 3), (9.8, 7)):
        for i in range(k): wrap(det, tick(r, 420, 1300, 'can'), t + i * .0325 * r.uniform(.94, 1.06), G(-1 - abs(i - k / 2) * 2))
    for t, s in ((4.1, .5), (4.95, .28), (11.6, .7)): wrap(det, pk(mix(lp(noise(r, s, 120, 620), 700) * adsr(N(s), .02, s * .5), thud(r, 70, .15) * .5), 5), t)
    def cabin(): return lv(duct(r, n, (170, 90, 1), (430, 160, .5), (760, 160, .16)) * loopmod(r, n, .3, .7, 1), -6)
    return np.stack([m + det * .9 + cabin(), m + det * .6 + cabin()], 1)

@bed('atrium', -33)
def _(r, d):   # great hall: water falling into water far below the roof, air turning over in the leaves
    n = N(d); y = lv(hum(r, n, 36.5, [1, .6, .5, .25], .6, .2), -7) + lv(duct(r, n, (74, 50, 1), (128, 40, .5), (205, 60, .3)) * loopmod(r, n, .25, .4, 1), -2)
    w = np.zeros(n); flow = loopmod(r, n, .5, .35, 1)
    for _ in range(int(34 * d)): t = r.uniform(0, d); wrap(w, bubble(r, r.choice([330, 420, 560, 700]) * r.uniform(.85, 1.15), r.uniform(.03, .09)), t, r.uniform(.1, 1) ** 2 * flow[N(t) % n])
    for t in (2.2, 7.9, 8.35): wrap(w, bubble(r, r.uniform(170, 230), .16), t, 1.3)
    y += lv(circ(lambda x: lp(x, 1100), circspace(r, w, 'hall', .6)), -1.5)
    y += lv(duct(r, n, (520, 300, 1), (900, 260, .4)) * swell(n, 2, .1, 0, 3) * loopmod(r, n, 2.5, .5, 1), -13)
    return y + lv(looptone(n, 110) * swell(n, 1, .6, .1, 2) + .6 * looptone(n, 164.6) * swell(n, 1, .9, .1, 2), -14)   # the turning centrepiece

@bed('command', -31)
def _(r, d):   # 400-cycle ship's supply, cabinet blowers, a drum store that thinks and stops thinking
    n = N(d); y = lv(hum(r, n, 100, [.5, 1, .1, .4], .25), -3) + lv(looptone(n, 400) * loopmod(r, n, .4, .6, 1) + .4 * looptone(n, 401.4) + .16 * looptone(n, 800, 1), -11) + lv(duct(r, n, (228, 46, 1), (310, 50, .6), (640, 120, .18)), -2) + lv(hum(r, n, 41, [1, .5], .4), -8)
    drum = np.zeros(n)
    for t0, pat in ((.6, '1.11.1'), (3.7, '111.1..11.1.1'), (7.1, '1..1'), (9.6, '11.111.11..1')):
        for i, c in enumerate(pat):
            if c == '1': wrap(drum, tick(r, 520 if i % 3 else 430, 1500, 'laminate', .05), t0 + i * .085 + r.normal(0, .003), r.uniform(.4, 1))
    y += pk(drum, 2.5)
    for t in (2.95, 9.2): wrap(y, pk(mix(clonk(r, 170, .25, 800, .3), at(tick(r, 640, 1400), .04) * .5), 6), t)   # a contactor changes over
    return y

@bed('communications', -31)
def _(r, d):   # receivers left open: fading carriers, narrow static, a tape loop flapping
    n = N(d); y = lv(hum(r, n, 50, [.4, 1, .3, .5, 0, .25], .2), -3)
    c1 = glide(n, 470 + 85 * loopmod(r, n, .35, -1, 1)) * loopmod(r, n, .5) ** 2; c2 = glide(n, 690 + 170 * loopmod(r, n, .25, -1, 1)) * loopmod(r, n, .4) ** 4
    y += lv(circ(lambda x: lp(x, 900), c1 + .7 * c2), -11)
    y += lv(duct(r, n, (560, 90, 1), (840, 70, .7)) * loopmod(r, n, 1.1) ** 3 * (1 + .5 * looptone(n, 7.3)), -9) + lv(duct(r, n, (150, 60, 1), (270, 60, .5)), -5)
    code = np.zeros(n)
    for t0, k in ((2.4, 9), (8.8, 14)):
        for i in range(k): m = N(.045); wrap(code, sine(r.choice([610, 735]), m) * adsr(m, .006, .008), t0 + i * .055, 1)
    y += lv(circ(lambda x: bp(x, 450, 900, 1), code * loopmod(r, n, 3, .3, 1)), -19)
    for i in range(20): wrap(y, pk(mix(tick(r, 300, 800, 'card'), noise(r, .05, 200, 700) * hump(N(.05)) * .4), 1.5 + (i % 5 == 0) * 2), i * d / 20 + r.normal(0, .004))
    return y

@bed('laboratory', -31)
def _(r, d):   # two bench centrifuges a hair apart, a dosing pump, glass that sings with them
    n = N(d); y = lv(hum(r, n, 146.9, [1, .4, .22, .05], .2) + hum(r, n, 148.4, [.8, .4, .14], .2), -2) + lv(hum(r, n, 55, [1, .5, .2], .4), -4)
    y += lv(looptone(n, 541) * swell(n, 2, 0, 0, 3) + .8 * looptone(n, 542.2) * swell(n, 2, 0, 0, 3) + .6 * looptone(n, 811.7) * swell(n, 1, .4, 0, 4), -13) + lv(duct(r, n, (330, 60, 1), (92, 40, .8)), -7)
    for i in range(12):   # peristaltic: push, relax
        t = i * d / 12; wrap(y, pk(mix(lp(noise(r, .22, 160, 520) * hump(N(.22), .6), 600), tick(r, 260, 700, 'rubber') * .5), 3.), t); wrap(y, pk(bubble(r, r.uniform(300, 420), .07), 1.5), t + .3)
    for t, k in ((3.3, 4), (10.4, 6)):
        for i in range(k): wrap(y, pk(bubble(r, 480 + 45 * i + r.uniform(-20, 20), .06), 3 - abs(i - 2)), t + i * r.uniform(.1, .15))
    return y

@bed('medical', -31)
def _(r, d):   # a ventilator nobody turned off: solenoid, bellows up, solenoid, bellows down; a padded pulse behind the curtain
    n = N(d); y = lv(hum(r, n, 100, [1, .12, .55, 0, .28], .15), -4) + lv(hum(r, n, 33, [1, .6, .3], .4), -6) + lv(duct(r, n, (410, 60, 1), (190, 50, .7)), -9); k = 3
    for i in range(k):
        t = i * d / k; up, dn = 1.5, 1.9; f = curve(N(up), (0, 74), (.8, 96), (1, 98)); wrap(y, pk(rotor(up, f, [1, .5, .3, .2]) * adsr(N(up), .15, .1), 1.5), t)   # the drive motor pulls
        wrap(y, pk(noise(r, up, 240, 420, 2) * curve(N(up), (0, 0), (.15, .5), (.85, 1), (1, 0)) * (.55 + .45 * sine(12, N(up))), 0), t); wrap(y, pk(noise(r, dn, 130, 260, 2) * curve(N(dn), (0, 0), (.04, 1), (.5, .3), (1, 0)) * (.6 + .4 * sine(9, N(dn))), 1), t + up + .22)
        wrap(y, pk(tick(r, 380, 1000), 5), t); wrap(y, pk(clonk(r, 210, .2, 800, .25), 5), t + up + .16)
    for i in range(14): m = N(.16); wrap(y, pk(lp((sine(392, m) + .4 * sine(523, m) + .3 * sine(196, m)) * adsr(m, .02, .1), 600), -4.5), i * d / 14 + .2)
    return y

@bed('engineering', -28)
def _(r, d):   # two sets that never quite agree, a rocker train between them, a loose belt
    n = N(d); y = lv(hum(r, n, 49, [1, .9, .55, .7, .3, .22, .3, .1, .08], .2) + hum(r, n, 49.7, [.8, .5, .6, .3, .3], .2), 0) + lv(glide(n, 588 + 9 * loopmod(r, n, .5, -1, 1)) + .5 * glide(n, 882 + 10 * loopmod(r, n, .5, -1, 1)), -19)
    y += lv(duct(r, n, (120, 70, 1), (260, 80, .8), (520, 140, .4), (900, 200, .12)) * (1 + .3 * looptone(n, 12.2)), -4)
    for i in range(24):
        a = (1, .35, .6)[i % 3]; t = i * d / 24 + r.normal(0, .005); wrap(y, pk(clonk(r, (118, 178, 142)[i % 3] * r.uniform(.98, 1.02), .28, 760, .5), 9.5 + 20 * np.log10(a)), t); wrap(y, pk(tick(r, 560, 1200, 'can'), -1), t + .11)
    for t in (3.1, 3.28, 8.7, 8.86, 9.05): wrap(y, pk(lp(cloth(r, .12, 900, 1), 900), 7), t)
    return y

@bed('reactor', -27, 14.)
def _(r, d):   # rings sweep round the vessel: every pass leans on the floor and pulls the field tone up with it
    n = N(d); k = 5; a, b = swell(n, k, 0, .12, 2), swell(n, k, .5, .1, 3)
    y = lv(hum(r, n, 38, [1, .8, .35, .3], .2) * (.45 + .55 * a), -2) + lv(hum(r, n, 57.2, [1, .7, .5, .25, .12], .2) * a, -5)
    y += lv(glide(n, 114 * (1 + .035 * (a - .5))) * a + .6 * glide(n, 171.5 * (1 + .035 * (a - .5))) * a + .5 * glide(n, 229 * (1 + .03 * (b - .5))) * b, -3.5)
    y += lv((glide(n, 456 * (1 + .012 * (b - .5))) + .5 * glide(n, 571 * (1 + .01 * (a - .5)))) * b * loopmod(r, n, .5, .3, 1), -17)
    y += lv(duct(r, n, (62, 40, 1), (97, 30, .8), (150, 40, .4), (340, 90, .16)) * (.35 + .65 * b), -4)
    for t in (1.7, 6.2, 11.9): wrap(y, pk(place(r, clonk(r, 88 * r.uniform(.9, 1.1), .6, 420, 1.3), 'hall', .5), 4), t)
    return y

@bed('life_support', -28)
def _(r, d):   # the lungs of the ship: two great blowers changing over, check valves, water in the walls
    n = N(d); a, b = swell(n, 2, 0, .06, 1.4), swell(n, 2, .5, .04, 1.4); blade = 1 + .35 * looptone(n, 17.4)
    y = lv(duct(r, n, (112, 44, 1), (224, 60, .7), (448, 80, .35), (700, 150, .12)) * a * blade, 0) + lv(duct(r, n, (84, 34, 1), (168, 44, .8), (300, 70, .5)) * b, -1)
    y += lv(glide(n, 87 * (1 + .05 * a)) * a + .5 * glide(n, 174 * (1 + .05 * a)) * a, -6) + lv(hum(r, n, 36, [1, .7, .3], .3) * (1 + .5 * looptone(n, 6, 1)), -5)
    for i in range(2):
        t = (.56 + .5 * i) * d; wrap(y, pk(mix(clonk(r, 150, .4, 700, .5, 'sheet'), at(clonk(r, 128, .3, 600, .4, 'sheet') * .5, .13)), 10), t)
    for t in (1.1, 5.2, 5.6, 8.9):
        for j in range(r.integers(3, 7)): wrap(y, pk(bubble(r, r.uniform(150, 330), r.uniform(.07, .14)), 5.5), t + j * r.uniform(.06, .13))
    return y

@bed('waste', -28)
def _(r, d):   # a slat conveyor with one bad roller, a hydraulic pack growling, something thick in the sump
    n = N(d); y = lv(hum(r, n, 44, [1, .8, .7, .4, .4, .2, .15, .1], .2) * (1 + .45 * np.maximum(0, looptone(n, 11.1))), -2) + lv(duct(r, n, (70, 40, 1), (190, 60, .7), (380, 90, .3)) * loopmod(r, n, .4, .5, 1), -3)
    for i in range(30):
        bad = i % 5 == 3; t = i * d / 30 + r.normal(0, .006); wrap(y, pk(clonk(r, (240, 262, 236, 180, 255)[i % 5], .22, 1000 if bad else 650, .4, 'can' if bad else 'iron', .5), 5.5 if bad else 0), t)
        if bad: wrap(y, pk(modes(stickslip(r, .22, np.linspace(70, 120, N(.22)), .2, 1200) * hump(N(.22)), 210, 'sheet', 14, r=r, count=5), 2), t + .06)
    for _ in range(16): f = r.uniform(85, 170); wrap(y, pk(mix(bubble(r, f, .22), at(bubble(r, f * 1.6, .09) * .4, .1)), r.uniform(-1, 4.5)), r.uniform(0, d))
    for t in (4.6, 10.9): wrap(y, pk(place(r, lp(scatter(r, lambda: strike(r, 'sheet', r.uniform(150, 420), .25, .5), .7, 7, 1.6), 800), 'hall', .5), 4), t)
    return y

@bed('cargo', -30, 14.)
def _(r, d):   # a cold cavern: mostly room, a draught that finds two notes, chains, a container taking up load
    n = N(d); y = lv(duct(r, n, (34, 24, 1), (58, 24, .9), (96, 30, .4)) * loopmod(r, n, .3, .5, 1), 0) + lv(hum(r, n, 60, [1, .5, .2], .3), -12)
    y += lv(circ(lambda x: reso(x, 183, 26), loopnoise(r, n, band(90, 400))) * swell(n, 2, .2, 0, 2) + .7 * circ(lambda x: reso(x, 262, 30), loopnoise(r, n, band(90, 500))) * swell(n, 3, .7, 0, 3), -8)
    det = np.zeros(n)
    for t, k in ((2.3, 4), (9.4, 3)):
        for j in range(k): wrap(det, lp(strike(r, 'steel', r.uniform(620, 760), .3, .3, ring=.35), 1300), t + j * r.uniform(.12, .3), r.uniform(.2, .55))
    wrap(det, lp(groan(r, 1.7, 74, (14, 34), 'iron', 22, .2), 420), 5.7, .8); wrap(det, clonk(r, 82, .7, 380, 1.4), 12.1, .7); return y + pk(circspace(r, det, 'hall', .8), 7)

@bed('cafeteria', -31)
def _(r, d):   # a fridge compressor that cuts out, shivers, and starts again; hood fan, tired sign, settling plates
    n = N(d); on = cyc(n, (0, 1), (.52, 1), (.535, .0), (.74, 0), (.76, 1), (1, 1)); y = lv(hum(r, n, 48.5, [.8, 1, .25, .7, .1, .3, 0, .12], .12) * on, -1) + lv(hum(r, n, 97, [0, .3, 1, 0, .5], .5, 1) * on, -13)
    for i in range(7): wrap(y, pk(clonk(r, 128 - 4 * i, .2, 600, .4, 'sheet'), 6 - 2.4 * i), .528 * d + .085 * i * (1 + .1 * i))
    wrap(y, pk(mix(clonk(r, 115, .3, 700, .4), at(tick(r, 500, 1300, 'can'), .05), at(tick(r, 470, 1100, 'can') * .5, .11)), 6), .742 * d)
    y += lv(duct(r, n, (246, 40, 1), (492, 60, .35), (120, 50, .6)) * loopmod(r, n, .3, .75, 1), -5)
    sign = circ(lambda x: lp(x, 1000), np.sign(looptone(n, 100)) * (np.abs(looptone(n, 50)) > .6)); y += lv(sign * circ(lambda x: lp(x, 18, 1), (loopmod(r, n, 2.2) > .45) * 1.) * loopmod(r, n, .5, .4, 1), -17)
    for t in (1.6, 6.0, 6.18, 8.9): wrap(y, pk(lp(strike(r, 'ceramic', r.uniform(620, 800), .15, .25, ring=.8), 1500), 0), t)
    return y

@bed('hydroponics', -31)
def _(r, d):   # lamp ballasts, wet leaves, drops into trays of different depth, a diaphragm pump in threes
    n = N(d); y = lv(hum(r, n, 120, [1, .1, .6, 0, .3, 0, .12], .2) + hum(r, n, 120.4, [.5, 0, .5], .2), -4) + lv(duct(r, n, (88, 50, 1), (170, 50, .4)) * loopmod(r, n, .3, .4, 1), -6)
    y += lv(duct(r, n, (640, 240, 1), (380, 140, .8), (6500, 3000, .1)) * loopmod(r, n, .8, .15, 1) ** 2, -10); tray = [310, 385, 520, 690, 905]; w = np.zeros(n)
    for i, f in enumerate(tray):
        gap = (1.31, 1.9, .87, 2.6, 3.25)[i]; k = round(d / gap)
        for j in range(k):
            t = j * d / k + r.normal(0, .06) + i * .37; q = f * r.uniform(.96, 1.05); wrap(w, mix(bubble(r, q, .07), at(bubble(r, q * 1.35, .035) * .5, .045), tick(r, q * 1.8, 1800, 'card', .02) * .15), t, r.uniform(.25, 1))
    y += pk(circspace(r, w, 'close', .4), 6)
    for i in range(27):
        if i % 9 < 6: wrap(y, pk(lp(thud(r, 92 if i % 3 else 78, .16, 1.3, .1), 420), 3 - 2 * (i % 3 > 0)), i * d / 27)
    return y

@bed('lounge', -32)
def _(r, d):   # aquarium: membrane pump, strings of bubbles against thick glass; a sound system idling warm
    n = N(d); y = lv(hum(r, n, 60, [1, .7, .15, .2], .15) * loopmod(r, n, 6, .85, 1), -4) + lv(looptone(n, 82.4) * swell(n, 1, 0, .2) + .7 * looptone(n, 123.3) * swell(n, 2, .3, .1) + .4 * looptone(n, 196.4) * swell(n, 1, .5, 0) + .25 * looptone(n, 293.6) * swell(n, 2, .8, 0, 2), -4)
    y += lv(duct(r, n, (66, 36, 1), (140, 40, .5)), -7); w = np.zeros(n); t = 0.
    while t < d - .5:
        k = r.integers(4, 13); f = r.uniform(230, 340); gap = r.uniform(.045, .075)
        for j in range(k): wrap(w, bubble(r, f * (1 + .035 * j) * r.uniform(.95, 1.05), r.uniform(.05, .1)), t + j * gap * r.uniform(.8, 1.2), r.uniform(.4, 1) * np.sin(np.pi * (j + 1) / (k + 1)))
        t += k * gap + r.uniform(.15, 1.3)
    return y + pk(circ(lambda x: lp(x + reso(x, 210, 6), 620), w), 7)

# ---------------------------------------------------------------- machines: motor + load + rattle + space
def S(name, *fns, **o): takes('station.' + name, *fns, **o)
OVER, STEP = 3.42, 3.0
def carry(tone, air):
    """Machines restarted every 3.0 s: tones are multiples of 1/3 Hz, so they meet in phase (linear fade); noise is not (equal power)."""
    n = N(OVER); k = N(OVER - STEP); up = np.ones(n); up[:k] = np.linspace(0, 1, k); up[-k:] = np.linspace(1, 0, k); return tone[:n] * up + air[:n] * np.sqrt(up)
def thirds(f, amps): t = T(N(OVER)); f = round(f * 3) / 3; return sum(a * np.sin(2 * np.pi * round(f * (k + 1) * 3) / 3 * t + k * 1.7) for k, a in enumerate(amps) if a)

def turbine(loose):
    def fn(r):
        n = N(OVER); t = T(n); whirl = 1 + .18 * np.sin(2 * np.pi * 4 * t)
        tone = lv(thirds(39, [.7, 1, .5, .6, .3, .2]) * whirl, 0) + lv(thirds(117, [1, .5, .6, .2, .1]) * (1 + .3 * np.sin(2 * np.pi * 13 * t)), -3) + lv(thirds(702, [1]) + .7 * thirds(705, [1]) + .4 * thirds(1053, [1]), -15)
        air = lv(tract(white(r, n), [(210, 3, 1), (460, 4, .8), (930, 5, .35), (5200, 1.5, .05)]) * (1 + .4 * np.sin(2 * np.pi * 13 * t)) * turb(r, n, 5, .3), -3)
        for i in range(12): put(air, pk(clonk(r, 230 + 30 * (i % 2), .15, 1200, .3, 'can'), 5 if loose and i % 4 == 1 else -4), .12 + i / 4 + r.normal(0, .006))
        return carry(tone, air)
    return fn
S('turbine', turbine(False), turbine(True), turbine(True), db=-20, range=30, sub='A turbine whines', trim=False)

def vanes(phase):
    def fn(r):   # great arms going round: each pass pushes a wall of air and loads the motor
        n = N(OVER); t = T(n); sweep = (.5 + .5 * np.sin(2 * np.pi * (t / 1.5 + .1))) ** 3; tone = lv(thirds(32, [.8, 1, .7, .6, .3, .3]) * (.6 + .6 * sweep), -1) + lv(thirds(96, [1, .3, .4]) * (1 - .5 * sweep), -7)
        w = white(r, n); air = lv(bp(w, 70, 190, 1) * sweep ** .7 + tract(w, [(260, 3, .9), (520, 4, .5)]) * sweep ** 1.6 + bp(w, 700, 1500, 1) * sweep ** 4 * .25, 1)
        for i in range(2): put(air, pk(clonk(r, 104, .5, 500, 1.), 7), .55 + 1.5 * i + phase)
        for i in range(6): put(air, pk(lp(modes(stickslip(r, .16, 38, .3, 900) * hump(N(.16)), 150, 'iron', 12, r=r, count=4), 700), 0), r.uniform(.3, 3))
        return carry(tone, air)
    return fn
S('vanes', vanes(0), vanes(.12), vanes(-.1), db=-23, range=22, sub='Heavy vanes turn', trim=False)

def fan(shut):
    def fn(r):   # exhaust: contactor, blades dig in, housing drums, belt lets go
        d = 2.95; n = N(d); e = curve(n, (0, .12), (.22, .85), (.32, 1), (.7, 1), (1, .1)); f = 6 + (23 if shut > 150 else 18) * e; ph = 2 * np.pi * np.cumsum(f) / FS; chop = (.5 + .5 * np.sin(ph)) ** (1 + e * 1.5)
        w = white(r, n); air = tract(w, [(130, 2.5, 1), (290, 3, .9), (610, 4, .5), (1050, 4, .15)]) + bp(w, 4500, 9000, 1) * .03 * e; y = lv(air * (.35 + .65 * chop) * e ** 1.5, 0) + lv(rotor(d, f * 3, [1, .7, .5, .3, .2]) * e, -3) + lv(rotor(d, f * 11.3, [1, .4]) * e ** 2, -14)
        drum = np.zeros(n); t = .35
        while t < 2.4: put(drum, strike(r, 'sheet', 145 * r.uniform(.95, 1.05), .2, .5, ring=.5), t, r.uniform(.3, 1)); t += r.uniform(.09, .3)
        y = mix(y, pk(lp(drum, 900), 3), pk(clonk(r, 190, .35, 1800, .4), 14), at(pk(clonk(r, shut, .3, 900, .5, 'sheet'), 11), 2.35)); return y[:N(3.)] * adsr(N(3.) if len(y) >= N(3.) else len(y), .001, .25)
    return fn
S('fan', fan(180), fan(132), db=-21, range=24, sub='A fan roars')

def steam(kind):
    def fn(r):   # valve cracks, wet slug, then the jet; the hiss darkens as the pressure drops
        d = 2.1; n = N(d); p = curve(n, (0, .2), (.02, .5), (.05, .45), (.12, 1), (.5, .75), (.8, .25), (1, 0)) ** 1.2 * turb(r, n, 12, .25); w = white(r, n)
        jet = tract(w, [(240, 2, 1.), (560, 2.5, 1.), (1150, 3, .55)]) + sweep_lp(hp(w, 5200, 2), 13000, 6200) * .3 * p; y = lv(jet * p, 0) + lv(lp(white(r, n), 150) * p * turb(r, n, 20, .8), -4)
        pipe = reso(white(r, n) * p, (415, 340, 505)[kind], 30) * turb(r, n, 7, .9); y += lv(pipe, -9)
        spit = scatter(r, lambda: lp(noise(r, .02, 400, 3000) * decay(N(.02), .018), 3000), d * .95, 45, .8 if kind else 1.6); y = mix(y, pk(spit, 3), pk(clonk(r, 260, .3, 2600, .5), 15), pk(thud(r, 62, .3, 2.2, .2), 13))
        if kind == 1: y *= 1 - .55 * (np.abs(np.arange(len(y)) / FS - .34) < .05)   # chokes once
        if kind == 2: y = mix(y, at(pk(clonk(r, 170, .4, 1200, .9), 6), 1.45))
        return place(r, lp(y, 9000), 'close', .2)
    return fn
S('steam', steam(0), steam(1), steam(2), db=-16, range=28, sub='Steam blasts')

def jet(kind):
    def fn(r):   # a column of water: burst, body, the wall it hits, and what falls off it
        d = 2.; n = N(d); p = curve(n, (0, 0), (.015, 1), (.75, .8), (.9, .15), (1, 0)); w = white(r, n); col = tract(w, [(190, 2, 1), (430, 2.5, 1), (880, 3, .6)]) * turb(r, n, 26, .75) + bp(w, 1200, 6000, 1) * .12 * turb(r, n, 40, .9)
        y = lv(col * p, 0) + lv(lp(white(r, n), 110) * p, -5); spl = buf(2.7)
        for _ in range(230): t = .08 + r.beta(1.1, 1.2) * 2.; put(spl, bubble(r, 10 ** r.uniform(2.3, 3.1), r.uniform(.015, .07)), t, r.uniform(.1, 1) ** 2)
        for _ in range(16 + 6 * kind): put(spl, bubble(r, r.uniform(350, 1300), .05), 1.9 + r.uniform(0, 1) ** 1.6 * .7, r.uniform(.2, .7))
        y = mix(y, pk(spl, 7), pk(mix(thud(r, 74, .3, 1.9, .18), lp(noise(r, .1, 200, 2500) * decay(N(.1), .07), 2500)), 15))
        if kind == 1: y = mix(y, at(pk(thud(r, 60, .3, 1.8, .2), 8), .7))
        if kind == 2: y = mix(y, at(pk(clonk(r, 150, .5, 900, 1.), 6), .32))
        return place(r, y, 'room', .2, .4)
    return fn
S('water_jet', jet(0), jet(1), jet(2), db=-18, range=26, sub='Water jets')

def arcs(strikes):
    def fn(r):   # flashover, a column that writhes at mains frequency, dies and restrikes, then the coil cools
        d = 1.5; n = N(d); env = np.zeros(n); snap = buf(d)
        for t, l, g in strikes:
            i, m = N(t), min(N(l), n - N(t)); env[i:i + m] = np.maximum(env[i:i + m], g * (1 - .6 * np.linspace(0, 1, m) ** 2)); put(snap, mix(white(r, N(.012)) * decay(N(.012), .006, .0001), lp(white(r, N(.06)), 1400) * decay(N(.06), .035) * 2, thud(r, 105, .12, 2.4, .08) * .8), t, g)
        f = 100 * (1 + .02 * wander(r, n, 30, -1, 1)); ph = np.cumsum(f) / FS; gate = np.abs(np.sin(np.pi * ph)) ** 3; w = white(r, n) * gate * (.3 + .7 * wander(r, n, 90)); body = tract(w, [(520, 3, 1), (1150, 3, .9), (2300, 4, .25)]) + hp(w, 6500) * .16
        buzz = lp(np.sign(np.sin(2 * np.pi * ph)) * gate, 700); y = lv((body / np.std(body) + buzz / np.std(buzz) * .7) * lp(env, 220, 1), 0) + pk(snap, 13)
        return mix(y, pk(crackle(r, d, 60, 900, 5200) * np.maximum(env, .1), 3), at(pk(scatter(r, lambda: tick(r, 900, 2600, 'can', .04), .5, 6, 1.4), 1), .95))
    return fn
S('arc', arcs([(0, .5, 1), (.62, .1, .6), (.78, .42, .8)]), arcs([(0, .16, 1), (.24, .07, .5), (.36, .07, .6), (.5, .7, .9)]), arcs([(0, .95, 1), (1.12, .12, .7)]), db=-16, range=28, sub='Electricity arcs')

def sizzle(kind):
    def fn(r):   # contact, then a boil of large and small pops over a simmer; the plate pings as it warms
        d = 3.; n = N(d); e = curve(n, (0, .5), (.03, 1), (.35, .6), (.6, .75), (.85, .4), (1, 0)); y = lv(tract(white(r, n), [(380, 2, 1), (820, 3, .7)]) * turb(r, n, 28, .85) * e, -4) + lv(bp(white(r, n), 5200, 9500, 1) * turb(r, n, 40, .9) ** 2 * e, -9); pop = buf(d)
        for _ in range(420): t = r.uniform(0, d * .97); f = 10 ** r.uniform(2.75, 3.7); m = N(r.uniform(.003, .012)); put(pop, bp(white(r, m), f * .7, f * 1.4, 1) * decay(m, m / FS), t, r.pareto(2.2) * .25 * e[N(t)] * (1500 / f) ** .4)
        for t in np.sort(r.uniform(.2, 2.6, 3 + kind)): put(pop, mix(tick(r, 420, 1500, 'can', .06), noise(r, .05, 500, 2500) * decay(N(.05), .04)), t, 1.4)
        return mix(y, pk(np.tanh(pop), 9), at(pk(lp(strike(r, 'pan', 330, .5, .3, ring=.25), 1600), 3), .9 + kind * .7), pk(lp(noise(r, .25, 300, 2400) * decay(N(.25), .2), 2600), 6))
    return fn
S('sizzle', sizzle(0), sizzle(1), db=-29, range=16, sub='A hot surface sizzles')

def crusher(mat, f, extra):
    def fn(r):   # latch lets go (0), plate falls, lands at .12, squeezes, vents, and is hauled up again
        d = 2.5; y = buf(d); hit = .12; put(y, pk(clonk(r, 330, .12, 2600, .25), -9), 0); put(y, pk(whoosh(r, .13, 160, 900, .85, .4), -11), 0)
        slam = mix(thud(r, 41, .8, 2.6, .55, .7) * 1.2, strike(r, 'iron', f, .9, 1.2, ring=1.1) * .7, lp(white(r, N(.09)), 1700) * decay(N(.09), .05) * .8, at(thud(r, 57, .4, 1.5, .25) * .5, .035)); put(y, pk(punch(sat(slam, 1.6), .5), 0), hit)
        crunch = scatter(r, lambda: strike(r, mat, r.uniform(130, 760), r.uniform(.06, .22), .9, ring=.6), .75, 38, 1.9); put(y, pk(lp(crunch, 3200), -10), hit + .015)
        put(y, pk(lp(groan(r, .75, 92, (60, 22), 'sheet', 16, .3), 1100), -15), hit + .15)
        for t, g in extra: put(y, pk(lp(scatter(r, lambda: strike(r, mat, r.uniform(200, 600), .15, .8), .16, 9, 1.4), 2200), g), t)
        put(y, pk(lp(noise(r, .4, 250, 1600) * decay(N(.4), .35, .01), 2600), -15), .8); s = curve(N(1.4), (0, 30), (.15, 52), (.85, 58), (1, 34)); put(y, pk(rotor(1.4, s, [1, .8, .5, .5, .3, .25, .15]) * adsr(N(1.4), .12, .1) + lp(noise(r, 1.4, 200, 700), 700) * adsr(N(1.4), .2, .2) * .5, -14), .82)
        put(y, pk(clonk(r, 145, .26, 1300, .4), -12), 2.22); return place(r, y, 'room', .22, .6)
    return fn
S('crusher', crusher('sheet', 68, [(.62, -13)]), crusher('can', 76, [(.45, -12), (.7, -15)]), crusher('sheet', 60, []), db=-11, range=40, sub='The crusher slams')

def incinerator(kind):
    def fn(r):   # igniter, gas takes, the chamber finds its note, flame-out
        d = 3.; n = N(d); e = curve(n, (0, .0), (.03, 1), (.12, .35), (.32, .8), (.6, .7), (.78, .8), (.88, .15), (1, 0)); flick = turb(r, n, 13, .65) * (1 + .25 * np.sin(2 * np.pi * np.cumsum(7 + 4 * wander(r, n, 2)) / FS)); w = white(r, n)
        fire = tract(w, [((88, 96)[kind], 4, 1.2), ((139, 151)[kind], 4, 1.1), (262, 4, .8), (520, 3, .4), (980, 3, .15)]); y = lv(fire * e * flick, 0) + lv(lp(white(r, n), 60) * e, -5) + lv(bp(white(r, n), 1200, 3600, 1) * e ** 2 * turb(r, n, 35, .9) ** 2, -16)
        lick = scatter(r, lambda: lp(noise(r, .09, 150, 900) * hump(N(.09), .25), 900), 2.5, 24, 1., .2, .2); emb = scatter(r, lambda: tick(r, r.uniform(500, 1100), 2400, 'can', .03), 2.8, 30, .8, .1, .3)
        y = mix(y, pk(lick, 5), pk(emb, 1), pk(mix(thud(r, 47, .7, 2.6, .45, .4), lp(white(r, N(.35)), 420) * decay(N(.35), .28, .012) * 1.5), 16.5), pk(tick(r, 1300, 3000, 'laminate'), 4), at(pk(tick(r, 1200, 3000, 'laminate'), 3), .045))
        if kind: y = mix(y, at(pk(thud(r, 58, .4, 2., .3), 8), .52))
        return mix(y, at(pk(clonk(r, 122, .4, 800, .8, 'sheet'), 5), 2.62))
    return fn
S('incinerator', incinerator(0), incinerator(1), db=-14, range=34, sub='The incinerator ignites')

def klaxon(r):   # a motor horn in a tin housing: it has to get up to speed, twice, and it is out of true
    y = buf(1.5); h = lambda f, l: curve(N(l), (0, f * .82), (.18, f), (.85, f * 1.004), (1, f * .9))
    for t, f in ((0, 311), (.33, 247), (.72, 311), (1.05, 247)):
        l = .3; q = h(f, l); x = saw(q, N(l), .8, 14) * (1 + .25 * np.sin(2 * np.pi * np.cumsum(q / 9) / FS)); put(y, sat(tract(x, [(430, 3, 1), (840, 4, .8), (1500, 5, .25)]), 1.8) * adsr(N(l), .012, .05), t, 1); put(y, pk(modes(lp(x, 900) * adsr(N(l), .01, .05), 190, 'sheet', 20, r=r, count=5), -12), t)
    y = mix(y, pk(clonk(r, 300, .15, 1800, .3), -8), at(pk(clonk(r, 270, .15, 1500, .3), -14), 1.36)); return place(r, lp(y, 2400), 'room', .25, .5)
S('klaxon', klaxon, db=-19, range=30, sub='A warning klaxon')

def hisser(kind):
    def fn(r):   # spindle tick, seat lifts, pressure climbs towards the jet
        d = .85; n = N(d); p = curve(n, (0, .5), (.05, .8), (.5, .55), (.85, 1), (1, 0)); w = white(r, n); y = lv((tract(w, [(780, 3, .6), (1500, 4, .3)]) + bp(w, 5200, 9500, 1) * .4) * p * turb(r, n, 22, .5), 0) + lv(reso(white(r, n) * p, (610, 700, 540)[kind], 28), -5)
        y = mix(y, pk(mix(tick(r, 700, 3000, 'laminate'), clonk(r, 310, .16, 1800, .35) * .8), 13))
        for t in ((.3,), (.22, .5), (.42, .49, .6))[kind]: y = mix(y, at(pk(clonk(r, 230, .18, 1200, .5), 6), t))
        return lp(y, 9000)
    return fn
S('valve_hiss', hisser(0), hisser(1), hisser(2), db=-24, range=20, sub='A valve hisses')

def crane(kind):
    def fn(r):   # contactor, brake off, seven seconds of travel (same speed curve as Crane.java), brake on, the load swings
        d = 7.; n = N(d); k = np.linspace(0, 1, n); v = 4 * k * (1 - k); f = 14 + 50 * v ** .6; load = 1 + .2 * np.sin(2 * np.pi * np.cumsum(f / 7) / FS)
        y = lv(rotor(d, f, [.7, 1, .6, .7, .3, .3, .15]) * load * v ** .35, 0) + lv(rotor(d, f * 8.7, [1, .3]) * v, -13) + lv(tract(white(r, n), [(95, 3, 1), (230, 4, .6), (520, 4, .25)]) * v * turb(r, n, 8, .4), -2); s = np.cumsum(v) / np.sum(v)
        for i, q in enumerate(np.linspace(.03, .97, 13)):   # rail joints: two wheels each
            t = np.searchsorted(s, q) / FS; g = 6.5 + 5 * v[N(t)]
            for u, h in ((0, 0), (.05 + .06 * (1 - v[N(t)]), -4)): put(y, pk(clonk(r, 132 + 9 * (i % 3), .3, 900, .5), g + h), t + u)
        for t in ((1.1, 3.4, 5.5), (2.1, 4.6))[kind]: put(y, pk(lp(modes(stickslip(r, .7, curve(N(.7), (0, 26), (.5, 70), (1, 34)), .3, 1500) * hump(N(.7)), 175, 'iron', 22, r=r, count=6), 1100), 5), t)
        y = mix(y, pk(mix(clonk(r, 150, .4, 2200, .5), at(clonk(r, 98, .5, 900, .9), .06)), 17), at(pk(mix(clonk(r, 112, .6, 1200, 1.), thud(r, 48, .4, 1.8, .3)), 16), 6.78)); chain = buf(.8); [put(chain, lp(strike(r, 'steel', r.uniform(520, 760), .2, .4, ring=.3), 1800), t, 1 - t) for t in (0, .13, .3, .42, .61)]
        return place(r, mix(y, at(pk(chain, 9), 6.88)), 'room', .2, .7)
    return fn
S('crane_move', crane(0), crane(1), db=-19, range=34, sub='A crane moves')

def vent_open(kind):
    def fn(r):   # latch springs, dry hinge climbs, the hanging cover claps against its frame and flaps out
        y = buf(1.); hinge = (.3, .22, .36)[kind]; put(y, pk(mix(strike(r, 'steel', 980, .09, .7, ring=.12), strike(r, 'sheet', 520, .16, .6, ring=.4)), -1), 0); put(y, pk(strike(r, 'steel', 1240, .06, .5, ring=.1), -10), .035)
        m = N(hinge); q = curve(m, (0, 95), (.4, 170 + 40 * kind), (1, 310)); sq = modes(stickslip(r, hinge, q, .3, 4200) * hump(m, .65, 1.2), 610, 'sheet', 26, r=r, count=6); put(y, pk(lp(sq, 3200), -5), .06); t, g = .08 + hinge, 0.
        for i in range((4, 3, 5)[kind]): put(y, pk(mix(strike(r, 'sheet', 205 * (1 + .04 * i), .38, .8, ring=.8), lp(strike(r, 'can', 480, .08, .6), 2500) * .5, thud(r, 105, .12, 1.4, .08) * .4), g), t); t += .135 * .78 ** i * r.uniform(.9, 1.1); g -= 6.5
        return place(r, y, 'duct', .22, .35)
    return fn
def vent_close(kind):
    def fn(r):   # the cover comes home first: flat heavy slap and the duct booming behind it; two dogs latch after it
        y = buf(.7); put(y, pk(mix(strike(r, 'sheet', 128, .5, 1.1, ring=.9), thud(r, 72, .25, 1.9, .16) * 1.1, lp(white(r, N(.05)), 1500) * decay(N(.05), .03) * .7), 0), 0); t = (.13, .1, .17)[kind]
        for i in range(2): put(y, pk(mix(clonk(r, 400 - 60 * i, .1, 2600, .2), strike(r, 'steel', 760 - 90 * i, .07, .5, ring=.1) * .5), -7 - 2 * i), t + i * (.07, .11, .05)[kind])
        if kind != 1: put(y, pk(lp(strike(r, 'sheet', 150, .2, .5, ring=.5), 900), -11), .055)
        return place(r, lp(y, 4200), 'duct', .3, .45)
    return fn
S('vent_open', *[vent_open(k) for k in range(3)], db=-19, range=28, sub='A vent grate opens')
S('vent_close', *[vent_close(k) for k in range(3)], db=-20, range=28, sub='A vent grate shuts')

def overhead(f, gap, flex, toe):
    def fn(r):   # heard from under the plate: the panel gives, no sole, a little grit coming off
        y = mix(thud(r, 66, .2, 1.4, .13, .5), strike(r, 'iron', f, .32, .6, ring=.8) * .5, at(mix(thud(r, 82, .14, 1.3, .08), strike(r, 'iron', f * 1.12, .2, .4, ring=.6) * .4) * toe, gap))
        if flex: y = mix(y, at(lp(strike(r, 'sheet', 210, .12, .5, ring=.5), 700) * .35, flex))
        return lp(lp(y, 620), 1100)[:N(.42)]
    return fn
S('step_overhead', overhead(92, .075, 0, .5), overhead(101, .09, .13, .4), overhead(86, .06, 0, .7), overhead(96, .11, .19, .55), overhead(90, .08, .1, .3), db=-31, range=18, sub='Footsteps overhead')

# ---------------------------------------------------------------- the ship itself: rare, far, never the same shape twice
def X(name, sub, db, *fns, range=48, cap=7.): takes('ship.' + name, *fns, cap=cap, db=db, range=range, sub=sub)
def bend(r, sec, f0, rate, env, mat='iron', q=30, soft=1600, count=8):
    """Loaded metal: slip rate and swelling given as curves, so that every groan has its own gesture."""
    n = N(sec); return unit(modes(stickslip(r, sec, curve(n, *rate), .28, soft) * curve(n, *env), f0, mat, q, r=r, count=count))
def subs(sec, f, env): n = N(sec); return sine(curve(n, *f), n) * curve(n, *env)

def groan_fall(r): return away(r, mix(bend(r, 3.6, 88, [(0, 62), (.3, 74), (1, 19)], [(0, 0), (.12, .7), (.4, 1), (1, 0)]), subs(3.6, [(0, 52), (1, 37)], [(0, 0), (.35, .2), (1, 0)])), 620, 'hull', .6)
def groan_answer(r): return away(r, mix(bend(r, 1.5, 96, [(0, 30), (.6, 55), (1, 48)], [(0, 0), (.3, 1), (1, 0)]), at(bend(r, 2.4, 83, [(0, 44), (1, 24)], [(0, 0), (.15, 1), (.5, .5), (1, 0)]) * .8, 2.1), at(subs(2.2, [(0, 44), (1, 36)], [(0, 0), (.3, .2), (1, 0)]), 2.1)), 560, 'hull', .65)
def groan_break(r):   # creak winds up slip by slip until something lets go
    c = bend(r, 2.6, 118, [(0, 5), (.5, 11), (.85, 34), (1, 60)], [(0, .35), (.8, .8), (1, 1)], q=20, soft=2200); return away(r, mix(c * 1.1, at(mix(thud(r, 44, .9, 2.2, .6) * .7, strike(r, 'iron', 66, 1.2, .8, ring=1.8) * .8), 2.62), at(bend(r, 1.1, 74, [(0, 40), (1, 12)], [(0, .8), (1, 0)]) * .3, 2.8)), 760, 'hull', .5)
def groan_rise(r):   # two plates bowed against each other, beating as they climb
    n = N(4.2); e = hump(n, .7, 1.4); a = sum(saw(f * curve(n, (0, 1), (.7, 1.16), (1, 1.1)) * 1.45 * (1 + .004 * wander(r, n, 5, -1, 1)), n, 1.5, 12) * g for f, g in ((58, 1), (59.7, .9), (87.6, .5))); return away(r, modes(a * e * turb(r, n, 14, .4), 118, 'iron', 9, r=r, count=7), 480, 'hull', .55)
def groan_deep(r):   # nearly only pressure, with rivets ticking through it
    y = mix(bend(r, 4.6, 74, [(0, 14), (.5, 27), (1, 11)], [(0, 0), (.45, 1), (1, 0)], q=40, soft=700), subs(4.6, [(0, 34), (.5, 41), (1, 33)], [(0, 0), (.5, .3), (1, 0)])); [put(y, clonk(r, r.uniform(210, 330), .3, 900, .6), t, r.uniform(.15, .4)) for t in (1.1, 1.9, 2.05, 3.2)]; return away(r, y, 800, 'hull', .6)
X('groan', 'The hull groans', -27, groan_fall, groan_answer, groan_break, groan_rise, groan_deep)

def pipe_run(r, f, hits, tone0=1500, tone1=350, wet=.5):
    """A knock running along a pipe: each clamp it passes is further off, darker and later than the last."""
    y = buf(5.)
    for i, (t, g) in enumerate(hits):
        k = i / max(1, len(hits) - 1); x = mix(strike(r, 'steel', f * (1 - .05 * k) * r.uniform(.99, 1.01), 1.1, .7, ring=.75) * .7, strike(r, 'iron', f * .52, .5, .6, ring=.6) * .6, thud(r, f * .3, .2, 1.4, .12) * .5); put(y, lp(x, tone0 * (tone1 / tone0) ** k), t, g)
    return onset(place(r, y, 'far', wet), 6)
X('knock', 'A pipe knocks far away', -29,
  lambda r: pipe_run(r, 236, [(0, 1), (.21, .55), (.47, .4), (.79, .27), (1.18, .18), (1.64, .12)], wet=.3),
  lambda r: pipe_run(r, 182, [(0, .8), (.11, 1), (1.9, .35), (2.03, .3)], 900, 420, .4),
  lambda r: onset(mix(pipe_run(r, 311, [(0, 1), (.8, .5)], 1200, 700, .35), at(pipe_run(r, 204, [(0, .8), (.17, .5), (2.1, .3)], 700, 400, .45) * .8, .56)), 6),
  lambda r: pipe_run(r, 148, [(0, 1)], 760, 760, .5),
  lambda r: pipe_run(r, 268, [(0, 1), (.075, .7), (.145, .8), (.23, .5), (.34, .4), (1.35, .3), (1.41, .2)], 1100, 400, .3))

def rumble_pass(r): n = N(5.4); e = hump(n, .4, 1.6); return away(r, mix(lp(white(r, n), 95) * 3 * e * turb(r, n, 5, .6), bp(white(r, n), 95, 260, 1) * e ** 2 * 2.2 * turb(r, n, 9, .7), subs(5.4, [(0, 38), (.4, 47), (1, 34)], [(0, 0), (.4, .7), (1, 0)])), 420, 'hull', .4)
def rumble_drop(r): return away(r, mix(thud(r, 39, 1.4, 2.4, 1., .8) * 1.4, at(thud(r, 46, .8, 1.6, .5), .31) * .55, at(lp(white(r, N(3.2)), 130) * decay(N(3.2), 3., .05) * 1.6, .05), at(lp(scatter(r, lambda: strike(r, 'sheet', r.uniform(120, 260), .3, .4), 1.6, 12, 1.5), 500) * .3, .4)), 520, 'hull', .5)
def rumble_burn(r):   # trim engines: on, steady, cut, and the structure lets go of the thrust
    n = N(3.4); e = adsr(n, .25, .12); return away(r, mix(lp(white(r, n), 140, 3) * 3 * e * (1 + .3 * sine(8.5, n)), sine(57, n) * e * .4 + sine(114.6, n) * e * .25, at(bend(r, 1.6, 84, [(0, 38), (1, 9)], [(0, 1), (1, 0)]) * .6, 3.38)), 380, 'hull', .35)
def rumble_tremor(r): n = N(4.6); g = (.5 + .5 * sine(curve(n, (0, 6.5), (1, 3.2)), n)) ** 2 * curve(n, (0, .3), (.15, 1), (1, 0)); return away(r, mix(lp(white(r, n), 110) * 3 * g, lp(modes(white(r, n) * g ** 2, 130, 'sheet', 14, r=r, count=5), 520) * .15, subs(4.6, [(0, 43), (1, 38)], [(0, .2), (.2, .6), (1, 0)]) * g), 520, 'hull', .4)
X('rumble', 'The station rumbles', -27, rumble_pass, rumble_drop, rumble_burn, rumble_tremor)

def flowing(r, sec, f, env, bub=30, q=9):
    n = N(sec); c = curve(n, *f); w = white(r, n) * curve(n, *env) * turb(r, n, 11, .6); y = np.zeros(n); g = np.linspace(0, 1, 7)
    for k in range(7): m = np.interp(k / 6, g, np.interp(np.linspace(0, 1, 7), np.linspace(0, 1, n), c)); y += (reso(w, m, q) + .5 * reso(w, m * 2.1, q)) * np.clip(1 - np.abs(np.linspace(0, 6, n) - k), 0, 1)
    b = buf(sec); e = curve(n, *env)
    for _ in range(int(bub * sec)): t = r.uniform(0, sec * .95); put(b, bubble(r, c[N(t)] * r.uniform(.7, 1.8), r.uniform(.04, .11)), t, r.uniform(.1, 1) ** 2 * e[N(t)])
    return unit(y) * .6 + unit(b) * .7
X('pipe', 'Water moves in the pipes', -30,
  lambda r: away(r, flowing(r, 4.4, [(0, 170), (.5, 260), (1, 420)], [(0, 0), (.2, 1), (.7, .7), (1, 0)]), 900, 'duct', .4),   # a riser fills
  lambda r: away(r, mix(flowing(r, 3.2, [(0, 480), (1, 160)], [(0, 1), (.4, .6), (1, 0)], 45), at(clonk(r, 150, .8, 500, 1.4), 2.9) * .5), 800, 'duct', .45),   # drains, then the trap thumps
  lambda r: away(r, mix(*[at(pk(bubble(r, 120 + 28 * i, .3 - .03 * i), -i * 1.5), t) for i, t in enumerate((0, .34, .6, .8, .95, 1.07, 2.3, 2.52))]), 620, 'hull', .45),   # an air lock works its way up
  lambda r: away(r, mix(clonk(r, 122, 1., 700, 1.2), at(flowing(r, 2.6, [(0, 300), (1, 230)], [(0, 1), (1, 0)], 18), .1) * .5, at(clonk(r, 118, .8, 520, 1.2) * .5, .52), at(clonk(r, 116, .8, 420, 1.2) * .28, 1.02)), 800, 'far', .5),   # water hammer
  lambda r: away(r, scatter(r, lambda: bubble(r, r.choice([240, 325, 410]) * r.uniform(.95, 1.05), .08), 3.8, 26, .75, .1), 760, 'hull', .5))   # a trickle that gives out

def spun(r, sec, f, env, amps=(1, .5, .3, .12), rough=.004, load=.15):
    n = N(sec); c = curve(n, *f) * (1 + rough * wander(r, n, 7, -1, 1)); e = curve(n, *env); return (rotor(sec, c, amps) * (1 + load * sine(c / 23, n)) + reso(white(r, n), float(np.median(c)), 8) * .25) * e
X('whine', 'A distant motor whines', -32,
  lambda r: away(r, mix(spun(r, 5.2, [(0, 130), (.25, 340), (.6, 352), (1, 60)], [(0, .1), (.3, 1), (.6, .9), (1, 0)]), clonk(r, 170, .4, 700, .5) * .7), 850, 'far', .6),
  lambda r: away(r, spun(r, 4.6, [(0, 408), (.5, 372), (1, 118)], [(0, 0), (.08, 1), (.5, .5), (1, 0)], (1, .2, .4), .008) + spun(r, 4.6, [(0, 411), (.5, 377), (1, 121)], [(0, 0), (.08, .8), (.5, .5), (1, 0)], (1, .2)), 800, 'hull', .5),
  lambda r: away(r, mix(*[at(mix(spun(r, s, [(0, a), (.5, b), (1, b)], [(0, 0), (.1, 1), (.85, 1), (1, 0)], (1, .6, .35, .2)), at(clonk(r, 240, .2, 900, .3) * .8, s - .02)), t) for t, s, a, b in ((0, .7, 180, 236), (1., .32, 236, 205), (1.7, .5, 205, 262), (2.45, .18, 262, 250))]), 950, 'far', .55),   # a servo hunting for its mark
  lambda r: away(r, spun(r, 5., [(0, 96), (.7, 101), (1, 84)], [(0, 0), (.4, 1), (1, 0)], (.8, 1, .5, .6, .3, .2), .01, .5), 640, 'hull', .5))

def cooling(r, times, f=(300, 520), dull=1200, mat='iron'): y = buf(max(times) + 1.); [put(y, mix(lp(strike(r, mat, r.uniform(*f), .35, .5, ring=.5), dull), thud(r, r.uniform(110, 150), .1, 1.4, .06) * .4), t, r.uniform(.25, 1) * (.9 ** i)) for i, t in enumerate(times)]; return y
X('settle', 'Metal settles', -31,
  lambda r: away(r, cooling(r, [0, .16, .37, .66, 1.05, 1.6, 2.4, 3.5]), 1300, 'hull', .4),   # cooling: each tick later than the last
  lambda r: away(r, mix(strike(r, 'sheet', 92, 1., .9, ring=1.6), thud(r, 58, .5, 1.8, .35), at(bend(r, 1.3, 104, [(0, 22), (1, 7)], [(0, .8), (1, 0)], q=18) * .35, .5)), 700, 'hull', .55),   # a panel pops through
  lambda r: away(r, mix(lp(noise(r, 1.8, 130, 420, 2) * curve(N(1.8), (0, 1), (.3, .5), (1, 0)), 520), at(cooling(r, [0, .4, .52], (180, 260), 800), 1.5) * .7, thud(r, 62, .5, 1.7, .3) * .8), 900, 'far', .6),   # pressure evens out, a seal seats
  lambda r: away(r, mix(cooling(r, [0, .09, .15, .9, .97, 2.2], (420, 640), 1500, 'laminate'), at(clonk(r, 78, .9, 420, 1.6), 2.6) * .8), 1200, 'hull', .5),
  lambda r: away(r, mix(bend(r, 2.4, 152, [(0, 9), (.3, 4), (.7, 7), (1, 2.5)], [(0, 1), (.6, .7), (1, .3)], q=14, soft=2600), at(thud(r, 70, .4, 1.6, .25) * .4, 2.5)), 1100, 'far', .5))

def bank(r, times, big=(), hum_at=None):
    y = buf(5.)
    for i, t in enumerate(times): x = mix(strike(r, 'laminate', (560, 640, 500, 720)[i % 4] * r.uniform(.98, 1.02), .07, .6), at(strike(r, 'plastic', 390, .05, .4) * .5, .011), clonk(r, 230, .12, 900, .3) * .5); put(y, x, t + r.normal(0, .004), r.uniform(.5, 1))
    for t in big: put(y, mix(clonk(r, 128, .6, 900, .8), at(clonk(r, 190, .3, 1100, .4), .05) * .6), t, 1.5)
    if hum_at is not None: m = N(2.4); put(y, lp(saw(100, m, 1.2, 9), 500) * curve(m, (0, 0), (.02, 1), (.5, .5), (1, 0)) * .14, hum_at)
    return y
X('relay', 'Relays click far away', -32,
  lambda r: away(r, bank(r, np.arange(9) * .115, (1.25,)), 1700, 'far', .5),   # a stepping switch runs out, the contactor closes
  lambda r: away(r, bank(r, [0, .07, .4, .47, .54, 1.3, 1.62, 1.69], (), None), 1500, 'corridor', .5, 4.),
  lambda r: away(r, bank(r, [.22, .3, .62, 1.7], (0,), .02), 1400, 'far', .5),   # power taken, hum, then the small ones report
  lambda r: away(r, bank(r, np.cumsum(.05 * 1.17 ** np.arange(14)), ()), 1600, 'far', .55),   # slowing down
  lambda r: away(r, bank(r, [.9, .98, 1.06], (0, .55, 1.9)), 1100, 'hull', .5))

def handler(r, sec, note, f, env, blade=0.):
    n = N(sec); e = curve(n, *env); w = white(r, n) * e; y = tract(w, [(note, 7, 1), (note * 1.98, 9, .6), (note * 3.05, 10, .25)]) * turb(r, n, 4, .25); y = unit(y)
    if blade: c = curve(n, *f); y = y * (1 + blade * sine(c, n)) + rotor(sec, c * 6, [1, .5, .25]) * e * .3
    return y
X('sigh', 'An air handler sighs', -31,
  lambda r: away(r, mix(handler(r, 4.6, 148, [(0, 19), (.3, 15), (1, 2)], [(0, .8), (.15, 1), (.6, .35), (1, 0)], .6), at(clonk(r, 118, .5, 600, .7, 'sheet'), 4.1) * .3), 700, 'hull', .4),   # runs down, damper drops
  lambda r: away(r, mix(clonk(r, 140, .5, 800, .7, 'sheet') * .8, at(handler(r, 3.8, 212, [(0, 3), (.5, 16), (1, 17)], [(0, .1), (.35, 1), (.6, .8), (1, 0)], .4), .12)), 800, 'duct', .4),   # damper opens, flow builds
  lambda r: away(r, mix(handler(r, 2.1, 176, [(0, 21), (1, 12)], [(0, 1), (.2, .6), (1, 0)], .6), at(handler(r, 3., 131, [(0, 10), (1, 17)], [(0, 0), (.1, 1), (1, 0)], .6) * .7, 1.5), *[at(clonk(r, 170, .3, 700, .5, 'sheet') * g, t) for t, g in ((1.42, .5), (1.56, .3), (1.66, .18))]), 640, 'hull', .45),   # flow changes ducts
  lambda r: away(r, handler(r, 5., 97, [(0, 7), (.5, 9), (1, 4)], [(0, 0), (.4, 1), (1, 0)], .8), 520, 'hull', .5))

def district(name, sub, *fns): X(name, sub, -30, *fns, range=64)
def splash(r, sec, k, lo, hi, bias=1.): return scatter(r, lambda: bubble(r, np.exp(r.uniform(np.log(lo), np.log(hi))), r.uniform(.04, .1)), sec, k, bias, .05)
district('hall_far', 'The great hall echoes',
  lambda r: away(r, mix(splash(r, 4., 200, 260, 720) * curve(N(4.), (0, .2), (.35, 1), (1, 0)), at(bubble(r, 150, .3), 1.3) * 2, at(bubble(r, 190, .2), 1.62)), 950, 'hall', .85),   # the basin overflows
  lambda r: away(r, mix(spun(r, 5.2, [(0, 66), (.4, 92), (.6, 90), (1, 58)], [(0, 0), (.5, 1), (1, 0)], (1, .8, .5, .4, .2)), *[at(clonk(r, 145, .3, 700, .5) * .35 * np.sin(np.pi * (t + .4) / 5.2), t) for t in (.6, 1.5, 2.2, 2.8, 3.5, 4.4)]), 640, 'hall', .7),   # something heavy glides along the beam
  lambda r: away(r, mix(strike(r, 'glass', 236, 2., .5, ring=2.2) * .4, thud(r, 52, .9, 1.7, .6), at(cooling(r, [0, .3, .42, 1.1], (380, 560), 1300), .7) * .35), 1000, 'hall', .85),   # the roof panes take up the cold
  lambda r: away(r, mix(lp(saw(100, N(1.4), .9, 12), 900) * curve(N(1.4), (0, 1), (.1, .4), (.9, .3), (1, 0)) * .15, clonk(r, 320, .2, 1500, .4), at(clonk(r, 260, .2, 1300, .4), 1.4) * .8, at(thud(r, 60, .5, 1.5, .3), 1.41) * .5), 1300, 'hall', .85))   # a bank of lamps drops out
def slab(r, f=62): return mix(thud(r, 42, 1., 2.3, .6, .6), strike(r, 'iron', f, 1.3, 1, ring=1.6) * .8, at(lp(scatter(r, lambda: strike(r, 'sheet', r.uniform(150, 420), .2, .7), .6, 14, 1.6), 1100), .03) * .4)
district('works_far', 'Machines work far away',
  lambda r: away(r, mix(slab(r), at(spun(r, 1.7, [(0, 60), (.3, 104), (1, 96)], [(0, 0), (.1, 1), (.9, .8), (1, 0)], (1, .7, .6, .4)) * .22, .9), at(clonk(r, 120, .5, 600, .8), 2.6) * .4), 560, 'far', .7),   # a press cycles
  lambda r: away(r, mix(*[at(clonk(r, r.uniform(170, 260), .5, 1000, .8, 'steel') * g, t) for t, g in zip(np.cumsum(.32 * .86 ** np.arange(13)) - .32, np.linspace(.35, 1, 13))], at(slab(r, 80) * .9, 2.25)), 700, 'hall', .7),   # a chain runs out and lands
  lambda r: away(r, mix(*[at(mix(unit(modes(stickslip(r, .8, curve(N(.8), (0, 24), (1, 62)), .2, 1400) * hump(N(.8), .8), 156, 'iron', 14, r=r, count=5)), *[at(clonk(r, 290, .15, 1100, .3) * .5, .8 + .06 * i) for i in range(4)]) * g, t) for t, g in ((0, .7), (1.5, 1), (2.9, .6))]), 480, 'hull', .5),   # an engine turned over by hand
  lambda r: away(r, mix(clonk(r, 150, .5, 900, .6), at(spun(r, 4.4, [(0, 20), (.35, 74), (.75, 78), (1, 40)], [(0, .3), (.3, 1), (.75, .8), (1, 0)], (.6, 1, .7, .6, .4, .3), .01, .5), .1) * .6), 520, 'far', .6),
  lambda r: away(r, mix(slab(r, 88) * .7, at(slab(r, 70), 1.15), at(lp(noise(r, 1.6, 130, 700), 700) * decay(N(1.6), 1.4, .02) * 1.4, 1.5)), 600, 'hull', .6))   # two loads set down, air let off
def field(r, sec, f, pulses, env):
    n = N(sec); t = np.linspace(0, 1, n); a = sum(np.exp(-((t - p) / w) ** 2) * g for p, w, g in pulses); return (rotor(sec, f * (1 + .05 * a), [.8, 1, .6, .5, .2, .15]) + lp(white(r, n), 170) * 1.5) * a * curve(n, *env)
district('reactor_far', 'The reactor surges far away',
  lambda r: away(r, field(r, 5.4, 46, [(.15, .07, .5), (.38, .08, .8), (.6, .08, 1), (.82, .07, .5)], [(0, 1), (1, 1)]), 520, 'hull', .5),   # rings gather speed and pass
  lambda r: away(r, mix(field(r, 3., 57, [(.2, .3, 1)], [(0, 1), (.7, .6), (1, 0)]), at(slab(r, 54) * 1.2, 2.7)), 480, 'hull', .55),   # field drops, the vessel seats
  lambda r: away(r, mix(*[at(mix(clonk(r, 168, .5, 900, .7), at(clonk(r, 131, .6, 700, 1.), .14) * .8, at(rotor(.6, 78, [1, .6, .4, .3]) * hump(N(.6)) * .35, .2)) * g, t) for t, g in ((0, 1), (1.05, .85), (2.1, .7), (3.15, .5))], subs(5., [(0, 76), (1, 57)], [(0, .15), (.3, .15), (1, 0)])), 700, 'hull', .55),   # control rods stepping in
  lambda r: away(r, field(r, 5., 52, [(.45, .3, 1)], [(0, 0), (.2, 1), (1, 0)]) * (1 + .5 * sine(curve(N(5.), (0, 9), (1, 2.5)), N(5.))), 560, 'hull', .45))   # an instability that calms down
district('wet_far', 'Water runs far away',
  lambda r: away(r, mix(*[at(bubble(r, f, .34) * g, t) for t, f, g in ((0, 96, 1), (.42, 118, .8), (.7, 150, .6), (1.6, 104, .7))], at(splash(r, 2., 60, 200, 520, 1.7), .5) * .4), 640, 'hull', .55),   # a tank gulps
  lambda r: away(r, mix(clonk(r, 210, .3, 900, .4) * .6, at(lp(noise(r, 3.2, 260, 820) * curve(N(3.2), (0, 0), (.06, 1), (.75, .8), (.82, .15), (1, 0)) * turb(r, N(3.2), 16, .5), 900), .08), at(splash(r, 1.8, 40, 320, 800, 1.6), 2.6) * .7), 900, 'far', .6),   # the irrigation comes on and drips off
  lambda r: away(r, mix(*[at(mix(thud(r, 84, .2, 1.4, .12), bubble(r, 210, .16) * .6) * g, t) for t, g in ((0, .5), (.38, .6), (.76, .7), (1.14, .8), (1.52, .9))], at(flowing(r, 2.6, [(0, 200), (1, 300)], [(0, 0), (.15, 1), (1, 0)], 35), 1.6) * .8), 760, 'far', .55),   # a pump primes itself
  lambda r: away(r, scatter(r, lambda: mix(bubble(r, r.choice([290, 380, 470, 610]) * r.uniform(.97, 1.03), .09), at(bubble(r, 700, .04) * .3, .05)), 4.4, 15, 1.1, .2), 1000, 'hall', .85))   # a few drops in a big tank room
