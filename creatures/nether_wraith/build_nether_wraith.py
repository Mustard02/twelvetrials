"""Nether Wraith (冥火死灵 · 专属 3D GeckoLib 模型 + ComfyUI 无缝材质)

Dedicated custom 3D floating spectral minion for Nether Sovereign (replacing vanilla Vex):
  - ~1.15 blocks tall (~20.5 px including horned cowl, matching 0.65 x 1.15 hitbox).
  - 100% verified ComfyUI seamless material masters under art/materials/:
      mat_obsidian_forged_armor, mat_obsidian_cape_cloth, mat_ivory_brocade_robe,
      mat_carved_ivory_bone, mat_abyssal_sculk_vein, mat_gold_plate_clean.
  - Horned carved-ivory skull under a ragged obsidian-and-ivory hooded cowl with glowing soul-cyan eyes.
  - Floating open ivory/obsidian ribcage housing a radiant symmetric soul-cyan heart core.
  - Articulated 3-segment tapering spectral shroud tail (NO legs) + tattered back mantle.
  - Bony clawed spectral arms wielding a SINGLE continuous razor-sharp 2x HD curved spectral scythe.
  - Standard Bedrock box_uv (256x256 UV -> 512x512 diffuse & glowmask, 0 OOB / 0 overlap)
    with EXACT real-Blockbench verified Bedrock rotation signs.
  - Exports exact 3 animation clips:
      animation.nether_wraith.idle, animation.nether_wraith.fly, animation.nether_wraith.charge_attack
"""

from __future__ import annotations

import json
import math
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter
import vivid_materials
from vivid_materials import get_tile, sample, blend_rgba, scale_rgb

SCRIPT_DIR = Path(__file__).resolve().parent
ART_DIR = SCRIPT_DIR.parent
REPO_ROOT = ART_DIR.parent
RES = REPO_ROOT / "mod_project" / "src" / "main" / "resources" / "assets" / "twelvetrials"
PREVIEW_PATH = ART_DIR / "previews" / "nether_wraith_preview.png"

if (ART_DIR / "materials").exists():
    vivid_materials.MAT_DIR = ART_DIR / "materials"

MAT_OBSIDIAN = get_tile("obsidian_forged_armor", (96, 96), sat=0.65, bright=0.72, contrast=1.30)
MAT_CAPE = get_tile("obsidian_cape_cloth", (96, 96), sat=0.72, bright=0.78, contrast=1.18)
MAT_IVORY_ROBE = get_tile("ivory_brocade_robe", (96, 96), sat=0.70, bright=1.05, contrast=1.06)
MAT_BONE = get_tile("carved_ivory_bone", (96, 96), sat=0.90, bright=1.08, contrast=1.08)
MAT_SCULK = get_tile("abyssal_sculk_vein", (96, 96), sat=1.22, bright=1.18, contrast=1.12)
MAT_GOLD = get_tile("gold_plate_clean", (64, 64), sat=0.90, bright=0.95, contrast=1.10)

UV_W, UV_H = 256, 256
UV_SCALE = 2
TEX_W, TEX_H = UV_W * UV_SCALE, UV_H * UV_SCALE
CLEAR = (0, 0, 0, 0)


def rgb(hex_s: str, a: int = 255) -> tuple[int, int, int, int]:
    h = hex_s.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


OBS_SHADOW = rgb("#050810")
OBS_SPEC = rgb("#6EA2DC")
GOLD_ANTIQUE = rgb("#C6963A")
GOLD_SHADOW = rgb("#52340C")
GOLD_SPEC = rgb("#FBE498")
IVORY_SPEC = rgb("#FFFDF8")
IVORY_SHADOW = rgb("#7C6D58")

CYAN_DK = rgb("#084E6B")
CYAN_MD = rgb("#1CC8F2")
CYAN_HI = rgb("#68F4FF")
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
            raise RuntimeError(f"UV Atlas overflow at ({self.x},{self.y}) needing {bw}x{bh}")
        u, v = self.x, self.y
        self.x += bw + pad
        self.row_h = max(self.row_h, bh)
        self.used_rects.append((u, v, bw, bh))
        return u, v

    def verify_bounds(self) -> None:
        for i, (u, v, bw, bh) in enumerate(self.used_rects):
            assert 0 <= u and 0 <= v and u + bw <= self.uv_w and v + bh <= self.uv_h
        for i in range(len(self.used_rects)):
            u1, v1, w1, h1 = self.used_rects[i]
            for j in range(i + 1, len(self.used_rects)):
                u2, v2, w2, h2 = self.used_rects[j]
                if not (u1 + w1 <= u2 or u2 + w2 <= u1 or v1 + h1 <= v2 or v2 + h2 <= v1):
                    raise AssertionError(f"UV overlap between cubes {i} and {j}!")


def paint_obsidian(px, u, v, w, h, top_bevel=True):
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = dx / max(1, w - 1)
            mc = sample(MAT_OBSIDIAN, dx * 2, dy * 2, u * 3, v * 3)
            c = scale_rgb(mc, 1.15 - 0.32 * ty - 0.10 * abs(tx - 0.35))
            if top_bevel and dy == 0:
                c = blend_rgba(c, OBS_SPEC, 0.30)
            elif dy == h - 1:
                c = blend_rgba(c, OBS_SHADOW, 0.48)
            px[u + dx, v + dy] = c


def paint_hood_cloth(px, u, v, w, h, ivory_trim_front=False):
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            cc = sample(MAT_CAPE, dx * 2, dy * 2, u * 2, v * 2)
            fold = 0.90 + 0.24 * (0.5 + 0.5 * math.sin(dx * 0.55 + ty * 1.4))
            c = scale_rgb(cc, fold * (1.10 - 0.28 * ty))
            if ivory_trim_front and dy == h - 1:
                rc = sample(MAT_IVORY_ROBE, dx * 2, dy * 2, u, v)
                c = blend_rgba(rc, IVORY_SPEC, 0.25)
            px[u + dx, v + dy] = c


def paint_gold(px, u, v, w, h):
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            gc = sample(MAT_GOLD, dx * 2, dy * 2, u * 2, v * 2)
            c = scale_rgb(blend_rgba(gc, GOLD_ANTIQUE, 0.28), 1.08 - 0.30 * ty)
            if dy == 0:
                c = blend_rgba(c, GOLD_SPEC, 0.35)
            elif dy == h - 1:
                c = blend_rgba(c, GOLD_SHADOW, 0.45)
            px[u + dx, v + dy] = c


def paint_bone(px, u, v, w, h):
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            bc = sample(MAT_BONE, dx, dy, u + 36, v + 44)
            # Keep skull & ribcage luminous warm ivory (blend softly so small faces never get dark crease streaks!)
            base = blend_rgba(bc, rgb("#F2EBD9"), 0.55)
            c = scale_rgb(base, 1.06 - 0.20 * ty)
            if dy == h - 1:
                c = blend_rgba(c, IVORY_SHADOW, 0.30)
            px[u + dx, v + dy] = c


def paint_horn(px, u, v, w, h, ivory_ratio: float):
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = dx / max(1, w - 1)
            oc = sample(MAT_OBSIDIAN, dx * 2, dy * 2, u * 2, v * 2)
            bc = sample(MAT_BONE, dx * 2, dy * 2, u * 2, v * 2)
            t = max(0.0, min(1.0, ivory_ratio + (0.35 - ty) * 0.45))
            c = scale_rgb(blend_rgba(oc, bc, t), 1.14 - 0.38 * abs(tx - 0.35))
            px[u + dx, v + dy] = c


def paint_skull_face(px, gpx, u, v, w, h):
    """Sculpted horned wraith ivory skull with deep recessed eye sockets & fierce glowing soul-cyan eyes."""
    paint_bone(px, u, v, w, h)
    # Deep brow shadow under hood
    for dy in range(0, max(1, int(h * 0.22))):
        for dx in range(w):
            px[u + dx, v + dy] = blend_rgba(px[u + dx, v + dy], OBS_SHADOW, 0.55)
    # Recessed dark eye sockets + glowing soul-cyan eye flames!
    ey = int(h * 0.36)
    eh = max(2, int(h * 0.24))
    ew = max(2, int(w * 0.28))
    for ex in (int(w * 0.14), w - int(w * 0.14) - ew):
        for dy in range(eh):
            for dx in range(ew):
                px[u + ex + dx, v + ey + dy] = OBS_SHADOW
        # Glowing piercing cyan soul pupil
        cx_e = ex + ew // 2
        cy_e = ey + eh // 2
        px[u + cx_e, v + cy_e] = CYAN_SP
        gpx[u + cx_e, v + cy_e] = CYAN_SP
        for ox, oy in ((-1, 0), (1, 0), (0, -1)):
            if ex <= cx_e + ox < ex + ew and ey <= cy_e + oy < ey + eh:
                px[u + cx_e + ox, v + cy_e + oy] = CYAN_HI
                gpx[u + cx_e + ox, v + cy_e + oy] = (CYAN_HI[0], CYAN_HI[1], CYAN_HI[2], 215)
    # Nasal cavity + carved dark skull jaw teeth
    nx = w // 2
    ny = int(h * 0.65)
    px[u + nx, v + ny] = OBS_SHADOW
    if nx - 1 >= 0:
        px[u + nx - 1, v + ny + 1] = OBS_SHADOW
    for dx in range(int(w * 0.22), int(w * 0.78), 2):
        for dy in range(int(h * 0.82), h):
            px[u + dx, v + dy] = OBS_SHADOW


def paint_soul_core(px, gpx, u, v, w, h):
    """Symmetric glowing soul-cyan wraith heart crystal inside floating ribcage."""
    cx, cy = (w - 1) / 2.0, (h - 1) / 2.0
    for dy in range(h):
        for dx in range(w):
            nx = abs(dx - cx) / max(1.0, cx)
            ny = abs(dy - cy) / max(1.0, cy)
            d = math.hypot(nx * 1.1, ny * 0.9)
            sym_x = int(abs(dx - cx)) * 2
            sc = sample(MAT_SCULK, sym_x, dy * 2, 12, 12)
            sparkle = (max(30, min(190, sc[0])), max(155, min(255, sc[1])), max(195, min(255, sc[2])), 255)
            if d < 0.35:
                c, gc = CYAN_SP, CYAN_SP
            elif d < 0.72:
                c = blend_rgba(CYAN_HI, sparkle, 0.32)
                gc = CYAN_HI
            else:
                c = blend_rgba(CYAN_MD, sparkle, 0.35)
                gc = (CYAN_MD[0], CYAN_MD[1], CYAN_MD[2], 210)
            px[u + dx, v + dy] = c
            gpx[u + dx, v + dy] = gc


def paint_ribcage_front(px, gpx, u, v, w, h):
    """Sculpted open ivory ribcage arches over dark void & glowing cyan soul core."""
    cx = (w - 1) / 2.0
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = abs(dx - cx) / max(1.0, cx)
            # Crisp dark ribcage cavity with 3 horizontal ivory rib bars curving inward around glowing soul heart!
            rib_y = (dy % max(3, h // 3)) == 0
            in_rib = (tx > 0.62) or (rib_y and tx > 0.28 and 0.10 < ty < 0.85)
            if in_rib:
                bc = sample(MAT_BONE, dx, dy, u + 36, v + 44)
                px[u + dx, v + dy] = scale_rgb(blend_rgba(bc, rgb("#F2EBD9"), 0.55), 1.06 - 0.22 * ty)
            else:
                d_core = math.hypot(tx / 0.45, (ty - 0.46) / 0.36)
                if d_core < 0.55:
                    c = CYAN_SP
                    px[u + dx, v + dy] = c
                    gpx[u + dx, v + dy] = c
                elif d_core < 0.95:
                    c = CYAN_HI if d_core < 0.78 else CYAN_MD
                    px[u + dx, v + dy] = c
                    gpx[u + dx, v + dy] = (c[0], c[1], c[2], 220)
                else:
                    px[u + dx, v + dy] = OBS_SHADOW


def paint_tail_segment(px, gpx, u, v, w, h, cyan_tip=False):
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            cc = sample(MAT_CAPE, dx * 2, dy * 2, u * 2, v * 2)
            c = scale_rgb(cc, 1.05 - 0.28 * ty)
            if cyan_tip and ty > 0.45:
                t = (ty - 0.45) / 0.55
                c = blend_rgba(c, CYAN_HI if t > 0.65 else CYAN_MD, t * 0.85)
                if t > 0.35:
                    gpx[u + dx, v + dy] = (c[0], c[1], c[2], int(210 * t))
            px[u + dx, v + dy] = c


def paint_tattered_shroud(px, gpx, u, v, w, h):
    """Tattered obsidian-and-ivory spectral back shroud with ethereal cyan wisp tips."""
    tear = []
    for dx in range(w):
        nx = abs(dx - (w - 1) / 2.0) / max(1.0, (w - 1) / 2.0)
        wave = 0.08 * math.sin(dx * 0.75) + 0.05 * math.cos(dx * 1.65)
        notch = 0.12 if ((dx // 2) % 3 == 1) else 0.0
        tear.append(0.88 - 0.18 * nx + wave - notch)
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            if ty > tear[dx]:
                px[u + dx, v + dy] = CLEAR
                continue
            cc = sample(MAT_CAPE, dx * 2, dy * 2, u * 2, v * 2)
            fold = 0.88 + 0.28 * (0.5 + 0.5 * math.sin(dx * 0.6 + ty * 1.4))
            c = scale_rgb(cc, fold * (1.10 - 0.26 * ty))
            if dx == 0 or dx == w - 1:
                rc = sample(MAT_IVORY_ROBE, dx * 2, dy * 2, u, v)
                c = scale_rgb(rc, 0.92 - 0.20 * ty)
            elif ty > tear[dx] - 0.12:
                # Ethereal cyan wisp glow along tattered bottom tips
                c = blend_rgba(c, CYAN_MD, 0.68)
                gpx[u + dx, v + dy] = (CYAN_MD[0], CYAN_MD[1], CYAN_MD[2], 175)
            px[u + dx, v + dy] = c


def paint_spectral_scythe_blade(px, gpx, u, v, w, h, mirror_x=False):
    """SINGLE CONTINUOUS RAZOR-SHARP 2x HD CURVED SPECTRAL SCYTHE BLADE!
    Logical coords:
      tx in [0..1]: tx=1 attaches to scythe hilt collar (+X), tx=0 is sweeping razor scythe tip (-X)!
      ty in [0..1]: ty=0 is top curved obsidian-ivory spine, ty=1 is sweeping downward razor hook point!
    """
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = dx / max(1, w - 1)
            px_x = (w - 1 - dx) if mirror_x else dx

            # Sweeping reaper crescent scythe curve from hilt (tx=1, ty=0.12) arcing gracefully out & down to tip (tx=0.05, ty=0.92)!
            # Upper convex back edge curve y_top(tx):
            y_top = 0.04 + 0.88 * ((1.0 - tx) ** 2.1)
            # Lower concave cutting edge curve y_bot(tx):
            y_bot = 0.36 + 0.56 * ((1.0 - tx) ** 1.45)
            # Narrow cleanly at the needle-sharp sweeping tip (tx < 0.18)
            if tx < 0.22:
                tt = tx / 0.22
                y_bot = y_top + (y_bot - y_top) * (tt ** 0.7)

            if ty < y_top or ty > y_bot or tx < 0.03:
                px[u + px_x, v + dy] = CLEAR
                continue

            span = max(0.04, y_bot - y_top)
            rel = (ty - y_top) / span  # 0 at upper spine .. 1 at lower razor cutting edge!
            bc = sample(MAT_BONE, dx * 2, dy * 2, 10, 10)
            oc = sample(MAT_OBSIDIAN, dx * 2, dy * 2, 10, 10)

            if rel > 0.80 or tx < 0.12:
                # Blazing glowing soul-cyan razor cutting edge & needle tip!
                c = CYAN_SP if (rel > 0.90 or tx < 0.08) else CYAN_HI
                gpx[u + px_x, v + dy] = c
            elif rel > 0.62:
                # Luminous soul-cyan energy fuller glow
                c = CYAN_MD
                gpx[u + px_x, v + dy] = (CYAN_MD[0], CYAN_MD[1], CYAN_MD[2], 210)
            elif rel > 0.24:
                # Sculpted ComfyUI carved ivory bone blade body!
                c = scale_rgb(bc, 1.08 - 0.18 * rel)
            else:
                # Dark forged obsidian dorsal scythe spine
                c = scale_rgb(oc, 1.15)
            px[u + px_x, v + dy] = c


def paint_style(px, gpx, u, v, w, h, style: str, fn: str):
    if style == "obsidian":
        paint_obsidian(px, u, v, w, h, top_bevel=True)
    elif style == "hood":
        paint_hood_cloth(px, u, v, w, h, ivory_trim_front=(fn == "north"))
    elif style == "gold":
        paint_gold(px, u, v, w, h)
    elif style == "bone":
        paint_bone(px, u, v, w, h)
    elif style == "horn_base":
        paint_horn(px, u, v, w, h, ivory_ratio=0.18)
    elif style == "horn_tip":
        paint_horn(px, u, v, w, h, ivory_ratio=0.82)
    elif style == "skull":
        if fn == "north":
            paint_skull_face(px, gpx, u, v, w, h)
        else:
            paint_bone(px, u, v, w, h)
    elif style == "ribcage":
        if fn == "north":
            paint_ribcage_front(px, gpx, u, v, w, h)
        else:
            paint_obsidian(px, u, v, w, h, top_bevel=True)
    elif style == "soul_core":
        paint_soul_core(px, gpx, u, v, w, h)
    elif style == "tail":
        paint_tail_segment(px, gpx, u, v, w, h, cyan_tip=False)
    elif style == "tail_tip":
        paint_tail_segment(px, gpx, u, v, w, h, cyan_tip=True)
    elif style == "shroud":
        if fn in ("north", "south"):
            paint_tattered_shroud(px, gpx, u, v, w, h)
    elif style == "scythe_blade":
        if fn in ("north", "south"):
            paint_spectral_scythe_blade(px, gpx, u, v, w, h, mirror_x=(fn == "south"))


CUTOUT_STYLES = {"shroud", "scythe_blade"}
SHAREABLE_STYLES = {"obsidian", "gold", "bone", "horn_base", "horn_tip"}


def build_nether_wraith():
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
        c: dict = {"origin": [round(float(x), 3) for x in origin], "size": [w, h, d], "uv": [0, 0]}
        if pivot is not None:
            c["pivot"] = [round(float(x), 3) for x in pivot]
        if rotation is not None:
            c["rotation"] = [round(float(x), 3) for x in rotation]
        bones[bname]["cubes"].append(c)
        pending_cubes.append((bname, c, style))

    # =========================================================================
    #  NETHER WRAITH (~1.15 blocks tall = ~20 px, floating specter — NO legs!)
    #  EXACT Real-Blockbench Verified Rotations (+rz tilts +Y -> +X, -Y -> -X)
    # =========================================================================
    add_bone("root", [0, 0, 0])
    add_bone("body", [0, 11.0, 0], parent="root")

    # ---- Floating Ribcage, Radiant Soul-Cyan Core & Tattered Mantle ----
    add_bone("torso", [0, 11.0, 0], parent="body")
    add_cube("torso", [-3.0, 9.2, -2.0], [6, 6, 4], "ribcage")
    add_cube("torso", [-1.5, 10.2, -1.5], [3, 4, 3], "soul_core")
    # Draped obsidian-and-ivory mantle + antique gold clasp
    add_cube("torso", [-4.0, 13.8, -2.5], [8, 2, 5], "hood")
    add_cube("torso", [-1.0, 13.4, -2.9], [2, 2, 1], "gold")

    # Tattered back shroud wisps drifting behind ribcage
    add_bone("shroud_back", [0, 14.8, 2.2], parent="torso", rotation=[16, 0, 0])
    add_cube("shroud_back", [-4.0, 4.2, 2.2], [8, 11, 1], "shroud")

    # ---- Articulated 3-Segment Tapering Spectral Tail (NO legs!) ----
    add_bone("tail_1", [0, 9.4, 0.2], parent="torso", rotation=[14, 0, 0])
    add_cube("tail_1", [-2.5, 5.2, -1.6], [5, 5, 4], "tail")

    add_bone("tail_2", [0, 5.6, 0.4], parent="tail_1", rotation=[18, 0, 0])
    add_cube("tail_2", [-1.5, 2.2, -1.0], [3, 4, 3], "tail")

    add_bone("tail_3", [0, 2.6, 0.6], parent="tail_2", rotation=[20, 0, 0])
    add_cube("tail_3", [-1.0, -0.4, -0.5], [2, 3, 2], "tail_tip")

    # ---- Horned Ivory Skull Under Ragged Obsidian-and-Ivory Hooded Cowl ----
    add_bone("head", [0, 15.2, -0.2], parent="torso")
    add_cube("head", [-2.5, 15.2, -2.6], [5, 5, 5], "skull")
    # Draped angular hooded cowl framing skull cleanly
    add_cube("head", [-3.2, 19.6, -3.5], [6, 2, 7], "hood", pivot=[0, 20.2, 0], rotation=[10, 0, 0])
    add_cube("head", [-3.6, 14.8, -3.0], [1, 6, 6], "hood", pivot=[-3.1, 17.8, 0], rotation=[0, -10, -4])
    add_cube("head", [2.6, 14.8, -3.0], [1, 6, 6], "hood", pivot=[3.1, 17.8, 0], rotation=[0, 10, 4])
    add_cube("head", [-2.8, 15.2, 1.8], [6, 5, 2], "hood")
    # Pointed swept-back hood peak
    add_cube("head", [-2.0, 18.6, 2.6], [4, 3, 4], "hood", pivot=[0, 19.8, 3.0], rotation=[-24, 0, 0])

    # Seamless 2-Segment Curved Twin Skull Horns (EXACT Blockbench signs: sx*48 outward -> -sx*30 upward/inward!)
    for side, sx in (("right", -1), ("left", 1)):
        h1 = add_bone(f"horn_{side}_1", [sx * 2.8, 19.2, -0.6], parent="head", rotation=[-8, 0, sx * 48])
        add_cube(h1, [sx * 2.8 - 0.8, 18.8, -1.4], [2, 3, 2], "horn_base")
        h2 = add_bone(f"horn_{side}_2", [sx * 2.8, 21.4, -0.6], parent=h1, rotation=[6, 0, -sx * 32])
        add_cube(h2, [sx * 2.8 - 0.5, 21.0, -1.1], [1, 3, 1], "horn_tip")

    # ---- Spectral Arms & SINGLE Continuous Curved Spectral Scythe ----
    # Right Arm (-X, hanging down -> outward = +14°): wields curved spectral scythe!
    add_bone("arm_right", [-4.0, 14.0, 0.0], parent="torso", rotation=[-28, 0, 14])
    add_cube("arm_right", [-5.4, 9.8, -1.2], [3, 5, 3], "hood")
    add_cube("arm_right", [-5.0, 7.6, -1.0], [2, 3, 2], "bone")

    add_bone("scythe", [-4.2, 8.4, -1.4], parent="arm_right", rotation=[26, 0, -6])
    add_cube("scythe", [-4.7, 1.4, -1.9], [1, 15, 1], "obsidian")
    add_cube("scythe", [-5.2, 14.8, -2.4], [2, 2, 2], "gold")
    add_cube("scythe", [-14.2, 7.6, -1.9], [10, 11, 1], "scythe_blade")

    # Left Arm (+X, hanging down -> outward = -18°): reaching spectral claw
    add_bone("arm_left", [4.0, 14.0, 0.0], parent="torso", rotation=[-34, 0, -18])
    add_cube("arm_left", [2.4, 9.8, -1.2], [3, 5, 3], "hood")
    add_cube("arm_left", [3.0, 7.4, -1.0], [2, 3, 2], "bone")

    # ---- Sort & Pack UV Boxes ----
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
        for fn, (fx, fy, fw, fh) in box_faces(u, v, w, h, d).items():
            if style in CUTOUT_STYLES and fn not in ("north", "south"):
                continue
            paint_style(atlas.px, atlas.gpx, fx * UV_SCALE, fy * UV_SCALE, fw * UV_SCALE, fh * UV_SCALE, style, fn)

    atlas.verify_bounds()

    geo = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.nether_wraith",
                "texture_width": UV_W,
                "texture_height": UV_H,
                "visible_bounds_width": 2.4,
                "visible_bounds_height": 2.2,
                "visible_bounds_offset": [0, 0.85, 0],
            },
            "bones": list(bones.values()),
        }],
    }

    def kf(vals: dict[str, list[float]]):
        return {t: {"post": v, "lerp_mode": "catmullrom"} for t, v in vals.items()}

    animations = {
        "format_version": "1.8.0",
        "animations": {
            "animation.nether_wraith.idle": {
                "loop": True,
                "animation_length": 2.4,
                "bones": {
                    "body": {"position": kf({"0.0": [0, 0, 0], "1.2": [0, 1.4, 0], "2.4": [0, 0, 0]})},
                    "torso": {"rotation": kf({"0.0": [2, 0, 0], "1.2": [-3, 0, 0], "2.4": [2, 0, 0]})},
                    "head": {"rotation": kf({"0.0": [0, -4, 0], "1.2": [3, 4, 0], "2.4": [0, -4, 0]})},
                    "arm_right": {"rotation": kf({"0.0": [0, 0, 0], "1.2": [-8, 0, 4], "2.4": [0, 0, 0]})},
                    "arm_left": {"rotation": kf({"0.0": [0, 0, 0], "1.2": [-10, 0, -5], "2.4": [0, 0, 0]})},
                    "tail_1": {"rotation": kf({"0.0": [0, -6, 0], "1.2": [8, 6, 0], "2.4": [0, -6, 0]})},
                    "tail_2": {"rotation": kf({"0.0": [4, -10, 0], "1.2": [10, 10, 0], "2.4": [4, -10, 0]})},
                    "tail_3": {"rotation": kf({"0.0": [6, -12, 0], "1.2": [14, 12, 0], "2.4": [6, -12, 0]})},
                    "shroud_back": {"rotation": kf({"0.0": [0, 0, 0], "1.2": [10, 0, 0], "2.4": [0, 0, 0]})},
                },
            },
            "animation.nether_wraith.fly": {
                "loop": True,
                "animation_length": 1.0,
                "bones": {
                    "body": {"position": kf({"0.0": [0, 0.8, 0], "0.5": [0, 2.0, 0], "1.0": [0, 0.8, 0]})},
                    "torso": {"rotation": kf({"0.0": [24, 0, 0], "0.5": [28, 0, 0], "1.0": [24, 0, 0]})},
                    "head": {"rotation": kf({"0.0": [-18, 0, 0], "0.5": [-22, 0, 0], "1.0": [-18, 0, 0]})},
                    "arm_right": {"rotation": kf({"0.0": [22, 0, 10], "0.5": [28, 0, 14], "1.0": [22, 0, 10]})},
                    "arm_left": {"rotation": kf({"0.0": [24, 0, -12], "0.5": [30, 0, -16], "1.0": [24, 0, -12]})},
                    "tail_1": {"rotation": kf({"0.0": [24, -8, 0], "0.5": [30, 8, 0], "1.0": [24, -8, 0]})},
                    "tail_2": {"rotation": kf({"0.0": [20, -12, 0], "0.5": [26, 12, 0], "1.0": [20, -12, 0]})},
                    "tail_3": {"rotation": kf({"0.0": [18, -14, 0], "0.5": [24, 14, 0], "1.0": [18, -14, 0]})},
                    "shroud_back": {"rotation": kf({"0.0": [26, 0, 0], "0.5": [34, 0, 0], "1.0": [26, 0, 0]})},
                },
            },
            "animation.nether_wraith.charge_attack": {
                "loop": False,
                "animation_length": 0.9,
                "bones": {
                    "body": {"position": kf({"0.0": [0, 0, 0], "0.24": [0, 1.5, 1.5], "0.48": [0, 0.5, -2.5], "0.9": [0, 0, 0]})},
                    "torso": {"rotation": kf({"0.0": [0, 0, 0], "0.24": [-12, -26, 0], "0.48": [30, 32, 0], "0.9": [0, 0, 0]})},
                    "head": {"rotation": kf({"0.0": [0, 0, 0], "0.24": [4, 18, 0], "0.48": [-22, -16, 0], "0.9": [0, 0, 0]})},
                    "arm_right": {"rotation": kf({"0.0": [0, 0, 0], "0.24": [-108, -22, 26], "0.48": [-18, 42, -24], "0.9": [0, 0, 0]})},
                    "scythe": {"rotation": kf({"0.0": [0, 0, 0], "0.24": [38, 70, 0], "0.48": [86, 85, 0], "0.9": [0, 0, 0]})},
                    "arm_left": {"rotation": kf({"0.0": [0, 0, 0], "0.24": [-26, 0, -24], "0.48": [32, 0, -32], "0.9": [0, 0, 0]})},
                    "tail_1": {"rotation": kf({"0.0": [0, 0, 0], "0.48": [34, 0, 0], "0.9": [0, 0, 0]})},
                    "shroud_back": {"rotation": kf({"0.0": [0, 0, 0], "0.48": [42, 0, 0], "0.9": [0, 0, 0]})},
                },
            },
        },
    }

    for sub in ("geo", "animations", "textures/entity"):
        (RES / sub).mkdir(parents=True, exist_ok=True)
    (RES / "geo" / "nether_wraith.geo.json").write_text(json.dumps(geo, indent=2), encoding="utf-8")
    (RES / "animations" / "nether_wraith.animation.json").write_text(json.dumps(animations, indent=2), encoding="utf-8")
    atlas.img.save(RES / "textures" / "entity" / "nether_wraith.png")
    atlas.glow.save(RES / "textures" / "entity" / "nether_wraith_glowmask.png")

    used_h = atlas.y + atlas.row_h
    print(f"[EXPORTED] nether_wraith box_uv={used_h}/{UV_H} (cubes={len(pending_cubes)}, unique_uv={unique_packed}, 0 OOB) png={TEX_W}x{TEX_H}")

    render_preview(geo, atlas.img, atlas.glow, PREVIEW_PATH)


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

    views = [("Front", 0, 5), ("3/4 Hero", 28, 8), ("Side", 88, 5), ("Back", 178, 6)]
    cw, ch = 380, 460
    sheet = Image.new("RGBA", (cw * 4, ch), (28, 34, 46, 255))
    glow_layer = Image.new("RGBA", (cw * 4, ch), CLEAR)
    gpix_all = glow_layer.load()
    spix = sheet.load()
    sdraw = ImageDraw.Draw(sheet)

    for vi, (label, yaw_deg, pitch_deg) in enumerate(views):
        yaw, pitch = math.radians(yaw_deg), math.radians(pitch_deg)
        cy, sy, cp, sp = math.cos(yaw), math.sin(yaw), math.cos(pitch), math.sin(pitch)
        ox, oy, scale = vi * cw + cw // 2, ch - 54, 13.5

        def proj(p):
            x, y, z = p
            xr = x * cy - z * sy
            zr = x * sy + z * cy
            yr = (y - 12) * cp + zr * sp
            z2 = -(y - 12) * sp + zr * cp
            return (ox + xr * scale, oy - (yr + 12) * scale, z2)

        pix_buf = {}
        for tpts, crop, gcrop in quads:
            p0, p1, p2, p3 = [proj(p) for p in tpts]
            ux, uy, uz = tpts[1][0] - tpts[0][0], tpts[1][1] - tpts[0][1], tpts[1][2] - tpts[0][2]
            vx, vy, vz = tpts[3][0] - tpts[0][0], tpts[3][1] - tpts[0][1], tpts[3][2] - tpts[0][2]
            nx, ny, nz = uy * vz - uz * vy, uz * vx - ux * vz, ux * vy - uy * vx
            nl = math.sqrt(nx * nx + ny * ny + nz * nz) or 1.0
            nx, ny, nz = nx / nl, ny / nl, nz / nl
            light = max(0.76, min(1.20, 0.94 + 0.24 * (ny * 0.72 - nz * 0.48 + nx * 0.22)))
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
                gpix_all[ix, iy] = (gc[0], gc[1], gc[2], min(195, gc[3]))

        if vi > 0:
            sdraw.line([(vi * cw, 0), (vi * cw, ch)], fill=(50, 60, 78, 255), width=2)
        sdraw.text((vi * cw + 14, 12), f"Nether Wraith - {label}", fill=(190, 240, 255, 255))

    sheet = Image.alpha_composite(sheet, glow_layer.filter(ImageFilter.GaussianBlur(radius=3.5)))
    sheet.save(out_path)
    print(f"[PREVIEW] Saved {out_path}")


if __name__ == "__main__":
    build_nether_wraith()
