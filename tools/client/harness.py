#!/usr/bin/env python3
"""Offline check of every client shader: compiles them on a real GL driver (Mesa llvmpipe through EGL) and runs the sky and
the full post chain exactly as PostFx does. Usage: harness.py [outdir] [mode...]  modes: compile sky scene concept map traffic
Needs: moderngl numpy pillow. Mirrors com.dontmove.client.render.PostFx; keep pass order and uniforms in sync."""
import sys, os, re, math, numpy as np, moderngl
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__)); ROOT = os.path.join(HERE, '..', '..'); GLSL = os.path.join(ROOT, 'src/main/resources/assets/dontmove/glsl')
OUT = sys.argv[1] if len(sys.argv) > 1 else '/tmp/h/out'; os.makedirs(OUT, exist_ok=True); MODES = sys.argv[2:] or ['compile', 'sky', 'scene', 'concept']
ctx = moderngl.create_context(standalone=True, backend='egl', require=320, libgl='libGL.so.1', libegl='libEGL.so.1')
def src(name, defs=(), base=GLSL):
    s = open(os.path.join(base, name)).read()
    while '#include' in s: s = re.sub(r'#include "([^"]+)"', lambda m: open(os.path.join(GLSL, m.group(1))).read(), s)
    h, t = s.split('\n', 1); return h + '\n' + ''.join('#define %s\n' % d for d in defs) + t
progs = {}
def prog(f, defs=(), v='full.vsh', base=GLSL):
    k = (f, tuple(defs), v)
    if k not in progs: progs[k] = ctx.program(vertex_shader=src(v), fragment_shader=src(f, defs, base))
    return progs[k]
class T:
    def __init__(s, w, h, c=4, dt='f2', depth=False, data=None):
        s.w, s.h = w, h; s.t = ctx.texture((w, h), c, data, dtype=dt); s.t.filter = (moderngl.LINEAR,) * 2; s.t.repeat_x = s.t.repeat_y = False
        s.d = ctx.depth_texture((w, h)) if depth else None
        if depth: s.d.compare_func = ''; s.d.filter = (moderngl.NEAREST,) * 2
        s.f = ctx.framebuffer([s.t], s.d)
def run(p, dst, tex={}, blend=False, **u):
    dst = dst.f if isinstance(dst, T) else dst; dst.use(); ctx.viewport = (0, 0) + dst.size if dst.size else ctx.viewport
    for i, (n, t) in enumerate(tex.items()):
        t.use(i)
        if n in p: p[n].value = i
    for n, v in u.items():
        if n in p:
            if isinstance(v, np.ndarray): p[n].write(v.astype('f4').tobytes())
            else: p[n].value = v
    ctx.vertex_array(p, []).render(moderngl.TRIANGLES, vertices=3)
def persp(fov, asp, n=0.05, f=512.0):
    t = 1 / math.tan(math.radians(fov) / 2); m = np.zeros((4, 4)); m[0, 0] = t / asp; m[1, 1] = t; m[2, 2] = -(f + n) / (f - n); m[2, 3] = -2 * f * n / (f - n); m[3, 2] = -1; return m
def view(yaw, pitch):  # minecraft yaw/pitch -> world to camera rotation
    a, b = math.radians(yaw + 180), math.radians(pitch)
    ry = np.array([[math.cos(a), 0, math.sin(a), 0], [0, 1, 0, 0], [-math.sin(a), 0, math.cos(a), 0], [0, 0, 0, 1]]); rx = np.array([[1, 0, 0, 0], [0, math.cos(b), -math.sin(b), 0], [0, math.sin(b), math.cos(b), 0], [0, 0, 0, 1]])
    return rx @ ry
def trans(x, y, z): m = np.eye(4); m[:3, 3] = (-x, -y, -z); return m
def save(t, name, gamma=False):
    a = np.frombuffer(t.t.read() if isinstance(t, T) else t.read(components=4), 'f2' if isinstance(t, T) and t.t.dtype == 'f2' else 'u1')
    w, h = (t.w, t.h) if isinstance(t, T) else t.size; a = a.reshape(h, w, -1)[::-1, :, :3]
    if a.dtype != np.uint8: a = (np.clip(a.astype('f4'), 0, 1) ** (1 / 2.2) * 255).astype('u1')
    if a.shape[2] < 3: a = np.repeat(a[:, :, :1], 3, 2)
    Image.fromarray(a).save(os.path.join(OUT, name))
SUN = np.array([-0.4414738, 0.4694716, -0.7646551])
cube = None
def bake(res):
    global cube
    cube = ctx.texture_cube((res, res), 4); cube.filter = (moderngl.LINEAR,) * 2
    for i in range(6):
        t = T(res, res, dt='f1'); run(prog('skybake.fsh'), t, uFace=i, uRes=float(res)); cube.write(i, t.t.read())
def sky(dst, P, V, time=30.0, baked=True):
    inv = np.eye(4); inv[:3, :3] = V[:3, :3].T @ np.diag([1 / P[0, 0], 1 / P[1, 1], -1.0]); inv = inv.T; w, h = dst.w, dst.h; p = prog('sky.fsh', ['BAKED'] if baked else [], 'sky.vsh')
    if baked:
        if cube is None: bake(1536)
        ctx.enable_direct(0x884F)
    ctx.disable(moderngl.DEPTH_TEST); run(p, dst, {'uCube': cube} if baked else {}, uInv=inv, uTime=time, uPix=2 / P[1, 1] / h, uReady=1.0)
Q = {'performance': (0, 0, 0, 0), 'balanced': (8, 16, 14, 14), 'high': (12, 28, 24, 22), 'cinematic': (18, 48, 40, 36)}
def post(main, P, V, preset='high', focus=None, time=3.0, hand=True, scale=None):
    """main: T with depth texture holding the finished frame. Returns final T."""
    ao, ssr, sh, dof = Q[preset]; W, H = main.w, main.h; ctx.disable(moderngl.DEPTH_TEST | moderngl.BLEND)
    com = dict(uTan=(1 / P[0, 0], 1 / P[1, 1]), uSize=(W, H), uTime=time, uProjZ=(P[2, 2], P[2, 3]), uHand=1.0 if hand else 0.0)
    com['uProjZ'] = (P[2, 2], P[2, 3])
    lin = T(W, H, 1, 'f4'); lin.t.filter = (moderngl.NEAREST,) * 2; run(prog('depth.fsh'), lin, {'uDepth': main.d}, **com)
    q = 1 if preset == 'cinematic' else 2; w, h = W // q, H // q
    s4 = T(W // 4, H // 4, dt='f1'); run(prog('down.fsh'), s4, {'uTex': main.t}, uPx=(2 / W, 2 / H)); soft = T(W // 16, H // 16, dt='f1'); run(prog('down.fsh'), soft, {'uTex': s4.t}, uPx=(8 / W, 8 / H))
    aoT = T(w, h, 1, 'f1'); ssrT = T(w, h)
    if ao:
        a = T(w, h, 1, 'f1'); run(prog('ao.fsh', ['TAPS %d' % ao]), a, {'uLin': lin.t}, **com); run(prog('aoblur.fsh'), aoT, {'uTex': a.t, 'uLin': lin.t}, uStep=(1 / w, 1 / h), **com)
    up = V[:3, :3] @ np.array([0, 1, 0.0]); a = T(w, h); b = T(w, h)
    run(prog('ssr.fsh', ['STEPS %d' % ssr]), a, {'uLin': lin.t, 'uColor': main.t, 'uSoft': soft.t, 'uRawDepth': main.d}, uUp=tuple(up), **com)
    run(prog('ssrblur.fsh'), b, {'uTex': a.t, 'uLin': lin.t}, uStep=(1 / W * 1.5, 0), **com); run(prog('ssrblur.fsh'), ssrT, {'uTex': b.t, 'uLin': lin.t}, uStep=(0, 1 / H * 3.0), **com)
    n = 6 if preset != 'performance' else 5; lv = [T(max(1, W >> (i + 1)), max(1, H >> (i + 1))) for i in range(n)]
    run(prog('bright.fsh'), lv[0], {'uColor': main.t}, uPx=(.5 / W, .5 / H), **com)
    for i in range(1, n): run(prog('down.fsh'), lv[i], {'uTex': lv[i - 1].t}, uPx=(1 / lv[i - 1].w, 1 / lv[i - 1].h))
    prev = lv[-1]; ups = []
    for i in range(n - 2, -1, -1):
        t = T(lv[i].w, lv[i].h); run(prog('up.fsh'), t, {'uTex': prev.t, 'uBase': lv[i].t}, uPx=(1 / prev.w, 1 / prev.h), uMix=.62); prev = t; ups.append(t)
    s = V[:3, :3] @ SUN; vis = 0; sx = sy = .5
    if s[2] < -.05:
        sx, sy = s[0] / -s[2] * P[0, 0] * .5 + .5, s[1] / -s[2] * P[1, 1] * .5 + .5; m = max(abs(sx - .5), abs(sy - .5)); vis = max(0, min(1, (1.0 - m) / .35))
    shT = T(W // 4, H // 4, 1); on = sh and vis > 0
    if on: run(prog('shafts.fsh', ['STEPS %d' % sh]), shT, {'uLin': lin.t}, uSun=(sx, sy, vis * .22), **com)
    if on:
        for i in range(2): x = T(W // 4, H // 4, 1); run(prog('up.fsh'), x, {'uTex': shT.t, 'uBase': soft.t}, uPx=((i * 3 + 2) / (W // 4), (i * 3 + 2) / (H // 4)), uMix=1.0); shT = x
    l0 = T(1, 1, 1); run(prog('luma.fsh'), l0, {'uSoft': soft.t}, **com); ad = T(1, 1, 1); run(prog('adapt.fsh'), ad, {'uNow': l0.t, 'uPrev': l0.t}, uRate=1.0)
    d = T(W // 2, H // 2); F = focus or (1, 1, 0)
    if focus: run(prog('dof.fsh', ['TAPS %d' % max(dof, 10)]), d, {'uLin': lin.t, 'uColor': main.t, 'uRawDepth': main.d}, uFocus=F, **com)
    c = T(W, H, dt='f1'); run(prog('compose.fsh'), c, {'uColor': main.t, 'uLin': lin.t, 'uAo': aoT.t, 'uSsr': ssrT.t, 'uBloom': prev.t, 'uWide': ups[0].t, 'uShafts': shT.t, 'uAdapt': ad.t, 'uDof': d.t, 'uRawDepth': main.d},
        uBloomAmt=.6, uBright=1.0, uOn=(float(ao > 0), 1.0, float(bool(on)), float(bool(focus))), uFocus=F, **com)
    f = T(W, H, dt='f1')
    run(prog('final.fsh'), f, {'uTex': c.t, 'uLin': lin.t}, uAmt=(1.0, 1.0, .34, .8), uSun=(sx, sy, vis), uAa=1.0, **com)
    f.dbg = dict(ao=aoT, ssr=ssrT, bloom=prev, shafts=shT); f.avg = float(np.frombuffer(ad.t.read(), 'f2')[0]); return f
def scene(W, H, yaw, pitch, cam=(0, 65.62, 12), kind=0, fov=70):
    P, V = persp(fov, W / H), view(yaw, pitch); m = T(W, H, dt='f1', depth=True); m.f.clear(depth=1.0); sky(m, P, V)
    vp = P @ V @ trans(*cam); ctx.enable(moderngl.DEPTH_TEST)
    run(prog('scene.fsh', base=HERE), m, uInv=np.linalg.inv(P @ V).T, uVp=vp.T, uCam=cam, uKind=kind); return m, P, V
if __name__ == '__main__':
    print(ctx.info['GL_RENDERER'], ctx.info['GL_VERSION'])
    if 'compile' in MODES:
        for f in sorted(os.listdir(GLSL)):
            if not f.endswith('.fsh'): continue
            v = {'sky.fsh': 'sky.vsh', 'mesh.fsh': 'mesh.vsh', 'map.fsh': 'map.vsh'}.get(f, 'full.vsh'); prog(f, [], v)
            for d in {'sky.fsh': ['BAKED'], 'ssr.fsh': ['STEPS 0', 'STEPS 48'], 'ao.fsh': ['TAPS 18'], 'dof.fsh': ['TAPS 36'], 'shafts.fsh': ['STEPS 40']}.get(f, []): prog(f, [d], v)
            print('compiled', f)
    if 'sky' in MODES:
        for n, y, p, fov in [('south', 0, -14, 70), ('planet', 25, -16, 60), ('north', 180, -20, 70), ("sun", 150, -25, 80), ('wide', 20, -20, 100)]:
            t = T(1280, 720, dt='f1'); P = persp(fov, 16 / 9); sky(t, P, view(y, p)); save(t, 'sky_%s.png' % n)
    if 'scene' in MODES:
        for n, y, p, k in [('atrium', 180, 4, 0), ('comms', 200, 8, 1), ("sun", 152, -10, 0)]:
            m, P, V = scene(1280, 720, y, p, kind=k); save(m, 'scene_%s_raw.png' % n)
            for pr in (['performance', 'balanced', 'high', 'cinematic'] if n == 'atrium' else ['high']):
                f = post(m, P, V, pr); save(f, 'scene_%s_%s.png' % (n, pr)); print(n, pr, 'avg', round(f.avg, 3))
            for k2, t in f.dbg.items(): save(t, 'dbg_%s_%s.png' % (n, k2))
        m, P, V = scene(1280, 720, 180, 4); save(post(m, P, V, 'high', focus=(1.0, .25, 1.0)), 'scene_inspect.png'); save(post(m, P, V, 'high', focus=(16., .35, .7)), 'scene_aim.png')
    if 'concept' in MODES:
        im = Image.open(os.path.join(ROOT, 'docs/design/Concept.png')).convert('RGBA')
        for n, box, hor in [('a', (0, 0, 1672, 470), .62), ('b', (0, 471, 1672, 941), .5)]:
            c = im.crop(box); W, H = c.size; W -= W % 2; H -= H % 2; c = c.crop((0, 0, W, H)); P = persp(45, W / H); V = view(180, 0)
            y = (np.arange(H) + .5) / H * 2 - 1; hy = 1 - 2 * hor  # floor below horizon, back wall 40 away
            z = np.where(y < hy - .02, np.minimum(1.62 * P[1, 1] / np.maximum(hy - y, 1e-3), 40), 40.); ndc = -P[2, 2] + P[2, 3] / z
            m = T(W, H, dt='f1', depth=True); m.t.write(c.transpose(Image.FLIP_TOP_BOTTOM).tobytes()); m.d.write(np.repeat((ndc[:, None] * .5 + .5), W, 1).astype('f4').tobytes())
            f = post(m, P, V, 'high'); save(f, 'concept_%s.png' % n); print('concept', n, f.avg)
