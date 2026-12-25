"""Stitch labeled comparison sheets (row), material QC contact sheets (grid), or showcase stacks (stack).

Usage examples:
  python make_sheet.py --mode row --out compare.png "A: Emerald=a.png" "B: Azure=b.png" "C: Crimson=c.png"
  python make_sheet.py --mode grid --cols 5 --tile-size 200 --out materials_qc.png mat_*.png
  python make_sheet.py --mode stack --width 1600 --dark --out showcase.png "1. Boss A=a.png" "2. Boss B=b.png"
"""

from __future__ import annotations

import argparse
import glob
import math
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont


def load_font(size: int):
    for candidate in (
        r"C:\Windows\Fonts\segoeuib.ttf",
        r"C:\Windows\Fonts\arialbd.ttf",
        "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
    ):
        if Path(candidate).exists():
            try:
                return ImageFont.truetype(candidate, size)
            except Exception:
                pass
    return ImageFont.load_default()


def parse_items(raw_items: list[str]) -> list[tuple[str, Path]]:
    parsed: list[tuple[str, Path]] = []
    for raw in raw_items:
        if "=" in raw:
            label, path_s = raw.split("=", 1)
            parsed.append((label.strip(), Path(path_s.strip())))
        else:
            matches = sorted(glob.glob(raw))
            if matches:
                for m in matches:
                    p = Path(m)
                    parsed.append((p.stem, p))
            else:
                p = Path(raw)
                parsed.append((p.stem, p))
    return parsed


def build_row(items: list[tuple[str, Path]], tile_w: int, tile_h: int, dark: bool) -> Image.Image:
    pad, hdr = 24, 60
    bg = (22, 26, 36) if dark else (245, 248, 252)
    fg = (255, 234, 170) if dark else (25, 35, 50)
    border = (60, 70, 90) if dark else (190, 200, 215)
    canvas = Image.new("RGB", (pad * (len(items) + 1) + tile_w * len(items), hdr + tile_h + pad), bg)
    draw = ImageDraw.Draw(canvas)
    font = load_font(26)
    for idx, (label, path) in enumerate(items):
        im = Image.open(path).convert("RGB").resize((tile_w, tile_h), Image.Resampling.LANCZOS)
        x = pad + idx * (tile_w + pad)
        canvas.paste(im, (x, hdr))
        draw.rectangle([x, hdr, x + tile_w, hdr + tile_h], outline=border, width=2)
        draw.text((x + 8, 16), label, fill=fg, font=font)
    return canvas


def build_grid(items: list[tuple[str, Path]], cols: int, tile_sz: int, dark: bool) -> Image.Image:
    rows = math.ceil(len(items) / cols)
    pad, hdr = 12, 24
    bg = (22, 26, 36) if dark else (245, 248, 252)
    fg = (255, 234, 170) if dark else (20, 30, 45)
    canvas = Image.new("RGB", (cols * (tile_sz + pad) + pad, rows * (tile_sz + hdr + pad) + pad), bg)
    draw = ImageDraw.Draw(canvas)
    font = load_font(14)
    for idx, (label, path) in enumerate(items):
        r, c = divmod(idx, cols)
        x = pad + c * (tile_sz + pad)
        y = pad + r * (tile_sz + hdr + pad)
        im = Image.open(path).convert("RGB").resize((tile_sz, tile_sz), Image.Resampling.LANCZOS)
        canvas.paste(im, (x, y + hdr))
        draw.text((x + 2, y + 4), label, fill=fg, font=font)
    return canvas


def build_stack(items: list[tuple[str, Path]], target_w: int, dark: bool) -> Image.Image:
    pad, hdr = 16, 38
    bg = (20, 24, 34) if dark else (245, 248, 252)
    fg = (255, 232, 165) if dark else (25, 35, 50)
    resized = []
    total_h = pad
    for label, path in items:
        im = Image.open(path).convert("RGB")
        nh = int(im.height * (target_w / im.width))
        resized.append((label, im.resize((target_w, nh), Image.Resampling.LANCZOS)))
        total_h += hdr + nh + pad
    canvas = Image.new("RGB", (target_w + pad * 2, total_h), bg)
    draw = ImageDraw.Draw(canvas)
    font = load_font(22)
    y = pad
    for label, im in resized:
        draw.text((pad + 4, y + 6), label, fill=fg, font=font)
        y += hdr
        canvas.paste(im, (pad, y))
        y += im.height + pad
    return canvas


def main() -> int:
    parser = argparse.ArgumentParser(description="Stitch concept art comparisons or material QC sheets.")
    parser.add_argument("--mode", choices=("row", "grid", "stack"), default="row")
    parser.add_argument("--out", required=True, help="Output PNG path.")
    parser.add_argument("--width", type=int, default=624, help="Tile width (row) or total width (stack).")
    parser.add_argument("--height", type=int, default=912, help="Tile height (row mode).")
    parser.add_argument("--cols", type=int, default=3, help="Column count (grid mode).")
    parser.add_argument("--tile-size", type=int, default=220, help="Square tile size (grid mode).")
    parser.add_argument("--dark", action="store_true", help="Use dark studio canvas background.")
    parser.add_argument("items", nargs="+", help="Image paths or 'Label=path.png' specs.")
    args = parser.parse_args()

    items = parse_items(args.items)
    if not items:
        raise SystemExit("No input images found.")

    if args.mode == "row":
        sheet = build_row(items, args.width, args.height, args.dark)
    elif args.mode == "grid":
        sheet = build_grid(items, args.cols, args.tile_size, args.dark)
    else:
        sheet = build_stack(items, args.width, args.dark)

    out = Path(args.out)
    out.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(out)
    print(f"[SHEET SAVED] {out.resolve()} ({sheet.size[0]}x{sheet.size[1]})")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
