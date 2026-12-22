# ComfyUI MCP 双引擎接入与 Minecraft `512×512` 烘焙规范

## 1. 本地 ComfyUI 双引擎调用方式

### 引擎 A：`scripts/comfy_draw.py`（推荐用于批量出图与脚本化流水线）
- 自动探测 `127.0.0.1:8188 / 8000 / 8189`，无需额外配置。
- 直接保存到任意目标路径（`--out`），天然适配多方案并行/批量循环与 PowerShell 流水线。
- 依赖极简：仅需 Python 标准库（`make_sheet.py` 和 `remap_material.py` 仅需 `Pillow`）。

### 引擎 B：`comfyui-mcp`（适合交互式探索、自定义节点工作流与动态查询）
当工作区已接入 `comfyui` MCP 服务器（如 `comfyui-mcp`）时，按以下三步调用：
1. `call_mcp_tool(ServerName="comfyui", ToolName="list_tools", Arguments={})` 发现工具目录。
2. `call_mcp_tool(ServerName="comfyui", ToolName="describe_tool", Arguments={"name": "generate_image"})` 查看目标工具参数结构。
3. 常用工具链：
   - `get_system_stats`（`action: "health"`）检查 GPU 显存与队列状态
   - `list_local_models`（`action: "list"`）检查已安装 Checkpoint / LoRA
   - `generate_image` 或 `create_workflow` → `enqueue_workflow` → `get_history` 异步生成并获取输出路径

### 引擎 C：云端兜底（`image-generator` subagent）
仅当本地 ComfyUI Desktop 未运行且用户无法立刻启动时，说明原因并降级调用 `image-generator`；提示词仍严格沿用 [aesthetic-preferences.md](./aesthetic-preferences.md) 的高净度明亮标准。

---

## 2. Minecraft 1.20.1 Forge + GeckoLib 4 贴图烘焙铁律

1. **标准 Bedrock `box_uv`（`256×256` UV 空间 + `512×512` 2× HD PNG）**
   - 严禁使用 `512×512 per-face UV`，防止 Blockbench 出现 UV 错乱。
   - `ShelfPacker` 排布 UV 前务必按 `(d + h)` 降序排序，并在导出后执行 0-OOB 越界断言。
2. **已验证正确的 Blockbench 槽位朝向**：
   - `up (+Y)`：`(u + d, v, w, d)`
   - `down (-Y)`：`(u + d + w, v, w, d)`
   - `west (-X, 实体右侧)`：`(u, v + d, d, h)` — 侧面有方向性的鳞片/眼睛需 `mirror_x=True`
   - `north (-Z, 实体正面)`：`(u + d, v + d, w, h)`
   - `east (+X, 实体左侧)`：`(u + d + w, v + d, d, h)` — `mirror_x=False`
   - `south (+Z, 实体背面)`：`(u + 2*d + w, v + d, w, h)`
3. **GeckoLib 4 叠加动画规范（重要！）**
   - `.animation.json` 中的关键帧旋转是**叠加在 `.geo.json` 静态骨骼 `rotation` 之上的增量**。
   - 所有带初始静态角度的骨骼（龙角、龙翼、龙尾、披风、后发），其动画关键帧必须围绕 `[0, 0, 0]` 摆动，不可把静态旋转角重复写进动画关键帧。
4. **母版持久化与项目解耦**
   - 验收通过的材质母版统一存入项目 `assets/materials/mat_<name>.png`，由共用加载器（如 `models/vivid_materials.py`）按名称加载缓存，切勿硬编码临时目录 `ComfyUI_00007_.png`。
