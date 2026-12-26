"""Abyssal Warden v3 (深渊监守者 · Blockbench 实测旋转对齐 + 连续锋锐双骨刃 + V型重甲腹甲精修版)

Upgrades over v2 (directly fixing all 3 Blockbench screenshot defects):
  1. EXACT Blockbench / GeckoLib Bedrock Rotation Convention (verified against live trial_sentinel.geo.json):
     - Fixed Z-rotation sign in BOTH .geo.json and PIL previewer:
       x' = x*cos(rz) + y*sin(rz), y' = -x*sin(rz) + y*cos(rz)
       so preview matches real Blockbench 100%!
     - Twin 4-segment curved obsidian-ivory horns emerge cleanly from left/right helm temples,
       sweeping boldly OUTWARD and UPWARD, curling gracefully inward ONLY at the very tips (matching C1).
     - Pauldrons slope cleanly downward over shoulders; shoulder spikes point cleanly outward!
  2. Sculpted Layered V-Chevron Obsidian Abdomen & Symmetric Gothic Diamond Soul Core:
     - Eliminated narrow striped abdomen cylinder -> 2 overlapping tapered V-chevron obsidian abdominal
       armor plates with antique-gold center crest descending smoothly from cuirass to waist belt.
     - Replaced blotchy off-center chest core with a crisp, perfectly symmetric gothic diamond/spear
       luminous cyan soul core framed by angled obsidian-and-gold chest plates (opens in echo_beam).
  3. SINGLE CONTINUOUS RAZOR-SHARP TWIN FOREARM BONE-BLADES (ZERO crab-leg segments!):
     - Single sleek 3D obsidian-gold forearm mounting cradle hugging snugly onto each vambrace +
       SINGLE continuous 2x HD (512x512 alpha-cutout) curved ivory/obsidian bone-blade per arm
       using ComfyUI mat_carved_ivory_bone.png + mat_obsidian_forged_armor.png + glowing cyan rune vein.
     - Needle-sharp forward-downward blade tip & swept-back elbow point, ZERO stair-step joints, ZERO holes!
  4. Keeps all 12 exact GeckoLib 4 animations, 256x256 true Blockbench box_uv (0 OOB / 0 overlap),
     512x512 diffuse & glowmask PNGs, 32x32 abyssal_echo_heart.png icon, and item model JSONs.
"""

from __future__ import annotations

import json
import math
import random
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter
import vivid_materials
from vivid_materials import get_tile, sample, blend_rgba, scale_rgb

SCRIPT_DIR = Path(__file__).resolve().parent
ART_DIR = SCRIPT_DIR.parent
REPO_ROOT = ART_DIR.parent
RES = REPO_ROOT / "mod_project" / "src" / "main" / "resources" / "assets" / "twelvetrials"
PREVIEW_PATH = ART_DIR / "previews" / "abyssal_warden_preview.png"

# Point vivid_materials to the repo's verified ComfyUI material masters
if (ART_DIR / "materials").exists():
    vivid_materials.MAT_DIR = ART_DIR / "materials"

# Verified ComfyUI Seamless Material Masters (all QC-passed!)
MAT_OBSIDIAN = get_tile("obsidian_forged_armor", (96, 96), sat=0.62, bright=0.70, contrast=1.32)
MAT_IVORY = get_tile("carved_ivory_bone", (96, 96), sat=0.95, bright=1.06, contrast=1.08)
MAT_SCULK = get_tile("abyssal_sculk_vein", (96, 96), sat=1.20, bright=1.18, contrast=1.12)
MAT_CAPE = get_tile("obsidian_cape_cloth", (96, 96), sat=0.68, bright=0.76, contrast=1.18)
MAT_GOLD = get_tile("gold_plate_clean", (64, 64), sat=0.90, bright=0.94, contrast=1.10)

UV_W, UV_H = 256, 256
UV_SCALE = 2
TEX_W, TEX_H = UV_W * UV_SCALE, UV_H * UV_SCALE
CLEAR = (0, 0, 0, 0)
rng = random.Random(20261228)


def rgb(hex_s: str, a: int = 255) -> tuple[int, int, int, int]:
    h = hex_s.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


OBS_SHADOW = rgb("#050810")
OBS_SPEC = rgb("#6EA2DC")

GOLD_SHADOW = rgb("#52340C")
GOLD_ANTIQUE = rgb("#C6963A")
GOLD_SPEC = rgb("#FBE498")

IVORY_SHADOW = rgb("#7C6D58")
IVORY_SPEC = rgb("#FFFDF8")

CYAN_DK = rgb("#084E6B")
CYAN_MD = rgb("#1EC4F0")
CYAN_HI = rgb("#64F2FF")
CYAN_SP = rgb("#E8FFFF")


def box_faces(u: int, v: int, w: int, h: int, d: int) -> dict[str, tuple[int, int, int, int]]:
    """TRUE Blockbench-verified Minecraft Bedrock box_uv face layout."""
    return {
        "up": (u + d, v, w, d),
        "down": (u + d + w, v, w, d),
        "west": (u, v + d, d, h),
        "north": (u + d, v + d, w, h),
        "east": (u + d + w, v + d, d, h),
        "south": (u + 2 * d + w, v + d, w, h),
    }


class BoxUVAtlas:
    """Packs standard Bedrock box_uv cubes tallest-first at 2x HD pixel density with strict 0-OOB checks."""

    def __init__(self, uv_w: int, uv_h: int, scale: int = 2) -> None:
        self.uv_w = uv_w
        self.uv_h = uv_h
        self.scale = scale
        self.img = Image.new("RGBA", (uv_w * scale, uv_h * scale), CLEAR)
        self.glow = Image.new("RGBA", (uv_w * scale, uv_h * scale), CLEAR)
        self.px = self.img.load()
        self.gpx = self.glow.load()
        self.x = 1
        self.y = 1
        self.row_h = 0
        self.used_rects: list[tuple[int, int, int, int]] = []

    def alloc_box(self, w: int, h: int, d: int) -> tuple[int, int]:
        bw = 2 * (w + d)
        bh = d + h
        pad = 1
        if self.x + bw + pad > self.uv_w:
            self.x = 1
            self.y += self.row_h + pad
            self.row_h = 0
        if self.x + bw > self.uv_w or self.y + bh > self.uv_h:
            raise RuntimeError(f"UV Atlas overflow at ({self.x},{self.y}) needing {bw}x{bh} in {self.uv_w}x{self.uv_h}")
        u, v = self.x, self.y
        self.x += bw + pad
        self.row_h = max(self.row_h, bh)
        self.used_rects.append((u, v, bw, bh))
        return u, v

    def verify_bounds(self) -> None:
        for i, (u, v, bw, bh) in enumerate(self.used_rects):
            assert 0 <= u and 0 <= v and u + bw <= self.uv_w and v + bh <= self.uv_h, (
                f"UV OOB on cube {i}: ({u},{v},{bw},{bh})"
            )
        for i in range(len(self.used_rects)):
            u1, v1, w1, h1 = self.used_rects[i]
            for j in range(i + 1, len(self.used_rects)):
                u2, v2, w2, h2 = self.used_rects[j]
                if not (u1 + w1 <= u2 or u2 + w2 <= u1 or v1 + h1 <= v2 or v2 + h2 <= v1):
                    raise AssertionError(f"UV overlap between cubes {i} and {j}!")


# =============================================================================
#  COMFYUI PAINTERLY MATERIAL SAMPLERS (ZERO wireframe box borders or stripes!)
# =============================================================================
def paint_obsidian(px, u, v, w, h, top_bevel=True, seam_y=None, subtle_gold_tip=False):
    """Pure ComfyUI obsidian forged steel with smooth directional shading & cold-blue top edge catch."""
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = dx / max(1, w - 1)
            mc = sample(MAT_OBSIDIAN, dx, dy, u * 3, v * 3)
            shade = 1.18 - 0.34 * ty - 0.12 * abs(tx - 0.35)
            c = scale_rgb(mc, shade)
            if top_bevel and dy == 0:
                c = blend_rgba(c, OBS_SPEC, 0.32)
            elif dy == h - 1:
                c = blend_rgba(c, OBS_SHADOW, 0.50)
            if subtle_gold_tip and dy == h - 1 and 1 <= dx < w - 1:
                gc = sample(MAT_GOLD, dx, dy, u, v)
                c = blend_rgba(gc, GOLD_ANTIQUE, 0.35)
            if seam_y and dy in seam_y:
                c = blend_rgba(c, OBS_SHADOW, 0.65)
            elif seam_y and (dy - 1) in seam_y:
                c = blend_rgba(c, OBS_SPEC, 0.20)
            px[u + dx, v + dy] = c


def paint_abdomen_chevron(px, u, v, w, h):
    """Sculpted layered V-chevron obsidian abdominal plate with subtle antique-gold V-ridge (matches C1!)."""
    paint_obsidian(px, u, v, w, h, top_bevel=True)
    cx = (w - 1) / 2.0
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            adx = abs(dx - cx) / max(1.0, cx)  # 0 at center .. 1 at outer waist flank
            # Sculpted downward-pointing V-chevron armor plate crease (ZERO horizontal stripes!)
            v_line1 = 0.22 + 0.55 * (1.0 - adx)
            v_line2 = 0.58 + 0.38 * (1.0 - adx)
            dist1 = abs(ty - v_line1)
            dist2 = abs(ty - v_line2)
            if dist1 < 0.065 or dist2 < 0.065:
                # Subtle burnished antique-gold V-chevron filigree trim along armor overlap!
                gc = sample(MAT_GOLD, dx, dy, u, v)
                px[u + dx, v + dy] = scale_rgb(blend_rgba(gc, GOLD_ANTIQUE, 0.35), 0.92 - 0.15 * adx)
            elif (0.065 <= dist1 < 0.13 and ty > v_line1) or (0.065 <= dist2 < 0.13 and ty > v_line2):
                # Soft drop shadow underneath overlapping V-plate!
                px[u + dx, v + dy] = blend_rgba(px[u + dx, v + dy], OBS_SHADOW, 0.62)
            elif adx < 0.08 and dy > 1 and dy < h - 1:
                # Subtle central obsidian spine bevel highlight
                px[u + dx, v + dy] = blend_rgba(px[u + dx, v + dy], OBS_SPEC, 0.24)


def paint_antique_gold(px, u, v, w, h):
    """Weathered burnished antique gold directly from ComfyUI gold_plate_clean master (ONLY for trim pieces!)."""
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = dx / max(1, w - 1)
            gc = sample(MAT_GOLD, dx, dy, u * 2, v * 2)
            base = blend_rgba(gc, GOLD_ANTIQUE, 0.28)
            shade = 1.08 - 0.32 * ty - 0.10 * abs(tx - 0.32)
            c = scale_rgb(base, shade)
            if dy == 0:
                c = blend_rgba(c, GOLD_SPEC, 0.38)
            elif dy == h - 1:
                c = blend_rgba(c, GOLD_SHADOW, 0.50)
            px[u + dx, v + dy] = c


def paint_ivory_bone(px, u, v, w, h, dark_base=False):
    """Pure ComfyUI sculpted warm ivory bone with organic fibrous grain."""
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = dx / max(1, w - 1)
            bc = sample(MAT_IVORY, dx, dy, u * 2, v * 2)
            shade = 1.08 - 0.22 * ty - 0.08 * abs(tx - 0.4)
            c = scale_rgb(bc, shade)
            if dark_base and ty > 0.65:
                oc = sample(MAT_OBSIDIAN, dx, dy, u, v)
                c = blend_rgba(c, oc, ((ty - 0.65) / 0.35) * 0.68)
            elif dy == h - 1:
                c = blend_rgba(c, IVORY_SHADOW, 0.35)
            px[u + dx, v + dy] = c


def paint_horn_segment(px, u, v, w, h, ivory_ratio: float):
    """Smooth obsidian-to-ivory curved horn gradient using ComfyUI obsidian + carved ivory masters."""
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = dx / max(1, w - 1)
            oc = sample(MAT_OBSIDIAN, dx, dy, u * 2, v * 2)
            bc = sample(MAT_IVORY, dx, dy, u * 2, v * 2)
            t_iv = max(0.0, min(1.0, ivory_ratio + (0.35 - ty) * 0.45))
            c = blend_rgba(oc, bc, t_iv)
            cyl = 1.15 - 0.42 * abs(tx - 0.35)
            c = scale_rgb(c, cyl)
            px[u + dx, v + dy] = c


def paint_symmetric_soul_core(px, gpx, u, v, w, h):
    """Crisp, perfectly symmetric gothic diamond/spear luminous soul-cyan core (ZERO dark blotches!)."""
    cx, cy = (w - 1) / 2.0, (h - 1) / 2.0
    for dy in range(h):
        for dx in range(w):
            nx = abs(dx - cx) / max(1.0, cx)  # 0 at center .. 1 at edge
            ny = abs(dy - cy) / max(1.0, cy)  # 0 at center .. 1 at top/bottom
            # Gothic elongated diamond / spear-crystal contour (symmetric left-to-right & top-to-bottom!)
            diamond = nx * 1.18 + ny * 0.88
            # Sample subtle crystal shimmer symmetrically (mirror dx around center -> 100% symmetric!)
            sym_x = int(abs(dx - cx)) * 2
            sc = sample(MAT_SCULK, sym_x, dy * 2, 16, 16)
            # Clamp dark pixels out so sculk texture only adds crystalline facet sparkle, NEVER black blotches!
            sparkle = (
                max(28, min(180, sc[0])),
                max(150, min(255, sc[1])),
                max(185, min(255, sc[2])),
                255,
            )

            if diamond < 0.28 or (nx < 0.14 and ny < 0.82):
                # Blazing pure cyan-white central soul spear spine!
                c = CYAN_SP
                gc = CYAN_SP
            elif diamond < 0.62:
                # Radiant glowing crystalline cyan body
                c = blend_rgba(CYAN_HI, sparkle, 0.32)
                gc = CYAN_HI
            elif diamond < 0.82:
                # Deep vivid soul-cyan beveled edge
                c = blend_rgba(CYAN_MD, sparkle, 0.35)
                gc = (CYAN_MD[0], CYAN_MD[1], CYAN_MD[2], 210)
            elif diamond < 0.96:
                # Crisp burnished antique-gold diamond frame bezel!
                gc_gold = sample(MAT_GOLD, dx, dy, u, v)
                c = scale_rgb(blend_rgba(gc_gold, GOLD_ANTIQUE, 0.32), 1.02 - 0.20 * ny)
                gc = None
            else:
                # Deep obsidian housing surrounding the diamond bezel
                oc = sample(MAT_OBSIDIAN, dx, dy, u * 2, v * 2)
                c = scale_rgb(oc, 0.85)
                gc = None

            px[u + dx, v + dy] = c
            if gc is not None:
                gpx[u + dx, v + dy] = gc


def paint_visor_recess(px, gpx, u, v, w, h):
    """Deep shadowed eyeless gothic visor recess with crisp restrained soul-cyan winged T-slit (C1)."""
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            oc = sample(MAT_OBSIDIAN, dx, dy, u * 2, v * 2)
            c = scale_rgb(oc, 0.52 + 0.24 * (1.0 - ty))
            px[u + dx, v + dy] = c

    cx = w // 2
    bar_y = int(h * 0.34)
    for dx in range(int(w * 0.12), int(w * 0.88)):
        dist = abs(dx - cx)
        sy = bar_y - (dist // 4)
        for tdy in (0, 1):
            yy = sy + tdy
            if 1 <= yy < h - 1:
                is_hot = (tdy == 0 and dist <= w * 0.30)
                c = CYAN_SP if is_hot else (CYAN_HI if dist <= w * 0.36 else CYAN_MD)
                px[u + dx, v + yy] = c
                gpx[u + dx, v + yy] = c
    for dy in range(bar_y, int(h * 0.84)):
        ty = (dy - bar_y) / max(1.0, int(h * 0.84) - bar_y)
        c_mid = CYAN_SP if ty < 0.65 else CYAN_HI
        px[u + cx, v + dy] = c_mid
        gpx[u + cx, v + dy] = c_mid
        if cx - 1 >= 1 and cx + 1 < w - 1 and ty < 0.72:
            c_side = CYAN_HI if ty < 0.32 else CYAN_MD
            px[u + cx - 1, v + dy] = c_side
            px[u + cx + 1, v + dy] = c_side
            gpx[u + cx - 1, v + dy] = (c_side[0], c_side[1], c_side[2], 195)
            gpx[u + cx + 1, v + dy] = (c_side[0], c_side[1], c_side[2], 195)


def paint_pectoral_sculpted(px, gpx, u, v, w, h, side: str):
    """Smooth ComfyUI obsidian pectoral armor framing the symmetric cyan chest core with subtle gold curve."""
    paint_obsidian(px, u, v, w, h, top_bevel=True, seam_y=[int(h * 0.68)])
    inner_x = (w - 1) if side == "right" else 0
    step = -1 if side == "right" else 1
    # Subtle antique-gold inner gothic rim framing the central diamond soul core!
    for dy in range(1, h - 1):
        gc = sample(MAT_GOLD, inner_x, dy, u, v)
        px[u + inner_x, v + dy] = scale_rgb(blend_rgba(gc, GOLD_ANTIQUE, 0.32), 1.0 - 0.18 * (dy / max(1, h - 1)))
    # Subtle sculpted antique-gold upper collarbone curve
    for dx in range(w):
        dist_in = abs(dx - inner_x)
        gy = 1 + (dist_in // 4)
        if 0 <= gy < h - 2:
            gc = sample(MAT_GOLD, dx, gy, u, v)
            px[u + dx, v + gy] = blend_rgba(gc, GOLD_ANTIQUE, 0.30)


def paint_tabard_cutout(px, gpx, u, v, w, h):
    """ComfyUI obsidian-cloth pointed knight tabard with antique-gold hem & glowing soul-cyan rune channel."""
    cx = (w - 1) / 2.0
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = abs(dx - cx) / max(1.0, cx)
            if ty > 0.72 and tx > (1.0 - (ty - 0.72) / 0.28):
                px[u + dx, v + dy] = CLEAR
                continue
            near_v = (ty > 0.66 and tx > (1.0 - (ty - 0.66) / 0.34) - 0.14)
            if dx == 0 or dx == w - 1 or near_v:
                gc = sample(MAT_GOLD, dx, dy, u, v)
                px[u + dx, v + dy] = scale_rgb(blend_rgba(gc, GOLD_ANTIQUE, 0.30), 1.05 - 0.28 * ty)
                continue
            cc = sample(MAT_CAPE, dx, dy, u * 2, v * 2)
            fold = 0.94 + 0.14 * math.cos(tx * math.pi)
            px[u + dx, v + dy] = scale_rgb(cc, fold * (1.08 - 0.26 * ty))

    mid = w // 2
    for dy in range(int(h * 0.08), int(h * 0.84)):
        ty = (dy - int(h * 0.08)) / max(1.0, int(h * 0.76))
        if ty < 0.16:
            fork = int((0.16 - ty) * w * 0.78)
            for fx in (mid - fork, mid + fork):
                if 2 <= fx < w - 2:
                    px[u + fx, v + dy] = CYAN_HI
                    gpx[u + fx, v + dy] = (CYAN_HI[0], CYAN_HI[1], CYAN_HI[2], 210)
        px[u + mid, v + dy] = CYAN_SP if ty < 0.75 else CYAN_HI
        gpx[u + mid, v + dy] = CYAN_SP if ty < 0.75 else CYAN_HI
        if mid - 1 >= 2 and mid + 1 < w - 2 and ty < 0.80:
            c_edge = CYAN_MD
            px[u + mid - 1, v + dy] = c_edge
            px[u + mid + 1, v + dy] = c_edge
            gpx[u + mid - 1, v + dy] = (c_edge[0], c_edge[1], c_edge[2], 165)
            gpx[u + mid + 1, v + dy] = (c_edge[0], c_edge[1], c_edge[2], 165)


def paint_cape_cutout(px, u, v, w, h, edge_gold_left=False, edge_gold_right=False, seed_off=0):
    """ComfyUI woven midnight-obsidian knight cape with organic soft folds & natural tattered bottom hem."""
    tear = []
    for dx in range(w):
        nx = dx / max(1, w - 1)
        wave = 0.065 * math.sin((dx + seed_off) * 0.42) + 0.042 * math.cos((dx + seed_off) * 1.05)
        notch = 0.095 if (((dx + seed_off) // 3) % 4 == 2) else 0.0
        tear.append(0.84 + 0.05 * abs(nx - 0.5) + wave - notch)
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            if ty > tear[dx]:
                px[u + dx, v + dy] = CLEAR
                continue
            cc = sample(MAT_CAPE, dx, dy, (u + seed_off) * 2, v * 2)
            fold = 0.84 + 0.34 * (0.5 + 0.5 * math.sin((dx + seed_off) * 0.42 + ty * 1.1))
            c = scale_rgb(cc, fold * (1.12 - 0.32 * ty))
            if (edge_gold_left and dx == 0) or (edge_gold_right and dx == w - 1):
                gc = sample(MAT_GOLD, dx, dy, u, v)
                c = scale_rgb(blend_rgba(gc, GOLD_ANTIQUE, 0.35), 0.90)
            elif ty > tear[dx] - 0.06:
                c = blend_rgba(c, OBS_SHADOW, 0.65)
            px[u + dx, v + dy] = c


def paint_continuous_bone_blade(px, gpx, u, v, w, h, outer_left: bool, mirror_x: bool = False):
    """SINGLE CONTINUOUS, RAZOR-SHARP, UNBROKEN CURVED IVORY/OBSIDIAN FOREARM BONE-BLADE!

    100% continuous alpha-cutout silhouette (ZERO segmentation, ZERO crab-leg joints, ZERO holes!).
    Logical coords:
      tx in [0 .. 1]: tx=0 is OUTER razor curved ivory cutting edge; tx=1 is INNER forearm mounting spine.
      ty in [0 .. 1]: ty=0 is NEEDLE-SHARP swept-back upper elbow point;
                      ty=1 is NEEDLE-SHARP sweeping lower/forward blade point!
    Materials:
      - Sweeping razor bevel & broad blade body: ComfyUI mat_carved_ivory_bone.png
      - Forged obsidian spine housing: ComfyUI mat_obsidian_forged_armor.png
      - Delicate antique-gold filigree divider: ComfyUI mat_gold_plate_clean.png
      - Continuous glowing soul-cyan inner rune vein (glows cleanly in _glowmask.png!)
    """
    flip = (not outer_left) ^ mirror_x
    for dy in range(h):
        ty = dy / max(1, h - 1)
        # Smooth continuous crescent silhouette curves (C1-smooth, needle-sharp tips at both ends!)
        # Upper elbow spur (0.00..0.24): sweeps sharply from needle point into thick forearm housing
        # Mid forearm socket (0.24..0.52): broad curved bone belly hugging the obsidian bracket
        # Lower main scythe blade (0.52..1.00): sweeps smoothly into a long needle-sharp predatory tip!
        if ty < 0.24:
            ut = ty / 0.24  # 0 at sharp upper elbow point -> 1 at forearm socket top
            outer_edge = 0.88 - 0.72 * (ut ** 0.78)
            inner_edge = 0.92 + 0.08 * ut
            # Ensure crisp 1-2px needle point at ty -> 0
            if ut < 0.12:
                outer_edge = inner_edge - 0.05 * (ut / 0.12 + 0.4)
        elif ty < 0.50:
            mt = (ty - 0.24) / 0.26
            outer_edge = 0.16 - 0.14 * math.sin(mt * math.pi * 0.75)
            inner_edge = 1.00
        else:
            lt = (ty - 0.50) / 0.50  # 0 at widest belly -> 1 at needle-sharp lower blade tip
            # Smooth sweeping convex outer cutting arc (falchion / mantis bone-scythe!)
            outer_edge = 0.03 + 0.84 * (lt ** 1.75)
            # Smooth sweeping concave inner back edge tapering cleanly to meet outer_edge at tip!
            inner_edge = 1.00 - 0.11 * (lt ** 1.15)
            if lt > 0.72:
                tt = (lt - 0.72) / 0.28
                # Converge cleanly to a razor needle tip at (tx ~ 0.88, ty = 1.0)
                target_tip = outer_edge + 0.035 * (1.0 - tt)
                inner_edge = inner_edge * (1.0 - tt ** 1.25) + target_tip * (tt ** 1.25)

        for dx in range(w):
            tx = dx / max(1, w - 1)
            px_x = (w - 1 - dx) if flip else dx

            if tx < outer_edge or tx > inner_edge or ty < 0.01 or ty > 0.992:
                px[u + px_x, v + dy] = CLEAR
                continue

            span = max(0.05, inner_edge - outer_edge)
            rel = (tx - outer_edge) / span  # 0 at outer razor edge .. 1 at inner spine
            dist_outer = tx - outer_edge

            bc = sample(MAT_IVORY, dx * 2, dy * 2, 12, 12)
            oc = sample(MAT_OBSIDIAN, dx * 2, dy * 2, 12, 12)
            gc = sample(MAT_GOLD, dx * 2, dy * 2, 8, 8)

            # Continuous luminous cyan rune vein running smoothly along the obsidian-ivory fuller!
            vein_pos = 0.64 - 0.06 * math.sin(ty * 5.2)
            in_vein = (0.14 < ty < 0.88 and abs(rel - vein_pos) < 0.075 and span > 0.16)
            in_vein_core = (0.18 < ty < 0.84 and abs(rel - vein_pos) < 0.036 and span > 0.18)

            if dist_outer < 0.065 or (span < 0.14 and rel < 0.55):
                # Razor-sharp polished warm ivory cutting edge!
                c = blend_rgba(bc, IVORY_SPEC, 0.58)
            elif rel < 0.54:
                # Broad solid carved ivory bone blade face (100% ComfyUI fibrous bone grain!)
                bevel_shade = 1.08 - 0.20 * (rel / 0.54) - 0.08 * ty
                c = scale_rgb(bc, bevel_shade)
            elif rel < 0.60 and span > 0.18:
                # Thin refined antique-gold filigree seam separating carved bone edge from obsidian spine
                c = scale_rgb(blend_rgba(gc, GOLD_ANTIQUE, 0.30), 1.02 - 0.18 * ty)
            elif in_vein_core:
                c = CYAN_SP
                gpx[u + px_x, v + dy] = CYAN_SP
            elif in_vein:
                c = CYAN_HI
                gpx[u + px_x, v + dy] = (CYAN_HI[0], CYAN_HI[1], CYAN_HI[2], 215)
            else:
                # Glossy dark forged obsidian spine hugging the forearm bracket!
                c = scale_rgb(oc, 1.12 - 0.24 * ty)
            px[u + px_x, v + dy] = c


def paint_style(px, gpx, u, v, w, h, style: str, fn: str):
    if style == "obsidian":
        paint_obsidian(px, u, v, w, h, top_bevel=True)
    elif style == "obsidian_seam":
        paint_obsidian(px, u, v, w, h, top_bevel=True, seam_y=[h // 2])
    elif style == "abdomen_chevron":
        if fn == "north":
            paint_abdomen_chevron(px, u, v, w, h)
        else:
            paint_obsidian(px, u, v, w, h, top_bevel=True, seam_y=[h // 2])
    elif style == "obsidian_gold_hem":
        paint_obsidian(px, u, v, w, h, top_bevel=True, subtle_gold_tip=(fn in ("north", "east", "west")))
    elif style == "gold":
        paint_antique_gold(px, u, v, w, h)
    elif style == "ivory":
        paint_ivory_bone(px, u, v, w, h, dark_base=False)
    elif style == "ivory_claw":
        paint_ivory_bone(px, u, v, w, h, dark_base=True)
    elif style == "horn_base":
        paint_horn_segment(px, u, v, w, h, ivory_ratio=0.05)
    elif style == "horn_mid":
        paint_horn_segment(px, u, v, w, h, ivory_ratio=0.24)
    elif style == "horn_upper":
        paint_horn_segment(px, u, v, w, h, ivory_ratio=0.58)
    elif style == "horn_tip":
        paint_horn_segment(px, u, v, w, h, ivory_ratio=0.90)
    elif style == "soul_core":
        if fn == "north":
            paint_symmetric_soul_core(px, gpx, u, v, w, h)
        else:
            paint_obsidian(px, u, v, w, h, top_bevel=False)
    elif style == "visor":
        if fn == "north":
            paint_visor_recess(px, gpx, u, v, w, h)
        else:
            paint_obsidian(px, u, v, w, h, top_bevel=True)
    elif style == "pectoral_right":
        if fn == "north":
            paint_pectoral_sculpted(px, gpx, u, v, w, h, side="right")
        else:
            paint_obsidian(px, u, v, w, h, top_bevel=True)
    elif style == "pectoral_left":
        if fn == "north":
            paint_pectoral_sculpted(px, gpx, u, v, w, h, side="left")
        else:
            paint_obsidian(px, u, v, w, h, top_bevel=True)
    elif style == "vambrace":
        paint_obsidian(px, u, v, w, h, top_bevel=True, seam_y=[int(h * 0.55)])
        if fn in ("west", "east", "north") and w >= 6 and h >= 10:
            cx, cy = w // 2, int(h * 0.38)
            for dy in (-1, 0, 1):
                px[u + cx, v + cy + dy] = CYAN_HI if dy == 0 else CYAN_MD
                gpx[u + cx, v + cy + dy] = (CYAN_HI[0], CYAN_HI[1], CYAN_HI[2], 175)
    elif style == "bone_blade_right":
        if fn in ("north", "south"):
            paint_continuous_bone_blade(px, gpx, u, v, w, h, outer_left=True, mirror_x=(fn == "south"))
    elif style == "bone_blade_left":
        if fn in ("north", "south"):
            paint_continuous_bone_blade(px, gpx, u, v, w, h, outer_left=False, mirror_x=(fn == "south"))
    elif style == "tabard":
        if fn in ("north", "south"):
            paint_tabard_cutout(px, gpx, u, v, w, h)
    elif style == "cape_center":
        if fn in ("north", "south"):
            paint_cape_cutout(px, u, v, w, h, seed_off=0)
    elif style == "cape_right":
        if fn in ("north", "south"):
            paint_cape_cutout(px, u, v, w, h, edge_gold_left=(fn == "north"), edge_gold_right=(fn == "south"), seed_off=17)
    elif style == "cape_left":
        if fn in ("north", "south"):
            paint_cape_cutout(px, u, v, w, h, edge_gold_right=(fn == "north"), edge_gold_left=(fn == "south"), seed_off=33)
    elif style == "belt_buckle":
        paint_antique_gold(px, u, v, w, h)
        if fn == "north" and w >= 6 and h >= 6:
            cx, cy = w // 2, h // 2
            for dy in range(-2, 3):
                for dx in range(-2, 3):
                    if abs(dx) + abs(dy) <= 2:
                        c = CYAN_SP if (dx == 0 and dy == 0) else CYAN_HI
                        px[u + cx + dx, v + cy + dy] = c
                        gpx[u + cx + dx, v + cy + dy] = (c[0], c[1], c[2], 220)


CUTOUT_STYLES = {"tabard", "cape_center", "cape_right", "cape_left", "bone_blade_right", "bone_blade_left"}
SHAREABLE_STYLES = {"obsidian", "obsidian_seam", "gold", "ivory", "ivory_claw", "horn_base", "horn_mid", "horn_upper", "horn_tip"}


def build_abyssal_warden():
    atlas = BoxUVAtlas(UV_W, UV_H, UV_SCALE)
    bones: dict[str, dict] = {}
    pending_cubes: list[tuple[str, dict, str]] = []

    def add_bone(name: str, pivot: list[float], parent: str | None = None, rotation: list[float] | None = None):
        b: dict = {"name": name, "pivot": [round(float(x), 3) for x in pivot], "cubes": []}
        if parent:
            b["parent"] = parent
        if rotation:
            b["rotation"] = [round(float(x), 3) for x in rotation]
        bones[name] = b
        return name

    def add_cube(bname: str, origin: list[float], size: list[int | float], style: str,
                 pivot: list[float] | None = None, rotation: list[float] | None = None):
        w = max(1, int(round(size[0])))
        h = max(1, int(round(size[1])))
        d = max(1, int(round(size[2])))
        c: dict = {
            "origin": [round(float(x), 3) for x in origin],
            "size": [w, h, d],
            "uv": [0, 0],
        }
        if pivot is not None:
            c["pivot"] = [round(float(x), 3) for x in pivot]
        if rotation is not None:
            c["rotation"] = [round(float(x), 3) for x in rotation]
        bones[bname]["cubes"].append(c)
        pending_cubes.append((bname, c, style))

    # =========================================================================
    #  ABYSSAL WARDEN v3 — REAL BLOCKBENCH VERIFIED ROTATIONS!
    #  Coord space: Facing -Z, -X = RIGHT (sx=-1), +X = LEFT (sx=+1), +Y = UP
    #  EXACT Blockbench/Bedrock rotation signs (verified vs trial_sentinel.geo.json):
    #    +rx : +Y -> -Z,  -Y -> +Z (cape drape backward = +rx; arm forward = -rx)
    #    +ry : +Z -> +X,  +X -> -Z
    #    +rz : +Y -> +X,  -Y -> -X (UPWARD horn outward = sx*angle; DOWNWARD limb outward = -sx*angle)
    # =========================================================================
    add_bone("root", [0, 0, 0])
    add_bone("body", [0, 23, 0], parent="root")

    # ---- Sculpted Tapered Armored Legs (subtle heroic stance, angled knee guards & sloped sabatons) ----
    for side, sx in (("right", -1), ("left", 1)):
        # Downward leg outward = -sx * 3.0 (+3° on right -X, -3° on left +X)
        leg = add_bone(f"leg_{side}", [sx * 5.0, 23.0, 0], parent="body", rotation=[0, 0, -sx * 3.0])
        cx = sx * 5.0
        add_cube(leg, [cx - 3.0, 12.2, -3.5], [6, 11, 7], "obsidian_seam")
        # Outer angled thigh flare plate (hanging down from hip -> outward = -sx * 7)
        ox = (cx - 3.6) if sx < 0 else (cx + 1.6)
        add_cube(leg, [ox, 13.0, -3.0], [2, 9, 6], "obsidian", pivot=[cx + sx * 3.0, 22.0, 0], rotation=[0, 0, -sx * 7])
        # Sleek angled pointed gothic knee cop + gold vertical knee crest
        add_cube(leg, [cx - 2.5, 9.6, -4.6], [5, 5, 2], "obsidian", pivot=[cx, 12.0, -3.5], rotation=[-14, 0, 0])
        add_cube(leg, [cx - 1.0, 10.0, -5.2], [2, 4, 1], "gold", pivot=[cx, 12.0, -3.5], rotation=[-14, 0, 0])
        # Tapered sculpted greave
        add_cube(leg, [cx - 2.5, 4.2, -3.0], [5, 8, 6], "obsidian_seam")
        add_cube(leg, [cx - 1.0, 4.6, -3.5], [2, 6, 1], "gold")
        # Heavy sloped armored sabaton + angled gold toe beak
        add_cube(leg, [cx - 3.0, 0.0, -4.4], [6, 5, 8], "obsidian")
        add_cube(leg, [cx - 2.0, 0.2, -5.8], [4, 3, 3], "obsidian", pivot=[cx, 1.5, -4.2], rotation=[14, 0, 0])
        add_cube(leg, [cx - 1.0, 0.4, -6.2], [2, 2, 2], "gold", pivot=[cx, 1.5, -4.2], rotation=[14, 0, 0])

    # ---- Heroic V-Tapered Cuirass, Layered V-Chevron Obsidian Abdomen & Symmetric Diamond Soul Core ----
    add_bone("torso", [0, 23, 0], parent="body")
    # 2-tier overlapping sculpted V-chevron obsidian abdominal armor (ZERO horizontal stripes / vacuum tube!)
    add_cube("torso", [-6.5, 21.6, -4.3], [13, 5, 9], "abdomen_chevron")
    add_cube("torso", [-7.5, 25.8, -4.6], [15, 6, 9], "abdomen_chevron")
    # Sculpted 3D antique-gold Gothic V-sternum bridge seamlessly linking chest down to waist belt!
    add_cube("torso", [-1.5, 24.4, -5.2], [3, 6, 1], "gold", pivot=[0, 27.5, -4.8], rotation=[-6, 0, 0])
    # Broad heavy upper thoracic cuirass core
    add_cube("torso", [-8.5, 30.8, -4.8], [17, 11, 10], "obsidian_seam")
    # Crisp, PERFECTLY SYMMETRIC Gothic Diamond/Spear Luminous Cyan Soul Core (exposed wide in echo_beam!)
    add_cube("torso", [-3.5, 31.2, -5.3], [7, 10, 2], "soul_core")

    # Sculpted ANGLED Splitable Pectoral Armor Plates framing the symmetric diamond soul core!
    # Right plate (-X, inner edge at +X rel to pivot): +ry swings inner edge forward (-Z); -rz slopes top edge slightly!
    add_bone("chest_plate_right", [-8.2, 36.2, -5.0], parent="torso", rotation=[6, 10, -4])
    add_cube("chest_plate_right", [-8.6, 30.8, -6.1], [7, 11, 2], "pectoral_right")
    add_cube("chest_plate_right", [-2.4, 31.4, -6.3], [1, 7, 1], "gold", pivot=[-1.8, 35.0, -5.8], rotation=[0, 0, -12])

    add_bone("chest_plate_left", [8.2, 36.2, -5.0], parent="torso", rotation=[6, -10, 4])
    add_cube("chest_plate_left", [1.6, 30.8, -6.1], [7, 11, 2], "pectoral_left")
    add_cube("chest_plate_left", [1.4, 31.4, -6.3], [1, 7, 1], "gold", pivot=[1.8, 35.0, -5.8], rotation=[0, 0, 12])

    # Sculpted Angled Gorget Collar & Antique-Gold Cloak Clasps
    add_cube("torso", [-6.0, 41.4, -4.6], [12, 3, 9], "obsidian", pivot=[0, 42.5, 0], rotation=[8, 0, 0])
    add_cube("torso", [-5.6, 40.6, -5.5], [2, 2, 2], "gold", pivot=[-4.6, 41.6, -4.5], rotation=[10, 12, 0])
    add_cube("torso", [3.6, 40.6, -5.5], [2, 2, 2], "gold", pivot=[4.6, 41.6, -4.5], rotation=[10, -12, 0])

    # Heavy Armored Waist Belt + Pointed Diamond Antique-Gold / Cyan Buckle
    add_cube("torso", [-7.4, 20.0, -4.8], [15, 3, 10], "obsidian_gold_hem")
    add_cube("torso", [-2.5, 18.6, -5.7], [5, 5, 2], "belt_buckle", pivot=[0, 21.0, -4.8], rotation=[-8, 0, 0])

    # Splayed Layered Overlapping Hip Tassets (hanging DOWN -> outward = -sx * angle!)
    for side, sx in (("right", -1), ("left", 1)):
        tb = add_bone(f"tasset_{side}", [sx * 7.2, 21.6, 0], parent="torso", rotation=[0, 0, -sx * 18])
        tx = -9.0 if sx < 0 else 7.0
        add_cube(tb, [tx, 14.8, -4.0], [2, 7, 8], "obsidian_gold_hem")
        add_cube(tb, [tx - sx * 0.4, 10.2, -3.5], [2, 6, 7], "obsidian_gold_hem", pivot=[sx * 8.0, 15.6, 0], rotation=[0, 0, -sx * 10])
        # Front angled thigh faulds framing the pointed tabard
        fx = -7.2 if sx < 0 else 3.2
        add_cube("torso", [fx, 13.0, -5.0], [4, 8, 1], "obsidian_gold_hem", pivot=[sx * 5.2, 20.8, -4.8], rotation=[-10, sx * 10, -sx * 8])

    # Long Pointed Obsidian-Cloth Front Tabard with Glowing Soul-Cyan Rune Channel
    add_bone("tabard", [0, 20.6, -5.3], parent="torso", rotation=[-7, 0, 0])
    add_cube("tabard", [-3.5, 4.0, -5.7], [7, 17, 1], "tabard")

    # ---- 3-Panel Curved Flowing Tattered Obsidian Knight Cape ----
    add_bone("cape", [0, 42.0, 4.8], parent="torso", rotation=[14, 0, 0])
    add_cube("cape", [-7.0, 5.5, 4.8], [14, 37, 1], "cape_center")
    # Side cape wings angled gently backward & outward (hanging down -> outward flare = -sx * 5!)
    add_cube("cape", [-13.4, 7.0, 4.8], [7, 35, 1], "cape_right", pivot=[-7.0, 42.0, 5.0], rotation=[4, -20, 5])
    add_cube("cape", [6.4, 7.0, 4.8], [7, 35, 1], "cape_left", pivot=[7.0, 42.0, 5.0], rotation=[4, 20, -5])

    # ---- Sculpted Layered Overhanging Horned Knight Pauldrons (VERIFIED REAL BLOCKBENCH Z-SIGNS!) ----
    for side, sx in (("right", -1), ("left", 1)):
        # Pauldron extends outward along sx*X -> to slope DOWNWARD over shoulder, rz = sx * 20 (-20° R, +20° L)!
        pb = add_bone(f"pauldron_{side}", [sx * 9.8, 41.0, 0], parent="torso", rotation=[0, 0, sx * 20])
        px0 = -17.0 if sx < 0 else 8.0
        add_cube(pb, [px0, 36.8, -5.0], [9, 5, 10], "obsidian_gold_hem")
        # Sculpted antique-gold crest ridge sweeping across top of pauldron
        px_g = -15.5 if sx < 0 else 9.5
        add_cube(pb, [px_g, 41.2, -4.5], [6, 2, 9], "gold")
        # Lower layered angled deltoid lame sloping further down over upper arm (rz = sx * 16!)
        px1 = -18.2 if sx < 0 else 12.2
        add_cube(pb, [px1, 33.0, -4.4], [6, 5, 9], "obsidian_gold_hem", pivot=[sx * 14.5, 37.2, 0], rotation=[0, 0, sx * 16])
        # SEAMLESS 2-segment chained upward-swept carved ivory shoulder horn pointing CLEANLY OUTWARD (rz = sx * 24!)
        sh1 = add_bone(f"sh_horn_{side}_1", [sx * 14.0, 41.5, -1.0], parent=pb, rotation=[-12, 0, sx * 22])
        hx1 = -15.0 if sx < 0 else 13.0
        add_cube(sh1, [hx1, 40.8, -2.0], [2, 4, 2], "horn_mid")
        sh2 = add_bone(f"sh_horn_{side}_2", [sx * 14.0, 44.2, -1.0], parent=sh1, rotation=[-8, 0, -sx * 14])
        hx2 = -14.5 if sx < 0 else 13.5
        add_cube(sh2, [hx2, 43.6, -1.5], [1, 4, 1], "ivory")
        # Secondary outer antique-gold shoulder fin pointing cleanly OUTWARD (rz = sx * 34!)
        hx3 = -17.4 if sx < 0 else 15.4
        add_cube(pb, [hx3, 39.2, 1.4], [2, 4, 2], "gold", pivot=[sx * 16.4, 39.4, 2.4], rotation=[16, 0, sx * 34])

    # ---- Sculpted Gothic Visor Helm (recessed winged cyan T-visor, angled cheek guards & VERIFIED HORNS!) ----
    add_bone("head", [0, 44.0, 0], parent="torso")
    add_cube("head", [-4.0, 44.0, -4.6], [8, 10, 9], "visor")
    # Overhanging angled brow hood with subtle antique-gold lower trim
    add_cube("head", [-4.8, 51.6, -5.6], [10, 3, 10], "obsidian_gold_hem", pivot=[0, 52.8, -0.5], rotation=[12, 0, 0])
    # Angled tapered left & right gothic cheek-guards framing recessed visor into a sleek V!
    # Cheek guard hanging down from brow: slight inward taper at chin = sx * 5!
    add_cube("head", [-5.2, 43.8, -5.2], [2, 9, 9], "obsidian_gold_hem", pivot=[-4.2, 48.3, -0.5], rotation=[0, -14, -5])
    add_cube("head", [3.2, 43.8, -5.2], [2, 9, 9], "obsidian_gold_hem", pivot=[4.2, 48.3, -0.5], rotation=[0, 14, 5])
    # Sloped antique-gold dorsal crown crest sweeping front-to-back across skull
    add_cube("head", [-1.0, 53.4, -5.4], [2, 3, 7], "gold", pivot=[0, 53.8, -2.0], rotation=[-14, 0, 0])
    add_cube("head", [-1.0, 53.4, 0.2], [2, 3, 6], "gold", pivot=[0, 53.8, 2.5], rotation=[16, 0, 0])
    add_cube("head", [-4.4, 44.6, 2.6], [9, 9, 3], "obsidian", pivot=[0, 48.8, 4.0], rotation=[-8, 0, 0])

    # SEAMLESS 4-SEGMENT CURVED OBSIDIAN-IVORY HORNS (REAL BLOCKBENCH VERIFIED Z-SIGNS!)
    # Exact rule: +rz tilts +Y -> +X (left outward), -rz tilts +Y -> -X (right outward)!
    # So seg1 uses rz = sx * 64 (-64° Right outward, +64° Left outward);
    # seg2..seg4 add -sx * (28, 36, 24) -> sweeping boldly OUTWARD, rising UPWARD, curling gently INWARD ONLY at tips!
    for side, sx in (("right", -1), ("left", 1)):
        h1 = add_bone(f"horn_{side}_1", [sx * 4.5, 51.4, -0.6], parent="head", rotation=[-6, 0, sx * 64])
        add_cube(h1, [sx * 4.5 - 1.5, 50.6, -2.1], [3, 2, 3], "gold")
        add_cube(h1, [sx * 4.5 - 1.5, 52.0, -2.1], [3, 4, 3], "horn_base")

        h2 = add_bone(f"horn_{side}_2", [sx * 4.5, 55.3, -0.6], parent=h1, rotation=[-4, 0, -sx * 28])
        add_cube(h2, [sx * 4.5 - 1.5, 54.6, -2.1], [3, 5, 3], "horn_mid")

        h3 = add_bone(f"horn_{side}_3", [sx * 4.5, 59.0, -0.6], parent=h2, rotation=[4, 0, -sx * 36])
        add_cube(h3, [sx * 4.5 - 1.0, 58.4, -1.6], [2, 5, 2], "horn_upper")

        h4 = add_bone(f"horn_{side}_4", [sx * 4.5, 62.8, -0.6], parent=h3, rotation=[6, 0, -sx * 24])
        add_cube(h4, [sx * 4.5 - 0.5, 62.2, -1.1], [1, 4, 1], "horn_tip")

    # ---- Articulated Arms, Curled 3D Gauntlets & SINGLE CONTINUOUS RAZOR-SHARP FOREARM BONE-BLADES ----
    for side, sx in (("right", -1), ("left", 1)):
        # Hanging downward arm: outward = -sx * 14 (+14° Right, -14° Left — matches trial_sentinel.geo.json!)
        arm = add_bone(f"arm_{side}", [sx * 12.2, 39.2, 0], parent="torso", rotation=[-12, -sx * 6, -sx * 14])
        ax = -15.4 if sx < 0 else 9.0
        add_cube(arm, [ax, 29.8, -3.0], [6, 10, 6], "obsidian_seam")
        # Angled sculpted antique-gold elbow cop
        ex = -16.4 if sx < 0 else 13.4
        add_cube(arm, [ex, 28.6, -1.5], [3, 4, 4], "gold", pivot=[sx * 14.8, 30.5, 0.5], rotation=[14, 0, sx * 14])

        # Articulated Forearm (bent slightly forward & slightly inward for commanding predator stance)
        forearm = add_bone(f"forearm_{side}", [sx * 12.2, 30.0, 0], parent=arm, rotation=[-20, sx * 6, sx * 7])
        add_cube(forearm, [ax - sx * 0.2, 19.6, -3.2], [6, 11, 6], "vambrace")
        add_cube(forearm, [ax - sx * 0.4, 18.8, -3.6], [7, 2, 7], "gold")

        # Naturally Curled 3D Armored Gauntlet Hand (curling inward toward palm = sx * 14!)
        hx = -14.8 if sx < 0 else 9.8
        add_cube(forearm, [hx, 15.2, -2.6], [5, 4, 5], "obsidian")
        add_cube(forearm, [hx + (0.2 if sx < 0 else 0.8), 11.8, -2.8], [4, 4, 3], "obsidian",
                 pivot=[sx * 12.2, 15.4, -1.2], rotation=[-28, 0, sx * 14])
        add_cube(forearm, [hx + (0.5 if sx < 0 else 1.5), 10.6, -3.2], [3, 2, 2], "ivory_claw",
                 pivot=[sx * 12.2, 15.4, -1.2], rotation=[-36, 0, sx * 16])
        tx_th = -10.8 if sx < 0 else 8.8
        add_cube(forearm, [tx_th, 13.0, -3.6], [2, 3, 2], "obsidian",
                 pivot=[sx * 10.0, 15.6, -2.2], rotation=[-24, -sx * 24, -sx * 18])

        # =====================================================================
        #  SINGLE CONTINUOUS RAZOR-SHARP CURVED FOREARM BONE-BLADE (ZERO segments!)
        #  Sleek 3D obsidian-gold forearm cradle hugging vambrace snugly +
        #  SINGLE unbroken 2x HD curved carved-ivory bone-blade with cyan vein!
        # =====================================================================
        bp_x = sx * 15.2
        # Slightly canted forward-outward (ry = -sx*22 sweeps outer cutting edge cleanly forward-outward!)
        blade = add_bone(f"blade_{side}", [bp_x, 24.8, -0.4], parent=forearm, rotation=[6, -sx * 22, -sx * 6])

        # Single solid 3D obsidian-gold forearm cradle & spine hugging vambrace with ZERO gap!
        cx_m = -17.2 if sx < 0 else 14.2
        add_cube(blade, [cx_m, 19.2, -1.8], [3, 12, 3], "obsidian")
        add_cube(blade, [cx_m - (0.3 if sx < 0 else -0.3), 28.6, -2.2], [3, 2, 4], "gold")
        add_cube(blade, [cx_m - (0.3 if sx < 0 else -0.3), 19.4, -2.2], [3, 2, 4], "gold")

        # SINGLE CONTINUOUS UNBROKEN 2x HD CURVED IVORY BONE-BLADE (13 wide x 32 tall x 1 thin!)
        # Anchored 1.5 px INSIDE the obsidian cradle so it joins seamlessly with ZERO floating gap!
        bx = -28.8 if sx < 0 else 15.8
        add_cube(blade, [bx, 3.6, -0.7], [13, 32, 1], f"bone_blade_{side}")

    # ---- Sort Cubes Tallest-First & Pack with UV Reuse for Identical Trim/Horn Cubes ----
    pending_cubes.sort(key=lambda item: -(item[1]["size"][1] + item[1]["size"][2]))
    uv_cache: dict[tuple, tuple[int, int]] = {}
    unique_packed = 0
    for _bname, c, style in pending_cubes:
        w, h, d = c["size"]
        ckey = (w, h, d, style) if style in SHAREABLE_STYLES else None
        if ckey is not None and ckey in uv_cache:
            c["uv"] = list(uv_cache[ckey])
            continue

        u, v = atlas.alloc_box(w, h, d)
        unique_packed += 1
        if ckey is not None:
            uv_cache[ckey] = (u, v)
        c["uv"] = [u, v]
        faces = box_faces(u, v, w, h, d)
        for fn, (fx, fy, fw, fh) in faces.items():
            if style in CUTOUT_STYLES and fn not in ("north", "south"):
                continue
            paint_style(
                atlas.px,
                atlas.gpx,
                fx * UV_SCALE,
                fy * UV_SCALE,
                fw * UV_SCALE,
                fh * UV_SCALE,
                style,
                fn,
            )

    atlas.verify_bounds()

    geo = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.abyssal_warden",
                "texture_width": UV_W,
                "texture_height": UV_H,
                "visible_bounds_width": 6.8,
                "visible_bounds_height": 5.4,
                "visible_bounds_offset": [0, 2.2, 0],
            },
            "bones": list(bones.values()),
        }],
    }

    # =========================================================================
    #  ALL 12 GECKOLIB 4 ANIMATIONS (additive deltas relative to bind pose!)
    # =========================================================================
    def kf(vals: dict[str, list[float]]):
        return {t: {"post": v, "lerp_mode": "catmullrom"} for t, v in vals.items()}

    animations = {
        "format_version": "1.8.0",
        "animations": {
            "animation.abyssal_warden.idle": {
                "loop": True,
                "animation_length": 3.0,
                "bones": {
                    "body": {"position": kf({"0.0": [0, 0, 0], "1.5": [0, 0.7, 0], "3.0": [0, 0, 0]})},
                    "torso": {"rotation": kf({"0.0": [2, 0, 0], "1.5": [-2, 0, 0], "3.0": [2, 0, 0]})},
                    "head": {"rotation": kf({"0.0": [3, 0, 0], "0.8": [2, 5, 0], "1.6": [-2, 0, 0], "2.3": [2, -5, 0], "3.0": [3, 0, 0]})},
                    "arm_right": {"rotation": kf({"0.0": [0, 0, 0], "1.5": [-4, 0, 3], "3.0": [0, 0, 0]})},
                    "arm_left": {"rotation": kf({"0.0": [0, 0, 0], "1.5": [-4, 0, -3], "3.0": [0, 0, 0]})},
                    "forearm_right": {"rotation": kf({"0.0": [0, 0, 0], "1.5": [-5, 0, 0], "3.0": [0, 0, 0]})},
                    "forearm_left": {"rotation": kf({"0.0": [0, 0, 0], "1.5": [-5, 0, 0], "3.0": [0, 0, 0]})},
                    "cape": {"rotation": kf({"0.0": [0, 0, 0], "1.5": [7, 0, 0], "3.0": [0, 0, 0]})},
                    "tabard": {"rotation": kf({"0.0": [0, 0, 0], "1.5": [-3, 0, 0], "3.0": [0, 0, 0]})},
                },
            },
            "animation.abyssal_warden.walk": {
                "loop": True,
                "animation_length": 1.1,
                "bones": {
                    "body": {
                        "position": kf({"0.0": [0, 0, 0], "0.275": [0, 1.1, 0], "0.55": [0, 0, 0], "0.825": [0, 1.1, 0], "1.1": [0, 0, 0]}),
                        "rotation": kf({"0.0": [5, -3, -2], "0.55": [5, 3, 2], "1.1": [5, -3, -2]}),
                    },
                    "leg_right": {"rotation": kf({"0.0": [-24, 0, 0], "0.55": [24, 0, 0], "1.1": [-24, 0, 0]})},
                    "leg_left": {"rotation": kf({"0.0": [24, 0, 0], "0.55": [-24, 0, 0], "1.1": [24, 0, 0]})},
                    "arm_right": {"rotation": kf({"0.0": [18, 0, 4], "0.55": [-22, 0, 4], "1.1": [18, 0, 4]})},
                    "arm_left": {"rotation": kf({"0.0": [-22, 0, -4], "0.55": [18, 0, -4], "1.1": [-22, 0, -4]})},
                    "forearm_right": {"rotation": kf({"0.0": [-6, 0, 0], "0.55": [-16, 0, 0], "1.1": [-6, 0, 0]})},
                    "forearm_left": {"rotation": kf({"0.0": [-16, 0, 0], "0.55": [-6, 0, 0], "1.1": [-16, 0, 0]})},
                    "cape": {"rotation": kf({"0.0": [12, 0, 0], "0.275": [18, 0, 0], "0.55": [12, 0, 0], "0.825": [18, 0, 0], "1.1": [12, 0, 0]})},
                    "tabard": {"rotation": kf({"0.0": [-8, 0, 0], "0.55": [-14, 0, 0], "1.1": [-8, 0, 0]})},
                },
            },
            "animation.abyssal_warden.blade_cross_slash": {
                "loop": False,
                "animation_length": 1.45,
                "bones": {
                    "torso": {"rotation": kf({
                        "0.0": [0, 0, 0], "0.20": [-8, -28, 0], "0.36": [12, 26, 0],
                        "0.56": [-6, 28, 0], "0.72": [12, -26, 0],
                        "0.94": [-14, 0, 0], "1.12": [22, 0, 0], "1.45": [0, 0, 0],
                    })},
                    "arm_right": {"rotation": kf({
                        "0.0": [0, 0, 0], "0.20": [-105, -24, 34], "0.36": [-32, 34, -22],
                        "0.56": [-18, -10, 20], "0.72": [-18, -10, 20],
                        "0.94": [-96, -32, 46], "1.12": [-48, 42, -32], "1.45": [0, 0, 0],
                    })},
                    "forearm_right": {"rotation": kf({
                        "0.0": [0, 0, 0], "0.20": [-24, 0, 0], "0.36": [-12, 20, -14],
                        "0.94": [-26, 0, 8], "1.12": [-24, 24, -16], "1.45": [0, 0, 0],
                    })},
                    "arm_left": {"rotation": kf({
                        "0.0": [0, 0, 0], "0.36": [-18, 10, -20],
                        "0.56": [-105, 24, -34], "0.72": [-32, -34, 22],
                        "0.94": [-96, 32, -46], "1.12": [-48, -42, 32], "1.45": [0, 0, 0],
                    })},
                    "forearm_left": {"rotation": kf({
                        "0.0": [0, 0, 0], "0.56": [-24, 0, 0], "0.72": [-12, -20, 14],
                        "0.94": [-26, 0, -8], "1.12": [-24, -24, 16], "1.45": [0, 0, 0],
                    })},
                    "cape": {"rotation": kf({"0.0": [0, 0, 0], "0.36": [26, 0, 0], "0.72": [28, 0, 0], "1.12": [38, 0, 0], "1.45": [0, 0, 0]})},
                },
            },
            "animation.abyssal_warden.claw_slam": {
                "loop": False,
                "animation_length": 1.25,
                "bones": {
                    "body": {"position": kf({"0.0": [0, 0, 0], "0.42": [0, 3.0, 0], "0.62": [0, -3.5, 0], "0.88": [0, -2.5, 0], "1.25": [0, 0, 0]})},
                    "torso": {"rotation": kf({"0.0": [0, 0, 0], "0.42": [-18, 0, 0], "0.62": [32, 0, 0], "0.88": [28, 0, 0], "1.25": [0, 0, 0]})},
                    "head": {"rotation": kf({"0.0": [0, 0, 0], "0.42": [-20, 0, 0], "0.62": [14, 0, 0], "1.25": [0, 0, 0]})},
                    "arm_right": {"rotation": kf({"0.0": [0, 0, 0], "0.42": [-152, 0, 16], "0.62": [-44, 12, 8], "0.88": [-44, 12, 8], "1.25": [0, 0, 0]})},
                    "arm_left": {"rotation": kf({"0.0": [0, 0, 0], "0.42": [-152, 0, -16], "0.62": [-44, -12, -8], "0.88": [-44, -12, -8], "1.25": [0, 0, 0]})},
                    "forearm_right": {"rotation": kf({"0.0": [0, 0, 0], "0.42": [-18, 0, 0], "0.62": [10, 0, 0], "1.25": [0, 0, 0]})},
                    "forearm_left": {"rotation": kf({"0.0": [0, 0, 0], "0.42": [-18, 0, 0], "0.62": [10, 0, 0], "1.25": [0, 0, 0]})},
                    "cape": {"rotation": kf({"0.0": [0, 0, 0], "0.42": [14, 0, 0], "0.62": [48, 0, 0], "1.25": [0, 0, 0]})},
                },
            },
            "animation.abyssal_warden.blind_dash": {
                "loop": False,
                "animation_length": 1.2,
                "bones": {
                    "body": {"position": kf({"0.0": [0, 0, 0], "0.22": [0, -3.5, 0], "0.88": [0, -2.5, 0], "1.2": [0, 0, 0]})},
                    "torso": {"rotation": kf({"0.0": [0, 0, 0], "0.22": [34, 0, 0], "0.88": [38, 0, 0], "1.2": [0, 0, 0]})},
                    "head": {"rotation": kf({"0.0": [0, 0, 0], "0.22": [-26, 0, 0], "0.88": [-28, 0, 0], "1.2": [0, 0, 0]})},
                    "arm_right": {"rotation": kf({"0.0": [0, 0, 0], "0.22": [48, -14, 24], "0.88": [54, -18, 28], "1.2": [0, 0, 0]})},
                    "arm_left": {"rotation": kf({"0.0": [0, 0, 0], "0.22": [48, 14, -24], "0.88": [54, 18, -28], "1.2": [0, 0, 0]})},
                    "forearm_right": {"rotation": kf({"0.0": [0, 0, 0], "0.22": [18, 0, 8], "0.88": [20, 0, 8], "1.2": [0, 0, 0]})},
                    "forearm_left": {"rotation": kf({"0.0": [0, 0, 0], "0.22": [18, 0, -8], "0.88": [20, 0, -8], "1.2": [0, 0, 0]})},
                    "leg_right": {"rotation": kf({"0.0": [0, 0, 0], "0.22": [28, 0, 0], "0.55": [-30, 0, 0], "0.88": [28, 0, 0], "1.2": [0, 0, 0]})},
                    "leg_left": {"rotation": kf({"0.0": [0, 0, 0], "0.22": [-28, 0, 0], "0.55": [30, 0, 0], "0.88": [-28, 0, 0], "1.2": [0, 0, 0]})},
                    "cape": {"rotation": kf({"0.0": [0, 0, 0], "0.22": [52, 0, 0], "0.88": [58, 0, 0], "1.2": [0, 0, 0]})},
                },
            },
            "animation.abyssal_warden.echo_beam": {
                "loop": False,
                "animation_length": 2.2,
                "bones": {
                    "body": {"position": kf({"0.0": [0, 0, 0], "0.35": [0, -3.5, 0], "1.75": [0, -3.5, 0], "2.2": [0, 0, 0]})},
                    "torso": {"rotation": kf({"0.0": [0, 0, 0], "0.35": [14, 0, 0], "1.25": [-10, 0, 0], "1.75": [-8, 0, 0], "2.2": [0, 0, 0]})},
                    "head": {"rotation": kf({"0.0": [0, 0, 0], "0.35": [12, 0, 0], "1.25": [-24, 0, 0], "1.75": [-22, 0, 0], "2.2": [0, 0, 0]})},
                    "chest_plate_right": {"rotation": kf({"0.0": [0, 0, 0], "0.45": [0, 56, -6], "1.75": [0, 62, -8], "2.1": [0, 0, 0], "2.2": [0, 0, 0]})},
                    "chest_plate_left": {"rotation": kf({"0.0": [0, 0, 0], "0.45": [0, -56, 6], "1.75": [0, -62, 8], "2.1": [0, 0, 0], "2.2": [0, 0, 0]})},
                    "arm_right": {"rotation": kf({"0.0": [0, 0, 0], "0.35": [-14, -10, 22], "1.25": [-6, -12, 26], "1.75": [-6, -12, 26], "2.2": [0, 0, 0]})},
                    "arm_left": {"rotation": kf({"0.0": [0, 0, 0], "0.35": [-14, 10, -22], "1.25": [-6, 12, -26], "1.75": [-6, 12, -26], "2.2": [0, 0, 0]})},
                    "forearm_right": {"rotation": kf({"0.0": [0, 0, 0], "0.35": [14, 0, 0], "1.75": [14, 0, 0], "2.2": [0, 0, 0]})},
                    "forearm_left": {"rotation": kf({"0.0": [0, 0, 0], "0.35": [14, 0, 0], "1.75": [14, 0, 0], "2.2": [0, 0, 0]})},
                    "cape": {"rotation": kf({"0.0": [0, 0, 0], "1.25": [44, 0, 0], "1.75": [40, 0, 0], "2.2": [0, 0, 0]})},
                },
            },
            "animation.abyssal_warden.summon_cocoons": {
                "loop": False,
                "animation_length": 1.3,
                "bones": {
                    "body": {"position": kf({"0.0": [0, 0, 0], "0.35": [0, 1.5, 0], "0.58": [0, -4.0, 0], "0.95": [0, -3.5, 0], "1.3": [0, 0, 0]})},
                    "torso": {"rotation": kf({"0.0": [0, 0, 0], "0.35": [-10, -14, 0], "0.58": [28, 12, 0], "0.95": [24, 10, 0], "1.3": [0, 0, 0]})},
                    "arm_right": {"rotation": kf({"0.0": [0, 0, 0], "0.35": [-135, 0, 18], "0.58": [-38, 10, 4], "0.95": [-38, 10, 4], "1.3": [0, 0, 0]})},
                    "arm_left": {"rotation": kf({"0.0": [0, 0, 0], "0.35": [-65, 0, -28], "0.58": [-128, 0, -34], "0.95": [-124, 0, -30], "1.3": [0, 0, 0]})},
                    "forearm_left": {"rotation": kf({"0.0": [0, 0, 0], "0.58": [-16, 0, 0], "1.3": [0, 0, 0]})},
                    "cape": {"rotation": kf({"0.0": [0, 0, 0], "0.58": [34, 0, 0], "1.3": [0, 0, 0]})},
                },
            },
            "animation.abyssal_warden.melee_parry": {
                "loop": False,
                "animation_length": 1.6,
                "bones": {
                    "body": {"position": kf({"0.0": [0, 0, 0], "0.18": [0, -2.0, 0], "1.38": [0, -2.0, 0], "1.6": [0, 0, 0]})},
                    "torso": {"rotation": kf({"0.0": [0, 0, 0], "0.18": [10, 0, 0], "1.38": [10, 0, 0], "1.6": [0, 0, 0]})},
                    "head": {"rotation": kf({"0.0": [0, 0, 0], "0.18": [-6, 0, 0], "1.38": [-6, 0, 0], "1.6": [0, 0, 0]})},
                    "arm_right": {"rotation": kf({"0.0": [0, 0, 0], "0.18": [-64, 38, -22], "1.38": [-64, 38, -22], "1.6": [0, 0, 0]})},
                    "forearm_right": {"rotation": kf({"0.0": [0, 0, 0], "0.18": [-34, 18, -26], "1.38": [-34, 18, -26], "1.6": [0, 0, 0]})},
                    "arm_left": {"rotation": kf({"0.0": [0, 0, 0], "0.18": [-68, -38, 22], "1.38": [-68, -38, 22], "1.6": [0, 0, 0]})},
                    "forearm_left": {"rotation": kf({"0.0": [0, 0, 0], "0.18": [-34, -18, 26], "1.38": [-34, -18, 26], "1.6": [0, 0, 0]})},
                    "blade_right": {"rotation": kf({"0.0": [0, 0, 0], "0.18": [0, -18, 0], "1.38": [0, -18, 0], "1.6": [0, 0, 0]})},
                    "blade_left": {"rotation": kf({"0.0": [0, 0, 0], "0.18": [0, 18, 0], "1.38": [0, 18, 0], "1.6": [0, 0, 0]})},
                },
            },
            "animation.abyssal_warden.parry_counter": {
                "loop": False,
                "animation_length": 0.85,
                "bones": {
                    "torso": {"rotation": kf({"0.0": [10, 0, 0], "0.16": [-8, -20, 0], "0.34": [14, 34, 0], "0.60": [10, 22, 0], "0.85": [0, 0, 0]})},
                    "arm_right": {"rotation": kf({"0.0": [-64, 38, -22], "0.24": [-58, -56, 62], "0.52": [-48, -48, 52], "0.85": [0, 0, 0]})},
                    "forearm_right": {"rotation": kf({"0.0": [-34, 18, -26], "0.24": [10, -18, 16], "0.85": [0, 0, 0]})},
                    "arm_left": {"rotation": kf({"0.0": [-68, -38, 22], "0.24": [-58, 56, -62], "0.52": [-48, 48, -52], "0.85": [0, 0, 0]})},
                    "forearm_left": {"rotation": kf({"0.0": [-34, -18, 26], "0.24": [10, 18, -16], "0.85": [0, 0, 0]})},
                    "cape": {"rotation": kf({"0.0": [10, 0, 0], "0.28": [42, 0, 0], "0.85": [0, 0, 0]})},
                },
            },
            "animation.abyssal_warden.ranged_deflect": {
                "loop": False,
                "animation_length": 0.65,
                "bones": {
                    "torso": {"rotation": kf({"0.0": [0, 0, 0], "0.18": [-6, -16, 0], "0.36": [6, 18, 0], "0.65": [0, 0, 0]})},
                    "arm_right": {"rotation": kf({"0.0": [0, 0, 0], "0.18": [-82, 22, -10], "0.38": [-52, -38, 42], "0.65": [0, 0, 0]})},
                    "forearm_right": {"rotation": kf({"0.0": [0, 0, 0], "0.24": [-26, 10, -10], "0.65": [0, 0, 0]})},
                    "arm_left": {"rotation": kf({"0.0": [0, 0, 0], "0.18": [-54, 14, -22], "0.38": [-86, -24, 16], "0.65": [0, 0, 0]})},
                    "forearm_left": {"rotation": kf({"0.0": [0, 0, 0], "0.32": [-26, -10, 10], "0.65": [0, 0, 0]})},
                },
            },
            "animation.abyssal_warden.stunned": {
                "loop": True,
                "animation_length": 1.5,
                "bones": {
                    "body": {"position": kf({"0.0": [0, -3.0, 0], "0.75": [0, -3.6, 0], "1.5": [0, -3.0, 0]})},
                    "torso": {"rotation": kf({"0.0": [22, -6, -5], "0.75": [24, 6, 5], "1.5": [22, -6, -5]})},
                    "head": {"rotation": kf({"0.0": [24, -10, -8], "0.75": [26, 10, 8], "1.5": [24, -10, -8]})},
                    "arm_right": {"rotation": kf({"0.0": [10, -12, 26], "0.75": [14, -8, 32], "1.5": [10, -12, 26]})},
                    "arm_left": {"rotation": kf({"0.0": [10, 12, -26], "0.75": [14, 8, -32], "1.5": [10, 12, -26]})},
                    "forearm_right": {"rotation": kf({"0.0": [14, 0, 0], "0.75": [18, 0, 0], "1.5": [14, 0, 0]})},
                    "forearm_left": {"rotation": kf({"0.0": [14, 0, 0], "0.75": [18, 0, 0], "1.5": [14, 0, 0]})},
                    "cape": {"rotation": kf({"0.0": [8, 0, 0], "0.75": [14, 0, 0], "1.5": [8, 0, 0]})},
                },
            },
            "animation.abyssal_warden.phase2_roar": {
                "loop": False,
                "animation_length": 1.8,
                "bones": {
                    "body": {"position": kf({"0.0": [0, 0, 0], "0.38": [0, -4.5, 0], "0.68": [0, 2.5, 0], "1.38": [0, 1.5, 0], "1.8": [0, 0, 0]})},
                    "torso": {"rotation": kf({"0.0": [0, 0, 0], "0.38": [24, 0, 0], "0.68": [-22, 0, 0], "1.38": [-18, 0, 0], "1.8": [0, 0, 0]})},
                    "head": {"rotation": kf({"0.0": [0, 0, 0], "0.38": [18, 0, 0], "0.68": [-36, 0, 0], "1.38": [-32, 0, 0], "1.8": [0, 0, 0]})},
                    "chest_plate_right": {"rotation": kf({"0.0": [0, 0, 0], "0.68": [0, 32, -4], "1.38": [0, 28, -4], "1.8": [0, 0, 0]})},
                    "chest_plate_left": {"rotation": kf({"0.0": [0, 0, 0], "0.68": [0, -32, 4], "1.38": [0, -28, 4], "1.8": [0, 0, 0]})},
                    "arm_right": {"rotation": kf({"0.0": [0, 0, 0], "0.38": [-52, 28, -14], "0.68": [-34, -36, 56], "1.38": [-32, -34, 52], "1.8": [0, 0, 0]})},
                    "arm_left": {"rotation": kf({"0.0": [0, 0, 0], "0.38": [-52, -28, 14], "0.68": [-34, 36, -56], "1.38": [-32, 34, -52], "1.8": [0, 0, 0]})},
                    "forearm_right": {"rotation": kf({"0.0": [0, 0, 0], "0.38": [-28, 0, -14], "0.68": [-8, -14, 14], "1.8": [0, 0, 0]})},
                    "forearm_left": {"rotation": kf({"0.0": [0, 0, 0], "0.38": [-28, 0, 14], "0.68": [-8, 14, -14], "1.8": [0, 0, 0]})},
                    "cape": {"rotation": kf({"0.0": [0, 0, 0], "0.68": [52, 0, 0], "1.38": [44, 0, 0], "1.8": [0, 0, 0]})},
                },
            },
            # 13. Bone Spike Eruption: crouch coil -> high skyward leap -> double bone-blade plunge -> anchored channel tremor -> rip up!
            "animation.abyssal_warden.bone_spike_eruption": {
                "loop": False,
                "animation_length": 2.8,
                "bones": {
                    "body": {"position": kf({
                        "0.0": [0, 0, 0],
                        "0.25": [0, -5.0, 0],
                        "0.55": [0, 5.5, 0],
                        "0.85": [0, 4.5, 0],
                        "1.12": [0, -4.8, 0],
                        "1.25": [0, -5.2, 0],
                        "1.55": [0, -4.6, 0],
                        "1.85": [0, -5.3, 0],
                        "2.15": [0, -4.7, 0],
                        "2.45": [0, -4.8, 0],
                        "2.8": [0, 0, 0],
                    })},
                    "torso": {"rotation": kf({
                        "0.0": [0, 0, 0],
                        "0.25": [28, 0, 0],
                        "0.55": [-18, 0, 0],
                        "0.85": [-22, 0, 0],
                        "1.12": [34, 0, 0],
                        "1.25": [32, 0, 0],
                        "1.55": [29, -3, -2],
                        "1.85": [33, 3, 2],
                        "2.15": [29, -2, -1],
                        "2.45": [26, 0, 0],
                        "2.62": [-8, 0, 0],
                        "2.8": [0, 0, 0],
                    })},
                    "head": {"rotation": kf({
                        "0.0": [0, 0, 0],
                        "0.25": [16, 0, 0],
                        "0.55": [-26, 0, 0],
                        "0.85": [-28, 0, 0],
                        "1.12": [14, 0, 0],
                        "1.25": [6, 0, 0],
                        "1.65": [-12, 0, 0],
                        "2.15": [-14, 0, 0],
                        "2.45": [-10, 0, 0],
                        "2.8": [0, 0, 0],
                    })},
                    "chest_plate_right": {"rotation": kf({
                        "0.0": [0, 0, 0],
                        "1.15": [0, 0, 0],
                        "1.35": [0, 26, -3],
                        "2.35": [0, 24, -3],
                        "2.65": [0, 0, 0],
                        "2.8": [0, 0, 0],
                    })},
                    "chest_plate_left": {"rotation": kf({
                        "0.0": [0, 0, 0],
                        "1.15": [0, 0, 0],
                        "1.35": [0, -26, 3],
                        "2.35": [0, -24, 3],
                        "2.65": [0, 0, 0],
                        "2.8": [0, 0, 0],
                    })},
                    "leg_right": {"rotation": kf({
                        "0.0": [0, 0, 0],
                        "0.25": [-34, 0, 0],
                        "0.55": [26, 0, 0],
                        "0.85": [20, 0, 0],
                        "1.25": [-26, 0, 0],
                        "2.45": [-24, 0, 0],
                        "2.8": [0, 0, 0],
                    })},
                    "leg_left": {"rotation": kf({
                        "0.0": [0, 0, 0],
                        "0.25": [-34, 0, 0],
                        "0.55": [-18, 0, 0],
                        "0.85": [-14, 0, 0],
                        "1.25": [22, 0, 0],
                        "2.45": [20, 0, 0],
                        "2.8": [0, 0, 0],
                    })},
                    "arm_right": {"rotation": kf({
                        "0.0": [0, 0, 0],
                        "0.25": [42, -10, 24],
                        "0.55": [-156, 0, 14],
                        "0.85": [-164, 0, 10],
                        "1.12": [-44, 10, 6],
                        "1.25": [-38, 12, 8],
                        "1.55": [-41, 12, 10],
                        "1.85": [-37, 12, 7],
                        "2.15": [-41, 12, 10],
                        "2.45": [-38, 10, 8],
                        "2.62": [-64, -12, 24],
                        "2.8": [0, 0, 0],
                    })},
                    "arm_left": {"rotation": kf({
                        "0.0": [0, 0, 0],
                        "0.25": [42, 10, -24],
                        "0.55": [-156, 0, -14],
                        "0.85": [-164, 0, -10],
                        "1.12": [-44, -10, -6],
                        "1.25": [-38, -12, -8],
                        "1.55": [-41, -12, -10],
                        "1.85": [-37, -12, -7],
                        "2.15": [-41, -12, -10],
                        "2.45": [-38, -10, -8],
                        "2.62": [-64, 12, -24],
                        "2.8": [0, 0, 0],
                    })},
                    "forearm_right": {"rotation": kf({
                        "0.0": [0, 0, 0],
                        "0.25": [12, 0, 0],
                        "0.55": [-14, 0, 0],
                        "0.85": [-10, 0, 0],
                        "1.12": [14, 0, 0],
                        "1.25": [18, 0, 0],
                        "1.85": [20, 0, 0],
                        "2.45": [16, 0, 0],
                        "2.8": [0, 0, 0],
                    })},
                    "forearm_left": {"rotation": kf({
                        "0.0": [0, 0, 0],
                        "0.25": [12, 0, 0],
                        "0.55": [-14, 0, 0],
                        "0.85": [-10, 0, 0],
                        "1.12": [14, 0, 0],
                        "1.25": [18, 0, 0],
                        "1.85": [20, 0, 0],
                        "2.45": [16, 0, 0],
                        "2.8": [0, 0, 0],
                    })},
                    "blade_right": {"rotation": kf({
                        "0.0": [0, 0, 0],
                        "0.55": [0, 14, 0],
                        "1.25": [8, 12, 0],
                        "2.45": [8, 12, 0],
                        "2.8": [0, 0, 0],
                    })},
                    "blade_left": {"rotation": kf({
                        "0.0": [0, 0, 0],
                        "0.55": [0, -14, 0],
                        "1.25": [8, -12, 0],
                        "2.45": [8, -12, 0],
                        "2.8": [0, 0, 0],
                    })},
                    "cape": {"rotation": kf({
                        "0.0": [0, 0, 0],
                        "0.25": [22, 0, 0],
                        "0.55": [58, 0, 0],
                        "0.85": [64, 0, 0],
                        "1.25": [42, 0, 0],
                        "1.85": [48, 0, 0],
                        "2.45": [36, 0, 0],
                        "2.8": [0, 0, 0],
                    })},
                    "tabard": {"rotation": kf({
                        "0.0": [0, 0, 0],
                        "0.55": [-22, 0, 0],
                        "1.25": [-14, 0, 0],
                        "2.45": [-12, 0, 0],
                        "2.8": [0, 0, 0],
                    })},
                },
            },
        },
    }

    for sub in ("geo", "animations", "textures/entity", "textures/item", "models/item"):
        (RES / sub).mkdir(parents=True, exist_ok=True)

    (RES / "geo" / "abyssal_warden.geo.json").write_text(json.dumps(geo, indent=2), encoding="utf-8")
    (RES / "animations" / "abyssal_warden.animation.json").write_text(json.dumps(animations, indent=2), encoding="utf-8")
    atlas.img.save(RES / "textures" / "entity" / "abyssal_warden.png")
    atlas.glow.save(RES / "textures" / "entity" / "abyssal_warden_glowmask.png")

    used_h = atlas.y + atlas.row_h
    print(f"[EXPORTED] abyssal_warden v3 box_uv={used_h}/{UV_H} (total_cubes={len(pending_cubes)}, unique_uv={unique_packed}, 0 OOB) png={TEX_W}x{TEX_H}")

    build_item_assets()
    render_preview(geo, atlas.img, atlas.glow, PREVIEW_PATH)


def build_item_assets():
    """Generate crisp 32x32 pixel-art Abyssal Echo Heart icon + item model JSONs."""
    sz = 32
    ic = Image.new("RGBA", (sz, sz), CLEAR)
    px = ic.load()

    cx, cy = 15.5, 16.5
    for y in range(sz):
        for x in range(sz):
            nx = (x - cx) / 10.2
            ny = -(y - cy) / 10.2
            hy = ny + 0.22 - 0.58 * math.sqrt(abs(nx))
            heart_val = nx * nx + hy * hy

            in_top_crown = (abs(nx) < 0.20 and 2 <= y <= 8 and abs(nx) < 0.22 * (1.0 - max(0.0, (7 - y) / 6.0)))
            in_bottom_tip = (abs(nx) < 0.18 * max(0.0, 1.0 - (y - 25.0) / 4.5) and 25 <= y <= 29)
            in_side_wing = (0.88 <= abs(nx) <= 1.24 and -0.25 <= ny <= 0.45 and abs(ny - 0.10 - 0.35 * (abs(nx) - 0.88)) < 0.26)

            if heart_val < 0.58:
                r = math.sqrt(max(0.0, heart_val / 0.58))
                if abs(x - cx) < 1.2 and 11 <= y <= 22:
                    c = CYAN_SP
                elif r < 0.36:
                    c = CYAN_SP
                elif r < 0.68:
                    c = CYAN_HI if ((x + y) % 4 != 0) else CYAN_SP
                elif r < 0.88:
                    c = CYAN_MD
                else:
                    c = CYAN_DK
                if 10 <= x <= 12 and 10 <= y <= 13:
                    c = CYAN_SP
                px[x, y] = c
            elif heart_val < 0.82:
                oc = sample(MAT_OBSIDIAN, x * 2, y * 2)
                px[x, y] = scale_rgb(oc, 1.15 if (ny > 0.15 and nx < 0.2) else 0.75)
            elif heart_val < 1.06 or in_top_crown or in_bottom_tip:
                gc = sample(MAT_GOLD, x * 2, y * 2)
                if heart_val > 0.92 or in_top_crown or in_bottom_tip:
                    c = blend_rgba(gc, GOLD_SPEC if (ny > 0.30 and nx < 0.15) else GOLD_ANTIQUE, 0.35)
                else:
                    c = blend_rgba(gc, GOLD_SHADOW, 0.45)
                px[x, y] = c
            elif in_side_wing:
                bc = sample(MAT_IVORY, x * 2, y * 2)
                px[x, y] = scale_rgb(bc, 1.08 if ny > 0.1 else 0.92)

    out = ic.copy()
    opx = out.load()
    for y in range(sz):
        for x in range(sz):
            if px[x, y][3] == 0:
                for ox, oy in ((-1, 0), (1, 0), (0, -1), (0, 1)):
                    nx_i, ny_i = x + ox, y + oy
                    if 0 <= nx_i < sz and 0 <= ny_i < sz and px[nx_i, ny_i][3] > 200:
                        opx[x, y] = OBS_SHADOW
                        break

    out.save(RES / "textures" / "item" / "abyssal_echo_heart.png")

    heart_model = {
        "parent": "minecraft:item/generated",
        "textures": {"layer0": "twelvetrials:item/abyssal_echo_heart"},
    }
    egg_model = {"parent": "minecraft:item/template_spawn_egg"}
    (RES / "models" / "item" / "abyssal_echo_heart.json").write_text(json.dumps(heart_model, indent=2) + "\n", encoding="utf-8")
    (RES / "models" / "item" / "abyssal_warden_spawn_egg.json").write_text(json.dumps(egg_model, indent=2) + "\n", encoding="utf-8")
    print("[EXPORTED] item icon (32x32) & item model JSONs")


# ---- EXACT Blockbench / Bedrock 3D Rotation Formula (verified against build_trial_sentinel_v17.py!) ----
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

    views = [("Front", 0, 4), ("3/4 Hero", 28, 8), ("Side", 88, 4), ("Back", 178, 6)]
    cw, ch = 430, 540
    sheet = Image.new("RGBA", (cw * 4, ch), (34, 40, 52, 255))
    glow_layer = Image.new("RGBA", (cw * 4, ch), CLEAR)
    gpix_all = glow_layer.load()
    spix = sheet.load()
    sdraw = ImageDraw.Draw(sheet)

    for vi, (label, yaw_deg, pitch_deg) in enumerate(views):
        yaw, pitch = math.radians(yaw_deg), math.radians(pitch_deg)
        cy, sy, cp, sp = math.cos(yaw), math.sin(yaw), math.cos(pitch), math.sin(pitch)
        ox, oy, scale = vi * cw + cw // 2, ch - 46, 6.4

        def proj(p):
            x, y, z = p
            xr = x * cy - z * sy
            zr = x * sy + z * cy
            yr = (y - 32) * cp + zr * sp
            z2 = -(y - 32) * sp + zr * cp
            return (ox + xr * scale, oy - (yr + 32) * scale, z2)

        pix_buf = {}
        for tpts, crop, gcrop in quads:
            p0, p1, p2, p3 = [proj(p) for p in tpts]
            ux, uy, uz = tpts[1][0] - tpts[0][0], tpts[1][1] - tpts[0][1], tpts[1][2] - tpts[0][2]
            vx, vy, vz = tpts[3][0] - tpts[0][0], tpts[3][1] - tpts[0][1], tpts[3][2] - tpts[0][2]
            nx, ny, nz = uy * vz - uz * vy, uz * vx - ux * vz, ux * vy - uy * vx
            nl = math.sqrt(nx * nx + ny * ny + nz * nz) or 1.0
            nx, ny, nz = nx / nl, ny / nl, nz / nl
            light = max(0.76, min(1.22, 0.94 + 0.26 * (ny * 0.72 - nz * 0.48 + nx * 0.22)))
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
                gpix_all[ix, iy] = (gc[0], gc[1], gc[2], min(190, gc[3]))

        if vi > 0:
            sdraw.line([(vi * cw, 0), (vi * cw, ch)], fill=(54, 64, 82, 255), width=2)
        sdraw.text((vi * cw + 14, 12), f"Abyssal Warden v3 - {label}", fill=(235, 224, 190, 255))

    bloom = glow_layer.filter(ImageFilter.GaussianBlur(radius=3.5))
    sheet = Image.alpha_composite(sheet, bloom)
    sheet.save(out_path)
    print(f"[PREVIEW] Saved {out_path}")


if __name__ == "__main__":
    build_abyssal_warden()
