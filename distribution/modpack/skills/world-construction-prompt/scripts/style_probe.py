"""Compare a *specified* material habit in several offline Java 1.21.1 saves.
Looks only for possible vertical sheets with a second material on the face.
Returns candidate cell counts and locators, not object recognition or a design score.
Requires numpy + nbtlib. Supply the relevant saves explicitly.
"""
import argparse
from collections import Counter
import fnmatch
from functools import lru_cache
import json
from pathlib import Path
import re

import numpy as np
from plan_probe import World, EMPTY


def matcher(patterns):
    if not isinstance(patterns, list) or not patterns or not all(isinstance(x, str) for x in patterns):
        raise ValueError('Need a list of short block id patterns')
    @lru_cache(None)
    def matches(name):
        return name not in EMPTY and any(fnmatch.fnmatchcase(name, k) for k in patterns)
    return matches


def chunks(world, limits):
    if world.zf is not None:
        start = world.prefix+'region/'
        items = [s[len(start):] for s in world.zf.namelist() if s.startswith(start)]
    else:
        items = [p.name for p in (world.root/'region').glob('r.*.*.mca')]
    for item in sorted(items):
        test = re.fullmatch(r'r\.(-?\d+)\.(-?\d+)\.mca', item)
        if not test:
            continue
        rx, rz = map(int, test.groups())
        data = world.region(rx, rz)
        for i in range(1024):
            if not any(data[4*i:4*i+3]):
                continue
            x, z = rx*32+i%32, rz*32+i//32
            if x*16+15 >= limits[0] and x*16 <= limits[3] and z*16+15 >= limits[2] and z*16 <= limits[5]:
                yield x, z


def candidate_cells(world, test, limits):
    x0, y0, z0, x1, y1, z1 = limits
    for cx, cz in chunks(world, limits):
        for cy, (palette, words, bits) in world.chunk(cx, cz).items():
            if cy*16+15 < y0 or cy*16 > y1:
                continue
            select = np.array([test(s) for s in palette], dtype=bool)
            if not select.any():
                continue
            if len(palette) == 1:
                indices = range(4096)
            else:
                n = 64//bits
                ell = np.asarray(words, dtype=np.int64).view(np.uint64)
                shifts = np.arange(n, dtype=np.uint64)*bits
                local = ((ell[:, None] >> shifts) & ((1<<bits)-1)).ravel()[:4096]
                if local.size != 4096:
                    raise ValueError('Truncated cell indices')
                indices = np.flatnonzero(select[local])
            for raw in indices:
                i = int(raw)
                a, b, c = cx*16+i%16, cy*16+i//256, cz*16+i//16%16
                if x0 <= a <= x1 and y0 <= b <= y1 and z0 <= c <= z1:
                    yield a, b, c


def scan(world, core, overlay, limits, examples):
    if (len(limits) != 6 or not all(type(a) is int for a in limits)
            or any(a > b for a,b in zip(limits, limits[3:])) or not -64 <= limits[1] <= limits[4] <= 319):
        raise ValueError('Expected inclusive bounds [x0,y0,z0,x1,y1,z1]')
    count = sheet = matches = missing = 0
    nearby = Counter()
    points, used = [], set()
    # Missing neighbour data is skipped rather than being silently treated as air.
    known = set(chunks(world, [limits[0]-1, limits[1], limits[2]-1, limits[3]+1, limits[4], limits[5]+1]))
    for x,y,z in candidate_cells(world, core, limits):
        count += 1
        if y in (-64,319) or any((a//16, b//16) not in known for a,b in ((x-1,z),(x+1,z),(x,z-1),(x,z+1))):
            missing += 1
            continue
        if not any(core(world.get(x, y+j, z)) for j in (-1,1)):
            continue
        seen = []
        for dx, dz in ((1,0), (0,1)):
            if not any(core(world.get(x+j*dz, y, z+j*dx)) for j in (-1,1)):
                continue
            for a in (-1,1):
                neighbor = x+a*dx,y,z+a*dz
                seen.append((world.get(*neighbor), neighbor))
        if not seen:
            continue
        sheet += 1
        hit = None
        for name, pt in seen:
            if name not in EMPTY and not core(name):
                nearby[name] += 1
            if overlay(name):
                hit = name, pt
        if hit:
            matches += 1
            cell = x//8,y//8,z//8
            if len(points) < examples and cell not in used:
                points.append(dict(base=[x,y,z], overlay=hit[1], block=hit[0]))
                used.add(cell)
    return dict(base_cells=count, boundary_skipped=missing, sheet_candidates=sheet, paired_cells=matches,
                common_faces=nearby.most_common(10), examples=points)


def run(contract, root):
    core, overlay = matcher(contract['base']), matcher(contract['overlay'])
    ans = {}
    for row in contract['saves']:
        name = row['id']
        if name in ans:
            raise ValueError('Duplicate id')
        w = World(root / row['world'])
        try:
            limits = row.get('box', [-30000000,-64,-30000000,30000000,319,30000000])
            ans[name] = scan(w, core, overlay, limits, contract.get('examples', 6))
        finally:
            w.close()
    if not ans:
        raise ValueError('No saves supplied')
    return dict(scope='cell-level candidates only, adjacent vertical and lateral base required',
                base=contract['base'], overlay=contract['overlay'], results=ans)


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('spec', type=Path)
    p.add_argument('-o','--out', type=Path)
    a = p.parse_args()
    cfg = json.loads(a.spec.read_text('utf-8-sig'))
    if a.out:
        dest = a.out.resolve()
        if (dest == a.spec.resolve() or dest.suffix.lower() != '.json' or
                any((a.spec.parent / r['world']).resolve() in [dest, *dest.parents] for r in cfg['saves'])):
            p.error('Use a separate .json report outside the saves')
    text = json.dumps(run(cfg, a.spec.parent), ensure_ascii=False, indent=1)+'\n'
    if a.out:
        a.out.write_text(text, encoding='utf8')
    else:
        print(text)


if __name__ == '__main__':
    main()

