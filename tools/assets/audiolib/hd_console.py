"""Studio versions of jobs, menu keys, the shuttle lounge and the station chime. Station: relays, solenoids, worn tape tones,
real mechanics. Lounge: warm materials and an original chip voice. Levels, ranges and subtitles come from the first recipes."""
from studio import *
from human import R, add, cloth
import machines, lobby   # their entries hold the level, range and subtitle that these recipes inherit

def reg(name, fn, dur, var, **o):
    k = R.get(name, {}); add(name, fn, **{**dict(db=k.get('db', -24), range=k.get('range', 16), sub=k.get('sub')), **o, 'dur': dur, 'var': var, 'hd': True})
J = lambda name, dur, var, fn, **o: reg('task.' + name, fn, dur, var, **o)
B = lambda name, dur, var, fn, **o: reg('lobby.' + name, fn, dur, var, **o)

# ---------------------------------------------------------------- the workshop: parts every machine is built from
def mix(d, *parts):
    """Layers as (sound, at, peak gain). Every layer is normalised first, so gains read like faders."""
    y = buf(d)
    for x, at, g in parts: put(y, unit(x), at, g)
    return y
def j(r, v, p=.1): return v * r.uniform(1 - p, 1 + p)
def exp(sec, t60, a=.001): return decay(N(sec), t60, a)
def box(x, lo=240, hi=4300, k=1.5):
    """An old panel loudspeaker: narrow, honky, slightly overdriven."""
    y = bp(x, lo, hi, 1); return sat(y + reso(y, 720, 2.5) * .5 + reso(y, 1900, 3.5) * .3, k)
def worn(r, f, sec, a=.004, rel=.06, wow=.005, tilt=1.7, k=9, sag=.02, rough=.25):
    """A tone from a tired oscillator on worn tape: harmonics, a beating twin, pitch settling from below, uneven level."""
    n = N(sec); t = T(n); g = np.broadcast_to(np.asarray(f, float), n) * (1 - sag * np.exp(-t * 70)) * (1 + wow * wander(r, n, 5, -1, 1) + wow * .35 * np.sin(2 * np.pi * r.uniform(7, 10) * t + r.uniform(0, 6)))
    y = saw(g, n, tilt, k) + .35 * sine(g * 1.0037, n, r.uniform(0, 6)) + .12 * sine(g * .5, n)
    return y * adsr(n, a, rel) * (1 - rough + rough * wander(r, n, 28)) + bp(white(r, n), 700, 4500, 1) * .02 * adsr(n, a, rel)
def relay(r, f=2300, sec=.1, heavy=.6):
    """Armature strikes, contacts bounce, the frame answers."""
    y = buf(sec); f = j(r, f); put(y, strike(r, 'steel', f, .05, 1, ring=.07), 0, .8); put(y, strike(r, 'plastic', f * .3, .06, .8), 0, .7); put(y, strike(r, 'iron', f * .14, .08, .7, ring=.16), .001, heavy)
    t = 0.
    for i in range(r.integers(2, 4)): t += r.uniform(.003, .008); put(y, strike(r, 'steel', f * r.uniform(1.05, 1.5), .02, .6, ring=.04), t, .35 / (i + 1))
    return lp(y, 7500)
def solenoid(r, f=150, sec=.35, spring=.12):
    """A plunger thrown into its stop: weight, iron, relay snap and a spring."""
    y = buf(sec); put(y, thud(r, f * .5, min(.25, sec), 1.9, .15, .6), .002); put(y, strike(r, 'iron', f, sec, 1, ring=.55), .003, .9); put(y, relay(r, f * 12), 0, .5)
    if spring: put(y, unit(pluck(r, f * r.uniform(3.4, 4.2), min(.25, sec), .9, .5)), .012, spring)
    return y
def rub(r, sec, lo=400, hi=2600, rate=90, body=None, peak=.5):
    """Two surfaces dragging: grain noise ridden by stick-slip, optionally singing through a body (material, Hz)."""
    n = N(sec); s = stickslip(r, sec, rate, .4, 5000); e = hump(n, peak, .9); y = bp(white(r, n), lo, hi, 1) * (.2 + 1.2 * unit(envelope(s, .001, .012))) * e
    return unit(y) + (unit(modes(s * e, body[1], body[0], 18, r=r, count=6)) * .7 if body else 0)
def motor(r, sec, f, teeth=6, body=260, load=.3, a=.04, rel=.08):
    """Electric motor and gears; f is shaft speed in Hz, a number or a curve."""
    n = N(sec); f = np.broadcast_to(np.asarray(f, float), n) * (1 + .015 * wander(r, n, 14, -1, 1)); g = stickslip(r, sec, f * teeth, .05, 5000)
    y = unit(modes(g, body, 'iron', 9, r=r, count=6)) * .7 + unit(saw(f * 2, n, 1.3, 18)) * .55 + unit(bp(white(r, n), 700, 3200, 1) * (1 + .7 * sine(f, n))) * load; return y * adsr(n, a, rel)
def mains(r, sec, f=50, a=.05, rel=.2, buzz=1.): n = N(sec); y = sine(f, n) + .8 * sine(2 * f, n, 1) + unit(saw(2 * f, n, 1.1 / buzz, 24)) * .5; return y * adsr(n, a, rel) * (.85 + .15 * wander(r, n, 9))
def gas(r, sec, lo, hi, t60, a=.002, spit=.4): n = N(sec); return bp(white(r, n), lo, hi, 1) * decay(n, t60, a) * (1 - spit + spit * wander(r, n, 45))
def gurgle(r, sec, lo=300, hi=1700, dens=70, turb=.25, fill=None, shape=None):
    """Liquid: bubbles of all sizes in clumps, broken water, and the air column of the vessel moving as it fills."""
    n = N(sec); w = wander(r, n, 11); y = np.zeros(n)
    for _ in range(int(dens * sec)):
        t = r.uniform(0, 1); f = lo * (hi / lo) ** r.uniform(0, 1)
        if r.random() < .25 + w[int(t * (n - 1))]: put(y, bubble(r, f, r.uniform(.4, 1.1) * 28 / f ** .9 + .008), t * sec * .97, r.uniform(.15, 1) * (lo / f) ** .35)
    y = unit(y) + unit(bp(white(r, n), 500, 3800, 1) * w ** 1.5) * turb
    if fill: g = np.geomspace(*fill, n) * (1 + .05 * wander(r, n, 40, -1, 1)); y = y + sine(g, n) * wander(r, n, 45) * .35 + sine(g * 2.7, n) * wander(r, n, 50) * .1
    return y * (hump(n, .3, .8) if shape is None else shape)
def drops(r, sec, count, lo=700, hi=2200, bias=.7):
    y = buf(sec)
    for _ in range(count): f = r.uniform(lo, hi); t = sec * .9 * r.uniform(0, 1) ** bias; put(y, strike(r, 'laminate', f * 2.2, .02, .5), t, .2); put(y, bubble(r, f, .035), t + .004, r.uniform(.4, 1))
    return y
def crumbs(r, sec, count, mat, lo, hi, size=.04, bias=1.8, ring=.6): return scatter(r, lambda: strike(r, mat, r.uniform(lo, hi), size, r.uniform(.3, .9), ring=ring), sec, count, bias, .08)
def snap(r, sec=.03): n = N(sec); y = white(r, n) * decay(n, .012, .0002); y[:N(.0012)] += np.linspace(2.5, -2, N(.0012)); return lp(y, 9000)
def fry(r, sec, rate=110, lo=1200, hi=7500):
    """Fat and embers: pops of different sizes, no steady hiss."""
    n = N(sec); y = crackle(r, sec, rate, lo, hi) * (.3 + .7 * wander(r, n, 9))
    for _ in range(int(sec * 16)): m = N(r.uniform(.004, .014)); put(y, bp(white(r, m), 700, r.uniform(2500, 6500), 1) * decay(m, m / FS), r.uniform(0, sec * .95), r.uniform(.5, 2.2))
    return y
def arcing(r, sec, f=100):
    """Current jumping a gap: ragged bursts locked to the mains, with a body."""
    n = N(sec); gate = (sine(f, n, r.uniform(0, 6)) > .1 + .5 * wander(r, n, 40)) * (wander(r, n, 24) > .33); return bp(white(r, n), 900, 6500, 1) * lp(gate * 1., 1500, 1) + unit(saw(f, n, .7, 40)) * lp(gate * 1., 400, 1) * .7 + crackle(r, sec, 160, 1200, 7000) * .5
def bar(r, f, sec, t60=1., hit=1.):
    """A solenoid striker on a tuned bar, picked up by a panel loudspeaker."""
    n = N(sec); y = sum(a * sine(f * k * (1 + r.normal(0, .0015)), n, r.uniform(0, 6)) * decay(n, t60 * d) for k, a, d in ((1, 1, 1), (1.004, .4, .9), (2.0, .3, .5), (2.76, .3, .3), (5.4, .14, .12)))
    return y + np.pad(relay(r, 1700), (0, n))[:n] * .35 * hit
def tapewarp(r, x, wow=.006, end=0.):
    """Wow for a finished sound; end < 0 lets the motor sag at the end. Same length."""
    n = len(x); w = 1 + wow * wander(r, n, 3.2, -1, 1) + end * np.linspace(0, 1, n) ** 5; t = np.cumsum(w); return np.interp(t - t[0], np.arange(n), x, right=0)
def tail(r, x, where='room', wet=None, sec=None): return place(r, x, where, wet, sec)

# ---------------------------------------------------------------- jobs: fluids and the analyzer
def pour(r, d):
    k = r.uniform(.85, 1.2); return mix(d, (relay(r, 1500), 0, .3), (gurgle(r, d * .72, 420 * k, 1900, 95, .3, (620 * k, 1250 * k)), .008, 1), (drops(r, d * .4, r.integers(2, 5), 900, 1900), d * .58, .45), (strike(r, 'glass', 1500 * k, .15, .3, ring=.3), .02, .1))
J('pour', .42, 5, pour)
def flush(r, d):
    n = N(d * .7); glug = buf(d * .45); t = 0.
    while t < d * .4: put(glug, bubble(r, r.uniform(120, 260), .09), t, r.uniform(.6, 1)); put(glug, bubble(r, r.uniform(300, 600), .04), t + .03, .4); t += .035 + t * .35 * r.uniform(.8, 1.3)
    pipe = modes(white(r, n) * hump(n, .2, 1), 118, 'sheet', 14, r=r, count=6)
    return mix(d, (solenoid(r, 190, .2, 0), 0, .7), (gurgle(r, d * .75, 170, 800, 80, .35, (430, 150), hump(N(d * .75), .2, .8)), .02, 1), (pipe, .02, .35), (glug, d * .5, .7))
J('flush', 1.05, 3, flush)
def bottle(r, d):
    k = r.uniform(.92, 1.1); c = d * r.uniform(.66, .72); return mix(d, (strike(r, 'glass', 1350 * k, .2, .5, ring=.35), 0, .4), (gurgle(r, d * .55, 450, 1700, 100, .2, (480 * k, 1500 * k)), .02, .8), (rub(r, .07, 500, 2200, 260, ('rubber', 520)), c - .06, .4), (lp(thud(r, 300, .1, 1.7, .05), 1800), c, .9), (strike(r, 'glass', 1720 * k, .2, .6, ring=.3), c + .003, .35))
J('bottle', .62, 3, bottle)
def scan(r, d):
    n = N(d - .2); f = 24 * (1 + 1.6 * hump(n, .55, 1.2)); step = stickslip(r, d - .2, f, .03, 6000); steps = modes(step, 420, 'iron', 8, r=r, count=5)
    sweep = worn(r, np.interp(np.linspace(0, 1, n), [0, .5, .8, 1], [196, 262, 392, 415]), d - .2, .25, .3, .008, 1.3, 14); chat = buf(d - .4)
    for t in np.cumsum(r.exponential(.045, 60)):
        if .3 < t < d - .5: put(chat, relay(r, 3200, .05, .2), t, r.uniform(.2, 1))
    return mix(d, (relay(r, 1700), 0, .8), (mains(r, d - .1, 50, .12, .2), .03, .3), (steps, .1, .55), (box(sweep, 180, 2600), .1, .55), (chat, 0, .3), (rub(r, d - .3, 900, 3400, 40), .12, .12), (solenoid(r, 230, .22), d - .24, .75))
J('scan', 2.0, 2, scan)
def chime(r, d): g = r.uniform(.12, .14); y = mix(d, (bar(r, 698.5, d, .7), 0, .85), (bar(r, 1046.5, d - g, .8), g, 1), (worn(r, 349.2, d * .5, .01, .3), 0, .18)); return mix(d + .1, (tapewarp(r, box(y, 260, 5000, 1.3), .004), 0, 1), (solenoid(r, 260, .15, 0), 0, .25))
J('chime', .85, 2, chime)
def tube(r, d):
    n = N(d * .72); run = buf(d * .72); t = .04; gap = .075
    while t < d * .62: put(run, strike(r, 'sheet', r.uniform(210, 330), .09, .7, ring=.5), t, .4 + .6 * t / d); t += gap * r.uniform(.6, 1.3); gap *= .93
    e = hump(n, .42, 1); wind = sum(unit(bp(white(r, n), f * .8, f * 1.25, 1) * np.clip(e - q, 0, 1)) for f, q in ((260, 0), (520, .15), (1050, .4), (2000, .65))); body = modes(wind, 95, 'sheet', 20, r=r, count=5)
    return mix(d, (relay(r, 1300), 0, .8), (lp(thud(r, 95, .18, 2.2, .1, 1), 900), .012, .7), (wind, .02, .75), (body, .02, .5), (run, .04, .45), (solenoid(r, 170, .3), d * .74, 1), (gas(r, .2, 900, 4500, .16), d * .76, .3))
J('tube', 1.05, 2, tube)

# ---------------------------------------------------------------- jobs: verdicts
def buzzer(r, d):
    y = buf(d); f = j(r, 104, .02); w = d * .4
    for i in range(2):
        n = N(w); hit = modes(stickslip(r, w, f, .02, 7000), 310, 'sheet', 7, r=r, count=9); z = unit(hit) + unit(saw(f, n, .75, 34)) * .8 + unit(saw(f * 1.414, n, 1, 16)) * .3; put(y, unit(z) * adsr(n, .002, .025) * curve(n, (0, 1), (.15, .8), (1, .75)), i * d * .5, 1)
    return mix(d + .05, (sat(lp(y, 3400, 2), 2.2), 0, 1), (relay(r, 1500), 0, .8), (relay(r, 1300), d * .5, .6), (relay(r, 1900), d * .9, .25))
J('buzzer', .5, 2, buzzer)
def complete(r, d):
    notes = ((0, 293.7), (.15, 440), (.3, 659.3), (.47, 740)); y = buf(d)   # D A E F sharp: resolved, but with an open ninth in it
    for i, (t, f) in enumerate(notes): t = t * r.uniform(.97, 1.03); put(y, bar(r, f, d - t, 1.7 - .1 * i, .6), t, .8 + .07 * i); put(y, worn(r, f / 2 if i == 0 else f, d - t, .03, d * .55, .006, 2.2, 6), t, .28)
    y = tapewarp(r, box(y, 130, 5200, 1.25), .005, -.05); return fade(tail(r, mix(d, (solenoid(r, 105, .5), 0, .65), (y, .02, 1), (sine(73.4, N(d * .8)) * hump(N(d * .8), .2, 1), .05, .25), (relay(r, 2100), .52, .3)), 'hall', .16, 1.3)[:N(d + .3)], .001, .5)
J('complete', 2.0, 2, complete)
def charged(r, d):
    y = buf(d)
    for i, f in enumerate((587.3, 740, 987.8)): put(y, unit(worn(r, f, .12 if i < 2 else d - .42, .003, .04 if i < 2 else .2, .004, 1.5)), i * .19, .8 + .1 * i)
    return mix(d, (box(y, 260, 4200), .012, 1), *[(relay(r, 2300 - 300 * i), i * .19, .4) for i in range(3)], (mains(r, .4, 50, .02, .3), .36, .3), (solenoid(r, 240, .2), .39, .5))
J('charged', .8, 2, charged)
def tick_in(r, d): return mix(d, (relay(r, 2600), 0, .55), (solenoid(r, 330, .16), .012, .55), (box(bar(r, 1174.7, d - .02, .5, 0), 300, 6000, 1.1), .016, .85), (sine(587.3, N(.3)) * exp(.3, .2), .016, .3))
J('tick_in', .48, 2, tick_in)
def contact(r, d): n = N(d - .03); return mix(d, (lp(thud(r, 210, .08, 1.3, .05), 1500), 0, .35), (relay(r, 2500, .08, .3), .02, .3), (box(worn(r, curve(n, (0, 523), (.4, 523), (.42, 784), (1, 784)), d - .03, .02, .16, .005, 1.9)), .03, .9), (mains(r, d - .05, 100, .05, .2), .03, .15))
J('contact', .42, 2, contact)
def sequence(r, d):
    y = buf(d); fs = 392 * 2 ** (np.array([0, 3, 5, 7, 10, 12, 15]) / 12); r.shuffle(fs[1:5]); s = (d - .12) / 7
    for i, f in enumerate(fs): put(y, unit(worn(r, f, s * .9, .002, .02, .004, 1.3)), i * s, .6 + .05 * i); put(y, relay(r, r.uniform(2200, 3000), .05, .2), i * s, .3)
    return mix(d, (box(y, 300, 4500), 0, 1), (mains(r, d, 100, .03, .2), 0, .18), (relay(r, 1500), d - .12, .4))
J('sequence', .62, 2, sequence)
J('pad_key', .19, 3, lambda r, d: mix(d, (box(worn(r, 784, d, .002, .09, .003, 1.5, 7, .03), 300, 4500), 0, .9), (relay(r, 1700, .06), 0, .5), (sine(196, N(.1)) * exp(.1, .08), 0, .3)))
def key(r, d): return mix(d, (strike(r, 'plastic', j(r, 620), .05, .8), 0, .6), (thud(r, 180, .05, 1.4, .03), 0, .3), (box(worn(r, 932, .07, .002, .025, .003, 1.4, 6), 400, 4200), .006, .7), (strike(r, 'plastic', j(r, 900), .04, .4), .085, .22))
J('key', .14, 4, key)
def ripe(r, d):   # a sealed bloom opens: wet petals, then the tray's own little signal
    pet = scatter(r, lambda: bp(white(r, N(.03)), 700, 4200, 1) * hump(N(.03), .3, 1), d * .5, 16, .8); y = buf(d)
    for i, f in enumerate((440, 659.3, 880)): put(y, sine(f * (1 + .004 * wander(r, N(d - i * .1), 6, -1, 1)), N(d - i * .1)) * hump(N(d - i * .1), .2, .9), i * .1, .8); put(y, worn(r, f, d - i * .1, .08, .4, .006, 2.4, 4), i * .1, .3)
    return mix(d, (squash(r, .12, 300, 900), 0, .45), (pet, 0, .3), (box(y, 200, 3600, 1.1), .02, .8), (drops(r, d * .5, 3, 900, 1800), d * .35, .18))
def squash(r, d, lo=200, hi=900): n = N(d); return unit(scatter(r, lambda: bubble(r, lo * (hi / lo) ** r.uniform(0, 1), r.uniform(.015, .05)), d, int(70 * d) + 4)) + unit(tract(white(r, n) * wander(r, n, 45) ** 2, [(lo * 1.6, 4, 1), (hi * 1.2, 5, .6)]) * hump(n, .4, .8)) * .6
J('ripe', .95, 2, ripe)
def sparkle(r, d):   # a clean squeak and a glint off the tile
    n = N(.15); f = np.geomspace(620, 1250, n) * r.uniform(.92, 1.08); q = modes(stickslip(r, .15, f, .05, 7000), 1150, 'rubber', 9, r=r, count=3) * hump(n, .5, .8); return mix(d, (q, 0, .65), (bp(white(r, n), 900, 3500, 1) * hump(n), 0, .15), (strike(r, 'glass', 1560, d - .15, .5, ring=.8), .14, .5), (strike(r, 'glass', 2090, d - .2, .4, ring=.6), .2, .3))
J('sparkle', .52, 2, sparkle)

# ---------------------------------------------------------------- jobs: hands, levers, connectors
J('grab', .24, 5, lambda r, d: mix(d, (cloth(r, .16, 2600, 1), 0, .5), (strike(r, r.choice(['plastic', 'can', 'laminate']), r.uniform(380, 700), .1, .6), r.uniform(.012, .035), .9), (thud(r, 150, .08, 1.3, .05), .02, .4), (crumbs(r, .1, 4, 'steel', 1500, 2600, .03, 1, .1), .05, .22)))
def socket(r, d):
    s = d * r.uniform(.36, .42); k = s + r.uniform(.1, .13); y = mix(d, (strike(r, 'iron', 420, .1, .5, ring=.2), 0, .35), (rub(r, s, 350, 1900, np.linspace(50, 130, N(s)), ('iron', 260), .75), .004, .45), (solenoid(r, 135, .35), s, 1), (relay(r, 1200), k, .55), (relay(r, 1800), k + .035, .35), (mains(r, .14, 100, .01, .1), k + .04, .14)); return weight(r, y, 52, .2, .45, s)
J('socket', .62, 3, socket)
J('grip', .24, 4, lambda r, d: mix(d, (lp(strike(r, 'iron', j(r, 270), .16, .4, ring=.35), 1600), .004, .8), (rub(r, d * .8, 250, 1500, r.uniform(30, 70), ('rubber', 210)), 0, .55), (cloth(r, d * .7, 1900, 1), .01, .3)))
def valve(r, d):
    c = r.integers(2, 5); f = np.linspace(r.uniform(45, 70), r.uniform(80, 150), N(d * .85)); y = mix(d, (relay(r, 800, .08), 0, .55), (rub(r, d * .85, 300, 1700, f, ('iron', r.uniform(210, 320)), r.uniform(.35, .7)), .004, .7))
    for i in range(c): put(y, unit(relay(r, r.uniform(750, 1050), .08, 1)), .05 + (d - .14) * i / c * r.uniform(.92, 1.08), r.uniform(.45, .8))
    return y
J('valve', .4, 5, valve)
def unplug(r, d): t = r.uniform(.07, .1); return mix(d, (relay(r, 1500), 0, .8), (rub(r, t, 500, 2600, 160, ('plastic', 420), .7), .01, .5), (lp(thud(r, 230, .1, 2.2, .05), 1800), t, .8), (snap(r, .015), t, r.uniform(.1, .3)), (whoosh(r, .14, 250, 1400, .3), t, .25), (strike(r, 'rubber', j(r, 260), .1, .8), t + r.uniform(.09, .13), .5))
J('unplug', .36, 3, unplug)
def plug(r, d): t = r.uniform(.07, .1); return mix(d, (strike(r, 'plastic', j(r, 430), .08, .6), 0, .45), (rub(r, t, 500, 2400, 200, ('plastic', 380), .8), .004, .45), (solenoid(r, j(r, 260), .22, .08), t, 1), (arcing(r, .03), t - .004, .16), (relay(r, 2000), t + r.uniform(.04, .06), .35))
J('plug', .36, 3, plug)
def lever(r, d):
    t = r.uniform(.21, .25); n = N(t); y = mix(d, (relay(r, 700, .1, 1), 0, .6), (rub(r, t, 250, 1500, np.linspace(26, 75, n), ('iron', 170), .75), .004, .6), (solenoid(r, 92, .5, .15), t, 1), (crumbs(r, .3, 9, 'sheet', 380, 1300, .08), t + .02, .22), (motor(r, d - t - .08, np.geomspace(14, 46, N(d - t - .08)), 7, 210, .3, .08, .2), t + .06, .33)); return weight(r, y, 46, .28, .6, t)
J('lever', 1.0, 2, lever)
def breaker(r, d):
    y = mix(d, (snap(r), 0, .5), (solenoid(r, 78, .55, .1), .004, 1), (strike(r, 'sheet', 190, .4, 1, ring=.8), .006, .4), (arcing(r, .12) * exp(.12, .1), .01, .3), (crumbs(r, .35, 8, 'steel', 700, 1700, .06, 1.6, .15), .05, .15))
    n = N(d - .06); hum = (.3 * sine(50, n) + saw(100, n, .75, 30)) * adsr(n, .03, .5) * curve(n, (0, 1), (.15, .6), (.6, .4), (1, .3)); put(y, unit(lp(sat(hum, 1.6), 1800, 1) - .5 * sine(100, n) * adsr(n, .03, .5)), .06, .3)
    for i in range(3): put(y, unit(solenoid(r, 230 - 30 * i, .2, 0)), .3 + i * r.uniform(.15, .19), .34 - .06 * i)   # the lights of the ring pick up, bank by bank
    return weight(r, punch(sat(y, 1.15), .5), 42, .3, .4)
J('breaker', 1.3, 2, breaker)
def spark(r, d): return mix(d, (snap(r), 0, 1), (thud(r, 95, .16, 2.4, .1, .6), 0, .6), (arcing(r, d * .45) * np.exp(-T(N(d * .45)) * r.uniform(5, 9)), .006, .85), (strike(r, 'sheet', j(r, 330), .3, .8, ring=.6), .002, .3), (relay(r, 900, .1, 1), r.uniform(.1, .2), .4), (crumbs(r, d * .7, r.integers(14, 24), 'stone', 1400, 3600, .02, 1.3), .12, .25), (fry(r, d * .5, 60) * np.linspace(1, 0, N(d * .5)) ** 2, .15, .2))
J('spark', .95, 3, spark)
def power_on(r, d): n = N(d - .02); f = 38 + 14 * np.linspace(0, 1, n) ** .5; y = sweep_lp(saw(f * 2, n, 1, 30), 160, 1500, .6) * curve(n, (0, .2), (.18, 1), (.55, .6), (1, 0)); return weight(r, mix(d, (solenoid(r, 120, .4), 0, .85), (hp(sat(y, 1.7), 150, 1), .02, .6), (sine(f, n) * hump(n, .2, 1), .02, .3), (relay(r, 1900), .16, .25), (relay(r, 2300), r.uniform(.22, .3), .2)), 44, .35, .5)
J('power_on', 1.0, 2, power_on)
def hum(r, d, f0, f1, up):
    n = N(d); f = np.geomspace(f0, f1, n) * (1 + .006 * wander(r, n, 6, -1, 1)); y = saw(f, n, 1.1, 24) + .7 * saw(f * 1.503, n, 1.3, 14) + .5 * sine(f * .5, n); y = sweep_lp(y, *((220, 1500) if up else (1300, 170))) * (.75 + .25 * sine(np.linspace(*((5, 11) if up else (9, 3)), n), n))
    return mix(d, (hp(sat(y, 1.6), 170, 1) * (adsr(n, .05, d * .4) if up else adsr(n, .006, d * .6)), 0, 1), (relay(r, 1100 if up else 700, .1, 1), 0, .3), (modes(white(r, n), f1 * 3, 'iron', 30, r=r, count=4) * hump(n, .6 if up else .25, 1), 0, .15))
J('hum_up', .85, 2, lambda r, d: hum(r, d, 62, 93, True)); J('hum_down', .8, 2, lambda r, d: hum(r, d, 93, 46, False))
def pad_on(r, d): n = N(d - .03); f = np.geomspace(55, 110, n); y = sweep_lp(saw(f, n, 1, 26), 200, 1900) * curve(n, (0, .3), (.45, 1), (1, 0)); return mix(d, (thud(r, 85, .2, 1.6, .12), 0, .7), (relay(r, 1300), .008, .55), (hp(sat(y, 1.5), 180, 1), .03, .6), (box(worn(r, 392, d * .5, .08, .2, .006, 1.8)), d * .42, .3), (relay(r, 2100), d * .42, .25))
J('pad_on', .8, 2, pad_on)
def pad_off(r, d): n = N(d - .01); f = np.geomspace(120, 38, n); return mix(d, (relay(r, 1000, .1, 1), 0, .8), (hp(sat(sweep_lp(saw(f, n, 1, 26), 2200, 160) * adsr(n, .003, d * .7), 1.5), 180, 1), .006, .6), (strike(r, 'iron', 160, .2, .5, ring=.4), d * .6, .22))
J('pad_off', .6, 2, pad_off)

# ---------------------------------------------------------------- jobs: kitchen, plants, cleaning
def wet_slap(r, f=140): return mix(.12, (lp(thud(r, f, .1, 1.4, .07, 1.2), 1300), 0, 1), (squash(r, .08, 300, 1100), .004, .4))
def sizzle(r, d): n = N(d); e = curve(n, (0, .25), (.05, 1), (.3, .7), (1, .0)); return mix(d, (wet_slap(r), 0, .7), (strike(r, 'pan', j(r, 330), .4, .4, ring=.25), .002, .22), (fry(r, d, r.uniform(120, 200)) * e, .012, 1), (bp(white(r, n), 900, 5200, 1) * e * (.3 + .7 * wander(r, n, 17)) ** 1.5, .012, .4), (squash(r, d * .7, 250, 800), .1, .16))
J('sizzle', 1.2, 3, sizzle)
def ding(r, d): return mix(d, (relay(r, 1500), 0, .4), (strike(r, 'steel', 1480, d, .7, spread=.008, ring=.75), .012, .9), (sine(1480, N(d)) * exp(d, .55), .012, .35), (strike(r, 'sheet', 340, .15, .5), .012, .3), (relay(r, 1200), .1, .16))
J('ding', .75, 2, ding)
def burn(r, d): n = N(d); return mix(d, (gas(r, d, 700, 5200, d * .8, .012, .7), 0, .6), (fry(r, d, 90) * adsr(n, .005, d * .6), 0, 1), (lp(white(r, n), 260) * wander(r, n, 12) * adsr(n, .02, d * .6), 0, .35), (strike(r, 'pan', 290, .3, .3, ring=.2), 0, .2))
J('burn', 1.0, 2, burn)
def plate(r, d): t = d * r.uniform(.42, .55); return mix(d, (rub(r, t, 500, 2600, r.uniform(100, 170), ('pan', 480), .35), 0, .8), (wet_slap(r, 170), t, .8), (strike(r, 'ceramic', j(r, 980), .15, .5, ring=1.3), t + .004, .5))
J('plate', .38, 3, plate)
J('stack', .2, 5, lambda r, d: mix(d, (wet_slap(r, r.uniform(130, 210)), 0, 1), (squash(r, .1, 300, 1000), r.uniform(.01, .04), r.uniform(.15, .5)), (crumbs(r, .1, 3, 'card', 700, 1600, .02), .02, .25)))
J('bell', 1.1, 2, lambda r, d: mix(d, (relay(r, 1100, .08, 1), 0, .4), (strike(r, 'steel', 1660, d, .8, spread=.006, ring=1.4), .006, 1), (strike(r, 'steel', 1660 * 1.52, d * .6, .6, spread=.006, ring=.8), .006, .3), (strike(r, 'wood', 240, .1, .7), .008, .4), (relay(r, 1500), r.uniform(.12, .17), .15)))
def bin_(r, d):
    y = mix(d, (strike(r, 'sheet', j(r, 260), .3, .8, ring=.7), 0, .7), (strike(r, 'plastic', 340, .08, .7), .002, .35)); t = .09; g = .35
    while t < d * .55: put(y, unit(strike(r, r.choice(['plastic', 'sheet', 'card']), r.uniform(220, 620), .1, .7)), t, g); t += r.uniform(.05, .1); g *= .9
    return mix(d, (y, 0, 1), (whoosh(r, d * .5, 160, 700, .4), .05, .25), (lp(thud(r, 110, .16, 1.4, .09, 1.2), 900), d * .62, .6), (strike(r, 'sheet', 230, .2, .6, ring=.5), d * .72, .35), (strike(r, 'sheet', 235, .1, .4, ring=.3), d * .84, .15))
J('bin', .7, 4, bin_)
J('feed', .42, 3, lambda r, d: mix(d, (cloth(r, .06, 3000, 1), 0, .4), (crumbs(r, d * .5, 14, 'card', 1500, 3200, .012, 1.2), 0, .4), (scatter(r, lambda: bubble(r, r.uniform(900, 2300), .022), d - .04, 15, 1.2), .035, 1)))
def leaves(r, d): t = d * r.uniform(.5, .66); fr = scatter(r, lambda: bp(white(r, N(.03)), r.uniform(900, 1800), r.uniform(3500, 7000), 1) * hump(N(.03), .25, 1), t, 20, 1.1); return mix(d, (fr, 0, .7), (bounces(r, lambda g: strike(r, 'steel', j(r, 1350), .05, g, ring=.08), .1, .045, 1, 2, .8), t, .7), (strike(r, 'wood', j(r, 760), .05, .8), t + .04, .7), (fr[::-1], t + .05, .22))
J('leaves', .5, 4, leaves)
def scrub(r, d): n = N(d); e = hump(n, r.uniform(.3, .65), .8); br = bp(white(r, n), 450, 3000, 1) * (.2 + unit(envelope(stickslip(r, d, r.uniform(90, 210), .3), .001, .008))) * e; return mix(d, (br, 0, .8), (squash(r, d * .9, 350, 1300), 0, .45), (modes(br, 240, 'ceramic', 6, r=r, count=3), 0, .35))
J('scrub', .32, 6, scrub)
J('filter_out', .66, 2, lambda r, d: mix(d, (relay(r, 900, .1, 1), 0, .7), (rub(r, d * .35, 250, 1300, np.linspace(40, 110, N(d * .35)), ('plastic', 230), .7), .01, .5), (bubble(r, 130, .14), d * .34, 1), (squash(r, .2, 180, 700), d * .33, .7), (drops(r, d * .45, 6, 600, 1500), d * .5, .4)))
J('filter_in', .9, 2, lambda r, d: mix(d, (rub(r, .09, 300, 1500, 90, ('plastic', 250), .8), 0, .4), (solenoid(r, 180, .25), .055, .9), (gurgle(r, d * .8, 220, 1200, 90, .4, (260, 620), curve(N(d * .8), (0, .1), (.12, 1), (.5, .7), (1, 0))), .12, .85), (modes(white(r, N(d * .7)), 140, 'sheet', 16, r=r, count=5) * hump(N(d * .7), .25, 1), .14, .25)))

# ---------------------------------------------------------------- jobs: laboratory, cargo, workshop
J('glass', .27, 5, lambda r, d: mix(d, (strike(r, 'glass', j(r, 1750), d, .5, ring=r.uniform(.4, .7)), 0, .8), (strike(r, 'plastic', j(r, 480), .07, .5), r.uniform(.004, .03), .7), (strike(r, 'glass', j(r, 1950), .1, .3, ring=.25), r.uniform(.04, .09), r.uniform(.15, .45)), (bubble(r, 850, .03), .05, .12)))
def spin(r, d):
    n = N(d); e = curve(n, (0, 0), (.38, 1), (.52, 1), (1, 0)) ** .8; f = 5 + 52 * e; ph = np.cumsum(f) / FS; wob = 1 + .3 * np.sin(2 * np.pi * ph); lev = .12 + .88 * e
    whine = sum(np.sin(2 * np.pi * ph * k + r.uniform(0, 6)) * a for k, a in ((4, .8), (6.02, .5), (12, .32), (17.9, .1))); wind = sum(unit(bp(white(r, n), q * .7, q * 1.4, 1)) * np.clip(e * 1.3 - s, 0, 1) * g for q, s, g in ((280, 0, .8), (700, .3, .6), (1600, .7, .35)))
    brg = modes(stickslip(r, d, f * 3, .1, 4000), 330, 'iron', 12, r=r, count=5); return mix(d, (relay(r, 1000, .1, 1), 0, .5), (solenoid(r, 200, .2), .03, .4), (whine * lev * wob, .05, .6), (wind * wob, .05, .5), (unit(brg) * (.25 + .5 * e), .05, .4), (sine(f, n) * lev, .05, .35), (relay(r, 1200), d - .16, .3))
J('centrifuge', 3.5, 2, spin)
J('slide', .18, 4, lambda r, d: mix(d, (relay(r, 2400, .05, .2), 0, .4), (rub(r, .05, 900, 3600, 300, ('glass', 1300), .7), 0, .3), (strike(r, 'glass', j(r, 1900), .1, .4, ring=.2), .03, .6), (relay(r, j(r, 1900), .07, .3), .034, .8)))
J('knob', .14, 5, lambda r, d: mix(d, (strike(r, 'plastic', j(r, 560), .06, .8), 0, .9), (relay(r, 1500, .07, .4), r.uniform(.002, .008), .55), (thud(r, 170, .06, 1.2, .04), 0, .3), (strike(r, 'steel', j(r, 1900), .03, .4, ring=.05), r.uniform(.025, .045), .25)))
def dial(r, d):   # a detent, then the receiver slips past a station
    n = N(d - .02); f = 420 + 900 * wander(r, n, 13); het = (sine(f, n) + .4 * sine(f * 2.01, n)) * wander(r, n, 20); return mix(d, (relay(r, j(r, 1400), .07, .5), 0, .9), (box(het + bp(white(r, n), 500, 2500, 1) * .35 * wander(r, n, 60)) * hump(n, r.uniform(.25, .6), .8), .012, r.uniform(.25, .45)))
J('dial', .22, 5, dial)
def crate(r, d): f = j(r, 125); return mix(d, (strike(r, 'wood', f, .25, .9, ring=2), 0, 1), (thud(r, 78, .25, 1.6, .14, .8), 0, .9), (strike(r, 'sheet', f * 2.3, .2, .6, ring=.35), .002, .3), (crumbs(r, .25, 8, 'plastic', 300, 900, .04, 1), .03, .3), (strike(r, 'wood', f * 1.1, .15, .5, ring=1.4), r.uniform(.09, .15), .4), (rub(r, .12, 300, 1300, 80), .12, .15))
J('crate', .45, 4, crate)
def crate_lock(r, d): g = r.uniform(.09, .13); return weight(r, mix(d, (solenoid(r, 165, .3, .08), 0, .9), (solenoid(r, 150, .3, .1), g, 1), (mains(r, .3, 100, .02, .2), .02, .25), (gas(r, .12, 900, 4000, .1), g + .02, .2), (box(worn(r, 880, .13, .003, .05, .004, 1.5)), d * .6, .5), (relay(r, 2300), d * .6 - .012, .25)), 55, .2, .4, g)
J('crate_lock', .72, 2, crate_lock)
J('belt', .42, 3, lambda r, d: mix(d, (rub(r, .1, 300, 1700, 70, ('rubber', 180)), 0, .6), (cloth(r, .2, 2300, 1), 0, .35), (strike(r, 'plastic', j(r, 330), .12, .8, ring=1.4), .05, .9), (strike(r, 'iron', 300, .15, .4, ring=.3), r.uniform(.12, .18), .35), (crumbs(r, .2, 5, 'plastic', 500, 1200, .03, 1), .1, .2)))
def crush(r, d):   # clamp, squeeze, collapse, release
    p = d * .52; n = N(p); fold = buf(p); t = 0.
    while t < p * .9: f = r.uniform(120, 620); put(fold, strike(r, 'sheet', f, .22, 1, ring=r.uniform(.3, .9)), t, r.uniform(.3, 1) * (.5 + t)); put(fold, snap(r, .02), t, .25); t += r.exponential(.035) + .006
    y = mix(d, (solenoid(r, 70, .5, 0), 0, 1), (strike(r, 'sheet', 130, .6, 1, ring=1.2), .004, .4), (motor(r, d * .72, np.linspace(30, 21, N(d * .72)), 5, 130, .4, .05, .2), .06, .4), (groan(r, p, 62, (24, 70), 'sheet', 25, .3), d * .16, .65), (hp(fold, 160, 1), d * .16, 1), (lp(white(r, n), 420) * wander(r, n, 18) * hump(n, .6, 1), d * .16, .35), (solenoid(r, 85, .4), d * .7, .8), (gas(r, d * .28, 500, 5200, d * .24), d * .71, .33))
    return weight(r, weight(r, sat(y, 1.7), 38, .45, .6), 45, .35, .4, d * .7)
J('crush', 2.05, 2, crush)
J('ring', .15, 5, lambda r, d: mix(d, (relay(r, j(r, 2100), .07, .4), 0, .8), (strike(r, 'glass', 1180, .13, .5, spread=.01, ring=.35), .002, .6), (thud(r, 190, .06, 1.3, .04), 0, .35)))
J('cell', .44, 3, lambda r, d: (lambda t: weight(r, mix(d, (rub(r, t, 300, 1700, np.linspace(60, 150, N(t)), ('iron', 340), .75), 0, .5), (solenoid(r, j(r, 210), .22), t, 1), (gas(r, .1, 1200, 5000, .08), t + .02, .18), (mains(r, .18, 100, .02, .12), t + .03, .3)), 60, .15, .35, t))(r.uniform(.12, .17)))
def vent(r, d): n = N(d); e = curve(n, (0, 0), (.006, 1), (r.uniform(.12, .2), .7), (r.uniform(.45, .6), .42), (.85, .08), (1, 0)); return mix(d, (relay(r, 800, .1, 1), 0, .5), (thud(r, 75, .25, 2, .16, .8), .005, .7), (bp(white(r, n), 450, 3200, 1) * e * (.75 + .25 * wander(r, n, 30)), .005, .8), (gas(r, d, 2500, 8500, d * .8, .004, .5), .005, .4), (modes(white(r, n) * e, j(r, 210), 'sheet', 22, r=r, count=6), .005, .4), (drops(r, d * .4, 4, 700, 1500), d * .55, .08))
J('vent', 1.25, 2, vent)
J('metal', .28, 5, lambda r, d: mix(d, (strike(r, 'steel', j(r, 1250, .2), d, .6, ring=r.uniform(.12, .35)), 0, .8), (strike(r, 'laminate', j(r, 420), .08, .6), .001, .6), (strike(r, 'steel', j(r, 1700, .2), .1, .4, ring=.15), r.uniform(.03, .09), r.uniform(.2, .6)), (crumbs(r, .12, 3, 'steel', 1500, 2600, .03, 1, .08), .06, .2)))
J('assemble', .35, 3, lambda r, d: (lambda t: mix(d, (strike(r, 'steel', j(r, 1500), .06, .5, ring=.1), 0, .45), (rub(r, t, 600, 2600, 220, ('iron', 520), .7), 0, .35), (relay(r, 1100, .1, .9), t, 1), (strike(r, 'steel', j(r, 1100), .2, .6, ring=.2), t + .002, .45), (thud(r, 150, .1, 1.5, .06), t, .5), (relay(r, 1900), t + r.uniform(.05, .08), .3)))(r.uniform(.05, .08)))
def ratchet(r, d):
    n = N(d * .74); f = curve(n, (0, 20), (.12, 62), (.7, 56), (1, 24)); y = mix(d, (relay(r, 1300), 0, .5), (hp(motor(r, d * .74, f, 6, 420, .4, .02, .03), 220, 1), .008, .7)); t = d * .5; g = .07
    while t < d * .78: put(y, unit(relay(r, 900, .08, 1)), t, .5); t += g; g *= 1.08   # the clutch lets go
    return mix(d, (y, 0, 1), (solenoid(r, 300, .18), d * .8, .7))
J('ratchet', .95, 2, ratchet)

# ---------------------------------------------------------------- menu keys
reg('ui.click', lambda r, d: mix(d, (strike(r, 'plastic', j(r, 520), .06, .8), 0, .9), (relay(r, j(r, 1900), .06, .4), .003, .5), (thud(r, 160, .06, 1.3, .035), 0, .35), (box(worn(r, 660, .04, .002, .025, .003, 1.6, 5), 350, 3000), .006, .28)), .1, 4, db=-31, range=8, sub=None)
reg('ui.back', lambda r, d: mix(d, (strike(r, 'plastic', j(r, 390), .07, .8), 0, .9), (relay(r, j(r, 1300), .07, .6), .004, .4), (box(worn(r, np.linspace(440, 370, N(.05)), .05, .002, .03, .003, 1.6, 5), 280, 2600), .006, .28), (strike(r, 'plastic', j(r, 560), .05, .5), .055, .45)), .13, 3, db=-31, range=8, sub=None)

# ---------------------------------------------------------------- lounge: ball games
def ball_bounce(r, d): f = j(r, 96, .06); return mix(d, (thud(r, f, .28, 1.5, .17, .5), 0, 1), (strike(r, 'rubber', f * 1.9, .25, 1, ring=2.6), 0, .6), (sine(j(r, 405, .03), N(.2)) * exp(.2, .11) + .5 * sine(j(r, 610, .03), N(.2)) * exp(.2, .07), .002, r.uniform(.14, .24)), (strike(r, 'card', 520, .04, 1), 0, .5), (strike(r, 'wood', j(r, 150), .2, .8, ring=1.6), .003, .4))
B('ball_bounce', .36, 6, ball_bounce)
B('ball_throw', .3, 4, lambda r, d: mix(d, (strike(r, 'card', j(r, 420), .04, .6), 0, .3), (cloth(r, .16, 2400, 2), 0, .6), (whoosh(r, d - .02, 220, 1300, r.uniform(.35, .5)), .01, .8)))
def rim(r, d):
    y = mix(d, (strike(r, 'iron', j(r, 270, .05), d, 1, ring=1.3), 0, .85), (strike(r, 'steel', j(r, 415, .04), d, .8, ring=.5), .002, .4), (strike(r, 'rubber', 130, .25, 1, ring=1.6), 0, .7), (thud(r, 90, .16, 1.4, .1), 0, .5), (crumbs(r, .4, 9, 'steel', 1100, 2100, .05, 1.4, .1), .03, .22))
    if r.random() < .6: put(y, unit(strike(r, 'iron', 280, .3, .6, ring=.8)), r.uniform(.12, .2), .35)
    return y
B('rim', .7, 4, rim)
def net(r, d): n = N(d); e = curve(n, (0, .2), (.12, 1), (.4, .45), (1, 0)); cords = scatter(r, lambda: strike(r, 'card', r.uniform(500, 1300), .02, .7), d * .6, 34, 1.3); return mix(d, (bp(white(r, n), 900, 4800, 1) * (.15 + .85 * wander(r, n, 55) ** 1.5) * e, 0, 1), (cords, 0, .5), (whoosh(r, .25, 200, 800, .3), 0, .3), (crumbs(r, d * .6, 4, 'steel', 1300, 2000, .04, 1, .1), .12, .1))
B('net', .5, 4, net)
B('pickup', .2, 4, lambda r, d: mix(d, (cloth(r, .16, 2500, 1), 0, .7), (strike(r, 'plastic', j(r, 330), .06, .5), r.uniform(.02, .05), .5), (lp(thud(r, 140, .08, 1.2, .05), 700), .01, .4)))
B('stow', .42, 3, lambda r, d: mix(d, (rub(r, .16, 250, 1500, 60, None, .4), 0, .5), (cloth(r, .2, 2200, 1), 0, .4), (lp(thud(r, 95, .2, 1.4, .1, 1), 800), .13, 1), (relay(r, 1300, .1, .8), r.uniform(.22, .27), .4)))
def wood_roll(r, sec, lo=70, rate=11, hi=420):
    """Resin on boards: a turning rumble with finger holes and board seams passing under it."""
    n = N(sec); w = .55 + .45 * sine(rate * (1 + .1 * wander(r, n, 2, -1, 1)), n); y = unit(lp(white(r, n), hi) * w) + unit(modes(white(r, n) * w, lo, 'wood', 7, r=r, count=5)) * .7; return y + unit(scatter(r, lambda: lp(strike(r, 'wood', r.uniform(150, 300), .07, .6), 1100), sec, int(rate * sec) + 1, 1)) * .5
def bowl_release(r, d): n = N(d - .03); return mix(d, (thud(r, 62, .3, 1.7, .18, .8), 0, 1), (strike(r, 'wood', j(r, 135), .25, .9, ring=2), 0, .6), (strike(r, 'stone', 480, .06, .6), .001, .25), (wood_roll(r, d - .03, 75, r.uniform(9, 13)) * curve(n, (0, .2), (.12, 1), (.5, .7), (1, 0)), .03, .7))
B('bowl_release', 1.0, 3, bowl_release)
B('bowl_thud', .42, 4, lambda r, d: weight(r, mix(d, (strike(r, 'wood', j(r, 118), .35, 1, ring=2.2), 0, .9), (thud(r, 58, .3, 1.8, .18, .6), 0, .8), (strike(r, 'stone', j(r, 430), .08, 1, ring=1.4), 0, .5), (wood_roll(r, .3, 80, 12) * np.linspace(1, 0, N(.3)) ** 1.5, .06, .28)), 46, .2, .35))
def pin(r, f=None, s=.22): f = f or r.uniform(560, 900); return mix(s, (strike(r, 'wood', f, s, 1, ring=1.8), 0, 1), (sine(f * .52, N(s)) * exp(s, .1), 0, .35), (strike(r, 'laminate', f * 2.1, .06, .8), 0, .3))
def pins(r, d):
    y = buf(d); k = r.integers(6, 15); t = np.sort(r.uniform(0, 1, k) ** r.uniform(1.4, 2.2)) * d * .62; t[0] = 0
    for i, a in enumerate(t): put(y, pin(r), a, r.uniform(.35, 1) * (1 - .55 * a / d))
    return mix(d, (y, 0, 1), (strike(r, 'wood', 210, .3, 1, ring=1.6), 0, .6), (thud(r, 80, .2, 1.6, .12, 1), 0, .5), (wood_roll(r, d * .6, 160, 17, 900) * np.linspace(1, 0, N(d * .6)), d * .25, .18))
B('pins', .85, 6, pins)
def lounge(r, x, d): return fade(tail(r, x, 'room', .18, .3)[:N(d)], .0005, .06)
B('lane_beep', .32, 1, lambda r, d: mix(d, (relay(r, 1900), 0, .3), (box(worn(r, 784, .2, .003, .12, .002, 1.8, 6, 0, .05), 200, 5000, 1.2), .004, .9), (sine(392, N(.2)) * exp(.2, .16), .004, .3)))
def pinset(r, d):
    m = N(d * .5); y = mix(d, (solenoid(r, 140, .3), 0, .8), (motor(r, d * .5, curve(m, (0, 12), (.3, 34), (1, 30)), 6, 180, .3), .05, .4), (wood_roll(r, d * .3, 140, 14, 900) * hump(N(d * .3)), .1, .18), (solenoid(r, 150, .3), d - .24, .6)); t = d * .5
    for i in range(10): put(y, pin(r, None, .14), t + r.normal(0, .012) + i * .012, r.uniform(.2, .45))
    return weight(r, y, 55, .2, .4, d * .55)
B('pinset', 1.45, 2, pinset)
def bowl_return(r, d): n = N(d * .84); return mix(d, (thud(r, 70, .2, 1.5, .12), 0, .4), (wood_roll(r, d * .84, 85, 13) * curve(n, (0, .5), (.4, 1), (1, .5)), 0, .8), (motor(r, d * .7, 22, 5, 200, .2, .1, .3), .05, .16), (strike(r, 'stone', 410, .2, 1, ring=1.6), d * .82, .8), (strike(r, 'wood', 150, .2, .8, ring=1.5), d * .82, .5), (strike(r, 'stone', 430, .1, .5), d * .9, .25))
B('bowl_return', 1.55, 2, bowl_return)

# ---------------------------------------------------------------- lounge: pool table
B('cue_up', .5, 3, lambda r, d: (lambda n: mix(d, (strike(r, 'wood', 700, .05, .4), 0, .3), (bp(white(r, n), 700, 3600, 1) * (.1 + unit(envelope(stickslip(r, d, 140, .4), .001, .01))) * np.abs(sine(r.uniform(2.2, 3), n)) ** 1.3 * adsr(n, .01, .1), 0, 1), (modes(stickslip(r, d, r.uniform(220, 300), .2), 900, 'rubber', 10, r=r, count=3) * np.abs(sine(2.6, n)) ** 3, 0, .16)))(N(d)))
def resin(r, f, s=.1): return mix(s, (strike(r, 'stone', f, s, 1, ring=1.8), 0, 1), (sine(f * .47, N(s)) * exp(s, .035), 0, .4), (snap(r, .006), 0, .25))
B('cue_hit', .17, 4, lambda r, d: mix(d, (lp(strike(r, 'wood', j(r, 620), .12, 1, ring=1.5), 3500), 0, .8), (thud(r, 190, .08, 1.7, .05), 0, .6), (resin(r, j(r, 1900, .05)), .003, .7), (pluck(r, 240, .15, .8, .3), .002, .2)))
B('pool_click', .13, 6, lambda r, d: mix(d, (resin(r, r.uniform(2300, 2800)), 0, 1), (lp(thud(r, 150, .07, 1.2, .04), 700), .001, .14), (resin(r, r.uniform(2300, 2800)), r.uniform(.03, .06), r.choice([0, 0, .2]))))
B('pool_rail', .18, 4, lambda r, d: mix(d, (strike(r, 'rubber', j(r, 190), .15, .9, ring=1.6), 0, .9), (thud(r, 85, .15, 1.4, .09), 0, .7), (strike(r, 'wood', 260, .1, .5, ring=1.4), .003, .35)))
def pocket(r, d): n = N(d - .16); return mix(d, (lp(thud(r, 125, .18, 1.5, .09, 1), 1200), 0, 1), (strike(r, 'rubber', 170, .15, .8), .001, .5), (resin(r, 1800), r.uniform(.07, .11), .4), (wood_roll(r, d - .16, 170, 15, 750) * np.linspace(1, 0, n) ** 1.3, .15, .42), (resin(r, 1650), d * r.uniform(.72, .82), .26))
B('pool_pocket', .85, 4, pocket)
def rack(r, d): y = buf(d); [put(y, resin(r, r.uniform(1700, 2300)), d * .55 * r.uniform(0, 1) ** .8 if i else 0, r.uniform(.2, 1)) for i in range(24)]; return mix(d, (y, 0, 1), (wood_roll(r, d * .6, 190, 16, 800) * hump(N(d * .6), .4, 1), 0, .3), (rub(r, .14, 300, 1600, 90), d * .58, .3), (strike(r, 'wood', 330, .2, .9, ring=1.6), d * .76, .6), (strike(r, 'wood', 350, .12, .6, ring=1.3), d * .85, .25))
B('pool_rack', 1.2, 2, rack)

# ---------------------------------------------------------------- lounge: signals. One house voice: soft electric reed plus a little bell
def reed(r, f, sec, t60=.9): n = N(sec); i = decay(n, t60 * .35); return (np.sin(2 * np.pi * f * T(n) + 1.3 * i * np.sin(2 * np.pi * f * T(n)) + .5 * i * np.sin(2 * np.pi * 7 * f * T(n))) + .25 * sine(f * 2.003, n)) * decay(n, t60, .002)
def notes(r, d, seq, voice=reed, t60=.8):
    y = buf(d)
    for t, f, g in seq: put(y, voice(r, f, d - t, t60), t, g)
    return y
B('score', .75, 2, lambda r, d: lounge(r, mix(d, (sat(notes(r, d, ((.0, 587.3, .8), (.1, 880, 1)), t60=.6), 1.3), .004, .9), (strike(r, 'steel', 1760, d, .5, spread=.005, ring=.5), .1, .22), *[(relay(r, 1700 + 200 * i), i * .055, .22) for i in range(4)]), d + .15))
def fanfare(r, d):   # own phrase: G D' B, a held A with a D under it
    s = ((0, 392, .8), (.13, 587.3, .85), (.26, 493.9, .85), (.42, 880, 1), (.42, 587.3, .7), (.44, 293.7, .7)); y = sat(notes(r, d, s, t60=1.1), 1.5); bells = notes(r, d, ((.42, 1174.7, 1), (.52, 1760, .7), (.62, 1174.7, .5), (.72, 1760, .35)), lambda r, f, s, t: strike(r, 'steel', f, s, .6, spread=.004, ring=.5))
    clap = scatter(r, lambda: bp(white(r, N(.02)), 700, 2600, 1) * decay(N(.02), .02), .03, 5); return lounge(r, mix(d, (y, .004, 1), (bells, 0, .22), *[(clap, t, .28) for t in (0, .26, .42)], (thud(r, 72, .2, 1.8, .13), 0, .5), (thud(r, 72, .25, 1.8, .16), .42, .6)), d + .2)
B('strike', 1.35, 2, fanfare)
B('bag_ready', .32, 1, lambda r, d: mix(d, (reed(r, 440, .14, .2), 0, .8), (reed(r, 659.3, d - .13, .3), .13, 1), (relay(r, 1800), 0, .25), (relay(r, 2000), .13, .2)))
B('deny', .34, 1, lambda r, d: mix(d, (worn(r, 311, .11, .004, .05, .002, 1.7, 6, 0, .05), 0, .9), (worn(r, 247, d - .15, .004, .1, .002, 1.7, 6, 0, .05), .14, 1), (relay(r, 1100), 0, .3), (relay(r, 1000), .14, .25)))
B('photo_beep', .17, 1, lambda r, d: mix(d, (reed(r, 932.3, d, .16), 0, .9), (relay(r, 2200), 0, .3), (sine(466, N(.12)) * exp(.12, .1), 0, .3)))
B('terminal', .5, 2, lambda r, d: mix(d, (relay(r, 1600), 0, .5), (mains(r, .3, 100, .01, .25), .01, .22), (crackle(r, .16, 220, 1500, 6000) * exp(.16, .13), .01, .16), (notes(r, d - .04, ((0, 523.3, .8), (.08, 784, .8)), t60=.5), .04, .8)))
def home(r, d):
    n = N(d); air = bp(white(r, n), 300, 1800, 1) * hump(n, .35, 1.2); y = buf(d)
    for i, f in enumerate((196, 293.7, 440, 587.3)): put(y, (sine(f * (1 + .003 * wander(r, n, 5, -1, 1)), n) + .3 * sine(f * 2.004, n)) * hump(n, .2 + .06 * i, .8), 0, 1 / (1 + .3 * i))
    return mix(d, (y, 0, 1), (air, 0, .3), (grains(r, reed(r, 880, .4, .5), d * .7, .07, 24, 2, (.75, 1.5)) * hump(N(d * .7), .5, 1), .05, .2), (lp(thud(r, 85, .2, 1.4, .12), 600), d * .62, .4), (cloth(r, .2, 2200, 1), d * .6, .14))
B('return', .95, 2, home)

# ---------------------------------------------------------------- lounge: arcade. Pulse waves, a stepped triangle bass, shift-register noise, a plywood cabinet
def pulse(f, sec, duty=.25, t60=0, steps=15, vib=0., bend=1.):
    n = N(sec); t = T(n); g = f * bend ** (t / sec) * (1 + vib * np.sin(2 * np.pi * 7 * t) * np.clip(t * 8 - .8, 0, 1)); ph = 2 * np.pi * np.cumsum(np.broadcast_to(g, n)) / FS
    y = sum(np.sin(np.pi * k * duty) / k * np.cos(k * (ph - np.pi * duty)) for k in range(1, 24) if k * np.max(g) < 15000); e = np.exp(-6.9 * t / t60) if t60 else np.ones(n); e = np.ceil(e * steps) / steps; return y * lp(e, 400, 1) * adsr(n, .001, .006)
def tri(f, sec): n = N(sec); p = (T(n) * f) % 1; return lp(np.round((1 - np.abs(2 * p - 1)) * 15) / 7.5 - 1, 6000) * adsr(n, .002, .01)
def chipnoise(r, sec, rate, t60): n = N(sec); k = r.choice([-1., 1.], int(sec * rate) + 2); return k[(T(n) * rate).astype(int)] * decay(n, t60)
def cabinet(x): y = bp(x, 130, 5800, 1); return sat(y + reso(y, 210, 3) * .5 + reso(y, 950, 3) * .25, 1.3)
def tune(d, *parts):
    y = buf(d)
    for x, t, g in parts: put(y, x, t, g)
    return y
def arcade_start(r, d):   # token drops, then an own six-note call in D dorian over two bass notes
    u = .078; m = ((587.3, 0), (698.5, 1), (523.3, 2), (784, 3.5), (740, 4.5), (880, 5.5)); return mix(d, (strike(r, 'steel', 2100, .12, .8, ring=.2), 0, .3), (strike(r, 'can', 700, .12, .7), .03, .25), (cabinet(tune(d - .12, *[(pulse(f, u * (.9 if i < 5 else 3.4), .25, .5, vib=.006), u * a, .8) for i, (f, a) in enumerate(m)], *[(pulse(f * 1.5, u * .8, .125, .2), u * (a + .5), .25) for f, a in m[:5]], (tri(146.8, u * 3), 0, .8), (tri(196, u * 2), u * 3.5, .8), (tri(146.8, u * 3), u * 5.5, .8), *[(chipnoise(r, .04, 9000, .04), u * i, .22) for i in (0, 2, 3.5, 5.5)])), .1, 1))
B('arcade_start', .95, 1, arcade_start)
def arcade_over(r, d):
    m = ((440, 0), (415.3, .13), (493.9, .24), (349.2, .4), (311.1, .53)); return mix(d, (cabinet(tune(d, *[(pulse(f, .11, .5, .4), t, .7) for f, t in m], (pulse(233.1, d - .67, .5, .5, vib=.03, bend=.5), .65, .9), (tri(110, .22), 0, .8), (tri(87.3, .24), .4, .8), (tri(58.3, d - .68), .65, 1), (chipnoise(r, .25, 2600, .2), .65, .35))), 0, 1))
B('arcade_over', 1.05, 1, arcade_over)
B('arcade_hit', .13, 4, lambda r, d: mix(d, (cabinet(tune(d, (pulse(r.choice([587.3, 698.5, 784]), .035, .125, .1), 0, .7), (pulse(1174.7, d - .03, .25, .09), .03, .8), (chipnoise(r, .02, 11000, .02), 0, .4))), 0, 1), (strike(r, 'plastic', 520, .05, .7), 0, .35)))
B('arcade_miss', .28, 2, lambda r, d: mix(d, (cabinet(tune(d, (pulse(123.5, d, .5, .35, bend=.62), 0, .9), (pulse(130.8, d, .25, .3, bend=.6), 0, .5), (chipnoise(r, .12, 2200, .1), 0, .5))), 0, 1)))
B('arcade_move', .07, 3, lambda r, d: mix(d, (cabinet(tune(d, (pulse(392, .025, .25), 0, .7), (pulse(523.3, .035, .25, .05), .025, .7))), 0, 1), (strike(r, 'plastic', j(r, 600), .04, .6), 0, .4)))
for i, (f, duty) in enumerate(((659.26, .125), (554.37, .25), (440.0, .5), (329.63, .35))):   # memory game: pitch stays exact, each lamp also has its own timbre
    B(f'arcade_tone{i}', .36, 1, lambda r, d, f=f, duty=duty: mix(d, (cabinet(tune(d, (pulse(f, d, duty, .75, vib=.004), 0, 1), (pulse(f * 2, .03, .25, .04), 0, .35), (tri(f / 2, d * .7), 0, .3))), 0, 1), (strike(r, 'plastic', 450, .05, .6), 0, .25)))

# ---------------------------------------------------------------- lounge: range, booth, bag, snacks
def toy(r, d): n = N(d); f = 190 + r.uniform(1100, 1500) * np.exp(-T(n) * r.uniform(17, 24)); return mix(d, (strike(r, 'plastic', 380, .08, 1), 0, .7), (sat(sine(f, n) + .4 * sine(f * 1.5, n), 1.8) * decay(n, d * .85), .002, .9), (pulse(f[N(.05)], .1, .25, .09), .03, .18), (pluck(r, 320, .18, .7, .4), .01, .25), (thud(r, 130, .1, 1.8, .06), 0, .5))
B('gun_fire', .27, 4, toy)
B('gun_empty', .13, 3, lambda r, d: mix(d, (strike(r, 'plastic', j(r, 480), .07, .9), 0, 1), (pluck(r, j(r, 410), .1, .95, .3), .004, .2), (strike(r, 'plastic', j(r, 700), .04, .5), r.uniform(.03, .05), .35)))
B('gun_rack', .66, 2, lambda r, d: mix(d, (strike(r, 'plastic', 330, .1, .8), 0, .7), (rub(r, .07, 400, 1800, 120, ('plastic', 300)), .01, .35), (solenoid(r, 260, .2), .085, .9), (mains(r, d - .14, 100, .15, .3), .12, .25), (reed(r, 392, .3, .35), .3, .3), (reed(r, 523.3, .25, .3), .38, .3)))
B('target_hit', .55, 5, lambda r, d: mix(d, (strike(r, 'steel', j(r, 900, .07), d, 1, ring=.75), 0, 1), (strike(r, 'sheet', j(r, 380), .25, .9, ring=.7), 0, .5), (thud(r, 120, .1, 1.6, .06), 0, .5), (relay(r, 1500), .055, .2), (reed(r, 1046.5, .2, .22), .08, .22)))
def shutter(r, d): n = N(d - .2); f = np.geomspace(900, 2600, n); return mix(d, (relay(r, 1100, .1, 1), 0, .8), (thud(r, 150, .1, 1.8, .07), 0, .6), (lp(white(r, N(.09)), 3800) * exp(.09, .07), .012, .55), (strike(r, 'laminate', 300, .15, .8, ring=1.4), .012, .4), (relay(r, 1400), .085, .6), (motor(r, .26, 38, 6, 380, .25, .02, .05), .14, .22), ((sine(f, n) + .3 * sine(f * .5, n)) * hump(n, .4, 1.2), .2, .07), (relay(r, 1900), d - .16, .2))
B('photo_shutter', .85, 2, shutter)
def bag(r, d): chain = crumbs(r, d * .7, r.integers(8, 15), 'steel', 850, 1900, .06, 1.3, .16); return weight(r, mix(d, (thud(r, j(r, 78), .3, 1.9, .16, 1), 0, 1), (lp(strike(r, 'card', j(r, 160), .2, 1, ring=1.6), 2600), 0, .7), (snap(r, .02), 0, .2), (cloth(r, .18, 2200, 1), .01, .2), (chain, .05, .3), (stickslip(r, .25, 24, .3, 1500), .16, .12)), 50, .22, .4)
B('bag_hit', .52, 5, bag)
def vend(r, d): return mix(d, (relay(r, 1200, .1, 1), 0, .7), (motor(r, d * .55, np.linspace(17, 14, N(d * .55)), 7, 240, .25), .03, .4), (rub(r, d * .5, 400, 1900, 26, ('steel', 620)), .06, .3), (whoosh(r, .12, 200, 900, .7), d * .52, .15), (strike(r, 'card', j(r, 170), .2, 1, ring=1.6), d * .63, .9), (thud(r, 88, .2, 1.5, .12), d * .63, .8), (strike(r, 'sheet', 240, .25, .7, ring=.6), d * .635, .4), (strike(r, 'plastic', 380, .1, .6), d * r.uniform(.74, .8), .35), (strike(r, 'sheet', 260, .1, .4, ring=.4), d * .86, .18))
B('vend', 1.25, 3, vend)
def sip(r, d):
    y = mix(d, (strike(r, 'can', 1000, .1, 1, ring=1.6), 0, .8), (snap(r, .02), .002, .4), (gas(r, .3, 1500, 7000, .2, .002, .6), .006, .55), (strike(r, 'can', 700, .1, .8, ring=1.4), .06, .5), (crackle(r, .5, 130, 2500, 8000) * exp(.5, .45), .08, .16)); n = N(.24)
    put(y, unit(tract(white(r, n) * wander(r, n, 45), [(600, 4, 1), (1500, 5, .6)]) * hump(n, .5, 1)), .42, .3); put(y, bubble(r, 230, .09), .7, .4); put(y, bubble(r, 330, .06), .77, .25); return y
B('sip', .95, 3, sip)
def munch(r, d):
    y = buf(d)
    for i in range(3):
        c = scatter(r, lambda: bp(white(r, N(.012)), 500, r.uniform(1800, 5000), 1) * decay(N(.012), .011) + np.pad(strike(r, 'card', r.uniform(500, 1500), .01, 1), (0, N(.012)))[:N(.012)], .11, 20 - 5 * i, 1.4); put(y, unit(lp(c, 5200 - 1300 * i)), i * d * .32, 1 - .2 * i); put(y, unit(lp(thud(r, 170, .08, 1.3, .05), 700)), i * d * .32, .35)
    return y
B('munch', .6, 4, munch)

# ---------------------------------------------------------------- the relay chime before an announcement; the voice starts 1.7 s later
def pa_chime(r, d):
    y = buf(d); put(y, bar(r, 587.3, d - .1, 1.3, 1), .1, .95); put(y, bar(r, 440, d - .62, 1.4, 1), .62, 1); put(y, worn(r, 293.7, d - .1, .02, .8, .006, 2), .1, .14); y = tapewarp(r, y, .008, -.04); y = mix(d, (y, 0, 1), (mains(r, d, 100, .02, .3), 0, .035), (relay(r, 1200, .1, 1), 0, .5), (gas(r, .06, 600, 3200, .05), .01, .16))
    y = box(y, 330, 4000, 1.7); [put(y, lp(y.copy(), 2200), t, g) for t, g in ((.09, .16), (.21, .09))]; return fade(y, .001, .35)
reg('pa.chime', pa_chime, 1.7, 1)
