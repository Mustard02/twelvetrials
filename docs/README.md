# 《赫拉克勒斯的 12 试炼》设计文档总索引

本目录集中存放项目全部世界观、剧情、Boss、场景与系统策划文档，方便团队统一查阅与迭代。

| 文档 | 内容摘要 | 当前状态 |
| --- | --- | --- |
| [`main_story_act1_4_design.md`](main_story_act1_4_design.md) | **起始城镇四幕主线剧情与任务引导**（NPC 职能、14 阶段状态机、Bossbar/光粒/潜行/过场演出与测试指令） | **已落地（内置数据包）** |
| [`dual_path_system_design.md`](dual_path_system_design.md) | **双路线系统设计：堕神线 × 新神线**（世界观铁律“旧神皆为前代勇者”、菱形收敛三结局、双层反噬、双技能树、NPC 动态反馈与工程架构） | **初始初稿（后续将大改）** |
| [`start_village_design.md`](start_village_design.md) | **起始村庄设计：赫拉圣城 · 曙光试炼镇（300×300）**（三层圣殿山城分区、俯视总图、20 位常驻 NPC 档案与任务线接口） | **已归档纯净存档与生成脚本** |
| [`stage1_boss_design.md`](stage1_boss_design.md) | **第一阶段 4 大 Boss 外观与战斗机制**（灾厄之王、幽冥骨皇、雷鳞守卫者、深渊监守者） | **已全部实装** |
| [`abyssal_warden_boss_design.md`](abyssal_warden_boss_design.md) | **深渊监守者 v3 设计文档**（连续双骨刃、13 动画、双壁防御、3D 跃空骨刺阵与双路线整合） | **已实装** |
| [`crazy_bird_boss_design.md`](crazy_bird_boss_design.md) | **疯狂大鸟（支线）设计文档**（背景故事、13 组动画、技能意象映射与翠羽村双结局） | **已实装** |
| [`ide_dev_setup.md`](ide_dev_setup.md) | **团队 IDE 开发环境指南**（JDK 17 + Gradle 8.8 + IntelliJ IDEA 一键 `runClient`） | **已生效** |

## 相关配置与资源入口
- 整合包模组与起始存档：[`../distribution/modpack/README.md`](../distribution/modpack/README.md) · [`../distribution/modpack/saves/Helios_Sanctuary_StartVillage/`](../distribution/modpack/saves/Helios_Sanctuary_StartVillage/)
- CustomNPCs 对话与任务包：[`../distribution/modpack/customnpcs/README.md`](../distribution/modpack/customnpcs/README.md)
- FTB Quests 任务书配置：[`../distribution/ftbquests/README.md`](../distribution/ftbquests/README.md)
- 起始村庄程序化建造工具：[`../tools/start_village_builder/`](../tools/start_village_builder/)
- 高清预览图集（含角色四视角与起始圣城俯视图）：[`../art/previews/`](../art/previews/)
