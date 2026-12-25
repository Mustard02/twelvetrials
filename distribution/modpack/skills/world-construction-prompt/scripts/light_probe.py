"""Describe grouped screen-space values. Read-only images, custom normalized zones, no aesthetic score.
Requires Pillow. See references/erosion/checks.md. sRGB proxies, not radiometric measurements.
"""
import argparse
import json
from pathlib import Path
from PIL import Image, ImageOps


def zone(im, rect):
    x, y, u, v = rect
    if not (0 <= x < u <= 1 and 0 <= y < v <= 1):
        raise ValueError(f'Expected x0,y0,x1,y1 in [0,1], got {rect}')
    w, h = im.size
    area = tuple(round(a*b) for a, b in zip(rect, (w, h, w, h)))
    if area[2] == area[0] or area[3] == area[1]:
        raise ValueError('Subpixel sample')
    return im.crop(area)


def stats(im):
    # JPEG/PNG assumed to be opaque sRGB. Do not accept uncomposited transparency.
    lum = im.convert('L', (.2126, .7152, .0722, 0))
    n = im.width * im.height

    def mean(v):
        return sum(i * k for i, k in enumerate(v.histogram())) / n

    def percentile(p):
        hits = 0
        for i, k in enumerate(lum.histogram()):
            hits += k
            if hits >= p * n:
                return i

    r, g, b = map(mean, im.split())
    low, high = percentile(.1), percentile(.9)
    return {'mean': round(mean(lum), 2), 'median': percentile(.5), 'p10': low,
            'p90': high, 'spread': high-low, 'red_minus_blue': round(r-b, 2),
            'samples': n}


def measure(image, spec, root):
    path = root / image['file']
    with Image.open(path) as v:
        pic = ImageOps.exif_transpose(v)
        if 'crop' in image:
            x, y, u, w = image['crop']
            if not (0 <= x < u <= pic.width and 0 <= y < w <= pic.height):
                raise ValueError('Crop outside source')
            pic = pic.crop(image['crop'])
        if pic.convert('RGBA').getchannel('A').getextrema()[0] < 255:
            raise ValueError('Supply opaque images')
        pic = pic.convert('RGB')
    zones = dict(spec['zones'])
    for k, v in image.get('aligned_zones', {}).items():
        if k not in zones:
            raise KeyError(k)
        zones[k] = v
    chart = {k: stats(zone(pic, r)) for k, r in zones.items()}
    differences = []
    for a, b in spec.get('pairs', []):
        differences.append({'a': a, 'b': b, 'median_delta': chart[a]['median'] - chart[b]['median'],
                            'spread_delta': chart[a]['spread'] - chart[b]['spread']})
    return dict(size=list(pic.size), rectangles=zones, measurements=chart,
                brightest_first=sorted(chart, key=lambda k: -chart[k]['median']),
                differences=differences)


def review(spec, root):
    results = {}
    for item in spec['images']:
        name = item['name']
        if name in results:
            raise ValueError('Duplicate image name')
        results[name] = measure(item, spec, root)
    return results


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('contract', type=Path)
    parser.add_argument('-o', '--out', type=Path)
    args = parser.parse_args()
    if args.out and (args.out.resolve() == args.contract.resolve() or args.out.suffix.lower() != '.json'):
        parser.error('Use a separate .json report')
    results = review(json.loads(args.contract.read_text('utf-8-sig')), args.contract.parent)
    report = json.dumps(results, indent=2, ensure_ascii=False)
    if args.out:
        args.out.write_text(report + '\n', 'utf8')
    else:
        print(report)


if __name__ == '__main__':
    main()

