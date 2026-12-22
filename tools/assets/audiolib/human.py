"""People, props, weapons and interface. Each recipe takes a seeded generator and a length in seconds."""
from dsp import *
R = {}
def rec(names, db=-24, rng=16, dur=None, var=None, sub=None, **o):
    def deco(fn):
        for n in names.split(): R[n] = dict(fn=fn, db=db, range=rng, dur=dur, var=var, sub=sub, **o)
        return fn
    return deco
def add(names, fn, **o):
    for n in names.split(): R[n] = {'db': -24, 'range': 16, 'dur': None, 'var': None, 'sub': None, **o, 'fn': fn}

# ---------------------------------------------------------------- footsteps: heel, sole roll, toe, then the surface answers
SURF = {   # material, pitch, ring, body thud Hz, thud level, scuff band, scuff level, level of the modal part
    'tile': ('stone', 780, .8, 105, .55, (1800, 7000), .22, .5), 'metal': ('iron', 240, .55, 85, .6, (1200, 6000), .16, .6),
    'grate': ('sheet', 620, .8, 95, .35, (2200, 9000), .2, .75), 'glass': ('laminate', 980, .9, 120, .6, (2500, 9000), .1, .5),
    'wood': ('wood', 190, 1.1, 95, .6, (900, 4500), .15, .65), 'carpet': ('card', 130, .5, 80, .75, (400, 2200), .35, .12),
    'soft': ('card', 110, .4, 75, .55, (700, 5500), .6, .08)}
def footfall(r, s, sec, w=1.0):
    mat, f, ring, tf, tl, scb, sc, ml = SURF[s]; y = buf(sec); f *= r.uniform(.9, 1.12); toe = r.uniform(.055, .085)
    for at, g in ((0, 1), (toe, r.uniform(.4, .6))):
        put(y, strike(r, mat, f * r.uniform(.96, 1.05), min(sec, .3), .6 * w, ring=ring, hard=.75 if at else 1), at, g * ml)
        put(y, thud(r, tf * r.uniform(.9, 1.1), .16, 1.5, .09, .8), at, g * tl * w)
    n = N(.09); put(y, bp(white(r, n), *scb, 1) * hump(n, .3, 1.2), .012, sc)
    if s == 'grate': put(y, scatter(r, lambda: strike(r, 'sheet', r.uniform(900, 1700), .12, .4), .16, 5), .01, .3)
    if s == 'soft': put(y, scatter(r, lambda: bp(white(r, N(.012)), 1200, 6500, 1) * decay(N(.012), .012), .15, 26, 1.3), 0, .5)
    if s in ('carpet', 'soft'): y = lp(y, 3800 if s == 'soft' else 1900)
    return y + np.pad(cloth(r, min(sec, .2), 3000, 1) * .05, (0, len(y)))[:len(y)]
for s in SURF:
    q = {'carpet': -33, 'soft': -31, 'grate': -27, 'metal': -28}.get(s, -29)
    add('step.' + s, lambda r, d, s=s: footfall(r, s, d), db=q, range=20, dur=.27, var=5, sub='Footsteps')
    def land(r, d, s=s):
        y = buf(d); g = r.uniform(.018, .04); put(y, footfall(r, s, .28, 1.6), 0, .8); put(y, footfall(r, s, .28, 1.6), g, .8)
        put(y, thud(r, 62, .25, 1.9, .16, .5), 0, .9); put(y, cloth(r, min(.3, d - .06), 3200), .05, .22)
        if s == 'metal': put(y, strike(r, 'iron', 120, d, 1, ring=1.3), 0, .35)
        return y if s != 'carpet' else lp(y, 1500)
    add('player.land_' + s, land, db=q + 7, range=26, dur=.45, var=3, sub='Someone lands')

@rec('player.step_overhead station.step_overhead', -31, 18, .4, 5, 'Footsteps overhead')
def _(r, d): return lp(strike(r, 'iron', 95 * r.uniform(.9, 1.1), d, .7, ring=1.2) * .5 + np.pad(thud(r, 70, .2), (0, N(d) - N(.2))), 650)
CLOTH = [('player.swap item.swap', .25, 3500, 2, .10), ('player.inspect', .35, 3000, 3, .05), ('weapon.aim', .2, 4500, 2, .2), ('item.drop', .15, 3000, 1, .1), ('item.pickup lobby.pickup player.pickup', .2, 3500, 1, .35), ('player.crouch', .3, 2600, 2, 0), ('player.cloth', .3, 3400, 2, 0)]
for names, d0, br, st, tap in CLOTH:
    for n in names.split():
        add(n, lambda r, d, br=br, st=st, tap=tap: cloth(r, d, br, st) + (np.pad(strike(r, 'plastic', r.uniform(260, 420), .06, .4), (N(d * .25), N(d)))[:N(d)] * tap if tap else 0), db=-34, range=10, dur=d0, var=3)
@rec('player.bump', -29, 14, .3, 3, 'Bodies collide')
def _(r, d): return lp(thud(r, 95, d, 1.4, .1, 1), 1400) + cloth(r, d, 2600) * .25

# breath: mouth formants, no pitch
EXH, INH = [(520, 3, 1), (1150, 5, .8), (2500, 6, .4), (3400, 7, .2)], [(700, 3, .7), (1650, 5, 1), (2900, 6, .6), (4200, 7, .35)]
@rec('player.breath_heavy player.exhausted player.breath', -30, 14, 1.5, 4, 'Heavy breathing')
def _(r, d):
    y = buf(d); k = r.uniform(.92, 1.08); f = lambda F: [(a * k, b, c) for a, b, c in F]
    put(y, breath(r, d * .5, f(EXH), .22), 0, 1); put(y, breath(r, d * .4, f(INH), .6, 7000), d * .56, .7); return y
@rec('player.hurt', -22, 26, .4, 5, 'Someone is hurt')
def _(r, d):
    f = r.uniform(165, 205); v = vocal(r, d * .8, f * 1.18, f * .72, [(r.uniform(560, 700), 6, 1), (r.uniform(1050, 1300), 9, .7), (2600, 9, .3), (3500, 9, .15)], .05, .3, 1.2, .012, d * .45)
    y = buf(d); put(y, unit(v), .015); put(y, unit(breath(r, d * .35, EXH, .15)), 0, .25); return y

# ---------------------------------------------------------------- bodies
@rec('body.thud', -25, 20, .4, 4, 'A body lands')
def _(r, d): return lp(np.pad(thud(r, 78, .3, 1.6, .16, .9), (0, max(0, N(d) - N(.3))))[:N(d)], 1500) + cloth(r, d, 2400) * .28 + np.pad(thud(r, 95, .15, 1.3, .08) * .4, (N(.07), N(d)))[:N(d)]
@rec('body.impact', -15, 34, .8, 4, 'A heavy impact')
def _(r, d): return drive(np.pad(thud(r, 58, .4, 2.6, .26, .9), (0, max(0, N(d) - N(.4))))[:N(d)], 1.6) + strike(r, 'sheet', r.uniform(120, 170), d, 1, ring=1.4) * .4 + np.pad(scatter(r, lambda: strike(r, 'sheet', r.uniform(500, 1100), .1, .5), .3, 7, 1.4), (N(.05), N(d)))[:N(d)] * .16 + cloth(r, d) * .2
@rec('body.scrape', -32, 14, .5, 3, 'Fabric scrapes')
def _(r, d): n = N(d); return bp(white(r, n), 500, 3200, 1) * (.3 + .7 * wander(r, n, 28)) * hump(n, .35, 1)
@rec('body.getup player.getup', -30, 14, .7, 3, 'Someone gets up')
def _(r, d): y = cloth(r, d, 3600, 4); put(y, footfall(r, 'tile', .22), d * .35, .22); put(y, footfall(r, 'tile', .22), d * .72, .3); return y
@rec('item.throw item.throw_light player.throw', -29, 16, .35, 4, 'Something is thrown')
def _(r, d): return whoosh(r, d, 350, 2200, .45) + cloth(r, d, 3000) * .25
@rec('item.throw_heavy', -27, 18, .5, 3, 'Something heavy is thrown')
def _(r, d): return whoosh(r, d, 160, 1100, .55, .25) + cloth(r, d, 2400) * .3
@rec('item.swing_light', -29, 14, .25, 4)
def _(r, d): return whoosh(r, d, 700, 4200, .5)
@rec('item.swing_heavy', -26, 16, .4, 4)
def _(r, d): return whoosh(r, d, 180, 1500, .55, .2)
@rec('weapon.knife_swing', -30, 14, .22, 4)
def _(r, d): return whoosh(r, d, 1500, 8500, .45) + sine(5200 + 1500 * hump(N(d)), N(d)) * hump(N(d), .4, 4) * .02
@rec('item.hit_body', -21, 20, .3, 5, 'A blunt hit')
def _(r, d): return lp(strike(r, 'card', 150, d, .9) * .5 + np.pad(thud(r, 110, d, 1.8, .11, 1.2), (0, 9))[:N(d)], 2600) + cloth(r, d, 3600) * .15
@rec('item.hit_body_heavy', -17, 26, .45, 4, 'A heavy hit')
def _(r, d): return drive(thud(r, 72, d, 2.3, .2, 1.2), 1.8) + lp(strike(r, 'card', 120, d, 1), 1800) * .5 + cloth(r, d) * .15
@rec('item.hit_creature', -20, 24, .4, 4, 'Something hits the creature')
def _(r, d): return thud(r, 90, d, 1.8, .14, .8) + strike(r, 'chitin', r.uniform(260, 340), d, 1) * .7 + scatter(r, lambda: strike(r, 'bone', r.uniform(900, 2200), .04, .6), d, 5, 2) * .3
@rec('weapon.crowbar_hit', -19, 22, .4, 3, 'A blunt hit')
def _(r, d): return thud(r, 92, d, 2, .14, 1.2) + strike(r, 'steel', 640, d, .5, ring=.12) * .22 + cloth(r, d) * .12
@rec('weapon.knife_hit', -23, 18, .3, 3, 'A knife strikes')
def _(r, d): n = N(d); return np.pad(thud(r, 130, .2, 1.4, .08, 1), (0, n))[:n] + bp(white(r, n), 2200, 7000, 1) * decay(n, .09, .008) * .5 + cloth(r, d) * .2

# ---------------------------------------------------------------- objects: what they are made of, how big, how they settle
def obj(mat, f, sec, ring=1., mass=0., mf=100, first=.1, count=3, ratio=.6, loss=.4, extra=None, dark=None):
    def fn(r, d):
        f0 = f * r.uniform(.9, 1.12)
        def hit(g):
            s = strike(r, mat, f0 * r.uniform(.97, 1.04), min(d, sec), .4 + .6 * g, ring=ring)
            if mass: s = s + np.pad(thud(r, mf, min(d, .22), 1.6, .12, .6), (0, len(s)))[:len(s)] * mass * g
            return s
        y = bounces(r, hit, d, first, ratio, count, loss)
        if extra: y = y + np.pad(extra(r, d), (0, len(y)))[:len(y)]
        return lp(y, dark) if dark else y
    return fn
def rattle(mat, lo, hi, count, sec=.05, g=.3, bias=1.6, start=.0): return lambda r, d: scatter(r, lambda: strike(r, mat, r.uniform(lo, hi), sec, .5), d, count, bias, start=start) * g
HIT = {
    'ball': (obj('rubber', 118, .4, 3.2, .8, 88, .01, 1, extra=lambda r, d: strike(r, 'steel', 950, d, .4, ring=.18) * .06), -20, 'A ball bounces'),
    'bowling': (lambda r, d: thud(r, 60, d, 1.7, .2, .8) + strike(r, 'stone', 420, d, 1) * .5 + lp(white(r, N(d)), 260) * wander(r, N(d), 24) * adsr(N(d), .1, .2) * .9, -17, 'A bowling ball lands'),
    'box': (obj('card', 135, .25, 1.2, .5, 85, .13, 2), -25, 'A box thumps'), 'can': (obj('can', 1150, .2, 1, 0, 0, .085, 5, .68, .55), -25, 'A can clatters'),
    'ceramic': (obj('ceramic', 1450, .25, 1, .25, 160, .07, 3), -24, 'Ceramic knocks'), 'cutlery': (obj('steel', 2300, .4, .55, 0, 0, .05, 6, .75, .62), -27, 'Cutlery tinkles'),
    'food': (lambda r, d: lp(thud(r, 150, d, 1.3, .06, 1.6), 1300) + scatter(r, lambda: bubble(r, r.uniform(300, 800), .03), d, 4, 2) * .2, -31, None),
    'furniture': (obj('sheet', 260, .3, .8, .7, 80, .1, 3, extra=rattle('plastic', 500, 1500, 10)), -18, 'Furniture crashes'),
    'glass': (obj('glass', 1900, .35, .9, 0, 0, .065, 4, .7, .5), -25, 'Glass clinks'), 'metal_heavy': (obj('steel', 640, .5, .45, .6, 105, .09, 3), -19, 'A steel tool lands'),
    'metal_light': (obj('steel', 1700, .4, .3, 0, 0, .06, 5, .7, .55), -25, 'Metal clinks'), 'pan': (obj('pan', 390, .5, 1, .3, 110, .11, 3), -18, 'A pan clangs'),
    'paper': (lambda r, d: bp(white(r, N(d)), 900, 6000, 1) * hump(N(d), .2, 1) * (.3 + .7 * wander(r, N(d), 90)), -33, None),
    'pills': (obj('plastic', 900, .15, 1, 0, 0, .09, 3, extra=rattle('plastic', 1800, 3800, 22, .025, .45)), -27, 'Pills rattle'),
    'plastic': (obj('plastic', 620, .15, 1.2, 0, 0, .075, 4), -26, 'Plastic knocks'), 'plastic_heavy': (obj('plastic', 300, .2, 1.4, .6, 100, .1, 2), -22, 'Something heavy knocks'),
    'pool': (obj('stone', 2600, .12, 1.3, .1, 200, .09, 3, .7, .4), -21, 'A pool ball clicks'), 'rubber': (obj('rubber', 170, .2, 1.4, .3, 120, .11, 3, .7), -25, 'Rubber slaps'),
    'soft': (lambda r, d: lp(thud(r, 100, d, 1.2, .07, 1.2), 700) + cloth(r, d, 2000) * .2, -35, None),
    'tank': (obj('iron', 175, .5, 1.6, .9, 66, .16, 2), -16, 'A tank booms'), 'toolbox': (obj('sheet', 330, .4, 1, .6, 80, .1, 3, extra=rattle('steel', 1300, 3600, 16, .09, .3)), -17, 'A toolbox crashes'),
    'wood': (obj('wood', 330, .25, 1.4, .3, 120, .09, 3), -22, 'Wood knocks')}
for k, (fn, q, sub) in HIT.items(): add(f'prop.{k}_hit', fn, db=q, range=26 if q > -22 else 18, dur=.5, var=4, sub=sub)
def duck(r, sec, half=False):
    n = N(sec); f = 1050 * r.uniform(.94, 1.06) * (1 + .35 * hump(n, .3, 1)); v = saw(f, n, .9, 14) * hump(n, .3, .7) * (1 + .25 * sine(62, n))
    return tract(v, [(1300, 4, 1), (2700, 5, .8), (4300, 6, .5)]) + bp(white(r, n), 1500, 6000, 1) * hump(n, .5, 1) * .12
@rec('prop.squeak_hit', -23, 20, .5, 4, 'A duck lands')
def _(r, d): y = np.pad(strike(r, 'rubber', 230, .2), (0, N(d)))[:N(d)] * .6; put(y, unit(duck(r, .14)), .02, .5); return y
@rec('prop.duck', -21, 22, .3, 4, 'A duck squeaks')
def _(r, d): return unit(duck(r, d)) + np.pad(unit(duck(r, d * .4)) * .4, (N(d * .55), N(d)))[:N(d)] * .5
def shatter(mat, lo, hi, count):
    return lambda r, d: np.pad(strike(r, mat, lo, .2, 1), (0, N(d)))[:N(d)] + white(r, N(d)) * decay(N(d), .035) * .5 + scatter(r, lambda: strike(r, mat, r.uniform(lo * 1.3, hi), r.uniform(.05, .16), .6, ring=.7), d, count, 2.0, .06, .008) * .8
add('item.shatter_ceramic', shatter('ceramic', 1300, 6000, 34), db=-18, range=28, dur=.7, var=4, sub='Something shatters')
add('item.shatter_glass', shatter('glass', 2000, 9000, 46), db=-18, range=28, dur=.7, var=4, sub='Glass shatters')

# ---------------------------------------------------------------- weapons
def gun(r, d, low, crack, tail, weight):
    n = N(d); t = T(n); shock = np.zeros(n); m = N(.0016); shock[:m] = np.linspace(1, -1, m); shock[m:m + N(.002)] = np.linspace(-.7, 0, N(.002))
    blast = lp(white(r, n), crack) * (np.exp(-t * 95) + .28 * np.exp(-t * 17))
    punch = sine(low * (1 + 2.8 * np.exp(-t * 38)), n) * np.exp(-t * (13 / weight)) * weight
    body = bp(white(r, n), 90, 700, 1) * np.exp(-t * 20) * 1.3
    y = drive(shock * 1.6 + blast * 1.3 + punch * 1.4 + body, 2.4)
    far = sweep_lp(white(r, n), 4200, 260, .55) * np.exp(-6.9 * t / tail) * (1 - np.exp(-t * 60))
    for _ in range(7): put(y, lp(blast[:N(.05)], r.uniform(900, 3200)), r.uniform(.02, .16), r.uniform(.05, .2))   # slap from walls
    return y + far * .85 * weight
def clack(r, f=900, g=1.): y = strike(r, 'steel', f, .12, 1, ring=.12) + np.pad(strike(r, 'plastic', f * .35, .08), (0, N(.12)))[:N(.12)] * .7; return y * g
@rec('weapon.shotgun_fire', -6, 96, 1.6, 3, 'A shotgun fires', peak=.86)
def _(r, d): return gun(r, d, 42, 6500, 2.3, 1.35)
@rec('weapon.pistol_fire', -8, 88, 1.2, 3, 'A pistol fires', peak=.86)
def _(r, d): return gun(r, d, 66, 10500, 1.7, .85)
@rec('weapon.shotgun_pump', -20, 24, .55, 3, 'A shotgun is pumped')
def _(r, d): y = buf(d); put(y, clack(r, 760), .01); put(y, whoosh(r, .12, 700, 2600), .03, .3); put(y, clack(r, 980), d * .52, 1.1); put(y, clack(r, 1500), d * .52 + .035, .5); put(y, strike(r, 'steel', 2400, .1, ring=.2), d * .3, .2); return y
@rec('weapon.empty_click', -28, 12, .12, 3, 'An empty click')
def _(r, d): return np.pad(strike(r, 'steel', 1900, .08, .7, ring=.08), (0, N(d)))[:N(d)]
@rec('weapon.taser_fire', -15, 34, .8, 3, 'A taser fires')
def _(r, d): y = buf(d); put(y, lp(white(r, N(.09)), 5000) * decay(N(.09), .05), 0, 1.6); put(y, thud(r, 140, .12, 2, .07), 0, .8); put(y, hiss(r, .15, 2500, 9000, .002, .1), .01, .5); put(y, unit(arc(r, d - .06)) * np.linspace(1, .3, N(d - .06)), .06, .55); return y
@rec('weapon.taser_arc prop.battery_zap station.arc task.arc', -21, 22, 1.0, 3, 'Electricity crackles')
def _(r, d): return arc(r, d) * adsr(N(d), .004, .06)
@rec('weapon.shell', -30, 12, .5, 4)
def _(r, d): return bounces(r, lambda g: strike(r, 'steel', r.uniform(3000, 3700), .2, g, ring=.35), d, .11, .66, 5, .6)
@rec('weapon.ricochet', -20, 34, .5, 4, 'A ricochet')
def _(r, d):
    n = N(d); f = r.uniform(3400, 4600) * np.exp(-T(n) * r.uniform(1.2, 2.4)); w = sine(f * (1 + .04 * sine(r.uniform(28, 46), n)), n) * decay(n, d * .9)
    return np.pad(strike(r, 'steel', 1500, .1), (0, n))[:n] * .8 + w * .5 + sine(f * 1.52, n) * decay(n, d * .5) * .2 + bp(white(r, n), 2500, 7000, 1) * decay(n, d * .4) * .2
@rec('weapon.impact_metal', -19, 28, .3, 4, 'A bullet hits metal')
def _(r, d): return strike(r, 'sheet', r.uniform(420, 620), d, 1, ring=.8) + white(r, N(d)) * decay(N(d), .02) * .9
@rec('weapon.impact_soft', -24, 20, .25, 3, 'A bullet hits something soft')
def _(r, d): return lp(thud(r, 140, d, 2, .06, 2), 2400)
@rec('weapon.knife_embed', -21, 22, .5, 3, 'A knife sticks')
def _(r, d): n = N(d); f = r.uniform(170, 210); return np.pad(strike(r, 'wood', 320, .2, 1), (0, n))[:n] + (saw(f, n, 1.6, 10) * (1 + .5 * sine(23, n)) * decay(n, d * .8, .004)) * .22 + np.pad(strike(r, 'steel', 2600, .2, ring=.2), (0, n))[:n] * .25
@rec('weapon.knife_pull', -28, 14, .3, 2)
def _(r, d): return bp(white(r, N(d)), 700, 4200, 1) * wander(r, N(d), 60) * hump(N(d), .6, 1) + strike(r, 'steel', 2900, d, .4, ring=.3) * hump(N(d), .7, 1) * .5
@rec('weapon.crowbar_clang', -15, 36, .8, 4, 'A crowbar clangs')
def _(r, d): return strike(r, 'steel', r.uniform(470, 560), d, 1, ring=1.1) + strike(r, 'iron', 210, d, 1, ring=.6) * .5

# ---------------------------------------------------------------- handling everyday things
def squelch(r, d, lo=300, hi=1500): return scatter(r, lambda: bubble(r, r.uniform(lo, hi), r.uniform(.015, .05)), d, int(26 * d / .4), 1) * .6 + bp(white(r, N(d)), 500, 2600, 1) * wander(r, N(d), 40) ** 2 * hump(N(d), .4, 1) * .5
@rec('prop.eat player.eat', -29, 12, .5, 4, 'Someone eats')
def _(r, d): y = buf(d); [put(y, scatter(r, lambda: bp(white(r, N(.014)), 700, 5000, 1) * decay(N(.014), .014), .13, 20) + squelch(r, .13) * .5, a, 1) for a in (.01, d * .5)]; return y
@rec('prop.swallow', -32, 10, .4, 2)
def _(r, d): y = buf(d); put(y, bubble(r, 240, .09), .02, .8); put(y, bubble(r, 340, .06), .1, .5); put(y, unit(breath(r, d - .17, EXH, .3)), .17, .3); return y
@rec('prop.drink lobby.sip', -30, 12, .7, 3, 'Someone drinks')
def _(r, d): y = buf(d); [put(y, bubble(r, r.uniform(210, 300), .08), a, .8) for a in np.arange(.08, d - .1, .22)]; put(y, bp(white(r, N(d)), 600, 3000, 1) * wander(r, N(d), 18) * hump(N(d), .3, 1), 0, .3); return y
@rec('prop.soda_shake', -29, 12, .25, 4)
def _(r, d): return lp(squelch(r, d, 250, 900), 2500) + np.pad(strike(r, 'can', 1000, .08, .3), (0, N(d)))[:N(d)] * .12
@rec('prop.soda_open lobby.soda_open', -22, 16, .6, 2, 'A can opens')
def _(r, d): y = hiss(r, d, 3500, 13000, .002, d * .7, .5) * np.exp(-T(N(d)) * 5); put(y, strike(r, 'can', 1500, .1), 0, 1.4); put(y, strike(r, 'can', 950, .1), .05, .9); return y + crackle(r, d, 220, 4000, 12000) * .12
@rec('prop.soda_spray', -20, 18, 1.5, 2, 'Soda sprays')
def _(r, d): return hiss(r, d, 1800, 10000, .02, .3, .45) + squelch(r, d) * .15
@rec('prop.squirt', -28, 12, .35, 4)
def _(r, d): n = N(d); return tract(white(r, n) * wander(r, n, 55) ** 2, [(500, 3, 1), (1100, 4, .8), (2300, 5, .4)]) * hump(n, .3, .8)
@rec('prop.peel', -33, 10, .4, 2)
def _(r, d): return bp(white(r, N(d)), 500, 3500, 1) * wander(r, N(d), 50) ** 2 * hump(N(d), .5, 1) + squelch(r, d) * .2
@rec('prop.slip', -21, 20, .5, 2, 'Someone slips')
def _(r, d): n = N(d); f = np.geomspace(380, 1500, n) * (1 + .05 * wander(r, n, 40)); return tract(saw(f, n, 1, 12), [(900, 3, 1), (2100, 4, .7)]) * hump(n, .6, 1) + bp(white(r, n), 800, 4000, 1) * hump(n, .4, 1) * .3
@rec('prop.extinguisher', -18, 26, .5, 3, 'An extinguisher roars')
def _(r, d): return hiss(r, d, 500, 9000, .03, .06, .2) + lp(white(r, N(d)), 300) * .6
@rec('prop.extinguisher_empty', -24, 16, .4, 2)
def _(r, d): return hiss(r, d, 700, 7000, .01, d * .7, .1) * (wander(r, N(d), 40) > .45)
def tone(f, d, a=.004, rel=.03, h=.12): n = N(d); return (sine(f, n) + sine(2 * f, n) * h + sine(3 * f, n) * h * .5) * adsr(n, a, rel)
def seq(d, notes, **k):
    y = buf(d)
    for at, f, l, g in notes: put(y, tone(f, l, **k), at, g)
    return y
@rec('prop.scan', -28, 12, .5, 1, 'A scanner beeps')
def _(r, d): n = N(d); return seq(d, [(.02, 880, .16, 1), (.24, 1320, .2, 1)], a=.02, rel=.08) + bp(white(r, n), 3000, 5000, 1) * hump(n) * .05
add('prop.scan_fail', lambda r, d: seq(d, [(0, 240, d, 1), (0, 246, d, .6)], h=.35), db=-28, range=12, dur=.25, var=1)
add('prop.monitor_beep', lambda r, d: tone(985, d, .003, .04, .05), db=-28, range=14, dur=.15, var=2)
add('prop.pills', lambda r, d: rattle('plastic', 1600, 3600, 26, .03, 1)(r, d), db=-28, range=12, dur=.3, var=4, sub='Pills rattle')
add('prop.glove_slap', lambda r, d: strike(r, 'rubber', 420, d, 1.4) + bp(white(r, N(d)), 900, 5000, 1) * decay(N(d), .05), db=-22, range=18, dur=.25, var=3, sub='A glove slaps')
add('prop.jar_tap', lambda r, d: bounces(r, lambda g: strike(r, 'glass', 1500, .12, g * .6, ring=.4), d, .09, 1, 2, .9), db=-30, range=10, dur=.25, var=3)
@rec('prop.jar_creature', -29, 12, .4, 3, 'Something chirps')
def _(r, d): n = N(d); f = 1500 + 900 * wander(r, n, 22); return lp(tract(saw(f, n, 1.2, 8) * (sine(38, n) > -.3) * hump(n, .3, 1), [(1700, 5, 1), (3100, 6, .6)]), 3600) + squelch(r, d, 600, 1900) * .4
add('prop.stapler', lambda r, d: bounces(r, lambda g: clack(r, 1250), d, .06, 1, 2, .7), db=-25, range=14, dur=.2, var=3)
add('prop.click', lambda r, d: np.pad(strike(r, 'plastic', 1900, .05, .6), (0, N(d)))[:N(d)], db=-31, range=8, dur=.08, var=4)
add('prop.typing', lambda r, d: scatter(r, lambda: strike(r, 'plastic', r.uniform(900, 1500), .06, .6), d, r.integers(3, 5), 1, .5), db=-31, range=10, dur=.25, var=5, sub='Typing')
add('prop.papers', lambda r, d: scatter(r, lambda: bp(white(r, N(.09)), 900, r.uniform(4500, 9000), 1) * hump(N(.09), .3, 1), d, 14, 1.2), db=-30, range=14, dur=.8, var=3, sub='Papers flutter')
add('prop.briefcase', lambda r, d: bounces(r, lambda g: clack(r, 1500), d, .12, 1, 2, .85), db=-25, range=12, dur=.35, var=2)
def dial(r, d):
    y = buf(d); L, H = [697, 770, 852, 941], [1209, 1336, 1477]
    for i in range(3): put(y, (sine(L[r.integers(4)], N(.1)) + sine(H[r.integers(3)], N(.1))) * adsr(N(.1), .003, .005), i * d / 3)
    return bp(y, 350, 3000)
add('prop.phone_dial', dial, db=-29, range=10, dur=.5, var=2)
@rec('prop.phone_ring', -18, 30, 1.0, 1, 'A phone rings')
def _(r, d): y = buf(d); [put(y, strike(r, 'steel', 1480 if i % 2 else 1870, .3, .8, ring=.8), i * .05, 1) for i in range(int(d * .62 / .05))]; return y
add('prop.phone_pick', lambda r, d: bounces(r, lambda g: strike(r, 'plastic', 560, .08, g), d, .06, 1, 2, .7), db=-28, range=10, dur=.2, var=2)
add('prop.calc_key', lambda r, d: np.pad(strike(r, 'rubber', 700, .05), (0, N(d)))[:N(d)], db=-34, range=7, dur=.07, var=3)
add('prop.dribble', obj('rubber', 118, .35, 3.4, .8, 86, 1, 1), db=-20, range=22, dur=.35, var=3, sub='A ball bounces')
@rec('prop.bulb_horn', -15, 30, .45, 3, 'A horn honks')
def _(r, d): n = N(d); f = 330 * r.uniform(.96, 1.04) * (1 + .12 * hump(n, .3, 1)); return tract(drive(saw(f, n, .7, 30), 1.5), [(700, 4, 1), (1500, 4, .8), (2600, 5, .4)]) * adsr(n, .015, .12)
@rec('prop.air_horn', -9, 60, 1.1, 2, 'An air horn blares')
def _(r, d): n = N(d); f = r.uniform(425, 445); return drive(sum(saw(f * k, n, .6, 24) for k in (1, 1.26, 1.5)) + white(r, n) * .25, 1.2) * adsr(n, .025, .14)
@rec('prop.chicken', -14, 34, .8, 4, 'A rubber chicken screams')
def _(r, d): n = N(d); f = r.uniform(560, 680) * (1 + .55 * hump(n, r.uniform(.2, .5), .8)) * (1 + .06 * sine(r.uniform(11, 17), n)); return tract(saw(f, n, .8, 24) + white(r, n) * .25, [(1150, 4, 1), (2100, 5, .9), (3600, 6, .5)]) * adsr(n, .03, d * .4)
@rec('prop.foam_fire', -23, 18, .25, 3, 'A foam dart fires')
def _(r, d): n = N(d); return np.pad(strike(r, 'plastic', 420, .12), (0, n))[:n] + lp(white(r, n), 2600) * decay(n, .05) + sine(np.geomspace(700, 180, n), n) * decay(n, .12) * .3
add('prop.foam_load', lambda r, d: cloth(r, d, 2500, 1) * .6 + np.pad(strike(r, 'plastic', 800, .08), (N(d * .55), N(d)))[:N(d)] * .7, db=-31, range=8, dur=.2, var=2)
@rec('prop.cone_toot', -18, 28, .5, 2, 'Someone hoots')
def _(r, d): f = r.uniform(230, 280); return bp(vocal(r, d, f, f * 1.12, [(480, 6, 1), (900, 7, .8), (2300, 8, .2)], .015, .1, 1.1, .03, .12), 300, 2600)
add('prop.mop', lambda r, d: bp(white(r, N(d)), 350, 2600, 1) * hump(N(d), .45, 1) * (.4 + .6 * wander(r, N(d), 25)) + squelch(r, d) * .4, db=-29, range=12, dur=.45, var=3)
add('prop.plush', lambda r, d: lp(cloth(r, d, 2200, 2), 1800) + unit(duck(r, d)) * .02, db=-33, range=8, dur=.3, var=2)
add('prop.syringe', lambda r, d: hiss(r, d, 1800, 7000, .01, .12) + np.pad(strike(r, 'plastic', 1300, .05), (0, N(d)))[:N(d)] * .3, db=-32, range=8, dur=.25, var=2)

# ---------------------------------------------------------------- interface and round
@rec('round.reveal', -14, 16, 2.5, 1)
def _(r, d):
    n = N(d); t = T(n); y = sine(46 * (1 + .6 * np.exp(-t * 18)), n) * decay(n, 1.6, .012) * 1.2 + lp(white(r, n), 200) * decay(n, .5, .01) * 2
    sh = bp(white(r, n), 3000, 12000, 1) * hump(n, .16, 1.2) * (.5 + .5 * wander(r, n, 12)) * .22
    return y + sh + sum(sine(f, n, r.uniform(0, 6)) * hump(n, .12, 2) * .03 for f in (511, 837, 1366, 2213))
@rec('round.results', -17, 16, 3.0, 1)
def _(r, d): n = N(d); e = hump(n, .3, 1.4); return sum(sweep_lp(saw(f * (1 + r.normal(0, .002)), n, 1.1, 30), 300, 2600, .8) for f in (98, 98.4, 146.8, 196.3)) * e * .3 + strike(r, 'iron', 98, d, .6, ring=4) * .25 * adsr(n, .3, .5) + bp(white(r, n), 2000, 8000, 1) * e * .06
add('round.award', lambda r, d: strike(r, 'glass', 1560 * r.uniform(.97, 1.03), d, .7, .004, ring=1.4), db=-24, range=16, dur=.4, var=3)
add('round.last_seconds', lambda r, d: tone(1180, d, .002, .06, .04) + np.pad(strike(r, 'plastic', 1600, .04), (0, N(d)))[:N(d)] * .3, db=-27, range=16, dur=.15, var=1)
CLK = lambda f: (lambda r, d: np.pad(strike(r, 'plastic', f * r.uniform(.97, 1.03), .05, .5), (0, N(d)))[:N(d)] + tone(f * 1.5, d, .001, d * .8, 0) * .15)
for n, f in (('round.ui_click', 1700), ('ui.tick', 2100), ('ui.click', 1700), ('ui.hover', 2500)): add(n, CLK(f), db=-31, range=8, dur=.08, var=2)
add('round.ui_start', lambda r, d: seq(d, [(0, 523, .2, .8), (.13, 784, d - .14, 1)], a=.004, rel=.2), db=-23, range=16, dur=.5, var=1)
