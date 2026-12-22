"""Weapons, cafeteria and engineering models."""
from item_kit import *

DEFS = []


def prop(id, name, **k):
    def deco(fn): DEFS.append(dict(id=id, name=name, fn=fn, **k)); return fn
    return deco


# palette
IVORY, SHELL, BLACK, STEEL, DARK, CYAN = 0xEDE8DC, 0xD5D2CC, 0x23272F, 0xA9B4C2, 0x4A525F, 0x4FE3F0
ORANGE, RED, YELLOW, GREEN, BLUE, PURPLE, WOOD, PINK = 0xFF7A1F, 0xE2342F, 0xFFC928, 0x3CCB62, 0x2C6BE8, 0x9A56EE, 0xA9683A, 0xFF8FB0

ivory, shell, black = Mat(IVORY), Mat(SHELL), Mat(BLACK, edge=.22)
steel, dark, gun = Mat(STEEL, 'metal'), Mat(DARK, 'metal'), Mat(0x3A414D, 'metal', edge=.24)
rubber = Mat(0x2A2D33, 'rubber', edge=.2)
wood, darkwood = Mat(WOOD, 'wood'), Mat(0x6B3F24, 'wood')
cyan = Mat(CYAN, glow=True)
def glow(c): return Mat(c, glow=True)
def glass(c=0xBFEFFF, a=70): return Mat(c, 'glass', alpha=a)

_F = {'0': 'XXXX.XX.XX.XXXX', '1': '.X.XX..X..X.XXX', '2': 'XXX..XXXXX..XXX', '3': 'XXX..XXXX..XXXX', '4': 'X.XX.XXXX..X..X', '5': 'XXXX..XXX..XXXX',
      '6': 'XXXX..XXXX.XXXX', '7': 'XXX..X..X.X..X.', '8': 'XXXX.XXXXX.XXXX', '9': 'XXXX.XXXX..XXXX', 'A': '.X.X.XXXXX.XX.X', 'C': 'XXXX..X..X..XXX',
      'E': 'XXXX..XX.X..XXX', 'F': 'XXXX..XX.X..X..', 'H': 'X.XX.XXXXX.XX.X', 'I': 'XXX.X..X..X.XXX', 'L': 'X..X..X..X..XXX', 'M': 'X.XXXXX.XX.XX.X',
      'N': 'XX.X.XX.XX.XX.X', 'O': 'XXXX.XX.XX.XXXX', 'P': 'XXXX.XXXXX..X..', 'R': 'XXXX.XXX.X.XX.X', 'S': 'XXXX..XXX..XXXX', 'T': 'XXX.X..X..X..X.',
      'U': 'X.XX.XX.XX.XXXX', 'W': 'X.XX.XX.XXXXX.X', 'X': 'X.XX.X.X.X.XX.X', 'Y': 'X.XX.X.X..X..X.', 'Z': 'XXX..X.X.X..XXX', '-': '......XXX......',
      '+': '....X.XXX.X....', '!': '.X..X..X.....X.', '=': '...XXX...XXX...', ' ': '...............'}


def text(c, s, x, y, color):
    for i, ch in enumerate(s):
        g = _F[ch]
        for k in range(15):
            if g[k] == 'X': c.put((c.u == x + i * 4 + k % 3) & (c.v == y + k // 3), color)


def on(mat, *faces):
    """Decorator-like: on(ivory,'north')(fn) paints fn only on those faces."""
    def d(fn):
        old = mat.fn
        def f(c):
            if old: old(c)
            if not faces or c.face in faces: fn(c)
        return mat.but(fn=f)
    return d


# ------------------------------------------------------------------ weapons

@prop('shotgun', 'Pump Shotgun', mass=3.4, rest=.2, snd='metal_heavy', style='rifle', grip=(8, 5.6, 13.2), left=(8, 6.2, 2.5), use='gun', sight=(8, 10.05), muzzle=(8, 8.6, -7))
def shotgun(m):
    dw = Mat(0x7A4526, 'wood', edge=.2)
    m.cyl(8, 8.7, -7, .8, 13.5, gun, 'z')                         # barrel
    m.box(7.55, 8.45, -7.15, 8.45, 8.95, -6.95, Mat(0x0B0C0F))      # bore
    m.box(7.7, 9.45, -6.8, 8.3, 9.95, -6.2, Mat(0xFFB52E, glow=True))  # bead
    m.cyl(8, 7.05, -5.5, .72, 12, Mat(0x2E343E, 'metal'), 'z')      # magazine tube
    m.box(7.2, 6.5, -5.9, 8.8, 9.3, -5.1, dark)                     # band
    rec = on(gun, 'east')(lambda c: (c.put((c.z > 7.4) & (c.z < 10.6) & (c.y > 8.1) & (c.y < 9.1), 0x0D0F13)))
    m.box(6.8, 6.1, 6, 9.2, 9.6, 12.6, rec)                         # receiver
    m.box(7.1, 9.6, 6.4, 8.9, 9.85, 12.2, dark)                     # rib
    m.box(7.7, 9.85, 11.4, 8.3, 10.2, 11.9, black)                  # rear sight
    m.box(6.72, 6.9, 8.2, 6.8, 7.7, 9.8, cyan)                      # accent
    m.box(7.5, 4.5, 8.2, 8.5, 4.95, 11.4, dark)                     # guard
    m.box(7.5, 4.9, 8.2, 8.5, 6.2, 8.65, dark)
    m.box(7.25, 3.6, 12, 8.75, 6.6, 14.2, dw, ('x', -22.5, (8, 6.4, 12.6)))  # wrist grip
    m.box(7.1, 5.0, 14.2, 8.9, 8.4, 20.2, dw)
    m.box(7.2, 6.4, 12.4, 8.8, 9.0, 14.6, dw)
    m.box(7.0, 4.2, 17.2, 9.0, 8.3, 20.6, dw)
    m.box(6.95, 4.0, 20.6, 9.05, 8.5, 21.4, rubber)                 # butt pad
    m.in_part('pump', (8, 7, 1.5))
    rib = dw.but(fn=lambda c: c.mul((c.face not in ('north', 'south')) & (np.floor(c.z * 2) % 3 == 0), .55))
    m.cyl(8, 6.95, 0, 1.35, 5, rib, 'z')
    m.in_part('bolt', (8, 8.6, 9)); m.box(9.1, 8.15, 7.5, 9.3, 9.05, 10.4, steel); m.box(9.3, 8.4, 9.6, 9.8, 8.8, 10.1, steel)
    m.in_part('trigger', (8, 6.2, 10)); m.box(7.75, 5, 9.7, 8.25, 6.3, 10.15, steel)
    m.body()


@prop('desert_eagle', 'Desert Eagle', mass=2.0, rest=.2, snd='metal_heavy', style='pistol', grip=(8, 4.2, 11.4), left=(7.2, 3.6, 11.2), use='gun', sight=(8, 9.05), muzzle=(8, 7.6, .4))
def deagle(m):
    chrome = Mat(0xB9C2CF, 'metal', edge=.2)
    m.box(7.1, 5.2, 2.6, 8.9, 6.5, 12.2, Mat(0x8A94A3, 'metal'))     # frame
    m.box(7.3, 6.4, 1.2, 8.7, 7.1, 3.4, Mat(0x8A94A3, 'metal'))
    grip = Mat(0x23262D, 'rubber', edge=.25, fn=lambda c: c.put((c.face in ('west', 'east')) & (abs(c.lx - 8) > .5) & (abs(c.ly - 3.4) < .55) & (abs(c.lz - 11.3) < .55), 0xD9A441))
    m.box(7.05, .8, 9.8, 8.95, 5.8, 12.5, grip, ('x', -22.5, (8, 5.4, 11)))
    m.box(7, .5, 9.7, 9, 1.0, 12.7, dark, ('x', -22.5, (8, 5.4, 11)))
    m.box(7.6, 3.4, 7.2, 8.4, 3.8, 10, chrome); m.box(7.6, 3.6, 7.0, 8.4, 5.4, 7.4, chrome)
    m.in_part('slide', (8, 7.5, 6))
    sl = Mat(0xC9D2DD, 'metal', edge=.24, fn=lambda c: c.mul((c.face in ('west', 'east')) & (c.z > 9.6) & (np.floor(c.z * 4) % 2 == 0), .62))
    m.box(6.95, 6.5, .6, 9.05, 8.0, 12.4, sl)
    m.box(7.35, 8.0, .9, 8.65, 8.6, 12.2, sl)
    m.box(7.5, 7.0, .45, 8.5, 8.0, .65, Mat(0x0B0C0F))
    m.box(7.75, 8.6, 1.1, 8.25, 9.1, 1.8, Mat(0xFF5A36, glow=True))
    m.box(7.2, 8.6, 11.3, 7.7, 9.1, 11.9, black); m.box(8.3, 8.6, 11.3, 8.8, 9.1, 11.9, black)
    m.box(9.0, 7.0, 5.6, 9.12, 7.9, 8.0, Mat(0x15181D))
    m.in_part('hammer', (8, 6.6, 12.2)); m.box(7.65, 6.3, 12.1, 8.35, 8.0, 12.9, dark)
    m.in_part('trigger', (8, 5.3, 8.7)); m.box(7.75, 3.9, 8.5, 8.25, 5.4, 8.95, chrome)
    m.body()


@prop('taser', 'Taser', mass=.9, rest=.25, snd='plastic', style='pistol', grip=(8, 3.6, 10.9), left=(7.2, 3, 10.8), use='gun', sight=(8, 8.75), muzzle=(8, 6.6, 1.4))
def taser(m):
    y = Mat(0xFFD21F, edge=.16)
    m.box(6.6, 5, 4, 9.4, 8, 12, on(y, 'west', 'east')(lambda c: (c.put((c.z > 9.2) & (np.floor((c.z + c.y) * 1.2) % 2 == 0), BLACK))))
    m.box(6.4, 5.6, 4.6, 9.6, 6.6, 8.6, black)
    m.box(6.9, 8, 5, 9.1, 8.4, 11.6, black)
    m.box(7.75, 8.4, 5.2, 8.25, 8.8, 5.7, cyan); m.box(7.3, 8.4, 11, 7.7, 8.8, 11.5, black); m.box(8.3, 8.4, 11, 8.7, 8.8, 11.5, black)
    m.box(7.1, .6, 9.6, 8.9, 5.4, 12, rubber, ('x', -22.5, (8, 5, 10.8)))
    m.box(7.6, 3, 7, 8.4, 3.4, 9.6, black); m.box(7.6, 3.2, 6.8, 8.4, 5.2, 7.2, black)
    m.box(6.8, 5.1, 1.6, 9.2, 7.9, 4, on(Mat(0x3B4250), 'north')(lambda c: (c.put((abs(c.x - 7.4) < .3) & (abs(c.y - 6.5) < .4), 0xE8F6FF), c.put((abs(c.x - 8.6) < .3) & (abs(c.y - 6.5) < .4), 0xE8F6FF))))
    m.box(6.7, 5.4, 2.4, 6.8, 7.6, 3.2, glow(0x57D7FF)); m.box(9.2, 5.4, 2.4, 9.3, 7.6, 3.2, glow(0x57D7FF))
    m.box(7, 6.2, 1, 7.4, 6.8, 1.7, steel); m.box(8.6, 6.2, 1, 9, 6.8, 1.7, steel)
    m.in_part('trigger', (8, 5.2, 8.4)); m.box(7.75, 3.6, 8.1, 8.25, 5.2, 8.55, Mat(RED))
    m.body()


@prop('knife', 'Knife', mass=.35, rest=.25, snd='metal_light', style='stab', grip=(8, 7.9, 14.6), use='knife', tip=(0, 0, -1), embed=True)
def knife(m):
    bl = Mat(0xD3DCE6, 'metal', edge=.12, fn=lambda c: (c.put((c.face in ('west', 'east')) & (c.y < 7.5), 0xF4FAFF), c.mul((c.face in ('west', 'east')) & (c.y > 8.7) & (c.y < 9.0), .7)))
    m.box(7.75, 7, 3.4, 8.25, 9.2, 9.6, bl); m.box(7.75, 7.4, 2.4, 8.25, 9.1, 3.4, bl); m.box(7.75, 7.9, 1.5, 8.25, 9.0, 2.4, bl); m.box(7.8, 8.4, .8, 8.2, 8.9, 1.5, bl)
    m.box(7.3, 6.7, 9.5, 8.7, 9.4, 10.1, dark)
    h = Mat(0x2B2F38, 'rubber', edge=.24)
    m.box(7.4, 7.1, 10.1, 8.6, 9, 14.6, h)
    for z in (11, 12.4, 13.8): m.box(7.3, 7.8, z - .25, 8.7, 8.3, z + .25, steel)
    m.box(7.3, 6.8, 14.4, 8.7, 9.1, 15.1, Mat(ORANGE))


@prop('crowbar', 'Crowbar', mass=2.6, rest=.3, snd='metal_heavy', style='tool', grip=(8, 3, 8), use='crowbar')
def crowbar(m):
    r = Mat(0xD8322C, 'metal', edge=.2)
    tip = Mat(0x8892A0, 'metal')
    m.cyl(8, 1.6, 8, .72, 13, r)
    m.box(7.2, .4, 7.5, 8.8, 1.8, 8.5, tip); m.box(7, -.6, 7.7, 9, .6, 8.2, tip)
    m.box(7.3, 14.2, 6.4, 8.7, 15.6, 8.7, r); m.box(7.3, 14.8, 4.8, 8.7, 16, 6.8, r)
    m.box(7.3, 13.8, 3.6, 8.7, 15.4, 5.2, r); m.box(7.2, 12.4, 3.3, 7.8, 14.2, 4.1, tip); m.box(8.2, 12.4, 3.3, 8.8, 14.2, 4.1, tip); m.box(7.2, 13.6, 3.3, 8.8, 14.4, 4.3, tip)
    m.cyl(8, 2.4, 8, .86, 3.2, rubber)


# ------------------------------------------------------------------ cafeteria

def mug_shape(m, mat, inside=0x5A3520):
    m.tube(8, 0, 8, 2.1, 4.4, .45, mat); m.cyl(8, .02, 8, 1.8, .5, mat)
    m.cyl(8, .5, 8, 1.72, 3.0, Mat(inside, edge=0, fn=lambda c: c.mul((c.x - 8) ** 2 + (c.z - 8) ** 2 > 2.0, 1.35)))
    m.box(7.65, 3.1, 9.9, 8.35, 3.75, 11.5, mat); m.box(7.65, .9, 9.9, 8.35, 1.55, 11.5, mat); m.box(7.65, 1.2, 11, 8.35, 3.5, 11.65, mat)


@prop('mug', 'Coffee Mug', mass=.4, rest=.12, snd='ceramic', brk=.5, style='mug', grip=(8, 2.3, 11.2), fp=((.40, -.36, -.72), (6, 48, 0)), rooms='cafeteria command lounge atrium')
def mug(m): mug_shape(m, Mat(0xF3EFE6, fn=lambda c: c.put((c.face not in ('up', 'down')) & (c.y > 1.0) & (c.y < 1.8), 0x27B8C6)))


@prop('numbered_mug', 'Numbered Mug', mass=.4, rest=.12, snd='ceramic', brk=.5, style='mug', grip=(8, 2.3, 11.2), fp=((.40, -.36, -.72), (6, 48, 0)), rooms='cafeteria command laboratory')
def nmug(m):
    base = Mat(0x2F62D9)
    mug_shape(m, base)
    m.box(5.8, 1, 7.0, 5.92, 3.6, 9.0, Mat(0xF5F1E8, edge=0, fn=lambda c: text(c, '07', 1, 3, 0x173A8C) if c.face == 'west' else None))
    m.box(10.08, 1, 7.0, 10.2, 3.6, 9.0, Mat(0xF5F1E8, edge=0, fn=lambda c: text(c, '07', 1, 3, 0x173A8C) if c.face == 'east' else None))


@prop('plate', 'Plate', mass=.5, rest=.1, snd='ceramic', brk=.42, style='flat', grip=(8, .7, 11.4), rooms='cafeteria lounge')
def plate(m):
    w = Mat(0xF4F1EA, edge=0, fn=lambda c: (c.put((c.face == 'up') & (abs(np.hypot(c.x - 8, c.z - 8) - 3.75) < .2), 0x27B8C6), c.mul((c.face == 'up') & (abs(np.hypot(c.x - 8, c.z - 8) - 2.6) < .15), .86)))
    m.cyl(8, 0, 8, 2.4, .45, w); m.cyl(8, .35, 8, 4.4, .5, w, n=16); m.tube(8, .6, 8, 4.4, .45, .5, w, n=16)


@prop('pan', 'Frying Pan', mass=1.4, rest=.35, snd='pan', style='stab', grip=(8, 1.5, 17.2), rooms='cafeteria', dmg=3.5)
def pan(m):
    k = Mat(0x33383F, 'metal', edge=.1)
    m.cyl(8, 0, 6, 3.8, .5, k, n=16); m.tube(8, .3, 6, 4.1, 1.5, .4, k, n=16)
    m.cyl(8, .5, 6, 3.5, .06, Mat(0x1C1F24, edge=0, noise=.05), n=16)
    m.box(7.3, 1, 9.8, 8.7, 1.6, 12, steel); m.box(7.1, .9, 12, 8.9, 1.9, 18, Mat(0x8E2F28, 'wood', edge=.2)); m.box(7.7, 1.2, 17, 8.3, 1.95, 17.5, black)


@prop('fork', 'Fork', mass=.08, rest=.3, snd='cutlery', style='stab', grip=(8, 8, 14.7), rooms='cafeteria', dmg=1.5, tip=(0, 0, -1))
def fork(m):
    m.box(7.6, 7.8, 8, 8.4, 8.3, 14.5, steel); m.box(7.3, 7.75, 13.2, 8.7, 8.35, 15.2, steel); m.box(6.7, 7.8, 6.2, 9.3, 8.3, 8.2, steel)
    for x in (6.7, 7.4, 8.1, 8.8): m.box(x, 7.85, 3.4, x + .5, 8.25, 6.3, steel)


@prop('spoon', 'Spoon', mass=.08, rest=.3, snd='cutlery', style='stab', grip=(8, 8, 14.7), rooms='cafeteria', dmg=.5)
def spoon(m):
    m.box(7.6, 7.8, 7.2, 8.4, 8.3, 14.5, steel); m.box(7.3, 7.75, 13.2, 8.7, 8.35, 15.2, steel)
    m.box(6.8, 7.5, 3.4, 9.2, 7.9, 7.4, Mat(0x8995A5, 'metal')); m.box(7.2, 7.5, 2.9, 8.8, 7.9, 3.5, Mat(0x8995A5, 'metal'))
    m.box(6.5, 7.6, 3.5, 6.95, 8.3, 7.2, steel); m.box(9.05, 7.6, 3.5, 9.5, 8.3, 7.2, steel); m.box(6.9, 7.6, 2.6, 9.1, 8.3, 3.1, steel); m.box(6.9, 7.6, 7.1, 9.1, 8.3, 7.6, steel)


@prop('rolling_pin', 'Rolling Pin', mass=1.2, rest=.25, snd='wood', shape='cyl:y', style='tool', grip=(8, 1.4, 8), rooms='cafeteria', dmg=3)
def rolling_pin(m):
    l = Mat(0xD9A566, 'wood'); m.cyl(8, 3, 8, 1.5, 10, l); m.cyl(8, 0, 8, .7, 16, Mat(0xB4472F)); m.cyl(8, 0, 8, .95, .8, Mat(0xB4472F)); m.cyl(8, 15.2, 8, .95, .8, Mat(0xB4472F))


@prop('bread', 'Bread Loaf', mass=.5, rest=.15, snd='food', style='mug', grip=(8, 1.6, 8), rooms='cafeteria', use='eat', feed=.45, hard=.1)
def bread(m):
    def f(c):
        c.put((c.face == 'up') & (np.abs((c.z + c.x * .45) % 2.6 - 1.3) < .3), 0xF3D8A0)
    cr = Mat(0xC98540, noise=.05, edge=.18, fn=f)
    m.box(5.8, 0, 3.4, 10.2, 2.6, 12.6, cr); m.box(6.2, 2.4, 3.7, 9.8, 3.5, 12.3, cr); m.box(6.1, .3, 3, 9.9, 2.8, 13, cr)


@prop('burger', 'Burger', mass=.4, rest=.1, snd='food', style='mug', grip=(8, 1.8, 9), rooms='cafeteria', use='eat', feed=.65, hard=.1)
def burger(m):
    b = Mat(0xDD9845, noise=.03, fn=lambda c: c.put((c.face == 'up') & (c.rng.random((c.h, c.w)) < .07), 0xFFF0C8))
    m.box(5.6, 0, 5.6, 10.4, .9, 10.4, b); m.box(5.2, .85, 5.2, 10.8, 1.3, 10.8, Mat(0x63C23C, noise=.09)); m.box(5.4, 1.25, 5.4, 10.6, 2.05, 10.6, Mat(0x5E321C, noise=.07))
    m.box(5.5, 2.0, 5.5, 10.5, 2.3, 10.5, Mat(0xFFBE2B)); m.box(6.6, 1.5, 5.3, 9, 2.1, 5.5, Mat(0xFFBE2B)); m.box(5.3, 1.4, 7, 5.5, 2.1, 9, Mat(0xFFBE2B)); m.box(5.7, 2.28, 5.7, 10.3, 2.65, 10.3, Mat(0xD8362A))
    m.box(5.5, 2.6, 5.5, 10.5, 3.7, 10.5, b); m.box(5.9, 3.65, 5.9, 10.1, 4.3, 10.1, b)


@prop('soda', 'Soda Can', mass=.38, rest=.3, snd='can', shape='cyl:y', style='mug', grip=(8, 2.2, 8), rooms='cafeteria lounge atrium cargo', use='soda', feed=.35)
def soda(m):
    def f(c):
        if c.face in ('up', 'down'): return
        a = np.degrees(np.arctan2(c.x - 8, c.z - 8))
        c.put(c.y > 3.5, 0xF7F4EC)
        c.put(abs(c.y - 2.3 + np.sin(np.radians(a * 2)) * .7) < .42, 0xFFE14A)
        c.put(c.y < .55, 0x7E1A8E)
    m.cyl(8, .3, 8, 1.55, 3.9, Mat(0xC92BD0, 'metal', edge=0, fn=f)); m.cyl(8, 0, 8, 1.25, 4.5, steel.but(edge=.05))
    m.box(7.55, 4.5, 7.2, 8.45, 4.62, 8.6, Mat(0xE7EDF4)); m.box(7.75, 4.5, 8.7, 8.25, 4.56, 9.0, Mat(0x15181D))


@prop('squeeze_bottle', 'Mustard Bottle', mass=.4, rest=.35, snd='plastic', shape='cyl:y', style='mug', grip=(8, 2.6, 8), rooms='cafeteria', use='squeeze', hard=.4)
def squeeze(m):
    y = Mat(0xFFC21A, edge=0, fn=lambda c: (c.put((c.face not in ('up', 'down')) & (c.y > 1.6) & (c.y < 3.6), 0xFFF3D0), c.put((c.face not in ('up', 'down')) & (abs(c.y - 2.6) < .3), 0xC23A22)))
    m.cyl(8, 0, 8, 1.7, 5, y); m.cyl(8, 5, 8, 1.4, .7, Mat(0xE0A312)); m.cyl(8, 5.7, 8, .75, .8, Mat(0xE0A312)); m.cyl(8, 6.5, 8, .38, 1.1, Mat(0xE0A312))


@prop('banana', 'Banana', mass=.18, rest=.15, snd='food', style='mug', grip=(8, 2.4, 9.2), rooms='cafeteria hydroponics lounge', use='banana', feed=.35, hard=.2)
def banana(m):
    y = Mat(0xFFDB3A, edge=.14, fn=lambda c: c.put(c.rng.random((c.h, c.w)) < .015, 0x9A6B1E))
    m.box(7.1, 1.7, 7.4, 8.9, 5.3, 9.2, y); m.box(7.15, .5, 6.6, 8.85, 2.4, 8.6, y); m.box(7.25, -.1, 5.4, 8.75, 1.4, 7.2, y); m.box(7.5, -.2, 4.7, 8.5, .8, 5.6, Mat(0x5B4116))
    m.box(7.15, 4.8, 6.7, 8.85, 6.6, 8.6, y); m.box(7.3, 6, 5.8, 8.7, 7.5, 7.6, y); m.box(7.6, 7, 5.2, 8.4, 8.1, 6.2, Mat(0xA9B32F)); m.box(7.65, 7.7, 4.7, 8.35, 8.6, 5.5, Mat(0x6E5418))


@prop('banana_peel', 'Banana Peel', mass=.08, rest=.02, fric=.12, snd='food', style='flat', grip=(8, .8, 8), use='peel', upright=True, hard=0, spawn=False)
def peel(m):
    y = Mat(0xFFD62E, edge=.12, fn=lambda c: c.put((c.face == 'down'), 0xF7EBB2)); w = Mat(0xF8EDBE)
    m.box(7.1, .2, 7.1, 8.9, 1.6, 8.9, y); m.box(7.5, 1.5, 7.5, 8.5, 2.6, 8.5, Mat(0x8C6A1C))
    for sx, sz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        a = 8 + sx * .8, 8 + sz * .8; b = 8 + sx * 3.2, 8 + sz * 3.2; c = 8 + sx * 5, 8 + sz * 5
        px, pz = .85 * abs(sz), .85 * abs(sx)
        m.box(a[0] - px, .55, a[1] - pz, b[0] + px, 1.1, b[1] + pz, y); m.box(b[0] - px, 0, b[1] - pz, c[0] + px, .55, c[1] + pz, y)
        m.box(a[0] - px * .7, 1.08, a[1] - pz * .7, b[0] + px * .7, 1.14, b[1] + pz * .7, w)


@prop('cup_noodles', 'Cup Noodles', mass=.3, rest=.2, snd='paper', shape='cyl:y', style='mug', grip=(8, 2.4, 8), rooms='cafeteria lounge communications', use='eat', feed=.5, hard=.2)
def noodles(m):
    def f(c):
        if c.face in ('up', 'down'): return
        c.put((c.y > 1.2) & (c.y < 3.4), 0xE5402F); c.put(abs(c.y - 2.3) < .35, 0xFFD15C)
    m.cyl(8, 0, 8, 1.7, 1.6, Mat(0xF6F0E2, edge=0, fn=f)); m.cyl(8, 1.5, 8, 1.95, 1.6, Mat(0xF6F0E2, edge=0, fn=f)); m.cyl(8, 3, 8, 2.2, 1.6, Mat(0xF6F0E2, edge=0, fn=f))
    m.cyl(8, 4.55, 8, 1.85, .2, Mat(0xF2C766, noise=.13, edge=0)); m.box(8.4, 4.4, 6.4, 8.8, 7.4, 6.8, Mat(0xC98B4B, 'wood'), ('z', -22.5, (8.6, 4.6, 6.6))); m.box(7.7, 4.4, 6.2, 8.1, 7.4, 6.6, Mat(0xC98B4B, 'wood'), ('z', -22.5, (8, 4.6, 6.4)))


# ------------------------------------------------------------------ engineering

@prop('wrench', 'Wrench', mass=1.5, rest=.35, snd='metal_heavy', style='tool', grip=(8, 3, 8), rooms='engineering reactor cargo life_support', dmg=3.5)
def wrench(m):
    s = Mat(0xB7C1CE, 'metal', edge=.2)
    m.box(7.45, 2, 7.1, 8.55, 11, 8.9, on(s, 'west', 'east')(lambda c: c.mul((abs(c.z - 8) < .45) & (c.y > 3) & (c.y < 10), .68)))
    m.box(7.2, 10.6, 6, 8.8, 12.6, 10, s); m.box(7.2, 12.4, 5.4, 8.8, 15, 7, s); m.box(7.2, 12.4, 9, 8.8, 14.4, 10.6, s)
    m.box(7.2, -.4, 6.6, 8.8, .8, 9.4, s); m.box(7.2, .6, 6.4, 8.8, 2.4, 7.4, s); m.box(7.2, .6, 8.6, 8.8, 2.4, 9.6, s); m.box(7.4, 1.8, 7, 8.6, 2.6, 9, s)
    m.box(7.35, 5, 7, 8.65, 5.7, 9, Mat(ORANGE)); m.box(7.35, 8.2, 7, 8.65, 8.6, 9, Mat(ORANGE))


@prop('screwdriver', 'Screwdriver', mass=.25, rest=.3, snd='metal_light', style='stab', grip=(8, 8, 14.8), rooms='engineering reactor communications', dmg=2.5, tip=(0, 0, -1))
def screwdriver(m):
    m.cyl(8, 8, 2.6, .45, 7.6, steel, 'z'); m.box(7.4, 7.8, 1.8, 8.6, 8.2, 3.2, steel)
    h = Mat(0xFF7A1F, edge=.05, fn=lambda c: c.put((c.face not in ('north', 'south')) & (c.u % 4 == 1) & (c.z > 11.2) & (c.z < 14), 0x23272F))
    m.cyl(8, 8, 10, 1.15, 5, h, 'z'); m.cyl(8, 8, 14.9, .9, .7, black, 'z'); m.cyl(8, 8, 9.7, .8, .5, black, 'z')


@prop('hammer', 'Hammer', mass=1.3, rest=.3, snd='metal_heavy', style='tool', grip=(8, 2.4, 8), rooms='engineering cargo', dmg=4)
def hammer(m):
    m.box(7.35, 3.6, 7.3, 8.65, 12.6, 8.7, Mat(0xC58A4C, 'wood')); m.box(7.15, 0, 7.1, 8.85, 4.2, 8.9, rubber)
    m.box(7, 11.6, 6.3, 9, 13.8, 9.4, dark); m.box(6.7, 11.4, 4.2, 9.3, 14, 6.4, steel); m.box(7.1, 12.9, 9.2, 8.9, 13.7, 10.8, dark); m.box(7.1, 12.4, 10.6, 7.8, 13.3, 12.2, dark); m.box(8.2, 12.4, 10.6, 8.9, 13.3, 12.2, dark)


@prop('extinguisher', 'Fire Extinguisher', mass=6, rest=.2, snd='tank', shape='cyl:y', style='carry2', grip=(8, 13.2, 8.6), left=(6.2, 8, 5.4), rooms='engineering reactor cafeteria cargo', use='extinguisher', dmg=4, muzzle=(5.4, 11.2, 4.2))
def extinguisher(m):
    def f(c):
        if c.face in ('up', 'down'): return
        c.put((c.y > 4) & (c.y < 7.2), 0xF6F1E6); c.put((c.y > 5.2) & (c.y < 6.0), 0xE2342F)
    m.cyl(8, .3, 8, 2.8, 9.7, Mat(0xDB2B27, 'metal', edge=0, fn=f), n=16); m.cyl(8, 0, 8, 2.5, .5, black); m.cyl(8, 9.9, 8, 2.1, .7, Mat(0xDB2B27, 'metal', edge=0)); m.cyl(8, 10.5, 8, 1, 1.3, steel)
    m.box(7.3, 11.6, 6.4, 8.7, 12.5, 9.6, dark); m.box(7.4, 12.2, 8.6, 8.6, 13, 12, black)
    m.box(8.9, 11.4, 7.4, 9.4, 12.6, 8.6, on(ivory, 'east')(lambda c: c.put((c.z < 8), GREEN)))
    m.box(5.2, 10.8, 6, 5.9, 11.5, 8.6, black); m.box(5.2, 11.2, 7.4, 7.4, 11.9, 8.2, black)
    m.cyl(5.55, 11.15, 3.4, .75, 2.8, black, 'z'); m.cyl(5.55, 11.15, 3.1, .95, .6, black, 'z')
    m.in_part('lever', (8, 12.7, 7)); m.box(7.4, 13.2, 6.8, 8.6, 13.9, 12.2, Mat(0xE8B31C, 'metal')); m.box(7.5, 12.4, 6.6, 8.5, 13.6, 7.4, steel); m.body()


@prop('fuel_container', 'Fuel Container', mass=20, rest=.1, fric=.65, snd='tank', style='carry', grip=(8, 12.2, 8), rooms='engineering reactor cargo', dmg=6, cool=26)
def fuel(m):
    def f(c):
        if c.face in ('west', 'east'):
            d1, d2 = abs((c.y - 1.2) - (c.z - 3.6)), abs((c.y - 1.2) - (12.4 - c.z))
            c.mul(((d1 < .45) | (d2 < .45)) & (c.y > 1.2) & (c.y < 9.2), .78)
        if c.face in ('north', 'south', 'west', 'east'): c.put((c.y > 8.9) & (c.y < 9.7) & (np.floor((c.x + c.z + c.y) * .8) % 2 == 0), BLACK)
    r = Mat(0xE4571E, edge=.18, fn=f)
    m.box(4.8, 0, 2.6, 11.2, 10.4, 13.4, r); m.box(5.2, 10.4, 3.2, 10.8, 11, 12.8, r)
    m.box(7.3, 11.6, 5.6, 8.7, 12.8, 11.2, r); m.box(7.3, 10.8, 5.4, 8.7, 12.3, 6.4, r); m.box(7.3, 10.8, 10.4, 8.7, 12.3, 11.4, r)
    m.cyl(8, 10.8, 4, .95, 1.6, black); m.box(4.7, 3.2, 5.6, 4.82, 7.2, 10.4, Mat(0xFFC928, edge=0, fn=lambda c: c.put((abs(c.z - 8) < (7 - c.y) * .42) & (c.y > 3.7), BLACK)))
    m.box(11.18, 3.2, 5.6, 11.3, 7.2, 10.4, Mat(0xFFC928, edge=0, fn=lambda c: c.put((abs(c.z - 8) < (7 - c.y) * .42) & (c.y > 3.7), BLACK)))


@prop('battery', 'Power Cell', mass=5, rest=.15, snd='metal_heavy', shape='cyl:y', style='carry', grip=(8, 9.4, 8), rooms='engineering reactor life_support communications', use='battery', dmg=3)
def battery(m):
    m.cyl(8, 0, 8, 2.8, 1.4, dark); m.shell(8, 1.3, 8, 2.35, 5.4, glass(0x54D8FF, 90)); m.cyl(8, 1.3, 8, 1.3, 5.4, Mat(0x6CEBFF, glow=True, fn=lambda c: c.put((c.face not in ('up', 'down')) & (np.floor(c.y * 1.5) % 2 == 0), 0x1FA5E8)))
    m.cyl(8, 6.6, 8, 2.8, 1.3, dark); m.box(5.1, .3, 7.4, 5.3, 1.1, 8.6, cyan); m.box(10.7, .3, 7.4, 10.9, 1.1, 8.6, cyan)
    m.box(5.8, 7.6, 7.4, 6.6, 9.6, 8.6, black); m.box(9.4, 7.6, 7.4, 10.2, 9.6, 8.6, black); m.box(5.8, 9.0, 7.4, 10.2, 9.8, 8.6, black)


@prop('toolbox', 'Toolbox', mass=7, rest=.12, snd='toolbox', style='carry', grip=(8, 8.6, 8), rooms='engineering reactor cargo life_support', dmg=4.5, cool=22)
def toolbox(m):
    r = Mat(0xD2362E, 'metal', edge=.2)
    m.box(5, 0, 2, 11, 4.4, 14, r); m.box(5.4, 4.4, 2.2, 10.6, 5.8, 13.8, r); m.box(6.4, 5.8, 2.6, 9.6, 6.6, 13.4, r)
    m.box(4.9, 4.1, 1.9, 11.1, 4.5, 14.1, dark)
    for z in (4.4, 10.6): m.box(4.7, 3.2, z, 5, 5.1, z + 1, steel); m.box(11, 3.2, z, 11.3, 5.1, z + 1, steel)
    m.box(7.5, 6.4, 4.4, 8.5, 8.4, 5.2, dark); m.box(7.5, 6.4, 10.8, 8.5, 8.4, 11.6, dark); m.box(7.4, 8.1, 4.4, 8.6, 9.1, 11.6, black)


@prop('cable_spool', 'Cable Spool', mass=9, rest=.15, snd='wood', shape='cyl:x', style='carry', grip=(8, 10.6, 8), rooms='engineering communications cargo', dmg=4, cool=24)
def spool(m):
    def side(c):
        r = np.hypot(c.y - 5.5, c.z - 8)
        if c.face in ('west', 'east'): c.put(r < 1.2, 0x15181D); c.mul(abs(r - 4.2) < .25, .7); c.put((abs(r - 2.6) < .35) & ((np.floor(np.degrees(np.arctan2(c.y - 5.5, c.z - 8)) / 30) % 3) == 0), 0x4A525F)
    w = Mat(0xCB9355, 'wood', edge=0, fn=side)
    m.cyl(3.4, 5.5, 8, 5.4, 1.2, w, 'x', 16); m.cyl(11.4, 5.5, 8, 5.4, 1.2, w, 'x', 16)
    m.cyl(4.6, 5.5, 8, 4.1, 6.8, Mat(0x2B63E0, edge=0, fn=lambda c: c.mul((c.face not in ('east', 'west')) & (np.floor(c.x * 2) % 2 == 0), .62)), 'x', 16)


@prop('mask', 'Respirator Mask', mass=.5, fp=((.33, -.40, -.78), (10, 152, 0)), fpgrip=(8, .6, 8.6), rest=.25, snd='rubber', style='mug', grip=(8, 2, 10), rooms='engineering waste reactor', hard=.6)
def mask(m):
    b = Mat(0x343A45, 'rubber', edge=.18)
    m.box(5, 1.6, 6.6, 11, 7.6, 9.6, b); m.box(5.6, .6, 5.6, 10.4, 3.4, 9.4, b)
    lens = Mat(0x4CC9E8, edge=.1, fn=lambda c: c.mul((c.u + c.v) % 7 < 2, 1.35))
    m.box(5.5, 4.2, 6.2, 7.7, 6.8, 6.7, lens); m.box(8.3, 4.2, 6.2, 10.5, 6.8, 6.7, lens); m.box(5.2, 6.8, 6.3, 10.8, 7.2, 6.8, Mat(ORANGE))
    for x in (4.9, 11.1): m.cyl(x, 2.2, 4.6, 1.15, 2, Mat(0x8E98A6, 'metal'), 'z')
    m.box(7.2, 1.2, 4.9, 8.8, 2.8, 5.7, Mat(ORANGE)); m.box(4.7, 5, 8.4, 5.1, 6, 12, black); m.box(10.9, 5, 8.4, 11.3, 6, 12, black); m.box(4.7, 5, 11.6, 11.3, 6, 12, black)
