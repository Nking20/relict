# PRIM 旧世界结构更新审计

Minecraft Java 1.21.1 · NeoForge 21.1.219 · Java 21

[模组 JAR](build/libs/relict-0.2.0.jar) · [八张实机截图](build/tmp/prim-structures-client-final/structure-screenshots.png) · [构建日志](build/tmp/prim-structures-build.log) · [GameTest 日志](build/tmp/prim-structures-gametest.log) · [实拍日志](build/tmp/prim-structures-client-final/client.out.log)

JAR SHA-256 `1e6033139422b7fed1b0c9af74a01b9b4b6c59915e69d69f132ff06db8331b0f`。

## Beta 1.8 风格旧要塞

### 历史依据与规划

核对了 Mojang 的 Beta 1.8.1 客户端，SHA-1 为 `6b562463ccc2c7ff12ff350a2b04a67b3adcd37b`。归档的 `sd` 和 `abw` 显示三个环形候选和独立的房间拼接过程，`uw` 的权重表有短走廊、监牢、左右转弯、交叉室、两类下行楼梯、五向交叉和图书馆九类部件。交叉室的储藏变体可放宝箱。传送门房和玻璃标记属于后续 Beta 1.9 预发布阶段。 [Mojang 要塞历史](https://www.minecraft.net/en-us/article/stronghold) · [Beta 1.8.1 客户端](https://launcher.mojang.com/v1/objects/6b562463ccc2c7ff12ff350a2b04a67b3adcd37b/client.jar) · [Beta 1.9 预发布 3 记录](https://minecraft.wiki/w/Java_Edition_Beta_1.9_Prerelease_3)

原实现调用现代 `StrongholdStructure`，由它循环拼接直到选中传送门房。PRIM 再封装各部件，在起始房和传送门房各添加一根玻璃标记柱。新实现由 `OldStrongholdStructure` 规划，只选择上述九类房间。直接调用各原版部件工厂和碰撞检查，复用部件的门洞、朝向、楼梯、铁栏杆、木门、铁门、火把及箱子。传送门房和玻璃柱在新布局的构造阶段排除，传送门、框架及该房间的蠹虫刷怪笼没有放置入口。原版主世界的要塞代码和数据未修改。

九类房间的基础权重依次为 40／5／20／20／10／5／5／5／10。图书馆从深度 5 开始候选，每座最多一间。为保证入口后有分支，首个连接优先选五向交叉。随后按已知门位展开，每个门最多尝试五种部件，深度最多 50，连接点离起点不超过 112 格。每座至少 24 个相连部件和一个交叉室，最多 112 个部件，每个候选最多尝试八份布局。布局不合格时返回无起点，`/locate` 和区块生成共用这一判定。岩体内可能出现历史风格的断头门洞。

既有 `OldStrongholdPiece` 将石砖、裂纹石砖、苔石砖、楼梯和台阶等映射为已有 PRIM 建材。新储藏室和图书馆使用原来的 `old_stronghold_crossing` 和 `old_stronghold_library` 表。既有 `old_stronghold_corridor` 表继续支持旧结构里保存的宝箱走廊。三份表均未改动，均没有末影之眼或末地专属奖励。

### 分布、地下高度与定位

`relict:old_strongholds` 改用原版 `random_spread`。52×52 区块区域内有一个候选，间距参数相当于 **832 格**，分隔参数为 24 区块。相邻候选至少有一个轴相差 25 区块。地形和群系筛选会拉大实际间距。原有六个陆地群系继续使用，旧山地和经典丛林也可通过同一地下检查。结构只接受 PRIM 旧世界生成器。

按每间房四角及中心采样地形，整体选择可放置高度。采样点至少留 6 格岩层覆盖，房间离维度底部至少 6 格，最高点限制在海平面以下 10 格。这将主体与地表建筑分开。天然洞穴、旧矿井和采样点之间的地形突变仍可能与要塞相交。

| 固定种子 | 新版候选 | 可生成旧要塞 | 每座部件 | 房间 Y 范围 | 图书馆 | 带箱储藏室 |
| --- | ---: | ---: | ---: | --- | ---: | ---: |
| 0 | 49 | 45 | 112 | 6–53 | 45 | 46 |
| 1030 | 49 | 38 | 112 | 6–53 | 38 | 49 |
| 20261112 | 49 | 22 | 112 | 6–52 | 22 | 26 |

旧配置对每个种子的全世界上限是三个候选。上表为每个种子在 7×7 放置区域内的新版有效起点。105 座逐件核对父房邻接、部件无碰撞、地下范围，以及排除传送门房和标记柱。三个样本批次的规划、地形查询和逐件断言合计约 7.23、5.91、3.32 秒。尚未测量长时跑图的 TPS 或最差区块耗时。

GameTest 默认关闭自然结构生成。测试把真实生成器在种子 0 规划出的起点注册到测试区块，实际执行 `locate structure relict:old_stronghold`，定位 X=-2304、Z=-2096，返回距离 3114。随后验证入口实际方块含 PRIM 石砖且无末地传送门、框架或刷怪笼，原版主世界查询 PRIM 结构为空。另在开启自然生成的种子 1030 客户端新存档中，由游戏定位器找到起始区块 [12, 5]，读取有效的 112 个部件并实拍。定位指令为 `/execute in relict:old_world run locate structure relict:old_stronghold`。

### 旧存档

旧世界、结构、结构类型、结构集和存档部件 ID 保持原值。保留 `relict:old_stronghold_piece` 与 `relict:glass_pillar` 的加载路径。包含传送门房、两根玻璃柱和引用计数的旧起点已完成 NBT 往返测试。已经生成的砖块与传送门仍保留。新 `/locate` 按随机分散网格搜索，未落在新网格上的旧环形起点可能不会出现在搜索结果中。尚未用真实玩家存档走完旧新区块交界的升级流程。

[走廊](build/tmp/prim-structures-client-final/screenshots/stronghold-corridor.png) · [图书馆](build/tmp/prim-structures-client-final/screenshots/stronghold-library.png) · [五向交叉厅](build/tmp/prim-structures-client-final/screenshots/stronghold-junction.png) · [完整结构件俯视图](build/tmp/prim-structures-client-final/screenshots/stronghold-layout.png)

俯视图是客户端内用羊毛画出的实际 112 个部件边界投影。红色为起始房，黄色为图书馆，青色为交叉室。其余三张直接拍摄自然生成的房间。

## 经典丛林神庙

对照 Mojang 1.7.2 客户端的 `aso` 生成代码和同版本实拍。客户端 SHA-1 为 `0c8689f904922af71c7144dcfb81bce976cadd49`。现有神庙的 12×15 占地、两格宽入口、本地 Y=6 至 8 逐层收阶的主体屋顶、地下两套发射器和三拉杆位置与历史模板一致。存档包围盒覆盖本地 Y=-4 至 9。发射器在 (3,-2,1) 和 (9,-2,3)，两箱在 (8,-3,3) 和 (9,-3,10)。圆石、苔石和楼梯沿用 PRIM 建材，保留旧版外形与藤蔓。 [Mojang 1.7.2 客户端](https://launcher.mojang.com/v1/objects/0c8689f904922af71c7144dcfb81bce976cadd49/client.jar) · [1.7.2 实拍参考](https://www.minecraftxl.com/mesa-npc-village-temple-seed/)

复核后保留现有神庙与战利品表。铁金、骨头、腐肉、马具等属于目标年代，时序尘为已有 PRIM 奖励。结构继续只在 PRIM 旧世界的 `relict:classic_jungle` 生成，使用现有的地基与入口高度检查。种子 1030 的自然生成神庙边界为 X=-3070 至 -3059、Z=2098 至 2112、Y=64 至 77。为看清入口，实拍临时存档清开了镜头前的枝叶。

原有 `ClassicJungleGameTest` 再次通过。两根绊线初始为已连接，各触发并消耗一支箭。三拉杆保有中间的干扰拉杆，按正确顺序操作外侧拉杆后，活塞让出两格入口。两只箱子用独立战利品表并成功开出物品，部件和四个容器标记通过 NBT 往返。

[神庙正面](build/tmp/prim-structures-client-final/screenshots/jungle-temple-front.png) · [第一处绊线](build/tmp/prim-structures-client-final/screenshots/jungle-temple-tripwire-1.png) · [第二处绊线和主宝箱](build/tmp/prim-structures-client-final/screenshots/jungle-temple-tripwire-2.png) · [三拉杆机关](build/tmp/prim-structures-client-final/screenshots/jungle-temple-hidden-levers.png)

## Infdev 砖块金字塔

保留既有生成器、结构件与结构集。测试核对 64 区块放置网格，种子 0 与 1030 在原点网格的候选一致，首座中心仍为 X=502、Z=553。真实结构件放置的顶端截面中，外沿逐层收阶，内部逐格填满砖块。

## 构建与回归

- `gradlew.bat --offline compileJava` 和 `gradlew.bat --offline build` 成功。
- `gradlew.bat --offline -PprimJungleGameTest runJungleTest` 通过全部 **48 项** GameTest，包括既有 45 项和新增 3 项。既有测试覆盖旧世界、丛林生态、旧照片和旧相册，以及已有物品和实体行为。
- 三个结构及三个结构集通过严格世界生成 JSON 校验，0 警告。JAR 中这六份 JSON 与源码一致，ZIP 完整性通过，测试辅助未进发布包。
- 八张实机截图来自单独的临时新存档。旧村庄、旧矿井、沙漠神殿和幽居小屋的生成配置未改，本轮未逐座补拍。真实玩家存档升级、长时跑图性能和 105 座样本的逐房实机走查尚未完成。

## 修改文件

- [OldStrongholdStructure.java](src/main/java/com/foam/relict/world/OldStrongholdStructure.java)
- [HistoricalStructures.java](src/main/java/com/foam/relict/historical/HistoricalStructures.java)
- [old_stronghold.json](src/main/resources/data/relict/worldgen/structure/old_stronghold.json)
- [old_strongholds.json](src/main/resources/data/relict/worldgen/structure_set/old_strongholds.json)
- [OldStructuresGameTest.java](tools/gametest/java/com/foam/relict/qa/OldStructuresGameTest.java)
- [OldStructuresClientQa.java](tools/gametest/java/com/foam/relict/qa/OldStructuresClientQa.java)
- `PRIM_OLD_STRUCTURES_AUDIT.md`

历史参考客户端、临时截图存档和生成日志位于 `build/tmp/`。当前目录无 Git 元数据，历史实现以编辑前读取的源码与配置为对照。
