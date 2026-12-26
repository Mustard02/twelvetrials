scoreboard players set #stage tt_stage 13
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
twelvetrials set_main_stage 13
clear @a minecraft:nether_star 1
playsound minecraft:block.beacon.activate master @a ~ ~ ~ 1.0 1.2
particle minecraft:totem_of_undying -35 76 17 0.6 0.8 0.6 0.15 45
effect give @a minecraft:regeneration 8 1 true
effect give @a minecraft:strength 120 0 true
tellraw @a [{"text": "[绯金战神龙姬] ", "color": "gold", "bold": true}, {"text": "「……是你救了我。毁灭宫殿的灾厄之王不知从何获得了暴涨的力量。现在，让我与你并肩迎敌！」", "color": "yellow"}]
function tt_story:spawn_enforcer_battle
tp @a 0 65 125 180 0
bossbar set tt_story:quest name {"text": "【第三幕 4/4】与龙娘击退南门的灾厄代行者！", "color": "red", "bold": true}
bossbar set tt_story:quest color red
bossbar set tt_story:quest max 14
bossbar set tt_story:quest value 13
bossbar set tt_story:quest visible true
bossbar set tt_story:quest visible false
tellraw @a [{"text": "[灾厄之王] ", "color": "dark_red", "bold": true}, {"text": "「哼，暂且留着这小破镇子。代行者，拖住他们——我还有要事！」（灾厄之王化作黑雾退去）", "color": "red"}]
