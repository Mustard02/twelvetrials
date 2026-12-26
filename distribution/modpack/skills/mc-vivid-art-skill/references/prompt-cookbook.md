# ComfyUI 提示词实战手册（Prompt Cookbook）

所有模板均针对本地 **RTX 5060 8GB + `DreamShaperXL_Turbo_v2_1.safetensors`（`--lora none`）** 实测验证。

---

## 1. 通用推荐采样参数

| 场景 | 分辨率 | Steps | CFG | Sampler / Scheduler | LoRA |
| --- | --- | --- | --- | --- | --- |
| 角色 / 龙娘 / NPC 概念立绘 | `832 × 1216` | `10` | `2.2` | `dpmpp_sde` / `karras` | `none` |
| 巨兽 / 龙鱼 / Boss 概念图 | `1024 × 1024` 或 `1344 × 768` | `10` | `2.2` | `dpmpp_sde` / `karras` | `none` |
| 正交无缝单材质母版 | `512 × 512` | `8` | `2.2–2.3` | `dpmpp_sde` / `karras` | `none` |

### 默认负面提示词（概念图）
```text
grey, muddy, desaturated, dull colors, dark lighting, gloomy, gritty, dirty, fog, low contrast, lego, plastic toy, blurry, cropped, cut off feet, extra limbs, deformed hands, text, watermark, signature, logo, ui, photorealistic photo
```

### 默认负面提示词（无缝单材质母版）
```text
grey, muddy, desaturated, black background, dark background, gaps, empty space, loose objects, floating gems, separate stones, grid tiles, bricks, border, frame, vignette, character, person, knight, 3d perspective, text, watermark, blurry
```

---

## 2. 概念图三方案出图模板（Mode A）

### 模板：龙娘 / 奇幻女战神立绘（已实测爆款：方案 C · 绯金战神龙姬）
```text
masterpiece anime fantasy RPG full body character concept art, bright luminous war-god valkyrie dragon girl sentinel, head to toe standing pose, lustrous ivory-silver long flowing hair with crimson ribbons, majestic curved bright gold and ruby-tipped dragon horns, vivid golden-amber eyes, proud crimson-and-gold armored dragon tail curving gracefully behind her, crisp snow-white and vivid royal scarlet pleated valkyrie battle tunic with gleaming bright gold breastplate and war-god gilded belt, flowing scarlet-and-gold cape, holding a gleaming golden halberd spear and polished round golden hero shield, bright sunlit olympian golden sky background, vivid clean high-saturation colors, crisp anime game illustration
```

### 模板：高净度东方圣殿海龙 / 无翼龙鱼 Boss
```text
masterpiece stylized fantasy RPG boss concept art, wingless legless majestic sea-dragon fish sovereign rising from sunlit turquoise ocean waves, sculpted prismarine-turquoise armored dragon scales, luminous snow-white jade dorsal plates, gleaming royal temple gold swept branching horns and fin clasps, piercing glowing sky-cyan eyes, sweeping saber pectoral fins and crescent forked tail fin, crackling crisp ice-white and azure lightning arcs, dramatic bright storm-lit sky, vivid jewel-tone high clarity colors, crisp painterly game art
```
*(额外负面词：`wings, feathered wings, bat wings, legs, four legs, paws, muddy grey, lego`)*

---

## 3. 无缝单材质母版模板（Mode B · 512×512 正交平视）

### 已实测 100% 致密无空隙的直出模板

1. **鲜明海晶青碧重叠龙鳞 (`mat_prismarine_scales_vivid`)**
   ```text
   seamless flat orthographic top-down hand-painted game texture, vibrant jewel turquoise and bright ocean aquamarine overlapping dragon scales, luminous cyan-teal specular edges, crisp stylized fantasy RPG diffuse albedo texture, clean vivid colors, even flat lighting, tileable full frame
   ```
2. **亮白玉石大理石 (`mat_white_jade_bright`)**
   ```text
   macro flat surface texture of pure luminous snow-white jade porcelain marble with delicate pale aqua-ice crystalline shimmer, bright clean temple alabaster stone, zero dark grey smudges, stylized RPG texture, bright sunlit lighting
   ```
3. **皇家绯红丝绒 (`mat_crimson_velvet`)**
   ```text
   seamless flat orthographic top-down hand-painted game texture, rich vivid royal scarlet crimson silk velvet fabric cloth, luminous ruby-red sheen and soft fine woven threads, crisp stylized fantasy RPG diffuse albedo texture, bright vibrant red, even flat lighting, tileable full frame
   ```
4. **暖象牙金线巴洛克织锦 (`mat_ivory_brocade_robe`)**
   ```text
   seamless flat orthographic top-down hand-painted game texture, clean luminous creamy snow-ivory silk cloth fabric with subtle woven golden thread brocade texture, bright sunlit temple vestment textile, crisp stylized fantasy RPG diffuse albedo texture, even flat lighting, tileable full frame
   ```
5. **连续翡翠晶石面 (`mat_emerald_crystal`)** *(关键：用 `ice glacier wall` 而非 `gemstone`，杜绝黑底漂浮宝石！)*
   ```text
   macro flat surface texture of translucent glowing bright emerald green jade ice glacier wall, vivid sparkling mint and emerald crystalline veins covering 100 percent of frame, luminous stylized RPG texture, bright even lighting
   ```
6. **致密青蓝翠绿手绘羽毛 (`mat_teal_slate_feathers`)**
   ```text
   seamless flat orthographic top-down hand-painted game texture, tightly packed dense overlapping bright ocean-teal cerulean-blue and rich olive-emerald bird wing plumage feathers filling entire frame edge to edge, soft layered scalloped feather pattern with zero dark gaps, stylized fantasy RPG albedo texture, bright even lighting
   ```
7. **耀金金属板 (`mat_radiant_gold_armor` → 中心裁切为 `mat_gold_plate_clean`)**
   ```text
   seamless flat orthographic top-down hand-painted game texture, bright gleaming royal burnished gold armor metal plate, rich sunlit warm yellow-gold highlights and engraved filigree sheen, crisp stylized fantasy RPG diffuse albedo texture, luminous metallic shine, even flat lighting, tileable full frame
   ```
   *(若外圈带雕花边框，用 `remap_material.py --crop 148,160,364,352 --resize 256 --sat 1.18 --val 1.12` 提取纯净无边框锤纹金面！)*

---

## 4. 常见扩散翻车模式与秒级修复法

| 翻车现象（QC 必查） | 根因 | 秒级修复方案 |
| --- | --- | --- |
| 羽毛/鳞片之间出现**大块黑底缝隙** | 扩散模型把单个羽毛当独立物件排布 | 直接拿已验收的致密母版（如 `mat_teal_slate_feathers` / `mat_prismarine_scales_vivid`），用 `scripts/remap_material.py` 做 HSV 色彩重映射（如转成暖金羽毛或绯红龙鳞），100% 致密零缝隙！ |
| 水晶/宝石变成**漂浮在黑底上的离散多面体** | 提示词写了 `gemstone / gems` | 改用 `macro flat surface texture of translucent glowing emerald jade ice glacier wall covering 100 percent of frame` |
| 金属板里**莫名出现一名完整骑士或方格砖墙** | 提示词写了 `knight` 或 `armor plate` 触发了角色先验 | 拿已裁切干净的锤纹金属板（`mat_gold_plate_clean`）做 HSV 重映射成冷蓝精锻钢（`--target-hue 0.615 --sat 0.45 --val 0.58 --lift 0.04`） |
| 整体发灰发暗 | 负向未排灰暗、或后处理压低了 Saturation/Brightness | 始终带抗灰暗负面词，并在烘焙端禁止 `Color < 0.9` / `Brightness < 0.9` |
