# 人类日常、农舍差异与经典狼

日期：2026-11-08。平台：Minecraft 1.21.1 / NeoForge 21.1.219 / Java 21。

## 本批内容

### 人类日常

保留现有睡觉、床与家绑定、开关门、敌意、装备、残血撤退进食及死亡掉落。新增 `HumanDayGoal`：

- 白天、没有战斗目标时，搜索家附近横向 10 格、上下 2 格的已加载区域，不强制加载区块。
- 只照料本模组成熟的小麦、胡萝卜、马铃薯；从正常方块战利品中扣除一份对应种植材料，原位补种，其余实际掉落到地面。没有凭空生成种子，没有自动制造或种植扩张。
- `mobGriefing=false` 时不改农作物。
- 雨天优先寻找有实地面、头部空间和屋顶的位置，走进去并持续停留到雨停。战斗、逃跑吃东西和夜间睡觉优先。

### 两种农舍差异

沿用已有两套建筑和注册 ID，不伪称新增三个结构：

- 木农舍：保留木屋、门廊、小麦田；新增门廊座位，箱子偏向面包、种子、线、皮革、鱼竿和少量木板。
- 石农舍：保留石屋、侧工作间、烟囱、炉子、切石机、胡萝卜与土豆田；新增工作间外木料堆，箱子偏向农作物、煤、火把、少量铁锭和低概率旧铁镐。
- 每个箱子 3～5 次抽取；工具随机剩余约 35%～80% 耐久。旧通用战利品表仍保留，其他房屋不受影响。
- 居民仍采用已有每屋 1～2 人、持久化防重复生成和家绑定规则。已存在区块不重建、不清空。

### 独立经典狼

- 注册 `relict:classic_wolf`，刷怪蛋 `relict:classic_wolf_spawn_egg`；中英文显示为“狼”/“Wolf”，不加 PRIM 前缀。不替换原版狼。
- 三张野生、驯服、愤怒皮肤逐字节来自本地官方 Beta 1.5 客户端；导入前以 `b1.5.json` 的官方 SHA-1 校验客户端。尺寸均为 64×32，不重绘。
- 复用 1.21.1 狼的经典比例模型与坐下、走路、摇水动作；独立渲染器移除现代狼铠层和额外染色项圈层，使用历史驯服皮肤自带项圈。不是新建一套原创模型。
- 野生 8 血、驯服 20 血；每根骨头 1/3 驯服机会。驯服后支持坐下切换、跟随、护主、猪肉回血；受袭会反击及召集同类，野狼会追逐模组羊。
- 采用简化目标列表，不加入避开羊驼、追狐狸/兔子、繁殖或狼铠；不声称逐行移植 Beta 旧寻路器，底层仍是现代路径寻路和驯服存档。
- 使用游戏内置狼声音事件，音量 0.4；未打包或伪称导入历史 OGG。
- 仅为旧世界森林、白桦林添加自然生成，权重 5，每群 2～4。放置条件限制旧世界草地与亮度，不向原版主世界群系添加狼。不修改全局生物上限。
- 无额外素材掉落，无现代繁殖子代回退为原版狼的漏洞。主人、坐下状态、实际生命值使用正常 NBT 持久化。

## 验证

- `compileJava` 首次生产编译成功。
- `gradlew.bat --offline -PprimJungleGameTest runJungleTest --console=plain`：全部 **28 项 required GameTest 通过**，33 秒。日志：`build/tmp/companions-gametest.log`。
- 新增两项覆盖：独立狼注册、真实骨头交互、所有者、坐下切换、回血、拒绝狼铠、生命值与所有者存档、森林狼群配置、两套战利品解码；人类收割补种及剩余掉落、mobGriefing、避雨目标与实际导航请求。原有夜间回屋、开关门、战斗、装备掉落等回归测试继续通过。
- 测试中的猪人需设为持久化：其他批次的远处模拟玩家会触发天然距离消失。仅修正测试夹具，不改变生产猪人的消失行为。新增避雨夹具也已加入真实实体与接地状态；未用放宽断言掩盖失败。
- 三张狼纹理逐字节比较通过（均 64×32）；全部 **1016 个资源 JSON** 解析通过。
- 世界生成通用静态校验器返回 **2 error / 0 warning**，不是全绿：报告旧有丛林引用 `minecraft:patch_grass_jungle` 和 `minecraft:vines` 缺失。已直接核对本工程的 `neoforge-21.1.219-client-extra-aka-minecraft-resources.jar`，两个 `data/minecraft/worldgen/placed_feature/*.json` 均真实存在，且整套 GameTest 已实际加载注册表，因此属于静态校验器没有解析这些原版外部资源造成的误报；未改动丛林或全局技能脚本掩盖错误。原始结果保留在 `build/tmp/companions-worldgen.log`。
- 恢复普通构建源集后的 `compileJava processResources` 成功，3 秒。日志：`build/tmp/companions-normal-compile.log`。
- 没有操作用户屏幕；没有客户端目视检查、多人联机测试，也没有实际长时间观察狼群自然出现。自动测试不等于客户端画面验收。

## 文件

代码：`historical/ClassicWolf.java`、`historical/HumanDayGoal.java`、`historical/HistoricalContent.java`、`historical/HistoricalMobs.java`、`client/HistoricalMobRenderers.java`、`world/FarmsteadStructure.java`。

资源：`textures/entity/classic_wolf{,_tame,_angry}.png`、`models/item/classic_wolf_spawn_egg.json`、`lang/zh_cn.json`、`lang/en_us.json`、`data/relict/neoforge/biome_modifier/classic_wolves.json`、`loot_table/chests/woodland_farm_supplies.json`、`loot_table/chests/stone_farm_supplies.json`。

工具：`tools/prepare_classic_companions.py`、`tools/gametest/java/com/foam/relict/qa/ClassicCompanionGameTest.java`、`ShadowResidentGameTest.java`。

当前目录无可用 Git 基线，不能提供 Git diff；没有修改原有注册 ID、改写旧区块或导出到外部模组目录。本批不包括之前作为后续想法提出的洞穴和环境渲染改造。

## 2026-11-08：生活 AI 与测试环境修复

### 实际行为修改

- `HumanRestGoal.java`：只选完整、未被他人占用且路径可达的床。记忆中的床不可达时继续寻找其他床；途中床被占用、损坏或道路堵塞会退出并重新搜索。近床睡觉还检查视线，不隔墙直接躺下。仍保留夜间睡眠、床与家记忆及正常门交互。
- `HumanDayGoal.java`：工作与避雨按距离筛选可达路径，跳过封闭农田或进不去的遮蔽点；重算路径失败时终止本次任务，而非无限对着不可达位置移动。收割增加碰撞视线检查，不能隔墙采收。种子扣除、掉落和 mobGriefing 规则不变。

### 测试失败原因与修正

- `HumanLifeGameTest.routine` 原出生点可能跨入测试未保持运行的相邻区块，导致人类没有正常 AI tick。将整栋夹具和演员放在同一运行区块，独立测试批次；僵尸设置持久化与头盔，避免距离消失或日晒伤害伪造战斗结果，并要求实际受伤来源是人类。
- `EcologyGameTest.beePollination` 只改时间、未固定天气，且切换时间后天空亮度和雨量可能尚未更新。现在显式准备晴天、清除雨量/雷暴亮度并刷新天空；结束后恢复时间和天气。**没有修改蜜蜂生产行为来绕过雨天或夜间限制**，仍走原生回巢 AI，不直接增加蜂蜜。
- `ClassicCompanionGameTest` 同样固定日间环境，并新增封闭农田不可达检查。
- 新增 `occupiedAndBlockedBeds`：更近的封闭床不阻塞可达床、占用床不可抢占、破损床不作为目标。
- 验证过程中另发现猪人两组测试演员跨区块的相同夹具问题，仅修正 `ShadowResidentGameTest.pigmenAlertSameKind` 的布局，不改猪人的玩法代码。

### 验证结果

- 最终 `gradlew.bat --offline -PprimJungleGameTest runJungleTest --console=plain`：**全部 31 项 required GameTest 通过，23 秒**。日志：`build/tmp/human-routine-fix.log`。
- 覆盖开门、通过后关门、夜间回床睡觉、白天醒来、床记忆存档、人类攻击僵尸、床占用与可达性、隔墙农田、避雨，以及蜜蜂授粉、原生回巢且蜂蜜不凭空增加。黑面史蒂夫、狼及其他已有回归测试也通过。
- 没有客户端目视验收或多人测试，没有操作用户屏幕。不是把自动测试称作真人实机体验通过。
- 普通源集 `compileJava processResources` 成功，2 秒；日志 `build/tmp/human-routine-compile.log`。本轮无外部导出。

## 2026-11-09：人类与黑面史蒂夫背包

- 两者新增独立的 27 格持久化背包。空闲时向附近可达的物品走去，近身拾取沿用原版生物流程，遵守拾取延迟和 mobGriefing；装不下的数量留在地上，不自动换装。
- 两者白天都能照料可达的模组农田：收割成熟作物、消耗实际种植材料补种、把收成存入背包。空耕地也可消耗背包里的种植材料补种。不隔墙操作，满包后多余收成落地。
- 无战斗目标且未满血时，优先取用背包内的食物，实际消耗并恢复生命，满血停止；原有出生口粮、备用工具、残血撤退和反击机制保留。中断或读档时归还尚未吃完的份额，死亡时已在副手的份额与背包分别结算。
- `ResidentItems` 保存物品数量和组件，`ResidentMeal` 记录进食中的物品；兼容旧的口粮和装备数据。没有新增玩家操作界面或修改实体 ID。
- NeoForge 自动游戏测试：**35 项全部通过**，日志 `build/tmp/resident-inventory-gametest.log`。新增覆盖主动走近并拾取、部分装入、两类实体种植和空闲进食、连续读档守恒、死亡时数量与工具组件。未做客户端目视验收。
