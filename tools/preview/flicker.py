import re, sys, collections
O = sys.argv[1]; box = [float(v) for v in sys.argv[2].split(',')] if len(sys.argv) > 2 else None
runs = []
for c in (157, 1033, 3391):
    r = collections.defaultdict(float)
    for l in open('%s/flicker.%d' % (O, c)):
        a, p, q = l.rstrip('\n').split(' | '); area, kind = a.split(); r[(kind, *sorted((p, q)))] += float(area)
    runs.append(r)
n = collections.Counter(k for r in runs for k in r); bad = {k: max(r.get(k, 0) for r in runs) for k, v in n.items() if v >= 2}
if box:
    def near(k): return any(box[0] <= float(m[1]) <= box[2] and box[1] <= float(m[3]) <= box[3] for m in re.finditer(r'@(-?\d+),(-?\d+),(-?\d+)', k[1] + ' ' + k[2]))
    bad = {k: v for k, v in bad.items() if near(k)}
strip = lambda s: re.sub(r'\[.*?\]', '', s.split('@')[0]); g = collections.defaultdict(list)
for k, v in bad.items(): g[(k[0], strip(k[1]), strip(k[2]))].append((v, k))
for k, l in sorted(g.items(), key=lambda t: -len(t[1])): l.sort(reverse=True); print('FLICKER %4d x %s: %s / %s   e.g. %s  %s  area %.3f' % (len(l), k[0], k[1], k[2], l[0][1][1], l[0][1][2], l[0][0]))
print(len(bad), 'overlapping surfaces')
