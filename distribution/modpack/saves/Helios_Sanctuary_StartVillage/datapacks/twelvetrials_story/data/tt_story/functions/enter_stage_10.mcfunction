scoreboard players set #stage tt_stage 10
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
twelvetrials set_main_stage 10
give @a minecraft:nether_star{display:{Name:'{"text":"治愈水晶","color":"aqua","italic":false}',Lore:['{"text":"星辉大法师炼制，可驱散龙娘体内的侵蚀。","color":"gray","italic":false}']}} 1
weather thunder
time set 14000
playsound minecraft:entity.lightning_bolt.thunder master @a ~ ~ ~ 1.0 0.8
bossbar set tt_story:quest name {"text": "【第三幕 1/4】天空骤变！火速赶回曙光广场外缘 (0, 75, 46)", "color": "red", "bold": true}
bossbar set tt_story:quest color red
bossbar set tt_story:quest max 14
bossbar set tt_story:quest value 10
bossbar set tt_story:quest visible true
bossbar set tt_story:quest visible false
title @a times 10 50 15
title @a title {"text":"第三幕：暗夜袭村","color":"dark_red","bold":true}
title @a subtitle {"text":"快拿着治愈水晶赶回村庄！","color":"red"}
tellraw @a [{"text": "[星辉大法师 · 塞勒涅] ", "color": "light_purple", "bold": true}, {"text": "「治愈水晶好了！等等……听见南边的号角了吗？快回去！」", "color": "white"}]
