# 用户审美档案与提示词理解规范（Aesthetic Preferences & Prompt Translation）

本手册沉淀自《赫拉克勒斯的 12 试炼》多轮生图与模型评审反馈，旨在让 Agent 每次接到简短中文口语需求时，都能一步命中用户的核心审美直觉，避免返工。

---

## 1. 核心审美偏好（Must-Have）

| 维度 | 用户明确偏好 | 对应英文提示词锚点 |
| --- | --- | --- |
| **色彩净度** | **明亮通透、高净度、宝石质感、绝不灰扑扑** | `vivid jewel-tone colors, radiant high clarity, sunlit bright lighting, crisp clean highlights, pure luminous palette` |
| **金属与材质** | 耀眼皇家鎏金、冷蓝高光精锻暗铁（深邃但不显脏灰）、洁净雪白/亮白玉、皇家绯红丝绒、暖象牙金线织锦、鲜活海晶青碧龙鳞、致密暖金/青蓝羽毛 | `gleaming royal burnished gold, polished cobalt-blue forged steel, pure luminous snow-white jade, vivid royal scarlet silk velvet, luminous ivory gold brocade` |
| **角色/龙娘气质** | 明朗高贵、比例舒展修长、五官精致明眸、清晰可见的发光龙瞳、辨识度极高的头饰/双弯龙角/龙翼/龙尾剪影 | `masterpiece anime fantasy RPG full body character concept art, bright luminous dragon girl, head to toe standing pose, radiant flowing hair, graceful curved dragon horns, gleaming ornate armor` |
| **Boss 压迫感与灵动感** | 剪影舒展灵动（如 S 型拱颈游龙、反关节弹跳大鸟、宽肩王旗灾厄之王），眼睛清晰突出、色彩区隔鲜明、绝不臃肿木讷 | `agile dynamic silhouette, majestic sweeping curves, piercing luminous eyes, crisp layered armor plates, heroic 3/4 view` |
| **发光点缀** | 克制且通透（眼瞳、宝石核、武器符文、鳍尖微光），有高级奇幻质感而非廉价网游荧光 | `subtle radiant crystal luminescence, glowing jewel core, crisp specular rim` |

---

## 2. 明确雷区与历史避坑（Strict Anti-Patterns）

每次写提示词或做后期调色时，必须逐条核查以下红线：

1. **严禁灰暗去饱和（“不要灰扑扑的”）**
   - 教训：曾在烘焙雷鳞守卫者贴图时对 ComfyUI 龙鳞母版做了 `Color × 0.72`、`Brightness × 0.76` 并压暗古铜为橄榄灰，导致整体显得灰扑扑、脏旧。
   - 规范：默认在负面词中加入 `grey, muddy, desaturated, dull colors, dark lighting, gloomy, gritty, dirty, fog, low contrast`；Python 烘焙时保持 `sat >= 1.0`, `bright >= 1.02`（深色金属用**冷蓝/靛青**而非浊灰表现暗部）。
2. **严禁误开 `VoxelXL` 产生塑料乐高感（“怎么跟乐高玩具一样”）**
   - 教训：开启 `VoxelXL_v1.safetensors` 会把奇幻生物与人物变成塑料积木/乐高玩具。
   - 规范：生成概念图与材质母版一律 `--lora none`；只用 `DreamShaperXL_Turbo_v2_1.safetensors` 输出高水准手绘原画/材质，体素化由 Blockbench/GeckoLib 骨骼建模阶段完成。
3. **严禁廉价网游荧光感（“一股廉价网游质感”）**
   - 避免整身覆盖刺眼高饱和青/紫霓虹光，也避免大面积糊成一团的光晕。主色用纯净高质感实色（白玉、亮金、绯红、海晶青），发光仅留给关键焦点。
4. **严禁忽略用户的结构否决项**
   - 用户说「不要翅膀」，正负提示词必须同时约束（正向写 `wingless serpentine body`，负向写 `wings, feathered wings, dragon wings`）。
   - 用户说「改成龙娘（带龙翼+龙尾）」，必须清晰展示龙角、龙翼、龙尾与主体服装的协调衔接，且保证全身/半身关键部位不被裁切。
5. **严禁跳过视觉验收与确认流程**
   - 每次生成 3 版方案或一批材质母版后，Agent 必须亲自用 `read_file` 看图检查，发现截断、黑底缝隙、人物乱入、颜色发灰立即重生成或修补，再汇总拼图交付用户。

---

## 3. 口语需求 → 专业提示词转译速查表

| 用户口语表达 | 自动转译策略 |
| --- | --- |
| 「不要灰扑扑的 / 亮一点 / 好看点」 | 切换明亮日光/蓝天/圣殿白石背景；提亮主色纯度；暗部改用深海蓝/深绯红/冷蓝钢；负向加 `grey, muddy, desaturated, dark lighting, gloomy` |
| 「改成龙娘看看」 | 自动规划 3 套鲜明高净度方案（如圣殿金翠 / 沧澜海晶 / 绯金战神），竖版 `832×1216` 全身立绘，明确龙角 + 龙翼/龙尾 + 标志武器与发色对比，拼三栏图供一键挑选 |
| 「龙头鱼身，不要翅膀，带雷电」 | `wingless eastern sea-dragon head with elongated armored fish torso, sweeping pectoral fins, crescent forked tail fin, crisp sky-cyan lightning arcs`，负向加 `wings, legs, four legs, paws` |
| 「看起来太臃肿 / 看不到眼睛」 | 强调修长曲线/独立颈部、高对比深色眼眶 + 明亮发光瞳仁，避免厚重方盒子堆叠 |
| 「给其他几个也精细化改一下」 | 先检查已有材质母版库，补全缺失的高净度 ComfyUI 无缝单材质母版，经拼图 QC 验收后批量注入各角色贴图脚本并导出总览对比图 |
