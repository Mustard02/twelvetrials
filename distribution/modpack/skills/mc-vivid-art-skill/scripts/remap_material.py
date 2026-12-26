"""Crop and HSV-remap verified gap-free ComfyUI material masters into vivid color variants.

When diffusion produces a 100% seamless geometric master (e.g. overlapping scales,
dense bird feathers, hammered brushed metal), use this script to derive clean,
gap-free color variants with zero dark background voids or stray objects.

Examples:
  # Clean center crop of framed gold plate
  python remap_material.py --in mat_radiant_gold_armor.png --out mat_gold_plate_clean.png --crop 148,160,364,352 --resize 256 --sat 1.18 --val 1.12

  # Derive crimson dragon scales from verified prismarine scales
  python remap_material.py --in mat_prismarine_scales_vivid.png --out mat_crimson_dragon_scales.png --target-hue 0.985 --val-hue-shift 0.08 --sat 1.15 --val 0.98 --lift 0.02

  # Derive sunlit golden feathers from verified dense teal feathers
  python remap_material.py --in mat_teal_slate_feathers.png --out mat_golden_bird_feathers.png --target-hue 0.095 --val-hue-shift 0.035 --sat 1.08 --val 1.14 --lift 0.06
"""

from __future__ import annotations

import argparse
import colorsys
from pathlib import Path
from PIL import Image


def main() -> int:
    parser = argparse.ArgumentParser(description="Crop and HSV-remap seamless ComfyUI material masters.")
    parser.add_argument("--in", dest="inp", required=True, help="Source verified seamless PNG.")
    parser.add_argument("--out", required=True, help="Output PNG path.")
    parser.add_argument("--crop", default=None, help="Optional center crop box 'x0,y0,x1,y1'.")
    parser.add_argument("--resize", type=int, default=0, help="Optional square output size (e.g. 256 or 512).")
    parser.add_argument("--target-hue", type=float, default=None, help="Override base hue in [0.0, 1.0] (e.g. 0.0=red, 0.11=gold, 0.50=cyan, 0.61=cobalt).")
    parser.add_argument("--hue-shift", type=float, default=0.0, help="Relative hue shift in [-1.0, 1.0] when --target-hue is unset.")
    parser.add_argument("--val-hue-shift", type=float, default=0.0, help="Optional highlight hue warmth/coolness shift proportional to pixel luminance.")
    parser.add_argument("--sat", type=float, default=1.0, help="Saturation multiplier (keep >= 0.95 for vivid non-muddy look, except dark cobalt steel).")
    parser.add_argument("--val", type=float, default=1.0, help="Brightness/value multiplier.")
    parser.add_argument("--lift", type=float, default=0.0, help="Additive value lift to keep shadows clean and non-muddy.")
    args = parser.parse_args()

    im = Image.open(args.inp).convert("RGB")
    if args.crop:
        box = tuple(int(v.strip()) for v in args.crop.split(","))
        if len(box) != 4:
            raise SystemExit("--crop must have 4 integers: x0,y0,x1,y1")
        im = im.crop(box)
    if args.resize > 0:
        im = im.resize((args.resize, args.resize), Image.Resampling.LANCZOS)

    px = im.load()
    w, h = im.size
    for y in range(h):
        for x in range(w):
            r, g, b = px[x, y]
            hh, s, v = colorsys.rgb_to_hsv(r / 255.0, g / 255.0, b / 255.0)
            if args.target_hue is not None:
                nh = (args.target_hue + args.val_hue_shift * max(0.0, v - 0.45)) % 1.0
            else:
                nh = (hh + args.hue_shift + args.val_hue_shift * max(0.0, v - 0.45)) % 1.0
            ns = max(0.0, min(1.0, s * args.sat))
            nv = max(0.0, min(1.0, v * args.val + args.lift))
            nr, ng, nb = colorsys.hsv_to_rgb(nh, ns, nv)
            px[x, y] = (int(nr * 255), int(ng * 255), int(nb * 255))

    out = Path(args.out)
    out.parent.mkdir(parents=True, exist_ok=True)
    im.save(out)
    print(f"[REMAPPED] {out.resolve()} ({im.size[0]}x{im.size[1]})")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
