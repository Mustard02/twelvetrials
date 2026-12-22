# 对照小试与命令

[索引](../erosion.md) · [返工规则](review.md) · [实机图鉴](index.html)

这些是选用的只读工具，不能替人选择建筑风格。对照的位置、剖面、意图和阈值要从本次任务取。示例坐标属于小试，复制示例到另一座城时先换掉数据。所有坐标均为游戏世界 [X,Y,Z]，东 +X，南 +Z，北 −Z，高程以脚或眼睛注明。以下从 Skill 根启动，输入和输出放在存档外的独立实验目录中。调用其他位置的脚本时改为绝对路径。

- 建议 Python 3.11 以上。方块类工具用 nbtlib，本版测试为 2.0.4。跨档统计另用 numpy，图像测量另用 Pillow。曲线与返工汇总只用标准库。环境缺依赖时在项目隔离环境按需安装。脚本需连同同级 plan_probe.py 保留。
- 只读可信的、完全关闭的本地 Java 1.21.1 主世界。目录须有 region/，存档 ZIP 须只有一个根或一层目录下的 level.dat。区块需为 DataVersion 3955，常规内置 gzip、zlib 或未压缩。外置区块、自定义维度、缺失区段、未转换的旧版本、实体和资源包模型均不在本次范围。遇到缺失或不支持先核实资料，不拿零当结果。勿用在运行中存档。
- JSON 输入建议 UTF-8。清单内文件相对清单自身，命令行参数相对当前目录。报告另写全新 .json 路径。全部脚本均可用 --help，省略 -o 时在终端输出。状态和接缝工具在有失败或不明项时会以非零状态退出，仍保留可用报告。其他工具报告结果不决定验收。
- 先把实际数据留在案，再发出判断。例子分开演示输入字段，不代表有随包附送的示例存档、截图或 JAR。图鉴照片位于 gallery 文件夹。切勿上传私有存档、密钥或客户端文件。

## 入口相对比较

[plan_probe.py](../../scripts/plan_probe.py) 对每个锚点先转入局部坐标，自入口向里看，依次为右、上、前。box 为最小三轴再最大三轴，首尾均计。mirror 为真时左右再翻转一次。tags 为空就只取非空气占位，指定后按对象顺序使用第一组匹配短 ID 的通配符。属性与朝向不分组。不要把演示中的片段当作全部户型。

```json
{"anchors":[{"id":"A","at":[-24,65,-105],"into":"north"},{"id":"B","at":[-8,65,-105],"into":"north","mirror":false}],"probes":[{"name":"counter","box":[-6,0,1,6,2,12],"tags":{"top":["*_trapdoor"],"base":["*_planks"]},"intent":"vary"},{"name":"beam","box":[-7,4,0,7,4,0],"intent":"preserve"}]}
```
```sh
python scripts/plan_probe.py town.zip plan.json -o layout.json
```

读 same、empty、unique_nonempty 及 near。后者仅列不同非空形状代表之间有交集的前五对，按带标签格位的交并比降序。完全相同直接进 same。样本空先核对范围。一个不同的细节也会拆开相同组，不能据此断言无重复。

## 指定的跨作品用材习惯

[style_probe.py](../../scripts/style_probe.py) 只访问列出的存档。实际使用先明确角色和对照问题。box 这次是世界坐标范围，含两端。边界处会读取邻格。未给 box 时检查主世界已存区块，巨大存档请优先限域。

```json
{"saves":[{"id":"街角","world":"A.zip","box":[-64,62,-160,60,112,-12]},{"id":"北立面","world":"B","box":[-32,60,-240,40,90,-220]}],"base":["glass","glass_pane","*_stained_glass","*_stained_glass_pane"],"overlay":["iron_bars"],"examples":6}
```
```sh
python scripts/style_probe.py habits.json -o habits-out.json
```

从同时有竖向和横向同类邻格的薄面候选中，找垂直于该面的邻格是否匹配 overlay。报告含候选格数、命中格、跳过的边缘和取样坐标。也可问“大片灰墙是不是总贴着深木”。单行窗、隔着空气的构件不会按所想被统计。无法分清用途。

## 预期状态与相邻格

[state_watch.py](../../scripts/state_watch.py) 输入为两个独立存档和预期表。可见[26 个实际样点](anchors.json)。目录、世界 ZIP 可以混用。

```json
{"radius":1,"points":[{"at":[1,69,-166],"block":"sandstone_wall","properties":{"up":"false","north":"tall","east":"none","south":"none","west":"tall","waterlogged":"false"}}]}
```
```sh
python scripts/state_watch.py before after.zip anchors.json -o watch.json
```

两份存档都要命中指定属性子集。另在给定半径 1–16 的方形邻域内比较全部方块名与完整属性，对载入的区块查采样域内待执行方块刻和流体刻。本工具特定回归条件还检查两份 level.dat 的 randomTickSpeed 是否明确为 0。常规存档可能不满足这个试验条件。不要为得到通过擅改任何世界。脚本不拦截更新，不检验形状刷新是否真的被禁止，不保证未加载区块、延迟效应或后续编辑。锚点不能取代全范围回读。

## 相邻模型接触

[joint_probe.py](../../scripts/joint_probe.py) 从本机 Java 1.21.1 原版客户端 JAR 读确定的方块模型。a、b 必须共面相邻。实际检查单见 [18 对坐标](contacts.json)。

```json
{"pairs":[{"id":"side","a":[49,72,-404],"b":[49,72,-405]}]}
```
```sh
python scripts/joint_probe.py after client-1.21.1.jar pairs.json -o joins.json
```

distance_16 是以十六分之一格为单位的最小包围间距。gap 能排除该对直接相连。envelope_touch 时看 overlap_axes。0 或 1 表示仅点或线的包围交集，2 也只说明候选面相接。模型元素有旋转、随机模型、含水、特殊渲染等会有 unknown。透明像素、偏移、未绘制面、动态和碰撞模型另验。详见[禁更新与细件](joints.md)。

## 视线

[sight_probe.py](../../scripts/sight_probe.py) 用射线经过的格子找完整不透明障碍。eye 是实测眼位，p 是目标方块内侧一点，优先选靠观察侧的表面。目标 block 可省，给出会核实名字。

```json
{"solid":["light_gray_concrete","smooth_stone","smooth_quartz","gold_block"],"pass":[],"views":[{"id":"landing","eye":[41.5,72.62,-339.5],"targets":[{"p":[35.5,82.5,-396.01],"block":"cyan_concrete"}]}]}
```
```sh
python scripts/sight_probe.py walk.zip eyes.json -o views.json
```

solid 只列确认能遮住视线的整块。空气自动通过，明确决定可忽略某类时才放进 pass。未分类的薄件、叶和玻璃会给 uncertain，若更远处确有实心遮挡则记 blocked。空目标或 ID 不合记 missing。沿网格棱角恰好经过的零长度接触忽略。取周边多个点，脚边、肩位、正中和偏位各有局限。[分层遮挡](route.md#行走)的 29 点试验与[换景窗](choice.md)的五点取样都不依赖渲染器。

## 画面分区

[light_probe.py](../../scripts/light_probe.py) 量取不透明 sRGB 预览中的小块。每个矩形依次是左、上、右、下，zones 与 aligned_zones 用 0–1 的裁后相对位置。可选 crop 是处理 EXIF 方向后、分区前的整数像素框。不同长宽比先匹配实物位置，别按同一绝对像素裁。

```json
{"images":[{"name":"a","file":"first.png"},{"name":"b","file":"second.png","aligned_zones":{"floor":[0.41,0.74,0.5,0.90]}}],"zones":{"floor":[0.435,0.747,0.508,0.904],"side":[0.645,0.747,0.702,0.904]},"pairs":[["floor","side"]]}
```
```sh
python scripts/light_probe.py zones.json -o light.json
```

Y′ 用 0.2126 R + 0.7152 G + 0.0722 B 的 8 位近似，spread 为 P90−P10。另报红蓝均值差与配对中位数差。用于同机位辨别层次，不能测真实照度、色温或审美。先检查方框裁到的是相同对象。

## 曲线标架

[curve_frame.py](../../scripts/curve_frame.py) 只出数据。每个采样点包含距离 s、连续位置 p、切向 tangent、法向 normal、侧向 side 和就近取整 cell。传入块中心索引时，cell 对应整数网格。若直接输入世界空间眼位，先统一半格偏移。脚本采用 Python round，半格会向偶数靠拢。

```json
{"points":[[-6,0,0],[-3,4,1],[0,5,1],[3,4,1],[6,0,0]],"count":17,"up":[0,0,1],"closed":false,"roll_degrees":0,"resolution":8}
```
```sh
python scripts/curve_frame.py rail.json -o marks.json
```

闭合时不再重复首点，roll_degrees 应整转。相邻控制点重复、急折回头要拆开。resolution 控制每格细分的近似量级。提高后在同样 count 下复核位置收敛。rounded_duplicates 提示取整挤在同一格，不能据此判断自交、连续面或通行。[曲面细解](form.md#曲面)

## 返工顺序

[review_queue.py](../../scripts/review_queue.py) 读其他工具的 JSON。可根据本次范围只选一项。规则 id 唯一，file 是已有报告，可选 path 数组按顺序进子对象。下例中每行的键对应上面的示例，movement.json 是自行记录的路线结果。

```json
{"checks":[
 {"id":"连接","kind":"joint","file":"joins.json"},
 {"id":"重读","kind":"state","file":"watch.json"},
 {"id":"斜看","kind":"sight","file":"views.json","view":"landing","min_clear":1,"max_clear":1},
 {"id":"铺面","kind":"plan","file":"layout.json","probe":"counter","intent":"vary","near_at":0.87},
 {"id":"檐线","kind":"plan","file":"layout.json","probe":"beam","intent":"preserve"},
 {"id":"巷影","kind":"light","file":"light.json","image":"a","brighter":"floor","darker":"side","above":0},
 {"id":"跨档","kind":"style","file":"habits-out.json"},
 {"id":"返程","kind":"walk","file":"movement.json","grounded":true,"max_error":0.6}
]}
```
```json
{"landing":["reached",41.5,71,-339.5,0.2,1],"door":["stalled",46.5,71,-367.3,11.8,1]}
```
```sh
python scripts/review_queue.py rules.json -o old.json
python scripts/review_queue.py rules-again.json --previous old.json -o new.json
```

- 走路输入依次为状态、实到 X、脚底 Y、实到 Z、离目标水平距离、是否在地面 1 或 0。六项都须提供，只有状态不能作通行证明。由真实试走另记。这个程序不会操纵客户端。阈值来自本次试验容差。
- 视线的 min_clear 和 max_clear 为目标点数量范围。光影要求两处中位数差严格大于 above。平面意图可用 review、vary、preserve。要保留的同模数不因重复扣分。
- 从 queue 中先读 priority、reason、witness、action。比较结果不以文件名相同为前提，id、规则及部分覆盖信息需要对应。如出现 coverage_changed，先检查端点名、接缝名单与坐标、视线的目标列表等。**同名同数量仍可能换了视点、样区或未覆盖的坐标**，要手动核对输入与机位。不要删除失败报告再宣布通过。见[主动返工](review.md)。
