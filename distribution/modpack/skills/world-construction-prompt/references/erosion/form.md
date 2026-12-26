# 形体、地貌与生境

[索引](../erosion.md) · [曲率实测](index.html#curve) · [海岸生境](index.html#coast) · [手工树](../tree-craft.md) · [工具](checks.md)

## 曲面

**先挑能区分形体的切面。** 轴线、关节或两端支点先落下，标出最宽、最薄、收束和转折处。再用不同角度的剪影检查。把所有东西都做成贯穿同样圆截面的管道，连线再顺也不会自然。

### 曲线上的间隔和朝向是两个问题

- 试验把 26 个标记放在半轴 24、8 的椭圆上。等角相邻弦长 2.038–5.786 格。改用近似等弧长后为 3.967–4.111，落格后又变成 3.606–4.472。想要等步距可按弧长排，想对准下部等角的肋，先锁住肋轴，在两轴之间另分小段。不能让灯落在半扇窗中间。
- 用 [Yuksel、Schaefer、Keyser · Catmull–Rom 曲线参数](https://www.cemyuksel.com/research/catmullrom_param/) 的向心参数思路通过控制点，先细分估算长度，再按距离取样。[Wang 等 · 最小旋转标架](https://hub.hku.hk/handle/10722/152386) 启发截面方向的连续传递。工具 [curve_frame.py](../../scripts/curve_frame.py) 将两点间的变化分作两次反射，沿线正交化，闭合时把接缝扭差沿全长分摊。接近竖直处反复拿世界竖轴叉乘可能使布条突然翻面。
- 标记与连续表皮分开做。密采样有一次 180 站取整后出现 105 次重位。对灯位合并重位后重新分配。对砖壳，在相邻截面之间填格，补断开的轴向面。六面贯通只能说明没有对角孤块，不能证明薄模型接触。
- 尖角故意断法线，分别接两段。过窄内弯处先缩截面，再考虑减小扭转或拉开控制点。螺旋内圈实际步宽更小，在同一平面标出上一圈的楼板底、扶手和人头。真实可走楼梯用目标版本整段上下实测。

### 让材料决定曲线

**布。** 先落锚点、受风方向和自由边。在张紧边保留近直线，让松边下坠。相邻剖面共享边界，折痕从挂点发散，到束带处收住。对照 [Lmaoki · FAWE fabric splines](https://www.planetminecraft.com/blog/fawe-tutorial/)。三条边都画成同一正弦曲线会像波纹瓦。翻面的位置要看到内衬色和厚度，底缘与流苏另验。拱顶与金属轮则只在积重、铰接或确有外力处改变曲率。

**雕塑与生物。** [PearlescentMoon · Crafting a Creature](https://www.minecraft.net/pt-pt/article/crafting-creature)、[Roman · Carving dragons](https://www.minecraft.net/en-us/article/carving-dragons)、[PearlescentMoon · Queen Bee](https://www.minecraft.net/en-us/article/queen-bee) 各自提供骨架、体积和候选轮廓的起点。正侧两个方向先看肩胯对转、支撑足、头部前伸。体重应能从胸盆落到接地点。盔甲或鳞片贴在已经能读出的体块上。留住下颌、臂肋、腿间和披风内侧的负形。手、小关节、耳尖和衣摆轮廓要在玩家仰角再辨一次。修“太胖”先找多的是骨宽、截面深度、重叠还是装甲厚度，裁剪无关外壳可能比全体横向压缩更合适。

**器物。** 以环状装置为例，[Science Museum Group · Caspar Vopel，1542 浑仪](https://collection.sciencemuseumgroup.org.uk/objects/co56291/german-armillary-sphere-1542)、[Oxford History of Science Museum · Astrolabe Parts](https://www.mhs.ox.ac.uk/students/03to04/Astrolabes/Starholder_parts.html) 提醒读出外框、悬挂点、活动环、内盘和刻线。体素化后刻度可稀疏，转轴必须接到支撑。静止的装饰不能声称会转。建筑曲面要补看[内外壳和鼓座](assembly.md#双层壳)。

## 生境

**先决定哪里不能长。** 比如西面受冲、山肩露风、谷底潮、南坡有人割草。把水源、坡折、风向、土厚、活动区画在同一平面。对河心岛、干旱城或高山要重新选因素，别把本页海岸配方迁到每一个世界。

### 从岩石到树冠

1. **岩层。** [NPS · Sea / Littoral Caves](https://home.nps.gov/subjects/caves/sea-or-littoral-caves.htm)、[NPS · Hōlei Sea Arch](https://www.nps.gov/havo/learn/nature/sea-arches.htm)、[National Trust · Birling Gap 与七姐妹崖](https://www.nationaltrust.org.uk/visit/sussex/birling-gap-and-the-seven-sisters/shifting-shores-at-birling-gap-at-the-seven-sisters) 提供上部裂隙和下部受冲两个方向。给岸线放几条延续到背侧的弱面，海面交界才加深凹口。沿节理渐退，保留完整岩面。想留海拱，先想象它与原崖连续时的体积，再拿掉弱处。悬岩要能追到根。
2. **水与沉积。** [NPS · Sediment Deposition at Sea](https://www.nps.gov/teachers/classrooms/sediment-deposition-at-sea.htm)、[NOAA · 潮间带](https://oceanservice.noaa.gov/facts/intertidal-zone.html)、[NOAA · 潮池](https://oceanservice.noaa.gov/facts/tide-pool.html)。有物源才画堆积，能滞水的凹槽再留小潮池。用滩、礁、背水口打断平行色带。检查水面标高和封口，先把可流动的部分解决，再按禁更新流程处理细枝、薄壁和附着物。
3. **立地与竞争。** [NPS · Fire Island 植物群落](https://www.nps.gov/fiis/learn/nature/plants.htm)、[JNCC · 大西洋岸海崖植被](https://sac.jncc.gov.uk/habitat/H1230/)、[National Trust · Boscastle 谷地步径](https://www.nationaltrust.org.uk/visit/cornwall/boscastle/boscastle-and-the-valency-valley-walk)。沿主风方向和左右偏角查前方遮蔽。缓坡且有土、遮风的凹地允许大冠互叠。露风脊线降高、枝往避风侧分叉。陡坎只留有土的裂缝，向阳边与背阴边改变下层植物。转弯视线和常走的近路也是约束。
4. **具体一棵。** 依据 [LimeeFox · Scots Pine](https://www.planetminecraft.com/blog/how-to-build-a-spruce-tree-tutorial/)、[PMC · How to make custom trees](https://www.planetminecraft.com/blog/how-to-make-custom-trees-/)、[WorldPainter · Custom Objects](https://www.worldpainter.net/trac/wiki/CustomObjects) 把根向承重侧扎入坡地。先看主干的偏心和回正，分叉处分出两个大小相差的生长方向。主枝伸向空白，枝梢才分成向光外缘和暗叶托。检查从下往上有没有一大片平底，穿冠的小洞能否露天。对小乔木可试不同色的墙、栅栏、竖向活板门、链、树根或去皮木，粗细的转变要有真实接点。不默认用泥砖墙。
5. **人与自然。** 修剪齐整的树墙可以重复，拐角、缺株与新栽处才变。屋檐雨影下有空地，根盘会顶动老铺面，常修剪的仪式轴可以留出干净的边。景观不是最后一遍撒树。

### 这次比较了什么

- [公开树样本](index.html#sources)来自 [sijmen_v_b · Worldpainter Trees，提交 9c3a6f5](https://github.com/sijmenvb/worldpainter-trees)。本地只读解析 87 个 Sponge v2 文件，筛出 65 个同时含木和叶的样本。把叶格投影到水平面，计算最小轴对齐包围矩形内没有叶投影的面积比例。棕榈组 7 个样本中位数 53.1%，roofed forest 组 4 个为 24.6%。这个指标同时受树冠外轮廓、枝间空隙、方向和选区影响，并非生物学透光率。样本小，不能作为“合格树”标准。
- **原版独立小试。** 裸崖先验几何。一次按六面邻接查到 27 处脱离主体的岩块，共 133 格，处理后复验为零。遇到有意的离岸礁要另验海底支撑，不能按面积盲删。再让崖台、山脊和凹地分别形成 15 丛低植、119 株矮树、135 株较大树。这里验证的是条件导致不同群落，数量没有普适意义。
- **只改色，不动形。** 最后一轮固定实体占位和 84801 格水，改了 37849 个取样裸岩格中的 33224 个。裸岩邻对中，沿 X 的换料率从 8.4% 升到 14.1%，沿高度从 42.3% 降到 30.6%。目的是打断整齐横纹，让岩脊和洗痕连起来。数值本身不判好坏，结合远岸、崖脚和俯视复看。
- **拒绝坏机位。** 曾有一次相机进入岩内。先看视点所在格与相邻半格，再留一张侧移后的实机。若玩家本应能站在那里，就查地形和碰撞，不能把相机挪开当作修路。

形体和生态最后再做一次删减。去掉一片枝叶，若地貌和远处楼群立刻清楚，回去调整树种、林缘或视点。若只留下孤零零的主角，尝试降低远处色差或换成低层群落。
