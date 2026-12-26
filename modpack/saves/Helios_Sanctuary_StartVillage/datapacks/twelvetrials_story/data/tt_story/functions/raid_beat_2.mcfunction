playsound minecraft:entity.iron_golem.damage master @a ~ ~ ~ 0.8 0.5
title @a times 5 35 15
title @a title {"text":"「快跑……！」","color":"dark_red","italic":true}
title @a subtitle {"text":"喊声戛然而止——地上滚落出一块温热的干粮。","color":"gray"}
tellraw @a [{"text":"[母亲 · 克拉拉] ","color":"light_purple","bold":true},{"text":"「别碰他——！！」 （一阵沉闷的撞击后，广场归于死寂……）","color":"gray","italic":true}]
summon minecraft:item -1 75 30 {Tags:["tt_story_drop"],Item:{id:"minecraft:bread",Count:1b,tag:{display:{Name:'{"text":"沾尘的温热干粮","color":"gold","italic":false}'}}}}
schedule function tt_story:raid_beat_3 3s replace
