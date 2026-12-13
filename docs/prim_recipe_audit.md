# PRIM 无静态配方物品盘点

检查实际注册的 `relict` 物品 150 项；其中 61 项有本工程静态配方输出，89 项没有。

范围：工程 `src/main/resources/data/*/recipe` 中静态 JSON 的输出，以及 `loot_table` 中对 ID 的直接引用。
注意：无配方不等于无法生存获得；挖掘、自然生成、实体行为、交易、其他模组配方和代码动态奖励不一定能从静态引用判断。
方块自身掉落表只证明方块被破坏时可能掉落，**不证明这个方块在生存中可获得**。刷怪蛋通常是创造测试物品。
附魔、染色、特殊配方等无显式 result 的机制及运行时数据包未包含在内。物品使用注册 ID，不按名称合并。

## 代码补充核查

- 照片残片：遗矿精灵的互动奖励由 Java 代码发放，因此没有静态战利品引用不代表无法获取。
- 黯淡灵尘：遗矿精灵死亡掉落由 Java 代码实现。
- PE 相机：旧世界地牢箱子新增 15% 独立概率；破坏已放置的相机可返还物品。
- 红宝石：旧世界新生成的红宝石矿石普通挖掘掉落红宝石，支持精准采集和时运。
- PRIM 刷怪笼：当前方块战利品表为空，不能把它当成可挖取掉落。
- PRIM 砖块、发光黑曜石等可能是有意不设配方的历史内容；本报告不自动改变设计。

## 刷怪蛋（18）

- PRIM洞穴蜘蛛刷怪蛋（`relict:classic_cave_spider_spawn_egg`）
- PRIM蜘蛛刷怪蛋（`relict:classic_spider_spawn_egg`）
- Herobrine 刷怪蛋（`relict:herobrine_spawn_egg`）
- 人形生物刷怪蛋（`relict:human_spawn_egg`）
- 冰术师刷怪蛋（`relict:iceologer_spawn_egg`）
- 猪人刷怪蛋（`relict:living_pigman_spawn_egg`）
- 遗矿精灵刷怪蛋（`relict:mine_sprite_spawn_egg`）
- 哞花刷怪蛋（`relict:moobloom_spawn_egg`）
- PRIM鸡刷怪蛋（`relict:old_chicken_spawn_egg`）
- PRIM牛刷怪蛋（`relict:old_cow_spawn_egg`）
- PRIM猪刷怪蛋（`relict:old_pig_spawn_egg`）
- PRIM羊刷怪蛋（`relict:old_sheep_spawn_egg`）
- PRIM骷髅刷怪蛋（`relict:old_skeleton_spawn_egg`）
- 僵尸猪人刷怪蛋（`relict:old_zombie_pigman_spawn_egg`）
- PRIM僵尸刷怪蛋（`relict:old_zombie_spawn_egg`）
- 红龙刷怪蛋（`relict:red_dragon_spawn_egg`）
- 村庄守卫刷怪蛋（`relict:village_guard_spawn_egg`）
- 野火刷怪蛋（`relict:wildfire_spawn_egg`）

## 存在方块战利品引用（54）

- PRIM煤炭（`relict:ancestral_coal`）；引用：`relict/loot_table/blocks/coal_ore.json`、`relict/loot_table/chests/old_mineshaft.json`、`relict/loot_table/chests/old_stronghold_crossing.json`
- PRIM胡萝卜（`relict:carrot`）；引用：`relict/loot_table/blocks/carrots.json`、`relict/loot_table/chests/old_village_blacksmith.json`、`relict/loot_table/entities/old_zombie.json`
- PRIM白桦树叶（`relict:classic_birch_leaves`）；引用：`relict/loot_table/blocks/classic_birch_leaves.json`
- PRIM白桦原木（`relict:classic_birch_log`）；引用：`relict/loot_table/blocks/classic_birch_log.json`
- PRIM白桦树苗（`relict:classic_birch_sapling`）；引用：`relict/loot_table/blocks/classic_birch_leaves.json`、`relict/loot_table/blocks/classic_birch_sapling.json`
- PRIM蓝色羊毛（`relict:classic_blue_wool`）；引用：`relict/loot_table/blocks/classic_blue_wool.json`
- PRIM砖块（`relict:classic_bricks`）；引用：`relict/loot_table/blocks/classic_bricks.json`、`relict/loot_table/chests/indev_blocks.json`
- PRIM仙人掌（`relict:classic_cactus`）；引用：`relict/loot_table/blocks/classic_cactus.json`
- PRIM雕纹砂岩（`relict:classic_chiseled_sandstone`）；引用：`relict/loot_table/blocks/classic_chiseled_sandstone.json`
- PRIM裂纹石砖（`relict:classic_cracked_stone_bricks`）；引用：`relict/loot_table/blocks/classic_cracked_stone_bricks.json`
- PRIM切制砂岩（`relict:classic_cut_sandstone`）；引用：`relict/loot_table/blocks/classic_cut_sandstone.json`
- PRIM冰（`relict:classic_ice`）；引用：`relict/loot_table/blocks/classic_ice.json`
- PRIM西瓜片（`relict:classic_melon_slice`）；引用：`relict/loot_table/blocks/classic_melon.json`
- PRIM苔石砖（`relict:classic_mossy_stone_bricks`）；引用：`relict/loot_table/blocks/classic_mossy_stone_bricks.json`
- PRIM黑曜石（`relict:classic_obsidian`）；引用：`relict/loot_table/blocks/classic_obsidian.json`
- PRIM橙色羊毛（`relict:classic_orange_wool`）；引用：`relict/loot_table/blocks/classic_orange_wool.json`
- PRIM南瓜（`relict:classic_pumpkin`）；引用：`relict/loot_table/blocks/classic_pumpkin.json`
- PRIM砂岩楼梯（`relict:classic_sandstone_stairs`）；引用：`relict/loot_table/blocks/classic_sandstone_stairs.json`
- PRIM雪（`relict:classic_snow`）；引用：`relict/loot_table/blocks/classic_snow.json`
- PRIM石质压力板（`relict:classic_stone_pressure_plate`）；引用：`relict/loot_table/blocks/classic_stone_pressure_plate.json`
- PRIM甘蔗（`relict:classic_sugar_cane`）；引用：`relict/loot_table/blocks/classic_sugar_cane.json`
- PRIMTNT（`relict:classic_tnt`）；引用：`relict/loot_table/blocks/classic_tnt.json`
- PRIM藤蔓（`relict:classic_vine`）；引用：`relict/loot_table/blocks/classic_vine.json`
- PRIM煤矿石（`relict:coal_ore`）；引用：`relict/loot_table/blocks/coal_ore.json`、`relict/loot_table/chests/indev_blocks.json`
- PRIM圆石（`relict:cobblestone`）；引用：`relict/loot_table/blocks/cobblestone.json`、`relict/loot_table/blocks/stone.json`、`relict/loot_table/chests/indev_blocks.json`
- 青色玫瑰（`relict:cyan_rose`）；引用：`relict/loot_table/blocks/cyan_rose.json`、`relict/loot_table/blocks/potted_cyan_rose.json`
- PRIM蒲公英（`relict:dandelion`）；引用：`relict/loot_table/blocks/dandelion.json`、`relict/loot_table/chests/indev_blocks.json`
- PRIM钻石矿石（`relict:diamond_ore`）；引用：`relict/loot_table/blocks/diamond_ore.json`
- PRIM泥土（`relict:dirt`）；引用：`relict/loot_table/blocks/dirt.json`、`relict/loot_table/blocks/farmland.json`、`relict/loot_table/blocks/grass_block.json`
- PRIM金矿石（`relict:gold_ore`）；引用：`relict/loot_table/blocks/gold_ore.json`、`relict/loot_table/chests/indev_blocks.json`
- PRIM草方块（`relict:grass_block`）；引用：`relict/loot_table/blocks/grass_block.json`、`relict/loot_table/chests/indev_blocks.json`
- PRIM沙砾（`relict:gravel`）；引用：`relict/loot_table/blocks/gravel.json`、`relict/loot_table/chests/indev_blocks.json`
- PRIM铁矿石（`relict:iron_ore`）；引用：`relict/loot_table/blocks/iron_ore.json`、`relict/loot_table/chests/indev_blocks.json`
- PRIM青金石矿石（`relict:lapis_ore`）；引用：`relict/loot_table/blocks/lapis_ore.json`
- PRIM苔石（`relict:mossy_cobblestone`）；引用：`relict/loot_table/blocks/mossy_cobblestone.json`、`relict/loot_table/chests/indev_blocks.json`
- PRIM橡树树叶（`relict:oak_leaves`）；引用：`relict/loot_table/blocks/oak_leaves.json`、`relict/loot_table/chests/indev_blocks.json`
- PRIM橡木原木（`relict:oak_log`）；引用：`relict/loot_table/blocks/oak_log.json`、`relict/loot_table/chests/indev_blocks.json`
- PRIM橡树树苗（`relict:oak_sapling`）；引用：`relict/loot_table/blocks/oak_leaves.json`、`relict/loot_table/blocks/oak_sapling.json`、`relict/loot_table/chests/indev_blocks.json`
- PRIM圆石楼梯（`relict:old_cobblestone_stairs`）；引用：`relict/loot_table/blocks/old_cobblestone_stairs.json`
- PRIM玻璃板（`relict:old_glass_pane`）；引用：`relict/loot_table/blocks/old_glass_pane.json`
- PRIM下界岩（`relict:old_netherrack`）；引用：`relict/loot_table/blocks/old_netherrack.json`
- PRIM橡木门（`relict:old_oak_door`）；引用：`relict/loot_table/blocks/old_oak_door.json`
- PRIM橡木栅栏（`relict:old_oak_fence`）；引用：`relict/loot_table/blocks/old_oak_fence.json`
- 玫瑰（`relict:poppy`）；引用：`relict/loot_table/blocks/poppy.json`、`relict/loot_table/chests/indev_blocks.json`
- PRIM马铃薯（`relict:potato`）；引用：`relict/loot_table/blocks/potatoes.json`、`relict/loot_table/chests/old_village_blacksmith.json`、`relict/loot_table/entities/old_zombie.json`
- PRIM红石矿石（`relict:redstone_ore`）；引用：`relict/loot_table/blocks/redstone_ore.json`
- 红宝石（`relict:ruby`）；引用：`relict/loot_table/blocks/ruby_ore.json`
- 红宝石矿石（`relict:ruby_ore`）；引用：`relict/loot_table/blocks/ruby_ore.json`
- PRIM沙子（`relict:sand`）；引用：`relict/loot_table/blocks/sand.json`、`relict/loot_table/chests/indev_blocks.json`
- PRIM草丛（`relict:short_grass`）；引用：`relict/loot_table/blocks/short_grass.json`
- PRIM石头（`relict:stone`）；引用：`relict/loot_table/blocks/stone.json`、`relict/loot_table/chests/indev_blocks.json`
- 更新方块（`relict:update_block`）；引用：`relict/loot_table/blocks/update_block.json`
- PRIM小麦（`relict:wheat`）；引用：`relict/loot_table/blocks/wheat.json`、`relict/loot_table/chests/old_dungeon.json`
- PRIM小麦种子（`relict:wheat_seeds`）；引用：`relict/loot_table/blocks/short_grass.json`、`relict/loot_table/blocks/wheat.json`、`relict/loot_table/chests/old_house_supplies.json`、`relict/loot_table/chests/old_village_blacksmith.json`

## 存在非方块战利品引用（7）

- PRIM生牛肉（`relict:classic_beef`）；引用：`relict/loot_table/entities/moobloom.json`、`relict/loot_table/entities/old_cow.json`
- PRIM生鸡肉（`relict:classic_chicken`）；引用：`relict/loot_table/entities/old_chicken.json`
- PRIM音乐唱片（`relict:classic_music_disc_13`）；引用：`relict/loot_table/chests/old_dungeon.json`
- PRIM音乐唱片（`relict:classic_music_disc_cat`）；引用：`relict/loot_table/chests/old_dungeon.json`
- PRIM生猪肉（`relict:classic_porkchop`）；引用：`relict/loot_table/entities/old_pig.json`
- PRIM腐肉（`relict:classic_rotten_flesh`）；引用：`relict/loot_table/chests/old_desert_temple.json`、`relict/loot_table/entities/old_zombie.json`
- PE 相机（`relict:pe_camera`）；引用：`relict/loot_table/chests/old_dungeon.json`

## 未发现静态战利品引用（10）

- PRIM锁链靴子（`relict:classic_chainmail_boots`）
- PRIM锁链胸甲（`relict:classic_chainmail_chestplate`）
- PRIM锁链头盔（`relict:classic_chainmail_helmet`）
- PRIM锁链护腿（`relict:classic_chainmail_leggings`）
- PRIM岩浆桶（`relict:classic_lava_bucket`）
- PRIM刷怪笼（`relict:classic_spawner`）
- 黯淡灵尘（`relict:faded_spirit_dust`）
- PRIM耕地（`relict:farmland`）
- 发光黑曜石（`relict:glowing_obsidian`）
- 照片残片（`relict:photograph_fragment`）
