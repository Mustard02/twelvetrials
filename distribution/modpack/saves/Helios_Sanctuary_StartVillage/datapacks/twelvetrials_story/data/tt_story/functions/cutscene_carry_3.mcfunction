kill @e[tag=tt_wounded_dragon]
summon twelvetrials:trial_sentinel -35 75 17 {CustomName:'{"text":"昏迷的龙娘","color":"gold","italic":true}',Tags:["tt_wounded_dragon"],PersistenceRequired:1b,Invulnerable:1b,NoAI:1b,Rotation:[180.0f,10.0f]}
tp @a -30 75 20 90 0
effect clear @a minecraft:blindness
effect clear @a minecraft:slowness
advancement grant @a only tt_story:act1_dragon
scoreboard players set #busy tt_busy 0
function tt_story:enter_stage_6
