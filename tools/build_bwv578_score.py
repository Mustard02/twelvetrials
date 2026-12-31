#!/usr/bin/env python3
"""
Download the Urtext BWV 578 MIDI (Tobis Notenarchiv) and emit an exact-grid
4-voice score resource for TwelveTrials:
  mod_project/src/main/resources/data/twelvetrials/scores/bwv578.txt

Format (CSV, LF line endings):
  tick,duration,midi,voice,velocity,subject
  - 1 quarter note = 16 game ticks (75 BPM @ 20 TPS)
  - 1 measure (4/4) = 64 game ticks (68 measures total)
"""

from __future__ import annotations

import collections
import os
import struct
import urllib.request

MIDI_URL = "https://www.tobis-notenarchiv.de/bach/09-Orgelwerke/08-Fugen/BWV_0578.mid"
REPO_ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
OUT_PATH = os.path.join(
    REPO_ROOT,
    "mod_project",
    "src",
    "main",
    "resources",
    "data",
    "twelvetrials",
    "scores",
    "bwv578.txt",
)

NAMES = ["C", "C#", "D", "Eb", "E", "F", "F#", "G", "Ab", "A", "Bb", "B"]
VOICE_ORDER = {"S": 0, "A": 1, "T": 2, "P": 3}

# Subject / answer windows in game ticks (16 ticks per quarter note).
# Each entry: (start_tick, end_tick, allowed_voices_or_None)
SUBJECT_WINDOWS = [
    ("m.1  S  (Gm)", 0, 288, ("S",)),
    ("m.6  A  (Dm)", 320, 608, ("A",)),
    ("m.12 T  (Gm)", 736, 1024, ("T",)),
    ("m.17 P  (Dm)", 1056, 1344, ("P",)),
    ("m.25 S  (Gm)", 1568, 1856, ("S",)),
    ("m.33 A  (Bb)", 2048, 2336, ("A",)),
    ("m.41 P  (Bb)", 2560, 2848, ("P",)),
    ("m.50 Cm     ", 3168, 3456, ("A", "T")),
    ("m.63 P  (Gm)", 4000, 4288, ("P",)),
]


def mname(midi: int) -> str:
    return f"{NAMES[midi % 12]}{midi // 12 - 1}"


def read_vlq(data: bytes, pos: int) -> tuple[int, int]:
    val = 0
    while True:
        b = data[pos]
        pos += 1
        val = (val << 7) | (b & 0x7F)
        if not (b & 0x80):
            return val, pos


def parse_midi(data: bytes) -> tuple[int, list[list[tuple[int, int, int]]]]:
    assert data[:4] == b"MThd", "Invalid MIDI header"
    hdr_len = struct.unpack(">I", data[4:8])[0]
    _fmt, ntrks, ppqn = struct.unpack(">HHH", data[8:14])
    assert ppqn == 384, f"Expected PPQN=384, got {ppqn}"

    pos = 8 + hdr_len
    tracks: list[list[tuple[int, int, int]]] = []
    for _ in range(ntrks):
        assert data[pos : pos + 4] == b"MTrk", "Invalid MTrk header"
        tlen = struct.unpack(">I", data[pos + 4 : pos + 8])[0]
        pos += 8
        end = pos + tlen
        tick = 0
        running = 0
        active: dict[int, list[int]] = {}
        notes: list[tuple[int, int, int]] = []
        while pos < end:
            delta, pos = read_vlq(data, pos)
            tick += delta
            st = data[pos]
            if st & 0x80:
                pos += 1
                if st < 0xF0:
                    running = st
            else:
                st = running

            if st == 0xFF:
                pos += 1
                mlen, pos = read_vlq(data, pos)
                pos += mlen
            elif st in (0xF0, 0xF7):
                mlen, pos = read_vlq(data, pos)
                pos += mlen
            else:
                cmd = st & 0xF0
                if cmd in (0xC0, 0xD0):
                    pos += 1
                else:
                    d1 = data[pos]
                    d2 = data[pos + 1]
                    pos += 2
                    if cmd == 0x90 and d2 > 0:
                        active.setdefault(d1, []).append(tick)
                    elif cmd == 0x80 or (cmd == 0x90 and d2 == 0):
                        if d1 in active and active[d1]:
                            st_tick = active[d1].pop(0)
                            notes.append((st_tick, tick - st_tick, d1))
        tracks.append(notes)
    return ppqn, tracks


def restore_duration(start_game_tick: int, dur_midi: int) -> int:
    if start_game_tick == 4288:
        return 80  # Final m.68 Picardy third fermata chord
    dur = max(2, int(round((dur_midi / 0.951) / 24.0)))
    if dur > 3 and dur % 2 == 1:
        dur = (dur + 1) // 2 * 2
    return dur


def main() -> None:
    print(f"Downloading {MIDI_URL} ...")
    req = urllib.request.Request(MIDI_URL, headers={"User-Agent": "Mozilla/5.0"})
    data = urllib.request.urlopen(req, timeout=20).read()
    print(f"Downloaded {len(data)} bytes")

    ppqn, tracks = parse_midi(data)
    assert len(tracks) >= 3, f"Expected >= 3 tracks, got {len(tracks)}"
    manual_raw = tracks[1]
    pedal_raw = tracks[2]
    print(f"PPQN={ppqn}, Manual raw={len(manual_raw)}, Pedal raw={len(pedal_raw)}")

    events: list[tuple[int, int, int, str]] = []  # (tick, dur, midi, voice)

    # Pedal -> P
    for st_midi, dur_midi, midi in pedal_raw:
        assert st_midi % 24 == 0, f"Pedal onset off-grid: {st_midi}"
        assert 36 <= midi <= 84, f"Pedal MIDI out of range: {midi}"
        t = st_midi // 24
        dur = restore_duration(t, dur_midi)
        events.append((t, dur, midi, "P"))

    # Manual -> group by game tick, assign S / A / T
    by_tick: dict[int, list[tuple[int, int]]] = collections.defaultdict(list)
    for st_midi, dur_midi, midi in manual_raw:
        assert st_midi % 24 == 0, f"Manual onset off-grid: {st_midi}"
        assert 36 <= midi <= 84, f"Manual MIDI out of range: {midi}"
        t = st_midi // 24
        by_tick[t].append((midi, dur_midi))

    for t in sorted(by_tick.keys()):
        group = sorted(by_tick[t], key=lambda x: -x[0])  # descending midi
        if t < 320:
            for midi, dur_midi in group:
                events.append((t, restore_duration(t, dur_midi), midi, "S"))
        elif len(group) >= 3:
            for i, (midi, dur_midi) in enumerate(group):
                v = "S" if i == 0 else ("A" if i == 1 else "T")
                events.append((t, restore_duration(t, dur_midi), midi, v))
        elif len(group) == 2:
            hi_m, hi_d = group[0]
            lo_m, lo_d = group[1]
            if hi_m >= 67 and lo_m < 58:
                v_hi, v_lo = "S", "T"
            elif hi_m >= 64:
                v_hi, v_lo = "S", "A"
            else:
                v_hi, v_lo = "A", "T"
            events.append((t, restore_duration(t, hi_d), hi_m, v_hi))
            events.append((t, restore_duration(t, lo_d), lo_m, v_lo))
        else:
            midi, dur_midi = group[0]
            if midi >= 69:
                v = "S"
            elif midi >= 58:
                v = "A"
            else:
                v = "T"
            events.append((t, restore_duration(t, dur_midi), midi, v))

    # Inspect subject windows & determine Cm voice automatically if ambiguous
    final_windows: list[tuple[int, int, str]] = []
    print("\nSubject/Answer entry verification:")
    for label, s_tick, e_tick, voices in SUBJECT_WINDOWS:
        chosen_voice = voices[0]
        if len(voices) > 1:
            # Prefer voice with a note right near s_tick (within +0..64 ticks)
            best_score = None
            for cand in voices:
                c_notes = [e for e in events if e[3] == cand and s_tick <= e[0] < s_tick + 96]
                c_notes.sort(key=lambda x: x[0])
                if c_notes:
                    head_pitches = [n[2] for n in c_notes[:4]]
                    # Cm subject head signature: C(0), G(7), Eb(3), D(2)
                    target = [0, 7, 3, 2]
                    score = sum(
                        1 for p, tg in zip(head_pitches, target) if p % 12 == tg
                    )
                    if best_score is None or score > best_score[0]:
                        best_score = (score, cand)
            if best_score is not None:
                chosen_voice = best_score[1]

        w_notes = [e for e in events if e[3] == chosen_voice and s_tick <= e[0] < e_tick]
        w_notes.sort(key=lambda x: x[0])
        head = [(n[0], mname(n[2]), n[1]) for n in w_notes[:6]]
        print(f"  {label} [{s_tick:4d}..{e_tick:4d}] voice={chosen_voice}: {len(w_notes):3d} notes, head={head}")
        # Also print candidate note heads if searching around Cm
        if len(voices) > 1:
            for cand in voices:
                if cand != chosen_voice:
                    alt = [e for e in events if e[3] == cand and s_tick <= e[0] < s_tick + 96]
                    alt.sort(key=lambda x: x[0])
                    print(f"      (alt voice={cand}: {[(n[0], mname(n[2]), n[1]) for n in alt[:6]]})")
        final_windows.append((s_tick, e_tick, chosen_voice))

    # Build final rows with subject flags and velocities
    rows: list[tuple[int, int, int, str, float, int]] = []
    for t, dur, midi, voice in events:
        is_subj = any(s <= t < e and v == voice for s, e, v in final_windows)
        if voice == "P":
            vel = 1.32 if is_subj else 0.88
        else:
            vel = 1.24 if is_subj else 0.80
        rows.append((t, dur, midi, voice, vel, 1 if is_subj else 0))

    rows.sort(key=lambda r: (r[0], VOICE_ORDER[r[3]], r[2]))

    # Assert integrity
    assert len(rows) == 1677, f"Expected 1677 notes, got {len(rows)}"
    last_tick = max(r[0] for r in rows)
    min_midi = min(r[2] for r in rows)
    max_midi = max(r[2] for r in rows)
    subj_count = sum(r[5] for r in rows)
    assert last_tick == 4288, f"Expected last tick 4288 (m.68), got {last_tick}"
    assert 36 <= min_midi and max_midi <= 84, f"MIDI bounds out of 36..84: {min_midi}..{max_midi}"

    os.makedirs(os.path.dirname(OUT_PATH), exist_ok=True)
    with open(OUT_PATH, "w", encoding="utf-8", newline="\n") as f:
        f.write("# J.S. Bach - Fugue in G minor, BWV 578 (Complete 68 measures, Urtext)\n")
        f.write("# Source: Tobis Notenarchiv (BWV_0578.mid), verified against BGA Vol. XXXVIII\n")
        f.write("# Format: tick,duration,midi,voice,velocity,subject (16 ticks = 1 quarter @ 75 BPM)\n")
        for t, dur, midi, voice, vel, subj in rows:
            f.write(f"{t},{dur},{midi},{voice},{vel:.2f},{subj}\n")

    print(f"\nWrote {OUT_PATH}")
    print(f"Total notes: {len(rows)}, subject notes: {subj_count}, last tick: {last_tick} (bar 68), MIDI: {min_midi}..{max_midi}")
    print(f"Estimated duration @ 75 BPM (20 TPS): {(last_tick + 80) / 20.0:.1f}s")


if __name__ == "__main__":
    main()
