"""Voxel-model kit for item.py: boxes painted per texel in 3D, packed atlases, element JSON and a small software renderer.

Units are model pixels (1/16 block). Textures carry 4 texels per unit, i.e. 64 per block. Everything is deterministic.
Items are modelled at world size: forward is -Z, up is +Y.
"""
import json, math, zlib
import numpy as np
from PIL import Image

TPU = 4
FACES = {  # name: (normal, uv -> xyz builder)
    'north': (0, 0, -1), 'south': (0, 0, 1), 'west': (-1, 0, 0), 'east': (1, 0, 0), 'up': (0, 1, 0), 'down': (0, -1, 0)}


def rgb(c):
    if isinstance(c, int): return np.array([(c >> 16) & 255, (c >> 8) & 255, c & 255], float)
    return np.array(c, float)


def mix(a, b, t): return rgb(a) * (1 - t) + rgb(b) * t


class Ctx:
    """One face while it is painted: position arrays x y z (model space, after element rotation), texel u v, size w h."""
    def __init__(s, P, L, n, face, w, h, rng):
        s.x, s.y, s.z = P[..., 0], P[..., 1], P[..., 2]
        s.lx, s.ly, s.lz = L[..., 0], L[..., 1], L[..., 2]
        s.n, s.face, s.w, s.h, s.rng = n, face, w, h, rng
        s.v, s.u = np.mgrid[0:h, 0:w]
        s.img = None

    def put(s, mask, color, a=None):
        mask = np.broadcast_to(mask, (s.h, s.w))
        s.img[mask, :3] = rgb(color)
        if a is not None: s.img[mask, 3] = a

    def mul(s, mask, k):
        mask = np.broadcast_to(mask, (s.h, s.w))
        s.img[mask, :3] = np.clip(s.img[mask, :3] * k, 0, 255)


class Mat:
    def __init__(s, color, kind='plastic', noise=.025, edge=.13, alpha=255, glow=False, fn=None, grad=.08):
        s.color, s.kind, s.noise, s.edge, s.alpha, s.glow, s.fn, s.grad = color, kind, noise, edge, alpha, glow, fn, grad

    def but(s, **k):
        m = Mat(s.color, s.kind, s.noise, s.edge, s.alpha, s.glow, s.fn, s.grad)
        for a, b in k.items(): setattr(m, a, b)
        return m

    def paint(s, c, seam=False):
        h, w = c.h, c.w
        img = np.zeros((h, w, 4)); img[..., :3] = rgb(s.color); img[..., 3] = s.alpha
        k = np.ones((h, w))
        if not s.glow:
            k += (c.rng.random((h, w)) - .5) * 2 * s.noise
            if h > 2: k += s.grad * (.5 - (c.v + .5) / h)
            if s.kind == 'metal':
                row = c.rng.random((h, 1)) if w >= h else c.rng.random((1, w))
                k += (row - .5) * .09
                d = (c.u + c.v) % 23
                if min(w, h) > 5: k += np.where(d < 3, .10, 0) + np.where(d == 5, .06, 0)
            elif s.kind == 'wood':
                ax = c.u if h >= w else c.v
                g = c.rng.random(max(h, w) + 1)[ax]
                k += (g - .5) * .22
                k += np.where(c.rng.random((h, w)) < .04, -.12, 0)
            elif s.kind == 'fabric':
                k += np.where((c.u + c.v) % 2 == 0, .045, -.045)
            elif s.kind == 'rubber':
                k += np.where((c.u % 3 == 0) & (c.v % 3 == 0), .05, 0)
            if s.edge and w > 2 and h > 2:
                k[0, :] += s.edge; k[-1, :] -= s.edge
                if not seam: k[1:-1, 0] += s.edge * .55; k[1:-1, -1] -= s.edge * .55
        img[..., :3] = np.clip(img[..., :3] * k[..., None], 0, 255)
        if s.kind == 'glass':
            d = c.u - c.v * .6
            hi = ((d % 14) < 2) & (min(w, h) > 3)
            img[hi, :3] = np.clip(img[hi, :3] + 60, 0, 255); img[hi, 3] = np.minimum(255, img[hi, 3] + 50)
            if not seam and w > 3 and h > 3:
                e = (c.u == 0) | (c.v == 0) | (c.u == w - 1) | (c.v == h - 1)
                img[e, :3] = np.clip(img[e, :3] + 35, 0, 255); img[e, 3] = np.minimum(255, img[e, 3] + 70)
        c.img = img
        if s.fn: s.fn(c)
        return np.clip(c.img, 0, 255).astype(np.uint8)


def rot_matrix(axis, deg):
    a = math.radians(deg); c, s = math.cos(a), math.sin(a)
    return np.array({'x': [[1, 0, 0], [0, c, -s], [0, s, c]], 'y': [[c, 0, s], [0, 1, 0], [-s, 0, c]], 'z': [[c, -s, 0], [s, c, 0], [0, 0, 1]]}[axis])


def euler(x, y, z): return rot_matrix('x', x) @ rot_matrix('y', y) @ rot_matrix('z', z)


class Box:
    __slots__ = ('a', 'b', 'mat', 'rot', 'part', 'seam', 'skip', 'faces')

    def __init__(s, a, b, mat, rot, part, seam, skip):
        s.a, s.b = np.minimum(a, b).astype(float), np.maximum(a, b).astype(float)
        s.mat, s.rot, s.part, s.seam, s.skip, s.faces = mat, rot, part, seam, skip, {}

    def xf(s, P):
        if not s.rot: return P
        ax, ang, o = s.rot
        return (P - np.array(o, float)) @ rot_matrix(ax, ang).T + np.array(o, float)

    def corners(s, f):
        (x0, y0, z0), (x1, y1, z1) = s.a, s.b  # top-left, top-right, bottom-right, bottom-left of the texture
        return np.array({'north': [(x1, y1, z0), (x0, y1, z0), (x0, y0, z0), (x1, y0, z0)],
                         'south': [(x0, y1, z1), (x1, y1, z1), (x1, y0, z1), (x0, y0, z1)],
                         'west': [(x0, y1, z0), (x0, y1, z1), (x0, y0, z1), (x0, y0, z0)],
                         'east': [(x1, y1, z1), (x1, y1, z0), (x1, y0, z0), (x1, y0, z1)],
                         'up': [(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)],
                         'down': [(x0, y0, z1), (x1, y0, z1), (x1, y0, z0), (x0, y0, z0)]}[f], float)


class Model:
    def __init__(s, id):
        s.id, s.boxes, s.part, s.parts = id, [], 'body', {}

    def seed(s, i): return zlib.crc32(f'{s.id}/{i}'.encode())

    def box(s, x0, y0, z0, x1, y1, z1, mat, rot=None, seam=False, skip=()):
        s.boxes.append(Box((x0, y0, z0), (x1, y1, z1), mat, rot, s.part, seam, skip)); return s

    def cbox(s, cx, cy, cz, sx, sy, sz, mat, rot=None, **k):
        return s.box(cx - sx / 2, cy - sy / 2, cz - sz / 2, cx + sx / 2, cy + sy / 2, cz + sz / 2, mat, rot, **k)

    def cyl(s, x, y, z, r, h, mat, axis='y', n=8):
        """Solid octagonal (n=8) or 16-sided prism; x y z is the centre of the low end along axis."""
        w = r * math.tan(math.pi / n) * 1.002
        angs = [0, 45] if n == 8 else [0, 22.5, 45, -22.5]
        for i, a in enumerate(angs):
            e = .012 * i
            for hu, hv in ((w, r), (r, w)):
                e2 = e + (.006 if hu > hv else 0)
                rot = (axis, a, (x, y, z)) if a else None
                if axis == 'y': s.box(x - hu, y + e2, z - hv, x + hu, y + h - e2, z + hv, mat, rot, True)
                elif axis == 'x': s.box(x + e2, y - hu, z - hv, x + h - e2, y + hu, z + hv, mat, rot, True)
                else: s.box(x - hu, y - hv, z + e2, x + hu, y + hv, z + h - e2, mat, rot, True)
        return s

    def tube(s, x, y, z, r, h, t, mat, axis='y', n=8):
        """Hollow prism with wall thickness t."""
        w = r * math.tan(math.pi / n)
        for i, a in enumerate([0, 45] if n == 8 else [0, 22.5, 45, -22.5]):
            rot = (axis, a, (x, y, z)) if a else None
            e = .01 * i
            for sg in (-1, 1):
                p, q = sorted((sg * r, sg * (r - t)))
                if axis == 'y':
                    s.box(x - w, y + e, z + p, x + w, y + h - e, z + q, mat, rot, True)
                    s.box(x + p, y + e, z - w, x + q, y + h - e, z + w, mat, rot, True)
                elif axis == 'z':
                    s.box(x - w, y + p, z + e, x + w, y + q, z + h - e, mat, rot, True)
                    s.box(x + p, y - w, z + e, x + q, y + w, z + h - e, mat, rot, True)
                else:
                    s.box(x + e, y - w, z + p, x + h - e, y + w, z + q, mat, rot, True)
                    s.box(x + e, y + p, z - w, x + h - e, y + q, z + w, mat, rot, True)
        return s

    def shell(s, x, y, z, r, h, mat, axis='y'):
        """Glass cylinder: one thin wall layer, so translucent faces never stack up inside."""
        return s.tube(x, y, z, r, h, .1, mat, axis)

    def ball(s, x, y, z, r, mat, step=.5, sy=1.0):
        """Voxel sphere: nested boxes whose corners touch the sphere."""
        seen = set()
        n = int(round(r / step))
        for i in range(1, n + 1):
            for j in range(i, n + 1):
                a, b = i * step, j * step
                q = r * r + step * r * .55 - a * a - b * b
                if q <= 0: continue
                c = math.floor(math.sqrt(q) / step + .5) * step
                if c < b: continue
                for t in {(a, b, c), (a, c, b), (b, a, c), (b, c, a), (c, a, b), (c, b, a)}: seen.add(t)
        keep = [t for t in seen if not any(o != t and all(o[k] >= t[k] for k in range(3)) for o in seen)]
        for a, b, c in sorted(keep): s.box(x - a, y - b * sy, z - c, x + a, y + b * sy, z + c, mat, None, True)
        return s

    def in_part(s, name, pivot):
        s.part = name; s.parts[name] = [float(p) for p in pivot]; return s

    def body(s): s.part = 'body'; return s

    # ---- geometry helpers
    def bounds(s, parts=None):
        pts = np.concatenate([b.xf(b.corners(f)) for b in s.boxes if parts is None or b.part in parts for f in ('up', 'down')])
        return pts.min(0), pts.max(0)

    def _hidden(s, b, f, quad):
        n = np.array(FACES[f], float)
        for o in s.boxes:
            if o is b or o.rot or o.part != b.part or o.mat.alpha < 255: continue
            if b.rot: continue
            q = quad + n * .02
            if (q >= o.a - 1e-6).all() and (q <= o.b + 1e-6).all(): return True
        return False

    def bake(s):
        """Paint and pack every visible face. Returns the atlas image."""
        tiles = []
        for i, b in enumerate(s.boxes):
            for f, n in FACES.items():
                if f in b.skip: continue
                q = b.corners(f)
                if s._hidden(b, f, q): continue
                su, sv = np.linalg.norm(q[1] - q[0]), np.linalg.norm(q[3] - q[0])
                if su < 1e-4 or sv < 1e-4: continue
                w, h = max(1, int(round(su * TPU))), max(1, int(round(sv * TPU)))
                gu, gv = (np.arange(w) + .5) / w, (np.arange(h) + .5) / h
                L = q[0] + gu[None, :, None] * (q[1] - q[0]) + gv[:, None, None] * (q[3] - q[0])
                nn = np.array(n, float)
                if b.rot: nn = rot_matrix(b.rot[0], b.rot[1]) @ nn
                c = Ctx(b.xf(L), L, nn, f, w, h, np.random.default_rng(s.seed(f'{i}{f}')))
                tiles.append((b, f, b.mat.paint(c, b.seam)))
        cache, uniq = {}, []
        for b, f, im in tiles:
            key = (im.shape, im.tobytes())
            if key not in cache: cache[key] = len(uniq); uniq.append(im)
        order = sorted(range(len(uniq)), key=lambda k: (-uniq[k].shape[0], -uniq[k].shape[1], k))
        area = sum((u.shape[0] + 2) * (u.shape[1] + 2) for u in uniq)
        for W, H in [(16, 16), (32, 16), (32, 32), (64, 32), (64, 64), (128, 64), (128, 128), (256, 128), (256, 256), (512, 256), (512, 512)]:
            if W * H < area: continue
            pos, x, y, rowh, ok = {}, 0, 0, 0, True
            for k in order:
                h, w = uniq[k].shape[0] + 2, uniq[k].shape[1] + 2
                if w > W: ok = False; break
                if x + w > W: x, y, rowh = 0, y + rowh, 0
                if y + h > H: ok = False; break
                pos[k] = (x, y); x += w; rowh = max(rowh, h)
            if ok: break
        else: raise ValueError(s.id + ' atlas too large')
        atlas = np.zeros((H, W, 4), np.uint8)
        for k, (x, y) in pos.items():
            im = np.pad(uniq[k], ((1, 1), (1, 1), (0, 0)), 'edge'); atlas[y:y + im.shape[0], x:x + im.shape[1]] = im
        for b, f, im in tiles:
            x, y = pos[cache[(im.shape, im.tobytes())]]
            b.faces[f] = (x + 1, y + 1, x + 1 + im.shape[1], y + 1 + im.shape[0])
        s.atlas, s.size = atlas, (W, H)
        return Image.fromarray(atlas, 'RGBA')

    def elements(s, part):
        out, W, H = [], *s.size
        bs = [b for b in s.boxes if b.part == part]
        for b in sorted(bs, key=lambda b: b.mat.alpha < 255):  # translucent last
            if not b.faces: continue
            e = {'from': [round(float(v), 4) for v in b.a], 'to': [round(float(v), 4) for v in b.b]}
            if b.rot: e['rotation'] = {'origin': [round(float(v), 4) for v in b.rot[2]], 'axis': b.rot[0], 'angle': b.rot[1]}
            if b.mat.glow: e['neoforge_data'] = {'block_light': 15, 'sky_light': 15}; e['shade'] = False
            e['faces'] = {f: {'uv': [round(u[0] * 16 / W, 5), round(u[1] * 16 / H, 5), round(u[2] * 16 / W, 5), round(u[3] * 16 / H, 5)], 'texture': '#t'}
                          for f, u in b.faces.items()}
            out.append(e)
        return out


# ---------------------------------------------------------------- software renderer

LIGHTS = [(np.array([.35, .85, .5]) / np.linalg.norm([.35, .85, .5]), .62), (np.array([-.6, .25, .55]) / np.linalg.norm([-.6, .25, .55]), .28)]


def render(canvas, zbuf, quads, M, ox, oy, scale, persp=None):
    """Draws baked quads. M is 3x4 model->view (x right, y up, z toward viewer). persp = focal length, or None for orthographic."""
    H, W = zbuf.shape
    for corners, n, atlas, uv, glow in quads:
        P = corners @ M[:, :3].T + M[:, 3]
        N = M[:, :3] @ n; N = N / (np.linalg.norm(N) + 1e-9)
        if persp:
            if (P[:, 2] > -.02).any(): continue
            if np.dot(N, P.mean(0)) > 0: continue
            S = np.stack([ox + P[:, 0] / -P[:, 2] * persp, oy - P[:, 1] / -P[:, 2] * persp], 1)
        else:
            if N[2] <= .001: continue
            S = np.stack([ox + P[:, 0] * scale, oy - P[:, 1] * scale], 1)
        x0, y0 = np.maximum(np.floor(S.min(0)).astype(int), 0); x1 = min(W, int(S[:, 0].max()) + 2); y1 = min(H, int(S[:, 1].max()) + 2)
        if x1 <= x0 or y1 <= y0: continue
        # homography from screen to face uv
        src = np.array([(0, 0), (1, 0), (1, 1), (0, 1)], float)
        A = []
        for (sx, sy), (u, v) in zip(S, src):
            A.append([sx, sy, 1, 0, 0, 0, -u * sx, -u * sy, -u]); A.append([0, 0, 0, sx, sy, 1, -v * sx, -v * sy, -v])
        try: h = np.linalg.svd(np.array(A))[2][-1].reshape(3, 3)
        except np.linalg.LinAlgError: continue
        yy, xx = np.mgrid[y0:y1, x0:x1]; X, Y = xx + .5, yy + .5
        w = h[2, 0] * X + h[2, 1] * Y + h[2, 2]
        with np.errstate(all='ignore'):
            u, v = (h[0, 0] * X + h[0, 1] * Y + h[0, 2]) / w, (h[1, 0] * X + h[1, 1] * Y + h[1, 2]) / w
        ins = (u >= 0) & (u < 1) & (v >= 0) & (v < 1)
        if not ins.any(): continue
        Z = P[0, 2] + u * (P[1, 2] - P[0, 2]) + v * (P[3, 2] - P[0, 2])
        zb = zbuf[y0:y1, x0:x1]; ins &= Z > zb + 1e-5
        if not ins.any(): continue
        tx = (uv[0] + np.clip(u, 0, .9999) * (uv[2] - uv[0]))[ins].astype(int); ty = (uv[1] + np.clip(v, 0, .9999) * (uv[3] - uv[1]))[ins].astype(int)
        c = atlas[ty, tx].astype(float); a = c[:, 3:] / 255
        k = 1.0 if glow else .42 + sum(max(0, N @ d) * s for d, s in LIGHTS)
        dst = canvas[y0:y1, x0:x1]; dst[ins] = dst[ins] * (1 - a) + np.clip(c[:, :3] * k, 0, 255) * a
        solid = np.zeros_like(ins); solid[ins] = a[:, 0] > .95
        zb[solid] = Z[solid]


def quads_of(m, parts=None, xf=None):
    out = []
    for b in sorted(m.boxes, key=lambda b: b.mat.alpha < 255):
        if parts is not None and b.part not in parts: continue
        for f, uv in b.faces.items():
            q = b.xf(b.corners(f)); n = np.array(FACES[f], float)
            if b.rot: n = rot_matrix(b.rot[0], b.rot[1]) @ n
            if xf and b.part in xf: R, o = xf[b.part]; q = q @ R.T + o; n = R @ n
            out.append((q, n, m.atlas, uv, b.mat.glow))
    return out


def thumb(m, R, px, ss=2, bg=(34, 40, 54)):
    S = px * ss; can = np.zeros((S, S, 3)); can[:] = bg; z = np.full((S, S), -1e9)
    lo, hi = m.bounds(); c = (lo + hi) / 2
    pts = np.array([[x, y, k] for x in (lo[0], hi[0]) for y in (lo[1], hi[1]) for k in (lo[2], hi[2])]) - c
    pr = pts @ R.T; ext = max(np.ptp(pr[:, 0]), np.ptp(pr[:, 1]))
    render(can, z, quads_of(m), np.hstack([R, (-R @ c)[:, None]]), S / 2, S / 2, S * .88 / ext)
    return Image.fromarray(can.astype(np.uint8)).resize((px, px), Image.LANCZOS)
