scoreboard players set #stage tt_stage 8
scoreboard players set #cave_done tt_cave_done 0
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
twelvetrials set_main_stage 8
function tt_story:spawn_cave_encounter
playsound minecraft:block.amethyst_block.chime master @a ~ ~ ~ 1.0 0.8
bossbar set tt_story:quest name {"text": "【第二幕 3/4】探索北坡侵蚀洞穴 (-32, 73, -60)，清理变异怪并调查晶石", "color": "light_purple", "bold": true}
bossbar set tt_story:quest color light_purple
bossbar set tt_story:quest max 14
bossbar set tt_story:quest value 8
bossbar set tt_story:quest visible true
bossbar set tt_story:quest visible false
tellraw @a [{"text": "[星辉大法师 · 塞勒涅] ", "color": "light_purple", "bold": true}, {"text": "「若想炼制『治愈水晶』，必须去塔旁北坡的 ", "color": "white"}, {"text": "侵蚀洞穴 (入口 -32, 75, -47)", "color": "dark_purple"}, {"text": " 收集晶髓材料……奇怪，那里的魔物最近像是发了疯一样。」 ", "color": "white"}, {"text": "[调查洞穴异常晶石]", "color": "light_purple", "bold": true, "underlined": true, "clickEvent": {"action": "run_command", "value": "/trigger tt_interact set 8"}, "hoverEvent": {"action": "show_text", "contents": "点击执行"}}]
