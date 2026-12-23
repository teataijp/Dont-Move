#!/usr/bin/env python3
"""Listening reel from the finished files: python3 tools/assets/reel.py out.mp3. A staged scene, not a recording of the game."""
import os, sys, subprocess, numpy as np
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), 'audiolib'))
from studio import *
S = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../src/main/resources/assets/dontmove/sounds/')
def rd(n): return np.frombuffer(subprocess.run(['ffmpeg', '-v', 'error', '-i', S + n + '.ogg', '-f', 'f32le', '-ar', '44100', '-ac', '2', '-'], capture_output=True, check=True).stdout, '<f4').reshape(-1, 2).astype(float)
L = 150; out = np.zeros((N(L), 2)); r = np.random.default_rng(5)
def at(t, n, g=.6, pan=0., wall=0, room=.25):
    x = rd(n); m = x.mean(1)
    if wall: m = lp(m, wall)
    y = place(r, m, 'hall', room) if room else m; a = (pan + 1) * np.pi / 4; y = np.stack([y * np.cos(a), y * np.sin(a)], 1) * g; i = N(t); k = min(len(y), len(out) - i); out[i:i + k] += y[:k]
def bed(n, t0, t1, g, *pts):
    x = rd(n); k = N(t1 - t0); i = np.arange(k) % len(x); e = curve(k, *(pts or [(0, 0), (.05, 1), (.93, 1), (1, 0)])); out[N(t0):N(t0) + k] += x[i] * (e * g)[:, None]
v = lambda n, i: n + (f'_{i}' if i else '')
# 0-32 calm walk from the hall to engineering
bed('ambient/deck', 0, 92, .35); bed('ambient/atrium', 0, 20, .7); bed('ambient/engineering', 14, 60, .7); bed('ambient/medical', 56, 92, .5); bed('score/hollow', 0, 96, .5)
for i in range(22): at(1 + i * .56, v('step/tile', i % 8), .5, .12 * (-1) ** i)
for i in range(14): at(14 + i * .56, v('step/grate', i % 8), .5, .12 * (-1) ** i)
at(5, 'ship/groan', .7, -.6); at(12, 'ship/relay', .6, .7); at(19, 'ship/knock', .6, -.8); at(17, 'station/arc', .4, .7); at(24, 'task/lever', .6, .1); at(25.3, 'task/hum_up', .6); at(27.5, 'task/complete', .6)
# 32-60 something is wrong
bed('score/unease', 32, 96, .6, (0, 0), (.12, 1), (.9, 1), (1, 0)); at(33, 'ship/groan_2', .7, .6)
for i in range(6): at(37 + i * .9, v('alien/vent_move', i % 5), .5, -.8 + i * .28, 1800)
at(44, 'alien/vent_exit', .55, .8, 900); at(47, 'pa/chime', .5); at(48.7, 'pa/line_3', .5)
bed('score/dread', 46, 96, .7, (0, 0), (.2, 1), (.85, 1), (1, 0)); at(54, 'alien/breath', .6, .6); at(56, 'alien/skull_click', .6, .6); at(57.6, 'alien/listen', .7, .5)
for i in range(16): at(52 + i * 1.0 * .97, v('self/heart', i % 4), .45, 0, 0, 0)
# 60-84 seen
for k, t in (('start', 0), ('spine', .35), ('claws', .65), ('skull', .95), ('tail', 1.25)): at(61 + t, 'alien/morph_' + k, .7, .3)
at(63.2, 'score/sting_sight', .7, 0, 0, 0); bed('score/hunt', 63, 86, .75, (0, 0), (.06, 1), (.85, 1), (1, 0))
for i in range(9): at(65 + i * .5, v('alien/step', i % 5), .35 + i * .05, .5 - i * .06)
for i in range(30): at(64 + i * .62, v('self/heart', i % 4), .5, 0, 0, 0)
for i in range(10): at(64 + i * 1.7, v('self/breath_fear', i % 5), .35, 0, 0, 0)
at(70, 'weapon/shotgun_fire', .8); at(70.7, 'alien/hurt', .8, .2); at(71, 'weapon/shotgun_pump', .6); at(72.2, 'weapon/shotgun_fire_1', .8); at(72.5, 'self/tinnitus', .35, 0, 0, 0); at(74, 'alien/lunge_charge', .7, .2); at(74.35, 'alien/lunge_leap', .8, .1); at(74.9, 'alien/lunge_hit', .8)
at(76.5, 'alien/grab_reach', .7); at(77, 'alien/grab_catch', .8); at(77.05, 'score/sting_grab', .55, 0, 0, 0); at(79.5, 'alien/struggle', .7); at(80.6, 'alien/escape', .8); at(83, 'weapon/pistol_far', .6, -.7); at(84, 'weapon/shotgun_far', .6, -.7); at(87, 'score/sting_release', .6, 0, 0, 0)
# 96-116 last minute clock
bed('score/clock', 96, 113, .8, (0, 0), (.06, 1), (.95, 1), (1, 0)); bed('ambient/reactor', 95, 114, .7); at(99, 'station/klaxon', .4, -.5); at(103, 'station/steam', .5, .6); at(108, 'round/last_seconds', .6, 0, 0, 0)
# 114-149 parts: ship, jobs, lounge, then the predator's own layer
t = 114
for n in ('ship/whine', 'ship/hall_far', 'station/crusher', 'task/scan', 'task/valve', 'task/glass', 'lobby/pins', 'lobby/arcade_start', 'prop/metal_heavy_hit'):
    if os.path.exists(S + n + '.ogg'): at(t, n, .6); t += min(4, len(rd(n)) / FS + .35)
bed('score/prowl', 134, 150, .8, (0, 0), (.15, 1), (.75, 1), (1, 0)); at(138, 'alien/step', .4, 0, 700); at(139, 'alien/step_1', .4, 0, 700); at(142, 'alien/joint', .5)
p = np.max(np.abs(out)); k = .9; out = np.where(np.abs(out) > .6, np.sign(out) * (.6 + .33 * np.tanh((np.abs(out) - .6) / .33)), out); print('peak before limiting %.2f, parts end %.1f' % (p, t))
subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 'f32le', '-ar', '44100', '-ac', '2', '-i', '-', '-b:a', '192k', sys.argv[1]], input=out.astype('<f4').tobytes(), check=True)
