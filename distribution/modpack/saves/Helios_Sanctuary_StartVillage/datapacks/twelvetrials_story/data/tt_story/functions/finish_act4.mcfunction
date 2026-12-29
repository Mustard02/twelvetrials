advancement grant @a only tt_story:act4_journey
scoreboard players set #stage tt_stage 0
twelvetrials set_main_stage 15
bossbar set tt_story:quest visible false
playsound minecraft:ui.toast.challenge_complete master @a ~ ~ ~ 1.2 1.1
tellraw @a [{"text": "══════ 序章 · 四幕主线完成 ══════\n", "color": "gold", "bold": true}, {"text": "为了替父母报仇、查明侵蚀晶石背后的黑手，你决定与守望者离开赫拉圣城，踏上十二试炼的征程！\n", "color": "yellow"}, {"text": "按 ", "color": "gray"}, {"text": "[J]", "color": "aqua", "bold": true}, {"text": " 翻开《十二试炼 · 冒险日志》，前往探索翠羽村、幽冥骨皇与雷鳞守卫者吧！\n", "color": "gray"}, {"text": "[重新体验主线]", "color": "green", "bold": true, "underlined": true, "clickEvent": {"action": "run_command", "value": "/function tt_story:start"}, "hoverEvent": {"action": "show_text", "contents": "点击执行"}}]
