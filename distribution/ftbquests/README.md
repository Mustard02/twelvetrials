# FTB Quests 任务线配置（赫拉克勒斯的 12 试炼）

本目录存放 **Minecraft 1.20.1 · FTB Quests（`version: 13`）** 的标准 `.snbt` 任务线配置。

## 目录结构

```text
ftbquests/quests/
├── data.snbt                       # 任务书全局标题、图标与设置
├── chapter_groups.snbt             # 章节分组（主线：赫拉克勒斯的 12 试炼）
└── chapters/
    └── trial_02_crazy_bird.snbt    # 第二试炼：疯狂大鸟完整 8 步双结局故事线
```

## 如何在整合包中使用

1. 确保整合包已安装 **FTB Quests**（及前置 FTB Library / FTB Teams）和 **`twelvetrials`** 模组。
2. 将 `ftbquests/quests/` 整个文件夹复制到整合包根目录的 `config/ftbquests/quests/` 下。
3. 进游戏打开 FTB Quests 任务书（或执行 `/ftbquests reload`）即可直接体验。

## 疯狂大鸟 8 步双结局流程

```text
[1. 到达村庄] -> [2. 搜集线索（得沾血飞羽）] -> [3. 与大鸟对峙] -> [4. 大鸟的忏悔] -> [5. 回报村民] -> [6. 大鸟的求救]
                                                                                                         ├──> [7. 结局一：攻击村民救下大鸟 -> 友军大鸟帮杀暴怒村民 -> 得「回旋舞的遗羽」]
                                                                                                         └──> [8. 结局二：右键大鸟/等20s袖手旁观 -> 大鸟死去 -> 得「村民的丰盛谢礼」]
```
