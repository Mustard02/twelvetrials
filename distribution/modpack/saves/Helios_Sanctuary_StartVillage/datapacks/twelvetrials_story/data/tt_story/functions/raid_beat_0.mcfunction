scoreboard players set #busy tt_busy 1
twelvetrials scene setup_plaza_raid
playsound minecraft:event.raid.horn master @a ~ ~ ~ 1.0 0.85
effect give @a minecraft:darkness 3 0 true
tellraw @a [{"text":"[灾厄之王] ","color":"dark_red","bold":true},{"text":"「交出从宫殿逃来的那条龙。否则，这镇子今天鸡犬不留！」","color":"red"}]
schedule function tt_story:raid_beat_1 3s replace
