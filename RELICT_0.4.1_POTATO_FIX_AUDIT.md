# Relict 0.4.1 毒马铃薯地区更新审计

基于 0.4.0 地面地区。Minecraft 1.21.1，NeoForge 21.1.219，Java 21。原版依据为本地官方 `24w14potato.jar`，SHA-256 `0eac7b2f40c4be96315f49ba20f659776664713af463b9419e30b56deb62bedc`。 [功能清单](RELICT_POTATO_CONTENT_AUDIT.md)

- [发布 JAR](build/libs/relict-0.4.1.jar) · 2,088,063 字节 · SHA-256 `189f224ae786f924bb6d19a17f5c5c1c14a9e719cc3e204e8942f59be24e27a6`
- [本地历史资源包](research/historical_assets/PRIM-Historical-Local.zip) · 663,535 字节 · SHA-256 `cf62544672f73e3742a2dd13d8e306bc4bfc8a7002e463d25b8603f86e3357bd`

## 普通生物、生成和同步

`relict:potato_appearance` 是 NeoForge 的布尔实体附件。只保存为真时的标记。实体首次被客户端跟踪时同步布尔值，变化通过附件的布尔包同步。实体越过群系边界仍保留出生时的外观。渲染通过原版渲染器替换贴图引用，并在资源重载时建立贴图索引。

旧世界马铃薯群系自然刷怪、区块生成、结构生成、持蛋生成及出生会应用标记。马铃薯村庄居民和角斗场允许的普通召唤物显式标记。普通区域的相同原版生物及直接 `/summon` 默认沿用原外观。没有增加普通变种实体注册。旧 `relict:potato_villager` 和刷怪蛋是兼容别名，指向 `minecraft:villager` 和原版村民刷怪蛋。旧存档村民读取时保留马铃薯标记。

| 原版实体 | 来自快照的纹理及处理 |
| --- | --- |
| `minecraft:armadillo` | `armadillo_potato.png`。沿用原版蜷缩、伸展模型 |
| `minecraft:bee` | 普通、愤怒、带花蜜和两者兼有四套底图，原版动画及状态继续参与选择 |
| `minecraft:bogged` | 快照与骷髅共用 `skeleton_potato.png`，保留蘑菇叠加层 |
| `minecraft:chicken` | `chicken_potato.png` |
| `minecraft:cow` | `cow/cow_potato.png` |
| `minecraft:creeper` | 马铃薯底图和原版充能层 |
| `minecraft:enderman` | 马铃薯底图，保留眼睛层和手持方块 |
| `minecraft:giant` | 快照共用的 `zombie/zombie_potato.png`，第十波为原版巨人 |
| `minecraft:husk` | `zombie/husk_potato.png` |
| `minecraft:pig` | `pig/pig_potato.png`，保留鞍层。快照受惊和跟随时的 hwat 外观暂未移植 |
| `minecraft:sheep` | 历史底图和羊毛图，沿用染色、彩虹及已剪毛判断 |
| `minecraft:skeleton` | `skeleton/skeleton_potato.png` |
| `minecraft:spider` | 马铃薯底图叠原版眼睛 |
| `minecraft:stray` | 共用历史骷髅底图，保留流浪者服装层 |
| `minecraft:villager` | 历史身体、地区贴图、对应职业服装，保留原版职业系统和等级徽记绘制 |

历史皮肤由本地资源包提供。缺少本地资源的客户端会回退到原版皮肤。独立 JAR 内含兼容图标，原始 PNG 留在本地包。静态核对了 32 张 64×32 或 64×64 的身体及图层 PNG，均与快照逐字节一致。 [历史资源文件清单](research/historical_assets/asset-ledger.json)

五份群系 JSON 使用快照刷怪表中的权重和组量，特殊名称适配为 Relict 注册。田野与植物园保留猪、牛、羊、鸡和常规夜间敌对生物，植物园另有马、驴、兔、狼。腐败区保留猫、较高的女巫权重和幻翼表项。荒地有犰狳和尸壳。废土采用史莱姆、凋灵骷髅和毒鳍；原版巨人只用于历史波次。亮度与基础类型继续通过 1.21.1 的刷怪条件。薯蝠群量为 8–16，毒马铃薯僵尸为 1–4，毒鳍为 1–4。Boss 其他九波类型、护盾和奖励保持原有路径。

## 居民与交易

快照交易工厂 `clp$*` 的购买货币为琥珀宝石，村民收购时支付毒马铃薯。Relict 在获取现有报价时，把有标记的原版村民的绿宝石价格换成琥珀，绿宝石结果换成毒马铃薯。1.21.1 的职业、随机报价、物品数量、第二输入、经验、需求、价格调整和补货继续走原版流程。普通村民使用原报价。中英文物品名及制箭台提示随包加载，界面沿用原版已有的职业和等级翻译。

当前逐职业价表沿用 1.21.1 基线。快照版本特有的个别报价、村民服装的帽子元数据差异和交易界面的客户端验收仍待确认。

## 地层、矿石和晶洞

在原有 SURFACE 阶段，从地表下第四格开始，把区域中已有的旧石替换为 Potone，边界按区域强度逐渐缩短 Potone 柱深。基岩、空气、水和其他非石头材料保留。旧洞穴仍按旧算法开凿，Potone 在洞穴输入中按原石材处理。六矿种是铜、铁、金、红石、青金石和钻石。树脂矿、毒马铃薯矿、Taterstone 与 Gravtater 也使用独立矿脉。没有历史 Potone 煤矿。原版的深层毒马铃薯矿未注册到此旧世界地层。

晶洞使用快照原来的大小、裂口、圆石、花岗岩、马铃薯土与毒马铃薯块，候选为 Y=6–30，平均每 18 区块一次尝试。1.21.1 的晶洞编解码器要求附着物列表非空，配置以空气占位且附着物概率为零。四种既有马铃薯结构保存各自 ID，矿井的结构阶段晚于晶洞，重新放置矿道、轨道、刷怪笼和宝箱。

## 生存路线与文件

从田野和村庄收获作物，拿薯皮与木材，进入地下开采 Potone 矿物和树脂。持羽毛在地区内的制箭台逐级提纯树脂后，可用琥珀与村民交易。矿井和废弃传送门补给探索道具，毒马铃薯可制作马铃薯之眼并定位角斗场。各物品的实际用途和延后项目见功能清单。

- 游戏代码在 `potato/` 的 `PotatoAppearance`、`PotatoAdventure`、`PotatoMaterials`、`PotatoMobs`、`PotatoPeeler`、`PotatoResin`、`PotatoVillagerTrades`、`ArenaAnchor`、`MegaSpud`，以及 `OldCrops.java`、`OldWorldChunkGenerator.java`、`PotatoIslandBlocks.java`、`RelictMod.java`。
- 客户端是 `PotatoAdventureRenderers.java`、`PotatoAppearanceTextures.java` 及 `PotatoBodyTextureMixin`、`PotatoSheepFurMixin`、`PotatoVillagerLayersMixin`。村民兼容使用 `PotatoVillagerMigrationMixin`、`PotatoVillagerOffersMixin`。两类 mixin 由 `relict.additions.mixins.json` 接入。
- `generate_potato_041_resources.py` 生成具体注册 ID 对应的模型、方块状态、掉落、配方、工具和木材标签、两种语言和腔体／矿脉数据。 `prepare_april_historical_pack.py` 复用快照资源。普通村民的旧马铃薯刷怪蛋模型移除。版本配置位于 `gradle.properties`。
- 测试改动在 `Potato041GameTest.java`、`Prim040GameTest.java`、`PrimFixGameTest.java`、测试专用 `flat.json` 和 `build.gradle`。普通发布构建不装入这些 GameTest 资源和类。

## 验收边界

按本轮指示，验收在命令行和无界面的 GameTest 服务器进行。客户端皮肤与层级画面、交易 GUI、实拍地下剖面、多客户端网络和完整白天夜间刷怪统计未验收。原快照的完整制箭台界面、杂质及随机处理规格、切片／油炸／炼油／复杂电力没有列作完成项。

发布构建 `gradlew.bat --offline build` 成功。JAR 校验通过，旧要塞、经典丛林神庙、Infdev 金字塔、角斗场和矿井的结构定义与 0.4.0 发布包逐字节一致。所有新增或变更的模型、方块状态及纹理引用通过静态检查。测试预设和历史本地图像不在发布包中。 [发布构建日志](build/tmp/relict041-release-build.log)

`gradlew.bat --offline -PprimJungleGameTest runJungleTest` 最终通过全部 **56 项**。新增测试覆盖 15 种原版实体的外观保存、旧村民迁移、原版与地区交易的隔离、成交消耗、补货、交易重载、削皮产物和天然地下资源。六个固定种子覆盖各自五个群系，测试了地层、基岩、洞穴生成及普通区块对照。同一测试还使用真实 Old World 区块运行晶洞特征，核对其四种材料，并验证末级树脂变成琥珀、羽毛保留。旧红石虫夹具在全新目录遇到实体区块加载时序差异，最终在默认 GameTest 目录通过，未修改红石虫生产逻辑。 [GameTest 日志](build/tmp/relict041-tests-verification.log)

种子 0 的实际新区块 `[282, -120]` 在 Y=5–63 扫得 Potone 12,222 块、Potone 铁矿 60 块、树脂矿 79 块。此前另一实际区块 `[-124, -132]` 也生成这两种矿。晶洞材料测试直接调用已注册特征，未做大范围天然晶洞频率统计。地区生成与结构选址统计来自六种子的旧世界采样测试，长时间服务端性能还需单独测量。
<details>
<summary>逐文件资源差分</summary>

相对 0.4.0 发布 JAR。

```text
新增 src/main/resources/assets/relict/blockstates/amber_block.json
新增 src/main/resources/assets/relict/blockstates/baked_potato_brick_slab.json
新增 src/main/resources/assets/relict/blockstates/baked_potato_brick_stairs.json
新增 src/main/resources/assets/relict/blockstates/baked_potato_brick_wall.json
新增 src/main/resources/assets/relict/blockstates/black_potato_peels_block.json
新增 src/main/resources/assets/relict/blockstates/blue_potato_peels_block.json
新增 src/main/resources/assets/relict/blockstates/brown_potato_peels_block.json
新增 src/main/resources/assets/relict/blockstates/charred_baked_potato_brick_slab.json
新增 src/main/resources/assets/relict/blockstates/charred_baked_potato_brick_stairs.json
新增 src/main/resources/assets/relict/blockstates/charred_baked_potato_brick_wall.json
新增 src/main/resources/assets/relict/blockstates/corrupted_potato_peels_block.json
新增 src/main/resources/assets/relict/blockstates/cyan_potato_peels_block.json
新增 src/main/resources/assets/relict/blockstates/light_blue_potato_peels_block.json
新增 src/main/resources/assets/relict/blockstates/light_gray_potato_peels_block.json
新增 src/main/resources/assets/relict/blockstates/magenta_potato_peels_block.json
新增 src/main/resources/assets/relict/blockstates/orange_potato_peels_block.json
新增 src/main/resources/assets/relict/blockstates/pink_potato_peels_block.json
新增 src/main/resources/assets/relict/blockstates/poisonous_potato_block.json
新增 src/main/resources/assets/relict/blockstates/poisonous_potato_ore.json
新增 src/main/resources/assets/relict/blockstates/potato_fence.json
新增 src/main/resources/assets/relict/blockstates/potato_peels_block.json
新增 src/main/resources/assets/relict/blockstates/potato_slab.json
新增 src/main/resources/assets/relict/blockstates/potone_copper_ore.json
新增 src/main/resources/assets/relict/blockstates/potone_diamond_ore.json
新增 src/main/resources/assets/relict/blockstates/potone_gold_ore.json
新增 src/main/resources/assets/relict/blockstates/potone_iron_ore.json
新增 src/main/resources/assets/relict/blockstates/potone_lapis_ore.json
新增 src/main/resources/assets/relict/blockstates/potone_redstone_ore.json
新增 src/main/resources/assets/relict/blockstates/potone_slab.json
新增 src/main/resources/assets/relict/blockstates/potone_stairs.json
新增 src/main/resources/assets/relict/blockstates/potone_wall.json
新增 src/main/resources/assets/relict/blockstates/purple_potato_peels_block.json
新增 src/main/resources/assets/relict/blockstates/red_potato_peels_block.json
新增 src/main/resources/assets/relict/blockstates/resin_ore.json
新增 src/main/resources/assets/relict/blockstates/taterstone_slab.json
新增 src/main/resources/assets/relict/blockstates/taterstone_stairs.json
新增 src/main/resources/assets/relict/blockstates/taterstone_wall.json
新增 src/main/resources/assets/relict/blockstates/yellow_potato_peels_block.json
修改 src/main/resources/assets/relict/lang/en_us.json
修改 src/main/resources/assets/relict/lang/zh_cn.json
新增 src/main/resources/assets/relict/models/block/amber_block.json
新增 src/main/resources/assets/relict/models/block/baked_potato_brick_slab.json
新增 src/main/resources/assets/relict/models/block/baked_potato_brick_slab_top.json
新增 src/main/resources/assets/relict/models/block/baked_potato_brick_stairs.json
新增 src/main/resources/assets/relict/models/block/baked_potato_brick_stairs_inner.json
新增 src/main/resources/assets/relict/models/block/baked_potato_brick_stairs_outer.json
新增 src/main/resources/assets/relict/models/block/baked_potato_brick_wall_inventory.json
新增 src/main/resources/assets/relict/models/block/baked_potato_brick_wall_post.json
新增 src/main/resources/assets/relict/models/block/baked_potato_brick_wall_side.json
新增 src/main/resources/assets/relict/models/block/baked_potato_brick_wall_side_tall.json
新增 src/main/resources/assets/relict/models/block/black_potato_peels_block.json
新增 src/main/resources/assets/relict/models/block/blue_potato_peels_block.json
新增 src/main/resources/assets/relict/models/block/brown_potato_peels_block.json
新增 src/main/resources/assets/relict/models/block/charred_baked_potato_brick_slab.json
新增 src/main/resources/assets/relict/models/block/charred_baked_potato_brick_slab_top.json
新增 src/main/resources/assets/relict/models/block/charred_baked_potato_brick_stairs.json
新增 src/main/resources/assets/relict/models/block/charred_baked_potato_brick_stairs_inner.json
新增 src/main/resources/assets/relict/models/block/charred_baked_potato_brick_stairs_outer.json
新增 src/main/resources/assets/relict/models/block/charred_baked_potato_brick_wall_inventory.json
新增 src/main/resources/assets/relict/models/block/charred_baked_potato_brick_wall_post.json
新增 src/main/resources/assets/relict/models/block/charred_baked_potato_brick_wall_side.json
新增 src/main/resources/assets/relict/models/block/charred_baked_potato_brick_wall_side_tall.json
新增 src/main/resources/assets/relict/models/block/corrupted_potato_peels_block.json
新增 src/main/resources/assets/relict/models/block/cyan_potato_peels_block.json
新增 src/main/resources/assets/relict/models/block/light_blue_potato_peels_block.json
新增 src/main/resources/assets/relict/models/block/light_gray_potato_peels_block.json
新增 src/main/resources/assets/relict/models/block/magenta_potato_peels_block.json
新增 src/main/resources/assets/relict/models/block/orange_potato_peels_block.json
新增 src/main/resources/assets/relict/models/block/pink_potato_peels_block.json
新增 src/main/resources/assets/relict/models/block/poisonous_potato_block.json
新增 src/main/resources/assets/relict/models/block/poisonous_potato_ore.json
新增 src/main/resources/assets/relict/models/block/potato_fence_inventory.json
新增 src/main/resources/assets/relict/models/block/potato_fence_post.json
新增 src/main/resources/assets/relict/models/block/potato_fence_side.json
新增 src/main/resources/assets/relict/models/block/potato_peels_block.json
新增 src/main/resources/assets/relict/models/block/potato_slab.json
新增 src/main/resources/assets/relict/models/block/potato_slab_top.json
新增 src/main/resources/assets/relict/models/block/potone_copper_ore.json
新增 src/main/resources/assets/relict/models/block/potone_diamond_ore.json
新增 src/main/resources/assets/relict/models/block/potone_gold_ore.json
新增 src/main/resources/assets/relict/models/block/potone_iron_ore.json
新增 src/main/resources/assets/relict/models/block/potone_lapis_ore.json
新增 src/main/resources/assets/relict/models/block/potone_redstone_ore.json
新增 src/main/resources/assets/relict/models/block/potone_slab.json
新增 src/main/resources/assets/relict/models/block/potone_slab_top.json
新增 src/main/resources/assets/relict/models/block/potone_stairs.json
新增 src/main/resources/assets/relict/models/block/potone_stairs_inner.json
新增 src/main/resources/assets/relict/models/block/potone_stairs_outer.json
新增 src/main/resources/assets/relict/models/block/potone_wall_inventory.json
新增 src/main/resources/assets/relict/models/block/potone_wall_post.json
新增 src/main/resources/assets/relict/models/block/potone_wall_side.json
新增 src/main/resources/assets/relict/models/block/potone_wall_side_tall.json
新增 src/main/resources/assets/relict/models/block/purple_potato_peels_block.json
新增 src/main/resources/assets/relict/models/block/red_potato_peels_block.json
新增 src/main/resources/assets/relict/models/block/resin_ore.json
新增 src/main/resources/assets/relict/models/block/taterstone_slab.json
新增 src/main/resources/assets/relict/models/block/taterstone_slab_top.json
新增 src/main/resources/assets/relict/models/block/taterstone_stairs.json
新增 src/main/resources/assets/relict/models/block/taterstone_stairs_inner.json
新增 src/main/resources/assets/relict/models/block/taterstone_stairs_outer.json
新增 src/main/resources/assets/relict/models/block/taterstone_wall_inventory.json
新增 src/main/resources/assets/relict/models/block/taterstone_wall_post.json
新增 src/main/resources/assets/relict/models/block/taterstone_wall_side.json
新增 src/main/resources/assets/relict/models/block/taterstone_wall_side_tall.json
新增 src/main/resources/assets/relict/models/block/yellow_potato_peels_block.json
新增 src/main/resources/assets/relict/models/item/amber_block.json
新增 src/main/resources/assets/relict/models/item/amber_gem.json
新增 src/main/resources/assets/relict/models/item/baked_potato_brick_slab.json
新增 src/main/resources/assets/relict/models/item/baked_potato_brick_stairs.json
新增 src/main/resources/assets/relict/models/item/baked_potato_brick_wall.json
新增 src/main/resources/assets/relict/models/item/black_potato_peels.json
新增 src/main/resources/assets/relict/models/item/black_potato_peels_block.json
新增 src/main/resources/assets/relict/models/item/blue_potato_peels.json
新增 src/main/resources/assets/relict/models/item/blue_potato_peels_block.json
新增 src/main/resources/assets/relict/models/item/brown_potato_peels.json
新增 src/main/resources/assets/relict/models/item/brown_potato_peels_block.json
新增 src/main/resources/assets/relict/models/item/charred_baked_potato_brick_slab.json
新增 src/main/resources/assets/relict/models/item/charred_baked_potato_brick_stairs.json
新增 src/main/resources/assets/relict/models/item/charred_baked_potato_brick_wall.json
新增 src/main/resources/assets/relict/models/item/corrupted_potato_peels.json
新增 src/main/resources/assets/relict/models/item/corrupted_potato_peels_block.json
新增 src/main/resources/assets/relict/models/item/cyan_potato_peels.json
新增 src/main/resources/assets/relict/models/item/cyan_potato_peels_block.json
新增 src/main/resources/assets/relict/models/item/gray_potato_peels.json
新增 src/main/resources/assets/relict/models/item/green_potato_peels.json
新增 src/main/resources/assets/relict/models/item/light_blue_potato_peels.json
新增 src/main/resources/assets/relict/models/item/light_blue_potato_peels_block.json
新增 src/main/resources/assets/relict/models/item/light_gray_potato_peels.json
新增 src/main/resources/assets/relict/models/item/light_gray_potato_peels_block.json
新增 src/main/resources/assets/relict/models/item/lime_potato_peels.json
新增 src/main/resources/assets/relict/models/item/magenta_potato_peels.json
新增 src/main/resources/assets/relict/models/item/magenta_potato_peels_block.json
新增 src/main/resources/assets/relict/models/item/orange_potato_peels.json
新增 src/main/resources/assets/relict/models/item/orange_potato_peels_block.json
新增 src/main/resources/assets/relict/models/item/pink_potato_peels.json
新增 src/main/resources/assets/relict/models/item/pink_potato_peels_block.json
新增 src/main/resources/assets/relict/models/item/poisonous_potato_block.json
新增 src/main/resources/assets/relict/models/item/poisonous_potato_ore.json
新增 src/main/resources/assets/relict/models/item/potato_fence.json
新增 src/main/resources/assets/relict/models/item/potato_peeler.json
新增 src/main/resources/assets/relict/models/item/potato_peels.json
新增 src/main/resources/assets/relict/models/item/potato_peels_block.json
新增 src/main/resources/assets/relict/models/item/potato_slab.json
删除 src/main/resources/assets/relict/models/item/potato_villager_spawn_egg.json
新增 src/main/resources/assets/relict/models/item/potone_copper_ore.json
新增 src/main/resources/assets/relict/models/item/potone_diamond_ore.json
新增 src/main/resources/assets/relict/models/item/potone_gold_ore.json
新增 src/main/resources/assets/relict/models/item/potone_iron_ore.json
新增 src/main/resources/assets/relict/models/item/potone_lapis_ore.json
新增 src/main/resources/assets/relict/models/item/potone_redstone_ore.json
新增 src/main/resources/assets/relict/models/item/potone_slab.json
新增 src/main/resources/assets/relict/models/item/potone_stairs.json
新增 src/main/resources/assets/relict/models/item/potone_wall.json
新增 src/main/resources/assets/relict/models/item/purple_potato_peels.json
新增 src/main/resources/assets/relict/models/item/purple_potato_peels_block.json
新增 src/main/resources/assets/relict/models/item/red_potato_peels.json
新增 src/main/resources/assets/relict/models/item/red_potato_peels_block.json
新增 src/main/resources/assets/relict/models/item/resin_ore.json
新增 src/main/resources/assets/relict/models/item/taterstone_slab.json
新增 src/main/resources/assets/relict/models/item/taterstone_stairs.json
新增 src/main/resources/assets/relict/models/item/taterstone_wall.json
新增 src/main/resources/assets/relict/models/item/toxic_resin.json
新增 src/main/resources/assets/relict/models/item/yellow_potato_peels.json
新增 src/main/resources/assets/relict/models/item/yellow_potato_peels_block.json
修改 src/main/resources/data/minecraft/tags/block/logs_that_burn.json
修改 src/main/resources/data/minecraft/tags/block/mineable/axe.json
修改 src/main/resources/data/minecraft/tags/block/mineable/hoe.json
修改 src/main/resources/data/minecraft/tags/block/mineable/pickaxe.json
修改 src/main/resources/data/minecraft/tags/block/mineable/shovel.json
修改 src/main/resources/data/minecraft/tags/block/needs_iron_tool.json
修改 src/main/resources/data/minecraft/tags/block/needs_stone_tool.json
修改 src/main/resources/data/minecraft/tags/block/planks.json
修改 src/main/resources/data/minecraft/tags/block/wooden_fences.json
修改 src/main/resources/data/minecraft/tags/block/wooden_slabs.json
新增 src/main/resources/data/relict/loot_table/blocks/amber_block.json
新增 src/main/resources/data/relict/loot_table/blocks/baked_potato_brick_slab.json
新增 src/main/resources/data/relict/loot_table/blocks/baked_potato_brick_stairs.json
新增 src/main/resources/data/relict/loot_table/blocks/baked_potato_brick_wall.json
新增 src/main/resources/data/relict/loot_table/blocks/black_potato_peels_block.json
新增 src/main/resources/data/relict/loot_table/blocks/blue_potato_peels_block.json
新增 src/main/resources/data/relict/loot_table/blocks/brown_potato_peels_block.json
新增 src/main/resources/data/relict/loot_table/blocks/charred_baked_potato_brick_slab.json
新增 src/main/resources/data/relict/loot_table/blocks/charred_baked_potato_brick_stairs.json
新增 src/main/resources/data/relict/loot_table/blocks/charred_baked_potato_brick_wall.json
新增 src/main/resources/data/relict/loot_table/blocks/corrupted_potato_peels_block.json
新增 src/main/resources/data/relict/loot_table/blocks/cyan_potato_peels_block.json
修改 src/main/resources/data/relict/loot_table/blocks/gravtater.json
新增 src/main/resources/data/relict/loot_table/blocks/light_blue_potato_peels_block.json
新增 src/main/resources/data/relict/loot_table/blocks/light_gray_potato_peels_block.json
新增 src/main/resources/data/relict/loot_table/blocks/magenta_potato_peels_block.json
新增 src/main/resources/data/relict/loot_table/blocks/orange_potato_peels_block.json
新增 src/main/resources/data/relict/loot_table/blocks/pink_potato_peels_block.json
新增 src/main/resources/data/relict/loot_table/blocks/poisonous_potato_block.json
新增 src/main/resources/data/relict/loot_table/blocks/poisonous_potato_ore.json
新增 src/main/resources/data/relict/loot_table/blocks/potato_fence.json
修改 src/main/resources/data/relict/loot_table/blocks/potato_leaves.json
新增 src/main/resources/data/relict/loot_table/blocks/potato_peels_block.json
新增 src/main/resources/data/relict/loot_table/blocks/potato_slab.json
修改 src/main/resources/data/relict/loot_table/blocks/potone.json
新增 src/main/resources/data/relict/loot_table/blocks/potone_copper_ore.json
新增 src/main/resources/data/relict/loot_table/blocks/potone_diamond_ore.json
新增 src/main/resources/data/relict/loot_table/blocks/potone_gold_ore.json
新增 src/main/resources/data/relict/loot_table/blocks/potone_iron_ore.json
新增 src/main/resources/data/relict/loot_table/blocks/potone_lapis_ore.json
新增 src/main/resources/data/relict/loot_table/blocks/potone_redstone_ore.json
新增 src/main/resources/data/relict/loot_table/blocks/potone_slab.json
新增 src/main/resources/data/relict/loot_table/blocks/potone_stairs.json
新增 src/main/resources/data/relict/loot_table/blocks/potone_wall.json
新增 src/main/resources/data/relict/loot_table/blocks/purple_potato_peels_block.json
新增 src/main/resources/data/relict/loot_table/blocks/red_potato_peels_block.json
新增 src/main/resources/data/relict/loot_table/blocks/resin_ore.json
修改 src/main/resources/data/relict/loot_table/blocks/taterstone.json
新增 src/main/resources/data/relict/loot_table/blocks/taterstone_slab.json
新增 src/main/resources/data/relict/loot_table/blocks/taterstone_stairs.json
新增 src/main/resources/data/relict/loot_table/blocks/taterstone_wall.json
新增 src/main/resources/data/relict/loot_table/blocks/yellow_potato_peels_block.json
新增 src/main/resources/data/relict/recipe/amber_block.json
新增 src/main/resources/data/relict/recipe/amber_gem.json
新增 src/main/resources/data/relict/recipe/baked_potato_brick_slab.json
新增 src/main/resources/data/relict/recipe/baked_potato_brick_slab_from_baked_potato_bricks_stonecutting.json
新增 src/main/resources/data/relict/recipe/baked_potato_brick_stairs.json
新增 src/main/resources/data/relict/recipe/baked_potato_brick_stairs_from_baked_potato_bricks_stonecutting.json
新增 src/main/resources/data/relict/recipe/baked_potato_brick_wall.json
新增 src/main/resources/data/relict/recipe/baked_potato_brick_wall_from_baked_potato_bricks_stonecutting.json
新增 src/main/resources/data/relict/recipe/baked_potato_bricks_from_terredepomme.json
新增 src/main/resources/data/relict/recipe/black_potato_peels.json
新增 src/main/resources/data/relict/recipe/black_potato_peels_block.json
新增 src/main/resources/data/relict/recipe/blue_potato_peels.json
新增 src/main/resources/data/relict/recipe/blue_potato_peels_block.json
新增 src/main/resources/data/relict/recipe/brown_potato_peels.json
新增 src/main/resources/data/relict/recipe/brown_potato_peels_block.json
新增 src/main/resources/data/relict/recipe/charred_baked_potato_brick_slab.json
新增 src/main/resources/data/relict/recipe/charred_baked_potato_brick_slab_from_charred_baked_potato_bricks_stonecutting.json
新增 src/main/resources/data/relict/recipe/charred_baked_potato_brick_stairs.json
新增 src/main/resources/data/relict/recipe/charred_baked_potato_brick_stairs_from_charred_baked_potato_bricks_stonecutting.json
新增 src/main/resources/data/relict/recipe/charred_baked_potato_brick_wall.json
新增 src/main/resources/data/relict/recipe/charred_baked_potato_brick_wall_from_charred_baked_potato_bricks_stonecutting.json
新增 src/main/resources/data/relict/recipe/charred_baked_potato_bricks.json
新增 src/main/resources/data/relict/recipe/corrupted_potato_peels.json
新增 src/main/resources/data/relict/recipe/corrupted_potato_peels_block.json
新增 src/main/resources/data/relict/recipe/cyan_potato_peels.json
新增 src/main/resources/data/relict/recipe/cyan_potato_peels_block.json
新增 src/main/resources/data/relict/recipe/gray_potato_peels.json
新增 src/main/resources/data/relict/recipe/gray_potato_peels_block.json
新增 src/main/resources/data/relict/recipe/green_potato_peels.json
新增 src/main/resources/data/relict/recipe/green_potato_peels_block.json
新增 src/main/resources/data/relict/recipe/light_blue_potato_peels.json
新增 src/main/resources/data/relict/recipe/light_blue_potato_peels_block.json
新增 src/main/resources/data/relict/recipe/light_gray_potato_peels.json
新增 src/main/resources/data/relict/recipe/light_gray_potato_peels_block.json
新增 src/main/resources/data/relict/recipe/lime_potato_peels.json
新增 src/main/resources/data/relict/recipe/lime_potato_peels_block.json
新增 src/main/resources/data/relict/recipe/magenta_potato_peels.json
新增 src/main/resources/data/relict/recipe/magenta_potato_peels_block.json
新增 src/main/resources/data/relict/recipe/orange_potato_peels.json
新增 src/main/resources/data/relict/recipe/orange_potato_peels_block.json
新增 src/main/resources/data/relict/recipe/pink_potato_peels.json
新增 src/main/resources/data/relict/recipe/pink_potato_peels_block.json
新增 src/main/resources/data/relict/recipe/poisonous_potato_block.json
新增 src/main/resources/data/relict/recipe/poisonous_potato_from_poisonous_potato_block_unpacking.json
新增 src/main/resources/data/relict/recipe/potato_fence.json
新增 src/main/resources/data/relict/recipe/potato_peeler.json
新增 src/main/resources/data/relict/recipe/potato_peels.json
新增 src/main/resources/data/relict/recipe/potato_peels_block.json
新增 src/main/resources/data/relict/recipe/potato_planks.json
新增 src/main/resources/data/relict/recipe/potato_slab.json
新增 src/main/resources/data/relict/recipe/potato_stairs.json
新增 src/main/resources/data/relict/recipe/potone.json
新增 src/main/resources/data/relict/recipe/potone_slab.json
新增 src/main/resources/data/relict/recipe/potone_slab_from_potone_stonecutting.json
新增 src/main/resources/data/relict/recipe/potone_stairs.json
新增 src/main/resources/data/relict/recipe/potone_stairs_from_potone_stonecutting.json
新增 src/main/resources/data/relict/recipe/potone_wall.json
新增 src/main/resources/data/relict/recipe/potone_wall_from_potone_stonecutting.json
新增 src/main/resources/data/relict/recipe/purple_potato_peels.json
新增 src/main/resources/data/relict/recipe/purple_potato_peels_block.json
新增 src/main/resources/data/relict/recipe/red_potato_peels.json
新增 src/main/resources/data/relict/recipe/red_potato_peels_block.json
新增 src/main/resources/data/relict/recipe/taterstone_slab.json
新增 src/main/resources/data/relict/recipe/taterstone_slab_from_taterstone_stonecutting.json
新增 src/main/resources/data/relict/recipe/taterstone_stairs.json
新增 src/main/resources/data/relict/recipe/taterstone_stairs_from_taterstone_stonecutting.json
新增 src/main/resources/data/relict/recipe/taterstone_wall.json
新增 src/main/resources/data/relict/recipe/taterstone_wall_from_taterstone_stonecutting.json
新增 src/main/resources/data/relict/recipe/vicious_potato.json
新增 src/main/resources/data/relict/recipe/yellow_potato_peels.json
新增 src/main/resources/data/relict/recipe/yellow_potato_peels_block.json
修改 src/main/resources/data/relict/worldgen/biome/potato_arboretum.json
修改 src/main/resources/data/relict/worldgen/biome/potato_corruption.json
修改 src/main/resources/data/relict/worldgen/biome/potato_fields.json
修改 src/main/resources/data/relict/worldgen/biome/potato_hash.json
修改 src/main/resources/data/relict/worldgen/biome/potato_wasteland.json
新增 src/main/resources/data/relict/worldgen/configured_feature/potato_geode.json
新增 src/main/resources/data/relict/worldgen/configured_feature/potato_ore_amber.json
新增 src/main/resources/data/relict/worldgen/configured_feature/potato_ore_copper_small.json
新增 src/main/resources/data/relict/worldgen/configured_feature/potato_ore_diamond.json
新增 src/main/resources/data/relict/worldgen/configured_feature/potato_ore_diamond_buried.json
新增 src/main/resources/data/relict/worldgen/configured_feature/potato_ore_diamond_large.json
新增 src/main/resources/data/relict/worldgen/configured_feature/potato_ore_gold_above_zero.json
新增 src/main/resources/data/relict/worldgen/configured_feature/potato_ore_gravtater.json
新增 src/main/resources/data/relict/worldgen/configured_feature/potato_ore_iron_middle.json
新增 src/main/resources/data/relict/worldgen/configured_feature/potato_ore_iron_small.json
新增 src/main/resources/data/relict/worldgen/configured_feature/potato_ore_iron_upper.json
新增 src/main/resources/data/relict/worldgen/configured_feature/potato_ore_lapis.json
新增 src/main/resources/data/relict/worldgen/configured_feature/potato_ore_lapis_buried.json
新增 src/main/resources/data/relict/worldgen/configured_feature/potato_ore_poisonous_potato.json
新增 src/main/resources/data/relict/worldgen/configured_feature/potato_ore_redstone.json
新增 src/main/resources/data/relict/worldgen/configured_feature/potato_ore_redstone_lower.json
新增 src/main/resources/data/relict/worldgen/configured_feature/potato_ore_tatterstone.json
新增 src/main/resources/data/relict/worldgen/placed_feature/potato_geode.json
新增 src/main/resources/data/relict/worldgen/placed_feature/potato_ore_amber.json
新增 src/main/resources/data/relict/worldgen/placed_feature/potato_ore_copper_small.json
新增 src/main/resources/data/relict/worldgen/placed_feature/potato_ore_diamond.json
新增 src/main/resources/data/relict/worldgen/placed_feature/potato_ore_diamond_buried.json
新增 src/main/resources/data/relict/worldgen/placed_feature/potato_ore_diamond_large.json
新增 src/main/resources/data/relict/worldgen/placed_feature/potato_ore_gold_above_zero.json
新增 src/main/resources/data/relict/worldgen/placed_feature/potato_ore_gravtater.json
新增 src/main/resources/data/relict/worldgen/placed_feature/potato_ore_iron_middle.json
新增 src/main/resources/data/relict/worldgen/placed_feature/potato_ore_iron_small.json
新增 src/main/resources/data/relict/worldgen/placed_feature/potato_ore_iron_upper.json
新增 src/main/resources/data/relict/worldgen/placed_feature/potato_ore_lapis.json
新增 src/main/resources/data/relict/worldgen/placed_feature/potato_ore_lapis_buried.json
新增 src/main/resources/data/relict/worldgen/placed_feature/potato_ore_poisonous_potato.json
新增 src/main/resources/data/relict/worldgen/placed_feature/potato_ore_redstone.json
新增 src/main/resources/data/relict/worldgen/placed_feature/potato_ore_redstone_lower.json
新增 src/main/resources/data/relict/worldgen/placed_feature/potato_ore_tatterstone.json
```

</details>
