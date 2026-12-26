"""Render PREVIEW ONLY for the redesigned '圣骸象牙骨皇' (Ivory Robed Lich Sovereign),
closely matching the user's Gothic dark-fantasy reference illustration:
  - Ivory/aged-parchment 3-TIERED MANTLE & tattered sweeping priest robes with muted antique-gold filigree
  - Deep draped ivory hood framing flowing ash-white hair & shadowed hollow-eyed pale skull
  - Withered obsidian-black inner torso wrapped with delicate exposed ivory ribcage & gold sternum brooch
  - Crimson leather GRIMOIRE (spellbook) with silver/iron emblem chained at the hip
  - Intricate gold-chain & medallion center tabard strip hanging between split robe skirts
  - Ornate Gothic bronze-and-bone STAFF (filigree spire crown head) on the right side
  - Compatible bone names with twelvetrials v0.2.0 (keeps dual ethereal floating skulls + greatsword!)
"""

from __future__ import annotations

import math
import random
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

OUT_DIR = Path(r"d:\antigravity\Work\models\reincarnated_wither")
TEX_W = 256
TEX_H = 256

# ---------------------------------------------------------------------------
# Gothic Ivory-Parchment + Antique Gold + Charred Flesh + Crimson Tome Palette
# ---------------------------------------------------------------------------
ROBE_HI = (232, 222, 198, 255)
ROBE_MID = (204, 190, 158, 255)
ROBE_SHADE = (162, 146, 114, 255)
ROBE_GRIME = (122, 106, 78, 255)
ROBE_DARK = (86, 72, 52, 255)

GOLD_BRIGHT = (212, 182, 112, 255)
GOLD_MID = (164, 134, 74, 255)
GOLD_DARK = (104, 82, 42, 255)

FLESH_DARK = (24, 22, 24, 255)
FLESH_MID = (42, 38, 40, 255)
FLESH_LINE = (64, 58, 56, 255)

BONE_HI = (224, 214, 190, 255)
BONE_MID = (182, 170, 142, 255)
BONE_DARK = (120, 108, 86, 255)

HAIR_HI = (210, 210, 206, 255)
HAIR_MID = (156, 158, 156, 255)
HAIR_DARK = (98, 100, 102, 255)

TOME_RED = (138, 44, 34, 255)
TOME_DARK = (82, 24, 20, 255)
TOME_PAGE = (216, 202, 168, 255)
SILVER_HI = (188, 192, 198, 255)

BRONZE_HI = (178, 154, 112, 255)
BRONZE_MID = (126, 108, 78, 255)
BRONZE_DARK = (72, 62, 46, 255)

VOID_BLACK = (14, 12, 14, 255)
SOUL_CYAN = (92, 218, 240, 255)
SOUL_WHITE = (226, 250, 255, 255)
EMBER_MID = (232, 124, 48, 255)
EMBER_HI = (255, 208, 122, 255)

rng = random.Random(20261228)


class ShelfPacker:
    def __init__(self, width: int, height: int) -> None:
        self.w, self.h = width, height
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


def jitter(c, amt: int = 6):
    d = rng.randint(-amt, amt)
    return (max(0, min(255, c[0] + d)), max(0, min(255, c[1] + d)), max(0, min(255, c[2] + d)), c[3])


def box_faces(u: int, v: int, w: int, h: int, d: int):
    return {
        "up": (u + d, v, w, d),
        "down": (u + d + w, v, w, d),
        "east": (u, v + d, d, h),
        "north": (u + d, v + d, w, h),
        "west": (u + d + w, v + d, d, h),
        "south": (u + 2 * d + w, v + d, w, h),
    }


def paint_robe(px, glow_px, rect, tatter=False, gold_emb=False, dark_under=False):
    x0, y0, rw, rh = rect
    # Precompute clean hand-crafted jagged hem lengths per column (vertical ribbon tears, NO TV static!)
    tear_len = []
    if tatter:
        phase = (x0 * 0.37 + y0 * 0.19)
        for dx in range(rw):
            # Clean periodic V-notches + slight organic variation
            v = abs(((dx + x0) % 5) - 2) / 2.0  # 0..1 sawtooth
            wave = 0.5 + 0.5 * math.sin(dx * 0.85 + phase)
            keep_to = 0.76 + 0.24 * (0.65 * v + 0.35 * wave)
            tear_len.append(keep_to)

    for dy in range(rh):
        t = dy / max(1, rh - 1)
        for dx in range(rw):
            if tatter and t > tear_len[dx]:
                px[x0 + dx, y0 + dy] = (0, 0, 0, 0)
                continue
            if dark_under:
                r = int(FLESH_MID[0] * (1 - t) + FLESH_DARK[0] * t)
                g = int(FLESH_MID[1] * (1 - t) + FLESH_DARK[1] * t)
                b = int(FLESH_MID[2] * (1 - t) + FLESH_DARK[2] * t)
                c = jitter((r, g, b, 255), 4)
                if dx == 0 or dx == rw - 1:
                    c = ROBE_DARK
                px[x0 + dx, y0 + dy] = c
                continue

            # Smooth continuous aged-parchment gradient (no harsh horizontal band!)
            r = int(ROBE_HI[0] * (1 - t) + ROBE_SHADE[0] * t)
            g = int(ROBE_HI[1] * (1 - t) + ROBE_SHADE[1] * t)
            b = int(ROBE_HI[2] * (1 - t) + ROBE_SHADE[2] * t)
            c = (r, g, b, 255)
            # Subtle vertical drapery pleat shadows
            if rw >= 6 and dx % 4 == 0:
                c = (max(0, c[0] - 18), max(0, c[1] - 16), max(0, c[2] - 14), 255)
            elif rw >= 6 and dx % 4 == 1:
                c = (min(255, c[0] + 8), min(255, c[1] + 7), min(255, c[2] + 5), 255)
            # Soft aged bottom edge grime
            if t > 0.72:
                gt = (t - 0.72) / 0.28
                c = (
                    int(c[0] * (1 - 0.35 * gt) + ROBE_GRIME[0] * (0.35 * gt)),
                    int(c[1] * (1 - 0.35 * gt) + ROBE_GRIME[1] * (0.35 * gt)),
                    int(c[2] * (1 - 0.35 * gt) + ROBE_GRIME[2] * (0.35 * gt)),
                    255,
                )
            if gold_emb:
                is_hem = (tatter and t > tear_len[dx] - 0.08) or (not tatter and dy == rh - 1)
                if is_hem:
                    c = GOLD_MID if dx % 2 == 0 else GOLD_DARK
                elif dx == 0 or dx == rw - 1:
                    c = GOLD_MID if dy % 2 == 0 else GOLD_DARK
                elif rw >= 6 and rh >= 10 and abs(dx - rw // 2) + abs(dy - rh // 2) == 2:
                    c = GOLD_BRIGHT
                elif rw >= 6 and rh >= 10 and dx == rw // 2 and dy == rh // 2:
                    c = GOLD_DARK
            px[x0 + dx, y0 + dy] = jitter(c, 3)


def paint_tabard_chain(px, glow_px, rect):
    x0, y0, rw, rh = rect
    for dy in range(rh):
        t = dy / max(1, rh - 1)
        for dx in range(rw):
            # Clean pointed swallowtail bottom!
            dist_center = abs(dx - (rw - 1) / 2.0) / max(0.5, rw / 2.0)
            if t > 0.85 and dist_center > (1.0 - (t - 0.85) / 0.15):
                px[x0 + dx, y0 + dy] = (0, 0, 0, 0)
                continue
            mid = dx == rw // 2
            if dx == 0 or dx == rw - 1:
                c = GOLD_MID if dy % 2 == 0 else GOLD_DARK
            elif mid:
                c = GOLD_BRIGHT if dy % 3 == 0 else GOLD_DARK
            else:
                r = int(ROBE_MID[0] * (1 - t) + ROBE_SHADE[0] * t)
                g = int(ROBE_MID[1] * (1 - t) + ROBE_SHADE[1] * t)
                b = int(ROBE_MID[2] * (1 - t) + ROBE_SHADE[2] * t)
                c = (r, g, b, 255)
            if dy in (rh // 3, (rh * 2) // 3) and abs(dx - rw // 2) <= 1:
                c = GOLD_BRIGHT
            px[x0 + dx, y0 + dy] = c


def paint_solid(px, rect, hi, mid, dark, vert_grain=False):
    x0, y0, rw, rh = rect
    for dy in range(rh):
        for dx in range(rw):
            if dy == 0 and rh >= 2:
                c = hi
            elif dy == rh - 1 and rh >= 2:
                c = dark
            elif dx == 0 or dx == rw - 1:
                c = dark if rng.random() < 0.5 else mid
            else:
                c = mid
            if vert_grain and dx % 2 == 0:
                c = (max(0, c[0] - 12), max(0, c[1] - 12), max(0, c[2] - 10), 255)
            px[x0 + dx, y0 + dy] = jitter(c, 5)


def paint_hair(px, rect):
    x0, y0, rw, rh = rect
    for dy in range(rh):
        t = dy / max(1, rh - 1)
        for dx in range(rw):
            if t > 0.78 and dx % 2 == 1 and rng.random() < 0.55:
                px[x0 + dx, y0 + dy] = (0, 0, 0, 0)
                continue
            c = HAIR_HI if (dx + dy // 3) % 3 == 0 else (HAIR_MID if dx % 2 == 0 else HAIR_DARK)
            px[x0 + dx, y0 + dy] = jitter(c, 6)


def paint_skull_face(px, glow_px, rect, eye_col=VOID_BLACK, eye_hi=None):
    x0, y0, rw, rh = rect
    paint_solid(px, rect, BONE_HI, BONE_MID, BONE_DARK)
    # Recessed deep black brow shadow & cheek hollows
    if rw >= 7 and rh >= 7:
        for dx in range(1, rw - 1):
            px[x0 + dx, y0] = BONE_DARK
        ey = y0 + 2
        for ex in (x0 + 1, x0 + rw - 3):
            px[ex, ey] = VOID_BLACK
            px[ex + 1, ey] = VOID_BLACK
            px[ex, ey + 1] = eye_col
            px[ex + 1, ey + 1] = eye_hi if eye_hi else eye_col
            if eye_hi:
                glow_px[ex, ey + 1] = eye_col
                glow_px[ex + 1, ey + 1] = eye_hi
        # Cheekbone highlight
        px[x0 + 1, ey + 2] = BONE_HI
        px[x0 + rw - 2, ey + 2] = BONE_HI
        # Nasal cavity
        nx = x0 + rw // 2 - 1
        px[nx, ey + 2] = VOID_BLACK
        px[nx + 1, ey + 2] = VOID_BLACK
        # Grinning skeletal teeth row
        ty = y0 + rh - 2
        for dx in range(1, rw - 1):
            px[x0 + dx, ty] = BONE_HI if dx % 2 == 0 else VOID_BLACK
            if ty + 1 < y0 + rh:
                px[x0 + dx, ty + 1] = BONE_MID if dx % 2 == 0 else BONE_DARK


def paint_tome_face(px, rect, fname):
    x0, y0, rw, rh = rect
    if fname in ("east", "west", "south"):
        # Pages edge peeking out!
        if fname == "west":
            paint_solid(px, rect, TOME_PAGE, ROBE_SHADE, ROBE_DARK)
            return
    paint_solid(px, rect, TOME_RED, TOME_RED, TOME_DARK)
    if rw >= 4 and rh >= 5:
        # Silver clasp emblem in center of crimson cover
        cx, cy = x0 + rw // 2, y0 + rh // 2
        px[cx, cy] = SILVER_HI
        px[cx - 1, cy] = SILVER_HI
        px[cx, cy - 1] = SILVER_HI
        px[cx, cy + 1] = SILVER_HI
        for dx in range(rw):
            px[x0 + dx, y0] = GOLD_MID
            px[x0 + dx, y0 + rh - 1] = GOLD_DARK


def paint_blade(px, glow_px, rect, is_tip=False):
    x0, y0, rw, rh = rect
    for dy in range(rh):
        for dx in range(rw):
            edge = dx == 0 or dx == rw - 1
            mid = dx == rw // 2
            if mid and not (is_tip and dy == 0):
                c = SOUL_WHITE if dy % 3 == 0 else GOLD_BRIGHT
                px[x0 + dx, y0 + dy] = c
                if dy % 3 == 0:
                    glow_px[x0 + dx, y0 + dy] = SOUL_CYAN
            elif edge:
                px[x0 + dx, y0 + dy] = SILVER_HI
            else:
                px[x0 + dx, y0 + dy] = jitter((58, 56, 54, 255), 5)


def paint_torso_ribs(px, rect):
    x0, y0, rw, rh = rect
    paint_solid(px, rect, FLESH_MID, FLESH_DARK, VOID_BLACK, vert_grain=True)
    # FIXED BUG: previously wrote to `px[dx, ry]` without `x0 +`, stamping ribs onto the leg texture!
    if rw >= 6 and rh >= 8:
        cx = rw // 2
        for dy in range(2, rh - 4, 2):
            for dx in range(1, rw - 1):
                dist = abs(dx - cx)
                if dist == 0:
                    px[x0 + dx, y0 + dy] = GOLD_BRIGHT if dy % 4 == 2 else BONE_DARK
                elif dist <= 4 or dy <= 8:
                    px[x0 + dx, y0 + dy] = BONE_HI if dy <= 6 else BONE_MID
                    if dy + 1 < rh and dist >= 3:
                        px[x0 + dx, y0 + dy + 1] = BONE_DARK


def make_model():
    img = Image.new("RGBA", (TEX_W, TEX_H), (0, 0, 0, 0))
    glow = Image.new("RGBA", (TEX_W, TEX_H), (0, 0, 0, 0))
    px = img.load()
    glow_px = glow.load()
    packer = ShelfPacker(TEX_W, TEX_H)
    bones_map: dict[str, dict] = {}

    def ensure_bone(name, pivot, parent=None, rotation=None):
        b = {"name": name, "pivot": pivot, "cubes": []}
        if parent:
            b["parent"] = parent
        if rotation:
            b["rotation"] = rotation
        bones_map[name] = b

    def add_cube(bone_name, origin, size, style="bone", pivot=None, rotation=None, inflate=0.0):
        w, h, d = [int(s) for s in size]
        u, v = packer.alloc(2 * (w + d), d + h)
        for fname, rect in box_faces(u, v, w, h, d).items():
            if style == "robe":
                paint_robe(px, glow_px, rect, tatter=False, gold_emb=True)
            elif style == "robe_tatter":
                paint_robe(px, glow_px, rect, tatter=True, gold_emb=True)
            elif style == "robe_dark":
                paint_robe(px, glow_px, rect, tatter=True, dark_under=True)
            elif style == "tabard":
                paint_tabard_chain(px, glow_px, rect)
            elif style == "bone":
                paint_solid(px, rect, BONE_HI, BONE_MID, BONE_DARK)
            elif style == "flesh":
                paint_solid(px, rect, FLESH_LINE, FLESH_MID, FLESH_DARK, vert_grain=True)
            elif style == "chest_ribs":
                if fname == "north":
                    paint_torso_ribs(px, rect)
                else:
                    paint_solid(px, rect, FLESH_LINE, FLESH_MID, FLESH_DARK, vert_grain=True)
            elif style == "gold":
                paint_solid(px, rect, GOLD_BRIGHT, GOLD_MID, GOLD_DARK)
            elif style == "bronze":
                paint_solid(px, rect, BRONZE_HI, BRONZE_MID, BRONZE_DARK, vert_grain=True)
            elif style == "hair":
                paint_hair(px, rect)
            elif style == "skull_main":
                if fname == "north":
                    # Deep hollow sockets with subtle cold glint (true to reference image!)
                    paint_skull_face(px, glow_px, rect, VOID_BLACK, SOUL_CYAN)
                else:
                    paint_solid(px, rect, BONE_HI, BONE_MID, BONE_DARK)
            elif style == "skull_fire":
                if fname == "north":
                    paint_skull_face(px, glow_px, rect, EMBER_MID, EMBER_HI)
                else:
                    paint_solid(px, rect, BONE_MID, BONE_DARK, (90, 74, 52, 255))
            elif style == "skull_wither":
                if fname == "north":
                    paint_skull_face(px, glow_px, rect, SOUL_CYAN, SOUL_WHITE)
                else:
                    paint_solid(px, rect, BONE_MID, BONE_DARK, (90, 74, 52, 255))
            elif style == "tome":
                paint_tome_face(px, rect, fname)
            elif style == "orb":
                paint_solid(px, rect, SOUL_WHITE, SOUL_CYAN, GOLD_MID)
                x0, y0, rw, rh = rect
                for dy in range(rh):
                    for dx in range(rw):
                        glow_px[x0 + dx, y0 + dy] = px[x0 + dx, y0 + dy]
            elif style == "blade":
                paint_blade(px, glow_px, rect)
            elif style == "blade_tip":
                paint_blade(px, glow_px, rect, is_tip=True)

        cube = {"origin": origin, "size": [w, h, d], "uv": [u, v]}
        if inflate != 0.0:
            cube["inflate"] = inflate
        if pivot is not None:
            cube["pivot"] = pivot
        if rotation is not None:
            cube["rotation"] = rotation
        bones_map[bone_name]["cubes"].append(cube)

    # =========================================================================
    # TALL GOTHIC IVORY LICH SOVEREIGN (~74 px tall, grounded regal robe silhouette)
    # =========================================================================
    ensure_bone("root", [0, 0, 0])
    ensure_bone("body", [0, 34, 0], parent="root")

    # ---- Feet & Legs (bone feet, ornate knee-guards peeking through dark under-robe!) ----
    ensure_bone("leg_left", [-5, 30, 0], parent="body")
    add_cube("leg_left", [-6, 15, -2], [3, 15, 3], style="bone")
    add_cube("leg_left", [-7, 15, -3], [5, 5, 4], style="bronze")          # ornate bronze knee dome!
    add_cube("leg_left", [-6, 3, -2], [3, 12, 3], style="bone")
    add_cube("leg_left", [-7, 0, -5], [5, 3, 7], style="bone")            # broad strapped skeletal foot
    add_cube("leg_left", [-7, 1, -4], [5, 1, 5], style="bronze")          # sandal strap

    ensure_bone("leg_right", [5, 30, 0], parent="body")
    add_cube("leg_right", [3, 15, -2], [3, 15, 3], style="bone")
    add_cube("leg_right", [2, 15, -3], [5, 5, 4], style="bronze")
    add_cube("leg_right", [3, 3, -2], [3, 12, 3], style="bone")
    add_cube("leg_right", [2, 0, -5], [5, 3, 7], style="bone")
    add_cube("leg_right", [2, 1, -4], [5, 1, 5], style="bronze")

    # ---- Split Sweeping Priest Robe Skirts (dark inner under-robe + flaring ivory outer halves!) ----
    ensure_bone("robe_skirt", [0, 32, 0], parent="body")
    # Dark inner skirt
    add_cube("robe_skirt", [-8, 1, -3], [16, 30, 7], style="robe_dark")
    # Left sweeping tattered ivory skirt panel (Blockbench Bedrock: +rz flares bottom OUTWARD to -X!)
    add_cube("robe_skirt", [-12, 0, -5], [6, 32, 10], style="robe_tatter", pivot=[-8, 32, 0], rotation=[0, 0, 11])
    # Right sweeping tattered ivory skirt panel (-rz flares bottom OUTWARD to +X!)
    add_cube("robe_skirt", [6, 0, -5], [6, 32, 10], style="robe_tatter", pivot=[8, 32, 0], rotation=[0, 0, -11])
    # Center long ornate gold-chained tabard!
    add_cube("robe_skirt", [-2, 6, -5], [4, 27, 1], style="tabard")

    # ---- Back sweeping cape (matches reference trailing white vestments!) ----
    ensure_bone("cape", [0, 52, 4], parent="body", rotation=[8, 0, 0])
    add_cube("cape", [-12, 1, 4], [24, 51, 2], style="robe_tatter")

    # ---- Mummified Black Torso + Exposed Ivory Ribcage + Ornate Belt + Crimson Grimoire! ----
    ensure_bone("torso", [0, 32, 0], parent="body")
    add_cube("torso", [-6, 32, -4], [12, 20, 8], style="chest_ribs")
    # Crisp protruding 3D ivory rib arches & gold sternum brooch (clearly readable in MC lighting!)
    for ry, rw in [(41, 6), (44, 7), (47, 7)]:
        add_cube("torso", [-rw, ry, -5.2], [rw * 2, 1, 1], style="bone")
    add_cube("torso", [-2, 47, -5.3], [4, 4, 2], style="gold")
    add_cube("torso", [-7, 30, -4], [14, 3, 8], style="gold")

    # CRIMSON GRIMOIRE cleanly OUTSIDE the flaring left robe skirt!
    ensure_bone("grimoire", [9, 29, -4], parent="torso", rotation=[0, -16, -8])
    add_cube("grimoire", [8, 22, -7], [5, 7, 2], style="tome")
    add_cube("grimoire", [8, 28, -6], [1, 3, 1], style="gold")

    # ---- ICONIC 3-TIERED IVORY & GOLD MANTLE (flipped rz signs -> FLARES WIDE OUTWARD in MC!) ----
    # Tier 3 (longest sweeping mantle skirt)
    add_cube("torso", [-16, 40, -5], [6, 13, 10], style="robe_tatter", pivot=[-11, 52, 0], rotation=[0, 0, 18])
    add_cube("torso", [10, 40, -5], [6, 13, 10], style="robe_tatter", pivot=[11, 52, 0], rotation=[0, 0, -18])
    # Tier 2 (middle layered shoulder capelet)
    add_cube("torso", [-15, 45, -5], [6, 9, 10], style="robe", pivot=[-10, 54, 0], rotation=[0, 0, 26])
    add_cube("torso", [9, 45, -5], [6, 9, 10], style="robe", pivot=[10, 54, 0], rotation=[0, 0, -26])
    # Tier 1 (upper cowl collar ring)
    add_cube("torso", [-13, 50, -5], [26, 4, 10], style="robe")

    # ---- Skull Head + Long Flowing Ash-White Hair + TRUE OPEN-FRONT IVORY HOOD! ----
    ensure_bone("main_head", [0, 54, 0], parent="torso")
    # Pale skeletal face clearly recessed inside the hood shadow!
    add_cube("main_head", [-4, 54, -4], [8, 9, 8], style="skull_main")
    # Open-front draped hood built from 4 separate panels (top roof, left wall, right wall, back wall!)
    add_cube("main_head", [-6, 63, -6], [12, 2, 12], style="robe")             # hood top overhanging brow
    add_cube("main_head", [-6, 53, -6], [2, 11, 12], style="robe")             # hood left drape
    add_cube("main_head", [4, 53, -6], [2, 11, 12], style="robe")              # hood right drape
    add_cube("main_head", [-4, 53, 4], [8, 11, 2], style="robe")               # hood back
    # Long flowing ash-white hair locks cascading cleanly down both sides of chest!
    add_cube("main_head", [-5, 43, -5], [2, 14, 2], style="hair")
    add_cube("main_head", [3, 43, -5], [2, 14, 2], style="hair")
    add_cube("main_head", [-6, 46, -4], [1, 11, 2], style="hair")
    add_cube("main_head", [5, 46, -4], [1, 11, 2], style="hair")

    # ---- Right Arm (-X in model facing -Z) relaxed natural outward hang! ----
    ensure_bone("arm_right", [-11, 49, 0], parent="torso", rotation=[-12, 0, 14])
    add_cube("arm_right", [-15, 36, -3], [6, 13, 6], style="robe_tatter")
    add_cube("arm_right", [-14, 34, -3], [4, 2, 5], style="gold")
    add_cube("arm_right", [-13, 30, -2], [3, 5, 3], style="bone")

    # ---- Left Arm (+X in model) relaxed graceful outward hang! ----
    ensure_bone("arm_left", [11, 49, 0], parent="torso", rotation=[-10, 0, -14])
    add_cube("arm_left", [9, 36, -3], [6, 13, 6], style="robe_tatter")     # wide sleeve
    add_cube("arm_left", [10, 34, -3], [4, 2, 5], style="gold")            # cuff
    add_cube("arm_left", [10, 28, -2], [3, 6, 3], style="bone")            # slender hanging bone hand!
    # 3 slender bone fingers
    add_cube("arm_left", [10, 25, -2], [1, 3, 1], style="bone")
    add_cube("arm_left", [12, 25, -2], [1, 3, 1], style="bone")
    add_cube("arm_left", [11, 25, 0], [1, 3, 1], style="bone")

    # ---- ORNATE GOTHIC BRONZE & GOLD STAFF (圣骸权杖, matching reference finial!) ----
    ensure_bone("floating_staff", [-16, 26, -4], parent="torso")
    add_cube("floating_staff", [-17, 0, -5], [2, 54, 2], style="bronze")   # tall slim bronze shaft
    add_cube("floating_staff", [-18, 22, -6], [4, 3, 4], style="gold")     # mid ring node
    add_cube("floating_staff", [-18, 42, -6], [4, 2, 4], style="gold")     # collar ring
    add_cube("floating_staff", [-19, 52, -7], [6, 3, 6], style="gold")     # wide finial base
    # Filigree crown arches & triple Gothic spires!
    add_cube("floating_staff", [-21, 55, -5], [2, 8, 2], style="gold")
    add_cube("floating_staff", [-13, 55, -5], [2, 8, 2], style="gold")
    add_cube("floating_staff", [-20, 62, -5], [8, 2, 2], style="gold")
    add_cube("floating_staff", [-17, 64, -5], [2, 6, 2], style="gold")     # central spire!
    add_cube("floating_staff", [-21, 63, -5], [1, 4, 1], style="gold")
    add_cube("floating_staff", [-12, 63, -5], [1, 4, 1], style="gold")
    ensure_bone("staff_orb", [-16, 58, -4], parent="floating_staff")
    add_cube("staff_orb", [-18, 56, -6], [4, 4, 4], style="orb")

    # ---- Compatible secondary weapons for v0.2.0 boss mechanics (ZERO overlap!) ----
    # Dual floating ethereal skulls spaced cleanly wide & high above staff/sword
    for side, sx, st in (("left", -30, "skull_fire"), ("right", 30, "skull_wither")):
        bn = f"floating_skull_{side}"
        ensure_bone(bn, [sx, 68, -1], parent="torso")
        add_cube(bn, [sx - 3, 65, -4], [7, 7, 7], style=st)
        add_cube(bn, [sx - 2, 63, -4], [5, 2, 5], style="bone")

    # Floating sanctified antique-gold & iron greatsword on opposite flank (+X = 30)
    ensure_bone("floating_greatsword", [30, 14, 0], parent="torso")
    add_cube("floating_greatsword", [29, 8, -1], [2, 11, 2], style="bronze")
    add_cube("floating_greatsword", [28, 5, -2], [4, 3, 4], style="gold")
    add_cube("floating_greatsword", [25, 19, -2], [10, 3, 4], style="gold")
    add_cube("floating_greatsword", [27, 22, -1], [6, 24, 2], style="blade")
    add_cube("floating_greatsword", [28, 46, -1], [4, 7, 2], style="blade_tip")
    add_cube("floating_greatsword", [29, 53, -1], [2, 4, 2], style="blade_tip")

    geo = {
        "format_version": "1.12.0",
        "minecraft:geometry": [
            {
                "description": {
                    "identifier": "geometry.reincarnated_wither",
                    "texture_width": TEX_W,
                    "texture_height": TEX_H,
                    "visible_bounds_width": 8.0,
                    "visible_bounds_height": 6.5,
                    "visible_bounds_offset": [0, 2.75, 0],
                },
                "bones": list(bones_map.values()),
            }
        ],
    }

    import json as _json
    animations = {
        "format_version": "1.8.0",
        "animations": {
            "animation.reincarnated_wither.idle": {
                "loop": True,
                "animation_length": 4.0,
                "bones": {
                    "body": {"position": {"0.0": [0, 0, 0], "2.0": [0, 2.2, 0], "4.0": [0, 0, 0]}},
                    "cape": {"rotation": {"0.0": [8, 0, 0], "2.0": [15, 0, 0], "4.0": [8, 0, 0]}},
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
                    "cape": {"rotation": {"0.0": [8, 0, 0], "0.75": [22, 0, 0], "1.7": [18, 0, 0], "2.2": [8, 0, 0]}},
                    "staff_orb": {"scale": {"0.0": [1, 1, 1], "0.6": [1.9, 1.9, 1.9], "1.7": [1.7, 1.7, 1.7], "2.2": [1, 1, 1]}},
                },
            },
            "animation.reincarnated_wither.ranged_shield": {
                "loop": False,
                "animation_length": 1.6,
                "bones": {
                    "body": {"position": {"0.0": [0, 0, 0], "0.5": [0, 4.0, 0], "1.2": [0, 4.0, 0], "1.6": [0, 0, 0]}},
                    "arm_right": {"rotation": {"0.0": [-12, 0, 14], "0.45": [80, 0, 14], "1.2": [80, 0, 14], "1.6": [-12, 0, 14]}},
                    "arm_left": {"rotation": {"0.0": [-10, 0, -14], "0.45": [80, 0, -14], "1.2": [80, 0, -14], "1.6": [-10, 0, -14]}},
                    "cape": {"rotation": {"0.0": [8, 0, 0], "0.5": [22, 0, 0], "1.6": [8, 0, 0]}},
                },
            },
            "animation.reincarnated_wither.sword_cleave": {
                "loop": False,
                "animation_length": 1.35,
                "bones": {
                    "body": {"rotation": {"0.0": [0, 0, 0], "0.42": [-6, -12, 0], "0.60": [10, 14, 0], "0.84": [8, 12, 0], "1.35": [0, 0, 0]}},
                    "arm_left": {"rotation": {"0.0": [-10, 0, -14], "0.42": [-25, 0, -18], "0.60": [85, 0, -10], "0.84": [78, 0, -8], "1.35": [-10, 0, -14]}},
                    "cape": {"rotation": {"0.0": [8, 0, 0], "0.60": [28, 0, 0], "1.35": [8, 0, 0]}},
                },
            },
        },
    }

    OUT_DIR.mkdir(parents=True, exist_ok=True)
    (OUT_DIR / "reincarnated_wither.geo.json").write_text(_json.dumps(geo, indent=2), encoding="utf-8")
    img.save(OUT_DIR / "reincarnated_wither.png")
    glow.save(OUT_DIR / "reincarnated_wither_glowmask.png")
    (OUT_DIR / "reincarnated_wither.animation.json").write_text(_json.dumps(animations, indent=2), encoding="utf-8")

    # Copy straight into the Forge mod resources!
    res = Path(r"d:\antigravity\Work\mod_project\src\main\resources\assets\twelvetrials")
    (res / "geo" / "nether_sovereign.geo.json").write_text(_json.dumps(geo, indent=2), encoding="utf-8")
    (res / "animations" / "nether_sovereign.animation.json").write_text(_json.dumps(animations, indent=2), encoding="utf-8")
    img.save(res / "textures" / "entity" / "nether_sovereign.png")
    glow.save(res / "textures" / "entity" / "nether_sovereign_glowmask.png")

    sheet = Image.new("RGBA", (540 * 4, 620), (14, 13, 14, 255))
    sheet.paste(render_view(geo, img, glow, 0, -5, 540, 620), (0, 0))
    sheet.paste(render_view(geo, img, glow, -28, -8, 540, 620), (540, 0))
    sheet.paste(render_view(geo, img, glow, 72, -6, 540, 620), (1080, 0))
    sheet.paste(render_view(geo, img, glow, 155, -8, 540, 620), (1620, 0))
    out_path = OUT_DIR / "preview_v6_ivory_lich.png"
    sheet.save(out_path)
    print(f"[EXPORTED v6 -> mod_project] atlas={packer.y + packer.row_h}/{TEX_H}")
    return 0


def rot_xyz(v, rx, ry, rz):
    x, y, z = v
    if rx:
        a = math.radians(rx)
        c, s = math.cos(a), math.sin(a)
        y, z = y * c - z * s, y * s + z * c
    if ry:
        a = math.radians(ry)
        c, s = math.cos(a), math.sin(a)
        x, z = x * c + z * s, -x * s + z * c
    if rz:
        a = math.radians(rz)
        c, s = math.cos(a), math.sin(a)
        x, y = x * c - y * s, x * s + y * c
    return [x, y, z]


def apply_chain(pt, transforms):
    p = list(pt)
    for piv, rot in transforms:
        p = [p[i] - piv[i] for i in range(3)]
        p = rot_xyz(p, rot[0], rot[1], rot[2])
        p = [p[i] + piv[i] for i in range(3)]
    return p


def avg_color_for_face(img_px, rect):
    x0, y0, rw, rh = rect
    rs = gs = bs = a_sum = n = 0
    for dy in range(rh):
        for dx in range(rw):
            r, g, b, a = img_px[x0 + dx, y0 + dy]
            if a > 20:
                rs += r
                gs += g
                bs += b
                a_sum += a
                n += 1
    return (rs // n, gs // n, bs // n, a_sum // n) if n else None


def render_view(geo, img, glow, yaw_deg: float, pitch_deg: float, w_px: int, h_px: int) -> Image.Image:
    canvas = Image.new("RGBA", (w_px, h_px), (16, 15, 16, 255))
    glow_layer = Image.new("RGBA", (w_px, h_px), (0, 0, 0, 0))
    draw = ImageDraw.Draw(canvas, "RGBA")
    gdraw = ImageDraw.Draw(glow_layer, "RGBA")
    img_px = img.load()
    glow_px = glow.load()
    bones = geo["minecraft:geometry"][0]["bones"]
    bmap = {b["name"]: b for b in bones}

    def bone_transforms(bname):
        chain = []
        cur = bname
        while cur:
            b = bmap[cur]
            if "rotation" in b:
                chain.append((b["pivot"], b["rotation"]))
            cur = b.get("parent")
        return chain

    light_dir = (-0.42, 0.72, -0.55)
    ld_len = math.sqrt(sum(c * c for c in light_dir))
    light_dir = tuple(c / ld_len for c in light_dir)
    quads = []
    center_y = 35.0
    scale = h_px / 106.0

    def project(pt):
        x, y, z = pt[0], pt[1] - center_y, pt[2]
        x, y, z = rot_xyz((x, y, z), 0, yaw_deg, 0)
        x, y, z = rot_xyz((x, y, z), pitch_deg, 0, 0)
        fov = 165.0
        persp = fov / (fov + z + 52.0)
        return (w_px * 0.5 + x * scale * persp, h_px * 0.52 - y * scale * persp), z

    gx, gy = project((0, 0, 0))[0]
    draw.ellipse([gx - 68, gy - 12, gx + 68, gy + 12], fill=(6, 5, 6, 195))

    for b in bones:
        bt = bone_transforms(b["name"])
        for c in b.get("cubes", []):
            ox, oy, oz = c["origin"]
            w, h, d = c["size"]
            inf = c.get("inflate", 0.0)
            x0, y0, z0 = ox - inf, oy - inf, oz - inf
            x1, y1, z1 = ox + w + inf, oy + h + inf, oz + d + inf
            u, v = c["uv"]
            faces_uv = box_faces(u, v, w, h, d)
            tchain = ([(c["pivot"], c["rotation"])] if "rotation" in c else []) + bt
            face_defs = [
                ("north", [(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0)]),
                ("south", [(x1, y0, z1), (x0, y0, z1), (x0, y1, z1), (x1, y1, z1)]),
                ("east", [(x1, y0, z0), (x1, y0, z1), (x1, y1, z1), (x1, y1, z0)]),
                ("west", [(x0, y0, z1), (x0, y0, z0), (x0, y1, z0), (x0, y1, z1)]),
                ("up", [(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)]),
                ("down", [(x0, y0, z1), (x1, y0, z1), (x1, y0, z0), (x0, y0, z0)]),
            ]
            for fname, verts in face_defs:
                rect = faces_uv[fname]
                rw, rh = rect[2], rect[3]
                nx, ny = min(rw, 12), min(rh, 14)
                wverts = [apply_chain(pt, tchain) for pt in verts]
                e1 = [wverts[1][i] - wverts[0][i] for i in range(3)]
                e2 = [wverts[3][i] - wverts[0][i] for i in range(3)]
                norm = (
                    -(e1[1] * e2[2] - e1[2] * e2[1]),
                    -(e1[2] * e2[0] - e1[0] * e2[2]),
                    -(e1[0] * e2[1] - e1[1] * e2[0]),
                )
                nlen = math.sqrt(sum(k * k for k in norm)) or 1.0
                norm = tuple(k / nlen for k in norm)
                cnorm = rot_xyz(norm, 0, yaw_deg, 0)
                cnorm = rot_xyz(cnorm, pitch_deg, 0, 0)
                if cnorm[2] >= 0.14:
                    continue
                shade = 0.68 + 0.40 * max(0.0, sum(norm[i] * light_dir[i] for i in range(3)))

                def bilerp(s, t):
                    tt = 1.0 - t
                    return [
                        wverts[0][i] * (1 - s) * (1 - tt)
                        + wverts[1][i] * s * (1 - tt)
                        + wverts[2][i] * s * tt
                        + wverts[3][i] * (1 - s) * tt
                        for i in range(3)
                    ]

                sx_step = max(1, math.ceil(rw / nx))
                sy_step = max(1, math.ceil(rh / ny))
                for py_i in range(0, rh, sy_step):
                    for px_i in range(0, rw, sx_step):
                        sx1 = min(rw, px_i + sx_step)
                        sy1 = min(rh, py_i + sy_step)
                        sr = (rect[0] + px_i, rect[1] + py_i, sx1 - px_i, sy1 - py_i)
                        col = avg_color_for_face(img_px, sr)
                        if not col or col[3] < 24:
                            continue
                        gcol = avg_color_for_face(glow_px, sr)
                        em = gcol is not None and gcol[3] > 20
                        s0, s1 = px_i / rw, sx1 / rw
                        t0, t1 = py_i / rh, sy1 / rh
                        q3d = [bilerp(s0, t0), bilerp(s1, t0), bilerp(s1, t1), bilerp(s0, t1)]
                        pts2d, zs = [], 0.0
                        for vp in q3d:
                            p2, pz = project(vp)
                            pts2d.append(p2)
                            zs += pz
                        fc = col if em else (
                            int(min(255, col[0] * shade)),
                            int(min(255, col[1] * shade)),
                            int(min(255, col[2] * shade)),
                            col[3],
                        )
                        quads.append((zs / 4.0, pts2d, fc, gcol if em else None))

    quads.sort(key=lambda item: item[0], reverse=True)
    for _, pts2d, fc, gcol in quads:
        draw.polygon(pts2d, fill=fc)
        if gcol:
            gdraw.polygon(pts2d, fill=(gcol[0], gcol[1], gcol[2], 185))

    canvas = Image.alpha_composite(canvas, glow_layer.filter(ImageFilter.GaussianBlur(radius=5)))
    return Image.alpha_composite(canvas, glow_layer)


if __name__ == "__main__":
    raise SystemExit(make_model())
