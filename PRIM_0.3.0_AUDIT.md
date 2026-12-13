# PRIM 0.3.0 开发与验收

Minecraft Java 1.21.1 · NeoForge 21.1.219 · Java 21

**本版本请新建世界。** 旧世界的高度、逻辑高度及噪声配置已扩到 256，既有 128 格存档没有迁移流程。

- [可分发 JAR](build/libs/relict-0.3.0.jar)，SHA-256 `beacd0e41a6aabb8b837c5526aa675fdbf4e0ba93ed0fe0acfe52035cb5e6769`
- [本地历史资源包](research/historical_assets/PRIM-Historical-Local.zip)，本次文件 SHA-256 `c547fa0cc4f149219f346684c1a1b726e4598b5478c3a62fa580ac4b12409c60`
- [实机截图汇总](build/tmp/prim030-client-final/screenshots-overview.png) · [客户端日志](build/tmp/prim030-client-final/client.out.log) · [GameTest 日志](build/tmp/prim030-final-gametest.log) · [发布构建日志](build/tmp/prim030-final-build.log)

## 一、历史客户端与原始资源

官方条目从 Mojang 版本清单取得元数据并验证 SHA-1，客户端验证 Mojang 提供的 SHA-1、字节数和 ZIP 完整性。已存在的客户端直接复核。Indev 按已确认的社区归档 SHA-256 校验。 [Mojang 版本清单](https://piston-meta.mojang.com/mc/game/version_manifest_v2.json) · [完整来源与校验记录](research/historical_assets/archives.json)

| 客户端 | 来源 | SHA-256 |
| --- | --- | --- |
| 15w14a | Mojang CDN | `82f24f74d7649f0d0e82cc1ab31079c4d5996e6330a9f7b1cf91eec9ec77522e` |
| 1.5.1 | Mojang CDN | `e3164ae3a18954b0e09aefa20afd9c6713d9ca3b63d603fc8ae2502026149922` |
| in-20100129-1452 | Omniarchive | `f39c5299a37a1b5a7f8f5d9160a9593b69b824f1ab357436a9c374bb8aae9e82` |
| 24w14potato | Mojang CDN，本轮下载 | `0eac7b2f40c4be96315f49ba20f659776664713af463b9419e30b56deb62bedc` |
| 25w14craftmine | Mojang CDN | `8454da4ace0ed1cfa677032ab7a1d56316db168110e54863b3cbc9b030e413e6` |
| Minecraft 2.0 Blue、Purple | Omniarchive，两次客户端读取均超时 | 无可验证的完整文件 |

2013 年 2.0 暂无可核对的客户端。燃尽火把仍用兼容材质，钻石鸡和红石虫继续使用当前渲染。粉红凋灵可载入核实过的 15w14a 原图，2013 年版本的原图与颜色逻辑仍未验证。 [社区归档版本目录](https://www.omniarchive.net/archive/java/client/april-fools/)

### 提取和模型映射

- **爱之傀儡**。15w14a `assets/minecraft/textures/entity/iron_golem.png` 为 128×128 原图，原字节覆盖 `assets/relict/textures/entity/love_golem.png`。1.21.1 铁傀儡模型的头部、躯干、手臂与腿部 UV 在实机中正确，保留原表情、心形、藤蔓和明暗。旧兼容图偏浅且有简化面部，开发客户端当前读取的 PNG SHA-256 为 `2976693490280a479e335bbac8b9f6cfc2595b0e5c64971f77ce0743b4641a8b`。 [0.2.0 兼容图实拍](build/tmp/prim-fix-standalone/screenshots/love-golem.png) · [15w14a 原图实拍](build/tmp/prim030-client-final/screenshots/love-golem-original.png)
- **粉红凋灵和黑曜石船**。15w14a 的 64×64 `entity/wither/wither.png`、64×32 `entity/obsidian_boat.png` 和 16×16 `items/obsidian_boat.png` 原字节覆盖本地包。开启包时船用原图与经典船模型，独立 JAR 沿用之前恢复的黑曜石船身。
- **齿轮和箭袋**。Indev 的 `misc/gear.png` 32×32 外轮、`misc/gearmiddle.png` 16×16 轴心，按已核对的旧版采样组成 64 帧，分别验证正向和反向帧序。Indev 图集切出的 16×16 箭袋与 1.5.1 单独 PNG 的 RGBA 一致。点燃火把来自 1.5.1 的 `textures/blocks/torch.png`。
- **浮岛**。直接提取 24w14potato 的 12 张材质，包含 `potone`、`terredepomme`、薯皮草与腐化薯皮草顶面／侧面、马铃薯茎侧面／端面、树叶、芽、强韧根系及烤马铃薯砖。茎原图是 16×80 动画条，保留 10 刻及插帧的原元数据。树叶以 Fields 群系叶色 `#218F46` 着色。本地包还加载历史 `template_roots` 模型。提取了该版本的地形、Fields／Corruption、树木和村庄样本供考据。 [Mojang 愚人节快照说明](https://www.minecraft.net/en-us/article/poisonous-potato-update) · [原图尺寸与哈希](research/historical_assets/asset-ledger.json)
- **奖杯参考**。25w14craftmine 可查到 `mob_trophy` 方块模型、战利品和奖杯房间模板。本轮复用 PRIM 已有渲染器、数据组件和奖杯系统。

### 本地自动加载

`gradlew.bat --offline runClient` 会先运行 `preparePrimHistoricalPack`，从缓存生成 `build/prim-local/PRIM-Historical-Local.zip`，并把它注册为高优先级的开发资源包。初次缺少基础客户端时由 `tools/fetch_prim_historical_clients.py` 查询和下载。脚本使用 Python 3 与 Pillow。需要直接查看可分发版本的外观时，启动参数为 `-PprimNoHistoricalPack`。普通玩家也可以把本地生成的 ZIP 放入实例的 `resourcepacks` 后启用。

客户端日志确认 `relict/historical-local` 已加载并实际提供傀儡贴图。发布包包含可分发兼容材质，ZIP 核对确认本轮原始 PNG、客户端 JAR、历史包与 QA 类未进入发布 JAR。

## 二、旧世界高度

维度仍使用 `relict:old_world`。最低 Y=0，最高可放置 Y=255，海平面为 63。噪声与维度逻辑高度均为 256。旧生成器只在 Y=0–127 写入 Beta 地形、表层和旧洞穴，完整的高度采样柱在 128–255 返回空气，交给玩家及高空结构使用。

实际测试维度接受 Y=255 的方块，拒绝 Y=256，在无阻挡的位置获得 15 级天空光。12 根采样柱（含远境区域）逐格比对旧低层地形，基准地表高度一致。旧要塞、丛林神庙和实心砖块金字塔的现有回归继续通过。旧照片、相册、村庄、矿井、实体和地下生成流程沿用原有实现。

## 三、生物奖杯

PRIM 创造栏直接列出既有白名单的 25 种基础奖杯。每个组件写入各自生物 ID，默认草级、普通。创造模式手持奖杯潜行右键打开编辑器，可翻页选择生物、循环五个等级、切换闪光、预览并应用。服务器直接验证游戏模式，操作绑定打开时的物品实例和手位。切换手持物或转为生存后，原菜单不能提交修改。

管理命令需权限等级 2，支持生物、等级和闪光参数补全。

```mcfunction
/prim trophy give @s relict:red_dragon diamond true
```

等级可填 `grass`、`stone`、`gold`、`diamond`、`netherite`。原有 10% 掉落、100／50／25／5／1 权重、独立 1% 闪光、模型、声音及放置和破坏逻辑沿用。250 种组合通过物品存档与网络编码往返，实际客户端的红龙编辑结果由集成服务端写回手持物。双客户端联机的目视同步尚未验证。 [编辑器实拍](build/tmp/prim030-client-final/screenshots/trophy-editor.png)

## 四、毒马铃薯浮岛

`relict:potato_island` 使用原版随机分散结构集，间距 112 区块（1792 格）、分隔 48 区块、盐值 24142024。只接受 PRIM 旧世界生成器，主岛和附岛的保守边界逐格检验海洋群系格点。主岛参考基准顶面 Y=177–200，随噪声起伏；主岛约 68–90 格直径，搭配 2–4 个大小不同的附岛。主体最低 Y=132，全部部件留在建造高度内。浮岛按每区块的边界写入，中心、半径和形状种子随部件保存。

主岛有马铃薯石、马铃薯土、薯皮草、腐化区、马铃薯树和芽。中心较平坦的区域有小型烤马铃薯砖遗迹，宝箱使用 `relict:chests/potato_island`，可得毒马铃薯、烤马铃薯砖、芽、可攀爬的根系及少量已有收藏物。岛下根系延伸到海平面，整条攀爬线路在测试中连续。实机生存玩家沿天然根系从 Y=65 上升到 Y=68.11。海面仰望和 Y=128 附近以上逐步延长旧世界雾距，让高空岛屿从海面可见。地下虚空雾继续走原有高度曲线。

| 种子 | 候选区 | 海洋中心 | 有效浮岛群 | 附岛总数 | 部件包围盒 Y | 全部候选规划耗时 |
| --- | ---: | ---: | ---: | ---: | --- | ---: |
| 0 | 81 | 15 | 6 | 21 | 63–221 | 28.18 ms |
| 1030 | 81 | 30 | 26 | 67 | 63–235 | 75.71 ms |
| 20261112 | 81 | 38 | 27 | 85 | 63–234 | 76.15 ms |

耗时来自同一次 GameTest 的规划阶段。跨区块测试检查相邻切片、地层连续、根系不改动下方海水、宝箱战利品和重复放置保护，结构件通过 NBT 往返。种子 1030 的实机样本起点 X=-880、Z=336，主岛中心 X=-872、Y=200、Z=344，由自然生成取得。尚未做长时跑图的 TPS、三种子逐岛实机巡查或跨整个高度的生存攀爬实跑。

[海面仰望](build/tmp/prim030-client-final/screenshots/island-from-sea.png) · [岛群俯览](build/tmp/prim030-client-final/screenshots/island-group.png) · [遗迹入口](build/tmp/prim030-client-final/screenshots/island-ruin.png) · [遗迹宝箱](build/tmp/prim030-client-final/screenshots/island-chest.png) · [生存攀爬](build/tmp/prim030-client-final/screenshots/island-root-climb.png)

本轮 PRIM 新设计是岛群布局、遗迹及可攀爬的海面路线。下轮 Mega Spud 可用独立部件扩展现有结构类型，需先确定竞技场占地、生成权重、入口与撤退路线、Boss 状态保存和战利品，再在固定种子和多人环境验证。本轮没有增加独立毒马铃薯维度、Boss 或 Floatater 行为。

## 五、构建与改动清单

- `gradlew.bat --offline build` 成功并生成 0.3.0 JAR。JAR 和本地 ZIP 通过 CRC 检查，版本号、256 格配置、原图隔离和双向动画序列已从实际文件核对。
- `gradlew.bat --offline -PprimJungleGameTest runJungleTest` 通过 **52 项 GameTest**。七张 0.3.0 截图均由真实客户端截图功能保存，另有一张 0.2.0 傀儡实拍用于对照。
- 历史资源与版本涉及 `build.gradle`、`gradle.properties`、`DevHistoricalPack.java`、`tools/fetch_prim_historical_clients.py`、`tools/prepare_april_historical_pack.py` 以及本地归档和输出。
- 扩高涉及 `OldWorldChunkGenerator.java`、`dimension_type/old_world.json` 和 `worldgen/noise_settings/old_world.json`。高空视距涉及 `OldWorldFogEvents.java`。
- 奖杯涉及 `AprilContent.java`、`MobTrophy.java`、`PrimContent.java`、`MobTrophyRenderer.java`、`MobTrophyMenu.java`、`MobTrophyCommands.java`、`MobTrophyScreen.java` 及中英语言文件。
- 浮岛涉及 `RelictMod.java`、`PotatoIslandBlocks.java`、`PotatoIslandStructure.java`、`PotatoIslandClient.java`、`tools/generate_potato_island_resources.py`、`potato_island` 结构与宝箱表、`potato_islands` 结构集、九种主题方块的模型与掉落、相应 PNG 和攀爬及工具标签。
- 测试涉及 `Prim030HeightGameTest.java`、`Prim030TrophyGameTest.java`、`Prim030IslandGameTest.java`、`Prim030ClientQa.java`、`HistoricalFeaturesGameTest.java` 和 `HumanLifeGameTest.java`。
