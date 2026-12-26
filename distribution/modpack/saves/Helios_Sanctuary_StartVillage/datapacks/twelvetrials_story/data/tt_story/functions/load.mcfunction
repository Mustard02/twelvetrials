scoreboard objectives add tt_stage dummy "主线阶段"
scoreboard objectives add tt_timer dummy "剧情计时"
scoreboard objectives add tt_busy dummy "过场锁"
scoreboard objectives add tt_interact trigger "剧情交互"
scoreboard objectives add tt_stealth dummy "潜行警戒"
scoreboard objectives add tt_lake_kills minecraft.killed:minecraft.zombie
scoreboard objectives add tt_cave_done dummy "洞穴线索"
fill -28 75 -22 -28 76 -22 minecraft:air
fill -28 75 -20 -28 76 -20 minecraft:air
setblock -28 78 -25 minecraft:lantern[hanging=true]
bossbar add tt_story:quest {"text":"赫拉圣城 · 主线剧情","color":"gold","bold":true}
bossbar set tt_story:quest players @a
bossbar set tt_story:quest visible false
scoreboard players enable @a tt_interact
execute unless score #stage tt_stage matches 1..14 run scoreboard players set #stage tt_stage 0
execute unless score #busy tt_busy matches 0..1 run scoreboard players set #busy tt_busy 0
tellraw @a [{"text": "[十二试炼 · 主线] ", "color": "gold", "bold": true}, {"text": "「赫拉圣城」四幕主线任务引导已加载！ ", "color": "yellow"}, {"text": "[点击开始主线序章]", "color": "green", "bold": true, "underlined": true, "clickEvent": {"action": "run_command", "value": "/function tt_story:start"}, "hoverEvent": {"action": "show_text", "contents": "传送到铁匠铺并开启第一幕"}}, {"text": "  ", "color": "white"}, {"text": "[查看当前指引]", "color": "aqua", "bold": true, "underlined": true, "clickEvent": {"action": "run_command", "value": "/function tt_story:guide"}, "hoverEvent": {"action": "show_text", "contents": "显示当前任务目标与坐标"}}]
