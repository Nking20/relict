# Relict 历史结构适配与预览

本轮将 13 份教程世界选区改成了适用于 1.21.1 读取的研究模板，另提供 3 份大型原型的地下截面对照。 [预览图册](index.html) · [裁切与适配清单](catalog.json) · [共享结构池草案](WORLDGEN_PLAN.md)

## Relict 原创遗迹

模组中自然生成的九处遗迹使用 Relict 自己设计的平面、入口和结构尺寸。模板在 `src/main/resources/data/relict/structure/exploration/`，可由 `tools/generate_exploration_ruins.py` 重建。老石材和老木料来自 Relict，有箱子的遗迹把食物、材料和发现物分别放在不同行。结构只随旧世界新区块生成。

| 结构 | 定位 ID | 环境 | 共享结构池 |
| --- | --- | --- | --- |
| 双树哨台 | `relict:tutorial_tree_stash` | 森林和巨木树林，树干梯道通向双树间的木台 | 地表隐蔽，176 格 |
| 岸边残垣 | `relict:tutorial_swamp_ruins` | 靠近水面的平坦干岸，弧形苔石墙围住旧砖地面 | 地表隐蔽，176 格 |
| 废弃矿棚 | `relict:tutorial_mining_shelter` | 山坡内的小矿棚，木梁标出低矮入口 | 地表隐蔽，176 格 |
| 路边石藏 | `relict:tutorial_roadside_cache` | 林缘和平缓草地上的半开放苔石藏物点 | 地表隐蔽，176 格 |
| 残缺下界反应核 | `relict:tutorial_ruined_reactor` | 平原、林地或山脚，散落下界岩围着熄灭的核心 | 地表隐蔽，176 格 |
| 残缺 Herobrine 祭坛 | `relict:tutorial_desert_altar` | 仅旧沙漠，砂岩残柱旁保留苔石、下界岩和两支红石火把 | 地表隐蔽，176 格 |
| 活板门地窖 | `relict:tutorial_trapdoor_cellar` | 平缓陆地，敞棚下的梯道通向有隔墙的地窖 | 地下探索，144 格 |
| 山脊龛室 | `relict:tutorial_hill_shrine` | 朝坡外的门廊顺阶梯下至偏侧内室 | 地下探索，144 格 |
| 水下破驳船 | `relict:tutorial_underwater_wreck` | 河湾和深水，断桅和三口小货箱都在水线下 | 水域探索，240 格 |

在旧世界执行 `/locate structure #relict:tutorial_ruins` 寻找其中最近的一处。把标签换成表内的 ID，即可定位某一种。

## 历史模板预览

历史适配模板留作对照。自 v80 起，可在普通模组中用 `/place template relict:tutorial/<模板名> ~ ~ ~` 摆放其中任意一份。下面列出其他原型若要原样落地仍需验证的条件。

| 模板名 | 尚待验证 |
| --- | --- |
| `tu5_well_room` | 岸壁洞口到室内折道的连通，以及低位的水密性 |
| `tu12_lava_mechanism` | 多方向放置后的拉杆与活塞联动、岩浆封边 |
| `tu12_lake_cave` | 湖面亭入口和下行阶梯的防漏 |
| `tu12_spider_lair` | 双向洞口接到自然洞道，以及刷怪笼周围净空 |
| `tu19_waterfall_cavern` | 水帘入口可达与下游流向 |
| `tu69_cave_shrine` | 神龛和天然洞道的连通 |
| `tu69_underwater_ruins` | 长跨水下石桥两端的地基承托与桥下水道 |

原始和适配 NBT 均保留在研究目录。13 份用于手动试放的历史适配参考内置于 `src/main/resources/data/relict/structure/tutorial/`，9 份自然生成的原创建筑使用 `structure/exploration/`。

## 候选清单

尺寸按 X × Y × Z 计。每张图的上下两排使用相同坐标、比例和剖面方向。深色空气为可写入的内部空间，蓝灰色为未写入位置。

| 候选 | 适配尺寸 | 权重 | 玩法重点 | 文件 |
| --- | ---: | ---: | --- | --- |
| 井下密室 | 32×10×18 | 18 | 从岸壁照明折道进入水面下石室 | [预览](previews/tu5_well_room.png) · [NBT](templates/tu5_well_room.nbt) |
| 古树藏匿点 | 17×17×14 | 35 | 沿树干梯道找到树冠小箱和顶部平台 | [预览](previews/tu5_tree_stash.png) · [NBT](templates/tu5_tree_stash.nbt) |
| 废弃采矿庇护所 | 18×10×13 | 25 | 探索岩边的门洞、墙炬与小储藏间 | [预览](previews/tu9_mining_shelter.png) · [NBT](templates/tu9_mining_shelter.nbt) |
| 活板门地下室 | 10×16×10 | 18 | 掀活板门下七格梯道，保留地上小屋 | [预览](previews/tu9_trapdoor_cellar.png) · [NBT](templates/tu9_trapdoor_cellar.nbt) |
| 岩浆机关洞穴 | 21×8×19 | 7 | 拉杆、黏性活塞和渡岩浆踏石 | [预览](previews/tu12_lava_mechanism.png) · [NBT](templates/tu12_lava_mechanism.nbt) |
| 湖底洞穴 | 18×19×18 | 40 | 从水面亭沿阶梯下到照明大厅 | [预览](previews/tu12_lake_cave.png) · [NBT](templates/tu12_lake_cave.nbt) |
| 蜘蛛巢穴 | 33×11×16 | 18 | 穿过蛛网，面对原位经典蜘蛛刷怪笼 | [预览](previews/tu12_spider_lair.png) · [NBT](templates/tu12_spider_lair.nbt) |
| 沼泽遗迹 | 21×5×21 | 40 | 苔石断墙和中央萤石引向边缘藏箱 | [预览](previews/tu14_swamp_ruins.png) · [NBT](templates/tu14_swamp_ruins.nbt) |
| 山丘神龛 | 15×20×24 | 15 | 从石英柱门廊一路下到山中内室 | [预览](previews/tu14_hill_shrine.png) · [NBT](templates/tu14_hill_shrine.nbt) |
| 瀑布秘密洞穴 | 12×11×17 | 14 | 从水帘侧面贴壁进入小洞 | [预览](previews/tu19_waterfall_cavern.png) · [NBT](templates/tu19_waterfall_cavern.nbt) |
| 洞穴神龛 | 17×7×17 | 10 | 沿洞道发现无宝箱的栅栏和灵魂沙地标 | [预览](previews/tu69_cave_shrine.png) · [NBT](templates/tu69_cave_shrine.nbt) |
| 水下洞穴沉船 | 8×20×28 | 35 | 沿甲板、舱门和活板门搜索三只货箱 | [预览](previews/tu69_underwater_wreck.png) · [NBT](templates/tu69_underwater_wreck.nbt) |
| 水下遗迹与石桥 | 48×24×52 | 25 | 顺低层走道到萤石桥面，保留桥的原跨度 | [预览](previews/tu69_underwater_ruins.png) · [NBT](templates/tu69_underwater_ruins.nbt) |
| 山体堡垒 | 地下研究 16×13×18 | 0 | 可单独考察带活塞门的侧室 | [地下选区](previews/tu5_cliff_fortress.png) |
| 藤蔓废塔及地下洞穴 | 地下研究 59×29×39 | 0 | 塔下地狱砖桥和桥下房间可拆为洞中遗迹 | [地下选区](previews/tu46_vine_tower.png) |
| 被掩埋的旧塔 | 地下研究 42×22×35 | 0 | 对照 TU69 的桥和洞室，复用时需重新选择海拔 | [地下选区](previews/tu69_buried_tower.png) |

## 裁切与兼容验证

- 原始 NBT 继续存放在上级目录，输入 SHA-256 全部与原清单一致。模板的自然外层按选区掩蔽，室内空气取自原存档的连通空间。所有输出坐标一一对应于源位置。用已有 Relict 石材和橡木替换兼容方块，保留石砖、红石和可交互部件。遗迹外围需要的自然石壁由实际候选位置补足。
- 箱体坐标保留，原唱片、附魔装备和高价值物资改为少量常规物资。去掉选区中的教程牌、原版地图依赖和原世界活动实体。保留床、熔炉等建筑陈设，以及刷怪笼方块实体，巢穴中的刷怪笼使用现有的 Relict 经典蜘蛛。
- 通过原生 1.21.1 DataFixer 升级，并使用该版本的实际方块注册表、Relict 方块注册和原生 StructureTemplate 重新读写 13 份模板。逐一校验尺寸、稀疏坐标、状态属性、方块实体类型和容器物品 ID。沉船舱门移除了转换存档遗留的两处非法 `waterlogged` 属性。箱子、台阶等仍支持的含水状态均保留。
- 岩浆洞保留入口拉杆、6 个黏性活塞、24 格红石线、5 个中继器和原位岩浆。瀑布仅携带与入口相关的水帘。沉船、石桥和周围湖水交给原地形。 `catalog.json` 逐项列出了设计环境、问题、入口与箱体坐标、保留材料，以及空气和流体旁未写入位置的统计。
- 机关通电、流体真实回落、入口旋转及不同种子的自然衔接属于后续落地验证。当前定向检查在脱机 NBT 与 1.21.1 读取层完成。模板和预览用于研究筛选，发布授权状态见上级[来源记录](../README.md#来源与授权)。

## 重建

先用现有的 1.21.1 NeoForge 类路径编译 `StructureProbe.java`，以 `upgrade <临时目录> <原始NBT...>` 批量生成升级后的输入与 `states.tsv`。随后执行 `python adapt.py <临时目录>`，从 [profiles.json](profiles.json) 重建模板、图册及清单。Python 端依赖 nbtlib 和 Pillow。最后用探针的 `validate <临时目录> <适配NBT...>` 检查 13 份结果。
