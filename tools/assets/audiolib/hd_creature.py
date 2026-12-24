"""The Clapper, heavy version. Built from the owner's five reference recordings (tools/assets/source, not in the repository because
they come from commercial libraries): a torn growl, a leopard hiss, a low breath and two metal duct steps. Rule for everything here: nothing may
ring at a pitch. Bone splinters and grinds, claws tear, the throat growls, and every contact carries weight.
Cue points inside a sound (stab, lunge, throw, morph, revert) follow the tick numbers of the alien module, 1 tick = .05 s."""
import os, subprocess
from functools import lru_cache
from studio import *
from human import add

# ---- the recordings ----
SOURCE = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../source')
@lru_cache(None)
def rec(name):
    f = os.path.join(SOURCE, name + '.wav')
    if not os.path.exists(f): raise SystemExit('missing recording ' + f + ': the finished alien sounds are in the repository, their sources are not')
    x = np.frombuffer(subprocess.run(['ffmpeg', '-v', 'error', '-i', f, '-map', '0:a', '-f', 'f32le', '-ar', '44100', '-ac', '1', '-'], capture_output=True, check=True).stdout, '<f4').astype(float); return unit(hp(x, 32))
def roar(): return rec('Alien Transform')[:N(1.8)]
def snarl(): return rec('Alient revert')[N(.12):N(1.72)]
def low(): return rec('Alien listen')
def read(x, at, k):
    """Plays x from a position (seconds) at a speed curve k (one value per output sample), turning back at the ends."""
    t = at * FS + np.cumsum(k); m = len(x) - 2; t = np.abs((t + m) % (2 * m) - m); return np.interp(t, np.arange(len(x)), x)

# ---- the instrument ----
CAVITY = ((150, 2.2, 1.0), (310, 2.0, .8), (640, 2.2, .6), (1250, 2.4, .35), (2300, 2.4, .16))   # Hz, q, level: a chest and a muzzle, broad enough never to sing
def hollow(x, size=1.0, dry=.0, q=1.0): return sum(reso(x, f * size, k) * g for f, k, g in CAVITY) + x * dry
def morphing(x, sizes, q=1.0):
    k = len(sizes) - 1; p = np.linspace(0, k, len(x)); return sum(hollow(x, s) * np.clip(1 - np.abs(p - i), 0, 1) for i, s in enumerate(sizes))
def norm(x, g=1.0): return unit(x) * g
def gate(r, n, rate, depth=.8, soft=160):
    """Flow broken by a loose flap: irregular openings, each a little different."""
    f = np.broadcast_to(np.asarray(rate, float), n) * (1 + .45 * wander(r, n, 13, -1, 1)); ph = np.cumsum(f) / FS; c = np.floor(ph).astype(int); q = ph - c
    a = r.uniform(.25, 1, c[-1] + 2)[c]; o = r.uniform(.35, .8, c[-1] + 2)[c]; g = a * np.where(q < o, np.sin(np.pi * np.minimum(q / o, 1)), 0); return 1 - depth + depth * lp(g, soft, 1) * 1.6
def growl(r, n, k, mix=.5):
    """The recorded throats at speed curve k, with a slower double under them so the animal is far bigger than its recording."""
    k = np.broadcast_to(np.asarray(k, float), n); a, b = roar(), snarl(); u, v = r.uniform(.1, .9), r.uniform(0, .8)
    x = norm(hp(read(a, u, k), 70)) * mix + norm(hp(read(b, v, k), 55)) * (1 - mix); d = norm(read(a, u + .05, k * .52)) * mix + norm(hp(read(b, v + .07, k * .55), 40)) * (1 - mix)
    return norm(norm(x) + norm(d) * .75 + norm(hp(x, 700)) * .35)
def air(r, sec, sizes=(1, 1.2), env=None, flap=17, depth=.75, dark=2600, whistle=.0):
    """Breath through a wet throat: the recorded hiss and low breath, broken into a rattle."""
    n = N(sec); e = hump(n, .45, 1.5) if env is None else env(n); k = np.interp(np.linspace(0, 1, n), np.linspace(0, 1, len(sizes)), sizes) ** .6 * .78
    x = norm(hp(read(snarl(), r.uniform(0, .9), k), 260)) + norm(hp(read(low(), r.uniform(0, .4), k * .85), 60)) * .9 + norm(bp(pink(r, n), 300, dark, 1)) * .25
    return lp(norm(x * e * gate(r, n, flap, depth * .8)), dark * 1.7, 1)
def voice(r, sec, f, sizes=(1, 1.3, .8), env=None, rough=.4, flap=23, sub=.35, bright=4200, throat=.6):
    """The growl itself. f: how high the throat is driven, as before in Hz; 110 is the recording's own pitch, dropped a fifth."""
    n = N(sec); f = np.interp(np.linspace(0, 1, n), np.linspace(0, 1, len(f)), f) if np.ndim(f) else np.full(n, float(f)); e = hump(n, .2, .8) if env is None else env(n)
    k = np.clip((f / 110) ** .42, .62, 1.35) * .78 * (1 + .05 * wander(r, n, 9, -1, 1)); x = growl(r, n, k, r.uniform(.35, .7)); v = gate(r, n, flap * (1 + .5 * wander(r, n, 3, -1, 1)), .5, 120)
    y = sat(norm(x) * (.2 + .8 * e), 2.6, .3) * (.15 + .85 * e) * v; y = lp(y, 800, 1) * (1 - e) + lp(y, bright * 1.5, 1) * e; return norm(y) + norm(lp(x, 120) * e) * sub
def bone(r, f=None, s=.09, g=1.0, cav=.45):
    """Bone giving way: a torn, gritty crack with a dull knock under it. f sets the size of the grain, not a note."""
    f = f or r.uniform(520, 1500); n = N(s + .05); y = np.zeros(n); m = r.integers(3, 8); t = np.sort(np.append(0, r.exponential(s * .16, m)))
    for i, q in enumerate(t):
        j = N(r.uniform(.003, .014)); w = f * r.uniform(.6, 2.6); put(y, bp(white(r, j), w * .5, min(w * 1.9, 9000), 1) * decay(j, j / FS, .0004), min(q, s), r.uniform(.3, 1) * (1 if i == 0 else .75))
    j = N(min(.05, s)); put(y, lp(white(r, j), f * .5) * decay(j, .03, .0006), 0, 1.5); j = N(.045); put(y, sine(95 + 110 * np.exp(-T(j) * 90), j) * decay(j, .035, .001), 0, .35 + cav * .5); return norm(y[:n], g)
def big(r, f=700, k=.5, s=.12):
    """A joint the size of a table leg being forced: several cracks and the grind between them."""
    a = speed(bone(r, f, s, 1, .8), k); n = len(a); g = bp(white(r, n), 180, 1500, 1) * stickslip(r, n / FS, r.uniform(55, 120), .6, 1200) ; return norm(a + norm(g) * decay(n, n / FS * .8, .004) * .5)
def times(r, n, sec, start=0.0, accel=1.0):
    """n irregular moments; accel < 1 gathers speed, > 1 runs down. Pairs and holes instead of a rhythm."""
    g = r.gamma(1.6, 1, n) * np.linspace(1, accel, n); g[r.random(n) < .25] *= .22; t = np.cumsum(g) - g[0]; return start + t / (t[-1] + g[-1]) * sec
def clatter(r, sec, n, lo=600, hi=1700, accel=1.0, env=(.5, 1, .4), s=.05, cav=.35):
    y = buf(sec + .12); f = r.uniform(lo, hi)
    for t in times(r, n, sec, 0, accel): f = np.clip(f * r.uniform(.72, 1.38), lo, hi); put(y, bone(r, f, s, 1, cav), t, np.interp(t / sec, np.linspace(0, 1, len(env)), env) * r.uniform(.3, 1))
    return y
def tendon(r, sec, a=18, b=60, f0=230, env=None, wetness=.3):
    """Gristle and hide under load: tearing slip pulses with a growl leaking through."""
    n = N(sec); e = hump(n, .55, 1) if env is None else env(n); x = stickslip(r, sec, np.geomspace(a, b, n) * (.7 + .6 * wander(r, n, 5)), .6, 2600)
    y = norm(hollow(x + norm(bp(white(r, n), 200, 2200, 1)) * np.convolve(x, np.ones(260), 'same') * .02, f0 / 230)); y = y + norm(hp(read(low(), r.uniform(0, .5), np.full(n, .6)), 60)) * .35
    return norm(y * e) + (wet(r, sec) * wetness if wetness else 0)
def wet(r, sec, n=None):
    """Tissue parting: small bubbles and short sticky peels, no splash."""
    m = N(sec); y = buf(sec + .08); n = n or int(8 + sec * 26)
    for t in r.uniform(0, sec, n): put(y, bubble(r, r.uniform(180, 900), r.uniform(.012, .05)), t, r.uniform(.1, .7) ** 1.5)
    q = tract(pink(r, m) * wander(r, m, 45) ** 4, [(360, 3, 1), (840, 5, .6), (1700, 6, .25)]); put(y, norm(q), 0, .7); return norm(lp(y, 3000)[:m])
def claw(r, g=1.0, f=None):
    """A long nail biting into a hard floor and dragging a little: scrape, not ping."""
    f = f or r.uniform(1100, 2000); m = N(r.uniform(.025, .05)); y = buf(.07); put(y, bp(white(r, m), f * .5, f * 2.4, 1) * decay(m, m / FS, .0005) * (.35 + .65 * wander(r, m, 260)), 0, 1)
    j = N(.03); put(y, lp(white(r, j), 520) * decay(j, .02, .0005), 0, 1.4); return norm(y, g)
def rake(r, sec, f0=520, a=160, b=60, env=None, bright=4200, n=3):
    """Heavy nails ploughing through plate: torn noise chopped by the slip of every nail, with the plate groaning below."""
    m = N(sec); y = np.zeros(m); e = hump(m, .25, .9) if env is None else env(m)
    for _ in range(n):
        x = stickslip(r, sec, np.geomspace(a, b, m) * r.uniform(.6, 1.2), .7, 900); x = np.maximum(x, 0); w = f0 * r.uniform(.8, 1.9)
        y += norm(bp(white(r, m), w * .6, min(w * 4, bright), 1) * (.12 + x / (np.max(x) + 1e-9)) * (.25 + .75 * wander(r, m, 19))) * r.uniform(.5, 1)
    g = lp(white(r, m), 320) * wander(r, m, 30) ** 2; return lp((norm(y) + norm(g) * .7) * e, bright)
def mass(r, f=55, sec=.3, g=1.0):
    """A lot of animal arriving: sub, chest, a broad dull slap and grit thrown up by it."""
    y = buf(sec); put(y, thud(r, f, sec, 2.1, sec * .7, .25), 0, .7); put(y, thud(r, f * 2.3, sec * .6, 1.7, sec * .3, 1.2), .001, .7); m = N(.08); put(y, lp(white(r, m), 1100) * decay(m, .06, .0006), 0, 1.0)
    m = N(min(.14, sec)); put(y, bp(white(r, m), 250, 2600, 1) * wander(r, m, 90) ** 2 * decay(m, m / FS, .002), .004, .3); return norm(sat(y, 1.7), g)
def deck(r, f=105, sec=.3, g=1.0):
    """The floor under it: a recorded duct step far below its own speed, only its body."""
    x = lp(speed(rec('Alient vent move 1'), r.uniform(.34, .44)), f * 6); return norm(fit(x, sec) * adsr(N(sec), .001, sec * .6), g)
def garment(r, sec, strokes=3, bright=2600): return norm(cloth(r, sec, bright, strokes) + lp(cloth(r, sec, 900, 2), 700) * .8)
def rush(r, sec, lo, hi, peak=.5, blades=1, body=.2):
    """Limbs through air: several edges slightly apart, so it flutters."""
    y = norm(whoosh(r, sec, lo, hi, peak)); n = len(y); y = y + norm(bp(white(r, n), 45, 150, 1) * hump(n, peak, 1.6) * (.4 + .6 * wander(r, n, 14))) * body
    for _ in range(blades - 1): p = np.clip(peak + r.uniform(-.13, .13), .12, .88); y = y + norm(whoosh(r, sec, lo * r.uniform(1.1, 1.7), hi * r.uniform(.7, 1.1), p)) * .5
    return y * (.72 + .28 * wander(r, len(y), 38))
def panel(r, f=None, sec=.5, g=1.0):
    """Duct wall taking a load: the two recorded metal steps slowed until they weigh a hundred kilos, plus the boom of the shaft."""
    f = f or r.uniform(74, 120); k = np.clip(f / 150, .42, .95) * r.uniform(.9, 1.1); y = buf(sec); a = rec('Alient vent move 1'); b = rec('Alien vent move 2')
    if r.random() < .5: a, b = b, a
    put(y, norm(speed(a, k)), 0, .9); put(y, norm(speed(b, k * r.uniform(.7, .85))), r.uniform(.004, .03), .6); put(y, thud(r, f * .62, min(sec, .3), 1.8, .2, .5), 0, .8); return norm(sat(lp(y, 5200), 1.5), g)
def louvres(r, sec, n=6, f=330, first=.03, ratio=1.25, g=1.0):
    """The grate torn aside: loose metal slamming against its frame, no chime."""
    y = buf(sec); t = 0.0; a = 1.0; gap = first; q = (rec('Alient vent move 1'), rec('Alien vent move 2'))
    for i in range(n): x = q[i % 2]; put(y, fade(speed(x, r.uniform(.62, .95) * (f / 330) ** .5)[:N(.24)], .0005, .1), t, a); t += gap * r.uniform(.7, 1.3); gap *= ratio; a *= .74
    return norm(sat(y, 1.6), g)
def duct(r, x, sec, wet=.5, tail=.5): x = shelf(x, 3, 3, 200, 1300); return norm(fit(place(r, x, 'duct', wet, tail), sec) * adsr(N(sec), .001, sec * .3))
def out(y, sec, rel=.12, k=1.25, close=.1, r=None):
    """Glue, a hint of space, and an end that is really silent."""
    if r is not None and close: y = place(r, y, 'close', close)
    g = sat(hp(y, 180), 5, .4); y = unit(y) + norm(bp(g, 700, 4800, 1)) * .3 * np.minimum(1, envelope(unit(y), .002, .05) * 3)      # torn edge, so the weight still reads on small speakers
    return fit(master(y, k, .4, 2.2), sec) * adsr(N(sec), .0006, rel)
def c(name, fn, db, rng, dur, var, sub=None): add('alien.' + name, fn, db=db + (2.5 if db > -24 else 1), range=rng, dur=dur, var=var, sub=sub, hd=True)

# ---- barely there ----
def breath_(r, d):
    y = buf(d); a = r.uniform(.5, .72); hold = r.uniform(.06, .2); b = min(d - a - hold - .05, r.uniform(.75, .95)); s = r.uniform(.92, 1.1); flap = r.uniform(11, 19)
    put(y, air(r, a, (s, s * 1.12, s * 1.3), lambda n: curve(n, (0, 0), (.06, .3), (.75, 1), (.93, .5), (1, 0)), flap * 1.5, .7, 3400, .5), 0, .85)          # drawn in, bright, stops short
    put(y, bone(r, r.uniform(480, 700), .07), a + hold * .3, r.uniform(.12, .22))
    put(y, air(r, b, (s * 1.15, s * .95, s * .8), lambda n: curve(n, (0, 0), (.12, 1), (.45, .55), (.6, .7), (1, 0)), flap, .85, 1900), a + hold, 1)       # let go, dark, stumbling
    if r.random() < .5: put(y, clatter(r, .25, 3, 700, 1500), a + hold + b * .5, .12)
    return y
c('breath', breath_, -29, 16, 1.9, 5, 'Something breathes')
def click_(r, d):
    """Valve clicks deep in the throat: each one a short piece of growl with a wet stop."""
    y = buf(d); t = 0.0; a = roar(); n = r.integers(3, 6)
    for i in range(n):
        m = N(r.uniform(.022, .045)); x = read(a, r.uniform(.2, 1.4), np.full(m, r.uniform(.42, .6))) * decay(m, m / FS, .001); put(y, norm(x) + norm(bone(r, 420, .03))[:m], t, 1 if i == 0 else r.uniform(.35, .85)); t += r.uniform(.04, .085)
    return out(y, d, .08, 1.7, .08, r)
c('skull_click', click_, -26, 16, .42, 5, 'Something clicks in a throat')
def joint_(r, d):
    y = buf(d); m = r.uniform(.22, .38); put(y, tendon(r, m, r.uniform(9, 16), r.uniform(26, 48), r.uniform(200, 300), None, .15), 0, .4)
    for t in np.concatenate([[.004], r.uniform(.06, d - .16, r.integers(2, 6))]): put(y, big(r, r.uniform(700, 1500), r.uniform(.6, 1), .06), t, r.uniform(.25, 1))
    return out(y, d, .08)
c('joint', joint_, -29, 14, .5, 5, 'Joints crack')
def listen_(r, d):
    """The reference breath, dropped and lengthened; it stops, the head grinds round, and the throat opens again lower."""
    y = buf(d); k = r.uniform(.72, .8); a = fade(speed(low(), k), .02, .25); put(y, norm(a), 0, .9); put(y, norm(lp(speed(low(), k * .5), 500)), 0, .45); t = len(a) / FS
    put(y, big(r, 480, .5, .1), t * .82, .28); put(y, tendon(r, .4, 14, 34, 190, None, .2), t * .8, .22)
    put(y, air(r, d - t - .02, (.8, .62), lambda n: curve(n, (0, 0), (.3, 1), (.55, .7), (1, 0)), 13, .9, 1900), t, .5); return out(y, d, .3, 1.5)
c('listen', listen_, -23, 20, 2.1, 2, 'It listens')
c('denied', lambda r, d: fit(lp(layer(d, (bone(r, 330, .06, 1, .5), 0, .9), (bone(r, 270, .06, 1, .5), .075, .7)), 1500), d), -29, 8, .17, 1)

# ---- moving ----
def step_(r, d):
    y = buf(d); drag = r.random() < .35; put(y, mass(r, r.uniform(47, 56), .32), 0, 1); put(y, deck(r, r.uniform(92, 118), .3), .003, .5)
    put(y, lp(pink(r, N(.09)), 700) * hump(N(.09), .2, 1), .004, .12)                                           # the pad spreads
    t = r.uniform(.034, .05)
    for i in range(r.integers(2, 5)): put(y, claw(r), t, r.uniform(.34, .62)); t += r.uniform(.013, .036)               # then the toes come down, one by one
    if drag: put(y, rake(r, .11, 480, 130, 60, None, 3000, 2), t, .12)
    put(y, big(r, r.uniform(700, 1000), .7, .07), r.uniform(.11, .17), r.uniform(.08, .2)); put(y, big(r, 380, .55, .09), .006, .45); return out(y, d, .16, 1.7)
c('step', step_, -20, 26, .44, 6, 'Heavy steps')
def crawl_(r, d):
    y = buf(d); t = 0.0
    for i in range(r.integers(3, 6)): put(y, claw(r, 1, r.uniform(1300, 2300)), t, 1 if i == 0 else r.uniform(.3, .8)); t += r.uniform(.009, .032)
    put(y, thud(r, r.uniform(105, 135), .1, 1.4, .07, .9), .004, .4); put(y, bone(r, r.uniform(500, 800), .05), t + .02, .18); return out(y, d, .06, 1.1)
c('crawl_step', crawl_, -26, 18, .22, 6, 'Claws click')
def scrape_(r, d):
    d *= r.uniform(.85, 1.1); y = buf(d); e = lambda n: curve(n, (0, 0), (.05, 1), (r.uniform(.3, .6), .5), (.75, .75), (1, 0)); f = r.uniform(330, 520)
    put(y, rake(r, d - .03, f, r.uniform(90, 150), r.uniform(35, 70), e, 3600, 2), 0, .8); put(y, clatter(r, d - .15, r.integers(3, 6), 900, 1900), .01, .28); return out(y, d, .1, 1.1)
c('tail_scrape', scrape_, -26, 20, .5, 6, 'A tail scrapes')
def rattle_(r, d):
    y = buf(d); up = r.random() < .5; put(y, clatter(r, d - .2, r.integers(24, 32), 800, 2000, .35 if up else 2.4, (.35, 1, .8) if up else (1, .7, .2), .035, .5), 0, 1)
    put(y, tendon(r, d - .15, 14, 40, 180, None, 0), 0, .16); put(y, big(r, 900, .6), d - .24 if up else 0, .7); return out(y, d, .15, 1.1)
c('tail_rattle', rattle_, -23, 26, .95, 4, 'A tail rattles')
def drag_(r, d):
    y = buf(d); put(y, lp(rake(r, d - .05, 170, 40, 24, lambda n: hump(n, .45, .8), 1500, 2), 1300), 0, .7)
    for t in times(r, r.integers(3, 6), d - .18): put(y, lp(big(r, r.uniform(500, 800), .6, .07), 1400), t, r.uniform(.3, .8)); put(y, thud(r, 95, .1, 1.3, .07, .8), t, .22)
    return out(y, d, .15, 1.1)
c('tail_drag', drag_, -30, 14, .7, 4, 'A tail drags')
def attach_(r, d):
    y = buf(d); t = 0.0; put(y, mass(r, 80, .2), .012, .5)
    for i in range(4): put(y, claw(r, 1, r.uniform(1100, 1900)), t, r.uniform(.6, 1)); put(y, deck(r, r.uniform(150, 210), .18), t, .4); t += r.uniform(.03, .062)
    put(y, rake(r, .13, 600, 220, 70, lambda n: np.linspace(1, 0, n) ** 1.5, 3600, 2), t, .28); put(y, tendon(r, .18, 20, 34, 260, None, 0), t, .22); return out(y, d, .1)
c('attach', attach_, -21, 24, .46, 3, 'Claws dig in')
def detach_(r, d):
    y = buf(d); put(y, rake(r, .16, 560, 70, 240, lambda n: curve(n, (0, .7), (.9, 1), (1, 0)), 3600, 3), 0, .7); put(y, bone(r, 800), .15, .5); put(y, bone(r, 1100, .05), .15 + r.uniform(.02, .05), .4)
    put(y, rush(r, .32, 160, 900, .4, 2), .13, .45); return out(y, d, .12)
c('detach', detach_, -24, 20, .48, 3)
def land_(r, d):
    y = buf(d); put(y, mass(r, 42, .55), 0, 1); put(y, mass(r, 58, .3), r.uniform(.035, .07), .55); put(y, deck(r, 74, .6), .002, .5)
    for t in np.sort(r.uniform(.004, .1, 6)): put(y, claw(r), t, r.uniform(.2, .45))
    put(y, clatter(r, .32, 11, 550, 1500, 2.2, (1, .5, .15)), .06, .42); put(y, voice(r, .3, (62, 44), (.9, .7), lambda n: hump(n, .2, 1.2), .5, 20, .2, 1800, .9), .05, .3)      # the fall knocks the air out of it
    return out(y, d, .25, 1.5)
c('land', land_, -15, 32, .85, 3, 'Something heavy lands')

# ---- in the ducts: sheet metal first, always, with something inside it ----
def squeeze(r, sec, hits, env=(1, .8, .5), scale=1.0):
    """A big body pulling itself through a duct: wall booms, dragging hide, nails, tail segments ticking on the seams."""
    y = buf(sec + .3)
    for t in times(r, hits, sec): put(y, panel(r, r.uniform(74, 122) * scale), t, np.interp(t / sec, np.linspace(0, 1, len(env)), env) * r.uniform(.6, 1)); put(y, claw(r), t + r.uniform(.02, .06), .42); put(y, claw(r), t + r.uniform(.06, .1), .3)
    m = N(sec); drag = modes(stickslip(r, sec, 26 + 40 * wander(r, m, 5), .5, 2600) + bp(pink(r, m), 250, 2400, 1) * wander(r, m, 11) ** 2 * .35, 190, 'sheet', 6, spread=.1, r=r, count=10); put(y, norm(drag) * curve(m, (0, .3), (.3, 1), (1, .1)), 0, .3); put(y, rake(r, sec, 640, 70, 45, lambda n: hump(n, .4, .8), 4200, 2), .02, .2)
    return y
def enter_(r, d):
    y = buf(d); put(y, rush(r, .3, 140, 900, .5, 2, .3), 0, .3); put(y, claw(r), 0, .3); put(y, mass(r, 62, .2), 0, .32)
    t = r.uniform(.19, .24); put(y, panel(r, 125, .45), t, .8); put(y, louvres(r, .5, 6, 300, .026), t, .75); put(y, panel(r, 96, .5), t, .9); put(y, claw(r), t + .03, .3)            # through the grate
    put(y, squeeze(r, .62, 4, (1, .7, .35)), t + .16, .8); put(y, clatter(r, .28, 7, 800, 1700, 1.4, (.6, 1, .3)), t + .5, .22); return duct(r, y, d, .5, .55)
c('vent_enter', enter_, -18, 28, 1.45, 3, 'Something enters a vent')
def exit_(r, d):
    y = buf(d); put(y, panel(r, 108, .45), 0, .8); put(y, squeeze(r, .34, 3, (.8, 1), 1.12), .02, .7); t = r.uniform(.3, .37); put(y, panel(r, 135, .45), t, .8)
    put(y, louvres(r, .75, 8, 350, .034, 1.3), t, .8); put(y, panel(r, 84, .5), t + .02, .75); put(y, clatter(r, .3, 9, 800, 1800, .7), t - .1, .28); w = duct(r, y, d, .42, .45)
    put(w, rush(r, .4, 130, 800, .45, 2, .3), t + .06, .25); return w                                            # the body is outside now, so this part is dry
c('vent_exit', exit_, -19, 28, 1.25, 3, 'A tail slides from a vent')
def vmove_(r, d):
    """The two reference steps, made heavy, with the hide and the claws of what makes them."""
    y = buf(d); i = r.integers(0, 2); s = [rec('Alient vent move 1'), rec('Alien vent move 2')]; k = r.uniform(.58, .74); put(y, norm(speed(s[i], k)), 0, 1); put(y, norm(lp(speed(s[1 - i], k * .72), 1400)), r.uniform(.0, .02), .7); put(y, thud(r, r.uniform(52, 66), .28, 1.9, .2, .5), 0, .8)
    put(y, rake(r, .3, 420, 60, 34, lambda n: hump(n, .35, .8), 2600, 2), r.uniform(.05, .12), .28)
    if r.random() < .6: put(y, norm(speed(s[i], k * r.uniform(1.05, 1.25))), r.uniform(.15, .22), .5)
    return out(norm(fit(place(r, y, 'duct', .3, .4), d)), d, .2, 1.5)
c('vent_move', vmove_, -22, 18, .62, 5, 'Something moves in the vents')
def tdrop_(r, d):
    y = buf(d); put(y, louvres(r, .5, 4, 390, .05, 1.4), 0, .5); put(y, rake(r, .55, 420, 60, 30, lambda n: curve(n, (0, .2), (.3, 1), (1, .1)), 2800, 2), .03, .4)
    for i, t in enumerate(times(r, 8, .55, .06)): put(y, bone(r, 1000 + 70 * i, .05), t, r.uniform(.3, .7)); put(y, claw(r, 1, 700), t, .12)      # segments over the lip
    w = duct(r, y, d, .4, .45); put(w, clatter(r, .32, 9, 900, 1900, 2.2, (.9, .6, .2)), .66, .5); put(w, rush(r, .4, 110, 500, .5, 1, .3), .55, .18); return w     # it hangs and swings
c('tail_drop', tdrop_, -21, 26, 1.15, 2, 'A tail slides out of a vent')

# ---- claws and tail ----
def swing_(r, d):
    y = buf(d); p = r.uniform(.4, .52); put(y, rush(r, d - .02, 260, 2300, p, 4, .1), 0, 1); put(y, bone(r, r.uniform(600, 900), .07), 0, .3); put(y, bone(r, r.uniform(900, 1300), .05), r.uniform(.03, .06), .22); put(y, clatter(r, .1, 3, 1100, 2000), d * p, .13); return out(y, d, .1, 1.1)
c('claw_swing', swing_, -23, 22, .38, 4, 'Claws slash')
def clawhit_(r, d):
    y = buf(d); put(y, mass(r, r.uniform(72, 88), .26), 0, 1); t = 0.0
    for i in range(4):                                                                  # four nails, four short tears through cloth
        m = N(r.uniform(.05, .1)); put(y, norm(bp(white(r, m), 600, 3800, 1) * gate(r, m, 210, .8, 1200) * decay(m, m / FS, .003)), t, r.uniform(.25, .45)); put(y, claw(r, 1, r.uniform(900, 1500)), t, .3); t += r.uniform(.011, .024)
    put(y, garment(r, .22), .03, .22); put(y, big(r, 760, .7), .008, .4); put(y, wet(r, .14, 5), .05, .14); return out(y, d, .12, 1.6)
c('claw_hit', clawhit_, -17, 28, .42, 4, 'Claws strike')
def wall_(r, d):
    y = buf(d); up = r.random() < .5; put(y, claw(r), 0, .5); put(y, claw(r), .018, .4); put(y, deck(r, 170, .25), 0, .5)
    put(y, rake(r, d - .06, r.uniform(430, 620), 110 if up else 260, 300 if up else 80, lambda n: curve(n, (0, .8), (.25, 1), (.6, .5), (1, 0)), 3600, 4), .004, .85); put(y, bone(r, 800), d - .13, .25); return out(y, d, .12, 1.3)
c('claw_wall', wall_, -20, 26, .55, 4, 'Claws scratch metal')
def stab_(r, d):
    y = buf(d); hit = .45; put(y, tendon(r, .3, 22, 70, 210, lambda n: np.linspace(.3, 1, n), .1), 0, .32); put(y, clatter(r, .32, 8, 800, 1700, .5, (.5, .8, 1)), 0, .4)     # coils overhead
    put(y, rush(r, .3, 220, 2200, .72, 2, .3), hit - .215, .7)
    put(y, big(r, r.uniform(800, 1000), .62), hit, 1); put(y, bone(r, 1500, .06), hit + .006, .6); put(y, mass(r, 78, .2), hit, .6); put(y, clatter(r, .13, 5, 1000, 2000, 2.0, (1, .3), .03), hit + .015, .4)       # and locks straight
    return out(y, d, .1, 1.3, .1, r)
c('stab', stab_, -17, 28, .72, 3, 'A tail stabs')
def stabhit_(r, d):
    y = buf(d); put(y, mass(r, r.uniform(66, 78), .25), 0, 1); put(y, big(r, 620, .5, .1), .002, .7); put(y, bone(r, 1150, .08), 0, .75)
    m = N(.055); put(y, norm(modes(crackle(r, .055, 700, 300, 4000), 560, 'bone', 6, r=r)) * decay(m, .06, .001), .002, 1.0); put(y, garment(r, .12, 2), .005, .2)
    put(y, wet(r, .2, 9) * decay(N(.2), .2, .01), .035, .32); put(y, big(r, 420, .5), .008, .4); put(y, clatter(r, .12, 4, 900, 1700, 2), .08, .16); return out(y, d, .12, 1.6)
c('stab_hit', stabhit_, -16, 28, .4, 3, 'A tail strikes')
def sweep_(r, d):
    y = buf(d); pk = r.uniform(.5, .6); put(y, rush(r, d - .05, 90, 1000, pk / d, 3, .7), 0, 1); put(y, big(r, 700, .6), 0, .4); put(y, tendon(r, .25, 20, 50, 190, None, 0), 0, .2)
    x = clatter(r, d - .15, 17, 750, 1700, .8, (.2, .6, 1, .4), .04); put(y, doppler(x, 1.15, .85), .02, .45); return out(y, d, .2, 1.2)
c('sweep', sweep_, -18, 28, .92, 3, 'A tail sweeps')
def sweephit_(r, d):
    y = buf(d); put(y, mass(r, 56, .38), 0, 1); m = N(.06); put(y, norm(lp(white(r, m), 1700) * decay(m, .05, .001)), 0, .55)              # a broad wet slap
    for i, t in enumerate(np.cumsum(r.uniform(.009, .026, 6))): put(y, bone(r, 640 + 120 * i, .06), t, .5 * .8 ** i)                             # vertebrae follow around the body
    put(y, garment(r, .25), .02, .25); return out(y, d, .18, 1.6)
c('sweep_hit', sweephit_, -15, 30, .5, 3, 'A heavy hit')

# ---- the hunt ----
def charge_(r, d):
    y = buf(d); m = .36; put(y, tendon(r, m, 16, 95, 200, lambda n: curve(n, (0, .5), (.8, 1), (1, .2)), .1), 0, .55); put(y, clatter(r, .28, 7, 500, 1100, .4, (.8, .6, 1)), 0, .5)
    put(y, air(r, .34, (.85, 1.1, 1.5), lambda n: curve(n, (0, .1), (.85, 1), (1, 0)), 34, .6, 3000, .3), 0, .6); n = N(m); put(y, sine(np.geomspace(42, 78, n), n) * curve(n, (0, 0), (.85, 1), (1, 0)) * gate(r, n, 22, .7, 60), 0, .16); return out(y, d, .07, 1.2)
c('lunge_charge', charge_, -22, 24, .4, 2, 'It coils')
def leap_(r, d):
    y = buf(d); f = r.uniform(92, 112); put(y, mass(r, 48, .4), 0, 1); put(y, deck(r, 82, .4), 0, .5); [put(y, claw(r), t, .4) for t in r.uniform(0, .04, 4)]        # the floor takes the kick
    put(y, voice(r, .62, (f * .7, f * 1.7, f * 1.35, f * .6), (.8, 1.45, 1.2, .75), lambda n: curve(n, (0, .2), (.12, 1), (.5, .8), (1, 0)), .55, 18, .4, 4600, .55), .015, 1.15)
    put(y, clatter(r, .4, 13, 600, 1500, 1.3, (.6, 1, .3)), .04, .3); put(y, rush(r, .6, 130, 1500, .45, 3, .5), .02, .26); return out(y, d, .25, 1.7, .1, r)
c('lunge_leap', leap_, -15, 34, .82, 3, 'It lunges')
def lungehit_(r, d):
    y = buf(d); g = r.uniform(.03, .055); put(y, mass(r, 50, .42), 0, 1); put(y, mass(r, 88, .2), g, .7); put(y, garment(r, .3, 4), .01, .3); put(y, big(r, 520, .5, .1), .004, .6); put(y, clatter(r, .25, 9, 600, 1400, 2, (1, .4, .1)), .02, .45)
    put(y, voice(r, .26, (120, 60), (1.2, .8), lambda n: hump(n, .12, 1), .5, 30, .2, 3200, .9), g, .5); return out(y, d, .22, 1.7)
c('lunge_hit', lungehit_, -15, 30, .6, 3, 'A heavy hit')
def miss_(r, d):
    y = buf(d); put(y, mass(r, 58, .3), 0, .9); [put(y, claw(r), t, .4) for t in r.uniform(0, .06, 5)]; put(y, rake(r, .5, 460, 280, 45, lambda n: curve(n, (0, .5), (.15, 1), (.6, .5), (1, 0)), 3600, 4), .02, .6)
    t = r.uniform(.32, .42); put(y, mass(r, 74, .22), t, .45); put(y, clatter(r, .3, 9, 550, 1400, 1.8, (1, .5, .2)), t, .4); put(y, voice(r, .4, (70, 52), (1, .8), lambda n: hump(n, .3, 1.3), .5, 14, .25, 2200, 1.1), t + .03, .35); return out(y, d, .2, 1.4)
c('lunge_miss', miss_, -18, 28, .95, 3, 'Claws skid')
def reach_(r, d):
    y = buf(d)
    for i, t in enumerate(times(r, 6, .26, 0, .5)): put(y, bone(r, 520 * 1.16 ** i, .06), t, .3 + .1 * i)                            # elbows and knuckles unfold upward
    put(y, tendon(r, .26, 24, 80, 260, None, .1), 0, .3); put(y, rush(r, d - .06, 180, 1500, .55, 3, .3), 0, .75); put(y, air(r, .4, (.9, 1.4), lambda n: hump(n, .7, 1.3), 30, .6, 2800, .3), .03, .4); return out(y, d, .12, 1.15)
c('grab_reach', reach_, -21, 22, .52, 2, 'It reaches out')
def catch_(r, d):
    y = buf(d); t = 0.0; put(y, mass(r, 54, .4), .012, 1); put(y, mass(r, 105, .2), 0, .7)
    for i in range(r.integers(5, 8)): put(y, big(r, r.uniform(700, 1300), .75, .06), t, r.uniform(.45, .8)); t += r.uniform(.006, .02)                    # the hand shuts, finger by finger
    put(y, garment(r, .4, 4), .02, .38); put(y, tendon(r, .4, 60, 22, 210, lambda n: np.linspace(1, 0, n), .15), .07, .25); f = r.uniform(74, 92)
    put(y, voice(r, .68, (f, f * 1.6, f * .95, f * .55), (.75, 1.25, 1.0, .7), lambda n: curve(n, (0, .1), (.14, 1), (.55, .75), (1, 0)), .6, 19, .5, 3800, .75), .07, .95)                      # then the skull opens right beside you
    put(y, clatter(r, .35, 9, 500, 1100, 1.4), .2, .25); return out(y, d, .28, 1.7, .08, r)
c('grab_catch', catch_, -15, 30, .98, 3, 'It grabs someone')
def throw_(r, d):
    y = buf(d); rel = .3; f = r.uniform(60, 72); put(y, tendon(r, .3, 26, 95, 190, lambda n: np.linspace(.4, 1, n), .1), 0, .45); put(y, big(r, 620, .6), 0, .45)
    put(y, voice(r, .5, (f, f * 1.5, f * .8), (.8, 1.3, .8), lambda n: curve(n, (0, .25), (.55, 1), (1, 0)), .5, 24, .35, 3400, .8), 0, .65); put(y, mass(r, 66, .25), rel, .6); put(y, clatter(r, .22, 8, 600, 1500, 1.6, (1, .4)), rel, .5); put(y, rush(r, .5, 120, 1300, .3, 3, .6), rel - .09, .9); return out(y, d, .22, 1.45)
c('throw', throw_, -17, 30, .82, 3, 'It hurls someone')
def struggle_(r, d):
    y = buf(d); k = r.integers(0, 3); put(y, garment(r, d - .04, 3), 0, .55); put(y, garment(r, .06, 2), 0, .5); at = r.uniform(.0, .012)
    if k < 2: put(y, lp(hollow(thud(r, 130, .12, 1.4, .08, 1)), 1400), at, .8); put(y, bone(r, 520, .06), at + .004, .35)                    # a fist on its ribs
    if k > 0: put(y, tendon(r, .18, 40, 25, 250, None, 0), .03, .35)
    return out(y, d, .08, 1.2)
c('struggle', struggle_, -25, 20, .27, 5, 'Someone struggles')
def escape_(r, d):
    y = buf(d); t = 0.0; m = N(.18); put(y, norm(bp(pink(r, m), 400, 3200, 1) * gate(r, m, 90, .8, 700) * hump(m, .3, 1)), 0, .5); put(y, garment(r, .4, 4), 0, .4)
    for i in range(5): put(y, big(r, r.uniform(700, 1300), .8, .06), t, .75 * .88 ** i); t += r.uniform(.018, .05)                                 # fingers forced open
    put(y, mass(r, 82, .22), .05, .5); put(y, voice(r, .55, (110, 82, 58), (1.35, 1, .8), lambda n: curve(n, (0, .4), (.2, 1), (1, 0)), .55, 15, .2, 3000, 1.2), .1, .6); put(y, clatter(r, .3, 7, 600, 1400, 1.7), .3, .25); return out(y, d, .25, 1.4)
c('escape', escape_, -18, 26, .85, 2, 'Someone breaks free')
def hurt_(r, d):
    y = buf(d); f = r.uniform(170, 215); two = r.random() < .5; put(y, big(r, 560, .55, .1), 0, .75); put(y, mass(r, 92, .16), 0, .4)
    e = (lambda n: curve(n, (0, .5), (.08, 1), (.32, .8), (.4, .12), (.48, .9), (1, 0))) if two else (lambda n: curve(n, (0, .5), (.08, 1), (.5, .65), (1, 0)))                           # the breath catches in half the takes
    put(y, voice(r, .52, (f, f * 1.5, f * .9, f * .4), (1.5, 1.8, 1.25, .8), e, .6, 33, .15, 4600, .9), .006, .9)
    m = N(.42); w = 820 * np.interp(np.linspace(0, 1, m), (0, .15, 1), (1, 1.5, .7)); x = lp(white(r, m), 90) * 5; put(y, norm(np.sin(2 * np.pi * np.cumsum(w * (1 + .05 * x / (np.std(x) + 1e-9))) / FS) * e(m) * gate(r, m, 41, .8)), .012, .2)      # air tearing through a cracked socket
    put(y, clatter(r, .35, 10, 600, 1500, 1.9, (1, .6, .2)), .05, .35); return out(y, d, .2, 1.8, .1, r)
c('hurt', hurt_, -16, 32, .7, 4, 'The creature shrieks')
def stagger_(r, d):
    y = buf(d); put(y, big(r, 480, .5, .12), 0, .6); put(y, mass(r, 60, .3), 0, .7); put(y, voice(r, .85, (150, 105, 88, 42), (1.4, 1.1, .95, .7), lambda n: curve(n, (0, .5), (.06, 1), (.35, .5), (.45, .7), (1, 0)), .6, 13, .3, 3400, 1.0), .01, .8)
    for t, g in ((r.uniform(.24, .32), .75), (r.uniform(.5, .62), .6)): put(y, step_(r, .4), t, g)                                           # two bad steps
    put(y, clatter(r, .75, 20, 500, 1500, 1.7, (1, .6, .5, .2)), .06, .42); return out(y, d, .3, 1.6)
c('stagger', stagger_, -16, 30, 1.15, 2, 'The creature staggers')

# ---- the change: one line cut in five. Marks at 0, .35, .65, .95 and 1.25 s; every part leans over the next mark, the pressure
# tone climbs where the last one stopped, tendons quicken, bones get bigger, and only the last part has a voice. ----
def strain(r, sec, f0, f1, g=1.0):
    n = N(sec); e = curve(n, (0, .55), (.15, .8), (.7, 1), (1, 0)) * gate(r, n, 15, .5, 60); return norm((norm(lp(growl(r, n, np.geomspace(f0, f1, n) / 100), 420)) + norm(lp(pink(r, n), 130)) * .5) * e, g * .55)
def chain(y, mark, sec, g):
    """The piece of the reference roar that belongs to this mark; neighbours overlap on the same source time, so five events make one roar."""
    x = rec('Alien Transform'); n = N(sec); k = .8; t = (mark + np.arange(n) / FS) * k * FS; z = np.interp(t, np.arange(len(x)), x) + np.interp(t * .5 + FS * .1, np.arange(len(x)), x) * .6; return put(y, norm(z) * adsr(n, .05 if mark else .004, .14), 0, g)
def m_start(r, d):
    y = buf(d); chain(y, 0, d, 0.8); put(y, strain(r, d, 38, 47), 0, .55); put(y, garment(r, .3, 2, 1800), 0, .3); put(y, tendon(r, d - .02, 12, 40, 190, lambda n: curve(n, (0, .5), (.7, 1), (1, 0)), .3), 0, .8)
    put(y, air(r, .4, (.7, .85), lambda n: hump(n, .4, 1.2), 12, .85, 1700), .03, .55); put(y, big(r, 640, .5), r.uniform(.19, .25), .5); put(y, wet(r, .35), .12, .3); return out(y, d, .14, 1.2)
c('morph_start', m_start, -20, 26, .55, 2, 'Something is wrong with someone')
def m_spine(r, d):
    y = buf(d); chain(y, 0.35, d, 0.85); put(y, strain(r, d, 47, 56), 0, .5); t = 0.0
    for i in range(9): put(y, big(r, 560 + 55 * i, .5 + .03 * i, .1), t, r.uniform(.6, 1) * (.7 + .035 * i)); put(y, thud(r, 90, .09, 1.5, .06, .8), t, .3); t += .04 * r.uniform(.45, 1.45)        # the ripple climbs
    put(y, tendon(r, d - .05, 30, 70, 210), 0, .4); put(y, wet(r, d - .08), .02, .28); return out(y, d, .15, 1.45)
c('morph_spine', m_spine, -18, 28, .54, 3, 'A spine cracks')
def m_claws(r, d):
    y = buf(d); chain(y, 0.65, d, 0.9); put(y, strain(r, d, 56, 67), 0, .45); put(y, rake(r, .3, 300, 60, 210, lambda n: curve(n, (0, .3), (.8, 1), (1, 0)), 3200, 3), 0, .4); put(y, wet(r, .3), 0, .3); t = r.uniform(0, .01)
    for i in range(6): put(y, bone(r, 700 * 1.13 ** i, .07), t, .65); put(y, claw(r), t + .012, .35); t += r.uniform(.022, .075)                                      # sheath, slide, lock, again
    put(y, big(r, 760, .6), min(t, .32), .8); put(y, tendon(r, d - .05, 45, 105, 260, None, 0), 0, .3); return out(y, d, .15, 1.4)
c('morph_claws', m_claws, -17, 26, .52, 3, 'Claws extend')
def m_skull(r, d):
    y = buf(d); chain(y, 0.95, d, 1.0); put(y, strain(r, d, 67, 80), 0, .5); put(y, big(r, 460, .42, .13), 0, 1); put(y, mass(r, 64, .3), 0, .6)
    m = N(.2); put(y, norm(modes(crackle(r, .2, 330, 200, 3500), 260, 'bone', 6, r=r)) * curve(m, (0, 1), (1, .1)), .015, .55); put(y, wet(r, .3), .04, .4)                    # sutures part
    n = N(.4); put(y, norm(morphing(pink(r, n) * curve(n, (0, 0), (.75, 1), (1, 0)) * gate(r, n, 26, .6), (2.2, 1.5, 1.0), 1.3)), .06, .38)                                 # and the cavity grows down to its final pitch
    put(y, big(r, 520, .5, .12), r.uniform(.25, .3), 1.1); put(y, bone(r, 760, .08), .3, .5); return out(y, d, .16, 1.45)
c('morph_skull', m_skull, -15.5, 28, .56, 2, 'A skull splits open')
def m_tail(r, d):
    y = buf(d); chain(y, 1.25, d, 1.1); put(y, strain(r, .36, 80, 100), 0, .5); put(y, clatter(r, .32, 15, 600, 1500, .45, (.6, .8, 1), .05), 0, .7); put(y, rush(r, .4, 110, 900, .7, 2, .5), 0, .5); hit = r.uniform(.3, .35)
    put(y, mass(r, 46, .45), hit, 1); put(y, deck(r, 90, .4), hit, .45); put(y, clatter(r, .35, 9, 700, 1600, 2.2, (1, .4, .1)), hit + .01, .45)                               # unrolls and slaps the floor
    put(y, voice(r, .85, (58, 96, 70, 44), (.8, 1.2, 1, .75), lambda n: curve(n, (0, 0), (.25, .9), (.5, 1), (1, 0)), .55, 16, .45, 3600, 1.0), .16, .85); return out(y, d, .35, 1.6, .1, r)     # the first breath of the new body
c('morph_tail', m_tail, -15, 28, 1.15, 2, 'A tail unfurls')
def gasp(r, sec=.34):
    """Lungs again: a person's inhale, plain and small after all that."""
    n = N(sec); return norm(lp(tract(pink(r, n), [(640, 4, 1), (1450, 6, .7), (2600, 7, .4)]), 4200) * curve(n, (0, 0), (.6, 1), (.85, .5), (1, 0)))
def revert_(r, d):
    y = buf(d); n = N(1.05); x = fade(speed(rec('Alient revert'), 1.45 * np.linspace(1, .8, 64)), .004, .3); put(y, norm(x) + norm(lp(speed(rec('Alient revert'), .8), 300))[:len(x)] * .4, 0, 1.2); put(y, strain(r, 1.05, 88, 38), 0, .3); put(y, clatter(r, .34, 14, 700, 1600, 2.0, (1, .7, .3), .05), 0, .7); put(y, voice(r, .5, (74, 48), (1, 1.4), None, .5, 13, .25, 2400, 1.2), 0, .4)     # tail reeled in, last breath leaves
    put(y, norm(morphing(pink(r, N(.4)) * hump(N(.4), .4, 1), (1, 1.6, 2.4), 1.3)), .25, .35); put(y, big(r, 480, .5, .12), r.uniform(.3, .4), .8)                                                              # the shell folds
    for i, t in enumerate(times(r, 6, .32, .48, 1.4)): put(y, bone(r, 1300 * .87 ** i, .07), t, .55)                                                                                 # fingers
    t = .66
    for i in range(7): put(y, big(r, 900 - 50 * i, .55, .09), t, .75 * .9 ** i); t += r.uniform(.022, .07)                                                                    # spine, downwards
    put(y, tendon(r, 1.0, 70, 16, 210), 0, .3); put(y, wet(r, 1.0), .05, .26); put(y, garment(r, .4, 3), .95, .3); put(y, gasp(r), r.uniform(1.08, 1.16), .5); return out(y, d, .15, 1.35)
c('revert', revert_, -19, 26, 1.65, 2, 'The creature snarls and folds away')
def forced_(r, d):
    y = buf(d); put(y, mass(r, 52, .35), 0, .9); put(y, big(r, 420, .4, .14), 0, .9); a = arc(r, .24); put(y, norm(lp(a, 3800)) * decay(len(a), .3), .004, .35)
    put(y, voice(r, .36, (225, 260, 120, 55), (1.6, 1.9, 1.3, 2.3), lambda n: curve(n, (0, .7), (.1, 1), (.7, .7), (1, 0)), .65, 37, .2, 4600, .9), .01, .9)                       # a shriek while the skull shrinks around it
    x = clatter(r, .28, 20, 420, 1500, .4, (.6, .8, 1)); put(y, x, .03, .7); put(y, wet(r, .4), .06, .35); hit = r.uniform(.32, .37)
    put(y, mass(r, 44, .4), hit, 1); [put(y, big(r, f, .5, .1), hit + t, .7) for f, t in ((520, 0), (700, .018), (610, .05))]; put(y, garment(r, .35), hit + .04, .35); put(y, clatter(r, .25, 5, 600, 1200, 2), hit + .08, .22); put(y, gasp(r, .3), hit + .34, .3); return out(y, d, .2, 1.8)
c('revert_forced', forced_, -16, 30, 1.1, 2, 'The creature collapses into a person')
