"""Thunder-Scale Guardian v4 (雷鳞守卫者 — 海晶灯白玉 · 暴风灰青古神海龙 · 哑光克制高定版)

Plan B Scale: ~11 blocks long (~176 geo px), majestic agile serpentine Leviathan silhouette!
Standard Bedrock box_uv (256x256 UV space) + crisp 2x HD 512x512 PNG & glowmask.
TRUE Bedrock box_uv mapping verified against Blockbench:
  - west  (-X, entity right): (u,           v + d, d, h) -> dx=0 is +Z (back),  dx=d-1 is -Z (front)
  - north (-Z, entity front): (u + d,       v + d, w, h) -> dx=0 is -X (right), dx=w-1 is +X (left)
  - east  (+X, entity left):  (u + d + w,   v + d, d, h) -> dx=0 is -Z (front), dx=d-1 is +Z (back)
  - south (+Z, entity back):  (u + 2*d + w, v + d, w, h) -> dx=0 is +X (left),  dx=w-1 is -X (right)
  - up    (+Y, top):          (u + d,       v,     w, d)
  - down  (-Y, bottom):       (u + d + w,   v,     w, d)

High-End Mythic Art Direction (Elder Guardian ascended into an Ancient Greek Sea-Dragon):
  - Matte Storm-Slate & Abyssal Ink-Teal overlapping armored carapace scales (calm, heavy, solemn)
  - Luminous Sea-Lantern Alabaster Jade-White bone plates, ventral belly scutes & carved dorsal ridge
  - Weathered Antique Temple Bronze accents (swept antler-horn tips, angular brow crest, fin clasps)
  - Ultra-restrained ethereal Sea-Lantern Pale-Ice luminescence ONLY on piercing slit eyes, subtle recessed
    lantern vents, and whisper-fine fin tips (ZERO garish neon MMO cyan!)
"""

from __future__ import annotations

import json
import math
import random
from pathlib import Path

from PIL import Image, ImageDraw, ImageEnhance, ImageFilter

RES = Path(r"d:\antigravity\Work\mod_project\src\main\resources\assets\twelvetrials")
PREVIEW_PATH = Path(r"C:\Users\liu\.gemini\antigravity\brain\cee581e2-62ec-4c2e-a9b1-f3d4ffa2727a\scratch\thunder_scale_guardian_preview.png")
COMFY_OUT = Path(r"E:\Comfy-Desktop\ComfyUI-Shared\output")


def _load_comfy_materials():
    """Load & prepare ComfyUI hand-painted seamless material masters (scales, alabaster, hammered bronze)."""
    # 1. Hand-painted overlapping sea-dragon scales (ComfyUI_00007_.png)
    raw_sc = Image.open(COMFY_OUT / "ComfyUI_00007_.png").convert("RGBA")
    # Grade slightly deeper & cooler toward matte storm-slate-teal so pale alabaster contrasts regally!
    raw_sc = ImageEnhance.Color(raw_sc).enhance(0.72)
    raw_sc = ImageEnhance.Brightness(raw_sc).enhance(0.76)
    raw_sc = ImageEnhance.Contrast(raw_sc).enhance(1.18)
    # Two clean crisp texel-density tiles: horizontal (pointed scale tips stream BACKWARD head->tail!) & vertical
    scales_horiz = raw_sc.rotate(-90, expand=False).resize((64, 64), Image.Resampling.LANCZOS)
    scales_vert = raw_sc.rotate(180, expand=False).resize((64, 64), Image.Resampling.LANCZOS)

    # 2. Hand-painted Sea-Lantern alabaster jade-white marble (ComfyUI_00004_.png)
    raw_al = Image.open(COMFY_OUT / "ComfyUI_00004_.png").convert("RGBA")
    raw_al = ImageEnhance.Brightness(raw_al).enhance(1.12)
    raw_al = ImageEnhance.Contrast(raw_al).enhance(1.06)
    alab_tile = raw_al.resize((96, 96), Image.Resampling.LANCZOS)

    # 3. Hand-painted hammered antique bronze plate (clean center crop of ComfyUI_00008_.png)
    raw_br = Image.open(COMFY_OUT / "ComfyUI_00008_.png").convert("RGBA")
    br_crop = raw_br.crop((102, 130, 290, 318))
    br_crop = ImageEnhance.Brightness(br_crop).enhance(1.06)
    br_crop = ImageEnhance.Contrast(br_crop).enhance(1.12)
    bronze_tile = br_crop.resize((64, 64), Image.Resampling.LANCZOS)

    return {
        "scales_h": (scales_horiz.load(), scales_horiz.size),
        "scales_v": (scales_vert.load(), scales_vert.size),
        "alab": (alab_tile.load(), alab_tile.size),
        "bronze": (bronze_tile.load(), bronze_tile.size),
    }


COMFY_MATS = _load_comfy_materials()

UV_W, UV_H = 256, 256
TEX_W, TEX_H = 512, 512
UV_SCALE = 2
rng = random.Random(20261224)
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


def jitter(c, amt: int = 2):
    if c[3] == 0:
        return c
    d = rng.randint(-amt, amt)
    return (max(0, min(255, c[0] + d)), max(0, min(255, c[1] + d)), max(0, min(255, c[2] + d)), c[3])


def box_faces(u: int, v: int, w: int, h: int, d: int):
    """TRUE Minecraft Bedrock box_uv layout (verified against Blockbench!)."""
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
#  HIGH-END MATTE MYTHIC PALETTE: SEA-LANTERN ALABASTER + STORM-SLATE + BRONZE
# =============================================================================
# 1. Matte Storm-Slate & Abyssal Ink-Teal (solemn, weighty dragon armor scales)
SLATE_SP = rgb("#6C8490")   # cool weathered stone-slate highlight
SLATE_HI = rgb("#4B6270")   # muted storm-slate dragon scale
SLATE_MD = rgb("#344754")   # deep sea-storm ink-blue-grey
SLATE_SH = rgb("#23313C")   # shadowed slate armor seam
SLATE_DK = rgb("#151F28")   # deep abyssal crevice

# 2. Sea-Lantern Alabaster Jade-White (refined Elder Guardian marble/jade-white)
ALAB_SP = rgb("#F0F7F5")    # pure luminous alabaster jade highlight
ALAB_HI = rgb("#D6E6E1")    # calm sea-lantern marble white
ALAB_MD = rgb("#AEC7C2")    # soft celadon-mist stone shade
ALAB_SH = rgb("#7D9C98")    # sea-lantern carved seam teal-grey
ALAB_DK = rgb("#4E6B6B")    # deep marble recess

# 3. Weathered Antique Temple Bronze (muted, ancient Greek patina — NOT garish yellow!)
BRONZE_SP = rgb("#DFCCA2")  # soft burnished pale-bronze highlight
BRONZE_HI = rgb("#B69A68")  # matte antique temple bronze
BRONZE_MD = rgb("#886F46")  # aged olive-bronze midtone
BRONZE_DK = rgb("#544329")  # dark oxidized bronze crevice

# 4. Restrained Ethereal Sea-Lantern Ice Luminescence (calm, noble, NEVER cheap RGB neon!)
MIST_CORE = rgb("#FAFFFF")  # soft ethereal white lightning core
MIST_HI = rgb("#CBEFEB")    # pale sea-lantern misty ice-jade
MIST_MD = rgb("#89C6C4")    # tranquil translucent sea-mist teal
MIST_DK = rgb("#4B7E84")    # muted deep sea-glass base

SOCKET_DK = rgb("#0C141D")  # deep charcoal-ink eye socket
MOUTH_DK = rgb("#24141D")   # solemn dark burgundy-slate maw
MOUTH_MD = rgb("#4A2433")   # muted inner palate
FANG_SP = rgb("#F5F2EA")    # natural aged ivory fang
FANG_DK = rgb("#B8B09E")    # ivory root


def _sample_tile(mat_key: str, x: int, y: int, ox: int = 0, oy: int = 0):
    tpx, (tw, th) = COMFY_MATS[mat_key]
    return tpx[(x + ox) % tw, (y + oy) % th]


def paint_storm_scales(
    px, gpx, u, v, w, h,
    belly_blend=False,
    lantern_vent=False,
    mirror_x=False,
    seed=0,
):
    """ComfyUI hand-painted overlapping storm-slate dragon scales blending smoothly into Sea-Lantern alabaster belly!"""
    ox, oy = (seed * 19) % 96, (seed * 29) % 96
    mat_key = "scales_h" if w >= h else "scales_v"
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            px_x = (w - 1 - dx) if mirror_x else dx
            sc_c = _sample_tile(mat_key, dx, dy, ox, oy)
            # Subtle cool storm-slate grade + top-to-bottom natural cylindrical shading
            shade = 1.06 - 0.24 * ty
            base = (
                max(0, min(255, int(sc_c[0] * shade * 0.90))),
                max(0, min(255, int(sc_c[1] * shade * 0.98))),
                max(0, min(255, int(sc_c[2] * shade * 1.05))),
                255,
            )

            if belly_blend and ty > 0.56:
                bt = (ty - 0.56) / 0.44
                al_c = _sample_tile("alab", dx, dy, ox, oy)
                if bt < 0.14:
                    c = mix(SLATE_DK, ALAB_SH, bt / 0.14)
                else:
                    c = mix(al_c, ALAB_SP, 0.18)
                    if dy % 4 == 3:
                        c = mix(c, ALAB_SH, 0.52)
                    elif dy % 4 == 0:
                        c = mix(c, ALAB_SP, 0.28)
            else:
                c = base
                if dy == 0:
                    c = mix(c, SLATE_SP, 0.25)
                elif dy == h - 1:
                    c = mix(c, SLATE_DK, 0.45)

            # Subtle carved recessed Sea-Lantern slit vent (classy & restrained!)
            if lantern_vent and w >= 12 and h >= 10:
                vy = int(h * 0.46)
                x0, x1 = int(w * 0.22), int(w * 0.78)
                if x0 <= dx <= x1 and abs(dy - vy) <= 1:
                    if dy == vy and (x0 + 2 <= dx <= x1 - 2):
                        c = MIST_HI if (dx % 3 != 0) else MIST_CORE
                        gpx[u + px_x, v + dy] = (175, 232, 228, 165)
                    else:
                        c = SLATE_DK

            px[u + px_x, v + dy] = c


def paint_alabaster_plate(px, gpx, u, v, w, h, scutes=False, lantern_seam=False, seed=0):
    """ComfyUI hand-painted Sea-Lantern Alabaster marble/jade-white armor & ventral scutes!"""
    ox, oy = (seed * 23) % 112, (seed * 31) % 112
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            al_c = _sample_tile("alab", dx, dy, ox, oy)
            if scutes:
                # Overlapping carved ivory-alabaster belly plates with subtle ComfyUI marble grain!
                band = (dy // 4) % 2
                c = mix(al_c, ALAB_SP, 0.35 if band == 0 else 0.12)
                if dy % 4 == 3:
                    c = mix(c, ALAB_SH, 0.60)
                elif dx == 0 or dx == w - 1:
                    c = mix(c, ALAB_MD, 0.45)
            else:
                # Authentic ComfyUI chiseled alabaster-jade marble plate + crisp bevel!
                c = mix(al_c, ALAB_SP, 0.22 * (1.0 - ty))
                if dy == h - 1 or dx == w - 1:
                    c = mix(c, ALAB_DK, 0.65)
                elif dy == 0 or dx == 0:
                    c = mix(c, ALAB_SP, 0.55) if dy == 0 else mix(c, ALAB_MD, 0.35)
                elif lantern_seam and w >= 8 and h >= 8:
                    if dy in (2, h - 3) or dx in (2, w - 3):
                        c = ALAB_SH
                    elif 3 <= dy <= h - 4 and 3 <= dx <= w - 4:
                        c = mix(c, MIST_HI, 0.25)
                        if 4 <= dy <= h - 5 and 4 <= dx <= w - 5:
                            gpx[u + dx, v + dy] = (190, 238, 234, 85)
            px[u + dx, v + dy] = c


def paint_bronze_plate(px, u, v, w, h):
    """ComfyUI hand-painted hammered antique temple bronze metal surface with crisp edge bevels!"""
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = dx / max(1, w - 1)
            bc = _sample_tile("bronze", dx, dy, 7, 11)
            if dy == h - 1 or dx == w - 1:
                c = mix(bc, BRONZE_DK, 0.62)
            elif dy == 0 or dx == 0:
                c = mix(bc, BRONZE_SP, 0.52 if (dy == 0 and tx < 0.75) else 0.28)
            else:
                sheen = 1.06 - 0.16 * ty
                c = (
                    max(0, min(255, int(bc[0] * sheen))),
                    max(0, min(255, int(bc[1] * sheen))),
                    max(0, min(255, int(bc[2] * sheen))),
                    255,
                )
            px[u + dx, v + dy] = c


def paint_piercing_eye(px, gpx, u, v, w, h, mirror_x=False):
    """Cold, piercing, narrow slanted alabaster-ice dragon eye inside deep dark socket!"""
    for dy in range(h):
        ny = dy / max(1, h - 1)
        for dx in range(w):
            px_x = (w - 1 - dx) if mirror_x else dx
            nx = dx / max(1, w - 1)  # logical 0 = nose/front, 1 = rear temple
            # Razor-sharp fierce predator slit (narrower & far more intimidating than boxy eyes!)
            top_e = 0.24 + 0.26 * (1.0 - nx)
            bot_e = 0.88 - 0.20 * nx
            if ny < top_e or ny > bot_e or dx == 0 or dx == w - 1:
                c = SOCKET_DK
            else:
                d_core = math.hypot((nx - 0.46) * 1.25, (ny - 0.54) * 2.2)
                if d_core < 0.45:
                    c = MIST_CORE
                elif d_core < 0.78:
                    c = MIST_HI
                else:
                    c = MIST_MD
                gpx[u + px_x, v + dy] = c
            px[u + px_x, v + dy] = c


def paint_snout_front(px, gpx, u, v, w, h):
    """Sculpted alabaster-and-slate snout tip with crisp dark nostrils."""
    paint_alabaster_plate(px, gpx, u, v, w, h, scutes=False, lantern_seam=False, seed=21)
    # Dark slate upper rim
    for dy in range(max(2, h // 4)):
        for dx in range(w):
            px[u + dx, v + dy] = jitter(SLATE_HI if dy == 0 else SLATE_MD, 1)
    # Paired flared nostrils
    for nx_frac in (0.22, 0.68):
        nx0 = int(w * nx_frac)
        ny0 = int(h * 0.38)
        for dy in range(max(2, h // 4)):
            for dx in range(max(2, w // 7)):
                if 0 <= nx0 + dx < w and 0 <= ny0 + dy < h:
                    px[u + nx0 + dx, v + ny0 + dy] = SOCKET_DK


def paint_dragon_mouth_interior(px, gpx, u, v, w, h, is_lower=True):
    """Solemn dark burgundy-slate dragon mouth with subtle pale sea-lantern throat ember."""
    for dy in range(h):
        ny = dy / max(1, h - 1)
        for dx in range(w):
            nx = (dx / max(1, w - 1)) * 2.0 - 1.0
            ax = abs(nx)
            if ax > 0.86 or dy == 0:
                c = MOUTH_DK
            elif is_lower and ax < 0.26 and ny > 0.42:
                # Understated pale sea-lantern lightning core deep in the throat!
                core_t = max(0.0, 1.0 - (ax / 0.26)) * min(1.0, (ny - 0.42) / 0.48)
                c = MIST_CORE if core_t > 0.65 else (MIST_HI if core_t > 0.30 else MIST_MD)
                gpx[u + dx, v + dy] = (c[0], c[1], c[2], 185)
            else:
                c = mix(MOUTH_MD, MOUTH_DK, ax * 0.55 + (1.0 - ny) * 0.30)
            px[u + dx, v + dy] = jitter(c, 1)


def paint_dorsal_sail_cutout(px, gpx, u, v, w, h, mirror_x=False, spires=3):
    """Graceful swept-back sea-dragon dorsal fin: alabaster bone rays + translucent muted sea-mist membrane!"""
    step = 2
    for dy in range(h):
        ny = (dy // step * step) / max(1, h - 1)
        for dx in range(w):
            px_x = (w - 1 - dx) if mirror_x else dx
            nx = (dx // step * step) / max(1, w - 1)  # 0 front (-Z) .. 1 back (+Z)
            crest = 0.84
            centers = [0.24, 0.56, 0.86] if spires == 3 else [0.32, 0.74]
            peaks = [0.06, 0.00, 0.18] if spires == 3 else [0.04, 0.22]
            for cx, pk in zip(centers, peaks):
                # Swept cleanly BACKWARD (+Z): graceful curved leading slope, sharper trailing sweep!
                d_edge = (cx - nx) * 1.9 if nx < cx else (nx - cx) * 3.1
                crest = min(crest, pk + d_edge)
            if ny < crest:
                px[u + px_x, v + dy] = CLEAR
                continue
            dist_top = ny - crest
            # Sculpted alabaster-bone fin spine inside each fin blade
            is_ray = any(abs(nx - cx + (ny - pk) * 0.16) < 0.055 for cx, pk in zip(centers, peaks))
            if is_ray:
                c = ALAB_SP if dist_top < 0.28 else (ALAB_HI if ny < 0.72 else BRONZE_HI)
            elif dist_top < 0.10:
                # Whisper-fine ethereal sea-lantern pale ice edge (classy & subtle!)
                c = MIST_CORE
                gpx[u + px_x, v + dy] = (210, 248, 246, 175)
            elif dist_top < 0.32:
                c = MIST_HI
                gpx[u + px_x, v + dy] = (175, 232, 230, 95)
            elif ny < 0.76:
                c = mix(MIST_MD, ALAB_SH, (ny - 0.32) / 0.44)
            else:
                c = mix(SLATE_HI, MIST_DK, 0.45)
            px[u + px_x, v + dy] = jitter(c, 1)


def paint_pectoral_fin_cutout(px, gpx, u, v, w, h, flip_x=False):
    """Long swept saber-like sea-dragon pectoral fin: alabaster & bronze leading edge + muted sea-mist webbing!"""
    step = 2
    for dy in range(h):
        ny = (dy // step * step) / max(1, h - 1)  # 0 leading edge (-Z) .. 1 trailing edge (+Z)
        for dx in range(w):
            px_x = (w - 1 - dx) if flip_x else dx
            nx = (dx // step * step) / max(1, w - 1)  # 0 body attach .. 1 outer swept saber tip
            lead_cut = 0.03 + 0.42 * (nx ** 1.15)
            scallop = 0.05 * math.sin(nx * math.pi * 4.5)
            trail_cut = 0.96 - 0.32 * (nx ** 1.3) + scallop
            if ny < lead_cut or ny > trail_cut:
                px[u + px_x, v + dy] = CLEAR
                continue
            rel = (ny - lead_cut) / max(0.08, trail_cut - lead_cut)
            if ny < lead_cut + 0.14:
                # Alabaster-ivory leading fin bone with antique bronze root!
                c = BRONZE_HI if nx < 0.28 else (ALAB_SP if ny < lead_cut + 0.07 else ALAB_HI)
            elif ny > trail_cut - 0.10:
                c = MIST_CORE
                gpx[u + px_x, v + dy] = (205, 245, 242, 145)
            elif abs(rel * 4.0 - round(rel * 4.0)) < 0.13:
                c = ALAB_MD
            else:
                c = mix(MIST_HI, MIST_DK, 0.65 * (1.0 - nx) + 0.25 * (1.0 - rel))
                if nx > 0.55:
                    gpx[u + px_x, v + dy] = (170, 228, 226, 75)
            px[u + px_x, v + dy] = jitter(c, 1)


def paint_tail_fin_cutout(px, gpx, u, v, w, h, mirror_x=False):
    """Massive graceful crescent-scythe sea-dragon tail fin: alabaster bone leading arcs + translucent sea-mist veil!"""
    step = 2
    for dy in range(h):
        ny = ((dy // step * step) / max(1, h - 1)) * 2.0 - 1.0  # -1 top .. +1 bottom
        ay = abs(ny)
        for dx in range(w):
            px_x = (w - 1 - dx) if mirror_x else dx
            nx = (dx // step * step) / max(1, w - 1)  # 0 base (-Z) .. 1 swept-back crescent tips (+Z)
            # Sweeping scythe crescent curve (wider, sleeker, more dramatic!)
            outer_h = 0.14 + 0.86 * (nx ** 0.68)
            fork_h = max(0.0, (nx - 0.30) * 1.15)
            tip_cut = 1.0 - 0.04 * abs(math.sin(ay * 10.0))
            if ay > outer_h or ay < fork_h or nx > tip_cut:
                px[u + px_x, v + dy] = CLEAR
                continue
            dist_outer = outer_h - ay
            dist_fork = ay - fork_h
            if dist_outer < 0.11:
                if nx < 0.20:
                    c = BRONZE_HI
                elif nx < 0.82:
                    c = ALAB_SP if dist_outer < 0.05 else ALAB_HI
                else:
                    c = MIST_CORE
                    gpx[u + px_x, v + dy] = (210, 248, 245, 165)
            elif nx < 0.15:
                c = SLATE_HI
            elif dist_fork < 0.09 or nx > 0.86:
                c = MIST_CORE
                gpx[u + px_x, v + dy] = (205, 246, 244, 155)
            elif abs(math.sin((ay - nx * 0.28) * 14.0)) < 0.16:
                c = ALAB_MD
            else:
                c = mix(MIST_HI, MIST_DK, 0.62 * (1.0 - nx))
                if nx > 0.50:
                    gpx[u + px_x, v + dy] = (170, 228, 226, 75)
            px[u + px_x, v + dy] = jitter(c, 1)


def paint_gill_web_cutout(px, gpx, u, v, w, h, mirror_x=False):
    """Delicate translucent sea-mist membrane tucked cleanly behind 3D cheek bone spines!"""
    step = 2
    for dy in range(h):
        ny = (dy // step * step) / max(1, h - 1)
        for dx in range(w):
            px_x = (w - 1 - dx) if mirror_x else dx
            nx = (dx // step * step) / max(1, w - 1)
            scallop = 0.20 * abs(math.sin(ny * math.pi * 2.5))
            if nx > (0.94 - scallop):
                px[u + px_x, v + dy] = CLEAR
                continue
            if nx > (0.82 - scallop):
                c = MIST_CORE
                gpx[u + px_x, v + dy] = (200, 244, 242, 130)
            else:
                c = mix(MIST_DK, MIST_HI, nx)
            px[u + px_x, v + dy] = jitter(c, 1)


def paint_fang_3d(px, u, v, w, h):
    for dy in range(h):
        ny = dy / max(1, h - 1)
        for dx in range(w):
            px[u + dx, v + dy] = mix(FANG_DK, FANG_SP, ny)


def paint_mist_filament(px, gpx, u, v, w, h):
    """Refined pale sea-lantern mist-white dragon whisker filament (delicate, NOT harsh neon)."""
    for dy in range(h):
        for dx in range(w):
            edge = (dx == 0 or dx == w - 1 or dy == 0 or dy == h - 1)
            c = MIST_MD if edge else MIST_CORE
            px[u + dx, v + dy] = c
            gpx[u + dx, v + dy] = (205, 246, 244, 150)


def build_thunder_scale_guardian():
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
        SHAREABLE = {"fang_3d", "whisker_3d", "bronze", "alabaster", "gill_web"}
        for it in sorted(pending, key=lambda c: c["d"] + c["h"], reverse=True):
            w, h, d, st, ex = it["w"], it["h"], it["d"], it["style"], it["extra"]
            cache_key = (w, h, d, st, tuple(sorted(ex.items()))) if st in SHAREABLE else None
            if cache_key is not None and cache_key in uv_cache:
                u, v = uv_cache[cache_key]
                c = {"origin": it["origin"], "size": [w, h, d], "uv": [u, v]}
                if it["pivot"] is not None:
                    c["pivot"] = it["pivot"]
                if it["rotation"] is not None:
                    c["rotation"] = it["rotation"]
                bones[it["bname"]]["cubes"].append(c)
                continue
            u, v = packer.alloc(2 * (w + d), d + h)
            if cache_key is not None:
                uv_cache[cache_key] = (u, v)
            for fn, (fx, fy, fw, fh) in box_faces(u, v, w, h, d).items():
                pu, pv, pw, ph = fx * UV_SCALE, fy * UV_SCALE, fw * UV_SCALE, fh * UV_SCALE
                if st in ("dorsal_fin", "dorsal_fin2", "tail_fin", "gill_web") and fn not in ("east", "west"):
                    continue
                if st == "pectoral_fin" and fn not in ("up", "down"):
                    continue

                side_mirror = (fn == "west")

                if st == "body_core":
                    if fn == "down":
                        paint_alabaster_plate(px, gpx, pu, pv, pw, ph, scutes=True, seed=ex.get("seed", 1))
                    elif fn in ("east", "west"):
                        paint_storm_scales(
                            px, gpx, pu, pv, pw, ph,
                            belly_blend=True, lantern_vent=ex.get("vent", True), mirror_x=side_mirror, seed=ex.get("seed", 1),
                        )
                    else:
                        paint_storm_scales(px, gpx, pu, pv, pw, ph, seed=ex.get("seed", 1))
                elif st == "carapace":
                    # Sculpted Sea-Lantern Alabaster dorsal armor plate inlaid over storm-slate!
                    if fn == "up":
                        paint_alabaster_plate(px, gpx, pu, pv, pw, ph, lantern_seam=True, seed=ex.get("seed", 3))
                    else:
                        paint_storm_scales(px, gpx, pu, pv, pw, ph, mirror_x=side_mirror, seed=ex.get("seed", 3))
                elif st == "alabaster":
                    paint_alabaster_plate(px, gpx, pu, pv, pw, ph, lantern_seam=ex.get("seam", False), seed=ex.get("seed", 5))
                elif st == "slate":
                    paint_storm_scales(px, gpx, pu, pv, pw, ph, mirror_x=side_mirror, seed=ex.get("seed", 6))
                elif st == "snout":
                    if fn == "down":
                        paint_dragon_mouth_interior(px, gpx, pu, pv, pw, ph, is_lower=False)
                    elif fn == "north":
                        paint_snout_front(px, gpx, pu, pv, pw, ph)
                    elif fn == "up":
                        paint_alabaster_plate(px, gpx, pu, pv, pw, ph, seed=12)
                    else:
                        paint_storm_scales(px, gpx, pu, pv, pw, ph, belly_blend=False, mirror_x=side_mirror, seed=12)
                elif st == "jaw":
                    if fn == "up":
                        paint_dragon_mouth_interior(px, gpx, pu, pv, pw, ph, is_lower=True)
                    elif fn == "down":
                        paint_alabaster_plate(px, gpx, pu, pv, pw, ph, scutes=True, seed=11)
                    else:
                        paint_alabaster_plate(px, gpx, pu, pv, pw, ph, seed=11)
                elif st == "eye_r":
                    if fn in ("west", "north"):
                        paint_piercing_eye(px, gpx, pu, pv, pw, ph, mirror_x=True)
                    else:
                        paint_storm_scales(px, gpx, pu, pv, pw, ph, seed=30)
                elif st == "eye_l":
                    if fn in ("east", "north"):
                        paint_piercing_eye(px, gpx, pu, pv, pw, ph, mirror_x=False)
                    else:
                        paint_storm_scales(px, gpx, pu, pv, pw, ph, seed=31)
                elif st == "bronze":
                    paint_bronze_plate(px, pu, pv, pw, ph)
                elif st == "dorsal_fin":
                    paint_dorsal_sail_cutout(px, gpx, pu, pv, pw, ph, mirror_x=side_mirror, spires=3)
                elif st == "dorsal_fin2":
                    paint_dorsal_sail_cutout(px, gpx, pu, pv, pw, ph, mirror_x=side_mirror, spires=2)
                elif st == "tail_fin":
                    paint_tail_fin_cutout(px, gpx, pu, pv, pw, ph, mirror_x=side_mirror)
                elif st == "gill_web":
                    paint_gill_web_cutout(px, gpx, pu, pv, pw, ph, mirror_x=side_mirror)
                elif st == "pectoral_fin":
                    paint_pectoral_fin_cutout(px, gpx, pu, pv, pw, ph, flip_x=ex.get("flip_x", False))
                elif st == "whisker_3d":
                    paint_mist_filament(px, gpx, pu, pv, pw, ph)
                elif st == "fang_3d":
                    paint_fang_3d(px, pu, pv, pw, ph)

            c = {"origin": it["origin"], "size": [w, h, d], "uv": [u, v]}
            if it["pivot"] is not None:
                c["pivot"] = it["pivot"]
            if it["rotation"] is not None:
                c["rotation"] = it["rotation"]
            bones[it["bname"]]["cubes"].append(c)

    # =========================================================================
    #  THUNDER-SCALE GUARDIAN v4 — ANCIENT ALABASTER & STORM-SLATE SEA-DRAGON
    #  Majestic 2-segment arched S-neck + sculpted dorsal carapace + swept antler horns
    #  + 3D cheek bone spines + long curved saber fins + 3D-framed crescent tail (~11 blocks)
    # =========================================================================
    bone("root", [0, 0, 0])
    bone("body", [0, 26, 0], parent="root")

    # ---- Segment 1 (Muscular Armored Chest with Sculpted Alabaster Carapace & Shoulder Mantle) ----
    bone("seg1", [0, 26, 0], parent="body", rotation=[-8, 0, 0])
    cube("seg1", [-6.5, 19.5, -9], [13, 12, 18], "body_core", extra={"seed": 1, "vent": True})
    # Sculpted overhanging Sea-Lantern Alabaster dorsal armor carapace (breaks plain box silhouette!)
    cube("seg1", [-7.5, 29.0, -8], [15, 3, 16], "carapace", extra={"seed": 11})
    # Tall swept alabaster-and-mist dorsal fin sail + 3D leading bone spine!
    cube("seg1", [-0.5, 31.5, -8], [1, 18, 17], "dorsal_fin")
    cube("seg1", [-1.0, 31.0, -6], [2, 13, 2], "alabaster", pivot=[0, 31.5, -5], rotation=[-36, 0, 0])

    # ---- Long Sweeping Hydrodynamic Saber Pectoral Fins ----
    bone("fin_right", [-6.5, 23.0, -3], parent="seg1", rotation=[8, 42, 24])
    cube("fin_right", [-16, 21.0, -6.5], [10, 4, 7], "carapace", extra={"seed": 20})
    cube("fin_right", [-17.5, 20.5, -7.0], [2, 5, 8], "bronze")  # weathered bronze fin clasp
    cube("fin_right", [-44, 22.8, -6.0], [28, 1, 15], "pectoral_fin", extra={"flip_x": True})

    bone("fin_left", [6.5, 23.0, -3], parent="seg1", rotation=[8, -42, -24])
    cube("fin_left", [6, 21.0, -6.5], [10, 4, 7], "carapace", extra={"seed": 21})
    cube("fin_left", [15.5, 20.5, -7.0], [2, 5, 8], "bronze")
    cube("fin_left", [16, 22.8, -6.0], [28, 1, 15], "pectoral_fin", extra={"flip_x": False})

    # ---- 2-Segment Graceful Arched Ancient Sea-Dragon Neck (Regal Elevated S-Curve!) ----
    # Lower neck rises proudly up from chest (-22 deg!)
    bone("neck_lower", [0, 26.5, -9], parent="seg1", rotation=[-22, -5, 0])
    cube("neck_lower", [-5.0, 21.5, -21], [10, 10, 13], "body_core", extra={"seed": 8, "vent": False})
    cube("neck_lower", [-5.5, 29.8, -20], [11, 2, 11], "carapace", extra={"seed": 18})
    cube("neck_lower", [-0.5, 31.0, -20], [1, 14, 12], "dorsal_fin2")

    # Upper neck curves smoothly forward-and-up (-10 deg -> dramatic swan-like dragon arch!)
    bone("neck_upper", [0, 27.0, -20], parent="neck_lower", rotation=[-10, -4, 0])
    cube("neck_upper", [-4.5, 22.5, -31], [9, 9, 12], "body_core", extra={"seed": 9, "vent": False})
    cube("neck_upper", [-0.5, 31.0, -30], [1, 12, 11], "dorsal_fin2")

    # ---- Sculpted Mythic Sea-Dragon Head (Commanding, Angular, Cold & Regal!) ----
    # Counter-pitches forward (+42 deg relative to neck_upper) so dragon gazes fiercely down at prey!
    bone("head", [0, 27.5, -30], parent="neck_upper", rotation=[42, -4, 0])
    # Sculpted storm-slate cranium + stepped alabaster crown plate + sleek beveled dragon snout!
    cube("head", [-5.5, 23.0, -43], [11, 9, 14], "slate", extra={"seed": 10})
    cube("head", [-5.0, 31.0, -42], [10, 2, 12], "alabaster", extra={"seam": True, "seed": 13})
    cube("head", [-4.0, 24.0, -56], [8, 5, 14], "snout", extra={"seed": 12})
    # Hooked alabaster-and-bronze nasal crest & sculpted upper snout tip!
    cube("head", [-1.5, 28.5, -54], [3, 2, 12], "alabaster", extra={"seed": 14})
    cube("head", [-3.5, 22.8, -57], [7, 3, 2], "alabaster", extra={"seed": 15})  # hooked dragon nose tip!
    cube("head", [-1.0, 32.5, -42], [2, 2, 10], "bronze")

    # ---- PIERCING NARROW SEA-LANTERN ICE EYES (Fierce, Cold, Unobstructed!) ----
    cube("head", [-6.0, 26.8, -43.8], [3, 3, 5], "eye_r")
    cube("head", [3.0, 26.8, -43.8], [3, 3, 5], "eye_l")

    # Angular Sculpted Swept-Back Antique Bronze Brow Horns (fierce predator silhouette!)
    cube("head", [-6.5, 29.8, -44.8], [2, 2, 12], "bronze", pivot=[-5.5, 30.8, -39], rotation=[14, -8, -14])
    cube("head", [4.5, 29.8, -44.8], [2, 2, 12], "bronze", pivot=[5.5, 30.8, -39], rotation=[14, 8, 14])

    # ---- MAJESTIC SWEPT-BACK ANTLER SEA-DRAGON HORNS (Low, Wide, Sweeping & Forked!) ----
    # Right antler horn (-X): alabaster base -> long swept bronze blade -> secondary curved tine!
    cube("head", [-5.6, 31.0, -34], [2, 10, 3], "alabaster", pivot=[-4.6, 31.5, -32.5], rotation=[-56, -8, 22])
    cube("head", [-8.2, 35.8, -26], [2, 12, 2], "bronze", pivot=[-7.2, 36.2, -25.0], rotation=[-64, -10, 16])
    cube("head", [-9.2, 39.2, -16], [1, 7, 2], "alabaster", pivot=[-8.7, 39.5, -15.5], rotation=[-42, -6, 8])
    cube("head", [-7.6, 35.5, -27], [1, 6, 2], "bronze", pivot=[-7.0, 36.0, -26.5], rotation=[-22, -6, 28])  # fork tine!

    # Left antler horn (+X)
    cube("head", [3.6, 31.0, -34], [2, 10, 3], "alabaster", pivot=[4.6, 31.5, -32.5], rotation=[-56, 8, -22])
    cube("head", [6.2, 35.8, -26], [2, 12, 2], "bronze", pivot=[7.2, 36.2, -25.0], rotation=[-64, 10, -16])
    cube("head", [8.2, 39.2, -16], [1, 7, 2], "alabaster", pivot=[8.7, 39.5, -15.5], rotation=[-42, 6, -8])
    cube("head", [6.6, 35.5, -27], [1, 6, 2], "bronze", pivot=[7.0, 36.0, -26.5], rotation=[-22, 6, -28])   # fork tine!

    # ---- 3D SCULPTED ALABASTER CHEEK BONE SPINES + SUBTLE SEA-MIST GILL VEIL ----
    for sgn in (-1, 1):
        bx = -6.0 if sgn < 0 else 5.0
        px_p = -5.5 if sgn < 0 else 5.5
        # 3 sweeping 3D alabaster bone spines flaring cleanly back behind the jaw!
        cube("head", [bx, 28.5, -34], [1, 2, 12], "alabaster", pivot=[px_p, 29.5, -34], rotation=[18, sgn * 32, 0])
        cube("head", [bx, 25.5, -34], [1, 2, 14], "alabaster", pivot=[px_p, 26.5, -34], rotation=[4, sgn * 36, 0])
        cube("head", [bx, 22.5, -34], [1, 2, 11], "bronze", pivot=[px_p, 23.5, -34], rotation=[-12, sgn * 30, 0])
        # Subtle sea-mist gill webbing tucked cleanly between the 3D bone spines!
        cube("head", [bx + (0.2 if sgn < 0 else -0.2), 21.5, -33.5], [1, 11, 11], "gill_web",
             pivot=[px_p, 27.0, -33.5], rotation=[0, sgn * 33, 0])

    # ---- Graceful Flowing 3-Segment Sweeping Sea-Dragon Whiskers (Arcing Elegantly Back!) ----
    for sgn in (-1, 1):
        wx = -4.6 if sgn < 0 else 3.6
        # Bronze whisker root boss on cheek
        cube("head", [wx, 24.4, -52.5], [1, 1, 2], "bronze")
        # 3-segment curved flowing ethereal sea-mist filament!
        cube("head", [wx + sgn * 0.4, 24.2, -52.0], [1, 1, 8], "whisker_3d",
             pivot=[wx + 0.5, 24.7, -52.0], rotation=[-12, sgn * 38, 0])
        cube("head", [wx + sgn * 5.2, 22.6, -45.8], [1, 1, 9], "whisker_3d",
             pivot=[wx + sgn * 5.2 + 0.5, 23.1, -45.8], rotation=[-18, sgn * 18, 0])
        cube("head", [wx + sgn * 7.8, 20.0, -37.5], [1, 1, 8], "whisker_3d",
             pivot=[wx + sgn * 7.8 + 0.5, 20.5, -37.5], rotation=[-6, sgn * 6, 0])

    # Solid 3D Aged-Ivory Upper Fangs (predatory canines + clean side teeth!)
    for fx in (-3.5, 2.5):
        cube("head", [fx, 21.4, -55.0], [1, 3, 1], "fang_3d")
        cube("head", [fx, 22.2, -51.2], [1, 2, 1], "fang_3d")
        cube("head", [fx, 22.3, -47.2], [1, 2, 1], "fang_3d")
    for fx in (-1.6, 0.6):
        cube("head", [fx, 22.3, -55.4], [1, 2, 1], "fang_3d")

    # ---- Sleek Sculpted Alabaster Lower Jaw ----
    bone("jaw", [0, 23.5, -36], parent="head", rotation=[18, 0, 0])
    cube("jaw", [-3.5, 20.0, -54.5], [7, 3, 19], "jaw")
    cube("jaw", [-2.5, 19.0, -55.0], [5, 2, 10], "alabaster", extra={"seed": 19})  # sculpted dragon chin keel!
    for fx in (-3.1, 2.1):
        cube("jaw", [fx, 22.8, -53.2], [1, 2, 1], "fang_3d")
        cube("jaw", [fx, 22.8, -49.2], [1, 2, 1], "fang_3d")
        cube("jaw", [fx, 22.8, -45.2], [1, 2, 1], "fang_3d")

    # ---- Articulated 6-Segment Sculpted Serpentine Fish-Dragon Body -> Crescent Scythe Tail! ----
    bone("seg2", [0, 26, 8], parent="seg1", rotation=[-12, 14, 0])
    cube("seg2", [-5.5, 20.2, 7], [11, 11, 17], "body_core", extra={"seed": 2, "vent": True})
    cube("seg2", [-6.5, 29.0, 8], [13, 3, 15], "carapace", extra={"seed": 12})
    cube("seg2", [-0.5, 31.2, 8], [1, 16, 16], "dorsal_fin")

    bone("seg3", [0, 26, 24], parent="seg2", rotation=[-4, 16, 0])
    cube("seg3", [-4.8, 20.8, 23], [10, 10, 16], "body_core", extra={"seed": 3, "vent": True})
    cube("seg3", [-5.5, 28.8, 24], [11, 2, 14], "carapace", extra={"seed": 13})
    cube("seg3", [-0.5, 30.5, 24], [1, 13, 15], "dorsal_fin")
    # Secondary sleek swept pelvic dragon-fish fins (adds mythic Leviathan elegance!)
    cube("seg3", [-17.5, 22.2, 26], [14, 1, 10], "pectoral_fin", pivot=[-4.8, 22.8, 28], rotation=[4, 34, 22], extra={"flip_x": True})
    cube("seg3", [3.5, 22.2, 26], [14, 1, 10], "pectoral_fin", pivot=[4.8, 22.8, 28], rotation=[4, -34, -22], extra={"flip_x": False})

    bone("seg4", [0, 26, 39], parent="seg3", rotation=[14, -14, 0])
    cube("seg4", [-4.0, 21.5, 38], [8, 9, 15], "body_core", extra={"seed": 4, "vent": True})
    cube("seg4", [-4.5, 28.6, 39], [9, 2, 13], "carapace", extra={"seed": 14})
    cube("seg4", [-0.5, 30.0, 39], [1, 11, 14], "dorsal_fin2")

    bone("seg5", [0, 26, 53], parent="seg4", rotation=[16, -18, 0])
    cube("seg5", [-3.5, 22.2, 52], [7, 7, 14], "body_core", extra={"seed": 5, "vent": False})
    cube("seg5", [-0.5, 29.0, 53], [1, 9, 13], "dorsal_fin2")

    bone("seg6", [0, 26, 66], parent="seg5", rotation=[14, -12, 0])
    cube("seg6", [-2.5, 23.0, 65], [5, 6, 13], "body_core", extra={"seed": 6, "vent": False})
    cube("seg6", [-0.5, 28.4, 66], [1, 7, 11], "dorsal_fin2")

    bone("tail_base", [0, 26, 78], parent="seg6", rotation=[8, 10, 0])
    cube("tail_base", [-2.0, 23.5, 77], [4, 5, 12], "body_core", extra={"seed": 7, "vent": False})
    cube("tail_base", [-2.5, 23.0, 86], [5, 6, 3], "bronze")  # antique bronze tail ring clasp!
    # Rear hydrodynamic tail keel fins
    cube("tail_base", [-10.0, 25.0, 79], [8, 1, 8], "pectoral_fin", pivot=[-2.0, 25.5, 81], rotation=[0, 30, 14], extra={"flip_x": True})
    cube("tail_base", [2.0, 25.0, 79], [8, 1, 8], "pectoral_fin", pivot=[2.0, 25.5, 81], rotation=[0, -30, -14], extra={"flip_x": False})

    # ---- MASSIVE 3D-FRAMED CRESCENT SCYTHE SEA-DRAGON TAIL FIN ----
    bone("tail_fin", [0, 26, 88], parent="tail_base", rotation=[4, 14, 0])
    # Sculpted 3D alabaster bone leading spars flanking upper & lower scythe lobes!
    cube("tail_fin", [-1.0, 26.5, 88], [2, 2, 24], "alabaster", pivot=[0, 27.5, 88], rotation=[36, 0, 0])
    cube("tail_fin", [-1.0, 23.5, 88], [2, 2, 24], "alabaster", pivot=[0, 24.5, 88], rotation=[-36, 0, 0])
    cube("tail_fin", [-0.5, 5, 87], [1, 42, 36], "tail_fin")

    flush()

    geo = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.thunder_scale_guardian",
                "texture_width": UV_W,
                "texture_height": UV_H,
                "visible_bounds_width": 12.5,
                "visible_bounds_height": 7.0,
                "visible_bounds_offset": [0, 2.4, 2.0],
            },
            "bones": list(bones.values()),
        }],
    }

    def kf(vals: dict[str, list[float]]):
        return {t: {"post": v, "lerp_mode": "catmullrom"} for t, v in vals.items()}

    # Additive GeckoLib 4 animations (updated for 2-segment arched neck: neck_lower + neck_upper!)
    anims = {
        "format_version": "1.8.0",
        "animations": {
            "animation.thunder_scale_guardian.swim": {
                "loop": True,
                "animation_length": 2.0,
                "bones": {
                    "body": {"position": kf({"0.0": [0, 0, 0], "1.0": [0, 3.2, 0], "2.0": [0, 0, 0]})},
                    "neck_lower": {"rotation": kf({"0.0": [0, -6, 0], "0.5": [4, 0, 0], "1.0": [0, 6, 0], "1.5": [-4, 0, 0], "2.0": [0, -6, 0]})},
                    "neck_upper": {"rotation": kf({"0.0": [0, -8, 0], "0.5": [3, 2, 0], "1.0": [0, 8, 0], "1.5": [-3, -2, 0], "2.0": [0, -8, 0]})},
                    "head": {"rotation": kf({"0.0": [-2, -6, 0], "0.5": [2, 2, 0], "1.0": [-2, 6, 0], "1.5": [2, -2, 0], "2.0": [-2, -6, 0]})},
                    "jaw": {"rotation": kf({"0.0": [0, 0, 0], "1.0": [8, 0, 0], "2.0": [0, 0, 0]})},
                    "seg1": {"rotation": kf({"0.0": [0, 6, 0], "0.5": [0, 0, 0], "1.0": [0, -6, 0], "1.5": [0, 0, 0], "2.0": [0, 6, 0]})},
                    "seg2": {"rotation": kf({"0.0": [0, 12, 0], "0.5": [0, 16, 0], "1.0": [0, -12, 0], "1.5": [0, -16, 0], "2.0": [0, 12, 0]})},
                    "seg3": {"rotation": kf({"0.0": [0, 6, 0], "0.5": [0, 18, 0], "1.0": [0, -6, 0], "1.5": [0, -18, 0], "2.0": [0, 6, 0]})},
                    "seg4": {"rotation": kf({"0.0": [0, -10, 0], "0.5": [0, 14, 0], "1.0": [0, 10, 0], "1.5": [0, -14, 0], "2.0": [0, -10, 0]})},
                    "seg5": {"rotation": kf({"0.0": [0, -16, 0], "0.5": [0, 8, 0], "1.0": [0, 16, 0], "1.5": [0, -8, 0], "2.0": [0, -16, 0]})},
                    "seg6": {"rotation": kf({"0.0": [0, -18, 0], "0.5": [0, -4, 0], "1.0": [0, 18, 0], "1.5": [0, 4, 0], "2.0": [0, -18, 0]})},
                    "tail_base": {"rotation": kf({"0.0": [0, -14, 0], "0.5": [0, -12, 0], "1.0": [0, 14, 0], "1.5": [0, 12, 0], "2.0": [0, -14, 0]})},
                    "tail_fin": {"rotation": kf({"0.0": [0, -12, 0], "0.5": [0, -24, 0], "1.0": [0, 12, 0], "1.5": [0, 24, 0], "2.0": [0, -12, 0]})},
                    "fin_right": {"rotation": kf({"0.0": [0, 0, 0], "0.5": [6, 14, -10], "1.0": [0, 0, 6], "1.5": [-6, -10, -4], "2.0": [0, 0, 0]})},
                    "fin_left": {"rotation": kf({"0.0": [0, 0, 0], "0.5": [6, -14, 10], "1.0": [0, 0, -6], "1.5": [-6, 10, 4], "2.0": [0, 0, 0]})},
                },
            },
            "animation.thunder_scale_guardian.lightning_breath": {
                "loop": False,
                "animation_length": 2.0,
                "bones": {
                    "body": {"rotation": kf({"0.0": [0, 0, 0], "0.5": [-10, 0, 0], "0.8": [8, 0, 0], "1.6": [8, 0, 0], "2.0": [0, 0, 0]})},
                    "neck_lower": {"rotation": kf({"0.0": [0, 0, 0], "0.5": [-14, 0, 0], "0.8": [12, 0, 0], "1.6": [12, 0, 0], "2.0": [0, 0, 0]})},
                    "neck_upper": {"rotation": kf({"0.0": [0, 0, 0], "0.5": [-10, 0, 0], "0.8": [10, 0, 0], "1.6": [10, 0, 0], "2.0": [0, 0, 0]})},
                    "head": {"rotation": kf({"0.0": [0, 0, 0], "0.5": [-8, 0, 0], "0.8": [-16, 0, 0], "1.6": [-16, 0, 0], "2.0": [0, 0, 0]})},
                    "jaw": {"rotation": kf({"0.0": [0, 0, 0], "0.45": [-8, 0, 0], "0.75": [38, 0, 0], "1.6": [34, 0, 0], "2.0": [0, 0, 0]})},
                    "fin_right": {"rotation": kf({"0.0": [0, 0, 0], "0.6": [0, 22, -16], "1.6": [0, 18, -12], "2.0": [0, 0, 0]})},
                    "fin_left": {"rotation": kf({"0.0": [0, 0, 0], "0.6": [0, -22, 16], "1.6": [0, -18, 12], "2.0": [0, 0, 0]})},
                },
            },
            "animation.thunder_scale_guardian.storm_call": {
                "loop": False,
                "animation_length": 1.8,
                "bones": {
                    "body": {
                        "position": kf({"0.0": [0, 0, 0], "0.55": [0, 12, 0], "1.3": [0, 12, 0], "1.8": [0, 0, 0]}),
                        "rotation": kf({"0.0": [0, 0, 0], "0.55": [-22, 0, 0], "1.3": [-18, 0, 0], "1.8": [0, 0, 0]}),
                    },
                    "neck_lower": {"rotation": kf({"0.0": [0, 0, 0], "0.55": [-14, 0, 0], "1.3": [-12, 0, 0], "1.8": [0, 0, 0]})},
                    "neck_upper": {"rotation": kf({"0.0": [0, 0, 0], "0.55": [-12, 0, 0], "1.3": [-10, 0, 0], "1.8": [0, 0, 0]})},
                    "head": {"rotation": kf({"0.0": [0, 0, 0], "0.55": [-18, 0, 0], "1.3": [-14, 0, 0], "1.8": [0, 0, 0]})},
                    "jaw": {"rotation": kf({"0.0": [0, 0, 0], "0.55": [40, 0, 0], "1.3": [36, 0, 0], "1.8": [0, 0, 0]})},
                    "seg2": {"rotation": kf({"0.0": [0, 0, 0], "0.55": [14, 12, 0], "1.3": [12, -12, 0], "1.8": [0, 0, 0]})},
                    "seg3": {"rotation": kf({"0.0": [0, 0, 0], "0.55": [16, 14, 0], "1.3": [14, -14, 0], "1.8": [0, 0, 0]})},
                },
            },
            "animation.thunder_scale_guardian.thunder_surge": {
                "loop": False,
                "animation_length": 1.3,
                "bones": {
                    "neck_lower": {"rotation": kf({"0.0": [0, 0, 0], "0.4": [16, 0, 0], "0.95": [16, 0, 0], "1.3": [0, 0, 0]})},
                    "head": {"rotation": kf({"0.0": [0, 0, 0], "0.4": [-20, 0, 0], "0.95": [-20, 0, 0], "1.3": [0, 0, 0]})},
                    "seg2": {"rotation": kf({"0.0": [0, 0, 0], "0.35": [10, 32, 0], "0.65": [10, -14, 0], "1.3": [0, 0, 0]})},
                    "seg3": {"rotation": kf({"0.0": [0, 0, 0], "0.35": [4, -36, 0], "0.65": [4, 14, 0], "1.3": [0, 0, 0]})},
                    "seg4": {"rotation": kf({"0.0": [0, 0, 0], "0.35": [-10, 30, 0], "0.65": [-10, -10, 0], "1.3": [0, 0, 0]})},
                    "jaw": {"rotation": kf({"0.0": [0, 0, 0], "0.4": [32, 0, 0], "0.95": [28, 0, 0], "1.3": [0, 0, 0]})},
                    "fin_right": {"rotation": kf({"0.0": [0, 0, 0], "0.45": [0, 28, 16], "1.0": [0, 24, 14], "1.3": [0, 0, 0]})},
                    "fin_left": {"rotation": kf({"0.0": [0, 0, 0], "0.45": [0, -28, -16], "1.0": [0, -24, -14], "1.3": [0, 0, 0]})},
                },
            },
            "animation.thunder_scale_guardian.tail_whip": {
                "loop": False,
                "animation_length": 1.1,
                "bones": {
                    "body": {"rotation": kf({"0.0": [0, 0, 0], "0.28": [0, -36, 0], "0.68": [0, 360, 0], "1.1": [0, 360, 0]})},
                    "seg2": {"rotation": kf({"0.0": [0, 0, 0], "0.28": [0, 24, 0], "0.65": [0, -28, 0], "1.1": [0, 0, 0]})},
                    "seg3": {"rotation": kf({"0.0": [0, 0, 0], "0.28": [0, 26, 0], "0.65": [0, -30, 0], "1.1": [0, 0, 0]})},
                    "seg4": {"rotation": kf({"0.0": [0, 0, 0], "0.28": [0, 24, 0], "0.65": [0, -30, 0], "1.1": [0, 0, 0]})},
                    "seg5": {"rotation": kf({"0.0": [0, 0, 0], "0.28": [0, 22, 0], "0.65": [0, -28, 0], "1.1": [0, 0, 0]})},
                    "tail_fin": {"rotation": kf({"0.0": [0, 0, 0], "0.28": [0, 20, 0], "0.65": [0, -26, 0], "1.1": [0, 0, 0]})},
                },
            },
        },
    }

    (RES / "geo" / "thunder_scale_guardian.geo.json").write_text(json.dumps(geo, indent=2), encoding="utf-8")
    (RES / "animations" / "thunder_scale_guardian.animation.json").write_text(json.dumps(anims, indent=2), encoding="utf-8")
    img.save(RES / "textures" / "entity" / "thunder_scale_guardian.png")
    glow.save(RES / "textures" / "entity" / "thunder_scale_guardian_glowmask.png")
    print(f"[EXPORTED] thunder_scale_guardian v4 box_uv={packer.y + packer.row_h}/{UV_H} png={TEX_W}x{TEX_H}")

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

    def bone_chain(n):
        ch = []
        cur = bmap.get(n)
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
                "east":  [(x1, y1, z0), (x1, y1, z1), (x1, y0, z1), (x1, y0, z0)],
                "west":  [(x0, y1, z1), (x0, y1, z0), (x0, y0, z0), (x0, y0, z1)],
                "up":    [(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)],
                "down":  [(x0, y0, z1), (x1, y0, z1), (x1, y0, z0), (x0, y0, z0)],
            }
            bf = box_faces(c["uv"][0], c["uv"][1], w, h, d)
            for fn, pts in corners.items():
                fx, fy, fw, fh = bf[fn]
                crop = tex_img.crop((fx * UV_SCALE, fy * UV_SCALE, (fx + fw) * UV_SCALE, (fy + fh) * UV_SCALE))
                gcrop = glow_img.crop((fx * UV_SCALE, fy * UV_SCALE, (fx + fw) * UV_SCALE, (fy + fh) * UV_SCALE))
                tp = []
                for p in pts:
                    q = p
                    if "rotation" in c:
                        q = rot_xyz(q, c.get("pivot", [0, 0, 0]), c["rotation"])
                    for anc in ch:
                        if "rotation" in anc:
                            q = rot_xyz(q, anc.get("pivot", [0, 0, 0]), anc["rotation"])
                    tp.append(q)
                quads.append((tp, crop, gcrop))

    views = [
        ("Blockbench Right Side (-X)", -90, 6, 2.25, 18, False),
        ("Head & Horns Close-up (Unlit)", -38, 8, 5.0, -40, False),
        ("Left 3/4 Deep-Sea Glow (+X)", 46, 14, 2.35, 18, True),
        ("Top-3/4 Serpentine Flow", 58, 38, 2.25, 18, True),
    ]
    cw, chh = 460, 380
    sheet = Image.new("RGBA", (cw * 4, chh), (18, 26, 36, 255))
    glow_layer = Image.new("RGBA", (cw * 4, chh), CLEAR)
    sp, gp = sheet.load(), glow_layer.load()
    sd = ImageDraw.Draw(sheet)

    for vi, (lbl, yd, pd, sc, z_ctr, use_glow) in enumerate(views):
        if not use_glow:
            sd.rectangle([vi * cw, 0, (vi + 1) * cw - 1, chh - 1], fill=(226, 231, 236, 255))
        yaw, pit = math.radians(yd), math.radians(pd)
        cy, sy, cp, sp2 = math.cos(yaw), math.sin(yaw), math.cos(pit), math.sin(pit)
        ox, oy = vi * cw + cw // 2, chh // 2 + 22
        pb = {}
        for tp, crop, gcrop in quads:
            def pr(p):
                x, y, z = p[0], p[1] - 32, p[2] - z_ctr
                xr = x * cy - z * sy
                zr = x * sy + z * cy
                yr = y * cp + zr * sp2
                z2 = -y * sp2 + zr * cp
                return (ox + xr * sc, oy - yr * sc, z2)

            p0, p1, p2, p3 = [pr(p) for p in tp]
            ux, uy, uz = tp[1][0] - tp[0][0], tp[1][1] - tp[0][1], tp[1][2] - tp[0][2]
            vx, vy, vz = tp[3][0] - tp[0][0], tp[3][1] - tp[0][1], tp[3][2] - tp[0][2]
            nx, ny, nz = uy * vz - uz * vy, uz * vx - ux * vz, ux * vy - uy * vx
            nl = math.sqrt(nx * nx + ny * ny + nz * nz) or 1.0
            nx, ny, nz = nx / nl, ny / nl, nz / nl
            light = max(0.75, min(1.06, 0.88 + 0.18 * (ny * 0.7 - nz * 0.3 + nx * 0.25)))
            sw, sh = crop.size
            cpx, gpx_c = crop.load(), gcrop.load()
            su = max(sw, int(math.hypot(p1[0] - p0[0], p1[1] - p0[1])) + 1)
            sv = max(sh, int(math.hypot(p3[0] - p0[0], p3[1] - p0[1])) + 1)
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
                    if vi * cw <= ix < (vi + 1) * cw and 0 <= iy < chh:
                        prev = pb.get((ix, iy))
                        if prev is None or pzf < prev[0]:
                            gcol = gpx_c[sxi, syi] if use_glow else CLEAR
                            if use_glow and gcol[3] > 20:
                                pb[(ix, iy)] = (pzf, (col[0], col[1], col[2], 255), gcol)
                            else:
                                pb[(ix, iy)] = (
                                    pzf,
                                    (min(255, int(col[0] * light)), min(255, int(col[1] * light)), min(255, int(col[2] * light)), 255),
                                    None,
                                )
        for (ix, iy), (_, col, gcol) in pb.items():
            sp[ix, iy] = col
            if gcol is not None:
                gp[ix, iy] = gcol
        txt_col = (24, 34, 48, 255) if not use_glow else (215, 240, 240, 255)
        sd.text((vi * cw + 12, 10), lbl, fill=txt_col)
        if vi > 0:
            sd.line([(vi * cw, 0), (vi * cw, chh)], fill=(90, 105, 120, 255), width=2)

    bloom = glow_layer.filter(ImageFilter.GaussianBlur(radius=2.8))
    sheet = Image.alpha_composite(sheet, bloom)
    sheet = Image.alpha_composite(sheet, glow_layer)
    sheet.save(out_path)
    print(f"[PREVIEW] {out_path}")


if __name__ == "__main__":
    build_thunder_scale_guardian()
