scoreboard players set #stage tt_stage 14
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
twelvetrials set_main_stage 14
twelvetrials scene restore_villagers_dawn
advancement grant @a only tt_story:act3_tragedy
weather clear
time set 23500
playsound minecraft:ui.toast.challenge_complete master @a ~ ~ ~ 1.0 1.0

title @a times 10 60 20
title @a title {"text":"第四幕：踏上旅途","color":"gold","bold":true}
title @a subtitle {"text":"复仇与真相的起点","color":"yellow"}
tellraw @a [{"text": "[圣裔守望者] ", "color": "gold", "bold": true}, {"text": "「……你刚才问我他为何突然如此强大？我也一无所知。」", "color": "white"}]
tellraw @a [{"text": "[发现共鸣] ", "color": "dark_purple", "bold": true}, {"text": "右键南凯旋门旁的守望者，与他核对异常侵蚀晶石碎片。", "color": "yellow"}]
