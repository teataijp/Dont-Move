#!/usr/bin/env python3
"""Generates every portable item: textures, element models, display transforms, the prop table, names and the sound list.

  python3 tools/assets/item.py                 writes src/main/resources, src/main/lang/item.json, tools/assets/sounds/item.txt
  python3 tools/assets/item.py --sheet DIR     also renders contact sheets (icons, first person, third person hand) to DIR
"""
import os, shutil, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from item_models_b import *

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
RES = os.path.join(ROOT, 'src/main/resources')
ASSETS = os.path.join(RES, 'assets/dontmove')

# style: third-person arm raise in degrees, extra model rotation in the hand, first-person grip position (blocks) and rotation, both hands
STYLES = {
    'rifle': (88, (0, 0, 0), (.27, -.30, -.52), (1, 4, 0)), 'pistol': (88, (0, 0, 0), (.27, -.31, -.72), (1, 5, 0)),
    'stab': (55, (-8, 0, 0), (.36, -.33, -.66), (14, 14, 0)), 'tool': (48, (-22, 0, 0), (.40, -.42, -.72), (-28, 10, 6)),
    'mug': (55, (0, 0, 0), (.36, -.36, -.68), (4, -14, 0)), 'flat': (55, (0, 0, 0), (.30, -.36, -.62), (34, 6, 0)),
    'device': (68, (0, 0, 0), (.30, -.33, -.58), (-4, 8, 0)), 'device_flat': (62, (30, 0, 0), (.26, -.33, -.56), (48, 6, 0)),
    'two': (50, (0, 0, 0), (.24, -.44, -.72), (8, 0, 0)), 'two_flat': (52, (0, 0, 0), (.25, -.40, -.66), (36, 0, 0)),
    'carry': (10, (0, 0, 0), (.47, -.33, -.86), (0, 14, 0)), 'carry2': (24, (0, 0, 0), (.36, -.14, -.86), (0, 10, 0)),
    'carry_front': (58, (0, 0, 0), (.24, -.52, -1.0), (6, 0, 0)), 'palm': (66, (0, 0, 0), (.32, -.36, -.56), (6, 8, 0)),
    'jug': (22, (0, 0, 0), (.42, -.26, -.80), (0, 14, 0)), 'spear': (42, (0, 0, 0), (.33, -.34, -.34), (4, 7, 0)),
    'mop': (52, (42, 0, 0), (.30, -.16, -.62), (46, 8, 0)),
}
SHAFT = {'rifle', 'pistol', 'stab', 'tool', 'spear', 'mop'}  # the fist closes around these; other items rest in front of the hand
def hand(style): return (.05 if style in SHAFT else .04 if style.startswith('carry') or style == 'jug' else -.045), ((.75, -.22, .6) if style in ('carry', 'carry2', 'jug') else (.32, -.86, .40) if style == 'stab' else (.30, -.55, .75))
def hold(d):
    """First-person grip, left grip, position and rotation. The display transforms keep the third-person grip."""
    st = STYLES[d['style']]; pos, rot = d.get('fp', (st[2], st[3]))
    return d.get('fpgrip', d['grip']), d.get('fpleft', d.get('left')), pos, rot


def aim(d):
    """Grip position when aiming: sights a little under the crosshair, far enough away that the target stays in view."""
    g, s = d['grip'], d['sight']; z = -.80 if d['style'] == 'rifle' else -.98
    return (-(s[0] - g[0]) / 16, -(s[1] - g[1]) / 16 - .034, z)


FACING_PLAYER = {'health_scanner', 'pressure_monitor', 'keyboard', 'desk_phone', 'calculator', 'clipboard', 'papers', 'magazine', 'cushion', 'gloves', 'microscope_slide', 'mouse'}
SOFT = {'soft': .1, 'food': .15, 'rubber': .4, 'paper': .05, 'plastic': .8, 'squeak': .1}
FRIC = {'rubber': .75, 'soft': .8, 'food': .6, 'glass': .35, 'plastic': .4, 'pool': .25}


def r4(v): return [round(float(x), 4) for x in v]


def gui_rotation(d):
    if d['id'] == 'pool_cue': return (12, 128, 0)
    if d['style'] in ('rifle', 'pistol'): return (12, 118, 0)
    return (24, -32, 0) if d['id'] in FACING_PLAYER else (22, 145, 0)


def display(m, d):
    lo, hi = m.bounds(); c = (lo + hi) / 2
    pts = np.array([[x, y, z] for x in (lo[0], hi[0]) for y in (lo[1], hi[1]) for z in (lo[2], hi[2])])
    def fit(rot, size):
        R = euler(*rot); pr = (pts - 8) @ R.T
        s = min(4, size / max(np.ptp(pr[:, 0]), np.ptp(pr[:, 1])))
        t = -(R @ (c - 8)) * s; t[2] = 0
        return {'rotation': r4(rot), 'translation': r4(t), 'scale': [round(s, 4)] * 3}
    a, extra, fp, frot = STYLES[d['style']]
    rot = (90 - a + extra[0], extra[1], extra[2]); R = euler(*rot); g = np.array(d['grip'], float)
    tp = np.array([0, -2, 1.7 if d['style'] in SHAFT or d['style'].startswith('carry') or d['style'] == 'jug' else -1.3]) - R @ (g - 8)
    R1 = euler(*frot); f = np.array(fp) * 16 - np.array([.56, -.52, -.72]) * 16 - R1 @ (g - 8)
    third = {'rotation': r4(rot), 'translation': r4(tp), 'scale': [1, 1, 1]}
    first = {'rotation': r4(frot), 'translation': r4(np.clip(f, -80, 80)), 'scale': [1, 1, 1]}
    return {'gui': fit(gui_rotation(d), 14.6), 'fixed': fit((0, 180, 0), 14), 'ground': fit((0, 0, 0), 8),
            'thirdperson_righthand': third, 'thirdperson_lefthand': third, 'firstperson_righthand': first, 'firstperson_lefthand': first}


def table(m, d):
    lo, hi = m.bounds(); mass, snd = d['mass'], d['snd']
    hard = d.get('hard', SOFT.get(snd, 1))
    a = STYLES[d['style']][0]; fgrip, fleft, fp, frot = hold(d)
    t = dict(id=d['id'], mass=mass, restitution=d.get('rest', .2), friction=d.get('fric', FRIC.get(snd, .5)), shape=d.get('shape', 'box'),
             half=r4((hi - lo) / 2), center=r4((hi + lo) / 2), grip=r4(fgrip), style=d['style'], arm=a, fpPos=r4(fp), fpRot=r4(frot), handIn=hand(d['style'])[0], armDir=r4(hand(d['style'])[1]),
             throwSpeed=round(1.4 - .27 * math.log(1 + mass), 3), hard=hard, breakSpeed=d.get('brk', 0), sound=snd, use=d.get('use', ''), feed=d.get('feed', 0),
             melee=d.get('dmg', 0 if hard < .06 else round((.5 + 1.2 * mass ** .6) * min(1, hard * 1.2), 2)), cooldown=d.get('cool', int(min(26, 11 + mass * 2))),
             reach=d.get('reach', 2.6), windup=5 if mass > 3 else 4 if mass > 1.2 else 3, drag=d.get('drag', .005), upright=d.get('upright', False),
             embed=d.get('embed', False), spawn=d.get('spawn', d['use'] not in ('gun', 'knife', 'crowbar') if 'use' in d else True),
             rooms=sorted(set(r.upper() for r in d.get('rooms', '').split())), weight={r.upper(): d.get('rooms', '').split().count(r) for r in d.get('rooms', '').split()},
             parts={k: r4(v) for k, v in m.parts.items()})
    if fleft: t['left'] = r4(fleft)
    if d.get('use') == 'gun': t['aimPos'] = r4(aim(d))
    for k in ('tip', 'sight', 'muzzle'):
        if k in d: t[k] = r4(d[k])
    if d['id'] == 'knife': t.update(melee=7, cooldown=13, reach=2.3, windup=3)
    if d['id'] == 'crowbar': t.update(melee=5, cooldown=19, reach=3, windup=5)
    return t


def write(path, obj, **k):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf8') as f:
        json.dump(obj, f, ensure_ascii=False, separators=k.get('sep', (',', ':')), indent=k.get('indent')); f.write('\n')


def model_json(m, part, disp=None):
    o = {'gui_light': 'side', 'textures': {'t': f'dontmove:item/prop/{m.id}', 'particle': f'dontmove:item/prop/{m.id}'}, 'elements': m.elements(part)}
    if disp: o['display'] = disp
    return o


def effects():
    """Small effect textures: muzzle flash, soft light pool, bullet mark, dent, sauce, smoke, spark, arc."""
    out = os.path.join(ASSETS, 'textures/effect/item'); shutil.rmtree(out, ignore_errors=True); os.makedirs(out)
    n = 64; v, u = np.mgrid[0:n, 0:n]; x, y = (u + .5) / n * 2 - 1, (v + .5) / n * 2 - 1; r, a = np.hypot(x, y), np.arctan2(y, x); rng = np.random.default_rng(11)
    def save(name, rgb_, al): Image.fromarray(np.dstack([np.clip(rgb_, 0, 255), np.clip(al, 0, 1) * 255]).astype(np.uint8), 'RGBA').save(os.path.join(out, name + '.png'))
    def add(name, rgb_, al): save(name, rgb_ * np.clip(al, 0, 1)[..., None], np.ones((n, n)))  # for additive blending
    def flat(c): return np.ones((n, n, 3)) * rgb(c)
    ray = .55 + .45 * np.cos(a * 7 + .6) ** 2; f = np.clip(1.15 - r / (.35 + .6 * ray), 0, 1)
    q = np.floor(f * 6) / 6; add('flash', flat(0xFFB347) + (q[..., None] > .4) * np.array([0, 50, 120]), q ** .8)
    add('glow', flat(0xFFFFFF), np.clip(1 - r, 0, 1) ** 2)
    noise = rng.random((n, n)); p4 = lambda z: np.repeat(np.repeat(z[::4, ::4], 4, 0), 4, 1)
    r4_ = p4(r + (noise - .5) * .25)
    save('bullet', flat(0x14161B) + (r4_ > .3)[..., None] * 38, np.where(r4_ < .34, .95, np.where(r4_ < .62, .45, 0)))
    save('scorch', flat(0x101218), np.clip(.75 - r4_, 0, .6)); save('dent', flat(0x2A2E36) + ((y - x) > .1)[..., None] * 70, np.where((abs(x + y) < .16) & (r < .8), .75, 0) * (noise > .1))
    sp = p4(r + .22 * np.sin(a * 5 + 1) + (noise - .5) * .2); save('sauce', flat(0xFFC21A) + (sp < .35)[..., None] * 30, np.where(sp < .62, .95, 0))
    save('foam', flat(0xF4FBFF), np.where(p4(r + (noise - .5) * .3) < .7, .8, 0)); add('spark', flat(0xFFE9A8), np.where((abs(x) + abs(y)) < .6, 1, 0))
    add('beam', flat(0xFFFFFF), np.clip(1 - abs(x), 0, 1) ** 1.5); save('white', flat(0xFFFFFF), np.ones((n, n)))
    cl = np.clip(1 - r - .25 * noise, 0, 1); save('smoke', flat(0xF0F6FA) * (.9 + .1 * noise[..., None]), np.floor(cl * 5) / 5 * .8)
    pg = (abs(x) < .72) & (abs(y) < .92); ln = pg & (v % 8 == 4) & (abs(x) < .5); save('page', np.where(ln[..., None], rgb(0x93A2B7), rgb(0xFAF8F2)), pg * 1.0)


SOUND_DOC = {
    'metal_heavy': 'heavy steel tool striking a hard floor, short ring', 'metal_light': 'small steel object clinking', 'pan': 'cast frying pan clang with a long ring', 'cutlery': 'fork or spoon tinkling on tile',
    'ceramic': 'mug set down hard, dull ceramic knock', 'glass': 'small glass vessel tapping without breaking', 'plastic': 'light plastic casing knock', 'plastic_heavy': 'filled plastic jug or phone thud',
    'wood': 'solid wood knock', 'can': 'thin aluminium can clatter', 'tank': 'heavy pressurised metal tank booming thud', 'toolbox': 'steel toolbox crash with loose tools rattling', 'rubber': 'rubber object slapping the floor',
    'soft': 'soft fabric thump, very quiet', 'food': 'soft food splat, quiet', 'paper': 'paper bundle flap', 'pills': 'pill bottle rattle and tap', 'ball': 'basketball bounce, hollow with a tight ring',
    'bowling': 'bowling ball heavy thud and short roll', 'pool': 'billiard ball sharp click', 'furniture': 'office chair crash with castors rattling', 'box': 'cardboard parcel thump', 'squeak': 'rubber duck landing with a half squeak'}
SOUNDS = """item.pickup | hand grabbing an object, cloth and light tap | 0.2 | 4
item.drop | small release of grip | 0.15 | 3
item.throw | arm whoosh with cloth, medium | 0.35 | 4
item.throw_heavy | strained slow heavy whoosh | 0.5 | 3
item.swing_light | small fast swish | 0.25 | 4
item.swing_heavy | deep heavy swish | 0.4 | 4
item.hit_body | blunt thud on a padded suit, no gore | 0.3 | 5
item.hit_body_heavy | very heavy blunt body impact, no gore | 0.45 | 4
item.hit_creature | impact on leathery chitin | 0.4 | 4
item.shatter_ceramic | mug or plate shattering, shards scattering | 0.7 | 4
item.shatter_glass | small glass vessel shattering | 0.7 | 4
weapon.shotgun_fire | pump shotgun blast, huge low punch, original | 1.6 | 3
weapon.shotgun_pump | pump back and forward, two crisp mechanical clacks | 0.55 | 3
weapon.pistol_fire | very loud large calibre pistol crack | 1.2 | 3
weapon.taser_fire | compressed nitrogen pop then electric crackle | 0.8 | 3
weapon.taser_arc | electrical arcing buzz | 1.0 | 3
weapon.empty_click | dry hammer click of an empty gun | 0.12 | 3
weapon.aim | light sling and grip rustle raising sights | 0.2 | 2
weapon.shell | brass shell bouncing on tile | 0.5 | 4
weapon.ricochet | bullet ricochet zing | 0.5 | 4
weapon.impact_metal | bullet striking metal panel | 0.3 | 4
weapon.impact_soft | bullet striking soft material | 0.25 | 3
weapon.knife_swing | sharp thin blade swish | 0.22 | 4
weapon.knife_hit | knife hit through fabric, no gore | 0.3 | 3
weapon.knife_embed | thrown knife sticking into wood with a short twang | 0.5 | 3
weapon.knife_pull | knife pulled out of wood | 0.3 | 2
weapon.crowbar_hit | crowbar blunt hit on a body, no gore | 0.4 | 3
weapon.crowbar_clang | crowbar ringing off metal | 0.8 | 4
prop.eat | two bites of soft food | 0.5 | 4
prop.swallow | finishing food, small satisfied breath | 0.4 | 2
prop.drink | drinking from a can | 0.7 | 2
prop.soda_shake | liquid sloshing in a can | 0.25 | 4
prop.soda_open | can tab crack and fizz | 0.6 | 2
prop.soda_spray | pressurised soda jet hissing | 1.5 | 2
prop.squirt | squeeze bottle squelch | 0.35 | 4
prop.peel | banana being peeled | 0.4 | 2
prop.slip | comic slip on a banana peel, rubbery slide | 0.5 | 2
prop.extinguisher | extinguisher jet loop segment, breathy hiss | 0.5 | 3
prop.extinguisher_empty | extinguisher sputtering out | 0.4 | 2
prop.battery_zap | short electric zap | 0.3 | 3
prop.scan | health scanner sweep, two soft rising beeps | 0.5 | 1
prop.monitor_beep | single clean medical beep | 0.15 | 2
prop.pills | pill bottle shaken once | 0.3 | 4
prop.glove_slap | rubber glove slap | 0.25 | 3
prop.jar_tap | fingernail tapping on a glass jar | 0.25 | 3
prop.jar_creature | tiny startled squelchy chirp behind glass | 0.4 | 3
prop.stapler | stapler clack | 0.2 | 3
prop.click | pen or mouse click | 0.08 | 4
prop.typing | two or three keyboard keys | 0.25 | 5
prop.papers | sheets fluttering through the air | 0.8 | 3
prop.briefcase | briefcase latches snapping | 0.35 | 2
prop.phone_dial | desk phone key tones, three short beeps | 0.5 | 2
prop.phone_ring | old desk phone bell ring, one burst | 1.0 | 1
prop.phone_pick | handset lifted off the cradle | 0.2 | 2
prop.calc_key | calculator key press | 0.07 | 3
prop.duck | rubber duck squeak | 0.3 | 4
prop.dribble | basketball single dribble | 0.35 | 3
prop.bulb_horn | clown bulb horn honk | 0.45 | 3
prop.air_horn | piercing air horn blast | 1.1 | 2
prop.chicken | rubber chicken scream | 0.8 | 4
prop.foam_fire | toy foam dart launcher spring pop | 0.25 | 3
prop.foam_load | foam dart pushed into a drum | 0.2 | 2
prop.cone_toot | hooting through a traffic cone like a megaphone, no words | 0.5 | 2
prop.mop | wet mop swipe | 0.45 | 3
prop.plush | plush toy squeeze | 0.3 | 2
prop.syringe | empty syringe plunger puff of air | 0.25 | 2
"""
LANG = {'dontmove.item.take': 'Take %s', 'dontmove.item.pull': 'Pull out %s', 'dontmove.item.load': 'Load dart', 
        'dontmove.item.scan.title': 'Subject', 'dontmove.item.scan.self': 'You', 'dontmove.item.calculator': 'Calculator', 'entity.dontmove.prop': 'Loose object', 'itemGroup.dontmove.items': "Don't Move: Items"}


def build():
    models = []
    for d in DEFS:
        m = Model(d['id']); d['fn'](m); m.bake(); models.append((m, d))
    return models


def sheets(models, out):
    from PIL import ImageDraw
    os.makedirs(out, exist_ok=True); px, cols = 200, 9
    im = Image.new('RGB', (cols * px, -(-len(models) // cols) * px))
    for i, (m, d) in enumerate(models):
        t = thumb(m, euler(*gui_rotation(d)), px); ImageDraw.Draw(t).text((4, 4), d['id'], fill=(255, 255, 255)); im.paste(t, (i % cols * px, i // cols * px))
    im.save(os.path.join(out, 'icons.png'))
    sk = Model('skin'); sk.box(-2, 0, -2, 2, 12, 2, Mat(0xE8E4DC, fn=lambda c: c.put(c.y < 3.4, 0xD9A07C)))  # hand end at y=0, shoulder at y=12
    sk.bake(); W, H, cols = 320, 180, 6; ss = 1; focal = H / 2 / math.tan(math.radians(35))
    shots = [(m, d, False) for m, d in models] + [(m, d, True) for m, d in models if d.get('use') == 'gun']
    im = Image.new('RGB', (cols * W, -(-len(shots) // cols) * H))
    for i, (m, d, ads) in enumerate(shots):
        can = np.zeros((H, W, 3)); can[:] = (58, 66, 84); can[H // 2:] = (76, 82, 98); can[H // 2 - 12:H // 2 + 14, W // 2 - 4:W // 2 + 4] = (190, 90, 90); z = np.full((H, W), -1e9)
        g, left, pos, rot = hold(d)
        if ads: pos, rot = aim(d), (0, 0, 0)
        R = euler(*rot); g = np.array(g, float); pos = np.array(pos)
        def put(mod, R, t): render(can, z, quads_of(mod), np.hstack([R / 16, t[:, None]]), W / 2, H / 2, 1, focal)
        put(m, R, pos - R @ g / 16)
        def arm(hand, D, inn, far):
            D = np.array(D, float) / np.linalg.norm(D); u = np.array([0, 1, 0.]); ax = np.cross(u, D); s = np.linalg.norm(ax); c = u @ D; ax /= s
            K = np.array([[0, -ax[2], ax[1]], [ax[2], 0, -ax[0]], [-ax[1], ax[0], 0]]); Q = np.eye(3) + s * K + (1 - c) * K @ K
            put(sk, Q @ np.diag([.68, .68 * far, .68]), hand - D * inn)
        inn, D = hand(d['style']); arm(pos, D, inn, max(1, min(2, -pos[2] / .75)))
        if left:
            l = pos + R @ (np.array(left, float) - g) / 16; arm(l, (-.42, -.55, .62), inn, max(1, min(2, -l[2] / .75)))
        t = Image.fromarray(can.astype(np.uint8)); ImageDraw.Draw(t).text((4, 4), f"{d['id']} [{d['style']}]" + (' aim' if ads else ''), fill=(255, 255, 255)); im.paste(t, (i % cols * W, i // cols * H))
    im.save(os.path.join(out, 'firstperson.png'))
    # third person: right arm raised by the style angle, item placed by its display transform exactly as ItemInHandLayer does
    px, cols = 170, 11; im = Image.new('RGB', (cols * px, -(-len(models) // cols) * px)); view = euler(12, 0, 0) @ euler(0, -52, 0)
    man = Model('man'); suit = Mat(0xE8E4DC); man.box(-4, 0, -2, 4, 12, 2, Mat(0x5B7BD5)); man.box(-4, 12, -4, 4, 20, 4, Mat(0xD9A07C)); man.box(-4, -12, -2, 4, 0, 2, Mat(0x39465F)); man.bake()
    for i, (m, d) in enumerate(models):
        can = np.zeros((px, px, 3)); can[:] = (46, 52, 68); z = np.full((px, px), -1e9); a = math.radians(STYLES[d['style']][0]); sc = px / 46; o = np.array([0, 2, 6.])
        def put(mod, R, t): render(can, z, quads_of(mod), np.hstack([view @ R, (view @ (t - o))[:, None]]), px / 2, px / 2, sc)
        put(man, np.eye(3), np.zeros(3))
        F = np.array([[1, 0, 0], [0, math.sin(a), math.cos(a)], [0, -math.cos(a), math.sin(a)]])  # columns: right, front, up-arm
        shoulder = np.array([6, 10, 0.]); tip = shoulder - F[:, 2] * 10
        put(sk, np.stack([F[:, 0], F[:, 2], -F[:, 1]], 1), tip)
        disp = display(m, d)['thirdperson_righthand']; R = euler(*disp['rotation']); T = np.array(disp['translation']) + np.array([0, 2, 0])
        put(m, F @ R, tip + F @ (T - R @ np.array([8, 8, 8.])))
        t = Image.fromarray(can.astype(np.uint8)); ImageDraw.Draw(t).text((3, 3), d['id'], fill=(255, 255, 255)); im.paste(t, (i % cols * px, i // cols * px))
    im.save(os.path.join(out, 'thirdperson.png'))


def main():
    models = build()
    tex, mod = os.path.join(ASSETS, 'textures/item/prop'), os.path.join(ASSETS, 'models/item')
    os.makedirs(tex, exist_ok=True); os.makedirs(os.path.join(mod, 'part'), exist_ok=True)
    for m, _ in models:  # these folders are shared with other generators: clear only this one's files
        old = [os.path.join(tex, m.id + '.png'), os.path.join(mod, m.id + '.json')] + [os.path.join(mod, 'part', f'{m.id}_{q}.json') for q in ['body', *m.parts]]
        for f in old:
            if os.path.exists(f): os.remove(f)
    defs = []
    for m, d in models:
        Image.fromarray(m.atlas, 'RGBA').save(os.path.join(tex, m.id + '.png'), optimize=True)
        disp = display(m, d)
        if m.parts:
            write(os.path.join(mod, m.id + '.json'), {'parent': 'builtin/entity', 'gui_light': 'side', 'textures': {'particle': f'dontmove:item/prop/{m.id}'}, 'display': disp})
            for p in ['body', *m.parts]: write(os.path.join(mod, 'part', f'{m.id}_{p}.json'), model_json(m, p))
        else: write(os.path.join(mod, m.id + '.json'), model_json(m, 'body', disp))
        defs.append(table(m, d))
        LANG['item.dontmove.' + m.id] = d['name']
    effects()
    os.makedirs(os.path.join(RES, 'dontmove'), exist_ok=True)
    with open(os.path.join(RES, 'dontmove/props.json'), 'w') as f: f.write('[\n' + ',\n'.join(json.dumps(t, separators=(',', ':')) for t in defs) + '\n]\n')
    write(os.path.join(ROOT, 'src/main/lang/item.json'), dict(sorted(LANG.items())), indent=1, sep=(',', ': '))
    os.makedirs(os.path.join(ROOT, 'tools/assets/sounds'), exist_ok=True)
    with open(os.path.join(ROOT, 'tools/assets/sounds/item.txt'), 'w') as f:
        for s in sorted(set(d['snd'] for d in DEFS)): f.write(f'prop.{s}_hit | {SOUND_DOC[s]} | {"0.2" if s in ("soft", "food", "paper") else "0.5"} | 4\n')
        f.write(SOUNDS)
    print(f'{len(models)} items, {sum(len(m.boxes) for m, _ in models)} elements')
    if '--sheet' in sys.argv: sheets(models, sys.argv[sys.argv.index('--sheet') + 1])


if __name__ == '__main__': main()
