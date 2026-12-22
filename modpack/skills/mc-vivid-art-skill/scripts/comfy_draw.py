"""Local ComfyUI API client for vivid concept art & seamless material master generation.

Defaults to DreamShaperXL_Turbo_v2_1.safetensors with LoRA DISABLED (--lora none)
so outputs stay crisp, painterly, and luminous without Lego/Voxel distortion.

Usage examples:
  python comfy_draw.py --health
  python comfy_draw.py --prompt "masterpiece anime fantasy RPG full body..." --width 832 --height 1216 --steps 10 --out hero.png
  python comfy_draw.py --prompt "seamless flat orthographic..." --width 512 --height 512 --steps 8 --out mat_scales.png
"""

from __future__ import annotations

import argparse
import json
import random
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
from pathlib import Path

DEFAULT_PORTS = (8188, 8000, 8189)
DEFAULT_CKPT = "DreamShaperXL_Turbo_v2_1.safetensors"
DEFAULT_NEGATIVE = (
    "grey, muddy, desaturated, dull colors, dark lighting, gloomy, gritty, dirty, fog, "
    "low contrast, lego, plastic toy, blurry, cropped, extra limbs, deformed hands, "
    "text, watermark, signature, logo, ui, hud"
)


def http_json(url: str, data: dict | None = None, timeout: int = 15) -> dict:
    body = None
    headers = {}
    if data is not None:
        body = json.dumps(data).encode("utf-8")
        headers["Content-Type"] = "application/json"
    req = urllib.request.Request(url, data=body, headers=headers)
    with urllib.request.urlopen(req, timeout=timeout) as resp:
        return json.loads(resp.read().decode("utf-8"))


def detect_server(explicit_url: str | None) -> str:
    if explicit_url:
        base = explicit_url.rstrip("/")
        http_json(f"{base}/system_stats", timeout=5)
        return base
    for port in DEFAULT_PORTS:
        base = f"http://127.0.0.1:{port}"
        try:
            http_json(f"{base}/system_stats", timeout=2)
            return base
        except Exception:
            continue
    raise RuntimeError(
        "ComfyUI server not detected on ports 8188/8000/8189. Start Comfy Desktop or pass --url."
    )


def build_sdxl_workflow(
    prompt: str,
    negative: str,
    ckpt: str,
    lora: str | None,
    lora_strength: float,
    width: int,
    height: int,
    steps: int,
    cfg: float,
    sampler: str,
    scheduler: str,
    seed: int,
    prefix: str,
) -> dict:
    wf: dict = {
        "4": {"class_type": "CheckpointLoaderSimple", "inputs": {"ckpt_name": ckpt}},
        "5": {"class_type": "EmptyLatentImage", "inputs": {"width": width, "height": height, "batch_size": 1}},
        "9": {"class_type": "SaveImage", "inputs": {"filename_prefix": prefix, "images": ["8", 0]}},
    }

    if lora:
        wf["10"] = {
            "class_type": "LoraLoader",
            "inputs": {
                "model": ["4", 0],
                "clip": ["4", 1],
                "lora_name": lora,
                "strength_model": lora_strength,
                "strength_clip": lora_strength,
            },
        }
        model_ref, clip_ref = ["10", 0], ["10", 1]
    else:
        model_ref, clip_ref = ["4", 0], ["4", 1]

    wf["6"] = {"class_type": "CLIPTextEncode", "inputs": {"text": prompt, "clip": clip_ref}}
    wf["7"] = {"class_type": "CLIPTextEncode", "inputs": {"text": negative, "clip": clip_ref}}
    wf["3"] = {
        "class_type": "KSampler",
        "inputs": {
            "model": model_ref,
            "positive": ["6", 0],
            "negative": ["7", 0],
            "latent_image": ["5", 0],
            "seed": seed,
            "steps": steps,
            "cfg": cfg,
            "sampler_name": sampler,
            "scheduler": scheduler,
            "denoise": 1.0,
        },
    }
    wf["8"] = {"class_type": "VAEDecode", "inputs": {"samples": ["3", 0], "vae": ["4", 2]}}
    return wf


def main() -> int:
    parser = argparse.ArgumentParser(description="Generate vivid concept art or seamless material masters via local ComfyUI.")
    parser.add_argument("--url", default=None, help="Explicit ComfyUI base URL, e.g. http://127.0.0.1:8188")
    parser.add_argument("--health", action="store_true", help="Check ComfyUI connectivity, GPU VRAM, and available models.")
    parser.add_argument("--prompt", default=None, help="Positive prompt.")
    parser.add_argument("--negative", default=DEFAULT_NEGATIVE, help="Negative prompt (anti-grey/anti-muddy by default).")
    parser.add_argument("--ckpt", default=DEFAULT_CKPT, help="Checkpoint filename.")
    parser.add_argument("--lora", default="none", help="Optional LoRA filename ('none' disables LoRA; default avoids Lego distortion).")
    parser.add_argument("--lora-strength", type=float, default=0.75, help="LoRA strength when enabled.")
    parser.add_argument("--width", type=int, default=832)
    parser.add_argument("--height", type=int, default=1216)
    parser.add_argument("--steps", type=int, default=10)
    parser.add_argument("--cfg", type=float, default=2.2)
    parser.add_argument("--sampler", default="dpmpp_sde")
    parser.add_argument("--scheduler", default="karras")
    parser.add_argument("--seed", type=int, default=-1)
    parser.add_argument("--out", default=None, help="Output PNG path.")
    parser.add_argument("--timeout", type=int, default=180, help="Max wait seconds.")
    args = parser.parse_args()

    try:
        base = detect_server(args.url)
    except Exception as exc:
        print(f"[ERROR] {exc}", file=sys.stderr)
        return 1

    if args.health:
        stats = http_json(f"{base}/system_stats")
        devices = stats.get("devices", [])
        dev_str = ", ".join(f"{d.get('name')} ({d.get('vram_total', 0) / 1024**3:.1f} GB)" for d in devices)
        print(f"[OK] ComfyUI online at {base} | GPU: {dev_str}")
        try:
            ckpts = http_json(f"{base}/models/checkpoints")
            loras = http_json(f"{base}/models/loras")
            print(f"Checkpoints: {ckpts}")
            print(f"LoRAs: {loras}")
        except Exception as exc:
            print(f"Model list warning: {exc}")
        return 0

    if not args.prompt:
        print("[ERROR] --prompt is required when not using --health", file=sys.stderr)
        return 2

    seed = args.seed if args.seed >= 0 else random.randint(1, 2**32 - 1)
    lora_raw = (args.lora or "").strip()
    lora = None if lora_raw.lower() in ("", "none", "off") else lora_raw
    prefix = f"vivid_art_{int(time.time())}"
    wf = build_sdxl_workflow(
        prompt=args.prompt,
        negative=args.negative,
        ckpt=args.ckpt,
        lora=lora,
        lora_strength=args.lora_strength,
        width=args.width,
        height=args.height,
        steps=args.steps,
        cfg=args.cfg,
        sampler=args.sampler,
        scheduler=args.scheduler,
        seed=seed,
        prefix=prefix,
    )

    resp = http_json(f"{base}/prompt", data={"prompt": wf})
    prompt_id = resp.get("prompt_id")
    if not prompt_id:
        print(f"[ERROR] Failed to queue prompt: {resp}", file=sys.stderr)
        return 1

    print(f"[QUEUED] prompt_id={prompt_id} seed={seed} size={args.width}x{args.height}")
    deadline = time.time() + args.timeout
    image_info = None
    while time.time() < deadline:
        time.sleep(1.2)
        hist = http_json(f"{base}/history/{prompt_id}")
        if prompt_id in hist:
            entry = hist[prompt_id]
            status = entry.get("status", {})
            if status.get("status_str") == "error":
                print(f"[ERROR] ComfyUI execution error: {json.dumps(status, ensure_ascii=False)}", file=sys.stderr)
                return 1
            for node_out in entry.get("outputs", {}).values():
                imgs = node_out.get("images")
                if imgs:
                    image_info = imgs[0]
                    break
            if image_info:
                break

    if not image_info:
        print("[ERROR] Timed out waiting for ComfyUI output.", file=sys.stderr)
        return 1

    query = urllib.parse.urlencode(
        {
            "filename": image_info["filename"],
            "subfolder": image_info.get("subfolder", ""),
            "type": image_info.get("type", "output"),
        }
    )
    out_path = Path(args.out) if args.out else Path("generated") / image_info["filename"]
    out_path.parent.mkdir(parents=True, exist_ok=True)
    with urllib.request.urlopen(f"{base}/view?{query}", timeout=30) as img_resp:
        out_path.write_bytes(img_resp.read())

    print(f"[SAVED] {out_path.resolve()} ({out_path.stat().st_size} bytes)")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
