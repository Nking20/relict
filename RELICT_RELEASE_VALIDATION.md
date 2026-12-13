# Relict 0.4.7 发行验收

## v24 全资源内置导出 · 2026-11-29

本次交付文件为 `exports/relict-0.4.7-20261129-full-v24.jar`。SHA-256 为 `b56838a088df3c3973056ff9be3952e3600d979d9a03901df8a095f281e2a6c7`，共 2,978 个 ZIP 条目。

`exportLocalJar` 内置生成后的历史资源包中所有 `assets/` 运行资源。隔离构建和校验通过，288 项视觉资源和 19 段音效与历史资源包逐字节匹配。声音表合并后保留 20 个事件，其中 7 个使用原快照音效。与上一份 v24 本地成品对照，新增 19 个 OGG 文件并合并 `sounds.json`，其余文件均逐字节一致。安装只需将此 JAR 放入 1.21.1 NeoForge 的 `mods` 目录。已更新资源清单中的新增音效及合并声音表条目。

本轮校验范围为资源构建与成品完整性。默认构建目录曾残留测试夹具，最终用隔离输出重新打包，同时在成品构建加入对应排除规则。 [构建日志](build/export-full-v24-isolated.log)

## v24 定向验收 · 2026-11-29

本次基于 `relict-0.4.7-20261129-local-v24.jar`，范围为版本依赖、旧指令、开发资源入口、巨石柱定位、柱群和经典动物回归。以下 v17 记录保留原日期与结果。本轮沿用已有发行级验收，未重跑多人联机、资源授权和长期性能。

| 项目 | 结果 |
| --- | --- |
| 依赖范围 | 两包 `neoforge.mods.toml` 均解析为 Minecraft `[1.21.1]`、NeoForge `[21.1.219,)`，均适用于客户端与服务端。成品定位探针使用 21.1.219 专服。Gradle 属性供原资源模板展开，依赖版本未升级。 [NeoForge 1.21.1 元数据文档](https://docs.neoforged.net/docs/1.21.1/gettingstarted/modfiles/) |
| 旧指令 | 移除 `/prim locate monolith`、`/prim trophy give` 和旧根。GameTest 验证管理员也无法执行或补全，独立服控制台同样拒绝。奖杯创造栏、编辑器权限和存档与网络编码回归通过。子命令 `/locate structure relict:monolith` 保留原版样式及点击传送。 |
| 开发历史包 | 开发启动仍可通过 Gradle 的 `relict.devHistoricalPack` 加载开发资源。普通 JAR 排除了 `DevHistoricalPack`，本地导出从同一普通 JAR 添加历史外观。两包均通过开发类、旧奖杯命令类和测试夹具的排除断言。 |
| 柱群 | 测试核对 3–4 根的设计范围、主柱与副柱宽度、间距、Y=127 草顶、水腔、基岩、群系及边境避让、跨区块与查询一致性。固定种子 0 的实测样本有 3 根。四个工作线程按两种顺序各验证 67 个原型区块，采样一致。测试日志记录 307 ms。遗迹候选过滤沿用 v24。 |
| 定位 | 只读取 `getChunkNow` 返回的已加载区块，逐根检查柱心样本。样本不符时跳过该候选，无法读取全部柱心时明确标为预测。实测已加载地貌匹配及改动样本拒绝均通过。非旧世界、搜索范围无候选及旧档缺失 `monoliths` 时默认关闭有回归覆盖。已有玩家区块保留原地形。 |
| 经典动物 | 保留 v24 AI，受惊牛避开陡降、火和水沟，安全地面上的对照牛正常逃跑，深水上浮测试通过。此轮未改动物行为源码。 |
| 全量回归 | **97/97 必需用例通过**，包括原有 95 项及 v24 的经典动物避险用例和新增定位用例。与已移除命令相关的奖杯测试改为验证旧入口拒绝，保留原有目录、编辑器及同步断言。日志 `build/v24-release/gametest-async.log`。 |
| 构建与成品 | 隔离 `clean build exportLocalJar` 成功，两包通过元数据、ZIP、资源和开发残留检查。验证器发现第一份并行隔离尝试缺少类文件，最终通过显式隔离 Java 输出目录并串行重建恢复。最终构建日志 `build/v24-release/build-async.log`。 |

定位使用候选格的距离下界剪枝及每生成器最多 512 项的共享缓存。缓存命中时直接返回距离。冷搜索交给后台线程，每个旧世界同时只允许一个冷搜索。命令异步受理时即时返回 `1`，最终距离随聊天结果返回。区块核验仍在服务端线程执行，定位不会强制加载区块。

在成品 NeoForge 21.1.219 专服、种子 0 的针对性探针中，原点冷搜索约 **2,416 ms** 后返回无候选。它仍在搜索时，随后的控制台命令约 **320 ms** 即收到回应，同世界第二个定位请求被拒绝。距一个已知候选 7 格的查询约 **294 ms**，缓存复查 **48 ms**，均返回同一预测坐标 `(-5880, 132, -7937)`。这些是包含控制台排队的单次端到端数据。 [探针摘要](build/v24-release/locator-async.log)

| 最终 JAR | ZIP 条目 | SHA-256 |
| --- | ---: | --- |
| `exports/relict-0.4.7-20261129-rc-v24-final.jar` | 2,799 | `8abc5a91e3d42edca888aed5c0ed87468cfafe2e077df7ec8fa43f2b9c883cd5` |
| `exports/relict-0.4.7-20261129-local-v24-final.jar` | 2,954 | `ccc83484d492678ae007c77a5d7bbdf4a950a9637ab69447b2fbebb63b696c33` |

本地版的 288 个历史视觉替换保持原哈希，与 v24 对比有 1,095 个视觉及音效文件逐字节一致。`RELICT_HISTORICAL_RESOURCES.json` 只更新本轮改动的中英文语言文件哈希。公开发行资源决策沿用既有验收结论。

本轮文件包括 `gradle.properties`、`build.gradle`、`OldWorldCommands.java`、`OldWorldChunkGenerator.java`、`InfdevMonoliths.java`、`en_us.json`、`zh_cn.json`、`ReleaseValidationGameTest.java`、`Prim030TrophyGameTest.java`、`tools/validate_relict_release.py` 和三个发布记录文件。删除 `MobTrophyCommands.java`。输出及临时验证材料位于 `exports/` 和 `build/v24-release/`。

## v17 验收基线

2026-11-28（北京时间）。工作区基线为 `0.4.7-20261128-local-v16`。本轮产物标为 v17，Mod ID 与模组版本号仍为 `relict` 和 `0.4.7`。当前目录缺少可用 Git 元数据，改动列表来自本轮实际读写记录。

## v17 功能冻结复验 · 2026-11-28

本节记录功能冻结复验。下方保留初次 v17 验收及其日志，便于对照。

### 花卉与红石虫

每个固定种子对旧平原、旧森林、旧白桦林各采三处 9×9 区块窗口，共采 729 区块次。窗口以群系内部为目标，按实际群系条件计数。原配置扩大采样后，毛茛花在三个种子中都少于芍药。原配置的毛茛花斑块触发率为 1/9、每次尝试 5 个位置，芍药为 1/10、每次 6 个位置。每区块的名义尝试比约为 0.93。毛茛花斑块改为 7 次尝试后约为 1.30，实际植株仍取决于地表等放置条件。修改限于毛茛花的单斑块 `tries`，原群系、触发率、散布半径和芍药配置继续沿用。

| 固定种子 | 原配置芍药 / 毛茛花 / 成簇毛茛花 | 修复后芍药 / 毛茛花 / 成簇毛茛花 | 修复后毛茛花与芍药之比 |
| --- | ---: | ---: | ---: |
| `-8385006862951228763` | 121 / 112 / 76 | 121 / 149 / 117 | 1.23 |
| `0` | 113 / 93 / 57 | 113 / 131 / 99 | 1.16 |
| `1030` | 168 / 167 / 128 | 168 / 225 / 198 | 1.34 |

独立样本的比例均符合原 GameTest 规则。两种花在三种目标群系都出现，毛茛花总数大于芍药且不超过两倍，至少半数毛茛花有邻株。种子 0 也在全量套件内验证，包括原版花盆接收芍药。前后各三次调查原始日志位于 `build/freeze-validation/flower-*.log` 和 `flower-fixed-*.log`。

`redstoneEdgesAndCap` 的夹具原先只强加载一个块，固定等 25 刻后把六个实体添加到旧世界。`addFreshEntity` 接受实体后，空间查询还依赖相应区块达到实体加载及查询状态。首次改为等待就绪仍超时。最终夹具改在旧世界固定区块 `(23, -31)`，临时强加载周围 5×5，等待 `areEntitiesLoaded` 后再检查维度、注册类型、添加返回值、存活状态、查询 AABB、UUID 及移除原因。六只实体全部进入查询。原有 6 只上限、64 次边沿脉冲、信号 15 的首次触发、稳定供电保持和再次上升边沿均通过，同时新增验证同一游戏刻的重复触发受限。生产红石逻辑沿用 v17。

### 成品和实装测试

| 检查 | 本轮证据 |
| --- | --- |
| 全量 GameTest | 最终一轮 **95/95 通过**，运行了全部五个命名空间的用例，95 项均为必需。`gametest-final-03.log` 记录用例运行 1.825 分钟。包括花卉、红石虫、人类跑开后进食、黑面史蒂夫拾物、钩索、薯巨头十阶段、相册、经典海绵及巨石柱。 |
| 构建与静态检查 | Gradle 隔离 `clean build exportLocalJar` 成功，日志 `build/freeze-validation/clean-build.log`。干净构建输出与两份最终导出按 ZIP 条目逐字节一致。两份最终 JAR 均通过 ZIP 完整性、1,966 份 JSON、588 对中英文本、11 项原版覆盖、112 项岁月尘配方和开发夹具排除检查。本地包的 288 项历史视觉替换逐文件一致，本轮实装使用普通候选包。 |
| 独立专用服务器 | Minecraft 1.21.1／NeoForge 21.1.219，标准安装器生成的服务端运行参数，包中唯一模组为下表普通候选 JAR。通过初次启动和优雅关服后重启，分别到达 `Done (8.372s)` 与 `Done (3.176s)`。用户授权的 EULA 接受仅写入隔离目录。 |
| 独立客户端与相册双人往返 | Minecraft 1.21.1／NeoForge 21.1.220，两个隔离客户端各自只安装普通候选 JAR。都加载 Relict 资源、连接独立服并进入游戏。两个客户端在同一条服务端命令中进入预先配对的相册门，均到达旧世界。用同样的方式返回主世界，两人均成功。客户端以静音和最小化方式启动。此场景使用预置关联；玩家手动配对和传送途中掉线另列。 |
| 经典海绵 | 独立服在 `x=15/16` 区块边界放置两个重叠海绵。重启后两处目标仍干燥。移除第一块后，`x=13` 正常回流，重叠保护处 `x=16` 继续干燥。 |
| 薯巨头 | 独立服召唤第 4 阶段的持久化夹具。取消强加载后实体退出查询，重新加载后恢复原阶段。夹具停用 AI，无活跃波次。十阶段、护盾、波次 NBT 和奖励由 GameTest 覆盖。 |
| 巨石柱 | 独立服种子 `0` 在 `(-5767, 2169)` 核对 Y=127 草顶。以四批各 64 个区块执行强加载，并逐块检查加载成功。耗时 3.05、1.84、1.88、1.24 秒，含命令调度与检测，合计 8.01 秒。这是一次短程生成数据。 |
| 旧世界区块长测 | 同一种子在相邻未采区域追加 32 批各 64 个区块，2,048 个目标区块全部完成加载。逐批合计 67.53 秒，单批 0.67–10.80 秒。`tick query` 的平均刻时从 17.1 ms 到 26.7 ms，末次样本 P95 80.0 ms、P99 415.6 ms。期间两次超出服务端进度，分别积压约 7.7 秒、3.6 秒。同机有两个客户端和全量 GameTest，数据不能归因到巨石柱算法；仍需独占服务端长时间探索和内存记录。最后主动结束两个测试客户端，服务端记录连接重置，随后正常停止。 |

实装日志见 `build/freeze-validation/` 下的 `standalone-suite.log`、`standalone-muted-suite.log`、`server/standalone-first.log`、`server/standalone-restart.log` 和 `server/standalone-multiplayer.log`。两个客户端日志位于 `clients-muted/FreezeAlpha/launch.log` 与 `clients-muted/FreezeBeta/launch.log`。可复跑工具为 `tools/validate_relict_installed.py`。

全量复跑历史见 `build/freeze-validation/`。`gametest.log` 为 94/95，红石夹具在等待实体加载时超时。`gametest-final.log` 为 93/95，花卉和红石均已通过，人类因随机寻路未离开 16 格危险半径，拾物测试的钻石因随机初速偏离。`gametest-final-02.log` 为 94/95，两个 AI 夹具通过，钩索测试查询相邻区块时没有拿到刚注册的挂钩。将两处 AI 的随机输入固定，并将原 12 格钩索射线放进同一实体跟踪区块。原 AI、钩索逻辑、测试超时和有效断言全部沿用。最终 `gametest-final-03.log` 为 95/95。

```powershell
.\gradlew.bat --offline --max-workers=2 -I build/release-validation/isolated-build.gradle clean build exportLocalJar
.\gradlew.bat --offline -PprimJungleGameTest '-PprimGameTestNamespaces=relict,minecraft,relict_survival_test,relict_earth_test,relict_flower_test' -PprimGameTestDir=build/freeze-validation/gametest-final-03 runJungleTest
python tools/validate_relict_release.py --jar exports/relict-0.4.7-20261128-rc-v17-freeze.jar
python tools/validate_relict_release.py --jar exports/relict-0.4.7-20261128-local-v17-freeze.jar --art-pack build/release-clean-output/prim-local/PRIM-Historical-Local.zip
```

### 普通包和本地历史包

| 最终产物 | ZIP 条目 | SHA-256 |
| --- | ---: | --- |
| `exports/relict-0.4.7-20261128-rc-v17-freeze.jar` | 2,795 | `dbdd0afeea244da35f5a295872113a786372710d905a2488a753bbfeb3a70f39` |
| `exports/relict-0.4.7-20261128-local-v17-freeze.jar` | 2,950 | `6b10cf0cbcf585653b5faf18482db3faef201b155ac85fd1212e7f25c11eaa2b` |

两个 JAR 都将运行所需的 Relict 内容打包。普通包另引用已安装 Minecraft 的内置资源。本地包在相同游戏逻辑上附加 288 项历史视觉替换，其中覆盖旧条目与新增归档条目都会记录。导出时使用本地参考档案，玩家安装成品时无需这些档案或本机路径。

逐文件证据见 [RELICT_HISTORICAL_RESOURCES.json](RELICT_HISTORICAL_RESOURCES.json)。普通包 `assets/relict` 的 1,157 个文件中，187 项匹配历史档案字节或像素，147 项通过资源 ID 引用已安装 Minecraft 内容，1 项带 Tutes-cn & Sweetink 的声明，余下 822 项以项目路径作为当前来源线索。288 项本地视觉替换中，150 项匹配已列历史档案，138 项由历史包工具组装或仍缺逐文件来源。清单为每项保留归档路径、哈希或项目路径线索及待确认风险。Minecraft 客户端、旧音效、Earth 参考档案和项目衍生素材的来源记录不能证明可公开再分发。已保留作者现有资源和第三方许可证文本，最终授权决定由作者作出。 [Minecraft EULA](https://www.minecraft.net/en-us/eula) · [Minecraft 使用指南](https://www.minecraft.net/en-us/usage-guidelines) · [Tutes-cn & Sweetink's Items 上游声明](https://modrinth.com/mod/tutes-cn-sweetinks-items/version/v1.2.0beta)

### 存档与本轮改动范围

- `relict` 和 `0.4.7` 保持原值，注册 ID、存档格式、巨石柱及经典海绵机制沿用 v17。毛茛花修正仅在后续生成区块生效。新建世界启用巨石柱，缺少 `monoliths` 字段的旧档默认关闭。请用副本抽查旧新区块交界。
- 需要前往种子 `-8385006862951228763` 的 `新的世界 (76)` 新地形时，可在允许命令的世界运行 `/execute in relict:old_world run tp @s 3506 132 -2669`。这是生成器找到的最近候选，目标区块须在启用巨石柱后生成。种子 `0` 有实测坐标 `-5767 132 2169`。
- 运行时内容改动为 `src/main/resources/data/relict/worldgen/configured_feature/patch_buttercup.json`。测试和构建改动为 `build.gradle`、`tools/gametest/java/com/foam/relict/qa/FlowerWorldgenGameTest.java`、`PrimFixGameTest.java`、`HumanLifeGameTest.java`、`ResidentInventoryGameTest.java`、`PotatoUseGameTest.java`，以及 `tools/gametest/java/com/foam/relict/world/ReleaseValidationGameTest.java`。
- 新增 `tools/relict_release_asset_inventory.py`、`tools/validate_relict_installed.py`、`RELICT_HISTORICAL_RESOURCES.json` 和上表两份导出。更新本报告及 `RELICT_UPDATE_LOG.md`。

### 公开 Beta 前的最小人工清单

**发行判断为内部候选，暂缓公开 Beta 和 Stable。** 自动化回归与成品基础运行已经达标。公开发布仍取决于普通包资源的分发授权，以及以下多人和性能验收结果。本地历史版供本地使用与历史外观核对。

1. 作者根据逐文件清单确认普通候选包的可分发范围，优先处理历史原素材、衍生资源、上游 PNG 和缺少确证的来源；核实署名和许可证义务。保留两套本地验收包作为证据。
2. 两名真实玩家用实际照片配对相册，验证等待加载中断线或死亡后重登，随后在有护盾和活跃召唤物时共同打一次薯巨头，安排卸载并重启，确认波次、锚点和唯一奖励。
3. 用有代表性的旧档副本搭配拟支持的 JEI 和其他模组探索旧新区块接缝，观察长时卡顿和内存。顺手验证原版与第三方木板的配方、第三方含水块和两个发行外观的关键材质。

## 初次 v17 验收记录

## 修复内容

| 范围 | 核实与处理 |
| --- | --- |
| 本地化 | 补了 `old_plains` 与经典海绵的中英文名称，毒鳍、瘟疫鲸和对应刷怪蛋改成短名，补七条马铃薯生物及 Boss 字幕。核对过 `24w14potato` 客户端原始英语条目，两种生物的官方英语名确带 `Slab`，本轮短名是作者要求的命名偏离。 |
| 文本引用 | 核对了 588 对双语键、空值、格式占位符、群系、进度显示与音效字幕的资源引用。毒马铃薯村民走原版交易和原版界面，当前没有专用村民交易或自定义死亡消息语言键。 |
| 矿掘 TNT | 保护标记现在在物品实际进入合并时继承。旧注入发生在判定之前，属于不同拾取者或无法合并的地面物品也会被误标。 |
| 红石 | 读取更新前的电线强度时允许方块状态已被其他更新替换，避免读不存在的属性。红石虫功能继续限定在旧世界。 |
| 相册 | 玩家死亡和玩家对象更换时撤销待处理传送并释放区块票据。多人等待期间若传送关联被改到同维度的另一个位置，按新坐标申请票据，沿用已有截止时间。目的地安全检测、关联存档格式、退出清理和返回路径沿用现有逻辑。 |
| 薯巨头 | 已失效的波次生物重载后会清理，Boss 确认死亡或被永久移除时会清理已加载召唤。收回跑离竞技范围的召唤物改为每 10 刻检查，找不到可用位置可清掉该对象，避免反复寻位。已加载角斗场在无人活动时仍能结算消失的波次，停止对玩家发动战斗。真正死亡后才结算锚点，避免被取消的死亡事件提前占用奖励状态。 |
| 既有内容 | 对照了人类、黑面史蒂夫、Herobrine、守林人、冰术师、野火、淘气鬼、粉红凋灵、爱之傀儡、奖杯、药水、法杖、蓄跃靴、风角、钩索和反应核的代码与回归覆盖。奖杯测试按实际白名单和 26 个当前对象核对，巨木测试统计 Relict 版蘑菇，猪人回归验证普通猪人只在被击中时单独反击。 |

## 巨石柱（Monolith）

旧版 Infdev 20100611 至 Alpha v1.1.2_01 有地形密度异常导致的高耸地层。实际游戏截图可见近直壁、分段棱线和平草顶。多数版本的石体下方有大水腔，部分 Infdev 构建下方为空洞。Relict 采用带基岩底和水腔的版本特征，保留现代旧世界的整体地形布局。历史种子与早期生成算法的同坐标复现不属于此次适配。 [版本、原始游戏截图与样例种子](https://a.osmarks.net/content/mcdf_en_all_2025-10/Java_Edition:Monolith)

| 参数 | 当前实现 |
| --- | --- |
| 位置与频率 | 仅由旧世界生成器生成。每个 1024×1024 水平网格有三分之一概率选候选，实际频率还受地势、群系及结构避让过滤影响。候选中心距网格边至少 96 格。|
| 尺寸 | 两个轴的半宽独立取 24–39 格，完整宽度约 49–79 格。直壁、削角，Y=127 为平草顶，下面三层泥土和旧石。 |
| 水腔 | 保留 Y=0 的基岩。距外缘至少 5 格的内部形成水腔，海平面以下用水，以上到石顶之间有空气。腔顶大致在海平面以上 12–32 格，略有起伏。 |
| 避让 | 整体避开毒马铃薯地形及群系采样边缘、启用的坐标墙和远境边缘；为砖块金字塔、旧要塞、旧村庄、矿井候选入口预留距离。长矿井末端、数据包另加结构和已有区块边缘仍需抽查。 |
| 稳定性 | 噪声填充、地表和高度/列查询使用同一个种子候选。每次生成只写当前区块，不读取相邻实体区块。候选缓存限每线程 32 个格，旧地形的工作缓冲仍是线程局部。无独立战利品或新矿物。 |

## 经典海绵（Classic Sponge）

Classic 0.0.19a 引入海绵，旧机制在距离 2 格的方形范围内排水，打破后触发水体回流。最早一版还有阻止熔岩的历史记载，Relict 采用后续只阻水的行为并修复重叠时移除一个就淹没另一个的问题。核对 Mojang 的 `c0.30_01c` 客户端 `terrain.png` 第 48 个 tile（x=0 至 15，y=48 至 63），16×16 RGBA 的像素 SHA-256 为 `2db6f949f72fd233ad140e424ceae620ae6f71bfc42372f8020421cc244e4b59`。本地版内置该原图，普通候选包用现行 Minecraft 内置海绵纹理。 [Notch 的 Classic 发布记录](https://blog.omniarchive.net/archive/) · [Classic 海绵历史与机制](https://mcdf.wiki.gg/wiki/Java_Edition:Sponge) · [Mojang Classic 0.30 客户端清单](https://piston-meta.mojang.com/v1/packages/9392d3f635770ac4dfd3f8c9444f319b00b08945/c0.30_01c.json)

- 独立方块和物品为 `relict:classic_sponge`，Relict 主创造栏可取，一块原版干海绵在工作台或背包合成格换一块，破坏掉落自身，沿用原版海绵的基础方块属性。
- 半径 2 的 5×5×5 立方体清除源水、流动水、气泡柱和原版水生植物。可脱水的 `waterlogged` 方块保留原方块与方块实体。清除的水生植物不会产生额外掉落。现代海绵的吸水与烘干机制沿用原版。
- 流向保护区的水、桶倒水和正常放置入口都会受阻。移除时对半径 3 内的现有水安排原版流体刻，重叠范围由剩余海绵继续保护。熔岩沿用普通流体规则。
- 服务端按维度存储海绵坐标和跨区块待回流操作。加载时在相关区块协调，放置和拆除只检查附近已加载区块，不主动加载邻区块。空闲时不扫描方块。不能通用脱水的第三方液体容器保守保留，直接写区块数据的编辑器和特殊流体实现仍需兼容性验证。

## 11 项原版配方

保留这 11 项覆盖。旧木板属于原版木板总标签，旧圆石也属于原版石质工具材料，直接撤去差集会使同形状的原版结果与独立 Relict 结果竞争。把旧材料移出通用标签会影响旧世界其他合成和跨模组标签用途。现行覆盖只从对应标签扣掉 Relict 组合，原版或其他模组仍可把普通材料放进同一个基准标签。

| 原版 ID | 目的与代价 |
| --- | --- |
| `chest` | 区分原版箱子和 `classic_chest`，旧木材与普通木材不能混在这一配方。 |
| `wooden_axe`、`wooden_hoe`、`wooden_pickaxe`、`wooden_shovel`、`wooden_sword` | 五项均保留普通木板标签和原版木棍条件，排除 Relict 木板以保留旧木工具的专用配方。 |
| `stone_axe`、`stone_hoe`、`stone_pickaxe`、`stone_shovel`、`stone_sword` | 五项均排除 Relict 圆石，普通圆石、深板岩圆石和黑石仍能做原版工具。两套的石材料不能在同一配方里混用。 |

服务端测试核对全部 11 项，覆盖橡木、绯红木、竹木、原版圆石、深板岩圆石、黑石和 Relict 对应材料。加载顺序上，覆盖同名 ID 的数据包或配方模组仍可能恢复冲突。112 条岁月尘输入各不相同，都是明确的无序配方，实际工作台使用严格组件输入。JEI 完成配方注册，经典海绵实机显示一条一换一配方。11 项覆盖的逐页面板和带其他模组自定义标签的材料仍需要实机核对。

## Mixin 核查

原 15 项保留并核对了 NeoForge 1.21.1 签名。新增 3 项阻水入口，配置共 18 项。共同配置保持 mandatory injection，双方启动验证观察到的注入错误另列。

| Mixin | 作用域及主要兼容点 |
| --- | --- |
| `BeeNectarAccessor` | 蜂类花蜜的访问器，仅由哞花 AI 使用。 |
| `MiningLootMergeMixin` | 接入原版确定合并后的物品实体入口，只有矿掘 TNT 标记会传播。 |
| `SpawnStateAccessor` | 自然刷怪检查的私有方法访问器。 |
| `NaturalSpawnerMixin` | 中转原生刷怪检查，旧世界线程上下文作用于相应调用，其他维度仍用原值。用了 `Redirect`，与抢占同一调用的刷怪优化 Mixin 有冲突风险。 |
| `MobCategoryMixin` | 只在相应线程范围调整旧世界陆地怪物和动物类别上限。 |
| `HumanNpcSaveMixin` | 只针对具备指定旧 NBT 特征的 `relict:human` 迁移。 |
| `ProjectileWeaponItemMixin` | 只处理本模组箭袋标记和玩家，其余武器走原调用。 |
| `RedstoneWireMixin` | 原版电线更新成功且电力上升才交给旧世界生成逻辑。 |
| `PotatoVillagerMigrationMixin` | 只迁移原 Relict 马铃薯村民 ID。 |
| `PotatoVillagerOffersMixin` | 服务端只适配打标的真实村民，原版村民和流浪商人的交易不受影响。与修改同批标记村民交易的其他模组有潜在数据优先级冲突。 |
| `OldWorldStartMixin` | 只参与旧世界出生预设的新玩家入口。使用玩家列表方法中的局部变量和内联调用，跨加载器版本要重新验证。 |
| `PotatoCloudColorMixin` | 客户端，只在旧世界地区计算混合云色。 |
| `PotatoBodyTextureMixin` | 客户端，只更换地区标记对应的已知模型贴图。 |
| `PotatoSheepFurMixin` | 客户端，只更换适用羊毛层。 |
| `PotatoVillagerLayersMixin` | 客户端，只更换适用村民外观层。 |
| `ClassicSpongeFlowMixin` | 原版候选流动成功、水、服务端和有海绵的坐标才拒绝。 |
| `ClassicSpongeBucketMixin` | 水桶入口以目标坐标拒绝倒水，避免桶被消耗却无法生成水。 |
| `ClassicSpongeLevelMixin` | 水方块写入与含水方块放置的兜底。只检查服务端保护区，干燥状态走原入口，递归最多一步。 |

## 发行资源和授权

| 来源 | 纳入范围与发行判断 |
| --- | --- |
| Relict 原创和本地制作 | PE 相机适配、部分模型及贴图、代码、配方和本轮新增机制使用项目原有许可证声明。个别参考设计和没有逐文件作者记录的资源需要继续核对，不能仅凭在项目目录中认定权利归属。 |
| Minecraft 历史文件 | 普通候选包已有从旧客户端提取或改编的材质和音效，如旧草石、早期生物皮肤、旧蜘蛛/牛/木门音效；也存在从早期生成、建筑坐标和模型资料适配的代码。已有逐项证据分散在 `docs/classic_1_0_reference.md`、`docs/historical_restoration_batch_01.md`、历史审计及提取工具。历史 JAR 和音效压缩包未打包，原始像素及既有衍生内容的再分发资格仍需作者处理。 |
| 本地历史包 | 有 288 项视觉文件写入本地 JAR，包括 Classic 海绵、历史快照和 Earth 几何/贴图。构建时的来源哈希及原路径见 `build/release-clean-output/prim-local/asset-ledger.json` 和 `research/historical_assets/archives.json`。按现有导出规则，开发历史包的快照音效覆盖仍是单独的开发资源；本地 JAR 的原有声音映射可以独立加载。 |
| 音乐 | 旧世界音乐表用原版声源路径播放现有音乐。两个 JAR 都没有附带单独的旧世界音乐曲目 OGG。普通候选包已存在的 14 个音效 OGG 保留，需逐项核实提取来源与再分发授权。 |
| Tutes-cn & Sweetink's Items | 已有声明列作者、来源 JAR SHA-256、原始条目 `uptate_block.png`、未改动的 PNG 源文件和 LGPL/GPL 文本，包内都有。Modrinth 的该版本页声明 LGPL-3.0-or-later，CurseForge 显示 LGPLv3。项目不嵌入其模组 JAR。需确认单独 PNG 的授权范围、许可表述以及上游署名是否完全满足发行要求。 [上游版本与许可证](https://modrinth.com/mod/tutes-cn-sweetinks-items/version/v1.2.0beta) |
| Minecraft Earth 与参考档案 | 社区镜像记录提供资源出处和版本证据，未发现独立再分发授权。2013 年真实燃尽火把原图未获核验，构建沿用兼容资源。参考档案、测试素材和第三方原 JAR 不在最终产物。 |

保留已有资源供作者裁定。两份输出都是本地验收候选。授权判断需要依据实际资源与权利方条款，来源可信和哈希吻合不能代替分发授权。 [Minecraft EULA](https://www.minecraft.net/en-us/eula) · [Minecraft 使用指南](https://www.minecraft.net/en-us/usage-guidelines)

## 存档兼容

- 既有注册 ID、相册关联、奖杯组件、角斗场和实体存档格式继续使用。经典海绵是独立新增 ID，分维度增加 `relict_classic_sponges.dat`。含有新方块的存档不宜回滚到 v16，否则旧版本不认识新 ID。
- 新建旧世界数据定义开启 `monoliths`。生成器解码旧存档时，该字段缺省为关闭，避免已建世界突然改变后续地形。已有区块不做重写。旧世界主动打开后，跨过旧区块和新区块的地貌可能出现接缝，因为已写入区块保留旧值。
- 复制的旧档成功进到游戏，退出时保存了四个维度。旧档原先使用的 `tsitems` 未装入测试实例，Minecraft 在副本里对该模组的缺失矿石使用默认方块，对其附件跳过读取。原始存档未写入。带第三方内容的档案应保留原模组组合并用副本升级。跨较早版本、曾手工编辑维度或装有第三方世界生成器的档案仍需逐档验证。

## 构建与回归

| 检查 | 证据或状态 |
| --- | --- |
| 隔离 `clean build exportLocalJar` | 通过。清理的是 `build/release-clean-output`，保留既有历史参考档与开发存档。 |
| 资源与 JAR | 1,966 份 JSON/元数据可解析且键唯一，588 对语言键一致，11 项覆盖和 112 条岁月尘规则通过静态检查。ZIP 校验、元数据检查和测试文件排除通过，本地版 288 份历史视觉文件逐字节相符。 |
| 定向 GameTest | 30/30 通过。包含海绵跨区块清水及回流、容器内容与熔岩、重叠、桶和直接写水、11 项原版配方、矿掘保护、巨石柱、近版相册及装备回归。巨石柱样本中心 `(-5880, -7937)`，4 个工作线程按两种顺序各生成 64 个原型区块的地形和表层采样，结果相同，独立定向运行耗时约 331 ms。查询极远坐标未异常。日志为 `build/release-gametest-focus.log`。 |
| 全量 GameTest | 93/95 通过。含薯巨头完整十阶段、护盾解除、波次 NBT、单份终局奖励、多人以外的相册进出状态、旧结构、叶落白桦/Indev 林地、区域生态和实体回归。最终日志在 `build/release-validation/gametest-final.log`。巨石柱在全量复测并发采样耗时约 259 ms。 |
| 普通专用服务器 | `runServer --nogui` 实际启动，载入存档并到达 `Done (5.468s)`。使用本轮新建的 `run-server` 测试目录，确认后关闭测试进程。本轮未进行玩家连入、优雅停服后重启或持久性长测。日志为 `build/release-validation/dedicated.log`。 |
| 客户端 | NeoForge 21.1.219、JEI 19.27.0.346、Jade 15.10.6 与 Relict 完成初始化、进入旧档副本、加载 HUD 和 JEI 配方页，正常退出并保存副本。测试中的 JEI 19.51.0.418 要求至少 NeoForge 21.1.238，初次组合被依赖检查拒绝。最终实际日志在 `build/release-validation/client-quickplay.log`。 |
| 发布包实测边界 | 模组进程验证使用 Gradle 开发启动任务与同一份源码，成品 JAR 经独立包检查。真实多人联机、服主长时重启及第三方流体/刷怪 Mixin 组合尚需人工验收。 |

两项全量回归红灯仍需跟进。

- `sampleFreshOldWorldChunks` 在固定种子 0 的 243 个区块中，两种花都出现。芍药 47 株、毛茛花 20 株，未达到原测试要求的毛茛花更多。发行候选保留原花卉配置，不以修改测试比例掩盖差异。
- `redstoneEdgesAndCap` 的六个测试实体添加后，旧世界查询结果为 0，断言在正式刺激红石前停止。无法凭此认定红石虫机制通过或故障。红石状态保护的源码已编译并通过 Mixin 加载，刷怪上限和供电边沿需再用真实旧世界重复验证。

运行命令和日志可以复查。

```powershell
.\gradlew.bat --offline -I build/release-validation/isolated-build.gradle clean build exportLocalJar
.\gradlew.bat --offline -PprimJungleGameTest -PprimGameTestNamespaces=relict_survival_test -PprimGameTestDir=build/release-gametest-focus runJungleTest
python tools/validate_relict_release.py --jar exports/relict-0.4.7-20261128-rc-v17.jar
python tools/validate_relict_release.py --jar exports/relict-0.4.7-20261128-local-v17.jar --art-pack build/release-clean-output/prim-local/PRIM-Historical-Local.zip
```

## 人工验收项目与发行判定

1. 用专用服实际联两名玩家，同时往返相册，加载中退出、死亡和破坏目标门后重进。用真实存档副本保存、重启，核对两端关联和票据清理。
2. 让两名玩家打完绑定锚点的薯巨头，在召唤物存活时让两侧区块分别卸载并重启服务端，核对护盾、召唤物清理和奖励箱、掉落只结算一次。GameTest 已覆盖十阶段与波次 NBT，真实长线对战还有差异。
3. 在旧档交界和多个种子实地查看巨石柱、水腔、顶部植被和附近结构。连续跑图记录 TPS、内存峰值和区块生成时间。现有 64 区块并发测试仅测地形与表层，不代表大范围探索的端到端性能。
4. 在有多组海绵和跨区块大型水池的存档反复进入、退出，测试水生植物、含水容器和第三方流体，检查长时间阻水及加载时回流。抽查奖杯、马铃薯生物、守林人、装备和两个海绵纹理版本的实际渲染。
5. 在 JEI 配方面板逐项查看 11 项普通与对应历史配方，以及严格组件配方，分别测试原版木板、旧木板和另一模组木材，核对显示和可合成结果。用已记录的覆盖名检查其他数据包的优先级。

初次 v17 验收判定为**内部验收候选**。本轮判断见开头的功能冻结复验。

## 产物

| JAR | SHA-256 |
| --- | --- |
| `exports/relict-0.4.7-20261128-rc-v17.jar` | `26992452cb80ec84332db9787df93d66ff8354578368b6208002d76683c7b8b2` |
| `exports/relict-0.4.7-20261128-local-v17.jar` | `67fbde2178f6e9574da71d865ec1ba4793c2b50c021ddfb368926f245761a179` |

## 文件清单

- 主代码 `src/main/java/com/foam/relict/`。新增 `block/ClassicSpongeBlock.java`、`block/ClassicSpongeWater.java`、`mixin/ClassicSpongeBucketMixin.java`、`mixin/ClassicSpongeFlowMixin.java`、`mixin/ClassicSpongeLevelMixin.java`、`world/InfdevMonoliths.java`。修改 `historical/RelictExtras.java`、`mixin/MiningLootMergeMixin.java`、`mixin/RedstoneWireMixin.java`、`potato/ArenaAnchor.java`、`potato/MegaSpud.java`、`world/OldWorldChunkGenerator.java`、`world/OldWorldTeleporter.java`。
- 主资源 `src/main/resources/`。新增 `assets/relict/blockstates/classic_sponge.json`、`assets/relict/models/block/classic_sponge.json`、`assets/relict/models/item/classic_sponge.json`、`data/relict/loot_table/blocks/classic_sponge.json`、`data/relict/recipe/classic_sponge.json`。修改 `assets/relict/lang/en_us.json`、`assets/relict/lang/zh_cn.json`、`assets/relict/sounds.json`、`data/relict/dimension/old_world.json`、`relict.additions.mixins.json`。
- GameTest `tools/gametest/`。新增 `java/com/foam/relict/world/ReleaseValidationGameTest.java`，修改 `java/com/foam/relict/qa/GiantWoodsGameTest.java`、`Prim030TrophyGameTest.java`、`Prim040GameTest.java`、`PrimFixGameTest.java`、`ShadowResidentGameTest.java` 及 `resources/data/minecraft/worldgen/world_preset/flat.json`。
- 工具与记录。修改 `tools/prepare_april_historical_pack.py`，新增 `tools/validate_relict_release.py`，本地历史输入新增 `research/historical_assets/c0.30_01c.jar`，该输入不会进入成品。更新 `RELICT_UPDATE_LOG.md`，新增本报告和以上两份导出。运行日志和隔离配置位于 `build`。
