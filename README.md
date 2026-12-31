# 赫拉克勒斯的 12 试炼（Twelve Trials Bosses）

基于 **Minecraft 1.20.1 · Forge 47.4.32 · GeckoLib 4.8.6** 的动作冒险向自定义 Boss 模组与整合包工程。

---

## 📚 项目导航（清晰双轨分类）

- **🐉 全部生物资源与技能档案**：统一收归于 **[`creatures/`](creatures/README.md)**（每个生物独立目录，一站式收录最新概念图、多角度预览图、512×512 贴图、建模脚本与详细技能机制 `.md`）。
- **📖 世界观、剧情、系统与开发文档**：统一维护于 **[`docs/`](docs/README.md)**。

| 分类 | 入口 | 说明 |
| --- | --- | --- |
| **🐉 全生物图鉴与资源** | [`creatures/README.md`](creatures/README.md) | 全部 8 位 Boss / NPC / 精英召唤物最新图片、贴图、脚本与技能详解 |
| **📖 策划与开发文档总目录** | [`docs/README.md`](docs/README.md) | 主线剧情、双路线、起始城镇与 IDE 环境指南 |
| **起始城镇四幕主线** | [`docs/main_story_act1_4_design.md`](docs/main_story_act1_4_design.md) | 四幕主线状态机、分支对话、潜行与过场演出（`twelvetrials_story` 数据包） |
| **主线剧情第二大幕** | [`docs/main_story_act2_design.md`](docs/main_story_act2_design.md) | 《焦土与金鬃——血仇的试金石》：狮王试炼、大鸟镜像支线、瓦伦旧债反转与干粮彩蛋 |
| **双路线系统（初稿）** | [`docs/dual_path_system_design.md`](docs/dual_path_system_design.md) | 堕神线 × 新神线、不可逆兽化、双技能树与三结局 |
| **起始村庄（300×300）** | [`docs/start_village_design.md`](docs/start_village_design.md) | 「赫拉圣城 · 曙光试炼镇」分区规划、俯视总图与 20 位 NPC 档案 |
| **整合包 & 起始存档** | [`distribution/modpack/README.md`](distribution/modpack/README.md) | 成品模组包与 300×300 纯净起始存档 |
| **IDE 开发环境指南** | [`docs/ide_dev_setup.md`](docs/ide_dev_setup.md) | JDK 17 + Gradle 8.8 + IntelliJ IDEA 一键 `runClient` 指南 |

![赫拉圣城俯视总图](art/maps/start_village_map.png)

---

## 🐉 全生物最新模型预览（`512×512` ComfyUI 高净度材质）

> 点击每位生物标题或档案链接，即可查看完整数值表、阶段机制、全技能反制策略、概念原画与原始 `512×512` 贴图图集。

### 1. 涅墨亚狮王（`twelvetrials:nemean_lion`）— [查看完整技能与资源档案](creatures/nemean_lion/README.md)
- **第一试炼 · 神话巨兽 Boss（`460 HP / 10 护甲`）**：刀枪不入「黄金狮皮」配三条神话破局路径——诱撞裂隙石柱或完美弹反后**空手右键「赫拉克勒斯赤手锁喉」真实伤害处决**、震天金吼张口期**口腔弱点破防**、二阶段拾取**断裂的涅墨亚金爪** `1.5×` 撕裂金皮。

![涅墨亚狮王最新预览](creatures/nemean_lion/preview.png)

### 2. 圣裔守望者 · 曜白圣蓝星辉银龙骑士（`twelvetrials:trial_sentinel`）— [查看完整技能与资源档案](creatures/trial_sentinel/README.md)
- **试炼总控 / 剧情协战 NPC（v17.1 威严银龙骑士，`200 HP / 8 护甲`，游戏内 `3.45–3.90` 格高）**：100% 原创男性真龙头银龙骑士，重眉狭长发光冰蓝龙瞳、暗色口腔衬锐利白牙、后掠双金角、宽肩 V 形银金重甲配发光蓝宝石胸芯、苍穹蓝银鳞巨翼、实体 3D 蓝宝石三角龙尾与斜刃发光大剑。
- 右键开启「灾厄之王三波协同袭击守护战」（防软锁不消失，通关领 **希波吕忒的战神腰带**）；剧情模式下支持《巫师 3》风分支对话、跟随/驻守切换与圣光震波护主。

![圣裔守望者最新四视角预览](creatures/trial_sentinel/preview.png)

![圣裔守望者龙头特写](creatures/trial_sentinel/preview_closeup.png)

### 3. 灾厄之王（`twelvetrials:illager_king`）— [查看完整技能与资源档案](creatures/illager_king/README.md)
- **第二试炼 · 指挥官型 Boss（v3，`200 HP / 6 护甲`）**：冷蓝精锻暗铁重甲 + 3D 立体黑曜金城垛王冠 + 3D 立体翡翠战戟；身边存活 `≥ 3` 名灾厄精锐时享有 **75% 王旗护卫减伤**，含 **8 项技能**（王旗号令、战戟重劈、回旋横扫、王权践踏、裂地翡翠斩、霸王铁戟突刺、旋风战戟回旋镖、皇权震岳）。

![灾厄之王最新四视角预览](creatures/illager_king/preview.png)

### 4. 幽冥骨皇（`twelvetrials:nether_sovereign`）& 冥火死灵（`twelvetrials:nether_wraith`）— [骨皇档案](creatures/nether_sovereign/README.md) · [死灵档案](creatures/nether_wraith/README.md)
- **第一阶段 · 亡灵法师 Boss（v3，`400 HP / 12 护甲`）**：洁净亮白丝绸披风、弯弧王冠龙角、双角浮游头骨、3D 斜刃噬魂大剑与哥特法杖；含**可反弹巨型冥火弹**、螺旋灵魂激光、抗弹射护盾、反风筝幽魂虹吸、召唤浮空 **冥火死灵** 与 25% 血量终极技 **「终焉骸颅·星穹陨落」**。

![幽冥骨皇最新四视角预览](creatures/nether_sovereign/preview.png)

![冥火死灵预览](creatures/nether_wraith/preview.png)

### 5. 疯狂大鸟（`twelvetrials:crazy_bird`）— [查看完整技能与资源档案](creatures/crazy_bird/README.md)
- **第三试炼 · 支线悲喜剧 Boss（`360 HP / 8 护甲`，含狂蛋/狂躁小鸟与翠羽村双结局）**：13 组灵动动画，含生蛋召小鸟、180° 转身高压喷射、癫狂尖啸、三连强风拍翅、横冲直撞、大鸟转转转、飞天砸地、失恋求偶与反风筝「小鸡啄米」回血。

![疯狂大鸟最新四视角预览](creatures/crazy_bird/preview.png)

### 6. 雷鳞守卫者（`twelvetrials:thunder_scale_guardian`）— [查看完整技能与资源档案](creatures/thunder_scale_guardian/README.md)
- **第四试炼 · 两栖无翼海龙 Boss（v5，`320 HP / 8 护甲`，全长 `11` 格）**：鲜明海晶青碧龙鳞 + 亮白玉背甲 + 3D 白玉前缘胸鳍骨棘与海晶鳍膜；两栖高速游弋、1.0s 雷电麻痹僵直、导电雷柱逆向过载硬直与六大雷电技能。

![雷鳞守卫者最新四视角预览](creatures/thunder_scale_guardian/preview.png)

### 7. 深渊监守者（`twelvetrials:abyssal_warden`）— [查看完整技能与资源档案](creatures/abyssal_warden/README.md)
- **第一阶段收官 Boss（`380 HP / 10 护甲`）**：近战「双刃十字招架」（绕背或斧头/重击破架）+ 远程「幽匿音壁格挡」防御双壁，配合双骨刃交叉重斩、巨爪裂地拍击、心跳锁定盲眼突袭、裂胸回声炮、深渊骨狱跃空骨刺阵与幽匿尖啸骨茧。

![深渊监守者预览](creatures/abyssal_warden/preview.png)

---

## 📁 目录结构

```text
.
├── creatures/                         # ★ 全生物统一资源库（8 位生物各自独立目录：README.md + 最新预览/概念图/贴图/建模脚本）
├── docs/                              # 世界观、四幕主线、双路线系统、起始圣城与 IDE 开发文档（见 docs/README.md）
├── mod_project/                       # ★ 程序员入口：Forge 1.20.1 + GeckoLib 4.8.6（用 IDEA 直接打开此目录）
├── art/                               # 公共美术共享库
│   ├── materials/                     # ComfyUI 无缝单材质高清母版（22 套）
│   ├── maps/                          # 起始圣城俯视总图（start_village_map.png）
│   └── tools/                         # ComfyUI 辅助绘图与材质采样共用脚本（comfy_draw.py / vivid_materials.py）
├── distribution/                      # 整合包与发布产物（modpack / ftbquests / releases）
├── tools/start_village_builder/       # 300×300 赫拉圣城 Anvil 存档、NPC 与四幕主线数据包生成器
└── .agents/skills/mc-vivid-art-skill/ # 内置 ComfyUI 明亮生图 & 材质烘焙 Agent Skill
```

## 🚀 快速测试与本地构建（仅需 JDK 17）

```powershell
cd mod_project
.\gradlew.bat build            # 编译并自动重混淆生成 build/libs/twelvetrials-0.6.1.jar
.\gradlew.bat genIntellijRuns  # 生成 IntelliJ IDEA 的 runClient / runServer 启动项
.\gradlew.bat runClient        # 直接启动带本 Mod 的 MC 1.20.1 客户端
```

- 常用快捷键：**`J`** 冒险日志、**`M`** 世界地图、**`B`** 添加路径点、**`U`** 路径点管理、**`R`/`G`** 神格技能施放与切换。
- 全部生物召唤指令见 [`creatures/README.md`](creatures/README.md#快速召唤指令)。
