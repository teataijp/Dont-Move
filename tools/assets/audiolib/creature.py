"""The Clapper: dry bone, wet air, too many joints. No vocal cords, so nothing here has a clean pitch."""
from dsp import *
from human import R, rec, add, cloth
P = lambda x, d, at=0.: np.pad(x, (N(at) if at else 0, N(d)))[:N(d)]
def bone(r, f=None, s=.09, g=1.): f = f or r.uniform(700, 1500); return (strike(r, 'bone', f, s, 1) + P(strike(r, 'wood', f * .42, s), s) * .6) * g
def joints(r, d, n, lo=600, hi=1900, bias=1.): return scatter(r, lambda: bone(r, r.uniform(lo, hi), .05), d, n, bias, .2)
def wet(r, d): n = N(d); return tract(white(r, n) * wander(r, n, 60) ** 3, [(420, 3, 1), (1150, 5, .7), (2400, 6, .4)])
THROAT = [(260, 4, 1), (610, 5, .8), (1320, 7, .55), (2900, 6, .3)]
def air(r, d, peak=.4, flutter=26, dark=4200): n = N(d); return lp(tract(white(r, n), THROAT), dark) * hump(n, peak, 1.4) * (.35 + .65 * wander(r, n, flutter) ** 1.5)
def growl(r, d, f0, f1, rough=.35): n = N(d); f = np.geomspace(f0, f1, n) * (1 + rough * wander(r, n, 32, -1, 1)); return sweep_lp(tract(drive(saw(f, n, .8, 40) * (.4 + .6 * wander(r, n, 40)) + white(r, n) * .4, 1.8), THROAT), 6000, 900, .8) * hump(n, r.uniform(.15, .35), .7)
def claw(r, g=1.): return strike(r, 'steel', r.uniform(2600, 3600), .05, .6, ring=.08) * .4 * g + bone(r, r.uniform(1300, 2100), .05) * .6 * g
def scrape(r, d, lo=1200, hi=6500, chatter=70): n = N(d); m = wander(r, n, chatter) ** 2; return bp(white(r, n), lo, hi, 1) * m + sum(reso(white(r, n) * m, f * r.uniform(.95, 1.05), 40) for f in (1850, 2730, 4100)) * .7

C = lambda names, fn, **o: [add(p + '.' + k, fn, **dict(dict(db=-22, range=26), **o)) for k in names.split() for p in ('alien', 'creature')]
C('breath airflow idle', lambda r, d: air(r, d, .35) + air(r, d, .7, 40) * .5 + joints(r, d, 4) * .12, db=-29, range=16, dur=1.8, var=5, sub='Something breathes')
C('step foot', lambda r, d: P(thud(r, 58, .28, 1.7, .18, .6), d) + P(claw(r), d) * .5 + P(claw(r), d, .035) * .35 + joints(r, d, 2) * .2, db=-20, range=26, dur=.4, var=5, sub='Heavy steps')
C('crawl claws claw_step', lambda r, d: P(claw(r), d) + P(claw(r), d, r.uniform(.03, .06)) * .7 + P(thud(r, 90, .12, 1.3, .06), d) * .35, db=-26, range=20, dur=.25, var=6, sub='Claws click')
C('joint joints creak', lambda r, d: joints(r, d, 6, 500, 1500), db=-29, range=14, dur=.5, var=5, sub='Joints crack')
C('skull clap clack', lambda r, d: P(bone(r, 620, .12, 1.3), d) + P(bone(r, 700, .1), d, r.uniform(.07, .1)) * .7, db=-21, range=24, dur=.3, var=4, sub='A skull clacks')
C('tail_scrape scrape', lambda r, d: scrape(r, d) * adsr(N(d), .04, .12), db=-26, range=20, dur=.8, var=5, sub='A tail scrapes')
C('tail_rattle rattle', lambda r, d: sum(P(bone(r, r.uniform(1500, 2700), .03), d, t) * hump(N(d), .4, 1)[min(N(t), N(d) - 1)] for t in np.cumsum(r.uniform(.022, .04, int(d / .034)))), db=-23, range=26, dur=.9, var=4, sub='A tail rattles')
C('tail_drag', lambda r, d: lp(scrape(r, d, 300, 2600, 30), 3000) * hump(N(d), .4, 1), db=-30, range=14, dur=.6, var=4, sub='A tail drags')
C('listen', lambda r, d: air(r, d, .7, 9, 3000) * .6 + joints(r, d, 9, 900, 2600, .8) * .5 + sine(np.geomspace(90, 52, N(d)), N(d)) * hump(N(d), .5, 1) * .4, db=-24, range=20, dur=1.4, var=2, sub='It listens')
C('lunge', lambda r, d: growl(r, d, 120, 60) + whoosh(r, d, 200, 1900, .4, .2) * .9 + P(claw(r), d, .03), db=-15, range=34, dur=.8, var=4, sub='It lunges')
C('lunge_charge coil charge windup', lambda r, d: joints(r, d, 14, 500, 1600, .7) * .6 + growl(r, d, 48, 78, .2) * .5, db=-22, range=24, dur=.7, var=3, sub='It coils')
C('swing claw claw_swing slash attack', lambda r, d: whoosh(r, d, 500, 4200, .45) + whoosh(r, d, 900, 6000, .6) * .4 + joints(r, d, 3) * .2, db=-23, range=22, dur=.35, var=5, sub='Claws slash')
C('claw_hit hit slash_hit', lambda r, d: P(thud(r, 95, .22, 2, .12, 1), d) + bp(white(r, N(d)), 1500, 7500, 1) * decay(N(d), .1, .006) * .9 + cloth(r, d) * .2, db=-17, range=28, dur=.4, var=4, sub='Claws strike')
C('claw_wall scratch', lambda r, d: scrape(r, d, 1800, 8000, 90) * hump(N(d), .25, 1), db=-20, range=26, dur=.45, var=4, sub='Claws scratch metal')
C('stab tail_stab', lambda r, d: whoosh(r, d, 700, 5000, .35) + P(bone(r, 900, .15, 1.2), d, d * .45) + P(strike(r, 'steel', 1900, .15, .8, ring=.15), d, d * .45) * .5, db=-17, range=28, dur=.45, var=4, sub='A tail stabs')
C('sweep tail_sweep tail_swing', lambda r, d: whoosh(r, d, 130, 1500, .5, .35) + joints(r, d, 10, 1300, 2600) * .3, db=-18, range=28, dur=.65, var=4, sub='A tail sweeps')
C('grab', lambda r, d: P(whoosh(r, .3, 300, 2000, .6), d) * .7 + P(thud(r, 85, .2, 1.8, .12, 1), d, .2) + P(cloth(r, d - .22, 3000), d, .22) * .3 + P(growl(r, d - .15, 90, 55), d, .15) * .5, db=-16, range=30, dur=.8, var=3, sub='It grabs someone')
C('grab_miss miss', lambda r, d: whoosh(r, d, 250, 1800, .45) + air(r, d, .7) * .4, db=-22, range=22, dur=.6, var=3, sub='It misses')
C('tail_drop drop_tail', lambda r, d: P(thud(r, 75, .25, 1.6, .14, .8), d) + joints(r, d, 9, 1200, 2400, 1.8) * .7 + P(scrape(r, d * .5), d, d * .3) * .3, db=-20, range=26, dur=.7, var=3, sub='A tail drops')
C('hold hold_breath', lambda r, d: growl(r, d, 46, 42, .25) * .7 + air(r, d, .5, 20) * .6, db=-25, range=18, dur=1.4, var=3, sub='It holds on')
C('struggle', lambda r, d: cloth(r, d, 3600, 4) + joints(r, d, 4) * .2 + P(footfall_soft(r), d, .1) * .4, db=-25, range=20, dur=.5, var=5, sub='Someone struggles')
C('release escape', lambda r, d: P(cloth(r, .3, 4200), d) * .5 + growl(r, d, 105, 70) * .6 + joints(r, d, 5, bias=2) * .4, db=-18, range=26, dur=.7, var=3, sub='Someone breaks free')
C('throw', lambda r, d: whoosh(r, d, 150, 1500, .4, .35) + growl(r, d, 100, 62) * .5, db=-17, range=30, dur=.7, var=3, sub='It hurls someone')
C('hurt pain', lambda r, d: growl(r, d, 260, 95, .5) + air(r, d, .15, 40, 7000) * .8 + joints(r, d, 6, bias=2) * .4, db=-16, range=32, dur=.7, var=5, sub='The creature shrieks')
C('stagger stun', lambda r, d: growl(r, d, 170, 50, .5) + P(thud(r, 52, .35, 1.6, .25), d, .1) + joints(r, d, 14) * .4, db=-16, range=30, dur=1.0, var=3, sub='The creature staggers')
def morph(r, d, back=False):
    n = N(d); k = 1 if not back else .75; y = buf(d); s = np.linspace(0, 1, n)
    put(y, joints(r, d, int(46 * k), 380, 1900, .8 if not back else 1.3), 0, .9)              # spine and ribs
    for _ in range(5): put(y, bone(r, r.uniform(330, 560), .2, 1.4), r.uniform(.1, .85) * d)
    put(y, wet(r, d) * hump(n, .5, 1), 0, .8); put(y, growl(r, d, 120 if not back else 60, 48 if not back else 130, .3) * (s if not back else 1 - s), 0, .7)
    put(y, scrape(r, d * .3) * hump(N(d * .3), .5, 1), d * (.6 if not back else .1), .45); return y
C('morph transform morph_start', morph, db=-16, range=30, dur=1.5, var=3, sub='Bones crack and shift')
C('revert unmorph', lambda r, d: morph(r, d, True), db=-19, range=26, dur=1.5, var=3, sub='Bones settle')
C('attach surface_attach', lambda r, d: sum(P(claw(r, 1.3), d, i * .045) for i in range(4)) + P(thud(r, 85, .2), d) * .6, db=-21, range=24, dur=.4, var=3, sub='Claws dig in')
C('detach', lambda r, d: P(scrape(r, d * .5), d) * .6 + P(whoosh(r, d * .6, 200, 1200), d, d * .3) * .7, db=-24, range=20, dur=.45, var=3)
C('land drop vent_drop', lambda r, d: drive(P(thud(r, 48, .45, 2, .3, .8), d), 1.4) + sum(P(claw(r), d, .01 + i * .03) for i in range(4)) * .5 + joints(r, d, 5) * .3, db=-15, range=32, dur=.7, var=3, sub='Something heavy lands')
C('vent_enter vent_leap leap jump', lambda r, d: whoosh(r, d, 200, 1700, .3, .2) + P(strike(r, 'sheet', 190, .4, 1, ring=1.1), d, d * .4) + P(claw(r), d, d * .4), db=-18, range=28, dur=.8, var=3, sub='Something enters a vent')
C('vent_exit vent_emerge tail_emerge', lambda r, d: P(strike(r, 'sheet', 260, .4, .7), d) * .7 + P(scrape(r, d * .8, 700, 4000, 45), d, .08) * .8 + joints(r, d, 8, 1300, 2500) * .4, db=-19, range=28, dur=1.0, var=3, sub='A tail slides from a vent')
C('vent_move vent_step vent_crawl', lambda r, d: lp(strike(r, 'sheet', r.uniform(95, 135), d, .7), 1400) + P(claw(r), d) * .4 + P(claw(r), d, .05) * .3, db=-22, range=22, dur=.4, var=5, sub='Something moves in the vents')
C('roar scream', lambda r, d: growl(r, d, 210, 62, .45) * 1.2 + air(r, d, .25, 36, 8000) + joints(r, d, 14, bias=1.5) * .3, db=-12, range=44, dur=1.6, var=3, sub='The creature roars')
C('death', lambda r, d: growl(r, d, 150, 36, .5) + joints(r, d, 34, 300, 1500, 1.4) * .7, db=-16, range=32, dur=1.4, var=2, sub='The creature collapses')
def footfall_soft(r): return lp(thud(r, 100, .2, 1.4, .1, 1), 1400)

# exact cues of the alien module: the morph is five separate events, each tied to its animation marker
C('morph_start', lambda r, d: growl(r, d, 70, 44, .3) * .8 + wet(r, d) * hump(N(d), .4, 1) * .6 + joints(r, d, 6) * .5, db=-20, range=26, dur=.7, var=2, sub='Something is wrong with someone')
C('morph_spine', lambda r, d: sum(P(bone(r, 300 + 45 * i, .16, 1.2), d, i * d / 12 + r.uniform(0, .012)) for i in range(9)) + wet(r, d) * .5, db=-16, range=28, dur=.45, var=2, sub='A spine cracks')
C('morph_claws', lambda r, d: scrape(r, d, 2200, 8000, 60) * hump(N(d), .5, 1) * .7 + sum(P(claw(r, 1.4), d, d * .35 + i * .04) for i in range(4)), db=-18, range=26, dur=.45, var=2, sub='Claws extend')
C('morph_skull', lambda r, d: P(bone(r, 380, .25, 1.5), d) + P(bone(r, 560, .2, 1.2), d, .11) + wet(r, d) * hump(N(d), .3, 1) * .8 + joints(r, d, 7, bias=1.5) * .5, db=-16, range=28, dur=.5, var=2, sub='A skull splits open')
C('morph_tail', lambda r, d: whoosh(r, d, 250, 2400, .4) * .6 + sum(P(bone(r, r.uniform(1400, 2600), .03), d, t) for t in np.arange(.02, d * .8, .028)) * .8 + growl(r, d, 80, 140, .4) * .5, db=-17, range=28, dur=.6, var=2, sub='A tail unfurls')
C('revert_forced', lambda r, d: morph(r, d, True) + P(arc(r, .25), d) * .5 + growl(r, d, 230, 60, .5) * .6, db=-16, range=30, dur=1.2, var=2, sub='The creature collapses into a person')
C('skull_click', lambda r, d: P(bone(r, 640, .1, 1.1), d) + P(bone(r, 760, .08), d, r.uniform(.06, .12)) * .6 + P(bone(r, 700, .08), d, r.uniform(.16, .2)) * .4, db=-26, range=16, dur=.35, var=5, sub='A skull clicks')
C('grab_reach', lambda r, d: whoosh(r, d, 260, 1900, .55) + joints(r, d, 5) * .3 + air(r, d, .6, 30) * .3, db=-21, range=22, dur=.45, var=3, sub='It reaches out')
C('grab_catch', R['creature.grab']['fn'], db=-15, range=30, dur=.7, var=3, sub='It grabs someone')
C('lunge_leap', R['creature.lunge']['fn'], db=-15, range=34, dur=.7, var=4, sub='It lunges')
C('lunge_miss', lambda r, d: P(thud(r, 62, .35, 1.8, .2, .8), d) + P(scrape(r, d * .8, 1500, 7500, 60) * np.linspace(1, 0, N(d * .8)), d, .05) + growl(r, d, 90, 55) * .4, db=-18, range=28, dur=.7, var=3, sub='Claws skid')
C('crawl_step', R['creature.crawl']['fn'], db=-26, range=18, dur=.25, var=6, sub='Claws click')
C('stab_hit', lambda r, d: P(thud(r, 100, .22, 2, .12, 1), d) + P(bone(r, 850, .15, 1.2), d) * .8 + bp(white(r, N(d)), 1800, 7000, 1) * decay(N(d), .08, .004) * .6, db=-16, range=28, dur=.4, var=3, sub='A tail strikes')
C('sweep_hit lunge_hit', lambda r, d: drive(P(thud(r, 68, .35, 2.2, .2, 1), d), 1.5) + cloth(r, d) * .3 + joints(r, d, 5, bias=2) * .3, db=-15, range=30, dur=.5, var=3, sub='A heavy hit')
C('denied', lambda r, d: P(bone(r, 330, .08, .8), d) + P(bone(r, 280, .08, .7), d, .09), db=-29, range=8, dur=.2, var=2)
C('listen', lambda r, d: P(air(r, d * .35, .3), d) * .6 + sum(P(bone(r, f, .1), d, d * t) for f, t in ((680, .38), (610, .52), (740, .6))) * .9 + sum(sine(f, N(d)) * hump(N(d), .7, 1.5) for f in (58, 87.5, 131)) * .12, db=-23, range=20, dur=1.2, var=2, sub='It listens')
C('tail_drop', lambda r, d: P(strike(r, 'sheet', 430, .3, .4), d) * .5 + P(scrape(r, d * .55, 900, 5000, 40), d, .04) * .8 + sum(P(bone(r, r.uniform(1500, 2500), .03), d, t) for t in np.arange(d * .55, d * .92, .034)) * .5, db=-21, range=26, dur=.9, var=2, sub='A tail slides out of a vent')
