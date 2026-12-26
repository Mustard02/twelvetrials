# Warn / gently push back if player walks straight into guarded plaza center
execute if entity @a[x=0,y=75,z=24,distance=..13] run title @a actionbar {"text":"⚠ 被广场守卫发现了！快往西侧小巷 (X=-45) 撤退！","color":"red","bold":true}
execute if entity @a[x=0,y=75,z=24,distance=..13] run playsound minecraft:entity.pillager.ambient master @a ~ ~ ~ 0.9 0.9
execute if entity @a[x=0,y=75,z=24,distance=..13] run effect give @a minecraft:slowness 2 1 true
# Safe arrival at Hero's Home west back door
execute if entity @a[x=-39,y=75,z=20,distance=..4] run function tt_story:enter_stage_12
