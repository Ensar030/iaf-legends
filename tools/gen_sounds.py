"""Procedural sound generator for Ice and Fire: Legends.

Pure Python (stdlib only): synthesizes every mob sound as a mono WAV, then lets ffmpeg
encode it to OGG Vorbis under src/main/resources/assets/iaf_legends/sounds/ and writes
sounds.json next to it. Deterministic: every sound uses a seeded RNG, so a re-run gives
byte-identical audio (up to the encoder).

Run:  python tools/gen_sounds.py            (all)
      python tools/gen_sounds.py werewolf   (only events starting with that prefix)

The event names here must match LegendsSounds.java (a gametest checks that).
"""
import json
import math
import os
import random
import struct
import subprocess
import sys
import tempfile
import wave

SR = 22050
TAU = math.tau
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "iaf_legends")

# ---------------------------------------------------------------- basics


def n_of(d):
    return max(1, int(d * SR))


def curve(pts, n, exp=False):
    """Piecewise interpolation of (t in 0..1, value) points over n samples."""
    out = []
    j = 0
    last = len(pts) - 2
    for i in range(n):
        t = i / max(1, n - 1)
        while j < last and t > pts[j + 1][0]:
            j += 1
        t0, v0 = pts[j]
        t1, v1 = pts[j + 1]
        u = 0.0 if t1 == t0 else min(1.0, max(0.0, (t - t0) / (t1 - t0)))
        if exp and v0 > 0 and v1 > 0:
            out.append(v0 * (v1 / v0) ** u)
        else:
            out.append(v0 + (v1 - v0) * u)
    return out


def osc(freqs, shape="sin", phase=0.0):
    out = []
    p = phase
    for f in freqs:
        p += f / SR
        q = p % 1.0
        if shape == "sin":
            out.append(math.sin(TAU * q))
        elif shape == "saw":
            out.append(2.0 * q - 1.0)
        elif shape == "sq":
            out.append(1.0 if q < 0.5 else -1.0)
        elif shape == "pulse":
            out.append(1.0 if q < 0.2 else -1.0)
        else:  # tri
            out.append(4.0 * abs(q - 0.5) - 1.0)
    return out


def noise(n, rng):
    return [rng.uniform(-1.0, 1.0) for _ in range(n)]


def zeros(n):
    return [0.0] * n


def add(dst, src, at=0.0, gain=1.0):
    """Mix src into dst starting at `at` seconds (dst grows if needed)."""
    i0 = int(at * SR)
    need = i0 + len(src)
    if need > len(dst):
        dst.extend([0.0] * (need - len(dst)))
    for i, s in enumerate(src):
        dst[i0 + i] += s * gain
    return dst


def mul(a, b):
    return [x * y for x, y in zip(a, b)]


def scale(a, g):
    return [x * g for x in a]


def env_exp(n, tau_s):
    return [math.exp(-i / SR / tau_s) for i in range(n)]


def _coef(kind, f, q):
    f = max(20.0, min(f, SR * 0.45))
    w = TAU * f / SR
    al = math.sin(w) / (2.0 * q)
    c = math.cos(w)
    a0 = 1.0 + al
    if kind == "bp":
        b = (al / a0, 0.0, -al / a0)
    elif kind == "lp":
        b = ((1 - c) / 2 / a0, (1 - c) / a0, (1 - c) / 2 / a0)
    else:  # hp
        b = ((1 + c) / 2 / a0, -(1 + c) / a0, (1 + c) / 2 / a0)
    return b[0], b[1], b[2], -2.0 * c / a0, (1.0 - al) / a0


def biquad(x, kind, f, q=0.707):
    out = [0.0] * len(x)
    x1 = x2 = y1 = y2 = 0.0
    const = not isinstance(f, list)
    if const:
        b0, b1, b2, a1, a2 = _coef(kind, f, q)
    for i, s in enumerate(x):
        if not const and i % 16 == 0:
            b0, b1, b2, a1, a2 = _coef(kind, f[i], q)
        y = b0 * s + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
        x2, x1 = x1, s
        y2, y1 = y1, y
        out[i] = y
    return out


def lp(x, f, q=0.707):
    return biquad(x, "lp", f, q)


def hp(x, f, q=0.707):
    return biquad(x, "hp", f, q)


def bp(x, f, q=2.0):
    return biquad(x, "bp", f, q)


def drive(x, amount):
    if amount <= 0:
        return x
    k = 1.0 + amount * 3.0
    return [math.tanh(s * k) / math.tanh(k) for s in x]


def reverb(x, mix=0.3, decay=0.6):
    """Cheap Schroeder-style comb reverb with a tail."""
    tail = int(SR * (0.4 + 1.6 * decay))
    src = list(x) + [0.0] * tail
    wet = zeros(len(src))
    for d_s, fb in ((0.0297, 0.70), (0.0371, 0.68), (0.0411, 0.66), (0.0437, 0.64)):
        d = int(d_s * SR)
        g = fb * (0.55 + 0.45 * decay)
        buf = [0.0] * len(src)
        for i in range(len(src)):
            prev = buf[i - d] if i >= d else 0.0
            buf[i] = src[i] + g * prev
        for i in range(len(src)):
            wet[i] += buf[i] * 0.25
    wet = lp(wet, 4500)
    return [s * (1.0 - mix * 0.5) + w * mix for s, w in zip(src, wet)]


def smooth_rand(n, rng, hz=12.0):
    """Slow random wobble in -1..1 (for jitter)."""
    step = max(1, int(SR / hz))
    pts = [(i / max(1, n // step), rng.uniform(-1, 1)) for i in range(n // step + 2)]
    pts[-1] = (1.0, pts[-1][1])
    return curve([(min(1.0, t), v) for t, v in pts], n)


def finish(x, peak=0.8, fade_in=0.004, fade_out=0.04):
    """Remove DC, trim trailing silence, fade the edges, normalize to peak."""
    x = hp(x, 25)
    m = max((abs(s) for s in x), default=0.0)
    if m <= 1e-9:
        return [0.0] * 100
    thr = m * 0.004
    end = len(x)
    while end > 1 and abs(x[end - 1]) < thr:
        end -= 1
    x = x[:end]
    n = len(x)
    fi = min(n // 2, int(fade_in * SR))
    fo = min(n // 2, int(fade_out * SR))
    for i in range(fi):
        x[i] *= i / fi
    for i in range(fo):
        x[n - 1 - i] *= i / fo
    g = peak / m
    return [s * g for s in x]


# ---------------------------------------------------------------- voices

VOWELS = {
    "a": (800, 1150, 2800),
    "e": (400, 2000, 2600),
    "i": (300, 2300, 3000),
    "o": (450, 800, 2800),
    "u": (325, 700, 2530),
    "ae": (660, 1700, 2400),
}


def voice(rng, dur, f0, vowels="a", rough=0.0, rough_hz=40.0, breath=0.05, vib=(0.0, 0.0),
          shift=1.0, amp=None, drv=0.0, q=7.0, shape="saw", body=0.25):
    """A vocal source (pitch curve + vibrato + roughness) through three formant filters."""
    n = n_of(dur)
    fc = curve(f0, n, exp=True)
    ph = rng.random() * TAU
    jit = smooth_rand(n, rng, 14.0)
    f = [fc[i] * (1.0 + vib[1] * math.sin(TAU * vib[0] * i / SR + ph) + 0.012 * jit[i]) for i in range(n)]
    src = osc(f, shape, rng.random())
    if rough > 0:
        flutter = smooth_rand(n, rng, 9.0)
        src = [src[i] * (1.0 - rough * (0.5 + 0.5 * math.sin(TAU * rough_hz * (1 + 0.15 * flutter[i]) * i / SR)))
               for i in range(n)]
    if breath > 0:
        nz = noise(n, rng)
        src = [src[i] + breath * nz[i] for i in range(n)]
    vts = [(0.0, vowels), (1.0, vowels)] if isinstance(vowels, str) else vowels
    out = scale(lp(src, 700), body)
    for k, g in enumerate((1.0, 0.6, 0.35)):
        fk = curve([(t, VOWELS[v][k] * shift) for t, v in vts], n)
        band = bp(src, fk, q)
        for i in range(n):
            out[i] += band[i] * g
    e = curve(amp or [(0, 0), (0.1, 1), (0.8, 0.8), (1, 0)], n)
    out = mul(out, e)
    return drive(out, drv)


def sparkle(rng, dur, count, lo=2200, hi=5200, decay=0.18):
    """Little magical chimes."""
    out = zeros(n_of(dur))
    for _ in range(count):
        f = rng.uniform(lo, hi)
        t = rng.uniform(0, max(0.01, dur * 0.8))
        n = n_of(decay * 3)
        e = env_exp(n, decay / 2.5)
        tone = [math.sin(TAU * f * i / SR) * e[i] + 0.3 * math.sin(TAU * f * 2.01 * i / SR) * e[i] ** 2 for i in range(n)]
        add(out, tone, t, rng.uniform(0.3, 0.7))
    return out


def bubbles(rng, dur, count, lo=200, hi=700):
    out = zeros(n_of(dur))
    for _ in range(count):
        f = rng.uniform(lo, hi)
        t = rng.uniform(0, max(0.01, dur * 0.9))
        n = n_of(0.09)
        e = env_exp(n, 0.03)
        fr = curve([(0, f), (1, f * 2.2)], n)
        tone = osc(fr, "sin")
        add(out, mul(tone, e), t, rng.uniform(0.3, 0.8))
    return out


def crackle(rng, dur, per_second, bright=3000):
    out = zeros(n_of(dur))
    for _ in range(int(dur * per_second)):
        t = rng.uniform(0, dur)
        n = n_of(rng.uniform(0.004, 0.02))
        burst = hp(noise(n, rng), bright * rng.uniform(0.4, 1.0))
        e = env_exp(n, n / SR / 3)
        add(out, mul(burst, e), t, rng.uniform(0.2, 1.0))
    return out


def whoosh(rng, dur, fpts, q=1.2, amp=None):
    n = n_of(dur)
    fc = curve(fpts, n, exp=True)
    x = bp(noise(n, rng), fc, q)
    return mul(x, curve(amp or [(0, 0), (0.3, 1), (1, 0)], n))


def thud(rng, dur, f0, f1, grit=0.2, lpf=900):
    n = n_of(dur)
    fr = curve([(0, f0), (1, f1)], n, exp=True)
    x = osc(fr, "sin")
    x = mul(x, env_exp(n, dur / 4.0))
    g = mul(lp(noise(n, rng), lpf), env_exp(n, dur / 6.0))
    return [a + grit * b for a, b in zip(x, g)]


def clank(rng, base, dur=0.5, grit=0.4, ratios=(1.0, 2.756, 5.404, 8.933, 13.34), decays=(1.0, 0.7, 0.5, 0.35, 0.25)):
    n = n_of(dur)
    out = zeros(n)
    for r, dk in zip(ratios, decays):
        f = base * r * (1.0 + 0.012 * rng.uniform(-1, 1))
        if f > SR * 0.45:
            continue
        e = env_exp(n, dur * dk * 0.3)
        ph = rng.random() * TAU
        for i in range(n):
            out[i] += math.sin(TAU * f * i / SR + ph) * e[i] / (1 + 0.4 * r)
    tick = mul(hp(noise(n, rng), 1500), env_exp(n, 0.012))
    return [a + grit * b for a, b in zip(out, tick)]


def whirr(rng, dur, fpts, am_hz=14.0, am_depth=0.5, shape="saw", cutoff=1800, amp=None):
    n = n_of(dur)
    f = curve(fpts, n, exp=True)
    x = lp(osc(f, shape), cutoff)
    x = [x[i] * (1.0 - am_depth * (0.5 + 0.5 * math.sin(TAU * am_hz * i / SR))) for i in range(n)]
    return mul(x, curve(amp or [(0, 0), (0.1, 1), (0.85, 1), (1, 0)], n))


def steam(rng, dur, lo=3500, amp=None):
    n = n_of(dur)
    x = bp(noise(n, rng), lo, 0.6)
    return mul(x, curve(amp or [(0, 0), (0.1, 1), (1, 0)], n))


def chirps(rng, count, lo, hi, gap, length=0.06):
    """Bat-like rapid sweeps."""
    out = []
    for k in range(count):
        n = n_of(length)
        f0 = rng.uniform(lo, hi)
        fr = curve([(0, f0), (1, f0 * rng.uniform(0.6, 1.5))], n, exp=True)
        tone = mul(osc(fr, "sin"), curve([(0, 0), (0.2, 1), (1, 0)], n))
        add(out, tone, k * gap, 1.0)
    return out


# ---------------------------------------------------------------- events

EVENTS = {}  # name -> (function, variants, loudness)


def event(name, variants=1, loud=0.8):
    def deco(fn):
        EVENTS[name] = (fn, 3 if variants == 2 else variants, loud)
        return fn
    return deco


# --- Unicorn

@event("unicorn.ambient", 2, 0.55)
def _(rng, v):
    x = voice(rng, 0.7, [(0, 360 + 40 * v), (0.3, 430), (1, 320)], [(0, "o"), (1, "e")], breath=0.18,
              vib=(7, 0.02), shift=1.1, amp=[(0, 0), (0.15, 1), (0.7, 0.7), (1, 0)])
    add(x, sparkle(rng, 0.7, 2, decay=0.12), 0.05, 0.25)
    return x


@event("unicorn.hurt", 2, 0.8)
def _(rng, v):
    x = voice(rng, 0.5, [(0, 700), (0.2, 950 + 60 * v), (1, 480)], [(0, "a"), (1, "e")], rough=0.15, breath=0.08,
              vib=(11, 0.04), shift=1.1, amp=[(0, 0), (0.05, 1), (0.6, 0.8), (1, 0)])
    return x


@event("unicorn.death", 1, 0.85)
def _(rng, v):
    x = voice(rng, 1.5, [(0, 900), (0.2, 1150), (1, 190)], [(0, "e"), (0.5, "a"), (1, "o")], rough=0.1, breath=0.12,
              vib=(8, 0.045), shift=1.1, amp=[(0, 0), (0.05, 1), (0.6, 0.8), (1, 0)])
    add(x, sparkle(rng, 1.5, 8, 1800, 4200, 0.25), 0.2, 0.3)
    return x


@event("unicorn.whinny", 1, 0.85)
def _(rng, v):
    x = voice(rng, 1.1, [(0, 520), (0.15, 1000), (0.5, 1150), (0.7, 720), (1, 880)], [(0, "e"), (0.5, "a"), (1, "e")],
              rough=0.2, rough_hz=55, breath=0.1, vib=(12, 0.06), shift=1.1, drv=0.5,
              amp=[(0, 0), (0.08, 1), (0.7, 0.9), (1, 0)])
    add(x, sparkle(rng, 1.1, 5, 2400, 5200, 0.2), 0.1, 0.25)
    return x


# --- Dread Queen

@event("dread_queen.ambient", 2, 0.6)
def _(rng, v):
    x = voice(rng, 1.4, [(0, 170), (0.5, 200 + 15 * v), (1, 140)], [(0, "a"), (1, "o")], rough=0.3, rough_hz=48, breath=0.5,
              amp=[(0, 0), (0.3, 1), (0.7, 0.8), (1, 0)])
    return reverb(x, 0.3, 0.5)


@event("dread_queen.hurt", 2, 0.85)
def _(rng, v):
    x = voice(rng, 0.5, [(0, 420), (0.2, 560 + 40 * v), (1, 300)], [(0, "a"), (1, "e")], rough=0.3, rough_hz=70, breath=0.2,
              drv=2.0, amp=[(0, 0), (0.05, 1), (0.7, 0.8), (1, 0)])
    return reverb(x, 0.25, 0.4)


@event("dread_queen.death", 1, 0.9)
def _(rng, v):
    x = voice(rng, 2.2, [(0, 500), (0.3, 720), (1, 120)], [(0, "a"), (0.6, "e"), (1, "o")], rough=0.25, rough_hz=65,
              breath=0.25, vib=(6, 0.03), drv=1.5, amp=[(0, 0), (0.05, 1), (0.6, 0.85), (1, 0)])
    add(x, crackle(rng, 1.2, 60, 5000), 1.8, 0.35)
    return reverb(x, 0.4, 0.7)


@event("dread_queen.roar", 1, 0.95)
def _(rng, v):
    x = voice(rng, 1.8, [(0, 100), (0.3, 150), (1, 85)], [(0, "o"), (0.5, "a"), (1, "o")], rough=0.5, rough_hz=36, breath=0.3,
              drv=3.0, amp=[(0, 0), (0.12, 1), (0.7, 0.9), (1, 0)])
    return reverb(x, 0.35, 0.7)


@event("dread_queen.cast", 1, 0.7)
def _(rng, v):
    x = whoosh(rng, 1.2, [(0, 700), (1, 6000)], 1.5, [(0, 0), (0.7, 1), (1, 0)])
    add(x, sparkle(rng, 1.2, 9, 2500, 6000, 0.3), 0.2, 0.4)
    return reverb(x, 0.3, 0.5)


# --- Werewolf

@event("werewolf.ambient", 2, 0.6)
def _(rng, v):
    return voice(rng, 1.2, [(0, 70), (0.5, 85 + 6 * v), (1, 60)], [(0, "o"), (1, "a")], rough=0.8, rough_hz=28, breath=0.25,
                 shift=0.8, drv=1.5, amp=[(0, 0), (0.25, 1), (0.8, 0.8), (1, 0)])


@event("werewolf.hurt", 2, 0.85)
def _(rng, v):
    return voice(rng, 0.5, [(0, 300), (0.3, 420 + 30 * v), (1, 200)], [(0, "a"), (1, "o")], rough=0.3, rough_hz=60, breath=0.1,
                 shift=0.9, amp=[(0, 0), (0.05, 1), (0.6, 0.8), (1, 0)])


@event("werewolf.death", 1, 0.9)
def _(rng, v):
    x = voice(rng, 1.6, [(0, 260), (0.2, 300), (1, 90)], [(0, "a"), (1, "u")], rough=0.4, rough_hz=45, breath=0.35,
              shift=0.9, drv=1.0, amp=[(0, 0), (0.05, 1), (0.5, 0.8), (1, 0)])
    return x


@event("werewolf.howl", 1, 0.9)
def _(rng, v):
    x = voice(rng, 3.0, [(0, 200), (0.25, 380), (0.7, 430), (1, 260)], [(0, "o"), (1, "u")], breath=0.1, vib=(5, 0.015),
              shift=0.9, amp=[(0, 0), (0.15, 1), (0.8, 0.9), (1, 0)], shape="saw", q=9)
    return reverb(x, 0.3, 0.7)


@event("werewolf.bite", 1, 0.8)
def _(rng, v):
    x = voice(rng, 0.45, [(0, 90), (0.4, 120), (1, 70)], [(0, "a"), (1, "o")], rough=0.9, rough_hz=32, breath=0.4, shift=0.8, drv=2.0,
              amp=[(0, 0), (0.1, 1), (0.6, 0.7), (1, 0)])
    add(x, scale(mul(hp(noise(n_of(0.18), rng), 2500), env_exp(n_of(0.18), 0.04)), 0.4), 0.05)
    return x


# --- Kraken

def _underwater(x):
    return lp(x, 2200)


@event("kraken.ambient", 2, 0.55)
def _(rng, v):
    x = voice(rng, 2.0, [(0, 38), (1, 50 + 4 * v)], "u", rough=0.5, rough_hz=11, breath=0.3, shift=0.6, drv=1.0,
              amp=[(0, 0), (0.4, 1), (0.8, 0.8), (1, 0)])
    add(x, bubbles(rng, 2.0, 7, 160, 500), 0, 0.5)
    return _underwater(x)


@event("kraken.roar", 1, 0.95)
def _(rng, v):
    x = voice(rng, 3.0, [(0, 45), (0.3, 70), (1, 35)], [(0, "u"), (0.4, "o"), (1, "u")], rough=0.7, rough_hz=15, breath=0.4,
              shift=0.6, drv=2.5, amp=[(0, 0), (0.15, 1), (0.7, 0.9), (1, 0)])
    add(x, whoosh(rng, 2.5, [(0, 120), (0.5, 300), (1, 100)], 0.8), 0.3, 0.5)
    return reverb(_underwater(x), 0.3, 0.7)


@event("kraken.hurt", 2, 0.85)
def _(rng, v):
    x = voice(rng, 0.7, [(0, 90), (0.2, 140 + 10 * v), (1, 60)], [(0, "o"), (1, "a")], rough=0.6, rough_hz=22, breath=0.3,
              shift=0.6, drv=1.5, amp=[(0, 0), (0.06, 1), (0.6, 0.8), (1, 0)])
    add(x, bubbles(rng, 0.7, 4, 200, 600), 0.1, 0.4)
    return _underwater(x)


@event("kraken.death", 1, 0.95)
def _(rng, v):
    x = voice(rng, 3.0, [(0, 100), (1, 25)], [(0, "a"), (1, "u")], rough=0.6, rough_hz=14, breath=0.4, shift=0.6, drv=2.0,
              amp=[(0, 0), (0.08, 1), (0.6, 0.8), (1, 0)])
    add(x, bubbles(rng, 3.0, 16, 150, 600), 0.2, 0.5)
    add(x, whoosh(rng, 2.5, [(0, 400), (1, 80)], 0.7), 0.3, 0.5)
    return reverb(_underwater(x), 0.3, 0.7)


@event("kraken.slam", 1, 0.95)
def _(rng, v):
    x = thud(rng, 0.9, 90, 30, 0.3, 700)
    add(x, whoosh(rng, 0.9, [(0, 1500), (1, 400)], 0.7, [(0, 0), (0.1, 1), (1, 0)]), 0.02, 0.7)
    return x


@event("kraken.ink", 1, 0.8)
def _(rng, v):
    x = whoosh(rng, 0.9, [(0, 3000), (1, 500)], 0.8, [(0, 0), (0.1, 1), (1, 0)])
    add(x, bubbles(rng, 0.9, 6, 300, 900), 0.1, 0.4)
    return x


# --- Vampires

@event("cave_vampire.ambient", 2, 0.5)
def _(rng, v):
    x = chirps(rng, 4 + v, 3000, 4500, 0.11)
    return scale(x, 0.7)


@event("cave_vampire.hurt", 2, 0.8)
def _(rng, v):
    n = n_of(0.3)
    fr = curve([(0, 2200), (1, 3200 + 200 * v)], n)
    fr = [fr[i] * (1 + 0.05 * math.sin(TAU * 30 * i / SR)) for i in range(n)]
    return mul(osc(fr, "sin"), curve([(0, 0), (0.05, 1), (1, 0)], n))


@event("cave_vampire.death", 1, 0.85)
def _(rng, v):
    n = n_of(1.0)
    fr = curve([(0, 3500), (1, 600)], n, exp=True)
    fr = [fr[i] * (1 + 0.06 * math.sin(TAU * 25 * i / SR)) for i in range(n)]
    x = mul(osc(fr, "sin"), curve([(0, 0), (0.05, 1), (0.7, 0.8), (1, 0)], n))
    add(x, chirps(rng, 3, 2000, 3000, 0.09), 0.1, 0.3)
    return x


@event("cave_vampire.bite", 1, 0.8)
def _(rng, v):
    x = steam(rng, 0.35, 5000)
    add(x, mul(hp(noise(n_of(0.05), rng), 1500), env_exp(n_of(0.05), 0.012)), 0.12, 1.0)
    return x


@event("castle_vampire.ambient", 2, 0.5)
def _(rng, v):
    x = voice(rng, 1.4, [(0, 110), (1, 120 + 8 * v)], [(0, "e"), (1, "a")], breath=0.9, shift=1.0,
              amp=[(0, 0), (0.4, 1), (0.8, 0.8), (1, 0)])
    return reverb(x, 0.4, 0.6)


@event("castle_vampire.hurt", 2, 0.85)
def _(rng, v):
    return voice(rng, 0.5, [(0, 300), (0.3, 450 + 30 * v), (1, 250)], [(0, "e"), (1, "a")], rough=0.4, rough_hz=55, breath=0.4,
                 amp=[(0, 0), (0.05, 1), (0.6, 0.8), (1, 0)])


@event("castle_vampire.death", 1, 0.9)
def _(rng, v):
    x = voice(rng, 1.5, [(0, 350), (1, 80)], [(0, "e"), (1, "o")], rough=0.3, rough_hz=50, breath=0.5, drv=1.0,
              amp=[(0, 0), (0.06, 1), (0.6, 0.8), (1, 0)])
    return reverb(x, 0.4, 0.7)


@event("vampire.teleport", 1, 0.8)
def _(rng, v):
    n = n_of(0.7)
    flutter = [0.5 + 0.5 * math.sin(TAU * 18 * i / SR) for i in range(n)]
    x = mul(bp(noise(n, rng), 1200, 0.8), mul(flutter, curve([(0, 0), (0.2, 1), (1, 0)], n)))
    fr = curve([(0, 1400), (1, 300)], n, exp=True)
    tone = mul(osc(fr, "sin"), curve([(0, 0), (0.1, 1), (1, 0)], n))
    add(x, tone, 0, 0.4)
    return x


@event("vampire.wings", 1, 0.8)
def _(rng, v):
    n = n_of(0.9)
    flutter = [0.5 + 0.5 * math.sin(TAU * 9 * i / SR) for i in range(n)]
    return mul(bp(noise(n, rng), 600, 0.7), mul(flutter, curve([(0, 0), (0.15, 1), (1, 0)], n)))


@event("vampire.cast", 1, 0.75)
def _(rng, v):
    n = n_of(1.0)
    am = [0.6 + 0.4 * math.sin(TAU * 7 * i / SR) for i in range(n)]
    x = mul(osc(curve([(0, 80), (1, 120)], n), "sin"), mul(am, curve([(0, 0), (0.3, 1), (1, 0)], n)))
    add(x, whoosh(rng, 1.0, [(0, 300), (1, 2500)], 1.0), 0, 0.4)
    return reverb(x, 0.3, 0.5)


@event("vampire_lord.ambient", 2, 0.6)
def _(rng, v):
    x = voice(rng, 1.8, [(0, 75), (1, 85 + 5 * v)], [(0, "o"), (1, "u")], breath=0.6, rough=0.3, rough_hz=30, shift=0.8,
              amp=[(0, 0), (0.4, 1), (0.8, 0.8), (1, 0)])
    return reverb(x, 0.5, 0.7)


@event("vampire_lord.hurt", 2, 0.9)
def _(rng, v):
    x = voice(rng, 0.6, [(0, 130), (0.3, 180 + 10 * v), (1, 100)], [(0, "a"), (1, "o")], rough=0.5, rough_hz=40, breath=0.3, drv=1.5,
              shift=0.85, amp=[(0, 0), (0.05, 1), (0.6, 0.8), (1, 0)])
    return reverb(x, 0.3, 0.5)


@event("vampire_lord.death", 1, 0.95)
def _(rng, v):
    x = voice(rng, 2.5, [(0, 200), (0.2, 160), (1, 40)], [(0, "a"), (0.5, "o"), (1, "u")], rough=0.5, rough_hz=35, breath=0.4,
              drv=2.0, shift=0.85, amp=[(0, 0), (0.05, 1), (0.6, 0.85), (1, 0)])
    return reverb(x, 0.5, 0.8)


@event("vampire_lord.heartbeat", 1, 0.9)
def _(rng, v):
    x = thud(rng, 0.35, 70, 40, 0.1, 400)
    add(x, thud(rng, 0.3, 60, 35, 0.1, 400), 0.28, 0.8)
    add(x, zeros(n_of(0.9)))
    return x


# --- Goblins

def _goblin_syllable(rng, f, length, vowel="e", rough=0.15):
    return voice(rng, length, [(0, f), (0.5, f * 1.15), (1, f * 0.9)], vowel, rough=rough, rough_hz=50, breath=0.1, shift=1.15,
                 amp=[(0, 0), (0.1, 1), (0.6, 0.8), (1, 0)])


@event("goblin.ambient", 2, 0.55)
def _(rng, v):
    x = []
    t = 0.0
    for k in range(3 + v):
        s = _goblin_syllable(rng, rng.uniform(340, 460), rng.uniform(0.12, 0.2), rng.choice("ei"))
        add(x, s, t, 1.0)
        t += rng.uniform(0.2, 0.3)
    return x


@event("goblin.hurt", 2, 0.85)
def _(rng, v):
    return voice(rng, 0.35, [(0, 600 + 40 * v), (1, 400)], [(0, "i"), (1, "a")], rough=0.3, rough_hz=60, breath=0.1, shift=1.15,
                 amp=[(0, 0), (0.05, 1), (0.6, 0.8), (1, 0)])


@event("goblin.death", 1, 0.9)
def _(rng, v):
    x = voice(rng, 0.9, [(0, 500), (0.3, 450), (1, 150)], [(0, "i"), (1, "o")], rough=0.4, rough_hz=45, breath=0.2, shift=1.1,
              amp=[(0, 0), (0.05, 1), (0.6, 0.8), (1, 0)])
    add(x, thud(rng, 0.3, 120, 50, 0.2, 500), 0.7, 0.5)
    return x


@event("goblin.cackle", 1, 0.85)
def _(rng, v):
    x = []
    for k in range(7):
        f = 320 if k % 2 == 0 else 470
        add(x, _goblin_syllable(rng, f, 0.11, "e", 0.25), k * 0.17, 1.0)
    return x


@event("goblin_leader.ambient", 2, 0.6)
def _(rng, v):
    return voice(rng, 1.0, [(0, 150), (0.5, 170 + 10 * v), (1, 130)], [(0, "o"), (1, "a")], rough=0.5, rough_hz=38, breath=0.25,
                 shift=0.95, drv=1.0, amp=[(0, 0), (0.2, 1), (0.8, 0.8), (1, 0)])


@event("goblin_leader.hurt", 2, 0.9)
def _(rng, v):
    return voice(rng, 0.45, [(0, 200), (0.3, 230 + 10 * v), (1, 140)], [(0, "a"), (1, "o")], rough=0.5, rough_hz=45, breath=0.2,
                 shift=0.95, drv=1.5, amp=[(0, 0), (0.05, 1), (0.6, 0.8), (1, 0)])


@event("goblin_leader.death", 1, 0.95)
def _(rng, v):
    x = voice(rng, 1.3, [(0, 220), (1, 60)], [(0, "a"), (1, "u")], rough=0.5, rough_hz=40, breath=0.3, shift=0.95, drv=1.5,
              amp=[(0, 0), (0.05, 1), (0.6, 0.8), (1, 0)])
    add(x, thud(rng, 0.4, 100, 40, 0.3, 500), 1.0, 0.7)
    return x


@event("goblin_leader.roar", 1, 0.95)
def _(rng, v):
    x = voice(rng, 1.4, [(0, 120), (0.3, 220), (1, 90)], [(0, "o"), (0.5, "a"), (1, "o")], rough=0.6, rough_hz=34, breath=0.3,
              shift=0.95, drv=2.0, amp=[(0, 0), (0.1, 1), (0.7, 0.9), (1, 0)])
    return reverb(x, 0.25, 0.5)


# --- Ifrit

@event("ifrit.ambient", 2, 0.6)
def _(rng, v):
    x = voice(rng, 2.0, [(0, 60), (1, 70 + 5 * v)], [(0, "o"), (1, "a")], rough=0.8, rough_hz=18, breath=0.6, shift=0.8, drv=1.0,
              amp=[(0, 0), (0.3, 1), (0.8, 0.8), (1, 0)])
    add(x, bp(noise(n_of(2.0), rng), 350, 0.7), 0, 0.5)
    add(x, crackle(rng, 2.0, 25, 3500), 0, 0.6)
    return x


@event("ifrit.hurt", 2, 0.9)
def _(rng, v):
    x = voice(rng, 0.6, [(0, 150), (0.2, 230 + 15 * v), (1, 110)], [(0, "a"), (1, "o")], rough=0.6, rough_hz=30, breath=0.4, drv=1.5,
              shift=0.85, amp=[(0, 0), (0.05, 1), (0.6, 0.8), (1, 0)])
    add(x, whoosh(rng, 0.6, [(0, 2000), (1, 600)], 0.8), 0, 0.5)
    add(x, crackle(rng, 0.6, 40, 3500), 0, 0.5)
    return x


@event("ifrit.death", 1, 0.95)
def _(rng, v):
    x = voice(rng, 2.5, [(0, 160), (0.3, 130), (1, 40)], [(0, "a"), (0.6, "o"), (1, "u")], rough=0.6, rough_hz=25, breath=0.5, drv=2.5,
              shift=0.85, amp=[(0, 0), (0.05, 1), (0.6, 0.8), (1, 0)])
    add(x, whoosh(rng, 1.5, [(0, 1500), (1, 200)], 0.7), 0, 0.7)
    add(x, crackle(rng, 3.0, 45, 3000), 0, 0.7)
    return reverb(x, 0.3, 0.6)


@event("ifrit.fireball", 1, 0.85)
def _(rng, v):
    x = whoosh(rng, 0.8, [(0, 300), (1, 1800)], 0.8, [(0, 0), (0.5, 1), (1, 0)])
    add(x, thud(rng, 0.8, 120, 50, 0.1, 500), 0, 0.5)
    add(x, crackle(rng, 0.8, 50, 3500), 0, 0.4)
    return x


@event("ifrit.flames", 1, 0.8)
def _(rng, v):
    x = bp(noise(n_of(1.5), rng), 450, 0.6)
    x = mul(x, curve([(0, 0), (0.2, 1), (0.8, 0.8), (1, 0)], len(x)))
    add(x, crackle(rng, 1.5, 55, 3000), 0, 0.8)
    add(x, thud(rng, 1.5, 55, 45, 0, 300), 0, 0.5)
    return x


@event("ifrit.roar", 1, 0.95)
def _(rng, v):
    x = voice(rng, 2.2, [(0, 70), (0.3, 110), (1, 55)], [(0, "o"), (0.5, "a"), (1, "o")], rough=0.7, rough_hz=22, breath=0.5, drv=3.0,
              shift=0.8, amp=[(0, 0), (0.12, 1), (0.7, 0.9), (1, 0)])
    add(x, crackle(rng, 2.2, 40, 3200), 0, 0.6)
    return reverb(x, 0.25, 0.5)


# --- Aeon Dragon

@event("aeon.roar", 1, 0.95)
def _(rng, v):
    x = voice(rng, 3.0, [(0, 55), (0.3, 95), (1, 45)], [(0, "o"), (0.5, "a"), (1, "u")], rough=0.6, rough_hz=19, breath=0.35, drv=2.0,
              shift=0.7, amp=[(0, 0), (0.15, 1), (0.7, 0.9), (1, 0)])
    n = n_of(3.0)
    sweep = mul(osc(curve([(0, 400), (0.5, 1400), (1, 300)], n, exp=True), "sin"), curve([(0, 0), (0.5, 0.5), (1, 0)], n))
    add(x, sweep, 0, 0.25)
    return reverb(x, 0.4, 0.8)


@event("aeon.hurt", 2, 0.9)
def _(rng, v):
    x = voice(rng, 0.8, [(0, 100), (0.2, 160 + 10 * v), (1, 70)], [(0, "a"), (1, "o")], rough=0.5, rough_hz=24, breath=0.3, drv=1.5,
              shift=0.7, amp=[(0, 0), (0.06, 1), (0.6, 0.8), (1, 0)])
    return reverb(x, 0.3, 0.6)


@event("aeon.death", 1, 0.95)
def _(rng, v):
    x = voice(rng, 3.0, [(0, 110), (0.4, 90), (1, 30)], [(0, "a"), (0.5, "o"), (1, "u")], rough=0.6, rough_hz=17, breath=0.4, drv=2.0,
              shift=0.7, amp=[(0, 0), (0.06, 1), (0.6, 0.8), (1, 0)])
    n = n_of(3.0)
    sweep = mul(osc(curve([(0, 1200), (1, 80)], n, exp=True), "sin"), curve([(0, 0), (0.3, 0.6), (1, 0)], n))
    add(x, sweep, 0, 0.3)
    return reverb(x, 0.45, 0.85)


@event("aeon.warp", 1, 0.85)
def _(rng, v):
    n = n_of(0.9)
    up = mul(osc(curve([(0, 150), (1, 2200)], n, exp=True), "sin"), curve([(0, 0), (0.9, 1), (1, 0)], n))
    x = up
    # accelerating ticks, like a clock running away
    t = 0.0
    gap = 0.16
    while t < 0.8:
        tick = mul(hp(noise(n_of(0.03), rng), 2500), env_exp(n_of(0.03), 0.006))
        add(x, tick, t, 0.5)
        t += gap
        gap = max(0.03, gap * 0.8)
    return reverb(x, 0.35, 0.6)


@event("aeon.flap", 1, 0.85)
def _(rng, v):
    x = whoosh(rng, 1.0, [(0, 120), (0.4, 350), (1, 150)], 0.7, [(0, 0), (0.35, 1), (1, 0)])
    add(x, thud(rng, 0.6, 55, 30, 0.1, 300), 0.3, 0.6)
    return x


# --- Automatons

@event("automaton.step", 2, 0.65)
def _(rng, v):
    x = clank(rng, 700 + 120 * v, 0.14, 0.5)
    add(x, thud(rng, 0.12, 110, 60, 0.1, 500), 0, 0.5)
    return x


@event("automaton.hurt", 2, 0.85)
def _(rng, v):
    x = clank(rng, 520 + 80 * v, 0.45, 0.6)
    add(x, whirr(rng, 0.3, [(0, 600), (1, 200)], 30, 0.7), 0.05, 0.3)
    return x


@event("automaton.death", 1, 0.9)
def _(rng, v):
    x = whirr(rng, 1.4, [(0, 700), (1, 40)], 16, 0.6, amp=[(0, 0), (0.05, 1), (1, 0)])
    add(x, steam(rng, 1.0, 3500), 0.2, 0.4)
    for k, t in enumerate((0.9, 1.2, 1.45)):
        add(x, clank(rng, 400 - 50 * k, 0.4, 0.5), t, 0.7)
    return x


@event("automaton.ambient", 2, 0.4)
def _(rng, v):
    x = whirr(rng, 1.0, [(0, 90), (1, 100 + 5 * v)], 12, 0.7, cutoff=900)
    for k in range(4):
        add(x, scale(clank(rng, 1500, 0.05, 0.6), 0.5), 0.12 + 0.25 * k + 0.03 * v)
    return x


@event("automaton.shoot", 1, 0.8)
def _(rng, v):
    x = thud(rng, 0.2, 260, 90, 0.2, 1500)
    add(x, whoosh(rng, 0.35, [(0, 2500), (1, 900)], 1.2), 0.02, 0.6)
    add(x, clank(rng, 1100, 0.15, 0.5), 0, 0.4)
    return x


@event("automaton.saw", 1, 0.8)
def _(rng, v):
    x = whirr(rng, 0.45, [(0, 500), (0.5, 1800), (1, 700)], 40, 0.3, shape="saw", cutoff=4000, amp=[(0, 0), (0.15, 1), (0.8, 0.8), (1, 0)])
    add(x, whoosh(rng, 0.45, [(0, 1500), (1, 5000)], 1.5), 0, 0.4)
    return x


@event("creator.step", 2, 0.9)
def _(rng, v):
    x = thud(rng, 0.45, 85, 35, 0.3, 700)
    add(x, clank(rng, 260 + 30 * v, 0.4, 0.4), 0.02, 0.6)
    return x


@event("creator.hurt", 2, 0.9)
def _(rng, v):
    x = clank(rng, 220 + 40 * v, 0.7, 0.5)
    add(x, whirr(rng, 0.4, [(0, 300), (1, 80)], 25, 0.6), 0.05, 0.4)
    return reverb(x, 0.2, 0.4)


@event("creator.death", 1, 0.95)
def _(rng, v):
    x = whirr(rng, 2.2, [(0, 400), (1, 25)], 11, 0.7, amp=[(0, 0), (0.05, 1), (1, 0)])
    add(x, steam(rng, 2.0, 3000), 0.3, 0.5)
    for k, t in enumerate((1.2, 1.6, 1.9, 2.15, 2.35)):
        add(x, clank(rng, 300 - 40 * k, 0.5, 0.5), t, 0.8)
    add(x, thud(rng, 0.9, 70, 25, 0.3, 600), 2.3, 1.0)
    return reverb(x, 0.3, 0.7)


@event("creator.wake", 1, 0.95)
def _(rng, v):
    x = whirr(rng, 3.0, [(0, 40), (0.6, 140), (1, 220)], 9, 0.5, amp=[(0, 0), (0.3, 0.8), (0.9, 1), (1, 0)])
    add(x, steam(rng, 2.5, 3500, [(0, 0), (0.4, 1), (1, 0)]), 0.3, 0.6)
    for k in range(6):
        add(x, clank(rng, rng.uniform(250, 500), 0.3, 0.5), 0.2 + 0.4 * k, 0.5)
    add(x, voice(rng, 1.0, [(0, 55), (1, 70)], "o", breath=0.1, drv=2.0, amp=[(0, 0), (0.3, 1), (1, 0)]), 2.0, 0.6)
    return reverb(x, 0.3, 0.7)


@event("creator.gatling", 1, 0.8)
def _(rng, v):
    x = []
    for k in range(6):
        add(x, clank(rng, 900, 0.06, 0.7), k * 0.07, 0.7)
        add(x, thud(rng, 0.08, 220, 100, 0.2, 1500), k * 0.07, 0.5)
    return x


@event("creator.stomp", 1, 1.0)
def _(rng, v):
    x = thud(rng, 1.0, 70, 22, 0.4, 600)
    add(x, clank(rng, 200, 0.6, 0.5), 0, 0.6)
    add(x, whoosh(rng, 0.8, [(0, 800), (1, 150)], 0.7), 0, 0.5)
    return reverb(x, 0.25, 0.5)


@event("creator.summon", 1, 0.9)
def _(rng, v):
    x = clank(rng, 330, 0.9, 0.6)
    add(x, whirr(rng, 1.0, [(0, 120), (1, 400)], 14, 0.5), 0.1, 0.5)
    add(x, steam(rng, 0.7, 3500), 0.2, 0.4)
    return reverb(x, 0.25, 0.5)



# --- additions: more voices and moments

@event("black_frost.ambient", 3, 0.6)
def _(rng, v):
    x = voice(rng, 1.8, [(0, 85), (0.5, 100 + 8 * v), (1, 70)], [(0, "o"), (1, "a")], rough=0.6, rough_hz=20, breath=0.45, shift=0.75,
              amp=[(0, 0), (0.3, 1), (0.8, 0.8), (1, 0)])
    add(x, sparkle(rng, 1.8, 3, 3000, 6000, 0.3), 0.2, 0.2)
    return reverb(x, 0.4, 0.7)


@event("black_frost.hurt", 3, 0.9)
def _(rng, v):
    x = voice(rng, 0.7, [(0, 160), (0.2, 250 + 15 * v), (1, 120)], [(0, "a"), (1, "e")], rough=0.5, rough_hz=30, breath=0.3, drv=1.5,
              shift=0.8, amp=[(0, 0), (0.05, 1), (0.6, 0.8), (1, 0)])
    add(x, crackle(rng, 0.5, 60, 5000), 0.05, 0.4)
    return reverb(x, 0.3, 0.5)


@event("black_frost.death", 1, 0.95)
def _(rng, v):
    x = voice(rng, 2.6, [(0, 220), (0.3, 190), (1, 45)], [(0, "a"), (0.6, "o"), (1, "u")], rough=0.5, rough_hz=24, breath=0.4, drv=2.0,
              shift=0.8, amp=[(0, 0), (0.05, 1), (0.6, 0.85), (1, 0)])
    add(x, crackle(rng, 1.5, 70, 5500), 1.5, 0.5)
    add(x, sparkle(rng, 2.0, 10, 2500, 6000, 0.35), 1.0, 0.3)
    return reverb(x, 0.45, 0.8)


@event("black_frost.roar", 1, 0.95)
def _(rng, v):
    x = voice(rng, 2.4, [(0, 90), (0.3, 150), (1, 70)], [(0, "o"), (0.5, "a"), (1, "o")], rough=0.7, rough_hz=26, breath=0.5, drv=3.0,
              shift=0.75, amp=[(0, 0), (0.12, 1), (0.7, 0.9), (1, 0)])
    add(x, whoosh(rng, 2.0, [(0, 3000), (1, 6000)], 1.2), 0.1, 0.25)
    return reverb(x, 0.4, 0.7)


@event("black_frost.tame", 1, 0.8)
def _(rng, v):
    x = sparkle(rng, 1.8, 12, 1200, 3200, 0.5)
    n = n_of(1.8)
    pad = mul(osc(curve([(0, 220), (1, 330)], n), "sin"), curve([(0, 0), (0.3, 1), (1, 0)], n))
    add(x, pad, 0, 0.35)
    return reverb(x, 0.4, 0.7)


@event("frost.shatter", 1, 0.85)
def _(rng, v):
    x = crackle(rng, 0.9, 120, 3500)
    add(x, sparkle(rng, 0.9, 10, 3000, 7000, 0.15), 0, 0.5)
    add(x, mul(hp(noise(n_of(0.1), rng), 2000), env_exp(n_of(0.1), 0.02)), 0, 0.8)
    return x


@event("aeon_tamed.ambient", 3, 0.5)
def _(rng, v):
    x = voice(rng, 1.4, [(0, 110), (0.5, 130 + 8 * v), (1, 95)], [(0, "o"), (1, "a")], rough=0.4, rough_hz=22, breath=0.3, shift=0.8,
              amp=[(0, 0), (0.3, 1), (0.8, 0.8), (1, 0)])
    add(x, sparkle(rng, 1.4, 2, 2000, 4500, 0.2), 0.2, 0.2)
    return reverb(x, 0.3, 0.5)


@event("aeon_tamed.hurt", 3, 0.85)
def _(rng, v):
    return voice(rng, 0.55, [(0, 200), (0.2, 300 + 20 * v), (1, 150)], [(0, "a"), (1, "e")], rough=0.4, rough_hz=30, breath=0.2, drv=1.0,
                 shift=0.8, amp=[(0, 0), (0.05, 1), (0.6, 0.8), (1, 0)])


@event("aeon_tamed.death", 1, 0.9)
def _(rng, v):
    x = voice(rng, 2.0, [(0, 260), (0.3, 220), (1, 60)], [(0, "a"), (0.6, "o"), (1, "u")], rough=0.4, rough_hz=25, breath=0.35, drv=1.5,
              shift=0.8, amp=[(0, 0), (0.06, 1), (0.6, 0.85), (1, 0)])
    return reverb(x, 0.4, 0.7)


@event("dread_queen.attack", 2, 0.8)
def _(rng, v):
    x = whoosh(rng, 0.4, [(0, 800), (1, 3500)], 1.5, [(0, 0), (0.4, 1), (1, 0)])
    add(x, voice(rng, 0.3, [(0, 300), (1, 220)], "a", rough=0.4, breath=0.4, amp=[(0, 0), (0.1, 1), (1, 0)]), 0.05, 0.5)
    return x


@event("goblin.throw", 2, 0.7)
def _(rng, v):
    x = whoosh(rng, 0.3, [(0, 600), (1, 2200)], 1.0)
    add(x, _goblin_syllable(rng, 420 + 40 * v, 0.1, "o", 0.1), 0, 0.6)
    return x


@event("kraken.tentacle", 2, 0.9)
def _(rng, v):
    x = thud(rng, 0.6, 140, 45, 0.5, 900)
    add(x, bubbles(rng, 0.6, 5, 200, 700), 0.05, 0.5)
    add(x, voice(rng, 0.5, [(0, 120), (1, 70)], "o", rough=0.6, rough_hz=20, breath=0.3, shift=0.6, drv=1.5), 0, 0.6)
    return lp(x, 2500)


@event("werewolf.transform", 1, 0.85)
def _(rng, v):
    x = voice(rng, 1.6, [(0, 120), (0.4, 220), (1, 80)], [(0, "u"), (0.5, "a"), (1, "o")], rough=0.6, rough_hz=30, breath=0.4, shift=0.85, drv=1.5,
              amp=[(0, 0), (0.2, 1), (0.8, 0.8), (1, 0)])
    add(x, crackle(rng, 1.0, 25, 800), 0.2, 0.6)
    return x


@event("unicorn.heal", 2, 0.5)
def _(rng, v):
    x = sparkle(rng, 1.2, 8 + v, 1800, 4800, 0.4)
    n = n_of(1.2)
    pad = mul(osc(curve([(0, 392), (1, 523)], n), "sin"), curve([(0, 0), (0.3, 1), (1, 0)], n))
    add(x, pad, 0, 0.25)
    return reverb(x, 0.4, 0.6)


@event("creator.charge", 1, 0.95)
def _(rng, v):
    x = whirr(rng, 1.4, [(0, 60), (1, 380)], 8, 0.5, amp=[(0, 0), (0.3, 1), (1, 0.8)])
    add(x, steam(rng, 1.2, 3500), 0, 0.5)
    add(x, thud(rng, 0.5, 70, 30, 0.2, 500), 0.2, 0.6)
    return reverb(x, 0.2, 0.4)


@event("automaton.claim", 1, 0.8)
def _(rng, v):
    x = whirr(rng, 0.8, [(0, 100), (1, 600)], 10, 0.4, amp=[(0, 0), (0.2, 1), (1, 0)])
    add(x, clank(rng, 880, 0.3, 0.4), 0.55, 0.7)
    add(x, sparkle(rng, 0.8, 4, 2500, 5000, 0.1), 0.3, 0.3)
    return x


# ---------------------------------------------------------------- output


def sound_path(name, variant, variants):
    folder, _, leaf = name.partition(".")
    return "%s/%s%s" % (folder, leaf, (variant + 1) if variants > 1 else "")


def write_wav(path, samples):
    with wave.open(path, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(SR)
        w.writeframes(b"".join(struct.pack("<h", max(-32767, min(32767, int(s * 32767)))) for s in samples))


def main():
    prefix = sys.argv[1] if len(sys.argv) > 1 else ""
    sounds_dir = os.path.join(OUT, "sounds")
    tmp = tempfile.mkdtemp(prefix="iaf_sounds_")
    count = 0
    for name, (fn, variants, loud) in sorted(EVENTS.items()):
        if not name.startswith(prefix):
            continue
        for v in range(variants):
            rng = random.Random("%s/%d" % (name, v))
            samples = finish(fn(rng, v), loud)
            rel = sound_path(name, v, variants)
            wav = os.path.join(tmp, rel.replace("/", "_") + ".wav")
            ogg = os.path.join(sounds_dir, rel + ".ogg")
            os.makedirs(os.path.dirname(ogg), exist_ok=True)
            write_wav(wav, samples)
            subprocess.run(["ffmpeg", "-y", "-loglevel", "error", "-i", wav, "-ac", "1", "-c:a", "libvorbis", "-q:a", "3", ogg], check=True)
            count += 1
            print("%-32s %5.2fs  %s" % (rel, len(samples) / SR, "ok"))
    if prefix == "":
        data = {}
        for name, (fn, variants, loud) in sorted(EVENTS.items()):
            data[name] = {
                "subtitle": "subtitles.iaf_legends." + name,
                "sounds": ["iaf_legends:" + sound_path(name, v, variants) for v in range(variants)],
            }
        with open(os.path.join(OUT, "sounds.json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, indent=2)
            f.write("\n")
    print("%d files" % count)


if __name__ == "__main__":
    main()
