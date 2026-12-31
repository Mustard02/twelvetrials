"""Generator for「赫拉圣城 · 曙光试炼镇」(Helios Sanctuary) 300x300 MC 1.20.1 Forge Save."""
from __future__ import annotations

import math
import os
import random
import shutil
import time

import numpy as np
from PIL import Image, ImageDraw, ImageFont

from build_npcs_and_dialogs import (
    TOWN_NPCS,
    build_animal_tag,
    build_npc_entity_tag,
    write_customnpcs_data,
)
from build_story_datapack import write_story_datapack
from nbt_anvil import (
    Byte,
    Double,
    Float,
    Int,
    Long,
    String,
    read_nbt_gzip,
    write_nbt_gzip,
)
from voxel_canvas import VoxelCanvas

REF_LEVEL_DAT = r"C:\Users\Jack\AppData\Roaming\.minecraft\versions\1.20.1 forge\saves\New World\level.dat"
SAVE_DIR = r"C:\Users\Jack\AppData\Roaming\.minecraft\versions\1.20.1 forge\saves\Helios_Sanctuary_StartVillage"
OUT_PREVIEW = r"a:\MC\start_village_builder\town_map_preview.png"
OUT_GUIDE = r"a:\MC\start_village_builder\TOWN_GUIDE.md"


def river_z(x: float) -> float:
    return 106.0 - 4.5 * math.sin(x / 38.0)


def smoothstep(edge0: float, edge1: float, x: np.ndarray) -> np.ndarray:
    t = np.clip((x - edge0) / (edge1 - edge0), 0.0, 1.0)
    return t * t * (3.0 - 2.0 * t)


def build_terrain(cv: VoxelCanvas, rng: random.Random) -> np.ndarray:
    """Vectorized 3-tier Sanctuary Hill-Town heightfield + curved Starlight Brook."""
    xs = np.arange(cv.min_x, cv.min_x + cv.sx, dtype=np.float32)[None, :]
    zs = np.arange(cv.min_z, cv.min_z + cv.sz, dtype=np.float32)[:, None]

    # Base outer meadow
    h = np.full((cv.sz, cv.sx), 64.0, dtype=np.float32)

    # Gentle organic hill noise outside flat plazas
    noise = (
        np.sin(xs * 0.045) * np.cos(zs * 0.041) * 1.4
        + np.sin((xs + zs) * 0.023) * 1.1
    )

    # Mid-tier town plateau (Z in [-54, +48], X in [-118, +118]) -> ground top 74 (walk 75)
    mx = 1.0 - smoothstep(110.0, 126.0, np.abs(xs))
    mz_south = 1.0 - smoothstep(42.0, 56.0, zs)
    mz_north = smoothstep(-60.0, -48.0, zs)
    mid_mask = mx * mz_south * np.clip(mz_north + (zs < -48.0).astype(np.float32), 0.0, 1.0)
    h = np.maximum(h, 64.0 + 10.0 * mid_mask)

    # North Acropolis Wings (West/East at ground top 84 / walk 85)
    ax = 1.0 - smoothstep(92.0, 114.0, np.abs(xs))
    az_s = 1.0 - smoothstep(-62.0, -46.0, zs)
    az_n = smoothstep(-132.0, -118.0, zs)
    acro_mask = ax * az_s * az_n
    h = np.maximum(h, 64.0 + 20.0 * acro_mask)

    # North Acropolis Center Plaza (ground top 86 / walk 87)
    cx = 1.0 - smoothstep(32.0, 44.0, np.abs(xs))
    cz_s = 1.0 - smoothstep(-64.0, -52.0, zs)
    cz_n = smoothstep(-130.0, -120.0, zs)
    center_acro = cx * cz_s * cz_n
    h = np.maximum(h, 64.0 + 22.0 * center_acro)

    # SW Farm upper terrace (ground top 68 / walk 69)
    fx = (1.0 - smoothstep(-34.0, -24.0, xs)) * smoothstep(-116.0, -104.0, xs)
    fz = smoothstep(50.0, 58.0, zs) * (1.0 - smoothstep(88.0, 96.0, zs))
    h = np.maximum(h, 64.0 + 4.0 * (fx * fz))

    # Blend gentle outer meadow noise outside core flat zones
    dist_center = np.hypot(xs, zs)
    outer_blend = smoothstep(115.0, 138.0, dist_center) * (1.0 - smoothstep(144.0, 158.0, dist_center))
    h = h + noise * outer_blend

    # Carve Starlight Brook river channel
    rz = 106.0 - 4.5 * np.sin(xs / 38.0)
    rd = np.abs(zs - rz)
    river_mask = rd < 6.5
    h_int = np.rint(h).astype(np.int32)
    h_int = np.clip(h_int, 58, 92)

    # Pre-register terrain IDs
    stone_id = cv.sid("minecraft:stone")
    dirt_id = cv.sid("minecraft:dirt")
    grass_id = cv.sid("minecraft:grass_block")
    coarse_id = cv.sid("minecraft:coarse_dirt")
    sand_id = cv.sid("minecraft:sand")
    gravel_id = cv.sid("minecraft:gravel")
    clay_id = cv.sid("minecraft:clay")
    water_id = cv.sid("minecraft:water", level=0)

    # Fill columns cleanly
    for zi in range(cv.sz):
        z = cv.min_z + zi
        for xi in range(cv.sx):
            x = cv.min_x + xi
            top = int(h_int[zi, xi])
            d_riv = abs(z - river_z(x))
            if d_riv < 5.6:
                bed = 58 if d_riv < 2.5 else (59 if d_riv < 4.0 else 60)
                cv.blocks[0 : bed - 1, zi, xi] = stone_id
                rpick = (x * 73 + z * 31) & 7
                cv.blocks[bed - 1, zi, xi] = clay_id if rpick == 0 else (gravel_id if rpick < 4 else sand_id)
                cv.blocks[bed:63, zi, xi] = water_id  # water top block at Y=62
            else:
                if top > 3:
                    cv.blocks[0 : top - 3, zi, xi] = stone_id
                    cv.blocks[top - 3 : top, zi, xi] = dirt_id
                else:
                    cv.blocks[0:top, zi, xi] = stone_id
                if d_riv < 7.2:
                    cv.blocks[top, zi, xi] = sand_id if ((x + z) & 1) == 0 else gravel_id
                else:
                    hsh = (x * 374761393 + z * 668265263) & 0xFFFFFFFF
                    hsh = ((hsh ^ (hsh >> 13)) * 1274126177) & 0xFFFFFFFF
                    hsh = (hsh ^ (hsh >> 16)) & 255
                    cv.blocks[top, zi, xi] = coarse_id if hsh < 6 else grass_id

    return h_int


def _road_block(cv: VoxelCanvas, x: int, z: int, border: bool = False) -> int:
    if border:
        return cv.sid("minecraft:polished_diorite") if ((x + z) & 1) == 0 else cv.sid("minecraft:calcite")
    h = (x * 37 + z * 91) & 15
    if h < 6:
        return cv.sid("minecraft:stone_bricks")
    if h < 10:
        return cv.sid("minecraft:andesite")
    if h < 13:
        return cv.sid("minecraft:cobblestone")
    return cv.sid("minecraft:mossy_stone_bricks")


def _place_lamp(cv: VoxelCanvas, x: int, y: int, z: int, gold: bool = False) -> None:
    """Tall architectural lamp post with hanging lantern."""
    base = cv.sid("minecraft:chiseled_stone_bricks") if not gold else cv.sid("minecraft:polished_deepslate")
    post = cv.sid("minecraft:spruce_fence") if not gold else cv.sid("minecraft:iron_bars")
    cv.set(x, y, z, base)
    cv.set(x, y + 1, z, post)
    cv.set(x, y + 2, z, post)
    cv.set(x, y + 3, z, post)
    cv.set(x, y + 4, z, cv.sid("minecraft:polished_diorite_slab", type="bottom") if gold else cv.sid("minecraft:spruce_slab", type="bottom"))
    cv.set(x, y + 3, z, cv.sid("minecraft:lantern", hanging=False) if not gold else cv.sid("minecraft:lantern", hanging=False))
    # Arm facing slightly up
    cv.set(x, y + 4, z, cv.sid("minecraft:gold_block") if gold else cv.sid("minecraft:spruce_fence"))
    cv.set(x, y + 5, z, cv.sid("minecraft:lantern", hanging=False))


def _place_brazier(cv: VoxelCanvas, x: int, y: int, z: int) -> None:
    cv.fill_foundation_down(x, y - 1, z, cv.sid("minecraft:polished_blackstone_bricks"), 6)
    cv.set(x, y, z, cv.sid("minecraft:chiseled_polished_blackstone"))
    cv.set(x, y + 1, z, cv.sid("minecraft:nether_brick_wall"))
    cv.set(x, y + 2, z, cv.sid("minecraft:gold_block"))
    cv.set(x, y + 3, z, cv.sid("minecraft:campfire", lit=True, signal_fire=False, waterlogged=False, facing="north"))


def _place_banner_pole(cv: VoxelCanvas, x: int, y: int, z: int, color: str = "red", facing: str = "south") -> None:
    cv.set(x, y, z, cv.sid("minecraft:polished_diorite"))
    cv.set(x, y + 1, z, cv.sid("minecraft:spruce_fence"))
    cv.set(x, y + 2, z, cv.sid("minecraft:spruce_fence"))
    cv.set(x, y + 3, z, cv.sid("minecraft:spruce_fence"))
    cv.set(x, y + 4, z, cv.sid("minecraft:gold_block"))
    dx, dz = {"south": (0, 1), "north": (0, -1), "east": (1, 0), "west": (-1, 0)}[facing]
    cv.set(x + dx, y + 3, z + dz, cv.sid(f"minecraft:{color}_wall_banner", facing=facing))


def build_walls_and_gates(cv: VoxelCanvas) -> None:
    """Perimeter defensive stone walls (rounded-square R~126), 3 gates, and 6 watchtowers."""
    wall_r = 126
    wall_h = 10
    brick_a = cv.sid("minecraft:stone_bricks")
    brick_b = cv.sid("minecraft:mossy_stone_bricks")
    brick_c = cv.sid("minecraft:cracked_stone_bricks")
    calcite = cv.sid("minecraft:calcite")
    diorite = cv.sid("minecraft:polished_diorite")

    def wall_stone(x: int, y: int, z: int) -> int:
        h = (x * 19 + y * 37 + z * 53) & 15
        if h < 10:
            return brick_a
        if h < 13:
            return brick_b
        return brick_c

    def draw_wall_segment(x: int, z: int) -> None:
        # Leave gate openings clear
        if abs(x) <= 5 and z > 115:
            return
        if abs(z) <= 5 and abs(x) > 115:
            return
        # River culvert water-arch where Starlight Brook passes through West/East walls
        if abs(x) > 115 and abs(z - river_z(x)) < 5.2:
            top_y = 75
            cv.fill(x, 60, z, x, 66, z, cv.sid("minecraft:air"))
            cv.fill(x, 60, z, x, 62, z, cv.sid("minecraft:water", level=0))
            cv.set(x, 63, z, cv.sid("minecraft:iron_bars"))
            cv.set(x, 64, z, cv.sid("minecraft:iron_bars"))
            cv.fill(x, 67, z, x, top_y - 1, z, wall_stone(x, 68, z))
            cv.set(x, top_y, z, calcite if ((x + z) & 3) == 0 else diorite)
            if ((x + z) & 1) == 0:
                cv.set(x, top_y + 1, z, wall_stone(x, top_y + 1, z))
            return
        base_y = max(65, cv.surface_y(x, z))
        top_y = max(74, base_y + wall_h)
        cv.fill_foundation_down(x, top_y - 1, z, wall_stone(x, top_y, z), 24)
        cv.set(x, top_y, z, calcite if ((x + z) & 3) == 0 else diorite)
        # Crenellation on outer side
        if ((x + z) & 1) == 0:
            cv.set(x, top_y + 1, z, wall_stone(x, top_y + 1, z))

    # Build 3-thick wall ring with chamfered corners
    for s in range(-wall_r, wall_r + 1):
        for off in range(-1, 2):
            # Chamfer corners smoothly when |s| > 106
            if abs(s) <= 106:
                draw_wall_segment(s, wall_r + off)   # South
                draw_wall_segment(s, -wall_r + off)  # North
                draw_wall_segment(-wall_r + off, s)  # West
                draw_wall_segment(wall_r + off, s)   # East
    # Diagonal chamfer segments
    for t in range(0, 22):
        for dx, dz in [(1, 1), (-1, 1), (1, -1), (-1, -1)]:
            wx = dx * (106 + t)
            wz = dz * (126 - t)
            for ox in (-1, 0, 1):
                draw_wall_segment(wx + ox, wz)

    # 6 Watchtowers
    towers = [
        (-106, 126, "spruce"),
        (106, 126, "spruce"),
        (-106, -126, "crimson"),
        (106, -126, "crimson"),
        (-126, 0, "dark_oak"),
        (126, 0, "dark_oak"),
    ]
    for tx, tz, roof_kind in towers:
        base_y = 65 if tz > 80 else 75
        top_y = base_y + 18
        cv.foundation_rect(tx - 4, tz - 4, tx + 4, tz + 4, base_y, brick_a, 24)
        for y in range(base_y, top_y):
            for dx in range(-4, 5):
                for dz in range(-4, 5):
                    if abs(dx) == 4 and abs(dz) == 4:
                        cv.set(tx + dx, y, tz + dz, diorite)
                    elif abs(dx) == 4 or abs(dz) == 4:
                        # Window slits
                        if (y % 5 == 2) and (dx == 0 or dz == 0):
                            cv.set(tx + dx, y, tz + dz, cv.sid("minecraft:air"))
                        else:
                            cv.set(tx + dx, y, tz + dz, wall_stone(tx + dx, y, tz + dz))
                    else:
                        cv.set(tx + dx, y, tz + dz, cv.sid("minecraft:air"))
        cv.fill(tx - 5, top_y, tz - 5, tx + 5, top_y, tz + 5, diorite)
        cv.fill(tx - 4, top_y, tz - 4, tx + 4, top_y, tz + 4, cv.sid("minecraft:spruce_planks"))
        # Corner battlement pillars
        for dx, dz in [(-5, -5), (-5, 5), (5, -5), (5, 5)]:
            cv.fill(tx + dx, top_y + 1, tz + dz, tx + dx, top_y + 3, tz + dz, brick_a)
            cv.set(tx + dx, top_y + 4, tz + dz, cv.sid("minecraft:lantern", hanging=False))
        # Pyramid roof
        roof_block = (
            "minecraft:nether_brick_stairs" if roof_kind == "crimson"
            else ("minecraft:dark_oak_stairs" if roof_kind == "dark_oak" else "minecraft:spruce_stairs")
        )
        plank_block = (
            "minecraft:crimson_planks" if roof_kind == "crimson"
            else ("minecraft:dark_oak_planks" if roof_kind == "dark_oak" else "minecraft:spruce_planks")
        )
        for step in range(6):
            ry = top_y + 3 + step
            r = 5 - step
            if r == 0:
                cv.set(tx, ry, tz, cv.sid("minecraft:gold_block"))
                cv.set(tx, ry + 1, tz, cv.sid("minecraft:iron_bars"))
                cv.set(tx, ry + 2, tz, cv.sid("minecraft:lantern", hanging=False))
            else:
                for d in range(-r, r + 1):
                    cv.set(tx + d, ry, tz - r, cv.sid(roof_block, facing="south", half="bottom"))
                    cv.set(tx + d, ry, tz + r, cv.sid(roof_block, facing="north", half="bottom"))
                    cv.set(tx - r, ry, tz + d, cv.sid(roof_block, facing="east", half="bottom"))
                    cv.set(tx + r, ry, tz + d, cv.sid(roof_block, facing="west", half="bottom"))
                if r > 1:
                    cv.fill(tx - r + 1, ry - 1, tz - r + 1, tx + r - 1, ry - 1, tz + r - 1, plank_block)

    # South Triumphal Arch Gate (X=-12..+12, Z=122..130, opening X=-5..+5)
    gz = 126
    cv.foundation_rect(-12, gz - 4, 12, gz + 4, 64, brick_a, 16)
    # Clear road floor at Y=65 (block top 64)
    for x in range(-6, 7):
        for z in range(gz - 6, gz + 7):
            cv.set(x, 64, z, _road_block(cv, x, z, abs(x) == 6))
            cv.fill(x, 65, z, x, 76, z, cv.sid("minecraft:air"))
    # Twin Gate Pylons
    for side in (-1, 1):
        px1 = side * 6
        px2 = side * 12
        ax1, ax2 = min(px1, px2), max(px1, px2)
        cv.fill(ax1, 65, gz - 4, ax2, 82, gz + 4, calcite)
        cv.fill(ax1 + 1, 65, gz - 3, ax2 - 1, 81, gz + 3, cv.sid("minecraft:air"))
        cv.fill(ax1, 82, gz - 4, ax2, 82, gz + 4, cv.sid("minecraft:gold_block"))
        cv.fill(ax1, 83, gz - 4, ax2, 85, gz + 4, cv.sid("minecraft:nether_bricks"))
        cv.set((ax1 + ax2) // 2, 86, gz, cv.sid("minecraft:campfire", lit=True, signal_fire=True, waterlogged=False, facing="north"))
        # Arch curve ribs
        for dy in range(74, 79):
            inward = side * (6 - (dy - 73))
            cv.fill(inward, dy, gz - 4, side * 6, dy, gz + 4, diorite)
    # Upper triumphal lintel bridge
    cv.fill(-6, 78, gz - 4, 6, 80, gz + 4, calcite)
    cv.fill(-6, 77, gz - 4, 6, 77, gz + 4, cv.sid("minecraft:gold_block"))
    cv.fill(-6, 81, gz - 4, 6, 82, gz + 4, cv.sid("minecraft:nether_bricks"))
    cv.fill(-5, 83, gz - 4, 5, 83, gz - 4, cv.sid("minecraft:nether_brick_stairs", facing="south"))
    cv.fill(-5, 83, gz + 4, 5, 83, gz + 4, cv.sid("minecraft:nether_brick_stairs", facing="north"))
    _place_banner_pole(cv, -6, 65, gz + 6, "red", "south")
    _place_banner_pole(cv, 6, 65, gz + 6, "red", "south")
    cv.add_sign(-3, 66, gz + 5, ["✦ 赫拉圣城 ✦", "曙光试炼镇", "向北：圣殿高台", ""], facing="south")

    # West & East Gates (clean arched openings)
    for side in (-1, 1):
        gx = side * 126
        for z in range(-5, 6):
            for x in range(gx - 3, gx + 4):
                by = 74
                cv.fill_foundation_down(x, by, z, _road_block(cv, x, z, abs(z) == 5), 14)
                cv.fill(x, by + 1, z, x, by + 8, z, cv.sid("minecraft:air"))
        cv.fill(gx - 2, 82, -6, gx + 2, 85, 6, calcite)
        cv.fill(gx - 2, 86, -6, gx + 2, 86, 6, cv.sid("minecraft:gold_block"))


def build_roads_and_bridge(cv: VoxelCanvas) -> None:
    """Grand South-North white-stone avenue, arched stone bridge, stairs, and ring roads."""
    # Arched Stone Bridge across Starlight Brook (X=-6..+6, Z=93..119)
    z_mid = 106
    for z in range(92, 121):
        dist = abs(z - z_mid)
        if dist <= 11:
            deck_y = int(round(64.0 + 2.6 * math.cos((dist / 11.0) * math.pi * 0.5)))
        else:
            deck_y = 64
        for x in range(-6, 7):
            is_edge = abs(x) == 6
            cv.set(x, deck_y, z, _road_block(cv, x, z, is_edge))
            # Solid arch underside & piers (keep central water arch hollow!)
            if is_edge or abs(x) == 5:
                if dist <= 7:
                    cv.set(x, deck_y - 1, z, cv.sid("minecraft:stone_bricks"))
                else:
                    cv.fill_foundation_down(x, deck_y - 1, z, cv.sid("minecraft:stone_bricks"), 12)
            elif dist > 7:
                cv.fill_foundation_down(x, deck_y - 1, z, cv.sid("minecraft:cobblestone"), 12)
            # Clear headroom
            cv.fill(x, deck_y + 1, z, x, deck_y + 6, z, cv.sid("minecraft:air"))
            if is_edge:
                cv.set(x, deck_y + 1, z, cv.sid("minecraft:stone_brick_wall"))
                if dist in (0, 5, 10):
                    cv.set(x, deck_y + 2, z, cv.sid("minecraft:lantern", hanging=False))

    # South avenue (Z=56..91 and Z=121..145, Y_top=64 -> walk 65)
    for z in list(range(56, 92)) + list(range(121, 146)):
        for x in range(-5, 6):
            cv.set(x, 64, z, _road_block(cv, x, z, abs(x) == 5))
            cv.fill(x, 65, z, x, 74, z, cv.sid("minecraft:air"))
        if z % 12 == 0 and z != 120:
            _place_lamp(cv, -6, 65, z, gold=True)
            _place_lamp(cv, 6, 65, z, gold=True)

    # Grand Steps South Valley (65) -> Mid-Tier Town (75) at Z=45..55
    for i in range(11):
        z = 55 - i
        y_top = 64 + i
        for x in range(-6, 7):
            cv.fill_foundation_down(x, y_top, z, cv.sid("minecraft:stone_bricks"), 14)
            if abs(x) == 6:
                cv.set(x, y_top + 1, z, cv.sid("minecraft:calcite"))
                cv.set(x, y_top + 2, z, cv.sid("minecraft:stone_brick_wall"))
            else:
                if i < 10:
                    cv.set(x, y_top + 1, z, cv.sid("minecraft:polished_diorite_stairs", facing="north", half="bottom"))
                cv.fill(x, y_top + 2, z, x, y_top + 8, z, cv.sid("minecraft:air"))
        if i in (0, 5, 10):
            _place_brazier(cv, -6, y_top + 2, z)
            _place_brazier(cv, 6, y_top + 2, z)

    # Mid-Tier Grand Avenue (Z=-39..+45, Y_top=74 -> walk 75)
    for z in range(-39, 46):
        for x in range(-5, 6):
            cv.set(x, 74, z, _road_block(cv, x, z, abs(x) == 5))
            cv.fill(x, 75, z, x, 82, z, cv.sid("minecraft:air"))
        if z in (-34, -22, -10, 2, 44):
            _place_lamp(cv, -6, 75, z, gold=True)
            _place_lamp(cv, 6, 75, z, gold=True)

    # Mid-Tier Cross Street (X=-122..+122, Z=-4..+4, Y_top=74 -> walk 75)
    for x in range(-122, 123):
        for z in range(-4, 5):
            cv.set(x, 74, z, _road_block(cv, x, z, abs(z) == 4))
            cv.fill(x, 75, z, x, 82, z, cv.sid("minecraft:air"))
        if abs(x) > 10 and x % 18 == 0:
            _place_lamp(cv, x, 75, -5, gold=False)
            _place_lamp(cv, x, 75, 5, gold=False)

    # Secondary Town Lanes (West craft lane X=-45, East guild lane X=+41) — clear of buildings
    for lane_x in (-45, 41):
        for z in range(-36, 40):
            for dx in range(-2, 3):
                cv.set(lane_x + dx, 74, z, _road_block(cv, lane_x + dx, z, abs(dx) == 2))
                cv.fill(lane_x + dx, 75, z, lane_x + dx, 80, z, cv.sid("minecraft:air"))
    # Side staircases linking Mid-Tier Town (75) up to Acropolis Terrace Walk (85) at X=-45 and X=+41
    for sx in (-45, 41):
        for i in range(11):
            zz = -48 - i
            yt = 74 + i
            for dx in range(-2, 3):
                cv.fill_foundation_down(sx + dx, yt, zz, cv.sid("minecraft:stone_bricks"), 16)
                if abs(dx) == 2:
                    cv.set(sx + dx, yt + 1, zz, cv.sid("minecraft:stone_brick_wall"))
                else:
                    if i < 10:
                        cv.set(sx + dx, yt + 1, zz, cv.sid("minecraft:polished_diorite_stairs", facing="north", half="bottom"))
                    cv.fill(sx + dx, yt + 2, zz, sx + dx, yt + 8, zz, cv.sid("minecraft:air"))

    # South Farm & Riverfront Connecting Paths (Y_top=64)
    for x in range(-52, 92):
        if -5 <= x <= 5:
            continue
        for dz in range(-2, 3):
            z = 78 + dz
            if abs(z - river_z(x)) < 6.0:
                continue
            y_top = 68 if x <= -36 else 64
            cv.set(x, y_top, z, _road_block(cv, x, z, abs(dz) == 2))
            cv.fill(x, y_top + 1, z, x, y_top + 6, z, cv.sid("minecraft:air"))
    # Gentle West/East steps from SW farm (Y=68) to Valley road (Y=64)
    for i in range(5):
        x = -35 + i
        yt = 68 - i
        for z in range(76, 81):
            cv.fill_foundation_down(x, yt, z, cv.sid("minecraft:stone_bricks"), 8)
            cv.fill(x, yt + 1, z, x, yt + 6, z, cv.sid("minecraft:air"))

    # Grand Processional Staircase Mid-Tier (75) -> North Acropolis Center (87) at Z=-40..-55
    for i in range(13):
        z = -40 - i
        y_top = 74 + i
        if i == 6:  # Mid-landing overlook
            for dz in range(0, 2):
                for x in range(-9, 10):
                    cv.fill_foundation_down(x, y_top, z - dz, cv.sid("minecraft:polished_diorite"), 18)
                    cv.fill(x, y_top + 1, z - dz, x, y_top + 8, z - dz, cv.sid("minecraft:air"))
                _place_brazier(cv, -9, y_top + 1, z)
                _place_brazier(cv, 9, y_top + 1, z)
        else:
            zz = z if i < 6 else z - 1
            step_base = y_top if i < 6 else (y_top - 1)
            for x in range(-6, 7):
                cv.fill_foundation_down(x, step_base, zz, cv.sid("minecraft:calcite"), 20)
                if abs(x) == 6:
                    cv.set(x, step_base + 1, zz, cv.sid("minecraft:gold_block") if i % 4 == 0 else cv.sid("minecraft:quartz_pillar"))
                else:
                    cv.set(x, step_base + 1, zz, cv.sid("minecraft:smooth_quartz_stairs", facing="north", half="bottom"))
                    cv.fill(x, step_base + 2, zz, x, step_base + 9, zz, cv.sid("minecraft:air"))
            if i in (0, 4, 9, 12):
                _place_brazier(cv, -6, step_base + 2, zz)
                _place_brazier(cv, 6, step_base + 2, zz)

    # Acropolis East/West Connecting Terrace Walk (Z=-66..-58, Y_top=84 -> walk 85)
    for x in range(-84, 88):
        if -10 <= x <= 10:
            continue
        for z in range(-65, -59):
            cv.fill_foundation_down(x, 84, z, _road_block(cv, x, z, z in (-65, -60)), 14)
            cv.fill(x, 85, z, x, 92, z, cv.sid("minecraft:air"))


def build_acropolis_sanctuary(cv: VoxelCanvas) -> None:
    """Crimson-Gold Dragon-Valkyrie Grand Sanctuary + 12-Trials Colonnade + Training Arena."""
    calcite = cv.sid("minecraft:calcite")
    quartz = cv.sid("minecraft:smooth_quartz")
    pillar = cv.sid("minecraft:quartz_pillar", axis="y")
    gold = cv.sid("minecraft:gold_block")
    nether = cv.sid("minecraft:nether_bricks")
    red_wool = cv.sid("minecraft:red_wool")
    red_carpet = cv.sid("minecraft:red_carpet")
    gilded = cv.sid("minecraft:gilded_blackstone")

    # Flatten Acropolis Center Plaza (X=-32..+32, Z=-126..-54, Y_top=86 -> walk 87)
    for x in range(-32, 33):
        for z in range(-126, -53):
            cv.fill_foundation_down(x, 86, z, calcite if ((x + z) & 1) == 0 else quartz, 16)
            cv.fill(x, 87, z, x, 126, z, cv.sid("minecraft:air"))
    # Plaza red-gold ceremonial runner
    for z in range(-70, -53):
        cv.set(0, 86, z, gold)
        cv.set(-1, 86, z, red_wool)
        cv.set(1, 86, z, red_wool)

    # Raised Sanctuary Podium (X=-22..+22, Z=-118..-72, Y_top=89 -> walk 90)
    cv.fill(-22, 87, -118, 22, 89, -72, quartz)
    # Front broad ceremonial steps (Z=-72..-69) with solid support underneath
    for step in range(3):
        z = -69 - step
        y = 87 + step
        for x in range(-12, 13):
            support = gold if abs(x) == 12 else quartz
            for by in range(87, y):
                cv.set(x, by, z, support)
            cv.set(x, y, z, cv.sid("minecraft:smooth_quartz_stairs", facing="north", half="bottom"))
            if abs(x) == 12:
                cv.set(x, y, z, gold)

    # Outer Perimeter Fluted Columns (16 tall columns, Y=90..103)
    col_coords = []
    for x in (-20, -12, -4, 4, 12, 20):
        col_coords.append((x, -74))
        col_coords.append((x, -116))
    for z in (-82, -90, -98, -106):
        col_coords.append((-20, z))
        col_coords.append((20, z))
    for cx, cz in col_coords:
        cv.set(cx, 90, cz, gilded)
        cv.fill(cx, 91, cz, cx, 102, cz, pillar)
        cv.set(cx, 103, cz, gold)

    # Inner Sanctuary walls (open tall south portico & clerestory side windows)
    cv.fill(-14, 90, -112, 14, 102, -112, calcite)
    for side in (-1, 1):
        wx = side * 14
        cv.fill(wx, 90, -112, wx, 102, -80, calcite)
        for wz in (-104, -96, -88):
            cv.fill(wx, 93, wz - 2, wx, 99, wz + 2, cv.sid("minecraft:yellow_stained_glass_pane"))
            cv.set(wx, 92, wz, gold)

    # Inner ceremonial floor & glowing starlight runner
    for z in range(-111, -73):
        cv.set(0, 89, z, cv.sid("minecraft:sea_lantern"))
        cv.set(0, 90, z, red_carpet)
        cv.set(-1, 89, z, gold)
        cv.set(1, 89, z, gold)
        cv.set(-1, 90, z, red_carpet)
        cv.set(1, 90, z, red_carpet)

    # Raised Altar Dais for Dragon-Girl at (0, 92, -94)
    cv.fill(-5, 90, -99, 5, 90, -89, quartz)
    cv.fill(-3, 91, -97, 3, 91, -91, calcite)
    cv.set(0, 91, -94, gold)
    for dx, dz in [(-3, -97), (3, -97), (-3, -91), (3, -91)]:
        cv.set(dx, 92, dz, cv.sid("minecraft:end_rod", facing="up"))
        cv.set(dx, 91, dz, gold)

    # Sanctuary Flanking Braziers inside & on front steps
    for bx, bz in [(-10, -73), (10, -73), (-8, -88), (8, -88), (-8, -102), (8, -102)]:
        _place_brazier(cv, bx, 90, bz)

    # Classical Entablature & Gilded Crimson Roof (base Y=104)
    cv.fill(-21, 104, -117, 21, 104, -73, calcite)
    cv.fill(-22, 105, -118, 22, 105, -72, gold)
    peak_y = cv.place_pitched_roof(
        -21, -117, 21, -73,
        base_y=106, ridge_axis="z",
        stair_name="minecraft:nether_brick_stairs",
        plank_name="minecraft:crimson_planks",
        trim_stair_name="minecraft:polished_blackstone_brick_stairs",
        gable_wall_state=calcite,
        slab_name="minecraft:gold_block" if False else "minecraft:polished_blackstone_slab",
        overhang=2,
    )
    # Gilded crest emblem on South pediment
    cv.fill(-3, 108, -73, 3, 112, -73, gold)
    cv.set(0, 110, -73, cv.sid("minecraft:redstone_block"))
    cv.set(0, 110, -72, cv.sid("minecraft:sea_lantern"))
    # Central Skylight opening directly above Dragon-Girl Altar (natural sunbeam!)
    for dx in range(-4, 5):
        for dz in range(-98, -90):
            for y in range(106, peak_y + 2):
                cv.set(dx, y, dz, cv.sid("minecraft:air"))
            cv.set(dx, peak_y, dz, cv.sid("minecraft:glass"))
    # Roof ridge gold finials
    for z in range(-117, -72, 6):
        cv.set(0, peak_y + 1, z, gold)

    # ---- West 12-Trials Relic Colonnade (X=-88..-44, Z=-108..-68, Y_top=84 -> walk 85) ----
    for x in range(-88, -42):
        for z in range(-108, -66):
            cv.fill_foundation_down(x, 84, z, quartz if ((x + z) & 1) == 0 else calcite, 16)
            cv.fill(x, 85, z, x, 106, z, cv.sid("minecraft:air"))
    cx_col, cz_col = -65, -85
    for i in range(12):
        ang = math.pi * (0.12 + 0.76 * (i / 11.0))  # North semicircle arc
        px = int(round(cx_col + math.cos(ang) * 16))
        pz = int(round(cz_col - math.sin(ang) * 16))
        # Outer column behind pedestal
        ox = int(round(cx_col + math.cos(ang) * 19.5))
        oz = int(round(cz_col - math.sin(ang) * 19.5))
        cv.fill(ox, 85, oz, ox, 93, oz, pillar)
        cv.set(ox, 94, oz, gold)
        # Pedestal for Trial Relic i+1
        cv.set(px, 85, pz, gilded)
        cv.set(px, 86, pz, cv.sid("minecraft:chiseled_quartz_block"))
        cv.set(px, 87, pz, cv.sid("minecraft:cyan_stained_glass") if i < 4 else cv.sid("minecraft:light_gray_stained_glass"))
        cv.set(px, 88, pz, cv.sid("minecraft:lantern", hanging=False) if i < 4 else cv.sid("minecraft:air"))
    # Central stone mosaic star
    for dx in range(-4, 5):
        for dz in range(-4, 5):
            if abs(dx) + abs(dz) <= 4:
                cv.set(cx_col + dx, 84, cz_col + dz, gold if (dx == 0 or dz == 0) else cv.sid("minecraft:blue_terracotta"))
    cv.add_sign(cx_col, 85, -72, ["十二试炼圣廊", "12 座信物基座", "已启封：前4试炼", ""], facing="south")

    # ---- East Sanctuary Training Arena (X=+44..+90, Z=-110..-66, Y_top=84 -> walk 85) ----
    acx, acz = 67, -88
    for x in range(44, 92):
        for z in range(-111, -65):
            cv.fill_foundation_down(x, 84, z, cv.sid("minecraft:stone_bricks"), 16)
            cv.fill(x, 85, z, x, 102, z, cv.sid("minecraft:air"))
    for dx in range(-21, 22):
        for dz in range(-21, 22):
            d = math.hypot(dx, dz)
            x, z = acx + dx, acz + dz
            if d <= 13.0:
                cv.fill(x, 82, z, x, 82, z, cv.sid("minecraft:sandstone"))
                cv.set(x, 83, z, cv.sid("minecraft:sand") if ((dx + dz) & 3) else cv.sid("minecraft:red_sand"))
                cv.fill(x, 84, z, x, 94, z, cv.sid("minecraft:air"))
            elif d <= 14.5:
                cv.set(x, 84, z, cv.sid("minecraft:polished_deepslate"))
                if abs(dx) > 4 or dz < 0:
                    cv.set(x, 85, z, cv.sid("minecraft:stone_brick_wall"))
            elif d <= 18.0:
                tier = 85 + int((d - 14.5) * 0.9)
                cv.fill(x, 84, z, x, tier, z, cv.sid("minecraft:stone_bricks"))
                cv.set(x, tier + 1, z, cv.sid("minecraft:spruce_slab", type="bottom"))
    for bx, bz in [(acx - 14, acz - 14), (acx + 14, acz - 14), (acx - 14, acz + 14), (acx + 14, acz + 14)]:
        _place_brazier(cv, bx, 88, bz)
    _place_banner_pole(cv, acx - 4, 85, acz + 16, "red", "south")
    _place_banner_pole(cv, acx + 4, 85, acz + 16, "red", "south")


def build_mid_town_plaza(cv: VoxelCanvas) -> None:
    """Central Octagonal Trial Fountain Plaza & 4 Market Stalls (X=-24..+24, Z=+8..+44, Y_top=74)."""
    for x in range(-24, 25):
        for z in range(8, 45):
            cv.fill_foundation_down(x, 74, z, _road_block(cv, x, z, (x in (-24, 24) or z in (8, 44))), 10)
            cv.fill(x, 75, z, x, 88, z, cv.sid("minecraft:air"))

    # Octagonal Fountain at (0, 75, 26)
    fcx, fcz = 0, 26
    for dx in range(-7, 8):
        for dz in range(-7, 8):
            d = math.hypot(dx, dz)
            if 5.2 <= d <= 6.8:
                cv.set(fcx + dx, 75, fcz + dz, cv.sid("minecraft:calcite"))
                cv.set(fcx + dx, 76, fcz + dz, cv.sid("minecraft:polished_diorite_slab", type="bottom"))
            elif d < 5.2:
                cv.set(fcx + dx, 74, fcz + dz, cv.sid("minecraft:prismarine_bricks"))
                cv.set(fcx + dx, 75, fcz + dz, cv.sid("minecraft:water", level=0))
    cv.fill(fcx - 1, 75, fcz - 1, fcx + 1, 78, fcz + 1, cv.sid("minecraft:quartz_pillar", axis="y"))
    cv.set(fcx, 79, fcz, cv.sid("minecraft:sea_lantern"))
    cv.set(fcx, 80, fcz, cv.sid("minecraft:gold_block"))
    cv.set(fcx, 81, fcz, cv.sid("minecraft:water", level=0))

    # 4 Colorful Market Stalls
    stalls = [
        (-16, 15, "red", "white"),
        (14, 15, "cyan", "white"),
        (-16, 35, "yellow", "white"),
        (14, 35, "green", "white"),
    ]
    for sx, sz, c1, c2 in stalls:
        for px, pz in [(sx - 2, sz - 2), (sx + 2, sz - 2), (sx - 2, sz + 2), (sx + 2, sz + 2)]:
            cv.fill(px, 75, pz, px, 77, pz, cv.sid("minecraft:spruce_fence"))
        for dx in range(-2, 3):
            for dz in range(-2, 3):
                col = c1 if ((dx + dz) & 1) == 0 else c2
                cv.set(sx + dx, 78, sz + dz, cv.sid(f"minecraft:{col}_wool"))
        cv.fill(sx - 1, 75, sz, sx + 1, 75, sz, cv.sid("minecraft:spruce_slab", type="top"))
        cv.add_barrel(sx - 1, 75, sz + 1, facing="up")
        cv.add_chest(sx + 1, 75, sz + 1, facing="north")
        cv.set(sx, 77, sz, cv.sid("minecraft:lantern", hanging=True))

    cv.add_sign(-8, 75, 42, ["=== 曙光广场 ===", "西：铁匠/木匠/炼金", "东：酒馆/大档案馆", "北：圣殿高台"], facing="south")


def _build_house_shell(
    cv: VoxelCanvas,
    x1: int, z1: int, x2: int, z2: int,
    floor_y: int, wall_h: int,
    wall_mat: str, corner_mat: str,
    roof_stair: str, roof_plank: str,
    door_side: str,
    ridge_axis: str = "x",
    two_story: bool = False,
    chimney: bool = True,
    floor_mat: str = "minecraft:spruce_planks",
) -> None:
    """Reusable detailed stone-foundation + recessed-window + gabled-roof building."""
    ax1, ax2 = min(x1, x2), max(x1, x2)
    az1, az2 = min(z1, z2), max(z1, z2)
    base_y = floor_y - 1
    total_h = wall_h * (2 if two_story else 1)

    cv.foundation_rect(ax1, az1, ax2, az2, base_y, cv.sid("minecraft:cobblestone"), 18)
    cv.fill(ax1, base_y, az1, ax2, base_y, az2, cv.sid(floor_mat))
    cv.fill(ax1, floor_y, az1, ax2, floor_y + total_h + 10, az2, cv.sid("minecraft:air"))

    # Walls
    wall_id = cv.sid(wall_mat)
    corner_id = cv.sid(corner_mat, axis="y")
    stone_base = cv.sid("minecraft:stone_bricks")
    for y in range(floor_y, floor_y + total_h):
        is_trim = (two_story and y == floor_y + wall_h - 1)
        for x in range(ax1, ax2 + 1):
            for z in range(az1, az2 + 1):
                on_x = (x == ax1 or x == ax2)
                on_z = (z == az1 or z == az2)
                if not (on_x or on_z):
                    continue
                if on_x and on_z:
                    cv.set(x, y, z, corner_id)
                elif y == floor_y:
                    cv.set(x, y, z, stone_base)
                elif is_trim:
                    cv.set(x, y, z, cv.sid("minecraft:stripped_spruce_log", axis="x" if on_z else "z"))
                else:
                    cv.set(x, y, z, wall_id)

    # Second floor deck if two-story
    if two_story:
        cv.fill(ax1 + 1, floor_y + wall_h - 1, az1 + 1, ax2 - 1, floor_y + wall_h - 1, az2 - 1, cv.sid("minecraft:oak_planks"))

    # Recessed windows with flower boxes
    pane = cv.sid("minecraft:glass_pane")
    def win_y_levels():
        return [floor_y + 2, floor_y + wall_h + 1] if two_story else [floor_y + 2]

    mx, mz = (ax1 + ax2) // 2, (az1 + az2) // 2
    for wy in win_y_levels():
        for x in range(ax1 + 2, ax2 - 1, 3):
            if abs(x - mx) <= 1 and (door_side in ("north", "south")) and wy == floor_y + 2:
                continue
            cv.set(x, wy, az1, pane)
            cv.set(x, wy, az2, pane)
            cv.set(x, wy - 1, az1 - 1, cv.sid("minecraft:spruce_trapdoor", facing="north", half="top", open=True))
            cv.set(x, wy - 1, az2 + 1, cv.sid("minecraft:spruce_trapdoor", facing="south", half="top", open=True))
        for z in range(az1 + 2, az2 - 1, 3):
            if abs(z - mz) <= 1 and (door_side in ("west", "east")) and wy == floor_y + 2:
                continue
            cv.set(ax1, wy, z, pane)
            cv.set(ax2, wy, z, pane)

    # Doorway
    if door_side == "south":
        cv.add_door(mx, floor_y, az2, wood="spruce", facing="north")
        cv.set(mx, floor_y + 2, az2 + 1, cv.sid("minecraft:lantern", hanging=False))
    elif door_side == "north":
        cv.add_door(mx, floor_y, az1, wood="spruce", facing="south")
        cv.set(mx, floor_y + 2, az1 - 1, cv.sid("minecraft:lantern", hanging=False))
    elif door_side == "east":
        cv.add_door(ax2, floor_y, mz, wood="spruce", facing="west")
        cv.set(ax2 + 1, floor_y + 2, mz, cv.sid("minecraft:lantern", hanging=False))
    elif door_side == "west":
        cv.add_door(ax1, floor_y, mz, wood="spruce", facing="east")
        cv.set(ax1 - 1, floor_y + 2, mz, cv.sid("minecraft:lantern", hanging=False))

    # Gable Roof
    peak = cv.place_pitched_roof(
        ax1, az1, ax2, az2,
        base_y=floor_y + total_h,
        ridge_axis=ridge_axis,
        stair_name=roof_stair,
        plank_name=roof_plank,
        gable_wall_state=wall_id,
        overhang=1,
    )

    # Optional stone chimney with subtle campfire smoke
    if chimney:
        cx_ch, cz_ch = ax1 + 2, az1 + 1
        cv.fill(cx_ch, floor_y, cz_ch, cx_ch, peak + 2, cz_ch, cv.sid("minecraft:cobblestone"))
        cv.set(cx_ch, peak + 3, cz_ch, cv.sid("minecraft:campfire", lit=True, signal_fire=False, waterlogged=False, facing="north"))

    # Basic cozy interior furnishings (bed, table, barrel, lantern)
    cv.add_bed(ax1 + 2, floor_y, az2 - 2, color="red", facing="south")
    cv.add_barrel(ax2 - 2, floor_y, az1 + 2, facing="up")
    cv.add_chest(ax2 - 3, floor_y, az1 + 2, facing="south")
    cv.set(mx, floor_y + total_h - 1, mz, cv.sid("minecraft:lantern", hanging=True))
    cv.set(mx, floor_y, mz, cv.sid("minecraft:oak_fence"))
    cv.set(mx, floor_y + 1, mz, cv.sid("minecraft:oak_pressure_plate"))


def build_mid_town_buildings(cv: VoxelCanvas) -> None:
    """Blacksmith, Carpenter, Alchemist Tower, 2-Story Tavern, Archive/Library, and 8 Residences."""
    # 1. Blazing Blacksmith Forge (X=-74..-52, Z=8..28, floor Y=75, opens East)
    _build_house_shell(
        cv, -74, 8, -52, 28, 75, 6,
        wall_mat="minecraft:stone_bricks", corner_mat="minecraft:deepslate_bricks",
        roof_stair="minecraft:polished_blackstone_brick_stairs", roof_plank="minecraft:deepslate_tiles",
        door_side="east", ridge_axis="z", chimney=False, floor_mat="minecraft:deepslate_tiles",
    )
    # Tall smoking forge chimney + open smithy porch
    cv.fill(-73, 75, 10, -70, 92, 13, cv.sid("minecraft:deepslate_bricks"))
    cv.fill(-72, 76, 11, -71, 92, 12, cv.sid("minecraft:air"))
    cv.set(-72, 75, 11, cv.sid("minecraft:lava", level=0))
    cv.set(-72, 92, 11, cv.sid("minecraft:campfire", lit=True, signal_fire=True, waterlogged=False, facing="north"))
    cv.add_furnace(-68, 75, 12, kind="blast_furnace", facing="south", lit=True)
    cv.add_furnace(-66, 75, 12, kind="blast_furnace", facing="south", lit=True)
    cv.add_furnace(-64, 75, 12, kind="blast_furnace", facing="south", lit=True)
    cv.set(-60, 75, 18, cv.sid("minecraft:anvil", facing="east"))
    cv.set(-60, 75, 22, cv.sid("minecraft:smithing_table"))
    # Pre-stocked Blacksmith tutorial supply chest right beside anvil
    cv.add_chest(
        -59, 75, 18, facing="east",
        items=[
            (0, "minecraft:iron_sword", 1, {
                "Damage": Int(180),
                "display": __import__("nbt_anvil").Compound({"Name": String('{"text":"艾瑞克受损的铁剑","color":"yellow","italic":false}')}),
            }),
            (1, "minecraft:iron_ingot", 4, None),
            (2, "minecraft:bread", 4, None),
            (3, "minecraft:experience_bottle", 6, None),
        ],
    )
    cv.set(-56, 75, 14, cv.sid("minecraft:grindstone", face="floor", facing="south"))
    cv.set(-56, 75, 24, cv.sid("minecraft:water_cauldron", level=3))
    cv.fill(-51, 74, 14, -47, 74, 24, cv.sid("minecraft:cobblestone"))
    cv.add_sign(-51, 75, 19, ["=== 炽焰锻造坊 ===", "首席铁匠 · 巴洛", "", ""], facing="east")

    # 2. Great Oak Carpenter Workshop (X=-84..-60, Z=-30..-10, floor Y=75, opens East)
    _build_house_shell(
        cv, -84, -30, -60, -10, 75, 5,
        wall_mat="minecraft:oak_planks", corner_mat="minecraft:oak_log",
        roof_stair="minecraft:spruce_stairs", roof_plank="minecraft:spruce_planks",
        door_side="east", ridge_axis="x", chimney=True,
    )
    cv.set(-68, 75, -14, cv.sid("minecraft:stonecutter", facing="north"))
    cv.set(-66, 75, -14, cv.sid("minecraft:crafting_table"))
    cv.set(-76, 75, -24, cv.sid("minecraft:cartography_table"))
    # Outdoor timber yard log stacks
    for i in range(4):
        cv.set(-56, 75, -26 + i, cv.sid("minecraft:oak_log", axis="x"))
        cv.set(-55, 75, -26 + i, cv.sid("minecraft:oak_log", axis="x"))
        cv.set(-56, 76, -26 + i, cv.sid("minecraft:spruce_log", axis="x"))
    cv.add_sign(-59, 75, -20, ["=== 大匠木工坊 ===", "木工师 · 托姆", "", ""], facing="east")

    # 3. Twin-Spire Alchemist Tower (center -28, -27, r=6, floor Y=75 — clear of West lane X=-45)
    acx, acz = -28, -27
    cv.foundation_rect(acx - 7, acz - 7, acx + 7, acz + 7, 74, cv.sid("minecraft:stone_bricks"), 14)
    for y in range(75, 89):
        for dx in range(-6, 7):
            for dz in range(-6, 7):
                d = math.hypot(dx, dz)
                if 4.9 <= d <= 6.2:
                    cv.set(acx + dx, y, acz + dz, cv.sid("minecraft:purple_terracotta") if y == 81 else cv.sid("minecraft:stone_bricks"))
                elif d < 4.9:
                    cv.set(acx + dx, y, acz + dz, cv.sid("minecraft:air"))
    # Floor inside
    for dx in range(-5, 6):
        for dz in range(-5, 6):
            if math.hypot(dx, dz) <= 5.2:
                cv.set(acx + dx, 74, acz + dz, cv.sid("minecraft:spruce_planks"))
    # Door facing South (carve through thick circular stone wall!)
    cv.fill(acx, 75, acz + 4, acx, 76, acz + 7, cv.sid("minecraft:air"))
    cv.add_door(acx, 75, acz + 6, wood="dark_oak", facing="north")
    cv.set(acx, 78, acz + 2, cv.sid("minecraft:lantern", hanging=True))
    # Dark prismarine conical spire
    for step in range(9):
        r = max(0, 6.8 - step * 0.85)
        yy = 89 + step
        for dx in range(-7, 8):
            for dz in range(-7, 8):
                if math.hypot(dx, dz) <= r:
                    cv.set(acx + dx, yy, acz + dz, cv.sid("minecraft:dark_prismarine"))
    cv.set(acx, 98, acz, cv.sid("minecraft:amethyst_block"))
    cv.set(acx, 99, acz, cv.sid("minecraft:lantern", hanging=False))
    cv.set(acx - 3, 75, acz - 2, cv.sid("minecraft:brewing_stand"))
    cv.set(acx + 3, 75, acz - 2, cv.sid("minecraft:brewing_stand"))
    cv.fill(acx - 2, 75, acz - 4, acx + 2, 78, acz - 4, cv.sid("minecraft:bookshelf"))
    cv.set(acx, 75, acz - 1, cv.sid("minecraft:enchanting_table"))
    cv.add_sign(acx + 2, 75, acz + 7, ["=== 星辉炼金塔 ===", "炼金师 · 塞勒涅", "", ""], facing="south")

    # 4.「金杯龙翼」2-Story Adventurer Tavern (X=46..70, Z=8..28, floor Y=75, opens West)
    _build_house_shell(
        cv, 46, 8, 70, 28, 75, 5,
        wall_mat="minecraft:white_terracotta", corner_mat="minecraft:dark_oak_log",
        roof_stair="minecraft:dark_oak_stairs", roof_plank="minecraft:dark_oak_planks",
        door_side="west", ridge_axis="z", two_story=True, chimney=True,
    )
    # Interior bar counter & dining tables
    cv.fill(54, 75, 22, 62, 75, 22, cv.sid("minecraft:spruce_slab", type="top"))
    cv.add_barrel(56, 75, 25, facing="north")
    cv.add_barrel(58, 75, 25, facing="north")
    cv.add_barrel(60, 75, 25, facing="north")
    cv.add_furnace(66, 75, 25, kind="smoker", facing="west", lit=True)
    # Clear space around Keeper (58,75,19) and Bard (53,75,14)
    cv.fill(52, 75, 13, 60, 77, 21, cv.sid("minecraft:air"))
    cv.add_sign(45, 75, 18, ["=== 金杯龙翼 ===", "冒险者酒馆", "老板 · 汉克", ""], facing="west")

    # 5. Heracles Grand Archive / Library (X=52..76, Z=-32..-10, floor Y=75, opens West)
    _build_house_shell(
        cv, 52, -32, 76, -10, 75, 5,
        wall_mat="minecraft:calcite", corner_mat="minecraft:quartz_pillar",
        roof_stair="minecraft:dark_prismarine_stairs", roof_plank="minecraft:dark_prismarine",
        door_side="west", ridge_axis="x", two_story=True, chimney=False, floor_mat="minecraft:polished_diorite",
    )
    # Bookshelves along interior North/South/East walls
    for x in range(55, 74):
        cv.fill(x, 75, -30, x, 78, -30, cv.sid("minecraft:bookshelf"))
        cv.fill(x, 75, -12, x, 78, -12, cv.sid("minecraft:bookshelf"))
    for z in range(-28, -14):
        cv.fill(74, 75, z, 74, 78, z, cv.sid("minecraft:bookshelf"))
    cv.fill(62, 75, -21, 66, 77, -17, cv.sid("minecraft:air"))
    cv.set(64, 75, -22, cv.sid("minecraft:lectern", facing="south", has_book=True))
    cv.add_sign(51, 75, -21, ["=== 大档案馆 ===", "馆长 · 奥古斯都", "", ""], facing="west")

    # 6. 8 Varied Town Residences (West & East outer lanes — cleanly clear of Z=-4..+4 cross street!)
    houses = [
        (-108, -42, -94, -30, "minecraft:birch_planks", "minecraft:dark_oak_log", "minecraft:dark_oak_stairs", "minecraft:dark_oak_planks", "south", "z"),
        (-108, -24, -94, -12, "minecraft:white_terracotta", "minecraft:spruce_log", "minecraft:spruce_stairs", "minecraft:spruce_planks", "east", "x"),
        (-108, 12, -94, 24, "minecraft:calcite", "minecraft:oak_log", "minecraft:prismarine_brick_stairs", "minecraft:prismarine_bricks", "east", "x"),
        (-106, 30, -92, 42, "minecraft:light_gray_terracotta", "minecraft:spruce_log", "minecraft:nether_brick_stairs", "minecraft:crimson_planks", "north", "x"),
        (92, -42, 106, -30, "minecraft:white_terracotta", "minecraft:spruce_log", "minecraft:spruce_stairs", "minecraft:spruce_planks", "south", "z"),
        (92, -24, 106, -12, "minecraft:calcite", "minecraft:dark_oak_log", "minecraft:prismarine_brick_stairs", "minecraft:prismarine_bricks", "west", "x"),
        (92, 12, 106, 24, "minecraft:oak_planks", "minecraft:dark_oak_log", "minecraft:dark_oak_stairs", "minecraft:dark_oak_planks", "west", "x"),
        (86, 30, 100, 42, "minecraft:birch_planks", "minecraft:spruce_log", "minecraft:nether_brick_stairs", "minecraft:crimson_planks", "north", "x"),
    ]
    for x1, z1, x2, z2, wm, cm, rs, rp, dside, axis in houses:
        _build_house_shell(cv, x1, z1, x2, z2, 75, 4, wm, cm, rs, rp, dside, axis, two_story=False, chimney=True)


def build_south_valley_farms_and_riverfront(cv: VoxelCanvas) -> None:
    """SW 3-Tier Farmlands + Windmill + Barn + Pens & SE Waterwheel Mill + Dock + Greenhouse."""
    # ---- SW Farm: Farmhouse, Windmill, Hay Barn, Livestock Pens, Crop Terraces ----
    # Farmhouse (floor Y=69, surface 68)
    _build_house_shell(
        cv, -64, 58, -48, 69, 69, 4,
        wall_mat="minecraft:oak_planks", corner_mat="minecraft:oak_log",
        roof_stair="minecraft:spruce_stairs", roof_plank="minecraft:spruce_planks",
        door_side="south", ridge_axis="x", chimney=True,
    )
    # Windmill at (-40, 69, 72)
    wx, wz = -40, 72
    cv.foundation_rect(wx - 5, wz - 5, wx + 5, wz + 5, 68, cv.sid("minecraft:cobblestone"), 12)
    for y in range(69, 89):
        r = max(2.6, 4.6 - (y - 69) * 0.09)
        ir = int(math.ceil(r))
        for dx in range(-ir, ir + 1):
            for dz in range(-ir, ir + 1):
                d = math.hypot(dx, dz)
                if r - 1.1 <= d <= r + 0.1:
                    cv.set(wx + dx, y, wz + dz, cv.sid("minecraft:white_terracotta") if y > 73 else cv.sid("minecraft:cobblestone"))
    # Conical cap + 4 sails facing South
    for step in range(5):
        ry = 89 + step
        rr = 3.2 - step * 0.65
        for dx in range(-4, 5):
            for dz in range(-4, 5):
                if math.hypot(dx, dz) <= rr:
                    cv.set(wx + dx, ry, wz + dz, cv.sid("minecraft:spruce_planks"))
    hub_y, hub_z = 85, wz + 4
    cv.set(wx, hub_y, hub_z, cv.sid("minecraft:oak_log", axis="z"))
    for ang_deg in (20, 110, 200, 290):
        ang = math.radians(ang_deg)
        for s in range(1, 11):
            sx = int(round(wx + math.cos(ang) * s))
            sy = int(round(hub_y + math.sin(ang) * s))
            cv.set(sx, sy, hub_z + 1, cv.sid("minecraft:spruce_fence"))
            if s >= 3:
                px = int(round(sx - math.sin(ang) * 1.4))
                py = int(round(sy + math.cos(ang) * 1.4))
                cv.set(px, py, hub_z + 1, cv.sid("minecraft:white_wool"))

    # Hay Barn (-104..-88, 58..72, floor Y=69)
    _build_house_shell(
        cv, -104, 58, -88, 72, 69, 6,
        wall_mat="minecraft:spruce_planks", corner_mat="minecraft:dark_oak_log",
        roof_stair="minecraft:dark_oak_stairs", roof_plank="minecraft:dark_oak_planks",
        door_side="east", ridge_axis="x", chimney=False,
    )
    cv.fill(-102, 69, 60, -98, 71, 64, cv.sid("minecraft:hay_block", axis="y"))

    # Livestock Pens (-104..-76, 76..92, floor Y=69) with cobblestone path between pens
    for x in range(-104, -75):
        for z in range(76, 93):
            cv.fill_foundation_down(x, 68, z, cv.sid("minecraft:grass_block"), 10)
            cv.fill(x, 69, z, x, 73, z, cv.sid("minecraft:air"))
            if x in (-104, -90, -76) or z in (76, 92):
                cv.set(x, 69, z, cv.sid("minecraft:oak_fence"))
    cv.set(-76, 69, 84, cv.sid("minecraft:oak_fence_gate", facing="east"))
    cv.set(-90, 69, 84, cv.sid("minecraft:oak_fence_gate", facing="east"))
    # Ensure Farmwife (玛莎婶 at -84, 69, 84) stands on clean dry grass inside pen walkway
    for x in range(-86, -81):
        for z in range(82, 87):
            cv.set(x, 68, z, cv.sid("minecraft:cobblestone"))
    # Crop terraces
    def paint_crop_patch(x1: int, z1: int, x2: int, z2: int, y_top: int, crop_name: str) -> None:
        farm_id = cv.sid("minecraft:farmland", moisture=7)
        crop_id = cv.sid(f"minecraft:{crop_name}", age=7 if crop_name != "beetroots" else 3)
        water_id = cv.sid("minecraft:water", level=0)
        for x in range(x1, x2 + 1):
            for z in range(z1, z2 + 1):
                if abs(z - river_z(x)) < 6.5:
                    continue
                cv.fill_foundation_down(x, y_top - 1, z, cv.sid("minecraft:dirt"), 8)
                if (x - x1) % 5 == 2 and (z - z1) % 5 == 2:
                    cv.set(x, y_top, z, water_id)
                else:
                    cv.set(x, y_top, z, farm_id)
                    cv.set(x, y_top + 1, z, crop_id)

    paint_crop_patch(-72, 72, -62, 86, 68, "wheat")
    paint_crop_patch(-57, 72, -47, 86, 68, "carrots")
    paint_crop_patch(-104, 94, -64, 99, 66, "potatoes")
    # Cobblestone standing pad for Elder Farmer (-60, 69, 78)
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            cv.fill_foundation_down(-60 + dx, 68, 78 + dz, cv.sid("minecraft:cobblestone"), 8)
            cv.fill(-60 + dx, 69, 78 + dz, -60 + dx, 73, 78 + dz, cv.sid("minecraft:air"))

    # ---- SE Riverfront: Waterwheel Mill, Wooden Pier/Dock, Fisherman Cottage, Herb Greenhouse ----
    # Waterwheel Mill (X=46..66, Z=80..94, floor Y=65 -> surface 64, door opens cleanly onto Z=78 road)
    _build_house_shell(
        cv, 46, 80, 66, 94, 65, 5,
        wall_mat="minecraft:cobblestone", corner_mat="minecraft:spruce_log",
        roof_stair="minecraft:spruce_stairs", roof_plank="minecraft:spruce_planks",
        door_side="north", ridge_axis="x", chimney=True, floor_mat="minecraft:cobblestone",
    )
    # Giant Rotating Waterwheel on South riverbank wall facing river!
    wcx, wcy, wcz = 56, 66, 96
    for dy in range(-5, 6):
        for dx in range(-5, 6):
            d = math.hypot(dx, dy)
            if 3.8 <= d <= 5.1:
                cv.set(wcx + dx, wcy + dy, wcz, cv.sid("minecraft:dark_oak_planks"))
            elif (dx == 0 or dy == 0) and d < 4.0:
                cv.set(wcx + dx, wcy + dy, wcz, cv.sid("minecraft:spruce_fence"))
    cv.set(wcx, wcy, wcz, cv.sid("minecraft:oak_log", axis="z"))
    # Clear space in front of Miller (56, 65, 77)
    cv.fill(53, 64, 75, 59, 64, 79, cv.sid("minecraft:cobblestone"))
    cv.fill(53, 65, 75, 59, 69, 79, cv.sid("minecraft:air"))

    # Fisherman Cottage (X=76..88, Z=76..86, floor Y=65) + Wooden Pier jutting over river
    _build_house_shell(
        cv, 76, 76, 88, 86, 65, 4,
        wall_mat="minecraft:spruce_planks", corner_mat="minecraft:oak_log",
        roof_stair="minecraft:prismarine_brick_stairs", roof_plank="minecraft:prismarine_bricks",
        door_side="south", ridge_axis="x", chimney=True,
    )
    # Wooden Pier X=80..84, Z=87..101 at Y_top=64 (walk 65)
    for z in range(87, 102):
        for x in range(80, 85):
            cv.set(x, 64, z, cv.sid("minecraft:spruce_planks"))
            cv.fill(x, 65, z, x, 69, z, cv.sid("minecraft:air"))
            if x in (80, 84) and z % 4 == 0:
                cv.fill_foundation_down(x, 64, z, cv.sid("minecraft:oak_log", axis="y"), 8)
                cv.set(x, 65, z, cv.sid("minecraft:oak_fence"))
    cv.set(80, 66, 100, cv.sid("minecraft:lantern", hanging=False))
    cv.set(84, 66, 100, cv.sid("minecraft:lantern", hanging=False))

    # Herb Glass Greenhouse (X=94..108, Z=62..76, floor Y=65)
    cv.foundation_rect(94, 62, 108, 76, 64, cv.sid("minecraft:stone_bricks"), 10)
    cv.fill(94, 65, 62, 108, 72, 76, cv.sid("minecraft:air"))
    for y in range(65, 71):
        for x in range(94, 109):
            for z in range(62, 77):
                if x in (94, 108) or z in (62, 76):
                    cv.set(x, y, z, cv.sid("minecraft:oak_log", axis="y") if (x in (94, 108) and z in (62, 76)) else cv.sid("minecraft:glass"))
    cv.fill(94, 71, 62, 108, 71, 76, cv.sid("minecraft:glass"))
    cv.add_door(101, 65, 76, wood="oak", facing="north")
    for x in (97, 105):
        for z in range(65, 74):
            cv.set(x, 64, z, cv.sid("minecraft:podzol"))
            cv.set(x, 65, z, cv.sid("minecraft:azure_bluet") if (z & 1) else cv.sid("minecraft:blue_orchid"))


def build_story_locations(cv: VoxelCanvas, rng: random.Random) -> None:
    """Dedicated 4-Act Main Story landmarks: Hero's Home, Clinic, Pig Farm, Crystal Cave, Wild Lake, Forest Crash."""
    # 1. Hero's Home (X=-38..-26, Z=14..26, Y=75) — East front door + West stealth back door!
    _build_house_shell(
        cv, -38, 14, -26, 26, 75, 4,
        wall_mat="minecraft:white_terracotta", corner_mat="minecraft:oak_log",
        roof_stair="minecraft:spruce_stairs", roof_plank="minecraft:spruce_planks",
        door_side="east", ridge_axis="z", chimney=True, floor_mat="minecraft:oak_planks",
    )
    # West stealth back door opening cleanly toward West lane (X=-45)
    cv.add_door(-38, 75, 20, wood="spruce", facing="east")
    cv.fill(-42, 74, 19, -39, 74, 21, cv.sid("minecraft:cobblestone"))
    cv.fill(-42, 75, 19, -39, 78, 21, cv.sid("minecraft:air"))
    # Clear space around parents (-30,75,20), (-32,75,22) & dragon sickbed (-35,75,17)
    cv.fill(-36, 75, 16, -28, 77, 24, cv.sid("minecraft:air"))
    cv.add_bed(-35, 75, 16, color="white", facing="north")  # Reserved sickbed for wounded Dragon-Girl
    cv.add_bed(-29, 75, 16, color="yellow", facing="north")
    cv.add_sign(-25, 75, 20, ["=== 主角之家 ===", "亚瑟 & 克拉拉", "西侧有隐蔽后门", ""], facing="east")

    # 2. Town Clinic「曙光医馆」(X=26..36, Z=14..26, Y=75, faces West toward plaza)
    _build_house_shell(
        cv, 26, 14, 36, 26, 75, 4,
        wall_mat="minecraft:calcite", corner_mat="minecraft:stripped_birch_log",
        roof_stair="minecraft:prismarine_brick_stairs", roof_plank="minecraft:prismarine_bricks",
        door_side="west", ridge_axis="z", chimney=False, floor_mat="minecraft:polished_diorite",
    )
    cv.fill(28, 75, 16, 34, 77, 24, cv.sid("minecraft:air"))
    cv.add_bed(34, 75, 17, color="light_blue", facing="east")
    cv.add_bed(34, 75, 23, color="light_blue", facing="east")
    cv.set(29, 75, 24, cv.sid("minecraft:water_cauldron", level=3))
    cv.set(31, 75, 24, cv.sid("minecraft:brewing_stand"))
    cv.add_sign(25, 75, 20, ["=== 曙光医馆 ===", "村医 · 梅琳达", "", ""], facing="west")

    # 3. Pig Farm「老周养猪场」(X=-44..-26, Z=82..94, floor Y=69)
    for x in range(-44, -25):
        for z in range(82, 95):
            cv.fill_foundation_down(x, 68, z, cv.sid("minecraft:coarse_dirt") if ((x + z) & 2) else cv.sid("minecraft:mud"), 10)
            cv.fill(x, 69, z, x, 73, z, cv.sid("minecraft:air"))
            if x in (-44, -26) or z in (82, 94):
                cv.set(x, 69, z, cv.sid("minecraft:oak_fence"))
    cv.set(-34, 69, 82, cv.sid("minecraft:oak_fence_gate", facing="south"))
    cv.set(-39, 69, 88, cv.sid("minecraft:hay_block", axis="y"))
    cv.set(-30, 69, 88, cv.sid("minecraft:water_cauldron", level=3))
    # Ensure Pig Farmer (-34, 69, 80) stands on clean cobblestone pad just outside gate
    for dx in range(-2, 3):
        for dz in range(-1, 2):
            cv.fill_foundation_down(-34 + dx, 68, 80 + dz, cv.sid("minecraft:cobblestone"), 10)
            cv.fill(-34 + dx, 69, 80 + dz, -34 + dx, 73, 80 + dz, cv.sid("minecraft:air"))
    cv.add_sign(-36, 69, 81, ["=== 老周养猪场 ===", "养猪的 · 老周", "", ""], facing="north")
    for i, (px, pz) in enumerate([(-40, 85), (-37, 90), (-32, 86), (-29, 91), (-35, 92)]):
        cv.add_entity(px + 0.5, 69.0, pz + 0.5, build_animal_tag("minecraft:pig", px + 0.5, 69.0, pz + 0.5, float(i * 60), f"story_pig_{i}"))

    # 4. Corrupted Crystal Cave carved beneath North Acropolis cliff (keeps Y=80..84 SOLID under Y=85 terrace!)
    # Entrance ramp from Y=75 (Z=-47) down to Y=72 (Z=-51)
    for i in range(5):
        zz = -47 - i
        floor_y = 75 - i
        for xx in range(-34, -29):
            cv.fill(xx, floor_y, zz, xx, 78, zz, cv.sid("minecraft:air"))
            cv.set(xx, floor_y - 1, zz, cv.sid("minecraft:deepslate_bricks"))
    # Main underground chamber X=-39..-26, Z=-50..-66, Y=72..78
    for x in range(-39, -25):
        for z in range(-66, -49):
            for y in range(72, 79):
                cv.set(x, y, z, cv.sid("minecraft:air"))
            cv.set(x, 71, z, cv.sid("minecraft:cobbled_deepslate") if ((x + z) & 3) else cv.sid("minecraft:sculk"))
            cv.set(x, 79, z, cv.sid("minecraft:deepslate"))
            if x in (-39, -26) or z == -66:
                cv.fill(x, 72, z, x, 78, z, cv.sid("minecraft:deepslate"))
    # Glowing Eroded Crystal Cluster Altar at (-32, 72, -63)
    cv.fill(-34, 71, -64, -30, 71, -61, cv.sid("minecraft:crying_obsidian"))
    cv.set(-32, 72, -63, cv.sid("minecraft:amethyst_block"))
    cv.set(-32, 73, -63, cv.sid("minecraft:amethyst_cluster", facing="up"))
    for dx, dz in [(-2, 0), (2, 0), (0, 2), (-1, -1), (1, -1)]:
        cv.set(-32 + dx, 72, -63 + dz, cv.sid("minecraft:budding_amethyst") if dz <= 0 else cv.sid("minecraft:amethyst_block"))
        cv.set(-32 + dx, 73, -63 + dz, cv.sid("minecraft:soul_lantern", hanging=False))
    # Clear stone arch framing entrance at Z=-46
    for y in range(75, 80):
        cv.set(-35, y, -46, cv.sid("minecraft:deepslate_bricks"))
        cv.set(-29, y, -46, cv.sid("minecraft:deepslate_bricks"))
    cv.fill(-35, 80, -46, -29, 80, -46, cv.sid("minecraft:deepslate_bricks"))
    cv.set(-32, 79, -46, cv.sid("minecraft:soul_lantern", hanging=True))
    cv.add_sign(-35, 75, -45, ["⚠ 侵蚀洞穴", "异常晶石源头", "【第二幕】", ""], facing="south")

    # 5. Wild Lake outside South Gate (X=-58..-34, Z=134..152, water Y=62, herb patch at -46,65,146)
    lcx, lcz = -46, 143
    for x in range(-60, -32):
        for z in range(132, 154):
            d = math.hypot((x - lcx) / 11.5, (z - lcz) / 8.0)
            if d < 0.85:
                cv.fill(x, 60, z, x, 62, z, cv.sid("minecraft:water", level=0))
                cv.set(x, 59, z, cv.sid("minecraft:sand"))
                cv.fill(x, 63, z, x, 68, z, cv.sid("minecraft:air"))
            elif d < 1.1:
                cv.set(x, 64, z, cv.sid("minecraft:sand") if ((x + z) & 1) else cv.sid("minecraft:grass_block"))
                cv.fill(x, 65, z, x, 68, z, cv.sid("minecraft:air"))
    # Herb patch island at (-46, 64..65, 146)
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            cv.fill_foundation_down(-46 + dx, 64, 146 + dz, cv.sid("minecraft:moss_block"), 6)
            cv.set(-46 + dx, 65, 146 + dz, cv.sid("minecraft:blue_orchid") if (dx + dz) % 2 == 0 else cv.sid("minecraft:air"))
    cv.add_sign(-44, 65, 144, ["疗猪草药丛", "【第一幕 4/5】", "", ""], facing="north")

    # 6. Forest Crash Site (X=-92..-72, Z=134..152, charred crater at -82, 64, 143)
    fcx, fcz = -82, 143
    for x in range(-94, -70):
        for z in range(132, 154):
            d = math.hypot(x - fcx, z - fcz)
            if d < 4.5:
                cv.set(x, 63, z, cv.sid("minecraft:blackstone") if d > 2.2 else cv.sid("minecraft:crying_obsidian"))
                cv.fill(x, 64, z, x, 72, z, cv.sid("minecraft:air"))
            elif d < 7.0:
                cv.set(x, 63, z, cv.sid("minecraft:coarse_dirt") if rng.random() < 0.7 else cv.sid("minecraft:soul_soil"))
                cv.fill(x, 64, z, x, 72, z, cv.sid("minecraft:air"))
    # Dense handcrafted trees encircling crash site
    for ang_deg in range(0, 360, 40):
        ang = math.radians(ang_deg)
        tx = int(round(fcx + math.cos(ang) * 10.5))
        tz = int(round(fcz + math.sin(ang) * 9.5))
        if cv.in_bounds(tx, 64, tz):
            ty = cv.surface_y(tx, tz) + 1
            cv.place_custom_tree(tx, ty, tz, rng.choice(["dark_oak", "oak", "cypress"]), rng, scale=1.05)


def scatter_handcrafted_trees(cv: VoxelCanvas, rng: random.Random) -> None:
    """Place ~65 handcrafted multi-species trees avoiding roads, buildings, river & NPCs."""
    # Sacred Cherry Trees framing North Acropolis & Sanctuary
    cherry_spots = [
        (-36, -68), (-32, -82), (-30, -104), (-34, -118),
        (36, -68), (32, -82), (30, -104), (34, -118),
        (-20, -54), (20, -54), (-22, -46), (22, -46),
    ]
    for tx, tz in cherry_spots:
        ty = cv.surface_y(tx, tz) + 1
        cv.place_custom_tree(tx, ty, tz, "cherry", rng, scale=rng.uniform(0.95, 1.25))

    # Cypress trees framing cliff flanks & south gate approach
    cypress_spots = [
        (-16, 134), (16, 134), (-26, 120), (26, 120),
        (-16, 114), (16, 114), (-16, 62), (16, 62),
        (-114, -48), (-110, -64), (114, -48), (110, -64),
        (-114, 52), (114, 52), (-24, -124), (24, -124),
        (-96, -112), (96, -112),
    ]
    for tx, tz in cypress_spots:
        if abs(tz - river_z(tx)) < 7.0:
            continue
        ty = cv.surface_y(tx, tz) + 1
        cv.place_custom_tree(tx, ty, tz, "cypress", rng, scale=rng.uniform(0.9, 1.3))

    # Natural Oak / Birch / Dark Oak groves around valley & outer town edges
    placed = 0
    for _ in range(280):
        if placed >= 38:
            break
        tx = rng.randint(-120, 120)
        tz = rng.randint(-116, 118)
        # Skip roads, river, core structures, plaza, farms
        if abs(tx) < 18:
            continue
        if abs(tz) < 12:
            continue
        if abs(tz - river_z(tx)) < 8.5:
            continue
        if -112 <= tx <= -24 and -48 <= tz <= 44:
            continue
        if 24 <= tx <= 112 and -48 <= tz <= 44:
            continue
        if -44 <= tx <= -22 and 12 <= tz <= 30:  # Hero's Home
            continue
        if 22 <= tx <= 40 and 12 <= tz <= 30:  # Clinic
            continue
        if -48 <= tx <= -24 and 76 <= tz <= 98:  # Pig Farm
            continue
        if -38 <= tx <= -26 and -68 <= tz <= -42:  # Cave mouth
            continue
        if -110 <= tx <= -32 and 54 <= tz <= 104:
            continue
        if 40 <= tx <= 112 and 58 <= tz <= 102:
            continue
        if -94 <= tx <= 96 and -116 <= tz <= -56:
            continue
        if math.hypot(tx, tz) > 118:
            continue
        ty = cv.surface_y(tx, tz) + 1
        if cv.get_name(tx, ty - 1, tz) not in ("minecraft:grass_block", "minecraft:coarse_dirt"):
            continue
        species = rng.choice(["oak", "oak", "birch", "dark_oak"])
        cv.place_custom_tree(tx, ty, tz, species, rng, scale=rng.uniform(0.85, 1.2))
        placed += 1


def place_and_verify_npcs(cv: VoxelCanvas) -> list[tuple[str, int, int, int, str]]:
    """Place Dragon-Girl + 14 CustomNPCs, snapping cleanly to solid walkable floor."""
    report = []
    for spec in TOWN_NPCS:
        x, y, z = spec.x, spec.y, spec.z
        # Ensure solid stone pad directly under NPC if needed (and clear 3 blocks above)
        if not cv.is_solid_for_standing(x, y - 1, z):
            # Search ±3 vertically for solid ground
            found = None
            for dy in (0, -1, 1, -2, 2, -3, 3):
                yy = y + dy
                if cv.is_solid_for_standing(x, yy - 1, z) and cv.is_clear_for_body(x, yy, z):
                    found = yy
                    break
            if found is not None:
                y = found
            else:
                cv.fill_foundation_down(x, y - 1, z, cv.sid("minecraft:cobblestone"), 12)
        # Guarantee headroom (no suffocation!)
        for dy in range(0, 3):
            if not cv.is_clear_for_body(x, y + dy, z):
                cv.set(x, y + dy, z, cv.sid("minecraft:air"))
        # Update spec coordinates copy for NBT
        from dataclasses import replace
        snapped = replace(spec, y=y)
        cv.add_entity(x + 0.5, float(y), z + 0.5, build_npc_entity_tag(snapped))
        status = "OK" if (cv.is_solid_for_standing(x, y - 1, z) and cv.is_clear_for_body(x, y, z) and cv.is_clear_for_body(x, y + 1, z)) else "WARN"
        report.append((spec.name, x, y, z, status))

    # Ambient farm animals in SW pens (cows, sheep, chickens)
    animals = [
        ("minecraft:cow", -98.5, 69.0, 80.5), ("minecraft:cow", -95.5, 69.0, 86.5),
        ("minecraft:sheep", -93.5, 69.0, 79.5), ("minecraft:sheep", -101.5, 69.0, 89.5),
        ("minecraft:chicken", -81.5, 69.0, 80.5), ("minecraft:chicken", -79.5, 69.0, 88.5),
        ("minecraft:chicken", -86.5, 69.0, 89.5),
        ("minecraft:iron_golem", 8.5, 65.0, 120.5), ("minecraft:iron_golem", -8.5, 75.0, 32.5),
    ]
    for i, (eid, ax, ay, az) in enumerate(animals):
        cv.add_entity(ax, ay, az, build_animal_tag(eid, ax, ay, az, float((i * 47) % 360), f"animal_{i}"))
    return report


def _block_color(name: str) -> tuple[int, int, int]:
    if "water" in name: return (58, 124, 198)
    if "lava" in name: return (240, 110, 30)
    if "grass_block" in name: return (106, 152, 72)
    if "coarse_dirt" in name or "dirt" in name or "farmland" in name: return (136, 98, 66)
    if "sand" in name: return (218, 204, 152)
    if "cherry_leaves" in name: return (240, 168, 194)
    if "spruce_leaves" in name: return (58, 88, 56)
    if "birch_leaves" in name: return (128, 162, 82)
    if "leaves" in name: return (74, 122, 54)
    if "nether_brick" in name or "crimson" in name or "red_wool" in name or "red_carpet" in name: return (158, 52, 58)
    if "gold" in name: return (236, 198, 64)
    if "calcite" in name or "quartz" in name or "diorite" in name: return (226, 224, 218)
    if "dark_prismarine" in name or "prismarine" in name: return (62, 138, 134)
    if "blackstone" in name or "deepslate" in name: return (66, 66, 74)
    if "stone" in name or "cobblestone" in name or "andesite" in name or "gravel" in name: return (148, 148, 152)
    if "dark_oak" in name or "spruce" in name: return (102, 72, 46)
    if "oak" in name or "birch" in name or "hay" in name: return (178, 142, 88)
    if "wheat" in name: return (208, 186, 82)
    if "carrot" in name: return (222, 128, 44)
    if "potato" in name: return (154, 178, 72)
    if "glass" in name or "sea_lantern" in name: return (166, 222, 232)
    if "terracotta" in name: return (202, 182, 166)
    if "yellow_wool" in name: return (232, 200, 62)
    if "cyan_wool" in name: return (58, 168, 178)
    if "green_wool" in name: return (84, 146, 64)
    if "white_wool" in name: return (238, 238, 238)
    return (160, 160, 160)


def render_topdown_preview(cv: VoxelCanvas, out_path: str) -> None:
    """Render an annotated 1280x1280 top-down shaded map of the 300x300 town."""
    w, h = cv.sx, cv.sz
    surf = np.zeros((h, w), dtype=np.int32)
    col_rgb = np.zeros((h, w, 3), dtype=np.uint8)
    lut = np.array([_block_color(nm) for nm, _ in cv.id_to_state], dtype=np.uint8)

    non_air = cv.blocks != cv.air_id
    has_any = non_air.any(axis=0)
    top_y = np.where(has_any, cv.sy - 1 - non_air[::-1].argmax(axis=0), 0)
    zi, xi = np.indices((h, w))
    top_id = cv.blocks[top_y, zi, xi]
    col_rgb = lut[top_id].astype(np.float32)

    # Subtle NW hillshade for instant elevation readability
    dy_x = np.diff(top_y, axis=1, prepend=top_y[:, :1])
    dy_z = np.diff(top_y, axis=0, prepend=top_y[:1, :])
    shade = np.clip(1.0 - (dy_x * 0.08 + dy_z * 0.08) + (top_y - 68) * 0.008, 0.58, 1.28)
    col_rgb = np.clip(col_rgb * shade[:, :, None], 0, 255).astype(np.uint8)

    img = Image.fromarray(col_rgb, mode="RGB").resize((w * 4, h * 4), Image.Resampling.NEAREST)
    draw = ImageDraw.Draw(img)
    try:
        font = ImageFont.truetype(r"C:\Windows\Fonts\msyh.ttc", 22)
        font_sm = ImageFont.truetype(r"C:\Windows\Fonts\msyh.ttc", 16)
    except Exception:
        font = ImageFont.load_default()
        font_sm = font

    def to_px(wx: int, wz: int) -> tuple[int, int]:
        return (wx - cv.min_x) * 4, (wz - cv.min_z) * 4

    # Label major districts & NPCs
    labels = [
        (0, -94, "★ 圣裔守望者圣殿", (255, 220, 70)),
        (-65, -88, "十二试炼圣廊", (140, 240, 255)),
        (67, -88, "圣卫演武场", (255, 160, 140)),
        (0, 26, "曙光喷泉广场", (255, 255, 255)),
        (-63, 18, "铁匠坊", (255, 185, 110)),
        (-32, 20, "主角之家", (255, 230, 140)),
        (31, 20, "曙光医馆", (150, 255, 200)),
        (-34, 86, "老周养猪场", (255, 185, 195)),
        (-32, -55, "侵蚀洞穴(地下)", (200, 130, 255)),
        (-46, 144, "野湖采药点", (120, 225, 255)),
        (-82, 143, "林中守望者坠落点", (255, 110, 110)),
        (-72, -20, "木工坊", (220, 190, 140)),
        (-28, -27, "星辉炼金塔", (210, 160, 255)),
        (58, 18, "金杯龙翼酒馆", (255, 220, 140)),
        (64, -20, "大档案馆", (160, 230, 255)),
        (-86, 78, "梯田农庄/风车/牧场", (235, 225, 130)),
        (56, 86, "水车磨坊", (180, 225, 255)),
        (92, 82, "渔夫码头/温室", (160, 245, 220)),
        (0, 126, "南凯旋门 (出生点)", (255, 245, 180)),
    ]
    for wx, wz, text, color in labels:
        px, py = to_px(wx, wz)
        draw.rectangle([px - 6, py - 6, px + 6, py + 6], fill=color, outline=(20, 20, 20))
        draw.text((px + 10, py - 12), text, fill=(0, 0, 0), font=font)
        draw.text((px + 9, py - 13), text, fill=color, font=font)

    # Mark each NPC dot
    for spec in TOWN_NPCS:
        px, py = to_px(spec.x, spec.z)
        dot_c = (255, 60, 80) if spec.is_dragon_girl else (255, 255, 0)
        draw.ellipse([px - 5, py - 5, px + 5, py + 5], fill=dot_c, outline=(0, 0, 0))

    draw.text((20, 16), "赫拉圣城 · 曙光试炼镇 (300×300 | X:-150..+150, Z:-150..+150)", fill=(255, 255, 255), font=font)
    draw.text((20, 48), "北↑ 圣殿高台 | 中：工坊/酒馆/广场/住宅 | 南↓ 星光溪/梯田/水车", fill=(220, 220, 220), font=font_sm)
    img.save(out_path)


def write_town_guide(report: list[tuple[str, int, int, int, str]]) -> None:
    lines = [
        "# 赫拉圣城 · 曙光试炼镇（300×300 起始村庄）",
        "",
        f"- **存档目录**：`{SAVE_DIR}`",
        "- **出生点**：`(0, 65, 134)`（南凯旋门外，正对石拱桥、白石大道与北山圣裔守望者圣殿）",
        "- **推荐打开方式**：`python a:\\MC\\launch_twelvetrials.py` → 单人游戏 → **赫拉圣城 · 起始试炼镇**",
        "",
        "## 15 位常驻角色坐标表",
        "",
        "| 角色 | 称号 / 职责 | 实体类型 | 坐标 (X, Y, Z) | CustomNPCs 对话 ID | 地面校验 |",
        "| --- | --- | --- | --- | --- | --- |",
    ]
    for spec, (_, _, y, _, status) in zip(TOWN_NPCS, report):
        etype = "`twelvetrials:trial_sentinel`" if spec.is_dragon_girl else "`customnpcs:customnpc`"
        did = "模组内置三波试炼" if spec.is_dragon_girl else f"`StartVillage / {spec.dialog_id}`"
        lines.append(f"| **{spec.name}** | {spec.title}（{spec.role_tag}） | {etype} | `({spec.x}, {y}, {spec.z})` | {did} | {status} |")
    lines.append("")
    lines.append("## 后续任务线扩展指南")
    lines.append("- 在游戏内切换创造模式取出 **NPC Wand（NPC 魔杖）**，右键任意 CustomNPC 即可可视化修改对话树、任务、阵营、商店（Trader）、皮肤与站位。")
    lines.append("- 也可直接编辑存档 `customnpcs/dialogs/StartVillage/301..314.json` 和 `customnpcs/quests/StartVillage/301..303.json`。")
    with open(OUT_GUIDE, "w", encoding="utf-8") as f:
        f.write("\n".join(lines))


def update_level_dat(save_dir: str) -> None:
    root_name, root = read_nbt_gzip(REF_LEVEL_DAT)
    data = root.value["Data"].value
    data["LevelName"] = String("赫拉圣城 · 起始试炼镇")
    data["SpawnX"] = Int(0)
    data["SpawnY"] = Int(65)
    data["SpawnZ"] = Int(134)
    data["SpawnAngle"] = Float(180.0)
    data["GameType"] = Int(0)
    data["allowCommands"] = Byte(1)
    data["DayTime"] = Long(2000)
    data["Time"] = Long(2000)
    data["raining"] = Byte(0)
    data["thundering"] = Byte(0)
    data["Difficulty"] = Byte(2)
    data.pop("Player", None)
    write_nbt_gzip(os.path.join(save_dir, "level.dat"), root, root_name)


def main() -> None:
    t0 = time.time()
    rng = random.Random(20261226)
    cv = VoxelCanvas(min_x=-160, min_z=-160, sx=320, sz=320, sy=160)

    print("[1/6] Building 3-tier terrain & Starlight Brook...")
    build_terrain(cv, rng)
    print("[2/6] Building perimeter walls, 3 gates & 6 watchtowers...")
    build_walls_and_gates(cv)
    print("[3/6] Building grand avenue, stone arch bridge & stairs...")
    build_roads_and_bridge(cv)
    print("[4/6] Building North Acropolis Sanctuary, Colonnade & Arena...")
    build_acropolis_sanctuary(cv)
    print("[5/6] Building Mid-Town Plaza, Guilds, Houses & South Farms...")
    build_mid_town_plaza(cv)
    build_mid_town_buildings(cv)
    build_south_valley_farms_and_riverfront(cv)
    build_story_locations(cv, rng)
    scatter_handcrafted_trees(cv, rng)
    report = place_and_verify_npcs(cv)

    print("[6/6] Exporting save, level.dat, CustomNPCs data, story datapack & preview map...")
    if os.path.isdir(SAVE_DIR):
        shutil.rmtree(SAVE_DIR)
    os.makedirs(SAVE_DIR, exist_ok=True)
    n_chunks, n_ents = cv.export_world(SAVE_DIR)
    update_level_dat(SAVE_DIR)
    write_customnpcs_data(SAVE_DIR)
    write_story_datapack(SAVE_DIR)
    render_topdown_preview(cv, OUT_PREVIEW)
    write_town_guide(report)

    print(f"DONE in {time.time() - t0:.2f}s | chunks={n_chunks} | block_states={len(cv.id_to_state)} | entities={n_ents}")
    for row in report:
        print("  NPC:", row)


if __name__ == "__main__":
    main()
