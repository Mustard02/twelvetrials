execute if score @s tt_interact matches 1 if score #stage tt_stage matches 1 run function tt_story:enter_stage_2
execute if score @s tt_interact matches 2 if score #stage tt_stage matches 2 run function tt_story:enter_stage_3
execute if score @s tt_interact matches 3 if score #stage tt_stage matches 3 run function tt_story:enter_stage_4
execute if score @s tt_interact matches 4 if score #stage tt_stage matches 4 run function tt_story:enter_stage_5
execute if score @s tt_interact matches 5 if score #stage tt_stage matches 5 unless score #busy tt_busy matches 1 run function tt_story:cutscene_carry_0
execute if score @s tt_interact matches 6 if score #stage tt_stage matches 6 run function tt_story:enter_stage_7
execute if score @s tt_interact matches 7 if score #stage tt_stage matches 7 run function tt_story:enter_stage_8
execute if score @s tt_interact matches 8 if score #stage tt_stage matches 8 run function tt_story:enter_stage_9
execute if score @s tt_interact matches 9 if score #stage tt_stage matches 9 run function tt_story:enter_stage_10
execute if score @s tt_interact matches 12 if score #stage tt_stage matches 12 run function tt_story:enter_stage_13
execute if score @s tt_interact matches 14 if score #stage tt_stage matches 14 run function tt_story:finish_act4
execute if score @s tt_interact matches 20..34 run function tt_story:next_act2
scoreboard players set @s tt_interact 0
scoreboard players enable @s tt_interact
