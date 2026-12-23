"""The score, the player's own body and the round cues. Everything here plays in the listener's head, so most of it is stereo.
The score is texture, not tune: stems of exactly 32 s on one grid (75 beats a minute, 40 beats, sixteenths of .2 s) and one
pitch world, a cluster round a 43 Hz hull tone. Each stem has its own form over the 32 s and its big moments sit where the other
stems are thin, so that hollow, + unease, + dread, + hunt can be stacked in sync. All loops are circular: whatever rings past
the end is written to the beginning, and filters and rooms work on the circle."""
from studio import *
from human import add

SIX = .2                                     # a sixteenth
HULL = 43.0                                  # the lowest hull tone
W = [HULL * k for k in (1, 1.061, 1.417, 1.502, 2.0, 2.118, 2.834, 3.0, 3.178, 4.0, 4.243, 5.67, 6.36, 8.49)]   # the pitch world

# ---- a stage for sounds in stereo, straight or circular ----
class Stage:
    def __init__(s, sec, loop=False): s.n = N(sec); s.loop = loop; s.dry = np.zeros((s.n, 2)); s.send = np.zeros((s.n, 2))
    def _write(s, bus, x, i, g):
        while len(x) and np.any(g):
            if s.loop: i %= s.n
            elif i >= s.n: return
            m = min(len(x), s.n - i); bus[i:i + m] += x[:m, None] * g; x = x[m:]; i += m
    def put(s, x, at, g=1.0, pan=0.0, wet=.3, dry=1.0):
        """pan -1..1: level plus up to .5 ms between the ears; wet and dry are gains to the room and to the front."""
        a = (pan + 1) * np.pi / 4; i = N(at) if at > 0 else 0
        for c, k in ((0, np.cos(a)), (1, np.sin(a))):
            d = int(22 * max(0, pan if c == 0 else -pan)); ch = np.eye(2)[c]
            s._write(s.dry, x, i + d, ch * k * g * dry); s._write(s.send, x, i + d, ch * (k * .8 + .2) * g * wet)
        return s
    def bed(s, x, g=1.0): s.dry += x * g; return s
    def out(s, r, sec=3.0, tone=2600, cut=60, comb=0, pre=.03, mono=110):
        """Room on the send bus, lows folded to the middle."""
        m = s.n if s.loop else s.n * 2; H = np.zeros((m // 2 + 1, 2), complex); k = min(N(sec), s.n); t = T(k)
        for c in (0, 1):
            h = white(r, k); h = lp(h, tone * .3) * np.exp(-6.9 * t / sec) * 1.6 + hp(lp(h, tone), tone * .3) * np.exp(-6.9 * t / (sec * .42)); h = hp(h, cut); h *= np.clip((t - pre) / .012, 0, 1)
            h /= np.sqrt(np.sum(h * h)) + 1e-9
            if comb: q = sum(reso(h, comb * j, 26) for j in (1, 2.1, 3.27)); h = h * .8 + q / (np.sqrt(np.sum(q * q)) + 1e-9) * .6
            H[:, c] = np.fft.rfft(h, m)
        f = np.fft.rfftfreq(m, 1 / FS); Y = np.fft.rfft(s.dry, m, axis=0) + np.fft.rfft(s.send, m, axis=0) * H
        M, S = Y[:, 0] + Y[:, 1], (Y[:, 0] - Y[:, 1]) / np.sqrt(1 + (mono / np.maximum(f, 1)) ** 6); s.Y, s.f, s.m = np.stack([M + S, M - S], 1) * .5, f, m; return s
    def tone(s, *bells, lo=26, hi=14000):
        """Final colour: (centre Hz, dB, width in octaves) bells, then the band edges. Zero phase, circular."""
        f = np.maximum(s.f, 1); g = sum(d * np.exp(-(np.log2(f / c) / w) ** 2) for c, d, w in bells) if bells else 0
        y = np.fft.irfft(s.Y * (10 ** (np.asarray(g) / 20) * band(lo, hi, 2)(f))[:, None], s.m, axis=0)[:s.n]; return y
def ending(y, a=.002, rel=.7):
    """Clean edges for a one-shot."""
    e = np.ones(len(y)); k = N(a); e[:k] = np.linspace(0, 1, k); k = min(len(y), N(rel)); e[-k:] *= np.cos(np.linspace(0, np.pi / 2, k)) ** 2; return y * e[:, None]
def soft(y, k=1.0, top=None): p = top or np.max(np.abs(y)) + 1e-9; return np.tanh(y / p * k) / np.tanh(k) * p
def cyc(n, *pts):
    """A smooth curve round the circle: (second, value) points."""
    p = sorted(pts); p = [(p[-1][0] - n / FS, p[-1][1])] + p + [(p[0][0] + n / FS, p[0][1])]; t = np.arange(0, n, 64) / FS; a, v = map(np.array, zip(*p)); i = np.clip(np.searchsorted(a, t, 'right') - 1, 0, len(a) - 2)
    x = (t - a[i]) / (a[i + 1] - a[i]); x = x * x * (3 - 2 * x); return np.interp(np.arange(n) / FS, np.append(t, n / FS), np.append(v[i] * (1 - x) + v[i + 1] * x, (v[i] * (1 - x) + v[i + 1] * x)[0]))
def pair(r, n, shape): return np.stack([loopnoise(r, n, shape), loopnoise(r, n, shape)], 1)
def peaks(*p, floor=0.0):
    """Air through cavities: a noise spectrum made of narrow (Hz, gain, relative width) hills."""
    return lambda f: sum(g * np.exp(-((f / c - 1) / w) ** 2) for c, g, w in p) + floor * band(80, 700)(f) / np.sqrt(f / 80)

# ---- voices of the score ----
def wire(r, sec, f, parts=9, tilt=1.0, beat=.5, stiff=.0004, live=.7, grit=.0, slow=1.2):
    """A long bowed wire or rim: stiff partials that come and go on their own, doubled a fraction of a hertz away so it beats.
    f is a number or points for curve(). Made at a quarter of the rate: nothing above 5 kHz."""
    q = 4; m = N(sec) // q + 1; f = curve(m, *f) if isinstance(f, tuple) else np.full(m, float(f)); f = f * (1 + .0025 * wander(r, m, 1.5 * q, -1, 1)); ph = 2 * np.pi * np.cumsum(f) * q / FS; tt = np.arange(m) * q / FS; y = np.zeros(m); fm = f.max()
    for k in range(1, parts + 1):
        s = k * np.sqrt(1 + stiff * k * k)
        if s * fm > 4600: break
        a = (1 - live) + live * wander(r, m, slow * q, 0, 1) ** 1.5 * 1.6; y += a / k ** tilt * (np.sin(s * ph + r.uniform(0, 6)) + .8 * np.sin(s * ph + 2 * np.pi * beat * r.uniform(.6, 1.5) * tt + r.uniform(0, 6)))
    if grit: z = np.maximum(0, np.sin(ph)) ** 6 * white(r, m); y += tract(z, [(4 * 420, 3, 1), (4 * 900, 3, .7), (4 * 1900, 4, .4)]) * grit * 5   # hair catching once per turn of the wire (the filters run at a quarter rate)
    return resample_poly(y, q, 1)[:N(sec)]
def swell(x, peak=.5, sharp=1.4): return x * hump(len(x), peak, sharp)
def cable(r, f, sec=2.6, damp=.12, bright=.12, sag=.012):
    """A slack steel cable plucked far too low: pitch starts sharp, the anchor plate knocks."""
    x = pluck(r, f, sec + .1, damp, bright); n = len(x); x = speed(x, 1 + sag * np.exp(-np.linspace(0, 9, 128))); y = unit(x) + unit(modes(x, f * 2.7, 'iron', 14, r=r, count=5)) * .35
    y = y[:N(sec)] * decay(min(len(y), N(sec)), sec * 1.1, .003); return put(y, lp(strike(r, 'iron', r.uniform(150, 210), .3, .5, ring=.6), 1400), 0, .35)
def legno(r, f, g=1.0):
    """The wood of a bow on a dead wire: a dry knock, with a trace of pitch."""
    y = buf(.22); put(y, strike(r, 'wood', f * r.uniform(.96, 1.04), .1, .4 + .4 * g, hard=.7), 0, .7); put(y, bp(pluck(r, f * .5, .2, .9, .15), 90, 1800, 1) * decay(N(.2), .16), .001, .7); return lp(y, 2600) * g
def skin(r, f=52, sec=.7, hard=.5):
    """A pressure door taking a blow from the other side: weight, plate, the bolts answering."""
    y = buf(sec); put(y, thud(r, f, sec * .9, 1.9, sec * .7, .45), 0, 1); put(y, lp(strike(r, 'iron', f * 2.6, sec, .7, ring=.7), 900), .001, .5 * hard + .15); put(y, lp(scatter(r, lambda: strike(r, 'steel', r.uniform(380, 700), .1, .4, ring=.12), .14, 4), 2400), .018, .16 * hard); return y
def plateau(r, f, sec=1.6, force=.8, dark=2600): return lp(strike(r, 'sheet', f, sec, force, ring=2.4, spread=.05) + strike(r, 'iron', f * .53, sec, force, ring=1.8) * .7, dark) * decay(N(sec), sec, .001)
def scrape(r, sec, a, b, f0=95, wet=.5):
    """A coin drawn along a wound string: the windings give the pitch, the string and its frame colour it."""
    n = N(sec); k = curve(n, (0, a), (r.uniform(.4, .7), (a + b) / 2 * r.uniform(.8, 1.2)), (1, b)); x = stickslip(r, sec, k, .12, 7000); y = unit(modes(x, f0, 'iron', 16, r=r)) + unit(hp(x, 1500)) * .3 + unit(modes(x, f0 * 2.9, 'steel', 40, r=r, count=4)) * wet; return y * (.45 + .55 * wander(r, n, 11)) * hump(n, .6, .9)
def moan(r, sec, f0, rate=(26, 50)):
    """Hull metal bending: friction through a big body, bent in pitch while it goes."""
    return speed(groan(r, sec * 1.15, f0, rate, 'iron', 48, .35, .2), 1 + .13 * np.sin(np.linspace(0, r.uniform(3, 5), 64)))
def pressure(sec, f, depth=.35): n = N(sec); return sine(f * (1 + depth * np.exp(-T(n) * 9)), n) + .35 * sine(f * 2.01 * (1 + depth * np.exp(-T(n) * 9)), n)

# ---- stems ----
LOOP = dict(range=16, peak=.62, dur=32.0, var=1, sub=None, hd=True, loop=True, stream=True)
def hollow(r, d):
    """Almost nothing: the air of a very large hull, and one bowed overtone a long way off."""
    s = Stage(d, True); n = s.n
    s.bed(pair(r, n, pinkband(55, 420, 1)) * cyc(n, (3, .55), (10, 1), (17, .5), (24, .85), (29, .4))[:, None], .34)
    for c, w, pts in ((61, .05, ((2, .2), (9, 1), (16, .1), (26, .5))), (97.5, .035, ((0, .1), (6, .1), (14, .9), (22, .1))), (154, .03, ((5, .6), (12, .05), (21, 1), (28, .1))), (243, .025, ((3, .05), (18, .1), (25, .9), (30, .2)))):
        s.bed(pair(r, n, peaks((c, 1, w))) * cyc(n, *pts)[:, None], .3 * (61 / c) ** .35)   # cavities that speak in turn
    s.bed(pair(r, n, pinkband(1800, 7000, 1)) * cyc(n, (4, .2), (12, 1), (20, .15), (27, .7))[:, None], .018)
    for at, sec, f, g, p in ((9.6, 11, W[11] * 2, .5, .45), (12.8, 9, W[12] * 2.67, .2, .2), (24.8, 8, W[10] * 3, .17, -.6)):
        s.put(swell(wire(r, sec, f, 4, 1.3, .35, .012, .8), .42, 1.8), at, g * .5, p, 1, .12)
    s.put(lp(plateau(r, 118, 2.4, .5, 500), 420), 21.6, .3, -.35, 1, .0)   # something settles, once
    return s.out(r, 6.5, 1900, 50, 41).tone((250, -2, 1), hi=9000)
def unease(r, d):
    """Slow beating dissonances that lean on each other, bowed wire, a cable plucked when nobody expects it."""
    s = Stage(d, True)
    for at, sec, notes in ((30.4, 11.5, (W[6], W[8])), (6.4, 10, (W[7], W[7] * 1.055, W[10])), (14.4, 11, (W[6] * .99, W[9], W[10])), (23.2, 10, (W[5], W[8], W[8] * 1.05))):
        for i, f in enumerate(notes): s.put(swell(lp(wire(r, sec - i * .8, f, 7, 1.25, .45 + .25 * i, live=.75), 1100), r.uniform(.4, .6), 1.5), at + i * .8, .12, (-.6, .55, 0)[i], .6, .55)
    for at, sec, f, g, p in ((2.4, 6.5, W[13] * 1.5, .5, .7), (11.2, 5.0, ((0, W[13] * 1.61), (.6, W[13] * 1.58), (1, W[13] * 1.5)), .55, -.7), (18.4, 7.5, W[13] * 2.13, .36, .35), (26.4, 5.5, ((0, W[12] * 2), (1, W[12] * 2.09)), .55, -.3)):
        s.put(swell(wire(r, sec, f, 6, .9, .9, .001, .85, .25), .6, 1.7), at, g * .24, p, .9, .35)
    for at, f, g, p in ((5.6, W[4], 1, -.35), (6.2, W[5], .45, -.2), (13.0, W[6], .7, .5), (20.8, W[3], 1, .1), (22.0, W[5], .5, .4), (22.4, W[5] * 1.01, .3, .45), (30.2, W[7], .55, -.6)):
        s.put(cable(r, f, r.uniform(2.2, 3.4), r.uniform(.05, .16)), at + r.uniform(0, .02), g * .75, p, .55, .8)
    s.put(speed(scrape(r, 1.6, 18, 7, 210), .8), 16.6, .08, .6, .9, .4)
    return s.out(r, 4.2, 2600, 70, 0).tone((2400, -2, .8), lo=55, hi=9000)
def dread(r, d):
    """Low clusters that swell and never resolve, a sub that breathes, bow wood on dead wire, metal under load."""
    s = Stage(d, True); n = s.n
    b = cyc(n, (0, .1), (2.2, 1), (4.6, .12), (8.2, .9), (10.8, .08), (13.2, .7), (15.2, .15), (18.6, 1), (22, .1), (24.4, .8), (26.6, .15), (29.4, .95))   # in, hold, out: never even
    sub = looptone(n, HULL) + .5 * looptone(n, HULL * 1.0145, 1) + .28 * looptone(n, HULL * 2 * 1.008, 2); s.bed(np.stack([sub, sub], 1) * b[:, None], .2); s.bed(pair(r, n, pinkband(90, 380, 2)) * (b ** 1.6)[:, None], .06)
    for at, sec, notes, g in ((28.8, 9.6, (0, 1, 2, 5), 1), (5.6, 9.6, (2, 3, 4, 6), .85), (12.0, 8, (1, 2, 5), .7), (17.6, 12.8, (0, 1, 3, 5, 6), 1.15)):
        for i, k in enumerate(notes):
            x = wire(r, sec, ((0, W[k] * 1.5), (.5, W[k] * 1.5 * r.uniform(.99, 1.01)), (1, W[k] * 1.5 * r.uniform(.955, .985))), 14, .85, .5, .0002, .6, .12, 2.5); m = len(x); e = hump(m, .62, 1.6)
            s.put((lp(x, 260) * (1 - e * .4) + lp(x, 1500) * e * 1.1) * e, at + r.uniform(0, .5), .085 * g, (i / (len(notes) - 1) - .5) * 1.5, .4, .7)
    for at, k, a in ((3.2, 5, 1), (4.8, 2, .6), (10.4, 7, .9), (15.6, 4, 1), (16.8, 9, .8), (23.2, 3, .7), (26.4, 6, 1), (27.6, 2, .5)):   # ticks in flurries that slow down or run away
        t, gap, bend, p = at, r.uniform(.1, .2), r.choice([.84, 1.19]), r.uniform(-.8, .8); f = r.choice([310, 365, 440, 520])
        for i in range(k): s.put(legno(r, f * r.uniform(.93, 1.07), r.uniform(.45, 1)), t, 2.0 * a, np.clip(p + r.uniform(-.2, .2), -1, 1), .4, .75); t += gap; gap = np.clip(gap * bend * r.uniform(.8, 1.25), .055, .5)
    for at, sec, f, g, p in ((11.2, 3.4, 88, .5, -.5), (21.2, 4.6, 64, .62, .55), (31.0, 2.6, 108, .34, .2)): s.put(moan(r, sec, f), at, g * .62, p, .9, .3)
    return s.out(r, 4.8, 1900, 45, 41).tone((2400, -3, 1), hi=8000)
def hunt(r, d):
    """Driving but never square: groups of threes and twos, hull percussion, strings scraped with metal. Leaves the voice band open."""
    s = Stage(d, True)
    bars = ((3, 3, 2, 3, 2, 3, 3, 2, 3, 3, 3, 2, 2, 3, 3), (3, 2, 3, 3, 2, 2, 3, 3, 3, 2, 3, 2, 3, 3, 3), (4, 5, 3, 7, 3, 2, 3, 2, 3, 3, 2, 3), (2, 3, 2, 3, 3, 2, 3, 2, 3, 3, 2, 2, 2, 3, 3, 2))   # each fills 8 s
    k = 0
    for q, bar in enumerate(bars):
        assert sum(bar) == 40
        for i, m in enumerate(bar):
            t = k * SIX; a = (1 if m == 3 else .8) * r.uniform(.85, 1) * (.7 if q == 2 and i < 5 else 1); f = (52, 49, 55, 46)[q] * (1 if m != 2 else 1.12)
            s.put(skin(r, f, .62, .9 if m == 3 else .4), t, .46 * a, 0, .16)
            if i % 4 != 3: s.put(lp(wire(r, .42, W[(0, 1, 0, 2)[q]] * 2, 16, .7, 3, .0002, .4, .2, 6), 700) * decay(N(.42), .4, .006), t + .004, .2 * a, r.uniform(-.25, .25), .15)   # a low bow stroke bites on the blow
            for j in range(1, m):
                if r.random() < (.75, .85, .3, .95)[q]: s.put(legno(r, r.choice([170, 205, 260]), r.uniform(.4, .9)) if r.random() < .6 else lp(strike(r, 'iron', r.uniform(230, 330), .16, .5, ring=.25), 1300), t + j * SIX + r.normal(0, .004), .42, r.choice([-.6, -.35, .4, .65]), .2)
            if q != 2 and i in (4, 10) or q == 2 and i in (1, 3): s.put(plateau(r, r.choice([172, 205, 243]), 1.7, .9), t + SIX * 2, .6, r.choice([-.7, .7]), .45, .7)
            k += m
    for at, sec, a, b, p, g in ((6.2, 1.8, 90, 420, -.6, .7), (13.4, 2.6, 260, 70, .6, .8), (18.0, 1.6, 50, 190, .2, .6), (21.6, 2.4, 110, 640, -.5, .9), (27.2, 1.2, 380, 160, .7, .7), (29.6, 2.6, 80, 560, -.2, 1)): s.put(scrape(r, sec, a, b, r.uniform(80, 120)), at, .36 * g, p, .35, .7)
    for at, sec, i in ((8, 8.4, 5), (22.4, 10, 6)):   # the wall of wires behind the second and last quarter
        for j, c in enumerate((1, 1.07, 1.5)): x = wire(r, sec, ((0, W[i] * c), (1, W[i] * c * 1.06)), 10, .8, 4, .0003, .7, .3, 7); s.put(swell(lp(x, 900), .78, 1.5), at, .04, (-.8, .8, 0)[j], .3)
    y = s.out(r, 1.9, 2400, 60, 0, .015).tone((2000, -8, 1.1), (300, -1.5, .8), hi=12000); return soft(y, 1.3)
def clock(r, d):
    """The last minute: an escapement that gains on you. Every eight seconds the gear below it steps down a size."""
    s = Stage(d, True); n = s.n; spring = r.uniform(.98, 1.02)
    def tick(g, tock):
        f = (640 if tock else 860) * spring; y = buf(.3); put(y, strike(r, 'steel', f * r.uniform(.995, 1.005), .16, .7, .005, ring=.1), 0, .5); put(y, strike(r, 'plastic', f * .5, .06, .7), .0, .6); put(y, thud(r, 118 if tock else 140, .12, 1.4, .08, .5), .002, .7)
        put(y, strike(r, 'steel', f * 1.6, .05, .4, ring=.05), r.uniform(.017, .023), .3); return lp(y, 5200) * g   # pallet, then the drop
    step, t, i, q = (.8, .4, .4, .2), 0.0, 0, 0   # everything sits 12 ms behind the grid, so that no attack is cut by the seam
    while t < d - .01:
        q = int((t + .001) / 8); s.put(tick((1 if i % 2 == 0 else .78) * r.uniform(.92, 1) * (1, .9, 1, .72)[q], i % 2), t + .012, .95, -.22 if i % 2 else .22, .22)
        if q == 2 and i % 4 == 3: s.put(tick(.4, 0), t + .2, .9, .5, .3)
        t = round(t + step[q], 4); i += 1
    for b in range(20):   # the heavy wheel, every 1.6 s, late in the form twice as often
        for off in ((0,) if b < 15 else (0, .8)): s.put(skin(r, 58, .6, .4), b * 1.6 + off + .012, .26, 0, .25)
    for at in (7.2, 15.2, 23.2, 31.2):   # ratchet: the works are rewound one tooth further
        for j in range(7): s.put(lp(strike(r, 'steel', 420 * (1 + .03 * j), .09, .6, ring=.08), 3200), at + .75 * (j / 7) ** .8, .4, .55 - j * .15, .3)
    t = np.arange(n) / n; y = np.zeros((n, 2))   # wires that always rise and never arrive: eight half-octave steps on the circle
    for j in range(8):
        u = (j + t) / 8; f = 62 * 2 ** (u * 4); ph = 2 * np.pi * np.cumsum(f) / FS; a = np.sin(np.pi * u) ** 2
        for c in (0, 1): y[:, c] += a * (np.sin(ph + c * .9) + .35 * np.sin(2.01 * ph + j)) * (.6 + .4 * np.sin(2 * np.pi * (3 + j) * (c * .5 + 4 * t)))
    s.bed(y * cyc(n, (0, .5), (7, .9), (9, .55), (15, 1), (17, .6), (23, 1.05), (25, .7), (31, 1.2))[:, None], .035)
    return s.out(r, 1.6, 3000, 70, 0, .01).tone((2600, -4, .9), hi=11000)
def prowl(r, d):
    """Inside the other skull: blood, bone and a slow double beat, the world muffled behind them."""
    s = Stage(d, True); n = s.n
    for c, w, pts in ((112, .09, ((0, .5), (6, 1), (13, .3), (21, 1), (27, .4))), (187, .07, ((2, .2), (9, .9), (16, .4), (24, 1), (30, .2))), (305, .06, ((4, .8), (11, .15), (19, .9), (26, .1))), (540, .05, ((1, .1), (8, .5), (15, .1), (23, .6), (29, .1)))):
        s.bed(pair(r, n, peaks((c, 1, w), (c * 1.33, .3, w))) * cyc(n, *pts)[:, None], .2 * (112 / c) ** .6)
    beats = [0, 3.2, 6.4, 9.4, 12.8, 16, 19.4, 22.4, 25.6, 29.0]; flow = [(t + .35, 1) for t in beats] + [(t + 2.0, .25) for t in beats]; s.bed(pair(r, n, pinkband(70, 330, 2)) * cyc(n, *flow)[:, None], .16)   # blood moves with the beat
    for t in beats:
        for off, f, g in ((0, 41, 1), (.42, 47, .62)): s.put(lp(put(thud(r, f, .9, 1.7, .75, .35), strike(r, 'bone', 128, .1, .6), 0, .35), 420), t + off, .95 * g, 0, .3)
    for at, sec, f, p in ((4.0, 7, W[2], -.5), (13.6, 8, W[1], .5), (24.0, 7.4, W[3], -.2)):   # a throat that is not using its voice
        x = wire(r, sec, ((0, f * 1.02), (.5, f), (1, f * .94)), 16, .55, .8, .0001, .5, .3, 3); v = tract(x, [(190, 5, 1), (430, 6, .6), (760, 8, .25)]); s.put(swell(unit(v), .45, 1.6), at, .17, p, .5, .6)
    for at, sec, p in ((7.6, .9, .6), (18.4, 1.3, -.6), (28.0, .8, .3)): s.put(lp(unit(stickslip(r, sec, (curve(N(sec), (0, 22), (1, 9))), .4, 900)), 700) * hump(N(sec), .4, 1), at, .1, p, .6)   # plates of bone easing
    s.put(swell(wire(r, 9, W[13] * 1.01, 3, 1.4, .6, .01, .8), .5, 1.8), 17.0, .035, .3, 1, .1)
    return s.out(r, 2.4, 800, 40, 61, .006).tone((187, 2, .5), hi=950)
add('score.hollow', hollow, db=-36, q=1.0, **LOOP)
add('score.unease', unease, db=-29, q=1.0, **LOOP)
add('score.dread', dread, db=-26, q=1.0, **LOOP)
add('score.hunt', hunt, db=-20, q=.8, **LOOP)
add('score.clock', clock, db=-23, q=.8, **LOOP)
add('score.prowl', prowl, db=-26, q=1.0, **LOOP)

# ---- stingers ----
def shriek(r, sec, lo, hi, count, bend=-.08, t60=1.6, jag=.0):
    """Many wires torn at once, each from its own place in the cluster, sagging afterwards."""
    out = []
    for i in range(count):
        f = lo * (hi / lo) ** ((i + r.uniform(0, .8)) / count); x = wire(r, sec, ((0, f * r.uniform(1.02, 1.09)), (.06, f), (1, f * (1 + bend * r.uniform(.5, 1.4)))), 8, .75, r.uniform(2, 7), .0006, .5, .5, 9); n = len(x)
        if jag: x = x * (1 - jag + jag * (wander(r, n, 16) > .42))
        out.append((x * decay(n, t60 * r.uniform(.6, 1.2), r.uniform(.004, .02)), r.uniform(0, .035), r.uniform(-1, 1)))
    return out
def sting_sight(r, d):
    v = r.permutation(3)[0]; s = Stage(d); s.put(skin(r, r.uniform(44, 52), 1.1, 1), 0, .62, 0, .3); s.put(pressure(1.6, 37) * decay(N(1.6), 1.5, .01), .01, .28, 0, 0)
    s.put(plateau(r, r.uniform(150, 235), 2.2, 1, 3000), .004 + .03 * v, .55, r.choice([-.5, .5]), .5)
    for x, at, p in shriek(r, d, *((290, 1050), (370, 900), (240, 1300))[v], (9, 8, 10)[v], (-.09, .05, -.16)[v], (1.7, 2.2, 1.4)[v], (0, .5, 0)[v]): s.put(lp(x, 4200), at, .2, p, .4, .8)
    s.put(scrape(r, .7, 700, 140, 120), .02 + .1 * v, .4, r.uniform(-.6, .6), .4)
    return ending(soft(s.out(r, 2.8, 3200, 60, 41, .02).tone((2800, -4, .9)), 1.6), rel=1.0)
def sting_body(r, d):
    v = r.integers(2); s = Stage(d); s.put(lp(skin(r, 47, 1.3, .5), 800), 0, 1.25, 0, .4); s.put(cable(r, W[3 + v], 3.0, .04, .2), .0, .95, -.2, .5); s.put(plateau(r, 131, 1.8, .7, 1500), .006, .3, .3, .6)
    for i, c in enumerate((1, 1.06, 1.417, 1.5, 2.12)):   # a chord that arrives sour and goes on souring
        f = W[4] * c * (1, .94)[v]; x = wire(r, d - .1, ((0, f), (.25, f), (1, f * r.uniform(.9, 1.05))), 12, .9, .9, .0003, .6, .2, 3); n = len(x); s.put(lp(x, 1300) * curve(n, (0, 0), (.015, 1), (.12, .6), (.33, .85), (1, 0)) ** 1.3, .008, .11, (i - 2) * .45, .5, .5)
    for f, p in ((W[13] * 2.1, .7), (W[13] * 2.17, -.7)): s.put(wire(r, d - .3, f, 3, 1.2, 1.5, .004, .7, .2) * curve(N(d - .3), (0, 0), (.02, .6), (.3, 1), (1, 0)) ** 1.5, .03, .12, p, .8, .4)
    s.put(moan(r, 1.7, r.uniform(80, 100)), .5 + .25 * v, .14, .4, .8, .4)
    return ending(s.out(r, 3.4, 2200, 50, 61, .03).tone((2400, -3, 1)), rel=1.4)
def sting_grab(r, d):
    v = r.integers(3); s = Stage(d); t = 0
    for i in range(3 + v): s.put(skin(r, 58 - 5 * i, .8, 1), t, (.75, .45, .6, .35, .4)[i], (0, -.3, .3, -.2, .2)[i], .22); t += r.uniform(.07, .19)
    s.put(scrape(r, .9 + .2 * v, 60, 820, 105, .8), .0, .75, -.5, .35); s.put(scrape(r, .8, 480, 45, 140), .12 + .06 * v, .6, .6, .35)
    s.put(unit(modes(stickslip(r, 1.1, curve(N(1.1), (0, 130), (.5, 38), (1, 14)), .35, 3000), 190, 'wood', 9, r=r)) * decay(N(1.1), 1.1, .004), .03, .5, .1, .25)   # tendon and strap taking the load
    for x, at, p in shriek(r, 1.9, 190, 820, 7, (.18, -.2, .12)[v], .95, .7): s.put(lp(x, 3600), at, .2, p, .3, .9)
    s.put(pressure(1.5, 41, .8) * decay(N(1.5), 1.3, .006), .0, .32, 0, 0)
    return ending(soft(s.out(r, 1.6, 3400, 60, 0, .01).tone((2900, -4, .8)), 2.0), rel=.8)
def sting_hurt(r, d):
    v = r.integers(3); s = Stage(d); s.put(lp(skin(r, 47, .9, .6), 700), 0, .7, 0, .3); s.put(lp(strike(r, 'bone', 210, .1, 1), 1500), .0, .5, .2, .2)
    for i, c in enumerate((1, 1.06, 1.45, 2.05)):   # everything loses its tuning at once
        f = 155 * c * (1, 1.12, .9)[v]; x = wire(r, d - .1, ((0, f * 1.1), (.05, f), (.4, f * .86), (1, f * .62)), 10, .8, 2.5, .0005, .6, .35, 6); s.put(sweep_lp(x, 2600, 260, .5) * decay(len(x), 2.1, .008), .004 * i, .19, (i - 1.5) * .5, .4, .8)
    for at in ((.62, .9), (.7, 1.02), (.55, .8))[v]: s.put(lp(thud(r, 50, .4, 1.6, .3, .4), 420), at, .5, 0, .2)
    s.put(bp(white(r, N(1.7)), 160, 700, 1) * hump(N(1.7), .12, 1.6), .0, .12, 0, .4)
    s.put(lp(scrape(r, .6, 210, 60, 130), 1800), .02 + .08 * v, .35, -.6, .4)
    return ending(soft(s.out(r, 1.8, 1700, 50, 0, .01).tone((3000, -5, 1), hi=6500), 1.5), rel=.9)
def sting_release(r, d):
    v = r.integers(3); s = Stage(d); n = N(d - .1); base = W[4] * (1, 1.12, .92)[v]
    for i, c in enumerate((1.06, 1.417, 1.6, 2.12, 2.9)):   # the cluster slides until its members agree
        to = (1, 1.5, 1.5, 2, 3)[i]; f0, f1 = base * c, base * to * .89; x = wire(r, d - .1, ((0, f0), (.12, f0), (.7, f1), (1, f1 * .995)), 8, 1.0, 1.2, .0002, .4, .1, 2); s.put(sweep_lp(x, 1500, 170, .6) * curve(n, (0, 0), (.02, 1), (.2, .8), (1, 0)) ** 1.4, 0, .17, (i - 2) * .45, .45, .8)
    s.put(sweep_lp(pink(r, n), 1900, 140, .5) * curve(n, (0, 0), (.03, 1), (.3, .55), (1, 0)) ** 1.5, 0, .22, 0, .3)   # air let out of the walls
    s.put(sine(curve(n, (0, 58), (.5, 40), (1, 34)), n) * curve(n, (0, 0), (.04, 1), (1, 0)) ** 1.6, 0, .4, 0, 0); s.put(lp(plateau(r, 96, 1.6, .4, 500), 380), .3 + .2 * v, .25, .3, .8, .3)
    return ending(s.out(r, 3.0, 1700, 50, 41, .03).tone((2500, -3, 1), hi=7000), .012, 1.6)
STING = dict(range=16, sub=None, hd=True, q=3.0, peak=.66)   # room for the mono sum
add('score.sting_sight', sting_sight, db=-13, dur=3.6, var=3, **STING)
add('score.sting_body', sting_body, db=-17, dur=4.0, var=2, **STING)
add('score.sting_grab', sting_grab, db=-12, dur=2.6, var=3, **STING)
add('score.sting_hurt', sting_hurt, db=-15, dur=2.8, var=3, **STING)
add('score.sting_release', sting_release, db=-22, dur=4.0, var=3, **STING)

# ---- the player's own body ----
def heart(r, d):
    """Lub-dub from inside the chest: valve knock at 100-200 Hz for small speakers, wall movement below it."""
    y = buf(d); gap = r.uniform(.225, .265); k = r.uniform(.94, 1.06)
    for at, f, g, t, v in ((.004, 44, 1, .2, 128), (gap, 53, r.uniform(.55, .72), .13, 168)):
        n = N(t * 1.25); e = decay(n, t, .009); w = sine(f * k * (1 + .55 * np.exp(-T(n) * 34)), n) * e; m = N(.13); vv = v * k * r.uniform(.96, 1.04)
        x = sine(vv * (1 + .3 * np.exp(-T(m) * 60)), m) * decay(m, .085, .006) + .45 * sine(vv * 1.52, m, 1) * decay(m, .06, .005); z = lp(white(r, m), 340) * decay(m, .07, .006); put(y, w, at, g * .8); put(y, x, at + .003, g * 1.0); put(y, z, at + .006, g * 1.1)
    n = N(.2); put(y, lp(bp(white(r, n), 70, 260, 1), 260) * hump(n, .35, 1.5), .05, .25)   # the rush between the valves
    return sat(lp(y, 620), 1.5, .2)
def air(r, sec, a, b, peak=.35, sharp=1.4, wet=.15, open=5200, flow=.35):
    """One stroke of breath close to the ear: turbulence whose mouth changes shape from a to b ((Hz, q, gain) lists), a soft
    low puff of moving air, and the roughness of a moist throat."""
    n = N(sec); x = white(r, n); e = hump(n, peak, sharp + .5) * (.75 + .25 * wander(r, n, 7)); u = np.linspace(0, 1, n) ** 1.2; turb = .55 + .45 * wander(r, n, 38) * (.6 + .4 * wander(r, n, 140)) * 1.5
    y = unit(tract(x, a)) * (1 - u) + unit(tract(x, b)) * u; hissy = bp(x, 2600, 7200, 1) * e ** 2; y = lp(y * e * turb, open) + hissy * .05 + lp(x, 210) * e ** 1.5 * flow
    c = np.zeros(n); k = r.poisson(26 * sec); c[r.integers(0, n, k)] = r.uniform(.3, 1, k) * r.choice([-1, 1], k); return y + tract(c, [(700, 5, 1), (1500, 7, .8), (2900, 8, .4)]) * e * wet * 9
def shape(k, *f): return [(a * k, q, g) for a, q, g in f]
IN0, IN1 = ((480, 4, .5), (1500, 7, 1), (2750, 8, .45)), ((760, 5, .7), (2050, 8, 1), (3500, 9, .5))
EX0, EX1 = ((640, 4.5, 1), (1180, 7, .75), (2500, 8, .3)), ((370, 4, 1), (820, 7, .5), (2250, 9, .14))
def creak(r, sec, f0, f1, k, g=1.0):
    """The throat half closing: separate folds of sound, too low to have a sex."""
    n = N(sec); return tract(stickslip(r, sec, curve(n, (0, f0), (1, f1)), .3, 2200), shape(k, (560, 5, 1), (1180, 7, .6), (2500, 8, .25))) * hump(n, .3, 1.2) * g
def lips(r): return lp(strike(r, 'rubber', r.uniform(700, 1000), .03, .3), 2600)
def breath_tired(r, d):
    k = r.uniform(.93, 1.07); y = buf(d); a = d * r.uniform(.36, .43); p = r.uniform(.02, .09); first = r.random() < .3   # now and then only the way out is heard strongly
    put(y, air(r, a, shape(k, *IN0), shape(k, *IN1), r.uniform(.55, .7), 1.3, .1, 6000, .15), 0, .45 if first else .75); put(y, air(r, d - a - p, shape(k, *EX0), shape(k, *EX1), r.uniform(.14, .24), 1.2, .16, 4600, .5), a + p, 1); put(y, lips(r), .004, .03); return hp(y, 70)
def breath_fear(r, d):
    k = r.uniform(.95, 1.08); y = buf(d); hits = r.integers(2, 4); t = 0.0   # drawn in by jerks, held, let go shaking
    for i in range(hits): m = r.uniform(.15, .22); put(y, air(r, m, shape(k * (1 + .05 * i), *IN0), shape(k * (1 + .05 * i), *IN1), .45, 1.1, .08, 6200, .12), t, .55 + .2 * i); t += m * r.uniform(.72, .9)
    t += r.uniform(.05, .14); m = d - t - .02; n = N(m); shake = 1 - .55 * (.5 + .5 * np.sin(2 * np.pi * np.cumsum(r.uniform(8, 10.5) * (1 + .15 * wander(r, n, 5, -1, 1))) / FS)); put(y, air(r, m, shape(k, *EX0), shape(k, *EX1), .2, 1.3, .12, 4300, .3) * shake, t, .75); return hp(y, 80)
def breath_hurt(r, d):
    k = r.uniform(.92, 1.05); y = buf(d); a = r.uniform(.24, .36); put(y, air(r, a, shape(k, *IN0), shape(k, *IN1), .7, 1.0, .25, 5600, .15), 0, .7); put(y, creak(r, .09, 90, 60, k), a - .05, .18)   # caught at the top
    m = d - a - .07; e = air(r, m, shape(k, *EX0), shape(k * .94, *EX1), .1, 1.0, .35, 4000, .5); put(y, e, a + .06, 1); put(y, unit(creak(r, m * r.uniform(.5, .8), r.uniform(62, 78), r.uniform(28, 38), k)), a + .07, r.uniform(.22, .38)); put(y, air(r, .16, shape(k, *EX0), shape(k, *EX1), .2, 1, .3, 3600, .5), a + .06 + m * r.uniform(.55, .7), .35); return hp(y, 70)
def tinnitus(r, d):
    """The blow, then pressure in the ear: a few unsteady bands that beat against each other and let go one by one."""
    n = N(d); y = buf(d); put(y, lp(thud(r, 58, .5, 1.8, .4, .7), 420), 0, .55); y += lp(pink(r, n), 340) * curve(n, (0, 0), (.02, 1), (.3, .45), (1, 0)) ** 1.4 * .28; b = r.uniform(2750, 3050)
    for f, g, a, z in ((b, 1, .02, .95), (b * 1.0021, .7, .03, .9), (b * 1.437, .42, .05, .7), (b * .618, .3, .02, .55), (b * 1.93, .14, .08, .45)):
        e = np.interp(np.linspace(0, 1, n), (0, a, a + .1, z, 1), (0, 1, .85, 0, 0)) ** 1.7; tn = sine(f * (1 - .006 * np.linspace(0, 1, n) + .0012 * wander(r, n, 6, -1, 1)), n) * (.7 + .3 * wander(r, n, 5)); y += (tn * .7 + reso(white(r, n), f, 90) * 1.6) * e * g * .11
    return y * adsr(n, .001, .5)
SELF = dict(range=16, sub=None, hd=True)
add('self.heart', heart, db=-20, dur=.5, var=4, **SELF)
add('self.breath_tired', breath_tired, db=-28, dur=1.5, var=5, **SELF)
add('self.breath_fear', breath_fear, db=-29, dur=1.25, var=5, **SELF)
add('self.breath_hurt', breath_hurt, db=-26, dur=1.35, var=5, **SELF)
add('self.tinnitus', tinnitus, db=-26, dur=3.6, var=2, **SELF)

# ---- the round ----
def reveal(r, d):
    """The same for both roles: a hatch the size of a house shuts, its rim keeps singing, dust comes down."""
    s = Stage(d); s.put(skin(r, 44, 1.5, .8), 0, 1, 0, .35); s.put(pressure(2.0, 39, .6) * decay(N(2.0), 1.8, .012), .0, .3, 0, 0); s.put(lp(strike(r, 'iron', 97, 2.2, .8, ring=2.6), 1500), .004, .42, -.25, .5); s.put(lp(strike(r, 'steel', 300, .3, .8, ring=.3), 3500), .075, .22, .45, .4)
    for f, p in ((W[10], -.7), (W[10] * 1.417, .7), (W[13] * 1.5, .2)): s.put(wire(r, d - .1, f, 4, 1.2, .8, .008, .7) * curve(N(d - .1), (0, 0), (.1, 1), (1, 0)) ** 1.4, .02, .12, p, .7, .4)
    for p in (-.8, .8): s.put(bp(white(r, N(d - .3)), 2600, 9000, 1) * hump(N(d - .3), .14, 1.8) * (.3 + .7 * wander(r, N(d - .3), 14)), .04, .035, p, .4)
    return ending(soft(s.out(r, 2.4, 2600, 45, 41, .025).tone(), 2.2), rel=1.1)
def results(r, d):
    """The verdict, for winners and losers alike: big contactors close, the hall lights come up, an open chord of hum."""
    s = Stage(d); [s.put(skin(r, 62 - 6 * i, .8, 1), t, g, p, .35) or s.put(lp(strike(r, 'steel', 260 + 60 * i, .4, .8, ring=.3), 3000), t + .012, .3 * g, p, .4) for i, (t, g, p) in enumerate(((0, .75, -.45), (.24, .6, .45), (.52, 1, 0)))]
    for i, (f, p) in enumerate(((HULL * 2, 0), (HULL * 3, -.6), (HULL * 3.008, .6), (HULL * 4, -.3), (HULL * 4.5, .35), (HULL * 6, .1))):
        n = N(d - .1); x = wire(r, d - .1, ((0, f * .97), (.2, f), (1, f)), 14, 1.0, .5, .00005, .45, .05, 2); s.put((lp(x, 420) + lp(x, 2200) * .7 * hump(n, .4, 2)) * curve(n, (0, 0), (.08, .3), (.3, 1), (.5, .8), (1, 0)) ** 1.3, .0, .16 * (1 - .08 * i), p, .4, .8)
    s.put(bp(white(r, N(2.2)), 900, 5000, 1) * hump(N(2.2), .35, 2), .1, .03, 0, .5); s.put(lp(strike(r, 'iron', 129, 2.4, .7, ring=3), 1600), .52, .3, 0, .5)
    return ending(soft(s.out(r, 2.2, 3000, 60, 0, .02).tone((2600, -2, 1)), 2.2), rel=1.2)
def award(r, d):
    """A stamped plate drops into its slot: solenoid, plate, a short dull ring."""
    y = buf(d); put(y, strike(r, 'plastic', r.uniform(300, 360), .06, .8), 0, .6); put(y, thud(r, 120, .12, 1.4, .08, .6), .001, .5); at = r.uniform(.028, .045); put(y, strike(r, 'steel', r.uniform(780, 860), .3, .7, .01, ring=.36), at, .55); put(y, strike(r, 'iron', r.uniform(400, 440), .3, .5, ring=.45), at + .002, .35); put(y, strike(r, 'steel', 1240, .06, .4, ring=.06), at + r.uniform(.045, .07), .2); return lp(y, 6500)
def last_seconds(r, d):
    """A wall clock's relay: the armature drops, the case answers."""
    y = buf(d); put(y, strike(r, 'steel', 720, .12, .6, .003, ring=.09), 0, .45); put(y, strike(r, 'plastic', 390, .06, .7, .005), .001, .7); put(y, thud(r, 150, .11, 1.3, .08, .4), .001, .6); put(y, strike(r, 'sheet', 510, .1, .4, .004, ring=.14), .012, .3); return lp(y, 5000)
def ui_click(r, d):
    """A worn membrane key with a steel dome under it: over, and back."""
    y = buf(d); f = r.uniform(.95, 1.05); put(y, strike(r, 'plastic', 820 * f, .04, .6), 0, .8); put(y, strike(r, 'sheet', 1500 * f, .035, .5, ring=.06), .001, .35); put(y, thud(r, 210, .04, 1.3, .03, .4), 0, .35); put(y, strike(r, 'plastic', 1050 * f, .03, .4), r.uniform(.026, .036), .35); return lp(y, 7000)
def ui_start(r, d):
    """A guarded switch thrown: snap, contactor, and the board's transformers taking load."""
    y = buf(d); put(y, strike(r, 'plastic', 520, .06, .9), 0, .8); put(y, strike(r, 'steel', 640, .16, .7, ring=.14), .002, .4); put(y, strike(r, 'iron', 235, .3, .9, ring=.4), .085, .7); put(y, thud(r, 88, .28, 1.7, .2, .5), .085, .9); m = N(d - .1); f = curve(m, (0, 70), (.35, 100), (1, 100))
    put(y, lp(saw(f, m, .8, 16) + .5 * saw(f * 1.503, m, .9, 12), 1500) * curve(m, (0, 0), (.25, 1), (1, 0)) ** 1.5, .1, .16); put(y, crackle(r, .06, 200, 1200, 5000), .083, .05); return y
CUE = dict(sub=None, hd=True)
add('round.reveal', reveal, db=-14, range=16, dur=3.0, var=1, peak=.66, **CUE)
add('round.results', results, db=-17, range=16, dur=3.6, var=1, peak=.66, **CUE)
add('round.award', award, db=-24, range=16, dur=.42, var=3, **CUE)
add('round.last_seconds', last_seconds, db=-27, range=16, dur=.16, var=1, **CUE)
add('round.ui_click', ui_click, db=-31, range=8, dur=.08, var=3, **CUE)
add('round.ui_start', ui_start, db=-23, range=16, dur=.65, var=1, **CUE)
