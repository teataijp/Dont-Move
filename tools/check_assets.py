#!/usr/bin/env python3
"""Validates every client asset without a game: block states, models, textures, animations, items, language keys, sounds,
shaders and mixin lists, plus every name the code asks for. Usage: tools/check_assets.py [-v]   Exits 1 on any error."""
import glob, json, os, re, struct, sys
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__))); RES = os.path.join(ROOT, 'src/main/resources'); A = os.path.join(RES, 'assets/dontmove'); J = os.path.join(ROOT, 'src/main/java/com/dontmove')
errors, notes = [], []
err = errors.append
def files(pattern): return sorted(glob.glob(pattern, recursive=True))
def rel(f, base=ROOT): return os.path.relpath(f, base).replace(os.sep, '/')
def load(f):
    def once(pairs):
        d = {}
        for k, v in pairs:
            if k in d: err('%s: duplicate key %s' % (rel(f), k))
            d[k] = v
        return d
    try: return json.load(open(f, encoding='utf8'), object_pairs_hook=once)
    except ValueError as e: err('%s: %s' % (rel(f), e)); return {}
def split(i): return i.split(':', 1) if ':' in i else ['minecraft', i]

# ---- textures
textures = {}
for f in files(A + '/textures/**/*.png'):
    name = rel(f, A + '/textures')[:-4]; b = open(f, 'rb').read(33)
    if b[:8] != b'\x89PNG\r\n\x1a\n': err('%s: not a PNG' % rel(f)); continue
    w, h = struct.unpack('>II', b[16:24]); textures[name] = (w, h); meta = f + '.mcmeta'
    if name.startswith(('block/', 'item/')):  # stitched into the atlas: odd sizes cost everybody their mip levels
        if os.path.exists(meta):
            a = load(meta).get('animation', {}); fw = a.get('width', min(w, h)); fh = a.get('height', min(w, h))
            if h % fh or w % fw: err('%s: %dx%d does not divide into %dx%d frames' % (rel(f), w, h, fw, fh))
            n = (h // fh) * (w // fw)
            for x in a.get('frames', []):
                if (x['index'] if isinstance(x, dict) else x) >= n: err('%s: frame outside the strip' % rel(meta))
        else:
            fw, fh = w, h
        if fw % 16 or fh % 16 or fw & fw - 1 or fh & fh - 1: err('%s: frame %dx%d is not a power of two of at least 16' % (rel(f), fw, fh))
for f in files(A + '/textures/**/*.mcmeta'):
    if not os.path.exists(f[:-7]): err('%s: no texture beside it' % rel(f))

# ---- models
models = {rel(f, A + '/models')[:-5]: load(f) for f in files(A + '/models/**/*.json')}
VANILLA = {'block/block', 'block/cube', 'block/cube_all', 'block/cube_column', 'block/cube_bottom_top', 'block/stairs', 'block/inner_stairs', 'block/outer_stairs', 'block/slab', 'block/slab_top', 'item/generated', 'item/handheld', 'builtin/entity', 'builtin/generated'}
used_models, used_textures = set(), set()
def chain(n):
    out = []
    while n is not None:
        if n in out: err('model %s: parent loop' % n); break
        out.append(n); p = models[n].get('parent')
        if p is None: break
        ns, path = split(p)
        if ns == 'minecraft':
            if path not in VANILLA: err('model %s: unknown vanilla parent %s' % (n, path))
            break
        if path not in models: err('model %s: missing parent %s' % (out[-1], p)); break
        n = path
    return out
for n, m in models.items():
    c = chain(n); tex = {}
    for x in reversed(c): tex.update(models[x].get('textures', {}))
    def resolve(r, depth=0):
        while isinstance(r, str) and r.startswith('#') and depth < 9: r = tex.get(r[1:]); depth += 1
        return r
    for k, v in tex.items():
        r = resolve(v)
        if r is None: continue  # filled in by a child; a face that needs it is reported below
        ns, path = split(r)
        if ns != 'dontmove': notes.append('model %s uses %s' % (n, r)); continue
        used_textures.add(path)
        if path not in textures: err('model %s: missing texture %s' % (n, r))
        elif not path.startswith(('block/', 'item/')): err('model %s: %s is not part of the block atlas' % (n, r))
    concrete = not any('parent' in o and split(o['parent'])[1] == n for o in models.values())
    for i, e in enumerate(m.get('elements', [])):
        at = 'model %s element %d' % (n, i); faces = e.get('faces', {}); a, b = e['from'], e['to']
        if not 1 <= len(faces) <= 6: err('%s: %d faces' % (at, len(faces)))
        for x in range(3):
            if not (-16 <= a[x] <= 32 and -16 <= b[x] <= 32): err('%s: outside -16..32' % at); break
            if a[x] > b[x]: err('%s: from is beyond to' % at); break
        r = e.get('rotation')
        if r and (r.get('angle') not in (-45, -22.5, 0, 22.5, 45) or r.get('axis') not in ('x', 'y', 'z')): err('%s: rotation %s is not allowed' % (at, r))
        for side, fc in faces.items():
            if side not in ('north', 'south', 'east', 'west', 'up', 'down'): err('%s: side %s' % (at, side))
            if fc.get('rotation', 0) not in (0, 90, 180, 270): err('%s: face rotation' % at)
            if any(not -0.001 <= u <= 16.001 for u in fc.get('uv', [])): err('%s: uv outside the texture' % at)
            if concrete and resolve(fc.get('texture', '')) is None: err('%s: %s has no texture for %s' % (at, side, fc.get('texture')))

def need_model(i, why):
    ns, path = split(i)
    if ns == 'minecraft':
        if path not in ('block/air',): err('%s: vanilla model %s' % (why, i))
        return
    if path not in models: err('%s: missing model %s' % (why, i))
    else: used_models.update(chain(path))

# ---- block states
states = {}
for f in files(A + '/blockstates/**/*.json'):
    n = rel(f, A + '/blockstates')[:-5]; s = states[n] = load(f); got = list(s.get('variants', {}).values()) + [p.get('apply') for p in s.get('multipart', [])]
    if not got: err('%s: no variants' % rel(f))
    for v in got:
        for x in v if isinstance(v, list) else [v]:
            need_model(x['model'], 'blockstate ' + n)
            if x.get('x', 0) % 90 or x.get('y', 0) % 90: err('blockstate %s: rotation' % n)

# ---- language
lang = {}
for f in files(ROOT + '/src/main/lang/*.json'):
    for k, v in load(f).items():
        if k in lang and lang[k] != v: err('%s: %s already has another text' % (rel(f), k))
        lang[k] = v
        if not str(v).strip(): err('%s: %s is empty' % (rel(f), k))
def need_lang(k, why):
    if k not in lang: err('%s: missing language key %s' % (why, k))

# ---- registered things
for i in load(RES + '/dontmove_station/blocks.json'):
    if 'station/' + i not in states: err('station block %s has no blockstate' % i)
props = load(RES + '/dontmove/props.json')
for p in (props if isinstance(props, list) else props.values() if all(isinstance(v, dict) for v in props.values()) else props.get('props', [])):
    i = p.get('id')
    if not i: continue
    need_lang('item.dontmove.' + i, 'prop')
    if 'item/' + i not in models: err('prop %s has no item model' % i)
    else: need_model('dontmove:item/' + i, 'prop')
    for part in list(p.get('parts') or []) + (['body'] if p.get('parts') else []): need_model('dontmove:item/part/%s_%s' % (i, part), 'prop ' + i)
for k in lang:
    m = re.fullmatch(r'item\.dontmove\.([a-z0-9_]+)', k)
    if m: need_model('dontmove:item/' + m[1], 'item')

# ---- what the code asks for
java = {rel(f, J): open(f, encoding='utf8').read() for f in files(J + '/**/*.java')}
def enum(path, name):
    s = java[path]; b = s[s.index('enum ' + name):]; b = re.sub(r'//.*|/\*.*?\*/', '', b[b.index('{') + 1:], flags=re.S); b = re.split(r';', b, maxsplit=1)[0]
    b = re.sub(r'\((?:[^()]|\((?:[^()]|\([^()]*\))*\))*\)', '', b); b = b.split('}')[0]
    return [x.strip().split()[-1].lower() for x in b.split(',') if x.strip()]
PLAIN = re.compile(r'"((?:[a-z]+\.)?dontmove\.[a-z0-9_.]*)"(\s*\+)?')
for f, s in java.items():
    for m in PLAIN.finditer(s):
        k, more = m.groups(); line = s[s.rfind('\n', 0, m.start()) + 1:m.end()]
        if re.search(r'get(Boolean|Property|Integer)\($', s[:m.start()]) or 'mixins' in k: continue
        if k.endswith('.') or more:
            if not any(x.startswith(k) for x in lang): err('%s: no language key starts with %s' % (f, k))
        elif k not in lang and not any(x.startswith(k + '.') for x in lang): err('%s: missing language key %s' % (f, k))
def every(pattern, prefix, where, group=1):
    hits = 0
    for f, s in java.items():
        if re.search(where, f):
            for m in re.finditer(pattern, s): hits += 1; need_lang(prefix + m[group], f)
    if not hits: err('check_assets: pattern for %s found nothing, the code has moved' % prefix)
every(r'\btr\("([a-z_]+)"', 'lobby.dontmove.', r'^lobby/client/LobbyClient'); every(r'\btext\("([a-z_]+)"', 'lobby.dontmove.', r'^lobby/')
every(r'\bprompt\(g, Action\.\w+, "([a-z_]+)"', 'dontmove.alien.', r'AlienHud'); every(r'\{[^{}]*?, "([a-z_]+)", \d\}', 'dontmove.alien.', r'AlienHud')
every(r'\bt\("([a-z_]+)"', 'task.dontmove.do.', r'^task/Prompts'); every(r'\bRow\("([a-z_]+)"', 'dontmove.guide.key.', r'GuideScreen'); every(r'(?:slider|toggle)\([^;]*?, "([a-z]+)"', 'dontmove.visuals.', r'VisualScreen')
every(r'\bown\(Action\.\w+, "([a-z_]+)"', 'key.dontmove.', r'player/client/Keys')
for x in enum('core/Stat.java', 'Stat'): need_lang('stat.dontmove.' + x, 'Stat')
for x in enum('round/Awards.java', 'Kind'): need_lang('award.dontmove.' + x, 'Awards'); need_lang('award.dontmove.%s.desc' % x, 'Awards')
for x in enum('round/Victory.java', 'Cause'): need_lang('results.dontmove.cause.' + x, 'Victory')
for x in enum('client/render/VisualConfig.java', 'Preset'): need_lang('dontmove.visuals.preset.' + x, 'Preset'); need_lang('dontmove.visuals.about.' + x, 'Preset')

# Models and textures named in code.
for f, s in java.items():
    for m in re.finditer(r'"textures/([^"]+)\.png"', s):
        if m[1] not in textures: err('%s: missing texture %s' % (f, m[1]))
        used_textures.add(m[1])
for m in re.finditer(r'"([a-z_]+)"', re.search(r'l = new ArrayList<>\(List\.of\((.*?)\)\)', java['lobby/client/LobbyClient.java'], re.S)[1]): need_model('dontmove:lobby/' + m[1], 'LobbyClient')
for i in range(16): need_model('dontmove:lobby/pool_ball_%d' % i, 'LobbyClient')
for m in re.finditer(r'\bd\.(?:model|glass)\("([a-z0-9_]+)"\)', java['task/client/Painter.java']): need_model('dontmove:task/' + m[1], 'Painter')
for m in re.finditer(r'\bd\.item\("([a-z0-9_]+)"', java['task/client/Painter.java']):
    if not any(re.fullmatch('item/task_%s_\\d+' % m[1], x) for x in models): err('Painter: no models for task item ' + m[1])
for m in re.finditer(r'"([a-z_0-9]+)", (?:LIT|GLOW)\b', java['station/deck/Meshes.java']):
    if 'block/station/' + m[1] not in textures: err('Meshes: missing texture ' + m[1])
if 'block/station/white' not in textures: err('MeshSink: missing texture white')
for m in re.finditer(r'\btex\("([a-z]+)"\)', java['item/client/ItemFx.java']):
    if 'effect/item/' + m[1] not in textures: err('ItemFx: missing texture ' + m[1])

# ---- sounds
sounds = load(A + '/sounds.json'); played = set()
for n, s in sounds.items():
    if not s.get('sounds'): err('sound %s is empty' % n)
    if 'subtitle' in s: need_lang(s['subtitle'], 'sound ' + n)
    for x in s.get('sounds', []):
        ns, path = split(x['name'] if isinstance(x, dict) else x); f = '%s/sounds/%s.ogg' % (A, path); played.add(path)
        if ns != 'dontmove' or not os.path.exists(f): err('sound %s: missing %s:%s' % (n, ns, path)); continue
        b = open(f, 'rb').read(64)
        if b[:4] != b'OggS' or b[29:35] != b'vorbis': err('%s: not Ogg Vorbis' % rel(f))
        elif b[39] != 1 and not n.startswith(('ambient.deck', 'ambient.shuttle', 'score.', 'round.reveal', 'round.results')): err('%s: %d channels, positional sounds must be mono' % (rel(f), b[39]))
for f in files(A + '/sounds/**/*.ogg'):
    if rel(f, A + '/sounds')[:-4] not in played: notes.append('%s is never played' % rel(f))
groups = {n.split('.')[0] for n in sounds}
for f, s in java.items():
    for m in re.finditer(r'"((%s)\.[a-z0-9_]*)"(\s*\+)?' % '|'.join(sorted(groups)), s):
        if m[1].endswith('_') or m[1].endswith('.') or m[3]:
            if not any(n.startswith(m[1]) for n in sounds): err('%s: no sound starts with %s' % (f, m[1]))
        elif m[1] not in sounds: err('%s: missing sound %s' % (f, m[1]))
for f in files(ROOT + '/tools/assets/sounds/*.txt'):
    for l in open(f, encoding='utf8'):
        n = l.split('|')[0].strip()
        if '|' in l and not n.startswith('#') and n not in sounds: err('%s: %s was requested but never made' % (rel(f), n))

# ---- shaders and mixins
glsl = {os.path.basename(f): open(f).read() for f in files(A + '/glsl/*')}
for f, s in list(glsl.items()) + list(java.items()):
    for m in re.finditer(r'"([a-z]+\.(?:fsh|vsh|glsl))"', s):
        if m[1] not in glsl: err('%s: missing shader %s' % (f, m[1]))
for f in files(RES + '/dontmove.*.mixins.json'):
    m = load(f); d = os.path.join(ROOT, 'src/main/java', m['package'].replace('.', '/'))
    for c in m.get('mixins', []) + m.get('client', []) + m.get('server', []):
        if not os.path.exists('%s/%s.java' % (d, c.replace('.', '/'))): err('%s: missing class %s' % (rel(f), c))
    listed = set(m.get('mixins', []) + m.get('client', []) + m.get('server', []))
    for x in files(d + '/**/*.java'):
        c = rel(x, d)[:-5].replace('/', '.')
        if '@Mixin(' in open(x).read() and c not in listed: err('%s: %s is not listed' % (rel(f), c))

if '-v' in sys.argv:
    for n in sorted(set(notes)): print('note  ' + n)
    print('note  %d textures no model or code line names directly' % len(set(textures) - used_textures))
for e in dict.fromkeys(errors): print('ERROR ' + e)
print('ASSETS %s  %d models, %d elements, %d block states, %d textures, %d sounds, %d texts' % ('FAILED (%d)' % len(set(errors)) if errors else 'OK', len(models), sum(len(m.get('elements', [])) for m in models.values()), len(states), len(textures), len(sounds), len(lang)))
sys.exit(1 if errors else 0)
