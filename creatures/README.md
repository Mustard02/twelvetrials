# 《赫拉克勒斯的 12 试炼》全生物图鉴与资源总目录

本目录统一收录本项目全部自定义 Boss、NPC 与衍生生物的**最新概念图、多角度 3D 预览图、512×512 高清贴图与发光遮罩、建模脚本以及技能特性文档**。游戏运行期实际加载的 `.geo.json` / `.animation.json` / `.png` 仍位于 [`../mod_project/src/main/resources/assets/twelvetrials/`](../mod_project/src/main/resources/assets/twelvetrials/)。

## 全生物总览

| 生物名称 | 实体 ID | 定位 | 生命 / 护甲 | 核心掉落 / 奖励 | 专属档案 |
| --- | --- | --- | --- | --- | --- |
| **涅墨亚狮王** | `twelvetrials:nemean_lion` | 第一试炼 · 神话巨兽 Boss | `460 HP / 10 护甲` | 断裂的涅墨亚金爪、黄金狮皮 | [`nemean_lion/README.md`](nemean_lion/README.md) |
| **幽冥骨皇** | `twelvetrials:nether_sovereign` | 第一阶段 · 亡灵法师 Boss | `400 HP / 12 护甲` | 冥焰星骸 (`nether_star_remnant`) | [`nether_sovereign/README.md`](nether_sovereign/README.md) |
| **冥火死灵** | `twelvetrials:nether_wraith` | 骨皇召唤 · 浮空精英小怪 | `14 HP / 0 护甲` | 限时 28s 召唤物 | [`nether_wraith/README.md`](nether_wraith/README.md) |
| **灾厄之王** | `twelvetrials:illager_king` | 第二试炼 · 指挥官型 Boss | `200 HP / 6 护甲` | 通关试炼领战神腰带 | [`illager_king/README.md`](illager_king/README.md) |
| **圣裔守望者** | `twelvetrials:trial_sentinel` | 试炼守护 / 剧情协战 NPC | `200 HP / 8 护甲` | 希波吕忒的战神腰带 (`war_god_belt`) | [`trial_sentinel/README.md`](trial_sentinel/README.md) |
| **疯狂大鸟** | `twelvetrials:crazy_bird` | 支线试炼 · 悲喜剧 Boss（含小鸟/狂蛋） | `360 HP / 8 护甲` | 狂禽金羽 / 回旋舞遗羽 / 村民谢礼 | [`crazy_bird/README.md`](crazy_bird/README.md) |
| **雷鳞守卫者** | `twelvetrials:thunder_scale_guardian` | 第四试炼 · 两栖海龙 Boss | `320 HP / 8 护甲` | 雷鳞风暴核 (`thunder_scale_core`) | [`thunder_scale_guardian/README.md`](thunder_scale_guardian/README.md) |
| **深渊监守者** | `twelvetrials:abyssal_warden` | 第一阶段收官 · 远古深渊 Boss | `380 HP / 10 护甲` | 渊响之心 (`abyssal_echo_heart`) | [`abyssal_warden/README.md`](abyssal_warden/README.md) |

## 快速召唤指令

```mcfunction
/summon twelvetrials:nemean_lion ~ ~ ~
/summon twelvetrials:nether_sovereign ~ ~ ~
/summon twelvetrials:nether_wraith ~ ~2 ~
/summon twelvetrials:illager_king ~ ~ ~
/summon twelvetrials:trial_sentinel ~ ~ ~
/summon twelvetrials:crazy_bird ~ ~ ~
/summon twelvetrials:thunder_scale_guardian ~ ~2 ~
/summon twelvetrials:abyssal_warden ~ ~ ~
```
