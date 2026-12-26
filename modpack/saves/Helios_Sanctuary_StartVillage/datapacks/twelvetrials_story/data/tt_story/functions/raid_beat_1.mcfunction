playsound minecraft:entity.villager.hurt master @a ~ ~ ~ 0.9 0.7
tellraw @a [{"text":"[父亲 · 亚瑟] ","color":"yellow","bold":true},{"text":"「我们……什么都不知道！放开镇上的人！」","color":"white"}]
schedule function tt_story:raid_beat_2 3s replace
