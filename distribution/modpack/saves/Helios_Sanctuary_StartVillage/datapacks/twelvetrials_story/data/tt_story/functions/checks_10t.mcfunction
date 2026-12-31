scoreboard players set #tick tt_timer 0

# Stage 4: clear lake mobs + approach herbs (environmental exploration trigger)
execute if score #stage tt_stage matches 4 unless entity @e[tag=tt_lake_mob] if entity @a[x=-46,y=65,z=146,distance=..5] run function tt_story:enter_stage_5
# Stage 5: hint only — player must right-click wounded Dragon-Girl to converse & carry home
execute if score #stage tt_stage matches 5 unless score #busy tt_busy matches 1 if entity @a[x=-82,y=64,z=143,distance=..8] run title @a actionbar {"text":"林中焦坑里倒着一名重伤的龙人守望者——靠近右键与她对话","color":"gold"}
# Stage 8: inspect glowing crystal cluster in cave (environmental discovery trigger)
execute if score #stage tt_stage matches 8 if entity @a[x=-32,y=73,z=-63,distance=..5] run function tt_story:enter_stage_9
# Stage 10: return to plaza overlook (south or north edge) -> trigger raid cutscene
execute if score #stage tt_stage matches 10 unless score #busy tt_busy matches 1 if entity @a[x=0,y=75,z=46,distance=..10] run function tt_story:raid_beat_0
execute if score #stage tt_stage matches 10 unless score #busy tt_busy matches 1 if entity @a[x=0,y=75,z=6,distance=..10] run function tt_story:raid_beat_0
# Stage 11: stealth check + back door
execute if score #stage tt_stage matches 11 run function tt_story:stealth_check
# Stage 13: defeat enforcer squad -> Act 4
execute if score #stage tt_stage matches 13 unless entity @e[tag=tt_enforcer] run function tt_story:enter_stage_14
