scoreboard players set #stage tt_stage 3
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
twelvetrials set_main_stage 3
give @a minecraft:bread{display:{Name:'{"text":"温热的干粮","color":"gold","italic":false}',Lore:['{"text":"母亲塞进你行囊里的面包，还带着麦香。","color":"gray","italic":false}']}} 2
playsound minecraft:entity.villager.yes master @a ~ ~ ~ 0.9 1.0
bossbar set tt_story:quest name {"text": "【第一幕 3/5】前往南谷「老周养猪场」(-34, 69, 80) 接取委托", "color": "yellow", "bold": true}
bossbar set tt_story:quest color yellow
bossbar set tt_story:quest max 14
bossbar set tt_story:quest value 3
bossbar set tt_story:quest visible true
bossbar set tt_story:quest visible false
tellraw @a [{"text": "[母亲 · 克拉拉] ", "color": "light_purple", "bold": true}, {"text": "「趁热揣着这两块干粮……出门当心点，早点回来吃饭啊。」", "color": "white"}]
tellraw @a [{"text": "[系统提示] ", "color": "gray"}, {"text": "养猪的老周 (-34, 69, 80) 似乎正在找你。 ", "color": "yellow"}, {"text": "[前往接取委托]", "color": "aqua", "bold": true, "underlined": true, "clickEvent": {"action": "run_command", "value": "/trigger tt_interact set 3"}, "hoverEvent": {"action": "show_text", "contents": "点击执行"}}]
