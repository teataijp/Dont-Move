#!/usr/bin/env python3
"""Deterministic art for the task module: baked face textures, fixture and item models, and the display icon sheet.
Run: python3 -I tools/assets/task.py        Geometry is in sixteenths of a block, centred on x and z, +z toward the user."""
import json, math, os, sys, zlib
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
A = os.path.join(ROOT, 'src/main/resources/assets/dontmove')
SHEET = 512
D = 4  # texels per sixteenth: 64 per block

def rgb(h): h = h.lstrip('#'); return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))
MARKS = ['FF4B5C', '3D8BFF', 'FFC53D', '43E07A', 'B06CFF']
BASE = dict(ivory='E9E6DE', white='F4F5F6', black='262A33', dark='3A404C', alu='AEB7C2', steel='7F8A98', rubber='1C1F26', copper='C77B45',
            wood='9A6B42', soil='4B3426', leaf='3FA45B', stem='5E8E3E', screen='0A1424', paper='EFE7D2', bun='D9974A', bunin='F0D29A', lettuce='78C84A',
            tomato='E0412F', cheese='FFC63A', raw='D9666B', cooked='7A4327', burnt='231C1B', fish='F2B79A', fishc='E3A55C', tan='CDB08A')

# ---------------------------------------------------------------- face painter
def noise(w, h, seed, amp):
    r = np.random.default_rng(seed)
    n = r.normal(0, 1, (h // 2 + 1, w // 2 + 1)).repeat(2, 0).repeat(2, 1)[:h, :w]
    return n * amp

def mat_seed(s): return zlib.crc32(s.encode())

def face(mat, w, h):
    """RGBA image for one face, w x h texels, with its own bevel so every box reads as a machined part."""
    seed = mat_seed(f'{mat}{w}{h}')
    y, x = np.mgrid[0:h, 0:w]
    a = np.full((h, w), 255.0)
    kind, _, arg = mat.partition(':')
    if kind in ('tintglow', 'glow'):
        c = np.array((255, 255, 255) if kind == 'tintglow' else rgb(arg), float)
        edge = np.minimum(np.minimum(x, w - 1 - x), np.minimum(y, h - 1 - y))
        core = np.clip(edge / max(1.0, min(w, h) / 3), 0, 1)
        img = c[None, None] * (0.80 + 0.20 * core)[..., None] + 26 * core[..., None]
        return pack_img(img, a)
    if kind in ('mark', 'markglow'):
        # Crisp symbol cut out of the sheet: triangle, square, circle, diamond, star.
        i = int(arg); q = 4; im = Image.new('L', (w * q, h * q)); d = ImageDraw.Draw(im); W, H = w * q - 1, h * q - 1
        if i == 0: d.polygon([(W / 2, 0), (W, H), (0, H)], fill=255)
        elif i == 1: d.rectangle([W * .06, H * .06, W * .94, H * .94], fill=255)
        elif i == 2: d.ellipse([0, 0, W, H], fill=255)
        elif i == 3: d.polygon([(W / 2, 0), (W, H / 2), (W / 2, H), (0, H / 2)], fill=255)
        else: d.polygon([(W / 2 + (W / 2 if k % 2 == 0 else W * .21) * math.sin(k * math.pi / 5), H * .53 - (H * .53 if k % 2 == 0 else H * .22) * math.cos(k * math.pi / 5)) for k in range(10)], fill=255)
        on = np.asarray(im.resize((w, h), Image.BOX)) > 127
        img = np.repeat(np.repeat(np.array(rgb(MARKS[i]), float)[None, None], h, 0), w, 1) * (1.08 - .16 * y / h)[..., None]
        return pack_img(img, np.where(on, 255.0, 0.0))
    if kind in ('flat', 'flatglow'):
        return pack_img(np.repeat(np.repeat(np.array(rgb(arg), float)[None, None], h, 0), w, 1), a)
    if kind == 'glass':
        c = np.array(rgb(arg or 'BFE8F5'), float)
        img = np.repeat(np.repeat(c[None, None], h, 0), w, 1)
        a[:] = 58
        streak = ((x + (h - y)) % 40) / 40
        a += np.where((streak > .18) & (streak < .30), 46, 0)
        e = (x < 2) | (x >= w - 2) | (y < 2) | (y >= h - 2)
        a[e] = 150; img[e] = np.minimum(255, img[e] * 1.12)
        return pack_img(img, a)
    tint = kind == 'tint'
    base = np.array((214, 214, 214) if tint else rgb(arg) if kind == 'c' else rgb(BASE.get(kind, 'E9E6DE')), float)
    img = np.repeat(np.repeat(base[None, None], h, 0), w, 1)
    lum = base.mean() / 255
    img *= (1.045 - 0.10 * y / max(1, h - 1))[..., None]
    img += noise(w, h, seed, 1.6 + 2.2 * lum)[..., None]
    if kind in ('alu', 'steel', 'copper'):
        r = np.random.default_rng(seed)
        img += r.normal(0, 5, (h, 1))[..., None]
    if kind == 'wood':
        img += (np.sin(y * 0.9 + np.sin(x * 0.12) * 2) * 9)[..., None]
    if kind in ('soil', 'leaf', 'lettuce', 'raw', 'cooked', 'burnt', 'bun'):
        r = np.random.default_rng(seed)
        blot = r.normal(0, 1, (h // 4 + 1, w // 4 + 1)).repeat(4, 0).repeat(4, 1)[:h, :w]
        img += (blot * (13 if kind in ('soil', 'burnt') else 9))[..., None]
    if kind == 'vent':
        img[:] = np.array(rgb('3A404C'), float)
        img[(y % 8) < 4] = np.array(rgb('14171D'), float)
        img[(y % 8) == 4] = np.array(rgb('68717F'), float)
    if kind == 'hazard':
        s = ((x + y) // 10) % 2
        img = np.where(s[..., None] == 0, np.array(rgb('F5C327'), float), np.array(rgb('23262D'), float)) + noise(w, h, seed, 3)[..., None]
    if kind == 'rib':
        base = np.array(rgb(arg or '3A404C'), float)
        img = base[None, None] * (0.8 + 0.35 * (np.sin(x * math.pi / 4) > 0))[..., None]
    if kind == 'screen':
        g = ((x % 8 == 0) | (y % 8 == 0)) * 7
        img += g[..., None] * np.array([.5, 1, 1.3])
    if kind == 'scales':
        base = np.array(rgb(arg), float)
        img = base[None, None] * (0.86 + 0.2 * (((x // 4 + (y // 4) % 2) % 2)))[..., None]
    # Panel seam and screws on big light plates.
    if kind in ('ivory', 'white', 'dark', 'black', 'tint') and w >= 44 and h >= 28:
        k = 5
        on = ((x == k) | (x == w - 1 - k)) & (y >= k) & (y < h - k) | ((y == k) | (y == h - 1 - k)) & (x >= k) & (x < w - k)
        img[on] *= 0.80 if lum > .3 else 0.62
        off = ((x == k + 1) & (y > k) & (y < h - k)) | ((y == k + 1) & (x > k) & (x < w - k))
        img[off] = np.minimum(255, img[off] * 1.07 + 4)
        for sx in (9, w - 11):
            for sy in (9, h - 11): img[sy:sy + 2, sx:sx + 2] *= 0.72
    if min(w, h) >= 5 and kind not in ('soil', 'glass', 'screen'):
        hi, lo = 1.16, 0.74
        img[0, :] = np.minimum(255, img[0, :] * hi + 10); img[:, 0] = np.minimum(255, img[:, 0] * (hi - .04) + 6)
        img[-1, :] *= lo; img[:, -1] *= lo + .06
        if min(w, h) >= 16: img[-2, :] *= 0.9
    return pack_img(img, a)

def pack_img(img, a):
    return Image.fromarray(np.dstack([np.clip(img, 0, 255), a]).astype(np.uint8), 'RGBA')

class Sheets:
    """Shelf packer. Faces with the same material and size share one rectangle."""
    def __init__(self): self.faces = {}; self.order = []
    def want(self, mat, w, h):
        w, h = max(1, round(w * D)), max(1, round(h * D))
        k = (mat, w, h)
        if k not in self.faces: self.faces[k] = None; self.order.append(k)
        return k
    def build(self):
        self.imgs = []
        x = y = row = 0; cur = None
        for k in sorted(self.order, key=lambda q: (-q[2], -q[1], q[0])):
            _, w, h = k
            if w > SHEET - 4: raise SystemExit(f'face too wide {k}')
            if cur is None or x + w + 4 > SHEET:
                x = 0; y += row; row = 0
            if cur is None or y + h + 4 > SHEET:
                cur = Image.new('RGBA', (SHEET, SHEET)); self.imgs.append(cur); x = y = row = 0
            f = face(*k)
            # Two texels of bleed keep mipmaps clean.
            big = Image.new('RGBA', (w + 4, h + 4)); n = np.asarray(f)
            big = Image.fromarray(np.pad(n, ((2, 2), (2, 2), (0, 0)), mode='edge'), 'RGBA')
            cur.paste(big, (x, y))
            self.faces[k] = (len(self.imgs) - 1, x + 2, y + 2, w, h)
            x += w + 4; row = max(row, h + 4)
        for i, im in enumerate(self.imgs): save(im, f'textures/block/task/sheet{i}.png')
        for f in os.listdir(os.path.join(A, 'textures/block/task')):
            if f.startswith('sheet') and int(f[5:-4]) >= len(self.imgs): os.remove(os.path.join(A, 'textures/block/task', f))

SH = Sheets()
MODELS = {}

def save(im, path):
    p = os.path.join(A, path); os.makedirs(os.path.dirname(p), exist_ok=True); im.save(p, optimize=True)

class Model:
    def __init__(self, name, item=False, display=None):
        self.name, self.item, self.display, self.el = name, item, display, []
        MODELS[name] = self
    def b(self, x0, y0, z0, x1, y1, z1, mat, rot=None, faces=None, skip=''):
        """Box. rot = (axis, angle, (ox, oy, oz)). faces overrides materials by direction letter n s e w u d."""
        lo, hi = [min(x0, x1), min(y0, y1), min(z0, z1)], [max(x0, x1), max(y0, y1), max(z0, z1)]
        w, h, d = (hi[i] - lo[i] for i in range(3))
        fs = {}
        for k, size in dict(n=(w, h), s=(w, h), e=(d, h), w=(d, h), u=(w, d), d=(w, d)).items():
            if k in skip or size[0] <= 0 or size[1] <= 0: continue
            m = (faces or {}).get(k, mat)
            if m: fs[k] = (m, SH.want(m, *size))
        self.el.append((lo, hi, rot, fs))
        return self
    def cyl(self, cx, cy, cz, r, l, mat, axis='y', cap=None):
        """Octagonal prism of length l starting at the given centre of its lower face."""
        s = r * 0.4142
        for i, (ang, wide) in enumerate(((0, 1), (0, 0), (45, 1), (-45, 1))):
            a, b = (r, s) if wide else (s, r)
            e = i * 0.012
            rot = (axis, ang, (cx, cy, cz)) if ang else None
            if axis == 'y': self.b(cx - a, cy - e, cz - b, cx + a, cy + l + e, cz + b, mat, rot, cap and dict(u=cap))
            elif axis == 'z': self.b(cx - a, cy - b, cz - e, cx + a, cy + b, cz + l + e, mat, rot, cap and dict(s=cap))
            else: self.b(cx - e, cy - a, cz - b, cx + l + e, cy + a, cz + b, mat, rot, cap and dict(e=cap))
        return self
    def base(self, w, d, glow=True):
        self.b(-w / 2, 0, -d / 2, w / 2, 2, d / 2, 'black')
        if glow: self.b(-w / 2 + .6, 2, -d / 2 + .6, w / 2 - .6, 2.6, d / 2 - .6, 'tintglow').b(-w / 2 + 1.5, 2.6, -d / 2 + 1.5, w / 2 - 1.5, 2.9, d / 2 - 1.5, 'dark')
        return self
    def json(self):
        name = dict(n='north', s='south', e='east', w='west', u='up', d='down')
        used, out = {}, []
        # Model space only reaches 32 up, so standing machinery is stored 16 lower and the renderer lifts it back.
        dy = 0 if self.item or self.name.startswith('m_') else 16
        for lo, hi, rot, fs in self.el:
            e = dict([('from', [r3(lo[0] + 8), r3(lo[1] - dy), r3(lo[2] + 8)]), ('to', [r3(hi[0] + 8), r3(hi[1] - dy), r3(hi[2] + 8)])])
            for v in e['from'] + e['to']:
                if v < -16 or v > 32: raise SystemExit(f'{self.name}: {v} outside model space')
            if rot and rot[1] not in (-45, -22.5, 0, 22.5, 45): raise SystemExit(f'{self.name}: angle {rot[1]} is not allowed')
            if rot: e['rotation'] = dict(origin=[r3(rot[2][0] + 8), r3(rot[2][1] - dy), r3(rot[2][2] + 8)], axis=rot[0], angle=rot[1])
            e['faces'] = {}
            for k, (m, key) in fs.items():
                s, x, y, w, h = SH.faces[key]
                used[s] = 1
                q = 16 / SHEET
                f = dict(uv=[r3(x * q, 5), r3(y * q, 5), r3((x + w) * q, 5), r3((y + h) * q, 5)], texture=f'#s{s}')
                if m.startswith('tint'): f['tintindex'] = 0
                if 'glow' in m: f['neoforge_data'] = dict(block_light=15, sky_light=15)
                e['faces'][name[k]] = f
            out.append(e)
        first = min(used) if used else 0
        o = dict(textures=dict([(f's{s}', f'dontmove:block/task/sheet{s}') for s in sorted(used)] + [('particle', f'dontmove:block/task/sheet{first}')]), elements=out)
        if self.item: o = dict(parent='block/block', display=self.display or DISPLAY) | o
        return o

def r3(v, n=4): v = round(float(v), n); return int(v) if v == int(v) else v

DISPLAY = dict(
    thirdperson_righthand=dict(rotation=[75, 0, 0], translation=[0, 2.5, 1.5], scale=[.62, .62, .62]),
    thirdperson_lefthand=dict(rotation=[75, 0, 0], translation=[0, 2.5, 1.5], scale=[.62, .62, .62]),
    firstperson_righthand=dict(rotation=[4, -12, 0], translation=[0, 3.5, 0], scale=[.68, .68, .68]),
    firstperson_lefthand=dict(rotation=[4, 12, 0], translation=[0, 3.5, 0], scale=[.68, .68, .68]),
    ground=dict(rotation=[0, 0, 0], translation=[0, 2, 0], scale=[.6, .6, .6]),
    gui=dict(rotation=[24, -34, 0], translation=[0, 0, 0], scale=[.85, .85, .85]),
    fixed=dict(rotation=[0, 180, 0], translation=[0, 0, 0], scale=[1, 1, 1]))
NONE = dict(rotation=[0, 0, 0], translation=[0, 0, 0], scale=[1, 1, 1])

# ---------------------------------------------------------------- shared furniture
def shape(m, i, cx, cy, z, s, glow=True, depth=.5):
    """Mark 0..4 on a front face, so marks work without colour."""
    m.b(cx - s, cy - s, z + depth * .5, cx + s, cy + s, z + depth * .5 + .02, f"{'markglow' if glow else 'mark'}:{i}", skip='nweud')

def rear(m, w, y0, y1, z, rot=None):
    """Service side for machinery that stands free in a room: recessed panel, louvres, cable run and lit edges."""
    m.b(-w / 2, y0, z - .5, w / 2, y1, z, 'black', rot)
    h = y1 - y0
    m.b(-w * .34, y0 + h * .2, z - .9, w * .12, y1 - h * .2, z - .5, 'vent', rot).b(w * .2, y0 + h * .2, z - .9, w * .36, y1 - h * .2, z - .5, 'alu', rot)
    for s in (-1, 1): m.b(s * w * .46, y0 + h * .1, z - .7, s * w * .42, y1 - h * .1, z - .5, 'tintglow', rot)

def kiosk(name, extra=None):
    m = Model(name).base(20, 13)
    m.b(-5, 2.6, -4.5, 5, 16, 2, 'ivory').b(-5.6, 4, -3, 5.6, 14, .4, 'black')
    m.b(-1, 5, 2, 1, 13, 2.3, 'tintglow')
    r = ('x', -22.5, (0, 15, -1))
    m.b(-13.4, 14.4, -3.4, 13.4, 30.6, -.4, 'ivory', r).b(-12.7, 15.1, -.4, 12.7, 29.9, .4, 'black', r).b(-11.8, 15.8, .4, 11.8, 29.2, .7, 'screen', r)
    m.b(-13.6, 16.5, -2.6, -13.2, 28.5, -1.2, 'tintglow', r).b(13.2, 16.5, -2.6, 13.6, 28.5, -1.2, 'tintglow', r)
    m.b(-4, 14.1, -.6, 4, 14.9, .3, 'tintglow', r)
    if extra: extra(m)
    rear(m, 23, 16, 29, -3.4, r)
    return m

def wall(name):
    m = Model(name)
    for s in (-1, 1): m.b(s * 14.5, 0, -4, s * 10.5, 2, 4, 'black').b(s * 13.5, 2, -1.8, s * 11.5, 9, .8, 'alu')
    m.b(-16, 8, -2.4, 16, 32, .6, 'ivory').b(-15.4, 8.8, .6, 15.4, 31.4, 1.4, 'black').b(-14.6, 9.6, 1.4, 14.6, 30.8, 1.6, 'screen')
    m.b(-16, 31.4, -.6, 16, 32, 1.7, 'tintglow').b(-6, 7.3, -1.4, 6, 8.2, .4, 'tintglow')
    for s in (-1, 1): m.b(s * 16, 11, -1.5, s * 15.2, 29, 1.7, 'black')
    rear(m, 28, 10.5, 30, -2.4)
    return m

def rack(name):
    m = Model(name).base(30, 13)
    m.b(-14, 2.6, -5.5, 14, 6, 5, 'ivory').b(-14, 6, -5.5, 14, 23, -3.5, 'ivory').b(-14.6, 2.6, -5.8, -13.4, 24, 3, 'black').b(13.4, 2.6, -5.8, 14.6, 24, 3, 'black')
    m.b(-13.4, 22.4, -4.6, 13.4, 23.6, -1.5, 'black').b(-12, 21.9, -3.4, 12, 22.4, -2.4, 'tintglow')
    for i in range(3):
        x = -9 + 9 * i
        m.b(x - 3.6, 6, -3.4, x + 3.6, 7, 3.6, 'dark').b(x - 4.1, 6, 3.6, x + 4.1, 8.4, 4.4, 'alu')
        shape(m, i, x, 4.3, 5, 1.2)
    return m

# ---------------------------------------------------------------- fixtures
def fixtures():
    kiosk('kiosk')
    def lever_box(m): m.b(13.5, 6, -4, 18, 22, 3, 'black').b(14.4, 8, 3, 17.1, 20, 3.4, 'hazard').b(13, 2, -3, 17, 6, 2, 'ivory')
    kiosk('kiosk_breaker', lever_box)
    Model('m_breaker').b(-1.6, -1, -.8, 1.6, 1, .8, 'alu').b(-.8, 0, 0, .8, 7, 1.6, 'steel').b(-2.6, 6.4, -.4, 2.6, 8.6, 2, 'c:E23B45')
    wall('wall')

    # 01
    m = Model('dispenser').base(31, 15)
    m.b(-15, 2.6, -7, 15, 5, 7, 'ivory').b(-15, 5, -7, -8.4, 21, 5, 'ivory').b(8.4, 5, -7, 15, 21, 5, 'ivory').b(-8.4, 5, -7, 8.4, 21, -5, 'black')
    m.b(-15, 21, -7, 15, 32, 5, 'ivory').b(-15.4, 32, -7.4, 15.4, 33.4, 5.4, 'black').b(-14.4, 22, 5, 14.4, 31, 5.5, 'dark').b(-8.4, 20.4, -4.6, 8.4, 21, 5, 'tintglow')
    m.b(-5.6, 5, -4.4, 5.6, 5.8, 6, 'alu')
    for i in range(4):
        x = -10.8 + 7.2 * i
        m.b(x - 2.9, 23.3, 5.5, x + 2.9, 29.7, 6.4, 'white'); shape(m, i, x, 27.2, 6.4, 1.9)
        n = -3.6 + 2.4 * i
        m.b(n - .7, 18.6, -.7, n + .7, 20.4, .7, 'alu').b(n - .35, 17.8, -.35, n + .35, 18.6, .35, 'c:' + MARKS[i])
        t = -11.7 + 1.9 * i if i < 2 else 9.8 + 1.9 * (i - 2)
        m.b(t - .7, 33.4 - 2, -4, t + .7, 35 - 1, 0, 'c:' + MARKS[i])
    m.b(9.8, 8, 5, 14.4, 14.4, 5.5, 'black').b(10.6, 9, 5.5, 13.6, 13.4, 6.6, 'c:E8763A').b(-14.2, 7, 5, -9.4, 18, 5.4, 'vent')
    Model('dispenser_glass').b(-4.6, 6, -3.4, 4.6, 17.4, 4.6, 'glass:CFF3FF')
    rear(m, 27, 6, 30, -7)
    m = Model('analyzer').base(24, 18)
    rear(m, 19, 9, 23, -8)
    m.b(-11, 2.6, -8, 11, 8, 8, 'ivory').b(-11, 8, -8, 11, 24, -5, 'ivory').b(-11, 8, -5, -8, 24, 5, 'ivory').b(8, 8, -5, 11, 24, 5, 'ivory').b(-11.5, 24, -8.4, 11.5, 27.4, 6, 'black')
    m.b(-7, 8, -4, 7, 8.8, 5, 'dark').b(-2.4, 8.8, -2.4, 2.4, 9.4, 2.4, 'alu').b(-7, 23.3, -4, 7, 24, 4, 'tintglow').b(-9, 3.6, 8, 9, 7, 8.4, 'black')
    for s in (-1, 1): m.b(s * 8, 11, 5, s * 11, 21, 5.4, 'vent').b(s * 7.4, 9, -4.6, s * 8, 23, -3.8, 'tintglow')
    m = Model('delivery').base(16, 15)
    m.b(-7, 2.6, -7, 7, 8, 6.5, 'ivory').b(-7.4, 8, -7, 7.4, 9.4, 6.9, 'black').b(-7, 26, -7, 7, 31, 6.5, 'ivory').b(-7.4, 25, -7.3, 7.4, 26.2, 6.9, 'black').b(-3, 31, -4, 3, 32, 3, 'alu')
    m.b(-6, 9.4, -7, 6, 25, -5.6, 'dark').b(-5, 10, -5.6, 5, 24.4, -5.2, 'tintglow').b(-2.4, 9.4, -2, 2.4, 10, 2.8, 'alu').cyl(0, 28.4, 6.5, 2.2, .4, 'black', 'z').b(-3.6, 3.6, 6.5, 3.6, 6.8, 7, 'hazard')
    Model('delivery_glass').b(-5.4, 9.5, -5, 5.4, 25, 5.4, 'glass:D8F6FF')

    # 02
    m = Model('valve').base(20, 13)
    m.b(-8, 2.6, -5.5, 8, 5, 5, 'ivory').cyl(0, 5, -1.5, 3.2, 15, 'c:8C98A8').cyl(0, 6, -1.5, 4.4, 1.4, 'alu').cyl(0, 17.6, -1.5, 4.4, 1.4, 'alu').cyl(0, 12.5, 1.2, 2.6, 2.2, 'dark', 'z')
    m.b(-11, 7, -3.4, -3, 9.6, .4, 'c:8C98A8').b(3, 7, -3.4, 11, 9.6, .4, 'c:8C98A8').b(-11.8, 6.2, -4.2, -10.4, 10.4, 1.2, 'alu').b(10.4, 6.2, -4.2, 11.8, 10.4, 1.2, 'alu')
    m.cyl(0, 27.4, -2.6, 8.4, 5, 'black', 'z').cyl(0, 27.4, -2, 7.7, 4.6, 'ivory', 'z').cyl(0, 27.4, 2.2, 6.9, .6, 'screen', 'z').b(-2, 19, -3, 2, 21, 0, 'alu')
    m = Model('m_wheel').cyl(0, 0, 0, 1.6, 2.2, 'alu', 'z')
    for a in (0, 45, -45): m.b(-5.4, -.6, .5, 5.4, .6, 1.5, 'c:D9333F', ('z', a, (0, 0, 0)) if a else None)
    m.b(-.6, -5.4, .5, .6, 5.4, 1.52, 'c:D9333F')
    for k in range(4):
        for a in (22.5, -22.5):
            r = ('z', a, (0, 0, 0))
            if k == 0: m.b(-2.45, 5, .2, 2.45, 6.4, 1.8, 'c:F04A55', r)
            if k == 1: m.b(-2.45, -6.4, .2, 2.45, -5, 1.8, 'c:F04A55', r)
            if k == 2: m.b(5, -2.45, .2, 6.4, 2.45, 1.8, 'c:F04A55', r)
            if k == 3: m.b(-6.4, -2.45, .2, -5, 2.45, 1.8, 'c:F04A55', r)
    m.b(-.9, 5.2, 1.8, .9, 6.6, 2.2, 'white')
    rack('rack')
    m = Model('core').base(32, 22)
    m.b(-15.5, 2.6, -10, 15.5, 8, 9, 'ivory').b(-15.5, 8, -10, 15.5, 25, 3, 'black').b(-15.8, 25, -10.3, 15.8, 28, 6, 'ivory').b(-14, 24.4, 3, 14, 25, 5, 'tintglow')
    for i in range(3):
        x = -9.3 + 9.3 * i
        m.b(x - 4.2, 8, 3, x - 3.4, 24.4, 6.5, 'alu').b(x + 3.4, 8, 3, x + 4.2, 24.4, 6.5, 'alu').b(x - 3.4, 8, 3, x + 3.4, 9, 7, 'dark').b(x - 3.4, 3.4, 9, x + 3.4, 7.4, 9.5, 'black')
    m.cyl(0, 28, -2, 6.4, 2, 'alu').cyl(0, 30, -2, 4.4, 2, 'tintglow')
    rear(m, 28, 9, 24, -10)

    # 03
    m = Model('power_panel').b(-16, 0, -6, 16, 2, 6, 'black').b(-16, 2, -5.5, 16, 32, 1, 'ivory').b(-15.2, 17, 1, 15.2, 31.2, 2, 'black').b(-15.2, 3, 1, 15.2, 15.6, 2, 'dark')
    m.b(-15.2, 15.9, 1, 15.2, 16.7, 1.9, 'tintglow').b(-16, 31.4, -5.5, 16, 32, 2.6, 'black')
    for i in range(5):
        x = -12 + 6 * i
        m.b(x - 2.4, 21.4, 2, x + 2.4, 26.2, 3.4, 'alu').b(x - 1.5, 22.3, 3.4, x + 1.5, 25.3, 3.5, 'rubber')
        m.b(x - 2.3, 4, 2, x + 2.3, 8.4, 3.2, 'black').b(x - 1.7, 12, 2, x + 1.7, 13, 5, 'alu'); shape(m, i, x, 5.9, 3.2, 1.4)

    rear(m, 28, 4, 30, -5.5)

    # 04
    m = Model('stove').base(30, 19)
    m.b(-14.6, 2.6, -9, 14.6, 13, 8.5, 'white').b(-15, 13, -9.4, 15, 14.6, 9, 'black').b(-14.6, 14.6, -9.4, 14.6, 22, -7.6, 'white').b(-12, 16, -7.6, 12, 20.4, -7.2, 'black')
    m.b(-12.4, 3.6, 8.5, 12.4, 11.6, 9, 'alu').b(-8, 9.6, 9, 8, 10.6, 10.2, 'steel').b(-5, 4.6, 9, 5, 8.4, 9.3, 'c:8E3B32')
    for x in (-7.2, 7.2): m.cyl(x, 14.6, 0, 5.2, .35, 'dark').cyl(x, 14.9, 0, 4, .2, 'glow:FF6A2A')
    m = Model('m_pan').cyl(0, 0, 0, 4.6, .8, 'dark', cap='rubber').b(-1, .3, 4, 1, 1.2, 11, 'wood')
    for a, q in ((0, 0), (0, 1)):
        for s in (-1, 1): m.b(*((s * 4.6, 0, -2, s * 4, 2, 2) if q else (-2, 0, s * 4.6, 2, 2, s * 4)), 'dark')
    for a in (45, -45):
        for s in (-1, 1): m.b(s * 4.6, 0, -2, s * 4, 2, 2, 'dark', ('y', a, (0, 0, 0)))
    m = Model('prep').b(-16, 0, -10, 16, 2, 10, 'black').b(-15.6, 2, -9.6, 15.6, 12.4, 9.4, 'white').b(-16, 12.4, -10, 16, 14, 10.4, 'wood').b(-15, 2.8, 9.4, 15, 3.6, 9.7, 'tintglow')
    m.b(-16, 14, -10, 16, 17.4, -9.2, 'alu').b(-16, 14, -2.2, 16, 15.8, -1.4, 'alu').b(-7.4, 14, .4, 7.4, 14.7, 9.4, 'tan').b(10, 13.9, 1, 15.4, 14.3, 9, 'rubber').b(9.6, 14, .6, 15.8, 14.8, 1.2, 'steel').b(9.6, 14, 8.8, 15.8, 14.8, 9.4, 'steel')
    fill = ['bun', 'lettuce', 'tomato', 'cheese', 'raw', 'fish']
    for i in range(6):
        x = -13.3 + 5.33 * i
        m.b(x - 2.66, 14, -9.2, x - 2.3, 16.6, -2.2, 'alu').b(x - 2.3, 14, -9.2, x + 2.3, 14.5, -2.2, 'steel')
        for k in range(3): m.b(x - 2, 14.5 + k * .1, -8.6 + k * 2.1, x + 2, 15.5 + (k % 2) * .5 + k * .1, -6.6 + k * 2.1, fill[i], ('x', 22.5, (x, 15, -7.6 + k * 2.1)))
    m = Model('serve').base(28, 17)
    m.b(-13, 2.6, -8, 13, 11, 7.6, 'white').b(-14, 11, -8.6, 14, 12.6, 8.6, 'wood').b(-8, 12.6, -5, 6, 13.2, 6.4, 'alu').b(-7.2, 13.2, -4.2, 5.2, 13.4, 5.6, 'steel')
    m.b(-13, 12.6, -8, -12, 27, -6.8, 'alu').b(12, 12.6, -8, 13, 27, -6.8, 'alu').b(-13.6, 26, -8.6, 13.6, 28.6, 0, 'black').b(-11, 25.6, -6, 11, 26, -1, 'glow:FFB066').b(-11, 3.8, 7.6, 11, 9.6, 8, 'c:F2A35C')
    m.cyl(10, 12.6, 2.4, 2.4, .7, 'black').cyl(10, 13.3, 2.4, 2, 1.4, 'c:FFD15A').b(9.6, 14.7, 2, 10.4, 15.4, 2.8, 'alu')
    # 05
    m = Model('cargo_pad').b(-14, 0, -14, 14, 1, 14, 'black').b(-12.6, 1, -12.6, 12.6, 1.4, 12.6, 'dark')
    for s in (-1, 1): m.b(-14, 1, s * 14, 14, 1.6, s * 12.6, 'hazard').b(s * 14, 1, -12.6, s * 12.6, 1.6, 12.6, 'hazard')
    for sx in (-1, 1):
        for sz in (-1, 1): m.b(sx * 13.4, 1.6, sz * 13.4, sx * 11, 3.4, sz * 11, 'alu')
    m = Model('parcels').b(-16, 0, -6.5, 16, 2, 6, 'black').b(-16, 2, -6.5, 16, 32, -5.5, 'ivory')
    for y in (2, 17.4, 31): m.b(-16, y, -6, 16, y + 1, 6, 'alu')
    for x in (-16, -5.6, 4.6, 15): m.b(x, 2, -6, x + 1, 32, -4.4, 'c:FFC21A').b(x, 2, 4.8, x + 1, 32, 5.8, 'c:FFC21A')
    for y in (15.6, 29.6): m.b(-16, y, 5.9, 16, y + 1.6, 6.3, 'black')

    # 06
    m = Model('centrifuge').base(26, 26)
    m.cyl(0, 2.6, 0, 12.4, 9, 'white').b(-7, 3.4, 11, 7, 11.4, 13.4, 'white').b(-6, 4.4, 13.4, 6, 10.4, 13.8, 'black').cyl(0, 11.6, 0, 12.8, 1.4, 'dark').cyl(0, 13, 0, 11, .3, 'rubber')
    for a in (0, 45, -45): m.b(-12.7, 13, -1, -11.4, 14.4, 1, 'tintglow', ('y', a, (0, 0, 0)) if a else None).b(11.4, 13, -1, 12.7, 14.4, 1, 'tintglow', ('y', a, (0, 0, 0)) if a else None)
    m = Model('m_rotor').cyl(0, 0, 0, 3, 3, 'alu').cyl(0, 3, 0, 1.4, .8, 'c:E8763A')
    for sx, sz in ((0, -6), (6, 0), (0, 6), (-6, 0)): m.cyl(sx, 0, sz, 2.4, 1.8, 'steel', cap='rubber')
    m.b(-6, .3, -1, 6, 1.4, 1, 'alu').b(-1, .3, -6, 1, 1.42, 6, 'alu')
    m = Model('microscope').b(-16, 0, -7, 16, 2, 8, 'black').b(-15, 2, -6.4, 15, 10, 7, 'white').b(-16, 10, -7, 16, 11.4, 8, 'ivory').b(-14, 3, 7, 14, 3.8, 7.4, 'tintglow')
    m.b(-15, 11.4, -5, -5, 12.6, 4, 'dark').b(-11.6, 12.6, -5, -8.4, 24, -2.4, 'white').b(-12, 21.6, -4.4, -8, 25, 1.6, 'white').cyl(-10, 15.4, -.4, 1.4, 6.4, 'black').cyl(-10, 13.8, -.4, .9, 2, 'alu').cyl(-10, 25, -1.6, 1.5, 3.4, 'black')
    m.b(-13, 14, -2.6, -7, 14.6, 2.4, 'alu').b(-11, 14.6, -1.2, -9, 14.8, .8, 'glow:8FFFE0')
    m.b(-2.8, 11.4, -4, 15.6, 29.6, -2, 'ivory').b(-2.2, 14.4, -2, 15, 29, -1.4, 'black').b(-1.6, 15, -1.4, 14.4, 28.4, -1.2, 'screen')
    for x, c in ((-11.5, 'c:DDE6EE'), (11.5, 'c:DDE6EE'), (0, 'c:3FD98B')): m.b(x - 3.6, 11.4, 3, x + 3.6, 13, 7.4, 'black').b(x - 3, 13, 3.6, x + 3, 13.8, 6.8, c)
    m = Model('samples').base(32, 11)
    m.b(-15.4, 2.6, -5, 15.4, 9, 5, 'white').b(-15.4, 9, -5, 15.4, 10, 5, 'alu').b(-15.4, 9, -5, 15.4, 22, -4, 'ivory').b(-15.4, 15, -4, 15.4, 15.8, 2.6, 'alu').b(-15, 21, -4, 15, 21.6, -3, 'tintglow')
    for i in range(6): m.b(-14.5 + 5 * i, 3.6, 5, -10.5 + 5 * i, 8, 5.4, 'black')

    # 07
    m = Model('tray').b(-15, 0, -9, 15, 2, 9, 'black').b(-14.4, 2, -8.6, 14.4, 11, 8.4, 'white').b(-15, 11, -9.2, 15, 13, 9, 'alu').b(-13.4, 12.6, -7.8, 13.4, 13.2, 7.6, 'soil')
    for s in (-1, 1): m.b(s * 14.8, 13, -8, s * 13.6, 32, -6.6, 'alu')
    m.b(-15, 31, -8.4, 15, 32, 4, 'white').b(-13, 30.7, -7, 13, 31, 3, 'glow:FFF2C4')
    for i in range(3): m.b(-9.4 + 9.4 * i - 4.2, 3, 8.4, -9.4 + 9.4 * i + 4.2, 10.4, 9.4, 'black')
    m = Model('harvest').base(24, 18)
    m.b(-10, 2.6, -7.6, 10, 5, 7.6, 'ivory')
    for s in (-1, 1):
        for k in range(3): m.b(-11, 5 + k * 3.4, s * 8.2, 11, 7.6 + k * 3.4, s * 7.2, 'wood').b(s * 11, 5 + k * 3.4, -7.2, s * 10, 7.6 + k * 3.4, 7.2, 'wood')
        m.b(s * 10, 5, 7.2, s * 8.6, 15.4, 8.5, 'c:7A5230').b(s * 11.2, 14.8, -8.4, s * 9.8, 16, 8.4, 'c:7A5230')
    m.b(-10, 5, -7.2, 10, 6, 7.2, 'soil').b(-9.6, 16, -8, 9.6, 23.4, -7, 'dark')

    # 08
    m = Model('dials').b(-17 + 1, 0, -6, 16, 2, 6, 'black').b(-15.4, 2, -5.4, 15.4, 28.6, 2, 'ivory').b(-16, 28.6, -6, 16, 30, 3, 'black').b(-15, 16.6, 2, 15, 27.8, 2.8, 'dark').b(-15, 8.4, 2, 15, 16, 2.8, 'black').b(-14, 3.6, 2, 14, 7, 2.4, 'vent').b(-15, 7.4, 2, 15, 8, 2.7, 'tintglow')
    for i in range(6): m.b(-14.6 + 5 * i, 9.2, 2.8, -10.4 + 5 * i, 15.4, 4, 'white')
    Model('m_dial').cyl(0, 0, 0, 3.6, 1.2, 'dark', 'z').cyl(0, 0, 1.2, 2.8, 1.4, 'alu', 'z').b(-.45, .6, 2.6, .45, 3, 3, 'c:FF6A4A')
    m = kiosk('receiver')
    m.b(-1, 27, -8, 1, 30.4, -6.4, 'alu')
    m.cyl(0, 29.6, -7.4, 4.6, .6, 'white', 'z').b(-.4, 29.2, -6.8, .4, 30, -3.6, 'c:FF6A4A')

    # 09
    m = Model('bin').b(-10, 0, -9, 10, 2, 9, 'black').b(-9.6, 2, -8.6, 9.6, 21, 8, 'dark').b(-10, 21, -9, 10, 23, 8.6, 'black').b(-9.4, 23, -8.6, 9.4, 29, -4, 'dark').b(-8, 4, 8, 8, 15, 8.4, 'alu').b(-7.4, 16.6, 8, 7.4, 20, 8.3, 'rubber').b(-9.8, 2.6, -8.8, 9.8, 3.4, 8.3, 'tintglow')
    Model('m_flap').b(-7.6, -4.6, 0, 7.6, 0, .8, 'alu').b(-3, -4, .8, 3, -3, 1.6, 'black')
    m = Model('lever').base(20, 15)
    m.b(-9, 2.6, -7, 9, 14, 6, 'dark').b(-9.4, 14, -7.4, 9.4, 15.4, 6.4, 'black').b(-7, 4, 6, 7, 12.4, 6.5, 'hazard').b(-5.8, 5, 6.5, 5.8, 11.4, 6.8, 'black').b(-3.2, 15.4, -4, -2, 19, 3, 'alu').b(2, 15.4, -4, 3.2, 19, 3, 'alu').b(-8.4, 15.4, -7, -4.4, 25, -4, 'rib').b(4.4, 15.4, -7, 8.4, 25, -4, 'rib')
    m = Model('m_lever').cyl(-1.9, 0, 0, 1.8, 3.8, 'alu', 'x').b(-.9, 0, -.9, .9, 12, .9, 'steel').b(-1.8, 11, -1.8, 1.8, 14.4, 1.8, 'c:F0424E')
    m = Model('intake').b(-16, 0, -8, 16, 2, 8, 'black')
    for s in (-1, 1): m.b(s * 14, 2, -6, s * 11, 9, 6, 'dark').b(-16, 9, s * 8.6, 16, 13, s * 7.4, 'ivory').b(-15, 10.6, s * 8.65, 15, 11.4, s * 8.6, 'tintglow')
    m.b(-16, 9.6, -7.4, 16, 11, 7.4, 'rubber').b(-16, 13, -8.6, -9, 23, 8.6, 'dark').b(-9.1, 11, -6.6, -8.6, 21, 6.6, 'black').b(-16.0, 21.4, -8.7, -8.9, 22.4, 8.7, 'hazard')
    # 10
    m = Model('rings').base(30, 22)
    m.b(-12, 2.6, -9, 12, 7, 8, 'ivory').b(-14.4, 6, 5, 14.4, 12.6, 12, 'ivory', ('x', -22.5, (0, 6, 8))).cyl(0, 7, -2, 6.4, 3.4, 'black').cyl(0, 10.4, -2, 4.6, 1.6, 'tintglow').cyl(0, 12, -2, 2.4, 1, 'alu')
    r = ('x', -22.5, (0, 6, 8))
    for i in range(3):
        x = -9.5 + 9.5 * i
        m.b(x - 4.5, 6.8, 12, x + 4.5, 12, 12.4, 'black', r).b(x - 4, 7.3, 12.4, x - .3, 11.5, 13, 'c:FFD36B', r).b(x + .3, 7.3, 12.4, x + 4, 11.5, 13, 'c:FFD36B', r)
    # 11
    m = Model('charger').base(20, 15)
    m.b(-9, 2.6, -7, 9, 8, 6.4, 'ivory').b(-9, 8, -7, 9, 28, -3.4, 'ivory').b(-9.4, 28, -7.4, 9.4, 30, 4, 'black').b(-5, 8, -3.4, 4, 9, 5, 'dark').b(-5.4, 27.4, -3, 4.4, 28, 3, 'tintglow').b(5, 8.6, -3.4, 8.2, 27.4, -2.2, 'black')
    for s in (-5.4, 3.8): m.b(s, 8, -3.4, s + .6, 24, 1.6, 'alu')
    m.b(-6.4, 3.6, 6.4, 6.4, 7, 6.8, 'black')
    m = Model('socket').base(18, 13)
    m.b(-8, 2.6, -6, 8, 27, -2, 'ivory').b(-8, 2.6, -2, 8, 8, 5.4, 'ivory').b(-5.4, 8, -2, 5.4, 25.4, -1.4, 'black').b(-4.4, 8, -1.4, 4.4, 9, 4.6, 'dark')
    for s in (-1, 1): m.b(s * 5.4, 8, -2, s * 4.6, 23, 2.2, 'alu').b(s * 8.2, 5, -4.6, s * 7.8, 25, -3.4, 'tintglow')
    # 12
    def plate(m): m.b(-6, 7, 2, 6, 14.4, 4.4, 'black').b(-4.6, 8, 4.4, 4.6, 13.6, 4.8, 'screen')
    kiosk('kiosk_plate', plate)
    m = Model('press_gauge').base(24, 14)
    m.b(-10, 2.6, -6, 10, 6, 5.6, 'ivory').b(-9.5, 6, -5, -5.5, 16, -1, 'c:00A89E').b(5.5, 6, -5, 9.5, 16, -1, 'c:00A89E').b(-3, 6, -5, 3, 17, 1, 'ivory').cyl(0, 10, 1, 2.4, 2.2, 'dark', 'z')
    m.cyl(0, 26.6, -4, 11, 5, 'black', 'z').cyl(0, 26.6, -3.4, 10.2, 5.2, 'ivory', 'z').cyl(0, 26.6, 1.8, 9.2, .6, 'screen', 'z').b(-10, 15, -4.6, 10, 17, -.6, 'alu')
    # 13
    m = Model('bench').b(-16, 0, -10, 16, 2, 10, 'black').b(-15.6, 2, -9.6, 15.6, 11, 9, 'dark').b(-16, 11, -10, 16, 13, 10.6, 'wood').b(-16, 13, -10, 16, 31, -8.6, 'dark').b(-16, 31, -10.2, 16, 32, -3, 'black').b(-15, 30.6, -8, 15, 31, -4, 'tintglow')
    for r in range(2):
        for c in range(4):
            x, y = -16 + 8 * c, 16 + 6.6 * r
            m.b(x + .5, y, -8.6, x + 7.5, y + .8, -3, 'alu').b(x + .5, y, -3, x + 7.5, y + 2, -2.4, 'steel')
    m.b(-6, 13, -.4, 6, 14, 9.4, 'steel').b(-6, 14, -.4, -4.8, 16, 9.4, 'alu').b(4.8, 14, -.4, 6, 16, 9.4, 'alu').b(-15.4, 13, 2, -8.6, 13.8, 10, 'black').b(-14.8, 13.8, 2.6, -9.2, 14.6, 9.4, 'c:F0B13C').b(8.6, 13, 2, 15.4, 13.8, 10, 'black')
    for y in (3.4, 7.2): m.b(-14, y, 9, 14, y + 3, 9.5, 'steel').b(-3, y + 1.6, 9.5, 3, y + 2.2, 10.3, 'black')
    m = Model('m_driver').cyl(0, 3, 0, 1.6, 5, 'c:F0B13C').cyl(0, 0, 0, .6, 3, 'alu').b(-1.2, 5, 0, 1.2, 8, 5, 'dark')
    # 14
    m = Model('tool_stand').base(16, 13)
    m.b(-7, 2.6, -6, 7, 26, -3.6, 'ivory').b(-5.8, 8, -3.6, 5.8, 24, -3.2, 'black').b(-2, 20, -3.2, 2, 21.4, 0, 'alu').b(-6, 2.6, -3.6, 6, 6, 5.4, 'c:3AA7E0').b(-5, 5.4, -2.8, 5, 6.1, 4.6, 'glow:7FE3FF').b(-7, 26, -6.2, 7, 27, -2.6, 'tintglow')
    # 15
    m = Model('filter').base(32, 17)
    m.b(-15.4, 2.6, -7.6, 15.4, 5.6, 7, 'ivory').b(-15.4, 5.6, -7.6, 15.4, 25, -5.6, 'ivory').b(-15.8, 25, -8, 15.8, 27, 4, 'black').b(-6, 5.6, -5.6, -5, 25, 5, 'alu').b(5, 5.6, -5.6, 6, 25, 5, 'alu').b(-5, 5.6, -5.6, 5, 25, -5, 'black')
    m.b(-15.4, 5.6, -5.6, -7, 16, 6, 'dark').b(-14.4, 16, -4.6, -8, 16.3, 5, 'rubber').b(-14.6, 7, 6, -7.8, 13.6, 6.4, 'c:E8763A').b(7, 5.6, -5.6, 15.4, 9, 6, 'white').b(-4.4, 24.3, -4, 4.4, 25, 4, 'tintglow')
    m.b(-3, 27, -5, -1, 30, -3, 'c:6FB9E8').b(1, 27, -5, 3, 30, -3, 'c:6FB9E8')
    m = Model('temperature').base(20, 12)
    m.b(-9, 2.6, -5, 9, 14, 3.4, 'ivory').b(-9, 14, -5, 9, 31.4, -1, 'white')
    m.b(-6.4, 15, -1, 6.4, 30.6, -.4, 'black').b(-8.6, 4, 3.4, -1.4, 12, 4, 'black').b(1.4, 4, 3.4, 8.6, 12, 4, 'black').b(-7.8, 4.8, 4, -2.2, 11.2, 5, 'c:4FA8F0').b(2.2, 4.8, 4, 7.8, 11.2, 5, 'c:F06A4F').b(-9.2, 31.4, -5.2, 9.2, 32, -.6, 'tintglow')
    m = Model('feeder').b(-16, 0, -8, 16, 4, 9, 'black').b(-16, 4, -8, 16, 5, 8, 'ivory').b(-15, 5, -7, 15, 5.8, 7, 'tan').b(-16, 20, -8, 16, 21.6, 8, 'ivory').b(-15.4, 5, -7.8, 15.4, 20, -7.2, 'c:12305A').b(-15, 19.6, -6.4, 15, 20, 6.4, 'tintglow').b(-14, 1, 9, 14, 3.4, 9.6, 'c:4FA8F0')
    for sx in (-1, 1): m.b(sx * 16, 5, -8, sx * 15, 20, -7, 'alu').b(sx * 16, 5, 7, sx * 15, 20, 8, 'alu')
    for i in range(3):
        x = -10.4 + 10.4 * i
        m.b(x - 3.6, 21.6, -4, x + 3.6, 23, 4, 'black').b(x - 1.2, 21, 4, x + 1.2, 23, 6, 'alu').b(x - 4, 31, -4.4, x + 4, 32, 4.4, 'black')
    for i, (x, z, h) in enumerate(((-11, -3, 9), (-9, -5, 6), (12, -4, 8), (10, -5.4, 5), (13, 1, 4))): m.b(x, 5.8, z, x + 1, 5.8 + h, z + 1, 'leaf' if i % 2 else 'stem', ('z', 22.5 if i % 2 else -22.5, (x, 5.8, z)))
    m.b(3, 5.8, -4, 8, 8, 0, 'c:8E7FA8').b(4, 8, -3.6, 6.6, 9.8, -.8, 'c:A596BF')
    Model('feeder_glass').b(-15.2, 5, 7.2, 15.2, 20, 7.6, 'glass:BFE8FF').b(-15.6, 5, -7, -15.2, 20, 7, 'glass:BFE8FF').b(15.2, 5, -7, 15.6, 20, 7, 'glass:BFE8FF')
    m = Model('hopper_glass').b(-3.2, 0, -3.6, 3.2, 8, 3.6, 'glass:E8FAFF')
    # 16: 48 wide needs the full model space
    m = Model('cal_pad').b(-24, 0, -24, 24, 1, 24, 'black').b(-23, 1, -23, 23, 2.4, 23, 'c:1D3FAE').b(-20.6, 2.4, -20.6, 20.6, 3, 20.6, 'c:16245E')
    for s in (-1, 1):
        m.b(-9, 2.4, s * 22.6, 9, 3, s * 21.2, 'tintglow').b(s * 22.6, 2.4, -9, s * 21.2, 3, 9, 'tintglow')
        for q in (-1, 1): m.b(s * 22.6, 2.4, q * 22.6, s * 17, 3, q * 21.4, 'glow:5FE8F0').b(s * 22.6, 2.4, q * 21.4, s * 21.4, 3, q * 17, 'glow:5FE8F0')
    m = Model('cal_monitor').b(-24, 0, -6, 24, 2, 6, 'black').b(-22, 2, -5, 22, 9, 3, 'c:2346B8').b(-20, 9, -3, 20, 10.4, 6, 'c:E3E8F6').b(-24, 2, -5, -19, 32, 4, 'c:1C2F80').b(19, 2, -5, 24, 32, 4, 'c:1C2F80').b(-19, 10.4, -4, 19, 32, 1, 'c:1C2F80').b(-22, 0, -10, 22, 30, -4, 'c:1C2F80')
    m.b(-18.6, 12, 1, 18.6, 31, 1.8, 'black').b(-17.8, 12.8, 1.8, 17.8, 30.2, 2, 'screen').b(-9, 31.2, 1, 9, 32, 3, 'glow:5FE8F0')
    for s in (-1, 1): m.b(s * 22.6, 8, 4, s * 20.4, 28, 4.5, 'tintglow').b(s * 24, 29, -5, s * 17, 32, 5, 'c:2E55D6')
    m.b(-6, 4, 3, 6, 6, 3.4, 'glow:5FE8F0')
    for x in (-15, -5, 5, 15): m.b(x - 3.4, 10.2, 1.6, x + 3.4, 13, 3, 'dark', ('x', -22.5, (x, 10.2, 3))).b(x - 2.8, 10.8, 3, x + 2.8, 12.6, 3.1, 'tintglow', ('x', -22.5, (x, 10.2, 3)))
    m = Model('cal_reader').b(-12, 0, -12, 12, .8, 12, 'c:16245E')
    for s in (-1, 1): m.b(-12, .8, s * 12, 12, 1, s * 11, 'glow:5FE8F0').b(s * 12, .8, -11, s * 11, 1, 11, 'glow:5FE8F0')

# ---------------------------------------------------------------- items
def item(id, v): return Model(f'item/task_{id}_{v}', True)
def tag(m, x, y, z): m.b(x - .8, y - .5, z, x + .8, y + .5, z + .25, 'glow:5FE8F0')

def items():
    F = {}
    for v, liquid in enumerate(('C98BFF', '57F2A0')):
        m = item('flask', v)
        m.cyl(0, 1, 0, 3.6, 1, 'alu').cyl(0, 2, 0, 3.3, 4.6, 'c:' + liquid).cyl(0, 6.6, 0, 3.3, 1.4, 'c:DDF4FA').cyl(0, 8, 0, 2, 1, 'c:DDF4FA').cyl(0, 9, 0, 1.5, 2.4, 'c:CFEBF4').cyl(0, 11.4, 0, 1.8, 1.4, 'c:E8763A' if v == 0 else 'white')
        m.b(-1.8, 3, 3.3, 1.8, 6, 3.6, 'white')
        if v: m.b(-1.2, 3.9, 3.6, -.2, 4.7, 3.8, 'c:1E9E5A').b(-.4, 3.9, 3.6, 1.2, 5.6, 3.8, 'c:1E9E5A')
        else: m.b(-.3, 4.2, 3.6, .3, 5.6, 3.8, 'c:C2412F').b(-.3, 3.4, 3.6, .3, 3.9, 3.8, 'c:C2412F')
        F.setdefault('flask', []).append(m)
    for v in range(3):
        m = item('cartridge', v); c = 'glow:' + MARKS[v]
        m.cyl(0, .6, 0, 3.4, 2, 'black').cyl(0, 2.6, 0, 2.7, 8.4, 'white').cyl(0, 11, 0, 3.4, 2, 'black').cyl(0, 13, 0, 1.8, 1, 'alu')
        for y in (3.4, 9.6): m.cyl(0, y, 0, 2.95, .7, c)
        m.b(-2.4, 4.7, 2.6, 2.4, 9.2, 3.1, 'dark'); shape(m, v, 0, 6.9, 3.1, 1.6)
        F.setdefault('cartridge', []).append(m)
    for v in range(5):
        m = item('plug', v); c = 'c:' + MARKS[v]
        # points up: prongs at the top
        m.b(-2, 2, -2, 2, 8, 2, c).b(-2.4, 7, -2.4, 2.4, 8.4, 2.4, 'black').b(-1.3, 8.4, -.6, -.5, 11.4, .6, 'copper').b(.5, 8.4, -.6, 1.3, 11.4, .6, 'copper').cyl(0, -1, 0, 1, 3, 'rubber')
        m.b(-1.7, 3, 2, 1.7, 6.4, 2.3, 'black'); shape(m, v, 0, 4.7, 2.3, 1.2)
        F.setdefault('plug', []).append(m)
    def patty(m, y, mat, fish):
        if fish: m.b(-3.6, y, -2, 3, y + 1.3, 2, mat).b(3, y + .2, -1.3, 4.2, y + 1.1, 1.3, mat).b(-3, y + 1.3, -1.4, 2.4, y + 1.45, -.9, 'white').b(-3, y + 1.3, .6, 2.4, y + 1.45, 1.1, 'white')
        else: m.cyl(0, y, 0, 3.7, 1.4, mat)
    for fish in (0, 1):
        for st, mat in enumerate((('raw', 'cooked', 'burnt'), ('fish', 'fishc', 'burnt'))[fish]):
            m = item('food', fish * 3 + st)
            m.cyl(0, 1, 0, 5, .5, 'white').cyl(0, 1.5, 0, 4.4, .2, 'c:DCE3EA'); patty(m, 1.7, mat, fish)
            if st == 1:
                for k in (-1.6, 0, 1.6): m.b(-2.6, 3.0 + .1 * (1 - fish), k - .25, 2.6, 3.22, k + .25, 'c:4A2413' if not fish else 'c:B8722F')
            F.setdefault('food', []).append(m)
    m = item('meal', 0)
    m.cyl(0, 0, 0, 6, .6, 'white').cyl(0, .6, 0, 4, 1.6, 'bun').cyl(0, 2.2, 0, 4.5, .6, 'lettuce').cyl(0, 2.8, 0, 3.9, 1.3, 'cooked').b(-3.6, 4.1, -3.6, 3.6, 4.5, 3.6, 'cheese').cyl(0, 4.5, 0, 3.6, .7, 'tomato').cyl(0, 5.2, 0, 4.1, 1.6, 'bun').cyl(0, 6.8, 0, 3.2, .8, 'bun')
    for x, z in ((-1.6, -1), (.8, 1.2), (1.8, -1.4), (-.6, 1.9), (.2, -.2)): m.b(x, 7.6, z, x + .5, 7.8, z + .3, 'paper')
    F['meal'] = [m]
    HZ = ['', 'F2703A', '9BE33B', '4FC3F7']; ST = ['3D8BFF', 'FF4B5C', '43E07A', 'B06CFF']
    for s in range(4):
        for h in range(4):
            m = item('parcel', s * 4 + h)
            m.b(-5, 0, -4, 5, 8, 4, 'tan').b(-5.3, -.2, -4.3, -4.3, 8.2, 4.3, 'black').b(4.3, -.2, -4.3, 5.3, 8.2, 4.3, 'black')
            c = 'c:' + ST[s]
            for z0, z1 in ((4, 4.15), (-4.15, -4)):
                if s == 0: m.b(-4.3, 2.6, z0, 4.3, 4.6, z1, c)
                if s == 1: m.b(-4.3, 1.8, z0, 4.3, 3, z1, c).b(-4.3, 4.2, z0, 4.3, 5.4, z1, c)
                if s == 2:
                    for k in range(4): m.b(-4 + 2.1 * k, 2, z0, -2.8 + 2.1 * k, 5, z1, c, ('z', -22.5, (-3.4 + 2.1 * k, 3.5, 0)))
                if s == 3:
                    for k in range(5): m.b(-4 + 1.75 * k, 2.8, z0, -2.9 + 1.75 * k, 4.2, z1, c)
            m.b(-4.3, 8, -1, 4.3, 8.12, 1, c)
            if h:
                m.b(1.4, 4.9, 4.16, 4.1, 7.6, 4.3, 'c:' + HZ[h])
                if h == 1: m.b(2.3, 5.3, 4.3, 3.2, 6.6, 4.4, 'black').b(2.55, 6.4, 4.3, 2.95, 7.2, 4.41, 'black')
                if h == 2: m.cyl(2.75, 6.5, 4.3, .8, .1, 'black', 'z').b(2.35, 5.3, 4.3, 3.15, 5.9, 4.4, 'black')
                if h == 3: m.b(2.2, 6.2, 4.3, 3.3, 7.2, 4.4, 'black').b(2.6, 5.5, 4.3, 2.9, 6.3, 4.41, 'black').b(2.2, 5.2, 4.3, 3.3, 5.5, 4.4, 'black')
            m.b(-4, 5.2, 4.16, .8, 7.4, 4.25, 'white').b(-3.6, 5.6, 4.25, -.4, 6, 4.3, 'black').b(-3.6, 6.4, 4.25, .2, 7, 4.3, 'black')
            F.setdefault('parcel', []).append(m)
    for w in range(6):
        m = item('sample', w); top = 1.4 + 1.3 * (w + 1)
        m.cyl(0, .6, 0, 1.3, .8, 'c:7FE8D0').cyl(0, 1.4, 0, 1.5, top - 1.4, 'c:38CFA8').cyl(0, top, 0, 1.5, 9.8 - top, 'c:D8F2F4').cyl(0, 9.8, 0, 1.9, 1.8, 'c:F2F4F6').b(-1.9, 10.2, 1.5, 1.9, 11, 2, 'c:E8763A')
        for k in range(w + 1): m.b(-.7, 1.7 + 1.3 * k, 1.5, .7, 2.2 + 1.3 * k, 1.65, 'black')
        F.setdefault('sample', []).append(m)
    for s in range(6): m = item('crop', s); plant(m, s, 1, 0); m.b(-1.6, 2.2, -1.6, 1.6, 3.4, 1.6, 'paper'); F.setdefault('crop', []).append(m)
    refuse(F)
    for mk in range(3):
        for ch in (0, 1):
            m = item('cell', mk * 2 + ch); c = ('glow:' if ch else 'c:') + (MARKS[mk] if ch else '4A515E')
            m.b(-3, .4, -2.4, 3, 2, 2.4, 'black').b(-2.6, 2, -2, 2.6, 10, 2, 'c:DDE3EA').b(-3, 10, -2.4, 3, 11.6, 2.4, 'black').b(-1.8, 11.6, -.8, -.6, 12.4, .8, 'copper').b(.6, 11.6, -.8, 1.8, 12.4, .8, 'copper')
            for k in range(4): m.b(-2.9, 2.6 + k * 1.8, -1.5, -2.6, 3.9 + k * 1.8, 1.5, c).b(2.6, 2.6 + k * 1.8, -1.5, 2.9, 3.9 + k * 1.8, 1.5, c)
            m.b(-1.9, 2.4, 2, 1.9, 6.6, 2.3, 'dark'); shape(m, mk, 0, 4.4, 2.3, 1.35, glow=bool(ch))
            for k in range(4): m.b(-1.9 + k, 7.3, 2, -1.1 + k, 9.4, 2.35, 'glow:52F08A' if ch else 'c:FF4B5C' if k == 0 else 'c:3A4048')
            F.setdefault('cell', []).append(m)
    parts(F)
    m = item('scrubber', 0)
    m.b(-4, 0, -2, 4, 1.6, 2, 'c:FFD23F').b(-4.3, 1.6, -2.3, 4.3, 3, 2.3, 'c:2F8FD8').b(-.7, 3, -.7, .7, 13, .7, 'white').b(-1, 11, -1, 1, 15, 1, 'rubber').b(-1.2, 3, -1.2, 1.2, 4.2, 1.2, 'black').b(-3.4, 2, 2.3, 3.4, 2.5, 2.5, 'glow:7FE3FF')
    F['scrubber'] = [m]
    for v, c in enumerate(('F4F8FB', '6B6A45')):
        m = item('filter', v)
        m.cyl(0, .6, 0, 3.6, 1.4, 'c:3AA7E0' if v == 0 else 'dark').cyl(0, 10, 0, 3.6, 1.4, 'c:3AA7E0' if v == 0 else 'dark').cyl(0, 2, 0, 2.9, 8, 'rib:' + c).cyl(0, 11.4, 0, 1.2, 1.2, 'alu')
        if v: m.b(-2, 4, 2.6, .6, 6, 3.2, 'c:3E4A22').b(.4, 6.6, 2.5, 2.2, 8.6, 3.1, 'c:4C5A2A').b(-3.1, 5.6, -1, -2.6, 8, 1, 'c:3E4A22')
        else: m.b(-1.4, 4.4, 2.8, 1.4, 7.6, 3.1, 'c:3AA7E0')
        F.setdefault('filter', []).append(m)
    return F

def plant(m, s, k, y):
    """Species silhouettes: bell, fern, lily, starcap, spiral, reed. k scales height."""
    st = 'stem'
    def leafy(x, z, h, a, mat='leaf'): m.b(x - .9, y, z - .25, x + .9, y + h, z + .25, mat, ('z', a, (x, y, z)))
    if s == 0:
        m.b(-.4, y, -.4, .4, y + 9, .4, st); leafy(-.6, 0, 5, 22.5); leafy(.6, .2, 5, -22.5)
        m.cyl(0, y + 8.4, 0, 2.6, 2.4, 'c:8FD8FF').cyl(0, y + 7.4, 0, 3.2, 1, 'c:BFEAFF').cyl(0, y + 10.8, 0, 1.4, 1, 'c:5FB4E8').b(-.5, y + 6.4, -.5, .5, y + 7.6, .5, 'glow:FFF3A8')
    elif s == 1:
        for a, x in ((45, -.5), (22.5, -.3), (0, 0), (-22.5, .3), (-45, .5)): m.b(x - .8, y, -.3 + x * .3, x + .8, y + 10.5 - abs(a) * .05, .2 + x * .3, 'c:E8633A', ('z', a, (x, y, 0))).b(x - .25, y, .2 + x * .3, x + .25, y + 9.6 - abs(a) * .05, .35 + x * .3, 'glow:FFC04D', ('z', a, (x, y, 0)))
    elif s == 2:
        m.b(-.4, y, -.4, .4, y + 6.4, .4, st); m.cyl(0, y + 6, 0, 1.6, 1.4, 'c:FFE27A')
        for ax in ('x', 'z'):
            for a in (45, -45): m.b(*((-1.4, y + 6, -.3, 1.4, y + 11, .3) if ax == 'x' else (-.3, y + 6, -1.4, .3, y + 11, 1.4)), 'c:FFFFFF', (ax if ax == 'x' else 'z', a, (0, y + 6, 0)))
        m.b(-4, y + .4, -2.6, 0, y + .9, 2.6, 'leaf').b(.4, y + .8, -2, 4, y + 1.3, 2.4, 'leaf')
    elif s == 3:
        for x, z, h, r in ((-1.8, .6, 5, 2.2), (1.6, -.4, 7.6, 2.8), (.4, 2.2, 3.4, 1.6)):
            m.b(x - .6, y, z - .6, x + .6, y + h, z + .6, 'paper').cyl(x, y + h, z, r, 1.5, 'c:C94FD8').cyl(x, y + h + 1.5, z, r * .6, .7, 'c:E07FEA').b(x - .4, y + h + .5, z + r, x + .4, y + h + 1.1, z + r + .1, 'glow:FFF3A8')
    elif s == 4:
        m.b(-.5, y, -.5, .5, y + 7, .5, st); leafy(-.6, .2, 5.4, 22.5); leafy(.6, -.2, 5.4, -22.5)
        m.cyl(0, y + 9.4, -.6, 2, 1.4, 'c:7A4A22', 'z')
        for a in (0, 45, -45):
            r = ('z', a, (0, y + 9.4, 0)) if a else None
            m.b(-4.3, y + 8.7, -.3, 4.3, y + 10.1, .3 + a * .001, 'c:FFC21A', r)
            if a != 45: m.b(-.7, y + 5.1, -.32, .7, y + 13.7, .28 + a * .001, 'c:FFD75A', r)
    else:
        for x, z, h in ((-2, 0, 8), (-.8, .8, 11), (.6, -.6, 9.4), (1.8, .4, 12), (2.8, -.4, 7)): m.b(x - .35, y, z - .35, x + .35, y + h, z + .35, 'c:7D5BD6').b(x - .7, y + h - 2.6, z - .7, x + .7, y + h + .4, z + .7, 'c:B79CFF')

def refuse(F):
    def m_(v): m = item('refuse', v); F.setdefault('refuse', []).append(m); return m
    m_(0).cyl(0, 1, 0, 2.6, 1.6, 'c:D8453B').cyl(0, 2.6, 0, 1.3, 3.6, 'paper').cyl(0, 6.2, 0, 2.6, 1.6, 'c:D8453B').b(-.25, 7.8, -.25, .25, 10, .25, 'wood').b(.2, 8.6, -.6, 2, 9, .6, 'leaf')
    m = m_(1).b(-1, 4, -1, 1, 8.4, 1, 'c:FFE08A').b(-.5, 8.4, -.5, .5, 9.6, .5, 'wood')
    for ax, s in (('z', 45), ('z', -45), ('x', 45), ('x', -45)): m.b(-1.2 if ax == 'x' else -.35, -.4, -1.2 if ax == 'z' else -.35, 1.2 if ax == 'x' else .35, 4.6, 1.2 if ax == 'z' else .35, 'c:FFD23F', (ax, s, (0, 4.6, 0)))
    m_(2).b(-3, 1.4, -2, 3, 1.9, 2, 'c:A9A23A').b(-4.6, 1.5, -1, 4.6, 2, 1, 'c:A9A23A').b(-6, 1.8, -.25, 5, 2.3, .25, 'c:7A6A2A').b(-1.4, 1.7, -3.2, 1.6, 2.1, 3.2, 'c:C2B24A', ('y', 22.5, (0, 1, 0)))
    m_(3).cyl(0, 1, 0, 2.6, .8, 'alu').b(-2.4, 1.8, -2.4, 2.4, 5, 2.4, 'c:E0383E', ('y', 45, (0, 0, 0))).b(-2, 5, -2, 2.4, 8.4, 2, 'c:E0383E', ('z', 22.5, (0, 5, 0))).b(-1.6, 8.4, -1.7, 1.9, 9.2, 1.7, 'alu', ('z', 22.5, (0, 5, 0))).b(-2.45, 3, -2.5, 2.45, 4, 2.5, 'white', ('y', 45, (0, 0, 0)))
    m = m_(4).cyl(0, 8, 0, 2.8, 2, 'steel').cyl(0, 4, 0, 1.4, 4, 'alu').b(-1.2, .4, -1.2, 1.2, 4.6, 1.2, 'alu', ('z', 22.5, (0, 4.4, 0)))
    for k in range(4): m.cyl(0, 4.3 + k, 0, 1.65, .35, 'steel')
    m_(5).b(-2.8, 1, -2.8, 2.8, 6.4, 2.8, 'c:D5DCE4').b(-3.2, 2, -2, 3.2, 5.6, 2, 'c:B8C1CC', ('y', 22.5, (0, 3, 0))).b(-2, .6, -3.2, 2, 6, 3.2, 'c:E9EEF3', ('x', 22.5, (0, 3.6, 0))).b(-2.2, 2.2, -2.2, 2.2, 7, 2.2, 'c:C4CCD6', ('z', 45, (0, 4, 0)))
    m_(6).cyl(0, 1, 0, 2.4, 7.4, 'black').cyl(0, 6, 0, 2.5, 2.4, 'c:FFC53D').cyl(0, 8.4, 0, 1, 1, 'alu').b(-1, .4, 2, 1.4, 3.6, 2.9, 'glow:A6F23A').b(.4, .2, 1.6, 3.4, .8, 4, 'glow:A6F23A')
    m_(7).b(-2.4, 1, -2.4, 2.4, 7.4, 2.4, 'c:7A3E14').b(-1.8, 7.4, -1.8, 1.8, 8.6, 1.8, 'c:7A3E14').b(-1.2, 8.6, -1.2, 1.2, 10.8, 1.2, 'black').b(-2, 2.4, 2.4, 2, 6.4, 2.55, 'c:FFD21C').b(-.4, 3.6, 2.55, .4, 5.9, 2.7, 'black').b(-.4, 2.8, 2.55, .4, 3.3, 2.7, 'black')
    m_(8).cyl(0, 1, 0, 1.7, 2.6, 'alu').cyl(0, 3.6, 0, 1.3, .6, 'black').cyl(0, 4.2, 0, 2.2, 1.6, 'c:EAF6FA').cyl(0, 5.8, 0, 3, 2.6, 'c:EAF6FA').b(-2.4, 8.4, -2, -.6, 10.2, 1, 'c:EAF6FA', ('z', 22.5, (-1.5, 8.4, 0))).b(.8, 8.4, -1, 2.2, 9.4, 2, 'c:EAF6FA', ('z', -22.5, (1.5, 8.4, 0))).b(-.5, 5, 2.1, .5, 8, 3.2, 'glow:B8A0FF')

def parts(F):
    def m_(v): m = item('part', v); F.setdefault('part', []).append(m); return m
    m_(0).cyl(0, 0, 0, 5, 1.2, 'c:E8763A').cyl(0, 1.2, 0, 4.2, .3, 'dark').b(-5.6, 0, -1, -4.6, 3, 1, 'c:C95F28').b(4.6, 0, -1, 5.6, 3, 1, 'c:C95F28').b(-1, 0, 4.6, 1, 3, 5.6, 'c:C95F28').b(-1, 0, -5.6, 1, 3, -4.6, 'c:C95F28')
    def gear(v, teeth, r, c):
        m = m_(v).cyl(0, 0, 0, r, 1.6, c, cap=c).cyl(0, 1.6, 0, 1.6, .5, 'dark')
        angs = [(0, 1), (45, 1), (-45, 1), (0, 0)] if teeth == 12 else [(0, 1), (45, 1), (-45, 1)]
        for a, wide in angs:
            q = ('y', a, (0, 0, 0)) if a else None
            t = 1 if teeth == 12 else 1.5
            m.b(*((-r - 1.3, 0.05, -t / 1.6, r + 1.3, 1.5, t / 1.6) if wide else (-t / 1.6, .05, -r - 1.3, t / 1.6, 1.5, r + 1.3)), c, q)
        if teeth == 12:
            for a in (22.5, -22.5): m.b(-r - 1.3, .06, -.6, r + 1.3, 1.49, .6, c, ('y', a, (0, 0, 0))).b(-.6, .06, -r - 1.3, .6, 1.49, r + 1.3, c, ('y', a, (0, 0, 0)))
    gear(1, 6, 3, 'c:FFC53D')
    def spring(v, turns, c):
        m = m_(v).cyl(0, 0, 0, 2.2, .5, 'dark').cyl(0, .8 + turns * 1.5, 0, 2.2, .5, 'dark')
        for k in range(turns): m.b(-2, .7 + k * 1.5, -2, 2, 1.3 + k * 1.5, 2, c, ('y', 45 if k % 2 else 0, (0, 0, 0)) if k % 2 else None)
        m.cyl(0, .5, 0, .8, .4 + turns * 1.5, 'steel')
    spring(2, 3, 'c:5FC8F0')
    def board(v, notch):
        m = m_(v)
        if notch: m.b(-4.4, 0, -4.4, 4.4, .6, 1.4, 'c:1E8F5A').b(-4.4, 0, 1.4, .4, .6, 4.4, 'c:1E8F5A')
        else: m.b(-4.4, 0, -4.4, 4.4, .6, 4.4, 'c:1E8F5A')
        m.b(-1.8, .6, -2, 1.8, 1.4, 1.2, 'black').b(-3.8, .6, -3.8, -2.6, 1.6, -2.4, 'alu').b(2.6, .6, -3.8, 3.8, 1.2, .6, 'copper').b(-3.8, .6, 2.2, -.4, .8, 2.8, 'copper').b(-3.8, .6, 3.2, -1, .8, 3.8, 'copper').b(-3.6, .6, -.6, -2.8, 1.2, .4, 'glow:FF6A4A')
    board(3, 0)
    m = m_(4).b(-4.6, 0, -2.6, 4.6, 1.2, 2.6, 'c:8A6BE8')
    for a in (45, -45): m.b(-4.6, .01, -2.2, 4.6, 1.19, 2.2, 'c:8A6BE8', ('y', a, (0, 0, 0)))
    m.cyl(0, 1.2, 0, 3.4, .3, 'dark').b(-4.8, 0, -1, -4, 3, 1, 'c:6B4FC4').b(4, 0, -1, 4.8, 3, 1, 'c:6B4FC4')
    gear(5, 12, 3.4, 'c:C9D2DC'); spring(6, 6, 'c:F28FB4'); board(7, 1)

def overrides(F):
    for id, ms in F.items():
        for v, m in enumerate(ms): m_name = f'item/task_{id}_{v}'
        o = dict(parent=f'dontmove:item/task_{id}_0')
        if len(ms) > 1: o['overrides'] = [dict(predicate=dict(custom_model_data=v), model=f'dontmove:item/task_{id}_{v}') for v in range(1, len(ms))]
        write(f'models/item/task_{id}.json', o)

def write(path, o):
    p = os.path.join(A, path); os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, 'w') as f: json.dump(o, f, separators=(',', ':'))

# ---------------------------------------------------------------- display icons, 8 x 8 cells of 64
def icons():
    S = 4; C = 64 * S
    sheet = Image.new('RGBA', (512, 512))
    W = (255, 255, 255, 255)
    def cell(i, fn):
        im = Image.new('RGBA', (C, C), (255, 255, 255, 0)); fn(ImageDraw.Draw(im), im)
        im = im.resize((64, 64), Image.LANCZOS)
        n = np.array(im); n[..., :3] = np.where(n[..., 3:] == 0, 255, n[..., :3]); sheet.paste(Image.fromarray(n), (i % 8 * 64, i // 8 * 64))
    u = lambda v: v * C / 64
    P = lambda d, pts, f=W: d.polygon([(u(x), u(y)) for x, y in pts], fill=f)
    E = lambda d, x, y, r, f=W, ry=None: d.ellipse([u(x - r), u(y - (ry or r)), u(x + r), u(y + (ry or r))], fill=f)
    R = lambda d, a, b, c, e, f=W, r=0: d.rounded_rectangle([u(a), u(b), u(c), u(e)], radius=u(r), fill=f)
    L = lambda d, pts, w, f=W: d.line([(u(x), u(y)) for x, y in pts], fill=f, width=int(u(w)), joint='curve')
    X = (0, 0, 0, 0)
    star = lambda cx, cy, r, q, n: [(cx + (r if k % 2 == 0 else q) * math.sin(k * math.pi / n), cy - (r if k % 2 == 0 else q) * math.cos(k * math.pi / n)) for k in range(2 * n)]
    G = lambda v, a=255: (v, v, v, a)
    cell(0, lambda d, i: d.rectangle([0, 0, C, C], fill=W))
    cell(1, lambda d, i: P(d, [(32, 7), (59, 55), (5, 55)]))
    cell(2, lambda d, i: R(d, 9, 9, 55, 55, r=2))
    cell(3, lambda d, i: E(d, 32, 32, 25))
    cell(4, lambda d, i: P(d, [(32, 4), (58, 32), (32, 60), (6, 32)]))
    cell(5, lambda d, i: P(d, star(32, 34, 29, 12, 5)))
    arrow = [(32, 5), (58, 32), (43, 32), (43, 58), (21, 58), (21, 32), (6, 32)]
    cell(6, lambda d, i: P(d, arrow))
    cell(7, lambda d, i: L(d, arrow + arrow[:2], 4))
    cell(8, lambda d, i: (P(d, [(32, 5), (50, 36), (14, 36)]), E(d, 32, 40, 19)))
    def sun(d, i):
        E(d, 32, 32, 13)
        for k in range(8): a = k * math.pi / 4; L(d, [(32 + 18 * math.cos(a), 32 + 18 * math.sin(a)), (32 + 28 * math.cos(a), 32 + 28 * math.sin(a))], 5)
    cell(9, sun)
    cell(10, lambda d, i: (L(d, [(32, 60), (32, 24)], 5), P(d, [(32, 36), (8, 28), (10, 10), (28, 16)]), P(d, [(32, 44), (56, 36), (54, 18), (36, 24)])))
    cell(11, lambda d, i: L(d, [(9, 34), (25, 50), (55, 14)], 9))
    cell(12, lambda d, i: (L(d, [(13, 13), (51, 51)], 9), L(d, [(51, 13), (13, 51)], 9)))
    cell(13, lambda d, i: (R(d, 12, 28, 52, 58, r=4), d.arc([u(19), u(6), u(45), u(46)], 180, 360, fill=W, width=int(u(6)))))
    cell(14, lambda d, i: (P(d, [(34, 3), (52, 30), (50, 48), (32, 60), (14, 48), (12, 32), (22, 22), (26, 30)]), P(d, [(33, 34), (42, 46), (32, 56), (22, 46)], X)))
    def skull(d, i): E(d, 32, 26, 22); R(d, 21, 40, 43, 57, r=3); E(d, 23, 27, 6, X); E(d, 41, 27, 6, X); P(d, [(32, 34), (36, 42), (28, 42)], X); L(d, [(28, 48), (28, 57)], 2.4, X); L(d, [(36, 48), (36, 57)], 2.4, X)
    cell(15, skull)
    cell(16, lambda d, i: (P(d, [(14, 5), (50, 5), (44, 34), (20, 34)]), R(d, 29, 32, 35, 54), R(d, 18, 53, 46, 59, r=2), L(d, [(36, 6), (30, 16), (37, 22), (31, 34)], 3, X)))
    def feet(d, i):
        for x, y in ((21, 30), (43, 38)): E(d, x, y - 12, 9, ry=13); E(d, x, y + 13, 7, ry=8)
    cell(17, feet)
    def hand(d, i):
        R(d, 17, 30, 47, 60, r=9)
        for k, (x, y) in enumerate(((17, 14), (25, 7), (33, 6), (41, 11))): R(d, x, y, x + 6.4, 40, r=3)
        d.line([(u(47), u(46)), (u(57), u(32))], fill=W, width=int(u(7)))
    cell(18, hand)
    def fish(d, tall, tail, stripes):
        E(d, 28, 32, 22, ry=tall); P(d, [(44, 32), (61, 32 - tail), (57, 32), (61, 32 + tail)])
        for x in stripes: L(d, [(x, 32 - tall * .8), (x, 32 + tall * .8)], 3.4, X)
        E(d, 15, 28, 3, X)
    cell(19, lambda d, i: fish(d, 11, 14, []))
    cell(20, lambda d, i: (P(d, [(6, 32), (30, 6), (44, 32), (30, 58)]), L(d, [(42, 32), (62, 32)], 3), E(d, 15, 29, 3, X), E(d, 28, 24, 3.4, X), E(d, 28, 40, 3.4, X)))
    cell(21, lambda d, i: (fish(d, 17, 10, [26, 35]), P(d, [(24, 18), (40, 2), (38, 20)]), P(d, [(24, 46), (40, 62), (38, 44)])))
    rnd = np.random.default_rng(7)
    def blob(d, n, r0, r1, spread, f=W):
        for k in range(n): a = rnd.random() * 6.28; q = rnd.random() ** .6 * spread; r = r0 + rnd.random() * (r1 - r0); E(d, 32 + q * math.cos(a), 32 + q * math.sin(a), r, f, ry=r * .9)
    cell(22, lambda d, i: (E(d, 31, 33, 17, ry=15), blob(d, 13, 4, 9, 19), E(d, 25, 27, 5, G(255, 120), 3)))
    cell(23, lambda d, i: blob(d, 46, 1.4, 4.4, 26))
    def dust(d, i):
        for k in range(26): a = rnd.random() * 6.28; q = rnd.random() * 21; E(d, 32 + q * math.cos(a), 32 + q * math.sin(a), 6, G(255, 70))
        for k in range(8): a = rnd.random() * 6.28; q = rnd.random() * 24; x, y = 32 + q * math.cos(a), 32 + q * math.sin(a); L(d, [(x, y), (x + 5, y + 3), (x + 3, y + 8)], 1.6, G(255, 220))
    cell(24, dust)
    cell(25, lambda d, i: P(d, [(37, 3), (13, 36), (29, 36), (25, 61), (51, 26), (35, 26)]))
    cell(26, lambda d, i: (E(d, 24, 38, 16, ry=19), E(d, 40, 38, 16, ry=19), L(d, [(32, 20), (35, 7)], 4), P(d, [(36, 12), (52, 5), (46, 18)])))
    def gear(d, i):
        P(d, [(32 + (r := 27 if k % 4 in (0, 1) else 20) * math.cos(k * math.pi / 16), 32 + r * math.sin(k * math.pi / 16)) for k in range(32)]); E(d, 32, 32, 9, X)
    cell(27, gear)
    cell(28, lambda d, i: (P(d, [(25, 6), (39, 6), (39, 24), (56, 56), (8, 56), (25, 24)]), E(d, 26, 47, 4, X), E(d, 38, 42, 3, X)))
    def soft(d, i):
        for k in range(32, 0, -1): E(d, 32, 32, k, G(255, int(255 * (1 - k / 32) ** 1.6)))
    cell(29, soft)
    cell(30, lambda d, i: d.ellipse([u(5), u(5), u(59), u(59)], outline=W, width=int(u(5))))
    cell(31, lambda d, i: R(d, 0, 20, 64, 44))
    cell(32, lambda d, i: (R(d, 0, 12, 64, 26), R(d, 0, 38, 64, 52)))
    cell(33, lambda d, i: [P(d, [(x, 50), (x + 9, 50), (x + 21, 14), (x + 12, 14)]) for x in (-4, 13, 30, 47)])
    cell(34, lambda d, i: [R(d, x, 24, x + 11, 40) for x in (2, 19, 36, 53)])
    cell(35, lambda d, i: (E(d, 32, 32, 28), E(d, 32, 32, 24, G(255, 90))))
    cell(36, lambda d, i: (R(d, 5, 14, 59, 50, r=17), R(d, 9, 18, 55, 46, G(255, 90), r=14)))
    cell(37, lambda d, i: (P(d, star(32, 32, 30, 23, 6)), P(d, star(32, 32, 25, 19, 6), G(255, 90))))
    cell(38, lambda d, i: (E(d, 32, 32, 24), E(d, 25, 25, 7, G(255, 120))))
    cell(39, lambda d, i: [L(d, [(32 + 24 * math.cos(k * math.pi / 6), 32 + 24 * math.sin(k * math.pi / 6)), (32 + 31 * math.cos(k * math.pi / 6), 32 + 31 * math.sin(k * math.pi / 6))], 4) for k in range(12)])
    stem = lambda d: L(d, [(32, 62), (32, 26)], 4)
    cell(40, lambda d, i: (stem(d), P(d, [(32, 5), (46, 20), (50, 36), (14, 36), (18, 20)]), E(d, 32, 39, 4)))
    cell(41, lambda d, i: [L(d, [(32, 60), (32 + 25 * math.sin(a), 60 - 50 * math.cos(a))], 7) for a in (-.9, -.45, 0, .45, .9)])
    cell(42, lambda d, i: ([P(d, [(32, 42), (32 + 28 * math.sin(a) - 7 * math.cos(a), 42 - 34 * math.cos(a)), (32 + 28 * math.sin(a) + 7 * math.cos(a), 42 - 34 * math.cos(a))]) for a in (-1.1, -.55, 0, .55, 1.1)], R(d, 6, 46, 58, 52, r=3)))
    cell(43, lambda d, i: (d.pieslice([u(6), u(8), u(58), u(56)], 180, 360, fill=W), R(d, 26, 32, 38, 60, r=3), E(d, 22, 22, 4, X), E(d, 40, 20, 5, X)))
    cell(44, lambda d, i: ([E(d, 32 + 18 * math.cos(k * math.pi / 5), 26 + 18 * math.sin(k * math.pi / 5), 7.4) for k in range(10)], E(d, 32, 26, 11, X), E(d, 32, 26, 8), L(d, [(32, 44), (32, 63)], 4)))
    cell(45, lambda d, i: [(L(d, [(x, 62), (x, y)], 3), R(d, x - 4, y - 6, x + 4, y + 12, r=4)) for x, y in ((12, 26), (25, 12), (38, 22), (51, 9))])
    cell(46, lambda d, i: [P(d, [(x, y), (x + 14, y + 4), (x + 10, y + 13), (x - 2, y + 9)]) for x, y in ((8, 10), (34, 6), (20, 28), (42, 30), (8, 44), (32, 47))])
    cell(47, lambda d, i: [E(d, x, y, 8) for x, y in ((16, 16), (38, 14), (52, 32), (28, 33), (14, 48), (40, 50))])
    cell(48, lambda d, i: (d.arc([u(8), u(8), u(56), u(58)], 150, 400, fill=W, width=int(u(13))), P(d, [(6, 44), (20, 40), (8, 60)]), L(d, [(50, 14), (62, 4)], 2.5), L(d, [(52, 18), (63, 14)], 2.5)))
    cell(49, gear)
    cell(50, lambda d, i: L(d, [(14, 58), (50, 52), (14, 44), (50, 36), (14, 28), (50, 20), (14, 12), (50, 6)], 5))
    cell(51, lambda d, i: (R(d, 7, 7, 57, 57, r=3), R(d, 22, 22, 42, 42, X, r=2), [L(d, [(12, y), (20, y)], 3, X) for y in (26, 32, 38)], [L(d, [(44, y), (52, y)], 3, X) for y in (26, 32, 38)]))
    cell(52, lambda d, i: (E(d, 32, 32, 27), E(d, 32, 32, 18, X), [R(d, a, b, a + 8, b + 8, r=2) for a, b in ((28, 0), (28, 56), (0, 28), (56, 28))]))
    cell(53, lambda d, i: (d.pieslice([u(6), u(12), u(58), u(64)], 180, 360, fill=W), R(d, 6, 40, 58, 50, r=4), [E(d, x, y, 2, X) for x, y in ((22, 24), (34, 20), (44, 28))]))
    cell(54, lambda d, i: L(d, [(4, 34), (12, 26), (20, 38), (28, 26), (36, 38), (44, 26), (52, 38), (60, 28)], 10))
    cell(55, lambda d, i: (E(d, 32, 32, 26), E(d, 32, 32, 20, X), E(d, 32, 32, 5), [E(d, 32 + 13 * math.cos(k * 1.047), 32 + 13 * math.sin(k * 1.047), 5) for k in range(6)]))
    cell(56, lambda d, i: (P(d, [(4, 46), (58, 16), (60, 46)]), E(d, 42, 36, 5, X), E(d, 24, 42, 3, X), P(d, [(4, 48), (60, 48), (60, 54), (4, 54)])))
    cell(57, lambda d, i: (E(d, 32, 34, 28, ry=17), [L(d, [(x, 26), (x + 8, 42)], 4, X) for x in (14, 26, 38)]))
    cell(58, lambda d, i: fish(d, 14, 13, []))
    cell(59, lambda d, i: (R(d, 6, 6, 38, 58, r=3), R(d, 12, 12, 32, 52, X), L(d, [(24, 32), (52, 32)], 6), P(d, [(46, 20), (62, 32), (46, 44)])))
    cell(60, lambda d, i: (E(d, 32, 18, 13), d.pieslice([u(8), u(34), u(56), u(86)], 180, 360, fill=W)))
    cell(61, lambda d, i: L(d, [(2 + k, 32 - 20 * math.sin(k * math.pi / 15)) for k in range(61)], 5))
    def grad(d, i):
        for y in range(C): d.line([(0, y), (C, y)], fill=G(255, int(255 * y / C)))
    cell(62, grad)
    def vign(d, i):
        n = np.zeros((C, C, 4), np.uint8); yy, xx = np.mgrid[0:C, 0:C] / C * 2 - 1
        n[..., :3] = 255; n[..., 3] = np.clip((np.maximum(abs(xx), abs(yy)) - .75) * 4, 0, 1) * 255; i.paste(Image.fromarray(n))
    cell(63, vign)
    # White cell must stay solid right to its border.
    sheet.paste((255, 255, 255, 255), (0, 0, 64, 64))
    save(sheet, 'textures/entity/task/icons.png')

if __name__ == '__main__':
    fixtures(); F = items(); SH.build(); overrides(F); icons()
    for n, m in MODELS.items(): write(f'models/{n}.json' if m.item else f'models/task/{n}.json', m.json())
    print(len(MODELS), 'models,', len(SH.order), 'faces,', len(SH.imgs), 'sheets')
