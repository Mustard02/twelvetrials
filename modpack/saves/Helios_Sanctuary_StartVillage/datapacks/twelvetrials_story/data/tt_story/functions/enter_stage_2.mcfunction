scoreboard players set #stage tt_stage 2
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
twelvetrials set_main_stage 2
give @a minecraft:iron_sword{display:{Name:'{"text":"铁匠赠予的铁剑","color":"white","italic":false}',Lore:['{"text":"看着你长大的铁匠巴洛赠予的初始武器。","color":"gray","italic":false}']}} 1
playsound minecraft:entity.player.levelup master @a ~ ~ ~ 0.7 1.2
bossbar set tt_story:quest name {"text": "【第一幕 2/5】回主角之家 (-31, 75, 21) 向父母道别", "color": "yellow", "bold": true}
bossbar set tt_story:quest color yellow
bossbar set tt_story:quest max 14
bossbar set tt_story:quest value 2
bossbar set tt_story:quest visible true
bossbar set tt_story:quest visible false
tellraw @a [{"text": "[剑客 · 艾瑞克] ", "color": "green", "bold": true}, {"text": "「手艺越来越稳了！多谢你，小家伙。」", "color": "white"}]
tellraw @a [{"text": "[铁匠 · 巴洛] ", "color": "gold", "bold": true}, {"text": "「这把新铁剑归你了！顺便回家跟你爹娘打声招呼，早点回来吃饭。」 ", "color": "white"}, {"text": "[回家道别]", "color": "aqua", "bold": true, "underlined": true, "clickEvent": {"action": "run_command", "value": "/trigger tt_interact set 2"}, "hoverEvent": {"action": "show_text", "contents": "点击执行"}}]
