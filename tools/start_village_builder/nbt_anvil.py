"""Self-contained binary NBT reader/writer & Minecraft 1.20.1 Anvil (.mca) writer."""
from __future__ import annotations

import gzip
import os
import struct
import zlib
from collections import defaultdict
from dataclasses import dataclass
from typing import Any

import numpy as np

TAG_END = 0
TAG_BYTE = 1
TAG_SHORT = 2
TAG_INT = 3
TAG_LONG = 4
TAG_FLOAT = 5
TAG_DOUBLE = 6
TAG_BYTE_ARRAY = 7
TAG_STRING = 8
TAG_LIST = 9
TAG_COMPOUND = 10
TAG_INT_ARRAY = 11
TAG_LONG_ARRAY = 12


@dataclass(slots=True)
class Tag:
    kind: int
    value: Any


def Byte(v: int) -> Tag:
    return Tag(TAG_BYTE, int(v))


def Short(v: int) -> Tag:
    return Tag(TAG_SHORT, int(v))


def Int(v: int) -> Tag:
    return Tag(TAG_INT, int(v))


def Long(v: int) -> Tag:
    return Tag(TAG_LONG, int(v))


def Float(v: float) -> Tag:
    return Tag(TAG_FLOAT, float(v))


def Double(v: float) -> Tag:
    return Tag(TAG_DOUBLE, float(v))


def ByteArray(v: bytes | bytearray | list[int]) -> Tag:
    return Tag(TAG_BYTE_ARRAY, bytes(v))


def String(v: str) -> Tag:
    return Tag(TAG_STRING, str(v))


def List(elem_type: int, items: list[Tag] | list[Any]) -> Tag:
    return Tag(TAG_LIST, (elem_type, list(items)))


def Compound(d: dict[str, Tag] | None = None) -> Tag:
    return Tag(TAG_COMPOUND, dict(d) if d is not None else {})


def IntArray(vals: list[int] | np.ndarray) -> Tag:
    return Tag(TAG_INT_ARRAY, [int(x) for x in vals])


def LongArray(vals: list[int] | np.ndarray) -> Tag:
    if isinstance(vals, np.ndarray):
        return Tag(TAG_LONG_ARRAY, vals.astype(">i8", copy=False))
    return Tag(TAG_LONG_ARRAY, np.asarray(vals, dtype=">i8"))


# ---------- Encoding ----------

def _write_string(out: bytearray, s: str) -> None:
    b = s.encode("utf-8")
    out.extend(struct.pack(">H", len(b)))
    out.extend(b)


def _write_payload(out: bytearray, kind: int, val: Any) -> None:
    if kind == TAG_BYTE:
        out.extend(struct.pack(">b", val))
    elif kind == TAG_SHORT:
        out.extend(struct.pack(">h", val))
    elif kind == TAG_INT:
        out.extend(struct.pack(">i", val))
    elif kind == TAG_LONG:
        out.extend(struct.pack(">q", val))
    elif kind == TAG_FLOAT:
        out.extend(struct.pack(">f", val))
    elif kind == TAG_DOUBLE:
        out.extend(struct.pack(">d", val))
    elif kind == TAG_BYTE_ARRAY:
        out.extend(struct.pack(">i", len(val)))
        out.extend(val)
    elif kind == TAG_STRING:
        _write_string(out, val)
    elif kind == TAG_LIST:
        elem_type, items = val
        out.extend(struct.pack(">bi", elem_type, len(items)))
        for item in items:
            if isinstance(item, Tag):
                _write_payload(out, elem_type, item.value)
            else:
                _write_payload(out, elem_type, item)
    elif kind == TAG_COMPOUND:
        for k, v in val.items():
            if not isinstance(v, Tag):
                raise TypeError(f"Compound key {k!r} expects Tag, got {type(v)}")
            out.append(v.kind)
            _write_string(out, k)
            _write_payload(out, v.kind, v.value)
        out.append(TAG_END)
    elif kind == TAG_INT_ARRAY:
        arr = np.asarray(val, dtype=">i4")
        out.extend(struct.pack(">i", len(arr)))
        out.extend(arr.tobytes())
    elif kind == TAG_LONG_ARRAY:
        arr = np.asarray(val, dtype=">i8")
        out.extend(struct.pack(">i", len(arr)))
        out.extend(arr.tobytes())
    else:
        raise ValueError(f"Unknown NBT tag kind: {kind}")


def encode_nbt(root_tag: Tag, root_name: str = "") -> bytes:
    assert root_tag.kind == TAG_COMPOUND
    out = bytearray()
    out.append(TAG_COMPOUND)
    _write_string(out, root_name)
    _write_payload(out, TAG_COMPOUND, root_tag.value)
    return bytes(out)


# ---------- Decoding ----------

def _read_string(buf: memoryview, pos: int) -> tuple[str, int]:
    (n,) = struct.unpack_from(">H", buf, pos)
    pos += 2
    s = bytes(buf[pos : pos + n]).decode("utf-8", errors="replace")
    return s, pos + n


def _read_payload(buf: memoryview, pos: int, kind: int) -> tuple[Tag, int]:
    if kind == TAG_BYTE:
        (v,) = struct.unpack_from(">b", buf, pos)
        return Tag(TAG_BYTE, v), pos + 1
    if kind == TAG_SHORT:
        (v,) = struct.unpack_from(">h", buf, pos)
        return Tag(TAG_SHORT, v), pos + 2
    if kind == TAG_INT:
        (v,) = struct.unpack_from(">i", buf, pos)
        return Tag(TAG_INT, v), pos + 4
    if kind == TAG_LONG:
        (v,) = struct.unpack_from(">q", buf, pos)
        return Tag(TAG_LONG, v), pos + 8
    if kind == TAG_FLOAT:
        (v,) = struct.unpack_from(">f", buf, pos)
        return Tag(TAG_FLOAT, v), pos + 4
    if kind == TAG_DOUBLE:
        (v,) = struct.unpack_from(">d", buf, pos)
        return Tag(TAG_DOUBLE, v), pos + 8
    if kind == TAG_BYTE_ARRAY:
        (n,) = struct.unpack_from(">i", buf, pos)
        pos += 4
        return Tag(TAG_BYTE_ARRAY, bytes(buf[pos : pos + n])), pos + n
    if kind == TAG_STRING:
        s, pos = _read_string(buf, pos)
        return Tag(TAG_STRING, s), pos
    if kind == TAG_LIST:
        elem_type, n = struct.unpack_from(">bi", buf, pos)
        pos += 5
        items = []
        for _ in range(n):
            t, pos = _read_payload(buf, pos, elem_type)
            items.append(t)
        return Tag(TAG_LIST, (elem_type, items)), pos
    if kind == TAG_COMPOUND:
        d: dict[str, Tag] = {}
        while True:
            ck = buf[pos]
            pos += 1
            if ck == TAG_END:
                break
            name, pos = _read_string(buf, pos)
            val, pos = _read_payload(buf, pos, ck)
            d[name] = val
        return Tag(TAG_COMPOUND, d), pos
    if kind == TAG_INT_ARRAY:
        (n,) = struct.unpack_from(">i", buf, pos)
        pos += 4
        arr = np.frombuffer(buf, dtype=">i4", count=n, offset=pos).copy()
        return Tag(TAG_INT_ARRAY, [int(x) for x in arr]), pos + 4 * n
    if kind == TAG_LONG_ARRAY:
        (n,) = struct.unpack_from(">i", buf, pos)
        pos += 4
        arr = np.frombuffer(buf, dtype=">i8", count=n, offset=pos).copy()
        return Tag(TAG_LONG_ARRAY, arr), pos + 8 * n
    raise ValueError(f"Unknown NBT tag kind: {kind}")


def decode_nbt(data: bytes) -> tuple[str, Tag]:
    mv = memoryview(data)
    kind = mv[0]
    if kind != TAG_COMPOUND:
        raise ValueError(f"Expected root TAG_Compound (10), got {kind}")
    name, pos = _read_string(mv, 1)
    root, _ = _read_payload(mv, pos, TAG_COMPOUND)
    return name, root


def read_nbt_gzip(path: str) -> tuple[str, Tag]:
    with gzip.open(path, "rb") as f:
        return decode_nbt(f.read())


def write_nbt_gzip(path: str, root_tag: Tag, root_name: str = "") -> None:
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with gzip.open(path, "wb") as f:
        f.write(encode_nbt(root_tag, root_name))


# ---------- 1.16+ Non-Spanning Bit Packing ----------

def pack_palette_indices(indices: np.ndarray, palette_len: int) -> np.ndarray:
    """Pack 4096 palette indices into signed big-endian int64 longs (non-spanning)."""
    bits = max(4, (palette_len - 1).bit_length())
    per_long = 64 // bits
    n_total = indices.size
    num_longs = (n_total + per_long - 1) // per_long
    padded = np.zeros(num_longs * per_long, dtype=np.uint64)
    padded[:n_total] = indices.astype(np.uint64, copy=False)
    padded = padded.reshape((num_longs, per_long))
    shifts = np.arange(per_long, dtype=np.uint64) * np.uint64(bits)
    packed = np.bitwise_or.reduce(padded << shifts, axis=1)
    return packed.view(np.int64).astype(">i8", copy=False)


def unpack_palette_indices(longs: np.ndarray, palette_len: int, count: int = 4096) -> np.ndarray:
    bits = max(4, (palette_len - 1).bit_length())
    per_long = 64 // bits
    mask = np.uint64((1 << bits) - 1)
    u = np.asarray(longs, dtype=">i8").astype(np.int64, copy=False).view(np.uint64)
    shifts = np.arange(per_long, dtype=np.uint64) * np.uint64(bits)
    unpacked = (u[:, None] >> shifts[None, :]) & mask
    return unpacked.ravel()[:count].astype(np.int32)


def pack_heightmap(heights_256: np.ndarray) -> np.ndarray:
    """Pack 256 heightmap values (y_top + 65, 9 bits each, 7 per long -> 37 longs)."""
    bits = 9
    per_long = 7
    num_longs = 37
    padded = np.zeros(num_longs * per_long, dtype=np.uint64)
    padded[:256] = np.clip(heights_256.ravel(), 0, 511).astype(np.uint64)
    padded = padded.reshape((num_longs, per_long))
    shifts = np.arange(per_long, dtype=np.uint64) * np.uint64(bits)
    packed = np.bitwise_or.reduce(padded << shifts, axis=1)
    return packed.view(np.int64).astype(">i8", copy=False)


# ---------- Anvil .mca Region Writer ----------

def write_region_dir(out_dir: str, chunks: dict[tuple[int, int], Tag], timestamp: int = 0) -> list[str]:
    """Write a mapping of (cx, cz) -> root TAG_Compound into Anvil .mca files."""
    os.makedirs(out_dir, exist_ok=True)
    grouped: dict[tuple[int, int], list[tuple[int, int, Tag]]] = defaultdict(list)
    for (cx, cz), tag in chunks.items():
        grouped[(cx >> 5, cz >> 5)].append((cx, cz, tag))

    written_files: list[str] = []
    for (rx, rz), items in sorted(grouped.items()):
        locations = bytearray(4096)
        timestamps = bytearray(4096)
        body = bytearray()
        sector_offset = 2  # header occupies sectors 0 and 1
        for cx, cz, tag in sorted(items):
            lx = cx & 31
            lz = cz & 31
            idx = lx + lz * 32
            raw_nbt = encode_nbt(tag, "")
            comp = zlib.compress(raw_nbt, level=1)
            payload = struct.pack(">IB", len(comp) + 1, 2) + comp
            sectors = (len(payload) + 4095) // 4096
            pad_len = sectors * 4096 - len(payload)
            if sectors >= 256:
                raise ValueError(f"Chunk ({cx},{cz}) exceeds 255 sectors ({sectors})")
            locations[idx * 4 : idx * 4 + 3] = sector_offset.to_bytes(3, "big")
            locations[idx * 4 + 3] = sectors
            struct.pack_into(">I", timestamps, idx * 4, timestamp & 0xFFFFFFFF)
            body.extend(payload)
            if pad_len:
                body.extend(b"\x00" * pad_len)
            sector_offset += sectors
        path = os.path.join(out_dir, f"r.{rx}.{rz}.mca")
        with open(path, "wb") as f:
            f.write(locations)
            f.write(timestamps)
            f.write(body)
        written_files.append(path)
    return written_files


def read_region_chunks(mca_path: str) -> dict[tuple[int, int], Tag]:
    chunks: dict[tuple[int, int], Tag] = {}
    base = os.path.basename(mca_path)
    parts = base.split(".")
    rx, rz = int(parts[1]), int(parts[2])
    with open(mca_path, "rb") as f:
        data = f.read()
    for idx in range(1024):
        off = int.from_bytes(data[idx * 4 : idx * 4 + 3], "big")
        cnt = data[idx * 4 + 3]
        if not off or not cnt:
            continue
        pos = off * 4096
        length, comp = struct.unpack_from(">IB", data, pos)
        raw = data[pos + 5 : pos + 4 + length]
        nbt_bytes = zlib.decompress(raw) if comp == 2 else gzip.decompress(raw)
        _, root = decode_nbt(nbt_bytes)
        cx = rx * 32 + (idx & 31)
        cz = rz * 32 + (idx >> 5)
        chunks[(cx, cz)] = root
    return chunks


def _self_test() -> None:
    sample = Compound({
        "b": Byte(-5),
        "s": Short(-1234),
        "i": Int(42),
        "l": Long(123456789012345),
        "f": Float(1.5),
        "d": Double(3.14159265358979),
        "ba": ByteArray(b"\x01\x02\x03"),
        "str": String("赫拉圣城 · 曙光试炼镇"),
        "lst": List(TAG_INT, [Int(1), Int(2), Int(3)]),
        "ia": IntArray([1, -2, 3, -4]),
        "la": LongArray([10, -20, 30]),
    })
    encoded = encode_nbt(sample, "root")
    name, decoded = decode_nbt(encoded)
    assert name == "root"
    assert decoded.value["str"].value == "赫拉圣城 · 曙光试炼镇"
    assert decoded.value["i"].value == 42
    assert decoded.value["l"].value == 123456789012345
    assert decoded.value["ia"].value == [1, -2, 3, -4]
    assert decoded.value["la"].value.tolist() == [10, -20, 30]

    rng = np.random.default_rng(7)
    for plen, expected_longs in [(16, 256), (17, 342), (32, 342), (33, 410)]:
        idx = rng.integers(0, plen, size=4096, dtype=np.int32)
        packed = pack_palette_indices(idx, plen)
        assert len(packed) == expected_longs, (plen, len(packed), expected_longs)
        unpacked = unpack_palette_indices(packed, plen, 4096)
        assert np.array_equal(idx, unpacked), f"Mismatch for palette_len={plen}"

    hm = np.arange(256, dtype=np.int32) + 100
    hpacked = pack_heightmap(hm)
    assert len(hpacked) == 37
    print("nbt_anvil self-test PASSED")


if __name__ == "__main__":
    _self_test()
