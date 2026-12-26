scoreboard players add #tick tt_timer 1

# Handle clickable / CustomNPCs triggers
execute as @a[scores={tt_interact=1..}] run function tt_story:handle_trigger

# Visual waypoint particles every 5 ticks
execute if score #tick tt_timer matches 5.. run function tt_story:particles_5t

# Proximity / combat checks every 10 ticks
execute if score #tick tt_timer matches 10.. run function tt_story:checks_10t
