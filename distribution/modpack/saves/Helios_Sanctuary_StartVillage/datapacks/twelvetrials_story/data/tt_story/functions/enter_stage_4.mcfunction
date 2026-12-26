scoreboard players set #stage tt_stage 4
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
twelvetrials set_main_stage 4
give @a minecraft:cooked_porkchop 4
function tt_story:spawn_lake_encounter
playsound minecraft:entity.pig.ambient master @a ~ ~ ~ 0.9 1.0
bossbar set tt_story:quest name {"text": "【第一幕 4/5】出南门前往野湖 (-46, 65, 146) 击败守怪并采摘疗猪草药", "color": "yellow", "bold": true}
bossbar set tt_story:quest color yellow
bossbar set tt_story:quest max 14
bossbar set tt_story:quest value 4
bossbar set tt_story:quest visible true
bossbar set tt_story:quest visible false
tellraw @a [{"text": "[养猪的 · 老周] ", "color": "gold", "bold": true}, {"text": "「猪圈里那几头宝贝病得不轻！快带上熟肉，出南门往西去野湖边采一株蓝色的疗猪草药，路上留神僵尸和小白！」 ", "color": "white"}, {"text": "[采摘疗猪草药]", "color": "aqua", "bold": true, "underlined": true, "clickEvent": {"action": "run_command", "value": "/trigger tt_interact set 4"}, "hoverEvent": {"action": "show_text", "contents": "点击执行"}}]
