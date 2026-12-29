# 赫拉克勒斯的 12 试炼 · 整合包模组清单（Minecraft 1.20.1 · Forge 47.4.32）

本目录的 `mods/` 文件夹已集齐可直接放入整合包运行的 **5 个独立模组**（`CustomNPCs-Unofficial`、`Xaero` 系列与 `twelvetrials` 解耦运行，无需改动主模组源码即可按需配置 NPC 与任务）：

| 文件 | 作用 | 版本 |
| --- | --- | --- |
| `twelvetrials-0.6.1.jar` | 赫拉克勒斯的 12 试炼主模组（自定义 Boss、技能、信物、独立冒险日志、四幕主线与顶部罗盘任务指引、`/twelvetrials build_village` 剧情村庄生成器） | `0.6.1` |
| `geckolib-forge-1.20.1-4.8.6.jar` | GeckoLib 4 动画渲染前置（`twelvetrials` 必需） | `4.8.6` |
| `CustomNPCs-1.20.1-GBPort-Unofficial-1.20.1.20260227.jar` | CustomNPCs-Unofficial 独立 NPC 外观 / 对话界面 / 阵营 / 商店模组（所有任务已统一收归 `twelvetrials` `[J]` 日志） | `1.20.1.20260227` |
| `xaerominimap-forge-1.20.1-26.6.0.jar` | Xaero 小地图（左上角实时地图 + 地标路径点，`[B]` 添加标点、`[U]` 路径点管理） | `26.6.0` |
| `xaeroworldmap-forge-1.20.1-1.47.0.jar` | Xaero 世界地图（`[M]` 打开全屏大地图，与小地图无缝联动） | `1.47.0` |

## 目录说明

- `mods/` — 可直接复制到任意 `Minecraft 1.20.1 + Forge 47.4.32` `.minecraft/mods/` 的成品模组包。
- `saves/Helios_Sanctuary_StartVillage/` — **300×300 起始圣城「赫拉圣城 · 曙光试炼镇」纯净独立存档**（含圣裔守望者圣殿、12 试炼圣廊、演武场、铁匠/木匠/炼金工坊、酒馆、档案馆、梯田农庄、水车磨坊、20 位预置 NPC、四幕主线 `twelvetrials_story` 数据包与对话/委托模板；详见 [`../../docs/start_village_design.md`](../../docs/start_village_design.md)）。
- `skills/` — 团队公用的 AI Skill 目录，仓库根目录 `.agents/skills.json` 已指向本目录，使用 Antigravity 打开本项目时会自动发现并加载其下全部 Skill：
  - `world-construction-prompt/` — **造境工坊 1.2「侵蚀」提示词版**（Minecraft 建筑范围、构图与细节提示词施工；使用限制：仅限非商业用途，不得在《我的世界》中国版中使用、集成或发布）
  - `mc-vivid-art-skill/` — Minecraft 高饱和生动画风美术与贴图烘焙 Skill（含参考文档与 ComfyUI 辅助脚本）
- `customnpcs/` — 预置的 CustomNPCs 对话树配置包（**守望者向导** + **焦急的老农 · 福伯**；任务已统一收归 `twelvetrials` `[J]` 冒险日志），详见 `customnpcs/README.md`。

## 安装到整合包 / 正版启动器

1. 确保游戏环境为 **Minecraft `1.20.1` + Forge `47.4.32`**。
2. 将 `distribution/modpack/mods/` 下的全部 `.jar` 文件复制到 `.minecraft/mods/`（或对应整合包实例的 `mods/`）目录。
3. 将 `distribution/modpack/saves/Helios_Sanctuary_StartVillage/` 复制到 `.minecraft/saves/`，进游戏选择单人存档 **「赫拉圣城 · 起始试炼镇」** 即可体验起始村庄（存档内已内置 `StartVillage` 与 `TwelveTrials` 的 CustomNPCs 对话配置及四幕主线数据包；全部任务均在 `[J]` 冒险日志中统一管理）。
4. 若新建其他存档并想使用 CustomNPCs 预置对话，将 `distribution/modpack/customnpcs/dialogs` 复制到对应存档的 `saves/<世界名>/customnpcs/` 下。
5. 若同时使用 FTB Quests 任务书，可将仓库内的 `distribution/ftbquests/quests/` 复制到 `config/ftbquests/quests/`。

## 游戏内快速上手

- **一键生成疯狂大鸟剧情村庄「翠羽村」**：进入有作弊权限的世界，输入 `/twelvetrials build_village`（含村口牌坊、广场古井与案板营火台、守望者圣龛凉亭、老农福伯农舍与遭殃炼药锅、被啄烂的麦田、被拆散的鸡圈、村后山林决战空地）。
- **重玩疯狂大鸟双结局剧情**：输入 `/twelvetrials reset_bird_story`。
- **CustomNPCs 编辑 NPC**：创造模式切换到 **CustomNPCs** 标签页取出 **NPC Wand（NPC 魔杖）**，右键地面生成 NPC，右键已有 NPC 即可编辑外观、对话树、任务、阵营与职责（绑定 Dialog `101` 为守望者向导，Dialog `201` 为老农福伯）。
