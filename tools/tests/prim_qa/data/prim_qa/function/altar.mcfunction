fill 127 65 119 129 65 121 minecraft:gold_block
setblock 128 65 120 minecraft:mossy_cobblestone
setblock 128 66 120 minecraft:netherrack
setblock 127 66 119 minecraft:redstone_torch
setblock 127 66 121 minecraft:redstone_torch
setblock 129 66 119 minecraft:redstone_torch
setblock 129 66 121 minecraft:redstone_torch
setblock 128 67 117 minecraft:stone
item replace entity @s weapon.mainhand with minecraft:flint_and_steel
tp @s 128.5 68 117.5 0 45
tellraw @s {"text":"PRIM QA: ignite the netherrack top with a real right-click. Do not use /setblock fire.","color":"yellow"}
