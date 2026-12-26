scoreboard players set #stage tt_stage 12
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
twelvetrials set_main_stage 12
playsound minecraft:block.wooden_door.close master @a ~ ~ ~ 0.8 0.9
bossbar set tt_story:quest name {"text": "【第三幕 3/4】靠近病床 (-35, 75, 17)，用治愈水晶唤醒龙娘！", "color": "gold", "bold": true}
bossbar set tt_story:quest color gold
bossbar set tt_story:quest max 14
bossbar set tt_story:quest value 12
bossbar set tt_story:quest visible true
bossbar set tt_story:quest visible false
tellraw @a [{"text": "[主角之家] ", "color": "gold", "bold": true}, {"text": "你压低呼吸潜回了家里。赶快用「治愈水晶」唤醒床上的龙娘！ ", "color": "white"}, {"text": "[使用治愈水晶唤醒龙娘]", "color": "gold", "bold": true, "underlined": true, "clickEvent": {"action": "run_command", "value": "/trigger tt_interact set 12"}, "hoverEvent": {"action": "show_text", "contents": "点击执行"}}]
