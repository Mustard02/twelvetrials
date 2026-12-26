scoreboard players set #stage tt_stage 7
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
twelvetrials set_main_stage 7
playsound minecraft:entity.villager.no master @a ~ ~ ~ 0.9 1.0

tellraw @a [{"text": "[村医 · 梅琳达] ", "color": "green", "bold": true}, {"text": "「不行……这伤势掺杂着从未见过的侵蚀力量，普通草药毫无用处！快去北边的星辉法师塔（-28, 75, -25）找大法师塞勒涅对话！」", "color": "white"}]
