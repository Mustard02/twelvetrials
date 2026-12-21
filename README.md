# 赫拉克勒斯的 12 试炼（Twelve Trials Bosses）

基于 **Minecraft 1.20.1 · Forge 47.4.32 · GeckoLib 4.8.6** 的动作冒险向自定义 Boss 模组与整合包工程。

## 角色模型与贴图预览（v0.6.0 · `512×512` 2× 高清标准 `box_uv`）

### 1. 灾厄之王（`twelvetrials:illager_king`）
- 黑金镂空尖刺王冠、劫掠兽头骨金肩甲（带獠牙与发光眼缝）、胡须月牙翡翠战戟（含破甲勾刺与菱形矛尖）、腰佩/手吹鎏金战号、破损深红披风、翡翠皇家战旗。
- **本体强度适中（`200 HP / 6 护甲`）**，身边存活 `≥ 3` 名灾厄精锐时享有 **75% 王旗护卫减伤**；共有 **5 项招式**（王旗号令、战戟重劈、回旋横扫、王权践踏、裂地翡翠斩）。

![灾厄之王四视角预览](previews/illager_king_v2_preview.png)

![灾厄之王技能动作预览](previews/illager_king_poses.png)

### 2. 圣裔守望者 NPC（`twelvetrials:trial_sentinel`）
- 古希腊圣殿风格：丝滑金发与月桂额饰（发光祖母绿宝石）、象牙折褶长袍与金色斜绶带、腰间「希波吕忒的战神腰带」、叶刃圣光长矛、**正圆希腊鎏金圆盾**、翡翠燕尾斗篷（带 `AutoGlowingGeoLayer` 发光）。
- 右键发起**三波协同袭击守护战**，存活并清场后再次右键领取第二试炼信物 **希波吕忒的战神腰带（`twelvetrials:war_god_belt`）**。

![圣裔守望者四视角预览](previews/trial_sentinel_v2_preview.png)

### 3. 幽冥骨皇（`twelvetrials:nether_sovereign`）
- 圣骸象牙长袍与三层披肩、立体四层肋骨与灵魂胸针、哥特尖塔圣骸法杖、圣化菱刃大剑（发光符文槽）、双属性浮游头骨（左橙火 / 右青凋零）、绯红魔导书。
- 技能：双属性头骨射击、螺旋灵魂激光、突进挥砍、反风筝瞬移突袭、咏唱抗弹射护盾（1000 弹射伤害 / 近战 250 破盾硬直）、30% 近战格挡、二阶段星弹幕、25% 血量终极技 **「终焉骸颅·星穹陨落」**（不破坏方块）。

![幽冥骨皇四视角预览](previews/nether_sovereign_v2_preview.png)

### 4. 疯狂大鸟（`twelvetrials:crazy_bird`）+ 狂躁小鸟 / 狂蛋
- 概念图忠实还原的 S 型灵动体态：反关节弹跳鸟腿与深色猛禽弯爪、独立活动颈部、不对称暴突大眼与斜八字蓝灰怒眉、歪戴锯齿红宝石金冠 + 飘动红头带 + 炸毛羽簇、左右异色铁/金肩甲、双层镂空褐色次级飞羽帘与 6 根扇形初级飞羽、立体 X 型皮质胸带 + 骨头挂饰 + 苔藓羽衣披风。
- **五大核心技能**：生蛋召小鸟（10 秒孵化可敲碎）、180° 转身高压排泄物喷射、癫狂尖啸（反胃/虚弱/缓慢/失明）、三连强风拍翅（吹飞 + 偏转箭矢，带翅尖延迟甩动）、横冲直撞（撞墙或举盾触发 2 秒头晕硬直）。
- 掉落试炼信物：**狂禽金羽（`twelvetrials:crazy_bird_feather`）**。

![疯狂大鸟四视角预览](previews/crazy_bird_v2_preview.png)

### 5. 雷鳞守卫者（`twelvetrials:thunder_scale_guardian`）
- **无翼无腿 · 龙头鱼身**（方案 B，全长约 **11 格**，碰撞箱 `2.8F × 2.8F`），采用 ComfyUI 无缝单材质母版按标准 `box_uv` 槽位精准烘焙：海晶灯白玉大理石背甲 + 暴风深灰青手绘重叠龙鳞 + 锤纹哑光古铜龙角与鳍饰，辅以克制的海晶冰白 `AutoGlowingGeoLayer` 发光遮罩。
- **结构特征**：两段式昂扬拱颈、分叉后掠古铜龙角、3D 颊部白玉骨棘、3D 象牙尖牙、三段式飘逸龙须、叠层白玉背甲、刀形长胸鳍与腹鳍、3D 骨架镶边月牙分叉尾鳍。
- **核心机制与六大技能（`320 HP / 8 护甲`，50% 血量进入二阶段）**：两栖悬浮与水下高速游弋（水下巡航约玩家疾跑 2 倍、免水流推力）、**雷电麻痹僵直**（1.0s 缓慢 VI + 虚弱 II + 挖掘疲劳 II + 定身，带 5.0s 防连控免疫）；涵盖 **电鳗高压放电**（360° 周身导电，水下半径 11.5 格且水中目标 +25% 伤害）、**雷电龙息**（龙口持续喷吐 17 格可追踪龙息锥）、**天雷召临**（预警雷环 + 纯视觉落雷）、**雷霆奔涌**（带电高速突刺）、**电弧扫尾**、**连锁雷球**。
- 掉落试炼信物：**雷鳞风暴核（`twelvetrials:thunder_scale_core`）**。

![雷鳞守卫者四视角预览](previews/thunder_scale_guardian_v4_preview.png)

### 原始 `512×512` 贴图图集（`previews/textures/`）
| 角色 | 漫反射贴图 | 发光遮罩（Glowmask） |
| --- | --- | --- |
| 灾厄之王 | ![illager_king](previews/textures/illager_king.png) | ![illager_king_glowmask](previews/textures/illager_king_glowmask.png) |
| 圣裔守望者 | ![trial_sentinel](previews/textures/trial_sentinel.png) | ![trial_sentinel_glowmask](previews/textures/trial_sentinel_glowmask.png) |
| 幽冥骨皇 | ![nether_sovereign](previews/textures/nether_sovereign.png) | ![nether_sovereign_glowmask](previews/textures/nether_sovereign_glowmask.png) |
| 疯狂大鸟 | ![crazy_bird](previews/textures/crazy_bird.png) | ![crazy_bird_glowmask](previews/textures/crazy_bird_glowmask.png) |
| 狂躁小鸟 / 狂蛋 | ![crazy_chick](previews/textures/crazy_chick.png) | ![crazy_egg](previews/textures/crazy_egg.png) |
| 雷鳞守卫者 | ![thunder_scale_guardian](previews/textures/thunder_scale_guardian.png) | ![thunder_scale_guardian_glowmask](previews/textures/thunder_scale_guardian_glowmask.png) |

## 目录结构

```text
.
├── releases/twelvetrials-0.6.0.jar   # 可直接放入 MC 1.20.1 Forge mods 的成品包
├── previews/                         # Boss/NPC 四视角预览图与高清贴图图集
│   └── textures/                     # 512×512 贴图与 Glowmask 副本
├── mod_project/                      # Forge 1.20.1 + GeckoLib 4.8.6 模组源码与资源
├── models/                           # Blockbench / GeckoLib 模型、贴图、动画 Python 生成脚本
├── assets/concepts/                  # Boss 概念图
├── docs/stage1_boss_design.md        # 第一阶段设计文档
└── tools/                            # 本地 ComfyUI 辅助绘图脚本
```

## 快速测试

1. 前置需求：Minecraft `1.20.1` + Forge `47.4.32` + **GeckoLib `4.8.6`**（`>= 4.4`）。
2. 将 `releases/twelvetrials-0.6.0.jar` 放入 `.minecraft/mods/`。
3. 进游戏创造标签页「赫拉克勒斯的12试炼」获取刷怪蛋，或使用指令：
   - `/summon twelvetrials:nether_sovereign ~ ~ ~`
   - `/summon twelvetrials:trial_sentinel ~ ~ ~`（右键开启三波袭击试炼）
   - `/summon twelvetrials:illager_king ~ ~ ~`
   - `/summon twelvetrials:crazy_bird ~ ~ ~`
   - `/summon twelvetrials:thunder_scale_guardian ~ ~2 ~`

## 本地构建

需要 **JDK 17**（编译与重命名）和 **JDK 25**（ForgeGradle 7 Mavenizer）：

```powershell
cd mod_project
.\gradlew.bat build --no-daemon --no-configuration-cache "-Porg.gradle.java.installations.paths=<JDK17>,<JDK25>"
```
