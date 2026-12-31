# 《赫拉克勒斯的 12 试炼》策划与开发文档总索引

本目录集中维护项目的**世界观、主线剧情、双路线系统、起始城镇规划与 IDE 开发指南**。  
全部 Boss / NPC / 召唤生物的**最新图片、512×512 贴图、建模脚本与技能机制文档**已统一整合至根目录 **[`../creatures/`](../creatures/README.md)**。

| 文档 | 内容摘要 | 当前状态 |
| --- | --- | --- |
| [`main_story_act1_4_design.md`](main_story_act1_4_design.md) | **起始城镇四幕主线剧情与任务引导**（NPC 职能、14 阶段状态机、Bossbar/光粒/潜行/过场演出与测试指令） | **已落地（内置数据包）** |
| [`main_story_act2_design.md`](main_story_act2_design.md) | **主线剧情第二大幕：《焦土与金鬃——血仇的试金石》**（涅墨亚狮王试炼、翠羽村镜像支线、瓦伦旧债反转、干粮堕化彩蛋与 `tt_stage 20..34` 状态机） | **已实装（Java + 数据包）** |
| [`dual_path_system_design.md`](dual_path_system_design.md) | **双路线系统设计：堕神线 × 新神线**（世界观铁律“旧神皆为前代勇者”、菱形收敛三结局、双层反噬、双技能树与 NPC 动态反馈） | **初稿（迭代中）** |
| [`start_village_design.md`](start_village_design.md) | **起始村庄设计：赫拉圣城 · 曙光试炼镇（300×300）**（三层圣殿山城分区、俯视总图与 20 位常驻 NPC 档案） | **已归档纯净存档与生成脚本** |
| [`ide_dev_setup.md`](ide_dev_setup.md) | **团队 IDE 开发环境指南**（JDK 17 + Gradle 8.8 + IntelliJ IDEA 一键 `runClient`） | **已生效** |

## 相关模块与资源入口
- **全生物图鉴与资源总目录**：[`../creatures/README.md`](../creatures/README.md)
- **公共材质母版与地图**：[`../art/materials/`](../art/materials/) · [`../art/maps/start_village_map.png`](../art/maps/start_village_map.png)
- **整合包模组与起始存档**：[`../distribution/modpack/README.md`](../distribution/modpack/README.md)
- **FTB Quests 任务书配置**：[`../distribution/ftbquests/README.md`](../distribution/ftbquests/README.md)
- **起始村庄程序化建造工具**：[`../tools/start_village_builder/`](../tools/start_village_builder/)
