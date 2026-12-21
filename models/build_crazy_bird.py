"""Crazy Bird v2 (疯狂大鸟 · 概念图忠实精修版)

Standard Bedrock box_uv (256x256 UV space) + crisp 2x HD 512x512 PNG & glowmask.
Faithfully upgraded to match the concept art:
  - Soft mottled golden/olive/slate Minecraft voxel feathers (eliminates ugly shutter stripes!)
  - Huge sweeping layered wings: riveted iron (R) & burnished gold (L) pauldrons, thick slate wing arms,
    multi-strand rope coils w/ hanging rope tails & vines, rich cutout brown secondary feather curtains,
    and wide splayed primary flight feathers!
  - Iconic unhinged face: protruding 3D mismatched bulging white eyes, wild pupils, angled gray brows,
    chunky crooked golden crown w/ ruby gem, fluttering red headband ribbons, wild cutout plume tufts!
  - Sculpted wide-gaping hooked orange beak with inner crimson mouth & pink tongue.
  - Raised 3D leather X-harness w/ iron buckle & creeping vines, round hanging pouches, white bone charm,
    bushy mossy neck ruff & tattered back feather cape!
  - Bushy brown feathered thighs, scaly ringed orange shins, splayed dark-clawed raptor talons!
  - Preserves ALL bone names & 8 animation names compatible with CrazyBirdEntity.java.
"""

from __future__ import annotations

import json
import math
import random
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter
from vivid_materials import get_tile, sample, blend_rgba, scale_rgb

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "mod_project" / "src" / "main" / "resources" / "assets" / "twelvetrials"
PREVIEW_PATH = Path(r"C:\Users\liu\.gemini\antigravity\brain\cd00db5d-1303-484e-88da-cc76a9bd36cc\scratch\previews\crazy_bird_v2_preview.png")

MAT_FEATH_GOLD = get_tile("golden_bird_feathers", (64, 64), sat=1.10, bright=1.08, contrast=1.06)
MAT_FEATH_TEAL = get_tile("teal_slate_feathers", (64, 64), sat=1.12, bright=1.08, contrast=1.06)
MAT_GOLD = get_tile("gold_plate_clean", (64, 64), sat=1.12, bright=1.08, contrast=1.06)
MAT_IRON = get_tile("forged_cobalt_iron", (64, 64), sat=1.15, bright=1.14, contrast=1.08)
MAT_CRIMSON = get_tile("crimson_velvet", (64, 64), sat=1.16, bright=1.16, contrast=1.08)

rng = random.Random(20261222)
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


def jitter(c, amt: int = 3):
    if c[3] == 0:
        return c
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


class BoxUVAtlas:
    """Packs standard Bedrock box_uv cubes sorted tallest-first at 2x HD pixel density."""

    def __init__(self, uv_w: int, uv_h: int, scale: int = 2):
        self.uv_w = uv_w
        self.uv_h = uv_h
        self.scale = scale
        self.img = Image.new("RGBA", (uv_w * scale, uv_h * scale), CLEAR)
        self.glow = Image.new("RGBA", (uv_w * scale, uv_h * scale), CLEAR)
        self.px = self.img.load()
        self.gpx = self.glow.load()
        self.x = 2
        self.y = 2
        self.row_h = 0

    def alloc_box(self, w: int, h: int, d: int) -> tuple[int, int]:
        bw = 2 * d + 2 * w
        bh = d + h
        pad = 1
        if self.x + bw + pad > self.uv_w:
            self.x = 2
            self.y += self.row_h + pad
            self.row_h = 0
        if self.y + bh + pad > self.uv_h:
            raise RuntimeError(f"Atlas overflow at ({self.x},{self.y}) needing {bw}x{bh}")
        u, v = self.x, self.y
        self.x += bw + pad
        self.row_h = max(self.row_h, bh)
        return u, v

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
            if name in face_overrides and face_overrides[name] is None:
                continue  # leave transparent (cutout plane!)
            f = face_overrides.get(name, fn)
            gf = glow_overrides.get(name)
            self.fill_face(rect, f, gf)


# ---- Vivid Radiant Concept-Art Palette (ZERO muddy grey!) ----
GOLD_FEATH_SP = rgb("#FFE478")
GOLD_FEATH_HI = rgb("#F2C646")
GOLD_FEATH_MD = rgb("#D49E2A")
GOLD_FEATH_SH = rgb("#A2721E")

OLIVE_HI = rgb("#8AB43C")
OLIVE_MD = rgb("#5E8626")

BROWN_HI = rgb("#A8723E")
BROWN_MD = rgb("#825228")
BROWN_DK = rgb("#523216")

SLATE_SP = rgb("#82D2EE")
SLATE_HI = rgb("#48A2C6")
SLATE_MD = rgb("#28789A")
SLATE_DK = rgb("#164A66")

WHITE_FEATH = rgb("#FFFDF6")
CREAM_FEATH = rgb("#EDE2C4")

BEAK_SP = rgb("#FFC854")
BEAK_HI = rgb("#FFA226")
BEAK_MD = rgb("#E07814")
BEAK_DK = rgb("#9E480C")
MOUTH_DK = rgb("#5C1418")
TONGUE_PK = rgb("#DC4852")

GOLD_SP = rgb("#FFF6A6")
GOLD_HI = rgb("#F8CA44")
GOLD_MD = rgb("#D49B1E")
GOLD_DK = rgb("#86580E")

RUBY_SP = rgb("#FF9696")
RUBY_HI = rgb("#FF363E")
RUBY_MD = rgb("#CC1A24")
RUBY_DK = rgb("#820C14")

IRON_SP = rgb("#DCE8F8")
IRON_HI = rgb("#9CB6D4")
IRON_MD = rgb("#627C9E")
IRON_DK = rgb("#32425C")

LEATH_HI = rgb("#9E6234")
LEATH_MD = rgb("#744420")
LEATH_DK = rgb("#4A2810")

ROPE_HI = rgb("#DEC082")
ROPE_MD = rgb("#B28C4C")
ROPE_DK = rgb("#765628")

VINE_HI = rgb("#78C83E")
VINE_MD = rgb("#4C9424")
VINE_DK = rgb("#2E5E14")

CLAW_HI = rgb("#FFA838")
CLAW_MD = rgb("#DC7E1E")
CLAW_DK = rgb("#944C12")
TALON_DK = rgb("#4A3022")
TALON_HI = rgb("#7A5842")

EYE_WHITE = rgb("#FFFFFF")
EYE_SH = rgb("#E2E8F0")
PUPIL_BK = rgb("#101420")
BONE_HI = rgb("#FFFDF6")
BONE_SH = rgb("#D6CEB8")


# ---- Vivid ComfyUI Hand-Painted Feather Painter (ZERO muddy grey!) ----
def mottled_feather_fn(palette: list, seed: int = 0, vert_grad_dark=None, mat_tile=None):
    ox, oy = (seed * 17) % 64, (seed * 29) % 64
    if mat_tile is None:
        # Automatically pick matching vivid ComfyUI feather master based on palette hue!
        first = palette[0]
        if first[2] >= first[0]:
            mat_tile = MAT_FEATH_TEAL
        else:
            mat_tile = MAT_FEATH_GOLD

    def fn(x, y, w, h):
        ty = y / max(1, h - 1)
        mc = sample(mat_tile, x, y, ox, oy)
        # Keep bright vivid ComfyUI plumage + subtle palette tinting for body region readability
        bx, by = x // 2, y // 2
        hv = ((bx * 374761393 + by * 668265263 + seed * 1442695041) & 0xFFFFFFFF)
        hv = ((hv ^ (hv >> 13)) * 1274126177) & 0xFFFFFFFF
        pcol = palette[(hv >> 24) % len(palette)]
        c = blend_rgba(mc, pcol, 0.34)
        c = scale_rgb(c, 1.08 - 0.14 * ty)
        if vert_grad_dark is not None and ty > 0.55:
            c = mix(c, vert_grad_dark, ((ty - 0.55) / 0.45) * 0.38)
        return jitter(c, 2)
    return fn


def solid_bevel_fn(hi, md, dk, noise_amt=2, mat_tile=None):
    def fn(x, y, w, h):
        if x == 0 or y == 0:
            c = hi
        elif x == w - 1 or y == h - 1:
            c = dk
        else:
            c = mix(hi, md, y / max(1, h - 1))
            if mat_tile is not None:
                c = blend_rgba(c, sample(mat_tile, x, y, 7, 13), 0.55)
        return jitter(c, noise_amt)
    return fn


def rope_fn(x, y, w, h):
    s = ((x + y) // 2) % 4
    if s == 0:
        return jitter(ROPE_HI, 2)
    if s in (1, 2):
        return jitter(ROPE_MD, 2)
    return jitter(ROPE_DK, 2)


def ringed_shin_fn(x, y, w, h):
    ring = (y // 3) % 2
    c = CLAW_HI if ring == 0 else CLAW_MD
    if x == 0:
        c = mix(c, BEAK_SP, 0.25)
    elif x == w - 1:
        c = CLAW_DK
    return jitter(c, 2)


def secondary_feather_curtain_fn(flip_x=False, seed=0):
    """Lush overlapping brown/gold scalloped wing feather curtain with clean 0/255 alpha cutouts!"""
    def fn(x, y, w, h):
        lx = (w - 1 - x) if flip_x else x
        nx = lx / max(1, w - 1)  # 0 = inner body side, 1 = outer wing tip side
        ny = y / max(1, h - 1)
        # Split into 7 distinct drooping feathers along width!
        num_f = 7
        fx = nx * num_f
        fi = int(min(num_f - 1, fx))
        local_x = fx - fi  # 0..1 inside each feather
        # Feather length curves cleanly (longest in mid-outer wing)
        f_len = 0.72 + 0.24 * math.sin((fi + 0.5) / num_f * math.pi)
        # Taper rounded tip at bottom
        tip_cut = f_len - 0.14 * ((abs(local_x - 0.5) * 2.0) ** 1.8)
        if ny > tip_cut:
            return CLEAR
        if local_x < 0.08 or local_x > 0.92:
            return BROWN_DK
        # Subtle warm brown -> slate/gold tip shading + central shaft line
        if 0.44 <= local_x <= 0.56:
            c = CREAM_FEATH if ny < 0.55 else BROWN_HI
        elif ny < 0.32:
            c = mix(SLATE_MD, BROWN_HI, ny / 0.32)
        elif ny > tip_cut - 0.16:
            c = GOLD_FEATH_SH if fi % 2 == 0 else BROWN_DK
        else:
            c = BROWN_HI if (fi + seed) % 2 == 0 else BROWN_MD
        return jitter(c, 2)
    return fn


def crown_plume_fn(base_hi, base_md, tip_col=None):
    """Tapered single feather cutout tuft for messy head plumes & red headband ribbons."""
    def fn(x, y, w, h):
        nx = abs(x - (w - 1) / 2.0) / max(1.0, w / 2.0)
        ny = y / max(1, h - 1)
        # Sharp feather taper at top & slight notch sides
        half = 0.25 + 0.75 * math.sin(ny * math.pi * 0.85)
        if nx > half:
            return CLEAR
        if nx < 0.16:
            c = CREAM_FEATH if ny > 0.25 else base_hi
        elif ny < 0.28 and tip_col:
            c = tip_col
        else:
            c = mix(base_hi, base_md, ny)
        return jitter(c, 2)
    return fn


def crown_front_cutout_fn(x, y, w, h):
    """Crooked ornate golden crown band with jagged cutout spires & glowing ruby jewel!"""
    nx = x / max(1, w - 1)
    ny = y / max(1, h - 1)
    # 5 jagged royal crown points
    dist_c = abs(nx - 0.5) * 2.0  # 0 center .. 1 side
    if dist_c < 0.18:
        top = 0.0
    elif dist_c < 0.42:
        top = 0.44
    elif dist_c < 0.64:
        top = 0.16
    elif dist_c < 0.82:
        top = 0.46
    else:
        top = 0.12
    if ny < top:
        return CLEAR
    # Central glowing ruby bezel!
    if 0.40 <= nx <= 0.60 and 0.34 <= ny <= 0.82:
        if nx in (0.40, 0.60) or 0.40 <= nx <= 0.43 or 0.57 <= nx <= 0.60 or ny <= 0.42 or ny >= 0.75:
            return GOLD_DK
        return RUBY_SP if (nx < 0.48 and ny < 0.56) else (RUBY_HI if ny < 0.64 else RUBY_MD)
    if ny < top + 0.12 or ny > 0.88:
        return GOLD_SP if ny < top + 0.12 else GOLD_DK
    return jitter(GOLD_HI if ny < 0.60 else GOLD_MD, 2)


def crown_front_glow_fn(x, y, w, h):
    nx = x / max(1, w - 1)
    ny = y / max(1, h - 1)
    if 0.43 <= nx <= 0.57 and 0.42 <= ny <= 0.75:
        return rgb("#FF4848", 235)
    return None


def cape_moss_feather_fn(x, y, w, h):
    """Tattered brown/olive mossy feather cloak trailing down Crazy Bird's back."""
    nx = x / max(1, w - 1)
    ny = y / max(1, h - 1)
    wave = 0.08 * math.sin(nx * math.pi * 7.0) + 0.05 * math.cos(nx * math.pi * 13.0)
    cut = 0.76 + 0.18 * math.sin(nx * math.pi) + wave
    if ny > cut:
        return CLEAR
    if ny > cut - 0.10:
        return BROWN_DK
    if (x // 2 + y // 3) % 11 == 0 and ny < 0.60:
        return jitter(VINE_HI if (x % 4 == 0) else VINE_MD, 2)
    return mottled_feather_fn([BROWN_HI, BROWN_MD, OLIVE_MD, BROWN_DK, SLATE_DK], seed=9)(x, y, w, h)


def tail_fan_fn(x, y, w, h):
    """Spread slate-and-cream eagle tail fan cutout."""
    nx = x / max(1, w - 1)
    ny = y / max(1, h - 1)
    num_f = 5
    fx = nx * num_f
    fi = int(min(num_f - 1, fx))
    lx = fx - fi
    f_len = 0.80 + 0.18 * math.sin((fi + 0.5) / num_f * math.pi)
    if ny > f_len - 0.12 * ((abs(lx - 0.5) * 2.0) ** 1.6):
        return CLEAR
    if lx < 0.08 or lx > 0.92:
        return SLATE_DK
    if ny > f_len - 0.24:
        return CREAM_FEATH if fi % 2 == 1 else WHITE_FEATH
    return mix(SLATE_HI, BROWN_DK, ny * 0.7)


def build_crazy_bird():
    atlas = BoxUVAtlas(256, 256, scale=2)
    bones: dict[str, dict] = {}
    pending: list[dict] = []

    def add_bone(name: str, pivot: list[float], parent: str | None = None, rotation: list[float] | None = None):
        b = {"name": name, "pivot": pivot, "cubes": []}
        if parent:
            b["parent"] = parent
        if rotation:
            b["rotation"] = rotation
        bones[name] = b
        return name

    def add_cube(bname, origin, size, paint_fn, face_overrides=None, glow_overrides=None, rotation=None, pivot=None, inflate=0.0):
        pending.append({
            "bname": bname,
            "origin": [round(float(x), 3) for x in origin],
            "w": max(1, int(round(size[0]))),
            "h": max(1, int(round(size[1]))),
            "d": max(1, int(round(size[2]))),
            "fn": paint_fn,
            "fo": face_overrides,
            "go": glow_overrides,
            "rotation": rotation,
            "pivot": pivot,
            "inflate": inflate,
        })

    def flush():
        for it in sorted(pending, key=lambda c: c["d"] + c["h"], reverse=True):
            u, v = atlas.alloc_box(it["w"], it["h"], it["d"])
            atlas.fill_box(u, v, it["w"], it["h"], it["d"], it["fn"], it["fo"], it["go"])
            c = {"origin": it["origin"], "size": [it["w"], it["h"], it["d"]], "uv": [u, v]}
            if it["rotation"] is not None:
                c["rotation"] = it["rotation"]
            if it["pivot"] is not None:
                c["pivot"] = it["pivot"]
            if it["inflate"] != 0.0:
                c["inflate"] = it["inflate"]
            bones[it["bname"]]["cubes"].append(c)

    # Palettes
    pal_gold_body = [GOLD_FEATH_SP, GOLD_FEATH_HI, GOLD_FEATH_MD, GOLD_FEATH_MD, GOLD_FEATH_SH, OLIVE_HI]
    pal_slate_back = [SLATE_HI, SLATE_MD, SLATE_MD, SLATE_DK, BROWN_MD, OLIVE_MD]
    pal_brown_thigh = [BROWN_HI, BROWN_MD, BROWN_MD, BROWN_DK, OLIVE_MD]

    # =========================================================================
    #  CRAZY BIRD v2 — Matches media_1797851071528_4187d47a.jpg!
    # =========================================================================
    add_bone("root", [0, 0, 0])
    body = add_bone("body", [0, 22, 0], "root", rotation=[10, 0, 0])

    # ---- Torso: Soft Mottled Golden Chest + Slate Back + 3D Leather X-Harness ----
    def torso_front_fn(x, y, w, h):
        ny = y / max(1, h - 1)
        nx = abs(x / max(1, w - 1) - 0.5) * 2.0
        # Golden chest fading softly into olive/slate sides & dark brown lower belly
        if ny > 0.72:
            c = mottled_feather_fn(pal_brown_thigh, seed=3)(x, y, w, h)
        elif nx > 0.72:
            c = mottled_feather_fn(pal_slate_back, seed=4)(x, y, w, h)
        else:
            c = mottled_feather_fn(pal_gold_body, seed=2)(x, y, w, h)
        return c

    add_cube(
        body, [-9, 20, -7], [18, 22, 14],
        mottled_feather_fn(pal_slate_back, seed=1),
        face_overrides={
            "north": torso_front_fn,
            "up": mottled_feather_fn(pal_gold_body, seed=5),
            "down": mottled_feather_fn(pal_brown_thigh, seed=6),
        },
    )

    # Raised 3D Leather X-Harness Straps + Vines + Chunky Silver-Iron Buckle!
    add_cube(body, [-1.5, 19, -7.8], [3, 24, 1], solid_bevel_fn(LEATH_HI, LEATH_MD, LEATH_DK), rotation=[0, 0, 36], pivot=[0, 31, -7.3])
    add_cube(body, [-1.5, 19, -7.9], [3, 24, 1], solid_bevel_fn(LEATH_HI, LEATH_MD, LEATH_DK), rotation=[0, 0, -36], pivot=[0, 31, -7.4])
    # Horizontal leather waist belt
    add_cube(body, [-9.4, 21.5, -7.4], [19, 3, 15], solid_bevel_fn(LEATH_HI, LEATH_MD, LEATH_DK))
    # Chunky silver-iron center X-buckle
    def buckle_fn(x, y, w, h):
        if 2 <= x <= w - 3 and 2 <= y <= h - 3:
            return LEATH_DK
        return solid_bevel_fn(IRON_SP, IRON_HI, IRON_DK)(x, y, w, h)
    add_cube(body, [-2.5, 29, -8.5], [5, 5, 1], buckle_fn)
    # Creeping green vine accents along harness
    add_cube(body, [-7, 34, -8.3], [2, 5, 1], solid_bevel_fn(VINE_HI, VINE_MD, VINE_DK), rotation=[0, 0, 30], pivot=[-6, 36, -8])
    add_cube(body, [5, 31, -8.3], [2, 5, 1], solid_bevel_fn(VINE_HI, VINE_MD, VINE_DK), rotation=[0, 0, -30], pivot=[6, 33, -8])

    # Fluffy mossy feathered neck ruff collar
    add_cube(body, [-9, 39, -7.8], [18, 4, 15], mottled_feather_fn([BROWN_HI, GOLD_FEATH_SH, OLIVE_HI, VINE_MD], seed=12))

    # Hanging round leather pouches & sculpted white dog-bone trophy charm!
    add_cube(body, [-10.0, 17, -7.8], [4, 5, 3], solid_bevel_fn(LEATH_HI, LEATH_MD, LEATH_DK))
    add_cube(body, [-9.0, 22, -7.3], [2, 1, 2], solid_bevel_fn(ROPE_HI, ROPE_MD, ROPE_DK))
    add_cube(body, [6.0, 17, -7.8], [4, 5, 3], solid_bevel_fn(LEATH_HI, LEATH_MD, LEATH_DK))
    add_cube(body, [7.0, 22, -7.3], [2, 1, 2], solid_bevel_fn(ROPE_HI, ROPE_MD, ROPE_DK))
    # Sculpted white bone charm (bulbous top/bottom + slender shaft)
    add_cube(body, [3.2, 20.5, -8.6], [1, 5, 1], solid_bevel_fn(BONE_HI, BONE_SH, BONE_SH))
    add_cube(body, [2.7, 25.0, -8.6], [2, 1, 1], solid_bevel_fn(BONE_HI, BONE_SH, BONE_SH))
    add_cube(body, [2.7, 19.5, -8.6], [2, 1, 1], solid_bevel_fn(BONE_HI, BONE_SH, BONE_SH))
    # Small bone + twine on opposite side
    add_cube(body, [-6.0, 21.5, -8.6], [1, 4, 1], solid_bevel_fn(BONE_HI, BONE_SH, BONE_SH))
    add_cube(body, [-6.5, 25.0, -8.6], [2, 1, 1], solid_bevel_fn(BONE_HI, BONE_SH, BONE_SH))

    # Tattered mossy feather back cape/mantle!
    add_cube(
        body, [-12, 19, 7.2], [24, 21, 1],
        cape_moss_feather_fn,
        face_overrides={"east": None, "west": None, "up": None, "down": None},
        rotation=[14, 0, 0], pivot=[0, 40, 7.2],
    )

    # ---- Flexible Arched Neck + Head (S-curve bird silhouette, independent bob & tilt!) ----
    neck = add_bone("neck", [0, 40.5, -2.0], "body", rotation=[16, 0, 0])
    add_cube(neck, [-5.0, 39.5, -6.2], [10, 6, 9], mottled_feather_fn(pal_gold_body, seed=15, vert_grad_dark=OLIVE_MD))

    head = add_bone("head", [0, 44.5, -4.0], "neck", rotation=[-26, 0, 0])
    add_cube(
        head, [-7.5, 42.5, -7.0], [15, 14, 14],
        mottled_feather_fn(pal_gold_body, seed=18, vert_grad_dark=OLIVE_MD),
        face_overrides={"south": mottled_feather_fn(pal_slate_back, seed=19)},
    )

    # PROTRUDING 3D MISMATCHED BULGING GOOGLY EYES! (viewer-right = entity left eye BIGGER!)
    def eye_fn(pupil_x_norm, pupil_y_norm):
        def fn(x, y, w, h):
            px_n = x / max(1, w - 1)
            py_n = y / max(1, h - 1)
            if x == 0 or x == w - 1 or y == 0 or y == h - 1:
                return BROWN_DK
            if abs(px_n - pupil_x_norm) < 0.22 and abs(py_n - pupil_y_norm) < 0.26:
                return PUPIL_BK
            return EYE_WHITE if py_n < 0.80 else EYE_SH
        return fn

    def eye_glow_fn(pupil_x_norm, pupil_y_norm):
        def fn(x, y, w, h):
            px_n = x / max(1, w - 1)
            py_n = y / max(1, h - 1)
            if abs(px_n - (pupil_x_norm - 0.06)) < 0.08 and abs(py_n - (pupil_y_norm - 0.08)) < 0.09:
                return rgb("#FFE866", 200)
            return None
        return fn

    # Right eye (-X, viewer left — smaller startled eye, lifted cleanly above beak!)
    add_cube(head, [-7.0, 49.8, -8.3], [5, 5, 2], solid_bevel_fn(EYE_WHITE, EYE_SH, BROWN_DK),
             face_overrides={"north": eye_fn(0.68, 0.42)}, glow_overrides={"north": eye_glow_fn(0.68, 0.42)})
    # Left eye (+X, viewer right — HUGE bulging crazy eye, lifted cleanly above beak!)
    add_cube(head, [1.6, 49.2, -8.8], [6, 6, 2], solid_bevel_fn(EYE_WHITE, EYE_SH, BROWN_DK),
             face_overrides={"north": eye_fn(0.45, 0.60)}, glow_overrides={"north": eye_glow_fn(0.45, 0.60)})

    # Expressive angled gray-slate feathered angry eyebrows!
    add_cube(head, [-7.3, 54.8, -8.6], [5, 1, 2], mottled_feather_fn([SLATE_HI, SLATE_MD, SLATE_DK], seed=30), rotation=[0, 0, -10], pivot=[-4.8, 55.3, -7.6])
    add_cube(head, [1.8, 55.2, -9.0], [6, 1, 2], mottled_feather_fn([SLATE_HI, SLATE_MD, SLATE_DK], seed=31), rotation=[0, 0, 14], pivot=[4.8, 55.7, -8.0])

    # ---- Crooked Golden Crown (cutout spires + glowing ruby!) + Ribbons + Wild Plume Tufts ----
    add_cube(head, [-7.2, 56.2, -7.2], [14, 3, 14], solid_bevel_fn(GOLD_SP, GOLD_HI, GOLD_DK, mat_tile=MAT_GOLD), rotation=[0, 0, -4], pivot=[0, 56.5, 0])
    # 4-way razor jagged crown spire cutouts
    add_cube(head, [-7.5, 56.8, -7.6], [15, 6, 1], crown_front_cutout_fn,
             face_overrides={"east": None, "west": None, "up": None, "down": None},
             glow_overrides={"north": crown_front_glow_fn},
             rotation=[0, 0, -4], pivot=[0, 56.5, 0])
    add_cube(head, [-7.5, 56.8, 6.2], [15, 5, 1], crown_front_cutout_fn,
             face_overrides={"east": None, "west": None, "up": None, "down": None},
             rotation=[0, 0, -4], pivot=[0, 56.5, 0])
    # Flowing red headband ribbons fluttering from side of crown!
    add_cube(head, [6.6, 54.1, -0.5], [7, 2, 1], crown_plume_fn(RUBY_HI, RUBY_MD),
             face_overrides={"east": None, "west": None, "up": None, "down": None},
             rotation=[0, -16, 20], pivot=[6.6, 55.1, 0])
    add_cube(head, [6.4, 51.6, 1.0], [6, 2, 1], crown_plume_fn(RUBY_MD, RUBY_DK),
             face_overrides={"east": None, "west": None, "up": None, "down": None},
             rotation=[0, -24, 38], pivot=[6.4, 52.6, 1.5])
    # Wild chaotic feather plumes bursting out of the top of the crown!
    add_cube(head, [-4.5, 58.8, -2.5], [3, 9, 1], crown_plume_fn(BROWN_HI, BROWN_DK, GOLD_FEATH_HI),
             face_overrides={"east": None, "west": None, "up": None, "down": None},
             rotation=[-10, 0, -20], pivot=[-3, 58.8, -2])
    add_cube(head, [-1.5, 59.1, -1.5], [3, 10, 1], crown_plume_fn(GOLD_FEATH_SP, BROWN_MD, WHITE_FEATH),
             face_overrides={"east": None, "west": None, "up": None, "down": None},
             rotation=[-14, 0, 6], pivot=[0, 59.1, -1])
    add_cube(head, [1.8, 58.6, -0.8], [4, 11, 1], crown_plume_fn(WHITE_FEATH, CREAM_FEATH, BROWN_DK),
             face_overrides={"east": None, "west": None, "up": None, "down": None},
             rotation=[-8, 0, 24], pivot=[3, 58.6, -0.5])

    # ---- Chunky Hooked Screaming Beak ----
    beak_upper = add_bone("beak_upper", [0, 48.5, -7.2], "head")
    add_cube(beak_upper, [-4.0, 46.5, -14.8], [8, 4, 8], solid_bevel_fn(BEAK_SP, BEAK_HI, BEAK_DK),
             face_overrides={"down": solid_bevel_fn(MOUTH_DK, MOUTH_DK, MOUTH_DK)})
    # Curved hooked raptor tip
    add_cube(beak_upper, [-3.0, 44.6, -15.8], [6, 3, 2], solid_bevel_fn(BEAK_HI, BEAK_MD, BEAK_DK))

    beak_lower = add_bone("beak_lower", [0, 46.2, -7.2], "head")
    add_cube(beak_lower, [-3.2, 43.4, -13.0], [6, 3, 6], solid_bevel_fn(BEAK_MD, BEAK_DK, BEAK_DK),
             face_overrides={"up": solid_bevel_fn(TONGUE_PK, MOUTH_DK, MOUTH_DK)})

    # ---- HUGE SWEEPING LAYERED WINGS (matching concept art!) ----
    def build_wing(side_name, sign_x):
        # sign_x = -1 for right wing (-X), +1 for left wing (+X)
        is_right = (sign_x < 0)
        # Natural arched dihedral wing rest pose (swept gently back & arched up, NOT stiff flat T-pose!)
        wbone = add_bone(side_name, [sign_x * 9, 40, 0], "body", rotation=[-8, -sign_x * 16, sign_x * 14])

        # Mismatched shoulder armor: riveted cobalt-steel on right (-X), gleaming royal gold on left (+X)!
        if is_right:
            add_cube(wbone, [-14.8, 36.8, -4.6], [6, 6, 9], solid_bevel_fn(IRON_SP, IRON_HI, IRON_DK, mat_tile=MAT_IRON))
            add_cube(wbone, [-15.2, 35.5, -3.5], [2, 3, 7], solid_bevel_fn(IRON_HI, IRON_MD, IRON_DK, mat_tile=MAT_IRON))
        else:
            add_cube(wbone, [8.8, 36.8, -4.6], [7, 6, 9], solid_bevel_fn(GOLD_SP, GOLD_HI, GOLD_DK, mat_tile=MAT_GOLD))
            add_cube(wbone, [10.0, 35.2, -4.2], [6, 2, 8], solid_bevel_fn(GOLD_HI, GOLD_MD, GOLD_DK, mat_tile=MAT_GOLD))

        # Thick slate-blue feathered inner wing arm
        ix = -26 if is_right else 9
        add_cube(wbone, [ix, 35.5, -3.2], [17, 7, 6], mottled_feather_fn(pal_slate_back, seed=40 + sign_x))
        # Rope coils wrapped tightly around wing wrist + hanging rope tail & vine leaves!
        rx = -22.5 if is_right else 18.5
        add_cube(wbone, [rx, 34.8, -3.8], [4, 8, 7], rope_fn)
        add_cube(wbone, [rx + 1.0, 26.5, -3.8], [1, 9, 1], rope_fn, rotation=[0, 0, sign_x * -12], pivot=[rx + 1.5, 35, -3.3])
        add_cube(wbone, [rx + 2.2, 28.0, -3.4], [1, 7, 1], solid_bevel_fn(VINE_HI, VINE_MD, VINE_DK), rotation=[0, 0, sign_x * 16], pivot=[rx + 2.5, 35, -3.0])
        # Lush brown secondary feather curtain hanging UNDER inner wing!
        add_cube(wbone, [ix, 23.0, -0.5], [17, 13, 1],
                 secondary_feather_curtain_fn(flip_x=is_right, seed=1 if is_right else 2),
                 face_overrides={"east": None, "west": None, "up": None, "down": None})

        # Outer wing arm & DRAMATIC splayed primary flight feathers (arched slightly forward-down!)
        tbone = add_bone(f"{side_name}_tip", [sign_x * 26, 38.5, 0], wbone, rotation=[0, sign_x * 10, -sign_x * 22])
        ox = -42 if is_right else 25
        add_cube(tbone, [ox, 35.8, -2.5], [17, 6, 5], mottled_feather_fn(pal_slate_back, seed=45 + sign_x))
        # Outer secondary feather curtain
        add_cube(tbone, [ox, 24.5, -0.5], [17, 12, 1],
                 secondary_feather_curtain_fn(flip_x=is_right, seed=3 if is_right else 4),
                 face_overrides={"east": None, "west": None, "up": None, "down": None})

        # 6 dramatic stepped slate & brown primary flight feathers fanning seamlessly outward!
        primaries = [
            (39.8, 16, -26, SLATE_HI, SLATE_DK),
            (37.8, 18, -15, SLATE_MD, BROWN_DK),
            (35.6, 17, -4, BROWN_HI, BROWN_DK),
            (33.4, 15, 7, SLATE_MD, BROWN_DK),
            (31.2, 13, 18, BROWN_MD, BROWN_DK),
            (29.0, 11, 29, CREAM_FEATH, BROWN_DK),
        ]
        for fy, flen, rdeg, c_hi, c_dk in primaries:
            px_start = (-42 - flen + 2) if is_right else 40
            rz = rdeg if is_right else -rdeg
            add_cube(
                tbone, [px_start, fy - 1.5, -1.0], [flen, 3, 2],
                solid_bevel_fn(c_hi, mix(c_hi, c_dk, 0.5), c_dk),
                rotation=[0, 0, rz], pivot=[sign_x * 40, fy, 0],
            )

    build_wing("wing_right", -1)
    build_wing("wing_left", 1)

    # ---- Perky Raised Spread Eagle Tail Fan (+rx lifts +Z tip UP proudly!) ----
    tail = add_bone("tail", [0, 23, 7], "body", rotation=[24, 0, 0])
    add_cube(tail, [-8, 22, 6.5], [16, 1, 10],
             tail_fan_fn,
             face_overrides={"east": None, "west": None, "north": None, "south": None},
             rotation=[14, 0, 0], pivot=[0, 23, 7])
    add_cube(tail, [-6, 21, 7], [12, 4, 8], mottled_feather_fn(pal_slate_back, seed=55), rotation=[10, 0, 0], pivot=[0, 23, 7])

    # ---- Springy Bent-Knee Digitigrade Bird Legs (thigh forward, shin back -> instant agility!) ----
    for side_name, sx in [("leg_right", -5.5), ("leg_left", 5.5)]:
        leg = add_bone(side_name, [sx, 21, 0], "root", rotation=[-18, 0, 0])
        # Bushy brown-feathered thigh angling forward
        add_cube(leg, [sx - 3.6, 12.2, -3.6], [7, 10, 7], mottled_feather_fn(pal_brown_thigh, seed=60))
        # Reverse-hinged lower shin angling down-back to planted raptor foot!
        shin = add_bone(f"{side_name}_shin", [sx, 12.5, 0], leg, rotation=[32, 0, 0])
        add_cube(shin, [sx - 2.0, 2.2, -2.0], [4, 11, 4], ringed_shin_fn)
        # Foot hub stays flat planted on ground (counter-rotate -14° total!)
        foot = add_bone(f"{side_name}_foot", [sx, 2.4, 0], shin, rotation=[-14, 0, 0])
        add_cube(foot, [sx - 2.5, 0, -2.5], [5, 3, 5], solid_bevel_fn(CLAW_HI, CLAW_MD, CLAW_DK))
        # Center toe + dark claw
        add_cube(foot, [sx - 1.5, 0, -8.2], [3, 2, 6], solid_bevel_fn(CLAW_HI, CLAW_MD, CLAW_DK))
        add_cube(foot, [sx - 1.2, 0, -10.5], [2, 2, 3], solid_bevel_fn(TALON_HI, TALON_DK, TALON_DK))
        # Outer splayed toes + dark claws
        add_cube(foot, [sx - 4.6, 0, -7.2], [2, 2, 6], solid_bevel_fn(CLAW_HI, CLAW_MD, CLAW_DK), rotation=[0, 24, 0], pivot=[sx, 1, -2])
        add_cube(foot, [sx - 4.5, 0, -9.4], [2, 2, 2], solid_bevel_fn(TALON_HI, TALON_DK, TALON_DK), rotation=[0, 24, 0], pivot=[sx, 1, -2])
        add_cube(foot, [sx + 2.2, 0, -7.2], [2, 2, 6], solid_bevel_fn(CLAW_HI, CLAW_MD, CLAW_DK), rotation=[0, -24, 0], pivot=[sx, 1, -2])
        add_cube(foot, [sx + 2.2, 0, -9.4], [2, 2, 2], solid_bevel_fn(TALON_HI, TALON_DK, TALON_DK), rotation=[0, -24, 0], pivot=[sx, 1, -2])
        # Rear spur talon
        add_cube(foot, [sx - 1.2, 0.5, 2.2], [2, 2, 4], solid_bevel_fn(CLAW_MD, CLAW_DK, CLAW_DK))
        add_cube(foot, [sx - 1.0, 0.2, 5.5], [2, 2, 2], solid_bevel_fn(TALON_HI, TALON_DK, TALON_DK))

    flush()

    geo = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.crazy_bird",
                "texture_width": 256,
                "texture_height": 256,
                "visible_bounds_width": 9.0,
                "visible_bounds_height": 6.0,
                "visible_bounds_offset": [0, 2.4, 0],
            },
            "bones": list(bones.values()),
        }],
    }

    (RES / "geo" / "crazy_bird.geo.json").write_text(json.dumps(geo, indent=2), encoding="utf-8")
    atlas.img.save(RES / "textures" / "entity" / "crazy_bird.png")
    atlas.glow.save(RES / "textures" / "entity" / "crazy_bird_glowmask.png")

    # ---- Keep ALL 8 animations compatible with CrazyBirdEntity.java ----
    def kf(vals: dict[str, list[float]]):
        return {t: {"post": v, "lerp_mode": "catmullrom"} for t, v in vals.items()}

    animations = {
        "format_version": "1.8.0",
        "animations": {
            "animation.crazy_bird.idle": {
                "loop": True,
                "animation_length": 2.4,
                "bones": {
                    "body": {
                        "position": kf({"0.0": [0, 0, 0], "0.6": [0, 1.4, 0], "1.2": [0, -0.5, 0], "1.8": [0, 1.2, 0], "2.4": [0, 0, 0]}),
                        "rotation": kf({"0.0": [10, 0, 0], "0.6": [13, 2, -2], "1.2": [8, -2, 2], "1.8": [12, 0, -1], "2.4": [10, 0, 0]}),
                    },
                    "neck": {"rotation": {"0.0": [16, 0, 0], "0.22": [24, 6, 0], "0.7": [24, 6, 0], "0.85": [8, -8, 0], "1.4": [8, -8, 0], "1.6": [22, 2, 0], "2.4": [16, 0, 0]}},
                    "head": {"rotation": {"0.0": [-26, 0, -4], "0.18": [-20, 16, 12], "0.65": [-20, 16, 12], "0.8": [-18, -18, -14], "1.35": [-18, -18, -14], "1.55": [-34, 6, 8], "2.0": [-24, -4, -6], "2.4": [-26, 0, -4]}},
                    "beak_lower": {"rotation": kf({"0.0": [10, 0, 0], "0.3": [24, 0, 0], "0.5": [8, 0, 0], "1.0": [22, 0, 0], "1.2": [6, 0, 0], "1.8": [18, 0, 0], "2.4": [10, 0, 0]})},
                    "wing_right": {"rotation": kf({"0.0": [-8, 16, -14], "0.6": [-4, 12, -22], "1.2": [-10, 18, -8], "1.8": [-5, 14, -20], "2.4": [-8, 16, -14]})},
                    "wing_right_tip": {"rotation": kf({"0.0": [0, -10, 22], "0.75": [0, -12, 12], "1.35": [0, -6, 32], "1.95": [0, -12, 14], "2.4": [0, -10, 22]})},
                    "wing_left": {"rotation": kf({"0.0": [-8, -16, 14], "0.6": [-4, -12, 22], "1.2": [-10, -18, 8], "1.8": [-5, -14, 20], "2.4": [-8, -16, 14]})},
                    "wing_left_tip": {"rotation": kf({"0.0": [0, 10, -22], "0.75": [0, 12, -12], "1.35": [0, 6, -32], "1.95": [0, 12, -14], "2.4": [0, 10, -22]})},
                    "tail": {"rotation": kf({"0.0": [24, 0, 0], "0.4": [34, 6, 0], "0.8": [20, -6, 0], "1.2": [32, 4, 0], "1.6": [22, -5, 0], "2.0": [34, 3, 0], "2.4": [24, 0, 0]})},
                },
            },
            "animation.crazy_bird.walk": {
                "loop": True,
                "animation_length": 0.72,
                "bones": {
                    "body": {
                        "position": kf({"0.0": [0, -1.0, 0], "0.18": [0, 2.8, 0], "0.36": [0, -1.0, 0], "0.54": [0, 2.8, 0], "0.72": [0, -1.0, 0]}),
                        "rotation": kf({"0.0": [14, -4, -7], "0.18": [10, 0, 0], "0.36": [14, 4, 7], "0.54": [10, 0, 0], "0.72": [14, -4, -7]}),
                    },
                    "neck": {"rotation": kf({"0.0": [28, 0, 0], "0.18": [6, 0, 0], "0.36": [28, 0, 0], "0.54": [6, 0, 0], "0.72": [28, 0, 0]})},
                    "head": {"rotation": kf({"0.0": [-36, -8, 6], "0.18": [-16, 0, 0], "0.36": [-36, 8, -6], "0.54": [-16, 0, 0], "0.72": [-36, -8, 6]})},
                    "leg_right": {"rotation": kf({"0.0": [22, 0, 0], "0.18": [-18, 0, 0], "0.36": [-48, 0, 0], "0.54": [-10, 0, 0], "0.72": [22, 0, 0]})},
                    "leg_right_shin": {"rotation": kf({"0.0": [18, 0, 0], "0.18": [42, 0, 0], "0.36": [26, 0, 0], "0.54": [48, 0, 0], "0.72": [18, 0, 0]})},
                    "leg_left": {"rotation": kf({"0.0": [-48, 0, 0], "0.18": [-10, 0, 0], "0.36": [22, 0, 0], "0.54": [-18, 0, 0], "0.72": [-48, 0, 0]})},
                    "leg_left_shin": {"rotation": kf({"0.0": [26, 0, 0], "0.18": [48, 0, 0], "0.36": [18, 0, 0], "0.54": [42, 0, 0], "0.72": [26, 0, 0]})},
                    "wing_right": {"rotation": kf({"0.0": [-10, 18, -22], "0.18": [-6, 10, -4], "0.36": [-10, 18, -22], "0.54": [-6, 10, -4], "0.72": [-10, 18, -22]})},
                    "wing_right_tip": {"rotation": kf({"0.0": [0, -10, 12], "0.24": [0, -8, 36], "0.42": [0, -10, 12], "0.60": [0, -8, 36], "0.72": [0, -10, 12]})},
                    "wing_left": {"rotation": kf({"0.0": [-10, -18, 22], "0.18": [-6, -10, 4], "0.36": [-10, -18, 22], "0.54": [-6, -10, 4], "0.72": [-10, -18, 22]})},
                    "wing_left_tip": {"rotation": kf({"0.0": [0, 10, -12], "0.24": [0, 8, -36], "0.42": [0, 10, -12], "0.60": [0, 8, -36], "0.72": [0, 10, -12]})},
                    "tail": {"rotation": kf({"0.0": [32, -8, 0], "0.18": [18, 0, 0], "0.36": [32, 8, 0], "0.54": [18, 0, 0], "0.72": [32, -8, 0]})},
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
                    "wing_right": {"rotation": kf({"0.0": [0, 0, 18], "0.4": [0, 0, -15], "1.2": [0, 0, -10], "1.6": [0, 0, 18]})},
                    "wing_left": {"rotation": kf({"0.0": [0, 0, -18], "0.4": [0, 0, 15], "1.2": [0, 0, 10], "1.6": [0, 0, -18]})},
                    "beak_lower": {"rotation": kf({"0.0": [8, 0, 0], "0.6": [38, 0, 0], "1.1": [32, 0, 0], "1.6": [8, 0, 0]})},
                },
            },
            "animation.crazy_bird.spray_attack": {
                "loop": False,
                "animation_length": 3.0,
                "bones": {
                    "root": {"rotation": kf({"0.0": [0, 0, 0], "0.45": [0, 180, 0], "2.55": [0, 180, 0], "3.0": [0, 360, 0]})},
                    "body": {
                        "position": kf({"0.0": [0, 0, 0], "0.5": [0, -4, 0], "2.5": [0, -4, 0], "3.0": [0, 0, 0]}),
                        "rotation": kf({
                            "0.0": [0, 0, 0], "0.55": [28, 0, 0], "0.85": [34, 0, -5],
                            "1.2": [26, 0, 5], "1.6": [34, 0, -5], "2.0": [26, 0, 5], "2.4": [32, 0, 0], "3.0": [0, 0, 0],
                        }),
                    },
                    "tail": {"rotation": kf({"0.0": [0, 0, 0], "0.55": [55, 0, 0], "0.85": [72, 0, 0], "1.2": [52, 0, 0], "1.6": [72, 0, 0], "2.0": [52, 0, 0], "2.4": [68, 0, 0], "3.0": [0, 0, 0]})},
                    "wing_right": {"rotation": kf({"0.0": [0, 0, 18], "0.5": [0, 0, -12], "2.5": [0, 0, -12], "3.0": [0, 0, 18]})},
                    "wing_left": {"rotation": kf({"0.0": [0, 0, -18], "0.5": [0, 0, 12], "2.5": [0, 0, 12], "3.0": [0, 0, -18]})},
                },
            },
            "animation.crazy_bird.mad_screech": {
                "loop": False,
                "animation_length": 1.8,
                "bones": {
                    "body": {"rotation": kf({"0.0": [0, 0, 0], "0.45": [-18, 0, 0], "1.2": [-22, 0, 0], "1.8": [0, 0, 0]})},
                    "head": {"rotation": kf({"0.0": [0, 0, 0], "0.45": [-26, 0, 0], "0.75": [-32, -8, 6], "1.0": [-30, 8, -6], "1.25": [-32, -6, 6], "1.8": [0, 0, 0]})},
                    "beak_lower": {"rotation": kf({"0.0": [8, 0, 0], "0.45": [52, 0, 0], "1.35": [52, 0, 0], "1.8": [8, 0, 0]})},
                    "wing_right": {"rotation": kf({"0.0": [0, 0, 18], "0.45": [-10, -20, -35], "1.3": [-10, -20, -25], "1.8": [0, 0, 18]})},
                    "wing_left": {"rotation": kf({"0.0": [0, 0, -18], "0.45": [-10, 20, 35], "1.3": [-10, 20, 25], "1.8": [0, 0, -18]})},
                },
            },
            "animation.crazy_bird.wing_flap": {
                "loop": False,
                "animation_length": 1.6,
                "bones": {
                    "body": {"position": kf({"0.0": [0, 0, 0], "0.4": [0, 6, 0], "0.85": [0, 7, 0], "1.3": [0, 4.5, 0], "1.6": [0, 0, 0]}),
                             "rotation": kf({"0.0": [10, 0, 0], "0.4": [-4, 0, 0], "0.9": [-2, 0, 0], "1.6": [10, 0, 0]})},
                    "wing_right": {
                        "rotation": kf({
                            "0.0": [-8, 16, -14], "0.28": [-10, 6, -54], "0.52": [14, 28, 42],
                            "0.78": [-10, 6, -54], "1.0": [14, 28, 42],
                            "1.22": [-10, 6, -50], "1.42": [14, 28, 42], "1.6": [-8, 16, -14],
                        })
                    },
                    "wing_right_tip": {
                        "rotation": kf({
                            "0.0": [0, -10, 22], "0.34": [0, -8, -22], "0.58": [0, -12, 46],
                            "0.84": [0, -8, -22], "1.06": [0, -12, 46],
                            "1.28": [0, -8, -20], "1.48": [0, -12, 44], "1.6": [0, -10, 22],
                        })
                    },
                    "wing_left": {
                        "rotation": kf({
                            "0.0": [-8, -16, 14], "0.28": [-10, -6, 54], "0.52": [14, -28, -42],
                            "0.78": [-10, -6, 54], "1.0": [14, -28, -42],
                            "1.22": [-10, -6, 50], "1.42": [14, -28, -42], "1.6": [-8, -16, 14],
                        })
                    },
                    "wing_left_tip": {
                        "rotation": kf({
                            "0.0": [0, 10, -22], "0.34": [0, 8, 22], "0.58": [0, 12, -46],
                            "0.84": [0, 8, 22], "1.06": [0, 12, -46],
                            "1.28": [0, 8, 20], "1.48": [0, 12, -44], "1.6": [0, 10, -22],
                        })
                    },
                },
            },
            "animation.crazy_bird.rampage_charge": {
                "loop": True,
                "animation_length": 0.42,
                "bones": {
                    "body": {"rotation": kf({"0.0": [32, 0, -8], "0.21": [32, 0, 8], "0.42": [32, 0, -8]})},
                    "neck": {"rotation": kf({"0.0": [18, 0, 4], "0.21": [18, 0, -4], "0.42": [18, 0, 4]})},
                    "head": {"rotation": kf({"0.0": [-42, 0, 6], "0.21": [-42, 0, -6], "0.42": [-42, 0, 6]})},
                    "beak_lower": {"rotation": kf({"0.0": [36, 0, 0], "0.21": [46, 0, 0], "0.42": [36, 0, 0]})},
                    "leg_right": {"rotation": kf({"0.0": [46, 0, 0], "0.21": [-56, 0, 0], "0.42": [46, 0, 0]})},
                    "leg_right_shin": {"rotation": kf({"0.0": [12, 0, 0], "0.21": [46, 0, 0], "0.42": [12, 0, 0]})},
                    "leg_left": {"rotation": kf({"0.0": [-56, 0, 0], "0.21": [46, 0, 0], "0.42": [-56, 0, 0]})},
                    "leg_left_shin": {"rotation": kf({"0.0": [46, 0, 0], "0.21": [12, 0, 0], "0.42": [46, 0, 0]})},
                    "wing_right": {"rotation": kf({"0.0": [-6, 20, -34], "0.21": [-6, 20, 24], "0.42": [-6, 20, -34]})},
                    "wing_left": {"rotation": kf({"0.0": [-6, -20, 34], "0.21": [-6, -20, -24], "0.42": [-6, -20, 34]})},
                },
            },
            "animation.crazy_bird.stunned": {
                "loop": True,
                "animation_length": 1.0,
                "bones": {
                    "body": {"position": kf({"0.0": [0, -5, 0], "0.5": [0, -6, 0], "1.0": [0, -5, 0]}), "rotation": kf({"0.0": [12, 0, -8], "0.5": [12, 0, 8], "1.0": [12, 0, -8]})},
                    "head": {"rotation": kf({"0.0": [18, -20, 18], "0.25": [28, 0, -18], "0.5": [18, 20, -18], "0.75": [8, 0, 18], "1.0": [18, -20, 18]})},
                    "wing_right": {"rotation": kf({"0.0": [0, 0, 48], "0.5": [0, 0, 42], "1.0": [0, 0, 48]})},
                    "wing_left": {"rotation": kf({"0.0": [0, 0, -48], "0.5": [0, 0, -42], "1.0": [0, 0, -48]})},
                },
            },
        },
    }
    (RES / "animations" / "crazy_bird.animation.json").write_text(json.dumps(animations, indent=2), encoding="utf-8")
    print(f"[EXPORTED] crazy_bird v2 box_uv={atlas.y + atlas.row_h}/256 png=512x512")

    render_preview(geo, atlas.img, atlas.glow, PREVIEW_PATH)


def build_crazy_chick():
    """Upgrade crazy_chick texture to soft mottled feathers matching Crazy Bird v2."""
    atlas = BoxUVAtlas(64, 64, scale=2)
    bones = []
    pal_gold = [GOLD_FEATH_SP, GOLD_FEATH_HI, GOLD_FEATH_MD, GOLD_FEATH_SH]

    def add_bone(name, pivot, parent=None):
        b = {"name": name, "pivot": pivot, "cubes": []}
        if parent:
            b["parent"] = parent
        bones.append(b)
        return b

    def add_cube(bone, origin, size, paint_fn, face_overrides=None):
        w, h, d = [max(1, int(round(s))) for s in size]
        u, v = atlas.alloc_box(w, h, d)
        atlas.fill_box(u, v, w, h, d, paint_fn, face_overrides)
        bone["cubes"].append({"origin": origin, "size": size, "uv": [u, v]})

    add_bone("root", [0, 0, 0])
    body = add_bone("body", [0, 5, 0], "root")
    add_cube(body, [-3.5, 4, -4], [7, 6, 8], mottled_feather_fn(pal_gold, seed=71))

    def chick_face(x, y, w, h):
        base = mottled_feather_fn(pal_gold, seed=72)(x, y, w, h)
        if int(w * 0.12) <= x <= int(w * 0.42) and int(h * 0.25) <= y <= int(h * 0.65):
            return PUPIL_BK if (int(w * 0.24) <= x <= int(w * 0.36) and int(h * 0.35) <= y <= int(h * 0.52)) else EYE_WHITE
        if int(w * 0.56) <= x <= int(w * 0.88) and int(h * 0.20) <= y <= int(h * 0.68):
            return PUPIL_BK if (int(w * 0.66) <= x <= int(w * 0.80) and int(h * 0.38) <= y <= int(h * 0.56)) else EYE_WHITE
        return base

    head = add_bone("head", [0, 10, -2], "body")
    add_cube(head, [-3, 9.5, -5], [6, 5.5, 6], mottled_feather_fn(pal_gold, seed=73), {"north": chick_face})
    add_cube(head, [-1.5, 10.5, -7.5], [3, 2, 2.5], solid_bevel_fn(BEAK_HI, BEAK_MD, BEAK_DK))
    add_cube(head, [-0.6, 15, -2], [1.2, 2.5, 1.2], solid_bevel_fn(BROWN_HI, BROWN_DK, BROWN_DK))

    wr = add_bone("wing_right", [-3.5, 8.5, 0], "body")
    add_cube(wr, [-6.5, 5.5, -2.5], [3, 4, 5], mottled_feather_fn([BROWN_HI, BROWN_MD, GOLD_FEATH_SH], seed=74))
    wl = add_bone("wing_left", [3.5, 8.5, 0], "body")
    add_cube(wl, [3.5, 5.5, -2.5], [3, 4, 5], mottled_feather_fn([BROWN_HI, BROWN_MD, GOLD_FEATH_SH], seed=75))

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
    print("[EXPORTED] crazy_chick v2")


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
                "east": [(x1, y1, z0), (x1, y1, z1), (x1, y0, z1), (x1, y0, z0)],
                "west": [(x0, y1, z1), (x0, y1, z0), (x0, y0, z0), (x0, y0, z1)],
                "up": [(x0, y1, z1), (x1, y1, z1), (x1, y1, z0), (x0, y1, z0)],
                "down": [(x0, y0, z0), (x1, y0, z0), (x1, y0, z1), (x0, y0, z1)],
            }
            fm = box_faces(c["uv"][0], c["uv"][1], w, h, d)
            for fn, pts in corners.items():
                fx, fy, fw, fh = fm[fn]
                crop = tex_img.crop((fx * 2, fy * 2, (fx + fw) * 2, (fy + fh) * 2))
                gcrop = glow_img.crop((fx * 2, fy * 2, (fx + fw) * 2, (fy + fh) * 2))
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

    # Hero pose slight open wings + gaping jaw so we inspect true concept energy!
    views = [("Front", 0, 6), ("3/4 Hero", 28, 10), ("Side", 90, 4), ("Back", 180, 6)]
    cw, chh = 440, 400
    sheet = Image.new("RGBA", (cw * 4, chh), (46, 52, 64, 255))
    glow_layer = Image.new("RGBA", (cw * 4, chh), CLEAR)
    sp = sheet.load()
    gp = glow_layer.load()
    sd = ImageDraw.Draw(sheet)

    for vi, (lbl, yd, pd) in enumerate(views):
        yaw, pit = math.radians(yd), math.radians(pd)
        cy, sy, cp, sp2 = math.cos(yaw), math.sin(yaw), math.cos(pit), math.sin(pit)
        ox, oy, sc = vi * cw + cw // 2, chh - 36, 3.45
        pb = {}
        for tp, crop, gcrop in quads:
            def pr(p):
                x, y, z = p
                xr = x * cy - z * sy
                zr = x * sy + z * cy
                yr = (y - 30) * cp + zr * sp2
                z2 = -(y - 30) * sp2 + zr * cp
                return (ox + xr * sc, oy - (yr + 30) * sc, z2)

            p0, p1, p2, p3 = [pr(p) for p in tp]
            ux, uy, uz = tp[1][0] - tp[0][0], tp[1][1] - tp[0][1], tp[1][2] - tp[0][2]
            vx, vy, vz = tp[3][0] - tp[0][0], tp[3][1] - tp[0][1], tp[3][2] - tp[0][2]
            nx, ny, nz = uy * vz - uz * vy, uz * vx - ux * vz, ux * vy - uy * vx
            nl = math.sqrt(nx * nx + ny * ny + nz * nz) or 1.0
            nx, ny, nz = nx / nl, ny / nl, nz / nl
            light = max(0.68, min(1.06, 0.84 + 0.22 * (ny * 0.7 - nz * 0.5 + nx * 0.2)))
            sw, sh = crop.size
            cpx = crop.load()
            gpx_c = gcrop.load()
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
                            gc = gpx_c[sxi, syi]
                            is_em = gc[3] > 20
                            c_out = col if is_em else (min(255, int(col[0] * light)), min(255, int(col[1] * light)), min(255, int(col[2] * light)), 255)
                            pb[(ix, iy)] = (pzf, c_out, gc if is_em else None)
        for (ix, iy), (_, col, gc) in pb.items():
            sp[ix, iy] = col
            if gc:
                gp[ix, iy] = (gc[0], gc[1], gc[2], 190)
        sd.text((vi * cw + 12, 10), lbl, fill=(240, 230, 190, 255))

    sheet = Image.alpha_composite(sheet, glow_layer.filter(ImageFilter.GaussianBlur(radius=4)))
    sheet = Image.alpha_composite(sheet, glow_layer)
    sheet.save(out_path)
    print(f"[PREVIEW] Saved {out_path}")


if __name__ == "__main__":
    build_crazy_bird()
    build_crazy_chick()
