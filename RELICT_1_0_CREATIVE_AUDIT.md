# Java 1.0 创造栏对照

以正式版 Java 1.0 的实际创造栏为准。直接读取原版客户端构建好的物品清单，按显示顺序记录旧编号和附加值。客户端 SHA-1 为 `b679fea27f2284836202e9365e13a82552092e5d`。 [Mojang 原版客户端](https://launcher.mojang.com/v1/objects/b679fea27f2284836202e9365e13a82552092e5d/client.jar)

## 1.0 一共放了什么

- **265 格，221 个旧编号**。前 113 格是方块，后 152 格是物品。同一编号的不同附加值各占一格，例如 16 色羊毛、三种树苗和六种台阶。
- 植物有蒲公英、玫瑰、两种蘑菇、枯萎灌木、草、蕨、藤蔓和睡莲。甘蔗在物品段。
- 唱片有 11 张。酿造相关格子包括酿造台、炼药锅、玻璃瓶和材料。该创造栏中，药水编号 `373` 和刷怪蛋编号 `383` 都是 0 格。

## Relict 主要缺口

| 类别 | Java 1.0 原栏有，Relict 尚缺独立旧版 |
| --- | --- |
| 植物与地表 | 蕨、睡莲、菌丝、蜘蛛网、海绵、完整雪块 |
| 建材 | 石台阶、圆石台阶、红砖台阶、红砖楼梯、铁栏杆、萤石、下界砖与围栏及楼梯、末地石、南瓜灯 |
| 羊毛与染料 | 16 色羊毛中已有旧橙色和旧蓝色，另外 14 色待补。墨囊、骨粉及早期染料主要使用原版物品 |
| 红石与运输 | 完整的普通与粘性活塞、拉杆、按钮、红石粉、中继器、发射器、音符盒、木压力板、活板门、三种铁轨、三种矿车 |
| 家具与功能 | 普通熔炉、工作台、书架、梯子、告示牌、床、铁门、附魔台、酿造台和炼药锅 |
| 装备与杂项 | 金工具、弓与普通箭、钓鱼竿、剪刀、指南针、钟、地图、画、鞍、空桶、水桶和牛奶桶 |
| 食物与收藏 | 苹果、蘑菇煲、蛋糕、曲奇、生鱼与熟鱼、南瓜籽与西瓜籽，另有 9 张原版唱片缺独立旧版 |

这里的「对应」指 Relict 有独立的对应物品。贴图、配方和行为的还原程度另算。

按栏位计，直接对应 **127 格**，近似 **7 格**，暂无独立对应 **131 格**。表里的 `—` 代表暂无独立 Relict 对应物品。

## 方块（1–113）

| 格子 | 编号:附加值 | 1.0 名称 | Relict 对应 |
| ---: | --- | --- | --- |
| 1 | `4:0` | Cobblestone | `relict:cobblestone` |
| 2 | `1:0` | Stone | `relict:stone` |
| 3 | `56:0` | Diamond Ore | `relict:diamond_ore` |
| 4 | `14:0` | Gold Ore | `relict:gold_ore` |
| 5 | `15:0` | Iron Ore | `relict:iron_ore` |
| 6 | `16:0` | Coal Ore | `relict:coal_ore` |
| 7 | `21:0` | Lapis Lazuli Ore | `relict:lapis_ore` |
| 8 | `73:0` | Redstone Ore | `relict:redstone_ore` |
| 9 | `98:0` | Stone Bricks (normal) | `relict:classic_stone_bricks` |
| 10 | `98:1` | Stone Bricks (mossy) | `relict:classic_mossy_stone_bricks` |
| 11 | `98:2` | Stone Bricks (cracked) | `relict:classic_cracked_stone_bricks` |
| 12 | `82:0` | Clay (block) | `relict:classic_clay` |
| 13 | `57:0` | Block of Diamond | `relict:classic_diamond_block` |
| 14 | `41:0` | Block of Gold | `relict:classic_gold_block` |
| 15 | `42:0` | Block of Iron | `relict:classic_iron_block` |
| 16 | `7:0` | Bedrock | — |
| 17 | `22:0` | Lapis Lazuli Block | `relict:classic_lapis_block` |
| 18 | `45:0` | Bricks | `relict:classic_bricks` |
| 19 | `48:0` | Moss Stone | `relict:mossy_cobblestone` |
| 20 | `44:0` | Stone Slab | — |
| 21 | `44:1` | Sandstone Slab | `relict:classic_sandstone_slab` |
| 22 | `44:2` | Wooden Slab | `relict:classic_oak_slab` |
| 23 | `44:3` | Cobblestone Slab | — |
| 24 | `44:4` | Bricks Slab | — |
| 25 | `44:5` | Stone Bricks Slab | `relict:classic_stone_brick_slab` |
| 26 | `49:0` | Obsidian | `relict:classic_obsidian` |
| 27 | `87:0` | Netherrack | `relict:old_netherrack` |
| 28 | `88:0` | Soul Sand | `relict:old_soul_sand` |
| 29 | `89:0` | Glowstone | — |
| 30 | `17:0` | Wood (oak) | `relict:oak_log` |
| 31 | `17:1` | Wood (spruce) | `relict:classic_spruce_log` |
| 32 | `17:2` | Wood (birch) | `relict:classic_birch_log` |
| 33 | `18:0` | Leaves (oak) | `relict:oak_leaves` |
| 34 | `18:1` | Leaves (spruce) | `relict:classic_spruce_leaves` |
| 35 | `18:2` | Leaves (birch) | `relict:classic_birch_leaves` |
| 36 | `3:0` | Dirt | `relict:dirt` |
| 37 | `2:0` | Grass Block | `relict:grass_block` |
| 38 | `12:0` | Sand | `relict:sand` |
| 39 | `24:0` | Sandstone | `relict:classic_sandstone` |
| 40 | `13:0` | Gravel | `relict:gravel` |
| 41 | `30:0` | Cobweb | — |
| 42 | `5:0` | Wooden Planks | `relict:oak_planks` |
| 43 | `6:0` | Sapling (oak) | `relict:oak_sapling` |
| 44 | `6:1` | Sapling (spruce) | `relict:classic_spruce_sapling` |
| 45 | `6:2` | Sapling (birch) | `relict:classic_birch_sapling` |
| 46 | `32:0` | Dead Bush | `relict:old_shrub` |
| 47 | `19:0` | Sponge | — |
| 48 | `79:0` | Ice | `relict:classic_ice` |
| 49 | `80:0` | Snow (block) | 近似，有雪层 `relict:classic_snow` |
| 50 | `37:0` | Flower | `relict:dandelion` |
| 51 | `38:0` | Rose | `relict:poppy` |
| 52 | `39:0` | Mushroom (brown) | `relict:classic_brown_mushroom` |
| 53 | `40:0` | Mushroom (red) | `relict:classic_red_mushroom` |
| 54 | `81:0` | Cactus | `relict:classic_cactus` |
| 55 | `103:0` | Melon | `relict:classic_melon` |
| 56 | `86:0` | Pumpkin | `relict:classic_pumpkin` |
| 57 | `91:0` | Jack 'o' Lantern | — |
| 58 | `106:0` | Vines | `relict:classic_vine` |
| 59 | `101:0` | Iron Bars | — |
| 60 | `102:0` | Glass Pane | `relict:old_glass_pane` |
| 61 | `112:0` | Nether Brick | — |
| 62 | `113:0` | Nether Brick Fence | — |
| 63 | `114:0` | Nether Brick Stairs | — |
| 64 | `121:0` | End Stone | — |
| 65 | `110:0` | Mycelium | — |
| 66 | `111:0` | Lily Pad | — |
| 67 | `31:1` | Grass (short grass) | `relict:short_grass` |
| 68 | `31:2` | Fern | — |
| 69 | `54:0` | Chest | `relict:classic_chest` |
| 70 | `58:0` | Crafting Table | — |
| 71 | `20:0` | Glass | `relict:glass` |
| 72 | `46:0` | TNT | `relict:classic_tnt` |
| 73 | `47:0` | Bookshelf | — |
| 74 | `35:0` | Wool | — |
| 75 | `35:1` | Orange Wool | `relict:classic_orange_wool` |
| 76 | `35:2` | Magenta Wool | — |
| 77 | `35:3` | Light Blue Wool | — |
| 78 | `35:4` | Yellow Wool | — |
| 79 | `35:5` | Lime Wool | — |
| 80 | `35:6` | Pink Wool | — |
| 81 | `35:7` | Gray Wool | — |
| 82 | `35:8` | Light Gray Wool | — |
| 83 | `35:9` | Cyan Wool | — |
| 84 | `35:10` | Purple Wool | — |
| 85 | `35:11` | Blue Wool | `relict:classic_blue_wool` |
| 86 | `35:12` | Brown Wool | — |
| 87 | `35:13` | Green Wool | — |
| 88 | `35:14` | Red Wool | — |
| 89 | `35:15` | Black Wool | — |
| 90 | `23:0` | Dispenser | — |
| 91 | `61:0` | Furnace | 近似，有点燃的熔炉展示遗物 |
| 92 | `25:0` | Note Block | — |
| 93 | `84:0` | Jukebox | `relict:classic_jukebox` |
| 94 | `29:0` | Sticky Piston | 近似，有活塞头和移动活塞展示遗物 |
| 95 | `33:0` | Piston | 近似，有活塞头和移动活塞展示遗物 |
| 96 | `85:0` | Fence | `relict:old_oak_fence` |
| 97 | `107:0` | Fence Gate | `relict:classic_oak_fence_gate` |
| 98 | `65:0` | Ladder | — |
| 99 | `66:0` | Rail | — |
| 100 | `27:0` | Powered Rail | — |
| 101 | `28:0` | Detector Rail | — |
| 102 | `50:0` | Torch | 近似，有 2013 年燃尽火把 |
| 103 | `53:0` | Wooden Stairs | `relict:oak_stairs` |
| 104 | `67:0` | Stone Stairs (cobblestone) | `relict:old_cobblestone_stairs` |
| 105 | `108:0` | Brick Stairs | — |
| 106 | `109:0` | Stone Brick Stairs | `relict:classic_stone_brick_stairs` |
| 107 | `69:0` | Lever | — |
| 108 | `70:0` | Pressure Plate (stone) | `relict:classic_stone_pressure_plate` |
| 109 | `72:0` | Pressure Plate (wood) | — |
| 110 | `76:0` | Redstone Torch | 近似，有熄灭的红石火把展示遗物 |
| 111 | `77:0` | Button | — |
| 112 | `96:0` | Trapdoor | — |
| 113 | `116:0` | Enchantment Table | — |

## 物品（114–265）

| 格子 | 编号:附加值 | 1.0 名称 | Relict 对应 |
| ---: | --- | --- | --- |
| 114 | `256:0` | Iron Shovel | `relict:iron_shovel` |
| 115 | `257:0` | Iron Pickaxe | `relict:iron_pickaxe` |
| 116 | `258:0` | Iron Axe | `relict:iron_axe` |
| 117 | `259:0` | Flint and Steel | — |
| 118 | `260:0` | Apple | — |
| 119 | `261:0` | Bow | — |
| 120 | `262:0` | Arrow | 近似，有爱之箭 `relict:love_arrow` |
| 121 | `263:0` | Coal | `relict:ancestral_coal` |
| 122 | `264:0` | Diamond | `relict:diamond` |
| 123 | `265:0` | Iron Ingot | `relict:iron_ingot` |
| 124 | `266:0` | Gold Ingot | `relict:gold_ingot` |
| 125 | `267:0` | Iron Sword | `relict:iron_sword` |
| 126 | `268:0` | Wooden Sword | `relict:wooden_sword` |
| 127 | `269:0` | Wooden Shovel | `relict:wooden_shovel` |
| 128 | `270:0` | Wooden Pickaxe | `relict:wooden_pickaxe` |
| 129 | `271:0` | Wooden Axe | `relict:wooden_axe` |
| 130 | `272:0` | Stone Sword | `relict:stone_sword` |
| 131 | `273:0` | Stone Shovel | `relict:stone_shovel` |
| 132 | `274:0` | Stone Pickaxe | `relict:stone_pickaxe` |
| 133 | `275:0` | Stone Axe | `relict:stone_axe` |
| 134 | `276:0` | Diamond Sword | `relict:diamond_sword` |
| 135 | `277:0` | Diamond Shovel | `relict:diamond_shovel` |
| 136 | `278:0` | Diamond Pickaxe | `relict:diamond_pickaxe` |
| 137 | `279:0` | Diamond Axe | `relict:diamond_axe` |
| 138 | `280:0` | Stick | — |
| 139 | `281:0` | Bowl | — |
| 140 | `282:0` | Mushroom Stew | — |
| 141 | `283:0` | Golden Sword | — |
| 142 | `284:0` | Golden Shovel | — |
| 143 | `285:0` | Golden Pickaxe | — |
| 144 | `286:0` | Golden Axe | — |
| 145 | `287:0` | String | — |
| 146 | `288:0` | Feather | — |
| 147 | `289:0` | Gunpowder | — |
| 148 | `290:0` | Wooden Hoe | `relict:wooden_hoe` |
| 149 | `291:0` | Stone Hoe | `relict:stone_hoe` |
| 150 | `292:0` | Iron Hoe | `relict:iron_hoe` |
| 151 | `293:0` | Diamond Hoe | `relict:diamond_hoe` |
| 152 | `294:0` | Golden Hoe | — |
| 153 | `295:0` | Seeds | `relict:wheat_seeds` |
| 154 | `296:0` | Wheat | `relict:wheat` |
| 155 | `297:0` | Bread | `relict:bread` |
| 156 | `298:0` | Leather Cap | `relict:classic_leather_helmet` |
| 157 | `299:0` | Leather Tunic | `relict:classic_leather_chestplate` |
| 158 | `300:0` | Leather Pants | `relict:classic_leather_leggings` |
| 159 | `301:0` | Leather Boots | `relict:classic_leather_boots` |
| 160 | `302:0` | Chain Helmet | `relict:classic_chainmail_helmet` |
| 161 | `303:0` | Chain Chestplate | `relict:classic_chainmail_chestplate` |
| 162 | `304:0` | Chain Leggings | `relict:classic_chainmail_leggings` |
| 163 | `305:0` | Chain Boots | `relict:classic_chainmail_boots` |
| 164 | `306:0` | Iron Helmet | `relict:classic_iron_helmet` |
| 165 | `307:0` | Iron Chestplate | `relict:classic_iron_chestplate` |
| 166 | `308:0` | Iron Leggings | `relict:classic_iron_leggings` |
| 167 | `309:0` | Iron Boots | `relict:classic_iron_boots` |
| 168 | `310:0` | Diamond Helmet | `relict:classic_diamond_helmet` |
| 169 | `311:0` | Diamond Chestplate | `relict:classic_diamond_chestplate` |
| 170 | `312:0` | Diamond Leggings | `relict:classic_diamond_leggings` |
| 171 | `313:0` | Diamond Boots | `relict:classic_diamond_boots` |
| 172 | `314:0` | Golden Helmet | `relict:classic_gold_helmet` |
| 173 | `315:0` | Golden Chestplate | `relict:classic_gold_chestplate` |
| 174 | `316:0` | Golden Leggings | `relict:classic_gold_leggings` |
| 175 | `317:0` | Golden boots | `relict:classic_gold_boots` |
| 176 | `318:0` | Flint | — |
| 177 | `319:0` | Raw Porkchop | `relict:classic_porkchop` |
| 178 | `320:0` | Cooked Porkchop | `relict:classic_cooked_porkchop` |
| 179 | `321:0` | Painting | — |
| 180 | `322:0` | Golden Apple | `relict:golden_apple` |
| 181 | `323:0` | Sign | — |
| 182 | `324:0` | Wooden Door | `relict:old_oak_door` |
| 183 | `325:0` | Bucket | — |
| 184 | `326:0` | Water Bucket | — |
| 185 | `327:0` | Lava bucket | `relict:classic_lava_bucket` |
| 186 | `328:0` | Minecart | — |
| 187 | `329:0` | Saddle | — |
| 188 | `330:0` | Iron Door | — |
| 189 | `331:0` | Redstone | — |
| 190 | `332:0` | Snowball | — |
| 191 | `333:0` | Boat | `relict:classic_boat` |
| 192 | `334:0` | Leather | — |
| 193 | `335:0` | Milk | — |
| 194 | `336:0` | Brick | `relict:classic_brick` |
| 195 | `337:0` | Clay (ball) | `relict:classic_clay_ball` |
| 196 | `338:0` | Sugar Canes | `relict:classic_sugar_cane` |
| 197 | `339:0` | Paper | — |
| 198 | `340:0` | Book | — |
| 199 | `341:0` | Slimeball | — |
| 200 | `342:0` | Minecart with Chest | — |
| 201 | `343:0` | Minecart with Furnace | — |
| 202 | `344:0` | Egg | — |
| 203 | `345:0` | Compass | — |
| 204 | `346:0` | Fishing Rod | — |
| 205 | `347:0` | Clock | — |
| 206 | `348:0` | Glowstone Dust | — |
| 207 | `349:0` | Raw Fish | — |
| 208 | `350:0` | Cooked Fish | — |
| 209 | `351:0` | Ink Sac | — |
| 210 | `352:0` | Bone | — |
| 211 | `353:0` | Sugar | — |
| 212 | `354:0` | Cake | — |
| 213 | `355:0` | Bed | — |
| 214 | `356:0` | Redstone Repeater | — |
| 215 | `357:0` | Cookie | — |
| 216 | `358:0` | Map | — |
| 217 | `359:0` | Shears | — |
| 218 | `360:0` | Melon | `relict:classic_melon_slice` |
| 219 | `361:0` | Pumpkin Seeds | — |
| 220 | `362:0` | Melon Seeds | — |
| 221 | `363:0` | Raw Beef | `relict:classic_beef` |
| 222 | `364:0` | Steak | `relict:classic_cooked_beef` |
| 223 | `365:0` | Raw Chicken | `relict:classic_chicken` |
| 224 | `366:0` | Cooked Chicken | `relict:classic_cooked_chicken` |
| 225 | `367:0` | Rotten Flesh | `relict:classic_rotten_flesh` |
| 226 | `368:0` | Ender Pearl | — |
| 227 | `369:0` | Blaze Rod | — |
| 228 | `370:0` | Ghast Tear | — |
| 229 | `371:0` | Gold Nugget | — |
| 230 | `372:0` | Nether Wart | — |
| 231 | `374:0` | Glass Bottle | — |
| 232 | `375:0` | Spider Eye | — |
| 233 | `376:0` | Fermented Spider Eye | — |
| 234 | `377:0` | Blaze Powder | — |
| 235 | `378:0` | Magma Cream | — |
| 236 | `379:0` | Brewing Stand | — |
| 237 | `380:0` | Cauldron | — |
| 238 | `381:0` | Eye of Ender | — |
| 239 | `382:0` | Glistering Melon | — |
| 240 | `2256:0` | Music Disc (13) | `relict:classic_music_disc_13` |
| 241 | `2257:0` | Music Disc (cat) | `relict:classic_music_disc_cat` |
| 242 | `2258:0` | Music Disc (blocks) | — |
| 243 | `2259:0` | Music Disc (chirp) | — |
| 244 | `2260:0` | Music Disc (far) | — |
| 245 | `2261:0` | Music Disc (mall) | — |
| 246 | `2262:0` | Music Disc (mellohi) | — |
| 247 | `2263:0` | Music Disc (stal) | — |
| 248 | `2264:0` | Music Disc (strad) | — |
| 249 | `2265:0` | Music Disc (ward) | — |
| 250 | `2266:0` | Music Disc (11) | — |
| 251 | `351:1` | Rose Red | — |
| 252 | `351:2` | Cactus Green | — |
| 253 | `351:3` | Cocoa Beans | — |
| 254 | `351:4` | Lapis Lazuli | — |
| 255 | `351:5` | Purple Dye | — |
| 256 | `351:6` | Cyan Dye | — |
| 257 | `351:7` | Light Gray Dye | — |
| 258 | `351:8` | Gray Dye | — |
| 259 | `351:9` | Pink Dye | — |
| 260 | `351:10` | Lime Dye | — |
| 261 | `351:11` | Dandelion Yellow | — |
| 262 | `351:12` | Light Blue Dye | — |
| 263 | `351:13` | Magenta Dye | — |
| 264 | `351:14` | Orange Dye | — |
| 265 | `351:15` | Bone Meal | — |
