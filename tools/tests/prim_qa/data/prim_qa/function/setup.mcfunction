# ONLY run in the disposable PRIM_QA_1030 flat world. Does not belong to production resources.
gamerule doDaylightCycle false
gamerule doWeatherCycle false
gamerule doMobSpawning false
time set day
weather clear
fill 64 64 64 192 64 192 minecraft:grass_block
summon relict:pe_camera 120.5 65 113.5 {Rotation:[180.0f,0.0f]}
give @s relict:pe_camera
give @s minecraft:flint_and_steel
give @s relict:herobrine_spawn_egg
place feature relict:leafless_birch 145 65 145
tp @s 120.5 65 110.5 0 15
tellraw @s {"text":"PRIM QA: right-click the camera ahead, then inspect screenshots. Altar fixture: /function prim_qa:altar","color":"yellow"}
