# Axiom 原版建筑施工

用 Axiom 做 Minecraft Java 的地形、构件和材质编辑。官方 Modrinth 发布页列出 Fabric，其中有 Java 1.21.1 构建。开工时按游戏版本核对加载器、依赖和实际可用功能。纯原版交付时选目标版本的原版方块和合法状态，并在目标存档检查。Axiom 在这里是施工工具。 [Axiom 发布页](https://modrinth.com/mod/axiom)

默认按右 Shift 打开 Editor Mode。创建世界里找不到第十个快捷栏槽时，可用 `/whynoaxiom` 诊断。实际按键以实例设置为准。 [官方入门](https://axiomdocs.moulberry.com/)

| 要做的事 | 工具与落块方法 | 看哪里 |
| --- | --- | --- |
| 拉长砖墙、檐线或梁 | Builder Mode 的 Extrude 拉伸相连的同方块面。先拉一格确认作用面，在门洞或转角分段。 | 核对门洞净宽、角部露底和背面的实体衬层。 |
| 做对称门楼或柱列 | Setup Symmetry 的节点能落在面、棱和顶点。先决定中心轴穿过单格还是格缝，再各试一个端柱和有朝向的楼梯。 | 看中心是否出现多余一列，再查左右楼梯朝向。贴坡的端头依现场单修。 |
| 摆重复窗、扶壁或岸墙 | 先在 Clipboard 核对选择、偏移与旋转。用 `Ctrl+P` 把剪贴板里的试件存成 Blueprint，给中段、转角、端头分别命名。 | 在测试区旋转 90° 试摆一组，核对墙基标高、接缝和净空。 |
| 连坡道、桥头和山路 | Slope 用 Plane 做坡道主断面，用 Cone 试局部扇形过渡。先量两端标高，大范围分段试。 | 回看路中线和两侧边缘，确认保留岸线、台阶与桥脚都接得上。 |
| 保护窗框、地基与边界 | Tool Masks 按目标方块、方块状态与相邻条件限制画刷。用几种标记块先试选区内目标、选区外同材和需保留构件。 | 一次试刷后核对三处。涉及楼梯和半砖的替换，复查形状、上下半和朝向。 |
| 做柔和灰墙和分区风化 | Gradient Helper 用 OKLab 插值找邻色，候选仍需比露出面的纹理反差。Gradient Painter 可锁定两端，让多次刷涂共用同一基准。Noise Painter 开启 3D 可处理侧面，能用尺度、轴向和种子控制色簇。 | 先定潮线和落水点，低反差为主。近看粗纹有无成团，隔岸看主面会不会变成棋盘。手修门框、转角和排水口。 |

工具来源 [拉伸](https://axiomdocs.moulberry.com/builder/buildertools/extrude.html) · [对称](https://axiomdocs.moulberry.com/builder/buildertools/setupsymmetry.html) · [蓝图](https://axiomdocs.moulberry.com/editor/windows/blueprints.html) · [坡度](https://axiomdocs.moulberry.com/tools/heightmap/slope.html) · [遮罩](https://axiomdocs.moulberry.com/editor/windows/toolmasks.html) · [选色](https://axiomdocs.moulberry.com/builder/gradienthelper.html) · [渐变画刷](https://axiomdocs.moulberry.com/tools/painting/gradientpainter.html) · [噪声画刷](https://axiomdocs.moulberry.com/tools/painting/noisepainter.html)。

复制、对称或换材涉及半砖与楼梯时，先放置首个模块并按[落位和验收规范](slab-and-stair-placement.md)查接触面、上下半、朝向及内外角，再铺开。

涉及非法状态，先开 No Updates 并按[禁更新流程](special-block-states.md#所有非法状态都要禁更新)验证本次操作。Tinker 和 Force Place 仍需配合禁更新。调整特殊状态前，查[版本差异和原版邻块实测](state-update-lab.md)。工具里的操作名和保存属性可能不同，例如栅栏门的降低效果要查 `in_wall`。

第一次实机验证可用一段带门洞、外角和泄水口的临水灰墙。先铺石砖、安山岩和凝灰岩，设遮罩保住门框与水道。只在墙脚和泄水口附近做渐变与粗纹。观察正面和转角，然后撤销一次，确认墙身、开口与周围地面都回到对应状态。要重复使用这段时，再存蓝图并旋转试摆。记录工具版本、前后截图和实际方块状态。

## 已实测的流程

Java 1.21.1、Java 运行时 21、Fabric Loader 0.16.10、Axiom 6.1.5。在独立单人世界由本地 Fabric 测试入口调用 Axiom 蓝图读取、Clipboard、Placement 和历史记录。先从空地放置 6,401 格结构，再用第二份无空气蓝图处理墙脚和出水口的 130 个位置。撤销恢复全部 130 个原状态，重做恢复全部做旧状态。复核了门洞、出水口、水面、灯托和最终存档。实测的是游戏中 Axiom 的蓝图和历史路径。

结构和饰面共用同一锚点。按上墙计划的绝对位置减锚点得到蓝图坐标。饰面层通常关闭粘贴空气和粘贴实体，替换原墙时关闭 Keep Existing。确认本版本的居中选项后再落块。位置保护最好同时保留选区边界和可现场核验的样点。

挑工具、画刷配方和跨工具验收见[技法与预设](axiom-techniques-and-presets.md)。桌面 Editor Mode 的按钮和实际画刷笔划待验证。
