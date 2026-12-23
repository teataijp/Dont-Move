#!/usr/bin/env python3
"""Looks at finished sounds, because nobody can hear them here: python3 tools/assets/listen.py out.png file.ogg [file.ogg ...]
One row per file: waveform and log-frequency spectrogram (40 Hz-16 kHz, 80 dB), plus a printed line of measurements."""
import sys, os, subprocess, numpy as np
sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), 'audiolib'))
from dsp import FS, loud
from PIL import Image, ImageDraw
W, H = 900, 150
def read(f): return np.frombuffer(subprocess.run(['ffmpeg', '-v', 'error', '-i', f, '-f', 'f32le', '-ar', '44100', '-ac', '1', '-'], capture_output=True, check=True).stdout, '<f4').astype(float)
def row(f):
    x = read(f); k = 2048; h = max(64, len(x) // W); p = np.pad(x, (k // 2, k)); fr = np.stack([p[i * h:i * h + k] for i in range(max(1, len(x) // h))]) * np.hanning(k)
    S = 20 * np.log10(np.abs(np.fft.rfft(fr, 4096)) + 1e-6); fs = np.geomspace(40, 16000, H); S = S[:, (fs * 4096 / FS).astype(int)].T[::-1]; S = np.clip((S - S.max() + 80) / 80, 0, 1)
    im = Image.fromarray((np.stack([S ** .8, S ** 1.8, .25 + .4 * S * (1 - S) * 2], 2) * 255).clip(0, 255).astype('uint8')).resize((W, H)); w = Image.new('RGB', (W, 60), '#101418'); d = ImageDraw.Draw(w)
    for i in range(W): s = x[i * len(x) // W:(i + 1) * len(x) // W + 1]; d.line([(i, 30 - s.max() * 29), (i, 30 - s.min() * 29)], fill='#7fd6c2')
    P = np.abs(np.fft.rfft(x)) ** 2; q = np.fft.rfftfreq(len(x), 1 / FS); t = P.sum() + 1e-12; b = lambda a, c: 100 * P[(q >= a) & (q < c)].sum() / t
    c = np.cumsum(P) / t; txt = f"{os.path.basename(f)}  {len(x)/FS:.2f}s peak {np.abs(x).max():.2f} loud {loud(x):.1f}dB crest {20*np.log10(np.abs(x).max()/(np.sqrt((x*x).mean())+1e-9)):.0f}dB median {q[np.searchsorted(c,.5)]:.0f}Hz  <120 {b(0,120):.0f}%  120-600 {b(120,600):.0f}%  600-3k {b(600,3000):.0f}%  3k+ {b(3000,30000):.0f}%"
    print(txt); o = Image.new('RGB', (W, H + 76), 'black'); ImageDraw.Draw(o).text((4, 2), txt, fill='white'); o.paste(w, (0, 16)); o.paste(im, (0, 76)); return o
r = [row(f) for f in sys.argv[2:]]; o = Image.new('RGB', (W, sum(i.height for i in r))); y = 0
for i in r: o.paste(i, (0, y)); y += i.height
o.save(sys.argv[1])
