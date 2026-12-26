---
name: mc-vivid-art-skill
description: >-
  Use this skill whenever the user asks to generate, refine, or brainstorm concept art,
  character/Boss/NPC/dragon-girl designs, multi-variant comparison sheets, or seamless
  orthographic game texture material masters (for Minecraft 512x512 Bedrock box_uv models)
  using local ComfyUI, comfyui-mcp, or image generation tools. Encodes the user's vivid,
  high-clarity, non-muddy aesthetic preferences, prompt translation rules, visual QC gates,
  and Python baking/remapping scripts.
---

# MC Vivid Art Skill (`mc-vivid-art-skill`)

End-to-end visual generation, prompt translation, and seamless material-master workflow for Minecraft Boss/NPC concept art and `512×512` 2× HD GeckoLib textures driven by local **ComfyUI** (`DreamShaperXL_Turbo_v2_1.safetensors` on RTX 5060 8GB) or **comfyui-mcp**.

## Non-Negotiable Aesthetic Rules (Always Apply First)

1. **绝不灰扑扑（Zero Muddy / Desaturated Grey）**：
   - 色彩必须**明快通透、高净度、高对比度、宝石质感**（纯净暖金、鲜明海晶青碧、皇家绯红、洁净亮白/白玉、冷蓝高光精锻钢、鲜活暖金/青蓝羽毛）。
   - **禁止**在后处理或烘焙脚本中对母版施加压暗去饱和滤镜（如 `Color < 0.9` 或 `Brightness < 0.9`）。
2. **拒绝塑料乐高玩具感（Disable `VoxelXL` by Default）**：
   - 生成概念图与材质母版一律保持 `--lora none`。先出精致通透的奇幻/二次元游戏原画或手绘材质，再在 Blockbench/GeckoLib 建模阶段转译为协调的体素比例。
3. **拒绝廉价网游荧光（Restrained, Luminous Glow）**：
   - 发光遮罩（`_glowmask.png`）仅点缀眼瞳、核心宝石、细微符文脉络与鳍尖/刃锋；避免整片高饱和刺眼 RGB 色块。
4. **先定稿再建模（Design Lock Before 3D Build）**：
   - 新角色/大改造型先用 ComfyUI 产出 **3 版风格分明的概念图 + 三栏汇总对比图**，由用户挑选定稿后再开始写 3D 模型与贴图脚本，避免反复大改产生垃圾文件。
5. **严格遵守用户结构否决项**：
   - 将用户口语需求（如「不要翅膀」「龙头鱼身」「守卫者改龙娘」「不要臃肿、眼睛清晰可见」「带龙翼 + 龙尾」）逐条转化为正向结构词与负向排除词，不得擅自保留被否决元素。

> 详细审美档案与中英提示词转译映射见 [aesthetic-preferences.md](./references/aesthetic-preferences.md)。

---

## Step 0: Engine Health Check

Prioritize **local ComfyUI** (unlimited quota, ~5–15s per image on RTX 5060 8GB):

```powershell
python .agents/skills/mc-vivid-art-skill/scripts/comfy_draw.py --health
```

- **Option 1 (CLI, fastest & most deterministic for batch jobs)**: Use [comfy_draw.py](./scripts/comfy_draw.py) (auto-detects `127.0.0.1:8188 / 8000 / 8189`, defaults to `DreamShaperXL_Turbo_v2_1.safetensors`, `--lora none`).
- **Option 2 (`comfyui-mcp` server)**: Follow `list_tools` → `describe_tool` → `call_tool` (see [comfyui-mcp-and-baking.md](./references/comfyui-mcp-and-baking.md)).
- **Fallback**: If ComfyUI Desktop is offline, ask the user to start Comfy Desktop or fall back to the `image-generator` subagent.

---

## Workflow A: Concept Art & 3-Variant Comparison

Use when designing a new Boss, NPC, Dragon-Girl, or major redesign.

1. **Translate user intent into 3 distinct, vivid directions** (e.g., contrasting signature jewel palettes & silhouettes while honoring every hard structural constraint).
   - Humanoid / Dragon-Girl full-body portraits: `--width 832 --height 1216 --steps 10 --cfg 2.2 --lora none`
   - Creatures / Serpentine Bosses / Scenes: `--width 1024 --height 1024` or `--width 1344 --height 768`
   - Always include the anti-grey negative prompt from [prompt-cookbook.md](./references/prompt-cookbook.md).
2. **Generate all 3 variants** via [comfy_draw.py](./scripts/comfy_draw.py).
3. **Visually inspect EVERY generated image** with `read_file` (verify bright clarity, uncropped head-to-toe silhouette, zero deformed extra limbs, zero ignored constraints). Regenerate any failed image immediately.
4. **Stitch a labeled 3-panel comparison sheet** with [make_sheet.py](./scripts/make_sheet.py):
   ```powershell
   python .agents/skills/mc-vivid-art-skill/scripts/make_sheet.py --mode row --out compare.png `
     "A: Theme A=concept_A.png" "B: Theme B=concept_B.png" "C: Theme C=concept_C.png"
   ```
5. **Present the comparison sheet + individual links** to the user and lock the chosen direction before building 3D geometry. Archive the winning concept into `assets/concepts/`.

---

## Workflow B: Seamless Material Masters & 512×512 Texture Baking

**Golden Rule**: NEVER ask a diffusion model to draw an entire UV texture sheet directly (UV slots will misalign). Instead, generate **flat orthographic seamless single-material masters (`512×512`)** and sample them per Bedrock `box_uv` face in Python.

1. **Generate `512×512` orthographic material masters** (`--steps 8 --cfg 2.2 --lora none`) using the proven gap-free templates in [prompt-cookbook.md](./references/prompt-cookbook.md).
2. **MANDATORY Visual QC Gate**: Stitch all candidate tiles into a contact sheet using [make_sheet.py](./scripts/make_sheet.py) (`--mode grid`) and inspect it with `read_file`.
   - **Reject & fix immediately** if a tile has: black/empty background gaps between feathers/gems, scattered floating objects (avoid the word `gemstone`; use `solid glacier/mineral wall surface`), square tile grids, ornate frames, or an accidental character/knight standing inside the frame!
3. **Smart Recovery via Crop / HSV Remapping** ([remap_material.py](./scripts/remap_material.py)):
   - If a hammered metal plate has an ornate border, crop the clean center plate (`--crop`).
   - Once you have a **100% dense, gap-free geometric master** (e.g., overlapping dragon scales, dense bird plumage, brushed metal plate), derive color variants via HSV remapping instead of rolling the dice on diffusion gaps!
   ```powershell
   # Example: derive crimson dragon scales from verified vivid prismarine scales
   python .agents/skills/mc-vivid-art-skill/scripts/remap_material.py `
     --in mat_prismarine_scales_vivid.png --out mat_crimson_dragon_scales.png `
     --target-hue 0.985 --val-hue-shift 0.08 --sat 1.15 --val 0.98 --lift 0.02
   ```
4. **Archive verified masters** into `assets/materials/mat_<name>.png` (never leave model scripts coupled to temporary ComfyUI output filenames like `ComfyUI_00007_.png`).
5. **Bake & Verify**: Sample tiles in Python using verified Bedrock `box_uv` orientations (`256×256` UV / `512×512` PNG + Glowmask), run 0-OOB UV checks, render 4-angle previews, and visually inspect every preview before building the Mod Jar.

---

## References & Helpers

- **Aesthetic Profile & Prompt Translation Rules**: [references/aesthetic-preferences.md](./references/aesthetic-preferences.md)
- **Proven Prompt Cookbook (Concepts + 10 Material Masters)**: [references/prompt-cookbook.md](./references/prompt-cookbook.md)
- **ComfyUI MCP & Bedrock `box_uv` Baking Integration**: [references/comfyui-mcp-and-baking.md](./references/comfyui-mcp-and-baking.md)
- **Scripts**: [comfy_draw.py](./scripts/comfy_draw.py) · [make_sheet.py](./scripts/make_sheet.py) · [remap_material.py](./scripts/remap_material.py)
