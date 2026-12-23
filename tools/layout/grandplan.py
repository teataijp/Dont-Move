"""Labelled floor plan of Asterion Prime, read straight from Grand.java, Ducts.java, Underdeck.java and Tram.java. Usage: grandplan.py out.png"""
import re, sys
import cairocffi as c
S = 'src/main/java/com/dontmove/'; R = lambda p: open(S + p).read()
g = R('core/Grand.java'); num = lambda s: [float(v) for v in re.findall(r'-?\d+(?:\.\d+)?', s)]
Z = []
for m in re.finditer(r'\n        zone\("([^"]+)", (\w+), ([^;]+)\);|rect\("([^"]+)", ([^;]+?)\);', g):
    if m[1]: v = num(m[3]); Z.append((m[1], list(zip(v[3::2], v[4::2]))))
    else: v = num(m[5]); a, b, x, y = v[1:]; Z.append((m[4], [(a, b), (x, b), (x, y), (a, y)]))
D = [([int(v) for v in m[2].split(',')], m[1] == 'upper') for m in re.finditer(r'(door|upper)\(\w\w, \w\w, ((?:-?\d+, ){3}-?\d+)', g)]
arr = lambda p, n: [num(q) for q in re.findall(r'\{([^{}]+)\}', re.search(n + r' = \{(.*?)\};', R(p), re.S)[1])]
RUN, VENT = arr('station/deck/Ducts.java', 'PRIME_RUN'), arr('station/deck/Ducts.java', 'PRIME_VENT'); LOW, STAIR = arr('station/deck/Underdeck.java', 'PRIME_RUN'), arr('station/deck/Underdeck.java', 'PRIME_STAIR'); PATH = arr('station/deck/Tram.java', 'PATH')
C = [(196,190,182),(200,164,74),(64,106,208),(132,84,204),(70,180,146),(208,108,48),(190,56,72),(26,148,142),(126,170,54),(196,160,42),(206,126,72),(56,166,96),(108,98,196)]
K = 7.6; OX, OY = 60, 130; W, H = int(216 * K + OX * 2), int(222 * K + OY + 90); s = c.ImageSurface(c.FORMAT_RGB24, W, H); d = c.Context(s)
def rgb(q, a=1): d.set_source_rgba(*[v / 255 for v in q], a)
Q = lambda x, z: (OX + (x + 108) * K, OY + (z + 93) * K)
def poly(p): d.new_path(); [d.line_to(*Q(*v)) for v in p]; d.close_path()
def rect(x0, z0, x1, z1): poly([(x0, z0), (x1, z0), (x1, z1), (x0, z1)])
rgb((12, 15, 24)); d.paint()
for n, p in Z: poly(p); rgb((226, 231, 240)); d.set_line_width(4.2 * K); d.set_line_join(c.LINE_JOIN_MITER); d.stroke()
for i, (n, p) in enumerate(Z): poly(p); rgb(C[i] if i < 13 else (150, 152, 166)); d.fill()
for (a, b, x, y), up in D: rect(a, b, x, y); rgb((120, 200, 230) if up else (240, 214, 120)); d.fill()
for r in LOW: rect(r[0], r[1], r[2] + 1, r[3] + 1); rgb((20, 24, 40), .36); d.fill()
for r in RUN: d.move_to(*Q(r[0] + .5, r[1] + .5)); d.line_to(*Q(r[2] + .5, r[3] + .5)); rgb((255, 240, 120), .75); d.set_line_width(3.5); d.stroke()
def tram(m):
    for i, (x, z) in enumerate(PATH): (d.line_to if i else d.move_to)(*Q(x * m, z))
    rgb((255, 255, 255)); d.set_line_width(7); d.stroke_preserve(); rgb((230, 60, 140)); d.set_line_width(3.5); d.stroke()
def stop(X, Y): d.arc(X, Y, 8, 0, 7); rgb((230, 60, 140)); d.fill_preserve(); rgb((255, 255, 255)); d.set_line_width(2.5); d.stroke()
for m in (1, -1):
    tram(m)
    for x, z in (PATH[0], (-16.5, 18.5), PATH[-1]): stop(*Q(x * m, z))
def vent(X, Y):
    d.rectangle(X - 9, Y - 9, 18, 18); rgb((20, 22, 30)); d.fill_preserve(); rgb((255, 240, 120)); d.set_line_width(2); d.stroke()
    for k in (-3.5, 0, 3.5): d.move_to(X - 5, Y + k); d.line_to(X + 5, Y + k); d.stroke()
def stair(X, Y):
    d.rectangle(X - 17, Y - 8, 34, 16); rgb((20, 24, 40)); d.fill_preserve(); rgb((255, 255, 255)); d.set_line_width(2); d.stroke()
    for i in range(1, 5): d.move_to(X - 17 + i * 6.8, Y - 8); d.line_to(X - 17 + i * 6.8, Y + 8); d.stroke()
for v in VENT: vent(*Q(v[0] + .5, v[1] + .5))
for v in STAIR: stair(*Q(v[0] + 1, v[1] + 1))
d.select_font_face('DejaVu Sans', c.FONT_SLANT_NORMAL, c.FONT_WEIGHT_BOLD)
def text(X, Y, t, f, anchor=.5, box=True):
    d.set_font_size(f); w = d.text_extents(t)[4]
    if box: d.rectangle(X - w * anchor - 7, Y - f * .55 - 5, w + 14, f * 1.1 + 10); rgb((10, 13, 22), .86); d.fill()
    rgb((255, 255, 255)); d.move_to(X - w * anchor, Y + f * .36); d.show_text(t); d.new_path(); return w
AT = {'Great Hall': (0, 18), 'Command': (0, -72), 'Communications': (59, -46), 'Laboratory': (58, 82), 'Medical': (44, -5), 'Engineering': (88, 24), 'Reactor': (0, 110), 'Life Support': (42, 35), 'Waste': (-52, 91), 'Cargo': (-58, 64), 'Cafeteria': (-51, -6), 'Hydroponics': (-88, 22), 'Lounge': (-54, -68),
      'Fore Boulevard': (0, -34), 'Aft Boulevard': (0, 69), 'West Boulevard': (-47, 23), 'East Boulevard': (47, 23)}
for n, (x, z) in AT.items(): text(*Q(x, z), n, 19 if 'Boul' not in n else 13)
for n, x, z in (("Rose Bridge", -20, -30.5), ("Mercy Bridge", 20.5, -30.5), ("Captain's Bridge", -30, -65), ("Signal Bridge", 31, -65), ("Garden Skyway", -80, -27), ("Turbine Skyway", 83, -27), ("Freight Bridge", -20, 66), ("Water Bridge", 21, 66), ("Ember Bridge", -29, 108), ("Core Bridge", 30, 104), ("Specimen Skyway", 84, 62)): text(*Q(x, z), n, 11)
text(OX, 40, 'ASTERION PRIME, FLOOR PLAN', 34, 0, False); text(OX, 82, 'Floor area about 2.4 times Asterion II. The Great Hall is 60 by 64 blocks and 36 high.', 17, 0, False)
x = OX; y = H - 42
for f, t in ((lambda: vent(x + 9, y), 'Vent (%d)' % len(VENT)), (lambda: (d.move_to(x, y), d.line_to(x + 28, y), rgb((255, 240, 120)), d.set_line_width(4), d.stroke()), 'Duct'), (lambda: stair(x + 17, y), 'Tunnel stairs (%d)' % len(STAIR)), (lambda: (d.rectangle(x, y - 10, 28, 20), rgb((52, 56, 76)), d.fill()), 'Tunnel'), (lambda: (d.rectangle(x, y - 10, 28, 20), rgb((240, 214, 120)), d.fill()), 'Doorway'), (lambda: (d.rectangle(x, y - 10, 28, 20), rgb((120, 200, 230)), d.fill()), 'Upper door'), (lambda: stop(x + 12, y), 'Carriage line and stops')):
    f(); x += 46 + text(x + 40, y, t, 15, 0, False) + 26
s.write_to_png(sys.argv[1])
