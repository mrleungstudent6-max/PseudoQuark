#!/usr/bin/env python3
"""Synthesises the looping ambience tracks (numpy -> ogg via ffmpeg). Run by hand; the results are committed."""
import json, os, subprocess, wave
import numpy as np
R = 22050; N = R*12; ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src/client/resources/assets/pseudoquark')
rng = np.random.default_rng(7); t = np.arange(N)/R
def band(lo, hi, seed=0):  # noise shaped in the frequency domain is periodic, so it loops without a click
    s = np.fft.rfft(np.random.default_rng(seed).normal(size=N)); f = np.fft.rfftfreq(N, 1/R); s[(f < lo) | (f > hi)] = 0; x = np.fft.irfft(s, N); return x/np.abs(x).max()
def lfo(n, p=0): return .5+.5*np.sin(2*np.pi*n*t/12+p)
def hits(count, make):
    out = np.zeros(N)
    for _ in range(count):
        g = make(); i = rng.integers(N); out[(i+np.arange(len(g))) % N] += g
    return out
def ping(f, d, a, slide=0): u = np.arange(int(R*d))/R; return a*np.sin(2*np.pi*(f+slide*u)*u)*np.exp(-u*6/d)
def crackle(): n = rng.integers(30, 260); return rng.normal(size=n)*np.exp(-np.arange(n)*6/n)*rng.uniform(.2, .9)
def chirp(): u = np.arange(int(R*.5))/R; return .22*np.sin(2*np.pi*rng.uniform(3800, 4600)*u)*(np.sin(2*np.pi*28*u) > 0)*np.sin(np.pi*u/.5)
def tick():
    out = np.zeros(N)
    for k in range(24): g = ping(2100 if k % 2 else 1650, .05, .6); i = k*R//2; out[i:i+len(g)] += g
    return out
TRACKS = dict(
    drips=band(80, 300, 1)*.05 + hits(26, lambda: ping(rng.uniform(700, 1500), .22, rng.uniform(.2, .5), 900)),
    ocean=band(60, 900, 2)*(.15+.75*lfo(2)) + band(900, 4000, 3)*.3*lfo(2, .7)**2,
    rain=band(500, 7000, 4)*.35 + hits(500, lambda: ping(rng.uniform(1500, 4000), .02, .12)),
    wind=band(120, 500, 5)*(.25+.6*lfo(1)*lfo(3, 1)) + band(500, 900, 6)*.25*lfo(2, 2),
    fire=band(50, 350, 7)*.35 + hits(170, crackle)*.6, clock=tick(), crickets=band(3000, 5000, 8)*.03 + hits(26, chirp),
    packed_ice=band(40, 160, 9)*.3 + hits(9, lambda: ping(rng.uniform(300, 700), .7, .3, -260)) + hits(14, lambda: ping(rng.uniform(1800, 3000), .12, .15, -900)))
os.makedirs(ROOT+'/sounds/ambience', exist_ok=True); js = {}
for k, x in TRACKS.items():
    x = x/max(1, np.abs(x).max()/.85); f = f'/tmp/pq_{k}.wav'
    with wave.open(f, 'wb') as o: o.setnchannels(1); o.setsampwidth(2); o.setframerate(R); o.writeframes((x*32000).astype('<i2').tobytes())
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', f, '-c:a', 'libvorbis', '-q:a', '2', f'{ROOT}/sounds/ambience/{k}.ogg'], check=True); os.remove(f)
    js['ambience.'+k] = {'sounds': [{'name': 'pseudoquark:ambience/'+k, 'stream': True}]}
json.dump(js, open(ROOT+'/sounds.json', 'w'), indent=1)
