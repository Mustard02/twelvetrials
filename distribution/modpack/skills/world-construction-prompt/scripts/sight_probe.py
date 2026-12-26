"""Read-only sightline probes for full-block grey studies. Local Java 1.21.1, requires nbtlib.
Tests voxel occlusion only. Does not check field of view, pose, walkability or perception.
Unknown cells (slabs, leaves, partial geometry) make a ray uncertain unless a later full block stops it.
"""
import argparse
import fnmatch
from functools import lru_cache
import json
from math import floor, inf, isfinite
from pathlib import Path

from plan_probe import World, EMPTY


def vec(point):
    if len(point) != 3 or not all(type(x) in (int, float) and isfinite(x) for x in point):
        raise ValueError('Expected real-valued [x,y,z] coordinates')
    if not -64 <= point[1] < 320:
        raise ValueError('Outside the tested overworld')
    return tuple(point)


def traverse(origin, end):
    """Half-open cell intervals. Exclude end cell. At exact edge/corner ties move along all tied axes."""
    p = list(map(floor, origin))
    q = tuple(map(floor, end))
    delta = [v-u for u, v in zip(origin, end)]
    sign = [(x > 0)-(x < 0) for x in delta]
    dt = [abs(1/x) if x else inf for x in delta]
    covers = [((p[i]+int(sign[i]>0))-a)/delta[i] if delta[i] else inf for i, a in enumerate(origin)]
    entry = 0
    if sum(abs(i-j) for i, j in zip(p, q)) > 65536:
        raise ValueError('Split long sight lines')
    while tuple(p) != q:
        edge = min(covers)
        if edge > entry+1e-11:
            yield tuple(p)
        if edge >= 1-1e-11:
            return
        for i, v in enumerate(covers):
            if v <= edge+1e-11:
                p[i] += sign[i]
                covers[i] += dt[i]
        entry = edge


def audit(get, spec):
    if not spec.get('solid') or not spec.get('views'):
        raise ValueError('Provide a whitelist of known opaque full blocks and at least one view')
    if not all(isinstance(spec.get(k, []), list) for k in ('solid', 'pass')):
        raise ValueError('Pass and solid are arrays of short id patterns')

    @lru_cache(None)
    def group(block):
        opaque = any(fnmatch.fnmatchcase(block, p) for p in spec['solid'])
        clear = block in EMPTY or any(fnmatch.fnmatchcase(block, p) for p in spec.get('pass', []))
        if opaque and clear:
            raise ValueError('Ambiguous visibility class for '+block)
        return 'opaque' if opaque else 'clear' if clear else 'unknown'

    result = {}
    for view in spec['views']:
        if view['id'] in result or not view.get('targets'):
            raise ValueError('Provide unique view ids and nonempty targets')
        eye = vec(view['eye'])
        rows = []
        for t in view['targets']:
            end = vec(t['p'])
            cell = tuple(map(floor, end))
            if cell == tuple(map(floor, eye)):
                raise ValueError('Eye and target share a cell')
            name = get(*cell)
            state = 'clear'
            issue = None
            if name in EMPTY or ('block' in t and name != t['block']):
                state, issue = 'missing', {'at': cell, 'block': name}
            else:
                for xyz in traverse(eye, end):
                    b = get(*xyz)
                    what = group(b)
                    if what == 'opaque':
                        state, issue = 'blocked', {'at': xyz, 'block': b}
                        break
                    if what == 'unknown' and state == 'clear':
                        state, issue = 'uncertain', {'at': xyz, 'block': b}
            rows.append(dict(target=t, block=name, state=state, witness=issue))
        result[view['id']] = dict(eye=eye,
            counts={k: sum(row['state'] == k for row in rows)
                    for k in ('clear', 'blocked', 'uncertain', 'missing')}, rays=rows)
    return result


def main():
    ap = argparse.ArgumentParser(description=__doc__)
    ap.add_argument('world', type=Path)
    ap.add_argument('spec', type=Path)
    ap.add_argument('-o', '--out', type=Path)
    a = ap.parse_args()
    if a.out and (a.out.suffix.lower() != '.json' or a.out.resolve() in (a.world.resolve(), a.spec.resolve())
                  or (a.world.is_dir() and a.world.resolve() in a.out.resolve().parents)):
        ap.error('Select a separate .json report outside the save')
    w = World(a.world)
    try:
        observations = audit(w.get, json.loads(a.spec.read_text('utf-8-sig')))
    finally:
        w.close()
    data = json.dumps(observations, ensure_ascii=False, indent=1)
    if a.out:
        a.out.write_text(data+'\n', encoding='utf8')
    else:
        print(data)


if __name__ == '__main__':
    main()

