kill @e[tag=tt_wounded_dragon]
summon twelvetrials:trial_sentinel -35.0 75.56 17.5 {CustomName:'{"text":"昏迷的守望者","color":"gold","italic":true}',Tags:["tt_wounded_dragon","tt_story_dragon"],StoryNpc:1b,StoryDowned:1b,PersistenceRequired:1b,Invulnerable:1b,NoAI:1b,Rotation:[180.0f,0.0f]}
tp @a -30 75 20 90 0
effect clear @a minecraft:blindness
effect clear @a minecraft:slowness
advancement grant @a only tt_story:act1_dragon
scoreboard players set #busy tt_busy 0
function tt_story:enter_stage_6
