# PRIM 0.2.0 修复审计

Minecraft 1.21.1 · NeoForge 21.1.219 · Java 21 · Windows

## 交付文件

- [独立模组 JAR](build/libs/relict-0.2.0.jar)
- [本地历史资源包](research/historical_assets/PRIM-Historical-Local.zip)
- [修复前、独立 JAR、开启历史包的游戏内对照](build/tmp/prim-fix-evidence/before-standalone-history.png)
- [历史资源来源与原始 PNG 校验值](research/historical_assets/asset-ledger.json) · [历史客户端归档清单](research/historical_assets/archives.json)
- [最终构建日志](build/tmp/prim-fix-build.log) · [最终 GameTest 日志](build/tmp/prim-fix-gametest.log)

| 文件 | SHA-256 |
| --- | --- |
| 修复前 `relict-0.2.0.jar` | `953d52706b90341bc268bafe84e1986a5447dc933e4b1d1fd5a5a96e3e3f041b` |
| 新 `relict-0.2.0.jar` | `adf6e24e5728ff3da50b015172be3c603d373c3c1be4aec1961c2ffa1e2d46ed` |
| 本次生成的 `PRIM-Historical-Local.zip` | `88931bea35d449b66086f0ea767c99eaeb6d523871f0f707f6739b1406be20a7` |

## 历史资源

独立版九张 PNG 由本轮手工定义的像素和 UV 绘制脚本重建。核对了原始像素布局、色板、透明区域和当前实体展开图。独立图像保留可辨认的历史特征。原版 PNG 只由本地生成器读入资源包，实际 JAR 未混入这些原始 PNG、本地归档或测试类。

| 内容 | 修复前 | 独立 JAR | 本地历史资源包 |
| --- | --- | --- | --- |
| Indev 箭袋 | 原版皮革 | 16×16 斜置皮箭袋，带缝线、箭羽和透明外沿 | `in-20100129-1452.jar` 的 256×256 `gui/items.png` 中裁出 16×16，RGBA 逐像素等于 1.5.1 单独的箭袋 PNG |
| Indev 齿轮 | 已有动画条与方块模型 | 32×32 八齿外轮配 16×16 固定轴心，输出 16×16 图标及双向动画。相邻墙面使用原有方向规则 | Indev 的 `misc/gear.png`（32×32）和 `misc/gearmiddle.png`（16×16），按历史采样算法生成双向动画及首帧图标 |
| 粉红凋灵 | 普通凋灵纹理回退 | 专用 64×64 纹理，粉色头部和肋条与现有一至三头模型 UV 对齐 | 15w14a 客户端 `textures/entity/wither/wither.png` 的 64×64 粉色素材。2013 归档未取得，跨版本像素一致性未验证 |
| 爱之傀儡 | 普通铁傀儡纹理回退 | 128×128 浅粉色石质躯体、胸前爱心与藤蔓，按现有铁傀儡 UV 绘制 | 15w14a 客户端 `textures/entity/iron_golem.png`，128×128 |
| 黑曜石船 | 普通黑曜石图标与简易船身 | 16×16 深紫船形图标和 64×32 独立船身 UV，实体使用完整船模型 | 15w14a 客户端 `textures/items/obsidian_boat.png`（16×16）和 `textures/entity/obsidian_boat.png`（64×32） |
| 燃尽的火把 | 临时组合材质 | 16×16 焦黑火把，手持图标、立式和墙面模型共用 | 已有 1.5.1 原版 16×16 火把可覆盖点燃状态。燃尽态继续用兼容图，缺少 2013 Minecraft 2.0 原始贴图。 [历史出处](https://minecraft.wiki/w/Torch_%28Burnt-out%29) |

15w14a 路径以 `assets/minecraft/` 为根。两种齿轮素材都定义 64 帧且每刻切换一次，反向序列是 0、63 至 1。历史条有 64 张不同像素画面，独立条因 16×16 取样得到 61 张不同画面，仍按 64 帧循环。

### 本地重建与启用

安装 Python 3 和 Pillow。在项目根目录运行以下命令。默认来源需要本地合法取得的 `in-20100129-1452.jar`（也支持 `in-20100128-2304.jar`）、`1.5.1.jar` 和 `15w14a.jar`。

```powershell
python tools/prepare_april_historical_pack.py --source-dir research/historical_assets --output research/historical_assets/PRIM-Historical-Local.zip
```

把生成的 ZIP 原样放进目标 Minecraft 实例的 `resourcepacks` 文件夹，在游戏「选项 → 资源包」中启用，并将它排在其他覆盖 PRIM 外观的包之上。它使用资源包格式 34 和当前 `relict` 资源路径。脚本支持从本地可选的 `2.0-purple.jar` 或 `2.0-blue.jar` 识别尺寸匹配的专用 PNG。这一可选路径缺少真实样本，尚未实测。生成的包仅供本地使用。

## 战利品与奖杯

粉红凋灵的实体战利品固定为 **1 份糖**。战利品表不含下界之星条目和抢夺函数，抢夺 III 的 64 个种子全部得到且只得到 1 份糖。普通凋灵的战利品、粉红凋灵喂糖成长、治疗和促进植物生长逻辑保持原样。粉红凋灵仍然符合原有奖杯规则。

白名单共 **25 项**。新增巨人和活猪人，前者在旧世界生物群系生成，后者由下界反应核生成。奖杯为两者选用对应的原版生物音效。Herobrine 是会因接近或超时而消失的目击事件，原行为有意不给奖励。船、采矿 TNT 和相机是功能实体。Wobbly Steve 使用现有 `relict:human`。

| | | |
| --- | --- | --- |
| `relict:old_zombie` | `relict:old_skeleton` | `relict:old_cow` |
| `relict:old_pig` | `relict:old_chicken` | `relict:old_sheep` |
| `relict:classic_spider` | `relict:classic_cave_spider` | `relict:classic_wolf` |
| `relict:moobloom` | `relict:human` | `relict:human_npc` |
| `relict:low_head_steve` | `relict:village_guard` | `relict:mine_sprite` |
| `relict:iceologer` | `relict:red_dragon` | `relict:wildfire` |
| `relict:old_zombie_pigman` | `relict:living_pigman` | `relict:giant` |
| `relict:pink_wither` | `relict:diamond_chicken` | `relict:redstone_bug` |
| `relict:love_golem` | | |

沿用玩家击杀 10%、草／石／金／钻石／下界合金权重 100／50／25／5／1、独立 1% 闪光、微缩模型和右键声音。生物 ID、等级与闪光数据在方块、更新数据和破坏掉落之间保留。已有注册 ID、世界生成和存档数据结构保持原样。

## 构建、回归与实机

- `gradlew.bat --offline build` 成功。实际 JAR 的 ZIP 校验通过，1062 个 JSON 和动画元数据均可解析。480 份 PRIM 模型与方块状态及 8 份历史包模型的引用均可解析。最终 JAR 中九张 PNG 的尺寸及内容与用于拍摄的开发资源一致。
- `gradlew.bat --offline -PprimJungleGameTest runJungleTest` 通过全部 **45 项必跑 GameTest**，包括原有 41 项和本轮 4 项。保留两个日志以便复核。
- 钻石鸡以 1,000 个可复现样本执行到期分支，得到 489 次钻石、461 次青金石、50 次爆炸。加速运行 11,999 刻计时，验证独立计时、存取前后的产出边界、普通鸡下蛋及拒绝繁殖。长期在线服务器产出尚未实跑。
- 红石虫在旧世界测试区单刻跑完 64 次电路脉冲，最终样本约 9.94 ms。确认强度 15 上升沿、局部上限 6、恒定信号 25 刻无新增和更新能正常返回。尚未做生产规模的长时 TPS 压测。
- 黑曜石船验证深水下沉、玩家上下船、船体免疫熔岩伤害、乘客仍会受到熔岩伤害、船实体保存重读及掉落物类型。开启历史包时重新打开测试存档副本并渲染船。联网位置同步和真人乘客持续接触熔岩尚未验证。
- 齿轮验证既有六面安装、多面相邻支撑、支撑移除、破坏掉落，以及只保存 `facing` 的旧方块状态。两种纹理的正反向帧序列已核对，实机对照显示齿轮安装效果。尚未独立测量大量齿轮的长时动画开销。
- 箭袋的既有回归覆盖 64 支容量、开袋拆堆叠、弓与弩的取箭、无限附魔、弩多重射击、数据序列化及丢弃、死亡和过期菜单的防复制路径。已拍摄背包、手持和地上掉落物。双客户端箭袋同步尚未验证。
- 奖杯验证未知 ID 回退、闪光、红龙、巨人、活猪人、旧人类及 Wobbly Steve 的实机模型。60 个奖杯同屏可见，历史包阶段从测试存档副本重新读取。40 次短采样的帧耗时中位数，独立模式由 5 个的 1.13 ms 升至 60 个的 1.75 ms，历史包模式由 1.00 ms 升至 2.04 ms。对应 JVM 已用堆分别为 515／517 MiB 和 544／398 MiB，包含同进程服务端且受垃圾回收影响。模型缓存逐项命中、长期内存趋势和实际多人 FPS 尚未独立量测。
- 基线、独立资源和历史包三轮均使用真实客户端画面。修复后两轮各保存 11 张图，包含六项内容的世界视图、背包中的箭袋／齿轮／船／燃尽火把，以及奖杯。其余物品的手持与掉落效果通过共用物品模型和引用校验覆盖，未逐项单独实拍。日常游戏存档未用于测试。

关键实拍见 [箭袋手持](build/tmp/prim-fix-standalone/screenshots/quiver-handheld.png)、[独立版背包](build/tmp/prim-fix-standalone/screenshots/inventory-icons.png)、[历史包背包](build/tmp/prim-fix-history/screenshots/inventory-icons.png)、[60 个奖杯同屏](build/tmp/prim-fix-standalone/screenshots/trophy-stress-60.png)。

## 修改文件

- `src/main/java/com/foam/relict/client/AprilRenderers.java`
- `src/main/java/com/foam/relict/april/MobTrophyBlockEntity.java`
- `src/main/resources/data/relict/loot_table/entities/pink_wither.json`
- `src/main/resources/data/relict/tags/entity_type/trophy_subjects.json`
- `src/main/resources/assets/relict/models/block/` 下的 `burnt_out_torch.json`、`burnt_out_torch_wall.json`
- `src/main/resources/assets/relict/models/item/` 下的 `burnt_out_torch.json`、`classic_quiver.json`、`obsidian_boat.json`
- `src/main/resources/assets/relict/textures/block/` 下的 `burnt_out_torch.png`、`classic_gear.png`、`classic_gear_reverse.png`
- `src/main/resources/assets/relict/textures/item/` 下的 `classic_gear.png`、`classic_quiver.png`、`obsidian_boat.png`
- `src/main/resources/assets/relict/textures/entity/` 下的 `love_golem.png`、`obsidian_boat.png`、`pink_wither.png`
- `tools/bake_april_compat_textures.py`
- `tools/prepare_april_historical_pack.py`
- `tools/gametest/java/com/foam/relict/qa/AprilClientQa.java`
- `tools/gametest/java/com/foam/relict/qa/PrimFixGameTest.java`
- `research/historical_assets/` 下本地生成的 `PRIM-Historical-Local.zip`、`asset-ledger.json`、`gear-placeholder-62.png`、`gear-placeholder-63.png`、`indev-comparison.png` 与中间像素核对图 `prim-fix-texture-comparison.png`
- `PRIM_0.2.0_FIX_AUDIT.md`

构建产物、测试存档、日志和截图位于 `build/`。当前目录无 Git 元数据，修复前的审计与 JAR 用于对照。
