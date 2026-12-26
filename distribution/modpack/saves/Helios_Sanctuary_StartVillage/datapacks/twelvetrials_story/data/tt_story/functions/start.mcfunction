function tt_story:clear_story_mobs
scoreboard players set #busy tt_busy 0
scoreboard players set #cave_done tt_cave_done 0
scoreboard players set #stealth tt_stealth 0
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
advancement grant @a only tt_story:root
weather clear
time set 1500
bossbar set tt_story:quest players @a
bossbar set tt_story:quest visible false
tp @a -57 75 19 90 0
function tt_story:enter_stage_1
