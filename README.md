# 赫拉克勒斯的 12 试炼（Twelve Trials Bosses）

基于 **Minecraft 1.20.1 · Forge 47.4.32 · GeckoLib 4.8.6** 的动作冒险向自定义 Boss 模组与整合包工程。

## 角色模型与贴图预览（v0.6.1 · `512×512` ComfyUI 明亮高净度材质精修版）

### 1. 灾厄之王（`twelvetrials:illager_king`）
- 冷蓝高光精锻暗铁重甲（去灰提纯）+ 耀金镂空尖刺王冠 + 劫掠兽头骨鎏金肩甲（带獠牙与发光眼缝）+ 晶透翡翠月牙战戟（ComfyUI 翡翠晶石材质）+ 皇家绯红丝绒破损披风 + 翡翠皇家战旗。
- **本体强度适中（`200 HP / 6 护甲`）**，身边存活 `≥ 3` 名灾厄精锐时享有 **75% 王旗护卫减伤**；共有 **5 项招式**（王旗号令、战戟重劈、回旋横扫、王权践踏、裂地翡翠斩）。

![灾厄之王四视角预览](art/previews/illager_king_v2_preview.png)

![灾厄之王技能动作预览](art/previews/illager_king_poses.png)

### 2. 圣裔守望者 · 绯金战神龙姬 NPC（`twelvetrials:trial_sentinel`）
- **方案 C 龙娘重构**：银白飘逸长发（含可摆动独立后发）、无缝三段弧形鎏金双弯龙角 + 红宝石战神额饰、金琥珀发光龙瞳、耀金战神胸甲与绯红束腰、「希波吕忒的战神腰带」红宝石扣饰、纯白高开衩战裙与绯金前摆、**立体红金双翼（可随待机/行走/攻击舒展）**、**三段可摆动绯红龙鳞龙尾（带金棘背脊与红宝石尾鳍）**、绯红丝绒燕尾披风、红宝石翼刃金枪与正圆绯金龙纹圆盾。
- 右键发起**三波协同袭击守护战**，存活并清场后再次右键领取第二试炼信物 **希波吕忒的战神腰带（`twelvetrials:war_god_belt`）**。

![圣裔守望者龙娘四视角预览](art/previews/trial_sentinel_v3_dragon_preview.png)

### 3. 幽冥骨皇（`twelvetrials:nether_sovereign`）
- ComfyUI 暖象牙金线巴洛克织锦长袍与三层披肩、洁净象牙立体四层肋骨与灵魂胸针、耀金哥特尖塔圣骸法杖、冷蓝精锻钢圣化菱刃大剑（发光魂青符文槽）、双属性浮游头骨（左橙火 / 右青凋零）、皇家绯红丝绒魔导书。
- 技能：双属性头骨射击、螺旋灵魂激光、突进挥砍、反风筝瞬移突袭、咏唱抗弹射护盾（1000 弹射伤害 / 近战 250 破盾硬直）、30% 近战格挡、二阶段星弹幕、25% 血量终极技 **「终焉骸颅·星穹陨落」**（不破坏方块）。

![幽冥骨皇四视角预览](art/previews/nether_sovereign_v2_preview.png)

### 4. 疯狂大鸟（`twelvetrials:crazy_bird`）+ 狂躁小鸟 / 狂蛋
- 概念图忠实还原的 S 型灵动体态，全员升级 ComfyUI 鲜活手绘羽簇材质（暖金黄胸颈羽 + 清透青蓝翠绿翼羽）：反关节弹跳鸟腿与猛禽弯爪、独立活动颈部、不对称暴突大眼与怒眉、歪戴锯齿红宝石金冠 + 飘动红头带 + 炸毛羽簇、左右异色蓝钢/耀金肩甲、双层镂空次级飞羽帘与 6 根扇形初级飞羽、立体 X 型皮质胸带 + 骨头挂饰 + 苔藓羽衣披风。
- **五大核心技能**：生蛋召小鸟（10 秒孵化可敲碎）、180° 转身高压排泄物喷射、癫狂尖啸（反胃/虚弱/缓慢/失明）、三连强风拍翅（吹飞 + 偏转箭矢，带翅尖延迟甩动）、横冲直撞（撞墙或举盾触发 2 秒头晕硬直）。
- 掉落试炼信物：**狂禽金羽（`twelvetrials:crazy_bird_feather`）**。

![疯狂大鸟四视角预览](art/previews/crazy_bird_v2_preview.png)

### 5. 雷鳞守卫者（`twelvetrials:thunder_scale_guardian`）
- **无翼无腿 · 龙头鱼身**（方案 B，全长约 **11 格**，碰撞箱 `2.8F × 2.8F`），v0.6.1 去灰提纯升级：ComfyUI **鲜明海晶青碧重叠龙鳞** + **洁净亮白玉大理石背甲** + **耀眼圣殿古金龙角与鳍饰**，辅以澄澈电光冰青 `AutoGlowingGeoLayer` 发光遮罩。
- **结构特征**：两段式昂扬拱颈、分叉后掠古铜龙角、3D 颊部白玉骨棘、3D 象牙尖牙、三段式飘逸龙须、叠层白玉背甲、刀形长胸鳍与腹鳍、3D 骨架镶边月牙分叉尾鳍。
- **核心机制与六大技能（`320 HP / 8 护甲`，50% 血量进入二阶段）**：两栖悬浮与水下高速游弋（水下巡航约玩家疾跑 2 倍、免水流推力）、**雷电麻痹僵直**（1.0s 缓慢 VI + 虚弱 II + 挖掘疲劳 II + 定身，带 5.0s 防连控免疫）；涵盖 **电鳗高压放电**（360° 周身导电，水下半径 11.5 格且水中目标 +25% 伤害）、**雷电龙息**（龙口持续喷吐 17 格可追踪龙息锥）、**天雷召临**（预警雷环 + 纯视觉落雷）、**雷霆奔涌**（带电高速突刺）、**电弧扫尾**、**连锁雷球**。
- 掉落试炼信物：**雷鳞风暴核（`twelvetrials:thunder_scale_core`）**。

![雷鳞守卫者四视角预览](art/previews/thunder_scale_guardian_v4_preview.png)

### 原始 `512×512` 贴图图集（`art/previews/textures/`）
| 角色 | 漫反射贴图 | 发光遮罩（Glowmask） |
| --- | --- | --- |
| 灾厄之王 | ![illager_king](art/previews/textures/illager_king.png) | ![illager_king_glowmask](art/previews/textures/illager_king_glowmask.png) |
| 圣裔守望者 | ![trial_sentinel](art/previews/textures/trial_sentinel.png) | ![trial_sentinel_glowmask](art/previews/textures/trial_sentinel_glowmask.png) |
| 幽冥骨皇 | ![nether_sovereign](art/previews/textures/nether_sovereign.png) | ![nether_sovereign_glowmask](art/previews/textures/nether_sovereign_glowmask.png) |
| 疯狂大鸟 | ![crazy_bird](art/previews/textures/crazy_bird.png) | ![crazy_bird_glowmask](art/previews/textures/crazy_bird_glowmask.png) |
| 狂躁小鸟 / 狂蛋 | ![crazy_chick](art/previews/textures/crazy_chick.png) | ![crazy_egg](art/previews/textures/crazy_egg.png) |
| 雷鳞守卫者 | ![thunder_scale_guardian](art/previews/textures/thunder_scale_guardian.png) | ![thunder_scale_guardian_glowmask](art/previews/textures/thunder_scale_guardian_glowmask.png) |

## 目录结构

```text
.
├── mod_project/                       # ★ 程序员入口：Forge 1.20.1 + GeckoLib 4.8.6（用 IDEA 直接打开此目录）
├── docs/                              # 设计文档与团队 IDE 开发环境指南（见 docs/ide_dev_setup.md）
├── art/                               # 美术与 3D 建模管线
│   ├── concepts/                      # Boss 与龙娘守望者概念图
│   ├── materials/                     # ComfyUI 无缝单材质高清母版（10 套）
│   ├── models/                        # Blockbench / GeckoLib 模型、贴图、动画 Python 脚本
│   ├── previews/                      # Boss/NPC 四视角预览图与 512×512 贴图图集
│   └── tools/                         # 本地 ComfyUI 辅助绘图脚本
├── distribution/                      # 整合包与发布产物
│   ├── modpack/                       # 整合包配置与运行期 Mod
│   ├── ftbquests/                     # FTB Quests 任务配置
│   └── releases/                      # 可直接放入 MC 1.20.1 Forge mods 的成品 Jar
└── .agents/skills/mc-vivid-art-skill/ # 内置 ComfyUI 明亮生图 & 材质烘焙 Agent Skill
```

## 快速测试与 IDE 一键运行

* **团队开发 / IDE 直接运行调试（推荐）**：请查看 **[IDE 开发环境搭建指南](docs/ide_dev_setup.md)** —— 只需安装 **JDK 17 + IntelliJ IDEA**，直接打开 `mod_project/` 目录即可一键 `runClient` 启动游戏并断点调试。
* **成品包测试**：
  1. 前置需求：Minecraft `1.20.1` + Forge `47.4.32` + **GeckoLib `4.8.6`**（`>= 4.4`）。
  2. 将 `distribution/releases/twelvetrials-0.6.1.jar`（或本地构建的 `mod_project/build/libs/twelvetrials-0.6.1.jar`）放入 `.minecraft/mods/`。
  3. 进游戏创造标签页「赫拉克勒斯的12试炼」获取刷怪蛋，或使用指令：
     - `/summon twelvetrials:nether_sovereign ~ ~ ~`
     - `/summon twelvetrials:trial_sentinel ~ ~ ~`（右键开启三波袭击试炼）
     - `/summon twelvetrials:illager_king ~ ~ ~`
     - `/summon twelvetrials:crazy_bird ~ ~ ~`
     - `/summon twelvetrials:thunder_scale_guardian ~ ~2 ~`

## 内置生图与审美提示词 Skill（`.agents/skills/mc-vivid-art-skill/`）

本仓库已内置标准 Antigravity / Agent Skill：**[`mc-vivid-art-skill`](.agents/skills/mc-vivid-art-skill/SKILL.md)**，打包了本地 ComfyUI 生图工具链（`comfy_draw.py` / `make_sheet.py` / `remap_material.py`）、`comfyui-mcp` 双引擎指引、高净度非灰暗审美档案与 10 套已验证无缝单材质提示词手册。克隆仓库后，Antigravity 会自动发现并加载该 Skill。

## 本地构建（仅需 JDK 17）

已迁移至 **ForgeGradle 6 + Gradle 8.8**，全员仅需安装 **JDK 17**（无需 JDK 25 或 JDK 8）：

```powershell
cd mod_project
.\gradlew.bat build            # 编译并自动重混淆生成 build/libs/twelvetrials-0.6.1.jar
.\gradlew.bat genIntellijRuns  # 生成 IntelliJ IDEA 的 runClient / runServer 启动项
.\gradlew.bat runClient        # 也可直接命令行启动带本 Mod 的 MC 1.20.1 客户端
```
