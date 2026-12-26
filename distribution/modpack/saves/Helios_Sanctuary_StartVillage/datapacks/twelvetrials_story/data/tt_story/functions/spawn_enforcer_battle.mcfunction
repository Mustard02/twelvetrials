kill @e[tag=tt_enforcer]
kill @e[tag=tt_raid_boss]
kill @e[tag=tt_raid_guard]
summon minecraft:vindicator 0 65 114 {CustomName:'{"text":"灾厄代行者 · 血斧卫","color":"red","bold":true}',Tags:["tt_enforcer"],PersistenceRequired:1b,Health:80.0f,Attributes:[{Name:"minecraft:generic.max_health",Base:80.0d},{Name:"minecraft:generic.attack_damage",Base:7.0d}],HandItems:[{id:"minecraft:iron_axe",Count:1b},{}],ArmorItems:[{id:"minecraft:iron_boots",Count:1b},{id:"minecraft:iron_leggings",Count:1b},{id:"minecraft:chainmail_chestplate",Count:1b},{id:"minecraft:iron_helmet",Count:1b}]}
summon minecraft:pillager -3 65 115 {CustomName:'{"text":"先锋弩手","color":"red"}',Tags:["tt_enforcer"],PersistenceRequired:1b,HandItems:[{id:"minecraft:crossbow",Count:1b},{}]}
summon minecraft:pillager 3 65 115 {CustomName:'{"text":"先锋弩手","color":"red"}',Tags:["tt_enforcer"],PersistenceRequired:1b,HandItems:[{id:"minecraft:crossbow",Count:1b},{}]}
summon twelvetrials:trial_sentinel 2 65 123 {CustomName:'{"text":"圣裔守望者 · 绯金战神龙姬","color":"gold","bold":true}',Tags:["tt_wounded_dragon","tt_story_dragon"],StoryNpc:1b,StoryDowned:0b,PersistenceRequired:1b}
