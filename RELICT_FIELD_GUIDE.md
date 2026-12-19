# 旧界考察手册 / Relict Field Guide

安装 Minecraft 1.21.1 的 [NeoForge 版 Patchouli][release]（已选 1.21.1-93）。拿书和指南针在工作台无序合成，或到 Relict **主创造栏**拿手册。没装 Patchouli 时这条配方不会加载，Relict 的其余玩法正常。

Install the Minecraft 1.21.1 [NeoForge release of Patchouli][release] (the project tests 1.21.1-93). Combine a book and compass in any order, or take a guide from Relict's **main Creative tab**. Relict still plays without Patchouli; only that recipe and the guide are absent.

- 指令 / Command: `/give @s patchouli:guide_book[patchouli:book="relict:field_guide"]`
- 手册 ID 保持 `relict:field_guide`，以前合成的手册不需要替换。The ID is unchanged; an existing guide does not need to be replaced.
- 中英各九章，分为入门、地理、遗迹、居民、技术遗物、设备、收藏、马铃薯和历史。The nine chapters cover gates, geography, ruins, residents, technical relics, equipment, souvenirs, potato regions, and Minecraft history.
- 书内的单门和双门可旋转查看。相册门在激活时自己搭框，因此示意没有额外的世界投影按钮。Single- and double-album gates have rotatable book previews. The frame forms on activation; the pages intentionally do not offer a world-projection button.
- 配图分为原创插图、游戏中的地图图例和以现有结构 NBT 生成的模板示意。图片标题或说明标明其性质。Illustrations, in-game map glyphs, and images generated from shipped structure templates are labelled; a template rendering is not a screenshot.

## 编辑与验证 / Authoring and validation

- 手册定义在 `src/main/resources/data/relict/patchouli_books/field_guide/book.json`；内容由资源包加载，位于 `src/main/resources/assets/relict/patchouli_books/field_guide/{zh_cn,en_us}`。请保持两语目录、页型和链接 ID 一致。Book metadata is in the data pack; entries and categories live under the two asset locales. Keep their IDs, links, and page types in sync.
- `python3 tools/validate_field_guide.py` 检查九章、图像画布、链接、引用清单与双语结构；文字长度输出是保守估算，不代替游戏内排版。This checks both locales, image canvases and links; the text budget is an estimate, not a rendering test.
- 修改物品、实体、配方或门方块引用后使用 `python3 tools/validate_field_guide.py --refresh-test-manifest` 更新 GameTest 的引用清单。Run that flag after changing game references used by the guide.
- 运行 `./gradlew runJungleTest -PprimJungleGameTest -PprimGameTestNamespaces=relict_field_guide_test` 检查实际 Minecraft 注册。游戏目录可通过 `-PprimGameTestDir` 指定；装 Patchouli 的对照目录应在其 `mods` 中放官方 JAR。Run once with and once without Patchouli in separate test game directories.
- 原创封面与章标由 `tools/generate_field_guide_art.py` 生成。修改页图后运行 `tools/prepare_field_guide_images.py`，把图像放到 Patchouli 使用的 256×256 画布左上 200×200 区域。If illustrations are regenerated, apply the canvas step again.

[release]: https://modrinth.com/mod/patchouli/version/1.21.1-93-neoforge
[book]: https://vazkiimods.github.io/Patchouli/docs/reference/book-json/
[pages]: https://vazkiimods.github.io/Patchouli/docs/patchouli-basics/page-types/
[multiblocks]: https://vazkiimods.github.io/Patchouli/docs/patchouli-basics/multiblocks/
[conditions]: https://docs.neoforged.net/docs/1.21.1/resources/server/conditions/

规范 / References: [Book JSON][book], [page types][pages], [multiblocks][multiblocks], [NeoForge load conditions][conditions].
