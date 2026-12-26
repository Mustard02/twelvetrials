scoreboard players set #tick tt_timer 0

# Stage 2: visit parents home
execute if score #stage tt_stage matches 2 if entity @a[x=-31,y=75,z=21,distance=..5] run function tt_story:enter_stage_3
# Stage 3: visit pig farmer
execute if score #stage tt_stage matches 3 if entity @a[x=-34,y=69,z=80,distance=..5] run function tt_story:enter_stage_4
# Stage 4: clear lake mobs + approach herbs
execute if score #stage tt_stage matches 4 unless entity @e[tag=tt_lake_mob] if entity @a[x=-46,y=65,z=146,distance=..5] run function tt_story:enter_stage_5
# Stage 5: reach wounded dragon in forest -> trigger black screen carry cutscene
execute if score #stage tt_stage matches 5 unless score #busy tt_busy matches 1 if entity @a[x=-82,y=64,z=143,distance=..5] run function tt_story:cutscene_carry_0
# Stage 6: visit clinic doctor
execute if score #stage tt_stage matches 6 if entity @a[x=31,y=75,z=20,distance=..5] run function tt_story:enter_stage_7
# Stage 7: visit mage tower
execute if score #stage tt_stage matches 7 if entity @a[x=-28,y=75,z=-25,distance=..5] run function tt_story:enter_stage_8
# Stage 8: inspect glowing crystal cluster in cave
execute if score #stage tt_stage matches 8 if entity @a[x=-32,y=73,z=-63,distance=..5] run function tt_story:enter_stage_9
# Stage 9: return to mage tower for crystal
execute if score #stage tt_stage matches 9 if entity @a[x=-28,y=75,z=-25,distance=..5] run function tt_story:enter_stage_10
# Stage 10: return to plaza overlook -> trigger raid cutscene
execute if score #stage tt_stage matches 10 unless score #busy tt_busy matches 1 if entity @a[x=0,y=75,z=46,distance=..9] run function tt_story:raid_beat_0
# Stage 11: stealth check + back door
execute if score #stage tt_stage matches 11 run function tt_story:stealth_check
# Stage 12: approach dragon sickbed
execute if score #stage tt_stage matches 12 if entity @a[x=-35,y=75,z=17,distance=..4] run function tt_story:enter_stage_13
# Stage 13: defeat enforcer squad -> Act 4
execute if score #stage tt_stage matches 13 unless entity @e[tag=tt_enforcer] run function tt_story:enter_stage_14
