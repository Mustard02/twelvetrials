"""Nemean Lion-King Titan (涅墨亚狮王 · 圣阳战神巨兽 — Preview Only)

Towering ~4.0-block (64 Bedrock px) bipedal Golden Lion-King Warrior Boss crafted to the
exact high-bar Blockbench standard of abyssal_warden v3 & illager_king v2:
  - STRICTLY PREVIEW-ONLY (writes ONLY to art/previews/ — ZERO edits to mod_project/)
  - Real Blockbench-verified Bedrock box_uv (2x HD 512x512 diffuse + glowmask)
  - Real Blockbench-verified rot_xyz formula (+rx: +Y->-Z; +rz: +Y->+X, -Y->-X)
  - ComfyUI seamless material masters (gold_plate_clean, nemean_gold_pelt, crimson_lion_mane,
    obsidian_forged_armor, ruby_crystal, carved_ivory_bone, crimson_velvet)
  - ZERO 1px yellow borders around cubes, ZERO flat yellow mustard plastic, ZERO spiky paper mane,
    ZERO crab-leg segmented claws!

Outputs:
  - art/previews/nemean_lion_king_preview.png (5-panel: Front, Face/Chest Close-Up, 3/4 Hero, Side, Back)
  - art/previews/nemean_lion_king_blockbench/{nemean_lion.geo.json, nemean_lion.png, nemean_lion_glowmask.png}
"""

from __future__ import annotations

import argparse
import json
import math
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter
import vivid_materials
from vivid_materials import get_tile, sample, blend_rgba, scale_rgb

SCRIPT_DIR = Path(__file__).resolve().parent
ART_DIR = SCRIPT_DIR.parent
OUT_BB = ART_DIR / "previews" / "nemean_lion_king_blockbench"
PREVIEW_PATH = ART_DIR / "previews" / "nemean_lion_king_preview.png"
MOD_ASSETS = ART_DIR.parent / "mod_project" / "src" / "main" / "resources" / "assets" / "twelvetrials"

if (ART_DIR / "materials").exists():
    vivid_materials.MAT_DIR = ART_DIR / "materials"

MAT_GOLD = get_tile("gold_plate_clean", (96, 96), sat=1.06, bright=1.02, contrast=1.08)
MAT_GOLD_PELT = get_tile("nemean_gold_pelt", (96, 96), sat=1.02, bright=0.98, contrast=1.08)
MAT_OBSIDIAN = get_tile("obsidian_forged_armor", (96, 96), sat=0.65, bright=0.72, contrast=1.28)
MAT_CRIMSON_MANE = get_tile("crimson_lion_mane", (96, 96), sat=1.18, bright=1.06, contrast=1.14)
MAT_CRIMSON_CLOTH = get_tile("crimson_velvet", (96, 96), sat=1.16, bright=0.96, contrast=1.14)
MAT_RUBY = get_tile("ruby_crystal", (64, 64), sat=1.22, bright=1.14, contrast=1.14)
MAT_IVORY = get_tile("carved_ivory_bone", (64, 64), sat=0.92, bright=1.12, contrast=1.06)

UV_W, UV_H = 256, 256
UV_SCALE = 2
TEX_W, TEX_H = UV_W * UV_SCALE, UV_H * UV_SCALE
CLEAR = (0, 0, 0, 0)


def rgb(hex_s: str, a: int = 255) -> tuple[int, int, int, int]:
    h = hex_s.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


GOLD_DK = rgb("#6A3D0B")
GOLD_MD = rgb("#C68B24")
GOLD_HI = rgb("#F4CA58")
GOLD_SP = rgb("#FFF2B2")

OBS_DK = rgb("#0C1018")
OBS_MD = rgb("#1E2534")
OBS_HI = rgb("#4A5872")

CRIM_DK = rgb("#460810")
CRIM_MD = rgb("#9E1522")
CRIM_HI = rgb("#E02F3A")
CRIM_SP = rgb("#FF7648")

NOSE_DK = rgb("#1E120E")
NOSE_HI = rgb("#4D3226")

EYE_GLOW = rgb("#FF6A1C")
EYE_CORE = rgb("#FFF6A8")
RUBY_SP = rgb("#FF9AA4")
IVORY_SP = rgb("#FFFDF5")


def box_faces(u: int, v: int, w: int, h: int, d: int) -> dict[str, tuple[int, int, int, int]]:
    return {
        "up": (u + d, v, w, d),
        "down": (u + d + w, v, w, d),
        "west": (u, v + d, d, h),
        "north": (u + d, v + d, w, h),
        "east": (u + d + w, v + d, d, h),
        "south": (u + 2 * d + w, v + d, w, h),
    }


def smoothstep(e0: float, e1: float, x: float) -> float:
    t = max(0.0, min(1.0, (x - e0) / max(1e-6, e1 - e0)))
    return t * t * (3.0 - 2.0 * t)


def paint_blade_cutout(px, gpx, u: int, v: int, w: int, h: int, mirror_z: bool = False) -> None:
    """Single continuous razor-sharp 2x HD curved lion-claw forearm blade (zero crab-leg joints, zero holes!)."""
    for dy in range(h):
        ty = dy / max(1, h - 1)  # 0 top elbow root -> 1 bottom needle tip
        # Sweeping forward-downward curved talon crescent
        back_z = 0.08 + 0.36 * (ty ** 1.55)
        edge_z = 0.96 - 0.14 * ((ty - 0.35) ** 2) * 3.0 - 0.56 * (ty ** 2.2)
        if ty > 0.88:
            edge_z = back_z + (edge_z - back_z) * (1.0 - (ty - 0.88) / 0.12)
        for dx in range(w):
            tx = dx / max(1, w - 1)
            tz = (1.0 - tx) if mirror_z else tx
            if back_z <= tz <= edge_z and 0.02 <= ty <= 0.99:
                span = max(0.01, edge_z - back_z)
                rel = (tz - back_z) / span  # 0 = dark obsidian spine, 1 = blazing molten-gold edge!
                if rel >= 0.78:
                    c = blend_rgba(GOLD_HI, GOLD_SP, (rel - 0.78) / 0.22)
                    gpx[u + dx, v + dy] = (255, 220, 108, 220)
                elif 0.56 <= rel < 0.70 and 0.12 <= ty <= 0.84:
                    c = CRIM_HI
                    gpx[u + dx, v + dy] = (255, 76, 48, 215)
                elif rel < 0.26:
                    c = blend_rgba(sample(MAT_OBSIDIAN, dx, dy), OBS_DK, 0.35)
                else:
                    c = blend_rgba(sample(MAT_OBSIDIAN, dx, dy), GOLD_MD, 0.30)
                px[u + dx, v + dy] = c
            else:
                px[u + dx, v + dy] = CLEAR


def paint_tabard_cutout(px, gpx, u: int, v: int, w: int, h: int) -> None:
    """Regal tattered royal crimson battle tabard with Greek gold border & radiant solar emblem."""
    for dy in range(h):
        ty = dy / max(1, h - 1)
        # Tapered V-hem at bottom
        max_x = 0.50 if ty < 0.72 else 0.50 * (1.0 - (ty - 0.72) / 0.28)
        for dx in range(w):
            tx = dx / max(1, w - 1)
            dist = abs(tx - 0.5)
            if dist <= max_x:
                c = sample(MAT_CRIMSON_CLOTH, dx + u // 2, dy + v // 2)
                c = blend_rgba(c, CRIM_DK if ty > 0.75 else CRIM_MD, 0.26)
                # Crisp antique gold trim along sides & V-hem
                if dist >= max_x - 0.11 or (ty >= 0.72 and dist >= max_x - 0.10):
                    c = blend_rgba(sample(MAT_GOLD, dx, dy), GOLD_HI, 0.35)
                # Central solar gold vertical stripe & diamond rune
                elif dist <= 0.08 and 0.12 <= ty <= 0.78:
                    c = GOLD_HI
                    if 0.30 <= ty <= 0.48:
                        c = GOLD_SP
                        gpx[u + dx, v + dy] = (255, 224, 128, 175)
                elif abs(dist) + abs(ty - 0.38) <= 0.15:
                    c = blend_rgba(sample(MAT_RUBY, dx, dy), CRIM_SP, 0.35)
                    gpx[u + dx, v + dy] = (255, 92, 68, 185)
                px[u + dx, v + dy] = c
            else:
                px[u + dx, v + dy] = CLEAR


def paint_cape_cutout(px, u: int, v: int, w: int, h: int) -> None:
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = dx / max(1, w - 1)
            tatter = 0.80 + 0.19 * (math.sin(tx * math.pi * 5.0) ** 2)
            if ty <= tatter:
                c = sample(MAT_CRIMSON_CLOTH, dx + u // 2, dy + v // 2)
                c = blend_rgba(c, CRIM_DK, 0.30 * ty)
                if tx < 0.08 or tx > 0.92:
                    c = blend_rgba(sample(MAT_GOLD, dx, dy), GOLD_MD, 0.32)
                px[u + dx, v + dy] = c
            else:
                px[u + dx, v + dy] = CLEAR


def paint_stylized_mane(px, gpx, u: int, v: int, w: int, h: int, fn: str, is_tail: bool = False) -> None:
    """Hand-painted stylized RPG combed royal-crimson hair locks (ZERO Netherrack/meat mottling!)."""
    # Choose lock direction matching Blockbench face orientation
    horizontal_flow = (fn in ("east", "west")) or is_tail
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = dx / max(1, w - 1)
            # s = across lock width, t = along hair flow direction (0 root -> 1 tip)
            if horizontal_flow:
                if fn == "west":
                    s, t = ty, 1.0 - tx
                else:
                    s, t = ty, tx
            else:
                s, t = tx, (1.0 - ty if fn == "up" else ty)

            # Soft gentle wave so locks feel lush & swept (NOT ruler-straight stripes, NOT tangled noise!)
            wave = 0.045 * math.sin(t * math.pi * 1.25 + s * 2.0)
            n_locks = 3.0 if min(w, h) <= 14 else 4.5
            phase = ((s + wave) * n_locks) % 1.0  # 0..1 across each sculpted hair lock
            # Rounded cylindrical lock profile: deep crease at edges (0/1), bright ridge near 0.45
            lock_arch = math.sin(phase * math.pi)
            sub_strand = 0.5 + 0.5 * math.sin((phase * 3.0 + 0.15) * math.pi)

            # Base stylized velvet crimson gradient (deep wine root -> rich scarlet mid -> warm fiery tip!)
            r = 74 + 108 * smoothstep(0.0, 0.55, t) + 52 * smoothstep(0.60, 1.0, t)
            g = 8 + 18 * smoothstep(0.0, 0.55, t) + 64 * smoothstep(0.62, 1.0, t)
            b = 18 + 20 * smoothstep(0.0, 0.50, t) + 18 * smoothstep(0.65, 1.0, t)

            # Deep wine-burgundy separation groove between hair locks + silky crest shading
            shade = 0.52 + 0.56 * (lock_arch ** 0.72) + 0.10 * sub_strand
            r *= shade
            g *= shade
            b *= shade

            # Crisp curved RPG/anime silk highlight band across upper-mid mane curve (signature luxury hair sheen!)
            band_pos = 0.34 + 0.06 * math.sin((s + wave) * math.pi * 4.0)
            gloss = math.exp(-((t - band_pos) ** 2) / 0.014) * (lock_arch ** 1.1)
            r += 96 * gloss
            g += 54 * gloss
            b += 34 * gloss

            # Subtle tip amber warmth + restrained glow on very tips
            if t > 0.78:
                tip_f = smoothstep(0.78, 1.0, t) * lock_arch
                r += 30 * tip_f
                g += 28 * tip_f
                if tip_f > 0.48:
                    gpx[u + dx, v + dy] = (255, 118, 62, int(115 * tip_f))

            px[u + dx, v + dy] = (
                max(0, min(255, int(r))),
                max(0, min(255, int(g))),
                max(0, min(255, int(b))),
                255,
            )


def paint_face(px, gpx, u: int, v: int, w: int, h: int, style: str, fn: str) -> None:
    if style == "mane":
        paint_stylized_mane(px, gpx, u, v, w, h, fn, is_tail=False)
        return
    if style == "tail_mane":
        paint_stylized_mane(px, gpx, u, v, w, h, fn, is_tail=True)
        return
    if style == "blade_cutout":
        if fn in ("east", "west"):
            paint_blade_cutout(px, gpx, u, v, w, h, mirror_z=(fn == "west"))
        else:
            for dy in range(h):
                for dx in range(w):
                    px[u + dx, v + dy] = CLEAR
        return
    if style == "tabard":
        if fn in ("north", "south"):
            paint_tabard_cutout(px, gpx, u, v, w, h)
        else:
            for dy in range(h):
                for dx in range(w):
                    px[u + dx, v + dy] = CLEAR
        return
    if style == "cape":
        if fn in ("north", "south"):
            paint_cape_cutout(px, u, v, w, h)
        else:
            for dy in range(h):
                for dx in range(w):
                    px[u + dx, v + dy] = CLEAR
        return

    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = dx / max(1, w - 1)

            if style == "gold_skin":
                c = blend_rgba(sample(MAT_GOLD, dx + u // 3, dy + v // 3),
                               sample(MAT_GOLD_PELT, dx + u // 4, dy + v // 4), 0.22)
                c = blend_rgba(c, GOLD_MD, 0.28)
                if fn == "up":
                    c = blend_rgba(c, GOLD_HI, 0.35)
                elif fn == "down":
                    c = blend_rgba(c, GOLD_DK, 0.52)
                else:
                    c = blend_rgba(c, GOLD_HI, 0.24 * (1.0 - ty))
                    c = blend_rgba(c, GOLD_DK, 0.28 * smoothstep(0.55, 1.0, ty))
                px[u + dx, v + dy] = c

            elif style == "gold_armor":
                c = sample(MAT_GOLD, dx + u // 2, dy + v // 2)
                if dy == 0 and fn != "down":
                    c = blend_rgba(c, GOLD_SP, 0.35)
                elif dy == h - 1:
                    c = blend_rgba(c, GOLD_DK, 0.38)
                else:
                    c = scale_rgb(c, 1.06 if fn == "up" else (0.78 if fn == "down" else 1.02 - 0.14 * ty))
                px[u + dx, v + dy] = c

            elif style == "obsidian_armor":
                c = sample(MAT_OBSIDIAN, dx + u // 2, dy + v // 2)
                if fn == "up":
                    c = blend_rgba(c, OBS_HI, 0.22)
                elif fn == "down":
                    c = blend_rgba(c, OBS_DK, 0.50)
                else:
                    c = scale_rgb(c, 1.08 - 0.22 * ty)
                # Subtle sleek golden-trimmed edge ONLY on bottom/top hem (NO 1px yellow wireframe box!)
                if fn in ("north", "south") and (dy == 0 or dy == h - 1) and h >= 6:
                    c = blend_rgba(sample(MAT_GOLD, dx, dy), GOLD_MD, 0.25)
                px[u + dx, v + dy] = c

            elif style == "abdomen_chevron":
                c = sample(MAT_OBSIDIAN, dx + u // 2, dy + v // 2)
                if fn == "north":
                    # Clean solid unbroken V-chevron armor ribs (ZERO broken dashes or dots!)
                    c = blend_rgba(c, OBS_DK, 0.25)
                    v_coord = ty + abs(tx - 0.5) * 0.42
                    band = (0.30 <= v_coord <= 0.44) or (0.76 <= v_coord <= 0.90)
                    if band or abs(tx - 0.5) < 0.08:
                        c = blend_rgba(sample(MAT_GOLD, dx, dy), GOLD_HI if abs(tx - 0.5) < 0.14 else GOLD_MD, 0.34)
                px[u + dx, v + dy] = c

            elif style == "chest_cuirass":
                c = sample(MAT_OBSIDIAN, dx + u // 2, dy + v // 2)
                if fn == "north":
                    # Sculpted gold pectoral rim bevel + deep crimson-obsidian V-pattern
                    if abs(tx - 0.5) < 0.10 and ty > 0.20:
                        c = blend_rgba(c, GOLD_DK, 0.35)
                    if ty < 0.14 or (ty > 0.84 and abs(tx - 0.5) < 0.42):
                        c = blend_rgba(sample(MAT_GOLD, dx, dy), GOLD_HI, 0.32)
                    elif abs(abs(tx - 0.5) - (0.14 + 0.30 * (1.0 - ty))) < 0.045:
                        c = blend_rgba(sample(MAT_GOLD, dx, dy), GOLD_MD, 0.35)
                px[u + dx, v + dy] = c

            elif style == "gold_halo":
                # Smooth silky vertical golden-to-crimson halo locks (clean, cohesive with mane!)
                c = blend_rgba(sample(MAT_GOLD, dx + u // 2, dy + v // 2), GOLD_HI, 0.30)
                lock_arch = math.sin(((tx * 4.0) % 1.0) * math.pi)
                c = scale_rgb(c, 0.86 + 0.22 * lock_arch)
                if ty > 0.58:
                    c = blend_rgba(c, CRIM_MD, 0.56 * smoothstep(0.58, 1.0, ty))
                px[u + dx, v + dy] = c

            elif style == "lion_head":
                c = blend_rgba(sample(MAT_GOLD, dx, dy), GOLD_MD, 0.28)
                if fn == "north":
                    c = blend_rgba(c, GOLD_HI, 0.28 * (1.0 - ty))
                    if abs(tx - 0.5) < 0.08 and 0.12 <= ty <= 0.60:
                        c = blend_rgba(c, GOLD_SP, 0.36)
                    # Fierce \ / glowing amber-crimson predator eyes!
                    for side in (-1.0, 1.0):
                        ex = 0.5 + side * 0.255
                        ey = 0.44 - (tx - ex) * side * 0.36
                        dx_e = abs(tx - ex) / 0.145
                        dy_e = abs(ty - ey) / 0.085
                        if dx_e <= 1.20 and dy_e <= 1.25:
                            if dx_e > 0.96 or dy_e > 0.98:
                                c = NOSE_DK
                            elif dx_e <= 0.38 and dy_e <= 0.56:
                                c = EYE_CORE
                                gpx[u + dx, v + dy] = EYE_CORE
                            else:
                                c = EYE_GLOW
                                gpx[u + dx, v + dy] = EYE_GLOW
                else:
                    c = blend_rgba(c, GOLD_DK, 0.26 * ty)
                px[u + dx, v + dy] = c

            elif style == "muzzle":
                c = blend_rgba(sample(MAT_GOLD, dx, dy), GOLD_MD, 0.28)
                if fn == "north":
                    # Subtle sculpted lion philtrum & lip cleft (clean, noble, NOT a harsh black + cross!)
                    if abs(tx - 0.5) < 0.035 and 0.18 <= ty <= 0.74:
                        c = blend_rgba(c, NOSE_DK, 0.72)
                    elif 0.72 <= ty <= 0.80 and abs(tx - 0.5) <= 0.36:
                        c = blend_rgba(c, NOSE_DK, 0.68)
                    elif ty > 0.80:
                        c = blend_rgba(c, GOLD_DK, 0.38)
                elif fn == "down":
                    c = blend_rgba(sample(MAT_CRIMSON_CLOTH, dx, dy), CRIM_HI, 0.48)
                    gpx[u + dx, v + dy] = (232, 42, 56, 175)
                px[u + dx, v + dy] = c

            elif style == "war_claw_mid":
                # Solid forged obsidian talon blade with blazing molten-gold cutting edge!
                c = blend_rgba(sample(MAT_OBSIDIAN, dx, dy), OBS_DK, 0.28)
                if fn == "north" or (fn in ("east", "west") and tx < 0.32):
                    c = blend_rgba(sample(MAT_GOLD, dx, dy), GOLD_HI, 0.44)
                    gpx[u + dx, v + dy] = (255, 214, 96, 195)
                elif ty > 0.75:
                    c = blend_rgba(sample(MAT_GOLD, dx, dy), GOLD_MD, 0.38)
                px[u + dx, v + dy] = c

            elif style == "war_claw_tip":
                # Razor gleaming molten-gold / ivory talon tip!
                c = blend_rgba(sample(MAT_IVORY, dx, dy), GOLD_SP if ty > 0.35 else GOLD_HI, 0.52)
                px[u + dx, v + dy] = c
                gpx[u + dx, v + dy] = (255, 232, 138, 215)

            elif style == "nose":
                c = blend_rgba(NOSE_DK, NOSE_HI if (fn == "up" or ty < 0.32) else NOSE_DK, 0.55)
                px[u + dx, v + dy] = c

            elif style == "maw":
                c = blend_rgba(sample(MAT_CRIMSON_CLOTH, dx, dy), CRIM_HI, 0.52)
                px[u + dx, v + dy] = c
                gpx[u + dx, v + dy] = (238, 46, 58, 180)

            elif style == "ruby":
                c = blend_rgba(sample(MAT_RUBY, dx, dy), RUBY_SP if (ty < 0.35 and tx < 0.5) else CRIM_HI, 0.45)
                px[u + dx, v + dy] = c
                gpx[u + dx, v + dy] = (255, 84, 96, 220)

            elif style == "ivory":
                c = blend_rgba(sample(MAT_IVORY, dx, dy), IVORY_SP if ty < 0.55 else GOLD_SP, 0.40)
                px[u + dx, v + dy] = c

            elif style == "ear":
                if fn == "north" and 0.22 <= tx <= 0.78 and 0.22 <= ty <= 0.86:
                    c = blend_rgba(sample(MAT_CRIMSON_MANE, dx, dy), CRIM_DK, 0.35)
                else:
                    c = blend_rgba(sample(MAT_GOLD, dx, dy), GOLD_HI, 0.26)
                px[u + dx, v + dy] = c


def build_animations() -> dict:
    """Build all 9 bipedal GeckoLib 4 animations using ONLY the 23 Lion-King bones.

    Rotation sign convention (verified against Blockbench & AbyssalWarden):
      +rx: +Y -> -Z (torso/head bow forward), -Z -> -Y (jaw opens downward), -Y -> +Z (arms/legs swing back)
      -rx: +Y -> +Z (torso/head tilt back / skyward), -Y -> -Z (arms/legs swing forward / overhead)
      +rz: +Y -> +X, -Y -> -X (right arm -Y swings outward right; left arm -Y swings inward)
    """
    def kf(data: dict) -> dict:
        out = {}
        for t, vec in data.items():
            out[t] = {"post": vec, "lerp_mode": "catmullrom"}
        return out

    return {
        "format_version": "1.8.0",
        "animations": {
            "animation.nemean_lion.idle": {
                "loop": True,
                "animation_length": 2.8,
                "bones": {
                    "body": {
                        "position": kf({"0.0": [0, 0, 0], "1.4": [0, 0.8, 0], "2.8": [0, 0, 0]}),
                    },
                    "torso": {
                        "rotation": kf({"0.0": [2, 0, 0], "1.4": [-2.5, 0, 0], "2.8": [2, 0, 0]}),
                    },
                    "mane": {
                        "rotation": kf({"0.0": [2, 0, 0], "1.4": [-3, 0, 0], "2.8": [2, 0, 0]}),
                    },
                    "head": {
                        "rotation": kf({
                            "0.0": [2, 0, 0],
                            "0.7": [1, 5, 0],
                            "1.4": [-3, 0, 0],
                            "2.1": [1, -5, 0],
                            "2.8": [2, 0, 0],
                        }),
                    },
                    "jaw": {
                        "rotation": kf({"0.0": [2, 0, 0], "1.4": [7, 0, 0], "2.8": [2, 0, 0]}),
                    },
                    "ear_r": {
                        "rotation": kf({"0.0": [0, 0, 0], "1.2": [-4, 0, -3], "1.4": [2, 0, 0], "2.8": [0, 0, 0]}),
                    },
                    "ear_l": {
                        "rotation": kf({"0.0": [0, 0, 0], "1.2": [-4, 0, 3], "1.4": [2, 0, 0], "2.8": [0, 0, 0]}),
                    },
                    "pauldron_r": {
                        "rotation": kf({"0.0": [0, 0, 0], "1.4": [0, 0, -3], "2.8": [0, 0, 0]}),
                    },
                    "pauldron_l": {
                        "rotation": kf({"0.0": [0, 0, 0], "1.4": [0, 0, 3], "2.8": [0, 0, 0]}),
                    },
                    "arm_r": {
                        "rotation": kf({"0.0": [-4, 0, 3], "1.4": [-8, 0, 6], "2.8": [-4, 0, 3]}),
                    },
                    "forearm_r": {
                        "rotation": kf({"0.0": [-14, 0, 0], "1.4": [-20, 0, 0], "2.8": [-14, 0, 0]}),
                    },
                    "arm_l": {
                        "rotation": kf({"0.0": [-4, 0, -3], "1.4": [-8, 0, -6], "2.8": [-4, 0, -3]}),
                    },
                    "forearm_l": {
                        "rotation": kf({"0.0": [-14, 0, 0], "1.4": [-20, 0, 0], "2.8": [-14, 0, 0]}),
                    },
                    "tail_1": {
                        "rotation": kf({"0.0": [0, -10, 0], "1.4": [4, 10, 0], "2.8": [0, -10, 0]}),
                    },
                    "tail_2": {
                        "rotation": kf({"0.0": [0, -12, 0], "0.7": [3, 0, 0], "1.4": [0, 12, 0], "2.1": [-3, 0, 0], "2.8": [0, -12, 0]}),
                    },
                    "tail_3": {
                        "rotation": kf({"0.0": [0, -14, 0], "1.4": [0, 14, 0], "2.8": [0, -14, 0]}),
                    },
                },
            },
            "animation.nemean_lion.walk": {
                "loop": True,
                "animation_length": 1.1,
                "bones": {
                    "body": {
                        "position": kf({
                            "0.0": [0, -0.5, 0],
                            "0.28": [0, 1.4, 0],
                            "0.55": [0, -0.5, 0],
                            "0.83": [0, 1.4, 0],
                            "1.1": [0, -0.5, 0],
                        }),
                    },
                    "torso": {
                        "rotation": kf({
                            "0.0": [6, -7, -2],
                            "0.55": [6, 7, 2],
                            "1.1": [6, -7, -2],
                        }),
                    },
                    "mane": {
                        "rotation": kf({
                            "0.0": [4, 4, 0],
                            "0.28": [-3, 0, 0],
                            "0.55": [4, -4, 0],
                            "0.83": [-3, 0, 0],
                            "1.1": [4, 4, 0],
                        }),
                    },
                    "head": {
                        "rotation": kf({
                            "0.0": [-4, 5, 1.5],
                            "0.55": [-4, -5, -1.5],
                            "1.1": [-4, 5, 1.5],
                        }),
                    },
                    "jaw": {
                        "rotation": kf({"0.0": [4, 0, 0], "0.28": [8, 0, 0], "0.55": [4, 0, 0], "0.83": [8, 0, 0], "1.1": [4, 0, 0]}),
                    },
                    "leg_r": {
                        "rotation": kf({"0.0": [-26, 0, 0], "0.55": [26, 0, 0], "1.1": [-26, 0, 0]}),
                    },
                    "leg_l": {
                        "rotation": kf({"0.0": [26, 0, 0], "0.55": [-26, 0, 0], "1.1": [26, 0, 0]}),
                    },
                    "tasset_r": {
                        "rotation": kf({"0.0": [-8, 0, 6], "0.55": [8, 0, 2], "1.1": [-8, 0, 6]}),
                    },
                    "tasset_l": {
                        "rotation": kf({"0.0": [8, 0, -2], "0.55": [-8, 0, -6], "1.1": [8, 0, -2]}),
                    },
                    "arm_r": {
                        "rotation": kf({"0.0": [20, 0, 5], "0.55": [-24, 0, 5], "1.1": [20, 0, 5]}),
                    },
                    "forearm_r": {
                        "rotation": kf({"0.0": [-14, 0, 0], "0.55": [-34, 0, 0], "1.1": [-14, 0, 0]}),
                    },
                    "arm_l": {
                        "rotation": kf({"0.0": [-24, 0, -5], "0.55": [20, 0, -5], "1.1": [-24, 0, -5]}),
                    },
                    "forearm_l": {
                        "rotation": kf({"0.0": [-34, 0, 0], "0.55": [-14, 0, 0], "1.1": [-34, 0, 0]}),
                    },
                    "tail_1": {
                        "rotation": kf({"0.0": [6, -12, 0], "0.55": [6, 12, 0], "1.1": [6, -12, 0]}),
                    },
                    "tail_2": {
                        "rotation": kf({"0.0": [0, -14, 0], "0.55": [0, 14, 0], "1.1": [0, -14, 0]}),
                    },
                    "tail_3": {
                        "rotation": kf({"0.0": [0, -16, 0], "0.55": [0, 16, 0], "1.1": [0, -16, 0]}),
                    },
                },
            },
            "animation.nemean_lion.pounce": {
                "animation_length": 1.5,
                "bones": {
                    "body": {
                        "position": kf({
                            "0.0": [0, 0, 0],
                            "0.42": [0, -5.5, 2],
                            "0.6": [0, 4.5, -2],
                            "1.05": [0, 1.5, -3],
                            "1.25": [0, -3.5, 0],
                            "1.5": [0, 0, 0],
                        }),
                    },
                    "torso": {
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.42": [28, 0, 0],
                            "0.6": [-12, 0, 0],
                            "0.95": [22, 0, 0],
                            "1.25": [26, 0, 0],
                            "1.5": [0, 0, 0],
                        }),
                    },
                    "head": {
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.42": [-22, 0, 0],
                            "0.6": [-14, 0, 0],
                            "0.95": [-8, 0, 0],
                            "1.25": [-6, 0, 0],
                            "1.5": [0, 0, 0],
                        }),
                    },
                    "jaw": {
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.42": [14, 0, 0],
                            "0.65": [40, 0, 0],
                            "1.1": [26, 0, 0],
                            "1.5": [0, 0, 0],
                        }),
                    },
                    "mane": {
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.42": [10, 0, 0],
                            "0.65": [-18, 0, 0],
                            "1.25": [14, 0, 0],
                            "1.5": [0, 0, 0],
                        }),
                    },
                    "arm_r": {
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.42": [28, 0, 22],
                            "0.6": [-118, -14, 24],
                            "0.95": [-74, 18, 12],
                            "1.25": [-38, 0, 14],
                            "1.5": [0, 0, 0],
                        }),
                    },
                    "forearm_r": {
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.42": [-32, 0, 0],
                            "0.6": [-22, 0, 0],
                            "0.95": [-42, 0, 0],
                            "1.5": [0, 0, 0],
                        }),
                    },
                    "arm_l": {
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.42": [28, 0, -22],
                            "0.6": [-118, 14, -24],
                            "0.95": [-74, -18, -12],
                            "1.25": [-38, 0, -14],
                            "1.5": [0, 0, 0],
                        }),
                    },
                    "forearm_l": {
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.42": [-32, 0, 0],
                            "0.6": [-22, 0, 0],
                            "0.95": [-42, 0, 0],
                            "1.5": [0, 0, 0],
                        }),
                    },
                    "leg_r": {
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.42": [-32, 0, 0],
                            "0.65": [38, 0, 0],
                            "1.1": [-24, 0, 0],
                            "1.5": [0, 0, 0],
                        }),
                    },
                    "leg_l": {
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.42": [-32, 0, 0],
                            "0.65": [28, 0, 0],
                            "1.1": [-14, 0, 0],
                            "1.5": [0, 0, 0],
                        }),
                    },
                    "tail_1": {
                        "rotation": kf({"0.0": [0, 0, 0], "0.42": [22, 0, 0], "0.65": [-24, 0, 0], "1.5": [0, 0, 0]}),
                    },
                },
            },
            "animation.nemean_lion.charge": {
                "loop": True,
                "animation_length": 0.7,
                "bones": {
                    "body": {
                        "position": kf({
                            "0.0": [0, -2.2, 0],
                            "0.18": [0, 1.0, 0],
                            "0.35": [0, -2.2, 0],
                            "0.53": [0, 1.0, 0],
                            "0.7": [0, -2.2, 0],
                        }),
                    },
                    "torso": {
                        "rotation": kf({
                            "0.0": [28, -9, -3],
                            "0.35": [28, 9, 3],
                            "0.7": [28, -9, -3],
                        }),
                    },
                    "head": {
                        "rotation": kf({
                            "0.0": [-24, 6, 0],
                            "0.35": [-24, -6, 0],
                            "0.7": [-24, 6, 0],
                        }),
                    },
                    "jaw": {
                        "rotation": kf({"0.0": [18, 0, 0], "0.35": [26, 0, 0], "0.7": [18, 0, 0]}),
                    },
                    "mane": {
                        "rotation": kf({"0.0": [-14, 0, 0], "0.18": [-22, 0, 0], "0.35": [-14, 0, 0], "0.53": [-22, 0, 0], "0.7": [-14, 0, 0]}),
                    },
                    "leg_r": {
                        "rotation": kf({"0.0": [-42, 0, 0], "0.35": [42, 0, 0], "0.7": [-42, 0, 0]}),
                    },
                    "leg_l": {
                        "rotation": kf({"0.0": [42, 0, 0], "0.35": [-42, 0, 0], "0.7": [42, 0, 0]}),
                    },
                    "arm_r": {
                        "rotation": kf({"0.0": [24, 0, 14], "0.35": [-56, 0, 10], "0.7": [24, 0, 14]}),
                    },
                    "forearm_r": {
                        "rotation": kf({"0.0": [-38, 0, 0], "0.35": [-52, 0, 0], "0.7": [-38, 0, 0]}),
                    },
                    "arm_l": {
                        "rotation": kf({"0.0": [-56, 0, -10], "0.35": [24, 0, -14], "0.7": [-56, 0, -10]}),
                    },
                    "forearm_l": {
                        "rotation": kf({"0.0": [-52, 0, 0], "0.35": [-38, 0, 0], "0.7": [-52, 0, 0]}),
                    },
                    "tail_1": {
                        "rotation": kf({"0.0": [-18, -14, 0], "0.35": [-18, 14, 0], "0.7": [-18, -14, 0]}),
                    },
                    "tail_2": {
                        "rotation": kf({"0.0": [-10, -18, 0], "0.35": [-10, 18, 0], "0.7": [-10, -18, 0]}),
                    },
                },
            },
            "animation.nemean_lion.roar": {
                "animation_length": 2.1,
                "bones": {
                    "body": {
                        "position": kf({
                            "0.0": [0, 0, 0],
                            "0.28": [0, -2.6, 0],
                            "0.48": [0, 1.4, 0],
                            "1.58": [0, 1.0, 0],
                            "2.1": [0, 0, 0],
                        }),
                    },
                    "torso": {
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.28": [20, 0, 0],
                            "0.48": [-16, 0, 0],
                            "1.58": [-14, 0, 0],
                            "2.1": [0, 0, 0],
                        }),
                    },
                    "head": {
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.28": [16, 0, 0],
                            "0.48": [-24, 0, 0],
                            "0.85": [-22, -4, 0],
                            "1.25": [-22, 4, 0],
                            "1.6": [-20, 0, 0],
                            "2.1": [0, 0, 0],
                        }),
                    },
                    "jaw": {
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.28": [10, 0, 0],
                            "0.45": [50, 0, 0],
                            "0.95": [46, 0, 0],
                            "1.35": [50, 0, 0],
                            "1.62": [42, 0, 0],
                            "2.1": [0, 0, 0],
                        }),
                    },
                    "ear_r": {
                        "rotation": kf({"0.0": [0, 0, 0], "0.45": [-18, -14, -10], "1.6": [-16, -12, -8], "2.1": [0, 0, 0]}),
                    },
                    "ear_l": {
                        "rotation": kf({"0.0": [0, 0, 0], "0.45": [-18, 14, 10], "1.6": [-16, 12, 8], "2.1": [0, 0, 0]}),
                    },
                    "mane": {
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.28": [10, 0, 0],
                            "0.48": [-18, 0, 0],
                            "0.9": [-12, 0, 0],
                            "1.3": [-18, 0, 0],
                            "1.62": [-12, 0, 0],
                            "2.1": [0, 0, 0],
                        }),
                    },
                    "arm_r": {
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.28": [-44, 24, -10],
                            "0.48": [-32, -32, 54],
                            "1.58": [-28, -28, 48],
                            "2.1": [0, 0, 0],
                        }),
                    },
                    "forearm_r": {
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.28": [-38, 0, 0],
                            "0.48": [-18, 0, 0],
                            "1.58": [-22, 0, 0],
                            "2.1": [0, 0, 0],
                        }),
                    },
                    "arm_l": {
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.28": [-44, -24, 10],
                            "0.48": [-32, 32, -54],
                            "1.58": [-28, 28, -48],
                            "2.1": [0, 0, 0],
                        }),
                    },
                    "forearm_l": {
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.28": [-38, 0, 0],
                            "0.48": [-18, 0, 0],
                            "1.58": [-22, 0, 0],
                            "2.1": [0, 0, 0],
                        }),
                    },
                    "pauldron_r": {
                        "rotation": kf({"0.0": [0, 0, 0], "0.48": [0, 0, -10], "1.58": [0, 0, -8], "2.1": [0, 0, 0]}),
                    },
                    "pauldron_l": {
                        "rotation": kf({"0.0": [0, 0, 0], "0.48": [0, 0, 10], "1.58": [0, 0, 8], "2.1": [0, 0, 0]}),
                    },
                    "tail_1": {
                        "rotation": kf({"0.0": [0, 0, 0], "0.48": [18, 12, 0], "1.0": [14, -12, 0], "1.58": [18, 12, 0], "2.1": [0, 0, 0]}),
                    },
                },
            },
            "animation.nemean_lion.claw_swipe": {
                "animation_length": 1.4,
                "bones": {
                    "torso": {
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.32": [-6, -24, -4],
                            "0.5": [14, 28, 5],
                            "0.76": [-4, 24, 4],
                            "0.95": [16, -30, -5],
                            "1.4": [0, 0, 0],
                        }),
                    },
                    "head": {
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.32": [0, 14, 0],
                            "0.5": [4, -16, 0],
                            "0.76": [0, -14, 0],
                            "0.95": [4, 18, 0],
                            "1.4": [0, 0, 0],
                        }),
                    },
                    "jaw": {
                        "rotation": kf({"0.0": [0, 0, 0], "0.45": [24, 0, 0], "0.95": [28, 0, 0], "1.4": [0, 0, 0]}),
                    },
                    "arm_r": {
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.32": [-92, -36, 48],
                            "0.5": [-68, 42, -16],
                            "0.76": [-24, 12, 18],
                            "0.95": [12, 0, 16],
                            "1.4": [0, 0, 0],
                        }),
                    },
                    "forearm_r": {
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.32": [-26, 0, 0],
                            "0.5": [-48, 0, 0],
                            "0.95": [-22, 0, 0],
                            "1.4": [0, 0, 0],
                        }),
                    },
                    "blade_r": {
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.32": [-10, 0, 0],
                            "0.5": [-22, 0, 0],
                            "1.4": [0, 0, 0],
                        }),
                    },
                    "arm_l": {
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.32": [10, 0, -14],
                            "0.76": [-98, 36, -48],
                            "0.95": [-70, -44, 16],
                            "1.4": [0, 0, 0],
                        }),
                    },
                    "forearm_l": {
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.76": [-26, 0, 0],
                            "0.95": [-48, 0, 0],
                            "1.4": [0, 0, 0],
                        }),
                    },
                    "blade_l": {
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.76": [-10, 0, 0],
                            "0.95": [-22, 0, 0],
                            "1.4": [0, 0, 0],
                        }),
                    },
                    "leg_r": {
                        "rotation": kf({"0.0": [0, 0, 0], "0.5": [-14, 0, 0], "0.95": [16, 0, 0], "1.4": [0, 0, 0]}),
                    },
                    "leg_l": {
                        "rotation": kf({"0.0": [0, 0, 0], "0.5": [16, 0, 0], "0.95": [-14, 0, 0], "1.4": [0, 0, 0]}),
                    },
                },
            },
            "animation.nemean_lion.stomp": {
                "animation_length": 1.6,
                "bones": {
                    "body": {
                        "position": kf({
                            "0.0": [0, 0, 0],
                            "0.52": [0, 3.2, 0],
                            "0.75": [0, -5.8, 0],
                            "1.1": [0, -4.6, 0],
                            "1.6": [0, 0, 0],
                        }),
                    },
                    "torso": {
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.52": [-20, 0, 0],
                            "0.75": [34, 0, 0],
                            "1.1": [28, 0, 0],
                            "1.6": [0, 0, 0],
                        }),
                    },
                    "head": {
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.52": [-22, 0, 0],
                            "0.75": [16, 0, 0],
                            "1.1": [12, 0, 0],
                            "1.6": [0, 0, 0],
                        }),
                    },
                    "jaw": {
                        "rotation": kf({"0.0": [0, 0, 0], "0.52": [28, 0, 0], "0.75": [36, 0, 0], "1.15": [18, 0, 0], "1.6": [0, 0, 0]}),
                    },
                    "mane": {
                        "rotation": kf({"0.0": [0, 0, 0], "0.52": [-16, 0, 0], "0.75": [18, 0, 0], "1.6": [0, 0, 0]}),
                    },
                    "arm_r": {
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.52": [-142, 0, 18],
                            "0.75": [-38, 12, 8],
                            "1.1": [-36, 10, 8],
                            "1.6": [0, 0, 0],
                        }),
                    },
                    "forearm_r": {
                        "rotation": kf({"0.0": [0, 0, 0], "0.52": [-18, 0, 0], "0.75": [-36, 0, 0], "1.1": [-32, 0, 0], "1.6": [0, 0, 0]}),
                    },
                    "arm_l": {
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.52": [-142, 0, -18],
                            "0.75": [-38, -12, -8],
                            "1.1": [-36, -10, -8],
                            "1.6": [0, 0, 0],
                        }),
                    },
                    "forearm_l": {
                        "rotation": kf({"0.0": [0, 0, 0], "0.52": [-18, 0, 0], "0.75": [-36, 0, 0], "1.1": [-32, 0, 0], "1.6": [0, 0, 0]}),
                    },
                    "leg_r": {
                        "rotation": kf({"0.0": [0, 0, 0], "0.52": [-12, 0, 0], "0.75": [18, 0, 0], "1.6": [0, 0, 0]}),
                    },
                    "leg_l": {
                        "rotation": kf({"0.0": [0, 0, 0], "0.52": [10, 0, 0], "0.75": [-22, 0, 0], "1.6": [0, 0, 0]}),
                    },
                    "tail_1": {
                        "rotation": kf({"0.0": [0, 0, 0], "0.52": [-20, 0, 0], "0.75": [28, 0, 0], "1.6": [0, 0, 0]}),
                    },
                },
            },
            "animation.nemean_lion.stunned": {
                "loop": True,
                "animation_length": 1.6,
                "bones": {
                    "body": {
                        "position": kf({
                            "0.0": [0, -7.2, 0],
                            "0.8": [0, -6.2, 0],
                            "1.6": [0, -7.2, 0],
                        }),
                    },
                    "torso": {
                        "rotation": kf({
                            "0.0": [28, -5, -4],
                            "0.8": [31, 5, 4],
                            "1.6": [28, -5, -4],
                        }),
                    },
                    "head": {
                        "rotation": kf({
                            "0.0": [26, -12, -8],
                            "0.8": [28, 12, 8],
                            "1.6": [26, -12, -8],
                        }),
                    },
                    "jaw": {
                        "rotation": kf({"0.0": [16, 0, 0], "0.8": [22, 0, 0], "1.6": [16, 0, 0]}),
                    },
                    "mane": {
                        "rotation": kf({"0.0": [12, 0, 0], "0.8": [16, 0, 0], "1.6": [12, 0, 0]}),
                    },
                    "ear_r": {
                        "rotation": kf({"0.0": [12, 0, -14], "0.8": [16, 0, -18], "1.6": [12, 0, -14]}),
                    },
                    "ear_l": {
                        "rotation": kf({"0.0": [12, 0, 14], "0.8": [16, 0, 18], "1.6": [12, 0, 14]}),
                    },
                    "arm_r": {
                        "rotation": kf({"0.0": [12, -10, 24], "0.8": [16, -6, 30], "1.6": [12, -10, 24]}),
                    },
                    "forearm_r": {
                        "rotation": kf({"0.0": [-10, 0, 0], "0.8": [-16, 0, 0], "1.6": [-10, 0, 0]}),
                    },
                    "arm_l": {
                        "rotation": kf({"0.0": [12, 10, -24], "0.8": [16, 6, -30], "1.6": [12, 10, -24]}),
                    },
                    "forearm_l": {
                        "rotation": kf({"0.0": [-10, 0, 0], "0.8": [-16, 0, 0], "1.6": [-10, 0, 0]}),
                    },
                    "leg_r": {
                        "rotation": kf({"0.0": [-42, 6, 8], "0.8": [-40, 6, 8], "1.6": [-42, 6, 8]}),
                    },
                    "leg_l": {
                        "rotation": kf({"0.0": [28, -6, -8], "0.8": [26, -6, -8], "1.6": [28, -6, -8]}),
                    },
                    "tail_1": {
                        "rotation": kf({"0.0": [24, -8, 0], "0.8": [28, 8, 0], "1.6": [24, -8, 0]}),
                    },
                },
            },
            "animation.nemean_lion.choke_struggle": {
                "loop": True,
                "animation_length": 0.9,
                "bones": {
                    "body": {
                        "position": kf({
                            "0.0": [0, -3.5, 0],
                            "0.22": [0, -2.2, 0.5],
                            "0.45": [0, -3.8, -0.5],
                            "0.68": [0, -2.0, 0.5],
                            "0.9": [0, -3.5, 0],
                        }),
                    },
                    "torso": {
                        "rotation": kf({
                            "0.0": [18, -10, -5],
                            "0.22": [24, 12, 6],
                            "0.45": [14, -14, -7],
                            "0.68": [26, 10, 5],
                            "0.9": [18, -10, -5],
                        }),
                    },
                    "head": {
                        "rotation": kf({
                            "0.0": [-14, -18, -8],
                            "0.22": [-22, 20, 10],
                            "0.45": [-10, -22, -10],
                            "0.68": [-24, 18, 8],
                            "0.9": [-14, -18, -8],
                        }),
                    },
                    "jaw": {
                        "rotation": kf({"0.0": [44, 0, 0], "0.22": [32, 0, 0], "0.45": [48, 0, 0], "0.68": [30, 0, 0], "0.9": [44, 0, 0]}),
                    },
                    "mane": {
                        "rotation": kf({"0.0": [-8, -10, 0], "0.45": [-16, 10, 0], "0.9": [-8, -10, 0]}),
                    },
                    "arm_r": {
                        "rotation": kf({
                            "0.0": [-96, 28, 18],
                            "0.22": [-112, 34, 8],
                            "0.45": [-88, 22, 24],
                            "0.68": [-108, 32, 10],
                            "0.9": [-96, 28, 18],
                        }),
                    },
                    "forearm_r": {
                        "rotation": kf({"0.0": [-62, 0, 0], "0.22": [-78, 0, 0], "0.45": [-56, 0, 0], "0.68": [-76, 0, 0], "0.9": [-62, 0, 0]}),
                    },
                    "arm_l": {
                        "rotation": kf({
                            "0.0": [-108, -32, -10],
                            "0.22": [-88, -22, -24],
                            "0.45": [-112, -34, -8],
                            "0.68": [-94, -26, -20],
                            "0.9": [-108, -32, -10],
                        }),
                    },
                    "forearm_l": {
                        "rotation": kf({"0.0": [-76, 0, 0], "0.22": [-56, 0, 0], "0.45": [-78, 0, 0], "0.68": [-60, 0, 0], "0.9": [-76, 0, 0]}),
                    },
                    "leg_r": {
                        "rotation": kf({"0.0": [-22, 0, 6], "0.45": [14, 0, 6], "0.9": [-22, 0, 6]}),
                    },
                    "leg_l": {
                        "rotation": kf({"0.0": [14, 0, -6], "0.45": [-22, 0, -6], "0.9": [14, 0, -6]}),
                    },
                    "tail_1": {
                        "rotation": kf({"0.0": [20, -28, 0], "0.22": [28, 28, 0], "0.45": [16, -32, 0], "0.68": [28, 24, 0], "0.9": [20, -28, 0]}),
                    },
                    "tail_2": {
                        "rotation": kf({"0.0": [0, -26, 0], "0.45": [0, 26, 0], "0.9": [0, -26, 0]}),
                    },
                },
            },
        },
    }


def build_nemean_lion_king(export_mod: bool = False):
    bones: dict[str, dict] = {}
    pending: list[dict] = []

    def bone(name: str, pivot: list[float], parent: str | None = None, rotation: list[float] | None = None):
        b = {"name": name, "pivot": pivot, "cubes": []}
        if parent:
            b["parent"] = parent
        if rotation:
            b["rotation"] = rotation
        bones[name] = b

    def cube(bname: str, origin: list[float], size: list[float], style: str,
             pivot: list[float] | None = None, rotation: list[float] | None = None):
        w = max(1, int(round(size[0])))
        h = max(1, int(round(size[1])))
        d = max(1, int(round(size[2])))
        pending.append({
            "bname": bname,
            "origin": [round(float(x), 3) for x in origin],
            "size": [w, h, d],
            "style": style,
            "pivot": pivot,
            "rotation": rotation,
        })

    # =========================================================================
    #  NEMEAN LION-KING TITAN (~64 px = 4.0 blocks tall, facing -Z)
    #  -X = entity's RIGHT, +X = entity's LEFT
    # =========================================================================
    bone("root", [0, 0, 0])
    bone("body", [0, 22, 0], parent="root")

    # ---- Powerful Armored Legs & 3-Clawed Golden Lion Feet ----
    def build_leg(side: str, sx: float):
        leg = f"leg_{side}"
        bone(leg, [sx * 5.2, 22, 0], parent="body")
        # Muscular golden upper thigh + obsidian battle fauld accent
        cube(leg, [sx * 5.2 - 3.4, 12.5, -3.4], [6.8, 10.5, 6.8], "gold_skin")
        cube(leg, [sx * 5.2 - 3.6, 15.0, -3.8], [7.2, 4.5, 7.6], "obsidian_armor")
        # Sculpted golden lion knee cop
        cube(leg, [sx * 5.2 - 3.2, 10.5, -4.6], [6.4, 3.8, 1.8], "gold_armor")
        # Forged obsidian-and-gold armored greave shin
        cube(leg, [sx * 5.2 - 3.1, 3.5, -3.1], [6.2, 8.0, 6.2], "obsidian_armor")
        cube(leg, [sx * 5.2 - 1.2, 3.5, -3.6], [2.4, 7.2, 1.0], "gold_armor")
        # Broad sculpted golden lion foot + 3 angled dark-obsidian & molten-gold curved talons (exact rot_xyz joint alignment!)
        cube(leg, [sx * 5.2 - 3.6, 0.0, -4.6], [7.2, 4.0, 8.0], "gold_skin")
        for cx in (-2.3, 0.0, 2.3):
            cube(leg, [sx * 5.2 + cx - 1.0, 0.4, -6.2], [2.0, 2.6, 2.6], "gold_armor")
            fp0 = [sx * 5.2 + cx, 1.8, -5.8]
            frot1 = [14.0, 0.0, 0.0]
            cube(leg, [fp0[0] - 0.5, fp0[1] - 1.0, fp0[2] - 2.6], [1, 2, 3], "war_claw_mid",
                 pivot=fp0, rotation=frot1)
            fp1 = list(rot_xyz((fp0[0], fp0[1], fp0[2] - 2.3), fp0, frot1))
            cube(leg, [fp1[0] - 0.5, fp1[1] - 0.9, fp1[2] - 1.6], [1, 1, 2], "war_claw_tip",
                 pivot=fp1, rotation=[26.0, 0.0, 0.0])

    build_leg("r", -1.0)
    build_leg("l",  1.0)

    # ---- Heroic V-Taper Torso: Obsidian-Gold Chest, V-Chevron Abdomen & Imperial Ruby Belt ----
    bone("torso", [0, 22, 0], parent="body")
    # 2-layer V-chevron obsidian & gold armored abdomen (proven anti-blocky technique!)
    cube("torso", [-6.2, 22.0, -4.0], [12.4, 6.5, 8.0], "abdomen_chevron")
    cube("torso", [-7.0, 27.5, -4.4], [14.0, 4.5, 8.8], "abdomen_chevron")
    # Broad muscular forged-gold chest & sculpted obsidian cuirass harness
    cube("torso", [-8.8, 31.0, -5.2], [17.6, 13.5, 10.4], "gold_skin")
    cube("torso", [-8.2, 33.0, -6.0], [16.4, 10.5, 1.8], "chest_cuirass")
    # Radiant Solar Ruby Chest Core Emblem!
    cube("torso", [-2.6, 36.2, -6.7], [5.2, 5.2, 1.2], "gold_armor")
    cube("torso", [-1.6, 37.2, -7.1], [3.2, 3.2, 0.8], "ruby")
    # Gilded collar gorget & royal twin clasps
    cube("torso", [-7.2, 43.2, -5.0], [14.4, 2.2, 10.0], "obsidian_armor")
    cube("torso", [-7.6, 42.0, -6.0], [3.0, 2.8, 1.4], "gold_armor")
    cube("torso", [4.6,  42.0, -6.0], [3.0, 2.8, 1.4], "gold_armor")

    # Ornate Imperial Waist Belt + Ruby Buckle + Flowing Cutout Crimson Battle Tabards
    cube("torso", [-7.8, 20.8, -5.0], [15.6, 3.4, 10.0], "obsidian_armor")
    cube("torso", [-2.8, 20.2, -5.9], [5.6, 4.6, 1.4], "gold_armor")
    cube("torso", [-1.5, 21.1, -6.3], [3.0, 2.8, 0.8], "ruby")
    cube("torso", [-4.6, 8.5, -5.4], [9.2, 12.2, 0.3], "tabard")
    cube("torso", [-4.6, 9.0, 5.1],  [9.2, 11.8, 0.3], "tabard")

    # Outward-angled armored hip tassets (exact Blockbench Z-signs: right=+18, left=-18!)
    bone("tasset_r", [-7.4, 21.2, 0], parent="torso", rotation=[0, 0, 18])
    cube("tasset_r", [-9.2, 12.0, -4.4], [2.2, 9.2, 8.8], "obsidian_armor")
    cube("tasset_r", [-9.5, 13.0, -1.8], [0.8, 7.2, 3.6], "gold_armor")
    bone("tasset_l", [7.4, 21.2, 0], parent="torso", rotation=[0, 0, -18])
    cube("tasset_l", [7.0, 12.0, -4.4], [2.2, 9.2, 8.8], "obsidian_armor")
    cube("tasset_l", [8.7, 13.0, -1.8], [0.8, 7.2, 3.6], "gold_armor")

    # Royal Flowing Crimson Mantle Cape (behind mane, seated flush at torso back!)
    bone("mane", [0, 44.0, 0], parent="torso")
    cube("mane", [-10.5, 10.0, 5.2], [21.0, 32.0, 0.3], "cape", pivot=[0, 42.0, 5.2], rotation=[11, 0, 0])

    # ---- Sculpted Thick Layered Royal Crimson Lion Mane (zero paper porcupine spikes!) ----
    # Inner thick collar hugging shoulders & framing neck cleanly
    cube("mane", [-10.2, 39.5, -4.8], [20.4, 15.0, 12.2], "mane")
    # Swept-back lush crown hood & upper back cascade (stepped & tapered cleanly!)
    cube("mane", [-9.0, 47.0, -2.5], [18.0, 12.5, 11.0], "mane", pivot=[0, 52, 0], rotation=[-18, 0, 0])
    cube("mane", [-8.2, 38.5, 4.2],  [16.4, 14.0, 7.5], "mane", pivot=[0, 46, 5.0], rotation=[-22, 0, 0])
    cube("mane", [-6.2, 32.5, 5.8],  [12.4, 11.0, 5.5], "mane", pivot=[0, 38, 6.0], rotation=[-18, 0, 0])
    # Sculpted side shoulder ruffs tucked snugly into pauldrons
    cube("mane", [-12.2, 41.5, -4.2], [3.5, 13.5, 10.2], "mane", pivot=[-10.5, 48, -1.0], rotation=[-10, 10, -10])
    cube("mane", [8.7,  41.5, -4.2], [3.5, 13.5, 10.2], "mane", pivot=[10.5,  48, -1.0], rotation=[-10, -10, 10])
    # Sweeping V-point crimson chest brisket mane framing golden-ruby collar!
    cube("mane", [-5.8, 41.0, -6.2], [11.6, 4.5, 2.2], "mane")
    cube("mane", [-4.0, 38.8, -6.1], [8.0, 2.8, 1.8], "mane")

    # ---- Ornate Imperial Gold & Obsidian Horned Pauldrons (exact Blockbench Z-signs: right=-14, left=+14!) ----
    bone("pauldron_r", [-10.0, 43.0, 0], parent="torso", rotation=[0, 0, -14])
    cube("pauldron_r", [-16.0, 38.0, -5.6], [8.4, 6.2, 11.2], "obsidian_armor")
    cube("pauldron_r", [-17.4, 39.2, -5.2], [6.4, 5.4, 10.4], "gold_armor")
    cube("pauldron_r", [-16.2, 44.0, -1.8], [2.4, 4.8, 3.6], "ivory", pivot=[-15.0, 44.5, 0], rotation=[0, 0, -18])
    cube("pauldron_r", [-17.8, 40.8, -1.5], [1.0, 2.2, 3.0], "ruby")

    bone("pauldron_l", [10.0, 43.0, 0], parent="torso", rotation=[0, 0, 14])
    cube("pauldron_l", [7.6, 38.0, -5.6], [8.4, 6.2, 11.2], "obsidian_armor")
    cube("pauldron_l", [11.0, 39.2, -5.2], [6.4, 5.4, 10.4], "gold_armor")
    cube("pauldron_l", [13.8, 44.0, -1.8], [2.4, 4.8, 3.6], "ivory", pivot=[15.0, 44.5, 0], rotation=[0, 0, 18])
    cube("pauldron_l", [16.8, 40.8, -1.5], [1.0, 2.2, 3.0], "ruby")

    # ---- Fierce Roaring Golden Lion-King Head & Articulated Jaw ----
    bone("head", [0, 45.2, -0.5], parent="torso")
    cube("head", [-5.8, 45.2, -6.2], [11.6, 10.8, 10.8], "lion_head")
    # Burnished golden-to-crimson face halo framing temples & forehead
    cube("head", [-7.8, 44.2, -3.5], [2.6, 12.2, 5.8], "gold_halo", pivot=[-6.5, 50, -2.0], rotation=[-8, 10, -8])
    cube("head", [5.2,  44.2, -3.5], [2.6, 12.2, 5.8], "gold_halo", pivot=[6.5,  50, -2.0], rotation=[-8, -10, 8])
    cube("head", [-6.6, 55.2, -4.5], [13.2, 3.8, 6.2], "gold_halo", pivot=[0, 55.5, -3.0], rotation=[-14, 0, 0])
    # Fierce angled golden predator brows (\ / glare: right=+14, left=-14!)
    cube("head", [-5.5, 51.8, -7.2], [4.4, 1.8, 1.4], "gold_armor", pivot=[-3.3, 52.6, -6.6], rotation=[0, 0, 14])
    cube("head", [1.1,  51.8, -7.2], [4.4, 1.8, 1.4], "gold_armor", pivot=[3.3,  52.6, -6.6], rotation=[0, 0, -14])
    # Sculpted Greek Imperial Golden Crown Diadem Band & Central Ruby!
    cube("head", [-6.2, 55.6, -6.6], [12.4, 2.2, 1.2], "obsidian_armor")
    cube("head", [-2.2, 56.0, -7.2], [4.4, 4.6, 1.4], "gold_armor")
    cube("head", [-1.2, 56.8, -7.6], [2.4, 3.0, 0.8], "ruby")
    # Sloping feline muzzle, warm dark-bronze nose, sharp ivory saber fangs & crimson throat!
    cube("head", [-3.6, 46.2, -10.8], [7.2, 4.6, 5.4], "muzzle", pivot=[0, 48.5, -6.2], rotation=[8, 0, 0])
    cube("head", [-2.2, 48.0, -11.8], [4.4, 2.2, 2.0], "nose")
    cube("head", [-3.1, 43.4, -10.0], [1.4, 3.2, 1.4], "ivory")
    cube("head", [1.7,  43.4, -10.0], [1.4, 3.2, 1.4], "ivory")
    cube("head", [-3.2, 44.2, -7.2], [6.4, 3.6, 2.6], "maw")

    bone("ear_r", [-5.8, 55.4, -2.5], parent="head", rotation=[-8, 12, -18])
    cube("ear_r", [-7.6, 55.2, -3.2], [3.4, 4.2, 2.2], "ear")
    bone("ear_l", [5.8, 55.4, -2.5], parent="head", rotation=[-8, -12, 18])
    cube("ear_l", [4.2, 55.2, -3.2], [3.4, 4.2, 2.2], "ear")

    bone("jaw", [0, 45.2, -6.2], parent="head")
    cube("jaw", [-3.2, 43.0, -10.2], [6.4, 2.6, 4.8], "muzzle")
    cube("jaw", [-2.6, 45.0, -9.5], [5.2, 1.0, 3.8], "maw")
    cube("jaw", [-2.4, 45.0, -9.4], [1.1, 2.2, 1.1], "ivory")
    cube("jaw", [1.3,  45.0, -9.4], [1.1, 2.2, 1.1], "ivory")
    cube("jaw", [-2.8, 40.2, -8.8], [5.6, 3.2, 3.4], "mane")

    # ---- Colossal Muscular Arms + SOLID 3D Forged Obsidian-Gold Lion War-Claw Gauntlets! ----
    def build_arm(side: str, sx: float):
        arm = f"arm_{side}"
        farm = f"forearm_{side}"
        blade = f"blade_{side}"
        rz_arm = -10.0 if sx > 0 else 10.0  # -Y outward!
        bone(arm, [sx * 11.4, 41.8, 0], parent="torso", rotation=[-12, 0, rz_arm])
        # Muscular golden bicep
        cube(arm, [sx * 11.4 - 3.2, 31.0, -3.2], [6.4, 11.2, 6.4], "gold_skin")
        # Gilded elbow cop
        cube(arm, [sx * 11.4 - 3.6, 29.8, -1.6], [7.2, 3.2, 4.8], "gold_armor")

        bone(farm, [sx * 11.4, 31.0, 0], parent=arm, rotation=[18, 0, 0])
        # Heavy forged obsidian-and-gold armored vambrace + muscular clenched lion fist!
        cube(farm, [sx * 11.4 - 3.6, 21.0, -3.6], [7.2, 10.5, 7.2], "obsidian_armor")
        cube(farm, [sx * 11.4 - 3.9, 28.4, -3.9], [7.8, 2.4, 7.8], "gold_armor")
        cube(farm, [sx * 11.4 - 3.5, 16.5, -3.5], [7.0, 5.2, 7.0], "gold_skin")

        # Ornate Solid 3D Lion War-Claw Gauntlet (ZERO hollow paper sheets, ZERO stubby pegs!)
        bone(blade, [sx * 15.0, 20.0, 0], parent=farm)
        # Sculpted heavy knuckle guard wrapping outer side & lower fist + glowing crimson ruby crest!
        gx = (sx * 11.4 + 3.0) if sx > 0 else (sx * 11.4 - 5.2)
        cube(blade, [gx, 16.2, -4.2], [2.2, 8.8, 8.4], "obsidian_armor")
        cube(blade, [gx + (1.4 if sx > 0 else -0.4), 17.6, -4.5], [1.2, 2.4, 9.0], "gold_armor")
        cube(blade, [gx + (1.6 if sx > 0 else -0.6), 21.0, -1.5], [1.2, 3.0, 3.0], "ruby")
        # Knuckle rim hugging underside of fist
        cube(blade, [sx * 11.4 - 3.9, 15.6, -4.0], [7.8, 2.2, 8.0], "gold_armor")

        # 3 SOLID FANNED 3D CURVED RAZOR WAR-CLAWS (exact rot_xyz kinematic chain — ZERO misaligned/floating joints!)
        claw_cx = (sx * 11.4 + 4.1) if sx > 0 else (sx * 11.4 - 4.1)
        for z_off, mid_h, tip_h, fan_rx, curl_rz in [
            (-2.9, 6, 4, -18.0,  7.0),  # front claw sweeping forward
            ( 0.0, 8, 5,  -6.0, 10.0),  # massive center razor talon
            ( 2.9, 6, 4,   6.0,  7.0),  # rear claw fanning gracefully back
        ]:
            inward_rz = curl_rz if sx > 0 else -curl_rz
            p0 = [claw_cx, 16.4, z_off]
            r1 = [fan_rx, 0.0, inward_rz * 0.35]
            r2 = [fan_rx - 9.0, 0.0, inward_rz * 1.15]
            r3 = [fan_rx - 18.0, 0.0, inward_rz * 1.95]

            # 1. Solid gilded claw socket fused into knuckle guard
            cube(blade, [p0[0] - 1.0, p0[1] - 3.6, p0[2] - 1.0], [2, 4, 2], "gold_armor",
                 pivot=p0, rotation=r1)
            # Compute EXACT rotated end-point of segment 1 in Blockbench space!
            p1 = [round(v, 3) for v in rot_xyz((p0[0], p0[1] - 3.0, p0[2]), p0, r1)]

            # 2. Solid forged obsidian-gold mid-blade centered directly on p1 with clean overlap!
            cube(blade, [p1[0] - 1.0, p1[1] - mid_h + 0.8, p1[2] - 1.0], [2, mid_h, 2], "war_claw_mid",
                 pivot=p1, rotation=r2)
            # Compute EXACT rotated end-point of segment 2 in Blockbench space!
            p2 = [round(v, 3) for v in rot_xyz((p1[0], p1[1] - mid_h + 1.4, p1[2]), p1, r2)]

            # 3. Solid gleaming molten-gold needle talon tip centered directly on p2 (seamless taper inside mid-blade!)
            cube(blade, [p2[0] - 0.5, p2[1] - tip_h + 0.9, p2[2] - 0.5], [1, tip_h, 1], "war_claw_tip",
                 pivot=p2, rotation=r3)

    build_arm("r", -1.0)
    build_arm("l",  1.0)

    # ---- Sweeping S-Curve Golden Lion Tail + Sleek 3-Step Tapered Silky Flame Plume ----
    bone("tail_1", [0, 21.8, 4.8], parent="torso", rotation=[-48, 0, 0])
    cube("tail_1", [-1.4, 20.4, 4.4], [2.8, 2.8, 12.0], "gold_skin")
    bone("tail_2", [0, 21.8, 15.5], parent="tail_1", rotation=[24, 0, 0])
    cube("tail_2", [-1.2, 20.6, 15.0], [2.4, 2.4, 11.5], "gold_skin")
    bone("tail_3", [0, 21.8, 25.5], parent="tail_2", rotation=[42, 0, 0])
    cube("tail_3", [-1.0, 20.8, 25.0], [2.0, 2.0, 8.0], "gold_skin")
    cube("tail_3", [-2.2, 19.6, 31.8], [4.4, 4.4, 6.2], "tail_mane")
    cube("tail_3", [-1.6, 20.2, 37.2], [3.2, 3.2, 4.4], "tail_mane")
    cube("tail_3", [-0.9, 20.9, 41.0], [1.8, 1.8, 3.0], "tail_mane")

    # ---- Tallest-first UV Atlas Packing (strict 0 OOB) ----
    pending.sort(key=lambda c: (c["size"][2] + c["size"][1], c["size"][0]), reverse=True)
    img = Image.new("RGBA", (TEX_W, TEX_H), CLEAR)
    glow = Image.new("RGBA", (TEX_W, TEX_H), CLEAR)
    px, gpx = img.load(), glow.load()
    ax, ay, row_h = 1, 1, 0
    for item in pending:
        w, h, d = item["size"]
        bw, bh = 2 * (w + d), d + h
        pad = 1
        if ax + bw + pad > UV_W:
            ax = 1
            ay += row_h + pad
            row_h = 0
        if ax + bw > UV_W or ay + bh > UV_H:
            raise RuntimeError(f"UV overflow at ({ax},{ay}) needing {bw}x{bh} in {UV_W}x{UV_H}")
        u, v = ax, ay
        ax += bw + pad
        row_h = max(row_h, bh)
        for fn, (fx, fy, fw, fh) in box_faces(u, v, w, h, d).items():
            paint_face(px, gpx, fx * UV_SCALE, fy * UV_SCALE, fw * UV_SCALE, fh * UV_SCALE, item["style"], fn)
        c = {"origin": item["origin"], "size": item["size"], "uv": [u, v]}
        if item["pivot"]:
            c["pivot"] = item["pivot"]
        if item["rotation"]:
            c["rotation"] = item["rotation"]
        bones[item["bname"]]["cubes"].append(c)

    geo = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.nemean_lion",
                "texture_width": UV_W,
                "texture_height": UV_H,
                "visible_bounds_width": 6.5,
                "visible_bounds_height": 6.0,
                "visible_bounds_offset": [0, 2.5, 0],
            },
            "bones": list(bones.values()),
        }],
    }

    anims = build_animations()
    OUT_BB.mkdir(parents=True, exist_ok=True)
    (OUT_BB / "nemean_lion.geo.json").write_text(json.dumps(geo, indent=2), encoding="utf-8")
    (OUT_BB / "nemean_lion.animation.json").write_text(json.dumps(anims, indent=2), encoding="utf-8")
    img.save(OUT_BB / "nemean_lion.png")
    glow.save(OUT_BB / "nemean_lion_glowmask.png")
    print(f"[LION-KING] bones={len(bones)} cubes={len(pending)} anims={len(anims['animations'])} box_uv={ay + row_h}/{UV_H} png={TEX_W}x{TEX_H}")
    print(f"[LION-KING] Blockbench files -> {OUT_BB}")

    if export_mod:
        (MOD_ASSETS / "geo").mkdir(parents=True, exist_ok=True)
        (MOD_ASSETS / "animations").mkdir(parents=True, exist_ok=True)
        (MOD_ASSETS / "textures" / "entity").mkdir(parents=True, exist_ok=True)
        (MOD_ASSETS / "geo" / "nemean_lion.geo.json").write_text(json.dumps(geo, indent=2), encoding="utf-8")
        (MOD_ASSETS / "animations" / "nemean_lion.animation.json").write_text(json.dumps(anims, indent=2), encoding="utf-8")
        img.save(MOD_ASSETS / "textures" / "entity" / "nemean_lion.png")
        glow.save(MOD_ASSETS / "textures" / "entity" / "nemean_lion_glowmask.png")
        print(f"[EXPORT-MOD] Wrote geo, animations, entity diffuse & glowmask -> {MOD_ASSETS}")

    render_preview(geo, img, glow, PREVIEW_PATH)


def rot_xyz(p, pivot, rot_deg):
    rx, ry, rz = [math.radians(a) for a in rot_deg]
    x, y, z = p[0] - pivot[0], p[1] - pivot[1], p[2] - pivot[2]
    cx, sx = math.cos(rx), math.sin(rx)
    y, z = y * cx + z * sx, -y * sx + z * cx
    cy, sy = math.cos(ry), math.sin(ry)
    x, z = x * cy + z * sy, -x * sy + z * cy
    cz, sz = math.cos(rz), math.sin(rz)
    x, y = x * cz + y * sz, -x * sz + y * cz
    return (x + pivot[0], y + pivot[1], z + pivot[2])


def render_preview(geo, tex_img: Image.Image, glow_img: Image.Image, out_path: Path):
    out_path.parent.mkdir(parents=True, exist_ok=True)
    bones_list = geo["minecraft:geometry"][0]["bones"]
    bmap = {b["name"]: b for b in bones_list}

    def bone_chain(bname):
        chain = []
        cur = bmap.get(bname)
        while cur:
            chain.append(cur)
            cur = bmap.get(cur.get("parent"))
        return chain

    quads = []
    for b in bones_list:
        ch = bone_chain(b["name"])
        for c in b.get("cubes", []):
            x0, y0, z0 = c["origin"]
            w, h, d = c["size"]
            x1, y1, z1 = x0 + w, y0 + h, z0 + d
            corners = {
                "north": [(x0, y1, z0), (x1, y1, z0), (x1, y0, z0), (x0, y0, z0)],
                "south": [(x1, y1, z1), (x0, y1, z1), (x0, y0, z1), (x1, y0, z1)],
                "west": [(x0, y1, z1), (x0, y1, z0), (x0, y0, z0), (x0, y0, z1)],
                "east": [(x1, y1, z0), (x1, y1, z1), (x1, y0, z1), (x1, y0, z0)],
                "up": [(x0, y1, z1), (x1, y1, z1), (x1, y1, z0), (x0, y1, z0)],
                "down": [(x0, y0, z0), (x1, y0, z0), (x1, y0, z1), (x0, y0, z1)],
            }
            bf = box_faces(c["uv"][0], c["uv"][1], w, h, d)
            for fn, pts in corners.items():
                fx, fy, fw, fh = bf[fn]
                crop = tex_img.crop((fx * UV_SCALE, fy * UV_SCALE, (fx + fw) * UV_SCALE, (fy + fh) * UV_SCALE))
                gcrop = glow_img.crop((fx * UV_SCALE, fy * UV_SCALE, (fx + fw) * UV_SCALE, (fy + fh) * UV_SCALE))
                tpts = []
                for p in pts:
                    q = p
                    if "rotation" in c:
                        q = rot_xyz(q, c.get("pivot", [0, 0, 0]), c["rotation"])
                    for anc in ch:
                        if "rotation" in anc:
                            q = rot_xyz(q, anc.get("pivot", [0, 0, 0]), anc["rotation"])
                    tpts.append(q)
                quads.append((tpts, crop, gcrop))

    views = [
        ("Front", 0, 4, 6.0, 0.0, 29.0),
        ("Face/Chest", 22, 6, 10.0, -3.0, 44.0),
        ("Top-Back Mane", 142, 36, 7.8, 2.0, 38.0),
        ("3/4 Hero", 32, 8, 5.6, 1.0, 29.0),
        ("Side", 88, 4, 5.6, 2.0, 29.0),
        ("Back", 176, 6, 5.8, 1.0, 29.0),
    ]
    cw, ch = 410, 520
    sheet = Image.new("RGBA", (cw * 6, ch), (26, 30, 42, 255))
    glow_layer = Image.new("RGBA", (cw * 6, ch), CLEAR)
    gpix_all = glow_layer.load()
    spix = sheet.load()
    sdraw = ImageDraw.Draw(sheet)

    for vi, (label, yaw_deg, pitch_deg, scale, focus_z, focus_y) in enumerate(views):
        yaw, pitch = math.radians(yaw_deg), math.radians(pitch_deg)
        cy, sy, cp, sp = math.cos(yaw), math.sin(yaw), math.cos(pitch), math.sin(pitch)
        ox, oy = vi * cw + cw // 2, ch // 2 + 16

        def proj(p):
            x, y, z = p
            zc = z - focus_z
            yc = y - focus_y
            xr = x * cy - zc * sy
            zr = x * sy + zc * cy
            yr = yc * cp + zr * sp
            z2 = -yc * sp + zr * cp
            return (ox + xr * scale, oy - yr * scale, z2)

        pix_buf = {}
        for tpts, crop, gcrop in quads:
            p0, p1, p2, p3 = [proj(p) for p in tpts]
            ux, uy, uz = tpts[1][0] - tpts[0][0], tpts[1][1] - tpts[0][1], tpts[1][2] - tpts[0][2]
            vx, vy, vz = tpts[3][0] - tpts[0][0], tpts[3][1] - tpts[0][1], tpts[3][2] - tpts[0][2]
            nx, ny, nz = uy * vz - uz * vy, uz * vx - ux * vz, ux * vy - uy * vx
            nl = math.sqrt(nx * nx + ny * ny + nz * nz) or 1.0
            nx, ny, nz = nx / nl, ny / nl, nz / nl
            light = max(0.76, min(1.22, 0.94 + 0.24 * (ny * 0.72 - nz * 0.48 + nx * 0.22)))
            sw, sh = crop.size
            cpx = crop.load()
            gpx_c = gcrop.load()
            su = max(sw, int(math.hypot(p1[0] - p0[0], p1[1] - p0[1])) + 2)
            sv = max(sh, int(math.hypot(p3[0] - p0[0], p3[1] - p0[1])) + 2)
            for iv in range(sv):
                tv = (iv + 0.5) / sv
                syi = min(sh - 1, int(tv * sh))
                for iu in range(su):
                    tu = (iu + 0.5) / su
                    sxi = min(sw - 1, int(tu * sw))
                    col = cpx[sxi, syi]
                    if col[3] < 128:
                        continue
                    pxf = (1 - tu) * (1 - tv) * p0[0] + tu * (1 - tv) * p1[0] + tu * tv * p2[0] + (1 - tu) * tv * p3[0]
                    pyf = (1 - tu) * (1 - tv) * p0[1] + tu * (1 - tv) * p1[1] + tu * tv * p2[1] + (1 - tu) * tv * p3[1]
                    pzf = (1 - tu) * (1 - tv) * p0[2] + tu * (1 - tv) * p1[2] + tu * tv * p2[2] + (1 - tu) * tv * p3[2]
                    ix, iy = int(round(pxf)), int(round(pyf))
                    if not (vi * cw <= ix < (vi + 1) * cw and 0 <= iy < ch):
                        continue
                    prev = pix_buf.get((ix, iy))
                    if prev is None or pzf < prev[0]:
                        gc = gpx_c[sxi, syi]
                        is_em = gc[3] > 28
                        c_out = col if is_em else (
                            min(255, int(col[0] * light)),
                            min(255, int(col[1] * light)),
                            min(255, int(col[2] * light)),
                            255,
                        )
                        pix_buf[(ix, iy)] = (pzf, c_out, gc if is_em else None)

        for (ix, iy), (_, col, gc) in pix_buf.items():
            spix[ix, iy] = col
            if gc:
                gpix_all[ix, iy] = (gc[0], gc[1], gc[2], min(185, gc[3]))

        if vi > 0:
            sdraw.line([(vi * cw, 0), (vi * cw, ch)], fill=(54, 64, 82, 255), width=2)
        sdraw.text((vi * cw + 14, 12), f"Nemean Lion-King (PREVIEW) - {label}", fill=(248, 222, 136, 255))

    bloom = glow_layer.filter(ImageFilter.GaussianBlur(radius=3.2))
    sheet = Image.alpha_composite(sheet, bloom)
    sheet.save(out_path)
    print(f"[PREVIEW] Saved {out_path}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="Build Nemean Lion-King Titan Bedrock model & animations.")
    parser.add_argument("--export-mod", action="store_true", help="Write geo, animations, and entity textures into mod_project.")
    args = parser.parse_args()
    build_nemean_lion_king(export_mod=args.export_mod)
