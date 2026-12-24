"""Medical, laboratory, command, recreation and department set dressing models."""
from item_models_a import *
from item_models_a import _F

# ------------------------------------------------------------------ medical and lab

@prop('clipboard', 'Clipboard', mass=.35, rest=.2, snd='wood', style='flat', grip=(8, .4, 12.4), rooms='medical laboratory command life_support', tilt=45)
def clipboard(m):
    def f(c):
        if c.face != 'up': return
        ln = (c.v % 3 == 1) & (c.u > 2) & (c.v > 9) & (c.v < c.h - 4); c.put(ln & (c.u < c.w - 3 - (c.v * 7 % 9)), 0x8FA0B5)
        c.put((c.v > 3) & (c.v < 7) & (c.u > 2) & (c.u < 14), 0x27B8C6); c.put((c.u == c.w - 5) & (c.v % 6 == 1) & (c.v > 9), RED)
    m.box(4.6, 0, 3, 11.4, .5, 13, Mat(0xA9713D, 'wood')); m.box(5, .5, 4, 11, .62, 12.6, Mat(0xF8F6EF, fn=f, noise=.01, edge=.04)); m.box(6.6, .5, 2.8, 9.4, 1.2, 4.3, steel); m.box(7.4, .9, 2.4, 8.6, 1.4, 3.2, steel)


def flask(m, liquid, cap=0xF1EDE4, r=1.1, h=4.2, lv=2.8, x=8, y=0, z=8):
    m.cyl(x, y + .25, z, r * .78, lv, Mat(liquid, edge=0, glow=True)); m.shell(x, y, z, r, h, glass()); m.cyl(x, y + h, z, r * 1.12, .8, Mat(cap))


@prop('vial', 'Sample Vial', mass=.12, rest=.2, snd='glass', brk=.45, shape='cyl:y', style='mug', grip=(8, 2, 8), rooms='medical laboratory')
def vial(m): flask(m, 0x7CF07A, 0x2C6BE8, 1.15, 4.6, 3)


@prop('health_scanner', 'Health Scanner', mass=.6, rest=.25, snd='plastic', style='device', grip=(8, 3, 9), rooms='medical medical life_support', use='scanner', muzzle=(8, 7.6, 7))
def scanner(m):
    m.box(5.8, 3.2, 7, 10.2, 9, 9, ivory); m.box(6.9, 0, 7.2, 9.1, 3.4, 8.9, Mat(0x2B313B, 'rubber', edge=.2)); m.box(5.7, 8.4, 6.7, 10.3, 9.6, 9.1, Mat(0x24C9A6))
    def scr(c):
        c.put((c.u >= 0), 0x07231F); y = c.h // 2 + 2
        for u in range(c.w):
            p = u % 11; o = {3: -1, 4: -4, 5: 3, 6: 1}.get(p, 0); c.put((c.u == u) & (abs(c.v - y - o) < 1), 0x54FFC4)
        c.put((abs(c.u - 3) + abs(c.v - 3) < 3) & ((c.u == 3) | (c.v == 3)), 0xFF5470)
    m.box(6.3, 4.4, 9, 9.7, 8.2, 9.12, Mat(0x07231F, glow=True, fn=lambda c: scr(c) if c.face == 'south' else None))
    m.box(6.6, 3.5, 9, 7.6, 4.1, 9.15, Mat(GREEN)); m.box(8.4, 3.5, 9, 9.4, 4.1, 9.15, Mat(RED))
    m.box(6.6, 6.4, 6.6, 9.4, 8, 7, glow(0x63FFD1)); m.box(7.4, 9.6, 7.4, 8.6, 10.2, 8.6, glow(0x63FFD1))


@prop('chemical_container', 'Chemical Container', mass=2.6, rest=.15, snd='plastic_heavy', brk=0, style='jug', grip=(8, 7.4, 9.2), rooms='laboratory medical waste', dmg=2.5)
def chem(m):
    b = Mat(0xF3F0E6, edge=.16)
    m.box(5.2, 0, 5.2, 10.8, 6.2, 10.8, b); m.box(5.7, 6.2, 5.7, 10.3, 7, 10.3, b); m.cyl(8, 7, 7, 1.25, 1.4, Mat(PURPLE))
    m.box(7.4, 7, 9, 8.6, 8.4, 10.2, b); m.box(7.4, 7.9, 7.8, 8.6, 8.7, 10.2, b)
    def lab(c): c.put((abs(c.lx - 8) + abs(c.ly - 3.2) < 1.7), 0xF5C518); c.put((abs(c.lx - 8) < .3) & (c.ly > 2.7) & (c.ly < 4.2), BLACK); c.put((abs(c.lx - 8) < .3) & (abs(c.ly - 2.2) < .2), BLACK)
    m.box(5.9, 1, 5.08, 10.1, 5.4, 5.2, Mat(PURPLE, edge=.05, fn=lab)); m.box(5.9, 1, 10.8, 10.1, 5.4, 10.92, Mat(PURPLE, edge=.05, fn=lab))


@prop('syringe', 'Empty Syringe', mass=.08, rest=.25, snd='plastic', style='stab', grip=(8, 8, 13.6), rooms='medical laboratory', dmg=.8, tip=(0, 0, -1), use='syringe')
def syringe(m):
    m.shell(8, 8, 5.4, .95, 6, glass(0xE4F8FF, 95), 'z'); m.cyl(8, 8, 5, .7, .6, ivory, 'z'); m.box(7.9, 7.9, 2.2, 8.1, 8.1, 5.1, steel)
    for z in range(3): m.box(8.0, 8.86, 6.6 + z * 1.4, 8.7, 9.0, 6.85 + z * 1.4, black)
    m.box(6.6, 7.6, 11.2, 9.4, 8.4, 11.7, ivory)
    m.in_part('plunger', (8, 8, 11)); m.cyl(8, 8, 8.4, .72, .9, black, 'z'); m.box(7.7, 7.7, 9.2, 8.3, 8.3, 14, Mat(0x33C4E0)); m.box(6.9, 7.3, 13.8, 9.1, 8.7, 14.3, Mat(0x33C4E0)); m.body()


@prop('pressure_monitor', 'Pressure Monitor', mass=1.4, rest=.2, snd='plastic', style='two', grip=(10.6, 3, 9), left=(5.4, 3, 9), rooms='medical life_support', use='monitor')
def monitor(m):
    m.box(4.8, 0, 6, 11.2, 6.6, 9.6, ivory); m.box(5.3, 6.6, 6.6, 10.7, 7.2, 9.2, Mat(0x24C9A6))
    def dial(c):
        r = np.hypot(c.x - 8, c.y - 3.9); a = np.degrees(np.arctan2(c.x - 8, c.y - 3.9))
        c.put(r < 2.3, 0xF7FBFF); c.put((r < 2.3) & (r > 1.75) & (a > 50) & (a < 125), RED); c.put((r < 2.3) & (r > 1.75) & (a < 50) & (a > -30), 0x46CF6B); c.put((r < 2.3) & (r > 1.75) & (a <= -30) & (a > -125), YELLOW); c.put(abs(r - 2.45) < .16, 0x3A424F)
        c.put((c.y < .9) & (abs(c.x - 8) < 1.6) & (c.y > .4), 0x12312C)
    m.box(5.2, .3, 9.6, 10.8, 6.4, 9.72, Mat(0xD9DDE0, edge=.05, fn=lambda c: dial(c) if c.face == 'south' else None))
    m.box(3.9, 1.4, 7, 4.8, 2.3, 7.9, black); m.cyl(3.2, .4, 7.4, .9, 2.6, Mat(0x2C6BE8, 'rubber'))
    m.in_part('needle', (8, 3.9, 9.8)); m.box(7.85, 3.7, 9.74, 8.15, 5.8, 9.86, Mat(RED)); m.box(7.6, 3.5, 9.72, 8.4, 4.3, 9.92, black); m.body()


@prop('pill_bottle', 'Pill Bottle', mass=.15, rest=.35, snd='pills', shape='cyl:y', style='mug', grip=(8, 1.8, 8), rooms='medical medical lounge', use='rattle', hard=.6)
def pills(m):
    m.cyl(8, .1, 8, 1.2, 2.1, Mat(0xF4F4F4, edge=0, fn=lambda c: c.put(np.floor(c.x * 1.7 + np.floor(c.y * 2) + c.z) % 2 == 0, 0xFF5E7A)))
    m.shell(8, 0, 8, 1.55, 3.8, glass(0xFF8A1F, 130)); m.cyl(8, 1.1, 8, 1.6, 1.7, Mat(0xF8F5EC, edge=0, fn=lambda c: c.put((c.v % 3 == 1) & (c.u > 0) & (c.face not in ('up', 'down')), 0x9AA7B8))); m.cyl(8, 3.8, 8, 1.75, 1.2, Mat(0xF3F1EA, edge=.05))


@prop('microscope_slide', 'Microscope Slide', mass=.03, rest=.2, snd='glass', brk=.55, style='flat', grip=(8, .2, 9), rooms='laboratory laboratory medical')
def slide(m):
    m.box(7.2, .1, 6.9, 8.8, .3, 9.1, Mat(0xE67BC4, alpha=190, edge=.05, noise=.2)); m.box(6.6, 0, 5, 9.4, .4, 11.4, glass(0xCFF4FF, 110)); m.box(6.62, .4, 9.8, 9.38, .46, 11.38, Mat(0xF5F1E8, fn=lambda c: c.put((c.v % 2 == 1) & (c.u > 1) & (c.u < c.w - 2), 0x6E7F99)))


@prop('gloves', 'Medical Gloves', mass=.08, rest=.1, snd='rubber', style='flat', grip=(8, .6, 11.6), rooms='medical laboratory', use='slap', hard=.1)
def gloves(m):
    for ox, oy, col in ((-1.5, 0, 0x37B8F0), (1.7, .7, 0x46C6FF)):
        g = Mat(col, 'rubber', edge=.14)
        m.box(6.3 + ox, oy, 7.4, 9.5 + ox, oy + .8, 12, g); m.box(6.2 + ox, oy - .02, 11.6, 9.6 + ox, oy + .95, 12.8, Mat(0x1F8CC4))
        for i, l in enumerate((3.8, 3.1, 3.3, 4.2)): m.box(6.3 + ox + i * .82, oy + .05, l, 7.02 + ox + i * .82, oy + .72, 7.5, g)
        m.box(5.0 + ox, oy + .05, 7.6, 6.4 + ox, oy + .72, 8.6, g); m.box(5.0 + ox, oy + .05, 6.4, 5.75 + ox, oy + .72, 7.8, g)


@prop('specimen_jar', 'Specimen Jar', fp=((.35, -.46, -.80), (8, 156, 0)), fpgrip=(8, 1, 8), mass=1.1, rest=.15, snd='glass', brk=.42, shape='cyl:y', style='mug', grip=(8, 3.6, 8), rooms='laboratory laboratory medical', use='jar', dmg=2)
def jar(m):
    m.cyl(8, 0, 8, 2.75, .6, dark); m.shell(8, .5, 8, 2.6, 6.6, Mat(0x7BF59A, 'glass', alpha=78, edge=0)); m.cyl(8, 7.1, 8, 2.75, 1.1, dark); m.cyl(8, 8.2, 8, 1.7, .5, steel); m.box(7, .1, 5.15, 9, .5, 5.3, glow(0x7BF59A))
    m.in_part('creature', (8, 3.8, 8)); g = Mat(0xF26BB0, edge=.2)
    m.box(7, 3.6, 7, 9, 5.6, 9, g); m.box(7.2, 5.5, 7.2, 8.8, 6, 8.8, g); m.box(7.2, 4.2, 6.8, 7.8, 4.9, 7.02, Mat(0xFFFFFF, glow=True, fn=lambda c: c.put((c.u == c.w // 2) & (c.v >= 1), 0x101018))); m.box(8.2, 4.2, 6.8, 8.8, 4.9, 7.02, Mat(0xFFFFFF, glow=True, fn=lambda c: c.put((c.u == c.w // 2) & (c.v >= 1), 0x101018)))
    m.in_part('tentacles', (8, 3.7, 8))
    for x, z, l in ((7.1, 7.1, 2.0), (8.6, 7.1, 2.5), (7.1, 8.6, 2.6), (8.6, 8.6, 1.9), (7.85, 7.85, 2.4)): m.box(x, 3.7 - l, z, x + .35, 3.7, z + .35, Mat(0xD94F98))
    m.body()


@prop('sample_rack', 'Sample Rack', mass=.9, rest=.12, snd='glass', brk=.5, style='two', grip=(11.4, 2, 8), left=(4.6, 2, 8), rooms='laboratory medical', upright=True)
def rack(m):
    w = Mat(0xE9E4D8)
    m.box(3.6, 0, 6.6, 12.4, .7, 9.4, w); m.box(3.6, 2.7, 6.6, 12.4, 3.3, 9.4, w); m.box(3.6, .6, 6.9, 4.3, 2.8, 9.1, w); m.box(11.7, .6, 6.9, 12.4, 2.8, 9.1, w)
    for i, c in enumerate((0xFF5470, 0xFFC928, 0x52F08A, 0x57A7FF, 0xB070FF)): flask(m, c, 0x3A424F, .62, 4.2, 2.6, 5.1 + i * 1.45, .6, 8)


# ------------------------------------------------------------------ command and offices

@prop('keyboard', 'Keyboard', mass=.9, rest=.2, snd='plastic', style='two_flat', grip=(12, .6, 9.5), left=(4, .6, 9.5), rooms='command communications', use='type', dmg=2.5)
def keyboard(m):
    def keys(c):
        if c.face != 'up': return
        k = (c.u % 4 < 3) & (c.v % 4 < 3); c.put(k, 0xE9ECEF); c.put(k & (c.v % 4 == 2), 0xBFC6CF)
        c.put(k & (c.u // 4 == 0), 0x4FD9E6); c.put(k & (c.u // 4 == c.w // 4 - 1) & (c.v < 8), ORANGE); c.put((c.v // 4 == 3) & (c.u > 14) & (c.u < 34) & (c.v % 4 < 3), 0xE9ECEF)
    m.box(1.6, 0, 5.8, 14.4, .8, 10.8, Mat(0x2B313C, edge=.2)); m.box(2, .8, 6.2, 14, 1.25, 10.4, Mat(0x1A1E26, edge=0, fn=keys)); m.box(1.6, .3, 5.6, 14.4, 1.3, 6.1, Mat(0x3A424F)); m.box(6, .5, 5.5, 10, .9, 5.62, cyan)


@prop('mouse', 'Computer Mouse', mass=.15, rest=.3, snd='plastic', style='flat', grip=(8, .6, 9), rooms='command communications', use='click')
def mouse(m):
    w = Mat(0xF0EDE5, edge=.1)
    m.box(6.5, 0, 5.8, 9.5, 1.2, 10.2, w); m.box(6.8, 1.1, 6.4, 9.2, 1.8, 9.9, w); m.box(6.8, .1, 5.4, 9.2, 1, 5.9, w); m.box(7.7, 1.5, 6.2, 8.3, 2.05, 7.6, Mat(0x3A424F)); m.box(6.44, .3, 6.6, 9.56, .55, 9.6, cyan); m.box(7.8, .4, 3.4, 8.2, .7, 5.5, black)


@prop('stapler', 'Stapler', mass=.45, rest=.25, snd='metal_light', style='device', grip=(8, 1.4, 9.6), rooms='command communications', use='stapler', dmg=2)
def stapler(m):
    m.box(7, 0, 4, 9, .55, 12.4, Mat(0x23272F)); m.box(7.3, .55, 4.6, 8.7, 1.1, 5.6, steel); m.box(7.2, .5, 10.6, 8.8, 2.2, 12.2, Mat(0x23272F))
    m.in_part('top', (8, 1.8, 11.6)); m.box(7.1, 1.7, 4.2, 8.9, 2.9, 12.2, Mat(0xD6332E, edge=.22)); m.box(7.3, 2.8, 5, 8.7, 3.3, 11.6, Mat(0xD6332E, edge=.22)); m.box(7.3, 1.3, 4.3, 8.7, 1.75, 11, steel); m.body()


@prop('pen', 'Pen', mass=.03, rest=.3, snd='plastic', shape='cyl:z', style='stab', grip=(8, 8, 12.2), rooms='command communications medical laboratory', use='click', dmg=.5, tip=(0, 0, -1))
def pen(m):
    m.cyl(8, 8, 4.6, .5, 7.6, Mat(0x2C6BE8, edge=0), 'z'); m.cyl(8, 8, 3.6, .32, 1.1, steel, 'z'); m.box(7.9, 7.9, 3.1, 8.1, 8.1, 3.7, black); m.cyl(8, 8, 9, .56, .5, steel, 'z'); m.box(7.8, 8.5, 9.4, 8.2, 8.8, 12.2, steel)
    m.in_part('button', (8, 8, 12)); m.cyl(8, 8, 12, .3, 1, steel, 'z'); m.body()


@prop('chair', 'Office Chair', fp=((.30, -.52, -1.25), (12, 160, 0)), fpgrip=(4, 5, 8), fpleft=(12, 5, 8), mass=8, rest=.12, fric=.35, snd='furniture', style='carry_front', grip=(11.6, 5, 9), left=(4.4, 5, 9), rooms='command communications laboratory', upright=True, dmg=5, cool=26)
def chair(m):
    s = Mat(0x2B4FA8, 'fabric', edge=.16)
    m.box(3.6, 5, 3.6, 12.4, 6.8, 12.4, s); m.box(3.8, 8, 11.6, 12.2, 16.4, 13, s); m.box(4.6, 9, 11.45, 11.4, 15.6, 11.62, Mat(0x3E68CC, 'fabric')); m.box(7.3, 5.6, 12.4, 8.7, 9, 13.2, dark)
    m.cyl(8, 1.6, 8, .7, 3.5, steel); m.box(7.3, 1.1, 3, 8.7, 1.9, 13, dark); m.box(3, 1.1, 7.3, 13, 1.9, 8.7, dark)
    for x, z in ((8, 3.4), (8, 12.6), (3.4, 8), (12.6, 8)): m.box(x - .6, 0, z - .6, x + .6, 1.2, z + .6, rubber)
    for x in (2.8, 12.2): m.box(x, 8.2, 5.4, x + 1, 8.9, 10.8, black); m.box(x + .2, 5.6, 8, x + .8, 8.3, 9, dark)


@prop('papers', 'Stack of Papers', mass=.12, rest=.02, fric=.8, snd='paper', style='flat', grip=(8, .5, 11), rooms='command communications laboratory lounge', use='papers', drag=.14, hard=0)
def papers(m):
    def f(c):
        if c.face != 'up': return
        c.put((c.v % 3 == 1) & (c.v > 5) & (c.v < c.h - 3) & (c.u > 2) & (c.u < c.w - 3 - (c.v * 5 % 8)), 0x93A2B7); c.put((c.v > 1) & (c.v < 4) & (c.u > 2) & (c.u < 12), 0x2C6BE8)
    p = Mat(0xFAF8F2, edge=.05, noise=.01, fn=lambda c: c.mul((c.face not in ('up', 'down')) & (c.v % 2 == 0), .86))
    m.box(5.2, 0, 4.2, 10.8, .5, 11.8, p); m.box(5.0, .5, 4.5, 10.6, .75, 12.1, p); m.box(5.4, .75, 4, 11, .95, 11.6, Mat(0xFAF8F2, edge=.05, noise=.01, fn=f))


@prop('briefcase', 'Briefcase', mass=3, rest=.15, snd='wood', style='carry', grip=(8, 9.2, 8), rooms='command lounge atrium', use='briefcase', dmg=3.5)
def briefcase(m):
    l = Mat(0x7A4526, edge=.2, fn=lambda c: c.put((c.face in ('west', 'east')) & ((c.u == 2) | (c.v == 2) | (c.u == c.w - 3) | (c.v == c.h - 3)) & (c.u > 1) & (c.v > 1) & (c.u < c.w - 2) & (c.v < c.h - 2), 0xC9925A))
    m.box(6.4, 0, 2, 8, 8, 14, l); m.box(7.4, 8, 5.4, 8.6, 9, 6.2, Mat(0xD9A441, 'metal')); m.box(7.4, 8, 9.8, 8.6, 9, 10.6, Mat(0xD9A441, 'metal')); m.box(7.35, 8.8, 5.4, 8.65, 9.7, 10.6, Mat(0x4A2A17))
    m.in_part('lid', (8, 0, 8)); m.box(8.02, 0, 2, 9.6, 8, 14, l)
    for z in (4, 11): m.box(9.55, 6.2, z, 9.75, 7.6, z + 1.2, Mat(0xD9A441, 'metal'))
    m.body()


@prop('desk_phone', 'Desk Phone', fp=((.20, -.40, -.92), (34, 0, 0)), mass=1.2, rest=.15, snd='plastic_heavy', style='two_flat', grip=(11, 1.4, 9), left=(5, 1.4, 9), rooms='command communications lounge medical', use='phone', upright=True, dmg=2.5)
def phone(m):
    b = Mat(0xE84A3C, edge=.18)
    m.box(4.8, 0, 4.4, 11.2, 1.6, 11.6, b); m.box(4.8, 1.5, 4.4, 11.2, 2.8, 8.4, b); m.box(5.2, .4, 11.55, 10.8, 1.2, 11.7, black)
    m.box(6.2, 1.6, 8.5, 9.8, 1.8, 11.4, Mat(0xF3EFE6, edge=0, fn=lambda c: c.put((c.u % 4 > 0) & (c.v % 4 > 0) & (c.face == 'up'), 0x3A424F)))
    m.box(5, 1.6, 9, 5.8, 1.85, 9.8, glow(0xFFC95C))
    m.in_part('handset', (8, 3, 6)); m.box(3.8, 3.4, 5.4, 12.2, 4.5, 7, b); m.box(3.6, 2.5, 5, 5.7, 3.9, 7.4, b); m.box(10.3, 2.5, 5, 12.4, 3.9, 7.4, b); m.box(3.9, 2.35, 5.3, 5.4, 2.52, 7.1, black); m.box(10.6, 2.35, 5.3, 12.1, 2.52, 7.1, black); m.body()


@prop('calculator', 'Calculator', mass=.25, rest=.2, snd='plastic', style='device_flat', grip=(8, .5, 11.4), rooms='command communications laboratory', use='calculator')
def calc(m):
    def f(c):
        if c.face != 'up': return
        c.put((c.v > 1) & (c.v < 9) & (c.u > 1) & (c.u < c.w - 2), 0xB9D6A8); text(c, '0', c.w - 7, 3, 0x26331F)
        k = (c.v > 10) & ((c.v - 11) % 4 < 3) & ((c.u - 1) % 5 < 4) & (c.u > 0) & (c.u < c.w - 2); c.put(k, 0xF0EDE5); c.put(k & (c.u > c.w - 7), ORANGE); c.put(k & (c.v > c.h - 6) & (c.u < 6), 0xE2342F)
    m.box(5.4, 0, 4, 10.6, .9, 12, Mat(0x2F3642, edge=.15, fn=f)); m.box(5.4, .6, 3.9, 10.6, 1.3, 4.6, Mat(0x2F3642))


@prop('rubber_duck', 'Rubber Duck', fp=((.35, -.40, -.74), (8, 128, 0)), fpgrip=(8, .4, 8.4), mass=.12, rest=.5, snd='squeak', style='mug', grip=(8, 1.6, 9), rooms='command laboratory lounge cafeteria', use='duck', hard=.1)
def duck(m):
    y = Mat(0xFFD42A, edge=.1)
    m.box(5.8, 0, 5.6, 10.2, 2.6, 11, y); m.box(6.2, .3, 5, 9.8, 2.2, 11.6, y); m.box(6.8, 2, 10.6, 9.2, 3.6, 12, y); m.box(5.4, .9, 7, 5.9, 2.5, 10, Mat(0xF2B918)); m.box(10.1, .9, 7, 10.6, 2.5, 10, Mat(0xF2B918))
    m.box(6.3, 2.5, 4.4, 9.7, 5.8, 7.8, y); m.box(6.6, 5.7, 4.8, 9.4, 6.2, 7.4, y); m.box(6.8, 3, 3.2, 9.2, 3.9, 4.6, Mat(0xFF7A1F))
    for x in (6.2, 9.32): m.box(x, 4.1, 5, x + .48, 5.1, 5.9, Mat(0x14171C, edge=0, fn=lambda c: c.put((c.u == 0) & (c.v == 0), 0xFFFFFF)))


# ------------------------------------------------------------------ recreation

def ballmat(color, fn, **k): return Mat(color, edge=0, grad=0, fn=fn, **k)


@prop('basketball', 'Basketball', mass=.62, rest=.8, fric=.55, snd='ball', shape='sphere', style='palm', grip=(8, 4, 11.6), left=(4.4, 4, 8), rooms='lounge atrium', use='dribble', hard=.35)
def basketball(m):
    def f(c):
        x, y, z = c.x - 8, c.y - 4, c.z - 8
        ln = (abs(x) < .17) | (abs(y) < .17) | (abs(abs(z) - 2.1 - (x * x + y * y) * .02) < .17); c.put(ln, 0x2B1B14)
    m.ball(8, 4, 8, 3.9, ballmat(0xE8772A, f, noise=.07, kind='rubber'))


@prop('bowling_ball', 'Bowling Ball', mass=6.5, rest=.12, fric=.2, snd='bowling', shape='sphere', style='palm', grip=(8, 3.4, 11), left=(5, 3.4, 8), rooms='lounge', dmg=5, cool=24)
def bowling(m):
    def f(c):
        x, y, z = c.x - 8, c.y - 3.4, c.z - 8
        s = np.sin(x * 1.1 + np.sin(y * 1.3 + z) * 1.6 + z * .5); c.put(s > .55, 0x8D4BFF); c.put(s > .9, 0xD9B8FF)
        for hx, hz in ((-.7, -.5), (.7, -.5), (0, .9)): c.put((c.y > 5) & (abs(x - hx) < .4) & (abs(z - hz) < .4), 0x08080C)
    m.ball(8, 3.4, 8, 3.4, ballmat(0x3A1D86, f))


@prop('bowling_pin', 'Bowling Pin', mass=1.4, rest=.35, fric=.35, snd='wood', style='tool', grip=(8, 3, 8), rooms='lounge', dmg=3, upright=True)
def pin(m):
    w = Mat(0xF6F2E9, edge=0, fn=lambda c: c.put((c.face not in ('up', 'down')) & (((c.y > 6.5) & (c.y < 7)) | ((c.y > 7.4) & (c.y < 7.9))), RED))
    for y, r, h in ((0, 1.2, 1), (.9, 1.6, 1), (1.8, 1.95, 2.6), (4.3, 1.6, 1), (5.2, 1.25, 1), (6.1, .95, 2.2), (8.2, 1.2, .8), (8.9, 1.35, 1.3), (10.1, 1.05, .6)): m.cyl(8, y, 8, r, h, w)


@prop('pool_ball', 'Pool Ball', mass=.35, rest=.6, fric=.2, snd='pool', shape='sphere', style='mug', grip=(8, 1.5, 9), rooms='lounge lounge')
def poolball(m):
    def f(c):
        x, y, z = c.x - 8, c.y - 1.6, c.z - 8
        c.put((abs(z) > 1.2) & (np.hypot(x, y) < .95), 0xFBF8F0); c.put((abs(z) > 1.2) & (abs(x) < .3) & (abs(y) < .55), 0x14171C)
    m.ball(8, 1.6, 8, 1.6, ballmat(0x1C1F26, f), step=.4)


@prop('pool_cue', 'Pool Cue', fp=((.34, -.30, -.42), (7, 13, 0)), fpgrip=(8, 8, 18), fpleft=(8, 8, 8), mass=.6, rest=.4, fric=.4, snd='wood', shape='cyl:z', style='spear', grip=(8, 8, 15), left=(8, 8, 2), rooms='lounge', dmg=2.5, reach=3.4, tip=(0, 0, -1))
def cue(m):
    m.cyl(8, 8, -7.4, .34, 14, Mat(0xE6C188, 'wood', edge=0), 'z'); m.cyl(8, 8, -8, .34, .7, Mat(0x2F8FE0), 'z'); m.cyl(8, 8, 6.4, .5, 8, Mat(0x8E2F28, 'wood', edge=0), 'z'); m.cyl(8, 8, 14.2, .6, 8, Mat(0x1D2028, edge=0, fn=lambda c: c.put((c.face not in ('north', 'south')) & (np.floor(c.z) % 3 == 0), 0xD9A441)), 'z')


@prop('plush_toy', 'Space Bear Plush', fp=((.33, -.44, -.80), (10, 156, 0)), fpgrip=(8, .4, 8), mass=.3, rest=.3, snd='soft', style='mug', grip=(8, 3, 9), rooms='lounge atrium medical', hard=0, use='plush')
def plush(m):
    f, w = Mat(0x57A7FF, 'fabric', edge=.1), Mat(0xF6F2E9, 'fabric', edge=.08)
    m.box(5.8, .8, 6.4, 10.2, 5, 9.8, f); m.box(6.6, 1.4, 6.1, 9.4, 4.4, 6.5, w); m.box(5.2, 4.8, 5.6, 10.8, 9.6, 10, f); m.box(5, 8.8, 7, 6.8, 10.8, 8.6, f); m.box(9.2, 8.8, 7, 11, 10.8, 8.6, f)
    m.box(6.8, 5.3, 4.7, 9.2, 7, 5.7, w); m.box(7.5, 6.3, 4.5, 8.5, 7, 4.8, Mat(0x1B1E25))
    for x in (6, 9): m.box(x, 7.1, 5.42, x + 1, 8.1, 5.62, Mat(0x1B1E25, edge=0, fn=lambda c: c.put((c.u == 0) & (c.v == 0), 0xFFFFFF)))
    m.box(4.4, 2.4, 6.2, 6, 4.4, 8, f); m.box(10, 2.4, 6.2, 11.6, 4.4, 8, f); m.box(5.4, 0, 4.4, 7.4, 1.9, 7.6, f); m.box(8.6, 0, 4.4, 10.6, 1.9, 7.6, f); m.box(5.7, .3, 4.3, 7.1, 1.6, 4.5, w); m.box(8.9, .3, 4.3, 10.3, 1.6, 4.5, w); m.box(6.8, 4.6, 5.9, 9.2, 5.1, 6.5, Mat(ORANGE))


@prop('bulb_horn', 'Bulb Horn', fp=((.36, -.32, -.66), (6, 42, 0)), mass=.6, rest=.3, snd='metal_light', style='device', grip=(8, 5, 11.6), rooms='lounge cargo atrium', use='horn')
def horn(m):
    g = Mat(0xE9B63A, 'metal', edge=0)
    m.cyl(8, 5, 2, 3, .8, g, 'z', 16); m.cyl(8, 5, 1.9, 2.4, .12, Mat(0x4A3512, edge=0), 'z', 16); m.cyl(8, 5, 2.7, 2.3, .9, g, 'z'); m.cyl(8, 5, 3.5, 1.6, 1.2, g, 'z'); m.cyl(8, 5, 4.6, 1, 4.6, g, 'z')
    m.in_part('bulb', (8, 5, 9.2)); m.cyl(8, 5, 9.1, .8, .6, black, 'z'); m.ball(8, 5, 11.6, 2.1, Mat(0x2A2D33, 'rubber', edge=0)); m.body()


@prop('foam_launcher', 'Foam Launcher', mass=1, rest=.3, snd='plastic', style='pistol', grip=(8, 3.6, 11.6), left=(7.2, 3, 11.4), rooms='lounge lounge atrium', use='foam', muzzle=(8, 7, -1.4), hard=.6, sight=(8, 10))
def foam(m):
    b, o = Mat(0x2E8BFF, edge=.18), Mat(0xFF7A1F, edge=.18)
    m.box(6.7, 5.4, 4.6, 9.3, 8.8, 13, b); m.box(7, 8.8, 5.4, 9, 9.5, 12.4, o); m.cyl(8, 7, -1.2, 1.15, 3, o, 'z'); m.box(7.4, 6.4, -1.3, 8.6, 7.6, -1.1, Mat(0x14171C)); m.cyl(8, 7, 1, .9, 3.8, Mat(0xF3EFE6), 'z')
    m.box(7, .8, 10.4, 9, 5.8, 12.8, Mat(0x1F5FC0, 'rubber'), ('x', -22.5, (8, 5.4, 11.6))); m.box(7.6, 3.4, 8, 8.4, 3.9, 10.6, b); m.box(7.6, 3.6, 7.8, 8.4, 5.6, 8.2, b)
    m.in_part('drum', (8, 7, 4)); m.cyl(8, 7, 2.2, 2.6, 2.6, Mat(0xF3EFE6, edge=0), 'z')
    for i in range(6):
        a = math.radians(60 * i); m.cbox(8 + math.sin(a) * 1.75, 7 + math.cos(a) * 1.75, 2.2, .9, .9, .5, Mat(0xFFB31F))
    m.in_part('trigger', (8, 5.6, 9.4)); m.box(7.75, 4, 9.1, 8.25, 5.6, 9.6, o); m.body()


@prop('foam_dart', 'Foam Dart', mass=.02, rest=.2, snd='soft', shape='cyl:z', style='mug', grip=(8, 8, 8), use='', hard=0, spawn=False, tip=(0, 0, -1), drag=.03)
def dart(m): m.cyl(8, 8, 5.4, .55, 4.6, Mat(0xFFB31F, edge=0), 'z'); m.cyl(8, 8, 4.4, .7, 1.1, Mat(0x2E8BFF), 'z')


@prop('air_horn', 'Air Horn', mass=.45, rest=.25, snd='can', style='mug', grip=(8, 2.4, 8), rooms='lounge cargo', use='airhorn')
def airhorn(m):
    m.cyl(8, 0, 8, 1.7, 5, Mat(0xE2342F, 'metal', edge=0, fn=lambda c: (c.put((c.face not in ('up', 'down')) & (c.y > 1.4) & (c.y < 3.4), 0xF7F4EC), c.put((c.face not in ('up', 'down')) & (abs(c.y - 2.4) < .35), 0x2C6BE8)))); m.cyl(8, 5, 8, 1, .7, ivory); m.box(7.2, 5.6, 6.6, 8.8, 6.8, 9.4, ivory)
    m.cyl(8, 6.4, 4.6, .8, 2.4, Mat(0xE2342F, edge=0), 'z'); m.cyl(8, 6.4, 3.4, 1.3, 1.3, Mat(0xE2342F, edge=0), 'z'); m.cyl(8, 6.4, 2.4, 1.9, 1.1, Mat(0xE2342F, edge=0), 'z'); m.cyl(8, 6.4, 2.3, 1.45, .12, Mat(0x4A1210), 'z')


@prop('traffic_cone', 'Traffic Cone', mass=1.5, rest=.35, snd='rubber', style='two', grip=(10.4, 3.6, 8), left=(5.6, 3.6, 8), rooms='cargo engineering waste atrium', upright=True, use='cone', hard=.5)
def cone(m):
    m.box(3.6, 0, 3.6, 12.4, .9, 12.4, Mat(0x2A2D33, 'rubber', edge=.2)); o, w = Mat(0xFF6A14, edge=0), Mat(0xF9F6EE, edge=0)
    for i in range(10): m.cyl(8, .9 + i, 8, 3.1 - i * .25, 1.02, w if i in (3, 4, 7) else o)


@prop('rubber_chicken', 'Rubber Chicken', fp=((.38, -.44, -.80), (-8, 132, 0)), mass=.25, rest=.4, snd='rubber', style='tool', grip=(8, 2.6, 8), rooms='lounge cafeteria', use='chicken', hard=.05, dmg=0)
def chicken(m):
    y, o = Mat(0xF6E08A, 'rubber', edge=.12), Mat(0xFF8A1F)
    m.box(6.3, 4, 6.4, 9.7, 9.4, 9.8, y); m.box(6.7, 3.4, 6.8, 9.3, 4.2, 9.4, y); m.box(7.1, 9.2, 7, 8.9, 13, 8.8, y); m.box(6.7, 12.6, 5.8, 9.3, 15.2, 9, y); m.box(7.4, 13, 4.2, 8.6, 14, 6, o); m.box(7.6, 15, 6, 8.4, 16.2, 8.8, Mat(0xE2342F)); m.box(7.6, 11.6, 5.4, 8.4, 13, 6.2, Mat(0xE2342F))
    for x in (6.62, 9.12): m.box(x, 13.9, 6.4, x + .28, 14.7, 7.1, Mat(0x14171C, edge=0))
    m.box(5.8, 5, 7, 6.4, 8.4, 9.4, Mat(0xEBCB62)); m.box(9.6, 5, 7, 10.2, 8.4, 9.4, Mat(0xEBCB62))
    for x in (6.8, 8.6): m.box(x, .6, 7.6, x + .7, 3.6, 8.4, o); m.box(x - .3, 0, 6.6, x + 1, .7, 8.6, o)


@prop('mop', 'Mop', fp=((.42, -.26, -.56), (62, 0, -28)), fpgrip=(8, 19, 8), fpleft=(8, 12, 8), mass=1.1, rest=.25, snd='wood', style='mop', grip=(8, 13, 8), left=(8, 7, 8), rooms='waste cafeteria life_support', use='mop', dmg=2, reach=3)
def mop(m):
    m.cyl(8, 1, 8, .5, 21, Mat(0x3E8FD8, edge=0)); m.box(5.4, .6, 7, 10.6, 2, 9, Mat(0xE2342F)); m.cyl(8, 20.6, 8, .65, 1.8, black)
    r = np.random.default_rng(5)
    for i in range(9):
        for j in range(3): m.box(4.9 + i * .7, -3.4 + r.random() * .9, 6.6 + j * .95, 5.5 + i * .7, .9, 7.4 + j * .95, Mat(0xE9E3D2, 'fabric', edge=.2) if (i + j) % 2 else Mat(0xCFC8B4, 'fabric', edge=.2))


@prop('wet_floor_sign', 'Wet Floor Sign', mass=1.3, rest=.2, snd='plastic', style='carry', grip=(8, 12, 8), rooms='waste cafeteria atrium life_support', upright=True, dmg=2.5)
def sign(m):
    def f(c):
        if c.face not in ('north', 'south'): return
        c.put((abs(c.lx - 8) < (8.8 - c.ly) * .5) & (c.ly > 4.6) & (c.ly < 8.8), BLACK); c.put((abs(c.lx - 8) < .26) & (c.ly > 5.9) & (c.ly < 7.8), 0xFFD21F); c.put((abs(c.lx - 8) < .26) & (abs(c.ly - 5.2) < .26), 0xFFD21F)
        c.put((abs(c.lx - 8) < 2) & (abs(c.ly - 3.4) < .25), BLACK); c.put((abs(c.lx - 8) < 1.4) & (abs(c.ly - 2.5) < .25), BLACK)
    y = Mat(0xFFD21F, edge=.16, fn=f)
    for s, z in ((-1, 7.1), (1, 8.9)):
        t = ('x', 22.5 * -s, (8, 11.6, 8)); m.box(4.8, .9, z - .4, 11.2, 11.4, z + .4, y, t)
        for x in (4.8, 10): m.box(x, 0, z - .4, x + 1.2, .9, z + .4, y.but(fn=None), t)      # feet: solid pieces, a painted gap would show the inside
    m.box(6.6, 10.7, 7, 9.4, 12.4, 9, y.but(fn=None))


@prop('cushion', 'Lounge Cushion', fp=((.26, -.42, -1.0), (-10, 0, 0)), mass=.5, rest=.15, snd='soft', style='two', grip=(11.4, 4, 8), left=(4.6, 4, 8), rooms='lounge atrium', hard=0, use='plush')
def cushion(m):
    c = Mat(0x138C8C, 'fabric', edge=.14)
    m.box(4, .6, 6.6, 12, 7.4, 9.4, c); m.box(3.4, 0, 7.2, 12.6, 8, 8.8, c); m.box(7.6, 3.6, 6.45, 8.4, 4.4, 9.55, Mat(0xFFC95C))


@prop('magazine', 'Orbit Magazine', mass=.2, rest=.05, snd='paper', style='flat', grip=(8, .3, 11), rooms='lounge atrium medical', drag=.05, hard=0)
def magazine(m):
    def f(c):
        if c.face != 'up': return
        r = np.hypot(c.x - 8.6, c.z - 8.6); c.put(r < 1.7, 0xFFB04A); c.put((r < 1.7) & (np.floor(c.z * 3) % 2 == 0), 0xE07A2A); c.put(abs((c.z - 8.6) + (c.x - 8.6) * .4) < .2, 0xFFE9B8); c.put((c.v > 1) & (c.v < 6) & (c.u > 1) & (c.u < c.w - 2), 0x5FE8F0); c.put(c.rng.random((c.h, c.w)) < .02, 0xFFFFFF)
    m.box(5.4, 0, 4.6, 10.6, .5, 11.4, Mat(0x1D1B4A, edge=.06, noise=.02, fn=f))


# ------------------------------------------------------------------ department set dressing

@prop('plant_tray', 'Seedling Tray', mass=1.2, rest=.1, snd='plastic', brk=0, style='two', grip=(11.6, 1, 8), left=(4.4, 1, 8), rooms='hydroponics hydroponics life_support', upright=True)
def tray(m):
    m.box(3.4, 0, 4.6, 12.6, 1.8, 11.4, Mat(0xEDE8DC)); m.box(3.8, 1.5, 5, 12.2, 1.95, 11, Mat(0x4A2F1C, noise=.12)); m.box(3.3, .5, 4.5, 12.7, .9, 11.5, glow(0x35E878)); r = np.random.default_rng(3)
    for i in range(5):
        for j in range(3):
            x, z, h = 4.7 + i * 1.65, 6 + j * 2, 1 + r.random() * 1.5; m.box(x - .15, 1.9, z - .15, x + .15, 1.9 + h, z + .15, Mat(0x4FA63B)); g = Mat((0x57D04A, 0x3FB53A, 0x8BE05A)[(i + j) % 3], noise=.08)
            m.box(x - .7, 1.7 + h, z - .4, x + .7, 2.2 + h, z + .4, g); m.box(x - .35, 2.1 + h, z - .65, x + .35, 2.6 + h, z + .65, g)


@prop('watering_can', 'Watering Can', mass=1.1, rest=.2, snd='can', style='jug', grip=(8, 6, 12.4), rooms='hydroponics hydroponics', dmg=2)
def can(m):
    g = Mat(0x2FBF6B, 'metal', edge=.05)
    m.cyl(8, 0, 9, 2.8, 5, g); m.cyl(8, 4.9, 9, 2.3, .5, Mat(0x1F8A4B, 'metal')); m.box(7.5, 4, 11.2, 8.5, 4.8, 13.6, g); m.box(7.5, 1, 11.2, 8.5, 1.8, 13.6, g); m.box(7.5, 1, 12.8, 8.5, 4.8, 13.7, g)
    m.box(7.4, 1.4, 1.8, 8.6, 2.6, 7, g, ('x', 22.5, (8, 1.8, 7))); m.cyl(8, 4.4, 1.2, 1.35, .9, Mat(0xE8C04A, 'metal', edge=0), 'z')


@prop('trowel', 'Garden Trowel', mass=.35, rest=.3, snd='metal_light', style='stab', grip=(8, 8.3, 14.4), rooms='hydroponics hydroponics', dmg=2, tip=(0, 0, -1))
def trowel(m):
    m.box(6.6, 7.7, 4, 9.4, 8.1, 8.6, steel); m.box(7, 7.7, 2.8, 9, 8.1, 4.1, steel); m.box(7.5, 7.7, 2, 8.5, 8.1, 2.9, steel); m.box(6.4, 7.9, 4.6, 6.8, 8.6, 8.4, steel); m.box(9.2, 7.9, 4.6, 9.6, 8.6, 8.4, steel)
    m.box(7.6, 7.9, 8.5, 8.4, 8.7, 10.4, dark); m.cyl(8, 8.3, 10.3, .85, 4.8, Mat(0x35B56A, edge=0), 'z')


@prop('filter_cartridge', 'Filter Cartridge', mass=.9, rest=.2, snd='plastic', shape='cyl:y', style='mug', grip=(8, 3.4, 8), rooms='life_support life_support waste hydroponics', dmg=2)
def filt(m):
    m.cyl(8, 0, 8, 2.3, 1, Mat(0x00A89D)); m.cyl(8, .9, 8, 1.95, 4.6, Mat(0xF3F0E6, edge=0, fn=lambda c: c.mul((c.face not in ('up', 'down')) & (c.u % 2 == 0), .78))); m.cyl(8, 5.4, 8, 2.3, 1, Mat(0x00A89D)); m.cyl(8, 6.3, 8, 1, .7, black)


@prop('coolant_cell', 'Coolant Cell', mass=3.4, rest=.15, snd='metal_heavy', shape='cyl:y', style='jug', grip=(8, 8.4, 8), rooms='reactor reactor life_support', dmg=3)
def coolant(m):
    m.cyl(8, 0, 8, 2.1, 1.2, Mat(RED, 'metal')); m.cyl(8, 1.1, 8, 1.35, 5, Mat(0x4BB8FF, glow=True, fn=lambda c: c.put((c.face not in ('up', 'down')) & (c.rng.random((c.h, c.w)) < .1), 0xD9F4FF))); m.shell(8, 1.1, 8, 1.8, 5, glass(0x9ADFFF, 70)); m.cyl(8, 6, 8, 2.1, 1.1, Mat(RED, 'metal')); m.box(6.4, 7, 7.5, 7, 9, 8.5, dark); m.box(9, 7, 7.5, 9.6, 9, 8.5, dark); m.box(6.4, 8.3, 7.5, 9.6, 9.1, 8.5, dark)


@prop('parcel', 'Cargo Parcel', fp=((.26, -.52, -1.2), (20, 0, 0)), mass=2.4, rest=.08, snd='box', style='two', grip=(12, 2.4, 8), left=(4, 2.4, 8), rooms='cargo cargo cargo communications', dmg=2.5, hard=.6)
def parcel(m):
    def f(c):
        if c.face in ('up', 'down', 'north', 'south'): c.put(abs(c.x - 8) < .8, 0xE8C98F)
        if c.face == 'east': c.put((c.z > 5) & (c.z < 9) & (c.y > 3) & (c.y < 5.6), 0xF7F4EC); c.put((c.z > 5.4) & (c.z < 8.6) & (c.y > 3.4) & (c.y < 4.4) & (c.u % 3 < 2), BLACK)
        if c.face == 'west': c.put((abs(c.z - 7) < .3) & (c.y > 2) & (c.y < 5), RED); c.put((abs(c.z - 7) < (5.6 - c.y)) & (c.y > 4.2) & (c.y < 5.6), RED)
    m.box(4, 0, 4, 12, 6.6, 12, Mat(0xC08B52, edge=.14, fn=f))


@prop('data_cartridge', 'Data Cartridge', fp=((.35, -.40, -.74), (6, 158, 0)), fpgrip=(8, .4, 8), mass=.3, rest=.25, snd='plastic', style='mug', grip=(8, 1.8, 8), rooms='communications communications command', brk=0)
def cartridge(m):
    m.box(5.4, 0, 7, 10.6, 5.6, 9, Mat(0x2B313C, edge=.2)); m.box(5.9, 1.6, 6.9, 10.1, 5, 7.0, Mat(0x176BFF, fn=lambda c: c.put((c.v % 4 == 1) & (c.u > 1) & (c.u < 11), 0xCFE2FF))); m.box(5.9, 1.6, 9, 10.1, 5, 9.1, Mat(0x176BFF)); m.box(6, -.4, 7.4, 10, .1, 8.6, Mat(0xE9B63A, 'metal')); m.box(9.6, 5.0, 7.3, 10.2, 5.75, 8.7, glow(0x57A7FF))


@prop('antenna', 'Spare Antenna', mass=.8, rest=.3, snd='metal_light', style='tool', grip=(8, 2, 8), rooms='communications communications', dmg=2.5)
def antenna(m):
    m.cyl(8, 0, 8, 1.1, 4, black); m.cyl(8, 3.8, 8, .4, 11, steel)
    for y, w in ((6.6, 3.6), (8.8, 3), (11, 2.4), (13.2, 1.8)): m.box(8 - w, y, 7.8, 8 + w, y + .45, 8.2, steel)
    m.box(7.5, 14.6, 7.5, 8.5, 15.6, 8.5, glow(0xFF4B62))


@prop('trash_bag', 'Trash Bag', mass=2.2, rest=.02, fric=.8, snd='soft', style='carry', grip=(8, 9, 8), rooms='waste waste cafeteria', hard=.15, dmg=1)
def bag(m):
    k = Mat(0x2A2F3A, edge=.2, noise=.06, fn=lambda c: c.mul((c.u * 3 + c.v * 5) % 17 < 2, 1.5))
    m.box(4.6, 0, 4.6, 11.4, 5.6, 11.4, k); m.box(4, .8, 5.4, 12, 4.4, 10.6, k); m.box(5.4, .8, 4, 10.6, 4.4, 12, k); m.box(5.8, 5.4, 5.8, 10.2, 7.2, 10.2, k); m.box(7.2, 7, 7.2, 8.8, 8.2, 8.8, k); m.box(7, 7.7, 7, 9, 8.2, 9, Mat(0xFFD21F)); m.box(6.6, 8.2, 6.8, 9.4, 9.8, 9.2, k)


@prop('crushed_can', 'Crushed Can', mass=.05, rest=.35, snd='can', shape='cyl:y', style='mug', grip=(8, 1, 8), rooms='waste waste cafeteria', hard=.6)
def crushed(m):
    c = Mat(0x23B8D8, 'metal', edge=0, fn=lambda c: c.put((c.rng.random((c.h, c.w)) < .12), 0xE9F7FB))
    m.cyl(8, 0, 8, 1.5, .45, steel); m.cyl(8.25, .4, 7.8, 1.2, .8, c); m.cyl(7.6, 1.1, 8.3, 1.45, .55, c); m.cyl(8.2, 1.6, 7.9, 1.15, .6, c)
    m.cyl(7.8, 2.15, 8.1, 1.45, .4, steel); m.box(7.4, 2.55, 7.4, 8.2, 2.65, 8.5, Mat(0x15181D))
