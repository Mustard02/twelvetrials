"""Trial Sentinel v17.1 — Majestic Celestial Silver Dragonborn Paladin (100% Original, 512x512 Per-Face UV)

Majesty & Silhouette Upgrade over v17:
  1. Fierce Predatory Dragon Gaze (ZERO derp!):
     - Narrow 0.80u slanted glowing cyan-white reptilian slit eyes recessed beneath heavy
       forward-angled scowling brow ridges (+16 deg scowl) + subtle downward sovereign chin poise!
     - Sleeker 3-stage tapered dragon snout with arched nasal ridge, dark inner mouth cavity
       making white dragon fangs pop crisply, and layered swept silver-gold cheek frill crests!
     - Long, sweeping backward-arching golden dragon horns (regal dragon-king crown silhouette,
       never straight goat-ears!).
  2. Heroic Inverted-Triangle Paladin Stance:
     - Broad 11.6u angled V-prow silver chest cuirass + flared winged lamellar pauldrons +
       wide grounded battle stance (eliminating stiff straight-leg "standing at attention" look).
  3. Towering Clean Sky-Azure Dragon Wings:
     - Raised high wing wrists (wy=46.5, wingspan ~60u!) with clean non-overlapping scalloped
       azure sails (ZERO intersecting dark scallop arcs inside the wing!).
  4. Solid 3D Sapphire-Gold Triangular Dragon Tail + Beveled Radiant Sapphire Greatsword.
"""

from __future__ import annotations

import json
import math
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter
from vivid_materials import get_tile, sample, blend_rgba, scale_rgb

RES = Path(r"d:\antigravity\Work\mod_project\src\main\resources\assets\twelvetrials")
SCRATCH = Path(r"C:\Users\liu\.gemini\antigravity\brain\2481cb8b-e288-49ad-b51d-2febaf444d9b\scratch")
PREVIEW_FULL = SCRATCH / "trial_sentinel_v17_full.png"
PREVIEW_CLOSE = SCRATCH / "trial_sentinel_v17_closeup.png"

TEX_W, TEX_H = 512, 512
CLEAR = (0, 0, 0, 0)

# Verified ComfyUI Seamless Material Masters
MAT_SSCALE = get_tile("silver_white_dragon_scales", (64, 64), sat=0.95, bright=1.06, contrast=1.08)
MAT_GOLD = get_tile("gold_plate_clean", (64, 64), sat=1.08, bright=1.08, contrast=1.06)
MAT_SILVER = get_tile("forged_cobalt_iron", (64, 64), sat=0.65, bright=1.42, contrast=1.12)
MAT_AZURE = get_tile("azure_velvet", (64, 64), sat=1.12, bright=1.08, contrast=1.06)
MAT_SAPPH = get_tile("sapphire_crystal", (48, 48), sat=1.16, bright=1.10, contrast=1.14)
MAT_DARK = get_tile("silver_white_dragon_scales", (64, 64), sat=1.15, bright=0.34, contrast=1.18)


def rgb(hex_s: str, a: int = 255):
    h = hex_s.lstrip("#")
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


class RectPacker:
    def __init__(self, w: int, h: int) -> None:
        self.w, self.h = w, h
        self.x, self.y, self.row_h = 1, 1, 0

    def alloc(self, rw: int, rh: int) -> tuple[int, int]:
        rw = max(2, int(rw))
        rh = max(2, int(rh))
        pw, ph = rw + 1, rh + 1
        if self.x + pw > self.w:
            self.x = 1
            self.y += self.row_h
            self.row_h = 0
        if self.y + ph > self.h:
            raise RuntimeError(f"512x512 Per-face UV overflow at ({self.x},{self.y}) need {rw}x{rh}")
        ux, uy = self.x, self.y
        self.x += pw
        self.row_h = max(self.row_h, ph)
        return ux, uy


# Luminous Concept B Celestial Silver & Azure Palette
G_WH = rgb("#FFF8D4")
G_SP = rgb("#FDE178")
G_HI = rgb("#F0BC3A")
G_SH = rgb("#A86B14")

S_WH = rgb("#FFFFFF")
S_SP = rgb("#EEF5FF")
S_HI = rgb("#D4E4F8")
S_SH = rgb("#6C87AC")

SC_WH = rgb("#FFFFFF")
SC_HI = rgb("#EEF3FA")
SC_SH = rgb("#AEBFD8")

AZ_SP = rgb("#5CE2FF")
AZ_HI = rgb("#1AA8EC")
AZ_MD = rgb("#0C72BE")
AZ_SH = rgb("#084888")

SA_SP = rgb("#B8F2FF")
SA_HI = rgb("#2084FF")
SA_MD = rgb("#0E48D8")

DK_HI = rgb("#3A465C")
DK_MD = rgb("#242D3E")
DK_SH = rgb("#141926")

EYE_GLOW = rgb("#6CF8FF")
EYE_CORE = rgb("#FFFFFF")
EYE_RIM = rgb("#0D1526")
FANG_WH = rgb("#FFFDF8")
MOUTH_DK = rgb("#1D1828")


# =============================================================================
#  PER-FACE HIGH-CRAFT PAINTERS
# =============================================================================
def paint_silver_armor(px, u, v, w, h, fn, gold_trim=True):
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = dx / max(1, w - 1)
            mt = sample(MAT_SILVER, dx * 2, dy * 2, ox=u, oy=v)
            c = blend_rgba(mt, S_SP, 0.36)
            if gold_trim and w >= 6 and h >= 6 and (dy == 0 or dy == h - 1 or (fn in ("north", "south") and (dx == 0 or dx == w - 1))):
                gm = sample(MAT_GOLD, dx * 2, dy * 2, ox=u, oy=v)
                c = blend_rgba(gm, G_SP if dy == 0 else G_HI, 0.36)
            elif fn == "up":
                c = blend_rgba(c, S_WH, 0.46)
            elif fn == "down":
                c = scale_rgb(c, 0.72)
            else:
                diag = tx * 0.55 + ty * 0.45
                if 0.14 <= diag <= 0.34:
                    c = blend_rgba(c, S_WH, 0.44)
                elif diag >= 0.76:
                    c = blend_rgba(scale_rgb(c, 0.78), S_SH, 0.28)
                if dy == 1 and dx < w - 1:
                    c = blend_rgba(c, S_WH, 0.36)
            px[u + dx, v + dy] = c


def paint_gold(px, u, v, w, h, fn):
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = dx / max(1, w - 1)
            mt = sample(MAT_GOLD, dx * 2, dy * 2, ox=u, oy=v)
            if fn == "up":
                c = blend_rgba(mt, G_SP, 0.40)
            elif fn == "down":
                c = scale_rgb(mt, 0.74)
            else:
                if dy == 0 or dx == 0:
                    c = blend_rgba(mt, G_WH, 0.48)
                elif dy == h - 1 or dx == w - 1:
                    c = blend_rgba(scale_rgb(mt, 0.76), G_SH, 0.32)
                else:
                    diag = tx * 0.5 + ty * 0.5
                    c = blend_rgba(mt, G_SP, 0.28) if 0.16 <= diag <= 0.38 else mt
            px[u + dx, v + dy] = c


def paint_silver_scales(px, u, v, w, h, fn, ridge=False):
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            mt = sample(MAT_SSCALE, dx, dy, ox=u, oy=v)
            c = blend_rgba(mt, SC_HI, 0.58)
            if fn == "up":
                c = blend_rgba(c, SC_WH, 0.46)
            elif fn == "down":
                c = blend_rgba(scale_rgb(c, 0.82), SC_SH, 0.32)
            else:
                if ridge and abs(dx - (w - 1) / 2.0) < max(1.0, w * 0.20):
                    c = blend_rgba(c, SC_WH, 0.50)
                elif ty > 0.76:
                    c = blend_rgba(c, SC_SH, 0.34)
            px[u + dx, v + dy] = c


def paint_dark_scales(px, u, v, w, h, fn):
    for dy in range(h):
        for dx in range(w):
            mt = sample(MAT_DARK, dx * 2, dy * 2, ox=u, oy=v)
            c = blend_rgba(mt, DK_MD, 0.38)
            if dx == 0 or dy == 0:
                c = blend_rgba(c, DK_HI, 0.35)
            elif dx == w - 1 or dy == h - 1:
                c = blend_rgba(c, DK_SH, 0.44)
            px[u + dx, v + dy] = c


def paint_sapphire(px, gpx, u, v, w, h, fn):
    cx, cy = (w - 1) / 2.0, (h - 1) / 2.0
    for dy in range(h):
        for dx in range(w):
            sm = sample(MAT_SAPPH, dx * 2, dy * 2, ox=u, oy=v)
            d = math.hypot((dx - cx) / max(1.0, cx), (dy - cy) / max(1.0, cy))
            if d < 0.38:
                c = blend_rgba(sm, SA_SP, 0.58)
                gpx[u + dx, v + dy] = (90, 215, 255, 245)
            elif d < 0.75:
                c = blend_rgba(sm, SA_HI, 0.34)
                gpx[u + dx, v + dy] = (36, 138, 255, 205)
            else:
                c = blend_rgba(sm, SA_MD, 0.40)
                gpx[u + dx, v + dy] = (20, 82, 235, 145)
            px[u + dx, v + dy] = c


def paint_azure_cloth(px, gpx, u, v, w, h, fn, emblem=False, taper=False):
    cx = (w - 1) / 2.0
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = abs(dx - cx) / max(1.0, cx) if w > 1 else 0.0
            if taper and ty > 0.78 and tx > (1.0 - (ty - 0.78) / 0.22):
                px[u + dx, v + dy] = CLEAR
                continue
            is_border = (dx <= 1 or dx >= w - 2 or dy >= h - 2 or
                         (taper and ty > 0.74 and tx > (1.0 - (ty - 0.74) / 0.26) - 0.14))
            if is_border:
                gm = sample(MAT_GOLD, dx * 2, dy * 2, ox=u, oy=v)
                c = blend_rgba(gm, G_SP, 0.38)
            else:
                am = sample(MAT_AZURE, dx * 2, dy * 2, ox=u, oy=v)
                fold = 0.5 + 0.5 * math.sin(dx * 0.45)
                c = blend_rgba(am, AZ_SP, 0.24 * fold * (1.0 - 0.4 * ty))
                if ty > 0.80:
                    c = blend_rgba(c, AZ_SH, 0.30)
            if emblem and fn in ("north", "south") and w >= 10:
                ed = abs(dx - cx) + abs(dy - h * 0.35)
                if ed <= 4.0:
                    c = G_SP
                if ed <= 2.2:
                    c = SA_SP
                    gpx[u + dx, v + dy] = (80, 215, 255, 225)
            px[u + dx, v + dy] = c


def paint_wing_bay(px, gpx, u, v, w, h, fn, taper_left=False, taper_right=False):
    """Clean single-bay luminous sky-azure dragon wing sail with ONE crisp scalloped bottom arch
    and ZERO overlapping dark rim arcs inside the wing!"""
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = dx / max(1, w - 1)
            # Clean gentle bat-wing concave arch at bottom edge only
            arch = 0.76 + 0.24 * (abs(tx * 2.0 - 1.0) ** 1.45)
            if taper_left and tx < 0.35:
                arch = min(1.0, arch + 0.10 * (1.0 - tx / 0.35))
            if taper_right and tx > 0.65:
                arch = min(1.0, arch + 0.10 * ((tx - 0.65) / 0.35))
            if ty > arch:
                px[u + dx, v + dy] = CLEAR
                continue
            am = sample(MAT_AZURE, dx * 2, dy * 2, ox=u, oy=v)
            if arch - ty < 0.06:
                c = AZ_SH
            elif ty < 0.12:
                c = blend_rgba(am, AZ_MD, 0.34)
            else:
                lum = (1.0 - abs(ty - 0.46) * 1.45) * (0.55 + 0.45 * math.sin(tx * math.pi))
                c = blend_rgba(am, AZ_SP, max(0.0, min(0.46, lum * 0.42)))
                if lum > 0.55:
                    gpx[u + dx, v + dy] = (64, 218, 255, 85)
            px[u + dx, v + dy] = c


def paint_fierce_eye(px, gpx, u, v, w, h, fn, is_left_eye=False):
    """Predatory, razor-narrow glowing dragon eye slit angled aggressively forward-down!
    Zero cartoon square! Deep dark obsidian socket + fierce slanted blazing ice-cyan glare!
    """
    for dy in range(h):
        ny = (dy / max(1, h - 1)) * 2.0 - 1.0  # -1 top, +1 bottom
        for dx in range(w):
            tx = dx / max(1, w - 1)
            # Front of eye (toward snout -Z): on west (-X) face dx=0 is -Z; on east (+X) face dx=w-1 is -Z
            front_t = (1.0 - tx) if not is_left_eye else tx
            # Aggressive slanted upper lid cutting downward toward the snout!
            upper_cut = -0.70 + 0.58 * front_t
            lower_cut = 0.72 - 0.22 * (1.0 - front_t)
            if fn in ("north",):
                # Narrow fierce glowing corner glint visible from dead-front
                if -0.25 <= ny <= 0.55 and 0.15 <= tx <= 0.85:
                    px[u + dx, v + dy] = EYE_CORE if abs(ny - 0.1) < 0.22 else EYE_GLOW
                    gpx[u + dx, v + dy] = (120, 248, 255, 255)
                else:
                    px[u + dx, v + dy] = EYE_RIM
                continue
            if ny < upper_cut or ny > lower_cut or tx < 0.08 or tx > 0.92:
                px[u + dx, v + dy] = EYE_RIM
                continue
            # Razor vertical slit pupil slightly forward toward prey!
            slit_x = 0.62 if is_left_eye else 0.38
            if abs(tx - slit_x) < 0.11:
                px[u + dx, v + dy] = rgb("#081226")
            elif abs(tx - slit_x) < 0.30:
                px[u + dx, v + dy] = EYE_CORE
                gpx[u + dx, v + dy] = (140, 252, 255, 255)
            else:
                px[u + dx, v + dy] = EYE_GLOW
                gpx[u + dx, v + dy] = (64, 224, 255, 235)


def paint_sword_blade(px, gpx, u, v, w, h, fn):
    cx = (w - 1) / 2.0
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            tx = abs(dx - cx) / max(0.5, cx) if w > 1 else 0.0
            sm = sample(MAT_SILVER, dx * 2, dy * 2, ox=u, oy=v)
            if fn in ("north", "south") and tx < 0.34 and ty > 0.12:
                cm = sample(MAT_SAPPH, dx * 2, dy * 2, ox=u, oy=v)
                c = blend_rgba(cm, SA_SP if tx < 0.16 else SA_HI, 0.48)
                gpx[u + dx, v + dy] = (76, 212, 255, 230)
            elif dx == 0 or dx == w - 1 or dy == 0:
                c = S_WH
            else:
                c = blend_rgba(sm, S_SP if dx < cx else S_HI, 0.38)
            px[u + dx, v + dy] = c


def paint_tail_arrow(px, gpx, u, v, w, h, fn):
    if fn not in ("up", "down"):
        paint_silver_armor(px, u, v, w, h, fn, gold_trim=True)
        return
    for dy in range(h):
        for dx in range(w):
            if dx <= 1 or dx >= w - 2:
                gm = sample(MAT_GOLD, dx * 2, dy * 2, ox=u, oy=v)
                c = blend_rgba(gm, G_SP, 0.34)
            else:
                am = sample(MAT_SAPPH, dx * 2, dy * 2, ox=u, oy=v)
                tx = abs(dx - (w - 1) / 2.0) / max(1.0, (w - 1) / 2.0)
                c = blend_rgba(am, AZ_SP, 0.34 * (1.0 - tx))
                if tx < 0.45:
                    gpx[u + dx, v + dy] = (64, 200, 255, 175)
            px[u + dx, v + dy] = c


def paint_greave(px, u, v, w, h, fn):
    cx = (w - 1) / 2.0
    for dy in range(h):
        ty = dy / max(1, h - 1)
        for dx in range(w):
            mt = sample(MAT_SILVER, dx * 2, dy * 2, ox=u, oy=v)
            cyl = 1.0 - abs(dx / max(1, w - 1) - 0.35) * 1.15
            chev = abs(((dy * 0.7 + abs(dx - cx) * 1.1) % 10.0) - 5.0)
            c = blend_rgba(scale_rgb(mt, 0.88 + 0.22 * max(0.0, cyl) - 0.08 * ty), S_SP, 0.30)
            if chev < 1.1:
                c = blend_rgba(c, S_SH, 0.45)
            elif chev < 2.1:
                c = blend_rgba(c, G_SP, 0.55)
            if dy <= 1:
                c = G_SP
            elif dy >= h - 2:
                c = G_HI
            px[u + dx, v + dy] = c


def make_model():
    img = Image.new("RGBA", (TEX_W, TEX_H), CLEAR)
    glow = Image.new("RGBA", (TEX_W, TEX_H), CLEAR)
    px, gpx = img.load(), glow.load()
    packer = RectPacker(TEX_W, TEX_H)
    bones: dict[str, dict] = {}
    pending: list[dict] = []

    def bone(name, pivot, parent=None, rotation=None):
        b = {"name": name, "pivot": [round(float(x), 3) for x in pivot], "cubes": []}
        if parent:
            b["parent"] = parent
        if rotation:
            b["rotation"] = [round(float(x), 3) for x in rotation]
        bones[name] = b

    def cube(bname, origin, size, style, pivot=None, rotation=None, inflate=0.0,
             uv_res=None, faces_only=None):
        pending.append({
            "bname": bname,
            "origin": [round(float(x), 3) for x in origin],
            "size": [round(float(x), 3) for x in size],
            "style": style,
            "pivot": [round(float(x), 3) for x in pivot] if pivot is not None else None,
            "rotation": [round(float(x), 3) for x in rotation] if rotation is not None else None,
            "inflate": round(float(inflate), 3),
            "uv_res": uv_res,
            "faces_only": faces_only,
        })

    def face_dims(size, fn, st, uv_res):
        if uv_res and fn in uv_res:
            return uv_res[fn]
        w, h, d = size
        scale = 2.0
        if st in ("wing_bay", "cape", "tabard", "silver_trim", "greave"):
            scale = 2.2
        if st in ("eye_r", "eye_l"):
            scale = 6.0
        if fn in ("north", "south"):
            fw, fh = w * scale, h * scale
        elif fn in ("east", "west"):
            fw, fh = d * scale, h * scale
        else:
            fw, fh = w * scale, d * scale
        return (max(2, min(46, int(round(fw)))), max(2, min(60, int(round(fh)))))

    def flush():
        face_jobs = []
        cube_records = []
        for idx, it in enumerate(pending):
            st = it["style"]
            faces = it["faces_only"]
            if faces is None:
                if st in ("wing_bay", "cape", "tabard"):
                    faces = ("north", "south")
                else:
                    faces = ("north", "south", "east", "west", "up", "down")
            rec = {"it": it, "uv_dict": {}}
            cube_records.append(rec)
            for fn in faces:
                pw, ph = face_dims(it["size"], fn, st, it["uv_res"])
                face_jobs.append((ph, pw, idx, fn))

        for ph, pw, idx, fn in sorted(face_jobs, key=lambda t: (t[0], t[1]), reverse=True):
            rec = cube_records[idx]
            it = rec["it"]
            st = it["style"]
            u, v = packer.alloc(pw, ph)
            rec["uv_dict"][fn] = {"uv": [u, v], "uv_size": [pw, ph]}

            if st == "silver":
                paint_silver_armor(px, u, v, pw, ph, fn, gold_trim=False)
            elif st == "silver_trim":
                paint_silver_armor(px, u, v, pw, ph, fn, gold_trim=True)
            elif st == "gold":
                paint_gold(px, u, v, pw, ph, fn)
            elif st == "silver_scale":
                paint_silver_scales(px, u, v, pw, ph, fn, ridge=False)
            elif st == "silver_ridge":
                paint_silver_scales(px, u, v, pw, ph, fn, ridge=True)
            elif st == "dark_scale":
                paint_dark_scales(px, u, v, pw, ph, fn)
            elif st == "mouth_dk":
                for dy in range(ph):
                    for dx in range(pw):
                        px[u + dx, v + dy] = MOUTH_DK
            elif st == "sapphire":
                paint_sapphire(px, gpx, u, v, pw, ph, fn)
            elif st == "tabard":
                paint_azure_cloth(px, gpx, u, v, pw, ph, fn, emblem=False, taper=True)
            elif st == "cape":
                paint_azure_cloth(px, gpx, u, v, pw, ph, fn, emblem=True, taper=False)
            elif st == "wing_bay":
                paint_wing_bay(px, gpx, u, v, pw, ph, fn)
            elif st == "eye_r":
                paint_fierce_eye(px, gpx, u, v, pw, ph, fn, is_left_eye=False)
            elif st == "eye_l":
                paint_fierce_eye(px, gpx, u, v, pw, ph, fn, is_left_eye=True)
            elif st == "fang":
                for dy in range(ph):
                    for dx in range(pw):
                        px[u + dx, v + dy] = FANG_WH
            elif st == "blade":
                paint_sword_blade(px, gpx, u, v, pw, ph, fn)
            elif st == "tail_arrow":
                paint_tail_arrow(px, gpx, u, v, pw, ph, fn)
            elif st == "greave":
                paint_greave(px, u, v, pw, ph, fn)

        for rec in cube_records:
            it = rec["it"]
            c = {"origin": it["origin"], "size": it["size"], "uv": rec["uv_dict"]}
            if it["inflate"] != 0.0:
                c["inflate"] = it["inflate"]
            if it["pivot"] is not None:
                c["pivot"] = it["pivot"]
            if it["rotation"] is not None:
                c["rotation"] = it["rotation"]
            bones[it["bname"]]["cubes"].append(c)

    # =========================================================================
    #  MAJESTIC CELESTIAL SILVER DRAGONBORN PALADIN (v17.1)
    #  Grounded Heroic Battle Stance + Broad V-Prow Armor + Towering Wings
    # =========================================================================
    bone("root", [0, 0, 0])
    bone("body", [0, 23.0, 0], parent="root")

    # ---- Wide Grounded Heroic Armored Dragon Legs (ZERO stiff soldier legs!) ----
    for side, sgn in (("leg_right", -1), ("leg_left", 1)):
        cx = sgn * 3.05
        bone(side, [cx, 23.0, 0], parent="body", rotation=[0, sgn * -8, sgn * -5])
        cube(side, [cx - 2.15, 13.0, -2.25], [4.3, 10.2, 4.5], "dark_scale")
        cube(side, [cx - 2.40, 13.8, -2.60], [4.8, 7.8, 5.1], "silver_trim")
        cube(side, [cx - 2.30, 1.8, -2.40], [4.6, 12.0, 4.8], "greave")
        cube(side, [cx - 2.45, 12.2, -3.10], [4.9, 3.8, 0.95], "silver_trim", pivot=[cx, 13.8, -2.4], rotation=[-14, 0, 0])
        cube(side, [cx - 0.55, 13.3, -3.48], [1.1, 1.7, 0.55], "sapphire", pivot=[cx, 13.8, -2.4], rotation=[-14, 0, 0])
        # Reptilian armored 3-toed dragon foot with long fierce gold claws
        cube(side, [cx - 2.15, 0.0, -2.45], [4.3, 2.0, 4.9], "silver_scale")
        for ox, rot_y in ((-1.5, 16), (0.0, 0), (1.5, -16)):
            cube(side, [cx + ox - 0.55, 0.0, -4.4], [1.1, 1.3, 2.3], "silver_scale", pivot=[cx + ox, 0.6, -2.3], rotation=[0, rot_y, 0])
            cube(side, [cx + ox - 0.38, 0.0, -5.5], [0.76, 0.92, 1.3], "gold", pivot=[cx + ox, 0.6, -2.3], rotation=[0, rot_y, 0])
        cube(side, [cx - 0.45, 0.4, 2.25], [0.9, 1.0, 1.6], "gold")

    # ---- Broad V-Tapered Male Paladin Torso + Angular V-Prow Breastplate ----
    bone("torso", [0, 23.0, 0], parent="body")
    # Pelvis & Ornate Sapphire Diamond Paladin Belt
    cube("torso", [-4.6, 22.5, -2.6], [9.2, 3.4, 5.2], "silver_trim")
    cube("torso", [-1.75, 21.6, -3.20], [3.5, 4.0, 0.9], "gold", pivot=[0, 23.8, -2.6], rotation=[-10, 0, 0])
    cube("torso", [-1.15, 22.1, -3.58], [2.3, 3.0, 0.65], "sapphire", pivot=[0, 23.8, -2.6], rotation=[-10, 0, 0])
    # Athletic tapered armored abdomen (inverted triangle!)
    cube("torso", [-3.8, 25.7, -2.45], [7.6, 5.5, 4.9], "silver_trim")
    # Broad heroic upper chest (11.6u wide!) + sculpted angular V-prow pectoral plates
    cube("torso", [-5.8, 30.8, -2.95], [11.6, 7.6, 5.9], "silver_trim")
    cube("torso", [-5.6, 31.4, -3.85], [5.6, 6.0, 1.6], "silver_trim", pivot=[-2.6, 34.5, -2.9], rotation=[-14, 18, 0])
    cube("torso", [0.0, 31.4, -3.85], [5.6, 6.0, 1.6], "silver_trim", pivot=[2.6, 34.5, -2.9], rotation=[-14, -18, 0])
    # Central 3D Glowing Royal Sapphire Chest Diamond + Sunburst Gold Setting
    cube("torso", [-1.65, 32.3, -4.30], [3.3, 4.5, 0.90], "gold", pivot=[0, 34.5, -3.2], rotation=[-12, 0, 0])
    cube("torso", [-1.10, 32.85, -4.62], [2.2, 3.4, 0.65], "sapphire", pivot=[0, 34.5, -3.2], rotation=[-12, 0, 0])
    # High Regal Gilded Collar Gorget framing the silver dragon neck!
    cube("torso", [-4.0, 37.5, -3.0], [8.0, 1.7, 6.0], "gold")
    cube("torso", [-3.0, 37.1, -3.45], [1.1, 1.1, 0.55], "sapphire")
    cube("torso", [1.9, 37.1, -3.45], [1.1, 1.1, 0.55], "sapphire")

    # Flared Multi-Layered Paladin Hip Faulds / Tassets
    for y0, w_off, rz, h_p, d_p in [
        (18.5, 4.9, 15, 4.7, 5.5),
        (14.7, 5.6, 22, 4.6, 5.1),
        (11.0, 6.3, 28, 4.3, 4.6),
    ]:
        cube("torso", [-w_off - 1.15, y0, -d_p / 2.0], [1.15, h_p, d_p], "silver_trim", pivot=[-4.6, y0 + h_p, 0], rotation=[0, 0, rz])
        cube("torso", [w_off, y0, -d_p / 2.0], [1.15, h_p, d_p], "silver_trim", pivot=[4.6, y0 + h_p, 0], rotation=[0, 0, -rz])

    # Flowing Royal Azure Gold-Trimmed Center Tabard
    cube("torso", [-2.2, 8.2, -3.15], [4.4, 14.4, 0.40], "tabard", pivot=[0, 22.6, -2.6], rotation=[-8, 0, 0])

    # Sweeping Royal Azure Knight Cape
    bone("cape", [0, 37.4, 2.9], parent="torso", rotation=[15, -8, -4])
    cube("cape", [-4.5, 7.6, 2.85], [9.8, 29.8, 0.42], "cape")
    cube("cape", [3.8, 6.8, 2.65], [4.8, 28.4, 0.40], "cape", pivot=[4.8, 36.6, 2.8], rotation=[6, -22, -12])

    # =========================================================================
    #  FIERCE, REGAL MALE SILVER DRAGON HEAD (ZERO DERP — SOVEREIGN GAZE!)
    # =========================================================================
    # Proud muscular forward-arched dragon neck
    bone("neck", [0, 38.2, 0.0], parent="torso", rotation=[14, 0, 0])
    cube("neck", [-2.45, 37.8, -2.45], [4.9, 5.0, 4.9], "silver_scale")
    # Dramatic sharp swept white-silver dorsal neck mane spines
    for ny, nz, sh in ((38.8, 2.2, 1.6), (40.5, 2.0, 1.9), (42.2, 1.8, 2.1)):
        cube("neck", [-0.45, ny, nz], [0.9, sh, 2.2], "silver_ridge", pivot=[0, ny + 0.5, nz], rotation=[-30, 0, 0])

    # Head pitched slightly DOWNWARD (+6 deg sovereign gaze over his snout!)
    bone("head", [0, 42.2, -0.5], parent="neck", rotation=[4, 0, 0])
    # Angular sculpted cranium (slightly wider at temples, sleeker top)
    cube("head", [-3.15, 41.8, -3.5], [6.3, 4.9, 6.4], "silver_scale")
    # 3-Stage Sleek Predatory Tapered Dragon Snout (long, sharp, noble — ZERO blunt horse nose!)
    cube("head", [-2.25, 42.45, -7.2], [4.5, 2.95, 4.1], "silver_ridge")
    cube("head", [-1.70, 42.50, -9.8], [3.4, 2.30, 2.9], "silver_ridge")
    cube("head", [-1.20, 42.60, -11.3], [2.4, 1.75, 1.8], "silver_ridge")
    # Arched predatory nasal bridge crest sloping sharply down to nostril tip!
    cube("head", [-0.85, 44.75, -9.8], [1.7, 0.95, 5.4], "silver_ridge", pivot=[0, 45.2, -4.5], rotation=[9, 0, 0])
    # Sculpted flaring nostril ridges
    cube("head", [-1.45, 44.0, -10.7], [0.65, 0.65, 1.4], "silver_scale")
    cube("head", [0.80, 44.0, -10.7], [0.65, 0.65, 1.4], "silver_scale")
    # Deep dark inner mouth cavity so razor-white fangs pop dramatically!
    cube("head", [-1.65, 41.7, -9.6], [3.3, 1.1, 6.2], "mouth_dk")
    # Sharp gleaming white upper dragon fangs (prominent front canines + side fangs!)
    for fx, fz, fh in (
        (-1.15, -10.6, 0.95), (0.78, -10.6, 0.95),
        (-1.55, -8.8, 0.80), (1.18, -8.8, 0.80),
        (-1.85, -7.0, 0.72), (1.48, -7.0, 0.72),
    ):
        cube("head", [fx, 41.80, fz], [0.38, fh, 0.42], "fang")

    # FIERCE HEAVY SCOWLING BROW RIDGES + NARROW RAZOR-SHARP GLOWING EYES (THE KEY TO MAJESTY!)
    # Right eye (-X) — recessed narrow 0.85u fierce slit beneath heavy forward-downward brow!
    cube("head", [-3.08, 43.45, -5.6], [0.50, 0.95, 2.15], "eye_r", uv_res={"west": (18, 8), "north": (8, 8)})
    cube("head", [-3.55, 44.45, -6.2], [1.80, 1.15, 4.8], "silver_ridge", pivot=[-2.6, 45.0, -3.5], rotation=[16, -12, -16])
    # Lower armored cheekbone rim framing the eye cleanly from below
    cube("head", [-3.35, 42.65, -5.8], [1.10, 0.85, 3.8], "silver_scale", pivot=[-2.8, 43.0, -4.0], rotation=[-6, -10, 8])

    # Left eye (+X) — mirror
    cube("head", [2.58, 43.45, -5.6], [0.50, 0.95, 2.15], "eye_l", uv_res={"east": (18, 8), "north": (8, 8)})
    cube("head", [1.75, 44.45, -6.2], [1.80, 1.15, 4.8], "silver_ridge", pivot=[2.6, 45.0, -3.5], rotation=[16, 12, 16])
    cube("head", [2.25, 42.65, -5.8], [1.10, 0.85, 3.8], "silver_scale", pivot=[2.8, 43.0, -4.0], rotation=[-6, 10, -8])

    # Dramatic Swept Royal Dragon Cheekbone Scale Frills / Spikes (4 layered razor blades per cheek!)
    for sy, sz, sl, ry, rz, st in (
        (44.4, -0.6, 4.4, 26, -14, "gold"),
        (43.3, -1.2, 4.8, 30, -2, "silver_ridge"),
        (42.2, -1.6, 4.4, 28, 10, "silver_ridge"),
        (41.2, -1.8, 3.4, 22, 20, "silver_scale"),
    ):
        cube("head", [-3.75, sy, sz], [0.85, 0.85, sl], st, pivot=[-3.1, sy + 0.4, sz], rotation=[14, -ry, rz])
        cube("head", [2.90, sy, sz], [0.85, 0.85, sl], st, pivot=[3.1, sy + 0.4, sz], rotation=[14, ry, -rz])

    # Sharp Silver-White Crown Crest Spines along skull midline
    for cy, cz, ch in ((46.3, -3.5, 1.4), (46.5, -1.4, 2.0), (46.4, 0.8, 2.2)):
        cube("head", [-0.40, cy, cz], [0.80, ch, 1.6], "silver_ridge", pivot=[0, cy, cz], rotation=[-38, 0, 0])

    # Articulated Sharp Lower Jaw (`jaw`, poised with regal snarl)
    bone("jaw", [0, 42.1, -2.8], parent="head", rotation=[7, 0, 0])
    cube("jaw", [-1.90, 40.75, -8.4], [3.8, 1.40, 6.0], "silver_scale")
    cube("jaw", [-1.30, 40.85, -10.5], [2.6, 1.20, 2.4], "silver_scale")
    # Sharp spiked dragon chin beard-fin!
    cube("jaw", [-0.55, 40.15, -9.6], [1.1, 0.85, 2.8], "silver_ridge", pivot=[0, 40.8, -8.8], rotation=[-18, 0, 0])
    for fx, fz in ((-0.95, -9.9), (0.62, -9.9), (-1.40, -8.0), (1.06, -8.0)):
        cube("jaw", [fx, 42.05, fz], [0.34, 0.62, 0.36], "fang")

    # LONG, SWEEPING BACKWARD-ARCHING ROYAL GOLDEN DRAGON HORNS (NOT straight goat ears!)
    # Sweep dramatically BACK (-52 deg X) and OUT (±28 deg Z), then curve proudly UP at the sharp tips!
    bone("horn_r1", [-2.1, 46.0, -1.2], parent="head", rotation=[-54, -18, -28])
    cube("horn_r1", [-2.90, 45.6, -2.00], [1.6, 3.8, 1.6], "gold")
    bone("horn_r2", [-2.1, 49.0, -1.2], parent="horn_r1", rotation=[-8, 0, 6])
    cube("horn_r2", [-2.75, 48.7, -1.85], [1.3, 3.8, 1.3], "gold")
    bone("horn_r3", [-2.1, 52.2, -1.2], parent="horn_r2", rotation=[18, 0, 10])
    cube("horn_r3", [-2.58, 51.9, -1.68], [0.96, 3.6, 0.96], "gold")
    bone("horn_r4", [-2.1, 55.2, -1.2], parent="horn_r3", rotation=[20, 0, 8])
    cube("horn_r4", [-2.40, 55.0, -1.50], [0.62, 3.2, 0.62], "gold")

    bone("horn_l1", [2.1, 46.0, -1.2], parent="head", rotation=[-54, 18, 28])
    cube("horn_l1", [1.30, 45.6, -2.00], [1.6, 3.8, 1.6], "gold")
    bone("horn_l2", [2.1, 49.0, -1.2], parent="horn_l1", rotation=[-8, 0, -6])
    cube("horn_l2", [1.45, 48.7, -1.85], [1.3, 3.8, 1.3], "gold")
    bone("horn_l3", [2.1, 52.2, -1.2], parent="horn_l2", rotation=[18, 0, -10])
    cube("horn_l3", [1.62, 51.9, -1.68], [0.96, 3.6, 0.96], "gold")
    bone("horn_l4", [2.1, 55.2, -1.2], parent="horn_l3", rotation=[20, 0, -8])
    cube("horn_l4", [1.78, 55.0, -1.50], [0.62, 3.2, 0.62], "gold")

    # Secondary swept golden lower-crown horns (exact Concept B twin-horn crest!)
    cube("head", [-3.3, 45.2, -0.4], [0.95, 0.95, 5.2], "gold", pivot=[-2.8, 45.6, -0.8], rotation=[22, -26, -12])
    cube("head", [2.35, 45.2, -0.4], [0.95, 0.95, 5.2], "gold", pivot=[2.8, 45.6, -0.8], rotation=[22, 26, 12])

    # =========================================================================
    #  TOWERING CLEAN SKY-AZURE & SILVER DRAGON WINGS (ZERO OVERLAP ARTIFACTS!)
    # =========================================================================
    for side, sgn in (("wing_right", -1), ("wing_left", 1)):
        bone(side, [sgn * 3.6, 36.8, 2.9], parent="torso", rotation=[-4, sgn * -24, sgn * 6])
        # Muscular silver-scaled upper wing arm rising HIGH above shoulder to towering wrist (wy=46.5!)
        x_arm0 = (3.4 if sgn == 1 else -15.4)
        cube(side, [x_arm0, 36.2, 2.1], [12.0, 2.2, 1.9], "silver_scale", pivot=[sgn * 3.6, 37.0, 3.0], rotation=[0, 0, -sgn * 44])
        # Sharp curved golden wing thumb-claw atop towering wing wrist!
        wx, wy = sgn * 12.2, 45.4
        cube(side, [wx - 0.6, wy - 0.2, 2.1], [1.2, 3.4, 1.2], "gold", pivot=[wx, wy, 2.7], rotation=[-12, 0, sgn * 16])
        # Outer sweeping silver leading spar extending wide & majestic to wingtip (~30u span per wing!)
        x_lead = (12.0 if sgn == 1 else -30.5)
        cube(side, [x_lead, 44.6, 2.25], [18.5, 1.55, 1.35], "silver_scale", pivot=[wx, wy, 2.9], rotation=[0, 0, sgn * 10])
        # 3 radiating golden finger spars fanning cleanly DOWNWARD across the azure sails!
        for flen, rz_deg in ((19.5, 28), (18.2, 52), (15.8, 76)):
            fx0 = (12.0 if sgn == 1 else 12.0 * sgn - flen)
            cube(side, [fx0, 44.8, 2.55], [flen, 0.90, 0.90], "gold", pivot=[wx, wy, 2.85], rotation=[0, 0, sgn * rz_deg])
        # TWO clean, disjoint sky-azure wing sails (ZERO overlapping dark bottom scallops!)
        # 1) Inner sail (cleanly tucked under diagonal silver wing arm: shoulder -> wrist!)
        x_in = (3.6 if sgn == 1 else -12.6)
        cube(side, [x_in, 24.0, 2.88], [9.0, 17.8, 0.36], "wing_bay", pivot=[sgn * 3.6, 37.0, 3.0], rotation=[0, 0, -sgn * 32])
        # 2) Broad outer sail (wrist -> wingtip, framed smoothly by leading spar & 3 golden finger spars!)
        x_out = (12.0 if sgn == 1 else -30.0)
        cube(side, [x_out, 24.4, 2.98], [18.0, 20.6, 0.36], "wing_bay", pivot=[wx, wy, 3.0], rotation=[0, 0, sgn * 10])

    # =========================================================================
    #  THICK SPINED SNOW-WHITE DRAGON TAIL + SOLID 3D SAPPHIRE TRIANGULAR TIP
    # =========================================================================
    bone("tail_1", [0, 23.0, 2.6], parent="torso", rotation=[-24, 0, 0])
    cube("tail_1", [-2.05, 21.1, 2.4], [4.1, 3.8, 8.8], "silver_scale")
    for tz in (3.8, 6.3, 8.8):
        cube("tail_1", [-0.42, 24.6, tz], [0.84, 1.6, 1.35], "silver_ridge", pivot=[0, 24.7, tz], rotation=[-24, 0, 0])

    bone("tail_2", [0, 22.7, 10.8], parent="tail_1", rotation=[18, 0, 0])
    cube("tail_2", [-1.55, 21.3, 10.4], [3.1, 2.9, 8.6], "silver_scale")
    for tz in (12.0, 14.5, 17.0):
        cube("tail_2", [-0.36, 24.0, tz], [0.72, 1.4, 1.25], "silver_ridge", pivot=[0, 24.1, tz], rotation=[-24, 0, 0])

    bone("tail_3", [0, 22.5, 18.5], parent="tail_2", rotation=[20, 0, 0])
    cube("tail_3", [-1.10, 21.5, 18.1], [2.2, 2.05, 7.4], "silver_scale")
    for tz in (19.9, 22.5):
        cube("tail_3", [-0.30, 23.4, tz], [0.60, 1.2, 1.15], "silver_ridge", pivot=[0, 23.5, tz], rotation=[-24, 0, 0])

    # Solid 3D Sapphire-Gold Triangular Spade Tail Tip
    cube("tail_3", [-1.15, 21.4, 24.8], [2.3, 2.2, 1.0], "gold")
    tyc = 22.5
    for tz0, tdz, tw, th, st in [
        (25.6, 1.05, 6.00, 2.35, "tail_arrow"),
        (26.5, 1.05, 5.15, 2.05, "tail_arrow"),
        (27.4, 1.05, 4.30, 1.76, "tail_arrow"),
        (28.3, 1.05, 3.45, 1.48, "tail_arrow"),
        (29.2, 1.05, 2.60, 1.20, "tail_arrow"),
        (30.1, 1.05, 1.70, 0.92, "tail_arrow"),
        (31.0, 0.95, 0.90, 0.64, "gold"),
        (31.8, 1.05, 0.44, 0.40, "gold"),
    ]:
        cube("tail_3", [-tw / 2.0, tyc - th / 2.0, tz0], [tw, th, tdz], st)
    cube("tail_3", [-0.40, tyc - 1.08, 25.7], [0.80, 2.16, 5.4], "silver_trim")
    cube("tail_3", [-0.62, tyc - 1.25, 26.4], [1.24, 2.50, 2.0], "sapphire")

    # =========================================================================
    #  BROAD HEROIC ARMS + WINGED LAMELLAR PAULDRONS + CELESTIAL GREATSWORD
    # =========================================================================
    for side, sgn, arm_rot in (("arm_right", -1, [-12, 0, 16]), ("arm_left", 1, [-16, 0, -18])):
        ax = sgn * 7.2
        bone(side, [ax, 36.4, 0], parent="torso", rotation=arm_rot)
        # Dramatic Broad Flared Winged Paladin Pauldrons (huge authoritative shoulder silhouette!)
        px0 = (5.2 if sgn == 1 else -11.0)
        cube(side, [px0, 34.4, -2.9], [5.8, 3.8, 5.8], "silver_trim", pivot=[sgn * 6.4, 36.8, 0], rotation=[0, 0, sgn * 18])
        px1 = (6.6 if sgn == 1 else -12.0)
        cube(side, [px1, 31.8, -2.6], [5.4, 3.2, 5.2], "silver_trim", pivot=[sgn * 7.0, 34.6, 0], rotation=[0, 0, sgn * 26])
        # Flared golden-silver upper pauldron wing-crest + sapphire dome stud!
        pxc = (5.6 if sgn == 1 else -10.2)
        cube(side, [pxc, 37.6, -1.7], [4.6, 2.1, 3.4], "gold", pivot=[sgn * 6.6, 37.6, 0], rotation=[0, 0, -sgn * 28])
        cube(side, [sgn * 8.6 - 0.55, 35.8, -3.15], [1.15, 1.15, 0.55], "sapphire", pivot=[sgn * 6.4, 36.8, 0], rotation=[0, 0, sgn * 18])

        # Dark scaly dragon upper arm + spiked silver paladin vambrace gauntlet
        cube(side, [ax - 1.6, 27.6, -1.6], [3.2, 7.6, 3.2], "dark_scale")
        cube(side, [ax - 2.0, 19.8, -2.0], [4.0, 8.4, 4.0], "silver_trim")
        # Bold razor-spiked silver elbow blade-fin!
        ex0 = (ax + 1.7 if sgn == 1 else ax - 3.2)
        cube(side, [ex0, 25.2, -0.75], [1.5, 4.0, 1.5], "silver_trim", pivot=[ax + sgn * 1.9, 26.8, 0], rotation=[0, 0, -sgn * 30])
        # Dark clawed dragon hand + sharp gold talons
        cube(side, [ax - 1.5, 17.2, -1.5], [3.0, 2.8, 3.0], "dark_scale")
        for fz in (-0.95, 0.0, 0.95):
            cube(side, [ax - 0.38, 15.6, fz - 0.35], [0.76, 1.7, 0.70], "gold")

    # ---- Right Hand: RADIANT CELESTIAL SAPPHIRE GREATSWORD ----
    bone("sword", [-7.2, 18.4, -0.4], parent="arm_right", rotation=[134, 0, 12])
    cube("sword", [-7.95, 11.0, -1.15], [1.5, 1.5, 1.5], "gold")
    cube("sword", [-7.65, 11.2, -1.35], [0.9, 0.9, 1.9], "sapphire")
    cube("sword", [-7.75, 12.4, -0.95], [1.1, 6.4, 1.1], "dark_scale")
    cube("sword", [-10.6, 18.6, -1.15], [6.8, 1.35, 1.55], "gold")
    cube("sword", [-11.4, 19.2, -0.95], [1.5, 1.8, 1.1], "gold", pivot=[-10.4, 19.4, -0.4], rotation=[0, 0, -28])
    cube("sword", [-4.5, 19.2, -0.95], [1.5, 1.8, 1.1], "gold", pivot=[-4.0, 19.4, -0.4], rotation=[0, 0, 28])
    cube("sword", [-8.05, 18.4, -1.45], [1.7, 1.7, 2.1], "sapphire")
    cube("sword", [-9.15, 19.8, -0.84], [3.9, 16.5, 0.88], "blade")
    cube("sword", [-8.80, 36.1, -0.80], [3.2, 4.4, 0.78], "blade")
    cube("sword", [-8.42, 40.3, -0.76], [2.45, 3.4, 0.70], "blade")
    cube("sword", [-8.00, 43.5, -0.72], [1.60, 2.7, 0.60], "blade")
    cube("sword", [-7.62, 46.0, -0.66], [0.84, 2.8, 0.48], "blade")
    cube("sword", [-7.60, 20.0, -1.00], [0.80, 24.2, 1.20], "silver")

    flush()

    geo = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.trial_sentinel",
                "texture_width": TEX_W,
                "texture_height": TEX_H,
                "visible_bounds_width": 7.0,
                "visible_bounds_height": 6.5,
                "visible_bounds_offset": [0, 2.8, 0],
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
                "animation_length": 3.6,
                "bones": {
                    "body": {"position": {"0.0": kf([0, 0, 0]), "1.8": kf([0, 0.45, 0]), "3.6": kf([0, 0, 0])}},
                    "neck": {"rotation": {"0.0": kf([0, -2, 0]), "1.8": kf([2, 2, 0]), "3.6": kf([0, -2, 0])}},
                    "head": {"rotation": {"0.0": kf([0, -3, 0]), "1.8": kf([-2, 3, 0]), "3.6": kf([0, -3, 0])}},
                    "jaw": {"rotation": {"0.0": kf([0, 0, 0]), "1.8": kf([5, 0, 0]), "3.6": kf([0, 0, 0])}},
                    "cape": {"rotation": {"0.0": kf([0, 0, 0]), "1.8": kf([5, -2, -2]), "3.6": kf([0, 0, 0])}},
                    "wing_right": {"rotation": {"0.0": kf([0, 0, 0]), "1.8": kf([2, 6, 4]), "3.6": kf([0, 0, 0])}},
                    "wing_left": {"rotation": {"0.0": kf([0, 0, 0]), "1.8": kf([2, -6, -4]), "3.6": kf([0, 0, 0])}},
                    "tail_1": {"rotation": {"0.0": kf([0, -7, 0]), "1.8": kf([2, 7, 0]), "3.6": kf([0, -7, 0])}},
                    "tail_2": {"rotation": {"0.0": kf([0, -9, 0]), "1.8": kf([2, 9, 0]), "3.6": kf([0, -9, 0])}},
                    "tail_3": {"rotation": {"0.0": kf([0, -11, 0]), "1.8": kf([2, 11, 0]), "3.6": kf([0, -11, 0])}},
                },
            },
            "animation.trial_sentinel.walk": {
                "loop": True,
                "animation_length": 0.96,
                "bones": {
                    "leg_right": {"rotation": {"0.0": kf([-20, 0, 0]), "0.48": kf([20, 0, 0]), "0.96": kf([-20, 0, 0])}},
                    "leg_left": {"rotation": {"0.0": kf([20, 0, 0]), "0.48": kf([-20, 0, 0]), "0.96": kf([20, 0, 0])}},
                    "arm_right": {"rotation": {"0.0": kf([10, 0, 0]), "0.48": kf([-10, 0, 0]), "0.96": kf([10, 0, 0])}},
                    "arm_left": {"rotation": {"0.0": kf([-12, 0, 0]), "0.48": kf([12, 0, 0]), "0.96": kf([-12, 0, 0])}},
                    "cape": {"rotation": {"0.0": kf([6, 0, 0]), "0.48": kf([13, -3, -2]), "0.96": kf([6, 0, 0])}},
                    "wing_right": {"rotation": {"0.0": kf([-2, 5, 4]), "0.48": kf([2, -4, -3]), "0.96": kf([-2, 5, 4])}},
                    "wing_left": {"rotation": {"0.0": kf([-2, -5, -4]), "0.48": kf([2, 4, 3]), "0.96": kf([-2, -5, -4])}},
                    "tail_1": {"rotation": {"0.0": kf([0, -10, 0]), "0.48": kf([2, 10, 0]), "0.96": kf([0, -10, 0])}},
                    "tail_2": {"rotation": {"0.0": kf([0, -12, 0]), "0.48": kf([0, 12, 0]), "0.96": kf([0, -12, 0])}},
                },
            },
            "animation.trial_sentinel.attack": {
                "loop": False,
                "animation_length": 0.70,
                "bones": {
                    "torso": {"rotation": {"0.0": kf([0, 0, 0]), "0.20": kf([0, -18, 0]), "0.38": kf([6, 22, 0]), "0.70": kf([0, 0, 0])}},
                    "jaw": {"rotation": {"0.0": kf([0, 0, 0]), "0.20": kf([28, 0, 0]), "0.45": kf([20, 0, 0]), "0.70": kf([0, 0, 0])}},
                    "arm_right": {"rotation": {"0.0": kf([0, 0, 0]), "0.20": kf([-115, 0, 18]), "0.38": kf([36, -18, -12]), "0.70": kf([0, 0, 0])}},
                    "sword": {"rotation": {"0.0": kf([0, 0, 0]), "0.20": kf([-18, 0, 0]), "0.38": kf([26, 0, 0]), "0.70": kf([0, 0, 0])}},
                    "arm_left": {"rotation": {"0.0": kf([0, 0, 0]), "0.24": kf([-24, -14, -8]), "0.70": kf([0, 0, 0])}},
                    "wing_right": {"rotation": {"0.0": kf([0, 0, 0]), "0.22": kf([-6, -14, 14]), "0.44": kf([4, 16, -6]), "0.70": kf([0, 0, 0])}},
                    "wing_left": {"rotation": {"0.0": kf([0, 0, 0]), "0.22": kf([-6, 14, -14]), "0.44": kf([4, -16, 6]), "0.70": kf([0, 0, 0])}},
                    "tail_1": {"rotation": {"0.0": kf([0, 0, 0]), "0.24": kf([8, 18, 0]), "0.48": kf([-4, -14, 0]), "0.70": kf([0, 0, 0])}},
                },
            },
        },
    }

    (RES / "geo" / "trial_sentinel.geo.json").write_text(json.dumps(geo, indent=2), encoding="utf-8")
    (RES / "animations" / "trial_sentinel.animation.json").write_text(json.dumps(anims, indent=2), encoding="utf-8")
    img.save(RES / "textures" / "entity" / "trial_sentinel.png")
    glow.save(RES / "textures" / "entity" / "trial_sentinel_glowmask.png")
    total_cubes = sum(len(b.get("cubes", [])) for b in bones.values())
    print(f"[EXPORTED] trial_sentinel v17.1 (Majestic Silver Dragonborn Paladin) "
          f"bones={len(bones)} cubes={total_cubes} atlas_rows={packer.y + packer.row_h}/{TEX_H} png={TEX_W}x{TEX_H}")

    render_previews(geo, img, glow)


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


def build_quads(geo, tex_img: Image.Image, glow_img: Image.Image):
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
            inf = c.get("inflate", 0.0)
            x0 -= inf; y0 -= inf; z0 -= inf
            x1, y1, z1 = x0 + w + 2 * inf, y0 + h + 2 * inf, z0 + d + 2 * inf
            corners = {
                "north": [(x0, y1, z0), (x1, y1, z0), (x1, y0, z0), (x0, y0, z0)],
                "south": [(x1, y1, z1), (x0, y1, z1), (x0, y0, z1), (x1, y0, z1)],
                "east": [(x1, y1, z1), (x1, y1, z0), (x1, y0, z0), (x1, y0, z1)],
                "west": [(x0, y1, z0), (x0, y1, z1), (x0, y0, z1), (x0, y0, z0)],
                "up": [(x0, y1, z1), (x1, y1, z1), (x1, y1, z0), (x0, y1, z0)],
                "down": [(x0, y0, z0), (x1, y0, z0), (x1, y0, z1), (x0, y0, z1)],
            }
            uv_map = c["uv"]
            for fn, pts in corners.items():
                if fn not in uv_map:
                    continue
                u0, v0 = uv_map[fn]["uv"]
                uw, vh = uv_map[fn]["uv_size"]
                if uw == 0 or vh == 0:
                    continue
                xa, xb = (u0, u0 + uw) if uw > 0 else (u0 + uw, u0)
                ya, yb = (v0, v0 + vh) if vh > 0 else (v0 + vh, v0)
                ix0, iy0 = int(round(xa)), int(round(ya))
                ix1 = max(ix0 + 1, int(round(xb)))
                iy1 = max(iy0 + 1, int(round(yb)))
                crop = tex_img.crop((ix0, iy0, ix1, iy1))
                gcrop = glow_img.crop((ix0, iy0, ix1, iy1))
                if uw < 0:
                    crop = crop.transpose(Image.FLIP_LEFT_RIGHT)
                    gcrop = gcrop.transpose(Image.FLIP_LEFT_RIGHT)
                if vh < 0:
                    crop = crop.transpose(Image.FLIP_TOP_BOTTOM)
                    gcrop = gcrop.transpose(Image.FLIP_TOP_BOTTOM)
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
    return quads


def render_sheet(quads, views, cw, ch, cy_center, scale, out_path: Path):
    out_path.parent.mkdir(parents=True, exist_ok=True)
    sheet = Image.new("RGBA", (cw * len(views), ch), (28, 34, 46, 255))
    glow_layer = Image.new("RGBA", (cw * len(views), ch), (0, 0, 0, 0))
    gpix_all = glow_layer.load()
    spix = sheet.load()
    sdraw = ImageDraw.Draw(sheet)

    for vi, (label, yaw_deg, pitch_deg) in enumerate(views):
        yaw, pitch = math.radians(yaw_deg), math.radians(pitch_deg)
        cy, sy, cp, sp = math.cos(yaw), math.sin(yaw), math.cos(pitch), math.sin(pitch)
        ox, oy = vi * cw + cw // 2, ch // 2
        pix_buf = {}
        for tpts, crop, gcrop in quads:
            def proj(p):
                x, y, z = p
                xr = x * cy - z * sy
                zr = x * sy + z * cy
                yr = (y - cy_center) * cp + zr * sp
                z2 = -(y - cy_center) * sp + zr * cp
                return (ox + xr * scale, oy - yr * scale, z2)

            p0, p1, p2, p3 = [proj(p) for p in tpts]
            ux, uy, uz = tpts[1][0] - tpts[0][0], tpts[1][1] - tpts[0][1], tpts[1][2] - tpts[0][2]
            vx, vy, vz = tpts[3][0] - tpts[0][0], tpts[3][1] - tpts[0][1], tpts[3][2] - tpts[0][2]
            nx, ny, nz = uy * vz - uz * vy, uz * vx - ux * vz, ux * vy - uy * vx
            nl = math.sqrt(nx * nx + ny * ny + nz * nz) or 1.0
            nx, ny, nz = nx / nl, ny / nl, nz / nl
            light = max(0.84, min(1.05, 0.94 + 0.11 * (ny * 0.7 - nz * 0.5 + nx * 0.2)))
            sw, sh = crop.size
            cpx = crop.load()
            gpx_c = gcrop.load()
            su = max(sw, int(math.hypot(p1[0] - p0[0], p1[1] - p0[1]) * 1.65) + 4)
            sv = max(sh, int(math.hypot(p3[0] - p0[0], p3[1] - p0[1]) * 1.65) + 4)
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
                gpix_all[ix, iy] = (gc[0], gc[1], gc[2], 165)
        sdraw.text((vi * cw + 14, 12), label, fill=(210, 236, 255, 255))

    sheet = Image.alpha_composite(sheet, glow_layer.filter(ImageFilter.GaussianBlur(radius=3)))
    sheet = Image.alpha_composite(sheet, glow_layer)
    sheet.save(out_path)
    print(f"[PREVIEW] Saved {out_path}")


def render_previews(geo, tex_img: Image.Image, glow_img: Image.Image):
    quads = build_quads(geo, tex_img, glow_img)
    render_sheet(quads, [("Front", 0, 4), ("3/4 Hero", -28, 10), ("Side", 86, 4), ("Back", 178, 5)],
                 460, 620, 29.0, 6.9, PREVIEW_FULL)
    render_sheet(quads, [("Dragon Head Front", 0, 4), ("Dragon Head 3/4", -36, 8), ("Dragon Head Side", 80, 4)],
                 440, 500, 43.0, 13.5, PREVIEW_CLOSE)


if __name__ == "__main__":
    make_model()
