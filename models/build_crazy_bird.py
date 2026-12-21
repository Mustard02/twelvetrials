"""Crazy Bird (疯狂大鸟) — GeckoLib 4 high-craft 512x512 box_uv model, texture, glowmask & animation generator.

Generates:
  - geo/crazy_bird.geo.json + textures/entity/crazy_bird.png + crazy_bird_glowmask.png + animations/crazy_bird.animation.json
  - geo/crazy_chick.geo.json + textures/entity/crazy_chick.png + animations/crazy_chick.animation.json
  - geo/crazy_egg.geo.json + textures/entity/crazy_egg.png + animations/crazy_egg.animation.json
  - textures/item/crazy_bird_feather.png + textures/entity/bird_droppings.png
"""

from __future__ import annotations

import json
import math
import random
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "mod_project" / "src" / "main" / "resources" / "assets" / "twelvetrials"

rng = random.Random(20261221)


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


def jitter(c, amt: int = 8):
    if c[3] == 0:
        return c
    d = rng.randint(-amt, amt)
    return (
        max(0, min(255, c[0] + d)),
        max(0, min(255, c[1] + d)),
        max(0, min(255, c[2] + d)),
        c[3],
    )


def box_faces(u: int, v: int, w: int, h: int, d: int):
    return {
        "up": (u + d, v, w, d),
        "down": (u + d + w, v, w, d),
        "east": (u, v + d, d, h),
        "north": (u + d, v + d, w, h),
        "west": (u + d + w, v + d, d, h),
        "south": (u + 2 * d + w, v + d, w, h),
    }


class BoxUVAtlas:
    """Packs standard Bedrock box_uv cubes at 2x HD pixel density."""

    def __init__(self, uv_w: int, uv_h: int, scale: int = 2):
        self.uv_w = uv_w
        self.uv_h = uv_h
        self.scale = scale
        self.img = Image.new("RGBA", (uv_w * scale, uv_h * scale), (0, 0, 0, 0))
        self.glow = Image.new("RGBA", (uv_w * scale, uv_h * scale), (0, 0, 0, 0))
        self.px = self.img.load()
        self.gpx = self.glow.load()
        self.x = 2
        self.y = 2
        self.row_h = 0

    def alloc_box(self, size: list[float]) -> tuple[int, int, int, int, int]:
        w = max(1, int(math.ceil(size[0])))
        h = max(1, int(math.ceil(size[1])))
        d = max(1, int(math.ceil(size[2])))
        bw = 2 * d + 2 * w
        bh = d + h
        pad = 2
        if self.x + bw + pad > self.uv_w:
            self.x = 2
            self.y += self.row_h + pad
            self.row_h = 0
        if self.y + bh + pad > self.uv_h:
            raise RuntimeError(f"Atlas overflow at ({self.x},{self.y}) needing {bw}x{bh}")
        u, v = self.x, self.y
        self.x += bw + pad
        self.row_h = max(self.row_h, bh)
        return u, v, w, h, d

    def fill_face(self, rect, fn, glow_fn=None):
        u, v, w, h = rect
        s = self.scale
        pw, ph = w * s, h * s
        x0, y0 = u * s, v * s
        for dy in range(ph):
            for dx in range(pw):
                c = fn(dx, dy, pw, ph)
                if c is not None:
                    self.px[x0 + dx, y0 + dy] = c
                if glow_fn is not None:
                    gc = glow_fn(dx, dy, pw, ph)
                    if gc is not None:
                        self.gpx[x0 + dx, y0 + dy] = gc

    def fill_box(self, u, v, w, h, d, fn, face_overrides=None, glow_overrides=None):
        faces = box_faces(u, v, w, h, d)
        face_overrides = face_overrides or {}
        glow_overrides = glow_overrides or {}
        for name, rect in faces.items():
            f = face_overrides.get(name, fn)
            gf = glow_overrides.get(name)
            self.fill_face(rect, f, gf)


# ---- Palette faithful to Crazy Bird concept art ----
FEATH_GOLD_HI = rgb("#DEC25E")
FEATH_GOLD_MD = rgb("#C19E43")
FEATH_GOLD_SH = rgb("#94742E")
FEATH_BROWN_MD = rgb("#6F5230")
FEATH_BROWN_DK = rgb("#4A341D")
FEATH_SLATE_HI = rgb("#7C8C94")
FEATH_SLATE_MD = rgb("#566670")
FEATH_SLATE_DK = rgb("#3A454D")
FEATH_WHITE = rgb("#EFECE1")
FEATH_CREAM = rgb("#DCD4BE")

BEAK_HI = rgb("#F5A62E")
BEAK_MD = rgb("#DA7D18")
BEAK_DK = rgb("#9E4D0E")
MOUTH_DK = rgb("#5B1A18")
TONGUE_PK = rgb("#B44446")

GOLD_SP = rgb("#FFF099")
GOLD_HI = rgb("#F1C442")
GOLD_MD = rgb("#C99220")
GOLD_DK = rgb("#7A5210")

RUBY_HI = rgb("#FF5252")
RUBY_MD = rgb("#D62222")
RUBY_DK = rgb("#7C0D12")

IRON_HI = rgb("#9EA5B0")
IRON_MD = rgb("#6C737E")
IRON_DK = rgb("#3E434B")

LEATH_HI = rgb("#7E4F2C")
LEATH_MD = rgb("#5A341B")
LEATH_DK = rgb("#392010")

ROPE_HI = rgb("#B99660")
ROPE_MD = rgb("#8E6B3E")
ROPE_DK = rgb("#5F4423")

VINE_HI = rgb("#5A8E38")
VINE_MD = rgb("#3B6924")

CLAW_HI = rgb("#E89A38")
CLAW_MD = rgb("#C4731E")
CLAW_DK = rgb("#7E4312")

EYE_WHITE = rgb("#FAFAFA")
EYE_SH = rgb("#D8DADF")
PUPIL_BK = rgb("#14151A")
BONE_WH = rgb("#EDE8D8")
BONE_SH = rgb("#C6BEAA")


def feather_fn(base_hi, base_md, base_dk, accent=None):
    def fn(x, y, w, h):
        # Overlapping feather scallop pattern
        ty = y / max(1, h - 1)
        row = (y // 4)
        col = ((x + (row % 2) * 3) // 6)
        local_y = y % 4
        if local_y == 3:
            c = base_dk
        elif local_y == 0:
            c = mix(base_hi, base_md, ty * 0.6)
        else:
            c = mix(base_md, base_dk, ty * 0.45)
        if accent is not None and ((row * 7 + col * 13) % 11 == 0):
            c = mix(c, accent, 0.55)
        return jitter(c, 7)
    return fn


def solid_bevel_fn(hi, md, dk, noise_amt=5):
    def fn(x, y, w, h):
        if x == 0 or y == 0:
            c = hi
        elif x == w - 1 or y == h - 1:
            c = dk
        else:
            c = mix(hi, md, y / max(1, h - 1))
        return jitter(c, noise_amt)
    return fn


def rope_fn(x, y, w, h):
    stripe = ((x + y) // 3) % 3
    if stripe == 0:
        return jitter(ROPE_HI, 5)
    elif stripe == 1:
        return jitter(ROPE_MD, 5)
    return jitter(ROPE_DK, 4)


def build_crazy_bird():
    atlas = BoxUVAtlas(256, 256, scale=2)
    bones: list[dict] = []

    def add_bone(name: str, pivot: list[float], parent: str | None = None, rotation: list[float] | None = None):
        b = {"name": name, "pivot": pivot, "cubes": []}
        if parent:
            b["parent"] = parent
        if rotation:
            b["rotation"] = rotation
        bones.append(b)
        return b

    def add_cube(bone, origin, size, paint_fn, face_overrides=None, glow_overrides=None, rotation=None, pivot=None, inflate=0.0):
        u, v, w, h, d = atlas.alloc_box(size)
        atlas.fill_box(u, v, w, h, d, paint_fn, face_overrides, glow_overrides)
        cube = {"origin": origin, "size": size, "uv": [u, v]}
        if rotation is not None:
            cube["rotation"] = rotation
        if pivot is not None:
            cube["pivot"] = pivot
        if inflate != 0.0:
            cube["inflate"] = inflate
        bone["cubes"].append(cube)

    # Root & Body
    add_bone("root", [0, 0, 0])
    body = add_bone("body", [0, 22, 0], "root")

    # Main chunky bird torso (golden chest, slate-brown back, leather X-harness & buckle on front!)
    def torso_front_fn(x, y, w, h):
        nx = x / max(1, w - 1)
        ny = y / max(1, h - 1)
        # Base golden/brown belly feathers
        base = feather_fn(FEATH_GOLD_HI, FEATH_GOLD_MD, FEATH_BROWN_MD, FEATH_SLATE_MD)(x, y, w, h)
        # Lower belly darker brown
        if ny > 0.72:
            base = feather_fn(FEATH_BROWN_MD, FEATH_BROWN_DK, FEATH_BROWN_DK)(x, y, w, h)
        # Diagonal X leather harness straps
        d1 = abs(nx - ny)
        d2 = abs((1.0 - nx) - ny)
        if d1 < 0.11 or d2 < 0.11:
            base = jitter(LEATH_MD if (d1 < 0.07 or d2 < 0.07) else LEATH_DK, 5)
            # Mossy vine wrap bits on straps
            if (x + y) % 13 < 2 and 0.18 < ny < 0.75:
                base = jitter(VINE_HI, 6)
        # Center silver iron buckle
        if 0.40 <= nx <= 0.60 and 0.40 <= ny <= 0.60:
            if 0.45 <= nx <= 0.55 and 0.45 <= ny <= 0.55:
                base = jitter(LEATH_DK, 4)
            else:
                base = jitter(IRON_HI, 5)
        return base

    add_cube(
        body, [-9, 20, -7], [18, 22, 14],
        feather_fn(FEATH_SLATE_HI, FEATH_SLATE_MD, FEATH_BROWN_DK, FEATH_GOLD_MD),
        face_overrides={
            "north": torso_front_fn,
            "up": feather_fn(FEATH_GOLD_MD, FEATH_BROWN_MD, FEATH_BROWN_DK),
            "down": feather_fn(FEATH_BROWN_MD, FEATH_BROWN_DK, FEATH_BROWN_DK),
        },
    )
    # Fluffy chest collar / mossy neck ruff
    add_cube(body, [-8, 39, -7.5], [16, 4, 15], feather_fn(FEATH_BROWN_MD, FEATH_GOLD_SH, FEATH_BROWN_DK, VINE_MD))
    # Hanging pouches & bone charm on waist harness
    add_cube(body, [-9.5, 19, -7.5], [4, 5, 3], solid_bevel_fn(LEATH_HI, LEATH_MD, LEATH_DK))
    add_cube(body, [5.5, 19, -7.5], [4, 5, 3], solid_bevel_fn(LEATH_HI, LEATH_MD, LEATH_DK))
    add_cube(body, [3.0, 21, -8.2], [2, 6, 1.5], solid_bevel_fn(BONE_WH, BONE_SH, BONE_SH))
    add_cube(body, [-6.5, 22, -8.2], [1.8, 5, 1.5], solid_bevel_fn(BONE_WH, BONE_SH, BONE_SH))

    # ---- Head & Crazy Face ----
    head = add_bone("head", [0, 43, -1], "body")

    def face_front_fn(x, y, w, h):
        # Golden feathered face with iconic mismatched giant crazy eyes!
        base = feather_fn(FEATH_GOLD_HI, FEATH_GOLD_MD, FEATH_GOLD_SH, FEATH_SLATE_HI)(x, y, w, h)
        # Right eye (viewer left, smaller crazy eye)
        rx0, ry0, rx1, ry1 = int(w * 0.08), int(h * 0.20), int(w * 0.40), int(h * 0.62)
        # Left eye (viewer right, HUGE bulging crazy eye!)
        lx0, ly0, lx1, ly1 = int(w * 0.52), int(h * 0.14), int(w * 0.94), int(h * 0.66)
        if rx0 <= x <= rx1 and ry0 <= y <= ry1:
            # Dark eyelid border
            if x == rx0 or x == rx1 or y == ry0 or y == ry1:
                return FEATH_BROWN_DK
            # Pupil looking slightly inward-up
            if int(w * 0.24) <= x <= int(w * 0.34) and int(h * 0.32) <= y <= int(h * 0.48):
                return PUPIL_BK
            return EYE_WHITE if y < ry1 - 2 else EYE_SH
        if lx0 <= x <= lx1 and ly0 <= y <= ly1:
            if x == lx0 or x == lx1 or y == ly0 or y == ly1:
                return FEATH_BROWN_DK
            # Pupil looking slightly outward-down (goofy asymmetric crazy stare!)
            if int(w * 0.66) <= x <= int(w * 0.80) and int(h * 0.38) <= y <= int(h * 0.56):
                return PUPIL_BK
            return EYE_WHITE if y < ly1 - 2 else EYE_SH
        return base

    def face_glow_fn(x, y, w, h):
        # Subtle eerie glint in the pupils
        if (int(w * 0.26) <= x <= int(w * 0.30) and int(h * 0.35) <= y <= int(h * 0.40)) or \
           (int(w * 0.69) <= x <= int(w * 0.74) and int(h * 0.41) <= y <= int(h * 0.47)):
            return rgb("#FFDD55", 190)
        return None

    add_cube(
        head, [-7.5, 43, -7.5], [15, 14, 14],
        feather_fn(FEATH_GOLD_HI, FEATH_GOLD_MD, FEATH_SLATE_MD, FEATH_BROWN_MD),
        face_overrides={"north": face_front_fn},
        glow_overrides={"north": face_glow_fn},
    )

    # Crooked Golden Crown + Glowing Ruby Gem + Red Ribbon + Messy Top Feathers
    def crown_front_fn(x, y, w, h):
        nx = x / max(1, w - 1)
        ny = y / max(1, h - 1)
        if 0.40 <= nx <= 0.60 and 0.28 <= ny <= 0.78:
            return jitter(RUBY_HI if ny < 0.55 else RUBY_MD, 5)
        return solid_bevel_fn(GOLD_SP, GOLD_HI, GOLD_DK)(x, y, w, h)

    def crown_glow_fn(x, y, w, h):
        nx = x / max(1, w - 1)
        ny = y / max(1, h - 1)
        if 0.40 <= nx <= 0.60 and 0.28 <= ny <= 0.78:
            return rgb("#FF4040", 230)
        return None

    # Crown base band (slightly tilted for goofy king vibe!)
    add_cube(
        head, [-7, 56, -7], [14, 3.5, 13],
        solid_bevel_fn(GOLD_SP, GOLD_HI, GOLD_DK),
        face_overrides={"north": crown_front_fn},
        glow_overrides={"north": crown_glow_fn},
        rotation=[0, 0, -4], pivot=[0, 56, 0],
    )
    # Crown spires
    add_cube(head, [-2, 59, -7.2], [4, 3.5, 2], solid_bevel_fn(GOLD_SP, GOLD_HI, GOLD_MD), rotation=[0, 0, -4], pivot=[0, 56, 0])
    add_cube(head, [-6.8, 59, -6.8], [2.5, 2.5, 2], solid_bevel_fn(GOLD_HI, GOLD_MD, GOLD_DK), rotation=[0, 0, -4], pivot=[0, 56, 0])
    add_cube(head, [4.3, 59, -6.8], [2.5, 2.5, 2], solid_bevel_fn(GOLD_HI, GOLD_MD, GOLD_DK), rotation=[0, 0, -4], pivot=[0, 56, 0])
    # Red ribbon tails behind crown
    add_cube(head, [6.5, 53, 0], [5, 2, 1.5], solid_bevel_fn(RUBY_HI, RUBY_MD, RUBY_DK), rotation=[0, -18, 22], pivot=[6.5, 55, 0])
    add_cube(head, [6.5, 51, 1.5], [4.5, 1.6, 1.2], solid_bevel_fn(RUBY_MD, RUBY_DK, RUBY_DK), rotation=[0, -25, 38], pivot=[6.5, 53, 1.5])
    # Messy sticking-out crown feathers
    add_cube(head, [-3, 59, -2], [2.2, 6, 1.5], solid_bevel_fn(FEATH_BROWN_MD, FEATH_BROWN_DK, FEATH_BROWN_DK), rotation=[-12, 0, -18], pivot=[-2, 59, -2])
    add_cube(head, [1, 59, -1], [2.5, 7, 1.5], solid_bevel_fn(FEATH_WHITE, FEATH_CREAM, FEATH_BROWN_MD), rotation=[-8, 0, 22], pivot=[2, 59, -1])
    add_cube(head, [-0.5, 59, 1], [2.0, 5.5, 1.5], solid_bevel_fn(FEATH_GOLD_HI, FEATH_GOLD_MD, FEATH_BROWN_MD), rotation=[14, 0, 5], pivot=[0, 59, 1])

    # Beak (Upper & Hinged Lower)
    beak_upper = add_bone("beak_upper", [0, 49, -7.5], "head")
    add_cube(beak_upper, [-4, 47.5, -14.5], [8, 4.5, 7.5], solid_bevel_fn(BEAK_HI, BEAK_MD, BEAK_DK))
    # Hooked beak tip
    add_cube(beak_upper, [-3, 45.5, -15.5], [6, 3, 2.5], solid_bevel_fn(BEAK_MD, BEAK_DK, BEAK_DK))

    beak_lower = add_bone("beak_lower", [0, 46.5, -7.5], "head")
    add_cube(
        beak_lower, [-3.2, 44.0, -13.0], [6.4, 2.8, 6.0],
        solid_bevel_fn(BEAK_MD, BEAK_DK, BEAK_DK),
        face_overrides={"up": solid_bevel_fn(TONGUE_PK, MOUTH_DK, MOUTH_DK)},
    )

    # ---- Huge Layered Wings (Right = -X, Left = +X) ----
    wing_r = add_bone("wing_right", [-9, 40, 0], "body")
    # Right iron pauldron (concept art!)
    add_cube(wing_r, [-14, 37, -4.5], [6, 6, 9], solid_bevel_fn(IRON_HI, IRON_MD, IRON_DK))
    # Inner wing + rope coil
    add_cube(wing_r, [-26, 32, -3], [17, 11, 5], feather_fn(FEATH_SLATE_HI, FEATH_BROWN_MD, FEATH_BROWN_DK))
    add_cube(wing_r, [-22, 31.5, -3.6], [4, 12, 6.2], rope_fn)
    # Outer wing bone
    wing_r_tip = add_bone("wing_right_tip", [-26, 38, 0], "wing_right")
    add_cube(wing_r_tip, [-42, 33, -2.2], [17, 9, 4], feather_fn(FEATH_SLATE_HI, FEATH_SLATE_MD, FEATH_BROWN_DK))
    # Splayed primary flight feathers
    for idx, (fy, fz, flen, rotz) in enumerate([(38, -1, 14, -18), (35, -0.5, 16, -6), (32, 0, 15, 8), (29, 0.5, 13, 22)]):
        add_cube(
            wing_r_tip, [-42 - flen + 2, fy, fz - 1], [flen, 3.2, 2],
            solid_bevel_fn(FEATH_BROWN_MD, FEATH_SLATE_MD, FEATH_BROWN_DK),
            rotation=[0, 0, rotz], pivot=[-40, fy + 1.5, fz],
        )

    wing_l = add_bone("wing_left", [9, 40, 0], "body")
    # Left golden layered pauldron (concept art!)
    add_cube(wing_l, [8, 37, -4.5], [6.5, 6.5, 9], solid_bevel_fn(GOLD_SP, GOLD_HI, GOLD_DK))
    # Inner wing + rope coil
    add_cube(wing_l, [9, 32, -3], [17, 11, 5], feather_fn(FEATH_SLATE_HI, FEATH_BROWN_MD, FEATH_BROWN_DK))
    add_cube(wing_l, [18, 31.5, -3.6], [4, 12, 6.2], rope_fn)
    # Outer wing bone
    wing_l_tip = add_bone("wing_left_tip", [26, 38, 0], "wing_left")
    add_cube(wing_l_tip, [25, 33, -2.2], [17, 9, 4], feather_fn(FEATH_SLATE_HI, FEATH_SLATE_MD, FEATH_BROWN_DK))
    for idx, (fy, fz, flen, rotz) in enumerate([(38, -1, 14, 18), (35, -0.5, 16, 6), (32, 0, 15, -8), (29, 0.5, 13, -22)]):
        add_cube(
            wing_l_tip, [40, fy, fz - 1], [flen, 3.2, 2],
            solid_bevel_fn(FEATH_BROWN_MD, FEATH_SLATE_MD, FEATH_BROWN_DK),
            rotation=[0, 0, rotz], pivot=[40, fy + 1.5, fz],
        )

    # ---- Tail Fan (lifts up for egg_lay & 180-deg spray_attack!) ----
    tail = add_bone("tail", [0, 23, 7], "body")
    add_cube(tail, [-6, 20, 7], [12, 5, 9], feather_fn(FEATH_SLATE_HI, FEATH_SLATE_MD, FEATH_BROWN_DK), rotation=[-18, 0, 0], pivot=[0, 23, 7])
    add_cube(tail, [-4.5, 22, 11], [9, 3.5, 8], feather_fn(FEATH_WHITE, FEATH_CREAM, FEATH_SLATE_MD), rotation=[-28, 0, 0], pivot=[0, 23, 7])

    # ---- Legs & Giant 3-Toed Claws ----
    for side_name, sx in [("leg_right", -5.5), ("leg_left", 5.5)]:
        leg = add_bone(side_name, [sx, 21, 0], "root")
        # Feathered brown thigh
        add_cube(leg, [sx - 3.5, 12, -3.5], [7, 10, 7], feather_fn(FEATH_BROWN_MD, FEATH_BROWN_DK, FEATH_BROWN_DK))
        # Scaly orange shin
        add_cube(leg, [sx - 2.0, 3, -2.0], [4, 10, 4], solid_bevel_fn(CLAW_HI, CLAW_MD, CLAW_DK))
        # Foot hub + 3 front toes + 1 rear spur
        add_cube(leg, [sx - 2.5, 0, -2.5], [5, 3, 5], solid_bevel_fn(CLAW_HI, CLAW_MD, CLAW_DK))
        add_cube(leg, [sx - 1.3, 0, -9.0], [2.6, 2.6, 7.0], solid_bevel_fn(CLAW_HI, CLAW_MD, CLAW_DK))
        add_cube(leg, [sx - 4.5, 0, -8.0], [2.4, 2.4, 6.2], solid_bevel_fn(CLAW_HI, CLAW_MD, CLAW_DK), rotation=[0, 22, 0], pivot=[sx, 1, -2])
        add_cube(leg, [sx + 2.1, 0, -8.0], [2.4, 2.4, 6.2], solid_bevel_fn(CLAW_HI, CLAW_MD, CLAW_DK), rotation=[0, -22, 0], pivot=[sx, 1, -2])
        add_cube(leg, [sx - 1.2, 0.5, 2.5], [2.4, 2.2, 4.0], solid_bevel_fn(CLAW_MD, CLAW_DK, CLAW_DK))

    geo = {
        "format_version": "1.12.0",
        "minecraft:geometry": [
            {
                "description": {
                    "identifier": "geometry.crazy_bird",
                    "texture_width": 256,
                    "texture_height": 256,
                    "visible_bounds_width": 8.0,
                    "visible_bounds_height": 5.5,
                    "visible_bounds_offset": [0, 2.2, 0],
                },
                "bones": bones,
            }
        ],
    }

    (RES / "geo" / "crazy_bird.geo.json").write_text(json.dumps(geo, indent=2), encoding="utf-8")
    atlas.img.save(RES / "textures" / "entity" / "crazy_bird.png")
    atlas.glow.save(RES / "textures" / "entity" / "crazy_bird_glowmask.png")

    # ---- 8 Animations ----
    def kf(vals: dict[str, list[float]]):
        return {t: {"post": v, "lerp_mode": "catmullrom"} for t, v in vals.items()}

    animations = {
        "format_version": "1.8.0",
        "animations": {
            "animation.crazy_bird.idle": {
                "loop": True,
                "animation_length": 2.4,
                "bones": {
                    "body": {"position": kf({"0.0": [0, 0, 0], "1.2": [0, 1.0, 0], "2.4": [0, 0, 0]})},
                    "head": {
                        "rotation": kf({
                            "0.0": [0, 0, -3], "0.6": [-5, 10, 5], "1.2": [4, -8, -4], "1.8": [-4, 6, 4], "2.4": [0, 0, -3]
                        })
                    },
                    "beak_lower": {"rotation": kf({"0.0": [5, 0, 0], "0.8": [16, 0, 0], "1.6": [4, 0, 0], "2.4": [5, 0, 0]})},
                    "wing_right": {"rotation": kf({"0.0": [0, 0, 28], "1.2": [0, 0, 18], "2.4": [0, 0, 28]})},
                    "wing_left": {"rotation": kf({"0.0": [0, 0, -28], "1.2": [0, 0, -18], "2.4": [0, 0, -28]})},
                    "tail": {"rotation": kf({"0.0": [0, 0, 0], "1.2": [8, 0, 0], "2.4": [0, 0, 0]})},
                },
            },
            "animation.crazy_bird.walk": {
                "loop": True,
                "animation_length": 0.9,
                "bones": {
                    "body": {
                        "position": kf({"0.0": [0, 0, 0], "0.22": [0, 2.0, 0], "0.45": [0, 0, 0], "0.68": [0, 2.0, 0], "0.9": [0, 0, 0]}),
                        "rotation": kf({"0.0": [4, 0, -6], "0.45": [4, 0, 6], "0.9": [4, 0, -6]}),
                    },
                    "head": {"rotation": kf({"0.0": [-6, -8, 6], "0.45": [-6, 8, -6], "0.9": [-6, -8, 6]})},
                    "leg_right": {"rotation": kf({"0.0": [32, 0, 0], "0.45": [-34, 0, 0], "0.9": [32, 0, 0]})},
                    "leg_left": {"rotation": kf({"0.0": [-34, 0, 0], "0.45": [32, 0, 0], "0.9": [-34, 0, 0]})},
                    "wing_right": {"rotation": kf({"0.0": [0, 0, 15], "0.45": [0, 0, 32], "0.9": [0, 0, 15]})},
                    "wing_left": {"rotation": kf({"0.0": [0, 0, -32], "0.45": [0, 0, -15], "0.9": [0, 0, -32]})},
                },
            },
            "animation.crazy_bird.egg_lay": {
                "loop": False,
                "animation_length": 1.6,
                "bones": {
                    "body": {
                        "position": kf({"0.0": [0, 0, 0], "0.35": [0, -7, 0], "0.9": [0, -8, 0], "1.3": [0, -5, 0], "1.6": [0, 0, 0]}),
                        "rotation": kf({"0.0": [0, 0, 0], "0.35": [22, 0, 0], "0.8": [28, 0, 0], "1.2": [18, 0, 0], "1.6": [0, 0, 0]}),
                    },
                    "tail": {"rotation": kf({"0.0": [0, 0, 0], "0.35": [45, 0, 0], "0.7": [62, 0, 0], "1.1": [42, 0, 0], "1.6": [0, 0, 0]})},
                    "wing_right": {"rotation": kf({"0.0": [0, 0, 24], "0.4": [0, 0, -15], "1.2": [0, 0, -10], "1.6": [0, 0, 24]})},
                    "wing_left": {"rotation": kf({"0.0": [0, 0, -24], "0.4": [0, 0, 15], "1.2": [0, 0, 10], "1.6": [0, 0, -24]})},
                    "beak_lower": {"rotation": kf({"0.0": [5, 0, 0], "0.6": [38, 0, 0], "1.1": [32, 0, 0], "1.6": [5, 0, 0]})},
                },
            },
            # 180-degree turnaround + rear poop spray!
            "animation.crazy_bird.spray_attack": {
                "loop": False,
                "animation_length": 3.0,
                "bones": {
                    "root": {
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.45": [0, 180, 0],
                            "2.55": [0, 180, 0],
                            "3.0": [0, 360, 0],
                        })
                    },
                    "body": {
                        "position": kf({"0.0": [0, 0, 0], "0.5": [0, -4, 0], "2.5": [0, -4, 0], "3.0": [0, 0, 0]}),
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.55": [28, 0, 0],
                            "0.85": [34, 0, -5],
                            "1.2": [26, 0, 5],
                            "1.6": [34, 0, -5],
                            "2.0": [26, 0, 5],
                            "2.4": [32, 0, 0],
                            "3.0": [0, 0, 0],
                        }),
                    },
                    "tail": {
                        "rotation": kf({
                            "0.0": [0, 0, 0],
                            "0.55": [55, 0, 0],
                            "0.85": [72, 0, 0],
                            "1.2": [52, 0, 0],
                            "1.6": [72, 0, 0],
                            "2.0": [52, 0, 0],
                            "2.4": [68, 0, 0],
                            "3.0": [0, 0, 0],
                        })
                    },
                    "wing_right": {"rotation": kf({"0.0": [0, 0, 24], "0.5": [0, 0, -12], "2.5": [0, 0, -12], "3.0": [0, 0, 24]})},
                    "wing_left": {"rotation": kf({"0.0": [0, 0, -24], "0.5": [0, 0, 12], "2.5": [0, 0, 12], "3.0": [0, 0, -24]})},
                },
            },
            "animation.crazy_bird.mad_screech": {
                "loop": False,
                "animation_length": 1.8,
                "bones": {
                    "body": {"rotation": kf({"0.0": [0, 0, 0], "0.45": [-18, 0, 0], "1.2": [-22, 0, 0], "1.8": [0, 0, 0]})},
                    "head": {
                        "rotation": kf({
                            "0.0": [0, 0, 0], "0.45": [-26, 0, 0], "0.75": [-32, -8, 6],
                            "1.0": [-30, 8, -6], "1.25": [-32, -6, 6], "1.8": [0, 0, 0]
                        })
                    },
                    "beak_lower": {"rotation": kf({"0.0": [5, 0, 0], "0.45": [52, 0, 0], "1.35": [52, 0, 0], "1.8": [5, 0, 0]})},
                    "wing_right": {"rotation": kf({"0.0": [0, 0, 24], "0.45": [-10, -20, -35], "1.3": [-10, -20, -25], "1.8": [0, 0, 24]})},
                    "wing_left": {"rotation": kf({"0.0": [0, 0, -24], "0.45": [-10, 20, 35], "1.3": [-10, 20, 25], "1.8": [0, 0, -24]})},
                },
            },
            "animation.crazy_bird.wing_flap": {
                "loop": False,
                "animation_length": 1.6,
                "bones": {
                    "body": {"position": kf({"0.0": [0, 0, 0], "0.4": [0, 5, 0], "0.85": [0, 6, 0], "1.3": [0, 4, 0], "1.6": [0, 0, 0]})},
                    "wing_right": {
                        "rotation": kf({
                            "0.0": [0, 0, 20], "0.3": [0, 0, -58], "0.52": [15, -35, 38],
                            "0.78": [0, 0, -58], "1.0": [15, -35, 38],
                            "1.22": [0, 0, -55], "1.42": [15, -35, 38], "1.6": [0, 0, 20]
                        })
                    },
                    "wing_left": {
                        "rotation": kf({
                            "0.0": [0, 0, -20], "0.3": [0, 0, 58], "0.52": [15, 35, -38],
                            "0.78": [0, 0, 58], "1.0": [15, 35, -38],
                            "1.22": [0, 0, 55], "1.42": [15, 35, -38], "1.6": [0, 0, -20]
                        })
                    },
                },
            },
            "animation.crazy_bird.rampage_charge": {
                "loop": True,
                "animation_length": 0.45,
                "bones": {
                    "body": {"rotation": kf({"0.0": [28, 0, -7], "0.22": [28, 0, 7], "0.45": [28, 0, -7]})},
                    "head": {"rotation": kf({"0.0": [-18, 0, 5], "0.22": [-18, 0, -5], "0.45": [-18, 0, 5]})},
                    "beak_lower": {"rotation": kf({"0.0": [32, 0, 0], "0.22": [42, 0, 0], "0.45": [32, 0, 0]})},
                    "leg_right": {"rotation": kf({"0.0": [52, 0, 0], "0.22": [-52, 0, 0], "0.45": [52, 0, 0]})},
                    "leg_left": {"rotation": kf({"0.0": [-52, 0, 0], "0.22": [52, 0, 0], "0.45": [-52, 0, 0]})},
                    "wing_right": {"rotation": kf({"0.0": [0, 0, -40], "0.22": [0, 0, 25], "0.45": [0, 0, -40]})},
                    "wing_left": {"rotation": kf({"0.0": [0, 0, 40], "0.22": [0, 0, -25], "0.45": [0, 0, 40]})},
                },
            },
            "animation.crazy_bird.stunned": {
                "loop": True,
                "animation_length": 1.0,
                "bones": {
                    "body": {
                        "position": kf({"0.0": [0, -5, 0], "0.5": [0, -6, 0], "1.0": [0, -5, 0]}),
                        "rotation": kf({"0.0": [12, 0, -8], "0.5": [12, 0, 8], "1.0": [12, 0, -8]}),
                    },
                    "head": {
                        "rotation": kf({
                            "0.0": [18, -20, 18], "0.25": [28, 0, -18], "0.5": [18, 20, -18], "0.75": [8, 0, 18], "1.0": [18, -20, 18]
                        })
                    },
                    "wing_right": {"rotation": kf({"0.0": [0, 0, 52], "0.5": [0, 0, 46], "1.0": [0, 0, 52]})},
                    "wing_left": {"rotation": kf({"0.0": [0, 0, -52], "0.5": [0, 0, -46], "1.0": [0, 0, -52]})},
                },
            },
        },
    }
    (RES / "animations" / "crazy_bird.animation.json").write_text(json.dumps(animations, indent=2), encoding="utf-8")
    print("Generated crazy_bird geo, 512x512 texture + glowmask, and 8 animations.")


def build_crazy_chick():
    atlas = BoxUVAtlas(64, 64, scale=2)
    bones = []

    def add_bone(name, pivot, parent=None):
        b = {"name": name, "pivot": pivot, "cubes": []}
        if parent:
            b["parent"] = parent
        bones.append(b)
        return b

    def add_cube(bone, origin, size, paint_fn, face_overrides=None):
        u, v, w, h, d = atlas.alloc_box(size)
        atlas.fill_box(u, v, w, h, d, paint_fn, face_overrides)
        bone["cubes"].append({"origin": origin, "size": size, "uv": [u, v]})

    add_bone("root", [0, 0, 0])
    body = add_bone("body", [0, 5, 0], "root")
    add_cube(body, [-3.5, 4, -4], [7, 6, 8], feather_fn(FEATH_GOLD_HI, FEATH_GOLD_MD, FEATH_GOLD_SH))

    def chick_face(x, y, w, h):
        base = feather_fn(FEATH_GOLD_HI, FEATH_GOLD_MD, FEATH_GOLD_SH)(x, y, w, h)
        if int(w * 0.12) <= x <= int(w * 0.42) and int(h * 0.25) <= y <= int(h * 0.65):
            return PUPIL_BK if (int(w * 0.24) <= x <= int(w * 0.36) and int(h * 0.35) <= y <= int(h * 0.52)) else EYE_WHITE
        if int(w * 0.56) <= x <= int(w * 0.88) and int(h * 0.20) <= y <= int(h * 0.68):
            return PUPIL_BK if (int(w * 0.66) <= x <= int(w * 0.80) and int(h * 0.38) <= y <= int(h * 0.56)) else EYE_WHITE
        return base

    head = add_bone("head", [0, 10, -2], "body")
    add_cube(head, [-3, 9.5, -5], [6, 5.5, 6], feather_fn(FEATH_GOLD_HI, FEATH_GOLD_MD, FEATH_BROWN_MD), {"north": chick_face})
    add_cube(head, [-1.5, 10.5, -7.5], [3, 2, 2.5], solid_bevel_fn(BEAK_HI, BEAK_MD, BEAK_DK))
    add_cube(head, [-0.6, 15, -2], [1.2, 2.5, 1.2], solid_bevel_fn(FEATH_BROWN_MD, FEATH_BROWN_DK, FEATH_BROWN_DK))

    wr = add_bone("wing_right", [-3.5, 8.5, 0], "body")
    add_cube(wr, [-6.5, 5.5, -2.5], [3, 4, 5], feather_fn(FEATH_BROWN_MD, FEATH_GOLD_SH, FEATH_BROWN_DK))
    wl = add_bone("wing_left", [3.5, 8.5, 0], "body")
    add_cube(wl, [3.5, 5.5, -2.5], [3, 4, 5], feather_fn(FEATH_BROWN_MD, FEATH_GOLD_SH, FEATH_BROWN_DK))

    lr = add_bone("leg_right", [-1.8, 4, 0], "root")
    add_cube(lr, [-2.5, 0, -1], [1.5, 4, 1.5], solid_bevel_fn(CLAW_HI, CLAW_MD, CLAW_DK))
    add_cube(lr, [-2.8, 0, -3], [2.2, 1, 3], solid_bevel_fn(CLAW_HI, CLAW_MD, CLAW_DK))
    ll = add_bone("leg_left", [1.8, 4, 0], "root")
    add_cube(ll, [1.0, 0, -1], [1.5, 4, 1.5], solid_bevel_fn(CLAW_HI, CLAW_MD, CLAW_DK))
    add_cube(ll, [0.6, 0, -3], [2.2, 1, 3], solid_bevel_fn(CLAW_HI, CLAW_MD, CLAW_DK))

    geo = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.crazy_chick",
                "texture_width": 64,
                "texture_height": 64,
                "visible_bounds_width": 2.0,
                "visible_bounds_height": 2.0,
                "visible_bounds_offset": [0, 0.7, 0],
            },
            "bones": bones,
        }],
    }
    (RES / "geo" / "crazy_chick.geo.json").write_text(json.dumps(geo, indent=2), encoding="utf-8")
    atlas.img.save(RES / "textures" / "entity" / "crazy_chick.png")

    def kf(vals):
        return {t: {"post": v, "lerp_mode": "catmullrom"} for t, v in vals.items()}

    anims = {
        "format_version": "1.8.0",
        "animations": {
            "animation.crazy_chick.idle": {
                "loop": True,
                "animation_length": 1.0,
                "bones": {
                    "head": {"rotation": kf({"0.0": [0, 0, -6], "0.5": [0, 0, 6], "1.0": [0, 0, -6]})},
                    "wing_right": {"rotation": kf({"0.0": [0, 0, 20], "0.5": [0, 0, -25], "1.0": [0, 0, 20]})},
                    "wing_left": {"rotation": kf({"0.0": [0, 0, -20], "0.5": [0, 0, 25], "1.0": [0, 0, -20]})},
                },
            },
            "animation.crazy_chick.walk": {
                "loop": True,
                "animation_length": 0.36,
                "bones": {
                    "leg_right": {"rotation": kf({"0.0": [45, 0, 0], "0.18": [-45, 0, 0], "0.36": [45, 0, 0]})},
                    "leg_left": {"rotation": kf({"0.0": [-45, 0, 0], "0.18": [45, 0, 0], "0.36": [-45, 0, 0]})},
                    "wing_right": {"rotation": kf({"0.0": [0, 0, -45], "0.18": [0, 0, 25], "0.36": [0, 0, -45]})},
                    "wing_left": {"rotation": kf({"0.0": [0, 0, 45], "0.18": [0, 0, -25], "0.36": [0, 0, 45]})},
                },
            },
        },
    }
    (RES / "animations" / "crazy_chick.animation.json").write_text(json.dumps(anims, indent=2), encoding="utf-8")
    print("Generated crazy_chick geo, texture, and animations.")


def build_crazy_egg():
    atlas = BoxUVAtlas(64, 64, scale=2)
    bones = []
    root = {"name": "root", "pivot": [0, 0, 0], "cubes": []}
    egg = {"name": "egg", "parent": "root", "pivot": [0, 0, 0], "cubes": []}
    bones.extend([root, egg])

    def egg_shell_fn(x, y, w, h):
        c = mix(FEATH_WHITE, FEATH_CREAM, y / max(1, h - 1))
        # Speckled brown/gold spots
        if ((x * 11 + y * 17) % 29 == 0) or ((x * 7 + y * 23) % 37 == 0):
            c = FEATH_GOLD_SH
        return jitter(c, 5)

    for origin, size in [
        ([-4, 0, -4], [8, 2, 8]),
        ([-5, 2, -5], [10, 6, 10]),
        ([-4, 8, -4], [8, 3, 8]),
        ([-2.5, 11, -2.5], [5, 2, 5]),
    ]:
        u, v, w, h, d = atlas.alloc_box(size)
        atlas.fill_box(u, v, w, h, d, egg_shell_fn)
        egg["cubes"].append({"origin": origin, "size": size, "uv": [u, v]})

    geo = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.crazy_egg",
                "texture_width": 64,
                "texture_height": 64,
                "visible_bounds_width": 1.5,
                "visible_bounds_height": 1.5,
                "visible_bounds_offset": [0, 0.5, 0],
            },
            "bones": bones,
        }],
    }
    (RES / "geo" / "crazy_egg.geo.json").write_text(json.dumps(geo, indent=2), encoding="utf-8")
    atlas.img.save(RES / "textures" / "entity" / "crazy_egg.png")

    def kf(vals):
        return {t: {"post": v, "lerp_mode": "catmullrom"} for t, v in vals.items()}

    anims = {
        "format_version": "1.8.0",
        "animations": {
            "animation.crazy_egg.idle": {
                "loop": True,
                "animation_length": 1.4,
                "bones": {
                    "egg": {"rotation": kf({"0.0": [0, 0, -5], "0.7": [0, 0, 5], "1.4": [0, 0, -5]})},
                },
            },
            "animation.crazy_egg.hatching": {
                "loop": True,
                "animation_length": 0.28,
                "bones": {
                    "egg": {
                        "rotation": kf({"0.0": [-10, 0, -16], "0.14": [10, 0, 16], "0.28": [-10, 0, -16]}),
                        "position": kf({"0.0": [0, 0, 0], "0.14": [0, 1.5, 0], "0.28": [0, 0, 0]}),
                    },
                },
            },
        },
    }
    (RES / "animations" / "crazy_egg.animation.json").write_text(json.dumps(anims, indent=2), encoding="utf-8")
    print("Generated crazy_egg geo, texture, and animations.")


def build_item_and_projectile_textures():
    # 1. Golden Crazy Bird Feather item icon (16x16 crisp Minecraft pixel art)
    feather = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(feather)
    # Quill shaft
    for i in range(2, 14):
        d.point((i, 15 - i), fill=FEATH_WHITE)
    # Golden & crimson-tipped plume barbs
    plume = [
        (5, 8, GOLD_DK), (6, 7, GOLD_MD), (7, 6, GOLD_HI), (8, 5, GOLD_SP), (9, 4, GOLD_HI), (10, 3, RUBY_MD), (11, 2, RUBY_HI),
        (6, 9, GOLD_MD), (7, 8, GOLD_HI), (8, 7, GOLD_SP), (9, 6, GOLD_HI), (10, 5, GOLD_MD), (11, 4, RUBY_HI), (12, 3, RUBY_MD),
        (7, 10, GOLD_DK), (8, 9, GOLD_MD), (9, 8, GOLD_HI), (10, 7, GOLD_MD), (11, 6, GOLD_DK), (12, 5, GOLD_MD), (13, 4, RUBY_DK),
        (4, 10, GOLD_DK), (5, 9, GOLD_MD), (6, 6, GOLD_MD), (7, 5, GOLD_HI), (8, 4, GOLD_SP), (9, 3, GOLD_HI), (10, 2, RUBY_HI),
        (12, 2, RUBY_HI), (13, 2, RUBY_MD), (13, 3, RUBY_MD),
    ]
    for x, y, c in plume:
        d.point((x, y), fill=c)
    feather.save(RES / "textures" / "item" / "crazy_bird_feather.png")

    # 2. Bird Droppings projectile texture (16x16 white/cream splat orb with brownish core)
    drop = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = drop.load()
    for y in range(16):
        for x in range(16):
            dist = math.hypot(x - 7.5, y - 7.5)
            if dist < 5.6:
                if dist < 2.2:
                    px[x, y] = jitter(FEATH_BROWN_MD, 6)
                elif dist < 4.5:
                    px[x, y] = jitter(FEATH_WHITE, 5)
                else:
                    px[x, y] = jitter(FEATH_CREAM, 5)
    drop.save(RES / "textures" / "item" / "bird_droppings.png")
    print("Generated crazy_bird_feather.png and bird_droppings.png icons.")


if __name__ == "__main__":
    build_crazy_bird()
    build_crazy_chick()
    build_crazy_egg()
    build_item_and_projectile_textures()
