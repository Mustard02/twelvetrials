# CustomNPCs 预置剧情包（龙娘向导 & 老农福伯）

本目录包含 **CustomNPCs-Unofficial (`1.20.1`)** 可直接读取的对话树与任务配置：

## 文件清单

- `dialogs/TwelveTrials/`
  - `101.json` — **龙娘向导 · 十二试炼总览**（可补领《十二试炼 · 冒险日志》）
  - `102.json` — **龙娘向导 · 疯狂大鸟委托**（关联任务 `101`，可领取防身盾牌）
  - `103.json` — **龙娘向导 · 幽冥骨皇与深海雷鳞情报**
  - `201.json` — **老农福伯 · 村庄捣乱投诉**
  - `202.json` — **老农福伯 · 支吾的隐情**（伏笔：村民用弹弓打了小鸟）
  - `203.json` — **老农福伯 · 发现沾血的飞羽**（发放 `twelvetrials:bloodied_feather`，关联任务 `102`）
- `quests/TwelveTrials/`
  - `101.json` — **第二试炼 · 调查翠羽村异象**（收集羽毛×4、鸡蛋×2、小麦种子×4）
  - `102.json` — **第二试炼 · 讨伐疯狂大鸟**（击杀 `twelvetrials:crazy_bird`）

## 导入到任意存档

1. 将本目录下的 `dialogs/` 与 `quests/` 整个复制到存档根目录的 `saves/<世界名>/customnpcs/` 下。
   > 开发测试存档 `mod_project/run/saves/New World/` 和 `New World (1)/` 已自动同步安装。
2. 进游戏创造模式取出 **NPC Wand（NPC 魔杖）**：
   - 生成/右键 **龙娘向导** → **Advanced（高级）→ Dialogs（对话）** → 绑定 **`TwelveTrials / 101`**。
   - 生成/右键 **老农福伯** → **Advanced（高级）→ Dialogs** → 绑定 **`TwelveTrials / 201`**。
3. 也可以配合 `/twelvetrials build_village` 一键生成完整的剧情村庄 **「翠羽村」**，再按需微调 NPC 站位与皮肤。
