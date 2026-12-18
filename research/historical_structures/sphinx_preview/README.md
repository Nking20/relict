# Relict 大型狮身人面像（试玩）

v76 原创建筑，尺寸为 21 × 20 × 50 格（X × Y × Z，含地基），共 7,113 个 Relict 方块。当前处于独立数据包试玩阶段。

- pack/ 内含原版结构模板和旧沙漠生成配置。将整个 pack 目录复制到测试存档的 datapacks/relict-sphinx-preview 下，并启用该数据包。
- 定位使用 /locate structure relict:sphinx。手动试放使用 /place template relict:sphinx，执行前选取足够开阔的地面。
- sculpt.py 是建筑生成脚本，依赖 nbtlib 和 Pillow。在本目录运行 python sculpt.py 后，将输出的 sphinx.nbt 复制到 pack/data/relict/structure/sphinx.nbt。
- sphinx-preview.png 为离线预览。原试玩存档采用种子 0，旧沙漠结构中心为 (1000, 66, 1704)，观察点为 (1034, 75, 1721)。跨区块 GameTest 及落盘方块逐个核对已通过，实际画面待试玩。
