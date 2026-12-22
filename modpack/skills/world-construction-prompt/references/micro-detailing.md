# 微型装饰技法库 · Java 1.21.1

用于近看显空、想用珊瑚扇或拉杆增添层次、要细化窗台、屋檐、柜台、设备或水岸的场景。先找到画面里缺的东西，再选方块。随时对照[原版样板与更新实测](micro-lab.md)。下文的坐标、配色和删减是造境的试作，外链给出灵感出处。

整厅都需要大量小件时，先按[高密度室内装饰](dense-interiors.md)确定柱间、吊点和座席各自的重复节奏，再用本页选局部构件。

任何非法状态先按[禁更新流程](special-block-states.md#所有非法状态都要禁更新)保护装饰及相邻构件。下文会触发更新的交互和换底测试只在独立试验副本进行。

## 从视线选一处先做

1. 回到交付机位，暂时遮住小件。若门、窗、承重柱还分不清，先修[进深与遮挡](facade-depth-and-decoration.md)。若缺的是整片阴影，先补檐底、凹槽和材质明暗。细件只承担最后一层轮廓。
2. 沿玩家路线选一个会停步的地方。给它写一句用途，例如“进门前在右边挂伞”“炉边转阀放水”“落叶卡在石缝里”。让部件指向同一件事，挂点对准手够到的位置，水嘴对准盆，残枝贴近积土处。
3. 先做一间。柱头、销钉按受力位置重复，盆栽、工具、污痕随使用变化。相邻一间留出整块素面。固定机位存底图，加一组，再撤掉最抢眼的一件。远看入口更难找、斜看细件离墙、近看挡操作，分别降反差、改承托、移位。
4. 参考图已有装饰时，先复原原图的节奏和空白。远景只留能读出轮廓的件。缩小看小亮点若连成虚线，优先合并或换同明度材料。重复构件先验一处转角，再铺开。

[JOSHSLAYDE 的建筑细部教程](https://www.planetminecraft.com/blog/minecraft-architecture-detailing-tutorial-by-joshslayde/)启发了结构重复和进深的处理。下列示例以玩家在南侧朝北看为准，右为 +X，上为 +Y，向玩家凸出为 +Z。墙在 z=0，地面块在 y=0。方块名省略 `minecraft:`，只列关键状态。转向时连背衬、附件与水路一起转。

## 店面、窗格与檐口

**一扇三格宽的店窗**　[空架](micro/shop-base.png) · [加满](micro/shop-busy.png) · [删减](micro/shop.png)

- 玻璃在 z=0。前一格做窗台，外侧再用 `spruce_trapdoor[open=true,half=bottom,facing=south]` 包边。用向内收的倒楼梯压住两个上角。两侧的盆栽一深绿一小点红，中格留空，让书架颜色透出来。
- 第一稿双侧竖板挤窄视线，三个小物连成一排。删掉两侧大板和中间海泡菜，改一根深色细梃。样板用断连深色橡木栅栏替换中央玻璃，留下透风空隙。需要密闭时保留玻璃，细梃外移或省去。断连需按[特殊状态](special-block-states.md)另验。
- 门口把灯挂在门洞两侧，红毯到书架之间保持通畅。右柱只留一个绊线钩，和左窗错开。通道有交互任务时，从玩家准星检查能否点到门、木桶、招牌。
- 想做外挑花箱，可借鉴 [MunsterMan 的窗下花槽](https://www.planetminecraft.com/blog/detailing-a-house-tutorial-for-contest-/)，土芯外包竖活板门，底下补托板。沿街连续窗优先重复托板，只在有人照料的窗下配花。

**中式檐下**　[亮背衬](micro/lattice.png) · [木背衬](micro/lattice-wood.png)

柱心相距四格，中间净三格。先石础、红柱、深色檐底，再在出挑梁端正中点一枚桦木按钮。柱边倒楼梯向内托梁，窗格顶端止于托件下。红树木活板门做低裙板，上面两行竖竹活板门，背后一格白色染色玻璃。亮背衬把格眼照清，木背衬让灯笼突出。若窗成了整面黄墙，先降背光、减少亮钉，再换格材。把亮钉放在梁头，避免窗格每个交点都亮。民居和殿阁按尺度取舍柱础与托件，可对照 [MyCatNeverFall 的中式建筑入门](https://www.gamersky.com/handbook/201408/456592_4.shtml?tag=wap)。

## 柜台、出水口与机器

**一盆一嘴**　[柜台初稿](micro/counter-busy.png) · [删减后，左拉杆右绊线钩](micro/counter.png)

在 (0,1,1) 放 `water_cauldron[level=3]`，(0,2,0) 做完整背板，(0,2,1) 二选一。先让出水口悬在锅口上方，再布置手边物品。

| 读成什么 | 方块与位置 | 容易出错的地方 |
| --- | --- | --- |
| 粗阀柄、机床扳手 | `lever[face=wall,facing=south,powered=false]`。让柄的斜线落在明度单纯的背板上 | 拉杆带底座，放小柜门会显重。开关两态都要看，邻近活板门和背后线路要测 |
| 细水嘴、挂衣钩 | `tripwire_hook[facing=south,attached=false,powered=false]`。接水时正对锅，挂衣时移到柱侧 | 从侧面看铁圈和木柄是否清楚。检查对向钩与线，避免并入机关 |
| 抽屉拉手、梁端钉 | `polished_blackstone_button[face=wall,facing=south]` 压在浅木上。深底换石按钮 | 拉手按抽屉分格，钉子按接头分布。真容器正面留可点击区域，纯装饰优先用实木柜身 |
| 瓶罐、油灯 | 干海泡菜一至两枚配一盆蕨，另一端用两支蜡烛聚光 | 台面留出一段操作区。已有吊灯时撤掉重复火点，考虑玩家能否点燃或熄灭 |

柜台先确定操作顺序，再补器具，参考 [DetailCraft 的厨房布置过程](https://www.reddit.com/r/DetailCraft/comments/rakb2o) 与 [MunsterMan 的炼药锅水嘴](https://www.planetminecraft.com/blog/detailing-a-house-tutorial-for-contest-/)。[官方 Crafty Comforts](https://www.minecraft.net/en-us/article/crafty-comforts) 收录 GokuBuildsYT 的陈列柜和 TayG0 的烤架。借用柜体分层、热源藏在工作面下的思路。物品展示框属于实体，限定方块时改用按钮或直接用工作方块的正面。

**维修间**　[木工台与铜管阀组](micro/workshop.png)

左半墙让两个钩子对准工作台，磨石、浅色操作面、灯按使用顺序排列。右侧铜管先有竖向去向，转折处用铜块收头，横段用 `lightning_rod[facing=east]`，立段朝上。两侧拉杆示范不同角度。需要保留特定色阶的铜件选对应涂蜡变体。露天用避雷针先评估雷击和信号风险，可换链条或墙柱。吊灯把链条直接接到梁底，灯笼取 `hanging=true`。借鉴[拉杆壁灯](https://www.reddit.com/r/Minecraft/comments/g74pb6)时，拉杆只表现侧臂，另给灯做可靠吊点。

## 石墙、水岸与植物

**旧石墙的三层痕迹**　[正面](micro/ruin.png) · [掠过墙面的视角](micro/ruin-side.png) · [五种失活扇对照](micro/fans.png)

1. 画出水从哪来、土在哪里停。裂纹石砖沿缺口断续延伸。墙脚嵌少量失活珊瑚块或苔石，色块到台阶或转角为止。
2. 沿同一条痕迹选一处凸出枯枝。贴墙用 `dead_fire_coral_wall_fan[facing=south,waterlogged=false]`，背后完整石面。侧看会伸出墙面。只要细裂纹时撤下扇，保留砖面裂纹。
3. 下方凹角用 `dead_bubble_coral_fan[waterlogged=false]` 落在完整顶面，配一两块贴地石按钮作碎石。给脚印和通路留空。上层墙扇与下层地扇错位，避免整面长满相同高度的枝条。浅灰扇在黑墙上容易显白，移到中灰过渡处再看。

灵感来自 [DetailCraft 失活珊瑚扇的积尘与枯枝用法](https://www.reddit.com/r/DetailCraft/comments/dmj0iv)。墙扇、地扇、实心块分别占不同位置，不能只替换方块名而沿用朝向。

**池面睡莲与岸边香蒲**　[水边样板](micro/pond.png)

水面同高放 `mangrove_roots[waterlogged=true]`，上方一格放 `brain_coral_fan[waterlogged=false]`。旁边错开睡莲叶。斜看根块露出，放在岸边或叶片后更自然。岸上竹栅栏做一高一低的茎，顶端试棕色未点燃蜡烛、干海泡菜或空花盆。从正常行走高度挑一种主穗形，别把三种等距轮换。栅栏顶的地扇在换底测试中脱落。参见[含水树根睡莲](https://www.reddit.com/r/DetailCraft/comments/10vh6s7)和[香蒲做法讨论](https://www.reddit.com/r/DetailCraft/comments/17pw2py)。

**干墙上的彩花**　[藏水墙四色试样](micro/water-wall.png)

借鉴[含水楼梯花墙讨论](https://www.reddit.com/r/DetailCraft/comments/164hf1i)。先做封闭背槽，再使含水楼梯的完整高面朝外，花扇贴在高面。具体剖面和干墙对照见[实测](micro-lab.md)。四色只为选样，成品取贴合主色的一种，把最亮的一朵放在入口或水边。薄墙、会被拆改的墙和禁水区域改用盆花或失活扇。

## 交付前检查一组

- **造型**　主机位辨主次，人眼高度看用途，贴墙斜看连接。明暗已用材质画好时，把小亮件放在受光边，别用成排白钉切断暗部。若去掉一件后用途更清楚，保留删减版。
- **更新**　在样段副本替换一次同类背板或底座，再触发相邻更新，等待流体和珊瑚变化，存盘重进。断连、悬挂、含水构件逐个核对实际状态。跨版本与不同粘贴工具重新测。
- **交互**　按玩家路线操作门、容器与工作台。切换[拉杆](https://www.minecraft.net/en-us/article/taking-inventory--lever)和按钮，查贴附块背面、相邻门板、灯和活塞。再查[绊线钩](https://www.minecraft.net/fi-fi/article/taking-inventory-tripwire-hook)与[避雷针](https://www.minecraft.net/en-us/article/taking-inventory--lightning-rod)。冲突时挪开装饰或换无信号构件，单靠断电初值无法隔离。
- **证据**　在原有复核里记下机位、删掉什么、关键状态、测试范围与未测项。样板只能支持已测的版本与布置。
