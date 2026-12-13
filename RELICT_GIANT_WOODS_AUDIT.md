# Relict 0.4.2：古老巨木树林开发审计

Minecraft Java 1.21.1 / NeoForge 21.1.219 / Java 21。新增群系为 `relict:indev_woods`（古老巨木树林）。

## 历史参考与改编

- [Notch 的 Woods 发布说明，2010-02-14](https://blog.omniarchive.net/post/389572897/visible-player-hand-and-new-level-themes/)：确认 Woods 树木密集、昼夜偏暗、地表有蘑菇。Relict 保留草地和泥土，用真实树冠遮光以及稍冷的群系雾色体现阴沉氛围。保留旧世界正常昼夜、天空和天气，未实现 Indev 的独立光照或地图主题。
- [Notch 的大树开发截图，2010-04-08](https://blog.omniarchive.net/post/506311060/still-going-slow-but-heres-a-new-screenshot/)及 [Infdev 20100413-1951](https://minecraft.wiki/w/Java_Edition_Infdev_20100413-1951) 和 [20100415 树木沿革](https://minecraft.wiki/w/Tree#History)：核对了 Paul Spooner 的大树预览、分枝树冠和版本沿革。历史版的自然树可全部采用同一大树算法；Relict 按设计改为多数经典小橡树、少数大型橡树。未复刻树苗规则，也未把示意高度当作原版精确参数。
- 查看了项目历史资源目录；其中现有 Indev JAR 是 1 月版本，并非 2 月 Woods。这里用公开原始开发记录及版本资料考据，沿用 Relict 现有橡木纹理，未下载或打包历史 JAR，也不依赖本地历史资源包。

## 注册和生成

- 只有 `relict:old_world` 的旧森林候选位置能转为古老巨木树林。毒马铃薯五群系优先，之后保留原雨林和经典丛林判断。余下旧森林以独立种子噪声选址：主尺度 440 格、边缘扰动尺度 105 格。海洋、河流、高山及其他原群系保持原选址。林缘可被自然河流隔开。
- 复用旧世界原有的地表、地下矿物、洞穴和生物群；新树林只替换植被装饰。普通经典橡树用既有 `relict:oak_log` 和 `relict:oak_leaves`，主干 5–7 格，每区块 42 次尝试，实际成功数量取决于地表和空间。森林中有低矮树冠和自然空隙。
- 先生成巨树。每区块约 1/4 概率进行一次尝试，采用现代管线内的 `fancy_trunk_placer` 和分枝树冠。名义生长高度 17–23 格，主干的实际连续长度较短。宽基脚是 Relict 的改编：最多两个有土壤承托的侧脚，各至多两格高；上段保持单柱，沿用橡木，不强行跨障碍或水面。巨树未启用截短式生成。
- 地面是原有草方块和泥土。少量短草和蒲公英，红、棕蘑菇每次最多四株；在候选点附近查询林冠，避免把多数蘑菇落在光照过亮的位置。不生成藤蔓、现代灌木、发光植物或巨型蘑菇。
- 树、蘑菇和加粗基脚仅在区块装饰时执行。未加运行时扫描、随机 tick 任务、新树种、方块、维度或生物。

## 兼容性

- 新树林配置使用一个可选的序列化字段，旧格式仍可解码；当前数据包中的旧世界定义包含新群系。已生成区块不会重新铺树；查看新树林需要前往未生成区域或使用新世界。未对用户主存档做升级实测。
- 保留 0–255 的建造高度、Far Lands、坐标墙、原地形和旧世界结构的间距。十种原本允许旧森林的结构同样允许新树林；经典丛林神庙依旧只在经典丛林。保留旧照片、相册及毒马铃薯内容。
- 新增植被特征可能改变未生成区块中同一装饰阶段的随机位置。贴近既有区块时，边界上可能看见树木密度变化；枝叶因现有树、结构和地形避让而异。

## 实测

- 种子 0 与 1030：在约 4096×4096 格范围分别按 32 格网格取样，每次 16,641 点。新树林分别占 420 点（2.52%）和 452 点（2.72%），最大相邻采样斑块分别有 71 点和 74 点。种子 0 与关闭树林的基线逐点比较，所有新树林位置都来自普通旧森林，其他群系没有偏移。
- GameTest 检查种子 0 两组各 25 个真实区块：普通旧森林样本 163 根着地树干、1 棵大型橡树、2,779 列橡树叶覆盖；古老巨木树林样本为 200、4 和 3,820。新树林的 10 株蘑菇在生成并完成光照后均满足存活条件。种子 1030 的客户端样本（49 区块）找到 5 棵巨树和 16 株可存活蘑菇。
- GameTest 检查了旧世界高度、群系位置、旧结构允许群系、树林连贯性、树干密度、枝条和树冠。此轮 57 项中 56 项通过（含新增树林测试）。既有 `redstoneedgesandcap` 因测试夹具的 6 只红石虫未在查询中出现而失败；0.4.1 的同名测试也记录过夹具加载失败。本轮未更改这套机制。
- 性能抽样：上述两组 25 区块同步取得完整区块的耗时为普通旧森林约 1.80 秒、新树林约 1.07 秒，其中包含周边生成、加载和缓存差异。这组样本未发现明显拖慢；不代表严格的同区块基准或长时间服务器压力测试。
- 实机采用 Minecraft 的截图功能，在独立种子 1030 的测试存档取景。不加载历史资源包，不改变测试地形。截图见 `exports/giant-woods-0.4.2/`。

## 到访

```mcfunction
/execute in relict:old_world run locate biome relict:indev_woods
```

种子 1030 的实拍区域在旧世界约 `x=64, z=-128`；巨树近景拍摄位置约为 `x=83, y=71, z=-120`。

## Build and screenshots

`gradlew.bat --offline build`: BUILD SUCCESSFUL. `build/libs/relict-0.4.2.jar`: 2,097,461 bytes; SHA-256 `ab7f44943849fcae9cb0b62d660c6cac523d5b6ee87afe3a9e3bf83b01109d49`. Checked the packaged biome, 19 placed features, ten structure allowlists, and that the QA code and flat preset were excluded.

- [01-woods-canopy](exports/giant-woods-0.4.2/01-woods-canopy.png)
- [02-forest-floor](exports/giant-woods-0.4.2/02-forest-floor.png)
- [03-giant-oak](exports/giant-woods-0.4.2/03-giant-oak.png)
- [04-two-oaks](exports/giant-woods-0.4.2/04-two-oaks.png)
- [05-biome-boundary](exports/giant-woods-0.4.2/05-biome-boundary.png)
- [06-mushrooms](exports/giant-woods-0.4.2/06-mushrooms.png)
