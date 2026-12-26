scoreboard players set #stage tt_stage 6
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
twelvetrials set_main_stage 6
bossbar set tt_story:quest name {"text": "【第二幕 1/4】龙娘已安置家中，前往曙光医馆 (31, 75, 20) 请教医生", "color": "aqua", "bold": true}
bossbar set tt_story:quest color aqua
bossbar set tt_story:quest max 14
bossbar set tt_story:quest value 6
bossbar set tt_story:quest visible true
bossbar set tt_story:quest visible false
title @a times 10 50 15
title @a title {"text":"第二幕：求医与谜团","color":"aqua","bold":true}
title @a subtitle {"text":"拜访村医梅琳达，寻找治疗之法","color":"white"}
tellraw @a [{"text": "[提示] ", "color": "aqua", "bold": true}, {"text": "龙娘昏迷不醒，体表泛着诡异的黑灰。快去广场东侧的 ", "color": "white"}, {"text": "曙光医馆 (31, 75, 20)", "color": "green"}, {"text": " 请医生梅琳达过来看看！ ", "color": "white"}, {"text": "[请医生诊断]", "color": "aqua", "bold": true, "underlined": true, "clickEvent": {"action": "run_command", "value": "/trigger tt_interact set 6"}, "hoverEvent": {"action": "show_text", "contents": "点击执行"}}]
