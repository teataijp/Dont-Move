#!/usr/bin/env python3
"""Named preview cameras. shots.py outDir [name|room|plan|all ...] writes PNGs; args like room@r,off>r,off add ad-hoc cameras."""
import math, subprocess, sys
from PIL import Image
O = sys.argv[1]; want = sys.argv[2:] or ['atrium1']
ROOMS = ['command', 'comms', 'lab', 'medical', 'engineering', 'reactor', 'life', 'waste', 'cargo', 'cafeteria', 'hydro', 'lounge']
def P(k, r, o, y): b = math.radians(ROOMS.index(k) * 30 + o) if k in ROOMS else math.radians(o); return (math.sin(b) * r + .5, y, -math.cos(b) * r + .5)
W, H = 960, 540; S = {}
for k in ROOMS:
    S[k + '1'] = (P(k, 32.3, 0, 65.62), P(k, 50, 2, 66.6), 80); S[k + '2'] = (P(k, 43, -13, 65.62), P(k, 45, 12, 66.3), 85)
    S[k + '3'] = (P(k, 52, 8, 65.62), P(k, 36, -5, 66.3), 85); S[k + '4'] = (P(k, 51, -9, 65.62), P(k, 37, 6, 66.6), 85)
for i, (a, b) in enumerate(((8, 172), (100, 280), (215, 35), (300, 120))): S['atrium%d' % (i + 1)] = (P('', 27, a, 65.62), P('', 10, b, 70), 85)
S['balcony1'] = (P('', 27, 60, 72.62), P('', 15, 250, 71), 85); S['balcony2'] = (P('', 27, 225, 72.62), P('', 22, 300, 74), 85); S['stairs'] = (P('', 6, 30, 65.62), P('', 24, 185, 70), 85)
S['ext_shuttle'] = ((0, 91.6, -103), (0, 72, 0), 60); S['ext_close'] = ((25, 84, -80), (0, 70, -20), 70); S['ext_side'] = ((-70, 95, 60), (0, 68, 0), 60)
S['duct'] = (P('', 47.8, 20, 74.2), P('', 47.8, 32, 74), 80)
def plan(cut): return ((.5, 108, .5), (.5, 60, .501), -116, cut)
P2 = {'plan': plan(68), 'plan_balcony': plan(74), 'plan_duct': plan(75), 'plan_roof': plan(111)}
L = []; names = []
for w in want:
    if '@' in w:
        k, rest = w.split('@'); a, b = rest.split('>'); a = [float(v) for v in a.split(',')]; b = [float(v) for v in b.split(',')]
        n = 'adhoc%d' % len(names); c = (P(k, a[0], a[1], a[2] if len(a) > 2 else 65.62), P(k, b[0], b[1], b[2] if len(b) > 2 else 66), 85); names.append(n); L.append((n, W, H, *c[0], *c[1], c[2], 0)); continue
    if w in P2: c = P2[w]; names.append(w); L.append((w, 1100, 1100, *c[0], *c[1], c[2], c[3])); continue
    if w == 'planq':  # enlarged quadrants for detail reading
        for i, (x, z) in enumerate(((-28, -28), (28, -28), (-28, 28), (28, 28))): n = 'planq%d' % i; names.append(n); L.append((n, 1100, 1100, x + .5, 108, z + .5, x + .5, 60, z + .501, -60, 68))
        continue
    for n in S:
        if w == 'all' or n == w or n.rstrip('0123456789') == w: c = S[n]; names.append(n); L.append((n, W, H, *c[0], *c[1], c[2], 0))
subprocess.run([O + '/trace', O], input='\n'.join(' '.join(map(str, l)) for l in L), text=True, check=True)
ims = [Image.open('%s/%s.ppm' % (O, n)) for n in names]
for n, i in zip(names, ims): i.save('%s/%s.png' % (O, n))
small = [i for i in ims if i.size == (W, H)]
if len(small) > 1:
    c = 2; r = (len(small) + 1) // 2; m = Image.new('RGB', (W * c, H * r))
    for i, im in enumerate(small): m.paste(im, (i % c * W, i // c * H))
    m.save(O + '/sheet.png')
print('rendered', names)
