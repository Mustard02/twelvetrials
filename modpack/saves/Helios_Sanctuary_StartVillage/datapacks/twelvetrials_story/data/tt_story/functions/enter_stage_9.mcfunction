scoreboard players set #stage tt_stage 9
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
twelvetrials set_main_stage 9
give @a minecraft:amethyst_shard{display:{Name:'{"text":"异常侵蚀晶石碎片","color":"dark_purple","italic":false}',Lore:['{"text":"洞穴里的魔物并非自然变异——","color":"gray","italic":false}','{"text":"它们像是被某种外来能量强行催熟、侵蚀了。","color":"dark_purple","italic":false}']}} 1
give @a minecraft:glowstone_dust{display:{Name:'{"text":"暗影晶髓","color":"light_purple","italic":false}'}} 2
advancement grant @a only tt_story:act2_crystal
playsound minecraft:block.sculk_shrieker.shriek master @a ~ ~ ~ 0.4 1.6
bossbar set tt_story:quest name {"text": "【第二幕 4/4】回星辉法师塔 (-28, 75, -25) 合成「治愈水晶」", "color": "aqua", "bold": true}
bossbar set tt_story:quest color aqua
bossbar set tt_story:quest max 14
bossbar set tt_story:quest value 9
bossbar set tt_story:quest visible true
bossbar set tt_story:quest visible false
tellraw @a [{"text": "[发现线索！] ", "color": "dark_purple", "bold": true}, {"text": "晶石碎片不断渗出微弱的黑雾——这些怪物不是自然变异的，而是被某种外来力量强行催熟侵蚀了！快回去交给大法师塞勒涅。 ", "color": "yellow"}, {"text": "[交付材料领水晶]", "color": "aqua", "bold": true, "underlined": true, "clickEvent": {"action": "run_command", "value": "/trigger tt_interact set 9"}, "hoverEvent": {"action": "show_text", "contents": "点击执行"}}]
