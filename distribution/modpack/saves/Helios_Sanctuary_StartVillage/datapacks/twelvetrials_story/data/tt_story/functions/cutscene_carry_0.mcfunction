scoreboard players set #busy tt_busy 1
effect give @a minecraft:blindness 5 0 true
effect give @a minecraft:slowness 5 10 true
title @a times 5 60 15
title @a title {"text":"……","color":"gray"}
title @a subtitle {"text":"「……别去……宫殿……」","color":"gold","italic":true}
playsound minecraft:entity.ender_dragon.growl master @a ~ ~ ~ 0.25 1.8
tellraw @a [{"text":"[重伤的龙娘] ","color":"gold","bold":true},{"text":"「……别去……宫殿……」（话音未落，昏倒在你怀中，身边落下一片焦黑的龙鳞）","color":"gray","italic":true}]
give @a minecraft:blackstone{display:{Name:'{"text":"焦黑龙鳞","color":"dark_red","italic":false}',Lore:['{"text":"林中坠落处捡到的鳞片，残存着古怪的灼烧气息。","color":"gray","italic":false}']}} 1
schedule function tt_story:cutscene_carry_1 2s replace
