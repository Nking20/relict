# Relict 大型狮身人面像

v76 原创建筑，尺寸为 21 × 20 × 50 格（X × Y × Z，含地基），共 7,113 个 Relict 方块。自 v79 起由模组直接注册，在旧世界沙漠自然生成。

- 正式模板和生成配置位于 `src/main/resources/data/relict` 的 `structure/sphinx.nbt`、`worldgen/structure/sphinx.json` 和 `worldgen/structure_set/sphinx.json`。`pack/` 是 v76 的试玩包，可供独立预览存档使用。
- 在旧世界定位使用 `/locate structure relict:sphinx`。手动试放使用 `/place template relict:sphinx`，执行前选取足够开阔的地面。
- `sculpt.py` 是建筑生成脚本，依赖 nbtlib 和 Pillow。在本目录运行 `python sculpt.py` 后，将输出的 `sphinx.nbt` 复制到正式模板路径。
- sphinx-preview.png 为离线预览。原试玩存档采用种子 0，旧沙漠结构中心为 (1000, 66, 1704)，观察点为 (1034, 75, 1721)。跨区块 GameTest 及落盘方块逐个核对已通过，实际画面待试玩。
