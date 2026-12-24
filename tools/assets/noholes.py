#!/usr/bin/env python3
"""Looks at every model from 74 sides and reports where the inside shows: faces that are missing or cut away leave the player looking through
the object. python3 tools/assets/noholes.py [item/ lobby/ ...]  (needs gcc)"""
import glob, json, math, os, subprocess, sys
import numpy as np
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from item_kit import FACES, rot_matrix, Box
from noflicker import ROOT, opaque, default_uv
def quads(m):
    for e in m['elements']:
        b = Box(e['from'], e['to'], None, None, '', False, ()); r = e.get('rotation'); R = None
        if r and r['angle']: R, o = rot_matrix(r['axis'], r['angle']), np.array(r['origin'], float)
        k = 1 / math.cos(math.radians(r['angle'])) if r and r.get('rescale') else 1
        for f, q in e['faces'].items():
            if not opaque(m, dict(q, uv=q.get('uv') or default_uv(f, e['from'], e['to']))): continue
            c = b.corners(f); n = np.array(FACES[f], float)
            if R is not None:
                s = np.array([1 if a == r['axis'] else k for a in 'xyz']); c = ((c - o) @ R.T) * s + o; n = R @ n
            yield np.concatenate([c.ravel(), n])
def scan(paths, size=220):
    exe = '/tmp/dm_holes'; subprocess.run(['gcc', '-O3', '-march=native', '-ffast-math', os.path.join(os.path.dirname(os.path.abspath(__file__)), 'holes.c'), '-o', exe, '-lm'], check=True)
    t = []
    for p in paths:
        m = json.load(open(p))
        if not m.get('elements'): continue
        q = list(quads(m)); t.append('%s %d' % (os.path.relpath(p, ROOT + '/models')[:-5], len(q))); t += [' '.join('%.5f' % v for v in x) for x in q]
    out = subprocess.run([exe, str(size)], input='\n'.join(t), text=True, capture_output=True, check=True).stdout
    return [(l.split()[0], float(l.split()[1]), int(l.split()[2]), int(l.split()[3])) for l in out.splitlines()]
if __name__ == '__main__':
    d = sys.argv[1:] or ['item/']; ps = [p for p in sorted(glob.glob(ROOT + '/models/**/*.json', recursive=True)) if any('/models/' + x in p for x in d)]
    r = sorted(scan(ps), key=lambda x: -x[1]); bad = [x for x in r if x[1] > .15]
    for x in bad: print('HOLE %-40s %6.2f%% of what is seen, worst view %d px (%d)' % x)
    print('%d models, %d with invisible sides' % (len(r), len(bad))); sys.exit(1 if bad else 0)
