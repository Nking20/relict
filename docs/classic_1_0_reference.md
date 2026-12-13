# Release 1.0 reference and compatibility boundary

Baseline: **Minecraft Java release 1.0**, not Beta, 1.8, or a modern nostalgia pack.

## Primary reference

- Mojang version metadata: https://piston-meta.mojang.com/v1/packages/75062586b830dd5160f13f1c9130eb365e01f1b9/1.0.json
- Official client: https://launcher.mojang.com/v1/objects/b679fea27f2284836202e9365e13a82552092e5d/client.jar
- Client SHA-1: `b679fea27f2284836202e9365e13a82552092e5d`.

`tools/import_classic_ecology_textures.py --replace` checks that hash, saves previous differing PNGs under `build/tmp/classic-texture-backup`, and copies the original pixels. `--check` verifies every imported pixel without writing. Original atlases stay outside packaged resources. No game classes are packaged from the historical client.

Imported: grass/dirt/stone/cobblestone/mossy cobblestone/sand/gravel; vanilla ore equivalents; oak and sapling; rose, dandelion and grass; coal/ingots/iron tools; cow/pig/chicken/sheep body and fleece; zombie/skeleton. Mod-original steel, adamant and mine-sprite assets are not historical assets and are not described as such.

## Confirmed combat reference

Inspected using Java 21 `javap -c -p` against the verified client. Entity registration `afw` maps Zombie to `gr`, Skeleton to `it`.

- `gr(ry)` sets the inherited attack-damage field to 4.
- `it.a(ia,float)` checks distance below 10, directly creates an arrow, shoots with speed 1.6 and inaccuracy 12, and sets the attack counter to 60 ticks. It does not use the modern bow-drawing goal.
- The adapter uses 1.21 navigation, collision, damage, projectile and sound APIs. The separate classic zombie has a 20-tick attack cooldown and no swing/windup; the separate classic skeleton shoots every 60 ticks without startUsingItem. Vanilla entity types are not modified.

## Visual / ecology adapter

- Retain classic-compatible cow/pig/chicken/sheep meshes rather than inventing decorative geometry.
- Sheep use the historical fleece texture and palette as well as the body skin. Modern name-triggered rainbow wool is not rendered in the old world.
- Zombie body uses a 64x32 layer with mirrored left-limb UVs, not the modern 64x64 layout. Skeleton keeps its matching 64x32 thin-limb mesh. Native Java model definitions remain editable.
- The independent `relict:old_cow`, `old_pig`, `old_chicken`, `old_sheep`, `old_zombie` and `old_skeleton` types own the classic renderers and behavior. No renderer is registered over a `minecraft:*` entity. Events affect only the custom classes, including when summoned outside the old world.
- Classic animals use wheat temptation/breeding, without modern seed/carrot foods, baby growth acceleration or sheep grazing/wool regrowth. Offspring retain the custom entity type. Sheep preserve fleece-color drops; the other types delegate to their vanilla equivalents' loot tables.
- Only the old-world biome spawn entries reference the custom types; spawn-placement predicates also require the old-world dimension. Existing vanilla entities are left intact and are never forcibly converted. Main-world vanilla spawning, appearance and behavior are unchanged. Restart is required for the new entity registrations.
- Plants use exact 16x16 original tiles and cutout/tinted-cutout models. New chunks grow classic grass/dandelions rather than the modern grass feature. Existing chunks are not destructively rewritten.
- Stone hardness is 1.5, cobblestone/mossy cobblestone 2.0; pickaxe tags enable normal tool speed and drops. Tier restrictions stay separate.

This is a targeted old-world adapter, **not** a claim to port the complete 1.0 engine. Modern pathfinding, hitboxes, difficulty scaling, unrelated mobs, terrain generator and sound library still run on 1.21.1. Exact visual behavior requires an in-game check; compilation alone does not establish it.

## Java 1.0 正式版创造栏对照

按原版客户端创造栏容器的实际顺序读取，客户端 SHA-1 与上面的 Mojang 清单一致。共 **265 格**，包含 113 格方块、126 格普通物品、11 张唱片和 15 格染料类物品。墨囊列在普通物品中。不同材质和颜色按各自占用的格子计数。

当前 Relict 有 **127 格**对应的独立物品，剩下 **138 格**可用 1.21.1 原版物品。对照按物品用途和变体匹配。雪层和雪块、普通熔炉和燃烧状态遗物分别核对。

| 1.0 分类 | 格数 | 有 Relict 对应 | 仅有原版对应 |
| --- | ---: | ---: | ---: |
| 方块 | 113 | 63 | 50 |
| 普通物品 | 126 | 62 | 64 |
| 唱片 | 11 | 2 | 9 |
| 染料类 | 15 | 0 | 15 |

Relict 缺少独立版本的物品包括工作台、普通熔炉、书架、音符盒、附魔台、酿造台和炼药锅，以及活塞、拉杆、按钮、中继器、三种铁轨和三种矿车。建材和植物还有基岩、萤石、铁栏杆、雪块、睡莲、蕨、下界砖建筑组和末地石。经典羊毛已有蓝色和橙色，经典唱片已有 13 和 cat。金质工具、弓箭、钓鱼竿、鱼、蛋糕、大部分炼药材料和染料仍可从 1.21.1 原版取得。

木材变体按 1.0 实际栏位计算。原木、树叶和树苗分别有橡木、云杉和白桦三种，木板和木台阶各只有一格。1.0 的创造栏直接提供炼药材料与设备。

### 完整清单

旧数字 ID 的冒号后为数据值。后两列分别为 1.21.1 原版 ID 和当前独立 Relict ID，短横线表示这一格使用原版对应项。

| 格 | 旧 ID | 1.0 显示名称 | minecraft 命名空间 | relict 命名空间 |
| ---: | --- | --- | --- | --- |
| 1 | `4:0` | Cobblestone | `cobblestone` | `cobblestone` |
| 2 | `1:0` | Stone | `stone` | `stone` |
| 3 | `56:0` | Diamond Ore | `diamond_ore` | `diamond_ore` |
| 4 | `14:0` | Gold Ore | `gold_ore` | `gold_ore` |
| 5 | `15:0` | Iron Ore | `iron_ore` | `iron_ore` |
| 6 | `16:0` | Coal Ore | `coal_ore` | `coal_ore` |
| 7 | `21:0` | Lapis Lazuli Ore | `lapis_ore` | `lapis_ore` |
| 8 | `73:0` | Redstone Ore | `redstone_ore` | `redstone_ore` |
| 9 | `98:0` | Stone Bricks | `stone_bricks` | `classic_stone_bricks` |
| 10 | `98:1` | Stone Bricks | `mossy_stone_bricks` | `classic_mossy_stone_bricks` |
| 11 | `98:2` | Stone Bricks | `cracked_stone_bricks` | `classic_cracked_stone_bricks` |
| 12 | `82:0` | Clay | `clay` | `classic_clay` |
| 13 | `57:0` | Block of Diamond | `diamond_block` | `classic_diamond_block` |
| 14 | `41:0` | Block of Gold | `gold_block` | `classic_gold_block` |
| 15 | `42:0` | Block of Iron | `iron_block` | `classic_iron_block` |
| 16 | `7:0` | Bedrock | `bedrock` | — |
| 17 | `22:0` | Lapis Lazuli Block | `lapis_block` | `classic_lapis_block` |
| 18 | `45:0` | Bricks | `bricks` | `classic_bricks` |
| 19 | `48:0` | Moss Stone | `mossy_cobblestone` | `mossy_cobblestone` |
| 20 | `44:0` | Stone Slab | `stone_slab` | — |
| 21 | `44:1` | Sandstone Slab | `sandstone_slab` | `classic_sandstone_slab` |
| 22 | `44:2` | Wooden Slab | `oak_slab` | `classic_oak_slab` |
| 23 | `44:3` | Cobblestone Slab | `cobblestone_slab` | — |
| 24 | `44:4` | Bricks Slab | `brick_slab` | — |
| 25 | `44:5` | Stone Bricks Slab | `stone_brick_slab` | `classic_stone_brick_slab` |
| 26 | `49:0` | Obsidian | `obsidian` | `classic_obsidian` |
| 27 | `87:0` | Netherrack | `netherrack` | `old_netherrack` |
| 28 | `88:0` | Soul Sand | `soul_sand` | `old_soul_sand` |
| 29 | `89:0` | Glowstone | `glowstone` | — |
| 30 | `17:0` | Wood | `oak_log` | `oak_log` |
| 31 | `17:1` | Wood | `spruce_log` | `classic_spruce_log` |
| 32 | `17:2` | Wood | `birch_log` | `classic_birch_log` |
| 33 | `18:0` | Leaves | `oak_leaves` | `oak_leaves` |
| 34 | `18:1` | Leaves | `spruce_leaves` | `classic_spruce_leaves` |
| 35 | `18:2` | Leaves | `birch_leaves` | `classic_birch_leaves` |
| 36 | `3:0` | Dirt | `dirt` | `dirt` |
| 37 | `2:0` | Grass Block | `grass_block` | `grass_block` |
| 38 | `12:0` | Sand | `sand` | `sand` |
| 39 | `24:0` | Sandstone | `sandstone` | `classic_sandstone` |
| 40 | `13:0` | Gravel | `gravel` | `gravel` |
| 41 | `30:0` | Cobweb | `cobweb` | — |
| 42 | `5:0` | Wooden Planks | `oak_planks` | `oak_planks` |
| 43 | `6:0` | Sapling | `oak_sapling` | `oak_sapling` |
| 44 | `6:1` | Sapling | `spruce_sapling` | `classic_spruce_sapling` |
| 45 | `6:2` | Sapling | `birch_sapling` | `classic_birch_sapling` |
| 46 | `32:0` | Dead Bush | `dead_bush` | `old_shrub` |
| 47 | `19:0` | Sponge | `sponge` | — |
| 48 | `79:0` | Ice | `ice` | `classic_ice` |
| 49 | `80:0` | Snow | `snow_block` | — |
| 50 | `37:0` | Flower | `dandelion` | `dandelion` |
| 51 | `38:0` | Rose | `poppy` | `poppy` |
| 52 | `39:0` | Mushroom | `brown_mushroom` | `classic_brown_mushroom` |
| 53 | `40:0` | Mushroom | `red_mushroom` | `classic_red_mushroom` |
| 54 | `81:0` | Cactus | `cactus` | `classic_cactus` |
| 55 | `103:0` | Melon | `melon` | `classic_melon` |
| 56 | `86:0` | Pumpkin | `carved_pumpkin` | `classic_pumpkin` |
| 57 | `91:0` | Jack 'o' Lantern | `jack_o_lantern` | — |
| 58 | `106:0` | Vines | `vine` | `classic_vine` |
| 59 | `101:0` | Iron Bars | `iron_bars` | — |
| 60 | `102:0` | Glass Pane | `glass_pane` | `old_glass_pane` |
| 61 | `112:0` | Nether Brick | `nether_bricks` | — |
| 62 | `113:0` | Nether Brick Fence | `nether_brick_fence` | — |
| 63 | `114:0` | Nether Brick Stairs | `nether_brick_stairs` | — |
| 64 | `121:0` | End Stone | `end_stone` | — |
| 65 | `110:0` | Mycelium | `mycelium` | — |
| 66 | `111:0` | Lily Pad | `lily_pad` | — |
| 67 | `31:1` | Grass | `short_grass` | `short_grass` |
| 68 | `31:2` | Fern | `fern` | — |
| 69 | `54:0` | Chest | `chest` | `classic_chest` |
| 70 | `58:0` | Crafting Table | `crafting_table` | — |
| 71 | `20:0` | Glass | `glass` | `glass` |
| 72 | `46:0` | TNT | `tnt` | `classic_tnt` |
| 73 | `47:0` | Bookshelf | `bookshelf` | — |
| 74 | `35:0` | Wool | `white_wool` | — |
| 75 | `35:1` | Orange Wool | `orange_wool` | `classic_orange_wool` |
| 76 | `35:2` | Magenta Wool | `magenta_wool` | — |
| 77 | `35:3` | Light Blue Wool | `light_blue_wool` | — |
| 78 | `35:4` | Yellow Wool | `yellow_wool` | — |
| 79 | `35:5` | Lime Wool | `lime_wool` | — |
| 80 | `35:6` | Pink Wool | `pink_wool` | — |
| 81 | `35:7` | Gray Wool | `gray_wool` | — |
| 82 | `35:8` | Light Gray Wool | `light_gray_wool` | — |
| 83 | `35:9` | Cyan Wool | `cyan_wool` | — |
| 84 | `35:10` | Purple Wool | `purple_wool` | — |
| 85 | `35:11` | Blue Wool | `blue_wool` | `classic_blue_wool` |
| 86 | `35:12` | Brown Wool | `brown_wool` | — |
| 87 | `35:13` | Green Wool | `green_wool` | — |
| 88 | `35:14` | Red Wool | `red_wool` | — |
| 89 | `35:15` | Black Wool | `black_wool` | — |
| 90 | `23:0` | Dispenser | `dispenser` | — |
| 91 | `61:0` | Furnace | `furnace` | — |
| 92 | `25:0` | Note Block | `note_block` | — |
| 93 | `84:0` | Jukebox | `jukebox` | `classic_jukebox` |
| 94 | `29:0` | Sticky Piston | `sticky_piston` | — |
| 95 | `33:0` | Piston | `piston` | — |
| 96 | `85:0` | Fence | `oak_fence` | `old_oak_fence` |
| 97 | `107:0` | Fence Gate | `oak_fence_gate` | `classic_oak_fence_gate` |
| 98 | `65:0` | Ladder | `ladder` | — |
| 99 | `66:0` | Rail | `rail` | — |
| 100 | `27:0` | Powered Rail | `powered_rail` | — |
| 101 | `28:0` | Detector Rail | `detector_rail` | — |
| 102 | `50:0` | Torch | `torch` | — |
| 103 | `53:0` | Wooden Stairs | `oak_stairs` | `oak_stairs` |
| 104 | `67:0` | Stone Stairs | `cobblestone_stairs` | `old_cobblestone_stairs` |
| 105 | `108:0` | Brick Stairs | `brick_stairs` | — |
| 106 | `109:0` | Stone Brick Stairs | `stone_brick_stairs` | `classic_stone_brick_stairs` |
| 107 | `69:0` | Lever | `lever` | — |
| 108 | `70:0` | Pressure Plate | `stone_pressure_plate` | `classic_stone_pressure_plate` |
| 109 | `72:0` | Pressure Plate | `oak_pressure_plate` | — |
| 110 | `76:0` | Redstone Torch | `redstone_torch` | — |
| 111 | `77:0` | Button | `stone_button` | — |
| 112 | `96:0` | Trapdoor | `oak_trapdoor` | — |
| 113 | `116:0` | Enchantment Table | `enchanting_table` | — |
| 114 | `256:0` | Iron Shovel | `iron_shovel` | `iron_shovel` |
| 115 | `257:0` | Iron Pickaxe | `iron_pickaxe` | `iron_pickaxe` |
| 116 | `258:0` | Iron Axe | `iron_axe` | `iron_axe` |
| 117 | `259:0` | Flint and Steel | `flint_and_steel` | — |
| 118 | `260:0` | Apple | `apple` | — |
| 119 | `261:0` | Bow | `bow` | — |
| 120 | `262:0` | Arrow | `arrow` | — |
| 121 | `263:0` | Coal | `coal` | `ancestral_coal` |
| 122 | `264:0` | Diamond | `diamond` | `diamond` |
| 123 | `265:0` | Iron Ingot | `iron_ingot` | `iron_ingot` |
| 124 | `266:0` | Gold Ingot | `gold_ingot` | `gold_ingot` |
| 125 | `267:0` | Iron Sword | `iron_sword` | `iron_sword` |
| 126 | `268:0` | Wooden Sword | `wooden_sword` | `wooden_sword` |
| 127 | `269:0` | Wooden Shovel | `wooden_shovel` | `wooden_shovel` |
| 128 | `270:0` | Wooden Pickaxe | `wooden_pickaxe` | `wooden_pickaxe` |
| 129 | `271:0` | Wooden Axe | `wooden_axe` | `wooden_axe` |
| 130 | `272:0` | Stone Sword | `stone_sword` | `stone_sword` |
| 131 | `273:0` | Stone Shovel | `stone_shovel` | `stone_shovel` |
| 132 | `274:0` | Stone Pickaxe | `stone_pickaxe` | `stone_pickaxe` |
| 133 | `275:0` | Stone Axe | `stone_axe` | `stone_axe` |
| 134 | `276:0` | Diamond Sword | `diamond_sword` | `diamond_sword` |
| 135 | `277:0` | Diamond Shovel | `diamond_shovel` | `diamond_shovel` |
| 136 | `278:0` | Diamond Pickaxe | `diamond_pickaxe` | `diamond_pickaxe` |
| 137 | `279:0` | Diamond Axe | `diamond_axe` | `diamond_axe` |
| 138 | `280:0` | Stick | `stick` | — |
| 139 | `281:0` | Bowl | `bowl` | — |
| 140 | `282:0` | Mushroom Stew | `mushroom_stew` | — |
| 141 | `283:0` | Golden Sword | `golden_sword` | — |
| 142 | `284:0` | Golden Shovel | `golden_shovel` | — |
| 143 | `285:0` | Golden Pickaxe | `golden_pickaxe` | — |
| 144 | `286:0` | Golden Axe | `golden_axe` | — |
| 145 | `287:0` | String | `string` | — |
| 146 | `288:0` | Feather | `feather` | — |
| 147 | `289:0` | Gunpowder | `gunpowder` | — |
| 148 | `290:0` | Wooden Hoe | `wooden_hoe` | `wooden_hoe` |
| 149 | `291:0` | Stone Hoe | `stone_hoe` | `stone_hoe` |
| 150 | `292:0` | Iron Hoe | `iron_hoe` | `iron_hoe` |
| 151 | `293:0` | Diamond Hoe | `diamond_hoe` | `diamond_hoe` |
| 152 | `294:0` | Golden Hoe | `golden_hoe` | — |
| 153 | `295:0` | Seeds | `wheat_seeds` | `wheat_seeds` |
| 154 | `296:0` | Wheat | `wheat` | `wheat` |
| 155 | `297:0` | Bread | `bread` | `bread` |
| 156 | `298:0` | Leather Cap | `leather_helmet` | `classic_leather_helmet` |
| 157 | `299:0` | Leather Tunic | `leather_chestplate` | `classic_leather_chestplate` |
| 158 | `300:0` | Leather Pants | `leather_leggings` | `classic_leather_leggings` |
| 159 | `301:0` | Leather Boots | `leather_boots` | `classic_leather_boots` |
| 160 | `302:0` | Chain Helmet | `chainmail_helmet` | `classic_chainmail_helmet` |
| 161 | `303:0` | Chain Chestplate | `chainmail_chestplate` | `classic_chainmail_chestplate` |
| 162 | `304:0` | Chain Leggings | `chainmail_leggings` | `classic_chainmail_leggings` |
| 163 | `305:0` | Chain Boots | `chainmail_boots` | `classic_chainmail_boots` |
| 164 | `306:0` | Iron Helmet | `iron_helmet` | `classic_iron_helmet` |
| 165 | `307:0` | Iron Chestplate | `iron_chestplate` | `classic_iron_chestplate` |
| 166 | `308:0` | Iron Leggings | `iron_leggings` | `classic_iron_leggings` |
| 167 | `309:0` | Iron Boots | `iron_boots` | `classic_iron_boots` |
| 168 | `310:0` | Diamond Helmet | `diamond_helmet` | `classic_diamond_helmet` |
| 169 | `311:0` | Diamond Chestplate | `diamond_chestplate` | `classic_diamond_chestplate` |
| 170 | `312:0` | Diamond Leggings | `diamond_leggings` | `classic_diamond_leggings` |
| 171 | `313:0` | Diamond Boots | `diamond_boots` | `classic_diamond_boots` |
| 172 | `314:0` | Golden Helmet | `golden_helmet` | `classic_gold_helmet` |
| 173 | `315:0` | Golden Chestplate | `golden_chestplate` | `classic_gold_chestplate` |
| 174 | `316:0` | Golden Leggings | `golden_leggings` | `classic_gold_leggings` |
| 175 | `317:0` | Golden boots | `golden_boots` | `classic_gold_boots` |
| 176 | `318:0` | Flint | `flint` | — |
| 177 | `319:0` | Raw Porkchop | `porkchop` | `classic_porkchop` |
| 178 | `320:0` | Cooked Porkchop | `cooked_porkchop` | `classic_cooked_porkchop` |
| 179 | `321:0` | Painting | `painting` | — |
| 180 | `322:0` | Golden Apple | `golden_apple` | `golden_apple` |
| 181 | `323:0` | Sign | `oak_sign` | — |
| 182 | `324:0` | Wooden Door | `oak_door` | `old_oak_door` |
| 183 | `325:0` | Bucket | `bucket` | — |
| 184 | `326:0` | Water Bucket | `water_bucket` | — |
| 185 | `327:0` | Lava bucket | `lava_bucket` | `classic_lava_bucket` |
| 186 | `328:0` | Minecart | `minecart` | — |
| 187 | `329:0` | Saddle | `saddle` | — |
| 188 | `330:0` | Iron Door | `iron_door` | — |
| 189 | `331:0` | Redstone | `redstone` | — |
| 190 | `332:0` | Snowball | `snowball` | — |
| 191 | `333:0` | Boat | `oak_boat` | `classic_boat` |
| 192 | `334:0` | Leather | `leather` | — |
| 193 | `335:0` | Milk | `milk_bucket` | — |
| 194 | `336:0` | Brick | `brick` | `classic_brick` |
| 195 | `337:0` | Clay | `clay_ball` | `classic_clay_ball` |
| 196 | `338:0` | Sugar Canes | `sugar_cane` | `classic_sugar_cane` |
| 197 | `339:0` | Paper | `paper` | — |
| 198 | `340:0` | Book | `book` | — |
| 199 | `341:0` | Slimeball | `slime_ball` | — |
| 200 | `342:0` | Minecart with Chest | `chest_minecart` | — |
| 201 | `343:0` | Minecart with Furnace | `furnace_minecart` | — |
| 202 | `344:0` | Egg | `egg` | — |
| 203 | `345:0` | Compass | `compass` | — |
| 204 | `346:0` | Fishing Rod | `fishing_rod` | — |
| 205 | `347:0` | Clock | `clock` | — |
| 206 | `348:0` | Glowstone Dust | `glowstone_dust` | — |
| 207 | `349:0` | Raw Fish | `cod` | — |
| 208 | `350:0` | Cooked Fish | `cooked_cod` | — |
| 209 | `351:0` | Ink Sac | `ink_sac` | — |
| 210 | `352:0` | Bone | `bone` | — |
| 211 | `353:0` | Sugar | `sugar` | — |
| 212 | `354:0` | Cake | `cake` | — |
| 213 | `355:0` | Bed | `red_bed` | — |
| 214 | `356:0` | Redstone Repeater | `repeater` | — |
| 215 | `357:0` | Cookie | `cookie` | — |
| 216 | `358:0` | Map | `filled_map` | — |
| 217 | `359:0` | Shears | `shears` | — |
| 218 | `360:0` | Melon | `melon_slice` | `classic_melon_slice` |
| 219 | `361:0` | Pumpkin Seeds | `pumpkin_seeds` | — |
| 220 | `362:0` | Melon Seeds | `melon_seeds` | — |
| 221 | `363:0` | Raw Beef | `beef` | `classic_beef` |
| 222 | `364:0` | Steak | `cooked_beef` | `classic_cooked_beef` |
| 223 | `365:0` | Raw Chicken | `chicken` | `classic_chicken` |
| 224 | `366:0` | Cooked Chicken | `cooked_chicken` | `classic_cooked_chicken` |
| 225 | `367:0` | Rotten Flesh | `rotten_flesh` | `classic_rotten_flesh` |
| 226 | `368:0` | Ender Pearl | `ender_pearl` | — |
| 227 | `369:0` | Blaze Rod | `blaze_rod` | — |
| 228 | `370:0` | Ghast Tear | `ghast_tear` | — |
| 229 | `371:0` | Gold Nugget | `gold_nugget` | — |
| 230 | `372:0` | Nether Wart | `nether_wart` | — |
| 231 | `374:0` | Glass Bottle | `glass_bottle` | — |
| 232 | `375:0` | Spider Eye | `spider_eye` | — |
| 233 | `376:0` | Fermented Spider Eye | `fermented_spider_eye` | — |
| 234 | `377:0` | Blaze Powder | `blaze_powder` | — |
| 235 | `378:0` | Magma Cream | `magma_cream` | — |
| 236 | `379:0` | Brewing Stand | `brewing_stand` | — |
| 237 | `380:0` | Cauldron | `cauldron` | — |
| 238 | `381:0` | Eye of Ender | `ender_eye` | — |
| 239 | `382:0` | Glistering Melon | `glistering_melon_slice` | — |
| 240 | `2256:0` | Music Disc | `music_disc_13` | `classic_music_disc_13` |
| 241 | `2257:0` | Music Disc | `music_disc_cat` | `classic_music_disc_cat` |
| 242 | `2258:0` | Music Disc | `music_disc_blocks` | — |
| 243 | `2259:0` | Music Disc | `music_disc_chirp` | — |
| 244 | `2260:0` | Music Disc | `music_disc_far` | — |
| 245 | `2261:0` | Music Disc | `music_disc_mall` | — |
| 246 | `2262:0` | Music Disc | `music_disc_mellohi` | — |
| 247 | `2263:0` | Music Disc | `music_disc_stal` | — |
| 248 | `2264:0` | Music Disc | `music_disc_strad` | — |
| 249 | `2265:0` | Music Disc | `music_disc_ward` | — |
| 250 | `2266:0` | Music Disc | `music_disc_11` | — |
| 251 | `351:1` | Rose Red | `red_dye` | — |
| 252 | `351:2` | Cactus Green | `green_dye` | — |
| 253 | `351:3` | Cocoa Beans | `cocoa_beans` | — |
| 254 | `351:4` | Lapis Lazuli | `lapis_lazuli` | — |
| 255 | `351:5` | Purple Dye | `purple_dye` | — |
| 256 | `351:6` | Cyan Dye | `cyan_dye` | — |
| 257 | `351:7` | Light Gray Dye | `light_gray_dye` | — |
| 258 | `351:8` | Gray Dye | `gray_dye` | — |
| 259 | `351:9` | Pink Dye | `pink_dye` | — |
| 260 | `351:10` | Lime Dye | `lime_dye` | — |
| 261 | `351:11` | Dandelion Yellow | `yellow_dye` | — |
| 262 | `351:12` | Light Blue Dye | `light_blue_dye` | — |
| 263 | `351:13` | Magenta Dye | `magenta_dye` | — |
| 264 | `351:14` | Orange Dye | `orange_dye` | — |
| 265 | `351:15` | Bone Meal | `bone_meal` | — |
