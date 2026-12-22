"""Compare entrance-relative block masks in an offline Java 1.21.1 world.
Read-only. Requires nbtlib. See references/erosion/checks.md. A match is a review cue, not a verdict.
"""
import argparse
import fnmatch
import gzip
import io
import json
from functools import lru_cache
from itertools import combinations, product
from pathlib import Path
import re
import zipfile
import zlib

DIR = {"north": (0, -1), "south": (0, 1), "east": (1, 0), "west": (-1, 0)}
EMPTY = {"air", "cave_air", "void_air"}


class World:
    """Only overworld chunks in a trusted local save. Never extracts the archive."""

    def __init__(self, path, *, full=False):
        self.full, self.scheduled = full, {}
        self.root, self.zf = Path(path), None
        if self.root.is_file():
            self.zf = zipfile.ZipFile(self.root)
            candidates = [s[:-9] for s in self.zf.namelist()
                          if (s == 'level.dat' or s.endswith('/level.dat')) and s.count('/') <= 1]
            if len(candidates) != 1:
                self.close()
                raise ValueError('Expected one level.dat at zip root or in a single save folder')
            self.prefix = candidates[0]
        elif not (self.root / 'region').is_dir():
            raise ValueError('Use a Java save directory containing region/ or its zip file')

    def close(self):
        self.region.cache_clear()
        self.chunk.cache_clear()
        if self.zf:
            self.zf.close()

    def read(self, rel):
        return self.zf.read(self.prefix + rel) if self.zf else (self.root / rel).read_bytes()

    @lru_cache(4)
    def region(self, rx, rz):
        return self.read(f'region/r.{rx}.{rz}.mca')

    def material(self, block):
        name = str(block['Name']).removeprefix('minecraft:')
        if not self.full:
            return name
        props = sorted((str(k), str(v)) for k, v in block.get('Properties', {}).items())
        return name, tuple(props)

    @lru_cache(64)
    def chunk(self, cx, cz):
        import nbtlib
        buf = self.region(cx // 32, cz // 32)
        j = 4 * (cx % 32 + 32 * (cz % 32))
        offset = int.from_bytes(buf[j:j + 3], 'big') * 4096
        if not offset:
            raise KeyError(f'Missing chunk {cx},{cz}')
        n = int.from_bytes(buf[offset:offset + 4], 'big')
        fmt = buf[offset + 4]
        if fmt not in (1, 2, 3) or n < 1 or offset + 4 + n > len(buf):
            raise ValueError(f'Unsupported or truncated region chunk {cx},{cz} format {fmt}')
        body = (None, gzip.decompress, zlib.decompress, bytes)[fmt](buf[offset + 5:offset + 4 + n])
        data = nbtlib.File.parse(io.BytesIO(body))
        if int(data.get('DataVersion', -1)) != 3955:
            raise ValueError(f'Chunk {cx},{cz} outside tested Java 1.21.1')
        if (int(data['xPos']), int(data['zPos'])) != (cx, cz):
            raise ValueError(f'Chunk coordinate mismatch at {cx},{cz}')
        if self.full:
            self.scheduled[cx, cz] = {(str(t['i']), int(t['x']), int(t['y']), int(t['z']))
                                      for key in ('block_ticks', 'fluid_ticks') for t in data.get(key, [])}
        result = {}
        for sect in data['sections']:
            bs = sect.get('block_states')
            if not bs:
                continue
            pal = [self.material(b) for b in bs['palette']]
            bits = max(4, (len(pal) - 1).bit_length())
            result[int(sect['Y'])] = pal, bs.get('data'), bits
        return result

    def get(self, x, y, z):
        if not -64 <= y < 320:
            raise ValueError('Probe outside overworld height')
        entry = self.chunk(x // 16, z // 16).get(y // 16)
        if entry is None:
            raise KeyError(f'No section for {x},{y},{z}. Missing data cannot count as air')
        pal, data, bits = entry
        if len(pal) == 1:
            return pal[0]
        index = (y % 16 * 16 + z % 16) * 16 + x % 16
        word, part = divmod(index, 64 // bits)
        return pal[(int(data[word]) >> (part * bits)) & ((1 << bits) - 1)]


def checks(spec):
    rules = []
    for tag, names in spec.items():
        if not isinstance(names, list) or not names:
            raise ValueError(f'Expected patterns for {tag}')
        rules.append((tag, [re.compile(fnmatch.translate(p)) for p in names]))

    @lru_cache(None)
    def label(b):
        if b in EMPTY:
            return ''
        if not rules:
            return '+'
        for tag, patterns in rules:
            if any(p.match(b) for p in patterns):
                return tag
        return ''
    return label


def sample(get, lot, bounds, classify):
    """at is a reference block, forward goes into the room. Return unordered nonempty signatures."""
    if (len(lot['at']) != 3 or len(bounds) != 6 or
        any(type(i) is not int for i in [*lot['at'], *bounds]) or
        type(lot.get('mirror', False)) is not bool):
        raise ValueError('Use integer coordinates and bounds, boolean mirror')
    x, y, z = lot['at']
    dx, dz = DIR[lot['into']]
    flip = -1 if lot.get('mirror') else 1
    r0, h0, f0, r1, h1, f1 = bounds
    if not (r0 <= r1 and h0 <= h1 and f0 <= f1):
        raise ValueError('Inverted probe bounds')
    out = set()
    for r, h, f in product(range(r0, r1+1), range(h0, h1+1), range(f0, f1+1)):
        b = get(x + f*dx - flip*r*dz, y+h, z + f*dz + flip*r*dx)
        tag = classify(b)
        if tag:
            out.add((r, h, f, tag))
    return frozenset(out)


def compare(get, spec):
    lots = {lot['id']: lot for lot in spec['anchors']}
    if len(lots) != len(spec['anchors']) or len(lots) < 2:
        raise ValueError('Need two or more uniquely named anchors')
    result = {}
    if not spec.get('probes'):
        raise ValueError('Provide at least one probe')
    for probe in spec['probes']:
        name = probe['name']
        if name in result:
            raise ValueError('Duplicate probe name')
        classify = checks(probe.get('tags', {}))
        signatures = {i: sample(get, lot, probe['box'], classify) for i, lot in lots.items()}
        classes = {}
        for i, shape in signatures.items():
            classes.setdefault(shape, []).append(i)
        missing = classes.pop(frozenset(), [])
        equal = sorted((v for v in classes.values() if len(v) > 1), key=lambda v: (-len(v), v))
        # Compare unique representatives only. Empty/empty never gives a 100% match.
        pairs = []
        for a, b in combinations(classes, 2):
            same = len(a & b)
            total = len(a) + len(b) - same
            if same:
                pairs.append({'examples': [classes[a][0], classes[b][0]],
                              'common': same, 'union': total, 'iou': round(same/total, 5)})
        result[name] = dict(nonempty=len(lots)-len(missing), unique_nonempty=len(classes),
                            empty=missing, counts={i: len(v) for i, v in signatures.items()},
                            same=equal, near=sorted(pairs, key=lambda p: -p['iou'])[:5],
                            intent=probe.get('intent', 'review'))
    return result


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('world', type=Path)
    parser.add_argument('contract', type=Path)
    parser.add_argument('-o', '--out', type=Path)
    args = parser.parse_args()
    if args.out and (args.out.resolve() in (args.world.resolve(), args.contract.resolve()) or
                     args.out.suffix.lower() != '.json' or
                     (args.world.is_dir() and args.world.resolve() in args.out.resolve().parents)):
        parser.error('Use a separate .json report outside the save')
    world = World(args.world)
    try:
        data = compare(world.get, json.loads(args.contract.read_text('utf-8-sig')))
    finally:
        world.close()
    report = json.dumps(data, ensure_ascii=False, indent=2)
    if args.out:
        args.out.write_text(report + '\n', 'utf8')
    else:
        print(report)


if __name__ == '__main__':
    main()

