scoreboard players set #stage tt_stage 5
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
twelvetrials set_main_stage 5
give @a minecraft:blue_orchid{display:{Name:'{"text":"疗猪草药","color":"aqua","italic":false}',Lore:['{"text":"生长在野湖边，散发清凉的药香。","color":"gray","italic":false}']}} 1
playsound minecraft:entity.generic.explode master @a ~ ~ ~ 1.0 0.65
kill @e[tag=tt_wounded_dragon]
summon twelvetrials:trial_sentinel -82 64 143 {CustomName:'{"text":"重伤的龙娘","color":"red","italic":true}',Tags:["tt_wounded_dragon","tt_story_dragon"],StoryNpc:1b,StoryDowned:1b,PersistenceRequired:1b,Invulnerable:1b,NoAI:1b,Rotation:[0.0f,0.0f]}
title @a times 5 40 15
title @a actionbar {"text":"西侧森林深处传来一声巨响！","color":"red","bold":true}

tellraw @a [{"text": "[异变] ", "color": "red", "bold": true}, {"text": "——轰！！森林深处突然传来震耳欲聋的巨响，烟尘直冲树冠！循着西侧光柱过去看看！ ", "color": "yellow"}, {"text": "[靠近并带回龙娘]", "color": "red", "bold": true, "underlined": true, "clickEvent": {"action": "run_command", "value": "/trigger tt_interact set 5"}, "hoverEvent": {"action": "show_text", "contents": "点击执行"}}]
