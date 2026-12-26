scoreboard players add #tick tt_timer 1

# Handle clickable / CustomNPCs triggers
execute as @a[scores={tt_interact=1..}] run function tt_story:handle_trigger

# Proximity / combat checks every 10 ticks
execute if score #tick tt_timer matches 10.. run function tt_story:checks_10t
