# 冥火死灵（Nether Wraith）

- **实体 ID**：`twelvetrials:nether_wraith`
- **定位**：幽冥骨皇专属召唤浮空死灵小怪
- **召唤指令**：`/summon twelvetrials:nether_wraith ~ ~2 ~`
- **构建脚本**：[`build_nether_wraith.py`](build_nether_wraith.py)

![冥火死灵预览图](preview.png)

## 1. 基础属性

| 属性 | 数值 |
| --- | --- |
| 最大生命值 | `14.0 HP` |
| 基础攻击力 | `5.0` |
| 飞行速度 / 移动速度 | `0.42 / 0.34` |
| 索敌范围 | `40.0 格` |
| 存在时长 | `28 秒`（限时召唤物，主人幽冥骨皇死亡时同步消散） |

## 2. 行为与战斗特性

- **无重力浮空游弋**：围绕目标盘旋飞行，不显示冗余头顶名牌，保持清爽小怪体验。
- **魂火俯冲斩击**（`animation.nether_wraith.charge_attack`）：蓄势后拖曳魂火尾迹高速俯冲掠袭，命中目标附加 **`2 秒` 凋零效果**，随后轻盈拉升脱离。
- **联动机制**：作为 [`nether_sovereign`](../nether_sovereign/README.md) 的战场压力单位，血量脆（`14 HP`），适合弓箭/法术或近战顺劈快速清理。

## 3. 动画与贴图资产

- 动画：`animation.nether_wraith.idle`、`animation.nether_wraith.fly`、`animation.nether_wraith.charge_attack`

| 漫反射贴图 | 发光遮罩 |
| --- | --- |
| ![texture](texture.png) | ![glowmask](glowmask.png) |
