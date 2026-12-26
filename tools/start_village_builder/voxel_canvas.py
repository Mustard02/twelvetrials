"""NumPy-backed 3D VoxelCanvas + Minecraft 1.20.1 architectural & terrain helpers."""
from __future__ import annotations

import math
import os
import random
from collections import defaultdict
from typing import Any

import numpy as np

from nbt_anvil import (
    Byte,
    Compound,
    Int,
    IntArray,
    List,
    Long,
    LongArray,
    String,
    TAG_COMPOUND,
    TAG_LIST,
    TAG_STRING,
    Tag,
    pack_heightmap,
    pack_palette_indices,
    write_region_dir,
)

# Non-solid / pass-through blocks excluded from MOTION_BLOCKING / solid checks
NON_BLOCKING_NAMES = {
    "minecraft:air",
    "minecraft:cave_air",
    "minecraft:void_air",
    "minecraft:short_grass",
    "minecraft:grass",
    "minecraft:tall_grass",
    "minecraft:fern",
    "minecraft:large_fern",
    "minecraft:dandelion",
    "minecraft:poppy",
    "minecraft:blue_orchid",
    "minecraft:allium",
    "minecraft:azure_bluet",
    "minecraft:red_tulip",
    "minecraft:orange_tulip",
    "minecraft:white_tulip",
    "minecraft:pink_tulip",
    "minecraft:oxeye_daisy",
    "minecraft:cornflower",
    "minecraft:lily_of_the_valley",
    "minecraft:rose_bush",
    "minecraft:lilac",
    "minecraft:peony",
    "minecraft:sunflower",
    "minecraft:pink_petals",
    "minecraft:torch",
    "minecraft:wall_torch",
    "minecraft:redstone_torch",
    "minecraft:wheat",
    "minecraft:carrots",
    "minecraft:potatoes",
    "minecraft:beetroots",
    "minecraft:sweet_berry_bush",
    "minecraft:vine",
    "minecraft:ladder",
    "minecraft:red_carpet",
    "minecraft:white_carpet",
    "minecraft:yellow_carpet",
    "minecraft:cyan_carpet",
    "minecraft:gray_carpet",
    "minecraft:light_gray_carpet",
    "minecraft:orange_carpet",
    "minecraft:purple_carpet",
    "minecraft:green_carpet",
    "minecraft:moss_carpet",
    "minecraft:flower_pot",
    "minecraft:potted_poppy",
    "minecraft:potted_dandelion",
    "minecraft:potted_oak_sapling",
    "minecraft:potted_cherry_sapling",
    "minecraft:potted_fern",
    "minecraft:potted_blue_orchid",
    "minecraft:potted_allium",
    "minecraft:potted_rose_bush",
    "minecraft:potted_bamboo",
    "minecraft:potted_azalea_bush",
    "minecraft:candle",
    "minecraft:white_candle",
    "minecraft:red_candle",
    "minecraft:yellow_candle",
    "minecraft:end_rod",
    "minecraft:chain",
    "minecraft:oak_sign",
    "minecraft:oak_wall_sign",
    "minecraft:spruce_wall_sign",
    "minecraft:dark_oak_wall_sign",
    "minecraft:red_banner",
    "minecraft:white_banner",
    "minecraft:yellow_banner",
    "minecraft:cyan_banner",
    "minecraft:red_wall_banner",
    "minecraft:white_wall_banner",
    "minecraft:yellow_wall_banner",
    "minecraft:cyan_wall_banner",
}


class VoxelCanvas:
    """Covers X in [min_x, min_x+sx-1], Z in [min_z, min_z+sz-1], Y in [0, sy-1].

    Below Y=0 is filled automatically with bedrock (Y=-64) and deepslate (Y=-63..-1) on export.
    """

    def __init__(self, min_x: int = -160, min_z: int = -160, sx: int = 320, sz: int = 320, sy: int = 160):
        assert min_x % 16 == 0 and min_z % 16 == 0 and sx % 16 == 0 and sz % 16 == 0
        self.min_x = min_x
        self.min_z = min_z
        self.sx = sx
        self.sz = sz
        self.sy = sy
        # Axis order: [y, z, x] so chunk slicing & section packing are contiguous!
        self.blocks = np.zeros((sy, sz, sx), dtype=np.uint16)
        self.state_to_id: dict[tuple[str, tuple[tuple[str, str], ...]], int] = {}
        self.id_to_state: list[tuple[str, tuple[tuple[str, str], ...]]] = []
        self.air_id = self.sid("minecraft:air")
        self.block_entities: list[tuple[int, int, int, Tag]] = []
        self.entities: list[tuple[float, float, float, Tag]] = []
        self._blocking_lut = np.zeros(1, dtype=bool)

    def sid(self, name: str, **props: Any) -> int:
        if ":" not in name:
            name = "minecraft:" + name
        key_props = tuple(sorted((k, str(v).lower() if isinstance(v, bool) else str(v)) for k, v in props.items()))
        key = (name, key_props)
        existing = self.state_to_id.get(key)
        if existing is not None:
            return existing
        idx = len(self.id_to_state)
        self.state_to_id[key] = idx
        self.id_to_state.append(key)
        return idx

    def in_bounds(self, x: int, y: int, z: int) -> bool:
        return (
            self.min_x <= x < self.min_x + self.sx
            and self.min_z <= z < self.min_z + self.sz
            and 0 <= y < self.sy
        )

    def set(self, x: int, y: int, z: int, state: int | str) -> None:
        if not self.in_bounds(x, y, z):
            return
        if isinstance(state, str):
            state = self.sid(state)
        self.blocks[y, z - self.min_z, x - self.min_x] = state

    def get_id(self, x: int, y: int, z: int) -> int:
        if not self.in_bounds(x, y, z):
            return self.air_id
        return int(self.blocks[y, z - self.min_z, x - self.min_x])

    def get_name(self, x: int, y: int, z: int) -> str:
        return self.id_to_state[self.get_id(x, y, z)][0]

    def is_solid_for_standing(self, x: int, y: int, z: int) -> bool:
        nm = self.get_name(x, y, z)
        return nm not in NON_BLOCKING_NAMES and nm not in ("minecraft:water", "minecraft:lava")

    def is_clear_for_body(self, x: int, y: int, z: int) -> bool:
        nm = self.get_name(x, y, z)
        return nm in NON_BLOCKING_NAMES and nm not in ("minecraft:water", "minecraft:lava")

    def fill(self, x1: int, y1: int, z1: int, x2: int, y2: int, z2: int, state: int | str) -> None:
        if isinstance(state, str):
            state = self.sid(state)
        ax1, ax2 = max(self.min_x, min(x1, x2)), min(self.min_x + self.sx - 1, max(x1, x2))
        az1, az2 = max(self.min_z, min(z1, z2)), min(self.min_z + self.sz - 1, max(z1, z2))
        ay1, ay2 = max(0, min(y1, y2)), min(self.sy - 1, max(y1, y2))
        if ax1 > ax2 or az1 > az2 or ay1 > ay2:
            return
        self.blocks[
            ay1 : ay2 + 1,
            az1 - self.min_z : az2 - self.min_z + 1,
            ax1 - self.min_x : ax2 - self.min_x + 1,
        ] = state

    def fill_foundation_down(self, x: int, y_top: int, z: int, state: int | str, max_depth: int = 30) -> None:
        if isinstance(state, str):
            state = self.sid(state)
        for dy in range(0, max_depth):
            yy = y_top - dy
            if yy < 1:
                break
            nm = self.get_name(x, yy, z)
            if dy > 0 and nm not in NON_BLOCKING_NAMES and nm not in ("minecraft:water", "minecraft:lava") and "leaves" not in nm:
                break
            self.set(x, yy, z, state)

    def foundation_rect(self, x1: int, z1: int, x2: int, z2: int, y_top: int, state: int | str, max_depth: int = 24) -> None:
        if isinstance(state, str):
            state = self.sid(state)
        for x in range(min(x1, x2), max(x1, x2) + 1):
            for z in range(min(z1, z2), max(z1, z2) + 1):
                self.fill_foundation_down(x, y_top, z, state, max_depth)

    def add_be(self, x: int, y: int, z: int, be_id: str, extra: dict[str, Tag] | None = None) -> None:
        d: dict[str, Tag] = {
            "id": String(be_id),
            "x": Int(x),
            "y": Int(y),
            "z": Int(z),
            "keepPacked": Byte(0),
        }
        if extra:
            d.update(extra)
        self.block_entities.append((x, y, z, Compound(d)))

    def add_sign(self, x: int, y: int, z: int, lines: list[str], facing: str = "south", wall: bool = False, wood: str = "oak") -> None:
        if wall:
            self.set(x, y, z, self.sid(f"minecraft:{wood}_wall_sign", facing=facing))
        else:
            rot_map = {"south": "0", "west": "4", "north": "8", "east": "12"}
            self.set(x, y, z, self.sid(f"minecraft:{wood}_sign", rotation=rot_map.get(facing, "0")))
        padded = (lines + ["", "", "", ""])[:4]
        import json
        msg_tags = [String(json.dumps({"text": line}, ensure_ascii=False)) for line in padded]
        self.add_be(x, y, z, "minecraft:sign", {
            "is_waxed": Byte(1),
            "front_text": Compound({
                "color": String("black"),
                "has_glowing_text": Byte(0),
                "messages": List(TAG_STRING, msg_tags),
            }),
            "back_text": Compound({
                "color": String("black"),
                "has_glowing_text": Byte(0),
                "messages": List(TAG_STRING, [String('{"text":""}')] * 4),
            }),
        })

    def add_door(self, x: int, y: int, z: int, wood: str = "spruce", facing: str = "north", hinge: str = "left") -> None:
        self.set(x, y, z, self.sid(f"minecraft:{wood}_door", facing=facing, half="lower", hinge=hinge, open="false", powered="false"))
        self.set(x, y + 1, z, self.sid(f"minecraft:{wood}_door", facing=facing, half="upper", hinge=hinge, open="false", powered="false"))

    def add_bed(self, x: int, y: int, z: int, color: str = "red", facing: str = "north") -> None:
        dx, dz = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}[facing]
        self.set(x, y, z, self.sid(f"minecraft:{color}_bed", facing=facing, part="foot", occupied="false"))
        self.set(x + dx, y, z + dz, self.sid(f"minecraft:{color}_bed", facing=facing, part="head", occupied="false"))

    def add_chest(self, x: int, y: int, z: int, facing: str = "north", items: list[tuple[int, str, int, dict | None]] | None = None) -> None:
        self.set(x, y, z, self.sid("minecraft:chest", facing=facing, type="single", waterlogged="false"))
        item_tags = []
        if items:
            for slot, item_id, count, tag_dict in items:
                entry = {"Slot": Byte(slot), "id": String(item_id), "Count": Byte(count)}
                if tag_dict:
                    entry["tag"] = Compound(tag_dict)
                item_tags.append(Compound(entry))
        self.add_be(x, y, z, "minecraft:chest", {"Items": List(TAG_COMPOUND, item_tags)})

    def add_barrel(self, x: int, y: int, z: int, facing: str = "up") -> None:
        self.set(x, y, z, self.sid("minecraft:barrel", facing=facing, open="false"))
        self.add_be(x, y, z, "minecraft:barrel", {"Items": List(TAG_COMPOUND, [])})

    def add_furnace(self, x: int, y: int, z: int, kind: str = "furnace", facing: str = "south", lit: bool = False) -> None:
        self.set(x, y, z, self.sid(f"minecraft:{kind}", facing=facing, lit=lit))
        self.add_be(x, y, z, f"minecraft:{kind}", {"Items": List(TAG_COMPOUND, [])})

    def add_entity(self, x: float, y: float, z: float, nbt_compound: Tag) -> None:
        self.entities.append((x, y, z, nbt_compound))

    def surface_y(self, x: int, z: int) -> int:
        if not (self.min_x <= x < self.min_x + self.sx and self.min_z <= z < self.min_z + self.sz):
            return 64
        col = self.blocks[:, z - self.min_z, x - self.min_x]
        nz = np.flatnonzero(col != self.air_id)
        return int(nz[-1]) if nz.size else 0

    # ---------- Architectural Helpers ----------

    def place_pitched_roof(
        self,
        x1: int, z1: int, x2: int, z2: int,
        base_y: int,
        ridge_axis: str,
        stair_name: str,
        plank_name: str,
        trim_stair_name: str | None = None,
        gable_wall_state: int | None = None,
        slab_name: str | None = None,
        overhang: int = 1,
    ) -> int:
        """Build a clean gabled roof with proper stair orientations and gable infill.

        Returns the peak Y level.
        """
        trim = trim_stair_name or stair_name
        ax1, ax2 = min(x1, x2), max(x1, x2)
        az1, az2 = min(z1, z2), max(z1, z2)

        if ridge_axis == "z":
            span = (ax2 - ax1) + 2 * overhang
            half = span // 2
            cx = (ax1 + ax2) / 2.0
            for step in range(half + 1):
                yy = base_y + step
                lx = ax1 - overhang + step
                rx = ax2 + overhang - step
                for z in range(az1 - overhang, az2 + overhang + 1):
                    is_edge = (z == az1 - overhang or z == az2 + overhang)
                    st_name = trim if is_edge else stair_name
                    if lx < rx:
                        self.set(lx, yy, z, self.sid(st_name, facing="east", half="bottom", shape="straight"))
                        self.set(rx, yy, z, self.sid(st_name, facing="west", half="bottom", shape="straight"))
                        # Eave underside solid trim at outer gable edges to eliminate floating feel
                        if step > 0 and not is_edge:
                            self.set(lx, yy - 1, z, self.sid(plank_name))
                            self.set(rx, yy - 1, z, self.sid(plank_name))
                        elif step > 0 and is_edge:
                            self.set(lx, yy - 1, z, self.sid(trim, facing="west", half="top", shape="straight"))
                            self.set(rx, yy - 1, z, self.sid(trim, facing="east", half="top", shape="straight"))
                    elif lx == rx:
                        cap = slab_name if slab_name else plank_name
                        self.set(lx, yy, z, self.sid(cap, type="bottom") if slab_name else self.sid(cap))
                # Gable infill on walls (z == az1 and z == az2)
                if gable_wall_state is not None and step > 0 and lx + 1 <= rx - 1:
                    for gx in range(lx + 1, rx):
                        self.set(gx, yy - 1, az1, gable_wall_state)
                        self.set(gx, yy - 1, az2, gable_wall_state)
                    if lx == rx:
                        self.set(lx, yy - 1, az1, gable_wall_state)
                        self.set(lx, yy - 1, az2, gable_wall_state)
            return base_y + half
        else:
            span = (az2 - az1) + 2 * overhang
            half = span // 2
            for step in range(half + 1):
                yy = base_y + step
                nz = az1 - overhang + step
                sz = az2 + overhang - step
                for x in range(ax1 - overhang, ax2 + overhang + 1):
                    is_edge = (x == ax1 - overhang or x == ax2 + overhang)
                    st_name = trim if is_edge else stair_name
                    if nz < sz:
                        self.set(x, yy, nz, self.sid(st_name, facing="south", half="bottom", shape="straight"))
                        self.set(x, yy, sz, self.sid(st_name, facing="north", half="bottom", shape="straight"))
                        if step > 0 and not is_edge:
                            self.set(x, yy - 1, nz, self.sid(plank_name))
                            self.set(x, yy - 1, sz, self.sid(plank_name))
                        elif step > 0 and is_edge:
                            self.set(x, yy - 1, nz, self.sid(trim, facing="north", half="top", shape="straight"))
                            self.set(x, yy - 1, sz, self.sid(trim, facing="south", half="top", shape="straight"))
                    elif nz == sz:
                        cap = slab_name if slab_name else plank_name
                        self.set(x, yy, nz, self.sid(cap, type="bottom") if slab_name else self.sid(cap))
                if gable_wall_state is not None and step > 0 and nz + 1 <= sz - 1:
                    for gz in range(nz + 1, sz):
                        self.set(ax1, yy - 1, gz, gable_wall_state)
                        self.set(ax2, yy - 1, gz, gable_wall_state)
                    if nz == sz:
                        self.set(ax1, yy - 1, nz, gable_wall_state)
                        self.set(ax2, yy - 1, nz, gable_wall_state)
            return base_y + half

    def place_custom_tree(
        self,
        x: int, y: int, z: int,
        species: str,
        rng: random.Random,
        scale: float = 1.0,
    ) -> None:
        """Handcrafted multi-species tree with root flares, bent trunk, branches, and persistent leaves."""
        if species == "oak":
            log_id = self.sid("minecraft:oak_log", axis="y")
            bark_id = self.sid("minecraft:oak_wood", axis="y")
            leaves = [self.sid("minecraft:oak_leaves", persistent=True, distance=1),
                      self.sid("minecraft:azalea_leaves", persistent=True, distance=1)]
            height = int(round(rng.randint(6, 9) * scale))
            canopy_r = 3.2 * scale
        elif species == "birch":
            log_id = self.sid("minecraft:birch_log", axis="y")
            bark_id = self.sid("minecraft:birch_wood", axis="y")
            leaves = [self.sid("minecraft:birch_leaves", persistent=True, distance=1),
                      self.sid("minecraft:oak_leaves", persistent=True, distance=1)]
            height = int(round(rng.randint(7, 10) * scale))
            canopy_r = 2.6 * scale
        elif species == "cherry":
            log_id = self.sid("minecraft:cherry_log", axis="y")
            bark_id = self.sid("minecraft:cherry_wood", axis="y")
            leaves = [self.sid("minecraft:cherry_leaves", persistent=True, distance=1),
                      self.sid("minecraft:pink_petals")]
            height = int(round(rng.randint(6, 9) * scale))
            canopy_r = 3.8 * scale
        elif species == "cypress":
            log_id = self.sid("minecraft:spruce_log", axis="y")
            bark_id = self.sid("minecraft:spruce_wood", axis="y")
            leaves = [self.sid("minecraft:spruce_leaves", persistent=True, distance=1),
                      self.sid("minecraft:dark_oak_leaves", persistent=True, distance=1)]
            height = int(round(rng.randint(10, 15) * scale))
            for dy in range(height):
                self.set(x, y + dy, z, log_id)
            for dy in range(2, height + 2):
                frac = dy / (height + 2)
                r = max(0.9, (1.0 - frac) * 2.4 * scale + (0.45 if dy % 2 == 0 else 0.0))
                ir = int(math.ceil(r))
                for dx in range(-ir, ir + 1):
                    for dz in range(-ir, ir + 1):
                        if dx == 0 and dz == 0 and dy < height:
                            continue
                        if math.hypot(dx, dz) <= r + rng.uniform(-0.25, 0.25):
                            self.set(x + dx, y + dy, z + dz, leaves[0] if rng.random() < 0.8 else leaves[1])
            self.set(x, y + height + 1, z, leaves[0])
            self.set(x, y + height + 2, z, leaves[0])
            return
        else:  # dark_oak / ancient
            log_id = self.sid("minecraft:dark_oak_log", axis="y")
            bark_id = self.sid("minecraft:dark_oak_wood", axis="y")
            leaves = [self.sid("minecraft:dark_oak_leaves", persistent=True, distance=1),
                      self.sid("minecraft:flowering_azalea_leaves", persistent=True, distance=1)]
            height = int(round(rng.randint(7, 10) * scale))
            canopy_r = 4.0 * scale

        # Root flares
        for dx, dz in [(1, 0), (-1, 0), (0, 1), (0, -1)]:
            if rng.random() < 0.75:
                self.fill_foundation_down(x + dx, y, z + dz, bark_id, 4)

        # Slightly curved trunk
        tx, tz = float(x), float(z)
        lean_x = rng.uniform(-0.18, 0.18)
        lean_z = rng.uniform(-0.18, 0.18)
        for dy in range(height):
            ix, iz = int(round(tx)), int(round(tz))
            self.set(ix, y + dy, iz, log_id)
            if dy > 1:
                tx += lean_x
                tz += lean_z
        top_x, top_z = int(round(tx)), int(round(tz))

        # Branches & leaf clusters
        n_branches = rng.randint(3, 5)
        for b in range(n_branches):
            ang = (2 * math.pi * b / n_branches) + rng.uniform(-0.35, 0.35)
            blen = rng.uniform(2.0, 3.6) * scale
            by_start = y + max(3, height - rng.randint(1, 3))
            bx, bz, by = top_x, top_z, by_start
            for s in range(1, int(round(blen)) + 1):
                bx = int(round(top_x + math.cos(ang) * s))
                bz = int(round(top_z + math.sin(ang) * s))
                by = by_start + int(s * 0.55)
                self.set(bx, by, bz, bark_id)
            cr = rng.uniform(1.8, 2.7) * scale
            icr = int(math.ceil(cr))
            for dx in range(-icr, icr + 1):
                for dy in range(-1, 2):
                    for dz in range(-icr, icr + 1):
                        d = math.sqrt(dx * dx + (dy * 1.45) ** 2 + dz * dz)
                        if d <= cr + rng.uniform(-0.35, 0.25):
                            lx, ly, lz = bx + dx, by + dy, bz + dz
                            if self.get_id(lx, ly, lz) == self.air_id:
                                leaf = leaves[0] if (species == "cherry" or rng.random() < 0.85) else leaves[1]
                                self.set(lx, ly, lz, leaf)

        # Crown cluster
        icr = int(math.ceil(canopy_r * 0.72))
        for dx in range(-icr, icr + 1):
            for dy in range(-1, 3):
                for dz in range(-icr, icr + 1):
                    d = math.sqrt(dx * dx + (dy * 1.35) ** 2 + dz * dz)
                    if d <= canopy_r * 0.7 + rng.uniform(-0.3, 0.25):
                        lx, ly, lz = top_x + dx, y + height + dy, top_z + dz
                        if self.get_id(lx, ly, lz) == self.air_id:
                            leaf = leaves[0] if (species == "cherry" or rng.random() < 0.82) else leaves[1]
                            self.set(lx, ly, lz, leaf)

    # ---------- Anvil Export ----------

    def _build_palette_tag(self, state_id: int) -> Tag:
        name, props = self.id_to_state[state_id]
        if not props:
            return Compound({"Name": String(name)})
        return Compound({
            "Name": String(name),
            "Properties": Compound({k: String(v) for k, v in props}),
        })

    def export_world(self, save_dir: str) -> tuple[int, int]:
        """Export all block chunks to region/ and entity chunks to entities/."""
        be_by_chunk: dict[tuple[int, int], list[Tag]] = defaultdict(list)
        for bx, by, bz, be_tag in self.block_entities:
            be_by_chunk[(bx >> 4, bz >> 4)].append(be_tag)

        ent_by_chunk: dict[tuple[int, int], list[Tag]] = defaultdict(list)
        for ex, ey, ez, ent_tag in self.entities:
            cx = int(math.floor(ex)) >> 4
            cz = int(math.floor(ez)) >> 4
            ent_by_chunk[(cx, cz)].append(ent_tag)

        # Precompute blocking lookup table
        blocking = np.array([nm not in NON_BLOCKING_NAMES for nm, _ in self.id_to_state], dtype=bool)
        # Precompute static below-Y=0 sections (-4..-1)
        bedrock_id = 0
        deepslate_id = 1
        sec_neg4 = Compound({
            "Y": Byte(-4),
            "block_states": Compound({
                "palette": List(TAG_COMPOUND, [
                    Compound({"Name": String("minecraft:bedrock")}),
                    Compound({"Name": String("minecraft:deepslate"), "Properties": Compound({"axis": String("y")})}),
                ]),
                "data": LongArray(pack_palette_indices(
                    np.concatenate([np.full(256, bedrock_id, dtype=np.int32),
                                    np.full(4096 - 256, deepslate_id, dtype=np.int32)]), 2
                )),
            }),
            "biomes": Compound({"palette": List(TAG_STRING, [String("minecraft:plains")])}),
        })
        deepslate_secs = {
            sy: Compound({
                "Y": Byte(sy),
                "block_states": Compound({
                    "palette": List(TAG_COMPOUND, [
                        Compound({"Name": String("minecraft:deepslate"), "Properties": Compound({"axis": String("y")})}),
                    ]),
                }),
                "biomes": Compound({"palette": List(TAG_STRING, [String("minecraft:plains")])}),
            })
            for sy in (-3, -2, -1)
        }
        empty_air_secs = {
            sy: Compound({
                "Y": Byte(sy),
                "block_states": Compound({
                    "palette": List(TAG_COMPOUND, [Compound({"Name": String("minecraft:air")})]),
                }),
                "biomes": Compound({"palette": List(TAG_STRING, [String("minecraft:plains")])}),
            })
            for sy in range(self.sy // 16, 20)
        }
        palette_tag_cache = [self._build_palette_tag(i) for i in range(len(self.id_to_state))]
        empty_post = List(TAG_LIST, [List(TAG_COMPOUND, []) for _ in range(24)])
        plains_biome = Compound({"palette": List(TAG_STRING, [String("minecraft:plains")])})

        cx_start = self.min_x >> 4
        cz_start = self.min_z >> 4
        ncx = self.sx >> 4
        ncz = self.sz >> 4

        region_chunks: dict[tuple[int, int], Tag] = {}
        for iz in range(ncz):
            cz = cz_start + iz
            z0 = iz * 16
            for ix in range(ncx):
                cx = cx_start + ix
                x0 = ix * 16
                col = self.blocks[:, z0 : z0 + 16, x0 : x0 + 16]  # (sy, 16, 16)

                # Heightmaps: MOTION_BLOCKING & WORLD_SURFACE
                non_air = col != self.air_id
                has_any = non_air.any(axis=0)
                top_surf = np.where(has_any, self.sy - 1 - non_air[::-1].argmax(axis=0), 0)
                hm_surf = pack_heightmap(top_surf + 65)

                is_blk = blocking[col]
                has_blk = is_blk.any(axis=0)
                top_blk = np.where(has_blk, self.sy - 1 - is_blk[::-1].argmax(axis=0), 0)
                hm_blk = pack_heightmap(top_blk + 65)

                sections: list[Tag] = [sec_neg4, deepslate_secs[-3], deepslate_secs[-2], deepslate_secs[-1]]
                for sy in range(self.sy // 16):
                    sec_arr = col[sy * 16 : (sy + 1) * 16]  # (16, 16, 16) = (ly, lz, lx)
                    flat = sec_arr.ravel()
                    uniq, inv = np.unique(flat, return_inverse=True)
                    pal_tags = [palette_tag_cache[int(u)] for u in uniq]
                    if len(uniq) == 1:
                        bs = Compound({"palette": List(TAG_COMPOUND, pal_tags)})
                    else:
                        bs = Compound({
                            "palette": List(TAG_COMPOUND, pal_tags),
                            "data": LongArray(pack_palette_indices(inv, len(uniq))),
                        })
                    sections.append(Compound({
                        "Y": Byte(sy),
                        "block_states": bs,
                        "biomes": plains_biome,
                    }))
                for sy in range(self.sy // 16, 20):
                    sections.append(empty_air_secs[sy])

                chunk_tag = Compound({
                    "DataVersion": Int(3465),
                    "Status": String("minecraft:full"),
                    "xPos": Int(cx),
                    "yPos": Int(-4),
                    "zPos": Int(cz),
                    "LastUpdate": Long(0),
                    "InhabitedTime": Long(0),
                    "isLightOn": Byte(0),
                    "sections": List(TAG_COMPOUND, sections),
                    "Heightmaps": Compound({
                        "MOTION_BLOCKING": LongArray(hm_blk),
                        "WORLD_SURFACE": LongArray(hm_surf),
                    }),
                    "block_entities": List(TAG_COMPOUND, be_by_chunk.get((cx, cz), [])),
                    "block_ticks": List(TAG_COMPOUND, []),
                    "fluid_ticks": List(TAG_COMPOUND, []),
                    "PostProcessing": empty_post,
                    "structures": Compound({
                        "starts": Compound({}),
                        "References": Compound({}),
                    }),
                })
                region_chunks[(cx, cz)] = chunk_tag

        write_region_dir(os.path.join(save_dir, "region"), region_chunks)

        entity_chunks: dict[tuple[int, int], Tag] = {}
        for (cx, cz), ents in ent_by_chunk.items():
            entity_chunks[(cx, cz)] = Compound({
                "DataVersion": Int(3465),
                "Position": IntArray([cx, cz]),
                "Entities": List(TAG_COMPOUND, ents),
            })
        if entity_chunks:
            write_region_dir(os.path.join(save_dir, "entities"), entity_chunks)

        return len(region_chunks), len(self.entities)
