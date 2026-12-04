"""Synthesizes the mod's sounds and encodes them to .ogg (needs ffmpeg). Run: python3 tools/gen_sounds.py"""
import os
import subprocess
import tempfile
import wave

import numpy as np

SR = 44100
OUT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "backrooms", "sounds")
rng = np.random.default_rng(404)


def t_axis(seconds):
    return np.arange(int(SR * seconds)) / SR


def lowpass(x, width):
    k = np.ones(width) / width
    return np.convolve(x, k, mode="same")


def env(n, attack, release):
    e = np.ones(n)
    a, r = int(attack * SR), int(release * SR)
    if a: e[:a] = np.linspace(0, 1, a)
    if r: e[-r:] *= np.linspace(1, 0, r) ** 2
    return e


def write(name, sig, peak=0.8):
    sig = sig / (np.max(np.abs(sig)) + 1e-9) * peak
    pcm = (sig * 32767).astype(np.int16)
    os.makedirs(OUT, exist_ok=True)
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as f:
        tmp = f.name
    with wave.open(tmp, "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes(pcm.tobytes())
    dst = os.path.join(OUT, name + ".ogg")
    subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", tmp, "-c:a", "libvorbis", "-q:a", "4", dst], check=True)
    os.unlink(tmp)
    print("wrote", name)


# Fluorescent hum: 60 Hz mains + harmonics, a gritty ballast buzz and air noise.
# Every component repeats an exact number of times in 10 s so the loop is seamless.
L = 10.0
t = t_axis(L)
hum = (0.35 * np.sin(2 * np.pi * 60 * t) + 0.30 * np.sin(2 * np.pi * 120 * t)
       + 0.12 * np.sin(2 * np.pi * 180 * t) + 0.08 * np.sin(2 * np.pi * 240 * t)
       + 0.05 * np.sin(2 * np.pi * 360 * t))
buzz = np.sign(np.sin(2 * np.pi * 120 * t)) * 0.05
buzz = lowpass(np.concatenate([buzz[-40:], buzz, buzz[:40]]), 9)[40:-40]
air = rng.normal(0, 1, len(t))
air = lowpass(air, 30) * 0.25
fade = int(SR * 0.5)  # crossfade noise tail into head so it loops cleanly
air[:fade] = air[:fade] * np.linspace(0, 1, fade) + air[-fade:] * np.linspace(1, 0, fade)
wobble = 1 + 0.08 * np.sin(2 * np.pi * 0.3 * t)  # 3 cycles in 10 s
write("level0_hum", (hum + buzz) * wobble + air, peak=0.5)

# Flicker: ballast clicks + a stuttering buzz.
for i in (1, 2):
    t = t_axis(0.45)
    gate = (rng.random(len(t) // 400 + 1) > 0.45).repeat(400)[: len(t)]
    sig = (np.sign(np.sin(2 * np.pi * 120 * t)) * 0.4 + np.sin(2 * np.pi * 240 * t) * 0.3) * gate
    for c in rng.integers(0, len(t) - 200, 3 + i):
        sig[c:c + 60] += rng.normal(0, 1.5, 60)
    write(f"flicker_{i}", sig * env(len(t), 0.005, 0.12), peak=0.6)

# Noclip: a falling rumble, rushing air, then a dull landing thump.
t = t_axis(2.6)
freq = 90 * np.exp(-t * 1.0) + 28
phase = 2 * np.pi * np.cumsum(freq) / SR
rumble = np.sin(phase) * 0.6 + np.sin(phase * 2.01) * 0.2
rush = lowpass(rng.normal(0, 1, len(t)), 12) * np.clip(np.sin(np.pi * t / 2.0), 0, 1) * 0.8
whine = np.sin(2 * np.pi * (1800 - 500 * t) * t) * 0.04 * np.exp(-t)
sig = (rumble + rush + whine) * env(len(t), 0.05, 0.6)
land = int(2.0 * SR)
th = t_axis(0.5)
sig[land:land + len(th)] += np.sin(2 * np.pi * 45 * th) * np.exp(-th * 10) * 1.2
write("noclip", sig)

# Distant thuds (mood sound): muffled heavy impact far away, with a soft echo.
for i, f0 in ((1, 48), (2, 38)):
    t = t_axis(2.2)
    hit = np.sin(2 * np.pi * f0 * t) * np.exp(-t * 7)
    hit += lowpass(rng.normal(0, 1, len(t)), 80) * np.exp(-t * 12) * 2
    echo = np.zeros_like(hit)
    d = int(0.35 * SR)
    echo[d:] = hit[:-d] * 0.35
    write(f"distant_thud_{i}", lowpass(hit + echo, 20) * env(len(t), 0.002, 0.4), peak=0.7)

# Stalker attack: a harsh, distorted shriek.
t = t_axis(0.7)
f = 420 + 300 * np.sin(2 * np.pi * 7 * t)
sig = np.tanh(4 * np.sin(2 * np.pi * np.cumsum(f) / SR)) * 0.5
sig += rng.normal(0, 0.5, len(t)) * np.exp(-t * 3)
write("stalker_attack", lowpass(sig, 3) * env(len(t), 0.01, 0.3), peak=0.8)

# Whispers: breathy formant-filtered noise in syllable-like bursts.
for i in (1, 2, 3):
    t = t_axis(1.6)
    n = rng.normal(0, 1, len(t))
    syll = np.zeros(len(t))
    pos = 0.05
    while pos < 1.4:
        dur = 0.08 + rng.random() * 0.15
        a, b = int(pos * SR), int((pos + dur) * SR)
        syll[a:b] = np.sin(np.linspace(0, np.pi, b - a)) * (0.5 + rng.random() * 0.5)
        pos += dur + rng.random() * 0.12
    f1, f2 = 700 + 300 * rng.random(), 1800 + 600 * rng.random()
    band = (lowpass(n, 6) - lowpass(n, 40)) * (1 + 0.5 * np.sin(2 * np.pi * f1 * t / 40))
    hiss = n - lowpass(n, 4)
    sig = (band * 0.8 + hiss * 0.25 * np.sin(2 * np.pi * f2 / SR * np.arange(len(t))) ** 2) * syll
    write(f"whisper_{i}", sig * env(len(t), 0.02, 0.3), peak=0.6)

# Heartbeat: lub-dub.
t = t_axis(0.7)
beat = np.zeros(len(t))
for start, f0, amp in ((0.0, 55, 1.0), (0.22, 48, 0.7)):
    tt = t_axis(0.25)
    a = int(start * SR)
    beat[a:a + len(tt)] += np.sin(2 * np.pi * f0 * tt) * np.exp(-tt * 22) * amp
write("heartbeat", lowpass(beat, 12), peak=0.9)
