scoreboard players set #stage tt_stage 11
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
twelvetrials set_main_stage 11
bossbar set tt_story:quest name {"text": "【第三幕 2/4】绕开广场！贴西巷 (X=-45) 潜行至主角之家西后门 (-38, 75, 20)", "color": "aqua", "bold": true}
bossbar set tt_story:quest color aqua
bossbar set tt_story:quest max 14
bossbar set tt_story:quest value 11
bossbar set tt_story:quest visible true
bossbar set tt_story:quest visible false
tellraw @a [{"text": "[潜行警示] ", "color": "red", "bold": true}, {"text": "广场中央正被灾厄之王和卫兵严密搜查！请沿着 ", "color": "white"}, {"text": "青色光粒路线（西侧小巷 X=-45）", "color": "aqua"}, {"text": " 贴墙根摸回 ", "color": "white"}, {"text": "主角之家西侧后门 (-38, 75, 20)", "color": "green"}, {"text": "！", "color": "white"}]
