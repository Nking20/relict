# PRIM 0.4.0 毒马铃薯冒险更新审计

Minecraft Java 1.21.1 · NeoForge 21.1.219 · Java 21 · Mod ID `relict`

- [发布 JAR](build/libs/relict-0.4.0.jar) · SHA-256 `31a40f1ceb1117c9749f657ef7eb92a05b49b965a5f95b3bd3641c1b8563d693`
- [只供本地使用的历史资源包](research/historical_assets/PRIM-Historical-Local.zip) · SHA-256 `f66543eb71ff2cdc10db5cc187475acf7772e8f9101b753993ed3960e865bb20`
- [实机截图汇总](build/tmp/prim040-adventure-screenshots.png) · [构建日志](build/tmp/prim040-release-build.log) · [GameTest 日志](build/tmp/prim040-release-tests.log)

补齐薯蝠、毒马铃薯僵尸、毒鳍台阶、瘟疫鲸台阶、薯巨头和马铃薯村民的刷怪蛋。六种都注册到 PRIM 主分类和原版刷怪蛋分类。前五种配色取自 `24w14potato`，马铃薯村民使用单独配色。已核对 JAR 内的六份模型和中英文名称，构建成功，54 项 GameTest 通过。刷怪蛋操作和外观尚未实机检查。 [补测构建日志](build/tmp/prim040-eggs-build.log) · [补测 GameTest 日志](build/tmp/prim040-eggs-tests.log)

## 原始客户端依据

复用并核对本地官方 `24w14potato`。客户端 `version.json` 的版本 ID 为 `24w14potato`、世界版本为 3824。JAR SHA-256 为 `0eac7b2f40c4be96315f49ba20f659776664713af463b9419e30b56deb62bedc`。直接读取结构配置、NBT 尺寸和方块调色盘，并检查类中的注册、血量阈值和行为。 [Mojang 客户端](https://piston-data.mojang.com/v1/objects/b3be1d7926319d4d58f3d8f25d648bf7d1e43970/client.jar) · [官方快照说明](https://www.minecraft.net/en-us/article/poisonous-potato-update) · [本地资源清单](research/historical_assets/asset-ledger.json)

| 内容 | 24w14potato 证据 | PRIM 实现与差异 |
| --- | --- | --- |
| 浮岛 | `worldgen/noise_settings/potato.json`、`biome/fields` 与 `biome/corruption` | 沿用既有 PRIM 海洋上空浮岛生成器，增加岛屿用途、登岛出口和地表路径。256 格维度、海平面 63 保持原有配置 |
| 马铃薯村庄 | `structures/village/potato/`、`plains_masons_house_1.nbt`，含马铃薯板、茎、楼梯、门与工作方块 | 四屋、道路、农田、灯、战利品和一次性居民。屋顶和房架使用马铃薯建材，门及部分家具复用现代对应物。岛内排布是 PRIM 重建 |
| 马铃薯矿井 | `worldgen/structure/mineshaft_potato.json` 采用独立 `potato` 矿井类型 | 降阶入口通往连接矿道，以马铃薯板、茎支撑，设轨道、宝箱、洞穴蜘蛛刷怪笼。采用 PRIM 独立矿道布局 |
| 废弃 Portatol | `ruined_portatol/portal_1.nbt` 为 6×10×6，含 Taterstone、焦／过期烤薯砖部件及 Pedestal | 用 Taterstone、焦烤马铃薯砖和原尺寸底座模型重建残破框架。持毒马铃薯点底座显示休眠提示，旧世界没有跨维度传送 |
| 角斗场 | `worldgen/structure/colosseum.json` 是 Jigsaw，大小 6、最大中心距离 80。中央池模块 24×11×24，入口模块 5×15×24，中央顶模块 24×2×24。NBT 含独立 Mega Spud、瘟疫鲸及毒鳍刷怪笼模块 | 独立 130×128 格基座，63×63 格场地、接近原模块宽度的 23×23 水池、中央台、两侧看台、塔楼、阶梯和带刷怪笼的地下迷宫。尺寸与通路按高空安全和第 8–10 阶段需求重建，整套原版 Jigsaw 未移植 |
| Mega Spud | `cjc`、`cjc$e` 核对 1024 生命、5 护甲、阈值、体型、护盾和召唤。原版低于当前阈值时推进一阶段，完整波次可能由内部队列分批产生 | 按血量推进，单次伤害钳制在下一阈值之下。安全位置可用时立即尝试完整波次，失败槽位在战斗范围内有限重试。渲染采用原皮和原版参考的流动护盾。按阶段同步实际碰撞箱，并为历史纵向拉伸调整 PRIM 实体高 |
| 马铃薯之眼 | `recipes/potato_eye.json` 为一枚毒马铃薯合两枚眼。`cvb` 在不同维度使用不同结构标签 | 合成不变。仅在 PRIM 旧世界查询有效的 `relict:potato_colosseum` 起点，普通岛不会命中。复用原版飞行、掉落和约 20% 破碎逻辑，查找失败保留物品 |
| 法杖与奖励 | `cvg` 对堆肥桶尝试放置传送门，`loot_tables/entities/mega_spud.json` 由玩家击败时掉法杖，另有 `potato/good_plant` 进度 | 史诗法杖与独立可展示纪念章一同掉落。堆肥桶交互发粒子并授予对应进度。旧世界 Y≥128 时使用法杖有短暂抬升和缓降，冷却 20 秒，无永久放置和跨维度效果 |

开发客户端自动启用本地包。其新资源包括马铃薯板、底座、Taterstone、焦烤砖，Mega Spud、Batato、毒马铃薯僵尸、两种台阶、薯村民贴图，以及法杖、眼和 19 个历史 OGG。发布包使用可分发兼容资源或 1.21.1 已有贴图，未嵌入本地客户端、历史资源包或本轮提取的原始音画。

### 生物与生成范围

- Batato 使用原始 32×32 皮肤和蝙蝠运动，在矿井和腐化点随结构生成一次。
- 毒马铃薯僵尸使用原始 64×64 皮肤，攻击部分僵尸类目标，转换只在旧世界高空、低于局部数量上限且通过概率判定时发生。每个个体最多转化一次，转化产物不能继续感染。
- 毒鳍台阶使用 0.85×0.425 的碰撞体和扁平守卫者外观。历史类 `ciy` 和 `ciy$a` 区分光束期间的中毒与命中时的凋零，PRIM 保留这一区别。迷宫刷怪笼可生成毒鳍。
- 瘟疫鲸台阶使用原始 1.9975×0.99875 碰撞体、扁平远古守卫者外观、60 刻光束及原生挖掘疲劳。两种台阶会寻找同种个体叠乘。两种实体使用现有守卫者激光渲染，光束图案未独立移植。
- 薯村民复用村民 AI、职业和交易，使用原版薯村民基础贴图。Mega Spud 在角斗场由持久化标记触发。其余毒马铃薯生物没有加入原版或旧世界的通用群系刷怪表。

## 浮岛密度与区块

结构集从 112／48 区块改为 72／32 区块；候选按普通岛 9、角斗场岛 1 的权重选择。普通主岛基准 Y=174–201，底面不低于 Y=132，兼有田野、腐化、村庄、矿井四类用途。附岛 3–6 座。所有岛中心要求旧世界海洋，主岛轮廓采样至少 72% 海洋，附岛至少 40%。根系终点核对海平面和历史金字塔／坐标墙。各结构向当前区块裁切写入，重载复用结构起点。

用同一片 X/Z=[-6144,6144) 的窗口，每种子面积约 151 平方千格，复现 0.3.0 的候选与严格海洋筛选，再按 0.4.0 实际放置顺序比较。

| 种子 | 0.3.0 有效／候选 | 0.4.0 有效／候选 | 田野 | 腐化／传送门 | 村庄 | 矿井 | 角斗场 | 最小中心间距 | 主岛平均海洋采样 | 规划总耗时 |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| 0 | 3／45 | 21／113 | 6 | 7 | 4 | 1 | 3 | 896.1 格 | 99.1% | 93.39 ms |
| 1030 | 10／49 | 31／111 | 9 | 6 | 8 | 3 | 5 | 648.3 格 | 98.4% | 99.05 ms |
| 20261112 | 15／45 | 44／112 | 12 | 11 | 9 | 7 | 5 | 703.5 格 | 98.8% | 128.96 ms |
| 70966941 | 7／45 | 20／114 | 4 | 5 | 7 | 3 | 1 | 780.2 格 | 97.7% | 59.17 ms |
| -6101731113 | 9／45 | 37／113 | 11 | 11 | 3 | 8 | 4 | 630.3 格 | 98.1% | 97.45 ms |
| 2077315184321 | 9／46 | 30／111 | 11 | 4 | 2 | 11 | 2 | 758.8 格 | 98.1% | 75.21 ms |

合计 53→183 组，约 3.45 倍；每百万平方格 0.0585→0.202 组。有效候选率为 19.3%→27.2%。183 组含角斗场 20 组，占 10.9%。样本有的种子增幅超过目标的 2–3 倍，特别是旧版只有 3 组的种子 0。

规划在这次测试中平均每候选约 0.82 ms。集成服务端首次同步读取五类自然结构的中心完整区块约 390–881 ms，角斗场样本约 445 ms，含邻区生成、加载和光照；一次连续加载五处时出现约 2.96 秒的服务器追帧警告。长时间飞行探索和多人 Boss 战 TPS 未单独压测。田野岛已核查周围区块的持久化地层及遗迹，空中实拍的能见距离受客户端区块加载和雾影响。

## Mega Spud 十阶段

阶段 0 默认满血 1024、护甲 5、体型值 10，无护盾和召唤。下面是默认生命倍率时的严格进入阈值。最后两阶段沿用体型值 1。

| 阶段 | 低于生命阈值 | 波次 | 体型值 |
| --- | ---: | --- | ---: |
| 1 | 1024.0 | 1 鸡 | 9 |
| 2 | 921.6 | 2 犰狳 | 8 |
| 3 | 819.2 | 3 毒马铃薯僵尸 | 7 |
| 4 | 716.8 | 4 蜘蛛 | 6 |
| 5 | 614.4 | 5 流浪者 | 5 |
| 6 | 512.0 | 6 苦力怕 | 4 |
| 7 | 409.6 | 7 猪灵蛮兵 | 3 |
| 8 | 307.2 | 8 恶魂 | 2 |
| 9 | 204.8 | 9 瘟疫鲸台阶 | 1 |
| 10 | 102.4 | 10 巨人 | 1 |

GameTest 逐波验证真实召唤数量和类型、护盾挡伤、清除护盾、阈值与体型，走到最后一击并核对奖励只生成一套。每波核对阶段、体型、护盾和召唤 UUID 的 NBT 往返。另测第一阶段召唤物缺失后经过宽限期解除护盾。自然角斗场实机也走过十波并掉落一根法杖和一枚纪念章。战斗使用测试辅助打出伤害和清除波次，以覆盖完整流程。

Boss 使用史莱姆近战移动和区分阶段的中英文 BossBar。可发射火球，默认只保护其自身与波次引发爆炸所涉及的方块；开启可破坏地形时仍保护黑曜石承重区。角斗场记录生成和击败状态。自然实拍存档的区块 NBT 已读出 Boss UUID、`Populated=true` 与 `Defeated=true`。Boss 生命值由原版实体 NBT 保存，阶段、体型、护盾和波次状态另行保存。和平难度暂停尚未激活的 Boss 和在场 Boss 战斗。多名独立客户端、完整中途退出重进、和平模式来回切换和重新进入区块后的实际表现仍待联机与实机回归。

Mega Spud 加入现有 `relict:mob_trophy`，创造栏 26 种基础奖杯，260 种变体通过编解码回归。统一编辑器、管理指令、正常击杀掉落概率与等级权重沿用，纪念章为独立奖励。

## 实机与验收范围

自然生成试验使用种子 1030，马铃薯之眼定位到实存角斗场，中心 X=-808、Y=173、Z=-3144。客户端拍摄五类岛和四类建筑，并显示自然生成 Boss 的阶段 0、5、10 以及奖品。生存角色从一座自然田野岛的根系下端 Y=65 开始，使用正常跳跃和移动键爬至 Y=187.17 并走出攀爬点；另一次复测中玩家脱离根系后溺水。镜头间使用测试传送，Boss 战使用测试辅助。**从正常远航发现、获取眼，再全程无测试辅助击败 Boss 的生存验收尚未完成。** 瘟疫鲸叠乘、毒鳍独立光束、毒薯僵尸转换与法杖浮空的完整客户端交互也未逐项实测。

- [田野岛](build/tmp/prim040-client-retake/screenshots/01-field.png) · [腐化岛](build/tmp/prim040-client-final/screenshots/02-corruption.png) · [村庄](build/tmp/prim040-client-final/screenshots/03-village.png) · [矿井](build/tmp/prim040-client-final/screenshots/04-mine.png) · [废弃 Portatol](build/tmp/prim040-client-retake/screenshots/05-ruined-portatol.png)
- [角斗场全貌](build/tmp/prim040-client-final/screenshots/06-colosseum.png) · [角斗场内部](build/tmp/prim040-client-final/screenshots/07-colosseum-interior.png) · [初始 Boss](build/tmp/prim040-client-final/screenshots/08-spud-initial.png) · [中段护盾](build/tmp/prim040-client-final/screenshots/09-spud-middle.png) · [最终波次](build/tmp/prim040-client-final/screenshots/10-spud-final.png) · [战利品](build/tmp/prim040-client-final/screenshots/11-spud-rewards.png) · [生存登岛](build/tmp/prim040-client/screenshots/12-survival-landing.png)

`gradlew.bat --offline build` 成功。最终 `gradlew.bat --offline -PprimJungleGameTest runJungleTest` 为 **54/54**。已检查 JAR 版本、ZIP 完整性、新模型引用和历史资源隔离。旧要塞、经典丛林神庙、Infdev 金字塔的结构定义从 0.3.0 JAR 到 0.4.0 JAR 逐字节一致。既有岛屿部件保留旧读写 ID，旧位置的布局由已保存区块决定；本轮验证以新存档为主。

## 修改范围

- 生产 Java 包括 `world/PotatoIslandStructure.java`、`world/PotatoAdventureStructures.java`、`potato/{PotatoAdventure,PotatoMobs,MegaSpud,ArenaAnchor,PotatoRelics}.java`、`client/PotatoAdventureRenderers.java`、`april/MobTrophyBlockEntity.java` 和 `RelictMod.java`。
- 资源包括浮岛结构集和角斗场定义、新方块、图标、模型、音效声明、新生物战利品及宝箱、之眼配方、两个进度、工具及奖杯标签和中英语言。版本在 `gradle.properties` 更新。
- 本地生成使用 `tools/generate_potato_adventure_resources.py` 和 `tools/prepare_april_historical_pack.py`。GameTest 添加 `Prim040GameTest.java`，更新旧数量断言，实拍使用 `Prim040ClientQa.java`。
