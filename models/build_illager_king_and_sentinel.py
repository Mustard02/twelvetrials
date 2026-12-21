"""Generate Blockbench / GeckoLib 4 models, pixel-art textures, glowmask & animations for:
  1. 灾厄之王 (illager_king)   — towering dark-iron armored illager sovereign, emerald-gold crown,
                                 ravager pauldrons, crimson cape, shoulder war banner, emerald war-halberd
  2. 圣裔守望者 (trial_sentinel) — ivory & antique-gold guardian NPC with emerald cloak, spear & round shield
  3. 16x16 item icon for 希波吕忒的战神腰带 (war_god_belt.png)

Exports directly into d:\\antigravity\\Work\\mod_project\\src\\main\\resources\\assets\\twelvetrials\\
"""

from __future__ import annotations

import json
import math
import random
from pathlib import Path

from PIL import Image

RES = Path(r"d:\antigravity\Work\mod_project\src\main\resources\assets\twelvetrials")
TEX_W = 256
TEX_H = 256
rng = random.Random(20261230)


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


def paint_box(px, glow_px, rect, hi, mid, dark, emissive=False, tatter=False, stripe=None):
    x0, y0, rw, rh = rect
    tear = []
    if tatter:
        for dx in range(rw):
            v = abs(((dx + x0) % 5) - 2) / 2.0
            tear.append(0.78 + 0.22 * v)
    for dy in range(rh):
        t = dy / max(1, rh - 1)
        for dx in range(rw):
            if tatter and t > tear[dx]:
                px[x0 + dx, y0 + dy] = (0, 0, 0, 0)
                continue
            if dy == 0 and rh >= 2:
                c = hi
            elif dy == rh - 1 and rh >= 2:
                c = dark
            elif dx == 0 or dx == rw - 1:
                c = dark if rng.random() < 0.65 else mid
            else:
                c = mid
            if stripe and (dx == 0 or dx == rw - 1 or (rh >= 5 and dy == rh - 2)):
                c = stripe
            c = jitter(c, 5)
            px[x0 + dx, y0 + dy] = c
            if emissive:
                glow_px[x0 + dx, y0 + dy] = c


def paint_illager_face(px, glow_px, rect):
    x0, y0, rw, rh = rect
    paint_box(px, glow_px, rect, (158, 166, 166, 255), (134, 142, 144, 255), (96, 104, 108, 255))
    if rw >= 8 and rh >= 8:
        # Heavy furious dark unibrow!
        for x in range(1, rw - 1):
            px[x0 + x, y0 + 2] = (46, 38, 34, 255)
            if x in (1, 2, rw - 3, rw - 2):
                px[x0 + x, y0 + 3] = (46, 38, 34, 255)
        # Fierce glowing emerald-gold eyes!
        for ex in (x0 + 2, x0 + rw - 4):
            px[ex, y0 + 4] = (255, 255, 255, 255)
            px[ex + 1, y0 + 4] = (52, 232, 128, 255)
            glow_px[ex, y0 + 4] = (255, 240, 140, 255)
            glow_px[ex + 1, y0 + 4] = (52, 232, 128, 255)
        # Stern mouth
        for x in range(2, rw - 2):
            px[x0 + x, y0 + rh - 2] = (58, 52, 54, 255)


def paint_banner(px, glow_px, rect):
    x0, y0, rw, rh = rect
    GOLD = (224, 186, 76, 255)
    EM_HI = (74, 224, 142, 255)
    EM_MID = (32, 152, 92, 255)
    EM_DK = (20, 96, 58, 255)
    for dy in range(rh):
        t = dy / max(1, rh - 1)
        for dx in range(rw):
            if t > 0.85 and abs(dx - (rw - 1) / 2.0) < 1.5:
                px[x0 + dx, y0 + dy] = (0, 0, 0, 0)
                continue
            if dx == 0 or dx == rw - 1 or dy == 0 or dy == rh - 1:
                px[x0 + dx, y0 + dy] = GOLD
            elif rw >= 6 and rh >= 8 and abs(dx - rw // 2) + abs(dy - rh // 2) <= 2:
                px[x0 + dx, y0 + dy] = EM_HI
                glow_px[x0 + dx, y0 + dy] = EM_HI
            else:
                px[x0 + dx, y0 + dy] = EM_MID if (dx + dy) % 2 == 0 else EM_DK


def build_illager_king():
    img = Image.new("RGBA", (TEX_W, TEX_H), (0, 0, 0, 0))
    glow = Image.new("RGBA", (TEX_W, TEX_H), (0, 0, 0, 0))
    px, gpx = img.load(), glow.load()
    packer = ShelfPacker(TEX_W, TEX_H)
    bones: dict[str, dict] = {}

    IRON_HI, IRON_MID, IRON_DK = (96, 98, 108, 255), (56, 58, 66, 255), (32, 34, 40, 255)
    GOLD_HI, GOLD_MID, GOLD_DK = (248, 212, 98, 255), (212, 166, 58, 255), (138, 102, 32, 255)
    CAPE_HI, CAPE_MID, CAPE_DK = (152, 34, 42, 255), (112, 22, 30, 255), (68, 14, 20, 255)
    PURPLE = (118, 44, 134, 255)
    EM_HI, EM_MID, EM_DK = (128, 255, 184, 255), (48, 214, 122, 255), (24, 124, 72, 255)
    WOOD_HI, WOOD_MID, WOOD_DK = (118, 82, 52, 255), (84, 56, 34, 255), (54, 34, 20, 255)
    SKIN_HI, SKIN_MID, SKIN_DK = (158, 166, 166, 255), (132, 140, 142, 255), (96, 104, 108, 255)

    def bone(name, pivot, parent=None, rotation=None):
        b = {"name": name, "pivot": pivot, "cubes": []}
        if parent:
            b["parent"] = parent
        if rotation:
            b["rotation"] = rotation
        bones[name] = b

    def cube(bname, origin, size, style, pivot=None, rotation=None):
        w, h, d = [int(s) for s in size]
        u, v = packer.alloc(2 * (w + d), d + h)
        for fn, rect in box_faces(u, v, w, h, d).items():
            if style == "iron":
                paint_box(px, gpx, rect, IRON_HI, IRON_MID, IRON_DK)
            elif style == "iron_royal":
                paint_box(px, gpx, rect, IRON_HI, IRON_MID, IRON_DK, stripe=GOLD_MID if fn in ("north", "south") else None)
            elif style == "gold":
                paint_box(px, gpx, rect, GOLD_HI, GOLD_MID, GOLD_DK)
            elif style == "cape":
                paint_box(px, gpx, rect, CAPE_HI, CAPE_MID, CAPE_DK, tatter=True)
            elif style == "skirt":
                paint_box(px, gpx, rect, PURPLE, (72, 34, 82, 255), IRON_DK, stripe=GOLD_MID, tatter=True)
            elif style == "emerald":
                paint_box(px, gpx, rect, EM_HI, EM_MID, EM_DK, emissive=True)
            elif style == "wood":
                paint_box(px, gpx, rect, WOOD_HI, WOOD_MID, WOOD_DK)
            elif style == "skin":
                paint_box(px, gpx, rect, SKIN_HI, SKIN_MID, SKIN_DK)
            elif style == "head":
                if fn == "north":
                    paint_illager_face(px, gpx, rect)
                else:
                    paint_box(px, gpx, rect, SKIN_HI, SKIN_MID, SKIN_DK)
            elif style == "banner":
                if fn in ("north", "south"):
                    paint_banner(px, gpx, rect)
                else:
                    paint_box(px, gpx, rect, GOLD_HI, GOLD_MID, GOLD_DK)
        c = {"origin": origin, "size": [w, h, d], "uv": [u, v]}
        if pivot:
            c["pivot"] = pivot
        if rotation:
            c["rotation"] = rotation
        bones[bname]["cubes"].append(c)

    # ---- Towering Illager King (~52 px = 3.25 blocks tall, facing -Z) ----
    bone("root", [0, 0, 0])
    bone("body", [0, 18, 0], parent="root")

    # Armored Legs
    bone("leg_left", [-4.5, 16, 0], parent="body")
    cube("leg_left", [-7, 0, -3], [5, 16, 6], "iron_royal")
    cube("leg_left", [-7, 8, -4], [5, 4, 2], "gold")

    bone("leg_right", [4.5, 16, 0], parent="body")
    cube("leg_right", [2, 0, -3], [5, 16, 6], "iron_royal")
    cube("leg_right", [2, 8, -4], [5, 4, 2], "gold")

    # Heavy Royal Chestplate + Belt + Front Royal Tabard
    bone("torso", [0, 16, 0], parent="body")
    cube("torso", [-8, 16, -5], [16, 18, 10], "iron_royal")
    cube("torso", [-8, 16, -6], [16, 4, 2], "gold")
    cube("torso", [-2, 16, -7], [4, 4, 1], "emerald")
    cube("torso", [-4, 7, -6], [8, 10, 1], "skirt")
    cube("torso", [-7, 8, -5], [3, 9, 10], "iron_royal")
    cube("torso", [4, 8, -5], [3, 9, 10], "iron_royal")

    # Tattered Crimson Royal Cape (hangs cleanly behind)
    bone("cape", [0, 33, 5], parent="torso", rotation=[10, 0, 0])
    cube("cape", [-9, 4, 5], [18, 30, 1], "cape")

    # Towering Emerald Royal War Banner strapped behind shoulder (-rx leans top BACK +Z!)
    bone("war_banner", [6, 33, 6], parent="torso", rotation=[-8, 0, 0])
    cube("war_banner", [5, 22, 6], [2, 34, 2], "wood")
    cube("war_banner", [0, 54, 6], [12, 2, 2], "wood")
    cube("war_banner", [-1, 54, 6], [2, 2, 2], "gold")
    cube("war_banner", [11, 54, 6], [2, 2, 2], "gold")
    cube("war_banner", [1, 36, 7], [10, 18, 1], "banner")

    # Golden Ravager-motif Shoulder Pauldrons
    bone("pauldron_left", [-10, 32, 0], parent="torso")
    cube("pauldron_left", [-15, 28, -5], [8, 8, 10], "gold")
    cube("pauldron_left", [-16, 33, -2], [3, 4, 4], "emerald")

    bone("pauldron_right", [10, 32, 0], parent="torso")
    cube("pauldron_right", [7, 28, -5], [8, 8, 10], "gold")
    cube("pauldron_right", [13, 33, -2], [3, 4, 4], "emerald")

    # Iconic Illager Head + Big Nose + Jagged Obsidian-Gold Crown + Emerald Crystal!
    bone("head", [0, 34, 0], parent="torso")
    cube("head", [-5, 34, -5], [10, 12, 10], "head")
    cube("head", [-1, 32, -7], [2, 5, 3], "skin")  # iconic big illager nose!
    # Crown
    cube("head", [-6, 44, -6], [12, 3, 12], "iron_royal")
    cube("head", [-6, 47, -6], [2, 4, 2], "gold")
    cube("head", [-1, 47, -6], [2, 6, 2], "gold")
    cube("head", [4, 47, -6], [2, 4, 2], "gold")
    cube("head", [-6, 47, 4], [2, 3, 2], "gold")
    cube("head", [4, 47, 4], [2, 3, 2], "gold")
    cube("head", [-2, 46, -7], [4, 4, 1], "emerald")  # radiant emerald gem!

    # Heavy Armored Arms (Right arm -X holds massive Emerald War-Halberd!)
    bone("arm_right", [-11, 31, 0], parent="torso", rotation=[-12, 0, 10])
    cube("arm_right", [-14, 14, -3], [6, 17, 6], "iron_royal")
    cube("arm_right", [-14, 16, -4], [6, 3, 8], "gold")

    # Giant Emerald-Gold War-Halberd (mounted at grip in right hand!)
    bone("halberd", [-11, 16, -3], parent="arm_right", rotation=[14, 0, 0])
    cube("halberd", [-12, 0, -4], [2, 44, 2], "wood")
    cube("halberd", [-13, 0, -5], [4, 3, 4], "gold")
    cube("halberd", [-13, 32, -5], [4, 4, 4], "gold")
    cube("halberd", [-14, 36, -4], [6, 4, 2], "emerald")
    cube("halberd", [-12, 40, -4], [2, 10, 2], "emerald")   # spear tip
    cube("halberd", [-21, 30, -4], [7, 11, 2], "emerald")   # huge crescent axe blade!
    cube("halberd", [-18, 28, -4], [5, 2, 2], "gold")

    bone("arm_left", [11, 31, 0], parent="torso", rotation=[-10, 0, -10])
    cube("arm_left", [8, 14, -3], [6, 17, 6], "iron_royal")
    cube("arm_left", [8, 16, -4], [6, 3, 8], "gold")

    geo = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.illager_king",
                "texture_width": TEX_W,
                "texture_height": TEX_H,
                "visible_bounds_width": 6,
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
                    "body": {"position": {"0.0": kf([0, 0, 0]), "1.5": kf([0, 0.8, 0]), "3.0": kf([0, 0, 0])}},
                    "cape": {"rotation": {"0.0": kf([10, 0, 0]), "1.5": kf([18, 0, 0]), "3.0": kf([10, 0, 0])}},
                    "war_banner": {"rotation": {"0.0": kf([-8, 0, 0]), "1.5": kf([-14, 0, -3]), "3.0": kf([-8, 0, 0])}},
                },
            },
            "animation.illager_king.walk": {
                "loop": True,
                "animation_length": 1.0,
                "bones": {
                    "leg_left": {"rotation": {"0.0": kf([26, 0, 0]), "0.5": kf([-26, 0, 0]), "1.0": kf([26, 0, 0])}},
                    "leg_right": {"rotation": {"0.0": kf([-26, 0, 0]), "0.5": kf([26, 0, 0]), "1.0": kf([-26, 0, 0])}},
                    "arm_left": {"rotation": {"0.0": kf([18, 0, -10]), "0.5": kf([-22, 0, -10]), "1.0": kf([18, 0, -10])}},
                    "cape": {"rotation": {"0.0": kf([22, 0, 0]), "0.5": kf([30, 0, 0]), "1.0": kf([22, 0, 0])}},
                },
            },
            # Overhead halberd slam (Blockbench verified: +rx tilts +Y FORWARD -Z, -rx tilts -Y FORWARD -Z!)
            "animation.illager_king.halberd_slam": {
                "loop": False,
                "animation_length": 1.3,
                "bones": {
                    "body": {"rotation": {"0.0": kf([0, 0, 0]), "0.45": kf([-12, 0, 0]), "0.65": kf([22, 0, 0]), "0.9": kf([16, 0, 0]), "1.3": kf([0, 0, 0])}},
                    "arm_right": {"rotation": {"0.0": kf([-12, 0, 10]), "0.45": kf([-150, 0, 10]), "0.65": kf([-45, 0, 4]), "0.9": kf([-42, 0, 4]), "1.3": kf([-12, 0, 10])}},
                    "halberd": {"rotation": {"0.0": kf([14, 0, 0]), "0.45": kf([95, 0, 0]), "0.65": kf([115, 0, 0]), "0.9": kf([118, 0, 0]), "1.3": kf([14, 0, 0])}},
                    "arm_left": {"rotation": {"0.0": kf([-10, 0, -10]), "0.45": kf([-65, 0, -22]), "0.65": kf([22, 0, -14]), "1.3": kf([-10, 0, -10])}},
                    "cape": {"rotation": {"0.0": kf([10, 0, 0]), "0.65": kf([36, 0, 0]), "1.3": kf([10, 0, 0])}},
                },
            },
            # 360 spinning sweep (halberd horizontal forward during spin)
            "animation.illager_king.sweep_spin": {
                "loop": False,
                "animation_length": 1.1,
                "bones": {
                    "body": {"rotation": {"0.0": [0, 0, 0], "0.25": [0, -35, 0], "0.75": [0, 360, 0], "1.1": [0, 360, 0]}},
                    "arm_right": {"rotation": {"0.0": kf([-12, 0, 10]), "0.25": kf([-65, 0, 48]), "0.75": kf([-65, 0, 56]), "1.1": kf([-12, 0, 10])}},
                    "halberd": {"rotation": {"0.0": kf([14, 0, 0]), "0.25": kf([125, 0, 0]), "0.75": kf([130, 0, 0]), "1.1": kf([14, 0, 0])}},
                },
            },
            # Royal Rally Roar (raises halberd upright to the sky, summons & buffs raid squad!)
            "animation.illager_king.rally_roar": {
                "loop": False,
                "animation_length": 1.6,
                "bones": {
                    "body": {"rotation": {"0.0": kf([0, 0, 0]), "0.4": kf([-10, 0, 0]), "1.2": kf([-8, 0, 0]), "1.6": kf([0, 0, 0])}},
                    "arm_right": {"rotation": {"0.0": kf([-12, 0, 10]), "0.4": kf([-105, 0, 14]), "1.2": kf([-105, 0, 14]), "1.6": kf([-12, 0, 10])}},
                    "halberd": {"rotation": {"0.0": kf([14, 0, 0]), "0.4": kf([105, 0, 0]), "1.2": kf([105, 0, 0]), "1.6": kf([14, 0, 0])}},
                    "arm_left": {"rotation": {"0.0": kf([-10, 0, -10]), "0.4": kf([-145, 0, -24]), "1.2": kf([-145, 0, -24]), "1.6": kf([-10, 0, -10])}},
                },
            },
        },
    }

    (RES / "geo" / "illager_king.geo.json").write_text(json.dumps(geo, indent=2), encoding="utf-8")
    (RES / "animations" / "illager_king.animation.json").write_text(json.dumps(anims, indent=2), encoding="utf-8")
    img.save(RES / "textures" / "entity" / "illager_king.png")
    glow.save(RES / "textures" / "entity" / "illager_king_glowmask.png")
    print(f"[EXPORTED] illager_king atlas={packer.y + packer.row_h}/{TEX_H}")


def build_trial_sentinel():
    W, H = 128, 128
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    glow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    px, gpx = img.load(), glow.load()
    packer = ShelfPacker(W, H)
    bones: dict[str, dict] = {}

    IVORY_HI, IVORY_MID, IVORY_DK = (238, 232, 214, 255), (206, 198, 174, 255), (154, 144, 118, 255)
    GOLD_HI, GOLD_MID, GOLD_DK = (248, 214, 108, 255), (212, 168, 62, 255), (138, 104, 34, 255)
    TEAL_HI, TEAL_MID, TEAL_DK = (62, 176, 134, 255), (34, 124, 92, 255), (20, 78, 56, 255)
    SKIN_HI, SKIN_MID, SKIN_DK = (242, 206, 174, 255), (222, 178, 144, 255), (176, 132, 102, 255)
    HAIR_HI, HAIR_MID, HAIR_DK = (236, 198, 112, 255), (198, 156, 72, 255), (134, 102, 42, 255)

    def bone(name, pivot, parent=None, rotation=None):
        b = {"name": name, "pivot": pivot, "cubes": []}
        if parent: b["parent"] = parent
        if rotation: b["rotation"] = rotation
        bones[name] = b

    def cube(bname, origin, size, style, pivot=None, rotation=None):
        w, h, d = [int(s) for s in size]
        u, v = packer.alloc(2 * (w + d), d + h)
        for fn, rect in box_faces(u, v, w, h, d).items():
            if style == "ivory":
                paint_box(px, gpx, rect, IVORY_HI, IVORY_MID, IVORY_DK, stripe=GOLD_MID)
            elif style == "gold":
                paint_box(px, gpx, rect, GOLD_HI, GOLD_MID, GOLD_DK)
            elif style == "cloak":
                paint_box(px, gpx, rect, TEAL_HI, TEAL_MID, TEAL_DK, tatter=True, stripe=GOLD_MID)
            elif style == "hair":
                paint_box(px, gpx, rect, HAIR_HI, HAIR_MID, HAIR_DK)
            elif style == "head":
                paint_box(px, gpx, rect, SKIN_HI, SKIN_MID, SKIN_DK)
                if fn == "north":
                    x0, y0, rw, rh = rect
                    # Clearer 1x2 teal eyes + tiny warm cheek highlights
                    px[x0 + 2, y0 + 4] = (34, 152, 118, 255)
                    px[x0 + 2, y0 + 5] = (24, 108, 86, 255)
                    px[x0 + 5, y0 + 4] = (34, 152, 118, 255)
                    px[x0 + 5, y0 + 5] = (24, 108, 86, 255)
                    px[x0 + 1, y0 + 4] = (248, 246, 242, 255)
                    px[x0 + 6, y0 + 4] = (248, 246, 242, 255)
            elif style == "shield":
                paint_box(px, gpx, rect, GOLD_HI, TEAL_MID, GOLD_DK, stripe=GOLD_HI)
        c = {"origin": origin, "size": [w, h, d], "uv": [u, v]}
        if pivot: c["pivot"] = pivot
        if rotation: c["rotation"] = rotation
        bones[bname]["cubes"].append(c)

    bone("root", [0, 0, 0])
    bone("body", [0, 12, 0], parent="root")
    bone("leg_left", [-2, 12, 0], parent="body")
    cube("leg_left", [-4, 0, -2], [4, 12, 4], "ivory")
    bone("leg_right", [2, 12, 0], parent="body")
    cube("leg_right", [0, 0, -2], [4, 12, 4], "ivory")
    bone("torso", [0, 12, 0], parent="body")
    cube("torso", [-4, 12, -2], [8, 12, 4], "ivory")
    cube("torso", [-4, 12, -3], [8, 3, 6], "gold")  # iconic golden belt!
    bone("cape", [0, 23, 2], parent="torso", rotation=[10, 0, 0])
    cube("cape", [-5, 4, 2], [10, 19, 1], "cloak")
    bone("head", [0, 24, 0], parent="torso")
    cube("head", [-4, 24, -4], [8, 8, 8], "head")
    cube("head", [-4, 30, -4], [8, 3, 9], "hair")
    cube("head", [-4, 22, 3], [8, 9, 2], "hair")
    cube("head", [-5, 31, -5], [10, 2, 10], "gold")  # golden circlet
    bone("arm_right", [-5, 22, 0], parent="torso", rotation=[-12, 0, 8])
    cube("arm_right", [-8, 12, -2], [4, 12, 4], "ivory")
    # Golden spear
    cube("arm_right", [-7, 2, -3], [2, 32, 2], "gold")
    cube("arm_right", [-8, 34, -3], [4, 5, 2], "gold")
    bone("arm_left", [5, 22, 0], parent="torso", rotation=[-18, 0, -10])
    cube("arm_left", [4, 12, -2], [4, 12, 4], "ivory")
    # Round gilded guardian shield
    cube("arm_left", [5, 11, -5], [7, 10, 2], "shield")

    geo = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.trial_sentinel",
                "texture_width": W,
                "texture_height": H,
                "visible_bounds_width": 3,
                "visible_bounds_height": 3.5,
                "visible_bounds_offset": [0, 1.5, 0],
            },
            "bones": list(bones.values()),
        }],
    }
    anims = {
        "format_version": "1.8.0",
        "animations": {
            "animation.trial_sentinel.idle": {
                "loop": True,
                "animation_length": 3.0,
                "bones": {
                    "cape": {"rotation": {"0.0": [10, 0, 0], "1.5": [16, 0, 0], "3.0": [10, 0, 0]}},
                },
            },
            "animation.trial_sentinel.walk": {
                "loop": True,
                "animation_length": 0.9,
                "bones": {
                    "leg_left": {"rotation": {"0.0": [22, 0, 0], "0.45": [-22, 0, 0], "0.9": [22, 0, 0]}},
                    "leg_right": {"rotation": {"0.0": [-22, 0, 0], "0.45": [22, 0, 0], "0.9": [-22, 0, 0]}},
                    "cape": {"rotation": {"0.0": [18, 0, 0], "0.45": [24, 0, 0], "0.9": [18, 0, 0]}},
                },
            },
            "animation.trial_sentinel.attack": {
                "loop": False,
                "animation_length": 0.65,
                "bones": {
                    "arm_right": {"rotation": {"0.0": [-12, 0, 8], "0.2": [-85, 0, 8], "0.35": [-35, 0, 4], "0.65": [-12, 0, 8]}},
                    "arm_left": {"rotation": {"0.0": [-18, 0, -10], "0.2": [-48, 0, -16], "0.65": [-18, 0, -10]}},
                },
            },
        },
    }
    (RES / "geo" / "trial_sentinel.geo.json").write_text(json.dumps(geo, indent=2), encoding="utf-8")
    (RES / "animations" / "trial_sentinel.animation.json").write_text(json.dumps(anims, indent=2), encoding="utf-8")
    img.save(RES / "textures" / "entity" / "trial_sentinel.png")
    print(f"[EXPORTED] trial_sentinel atlas={packer.y + packer.row_h}/{H}")


def build_war_god_belt_icon():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    grid = [
        "................",
        "................",
        "................",
        "....gggggggg....",
        "..ggGYYYYYYGgg..",
        ".gGLLYYYYYYLLGg.",
        ".gGLgEEYYEEgLGg.",
        ".gGLgEEWWEEgLGg.",
        ".gGLgEEYYEEgLGg.",
        ".gGLLYYYYYYLLGg.",
        "..ggGYYYYYYGgg..",
        "....gggggggg....",
        "......e..e......",
        "......E..E......",
        "................",
        "................",
    ]
    pal = {
        ".": (0, 0, 0, 0),
        "g": (118, 84, 28, 255),
        "G": (182, 138, 48, 255),
        "Y": (244, 204, 86, 255),
        "L": (122, 34, 42, 255),
        "e": (28, 128, 76, 255),
        "E": (58, 224, 138, 255),
        "W": (222, 255, 236, 255),
    }
    for y, row in enumerate(grid):
        for x, ch in enumerate(row):
            px[x, y] = pal[ch]
    img.save(RES / "textures" / "item" / "war_god_belt.png")
    print("[EXPORTED] war_god_belt.png")


if __name__ == "__main__":
    build_illager_king()
    build_trial_sentinel()
    build_war_god_belt_icon()
