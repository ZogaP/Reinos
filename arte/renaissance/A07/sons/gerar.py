"""Amostras sonoras A07, sintetizadas do zero (sem gravação nem amostra de terceiros). Uso: python gerar.py
Gera OGG mono. São para avaliação: não estão no pack nem no plugin."""
import subprocess, wave
from pathlib import Path
import numpy as np
A = Path(__file__).resolve().parent; T = 44100; rng = np.random.default_rng(7)
t = lambda s: np.arange(int(T * s)) / T

def madeira(f, dur=.16, ruido=.5):
    """Batida em madeira: três modos curtos e um estalo."""
    x = t(dur); y = sum(a * np.sin(2 * np.pi * f * k * x) * np.exp(-x * d) for k, a, d in ((1, 1, 34), (2.76, .45, 60), (5.4, .2, 95)))
    n = rng.standard_normal(len(x)); n = np.convolve(n, np.ones(6) / 6, 'same'); return y + ruido * n * np.exp(-x * 170)

def metal(f, dur=.9, q=5):
    """Sino pequeno, parciais não harmônicas."""
    x = t(dur); return sum(a * np.sin(2 * np.pi * f * k * x + k) * np.exp(-x * q * d) for k, a, d in ((1, 1, 1), (2.0, .5, 1.5), (2.98, .3, 2.2), (4.2, .16, 3.4)))

def papel(dur=.22):
    x = t(dur); n = rng.standard_normal(len(x)); n = n - np.convolve(n, np.ones(18) / 18, 'same'); return n * np.clip(np.sin(np.pi * x / dur), 0, 1) ** 2 * (.6 + .4 * np.sin(2 * np.pi * 21 * x))

def trompa(f, dur):
    x = t(dur); y = sum(np.sin(2 * np.pi * f * k * x + .15 * np.sin(2 * np.pi * 5 * x)) / k ** 1.5 for k in range(1, 9)); return y * np.clip(x / .06, 0, 1) * np.clip((dur - x) / .18, 0, 1)

def juntar(*p):
    n = max(int(i * T) + len(y) for i, y, _ in p) + int(.02 * T); o = np.zeros(n)
    for i, y, g in p: k = int(i * T); o[k:k + len(y)] += y * g
    return o

SONS = {  # nome: (som, pico em dB)
    'registro': (juntar((0, papel(.26), .5), (.24, madeira(150, .2), 1), (.30, madeira(230, .12), .35)), -9),
    'melhoria': (juntar((0, madeira(300), .7), (.17, madeira(330), .8), (.34, madeira(360), .9), (.52, metal(784), .5), (.64, metal(1046.5, 1.1), .5)), -8),
    'interface': (madeira(520, .07, .25), -16),
    'trabalho': (juntar((0, madeira(190, .2, .9), 1), (.05, papel(.1), .15)), -13),
    'alerta': (juntar((0, trompa(196, .42), .6), (.36, trompa(261.6, .7), .6)), -11),
}
for nome, (y, db) in SONS.items():
    y = y / np.abs(y).max() * 10 ** (db / 20); y[-400:] *= np.linspace(1, 0, 400)
    w = A / f'{nome}.wav'
    with wave.open(str(w), 'wb') as f: f.setnchannels(1); f.setsampwidth(2); f.setframerate(T); f.writeframes((y * 32767).astype('<i2').tobytes())
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', w, '-c:a', 'libvorbis', '-q:a', '4', '-map_metadata', '-1', '-fflags', '+bitexact', '-flags:a', '+bitexact', A / f'{nome}.ogg'], check=True); w.unlink()
    print(nome, f'{len(y) / T:.2f}s', (A / f'{nome}.ogg').stat().st_size, 'bytes')
