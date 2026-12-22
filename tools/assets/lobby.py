#!/usr/bin/env python3
"""Shuttle art: 64x64 textures, models, block states, item models, loaded by LobbyContent. Deterministic; run from anywhere."""
import itertools, json, math, os, shutil
import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src', 'main', 'resources', 'assets', 'dontmove')
N = 64
T = {}
yy, xx = np.mgrid[0:N, 0:N].astype(float)

# ---------------------------------------------------------------- texture helpers
def rgb(h): return np.array([(h >> 16) & 255, (h >> 8) & 255, h & 255], float)
def noise(seed, cell, amp):
    """Tileable value noise."""
    r = np.random.RandomState(seed); g = r.rand(cell, cell) * 2 - 1
    u = np.arange(N) * cell / N; i = u.astype(int); f = u - i; f = f * f * (3 - 2 * f); j = (i + 1) % cell
    a = g[np.ix_(i, i)] * (1 - f)[None] + g[np.ix_(i, j)] * f[None]; b = g[np.ix_(j, i)] * (1 - f)[None] + g[np.ix_(j, j)] * f[None]
    return (a * (1 - f)[:, None] + b * f[:, None]) * amp
def base(color, seed, grain=3, cloud=4): return rgb(color)[None, None] + (noise(seed, 8, cloud) + noise(seed + 1, 32, grain) + noise(seed + 2, 64, grain * .5))[..., None]
def rect(a, x0, y0, x1, y1, color, mix=1.0): a[y0:y1, x0:x1] = a[y0:y1, x0:x1] * (1 - mix) + rgb(color) * mix
def shade(a, x0, y0, x1, y1, d): a[y0:y1, x0:x1] += d
def bevel(a, x0, y0, x1, y1, hi=16, lo=-20, w=1):
    shade(a, x0, y0, x1, y0 + w, hi); shade(a, x0, y0, x0 + w, y1, hi * .6); shade(a, x0, y1 - w, x1, y1, lo); shade(a, x1 - w, y0, x1, y1, lo * .7)
def strip(a, x0, y0, x1, y1, color, axis):
    """Recessed lamp with a hot centre."""
    rect(a, x0 - 1 if axis else x0, y0 if axis else y0 - 1, x1 + 1 if axis else x1, y1 if axis else y1 + 1, 0x4A4238, .8)
    n = (x1 - x0) if axis else (y1 - y0)
    for i in range(n):
        k = 1 - abs((i + .5) / n * 2 - 1); c = rgb(color) * (.82 + .1 * k) + 255 * (.12 + .16 * k) * np.array([1, 1, 1])
        if axis: a[y0:y1, x0 + i] = c
        else: a[y0 + i, x0:x1] = c
def put(name, a, alpha=None):
    a = np.clip(a, 0, 255); al = np.full((N, N), 255.) if alpha is None else np.clip(alpha, 0, 255)
    T[name] = Image.fromarray(np.dstack([a, al]).round().astype(np.uint8), 'RGBA')

IVORY, IVORY_D, BRASS, WALNUT, CYAN, WARM, DARK = 0xE4DBC9, 0xCFC4AF, 0xC79A4B, 0x6E4630, 0x4FDDE6, 0xFFDFA6, 0x24262E

def wood(color, seed, planks, axis=0, gap=-34):
    a = base(color, seed, 2, 5); w = N // planks; r = np.random.RandomState(seed)
    for p in range(planks):
        o = r.rand() * 40; tone = r.randint(-9, 10); warp = noise(seed + 9 + p, 4, 3.5)
        g = np.sin((xx * 1.0 + warp) * .9 + o) * 3.4 + np.sin((xx + warp * 1.6) * .37 + o * 2) * 5 + noise(seed + p, 16, 3)
        a[:, p * w:(p + 1) * w] += (g[:, p * w:(p + 1) * w] + tone)[..., None] * np.array([1, .86, .7])
        shade(a, p * w, 0, p * w + 1, N, gap * .7); shade(a, p * w + 1, 0, p * w + 2, N, 7)
    return a if axis == 0 else a.transpose(1, 0, 2)

def textures():
    a = base(IVORY, 1, 2, 3); bevel(a, 0, 0, 64, 64, 9, -20); shade(a, 0, 31, 64, 32, -16); shade(a, 0, 32, 64, 33, 8); shade(a, 31, 33, 32, 64, -14); shade(a, 32, 33, 33, 64, 7); put('ivory', a)
    a = base(IVORY, 5, 2, 3)
    for x in range(0, 64, 16): shade(a, x, 0, x + 2, 64, -22); shade(a, x + 2, 0, x + 4, 64, 10); shade(a, x + 13, 0, x + 16, 64, -8)
    rect(a, 0, 2, 64, 5, BRASS); shade(a, 0, 2, 64, 3, 35); shade(a, 0, 5, 64, 6, -30); put('ivory_rib', a)
    a = base(IVORY, 7, 2, 3); rect(a, 0, 44, 64, 64, 0x4B3527); a[44:64] += (noise(3, 16, 5))[44:64, :, None]; rect(a, 0, 41, 64, 44, BRASS); shade(a, 0, 41, 64, 42, 38); shade(a, 0, 44, 64, 46, -18); bevel(a, 0, 0, 64, 41, 9, -8); shade(a, 0, 62, 64, 64, -16); put('ivory_base', a)
    a = base(IVORY, 9, 2, 3); bevel(a, 0, 0, 64, 64, 8, -14); shade(a, 20, 0, 22, 64, -18); shade(a, 42, 0, 44, 64, -18); strip(a, 27, 0, 37, 64, WARM, 1); rect(a, 24, 0, 26, 64, BRASS); rect(a, 38, 0, 40, 64, BRASS); put('ivory_light', a)
    put('walnut', wood(WALNUT, 20, 4))
    a = wood(WALNUT, 24, 2); bevel(a, 0, 0, 64, 64, 14, -30, 2); rect(a, 7, 7, 57, 57, 0x4A2E20, .35); bevel(a, 7, 7, 57, 57, -26, 20, 1); rect(a, 10, 10, 54, 11, BRASS); rect(a, 10, 53, 54, 54, BRASS); rect(a, 10, 10, 11, 54, BRASS); rect(a, 53, 10, 54, 54, BRASS); put('walnut_frame', a)
    a = wood(WALNUT, 24, 2); rect(a, 0, 20, 64, 44, 0x2A1C16); rect(a, 0, 20, 64, 22, BRASS); rect(a, 0, 42, 64, 44, BRASS); strip(a, 0, 27, 64, 37, CYAN, 0); put('walnut_neon', a)
    a = np.zeros((N, N, 3)); v = wood(0x93684A, 30, 4, 0, -16); h = wood(0x8A6044, 34, 4, 1, -16)
    a[:] = v; a[:32, 32:] = h[:32, 32:]; a[32:, :32] = h[32:, :32]
    for i in (0, 32): shade(a, i, 0, i + 1, 64, -14); shade(a, 0, i, 64, i + 1, -14)
    put('parquet', a)
    def stone(seed):
        s = base(0xD6CCB9, seed, 2, 6); v = np.abs(np.sin((xx + yy * .6 + noise(seed + 4, 4, 16)) * math.pi / 32)); s -= (np.clip(.09 - v, 0, 1) * 120)[..., None]; return s
    a = stone(40); bevel(a, 0, 0, 64, 64, 12, -22); put('stone', a)
    a = base(0x3B5A62, 43, 3, 8); a += (np.clip(.08 - np.abs(np.sin((xx * .7 - yy + noise(44, 4, 14)) * math.pi / 32)), 0, 1) * 150)[..., None]; bevel(a, 0, 0, 64, 64, 9, -12); put('stone_inlay', a)
    a = stone(46); bevel(a, 0, 0, 64, 64, 10, -20); m = np.maximum(np.abs(xx - 31.5), np.abs(yy - 31.5)); a[m < 23] = rgb(0x8C6B3C); a[m < 21] = rgb(0x9FF3F5) * .82; a[m < 17] = rgb(0xCFFCFA) * .97; put('stone_glow', a)
    r = np.random.RandomState(50); weave = ((xx.astype(int) // 2 + yy.astype(int) // 2) % 2) * 7.0
    a = base(0x1F5F66, 50, 4, 7) + weave[..., None] + (r.rand(N, N) * 9)[..., None]; d = (np.abs((xx % 32) - 15.5) + np.abs((yy % 32) - 15.5)); a[(d > 11) & (d < 13)] += np.array([34, 40, 26]); put('carpet', a)
    a = base(0x123E46, 53, 4, 7) + weave[..., None]; d = np.abs((xx % 16) - 7.5) + np.abs((yy % 16) - 7.5); a[d < 2.5] = rgb(BRASS) * .9; put('carpet_trim', a)
    a = base(IVORY, 13, 2, 3); bevel(a, 0, 0, 64, 64, 8, -14); strip(a, 0, 27, 64, 39, WARM, 0); rect(a, 0, 22, 64, 24, BRASS); rect(a, 0, 42, 64, 44, BRASS); put('ivory_sill', a)
    a = base(0xEAE3D4, 56, 2, 2); shade(a, 0, 0, 64, 1, -18); shade(a, 0, 0, 1, 64, -18); shade(a, 32, 0, 33, 64, -9); put('ceiling', a)
    a = base(0xFFE9BF, 58, 0, 2) + (np.clip(1 - np.hypot(xx - 31.5, yy - 31.5) / 46, 0, 1) * 34)[..., None]; bevel(a, 0, 0, 64, 64, -34, -46, 2); shade(a, 31, 0, 33, 64, -20); put('light', a)
    a = base(0x9DF1F4, 59, 0, 3) + (np.clip(1 - np.hypot(xx - 31.5, yy - 31.5) / 40, 0, 1) * 40)[..., None]; bevel(a, 0, 0, 64, 64, -40, -60, 3); put('light_cyan', a)
    # exterior
    a = base(0xDAD8D2, 60, 2, 4); bevel(a, 0, 0, 64, 64, 10, -26); shade(a, 0, 21, 64, 22, -20); shade(a, 40, 22, 41, 64, -20); shade(a, 41, 22, 42, 64, 8)
    for x, y in ((4, 4), (59, 4), (4, 59), (59, 59), (4, 26), (36, 26), (45, 26), (59, 26)): rect(a, x, y, x + 2, y + 2, 0x8C8A86)
    put('hull', a)
    a = base(0x2B2E37, 63, 3, 5); bevel(a, 0, 0, 64, 64, 16, -16); shade(a, 0, 32, 64, 33, -14); shade(a, 32, 0, 33, 32, -14); shade(a, 16, 33, 17, 64, -14); put('hull_dark', a)
    a = base(0xDAD8D2, 60, 2, 4); rect(a, 0, 18, 64, 46, BRASS); a[18:46] += noise(66, 32, 6)[18:46, :, None]; shade(a, 0, 18, 64, 20, 34); shade(a, 0, 44, 64, 46, -36); rect(a, 0, 30, 64, 34, 0x2B2E37); bevel(a, 0, 0, 64, 64, 8, -20); put('hull_stripe', a)
    a = base(0x23262E, 68, 2, 3)
    for y in range(4, 60, 8): rect(a, 4, y, 60, y + 4, 0x0E1015); shade(a, 4, y + 4, 60, y + 5, 40)
    bevel(a, 0, 0, 64, 64, 18, -16, 2); put('hull_grille', a)
    d = np.hypot(xx - 31.5, yy - 31.5); a = base(0x57E4F2, 70, 3, 10) + (np.clip(1 - d / 34, 0, 1) * 130)[..., None]; a[(d.astype(int) % 9) == 0] -= 24; put('engine', a)
    a = base(0x2B2E37, 72, 2, 4); strip(a, 0, 26, 64, 38, 0x8FEFF5, 0); bevel(a, 0, 0, 64, 64, 14, -14); put('hull_light', a)
    # sport
    a = wood(0xC98A4E, 80, 4); put('court', a)
    a = wood(0x2B7F88, 84, 4); put('court_key', a)
    a = wood(0xD9AE72, 88, 8, 0, -22); a += 6; put('lane', a)
    b = a.copy(); w = np.abs(xx - 31.5); b[(yy > 14) & (yy < 50) & (w < (yy - 14) * .42) & ~((yy > 38) & (w < (yy - 38) * .9))] = rgb(0x7A3E28); put('lane_arrow', b)
    b = a.copy(); rect(b, 0, 24, 64, 40, 0x2A2A33); rect(b, 0, 23, 64, 24, BRASS); rect(b, 0, 40, 64, 41, BRASS); put('lane_foul', b)
    a = base(0x4A5160, 90, 4, 5)
    for i in range(0, 64, 16):
        for j in range(0, 64, 16):
            p = 8 - np.maximum(np.abs(xx - i - 7.5), np.abs(yy - j - 7.5)); m = p > 0; q = ((yy - j < xx - i) * 2 - 1) * 5.0; a[m] += (p[m] * 2.2 - 6 + q[m] * (1 if (i + j) % 32 else -1))[..., None]
    put('foam', a)
    # glass
    a = np.zeros((N, N, 3)) + rgb(0xBFE8F0); al = np.full((N, N), 20.); edge = np.minimum(np.minimum(xx, 63 - xx), np.minimum(yy, 63 - yy)); al[edge < 1] = 44
    g = (xx + yy * .5) % 64; al[(g > 20) & (g < 25)] = 34; al[(g > 28) & (g < 30)] = 30; put('glass', a, al)
    a = np.zeros((N, N, 3)) + rgb(0xD5F3F4); al = np.full((N, N), 62.) + noise(95, 32, 5); al[(xx + yy) % 32 < 2] += 14; put('frost', a, al)
    a = np.zeros((N, N, 3)) + rgb(0xE6F7FA); al = np.full((N, N), 16.); g = (xx * .8 + yy) % 64; al[(g > 14) & (g < 24)] = 40; al[(g > 28) & (g < 31)] = 34; put('mirror', a, al)
    # plants
    def leaves(cols, seed):
        r = np.random.RandomState(seed); a = np.zeros((N, N, 3)) + rgb(cols[0])
        for _ in range(230):
            x, y, s = r.randint(64), r.randint(64), r.randint(3, 7); c = rgb(cols[r.randint(1, len(cols))]) + r.randint(-9, 10)
            for dy in range(s):
                for dx in range(s):
                    if dx + dy < s + 1: a[(y + dy) % 64, (x + dx) % 64] = c + (10 if dy == 0 else 0) - (12 if dx + dy == s else 0)
        return a
    put('foliage', leaves([0x23462A, 0x3C7A3A, 0x4C9244, 0x5DA64E, 0x336B38], 100)); put('blossom', leaves([0x6A2C63, 0xC056A8, 0xD978BE, 0xE99AD0, 0x3C7A3A, 0xA8468F], 103))
    a = base(0x3B2A20, 106, 6, 8); put('soil', a)
    a = wood(0x6B4A33, 107, 4); a += noise(108, 16, 9)[..., None]; put('bark', a)
    # plain materials
    for n, c, s, g in (('brass', BRASS, 110, 4), ('steel', 0x9BA3AD, 112, 3), ('black', 0x1C1E25, 114, 2), ('rubber', 0x2C2E35, 116, 5), ('white', 0xEDE8DD, 118, 2), ('red', 0xC7463C, 120, 3), ('cue', 0xC69156, 122, 4), ('screen', 0x0B1420, 124, 1), ('orange', 0xE08A3C, 126, 3), ('teal', 0x2A8A92, 128, 3)):
        a = base(c, s, g, 4); shade(a, 0, 0, 64, 1, 12); shade(a, 0, 63, 64, 64, -14)
        if n in ('brass', 'steel'): a += (noise(s + 5, 64, 6)[:1, :] * 1.0).T.repeat(64, 1)[..., None] * .8
        put(n, a)
    r = np.random.RandomState(130); a = base(0xDCD2BF, 130, 3, 5) + weave[..., None] * .7; shade(a, 0, 31, 64, 33, -14); put('fabric', a)
    a = base(0x2D7C84, 133, 3, 6) + weave[..., None] * .8; put('cushion', a)
    a = base(0xFFE7B4, 136, 1, 4) + (np.clip(1 - d / 40, 0, 1) * 22)[..., None]
    for i in (0, 21, 42, 62): rect(a, i, 0, i + 2, 64, 0x6B4A33); rect(a, 0, i, 64, i + 2, 0x6B4A33)
    put('lantern', a)
    a = base(IVORY, 140, 2, 4); bevel(a, 0, 0, 64, 64, 10, -18); strip(a, 0, 26, 64, 34, CYAN, 0); rect(a, 0, 58, 64, 64, 0x4B3527); rect(a, 0, 56, 64, 58, BRASS); put('planter', a)
    a = base(0x1D6B4F, 143, 3, 4) + (np.random.RandomState(143).rand(N, N) * 7)[..., None]; put('felt', a)
    # balls and pins
    a = base(0xD2722E, 150, 7, 5); a[(xx.astype(int) % 4 == 0) & (yy.astype(int) % 4 == 0)] -= 16
    for m in (np.abs(xx - 31.5) < 1.6, np.abs(yy - 31.5) < 1.6, np.abs(np.hypot(xx + 14, yy - 31.5) - 32) < 1.6, np.abs(np.hypot(xx - 77, yy - 31.5) - 32) < 1.6): a[m] = rgb(0x2A1B14)
    put('basketball', a)
    a = base(0x2B2760, 153, 4, 22) + (noise(155, 4, 34))[..., None] * np.array([.7, .5, 1.3]); a += (np.clip(1 - np.hypot(xx - 20, yy - 18) / 15, 0, 1) * 70)[..., None]; put('bowling_ball', a)
    b = a.copy()
    for x, y in ((26, 26), (37, 26), (31, 38)): b[np.hypot(xx - x, yy - y) < 3.6] = rgb(0x0C0B16)
    put('bowling_holes', b)
    a = base(0xF1ECE1, 157, 1, 3); shade(a, 0, 0, 64, 2, 8); put('pin', a)
    a = base(0xF1ECE1, 157, 1, 3); rect(a, 0, 12, 64, 26, 0xC7463C); rect(a, 0, 38, 64, 52, 0xC7463C); put('pin_band', a)
    a = np.zeros((N, N, 3)) + rgb(0xF4F1E8); al = np.zeros((N, N)); al[((xx + yy).astype(int) % 16 < 3) | ((xx - yy).astype(int) % 16 < 3)] = 255; put('net', a, al)
    a = np.zeros((N, N, 3)) + rgb(0xE8F6F6); put('board_glass', a - 14 + noise(160, 8, 3)[..., None])
    COL = [0xF4EFE2, 0xE8B93A, 0x2F62C9, 0xD23B3B, 0x7048B8, 0xE57A2C, 0x2C9C63, 0x8E2F3A, 0x1B1D24] + [0xE8B93A, 0x2F62C9, 0xD23B3B, 0x7048B8, 0xE57A2C, 0x2C9C63, 0x8E2F3A]
    for i, c in enumerate(COL):
        a = base(c, 170 + i, 1, 3)
        if i > 8: rect(a, 0, 0, 64, 15, 0xF4EFE2); rect(a, 0, 49, 64, 64, 0xF4EFE2)
        if i: a[np.hypot(xx - 31.5, yy - 31.5) < 11] = rgb(0xF4EFE2); rect(a, 29, 25, 34, 39, 0x1B1D24)
        a += (np.clip(1 - np.hypot(xx - 18, yy - 14) / 9, 0, 1) * 60)[..., None]; put('pool_%d' % i, a)
    a = base(0xA8352F, 190, 4, 6); shade(a, 0, 0, 2, 64, -24); shade(a, 31, 0, 33, 64, -20); rect(a, 0, 28, 64, 36, 0xE4DBC9); shade(a, 0, 36, 64, 37, -30); put('bag', a)
    a = base(0xF1ECE1, 193, 1, 2); q = np.hypot(xx - 31.5, yy - 31.5)
    for rad, c in ((31, 0xC7463C), (25, 0xF1ECE1), (19, 0xC7463C), (13, 0xF1ECE1), (7, 0xE9B95C)): a[q < rad] = rgb(c)
    al = np.where(q < 31.5, 255., 0.); put('target', a, al)
    # machine skins
    art = {0: (0x3A1F4F, 0xFF6FA8, 0x5FE8F0), 1: (0x173B33, 0x62F09A, 0xE9B95C), 2: (0x46260F, 0xFFB25C, 0x5FE8F0)}
    for k, (bg, c1, c2) in art.items():
        a = base(bg, 200 + k, 2, 6)
        for i in range(-64, 64, 22): m = ((xx - yy - i) % 64) < 5; a[m & (yy > 6) & (yy < 58)] = rgb(c1) * .85; m = ((xx - yy - i - 8) % 64) < 2; a[m & (yy > 6) & (yy < 58)] = rgb(c2) * .85
        rect(a, 0, 0, 64, 3, c1); rect(a, 0, 61, 64, 64, c1); put('cabinet_%d' % k, a)
    for k, (bg, c1) in enumerate(((0x1C5E72, 0x5FE8F0), (0x8A6424, 0xE9B95C), (0x8C4A66, 0xFF9FC4))):
        a = base(bg, 210 + k, 2, 7); w = np.sin(xx / 64 * 2 * math.pi) * 6
        for i in range(4): a[np.abs(yy - 14 - i * 13 - w) < 2.4] = rgb(c1) * .9
        bevel(a, 0, 0, 64, 64, 16, -22, 2); put('vend_%d' % k, a)
    a = base(0x3C424E, 220, 2, 4); bevel(a, 0, 0, 64, 64, 14, -18, 2); rect(a, 8, 8, 56, 10, CYAN, .8); put('console', a)
    for n, c, l in (('fizz', 0x3BC3D0, 0xF1ECE1), ('crisps', 0xE2A63C, 0x8A3A2A), ('mochi', 0xF6C3D6, 0xFFF3F6)):
        a = base(c, 230, 2, 4); rect(a, 0, 22, 64, 42, l); d2 = np.hypot(xx - 31.5, yy - 31.5); a[d2 < 8] = rgb(c) * .7; put('snack_' + n, a)

# ---------------------------------------------------------------- model helpers
FACES = ('down', 'up', 'north', 'south', 'west', 'east')
class M:
    """A JSON model from axis aligned boxes in 1/16 units. Large boxes are cut on the block grid so textures keep 64 px per block."""
    def __init__(s, particle='ivory', render=None): s.e = []; s.tex = {'particle': 'dontmove:block/lobby/' + particle}; s.render = render; s.display = None
    def key(s, t): s.tex[t] = 'dontmove:block/lobby/' + t; return '#' + t
    def box(s, x0, y0, z0, x1, y1, z1, tex, fit=False, rot=None, skip=(), **over):
        assert min(x0, y0, z0) >= -16 and max(x1, y1, z1) <= 32 and x0 < x1 and y0 < y1 and z0 < z1, (x0, y0, z0, x1, y1, z1)  # the game refuses anything larger
        """tex for all faces; over: up=..., side=..., ends=... names; fit stretches the whole texture over each face."""
        def cuts(a, b):
            if fit or rot: return [(a, b)]
            c = [a] + [g for g in range(-16, 33, 16) if a < g < b] + [b]; return list(zip(c, c[1:]))
        for ax, bx in cuts(x0, x1):
            for ay, by in cuts(y0, y1):
                for az, bz in cuts(z0, z1):
                    f = {}
                    for n in FACES:
                        if n in skip: continue
                        inner = {'west': ax > x0, 'east': bx < x1, 'down': ay > y0, 'up': by < y1, 'north': az > z0, 'south': bz < z1}[n]
                        if inner: continue
                        t = over.get(n) or (over.get('side') if n not in ('up', 'down') else over.get('ends')) or tex
                        if t is None: continue
                        ox, oy, oz = math.floor(ax / 16) * 16, math.floor(ay / 16) * 16, math.floor(az / 16) * 16
                        X0, X1, Y0, Y1, Z0, Z1 = ax - ox, bx - ox, ay - oy, by - oy, az - oz, bz - oz
                        uv = {'down': (X0, 16 - Z1, X1, 16 - Z0), 'up': (X0, Z0, X1, Z1), 'north': (16 - X1, 16 - Y1, 16 - X0, 16 - Y0), 'south': (X0, 16 - Y1, X1, 16 - Y0), 'west': (Z0, 16 - Y1, Z1, 16 - Y0), 'east': (16 - Z1, 16 - Y1, 16 - Z0, 16 - Y0)}[n]
                        if fit or min(uv) < 0 or max(uv) > 16: uv = (0, 0, 16, 16)
                        f[n] = {'uv': [round(u, 3) for u in uv], 'texture': s.key(t)}
                    el = {'from': [round(v, 3) for v in (ax, ay, az)], 'to': [round(v, 3) for v in (bx, by, bz)], 'faces': f}
                    if rot: el['rotation'] = rot
                    if f: s.e.append(el)
        return s
    def json(s):
        o = {'textures': s.tex, 'elements': s.e}
        if s.render: o['render_type'] = 'minecraft:' + s.render
        if s.display: o['display'] = s.display
        return o
def ball(tex, cap=None, d=16):
    """Rounded voxel ball filling d units around the block centre; the whole texture on every side."""
    m = M(tex); c = 8; r = d / 2
    for shape in ((1, .36, .36), (.91, .5, .34), (.74, .74, .3), (.8, .58, .5), (.63, .63, .63)):
        for p in sorted(set(itertools.permutations(shape))):
            lo = [c - q * r for q in p]; hi = [c + q * r for q in p]
            f = {}
            for n in FACES:
                axes = {'down': (0, 2, 1), 'up': (0, 2, 1), 'north': (0, 1, 2), 'south': (0, 1, 2), 'west': (2, 1, 0), 'east': (2, 1, 0)}[n]
                U = (hi[axes[0]] - lo[axes[0]]) / 2 / r * 8; V = (hi[axes[1]] - lo[axes[1]]) / 2 / r * 8
                f[n] = {'uv': [round(8 - U, 3), round(8 - V, 3), round(8 + U, 3), round(8 + V, 3)], 'texture': m.key(cap if cap and n == 'up' else tex)}
            m.e.append({'from': [round(v, 3) for v in lo], 'to': [round(v, 3) for v in hi], 'faces': f})
    return m

def dump(path, o):
    p = os.path.join(ROOT, path); os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, 'w') as f: json.dump(o, f, separators=(',', ':'))
def model(name, m): dump('models/block/shuttle_%s.json' % name, m.json() if isinstance(m, M) else m)
def prop(name, m): dump('models/lobby/%s.json' % name, m.json())
ROT = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
def facing(name, models=None): dump('blockstates/shuttle_%s.json' % name, {'variants': {'facing=%s' % d: dict({'model': 'dontmove:block/shuttle_' + name}, **({'y': r} if r else {})) for d, r in ROT.items()}})

def cube(name, tex=None, side=None, end=None):
    tex = tex or name; t = lambda n: 'dontmove:block/lobby/' + n
    model(name, {'parent': 'minecraft:block/cube', 'textures': dict({f: t(end if end and f in ('up', 'down') else tex) for f in FACES}, particle=t(tex))})
    dump('blockstates/shuttle_%s.json' % name, {'variants': {'': {'model': 'dontmove:block/shuttle_' + name}}})

def models():
    for n in ('ivory', 'walnut', 'walnut_frame', 'walnut_neon', 'parquet', 'stone', 'stone_inlay', 'stone_glow', 'carpet', 'carpet_trim', 'ceiling', 'light', 'light_cyan', 'hull', 'hull_dark', 'hull_stripe', 'hull_grille', 'engine', 'hull_light', 'court', 'court_key', 'lane_arrow', 'lane_foul', 'foam', 'foliage', 'blossom'): cube(n)
    cube('lane_wood', 'lane')
    for n in ('ivory_rib', 'ivory_base', 'ivory_light', 'ivory_sill'): cube(n, end='ivory')
    model('glass', {'parent': 'minecraft:block/cube_all', 'render_type': 'minecraft:translucent', 'textures': {'all': 'dontmove:block/lobby/glass'}}); dump('blockstates/shuttle_glass.json', {'variants': {'': {'model': 'dontmove:block/shuttle_glass'}}})
    # stairs: walnut treads with a brass nosing and a lit riser line
    def stair(kind):
        m = M('walnut'); m.box(0, 0, 0, 16, 8, 16, 'walnut'); m.box(0, 7, 15.9, 16, 8, 16.1, 'brass')
        if kind != 'outer': m.box(0 if kind == 'straight' else 0, 8, 0, 16, 16, 8, 'walnut'); m.box(0, 15, 7.9, 16, 16, 8.1, 'brass'); m.box(1, 12.6, 8, 15, 13.4, 8.12, 'light')
        else: m.box(8, 8, 0, 16, 16, 8, 'walnut')
        if kind == 'inner': m.box(8, 8, 8, 16, 16, 16, 'walnut')
        return m
    model('stairs', stair('straight')); model('stairs_inner', stair('inner')); model('stairs_outer', stair('outer'))
    v = {}
    for d, r in ROT.items():
        for h in ('bottom', 'top'):
            for sh in ('straight', 'inner_left', 'inner_right', 'outer_left', 'outer_right'):
                y = (r - (90 if sh.endswith('left') else 0)) % 360; e = {'model': 'dontmove:block/shuttle_stairs' + ('' if sh == 'straight' else '_' + sh.split('_')[0]), 'uvlock': False}
                if sh == 'straight': y = r
                if h == 'top': e['x'] = 180; y = (y + 180) % 360
                if y: e['y'] = y
                v['facing=%s,half=%s,shape=%s' % (d, h, sh)] = e
    dump('blockstates/shuttle_stairs.json', {'variants': v})
    # railing: frosted pane under a brass handrail
    post = M('frost', 'translucent').box(7, 0, 7, 9, 16, 9, 'brass'); side = M('frost', 'translucent').box(7.4, 2, 0, 8.6, 14, 7, 'frost', skip=('north', 'south')).box(6.8, 14, 0, 9.2, 16, 7, 'brass').box(7.2, 0, 0, 8.8, 1.4, 7, 'brass')
    model('rail_post', post); model('rail_side', side)
    dump('blockstates/shuttle_rail.json', {'multipart': [{'apply': {'model': 'dontmove:block/shuttle_rail_post'}}] + [{'when': {d: 'true'}, 'apply': dict({'model': 'dontmove:block/shuttle_rail_side'}, **({'y': r} if r else {}))} for d, r in ROT.items()]})
    # sloping banister for the stairs, rising toward the north
    e = {'origin': [8, 8, 8], 'axis': 'x', 'angle': 45}
    m = M('frost', 'translucent').box(6.8, 13.2, -3.4, 9.2, 15.2, 19.4, 'brass', rot=e).box(7.4, 3, -3.4, 8.6, 13.2, 19.4, 'frost', rot=e, skip=('north', 'south')).box(7, 0, 7, 9, 18, 9, 'brass'); model('banister', m); facing('banister')
    # sofa
    for l in (0, 1):
        for r in (0, 1):
            m = M('fabric'); m.box(0, 1.5, 1, 16, 6, 16, 'fabric'); m.box(0, 0, 2, 16, 1.5, 15, 'brass'); m.box(.3, 6, .4, 15.7, 8, 11, 'fabric'); m.box(0, 6, 11, 16, 16, 16, 'fabric'); m.box(1, 8, 9.6, 15, 14.6, 11, 'cushion' if (l + r) % 2 else 'fabric')
            if l: m.box(13, 6, 0, 16, 12, 11, 'fabric'); m.box(12.8, 12, 0, 16, 12.6, 11, 'walnut')
            if r: m.box(0, 6, 0, 3, 12, 11, 'fabric'); m.box(0, 12, 0, 3.2, 12.6, 11, 'walnut')
            model('sofa_%d%d' % (l, r), m)
    dump('blockstates/shuttle_sofa.json', {'variants': {'facing=%s,left=%s,right=%s' % (d, str(bool(l)).lower(), str(bool(r)).lower()): dict({'model': 'dontmove:block/shuttle_sofa_%d%d' % (l, r)}, **({'y': y} if y else {})) for d, y in ROT.items() for l in (0, 1) for r in (0, 1)}})
    def shaped(n, m): model(n, m); facing(n)
    tbl = lambda: M('walnut').box(0, 5, 0, 16, 7, 16, 'walnut').box(-.05, 5.6, -.05, 16.05, 6.2, 16.05, 'brass', skip=('up', 'down')).box(2, 0, 2, 14, 5, 14, 'ivory').box(3, 0, 3, 13, .8, 13, 'brass')
    shaped('table', tbl().box(3, 7, 9, 8, 7.8, 13, 'teal').box(10, 7, 4, 12.5, 9.5, 6.5, 'white'))
    shaped('lamp_table', tbl().box(4.5, 7, 4.5, 11.5, 8, 11.5, 'walnut').box(5, 8, 5, 11, 15, 11, 'lantern', fit=True).box(4.5, 15, 4.5, 11.5, 16, 11.5, 'walnut'))
    def leaves(m, y, seed, bloom):
        r = np.random.RandomState(seed)
        for i in range(9):
            x, z, h, w = r.uniform(1, 11), r.uniform(1, 11), r.uniform(3, 9), r.uniform(3, 5); m.box(x, y, z, x + w, y + h, z + w, 'blossom' if bloom and i % 3 == 0 else 'foliage')
        return m
    shaped('planter', leaves(M('planter').box(1, 0, 1, 15, 13, 15, 'planter', ends='soil').box(0, 12, 0, 16, 14, 2, 'ivory').box(0, 12, 14, 16, 14, 16, 'ivory').box(0, 12, 2, 2, 14, 14, 'ivory').box(14, 12, 2, 16, 14, 14, 'ivory'), 13, 5, True))
    shaped('planter_tall', M('planter').box(0, 0, 0, 16, 14, 16, 'planter', ends='soil').box(0, 14, 0, 16, 16, 2, 'ivory').box(0, 14, 14, 16, 16, 16, 'ivory').box(0, 14, 2, 2, 16, 14, 'ivory').box(14, 14, 2, 16, 16, 14, 'ivory').box(6, 14, 6, 10, 32, 10, 'bark').box(9, 22, 7, 14, 24, 9, 'bark').box(3, 25, 7, 7, 27, 9, 'bark'))
    shaped('bench', M('walnut').box(0, 5, 1, 16, 8, 15, 'cushion').box(0, 3.4, .6, 16, 5, 15.4, 'walnut').box(1, 0, 3, 15, 3.4, 13, 'ivory').box(0, 4.4, .4, 16, 5, .6, 'brass'))
    shaped('sconce', M('lantern').box(5.5, 4, 10, 10.5, 13, 15, 'lantern', fit=True).box(5, 13, 9.5, 11, 14, 16, 'walnut').box(5, 3, 9.5, 11, 4, 16, 'walnut').box(7, 5, 15, 9, 12, 16, 'brass'))
    shaped('pendant', M('lantern').box(4, 2, 4, 12, 9, 12, 'lantern', fit=True).box(3, 9, 3, 13, 10.4, 13, 'walnut').box(3, 1, 3, 13, 2, 13, 'walnut').box(7.4, 10.4, 7.4, 8.6, 16, 8.6, 'brass'))
    shaped('stool', M('cushion').box(3, 8.5, 3, 13, 11, 13, 'cushion').box(2.8, 7.7, 2.8, 13.2, 8.5, 13.2, 'brass').box(7, 1, 7, 9, 7.7, 9, 'steel').box(4, 0, 4, 12, 1, 12, 'steel'))
    shaped('plinth', M('ivory').box(0, 0, 0, 16, 14, 16, 'planter', ends='ivory').box(0, 14, 0, 16, 16, 16, 'black', up='light_cyan'))
    shaped('gutter', M('rubber').box(0, 0, 0, 16, 8, 16, 'rubber').box(0, 8, 0, 1.4, 15.9, 16, 'walnut').box(14.6, 8, 0, 16, 15.9, 16, 'walnut').box(1.4, 8, 0, 3, 10, 16, 'rubber').box(13, 8, 0, 14.6, 10, 16, 'rubber'))
    shaped('pit', M('rubber').box(0, 0, 0, 16, 8, 16, 'rubber'))
    shaped('ball_rack', M('walnut').box(0, 0, 3, 16, 6, 16, 'walnut').box(0, 6, 2, 16, 7.4, 16, 'ivory').box(1, 7.4, 3, 15, 9, 4.6, 'brass').box(1, 7.4, 14.2, 15, 9, 15.8, 'brass').box(0, 2, 2.8, 16, 3, 3, 'light_cyan')
           .box(5, 7.4, 6.4, 11, 8.6, 12.4, 'black').box(5.6, 8.6, 7, 10.4, 9, 11.8, 'brass'))  # a cup under every ball
    shaped('counter', M('walnut').box(0, 0, 5, 16, 14, 11, 'walnut_frame', ends='walnut').box(0, 14, 4, 16, 16, 12, 'ivory').box(0, 13.4, 4.4, 16, 14, 11.6, 'brass'))
    m = M('walnut').box(0, 0, 14.5, 16, 16, 16, 'walnut_frame').box(1, 3, 13, 15, 4, 14.5, 'brass').box(1, 12, 13, 15, 13, 14.5, 'brass')
    for i in range(4): m.box(2.6 + i * 3.2, 0, 13.2, 3.4 + i * 3.2, 15.6, 14, 'cue'); m.box(2.5 + i * 3.2, 0, 13.1, 3.5 + i * 3.2, 5, 14.1, 'black')
    shaped('cue_rack', m)
    shaped('mirror_glass', M('mirror', 'translucent').box(0, 0, 0, 16, 16, .3, 'mirror'))
    shaped('frame', M('black').box(0, 0, 13, 16, 16, 16, 'black').box(0, 0, 12.9, 16, 16, 13, 'screen'))
    model('part', {'textures': {'particle': 'dontmove:block/lobby/ivory'}}); dump('blockstates/shuttle_part.json', {'variants': {'': {'model': 'dontmove:block/shuttle_part'}}})
    # ------------------------------------------------ machines, authored facing north
    shaped('holo', M('ivory').box(0, 0, 0, 16, 14, 16, 'planter', ends='ivory').box(0, 14, 0, 16, 16, 16, 'black', up='light_cyan').box(5, 16, 5, 11, 17, 11, 'light_cyan'))
    # backboard 3 wide, 2 high; rim centre is 0.8 blocks in front of the wall, 0.15 up
    m = M('white').box(-14, 2, 14, 30, 30, 15.4, 'board_glass').box(-15, 1, 13.8, 31, 2, 16, 'brass').box(-15, 30, 13.8, 31, 31, 16, 'brass').box(-15, 2, 13.8, -14, 30, 16, 'brass').box(30, 2, 13.8, 31, 30, 16, 'brass')
    for b in ((2, 14, 14, 15), (2, 6, 14, 7), (2, 7, 3, 14), (13, 7, 14, 14)): m.box(b[0], b[1], 13.7, b[2], b[3], 14, 'orange')
    m.box(6, 1, 10.6, 10, 3.2, 14, 'orange')
    cz, R = 16 - 12.8, .46 * 16
    for i in range(8):
        a = i * math.pi / 4; x, z = 8 + math.sin(a) * R * .96, cz + math.cos(a) * R * .96; half = R * math.tan(math.pi / 8) + .25
        if i % 2 == 0: (m.box(x - half, 1.9, z - .55, x + half, 2.95, z + .55, 'orange') if i % 4 == 0 else m.box(x - .55, 1.9, z - half, x + .55, 2.95, z + half, 'orange'))
        else: m.box(x - half, 1.9, z - .55, x + half, 2.95, z + .55, 'orange', rot={'origin': [round(x, 3), 2.4, round(z, 3)], 'axis': 'y', 'angle': 45 if i in (1, 5) else -45})
    shaped('hoop', m)
    m = M('net', 'cutout')
    for lvl, (r0, y0, y1) in enumerate(((7.0, -4, 0), (6.1, -8, -4), (5.2, -12, -8))):
        o = r0 * .42
        for x0, z0, x1, z1 in ((8 - o, 3.2 - r0, 8 + o, 3.2 - r0 + .05), (8 - o, 3.2 + r0 - .05, 8 + o, 3.2 + r0), (8 - r0, 3.2 - o, 8 - r0 + .05, 3.2 + o), (8 + r0 - .05, 3.2 - o, 8 + r0, 3.2 + o)): m.box(x0, y0, z0, x1, y1, z1, 'net')
        k = r0 * .72
        for sx, sz, ang in ((1, 1, -45), (-1, -1, -45), (1, -1, 45), (-1, 1, 45)): m.box(8 + sx * k - o, y0, 3.2 + sz * k - .03, 8 + sx * k + o, y1, 3.2 + sz * k + .03, 'net', rot={'origin': [round(8 + sx * k, 3), y0, round(3.2 + sz * k, 3)], 'axis': 'y', 'angle': -ang})
    prop('hoop_net', m)
    m = M('walnut').box(0, 0, 0, 16, 16, 16, 'walnut_frame'); m.box(-16, 14.9, -.5, 32, 31.4, 0, 'black'); shaped('lane', m)
    prop('lane_bar', M('steel').box(0, 0, 6, 16, 7, 10, 'ivory_rib').box(0, 7, 7, 16, 9, 9, 'brass'))
    # pool: this model covers three blocks each way, the end pieces add one more at both ends
    shaped('pool', pool(M('felt'), -16, 32, None)); shaped('pool_end', pool(M('felt'), 9.6 - 0, 16, 'end'))
    prop('cue', M('cue').box(7.75, 7.75, 24, 8.25, 8.25, 32, 'white').box(7.6, 7.6, 8, 8.4, 8.4, 31.3, 'cue').box(7.45, 7.45, -4, 8.55, 8.55, 8, 'cue').box(7.3, 7.3, -16, 8.7, 8.7, -4, 'black').box(7.2, 7.2, -5, 8.8, 8.8, -4, 'brass'))
    for i in range(16): prop('pool_ball_%d' % i, ball('pool_%d' % i))
    shaped('bag', M('steel').box(5, 0, 5, 11, 32, 11, 'console').box(3, 0, 3, 13, 2, 13, 'black').box(2, 0, -14, 14, .6, 14, 'black', up='rubber').box(6.4, 24, 6.4, 9.6, 32, 9.6, 'console'))
    m = M('red').box(3.2, 1, 3.2, 12.8, 25, 12.8, 'bag').box(2.2, 2, 4.6, 13.8, 24, 11.4, 'bag').box(4.6, 2, 2.2, 11.4, 24, 13.8, 'bag').box(4, 25, 4, 12, 26, 12, 'black').box(7.5, 26, 7.5, 8.5, 32, 8.5, 'steel').box(4, 0, 4, 12, 1, 12, 'black'); prop('bag', m)
    for k in range(3):
        m = M('cabinet_%d' % k); s = 'cabinet_%d' % k
        m.box(.6, 0, 1, 2, 32, 16, s).box(14, 0, 1, 15.4, 32, 16, s).box(2, 0, 4, 14, 13, 15.6, 'black').box(2, 13, 11, 14, 32, 15.6, 'black').box(2, 28.6, 1.6, 14, 32, 11, 'black').box(2, 13, .4, 14, 14.8, 7, 'console').box(2, 14.8, 7, 14, 16, 8.6, 'black')
        m.box(4.5, 14.8, 2.4, 6.1, 15.1, 4, 'black').box(5.1, 15.1, 3, 5.5, 15.8, 3.4, 'steel').box(4.7, 15.7, 2.6, 5.9, 16.6, 3.8, 'red')
        for i, c in enumerate(('teal', 'orange', 'red')): m.box(8.4 + i * 1.8, 14.8, 2.4 + (i % 2) * 1.3, 9.6 + i * 1.8, 15.3, 3.6 + (i % 2) * 1.3, c)
        m.box(4, 5, 3.9, 12, 9, 4, 'brass').box(5, 6, 3.8, 7, 8, 3.9, 'black').box(9, 6, 3.8, 11, 8, 3.9, 'black'); model('arcade_%d' % k, m)
    model('arcade', M('black')); facing('arcade')
    m = M('black').box(7.2, 0, 7.2, 8.8, 17, 8.8, 'steel').box(3, 0, 7.3, 13, .8, 8.7, 'black').box(7.3, 0, 3, 8.7, .8, 13, 'black').box(3.5, 17, 3.2, 12.5, 25, 12, 'console').box(4.4, 18, 2.8, 11.6, 23, 3.2, 'screen').box(6, 25, 6, 10, 26.4, 10, 'black').box(6.4, 25.2, 4.6, 9.6, 27, 6, 'light', fit=True); shaped('booth', m)
    shaped('range', M('walnut').box(0, 0, 0, 16, 16, 16, 'ivory_rib').box(-16, .4, -.5, 32, 16, 0, 'black'))
    prop('target', M('target', 'cutout').box(1.3, 1.3, 7.7, 14.7, 14.7, 8.3, 'target', fit=True).box(7.4, -1.6, 7.6, 8.6, 1.6, 8.4, 'steel')); prop('target_rail', M('steel').box(0, 0, 7, 16, 1, 9, 'steel').box(0, 1, 7.6, 16, 1.4, 8.4, 'brass'))
    m = M('walnut').box(0, 0, 8, 16, 32, 16, 'walnut_frame').box(0, 0, 4, 16, 1.6, 8, 'walnut').box(0, 30, 6, 16, 32, 8, 'walnut').box(2, 30, 5.6, 14, 30.6, 6, 'light')
    for i in range(3): m.box(3, 2.2 + i * 8, 6.4, 4, 3.4 + i * 8, 8, 'brass'); m.box(12, 2.2 + i * 8, 6.4, 13, 3.4 + i * 8, 8, 'brass')
    shaped('rack', m)
    for k in range(3):
        s = 'vend_%d' % k; m = M(s).box(0, 0, 6, 16, 32, 16, s).box(0, 0, 0, 1.4, 32, 6, s).box(14.6, 0, 0, 16, 32, 6, s).box(1.4, 27.5, 0, 14.6, 32, 6, 'black').box(1.4, 0, 0, 14.6, 10, 6, s).box(3, 2, -.2, 13, 7, 0, 'black').box(3, 7, -.4, 13, 7.6, 0, 'brass')
        for i in range(3): m.box(1.4, 11.6 + i * 5.8, .8, 14.6, 12.2 + i * 5.8, 6, 'steel')
        m.box(1.4, 10, .6, 2, 27.5, 1.2, 'light', fit=True).box(14, 10, .6, 14.6, 27.5, 1.2, 'light', fit=True); model('vending_%d' % k, m)
    model('vending', M('black')); facing('vending')
    shaped('mirror', M('mirror', 'translucent').box(0, 0, 0, 16, 16, .3, 'mirror'))
    shaped('mic', M('steel').box(-1, 15, 13.4, 17, 32, 14, 'black').box(0, 0, 14, 16, 15, 16, 'console').box(6.8, 2, 8, 9.2, 3, 14, 'steel').box(6, 3, 6, 10, 9, 10, 'black').box(5.8, 5.6, 5.8, 10.2, 6.4, 10.2, 'brass').box(7, 1, 7, 9, 3, 9, 'steel'))
    shaped('board', M('black').box(0, 0, 13, 16, 16, 16, 'black').box(0, 0, 12.9, 16, 16, 13, 'screen'))
    shaped('terminal', M('console').box(4, 0, 6, 12, 15, 11, 'ivory', ends='ivory').box(3, 0, 5, 13, 1.6, 12, 'black').box(4.4, 3, 5.8, 11.6, 3.6, 6, 'light_cyan').box(2.6, 15.4, 2.9, 13.4, 24.4, 4.5, 'black', rot={'origin': [8, 16, 4.5], 'axis': 'x', 'angle': 22.5}).box(6, 14, 6, 10, 18, 9, 'steel'))
    # ------------------------------------------------ props and hand items
    prop('pin', pin())
    prop('basketball', ball('basketball')); prop('bowling_ball', ball('bowling_ball', 'bowling_holes'))
    g = M('white').box(7, 7.4, 0, 9, 9.8, 12, 'white').box(6.8, 9.8, .6, 9.2, 10.6, 11.6, 'teal').box(7.3, 8, -1.6, 8.7, 9.4, 0, 'light_cyan').box(6.9, 2.4, 9, 9.1, 7.6, 12, 'black').box(7.4, 5.4, 6, 8.6, 6, 9, 'black').box(7.4, 6, 5.6, 8.6, 7.4, 6.2, 'black').box(7.6, 10.6, 1, 8.4, 11.4, 2, 'brass').box(6.9, 8.2, 3, 7, 9, 8, 'light_cyan').box(9, 8.2, 3, 9.1, 9, 8, 'light_cyan'); prop('practice_gun', g)
    prop('snack_fizz', M('snack_fizz').box(5, 0, 5, 11, 11, 11, 'snack_fizz', fit=True, ends='steel').box(5.5, 11, 5.5, 10.5, 12, 10.5, 'steel'))
    prop('snack_crisps', M('snack_crisps').box(3, 1, 6, 13, 12, 10, 'snack_crisps', fit=True).box(3, 0, 7.4, 13, 13, 8.6, 'snack_crisps', fit=True))
    prop('snack_mochi', M('snack_mochi').box(3, 0, 3, 13, 1, 13, 'walnut').box(4, 1, 4, 12, 6, 12, 'snack_mochi', fit=True).box(5, 6, 5, 11, 7, 11, 'white'))
    hand = lambda s, t=(0, 2, 0), r=(0, 0, 0), fp=.5, ft=(0, 1.5, 0): {'thirdperson_righthand': {'rotation': list(r), 'translation': list(t), 'scale': [s] * 3}, 'firstperson_righthand': {'rotation': list(r), 'translation': list(ft), 'scale': [fp] * 3}, 'gui': {'rotation': [25, 215, 0], 'scale': [.8] * 3}, 'ground': {'scale': [.4] * 3}, 'fixed': {'scale': [.6] * 3}}
    for n, src, d in (('basketball', 'basketball', hand(.62, (-3.5, 3, -2), fp=.34, ft=(0, .6, 0))), ('bowling_ball', 'bowling_ball', hand(.72, (0, 4, 0), fp=.38, ft=(0, .4, 0))), ('practice_gun', 'practice_gun', hand(.85, (0, 3.2, 1.5), fp=.66, ft=(0, 2.6, 0))), ('fizz', 'snack_fizz', hand(.45, fp=.34, ft=(0, 1, 0))), ('crisps', 'snack_crisps', hand(.5, fp=.36, ft=(0, 1, 0))), ('mochi', 'snack_mochi', hand(.5, fp=.36, ft=(0, 1, 0)))):
        dump('models/item/lobby_%s.json' % n, {'parent': 'dontmove:lobby/' + src, 'display': d})
    # variant machines pick their skin by renderer-independent block states
    for n, c in (('arcade', 3), ('vending', 3)):
        dump('blockstates/shuttle_%s.json' % n, {'variants': {'facing=%s,skin=%d' % (d, k): dict({'model': 'dontmove:block/shuttle_%s_%d' % (n, k)}, **({'y': r} if r else {})) for d, r in ROT.items() for k in range(c)}})
        os.remove(os.path.join(ROOT, 'models/block/shuttle_%s.json' % n))
    for n in ('hoop', 'lane', 'pool', 'bag', 'booth', 'range', 'rack', 'mirror', 'mic', 'board', 'terminal', 'holo'):
        dump('blockstates/shuttle_%s.json' % n, {'variants': {'facing=%s,skin=%d' % (d, k): dict({'model': 'dontmove:block/shuttle_%s' % n}, **({'y': r} if r else {})) for d, r in ROT.items() for k in range(3)}})

def pin():
    m = M('pin')
    for y0, y1, r, t in ((0, 1, 1.5, 'pin'), (1, 3, 1.9, 'pin'), (3, 6, 2.1, 'pin'), (6, 7.6, 1.8, 'pin'), (7.6, 8.8, 1.35, 'pin'), (8.8, 10.2, .95, 'pin_band'), (10.2, 11, 1.1, 'pin'), (11, 12.8, 1.35, 'pin'), (12.8, 13.6, .95, 'pin')):
        m.box(8 - r, y0, 8 - r * .62, 8 + r, y1, 8 + r * .62, t, fit=t == 'pin_band'); m.box(8 - r * .62, y0, 8 - r, 8 + r * .62, y1, 8 + r, t, fit=t == 'pin_band')
    return m

def pool(m, z0, z1, kind):
    """Walnut table in x -16..32. Playing field is 2.2 x 4.4 blocks, so the rails are 0.4 (sides) and 0.3 (ends) wide."""
    X0, X1 = 8 - 1.1 * 16, 8 + 1.1 * 16
    if kind is None:
        m.box(X0, 12, z0, X1, 14, z1, 'felt', skip=('down', 'north', 'south')); m.box(-15.95, 8, z0, X0 - 1.4, 15.4, z1, 'walnut', skip=('north', 'south')); m.box(X1 + 1.4, 8, z0, 31.95, 15.4, z1, 'walnut', skip=('north', 'south'))
        for a, b in ((X0 - 1.4, X0), (X1, X1 + 1.4)):
            m.box(a, 12, z0, b, 15.2, 5.4, 'felt'); m.box(a, 12, 10.6, b, 15.2, z1, 'felt'); m.box(a, 12, 5.4, b, 13.4, 10.6, 'black')
        m.box(-14, 5, z0, 30, 12, z1, 'walnut', skip=('north', 'south', 'up')); m.box(-16, 14.2, z0, -15.95, 14.8, z1, 'brass', skip=('north', 'south', 'east')); m.box(31.95, 14.2, z0, 32, 14.8, z1, 'brass', skip=('north', 'south', 'west'))
        m.box(-12, 0, -13, -8, 5, -9, 'walnut_frame'); m.box(24, 0, -13, 28, 5, -9, 'walnut_frame'); m.box(-12, 0, 25, -8, 5, 29, 'walnut_frame'); m.box(24, 0, 25, 28, 5, 29, 'walnut_frame')
    else: # the field ends 0.3 short of this piece's far (north) side
        e = .3 * 16
        m.box(X0, 12, e, X1, 14, 16, 'felt', skip=('down', 'south')); m.box(-15.95, 8, 0, X0 - 1.4, 15.4, 16, 'walnut', skip=('south',)); m.box(X1 + 1.4, 8, 0, 31.95, 15.4, 16, 'walnut', skip=('south',)); m.box(X0 - 1.4, 8, 0, X1 + 1.4, 15.4, e - 1.4, 'walnut')
        m.box(X0 + 2.4, 12, e - 1.4, X1 - 2.4, 15.2, e, 'felt')
        for a, b in ((X0 - 1.4, X0), (X1, X1 + 1.4)): m.box(a, 12, e + 2.4, b, 15.2, 16, 'felt')
        m.box(X0 - 1.4, 12, e - 1.4, X0 + 2.4, 13.4, e + 2.4, 'black'); m.box(X1 - 2.4, 12, e - 1.4, X1 + 1.4, 13.4, e + 2.4, 'black')
        m.box(X0, 13.4, e, X0 + 1.6, 14.02, e + 1.6, 'black'); m.box(X1 - 1.6, 13.4, e, X1, 14.02, e + 1.6, 'black')
        m.box(-14, 5, 2, 30, 12, 16, 'walnut', skip=('south', 'up')); m.box(-16, 14.2, -.05, 32, 14.8, 0, 'brass', skip=('south',)); m.box(-16, 14.2, 0, -15.95, 14.8, 16, 'brass', skip=('south', 'east')); m.box(31.95, 14.2, 0, 32, 14.8, 16, 'brass', skip=('south', 'west'))
    return m

SOUNDS = """lobby.ball_bounce | rubber basketball bounce on a sprung floor, hollow and round | 0.35 | 4
lobby.ball_throw | short cloth and air whoosh of a ball leaving the hands | 0.3 | 3
lobby.rim | basketball glancing a metal rim, short ringing clank | 0.6 | 3
lobby.net | ball swishing through a cord net | 0.5 | 3
lobby.score | bright two note chime, scoreboard ticks up | 0.6 | 1
lobby.pickup | soft grab of a small object | 0.2 | 3
lobby.stow | object sliding into a padded locker | 0.4 | 2
lobby.bowl_release | heavy ball set down and starting to roll on polished wood | 0.9 | 2
lobby.bowl_thud | heavy resin ball knocking against wood | 0.4 | 3
lobby.pins | wooden bowling pins clattering | 0.8 | 5
lobby.lane_beep | friendly single beep from a lane computer | 0.25 | 1
lobby.strike | short celebratory fanfare with three rising notes | 1.3 | 1
lobby.pinset | mechanical pinsetter lowering and releasing pins | 1.4 | 1
lobby.bowl_return | ball rumbling along a return track and stopping | 1.5 | 1
lobby.cue_up | chalk twist on a cue tip | 0.5 | 2
lobby.cue_hit | leather cue tip striking a ball | 0.15 | 3
lobby.pool_click | two phenolic balls clicking | 0.12 | 4
lobby.pool_rail | ball against a rubber cushion | 0.15 | 3
lobby.pool_pocket | ball dropping into a pocket and rolling away underneath | 0.8 | 3
lobby.pool_rack | fifteen balls being racked, wooden triangle lifted | 1.2 | 1
lobby.gun_fire | toy-like light practice laser zap, clearly not a real weapon | 0.25 | 3
lobby.gun_empty | dull plastic click | 0.12 | 2
lobby.gun_rack | plastic gun slotting into a rack with a charging hum | 0.6 | 1
lobby.target_hit | crisp metal plate ping with a tiny confirm tone | 0.45 | 3
lobby.arcade_start | cheerful eight bit coin and start jingle | 0.9 | 1
lobby.arcade_over | eight bit descending game over jingle | 1.0 | 1
lobby.arcade_hit | soft synth pluck | 0.12 | 2
lobby.arcade_miss | low square wave buzz | 0.25 | 1
lobby.arcade_move | tiny square wave blip | 0.06 | 1
lobby.arcade_tone0 | square wave tone, E5 | 0.35 | 1
lobby.arcade_tone1 | square wave tone, C#5 | 0.35 | 1
lobby.arcade_tone2 | square wave tone, A4 | 0.35 | 1
lobby.arcade_tone3 | square wave tone, E4 | 0.35 | 1
lobby.photo_beep | camera countdown beep | 0.15 | 1
lobby.photo_shutter | large camera shutter with flash charge whine | 0.8 | 1
lobby.bag_hit | fist or body into a heavy leather bag with chain rattle | 0.5 | 4
lobby.bag_ready | two rising ready blips | 0.3 | 1
lobby.vend | vending machine coil turning, packet drops into the tray | 1.2 | 2
lobby.deny | soft polite refusal double tone | 0.3 | 1
lobby.sip | can opened and a short sip | 0.9 | 2
lobby.munch | crunchy snack bite | 0.6 | 3
lobby.terminal | glassy console wake up tone | 0.4 | 1
lobby.return | warm teleport shimmer, setting someone down safely | 0.8 | 1
"""

if __name__ == '__main__':
    shutil.rmtree(os.path.join(ROOT, 'textures', 'block', 'lobby'), ignore_errors=True); shutil.rmtree(os.path.join(ROOT, 'models', 'lobby'), ignore_errors=True)
    os.makedirs(os.path.join(ROOT, 'textures', 'block', 'lobby'), exist_ok=True)
    textures(); models()
    for n, im in T.items(): im.save(os.path.join(ROOT, 'textures', 'block', 'lobby', n + '.png'), optimize=True)
    with open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'sounds', 'lobby.txt'), 'w') as f: f.write(SOUNDS)
    print(len(T), 'textures')
