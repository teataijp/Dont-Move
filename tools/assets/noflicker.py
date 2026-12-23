"""Last step of the art build: no two faces of one model may share a plane and overlap. The face underneath is cut back to what can be
seen, or, when the one on top is partly transparent, the top one is lifted. Safe to run again. --check only reports."""
import glob, json, os, sys
from PIL import Image
ROOT = os.path.join(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))), 'src/main/resources/assets/dontmove')
AX = {'east': (0, 1), 'west': (0, -1), 'up': (1, 1), 'down': (1, -1), 'south': (2, 1), 'north': (2, -1)}
NEAR, LIFT = .08, .16
alpha = {}
def opaque(m, q):
    t = q['texture']
    while t.startswith('#'): t = m['textures'].get(t[1:], '')
    if t not in alpha:
        p = '%s/textures/%s.png' % (ROOT, t.split(':')[-1]); alpha[t] = Image.open(p).convert('RGBA').getchannel('A') if ':' in t and os.path.exists(p) else None
    a = alpha[t]
    if a is None: return False
    s = a.width / 16; u0, v0, u1, v1 = q['uv']; b = (int(min(u0, u1) * s), int(min(v0, v1) * s), max(int(max(u0, u1) * s + .999), int(min(u0, u1) * s) + 1), max(int(max(v0, v1) * s + .999), int(min(v0, v1) * s) + 1))
    return a.crop((b[0], b[1], min(b[2], a.width), min(b[3], a.width))).getextrema()[0] > 250
def default_uv(f, a, b):
    x0, y0, z0 = a; x1, y1, z1 = b
    return {'north': [16 - x1, 16 - y1, 16 - x0, 16 - y0], 'south': [x0, 16 - y1, x1, 16 - y0], 'west': [z0, 16 - y1, z1, 16 - y0], 'east': [16 - z1, 16 - y1, 16 - z0, 16 - y0], 'up': [x0, z0, x1, z1], 'down': [x0, 16 - z1, x1, 16 - z0]}[f]
def plane(e, f): ax, s = AX[f]; o = [i for i in range(3) if i != ax]; return (e['to'] if s > 0 else e['from'])[ax] * s, [min(e['from'][i], e['to'][i]) for i in o] + [max(e['from'][i], e['to'][i]) for i in o]
def frac(f, r, p):
    """Where the point p=(a,b) of the face rectangle r lies on the texture, as fractions right and down."""
    a = (p[0] - r[0]) / (r[2] - r[0] or 1); b = (p[1] - r[1]) / (r[3] - r[1] or 1)
    # a, b follow the two remaining axes in order: x,y / x,z / y,z
    return {'north': (1 - a, 1 - b), 'south': (a, 1 - b), 'west': (b, 1 - a), 'east': (1 - b, 1 - a), 'up': (a, b), 'down': (a, 1 - b)}[f]
def cut(m, e, f, hole):
    """The parts of face f of e outside hole, as thin one-face elements."""
    ax, s = AX[f]; o = [i for i in range(3) if i != ax]; q = e['faces'][f]; r = plane(e, f)[1]; x0, y0, x1, y1 = r; h = [max(x0, hole[0]), max(y0, hole[1]), min(x1, hole[2]), min(y1, hole[3])]; out = []
    uv = q.get('uv') or default_uv(f, e['from'], e['to']); rot = q.get('rotation', 0)
    for p in ((x0, y0, x1, h[1]), (x0, h[3], x1, y1), (x0, h[1], h[0], h[3]), (h[2], h[1], x1, h[3])):
        if p[2] - p[0] < .004 or p[3] - p[1] < .004: continue
        n = {k: v for k, v in e.items() if k not in ('from', 'to', 'faces')}; a, b = list(e['from']), list(e['to']); v = (e['to'] if s > 0 else e['from'])[ax]; a[ax] = b[ax] = v
        a[o[0]], a[o[1]], b[o[0]], b[o[1]] = p[0], p[1], p[2], p[3]; n['from'], n['to'] = [round(k, 4) for k in a], [round(k, 4) for k in b]
        c = [frac(f, r, (p[0], p[1])), frac(f, r, (p[2], p[3]))]; u = sorted(k[0] for k in c); w = sorted(k[1] for k in c)
        for _ in range(rot // 90): u, w = w, [1 - u[1], 1 - u[0]]
        g = dict(q); g['uv'] = [round(uv[0] + (uv[2] - uv[0]) * u[0], 4), round(uv[1] + (uv[3] - uv[1]) * w[0], 4), round(uv[0] + (uv[2] - uv[0]) * u[1], 4), round(uv[1] + (uv[3] - uv[1]) * w[1], 4)]
        n['faces'] = {f: g}; out.append(n)
    return out
def work(m, check):
    es = m['elements']; hits = 0; turn = 0
    while True:
        turn += 1; done = True; F = [(i, f) for i, e in enumerate(es) for f in e['faces']]; by = {}
        for i, f in F: by.setdefault((f, json.dumps(es[i].get('rotation'), sort_keys=True)), []).append(i)
        for (f, _), l in by.items():
            P = {i: plane(es[i], f) for i in l}; l = sorted(l, key=lambda i: (P[i][0], i))
            for b in range(len(l)):
                for a in range(b):
                    lo, hi = l[a], l[b]
                    if P[hi][0] - P[lo][0] > NEAR: continue
                    p, q = P[lo][1], P[hi][1]; w = [max(p[0], q[0]), max(p[1], q[1]), min(p[2], q[2]), min(p[3], q[3])]
                    if w[2] - w[0] < .02 or w[3] - w[1] < .02: continue
                    if P[hi][0] == P[lo][0] and p == q and not opaque(m, dict(es[hi]['faces'][f], uv=es[hi]['faces'][f].get('uv') or default_uv(f, es[hi]['from'], es[hi]['to']))): continue # glow skin with identical corners
                    hits += 1
                    if check: continue
                    top = es[hi]['faces'][f]
                    if opaque(m, dict(top, uv=top.get('uv') or default_uv(f, es[hi]['from'], es[hi]['to']))):
                        new = cut(m, es[lo], f, q); es[lo] = dict(es[lo], faces={k: v for k, v in es[lo]['faces'].items() if k != f}); es.extend(new)
                    else:
                        ax, s = AX[f]; e = es[hi]; g = dict(e['faces'][f]); g.pop('cullface', None); g['uv'] = g.get('uv') or default_uv(f, e['from'], e['to']); n = {k: v for k, v in e.items() if k not in ('from', 'to', 'faces')}; A, B = list(e['from']), list(e['to']); v = round((P[lo][0] + LIFT) * s, 4); A[ax] = B[ax] = v
                        n.update({'from': A, 'to': B, 'faces': {f: g}}); es[hi] = dict(e, faces={k: v2 for k, v2 in e['faces'].items() if k != f}); es.append(n)
                    done = False; break
                if not done: break
            if not done: break
        if done or check: break
        es = m['elements'] = [e for e in es if e['faces']]
        if turn > 4000: raise SystemExit('does not settle')
    return hits
if __name__ == '__main__':
    check = '--check' in sys.argv; dirs = [a for a in sys.argv[1:] if a[0] != '-']; n = k = 0
    for p in sorted(glob.glob(ROOT + '/models/**/*.json', recursive=True)):
        if dirs and not any('/models/' + d in p for d in dirs): continue
        m = json.load(open(p))
        if not m.get('elements'): continue
        h = work(m, check)
        if h:
            n += 1; k += h
            if check: print('FLICKER', os.path.relpath(p, ROOT), h)
            else: json.dump(m, open(p, 'w'), separators=(',', ':'))
    print('%d models, %d overlapping faces %s' % (n, k, 'found' if check else 'cut'))
    sys.exit(1 if check and n else 0)
