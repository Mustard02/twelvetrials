function tt_story:clear_story_mobs
scoreboard players set #busy tt_busy 0
bossbar set tt_story:quest players @a
give @a minecraft:amethyst_shard{display:{Name:'{"text":"异常侵蚀晶石碎片","color":"dark_purple","italic":false}',Lore:['{"text":"从北坡洞穴变异怪身上剥离，渗着黑雾。","color":"gray","italic":false}']}} 1
give @a minecraft:nether_star{display:{Name:'{"text":"治愈水晶","color":"aqua","italic":false}',Lore:['{"text":"星辉大法师炼制，可驱散守望者体内的侵蚀。","color":"gray","italic":false}']}} 1
advancement grant @a only tt_story:act2_crystal
tp @a 0 65 112 180 0
function tt_story:enter_stage_10
