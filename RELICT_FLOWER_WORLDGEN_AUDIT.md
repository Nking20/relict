# Relict 芍药与毛茛花自然生成

## 基线和资源

工作区是 Relict 0.4.7，Minecraft 1.21.1、NeoForge 21.1.219、Java 21。手头的 0.4.5 是编译后的 JAR，没有独立的 0.4.5 源码副本。逐项对照确认，修改前的三个目标群系 JSON、原有虞美人和蒲公英的生成配置、土壤标签及毛茛花和哞花相关实现与 0.4.5 JAR 一致。本次修改应用到现有工作区。

芍药原图来自 Minecraft Java 快照 13w36a 的 `assets/minecraft/textures/blocks/flower_paeonia.png`，尺寸 16×16，RGBA，透明度为 0 或 255。客户端 SHA-1 为 `875b8f0cd1397b6eaaaef71090649382d46de2d6`，与版本清单吻合。PNG SHA-256 为 `2b56dd06fc8d9cce02f4f72bbcf03b8bbbc573cbb930d77a22cd6fb00c62c475`。 [Mojang 13w36a 版本清单](https://piston-meta.mojang.com/v1/packages/bc915c4dc167dfba92fcc0ae3aa051ae0f9f089b/13w36a.json)

原图按字节写入本地历史资源包，供地面、花盆和物品模型使用。将 `build/prim-local/Relict-Historical-Local-0.4.7.zip` 放入实例的 `resourcepacks` 并在游戏内启用。缺少历史包时，JAR 使用 1.21.1 原版粉红色郁金香纹理。资源包可用 `python tools/prepare_april_historical_pack.py --output build/prim-local/Relict-Historical-Local-0.4.7.zip` 重建。脚本使用 `research/historical_assets/13w36a.jar`，可由 `tools/fetch_prim_historical_clients.py` 获取。

## 实现

- 芍药注册为 `relict:paeonia`。可在旧草方块、旧泥土和原版花卉适用土壤种植，破坏掉落自身，可放进原版花盆。盆栽破坏时分别掉落花和空花盆。一朵芍药可无序合成一份粉红色染料。
- 毛茛花沿用 `relict:buttercup`。从哞花取得毛茛花的逻辑未改。
- 两种花都接到旧平原、旧森林、旧白桦林的植被阶段。芍药每区块有 1/10 的花丛尝试，该次最多试 6 个位置，水平扩散 2 格。毛茛花为 1/9，最多试 5 个位置，水平扩散 3 格。候选格须为普通空气且花能在下方方块上存活，因此这些次数和概率不等于每区块的最终花数。

## 修改文件

- Java：`src/main/java/com/foam/relict/ecology/EcologyContent.java`。
- 客户端资源：`assets/relict/blockstates/{paeonia,potted_paeonia}.json`、`assets/relict/models/block/{paeonia,potted_paeonia}.json`、`assets/relict/models/item/paeonia.json`、`assets/relict/lang/{en_us,zh_cn}.json`。
- 游戏数据：`data/relict/loot_table/blocks/{paeonia,potted_paeonia}.json`、`data/relict/recipe/paeonia_pink_dye.json`、`data/minecraft/tags/block/{flower_pots,flowers,small_flowers}.json`、`data/minecraft/tags/item/{flowers,small_flowers}.json`。
- 生成数据：`data/relict/worldgen/configured_feature/{patch_paeonia,patch_buttercup}.json`、`data/relict/worldgen/placed_feature/{patch_paeonia,patch_buttercup}.json`、`data/relict/worldgen/biome/{old_plains,old_forest,old_birch_forest}.json`。
- 工具和测试：`build.gradle`、`tools/fetch_prim_historical_clients.py`、`tools/prepare_april_historical_pack.py`、`tools/gametest/java/com/foam/relict/qa/FlowerWorldgenGameTest.java`、`tools/gametest/resources/data/relict_flower_test/structure/patch_sample.nbt`。

## 生成测试

NeoForge 无界面 GameTest 使用种子 `0)，在空测试存档里对每个群系生成并抽查 9×9 个旧世界新区块。以四格内另有一株同种花作为毛茛花成丛的判断条件。

| 群系 | 样本中心区块 | 区块数 | 芍药 | 毛茛花 | 成丛的毛茛花 |
| --- | --- | ---: | ---: | ---: | ---: |
| 旧平原 | `(-24, 18)` | 81 | 6 | 14 | 10 |
| 旧森林 | `(-24, 0)` | 81 | 6 | 22 | 16 |
| 旧白桦林 | `(0, -18)` | 81 | 18 | 11 | 6 |
| 合计 | | 243 | 30 | 47 | 32 |

三个群系都生成了两种花，每株统计到的花都通过了存活检查。样本中毛茛花总数是芍药的约 1.57 倍，47 株中有 32 株成丛。测试也确认了原版空花盆对芍药的绑定。早期参数下同样 243 个区块为 19 株芍药和 73 株毛茛花，本次调整缩小了差距。实际区块的花数会随种子和地表变化。

复现命令为 `gradlew.bat --offline -PprimJungleGameTest -PprimGameTestNamespaces=relict_flower_test -PprimGameTestDir=build/flower-sample-04 runJungleTest`。本次日志位于 `build/flower-sample-04.log`。历史包中的原图通过了字节对照，未启动客户端做画面对照。
