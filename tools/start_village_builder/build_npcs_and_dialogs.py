"""15 Named Characters (1 Dragon-Girl + 14 CustomNPCs), ambient animals, and CustomNPCs dialog/quest files."""
from __future__ import annotations

import json
import os
import shutil
import uuid
from dataclasses import dataclass

from nbt_anvil import (
    Byte,
    Compound,
    Double,
    Float,
    Int,
    IntArray,
    List,
    String,
    TAG_COMPOUND,
    TAG_DOUBLE,
    TAG_FLOAT,
    Tag,
)


@dataclass(frozen=True)
class NpcSpec:
    npc_id: str
    name: str
    title: str
    role_tag: str
    x: int
    y: int  # foot block Y (standing on y-1)
    z: int
    yaw: float
    skin: str
    dialog_id: int
    dialog_title: str
    dialog_text: str
    quest_id: int = -1
    extra_options: tuple[tuple[str, int, str, int], ...] = ()
    is_dragon_girl: bool = False
    walking_range: int = 2
    weapon_id: str = ""
    offhand_id: str = ""


# Exact coordinates aligned with build_sanctuary_town.py
TOWN_NPCS: list[NpcSpec] = [
    NpcSpec(
        npc_id="dragon_girl",
        name="圣裔守望者 · 绯金战神龙姬",
        title="十二试炼引路人",
        role_tag="龙娘 / 试炼总控",
        x=0, y=92, z=-94, yaw=0.0,
        skin="",
        dialog_id=0, dialog_title="", dialog_text="",
        is_dragon_girl=True,
    ),
    NpcSpec(
        npc_id="temple_acolyte",
        name="艾琳",
        title="圣殿侍女",
        role_tag="圣殿接待 / 试炼指引",
        x=-5, y=90, z=-73, yaw=-20.0,
        skin="customnpcs:textures/entity/humanfemale/robeswhiteshepanie.png",
        dialog_id=301,
        dialog_title="圣殿侍女 · 迎宾与指引",
        dialog_text=(
            "欢迎来到「赫拉圣城 · 曙光试炼镇」，旅人。\n\n"
            "圣殿高台之上，绯金战神龙姬正守望着十二试炼的古老盟约。"
            "若你是初次抵达，不妨先去中层集市拜访铁匠、木匠与酒馆老板，"
            "再去南谷梯田看看收成——镇上每个人似乎都有需要勇士伸手相助的心事。\n\n"
            "（后续主线「十二试炼」序章对话可直接在此节点挂载）"
        ),
        extra_options=(
            ("「再给我一本《十二试炼 · 冒险日志》」", 4, "/give @dp twelvetrials:trial_journal", 5635925),
        ),
    ),
    NpcSpec(
        npc_id="blacksmith",
        name="铁锤 · 巴洛",
        title="首席锻造师",
        role_tag="铁匠 / 装备与武器任务线",
        x=-62, y=75, z=20, yaw=-90.0,
        skin="customnpcs:textures/entity/humanmale/minersteve.png",
        dialog_id=302,
        dialog_title="首席锻造师 · 熔炉委托",
        dialog_text=(
            "铿——！看准点，火花溅到眼睛我可不管！\n\n"
            "这镇子看着和平，城外深山里的妖魔却一年比一年躁动。"
            "高炉里的黑曜精铁刚好见底，你要是真想踏上试炼之路，"
            "先把矿石和煤炭筹齐，我给你锻一把趁手的开山刃！"
        ),
        quest_id=301,
        weapon_id="minecraft:iron_pickaxe",
        extra_options=(
            ("「【主线】客人的剑已经修好啦！」", 4, "/trigger tt_interact set 1", 5635925),
        ),
    ),
    NpcSpec(
        npc_id="carpenter",
        name="老林 · 托姆",
        title="大匠木工师",
        role_tag="木匠 / 建设与修缮任务线",
        x=-70, y=75, z=-18, yaw=-90.0,
        skin="customnpcs:textures/entity/humanmale/townsmansteve.png",
        dialog_id=303,
        dialog_title="大匠木工师 · 修缮委托",
        dialog_text=(
            "哈，别踩着我刚刨好的橡木龙骨！\n\n"
            "城里风车、水车和北坡圣廊都要赶在庆典前修缮。"
            "你要是手头有闲余的橡木原木和木板，顺道帮老头子搭把手，"
            "将来你的试炼营地和坐骑马厩，我都给你包圆了！"
        ),
        quest_id=302,
        weapon_id="minecraft:iron_axe",
    ),
    NpcSpec(
        npc_id="elder_farmer",
        name="老麦穗 · 格雷",
        title="梯田老农",
        role_tag="农夫 / 农业与民生任务线",
        x=-60, y=69, z=78, yaw=-90.0,
        skin="customnpcs:textures/entity/humanmale/elderlysteve.png",
        dialog_id=304,
        dialog_title="梯田老农 · 丰收隐忧",
        dialog_text=(
            "瞧瞧这三层石砌梯田，都是咱镇子祖祖辈辈攒下的命根子。\n\n"
            "可最近山谷里的庄稼总被怪鸟和野兔糟蹋，磨坊那头又催着交新麦。"
            "年轻的勇士，方便帮老汉割一捆上好的小麦来吗？"
        ),
        quest_id=303,
        weapon_id="minecraft:iron_hoe",
    ),
    NpcSpec(
        npc_id="farmwife",
        name="玛莎婶",
        title="牧场与烘焙娘子",
        role_tag="农妇 / 畜牧与烹饪支线",
        x=-84, y=69, z=84, yaw=0.0,
        skin="customnpcs:textures/entity/humanfemale/stephanie.png",
        dialog_id=305,
        dialog_title="玛莎婶 · 暖胃补给",
        dialog_text=(
            "哎哟，小伙子/姑娘风尘仆仆的，快歇歇脚！\n\n"
            "羊圈和牛棚的干草昨晚刚补齐，等新磨的面粉送过来，"
            "我就给你烤热乎乎的蜂蜜麦包。要是看到乱跑的小鸡，帮我往圈里赶赶！"
        ),
    ),
    NpcSpec(
        npc_id="alchemist",
        name="塞勒涅",
        title="星辉大法师",
        role_tag="大法师 / 治愈水晶与洞穴侵蚀线",
        x=-28, y=75, z=-25, yaw=0.0,
        skin="customnpcs:textures/entity/humanfemale/magestephanie.png",
        dialog_id=306,
        dialog_title="星辉法师塔 · 治愈水晶",
        dialog_text=(
            "嘘……这锅星辉试剂正到凝晶的火候。\n\n"
            "你是为了那位重伤的龙娘而来吧？普通药草救不了她，\n"
            "若想炼制『治愈水晶』，请进入塔旁北坡的「侵蚀洞穴」（入口 -32, 75, -47）\n"
            "收集变异魔物的晶髓材料——顺便留意一下那些异常发光的晶石！"
        ),
        weapon_id="minecraft:glass_bottle",
        extra_options=(
            ("「【主线】请告诉我洞穴在哪（接取炼制委托）」", 4, "/trigger tt_interact set 7", 11141375),
            ("「【主线】我带回了洞穴里的异常晶石与晶髓！」", 4, "/trigger tt_interact set 9", 5636095),
        ),
    ),
    NpcSpec(
        npc_id="tavern_keeper",
        name="酒桶 · 汉克",
        title="「金杯龙翼」酒馆老板",
        role_tag="酒馆老板 / 委托与情报枢纽",
        x=58, y=75, z=19, yaw=180.0,
        skin="customnpcs:textures/entity/humanmale/chefsteve.png",
        dialog_id=307,
        dialog_title="金杯龙翼 · 酒馆看板",
        dialog_text=(
            "欢迎光临「金杯龙翼」酒馆！炉火正旺，麦酒刚启封！\n\n"
            "镇上大大小小的传闻、雇佣兵的悬赏、还有商队从北境带回来的秘闻，"
            "全都要先经过我这方橡木吧台。想知道下一个试炼在哪儿？"
            "常来找我喝酒准没错！"
        ),
    ),
    NpcSpec(
        npc_id="bard",
        name="菲奥娜",
        title="游吟诗人",
        role_tag="诗人 / 传说与隐藏线索线",
        x=53, y=75, z=14, yaw=-90.0,
        skin="customnpcs:textures/entity/humanfemale/raggedybardstephanie.png",
        dialog_id=308,
        dialog_title="游吟诗人 · 古老歌谣",
        dialog_text=(
            "♪ 绯金之翼掠过晨曦，十二盏灯塔等待归人……\n\n"
            "旅人，你可知道？每一尊被称作「试炼守卫」的古老巨兽，"
            "千年前都曾是试图拯救这座圣城的英雄。"
            "当你击败它们时，请慎重倾听内心真正的选择。"
        ),
    ),
    NpcSpec(
        npc_id="scholar",
        name="奥古斯都",
        title="大档案馆馆长",
        role_tag="学者 / 试炼典籍与科技研究线",
        x=64, y=75, z=-19, yaw=180.0,
        skin="customnpcs:textures/entity/humanmale/wizardsteve.png",
        dialog_id=309,
        dialog_title="大档案馆 · 典籍考证",
        dialog_text=(
            "请放轻脚步，这里的羊皮卷比整座城墙还要古老。\n\n"
            "西侧山巅的「十二试炼圣廊」共有十二座空白基座。"
            "每当你取回一件试炼信物，不妨带回来给我记录——"
            "我们终会拼出远古灾厄的完整真相！"
        ),
        weapon_id="minecraft:book",
    ),
    NpcSpec(
        npc_id="guard_captain",
        name="雷昂",
        title="圣卫军团长",
        role_tag="卫队长 / 战斗训练与讨伐任务线",
        x=68, y=85, z=-69, yaw=0.0,
        skin="customnpcs:textures/entity/humanmale/white_knight.png",
        dialog_id=310,
        dialog_title="圣卫军团长 · 演武场备战",
        dialog_text=(
            "站姿还算挺拔，但眼里的杀气还差得远！\n\n"
            "这座下沉式砂石演武场专供试炼候选者磨练身手。"
            "等你把武器在巴洛铁匠铺打好、备齐塞勒涅的药水，"
            "就来找我领讨伐令，证明你配得上圣城之名！"
        ),
        weapon_id="minecraft:iron_sword",
        offhand_id="minecraft:shield",
    ),
    NpcSpec(
        npc_id="gate_guard",
        name="加雷斯",
        title="南门守卫",
        role_tag="门卫 / 城外探索与巡逻任务",
        x=-4, y=65, z=120, yaw=0.0,
        skin="customnpcs:textures/entity/humanmale/guardsteve.png",
        dialog_id=311,
        dialog_title="南门守卫 · 入城须知",
        dialog_text=(
            "站住……哦，是龙姬大人邀请来的候选者！请进，请进！\n\n"
            "过前面那座石拱桥，沿着白石大道一路向北，就是集市广场和圣殿高台。"
            "最近夜里桥外林子总有不寻常的吼声，天黑前记得回城！"
        ),
        weapon_id="minecraft:iron_sword",
    ),
    NpcSpec(
        npc_id="miller",
        name="老磨坊主 · 科林",
        title="水车磨坊主",
        role_tag="磨坊主 / 水利与粮食运输支线",
        x=56, y=65, z=77, yaw=180.0,
        skin="customnpcs:textures/entity/humanmale/villageroldsteve.png",
        dialog_id=312,
        dialog_title="水车磨坊 · 星光溪水利",
        dialog_text=(
            "听听这水轮吱呀呀转动的声响，只要星光溪不断流，全镇就有新鲜面粉！\n\n"
            "不过上游的水闸偶尔会被漂来的枯木卡住，"
            "要是以后忙不过来，还得请勇士顺路帮我清理一下河道。"
        ),
    ),
    NpcSpec(
        npc_id="fisherman",
        name="独眼 · 哈维",
        title="溪畔渔夫",
        role_tag="渔夫 / 水域与深海试炼线索",
        x=82, y=65, z=90, yaw=0.0,
        skin="customnpcs:textures/entity/humanmale/tribehunter1.png",
        dialog_id=313,
        dialog_title="溪畔渔夫 · 雷鸣水域传说",
        dialog_text=(
            "嘘，别把鱼群吓跑了……\n\n"
            "你别看星光溪现在风平浪静，顺着水往东南入海口走，"
            "雷雨夜能看见海面闪着青白色的电光——老辈人都说，"
            "那是「雷鳞守卫者」在深海神庙里巡游呢！"
        ),
        weapon_id="minecraft:fishing_rod",
    ),
    NpcSpec(
        npc_id="merchant",
        name="薇薇安",
        title="晨曦商会会长",
        role_tag="商人 / 经济交易与远行商路",
        x=8, y=75, z=24, yaw=135.0,
        skin="customnpcs:textures/entity/humanfemale/traderstepahnie.png",
        dialog_id=314,
        dialog_title="晨曦商会 · 市集商路",
        dialog_text=(
            "哎呀，难得见到气度不凡的新面孔！\n\n"
            "中层广场的四座商摊全归晨曦商会统筹。无论你是想把冒险战利品变现，"
            "还是打听哪支商队在荒野失联了，都可以来找我——"
            "（后续可在 NPC 魔杖 Role 中直接设为 Trader 开启交易商店！）"
        ),
        walking_range=1,
    ),
    # ---- Main Story Act 1-4 Additional NPCs ----
    NpcSpec(
        npc_id="bs_customer",
        name="剑客 · 艾瑞克",
        title="铁匠铺客人",
        role_tag="主线第一幕 / 修剑教学交付",
        x=-56, y=75, z=22, yaw=90.0,
        skin="customnpcs:textures/entity/humanmale/mercenarysteve.png",
        dialog_id=401,
        dialog_title="剑客艾瑞克 · 修剑委托",
        dialog_text=(
            "啧，这把老伙计的刃口卷得不成样子了！\n\n"
            "巴洛说让你去旁边的铁匠补给箱 (-59, 75, 18) 拿上受损铁剑和铁锭，"
            "在铁砧上修好再交给我——手艺好的话，巴洛还会送你一把新剑！"
        ),
        weapon_id="minecraft:iron_sword",
        walking_range=1,
        extra_options=(
            ("「【主线】剑已经修好啦，请收下！」", 4, "/trigger tt_interact set 1", 5635925),
        ),
    ),
    NpcSpec(
        npc_id="father",
        name="父亲 · 亚瑟",
        title="主角的父亲",
        role_tag="主线第一/三幕 / 温暖家庭锚点",
        x=-30, y=75, z=20, yaw=90.0,
        skin="customnpcs:textures/entity/humanmale/townsmansteve.png",
        dialog_id=402,
        dialog_title="父亲 · 叮嘱",
        dialog_text=(
            "在铁匠铺干完活啦？你这孩子，总算像个大人模样了。\n\n"
            "听说南谷养猪的老周正急着找你帮忙呢。出门走远路记得带上你娘热好的干粮，"
            "天黑前一定记得回家吃饭！"
        ),
        walking_range=1,
        extra_options=(
            ("「【主线】爹，我这就出门帮忙去！」", 4, "/trigger tt_interact set 2", 16766720),
        ),
    ),
    NpcSpec(
        npc_id="mother",
        name="母亲 · 克拉拉",
        title="主角的母亲",
        role_tag="主线第一/三幕 / 温热干粮锚点",
        x=-32, y=75, z=22, yaw=90.0,
        skin="customnpcs:textures/entity/humanfemale/stephanie.png",
        dialog_id=403,
        dialog_title="母亲 · 温热的干粮",
        dialog_text=(
            "回来啦？来，把这两块刚烤热乎的干粮揣进兜里。\n\n"
            "不管外面风多大，家里永远有热饭等你……早点回来吃饭啊。"
        ),
        walking_range=1,
        extra_options=(
            ("「【主线】谢谢娘！（收下温热的干粮）」", 4, "/trigger tt_interact set 2", 16766720),
        ),
    ),
    NpcSpec(
        npc_id="pig_farmer",
        name="养猪的 · 老周",
        title="猪场主人",
        role_tag="主线第一幕 / 野外采药引导",
        x=-34, y=69, z=80, yaw=180.0,
        skin="customnpcs:textures/entity/humanmale/villagersteve2.png",
        dialog_id=404,
        dialog_title="老周 · 采药救猪",
        dialog_text=(
            "哎哟可算把你盼来了！快醒醒神！\n\n"
            "猪圈里几头猪病得水米不进，听说出南门往西的野湖边 (-46, 65, 146) 长着能治猪病的蓝色草药。"
            "那儿最近常有僵尸和小白出没，拿着熟猪肉防身，采完赶紧回来！"
        ),
        walking_range=2,
        extra_options=(
            ("「【主线】包在我身上！（接取采药委托）」", 4, "/trigger tt_interact set 3", 5636095),
        ),
    ),
    NpcSpec(
        npc_id="doctor",
        name="村医 · 梅琳达",
        title="曙光医馆医师",
        role_tag="主线第二幕 / 龙娘伤势诊断",
        x=31, y=75, z=20, yaw=-90.0,
        skin="customnpcs:textures/entity/humanfemale/doctorstephanie.png",
        dialog_id=405,
        dialog_title="村医梅琳达 · 诊断",
        dialog_text=(
            "你从林子里背回来的那位姑娘……伤势太古怪了！\n\n"
            "她的伤口里掺杂着某种从未见过的黑色侵蚀力量，我的普通草药根本无济于事。"
            "能解开这种咒术的，只有北侧「星辉法师塔」的大法师塞勒涅了，快去求她帮忙！"
        ),
        walking_range=1,
        extra_options=(
            ("「【主线】我这就去星辉法师塔求救！」", 4, "/trigger tt_interact set 6", 5636095),
        ),
    ),
]


def _uuid_ints(seed_str: str) -> list[int]:
    u = uuid.uuid5(uuid.NAMESPACE_DNS, f"helios.sanctuary.{seed_str}")
    raw = u.bytes
    import struct
    return list(struct.unpack(">4i", raw))


def build_npc_entity_tag(spec: NpcSpec) -> Tag:
    px, py, pz = spec.x + 0.5, float(spec.y), spec.z + 0.5
    if spec.is_dragon_girl:
        custom_name = json.dumps({"text": spec.name, "color": "gold", "bold": True}, ensure_ascii=False)
        return Compound({
            "id": String("twelvetrials:trial_sentinel"),
            "UUID": IntArray(_uuid_ints(spec.npc_id)),
            "Pos": List(TAG_DOUBLE, [Double(px), Double(py), Double(pz)]),
            "Motion": List(TAG_DOUBLE, [Double(0.0), Double(0.0), Double(0.0)]),
            "Rotation": List(TAG_FLOAT, [Float(spec.yaw), Float(0.0)]),
            "FallDistance": Float(0.0),
            "Fire": Byte(0),
            "Air": Int(300),
            "OnGround": Byte(1),
            "PersistenceRequired": Byte(1),
            "CustomName": String(custom_name),
            "CustomNameVisible": Byte(1),
            "Health": Float(120.0),
        })

    # CustomNPCs entity (verified exact NBT keys for CustomNPCs-1.20.1-GBPort-Unofficial)
    inv_items = []
    weapons = []
    if spec.weapon_id:
        weapons.append(Compound({"Slot": Byte(0), "id": String(spec.weapon_id), "Count": Byte(1)}))
    if spec.offhand_id:
        weapons.append(Compound({"Slot": Byte(1), "id": String(spec.offhand_id), "Count": Byte(1)}))

    dialog_opts = List(TAG_COMPOUND, [
        Compound({
            "DialogSlot": Int(0),
            "NPCDialog": Compound({
                "Title": String(spec.dialog_title),
                "Dialog": Int(spec.dialog_id),
                "DialogColor": Int(14737632),
                "OptionType": Int(1),
                "DialogCommand": String(""),
            }),
        })
    ])

    return Compound({
        "id": String("customnpcs:customnpc"),
        "UUID": IntArray(_uuid_ints(spec.npc_id)),
        "Pos": List(TAG_DOUBLE, [Double(px), Double(py), Double(pz)]),
        "Motion": List(TAG_DOUBLE, [Double(0.0), Double(0.0), Double(0.0)]),
        "Rotation": List(TAG_FLOAT, [Float(spec.yaw), Float(0.0)]),
        "FallDistance": Float(0.0),
        "OnGround": Byte(1),
        "PersistenceRequired": Byte(1),
        "Invulnerable": Byte(1),
        "Health": Float(200.0),
        # Display
        "Name": String(spec.name),
        "Title": String(spec.title),
        "Texture": String(spec.skin),
        "UsingSkinUrl": Byte(0),
        "ShowName": Int(0),
        "Size": Int(5),
        "SkinColor": Int(16777215),
        "NpcVisible": Int(0),
        "ShowLayers": Byte(1),
        "NoLivingAnimation": Byte(0),
        # AI
        "StandingState": Int(0),
        "MovingState": Int(0),
        "MoveState": Int(0),
        "Orientation": Int(int(spec.yaw)),
        "ReturnToStart": Byte(1),
        "StartPosNew": IntArray([spec.x, spec.y, spec.z]),
        "WalkingRange": Int(spec.walking_range),
        "stopAndInteract": Byte(1),
        "npcInteracting": Byte(1),
        "DoorInteract": Int(2),
        "OnAttack": Int(2),
        "CanSwim": Byte(1),
        "AvoidsWater": Byte(1),
        # Stats
        "MaxHealth": Int(200),
        "ImmuneToFire": Byte(1),
        "CanDrown": Byte(0),
        "NoFallDamage": Byte(1),
        "RespawnTime": Int(5),
        "SpawnCycle": Int(0),
        "HealthRegen": Int(5),
        # Inventory
        "Weapons": List(TAG_COMPOUND, weapons),
        "NpcInv": List(TAG_COMPOUND, inv_items),
        # Advanced
        "FactionID": Int(0),
        "Role": Int(0),
        "NpcJob": Int(0),
        "NPCDialogOptions": dialog_opts,
    })


def build_animal_tag(entity_id: str, x: float, y: float, z: float, yaw: float, seed_str: str) -> Tag:
    return Compound({
        "id": String(entity_id),
        "UUID": IntArray(_uuid_ints(seed_str)),
        "Pos": List(TAG_DOUBLE, [Double(x), Double(y), Double(z)]),
        "Motion": List(TAG_DOUBLE, [Double(0.0), Double(0.0), Double(0.0)]),
        "Rotation": List(TAG_FLOAT, [Float(yaw), Float(0.0)]),
        "OnGround": Byte(1),
        "PersistenceRequired": Byte(1),
        "Age": Int(0),
    })


_CJK_PUNCT = set("。！？；，、：）》」】")


def _char_visual_width(ch: str) -> float:
    return 1.0 if ord(ch) > 0x7F else 0.55


def _wrap_cjk_dialog(text: str, max_units: int = 24) -> str:
    """Wrap CJK dialog lines cleanly using raw LF newlines (CustomNPCs requirement)."""
    normalized = text.replace("\r\n", "\n").replace("\r", "\n")
    out_lines: list[str] = []
    for raw_line in normalized.split("\n"):
        if not raw_line:
            out_lines.append("")
            continue
        remaining = raw_line
        while remaining:
            width = 0.0
            fit_idx = len(remaining)
            last_punct = -1
            for i, ch in enumerate(remaining):
                w = _char_visual_width(ch)
                if width + w > max_units:
                    fit_idx = i
                    break
                width += w
                if ch in _CJK_PUNCT and width >= 9.0:
                    last_punct = i + 1
            if fit_idx >= len(remaining):
                out_lines.append(remaining)
                break
            cut = last_punct if last_punct > 0 else max(1, fit_idx)
            if last_punct <= 0 and cut < len(remaining) and remaining[cut] in _CJK_PUNCT and cut > 1:
                cut -= 1
            out_lines.append(remaining[:cut])
            remaining = remaining[cut:]
    return "\n".join(out_lines)


def _cnpc_quote(text: str) -> str:
    """Quote a string matching CustomNPCs NBTJsonUtil.quoteAndEscape (raw LF kept)."""
    escaped = text.replace("\r\n", "\n").replace("\r", "\n").replace("\\", "\\\\").replace('"', '\\"')
    return f'"{escaped}"'


def _format_dialog_snbt(spec: NpcSpec) -> str:
    options = []
    slot = 0
    for title, opt_type, cmd, color in spec.extra_options:
        options.append({
            "OptionSlot": slot,
            "Option": {
                "DialogCommand": cmd,
                "Dialog": -1,
                "Title": title,
                "DialogColor": color,
                "OptionType": opt_type,
            },
        })
        slot += 1
    options.append({
        "OptionSlot": slot,
        "Option": {
            "DialogCommand": "",
            "Dialog": -1,
            "Title": "「我明白了，谢谢！」",
            "DialogColor": 14737632,
            "OptionType": 0,
        },
    })

    text_esc = _cnpc_quote(_wrap_cjk_dialog(spec.dialog_text))
    title_esc = _cnpc_quote(spec.dialog_title)
    opts_lines = []
    for o in options:
        op = o["Option"]
        opts_lines.append(
            "        {\n"
            f'            "OptionSlot": {o["OptionSlot"]},\n'
            "            \"Option\": {\n"
            f'                "DialogCommand": {_cnpc_quote(op["DialogCommand"])},\n'
            f'                "Dialog": {op["Dialog"]},\n'
            f'                "Title": {_cnpc_quote(op["Title"])},\n'
            f'                "DialogColor": {op["DialogColor"]},\n'
            f'                "OptionType": {op["OptionType"]}\n'
            "            }\n"
            "        }"
        )
    opts_block = ",\n".join(opts_lines)
    return (
        "{\n"
        f'    "DialogId": {spec.dialog_id},\n'
        '    "DialogShowWheel": 0b,\n'
        '    "AvailabilityQuestId": -1,\n'
        '    "Options": [\n'
        f"{opts_block}\n"
        "    ],\n"
        '    "DialogHideNPC": 0b,\n'
        '    "AvailabilityFactionStance": 0,\n'
        '    "AvailabilityQuest": 0,\n'
        '    "AvailabilityDialog4": 0,\n'
        '    "AvailabilityDialog3": 0,\n'
        '    "AvailabilityQuest2": 0,\n'
        '    "AvailabilityQuest3": 0,\n'
        '    "AvailabilityQuest4": 0,\n'
        '    "ModRev": 18,\n'
        '    "DecreaseFaction1Points": 0b,\n'
        f'    "DialogQuest": {spec.quest_id},\n'
        '    "AvailabilityDialog2": 0,\n'
        '    "OptionFactions1": -1,\n'
        '    "AvailabilityDayTime": 0,\n'
        '    "OptionFactions2": -1,\n'
        '    "AvailabilityFaction2Id": -1,\n'
        '    "OptionFaction1Points": 100,\n'
        '    "DialogDisableEsc": 0b,\n'
        '    "AvailabilityFaction": 0,\n'
        f'    "DialogTitle": {title_esc},\n'
        '    "AvailabilityDialog": 0,\n'
        '    "AvailabilityFaction2": 0,\n'
        '    "AvailabilityFactionId": -1,\n'
        '    "AvailabilityFaction2Stance": 0,\n'
        '    "DialogCommand": "",\n'
        '    "AvailabilityDialogId": -1,\n'
        '    "OptionFaction2Points": 100,\n'
        f'    "DialogText": {text_esc},\n'
        '    "AvailabilityQuest4Id": -1,\n'
        '    "AvailabilityQuest3Id": -1,\n'
        '    "AvailabilityQuest2Id": -1,\n'
        '    "AvailabilityDialog2Id": -1,\n'
        '    "AvailabilityDialog3Id": -1,\n'
        '    "AvailabilityDialog4Id": -1,\n'
        '    "AvailabilityMinPlayerLevel": 0,\n'
        '    "DecreaseFaction2Points": 0b,\n'
        '    "DialogMail": {\n'
        '        "Sender": "",\n'
        '        "BeenRead": 0b,\n'
        '        "Message": {},\n'
        '        "MailItems": [],\n'
        '        "MailQuest": -1,\n'
        '        "TimePast": 0L,\n'
        '        "Time": 0L,\n'
        '        "Subject": ""\n'
        '    }\n'
        "}\n"
    )


def _format_quest_snbt(qid: int, completer: str, title: str, text: str, complete_text: str, items: list[tuple[str, int]], xp: int, reward_items: list[tuple[str, int]]) -> str:
    req_lines = []
    for slot, (item_id, cnt) in enumerate(items):
        req_lines.append(
            f'            {{"Slot": {slot}b, "id": "{item_id}", "Count": {cnt}b}}'
        )
    rew_lines = []
    for slot, (item_id, cnt) in enumerate(reward_items):
        rew_lines.append(
            f'            {{"Slot": {slot}b, "id": "{item_id}", "Count": {cnt}b}}'
        )
    req_block = ",\n".join(req_lines)
    rew_block = ",\n".join(rew_lines)
    return (
        "{\n"
        f'    "Id": {qid},\n'
        f'    "CompleterNpc": {json.dumps(completer, ensure_ascii=False)},\n'
        '    "NextQuestId": -1,\n'
        '    "RandomReward": 0b,\n'
        '    "QuestRepeat": 0,\n'
        '    "QuestCompletion": 0,\n'
        '    "IgnoreNBT": 0b,\n'
        f'    "Title": {_cnpc_quote(title)},\n'
        f'    "Text": {_cnpc_quote(_wrap_cjk_dialog(text))},\n'
        '    "QuestFactionPoints": {\n'
        '        "DecreaseFaction1Points": 0b,\n'
        '        "DecreaseFaction2Points": 0b,\n'
        '        "OptionFaction1Points": 100,\n'
        '        "OptionFactions1": -1,\n'
        '        "OptionFactions2": -1,\n'
        '        "OptionFaction2Points": 100\n'
        '    },\n'
        f'    "RewardExp": {xp},\n'
        '    "QuestCommand": "",\n'
        '    "ModRev": 18,\n'
        '    "Type": 0,\n'
        '    "QuestMail": {\n'
        '        "Sender": "",\n'
        '        "BeenRead": 0b,\n'
        '        "Message": {},\n'
        '        "MailItems": [],\n'
        '        "MailQuest": -1,\n'
        '        "TimePast": 0L,\n'
        '        "Time": 0L,\n'
        '        "Subject": ""\n'
        '    },\n'
        '    "Rewards": {\n'
        '        "NpcMiscInv": [\n'
        f"{rew_block}\n"
        '        ]\n'
        '    },\n'
        '    "Items": {\n'
        '        "NpcMiscInv": [\n'
        f"{req_block}\n"
        '        ]\n'
        '    },\n'
        '    "LeaveItems": 0b,\n'
        f'    "CompleteText": {_cnpc_quote(_wrap_cjk_dialog(complete_text))},\n'
        '    "NextQuestTitle": "",\n'
        '    "IgnoreDamage": 0b\n'
        "}\n"
    )


def write_customnpcs_data(save_dir: str, existing_pack_dir: str = r"a:\MC\twelvetrials\distribution\modpack\customnpcs") -> None:
    dlg_dir = os.path.join(save_dir, "customnpcs", "dialogs", "StartVillage")
    qst_dir = os.path.join(save_dir, "customnpcs", "quests", "StartVillage")
    os.makedirs(dlg_dir, exist_ok=True)
    os.makedirs(qst_dir, exist_ok=True)

    for spec in TOWN_NPCS:
        if spec.is_dragon_girl:
            continue
        path = os.path.join(dlg_dir, f"{spec.dialog_id}.json")
        with open(path, "w", encoding="utf-8", newline="\n") as f:
            f.write(_format_dialog_snbt(spec))

    # 3 Starter Quest Templates for Blacksmith, Carpenter, Elder Farmer
    starter_quests = [
        (
            301,
            "铁锤 · 巴洛",
            "铁匠委托 · 收集熔炉原料",
            "首席锻造师巴洛的高炉需要补充燃料与铁矿，帮他收集 4 块生铁和 8 块煤炭吧。",
            "干得漂亮！拿着这把铁剑和绿宝石，下次带稀有素材回来，我给你锻造神兵！",
            [("minecraft:raw_iron", 4), ("minecraft:coal", 8)],
            120,
            [("minecraft:iron_sword", 1), ("minecraft:emerald", 3)],
        ),
        (
            302,
            "老林 · 托姆",
            "木匠委托 · 修缮圣城木材",
            "大匠木工师托姆正在修缮风车与圣廊，请带给他 16 根橡木原木。",
            "上好的橡木！收下这些木盾和食物，随时欢迎回来接新的建设计划。",
            [("minecraft:oak_log", 16)],
            100,
            [("minecraft:shield", 1), ("minecraft:cooked_beef", 6)],
        ),
        (
            303,
            "老麦穗 · 格雷",
            "农夫委托 · 新麦收割",
            "梯田老农格雷需要 12 捆小麦送到磨坊，帮他收割并交付吧。",
            "真是金灿灿的好收成！这篮面包和绿宝石是全村的一点心意。",
            [("minecraft:wheat", 12)],
            90,
            [("minecraft:bread", 12), ("minecraft:emerald", 2)],
        ),
    ]
    for q in starter_quests:
        with open(os.path.join(qst_dir, f"{q[0]}.json"), "w", encoding="utf-8", newline="\n") as f:
            f.write(_format_quest_snbt(*q))

    # Copy existing TwelveTrials dialogs/quests so both packs coexist cleanly
    if os.path.isdir(existing_pack_dir):
        for sub in ("dialogs", "quests"):
            src = os.path.join(existing_pack_dir, sub, "TwelveTrials")
            dst = os.path.join(save_dir, "customnpcs", sub, "TwelveTrials")
            if os.path.isdir(src):
                if os.path.isdir(dst):
                    shutil.rmtree(dst)
                shutil.copytree(src, dst)
