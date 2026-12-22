"""Observe forced states plus their neighborhood before and after a vanilla Java 1.21.1 reload.
Does not write worlds, disable updates, inspect entities, or guarantee safety after future edits.
"""
import argparse
import gzip
import io
from itertools import product
import json
from pathlib import Path
import nbtlib
from plan_probe import World


def observe(world, points, radius):
    level = nbtlib.File.parse(io.BytesIO(gzip.decompress(world.read('level.dat'))))['Data']
    values = {}
    fails = []
    if int(level['DataVersion']) != 3955:
        fails.append('Version outside tested Java 1.21.1')
    if str(level.get('GameRules', {}).get('randomTickSpeed', '')) != '0':
        fails.append('Expected explicit randomTickSpeed 0')
    for point in points:
        x, y, z = point['at']
        if not all(type(q) is int for q in (x, y, z)):
            raise ValueError('Coordinates must be integers')
        actual, props = world.get(x, y, z)
        if actual != point['block'].removeprefix('minecraft:') or not all(
            dict(props).get(k) == str(v).lower() for k, v in point.get('properties', {}).items()
        ):
            fails.append({'at': [x, y, z], 'actual': [actual, dict(props)], 'expected': point})
        for dx, dy, dz in product(range(-radius, radius+1), repeat=3):
            pos = x+dx, y+dy, z+dz
            if -64 <= y+dy < 320 and pos not in values:
                values[pos] = world.get(*pos)
    scheduled = sorted(t for batch in world.scheduled.values() for t in batch if t[1:] in values)
    if scheduled:
        fails.append({'nearby_scheduled_ticks': scheduled})
    return values, fails


def audit(before, after, spec):
    radius, points = spec.get('radius', 1), spec['points']
    if type(radius) is not int or not 1 <= radius <= 16 or not points:
        raise ValueError('Need points and a neighborhood radius from 1 to 16')
    if before.resolve() == after.resolve() or before.samefile(after):
        raise ValueError('Supply two independently saved copies')
    if len({tuple(p['at']) for p in points}) != len(points):
        raise ValueError('Repeated anchor coordinates')
    result = []
    for src in (before, after):
        w = World(src, full=True)
        try:
            result.append(observe(w, points, radius))
        finally:
            w.close()
    (a, first), (b, last) = result
    changed = sorted(pos for pos in a if a[pos] != b[pos])
    return dict(ok=not (first or last or changed), anchors=len(points), cells=len(a), radius=radius,
                failures_before=first, failures_after=last, changed=len(changed),
                examples=[{'at': p, 'before': a[p], 'after': b[p]} for p in changed[:20]])


def main():
    ap = argparse.ArgumentParser(description=__doc__)
    for name in ('before', 'after', 'contract'):
        ap.add_argument(name, type=Path)
    ap.add_argument('-o', '--out', type=Path)
    args = ap.parse_args()
    if args.out:
        dest = args.out.resolve()
        if (dest.suffix.lower() != '.json' or dest == args.contract.resolve() or
                any(w.resolve() in [dest, *dest.parents] for w in (args.before, args.after))):
            ap.error('Use a separate .json report outside the saves')
    report = audit(args.before, args.after, json.loads(args.contract.read_text('utf-8-sig')))
    s = json.dumps(report, ensure_ascii=False, indent=2)
    if args.out:
        args.out.write_text(s+'\n', encoding='utf8')
    else:
        print(s)
    if not report['ok']:
        raise SystemExit(1)


if __name__ == '__main__':
    main()

