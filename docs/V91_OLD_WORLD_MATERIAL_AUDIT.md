# v91 旧世界生成材质审查

本次只调整自然生成入口，不迁移区块、存档或玩家建筑，不全局重写方块状态。

| 入口 | v91 实际替换 |
| --- | --- |
| `OldWonders.Plan.qanat` 波斯地下水渠 | `minecraft:cut_sandstone` → `relict:classic_cut_sandstone`；`minecraft:sandstone` → `relict:classic_sandstone`；`minecraft:sandstone_slab` → `relict:classic_sandstone_slab`。三处均为生成代码直接放置的默认状态，半砖保留 SlabBlock 与默认半砖类型。 |
| `ClassicJungleTemple.Piece.generateBox` 风化石材选择器 | `minecraft:cobblestone` → `relict:cobblestone`；`minecraft:mossy_cobblestone` → `relict:mossy_cobblestone`。直接在选择器选择旧石材，保留 40% 普通圆石分配；兼容原有模板调用中的楼梯属性转移。 |

- **基础地形：** `worldgen/noise_settings/old_world.json` 已默认使用 `relict:stone`；`OldWorldChunkGenerator.state` 亦把历史地形字节映射为已有旧石头、草方块、泥土、砂、砂砾和经典砂岩。水、基岩和空气保持原版语义；远古平原的特殊映射由独立群系改动接入。
- **建筑、道路：** `OldVillageStructure` 草地路使用 `relict:gravel`、沙漠路用 `relict:classic_sandstone`；`HumanSites` 路基为旧砂砾、墙体采用 Relict 圆石或木板。沙漠神庙、旧矿井、旧要塞已有局部映射；保持容器方块实体、loot key/seed 和结构配置。丛林神庙的普通箱、拌线、发射器和红石是功能部件，保留；水渠的梯子与水也原样保留。
- **群系特征、矿脉：** 核查旧草原、沙漠、森林、白桦、雪原、山地、海洋和经典丛林的已引用特征；旧界常规铁、煤、金、红石、青金石、钻石矿为旧石头上的对应 Relict 矿石。原版矿脉特征类型不等同于原版输出方块。经典丛林保留原版藤蔓和原版草丛布置：藤蔓没有等价历史状态；普通旧草丛配置不是该丛林布置的等价替代。
- **NBT：** 直接对真实 worldgen structure JSON 里的 template 引用逐一核查 NBT palette。五个历史奇观与探索结构的主要石木建材已历史化，未改 NBT。少数保留的是原版特有材质和具状态/方块实体组件（如木门、梯子、楼梯、原版箱子、机关）；不据名称猜测替换。保留 `structure/tutorial/tu*.nbt` 中原版基底的历史模板：这些原始模板资源没有作为当前自然生成的 structure JSON 引用。
- **战利品：** 旧地牢由 `OldDungeonFeature` 绑定，沙漠神庙由 `OldDesertTempleStructure` 绑定，旧要塞图书馆由 `OldStrongholdPiece` 将图书馆箱重定向。每份绑定表新增一池：10% 执行一次等权抽取，戒指/徽章各约 5%，每箱最多一件；完整保留原有奖池、原次序及独立概率。未向同系列其他箱表扩散。
- **回归：** `NostalgiaGameTest.oldChestAccessoryPool` 分别用 512 个种子抽取真实 reloadable loot table，并把各表绑定到实际 Relict 箱方块实体后取物；`OldWondersGameTest.sites` 核对历史砂岩水渠与原有地下水、梯子；`ClassicJungleGameTest.classicJungle` 现有测试直接放置神庙，并查历史部件、原版功能方块与箱表。
