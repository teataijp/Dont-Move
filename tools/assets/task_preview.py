#!/usr/bin/env python3
"""Contact sheets of what the task painters draw, with a small software renderer. Needs out/task_preview.txt from com.dontmove.task.TaskScreens (compiled by tools/unit.sh).
Usage: task_preview.py OUTDIR [name-filter] [size]"""
import json, math, os, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFont
ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
A = os.path.join(ROOT, 'src/main/resources/assets/dontmove')
tex, mod = {}, {}
def texture(p):
    if p not in tex: tex[p] = np.asarray(Image.open(os.path.join(A, 'textures', p)).convert('RGBA')).astype(np.float32) / 255
    return tex[p]
FN = {}
def font(n):
    if n not in FN: FN[n] = ImageFont.load_default(n)
    return FN[n]

def model(path):
    if path in mod: return mod[path]
    o = json.load(open(os.path.join(A, 'models', path + '.json'))); out = []
    for e in o['elements']:
        (x0, y0, z0), (x1, y1, z1) = e['from'], e['to']
        c = dict(north=[(x1, y1, z0), (x1, y0, z0), (x0, y0, z0), (x0, y1, z0)], south=[(x0, y1, z1), (x0, y0, z1), (x1, y0, z1), (x1, y1, z1)],
                 west=[(x0, y1, z0), (x0, y0, z0), (x0, y0, z1), (x0, y1, z1)], east=[(x1, y1, z1), (x1, y0, z1), (x1, y0, z0), (x1, y1, z0)],
                 up=[(x0, y1, z0), (x0, y1, z1), (x1, y1, z1), (x1, y1, z0)], down=[(x0, y0, z1), (x0, y0, z0), (x1, y0, z0), (x1, y0, z1)])
        for k, f in e['faces'].items():
            p = np.array(c[k], float)
            if 'rotation' in e:
                r = e['rotation']; a = math.radians(r['angle']); q = p - r['origin']; s, co = math.sin(a), math.cos(a)
                M = dict(x=[[1, 0, 0], [0, co, -s], [0, s, co]], y=[[co, 0, s], [0, 1, 0], [-s, 0, co]], z=[[co, -s, 0], [s, co, 0], [0, 0, 1]])[r['axis']]
                p = q @ np.array(M).T + r['origin']
            u0, v0, u1, v1 = np.array(f['uv']) / 16
            t = o['textures'][f['texture'][1:]].split(':')[1] + '.png'
            out.append((p, np.array([(u0, v0), (u0, v1), (u1, v1), (u1, v0)]), t, f.get('tintindex', -1) == 0, 'neoforge_data' in f))
    mod[path] = out
    return out

class Raster:
    def __init__(s, w, h, view, bg):
        s.w, s.h, s.V = w, h, view
        s.c = np.zeros((h, w, 3), np.float32) + np.array(bg); s.z = np.full((h, w), 1e9, np.float32)
    def quad(s, P, UV, T, col, light, cull=True, blend=False, write=True):
        q = s.V(P)
        if (q[:, 2] < 0.05).any(): return
        for tri in ((0, 1, 2), (0, 2, 3)):
            a, b, c = q[list(tri)]
            area = (b[0] - a[0]) * (c[1] - a[1]) - (b[1] - a[1]) * (c[0] - a[0])
            if abs(area) < 1e-6 or (cull and area > 0): continue
            x0, x1 = max(0, int(min(a[0], b[0], c[0]))), min(s.w - 1, int(max(a[0], b[0], c[0])) + 1)
            y0, y1 = max(0, int(min(a[1], b[1], c[1]))), min(s.h - 1, int(max(a[1], b[1], c[1])) + 1)
            if x0 > x1 or y0 > y1: continue
            X, Y = np.meshgrid(np.arange(x0, x1 + 1) + .5, np.arange(y0, y1 + 1) + .5)
            w1 = ((X - a[0]) * (c[1] - a[1]) - (Y - a[1]) * (c[0] - a[0])) / area
            w2 = ((b[0] - a[0]) * (Y - a[1]) - (b[1] - a[1]) * (X - a[0])) / area
            w0 = 1 - w1 - w2
            iz = w0 / a[2] + w1 / b[2] + w2 / c[2]
            with np.errstate(all='ignore'): z = 1 / iz
            m = (w0 >= -1e-5) & (w1 >= -1e-5) & (w2 >= -1e-5) & (z <= s.z[y0:y1 + 1, x0:x1 + 1] + 1e-5) & (z > 0)
            if not m.any(): continue
            uv = (w0[..., None] * UV[tri[0]] / a[2] + w1[..., None] * UV[tri[1]] / b[2] + w2[..., None] * UV[tri[2]] / c[2]) * z[..., None]
            H, W = T.shape[:2]
            tx = T[np.clip((uv[..., 1] * H).astype(int), 0, H - 1), np.clip((uv[..., 0] * W).astype(int), 0, W - 1)]
            al = tx[..., 3] * col[3]
            m &= al > 0.1 if not blend else al > 0.02
            if not blend: al = np.where(tx[..., 3] > .1, 1, 0)
            sub = s.c[y0:y1 + 1, x0:x1 + 1]; rgb = tx[..., :3] * col[:3] * light
            sub[m] = (sub * (1 - al[..., None]) + rgb * al[..., None])[m]
            if write: s.z[y0:y1 + 1, x0:x1 + 1][m] = z[m]

L = np.array([.35, .85, .55]); L /= np.linalg.norm(L)
def shade(P):
    n = np.cross(P[1] - P[0], P[2] - P[0]); n = n / (np.linalg.norm(n) + 1e-9)
    return .42 + .58 * max(0, n @ L) + .1 * max(0, n[2])

def camera(kind, size):
    w, h, d = kind
    flat = h < 16
    eye = np.array([w * .55, 46 if flat else 30, d / 2 + (44 if flat else 34 + max(w, h) * .35)]); at = np.array([0, 2 if flat else h * .5, 0])
    if 'BACK' in os.environ: eye = eye * [1, 1, -1]
    f = at - eye; f /= np.linalg.norm(f); r = np.cross(f, [0, 1, 0]); r /= np.linalg.norm(r); u = np.cross(r, f)
    fov = size * (.95 if not flat else 1.05)
    if w > 40: eye = eye * [1, 1, 1.0]; fov *= .85
    return lambda P: np.stack([size / 2 + (P - eye) @ r / np.maximum(.01, (P - eye) @ f) * fov, size / 2 - (P - eye) @ u / np.maximum(.01, (P - eye) @ f) * fov, (P - eye) @ f], -1)

def render(shot, size, boxes=False):
    name, kind, color, ops = shot
    R = Raster(size, size, camera(kind, size), (.10, .12, .16))
    g = max(kind) * .8
    R.quad(np.array([(-g, 0, -g), (-g, 0, g), (g, 0, g), (g, 0, -g)], float), np.zeros((4, 2)), np.ones((1, 1, 4), np.float32), np.array([.30, .32, .37, 1]), 1, cull=False)
    tint = np.array([(color >> 16 & 255) / 255, (color >> 8 & 255) / 255, (color & 255) / 255, 1])
    def mdl(path, M, lift, blend=False):
        for P, UV, t, ti, gl in model(path):
            Q = np.c_[P - [8, 0, 8] + [0, lift, 0], np.ones(4)] @ M.T
            R.quad(Q[:, :3], UV, texture(t), tint if ti else np.ones(4), 1.08 if gl else shade(Q[:, :3]), blend=blend, write=not blend)
    later = []
    for o in ops:
        k = o[0]
        if k in 'MGI': 
            n = o[1]; M = np.array(o[2:18], float).reshape(4, 4).T
            f = (lambda n=n, M=M, k=k: mdl(('item/' if k == 'I' else 'task/') + n, M, 0 if k == 'I' or n.startswith('m_') else 16, k == 'G'))
            if k == 'G': later.append(f)
            else: f()
    ic = texture('entity/task/icons.png')
    for o in ops:
        if o[0] == 'Q':
            c = int(o[2]); v = np.array(o[3:], float).reshape(4, 5)
            R.quad(v[:, :3], v[:, 3:], ic, np.array([c >> 16 & 255, c >> 8 & 255, c & 255, c >> 24]) / 255, 1 if o[1] == '1' else .95, blend=True)
        if o[0] == 'T':
            s, c = float(o[1]), int(o[2]); M = np.array(o[3:19], float).reshape(4, 4).T; txt = ' '.join(o[19:])
            if not txt.strip() or s < .1: continue
            f = font(40); b = f.getbbox(txt); im = Image.new('RGBA', (b[2] + 4, 44)); ImageDraw.Draw(im).text((2, 0), txt, (255, 255, 255, 255), f)
            hw, hh = im.width / 40 * s * .62, s * .68
            P = np.c_[np.array([(-hw, hh, 0), (-hw, -hh, 0), (hw, -hh, 0), (hw, hh, 0)]), np.ones(4)] @ M.T
            R.quad(P[:, :3], np.array([(0, 0), (0, 1), (1, 1), (1, 0)]), np.asarray(im).astype(np.float32) / 255, np.array([c >> 16 & 255, c >> 8 & 255, c & 255, c >> 24]) / 255, 1, blend=True)
    for f in later: f()
    im = Image.fromarray((np.clip(R.c, 0, 1) * 255).astype(np.uint8))
    dr = ImageDraw.Draw(im); dr.text((6, 4), name, (255, 255, 255), font(15))
    if boxes:
        for o in ops:
            if o[0] != 'P': continue
            x0, y0, z0, x1, y1, z1 = map(float, o[1:7]); q = R.V(np.array([(x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)]))
            dr.polygon([(a[0], a[1]) for a in q], outline=(255, 80, 255))
    return im

def shots(path):
    out = []
    for l in open(path):
        q = l.split()
        if q[0] == 'S': n = len(q); out.append((' '.join(q[1:n - 4]), tuple(map(float, q[n - 4:n - 1])), int(q[-1]), []))
        else: out[-1][3].append(q)
    return out

if __name__ == '__main__':
    od = sys.argv[1]; flt = sys.argv[2] if len(sys.argv) > 2 else ''; size = int(sys.argv[3]) if len(sys.argv) > 3 else 330
    os.makedirs(od, exist_ok=True)
    if flt == 'items':
        import re
        names = sorted(f[:-5] for f in os.listdir(os.path.join(A, 'models/item')) if re.match(r'task_\w+_\d+\.json', f)); ims = []
        for n in names:
            I = ['I', n] + [str(x) for x in np.eye(4).T.flatten()]
            ims.append(render((n[5:], (11, 12, 8), 0xffffff, [I]), 190))
        cols = 10
    else:
        S = [s for s in shots(os.path.join(ROOT, 'out/task_preview.txt')) if any(s[0].startswith(f) for f in flt.split(','))] if flt else shots(os.path.join(ROOT, 'out/task_preview.txt'))
        from multiprocessing import Pool
        with Pool(4) as pool: ims = pool.starmap(render, [(s, size, 'BOX' in os.environ) for s in S], 1)
        cols = 5 if size < 400 else 3
    per = cols * (4 if size < 400 and flt != 'items' else 8)
    for k in range(0, len(ims), per):
        q = ims[k:k + per]; w, h = q[0].size; sh = Image.new('RGB', (w * min(cols, len(q)), h * ((len(q) + cols - 1) // cols)))
        for i, im in enumerate(q): sh.paste(im, (i % cols * w, i // cols * h))
        sh.save(os.path.join(od, f'sheet{k // per}.png')); print(os.path.join(od, f'sheet{k // per}.png'), sh.size)
