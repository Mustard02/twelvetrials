scoreboard players set #stage tt_stage 7
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
twelvetrials set_main_stage 7
playsound minecraft:entity.villager.no master @a ~ ~ ~ 0.9 1.0
bossbar set tt_story:quest name {"text": "【第二幕 2/4】前往星辉法师塔 (-28, 75, -25) 求助大法师塞勒涅", "color": "aqua", "bold": true}
bossbar set tt_story:quest color aqua
bossbar set tt_story:quest max 14
bossbar set tt_story:quest value 7
bossbar set tt_story:quest visible true
bossbar set tt_story:quest visible false
tellraw @a [{"text": "[村医 · 梅琳达] ", "color": "green", "bold": true}, {"text": "「不行……这伤势掺杂着从未见过的侵蚀力量，普通草药毫无用处！快去北边的星辉法师塔找大法师塞勒涅！」 ", "color": "white"}, {"text": "[前往法师塔]", "color": "aqua", "bold": true, "underlined": true, "clickEvent": {"action": "run_command", "value": "/trigger tt_interact set 7"}, "hoverEvent": {"action": "show_text", "contents": "点击执行"}}]
