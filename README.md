# 赫拉克勒斯的 12 试炼（Twelve Trials Bosses）

基于 **Minecraft 1.20.1 · Forge 47.4.32 · GeckoLib 4.8.6** 的动作冒险向自定义 Boss 模组与整合包工程。

## 当前进度（v0.5.6）

### 已完成
- **幽冥骨皇（`twelvetrials:nether_sovereign`）** — 第一阶段 Boss（凋零重做）
  - 高清 `512×512` 标准 `box_uv` 圣骸象牙骨皇模型（哥特尖塔法杖、圣化重剑、双属性浮游头骨、绯红魔导书、发光贴图）。
  - 技能：双属性浮游头骨射击（左橙火 / 右青凋零）、螺旋灵魂激光、突进挥砍、反风筝瞬移突袭、咏唱抗弹射护盾（吸收 1000 弹射伤害 / 近战 250 破盾硬直）、30% 近战格挡、二阶段星弹幕、25% 血量终极技（`终焉骸颅·星穹陨落`，3s 无敌咏唱 + 巨型头骨坠落 + 26 格冲击波，不破坏方块）。
  - 掉落试炼信物：**冥焰星骸（`twelvetrials:nether_star_remnant`）**。

- **灾厄之王（`twelvetrials:illager_king`）+ 圣裔守望者 NPC（`twelvetrials:trial_sentinel`）** — 协同袭击守护试炼
  - 高清 `512×512` 标准 `box_uv` 灾厄之王模型（黑金镂空尖刺王冠、胡须月牙翡翠战戟、劫掠兽头骨金肩甲、腰佩/手吹鎏金战号、破损深红披风、翡翠皇家战旗）。
  - **核心设计**：本体强度适中（`200 HP / 6 护甲`），身边存活 `≥ 3` 名灾厄精锐时享有 **75% 王旗护卫减伤**；难点集中在三波小怪配合与王旗增益。
  - **5 项招式**：王旗号令（抽腰间战号吹响，增益全军 + 缺员增援）、战戟重劈（斧刃朝下）、回旋横扫（斧刃领先）、王权践踏（跳劈防风筝 + 缓慢）、裂地翡翠斩（贴地推进 14.4 格震波）。
  - **圣裔守望者 NPC**：右键发起三波协同袭击守护战，存活并清场后再次右键领取试炼信物 **希波吕忒的战神腰带（`twelvetrials:war_god_belt`）**。

### 规划中（后续里程碑）
- 精修圣裔守望者外观
- 幽冥骨皇专属 Boss 场地（半径 38–42 格）
- 第一阶段其余 Boss：无翼龙首鱼身 · 雷鳞守卫者、特制深渊监守者
- 第二至第四阶段 Boss（`4 + 3 + 3 + 2 = 12`）、末地第 13 位最终巨龙 Boss、仪式开启与过场动画

## 目录结构

```text
.
├── releases/twelvetrials-0.5.6.jar   # 可直接放入 MC 1.20.1 Forge mods 的成品包
├── mod_project/                      # Forge 1.20.1 + GeckoLib 4.8.6 模组源码与资源
├── models/                           # Blockbench / GeckoLib 模型、贴图、动画 Python 生成脚本
├── assets/concepts/                  # 第一阶段 Boss 概念图
├── docs/stage1_boss_design.md        # 第一阶段设计文档
└── tools/                            # 本地 ComfyUI 辅助绘图脚本
```

## 快速测试

1. 前置需求：Minecraft `1.20.1` + Forge `47.4.32` + **GeckoLib `4.8.6`**（`>= 4.4`）。
2. 将 `releases/twelvetrials-0.5.6.jar` 放入 `.minecraft/mods/`。
3. 进游戏创造标签页「赫拉克勒斯的12试炼」获取刷怪蛋，或使用指令：
   - `/summon twelvetrials:nether_sovereign ~ ~ ~`
   - `/summon twelvetrials:trial_sentinel ~ ~ ~`（右键开启三波袭击试炼）
   - `/summon twelvetrials:illager_king ~ ~ ~`

## 本地构建

需要 **JDK 17**（编译与重命名）和 **JDK 25**（ForgeGradle 7 Mavenizer）：

```powershell
cd mod_project
.\gradlew.bat build --no-daemon --no-configuration-cache "-Porg.gradle.java.installations.paths=<JDK17>,<JDK25>"
```
