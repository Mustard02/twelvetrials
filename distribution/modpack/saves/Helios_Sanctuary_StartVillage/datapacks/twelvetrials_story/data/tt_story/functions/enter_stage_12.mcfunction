scoreboard players set #stage tt_stage 12
scoreboard players set @a tt_interact 0
scoreboard players enable @a tt_interact
twelvetrials set_main_stage 12
playsound minecraft:block.wooden_door.close master @a ~ ~ ~ 0.8 0.9

tellraw @a [{"text": "[主角之家] ", "color": "gold", "bold": true}, {"text": "你压低呼吸潜回了家里。右键病床上的守望者，用「治愈水晶」唤醒他！", "color": "white"}]
