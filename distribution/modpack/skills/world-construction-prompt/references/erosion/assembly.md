# 色、光和真实接缝

[索引](../erosion.md) · [原版色阶](../architectural-palettes.md) · [手绘光影](../painted-light.md) · [局部连接](joints.md) · [构造底稿](../building-assembly.md)

## 色光

### 从房间到一小段檐下

1. **先保住材质本色。** 辨认是白灰、温石、深木、釉瓦、锻铁还是织物。拿出朝阳、背光和贴地三个相邻小面，同机位测试。方块正侧顶纹理不同，沿轴柱身、去皮木、台阶都要按成品朝向试。先缩略观察，复杂纹理不能填补错误的明度。参看 [MCube · 材质与配色](https://mcubehub.cn/guide/building/materials)、[Kristoffer Zetterstrand · Painting the Overworld](https://www.minecraft.net/nl-nl/article/painting-overworld)。
2. **把投影画成一个形。** 只在光向稳定时做硬投影。给楼檐、窗台、雨棚的边缘取点。光线传播向量 d 指向地面，地面高度 h。点 p 的落点为 p + d × ((h − p.y) / d.y)。保留前方第一个受光面，跨台阶、墙角时重新求交。近乎平行或太阳会转动时，少画硬边，主攻檐下、脚根、窗洞、背墙和回光。观察 [James Gurney · Rabat Alley](https://gurneyjourney.blogspot.com/2008/12/rabat-alley.html) 中完整巷影如何容纳小变化。
3. **反光找来源。** 天空照得见的窗台面可以偏清，背向天空却对着砖地的檐腹可以带暖，临水内壁可以借邻水色。贴墙最深的夹缝通常收暗，离开接触点要让本色回来。挑一处有足够有色反光的暗面保留纯度。没有反射源时就不加。[James Gurney · Downfacing Planes](https://gurneyjourney.blogspot.com/2008/02/downfacing-planes.html)、[James Gurney · Chroma in the Shadows](https://gurneyjourney.blogspot.com/2012/03/chroma-in-shadows.html)、[James Gurney · Light and Form](https://gurneyjourney.blogspot.com/2010/02/light-and-form-part-1_15.html)
4. **分距离组织。** 从固定看台看，远处同向的小阴影可合并，枝叶退成几个体块，留一处必要的识别色。玩家走得到的对象，靠纹理频率和形体归并控制远景，别把背面也涂成雾。视点高光与镜面反射交给真实的观察条件。[James Gurney · Value Stepping for Depth](https://gurneyjourney.blogspot.com/2016/03/value-stepping-for-depth.html)
5. **回来做减法。** 先关环境特效，用默认游戏画面看昼夜。再看近距离材质、去色后的主次、精渲的色偏。原版下够清楚，渲染却反转，先核对时间、方向、相机曝光、材质转换和透明排序。别把两种相反的结果取平均。

[巷道对照](index.html#paint)中，均质、散点、连续铺色三个样本保持相同街廓，后两者重排路心与两侧色块。客户端同画幅在约 75% 至 90% 高的两个小区内，中央与右侧 Y′ 中位数之差依次为 −3、−5、+132。最后一种把视线从纹理拉向出口，但这段亮路在夜里也还在。昼夜自由的城市应减弱硬白，或赋予它真实的浅石铺地来由。+132 是这个夸张小试的观测值，不能拿来当目标。

### 华丽要靠不同的光泽

- 石头负责大轮廓。可试暖浅石的光滑砂岩大面、切制砂岩边、局部石英迎光棱、背阴白色陶瓦。发现浅石发黄就回到方解石、淡灰或经试色的冷料。石英在暗处仍可能比别的白料亮，需看实机。
- 对金属，先画暗色底和挂点，再铺哑光金或有色铜，最后把最亮的小面放在搭扣、折返、交叉和徽心。选择朱红、孔雀青、群青、茄紫或深木中与房间身份相符的一种作陪衬。保留大面积低纹理的呼吸处。不要每个格口都塞满金。参看 [Wallace Collection · 一对鎏金铜饰牌](https://www.wallacecollection.org/explore/explore-in-depth/riesener/the-furniture/gilt-bronze-plaques/gilt-bronze-plaques-f295-and-f296/)、[The Met · Chesterfield House 的楼梯栏板](https://www.metmuseum.org/art/collection/search/204561)、[Wallace Collection · Riesener 的金属包件](https://www.wallacecollection.org/explore/explore-in-depth/riesener/the-designs-materials-and-techniques/rieseners-gilt-bronze-mounts/)。
- 同一纹样可以在三个尺度上变化。远处圆拱下的扇形分瓣，中距栏杆的曲线折返，近处拉手的转角。允许石材只保轮廓，金属细到一处叶尖，织物只留颜色。若全部满亮，删去中间重复的那层再对照。
- 重点检查有色玻璃、窗对面的暗面以及亮源的背面。[凡尔赛宫 · 镜厅的日常光与宴会光](https://en.chateauversailles.fr/discover/estate/palace/hall-mirrors)、[V&A · How was it made? Stained glass](https://www.vam.ac.uk/articles/how-was-it-made-stained-glass) 提醒先想图案、支撑、对面和活动时段。原版彩玻无法直接提供写实彩光。若手绘落色，要沿开口方向延伸到接收面并与门洞、柱影断开。明示原版时不可依赖光影包、实体贴片或改材质。

[彩窗试验](index.html#glass)中，固定 349 格玻璃占位与色块总量，先打散再组织花心、放射线和外轮廓。正面缩小后看线是否还连贯。另一轮保留图案与中心灯，隔一格试三种背后空间。

| 背后 | 白天与夜间的差别 | 根据用途取舍 |
|---|---|---|
| 349 处全亮 | 夜里整轮自亮，边框也受到照明，反面像灯箱 | 适合单面灯幕，背后需真实检修层 |
| 105 处选择性发光，其余白底 | 中心、局部花瓣和环带留亮，暗处与窗格有落差 | 适合遮住设备的装饰窗，反面另处理 |
| 0 处背板，后墙也开洞 | 白日能见后景，黑夜主色收暗，只留原有灯点 | 适合两侧都能走到、需要透景的窗 |

这些是图案的三次实测，不能据此规定固定点灯比例。背后有走廊时直接让灯在走廊里出现也可能更好。

## 交接

**先画一段穿透外墙、楼面和屋面的剖面。** 重量、流水和脚步各走一遍。游戏里把力的路径做得可信，不以视觉检查声称真实结构安全。

| 从哪儿追 | 看哪几处 | 出错时优先改 |
|---|---|---|
| 屋脊向下 | 檩条或壳肋、墙顶梁、柱头、台基、台阶与原地面 | 开窗切断梁就挪柱网或补过梁，不能只在断口贴一块金 |
| 拱心向侧下 | 拱券厚度、起拱线、束柱或墩、侧屋面和外侧承托 | 共用墩放在相邻拱真正相接处，沿端跨斜看能否承接 |
| 雨水向外 | 坡、谷、沟、落口、转弯、立管卡、离墙的出水和地沟 | 两坡相迎先留沟，出水别正对台阶顶端，近路别切断水道 |
| 人与维修件 | 可开启的扇、楼上接缝、楼梯平台、夹层口、屋面出口 | 围栏转角和吊灯常会占掉实际净空，拿最终碰撞去走 |

**柱式和空隙。** [The Met · Architecture in Ancient Greece](https://www.metmuseum.org/pt/essays/architecture-in-ancient-greece)、[The Met · Architecture in Renaissance Italy](https://www.metmuseum.org/fr/essays/architecture-in-renaissance-italy)、[xv12commander · Classical Tutorial I](https://www.planetminecraft.com/project/tutorial-4733295/) 用柱、檐和人体一起判断尺度。一次[柱脚试验](index.html#column)将五格轴距上的柱脚从三格宽试到一格宽。相邻外包络之间从两格变四格，通道敞开了，根部也变轻了。立在直达台面的细柱可收脚，纪念柱若显头重就放大开间、连为矮座或后移人行线。在小尺度下宁可把线脚合并，保留柱头向檐下展开的阴面。

**连续拱列。** 借 [The Met · Gothic Art](https://www.metmuseum.org/essays/gothic-art)、[Pont du Gard · 三层拱券](https://pontdugard.fr/en/discover/monument)。先定公共起拱标高，改变宽跨与窄跨的弧高或尖点。沿弧中心排石，让拱脚收回墩的顶面。必要时把上层小拱的轴落到横梁上，别强迫所有拱上下绝对重合。扶壁接外墙的位置应和内侧肋或主要横梁有关。到端部补侧向闭合。

### 双层壳

[佛罗伦萨主教座堂 · Brunelleschi Dome](https://duomo.firenze.it/en/discover/dome)、[圣保罗座堂 · Wren 穹顶方案迭代](https://www.stpauls.co.uk/5-designs-for-dome-c-1685-1710) 提供两道独立判断。外壳要从远方高过屋脊，内壳要从人眼清楚展开，两者可共用鼓座但采用不同的曲率。先定内净空、外轮廓和检修间隙。分别采样内外边界，分出朝内的饰面、厚芯和外瓦，肋从同一分瓣基准出发并收进顶环。门窗、灯亭与故意洞口在清单里标记。

1. 小试把内层刷成高反差临时色。单层贴瓦过薄，内色会沿同一排接缝跳到外表面。先看内部、顶部斜角和剖切，把重合格挑出来。
2. 让内腔和外皮有独立占位。若取整后挤成一格，改外坡或抬高鼓座，给厚度优先权。边棱留给交接石，避免按脚本运行顺序互相盖掉。
3. 在检查用的内存副本封住预期通口。从腔内按六个面灌入，若能到壳外，定位第一个走漏的带。正例通过后挖一个偏轴测试孔，确保坏例确实被抓到。对角漏光、半砖、透明材质、拼面仍须实机看。参见[壳体小试](index.html#vault)及[曲面](form.md)。
4. 去掉临时色并重验。内外高差没有空间放灯就不要硬塞。保留肋的连续性比把每一块都改花更有用。

排水、湿痕与检修连续看 [Historic England · Rainwater Systems](https://historicengland.org.uk/advice/technical-advice/retrofit-and-energy-efficiency-in-historic-buildings/resilient-rainwater-systems/inspection-maintenance-and-repair-of-rainwater-systems/)、[SPAB · Rainwater fittings](https://www.spab.org.uk/advice/rainwater-fittings)、[SPAB · Stone walls](https://www.spab.org.uk/advice/stone-walls)、[NPS · Mortar, Unsung Hero of History](https://www.nps.gov/articles/000/mortar-unsung-hero-of-history.htm) 和[使用痕迹](route.md)。
