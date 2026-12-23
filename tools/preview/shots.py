#!/usr/bin/env python3
"""Preview cameras. shots.py outDir view ... writes PNGs and sheet.png.
view: plan | plan_upper | plan_duct | plan_low | plan_roof | ext_* | room name (three stock views) |
      x,z[,y]>x,z[,y] a free camera from a to b in world blocks (default eye 65.62, target 66) | plan@x,z,size a close plan of one area"""
import math, os, subprocess, sys
from PIL import Image
O = sys.argv[1]; want = sys.argv[2:] or ['plan']
W, H = 960, 540; S = {}
ROOM = {'atrium': (-15, -19, 15, 26), 'command': (-13, -56, 13, -28), 'comms': (19, -52, 50, -30), 'lab': (44, -26, 65, 4), 'medical': (17, -19, 35, 6), 'engineering': (17, 8, 64, 24), 'reactor': (15, 28, 39, 56),
        'life': (-12, 30, 12, 57), 'waste': (-34, 25, -15, 54), 'cargo': (-64, 8, -17, 22), 'cafeteria': (-35, -19, -17, 6), 'hydro': (-65, -26, -44, 4), 'lounge': (-49, -51, -20, -30)}
PRIME = os.environ.get('MAP', '1') == '2'
if PRIME: ROOM = {'atrium': (-30, -14, 30, 50), 'command': (-22, -90, 22, -48), 'comms': (40, -70, 76, -38), 'lab': (38, 76, 74, 108), 'medical': (32, -30, 62, 7), 'engineering': (64, -14, 106, 50), 'reactor': (-22, 82, 22, 126),
        'life': (32, 29, 62, 66), 'waste': (-64, 82, -36, 112), 'cargo': (-80, 29, -32, 70), 'cafeteria': (-62, -30, -32, 7), 'hydro': (-106, -14, -64, 50), 'lounge': (-74, -74, -38, -40),
        'foreblvd': (-9, -46, 9, -16), 'aftblvd': (-9, 52, 9, 80), 'westblvd': (-62, 9, -32, 27), 'eastblvd': (32, 9, 62, 27)}
NOVA = os.environ.get('MAP', '1') == '3'
if NOVA: ROOM = {'atrium': (-32, -27, 4, 9), 'command': (-24, -56, 2, -33), 'comms': (12, -58, 34, -38), 'lab': (42, 0, 66, 23), 'medical': (9, -36, 32, -16), 'engineering': (42, -47, 66, -2), 'reactor': (22, 34, 50, 61),
        'life': (9, -2, 28, 20), 'waste': (-9, 36, 13, 55), 'cargo': (-22, 13, 20, 34), 'cafeteria': (-45, -46, -24, -28), 'hydro': (-64, -34, -38, 4), 'lounge': (-52, 4, -30, 26), 'bend': (8, -14, 40, 32)}
for k, (a, b, c, e) in ROOM.items():
    S[k + '1'] = ((a + 2, 65.62, e - 2), (c - 4, 66.5, b + 4), 85); S[k + '2'] = ((c - 2, 65.62, e - 2), (a + 4, 66.5, b + 4), 85); S[k + '3'] = (((a + c) / 2, 65.62, b + 2), ((a + c) / 2 + 1, 66.5, e), 90)
S['ext_shuttle'] = ((0, 91.6, -103), (0, 72, 0), 66); S['ext_bow'] = ((34, 84, -96), (0, 68, -20), 70); S['ext_side'] = ((-104, 96, 60), (0, 66, 0), 66); S['ext_stern'] = ((70, 90, 104), (0, 66, 10), 66); S['ext_below'] = ((60, 34, -90), (0, 62, 0), 66)
if PRIME:
    S['ext_bow'] = ((60, 100, -130), (0, 66, -20), 70); S['ext_side'] = ((-140, 120, 90), (0, 66, 15), 72); S['ext_stern'] = ((90, 112, 140), (0, 66, 30), 72); S['ext_below'] = ((90, 20, -120), (0, 62, 0), 72); S['ext_top'] = ((0, 170, 150), (0, 66, 10), 70)
    S['vista'] = ((0, 65.62, -44), (0, 70, 60), 85); S['vista_up'] = ((-7.5, 71.62, -40), (0, 70, 40), 85); S['hall_high'] = ((-26, 71.62, -4), (10, 74, 40), 90)
if NOVA:
    S['ext_bow'] = ((70, 100, -110), (0, 66, -10), 66); S['ext_side'] = ((-120, 105, 60), (0, 66, 0), 66); S['ext_stern'] = ((90, 100, 100), (0, 66, 10), 66); S['ext_top'] = ((0, 150, 110), (0, 66, 0), 66)
def plan(cut): return ((.5, 200, 1.5), (.5, 60, 1.501), -142, cut) if NOVA else ((.5, 200, 18.5), (.5, 60, 18.501), -226, cut) if PRIME else ((.5, 122, .5), (.5, 60, .501), -142, cut)
P2 = {'plan': plan(68), 'plan_upper': plan(72), 'plan_duct': plan(75), 'plan_low': plan(61), 'plan_roof': plan(111)}
L = []; names = []
for w in want:
    if w.startswith('plan@'):
        x, z, n = (float(v) for v in w[5:].split(',')); k = 'area%d' % len(names); names.append(k); L.append((k, 1100, 1100, x, 122, z, x, 60, z + .001, -n, 68)); continue
    if '>' in w:
        a, b = ([float(v) for v in p.split(',')] for p in w.split('>')); n = 'cam%d' % len(names); names.append(n)
        L.append((n, W, H, a[0], a[2] if len(a) > 2 else 65.62, a[1], b[0], b[2] if len(b) > 2 else 66, b[1], 85, 0)); continue
    if w in P2: c = P2[w]; names.append(w); L.append((w, 1100, 1100, *c[0], *c[1], c[2], c[3])); continue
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
