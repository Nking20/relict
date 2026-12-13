# 历史木材、岁月尘、淘气鬼、哞花与配方补全验收报告

日期：2026-11-07。工程：Relict，mod ID `relict`，Minecraft 1.21.1 / NeoForge 21.1.219 / Java 21。

## 1. 范围与核查方式

本轮完成附件四项生态/转换扩展，同时处理随后追加的配方、物品精简、黑面史蒂夫、皮肤与红宝石块要求。先读相关实现再修改，保留历史主题和原有注册 ID；没有重做地形系统、传送系统、房屋布局或下界反应核。

当前目录不是可用 Git 工作树，`git diff` 无法提供基线差异。因此下方清单是本轮实施记录及生成器写入清单，不冒充 Git diff。未操作用户屏幕或既有存档，未导出至外部安装目录。

## 2. 注册与历史丛林木

新增以下方块及同 ID 物品：

- `relict:classic_jungle_log`
- `relict:classic_jungle_planks`
- `relict:classic_jungle_leaves`
- `relict:classic_jungle_sapling`
- `relict:classic_jungle_stairs`
- `relict:classic_jungle_slab`

原木采用 RotatedPillarBlock；楼梯、台阶、树叶、树苗使用原版对应行为。加入 logs/jungle_logs、可燃、斧/锄采集等标签，补齐模型、轴向、楼梯形状、含水台阶、双台阶掉落与配方。六种内容中文不带 PRIM。

经典丛林仍为 `relict:classic_jungle`，现在树木列表指向 `relict:classic_trees_jungle`。普通树、巨型 2×2 树及灌木使用历史材料提供器；保留原生树形、藤蔓与可可装饰器。灌木及少量大橡树保留橡树生态，普通/巨型丛林树使用丛林树叶。没有新增丛林群系变种，没有把 `rainforest` 雨林替换成丛林。

TreeGrower 支持单株普通树和 2×2 巨型树。原版可可果通过 `minecraft:jungle_logs` 标签识别历史原木，不注册重复可可果。西瓜与已有神庙系统保留。

### 历史纹理来源

本地存档 `build/tmp/official_old_textures/minecraft-1.7.2-client.jar`：
SHA-1 `0c8689f904922af71c7144dcfb81bce976cadd49`。

以下文件原样提取、未重绘：
`assets/minecraft/textures/blocks/log_jungle.png`、
`log_jungle_top.png`、`planks_jungle.png`、
`leaves_jungle.png`、`sapling_jungle.png`。

十张木/石工具贴图也从该档案的 `textures/items/{wood,stone}_*.png` 原样提取。自动验证逐字节比对 15 张历史纹理均一致。不是拿现代贴图冒充历史资源。

## 3. 岁月尘与转换

新增 `relict:temporal_dust`。正向为工作台特殊配方 `relict:temporal_conversion`；逆向单件为安全切石配方 `relict:temporal_return`。

规则：

1. 一个普通方块 + 一个岁月尘 → 一个对应历史方块。
2. 八个**独立材料格** + 一个岁月尘 → 八个对应历史方块。堆在一格不视为八格。
3. 历史方块免费单件还原：放入切石机，消耗一个，返回一个。
4. 历史方块免费八件还原：工作台八个独立材料格，返回八个现代方块。
5. 免费八件还原时，3×3 中央必须有材料，不能占用“八木板空心环”箱子配方。
6. 材料与尘都拒绝非空数据组件补丁，避免吞掉命名、附魔、耐久或自定义数据；容器、工具、装备、食物、矿石、红宝石、照片和刷怪蛋均未加入白名单。

单件免费还原放在切石机是为保留“原木→木板”等原版合成，避免相同输入不同输出。所有转换保持物品数量；金属储存块仅对应同种现代储存块，不转换矿石或将不同价值材料互换。

### 完整 47 对转换白名单

左列命名空间均为 `minecraft`，右列均为 `relict`。

| 现代方块 | 历史方块 |
| --- | --- |
| `stone` | `stone` |
| `cobblestone` | `cobblestone` |
| `mossy_cobblestone` | `mossy_cobblestone` |
| `dirt` | `dirt` |
| `grass_block` | `grass_block` |
| `sand` | `sand` |
| `gravel` | `gravel` |
| `oak_log` | `oak_log` |
| `oak_planks` | `oak_planks` |
| `oak_stairs` | `oak_stairs` |
| `oak_leaves` | `oak_leaves` |
| `oak_sapling` | `oak_sapling` |
| `glass` | `glass` |
| `oak_slab` | `classic_oak_slab` |
| `oak_fence` | `old_oak_fence` |
| `oak_fence_gate` | `classic_oak_fence_gate` |
| `oak_door` | `old_oak_door` |
| `glass_pane` | `old_glass_pane` |
| `birch_log` | `classic_birch_log` |
| `birch_leaves` | `classic_birch_leaves` |
| `birch_sapling` | `classic_birch_sapling` |
| `birch_planks` | `classic_birch_planks` |
| `birch_stairs` | `classic_birch_stairs` |
| `birch_slab` | `classic_birch_slab` |
| `birch_fence` | `classic_birch_fence` |
| `birch_fence_gate` | `classic_birch_fence_gate` |
| `jungle_log` | `classic_jungle_log` |
| `jungle_leaves` | `classic_jungle_leaves` |
| `jungle_sapling` | `classic_jungle_sapling` |
| `jungle_planks` | `classic_jungle_planks` |
| `jungle_stairs` | `classic_jungle_stairs` |
| `jungle_slab` | `classic_jungle_slab` |
| `bricks` | `classic_bricks` |
| `netherrack` | `old_netherrack` |
| `obsidian` | `classic_obsidian` |
| `snow` | `classic_snow` |
| `ice` | `classic_ice` |
| `vine` | `classic_vine` |
| `iron_block` | `classic_iron_block` |
| `gold_block` | `classic_gold_block` |
| `diamond_block` | `classic_diamond_block` |
| `lapis_block` | `classic_lapis_block` |
| `stone_bricks` | `classic_stone_bricks` |
| `mossy_stone_bricks` | `classic_mossy_stone_bricks` |
| `cracked_stone_bricks` | `classic_cracked_stone_bricks` |
| `stone_brick_stairs` | `classic_stone_brick_stairs` |
| `stone_brick_slab` | `classic_stone_brick_slab` |

### 岁月尘生存来源

- 旧世界玩家/实体破坏煤、红石、青金石、钻石、红宝石矿石：正常非矿石本体掉落时 5% 额外掉落一个。
- 精准采集或任何掉落矿石自身的情况排除；没有加入可放下反复挖掘掉矿石本体的铁/金矿，避免重复采集刷尘。
- 遗迹箱子独立概率：房屋 20%、地牢 25%、废弃矿井 30%、沙漠神殿/丛林神庙各 40%；每次 1～3。
- 淘气鬼完成找寻奖励，或至少一级信任的成功带矿：30% 获得 1～2；成功发放后该实体共享五分钟尘奖励冷却，已持久化。原照片残片概率和冷却独立保留。

正向特殊配方没有额外 JEI 插件分类，不能声称 JEI 已完整展示这些无固定输出的动态组合。逆向切石配方有标准输入与输出供配方查看器读取。

## 4. 淘气鬼（原遗矿精灵）

原实体 `relict:mine_sprite`、刷怪蛋、模型层 ID 均保留；显示名改为“淘气鬼 / Rascal”，相关互动文字同步。

模型不再是原先贴苔石的简易外形：重做小型头身比例、分层兜帽、突出鼻子、独立背包、短手臂和短腿，新增 64×64 自制实体皮肤和手持物品层。模型高约 1.25 格，原 .6×1.25 碰撞箱、眼高及阴影半径保持，行走/站立摆动与原生受击表现保留。官方概念外观参考：[Minecraft 官方 Rascal 介绍](https://www.minecraft.net/en-us/article/mob-vote-2022-rascal)；这是本工程适配模型，不宣称是官方原始模型。

原信任度、找寻次数与奖励、带矿逻辑、地下生成、黯淡灵尘死亡掉落、照片残片、玩家互动没有替换为新玩法。新增尘奖励，不取消旧奖励；原存档键保留，补存互动/尘冷却。

本地像素工作流制作尘与毛茛花，各保留四候选。尘第一稿观感不合适，改第二稿后选择候选 1；花选择候选 1。候选和检查记录在 `art/texture-lab/ecology/`，兜帽皮肤预览在 `build/tmp/ecology-art/rascal-proposal.png`。Blockbench 服务不可用，采用 Java 模型与文件级 UV 校验；预览不是游戏实拍。

## 5. 毛茛花、哞花与蜜蜂

新增 `relict:buttercup`：单格交叉植物、透明 16×16 花纹理，可种植于正常土壤/旧世界草土，正确掉落，可制一份黄染料。没有重复注册 Moobloom。

哞花扩展：

- 原有繁殖、牛奶、游荡、生成、模型与皮肤保留。
- 成年、有花、在地面移动且允许 mobGriefing 时，每 2～4 分钟尝试一次；该次有 1/3 概率进入种花选择。
- 限已加载邻近位置，要求空气、无流体、有效地面；双格花另查上格。
- 半径四格附近已有至少十二个花方块则不再种；不替换玩家方块。
- 花种为毛茛花 3/5、历史蒲公英 1/5、向日葵 1/5。
- 用剪刀对成年有花哞花：掉 1～3 毛茛花，生存损耗一点剪刀耐久，不把哞花变成普通牛。
- 剪后花层隐藏，5～10 分钟长回。同步布尔状态，花恢复与种花计时保存于实体 NBT，重载不能立即重复剪取。

蜜蜂新增同优先级（4）的访花目标，不删除原版普通花采蜜目标，不以更高优先级强制打断原采蜜；追随附近有花成年哞花，近距离累计一百 tick 获得原版花蜜状态。夜晚、下雨、愤怒、目标死亡/剪光/离开会终止。随后仍走原版回蜂巢流程，没有直接加蜂蜜或凭空产出蜜瓶。已经通过实际服务器 AI 进入蜂巢的自动测试；未做多人客户端观察测试。

## 6. 建筑生成增加约 50%

保持种子、salt、群系限制、separation 与已有结构类型；调整随机分布的候选密度，不给每处地形强行塞建筑。

| 结构集 | 原 spacing | 新 spacing |
| --- | ---: | ---: |
| 废弃房屋 | 24 | 19 |
| 丛林神庙 | 32 | 26 |
| 两类农舍 | 23 | 18 |
| 沙漠神殿 | 29 | 23 |
| 苔石坟墓 | 20 | 16 |
| 初始小屋 | 21 | 17 |
| 石塔 | 36 | 29 |
| 旧村庄 | 25 | 20 |

按 `新频率 = 原频率 × 1.5 × (新spacing/原spacing)²` 校正整数间距；期望候选密度为原来的 1.5 倍。废弃矿井概率 .0048→.0072，地牢每区块尝试 8→12，水井 rarity chance 256→171（约 +49.7%）。地形合适度及排斥半径仍可能淘汰候选，因此不能保证每个种子实际找到的建筑恰好 +50%。

固定历史坐标砖块金字塔与限量要塞规则不改。只影响以后新生成区块，不重写已探索区块。

## 7. 本轮追加要求

### 配方与移除

- 补全现有可映射内容的原版形状/烧炼方式，例如历史圆石→历史石头、六玻璃→十六玻璃板、砂岩加工、石砖加工与裂纹石砖烧炼、瓜片→西瓜、雪块以及历史矿石熔炉/高炉配方。
- 新增木剑/镐/斧/锹/锄及石剑/镐/斧/锹/锄，共十件；沿用原版材料数、形状、采掘等级和耐久，攻击速度沿用本模组当前 10 的要求，剑接入现有格挡。
- 木工具接受旧世界任意木板，石工具使用旧圆石；原版工具配方排除对应旧材料，仍允许原版和其他模组正常材料/NeoForge 木棍标签。
- 测试发现 NeoForge 内置配方覆盖本模组工具排除规则；已将 NeoForge 依赖排序设为 AFTER，实际加载后冲突消失。
- 四件历史皮革护甲的纯原版皮革输入会与原版护甲竞争，保留原版形状并利用空格加一份岁月尘区分。砖块等纯现代材料的历史输出同理；不以“改无序”掩盖同输入冲突。
- 满 3×3 且材料完全共用的储存块，不再加冲突配方；可先做现代块，再用岁月尘转换。
- 移除独立唱片机、石质压力板与两张唱片的注册/创造栏入口，删除唱片机配方，移除旧地牢唱片奖励。为已有存档保留旧 ID→对应原版 ID 的迁移别名，而不是让存档物品凭空丢失。
- 沙漠神殿改回原版石质压力板保持陷阱；没有删除原版 Minecraft 的唱片机、唱片或压力板。
- 特殊历史物品仍遵循既有战利品/交互获取，不因无配方强塞通用合成。没有给下界反应核、相机、照片等另造大型系统。

### 生物、皮肤与红宝石块

- 黑面史蒂夫保留 `relict:low_head_steve`：加入真实近战目标与攻击属性，20 生命、基础伤害 4、移动 .23、感知 16。对附近合法可攻击的 Mob/玩家敌对，排除自身、创造及旁观玩家。
- 出生必有全套历史铁甲，每件独立 20% 为历史钻石甲；铁剑/钻石剑为 75%/25%。旧实体缺装备时兼容补齐，已有槽位不覆盖；加上手持和护甲渲染层。
- 保留低头、暗脸及结构关联生成，不改成普通 NPC，不增加传送/法术。避免旧的短时消失打断战斗，改为加载二十分钟且无目标、附近无玩家时才回收。
- 人类新增原版 Steve/Alex 两套皮肤，与现有四套共六套；外观索引和原本角色 profile 分离保存。旧存档未保存外观时仍沿用原 profile。Alex 使用瘦手臂模型。
- Wobbly Steve、普通人类、黑面史蒂夫三类均保留，未恢复 Rana 或 Indev Black Steve。
- `relict:ruby_block` 使用 Java 1.7.2 绿宝石块纹理仅调整色相为红色、保留原纹路明暗；九红宝石合块，拆出九红宝石，具备掉落、模型与采掘条件。
- 生物显示名称无 PRIM 前缀；橡木船改称“木船 / Wooden Boat”，注册 ID 不变。原版名称不改，模组显示名仍为 Relict。

## 8. 测试与结果

- `gradlew.bat --offline -PprimJungleGameTest runJungleTest --console=plain`：**15 项 required GameTest 全通过**。日志：`build/tmp/completion-gametest.log`。
- 原有七项回归、五项生态/转换测试、三项本轮配方/战斗测试。
- 实际服务器测试覆盖：47 对转换的单件/八件与单件切石返回、组件拒绝、箱子避冲突；巨型树生长、四朝向可可依附、树叶衰减；剪花/恢复/重载/牛奶/繁殖与种花；蜜蜂花蜜到实际进巢；淘气鬼旧 ID/奖励/信任与计时加载；全部本模组有序合成样本与各烧炼配方的其他输出冲突；玻璃板、圆石烧炼、移除项别名、红宝石块守恒、工具采掘等级、黑面史蒂夫攻击牛、两新皮肤与角色索引分别保存。
- 合成冲突测试使用实际加载 RecipeManager，不仅看文件名或相同 JSON 文本。但不宣称穷举所有其他模组/服务器数据包的配方组合。
- 所有资源 JSON 语法解析：**968 文件通过**。
- 本轮资源及真实依赖暂存：131 项；资源包与世界生成技能严格校验器均通过、0 warning。原版依赖从真实运行依赖 JAR 提取至临时验证目录，没有往发布包塞入原版世界生成文件。
- 历史纹理逐字节比对：15 张通过。
- `gradlew.bat --offline build --console=plain`：**BUILD SUCCESSFUL，4 秒**。常规构建没有包含仅在测试参数启用的 GameTest 源码。日志：`build/tmp/ecology-final-build.log`。
- 未新增 JUnit 测试，Gradle 常规 test 为 NO-SOURCE；GameTest 结果不能写成 JUnit 结果。
- 未控制屏幕进行 GPU/真实客户端观感验收，也未做两客户端联机测试。依用户站立要求在收尾重启开发版客户端，仅确认启动进程，不等同于上述待测内容通过。

## 9. 待实机确认与风险

1. 淘气鬼新模型、手持工具、背包/兜帽的实际动态观感，以及 Alex 和黑面史蒂夫护甲观感待客户端查看；Java 编译与资源引用通过不代表观感已经获用户认可。
2. 哞花剪后花层和多人同步采用正常 SynchedEntityData，但未进行双客户端目视验证。
3. 新区块长距离生态分布、建筑密度与历史树颜色仍建议在新旧区块边界以外查看；本轮未声称大量新区块目视巡检已完成。
4. 动态岁月尘正向转换缺单独 JEI 展示页面，使用规则见第 3 节；配方本身可执行且自动测试通过。
5. 其他第三方配方包可以再次覆盖原版配方。当前原版+NeoForge+本工程的实际加载冲突测试通过，不作全整合包保证。
6. 剪花/恢复按游戏绝对时间与实体加载推进，不是后台现实计时。无人加载时不会强制加载区块做生态动作。
7. 源项目没有可用 Git 基线，无法保证列出用户此前的全部修改；未擅自回滚既有工作。

## 10. 本轮文件记录

### Java 与验证/作者工具

- `src/main/java/com/foam/relict/RelictMod.java`
- `src/main/java/com/foam/relict/ecology/ClassicJungleWood.java`
- `src/main/java/com/foam/relict/ecology/EcologyContent.java`
- `src/main/java/com/foam/relict/ecology/TemporalConversionRecipe.java`
- `src/main/java/com/foam/relict/ecology/TemporalReturnRecipe.java`
- `src/main/java/com/foam/relict/ecology/TemporalLoot.java`
- `src/main/java/com/foam/relict/entity/MineSpriteEntity.java`
- `src/main/java/com/foam/relict/client/MineSpriteRenderer.java`
- `src/main/java/com/foam/relict/addition/Moobloom.java`
- `src/main/java/com/foam/relict/client/AdditionRenderers.java`
- `src/main/java/com/foam/relict/client/RelictClientEvents.java`
- `src/main/java/com/foam/relict/registry/ModBlocks.java`
- `src/main/java/com/foam/relict/registry/ModItems.java`
- `src/main/java/com/foam/relict/registry/ModCreativeTabs.java`
- `src/main/java/com/foam/relict/registry/ModToolTiers.java`
- `src/main/java/com/foam/relict/restoration/TempleContent.java`
- `src/main/java/com/foam/relict/world/OldDesertTempleStructure.java`
- `src/main/java/com/foam/relict/history/LowHeadSteve.java`
- `src/main/java/com/foam/relict/client/History020Renderers.java`
- `src/main/java/com/foam/relict/historical/HistoricalMobs.java`
- `src/main/java/com/foam/relict/client/HistoricalMobRenderers.java`
- `src/main/resources/META-INF/neoforge.mods.toml`
- `tools/prepare_ecology_resources.py`
- `tools/prepare_ecology_art.py`
- `tools/prepare_recipe_completion.py`
- `tools/validate_ecology_resources.py`
- `tools/gametest/java/com/foam/relict/qa/EcologyGameTest.java`
- `tools/gametest/java/com/foam/relict/qa/RecipeCompletionGameTest.java`
- `tools/gametest/java/com/foam/relict/qa/ClassicJungleGameTest.java`
- `tools/tests/History020Probe.java`
- `tools/tests/LegacyWorldLProbe.java`
- `src/main/resources/assets/relict/textures/block/classic_jungle_log.png`
- `src/main/resources/assets/relict/textures/block/classic_jungle_log_top.png`
- `src/main/resources/assets/relict/textures/block/classic_jungle_planks.png`
- `src/main/resources/assets/relict/textures/block/classic_jungle_leaves.png`
- `src/main/resources/assets/relict/textures/block/classic_jungle_sapling.png`
- `src/main/resources/assets/relict/textures/item/wooden_sword.png`
- `src/main/resources/assets/relict/textures/item/wooden_pickaxe.png`
- `src/main/resources/assets/relict/textures/item/wooden_axe.png`
- `src/main/resources/assets/relict/textures/item/wooden_shovel.png`
- `src/main/resources/assets/relict/textures/item/wooden_hoe.png`
- `src/main/resources/assets/relict/textures/item/stone_sword.png`
- `src/main/resources/assets/relict/textures/item/stone_pickaxe.png`
- `src/main/resources/assets/relict/textures/item/stone_axe.png`
- `src/main/resources/assets/relict/textures/item/stone_shovel.png`
- `src/main/resources/assets/relict/textures/item/stone_hoe.png`
- `src/main/resources/assets/relict/textures/item/temporal_dust.png`
- `src/main/resources/assets/relict/textures/block/buttercup.png`
- `src/main/resources/assets/relict/textures/block/ruby_block.png`
- `src/main/resources/assets/relict/textures/entity/rascal.png`
- `src/main/resources/assets/relict/textures/entity/human_steve.png`
- `src/main/resources/assets/relict/textures/entity/human_alex.png`

### 生成器本轮写入或补全的 JSON（含保留原内容后追加的标签/语言文件）

- `src/main/resources/assets/relict/blockstates/buttercup.json`
- `src/main/resources/assets/relict/blockstates/classic_jungle_leaves.json`
- `src/main/resources/assets/relict/blockstates/classic_jungle_log.json`
- `src/main/resources/assets/relict/blockstates/classic_jungle_planks.json`
- `src/main/resources/assets/relict/blockstates/classic_jungle_sapling.json`
- `src/main/resources/assets/relict/blockstates/classic_jungle_slab.json`
- `src/main/resources/assets/relict/blockstates/classic_jungle_stairs.json`
- `src/main/resources/assets/relict/blockstates/ruby_block.json`
- `src/main/resources/assets/relict/lang/en_us.json`
- `src/main/resources/assets/relict/lang/zh_cn.json`
- `src/main/resources/assets/relict/models/block/buttercup.json`
- `src/main/resources/assets/relict/models/block/classic_jungle_leaves.json`
- `src/main/resources/assets/relict/models/block/classic_jungle_log.json`
- `src/main/resources/assets/relict/models/block/classic_jungle_log_horizontal.json`
- `src/main/resources/assets/relict/models/block/classic_jungle_planks.json`
- `src/main/resources/assets/relict/models/block/classic_jungle_sapling.json`
- `src/main/resources/assets/relict/models/block/classic_jungle_slab.json`
- `src/main/resources/assets/relict/models/block/classic_jungle_slab_top.json`
- `src/main/resources/assets/relict/models/block/classic_jungle_stairs.json`
- `src/main/resources/assets/relict/models/block/classic_jungle_stairs_inner.json`
- `src/main/resources/assets/relict/models/block/classic_jungle_stairs_outer.json`
- `src/main/resources/assets/relict/models/block/ruby_block.json`
- `src/main/resources/assets/relict/models/item/buttercup.json`
- `src/main/resources/assets/relict/models/item/classic_jungle_leaves.json`
- `src/main/resources/assets/relict/models/item/classic_jungle_log.json`
- `src/main/resources/assets/relict/models/item/classic_jungle_planks.json`
- `src/main/resources/assets/relict/models/item/classic_jungle_sapling.json`
- `src/main/resources/assets/relict/models/item/classic_jungle_slab.json`
- `src/main/resources/assets/relict/models/item/classic_jungle_stairs.json`
- `src/main/resources/assets/relict/models/item/ruby_block.json`
- `src/main/resources/assets/relict/models/item/stone_axe.json`
- `src/main/resources/assets/relict/models/item/stone_hoe.json`
- `src/main/resources/assets/relict/models/item/stone_pickaxe.json`
- `src/main/resources/assets/relict/models/item/stone_shovel.json`
- `src/main/resources/assets/relict/models/item/stone_sword.json`
- `src/main/resources/assets/relict/models/item/stone_sword_blocking.json`
- `src/main/resources/assets/relict/models/item/temporal_dust.json`
- `src/main/resources/assets/relict/models/item/wooden_axe.json`
- `src/main/resources/assets/relict/models/item/wooden_hoe.json`
- `src/main/resources/assets/relict/models/item/wooden_pickaxe.json`
- `src/main/resources/assets/relict/models/item/wooden_shovel.json`
- `src/main/resources/assets/relict/models/item/wooden_sword.json`
- `src/main/resources/assets/relict/models/item/wooden_sword_blocking.json`
- `src/main/resources/data/minecraft/recipe/chest.json`
- `src/main/resources/data/minecraft/recipe/stone_axe.json`
- `src/main/resources/data/minecraft/recipe/stone_hoe.json`
- `src/main/resources/data/minecraft/recipe/stone_pickaxe.json`
- `src/main/resources/data/minecraft/recipe/stone_shovel.json`
- `src/main/resources/data/minecraft/recipe/stone_sword.json`
- `src/main/resources/data/minecraft/recipe/wooden_axe.json`
- `src/main/resources/data/minecraft/recipe/wooden_hoe.json`
- `src/main/resources/data/minecraft/recipe/wooden_pickaxe.json`
- `src/main/resources/data/minecraft/recipe/wooden_shovel.json`
- `src/main/resources/data/minecraft/recipe/wooden_sword.json`
- `src/main/resources/data/minecraft/tags/block/flowers.json`
- `src/main/resources/data/minecraft/tags/block/jungle_logs.json`
- `src/main/resources/data/minecraft/tags/block/leaves.json`
- `src/main/resources/data/minecraft/tags/block/logs.json`
- `src/main/resources/data/minecraft/tags/block/logs_that_burn.json`
- `src/main/resources/data/minecraft/tags/block/mineable/axe.json`
- `src/main/resources/data/minecraft/tags/block/mineable/hoe.json`
- `src/main/resources/data/minecraft/tags/block/mineable/pickaxe.json`
- `src/main/resources/data/minecraft/tags/block/needs_iron_tool.json`
- `src/main/resources/data/minecraft/tags/block/planks.json`
- `src/main/resources/data/minecraft/tags/block/saplings.json`
- `src/main/resources/data/minecraft/tags/block/small_flowers.json`
- `src/main/resources/data/minecraft/tags/block/wooden_slabs.json`
- `src/main/resources/data/minecraft/tags/block/wooden_stairs.json`
- `src/main/resources/data/minecraft/tags/item/axes.json`
- `src/main/resources/data/minecraft/tags/item/flowers.json`
- `src/main/resources/data/minecraft/tags/item/hoes.json`
- `src/main/resources/data/minecraft/tags/item/jungle_logs.json`
- `src/main/resources/data/minecraft/tags/item/leaves.json`
- `src/main/resources/data/minecraft/tags/item/logs.json`
- `src/main/resources/data/minecraft/tags/item/logs_that_burn.json`
- `src/main/resources/data/minecraft/tags/item/pickaxes.json`
- `src/main/resources/data/minecraft/tags/item/planks.json`
- `src/main/resources/data/minecraft/tags/item/saplings.json`
- `src/main/resources/data/minecraft/tags/item/shovels.json`
- `src/main/resources/data/minecraft/tags/item/small_flowers.json`
- `src/main/resources/data/minecraft/tags/item/swords.json`
- `src/main/resources/data/minecraft/tags/item/wooden_slabs.json`
- `src/main/resources/data/minecraft/tags/item/wooden_stairs.json`
- `src/main/resources/data/relict/loot_table/blocks/buttercup.json`
- `src/main/resources/data/relict/loot_table/blocks/classic_jungle_leaves.json`
- `src/main/resources/data/relict/loot_table/blocks/classic_jungle_log.json`
- `src/main/resources/data/relict/loot_table/blocks/classic_jungle_planks.json`
- `src/main/resources/data/relict/loot_table/blocks/classic_jungle_sapling.json`
- `src/main/resources/data/relict/loot_table/blocks/classic_jungle_slab.json`
- `src/main/resources/data/relict/loot_table/blocks/classic_jungle_stairs.json`
- `src/main/resources/data/relict/loot_table/blocks/ruby_block.json`
- `src/main/resources/data/relict/loot_table/chests/classic_jungle_temple.json`
- `src/main/resources/data/relict/loot_table/chests/old_desert_temple.json`
- `src/main/resources/data/relict/loot_table/chests/old_dungeon.json`
- `src/main/resources/data/relict/loot_table/chests/old_house_supplies.json`
- `src/main/resources/data/relict/loot_table/chests/old_mineshaft.json`
- `src/main/resources/data/relict/recipe/buttercup_yellow_dye.json`
- `src/main/resources/data/relict/recipe/classic_chest.json`
- `src/main/resources/data/relict/recipe/classic_jungle_planks.json`
- `src/main/resources/data/relict/recipe/classic_jungle_slab.json`
- `src/main/resources/data/relict/recipe/classic_jungle_stairs.json`
- `src/main/resources/data/relict/recipe/classic_leather_boots.json`
- `src/main/resources/data/relict/recipe/classic_leather_chestplate.json`
- `src/main/resources/data/relict/recipe/classic_leather_helmet.json`
- `src/main/resources/data/relict/recipe/classic_leather_leggings.json`
- `src/main/resources/data/relict/recipe/lapis_ore_blasting.json`
- `src/main/resources/data/relict/recipe/lapis_ore_smelting.json`
- `src/main/resources/data/relict/recipe/old_glass_pane.json`
- `src/main/resources/data/relict/recipe/redstone_ore_blasting.json`
- `src/main/resources/data/relict/recipe/redstone_ore_smelting.json`
- `src/main/resources/data/relict/recipe/ruby_block.json`
- `src/main/resources/data/relict/recipe/ruby_from_block.json`
- `src/main/resources/data/relict/recipe/ruby_ore_blasting.json`
- `src/main/resources/data/relict/recipe/ruby_ore_smelting.json`
- `src/main/resources/data/relict/recipe/stone_axe.json`
- `src/main/resources/data/relict/recipe/stone_from_cobblestone.json`
- `src/main/resources/data/relict/recipe/stone_hoe.json`
- `src/main/resources/data/relict/recipe/stone_pickaxe.json`
- `src/main/resources/data/relict/recipe/stone_shovel.json`
- `src/main/resources/data/relict/recipe/stone_sword.json`
- `src/main/resources/data/relict/recipe/temporal_conversion.json`
- `src/main/resources/data/relict/recipe/temporal_return_classic_birch_fence.json`
- `src/main/resources/data/relict/recipe/temporal_return_classic_birch_fence_gate.json`
- `src/main/resources/data/relict/recipe/temporal_return_classic_birch_leaves.json`
- `src/main/resources/data/relict/recipe/temporal_return_classic_birch_log.json`
- `src/main/resources/data/relict/recipe/temporal_return_classic_birch_planks.json`
- `src/main/resources/data/relict/recipe/temporal_return_classic_birch_sapling.json`
- `src/main/resources/data/relict/recipe/temporal_return_classic_birch_slab.json`
- `src/main/resources/data/relict/recipe/temporal_return_classic_birch_stairs.json`
- `src/main/resources/data/relict/recipe/temporal_return_classic_bricks.json`
- `src/main/resources/data/relict/recipe/temporal_return_classic_cracked_stone_bricks.json`
- `src/main/resources/data/relict/recipe/temporal_return_classic_diamond_block.json`
- `src/main/resources/data/relict/recipe/temporal_return_classic_gold_block.json`
- `src/main/resources/data/relict/recipe/temporal_return_classic_ice.json`
- `src/main/resources/data/relict/recipe/temporal_return_classic_iron_block.json`
- `src/main/resources/data/relict/recipe/temporal_return_classic_jungle_leaves.json`
- `src/main/resources/data/relict/recipe/temporal_return_classic_jungle_log.json`
- `src/main/resources/data/relict/recipe/temporal_return_classic_jungle_planks.json`
- `src/main/resources/data/relict/recipe/temporal_return_classic_jungle_sapling.json`
- `src/main/resources/data/relict/recipe/temporal_return_classic_jungle_slab.json`
- `src/main/resources/data/relict/recipe/temporal_return_classic_jungle_stairs.json`
- `src/main/resources/data/relict/recipe/temporal_return_classic_lapis_block.json`
- `src/main/resources/data/relict/recipe/temporal_return_classic_mossy_stone_bricks.json`
- `src/main/resources/data/relict/recipe/temporal_return_classic_oak_fence_gate.json`
- `src/main/resources/data/relict/recipe/temporal_return_classic_oak_slab.json`
- `src/main/resources/data/relict/recipe/temporal_return_classic_obsidian.json`
- `src/main/resources/data/relict/recipe/temporal_return_classic_snow.json`
- `src/main/resources/data/relict/recipe/temporal_return_classic_stone_brick_slab.json`
- `src/main/resources/data/relict/recipe/temporal_return_classic_stone_brick_stairs.json`
- `src/main/resources/data/relict/recipe/temporal_return_classic_stone_bricks.json`
- `src/main/resources/data/relict/recipe/temporal_return_classic_vine.json`
- `src/main/resources/data/relict/recipe/temporal_return_cobblestone.json`
- `src/main/resources/data/relict/recipe/temporal_return_dirt.json`
- `src/main/resources/data/relict/recipe/temporal_return_glass.json`
- `src/main/resources/data/relict/recipe/temporal_return_grass_block.json`
- `src/main/resources/data/relict/recipe/temporal_return_gravel.json`
- `src/main/resources/data/relict/recipe/temporal_return_mossy_cobblestone.json`
- `src/main/resources/data/relict/recipe/temporal_return_oak_leaves.json`
- `src/main/resources/data/relict/recipe/temporal_return_oak_log.json`
- `src/main/resources/data/relict/recipe/temporal_return_oak_planks.json`
- `src/main/resources/data/relict/recipe/temporal_return_oak_sapling.json`
- `src/main/resources/data/relict/recipe/temporal_return_oak_stairs.json`
- `src/main/resources/data/relict/recipe/temporal_return_old_glass_pane.json`
- `src/main/resources/data/relict/recipe/temporal_return_old_netherrack.json`
- `src/main/resources/data/relict/recipe/temporal_return_old_oak_door.json`
- `src/main/resources/data/relict/recipe/temporal_return_old_oak_fence.json`
- `src/main/resources/data/relict/recipe/temporal_return_sand.json`
- `src/main/resources/data/relict/recipe/temporal_return_stone.json`
- `src/main/resources/data/relict/recipe/vanilla_style_bricks.json`
- `src/main/resources/data/relict/recipe/vanilla_style_chiseled_sandstone.json`
- `src/main/resources/data/relict/recipe/vanilla_style_coal_from_blasting_coal_ore.json`
- `src/main/resources/data/relict/recipe/vanilla_style_coal_from_smelting_coal_ore.json`
- `src/main/resources/data/relict/recipe/vanilla_style_cobblestone_stairs.json`
- `src/main/resources/data/relict/recipe/vanilla_style_cracked_stone_bricks.json`
- `src/main/resources/data/relict/recipe/vanilla_style_cut_sandstone.json`
- `src/main/resources/data/relict/recipe/vanilla_style_diamond_from_blasting_diamond_ore.json`
- `src/main/resources/data/relict/recipe/vanilla_style_diamond_from_smelting_diamond_ore.json`
- `src/main/resources/data/relict/recipe/vanilla_style_gold_ingot_from_blasting_gold_ore.json`
- `src/main/resources/data/relict/recipe/vanilla_style_iron_ingot_from_blasting_iron_ore.json`
- `src/main/resources/data/relict/recipe/vanilla_style_melon.json`
- `src/main/resources/data/relict/recipe/vanilla_style_mossy_cobblestone_from_moss_block.json`
- `src/main/resources/data/relict/recipe/vanilla_style_mossy_stone_bricks_from_moss_block.json`
- `src/main/resources/data/relict/recipe/vanilla_style_sandstone_stairs.json`
- `src/main/resources/data/relict/recipe/vanilla_style_snow.json`
- `src/main/resources/data/relict/recipe/wooden_axe.json`
- `src/main/resources/data/relict/recipe/wooden_hoe.json`
- `src/main/resources/data/relict/recipe/wooden_pickaxe.json`
- `src/main/resources/data/relict/recipe/wooden_shovel.json`
- `src/main/resources/data/relict/recipe/wooden_sword.json`
- `src/main/resources/data/relict/tags/block/classic_jungle_logs.json`
- `src/main/resources/data/relict/tags/item/wood_planks.json`
- `src/main/resources/data/relict/worldgen/biome/classic_jungle.json`
- `src/main/resources/data/relict/worldgen/configured_feature/classic_fancy_oak.json`
- `src/main/resources/data/relict/worldgen/configured_feature/classic_jungle_bush.json`
- `src/main/resources/data/relict/worldgen/configured_feature/classic_jungle_tree.json`
- `src/main/resources/data/relict/worldgen/configured_feature/classic_mega_jungle_tree.json`
- `src/main/resources/data/relict/worldgen/configured_feature/classic_trees_jungle.json`
- `src/main/resources/data/relict/worldgen/placed_feature/classic_fancy_oak_checked.json`
- `src/main/resources/data/relict/worldgen/placed_feature/classic_jungle_bush.json`
- `src/main/resources/data/relict/worldgen/placed_feature/classic_jungle_tree.json`
- `src/main/resources/data/relict/worldgen/placed_feature/classic_mega_jungle_tree_checked.json`
- `src/main/resources/data/relict/worldgen/placed_feature/classic_trees_jungle.json`
- `src/main/resources/data/relict/worldgen/placed_feature/old_desert_well.json`
- `src/main/resources/data/relict/worldgen/placed_feature/old_dungeon.json`
- `src/main/resources/data/relict/worldgen/structure_set/abandoned_houses.json`
- `src/main/resources/data/relict/worldgen/structure_set/classic_jungle_temples.json`
- `src/main/resources/data/relict/worldgen/structure_set/farmsteads.json`
- `src/main/resources/data/relict/worldgen/structure_set/old_desert_temples.json`
- `src/main/resources/data/relict/worldgen/structure_set/old_graves.json`
- `src/main/resources/data/relict/worldgen/structure_set/old_houses.json`
- `src/main/resources/data/relict/worldgen/structure_set/old_mineshafts.json`
- `src/main/resources/data/relict/worldgen/structure_set/old_stone_towers.json`
- `src/main/resources/data/relict/worldgen/structure_set/old_villages.json`

删除：`src/main/resources/data/relict/recipe/classic_jukebox.json`。
本报告：`PRIM_ECOLOGY_AND_CONVERSION_AUDIT.md`。
像素候选、旧模型备份、日志及暂存验证资源在 art/texture-lab 与 build/tmp 下，不属于额外注册内容。

