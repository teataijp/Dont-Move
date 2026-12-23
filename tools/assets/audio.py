#!/usr/bin/env python3
"""
Synthesises every sound of the mod from code: no samples, no third-party recordings, same output on every run.
  python3 tools/assets/audio.py [--only prefix,prefix] [--req DIR ...] [--check]
Names come from the recipes in audiolib/ plus every request file tools/assets/sounds/*.txt (name | description | seconds |
variants). A requested name without its own recipe is composed from its description, so no name is ever silent.
Needs numpy, scipy and ffmpeg with libvorbis. The address system voice also needs `pip install espeakng-loader`; without it
the existing voice files are kept.
"""
import argparse, ctypes, glob, hashlib, json, os, re, subprocess, sys, time
from concurrent.futures import ProcessPoolExecutor
for v in ('OMP_NUM_THREADS', 'OPENBLAS_NUM_THREADS'): os.environ.setdefault(v, '1')
HERE = os.path.dirname(os.path.abspath(__file__)); ROOT = os.path.dirname(os.path.dirname(HERE)); sys.path.insert(0, os.path.join(HERE, 'audiolib'))
import numpy as np
from dsp import *
import human, machines, creature, lobby
import hd_creature, hd_ship, hd_foley, hd_console, hd_score   # the studio versions replace the first ones by name
from human import R
OUT = os.path.join(ROOT, 'src/main/resources/assets/dontmove'); SND = os.path.join(OUT, 'sounds')
LINES = [l.strip() for l in open(os.path.join(HERE, 'pa_lines.txt'), encoding='utf8') if l.strip()]
# Generic families that exist only as raw material for fallbacks are not shipped unless somebody asks for them.
PRIVATE = ('creature.', 'alien.', 'machine.', 'ui.', 'vent.')

# ---- fallback: compose from words ----
WORDS = [   # first match wins; order is from specific to general
    ('buzzer|error|reject|wrong|fail', 'task.buzzer'), ('chime|success|complete|solved', 'task.chime'), ('three rising|rising beep', 'task.charged'), ('beep|blip|tone', 'prop.monitor_beep'),
    ('steam|vent.*(hiss|jet)|gas', 'station.steam_burst'), ('spark|electric|zap|shock|arc', 'task.spark'), ('crush|slam|press', 'station.crusher_slam'), ('roar|shriek|scream', 'creature.roar'),
    ('breath|airflow', 'creature.breath'), ('rattle', 'creature.rattle'), ('scrape|drag', 'creature.scrape'), ('claw', 'creature.claws'), ('bone|joint|crack', 'creature.joint'), ('vent|duct|grate', 'vent.open'),
    ('lever|breaker', 'task.lever'), ('valve|wheel', 'task.valve'), ('splash|water|liquid|pour|drip', 'task.pour'), ('glass', 'task.glass'), ('metal|steel|clang', 'prop.metal_heavy_hit'), ('wood', 'prop.wood_hit'),
    ('plastic', 'prop.plastic_hit'), ('servo|motor|whir|machine', 'task.ratchet'), ('power up|energi|hum', 'task.power_on'), ('whoosh|swish|swing|throw', 'item.throw'), ('cloth|fabric|rustle', 'player.cloth'),
    ('thud|impact|thump|land|fall', 'body.thud'), ('step', 'step.tile'), ('click|tick|button|switch|key', 'round.ui_click')]
LOOPS = [('reactor', 'reactor'), ('turbine', 'turbine'), ('fan|air', 'fan'), ('conveyor|belt', 'conveyor'), ('crush|grind', 'crusher'), ('steam|hiss|jet', 'steam'), ('water|liquid|coolant|bubbl', 'water'),
         ('electric|arc|buzz', 'electric'), ('crane|motor|servo', 'crane'), ('fire|burn|incinerat', 'incinerator'), ('stove|sizzle|hot', 'stove'), ('', 'hum')]
def guess(name, text):
    s = (name + ' ' + text).lower()
    if re.search(r'loop|continuous|seamless', s): return next(R['machine.' + k] for w, k in LOOPS if re.search(w, s))
    for alias in (name.replace('alien.', 'creature.'), 'creature.' + name.split('.')[-1] if name.startswith(('alien', 'creature')) else ''):
        if alias in R: return R[alias]
    return next((R[k] for w, k in WORDS if re.search(w, s)), R['round.ui_click'])

def requests(dirs):
    q = {}
    files = {os.path.realpath(f) for d in dirs for f in glob.glob(os.path.join(d, '*.txt'))}
    for f in sorted(files, key=lambda f: (not f.endswith('/audio.txt'), f)):   # our own guesses first, so the owners' files override them
        for l in open(f, encoding='utf8'):
            p = [x.strip() for x in l.split('|')]
            if len(p) < 2 or l.lstrip().startswith('#') or not re.fullmatch(r'[a-z0-9_.]+', p[0]): continue
            num = lambda i, t: t(re.findall(r'[\d.]+', p[i])[0]) if len(p) > i and re.search(r'\d', p[i]) else None
            q[p[0]] = (p[1], num(2, float), num(3, int), os.path.basename(f))
    return q

def catalogue(q):
    c = {n: dict(o) for n, o in R.items() if not n.startswith(PRIVATE) or n in q}
    asked = {n.split('.')[0] for n in q}   # once a module has said what it needs, only that is shipped for its group
    c = {n: o for n, o in c.items() if n in q or n.split('.')[0] not in asked}
    for n, (text, dur, var, src) in q.items():
        known = n in R; o = dict(R[n] if known else guess(n, text)); c[n] = o
        if o.get('loop'): o['dur'] = max(dur or 0, 3.0)   # short loops sound like loops
        elif o.get('hd'): pass   # a studio recipe knows its own length and number of takes
        elif dur: o['dur'] = max(dur, o.get('min', 0))   # retriggered machines must overlap
        if var and not o.get('loop') and not o.get('hd'): o['var'] = max(var, 1)
        if not known: o['composed'] = True; o['sub'] = text[:1].upper() + text[1:38].split(',')[0] if o.get('sub') else None
    return c

def path(n, i): return n.replace('.', '/') + (f'_{i}' if i else '')
def seed(n, i): return int.from_bytes(hashlib.sha256(f'{n}#{i}'.encode()).digest()[:8], 'little')
def encode(x, file, rate=44100, q=2.5):
    ch = str(x.shape[1]) if x.ndim == 2 else '1'
    os.makedirs(os.path.dirname(file), exist_ok=True)
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 'f32le', '-ar', '44100', '-ac', ch, '-i', '-', '-ar', str(rate), '-c:a', 'libvorbis', '-q:a', str(q), '-map_metadata', '-1', '-flags:a', '+bitexact',
                    '-fflags', '+bitexact', '-serial_offset', '1', file], input=x.astype('<f4').tobytes(), check=True)
def decode(file): return np.frombuffer(subprocess.run(['ffmpeg', '-v', 'error', '-i', file, '-f', 'f32le', '-ar', '44100', '-ac', '1', '-'], capture_output=True, check=True).stdout, '<f4').astype(float)

AIR = {'score.unease': 7, 'score.dread': 10, 'score.hunt': 8, 'score.prowl': 4, 'score.hollow': 3}   # mix pass: the low layers must still read on small speakers
def open_up(x, db, loop):
    if not db: return x
    f = lambda c: hp(np.concatenate([c, c, c]), 650, 1)[len(c):2 * len(c)] if loop else hp(c, 650, 1)
    g = 10 ** (db / 20) - 1; return x + g * (np.stack([f(x[:, 0]), f(x[:, 1])], 1) if x.ndim == 2 else f(x))
def render(job):
    n, i, dur, db, loop, pk = job; from human import R as rr
    o = CAT[n]; r = np.random.default_rng(seed(n, i)); x = finish(open_up(o['fn'](r, dur), AIR.get(n) or (6 if n.startswith('ambient.') else 0), loop), -6 + (db + 6) * .72, loop, pk, o.get('trim', True))   # recipes give musical distances; the game mix is tighter
    encode(x, os.path.join(SND, path(n, i) + '.ogg'), q=o.get('q', 2.0 if loop else 3.0))
    return n, i, len(x) / FS, float(np.max(np.abs(x))), loud(x if x.ndim == 1 else x.mean(1))

# ---- the address system: a synthetic voice squeezed through a cheap ceiling speaker ----
def speak(lines):
    try: import espeakng_loader as e
    except ImportError: print('espeakng-loader not installed: keeping existing announcement voices'); return
    import studio; lib = ctypes.CDLL(e.get_library_path()); chunks = []
    rate = lib.espeak_Initialize(2, 0, e.get_data_path().encode(), 0); CB = ctypes.CFUNCTYPE(ctypes.c_int, ctypes.POINTER(ctypes.c_short), ctypes.c_int, ctypes.c_void_p)
    def got(w, k, ev):
        if k > 0: chunks.append(np.ctypeslib.as_array(w, (k,)).copy())
        return 0
    cb = CB(got); lib.espeak_SetSynthCallback(cb); lib.espeak_SetVoiceByName(b'en-us+f3')
    for k, v in ((1, 146), (3, 40), (4, 24), (7, 2)): lib.espeak_SetParameter(k, v, 0)   # rate, pitch, range, word gap
    for i, s in enumerate(lines):
        chunks.clear(); b = s.encode(); lib.espeak_Synth(b, len(b) + 1, 0, 0, 0, 1, None, None); lib.espeak_Synchronize()
        v = np.concatenate(chunks) / 32768.0; from scipy.signal import resample_poly
        v = resample_poly(v, FS, rate); r = np.random.default_rng(seed('pa', i)); lead = .2
        # the machine: a worn message tape, wow under one percent and a motor that sags on the last word
        n = len(v); w = 1 + .008 * wander(r, n, 2.2, -1, 1) + .0015 * np.sin(2 * np.pi * 8.3 * T(n)) - .035 * np.clip((T(n) - n / FS + .7) / .7, 0, 1) ** 2; t = np.cumsum(w); v = np.interp(np.arange(0, t[-1]), t, v)
        # the line: levelled, consonants lifted, then an old horn driver pushed a little too hard
        v = v / np.max(np.abs(v)); v = studio.comp(v + hp(v, 1700, 1) * 1.1, .2, 3, .004, .07); n = N(lead) + len(v) + N(.6); y = np.zeros(n); y[N(lead):N(lead) + len(v)] = v
        y = bp(y, 330, 4300, 2); y = studio.sat(y + reso(y, 870, 3) * .3 + reso(y, 1750, 3) * .35 + reso(y, 2700, 4) * .3, 1.9, .2); y = bp(y, 300, 4800, 1)
        # carrier: relay closes, squelch opens, hum and hiss stay under the voice, everything drops out at the end
        off = n - N(.42); on = np.zeros(n); on[N(.03):off] = 1; on = lp(on, 60, 1); y += bp(studio.unit(white(r, n)) * .05 + saw(100, n, .8, 30) * .006, 400, 3600, 1) * on * (.8 + .2 * wander(r, n, 6))
        for at, g in ((0, 1), (off / FS, .8)): put(y, bp(studio.unit(hd_console.relay(r, 1300, .1, 1)), 250, 4500, 1), at, .5 * g); put(y, bp(white(r, N(.06)), 600, 3600, 1) * decay(N(.06), .05, .004), at + .02, .16 * g)
        z = y.copy(); [put(z, lp(y, f), t, g) for t, g, f in ((.043, .18, 2600), (.112, .19, 2200), (.203, .11, 1600))]; z = z + lp(studio.place(r, y, 'hall', 1., .8)[:n] - y * .5, 2200) * .08   # the next horns down the hall, then the hall
        encode(finish(z * adsr(n, .001, .2), -17), os.path.join(SND, f'pa/line_{i}.ogg'), 22050, 1.5)

def inspect(f):
    """Decodes a finished file and reports what a listener could object to."""
    x = decode(f); n = os.path.relpath(f, SND)[:-4]; base = n.rsplit('_', 1)[0] if n[-1].isdigit() else n; o = CAT.get(n.replace('/', '.', 1)) or CAT.get(base.replace('/', '.', 1)) or {}; bad = []
    pk = np.max(np.abs(x)) if len(x) else 0
    if pk < .01: bad.append('silent')
    if pk > .995 or np.sum(np.abs(x) > .985) > 3: bad.append(f'clips {pk:.3f}')
    if o.get('loop'):
        step = np.abs(np.diff(x)); j = abs(x[0] - x[-1])
        if j > np.percentile(step, 99.9) * 2: bad.append(f'loop seam {j:.3f}')
    else:
        if np.sqrt(np.mean(x[-N(.004):] ** 2)) > pk * .02: bad.append('abrupt end')
        on = np.nonzero(np.abs(x) > pk * .02)[0][0] / FS
        if on > .06 and not n.startswith('pa/'): bad.append(f'late start {on:.2f}')
    if abs(np.mean(x)) > .01: bad.append('dc')
    return n, bad

def check():
    files = sorted(glob.glob(SND + '/**/*.ogg', recursive=True)); worst = 0
    with ProcessPoolExecutor(2) as ex:
        for n, bad in ex.map(inspect, files, chunksize=16):
            if bad: worst += 1; print('  ', n, ', '.join(bad))
    print(f'{len(files)} files inspected, {worst} with remarks')

def main():
    global CAT
    a = argparse.ArgumentParser(); a.add_argument('--only', default=''); a.add_argument('--req', nargs='*', default=[]); a.add_argument('--check', action='store_true', help='decode and inspect the finished files'); a.add_argument('--index', action='store_true', help='write sounds.json and subtitles only'); a = a.parse_args()
    q = requests([os.path.join(HERE, 'sounds')] + a.req); CAT = catalogue(q); jobs = []; t0 = time.time()
    if a.check: return check()
    for n, o in sorted(CAT.items()):
        o['dur'] = o['dur'] or .5; o['var'] = o['var'] or 3
        if a.index or a.only and not n.startswith(tuple(a.only.split(','))): continue
        jobs += [(n, i, o['dur'], o['db'], bool(o.get('loop')), o.get('peak', .84)) for i in range(o['var'])]
    if jobs:
        with ProcessPoolExecutor(2) as ex:   # fork: workers inherit CAT
            for n, i, d, pk, ld in ex.map(render, jobs, chunksize=4):
                if pk > .97: print('hot', n, i, pk)
    if not a.index and (not a.only or 'pa.line' in a.only): speak(LINES)
    events, lang, keep = {}, {}, set()
    for n, o in sorted(CAT.items()):
        s = [{'name': 'dontmove:' + path(n, i), 'attenuation_distance': int(o['range']), **({'stream': True} if o.get('stream') else {})} for i in range(o['var'])]; keep |= {path(n, i) for i in range(o['var'])}
        events[n] = {'sounds': s}
        if o.get('sub'): events[n]['subtitle'] = 'subtitles.dontmove.' + n; lang['subtitles.dontmove.' + n] = o['sub']
    lang['dontmove.pa.title'] = 'ASTERION ADDRESS SYSTEM'
    for i, s in enumerate(LINES): events[f'pa.line_{i}'] = {'sounds': [{'name': f'dontmove:pa/line_{i}', 'attenuation_distance': 44}]}; keep.add(f'pa/line_{i}'); lang[f'dontmove.pa.{i}'] = s
    json.dump(events, open(os.path.join(OUT, 'sounds.json'), 'w'), indent=1); json.dump(lang, open(os.path.join(ROOT, 'src/main/lang/audio.json'), 'w', encoding='utf8'), indent=1, ensure_ascii=False)
    size = 0; missing = [k for k in keep if not os.path.exists(os.path.join(SND, k + '.ogg'))]
    for b, _, fs in os.walk(SND):
        for f in fs:
            p = os.path.join(b, f); k = os.path.relpath(p, SND)[:-4]
            if k not in keep and not a.only: os.remove(p)
            else: size += os.path.getsize(p)
    print(f'{len(events)} events, {len(jobs)} takes rendered in {time.time() - t0:.0f} s, {size / 1e6:.2f} MB, missing files: {missing[:8]}')
    comp = [n for n, o in CAT.items() if o.get('composed')]
    if comp: print('composed from their description:', ' '.join(comp))
if __name__ == '__main__': main()
