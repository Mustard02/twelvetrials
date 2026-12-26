scoreboard players set #stage tt_stage 1
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
execute as @a[level=..4] run xp set @s 5 levels
setblock -58 78 19 minecraft:lantern[hanging=true]
setblock -62 78 22 minecraft:lantern[hanging=true]
twelvetrials set_main_stage 1

playsound minecraft:block.anvil.use master @a ~ ~ ~ 0.8 1.0
title @a times 10 50 15
title @a title {"text":"第一幕：平静日常","color":"gold","bold":true}
title @a subtitle {"text":"铁匠铺打工与修剑教学","color":"yellow"}
tellraw @a [{"text": "[铁匠 · 巴洛] ", "color": "gold", "bold": true}, {"text": "「小子，客人艾瑞克嫌剑钝了！我先给了你 5 级锻造经验。从旁边的 ", "color": "white"}, {"text": "铁匠补给箱 (-59, 75, 18)", "color": "aqua"}, {"text": " 拿上受损铁剑、铁锭和干粮，在铁砧修好后交给旁边的艾瑞克！」 ", "color": "white"}, {"text": "[跳过操作直接交付]", "color": "green", "bold": true, "underlined": true, "clickEvent": {"action": "run_command", "value": "/trigger tt_interact set 1"}, "hoverEvent": {"action": "show_text", "contents": "完成铁匠铺教学"}}]
