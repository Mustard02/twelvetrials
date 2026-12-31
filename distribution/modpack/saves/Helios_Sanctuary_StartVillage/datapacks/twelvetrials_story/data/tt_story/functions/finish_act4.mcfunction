advancement grant @a only tt_story:act4_journey
scoreboard players set #stage tt_stage 15
twelvetrials set_main_stage 15
bossbar set tt_story:quest visible false
playsound minecraft:ui.toast.challenge_complete master @a ~ ~ ~ 1.2 1.1
tellraw @a [{"text": "══════ 序章 · 四幕主线完成 ══════\n", "color": "gold", "bold": true}, {"text": "为了替父母报仇、查明侵蚀晶石背后的黑手，你决定与守望者离开赫拉圣城，踏上十二试炼的征程！\n", "color": "yellow"}, {"text": "4 秒后自动启程进入第二大幕《焦土与金鬃》……也可立即点击 ", "color": "gray"}, {"text": "[立即开启第二大幕]", "color": "gold", "bold": true, "underlined": true, "clickEvent": {"action": "run_command", "value": "/function tt_story:goto_act2_1"}, "hoverEvent": {"action": "show_text", "contents": "前往灰烬驿道开启第二大幕"}}, {"text": "  ", "color": "white"}, {"text": "[重玩序章]", "color": "green", "bold": true, "underlined": true, "clickEvent": {"action": "run_command", "value": "/function tt_story:start"}, "hoverEvent": {"action": "show_text", "contents": "点击执行"}}]
schedule function tt_story:enter_stage_20 4s replace
