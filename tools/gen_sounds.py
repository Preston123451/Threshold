"""Synthesizes the mod's sounds and encodes them to .ogg (needs ffmpeg). Run: python3 tools/gen_sounds.py"""
import os
import subprocess
import tempfile
import wave

import numpy as np

SR = 44100
OUT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "threshold", "sounds")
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

# ---------------- v0.3 level ambience (10 s seamless loops) ----------------
L = 10.0
t = t_axis(L)


def loopable_noise(width):
    n = lowpass(rng.normal(0, 1, len(t)), width)
    f = int(SR * 0.5)
    n[:f] = n[:f] * np.linspace(0, 1, f) + n[-f:] * np.linspace(1, 0, f)
    return n


def drip(at, pitch):
    s = np.zeros(len(t))
    tt = t_axis(0.25)
    a = int(at * SR)
    tone = np.sin(2 * np.pi * pitch * (1 + 0.6 * np.exp(-tt * 30)) * tt) * np.exp(-tt * 18)
    s[a:a + len(tt)] = tone[: len(s) - a]
    return s


# Level 1: cold room tone, a distant machine thrum, irregular drips with an echo
sig = loopable_noise(60) * 0.35 + 0.18 * np.sin(2 * np.pi * 50 * t) + 0.08 * np.sin(2 * np.pi * 100 * t)
for at, p in ((0.7, 900), (2.9, 1200), (3.4, 1100), (6.1, 850), (8.3, 1300)):
    d = drip(at, p)
    sig += d * 0.6
    sig += np.roll(d, int(0.18 * SR)) * 0.2
write("level1_loop", sig, peak=0.45)

# Level 2: deep groaning pipes, hissing steam bursts, metallic ticks
groan_f = 38 + 6 * np.sin(2 * np.pi * 0.2 * t)
groan = np.sin(2 * np.pi * np.cumsum(groan_f) / SR) * (0.6 + 0.4 * np.sin(2 * np.pi * 0.1 * t))
hiss_env = np.clip(np.sin(2 * np.pi * 0.3 * t), 0, 1) ** 4
hiss = (rng.normal(0, 1, len(t)) - loopable_noise(3)) * hiss_env * 0.25
ticks = np.zeros(len(t))
for at in rng.random(14) * 9.8:
    a = int(at * SR)
    ticks[a:a + 200] += rng.normal(0, 1, 200) * np.exp(-np.arange(200) / 40)
write("level2_loop", groan * 0.5 + hiss + ticks * 0.4 + loopable_noise(40) * 0.2, peak=0.5)

# Poolrooms: soft lapping water and a long, gentle echoing hum
lap = loopable_noise(200) * (0.6 + 0.4 * np.sin(2 * np.pi * 0.4 * t))
hum = 0.05 * np.sin(2 * np.pi * 220 * t) + 0.04 * np.sin(2 * np.pi * 330 * t)
for at in (1.2, 4.7, 7.9):
    lap += drip(at, 600) * 0.3
write("poolrooms_loop", lap * 0.7 + hum * (0.7 + 0.3 * np.sin(2 * np.pi * 0.1 * t)), peak=0.35)

# Level !: pulsing alarm drone and a racing low pulse
alarm = np.sin(2 * np.pi * (440 + 220 * (np.floor(t * 2) % 2)) * t) * 0.12
drone = np.tanh(2 * np.sin(2 * np.pi * 55 * t)) * 0.3
pulse = np.sin(2 * np.pi * 60 * t) * (np.sin(2 * np.pi * 2.0 * t) > 0.6) * 0.4
write("run_loop", alarm + drone + pulse + loopable_noise(30) * 0.1, peak=0.5)

# ---------------- v0.4 THRESHOLD sounds ----------------
L = 10.0
t = t_axis(L)

# Parking Deep: sodium ballast buzz, distant engine rumble, a far-off car alarm
buzz = 0.15 * np.sin(2 * np.pi * 120 * t) + 0.05 * np.sign(np.sin(2 * np.pi * 240 * t))
rumble = loopable_noise(300) * 0.6
alarm = np.zeros(len(t))
a0, a1 = int(3.0 * SR), int(6.0 * SR)
ta = t[a0:a1]
alarm[a0:a1] = np.sin(2 * np.pi * (900 + 400 * np.sign(np.sin(2 * np.pi * 3 * ta))) * ta) * 0.05
alarm[a0:a1] *= np.sin(np.linspace(0, np.pi, a1 - a0))
write("parking_loop", buzz + rumble + lowpass(alarm, 6), peak=0.45)

# Hotel Vacancy: muffled elevator-music chords through the walls + a low hum
chords = [(220, 277, 330), (196, 247, 294), (175, 220, 262), (196, 247, 294)]
music = np.zeros(len(t))
seg = len(t) // 4
for i, ch in enumerate(chords):
    tt = t[i * seg:(i + 1) * seg]
    tone = sum(np.sin(2 * np.pi * f * tt) for f in ch) / 3
    music[i * seg:(i + 1) * seg] = tone * np.sin(np.linspace(0, np.pi, len(tt))) ** 0.3
music = lowpass(music, 60) * 0.5
write("hotel_loop", music + 0.08 * np.sin(2 * np.pi * 60 * t) + loopable_noise(80) * 0.15, peak=0.35)

# Jumpscare: harsh detuned scream with a noise blast
t = t_axis(1.1)
f = 600 + 500 * np.exp(-t * 3) + 40 * np.sin(2 * np.pi * 9 * t)
saw = lambda ff: 2 * ((np.cumsum(ff) / SR) % 1) - 1
sig = np.tanh(3 * (saw(f) + saw(f * 1.03) + saw(f * 0.5))) + rng.normal(0, 1, len(t)) * np.exp(-t * 4)
write("jumpscare", sig * env(len(t), 0.003, 0.4), peak=0.95)

# Vanish: reversed whoosh
t = t_axis(0.8)
wh = lowpass(rng.normal(0, 1, len(t)), 10) * np.linspace(0, 1, len(t)) ** 3
wh[-int(0.05 * SR):] *= np.linspace(1, 0, int(0.05 * SR))
write("vanish", wh, peak=0.6)

# Hound growls: low rumbling, rough amplitude modulation
for i, f0 in ((1, 70), (2, 58)):
    t = t_axis(1.4)
    rough = 0.6 + 0.4 * np.sin(2 * np.pi * (25 + 10 * rng.random()) * t)
    g = (np.sin(2 * np.pi * f0 * t) + 0.5 * np.sin(2 * np.pi * f0 * 2.02 * t)) * rough
    g += lowpass(rng.normal(0, 1, len(t)), 20) * 0.5 * rough
    write(f"hound_growl_{i}", np.tanh(2 * g) * env(len(t), 0.08, 0.4), peak=0.8)

# Party Guest giggles: high, chirpy "hehehe" bursts
for i, f0 in ((1, 900), (2, 1050)):
    t = t_axis(0.9)
    sig = np.zeros(len(t))
    for k in range(4):
        a = int((0.05 + k * 0.17) * SR)
        tt = t_axis(0.11)
        sig[a:a + len(tt)] += np.sin(2 * np.pi * (f0 + 150 * np.sin(2 * np.pi * 30 * tt)) * tt) * np.sin(np.linspace(0, np.pi, len(tt)))
    sig += lowpass(rng.normal(0, 1, len(t)), 3) * 0.08 * (sig != 0)
    write(f"giggle_{i}", sig, peak=0.55)

# Nightmare arrival: deep boom + rising reversed breath
t = t_axis(2.5)
boom = np.sin(2 * np.pi * (40 - 10 * t) * t) * np.exp(-t * 1.5)
breath = lowpass(rng.normal(0, 1, len(t)), 15) * (t / t[-1]) ** 2 * 0.6
write("nightmare_arrive", boom + breath, peak=0.9)

# Pager beep: two-tone
t = t_axis(0.5)
beep = np.where(t < 0.18, np.sin(2 * np.pi * 2000 * t), 0) + np.where((t > 0.25) & (t < 0.43), np.sin(2 * np.pi * 2600 * t), 0)
write("pager_beep", np.sign(beep) * 0.3 * (beep != 0), peak=0.5)

# ---------------- v0.7 level ambience ----------------
L = 10.0
t = t_axis(L)

# Closing Time: tinny, slightly warped muzak through ceiling speakers + HVAC hum
notes = [523, 659, 784, 659, 587, 698, 880, 698, 523, 659, 784, 988, 880, 784, 659, 587]
mel = np.zeros(len(t))
seg = len(t) // len(notes)
for i, f in enumerate(notes):
    tt = t[i * seg:(i + 1) * seg]
    wob = 1 + 0.006 * np.sin(2 * np.pi * 0.7 * tt)
    mel[i * seg:(i + 1) * seg] = np.sin(2 * np.pi * f * wob * tt) * np.exp(-((tt - tt[0]) * 3))
bass = np.sin(2 * np.pi * 131 * t) * 0.3 * (np.sin(2 * np.pi * 0.4 * t) > 0)
write("mall_loop", lowpass(mel * 0.4 + bass, 8) + loopable_noise(60) * 0.25 + 0.05 * np.sin(2 * np.pi * 60 * t), peak=0.35)

# Blue Hour: empty-hall room tone, a ticking wall clock, one distant school bell
tick = np.zeros(len(t))
for s in range(10):
    a = int(s * SR)
    tick[a:a + 300] = rng.normal(0, 1, 300) * np.exp(-np.arange(300) / 50)
bell = np.zeros(len(t))
a = int(4.0 * SR)
tb = t_axis(3.0)
bell[a:a + len(tb)] = (np.sin(2 * np.pi * 880 * tb) + 0.6 * np.sin(2 * np.pi * 2210 * tb)) * np.exp(-tb * 1.2) * 0.15
write("school_loop", loopable_noise(120) * 0.4 + tick * 0.15 + lowpass(bell, 4), peak=0.35)

# THE THRESHOLD: a warm major-seventh pad that slowly breathes, over soft lapping waves
pad = np.zeros(len(t))
for f in (196.0, 246.94, 293.66, 369.99, 392.0):
    pad += np.sin(2 * np.pi * f * t + np.sin(2 * np.pi * 0.1 * t))
pad *= 0.5 + 0.5 * np.sin(2 * np.pi * 0.1 * t) ** 2
waves = loopable_noise(400) * (0.6 + 0.4 * np.sin(2 * np.pi * 0.2 * t))
shimmer = np.sin(2 * np.pi * 1174.7 * t) * 0.04 * (0.5 + 0.5 * np.sin(2 * np.pi * 0.3 * t))
write("the_threshold_loop", pad * 0.25 + waves * 0.5 + shimmer, peak=0.45)

# VHS tape: mechanism clunk, then hiss with a warbling, muffled voice-like murmur
t = t_axis(2.4)
clunk = np.zeros(len(t))
clunk[:3000] = rng.normal(0, 1, 3000) * np.exp(-np.arange(3000) / 400)
hiss = (rng.normal(0, 1, len(t)) - lowpass(rng.normal(0, 1, len(t)), 3)) * 0.15
syll = np.zeros(len(t))
pos = 0.5
while pos < 2.2:
    d = 0.1 + rng.random() * 0.2
    a, b = int(pos * SR), int(min(len(t), (pos + d) * SR))
    syll[a:b] = np.sin(np.linspace(0, np.pi, b - a))
    pos += d + rng.random() * 0.15
voice = np.sin(2 * np.pi * (140 + 30 * np.sin(2 * np.pi * 3 * t)) * t) * syll
voice = lowpass(np.tanh(3 * voice), 25) * 0.6
write("vhs_tape", clunk * 0.8 + hiss + voice * (0.8 + 0.2 * np.sin(2 * np.pi * 0.8 * t)), peak=0.7)

# ---------------- v0.8 level ambience ----------------
L = 10.0
t = t_axis(L)
# Static Office: printer whir, keyboard clacks from nowhere, a buzzing ballast
clacks = np.zeros(len(t))
for at in rng.random(40) * 9.9:
    a = int(at * SR)
    clacks[a:a + 400] += rng.normal(0, 1, 400) * np.exp(-np.arange(400) / 60)
printer = np.sin(2 * np.pi * 220 * t) * (np.sin(2 * np.pi * 0.5 * t) > 0.7) * 0.15
write("office_loop", clacks * 0.25 + printer + 0.08 * np.sin(2 * np.pi * 120 * t) + loopable_noise(70) * 0.2, peak=0.35)
# Research Facility: ventilation, a slow instrument beep, a deep generator hum
beep = np.zeros(len(t))
for at in (1.0, 3.5, 6.0, 8.5):
    a = int(at * SR)
    tb = t_axis(0.12)
    beep[a:a + len(tb)] = np.sin(2 * np.pi * 1760 * tb) * 0.2
write("facility_loop", loopable_noise(25) * 0.35 + 0.15 * np.sin(2 * np.pi * 55 * t) + beep, peak=0.35)
# Drained: hollow wind through empty pools and slow echoing drips
wind = loopable_noise(500) * (0.6 + 0.4 * np.sin(2 * np.pi * 0.1 * t))
drips = np.zeros(len(t))
for at, p in ((0.8, 700), (3.3, 820), (5.9, 640), (8.1, 760)):
    d = drip(at, p)
    drips += d + np.roll(d, int(0.3 * SR)) * 0.4 + np.roll(d, int(0.6 * SR)) * 0.15
write("drained_loop", wind * 0.6 + drips * 0.5, peak=0.35)

# ---------------- v0.9 level ambience ----------------
L = 10.0
t = t_axis(L)
# Last Train: a distant train passing under everything, dripping, tunnel wind
train = np.zeros(len(t))
a0, a1 = int(2.0 * SR), int(8.0 * SR)
tt = t[a0:a1]
train[a0:a1] = (lowpass(rng.normal(0, 1, a1 - a0), 40) * 1.4 + np.sin(2 * np.pi * 45 * tt) * 0.6) * np.sin(np.linspace(0, np.pi, a1 - a0)) ** 2
clack = np.zeros(len(t))
for at in np.arange(2.5, 7.6, 0.45):
    a = int(at * SR)
    clack[a:a + 600] += rng.normal(0, 1, 600) * np.exp(-np.arange(600) / 120) * 0.3
drips = sum(drip(at, p) for at, p in ((0.6, 900), (4.4, 760), (9.1, 840)))
write("subway_loop", train + clack + drips * 0.4 + loopable_noise(200) * 0.2, peak=0.4)
# Overgrowth: birdsong-like chirps, rustling leaves, a gentle irrigation trickle
chirps = np.zeros(len(t))
for at in (0.9, 1.1, 3.7, 3.85, 4.0, 6.6, 8.2, 8.35):
    a = int(at * SR)
    tc = t_axis(0.09)
    chirps[a:a + len(tc)] += np.sin(2 * np.pi * (3200 + 1800 * tc / tc[-1]) * tc) * np.sin(np.linspace(0, np.pi, len(tc))) * 0.25
rustle = (rng.normal(0, 1, len(t)) - loopable_noise(4)) * 0.08 * (0.6 + 0.4 * np.sin(2 * np.pi * 0.3 * t))
trickle = lowpass(rng.normal(0, 1, len(t)), 3) * 0.06
write("greenhouse_loop", chirps + rustle + trickle + loopable_noise(150) * 0.2, peak=0.35)
