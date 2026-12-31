#!/usr/bin/env python3
"""
Synthesize mono 3D-spatialized Baroque Cathedral Pipe Organ and Concert Grand Piano
OGG Vorbis samples for TwelveTrials (Minecraft 1.20.1).

Outputs 16 mono 32kHz OGG files under:
  mod_project/src/main/resources/assets/twelvetrials/sounds/organ/
"""

from __future__ import annotations

import array
import math
import os
import random
import shutil
import subprocess
import tempfile
import time
import wave

SAMPLE_RATE = 32000
TWO_PI = 2.0 * math.pi

REPO_ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
OUT_DIR = os.path.join(
    REPO_ROOT,
    "mod_project",
    "src",
    "main",
    "resources",
    "assets",
    "twelvetrials",
    "sounds",
    "organ",
)

FFMPEG_CANDIDATE = r"C:\Users\jiajielan\AppData\Local\Microsoft\WinGet\Links\ffmpeg.exe"

ROOTS = [
    ("c2", 36, 65.4064),
    ("c3", 48, 130.8128),
    ("c4", 60, 261.6256),
    ("c5", 72, 523.2511),
]

# Baroque pipe harmonic amplitudes: (harmonic_multiple, amplitude)
# Register-weighted so c2 is warm and foundational, c4/c5 are clear Principal.
ORGAN_HARMONICS = {
    "c2": [
        (1, 1.00), (2, 0.72), (3, 0.44), (4, 0.34),
        (5, 0.16), (6, 0.20), (8, 0.13), (10, 0.06), (12, 0.05),
    ],
    "c3": [
        (1, 1.00), (2, 0.68), (3, 0.38), (4, 0.32),
        (5, 0.12), (6, 0.17), (8, 0.10), (12, 0.03),
    ],
    "c4": [
        (1, 1.00), (2, 0.60), (3, 0.30), (4, 0.26),
        (5, 0.08), (6, 0.12), (8, 0.07),
    ],
    "c5": [
        (1, 1.00), (2, 0.46), (3, 0.20), (4, 0.16),
        (6, 0.07),
    ],
}

# Warm stone-absorbed spectrum for the zero-attack vault halo bloom.
HALO_HARMONICS = {
    "c2": [(1, 1.00), (2, 0.44), (3, 0.20), (4, 0.08)],
    "c3": [(1, 1.00), (2, 0.38), (3, 0.16), (4, 0.06)],
    "c4": [(1, 1.00), (2, 0.30), (3, 0.12), (4, 0.04)],
    "c5": [(1, 1.00), (2, 0.24), (3, 0.08), (4, 0.02)],
}

# Concert grand piano initial harmonic profile + decay rate factor per partial.
PIANO_HARMONICS = {
    "c2": [
        (1, 1.00, 1.00), (2, 0.62, 1.30), (3, 0.38, 1.75), (4, 0.24, 2.30),
        (5, 0.15, 3.00), (6, 0.10, 3.80), (7, 0.06, 4.70), (8, 0.04, 5.60),
    ],
    "c3": [
        (1, 1.00, 1.00), (2, 0.56, 1.35), (3, 0.30, 1.90), (4, 0.19, 2.55),
        (5, 0.11, 3.30), (6, 0.07, 4.20), (8, 0.03, 5.80),
    ],
    "c4": [
        (1, 1.00, 1.00), (2, 0.48, 1.45), (3, 0.22, 2.15), (4, 0.12, 3.00),
        (5, 0.06, 4.00), (6, 0.03, 5.20),
    ],
    "c5": [
        (1, 1.00, 1.00), (2, 0.36, 1.65), (3, 0.14, 2.60), (4, 0.06, 3.80),
        (5, 0.025, 5.20),
    ],
}


def find_ffmpeg() -> str:
    if os.path.isfile(FFMPEG_CANDIDATE):
        return FFMPEG_CANDIDATE
    found = shutil.which("ffmpeg")
    if found:
        return found
    raise FileNotFoundError("ffmpeg not found on PATH or at WinGet Links path")


def build_wavetable(harmonics: list[tuple[int, float]], freq: float, size: int = 2048) -> list[float]:
    nyquist_limit = SAMPLE_RATE * 0.44
    valid = [(h, a) for h, a in harmonics if freq * h < nyquist_limit]
    if not valid:
        valid = [(1, 1.0)]
    table = [0.0] * size
    # Fixed golden-angle-like phases avoid sharp spike peaks while staying smooth.
    inv_size = TWO_PI / size
    for i in range(size):
        base = i * inv_size
        s = 0.0
        for h, amp in valid:
            s += amp * math.sin(base * h + 0.37 * (h - 1))
        table[i] = s
    peak = max(abs(x) for x in table) or 1.0
    inv_peak = 1.0 / peak
    return [x * inv_peak for x in table]


def apply_schroeder_reverb(
    dry: list[float],
    rt60: float,
    wet_mix: float,
    damp: float = 0.44,
) -> list[float]:
    """
    4 parallel damped feedback comb filters (< 44ms mutually prime delays)
    followed by 2 series allpass diffusers (5.0ms, 1.7ms).
    Produces smooth stone-vault reverb with zero discrete bouncing-ball echoes.
    """
    comb_ms = (29.7, 37.1, 41.1, 43.7)
    comb_lens = [max(16, int(SAMPLE_RATE * ms / 1000.0)) for ms in comb_ms]
    comb_bufs = [[0.0] * n for n in comb_lens]
    comb_idxs = [0] * 4
    comb_lps = [0.0] * 4
    comb_gs = [min(0.92, 10.0 ** (-3.0 * (n / SAMPLE_RATE) / rt60)) for n in comb_lens]

    ap_ms = (5.0, 1.7)
    ap_lens = [max(8, int(SAMPLE_RATE * ms / 1000.0)) for ms in ap_ms]
    ap_bufs = [[0.0] * n for n in ap_lens]
    ap_idxs = [0] * 2
    ap_g = 0.68

    dry_mix = 1.0 - wet_mix * 0.45
    one_minus_damp = 1.0 - damp

    c0_buf, c1_buf, c2_buf, c3_buf = comb_bufs
    c0_len, c1_len, c2_len, c3_len = comb_lens
    c0_g, c1_g, c2_g, c3_g = comb_gs
    c0_i = c1_i = c2_i = c3_i = 0
    c0_lp = c1_lp = c2_lp = c3_lp = 0.0

    a0_buf, a1_buf = ap_bufs
    a0_len, a1_len = ap_lens
    a0_i = a1_i = 0

    out = [0.0] * len(dry)
    for idx, x in enumerate(dry):
        # 4 parallel low-pass damped comb filters
        o0 = c0_buf[c0_i]
        c0_lp = o0 * one_minus_damp + c0_lp * damp
        c0_buf[c0_i] = x + c0_lp * c0_g
        c0_i += 1
        if c0_i == c0_len:
            c0_i = 0

        o1 = c1_buf[c1_i]
        c1_lp = o1 * one_minus_damp + c1_lp * damp
        c1_buf[c1_i] = x + c1_lp * c1_g
        c1_i += 1
        if c1_i == c1_len:
            c1_i = 0

        o2 = c2_buf[c2_i]
        c2_lp = o2 * one_minus_damp + c2_lp * damp
        c2_buf[c2_i] = x + c2_lp * c2_g
        c2_i += 1
        if c2_i == c2_len:
            c2_i = 0

        o3 = c3_buf[c3_i]
        c3_lp = o3 * one_minus_damp + c3_lp * damp
        c3_buf[c3_i] = x + c3_lp * c3_g
        c3_i += 1
        if c3_i == c3_len:
            c3_i = 0

        y = 0.25 * (o0 + o1 + o2 + o3)

        # 2 series allpass diffusers
        bo0 = a0_buf[a0_i]
        v0 = y + ap_g * bo0
        a0_buf[a0_i] = v0
        y = bo0 - ap_g * v0
        a0_i += 1
        if a0_i == a0_len:
            a0_i = 0

        bo1 = a1_buf[a1_i]
        v1 = y + ap_g * bo1
        a1_buf[a1_i] = v1
        y = bo1 - ap_g * v1
        a1_i += 1
        if a1_i == a1_len:
            a1_i = 0

        out[idx] = x * dry_mix + y * wet_mix

    return out


def synth_organ_sample(
    root_name: str,
    freq: float,
    total_s: float,
    attack_s: float,
    hold_s: float,
    release_s: float,
    detune: float,
    harmonics: list[tuple[int, float]],
    rt60: float,
    wet_mix: float,
    damp: float,
    chiff_amp: float,
    breath_mod_amp: float,
    seed: int,
    sin2_attack: bool = False,
) -> list[float]:
    n_samples = int(SAMPLE_RATE * total_s)
    tbl_size = 2048
    tbl_mask = tbl_size - 1
    table = build_wavetable(harmonics, freq, tbl_size)

    inc1 = freq * (1.0 - detune) * tbl_size / SAMPLE_RATE
    inc2 = freq * (1.0 + detune) * tbl_size / SAMPLE_RATE
    ph1 = 0.0
    ph2 = 317.0  # decorrelated initial phase

    attack_n = max(1, int(SAMPLE_RATE * attack_s))
    hold_end_n = attack_n + max(1, int(SAMPLE_RATE * hold_s))
    rel_n = max(1, int(SAMPLE_RATE * release_s))
    rel_end_n = hold_end_n + rel_n
    chiff_n = int(SAMPLE_RATE * 0.035)

    rng = random.Random(seed)
    chiff_lp = 0.0
    dry = [0.0] * n_samples
    pi = math.pi
    mod_omega = TWO_PI * 1.8 / SAMPLE_RATE

    for i in range(n_samples):
        if i >= rel_end_n:
            break
        if i < attack_n:
            u = i / attack_n
            if sin2_attack:
                s = math.sin(u * (pi * 0.5))
                env = s * s
            else:
                env = 0.5 - 0.5 * math.cos(pi * u)
        elif i < hold_end_n:
            env = 1.0
        else:
            u = (i - hold_end_n) / rel_n
            env = (0.5 + 0.5 * math.cos(pi * u)) * math.exp(-1.1 * u)

        # Linearly interpolated twin-pipe wavetable chorus
        p1 = int(ph1)
        f1 = ph1 - p1
        s1 = table[p1 & tbl_mask] * (1.0 - f1) + table[(p1 + 1) & tbl_mask] * f1
        p2 = int(ph2)
        f2 = ph2 - p2
        s2 = table[p2 & tbl_mask] * (1.0 - f2) + table[(p2 + 1) & tbl_mask] * f2
        ph1 += inc1
        ph2 += inc2

        val = 0.5 * (s1 + s2)
        if breath_mod_amp > 0.0:
            val *= 1.0 + breath_mod_amp * math.sin(mod_omega * i)

        # Gentle pipe-speech air chiff only in first 35ms (skip for halo)
        if chiff_amp > 0.0 and i < chiff_n:
            cu = i / chiff_n
            noise = rng.uniform(-1.0, 1.0)
            chiff_lp = chiff_lp * 0.80 + noise * 0.20
            cenv = math.sin(pi * cu)
            val += chiff_lp * chiff_amp * cenv

        dry[i] = val * env

    return apply_schroeder_reverb(dry, rt60=rt60, wet_mix=wet_mix, damp=damp)


def synth_piano_sample(root_name: str, freq: float, total_s: float) -> list[float]:
    n_samples = int(SAMPLE_RATE * total_s)
    partials = [
        (h, amp, decay_mul)
        for h, amp, decay_mul in PIANO_HARMONICS[root_name]
        if freq * h < SAMPLE_RATE * 0.44
    ]
    base_decay = {"c2": 1.65, "c3": 1.95, "c4": 2.40, "c5": 3.00}[root_name]
    attack_n = max(1, int(SAMPLE_RATE * 0.008))

    # 3-string unison detuning (-0.06%, 0, +0.06%)
    detunes = (-0.0006, 0.0, 0.0006)
    nyquist_inv = TWO_PI / SAMPLE_RATE
    # Precompute angular velocities and per-sample decay multipliers per partial
    partial_data = []
    for h, amp, d_mul in partials:
        decay_rate = base_decay * d_mul
        env_step = math.exp(-decay_rate / SAMPLE_RATE)
        # Subtle acoustic string warmth / inharmonicity
        inharm = 1.0 + 0.00012 * (h * h - 1)
        omegas = [freq * h * inharm * (1.0 + d) * nyquist_inv for d in detunes]
        partial_data.append((amp, env_step, omegas))

    dry = [0.0] * n_samples
    pi = math.pi
    envs = [p[0] for p in partial_data]
    steps = [p[1] for p in partial_data]
    p_omegas = [p[2] for p in partial_data]
    p_phases = [[0.0, 0.45, 0.90] for _ in partial_data]

    for i in range(n_samples):
        if i < attack_n:
            u = i / attack_n
            atk = 0.5 - 0.5 * math.cos(pi * u)
        else:
            atk = 1.0

        val = 0.0
        for k in range(len(partial_data)):
            e = envs[k]
            om = p_omegas[k]
            ph = p_phases[k]
            s = math.sin(ph[0]) + math.sin(ph[1]) + math.sin(ph[2])
            ph[0] += om[0]
            ph[1] += om[1]
            ph[2] += om[2]
            val += s * (e * (1.0 / 3.0))
            envs[k] = e * steps[k]

        dry[i] = val * atk

    return apply_schroeder_reverb(dry, rt60=1.10, wet_mix=0.26, damp=0.46)


def finalize_and_encode(
    samples: list[float],
    out_ogg_path: str,
    ffmpeg_bin: str,
    target_peak: float = 0.76,
) -> None:
    n = len(samples)
    fade_n = min(n, int(SAMPLE_RATE * 0.025))
    pi = math.pi
    for i in range(fade_n):
        idx = n - fade_n + i
        u = i / fade_n
        samples[idx] *= 0.5 + 0.5 * math.cos(pi * u)
    if n > 0:
        samples[-1] = 0.0

    peak = max(abs(x) for x in samples) or 1.0
    scale = (target_peak / peak) * 32767.0
    pcm = array.array("h")
    for x in samples:
        v = int(round(x * scale))
        if v > 32767:
            v = 32767
        elif v < -32768:
            v = -32768
        pcm.append(v)

    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as tf:
        wav_path = tf.name
    try:
        with wave.open(wav_path, "wb") as wf:
            wf.setnchannels(1)
            wf.setsampwidth(2)
            wf.setframerate(SAMPLE_RATE)
            wf.writeframes(pcm.tobytes())

        cmd = [
            ffmpeg_bin,
            "-y",
            "-loglevel", "error",
            "-i", wav_path,
            "-ac", "1",
            "-c:a", "libvorbis",
            "-q:a", "6",
            out_ogg_path,
        ]
        subprocess.run(cmd, check=True)
    finally:
        if os.path.exists(wav_path):
            os.remove(wav_path)


def main() -> None:
    t0 = time.perf_counter()
    os.makedirs(OUT_DIR, exist_ok=True)
    ffmpeg_bin = find_ffmpeg()
    print(f"Using ffmpeg: {ffmpeg_bin}")
    print(f"Output dir:   {OUT_DIR}")

    total_bytes = 0
    generated = []

    for root_name, midi, freq in ROOTS:
        # 1. organ_short
        key = f"organ_short_{root_name}"
        samples = synth_organ_sample(
            root_name=root_name,
            freq=freq,
            total_s=1.20,
            attack_s=0.024,
            hold_s=0.190,
            release_s=0.220,
            detune=0.0009,
            harmonics=ORGAN_HARMONICS[root_name],
            rt60=1.05,
            wet_mix=0.36,
            damp=0.45,
            chiff_amp=0.045,
            breath_mod_amp=0.0,
            seed=1000 + midi,
        )
        out_path = os.path.join(OUT_DIR, f"{key}.ogg")
        finalize_and_encode(samples, out_path, ffmpeg_bin)
        sz = os.path.getsize(out_path)
        total_bytes += sz
        generated.append((key, sz))
        print(f"  [OK] {key}.ogg ({sz / 1024:.1f} KB)")

        # 2. organ_long
        key = f"organ_long_{root_name}"
        samples = synth_organ_sample(
            root_name=root_name,
            freq=freq,
            total_s=2.50,
            attack_s=0.042,
            hold_s=0.980,
            release_s=0.420,
            detune=0.0011,
            harmonics=ORGAN_HARMONICS[root_name],
            rt60=1.55,
            wet_mix=0.42,
            damp=0.46,
            chiff_amp=0.032,
            breath_mod_amp=0.003,
            seed=2000 + midi,
        )
        out_path = os.path.join(OUT_DIR, f"{key}.ogg")
        finalize_and_encode(samples, out_path, ffmpeg_bin)
        sz = os.path.getsize(out_path)
        total_bytes += sz
        generated.append((key, sz))
        print(f"  [OK] {key}.ogg ({sz / 1024:.1f} KB)")

        # 3. organ_halo (zero-attack 180ms sin^2 slow-swell stone-vault reverb bloom)
        key = f"organ_halo_{root_name}"
        samples = synth_organ_sample(
            root_name=root_name,
            freq=freq,
            total_s=2.35,
            attack_s=0.180,
            hold_s=0.550,
            release_s=0.520,
            detune=0.0018,
            harmonics=HALO_HARMONICS[root_name],
            rt60=1.85,
            wet_mix=0.68,
            damp=0.52,
            chiff_amp=0.0,
            breath_mod_amp=0.0025,
            seed=3000 + midi,
            sin2_attack=True,
        )
        out_path = os.path.join(OUT_DIR, f"{key}.ogg")
        finalize_and_encode(samples, out_path, ffmpeg_bin)
        sz = os.path.getsize(out_path)
        total_bytes += sz
        generated.append((key, sz))
        print(f"  [OK] {key}.ogg ({sz / 1024:.1f} KB)")

        # 4. piano
        key = f"piano_{root_name}"
        piano_len = 2.10 if root_name in ("c2", "c3") else 1.80
        samples = synth_piano_sample(root_name=root_name, freq=freq, total_s=piano_len)
        out_path = os.path.join(OUT_DIR, f"{key}.ogg")
        finalize_and_encode(samples, out_path, ffmpeg_bin)
        sz = os.path.getsize(out_path)
        total_bytes += sz
        generated.append((key, sz))
        print(f"  [OK] {key}.ogg ({sz / 1024:.1f} KB)")

    elapsed = time.perf_counter() - t0
    print(f"\nGenerated {len(generated)} files, total {total_bytes / 1024:.1f} KB ({total_bytes / (1024 * 1024):.2f} MB) in {elapsed:.1f}s")


if __name__ == "__main__":
    main()
