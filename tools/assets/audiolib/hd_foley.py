"""Weapons and foley, studio versions: footsteps, bodies, hands, guns, blades and everything that can be dropped.
One physical idea runs through the file: a contact FORCE (how long the two things touch, how rough they are) excites a fixed
set of resonances belonging to the OBJECT. The same mug therefore always sounds like the same mug, hit somewhere else."""
from studio import *
from human import R, add

def new(names, fn, dur, var, **o):
    """Replaces an existing event; loudness, hearing distance and subtitle stay what they were unless given."""
    for n in names.split(): p = R.get(n, {}); add(n, fn, **{**dict(db=p.get('db', -24), range=p.get('range', 16), sub=p.get('sub'), dur=dur, var=var, hd=True), **({'peak': p['peak']} if 'peak' in p else {}), **o})

# ================================================================ contact and resonance
def mix(sec, *parts):
    """mix(1.2, (sound, at, peak level), ...): every layer is brought to its stated peak first."""
    y = buf(sec)
    for x, at, g in parts: put(y, unit(x), at, g)
    return y
def tap(r, ms, sec, rough=.3):
    """Contact force: a push of ms milliseconds (soft things touch longer and excite fewer highs) plus surface roughness."""
    n = N(sec); m = min(n, max(3, N(ms / 1000))); x = np.zeros(n); p = np.hanning(m + 2)[1:-1]; x[:m] = p / p.sum()
    if rough: k = min(n, N(ms / 1000 * 4 + .002)); q = white(r, k) * decay(k, ms / 1000 * 4 + .002, .0002); x[:k] += q * rough / np.sqrt(np.sum(q * q))
    return x
def bank(x, modes):
    y = np.zeros(len(x))
    for f, t, g in modes:
        if 20 < f < FS * .45: w = 2 * np.pi * f / FS; q = np.exp(-6.9 / (max(t, .002) * FS)); y += lfilter([0, np.sin(w)], [1, -2 * q * np.cos(w), q * q], x) * g
    return y
def thing(key, f0, kind, count, t0, damp, tilt=.5, step=.45):
    """The resonances of one object: a list of (Hz, ring time, level). 'plate' bodies have dense irregular modes."""
    if kind == 'plate': c = np.random.default_rng(key); q = np.cumprod(np.concatenate([[1], 1 + c.uniform(.15, 1, count - 1) * step * np.linspace(1.3, .45, count - 1)]))
    else: q = np.array({'bar': BAR, 'cup': CUP, 'block': BLOCK + [6.7, 8.4], 'box': BOX + [3.9, 5.1]}[kind][:count])
    return [(f0 * a, t0 / a ** damp, a ** -tilt) for a in q]
def ringing(r, modes, x, pitch=1., mute=1., split=.0):
    """Rings an object; each take is struck somewhere else, so other modes lead."""
    pos = r.uniform(.12, .47); m = []
    for k, (f, t, g) in enumerate(modes):
        g = g * (.2 + abs(np.sin(np.pi * (k + 1) * pos))) * r.uniform(.6, 1.3); f = f * pitch * (1 + r.normal(0, .004)); m.append((f, t * mute, g))
        if split: m.append((f * (1 + split * r.uniform(.4, 1.6)), t * mute * .9, g * .6))
    return bank(x, m)
THINGS = {   # resonances, contact ms, roughness, contact click level, click corner Hz, mode splitting
    'tool': (thing(1, 480, 'plate', 9, .42, .5, .0, .95), .35, .35, .35, 7000, .003), 'tool_big': (thing(2, 236, 'plate', 14, .85, .36, -.2, .75), .3, .3, .4, 7000, .004),
    'small_steel': (thing(3, 1120, 'plate', 9, .2, .45, -.15, .8), .16, .3, .45, 9000, .004), 'brass': (thing(4, 2350, 'plate', 6, .13, .6, .1, .8), .14, .15, .15, 9000, .005),
    'cutlery': (thing(5, 940, 'plate', 10, .32, .4, -.3, .9), .16, .25, .35, 9000, .003), 'pan': (thing(6, 315, 'plate', 13, 1.25, .62, .35), .5, .25, .3, 6000, .003),
    'can': (thing(7, 720, 'plate', 13, .055, .35, .1, .4), .4, .5, .45, 8000, 0), 'sheet': (thing(8, 150, 'plate', 20, .38, .55, .2, .4), .8, .45, .4, 6000, .004),
    'tank': (thing(9, 118, 'plate', 16, .9, .62, .0, .5), .7, .3, .35, 4500, .004), 'case': (thing(10, 290, 'plate', 16, .16, .45, .15, .4), .5, .5, .4, 6500, 0),
    'glass': (thing(11, 1310, 'cup', 6, .26, .4, -.25), .14, .15, .35, 10000, .004), 'jar': (thing(12, 860, 'cup', 6, .16, .45, -.1), .22, .14, .3, 8000, .003), 'shard': (thing(13, 1, 'cup', 3, .1, .6, .4), .12, .25, .3, 11000, 0),
    'mug': (thing(14, 890, 'plate', 9, .06, .5, .0, .75), .25, .4, .5, 7500, 0), 'wood': (thing(15, 255, 'block', 8, .09, .75, .35), .8, .35, .35, 3800, 0),
    'plastic': (thing(16, 520, 'block', 8, .05, .55, .25), .6, .45, .4, 5500, 0), 'shell': (thing(17, 215, 'plate', 11, .07, .5, .25), 1., .4, .35, 3600, 0), 'key': (thing(18, 760, 'block', 6, .022, .45, .3), .5, .45, .35, 6000, 0),
    'rubber': (thing(19, 135, 'box', 6, .065, .9, .8), 2.4, .3, .3, 1800, 0), 'stone': (thing(20, 820, 'block', 6, .022, .5, .2), .25, .3, .5, 8000, 0), 'pill': (thing(21, 2100, 'block', 4, .016, .5, .3), .22, .4, .4, 9000, 0),
    'card': (thing(22, 105, 'box', 7, .07, .6, .5), 2.6, .5, .4, 2200, 0), 'latch': (thing(23, 1350, 'plate', 9, .05, .4, .2), .22, .5, .5, 9000, .004), 'gunsteel': (thing(24, 690, 'plate', 13, .06, .35, .15, .4), .25, .5, .6, 8500, .004),
}
def knock(r, what, sec=.5, g=1., pitch=1., mute=1., ms=1., click=1.):
    """One contact with a named thing. Harder contacts (g near 1) are shorter and brighter."""
    m, c, rough, cl, cut, sp = THINGS[what]; x = tap(r, c * ms / (.45 + .55 * g), sec, rough); y = unit(ringing(r, m, x, pitch, mute, sp))
    k = min(len(y), N(.02)); y[:k] += lp(white(r, k), cut * (.4 + .6 * g), 1) * decay(k, r.uniform(.004, .009), .0002) * cl * click * .5; return y * g
def settle(r, one, sec, first=.09, ratio=.62, count=3, loss=.4):
    """Real objects do not bounce like balls: contacts bunch up, some double, the pitch follows the side that lands."""
    y = buf(sec); t, g, gap = 0., 1., first * r.uniform(.75, 1.3)
    for i in range(count + 1):
        put(y, one(g), t)
        if i and r.random() < .35: put(y, one(g * .5), t + r.uniform(.008, .02))
        t += gap; gap *= ratio * r.uniform(.8, 1.2); g *= loss * r.uniform(.7, 1.3); g = min(g, .7)
        if t > sec - .03: break
    return y
def drop(r, f=80, sec=.25, t60=.16, fall=.9, air=.35):
    """Mass arriving: a low push that falls in pitch, and the short dull breath of what is under it."""
    n = N(sec); y = sine(f * (1 + fall * np.exp(-T(n) * 55)), n) * decay(n, t60, .0015); return y + lp(white(r, n), f * 5) * decay(n, t60 * .4, .001) * air * 3
def dull(r, lo, hi, t60, sec=None, atk=.001): n = N(sec or t60); return bp(white(r, n), lo, hi, 1) * decay(n, t60, atk)

# ---- moving air, cloth, friction
def wind(r, sec, f, width=.35, peak=.5, sharp=2.4, flutter=.25):
    """Air torn by a moving object: one noise band that follows the speed (f = slow Hz, fast Hz), loudness by speed cubed."""
    n = N(sec); e = hump(n, peak, 1.); fc = f[0] * (f[1] / f[0]) ** e; a, b = lp(white(r, n), f[1] * width, 1), lp(white(r, n), f[1] * width, 1); p = 2 * np.pi * np.cumsum(fc) / FS
    return unit(a * np.sin(p) + b * np.cos(p)) * e ** sharp * (1 - flutter + flutter * wander(r, n, 45))
def fabric(r, sec, folds=3, lo=450, hi=3800, start=.3, crisp=.4):
    """Suit cloth: several overlapping rubs, each with a grain of its own, not one hiss."""
    n = N(sec); y = np.zeros(n)
    for i in range(folds):
        m = max(N(.03), int(n * r.uniform(.25, .6))); at = 0 if i == 0 else r.integers(0, max(1, n - m)); f = r.uniform(.7, 1.3); g = bp(white(r, m), lo * f, hi * f, 1) * wander(r, m, r.uniform(45, 110)) ** 1.6 * hump(m, start if i else .15, 1.2)
        y[at:at + m] += g * r.uniform(.4, 1)
    k = r.poisson(60 * sec); s = np.zeros(n); s[r.integers(0, n, k)] = r.uniform(-1, 1, k); return unit(y) + unit(bp(s, 1500, 6000, 1) + 1e-9 * white(r, n)) * crisp * .4 * hump(n, .4, .5)
def rub(r, sec, lo, hi, grain=40, power=1.5): n = N(sec); return bp(white(r, n), lo, hi, 1) * wander(r, n, grain) ** power
def crunch(r, sec, count, lo, hi, size=(.003, .012), bias=1.4):
    """Many small breaks: soil, crumbs, foil."""
    y = buf(sec)
    for _ in range(count): m = r.uniform(*size); f = np.exp(r.uniform(np.log(lo), np.log(hi))); k = N(m); put(y, bp(white(r, k + 40), f * .75, f * 1.35, 1)[40:] * decay(k, m, .0004), (sec - .02) * r.random() ** bias, r.uniform(.1, 1) ** 1.6)
    return y
def creak(r, sec, rate, f, q=9, peak=.5): x = stickslip(r, sec, rate, .35, 5000); return unit(tract(x, [(f, q, 1), (f * 2.1, q, .6), (f * 3.4, q, .35)])) * hump(N(sec), peak, 1.2)
def wetness(r, sec, count, lo=250, hi=1300, bias=1.): return scatter(r, lambda: bubble(r, np.exp(r.uniform(np.log(lo), np.log(hi))), r.uniform(.012, .045)), sec, count, bias)

# ================================================================ footsteps
# floor: resonances | contact ms heel, roughness | floor, boot thump, sole slap, texture, scrape band | top corner
FLOOR = {
    'tile': (thing(40, 410, 'block', 8, .035, .35, .1), 1.1, .27, 1., .42, .34, .16, (1800, 6500), 9000),
    'metal': (thing(41, 172, 'plate', 20, .3, .42, -.12, .36), .75, .30, 1., .30, .26, .09, (1200, 4500), 7500),
    'grate': (thing(42, 540, 'plate', 20, .12, .3, .0, .26), .8, .35, 1., .20, .16, .07, (2000, 7000), 9500),
    'glass': (thing(43, 295, 'cup', 6, .075, .22, .12), .8, .10, 1., .34, .18, .04, (2500, 7000), 9500),
    'wood': (thing(44, 178, 'block', 9, .095, .6, .05), 1.2, .28, 1., .30, .26, .08, (700, 3200), 4800),
    'carpet': (thing(45, 92, 'box', 4, .05, .8, 1.), 6., .06, .8, .60, .16, .34, (350, 1900), 2300),
    'soft': (thing(46, 84, 'box', 4, .045, .8, 1.), 7., .06, .34, .3, .14, .3, (500, 3000), 5600)}
def step(r, s, sec=.3, w=1.):
    modes, ms, rough, fl, th, so, tx, band_, top = FLOOR[s]; n = N(sec); push = np.zeros(n); y = np.zeros(n); way = r.integers(4)   # rolled heel to toe, flat, ball of the foot, late toe
    gap = r.uniform(*((.075, .1), (.022, .04), (.05, .068), (.105, .13))[way]); a, b = ((1, .5), (.95, .8), (.75, .85), (1, .32))[way]; b *= r.uniform(.8, 1.2)
    hits = [(0., a, ms * r.uniform(.85, 1.2)), (gap, b, ms * r.uniform(.65, .95))]
    if r.random() < .55: hits.append((r.uniform(.009, .02), a * r.uniform(.2, .4), ms * .8))   # the outer edge of the heel follows
    for at, g, c in hits: put(push, tap(r, c, .06, rough), at, g)
    y += unit(ringing(r, modes, push, r.uniform(.95, 1.06), r.uniform(.8, 1.15))) * fl
    for at, g, _ in hits[:2]:
        put(y, drop(r, r.uniform(84, 104) * (1 if at == 0 else 1.2), .13, .075, .7), at, th * g * w); put(y, unit(dull(r, 320, 1500, r.uniform(.016, .028), .06)), at, so * g)
    m = min(n, N(gap + .05)); y[:m] += unit(rub(r, m / FS, *band_, 95, 1.8) * hump(m, r.uniform(.3, .7), 1.)) * tx * r.uniform(.6, 1.2)         # the sole rolls over the surface
    if r.random() < .6: put(y, creak(r, .09, r.uniform(45, 90), r.uniform(480, 720), 7), gap * .7, .035)                                              # boot leather
    put(y, unit(rub(r, .06, 900, 3600, 70) * hump(N(.06), .4, 1)), gap + r.uniform(.05, .08), .035 + tx * .18); put(y, unit(fabric(r, .16, 2, 500, 2600)), .02, .035)
    if s == 'grate':   # loose bars answer against their frame, and the shaft under them
        for _ in range(r.integers(4, 8)): put(y, unit(ringing(r, modes, tap(r, .3, .09, .4), r.uniform(1.15, 1.9), .6)), r.uniform(.008, gap + .055), r.uniform(.08, .3))
    if s == 'metal': put(y, bank(tap(r, 4, sec, 0), [(r.uniform(88, 96), .19, 1), (r.uniform(163, 176), .13, .5)]), 0, .3 * a)                       # the hollow below the plate
    if s == 'wood':
        put(y, bank(tap(r, 5, sec, 0), [(r.uniform(104, 116), .11, 1), (r.uniform(205, 225), .07, .6)]), 0, .34 * a)
        if r.random() < .4: put(y, creak(r, .12, r.uniform(28, 50), r.uniform(330, 470), 11), gap * .5, .07)
    if s == 'glass': put(y, unit(ringing(r, THINGS['glass'][0], tap(r, .5, .12, .1), r.uniform(1.1, 1.25), .22)), 0, .34 * a); put(y, unit(ringing(r, THINGS['glass'][0], tap(r, .5, .1, .1), 1.22, .16)), gap, .24 * b)
    if s == 'tile' and r.random() < .3: k = N(.05); put(y, unit(stickslip(r, .05, np.linspace(620, 860, k), .1) * hump(k)), gap + .02, .035)          # rubber on polish
    if s == 'soft': c = crunch(r, .17, 46, 700, 5200, (.002, .009), 1.2) * hump(N(.17), .22, .7); put(y, unit(c), .002, .95); put(y, unit(crunch(r, .07, 16, 900, 5000)), gap + .06, .34); put(y, unit(wetness(r, .1, 4, 160, 420)), .015, .12)
    if s == 'carpet': put(y, unit(rub(r, .15, 300, 1500, 130, 1.) * hump(N(.15), .25, 1.1)), .003, .3)
    y = np.tanh(unit(y) * 1.9)   # a boot is never a needle: round the first contact
    return lp(y, top, 1 if s in ('tile', 'grate', 'glass', 'metal') else 2)
for s in FLOOR:
    new('step.' + s, lambda r, d, s=s: step(r, s, d), .3 if s in ('metal', 'grate') else .27, 8)
    def land(r, d, s=s):
        two = r.uniform(.016, .045); y = buf(d); put(y, step(r, s, .3, 1.5), 0, .85); put(y, step(r, s, .3, 1.5), two, r.uniform(.6, .85))
        put(y, unit(drop(r, r.uniform(60, 70), .3, .2, 1.1)), .001, .75); put(y, unit(dull(r, 160, 520, .07, .12)), two, .35)                         # weight, then the knees take it
        put(y, unit(fabric(r, min(.32, d - .05), 3, 450, 2900)), .035, .13); put(y, knock(r, 'latch', .06, .5, r.uniform(.8, 1.1)), r.uniform(.07, .13), .05)   # gear settles on the belt
        if s == 'metal': put(y, unit(ringing(r, FLOOR[s][0], tap(r, 3, d, .05), .8, 2.1)), 0, .5)
        if s == 'grate':
            for _ in range(8): put(y, unit(ringing(r, FLOOR[s][0], tap(r, .4, .14, .4), r.uniform(.8, 1.6), .8)), .012 + .2 * r.random() ** 1.6, r.uniform(.1, .35))
        if s == 'wood': put(y, creak(r, .2, (26 + 22 * wander(r, N(.2), 6)), 360, 12), .06, .14)
        if s == 'glass': put(y, unit(ringing(r, FLOOR[s][0], tap(r, 2, d, .05), .62, 2.2)), 0, .45)
        if s == 'soft': put(y, unit(crunch(r, .26, 50, 600, 5000, bias=1.8)), .004, .5)
        return lp(y, 1700) if s == 'carpet' else y
    new('player.land_' + s, land, {'metal': .55, 'grate': .5}.get(s, .42), 4)

# ================================================================ people
def torso(r, sec, f=105, hard=.6, cloth_=.25):
    """A hit on a padded suit with a person in it: slap of the fabric, chest answering, weight, cloth after. No gore."""
    return mix(sec, (bank(tap(r, 4.5 - 2.2 * hard, sec, .12), [(f, .13, 1), (f * 1.83, .085, .8), (f * 2.9, .055, .6), (f * 4.6, .034, .4), (f * 7.3, .02, .22)]), 0, .8), (dull(r, 420, 1500 + 1900 * hard, .035, .08), 0, .4 + .35 * hard),
               (drop(r, f * .78, min(sec, .28), .12, 1.1), .0015, .45), (dull(r, 180, 700, .05, .1), r.uniform(.012, .024), .3), (fabric(r, min(.2, sec - .04), 3), .02, cloth_))
CL = [('player.swap', .24, 3, .16, .11), ('player.inspect', .36, 4, .07, .2), ('weapon.aim', .24, 3, .2, .1), ('item.pickup', .2, 2, .32, .05), ('item.drop', .13, 2, .14, .02)]
def handle(r, d, folds, tick, at):
    y = unit(fabric(r, d, folds, 420, 3300)) * .5; put(y, unit(dull(r, 280, 1300, .03, .06)), 0, .3)      # glove closes, sleeve follows
    put(y, knock(r, ('plastic', 'latch', 'key')[r.integers(3)], .06, .5, r.uniform(.7, 1.05)), at * r.uniform(.7, 1.3), tick); return y
for n_, d_, fo, ti, at_ in CL: new(n_, lambda r, d, fo=fo, ti=ti, at_=at_: handle(r, d, fo, ti, at_), d_, 5 if n_ in ('player.swap', 'item.pickup') else 4)
def aim(r, d): y = handle(r, d, 3, .1, .03); put(y, knock(r, 'gunsteel', .07, .5, r.uniform(1.1, 1.3)), r.uniform(.08, .11), .4); put(y, unit(creak(r, .08, 60, 640, 8)), .03, .08); return y   # sling swivel, stock into the shoulder
new('weapon.aim', aim, .24, 4)
new('player.bump', lambda r, d: lp(torso(r, d, r.uniform(88, 104), .15, .3), 2200) + np.pad(torso(r, d, 125, .1, .1), (N(r.uniform(.02, .05)), 0))[:N(d)] * .4, .3, 5)

def breathe(r, sec, inward=False, open_=1., peak=.3, moist=.3):
    """Air through a real mouth: noise made at the lips and in the throat, two moving resonances, a little moisture."""
    n = N(sec); k = open_ * r.uniform(.95, 1.06); a, b = ([(640, 2.6, 1), (1550, 4, .9), (2750, 5, .5), (4300, 6, .25)], [(820, 3, .8), (1850, 5, 1), (3100, 6, .6), (4700, 6, .35)]) if inward else ([(560, 2.4, 1), (1180, 4, .8), (2450, 5, .35), (3600, 6, .15)], [(430, 2.4, 1), (980, 4, .6), (2250, 5, .25), (3300, 6, .1)])
    x = pink(r, n) * .5 + white(r, n) * .5; s = np.linspace(0, 1, n); y = tract(x, [(f * k, q, g) for f, q, g in a]) * (1 - s) + tract(x, [(f * k, q, g) for f, q, g in b]) * s
    y = y * hump(n, peak, 1.7) * (.72 + .28 * wander(r, n, 11)) * (1 - moist * .5 + moist * .5 * wander(r, n, 38)); return unit(lp(y, 6500 if inward else 4200))
def tired(r, d):
    o = r.uniform(.5, .64); return mix(d, (breathe(r, o, False, 1, .16), 0, 1), (dull(r, 180, 420, .1, .2, .02), .01, .12), (breathe(r, d - o - .12, True, 1, .62), o + r.uniform(.05, .1), r.uniform(.4, .62)), (wetness(r, .06, 2, 500, 900), o * .93, .05), (fabric(r, .5, 2, 400, 1800), o * .8, .06))
new('player.breath_heavy', tired, 1.5, 6)
def hurt(r, d):
    """A grunt pressed out by the blow: more air than voice, mouth nearly shut, different each time."""
    way = r.integers(3); sec = (.24, .32, .2)[way] * r.uniform(.9, 1.15); n = N(sec); f0 = r.uniform(138, 182); f = f0 * curve(n, (0, .92), (.14, 1.16), (.5, .98), (1, .7)) * (1 + .05 * wander(r, n, 55, -1, 1)); s = np.linspace(0, 1, n)
    g = saw(f, n, 1.25, 34) * (1 - .35 * (wander(r, n, 90) > .6)) + white(r, n) * .55; A = [(r.uniform(500, 620), 5, 1), (r.uniform(1080, 1280), 8, .5), (2500, 8, .2), (3400, 9, .08)]; B = [(330, 5, 1), (900, 8, .25), (2300, 8, .1)]
    v = unit(tract(g, A) * (1 - s) ** .8 + tract(g, B) * s) * hump(n, .16, 1.) * np.linspace(1, .5, n); t = r.uniform(.012, .03)
    return lp(mix(d, (breathe(r, .07, False, 1.1, .2, 0), 0, .4), (v, t, 1), (breathe(r, .2, way == 2, 1, .3), t + sec * .75, .3 if way else .18), (dull(r, 150, 500, .05, .1), .002, .35)), 4200)
new('player.hurt', hurt, .46, 7)

# ================================================================ bodies
def thud_(r, d):
    y = mix(d, (torso(r, .32, r.uniform(74, 88), .25, .2), 0, 1), (torso(r, .22, r.uniform(110, 135), .2, .1), r.uniform(.05, .11), r.uniform(.35, .6)), (fabric(r, .3, 4, 350, 2400), .04, .2))   # hip, then shoulder or arm
    put(y, step(r, 'tile', .15), r.uniform(.13, .2), .16); return lp(y, 3600, 1)                                                                                  # a boot heel drops last
new('body.thud', thud_, .46, 6)
def slam(r, d):
    y = mix(d, (torso(r, .5, r.uniform(62, 74), .75, .2), 0, 1), (drop(r, 52, .45, .26, 1.5), .001, .5), (knock(r, 'sheet', .7, 1, r.uniform(.8, 1.), 1.3, 1.2), .003, .95), (dull(r, 300, 2200, .045, .09), 0, .75), (fabric(r, .4, 4), .06, .12))
    for _ in range(r.integers(4, 8)): put(y, knock(r, 'sheet', .16, .6, r.uniform(1.7, 3.2), .5), .03 + .3 * r.random() ** 1.5, r.uniform(.03, .12))   # the panel rattles on its screws
    put(y, torso(r, .25, 120, .2, .1), r.uniform(.13, .2), .28); return y
new('body.impact', slam, .85, 5)
def drag(r, d):
    n = N(d); e = np.minimum(1, T(n) / .035) * np.clip((d - T(n)) / .14, 0, 1); y = unit(rub(r, d, 380, 2300, 26, 1.3)) * .7 + unit(rub(r, d, 110, 420, 12, 1.)) * .8 + unit(rub(r, d, 1500, 4200, 60, 3.)) * .2
    for _ in range(r.integers(1, 4)): put(y, knock(r, ('latch', 'plastic')[r.integers(2)], .05, .4, r.uniform(.6, 1.1)), r.uniform(.03, d - .15), .12)   # a buckle finds the seams
    if r.random() < .5: y += creak(r, d, 38, 420, 5)[:n] * .1
    return y * e
new('body.scrape', drag, .52, 6)
def getup(r, d):
    y = mix(d, (fabric(r, .4, 4, 420, 3000), 0, .5), (dull(r, 200, 700, .06, .1), 0, .5), (fabric(r, .3, 3), d * .5, .3), (breathe(r, .28, False, 1, .2), .16, .1))   # palm down, knee, boots
    put(y, unit(step(r, 'tile', .2)), d * r.uniform(.3, .38), .42); put(y, unit(step(r, 'tile', .25)), d * r.uniform(.64, .72), .6); return y
new('body.getup', getup, .8, 4)

# ================================================================ throwing, swinging, hitting
new('item.throw', lambda r, d: mix(d, (wind(r, d, (260, 1150), .5, r.uniform(.36, .48)), 0, 1), (wind(r, d * .8, (700, 2600), .3, .5), .02, .3), (fabric(r, .22, 3), 0, .4), (dull(r, 250, 900, .03, .05), 0, .2)), .36, 5)
new('item.throw_heavy', lambda r, d: mix(d, (wind(r, d, (110, 520), .55, .5), 0, 1), (wind(r, d * .8, (380, 1300), .4, .55), .05, .4), (fabric(r, .4, 4, 350, 2600), 0, .5), (creak(r, .2, 50, 520, 7), .02, .1), (breathe(r, .26, False, .9, .3), .14, .22)), .55, 4)
new('item.swing_light', lambda r, d: mix(d, (wind(r, d, (420, 1900), .4, r.uniform(.5, .6), 2.8), 0, 1), (wind(r, d * .7, (1200, 3600), .22, .55, 3), d * .15, .35), (fabric(r, .14, 2), 0, .22)), .26, 6)
new('item.swing_heavy', lambda r, d: mix(d, (wind(r, d, (120, 620), .5, r.uniform(.52, .6), 2.6), 0, 1), (wind(r, d * .75, (420, 1700), .3, .55, 3), d * .14, .45), (sine(70 + 40 * hump(N(d), .55), N(d)) * hump(N(d), .55, 3), 0, .25), (fabric(r, .22, 3), 0, .25)), .42, 6)
def blade(r, d): n = N(d); e = hump(n, .52, 4); return mix(d, (wind(r, d, (1300, 4600), .22, .5, 3), 0, 1), (wind(r, d * .8, (600, 1800), .4, .5, 2.4), .01, .5), (wind(r, d * .5, (3800, 6800), .05, .5, 3), d * .22, .22), (fabric(r, .12, 2), 0, .18))
new('weapon.knife_swing', blade, .23, 6)
new('item.hit_body', lambda r, d: torso(r, d, r.uniform(108, 135), r.uniform(.45, .75)), .32, 7)
new('item.hit_body_heavy', lambda r, d: sat(mix(d, (torso(r, d, r.uniform(72, 86), .7, .18), 0, 1), (drop(r, 56, .4, .24, 1.4), .001, .42), (dull(r, 140, 520, .09, .16), .008, .6), (dull(r, 500, 2400, .03, .06), 0, .5), (breathe(r, .16, False, .9, .15, 0), .03, .07)), 1.35), .5, 5)
def carapace(r, d):   # plates over muscle: dry knock, wet weight, loose bone ticking
    y = mix(d, (bank(tap(r, 1.1, d, .3), [(r.uniform(290, 340), .06, 1), (520, .045, .8), (905, .03, .7), (1490, .02, .5), (2350, .012, .35)]), 0, .8), (torso(r, d, 82, .4, 0), .001, .9), (wetness(r, .16, 7, 180, 700), .015, .14), (crunch(r, .08, 12, 900, 3200), .002, .3))
    for _ in range(r.integers(2, 5)): put(y, knock(r, 'stone', .05, .5, r.uniform(.8, 1.7)), r.uniform(.05, .22), r.uniform(.04, .12))
    return y
new('item.hit_creature', carapace, .4, 5)
new('weapon.crowbar_hit', lambda r, d: mix(d, (torso(r, d, r.uniform(92, 108), .9, .16), 0, 1), (knock(r, 'tool_big', d, 1, r.uniform(.95, 1.05), .16), .001, .22), (dull(r, 700, 2600, .02, .04), 0, .35)), .4, 5)
new('weapon.knife_hit', lambda r, d: mix(d, (dull(r, 1400, 4800, .035, .07, .002), 0, .55), (rub(r, .09, 900, 3600, 140, 2.) * hump(N(.09), .2, 1), .004, .4), (torso(r, d - .01, 135, .3, .22), .006, .85), (knock(r, 'small_steel', .08, .6, .9, .2), .002, .1)), .3, 5)

def shatter(r, d, body, shard, tone, count, dust):
    """The object gives one last note, breaks in several cracks, and every shard then has its own small bounces."""
    y = mix(d, (knock(r, body, .15, 1, r.uniform(.92, 1.08), .5), 0, .8), (dull(r, 700, 9000, .022, .05, .0003), 0, .8), (drop(r, 170, .1, .05), 0, .3))
    for _ in range(r.integers(3, 6)): put(y, unit(dull(r, 1500, 9000, .008, .02, .0002)), r.uniform(.004, .04), r.uniform(.25, .6))
    for _ in range(count):
        f = np.exp(r.uniform(np.log(tone[0]), np.log(tone[1]))); t, gap, g = .015 + .16 * r.random() ** 1.3, r.uniform(.05, .16), r.uniform(.2, .8) * (tone[0] / f) ** .3
        while t < d - .06 and g > .02: put(y, knock(r, 'shard', .13, .7, f * r.uniform(.98, 1.02), shard), t, g); t += gap; gap *= r.uniform(.45, .7); g *= r.uniform(.35, .65)
    put(y, unit(crunch(r, d * .8, dust, 2200, 9000, (.001, .005), 1.9)), .01, .2); return y
new('item.shatter_ceramic', lambda r, d: lp(shatter(r, d, 'mug', .45, (1100, 4200), 13, 70), 8500, 1), .85, 5)
new('item.shatter_glass', lambda r, d: shatter(r, d, 'glass', 1.3, (2100, 6800), 15, 90), .95, 5)

# ================================================================ things that land. (thing, contacts, first gap, mass Hz, mass level, extra)
def lands(what, count=2, first=.08, ratio=.6, loss=.4, mass=0, mg=0., extra=None, sec=.45, pitch=(.95, 1.06), mute=1., top=None, ms=1.):
    def fn(r, d):
        p = r.uniform(*pitch); c = max(0, count + r.integers(-1, 2)); y = settle(r, lambda g: knock(r, what, min(d, sec), g, p * r.uniform(.96, 1.05), mute * r.uniform(.75, 1.15), ms), d, first, ratio, c, loss)
        if mg: put(y, unit(drop(r, mass * r.uniform(.93, 1.07), min(d, .28), .13, .9)), 0, mg)
        if extra: put(y, unit(extra(r, d)), .003, r.uniform(.8, 1.2) * .3)
        return lp(y, top) if top else y
    return fn
def rattles(what, count, lo, hi, sec=.08, bias=1.6): return lambda r, d: scatter(r, lambda: knock(r, what, sec, r.uniform(.3, .9), r.uniform(lo, hi), .8), d * .8, count, bias)
def ball(r, d, hard=1.):   # skin slaps, the air inside sings for a moment
    return mix(d, (bank(tap(r, 5.5, d, .05), [(r.uniform(92, 100), .13, .6), (r.uniform(172, 184), .11, 1), (318, .06, .7)]), 0, 1), (bank(tap(r, 1.6, d, .1), [(r.uniform(735, 775), .13, 1), (1180, .08, .5), (1690, .05, .3)]), .001, .16 * hard), (dull(r, 350, 1900, .018, .04), 0, .4 * hard), (drop(r, 84, .2, .08), 0, .15))
def bowling(r, d):
    n = N(d - .06); roll = lp(white(r, n), 230) * (.4 + .6 * np.abs(sine(np.linspace(11, 7, n), n))) * np.linspace(1, 0, n) ** 1.2
    return mix(d, (drop(r, r.uniform(54, 62), .45, .24, 1.2), 0, 1), (knock(r, 'stone', .1, 1, .55, 1.6, 2.), 0, .5), (bank(tap(r, 3, .3, .1), [(118, .12, 1), (205, .08, .7), (390, .04, .4)]), 0, .6), (roll, .06, .28))
def furniture(r, d):
    y = mix(d, (knock(r, 'case', .35, 1, r.uniform(.6, .72), 1.3, 1.), 0, 1), (knock(r, 'shell', .2, 1, .8), .002, .5), (drop(r, 72, .3, .14), 0, .4))
    for t in np.cumsum(r.uniform(.045, .12, 4)): put(y, knock(r, ('plastic', 'case', 'shell')[r.integers(3)], .2, .7, r.uniform(.7, 1.3)), t, r.uniform(.12, .42))
    put(y, unit(rattles('plastic', 9, .8, 1.5, .04)(r, d)), .03, .16); put(y, creak(r, .14, 70, 620, 9), .12, .08); return y
def food(r, d): return lp(mix(d, (bank(tap(r, 7, d, .1), [(165, .05, 1), (310, .035, .8), (560, .02, .5)]), 0, .8), (dull(r, 250, 1500, .035, .07, .002), 0, .4), (wetness(r, .1, 5, 220, 700), .008, .25), (crunch(r, .1, 9, 900, 2600), .01, .12)), 2600, 1)
def paper(r, d): return mix(d, (dull(r, 300, 1800, .035, .07), 0, .8), (bank(tap(r, 4, .1, .2), [(150, .04, 1), (310, .03, .6)]), 0, .5), (rub(r, d - .02, 900, 4800, 120, 2.2) * hump(N(d - .02), .2, 1), .004, .5), (dull(r, 500, 3000, .025, .05), r.uniform(.05, .09), .3))
def pillbox(r, d): y = settle(r, lambda g: knock(r, 'plastic', .1, g, 1.5), d, .08, .6, 2, .4) * .6; put(y, unit(rattles('pill', 20, .7, 1.4, .03, 1.5)(r, d)), .002, .65); return y
def soft(r, d): return lp(mix(d, (bank(tap(r, 7, d, .06), [(112, .06, 1), (205, .045, .8), (340, .03, .5)]), 0, .8), (rub(r, .13, 250, 1300, 60) * hump(N(.13), .15, 1), .001, .4), (fabric(r, d - .03, 2, 350, 1900), .02, .15)), 1700, 1)
def tank(r, d): return mix(d, (knock(r, 'tank', d, 1, r.uniform(.94, 1.05), .85), 0, .9), (drop(r, 62, .32, .2), 0, .75), (knock(r, 'tank', .3, .7, 1.03, .5), r.uniform(.11, .17), .3), (hiss(r, .3, 300, 1100, .02, .2), .02, .05), (knock(r, 'latch', .1, .7, .8), r.uniform(.03, .08), .16))   # valve and bracket
def toolbox(r, d): return mix(d, (knock(r, 'case', .4, 1, r.uniform(.82, .95), 1.3), 0, .9), (drop(r, 76, .26, .14), 0, .6), (knock(r, 'case', .25, .8, 1.05), r.uniform(.07, .11), .4), (scatter(r, lambda: knock(r, ('tool', 'small_steel', 'latch')[r.integers(3)], .14, r.uniform(.4, .9), r.uniform(.8, 1.5), .5), d * .85, 13, 1.5), .006, .42))
HITS = {   # name: (recipe, seconds)
    'ball': (ball, .3), 'bowling': (bowling, .6), 'furniture': (furniture, .6), 'food': (food, .2), 'paper': (paper, .22), 'pills': (pillbox, .4), 'soft': (soft, .2), 'tank': (tank, .75), 'toolbox': (toolbox, .6),
    'box': (lands('card', 1, .1, mass=78, mg=.5, extra=lambda r, d: rub(r, .1, 500, 2200, 90) * hump(N(.1), .2)), .28), 'can': (lands('can', 4, .075, .68, .55, extra=lambda r, d: crunch(r, .1, 12, 1500, 6000)), .38),
    'ceramic': (lands('mug', 2, .065, mass=150, mg=.22), .3), 'cutlery': (lands('cutlery', 5, .05, .74, .6, pitch=(.9, 1.15), mute=.7), .5), 'glass': (lands('glass', 3, .06, .66, .45, mute=.75, mass=300, mg=.12), .42),
    'metal_heavy': (lands('tool', 2, .085, mass=98, mg=.5, extra=lambda r, d: knock(r, 'gunsteel', .1, 1, .7)), .5), 'metal_light': (lands('small_steel', 4, .055, .7, .5), .4), 'pan': (lands('pan', 2, .1, .6, .35, mass=120, mg=.3, sec=.9, mute=.7), .9),
    'plastic': (lands('plastic', 3, .07), .28), 'plastic_heavy': (lands('shell', 1, .09, mass=94, mg=.6, extra=lambda r, d: wetness(r, .16, 6, 180, 420)), .3), 'pool': (lands('stone', 3, .08, .68, .42, pitch=(1.5, 1.6), mute=1.2, mass=210, mg=.18), .32),
    'rubber': (lands('rubber', 2, .1, .7, .4, extra=lambda r, d: dull(r, 400, 1700, .025, .05)), .32), 'wood': (lands('wood', 2, .08, mass=110, mg=.35), .34)}
for k, (fn, d_) in HITS.items(): new(f'prop.{k}_hit', fn, d_, 5)

# ================================================================ guns
def report(r, sec, size, bright, chest_=1.):
    """The shot itself. size 1 = twelve gauge. Pressure front, burning gas in three bands that die at different speeds, chest."""
    n = N(sec); t = T(n); tp = .0011 + .0019 * size; front = (1 - t / tp) * np.exp(-1.3 * t / tp) * np.minimum(1, t / .00008); lump = .75 + .25 * wander(r, n, 160)
    hi = hp(lp(white(r, n), 9500 * bright, 1), 2600, 1) * decay(n, .05, .0002); mid = bp(white(r, n), 420, 2600, 1) * (decay(n, .11 + .07 * size, .0004) + .16 * decay(n, .42, .01)); low = bp(white(r, n), 70, 460, 1) * (decay(n, .2 + .14 * size, .001) + .12 * decay(n, .6, .02))
    chest = sine((62 - 14 * size) * (1 + (1.5 + size) * np.exp(-t * 34)), n) * decay(n, .2 + .14 * size, .0012)
    return sat(unit(front) * 1.1 + unit(hi) * .8 * bright + unit(mid) * .8 * lump + unit(low) * (.45 + .3 * size) * lump + chest * (.32 + .34 * size) * chest_, 1.9, .1)
def walls(r, x, sec, slaps, wet, tail):
    """Steel corridors answer a shot: hard early slaps, each duller than the last, then a long dark roll that dies by itself."""
    y = buf(sec); put(y, x, 0); m = min(len(x), N(.09)); s = hp(x[:m], 240, 1) * decay(m, .07, .0005); t = r.uniform(.024, .036)
    for i in range(slaps): put(y, unit(lp(s, 5200 / (1 + i * .5), 1)), t, .5 * .74 ** i * r.uniform(.7, 1.25)); t += r.uniform(.022, .06) * (1 + .25 * i)
    k = N(tail); w = white(r, k); q = np.arange(k) / FS; roll = bp(w, 700, 3200, 1) * np.exp(-6.9 * q / (tail * .55)) * .8 + bp(w, 190, 800, 1) * np.exp(-6.9 * q / (tail * .85)) * 1.3 + bp(w, 60, 220, 1) * np.exp(-6.9 * q / tail) * 1.1
    roll = np.convolve(roll, np.ones(3) / 3, 'same') * (1 - np.exp(-q * 38)) * (.72 + .28 * wander(r, k, 7)); put(y, unit(roll), .012, wet)
    plate = ringing(r, FLOOR['metal'][0], lp(s, 1500), r.uniform(.75, .95), 5.); return y + fit(unit(plate) * decay(len(plate), .5), sec) * wet * .5   # deck plates shiver
def shotgun(r, d):
    y = walls(r, report(r, .7, 1., .85), d, 8, r.uniform(.34, .42), d * 1.1); put(y, knock(r, 'gunsteel', .05, 1, 1.2), 0, .22); put(y, unit(rattles('gunsteel', 4, .7, 1.1, .05)(r, .12)), .06, .06); return y
def pistol(r, d):
    y = walls(r, report(r, .5, .34, 1.1), d, 7, r.uniform(.27, .34), d * 1.1); put(y, knock(r, 'gunsteel', .05, 1, 1.5), 0, .25)
    put(y, knock(r, 'gunsteel', .09, 1, 1.05), r.uniform(.045, .055), .16); put(y, knock(r, 'gunsteel', .09, 1, 1.3), r.uniform(.1, .115), .13); return y   # the slide, back and home
new('weapon.shotgun_fire', shotgun, 2.2, 4, peak=.76); new('weapon.pistol_fire', pistol, 1.7, 4, peak=.74)
def distant(size, crack):
    """The same shot 25 blocks and several bulkheads away: no crack, the body arrives on several paths and rolls."""
    def fn(r, d):
        x = lp(report(r, .6, size, .4), crack, 1); y = buf(d); put(y, x, 0); t = r.uniform(.03, .06)
        for i in range(7):   # later paths have been round corners: smeared, never a second bang
            m = r.uniform(.1, .2) * (1 + .25 * i); put(y, unit(bp(white(r, N(m * 1.6)), 75, crack * .85 ** i, 1) * decay(N(m * 1.6), m * 1.5, m * .16)), t, .42 * .8 ** i * r.uniform(.7, 1.25)); t += r.uniform(.05, .13) * (1 + .3 * i)
        k = N(d); q = T(k); w = white(r, k); roll = bp(w, 130, 620, 1) * np.exp(-6.9 * q / (d * .75)) + bp(w, 48, 170, 1) * np.exp(-6.9 * q / (d * 1.1)) * 1.2; roll *= (1 - np.exp(-q * 22)) * (.45 + .55 * wander(r, k, 4.5))
        hull = ringing(r, thing(50, 74, 'plate', 9, 1.1, .8, .6), fit(lp(x, 400), d)); return lp(y + unit(roll) * .42 + unit(hull) * .16, crack * 1.5, 1)
    return fn
add('weapon.shotgun_far', distant(1., 520), db=-13, range=96, dur=3.2, var=4, sub='A distant shotgun', hd=True); add('weapon.pistol_far', distant(.34, 780), db=-16, range=88, dur=2.4, var=4, sub='A distant pistol', hd=True)

def slide(r, sec, lo=700, hi=3200): n = N(sec); return unit(rub(r, sec, lo, hi, 90, 1.2) * hump(n, .55, .8)) + unit(stickslip(r, sec, r.uniform(150, 240), .3, 3500)) * .25 * hump(n, .5, 1)
def clack(r, pitch=1., low=.5): return mix(.14, (knock(r, 'gunsteel', .13, 1, pitch, 1.1), 0, 1), (knock(r, 'shell', .1, 1, pitch * 1.1, 1), .0015, low), (knock(r, 'gunsteel', .08, .8, pitch * 1.35), r.uniform(.009, .016), .4))
def pump(r, d):   # starts mid-stroke (the shell leaves), hits the back stop, rests, runs home and locks: same times as the animated fore-end
    b, h = r.uniform(.03, .04), r.uniform(.33, .36); return mix(d, (knock(r, 'latch', .06, .8, .8), 0, .35), (slide(r, .05), 0, .25), (clack(r, r.uniform(.8, .88), .7), b, .85), (knock(r, 'small_steel', .1, .6, 1.2, .4), b + .03, .1), (slide(r, .17), h - .17, .22), (knock(r, 'pill', .04, .7, .5), h - .1, .14), (clack(r, r.uniform(1.02, 1.12), .8), h, 1), (knock(r, 'latch', .08, 1, .95), h + r.uniform(.024, .034), .4), (fabric(r, .3, 2), .05, .06))
new('weapon.shotgun_pump', pump, .52, 4)
new('weapon.empty_click', lambda r, d: mix(d, (knock(r, 'latch', .06, .8, 1.25), 0, .35), (knock(r, 'gunsteel', .1, 1, r.uniform(1.25, 1.4), .8), r.uniform(.012, .018), 1), (knock(r, 'shell', .06, .7, 1.5), .014, .3), (knock(r, 'latch', .05, .6, .9), r.uniform(.07, .085), .16)), .14, 4)   # sear, hammer, trigger back
def spark(r, g=1.): return unit(bp(tap(r, .05, .03, 2.), 900, 8000, 1) + dull(r, 700, 6000, .014, .03, .0001) * 1.2) * g
def arcs(r, sec, rate, drop_=.1, buzz=.05):
    """High tension jumping a gap: separate snaps at a nervous rate, each with its own path, and a transformer that strains."""
    y = buf(sec); t = 0.
    while t < sec - .02:
        if r.random() > drop_: put(y, spark(r), t, r.uniform(.35, 1)); put(y, unit(dull(r, 400, 1500, .01, .02)), t, .3)
        if r.random() < .2: put(y, spark(r), t + r.uniform(.003, .009), .5)
        t += r.uniform(.6, 1.4) / rate
    n = N(sec); return y + unit(tract(saw(98, n, .7, 30), [(390, 5, 1), (1150, 6, .6)])) * buzz * (.5 + .5 * wander(r, n, 20)) + unit(crackle(r, sec, 260, 1300, 7000)) * .22
def taser(r, d):
    y = mix(d, (dull(r, 300, 6000, .045, .1, .0002), 0, 1), (drop(r, 120, .12, .07), 0, .7), (knock(r, 'plastic', .06, 1, 1.1), 0, .4), (hiss(r, .16, 1500, 6000, .002, .13), .008, .3), (wind(r, .13, (1500, 4200), .15, .3), .01, .22))
    a = arcs(r, d - .07, r.uniform(23, 28)); put(y, a * np.linspace(1, .35, len(a)) * adsr(len(a), .002, .08), .07, .6); return y
new('weapon.taser_fire', taser, .9, 4); new('weapon.taser_arc', lambda r, d: arcs(r, d, r.uniform(19, 26), .14, .06) * adsr(N(d), .002, .12), 1., 4)
def zap(r, d): y = arcs(r, d - .02, 34, .3, .05) * np.exp(-T(N(d - .02)) * 9); y = fit(y, d); put(y, spark(r), 0, 1.2); put(y, unit(dull(r, 250, 1800, .03, .06)), 0, .6); put(y, unit(tract(saw(98, N(.2), .8, 20), [(196, 4, 1), (420, 5, .5)]) * decay(N(.2), .14)), 0, .3); return y
new('prop.battery_zap', zap, .36, 5)
def shell(r, d):   # one contact; the game plays one per bounce
    p = r.uniform(.9, 1.1); return mix(d, (knock(r, 'brass', .2, 1, p), 0, .7), (knock(r, 'plastic', .06, .8, 1.9), 0, .6), (knock(r, 'brass', .12, .6, p * 1.04, .7), r.uniform(.028, .06), .3), (knock(r, 'brass', .08, .4, p * .97, .5), r.uniform(.075, .11), .12))
new('weapon.shell', shell, .24, 7)
def ricochet(r, d):
    n = N(d); t = T(n); f = r.uniform(2100, 2900) * np.exp(-t * r.uniform(1.3, 2.6)); spin = r.uniform(24, 40) * (1 - .4 * t / d); p = 2 * np.pi * np.cumsum(f * (1 + .035 * sine(spin, n))) / FS; q = lp(white(r, n), 60, 1); q = 1 + .18 * q / np.std(q)
    whine = (np.sin(p) * q + .3 * np.sin(p * 1.51 + 1)) * (.55 + .45 * sine(spin, n, 1)) * decay(n, d * .95, .012)
    return mix(d, (knock(r, 'tool', .12, 1, r.uniform(1.6, 2.1), .5), 0, .9), (dull(r, 900, 7000, .012, .03, .0002), 0, .7), (whine, .004, .75), (wind(r, d * .8, (900, 2600), .2, .15, 1.5), .005, .14))
new('weapon.ricochet', ricochet, .55, 6)
new('weapon.impact_metal', lambda r, d: mix(d, (dull(r, 700, 8000, .012, .03, .0002), 0, 1), (knock(r, 'sheet', d, 1, r.uniform(1.8, 2.7), .7, .4), 0, .75), (knock(r, 'tool', .15, 1, r.uniform(1., 1.5), .4), .0005, .4), (drop(r, 150, .1, .06), 0, .4), (crunch(r, .12, 9, 2500, 8000, (.001, .004)), .02, .1)), .34, 6)
new('weapon.impact_soft', lambda r, d: mix(d, (bank(tap(r, 1.8, .15, .15), [(r.uniform(150, 185), .06, 1), (330, .045, .8), (610, .03, .5), (1150, .018, .3)]), 0, 1), (dull(r, 500, 3000, .016, .04, .0003), 0, .5), (crunch(r, .1, 12, 700, 2800), .012, .16)), .2, 4)
def embed(r, d):
    n = N(d - .004); f = r.uniform(118, 142); wob = decay(n, d * .85, .003); tw = (sine(f, n) + .55 * sine(f * 2.02, n) + .5 * sine(f * 6.27 * (1 + .003 * sine(f, n)), n) * decay(n, .16)) * wob * (1 + .4 * sine(r.uniform(17, 24), n)) + rub(r, d - .004, 300, 1500, 90) * wob * .5 * np.abs(sine(f / 2, n))   # the handle wags on the blade
    return mix(d, (knock(r, 'wood', .2, 1, r.uniform(1., 1.15), 1.1, .7), 0, 1), (dull(r, 900, 5000, .016, .04, .0003), 0, .5), (drop(r, 120, .14, .08), 0, .5), (tw, .004, .32), (knock(r, 'small_steel', .3, .8, .85, .8), .001, .16))
new('weapon.knife_embed', embed, .5, 4)
new('weapon.knife_pull', lambda r, d: mix(d, (dull(r, 300, 1500, .04, .08), 0, .5), (creak(r, .13, 85, 700, 8, .6), 0, .45), (rub(r, .15, 1100, 4200, 110) * hump(N(.15), .8, 1), .02, .5), (knock(r, 'small_steel', .2, .7, .95, .9), .15, .3), (wind(r, .12, (900, 2600), .3), .15, .25)), .36, 4)
new('weapon.crowbar_clang', lambda r, d: mix(d, (knock(r, 'tool_big', d, 1, r.uniform(.94, 1.06), 1.1), 0, .85), (knock(r, 'sheet', .4, 1, r.uniform(1.1, 1.5), .8), .001, .45), (drop(r, 105, .16, .09), 0, .4), (dull(r, 1200, 7000, .01, .03, .0002), 0, .5), (knock(r, 'tool_big', .3, .6, 1.03, .5), r.uniform(.05, .09), .18)), 1., 5)

# ================================================================ everyday things in use
def eat(r, d):
    y = mix(d, (crunch(r, .1, 34, 500, 2800, (.004, .012)), 0, .8), (dull(r, 250, 900, .04, .07, .003), 0, .5), (wetness(r, .08, 4), .03, .25)); t = .3
    while t < d - .14:   # chewing behind closed lips: duller, uneven, softer each time
        c = lp(crunch(r, .11, 30, 350, 1500, (.005, .016)) * hump(N(.11), .35, 1), 1500); put(y, unit(c), t, .5 * (1 - .45 * t / d)); put(y, unit(wetness(r, .09, 5, 200, 700)), t + .03, .16); t += r.uniform(.19, .27)
    return y
new('prop.eat', eat, 1.1, 5)
def gulp(r, f=170):
    """A throat closing and opening: noise in a resonance that climbs, between two soft wet stops. Not a whistle."""
    n = N(.13); fc = f * curve(n, (0, 1.), (.4, 1.2), (.7, 2.), (1, 2.3)); q = lp(white(r, n + 800), 75, 1)[800:]; p = 2 * np.pi * np.cumsum(fc) / FS; v = (q * np.sin(p) + lp(white(r, n + 800), 75, 1)[800:] * np.cos(p)) * hump(n, .45, 1.2)
    return mix(.15, (v, 0, 1), (v * sine(fc * 1.7, n), 0, .3), (dull(r, 180, 900, .025, .05, .002), 0, .55), (dull(r, 400, 1900, .016, .03, .001), r.uniform(.085, .105), .4), (rub(r, .1, 300, 1500, 70, 2.), .01, .25))
new('prop.swallow', lambda r, d: mix(d, (gulp(r, r.uniform(150, 185)), 0, 1), (dull(r, 300, 1100, .02, .04), .05, .3), (wetness(r, .05, 2, 350, 700), .06, .2), (breathe(r, .28, False, .95, .3), .17, .28)), .5, 4)
def drink(r, d):
    y = unit(rub(r, .26, 900, 3400, 40) * hump(N(.26), .3, 1)) * .3; y = fit(y, d); put(y, knock(r, 'can', .05, .5, 1.2), 0, .14); t = .2
    while t < d - .16: put(y, unit(gulp(r, r.uniform(140, 175))), t, .9); put(y, unit(wetness(r, .1, 4, 260, 800)), t + .07, .25); t += r.uniform(.23, .28)
    return y
new('prop.drink', drink, .92, 4)
new('prop.soda_shake', lambda r, d: mix(d, (lp(wetness(r, d - .02, 14, 220, 760), 1800), 0, 1), (rub(r, .14, 350, 1700, 45) * hump(N(.14), .4, 1), .01, .45), (knock(r, 'can', .06, .5, .8, .6), .002, .25), (fabric(r, .14, 2), 0, .12)), .25, 6)
def opened(r, d): n = N(d); return mix(d, (knock(r, 'can', .1, 1, 1.35), 0, .8), (dull(r, 1500, 8000, .02, .04, .0002), .004, .9), (hiss(r, d - .02, 2200, 9000, .003, .1) * np.exp(-T(N(d - .02)) * 7), .012, .5), (knock(r, 'can', .1, .9, .85), r.uniform(.075, .1), .5), (crackle(r, d - .1, 170, 3000, 10000) * np.linspace(1, .1, N(d - .1)) ** 1.5, .1, .16), (wetness(r, .3, 6, 400, 1100), .12, .1))
new('prop.soda_open', opened, .75, 3)
def spray(r, d):   # pressure falls: bright jet, then spluttering foam
    n = N(d); s = np.linspace(0, 1, n); jet = bp(white(r, n), 1600, 8500, 1) * (1 - s) ** .8 + bp(white(r, n), 450, 2400, 1) * (.35 + .5 * s); gate = 1 - s * .9 * (wander(r, n, 19) > .55 - .15 * s); gate = lp(gate, 90, 1)
    return mix(d, (jet * gate * adsr(n, .008, .5), 0, 1), (wetness(r, d - .1, 34, 280, 1100, .8), .05, .22), (crackle(r, d, 140, 2500, 9000) * s, 0, .1), (dull(r, 500, 6000, .03, .06, .0004), 0, .6))
new('prop.soda_spray', spray, 2., 3)
def squirt(r, d): n = N(d); f = curve(n, (0, 520), (.5, 760), (1, 420)); a = rub(r, d, 350, 2400, 48, 2.2) * hump(n, .3, .9); return mix(d, (a, 0, 1), (stickslip(r, d, f * .16, .5, 2600) * hump(n, .45, 1), 0, .3), (wetness(r, d - .04, 8, 260, 900), .01, .35), (creak(r, .08, 60, 500, 5), d - .1, .1))
new('prop.squirt', squirt, .34, 5)
new('prop.peel', lambda r, d: mix(d, (crunch(r, .05, 6, 500, 2200), 0, .7), (rub(r, d - .06, 450, 2600, 70, 2.) * curve(N(d - .06), (0, .2), (.3, 1), (.45, .3), (.75, .9), (1, 0)), .02, .8), (wetness(r, d * .7, 6, 300, 900), .04, .2)), .5, 4)
def slip(r, d):
    n = N(.3); f = np.geomspace(r.uniform(190, 240), r.uniform(560, 720), n); sq = unit(tract(stickslip(r, .3, f, .07, 5000), [(620, 4, 1), (1350, 5, .7), (2400, 6, .3)])) * hump(n, .6, 1.2)
    return mix(d, (wetness(r, .08, 6, 250, 800), 0, .6), (dull(r, 300, 1600, .04, .08, .001), 0, .7), (sq, .015, .6), (wind(r, .3, (220, 900), .5, .5), .14, .4), (fabric(r, .34, 4), .1, .35))
new('prop.slip', slip, .52, 4)
def ext(r, d):   # retriggered every .45 s while held: flat middle, ends that cross over
    n = N(d); e = np.sin(np.clip(T(n) / .05, 0, 1) * np.pi / 2) * np.cos(np.clip((T(n) - .45) / (d - .45), 0, 1) * np.pi / 2); x = white(r, n + 2000); a = bp(x, 380, 2100, 1)[2000:]; b = bp(x, 2200, 7500, 1)[2000:]; horn = tract(x, [(310, 5, 1), (840, 6, .7), (1420, 7, .5)])[2000:]
    return (a / np.std(a) * .5 + b / np.std(b) * .28 + horn / np.std(horn) * .4 + lp(x, 170)[2000:] / np.std(lp(x, 170)) * .3) * (.86 + .14 * wander(r, n, 30)) * e
new('prop.extinguisher', ext, .56, 5)
def ext_empty(r, d): n = N(d); g = lp((wander(r, n, 26) > np.linspace(.3, .75, n)).astype(float), 160, 1); return mix(d, (bp(white(r, n), 500, 4200, 1) * g * np.linspace(1, .25, n), 0, 1), (knock(r, 'latch', .08, 1, .7), 0, .5), (hiss(r, d, 900, 3500, .01, .3) * np.exp(-T(n) * 6), 0, .4), (wetness(r, d * .8, 5, 220, 600), .05, .15))
new('prop.extinguisher_empty', ext_empty, .5, 4)

# ---- small electronics: every tone comes out of a cheap speaker in a plastic case, never straight from an oscillator
def speaker(r, x, f=1900, dirt=1.6): y = drive(unit(x), dirt); y = bp(y, 420, 5200, 1) + reso(y, f, 3) * .8 + reso(y, f * 1.63, 5) * .4; return unit(y)
def beep(r, f, sec, rel=.03, wob=.0): n = N(sec); c = f * (1 + wob * np.exp(-T(n) * 60)); return (sine(c, n) + .28 * sine(3 * c, n) + .12 * sine(5 * c, n)) * adsr(n, .003, rel)
def scan(r, d):
    n = N(.42); motor = bp(saw(np.linspace(150, 230, n), n, .8, 24) + white(r, n) * .6, 500, 2600, 1) * hump(n, .5, 1); return mix(d, (knock(r, 'key', .05, .9, 1.1), 0, .5), (motor, .01, .16), (speaker(r, beep(r, 640, .11, .05, -.03)), .035, .5), (speaker(r, beep(r, 905, .16, .1, -.03)), .29, .55), (knock(r, 'key', .04, .6, 1.4), .46, .1))
new('prop.scan', scan, .56, 2)
new('prop.monitor_beep', lambda r, d: mix(d, (speaker(r, beep(r, r.uniform(815, 830), .11, .05, .04), 1500), .002, 1), (knock(r, 'key', .03, .5, 1.6), 0, .25), (speaker(r, beep(r, 412, .11, .07)), .002, .25)), .16, 3)
def dial(r, d):
    y = buf(d); L, H = [697, 770, 852, 941], [1209, 1336, 1477]
    for i in range(3): n = N(.085); t = i * (d - .02) / 3 + r.uniform(0, .012) * (i > 0); put(y, knock(r, 'key', .05, .8, r.uniform(.9, 1.1)), t, .5); put(y, speaker(r, (sine(L[r.integers(4)], n) + sine(H[r.integers(3)], n)) * adsr(n, .004, .012), 1300, 2.), t + .012, .45); put(y, knock(r, 'key', .04, .5, 1.25), t + .1, .15)
    return y
new('prop.phone_dial', dial, .52, 4)
BELL = [thing(60, 830, 'plate', 9, .8, .4, -.1, .75), thing(61, 985, 'plate', 9, .8, .4, -.1, .75)]
def bell(r, d):
    y = buf(d); t, i = 0., 0   # clapper between two worn gongs, in a hollow case
    while t < .92: put(y, unit(ringing(r, BELL[i % 2], tap(r, .3, d - t, .15), 1, 1, .003)), t, r.uniform(.42, .6)); put(y, knock(r, 'shell', .05, .5, 1.6), t, .16); t += r.uniform(.047, .053); i += 1
    return comp(bp(y, 380, 7000, 1) + lp(y, 900) * .3, .4, 2.5) * adsr(N(d), .001, .15)
new('prop.phone_ring', bell, 1.6, 2)
new('prop.phone_pick', lambda r, d: mix(d, (knock(r, 'shell', .1, .9, 1.5), 0, .9), (knock(r, 'latch', .06, .7, .8), r.uniform(.03, .045), .35), (knock(r, 'plastic', .06, .6, .9), r.uniform(.08, .11), .3), (rub(r, .12, 600, 2400, 60) * hump(N(.12), .4), .01, .12)), .24, 4)
def press(up, pitch, low=.4): return lambda r, d: mix(d, (knock(r, 'key', .05, 1, pitch * r.uniform(.93, 1.08)), 0, 1), (knock(r, 'shell', .05, .8, 1.7), .001, low), (knock(r, 'key', .04, .6, pitch * 1.3), up * r.uniform(.85, 1.2), .3))
new('prop.click', press(.06, 1.7, .15), .11, 6); new('prop.calc_key', press(.05, .8, .5), .09, 5)
def typing(r, d):
    y = buf(d); t = 0.
    for _ in range(r.integers(2, 4)): put(y, press(.055, .85, .7)(r, .12), t, r.uniform(.55, 1)); t += r.uniform(.055, .1)
    return y
new('prop.typing', typing, .3, 7)
new('prop.stapler', lambda r, d: mix(d, (creak(r, .04, 160, 1100, 6), 0, .2), (knock(r, 'gunsteel', .1, 1, 1.15, .8), .012, 1), (knock(r, 'shell', .1, 1, 1.2), .013, .6), (knock(r, 'latch', .07, .8, 1.1), r.uniform(.085, .11), .45), (rub(r, .05, 900, 3500, 80), .02, .12)), .22, 5)
new('prop.briefcase', lambda r, d: mix(d, (clack(r, r.uniform(1.2, 1.35), .5), 0, .9), (knock(r, 'wood', .12, .8, .8), .002, .35), (clack(r, r.uniform(1.1, 1.25), .5), r.uniform(.13, .17), .8), (creak(r, .14, 48, 520, 8), .24, .14), (fabric(r, .12, 2), .24, .06)), .42, 4)
new('prop.pills', lambda r, d: mix(d, (rattles('pill', 17, .75, 1.35, .03, .9)(r, d - .02), 0, 1), (rattles('plastic', 5, 1.3, 1.7, .05, 1.)(r, d), 0, .35), (fabric(r, .12, 1), 0, .08)), .3, 6)
new('prop.papers', lambda r, d: mix(d, (paper(r, .16), 0, .7), *[(rub(r, m, 700 * k, 3800 * k, r.uniform(60, 120), 2.) * hump(N(m), .35, 1), t, g) for m, k, t, g in zip(r.uniform(.12, .26, 7), r.uniform(.7, 1.35, 7), d * .72 * r.random(7), r.uniform(.25, .7, 7))], *[(dull(r, 500, 3500, .02, .04), t, .3) for t in r.uniform(.1, d - .1, 4)]), .95, 4)
new('prop.glove_slap', lambda r, d: mix(d, (dull(r, 600, 4200, .02, .05, .0002), 0, 1), (bank(tap(r, 1.6, .16, .2), [(210, .05, 1), (430, .035, .8), (890, .022, .6)]), 0, .8), (unit(sine(np.linspace(270, 210, N(.1)), N(.1))) * decay(N(.1), .08), .006, .16), (dull(r, 500, 2500, .015, .03), r.uniform(.03, .05), .25)), .2, 5)
new('prop.jar_tap', lambda r, d: mix(d, *[(mix(.2, (knock(r, 'jar', .2, g, 1, .9), 0, 1), (knock(r, 'pill', .02, .8, .6), 0, .4)), t, g) for t, g in ((0, 1), (r.uniform(.1, .13), r.uniform(.6, .95)))]), .3, 5)
def specimen(r, d):   # something small, wet and startled; the jar takes the highs away
    y = wetness(r, d - .05, 10, 420, 1500) * 1.; t = 0.
    for _ in range(r.integers(2, 5)): m = N(r.uniform(.03, .07)); f = r.uniform(780, 1500); v = tract(saw(f * curve(m, (0, 1), (.4, 1.35), (1, .8)) * (1 + .1 * wander(r, m, 150, -1, 1)), m, 1.1, 8) + white(r, m) * .5, [(1250, 4, 1), (2300, 6, .4)]) * hump(m, .3, 1); y = put(fit(y, d), unit(v), t, r.uniform(.35, .7)); t += r.uniform(.06, .12)
    return lp(y, 2600) + unit(ringing(r, THINGS['jar'][0], y, 1, .7)) * .3
new('prop.jar_creature', specimen, .42, 5)
def dribble(r, d): return mix(d, (ball(r, .32), 0, 1), (dull(r, 220, 1100, .03, .06, .002), .33 * r.uniform(.93, 1.07), .22), (bank(tap(r, 6, .1, .05), [(125, .05, 1), (260, .03, .5)]), .33, .2))
new('prop.dribble', dribble, .46, 5)
def reed(r, f, sec, forms, air=.25, grit=.25):
    n = N(sec); s = saw(f * (1 + .02 * wander(r, n, 60, -1, 1)), n, .85, 28); s = s * (1 - grit + grit * np.sign(sine(np.asarray(f) / 2, n))) + white(r, n) * air; return unit(tract(drive(unit(s), 1.5), forms))
TOY = [(1050, 3.5, 1), (1900, 5, .7), (3300, 6, .3)]
def quack(r, sec, g=1.): n = N(sec); return reed(r, r.uniform(700, 790) * curve(n, (0, .72), (.25, 1.22), (.7, 1.05), (1, .7)), sec, TOY, .3, .2) * hump(n, .16, .8) * g
def duck(r, d): a = r.uniform(.1, .14); return mix(d, (dull(r, 400, 2500, .015, .03), 0, .2), (quack(r, a), .002, 1), (rub(r, .1, 900, 3800, 50), a, .14), (quack(r, .08), a + r.uniform(.045, .07), .4))   # pressed, then it breathes in
new('prop.duck', duck, .32, 5)
new('prop.squeak_hit', lambda r, d: mix(d, (knock(r, 'rubber', .16, 1, 1.5), 0, .9), (quack(r, r.uniform(.05, .08)), .008, .5), (knock(r, 'rubber', .12, .6, 1.7), r.uniform(.11, .15), .35), (quack(r, .035), .15, .14)), .32, 5)
def chicken(r, d):
    n = N(d - .16); f = r.uniform(480, 590) * curve(n, (0, .7), (.12, 1.3), (.45, 1.42), (.8, 1.15), (1, .6)) * (1 + .05 * sine(r.uniform(9, 14), n)); v = reed(r, f, d - .16, [(980, 3.5, 1), (1750, 4, .9), (2900, 6, .35)], .4, .45) * adsr(n, .012, .16)
    return mix(d, (dull(r, 300, 1800, .03, .05), 0, .3), (v, .002, 1), (rub(r, .16, 900, 3500, 30) * hump(N(.16), .4), d - .17, .16))
new('prop.chicken', chicken, .9, 5)
def honk(r, d): n = N(.24); f = r.uniform(268, 292) * curve(n, (0, .85), (.15, 1.05), (.7, 1), (1, .82)); return mix(d, (reed(r, f, .24, [(560, 4, 1), (1180, 4, .9), (2100, 5, .4)], .12, .1) * adsr(n, .012, .06), 0, 1), (rub(r, .12, 500, 2400, 40) * hump(N(.12), .4), .25, .1), (knock(r, 'small_steel', .1, .4, .6), .23, .04), (dull(r, 250, 900, .03, .05), 0, .15))
new('prop.bulb_horn', honk, .42, 4)
def horn(r, d):
    n = N(d); f = r.uniform(405, 420) * (1 - .12 * np.exp(-T(n) * 45)) * (1 - .1 * np.clip((T(n) - d + .12) / .12, 0, 1)); x = saw(f, n, .55, 26) + .7 * saw(f * 1.006, n, .7, 20) + .45 * saw(f * 1.19, n, .8, 16); y = tract(drive(unit(x), 2.2), [(830, 2.5, 1), (1650, 3, .7), (2700, 4, .3)])
    return mix(d, (y * adsr(n, .014, .12) * (.93 + .07 * wander(r, n, 25)), 0, 1), (hiss(r, d, 1800, 6500, .003, .1), 0, .12), (dull(r, 300, 3000, .03, .06), 0, .3))
new('prop.air_horn', horn, 1.15, 3)
new('prop.foam_fire', lambda r, d: mix(d, (knock(r, 'plastic', .1, 1, .95), 0, .9), (dull(r, 260, 1900, .035, .08, .0008), .003, .9), (unit(ringing(r, [(310, .13, 1), (655, .1, .6), (1130, .07, .4)], tap(r, .5, .2, .2), 1, 1, .01)), .002, .3), (wind(r, .14, (500, 1500), .4, .2, 1.6), .008, .35), (knock(r, 'key', .05, .7, 1.1), r.uniform(.07, .09), .2)), .24, 5)
new('prop.foam_load', lambda r, d: mix(d, (rub(r, .1, 450, 1900, 70) * hump(N(.1), .6), 0, .6), (dull(r, 250, 900, .02, .04), 0, .3), (knock(r, 'key', .06, .9, .8), r.uniform(.09, .11), 1), (knock(r, 'plastic', .06, .7, .8), .102, .4)), .2, 4)
def toot(r, d): n = N(d - .06); f = r.uniform(196, 235) * curve(n, (0, .92), (.15, 1), (.8, 1.03), (1, .9)); return mix(d, (reed(r, f, d - .06, [(410, 7, 1), (830, 8, .55), (1350, 8, .2)], .18, .08) * adsr(n, .025, .12), 0, 1), (breathe(r, .16, False, .8, .3), 0, .16), (knock(r, 'rubber', .1, .5, 1.2), .0, .12))   # lips buzzing into a plastic cone
new('prop.cone_toot', toot, .5, 3)
def mop(r, d): n = N(d); return mix(d, (rub(r, d, 280, 1500, 24, 1.3) * hump(n, .4, 1.1), 0, 1), (rub(r, d, 1500, 4200, 90, 2.5) * hump(n, .45, 1.3), 0, .35), (wetness(r, d - .05, 15, 200, 800), .01, .3), (dull(r, 180, 800, .05, .08, .003), 0, .5), (creak(r, .1, 60, 700, 6), d * .5, .06))
new('prop.mop', mop, .46, 5)
new('prop.plush', lambda r, d: lp(mix(d, (rub(r, d, 300, 1500, 35) * hump(N(d), .35, 1), 0, 1), (bank(tap(r, 10, .15, .05), [(110, .06, 1), (210, .04, .5)]), 0, .45), (crunch(r, d * .7, 14, 500, 1700), .03, .16)), 2300, 1), .3, 4)
new('prop.syringe', lambda r, d: mix(d, (knock(r, 'pill', .03, .8, .8), 0, .4), (creak(r, .1, 190, 1300, 5), .003, .3), (bp(white(r, N(.16)), 1300, 5200, 1) * hump(N(.16), .3, 1), .02, .8), (knock(r, 'plastic', .05, .8, 1.7), .165, .45)), .24, 4)
