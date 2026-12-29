# 起始村庄设计文档：赫拉圣城 · 曙光试炼镇（300×300）

> **存档路径**：[`distribution/modpack/saves/Helios_Sanctuary_StartVillage/`](../distribution/modpack/saves/Helios_Sanctuary_StartVillage/)  
> **生成器脚本**：[`tools/start_village_builder/`](../tools/start_village_builder/)  
> **适用平台**：Minecraft `1.20.1` · Forge `47.4.13+` · `twelvetrials` + `geckolib` + `CustomNPCs-Unofficial`  
> **出生点**：`(0, 65, 134)`（南凯旋门外，正对石拱桥、白石大道与北山圣裔守望者圣殿）

![赫拉圣城俯视总图](../art/previews/start_village_map.png)

---

## 一、 整体布局：三层圣殿奇幻山城

城邦占地约 **300×300（`X ∈ [-150, +150]`、`Z ∈ [-150, +150]`）**，由北至南按高差自然展开为三大功能层，外围以倒角石砌城墙（含 6 座角楼/箭塔与三座城门）环抱：

### 1. 北山圣殿高台（`Y = 85..92`，`Z = -130..-52`）
- **圣裔守望者大圣殿（`0, 92, -94`）**：白石英/方解石列柱大厅、绯红下界砖坡顶与鎏金脊饰、中央天窗采光直落守望者祭坛；正面以 11 格宽仪仗石阶与观景平台连接中层城区。
- **十二试炼圣廊（`-65, 85, -85`）**：半圆形白石列柱与 **12 座试炼信物基座**（前 4 座已点亮，预留后续试炼陈列与剧情交互）。
- **圣卫演武场（`67, 85, -88`）**：下沉式砂石决斗场（半径 13 格）、阶梯看台、火盆与红金战旗。

### 2. 中层工坊与冒险者街区（`Y = 75`，`Z = -52..+54`）
- **曙光喷泉广场（`0, 75, 26`）**：八角分级水池喷泉 + 4 座彩色集市商摊。
- **西侧工坊区**：
  - **炽焰锻造坊（铁匠坊）**：深板岩地砖、高耸冒烟熔炉烟囱、高炉/铁砧/锻造台/砂轮/淬火锅。
  - **大匠木工坊**：开放式原木堆场、切石机/工作台/制图台。
  - **星辉炼金塔**：圆筒形石塔 + 暗海晶紫晶尖顶、酿造台/附魔台/书架。
- **东侧公会区**：
  - **「金杯龙翼」双层冒险者酒馆**：吧台/酒桶/烟熏炉/壁炉与二层客房。
  - **大档案馆**：双层书架、讲台与明亮抛光闪长岩地面。
- **东西外巷民居**：8 座配色、屋顶（云杉/深色橡木/海晶/绯红）与朝向各异的住宅，均带基础室内陈设。

### 3. 南谷星光溪与农庄（`Y = 65..69`，`Z = +55..+145`）
- **星光溪与南凯旋门**：溪流东西横贯并通过城墙水闸拱洞，中央跨白石拱桥直通南凯旋门与出生点。
- **西南梯田农庄**：三层灌溉石砌梯田（小麦/胡萝卜/土豆）、旋转风车、干草谷仓、畜牧圈（牛/羊/鸡）与农舍。
- **东南水岸**：水车磨坊、渔夫木码头与玻璃草药温室。

### 4. 自然与交通
- 东西两侧增设连接中层街巷与北山圣廊/演武场的辅助石阶，全城各区无缝步行互通。
- 散布约 **65 棵手工多树种树木**（圣殿樱树、柏树、橡树、白桦、深色橡树），树叶均设置 `persistent=true` 永不枯萎。

---

## 二、 20 位常驻角色与任务接口

> 主线四幕剧情状态机与引导数据包详情见 [`main_story_act1_4_design.md`](main_story_act1_4_design.md)。

| 角色 | 称号 / 职责 | 实体类型 | 坐标 `(X, Y, Z)` | CustomNPCs 对话 / 委托 ID | 后续任务线扩展方向 |
| --- | --- | --- | --- | --- | --- |
| **圣裔守望者 · 银龙骑士** | 十二试炼引路人 | `twelvetrials:trial_sentinel` | `(0, 92, -94)` | 模组内置三波试炼 | 主线总控 / 立场随堕化度演变 |
| **艾琳** | 圣殿侍女 | `customnpcs:customnpc` | `(-5, 90, -73)` | `StartVillage / 301` | 序章接待、补领《冒险日志》 |
| **铁锤 · 巴洛** | 首席锻造师（铁匠） | `customnpcs:customnpc` | `(-62, 75, 20)` | 对话 `302` / 统一委托 `blacksmith_ore` | 主线第一幕修剑教学 / 神兵打造 |
| **剑客 · 艾瑞克** | 铁匠铺客人 | `customnpcs:customnpc` | `(-56, 75, 22)` | `StartVillage / 401` | 主线第一幕修剑交付节点 |
| **父亲 · 亚瑟** | 主角的父亲 | `customnpcs:customnpc` | `(-30, 75, 20)` | `StartVillage / 402` | 主线第一/三幕家庭锚点 |
| **母亲 · 克拉拉** | 主角的母亲 | `customnpcs:customnpc` | `(-32, 75, 22)` | `StartVillage / 403` | 主线第一/三幕温热干粮锚点 |
| **养猪的 · 老周** | 猪场主人 | `customnpcs:customnpc` | `(-34, 69, 80)` | `StartVillage / 404` | 主线第一幕野湖采药引导 |
| **村医 · 梅琳达** | 曙光医馆医师 | `customnpcs:customnpc` | `(31, 75, 20)` | `StartVillage / 405` | 主线第二幕守望者伤势诊断 |
| **老林 · 托姆** | 大匠木工师（木匠） | `customnpcs:customnpc` | `(-70, 75, -18)` | 对话 `303` / 统一委托 `carpenter_wood` | 风车/圣廊修缮、营地扩建 |
| **老麦穗 · 格雷** | 梯田老农（农夫） | `customnpcs:customnpc` | `(-60, 69, 78)` | 对话 `304` / 统一委托 `farmer_wheat` | 丰收委托、怪鸟侵扰前置线索 |
| **玛莎婶** | 牧场与烘焙娘子 | `customnpcs:customnpc` | `(-84, 69, 84)` | `StartVillage / 305` | 畜牧照料、烹饪补给支线 |
| **塞勒涅** | 星辉大法师 | `customnpcs:customnpc` | `(-28, 75, -25)` | `StartVillage / 306` | 主线第二幕治愈水晶与侵蚀洞穴 |
| **酒桶 · 汉克** | 「金杯龙翼」酒馆老板 | `customnpcs:customnpc` | `(58, 75, 19)` | `StartVillage / 307` | 雇佣兵悬赏与全城情报枢纽 |
| **菲奥娜** | 游吟诗人 | `customnpcs:customnpc` | `(53, 75, 14)` | `StartVillage / 308` | 旧神勇者传说与隐藏线索 |
| **奥古斯都** | 大档案馆馆长 | `customnpcs:customnpc` | `(64, 75, -19)` | `StartVillage / 309` | 十二试炼典籍考证与圣廊记录 |
| **雷昂** | 圣卫军团长 | `customnpcs:customnpc` | `(68, 85, -69)` | `StartVillage / 310` | 演武场训练、讨伐令与防卫战 |
| **加雷斯** | 南门守卫 | `customnpcs:customnpc` | `(-4, 65, 120)` | `StartVillage / 311` | 入城指引与城外巡逻支线 |
| **老磨坊主 · 科林** | 水车磨坊主 | `customnpcs:customnpc` | `(56, 65, 77)` | `StartVillage / 312` | 星光溪水利与粮食运输 |
| **独眼 · 哈维** | 溪畔渔夫 | `customnpcs:customnpc` | `(82, 65, 90)` | `StartVillage / 313` | 水域怪异与「雷鳞守卫者」传说 |
| **薇薇安** | 晨曦商会会长 | `customnpcs:customnpc` | `(8, 75, 24)` | `StartVillage / 314` | 可设为 `Trader` 角色开启市集商店 |

---

## 三、 安装、编辑与重建

### 1. 安装纯净起始存档
1. 确保游戏已安装 [`distribution/modpack/mods/`](../distribution/modpack/mods/) 下的全部 5 个模组（`twelvetrials`、`geckolib`、`CustomNPCs-Unofficial`、`Xaero 小地图/世界地图`）。
2. 将 [`distribution/modpack/saves/Helios_Sanctuary_StartVillage/`](../distribution/modpack/saves/Helios_Sanctuary_StartVillage/) 整个文件夹复制到 `.minecraft/saves/`（或对应版本隔离目录的 `saves/`）。
3. 进游戏选择单人存档 **「赫拉圣城 · 起始试炼镇」** 即可。

### 2. 编辑 NPC 与任务线
- **可视化编辑**：切换创造模式取出 **NPC Wand（NPC 魔杖）**，右键任意 CustomNPC 即可修改对话树、任务、阵营、商店（Role → Trader）、装备与巡逻路线。
- **批量文件编辑**：直接编辑存档内 `customnpcs/dialogs/StartVillage/301..314.json`、`401..405.json`（仅负责 NPC 对话界面；全部城镇委托已统一归入 `twelvetrials` `[J]` 冒险日志，通过 `/twelvetrials side_quest @dp <id>` 接取/交付）。

### 3. 通过脚本重建存档
源码位于 [`tools/start_village_builder/`](../tools/start_village_builder/)（`nbt_anvil.py`、`voxel_canvas.py`、`build_npcs_and_dialogs.py`、`build_sanctuary_town.py`）：
- 修改脚本中的坐标、建筑或 NPC 后，运行 `python tools/start_village_builder/build_sanctuary_town.py` 即可在约 1 秒内重新生成 300×300 全区块存档与俯视预览图（运行前按本机路径调整脚本顶部的 `REF_LEVEL_DAT` 与 `SAVE_DIR`）。
