"""Evenly sampled 3D stations for railings, cornices, ribs, cloth edges and limb studies.
Input: JSON points in fixed [x, y, z] order, count, optional up, closed, roll_degrees.
No world edits. See references/erosion/checks.md for limits and examples.
"""
import argparse
from bisect import bisect_left
import json
from math import atan2, ceil, cos, dist, isfinite, radians, sin, sqrt
from pathlib import Path


def add(a, b):
    return tuple(x+y for x, y in zip(a, b))


def sub(a, b):
    return tuple(x-y for x, y in zip(a, b))


def mul(a, k):
    return tuple(x*k for x in a)


def dot(a, b):
    return sum(x*y for x, y in zip(a, b))


def cross(a, b):
    x, y, z = a
    u, v, w = b
    return y*w-z*v, z*u-x*w, x*v-y*u


def norm(a):
    m = dot(a, a)
    if m < 1e-14:
        raise ValueError('Coincident samples or reversal. Split the path at the cusp.')
    return mul(a, 1/sqrt(m))


def vector(a):
    if len(a) != 3 or not all(isinstance(x, (int, float)) and isfinite(x) for x in a):
        raise ValueError('Expected a finite xyz triple')
    return tuple(float(i) for i in a)


def mix(a, b, t):
    return add(mul(a, 1-t), mul(b, t))


def cubic(a, b, c, d, n):
    # Centripetal Catmull-Rom via nested interpolation over chord-root intervals.
    i, j, k = (sqrt(dist(u, v)) for u, v in ((a, b), (b, c), (c, d)))
    if min(i, j, k) < 1e-6:
        raise ValueError('Remove duplicate adjacent control points')
    for f in range(n):
        t = j*f/n
        ab = mix(a, b, (t+i)/i)
        bc = mix(b, c, t/j)
        cd = mix(c, d, (t-j)/k)
        left = mix(ab, bc, (t+i)/(j+i))
        right = mix(bc, cd, t/(j+k))
        yield mix(left, right, t/j)


def reflect(a, normal):
    return sub(a, mul(normal, 2*dot(a, normal)/dot(normal, normal)))


def transport(a, b, t1, t2, u):
    edge = sub(b, a)
    if dot(edge, edge) < 1e-14:
        raise ValueError('Coincident frame stations')
    v = reflect(u, edge)
    side = sub(t2, reflect(t1, edge))
    if dot(side, side) > 1e-14:
        v = reflect(v, side)
    return norm(sub(v, mul(t2, dot(v, t2))))


def solve(points, count, up=(0, 1, 0), closed=False, roll_degrees=0, resolution=8):
    """Return count stations, omitting the repeated endpoint on loops."""
    pts = [vector(q) for q in points]
    up = norm(vector(up))
    if type(closed) is not bool or type(count) is not int or count < (3 if closed else 2):
        raise ValueError('An open path needs at least two stations. A closed path needs three.')
    if len(pts) < (3 if closed else 2) or not 1 <= resolution <= 128:
        raise ValueError('Insufficient control points or unsuitable resolution')
    if not isfinite(roll_degrees) or (closed and abs(roll_degrees/360-round(roll_degrees/360)) > 1e-7):
        raise ValueError('A closed frame requires a whole number of turns')
    if closed:
        ext = pts[-1:]+pts+pts[:2]
    else:
        ext = [sub(mul(pts[0], 2), pts[1])] + pts + [sub(mul(pts[-1], 2), pts[-2])]
    dense = []
    for i in range(len(ext)-3):
        n = max(12, ceil(dist(ext[i+1], ext[i+2])*resolution))
        if len(dense)+n > 1000000 or count > 100000:
            raise ValueError('Split the work into smaller local pieces')
        dense.extend(cubic(*ext[i:i+4], n))
    dense.append(pts[0] if closed else pts[-1])
    s = [0.0]
    for a, b in zip(dense, dense[1:]):
        s.append(s[-1]+dist(a, b))
    length = s[-1]
    tangents = []
    for idx, pos in enumerate(dense):
        x = dense[idx-1] if idx else dense[-2] if closed else pos
        y = dense[idx+1] if idx+1 < len(dense) else dense[1] if closed else pos
        tangents.append(norm(sub(y, x)))
    t0 = tangents[0]
    if abs(dot(up, t0)) > .999:
        up = min(((1, 0, 0), (0, 1, 0), (0, 0, 1)), key=lambda a: abs(dot(a, t0)))
    normals = [norm(sub(up, mul(t0, dot(t0, up))))]
    for i in range(len(s)-1):
        normals.append(transport(dense[i], dense[i+1], tangents[i], tangents[i+1], normals[-1]))
    angle = radians(roll_degrees)
    if closed:
        angle += atan2(dot(t0, cross(normals[-1], normals[0])), dot(normals[-1], normals[0]))
    ans, visited, dup = [], {}, []
    n = count if closed else count-1
    for i in range(count):
        z = length*(i/n)
        k = max(1, min(len(s)-1, bisect_left(s, z)))
        f = (z-s[k-1])/(s[k]-s[k-1])
        p = mix(dense[k-1], dense[k], f)
        t = norm(mix(tangents[k-1], tangents[k], f))
        q = mix(normals[k-1], normals[k], f)
        u = norm(sub(q, mul(t, dot(q, t))))
        v = cross(t, u)
        w = angle*(i/n)
        u = add(mul(u, cos(w)), mul(v, sin(w)))
        cell = tuple(round(a) for a in p)
        if cell in visited:
            dup.append([visited[cell], i])
        else:
            visited[cell] = i
        ans.append(dict(s=z, p=p, tangent=t, normal=u, side=cross(t, u), cell=cell))
    return dict(length=length, step=length/n, rounded_duplicates=dup, stations=ans)


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('spec', type=Path)
    p.add_argument('-o', '--output', type=Path)
    a = p.parse_args()
    if a.output and (a.output.suffix.lower() != '.json' or a.output.resolve() == a.spec.resolve()):
        p.error('Use a separate .json report')
    s = json.dumps(solve(**json.loads(a.spec.read_text('utf-8-sig'))), indent=1)
    if a.output:
        a.output.write_text(s+'\n', encoding='utf-8')
    else:
        print(s)


if __name__ == '__main__':
    main()

