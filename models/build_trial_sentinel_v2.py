"""Trial Sentinel v3 (圣裔守望者 · 绯金战神龙姬重制版 — Concept C)

Faithful high-craft Blockbench / GeckoLib 4 Dragon-Girl Valkyrie rebuild matching Concept C:
  - Standard Bedrock box_uv (256x256 UV space -> crisp 2x HD 512x512 PNG & glowmask)
  - TRUE verified Blockbench box_uv face mapping (west=-X, north=-Z, east=+X, south=+Z)
  - ComfyUI seamless vibrant materials: radiant royal gold armor, royal crimson velvet,
    vivid crimson dragon scales, snow-white luminous brocade skirt & forged steel trim
  - Iconic Dragon-Girl Valkyrie silhouette:
      * Silky luminous silver-white flowing hair + articulated swaying back hair
      * Majestic 3-segment curved sweeping golden dragon horns + ruby Valkyrie tiara
      * Expressive golden-amber glowing dragon eyes & serene rosy anime face
      * Gleaming golden sculpted Valkyrie breastplate, layered winged ruby pauldrons,
        Hippolyta's War-God Belt, pure snow-white side-slit skirt & scarlet gold-trimmed tabard
      * Articulated 3D Crimson-Gold Dragon Wings (golden wing-arms + sweeping scarlet-gold wing sails)
      * Articulated 3-segment Crimson-Gold Scaled Dragon Tail with golden dorsal spines & ruby fin tip
      * Flowing scarlet-gold Valkyrie cape
      * Radiant Ruby-Inlaid Golden Valkyrie War Spear & TRUE ROUND Gold-Crimson Dragon Hero Shield
  - Preserves ALL 3 exact animations required by TrialSentinelEntity.java:
      animation.trial_sentinel.idle, walk, attack
"""

from __future__ import annotations

import json
import math
import random
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter
from vivid_materials import get_tile, sample, blend_rgba, scale_rgb

RES = Path(r"d:\antigravity\Work\mod_project\src\main\resources\assets\twelvetrials")
PREVIEW_PATH = Path(r"C:\Users\liu\.gemini\antigravity\brain\cd00db5d-1303-484e-88da-cc76a9bd36cc\scratch\previews\trial_sentinel_v3_dragon_preview.png")

MAT_GOLD = get_tile("gold_plate_clean", (64, 64), sat=1.14, bright=1.10, contrast=1.08)
MAT_CRIMSON = get_tile("crimson_velvet", (64, 64), sat=1.18, bright=1.18, contrast=1.08)
MAT_DSCALE_H = get_tile("crimson_dragon_scales", (64, 64), rotate_deg=-90, sat=1.12, bright=1.08, contrast=1.06)
MAT_DSCALE_V = get_tile("crimson_dragon_scales", (64, 64), rotate_deg=0, sat=1.12, bright=1.08, contrast=1.06)
MAT_IVORY = get_tile("ivory_brocade_robe", (96, 96), sat=0.55, bright=1.12, contrast=1.02)
MAT_STEEL = get_tile("forged_cobalt_iron", (64, 64), sat=1.05, bright=1.14, contrast=1.08)

UV_W, UV_H = 256, 256
TEX_W, TEX_H = 512, 512
UV_SCALE = 2
rng = random.Random(20261229)
CLEAR = (0, 0, 0, 0)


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


def noise(c, amt: int = 1):
    if c[3] == 0:
        return c
    d = rng.randint(-amt, amt)
    return (max(0, min(255, c[0] + d)), max(0, min(255, c[1] + d)), max(0, min(255, c[2] + d)), c[3])


def box_faces(u: int, v: int, w: int, h: int, d: int):
    """TRUE Blockbench-verified Minecraft Bedrock box_uv layout."""
    return {
        "up": (u + d, v, w, d),
        "down": (u + d + w, v, w, d),
        "west": (u, v + d, d, h),
        "north": (u + d, v + d, w, h),
        "east": (u + d + w, v + d, d, h),
        "south": (u + 2 * d + w, v + d, w, h),
    }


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


# =============================================================================
#  CONCEPT C PALETTE: RADIANT GOLD + ROYAL SCARLET + SNOW WHITE + SILVER HAIR
# =============================================================================
GOLD_SP = rgb("#FFF8B4")
GOLD_HI = rgb("#FCD654")
GOLD_MD = rgb("#E2A628")
GOLD_SH = rgb("#B47616")
GOLD_DK = rgb("#7C4A0C")

CRIM_SP = rgb("#FF6A6E")
CRIM_HI = rgb("#E42230")
CRIM_MD = rgb("#B41422")
CRIM_SH = rgb("#820C18")
CRIM_DK = rgb("#52060E")

RUBY_SP = rgb("#FFD2D8")
RUBY_HI = rgb("#FF2C44")
RUBY_MD = rgb("#CC1028")

SNOW_SP = rgb("#FFFFFF")
SNOW_HI = rgb("#F8F6F2")
SNOW_MD = rgb("#EAE4DC")
SNOW_SH = rgb("#CEC4BA")

HAIR_SP = rgb("#FFFFFF")
HAIR_HI = rgb("#F0F4FC")
HAIR_MD = rgb("#D6E0F0")
HAIR_SH = rgb("#B0C0D8")
HAIR_DK = rgb("#8496B4")

SKIN_SP = rgb("#FFF2E6")
SKIN_HI = rgb("#FADAC4")
SKIN_MD = rgb("#EBB99C")
SKIN_DK = rgb("#C68E72")

EYE_CORE = rgb("#FFF6A8")
EYE_HI = rgb("#FFAC28")
EYE_MD = rgb("#D86612")
EYE_DK = rgb("#64240A")
LASH_DK = rgb("#2A161E")

SLEEVE_HI = rgb("#3A384C")
SLEEVE_MD = rgb("#222030")
SLEEVE_DK = rgb("#14121E")

STEEL_SP = rgb("#F4FAFF")
STEEL_HI = rgb("#C4D6E8")
STEEL_MD = rgb("#829AB4")
STEEL_DK = rgb("#4A5C72")


def paint_gold_plate(px, u, v, w, h, seam_y=None):
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = dx / max(1, w - 1)
            gc = sample(MAT_GOLD, dx, dy, u, v)
            if dy == h - 1 or dx == w - 1:
                c = mix(gc, GOLD_DK, 0.58)
            elif dy == 0 or dx == 0:
                c = mix(gc, GOLD_SP, 0.65 if dy == 0 else 0.35)
            else:
                sheen = 1.0 - abs((tx * 0.6 + ty * 0.5) - 0.32) * 1.35
                c = blend_rgba(gc, GOLD_SP if sheen > 0.65 else (GOLD_HI if sheen > 0.28 else GOLD_SH), 0.35)
            if seam_y and dy in seam_y:
                c = GOLD_DK
            px[u + dx, v + dy] = noise(c, 1)


def paint_dragon_horn(px, gpx, u, v, w, h):
    """Gleaming ridged golden dragon horn with subtle warm specular bands!"""
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            gc = sample(MAT_GOLD, dx, dy, u, v)
            ridge = (dy // 3) % 2 == 0
            c = blend_rgba(gc, GOLD_SP if ridge else GOLD_MD, 0.42)
            if dy == 0:
                c = GOLD_SP
                gpx[u + dx, v + dy] = (255, 224, 130, 95)
            elif dx == w - 1:
                c = mix(c, GOLD_DK, 0.45)
            elif ty < 0.22:
                c = mix(c, GOLD_SP, 0.45)
            px[u + dx, v + dy] = noise(c, 1)


def paint_dragon_scales(px, gpx, u, v, w, h, horiz=False, dorsal_gold=False, mirror_x=False):
    """Vivid ComfyUI overlapping royal crimson dragon scales with warm gold belly/ridge highlights!"""
    tile = MAT_DSCALE_H if horiz else MAT_DSCALE_V
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            px_x = (w - 1 - dx) if mirror_x else dx
            sc = sample(tile, dx, dy, u, v)
            c = scale_rgb(sc, 1.08 - 0.16 * ty)
            if dorsal_gold and dy <= max(1, h // 5):
                gc = sample(MAT_GOLD, dx, dy, u, v)
                c = blend_rgba(gc, GOLD_SP, 0.35)
            elif ty > 0.78:
                c = blend_rgba(c, GOLD_HI, 0.42)
            px[u + px_x, v + dy] = noise(c, 1)


def paint_valkyrie_bodice(px, gpx, u, v, w, h, fn):
    """Concept C Valkyrie torso: gleaming sculpted golden breastplate over vivid crimson hourglass waist!"""
    cx = (w - 1) / 2.0
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = abs(dx - cx) / max(1.0, cx)
            gc = sample(MAT_GOLD, dx, dy, u, v)
            vc = sample(MAT_CRIMSON, dx, dy, u, v)
            if fn == "north":
                # Upper sculpted gold breastplate + shoulder gorget + V-shaped gold waist ribs framing crimson center!
                in_breastplate = (ty < 0.46) or (ty < 0.56 and tx > 0.38)
                in_side_armor = (tx > 0.62 - 0.18 * (1.0 - ty))
                in_v_waist = (ty > 0.78 and tx < 0.58)
                if ty < 0.10 and tx < 0.42:
                    # Clean warm collarbone skin above collar
                    c = mix(SKIN_SP, SKIN_HI, tx)
                elif in_breastplate or in_side_armor or in_v_waist:
                    c = blend_rgba(gc, GOLD_SP if (ty < 0.28 and tx < 0.55) else GOLD_HI, 0.34)
                    # Sculpted bust & filigree seam contours
                    if abs(ty - 0.44) < 0.05 and tx < 0.75:
                        c = GOLD_DK
                    elif abs(tx - 0.34) < 0.08 and 0.18 < ty < 0.40:
                        c = GOLD_SP
                else:
                    # Vivid royal scarlet hourglass center bodice!
                    c = scale_rgb(blend_rgba(vc, CRIM_HI, 0.25), 1.06 - 0.16 * tx)
                # Center glowing ruby chest brooch!
                if abs(dx - cx) + abs(dy - h * 0.24) <= 1.8:
                    c = RUBY_SP if abs(dx - cx) + abs(dy - h * 0.24) < 0.9 else RUBY_HI
                    gpx[u + dx, v + dy] = (255, 72, 92, 225)
            elif fn == "south":
                # Golden back cuirass + crimson lower waist
                if ty < 0.58 or tx > 0.58:
                    c = blend_rgba(gc, GOLD_HI, 0.32)
                    if abs(dx - cx) < 1.0:
                        c = GOLD_DK
                else:
                    c = blend_rgba(vc, CRIM_HI, 0.22)
            else:
                c = blend_rgba(gc, GOLD_HI, 0.32) if ty < 0.62 else blend_rgba(vc, CRIM_MD, 0.25)
            px[u + dx, v + dy] = noise(c, 1)


def paint_belt_hippolyta(px, gpx, u, v, w, h, fn):
    """Gleaming Girdle of Hippolyta: royal burnished gold plates + vivid crimson leather + glowing ruby core!"""
    for dy in range(h):
        for dx in range(w):
            gc = sample(MAT_GOLD, dx, dy, u, v)
            if dy == 0:
                c = GOLD_SP
            elif dy == h - 1:
                c = GOLD_DK
            elif dy in (h // 2 - 1, h // 2):
                c = blend_rgba(sample(MAT_CRIMSON, dx, dy, u, v), CRIM_HI, 0.35) if (dx // 2) % 2 == 0 else GOLD_HI
            else:
                c = blend_rgba(gc, GOLD_HI, 0.38)
            px[u + dx, v + dy] = noise(c, 1)
    if fn == "north" and w >= 10:
        cx, cy = w // 2, h // 2
        for dy in range(-2, 3):
            for dx in range(-2, 3):
                if 0 <= cy + dy < h and 0 <= cx + dx < w:
                    md = abs(dx) + abs(dy)
                    if md <= 1:
                        px[u + cx + dx, v + cy + dy] = RUBY_SP if md == 0 else RUBY_HI
                        gpx[u + cx + dx, v + cy + dy] = (255, 70, 90, 235)
                    elif md == 2:
                        px[u + cx + dx, v + cy + dy] = GOLD_SP


def paint_white_skirt_panel(px, u, v, w, h):
    """Concept C pure snow-white pleated flowing Valkyrie side skirt with gleaming gold trim!"""
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            pleat = 0.5 + 0.5 * math.sin(dx * 0.72)
            ic = sample(MAT_IVORY, dx, dy, u, v)
            c = blend_rgba(ic, SNOW_SP, 0.65)
            c = scale_rgb(c, 0.92 + 0.10 * pleat - 0.06 * ty)
            if dx <= 1 or dx >= w - 2 or dy >= h - 2:
                c = GOLD_HI if (dx in (1, w - 2) or dy == h - 2) else GOLD_MD
            px[u + dx, v + dy] = noise(c, 1)


def paint_crimson_tabard(px, gpx, u, v, w, h):
    """Vivid royal crimson front Valkyrie tabard with V-point cutout & gleaming golden crest!"""
    cx = (w - 1) / 2.0
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = abs(dx - cx) / max(1.0, cx)
            if ty > 0.74 and tx > (1.0 - (ty - 0.74) / 0.26):
                px[u + dx, v + dy] = CLEAR
                continue
            is_edge = (dx == 0 or dx == w - 1 or (ty > 0.66 and tx > (1.0 - (ty - 0.66) / 0.34) - 0.16))
            if is_edge:
                c = GOLD_SP if dx in (0, w - 1) else GOLD_HI
            else:
                vc = sample(MAT_CRIMSON, dx, dy, u, v)
                c = scale_rgb(blend_rgba(vc, CRIM_HI, 0.25), 1.06 - 0.22 * ty)
            if abs(dx - cx) + abs(dy - h * 0.42) <= 1.8:
                c = GOLD_SP
                if abs(dx - cx) + abs(dy - h * 0.42) <= 0.9:
                    c = RUBY_SP
                    gpx[u + dx, v + dy] = (255, 76, 96, 220)
            px[u + dx, v + dy] = noise(c, 1)


def paint_valkyrie_cape(px, gpx, u, v, w, h):
    """Royal scarlet silk-velvet swallowtail cape with gleaming gold border & golden dragon emblem!"""
    cx = (w - 1) / 2.0
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = abs(dx - cx) / max(1.0, cx)
            if ty > 0.78 and tx < (ty - 0.78) / 0.22 * 0.48:
                px[u + dx, v + dy] = CLEAR
                continue
            if ty > 0.92 and tx > 0.86:
                px[u + dx, v + dy] = CLEAR
                continue
            is_border = (dx <= 1 or dx >= w - 2 or (ty > 0.74 and tx < (ty - 0.74) / 0.26 * 0.60) or dy >= h - 2)
            if is_border:
                c = GOLD_SP if (dx in (1, w - 2) or dy == h - 2) else GOLD_HI
            else:
                vc = sample(MAT_CRIMSON, dx, dy, u, v)
                fold = 0.5 + 0.5 * math.sin(dx * 0.52)
                c = scale_rgb(blend_rgba(vc, CRIM_HI, 0.24), 0.78 + 0.34 * fold * (1.0 - ty * 0.28))
            px[u + dx, v + dy] = noise(c, 1)
    # Radiant golden Valkyrie diamond crest
    cy = int(h * 0.36)
    for dy in range(-5, 6):
        for dx in range(-5, 6):
            md = abs(dx) + abs(dy)
            if md in (3, 4) or (dx == 0 and abs(dy) <= 5) or (dy == 0 and abs(dx) <= 4):
                if 3 <= cx + dx < w - 3 and 3 <= cy + dy < h - 6:
                    px[u + int(cx) + dx, v + cy + dy] = GOLD_SP
                    if md <= 1:
                        px[u + int(cx) + dx, v + cy + dy] = RUBY_SP
                        gpx[u + int(cx) + dx, v + cy + dy] = (255, 86, 98, 225)


def paint_dragon_wing_cutout(px, gpx, u, v, w, h, flip_x=False):
    """Concept C glorious Golden-and-Crimson Valkyrie Dragon Wing!
    Golden feathered leading wing-crest + sweeping layered vivid scarlet dragon-feather blades!"""
    step = 1
    for dy in range(h):
        ny = dy / max(1, h - 1)  # 0 top swept wingtip .. 1 lower trailing edge
        for dx in range(w):
            px_x = (w - 1 - dx) if flip_x else dx
            nx = dx / max(1, w - 1)  # 0 shoulder attach .. 1 outer wing tip
            # Graceful upward-swept Valkyrie wing arc!
            top_edge = 0.55 * ((1.0 - nx) ** 1.35)
            # 6 dramatic separated scalloped crimson dragon-wing feather blades along outer/bottom contour!
            blade_wave = 0.08 * math.sin(nx * math.pi * 6.0)
            bot_edge = 0.94 - 0.36 * (nx ** 1.15) + blade_wave
            # Notches between outer flight feathers for ultra-crisp Concept C silhouette!
            if nx > 0.35:
                finger_phase = ((ny - top_edge) / max(0.15, bot_edge - top_edge)) * 5.0
                f_frac = finger_phase - math.floor(finger_phase)
                finger_len = 1.0 - 0.09 * math.floor(finger_phase)
                if f_frac > 0.80 and nx > finger_len - 0.24:
                    px[u + px_x, v + dy] = CLEAR
                    continue
                if nx > finger_len:
                    px[u + px_x, v + dy] = CLEAR
                    continue
            if ny < top_edge or ny > bot_edge:
                px[u + px_x, v + dy] = CLEAR
                continue
            rel = (ny - top_edge) / max(0.08, bot_edge - top_edge)
            # Thick gleaming golden upper covert feathers (Concept C's iconic gold shoulder-to-wing transition!)
            if rel < 0.36 or (nx < 0.38 and rel < 0.60):
                gc = sample(MAT_GOLD, dx, dy, u, v)
                feath_rib = 0.5 + 0.5 * math.sin((nx * 14.0 - ny * 4.0))
                c = blend_rgba(gc, GOLD_SP if (rel < 0.12 or feath_rib > 0.7) else GOLD_HI, 0.42)
                if rel < 0.08:
                    gpx[u + px_x, v + dy] = (255, 226, 130, 120)
            else:
                # Vivid royal scarlet dragon-feather flight blades with golden shafts & bright glowing crimson tips!
                vc = sample(MAT_CRIMSON, dx, dy, u, v)
                sc = sample(MAT_DSCALE_H, dx, dy, u, v)
                c = blend_rgba(vc, sc, 0.35)
                c = scale_rgb(c, 1.12 - 0.22 * (1.0 - nx))
                # Fine golden feather quill ribs
                finger_phase = rel * 5.0
                if abs(finger_phase - round(finger_phase)) < 0.09:
                    c = GOLD_HI if nx < 0.72 else GOLD_SP
                elif nx > 0.84 or ny > bot_edge - 0.07:
                    c = CRIM_SP
                    gpx[u + px_x, v + dy] = (255, 88, 96, 155)
            px[u + px_x, v + dy] = noise(c, 1)


def paint_tail_spade_cutout(px, gpx, u, v, w, h, mirror_x=False):
    """Ornate golden-framed crimson crystal dragon tail spade fin!"""
    for dy in range(h):
        ny = (dy / max(1, h - 1)) * 2.0 - 1.0  # -1 top .. +1 bottom
        ay = abs(ny)
        for dx in range(w):
            px_x = (w - 1 - dx) if mirror_x else dx
            nx = dx / max(1, w - 1)  # 0 attach .. 1 pointed dragon spade tip
            # Graceful leaf-spade contour
            half = math.sin(nx * math.pi) * 0.94 if nx < 0.65 else (1.0 - nx) / 0.35 * 0.84
            if ay > half:
                px[u + px_x, v + dy] = CLEAR
                continue
            if half - ay < 0.16 or nx < 0.14:
                c = GOLD_SP if ny < 0 else GOLD_HI
                if nx > 0.75:
                    gpx[u + px_x, v + dy] = (255, 224, 120, 160)
            elif ay < 0.22:
                c = RUBY_SP if nx > 0.45 else RUBY_HI
                gpx[u + px_x, v + dy] = (255, 76, 92, 220)
            else:
                vc = sample(MAT_CRIMSON, dx, dy, u, v)
                c = blend_rgba(vc, CRIM_HI, 0.35)
            px[u + px_x, v + dy] = noise(c, 1)


def paint_valkyrie_face(px, gpx, u, v, w, h):
    """Bright anime Valkyrie Dragon-Girl face: porcelain warm skin, vivid glowing golden-amber dragon eyes!"""
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = abs(dx - (w - 1) / 2.0) / max(1.0, w / 2.0)
            c = mix(SKIN_SP, SKIN_MD, ty * 0.26 + (tx ** 2) * 0.28)
            # Soft warm peach-rose cheek blush
            if int(h * 0.60) <= dy <= int(h * 0.74) and 0.52 <= tx <= 0.84:
                c = mix(c, rgb("#FF9CA4"), 0.34)
            px[u + dx, v + dy] = noise(c, 1)
    # Expressive anime Valkyrie Dragon-Girl eyes (crisp dark lashes + radiant glowing gold-amber irises!)
    ey = int(h * 0.42)
    eh, ew = 4, 4
    for ex in (int(w * 0.14), w - int(w * 0.14) - ew):
        for x in range(max(0, ex - 1), min(w, ex + ew + 1)):
            px[u + x, v + ey - 1] = LASH_DK
        for dy in range(eh):
            for dx in range(ew):
                if dx in (1, 2):
                    if dy == 0:
                        c = EYE_DK
                    elif dy == 1:
                        c = EYE_CORE if dx == 1 else EYE_HI
                    elif dy == 2:
                        c = EYE_HI if dx == 1 else EYE_MD
                    else:
                        c = EYE_CORE
                    px[u + ex + dx, v + ey + dy] = c
                    if dy in (1, 2, 3):
                        gpx[u + ex + dx, v + ey + dy] = (255, 198, 72, 220)
                else:
                    px[u + ex + dx, v + ey + dy] = (255, 252, 248, 255)
        px[u + ex + 1, v + ey + 1] = (255, 255, 255, 255)
    # Subtle serene confident rose smile
    my = int(h * 0.81)
    cx = w // 2
    for dx in range(cx - 1, cx + 1):
        px[u + dx, v + my] = mix(SKIN_DK, CRIM_SP, 0.48)


def paint_silver_hair(px, u, v, w, h, taper=False):
    """Silky pure luminous silver-white flowing hair (bright pearl sheen, ZERO dirty grey!)."""
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            if taper and ty > 0.76 and (dx // 2) % 2 == 1 and ty > 0.76 + 0.24 * ((dx % 3) / 2.0):
                px[u + dx, v + dy] = CLEAR
                continue
            wave = 0.5 + 0.5 * math.sin(dx * 0.65)
            sheen = 1.0 - abs(ty - 0.34) * 1.5
            t_col = max(0.0, min(1.0, wave * 0.50 + sheen * 0.50))
            c = mix(HAIR_SH, HAIR_SP, t_col)
            if ty > 0.82:
                c = mix(c, HAIR_DK, 0.22)
            px[u + dx, v + dy] = noise(c, 1)


def paint_valkyrie_spearhead(px, gpx, u, v, w, h):
    """Concept C ornate winged golden Valkyrie spearhead inlaid with twin glowing crimson rubies!"""
    cx = (w - 1) / 2.0
    for dy in range(h):
        ty = dy / max(1, h - 1)  # 0 sharp tip .. 1 winged socket
        if ty < 0.52:
            half = (w / 2.0) * (0.10 + 0.86 * (ty / 0.52) ** 0.85)
        elif ty < 0.76:
            # Elegant inward waist then winged guard flare!
            half = (w / 2.0) * (0.96 - 0.48 * ((ty - 0.52) / 0.24))
        else:
            half = (w / 2.0) * (0.48 + 0.44 * math.sin(((ty - 0.76) / 0.24) * math.pi))
        for dx in range(w):
            dist = abs(dx - cx)
            if dist > half:
                px[u + dx, v + dy] = CLEAR
                continue
            gc = sample(MAT_GOLD, dx, dy, u, v)
            # Twin glowing crimson ruby inlays along central spine!
            r1 = abs(dx - cx) / 1.4 + abs(dy - h * 0.44) / 2.2
            r2 = abs(dx - cx) / 1.1 + abs(dy - h * 0.78) / 1.6
            if r1 < 1.0 or r2 < 1.0:
                c = RUBY_SP if (r1 < 0.45 or r2 < 0.45) else RUBY_HI
                gpx[u + dx, v + dy] = (255, 66, 86, 240)
            elif dist > half - 1.3:
                c = GOLD_SP
                if ty < 0.40:
                    gpx[u + dx, v + dy] = (255, 232, 140, 140)
            else:
                c = blend_rgba(gc, GOLD_SP if dx < cx else GOLD_MD, 0.38)
            px[u + dx, v + dy] = noise(c, 1)


def paint_valkyrie_shield(px, gpx, u, v, w, h):
    """TRUE ROUND gleaming Gold & Royal Crimson Valkyrie Dragon-Sunburst Hero Shield!"""
    cx, cy = (w - 1) / 2.0, (h - 1) / 2.0
    rx, ry = w / 2.0, h / 2.0
    for dy in range(h):
        for dx in range(w):
            nx = (dx - cx) / rx
            ny = (dy - cy) / ry
            r = math.sqrt(nx * nx + ny * ny)
            if r > 0.98:
                px[u + dx, v + dy] = CLEAR
                continue
            ang = math.atan2(ny, nx)
            gc = sample(MAT_GOLD, dx, dy, u, v)
            vc = sample(MAT_CRIMSON, dx, dy, u, v)
            if r > 0.80:
                c = blend_rgba(gc, GOLD_SP if ny < -0.1 else GOLD_DK, 0.45 if r > 0.92 else 0.25)
            elif r > 0.72:
                c = CRIM_DK
            elif r < 0.24:
                c = RUBY_SP if r < 0.13 else RUBY_HI
                gpx[u + dx, v + dy] = (255, 68, 88, 240)
            elif r < 0.34:
                c = GOLD_SP
            elif abs(math.sin(ang * 4.0)) < 0.17 and r < 0.68:
                c = GOLD_SP if r < 0.52 else GOLD_HI
                if r < 0.48:
                    gpx[u + dx, v + dy] = (255, 220, 120, 140)
            else:
                c = scale_rgb(blend_rgba(vc, CRIM_HI, 0.28), 1.08 - 0.28 * r)
            px[u + dx, v + dy] = noise(c, 1)


def paint_leg_valkyrie(px, gpx, u, v, w, h):
    """Porcelain thigh peeking above tall gleaming golden Valkyrie greave boot with crimson knee gem!"""
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            if ty < 0.32:
                # Warm bright sunlit thigh skin
                tx = abs(dx - (w - 1) / 2.0) / max(1.0, w / 2.0)
                c = mix(SKIN_SP, SKIN_MD, tx * 0.45 + ty * 0.3)
            elif ty < 0.40:
                # Crimson lace cuff above golden boot
                c = CRIM_HI if dx % 2 == 0 else GOLD_SP
            else:
                gc = sample(MAT_GOLD, dx, dy, u, v)
                c = blend_rgba(gc, GOLD_SP if dx < w * 0.4 else GOLD_SH, 0.35)
                if dy == h - 1 or dx == w - 1:
                    c = GOLD_DK
            px[u + dx, v + dy] = noise(c, 1)


def make_model():
    img = Image.new("RGBA", (TEX_W, TEX_H), CLEAR)
    glow = Image.new("RGBA", (TEX_W, TEX_H), CLEAR)
    px, gpx = img.load(), glow.load()
    packer = ShelfPacker(UV_W, UV_H)
    bones: dict[str, dict] = {}
    pending: list[dict] = []

    def bone(name, pivot, parent=None, rotation=None):
        b = {"name": name, "pivot": [round(float(x), 2) for x in pivot], "cubes": []}
        if parent:
            b["parent"] = parent
        if rotation:
            b["rotation"] = [round(float(x), 2) for x in rotation]
        bones[name] = b

    def cube(bname, origin, size, style, pivot=None, rotation=None, extra=None):
        pending.append({
            "bname": bname,
            "origin": [round(float(x), 3) for x in origin],
            "w": max(1, int(round(size[0]))),
            "h": max(1, int(round(size[1]))),
            "d": max(1, int(round(size[2]))),
            "style": style,
            "pivot": [round(float(x), 2) for x in pivot] if pivot is not None else None,
            "rotation": [round(float(x), 2) for x in rotation] if rotation is not None else None,
            "extra": extra or {},
        })

    def flush():
        uv_cache: dict[tuple, tuple[int, int]] = {}
        SHAREABLE = {"gold", "horn", "ruby", "sleeve", "steel", "skin", "crimson_scale_v"}
        for it in sorted(pending, key=lambda c: c["d"] + c["h"], reverse=True):
            w, h, d, st, ex = it["w"], it["h"], it["d"], it["style"], it["extra"]
            ckey = (w, h, d, st, tuple(sorted(ex.items()))) if st in SHAREABLE else None
            if ckey is not None and ckey in uv_cache:
                u, v = uv_cache[ckey]
                c = {"origin": it["origin"], "size": [w, h, d], "uv": [u, v]}
                if it["pivot"] is not None:
                    c["pivot"] = it["pivot"]
                if it["rotation"] is not None:
                    c["rotation"] = it["rotation"]
                bones[it["bname"]]["cubes"].append(c)
                continue

            u, v = packer.alloc(2 * (w + d), d + h)
            if ckey is not None:
                uv_cache[ckey] = (u, v)

            for fn, (fx, fy, fw, fh) in box_faces(u, v, w, h, d).items():
                pu, pv, pw, ph = fx * UV_SCALE, fy * UV_SCALE, fw * UV_SCALE, fh * UV_SCALE
                if st in ("cloak", "tabard", "spear_head", "hoplon", "wing_r", "wing_l") and fn not in ("north", "south"):
                    continue
                if st == "tail_spade" and fn not in ("east", "west"):
                    continue

                if st == "bodice":
                    paint_valkyrie_bodice(px, gpx, pu, pv, pw, ph, fn)
                elif st == "belt":
                    paint_belt_hippolyta(px, gpx, pu, pv, pw, ph, fn)
                elif st == "white_skirt":
                    paint_white_skirt_panel(px, pu, pv, pw, ph)
                elif st == "tabard":
                    paint_crimson_tabard(px, gpx, pu, pv, pw, ph)
                elif st == "cloak":
                    paint_valkyrie_cape(px, gpx, pu, pv, pw, ph)
                elif st == "gold":
                    paint_gold_plate(px, pu, pv, pw, ph)
                elif st == "horn":
                    paint_dragon_horn(px, gpx, pu, pv, pw, ph)
                elif st == "crimson_scale_h":
                    paint_dragon_scales(px, gpx, pu, pv, pw, ph, horiz=True, dorsal_gold=True, mirror_x=(fn == "west"))
                elif st == "crimson_scale_v":
                    paint_dragon_scales(px, gpx, pu, pv, pw, ph, horiz=False, dorsal_gold=False, mirror_x=(fn == "west"))
                elif st == "wing_r":
                    # Right wing (-X): inner attach on +X, outer tip on -X -> flip_x=(fn == "south")
                    paint_dragon_wing_cutout(px, gpx, pu, pv, pw, ph, flip_x=(fn == "north"))
                elif st == "wing_l":
                    # Left wing (+X): inner attach on -X, outer tip on +X -> flip_x=(fn == "south")
                    paint_dragon_wing_cutout(px, gpx, pu, pv, pw, ph, flip_x=(fn == "south"))
                elif st == "tail_spade":
                    paint_tail_spade_cutout(px, gpx, pu, pv, pw, ph, mirror_x=(fn == "west"))
                elif st == "valk_leg":
                    paint_leg_valkyrie(px, gpx, pu, pv, pw, ph)
                elif st == "sleeve":
                    for dy in range(ph):
                        for dx in range(pw):
                            c = SLEEVE_HI if dx == 0 else (SLEEVE_DK if dx == pw - 1 else SLEEVE_MD)
                            px[pu + dx, pv + dy] = noise(c, 1)
                elif st == "steel":
                    for dy in range(ph):
                        for dx in range(pw):
                            sc = sample(MAT_STEEL, dx, dy, pu, pv)
                            px[pu + dx, pv + dy] = blend_rgba(sc, STEEL_SP if dx == 0 else STEEL_HI, 0.35)
                elif st == "crimson_grip":
                    for dy in range(ph):
                        for dx in range(pw):
                            vc = sample(MAT_CRIMSON, dx, dy, pu, pv)
                            c = GOLD_HI if (dx + dy) % 5 == 0 else blend_rgba(vc, CRIM_HI, 0.30)
                            px[pu + dx, pv + dy] = noise(c, 1)
                elif st == "skin":
                    for dy in range(ph):
                        for dx in range(pw):
                            px[pu + dx, pv + dy] = mix(SKIN_SP, SKIN_MD, dy / max(1, ph - 1) * 0.45)
                elif st == "head":
                    if fn == "north":
                        paint_valkyrie_face(px, gpx, pu, pv, pw, ph)
                    else:
                        for dy in range(ph):
                            for dx in range(pw):
                                px[pu + dx, pv + dy] = mix(SKIN_HI, SKIN_MD, dy / max(1, ph - 1) * 0.4)
                elif st == "hair":
                    paint_silver_hair(px, pu, pv, pw, ph, taper=False)
                elif st == "hair_tail":
                    paint_silver_hair(px, pu, pv, pw, ph, taper=True)
                elif st == "ruby":
                    for dy in range(ph):
                        for dx in range(pw):
                            c = RUBY_SP if (dx == 0 and dy == 0) else (RUBY_HI if dy < ph * 0.65 else RUBY_MD)
                            px[pu + dx, pv + dy] = c
                            gpx[pu + dx, pv + dy] = (255, 68, 92, 240)
                elif st == "spear_head":
                    paint_valkyrie_spearhead(px, gpx, pu, pv, pw, ph)
                elif st == "hoplon":
                    paint_valkyrie_shield(px, gpx, pu, pv, pw, ph)

            c = {"origin": it["origin"], "size": [w, h, d], "uv": [u, v]}
            if it["pivot"] is not None:
                c["pivot"] = it["pivot"]
            if it["rotation"] is not None:
                c["rotation"] = it["rotation"]
            bones[it["bname"]]["cubes"].append(c)

    # =========================================================================
    #  TRIAL SENTINEL v3 — CRIMSON-GOLD VALKYRIE DRAGON-GIRL (Concept C)
    # =========================================================================
    bone("root", [0, 0, 0])
    bone("body", [0, 12, 0], parent="root")

    # ---- Slender Legs: Sunlit Thighs + Tall Gleaming Golden Valkyrie Greaves ----
    bone("leg_right", [-2.0, 12, 0], parent="body")
    cube("leg_right", [-3.8, 0, -2.0], [4, 12, 4], "valk_leg")
    cube("leg_right", [-4.0, 6.2, -2.5], [4, 2, 1], "gold")   # sculpted golden knee guard
    cube("leg_right", [-2.5, 6.6, -2.8], [1, 1, 1], "ruby")   # knee ruby pip

    bone("leg_left", [2.0, 12, 0], parent="body")
    cube("leg_left", [-0.2, 0, -2.0], [4, 12, 4], "valk_leg")
    cube("leg_left", [0.0, 6.2, -2.5], [4, 2, 1], "gold")
    cube("leg_left", [1.5, 6.6, -2.8], [1, 1, 1], "ruby")

    # ---- Torso: Sculpted Gold Breastplate + Crimson Hourglass Bodice + War-God Belt ----
    bone("torso", [0, 12, 0], parent="body")
    cube("torso", [-4.0, 12, -2.0], [8, 12, 4], "bodice")
    cube("torso", [-4.5, 11.4, -2.6], [9, 3, 5], "belt")      # Girdle of Hippolyta!
    # Angled golden hip tassets flaring gracefully over the white skirt!
    cube("torso", [-5.4, 9.0, -2.2], [2, 4, 5], "gold", pivot=[-4.4, 12.2, 0], rotation=[0, 0, 18])
    cube("torso", [3.4, 9.0, -2.2], [2, 4, 5], "gold", pivot=[4.4, 12.2, 0], rotation=[0, 0, -18])
    # Concept C Pure Snow-White Side-Slit Flowing Skirt Panels + Vivid Crimson Center Tabard!
    cube("torso", [-5.2, 2.2, -1.2], [3, 10, 4], "white_skirt", pivot=[-4.0, 11.5, 0.5], rotation=[6, 0, 11])
    cube("torso", [2.2, 2.2, -1.2], [3, 10, 4], "white_skirt", pivot=[4.0, 11.5, 0.5], rotation=[6, 0, -11])
    cube("torso", [-4.2, 2.8, 1.8], [8, 10, 1], "white_skirt", pivot=[0, 11.8, 2.2], rotation=[10, 0, 0])
    cube("torso", [-2.0, 3.6, -2.8], [4, 9, 1], "tabard")

    # ---- Flowing Royal Scarlet Valkyrie Cape (angles cleanly behind armor, zero tail clipping!) ----
    bone("cape", [0, 23.0, 2.4], parent="torso", rotation=[18, 0, 0])
    cube("cape", [-5.8, 4.0, 2.4], [12, 19, 1], "cloak")

    # ---- GLORIOUS ARTICULATED CRIMSON-GOLD DRAGON WINGS (Concept C High-Swept Valkyrie Silhouette!) ----
    # Right wing (-X) sweeps proudly upward & outward!
    bone("wing_right", [-3.0, 22.4, 2.8], parent="torso", rotation=[-6, 26, 14])
    cube("wing_right", [-10.0, 22.8, 2.3], [8, 2, 2], "gold", pivot=[-3.0, 22.8, 3.0], rotation=[0, 0, -22])
    cube("wing_right", [-16.0, 25.8, 2.5], [8, 2, 1], "gold", pivot=[-9.5, 25.8, 3.0], rotation=[0, 0, -32])
    cube("wing_right", [-21.5, 16.0, 2.7], [20, 19, 1], "wing_r")

    # Left wing (+X)
    bone("wing_left", [3.0, 22.4, 2.8], parent="torso", rotation=[-6, -26, -14])
    cube("wing_left", [2.0, 22.8, 2.3], [8, 2, 2], "gold", pivot=[3.0, 22.8, 3.0], rotation=[0, 0, 22])
    cube("wing_left", [8.0, 25.8, 2.5], [8, 2, 1], "gold", pivot=[9.5, 25.8, 3.0], rotation=[0, 0, 32])
    cube("wing_left", [1.5, 16.0, 2.7], [20, 19, 1], "wing_l")

    # ---- ARTICULATED 3-SEGMENT CRIMSON-GOLD SCALED DRAGON TAIL (emerges cleanly below cape!) ----
    bone("tail_1", [0, 10.6, 2.6], parent="torso", rotation=[-30, 0, 0])
    cube("tail_1", [-2.0, 8.6, 2.6], [4, 4, 9], "crimson_scale_h")
    cube("tail_1", [-0.5, 12.2, 4.5], [1, 2, 6], "gold")

    bone("tail_2", [0, 10.2, 11.2], parent="tail_1", rotation=[24, 0, 0])
    cube("tail_2", [-1.5, 8.7, 11.0], [3, 3, 8], "crimson_scale_h")
    cube("tail_2", [-0.5, 11.4, 12.4], [1, 2, 5], "gold")

    bone("tail_3", [0, 10.0, 18.6], parent="tail_2", rotation=[22, 0, 0])
    cube("tail_3", [-1.0, 9.0, 18.3], [2, 2, 7], "crimson_scale_h")
    cube("tail_3", [-0.5, 6.2, 23.6], [1, 7, 8], "tail_spade")

    # ---- Head: Serene Valkyrie Dragon-Girl Face + Silky Silver-White Hair + SEAMLESS Curved Gold Dragon Horns ----
    bone("head", [0, 24.0, 0], parent="torso")
    cube("head", [-4.0, 24.0, -4.0], [8, 8, 8], "head")
    # Delicate pointed dragon/elf ears!
    cube("head", [-5.6, 27.2, -0.5], [2, 1, 2], "skin", pivot=[-4.0, 27.5, 0], rotation=[0, 18, -14])
    cube("head", [3.6, 27.2, -0.5], [2, 1, 2], "skin", pivot=[4.0, 27.5, 0], rotation=[0, -18, 14])
    # Luminous Silver-White Hair Cap + Soft Side-Swept Bangs + Flowing Front Shoulder Locks
    cube("head", [-4.4, 30.2, -4.4], [9, 3, 9], "hair")
    cube("head", [-4.3, 28.4, -4.6], [3, 2, 1], "hair")
    cube("head", [1.3, 28.4, -4.6], [3, 2, 1], "hair")
    cube("head", [-4.8, 21.0, -4.1], [1, 10, 3], "hair_tail")
    cube("head", [3.8, 21.0, -4.1], [1, 10, 3], "hair_tail")
    # Soft front chest-framing silver hair wisps!
    cube("head", [-4.6, 17.8, -3.5], [1, 6, 2], "hair_tail", pivot=[-4.2, 23.5, -2.5], rotation=[-10, 0, 8])
    cube("head", [3.6, 17.8, -3.5], [1, 6, 2], "hair_tail", pivot=[4.2, 23.5, -2.5], rotation=[-10, 0, -8])

    # Articulated flowing silver-white long back hair (layered & tapered!)
    bone("hair_back", [0, 30.2, 3.6], parent="head", rotation=[12, 0, 0])
    cube("hair_back", [-4.4, 15.2, 3.2], [9, 15, 2], "hair_tail")
    cube("hair_back", [-5.4, 18.5, 3.4], [2, 11, 2], "hair_tail", pivot=[-4.2, 29.5, 4.0], rotation=[4, 0, 12])
    cube("hair_back", [3.4, 18.5, 3.4], [2, 11, 2], "hair_tail", pivot=[4.2, 29.5, 4.0], rotation=[4, 0, -12])

    # Ornate Gleaming Golden Valkyrie Tiara + Glowing Crimson Ruby Forehead Gem!
    cube("head", [-4.5, 30.2, -4.8], [9, 2, 9], "gold")
    cube("head", [-1.5, 29.2, -5.3], [3, 3, 1], "gold")
    cube("head", [-0.5, 29.9, -5.6], [1, 2, 1], "ruby")

    # SEAMLESS PARENT-CHILD CHAINED CURVED GOLDEN DRAGON HORNS (ZERO floating gaps, Concept C crescent sweep!)
    # In Bedrock/rot_xyz: +rz tilts +Y toward -X (outward right), -rz tilts +Y toward +X (outward left)!
    bone("horn_r1", [-3.2, 31.2, -2.2], parent="head", rotation=[-10, 0, 48])
    cube("horn_r1", [-4.7, 30.8, -3.7], [3, 5, 3], "horn")
    bone("horn_r2", [-3.2, 35.4, -2.2], parent="horn_r1", rotation=[-6, 0, -28])
    cube("horn_r2", [-4.2, 35.0, -3.2], [2, 5, 2], "horn")
    bone("horn_r3", [-3.2, 39.6, -2.2], parent="horn_r2", rotation=[4, 0, -32])
    cube("horn_r3", [-3.7, 39.2, -2.7], [1, 5, 2], "horn")

    bone("horn_l1", [3.2, 31.2, -2.2], parent="head", rotation=[-10, 0, -48])
    cube("horn_l1", [1.7, 30.8, -3.7], [3, 5, 3], "horn")
    bone("horn_l2", [3.2, 35.4, -2.2], parent="horn_l1", rotation=[-6, 0, 28])
    cube("horn_l2", [2.2, 35.0, -3.2], [2, 5, 2], "horn")
    bone("horn_l3", [3.2, 39.6, -2.2], parent="horn_l2", rotation=[4, 0, 32])
    cube("horn_l3", [2.7, 39.2, -2.7], [1, 5, 2], "horn")

    # ---- Right Arm (-X): Layered Winged Golden Pauldron + Radiant Ruby Valkyrie Spear! ----
    bone("arm_right", [-5.0, 22.5, 0], parent="torso", rotation=[-14, 0, 12])
    cube("arm_right", [-8.2, 20.8, -2.8], [5, 3, 6], "gold", pivot=[-5.6, 23.2, 0], rotation=[0, 0, 18])
    cube("arm_right", [-9.0, 22.8, -1.5], [3, 2, 3], "gold", pivot=[-6.5, 23.5, 0], rotation=[0, 0, 34])
    cube("arm_right", [-7.6, 21.8, -3.1], [2, 1, 1], "ruby")
    cube("arm_right", [-7.2, 15.8, -1.8], [3, 7, 3], "sleeve")
    cube("arm_right", [-7.6, 12.2, -2.2], [4, 4, 4], "gold")   # sculpted golden gauntlet!
    cube("arm_right", [-7.0, 10.6, -1.7], [3, 2, 3], "sleeve") # gloved hand

    bone("spear", [-6.6, 12.2, -2.0], parent="arm_right", rotation=[10, 0, 6])
    cube("spear", [-7.1, 0.0, -2.5], [1, 12, 1], "steel")      # lower silver-steel blade shaft
    cube("spear", [-7.3, 11.2, -2.7], [2, 1, 2], "gold")       # crossguard collar
    cube("spear", [-7.3, 12.0, -2.7], [2, 7, 2], "crimson_grip")
    cube("spear", [-7.1, 19.0, -2.5], [1, 14, 1], "gold")
    cube("spear", [-7.4, 32.0, -2.9], [2, 2, 2], "gold")
    cube("spear", [-9.6, 33.4, -2.3], [6, 12, 1], "spear_head")  # Concept C winged ruby-gold spearhead!

    # ---- Left Arm (+X): Layered Winged Golden Pauldron + TRUE ROUND Gold-Crimson Hero Shield! ----
    bone("arm_left", [5.0, 22.5, 0], parent="torso", rotation=[-22, 0, -12])
    cube("arm_left", [3.2, 20.8, -2.8], [5, 3, 6], "gold", pivot=[5.6, 23.2, 0], rotation=[0, 0, -18])
    cube("arm_left", [6.0, 22.8, -1.5], [3, 2, 3], "gold", pivot=[6.5, 23.5, 0], rotation=[0, 0, -34])
    cube("arm_left", [5.6, 21.8, -3.1], [2, 1, 1], "ruby")
    cube("arm_left", [4.2, 15.8, -1.8], [3, 7, 3], "sleeve")
    cube("arm_left", [3.6, 12.2, -2.2], [4, 4, 4], "gold")
    cube("arm_left", [4.0, 10.6, -1.7], [3, 2, 3], "sleeve")

    bone("shield", [6.6, 15.0, -2.4], parent="arm_left", rotation=[0, -22, 0])
    cube("shield", [1.0, 9.0, -3.0], [12, 12, 1], "hoplon")

    flush()

    geo = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.trial_sentinel",
                "texture_width": UV_W,
                "texture_height": UV_H,
                "visible_bounds_width": 4.2,
                "visible_bounds_height": 4.2,
                "visible_bounds_offset": [0, 1.8, 0],
            },
            "bones": list(bones.values()),
        }],
    }

    def kf(v): return {"post": v, "lerp_mode": "catmullrom"}
    # Additive GeckoLib 4 animations (deltas relative to .geo.json rest pose!)
    anims = {
        "format_version": "1.8.0",
        "animations": {
            "animation.trial_sentinel.idle": {
                "loop": True,
                "animation_length": 3.2,
                "bones": {
                    "body": {"position": {"0.0": kf([0, 0, 0]), "1.6": kf([0, 0.4, 0]), "3.2": kf([0, 0, 0])}},
                    "head": {"rotation": {"0.0": kf([0, -2.5, 0]), "1.6": kf([1.5, 2.5, 0]), "3.2": kf([0, -2.5, 0])}},
                    "hair_back": {"rotation": {"0.0": kf([0, 0, 0]), "1.6": kf([5, 0, 0]), "3.2": kf([0, 0, 0])}},
                    "cape": {"rotation": {"0.0": kf([0, 0, 0]), "1.6": kf([6, 0, 0]), "3.2": kf([0, 0, 0])}},
                    "wing_right": {"rotation": {"0.0": kf([0, 0, 0]), "1.6": kf([2, 8, -5]), "3.2": kf([0, 0, 0])}},
                    "wing_left": {"rotation": {"0.0": kf([0, 0, 0]), "1.6": kf([2, -8, 5]), "3.2": kf([0, 0, 0])}},
                    "tail_1": {"rotation": {"0.0": kf([0, -8, 0]), "1.6": kf([3, 8, 0]), "3.2": kf([0, -8, 0])}},
                    "tail_2": {"rotation": {"0.0": kf([0, -10, 0]), "1.6": kf([2, 10, 0]), "3.2": kf([0, -10, 0])}},
                    "tail_3": {"rotation": {"0.0": kf([0, -12, 0]), "1.6": kf([2, 12, 0]), "3.2": kf([0, -12, 0])}},
                },
            },
            "animation.trial_sentinel.walk": {
                "loop": True,
                "animation_length": 0.9,
                "bones": {
                    "leg_right": {"rotation": {"0.0": kf([-22, 0, 0]), "0.45": kf([22, 0, 0]), "0.9": kf([-22, 0, 0])}},
                    "leg_left": {"rotation": {"0.0": kf([22, 0, 0]), "0.45": kf([-22, 0, 0]), "0.9": kf([22, 0, 0])}},
                    "cape": {"rotation": {"0.0": kf([6, 0, 0]), "0.45": kf([12, 0, 0]), "0.9": kf([6, 0, 0])}},
                    "hair_back": {"rotation": {"0.0": kf([5, 0, 0]), "0.45": kf([11, 0, 0]), "0.9": kf([5, 0, 0])}},
                    "wing_right": {"rotation": {"0.0": kf([-2, 6, -6]), "0.45": kf([2, -4, 4]), "0.9": kf([-2, 6, -6])}},
                    "wing_left": {"rotation": {"0.0": kf([-2, -6, 6]), "0.45": kf([2, 4, -4]), "0.9": kf([-2, -6, 6])}},
                    "tail_1": {"rotation": {"0.0": kf([0, -12, 0]), "0.45": kf([2, 12, 0]), "0.9": kf([0, -12, 0])}},
                    "tail_2": {"rotation": {"0.0": kf([0, -14, 0]), "0.45": kf([0, 14, 0]), "0.9": kf([0, -14, 0])}},
                },
            },
            "animation.trial_sentinel.attack": {
                "loop": False,
                "animation_length": 0.65,
                "bones": {
                    "arm_right": {"rotation": {"0.0": kf([0, 0, 0]), "0.18": kf([-42, 0, -2]), "0.34": kf([-78, 0, -6]), "0.65": kf([0, 0, 0])}},
                    "spear": {"rotation": {"0.0": kf([0, 0, 0]), "0.18": kf([60, 0, 0]), "0.34": kf([74, 0, 0]), "0.65": kf([0, 0, 0])}},
                    "arm_left": {"rotation": {"0.0": kf([0, 0, 0]), "0.22": kf([-24, 18, -4]), "0.65": kf([0, 0, 0])}},
                    "wing_right": {"rotation": {"0.0": kf([0, 0, 0]), "0.20": kf([-6, -14, -14]), "0.40": kf([4, 18, 4]), "0.65": kf([0, 0, 0])}},
                    "wing_left": {"rotation": {"0.0": kf([0, 0, 0]), "0.20": kf([-6, 14, 14]), "0.40": kf([4, -18, -4]), "0.65": kf([0, 0, 0])}},
                    "tail_1": {"rotation": {"0.0": kf([0, 0, 0]), "0.22": kf([8, 20, 0]), "0.45": kf([-4, -16, 0]), "0.65": kf([0, 0, 0])}},
                },
            },
        },
    }

    (RES / "geo" / "trial_sentinel.geo.json").write_text(json.dumps(geo, indent=2), encoding="utf-8")
    (RES / "animations" / "trial_sentinel.animation.json").write_text(json.dumps(anims, indent=2), encoding="utf-8")
    img.save(RES / "textures" / "entity" / "trial_sentinel.png")
    glow.save(RES / "textures" / "entity" / "trial_sentinel_glowmask.png")
    print(f"[EXPORTED] trial_sentinel v3 (Crimson-Gold Valkyrie Dragon-Girl) box_uv={packer.y + packer.row_h}/{UV_H} png={TEX_W}x{TEX_H}")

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
        ch = []
        cur = bmap.get(bname)
        while cur:
            ch.append(cur)
            cur = bmap.get(cur.get("parent"))
        return ch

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

    views = [("Front", 0, 4), ("3/4 Hero", 28, 8), ("Side", 88, 4), ("Back", 178, 5)]
    cw, ch = 420, 500
    sheet = Image.new("RGBA", (cw * 4, ch), (24, 28, 38, 255))
    glow_layer = Image.new("RGBA", (cw * 4, ch), (0, 0, 0, 0))
    gpix_all = glow_layer.load()
    spix = sheet.load()
    sdraw = ImageDraw.Draw(sheet)

    for vi, (label, yaw_deg, pitch_deg) in enumerate(views):
        yaw, pitch = math.radians(yaw_deg), math.radians(pitch_deg)
        cy, sy, cp, sp = math.cos(yaw), math.sin(yaw), math.cos(pitch), math.sin(pitch)
        ox, oy, scale = vi * cw + cw // 2, ch - 56, 7.2
        pix_buf = {}
        for tpts, crop, gcrop in quads:
            def proj(p):
                x, y, z = p
                xr = x * cy - z * sy
                zr = x * sy + z * cy
                yr = (y - 20) * cp + zr * sp
                z2 = -(y - 20) * sp + zr * cp
                return (ox + xr * scale, oy - (yr + 20) * scale, z2)

            p0, p1, p2, p3 = [proj(p) for p in tpts]
            ux, uy, uz = tpts[1][0] - tpts[0][0], tpts[1][1] - tpts[0][1], tpts[1][2] - tpts[0][2]
            vx, vy, vz = tpts[3][0] - tpts[0][0], tpts[3][1] - tpts[0][1], tpts[3][2] - tpts[0][2]
            nx, ny, nz = uy * vz - uz * vy, uz * vx - ux * vz, ux * vy - uy * vx
            nl = math.sqrt(nx * nx + ny * ny + nz * nz) or 1.0
            nx, ny, nz = nx / nl, ny / nl, nz / nl
            light = max(0.72, min(1.08, 0.88 + 0.20 * (ny * 0.7 - nz * 0.5 + nx * 0.2)))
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
                gpix_all[ix, iy] = (gc[0], gc[1], gc[2], 185)
        sdraw.text((vi * cw + 14, 12), label, fill=(255, 232, 168, 255))

    sheet = Image.alpha_composite(sheet, glow_layer.filter(ImageFilter.GaussianBlur(radius=4)))
    sheet = Image.alpha_composite(sheet, glow_layer)
    sheet.save(out_path)
    print(f"[PREVIEW] Saved {out_path}")


if __name__ == "__main__":
    make_model()
