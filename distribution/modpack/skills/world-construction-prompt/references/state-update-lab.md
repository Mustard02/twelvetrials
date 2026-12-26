# 特殊状态的邻块更新与跨版本迁移

做一格小窗、矮栏、独立门片、薄饰面、斜撑、异常植被或检验粘贴结果时查本页。原有的断连窗棂、楼梯外角、石肋和双面材质见[特殊状态基础](special-block-states.md)。珊瑚、水路和蜡烛支撑另见[微型装饰实测](micro-lab.md)。

树梢、果实、细干和垂根见[手工树的 30 类邻块实测](tree-craft.md#哪些位置最容易掉)。

## 先选施工方法

所有非法状态先执行[禁更新流程](special-block-states.md#所有非法状态都要禁更新)。本页所有主动刷新、替换支撑和解除抑制的操作只用于隔离的破坏性试验副本。成品始终保持保护。

- **能让结构自己维持造型时优先用结构。** 例如窗格的下横档来自向侧面悬挑的脚手架，低位栅栏门靠侧墙降下。预留背后或侧边的一格能省去后续反复修状态。
- **指定面或指定高度才好看的部件，先在最易变动处做试样。** 先试窗框两端、转角和末跨。变更一个连接面，再把邻块恢复原样。比较方块名、关键属性、轮廓和承托。相邻格复原后目标格未必复原。
- **玩家会改造的部位用正常支撑。** 孤立门片、无本体活塞头、架空斜轨只留给明确需要的静态细节。入口、护栏、踏面、可用机器、会通电的家具另验交互和碰撞。只通过读档的特例不承担这些功能。

## 版本和工具

| 环境 | 直接影响施工的变化 |
| --- | --- |
| 造境默认 Java 1.21.1 | 本页实测版本。用合法状态预写、创造模式调试棒或适配的编辑器调整。该版不用 `strict`。普通 `/setblock` 在试验里用来触发相邻改动。 |
| [Java 1.21.5 发布说明](https://feedback.minecraft.net/hc/en-us/articles/35298208390797-Minecraft-Java-Edition-1-21-5-Spring-to-Life) | `setblock`、`fill`、`clone`、`place template` 增加 `strict`，放置时不触发方块更新和形状更新。可在这个版本的空白测试区试 `/setblock ~ ~2 ~ minecraft:oak_fence_gate[facing=south,in_wall=true] strict`。其余命令按各自语法放置参数。后续换块、红石和生长仍要单测。 |
| [Java 1.21.9 铜器时代](https://feedback.minecraft.net/hc/en-us/articles/39966147272589-Minecraft-Java-Edition-1-21-9-The-Copper-Age)与[铁链版本记录](https://minecraft.wiki/w/Iron_Chain) | 旧命令中 `minecraft:chain` 到这版改用 `minecraft:iron_chain`。迁移吊链、窗棂和枝条时核对 ID 与 `axis`。1.21.1 继续用 `chain`，别反向照抄新版铜链、铜栏杆。 |
| [Java 26.1 发布说明](https://www.minecraft.net/en-us/article/minecraft-java-edition-26-1) | 立式告示牌和旗帜的默认 `rotation` 从 0 改为 8。生成牌匾时显式写旋转值，墙挂式另核 `facing`。方块展示实体中特殊渲染器的朝向表现也有变化，单独看实物。 |
| [Java 26.2 发布说明](https://feedback.minecraft.net/hc/en-us/articles/46690753273997-Minecraft-Java-Edition-26-2) | 床、告示牌和悬挂式告示牌改用方块模型。跨版本审查模型文件和渲染导出器时，重新验证牌板、支架及文字是否齐全。 |

**Axiom 的几个动作不能互相替代。** [Tinker](https://axiomdocs.moulberry.com/contextmenu/capabilities/tinker.html) 可空手点脚手架下框、竹叶和栅栏门高度。工具写作 `lowered` 的效果，在此版栅栏门保存为 `in_wall`。[Force Place](https://axiomdocs.moulberry.com/contextmenu/capabilities/forceplace.html) 放宽放置限制，[No Updates](https://axiomdocs.moulberry.com/contextmenu/capabilities/noupdates.html) 抑制编辑时的形状和邻块更新。只在独立破坏性试验副本关闭抑制，按表改动真实邻块。[Type Replace 与 Trigger Updates](https://axiomdocs.moulberry.com/editor/mainmenubar/operations.html) 分别用于保留属性的同类换材和触发选区更新。后者可能移除摆放不成立的方块，只在小副本选区试验。以上为文档核对，本次未安装或运行 Axiom，也未运行新版客户端。

## Java 1.21.1 实测

[逐格坐标、完整状态和触发命令](state-lab/states.csv)。每张图从左至右是表中三组，每一组再从左到右排列 A、B、C。A 是预写后不主动改动的对照，B、C 各试一种邻接条件。对照组和试验组的起始支撑有时不同，按下表及 CSV 读取。命令列的 ` / ` 表示依次执行多条命令，坐标仅适用于试验台。

### 01–03　窗框、低栏和百叶

[更新前](state-lab/1-start.png) · [更新后](state-lab/1-changed.png) · [重进](state-lab/1-reload.png)

| 构件与关键状态 | B 与 C 的结果 | 用法 |
| --- | --- | --- |
| 01　脚手架方窗 `scaffolding[bottom=true]` | B 正下石头换安山岩，`distance=0` 的下框消失。C 下方留空，北边接一格落在石头上的脚手架，`distance=1`。顶部加石再拆，下框保留 | 先在室内筑支架，再向窗洞挑一格，封住旁边的空洞。外面看见完整方框。参考[一格脚手架窗讨论](https://www.reddit.com/r/Minecraft/comments/14yh11f) |
| 02　矮背 `oak_fence_gate[facing=south,in_wall=true]` | B 西侧加石头变 `false`。C 东侧加石砖墙仍为 `true` | 在窗台、柜背或长凳端头藏墙柱。转向东西后，改查南北两侧。门仍可被操作 |
| 03　竖铁板 `iron_trapdoor[open=true,powered=false]` | B 下方换红石块再换回石头，最终变水平。C 保留供电则仍竖起，`powered=true` | 在设备百叶后预留独立供电，避开相邻机关。无供电又要固定时用有支撑的铁栏或换墙面材料 |

### 04–06　细柱、机械件和石托

[更新前](state-lab/2-start.png) · [更新后](state-lab/2-changed.png) · [重进](state-lab/2-reload.png)

| 构件与关键状态 | B 与 C 的结果 | 用法 |
| --- | --- | --- |
| 04　倒挂滴水石 `vertical_direction=down,thickness=middle` | B 顶部石头换安山岩，中段变 `tip`。C 顶部另有基段，下面补尖端，中段变 `frustum` | 尖拱、洞顶或屋檐冰锥按整串轮廓设计，避免把单个中段当等径管 |
| 05　活塞头小桌 `piston_head[facing=up,short=true]` | B 孤立头下换安山岩后消失。C 有同向伸出的活塞和下方红石块，背后加石再拆，头保留 | `short=true` 近看杆可能离座。普通桌改完整桌板与柱腿，机械场景检验通断两态 |
| 06　单臂石托 `stone_brick_wall[up=false,east=tall]`，其余三边 `none` | B 加压顶再撤，变 `east=low,up=true`。C 东侧接石再加压顶，东臂保持高，但中柱也回来了 | [斜杆与树枝创意](https://www.reddit.com/r/DetailCraft/comments/qs2mjm)可用于挑檐试形。压顶只能解决部分问题，检查臂高和中柱两项 |

### 07–09　单面材质、白边和墙根

[更新前](state-lab/3-start.png) · [更新后](state-lab/3-changed.png) · [重进](state-lab/3-reload.png)

| 构件与关键状态 | B 与 C 的结果 | 用法 |
| --- | --- | --- |
| 07　双面柜芯 `mushroom_stem[south=false]` | B 南侧放石再拆，仍为 `false`。C 初态为 `true`，南侧贴同种菌柄再拆，变为 `false` | 用临时同材块做浅色斑点面。清除临时块后需要皮面时显式恢复该面，不能只看方块名 |
| 08　霜边 `podzol[snowy=true]` | B 顶部加石再拆，变 `false`。C 覆一层雪保持白边 | [草块霜边讨论](https://www.reddit.com/r/DetailCraft/comments/eo1rnj)启发了灰化土试样。寒地可直接覆雪，并核对化雪条件。常温屋檐换实体浅边 |
| 09　发光地衣 `glow_lichen[north=true,down=true]` | B 拆北墙只剩底面。C 再拆底座，整格消失 | 在墙脚和石缝里用同一格做连续折角。拆改时按面验收，地衣还在也可能已经丢掉墙上那一片 |

### 10–12　盆景、枝杈和吊果

[更新前](state-lab/4-start.png) · [更新后](state-lab/4-changed.png) · [重进](state-lab/4-reload.png)

| 构件与关键状态 | B 与 C 的结果 | 用法 |
| --- | --- | --- |
| 10　短竹 `bamboo[age=1,leaves=large,stage=1]` | B 泥土换草方块，保留。C 泥土换石头，消失 | 用活板门包住泥芯，单节大叶竹做窗台盆景。留意竹竿自身偏移 |
| 11　紫色枝杈 `chorus_plant` 上下东西连通 | B 末地石承托，西侧加石再拆，西臂消失。C 末地石换石头，植株消失 | 用于异形灯架或枝杈轮廓时逐边查。常改动的室内优先用真实相连的栅栏和链 |
| 12　短垂果 `cave_vines[age=25,berries=true]` | B 顶部石头换安山岩，保留。C 撤顶消失 | 压在完整梁底做果串。可采摘区域另测摘果后亮度，别把主照明全交给果实 |

### 13–15　斜叶、半门和斜轨

[更新前](state-lab/5-start.png) · [更新后](state-lab/5-changed.png) · [重进](state-lab/5-reload.png)

| 构件与关键状态 | B 与 C 的结果 | 用法 |
| --- | --- | --- |
| 13　大型垂滴叶 `big_dripleaf[tilt=full]` | B 黏土换泥土，保持倾斜。C 北侧加红石块再拆，回到 `none` | 斜叶适合做池岸垂叶。离机关远些，避免依赖倾斜姿态做可站立平台 |
| 14　独立半门 `oak_door[half=upper]` | B 下方石头换安山岩，消失。C 下有匹配门下半，北侧加石再拆，保留 | 只想要一格窗孔时改用竖活板门或有背板的格窗。完整门上下同时核对朝向、门轴和开合 |
| 15　斜轨 `rail[shape=ascending_east]` | B 只有底座，换安山岩后消失。C 东侧加一格实体并在顶上接东西直轨，斜轨保留 | 斜向金属饰条在高端藏支承。需独立悬挑时改用有托件的分段斜线 |

## 怎样读结果

隔离单人试验，Java 1.21.1，原版客户端，`randomTickSpeed=3`，无 Axiom。预写状态后载入，先拍初态，再对 B、C 执行共 43 条邻块操作。保存退出后回读，再重进、拍照、退出并二次回读。15 个 A 均与预写一致。30 个 B、C 里，10 个保持完整状态，13 个同名但属性变化，7 个变为空气。两次存档回读的全部 45 格相同。画面上掉落的物品不算留住了方块。

这组结果只说明指定操作下的表现。有些试样在干预结束时仍保留新支撑，不能据此推断撤掉支撑也会保持。未测试生存摆放顺序、长期随机刻、工具旋转粘贴、多人服务器或所有碰撞。对照世界和实机图都无需随地图交付。
