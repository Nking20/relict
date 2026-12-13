# PRIM 愚人节历史内容与 Indev 资源审计

Minecraft Java 1.21.1 · NeoForge 21.1.219 · Java 21 · Mod ID `relict`。

[生产 JAR](build/libs/relict-0.2.0.jar) · [八组实机截图总览](build/tmp/april-qa/screenshots/overview.png) · [Indev 资源对照](research/historical_assets/indev-comparison.png) · [本地历史资源包](research/historical_assets/PRIM-Historical-Local.zip)

## 版本与原始证据

| 内容 | 历史版本 | 已核对的内容 |
| --- | --- | --- |
| Indev 齿轮 | 2010-01-28 首次加入，本轮取样 2010-01-29 14:52 | 从客户端 JAR 导出外轮、中心轴、图集。字节码确认方块 ID 55、图集槽 62／63、相反的每刻步进、单精度正弦查表和透明度阈值。 |
| Indev 箭袋 | 2009 年底加入，2010-01-22 翻转 | 2010-01-29 客户端 `gui/items.png` 零基列 4、行 2，像素裁剪范围 `[64,32,80,48)`。逐 RGBA 像素匹配官方 1.5.1 的独立图标。15w14a 中同名独立图标的 SHA-256 也一致。 |
| 粉红凋灵、钻石鸡、燃尽火把、红石虫 | 2013 Minecraft 2.0 的 Blue、Purple 内容 | 分别尝试了 Internet Archive 和 BetaCraft 的 Blue、Red、Purple 客户端链接，下载超时。历史档案把 Red 的 Super Hostile 模式与 Blue 的新增内容区分开，Purple 结合两者。下列机制以分项档案和项目适配为依据，三个 2.0 构建的代码比对未完成。 |
| 黑曜石船、爱之傀儡 | 2015 `15w14a` | 从 Mojang 版本清单下载并核对官方 SHA-1。船的 JAR 类 `va` 保存 `obsidian`，负浮力分支每刻减少约 0.05 垂直速度，特殊无敌分支允许虚空伤害，高速碰撞跳过木船破裂分支。配方注册类 `abw` 使用两行 `# #`、`###` 与五块黑曜石。爱之傀儡使用当期替换后的铁傀儡图集。 |
| 生物奖杯 | 2025 `25w14craftmine` | 从 Mojang 版本清单下载并核对 SHA-1，检查了奖杯方块模型、方块状态与掉落表。原版掉落表分别复制档位和展示组件。PRIM 将类型、档位、闪光放进同一个组件，使用开放式基座展示。 |

[Omniarchive 客户端目录](https://omniarchive.net/downloads/) · [Indev 齿轮档案](https://minecraft.wiki/w/Gear) · [齿轮帧算法的独立参考](https://github.com/NeRdTheNed/MC-TextureGen/blob/main/mc-texture-gen-impl/src/main/java/com/github/nerdthened/mctexturegen/generators/GearRotationFramesGenerator.java) · [Minecraft 2.0 三构建档案](https://theminecraftwiki.com/wiki/java-edition-20/) · [BetaCraft 存档索引](https://files.betacraft.uk/launcher/assets/versions/) · [Mojang 15w14a 版本元数据](https://piston-meta.mojang.com/v1/packages/e9349d236c0f4b8760f75621b3eaad538055c759/15w14a.json) · [Mojang Craftmine 公告](https://www.minecraft.net/en-us/article/the-craftmine-update)

### 原始文件与授权边界

| 版本 | JAR 内文件 | 尺寸 | SHA-256 前缀 |
| --- | --- | ---: | --- |
| Indev 2010-01-29 | `misc/gear.png` | 32×32 | `a1cf16ff7ffbac14` |
| Indev 2010-01-29 | `misc/gearmiddle.png` | 16×16 | `b7188fd2d8edbed7` |
| Indev 2010-01-29 | `terrain.png` | 256×256 | `c6e9df2e147876a9` |
| Indev 2010-01-29 | `gui/items.png` | 256×256 | `109f4bcc60e7a35c` |
| 1.5.1 | `textures/items/quiver.png` | 16×16 | `1701bed9473dd644` |
| 1.5.1 | `textures/blocks/torch.png` | 16×16 | `eba87b99457ed942` |
| 15w14a | `assets/minecraft/textures/entity/wither/wither.png` | 64×64 | `b59a2f3b3e3d5bc7` |
| 15w14a | `assets/minecraft/textures/entity/iron_golem.png` | 128×128 | `2976693490280a47` |
| 15w14a | `assets/minecraft/textures/entity/obsidian_boat.png` | 64×32 | `07baaad09035dcc7` |
| 15w14a | `assets/minecraft/textures/items/obsidian_boat.png` | 16×16 | `52caa2622b816c33` |

[完整 JAR 来源和校验值](research/historical_assets/archives.json) · [完整贴图校验值](research/historical_assets/asset-ledger.json)

精确历史外观通过本地研究资源包加载。把 `PRIM-Historical-Local.zip` 放进当前实例的 `resourcepacks` 并启用。可用 `python tools/prepare_april_historical_pack.py` 从本地参考客户端重建。公开 JAR 使用当前游戏资源和独立实现，齿轮使用历史轮廓的程序绘制兼容纹理，箭袋临时显示原版皮革图标，黑曜石船使用原版黑曜石材质，粉红凋灵和爱之傀儡使用原版模型材质作为可识别的占位。参考 JAR、原版提取 PNG 和反编译资料留在 Git 忽略的本地研究目录，已核对生产 JAR。燃尽火把的历史材质在 Wiki 有档案，原始文件尚未取得，因此本地包也采用木柄和炭化顶部的兼容模型。[历史方块纹理档案](https://theminecraftwiki.com/wiki/java-edition-history-of-textures/blocks/) · [历史实体纹理档案](https://theminecraftwiki.com/wiki/java-edition-history-of-textures/entities/)

## 玩法

| 内容 | 当前 PRIM 行为 |
| --- | --- |
| 粉红凋灵 | 初始一头，糖引导移动并可喂两次。头数通过实体数据同步，保存时记录为 1～3。最多 300 HP，按亡灵药水规则，使用凋灵声音。每 100 刻治疗附近有视线的受伤生物，范围随头数提高。每轮最多在已加载区域尝试三个骨粉目标，遵守 `mobGriefing`。粉红羊毛上摆盆栽罂粟，再用糖右键召唤。掉落下界之星，另有刷怪蛋。辅助能力采用近身脉冲。 |
| 钻石鸡 | 旧界自然生成的旧鸡在满足局部上限时按默认 7% 机会替换，16×8×16 格扩展范围内最多允许三只已存在的钻石鸡。普通鸡模型和贴图经客户端着色。受击还手，攻击伤害为 4。6000～11999 刻的持久化计时器按 5% 判定爆炸，其余情况等概率产出一枚钻石或一份青金石。拒绝繁殖食物。爆炸强度 2，默认不破坏地形。计时、比例与爆炸强度属于 PRIM 适配值。 |
| 燃尽火把 | 用一支普通火把无序合成一支愚人节火把。立放和墙挂共用同组朝向，随机刻 1/8 机会从亮度 14 变为亮度 0。打火石重新点亮并保留朝向，生存扣 1 耐久。两个状态分别掉落自身。服务端配置可关掉燃尽。 |
| 红石虫 | 蠹虫模型与 AI，着色来自生成时的红石强度并随实体保存。旧界红石线实际升高才触发，基础 1%，以线为中心的约 7³ 区域内每只有效红石虫加 5 个百分点。六只封顶，同区块十刻内最多判定一次，每维度每刻最多八次。提供刷怪蛋。 |
| 黑曜石船 | 五块黑曜石按历史船形合成。单乘客，沿用现代乘客同步和下船处理，水中下沉，船体耐火和岩浆。陆地硬着陆避开木船碎裂逻辑，生存可正常拆回一艘船。15w14a 的船体全伤害免疫与全局岩浆规则属于历史快照行为，PRIM 保留了玩家可回收和现代乘客受环境影响的规则。 |
| 爱之傀儡 | 100 HP，沿用铁傀儡身形和行走动画。目标选择只包含友好行为。用四个铁块搭 T，头顶先放粉红羊毛，手持雕刻南瓜右键羊毛。也可用刷怪蛋。配方入口独立于原版铁傀儡，死亡沿用铁傀儡战利品。 |

[粉红凋灵行为](https://theminecraftwiki.com/wiki/pink-wither/) · [钻石鸡行为](https://theminecraftwiki.com/wiki/diamond-chicken/) · [红石虫行为](https://theminecraftwiki.com/wiki/redstone-bug/) · [燃尽火把行为](https://minecraft.wiki/w/Torch_%28Burnt-out%29) · [15w14a 版本资料](https://minecraft.wiki/w/Java_Edition_15w14a)

服务端 `relict-server.toml` 包含 `diamondChickenChance`（默认 0.07）、`diamondChickenExplosionBreaksBlocks`（默认 false）和 `aprilTorchBurnout`（默认 true）。

## 生物奖杯

玩家在旧界击杀白名单生物，且允许生物掉落时，在掉落事件中判定一次。直接攻击和有玩家归属的投射物都可进入判定。先掷 10% 掉落，再以 100／50／25／5／1 权重选择草、石、金、钻石、下界合金基座，最后独立掷 1% 闪光。原版生物和环境击杀不进入判定。[Craftmine 奖杯规则](https://minecraft.wiki/w/Java_Edition_25w14craftmine)

白名单由 `#relict:trophy_subjects` 管理，共 23 项。

- 旧界生物 `old_zombie`、`old_skeleton`、`old_cow`、`old_pig`、`old_chicken`、`old_sheep`、`classic_spider`、`classic_cave_spider`、`classic_wolf`、`moobloom`。
- 住客与历史遭遇 `human`、`human_npc`、`low_head_steve`、`village_guard`、`mine_sprite`、`iceologer`、`red_dragon`、`wildfire`、`old_zombie_pigman`。
- 新加入的愚人节生物 `pink_wither`、`diamond_chicken`、`redstone_bug`、`love_golem`。

奖杯组件只记录 `subject`、`grade`、`shiny`。三项都相同的物品可以合堆。方块实体保存并同步三项值，破坏时的掉落表复制原组件。五档基座引用当前原版草、石和储存块纹理。客户端显示一个按类型和世界缓存的渲染对象，最多 32 种，超过 32 格由方块实体渲染剔除。对象只用于调用模型渲染，不加入世界或执行 AI。大型红龙额外缩小，未知实体显示屏障图标。闪光在物品和摆放后的模型上都使用附魔光效。

右键播放对应的环境声或已有近似声音，每座一秒冷却。淘气鬼、三类人形史蒂夫和村庄守卫的奖杯采用无声展示。方块和 item 悬浮提示使用中英文翻译。

## Indev 改动对照

| 项目 | 修改前 | 修改后 |
| --- | --- | --- |
| 齿轮 | 厚度三像素的实心金属摆件，十个模型部件，静止 | 单面贴片，碰撞为空，选择框随支撑表面变化。正反两套顺序使用同一组 64 张 16×16 帧，每游戏刻一帧，3.2 秒一轮，固定轴心与旋转外圈组合。保留旧存档的主 `facing`，更新时可显示其他相邻墙面的附加贴片，保留原有地面摆放和断支撑掉落。 |
| 箭袋 | 自绘直立双箭皮袋 | 本地资源包使用 2010-01-22 以后斜置轮廓，逐像素验证。沿用 `minecraft:item/generated` 的物品模型，空袋和装箭袋使用相同图标。64 支容量、数据组件、界面、弓弩取箭和存档代码沿用原实现。 |

Indev 对照图第一行展示本地历史帧，第二行从左到右是历史外轮、轴心、Indev 箭袋、1.5.1 独立箭袋、修改前齿轮、修改前箭袋。实机画面使用同一资源包的首轮帧；交付包随后按历史字节码细化了查表和透明度取样。[Indev 对照图](research/historical_assets/indev-comparison.png)

## 注册与资源

| 注册表 | 新增 ID |
| --- | --- |
| 实体 | `relict:pink_wither`、`relict:diamond_chicken`、`relict:redstone_bug`、`relict:love_golem`、`relict:obsidian_boat` |
| 方块 | `relict:april_torch`、`relict:burnt_out_torch`、`relict:mob_trophy` |
| 物品 | 三种同名方块物品、`relict:obsidian_boat`、四个 `relict:{pink_wither,diamond_chicken,redstone_bug,love_golem}_spawn_egg` |
| 方块实体、数据组件 | `relict:mob_trophy`、`relict:trophy_data` |
| 配方 | `relict:april_torch`、`relict:obsidian_boat` |
| 战利品 | `relict:blocks/april_torch`、`relict:blocks/burnt_out_torch`、`relict:blocks/mob_trophy`、`relict:entities/pink_wither`、`relict:entities/diamond_chicken`、`relict:entities/love_golem` |
| 实体标签 | `relict:trophy_subjects`，扩展原版 `minecraft:undead` 和 `minecraft:arthropod` |

新增实体及物品名称、刷怪蛋和奖杯档位都加入 `en_us` 和 `zh_cn`。新增可用物品进入 PRIM 主创造栏，刷怪蛋同时进入原版刷怪蛋栏。

## 验证

- 最终 `gradlew.bat --offline -PprimJungleGameTest runJungleTest --console=plain` 通过全部 **41 项**，包括 38 项已有回归和三项新增测试。验证一至三头成长与保存、罂粟花盆召唤、钻石鸡计时与繁殖限制、红石虫强度保存、爱之傀儡被动行为、船的下沉与耐火、火把换态与耐久、红石电路原有更新、奖杯白名单和掉落、20 万次概率抽样、方块实体同步标签与破坏时保留组件。既有箭袋测试覆盖存取、实弹扣除、无限、多重射击、中断、丢弃和存档。
- 最终普通 `gradlew.bat --offline build --console=plain` 通过。JAR SHA-256 为 `953d52706b90341bc268bafe84e1986a5447dc933e4b1d1fd5a5a96e3e3f041b`。核对了包内类与资源、ZIP CRC、排除 QA 源集和历史文件。1055 份 JSON 通过解析，26 项受影响模型与方块状态通过引用检查。
- NeoForge 开发客户端在独立超平坦测试存档中实机渲染，使用 Minecraft 截图功能输出八张原图。截图分别展示粉红凋灵三个阶段、钻石鸡和红石虫、亮灭火把、黑曜石船、爱之傀儡、五级奖杯（含微缩红龙）、Indev 齿轮与空／装箭箭袋。箭袋截图为世界中的物品展示，手持、掉落、打开菜单的画面尚未逐项截图。素材参考与实机图分开保存。[原图与总览](build/tmp/april-qa/screenshots/overview.png)

### 待验证与已知限制

- 三个 Minecraft 2.0 构建的原始代码差异、钻石鸡精确矿物比例和爆炸参数、燃尽火把原始 PNG 仍待取得档案。粉红凋灵图集由 15w14a 提取，纹理档案将它标为与 2.0 共用。2013 行为依据分项历史资料。
- 多人实网、不同着色器、大量同屏奖杯的帧率、真实自然生成的长期频率、相邻墙面的四向组合，以及船载乘客进入深水和岩浆的长时间联机行为仍待专项验收。奖杯当前只记录生物种类，展示默认外观。
- 存在密集红石区域时，节流会降低单根线的实际触发次数。粉红凋灵的治疗和植物采样按 100 刻脉冲执行。奖杯缓存降低实例数量，屏幕内大量不同模型依然需要对应的渲染成本。

## 代码和资源清单

| 目录 | 文件 |
| --- | --- |
| 项目根目录 | `.gitignore`、`PRIM_APRIL_FOOLS_CONTENT_AUDIT.md` |
| `src/main/java/com/foam/relict/` | `RelictMod.java` |
| `src/main/java/com/foam/relict/april/` | `AprilConfig.java`、`AprilContent.java`、`AprilEvents.java`、`AprilTorch.java`、`PinkWither.java`、`DiamondChicken.java`、`RedstoneBug.java`、`ObsidianBoat.java`、`LoveGolem.java`、`MobTrophy.java`、`MobTrophyBlock.java`、`MobTrophyBlockEntity.java` |
| `src/main/java/com/foam/relict/client/` | `AprilRenderers.java`、`MobTrophyRenderer.java` |
| `src/main/java/com/foam/relict/prim/` | `PrimContent.java`、`ClassicGearBlock.java` |
| Mixin | `src/main/java/com/foam/relict/mixin/RedstoneWireMixin.java`、`src/main/resources/relict.additions.mixins.json` |
| `assets/relict/blockstates/` | `classic_gear.json`、`april_torch.json`、`burnt_out_torch.json`、`mob_trophy.json` |
| `assets/relict/models/block/` | `classic_gear{,_reverse}.json`、`april_torch{,_wall}.json`、`burnt_out_torch{,_wall}.json`、`mob_trophy_{base,grass,stone,gold,diamond,netherite}.json` |
| `assets/relict/models/item/` | `classic_gear.json`、`classic_quiver.json`、`april_torch.json`、`burnt_out_torch.json`、`obsidian_boat.json`、`mob_trophy.json`、`{pink_wither,diamond_chicken,redstone_bug,love_golem}_spawn_egg.json` |
| `assets/relict/textures/` | `block/classic_gear{,_reverse}.png` 及两份 `.png.mcmeta`、`item/classic_gear.png`。旧 `item/classic_quiver.png` 移入本地研究对照。 |
| `assets/relict/lang/` | `en_us.json`、`zh_cn.json` |
| `data/relict/` | `recipe/{april_torch,obsidian_boat}.json`、`loot_table/blocks/{april_torch,burnt_out_torch,mob_trophy}.json`、`loot_table/entities/{pink_wither,diamond_chicken,love_golem}.json`、`tags/entity_type/trophy_subjects.json` |
| `data/minecraft/tags/entity_type/` | `undead.json`、`arthropod.json` |
| `tools/` | `prepare_april_historical_pack.py`、`gametest/java/com/foam/relict/qa/{HistoricalFeaturesGameTest,AprilFeaturesGameTest,AprilClientQa}.java` |
| 本地验证 | `research/historical_assets/`、`build/tmp/april-qa/`、`build/tmp/april-gametest.log`、`build/tmp/april-build.log` |

工作目录缺少可用 Git 元数据，文件清单按本轮实际变更记录。
