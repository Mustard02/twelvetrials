"""Illager King v2 — Faithful high-craft Blockbench / GeckoLib 4 rebuild matching 01_illager_king.jpg!

Key upgrades over v1:
  - Per-face UV (format_version 1.12.0) at 2x pixel density (512x512 atlas) for sharp bevels,
    ravager skull details, royal banner crest, purple/teal armor trim, and crisp cutout silhouettes.
  - Sculpted 3D furrowed angry eyebrows + properly positioned chunky illager nose (no goatee look!).
  - Tall jagged obsidian-gold crown using crisp pixel-cutout spire walls + central glowing emerald crystal.
  - Iconic golden horned Ravager-head shoulder pauldrons with glowing emerald eye slits.
  - Layered dark-iron chestplate, purple/emerald gorget, gold-emerald collar clasps, chunky waist buckle.
  - Splayed armored hip tassets + pointed purple royal tabard + gold-trimmed knee guards.
  - Wide flowing tattered crimson royal cape + proud angled emerald war banner with royal crest.
  - Razor-sharp pixel-cutout emerald battle-axe / halberd held CLEANLY CLEAR of the shoulder (zero Z-fighting!).
  - Built-in software 3D 4-angle preview renderer so we inspect every angle before packing into the mod jar.
"""

from __future__ import annotations

import json
import math
import random
from pathlib import Path

from PIL import Image, ImageDraw
from vivid_materials import get_tile, sample, blend_rgba, scale_rgb

RES = Path(r"d:\antigravity\Work\mod_project\src\main\resources\assets\twelvetrials")
PREVIEW_PATH = Path(r"C:\Users\liu\.gemini\antigravity\brain\2481cb8b-e288-49ad-b51d-2febaf444d9b\scratch\illager_king_v3_preview.png")

MAT_IRON = get_tile("forged_cobalt_iron", (64, 64), sat=1.18, bright=1.20, contrast=1.14)
MAT_GOLD = get_tile("gold_plate_clean", (64, 64), sat=1.14, bright=1.12, contrast=1.08)
MAT_CRIMSON = get_tile("crimson_velvet", (64, 64), sat=1.18, bright=1.18, contrast=1.10)
MAT_EMERALD = get_tile("emerald_crystal", (64, 64), sat=1.18, bright=1.16, contrast=1.10)
TEX_W, TEX_H = 512, 512
UV_W, UV_H = 256, 256  # Standard Bedrock box_uv space; PNG is 2x HD (512x512)!
UV_SCALE = 2
rng = random.Random(20261231)


def box_faces(u: int, v: int, w: int, h: int, d: int):
    return {
        "up": (u + d, v, w, d),
        "down": (u + d + w, v, w, d),
        "east": (u, v + d, d, h),
        "north": (u + d, v + d, w, h),
        "west": (u + d + w, v + d, d, h),
        "south": (u + 2 * d + w, v + d, w, h),
    }


class ShelfPacker:
    def __init__(self, w: int, h: int) -> None:
        self.w, self.h = w, h
        self.x, self.y, self.row_h = 2, 2, 0

    def alloc(self, rw: int, rh: int) -> tuple[int, int]:
        rw = max(1, int(rw))
        rh = max(1, int(rh))
        pad = 2
        if self.x + rw + pad > self.w:
            self.x = 2
            self.y += self.row_h + pad
            self.row_h = 0
        if self.y + rh + pad > self.h:
            raise RuntimeError(f"Atlas overflow at ({self.x},{self.y}) need {rw}x{rh}")
        ux, uy = self.x, self.y
        self.x += rw + pad
        self.row_h = max(self.row_h, rh)
        return ux, uy


# ---- Color Palette (strictly faithful to 01_illager_king.jpg) ----
def rgb(hex_s: str, a: int = 255):
    hex_s = hex_s.lstrip("#")
    return (int(hex_s[0:2], 16), int(hex_s[2:4], 16), int(hex_s[4:6], 16), a)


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
    d = rng.randint(-min(amt, 2), min(amt, 2))
    return (max(0, min(255, c[0] + d)), max(0, min(255, c[1] + d)), max(0, min(255, c[2] + d)), c[3])


IRON_DK = rgb("#1A2234")
IRON_SH = rgb("#2A364E")
IRON_MD = rgb("#425474")
IRON_HI = rgb("#6C82A6")
IRON_SP = rgb("#A2B8DC")

GOLD_DK = rgb("#7C4E0E")
GOLD_SH = rgb("#B47A18")
GOLD_MD = rgb("#E2AB2C")
GOLD_HI = rgb("#FAD454")
GOLD_SP = rgb("#FFF5A6")

EM_DK = rgb("#0C6640")
EM_MD = rgb("#1CB06E")
EM_HI = rgb("#46F49C")
EM_SP = rgb("#CEFFE4")

PURP_DK = rgb("#461E5C")
PURP_MD = rgb("#723492")
PURP_HI = rgb("#A052C8")

TEAL_DK = rgb("#125042")
TEAL_MD = rgb("#20846C")
TEAL_HI = rgb("#42C8A6")

CAPE_DK = rgb("#5C0C18")
CAPE_SH = rgb("#881424")
CAPE_MD = rgb("#BA1E32")
CAPE_HI = rgb("#E43446")

SKIN_DK = rgb("#6A7884")
SKIN_MD = rgb("#8FA0AC")
SKIN_HI = rgb("#B2C2CE")
SKIN_SP = rgb("#CEDAE2")

BROW_DK = rgb("#3A281E")
BROW_MD = rgb("#5A3E2C")
BROW_HI = rgb("#7A563E")

WOOD_DK = rgb("#442816")
WOOD_MD = rgb("#6E4426")
WOOD_HI = rgb("#925E38")

LEATH_DK = rgb("#3A2416")
LEATH_MD = rgb("#5E3B24")
LEATH_HI = rgb("#845434")

CLEAR = (0, 0, 0, 0)


def paint_plate(px, u, v, w, h, base_dk, base_sh, base_md, base_hi, rivets=False, seam_y=None, mat_tile=None, mat_blend=0.58):
    """Luminous ComfyUI-infused metallic beveled plate with crisp cool/warm highlights."""
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = dx / max(1, w - 1)
            if dy == h - 1 or dx == w - 1:
                c = base_dk
            elif dy == 0 or dx == 0:
                c = base_hi if (dy == 0 and tx < 0.8) else base_md
            else:
                sheen = 1.0 - abs((tx * 0.65 + ty * 0.55) - 0.35) * 1.4
                if sheen > 0.68:
                    c = base_hi
                elif sheen > 0.25:
                    c = base_md
                else:
                    c = base_sh
                if mat_tile is not None:
                    mc = sample(mat_tile, dx, dy, u, v)
                    c = blend_rgba(c, mc, mat_blend)
            if seam_y is not None and dy in seam_y:
                c = base_dk
            px[u + dx, v + dy] = noise(c, 2)
    if rivets and w >= 6 and h >= 6:
        for rx, ry in [(2, 2), (w - 3, 2), (2, h - 3), (w - 3, h - 3)]:
            px[u + rx, v + ry] = base_hi
            px[u + rx, v + ry + 1] = base_dk


def paint_chest_front(px, gpx, u, v, w, h):
    """Sculpted dark-iron royal breastplate with pectoral sheen, center ridge & subtle teal inlay."""
    paint_plate(px, u, v, w, h, IRON_DK, IRON_SH, IRON_MD, IRON_HI, rivets=True, mat_tile=MAT_IRON, mat_blend=0.60)
    cx = w // 2
    # Deep sculpted pectoral & abs shadows
    for dx in range(2, w - 2):
        # Collar curve teal/purple trim at top
        if abs(dx - cx) <= w * 0.28:
            px[u + dx, v + 1] = TEAL_HI
            px[u + dx, v + 2] = TEAL_MD
            gpx[u + dx, v + 1] = TEAL_HI
        # Pectoral bottom groove
        if abs(dx - cx) >= 1 and abs(dx - cx) <= w * 0.42:
            py = int(h * 0.46)
            px[u + dx, v + py] = IRON_DK
            px[u + dx, v + py - 1] = IRON_SP if abs(dx - cx) < w * 0.32 else IRON_HI
    # Center sternum bevel
    for dy in range(3, h - 2):
        px[u + cx, v + dy] = IRON_HI if dy < h * 0.6 else IRON_MD
        px[u + cx - 1, v + dy] = IRON_DK
        if dy in (int(h * 0.64), int(h * 0.80)) and dy < h - 1:
            for dx in range(3, w - 3):
                px[u + dx, v + dy] = IRON_DK
                px[u + dx, v + dy - 1] = IRON_MD
    # Subtle side pauldrons shade
    for dy in range(2, h - 2):
        px[u + 1, v + dy] = IRON_DK
        px[u + w - 2, v + dy] = IRON_DK


def paint_illager_face(px, gpx, u, v, w, h):
    """Rich shaded Illager face (matching 01_illager_king.jpg): intense glowing emerald-white eyes!"""
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = abs(dx - (w - 1) / 2.0) / max(1.0, w / 2.0)
            shade = 0.25 * ty + 0.35 * (tx ** 1.8)
            c = mix(SKIN_HI, SKIN_DK, shade)
            if dy < 2:
                c = mix(c, SKIN_SP, 0.3)
            # Subtle brow shadow
            if int(h * 0.28) <= dy <= int(h * 0.44):
                c = mix(c, SKIN_DK, 0.35)
            # Cheek contour
            if dy > int(h * 0.62) and tx > 0.62:
                c = mix(c, SKIN_DK, 0.3)
            px[u + dx, v + dy] = noise(c, 3)

    # Eyes (crisp sclera + glowing emerald iris + bright white/lime pupil — taller fierce glare!)
    ey = int(h * 0.43)
    eh = max(3, int(h * 0.16))
    ew = max(4, int(w * 0.25))
    left_ex = int(w * 0.14)
    right_ex = w - left_ex - ew
    for side, ex in enumerate((left_ex, right_ex)):
        # Dark lash line above eye
        for x in range(ex - 1, ex + ew + 1):
            if 0 <= x < w:
                px[u + x, v + ey - 1] = IRON_DK
        for dy in range(eh):
            for dx in range(ew):
                if (side == 0 and dx >= ew - 2) or (side == 1 and dx < 2):
                    # Glowing emerald iris toward inner brow!
                    c = EM_SP if (dx == (ew - 1 if side == 0 else 0) and dy == 0) else EM_HI
                    px[u + ex + dx, v + ey + dy] = c
                    gpx[u + ex + dx, v + ey + dy] = c
                else:
                    px[u + ex + dx, v + ey + dy] = (232, 242, 232, 255)
                    gpx[u + ex + dx, v + ey + dy] = (140, 210, 160, 255)
        # Subtle under-eye line
        for x in range(ex, ex + ew):
            px[u + x, v + ey + eh] = SKIN_DK

    # Stern subtle closed mouth (just below where nose ends!)
    my = int(h * 0.80)
    for dx in range(int(w * 0.34), int(w * 0.66)):
        px[u + dx, v + my] = rgb("#3A4044")
        px[u + dx, v + my + 1] = mix(SKIN_DK, SKIN_MD, 0.4)


def paint_crown_cutout(px, gpx, u, v, w, h, has_center_gem=False):
    """Jagged obsidian-and-gold royal crown spire wall with binary alpha cutout!"""
    for dy in range(h):
        for dx in range(w):
            px[u + dx, v + dy] = CLEAR
    mid = (w - 1) / 2.0
    for dx in range(w):
        nd = abs(dx - mid) / max(1.0, mid)
        # Sharp regal 5-point crown silhouette
        if nd < 0.14:
            top_y = 0 if has_center_gem else 2
        elif nd < 0.36:
            top_y = int(h * 0.48)
        elif nd < 0.56:
            top_y = int(h * 0.22)
        elif nd < 0.78:
            top_y = int(h * 0.52)
        else:
            top_y = int(h * 0.14)
        for dy in range(top_y, h):
            is_rim = (dy == top_y or dy == top_y + 1 or dy >= h - 2 or dx in (0, w - 1))
            if is_rim:
                c = GOLD_SP if dy == top_y else (GOLD_HI if dy <= h - 3 else GOLD_DK)
            elif dy == h - 3:
                c = GOLD_MD
            elif (dx // 2) % 2 == 0 and dy == h - 5:
                c = GOLD_MD
            else:
                c = IRON_MD if dy < h * 0.6 else IRON_SH
            px[u + dx, v + dy] = noise(c, 3)
    # Side little emerald studs on crown band
    for sx in (int(w * 0.22), int(w * 0.78)):
        if 1 <= sx < w - 1 and h >= 6:
            px[u + sx, v + h - 4] = EM_HI
            gpx[u + sx, v + h - 4] = EM_HI


def paint_ravager_face(px, gpx, u, v, w, h):
    """Sculpted golden Ravager skull pauldron face facing outward!"""
    paint_plate(px, u, v, w, h, GOLD_DK, GOLD_SH, GOLD_MD, GOLD_HI, mat_tile=MAT_GOLD, mat_blend=0.68)
    # Dark carved eye sockets with glowing emerald glint!
    ey = int(h * 0.40)
    for ex in (int(w * 0.18), int(w * 0.64)):
        for dy in range(max(2, h // 5)):
            for dx in range(max(2, w // 5)):
                px[u + ex + dx, v + ey + dy] = IRON_DK
        px[u + ex + 1, v + ey + 1] = EM_HI
        gpx[u + ex + 1, v + ey + 1] = EM_HI
    # Sculpted brow ridge
    for dx in range(1, w - 1):
        px[u + dx, v + ey - 1] = GOLD_SP
    # Snout vertical ridge
    cx = w // 2
    for dy in range(ey, h - 2):
        px[u + cx - 1, v + dy] = GOLD_HI
        px[u + cx, v + dy] = GOLD_SP
        px[u + cx + 1, v + dy] = GOLD_SH
    # Dark carved jaw teeth
    for dx in range(2, w - 2, 2):
        px[u + dx, v + h - 2] = IRON_DK


def paint_banner_cutout(px, gpx, u, v, w, h):
    """Vibrant emerald war banner with golden royal illager-stag crest & twin tail cutout!"""
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = abs(dx - (w - 1) / 2.0) / max(1.0, (w - 1) / 2.0)
            # Clean royal notched bottom edge
            if ty > 0.84 and tx < 0.25:
                px[u + dx, v + dy] = CLEAR
                continue
            if ty > 0.90 and tx > 0.72:
                px[u + dx, v + dy] = CLEAR
                continue
            # Ornate gold border with inner dark seam
            if dx <= 2 or dx >= w - 3 or dy <= 1 or (ty > 0.80 and abs(tx - 0.5) > 0.3):
                c = GOLD_HI if (dx in (1, w - 2) or dy == 1) else GOLD_MD
                px[u + dx, v + dy] = noise(c, 4)
            elif dx == 3 or dx == w - 4 or dy == 2:
                px[u + dx, v + dy] = EM_DK
            else:
                # Luminous ComfyUI emerald crystal sheen on royal banner cloth!
                fold = math.sin(dx * 0.75) * 0.14
                ec = sample(MAT_EMERALD, dx, dy, u, v)
                base_em = mix(EM_HI, EM_DK, max(0.0, min(1.0, 0.28 + ty * 0.32 + fold)))
                c = blend_rgba(base_em, ec, 0.42)
                px[u + dx, v + dy] = noise(c, 2)
    # Iconic golden royal crest (stylized crown/horns matching concept art!)
    cx = w // 2
    crest_pts = []
    # Vertical stem
    for y in range(int(h * 0.42), int(h * 0.72)):
        for dx in (-1, 0, 1):
            crest_pts.append((cx + dx, y))
    # Forked upper royal horns
    for k in range(1, max(4, w // 4)):
        crest_pts.append((cx - k - 1, int(h * 0.44) - k // 2))
        crest_pts.append((cx + k + 1, int(h * 0.44) - k // 2))
        crest_pts.append((cx - k - 1, int(h * 0.48) - k // 2))
        crest_pts.append((cx + k + 1, int(h * 0.48) - k // 2))
    # Crown bar dots at top
    for dx in (-5, -3, 0, 3, 5):
        crest_pts.append((cx + dx, int(h * 0.22)))
        crest_pts.append((cx + dx, int(h * 0.24)))
    for px_x, px_y in crest_pts:
        if 4 <= px_x < w - 4 and 3 <= px_y < h - 4:
            px[u + px_x, v + px_y] = GOLD_SP
            gpx[u + px_x, v + px_y] = GOLD_HI
    # Bright inner emerald diamond core
    for dy in range(-2, 3):
        for dx in range(-2, 3):
            if abs(dx) + abs(dy) <= 2:
                px[u + cx + dx, v + int(h * 0.33) + dy] = EM_SP
                gpx[u + cx + dx, v + int(h * 0.33) + dy] = EM_SP


def paint_cape_cutout(px, u, v, w, h):
    """Deep royal crimson tattered cape with shaded folds & natural jagged cutout hem."""
    tear = []
    for dx in range(w):
        # Asymmetric ragged war-worn teeth
        wave = 0.08 * math.sin(dx * 0.55) + 0.05 * math.cos(dx * 1.45)
        notch = 0.09 if ((dx // 2) % 4 == 1) else 0.0
        tear.append(0.84 + wave - notch)
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            if ty > tear[dx]:
                px[u + dx, v + dy] = CLEAR
                continue
            fold = 0.5 + 0.5 * math.sin(dx * 0.55)
            vc = sample(MAT_CRIMSON, dx, dy, u, v)
            c = scale_rgb(blend_rgba(vc, CAPE_HI, 0.22), 0.72 + 0.36 * fold * (1.0 - ty * 0.35))
            if dx <= 1 or dx >= w - 2:
                c = mix(c, GOLD_HI, 0.45)
            if ty > tear[dx] - 0.06:
                c = CAPE_DK
            px[u + dx, v + dy] = noise(c, 2)


def paint_tabard_cutout(px, gpx, u, v, w, h):
    """Purple royal front tabard with pointed V-tip, gold trim & emerald-teal diamond!"""
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = abs(dx - (w - 1) / 2.0) / max(1.0, (w - 1) / 2.0)
            if ty > 0.72 and tx > (1.0 - (ty - 0.72) / 0.28):
                px[u + dx, v + dy] = CLEAR
                continue
            is_edge = (dx <= 1 or dx >= w - 2 or (ty > 0.66 and tx > (1.0 - (ty - 0.66) / 0.34) - 0.14))
            if is_edge:
                c = GOLD_HI if (dx in (1, w - 2)) else GOLD_MD
            elif dy == h - 4 and tx < 0.2:
                c = EM_HI
                gpx[u + dx, v + dy] = EM_HI
            elif tx > 0.72:
                c = TEAL_MD
            else:
                c = mix(PURP_HI, PURP_DK, ty * 0.65)
            px[u + dx, v + dy] = noise(c, 3)


def paint_tasset_face(px, gpx, u, v, w, h):
    """Armored hip plate (tasset) matching concept art: dark iron + vertical purple/teal/gold trim!"""
    paint_plate(px, u, v, w, h, IRON_DK, IRON_SH, IRON_MD, IRON_HI, seam_y=[h // 3, (2 * h) // 3], mat_tile=MAT_IRON, mat_blend=0.58)
    for dy in range(h):
        if dy == h - 1:
            continue
        # Inner purple strip & outer gold border
        px[u + 1, v + dy] = PURP_MD
        px[u + 2, v + dy] = TEAL_HI if dy >= h - 3 else PURP_HI
        px[u + w - 2, v + dy] = GOLD_MD
    for dx in range(1, w - 1):
        px[u + dx, v + h - 2] = TEAL_HI
        gpx[u + dx, v + h - 2] = TEAL_MD


def paint_halberd_blade_cutout(px, gpx, u, v, w, h, mirror_x=False):
    """Master-crafted symmetrical bearded crescent Emerald War-Halberd blade!
    Uses crisp stepped bevels, iron-gold mounting ribs, ornate teardrop cutout, and razor glowing edge.
    mirror_x=True flips horizontally for the cube's south face so blade always faces outward (-X)!"""
    # Logical coords: lx=0 is outer razor cutting edge (-X), lx=w-1 attaches to shaft collar (+X).
    for dy in range(h):
        # y in [-1 .. +1], slightly lower-heavy bearded axe silhouette
        ny = (dy / max(1, h - 1)) * 2.0 - 1.0
        for dx in range(w):
            px_x = (w - 1 - dx) if mirror_x else dx
            tx = dx / max(1, w - 1)  # 0 (outer sharp edge) .. 1 (socket collar)
            ay = abs(ny)

            # Iconic bearded battle-axe curved cutting arc (narrow waist near tips, wide sweeping belly!)
            outer_curve = 0.04 + 0.56 * (ay ** 1.85)
            # Swept upper & lower horns curve cleanly back inward toward socket!
            back_cut = (tx > 0.48 and ay > 0.56 + (tx - 0.48) * 0.68)
            # Narrow forged waist connecting upper/lower blade horns cleanly into socket collar
            socket_neck = (tx >= 0.72 and ay <= 0.30)
            # Ornate diamond/teardrop cutout window framed by inner gold rim!
            win_d = abs(tx - 0.62) / 0.16 + abs(ny) / 0.24
            in_window = (win_d < 0.78)
            in_win_rim = (0.78 <= win_d < 1.15)

            # Upper & lower sharp hooked crescent tips
            tip_trim = (ay > 0.94) or (tx < outer_curve) or back_cut
            if (tip_trim and not socket_neck) or in_window:
                px[u + px_x, v + dy] = CLEAR
                continue

            # Paint sculpted multi-layer material (zero noisy stripes!)
            dist_edge = tx - outer_curve
            if tx >= 0.88:
                # Forged socket mounting flange: gold rim over dark iron core
                c = GOLD_HI if (0.08 < ay < 0.28) else (GOLD_DK if ay >= 0.28 else IRON_DK)
            elif in_win_rim:
                c = GOLD_HI if (ny < 0.05) else GOLD_SH
            elif tx >= 0.70 and ay <= 0.28:
                # Central forged spine rib linking collar seamlessly into crescent blade
                c = GOLD_SP if ay < 0.08 else (GOLD_MD if ay < 0.18 else IRON_SH)
            elif dist_edge < 0.10:
                # Razor glowing emerald-white cutting edge!
                c = EM_SP
                gpx[u + px_x, v + dy] = EM_SP
            elif dist_edge < 0.24:
                # Inner polished bright emerald bevel!
                c = EM_HI
                gpx[u + px_x, v + dy] = EM_HI
            elif dist_edge < 0.40:
                # Sparkling ComfyUI faceted emerald crystal blade body!
                ec = sample(MAT_EMERALD, dx, dy, u, v)
                c = blend_rgba(mix(EM_HI, EM_MD, 0.38 + 0.22 * max(0.0, ny)), ec, 0.55)
                gpx[u + px_x, v + dy] = EM_MD
            elif abs(ny) < 0.08 and 0.20 < tx < 0.74:
                # Glowing center rune vein connecting collar to blade belly!
                c = EM_SP
                gpx[u + px_x, v + dy] = EM_SP
            elif dist_edge < 0.56:
                c = mix(EM_MD, EM_DK, 0.55)
            else:
                # Dark forged iron blade root near collar
                c = IRON_HI if ny < -0.1 else IRON_SH
            px[u + px_x, v + dy] = noise(c, 2)


def paint_back_spike_cutout(px, gpx, u, v, w, h, mirror_x=False):
    """Piercing curved gold-and-emerald rear halberd beak/counter-spike (attaches at tx=0, tip at tx=1)."""
    for dy in range(h):
        ny = (dy / max(1, h - 1)) * 2.0 - 1.0  # -1 top .. +1 bottom
        for dx in range(w):
            px_x = (w - 1 - dx) if mirror_x else dx
            tx = dx / max(1, w - 1)  # 0 shaft side -> 1 sharp tip
            # Graceful downward-swept armor-piercing beak!
            center_y = -0.10 + 0.55 * (tx ** 1.6)
            half_thick = (1.0 - tx) * 0.58 + 0.08
            if abs(ny - center_y) > half_thick:
                px[u + px_x, v + dy] = CLEAR
                continue
            if tx < 0.28:
                c = GOLD_HI if abs(ny - center_y) < half_thick * 0.5 else GOLD_DK
            elif abs(ny - center_y) < 0.14 or tx > 0.75:
                c = EM_SP if tx > 0.72 else EM_HI
                gpx[u + px_x, v + dy] = c
            else:
                c = IRON_MD if ny < center_y else IRON_DK
            px[u + px_x, v + dy] = noise(c, 2)


def paint_solid(px, gpx, u, v, w, h, style, face_name):
    if style == "iron":
        paint_plate(px, u, v, w, h, IRON_DK, IRON_SH, IRON_MD, IRON_HI, mat_tile=MAT_IRON, mat_blend=0.58)
    elif style == "iron_rivet":
        paint_plate(px, u, v, w, h, IRON_DK, IRON_SH, IRON_MD, IRON_HI, rivets=True, mat_tile=MAT_IRON, mat_blend=0.58)
    elif style == "chest":
        if face_name == "north":
            paint_chest_front(px, gpx, u, v, w, h)
        else:
            paint_plate(px, u, v, w, h, IRON_DK, IRON_SH, IRON_MD, IRON_HI, seam_y=[h // 2], mat_tile=MAT_IRON, mat_blend=0.58)
    elif style == "gold":
        paint_plate(px, u, v, w, h, GOLD_DK, GOLD_SH, GOLD_MD, GOLD_HI, mat_tile=MAT_GOLD, mat_blend=0.68)
    elif style == "gold_trim":
        paint_plate(px, u, v, w, h, GOLD_DK, GOLD_MD, GOLD_HI, GOLD_SP, mat_tile=MAT_GOLD, mat_blend=0.68)
    elif style == "ravager":
        if face_name in ("west", "east"):
            paint_ravager_face(px, gpx, u, v, w, h)
        else:
            paint_plate(px, u, v, w, h, GOLD_DK, GOLD_SH, GOLD_MD, GOLD_HI, mat_tile=MAT_GOLD, mat_blend=0.68)
    elif style == "emerald":
        paint_plate(px, u, v, w, h, EM_DK, EM_MD, EM_HI, EM_SP, mat_tile=MAT_EMERALD, mat_blend=0.55)
        for dy in range(h):
            for dx in range(w):
                gpx[u + dx, v + dy] = px[u + dx, v + dy]
    elif style == "purple_cuff":
        paint_plate(px, u, v, w, h, PURP_DK, PURP_MD, PURP_HI, PURP_HI)
        if h >= 3:
            for dx in range(w):
                px[u + dx, v + h - 1] = GOLD_HI
                px[u + dx, v + 0] = GOLD_MD
    elif style == "belt":
        paint_plate(px, u, v, w, h, LEATH_DK, LEATH_MD, LEATH_HI, LEATH_HI)
    elif style == "wood":
        for dy in range(h):
            for dx in range(w):
                c = WOOD_HI if (dx + dy) % 3 == 0 else (WOOD_MD if dy % 2 == 0 else WOOD_DK)
                px[u + dx, v + dy] = noise(c, 4)
    elif style == "grip":
        for dy in range(h):
            for dx in range(w):
                c = LEATH_HI if ((dx + dy) % 3 == 0) else LEATH_DK
                px[u + dx, v + dy] = noise(c, 3)
    elif style == "skin":
        paint_plate(px, u, v, w, h, SKIN_DK, SKIN_MD, SKIN_HI, SKIN_HI)
    elif style == "head":
        if face_name == "north":
            paint_illager_face(px, gpx, u, v, w, h)
        else:
            paint_plate(px, u, v, w, h, SKIN_DK, SKIN_MD, SKIN_HI, SKIN_HI)
    elif style == "brow":
        paint_plate(px, u, v, w, h, BROW_DK, BROW_MD, BROW_HI, BROW_HI)
    elif style == "crown_front":
        if face_name in ("north", "south"):
            paint_crown_cutout(px, gpx, u, v, w, h, has_center_gem=(face_name == "north"))
        else:
            for dy in range(h):
                for dx in range(w):
                    px[u + dx, v + dy] = CLEAR
    elif style == "crown_side":
        if face_name in ("east", "west"):
            paint_crown_cutout(px, gpx, u, v, w, h, has_center_gem=False)
        else:
            for dy in range(h):
                for dx in range(w):
                    px[u + dx, v + dy] = CLEAR
    elif style == "cape":
        if face_name in ("north", "south"):
            paint_cape_cutout(px, u, v, w, h)
        else:
            for dy in range(h):
                for dx in range(w):
                    px[u + dx, v + dy] = CLEAR
    elif style == "banner":
        if face_name in ("north", "south"):
            paint_banner_cutout(px, gpx, u, v, w, h)
        else:
            for dy in range(h):
                for dx in range(w):
                    px[u + dx, v + dy] = CLEAR
    elif style == "tabard":
        if face_name in ("north", "south"):
            paint_tabard_cutout(px, gpx, u, v, w, h)
        else:
            for dy in range(h):
                for dx in range(w):
                    px[u + dx, v + dy] = CLEAR
    elif style == "tasset":
        if face_name in ("north", "south", "east", "west"):
            paint_tasset_face(px, gpx, u, v, w, h)
        else:
            paint_plate(px, u, v, w, h, IRON_DK, IRON_SH, IRON_MD, IRON_HI)
    elif style == "halberd_blade":
        if face_name in ("north", "south"):
            paint_halberd_blade_cutout(px, gpx, u, v, w, h, mirror_x=(face_name == "south"))
        else:
            for dy in range(h):
                for dx in range(w):
                    px[u + dx, v + dy] = CLEAR
    elif style == "halberd_spike":
        if face_name in ("north", "south"):
            paint_back_spike_cutout(px, gpx, u, v, w, h, mirror_x=(face_name == "south"))
        else:
            for dy in range(h):
                for dx in range(w):
                    px[u + dx, v + dy] = CLEAR
    elif style == "spear_tip":
        if face_name in ("north", "south"):
            for dy in range(h):
                ty = dy / max(1, h - 1)
                # Double-edged forged diamond spearhead (sharp point up, flares wide near base, tapers to socket!)
                if ty < 0.72:
                    half = (w / 2.0) * (0.08 + 0.92 * (ty / 0.72))
                else:
                    half = (w / 2.0) * (1.0 - 0.55 * ((ty - 0.72) / 0.28))
                for dx in range(w):
                    dist = abs(dx - (w - 1) / 2.0)
                    if dist <= half:
                        if dist < 1.1:
                            c = EM_SP
                        elif dist > half - 1.2:
                            c = EM_SP if ty < 0.72 else GOLD_HI
                        else:
                            c = EM_HI if dx < w / 2.0 else EM_MD
                        px[u + dx, v + dy] = c
                        gpx[u + dx, v + dy] = c if ty < 0.85 else EM_MD
                    else:
                        px[u + dx, v + dy] = CLEAR
        else:
            for dy in range(h):
                for dx in range(w):
                    px[u + dx, v + dy] = CLEAR
    elif style == "pommel_tip":
        if face_name in ("north", "south"):
            for dy in range(h):
                ty = dy / max(1, h - 1)
                half = (w / 2.0) * (1.0 - 0.92 * ty)
                for dx in range(w):
                    dist = abs(dx - (w - 1) / 2.0)
                    if dist <= half:
                        c = EM_SP if (dist < 1.0 or ty > 0.65) else (EM_HI if ty < 0.4 else EM_MD)
                        px[u + dx, v + dy] = c
                        gpx[u + dx, v + dy] = c
                    else:
                        px[u + dx, v + dy] = CLEAR
        else:
            for dy in range(h):
                for dx in range(w):
                    px[u + dx, v + dy] = CLEAR
    elif style == "greave":
        paint_plate(px, u, v, w, h, IRON_DK, IRON_SH, IRON_MD, IRON_HI, seam_y=[int(h * 0.65)])
        if face_name == "north" and h >= 6:
            # Subtle royal purple cuff line right under knee!
            for dx in range(1, w - 1):
                px[u + dx, v + int(h * 0.25)] = PURP_HI
    elif style == "knee":
        paint_plate(px, u, v, w, h, GOLD_DK, GOLD_MD, GOLD_HI, GOLD_SP)
        if face_name == "north" and w >= 4 and h >= 4:
            for dy in range(1, h - 1):
                for dx in range(1, w - 1):
                    px[u + dx, v + dy] = IRON_SH if (dx == w // 2 and dy == h // 2) else GOLD_MD
    elif style == "boot":
        paint_plate(px, u, v, w, h, IRON_DK, IRON_SH, IRON_MD, IRON_HI)
        for dx in range(w):
            px[u + dx, v + h - 1] = LEATH_DK
    elif style == "blade_iron":
        paint_plate(px, u, v, w, h, IRON_DK, IRON_MD, IRON_HI, IRON_SP, mat_tile=MAT_IRON, mat_blend=0.55)
    elif style == "blade_emerald":
        paint_plate(px, u, v, w, h, EM_DK, EM_MD, EM_HI, EM_SP, mat_tile=MAT_EMERALD, mat_blend=0.52)
        for dy in range(h):
            for dx in range(w):
                if face_name in ("west", "east", "up", "down") or dx == 0 or dy == 0 or dy == h - 1:
                    gpx[u + dx, v + dy] = EM_SP
                    px[u + dx, v + dy] = blend_rgba(px[u + dx, v + dy], EM_SP, 0.35)
                else:
                    gpx[u + dx, v + dy] = EM_MD
    elif style == "crown_tooth":
        paint_plate(px, u, v, w, h, IRON_DK, IRON_SH, IRON_MD, GOLD_SP, mat_tile=MAT_GOLD, mat_blend=0.35)
        for dx in range(w):
            px[u + dx, v] = GOLD_SP
            if h >= 3:
                px[u + dx, v + h - 1] = GOLD_HI
    elif style == "gauntlet":
        paint_plate(px, u, v, w, h, IRON_DK, IRON_SH, IRON_MD, IRON_HI, rivets=True)
    elif style == "ivory":
        paint_plate(px, u, v, w, h, rgb("#9C8B6E"), rgb("#C4B392"), rgb("#E2D4B4"), rgb("#F4ECD8"))
    elif style == "horn_gold":
        paint_plate(px, u, v, w, h, GOLD_DK, GOLD_MD, GOLD_HI, GOLD_SP)
        if face_name == "north" and w >= 4 and h >= 4:
            for dy in range(1, h - 1):
                for dx in range(1, w - 1):
                    px[u + dx, v + dy] = rgb("#241914")  # dark hollow bell opening!


def build_illager_king_v2():
    img = Image.new("RGBA", (TEX_W, TEX_H), CLEAR)
    glow = Image.new("RGBA", (TEX_W, TEX_H), CLEAR)
    px, gpx = img.load(), glow.load()
    packer = ShelfPacker(UV_W, UV_H)
    bones: dict[str, dict] = {}

    def bone(name, pivot, parent=None, rotation=None):
        b = {"name": name, "pivot": pivot, "cubes": []}
        if parent:
            b["parent"] = parent
        if rotation:
            b["rotation"] = rotation
        bones[name] = b

    def cube(bname, origin, size, style, pivot=None, rotation=None):
        # Standard Bedrock box_uv requires INTEGER cube dimensions (min 1) for 100% Blockbench + GeckoLib compatibility!
        w = max(1, int(round(size[0])))
        h = max(1, int(round(size[1])))
        d = max(1, int(round(size[2])))
        u, v = packer.alloc(2 * (w + d), d + h)
        # Paint every face at 2x HD resolution directly onto the 512x512 PNG!
        for fn, (fx, fy, fw, fh) in box_faces(u, v, w, h, d).items():
            px_u, px_v = fx * UV_SCALE, fy * UV_SCALE
            px_w, px_h = fw * UV_SCALE, fh * UV_SCALE
            if style in ("crown_front", "cape", "banner", "tabard", "halberd_blade", "halberd_spike", "spear_tip", "pommel_tip") and fn not in ("north", "south"):
                continue  # leave side/edge pixels transparent (0,0,0,0) for razor-thin cutout look!
            if style == "crown_side" and fn not in ("east", "west"):
                continue
            paint_solid(px, gpx, px_u, px_v, px_w, px_h, style, fn)
        c = {"origin": [round(float(x), 3) for x in origin], "size": [w, h, d], "uv": [u, v]}
        if pivot:
            c["pivot"] = pivot
        if rotation:
            c["rotation"] = rotation
        bones[bname]["cubes"].append(c)

    # =========================================================================
    #  ILLAGER KING v2  (matches 01_illager_king.jpg — ~48 px = 3.0 blocks tall)
    #  Facing -Z in Blockbench (-X = entity's RIGHT side holding halberd)
    # =========================================================================
    bone("root", [0, 0, 0])
    bone("body", [0, 16, 0], parent="root")

    # ---- Legs & Armored Boots (solid commanding stance!) ----
    bone("leg_right", [-4.0, 16, 0], parent="body")
    cube("leg_right", [-6.5, 4, -2.8], [5.0, 12, 5.6], "greave")
    cube("leg_right", [-6.7, 0, -3.5], [5.4, 4.2, 6.6], "boot")
    cube("leg_right", [-6.8, 7.2, -3.7], [5.6, 3.8, 1.4], "knee")

    bone("leg_left", [4.0, 16, 0], parent="body")
    cube("leg_left", [1.5, 4, -2.8], [5.0, 12, 5.6], "greave")
    cube("leg_left", [1.3, 0, -3.5], [5.4, 4.2, 6.6], "boot")
    cube("leg_left", [1.2, 7.2, -3.7], [5.6, 3.8, 1.4], "knee")

    # ---- Heavy Layered Royal Torso & Armor ----
    bone("torso", [0, 16, 0], parent="body")
    cube("torso", [-7.0, 16, -4.2], [14.0, 14, 8.4], "chest")
    # Raised layered chest gorget & sculpted pectorals
    cube("torso", [-6.0, 22.5, -5.0], [12.0, 6.5, 1.0], "chest")
    cube("torso", [-5.5, 29.0, -4.4], [11.0, 1.8, 8.8], "purple_cuff")
    # Golden-Emerald Collar Clasps! (signature concept art touch)
    cube("torso", [-6.4, 27.0, -5.5], [3.0, 3.0, 1.2], "gold_trim")
    cube("torso", [-5.7, 27.7, -5.8], [1.6, 1.6, 0.5], "emerald")
    cube("torso", [3.4, 27.0, -5.5], [3.0, 3.0, 1.2], "gold_trim")
    cube("torso", [4.1, 27.7, -5.8], [1.6, 1.6, 0.5], "emerald")

    # Leather & Gold Waist Belt + Chunky Emerald Buckle
    cube("torso", [-7.4, 14.5, -4.6], [14.8, 3.0, 9.2], "belt")
    cube("torso", [-2.6, 13.8, -5.5], [5.2, 4.4, 1.2], "gold_trim")
    cube("torso", [-1.4, 14.8, -5.9], [2.8, 2.4, 0.6], "emerald")

    # Front Royal Purple Tabard (cutout pointed V-hem!) + twin golden belt chains
    cube("torso", [-3.8, 5.2, -4.9], [7.6, 9.4, 0.2], "tabard")
    cube("torso", [-5.4, 10.6, -5.1], [1.0, 4.2, 1.0], "gold_trim")
    cube("torso", [4.4, 10.6, -5.1], [1.0, 4.2, 1.0], "gold_trim")

    # Splayed Armored Hip Tassets (angled cleanly outward!)
    bone("tasset_right", [-6.5, 15.0, 0], parent="torso", rotation=[0, 0, 18])
    cube("tasset_right", [-8.2, 7.0, -4.2], [2.4, 8.0, 8.4], "tasset")
    bone("tasset_left", [6.5, 15.0, 0], parent="torso", rotation=[0, 0, -18])
    cube("tasset_left", [5.8, 7.0, -4.2], [2.4, 8.0, 8.4], "tasset")
    # Front split tasset flaps
    cube("torso", [-7.0, 7.5, -4.8], [3.1, 7.0, 0.8], "tasset", pivot=[-5.5, 14.5, -4.8], rotation=[-6, 0, 8])
    cube("torso", [3.9, 7.5, -4.8], [3.1, 7.0, 0.8], "tasset", pivot=[5.5, 14.5, -4.8], rotation=[-6, 0, -8])

    # ---- Wide Flowing Crimson Royal Cape (cutout tattered hem!) ----
    bone("cape", [0, 30.0, 4.4], parent="torso", rotation=[14, 0, 0])
    cube("cape", [-9.5, 2.5, 4.5], [19.0, 28.0, 0.3], "cape")

    # ---- Towering Emerald War Banner (cloth sits cleanly IN FRONT of wooden pole!) ----
    bone("war_banner", [7.2, 29.0, 5.2], parent="torso", rotation=[-9, 0, -8])
    cube("war_banner", [6.4, 22.0, 5.6], [1.6, 33.0, 1.6], "wood")
    cube("war_banner", [1.0, 52.0, 5.6], [12.4, 1.6, 1.6], "wood")
    cube("war_banner", [-0.4, 51.6, 5.2], [2.0, 2.4, 2.4], "gold_trim")
    cube("war_banner", [12.8, 51.6, 5.2], [2.0, 2.4, 2.4], "gold_trim")
    cube("war_banner", [6.2, 54.6, 5.2], [2.0, 2.2, 2.4], "gold_trim")
    cube("war_banner", [1.2, 33.5, 5.1], [12.0, 18.6, 0.3], "banner")

    # ---- Signature Horned Golden Ravager-Head Pauldrons (prominent from Front & Side!) ----
    bone("pauldron_right", [-8.8, 28.5, 0], parent="torso", rotation=[0, 0, 14])
    cube("pauldron_right", [-13.4, 24.4, -4.8], [7.6, 5.4, 9.6], "iron_rivet")
    cube("pauldron_right", [-15.4, 25.4, -4.5], [5.4, 5.2, 9.0], "ravager")
    # Swept-back golden horns (visible from front silhouette!) + lower ivory fangs!
    cube("pauldron_right", [-14.8, 29.8, -2.2], [2.4, 3.0, 4.8], "gold_trim", pivot=[-13.6, 30.0, -0.4], rotation=[-18, 0, 18])
    cube("pauldron_right", [-14.6, 26.2, 2.4], [2.2, 2.4, 4.0], "gold_trim", pivot=[-13.5, 27.2, 3.0], rotation=[12, 0, 14])
    cube("pauldron_right", [-15.8, 27.0, -3.2], [1.0, 1.4, 1.8], "emerald")
    cube("pauldron_right", [-15.5, 24.0, -3.6], [1.0, 2.0, 1.0], "ivory")
    cube("pauldron_right", [-15.5, 24.0, 2.2], [1.0, 2.0, 1.0], "ivory")

    bone("pauldron_left", [8.8, 28.5, 0], parent="torso", rotation=[0, 0, -14])
    cube("pauldron_left", [5.8, 24.4, -4.8], [7.6, 5.4, 9.6], "iron_rivet")
    cube("pauldron_left", [10.0, 25.4, -4.5], [5.4, 5.2, 9.0], "ravager")
    cube("pauldron_left", [12.4, 29.8, -2.2], [2.4, 3.0, 4.8], "gold_trim", pivot=[13.6, 30.0, -0.4], rotation=[-18, 0, -18])
    cube("pauldron_left", [12.4, 26.2, 2.4], [2.2, 2.4, 4.0], "gold_trim", pivot=[13.5, 27.2, 3.0], rotation=[12, 0, -14])
    cube("pauldron_left", [14.8, 27.0, -3.2], [1.0, 1.4, 1.8], "emerald")
    cube("pauldron_left", [14.5, 24.0, -3.6], [1.0, 2.0, 1.0], "ivory")
    cube("pauldron_left", [14.5, 24.0, 2.2], [1.0, 2.0, 1.0], "ivory")

    # ---- Iconic Illager Head + 3D Angry Eyebrows + Proper Nose + Tall Cutout Crown! ----
    bone("head", [0, 30.2, 0], parent="torso")
    cube("head", [-5.0, 30.2, -5.0], [10.0, 10.6, 10.0], "head")
    # Proper iconic Illager Nose (sits cleanly centered at y=30.0..34.4, NOT dangling on chest!)
    cube("head", [-1.3, 29.8, -7.2], [2.6, 4.8, 2.6], "skin")
    # Sculpted 3D furrowed angry dark-brown eyebrows (raised slightly so glowing emerald eyes shine fierce underneath!)
    cube("head", [-4.8, 36.2, -5.6], [4.2, 1.5, 1.0], "brow", pivot=[-2.7, 36.8, -5.3], rotation=[0, 0, -14])
    cube("head", [0.6, 36.2, -5.6], [4.2, 1.5, 1.0], "brow", pivot=[2.7, 36.8, -5.3], rotation=[0, 0, 14])

    # Sculpted 3D Royal Obsidian-and-Gold Crown Battlements (ZERO 0.25u flat cutout paper cards!)
    cube("head", [-5.4, 39.2, -5.4], [10.8, 2.2, 10.8], "iron_rivet")
    # 4 Solid 3D corner crown spires + 8 perimeter battlements + stepped center gold crest!
    cube("head", [-5.8, 41.2, -5.8], [2.0, 5.2, 2.0], "crown_tooth")
    cube("head", [3.8, 41.2, -5.8], [2.0, 5.2, 2.0], "crown_tooth")
    cube("head", [-5.8, 41.2, 3.8], [2.0, 4.4, 2.0], "crown_tooth")
    cube("head", [3.8, 41.2, 3.8], [2.0, 4.4, 2.0], "crown_tooth")
    # Mid-front, mid-side, & back crown teeth
    cube("head", [-3.4, 41.2, -5.7], [1.4, 3.8, 1.2], "crown_tooth")
    cube("head", [2.0, 41.2, -5.7], [1.4, 3.8, 1.2], "crown_tooth")
    cube("head", [-5.7, 41.2, -1.0], [1.2, 4.2, 2.0], "crown_tooth")
    cube("head", [4.5, 41.2, -1.0], [1.2, 4.2, 2.0], "crown_tooth")
    cube("head", [-1.5, 41.2, 4.5], [3.0, 4.0, 1.2], "crown_tooth")
    # Central 3D Golden Spire Crest holding radiant Faceted Emerald Crown Crystal!
    cube("head", [-2.2, 40.6, -6.1], [4.4, 5.2, 1.4], "gold_trim")
    cube("head", [-1.2, 45.6, -5.9], [2.4, 2.0, 1.2], "gold_trim")
    cube("head", [-1.4, 41.4, -6.5], [2.8, 3.8, 1.0], "emerald")

    # ---- Right Arm (-X): Commanding hold of Emerald Battle-Halberd CLEAR of face, shoulder & legs! ----
    bone("arm_right", [-10.0, 28.2, 0], parent="torso", rotation=[-28, 0, 18])
    cube("arm_right", [-12.8, 19.6, -2.6], [5.4, 8.6, 5.4], "iron")
    cube("arm_right", [-13.4, 19.0, 1.4], [3.0, 3.0, 2.0], "gold_trim")  # sculpted elbow cop!
    cube("arm_right", [-13.1, 17.6, -2.9], [6.0, 2.4, 6.0], "purple_cuff")
    cube("arm_right", [-13.0, 13.0, -2.8], [5.8, 4.8, 5.8], "gauntlet")
    cube("arm_right", [-12.6, 10.6, -2.4], [5.0, 2.6, 5.0], "skin")  # gray illager fist!

    # ---- MASTER-CRAFTED EMERALD BATTLE-HALBERD (multi-layered 3D forged socket, rear beak, spearhead & mirrored bearded crescent!) ----
    bone("halberd", [-10.6, 11.9, -2.2], parent="arm_right", rotation=[26, 0, -10])
    # Walnut shaft + wrapped leather grip + rhythmic antique-gold collar rings
    cube("halberd", [-11.4, -3.5, -3.0], [1.6, 39.0, 1.6], "wood")
    cube("halberd", [-11.6, 8.4, -3.2], [2.0, 6.6, 2.0], "grip")
    cube("halberd", [-11.9, 17.8, -3.5], [2.6, 1.4, 2.6], "gold_trim")
    cube("halberd", [-11.9, 23.8, -3.5], [2.6, 1.4, 2.6], "gold_trim")
    # Ornate forged socket head (iron core + upper/lower gold flanges + protruding emerald gem!)
    cube("halberd", [-12.1, 26.8, -3.7], [3.0, 6.6, 3.0], "iron_rivet")
    cube("halberd", [-12.6, 25.4, -4.1], [4.0, 1.6, 3.8], "gold_trim")
    cube("halberd", [-12.6, 33.2, -4.1], [4.0, 1.6, 3.8], "gold_trim")
    cube("halberd", [-11.6, 29.0, -4.4], [2.0, 2.6, 4.4], "emerald")   # radiant double-sided emerald jewel!
    # Layered 3D crown collar + TRUE 3D STEPPED-VOXEL EMERALD SPEARHEAD (zero paper card!)
    cube("halberd", [-12.2, 34.8, -3.8], [3.2, 1.8, 3.2], "gold_trim")
    cube("halberd", [-12.6, 36.4, -3.2], [4.0, 3.2, 2.0], "blade_emerald")
    cube("halberd", [-12.1, 39.4, -2.7], [3.0, 2.8, 1.2], "blade_emerald")
    cube("halberd", [-11.6, 42.0, -2.7], [2.0, 2.2, 1.0], "blade_emerald")
    cube("halberd", [-11.1, 44.0, -2.7], [1.0, 2.0, 1.0], "emerald")
    # Compact bottom gold ferrule + 3D diamond emerald pommel spike!
    cube("halberd", [-12.0, -5.0, -3.6], [2.8, 1.6, 2.8], "gold_trim")
    cube("halberd", [-12.1, -7.2, -3.0], [3.0, 2.2, 1.6], "blade_emerald")
    cube("halberd", [-11.6, -9.2, -2.7], [2.0, 2.0, 1.0], "blade_emerald")
    cube("halberd", [-11.1, -10.8, -2.7], [1.0, 1.6, 1.0], "emerald")
    # TRUE 3D STEPPED-VOXEL BEARDED CRESCENT EMERALD BATTLE-AXE (solid forged core + beveled emerald edge!)
    cube("halberd", [-14.2, 27.0, -3.3], [3.0, 6.2, 2.2], "gold_trim")      # gilded crescent mount
    cube("halberd", [-17.4, 24.4, -3.2], [4.0, 11.4, 2.0], "blade_iron")    # forged cobalt-iron axe core
    cube("halberd", [-20.8, 22.8, -2.8], [4.0, 14.6, 1.2], "blade_emerald") # main glowing emerald axe cheek
    cube("halberd", [-23.4, 24.2, -2.7], [3.0, 11.8, 1.0], "blade_emerald") # outer razor crescent curve
    cube("halberd", [-24.6, 26.2, -2.7], [1.4, 7.6, 1.0], "emerald")        # luminous honed cutting edge!
    cube("halberd", [-22.4, 20.6, -2.7], [2.8, 2.6, 1.0], "blade_emerald")  # bearded lower hook point
    cube("halberd", [-22.4, 37.0, -2.7], [2.8, 2.4, 1.0], "blade_emerald")  # upper crescent horn point
    # True 3D Rear Armor-Piercing Beak (zero flat cutout!)
    cube("halberd", [-9.2, 28.6, -3.0], [3.0, 2.4, 1.6], "gold_trim")
    cube("halberd", [-7.0, 28.0, -2.7], [2.6, 2.0, 1.0], "blade_emerald", pivot=[-8.5, 29.0, -2.2], rotation=[0, 0, -18])
    cube("halberd", [-5.2, 27.0, -2.7], [1.6, 1.4, 1.0], "emerald", pivot=[-6.0, 27.6, -2.2], rotation=[0, 0, -28])

    # ---- Left Arm (+X): Heroic slight outward stance + elbow cop + War Horn ----
    bone("arm_left", [10.0, 28.2, 0], parent="torso", rotation=[-20, 0, -18])
    cube("arm_left", [7.4, 19.6, -2.6], [5.4, 8.6, 5.4], "iron")
    cube("arm_left", [10.4, 19.0, 1.4], [3.0, 3.0, 2.0], "gold_trim")
    cube("arm_left", [7.1, 17.6, -2.9], [6.0, 2.4, 6.0], "purple_cuff")
    cube("arm_left", [7.2, 13.0, -2.8], [5.8, 4.8, 5.8], "gauntlet")
    cube("arm_left", [7.6, 10.6, -2.4], [5.0, 2.6, 5.0], "skin")

    # ---- Royal War Horn (strapped on left hip at rest, drawn to mouth in rally_roar!) ----
    bone("hip_horn", [8.0, 15.0, -1.5], parent="torso", rotation=[24, 0, -20])
    cube("hip_horn", [7.4, 12.2, -2.5], [2.2, 3.8, 2.2], "ivory")
    cube("hip_horn", [7.1, 10.4, -2.8], [2.8, 1.8, 2.8], "gold_trim")
    cube("hip_horn", [6.8, 7.6, -3.2], [3.4, 3.0, 3.4], "ivory")
    cube("hip_horn", [6.5, 6.2, -3.5], [4.0, 1.6, 4.0], "horn_gold")

    # Curved gilded Ravager-ivory War Horn held in left hand during rally_roar (hidden at rest via scale 0)
    bone("war_horn", [10.1, 11.8, -2.0], parent="arm_left", rotation=[10, 0, 0])
    cube("war_horn", [9.2, 10.8, -3.6], [1.8, 1.8, 3.2], "ivory")         # mouthpiece near fist
    cube("war_horn", [9.0, 10.6, -4.6], [2.2, 2.2, 1.2], "gold_trim")     # grip ring
    cube("war_horn", [8.7, 10.2, -7.8], [2.8, 2.8, 3.4], "ivory")         # mid curved body
    cube("war_horn", [8.5, 9.8, -8.8], [3.2, 3.2, 1.2], "emerald")        # glowing emerald band!
    cube("war_horn", [8.1, 9.2, -12.0], [4.0, 4.0, 3.4], "ivory")         # flared bell
    cube("war_horn", [7.8, 8.9, -13.2], [4.6, 4.6, 1.4], "horn_gold")     # dark hollow gold rim bell!

    geo = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.illager_king",
                "texture_width": UV_W,
                "texture_height": UV_H,
                "visible_bounds_width": 6.5,
                "visible_bounds_height": 5.5,
                "visible_bounds_offset": [0, 2.25, 0],
            },
            "bones": list(bones.values()),
        }],
    }

    def kf(v): return {"post": v, "lerp_mode": "catmullrom"}
    anims = {
        "format_version": "1.8.0",
        "animations": {
            "animation.illager_king.idle": {
                "loop": True,
                "animation_length": 3.0,
                "bones": {
                    "body": {"position": {"0.0": kf([0, 0, 0]), "1.5": kf([0, 0.6, 0]), "3.0": kf([0, 0, 0])}},
                    "cape": {"rotation": {"0.0": kf([14, 0, 0]), "1.5": kf([22, 0, 0]), "3.0": kf([14, 0, 0])}},
                    "war_banner": {"rotation": {"0.0": kf([-9, 0, -8]), "1.5": kf([-14, 0, -11]), "3.0": kf([-9, 0, -8])}},
                    "war_horn": {"scale": {"0.0": [0, 0, 0], "3.0": [0, 0, 0]}},
                    "hip_horn": {"scale": {"0.0": [1, 1, 1], "3.0": [1, 1, 1]}},
                },
            },
            "animation.illager_king.walk": {
                "loop": True,
                "animation_length": 1.0,
                "bones": {
                    "leg_right": {"rotation": {"0.0": kf([-24, 0, 0]), "0.5": kf([24, 0, 0]), "1.0": kf([-24, 0, 0])}},
                    "leg_left": {"rotation": {"0.0": kf([24, 0, 0]), "0.5": kf([-24, 0, 0]), "1.0": kf([24, 0, 0])}},
                    "arm_left": {"rotation": {"0.0": kf([16, 0, -18]), "0.5": kf([-32, 0, -18]), "1.0": kf([16, 0, -18])}},
                    "cape": {"rotation": {"0.0": kf([24, 0, 0]), "0.5": kf([32, 0, 0]), "1.0": kf([24, 0, 0])}},
                    "war_horn": {"scale": {"0.0": [0, 0, 0], "1.0": [0, 0, 0]}},
                    "hip_horn": {"scale": {"0.0": [1, 1, 1], "1.0": [1, 1, 1]}},
                },
            },
            # Overhead halberd slam: halberd rotates ry=+90° so the RAZOR EMERALD EDGE points DOWN into the ground/target!
            "animation.illager_king.halberd_slam": {
                "loop": False,
                "animation_length": 1.3,
                "bones": {
                    "body": {"rotation": {"0.0": kf([0, 0, 0]), "0.45": kf([-14, 0, 0]), "0.65": kf([20, 0, 0]), "0.9": kf([15, 0, 0]), "1.3": kf([0, 0, 0])}},
                    "arm_right": {"rotation": {"0.0": kf([-28, 0, 18]), "0.45": kf([-152, 0, 4]), "0.65": kf([-52, 0, 2]), "0.9": kf([-48, 0, 2]), "1.3": kf([-28, 0, 18])}},
                    "halberd": {"rotation": {"0.0": kf([26, 0, -10]), "0.2": kf([26, 90, 0]), "0.45": kf([82, 90, 0]), "0.65": kf([118, 90, 0]), "0.9": kf([120, 90, 0]), "1.15": kf([26, 90, 0]), "1.3": kf([26, 0, -10])}},
                    "arm_left": {"rotation": {"0.0": kf([-20, 0, -18]), "0.45": kf([-65, 0, -24]), "0.65": kf([18, 0, -18]), "1.3": kf([-20, 0, -18])}},
                    "cape": {"rotation": {"0.0": kf([14, 0, 0]), "0.65": kf([38, 0, 0]), "1.3": kf([14, 0, 0])}},
                    "war_horn": {"scale": {"0.0": [0, 0, 0], "1.3": [0, 0, 0]}},
                    "hip_horn": {"scale": {"0.0": [1, 1, 1], "1.3": [1, 1, 1]}},
                },
            },
            # 360 spinning sweep: halberd extended horizontally with razor edge leading the spin!
            "animation.illager_king.sweep_spin": {
                "loop": False,
                "animation_length": 1.1,
                "bones": {
                    "body": {"rotation": {"0.0": [0, 0, 0], "0.25": [0, -35, 0], "0.75": [0, 360, 0], "1.1": [0, 360, 0]}},
                    "arm_right": {"rotation": {"0.0": kf([-28, 0, 18]), "0.25": kf([-78, 0, 48]), "0.75": kf([-78, 0, 52]), "1.1": kf([-28, 0, 18])}},
                    "halberd": {"rotation": {"0.0": kf([26, 0, -10]), "0.25": kf([145, 90, 0]), "0.75": kf([148, 90, 0]), "1.1": kf([26, 0, -10])}},
                    "war_horn": {"scale": {"0.0": [0, 0, 0], "1.1": [0, 0, 0]}},
                    "hip_horn": {"scale": {"0.0": [1, 1, 1], "1.1": [1, 1, 1]}},
                },
            },
            # Royal Rally Roar: draws War Horn from hip to mouth, raises halberd high, blows emerald battle call!
            "animation.illager_king.rally_roar": {
                "loop": False,
                "animation_length": 1.6,
                "bones": {
                    "body": {"rotation": {"0.0": kf([0, 0, 0]), "0.35": kf([-10, 0, 0]), "1.25": kf([-8, 0, 0]), "1.6": kf([0, 0, 0])}},
                    "arm_right": {"rotation": {"0.0": kf([-28, 0, 18]), "0.35": kf([-112, 0, 26]), "1.25": kf([-112, 0, 26]), "1.6": kf([-28, 0, 18])}},
                    "halberd": {"rotation": {"0.0": kf([26, 0, -10]), "0.35": kf([92, -15, -8]), "1.25": kf([92, -15, -8]), "1.6": kf([26, 0, -10])}},
                    "arm_left": {"rotation": {"0.0": kf([-20, 0, -18]), "0.35": kf([-72, 38, -28]), "1.25": kf([-74, 38, -28]), "1.6": kf([-20, 0, -18])}},
                    "war_horn": {
                        "scale": {"0.0": [0, 0, 0], "0.15": [1, 1, 1], "1.45": [1, 1, 1], "1.6": [0, 0, 0]},
                        "rotation": {"0.0": [0, 0, 0], "0.35": [16, -54, 0], "1.25": [18, -54, 0], "1.6": [0, 0, 0]},
                    },
                    "hip_horn": {
                        "scale": {"0.0": [1, 1, 1], "0.15": [0, 0, 0], "1.45": [0, 0, 0], "1.6": [1, 1, 1]},
                    },
                },
            },
            # Leap Slam: crouch windup -> leap overhead -> edge-DOWN ground shatter!
            "animation.illager_king.leap_slam": {
                "loop": False,
                "animation_length": 1.35,
                "bones": {
                    "body": {"position": {"0.0": kf([0, 0, 0]), "0.28": kf([0, -3.5, 0]), "0.55": kf([0, 4.0, 0]), "0.85": kf([0, 0, 0]), "1.35": kf([0, 0, 0])},
                             "rotation": {"0.0": kf([0, 0, 0]), "0.28": kf([14, 0, 0]), "0.55": kf([-18, 0, 0]), "0.85": kf([26, 0, 0]), "1.35": kf([0, 0, 0])}},
                    "arm_right": {"rotation": {"0.0": kf([-28, 0, 18]), "0.28": kf([-65, 0, 12]), "0.55": kf([-165, 0, 4]), "0.85": kf([-46, 0, 2]), "1.35": kf([-28, 0, 18])}},
                    "halberd": {"rotation": {"0.0": kf([26, 0, -10]), "0.28": kf([40, 90, 0]), "0.55": kf([75, 90, 0]), "0.85": kf([120, 90, 0]), "1.35": kf([26, 0, -10])}},
                    "arm_left": {"rotation": {"0.0": kf([-20, 0, -18]), "0.28": kf([-45, 0, -28]), "0.55": kf([-135, 0, -22]), "0.85": kf([22, 0, -18]), "1.35": kf([-20, 0, -18])}},
                    "leg_right": {"rotation": {"0.0": kf([0, 0, 0]), "0.28": kf([-32, 0, 0]), "0.55": kf([28, 0, 0]), "0.85": kf([-18, 0, 0]), "1.35": kf([0, 0, 0])}},
                    "leg_left": {"rotation": {"0.0": kf([0, 0, 0]), "0.28": kf([-32, 0, 0]), "0.55": kf([-24, 0, 0]), "0.85": kf([22, 0, 0]), "1.35": kf([0, 0, 0])}},
                    "cape": {"rotation": {"0.0": kf([14, 0, 0]), "0.55": kf([46, 0, 0]), "0.85": kf([36, 0, 0]), "1.35": kf([14, 0, 0])}},
                    "war_horn": {"scale": {"0.0": [0, 0, 0], "1.35": [0, 0, 0]}},
                    "hip_horn": {"scale": {"0.0": [1, 1, 1], "1.35": [1, 1, 1]}},
                },
            },
            # Emerald Wave: halberd draws back with razor edge forward, unleashes a sweeping emerald ground wave!
            "animation.illager_king.emerald_wave": {
                "loop": False,
                "animation_length": 1.15,
                "bones": {
                    "body": {"rotation": {"0.0": kf([0, 0, 0]), "0.35": kf([0, -28, 0]), "0.60": kf([10, 26, 0]), "0.85": kf([6, 14, 0]), "1.15": kf([0, 0, 0])}},
                    "arm_right": {"rotation": {"0.0": kf([-28, 0, 18]), "0.35": kf([-95, -24, 34]), "0.60": kf([-58, 18, 2]), "0.85": kf([-54, 12, 4]), "1.15": kf([-28, 0, 18])}},
                    "halberd": {"rotation": {"0.0": kf([26, 0, -10]), "0.20": kf([55, 90, 0]), "0.35": kf([70, 90, 0]), "0.60": kf([118, 90, 0]), "0.90": kf([80, 90, 0]), "1.15": kf([26, 0, -10])}},
                    "arm_left": {"rotation": {"0.0": kf([-20, 0, -18]), "0.35": kf([-55, 0, -32]), "0.60": kf([18, 0, -22]), "1.15": kf([-20, 0, -18])}},
                    "war_horn": {"scale": {"0.0": [0, 0, 0], "1.15": [0, 0, 0]}},
                    "hip_horn": {"scale": {"0.0": [1, 1, 1], "1.15": [1, 1, 1]}},
                },
            },
        },
    }

    (RES / "geo" / "illager_king.geo.json").write_text(json.dumps(geo, indent=2), encoding="utf-8")
    (RES / "animations" / "illager_king.animation.json").write_text(json.dumps(anims, indent=2), encoding="utf-8")
    img.save(RES / "textures" / "entity" / "illager_king.png")
    glow.save(RES / "textures" / "entity" / "illager_king_glowmask.png")
    print(f"[EXPORTED] illager_king v3 box_uv={packer.y + packer.row_h}/{UV_H} png={TEX_W}x{TEX_H}")

    render_preview(geo, img, PREVIEW_PATH)


# ---- Lightweight software 3D preview renderer (exact Bedrock bone transforms + cutout alpha!) ----
def rot_xyz(p, pivot, rot_deg):
    rx, ry, rz = [math.radians(a) for a in rot_deg]
    x, y, z = p[0] - pivot[0], p[1] - pivot[1], p[2] - pivot[2]
    # Bedrock bone/cube rotation order: X, Y, Z with Blockbench signs (+rx: +Y -> -Z, +ry: +Z -> +X, +rz: +Y -> -X)
    cx, sx = math.cos(rx), math.sin(rx)
    y, z = y * cx + z * sx, -y * sx + z * cx
    cy, sy = math.cos(ry), math.sin(ry)
    x, z = x * cy + z * sy, -x * sy + z * cy
    cz, sz = math.cos(rz), math.sin(rz)
    x, y = x * cz - y * sz, x * sz + y * cz
    return (x + pivot[0], y + pivot[1], z + pivot[2])


def face_avg_color(img, uv_info):
    if uv_info["uv_size"][0] == 0 or uv_info["uv_size"][1] == 0:
        return None
    u, v = uv_info["uv"]
    sw, sh = uv_info["uv_size"]
    return img.crop((u, v, u + sw, v + sh))


def render_preview(geo, tex_img: Image.Image, out_path: Path):
    out_path.parent.mkdir(parents=True, exist_ok=True)
    bones_list = geo["minecraft:geometry"][0]["bones"]
    bmap = {b["name"]: b for b in bones_list}

    def bone_chain(bname):
        chain = []
        cur = bmap.get(bname)
        while cur:
            chain.append(cur)
            cur = bmap.get(cur.get("parent"))
        return chain  # child -> root

    quads = []
    for b in bones_list:
        if b["name"] == "war_horn":
            continue  # war_horn is hidden at rest (scale 0 in idle/walk animation)
        chain = bone_chain(b["name"])
        for c in b.get("cubes", []):
            x0, y0, z0 = c["origin"]
            w, h, d = c["size"]
            x1, y1, z1 = x0 + w, y0 + h, z0 + d
            corners_local = {
                "north": [(x0, y1, z0), (x1, y1, z0), (x1, y0, z0), (x0, y0, z0)],
                "south": [(x1, y1, z1), (x0, y1, z1), (x0, y0, z1), (x1, y0, z1)],
                "east": [(x1, y1, z0), (x1, y1, z1), (x1, y0, z1), (x1, y0, z0)],
                "west": [(x0, y1, z1), (x0, y1, z0), (x0, y0, z0), (x0, y0, z1)],
                "up": [(x0, y1, z1), (x1, y1, z1), (x1, y1, z0), (x0, y1, z0)],
                "down": [(x0, y0, z0), (x1, y0, z0), (x1, y0, z1), (x0, y0, z1)],
            }
            uv_val = c["uv"]
            if isinstance(uv_val, list):
                bf = box_faces(uv_val[0], uv_val[1], w, h, d)
                uv_map = {fn: {"uv": [bf[fn][0] * UV_SCALE, bf[fn][1] * UV_SCALE], "uv_size": [bf[fn][2] * UV_SCALE, bf[fn][3] * UV_SCALE]} for fn in bf}
            else:
                uv_map = uv_val
            for fn, pts in corners_local.items():
                crop = face_avg_color(tex_img, uv_map[fn])
                if crop is None:
                    continue
                tpts = []
                for p in pts:
                    q = p
                    if "rotation" in c:
                        q = rot_xyz(q, c.get("pivot", [0, 0, 0]), c["rotation"])
                    for anc in chain:
                        if "rotation" in anc:
                            q = rot_xyz(q, anc.get("pivot", [0, 0, 0]), anc["rotation"])
                    tpts.append(q)
                quads.append((tpts, crop, fn))

    views = [("Front", 0, 4), ("3/4 Hero", 28, 10), ("Side", 90, 4), ("Back", 180, 6)]
    cw, ch = 360, 460
    sheet = Image.new("RGBA", (cw * 4, ch), (42, 46, 56, 255))
    sdraw = ImageDraw.Draw(sheet)

    for vi, (label, yaw_deg, pitch_deg) in enumerate(views):
        yaw = math.radians(yaw_deg)
        pitch = math.radians(pitch_deg)
        cy, sy = math.cos(yaw), math.sin(yaw)
        cp, sp = math.cos(pitch), math.sin(pitch)
        ox = vi * cw + cw // 2
        oy = ch - 52
        scale = 6.2

        def proj(p):
            x, y, z = p[0], p[1], p[2]
            # Looking at front (-Z) when yaw=0
            xr = x * cy - z * sy
            zr = x * sy + z * cy
            yr = (y - 24) * cp + zr * sp
            z2 = -(y - 24) * sp + zr * cp
            return (ox + xr * scale, oy - (yr + 24) * scale, z2)

        # Sample sub-pixels per quad for clean crisp cutout alpha preview!
        pix_buf = {}  # (sx, sy) -> (z, rgba)
        for tpts, crop, fn in quads:
            p0, p1, p2, p3 = [proj(p) for p in tpts]
            # Compute simple directional shading
            ux, uy, uz = tpts[1][0] - tpts[0][0], tpts[1][1] - tpts[0][1], tpts[1][2] - tpts[0][2]
            vx, vy, vz = tpts[3][0] - tpts[0][0], tpts[3][1] - tpts[0][1], tpts[3][2] - tpts[0][2]
            nx, ny, nz = uy * vz - uz * vy, uz * vx - ux * vz, ux * vy - uy * vx
            nl = math.sqrt(nx * nx + ny * ny + nz * nz) or 1.0
            nx, ny, nz = nx / nl, ny / nl, nz / nl
            light = max(0.58, min(1.08, 0.78 + 0.25 * (ny * 0.7 - nz * 0.5 + nx * 0.25)))

            sw, sh = crop.size
            cpx = crop.load()
            min_x = int(max(vi * cw, min(p0[0], p1[0], p2[0], p3[0])))
            max_x = int(min((vi + 1) * cw - 1, max(p0[0], p1[0], p2[0], p3[0])))
            min_y = int(max(0, min(p0[1], p1[1], p2[1], p3[1])))
            max_y = int(min(ch - 1, max(p0[1], p1[1], p2[1], p3[1])))
            if max_x < min_x or max_y < min_y:
                continue

            # Rasterize via dense UV bilinear sampling (accurate for cutout blades & banner!)
            steps_u = max(sw, int(math.hypot(p1[0] - p0[0], p1[1] - p0[1])) + 2)
            steps_v = max(sh, int(math.hypot(p3[0] - p0[0], p3[1] - p0[1])) + 2)
            for iv in range(steps_v):
                tv = (iv + 0.5) / steps_v
                sy_i = min(sh - 1, int(tv * sh))
                for iu in range(steps_u):
                    tu = (iu + 0.5) / steps_u
                    sx_i = min(sw - 1, int(tu * sw))
                    col = cpx[sx_i, sy_i]
                    if col[3] < 128:
                        continue
                    px_f = (1 - tu) * (1 - tv) * p0[0] + tu * (1 - tv) * p1[0] + tu * tv * p2[0] + (1 - tu) * tv * p3[0]
                    py_f = (1 - tu) * (1 - tv) * p0[1] + tu * (1 - tv) * p1[1] + tu * tv * p2[1] + (1 - tu) * tv * p3[1]
                    pz_f = (1 - tu) * (1 - tv) * p0[2] + tu * (1 - tv) * p1[2] + tu * tv * p2[2] + (1 - tu) * tv * p3[2]
                    ix, iy = int(round(px_f)), int(round(py_f))
                    if not (vi * cw <= ix < (vi + 1) * cw and 0 <= iy < ch):
                        continue
                    prev = pix_buf.get((ix, iy))
                    if prev is None or pz_f < prev[0]:
                        pix_buf[(ix, iy)] = (
                            pz_f,
                            (min(255, int(col[0] * light)), min(255, int(col[1] * light)), min(255, int(col[2] * light)), 255),
                        )

        spix = sheet.load()
        for (ix, iy), (_, col) in pix_buf.items():
            spix[ix, iy] = col
        sdraw.text((vi * cw + 14, 12), label, fill=(235, 224, 190, 255))

    sheet.save(out_path)
    print(f"[PREVIEW] Saved {out_path}")


if __name__ == "__main__":
    build_illager_king_v2()
