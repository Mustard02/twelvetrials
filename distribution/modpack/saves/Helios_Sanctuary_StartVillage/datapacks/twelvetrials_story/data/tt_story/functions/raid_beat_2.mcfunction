playsound minecraft:entity.iron_golem.damage master @a ~ ~ ~ 0.8 0.5
twelvetrials scene parents_fall
title @a times 5 35 15
title @a title {"text":"「快跑……！」","color":"dark_red","italic":true}
title @a subtitle {"text":"喊声戛然而止——父母倒在了冰冷的广场石板上。","color":"gray"}
tellraw @a [{"text":"[母亲 · 克拉拉] ","color":"light_purple","bold":true},{"text":"「别碰他——！！」 （一阵沉闷的撞击后，广场归于死寂……）","color":"gray","italic":true}]
schedule function tt_story:raid_beat_3 3s replace
