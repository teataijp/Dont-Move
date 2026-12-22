#!/usr/bin/env python3
"""Resolves the real blockstate/model/texture JSON for every state in palette.txt into flat quads for trace.c."""
import json, math, struct, sys, os
import numpy as np
from PIL import Image
O = sys.argv[1]; R = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))) + '/src/main/resources'
A = R + '/assets/dontmove'; defs = json.load(open(R + '/dontmove_station/blocks.json'))
N = {'north': (0, 0, -1), 'south': (0, 0, 1), 'east': (1, 0, 0), 'west': (-1, 0, 0), 'up': (0, 1, 0), 'down': (0, -1, 0)}
DI = {(1, 0, 0): 0, (-1, 0, 0): 1, (0, 1, 0): 2, (0, -1, 0): 3, (0, 0, 1): 4, (0, 0, -1): 5}
tex = {}; texd = []
def texid(p):
    n = p.split('/')[-1]
    if n not in tex:
        im = Image.open('%s/textures/block/station/%s.png' % (A, n)).convert('RGBA'); a = np.asarray(im)[:64]
        tex[n] = len(texd); texd.append(a)
    return tex[n]
def rot(p, ax, deg, o=(.5, .5, .5)):
    t = math.radians(deg); c, s = math.cos(t), math.sin(t); x, y, z = (p[i] - o[i] for i in range(3))
    if ax == 'x': y, z = y * c - z * s, y * s + z * c
    elif ax == 'y': x, z = x * c + z * s, -x * s + z * c
    else: x, y = x * c - y * s, x * s + y * c
    return (x + o[0], y + o[1], z + o[2])
def corners(f, b):
    x0, y0, z0, x1, y1, z1 = (v / 16 for v in b)
    return {'north': ((x1, y1, z0), (x0, y1, z0), (x1, y0, z0)), 'south': ((x0, y1, z1), (x1, y1, z1), (x0, y0, z1)), 'west': ((x0, y1, z0), (x0, y1, z1), (x0, y0, z0)),
            'east': ((x1, y1, z1), (x1, y1, z0), (x1, y0, z1)), 'up': ((x0, y1, z0), (x1, y1, z0), (x0, y1, z1)), 'down': ((x0, y0, z1), (x1, y0, z1), (x0, y0, z0))}[f]
def lockuv(p, n):
    x, y, z = p
    return {0: (1 - z, 1 - y), 1: (z, 1 - y), 2: (x, z), 3: (x, 1 - z), 4: (x, 1 - y), 5: (1 - x, 1 - y)}[n]
mods = {}
def quads(ref):
    m = ref['model'].split('/')[-1]
    if m not in mods: mods[m] = json.load(open('%s/models/block/station/%s.json' % (A, m)))
    M = mods[m]; out = []
    for e in M['elements']:
        for f, q in e['faces'].items():
            P = list(corners(f, e['from'] + e['to'])); n = N[f]
            if 'rotation' in e:
                r = e['rotation']; o = tuple(v / 16 for v in r['origin']); P = [rot(p, r['axis'], r['angle'], o) for p in P]; n = rot(n, r['axis'], r['angle'], (0, 0, 0))
            for ax, a in (('x', -ref.get('x', 0)), ('y', -ref.get('y', 0))):
                if a: P = [rot(p, ax, a) for p in P]; n = rot(n, ax, a, (0, 0, 0))
            u0, v0, u1, v1 = (v / 16 for v in q['uv']); U = [(u0, v0), (u1, v0), (u0, v1)]
            k = max(DI, key=lambda d: d[0] * n[0] + d[1] * n[1] + d[2] * n[2]); d = DI[k]
            if ref.get('uvlock') and 'rotation' not in e: U = [lockuv(p, d) for p in P]
            cull = -1
            if 'cullface' in q:
                c = N[q['cullface']]
                for ax, a in (('x', -ref.get('x', 0)), ('y', -ref.get('y', 0))):
                    if a: c = rot(c, ax, a, (0, 0, 0))
                cull = DI[tuple(int(round(v)) for v in c)]
            glow = 'neoforge_data' in q
            out.append(struct.pack('<9f6f4i3f', *P[0], *(P[1][i] - P[0][i] for i in range(3)), *(P[2][i] - P[0][i] for i in range(3)), *U[0], U[1][0] - U[0][0], U[1][1] - U[0][1], U[2][0] - U[0][0], U[2][1] - U[0][1],
                                   texid(M['textures'][q['texture'][1:]]), (1 if glow else 0) | (2 if e.get('shade') is False else 0) | (4 if M.get('render_type', '').endswith('translucent') else 0) | (8 if M.get('render_type') else 0), cull, d, *n))
    return out
states = []
for line in open(O + '/palette.txt').read().split('\n'):
    if not line: continue
    id, _, p = line.partition('['); props = dict(kv.split('=') for kv in p.rstrip(']').split(',')) if p else {}
    if id == 'air': states.append((0, 0, [])); continue
    if id in ('light', 'minecraft:light'): states.append((0, int(props['level']), [])); continue
    if id not in defs: states.append((1, 0, quads({'model': 'x/ivory'}))); continue
    d = defs[id]; j = json.load(open('%s/blockstates/station/%s.json' % (A, id))); qs = []
    if 'variants' in j:
        hit = [v for k, v in j['variants'].items() if all(props.get(c.split('=')[0]) == c.split('=')[1] for c in k.split(',') if c)]
        assert len(hit) == 1, (line, len(hit)); v = hit[0]; qs = quads(v[0] if isinstance(v, list) else v)
    else:
        for part in j['multipart']:
            if all(props.get(k) == v for k, v in part.get('when', {}).items()): qs += quads(part['apply'])
    op = d.get('solid') or d['kind'].startswith('vent') and props.get('open') == 'false'
    states.append((1 if op else 2 if d.get('glass') else 0, d['light'], qs))
for n in ('white', 'alu', 'titanium', 'greeble', 'hazard', 'ivory', 'panel_reactor', 'panel_engineering', 'container_yellow_t', 'titanium_panel', 'slat'): texid(n)
with open(O + '/extra.bin', 'wb') as f:
    for l in open(O + '/extra.txt'):
        v = l.split(); c = int(v[9]) & 0xFFFFFFFF
        f.write(struct.pack('<13fii', *map(float, v[:9]), (c >> 16 & 255) / 255, (c >> 8 & 255) / 255, (c & 255) / 255, (c >> 24) / 255, -1 if v[10] == 'null' else texid(v[10]), int(v[11])))
json.dump(tex, open(O + '/tex.json', 'w'))
with open(O + '/scene.bin', 'wb') as f:
    f.write(struct.pack('<ii', len(states), len(texd)))
    for op, em, qs in states: f.write(struct.pack('<iii', op, em, len(qs))); f.write(b''.join(qs))
    for t in texd: f.write(t.tobytes())
print(len(states), 'states', len(texd), 'textures')
