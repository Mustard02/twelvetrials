scoreboard players set #stage tt_stage 14
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
twelvetrials set_main_stage 14
advancement grant @a only tt_story:act3_tragedy
weather clear
time set 23500
playsound minecraft:ui.toast.challenge_complete master @a ~ ~ ~ 1.0 1.0
bossbar set tt_story:quest name {"text": "【第四幕 · 尾声】黎明余波：与龙娘核对异常侵蚀晶石碎片", "color": "gold", "bold": true}
bossbar set tt_story:quest color gold
bossbar set tt_story:quest max 14
bossbar set tt_story:quest value 14
bossbar set tt_story:quest visible true
bossbar set tt_story:quest visible false
title @a times 10 60 20
title @a title {"text":"第四幕：踏上旅途","color":"gold","bold":true}
title @a subtitle {"text":"复仇与真相的起点","color":"yellow"}
tellraw @a [{"text": "[绯金战神龙姬] ", "color": "gold", "bold": true}, {"text": "「……你刚才问我他为何突然如此强大？我也一无所知。」", "color": "white"}]
tellraw @a [{"text": "[发现共鸣] ", "color": "dark_purple", "bold": true}, {"text": "你掏出洞穴里捡到的 ", "color": "white"}, {"text": "『异常侵蚀晶石碎片』", "color": "light_purple"}, {"text": "——它竟与村口残留的黑暗气息隐隐共鸣！这背后另有推手。 ", "color": "yellow"}, {"text": "[立下誓言，踏上旅途！]", "color": "gold", "bold": true, "underlined": true, "clickEvent": {"action": "run_command", "value": "/trigger tt_interact set 14"}, "hoverEvent": {"action": "show_text", "contents": "点击执行"}}]
