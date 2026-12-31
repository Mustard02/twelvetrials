"""Generates the MC 1.20.1 datapack `twelvetrials_story` for the 4-Act Main Storyline & Quest Guidance."""
from __future__ import annotations

import json
import os
import shutil


def _write(path: str, content: str) -> None:
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        f.write(content.strip() + "\n")


def _write_json(path: str, obj: dict) -> None:
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write("\n")


def _tellraw_obj(parts: list[dict]) -> str:
    return "tellraw @a " + json.dumps(parts, ensure_ascii=False)


def _btn(label: str, cmd: str, color: str = "aqua", hover: str = "点击执行") -> dict:
    return {
        "text": label,
        "color": color,
        "bold": True,
        "underlined": True,
        "clickEvent": {"action": "run_command", "value": cmd},
        "hoverEvent": {"action": "show_text", "contents": hover},
    }


def _bar(name: str, color: str = "yellow", value: int = 0, max_val: int = 14) -> str:
    # Bossbar replaced by unified [J] Adventure Journal & top-center Compass Bar.
    # Returning empty string prevents invalid bossbar color parse errors (aqua/gold/light_purple).
    return ""


def _adv(icon: str, title: str, desc: str, parent: str | None = None, frame: str = "task", show_toast: bool = True) -> dict:
    obj: dict = {
        "display": {
            "icon": {"item": icon},
            "title": {"text": title},
            "description": {"text": desc},
            "frame": frame,
            "show_toast": show_toast,
            "announce_to_chat": True,
            "hidden": False,
        },
        "criteria": {
            "story_flag": {"trigger": "minecraft:impossible"},
        },
    }
    if parent:
        obj["parent"] = parent
    else:
        obj["display"]["background"] = "minecraft:textures/block/calcite.png"
    return obj


def write_story_datapack(save_dir: str) -> str:
    dp_root = os.path.join(save_dir, "datapacks", "twelvetrials_story")
    if os.path.isdir(dp_root):
        shutil.rmtree(dp_root)

    fn_dir = os.path.join(dp_root, "data", "tt_story", "functions")
    adv_dir = os.path.join(dp_root, "data", "tt_story", "advancements")
    tag_dir = os.path.join(dp_root, "data", "minecraft", "tags", "functions")

    # 1. pack.mcmeta & minecraft tags
    _write_json(os.path.join(dp_root, "pack.mcmeta"), {
        "pack": {
            "pack_format": 15,
            "description": "赫拉圣城 · 起始城镇四幕主线剧情与任务引导数据包 (Twelve Trials)",
        }
    })
    _write_json(os.path.join(tag_dir, "load.json"), {"values": ["tt_story:load"]})
    _write_json(os.path.join(tag_dir, "tick.json"), {"values": ["tt_story:tick"]})

    # 2. Advancements
    _write_json(os.path.join(adv_dir, "root.json"), _adv(
        "minecraft:iron_sword", "赫拉圣城 · 曙光启程", "踏入起始城镇四幕主线故事", None, "task", False
    ))
    _write_json(os.path.join(adv_dir, "act1_dragon.json"), _adv(
        "minecraft:nether_star", "第一幕 · 林中坠星", "在西侧森林发现重伤的龙人守望者并带回村庄", "tt_story:root", "goal"
    ))
    _write_json(os.path.join(adv_dir, "act2_crystal.json"), _adv(
        "minecraft:amethyst_shard", "第二幕 · 侵蚀微光", "探索北坡洞穴获取异常晶石线索与治愈水晶", "tt_story:act1_dragon", "goal"
    ))
    _write_json(os.path.join(adv_dir, "act3_tragedy.json"), _adv(
        "minecraft:shield", "第三幕 · 暗夜破晓", "潜行救出守望者并在南门击退袭击代行者", "tt_story:act2_crystal", "challenge"
    ))
    _write_json(os.path.join(adv_dir, "act4_journey.json"), _adv(
        "minecraft:totem_of_undying", "第四幕 · 复仇之途", "带着谜团与守望者踏上追查幕后真相的旅途", "tt_story:act3_tragedy", "challenge"
    ))
    _write_json(os.path.join(adv_dir, "act2_ash_road.json"), _adv(
        "minecraft:campfire", "第二大幕 · 灰烬驿道", "遇马夫霍德，收老熟人来信，于篝火初夜整备再战", "tt_story:act4_journey", "goal"
    ))
    _write_json(os.path.join(adv_dir, "act2_nemean_lion.json"), _adv(
        "minecraft:golden_helmet", "第一试炼 · 金鬃破皮", "击败涅墨亚狮王，并在黄金魂核前作出首次命运抉择", "tt_story:act2_ash_road", "goal"
    ))
    _write_json(os.path.join(adv_dir, "act2_old_debt.json"), _adv(
        "minecraft:prismarine_crystals", "旧债裂痕 · 银龙往事", "揭开灾厄之王原名「铁誓者 · 瓦伦」曾是前代试炼者的真相", "tt_story:act2_nemean_lion", "goal"
    ))
    _write_json(os.path.join(adv_dir, "act2_vengeance_done.json"), _adv(
        "minecraft:soul_lantern", "焦土与金鬃 · 血仇落幕", "清算铁誓者 · 瓦伦，取得冥火裂隙魂灯与风暴海图残页", "tt_story:act2_old_debt", "challenge"
    ))

    # 3. load.mcfunction
    _write(os.path.join(fn_dir, "load.mcfunction"), f"""
scoreboard objectives add tt_stage dummy "主线阶段"
scoreboard objectives add tt_timer dummy "剧情计时"
scoreboard objectives add tt_busy dummy "过场锁"
scoreboard objectives add tt_interact trigger "剧情交互"
scoreboard objectives add tt_stealth dummy "潜行警戒"
scoreboard objectives add tt_lake_kills minecraft.killed:minecraft.zombie
scoreboard objectives add tt_cave_done dummy "洞穴线索"
fill -28 75 -22 -28 76 -22 minecraft:air
fill -28 75 -20 -28 76 -20 minecraft:air
setblock -28 78 -25 minecraft:lantern[hanging=true]
bossbar add tt_story:quest {{"text":"赫拉圣城 · 主线剧情","color":"gold","bold":true}}
bossbar set tt_story:quest players @a
bossbar set tt_story:quest visible false
scoreboard players enable @a tt_interact
execute unless score #stage tt_stage matches 1..35 run scoreboard players set #stage tt_stage 0
execute unless score #busy tt_busy matches 0..1 run scoreboard players set #busy tt_busy 0
{_tellraw_obj([
    {"text": "[十二试炼 · 主线] ", "color": "gold", "bold": True},
    {"text": "「赫拉圣城」四幕主线任务引导已加载！ ", "color": "yellow"},
    _btn("[点击开始主线序章]", "/function tt_story:start", "green", "传送到铁匠铺并开启第一幕"),
    {"text": "  ", "color": "white"},
    _btn("[查看当前指引]", "/function tt_story:guide", "aqua", "显示当前任务目标与坐标"),
])}
""")

    # 4. clear_story_mobs.mcfunction
    _write(os.path.join(fn_dir, "clear_story_mobs.mcfunction"), """
twelvetrials scene reset_all_npcs
""")

    # 5. start / next / goto_act* / guide
    _write(os.path.join(fn_dir, "start.mcfunction"), """
function tt_story:clear_story_mobs
scoreboard players set #busy tt_busy 0
scoreboard players set #cave_done tt_cave_done 0
scoreboard players set #stealth tt_stealth 0
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
advancement grant @a only tt_story:root
weather clear
time set 1500
bossbar set tt_story:quest players @a
bossbar set tt_story:quest visible false
tp @a -57 75 19 90 0
function tt_story:enter_stage_1
""")

    _write(os.path.join(fn_dir, "goto_act1.mcfunction"), "function tt_story:start")
    _write(os.path.join(fn_dir, "goto_act2.mcfunction"), """
function tt_story:clear_story_mobs
scoreboard players set #busy tt_busy 0
bossbar set tt_story:quest players @a
give @a minecraft:iron_sword{display:{Name:'{"text":"铁匠赠予的铁剑","color":"white","italic":false}'}} 1
give @a minecraft:bread{display:{Name:'{"text":"温热的干粮","color":"gold","italic":false}',Lore:['{"text":"母亲塞进你行囊里的面包，还带着麦香。","color":"gray","italic":false}']}} 2
give @a minecraft:blackstone{display:{Name:'{"text":"焦黑龙鳞","color":"dark_red","italic":false}',Lore:['{"text":"林中坠落处捡到的鳞片，微烫而坚硬。","color":"gray","italic":false}']}} 1
advancement grant @a only tt_story:act1_dragon
tp @a 24 75 20 -90 0
function tt_story:enter_stage_6
""")
    _write(os.path.join(fn_dir, "goto_act3.mcfunction"), """
function tt_story:clear_story_mobs
scoreboard players set #busy tt_busy 0
bossbar set tt_story:quest players @a
give @a minecraft:amethyst_shard{display:{Name:'{"text":"异常侵蚀晶石碎片","color":"dark_purple","italic":false}',Lore:['{"text":"从北坡洞穴变异怪身上剥离，渗着黑雾。","color":"gray","italic":false}']}} 1
give @a minecraft:nether_star{display:{Name:'{"text":"治愈水晶","color":"aqua","italic":false}',Lore:['{"text":"星辉大法师炼制，可驱散守望者体内的侵蚀。","color":"gray","italic":false}']}} 1
advancement grant @a only tt_story:act2_crystal
tp @a 0 65 112 180 0
function tt_story:enter_stage_10
""")
    _write(os.path.join(fn_dir, "goto_act4.mcfunction"), """
function tt_story:clear_story_mobs
scoreboard players set #busy tt_busy 0
bossbar set tt_story:quest players @a
tp @a 0 65 123 180 0
function tt_story:enter_stage_14
""")

    _write(os.path.join(fn_dir, "next.mcfunction"), """
execute if score #stage tt_stage matches 0 run function tt_story:start
execute if score #stage tt_stage matches 1 run function tt_story:enter_stage_2
execute if score #stage tt_stage matches 2 run function tt_story:enter_stage_3
execute if score #stage tt_stage matches 3 run function tt_story:enter_stage_4
execute if score #stage tt_stage matches 4 run function tt_story:enter_stage_5
execute if score #stage tt_stage matches 5 run function tt_story:cutscene_carry_0
execute if score #stage tt_stage matches 6 run function tt_story:enter_stage_7
execute if score #stage tt_stage matches 7 run function tt_story:enter_stage_8
execute if score #stage tt_stage matches 8 run function tt_story:enter_stage_9
execute if score #stage tt_stage matches 9 run function tt_story:enter_stage_10
execute if score #stage tt_stage matches 10 run function tt_story:enter_stage_11
execute if score #stage tt_stage matches 11 run function tt_story:enter_stage_12
execute if score #stage tt_stage matches 12 run function tt_story:enter_stage_13
execute if score #stage tt_stage matches 13 run function tt_story:enter_stage_14
execute if score #stage tt_stage matches 14 run function tt_story:finish_act4
execute if score #stage tt_stage matches 20..34 run function tt_story:next_act2
""")

    _write(os.path.join(fn_dir, "next_act2.mcfunction"), """
execute if score #stage tt_stage matches 20 run function tt_story:enter_stage_21
execute if score #stage tt_stage matches 21 run function tt_story:enter_stage_22
execute if score #stage tt_stage matches 22 run function tt_story:enter_stage_25
execute if score #stage tt_stage matches 23 run function tt_story:enter_stage_24
execute if score #stage tt_stage matches 24 run function tt_story:enter_stage_25
execute if score #stage tt_stage matches 25 run function tt_story:enter_stage_26
execute if score #stage tt_stage matches 26 run function tt_story:enter_stage_27
execute if score #stage tt_stage matches 27 run function tt_story:enter_stage_28
execute if score #stage tt_stage matches 28 run function tt_story:enter_stage_29
execute if score #stage tt_stage matches 29 run function tt_story:enter_stage_30
execute if score #stage tt_stage matches 30 run function tt_story:enter_stage_31
execute if score #stage tt_stage matches 31 run function tt_story:enter_stage_32
execute if score #stage tt_stage matches 32 run function tt_story:enter_stage_33
execute if score #stage tt_stage matches 33 run function tt_story:enter_stage_34
execute if score #stage tt_stage matches 34 run function tt_story:finish_act2
""")

    # Act 2 enter_stage_20..34 + finish_act2 + goto_act2_1..5
    for st_num in range(20, 35):
        _write(os.path.join(fn_dir, f"enter_stage_{st_num}.mcfunction"), f"""
twelvetrials act2 enter {st_num}
""")

    _write(os.path.join(fn_dir, "finish_act2.mcfunction"), """
twelvetrials act2 enter 35
""")

    _write(os.path.join(fn_dir, "goto_act2_1.mcfunction"), """
twelvetrials scene ensure_act2_world
give @a minecraft:iron_sword 1
give @a minecraft:shield 1
give @a minecraft:bread{tt_parents_ration:1b,display:{Name:'{"text":"温热的干粮","color":"gold","italic":false}',Lore:['{"text":"母亲塞进你行囊里的面包，还带着麦香。","color":"gray","italic":false}']}} 2
give @a minecraft:amethyst_shard{display:{Name:'{"text":"异常侵蚀晶石碎片","color":"dark_purple","italic":false}',Lore:['{"text":"从北坡洞穴变异怪身上剥离，渗着黑雾。","color":"gray","italic":false}']}} 1
tp @a 0.5 65.1 166.5 0 0
twelvetrials act2 enter 20
""")
    _write(os.path.join(fn_dir, "goto_act2_2.mcfunction"), """
twelvetrials scene ensure_act2_world
twelvetrials scene ensure_crazy_bird_village
give @a minecraft:iron_sword 1
give @a minecraft:shield 1
give @a minecraft:bread{tt_parents_ration:1b,display:{Name:'{"text":"温热的干粮","color":"gold","italic":false}',Lore:['{"text":"母亲塞进你行囊里的面包，还带着麦香。","color":"gray","italic":false}']}} 2
tp @a 76.5 65.1 192.5 -90 0
twelvetrials act2 enter 23
""")
    _write(os.path.join(fn_dir, "goto_act2_3.mcfunction"), """
twelvetrials scene ensure_act2_world
give @a minecraft:iron_sword 1
give @a minecraft:shield 1
give @a minecraft:bow 1
give @a minecraft:arrow 24
give @a minecraft:bread{tt_parents_ration:1b,display:{Name:'{"text":"温热的干粮","color":"gold","italic":false}',Lore:['{"text":"母亲塞进你行囊里的面包，还带着麦香。","color":"gray","italic":false}']}} 2
tp @a -60.5 65.1 246.5 45 0
twelvetrials act2 enter 25
""")
    _write(os.path.join(fn_dir, "goto_act2_4.mcfunction"), """
twelvetrials scene ensure_act2_world
give @a minecraft:bread{tt_parents_ration:1b,display:{Name:'{"text":"温热的干粮","color":"gold","italic":false}',Lore:['{"text":"母亲塞进你行囊里的面包，还带着麦香。","color":"gray","italic":false}']}} 2
give @a minecraft:amethyst_shard{tt_item_id:"lion_crystal_shard",display:{Name:'{"text":"涅墨亚晶石残片","color":"dark_purple","bold":true,"italic":false}',Lore:['{"text":"从涅墨亚狮王胸口剥离的紫晶，与北坡洞穴同源。","color":"gray","italic":false}']}} 1
tp @a -106.5 65.1 286.5 45 0
twelvetrials act2 enter 28
""")
    _write(os.path.join(fn_dir, "goto_act2_5.mcfunction"), """
twelvetrials scene ensure_act2_world
give @a minecraft:iron_sword 1
give @a minecraft:shield 1
give @a minecraft:golden_apple 2
give @a minecraft:bread{tt_parents_ration:1b,display:{Name:'{"text":"温热的干粮","color":"gold","italic":false}',Lore:['{"text":"母亲塞进你行囊里的面包，还带着麦香。","color":"gray","italic":false}']}} 2
give @a minecraft:prismarine_crystals{tt_item_id:"silver_dragon_badge",display:{Name:'{"text":"碎裂的银龙旧徽记","color":"aqua","bold":true,"italic":false}',Lore:['{"text":"圣裔守望者曾赐予前代试炼者的披风徽记。","color":"gray","italic":false}']}} 1
tp @a 28.5 65.1 276.5 0 0
twelvetrials act2 enter 31
""")

    guide_lines = [
        (0, "尚未开启主线。点击 ", _btn("[开始主线序章]", "/function tt_story:start", "green")),
        (1, "第一幕 1/5：铁匠铺 (-59, 75, 18) 拿受损铁剑并在铁砧修复后交给客人艾瑞克 (-56, 75, 22) ", _btn("[交付铁剑]", "/trigger tt_interact set 1")),
        (2, "第一幕 2/5：回主角之家 (-31, 75, 21) 向父母道别 ", _btn("[告别父母]", "/trigger tt_interact set 2")),
        (3, "第一幕 3/5：前往老周养猪场 (-34, 69, 80) 接取采药委托 ", _btn("[接取委托]", "/trigger tt_interact set 3")),
        (4, "第一幕 4/5：出南门去西南野湖 (-46, 65, 146) 击败守怪并采摘疗猪草药 ", _btn("[采摘草药]", "/trigger tt_interact set 4")),
        (5, "第一幕 5/5：循巨响前往西侧森林坠落点 (-82, 64, 143) 查看重伤的守望者 ", _btn("[带回守望者]", "/trigger tt_interact set 5")),
        (6, "第二幕 1/4：前往曙光医馆 (31, 75, 20) 找医生梅琳达诊断 ", _btn("[请教医生]", "/trigger tt_interact set 6")),
        (7, "第二幕 2/4：前往星辉法师塔 (-28, 75, -25) 找大法师塞勒涅 ", _btn("[求助法师]", "/trigger tt_interact set 7")),
        (8, "第二幕 3/4：进北坡侵蚀洞穴 (-32, 73, -60) 击退变异怪并检查发光晶石 ", _btn("[调查晶石]", "/trigger tt_interact set 8")),
        (9, "第二幕 4/4：回星辉法师塔 (-28, 75, -25) 交付材料领取治愈水晶 ", _btn("[领取水晶]", "/trigger tt_interact set 9")),
        (10, "第三幕 1/4：火速赶回曙光广场外缘 (0, 75, 46) 查看袭村异变", None),
        (11, "第三幕 2/4：贴西侧小巷 (X=-45) 潜行绕开广场，从西后门 (-38, 75, 20) 摸回主角之家", None),
        (12, "第三幕 3/4：靠近病床 (-35, 75, 17) 用治愈水晶唤醒守望者 ", _btn("[治愈守望者]", "/trigger tt_interact set 12")),
        (13, "第三幕 4/4：前往南凯旋门 (0, 65, 118) 与守望者击退袭击代行者！", None),
        (14, "第四幕 · 尾声：在南凯旋门 (0, 65, 120) 与守望者核对侵蚀晶石碎片 ", _btn("[踏上旅途]", "/trigger tt_interact set 14")),
        (20, "第二大幕 2.1：沿南门外灰烬驿道 (0, 65, 182) 寻找马夫霍德接取密信与砥石", None),
        (21, "第二大幕 2.1：清理斥候后，回到熄灭篝火 (7, 65, 186) 右键生火整备对话", None),
        (22, "第二大幕 2.1：前往圣阳裂谷 (-68, 65, 252)，或绕道东侧翠羽村 (92, 65, 192)", None),
        (23, "第二大幕 2.2（可选）：在翠羽村 (92, 65, 192) 与四位村民对话搜集线索", None),
        (24, "第二大幕 2.2（可选）：击败疯狂大鸟并在案板前作出抉择", None),
        (25, "第二大幕 2.3：抵达圣阳裂谷试炼碑林 (-68, 65, 252) 并步入斗兽场", None),
        (26, "第二大幕 2.3：击败涅墨亚狮王（撞柱/盾反/咆哮打断 → 空手锁喉）", None),
        (27, "第二大幕 2.3：按 [J] → 神格或与守望者对话，处置涅墨亚黄金魂核", None),
        (28, "第二大幕 2.4：前往裂谷深处暗石祭坛 (-114, 65, 294) 检出旧徽记与残页", None),
        (29, "第二大幕 2.4：返营 (-62, 65, 240) 右键圣裔守望者当面对质", None),
        (30, "第二大幕 2.4：向断翼军营 (28, 65, 286) 或东侧运粮小路 (54, 65, 306) 进发", None),
        (31, "第二大幕 2.5：清理断翼军营外环王旗护卫（≥3 名时王享 75% 减伤）", None),
        (32, "第二大幕 2.5：在旧圣殿前阶 (28, 68, 334) 击败灾厄之王 · 铁誓者瓦伦", None),
        (33, "第二大幕 2.5：处置瓦伦残骸：【吞噬】vs【净化】", None),
        (34, "第二大幕 2.5：右键圣殿后方遗物石匣 (28, 68, 338) 开启第三大幕线索", None),
    ]
    g_cmds = []
    for st, msg, btn in guide_lines:
        parts: list[dict] = [{"text": "[指引] ", "color": "gold", "bold": True}, {"text": msg, "color": "yellow"}]
        if btn:
            parts.append(btn)
        g_cmds.append(f'execute if score #stage tt_stage matches {st} run {_tellraw_obj(parts)}')
    _write(os.path.join(fn_dir, "guide.mcfunction"), "\n".join(g_cmds))

    # 6. Helper encounter spawners
    _write(os.path.join(fn_dir, "spawn_lake_encounter.mcfunction"), """
kill @e[tag=tt_lake_mob]
summon minecraft:zombie -48 65 144 {CustomName:'{"text":"腐化水岸行尸","color":"green"}',Tags:["tt_lake_mob"],PersistenceRequired:1b,HandItems:[{id:"minecraft:wooden_sword",Count:1b},{}]}
summon minecraft:skeleton -44 65 148 {CustomName:'{"text":"林缘骨弓手","color":"gray"}',Tags:["tt_lake_mob"],PersistenceRequired:1b,HandItems:[{id:"minecraft:bow",Count:1b},{}]}
""")

    _write(os.path.join(fn_dir, "spawn_cave_encounter.mcfunction"), """
kill @e[tag=tt_cave_mob]
summon minecraft:zombie -31 72 -56 {CustomName:'{"text":"晶蚀矿工","color":"dark_purple"}',Tags:["tt_cave_mob"],PersistenceRequired:1b,Health:30.0f,Attributes:[{Name:"minecraft:generic.max_health",Base:30.0d}],ArmorItems:[{},{},{},{id:"minecraft:amethyst_shard",Count:1b}]}
summon minecraft:spider -35 72 -59 {CustomName:'{"text":"紫晶畸蛛","color":"light_purple"}',Tags:["tt_cave_mob"],PersistenceRequired:1b,Health:26.0f,Attributes:[{Name:"minecraft:generic.max_health",Base:26.0d}]}
summon minecraft:skeleton -30 72 -61 {CustomName:'{"text":"侵蚀守窟者","color":"dark_purple"}',Tags:["tt_cave_mob"],PersistenceRequired:1b,Health:28.0f,Attributes:[{Name:"minecraft:generic.max_health",Base:28.0d}],HandItems:[{id:"minecraft:bow",Count:1b},{}]}
""")

    _write(os.path.join(fn_dir, "spawn_enforcer_battle.mcfunction"), """
kill @e[tag=tt_enforcer]
twelvetrials scene boss_retreat
summon minecraft:vindicator 0 65 114 {CustomName:'{"text":"灾厄代行者 · 血斧卫","color":"red","bold":true}',Tags:["tt_enforcer"],PersistenceRequired:1b,Health:80.0f,Attributes:[{Name:"minecraft:generic.max_health",Base:80.0d},{Name:"minecraft:generic.attack_damage",Base:7.0d}],HandItems:[{id:"minecraft:iron_axe",Count:1b},{}],ArmorItems:[{id:"minecraft:iron_boots",Count:1b},{id:"minecraft:iron_leggings",Count:1b},{id:"minecraft:chainmail_chestplate",Count:1b},{id:"minecraft:iron_helmet",Count:1b}]}
summon minecraft:pillager -3 65 115 {CustomName:'{"text":"先锋弩手","color":"red"}',Tags:["tt_enforcer"],PersistenceRequired:1b,HandItems:[{id:"minecraft:crossbow",Count:1b},{}]}
summon minecraft:pillager 3 65 115 {CustomName:'{"text":"先锋弩手","color":"red"}',Tags:["tt_enforcer"],PersistenceRequired:1b,HandItems:[{id:"minecraft:crossbow",Count:1b},{}]}
summon twelvetrials:trial_sentinel 2 65 123 {CustomName:'{"text":"圣裔守望者 · 银龙骑士","color":"gold","bold":true}',Tags:["tt_wounded_dragon","tt_story_dragon"],StoryNpc:1b,StoryDowned:0b,StoryFollow:1b,PersistenceRequired:1b}
""")

    # 7. Stage entry functions (1..14)
    _write(os.path.join(fn_dir, "enter_stage_1.mcfunction"), f"""
scoreboard players set #stage tt_stage 1
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
execute as @a[level=..4] run xp set @s 5 levels
setblock -58 78 19 minecraft:lantern[hanging=true]
setblock -62 78 22 minecraft:lantern[hanging=true]
twelvetrials set_main_stage 1
{_bar("【第一幕 1/5】在铁砧修复受损铁剑，并交给客人艾瑞克 (-56, 75, 22)", "yellow", 1)}
playsound minecraft:block.anvil.use master @a ~ ~ ~ 0.8 1.0
title @a times 10 50 15
title @a title {{"text":"第一幕：平静日常","color":"gold","bold":true}}
title @a subtitle {{"text":"铁匠铺打工与修剑教学","color":"yellow"}}
{_tellraw_obj([
    {"text": "[铁匠 · 巴洛] ", "color": "gold", "bold": True},
    {"text": "「小子，客人艾瑞克嫌剑钝了！我先给了你 5 级锻造经验。从旁边的 ", "color": "white"},
    {"text": "铁匠补给箱 (-59, 75, 18)", "color": "aqua"},
    {"text": " 拿上材料在铁砧修好，然后右键艾瑞克或我对话交付！」", "color": "white"},
])}
""")

    _write(os.path.join(fn_dir, "enter_stage_2.mcfunction"), f"""
scoreboard players set #stage tt_stage 2
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
twelvetrials set_main_stage 2
give @a minecraft:iron_sword{{display:{{Name:'{{"text":"铁匠赠予的铁剑","color":"white","italic":false}}',Lore:['{{"text":"看着你长大的铁匠巴洛赠予的初始武器。","color":"gray","italic":false}}']}}}} 1
playsound minecraft:entity.player.levelup master @a ~ ~ ~ 0.7 1.2
{_bar("【第一幕 2/5】回主角之家 (-31, 75, 21) 向父母道别", "yellow", 2)}
{_tellraw_obj([
    {"text": "[剑客 · 艾瑞克] ", "color": "green", "bold": True},
    {"text": "「手艺越来越稳了！多谢你，小家伙。」", "color": "white"},
])}
{_tellraw_obj([
    {"text": "[铁匠 · 巴洛] ", "color": "gold", "bold": True},
    {"text": "「这把新铁剑归你了！顺便回家（-31, 75, 21）跟你爹娘打声招呼、右键聊聊再出门吧。」", "color": "white"},
])}
""")

    _write(os.path.join(fn_dir, "enter_stage_3.mcfunction"), f"""
scoreboard players set #stage tt_stage 3
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
twelvetrials set_main_stage 3
give @a minecraft:bread{{display:{{Name:'{{"text":"温热的干粮","color":"gold","italic":false}}',Lore:['{{"text":"母亲塞进你行囊里的面包，还带着麦香。","color":"gray","italic":false}}']}}}} 2
playsound minecraft:entity.villager.yes master @a ~ ~ ~ 0.9 1.0
{_bar("【第一幕 3/5】前往南谷「老周养猪场」(-34, 69, 80) 接取委托", "yellow", 3)}
{_tellraw_obj([
    {"text": "[母亲 · 克拉拉] ", "color": "light_purple", "bold": True},
    {"text": "「趁热揣着这两块干粮……出门当心点，早点回来吃饭啊。」", "color": "white"},
])}
{_tellraw_obj([
    {"text": "[提示] ", "color": "gray"},
    {"text": "养猪的老周（-34, 69, 80）似乎正在找你，去和他对话吧。", "color": "yellow"},
])}
""")

    _write(os.path.join(fn_dir, "enter_stage_4.mcfunction"), f"""
scoreboard players set #stage tt_stage 4
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
twelvetrials set_main_stage 4
give @a minecraft:cooked_porkchop 4
function tt_story:spawn_lake_encounter
playsound minecraft:entity.pig.ambient master @a ~ ~ ~ 0.9 1.0
{_bar("【第一幕 4/5】出南门前往野湖 (-46, 65, 146) 击败守怪并采摘疗猪草药", "yellow", 4)}
{_tellraw_obj([
    {"text": "[养猪的 · 老周] ", "color": "gold", "bold": True},
    {"text": "「猪圈里那几头宝贝病得不轻！快带上熟肉，出南门往西去野湖边（-46, 65, 146）击退守怪、采回蓝色疗猪草药！」", "color": "white"},
])}
""")

    _write(os.path.join(fn_dir, "enter_stage_5.mcfunction"), f"""
scoreboard players set #stage tt_stage 5
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
twelvetrials set_main_stage 5
give @a minecraft:blue_orchid{{display:{{Name:'{{"text":"疗猪草药","color":"aqua","italic":false}}',Lore:['{{"text":"生长在野湖边，散发清凉的药香。","color":"gray","italic":false}}']}}}} 1
playsound minecraft:entity.generic.explode master @a ~ ~ ~ 1.0 0.65
kill @e[tag=tt_wounded_dragon]
summon twelvetrials:trial_sentinel -82 64 143 {{CustomName:'{{"text":"重伤的守望者","color":"red","italic":true}}',Tags:["tt_wounded_dragon","tt_story_dragon"],StoryNpc:1b,StoryDowned:1b,PersistenceRequired:1b,Invulnerable:1b,NoAI:1b,Rotation:[0.0f,0.0f]}}
title @a times 5 40 15
title @a actionbar {{"text":"西侧森林深处传来一声巨响！","color":"red","bold":true}}
{_bar("【第一幕 5/5】循巨响进入西侧森林坠落点 (-82, 64, 143)", "red", 5)}
{_tellraw_obj([
    {"text": "[异变] ", "color": "red", "bold": True},
    {"text": "——轰！！西侧森林深处传来震耳欲聋的巨响，烟尘直冲树冠！循着西侧光柱过去看看（-82, 64, 143）。", "color": "yellow"},
])}
""")

    # Black-screen audio cutscene carrying Dragon-Girl back to Hero's Home
    _write(os.path.join(fn_dir, "cutscene_carry_0.mcfunction"), """
scoreboard players set #busy tt_busy 1
effect give @a minecraft:blindness 5 0 true
title @a times 5 60 15
title @a title {"text":"……","color":"gray"}
title @a subtitle {"text":"「……别去……宫殿……」","color":"gold","italic":true}
playsound minecraft:entity.ender_dragon.growl master @a ~ ~ ~ 0.25 1.8
tellraw @a [{"text":"[重伤的守望者] ","color":"gold","bold":true},{"text":"「……别去……宫殿……」（话音未落，昏倒在你怀中，身边落下一片焦黑的龙鳞）","color":"gray","italic":true}]
give @a minecraft:blackstone{display:{Name:'{"text":"焦黑龙鳞","color":"dark_red","italic":false}',Lore:['{"text":"林中坠落处捡到的鳞片，残存着古怪的灼烧气息。","color":"gray","italic":false}']}} 1
schedule function tt_story:cutscene_carry_1 2s replace
""")
    _write(os.path.join(fn_dir, "cutscene_carry_1.mcfunction"), """
playsound minecraft:block.grass.break master @a ~ ~ ~ 0.8 0.7
playsound minecraft:entity.player.hurt master @a ~ ~ ~ 0.25 0.6
title @a actionbar {"text":"急促的喘息声……枯枝在脚下不断折断……","color":"gray","italic":true}
schedule function tt_story:cutscene_carry_2 2s replace
""")
    _write(os.path.join(fn_dir, "cutscene_carry_2.mcfunction"), """
playsound minecraft:block.wood.break master @a ~ ~ ~ 0.6 0.8
title @a actionbar {"text":"你咬紧牙关，将他一步步背回了村口……","color":"gray","italic":true}
schedule function tt_story:cutscene_carry_3 2s replace
""")
    _write(os.path.join(fn_dir, "cutscene_carry_3.mcfunction"), """
kill @e[tag=tt_wounded_dragon]
summon twelvetrials:trial_sentinel -35.0 75.56 17.5 {CustomName:'{"text":"昏迷的守望者","color":"gold","italic":true}',Tags:["tt_wounded_dragon","tt_story_dragon"],StoryNpc:1b,StoryDowned:1b,PersistenceRequired:1b,Invulnerable:1b,NoAI:1b,Rotation:[180.0f,0.0f]}
tp @a -30 75 20 90 0
effect clear @a minecraft:blindness
effect clear @a minecraft:slowness
advancement grant @a only tt_story:act1_dragon
scoreboard players set #busy tt_busy 0
function tt_story:enter_stage_6
""")

    _write(os.path.join(fn_dir, "enter_stage_6.mcfunction"), f"""
scoreboard players set #stage tt_stage 6
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
twelvetrials set_main_stage 6
{_bar("【第二幕 1/4】守望者已安置家中，前往曙光医馆 (31, 75, 20) 请教医生", "aqua", 6)}
title @a times 10 50 15
title @a title {{"text":"第二幕：求医与谜团","color":"aqua","bold":true}}
title @a subtitle {{"text":"拜访村医梅琳达，寻找治疗之法","color":"white"}}
{_tellraw_obj([
    {"text": "[提示] ", "color": "aqua", "bold": True},
    {"text": "守望者昏迷不醒，体表泛着诡异的黑灰。快去广场东侧的 ", "color": "white"},
    {"text": "曙光医馆 (31, 75, 20)", "color": "green"},
    {"text": " 右键医生梅琳达对话求救！", "color": "white"},
])}
""")

    _write(os.path.join(fn_dir, "enter_stage_7.mcfunction"), f"""
scoreboard players set #stage tt_stage 7
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
fill -28 75 -22 -28 76 -22 minecraft:air
fill -28 75 -20 -28 76 -20 minecraft:air
setblock -28 78 -25 minecraft:lantern[hanging=true]
twelvetrials set_main_stage 7
playsound minecraft:entity.villager.no master @a ~ ~ ~ 0.9 1.0
{_bar("【第二幕 2/4】前往星辉法师塔 (-28, 75, -25) 求助大法师塞勒涅", "aqua", 7)}
{_tellraw_obj([
    {"text": "[村医 · 梅琳达] ", "color": "green", "bold": True},
    {"text": "「不行……这伤势掺杂着从未见过的侵蚀力量，普通草药毫无用处！快去北边的星辉法师塔（-28, 75, -25）找大法师塞勒涅对话！」", "color": "white"},
])}
""")

    _write(os.path.join(fn_dir, "enter_stage_8.mcfunction"), f"""
scoreboard players set #stage tt_stage 8
scoreboard players set #cave_done tt_cave_done 0
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
twelvetrials set_main_stage 8
function tt_story:spawn_cave_encounter
playsound minecraft:block.amethyst_block.chime master @a ~ ~ ~ 1.0 0.8
{_bar("【第二幕 3/4】探索北坡侵蚀洞穴 (-32, 73, -60)，清理变异怪并调查晶石", "light_purple", 8)}
{_tellraw_obj([
    {"text": "[星辉大法师 · 塞勒涅] ", "color": "light_purple", "bold": True},
    {"text": "「若想炼制『治愈水晶』，必须去塔旁北坡的 ", "color": "white"},
    {"text": "侵蚀洞穴 (入口 -32, 75, -47)", "color": "dark_purple"},
    {"text": " 收集晶髓材料……奇怪，那里的魔物最近像是发了疯一样。」", "color": "white"},
])}
""")

    _write(os.path.join(fn_dir, "enter_stage_9.mcfunction"), f"""
scoreboard players set #stage tt_stage 9
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
twelvetrials set_main_stage 9
give @a minecraft:amethyst_shard{{display:{{Name:'{{"text":"异常侵蚀晶石碎片","color":"dark_purple","italic":false}}',Lore:['{{"text":"洞穴里的魔物并非自然变异——","color":"gray","italic":false}}','{{"text":"它们像是被某种外来能量强行催熟、侵蚀了。","color":"dark_purple","italic":false}}']}}}} 1
give @a minecraft:glowstone_dust{{display:{{Name:'{{"text":"暗影晶髓","color":"light_purple","italic":false}}'}}}} 2
advancement grant @a only tt_story:act2_crystal
playsound minecraft:block.sculk_shrieker.shriek master @a ~ ~ ~ 0.4 1.6
{_bar("【第二幕 4/4】回星辉法师塔 (-28, 75, -25) 合成「治愈水晶」", "aqua", 9)}
{_tellraw_obj([
    {"text": "[发现线索！] ", "color": "dark_purple", "bold": True},
    {"text": "晶石碎片不断渗出微弱的黑雾——这些怪物像是被某种外来力量强行催熟侵蚀了！快回星辉法师塔（-28, 75, -25）与塞勒涅对话交付。", "color": "yellow"},
])}
""")

    _write(os.path.join(fn_dir, "enter_stage_10.mcfunction"), f"""
scoreboard players set #stage tt_stage 10
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
twelvetrials set_main_stage 10
give @a minecraft:nether_star{{display:{{Name:'{{"text":"治愈水晶","color":"aqua","italic":false}}',Lore:['{{"text":"星辉大法师炼制，可驱散守望者体内的侵蚀。","color":"gray","italic":false}}']}}}} 1
twelvetrials scene setup_plaza_raid
weather thunder
time set 14000
playsound minecraft:entity.lightning_bolt.thunder master @a ~ ~ ~ 1.0 0.8
{_bar("【第三幕 1/4】天空骤变！火速赶回曙光广场外缘 (0, 75, 46)", "red", 10)}
title @a times 10 50 15
title @a title {{"text":"第三幕：暗夜袭村","color":"dark_red","bold":true}}
title @a subtitle {{"text":"快拿着治愈水晶赶回村庄！","color":"red"}}
{_tellraw_obj([
    {"text": "[星辉大法师 · 塞勒涅] ", "color": "light_purple", "bold": True},
    {"text": "「治愈水晶好了！等等……听见南边的号角了吗？快回去！」", "color": "white"},
])}
""")

    # Dramatic raid cutscene (restrained, emotional tragedy)
    _write(os.path.join(fn_dir, "raid_beat_0.mcfunction"), """
scoreboard players set #busy tt_busy 1
twelvetrials scene setup_plaza_raid
playsound minecraft:event.raid.horn master @a ~ ~ ~ 1.0 0.85
effect give @a minecraft:darkness 3 0 true
tellraw @a [{"text":"[灾厄之王] ","color":"dark_red","bold":true},{"text":"「交出从宫殿逃来的那条龙。否则，这镇子今天鸡犬不留！」","color":"red"}]
schedule function tt_story:raid_beat_1 3s replace
""")
    _write(os.path.join(fn_dir, "raid_beat_1.mcfunction"), """
playsound minecraft:entity.villager.hurt master @a ~ ~ ~ 0.9 0.7
tellraw @a [{"text":"[父亲 · 亚瑟] ","color":"yellow","bold":true},{"text":"「我们……什么都不知道！放开镇上的人！」","color":"white"}]
schedule function tt_story:raid_beat_2 3s replace
""")
    _write(os.path.join(fn_dir, "raid_beat_2.mcfunction"), """
playsound minecraft:entity.iron_golem.damage master @a ~ ~ ~ 0.8 0.5
twelvetrials scene parents_fall
title @a times 5 35 15
title @a title {"text":"「快跑……！」","color":"dark_red","italic":true}
title @a subtitle {"text":"喊声戛然而止——父母倒在了冰冷的广场石板上。","color":"gray"}
tellraw @a [{"text":"[母亲 · 克拉拉] ","color":"light_purple","bold":true},{"text":"「别碰他——！！」 （一阵沉闷的撞击后，广场归于死寂……）","color":"gray","italic":true}]
schedule function tt_story:raid_beat_3 3s replace
""")
    _write(os.path.join(fn_dir, "raid_beat_3.mcfunction"), """
scoreboard players set #busy tt_busy 0
function tt_story:enter_stage_11
""")

    _write(os.path.join(fn_dir, "enter_stage_11.mcfunction"), f"""
scoreboard players set #stage tt_stage 11
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
twelvetrials set_main_stage 11
{_bar("【第三幕 2/4】绕开广场！贴西巷 (X=-45) 潜行至主角之家西后门 (-38, 75, 20)", "aqua", 11)}
{_tellraw_obj([
    {"text": "[潜行警示] ", "color": "red", "bold": True},
    {"text": "广场中央正被灾厄之王和卫兵严密搜查！请沿着 ", "color": "white"},
    {"text": "青色光粒路线（西侧小巷 X=-45）", "color": "aqua"},
    {"text": " 贴墙根摸回 ", "color": "white"},
    {"text": "主角之家西侧后门 (-38, 75, 20)", "color": "green"},
    {"text": "！", "color": "white"},
])}
""")

    _write(os.path.join(fn_dir, "enter_stage_12.mcfunction"), f"""
scoreboard players set #stage tt_stage 12
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
twelvetrials set_main_stage 12
playsound minecraft:block.wooden_door.close master @a ~ ~ ~ 0.8 0.9
{_bar("【第三幕 3/4】靠近病床 (-35, 75, 17)，用治愈水晶唤醒守望者！", "gold", 12)}
{_tellraw_obj([
    {"text": "[主角之家] ", "color": "gold", "bold": True},
    {"text": "你压低呼吸潜回了家里。右键病床上的守望者，用「治愈水晶」唤醒她！", "color": "white"},
])}
""")

    _write(os.path.join(fn_dir, "enter_stage_13.mcfunction"), f"""
scoreboard players set #stage tt_stage 13
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
twelvetrials set_main_stage 13
clear @a minecraft:nether_star 1
playsound minecraft:block.beacon.activate master @a ~ ~ ~ 1.0 1.2
particle minecraft:totem_of_undying -35 76 17 0.6 0.8 0.6 0.15 45
effect give @a minecraft:regeneration 8 1 true
effect give @a minecraft:strength 120 0 true
{_tellraw_obj([
    {"text": "[圣裔守望者] ", "color": "gold", "bold": True},
    {"text": "「……是你救了我。毁灭宫殿的灾厄之王不知从何获得了暴涨的力量。现在，让我与你并肩迎敌！」", "color": "yellow"},
])}
function tt_story:spawn_enforcer_battle
tp @a 0 65 125 180 0
{_bar("【第三幕 4/4】与守望者击退南门的灾厄代行者！", "red", 13)}
{_tellraw_obj([
    {"text": "[灾厄之王] ", "color": "dark_red", "bold": True},
    {"text": "「哼，暂且留着这小破镇子。代行者，拖住他们——我还有要事！」（灾厄之王化作黑雾退去）", "color": "red"},
])}
""")

    _write(os.path.join(fn_dir, "enter_stage_14.mcfunction"), f"""
scoreboard players set #stage tt_stage 14
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
twelvetrials set_main_stage 14
twelvetrials scene restore_villagers_dawn
advancement grant @a only tt_story:act3_tragedy
weather clear
time set 23500
playsound minecraft:ui.toast.challenge_complete master @a ~ ~ ~ 1.0 1.0
{_bar("【第四幕 · 尾声】黎明余波：与守望者核对异常侵蚀晶石碎片", "gold", 14)}
title @a times 10 60 20
title @a title {{"text":"第四幕：踏上旅途","color":"gold","bold":true}}
title @a subtitle {{"text":"复仇与真相的起点","color":"yellow"}}
{_tellraw_obj([
    {"text": "[圣裔守望者] ", "color": "gold", "bold": True},
    {"text": "「……你刚才问我他为何突然如此强大？我也一无所知。」", "color": "white"},
])}
{_tellraw_obj([
    {"text": "[发现共鸣] ", "color": "dark_purple", "bold": True},
    {"text": "右键南凯旋门旁的守望者，与他核对异常侵蚀晶石碎片。", "color": "yellow"},
])}
""")

    _write(os.path.join(fn_dir, "finish_act4.mcfunction"), f"""
advancement grant @a only tt_story:act4_journey
scoreboard players set #stage tt_stage 15
twelvetrials set_main_stage 15
bossbar set tt_story:quest visible false
playsound minecraft:ui.toast.challenge_complete master @a ~ ~ ~ 1.2 1.1
{_tellraw_obj([
    {"text": "══════ 序章 · 四幕主线完成 ══════\n", "color": "gold", "bold": True},
    {"text": "为了替父母报仇、查明侵蚀晶石背后的黑手，你决定与守望者离开赫拉圣城，踏上十二试炼的征程！\n", "color": "yellow"},
    {"text": "4 秒后自动启程进入第二大幕《焦土与金鬃》……也可立即点击 ", "color": "gray"},
    _btn("[立即开启第二大幕]", "/function tt_story:goto_act2_1", "gold", "前往灰烬驿道开启第二大幕"),
    {"text": "  ", "color": "white"},
    _btn("[重玩序章]", "/function tt_story:start", "green"),
])}
schedule function tt_story:enter_stage_20 4s replace
""")

    # 8. tick.mcfunction — smooth guidance, triggers, proximity & combat detection
    _write(os.path.join(fn_dir, "tick.mcfunction"), """
scoreboard players add #tick tt_timer 1

# Handle clickable / CustomNPCs triggers
execute as @a[scores={tt_interact=1..}] run function tt_story:handle_trigger

# Proximity / combat checks every 10 ticks
execute if score #tick tt_timer matches 10.. run function tt_story:checks_10t
""")

    _write(os.path.join(fn_dir, "handle_trigger.mcfunction"), """
execute if score @s tt_interact matches 1 if score #stage tt_stage matches 1 run function tt_story:enter_stage_2
execute if score @s tt_interact matches 2 if score #stage tt_stage matches 2 run function tt_story:enter_stage_3
execute if score @s tt_interact matches 3 if score #stage tt_stage matches 3 run function tt_story:enter_stage_4
execute if score @s tt_interact matches 4 if score #stage tt_stage matches 4 run function tt_story:enter_stage_5
execute if score @s tt_interact matches 5 if score #stage tt_stage matches 5 unless score #busy tt_busy matches 1 run function tt_story:cutscene_carry_0
execute if score @s tt_interact matches 6 if score #stage tt_stage matches 6 run function tt_story:enter_stage_7
execute if score @s tt_interact matches 7 if score #stage tt_stage matches 7 run function tt_story:enter_stage_8
execute if score @s tt_interact matches 8 if score #stage tt_stage matches 8 run function tt_story:enter_stage_9
execute if score @s tt_interact matches 9 if score #stage tt_stage matches 9 run function tt_story:enter_stage_10
execute if score @s tt_interact matches 12 if score #stage tt_stage matches 12 run function tt_story:enter_stage_13
execute if score @s tt_interact matches 14 if score #stage tt_stage matches 14 run function tt_story:finish_act4
execute if score @s tt_interact matches 20..34 run function tt_story:next_act2
scoreboard players set @s tt_interact 0
scoreboard players enable @s tt_interact
""")

    _write(os.path.join(fn_dir, "particles_5t.mcfunction"), """
# Waypoint ground particles removed — Compass Bar & Minimap handle navigation
""")

    _write(os.path.join(fn_dir, "checks_10t.mcfunction"), """
scoreboard players set #tick tt_timer 0

# Stage 4: clear lake mobs + approach herbs (environmental exploration trigger)
execute if score #stage tt_stage matches 4 unless entity @e[tag=tt_lake_mob] if entity @a[x=-46,y=65,z=146,distance=..5] run function tt_story:enter_stage_5
# Stage 5: hint only — player must right-click wounded Dragon-Girl to converse & carry home
execute if score #stage tt_stage matches 5 unless score #busy tt_busy matches 1 if entity @a[x=-82,y=64,z=143,distance=..8] run title @a actionbar {"text":"林中焦坑里倒着一名重伤的龙人守望者——靠近右键与她对话","color":"gold"}
# Stage 8: inspect glowing crystal cluster in cave (environmental discovery trigger)
execute if score #stage tt_stage matches 8 if entity @a[x=-32,y=73,z=-63,distance=..5] run function tt_story:enter_stage_9
# Stage 10: return to plaza overlook (south or north edge) -> trigger raid cutscene
execute if score #stage tt_stage matches 10 unless score #busy tt_busy matches 1 if entity @a[x=0,y=75,z=46,distance=..10] run function tt_story:raid_beat_0
execute if score #stage tt_stage matches 10 unless score #busy tt_busy matches 1 if entity @a[x=0,y=75,z=6,distance=..10] run function tt_story:raid_beat_0
# Stage 11: stealth check + back door
execute if score #stage tt_stage matches 11 run function tt_story:stealth_check
# Stage 13: defeat enforcer squad -> Act 4
execute if score #stage tt_stage matches 13 unless entity @e[tag=tt_enforcer] run function tt_story:enter_stage_14
""")

    _write(os.path.join(fn_dir, "stealth_check.mcfunction"), """
# Warn / gently push back if player walks straight into guarded plaza center
execute if entity @a[x=0,y=75,z=24,distance=..13] run title @a actionbar {"text":"⚠ 被广场守卫发现了！快往西侧小巷 (X=-45) 撤退！","color":"red","bold":true}
execute if entity @a[x=0,y=75,z=24,distance=..13] run playsound minecraft:entity.pillager.ambient master @a ~ ~ ~ 0.9 0.9
# Safe arrival at Hero's Home west back door
execute if entity @a[x=-39,y=75,z=20,distance=..4] run function tt_story:enter_stage_12
""")

    return dp_root
