scoreboard players set #stage tt_stage 11
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
twelvetrials set_main_stage 11

tellraw @a [{"text": "[潜行警示] ", "color": "red", "bold": true}, {"text": "广场中央正被灾厄之王和卫兵严密搜查！请沿着 ", "color": "white"}, {"text": "青色光粒路线（西侧小巷 X=-45）", "color": "aqua"}, {"text": " 贴墙根摸回 ", "color": "white"}, {"text": "主角之家西侧后门 (-38, 75, 20)", "color": "green"}, {"text": "！", "color": "white"}]
