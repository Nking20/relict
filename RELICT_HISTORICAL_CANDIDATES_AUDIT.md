# Relict 历史内容候选调查

本轮只做资源和源码核查。附件以 0.4.5 JAR 为历史基线，重复性检查以工作区当前的 Relict 0.4.7 源码为准，对应 Minecraft Java 1.21.1 和 NeoForge 21.1.219。逐项检查了注册、相关世界生成和维基条目。当前工作目录无可用 Git 元数据，核查依据为现有文件。

## 可以使用现有方块或已核实资源

### Cold-en Oak 混合树

- **历史行为**：早期 Pocket Edition 暖冷群系交界偶尔出现橡树轮廓、云杉原木和云杉叶组成的树。版本记录有 PE 0.8.1 的实例；0.9.0 的新地形停止生成。这是历史生成现象，树在 Relict 的分布属于适配。 [树木记录](https://theminecraftwiki.com/wiki/tree/) · [PE 0.9.0 版本记录](https://minecraft.wiki/w/Pocket_Edition_v0.9.0_alpha)
- **现有资源**：Relict 的 `worldgen/configured_feature/old_oak.json` 有 4～6 格直干和团状树冠的 Java 树配置；`old_woodland_trees.json` 和 `worldgen/placed_feature/old_snowy_sparse_trees.json` 是现有接入点。可复用 Java 已有 `minecraft:spruce_log` 与 `minecraft:spruce_leaves`，直接用方块模型与方块 UV。Java 1.21.1 资源 JAR 的 `assets/minecraft/textures/block/spruce_log.png`、`spruce_log_top.png`、`spruce_leaves.png` 均为 16×16。
- **当前状态**：雪原已有旧橡树与白桦的生成入口，未见 Cold-en Oak 的配方型组合。现有方块足够还原组合；本地未找到原始 PE 客户端，原版发生概率、树冠随机参数和 PE 原始图集待核对。使用现有方块无需导入或再分发材质。

### 旧版灌木 Shrub

- **历史行为与模型**：选择 Java 1.7.10 的普通 Shrub，旧版 `tallgrass` 的数据值 0。检查客户端类 `anz.class`，数据值 0 绑定 `deadbush`，颜色返回白色 `0xFFFFFF`，交叉面显示不加群系色。复原可用 Java `minecraft:block/cross`，无独立骨骼、几何文件或动画。历史上可从创造模式等入口取得；自然生成需作为 Relict 的适配另行说明。 [历史方块记录](https://minecraft.wiki/w/Removed_blocks) · [Mojang 1.7.10 版本清单](https://piston-meta.mojang.com/v1/packages/ed5d8789ed29872ea2ef1c348302b0c55e3f3468/1.7.10.json)
- **已核实原图**：`research/historical_assets/1.7.10.jar` 的 SHA-1 与官方清单一致，为 `e80d9b3bf5085002218d4be59e668bac718abbc6`。图在 `assets/minecraft/textures/blocks/deadbush.png`，16×16 RGBA，透明度为 0 或 255；与现代 `dead_bush.png` 的像素不同。当前源码只发现毒马铃薯荒地使用原版枯萎灌木，未见独立旧 Shrub。
- **当前状态**：版本、贴图、染色规则和模型方式均已确定。精确图应由既有本地历史包流程从用户本地 JAR 提取，公开产物不带该原 PNG；是否增加自然生成待决定。

### 绿洲地形基础

- **历史参考**：2018 沙漠投票视频展示绿洲、棕榈树和猫鼬的方向。旧 Java 的 Desert M 是 2013 年引入的沙漠变体，后改名 Desert Lakes；它允许生成湖泊，岸边偶尔长甘蔗。两者是不同来源。用旧沙漠内的小池和岸边植被表达绿洲是 Relict 的方案。 [Mojang 2018 沙漠视频](https://www.youtube.com/watch?v=qWhCqBFbJXo) · [Mojang Desert Lakes 回顾](https://www.minecraft.net/en-us/article/around-block--desert-lakes)
- **现有资源和重复性**：`worldgen/biome/old_desert.json` 已有沙漠水井、稀疏岩浆池、芦苇和仙人掌入口，未发现独立绿洲或自然淡水池配置。可复用 Relict 的 `textures/block/sand.png`、`dirt.png`、`grass_block_top.png`，均为 16×16；水及已有植被复用游戏中的流体与方块。Java 1.21.1 的 `water_still.png` 为 16×512 动画条。没有需要移植的绿洲模型或动画。
- **当前状态**：基础地形可用现有资产完成。后续应检查池壁与池底连续、海拔差、区块边缘、结构重叠和相邻地形。棕榈树与猫鼬不属于该地形原型的依赖。

## Education 和 Bedrock 化学内容

两项均未在 Relict 源码找到对应注册。历史依据是 2018 年 Education 化学更新和官方《Chemistry Lab Journal》第 9 页。本机已核查可见 Windows 应用包、常见 Education 安装位置及下载目录，未找到已安装且可读的 Education 或 Bedrock 客户端资产。这些资源应从相应版本的游戏客户端核对，Java 历史 JAR 不能证明它们的资产。 [官方化学手册](https://education.minecraft.net/content/dam/education-edition/learning-experiences/chemistry/Chemistry-Lab-Journal.pdf) · [官方客户端下载](https://education.minecraft.net/en-us/get-started/download)

检查了 Mojang 的 Bedrock Samples 提交 `15701fa9c13923f12662984c32c124327e40e3d3` 的完整文件树，还搜索了 `blocks.json`、`textures/terrain_texture.json` 和 `textures/item_texture.json` 中相关键。找到以下局部资源。 [官方样例树](https://github.com/Mojang/bedrock-samples/tree/15701fa9c13923f12662984c32c124327e40e3d3/resource_pack)

| 候选 | 查到的资源与原始历史行为 | 缺失项 |
| --- | --- | --- |
| 水下火把 | 样例 `resource_pack/particles/underwater_torch_bubble.json`，标识 `minecraft:underwater_torch_particle`。原版由镁和火把制作，可在水下使用。 | 未核实游戏使用的方块或物品 PNG、其尺寸和实际几何绑定。需要从合法本地客户端定位纹理、放置朝向和掉落，Relict 配方待定。 |
| 氦气球 | 样例 `resource_pack/particles/balloon_gas.json`，标识 `minecraft:balloon_gas_particle`；`resource_pack/textures/ui/icon_balloon.png` 实测 20×30，为 UI 图标。官方手册记载可系栅栏、带动物升空、被箭射破，配方使用乳胶、氦、染料和拴绳。 | 缺少物品贴图、系绳与实体贴图、客户端实体、几何、动画和渲染控制文件，游戏用贴图尺寸未确认。Relict 配方待定。 |

资源定位可参考 Bedrock 的客户端实体 JSON、几何 `geo.json`、动画 JSON 和纹理映射格式。原客户端尚未读取，不能把这些常见目录当成这两项的实际资产路径。 [微软客户端实体文档](https://learn.microsoft.com/en-us/minecraft/creator/documents/behaviorrendercontrollers?view=minecraft-bedrock-stable)

## Minecraft Earth 生物

两种生物都未在当前 Relict 注册。项目里已有经典狼、哞花及其他傀儡，但它们的模型不能证明 Earth 生物的 UV。Mojang 已结束 Earth 服务，本地未发现可验证的原始游戏包。以下社区图集只作为可追查线索，页面尺寸是上传文件尺寸，无法据此确认原始图集版本或模型。 [Mojang 停运公告](https://www.minecraft.net/en-us/article/minecraft-earth-coming-end)

| 候选 | 版本与行为资料 | 资源线索与缺失项 |
| --- | --- | --- |
| 骷髅狼 | Earth 0.11.0 有早期记录，0.13.0 可从地图点击物取得，0.14.0 调过伤害。版本档案与游戏展示可作行为考据；生成地点、敌我、驯服和伤害规则要按选定版本独立核对。 | 社区上传 PNG 标为 64×65。它不是可核实的原游戏输入，缺少内部路径、原始贴图变体、几何、动画与渲染映射，无法验证 UV。 [版本与行为记录](https://minecraft.fandom.com/wiki/Minecraft_Earth%3ASkeleton_Wolf) · [社区图集条目](https://textures.spriters-resource.com/mobile/minecraftearth/asset/381802/) |
| 甜瓜傀儡 | Earth 0.14.0 的可获得内容。历史记录显示它会向敌对生物发射种子；具体伤害、索敌和后续版本变化待按同一版本核对。 | 社区上传 PNG 标为 64×64，未核实其对应构建号。缺原始客户端几何、动画、纹理引用及种子弹的表现文件、尺寸和 UV。 [版本与行为记录](https://minecraft.fandom.com/wiki/Minecraft_Earth%3AMelon_Golem) · [社区图集条目](https://textures.spriters-resource.com/mobile/minecraftearth/asset/381820/) |

仅凭社区图集无法进入实现。可接受的来源包括用户合法持有且可核实版本的原始客户端或授权的原始资产包。取得后应先查客户端实体引用，再对照同版本的几何、贴图和动作。

## 只有概念资料的三项

| 候选 | 已确认资料 | 仍缺的内容 |
| --- | --- | --- |
| 棕榈树 | Mojang 的 2018 沙漠提案有概念视频；当前项目无对应原木、树叶或树形注册。 | 无可确认的成品贴图尺寸、模型、UV 或木材套装。等人工稿或确认用现有方块搭树形。 [官方概念视频](https://www.youtube.com/watch?v=qWhCqBFbJXo) |
| 猫鼬 | 与棕榈树同批的官方概念，项目无对应实体。 | 缺可核实的成品贴图、几何和动作。实际 AI 未确定；警戒、掘洞和数值属于待设计内容。 [官方概念视频](https://www.youtube.com/watch?v=qWhCqBFbJXo) |
| 稻草人 | Jeb 在早期纪录片中提到过南瓜、羊毛、木棍和吸引怪物的构想；无当前实现。 | 未确认官方成品纹理、模型、UV、动作或完整行为。等用户决定采用方块搭建还是独立实体，再核对人工外观与具体玩法。 [早期开发纪录片](https://www.youtube.com/watch?v=xdoH3kzg938) |

## 资源使用和本轮结果

现有方块可直接用于树形组合和自然地形。官方原始像素、几何或动画的本地可读性不等于取得了再分发许可；可追溯的原始 Java 材质沿用用户本地提取流程。Education 与 Earth 的素材只有核实具体来源和使用权限后才可导入，宣传图或第三方上传均不能代替这一检查。本轮未下载或安装额外客户端，也未将网上样图写入项目。 [Minecraft 使用指南](https://www.minecraft.net/en-us/usage-guidelines) · [Minecraft Education 使用指南](https://education.minecraft.net/content/dam/education-edition/learning-experiences/guidelines/Education%20Usage%20Guidelines%20v1.01.pdf)

调查阶段完成了历史资料对照、项目查重、1.7.10 版本校验与材质像素检查，以及 Bedrock 官方样例文件核查。以下记录后续获准实现的内容。

## 实现与交付

- **Cold-en Oak** 以 `relict:cold_en_oak` 生成在旧雪原的新区块。每区块有 1/9 的放置尝试，落点仍需通过地面、是否积水及群系检查。树形使用 4～6 格直干和早期橡树式团状树冠，外观用旧云杉原木与树叶。采集、剪取和选取方块使用原版云杉物品。树形参考 PE 的混合树记录，原始像素来源是已校验的 Java 1.7.10，见上文。
- **旧灌木** `relict:old_shrub` 可在绿洲岸边找到，也可用剪刀带走。方块使用无染色交叉面，物品使用平面图标。独立 JAR 使用 1.21.1 的枯萎灌木纹理，历史包替换成 1.7.10 的 `deadbush.png`。
- **绿洲** `relict:desert_oasis` 只接入旧沙漠，放置频率为每区块 1/12 次尝试。水池长 9～11 格、宽 7～9 格、深 1～2 格。只有合适的平缓旧沙地才会实际生成。逐格检查池底和水线一圈的围挡后再动地面，整座池与岸边都在一个区块内。岸边点缀旧草方块、甘蔗和旧灌木。依据见上文的 Mojang 沙漠投票和 Desert Lakes 记录。
- **稻草人** `relict:scarecrow_preview` 是第一版静态结构，用雕刻南瓜、干草捆和栅栏拼成。可在有权限的世界里输入 `/place template relict:scarecrow_preview ~ ~ ~`。它没有自然生成或吸引怪物的行为。`build/prim-local/scarecrow-preview.png` 是用本地原版材质渲染的示意图。
- **火把** 移除 `relict:april_torch` 的独立注册、配方、资源和随机熄灭设置。注册别名把旧存档中的方块和物品迁到 `relict:burnt_out_torch`，对应的挂墙方块状态保留朝向。熄灭的火把归入技术遗物创造栏和既有遗物奖励池。用打火石能点成原版火把，站立和挂墙各保留原方向。
- 这一阶段水下火把、氦气球未加入，棕榈树、猫鼬暂缓。骷髅狼和甜瓜傀儡的后续资源调查与实现见下方。

### 历史包

`build/prim-local/Relict-Historical-Local-0.4.7.zip` 是本地包。将它放入实例的 `resourcepacks` 文件夹，并在游戏内启用。可用 `python tools/prepare_april_historical_pack.py --output build/prim-local/Relict-Historical-Local-0.4.7.zip` 重建。`1.7.10.jar` 放在 `research/historical_assets/`，脚本核对客户端 SHA-1 后，按字节提取 `log_spruce.png`、`log_spruce_top.png`、`leaves_spruce.png` 和 `deadbush.png`，只覆盖 Relict 模型。缺有效历史客户端时，使用现代原版材质。熄灭的火把仍沿用现有兼容纹理，本地没有核实的 Minecraft 2.0 原图。

### 修改范围

- Java：`april/AprilConfig.java`、`april/AprilContent.java`、`april/AprilTorch.java`（移除）、`history/BurntOutTorch.java`、`history/TechnicalRelics.java`、`expansion/ClassicExpansion.java`、`expansion/ClassicExpansionClient.java`、`expansion/DesertOasisFeature.java`、`restoration/LegacyWoodContent.java`。
- 客户端资源：`en_us.json`、`zh_cn.json`、`classic_spruce_log`、`classic_spruce_leaves`、`old_shrub` 的方块状态和模型，以及云杉横向模型、灌木物品模型。删除 `april_torch` 的方块状态、站立模型、壁挂模型、物品模型。
- 数据：`old_snowy_plains.json`、`old_desert.json`，`cold_en_oak` 与 `desert_oasis` 的 configured/placed feature，`old_shrub` 掉落表，`scarecrow_preview.nbt`，`logs`、`logs_that_burn`、`leaves`、`mineable/axe` 方块标签。删除 `april_torch` 的配方与掉落表。
- 工具：`tools/prepare_april_historical_pack.py`、`AprilClientQa.java`、`AprilFeaturesGameTest.java`。

### 验证

- 离线编译、资源处理、带 GameTest 源码的编译和 JAR 打包通过。
- 检查了实际 JAR 的新增模型引用、语言条目、稻草人 NBT，以及历史包内四张图与官方 JAR 原条目的字节一致性。四种池形和相邻岸边的坐标均在各自区块内。
- 客户端与服务端未启动。新种子中的生成频率和实际地形、旧存档迁移、火把交互的运行时表现仍待实机验证。GameTest 只编译，尚未运行。
- 当时构建的 0.4.7 JAR 的 SHA-256 为 `ea6ec497d4c82e4afc669090daa972e348e6eb7f8198aa7e98a27ca824f281bd`。

## Earth 生物后续实现

本次使用社区镜像保留的 **Genoa 2020.1214.4** 客户端资源包。其清单 UUID 为 `dba38e59-091a-4826-b76a-a08d7de5a9e2`，与留存的旧官方下载地址相同。官方 CDN 和网页归档未能直连，使用镜像首个提交中的文件逐项校验，版本归属限于该资源包清单。 [镜像首个提交](https://github.com/andiricum2/MC-Earth-Resourcepack/tree/b99ae24e1312129e8022b581e5794c7019cba047)

| 内容 | 原资源目录 | 原贴图 | 模型和动作 |
| --- | --- | --- | --- |
| 骷髅狼 | `mobs/wolf/skeleton_wolf/` | 普通、愤怒各一张 64×32 PNG | 72 个面，转换原始网格、UV 和嚎叫关键帧。Java 客户端处理走路、看向目标和眨眼。 |
| 甜瓜傀儡 | `mobs/snow_golem/melon_golem/` | 64×64 PNG | 48 个面，用原始脸部模型切换普通、眨眼、射击表情，并读取射击关键帧。 |
| 西瓜种子弹 | `mobs/snow_golem/melon_golem/` 中的 `melon_golem_projectile` | 16×16 PNG | 6 个面，保留原始网格，飞行时按 Java 弹道朝向渲染。 |

原图和转换后的网格放在本地历史包中。用 `tools/prepare_april_historical_pack.py` 重建时，从 `research/historical_assets/earth-genoa/` 读取带 `manifest.json` 的源目录。独立 JAR 用原版灰狼、戴西瓜方块的雪傀儡和西瓜种子物品作兼容外观。旧云杉的 1.7.10 原图仍在同一个本地历史包内。旧雪原的旧云杉原木和树叶属于世界生成方块，采集和中键选取给原版物品。

- `relict:skeleton_wolf` 罕见生成于旧沙漠的黑暗处，会攻击玩家、掉落骨头。交战时会嚎叫，短时间强化附近的骷髅和其他骷髅狼。不接受骨头驯服。
- `relict:melon_golem` 罕见生成于旧雪原，保留雪傀儡的雪迹，跳着移动并向敌怪连发四颗西瓜种子。掉落西瓜种子，剪刀不能摘下头部。两只生物均有刷怪蛋。旧世界生成位置与具体计时是 Relict 的适配值。
- 修改涉及 `RelictMod.java`、`earth/` 的四份 Java 文件、`EarthMobAssets.java`、`EarthMobRenderers.java`、两份语言文件、两枚刷怪蛋模型、两张实体掉落表、亡灵标签、`old_desert.json`、`old_snowy_plains.json`，以及历史包脚本与 Earth 转换脚本。
- NeoForge 无界面 GameTest 通过 2 项。`EarthMobGameTest.java` 和 `earth_mobs.nbt` 验证了骷髅狼不吃骨头、不被驯服、嚎叫强化附近骷髅且不强化自己，以及甜瓜傀儡一轮发射四枚有正确所有者的弹体。离线检查核对了四张 PNG 的原始字节，以及网格的父骨骼、面索引、UV 和动画绑定。未启动客户端验证实际画面，也未统计野外生成率。
- 本次 `build/libs/relict-0.4.7.jar` 的 SHA-256 为 `97875bb53310fcf3b4ad7384cb34e69d42a8ec779d6acedd243e8613cbd74b1c`。
