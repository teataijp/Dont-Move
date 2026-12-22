#!/usr/bin/env python3
"""Renders the shuttle exactly as the mod would place and draw it, without a game client.
  SRV_OPTS=-Ddontmove.lobbydump=/tmp/shuttle.json tools/server.sh lobby/dump
  python3 tools/preview/lobby_preview.py /tmp/shuttle.json OUTDIR [view ...]      (view "sheet" = entity contact sheet)
"""
import json, math, os, struct, subprocess, sys
from collections import deque
import numpy as np
from PIL import Image, ImageDraw, ImageFont
HERE = os.path.dirname(os.path.abspath(__file__)); A = os.path.join(HERE, '..', '..', 'src', 'main', 'resources', 'assets', 'dontmove')
texs, texid, boxes, models = [], {}, [], {}
def tex(name):
    if name not in texid: texid[name] = len(texs); texs.append(Image.open(os.path.join(A, 'textures', name.split(':')[1] + '.png')).convert('RGBA'))
    return texid[name]
F = ('down', 'up', 'north', 'south', 'west', 'east')
def model(ref):
    if ref in models: return models[ref]
    j = json.load(open(os.path.join(A, 'models', ref.split(':')[1] + '.json'))); first = len(boxes); T = j.get('textures', {}); par = j.get('parent', '')
    if par.startswith('minecraft:block/cube'): els = [{'from': [0, 0, 0], 'to': [16] * 3, 'faces': {f: {'uv': [0, 0, 16, 16], 'texture': '#all' if par.endswith('all') else '#' + f} for f in F}}]
    else: els = j.get('elements', [])
    lo, hi = [1e9] * 3, [-1e9] * 3
    for e in els:
        t, uv = [], []
        for f in F:
            q = e['faces'].get(f); t.append(tex(T[q['texture'][1:]]) if q else -1); uv += q['uv'] if q else [0] * 4
        r = e.get('rotation'); pad = 3 if r else 0
        boxes.append(struct.pack('<6f6i24fif3f', *e['from'], *e['to'], *t, *uv, 'xyz'.index(r['axis']) if r else -1, r['angle'] if r else 0, *(r['origin'] if r else (0, 0, 0))))
        lo = [min(a, b - pad) for a, b in zip(lo, e['from'])]; hi = [max(a, b + pad) for a, b in zip(hi, e['to'])]
    models[ref] = (first, len(els), lo, hi); return models[ref]
insts, quads, tris = [], [], []
def inst(m, mat, bright):
    """mat maps blocks-in-model space to the world."""
    first, n, lo, hi = m
    if not n: return
    M = mat @ np.diag([1 / 16, 1 / 16, 1 / 16, 1]); c = np.array([[x, y, z, 1] for x in (lo[0], hi[0]) for y in (lo[1], hi[1]) for z in (lo[2], hi[2])]) @ M.T
    insts.append(struct.pack('<12f12f3f3f3i', *np.linalg.inv(M)[:3].ravel(), *M[:3].ravel(), *(c[:, :3].min(0) - .01), *(c[:, :3].max(0) + .01), first, n, int(bright)))
def variant(s):
    n = s['id'].split(':')[1]; p = os.path.join(A, 'blockstates', n + '.json')
    if not os.path.exists(p): return None
    j = json.load(open(p)); pr = s['props']
    if 'multipart' in j: return [(q['apply']['model'], q['apply'].get('y', 0)) for q in j['multipart'] if all(pr.get(k) == v for k, v in q.get('when', {}).items())]
    for k, v in j['variants'].items():
        if all(pr.get(a.split('=')[0]) == a.split('=')[1] for a in k.split(',') if a): return [(v['model'], v.get('y', 0))]
    print('NO VARIANT', s); return None
def yrot(deg): a = -math.radians(deg); c, s = math.cos(a), math.sin(a); r = np.eye(4); r[0, 0] = c; r[0, 2] = s; r[2, 0] = -s; r[2, 2] = c; return r
def tr(x, y, z): m = np.eye(4); m[:3, 3] = (x, y, z); return m
FONT = ImageFont.load_default(10)
def argb(c): c &= 0xFFFFFFFF; return ((c >> 16) & 255, (c >> 8) & 255, c & 255, c >> 24)
def panel(ops, mat):
    w = max(o[1] + o[3] for o in ops if o[0] == 'r'); h = max(o[2] + o[4] for o in ops if o[0] == 'r'); k = 4
    im = Image.new('RGBA', (int(w * k), int(h * k)))
    for o in ops:
        if o[0] == 'r' and (o[3] * k < 1 or o[4] * k < 1): continue
        if o[0] == 'r': l = Image.new('RGBA', im.size); ImageDraw.Draw(l).rectangle([o[1] * k, o[2] * k, (o[1] + o[3]) * k - 1, (o[2] + o[4]) * k - 1], fill=argb(o[5])); im = Image.alpha_composite(im, l)
        else:
            _, x, y, sc, c, s = o; ww = sum(2.6 if ch in "il.,'!|:" else 4 if ch in ' It' else 6 for ch in s); t = Image.new('L', (max(1, int(ww * 8)), 80)); d = ImageDraw.Draw(t); f = ImageFont.load_default(74); d.text((0, -8), s, fill=255, font=f); bb = t.getbbox()
            t = Image.new('L', (int(d.textlength(s, font=f)) + 2, 80)); ImageDraw.Draw(t).text((0, -12), s, fill=255, font=f); t = t.resize((max(1, int(ww * sc * k)), max(1, int(9 * sc * k))))
            l = Image.new('RGBA', im.size); col = Image.new('RGBA', t.size, argb(c)); l.paste(col, (int(x * k), int(y * k)), t); im = Image.alpha_composite(im, l)
    quads.append(struct.pack('<12f2fi4f', *np.linalg.inv(mat)[:3].ravel(), w, h, len(texs), 0, 0, 0, 0)); texs.append(im)
def mat(l): return np.array(l, float).reshape(4, 4).T
def flat(c):
    k = 'flat%x' % c
    if k not in texid: texid[k] = len(texs); texs.append(Image.new('RGBA', (2, 2), argb(c | 0xFF000000)))
    return texid[k]
ARMS = {1: (-2.7, .35, 0, -.1), 2: (-2.8, .4, -2.8, -.4), 3: (-1.9, 1.1, -1.9, -1.1), 4: (-1.5, -.1, .2, -.15), 5: (-2.25, -.45, 0, -.05), 6: (0, 1.55, 0, -1.55), 7: (-1.5, .1, -1.5, -.1)}
def person(m, shirt, pose, seed=0):
    """Stand-in player: vanilla proportions, flat colours. m: feet origin, facing +z."""
    skin, hair, leg = (0xE0AC86, 0xB98060, 0xF0C8A6)[seed % 3], (0x4A2E1E, 0x1E1A1A, 0xC98A3A)[seed % 3], 0x2C3A5A
    def b(x0, y0, z0, x1, y1, z1, c, rx=0, rz=0, piv=(0, 0, 0)):
        first = len(boxes); t = flat(c); boxes.append(struct.pack('<6f6i24fif3f', x0, y0, z0, x1, y1, z1, *[t] * 6, *[0, 0, 16, 16] * 6, -1, 0, 0, 0, 0))
        R = tr(*[p / 16 for p in piv]); a = np.eye(4); cx, sx = math.cos(rx), math.sin(rx); a[1, 1] = cx; a[1, 2] = -sx; a[2, 1] = sx; a[2, 2] = cx; z = np.eye(4); cz, sz = math.cos(rz), math.sin(rz); z[0, 0] = cz; z[0, 1] = -sz; z[1, 0] = sz; z[1, 1] = cz
        inst((first, 1, [x0, y0, z0], [x1, y1, z1]), m @ R @ z @ a @ np.linalg.inv(R), pose >= 0)
    r = ARMS.get(abs(pose), (0, .06, 0, -.06))
    b(-4, 24, -4, 4, 32, 4, skin); b(-4.3, 28.5, -4.3, 4.3, 32.4, 3.2, hair); b(-2.6, 27.4, 3.9, -1, 28.6, 4.1, 0x202030); b(1, 27.4, 3.9, 2.6, 28.6, 4.1, 0x202030)
    b(-4, 12, -2, 4, 24, 2, shirt); b(-4, 0, -2, -.05, 12, 2, leg); b(.05, 0, -2, 4, 12, 2, leg)
    # model space x is mirrored against ours, so signs of the angles flip
    b(-8, 12, -2, -4, 24, 2, shirt, r[0], -r[1], (-6, 22, 0)); b(4, 12, -2, 8, 24, 2, shirt, r[2], -r[3], (6, 22, 0))

def build(d):
    O, S = d['origin'], d['size']; cells = np.array(d['cells'], np.int32).reshape(S[1], S[2], S[0]); states = []; big = {}
    for i, s in enumerate(d['palette']):
        v = variant(s) if s['id'].startswith('dontmove') else None
        if not s['id'].startswith('dontmove') and s['id'] != 'minecraft:air': print('foreign', s['id'])
        parts = [(model(m), y) for m, y in v or []]; fits = all(min(m[2] + [0]) >= -.3 and max(m[3] + [16]) <= 16.3 for m, _ in parts) and len(parts) == 1
        solid = s['solid']
        if parts and fits: states.append((parts[0][0][0], parts[0][0][1], parts[0][1], int(solid), s['light']))
        else: states.append((0, 0, 0, int(solid), s['light'])); big[i] = parts
    for i, parts in big.items():
        for y, z, x in zip(*np.nonzero(cells == i)):
            for m, r in parts: inst(m, tr(O[0] + x + .5, O[1] + y, O[2] + z + .5) @ yrot(r) @ tr(-.5, 0, -.5), d['palette'][i]['light'] >= 14)
    # block light flood
    L = np.zeros(cells.shape, np.float32); q = deque()
    for y, z, x in np.ndindex(*cells.shape):
        l = d['palette'][cells[y, z, x]]['light']
        if l: L[y, z, x] = l; q.append((y, z, x))
    solid = [s['solid'] for s in d['palette']]
    while q:
        y, z, x = q.popleft(); l = L[y, z, x] - 1
        if l <= 0: continue
        for a, b, c in ((1, 0, 0), (-1, 0, 0), (0, 1, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1)):
            u, v, w = y + a, z + b, x + c
            if 0 <= u < S[1] and 0 <= v < S[2] and 0 <= w < S[0] and L[u, v, w] < l and not solid[cells[u, v, w]]: L[u, v, w] = l; q.append((u, v, w))
    for r in d['draws']:
        if r['t'] == 'model': inst(model('dontmove:lobby/' + r['id']), mat(r['m']), bool(r.get('bright')))
        elif r['t'] == 'panel': panel(r['ops'], mat(r['m']))
        elif r['t'] == 'glow':
            m = mat(r['m']); q4 = np.array(r['q']).reshape(-1, 4, 3); c = argb(r['c'])
            for q1 in q4:
                p = (np.c_[q1, np.ones(4)] @ m.T)[:, :3]
                for t in ((0, 1, 2), (0, 2, 3)): tris.append(struct.pack('<13f', *p[t[0]], *p[t[1]], *p[t[2]], c[0] / 255, c[1] / 255, c[2] / 255, c[3] / 255))
        elif r['t'] == 'label':
            w = len(r['s']) * 6; k = r['scale']; x, y, z = r['p']; m = tr(x, y, z) @ np.diag([-k, -k, -k, 1]) @ tr(-w / 2, 0, 0); m2 = m.copy(); LAB.append((r['s'], r['p'], k, r['c']))
        elif r['t'] == 'figure': m = mat(r['m']); seed = sum(map(ord, r['name'])); person(m @ yrot(0) @ np.diag([.9375, .9375, .9375, 1]), (0xE9B95C, 0x5FE8F0, 0xC7463C, 0x62F09A, 0x7048B8, 0xE57A2C)[seed % 6], r['pose'], seed)
    return O, S, cells, states, L
LAB = []
EXT = os.environ.get('EXT', 'png')
def save(path, O, S, cells, states, L):
    with open(path, 'wb') as f:
        f.write(struct.pack('<6i', len(texs), len(boxes), len(states), len(insts), len(quads), len(tris))); f.write(struct.pack('<6i', *O, *S))
        for t in texs: f.write(struct.pack('<2i', *t.size)); f.write(t.tobytes())
        for b in boxes: f.write(b)
        for s in states: f.write(struct.pack('<5i', *s))
        for l in (insts, quads, tris):
            for b in l: f.write(b)
        f.write(cells.astype('<i4').tobytes()); f.write(L.astype('<f4').tobytes())
# name: (w, h, x, y, z, yaw, pitch, fov[, ortho half height, clip y])
VIEWS = {
    'top_ground': (900, 1000, .5, 0, -125, 0, 0, 0, 26, 94.95), 'top_gallery': (900, 1000, .5, 0, -125, 0, 0, 0, 26, 100.9),
    'lounge': (1280, 720, .5, 92.2, -117.5, 0, -4, 85), 'hall': (1280, 720, .5, 92.6, -106.5, 180, -3, 85), 'court': (1280, 720, .5, 91.7, -127.5, 180, 0, 80), 'bowling': (1280, 720, -14.5, 91.7, -118.4, 180, 6, 80),
    'range': (1280, 720, 15.5, 91.7, -119.0, 180, 2, 80), 'pool': (1280, 720, -12.6, 98.4, -133.6, 140, 28, 80), 'arcade': (1280, 720, 13.2, 97.8, -135.2, -128, 4, 80), 'booth': (1280, 720, 12.6, 97.8, -126.2, -90, 0, 100),
    'bag': (1280, 720, -12.6, 97.7, -127.4, 97, 2, 75), 'mirror': (1280, 720, -10.6, 91.7, -110.8, 118, 5, 85), 'services': (1280, 720, 11.6, 91.9, -105.4, -140, 3, 90), 'gallery': (1280, 720, -9, 98, -144.5, -28, 8, 90),
    'overlook': (1280, 720, 12.5, 98.2, -122.5, 62, 14, 90), 'exterior_front': (1280, 720, 32, 104, -76, 146, 14, 60), 'exterior_back': (1280, 720, -36, 108, -172, -40, 14, 60), 'exterior_low': (1280, 720, 26, 82, -84, 142, -16, 60),
}
def montage(out, names, path):
    ims = [Image.open(os.path.join(out, 'lobby_%s.%s' % (n, EXT))) for n in names]; w, h = ims[0].size; m = Image.new('RGB', (w * 2, h * -(-len(ims) // 2)))
    for i, im in enumerate(ims): m.paste(im, (i % 2 * w, i // 2 * h))
    m.save(path)
def main():
    d = json.load(open(sys.argv[1])); out = sys.argv[2]; os.makedirs(out, exist_ok=True); exe = '/tmp/dm-trace'
    subprocess.check_call(['gcc', '-O3', '-march=native', '-ffast-math', '-w', os.path.join(HERE, 'trace_lobby.c'), '-o', exe, '-lm', '-lpthread'])
    cue = next((r for r in d['draws'] if r.get('id') == 'pool_ball_0'), None)
    if cue: # the seated player's view, same numbers as PoolView at a normal downward look
        c = mat(cue['m']) @ np.array([.5, .5, .5, 1]); yaw = math.radians(150); up, back = 1.04, 1.19
        VIEWS['pool_pov'] = (1280, 720, c[0] + math.sin(yaw) * back, c[1] - .095 + up, c[2] - math.cos(yaw) * back, 150, 25.4, 70)
    VIEWS['arcade_pov'] = (1280, 720, 16.9, 97.62, -142.5, -90, 11, 70); VIEWS['range_pov'] = (1280, 720, 15.5, 91.62, -120.7, 180, 0, 50)
    want = sys.argv[3:] or list(VIEWS) + ['sheet', 'screens']
    if any(v in VIEWS for v in want):
        s = build(d); people = [((-13.0, 90, -114.6), 90, 0x5FE8F0, 1), ((3.5, 90, -117), 160, 0xE9B95C, 0), ((-2, 90, -134), 175, 0xC7463C, 2), ((13.2, 96, -139.0), -100, 0x62F09A, 7), ((-15.2, 90, -119.4), 180, 0x7048B8, 0), ((16.6, 96, -130.6), 90, 0xE57A2C, 2), ((16.4, 96, -128.4), 90, 0x5FE8F0, 6)]
        for i, (p, y, c, pose) in enumerate(people):
            person(tr(*p) @ yrot(y) @ np.diag([.9375] * 3 + [1]), c, -pose, i)
            if p[0] < -11 and p[2] > -116: person(reflect(-14) @ tr(*p) @ yrot(y) @ np.diag([.9375] * 3 + [1]), c, -pose, i)
        save('/tmp/dm-scene.bin', *s)
        for v in want:
            if v in VIEWS:
                k = float(os.environ.get('SCALE', 1)); a = [int(VIEWS[v][0] * k), int(VIEWS[v][1] * k), *VIEWS[v][2:]]; subprocess.check_call([exe, '/tmp/dm-scene.bin', '/tmp/dm.ppm'] + [str(q) for q in a]); Image.open('/tmp/dm.ppm').save(os.path.join(out, 'lobby_%s.%s' % (v, EXT)), quality=88, optimize=True); print(v)
    if os.environ.get('MONTAGE'): montage(out, [v for v in want if v in VIEWS and v[:3] != 'top'], os.environ['MONTAGE'])
    if 'sheet' in want: sheet(exe, os.path.join(out, 'lobby_props.' + EXT))
    if 'screens' in want: screens(d, os.path.join(out, 'lobby_screens.' + EXT))
def reflect(p): m = np.eye(4); m[0, 0] = -1; m[0, 3] = 2 * p; return m
def sheet(exe, path):
    items = ['basketball', 'bowling_ball', 'pin', 'pool_ball_1', 'pool_ball_9', 'pool_ball_8', 'practice_gun', 'cue', 'target', 'bag', 'hoop_net', 'snack_fizz', 'snack_crisps', 'snack_mochi', 'B:hoop', 'B:pool', 'B:pool_end', 'B:arcade_0', 'B:arcade_1', 'B:arcade_2', 'B:vending_0', 'B:booth', 'B:bag', 'B:mic', 'B:terminal', 'B:rack', 'B:sofa_11', 'B:planter', 'B:lamp_table', 'B:stool', 'B:ball_rack', 'B:cue_rack', 'B:stairs', 'B:counter', 'B:bench']
    cols, W = 7, 230; rows = -(-len(items) // cols); im = Image.new('RGB', (cols * W, rows * W), (24, 28, 40)); dr = ImageDraw.Draw(im)
    for i, n in enumerate(items):
        insts.clear(); quads.clear(); tris.clear(); m = model('dontmove:block/shuttle_' + n[2:] if n[:2] == 'B:' else 'dontmove:lobby/' + n); size = max(b - a for a, b in zip(m[2], m[3])) / 16; c = [(a + b) / 32 for a, b in zip(m[2], m[3])]
        inst(m, yrot(-28) @ tr(-c[0], -c[1], -c[2]), True); save('/tmp/dm-item.bin', (0, 50, 0), (1, 1, 1), np.zeros((1, 1, 1), np.int32), [(0, 0, 0, 0, 0)], np.zeros((1, 1, 1), np.float32))
        k = size * 1.75; subprocess.check_call([exe, '/tmp/dm-item.bin', '/tmp/dm.ppm', str(W), str(W), '0', str(k * .52), str(-k), '0', '27', '48']); im.paste(Image.open('/tmp/dm.ppm'), (i % cols * W, i // cols * W)); dr.text((i % cols * W + 6, i // cols * W + W - 16), n.replace('B:', ''), fill=(200, 210, 220))
    im.save(path, optimize=True); print('sheet')
def screens(d, path):
    texs.clear(); quads.clear(); names = []
    for r in d['draws']:
        if r['t'] == 'panel': panel(r['ops'], np.eye(4)); names.append(r['kind'])
    x = y = h = 0; im = Image.new('RGB', (1500, 3000), (40, 44, 56))
    for t in texs:
        t = t.resize((int(t.width * .5), int(t.height * .5)));
        if x + t.width > 1500: x = 0; y += h + 8; h = 0
        im.paste(t, (x, y), t); x += t.width + 8; h = max(h, t.height)
    im.crop((0, 0, 1500, min(3000, y + h))).save(path, optimize=True); print('screens')
main()
