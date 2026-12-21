"""Trial Sentinel v2 (圣裔守望者 · 精修高清版)

Museum-grade Greco-fantasy guardian NPC rebuild matching Illager King v2 & Nether Sovereign v2:
  - Bulletproof standard Bedrock box_uv (256x256 UV space) + crisp 2x HD 512x512 PNG & glowmask
  - Flowing layered golden-blonde hair, laurel circlet w/ emerald gem, expressive glowing teal eyes
  - Draped ivory chiton/tunic, gold diagonal sash, sculpted 'Girdle of Hippolyta' waist belt
  - Wide notched emerald-teal sanctuary cloak with silk pleats & gold emblem
  - Leaf-shaped glowing emerald-gold spear & true ROUND cutout Greek Hoplon shield!
  - Exact verified Blockbench/GeckoLib rotations & clean idle/walk/attack animations.
"""

from __future__ import annotations

import json
import math
import random
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

RES = Path(r"d:\antigravity\Work\mod_project\src\main\resources\assets\twelvetrials")
PREVIEW_PATH = Path(r"C:\Users\liu\.gemini\antigravity\brain\cee581e2-62ec-4c2e-a9b1-f3d4ffa2727a\scratch\trial_sentinel_v2_preview.png")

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

# Greco-Sanctuary Ivory + Antique Gold + Emerald-Teal + Crimson Leather + Porcelain Skin
IVORY_SP = rgb("#FAF4E6")
IVORY_HI = rgb("#EDE3CC")
IVORY_MD = rgb("#D6C8AA")
IVORY_SH = rgb("#B2A180")
IVORY_DK = rgb("#827256")

GOLD_SP = rgb("#FFF0AC")
GOLD_HI = rgb("#EBC562")
GOLD_MD = rgb("#BE9232")
GOLD_DK = rgb("#7A591A")

TEAL_SP = rgb("#98FFD8")
TEAL_HI = rgb("#3AD4A0")
TEAL_MD = rgb("#1D8E6B")
TEAL_SH = rgb("#126049")
TEAL_DK = rgb("#0B3B2D")

SKIN_SP = rgb("#FBE0C8")
SKIN_HI = rgb("#F0C8AA")
SKIN_MD = rgb("#DDA884")
SKIN_DK = rgb("#AE7858")

HAIR_SP = rgb("#FCE28E")
HAIR_HI = rgb("#E8BE5E")
HAIR_MD = rgb("#C6943A")
HAIR_DK = rgb("#8A6222")

CRIM_HI = rgb("#9E3038")
CRIM_MD = rgb("#742026")
CRIM_DK = rgb("#4A1216")

WOOD_HI = rgb("#8A5E3E")
WOOD_MD = rgb("#5E3E26")
WOOD_DK = rgb("#3A2416")

LEATH_MD = rgb("#6A4830")
LEATH_DK = rgb("#3E281A")

VOID = rgb("#181A1C")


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


def paint_plate(px, u, v, w, h, dk, sh, md, hi, seam_y=None):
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
            if seam_y and dy in seam_y:
                c = dk
            px[u + dx, v + dy] = noise(c, 2)


def paint_tunic(px, gpx, u, v, w, h, fn):
    """Crisp pleated ivory Greco chiton/tunic with diagonal gold sash & chest emblem!"""
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            pleat = 0.5 + 0.5 * math.sin(dx * 0.72)
            c = mix(IVORY_SH, IVORY_SP, pleat * 0.5 + 0.5 * (1.0 - ty * 0.6))
            # Subtle bottom gold hem border
            if dy >= h - 2:
                c = GOLD_HI if (dx // 2) % 2 == 0 else GOLD_MD
            elif dy == h - 3:
                c = GOLD_DK
            # Diagonal gold sash & sanctuary crest on front!
            if fn == "north":
                diag = abs((dx / max(1, w - 1)) - (1.0 - ty * 0.85))
                if diag < 0.14:
                    c = GOLD_HI if diag < 0.06 else GOLD_MD
                # Glowing emerald brooch near shoulder collar
                if 2 <= dy <= 5 and 2 <= dx <= 5:
                    if abs(dx - 3.5) + abs(dy - 3.5) <= 1.2:
                        c = TEAL_SP
                        gpx[u + dx, v + dy] = TEAL_HI
                    elif abs(dx - 3.5) + abs(dy - 3.5) <= 2.3:
                        c = GOLD_SP
            # Crimson inner lining hint at collar
            if dy == 0 and w >= 10 and (w * 0.3 < dx < w * 0.7):
                c = TEAL_MD
            px[u + dx, v + dy] = noise(c, 2)


def paint_belt_hippolyta(px, gpx, u, v, w, h, fn):
    """Iconic Girdle of Hippolyta: antique gold + crimson leather inlay + radiant emerald buckle!"""
    for dy in range(h):
        for dx in range(w):
            if dy == 0:
                c = GOLD_SP
            elif dy == h - 1:
                c = GOLD_DK
            elif dy in (h // 2 - 1, h // 2):
                c = CRIM_HI if (dx // 2) % 2 == 0 else CRIM_MD
            else:
                c = GOLD_HI if dx % 3 != 0 else GOLD_MD
            px[u + dx, v + dy] = noise(c, 1)
    if fn == "north" and w >= 10:
        cx, cy = w // 2, h // 2
        for dy in range(-2, 3):
            for dx in range(-2, 3):
                if 0 <= cy + dy < h and 0 <= cx + dx < w:
                    md = abs(dx) + abs(dy)
                    if md <= 1:
                        px[u + cx + dx, v + cy + dy] = TEAL_SP
                        gpx[u + cx + dx, v + cy + dy] = TEAL_HI
                    elif md == 2:
                        px[u + cx + dx, v + cy + dy] = GOLD_SP


def paint_skirt_cutout(px, gpx, u, v, w, h, fn):
    """Pleated ivory & gold battle-skirt flap with crisp Greek-key hem."""
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            pleat = 0.5 + 0.5 * math.sin(dx * 0.8)
            c = mix(IVORY_SH, IVORY_HI, pleat * 0.6 + 0.4 * (1.0 - ty))
            if dx == 0 or dx == w - 1:
                c = GOLD_MD
            elif ty > 0.78:
                c = GOLD_HI if (dx // 2 + dy // 2) % 2 == 0 else TEAL_SH
            px[u + dx, v + dy] = noise(c, 1)


def paint_tabard_cutout(px, gpx, u, v, w, h):
    cx = (w - 1) / 2.0
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = abs(dx - cx) / max(1.0, cx)
            if ty > 0.72 and tx > (1.0 - (ty - 0.72) / 0.28):
                px[u + dx, v + dy] = CLEAR
                continue
            if dx == 0 or dx == w - 1 or (ty > 0.64 and tx > (1.0 - (ty - 0.64) / 0.36) - 0.16):
                c = GOLD_HI if dx in (0, w - 1) else GOLD_MD
            else:
                c = mix(TEAL_HI, TEAL_DK, ty * 0.7)
            if abs(dx - cx) + abs(dy - h * 0.45) <= 1.8:
                c = GOLD_SP
                if abs(dx - cx) + abs(dy - h * 0.45) <= 0.9:
                    c = TEAL_SP
                    gpx[u + dx, v + dy] = TEAL_HI
            px[u + dx, v + dy] = noise(c, 1)


def paint_cloak_cutout(px, gpx, u, v, w, h):
    """Graceful emerald-teal sanctuary cloak with silk folds, gold border & notched swallowtail hem!"""
    cx = (w - 1) / 2.0
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = abs(dx - cx) / max(1.0, cx)
            # Clean regal swallowtail notch at bottom
            if ty > 0.80 and tx < (ty - 0.80) / 0.20 * 0.52:
                px[u + dx, v + dy] = CLEAR
                continue
            if ty > 0.92 and tx > 0.86:
                px[u + dx, v + dy] = CLEAR
                continue
            is_border = (dx <= 1 or dx >= w - 2 or (ty > 0.76 and tx < (ty - 0.76) / 0.24 * 0.64) or dy >= h - 2)
            if is_border:
                c = GOLD_HI if (dx in (1, w - 2) or dy == h - 2) else GOLD_MD
            else:
                fold = 0.5 + 0.5 * math.sin(dx * 0.52)
                c = mix(TEAL_DK, TEAL_HI, fold * 0.48 + 0.35 * (1.0 - ty))
            px[u + dx, v + dy] = noise(c, 2)
    # Centered golden sanctuary starburst/olive emblem!
    cy = int(h * 0.38)
    for dy in range(-5, 6):
        for dx in range(-5, 6):
            md = abs(dx) + abs(dy)
            if md in (3, 4) or (dx == 0 and abs(dy) <= 5) or (dy == 0 and abs(dx) <= 4):
                if 3 <= cx + dx < w - 3 and 3 <= cy + dy < h - 6:
                    px[u + int(cx) + dx, v + cy + dy] = GOLD_SP
                    if md <= 1:
                        px[u + int(cx) + dx, v + cy + dy] = TEAL_SP
                        gpx[u + int(cx) + dx, v + cy + dy] = TEAL_HI


def paint_face_hd(px, gpx, u, v, w, h):
    """Refined serene guardian maiden face: warm shaded skin, expressive emerald-teal eyes & soft smile."""
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = abs(dx - (w - 1) / 2.0) / max(1.0, w / 2.0)
            c = mix(SKIN_SP, SKIN_MD, ty * 0.32 + (tx ** 2) * 0.35)
            # Soft rosy cheek blush
            if int(h * 0.60) <= dy <= int(h * 0.72) and 0.55 <= tx <= 0.85:
                c = mix(c, rgb("#E89A90"), 0.32)
            px[u + dx, v + dy] = noise(c, 1)
    # Expressive 4x3 anime/MC-style eyes!
    ey = int(h * 0.44)
    eh = 3
    ew = 4
    for ex in (int(w * 0.14), w - int(w * 0.14) - ew):
        # Soft golden-brown lash line
        for x in range(ex, ex + ew):
            px[u + x, v + ey - 1] = HAIR_DK
        for dy in range(eh):
            for dx in range(ew):
                if dx in (1, 2):
                    c = TEAL_SP if (dx == 1 and dy == 0) else (TEAL_HI if dy == 1 else TEAL_DK)
                    px[u + ex + dx, v + ey + dy] = c
                    if dy <= 1:
                        gpx[u + ex + dx, v + ey + dy] = c
                else:
                    px[u + ex + dx, v + ey + dy] = (248, 250, 246, 255)
        # Tiny eye sparkle
        px[u + ex + 1, v + ey] = (255, 255, 255, 255)
    # Subtle serene mouth
    my = int(h * 0.80)
    cx = w // 2
    for dx in range(cx - 1, cx + 1):
        px[u + dx, v + my] = mix(SKIN_DK, CRIM_HI, 0.35)


def paint_hair_hd(px, u, v, w, h, taper=False):
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            if taper and ty > 0.78 and (dx // 2) % 2 == 1 and ty > 0.78 + 0.22 * ((dx % 3) / 2.0):
                px[u + dx, v + dy] = CLEAR
                continue
            wave = 0.5 + 0.5 * math.sin(dx * 0.65)
            sheen = 1.0 - abs(ty - 0.36) * 1.6
            t_col = max(0.0, min(1.0, wave * 0.55 + sheen * 0.45))
            c = mix(HAIR_DK, HAIR_SP, t_col)
            px[u + dx, v + dy] = noise(c, 1)


def paint_spear_head_cutout(px, gpx, u, v, w, h):
    """Graceful leaf-shaped double-edged golden & glowing emerald spearhead!"""
    cx = (w - 1) / 2.0
    for dy in range(h):
        ty = dy / max(1, h - 1)  # 0 sharp tip .. 1 collar base
        # Leaf profile: sharp tip, wide elegant belly at 62%, tapers smoothly into socket!
        if ty < 0.62:
            half = (w / 2.0) * math.sin((ty / 0.62) * (math.pi / 2.0))
        else:
            half = (w / 2.0) * (1.0 - 0.52 * ((ty - 0.62) / 0.38))
        for dx in range(w):
            dist = abs(dx - cx)
            if dist > half:
                px[u + dx, v + dy] = CLEAR
                continue
            if dist < 1.0:
                c = TEAL_SP
                gpx[u + dx, v + dy] = TEAL_SP
            elif dist > half - 1.3:
                c = GOLD_SP if ty > 0.55 else TEAL_SP
                gpx[u + dx, v + dy] = c
            else:
                c = mix(GOLD_SP, TEAL_HI, 0.55) if dx < cx else mix(GOLD_MD, TEAL_MD, 0.65)
                gpx[u + dx, v + dy] = TEAL_MD
            px[u + dx, v + dy] = noise(c, 1)


def paint_hoplon_shield_cutout(px, gpx, u, v, w, h):
    """True ROUND gilded Greek Hoplon shield with raised gold rim & glowing emerald starburst!"""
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
            if r > 0.80:
                # Burnished beveled outer gold rim with rivet dots
                c = GOLD_SP if (ny < -0.15 and r < 0.92) else (GOLD_DK if r > 0.93 else GOLD_MD)
            elif r > 0.72:
                c = TEAL_DK
            elif r < 0.24:
                # Glowing emerald boss jewel!
                c = TEAL_SP if r < 0.13 else TEAL_HI
                gpx[u + dx, v + dy] = c
            elif r < 0.34:
                c = GOLD_SP
            elif abs(math.sin(ang * 4.0)) < 0.16 and r < 0.68:
                # 8-point golden Greek sun/starburst rays!
                c = GOLD_HI if r < 0.55 else GOLD_MD
                if r < 0.48:
                    gpx[u + dx, v + dy] = GOLD_MD
            else:
                # Shaded emerald-teal lacquered wood field
                c = mix(TEAL_HI, TEAL_DK, r * 0.85 + max(0.0, ny) * 0.25)
            px[u + dx, v + dy] = noise(c, 1)


def make_model():
    img = Image.new("RGBA", (TEX_W, TEX_H), CLEAR)
    glow = Image.new("RGBA", (TEX_W, TEX_H), CLEAR)
    px, gpx = img.load(), glow.load()
    packer = ShelfPacker(UV_W, UV_H)
    bones: dict[str, dict] = {}
    pending: list[dict] = []

    def bone(name, pivot, parent=None, rotation=None):
        b = {"name": name, "pivot": pivot, "cubes": []}
        if parent:
            b["parent"] = parent
        if rotation:
            b["rotation"] = rotation
        bones[name] = b

    def cube(bname, origin, size, style, pivot=None, rotation=None):
        pending.append({
            "bname": bname,
            "origin": origin,
            "w": max(1, int(round(size[0]))),
            "h": max(1, int(round(size[1]))),
            "d": max(1, int(round(size[2]))),
            "style": style,
            "pivot": pivot,
            "rotation": rotation,
        })

    def flush():
        for it in sorted(pending, key=lambda c: c["d"] + c["h"], reverse=True):
            w, h, d, st = it["w"], it["h"], it["d"], it["style"]
            u, v = packer.alloc(2 * (w + d), d + h)
            for fn, (fx, fy, fw, fh) in box_faces(u, v, w, h, d).items():
                pu, pv, pw, ph = fx * UV_SCALE, fy * UV_SCALE, fw * UV_SCALE, fh * UV_SCALE
                if st in ("cloak", "tabard", "spear_head", "hoplon") and fn not in ("north", "south"):
                    continue
                if st == "ivory":
                    paint_plate(px, pu, pv, pw, ph, IVORY_DK, IVORY_SH, IVORY_MD, IVORY_HI)
                elif st == "tunic":
                    paint_tunic(px, gpx, pu, pv, pw, ph, fn)
                elif st == "belt":
                    paint_belt_hippolyta(px, gpx, pu, pv, pw, ph, fn)
                elif st == "skirt":
                    paint_skirt_cutout(px, gpx, pu, pv, pw, ph, fn)
                elif st == "tabard":
                    paint_tabard_cutout(px, gpx, pu, pv, pw, ph)
                elif st == "cloak":
                    paint_cloak_cutout(px, gpx, pu, pv, pw, ph)
                elif st == "gold":
                    paint_plate(px, pu, pv, pw, ph, GOLD_DK, GOLD_MD, GOLD_HI, GOLD_SP)
                elif st == "leather":
                    paint_plate(px, pu, pv, pw, ph, LEATH_DK, LEATH_MD, LEATH_MD, GOLD_DK)
                elif st == "crimson":
                    paint_plate(px, pu, pv, pw, ph, CRIM_DK, CRIM_MD, CRIM_HI, GOLD_HI)
                elif st == "wood":
                    for dy in range(ph):
                        for dx in range(pw):
                            px[pu + dx, pv + dy] = noise(WOOD_HI if (dx + dy) % 3 == 0 else (WOOD_MD if dy % 2 == 0 else WOOD_DK), 2)
                elif st == "skin":
                    paint_plate(px, pu, pv, pw, ph, SKIN_DK, SKIN_MD, SKIN_HI, SKIN_SP)
                elif st == "head":
                    if fn == "north":
                        paint_face_hd(px, gpx, pu, pv, pw, ph)
                    else:
                        paint_plate(px, pu, pv, pw, ph, SKIN_DK, SKIN_MD, SKIN_HI, SKIN_SP)
                elif st == "hair":
                    paint_hair_hd(px, pu, pv, pw, ph, taper=False)
                elif st == "hair_tail":
                    paint_hair_hd(px, pu, pv, pw, ph, taper=True)
                elif st == "emerald":
                    paint_plate(px, pu, pv, pw, ph, TEAL_DK, TEAL_MD, TEAL_HI, TEAL_SP)
                    for dy in range(ph):
                        for dx in range(pw):
                            gpx[pu + dx, pv + dy] = px[pu + dx, pv + dy]
                elif st == "spear_head":
                    paint_spear_head_cutout(px, gpx, pu, pv, pw, ph)
                elif st == "hoplon":
                    paint_hoplon_shield_cutout(px, gpx, pu, pv, pw, ph)
            c = {"origin": [round(float(x), 3) for x in it["origin"]], "size": [w, h, d], "uv": [u, v]}
            if it["pivot"] is not None:
                c["pivot"] = it["pivot"]
            if it["rotation"] is not None:
                c["rotation"] = it["rotation"]
            bones[it["bname"]]["cubes"].append(c)

    # =========================================================================
    #  TRIAL SENTINEL v2 (圣裔守望者 — Greco-Fantasy Ivory, Gold & Teal Guardian)
    # =========================================================================
    bone("root", [0, 0, 0])
    bone("body", [0, 12, 0], parent="root")

    # ---- Legs: Sculpted Greaves & Strapped Sandals ----
    bone("leg_right", [-2.1, 12, 0], parent="body")
    cube("leg_right", [-4.0, 4, -2.0], [4, 8, 4], "ivory")
    cube("leg_right", [-4.0, 0, -2.2], [4, 4, 4], "gold")
    cube("leg_right", [-4.2, 7.2, -2.5], [4, 2, 1], "gold")   # knee guard

    bone("leg_left", [2.1, 12, 0], parent="body")
    cube("leg_left", [0.0, 4, -2.0], [4, 8, 4], "ivory")
    cube("leg_left", [0.0, 0, -2.2], [4, 4, 4], "gold")
    cube("leg_left", [0.2, 7.2, -2.5], [4, 2, 1], "gold")

    # ---- Torso: Draped Ivory Chiton + Girdle of Hippolyta + Split Battle Skirt ----
    bone("torso", [0, 12, 0], parent="body")
    cube("torso", [-4.0, 12, -2.0], [8, 12, 4], "tunic")
    cube("torso", [-4.5, 11.6, -2.6], [9, 3, 5], "belt")      # Girdle of Hippolyta!
    # Draped pleated skirt flaps & emerald front tabard
    cube("torso", [-4.4, 6.2, -2.4], [9, 6, 5], "skirt")
    cube("torso", [-2.0, 4.2, -2.8], [4, 8, 1], "tabard")
    # Small ornate dangling gold belt trim
    cube("torso", [-3.8, 7.8, -2.9], [1, 4, 1], "gold")
    cube("torso", [2.8, 7.8, -2.9], [1, 4, 1], "gold")

    # ---- Flowing Emerald-Teal Sanctuary Cloak (notched swallowtail!) ----
    bone("cape", [0, 23.5, 2.2], parent="torso", rotation=[12, 0, 0])
    cube("cape", [-6.0, 2.5, 2.2], [12, 21, 1], "cloak")

    # ---- Head: Serene Face + Layered Golden Hair + Laurel Circlet w/ Emerald Gem ----
    bone("head", [0, 24.0, 0], parent="torso")
    cube("head", [-4.0, 24.0, -4.0], [8, 8, 8], "head")
    # Hair cap + front bangs + side cheek locks + flowing back tress
    cube("head", [-4.4, 30.2, -4.4], [9, 3, 9], "hair")
    cube("head", [-4.2, 28.6, -4.6], [4, 2, 1], "hair")
    cube("head", [1.0, 28.8, -4.6], [3, 2, 1], "hair")
    cube("head", [-4.6, 23.0, -4.1], [1, 7, 3], "hair_tail")
    cube("head", [3.6, 23.0, -4.1], [1, 7, 3], "hair_tail")
    cube("head", [-4.2, 18.0, 3.2], [8, 13, 2], "hair_tail")
    # Ornate Golden Laurel Circlet + Radiant Emerald Gem + Side Laurel Fins!
    cube("head", [-4.5, 30.4, -4.7], [9, 1, 9], "gold")
    cube("head", [-1.0, 30.0, -5.2], [2, 2, 1], "emerald")
    cube("head", [-5.2, 30.6, -1.5], [1, 3, 4], "gold", pivot=[-4.6, 31.0, 0], rotation=[-18, 0, 20])
    cube("head", [4.2, 30.6, -1.5], [1, 3, 4], "gold", pivot=[4.6, 31.0, 0], rotation=[-18, 0, -20])

    # ---- Right Arm (-X): Winged Gold Pauldron + Sanctuary Golden Spear! ----
    bone("arm_right", [-5.0, 22.5, 0], parent="torso", rotation=[-16, 0, 10])
    cube("arm_right", [-7.6, 21.0, -2.4], [4, 3, 5], "gold", pivot=[-5.6, 23.0, 0], rotation=[0, 0, 16])  # delicate curved pauldron!
    cube("arm_right", [-7.4, 15.0, -2.0], [4, 8, 4], "ivory")
    cube("arm_right", [-7.6, 12.6, -2.2], [4, 3, 4], "gold")   # bracer
    cube("arm_right", [-7.0, 10.6, -1.8], [3, 3, 3], "skin")   # hand

    bone("spear", [-5.6, 12.2, -1.2], parent="arm_right", rotation=[14, 0, 0])
    cube("spear", [-6.2, 0.0, -1.8], [1, 33, 1], "wood")
    cube("spear", [-6.4, 9.8, -2.0], [2, 6, 2], "crimson")     # leather grip
    cube("spear", [-6.6, -1.2, -2.2], [2, 2, 2], "gold")       # pommel cap (clears floor cleanly!)
    cube("spear", [-6.6, 32.0, -2.2], [2, 2, 2], "gold")       # wing collar
    cube("spear", [-8.0, 33.5, -1.6], [5, 10, 1], "spear_head")  # radiant leaf spearhead!

    # ---- Left Arm (+X): Winged Gold Pauldron + TRUE ROUND Greek Hoplon Shield! ----
    bone("arm_left", [5.0, 22.5, 0], parent="torso", rotation=[-24, 0, -12])
    cube("arm_left", [3.6, 21.0, -2.4], [4, 3, 5], "gold", pivot=[5.6, 23.0, 0], rotation=[0, 0, -16])
    cube("arm_left", [3.4, 15.0, -2.0], [4, 8, 4], "ivory")
    cube("arm_left", [3.6, 12.6, -2.2], [4, 3, 4], "gold")
    cube("arm_left", [4.0, 10.6, -1.8], [3, 3, 3], "skin")
    # Iconic round cutout Greek Hoplon shield facing cleanly forward-outward!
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
                "visible_bounds_width": 3.5,
                "visible_bounds_height": 3.8,
                "visible_bounds_offset": [0, 1.7, 0],
            },
            "bones": list(bones.values()),
        }],
    }

    def kf(v): return {"post": v, "lerp_mode": "catmullrom"}
    anims = {
        "format_version": "1.8.0",
        "animations": {
            "animation.trial_sentinel.idle": {
                "loop": True,
                "animation_length": 3.2,
                "bones": {
                    "body": {"position": {"0.0": kf([0, 0, 0]), "1.6": kf([0, 0.35, 0]), "3.2": kf([0, 0, 0])}},
                    "cape": {"rotation": {"0.0": kf([12, 0, 0]), "1.6": kf([19, 0, 0]), "3.2": kf([12, 0, 0])}},
                    "head": {"rotation": {"0.0": kf([0, -2, 0]), "1.6": kf([1.5, 2, 0]), "3.2": kf([0, -2, 0])}},
                },
            },
            "animation.trial_sentinel.walk": {
                "loop": True,
                "animation_length": 0.9,
                "bones": {
                    "leg_right": {"rotation": {"0.0": kf([-24, 0, 0]), "0.45": kf([24, 0, 0]), "0.9": kf([-24, 0, 0])}},
                    "leg_left": {"rotation": {"0.0": kf([24, 0, 0]), "0.45": kf([-24, 0, 0]), "0.9": kf([24, 0, 0])}},
                    "cape": {"rotation": {"0.0": kf([22, 0, 0]), "0.45": kf([28, 0, 0]), "0.9": kf([22, 0, 0])}},
                },
            },
            "animation.trial_sentinel.attack": {
                "loop": False,
                "animation_length": 0.65,
                "bones": {
                    "arm_right": {"rotation": {"0.0": kf([-16, 0, 10]), "0.18": kf([-55, 0, 8]), "0.34": kf([-92, 0, 4]), "0.65": kf([-16, 0, 10])}},
                    "spear": {"rotation": {"0.0": kf([14, 0, 0]), "0.18": kf([75, 0, 0]), "0.34": kf([88, 0, 0]), "0.65": kf([14, 0, 0])}},
                    "arm_left": {"rotation": {"0.0": kf([-24, 0, -12]), "0.22": kf([-46, 18, -16]), "0.65": kf([-24, 0, -12])}},
                },
            },
        },
    }

    (RES / "geo" / "trial_sentinel.geo.json").write_text(json.dumps(geo, indent=2), encoding="utf-8")
    (RES / "animations" / "trial_sentinel.animation.json").write_text(json.dumps(anims, indent=2), encoding="utf-8")
    img.save(RES / "textures" / "entity" / "trial_sentinel.png")
    glow.save(RES / "textures" / "entity" / "trial_sentinel_glowmask.png")
    print(f"[EXPORTED] trial_sentinel v2 box_uv={packer.y + packer.row_h}/{UV_H} png={TEX_W}x{TEX_H}")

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
    cw, ch = 360, 460
    sheet = Image.new("RGBA", (cw * 4, ch), (28, 32, 38, 255))
    glow_layer = Image.new("RGBA", (cw * 4, ch), (0, 0, 0, 0))
    gpix_all = glow_layer.load()
    spix = sheet.load()
    sdraw = ImageDraw.Draw(sheet)

    for vi, (label, yaw_deg, pitch_deg) in enumerate(views):
        yaw, pitch = math.radians(yaw_deg), math.radians(pitch_deg)
        cy, sy, cp, sp = math.cos(yaw), math.sin(yaw), math.cos(pitch), math.sin(pitch)
        ox, oy, scale = vi * cw + cw // 2, ch - 52, 7.6
        pix_buf = {}
        for tpts, crop, gcrop in quads:
            def proj(p):
                x, y, z = p
                xr = x * cy - z * sy
                zr = x * sy + z * cy
                yr = (y - 18) * cp + zr * sp
                z2 = -(y - 18) * sp + zr * cp
                return (ox + xr * scale, oy - (yr + 18) * scale, z2)

            p0, p1, p2, p3 = [proj(p) for p in tpts]
            ux, uy, uz = tpts[1][0] - tpts[0][0], tpts[1][1] - tpts[0][1], tpts[1][2] - tpts[0][2]
            vx, vy, vz = tpts[3][0] - tpts[0][0], tpts[3][1] - tpts[0][1], tpts[3][2] - tpts[0][2]
            nx, ny, nz = uy * vz - uz * vy, uz * vx - ux * vz, ux * vy - uy * vx
            nl = math.sqrt(nx * nx + ny * ny + nz * nz) or 1.0
            nx, ny, nz = nx / nl, ny / nl, nz / nl
            light = max(0.65, min(1.06, 0.82 + 0.22 * (ny * 0.7 - nz * 0.5 + nx * 0.2)))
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
