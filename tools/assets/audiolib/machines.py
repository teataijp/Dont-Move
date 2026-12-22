"""Jobs, machinery, hazards, ambience. Loops are periodic by construction."""
from dsp import *
from human import R, rec, add, tone, seq, clack, squelch, cloth, footfall, obj, rattle, CLK
P = lambda x, d, at=0.: np.pad(x, (N(at) if at else 0, N(d)))[:N(d)]

# ---------------------------------------------------------------- building blocks
def steam(r, d, a=.03, rel=.3, lo=900, hi=9000): n = N(d); return hiss(r, d, lo, hi, a, rel, .2) + lp(white(r, n), 260) * adsr(n, a, rel) * .5
def servo(r, d, f0, f1, load=.3): n = N(d); f = np.geomspace(f0, f1, n) * (1 + .01 * wander(r, n, 20)); return (saw(f, n, 1.5, 14) + sine(f * 7.1, n) * .12 + bp(white(r, n), 900, 3500, 1) * load) * adsr(n, .05, .08)
def power(r, d, f0, f1, a=.05): n = N(d); f = f0 * (f1 / f0) ** (np.linspace(0, 1, n) ** .6); return drive(sweep_lp(saw(f, n, 1, 40), 250 if f1 > f0 else 2600, 2600 if f1 > f0 else 200) * adsr(n, a, d * .35), 1.3)
def clunk(r, f=180, sec=.3, ring=.6, m=1.): return strike(r, 'iron', f, sec, 1, ring=ring) + P(thud(r, f * .45, min(sec, .25), 1.7, .14), sec) * m
def liquid(r, d, lo=350, hi=1600, dens=60): return scatter(r, lambda: bubble(r, r.uniform(lo, hi), r.uniform(.015, .06)), d, int(dens * d)) + bp(white(r, N(d)), 500, 3500, 1) * .22 * wander(r, N(d), 16)
def ping(f, d, ring=1., r=None): n = N(d); return sum(a * sine(f * k, n) * decay(n, d * ring / k ** .7) for k, a in ((1, 1), (2.01, .35), (2.99, .16), (4.2, .07)))
def chord(d, fs, gap=.09, tail=1.): 
    y = buf(d)
    for i, f in enumerate(fs): put(y, ping(f, d - i * gap, tail), i * gap, 1 - .08 * i)
    return y
def shimmer(r, d): return scatter(r, lambda: ping(r.uniform(3200, 7600), .12), d, int(26 * d), 1.2) * .12

J = lambda name, fn, **o: add('task.' + name, fn, **dict(dict(db=-24, range=18), **o))
J('pour', lambda r, d: liquid(r, d, 500, 1900, 90) * hump(N(d), .4, 1) + ping(1700, d, .3) * .04, sub='Liquid pours')
J('flush', lambda r, d: (liquid(r, d, 180, 800, 90) + lp(white(r, N(d)), 700) * .5) * hump(N(d), .25, 1), sub='Something drains')
J('bottle', lambda r, d: P(liquid(r, d * .55, 500, 1700), d) * .7 + P(strike(r, 'glass', 1500, .2, .5), d, d * .5) * .5 + P(lp(thud(r, 420, .08, 1.5, .04), 2500), d, d * .8), sub='A flask fills')
J('scan', lambda r, d: (sine(np.geomspace(190, 760, N(d)), N(d)) + .4 * sine(np.geomspace(285, 1140, N(d)), N(d))) * adsr(N(d), .2, .3) * (.8 + .2 * sine(9, N(d))) + bp(white(r, N(d)), 2500, 6000, 1) * hump(N(d), .7) * .08, sub='An analyzer hums')
J('chime', lambda r, d: chord(d, (880, 1318), .13), db=-22, sub='A machine chimes')
J('tube', lambda r, d: P(whoosh(r, d * .8, 220, 2400, .5, .3), d) * 1.2 + P(clunk(r, 260, .25), d, d * .76), db=-21, sub='A tube whooshes')
J('buzzer', lambda r, d: drive(saw(138, N(d), .6, 30) + saw(146, N(d), .6, 30), 1.5) * ((T(N(d)) % (d / 2)) < d * .38) * adsr(N(d), .004, .02), db=-19, range=24, sub='A buzzer sounds')
J('complete', lambda r, d: chord(d, (523.3, 659.3, 784, 1046.5), .11, 1.1) + P(shimmer(r, d * .7), d, .3) * .6, db=-20, range=28, sub='Objective complete')
J('grab', lambda r, d: cloth(r, d, 3500, 1) * .3 + P(strike(r, 'plastic', 640, .1, .6), d, .03) + P(strike(r, 'steel', 2100, .1, .3, ring=.2), d, .05) * .3, db=-29, range=12)
J('socket', lambda r, d: P(bp(white(r, N(d * .5)), 400, 2400, 1) * hump(N(d * .5), .7, 1) * .5, d) + P(clunk(r, 210, .3), d, d * .42) + P(clack(r, 900), d, d * .62) * .6, db=-20, sub='A cartridge locks')
J('grip', lambda r, d: cloth(r, d, 2200, 1) * .5 + P(lp(strike(r, 'iron', 320, .15, .3, ring=.3), 1500), d, .03) * .7, db=-31, range=12)
J('valve', lambda r, d: sum(P(clack(r, 700 * r.uniform(.95, 1.05)), d, i * d / 5) for i in range(4)) * .7 + bp(white(r, N(d)), 700, 2400, 1) * hump(N(d)) * .1, db=-24, sub='A valve turns')
J('hum_up', lambda r, d: power(r, d, 62, 93), db=-23, sub='The reactor hums up'); J('hum_down', lambda r, d: power(r, d, 93, 50), db=-24, sub='The reactor winds down')
J('unplug', lambda r, d: P(clack(r, 800), d) + P(whoosh(r, .2, 500, 2500, .4), d, .05) * .6 + P(strike(r, 'steel', 640, .2, .4, ring=.3), d, .12) * .3, db=-24, sub='A cable unplugs')
J('plug', lambda r, d: P(strike(r, 'plastic', 480, .1), d) + P(clunk(r, 340, .2, .4), d, .07), db=-22, sub='A cable plugs in')
J('spark', lambda r, d: (arc(r, d) + white(r, N(d)) * decay(N(d), .03) * 3) * np.exp(-T(N(d)) * 4.5), db=-17, range=26, sub='Sparks')
J('breaker', lambda r, d: P(clunk(r, 130, .4, .8), d) * 1.3 + P(power(r, d - .12, 48, 100, .1), d, .1) * .5 + P(arc(r, .12), d, .02) * .3, db=-17, range=28, sub='Power surges on')
J('sizzle', lambda r, d: (bp(white(r, N(d)), 3000, 11000, 1) * (.4 + .6 * wander(r, N(d), 30)) + crackle(r, d, 160)) * adsr(N(d), .02, .4) + P(lp(thud(r, 130, .1), 900), d) * .7, db=-24, sub='Food sizzles')
J('ding', lambda r, d: ping(2093, d, .8), db=-23, sub='A timer dings'); J('burn', lambda r, d: hiss(r, d, 1200, 9000, .02, .5, .6) + crackle(r, d, 120) * .5, db=-23, sub='Something burns')
J('plate', lambda r, d: bp(white(r, N(d)), 500, 3000, 1) * hump(N(d), .4, 1) * .5 + P(strike(r, 'ceramic', 1300, .15, .4), d, d * .6) * .5, db=-28)
J('stack', lambda r, d: lp(thud(r, 170, d, 1.2, .06, 1.5), 1300), db=-31, range=10)
J('bell', lambda r, d: strike(r, 'steel', 1960, d, .8, ring=1.8), db=-20, range=26, sub='A service bell rings')
J('bin', lambda r, d: whoosh(r, d, 180, 900, .35) * .7 + P(strike(r, 'sheet', 300, .3, .8), d, d * .35) + P(strike(r, 'plastic', 380, .12), d, d * .7) * .6, db=-22, sub='Something falls down a chute')
J('crate', lambda r, d: obj('wood', 150, .3, 1.5, .8, 88, .1, 2)(r, d), db=-22, sub='A crate thuds')
J('crate_lock', lambda r, d: P(clunk(r, 240, .25), d) + P(clunk(r, 260, .25), d, .09) + P(tone(1240, .14, .004, .05), d, d * .62) * .6, db=-20, sub='A crate locks')
J('glass', lambda r, d: strike(r, 'glass', 2250, d, .4, ring=.6), db=-28, range=12, sub='Glass clinks')
def spin(r, d):
    n = N(d); e = hump(n, .4, 1.3); f = 40 + 380 * e; ph = 2 * np.pi * np.cumsum(f) / FS
    return (np.sin(ph) + .5 * np.sin(2 * ph) + .3 * np.sin(5.02 * ph)) * (.1 + .9 * e) + bp(white(r, n), 700, 4500, 1) * e ** 1.5 * .8 + lp(white(r, n), 200) * e * .6
J('centrifuge', spin, db=-22, range=22, sub='A centrifuge spins'); J('slide', lambda r, d: P(strike(r, 'glass', 2600, .1, .3, ring=.3), d) + P(clack(r, 1700, .5), d, .06), db=-30, range=10)
J('knob', CLK(900), db=-29, range=10); J('leaves', lambda r, d: P(scatter(r, lambda: bp(white(r, N(.04)), 2200, 9000, 1) * hump(N(.04), .3, 1), d * .8, 22), d) + P(clack(r, 2300), d, d * .72) * .9, db=-28, range=12, sub='Leaves rustle')
J('ripe', lambda r, d: chord(d, (659, 988, 1319), .1, .7) * hump(N(d), .3, .6) + shimmer(r, d), db=-25, sub='A plant blooms')
J('dial', lambda r, d: P(strike(r, 'plastic', 1200, .05, .5), d) + bp(sine(900 + 700 * wander(r, N(d), 20), N(d)) + white(r, N(d)) * .5, 500, 2600, 1) * hump(N(d), .4, 1) * .25, db=-29, range=10)
J('key', lambda r, d: tone(1046, d, .003, .03, .2) + P(strike(r, 'rubber', 700, .04), d) * .4, db=-28, range=12); J('belt', lambda r, d: cloth(r, d, 2500, 1) * .4 + obj('plastic', 420, .15, 1.2, .3, 110, .1, 2)(r, d), db=-27, range=14)
J('lever', lambda r, d: P(bp(white(r, N(.3)), 300, 2000, 1) * wander(r, N(.3), 40) ** 2, d) + P(clunk(r, 150, .4, .9), d, .27) * 1.3 + P(servo(r, d - .4, 60, 110), d, .4) * .35, db=-18, range=26, sub='A lever clunks')
def crush(r, d): 
    n = N(d); y = P(servo(r, d, 48, 40, .7), d) * .5; put(y, scatter(r, lambda: strike(r, 'sheet', r.uniform(140, 900), .2, 1), d * .55, 34, .9) * .7 + lp(white(r, N(d * .55)), 500) * .8 * hump(N(d * .55)), d * .2); put(y, clunk(r, 85, .5, 1, 1.4), d * .18, 1.4); put(y, steam(r, d * .22), d * .76, .3); return y
J('crush', crush, db=-13, range=36, sub='The crusher cycles'); J('ring', lambda r, d: P(strike(r, 'glass', 1500, .12, .5, ring=.4), d), db=-28, range=12)
J('tick_in', lambda r, d: ping(1568, d) + P(clack(r, 1500, .4), d), db=-23, sub='A ring aligns'); J('cell', lambda r, d: P(bp(white(r, N(.2)), 600, 2600, 1) * hump(N(.2), .7, 1) * .4, d) + P(clunk(r, 300, .2, .5), d, .19), db=-22, sub='A cell docks')
J('charged', lambda r, d: seq(d, [(0, 740, .12, .8), (.2, 988, .12, .9), (.4, 1319, .24, 1)], a=.004, rel=.05), db=-23, sub='Charging complete'); J('vent', lambda r, d: steam(r, d, .02, .6), db=-17, range=26, sub='Steam vents')
J('power_on', lambda r, d: power(r, d, 40, 82, .03) + P(thud(r, 48, .35, 2, .3), d) * .8, db=-18, range=24, sub='Power comes on'); J('contact', lambda r, d: tone(660, d, .05, .2, .08) + P(tone(990, d * .6, .04, .15, .05), d, d * .3) * .6, db=-27, range=12)
J('metal', lambda r, d: strike(r, 'steel', r.uniform(1500, 2200), d, .5, ring=.35), db=-28, range=12, sub='Metal clinks'); J('assemble', lambda r, d: P(clack(r, 1300), d) + P(strike(r, 'steel', 1700, .2, .5, ring=.3), d, .07) * .6, db=-25, sub='A part clicks in')
def ratchet(r, d): n = N(d); y = servo(r, d, 180, 240, .5) * .5; [put(y, clack(r, 1200), t, .5) for t in np.arange(.1, d - .12, .035)]; put(y, clunk(r, 500, .15, .3), d - .14, .9); return y
J('ratchet', ratchet, db=-21, range=20, sub='A driver whirrs'); J('scrub', lambda r, d: bp(white(r, N(d)), 700, 4200, 1) * hump(N(d), .45, 1) * (.5 + .5 * wander(r, N(d), 35)) + squelch(r, d) * .25, db=-29, range=12, sub='Scrubbing')
J('sparkle', lambda r, d: P(tract(saw(np.geomspace(1500, 2600, N(.16)), N(.16), 1.2, 6), [(2400, 5, 1)]) * hump(N(.16), .5, 1), d) * .5 + P(ping(2637, d * .7), d, .14) * .7 + shimmer(r, d) * .5, db=-25)
J('filter_out', lambda r, d: squelch(r, d, 200, 900) + P(bubble(r, 180, .12), d, d * .35) + P(liquid(r, d * .5, 600, 1800, 40), d, d * .45) * .4, db=-26); J('filter_in', lambda r, d: P(clunk(r, 260, .25, .5), d, .05) + P(liquid(r, d * .7, 300, 1300, 90) * adsr(N(d * .7), .1, .3), d, d * .28) * .8, db=-23, sub='Water flows')
J('feed', lambda r, d: scatter(r, lambda: bubble(r, r.uniform(1200, 3000), .02), d, 16, 1.4), db=-31, range=10); J('pad_on', lambda r, d: power(r, d, 70, 140, .05) * .8 + P(tone(560, d * .5, .1, .2), d, d * .4) * .2, db=-22, sub='A pad powers up')
J('pad_off', lambda r, d: power(r, d, 140, 55, .01), db=-24, sub='A pad powers down'); J('pad_key', lambda r, d: tone(784, d, .003, .08, .15), db=-25, range=16); J('sequence', lambda r, d: seq(d, [(i * d / 9, 440 * 2 ** (i / 6), .08, .6 + .05 * i) for i in range(8)], a=.004, rel=.04), db=-25, sub='A sequence appears')

# ---------------------------------------------------------------- continuous machinery, as seamless loops
L = {}
def loop(names, db, rng, sub=None, dur=5.0):
    def deco(fn):
        for nm in names.split(): L[nm] = fn; add(nm, fn, db=db, range=rng, dur=dur, var=1, sub=sub, loop=True)
        return fn
    return deco
def drone(r, n, f, tilt=1.1, k=24, wob=.12): y = sum(looptone(n, f * i, r.uniform(0, 6)) / i ** tilt for i in range(1, k)); return y * (1 - wob + wob * loopmod(r, n, .6)) / 1.6
@loop('station.reactor_loop station.reactor_hum machine.reactor', -24, 30, 'The reactor hums', 8)
def _(r, d): n = N(d); return drone(r, n, 50, 1.2, 14, .2) + drone(r, n, 75.25, 1.4, 8, .4) * .5 + loopnoise(r, n, pinkband(30, 240)) * .5 + looptone(n, 1200) * loopmod(r, n, .4) * .015
@loop('station.turbine_loop station.turbine machine.turbine', -20, 30, 'A turbine whines', 6)
def _(r, d): n = N(d); return drone(r, n, 118, 1.1, 10, .1) * .5 + (looptone(n, 1410) + .5 * looptone(n, 2115)) * .08 * (.8 + .2 * loopmod(r, n, 1)) + loopnoise(r, n, pinkband(300, 5000)) * .7
@loop('station.fan_loop station.fan machine.fan', -21, 26, 'A fan roars', 5)
def _(r, d): n = N(d); b = 1 + .35 * looptone(n, 23); return loopnoise(r, n, pinkband(60, 3200)) * b + drone(r, n, 69, 1.5, 6) * .4
@loop('station.conveyor_loop station.conveyor machine.conveyor', -25, 20, 'A conveyor runs', 5)
def _(r, d):
    n = N(d); y = drone(r, n, 47, 1.3, 16) * .4 + loopnoise(r, n, pinkband(200, 2600)) * .3
    for i in range(int(d * 5)): wrap(y, strike(r, 'iron', r.uniform(260, 300), .15, .5, ring=.3), i / 5, .5); wrap(y, clack(r, 1300, .3), i / 5 + .06, .25)
    return y
@loop('station.crusher_loop station.crusher_idle machine.crusher', -20, 28, 'The crusher grinds', 6)
def _(r, d):
    n = N(d); y = drone(r, n, 38, 1, 26, .3) + loopnoise(r, n, pinkband(60, 900)) * (.4 + .6 * loopmod(r, n, 3))
    for _ in range(int(9 * d)): wrap(y, strike(r, 'sheet', r.uniform(130, 700), .16, .7), r.uniform(0, d), r.uniform(.1, .5))
    return y
@loop('station.steam_loop station.steam_jet machine.steam', -22, 20, 'Steam roars', 4)
def _(r, d): n = N(d); return loopnoise(r, n, band(1100, 8000, 1)) * (.7 + .3 * loopmod(r, n, 6)) + loopnoise(r, n, pinkband(60, 300)) * .4
@loop('station.water_loop machine.water', -26, 18, 'Water runs', 6)
def _(r, d):
    n = N(d); y = loopnoise(r, n, band(600, 4500, 1)) * .25 * (.6 + .4 * loopmod(r, n, 4))
    for _ in range(int(55 * d)): wrap(y, bubble(r, r.uniform(400, 1900), r.uniform(.015, .06)), r.uniform(0, d), r.uniform(.1, .6))
    return y
@loop('station.electric_loop station.arc_loop machine.electric', -25, 16, 'Electricity buzzes', 4)
def _(r, d):
    n = N(d); y = drone(r, n, 100, .8, 30) * .35 + loopnoise(r, n, band(2000, 9000, 1)) * (looptone(n, 100) > .3) * .3 * loopmod(r, n, 5)
    for _ in range(int(14 * d)): wrap(y, crackle(r, .03, 300), r.uniform(0, d), .4)
    return y
@loop('station.crane_loop machine.crane', -24, 24, 'A crane moves', 5)
def _(r, d): n = N(d); return drone(r, n, 82, .9, 24, .15) + looptone(n, 574) * .06 + loopnoise(r, n, pinkband(300, 2500)) * .25
@loop('station.fire_loop station.incinerator_loop machine.incinerator', -20, 26, 'The incinerator roars', 6)
def _(r, d):
    n = N(d); y = loopnoise(r, n, pinkband(35, 700)) * (.6 + .4 * loopmod(r, n, 7))
    for _ in range(int(30 * d)): wrap(y, bp(white(r, N(.012)), 1200, 7000, 1) * decay(N(.012), .01), r.uniform(0, d), r.uniform(.2, 1.4))
    return y
@loop('station.stove_loop machine.stove', -30, 10, None, 4)
def _(r, d): n = N(d); return loopnoise(r, n, band(500, 5000, 1)) * (.8 + .2 * loopmod(r, n, 8))
@loop('machine.hum', -30, 14, None, 4)
def _(r, d): n = N(d); return drone(r, n, 60, 1.2, 12) + loopnoise(r, n, pinkband(100, 1500)) * .2

add('station.steam_burst', lambda r, d: steam(r, d, .015, d * .5), db=-17, range=26, dur=1.2, var=3, sub='Steam bursts')
add('station.crusher_slam', lambda r, d: drive(clunk(r, 70, d, 1.4, 1.6), 1.6) + scatter(r, lambda: strike(r, 'sheet', r.uniform(200, 900), .2, 1), d, 10, 2) * .3, db=-11, range=40, dur=.9, var=3, sub='The crusher slams')
add('station.alarm', lambda r, d: seq(d, [(0, 620, d * .45, 1), (d * .5, 470, d * .45, 1)], a=.01, rel=.03, h=.3), db=-20, range=26, dur=.9, var=1, sub='A warning tone')
add('vent.open station.vent_open', lambda r, d: P(strike(r, 'sheet', 380, .3, .8), d) + P(bp(white(r, N(.25)), 500, 3500, 1) * wander(r, N(.25), 50) ** 2, d, .06) * .7 + P(strike(r, 'sheet', 300, .3, 1), d, .34) * .8, db=-19, range=28, dur=.7, var=3, sub='A vent grate opens')
add('vent.close station.vent_close', lambda r, d: P(strike(r, 'sheet', 310, .5, 1), d) + P(clack(r, 900), d, .05) * .6, db=-20, range=28, dur=.5, var=3, sub='A vent grate shuts')
add('vent.step vent.crawl vent.move', lambda r, d: lp(strike(r, 'sheet', r.uniform(95, 130), d, .7, ring=1.1), 1500) + P(thud(r, 70, .2, 1.3), d) * .5, db=-23, range=22, dur=.4, var=5, sub='Something moves in the vents')

# ---------------------------------------------------------------- room beds
def bed(name, db=-31, dur=9.0):
    def deco(fn): add('ambient.' + name, fn, db=db, range=48, dur=dur, var=1, sub=None, loop=True, stream=True); return fn
    return deco
air = lambda r, n, lo=60, hi=900, w=.25: loopnoise(r, n, pinkband(lo, hi)) * (1 - w + w * loopmod(r, n, .4))
def events(r, y, d, per, grain, lo=.1, hi=.5):
    for _ in range(max(1, int(per * d))): wrap(y, grain(), r.uniform(0, d), r.uniform(lo, hi))
    return y
@bed('deck', -34, 11)
def _(r, d): n = N(d); return air(r, n, 30, 420) + drone(r, n, 54, 1.5, 8, .3) * .3
@bed('shuttle', -31, 11)
def _(r, d): n = N(d); return air(r, n, 40, 700) + drone(r, n, 73, 1.3, 14, .2) * .5 + looptone(n, 438) * .02
@bed('atrium', -33, 11)
def _(r, d): n = N(d); y = air(r, n, 90, 1500, .4); return events(r, y, d, 14, lambda: bubble(r, r.uniform(600, 1500), .04), .02, .12)   # a distant fountain
@bed('command')
def _(r, d): n = N(d); y = air(r, n, 120, 2200) * .7 + drone(r, n, 120, 1.6, 8) * .25; return events(r, y, d, 1.2, lambda: tone(r.choice([1320, 1760, 990]), .07, .004, .03, .02), .02, .05)
@bed('communications')
def _(r, d): n = N(d); y = air(r, n, 150, 3000) * .6; m = loopmod(r, n, 3); y += loopnoise(r, n, band(700, 2400, 2)) * m ** 3 * .35; return y + looptone(n, 640) * loopmod(r, n, 5) ** 4 * .05
@bed('laboratory')
def _(r, d): n = N(d); y = air(r, n, 200, 3500) * .5 + drone(r, n, 60, 1.2, 14) * .3; return events(r, y, d, 7, lambda: bubble(r, r.uniform(500, 1300), .05), .08, .3)
@bed('medical')
def _(r, d): n = N(d); y = air(r, n, 200, 2600) * .7; [wrap(y, tone(880, .09, .006, .04, .02), i * d / 6, .1) for i in range(6)]; return y
@bed('engineering', -28)
def _(r, d): n = N(d); y = air(r, n, 40, 1600) + drone(r, n, 60, .9, 26, .15) * .7; [wrap(y, lp(clunk(r, 140, .3), 900), i * d / 12, .2) for i in range(12)]; return y
@bed('reactor', -27, 10)
def _(r, d): n = N(d); return drone(r, n, 40, 1.1, 18, .35) + drone(r, n, 60.3, 1.3, 10, .5) * .6 + air(r, n, 30, 500) * .6 + looptone(n, 905) * loopmod(r, n, .5) * .02
@bed('life_support', -28)
def _(r, d): n = N(d); m = .55 + .45 * looptone(n, 3 / d); return air(r, n, 80, 2400) * m + drone(r, n, 90, 1.3, 10) * .3
@bed('waste', -28)
def _(r, d): n = N(d); y = air(r, n, 40, 900) + drone(r, n, 44, .9, 24, .3) * .6; events(r, y, d, 2, lambda: lp(strike(r, 'sheet', r.uniform(120, 420), .3, .5), 1500), .05, .2); return events(r, y, d, 5, lambda: bubble(r, r.uniform(180, 500), .08), .05, .25)
@bed('cargo', -30, 10)
def _(r, d): n = N(d); y = air(r, n, 30, 600) + drone(r, n, 48, 1.2, 14, .3) * .4; return events(r, y, d, .5, lambda: lp(clunk(r, r.uniform(80, 130), .6, 1.2), 700), .05, .14)
@bed('cafeteria', -31)
def _(r, d): n = N(d); y = air(r, n, 120, 1800) * .7 + drone(r, n, 100, 1.3, 10) * .3; return events(r, y, d, 5, lambda: crackle(r, .05, 200), .02, .08)
@bed('hydroponics', -31)
def _(r, d): n = N(d); y = air(r, n, 200, 3800) * .45; return events(r, y, d, 22, lambda: bubble(r, r.uniform(700, 2600), r.uniform(.02, .05)), .05, .35)
@bed('lounge', -32, 10)
def _(r, d): n = N(d); y = air(r, n, 60, 900) * .8 + drone(r, n, 70, 1.6, 6) * .2; return events(r, y, d, 9, lambda: bubble(r, r.uniform(250, 800), r.uniform(.04, .09)), .05, .25)   # the aquarium

# exact cues of the station module. Continuous machines are retriggered every three seconds, so these overlap by 0.4 s and
# are built from the loops; the rest last one operating burst.
def seg(loopname, hits=None):
    def fn(r, d):
        y = L[loopname](r, d + .5)[:N(d)] * adsr(N(d), .4, .42)
        return y
    return fn
def S(name, fn, **o): add('station.' + name, fn, **o)
S('fan', seg('machine.fan'), db=-21, range=24, dur=3.42, var=3, sub='A fan roars')
S('turbine', seg('machine.turbine'), min=3.42, db=-20, range=30, dur=3.42, var=3, sub='A turbine whines')
S('vanes', lambda r, d: seg('machine.crane')(r, d) + seg('machine.fan')(r, d) * (.35 + .25 * sine(1.2, N(d))), min=3.42, db=-23, range=22, dur=3.42, var=3, sub='Heavy vanes turn')
S('sizzle', lambda r, d: seg('machine.stove')(r, d) + crackle(r, d, 60) * adsr(N(d), .3, .4) * .8, db=-29, range=16, dur=3.42, var=3, sub='A hot surface sizzles')
S('steam', lambda r, d: steam(r, d, .02, d * .35), db=-16, range=28, dur=2.2, var=3, sub='Steam blasts')
S('water_jet', lambda r, d: hiss(r, d, 500, 6500, .04, d * .3, .3) + liquid(r, d) * .5 + lp(white(r, N(d)), 220) * adsr(N(d), .05, d * .3) * .6, db=-18, range=26, dur=2.2, var=3, sub='Water jets')
S('arc', lambda r, d: arc(r, d) * adsr(N(d), .003, .2) + P(white(r, N(.05)) * decay(N(.05), .03), d) * 2, db=-16, range=28, dur=1.4, var=3, sub='Electricity arcs')
def press(r, d):
    y = buf(d); put(y, drive(clunk(r, 72, .9, 1.4, 1.6), 1.6), 0, 1.5); put(y, scatter(r, lambda: strike(r, 'sheet', r.uniform(150, 900), .22, 1), .5, 22, 1.8), .01, .6); put(y, lp(white(r, N(.5)), 420) * decay(N(.5), .4), 0, 1.4)
    put(y, unit(servo(r, d * .62, 62, 48, .6)), d * .34, .28); put(y, unit(steam(r, d * .3)), d * .3, .2); return y
S('crusher', press, db=-11, range=40, dur=2.4, var=3, sub='The crusher slams')
S('incinerator', lambda r, d: L['machine.incinerator'](r, d + .5)[:N(d)] * adsr(N(d), .12, d * .3) + P(thud(r, 46, .5, 2.4, .35), d) * .8, db=-14, range=34, dur=3.0, var=2, sub='The incinerator ignites')
S('klaxon', lambda r, d: seq(d, [(i * d / 2, f, d * .22, 1) for i in range(2) for f in (392, 494)], a=.02, rel=.06, h=.45), db=-19, range=30, dur=1.2, var=1, sub='A warning klaxon')
S('valve_hiss', lambda r, d: hiss(r, d, 2500, 9000, .01, d * .6, .2) + P(clack(r, 780), d) * .6, db=-24, range=20, dur=.8, var=3, sub='A valve hisses')
S('crane_move', lambda r, d: seg('machine.crane')(r, d) + P(clunk(r, 120, .5, .9), d) * .8 + P(clunk(r, 140, .4, .8), d, d - .42) * .6, db=-19, range=34, dur=3.0, var=2, sub='A crane moves')
