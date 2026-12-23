"""Proposal for a fourth map: an uneven mix of the first three, about the floor area of the first. Checks itself. Usage: mixplan.py out.png"""
import math, sys
import cairocffi as c
from shapely.geometry import Polygon, Point, box, LineString
from shapely.ops import unary_union
CX, CZ = -14, -9
P = lambda a, r: (CX + r * math.sin(math.radians(a)), CZ - r * math.cos(math.radians(a)))
def wedge(a0, a1, R):
    p = Polygon([P(a0, 22)] + [P(a0 + (a1 - a0) * i / 24, R) for i in range(25)] + [P(a1 - (a1 - a0) * i / 24, 22) for i in range(25)])
    for a in (a0, a1): p = p.difference(LineString([P(a, 10), P(a, 70)]).buffer(1, cap_style=2))
    return p
Z = {'Hall': Point(CX, CZ).buffer(20, 48)}
Z['Command'] = wedge(343, 385, 50).difference(box(4, -70, 30, -40))
Z['Communications'] = Polygon([(12, -58), (28, -58), (34, -52), (34, -38), (12, -38)])
Z['Laboratory'] = Polygon([(42, 0), (66, 0), (66, 16), (59, 23), (42, 23)])
Z['Medical'] = box(9, -36, 32, -16)
Z['Engineering'] = Polygon([(42, -47), (56, -47), (66, -37), (66, -2), (42, -2)])
Z['Reactor'] = Polygon([(29, 34), (43, 34), (50, 41), (50, 54), (43, 61), (29, 61), (22, 54), (22, 41)])
Z['Life Support'] = box(9, -2, 28, 20)
Z['Waste'] = Polygon([(-9, 36), (13, 36), (13, 55), (-2, 55), (-9, 48)])
Z['Cargo'] = Polygon([(-22, 13), (7, 13), (7, 22), (20, 22), (20, 34), (-22, 34)]).difference(Z['Hall'].buffer(2))
Z['Cafeteria'] = wedge(305, 343, 42)
Z['Hydroponics'] = wedge(251, 305, 52)
Z['Lounge'] = wedge(204, 251, 44).difference(box(-30, 12, 0, 60)).difference(Z['Cargo'].buffer(2, join_style=2))
Z['Bent Boulevard'] = Polygon([(8, -14), (40, -14), (40, 32), (30, 32), (30, -4), (8, -4)])
Z["Captain's Bridge"] = box(6, -54, 10, -47); Z['Signal Bridge'] = box(36, -46, 40, -39); Z['Ember Bridge'] = box(15, 42, 20, 49); Z['Freight Passage'] = box(22, 24, 28, 31); Z['Harbour Bridge'] = box(-28, 17, -24, 24)
D = [('Medical', 'Bent Boulevard', 13, -16, 18, -14), ('Medical', 'Communications', 21, -38, 26, -36), ('Communications', 'Signal Bridge', 34, -45, 36, -40), ('Signal Bridge', 'Engineering', 40, -45, 42, -40),
     ('Command', "Captain's Bridge", 4, -53, 6, -48), ("Captain's Bridge", 'Communications', 10, -53, 12, -48), ('Engineering', 'Bent Boulevard', 40, -12, 42, -6), ('Engineering', 'Laboratory', 46, -2, 51, 0),
     ('Laboratory', 'Bent Boulevard', 40, 12, 42, 17), ('Life Support', 'Bent Boulevard', 28, 5, 30, 10), ('Life Support', 'Bent Boulevard', 13, -4, 18, -2), ('Life Support', 'Cargo', 10, 20, 15, 22), ('Cargo', 'Freight Passage', 20, 25, 22, 30),
     ('Freight Passage', 'Bent Boulevard', 28, 25, 30, 30), ('Bent Boulevard', 'Reactor', 32, 32, 38, 34), ('Waste', 'Ember Bridge', 13, 43, 15, 48), ('Ember Bridge', 'Reactor', 20, 43, 22, 48), ('Waste', 'Cargo', -5, 34, 0, 36),
     ('Lounge', 'Harbour Bridge', -30, 18, -28, 23), ('Harbour Bridge', 'Cargo', -24, 18, -22, 23), ('Hall', 'Bent Boulevard', 5, -13, 8, -5), ('Hall', 'Cargo', -17, 10, -11, 13)]
UP = [('Medical', 'Bent Boulevard', 23, -16, 26, -14), ('Life Support', 'Bent Boulevard', 28, 13, 30, 16), ('Engineering', 'Laboratory', 57, -2, 60, 0), ('Life Support', 'Cargo', 17, 20, 20, 22)]
DOORS = [(a, b, box(*r), False) for a, b, *r in D] + [(a, b, box(*r), True) for a, b, *r in UP]
for n, a in (('Command', 8), ('Cafeteria', 320), ('Hydroponics', 283), ('Lounge', 230)): DOORS.append(('Hall', n, LineString([P(a, 19.5), P(a, 22.6)]).buffer(2.8, cap_style=2), False))
for x, y, a, r in (('Lounge', 'Hydroponics', 251, 33), ('Hydroponics', 'Cafeteria', 305, 36), ('Cafeteria', 'Command', 343, 31)): DOORS.append((x, y, LineString([P(a, r - 2.5), P(a, r + 2.5)]).buffer(1.3, cap_style=2), False))
DOORS.append(('Hydroponics', 'Cafeteria', LineString([P(305, 26), P(305, 29)]).buffer(1.3, cap_style=2), True))
DUCT = [[(-12, -51), (20, -51), (20, -12)], [(-12, -51), (-12, -24)], [(-12, -34), (-38, -34), (-38, 21), (-14, 21)], [(-38, -6), (-28, -6)], [(-38, -12), (-56, -12)], [(-14, 5), (-14, 28), (18, 28)], [(0, -12), (52, -12)], [(20, -43), (52, -43), (52, 6)], [(52, -24), (61, -24)],
        [(38, -12), (38, 38)], [(18, -12), (18, 28), (38, 28)], [(2, 28), (2, 46), (26, 46)]]
VENT = [(-12, -44), (-12, -25), (-28, -6), (0, -12), (-14, 5), (-34, -34), (-38, -20), (-56, -12), (-38, 12), (-38, 21), (20, -26), (20, -46), (28, -12), (38, 18), (38, 38), (26, 46), (52, -38), (61, -24), (52, -8), (52, 5), (18, 8), (13, 28), (-14, 28), (2, 42), (8, -51), (38, -43), (17, 46), (25, 28), (-26, 21)]
TUNNEL = [[(-6, 2), (-6, 46)], [(-6, 30), (26, 30), (26, 50), (30, 50)], [(-6, 45), (26, 45)], [(26, 30), (34, 30), (34, 14.5), (55, 14.5)]]
STAIR = [(-6, 2, 'Hall'), (-16, 31, 'Cargo'), (-4, 46, 'Waste'), (32, 50, 'Reactor'), (56, 14.5, 'Laboratory')]
TUNNEL.append([(-6, 31), (-16, 31)])
TRAM = [(-1.5, -7.5), (33.5, -7.5), (33.5, 28.5)]; STOPS = [(-1.5, -7.5), (22.5, -7.5), (33.5, 28.5)]
# ---- checks
bad = []; names = list(Z)
for i, a in enumerate(names):
    if Z[a].geom_type != 'Polygon': bad.append(a + ' in pieces')
    for b in names[:i]:
        if Z[a].distance(Z[b]) < 1.6: bad.append('%s and %s only %.1f apart' % (a, b, Z[a].distance(Z[b])))
ways = {n: [] for n in names}
for a, b, g, up in DOORS:
    for n in (a, b):
        if g.buffer(.4).intersection(Z[n]).area < .5: bad.append('door %s-%s misses %s' % (a, b, n))
    hit = [n for n in names if n not in (a, b) and g.intersects(Z[n])]
    if hit: bad.append('door %s-%s cuts %s' % (a, b, hit))
    if not up: ways[a].append(b); ways[b].append(a)
def reach(skip=None):
    s = [n for n in names if n != skip][:1]
    for n in s:
        for m in ways[n]:
            if m != skip and m not in s: s.append(m)
    return len(s)
for n in names:
    if len(ways[n]) < 2: bad.append(n + ' is a dead end')
    if reach(n) != len(names) - 1: bad.append('everything hinges on ' + n)
for x, z in VENT:
    if not any(p.buffer(.01).contains(box(x - 1.5, z - 1.5, x + 1.5, z + 1.5)) for p in Z.values()): bad.append('vent outside a room %d,%d' % (x, z))
    if min(LineString(l).distance(Point(x, z)) for l in DUCT) > .1: bad.append('vent off the duct %d,%d' % (x, z))
inside = unary_union([p.buffer(2.2) for p in Z.values()])
for l in DUCT + TUNNEL + [TRAM]:
    if not inside.covers(LineString(l)): bad.append('runs through space %s %.0f' % (l, LineString(l).difference(inside).length))
for x, z, n in STAIR:
    if not Z[n].contains(box(x - 3, z - 1, x + 3, z + 1)): bad.append('stair not in ' + n)
has = {n for x, z in VENT for n in names if Z[n].contains(Point(x, z))}; bad += ['no vent in ' + n for n in names if n not in has]
import itertools
link = {k: {k} for k in range(len(DUCT))}
for a, b_ in itertools.product(range(len(DUCT)), repeat=2):
    if LineString(DUCT[a]).distance(LineString(DUCT[b_])) < .1: link[a].add(b_)
seen = {0}
while True:
    more = set().union(*(link[k] for k in seen))
    if more == seen: break
    seen = more
if len(seen) < len(DUCT): bad.append('ducts in separate pieces')
area = sum(p.area for p in Z.values()); b = unary_union(list(Z.values())).bounds
print('floor %.0f, first map 9154; extent %.0f x %.0f; doors %d' % (area, b[2] - b[0], b[3] - b[1], len(DOORS))); print('\n'.join(bad) or 'all checks passed'); print({k: round(v.area) for k, v in Z.items()})
# ---- picture
C = [(196,190,182),(200,164,74),(64,106,208),(132,84,204),(70,180,146),(208,108,48),(190,56,72),(26,148,142),(126,170,54),(196,160,42),(206,126,72),(56,166,96),(108,98,196)]
K = 10; OX, OY = 50, 120; W, H = int((b[2] - b[0] + 8) * K + OX * 2), int((b[3] - b[1] + 8) * K + OY + 250); s = c.ImageSurface(c.FORMAT_RGB24, W, H); d = c.Context(s)
def rgb(q, a=1): d.set_source_rgba(*[v / 255 for v in q], a)
Q = lambda x, z: (OX + (x - b[0] + 4) * K, OY + (z - b[1] + 4) * K)
def path(p):
    d.set_fill_rule(c.FILL_RULE_EVEN_ODD); d.new_path()
    for r in [p.exterior, *p.interiors]: d.new_sub_path(); [d.line_to(*Q(*v)) for v in r.coords]; d.close_path()
def line(l, w, col, a=1): d.new_path(); [d.line_to(*Q(*v)) for v in l]; rgb(col, a); d.set_line_width(w); d.stroke()
rgb((12, 15, 24)); d.paint(); d.set_line_join(c.LINE_JOIN_MITER)
for p in Z.values(): path(p.buffer(2.1, join_style=2)); rgb((226, 231, 240)); d.fill()
for i, p in enumerate(Z.values()): path(p); rgb(C[i] if i < 13 else (150, 152, 166)); d.fill()
for *_, g, up in DOORS: path(g); rgb((120, 200, 230) if up else (240, 214, 120)); d.fill()
path(unary_union([LineString(l).buffer(1.5, cap_style=3, join_style=2) for l in TUNNEL])); rgb((20, 24, 40), .36); d.fill()
for l in DUCT: line(l, 4, (255, 240, 120), .8)
line(TRAM, 8, (255, 255, 255)); line(TRAM, 4, (230, 60, 140))
def stop(X, Y): d.new_path(); d.arc(X, Y, 9, 0, 7); rgb((230, 60, 140)); d.fill_preserve(); rgb((255, 255, 255)); d.set_line_width(2.5); d.stroke()
for v in STOPS: stop(*Q(*v))
def vent(X, Y):
    d.rectangle(X - 10, Y - 10, 20, 20); rgb((20, 22, 30)); d.fill_preserve(); rgb((255, 240, 120)); d.set_line_width(2); d.stroke()
    for k in (-4, 0, 4): d.move_to(X - 6, Y + k); d.line_to(X + 6, Y + k); d.stroke()
def stair(X, Y):
    d.rectangle(X - 22, Y - 10, 44, 20); rgb((20, 24, 40)); d.fill_preserve(); rgb((255, 255, 255)); d.set_line_width(2); d.stroke()
    for i in range(1, 5): d.move_to(X - 22 + i * 8.8, Y - 10); d.line_to(X - 22 + i * 8.8, Y + 10); d.stroke()
for v in VENT: vent(*Q(*v))
for x, z, _ in STAIR: stair(*Q(x, z))
d.select_font_face('DejaVu Sans', c.FONT_SLANT_NORMAL, c.FONT_WEIGHT_BOLD)
def text(X, Y, t, f, anchor=.5, bg=True, col=(255, 255, 255)):
    d.set_font_size(f); w = d.text_extents(t)[4]
    if bg: d.rectangle(X - w * anchor - 7, Y - f * .55 - 5, w + 14, f * 1.1 + 10); rgb((10, 13, 22), .86); d.fill()
    rgb(col); d.move_to(X - w * anchor, Y + f * .36); d.show_text(t); d.new_path(); return w
AT = {'Round Hall': (-15, -16), 'Command': (-14, -38), 'Communications': (23, -55), 'Laboratory': (54, 10), 'Medical': (20, -20), 'Engineering': (54, -30), 'Reactor': (36, 55), 'Life Support': (18.5, 15), 'Waste': (3, 51), 'Cargo': (-10, 20), 'Cafeteria': (-33, -39), 'Hydroponics': (-49, -18), 'Lounge': (-37, 6)}
for n, (x, z) in AT.items(): text(*Q(x, z), n, 21)
for n, x, z in (('Boulevard', 35, 8), ("Captain's Bridge", 8, -57.6), ('Signal Bridge', 38, -48.4), ('Ember Bridge', 17.5, 51.5), ('Freight Passage', 25, 34), ('Harbour Bridge', -30, 27)): text(*Q(x, z), n, 13)
text(OX, 38, 'MIXED MAP, FLOOR PLAN PROPOSAL', 34, 0, False); text(OX, 82, 'Floor: %s square blocks. The first Asterion has 9,150.' % format(round(area, -1), ',.0f'), 18, 0, False)
x = OX; y = H - 180
for f, t in ((lambda: vent(x + 10, y), 'Vent (%d), one or more in every space' % len(VENT)), (lambda: (d.move_to(x, y), d.line_to(x + 28, y), rgb((255, 240, 120)), d.set_line_width(4), d.stroke()), 'Duct'), (lambda: stair(x + 22, y), 'Tunnel stairs (%d)' % len(STAIR)), (lambda: (d.rectangle(x, y - 10, 28, 20), rgb((52, 56, 76)), d.fill()), 'Tunnel'), (lambda: (d.rectangle(x, y - 10, 28, 20), rgb((240, 214, 120)), d.fill()), 'Doorway'), (lambda: (d.rectangle(x, y - 10, 28, 20), rgb((120, 200, 230)), d.fill()), 'Upper door'), (lambda: stop(x + 12, y), 'Carriage stop')):
    f(); x += 52 + text(x + 50, y, t, 16, 0, False) + 26
for i, (h, t) in enumerate((('From Asterion', 'round hall, wedge rooms fanned around it, every wedge joined to its neighbours'), ('From Asterion II', 'service tunnel, upper walkways, straight rooms packed along a passage'), ('From Asterion Prime', 'boulevard with a carriage, glass bridges, octagon reactor, views across open space'))):
    text(OX, H - 125 + i * 36, h, 18, 0, False, (95, 232, 240)); text(OX + 235, H - 125 + i * 36, t, 17, 0, False, (220, 226, 238))
s.write_to_png(sys.argv[1])
