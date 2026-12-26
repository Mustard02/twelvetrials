"""Vanilla Java 1.21.1 notice for Zaojing releases. No network or block edits."""
import json

PACK = "datapacks/zaojing_notice/"
CLOCK = "zj_read_v1"
LIMIT = 72_000
AUTHOR = "渣屁屁"
GROUP = "759289447"


def encode(data):
    return (json.dumps(data, ensure_ascii=False, separators=(",", ":")) + "\n").encode()


def notice(release):
    rid = release["id"]
    community = release["use"] == "community"
    short = rid.split("-")[1][:10]
    color = "gold" if community else "aqua"
    headline = "本地图免费分享 · 仅限非商用" if community else "作品说明"
    lines = [
        {"text": "【造境工坊】" + headline + "  #" + short, "color": color, "bold": True},
        {"text": f"此 Skill 作者：{AUTHOR}（B站、抖音同名）", "color": "white"},
        {"text": f"交流群：{GROUP}", "color": "aqua"},
    ]
    if community:
        lines.append({"text":"本版禁止用于网易《我的世界》中国版，含免费用途。","color":"yellow"})
        lines += [
            {"text": "如果您通过购买或者任何付费方式获取这张地图，那么你就被骗了！", "color": "yellow"},
            {"text": "请申请退款并且保留证据，联系作者！", "color": "gold"},
        ]
    else:
        lines.append({"text": "使用范围请以本作品随附的授权说明为准。", "color": "gray"})

    def msg(cmd, obj):
        return cmd + " " + encode(obj).decode().rstrip()

    def commands(*items):
        return ("\n".join(items) + "\n").encode()

    # Count only online ticks. No scoreboard display slot, rule changes or scheduled world timer.
    receipt = {k: release[k] for k in ("id", "author", "use", "content_sha256")}
    load = commands(
        f"scoreboard objectives add {CLOCK} dummy",
        msg("data modify storage zaojing:origin release set value", receipt),
    )
    tick = commands(
        f"scoreboard players add @a[tag=!zaojing.read_v1] {CLOCK} 1",
        f"execute as @a[tag=!zaojing.read_v1,scores={{{CLOCK}={LIMIT}..}}] run function zaojing:read",
    )
    # A single chat component. An explicit function call must obey the same gate as tick.
    for line in lines[1:]:
        line["text"] = "\n" + line["text"]
    eligible = f"@s[type=minecraft:player,tag=!zaojing.read_v1,scores={{{CLOCK}={LIMIT}..}}]"
    read = commands(
        f"execute unless entity {eligible} run return 0",
        "tag @s add zaojing.read_v1",
        f"scoreboard players reset @s {CLOCK}",
        msg("tellraw @s", {"text": "", "extra": lines}),
    )
    files = {"pack.mcmeta": encode({"pack": {"pack_format": 48,
             "description": f"造境工坊 · {AUTHOR} · 作品说明 #{short}"}})}
    for name, body in (("load", load), ("tick", tick), ("read", read)):
        files[f"data/zaojing/function/{name}.mcfunction"] = body
        if name != "read":
            files[f"data/minecraft/tags/function/{name}.json"] = encode({"values": ["zaojing:" + name]})
    return {PACK + path: data for path, data in files.items()}
