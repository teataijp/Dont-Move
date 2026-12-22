#!/usr/bin/env python3
"""Deterministic generator for every station block: 64x64 textures, models, blockstates, and the block table that
StationBlocks registers from (dontmove_station/blocks.json). Run: python3 tools/assets/station.py"""
import json, os, shutil, zlib, math
import numpy as np
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
RES = ROOT + '/src/main/resources'
A = RES + '/assets/dontmove'
S = 64
BLOCKS, MODELS, STATES, TEX = {}, {}, {}, {}

# ------------------------------------------------------------------ colour and texture helpers
def hexc(h): return np.array([(h >> 16 & 255), (h >> 8 & 255), h & 255], float) / 255
def mix(a, b, t): return np.asarray(a) * (1 - t) + np.asarray(b) * t
def rng(name): return np.random.default_rng(zlib.crc32(name.encode()))

def noise(r, cells):
    """Tileable smooth value noise in -1..1."""
    g = r.uniform(-1, 1, (cells, cells))
    t = np.arange(S) * cells / S
    i = t.astype(int); f = t - i; f = f * f * (3 - 2 * f); j = (i + 1) % cells
    a = g[i][:, i] * (1 - f) + g[i][:, j] * f
    b = g[j][:, i] * (1 - f) + g[j][:, j] * f
    return a * (1 - f[:, None]) + b * f[:, None]

class T:
    """A texture being painted. Light comes from the top left everywhere."""
    def __init__(s, name, col=(0, 0, 0), grain=.012, blotch=.02, alpha=1.0):
        s.name = name; s.r = rng(name)
        s.p = np.ones((S, S, 4)); s.p[..., :3] = col; s.p[..., 3] = alpha
        if blotch: s.p[..., :3] *= (1 + blotch * noise(s.r, 4) + blotch * .6 * noise(s.r, 9))[..., None]
        if grain: s.p[..., :3] *= (1 + grain * s.r.uniform(-1, 1, (S, S)))[..., None]
    def rect(s, x0, y0, x1, y1, col, a=1.0, alpha=None):
        q = s.p[y0:y1, x0:x1]; q[..., :3] = mix(q[..., :3], col, a)
        if alpha is not None: q[..., 3] = alpha
        return s
    def mul(s, x0, y0, x1, y1, k): s.p[y0:y1, x0:x1, :3] *= k; return s
    def panel(s, x0=0, y0=0, x1=S, y1=S, seam=.62, hi=1.09, lo=.86, b=1):
        """Raised plate: dark seam on the right/bottom edge, highlight top/left, shade bottom/right."""
        s.mul(x0, y1 - 1, x1, y1, seam).mul(x1 - 1, y0, x1, y1 - 1, seam)
        s.mul(x0, y0, x1 - 1, y0 + b, hi).mul(x0, y0 + b, x0 + b, y1 - 1, hi)
        s.mul(x0 + b, y1 - 1 - b, x1 - 1, y1 - 1, lo).mul(x1 - 1 - b, y0 + b, x1 - 1, y1 - 1 - b, lo)
        return s
    def inset(s, x0, y0, x1, y1, k=.8):
        s.mul(x0, y0, x1, y1, k).mul(x0, y0, x1, y0 + 1, .7).mul(x0, y0, x0 + 1, y1, .75)
        s.mul(x0, y1, x1, min(S, y1 + 1), 1.12).mul(x1, y0, min(S, x1 + 1), y1, 1.1); return s
    def bolt(s, x, y):
        s.mul(x, y, x + 2, y + 2, .62).mul(x, y, x + 1, y + 1, 1.7); return s
    def bolts(s, m=4):
        for x in (m, S - m - 3):
            for y in (m, S - m - 3): s.bolt(x, y)
        return s
    def brush(s, k=.05, axis=0):
        n = s.r.uniform(-1, 1, (S, 1)); n = (n + np.roll(n, 1, 0)) / 1.6
        m = np.repeat(n, S, 1) + .35 * s.r.uniform(-1, 1, (S, S))
        s.p[..., :3] *= (1 + k * (m if axis == 0 else m.T))[..., None]; return s
    def wear(s, k=.12, n=10):
        for _ in range(n):
            x, y, l = s.r.integers(2, 60), s.r.integers(2, 60), s.r.integers(2, 8)
            s.mul(x, y, min(62, x + l), y + 1, 1 + k * s.r.uniform(-1, .7))
        return s
    def grad(s, top, bot):
        s.p[..., :3] *= np.linspace(top, bot, S)[:, None, None]; return s
    def save(s, frames=None, ticks=4, interp=False):
        TEX[s.name] = ([s.p] if frames is None else frames, ticks, interp); return s.name

def glowbar(t, x0, y0, x1, y1, col, core=.75):
    """Soft emissive bar with a hot white core."""
    yy, xx = np.mgrid[y0:y1, x0:x1]
    d = np.minimum(np.minimum(xx - x0, x1 - 1 - xx), np.minimum(yy - y0, y1 - 1 - yy)) / max(1, (min(x1 - x0, y1 - y0) - 1) / 2)
    c = mix(col, [1, 1, 1], .0)[None, None] * (1 - core * d[..., None]) + core * d[..., None] * mix(col, [1, 1, 1], .72)
    t.p[y0:y1, x0:x1, :3] = c; t.p[y0:y1, x0:x1, 3] = 1

def empty(name): t = T(name, grain=0, blotch=0, alpha=0); return t

IVORY, TITAN, ALU = hexc(0xEAE6E8), hexc(0x23252F), hexc(0xAAB6CC)
WOOD, WOOD2 = hexc(0xA8713F), hexc(0x5B3A26)
WARM = hexc(0xFFC98A)
CYAN = hexc(0x35E6FF)

# room: accent, wall, second wall, floor, second floor, sofa cushions, screen style
ROOMS = {
 'atrium':      (0x4FE3F5, 0xEAE6E8, 0xD3CDD3, 0xD9CCCB, 0x8C8E9E, 0x1F7C80, 'map'),
 'command':     (0xFFC040, 0xD9CDB9, 0x3A3540, 0x57505A, 0x2C2A35, 0xB07A1E, 'orbit'),
 'comms':       (0x2F7BFF, 0x5C74C8, 0x2D3F96, 0x41539C, 0x25306E, 0x1C35B8, 'wave'),
 'lab':         (0xB05CFF, 0xD8CDE6, 0x7E5BB4, 0xA79ABE, 0x5B4586, 0x7A35C8, 'mole'),
 'medical':     (0x4DF5C6, 0xDCEAE4, 0x7CC9B4, 0xB4D2C9, 0x5E9B8D, 0x2FA88A, 'ecg'),
 'engineering': (0xFF7A1F, 0x6B6A72, 0xC4601D, 0x504F58, 0x34343C, 0xC25A17, 'gauge'),
 'reactor':     (0xFF2F50, 0x4A424C, 0x8E1D33, 0x3A353F, 0x26222B, 0xA01C34, 'radial'),
 'life':        (0x12D8CB, 0xC3D8D8, 0x1F8F8B, 0x7FA5A6, 0x386E70, 0x14847E, 'flow'),
 'waste':       (0xAEFF32, 0x6F7466, 0x6C8F1F, 0x565A50, 0x3A3E36, 0x6A8F1C, 'list'),
 'cargo':       (0xFFD21C, 0x8A8D95, 0xC79A10, 0x62646C, 0x43454D, 0xB88E12, 'crate'),
 'cafeteria':   (0xFFA24F, 0xE6CFB4, 0xBE6A38, 0xB78D69, 0x7A4B32, 0xC4652A, 'menu'),
 'hydro':       (0x3BEB7C, 0xD6E3D3, 0x3F9A5B, 0xA2B79E, 0x4F7A56, 0x2C9150, 'leaf'),
 'lounge':      (0x7A66FF, 0x5B4FA8, 0x3A2C86, 0x3F3678, 0x272150, 0x4A34C4, 'eq'),
}
GLOW = {k: hexc(v[0]) for k, v in ROOMS.items()}

# ------------------------------------------------------------------ models
DIRS = {'n': 'north', 's': 'south', 'e': 'east', 'w': 'west', 'u': 'up', 'd': 'down'}
def autouv(f, b):
    x0, y0, z0, x1, y1, z1 = b
    return {'n': [16 - x1, 16 - y1, 16 - x0, 16 - y0], 's': [x0, 16 - y1, x1, 16 - y0], 'w': [z0, 16 - y1, z1, 16 - y0],
            'e': [16 - z1, 16 - y1, 16 - z0, 16 - y0], 'u': [x0, z0, x1, z1], 'd': [x0, 16 - z1, x1, 16 - z0]}[f]
def onface(f, b):
    return {'n': b[2] <= 0, 's': b[5] >= 16, 'w': b[0] <= 0, 'e': b[3] >= 16, 'd': b[1] <= 0, 'u': b[4] >= 16}[f]

def box(x0, y0, z0, x1, y1, z1, tex, only='nsewud', fit='', glow=False, ov=None, rot=None, col=True, noshade=False, roll=0):
    """One cuboid. tex: name or {face: name, '*': name}. fit: faces that show the whole texture. ov: emissive overlay texture(s)."""
    b = [x0, y0, z0, x1, y1, z1]; out = []
    for pas, tx in enumerate((tex, ov)):
        if tx is None: continue
        fs = {}
        for f in only:
            n = tx if isinstance(tx, str) else tx.get(f, tx.get('*'))
            if n is None: continue
            uv = [0, 0, 16, 16] if f in fit else autouv(f, b)
            uv = [min(16, max(0, v)) for v in uv]
            q = {'texture': n, 'uv': uv}
            if roll: q['rotation'] = roll
            if onface(f, b) and rot is None: q['cullface'] = DIRS[f]
            if glow or pas: q['neoforge_data'] = {'block_light': 15, 'sky_light': 15, 'ambient_occlusion': False}
            fs[DIRS[f]] = q
        e = {'from': b[:3], 'to': b[3:], 'faces': fs}
        if glow or pas or noshade: e['shade'] = False
        if rot: e['rotation'] = {'origin': rot[2], 'axis': rot[0], 'angle': rot[1]}
        e['_col'] = col and not pas and rot is None
        out.append(e)
    return out

def model(name, els, render=None):
    tx = {}
    def ref(n):
        if n not in tx: tx[n] = 't%d' % len(tx)
        return '#' + tx[n]
    es = []
    for e in els:
        e2 = {k: v for k, v in e.items() if k != '_col'}
        e2['faces'] = {f: dict(q, texture=ref(q['texture'])) for f, q in e['faces'].items()}
        es.append(e2)
    p = next(iter(tx), 'titanium')
    m = {'parent': 'minecraft:block/block', 'textures': {**{v: 'dontmove:block/station/' + k for k, v in tx.items()}, 'particle': 'dontmove:block/station/' + p}, 'elements': es}
    if any(q.get('neoforge_data') for e in es for q in e['faces'].values()): m['ambientocclusion'] = True
    if render: m['render_type'] = 'minecraft:' + render
    MODELS[name] = m
    return name

def ref(m, x=0, y=0, lock=False):
    r = {'model': 'dontmove:block/station/' + m}
    if x: r['x'] = x
    if y: r['y'] = y
    if lock: r['uvlock'] = True
    return r

def shapes(els): return [e['from'] + e['to'] for e in els if e.get('_col')]
FACE = [('north', 0), ('east', 90), ('south', 180), ('west', 270)]
def reg(id, kind, light=0, sound='metal', shape=None, **kw):
    assert id not in BLOCKS, id
    BLOCKS[id] = dict(kind=kind, light=light, sound=sound, **({'shape': shape} if shape is not None else {}), **kw)

def cube(id, tex=None, light=0, sound='metal', ov=None, render=None, glow=False, solid=True, turn=False, **kw):
    tex = tex or id
    model(id, box(0, 0, 0, 16, 16, 16, tex, ov=ov, glow=glow), render or ('cutout_mipped' if ov else None))
    STATES[id] = {'variants': {'': [ref(id, y=a) for a in (0, 90, 180, 270)] if turn else ref(id)}}
    reg(id, 'cube', light, sound, solid=solid, **kw)
def axis(id, side, end, light=0, ov=None, sound='metal'):
    d = {'u': end, 'd': end, '*': side}
    model(id, box(0, 0, 0, 16, 16, 16, d, ov={'u': None, 'd': None, '*': ov} if ov else None), 'cutout_mipped' if ov else None)
    STATES[id] = {'variants': {'axis=y': ref(id), 'axis=z': ref(id, 90), 'axis=x': ref(id, 90, 90)}}
    reg(id, 'axis', light, sound, solid=True)
def facing(id, els, light=0, sound='metal', render=None, shape=None, solid=False, **kw):
    model(id, els, render)
    STATES[id] = {'variants': {'facing=' + f: ref(id, y=a) for f, a in FACE}}
    reg(id, 'facing', light, sound, shapes(els) if shape is None else shape, solid=solid, **kw)
def static(id, els, light=0, sound='metal', render=None, shape=None, **kw):
    model(id, els, render); STATES[id] = {'variants': {'': ref(id)}}
    reg(id, 'static', light, sound, shapes(els) if shape is None else shape, solid=False, **kw)
def slabstairs(id, tex, sound='metal'):
    tx = tex if isinstance(tex, dict) else {'*': tex}
    model(id + '_slab', box(0, 0, 0, 16, 8, 16, tx)); model(id + '_slab_top', box(0, 8, 0, 16, 16, 16, tx)); model(id + '_slab_double', box(0, 0, 0, 16, 16, 16, tx))
    STATES[id + '_slab'] = {'variants': {'type=bottom': ref(id + '_slab'), 'type=top': ref(id + '_slab_top'), 'type=double': ref(id + '_slab_double')}}
    reg(id + '_slab', 'slab', 0, sound)
    base = box(0, 0, 0, 16, 8, 16, tx)
    model(id + '_stairs', base + box(8, 8, 0, 16, 16, 16, tx))
    model(id + '_stairs_outer', base + box(8, 8, 8, 16, 16, 16, tx))
    model(id + '_stairs_inner', base + box(8, 8, 0, 16, 16, 16, tx) + box(0, 8, 8, 8, 16, 16, tx))
    v = {}
    for fi, f in enumerate(('east', 'south', 'west', 'north')):
        for h in ('bottom', 'top'):
            for sh in ('straight', 'inner_left', 'inner_right', 'outer_left', 'outer_right'):
                y = fi * 90; m = id + '_stairs' + ('' if sh == 'straight' else '_' + sh[:5])
                if h == 'bottom':
                    if sh.endswith('left'): y += 270
                    x = 0
                else:
                    x = 180
                    if sh.endswith('right'): y += 90
                v['facing=%s,half=%s,shape=%s' % (f, h, sh)] = ref(m, x, y % 360, lock=bool(x or y % 360))
    STATES[id + '_stairs'] = {'variants': v}
    reg(id + '_stairs', 'stairs', 0, sound)

# ------------------------------------------------------------------ textures
def tex_composites():
    def comp(name, col, style, hi=1.08):
        t = T(name, col, .010, .018)
        if style == 'plain': t.panel(hi=hi)
        elif style == 'tile':
            for a in (0, 32):
                for b in (0, 32): t.mul(a, b, a + 32, b + 32, 1 + t.r.uniform(-.025, .025)).panel(a, b, a + 32, b + 32, .74, hi, .92)
        elif style == 'panel':
            t.panel(hi=hi); t.inset(7, 7, 57, 57, .955); t.panel(9, 9, 56, 56, .8, 1.06, .92); t.bolts(3)
            t.inset(24, 48, 40, 51, .55)
        elif style == 'rib':
            for x in range(0, S, 8): t.mul(x, 0, x + 1, S, .66).mul(x + 1, 0, x + 3, S, hi).mul(x + 6, 0, x + 8, S, .88)
        t.wear(.05, 6); return t.save()
    for n, c in (('ivory', IVORY), ('titanium', TITAN)):
        for st in ('plain', 'tile', 'panel', 'rib'): comp(n + ('' if st == 'plain' else '_' + st), c, st, 1.08 if n == 'ivory' else 1.5)
    t = T('alu', ALU, 0, .02).brush(.05); t.panel(hi=1.14); t.save()
    t = T('alu_panel', ALU * .96, 0, .02).brush(.045, 1); t.panel(); t.inset(6, 6, 58, 58, .9); t.panel(8, 8, 57, 57, .7); t.bolts(2); t.save()
    t = T('hull', IVORY * .93, .012, .03); t.panel()
    for x0, y0, x1, y1 in ((0, 0, 40, 24), (40, 0, 64, 40), (0, 24, 24, 64), (24, 40, 64, 64), (24, 24, 40, 40)):
        t.mul(x0, y0, x1, y1, 1 + t.r.uniform(-.07, .05)).panel(x0, y0, x1, y1, .7, 1.05, .93)
    t.save()
    t = T('hull_dark', TITAN * 1.25, .02, .04)
    for x0, y0, x1, y1 in ((0, 0, 24, 40), (24, 0, 64, 20), (24, 20, 48, 64), (48, 20, 64, 64), (0, 40, 24, 64)):
        t.mul(x0, y0, x1, y1, 1 + t.r.uniform(-.15, .2)).panel(x0, y0, x1, y1, .55, 1.5, .8)
    t.save()
    # brushed duct plating
    t = T('duct', ALU * .92, 0, .02).brush(.05, 1)
    for y in (0, 32): t.mul(0, y, S, y + 2, .55).mul(0, y + 2, S, y + 5, 1.18).mul(0, y + 28, S, y + 32, .8)
    for x in (6, 22, 38, 54):
        for y in (3, 35): t.bolt(x, y)
    t.save()
    t = T('duct_in', ALU * .42, .02, .04).brush(.05); t.panel(seam=.5, hi=1.2); t.save()
    t = T('rubber', hexc(0x2B2D34), .03, .02)
    for y in range(0, S, 8):
        for x in range(0, S, 8):
            o = (y // 8 % 2) * 4; t.mul((x + o) % S, y + 2, (x + o) % S + 3, y + 5, 1.45)
    t.panel(seam=.6, hi=1.3); t.save()
    t = T('hazard', hexc(0xE8B818), .02, .03); yy, xx = np.mgrid[0:S, 0:S]
    m = ((xx + yy) // 16 % 2).astype(bool); t.p[m, :3] = TITAN * 1.1; t.panel(); t.wear(.3, 14); t.save()
    # machine greeble
    t = T('greeble', TITAN * 1.55, .02, .03)
    for _ in range(13):
        x, y = t.r.integers(0, 14, 2) * 4; w, h = t.r.integers(2, 6, 2) * 4
        t.mul(x, y, min(S, x + w), min(S, y + h), t.r.uniform(.75, 1.3)).panel(x, y, min(S, x + w), min(S, y + h), .5, 1.45, .75)
    for x in (10, 14, 18): t.inset(x, 40, x + 2, 56, .4)
    t.save()
    for n, c in (('wood', WOOD), ('wood_dark', WOOD2)):
        t = T(n, c, .02, .04)
        for i, y in enumerate(range(0, S, 16)):
            g = t.r.uniform(-1, 1, (16, 1)) * .06 + noise(t.r, 5)[:16] * .06
            t.p[y:y + 16, :, :3] *= (1 + g + t.r.uniform(-.08, .08))[..., None]
            t.mul(0, y + 15, S, y + 16, .55).mul(0, y, S, y + 1, 1.12)
            x = int(t.r.integers(0, S)); t.mul(x, y, x + 1, y + 16, .6)
        t.save()
    t = T('fabric', hexc(0x8A8C96), .06, .02); t.save()
    t = T('black_glass', hexc(0x0B1020), 0, 0)
    yy, xx = np.mgrid[0:S, 0:S]; t.p[..., :3] += (np.clip(1 - np.abs((xx + yy) - 50) / 9, 0, 1) * .05)[..., None]; t.save()

def tex_rooms():
    yy, xx = np.mgrid[0:S, 0:S]
    for r, (ac, wall, wall2, fl, fl2, sofa, scr) in ROOMS.items():
        g = GLOW[r]
        t = T('wall_' + r, hexc(wall), .010, .02)
        for a in (0, 32):
            for b in (0, 32): t.mul(a, b, a + 32, b + 32, 1 + t.r.uniform(-.03, .03))
        t.panel(0, 0, 64, 32, .72).panel(0, 32, 32, 64, .72).panel(32, 32, 64, 64, .72).wear(.05, 5); t.save()
        t = T('panel_' + r, hexc(wall2), .012, .025); t.panel(hi=1.16); t.inset(5, 5, 59, 59, .9); t.panel(8, 8, 57, 57, .7, 1.12, .88)
        t.bolts(2); t.inset(14, 46, 34, 48, .5).inset(14, 50, 28, 52, .5); t.rect(44, 46, 50, 52, mix(g, TITAN, .3)); t.save()
        # polished resin: broad tile, faint veins, soft gloss
        for nm, c, two in (('floor_' + r, fl, 0), ('floor2_' + r, fl2, 1)):
            t = T(nm, hexc(c), .006, .025)
            v = np.abs(noise(t.r, 3) + .5 * noise(t.r, 7)); t.p[..., :3] *= (1 + .07 * np.exp(-(v / .05) ** 2))[..., None]
            t.p[..., :3] *= (1 + .035 * np.cos((xx - yy) / S * 2 * np.pi))[..., None]
            if two:
                for a in (0, 32):
                    for b in (0, 32): t.mul(a, b, a + 32, b + 32, 1.05 if (a + b) % 64 == 0 else .95).panel(a, b, a + 32, b + 32, .8, 1.08, .95)
            t.mul(0, 63, S, S, .74).mul(63, 0, S, S, .74).mul(0, 0, S, 1, 1.13).mul(0, 0, 1, S, 1.13); t.save()
        # glowing floor inlay
        t = T('inlay_' + r, mix(TITAN, g, .16), .01, .02); t.panel(hi=1.3); t.inset(5, 5, 59, 59, .7); t.save()
        e = empty('inlay_%s_e' % r); glowbar(e, 7, 7, 57, 57, g * .92, .35); e.p[30:34, 7:57, :3] *= .8; e.p[7:57, 30:34, :3] *= .8; e.save()
        # wall light bar, vertical
        t = T('strip_' + r, mix(hexc(wall), TITAN, .35), .01, .02); t.panel(hi=1.2); t.inset(18, 0, 46, 64, .5); t.save()
        e = empty('strip_%s_e' % r); glowbar(e, 21, 0, 43, 64, g, .8); e.p[0, 21:43, :3] = e.p[63, 21:43, :3] = e.p[32, 21:43, :3]
        for y in range(64): e.p[y, 21:43, :3] = e.p[32, 21:43, :3]
        e.p[0:1, 21:43, :3] *= .8; e.save()
        n = T('neon_' + r, g, 0, 0); glowbar(n, 0, 0, 64, 64, mix(g, [1, 1, 1], .22), .5); n.save()
        t = T('cushion_' + r, hexc(sofa), .05, .03); t.panel(seam=.6, hi=1.14, lo=.85, b=2); t.mul(31, 2, 32, 62, .84); t.save()
        t = T('rug_' + r, hexc(sofa) * .72, .08, .03)
        for k in range(0, S, 8):
            for j in range(0, S, 8):
                if (k // 8 + j // 8) % 2: t.mul(k, j, k + 8, j + 8, 1.13)
                if (k // 8 * 3 + j // 8 * 5) % 7 == 0: t.rect(k + 2, j + 2, k + 6, j + 6, g * .8, .45)
        t.save()
        # hanging banner with the ringed planet emblem
        t = T('banner_' + r, hexc(sofa) * .85, .04, .02); t.rect(0, 0, 3, 64, g).rect(61, 0, 64, 64, g); t.save()
        t = T('banner_%s_low' % r, hexc(sofa) * .85, .04, .02); t.rect(0, 0, 3, 64, g).rect(61, 0, 64, 64, g)
        d = np.hypot(xx - 31.5, yy - 26); t.p[(d < 12)] = [*mix(g, [1, 1, 1], .55), 1]
        q = ((xx - 31.5) * .86 + (yy - 26) * -.5) / 21; w = ((xx - 31.5) * .5 + (yy - 26) * .86) / 6; e = np.hypot(q, w)
        t.p[(np.abs(e - 1) < .16) & ~((d < 12) & (w < 0))] = [*mix(g, [1, 1, 1], .85), 1]
        cut = yy > 50 + np.abs(xx - 31.5) * -.36 + 12; t.p[cut] = 0; ed = (yy > 47 + 12 - np.abs(xx - 31.5) * .36) & ~cut; t.p[ed] = [*g, 1]; t.save()
        screen('screen_' + r, g, scr, r)

def screen(name, g, style, key):
    F = 8; yy, xx = np.mgrid[0:S, 0:S]; frames = []; r = rng(name)
    bg = mix(hexc(0x050A16), g, .07); dim = mix(bg, g, .38); hot = mix(g, [1, 1, 1], .35)
    seeds = r.uniform(0, 1, 64)
    for f in range(F):
        p = np.ones((S, S, 4)); p[..., :3] = bg; ph = f / F * 2 * np.pi
        p[::8, :, :3] = mix(bg, g, .10); p[:, ::8, :3] = mix(bg, g, .10)
        def R(x0, y0, x1, y1, c): p[int(y0):int(y1), int(x0):int(x1), :3] = c
        if style == 'wave':
            for k, (a, w, c) in enumerate(((13, 2, hot), (8, 3, g), (5, 5, dim))):
                y = 30 + a * np.sin(xx[0] / S * 2 * np.pi * w + ph * (1 + k % 2)) ; p[np.abs(yy - y) < (1.6 if k == 0 else 1), :3] = c
            R(4, 54, 60, 55, dim); R(6 + f * 6, 52, 10 + f * 6, 57, hot)
        elif style in ('map', 'orbit'):
            cx, cy = 32, 30
            for i, rr in enumerate((8, 15, 23)):
                e = np.hypot((xx - cx), (yy - cy) * 1.7); p[np.abs(e - rr) < .8, :3] = dim if i else g
                a = ph * (1 if i % 2 else -1) + i * 2; x, y = cx + rr * math.cos(a), cy + rr / 1.7 * math.sin(a); p[np.hypot(xx - x, yy - y) < 2.4, :3] = hot
            p[np.hypot(xx - cx, yy - cy) < 4, :3] = g
            for i in range(4): R(4, 48 + i * 4, 10 + seeds[i] * 26, 49 + i * 4, dim)
        elif style == 'mole':
            pts = [(32 + 17 * math.cos(ph / 8 + i * 1.047), 28 + 13 * math.sin(ph / 8 + i * 1.047)) for i in range(6)]
            for i in range(6):
                (x0, y0), (x1, y1) = pts[i], pts[(i + 1) % 6]
                for q in np.linspace(0, 1, 40): R(x0 + (x1 - x0) * q, y0 + (y1 - y0) * q, x0 + (x1 - x0) * q + 1, y0 + (y1 - y0) * q + 1, dim)
            for i, (x, y) in enumerate(pts): p[np.hypot(xx - x, yy - y) < 3.5, :3] = hot if i % 2 else g
            for i in range(3): R(6, 50 + i * 4, 10 + (seeds[i] * .6 + .4 * abs(math.sin(ph / 2 + i))) * 46, 52 + i * 4, g if i else hot)
        elif style == 'ecg':
            for row in (0, 1):
                x = xx[0]; u = (x / 32 + row * .37) % 1; y = 18 + row * 24 - 11 * np.exp(-((u - .5) / .035) ** 2) + 6 * np.exp(-((u - .58) / .03) ** 2) - 2.5 * np.exp(-((u - .28) / .06) ** 2)
                on = ((x / S - f / F) % 1) > .12; p[(np.abs(yy - y) < 1.4) & on[None], :3] = hot if row == 0 else g
            R(6, 54, 6 + 8, 58, hot if f % 4 < 2 else dim); R(18, 55, 56, 57, dim)
        elif style == 'gauge':
            for i, cx in enumerate((17, 47)):
                d = np.hypot(xx - cx, yy - 22); an = np.arctan2(yy - 22, xx - cx); p[(np.abs(d - 12) < 1.5) & ~((an > .8) & (an < 2.3)), :3] = g
                a = -2.4 + (i + .5) + .5 * math.sin(ph + i); 
                for q in range(10): R(cx + q * math.cos(a), 22 + q * math.sin(a), cx + q * math.cos(a) + 2, 22 + q * math.sin(a) + 2, hot)
            for i in range(9): h = 4 + 12 * abs(math.sin(ph / 2 + i * .7)); R(6 + i * 6, 60 - h, 10 + i * 6, 60, g if i % 3 else hot)
        elif style == 'radial':
            d = np.hypot(xx - 32, yy - 31); a = np.arctan2(yy - 31, xx - 32)
            for i, rr in enumerate((9, 16, 23)): p[(np.abs(d - rr) < 2) & (np.sin(a * (3 + i) + ph * (1 if i % 2 else -1)) > -.3), :3] = (hot, g, dim)[i]
            p[d < 4, :3] = hot
        elif style == 'flow':
            for i in range(4):
                y = 9 + i * 13; R(4, y, 60, y + 5, mix(bg, g, .22)); w = 14 + seeds[i] * 34; R(4, y, 4 + w, y + 5, g if i % 2 else dim)
                x = 4 + (w * ((f / F + seeds[i + 5]) % 1)); R(x, y, min(60, x + 4), y + 5, hot)
        elif style in ('list', 'menu', 'crate'):
            for i in range(6):
                y = 6 + i * 9; R(6, y, 11, y + 5, hot if (i + f // 2) % 6 == 0 else g); R(15, y, 18 + seeds[i] * 22, y + 2, g); R(15, y + 3, 17 + seeds[i + 9] * 30, y + 4, dim); R(50, y, 58, y + 4, dim if i % 2 else g)
            if style == 'crate': R(0, 60, 64, 63, g); [R(x, 60, x + 4, 63, bg) for x in range(f, S, 8)]
        elif style == 'leaf':
            for i in range(8): h = 8 + 26 * seeds[i] + 3 * math.sin(ph + i); R(6 + i * 7, 46 - h, 7 + i * 7, 46, dim); p[np.hypot(xx - 6.5 - i * 7, (yy - 46 + h) * .7) < 2.6, :3] = g if i % 2 else hot
            R(4, 47, 60, 48, g); [R(6 + i * 12, 53, 14 + i * 12, 57, hot if (i + f // 2) % 4 == 0 else dim) for i in range(4)]
        elif style == 'eq':
            for i in range(10):
                n = int(3 + 9 * abs(math.sin(ph * (1 + i % 2) / 2 + seeds[i] * 6)))
                for j in range(n): R(4 + i * 6, 54 - j * 4, 8 + i * 6, 57 - j * 4, mix(g, hexc(0xFF5CE0), j / 12))
        p[:, :, :3] *= np.where(yy % 2 == 0, 1, .88)[..., None]
        frames.append(p)
    TEX[name] = (frames, 5, False)

def tex_lights():
    for n, c, k in (('lamp_warm', hexc(0xFFD9A8), .6), ('lamp_cool', hexc(0xCFEFFF), .6)):
        t = T(n, IVORY * .8, .01, .02); t.panel(); t.inset(4, 4, 60, 60, .6); t.save()
        e = empty(n + '_e'); glowbar(e, 6, 6, 58, 58, c, k)
        for x in (22, 41): e.p[6:58, x:x + 1, :3] *= .82
        for y in (22, 41): e.p[y:y + 1, 6:58, :3] *= .82
        e.save()
    t = T('neon_warm', WARM, 0, 0); glowbar(t, 0, 0, 64, 64, hexc(0xFFD9A0), .6); t.save()
    t = T('paper', hexc(0xFFE2B4), .01, .01); glowbar(t, 0, 0, 64, 64, hexc(0xFFC27A), .7)
    for x in (0, 20, 21, 42, 43, 63): t.rect(x, 0, x + 1, 64, WOOD * .8)
    for y in (0, 31, 32, 63): t.rect(0, y, 64, y + 1, WOOD * .8)
    t.save()

def tex_glass():
    yy, xx = np.mgrid[0:S, 0:S]
    def gl(n, c, a, streak=.10, frost=0):
        t = T(n, c, 0, 0, a); d = (xx + yy) % S
        t.p[..., 3] += streak * np.exp(-((d - 20) / 5) ** 2) + streak * .7 * np.exp(-((d - 34) / 2.5) ** 2)
        if frost: t.p[..., 3] += frost * noise(t.r, 8) * .5 + t.r.uniform(-.03, .03, (S, S))
        t.p[..., 3] = np.clip(t.p[..., 3], 0, 1); t.save()
    gl('glass', hexc(0x9FD0FF), .05, .06); gl('glass_frost', hexc(0xDCEBF5), .62, .06, .12); gl('glass_rail', hexc(0x7FE6F5), .24, .12)
    for r in ('lab', 'medical', 'life', 'waste', 'reactor', 'lounge', 'hydro', 'cafeteria'): gl('glass_' + r, GLOW[r], .30, .12)
    frames = []
    for f in range(16):
        p = np.ones((S, S, 4)); ph = f / 16 * 2 * np.pi
        c = .5 + .25 * np.sin(xx / S * 4 * np.pi + ph + 1.3 * np.sin(yy / S * 2 * np.pi)) + .25 * np.sin(yy / S * 4 * np.pi - ph + 1.1 * np.sin(xx / S * 4 * np.pi))
        p[..., :3] = mix(hexc(0x1B4FC4), hexc(0x4FC8FF), .5)[None, None] * (.75 + .5 * c[..., None] ** 2); p[..., 3] = .34 + .16 * c ** 3; frames.append(p)
    TEX['water'] = (frames, 3, True)
    for r in ('lab', 'medical', 'life', 'waste', 'reactor'):
        fr = []
        q = rng('liq' + r); bx, by, bs = q.uniform(4, 60, 12), q.uniform(0, 1, 12), q.uniform(1, 3, 12)
        for f in range(12):
            t = T('liquid_' + r, GLOW[r] * .72, 0, .05); t.p[..., :3] *= (np.linspace(1.15, .85, S))[:, None, None]
            for i in range(12):
                y = (64 * (by[i] - f / 12 * (1 + i % 2))) % 64; d = np.hypot(xx - bx[i], (yy - y + 32) % 64 - 32); t.p[d < bs[i], :3] = mix(GLOW[r], [1, 1, 1], .55)
            fr.append(t.p)
        TEX['liquid_' + r] = (fr, 3, False)

def tex_plants():
    def leaves(n, cols, dens=230, size=(3, 7), hole=True):
        t = empty(n) if hole else T(n, hexc(cols[0]) * .45, .05, .1); r = t.r
        for i in range(dens):
            c = hexc(cols[int(r.integers(0, len(cols)))]) * (.42 + .68 * i / dens); x, y = r.integers(0, S, 2); w, h = r.integers(*size, 2)
            for dy in range(h):
                sh = abs(dy - h / 2) > h / 2 - 1
                for dx in range(w - (1 if sh else 0)): t.p[(y + dy) % S, (x + dx) % S] = [*(c * (1.18 if dy == 0 or dx == 0 else (.8 if dy == h - 1 else 1))), 1]
        t.p[..., :3] = np.clip(t.p[..., :3], 0, 1); t.save()
    leaves('leaves_green', (0x4E9A2E, 0x6DB53A, 0x3B7F2A, 0x86C545)); leaves('leaves_deep', (0x23754A, 0x2F8F58, 0x1C5F40, 0x46A868))
    leaves('leaves_magenta', (0xD94FC4, 0xF07ADB, 0xB23AA8, 0xFF9CE8)); leaves('leaves_violet', (0x7A4FE0, 0x9A74FF, 0x5C39B8, 0xC3A6FF)); leaves('leaves_amber', (0xE08A2E, 0xF2B046, 0xC26A20, 0xFFD070))
    leaves('moss', (0x3D7F33, 0x4F9A3C, 0x2F6A2C), 330, (2, 5), False)
    t = T('soil', hexc(0x3A2A22), .12, .1); t.save()
    t = T('bark', hexc(0x5A3D2B), .05, .06)
    for x in range(0, S, 7): t.mul(x, 0, x + 2, S, .7); y = int(t.r.integers(0, 50)); t.mul(x, y, x + 5, y + 8, 1.2)
    t.save()
    t = T('bark_end', hexc(0x8A6242), .05, .06); yy, xx = np.mgrid[0:S, 0:S]; d = np.maximum(abs(xx - 31.5), abs(yy - 31.5)); t.p[(d.astype(int) % 6) < 2, :3] *= .78; t.p[d > 28, :3] = hexc(0x5A3D2B); t.save()
    def sprite(n, fn): t = empty(n); fn(t); t.p[..., :3] = np.clip(t.p[..., :3], 0, 1); t.save()
    def blade(t, x, top, lean, c, w=2, y0=64):
        for y in range(y0 - 1, top, -1):
            q = (y0 - y) / (y0 - top); X = int(x + lean * q * q); t.rect(min(S, max(0, X)), y, min(S, max(0, X + max(1, int(w * (1 - q * .7) + .5)))), y + 1, c * (.6 + .55 * q), alpha=1)
    def grass(t):
        for i in range(26): blade(t, t.r.integers(3, 60), int(t.r.integers(18, 48)), t.r.uniform(-14, 14), hexc((0x5CAF3C, 0x3F8F35, 0x7CC94C)[i % 3]), 3)
    sprite('fern', grass)
    def flower(c):
        def fn(t):
            for i in range(10): blade(t, t.r.integers(6, 58), int(t.r.integers(36, 52)), t.r.uniform(-8, 8), hexc(0x3F8F35), 3)
            for i in range(7):
                x, y = int(t.r.integers(10, 52)), int(t.r.integers(10, 36)); blade(t, x, y, 0, hexc(0x4C9A3A), 2)
                for dx, dy in ((-4, 0), (3, 0), (0, -4), (0, 3)): t.rect(x + dx - 1, y + dy - 1, x + dx + 3, y + dy + 3, hexc(c) * t.r.uniform(.8, 1.1), alpha=1)
                t.rect(x, y, x + 2, y + 2, hexc(0xFFE27A), alpha=1)
        return fn
    for n, c in (('magenta', 0xF070DC), ('violet', 0x9A74FF), ('amber', 0xFFB040), ('white', 0xF2F0FF)): sprite('flower_' + n, flower(c))
    def vine(low):
        def fn(t):
            for x in range(3, 62, 6):
                L = 64 if not low else int(t.r.integers(18, 62)); t.rect(x + 1, 0, x + 2, L, hexc(0x2F6A2C), alpha=1)
                for y in range(int(t.r.integers(0, 4)), L - 3, 5):
                    s = int(t.r.integers(-3, 2)); c = hexc((0x4E9A2E, 0x6DB53A, 0x3B7F2A)[int(t.r.integers(0, 3))]); t.rect(max(0, x + s), y, x + s + 5, y + 4, c * t.r.uniform(.75, 1.1), alpha=1); t.rect(max(0, x + s), y, x + s + 5, y + 1, c * 1.25, alpha=1)
        return fn
    sprite('vine', vine(False)); sprite('vine_low', vine(True))
    def crop(t):
        for i in range(5):
            x = 7 + i * 12; blade(t, x, 20, 0, hexc(0x4C9A3A), 2)
            for k in range(5): y = 24 + k * 8; t.rect(max(0, x - 5 + k % 2 * 6), y, x + 1 + k % 2 * 6, y + 4, hexc(0x58B840) * t.r.uniform(.8, 1.1), alpha=1)
            for k in range(2): y = 30 + k * 13; t.rect(x - 3 + k * 5, y, x + 1 + k * 5, y + 5, hexc((0xE8453A, 0xF2A63A)[i % 2]), alpha=1)
    sprite('crop', crop)

def tex_props():
    yy, xx = np.mgrid[0:S, 0:S]
    # containers: top and bottom halves so a two-high box reads as one unit
    for n, c in (('yellow', 0xD9A514), ('white', 0xC9CCD2), ('teal', 0x1E8E93), ('rust', 0xB4532A)):
        for half in 'tb':
            for door in (0, 1):
                t = T('container_%s_%s%s' % (n, 'd' if door else '', half), hexc(c), .015, .03)
                if door:
                    t.panel(0, 0, 32, 64, .6).panel(32, 0, 64, 64, .6)
                    for x in (10, 20, 42, 52): t.rect(x, 0, x + 3, 64, ALU * .8).mul(x, 0, x + 1, 64, 1.25)
                    if half == 'b': t.rect(18, 6, 26, 9, ALU).rect(38, 6, 46, 9, ALU)
                else:
                    for x in range(0, S, 8): t.mul(x, 0, x + 3, S, 1.10).mul(x + 3, 0, x + 4, S, .72).mul(x + 4, 0, x + 7, S, .88).mul(x + 7, 0, x + 8, S, 1.2)
                if half == 't': t.rect(0, 0, 64, 6, hexc(c) * .55).mul(0, 0, 64, 1, 1.6).mul(0, 5, 64, 6, .6)
                else: t.rect(0, 57, 64, 64, hexc(c) * .5).mul(0, 57, 64, 58, 1.5)
                t.wear(.2, 10); t.save()
        t = T('container_%s_top' % n, hexc(c) * .9, .015, .03)
        for y in range(0, S, 16): t.mul(0, y, S, y + 2, .75).mul(0, y + 2, S, y + 4, 1.12)
        t.save()
    t = T('crate', hexc(0x5A6070), .02, .03); t.panel(b=2, hi=1.25); t.inset(8, 8, 56, 56, .82); t.panel(10, 10, 55, 55, .6); t.rect(12, 28, 52, 36, hexc(0xD9A514)).bolts(3); t.inset(26, 14, 38, 18, .4); t.save()
    t = T('locker', ALU * .82, .01, .02).brush(.03, 1); t.panel(b=2)
    for y in range(8, 22, 4): t.inset(16, y, 48, y + 2, .45)
    t.inset(48, 34, 53, 46, .5); t.save()
    t = T('locker_low', ALU * .82, .01, .02).brush(.03, 1); t.panel(b=2); t.inset(8, 8, 56, 56, .94); t.save()
    t = T('drawer', IVORY * .92, .01, .02)
    for y in (0, 21, 42): t.panel(0, y, 64, y + (21 if y < 42 else 22), .6); t.rect(22, y + 6, 42, y + 9, TITAN * 1.4)
    t.save()
    t = T('rack', TITAN * .9, .02, .02); t.panel(hi=1.5)
    for y in range(4, 60, 8): t.rect(5, y, 59, y + 6, TITAN * 1.6).mul(5, y, 59, y + 1, 1.4).mul(5, y + 5, 59, y + 6, .6)
    t.save()
    for r in ROOMS:
        fr = []; q = rng('rack' + r); k = q.uniform(0, 1, (7, 12))
        for f in range(6):
            e = empty('rack_%s_e' % r)
            for i, y in enumerate(range(4, 60, 8)):
                e.rect(8, y + 2, 26, y + 4, GLOW[r] * .85, alpha=1)
                for j in range(8):
                    if (k[i, j] + f / 6) % 1 > .45: e.rect(32 + j * 3, y + 2, 34 + j * 3, y + 4, mix(GLOW[r], [1, 1, 1], .5) if j % 3 else WARM, alpha=1)
            fr.append(e.p)
        TEX['rack_%s_e' % r] = (fr, 6, False)
    # keyboard/console top
    t = T('keys', TITAN * 1.15, .01, .02); t.panel(hi=1.5)
    for y in range(8, 36, 7):
        for x in range(6, 56, 6): t.rect(x, y, x + 5, y + 5, TITAN * 2.1).mul(x, y, x + 5, y + 1, 1.35)
    t.save()
    for r in ROOMS:
        e = empty('keys_%s_e' % r); q = e.r
        for y in range(8, 36, 7):
            for x in range(6, 56, 6):
                if q.uniform() < .28: e.rect(x + 1, y + 1, x + 4, y + 4, mix(GLOW[r], [1, 1, 1], .25), alpha=1)
        e.rect(6, 44, 34, 56, GLOW[r] * .6, alpha=1); e.rect(8, 46, 32, 48, mix(GLOW[r], [1, 1, 1], .5), alpha=1); e.rect(8, 51, 24, 53, GLOW[r], alpha=1); e.rect(40, 44, 46, 50, hexc(0xFFB347), alpha=1); e.rect(50, 44, 56, 50, GLOW[r], alpha=1); e.save()
    t = T('stove_top', hexc(0x17181E), .02, .02); t.panel(hi=1.7)
    for cx, cy in ((17, 17), (47, 17), (17, 47), (47, 47)):
        d = np.hypot(xx - cx, yy - cy); t.p[np.abs(d - 11) < 1, :3] = ALU * .5
    t.save()
    fr = []
    for f in range(12):
        e = empty('stove_top_e'); k = .55 + .45 * math.sin(f / 12 * 2 * math.pi)
        for cx, cy in ((17, 17), (47, 17), (17, 47), (47, 47)):
            d = np.hypot(xx - cx, yy - cy); m = (d < 10) & (d.astype(int) % 3 < 2); e.p[m] = [*mix(hexc(0x7A1406), hexc(0xFF7A2A), k), 1]
        fr.append(e.p)
    TEX['stove_top_e'] = (fr, 8, True)
    t = T('oven', IVORY * .85, .01, .02); t.panel(b=2); t.inset(8, 20, 56, 54, .12); t.rect(10, 12, 54, 15, ALU); [t.rect(x, 4, x + 4, 8, TITAN * 2) for x in (12, 22, 32, 42)]; t.save()
    t = T('fridge', ALU * 1.05, 0, .02).brush(.03, 1); t.panel(b=2); t.rect(52, 14, 55, 50, TITAN * 1.6); t.save()
    t = T('basin', ALU * .7, 0, .02).brush(.04); t.panel(); t.inset(10, 10, 54, 54, .6); t.p[np.hypot(xx - 32, yy - 32) < 4, :3] = TITAN; t.save()
    t = T('bottles', hexc(0x2A1C1A), .03, .03); t.rect(0, 28, 64, 32, WOOD).rect(0, 60, 64, 64, WOOD); q = t.r
    for y0 in (28, 60):
        for x in range(3, 60, 7):
            c = hexc((0xFFA24F, 0xE8453A, 0x3BEB7C, 0x5AB4FF, 0xFFE27A, 0xD96BFF)[int(q.integers(0, 6))]) * .85; h = int(q.integers(12, 20)); t.rect(x, y0 - h, x + 5, y0, c).mul(x, y0 - h, x + 1, y0, 1.5).rect(x + 1, y0 - h - 5, x + 4, y0 - h, c * .8)
    t.save()
    t = T('books', hexc(0x2A2430), .03, .03); t.rect(0, 28, 64, 32, IVORY * .8).rect(0, 60, 64, 64, IVORY * .8); q = t.r
    for y0 in (28, 60):
        x = 2
        while x < 58:
            w, h = int(q.integers(3, 7)), int(q.integers(14, 24)); c = hexc((0x7A66FF, 0x3B6BD8, 0xC24A7A, 0xD9A514, 0x2FA88A, 0xE4DAD0)[int(q.integers(0, 6))]) * .75; t.rect(x, y0 - h, x + w, y0, c).mul(x, y0 - h, x + 1, y0, 1.4).rect(x + 1, y0 - h + 3, x + w - 1, y0 - h + 5, c * 1.5); x += w + 1
    t.save()
    t = T('sheet', hexc(0xE6F2EE), .02, .02); t.rect(0, 40, 64, 64, hexc(0x4FC9AB)).mul(0, 40, 64, 42, 1.2); t.save()
    # marquee and arcade fronts
    for n, c, c2 in (('pink', 0xFF4FC8, 0x5AE6FF), ('lime', 0xAEFF32, 0xFF7A1F)):
        t = T('arcade_%s' % n, hexc(0x1C1830), .02, .03); a, b = hexc(c), hexc(c2)
        for i in range(-64, 64, 16): m = (xx + yy * .6 + i) % 64; t.p[m < 5, :3] = a * .9; t.p[(m > 8) & (m < 11), :3] = b * .9
        t.panel(); t.save(); fr = []
        for f in range(8):
            p = np.ones((S, S, 4)); p[..., :3] = hexc(0x07060F)
            for k in range(5): x = 6 + k * 11 + (f % 4) * 2; y = 10 + (k % 2) * 8; p[y:y + 5, x % 58:x % 58 + 6, :3] = a
            p[54:58, 20 + abs(f - 4) * 5:30 + abs(f - 4) * 5, :3] = b; p[50 - f * 5:53 - f * 5, 32:34, :3] = 1; p[2:4, 4:26, :3] = b; fr.append(p)
        TEX['arcade_%s_screen' % n] = (fr, 5, False)
        t = T('marquee_%s' % n, a, 0, 0); t.panel(); t.rect(6, 6, 58, 58, hexc(0x120E20)); [t.rect(x, 20 + (x // 6 % 3) * 6, x + 4, 30 + (x // 6 % 3) * 6, (a, b)[x // 6 % 2]) for x in range(10, 54, 6)]; t.save()
    fr = []
    for f in range(8):
        t = T('dance_e', grain=0, blotch=0)
        for i in range(2):
            for j in range(2):
                h = (i * 3 + j * 5 + f) % 8; c = hexc((0x7A66FF, 0xFF4FC8, 0x35E6FF, 0x3A2C86, 0xAE5CFF, 0x2F7BFF, 0xFF7AD8, 0x4A34C4)[h]); glowbar(t, i * 32 + 2, j * 32 + 2, i * 32 + 30, j * 32 + 30, c * .8, .4)
        for k in (0, 1, 30, 31, 32, 33, 62, 63): t.p[k, :, :3] = t.p[:, k, :3] = hexc(0x14102A)
        fr.append(t.p)
    TEX['dance_e'] = (fr, 10, True)
    # conveyor belt runs toward north (-v)
    fr = []
    for f in range(8):
        t = T('belt', hexc(0x2A2C33), .03, .02)
        for y in range(0, S, 16): yy0 = (y - f * 2) % S; t.p[yy0:yy0 + 3, 6:58, :3] *= 1.9
        for y in range(0, S, 32):
            for k in range(8): y1 = (y + 8 + k - f * 2) % S; t.p[y1, 32 - k - 2:32 - k + 2, :3] = t.p[y1, 32 + k - 2:32 + k + 2, :3] = GLOW['waste'] * .8
        t.rect(0, 0, 5, 64, hexc(0xE8B818) * .9).rect(59, 0, 64, 64, hexc(0xE8B818) * .9); fr.append(t.p)
    TEX['belt'] = (fr, 1, False)
    # floor grating (cutout) and vent louvres
    t = T('catwalk', ALU * .62, .02, .02); m = ((xx % 16 > 4) & (yy % 8 > 2)); t.p[m] = 0; t.p[(yy % 8 == 0) & ~m, :3] *= 1.3; t.rect(0, 0, 64, 3, ALU * .8).rect(0, 61, 64, 64, ALU * .5); t.save()
    for n, edge in (('vent_core', ''), ('vent_n', 'n'), ('vent_nw', 'nw')):
        t = T(n, hexc(0x15161C), .02, .02)
        for y in range(0, S, 8): t.rect(0, y, 64, y + 4, ALU * .55).mul(0, y, 64, y + 1, 1.4).mul(0, y + 3, 64, y + 4, .6)
        for x in (31,): t.rect(x, 0, x + 3, 64, ALU * .5)
        if 'n' in edge: t.rect(0, 0, 64, 14, TITAN * 1.7).mul(0, 0, 64, 2, 1.4).mul(0, 12, 64, 14, .5); [t.bolt(x, 5) for x in (14, 44)]
        if 'w' in edge: t.rect(0, 0, 14, 64, TITAN * 1.7).mul(0, 0, 2, 64, 1.4).mul(12, 14, 14, 64, .5); t.bolt(5, 5)
        t.save()
    t = T('slat', ALU * .55, 0, .02).brush(.05); t.panel(hi=1.4); t.save()
    # coolant, scorch, warning
    fr = []
    for f in range(12):
        t = T('coolant', hexc(0x3A353F), .01, .03); c = .5 + .5 * np.sin(xx / S * 4 * np.pi + f / 12 * 2 * np.pi + 2 * np.sin(yy / S * 2 * np.pi)); t.p[..., :3] = mix(t.p[..., :3], hexc(0x6FE8FF), .42) + (c ** 5)[..., None] * .35; t.p = np.clip(t.p, 0, 1); fr.append(t.p)
    TEX['coolant'] = (fr, 5, True)
    t = T('hotplate', hexc(0x2B2324), .03, .04); t.panel(hi=1.4)
    for y in range(6, 60, 9): t.inset(6, y, 58, y + 5, .5)
    t.save(); e = empty('hotplate_e'); [glowbar(e, 7, y + 1, 57, y + 4, hexc(0xFF5A1E), .5) for y in range(6, 60, 9)]; e.save()
    t = T('outline', hexc(0), 0, 0, 0)  # painted workstation bracket
    for a, b, c, d in ((3, 3, 20, 6), (3, 3, 6, 20), (44, 3, 61, 6), (58, 3, 61, 20), (3, 58, 20, 61), (3, 44, 6, 61), (44, 58, 61, 61), (58, 44, 61, 61)): t.rect(a, b, c, d, hexc(0xE8E4DA), .85, 1)
    t.save()
    t = T('white', [1, 1, 1], 0, 0); t.save()
    # arrow plates for the calibration pad (points north)
    t = T('pad', hexc(0x1B2A72), .01, .03); t.panel(hi=1.2); t.save()
    e = empty('pad_arrow_e'); w = [1, 1, 1]
    for k in range(18): e.rect(31 - k - 1, 10 + k, 33 + k, 11 + k, w, alpha=1)
    e.rect(24, 28, 40, 54, w, alpha=1); e.save()
    e = empty('pad_corner_e'); glowbar(e, 6, 6, 58, 14, GLOW['comms'], .6); glowbar(e, 6, 6, 14, 58, GLOW['comms'], .6); e.save()
    e = empty('pad_centre_e'); d = np.hypot(xx - 31.5, yy - 31.5); e.p[np.abs(d - 20) < 2] = [*CYAN, 1]; e.p[d < 5] = [1, 1, 1, 1]; e.save()

# ------------------------------------------------------------------ blocks
def make_blocks():
    for n in ('ivory', 'ivory_tile', 'ivory_panel', 'titanium', 'titanium_tile', 'titanium_panel', 'alu', 'alu_panel', 'hull', 'hull_dark', 'greeble', 'rubber', 'hazard'): cube(n)
    cube('duct', sound='copper'); cube('duct_in', sound='copper', light=0)
    for n in ('ivory_rib', 'titanium_rib'): axis(n, n, n[:-4])
    for n in ('wood', 'wood_dark'): cube(n, sound='wood')
    cube('moss', sound='grass'); cube('soil', sound='grass'); axis('bark', 'bark', 'bark_end', sound='wood')
    for n in ('lamp_warm', 'lamp_cool'): cube(n, light=15, ov=n + '_e', sound='glass')
    for n in ('ivory', 'titanium', 'alu'): slabstairs(n, n)
    slabstairs('wood', 'wood', 'wood'); slabstairs('hull', 'hull')
    for n, tx in (('glass_clear', 'glass'), ('glass_frost', 'glass_frost')): cube(n, tx, sound='glass', render='translucent', solid=False, glass=True)
    for r in ('lab', 'medical', 'life', 'waste', 'reactor', 'lounge', 'hydro', 'cafeteria'): cube('glass_' + r, sound='glass', render='translucent', solid=False, glass=True)
    cube('water_block', 'water', light=9, sound='glass', render='translucent', solid=False, glass=True)
    for n in ('green', 'deep', 'magenta', 'violet', 'amber'): cube('leaves_' + n, sound='grass', render='cutout_mipped', solid=False, leaves=True)
    cube('dance_floor', 'titanium', ov={'u': 'dance_e'}, light=8, sound='glass')
    cube('coolant', light=5, sound='slime', friction=.985); cube('hotplate', ov={'u': 'hotplate_e'}, light=9)
    cube('reactor_core', 'neon_reactor', light=15, glow=True, sound='glass')

    for r in ROOMS:
        cube('wall_' + r); slabstairs('wall_' + r, 'wall_' + r); cube('panel_' + r); cube('floor_' + r, sound='stone', turn=False); cube('floor2_' + r, sound='stone')
        cube('inlay_' + r, light=9, ov={'u': 'inlay_%s_e' % r, 'd': 'inlay_%s_e' % r, '*': None}, sound='glass')
        axis('strip_' + r, 'strip_' + r, 'strip_' + r, 13, 'strip_%s_e' % r, 'glass')
        cube('screen_' + r, light=7, glow=True, sound='glass')
        # bare neon tube lying along the top or bottom edge of the wall behind it (block faces away from the wall)
        for h, y in (('bottom', 0), ('top', 14)): model('neon_%s_%s' % (r, h), box(0, y, 14, 16, y + 2, 16, 'neon_' + r, glow=True, col=False))
        STATES['neon_' + r] = {'variants': {'facing=%s,half=%s' % (f, h): ref('neon_%s_%s' % (r, h), y=a) for f, a in FACE for h in ('bottom', 'top')}}
        reg('neon_' + r, 'neon', 8, 'glass', [])
        static('rug_' + r, box(0, 0, 0, 16, 1, 16, 'rug_' + r), sound='wool')
        for b in ('', '_low'): facing('banner_' + r + b, box(0, 0, 14.6, 16, 16, 15, 'banner_' + r + b, only='ns', col=False), render='cutout', shape=[], sound='wool')
        c, iv = 'cushion_' + r, 'ivory'
        facing('sofa_' + r, box(0, 0, 1, 16, 5, 16, iv) + box(0, 5, 1, 16, 9, 11, c) + box(0, 5, 11, 16, 16, 16, iv) + box(1, 8, 9, 15, 15, 11, c, rot=('x', -22.5, [8, 9, 11])), shape=[[0, 0, 1, 16, 9, 16], [0, 9, 11, 16, 16, 16]], sound='wool')
        facing('sofa_%s_corner' % r, box(0, 0, 0, 16, 5, 16, iv) + box(0, 5, 0, 11, 9, 11, c) + box(0, 5, 11, 16, 16, 16, iv) + box(11, 5, 0, 16, 16, 11, iv), sound='wool')
        facing('sofa_%s_arm' % r, box(0, 0, 0, 16, 5, 16, iv) + box(0, 5, 0, 16, 10, 16, iv) + box(2, 10, 2, 14, 11, 14, c), shape=[[0, 0, 0, 16, 10, 16]], sound='wool')
        # counter with dark stone top and an accent light line
        facing('counter_' + r, box(0, 0, 2, 16, 2, 16, 'titanium') + box(0, 2, 1, 16, 14, 16, 'wall_' + r) + box(0, 14, 0, 16, 16, 16, 'black_glass') + box(0, 11, .6, 16, 12, 1, 'neon_' + r, glow=True, col=False), light=4, shape=[[0, 0, 0, 16, 16, 16]])
        # sloped console: body, keyboard deck, upright display
        facing('console_' + r, box(0, 0, 3, 16, 9, 16, {'*': 'wall_' + r, 'n': 'panel_' + r}) + box(0, 9, 1, 16, 11, 16, {'u': 'keys', '*': 'titanium'}, fit='u', ov={'u': 'keys_%s_e' % r, '*': None})
               + box(1, 11, 11, 15, 16, 13, {'n': 'screen_' + r, '*': 'titanium'}, only='sewud') + box(1, 11, 10.9, 15, 16, 11, 'screen_' + r, only='n', glow=True, col=False), light=6, render='cutout_mipped', shape=[[0, 0, 1, 16, 11, 16], [1, 11, 11, 15, 16, 13]])
        facing('monitor_' + r, box(0, 1, 13, 16, 15, 16, 'titanium') + box(1, 2, 12.9, 15, 14, 13, 'screen_' + r, only='n', fit='n', glow=True, col=False), light=6)
        facing('rack_' + r, box(0, 0, 0, 16, 16, 16, {'n': 'rack', '*': 'titanium_panel'}, ov={'n': 'rack_%s_e' % r, '*': None}), light=5, render='cutout_mipped', solid=True)

    # glass rail and frosted partitions connect to their neighbours like panes
    def pane(id, post, side, render, h=16, **kw):
        model(id + '_post', post, render); model(id + '_side', side, render)
        STATES[id] = {'multipart': [{'apply': ref(id + '_post')}] + [{'when': {f: 'true'}, 'apply': ref(id + '_side', y=a)} for f, a in FACE]}
        reg(id, 'pane', 0, 'glass', solid=False, **kw)
    pane('rail_glass', box(7, 0, 7, 9, 15, 9, 'alu') + box(6.5, 15, 6.5, 9.5, 16, 9.5, 'alu'), box(7.5, 2, 0, 8.5, 14, 7, 'glass_rail') + box(7, 14, 0, 9, 16, 7, 'alu') + box(7, 0, 0, 9, 2, 7, 'alu'), 'translucent')
    pane('rail_metal', box(7, 0, 7, 9, 16, 9, 'hazard'), box(7, 14, 0, 9, 16, 7, 'hazard') + box(7.4, 8, 0, 8.6, 9, 7, 'alu') + box(7, 0, 0, 9, 2, 7, 'titanium'), None)
    pane('partition', box(7, 0, 7, 9, 16, 9, 'titanium'), box(7.5, 0, 0, 8.5, 16, 7, 'glass_frost'), 'translucent')
    pane('shelfglass', box(7, 0, 7, 9, 16, 9, 'alu'), box(7.5, 0, 0, 8.5, 16, 7, 'glass_rail'), 'translucent')
    # six way pipes
    def pipe(id, tex, r=4, light=0, glow=False):
        a, b = 8 - r, 8 + r
        model(id + '_core', box(a - .5, a - .5, a - .5, b + .5, b + .5, b + .5, 'alu' if not glow else tex, glow=glow)); model(id + '_arm', box(a, a, 0, b, b, a - .5, tex, only='nsewud', glow=glow) + ([] if glow else box(a - .5, a - .5, 0, b + .5, b + .5, 1.5, 'alu')))
        STATES[id] = {'multipart': [{'apply': ref(id + '_core')}] + [{'when': {f: 'true'}, 'apply': ref(id + '_arm', x=x, y=y)} for f, x, y in (('north', 0, 0), ('east', 0, 90), ('south', 0, 180), ('west', 0, 270), ('up', 270, 0), ('down', 90, 0))]}
        reg(id, 'pipe', light, 'copper', solid=False, radius=r)
    pipe('pipe_alu', 'alu'); pipe('cable', 'rubber', 2)
    for r in ('engineering', 'life', 'reactor', 'waste', 'hydro'): pipe('pipe_' + r, 'panel_' + r)

    # plants
    for n in ('fern', 'crop', 'vine', 'vine_low', 'flower_magenta', 'flower_violet', 'flower_amber', 'flower_white'):
        els = []
        for ang in (45, -45): els += box(-1.5, 0, 8, 17.5, 16, 8, n, only='ns', fit='ns', rot=('y', ang, [8, 8, 8]), noshade=True)
        static(n, els, render='cutout', shape=[], sound='grass', plant=True)
    for n, tx in (('ivory', 'ivory'), ('titanium', 'titanium_panel'), ('wood', 'wood_dark')):
        els = box(0, 0, 0, 16, 16, 16, {'u': 'soil', '*': tx}) + box(0, 12, -.01, 16, 14, 0, 'neon_atrium', only='n', glow=True, col=False)
        els += box(0, 12, 16, 16, 14, 16.01, 'neon_atrium', only='s', glow=True, col=False) + box(-.01, 12, 0, 0, 14, 16, 'neon_atrium', only='w', glow=True, col=False) + box(16, 12, 0, 16.01, 14, 16, 'neon_atrium', only='e', glow=True, col=False)
        for e in els[1:]: [q.pop('cullface', None) for q in e['faces'].values()]
        els = els[:1] + [{**e, 'from': [max(-.02, v) for v in e['from']]} for e in els[1:]]
        static('planter_' + n, els if n != 'wood' else els[:1], light=5 if n != 'wood' else 0, sound='stone', shape=[[0, 0, 0, 16, 16, 16]], full=True)
    static('plant_pot', box(4, 0, 4, 12, 7, 12, 'ivory') + box(5, 6.5, 5, 11, 7.2, 11, 'soil', only='u') + [e for a in (45, -45) for e in box(1, 7, 8, 15, 16, 8, 'fern', only='ns', fit='ns', rot=('y', a, [8, 8, 8]), noshade=True)], render='cutout', sound='grass', shape=[[4, 0, 4, 12, 9, 12]])

    # furniture
    leg = lambda x, z, h, t='wood': box(x, 0, z, x + 2, h, z + 2, t)
    static('table_ivory', box(6, 0, 6, 10, 14, 10, 'titanium') + box(3, 0, 3, 13, 1, 13, 'titanium') + box(0, 14, 0, 16, 16, 16, 'ivory'), shape=[[0, 14, 0, 16, 16, 16], [6, 0, 6, 10, 14, 10]])
    static('table_wood', box(6, 0, 6, 10, 14, 10, 'wood_dark') + box(3, 0, 3, 13, 1, 13, 'wood_dark') + box(0, 14, 0, 16, 16, 16, 'wood'), shape=[[0, 14, 0, 16, 16, 16], [6, 0, 6, 10, 14, 10]], sound='wood')
    static('table_low', box(2, 0, 2, 14, 5, 14, 'wood') + box(0, 5, 0, 16, 8, 16, 'ivory'), shape=[[0, 0, 0, 16, 8, 16]])
    static('stool', box(7, 0, 7, 9, 8, 9, 'alu') + box(4, 0, 4, 12, 1, 12, 'alu') + box(3, 8, 3, 13, 10, 13, 'cushion_cafeteria'), shape=[[3, 0, 3, 13, 10, 13]], sound='wool')
    static('stool_dark', box(7, 0, 7, 9, 8, 9, 'alu') + box(4, 0, 4, 12, 1, 12, 'alu') + box(3, 8, 3, 13, 10, 13, 'cushion_lounge'), shape=[[3, 0, 3, 13, 10, 13]], sound='wool')
    facing('chair', box(7, 0, 7, 9, 7, 9, 'alu') + box(4, 0, 4, 12, 1, 12, 'titanium') + box(3, 7, 2, 13, 9, 13, 'fabric') + box(3, 9, 12, 13, 16, 14, 'fabric'), shape=[[3, 0, 2, 13, 9, 14], [3, 9, 12, 13, 16, 14]], sound='wool')
    facing('bench', box(0, 6, 3, 16, 9, 15, 'ivory') + box(1, 0, 4, 4, 6, 14, 'wood') + box(12, 0, 4, 15, 6, 14, 'wood') + box(0, 6, 2.6, 16, 7, 3, 'neon_atrium', glow=True, col=False), light=4, shape=[[0, 0, 3, 16, 9, 15]])
    facing('throne', box(3, 0, 3, 13, 2, 14, 'titanium') + box(6, 2, 6, 10, 6, 11, 'alu') + box(1, 6, 1, 15, 9, 13, 'cushion_command') + box(1, 9, 11, 15, 16, 15, 'titanium') + box(0, 9, 2, 2, 12, 12, 'titanium') + box(14, 9, 2, 16, 12, 12, 'titanium') + box(3, 9, 10.5, 13, 16, 11, 'cushion_command'), shape=[[1, 0, 1, 15, 9, 14], [1, 9, 11, 15, 16, 15]], sound='wool')
    facing('throne_top', box(1, 0, 11, 15, 10, 15, 'titanium') + box(3, 0, 10.5, 13, 8, 11, 'cushion_command') + box(1, 10, 11, 15, 11, 15, 'neon_command', glow=True), light=5)
    facing('booth', box(0, 0, 1, 16, 5, 16, 'wood_dark') + box(0, 5, 1, 16, 8, 11, 'cushion_cafeteria') + box(0, 5, 11, 16, 16, 16, 'wood') + box(0, 7, 10, 16, 16, 11, 'cushion_cafeteria'), shape=[[0, 0, 1, 16, 8, 16], [0, 8, 10, 16, 16, 16]], sound='wool')
    facing('locker', box(0, 0, 0, 16, 16, 16, {'n': 'locker', '*': 'alu'}), solid=True); facing('locker_low', box(0, 0, 0, 16, 16, 16, {'n': 'locker_low', '*': 'alu'}), solid=True)
    facing('drawers', box(0, 0, 1, 16, 15, 16, {'n': 'drawer', '*': 'ivory'}) + box(0, 15, 0, 16, 16, 16, 'wood'), shape=[[0, 0, 0, 16, 16, 16]])
    facing('shelf', box(0, 0, 13, 16, 16, 16, 'panel_atrium') + box(0, 0, 2, 1, 16, 13, 'alu') + box(15, 0, 2, 16, 16, 13, 'alu') + box(1, 0, 2, 15, 1.5, 13, 'ivory') + box(1, 8, 2, 15, 9, 13, 'ivory'), sound='metal')
    facing('shelf_dark', box(0, 0, 13, 16, 16, 16, 'titanium') + box(0, 0, 2, 1, 16, 13, 'alu') + box(15, 0, 2, 16, 16, 13, 'alu') + box(1, 0, 2, 15, 1.5, 13, 'alu') + box(1, 8, 2, 15, 9, 13, 'alu'), sound='metal')
    facing('bookcase', box(0, 0, 4, 16, 16, 16, {'n': 'books', '*': 'ivory'}), sound='wood'); facing('bottle_shelf', box(0, 0, 6, 16, 16, 16, {'n': 'bottles', '*': 'wood_dark'}), sound='glass')
    facing('bed_head', box(1, 0, 3, 15, 5, 16, 'alu') + box(0, 5, 0, 16, 9, 16, {'u': 'ivory', '*': 'ivory'}) + box(2, 9, 6, 14, 11, 14, 'cushion_medical') + box(0, 5, 15, 16, 16, 16, 'wall_medical') + box(2, 13, 14.8, 14, 14, 15, 'neon_medical', glow=True, col=False), light=5, shape=[[0, 0, 0, 16, 9, 16], [0, 9, 15, 16, 16, 16]], sound='wool')
    facing('bed_foot', box(1, 0, 0, 15, 5, 13, 'alu') + box(0, 5, 0, 16, 9, 16, 'ivory') + box(0, 9, 0, 16, 10, 16, {'*': 'cushion_medical'}), shape=[[0, 0, 0, 16, 10, 16]], sound='wool')
    facing('stove', box(0, 0, 0, 16, 16, 16, {'n': 'oven', 'u': 'stove_top', '*': 'ivory'}, ov={'u': 'stove_top_e', '*': None}, fit='u'), light=6, render='cutout_mipped', solid=True)
    facing('fridge', box(0, 0, 0, 16, 16, 16, {'n': 'fridge', '*': 'alu'}), solid=True); facing('sink', box(0, 0, 0, 16, 16, 16, {'u': 'basin', '*': 'ivory'}) + box(7, 16, 12, 9, 18, 14, 'alu', only='nsewu'), solid=True)
    for n in ('pink', 'lime'):
        facing('arcade_%s_low' % n, box(0, 0, 2, 16, 12, 16, 'arcade_' + n) + box(0, 12, 0, 16, 14, 16, {'u': 'keys', '*': 'titanium'}, ov={'u': 'keys_lounge_e', '*': None}), render='cutout_mipped', shape=[[0, 0, 1, 16, 14, 16]])
        facing('arcade_' + n, box(0, 0, 6, 16, 11, 16, 'arcade_' + n) + box(2, 0, 5.9, 14, 10, 6, 'arcade_%s_screen' % n, only='n', fit='n', glow=True, col=False) + box(0, 11, 3, 16, 16, 16, 'arcade_' + n) + box(1, 11.5, 2.9, 15, 15.5, 3, 'marquee_' + n, only='n', fit='n', glow=True, col=False), light=9)
    cube('crate')
    static('barrel', box(2, 0, 2, 14, 16, 14, 'panel_waste') + box(1.5, 3, 1.5, 14.5, 4, 14.5, 'alu') + box(1.5, 11, 1.5, 14.5, 12, 14.5, 'alu'), shape=[[2, 0, 2, 14, 16, 14]])
    static('lantern', box(3, 0, 3, 13, 1, 13, 'wood') + box(4, 1, 4, 12, 10, 12, 'paper', fit='nsew', glow=True) + box(3, 10, 3, 13, 11, 13, 'wood'), light=13, shape=[[3, 0, 3, 13, 11, 13]], sound='wood')
    static('chandelier', box(0, 6, 0, 16, 7, 16, 'wood') + box(1, 7, 1, 15, 14, 15, 'paper', fit='nsew', glow=True) + box(0, 14, 0, 16, 16, 16, 'wood'), light=15, shape=[[0, 6, 0, 16, 16, 16]], sound='wood')
    static('rod', box(7, 0, 7, 9, 16, 9, 'alu'))
    static('lightline', box(7, 0, 7, 9, 16, 9, 'neon_atrium', glow=True, col=False), light=8, shape=[])
    facing('sconce', box(4, 1, 13, 12, 15, 16, 'paper', fit='n', glow=True) + box(3, 0, 12.5, 13, 1, 16, 'wood') + box(3, 15, 12.5, 13, 16, 16, 'wood'), light=13, sound='wood', shape=[])
    # specimen / liquid columns
    for r in ('lab', 'medical', 'life', 'waste', 'reactor'):
        static('tank_' + r, box(3, 0, 3, 13, 16, 13, 'liquid_' + r, only='nsew', glow=True) + box(1, 0, 1, 15, 16, 15, 'glass_' + r if r in ROOMS else 'glass', only='nsew'), light=10, render='translucent', shape=[[1, 0, 1, 15, 16, 15]], sound='glass')
    static('tank_cap', box(0, 0, 0, 16, 10, 16, 'titanium_panel') + box(1, 10, 1, 15, 16, 15, 'alu'), shape=[[0, 0, 0, 16, 16, 16]])
    static('tank_top', box(1, 0, 1, 15, 6, 15, 'alu') + box(0, 6, 0, 16, 16, 16, 'titanium_panel'), shape=[[0, 0, 0, 16, 16, 16]])
    # containers
    for n in ('yellow', 'white', 'teal', 'rust'):
        for h in 'tb':
            cube('container_%s_%s' % (n, h), {'u': 'container_%s_top' % n, 'd': 'container_%s_top' % n, '*': 'container_%s_%s' % (n, h)})
            facing('container_%s_door_%s' % (n, h), box(0, 0, 0, 16, 16, 16, {'n': 'container_%s_d%s' % (n, h), 'u': 'container_%s_top' % n, 'd': 'container_%s_top' % n, '*': 'container_%s_%s' % (n, h)}), solid=True)
    facing('conveyor', box(0, 0, 0, 16, 13, 16, {'u': 'belt', '*': 'greeble'}) + box(0, 13, 0, 1, 15, 16, 'hazard') + box(15, 13, 0, 16, 15, 16, 'hazard'), shape=[[0, 0, 0, 16, 13, 16]], conveyor=True)
    # catwalk deck: thin plate at the top of its block so its surface is flush with a full block
    static('catwalk', box(0, 14, 0, 16, 16, 16, {'u': 'catwalk', 'd': 'catwalk', '*': 'alu'}), render='cutout_mipped', shape=[[0, 14, 0, 16, 16, 16]])
    # workstation bracket painted on the floor, sits as a decal
    static('outline', box(0, 0, 0, 16, .15, 16, 'outline', only='u', col=False), render='cutout', shape=[], decal=True)
    # calibration pad
    for n, o in (('pad_arrow', 'pad_arrow_e'), ('pad_corner', 'pad_corner_e'), ('pad_centre', 'pad_centre_e')):
        facing(n, box(0, 0, 0, 16, 16, 16, 'pad', ov={'u': o, '*': None}), light=10, render='cutout_mipped', solid=True)
    # vents: the centre block exists exactly 13 times; eight frame pieces follow its open state
    # The plate is drawn for viewers below only. From inside the duct just two thin bars per block remain, so the room shows through.
    def vent(id, tex, y):
        model(id, box(0, 0, 0, 16, 16, 16, {'d': tex, '*': 'slat'}, only='nsewd') + [e for x in (3, 11) for e in box(x, 15, 0, x + 1, 16, 16, 'slat', only='u', col=False)]) if id not in MODELS else None
    vent('vent_core', 'vent_core', 0); vent('vent_edge', 'vent_n', 0); vent('vent_corner', 'vent_nw', 0)
    slats = [e for x in range(1, 16, 5) for e in box(x, -6, 0, x + .6, 14, 16, 'slat', col=False)]
    slats = [{**e, 'from': [e['from'][0], max(-6, e['from'][1]), e['from'][2]]} for e in slats]
    model('vent_core_open', slats); model('vent_edge_open', slats)
    STATES['vent_grate'] = {'variants': {'open=false': ref('vent_core'), 'open=true': ref('vent_core_open')}}
    reg('vent_grate', 'vent', 0, 'copper')
    v = {}
    # part 0..7 = N NE E SE S SW W NW around the centre. Bottom faces mirror, handled by rotation below.
    for p in range(8):
        base, rot = ('vent_edge', p * 45) if p % 2 == 0 else ('vent_corner', (p * 45 + 45) % 360)
        v['open=false,part=%d' % p] = ref(base, y=rot); v['open=true,part=%d' % p] = ref('vent_edge_open')
    STATES['vent_frame'] = {'variants': v}; reg('vent_frame', 'vent_frame', 0, 'copper')
    static('barrier', [], shape=[[0, 0, 0, 16, 16, 16]])  # solid but drawn by the machine in front of it
    # block entity hosts
    model('invisible', []); STATES['machine'] = {'variants': {'': ref('invisible')}}; reg('machine', 'machine', 0, 'metal', [])
    for n, l in (('room_sign', 7), ('wall_clock', 6)): STATES[n] = {'variants': {'': ref('invisible')}}; reg(n, 'sign' if n == 'room_sign' else 'clock', l, 'glass', [])

def write():
    for d in ('/textures/block/station', '/models/block/station'): shutil.rmtree(A + d, ignore_errors=True); os.makedirs(A + d)
    shutil.rmtree(A + '/blockstates/station', ignore_errors=True); os.makedirs(A + '/blockstates/station'); os.makedirs(RES + '/dontmove_station', exist_ok=True)
    used = {v.split('/')[-1] for m in MODELS.values() for v in m['textures'].values()} | {'white', 'alu', 'titanium', 'greeble', 'hazard', 'ivory', 'panel_reactor', 'panel_engineering', 'container_yellow_t', 'titanium_panel', 'slat'}
    for n, (frames, ticks, interp) in sorted(TEX.items()):
        if n not in used: continue
        a = np.concatenate(frames, 0); im = Image.fromarray((np.clip(a, 0, 1) * 255 + .5).astype(np.uint8), 'RGBA')
        im.save('%s/textures/block/station/%s.png' % (A, n), optimize=True)
        if len(frames) > 1: json.dump({'animation': {'frametime': ticks, 'interpolate': interp}}, open('%s/textures/block/station/%s.png.mcmeta' % (A, n), 'w'))
    missing = used - set(TEX); assert not missing, missing
    for n, m in MODELS.items(): json.dump(m, open('%s/models/block/station/%s.json' % (A, n), 'w'), separators=(',', ':'))
    for n, s in STATES.items(): json.dump(s, open('%s/blockstates/station/%s.json' % (A, n), 'w'), separators=(',', ':'))
    assert set(BLOCKS) == set(STATES), set(BLOCKS) ^ set(STATES)
    json.dump(BLOCKS, open(RES + '/dontmove_station/blocks.json', 'w'), indent=0)
    lang = {'generator.dontmove.asterion': "Don't Move", 'entity.dontmove.station_crane': 'Cargo Crane'}
    lang.update({'block.dontmove.station.' + n: n.replace('_', ' ').title() for n in BLOCKS})
    json.dump(lang, open(ROOT + '/src/main/lang/station.json', 'w'), indent=1)
    print(len(BLOCKS), 'blocks', len(MODELS), 'models', len(used), 'textures')

if __name__ == '__main__':
    tex_composites(); tex_rooms(); tex_lights(); tex_glass(); tex_plants(); tex_props(); make_blocks(); write()
