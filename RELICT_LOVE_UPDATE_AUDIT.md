# Relict 友爱更新验收

开发基线为工作区的 Relict 0.4.7，Minecraft Java 1.21.1、NeoForge 21.1.219、Java 21。愚人节历史参考为 15w14a。

## 游戏变化

- 新生成的旧村庄在原守卫位置放置一只爱之傀儡。傀儡保持原有的非攻击 AI，仍可按原来的粉红羊毛和雕刻南瓜方式搭建。旧村庄结构继续使用保存中的 `GuardianAdded` 标记，已放置过守卫或傀儡的结构重载后不会再生成一只。
- 删除村庄守卫的独立实体和刷怪蛋，旧 ID 通过 NeoForge 注册别名分别解析到爱之傀儡和对应刷怪蛋。已有实体随区块读取迁移，守卫专用的 `GuardHome` 不再使用。旧守卫从新奖杯白名单里移除，爱之傀儡奖杯继续存在。
- 爱心箭由四支普通箭和一朵虞美人无序合成，原版虞美人与旧玫瑰都可用。弓和弩可以发射。命中符合条件的动物只设置原版求偶状态，配对和繁殖仍由动物自己的逻辑完成。幼体、冷却中的动物、钻石鸡、不可繁殖的例外物种及不符合驯服条件的动物不会进入求偶状态。生存中的额外多重射击箭不产生繁殖效果。
- 普通旧地牢通过原有地形检查后才掷一次四分之一概率。友爱变体在原房间范围内使用石英，保留两箱和入口，摆工作台、熔炉及空刷怪笼。原快照的生成器保留中央刷怪笼并设置敌对生物。Relict 采用空笼来适配现代生存。两只箱子各自使用原地牢掉落表，每箱另有 35% 概率给 2～4 支爱心箭。
- 粉红凋灵的召唤、喂糖、治疗与战利品代码沿用现有实现。普通箭、普通凋灵、原版村庄、废弃矿井及毒马铃薯区域沿用各自逻辑。

## 历史资源

未在本次核对的 PCL 相关常见目录找到 15w14a。使用项目内已取得的 `research/historical_assets/15w14a.jar`，SHA-1 为 `1bea9340956b96f2b5452aa576e0cf460990efc6`，与 [Mojang 版本元数据](https://piston-meta.mojang.com/v1/packages/e9349d236c0f4b8760f75621b3eaad538055c759/15w14a.json) 一致。原版 JAR 的 `apl` 是地牢生成器，`wt` 是箭实体，`bkk` 使用铁傀儡图集，`bcl` 定义其模型。核对了模型的 128×128 图集以及头、鼻、躯干、手臂和腿的 UV 坐标，现有 1.21.1 铁傀儡模型可直接使用 15w14a 图集。

| 原版路径 | 本地历史包中的路径 | 尺寸 |
| --- | --- | --- |
| `assets/minecraft/textures/entity/iron_golem.png` | `assets/relict/textures/entity/love_golem.png` | 128×128 |
| `assets/minecraft/textures/items/arrow.png` | `assets/relict/textures/item/love_arrow.png` | 16×16 |
| `assets/minecraft/textures/entity/arrow.png` | `assets/relict/textures/entity/love_arrow.png` | 32×32 |

三张 PNG 均逐字节核对。开发客户端会加载由脚本生成的历史包，普通安装可启用本地 ZIP。独立 JAR 使用现有兼容傀儡图和原版光灵箭材质作为箭的兼容外观。 [Mojang 的 15w14a 公告存档](https://web.archive.org/web/20150401075342/https://www.mojang.com/2015/04/minecraft-snapshot-15w14a-the-love-and-hugs-update/)

## 验证与待验证

- `gradlew.bat --offline compileJava` 和 `gradlew.bat --offline jar` 通过。已核对 JAR 内的爱心箭类、双语、独立配方、箭矢标签、掉落表以及旧守卫资源清理。JAR 的 SHA-256 为 `e8f82c831a474eaf3f7e3e384e3f60c268dd9ed516cd9a6b73395bc8141f228f`。
- 针对性 NeoForge 服务端 GameTest 最终 **11 项全部通过**。覆盖旧实体和刷怪蛋迁移、傀儡和平行为、村庄片段真实放置与重载去重、爱心箭命中及生存多重射击限制、普通箭类型、友爱地牢布局与箱子、奖杯、粉红凋灵、黑曜石船、火把、钻石鸡。日志在 `build/love-update-verify.log`。
- 192 次成功放置中出现 52 座友爱地牢（27.1%）。样本来自服务端受控地形，实际新地图中的区域分布仍待实机抽查。
- 首轮较宽的套件里，现有 `redstoneedgesandcap` 测试报告测试场景里找到 0 只红石虫。本轮范围未涉及红石虫，该测试不计入最终 11 项针对性复测。首轮日志在 `build/love-update-gametest.log`。
- 客户端实际显示、各面/肢体的画面、多人弓弩手感及长期生存新档巡查待验证。服务端注册和资源加载已由 GameTest 验证。

## 文件

- Java：`april/AprilContent.java`、`april/LoveArrow.java`、`client/AprilRenderers.java`、`client/HistoricalMobRenderers.java`、`expansion/OldDungeonFeature.java`、`historical/HistoricalContent.java`、`historical/HistoricalMobs.java`、`world/OldVillageStructure.java`。路径相对于 `src/main/java/com/foam/relict/`。
- 资源：`assets/relict/lang/en_us.json`、`assets/relict/lang/zh_cn.json`、`assets/relict/models/item/love_arrow.json`、`data/minecraft/tags/item/arrows.json`、`data/relict/recipe/love_arrow.json`、`data/relict/advancement/recipes/prim_history/love_arrow.json`、`data/relict/loot_table/chests/love_dungeon.json`、`data/relict/tags/entity_type/trophy_subjects.json`。从资源目录移除 `assets/relict/textures/entity/village_guard.png` 和 `assets/relict/models/item/village_guard_spawn_egg.json`。
- 工具：`tools/prepare_april_historical_pack.py`、`tools/tests/PrimContentProbe.java`、`tools/tests/VillageSpawnPProbe.java`。
- GameTest：`LoveUpdateGameTest.java`、`Prim030TrophyGameTest.java`、`PrimFixGameTest.java`，位于 `tools/gametest/java/com/foam/relict/qa/`。
- 维基本地更新：`docs/relict/april-fools.md`、`docs/relict/structures.md`。
