# PRIM 经典丛林开发与验收

目标环境：Minecraft Java 1.21.1、NeoForge 21.1.219、Java 21。模组 ID 仍为 `relict`。

## 群系与植被

- 唯一新增群系为 `relict:classic_jungle`（PRIM丛林 / PRIM Jungle）。`OldWorldBiomeSource.java` 在普通旧森林里用确定性的暖湿噪声选取连片区域。雨林优先判定，仍保留原有的 Alpha/Beta 橡树生态和原有分布；雪原、河流、山脉及旧世界地形算法未改。原有 8、9 项群系列表仍可解码，不主动修改已生成区块。
- 气候为温度 0.95、降水 0.9。草色 `#59C93C` 和叶色 `#30BB0B` 从 [Mojang Java 1.7.2 客户端色表](https://launcher.mojang.com/v1/objects/0c8689f904922af71c7144dcfb81bce976cadd49/client.jar) 采样。水使用 PRIM 旧世界共用的偏蓝配色，未覆盖原版水贴图。
- 使用原版 `trees_jungle` 的密集丛林配置，每个合格区块尝试 50/51 次，包含普通丛林树、巨型 2×2 丛林树、矮树丛和少量大橡树。藤蔓、草丛及蕨类使用原版配置。普通丛林树使用原版可可装饰器，豆荚随机贴在丛林原木侧面，阶段为 0–2；原版生长、采收和掉落不变。
- `classic_jungle_melon` 配置和放置特征复用 `relict:classic_melon`。每个合格区块约 1/9 概率尝试一小簇；只在有效草地或泥土地面上、目标为空气时放置。正常挖掘掉 3–7 片 PRIM 西瓜片，精准采集收回整块，时运使用已有战利品表。
- 自然生成既有 PRIM 猪、牛、羊、鸡、僵尸、骷髅、蜘蛛，以及原版苦力怕、末影人和蝙蝠。不配置豹猫、鹦鹉、熊猫、竹子或任何额外丛林变种，不改原版群系或实体。

## 丛林神庙

- `ClassicJungleTemple.java` 复用 1.21.1 原版 `JungleTemplePiece` 的经典 12×15 平面、地上入口、地下走廊、两套绊线发射器及三拉杆隐藏活塞机关。PRIM 独立结构件继承原版朝向、机关方块状态、箱子和陷阱的跨区块保存逻辑，不改变原版丛林神庙。
- 所有原版圆石、苔石和圆石楼梯在放置时分别替换为 `relict:cobblestone`、`relict:mossy_cobblestone`、`relict:old_cobblestone_stairs`。保留三块錾制石砖标记和原版红石机关、箱子、发射器、藤蔓。不注册重复石材或新纹理。
- 仅 `OldWorldChunkGenerator` 与经典丛林相符时生成。使用 32 区块间距、8 区块分隔与原版盐值 14357619。先验证群系和地形，再依入口地面确定高度；水下、坡度过大、地基悬空或越界的候选会跳过。高度查询只采样生成器，不强制加载相邻区块。
- 两个箱子各用 `relict:chests/classic_jungle_temple`，2–4 次加权抽取。常见骨头和腐肉，较少铁金，钻石、绿宝石和马具较稀有。不包含竹子或现代盔甲纹饰。发射器保留原版箭矢战利品表。

## 验证范围

- Java 原生回归探针：种子 1030 的固定采样点中，120 个雨林点保持不变，新增 94 个从普通森林转为经典丛林的点；其他旧群系保持一致。保留早期维度解码、既有旧界区块生成和矿石/物品回归。
- 隔离的 NeoForge GameTest 使用真实数据注册表及 PRIM 生成器，在种子 1030 找到合法神庙候选 `X=-4393, Y=71, Z=2137`。测试服默认不启动 PRIM 维度；候选检查使用该维度的生成器和配置，方块、战利品和机关则在隔离的测试世界验证。
- **GameTest 通过（1/1）**：普通树与 2×2 巨树可在 PRIM 草上生成；藤蔓、蕨、短草、可可附着及 PRIM 西瓜片正常掉落。神庙按区块切片放置，测试范围内没有遗留原版苔石、圆石或圆石楼梯。两个箱子可解析并获得战利品，两个绊线分别发射并消耗一支箭，两个外侧拉杆按正确顺序操作会打开隐藏入口；结构件和四个容器标记通过 NBT 往返。复跑：`gradlew --offline -PprimJungleGameTest runJungleTest`。
- **构建与资源通过**：`gradlew --offline build` 生成 [relict-0.2.0.jar](build/libs/relict-0.2.0.jar)，发布包不含 GameTest 测试类。世界生成与数据包严格校验为 0 警告（验证副本补入引用的原版配置，未打包重复资源）。模型检查解析 116 个模型、63 张贴图及 20 个本轮相关双语键。
- 无客户端实机渲染验收，未打开、重写或重新生成正式存档。此次先前崩溃的修复独立验证：展示活塞不再读取原版 `extended`，两个展示块的六向放置、遮挡与窒息判定通过回归测试。

新世界可用 `/execute in relict:old_world run locate biome relict:classic_jungle` 和 `/execute in relict:old_world run locate structure relict:classic_jungle_temple`。现有客户端需要重启后才会载入这一版。
