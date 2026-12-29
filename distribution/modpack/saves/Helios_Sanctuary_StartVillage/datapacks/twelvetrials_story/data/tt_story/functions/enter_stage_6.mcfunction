scoreboard players set #stage tt_stage 6
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
twelvetrials set_main_stage 6

title @a times 10 50 15
title @a title {"text":"第二幕：求医与谜团","color":"aqua","bold":true}
title @a subtitle {"text":"拜访村医梅琳达，寻找治疗之法","color":"white"}
tellraw @a [{"text": "[提示] ", "color": "aqua", "bold": true}, {"text": "守望者昏迷不醒，体表泛着诡异的黑灰。快去广场东侧的 ", "color": "white"}, {"text": "曙光医馆 (31, 75, 20)", "color": "green"}, {"text": " 右键医生梅琳达对话求救！", "color": "white"}]
