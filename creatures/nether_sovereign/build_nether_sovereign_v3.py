"""Nether Sovereign v2 (圣骸象牙骨皇 · 精修高清版)

Museum-grade Gothic dark-fantasy rebuild using bulletproof standard Bedrock box_uv (256x256 UV space)
paired with a crisp 2x HD 512x512 texture atlas & glowmask — ZERO per-face UV bugs in Blockbench or GeckoLib!

Preserves ALL exact bone names & pivots required by NetherSovereignModel.java:
  - floating_staff pivot [-16, 26, -4], child staff_orb
  - floating_greatsword pivot [30, 14, 0]
  - floating_skull_left (orange fire eyes) & floating_skull_right (cyan wither eyes)
  - root, body, leg_left, leg_right, robe_skirt, cape, torso, grimoire, main_head, arm_right, arm_left
"""

from __future__ import annotations

import json
import math
import random
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter
from vivid_materials import get_tile, sample, blend_rgba, scale_rgb

RES = Path(r"d:\antigravity\Work\mod_project\src\main\resources\assets\twelvetrials")
PREVIEW_PATH = Path(r"C:\Users\liu\.gemini\antigravity\brain\2481cb8b-e288-49ad-b51d-2febaf444d9b\scratch\nether_sovereign_v3_preview.png")

MAT_IVORY = get_tile("snow_white_silk", (64, 64), sat=0.38, bright=1.10, contrast=1.04)
MAT_GOLD = get_tile("gold_plate_clean", (64, 64), sat=1.12, bright=1.10, contrast=1.08)
MAT_STEEL = get_tile("forged_cobalt_iron", (64, 64), sat=1.10, bright=1.22, contrast=1.10)
MAT_CRIMSON = get_tile("crimson_velvet", (64, 64), sat=1.16, bright=1.14, contrast=1.08)
MAT_JADE = get_tile("white_jade_bright", (64, 64), sat=0.45, bright=1.10, contrast=1.04)
MAT_CRYSTAL = get_tile("sea_crystal", (64, 64), sat=1.16, bright=1.12, contrast=1.10)

UV_W, UV_H = 256, 256
TEX_W, TEX_H = 512, 512
UV_SCALE = 2
rng = random.Random(20261231)


def rgb(hex_s: str, a: int = 255):
    h = hex_s.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def mix(c1, c2, t: float):
    t = max(0.0, min(1.0, t))
    return (
        int(c1[0] + (c2[0] - c1[0]) * t),
        int(c1[1] + (c2[1] - c1[1]) * t),
        int(c1[2] + (c2[2] - c1[2]) * t),
        int(c1[3] + (c2[3] - c1[3]) * t),
    )


def noise(c, amt: int = 2):
    if c[3] == 0:
        return c
    d = rng.randint(-amt, amt)
    return (max(0, min(255, c[0] + d)), max(0, min(255, c[1] + d)), max(0, min(255, c[2] + d)), c[3])


CLEAR = (0, 0, 0, 0)

# Radiant Gothic Ivory Silk + Gleaming Royal Gold + Pure Bone + Vivid Soul Cyan + Bright Ember Orange
IVORY_SP = rgb("#FFFDF6")
IVORY_HI = rgb("#FAF2DF")
IVORY_MD = rgb("#EAE0C6")
IVORY_SH = rgb("#CBBBA0")
IVORY_DK = rgb("#9D8B6C")
IVORY_GR = rgb("#7A6A4E")

GOLD_SP = rgb("#FFF5AE")
GOLD_HI = rgb("#F8CC4C")
GOLD_MD = rgb("#D69E28")
GOLD_DK = rgb("#8E6012")

BRONZE_HI = rgb("#DFB668")
BRONZE_MD = rgb("#B2873E")
BRONZE_DK = rgb("#6B4E1E")

FLESH_HI = rgb("#3A3850")
FLESH_MD = rgb("#232234")
FLESH_DK = rgb("#131320")

BONE_HI = rgb("#FAF5E8")
BONE_MD = rgb("#DCD2BC")
BONE_DK = rgb("#A2967E")

HAIR_HI = rgb("#EEF2F8")
HAIR_MD = rgb("#C2CCDA")
HAIR_DK = rgb("#828EA2")

TOME_HI = rgb("#D63030")
TOME_MD = rgb("#A41C22")
TOME_DK = rgb("#620C12")
TOME_PAGE = rgb("#F4EBD2")

STEEL_SP = rgb("#F0F8FF")
STEEL_HI = rgb("#B6CEE4")
STEEL_MD = rgb("#6A84A4")
STEEL_DK = rgb("#2E3E56")

SOUL_SP = rgb("#EAFFFF")
SOUL_HI = rgb("#4EE8FF")
SOUL_MD = rgb("#12B2DC")
SOUL_DK = rgb("#0A5E82")

EMBER_SP = rgb("#FFF0A6")
EMBER_HI = rgb("#FF9624")
EMBER_MD = rgb("#D64B0C")

VOID = rgb("#0C0E18")


class ShelfPacker:
    def __init__(self, w: int, h: int) -> None:
        self.w, self.h = w, h
        self.x, self.y, self.row_h = 1, 1, 0

    def alloc(self, rw: int, rh: int) -> tuple[int, int]:
        rpw, rph = rw + 1, rh + 1
        if self.x + rpw > self.w:
            self.x = 1
            self.y += self.row_h
            self.row_h = 0
        if self.y + rph > self.h:
            raise RuntimeError(f"Atlas overflow at ({self.x},{self.y}) need {rw}x{rh}")
        ux, uy = self.x, self.y
        self.x += rpw
        self.row_h = max(self.row_h, rph)
        return ux, uy


def box_faces(u: int, v: int, w: int, h: int, d: int):
    return {
        "up": (u + d, v, w, d),
        "down": (u + d + w, v, w, d),
        "east": (u, v + d, d, h),
        "north": (u + d, v + d, w, h),
        "west": (u + d + w, v + d, d, h),
        "south": (u + 2 * d + w, v + d, w, h),
    }


def paint_plate(px, u, v, w, h, dk, sh, md, hi, seam_y=None, mat_tile=None, mat_blend=0.52):
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = dx / max(1, w - 1)
            if dy == h - 1 or dx == w - 1:
                c = dk
            elif dy == 0 or dx == 0:
                c = hi if (dy == 0 and tx < 0.8) else md
            else:
                sheen = 1.0 - abs((tx * 0.65 + ty * 0.5) - 0.35) * 1.4
                c = hi if sheen > 0.68 else (md if sheen > 0.25 else sh)
                if mat_tile is not None:
                    mc = sample(mat_tile, dx, dy, u, v)
                    c = blend_rgba(c, mc, mat_blend)
            if seam_y and dy in seam_y:
                c = dk
            px[u + dx, v + dy] = noise(c, 1)


def paint_robe_hd(px, gpx, u, v, w, h, tatter=False, filigree=False, dark_under=False):
    """Luminous ComfyUI ivory-gold brocade priest vestments with crisp vertical drapery folds & radiant gold filigree!"""
    tear = []
    if tatter:
        phase = (u * 0.13 + v * 0.07)
        for dx in range(w):
            saw = abs(((dx // 2 + u) % 5) - 2) / 2.0
            wave = 0.5 + 0.5 * math.sin(dx * 0.35 + phase)
            tear.append(0.80 + 0.20 * (0.6 * saw + 0.4 * wave))
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            if tatter and ty > tear[dx]:
                px[u + dx, v + dy] = CLEAR
                continue
            if dark_under:
                c = mix(FLESH_HI, FLESH_DK, ty * 0.85)
                if dx <= 1 or dx >= w - 2:
                    c = GOLD_MD
                px[u + dx, v + dy] = noise(c, 1)
                continue
            # ComfyUI luminous ivory-gold brocade weave + silky drapery pleat shading!
            broc = sample(MAT_IVORY, dx, dy, u, v)
            pleat = 0.5 + 0.5 * math.sin(dx * 0.55)
            shade = 0.86 + 0.18 * pleat - 0.14 * ty
            c = scale_rgb(blend_rgba(broc, IVORY_SP, 0.28), shade)
            if ty > 0.78:
                c = mix(c, GOLD_MD, ((ty - 0.78) / 0.22) * 0.28)
            if filigree:
                is_hem = (tatter and ty > tear[dx] - 0.06) or (not tatter and dy >= h - 2)
                is_side = (dx <= 1 or dx >= w - 2)
                if is_hem:
                    gc = sample(MAT_GOLD, dx, dy, u, v)
                    c = blend_rgba(gc, GOLD_SP, 0.35) if (dx // 2) % 2 == 0 else GOLD_MD
                elif is_side:
                    c = GOLD_HI if dy % 2 == 0 else GOLD_MD
                elif w >= 12 and h >= 20:
                    cx, cy = w // 2, int(h * 0.48)
                    md = abs(dx - cx) + abs(dy - cy)
                    if md in (4, 5):
                        c = GOLD_SP if md == 4 else GOLD_MD
                    elif md == 0:
                        c = SOUL_HI
                        gpx[u + dx, v + dy] = SOUL_HI
                    elif md <= 2 and dy == cy:
                        c = GOLD_HI
                elif w >= 8 and h >= 10 and dy == int(h * 0.22):
                    c = GOLD_HI if (dx // 2) % 2 == 0 else GOLD_MD
            px[u + dx, v + dy] = noise(c, 1)


def paint_tabard_hd(px, gpx, u, v, w, h):
    """Ivory swallowtail tabard with double antique-gold chains & glowing cyan medallion!"""
    cx = (w - 1) / 2.0
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = abs(dx - cx) / max(1.0, cx)
            if ty > 0.84 and tx > (1.0 - (ty - 0.84) / 0.16):
                px[u + dx, v + dy] = CLEAR
                continue
            if dx == 0 or dx == w - 1:
                c = GOLD_HI if dy % 2 == 0 else GOLD_DK
            elif abs(dx - cx) < 1.0:
                c = GOLD_SP if dy % 4 == 0 else GOLD_DK
            else:
                c = mix(IVORY_HI, IVORY_SH, ty * 0.7)
            # Three Gothic medallions down center strip
            for my in (0.28, 0.56, 0.78):
                md = abs(dx - cx) + abs(dy - h * my)
                if 1.0 <= md <= 2.3:
                    c = GOLD_SP if dy < h * my else GOLD_MD
                elif md < 1.0:
                    c = SOUL_HI if my == 0.56 else GOLD_DK
                    if my == 0.56:
                        gpx[u + dx, v + dy] = SOUL_HI
            px[u + dx, v + dy] = noise(c, 1)


def paint_hair_hd(px, u, v, w, h):
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            if ty > 0.80 and (dx // 2) % 2 == 1 and ty > 0.80 + 0.2 * ((dx % 3) / 2.0):
                px[u + dx, v + dy] = CLEAR
                continue
            strand = (dx + dy // 6) % 4
            c = HAIR_HI if strand == 0 else (HAIR_MD if strand in (1, 2) else HAIR_DK)
            px[u + dx, v + dy] = noise(c, 2)


def paint_skull_face_hd(px, gpx, u, v, w, h, eye_mid, eye_hi, crown_rune=None):
    """Sculpted Gothic skeletal face with deep hollow sockets, cheekbones & grinning teeth."""
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = abs(dx - (w - 1) / 2.0) / max(1.0, w / 2.0)
            c = mix(BONE_HI, BONE_DK, ty * 0.35 + (tx ** 1.7) * 0.45)
            px[u + dx, v + dy] = noise(c, 2)
    # Deep brow shadow under hood
    for dx in range(w):
        px[u + dx, v] = BONE_DK
        if h >= 10:
            px[u + dx, v + 1] = mix(BONE_DK, BONE_MD, 0.35)
    # Optional subtle gold rune on forehead (floating skulls)
    if crown_rune and w >= 12:
        cx = w // 2
        px[u + cx, v + 1] = crown_rune
        px[u + cx, v + 2] = crown_rune
        gpx[u + cx, v + 1] = crown_rune
    # Hollow dark sockets + pinprick glowing irises!
    ey = int(h * 0.30)
    eh = max(3, int(h * 0.22))
    ew = max(3, int(w * 0.26))
    for side, ex in enumerate((int(w * 0.14), w - int(w * 0.14) - ew)):
        for dy in range(eh):
            for dx in range(ew):
                px[u + ex + dx, v + ey + dy] = VOID
        # Crisp glowing pinprick iris!
        gx = ex + ew // 2
        gy = ey + eh // 2
        for dy in (-1, 0):
            for dx in (0, 1 if gx + 1 < ex + ew else 0):
                if 0 <= dy + gy - ey < eh:
                    c = eye_hi if (dy == -1 and dx == 0) else eye_mid
                    px[u + gx + dx, v + gy + dy] = c
                    gpx[u + gx + dx, v + gy + dy] = c
    # Sculpted cheekbones
    if h >= 12:
        for dx in (1, 2, w - 3, w - 2):
            px[u + dx, v + ey + eh] = BONE_HI
    # Nasal cavity
    cx = w // 2
    ny = ey + eh
    for dy in range(max(2, h // 9)):
        px[u + cx - 1, v + ny + dy] = VOID
        px[u + cx, v + ny + dy] = VOID
    # Grinning sculpted skeletal teeth!
    ty0 = int(h * 0.74)
    for dx in range(2, w - 2):
        tooth = (dx // 2) % 2 == 0
        for dy in range(max(2, h // 7)):
            px[u + dx, v + ty0 + dy] = (BONE_HI if dy == 0 else BONE_MD) if tooth else VOID


def paint_torso_ribs_hd(px, u, v, w, h):
    """Dark mummified torso painted with clean anatomical ivory ribs & shadow depth."""
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            c = mix(FLESH_HI, FLESH_DK, ty * 0.65 + (0.3 if dx % 3 == 0 else 0.0))
            px[u + dx, v + dy] = noise(c, 2)
    cx = w // 2
    for dy in range(6, h - 8, 5):
        for dx in range(3, w - 3):
            dist = abs(dx - cx)
            if dist <= 1:
                px[u + dx, v + dy] = BONE_DK
                px[u + dx, v + dy + 1] = BONE_MD
            elif dist <= w * 0.36:
                px[u + dx, v + dy] = BONE_HI
                px[u + dx, v + dy + 1] = BONE_MD
                px[u + dx, v + dy + 2] = BONE_DK


def paint_tome_hd(px, gpx, u, v, w, h, fn):
    if fn == "west":
        for dy in range(h):
            for dx in range(w):
                px[u + dx, v + dy] = TOME_PAGE if dx % 2 == 0 else IVORY_SH
        return
    paint_plate(px, u, v, w, h, TOME_DK, TOME_MD, TOME_MD, TOME_HI, mat_tile=MAT_CRIMSON, mat_blend=0.65)
    if fn in ("north", "south") and w >= 8 and h >= 10:
        # Gold corner guards & rim
        for dx in range(w):
            px[u + dx, v] = GOLD_HI
            px[u + dx, v + h - 1] = GOLD_DK
        for dy in range(h):
            px[u, v + dy] = GOLD_MD
            px[u + w - 1, v + dy] = GOLD_DK
        # Gothic silver cross + tiny glowing cyan seal center!
        cx, cy = w // 2, h // 2
        for k in range(-3, 4):
            if 1 <= cy + k < h - 1:
                px[u + cx, v + cy + k] = STEEL_SP
            if 1 <= cx + k < w - 1 and abs(k) <= 2:
                px[u + cx + k, v + cy] = STEEL_SP
        px[u + cx, v + cy] = SOUL_HI
        gpx[u + cx, v + cy] = SOUL_HI


def paint_staff_crown_cutout(px, gpx, u, v, w, h):
    """Intricate Gothic cathedral-spire gold crown head framing the floating Soul Orb!"""
    cx = (w - 1) / 2.0
    for dy in range(h):
        ty = dy / max(1, h - 1)  # 0 top spire .. 1 base collar
        for dx in range(w):
            tx = abs(dx - cx) / max(1.0, cx)  # 0 center .. 1 outer flank
            # Lancet arch outer silhouette + triple spire peaks!
            if ty < 0.28:
                # Central cathedral spire & flanking twin mini-spires
                in_mid = tx < (0.08 + (ty / 0.28) * 0.14)
                in_side = abs(tx - 0.68) < (0.06 + (ty / 0.28) * 0.10) and ty > 0.08
                in_shape = in_mid or in_side
            elif ty < 0.78:
                # Sweeping outer golden filigree ribs framing hollow center!
                arch_r = 0.88 - 0.35 * (((ty - 0.50) / 0.30) ** 2)
                inner_hole = (tx < arch_r - 0.24) and (0.34 < ty < 0.72)
                in_shape = (tx <= arch_r) and not inner_hole
            else:
                # Ornate flared socket base connecting straight down to bronze shaft
                in_shape = tx < (0.72 - (ty - 0.78) * 1.4)
            if not in_shape:
                px[u + dx, v + dy] = CLEAR
                continue
            is_edge = (tx > 0.76 or ty < 0.12 or ty > 0.88)
            if tx < 0.16 and ty < 0.24:
                c = SOUL_SP if ty < 0.10 else GOLD_SP
                if ty < 0.10:
                    gpx[u + dx, v + dy] = SOUL_HI
            elif is_edge:
                c = GOLD_SP if ty < 0.45 else GOLD_MD
            else:
                c = GOLD_HI if (dx + dy) % 3 == 0 else BRONZE_MD
            # Tiny glowing soul filigree pips on outer ribs
            if abs(ty - 0.52) < 0.06 and abs(tx - 0.76) < 0.10:
                c = SOUL_HI
                gpx[u + dx, v + dy] = SOUL_HI
            px[u + dx, v + dy] = noise(c, 2)


def paint_greatsword_blade_cutout(px, gpx, u, v, w, h, is_tip=False):
    """Sanctified Gothic claymore blade: razor beveled steel edges + blackened fuller + glowing cyan rune vein!"""
    cx = (w - 1) / 2.0
    for dy in range(h):
        ty = dy / max(1, h - 1)
        if is_tip:
            half = (w / 2.0) * (0.06 + 0.94 * ty)
        else:
            # Slight graceful taper toward top + wide fuller ricasso at bottom
            half = (w / 2.0) * (0.78 + 0.22 * ty)
        for dx in range(w):
            dist = abs(dx - cx)
            if dist > half:
                px[u + dx, v + dy] = CLEAR
                continue
            if dist > half - 1.6:
                c = STEEL_SP if dx < cx else STEEL_HI
            elif dist < 1.2 and (not is_tip or ty > 0.14):
                # Glowing soul-rune channel down blade spine!
                rune_pulse = (dy // 3) % 2 == 0
                c = SOUL_SP if rune_pulse else SOUL_HI
                gpx[u + dx, v + dy] = c
            elif dist < 2.6:
                c = STEEL_DK
            else:
                sc = sample(MAT_STEEL, dx, dy, u, v)
                c = blend_rgba(STEEL_HI if dx < cx else STEEL_MD, sc, 0.58)
            px[u + dx, v + dy] = noise(c, 1)


def make_model():
    img = Image.new("RGBA", (TEX_W, TEX_H), CLEAR)
    glow = Image.new("RGBA", (TEX_W, TEX_H), CLEAR)
    px, gpx = img.load(), glow.load()
    packer = ShelfPacker(UV_W, UV_H)
    bones: dict[str, dict] = {}

    def ensure_bone(name, pivot, parent=None, rotation=None):
        b = {"name": name, "pivot": pivot, "cubes": []}
        if parent:
            b["parent"] = parent
        if rotation:
            b["rotation"] = rotation
        bones[name] = b

    pending_cubes: list[dict] = []

    def add_cube(bname, origin, size, style, pivot=None, rotation=None, inflate=0.0):
        w = max(1, int(round(size[0])))
        h = max(1, int(round(size[1])))
        d = max(1, int(round(size[2])))
        pending_cubes.append({
            "bname": bname,
            "origin": origin,
            "w": w, "h": h, "d": d,
            "style": style,
            "pivot": pivot,
            "rotation": rotation,
            "inflate": inflate,
        })

    def flush_cubes():
        # Sort tallest-first for compact ShelfPacker layout (fits easily in 256x256 box_uv!)
        for item in sorted(pending_cubes, key=lambda c: c["d"] + c["h"], reverse=True):
            w, h, d, style = item["w"], item["h"], item["d"], item["style"]
            u, v = packer.alloc(2 * (w + d), d + h)
            for fn, (fx, fy, fw, fh) in box_faces(u, v, w, h, d).items():
                pu, pv, pw, ph = fx * UV_SCALE, fy * UV_SCALE, fw * UV_SCALE, fh * UV_SCALE
                if style in ("staff_crown", "sword_blade", "sword_tip", "cape", "tabard") and fn not in ("north", "south"):
                    continue
                if style == "robe":
                    paint_robe_hd(px, gpx, pu, pv, pw, ph, tatter=False, filigree=True)
                elif style == "robe_tatter":
                    paint_robe_hd(px, gpx, pu, pv, pw, ph, tatter=True, filigree=True)
                elif style == "robe_dark":
                    paint_robe_hd(px, gpx, pu, pv, pw, ph, tatter=True, dark_under=True)
                elif style == "cape":
                    paint_robe_hd(px, gpx, pu, pv, pw, ph, tatter=True, filigree=True)
                elif style == "tabard":
                    paint_tabard_hd(px, gpx, pu, pv, pw, ph)
                elif style == "bone":
                    paint_plate(px, pu, pv, pw, ph, BONE_DK, BONE_MD, BONE_HI, BONE_HI, mat_tile=MAT_JADE, mat_blend=0.25)
                elif style == "gold":
                    paint_plate(px, pu, pv, pw, ph, GOLD_DK, GOLD_MD, GOLD_HI, GOLD_SP, mat_tile=MAT_GOLD, mat_blend=0.68)
                elif style == "bronze":
                    paint_plate(px, pu, pv, pw, ph, BRONZE_DK, BRONZE_MD, BRONZE_HI, GOLD_HI, mat_tile=MAT_GOLD, mat_blend=0.55)
                elif style == "chest_ribs":
                    if fn == "north":
                        paint_torso_ribs_hd(px, pu, pv, pw, ph)
                    else:
                        paint_plate(px, pu, pv, pw, ph, FLESH_DK, FLESH_MD, FLESH_MD, FLESH_HI)
                elif style == "hair":
                    paint_hair_hd(px, pu, pv, pw, ph)
                elif style == "skull_main":
                    if fn == "north":
                        paint_skull_face_hd(px, gpx, pu, pv, pw, ph, SOUL_HI, SOUL_SP)
                    else:
                        paint_plate(px, pu, pv, pw, ph, BONE_DK, BONE_MD, BONE_MD, BONE_HI)
                elif style == "skull_fire":
                    if fn == "north":
                        paint_skull_face_hd(px, gpx, pu, pv, pw, ph, EMBER_HI, EMBER_SP, crown_rune=EMBER_HI)
                    else:
                        paint_plate(px, pu, pv, pw, ph, BONE_DK, BONE_MD, BONE_MD, BONE_HI)
                elif style == "skull_wither":
                    if fn == "north":
                        paint_skull_face_hd(px, gpx, pu, pv, pw, ph, SOUL_HI, SOUL_SP, crown_rune=SOUL_HI)
                    else:
                        paint_plate(px, pu, pv, pw, ph, BONE_DK, BONE_MD, BONE_MD, BONE_HI)
                elif style == "tome":
                    paint_tome_hd(px, gpx, pu, pv, pw, ph, fn)
                elif style == "orb":
                    paint_plate(px, pu, pv, pw, ph, SOUL_MD, SOUL_HI, SOUL_HI, SOUL_SP)
                    for dy in range(ph):
                        for dx in range(pw):
                            gpx[pu + dx, pv + dy] = px[pu + dx, pv + dy]
                elif style == "soul_gem":
                    paint_plate(px, pu, pv, pw, ph, SOUL_DK, SOUL_MD, SOUL_HI, SOUL_SP, mat_tile=MAT_CRYSTAL, mat_blend=0.55)
                    for dy in range(ph):
                        for dx in range(pw):
                            gpx[pu + dx, pv + dy] = px[pu + dx, pv + dy]
                elif style == "sword_edge":
                    paint_plate(px, pu, pv, pw, ph, STEEL_DK, STEEL_MD, STEEL_HI, STEEL_SP, mat_tile=MAT_STEEL, mat_blend=0.52)
                elif style == "sword_rune":
                    paint_plate(px, pu, pv, pw, ph, SOUL_DK, SOUL_MD, SOUL_HI, SOUL_SP, mat_tile=MAT_CRYSTAL, mat_blend=0.58)
                    for dy in range(ph):
                        for dx in range(pw):
                            gpx[pu + dx, pv + dy] = px[pu + dx, pv + dy]
                elif style == "skull_back":
                    paint_plate(px, pu, pv, pw, ph, BONE_DK, BONE_MD, BONE_MD, BONE_HI, seam_y=[ph // 3, (2 * ph) // 3], mat_tile=MAT_JADE, mat_blend=0.22)
                elif style == "staff_crown":
                    paint_staff_crown_cutout(px, gpx, pu, pv, pw, ph)
                elif style == "sword_blade":
                    paint_greatsword_blade_cutout(px, gpx, pu, pv, pw, ph, is_tip=False)
                elif style == "sword_tip":
                    paint_greatsword_blade_cutout(px, gpx, pu, pv, pw, ph, is_tip=True)
            cube = {"origin": [round(float(x), 3) for x in item["origin"]], "size": [w, h, d], "uv": [u, v]}
            if item["inflate"] != 0.0:
                cube["inflate"] = item["inflate"]
            if item["pivot"] is not None:
                cube["pivot"] = item["pivot"]
            if item["rotation"] is not None:
                cube["rotation"] = item["rotation"]
            bones[item["bname"]]["cubes"].append(cube)

    # =========================================================================
    #  GOTHIC IVORY LICH SOVEREIGN v2 (~76 px tall, 2x HD box_uv)
    # =========================================================================
    ensure_bone("root", [0, 0, 0])
    ensure_bone("body", [0, 34, 0], parent="root")

    # ---- Legs & Strapped Skeletal Feet ----
    ensure_bone("leg_left", [-5, 30, 0], parent="body")
    add_cube("leg_left", [-6, 15, -2], [3, 15, 3], "bone")
    add_cube("leg_left", [-7, 15, -3], [5, 5, 4], "bronze")
    add_cube("leg_left", [-6, 3, -2], [3, 12, 3], "bone")
    add_cube("leg_left", [-7, 0, -5], [5, 3, 7], "bone")
    add_cube("leg_left", [-7, 1, -4], [5, 1, 5], "gold")

    ensure_bone("leg_right", [5, 30, 0], parent="body")
    add_cube("leg_right", [3, 15, -2], [3, 15, 3], "bone")
    add_cube("leg_right", [2, 15, -3], [5, 5, 4], "bronze")
    add_cube("leg_right", [3, 3, -2], [3, 12, 3], "bone")
    add_cube("leg_right", [2, 0, -5], [5, 3, 7], "bone")
    add_cube("leg_right", [2, 1, -4], [5, 1, 5], "gold")

    # ---- Sweeping Split Ivory Priest Robes + Swallowtail Gold-Chain Tabard ----
    ensure_bone("robe_skirt", [0, 32, 0], parent="body")
    add_cube("robe_skirt", [-8, 1, -3], [16, 30, 7], "robe_dark")
    add_cube("robe_skirt", [-12, 0, -5], [6, 32, 10], "robe_tatter", pivot=[-8, 32, 0], rotation=[0, 0, 12])
    add_cube("robe_skirt", [6, 0, -5], [6, 32, 10], "robe_tatter", pivot=[8, 32, 0], rotation=[0, 0, -12])
    add_cube("robe_skirt", [-3, 5, -5.2], [6, 28, 1], "tabard")

    # ---- Wide Trailing Tattered Ivory Back Cape ----
    ensure_bone("cape", [0, 52, 4], parent="body", rotation=[9, 0, 0])
    add_cube("cape", [-13, 1, 4], [26, 51, 1], "cape")

    # ---- Mummified Obsidian Torso + Exposed 3D Ribcage + Soul Brooch + Grimoire ----
    ensure_bone("torso", [0, 32, 0], parent="body")
    add_cube("torso", [-6, 32, -4], [12, 20, 8], "chest_ribs")
    # 4 delicate protruding 3D ivory rib arches + ornate golden sternum brooch with cyan soul gem!
    for ry, rw in [(38, 5), (41, 6), (44, 7), (47, 7)]:
        add_cube("torso", [-rw, ry, -5.1], [rw * 2, 1, 1], "bone")
    add_cube("torso", [-2, 45, -5.4], [4, 5, 2], "gold")
    add_cube("torso", [-1, 46.5, -5.8], [2, 2, 1], "soul_gem")
    # Antique-gold waist belt + twin dangling chains!
    add_cube("torso", [-7, 30, -4.2], [14, 3, 8], "gold")
    add_cube("torso", [-5, 24, -5.0], [1, 7, 1], "gold")
    add_cube("torso", [4, 24, -5.0], [1, 7, 1], "gold")

    # Crimson Leather Grimoire chained outside the left robe skirt
    ensure_bone("grimoire", [9, 29, -4], parent="torso", rotation=[0, -16, -8])
    add_cube("grimoire", [8, 21, -7], [6, 8, 2], "tome")
    add_cube("grimoire", [8, 28, -6], [1, 4, 1], "gold")

    # ---- Iconic 3-Tiered Flared Ivory & Gold Mantle (verified rz signs!) ----
    add_cube("torso", [-16, 40, -5], [6, 13, 10], "robe_tatter", pivot=[-11, 52, 0], rotation=[0, 0, 18])
    add_cube("torso", [10, 40, -5], [6, 13, 10], "robe_tatter", pivot=[11, 52, 0], rotation=[0, 0, -18])
    add_cube("torso", [-15, 45, -5], [6, 9, 10], "robe", pivot=[-10, 54, 0], rotation=[0, 0, 26])
    add_cube("torso", [9, 45, -5], [6, 9, 10], "robe", pivot=[10, 54, 0], rotation=[0, 0, -26])
    add_cube("torso", [-13, 50, -5], [26, 4, 10], "robe")

    # ---- Pale Skull Head + Menacing Curved Lich Crown Horns + Ash-White Hair + Open Hood ----
    ensure_bone("main_head", [0, 54, 0], parent="torso")
    add_cube("main_head", [-4, 54, -4], [8, 9, 8], "skull_main")
    add_cube("main_head", [-4.5, 61.5, -4.5], [9, 1, 9], "gold")
    # Open-front Gothic overhanging hood
    add_cube("main_head", [-6, 63, -6], [12, 2, 12], "robe")
    add_cube("main_head", [-6, 53, -6], [2, 11, 12], "robe")
    add_cube("main_head", [4, 53, -6], [2, 11, 12], "robe")
    add_cube("main_head", [-4, 53, 4], [8, 11, 2], "robe")
    # Towering Curved Sovereign Horns rising cleanly connected from the Hood Crown!
    add_cube("main_head", [-6.5, 63.5, -3], [3, 6, 3], "bronze", pivot=[-5, 63.5, -1.5], rotation=[-6, 0, -24])
    add_cube("main_head", [-8.2, 67.8, -2.8], [2, 6, 2], "gold", pivot=[-7.2, 67.8, -1.8], rotation=[-4, 0, 10])
    add_cube("main_head", [-7.6, 72.5, -2.5], [1, 5, 2], "bone", pivot=[-7.1, 72.5, -1.5], rotation=[6, 0, 22])
    add_cube("main_head", [3.5, 63.5, -3], [3, 6, 3], "bronze", pivot=[5, 63.5, -1.5], rotation=[-6, 0, 24])
    add_cube("main_head", [6.2, 67.8, -2.8], [2, 6, 2], "gold", pivot=[7.2, 67.8, -1.8], rotation=[-4, 0, -10])
    add_cube("main_head", [6.6, 72.5, -2.5], [1, 5, 2], "bone", pivot=[7.1, 72.5, -1.5], rotation=[6, 0, -22])
    add_cube("main_head", [-1.5, 64.5, -6.2], [3, 4, 2], "gold")
    add_cube("main_head", [-1.0, 65.5, -6.8], [2, 2, 1], "soul_gem")
    # Cascading ash-white hair locks framing skull
    add_cube("main_head", [-5, 42, -5], [2, 15, 2], "hair")
    add_cube("main_head", [3, 42, -5], [2, 15, 2], "hair")
    add_cube("main_head", [-6, 45, -4], [1, 12, 2], "hair")
    add_cube("main_head", [5, 45, -4], [1, 12, 2], "hair")

    # ---- Relaxed Draped Sleeves & Slender Bone Hands ----
    ensure_bone("arm_right", [-11, 49, 0], parent="torso", rotation=[-12, 0, 14])
    add_cube("arm_right", [-15, 36, -3], [6, 13, 6], "robe_tatter")
    add_cube("arm_right", [-14, 34, -3], [4, 2, 5], "gold")
    add_cube("arm_right", [-13, 29, -2], [3, 6, 3], "bone")

    ensure_bone("arm_left", [11, 49, 0], parent="torso", rotation=[-10, 0, -14])
    add_cube("arm_left", [9, 36, -3], [6, 13, 6], "robe_tatter")
    add_cube("arm_left", [10, 34, -3], [4, 2, 5], "gold")
    add_cube("arm_left", [10, 28, -2], [3, 6, 3], "bone")
    add_cube("arm_left", [10, 25, -2], [1, 3, 1], "bone")
    add_cube("arm_left", [12, 25, -2], [1, 3, 1], "bone")
    add_cube("arm_left", [11, 25, 0], [1, 3, 1], "bone")

    # ---- MASTER-CRAFTED GOTHIC CATHEDRAL STAFF (exact pivot [-16, 26, -4], 3D Spires!) ----
    ensure_bone("floating_staff", [-16, 26, -4], parent="torso")
    add_cube("floating_staff", [-17, 1, -5], [2, 51, 2], "bronze")
    add_cube("floating_staff", [-17, -3, -5], [2, 4, 2], "gold")
    add_cube("floating_staff", [-18, 18, -6], [4, 2, 4], "gold")
    add_cube("floating_staff", [-18, 34, -6], [4, 2, 4], "gold")
    add_cube("floating_staff", [-18, 48, -6], [4, 2, 4], "bone")
    add_cube("floating_staff", [-19, 50, -7], [6, 2, 6], "gold")
    # Solid 3D Gothic Cathedral Prongs flanking & crowning the floating Soul Orb! (ZERO paper cutout!)
    add_cube("floating_staff", [-22, 52, -5], [2, 11, 2], "gold", pivot=[-21, 52, -4], rotation=[0, 0, -14])
    add_cube("floating_staff", [-12, 52, -5], [2, 11, 2], "gold", pivot=[-11, 52, -4], rotation=[0, 0, 14])
    add_cube("floating_staff", [-21, 61, -4.8], [3, 3, 2], "gold", pivot=[-19.5, 61, -3.8], rotation=[0, 0, 32])
    add_cube("floating_staff", [-14, 61, -4.8], [3, 3, 2], "gold", pivot=[-12.5, 61, -3.8], rotation=[0, 0, -32])
    add_cube("floating_staff", [-17, 64, -5], [2, 6, 2], "gold")
    add_cube("floating_staff", [-16.5, 69, -4.5], [1, 3, 1], "soul_gem")
    ensure_bone("staff_orb", [-16, 58, -4], parent="floating_staff")
    add_cube("staff_orb", [-18, 56, -6], [4, 4, 4], "orb")

    # ---- Dual Sculpted Horned Floating Skulls (left=orange fire, right=cyan wither) ----
    for side, sx, st, rcol in (
        ("left", -30, "skull_fire", "gold"),
        ("right", 30, "skull_wither", "gold"),
    ):
        bn = f"floating_skull_{side}"
        ensure_bone(bn, [sx, 68, -1], parent="torso")
        add_cube(bn, [sx - 3.5, 65, -4], [7, 7, 7], st)
        add_cube(bn, [sx - 2.5, 63, -4], [5, 2, 5], "skull_back")     # articulated lower jaw
        add_cube(bn, [sx - 4, 71.5, -4.5], [8, 1, 8], rcol)
        add_cube(bn, [sx - 1, 72.5, -4.5], [2, 2, 1], rcol)
        # Sculpted mini-horns & cheekbone ridges so floating skulls read epic in Back/Side views too!
        add_cube(bn, [sx - 5, 70, -2], [2, 5, 2], "bronze", pivot=[sx - 4, 70, -1], rotation=[-12, 0, -28])
        add_cube(bn, [sx + 3, 70, -2], [2, 5, 2], "bronze", pivot=[sx + 4, 70, -1], rotation=[-12, 0, 28])
        add_cube(bn, [sx - 3, 66, 2.5], [6, 4, 2], "skull_back")      # carved occipital skull ridge

    # ---- MASTER-CRAFTED 3D BEVELED RELIC GREATSWORD (exact pivot [30, 14, 0], ZERO paper blade!) ----
    ensure_bone("floating_greatsword", [30, 14, 0], parent="torso")
    add_cube("floating_greatsword", [28, 3, -2], [4, 3, 4], "gold")
    add_cube("floating_greatsword", [29, 6, -1], [2, 12, 2], "tome")
    add_cube("floating_greatsword", [24, 18, -2], [12, 3, 4], "gold")
    add_cube("floating_greatsword", [22, 19, -1], [3, 2, 2], "gold", pivot=[25, 19.5, 0], rotation=[0, 0, -24])
    add_cube("floating_greatsword", [35, 19, -1], [3, 2, 2], "gold", pivot=[35, 19.5, 0], rotation=[0, 0, 24])
    add_cube("floating_greatsword", [29, 18.5, -2.5], [2, 2, 5], "soul_gem")
    # Solid 3D Stepped-Voxel Claymore Blade (steel outer fuller + glowing cyan central soul-rune spine!)
    add_cube("floating_greatsword", [27, 21, -0.8], [6, 28, 1.6], "sword_edge")
    add_cube("floating_greatsword", [29, 21, -1.0], [2, 31, 2.0], "sword_rune")
    add_cube("floating_greatsword", [27.5, 49, -0.6], [5, 4, 1.2], "sword_edge")
    add_cube("floating_greatsword", [28.2, 53, -0.5], [3.6, 4, 1.0], "sword_edge")
    add_cube("floating_greatsword", [29, 57, -0.5], [2, 3, 1.0], "sword_rune")
    add_cube("floating_greatsword", [29.5, 60, -0.5], [1, 2, 1.0], "sword_rune")

    flush_cubes()

    geo = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.reincarnated_wither",
                "texture_width": UV_W,
                "texture_height": UV_H,
                "visible_bounds_width": 8.0,
                "visible_bounds_height": 6.5,
                "visible_bounds_offset": [0, 2.75, 0],
            },
            "bones": list(bones.values()),
        }],
    }

    # Preserve EXACT verified animations & names!
    animations = {
        "format_version": "1.8.0",
        "animations": {
            "animation.reincarnated_wither.idle": {
                "loop": True,
                "animation_length": 4.0,
                "bones": {
                    "body": {"position": {"0.0": [0, 0, 0], "2.0": [0, 2.2, 0], "4.0": [0, 0, 0]}},
                    "cape": {"rotation": {"0.0": [9, 0, 0], "2.0": [16, 0, 0], "4.0": [9, 0, 0]}},
                    "grimoire": {"rotation": {"0.0": [0, -18, 12], "2.0": [4, -14, 16], "4.0": [0, -18, 12]}},
                    "floating_skull_left": {
                        "position": {"0.0": [0, 0, 0], "2.0": [0, 3.0, -1], "4.0": [0, 0, 0]},
                        "rotation": {"0.0": [0, -6, 0], "2.0": [5, 8, -4], "4.0": [0, -6, 0]},
                    },
                    "floating_skull_right": {
                        "position": {"0.0": [0, 2.6, 0], "2.0": [0, -0.4, -1], "4.0": [0, 2.6, 0]},
                        "rotation": {"0.0": [4, 6, 0], "2.0": [-5, -8, 4], "4.0": [4, 6, 0]},
                    },
                    "staff_orb": {"rotation": {"0.0": [0, 0, 0], "4.0": [0, 360, 360]}},
                },
            },
            "animation.reincarnated_wither.fire_skull_cast": {
                "loop": False,
                "animation_length": 1.1,
                "bones": {
                    "floating_skull_left": {
                        "position": {"0.0": [0, 0, 0], "0.35": [-2, 2, 5], "0.5": [3, 1, -14], "1.1": [0, 0, 0]},
                        "rotation": {"0.0": [0, 0, 0], "0.35": [-14, 0, 0], "0.5": [10, 0, 0], "1.1": [0, 0, 0]},
                    },
                },
            },
            "animation.reincarnated_wither.wither_skull_cast": {
                "loop": False,
                "animation_length": 1.1,
                "bones": {
                    "floating_skull_right": {
                        "position": {"0.0": [0, 0, 0], "0.35": [2, 2, 5], "0.5": [-3, 1, -14], "1.1": [0, 0, 0]},
                        "rotation": {"0.0": [0, 0, 0], "0.35": [-14, 0, 0], "0.5": [10, 0, 0], "1.1": [0, 0, 0]},
                    },
                },
            },
            "animation.reincarnated_wither.staff_laser_chant": {
                "loop": False,
                "animation_length": 2.2,
                "bones": {
                    "body": {"rotation": {"0.0": [0, 0, 0], "0.5": [-5, 0, 0], "0.75": [5, 0, 0], "1.7": [5, 0, 0], "2.2": [0, 0, 0]}},
                    "arm_right": {"rotation": {"0.0": [-12, 0, 14], "0.5": [68, 0, 8], "1.7": [68, 0, 8], "2.2": [-12, 0, 14]}},
                    "arm_left": {"rotation": {"0.0": [-10, 0, -14], "0.5": [38, -12, -16], "1.7": [38, -12, -16], "2.2": [-10, 0, -14]}},
                    "cape": {"rotation": {"0.0": [9, 0, 0], "0.75": [22, 0, 0], "1.7": [18, 0, 0], "2.2": [9, 0, 0]}},
                    "staff_orb": {"scale": {"0.0": [1, 1, 1], "0.6": [1.85, 1.85, 1.85], "1.7": [1.65, 1.65, 1.65], "2.2": [1, 1, 1]}},
                },
            },
            "animation.reincarnated_wither.ranged_shield": {
                "loop": False,
                "animation_length": 1.6,
                "bones": {
                    "body": {"position": {"0.0": [0, 0, 0], "0.5": [0, 4.0, 0], "1.2": [0, 4.0, 0], "1.6": [0, 0, 0]}},
                    "arm_right": {"rotation": {"0.0": [-12, 0, 14], "0.45": [80, 0, 14], "1.2": [80, 0, 14], "1.6": [-12, 0, 14]}},
                    "arm_left": {"rotation": {"0.0": [-10, 0, -14], "0.45": [80, 0, -14], "1.2": [80, 0, -14], "1.6": [-10, 0, -14]}},
                    "cape": {"rotation": {"0.0": [9, 0, 0], "0.5": [22, 0, 0], "1.6": [9, 0, 0]}},
                },
            },
            "animation.reincarnated_wither.sword_cleave": {
                "loop": False,
                "animation_length": 1.35,
                "bones": {
                    "body": {"rotation": {"0.0": [0, 0, 0], "0.42": [-6, -12, 0], "0.60": [10, 14, 0], "0.84": [8, 12, 0], "1.35": [0, 0, 0]}},
                    "arm_left": {"rotation": {"0.0": [-10, 0, -14], "0.42": [-25, 0, -18], "0.60": [85, 0, -10], "0.84": [78, 0, -8], "1.35": [-10, 0, -14]}},
                    "cape": {"rotation": {"0.0": [9, 0, 0], "0.60": [28, 0, 0], "1.35": [9, 0, 0]}},
                },
            },
        },
    }

    (RES / "geo" / "nether_sovereign.geo.json").write_text(json.dumps(geo, indent=2), encoding="utf-8")
    (RES / "animations" / "nether_sovereign.animation.json").write_text(json.dumps(animations, indent=2), encoding="utf-8")
    img.save(RES / "textures" / "entity" / "nether_sovereign.png")
    glow.save(RES / "textures" / "entity" / "nether_sovereign_glowmask.png")
    print(f"[EXPORTED] nether_sovereign v3 box_uv={packer.y + packer.row_h}/{UV_H} png={TEX_W}x{TEX_H}")

    render_preview(geo, img, glow, PREVIEW_PATH)


def rot_xyz(p, pivot, rot_deg):
    rx, ry, rz = [math.radians(a) for a in rot_deg]
    x, y, z = p[0] - pivot[0], p[1] - pivot[1], p[2] - pivot[2]
    cx, sx = math.cos(rx), math.sin(rx)
    y, z = y * cx + z * sx, -y * sx + z * cx
    cy, sy = math.cos(ry), math.sin(ry)
    x, z = x * cy + z * sy, -x * sy + z * cy
    cz, sz = math.cos(rz), math.sin(rz)
    x, y = x * cz - y * sz, x * sz + y * cz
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
                "east": [(x1, y1, z0), (x1, y1, z1), (x1, y0, z1), (x1, y0, z0)],
                "west": [(x0, y1, z1), (x0, y1, z0), (x0, y0, z0), (x0, y0, z1)],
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

    views = [("Front", 0, 4), ("3/4 Hero", 26, 8), ("Side", 88, 4), ("Back", 178, 5)]
    cw, ch = 400, 500
    sheet = Image.new("RGBA", (cw * 4, ch), (20, 22, 28, 255))
    glow_layer = Image.new("RGBA", (cw * 4, ch), (0, 0, 0, 0))
    gpix_all = glow_layer.load()
    spix = sheet.load()
    sdraw = ImageDraw.Draw(sheet)

    for vi, (label, yaw_deg, pitch_deg) in enumerate(views):
        yaw, pitch = math.radians(yaw_deg), math.radians(pitch_deg)
        cy, sy, cp, sp = math.cos(yaw), math.sin(yaw), math.cos(pitch), math.sin(pitch)
        ox, oy, scale = vi * cw + cw // 2, ch - 46, 5.1
        pix_buf = {}
        for tpts, crop, gcrop in quads:
            def proj(p):
                x, y, z = p
                xr = x * cy - z * sy
                zr = x * sy + z * cy
                yr = (y - 36) * cp + zr * sp
                z2 = -(y - 36) * sp + zr * cp
                return (ox + xr * scale, oy - (yr + 36) * scale, z2)

            p0, p1, p2, p3 = [proj(p) for p in tpts]
            ux, uy, uz = tpts[1][0] - tpts[0][0], tpts[1][1] - tpts[0][1], tpts[1][2] - tpts[0][2]
            vx, vy, vz = tpts[3][0] - tpts[0][0], tpts[3][1] - tpts[0][1], tpts[3][2] - tpts[0][2]
            nx, ny, nz = uy * vz - uz * vy, uz * vx - ux * vz, ux * vy - uy * vx
            nl = math.sqrt(nx * nx + ny * ny + nz * nz) or 1.0
            nx, ny, nz = nx / nl, ny / nl, nz / nl
            light = max(0.62, min(1.06, 0.80 + 0.24 * (ny * 0.7 - nz * 0.5 + nx * 0.2)))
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
                        is_em = gc[3] > 20
                        c_out = col if is_em else (min(255, int(col[0] * light)), min(255, int(col[1] * light)), min(255, int(col[2] * light)), 255)
                        pix_buf[(ix, iy)] = (pzf, c_out, gc if is_em else None)
        for (ix, iy), (_, col, gc) in pix_buf.items():
            spix[ix, iy] = col
            if gc:
                gpix_all[ix, iy] = (gc[0], gc[1], gc[2], 180)
        sdraw.text((vi * cw + 14, 12), label, fill=(235, 224, 190, 255))

    sheet = Image.alpha_composite(sheet, glow_layer.filter(ImageFilter.GaussianBlur(radius=4)))
    sheet = Image.alpha_composite(sheet, glow_layer)
    sheet.save(out_path)
    print(f"[PREVIEW] Saved {out_path}")


if __name__ == "__main__":
    make_model()
