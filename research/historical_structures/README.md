# Relict 旧主机教程世界结构参考

采集日期为 2026-12-05，采用北京时间。这里保存研究用的原比例选区。源是社区转换的官方 Xbox 360 教程世界，结构方块与存档数据直接从转换后的 Java MCA 中提取。

## 候选与提取文件

以下 16 项均已从区块提取。尺寸按 **X × Y × Z** 计，包含选区内保留的空气、水和必要地形。A 为优先考察的地下、山体或水下小型地点，B 为较低调的地表或边缘地点，C 为大型建筑参考。自然洞穴与邻接建筑的裁切范围逐项记录在 [catalog.json](catalog.json)。

| TU | 结构与参考坐标 | NBT / 尺寸 | 优先级 | 源区块确认的内容 |
| --- | --- | --- | --- | --- |
| TU5 | 山体堡垒 `(11,88,-22)` | [cliff_fortress](templates/tu5_cliff_fortress.nbt) · 101×25×75 | C | 石砖阶梯、石台阶与书房；两个唱片宝箱；拉杆 `(30,90,-60)`、活塞门线路与室内下界门 |
| TU5 | 井下密室 `(-195,56,-36)` | [well_room](templates/tu5_well_room.nbt) · 35×10×18 | A | 水面下的石砖房间与转折通道，保留照明和黄金套装宝箱 |
| TU5 | 古树藏匿点 `(166,85,-164)` | [tree_stash](templates/tu5_tree_stash.nbt) · 24×18×28 | B | 橡树、梯道、石化橡木台阶平台；实箱在 `(174,85,-170)` |
| TU9 | 废弃采矿庇护所 `(106,74,165)` | [mining_shelter](templates/tu9_mining_shelter.nbt) · 19×11×13 | B | 圆石与石砖墙边的庇护所、墙炬与门洞，保留唱片、弓箭宝箱 |
| TU9 | 活板门地下室 `(-42,56,247)` | [trapdoor_cellar](templates/tu9_trapdoor_cellar.nbt) · 12×18×12 | A | 小屋、烟囱、石砖地下室；活板门在 `(-39,63,252)`，七格梯道下接宝箱房 |
| TU12 | 岩浆机关洞穴 `(-205,63,-41)` | [lava_mechanism](templates/tu12_lava_mechanism.nbt) · 24×10×21 | A | 入口拉杆 `(-190,63,-54)`；6 个黏性活塞、24 格红石线、5 个中继器与岩浆踏石路线 |
| TU12 | 湖底洞穴 `(0,54,153)` | [lake_cave](templates/tu12_lake_cave.nbt) · 20×20×22 | A | 湖上萤石亭与石砖楼梯接到下方主室；保留苔石砖、墙炬和唱片宝箱 |
| TU12 | 蜘蛛巢穴 `(367,75,-57)` | [spider_lair](templates/tu12_spider_lair.nbt) · 35×16×19 | A | 天然岩洞、137 格蛛网、宝箱和 `(365,74,-57)` 的蜘蛛刷怪笼 |
| TU14 | 沼泽遗迹 `(-15,63,-371)` | [swamp_ruins](templates/tu14_swamp_ruins.nbt) · 25×8×25 | B | 104 格苔石砖构成断续低墙，含萤石与边缘藏箱 |
| TU14 | 山丘神龛 `(0,51,344)` | [hill_shrine](templates/tu14_hill_shrine.nbt) · 17×23×27 | A | 石英柱门廊、逐级深入山体的石砖阶梯和底层宝箱室 |
| TU19 | 瀑布秘密洞穴 `(130,59,-182)` | [waterfall_cavern](templates/tu19_waterfall_cavern.nbt) · 20×13×20 | A | 水帘绕入窄折道，岩洞内保留墙炬与唱片宝箱 |
| TU46 | 藤蔓废塔及地下洞穴 `(140,36,-111)` | [vine_tower](templates/tu46_vine_tower.nbt) · 59×93×44 | C | 藤蔓圆塔、地狱岩洞、地狱砖桥、地狱疣房、下界门和上下两个宝箱 |
| TU69 | 洞穴神龛 `(-176,45,-166)` | [cave_shrine](templates/tu69_cave_shrine.nbt) · 23×10×24 | A | 灵魂沙、铁栅栏、圆石和石砖台阶组成的小神龛，未查到宝箱或可确认的机关 |
| TU69 | 被掩埋的旧塔 `(342,3,356)` | [buried_tower](templates/tu69_buried_tower.nbt) · 66×85×41 | C | 保留埋没的圆塔楼层、地下地狱砖桥、种植区、下界门和三只宝箱 |
| TU69 | 水下洞穴沉船 `(325,28,-302)` | [underwater_wreck](templates/tu69_underwater_wreck.nbt) · 13×22×32 | A | 云杉与丛林木船壳、桅杆、船舱、舱门、活板门和三只水浸宝箱 |
| TU69 | 水下遗迹与石桥 `(213,24,153)` | [underwater_ruins](templates/tu69_underwater_ruins.nbt) · 49×24×53 | A | 主洞低层的石砖走道与石桥、萤石桥面、桥上的唱片宝箱 |

TU46 与 TU69 的桥下宝箱和下界门都相差 `(+202,-33,+467)`。这是识别同一旧塔在两代教程世界里的证据。两个模板分别保存各自版本的塔体、填埋地形和实际宝箱配置。

## 来源与授权

- **实际下载源**是 Loweredgames 的 Java 1.13.2+ 目录，仓库将转换工作归功于 The Minecraft Architect。固定提交为 `7520bfe100314d267227247264b716b7ab9ca257`，只取七个 TU 的 19 个 Overworld 区域文件。每个文件的源路径、Git blob SHA-1、SHA-256 和大小见 [sources.json](sources.json)。[固定提交](https://github.com/Loweredgames/Tutorial-World-Collection-of-the-Legacy-Console-Edition/tree/7520bfe100314d267227247264b716b7ab9ca257)
- **交叉核对**使用 The Minecraft Architect 的教程世界索引、CurseForge 上对 Xbox 360 转换流程的说明，以及教程位置档案里的唱片和机关坐标。这些站点的整包只作资料参考。[转换者索引](https://theminecraftarchitect.com/tutorial-worlds) · [CurseForge 项目](https://www.curseforge.com/minecraft/worlds/console-edition-tutorial-worlds) · [历代教程世界位置](https://wiki.ronlab.site/content/minecraftwiki_en_all_maxi_2025-11/Legacy_Console_Edition_Tutorial/Locations)
- **许可状态**对表中 16 项相同。CurseForge 的另一合集明确标注 CC BY 4.0，所用 GitHub 仓库未见单独许可。尚未证实官方原始布局有可独立转授给 Relict 的再发行许可，模板与 MCA 均保存在研究目录。[CurseForge 许可正文](https://www.curseforge.com/minecraft/worlds/console-edition-tutorial-worlds/license) · [Minecraft 官方使用指南](https://www.minecraft.net/en-us/usage-guidelines)

## Minecraft Earth 补充

| 类型 | 资料 | 本轮结论 |
| --- | --- | --- |
| 仅有文献 | *Minecraft Earth Adventure Solutions*，包括 *It’s a Trap!* 等记录 | 可参考稀有度、路线与解谜设计。该资料是攻略，未取得可确认来源的冒险区块数据。[冒险解法档案](https://docs.google.com/document/u/0/d/1IeqyGZwx8qpxLjOHN5V3Writez5IejD-cbf2iaDxjz4/mobilebasic) |
| 仅有文献 | Mojang 对 Minecraft Earth 冒险的演示 | 用作玩法背景，未制作模板。[MINECON 演示](https://www.youtube.com/watch?v=tAsyNnNW3WU) |
| 社区复刻 | katorly 的 *Secluded Mine*、*Toadstool Terrace* | 项目自述为建造板复刻，只记出处。[社区复刻仓库](https://github.com/katorly/Minecraft-Earth-Buildplate) |
| 查到目录，未取得原始冒险 | Project Earth 的 ApiData 和 Project Genoa 的 Vienna-data | 前者有冒险水晶与宝箱物品定义，后者的冒险目录仅有占位文件。暂没有可归为真实提取的 Earth 模板。[ApiData](https://github.com/Project-Earth-Team/ApiData) · [Vienna-data](https://github.com/Project-Genoa/Vienna-data) |

## 坐标、验证与格式

- [selection.json](selection.json) 记录每个选区的两端世界坐标及证据点。 [catalog.json](catalog.json) 额外记录每种材料数量、局部坐标、原样保存的机关方块状态、每只宝箱的实体坐标与物品清单，以及模板文件哈希。入口、楼梯和洞口的裁剪说明可在各条目的 `gameplay` 和 `boundary_note` 字段查看。
- 保留源区块 `DataVersion=1631`。导出器逐格保留方块状态、空气、流体、水浸和完整的方块实体 NBT，再重新读回并与 MCA 对照。结构模板使用相对坐标。纳入选区内的静态展示与矿车实体。地图外部数据、游荡生物、区块计划刻和世界级逻辑没有写进模板。
- 原尺寸的三座大塔或堡垒以及桥区存在超过 48 格的一边。仍按原研究选区保存，方便以后分段测绘。当前验证范围为脱机数据读取和往返比对，机关行为与新版加载效果留作后续验证。
- 可重复执行 [extract.py](extract.py)，依赖 Python、`nbtlib` 与 `numpy`。在项目根目录运行 `python research/historical_structures/extract.py --export` 会按同一选区重建模板与清单。
