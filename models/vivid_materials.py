"""Shared vibrant ComfyUI seamless material loader & sampler for Twelve Trials 512x512 HD textures.

All 10 masters live in d:/antigravity/Work/assets/materials/ and are pre-verified
seamless, gap-free, bright, and high-clarity (zero muddy/grey desaturation).
"""

from __future__ import annotations

from pathlib import Path
from PIL import Image, ImageEnhance

MAT_DIR = Path(r"d:\antigravity\Work\assets\materials")

_CACHE: dict[tuple[str, int, int, int], tuple[object, tuple[int, int]]] = {}


def get_tile(
    name: str,
    size: tuple[int, int] = (64, 64),
    rotate_deg: int = 0,
    sat: float = 1.0,
    bright: float = 1.0,
    contrast: float = 1.0,
):
    """Return (pixel_access, (tw, th)) for a cached resized seamless ComfyUI material tile."""
    key = (name, size[0], size[1], rotate_deg, round(sat, 2), round(bright, 2), round(contrast, 2))
    if key in _CACHE:
        return _CACHE[key]
    p = MAT_DIR / f"mat_{name}.png"
    im = Image.open(p).convert("RGBA")
    if rotate_deg:
        im = im.rotate(rotate_deg, expand=False)
    if sat != 1.0:
        im = ImageEnhance.Color(im).enhance(sat)
    if bright != 1.0:
        im = ImageEnhance.Brightness(im).enhance(bright)
    if contrast != 1.0:
        im = ImageEnhance.Contrast(im).enhance(contrast)
    im = im.resize(size, Image.Resampling.LANCZOS)
    val = (im.load(), im.size)
    _CACHE[key] = val
    return val


def sample(tile, x: int, y: int, ox: int = 0, oy: int = 0) -> tuple[int, int, int, int]:
    px, (tw, th) = tile
    return px[(x + ox) % tw, (y + oy) % th]


def blend_rgba(c1, c2, t: float) -> tuple[int, int, int, int]:
    t = max(0.0, min(1.0, t))
    return (
        int(c1[0] + (c2[0] - c1[0]) * t),
        int(c1[1] + (c2[1] - c1[1]) * t),
        int(c1[2] + (c2[2] - c1[2]) * t),
        int(c1[3] + (c2[3] - c1[3]) * t),
    )


def scale_rgb(c, factor: float) -> tuple[int, int, int, int]:
    return (
        max(0, min(255, int(c[0] * factor))),
        max(0, min(255, int(c[1] * factor))),
        max(0, min(255, int(c[2] * factor))),
        c[3],
    )
