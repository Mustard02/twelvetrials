# Axiom 技法与预设

接到 Axiom 施工需求，从下面挑最能解决当前构件问题的工具。先在一样的朝向、方块和光照下做短样，再检查玩家视角和保存结果。官方文档给出工具行为，表中的参数是可调的起点。

| 要解决的问题 | 实施方法 | 实样检查 |
| --- | --- | --- |
| 窗格断连、薄石肋 | Tinker 局部调连接，见[特殊状态](special-block-states.md)。 | 恢复更新，改动相邻实块后回读。 |
| 窗下短影、灯下铺地 | 在副本用 Autoshade 估计受光范围，分材质修边，见[手绘光影](painted-light.md)。 | 对照无光影包画面，查漏光和双影。 |
| 等间距的梁架、立柱和窗列 | 先建一开间并确定轴距。用 Clone 复制单件，规则排列用 Stack。 | 看端头余量、实际净宽和窗框朝向。 |
| 金字塔、斜撑和尖屋顶 | 先定接地截面和最高点。用 Smear 复制一条带台阶的斜向轮廓，分段转角。 | 对照两头，查缺角和楼梯状态。 |
| 延长连续的檐口、石墙或孔道 | 用 Builder Mode 的 Extrude 试拉一格。不同材料和平面错开的部位分别处理，收边单做。 | 查看接头、背衬和开口净空。 |
| 主轴对称与旋转构件 | Setup Symmetry 先决定轴落在中心方块还是缝。复制品用 Gizmo 的轴向或 90° 旋转。 | 检查中心重复列、非完整方块朝向和基准标高。 |
| 规则选择、弯岸选区和已连成一组的构件 | 规则范围用 Box Select，弯岸用 Lasso，连通块用 Magic Select。 | 先看选区轮廓，再查背面和地下。 |
| 连续铺出坡道或山路 | Slope 的 Plane 先连两端。切坡用 Smooth 轻收坡肩，外露岩面再少量 Roughen。 | 在路中间实走，检查坡脚、侧挡墙和转弯视距。 |
| 自然散布树、灌木、碎石 | Stamp 装几个近似尺度的蓝图，用 Deferred 预览。先看间距，再开随机朝向与权重。 | 排除路、水面、房檐和主要视廊，确认树根接地。 |
| 连续的软灰、暖砖和青绿铜色 | Gradient Helper 先找邻色，把候选铺在实际露出的面上。优先筛掉纹理反差过强的候选。 | 近看缝线，隔岸看整体明度，保证亮边和深基脚有用途。 |
| 可跨多次刷涂的潮线 | Gradient Painter 选 Plane，锁定两端。以一个可见的水位或铺地标高为底，再做短段破边。 | 低处逐步变暗，水迹向下收束。檐线、门框、疏水口仍清楚。 |
| 木梁或墙体的竖向雨痕 | Noise Painter 开 3D 和 Anisotropic，沿水迹方向拉长，秩序相近的下一段沿用同一 seed。 | 第一遍只上近色。苔和粗纹在近处可见，远看仍读得出结构。 |
| 小面积修补或灰浆脱落 | 先用 Painter 做一两段替换，再手修错缝。用 Block + Surface 类遮罩限制材料。 | 深色砖和粗纹分开，三处对照目标面、同材区外及薄构件。 |
| 有条件的精细刷涂 | 用规则块组合 AND、OR、NOT、OFFSET。规则难表达时再用已核过代码的 Lua Mask 或 Script Brush。 | 小范围比对方块和状态。需要楼梯、半砖属性时单测其朝向、水浸和上下半。 |

工具原文见 [Builder 工具](https://axiomdocs.moulberry.com/builder/buildertools/intro.html)、[选区](https://axiomdocs.moulberry.com/editor/selections.html)、[Stamp](https://axiomdocs.moulberry.com/tools/drawing/stamp.html)、[Noise Painter](https://axiomdocs.moulberry.com/tools/painting/noisepainter.html)、[Gradient Painter](https://axiomdocs.moulberry.com/tools/painting/gradientpainter.html)、[遮罩](https://axiomdocs.moulberry.com/editor/windows/toolmasks.html) 和 [Script Brush](https://axiomdocs.moulberry.com/tools/painting/scriptbrush.html)。

## 可以保存的东西

- **Tool Preset** 保存工具参数。配置好工具后按预设栏旁的加号，命名保存。文件在实例的 config/axiom/tool_presets 下，按工具放入子目录，格式为压缩 NBT。换场地后重设刷涂端点、选区和遮罩。 [官方预设](https://axiomdocs.moulberry.com/editor/toolpresets.html)
- **Palette** 保存一组候选方块，可拖入支持多方块的工具。保存「软灰干砌」「潮湿灰脚」「暖砖修补」三组可以快速试色。直接拖到选区会随机替换，一级结构或有方向的块先单独筛。 [官方 Palette](https://axiomdocs.moulberry.com/editor/windows/palette.html)
- **Tool Mask** 保存只影响哪些方块的规则。窗口顶部的规则字符串可复制。贴近水和桥脚时先试「允许修改的原方块 AND 暴露表面」，再按需要把门框、其他相邻材料和水浸方块排除。 [官方工具遮罩](https://axiomdocs.moulberry.com/editor/windows/toolmasks.html)
- **Blueprint** 保存几何、方块状态和可选实体。剪贴板里有构件时 Ctrl+P，保存 .bp 到 config/axiom/blueprints。结构和局部做旧可以分两个文件，共用同一个坐标锚点。放置时检查居中、粘贴空气和实体选项。 [官方蓝图](https://axiomdocs.moulberry.com/editor/windows/blueprints.html)

## 先试这些参数

| 工具 | 预设配方 | 用在哪里 |
| --- | --- | --- |
| Gradient Painter | 潮线 Plane、Linear、半径 3，深端用凝灰岩，向上过渡裂纹石砖、安山岩。手动锁定两端。 | 河岸墙的墙脚。端点上下只差数格，遇抬高的路口分段处理。 |
| Gradient Painter | 渗水点 Sphere、Linear、半径 2，近处安山岩，向外过渡石头和磨制安山岩。 | 排水口周围先做浅变化，少量带苔石砖留到单独补点。 |
| Noise Painter | 竖向旧痕用 Simplex，3D 开，试一个 octave，Y 轴尺度比 X 和 Z 大，记录 seed。 | 先在小面试纹理尺度。墙宽大时，优先把粗料分布交给遮罩或单独手修。 |
| Stamp | 岸边灌木先用 Deferred，保留三种矮丛，试 100% 或略大的 Min Spacing。 | 放置后从步道看几何遮挡和植被高低。 |

Java 1.21.1 与 Axiom 6.1.5 上核验了三份预设的原生 NBT、原生设置回读及预设列表发现。文件按工具分目录放在 [axiom-presets-1.21.1](axiom-presets-1.21.1/)。Plane 与 Sphere 是两份独立的 Gradient Painter 配置，第三份是 Noise Painter 的软灰竖向纹理。锁点是现场操作。预设笔划效果待用现场样段验证。

## 研习记录与工具协作

记录任务、工具和版本、建筑部位、参数或文件、测试坐标、同视角前后图、保护点和撤销结果。导入社区资源时记录作者、来源、许可、所需版本和方块依赖。原 Axiom Asset Library 页面已宣布关闭。公开入口优先查 Axiom 官方 Discord 的 resources、showcase 和 building-advice，视频可从已有技法索引按目标回查。 [旧资产站公告](https://axiomassets.net/browse) · [Axiom Discord](https://discord.gg/axiomtool) · [T044 材质层次演示](https://www.youtube.com/watch?v=dWZgu76buDw&t=846s)

- 需要读地形、设计构件和核对原版材料时可配合 minecraft-build-design 或造境 SDK。脚本生成的方块清单可交给 Axiom 蓝图落块，完成后用 Minecraft 存档和近景复查。
- 要跨服务器交付构件时可查 minecraft-worldedit-ops。Axiom 文档支持从剪贴板导入 schematic，使用前实测锚点、空气语义、方块朝向和实体。 [官方剪贴板](https://axiomdocs.moulberry.com/editor/windows/clipboard.html)
- 如果工具清单里有 VibeCraft MCP，可用 generating-terrain 搭场地、量坡和复核地形，再用 Axiom 处理视觉构件或材质。若能调用 computer-use，则可实测右 Shift、选区、工具笔划和预设菜单。记录实际落块的工具。本轮环境的工具清单未发现 Axiom 或 VibeCraft MCP。
