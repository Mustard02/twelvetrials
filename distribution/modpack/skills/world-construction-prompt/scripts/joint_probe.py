"""Inspect specified adjacent cells in a Java 1.21.1 save against a local vanilla client JAR.

All distances are in sixteenths of a block. Only axis-aligned element envelopes of
deterministic JSON models are covered. A positive gap disproves direct contact.
Touching envelopes alone do not prove a rendered join, collision, support or stability.
Requires nbtlib and plan_probe.py. No asset export, edits or network access.
"""
import argparse
from functools import lru_cache
import json
import math
from pathlib import Path
from zipfile import ZipFile

from plan_probe import World, EMPTY


class Unsupported(Exception):
    pass


def allow(when, props):
    if 'OR' in when:
        return any(allow(test, props) for test in when['OR'])
    if 'AND' in when:
        return all(allow(test, props) for test in when['AND'])
    for k, s in when.items():
        if k not in props or s.startswith('!'):
            raise Unsupported('unhandled model selector')
        if props[k] not in s.split('|'):
            return False
    return True


def rotate(p, x, y):
    # blockstate rotations are clockwise quarter turns, first X, then Y
    a, b, c = p
    for _ in range(x // 90):
        b, c = c, 16-b
    for _ in range(y // 90):
        a, c = 16-c, a
    return a, b, c


def placed(lo, hi, rx, ry):
    if (rx % 90) or (ry % 90):
        raise Unsupported('not a quarter turn')
    a = rotate(lo, rx % 360, ry % 360)
    b = rotate(hi, rx % 360, ry % 360)
    return tuple((min(p, q), max(p, q)) for p, q in zip(a, b))


class Models:
    def __init__(self, jar):
        self.jar = jar

    @lru_cache(1024)
    def read(self, family, name):
        name = name.removeprefix('minecraft:')
        if ':' in name:
            raise Unsupported('external namespace')
        try:
            return json.loads(self.jar.read('assets/minecraft/'+family+'/'+name+'.json'))
        except KeyError as exc:
            raise Unsupported('no vanilla JSON for '+name) from exc

    def parts(self, name):
        for _ in range(32):
            src = self.read('models', name)
            if 'elements' in src:
                return src['elements']
            if not src.get('parent'):
                break
            name = src['parent']
        raise Unsupported('non-static or special renderer')

    @lru_cache(2048)
    def shape(self, cell):
        name, attributes = cell
        if name in EMPTY:
            return ()
        if name in {'water', 'lava', 'light', 'barrier', 'moving_piston'}:
            raise Unsupported('invisible, liquid or dynamic')
        p = dict(attributes)
        if p.get('waterlogged') == 'true':
            raise Unsupported('fluid geometry')
        data = self.read('blockstates', name)
        pieces = []
        for k, m in data.get('variants', {}).items():
            if not k or allow(dict(v.split('=') for v in k.split(',')), p):
                pieces.append(m)
        for part in data.get('multipart', []):
            if allow(part.get('when', {}), p):
                pieces.append(part['apply'])
        boxes = []
        for m in pieces:
            if isinstance(m, list):
                if len(m) != 1:
                    raise Unsupported('weighted model')
                m = m[0]
            for e in self.parts(m['model']):
                if e.get('rotation', {}).get('angle'):
                    raise Unsupported('rotated element')
                boxes.append(placed(e['from'], e['to'], m.get('x', 0), m.get('y', 0)))
        if not boxes:
            raise Unsupported('no static elements')
        return tuple(boxes)


def measure(a, b, delta):
    if not a or not b:
        return {'status': 'empty'}
    distance, dimension = math.inf, -1
    for first in a:
        for second in b:
            overlap = [min(q, s+16*t) - max(p, r+16*t)
                       for (p, q), (r, s), t in zip(first, second, delta)]
            distance = min(distance, math.sqrt(sum(min(0, v)**2 for v in overlap)))
            if min(overlap) >= -1e-6:
                dimension = max(dimension, sum(v > 1e-6 for v in overlap))
    return dict(status='gap' if distance > 1e-6 else 'envelope_touch',
                distance_16=round(distance, 5), overlap_axes=dimension if dimension >= 0 else None)


def check(world, models, case):
    a, b = case['a'], case['b']
    if any(len(p) != 3 or any(type(i) is not int for i in p) or not -64 <= p[1] < 320 for p in (a, b)):
        raise ValueError('Expected valid integer [x,y,z] positions')
    delta = [j-i for i, j in zip(a, b)]
    if sum(abs(t) for t in delta) != 1:
        raise ValueError('Each pair needs two face-adjacent cells')
    c1, c2 = world.get(*a), world.get(*b)
    result = dict(id=case['id'], a=a, b=b,
                  blocks=[[n, dict(props)] for n, props in (c1, c2)])
    try:
        result.update(measure(models.shape(c1), models.shape(c2), delta))
    except Unsupported as exc:
        result.update(status='unknown', reason=str(exc))
    return result


def run(path, jar, spec):
    if not spec.get('pairs') or len({c['id'] for c in spec['pairs']}) != len(spec['pairs']):
        raise ValueError('Need adjacent pairs with unique ids')
    w = World(path, full=True)
    try:
        with ZipFile(jar) as zf:
            version = json.loads(zf.read('version.json'))
            if version.get('id') != '1.21.1':
                raise ValueError('Use the vanilla 1.21.1 client JAR')
            models = Models(zf)
            cases = [check(w, models, c) for c in spec['pairs']]
    finally:
        w.close()
    return dict(units='1/16 block', scope='JSON element envelopes only, no collision or opacity test',
                separate=sum(c['status'] in {'gap', 'empty'} for c in cases),
                unknown=sum(c['status'] == 'unknown' for c in cases), pairs=cases)


def main():
    ap = argparse.ArgumentParser(description=__doc__)
    for name in ('world', 'client_jar', 'spec'):
        ap.add_argument(name, type=Path)
    ap.add_argument('-o', '--output', type=Path)
    args = ap.parse_args()
    if args.output and (args.output.suffix.lower() != '.json' or
                        args.output.resolve() in (args.world.resolve(), args.client_jar.resolve(), args.spec.resolve()) or
                        (args.world.is_dir() and args.world.resolve() in args.output.resolve().parents)):
        ap.error('Use a separate .json report outside the save')
    r = run(args.world, args.client_jar, json.loads(args.spec.read_text('utf-8-sig')))
    s = json.dumps(r, ensure_ascii=False, indent=2)
    if args.output:
        args.output.write_text(s+'\n', encoding='utf-8')
    else:
        print(s)
    if r['separate'] or r['unknown']:
        raise SystemExit(1)


if __name__ == '__main__':
    main()

