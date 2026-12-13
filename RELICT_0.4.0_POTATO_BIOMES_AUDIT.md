# Relict 0.4.0 毒马铃薯地区审计

适用于 Minecraft 1.21.1、NeoForge 21.1.219、Java 21。模组显示名为 Relict，命名空间仍为 `relict`。用新存档验收地区生成。

- [发布 JAR](build/libs/relict-0.4.0.jar) · 1,963,036 字节 · SHA-256 `b50033acee4647be85477bf87bd05ae2f6798c546bfa54330baf6162fc61f5a7`
- [本地历史资源包](research/historical_assets/PRIM-Historical-Local.zip) · 589,372 字节 · SHA-256 `bef42f3ab7311628ad16cc61f036087fd4c408224c8c0347b4d1484f24b5791b`

## 快照依据与本地资源

PCL2 安装的 `24w14potato-Fabric 0.20.1.jar` 与项目归档的 `research/historical_assets/24w14potato.jar` 长度均为 36,407,656 字节，SHA-256 均为 `0eac7b2f40c4be96315f49ba20f659776664713af463b9419e30b56deb62bedc`。内部 `version.json` 显示 `24w14potato`、世界版本 3824。本次复用现有 JAR、PCL2 库和资源索引，原版实拍直接运行 JAR 的 Minecraft 主类。

- 群系来自 `data/minecraft/worldgen/biome/{fields,arboretum,corruption,hash,wasteland}.json`。另核查 `worldgen/noise_settings/potato.json`、`dimension_type/potato.json`、配置及放置特征、结构定义和 NBT 模板。
- 客户端类 `gev$d` 设置云高 112、基础云色 `#DDFFAA`，并定义偏绿的晨昏光晕。雾随亮度的红绿系数是 `0.94 × 亮度 + 0.06`，蓝色是 `0.91 × 亮度 + 0.09`。Relict 在地区内采用这些值，天空及颜色过渡继续使用正常的按群系采样和天气计算。云层与大气适用按位置计算的插值，地区外继续使用旧世界效果。
- 快照腐败区马铃薯树的向上分枝、树冠半径和树高范围可在两个配置特征中核对。旧版整数提供器参数已转换成 1.21.1 的结构。果实吊饰与母株的特殊分枝尚未移植。
- 快照 `bso`、`brv` 和 `brj` 分别提供废土检查、浸水或淋雨判定及中毒效果。Relict 在服务端对位于废土且已淋湿的生物施加 40 刻中毒，已有中毒时等它结束。普通旧世界水域和其他维度不触发此规则。`don`、`cng` 提供恶毒马铃薯激活与投射物参考，Relict 用可见的马铃薯投射物和 5 点基础伤害适配。
- 发布 JAR 使用兼容资源。本地运行由现有脚本生成历史资源包，叠加本地客户端中的贴图和音效。本轮增加 Gravtater、薯皮、道路、农田及危险植物对应的资源映射。动态资源的路径、来源和 SHA-256 见 [本地资源清单](research/historical_assets/asset-ledger.json)。

保留脚本默认输出名 `PRIM-Historical-Local.zip` 以兼容已有流程，游戏内显示为 Relict。可用 `python tools/prepare_april_historical_pack.py` 从项目已有的快照归档重建，普通客户端在资源包菜单选用。开发客户端运行时自动加载。

## 群系、地表与颜色

以下色值为快照群系 JSON 中的原值。植物园没有独立写死的树叶色，由原版温湿度规则计算。地表薯皮草方块采用历史材质，普通草和树叶着色走群系颜色。

| 地貌与注册 ID | 天空 | 雾 | 水 | 水雾 | 草 | 叶 |
| --- | --- | --- | --- | --- | --- | --- |
| 田野 `relict:potato_fields` | `#45FFC2` | `#95DEB7` | `#3FE4A2` | `#0B4D24` | `#5BD053` | `#218F46` |
| 植物园 `relict:potato_arboretum` | `#46FFC6` | `#95DEB7` | `#3FE4A2` | `#0B4D24` | `#5BD053` | 原版叶色查表 |
| 腐败区 `relict:potato_corruption` | `#4CFFE1` | `#14B459` | `#14B459` | `#119B54` | `#166134` | `#119B54` |
| 薯饼荒地 `relict:potato_hash` | `#3BFF90` | `#95DEB7` | `#3FE4A2` | `#0B4D24` | `#5BD053` | `#218F46` |
| 废土 `relict:potato_wasteland` | `#43FFBA` | `#7C7A54` | `#4DE607` | `#3DE607` | `#4DE607` | `#3DE607` |

| 内容 | 快照机制 | Relict 中的落地方式 |
| --- | --- | --- |
| 五种群系 | 独立马铃薯维度的多噪声群系 | 旧世界中的五种注册群系，可用 F3 和 `/locate biome` 辨认。沿用快照温湿度、降水和颜色数据 |
| 田野 | 薯皮草、农田、草类与稀疏树林 | 薯皮草和马铃薯土表层，少量农田、作物、薯芽和马铃薯树。村庄铺设马铃薯路 |
| 植物园 | 多树种选择、马铃薯树和林间设施 | 混合橡树、白桦、云杉、金合欢、樱花、丛林树、大蘑菇和马铃薯树。快照的 park lane 结构未移植 |
| 腐败区 | 腐化表层、孢子、马铃薯树和芽 | 腐化薯皮草、原配色与孢子、带高株的马铃薯林、可攻击的恶毒马铃薯 |
| 薯饼荒地 | Gravtater、稀疏植被与薯皮毒株 | Gravtater 地表、枯灌木、石灰色薯皮柱和顶端恶毒马铃薯。干燥且不降雨 |
| 废土 | 多色薯皮地表、黏液边缘水池、湿身中毒 | 用低频噪声分配对应表层，布置黏液围边水池。普通水进入废土后按群系湿身规则处理 |
| 地形分布 | 快照悬空地形，默认基材 Potone，海平面 0 | 旧世界海平面 63、高度 0–255。保留旧地形密度，在地区内平缓抬升低地。保留普通地形中的洞穴与地下石层 |

## 世界生成与建筑

移除 `relict:potato_islands` 结构集、`relict:potato_island` 结构和旧浮岛生成类。马铃薯相关方块、战利品、实体及资源沿用现有注册 ID。区域以 3200 格为候选单元，中心按种子偏移至多 350 格，低频噪声扭曲外缘和群系分界。半径 540–667 格，边缘平滑在低地抬升时还原旧世界高度。出生点附近仍是普通旧世界。外部高度采样与原旧世界一致，世界生成和客户端位置查询复用同一组群系。

| 建筑与定位 ID | 地貌 | 建筑与适配 |
| --- | --- | --- |
| `relict:potato_village` | 田野 | 四座房屋、相连路网、田地、水渠、村民、宝箱。有限范围整地 |
| `relict:potato_mineshaft` | 五群系 | 有可见下行入口、地下连接巷道、支撑、铁轨、洞穴蜘蛛刷怪笼和宝箱 |
| `relict:ruined_portatol` | 植物园、腐败区、荒地、废土 | 残破薯石结构、底座、战利品。底座保持休眠 |
| `relict:potato_colosseum` | 田野、植物园、腐败区、荒地 | 63×63 战斗场地、院墙和看台、中央水池与平台、可进入的地下迷宫、专用刷怪笼及 Boss 标记 |

四个站点沿用 Relict 原先独立建造的建筑主体，元素和空间尺度按快照模板核对，地形与拼装布局按旧世界调整。其他三个结构集会在角斗场候选区块四格内避让，四类站点会交叉检查 Infdev 金字塔占地。旧要塞、经典丛林神庙、Infdev 砖块金字塔、旧村庄和旧矿井的结构定义与更新前发布 JAR 逐字节一致。

`/execute in relict:old_world run locate structure relict:potato_colosseum` 可改用表中任一结构 ID。马铃薯之眼仅查询旧世界实际有效的角斗场，使用其结构件中心，并保留飞行、消耗和无目标时安全失败。可用一个毒马铃薯合成两枚。

## 生物、战斗与奖励

- 薯蝠和毒马铃薯僵尸使用地区内的自然生成条件。感染发起者和受害者都必须处于马铃薯地区，保留转化概率、局部数量限制和阻断连锁转化的标记。毒鳍能在废土水域及结构内遇到，瘟疫鲸主要来自角斗场。两种台阶保留特殊光束与同种叠乘。村民由村庄标记生成，六种刷怪蛋保留。
- 薯巨头只通过角斗场标记自然生成。默认 1024 生命值、5 护甲、阶段血条、火球、护盾和十波召唤保留。角斗场为召唤物寻找空间，默认保护战斗方块，Boss 与波次状态记录在实体和角斗场标记中。
- 第一次受伤进入第一波，之后依次在低于 90%、80%、70%、60%、50%、40%、30%、20%、10% 生命时进下一波。顺序为 1 鸡、2 犰狳、3 毒马铃薯僵尸、4 蜘蛛、5 流浪者、6 苦力怕、7 猪灵蛮兵、8 恶魂、9 瘟疫鲸、10 巨人。清掉当波召唤物后护盾解除，体型从 10 降至 1。
- 玩家击杀后一次性掉落大法杖和纪念章。法杖对堆肥桶右键授予进度，原有短漂浮与缓降适配为在马铃薯地区使用。独立维度传送仍未开放。统一生物奖杯及五种等级、闪光变体继续适用。

## 实机证据

- [原版 24w14potato 毒马铃薯维度](build/tmp/relict-potato-original-client-qa/screenshots/2026-11-18_17.31.49.png)。
- [普通旧世界](build/tmp/relict-potato-sky-final/screenshots/01-old-world.png)、[田野](build/tmp/relict-potato-sky-final/screenshots/02-fields.png)、[植物园](build/tmp/relict-potato-sky-final/screenshots/03-arboretum.png)、[腐败区](build/tmp/relict-potato-sky-final/screenshots/04-corruption.png)、[荒地](build/tmp/relict-potato-sky-final/screenshots/05-hash.png)、[废土](build/tmp/relict-potato-sky-final/screenshots/06-wasteland.png)。
- [地区边界](build/tmp/relict-potato-sky-final/screenshots/07-region-boundary.png)、[地区夜间](build/tmp/relict-potato-sky-final/screenshots/08-region-night.png)、[地区雨天](build/tmp/relict-potato-sky-final/screenshots/09-region-rain.png)。
- [村庄](build/tmp/relict-potato-regions-final-qa/screenshots/10-village.png)、[矿井](build/tmp/relict-potato-regions-final-qa/screenshots/11-mine.png)、[废弃传送门](build/tmp/relict-potato-regions-final-qa/screenshots/12-portatol.png)、[角斗场全景](build/tmp/relict-potato-regions-final-qa/screenshots/13-colosseum.png)、[角斗场内部](build/tmp/relict-potato-regions-final-qa/screenshots/14-colosseum-interior.png)。
- [薯巨头初始](build/tmp/relict-potato-regions-final-qa/screenshots/15-spud-initial.png)、[第五波](build/tmp/relict-potato-regions-final-qa/screenshots/16-spud-middle.png)、[第十波](build/tmp/relict-potato-regions-final-qa/screenshots/17-spud-final.png)、[胜利和掉落](build/tmp/relict-potato-regions-final-qa/screenshots/18-spud-rewards.png)。
- [胜利后重开存档](build/tmp/relict-potato-regions-final-qa/screenshots/19-arena-reopened.png)。客户端重开后读取了角斗场标记，确认 `Populated=true`、`Defeated=true` 且战场范围内没有重新出现薯巨头。

种子 1030 的实机在旧世界加载了村庄 `(-1464, 83, -1512)`、矿井 `(-1896, 70, -1496)`、废弃传送门 `(-1608, 74, -2040)` 和角斗场 `(-1544, 77, -1656)`。四处首个完整中心区块耗时约 133–274 ms，该样本包含邻区加载、生成和光照。集中切换多个镜头时出现 4.6 秒服务器追帧警告。测试使用真实客户端及自然生成结构，镜头以传送到达，战斗以测试辅助触发伤害和清理波次。

## 多种子统计与构建

每个种子在 X、Z 均为 `[-6400, 6400)` 的窗口中按 32 格采样。面积与中心间距基于采样。各站点计数来自真实结构放置规则、起点群系和地形检查。区块全生成的实测范围见上节。

| 种子 | 地区数 | 单地区面积（格²） | 最近中心间距（格） | 田野／植物园／腐败／荒地／废土（%） | 村庄／矿井／传送门／角斗场 | 采样和选址（ms） |
| --- | ---: | ---: | ---: | --- | --- | ---: |
| 0 | 16 | 829,440–1,306,624 | 2547 | 20.4／20.1／19.6／20.1／19.7 | 15／41／43／23 | 2359.55 |
| 1030 | 16 | 905,216–1,320,960 | 2785 | 20.4／20.3／19.4／20.0／19.8 | 13／39／42／26 | 2417.48 |
| 20261112 | 16 | 893,952–1,299,456 | 2701 | 19.8／20.1／20.2／19.5／20.4 | 15／41／43／27 | 2325.50 |
| 70966941 | 16 | 871,424–1,318,912 | 2620 | 20.1／20.2／20.1／20.2／19.4 | 12／40／42／26 | 2440.69 |
| -6101731113 | 16 | 957,440–1,235,968 | 2612 | 19.0／20.5／19.8／20.8／19.9 | 13／50／37／25 | 2386.13 |
| 2077315184321 | 16 | 924,672–1,308,672 | 2653 | 20.6／19.1／19.9／20.8／19.7 | 10／35／46／24 | 2399.04 |

- `gradlew.bat --offline -PprimJungleGameTest runJungleTest` 通过全部 **52 项**测试。两项退役的旧浮岛测试已移除，旧密度测试改为地面地区测试。十波护盾、体型、召唤数量、逐阶段 NBT 往返和奖励均有回归。 [GameTest 日志](build/tmp/relict-regions-tests-final.log)
- `gradlew.bat --offline build` 成功。核对了发布 JAR 的五群系、四结构、七个新方块及变体模型引用、新增天空客户端类和发布资源隔离。发布构建额外包含最后核对过的道路与农田掉落表，两者均掉马铃薯土。 [构建日志](build/tmp/relict-regions-release-build.log)
- 本地资源包的十份新增纹理逐字节等同于快照原素材。原版和 Relict 使用独立测试目录。 [地区实机日志](build/tmp/relict-potato-regions-final-qa/gradle.out.log) · [天空实机日志](build/tmp/relict-potato-sky-final/gradle.out.log) · [重载日志](build/tmp/relict-potato-regions-final-qa/reload.out.log)

## 待验收与取舍

- 完整无辅助生存流程，以及两名独立客户端同时参与战斗和跨区块同步，尚未达到本轮验收条件。实际生存刷怪率、全部特色生物同屏渲染、奖杯微缩模型以及长期服务器负载也需实机复核。
- 地表生态已经形成，植物园林间道路、腐败区母株、废土完整特征组合以及原始结构的逐模块拼装留待深化。原版独立维度、移动方块和加工系统未纳入本轮范围。
- 本机首次 Relict 客户端出现 GLFW 原生访问冲突，关闭独立快照实例后重试，后续拥有完整的实拍记录。客户端使用测试专用新存档。
