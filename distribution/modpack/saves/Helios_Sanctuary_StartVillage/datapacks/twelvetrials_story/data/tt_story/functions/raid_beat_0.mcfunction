scoreboard players set #busy tt_busy 1
kill @e[tag=tt_raid_boss]
kill @e[tag=tt_raid_guard]
summon twelvetrials:illager_king 0 75 24 {CustomName:'{"text":"灾厄之王","color":"dark_red","bold":true}',Tags:["tt_raid_boss"],PersistenceRequired:1b,Invulnerable:1b,NoAI:1b,Rotation:[0.0f,0.0f]}
summon minecraft:vindicator -4 75 22 {CustomName:'{"text":"搜查卫兵","color":"red"}',Tags:["tt_raid_guard"],PersistenceRequired:1b,Invulnerable:1b,NoAI:1b}
summon minecraft:vindicator 4 75 22 {CustomName:'{"text":"搜查卫兵","color":"red"}',Tags:["tt_raid_guard"],PersistenceRequired:1b,Invulnerable:1b,NoAI:1b}
playsound minecraft:event.raid.horn master @a ~ ~ ~ 1.0 0.85
effect give @a minecraft:darkness 3 0 true
tellraw @a [{"text":"[灾厄之王] ","color":"dark_red","bold":true},{"text":"「交出从宫殿逃来的那条龙。否则，这镇子今天鸡犬不留！」","color":"red"}]
schedule function tt_story:raid_beat_1 3s replace
