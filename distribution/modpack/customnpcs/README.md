# CustomNPCs 预置对话包（守望者向导 & 老农福伯）

> **任务系统已统一**：本目录仅保留 **CustomNPCs-Unofficial (`1.20.1`)** 的 NPC 对话树配置；不再使用 CustomNPCs 原生任务（所有主线与城镇支线委托均已统一收归 `twelvetrials` 模组内置的 **`[J]`《十二试炼 · 冒险日志》** 与顶部罗盘系统）。

## 文件清单

- `dialogs/TwelveTrials/`
  - `101.json` — **守望者向导 · 十二试炼总览**（可补领《十二试炼 · 冒险日志》）
  - `102.json` — **守望者向导 · 疯狂大鸟委托**（可领取防身盾牌）
  - `103.json` — **守望者向导 · 幽冥骨皇与深海雷鳞情报**
  - `201.json` — **老农福伯 · 村庄捣乱投诉**
  - `202.json` — **老农福伯 · 支吾的隐情**（伏笔：村民用弹弓打了小鸟）
  - `203.json` — **老农福伯 · 发现沾血的飞羽**（发放 `twelvetrials:bloodied_feather`）

## 导入到任意存档

1. 将本目录下的 `dialogs/` 整个复制到存档根目录的 `saves/<世界名>/customnpcs/` 下。
2. 进游戏创造模式取出 **NPC Wand（NPC 魔杖）**：
   - 生成/右键 **守望者向导** → **Advanced（高级）→ Dialogs（对话）** → 绑定 **`TwelveTrials / 101`**。
   - 生成/右键 **老农福伯** → **Advanced（高级）→ Dialogs** → 绑定 **`TwelveTrials / 201`**。
3. 城镇支线委托通过对话选项调用 `/twelvetrials side_quest @dp <questId>`（如 `blacksmith_ore`、`carpenter_wood`、`farmer_wheat`）统一接取与交付。
