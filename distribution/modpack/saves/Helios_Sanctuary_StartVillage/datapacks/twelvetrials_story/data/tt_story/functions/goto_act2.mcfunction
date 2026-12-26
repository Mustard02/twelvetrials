function tt_story:clear_story_mobs
scoreboard players set #busy tt_busy 0
bossbar set tt_story:quest players @a
give @a minecraft:iron_sword{display:{Name:'{"text":"铁匠赠予的铁剑","color":"white","italic":false}'}} 1
give @a minecraft:bread{display:{Name:'{"text":"温热的干粮","color":"gold","italic":false}',Lore:['{"text":"母亲塞进你行囊里的面包，还带着麦香。","color":"gray","italic":false}']}} 2
give @a minecraft:blackstone{display:{Name:'{"text":"焦黑龙鳞","color":"dark_red","italic":false}',Lore:['{"text":"林中坠落处捡到的鳞片，微烫而坚硬。","color":"gray","italic":false}']}} 1
advancement grant @a only tt_story:act1_dragon
tp @a 24 75 20 -90 0
function tt_story:enter_stage_6
